package dev.bt;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.content.essentia.item.ComponentEssentia;
import com.leclowndu93150.thaumaturge.content.item.PhialItem;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.*;
import velrondevs.botania.api.BotaniaCapabilities;
import velrondevs.botania.api.mana.*;
import java.util.*;
import java.util.function.Supplier;
import static dev.bt.MachineRules.*;

class Machines extends BlockEntity implements ManaReceiver {
    enum Kind { MANA_CONDENSER, VIS_CONVERTER, ESSENTIA_POOL, AURA_STABILIZER, ASTRAL_ACCUMULATOR;
        boolean storage(){return this==ESSENTIA_POOL || this==ASTRAL_ACCUMULATOR;}
    }
    static final Map<Kind,DeferredBlock<Device>> blocks=new EnumMap<>(Kind.class);
    static final DeferredRegister<BlockEntityType<?>> TYPES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,Bridge.ID);
    static Block[] matching(boolean storage) {
        return blocks.entrySet().stream().filter(e->e.getKey().storage()==storage)
            .map(e->e.getValue().get()).toArray(Block[]::new);
    }
    static final Supplier<BlockEntityType<Machines>> ENGINE=TYPES.register("aura_engine",
        ()->BlockEntityType.Builder.of(Machines::new,matching(false)).build(null));
    static final Supplier<BlockEntityType<Reservoir>> TANK=TYPES.register("mana_reservoir",
        ()->BlockEntityType.Builder.of(Reservoir::new,matching(true)).build(null));
    static void register(IEventBus bus) {
        for(var kind:Kind.values()) {
            var block=Bridge.BLOCKS.registerBlock(kind.name().toLowerCase(Locale.ROOT),p->new Device(p,kind),
                Block.Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(3,8).noOcclusion()
                    .lightLevel(s->kind.storage()?9:6).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));
            blocks.put(kind,block);
            Bridge.ITEMS.registerSimpleBlockItem(block);
        }
        TYPES.register(bus);
        bus.addListener(Machines::capabilities);
    }
    static void capabilities(RegisterCapabilitiesEvent e) {
        e.registerBlockEntity(BotaniaCapabilities.MANA_RECEIVER,ENGINE.get(),(be,side)->be);
        e.registerBlockEntity(BotaniaCapabilities.MANA_RECEIVER,TANK.get(),(be,side)->be);
    }
    static final class Device extends Block implements EntityBlock {
        final Kind kind;
        Device(Properties props,Kind kind){super(props);this.kind=kind;}
        @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){
            return kind.storage()?new Reservoir(p,s):new Machines(p,s);
        }
        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> type){
            if(l.isClientSide || type!=(kind.storage()?TANK.get():ENGINE.get()))return null;
            return (level,p,state,be)->{
                if((level.getGameTime()+p.asLong())%20==0 && !level.hasNeighborSignal(p))
                    ((Machines)be).run((ServerLevel)level,p);
            };
        }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){
            return kind==Kind.ESSENTIA_POOL?box(0,0,0,16,10,16):box(0,0,0,16,16,16);
        }
        @Override protected List<ItemStack> getDrops(BlockState s,LootParams.Builder params) {
            var drops=super.getDrops(s,params);
            if(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof Machines machine)
                for(var stack:drops) if(stack.is(asItem())) machine.saveToItem(stack,params.getLevel().registryAccess());
            return drops;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player user,BlockHitResult hit){
            if(user instanceof ServerPlayer player && l.getBlockEntity(p) instanceof Machines machine){
                if(machine instanceof Reservoir tank && user.isShiftKeyDown()){
                    tank.output=!tank.output;
                    tank.setChanged();
                }
                machine.status(player);
            }
            return InteractionResult.sidedSuccess(l.isClientSide);
        }
        @Override protected ItemInteractionResult useItemOn(ItemStack stack,BlockState s,Level l,BlockPos p,Player user,
                InteractionHand hand,BlockHitResult hit){
            if(kind.storage() && !stack.isEmpty() && stack.getCapability(BotaniaCapabilities.MANA_ITEM)!=null) {
                if(user instanceof ServerPlayer player && l.getBlockEntity(p) instanceof Reservoir tank) {
                    tank.exchange(stack.getCapability(BotaniaCapabilities.MANA_ITEM));
                    tank.status(player);
                }
                return ItemInteractionResult.sidedSuccess(l.isClientSide);
            }
            if(kind!=Kind.ESSENTIA_POOL || !(stack.getItem() instanceof PhialItem))
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if(user instanceof ServerPlayer player && l.getBlockEntity(p) instanceof Reservoir tank){
                tank.phial(player,hand,stack);
                tank.status(player);
            }
            return ItemInteractionResult.sidedSuccess(l.isClientSide);
        }
    }

    final Kind kind;
    int mana;
    Machines(BlockPos p,BlockState s){this(ENGINE.get(),p,s);}
    Machines(BlockEntityType<?> type,BlockPos p,BlockState s){
        super(type,p,s);
        kind=((Device)s.getBlock()).kind;
    }
    public Level getManaReceiverLevel(){return level;}
    public BlockPos getManaReceiverPos(){return worldPosition;}
    public int getCurrentMana(){return mana;}
    public int getMaxMana(){return switch(kind){
        case ASTRAL_ACCUMULATOR->BANK;
        case ESSENTIA_POOL->BASIN;
        default->BUFFER;
    };}
    public boolean isFull(){return mana>=getMaxMana();}
    public boolean canReceiveManaFromBursts(){return kind!=Kind.VIS_CONVERTER && !isFull();}
    public void receiveMana(int delta){
        if(level!=null && level.isClientSide)return;
        int next=limit(mana,delta,getMaxMana());
        if(next!=mana){mana=next;setChanged();}
    }
    @Override protected void saveAdditional(CompoundTag t,HolderLookup.Provider a){
        super.saveAdditional(t,a);
        t.putInt("Mana",mana);
    }
    @Override protected void loadAdditional(CompoundTag t,HolderLookup.Provider a){
        super.loadAdditional(t,a);
        mana=limit(0,t.getInt("Mana"),getMaxMana());
    }
    void status(ServerPlayer player){
        var msg=Component.translatable("bt.device.mana",mana,getMaxMana());
        if(this instanceof Reservoir tank){
            msg.append(Component.translatable(tank.output?"bt.device.out":"bt.device.in"));
            if(kind==Kind.ESSENTIA_POOL)
                msg.append(Component.translatable("bt.device.aspect",tank.aspect==null?"—":tank.aspect.value().tag(),tank.amount));
        }
        if(level.hasNeighborSignal(worldPosition))msg.append(Component.translatable("bt.device.paused"));
        player.displayClientMessage(msg,true);
    }
    long boostTick=-1;
    void run(ServerLevel l,BlockPos p){
        if(this instanceof Reservoir tank){
            if(tank.output) push(l,p);
            return;
        }
        if(kind==Kind.VIS_CONVERTER){
            push(l,p);
            if(mana>BUFFER-VIS_YIELD || !canDrain(AuraHelper.getVis(l,p),AuraHelper.getAuraBase(l,p)))return;
            float taken=AuraHelper.drainVis(l,p,1,false);
            if(taken<=0)return;
            receiveMana((int)(taken*VIS_YIELD));
            push(l,p);
        } else {
            boolean clean=kind==Kind.AURA_STABILIZER;
            int cost=clean?CLEAN_COST:VIS_COST;
            if(clean?AuraHelper.getFlux(l,p)<1:!AuraHelper.canAcceptVis(l,p,1))return;
            for(var side:Direction.values()){
                if(mana>=cost)break;
                var q=p.relative(side);
                if(!l.hasChunkAt(q) || !(l.getBlockEntity(q) instanceof ManaPool pool))continue;
                int before=pool.getCurrentMana();
                int draw=Math.min(cost-mana,before);
                if(draw<=0)continue;
                pool.receiveMana(-draw);
                receiveMana(Math.clamp(before-pool.getCurrentMana(),0,draw));
                l.getBlockEntity(q).setChanged();
            }
            if(mana<cost)return;
            if(clean){
                if(AuraHelper.drainFlux(l,p,1,false)<=0)return;
            }else AuraHelper.addVis(l,p,1);
            receiveMana(-cost);
        }
        l.sendParticles(ParticleTypes.END_ROD,p.getX()+.5,p.getY()+1.1,p.getZ()+.5,4,.2,.1,.2,.02);
    }
    void push(ServerLevel l,BlockPos p){
        int budget=Math.min(mana,RATE);
        for(var side:Direction.values()){
            if(budget<=0)break;
            var q=p.relative(side);
            if(!l.hasChunkAt(q))continue;
            var target=l.getBlockEntity(q);
            if(target instanceof Reservoir tank && tank.output)continue;
            if(!(target instanceof ManaPool pool))continue;
            int before=pool.getCurrentMana();
            int give=move(budget,before,pool.getMaxMana());
            if(give<=0 || pool.isFull())continue;
            pool.receiveMana(give);
            int sent=Math.clamp(pool.getCurrentMana()-before,0,give);
            receiveMana(-sent);
            budget-=sent;
            target.setChanged();
        }
    }

    static final class Reservoir extends Machines implements ManaPool {
        boolean output;
        Holder<IAspect> aspect;
        int amount;
        Reservoir(BlockPos p,BlockState s){super(TANK.get(),p,s);}
        public boolean isOutputtingPower(){return output;}
        public Optional<DyeColor> getColor(){return Optional.empty();}
        public void setColor(Optional<DyeColor> color){}
        @Override protected void saveAdditional(CompoundTag t,HolderLookup.Provider a){
            super.saveAdditional(t,a);
            t.putBoolean("Output",output);
            if(aspect!=null && amount>0){
                t.putString("Aspect",aspect.unwrapKey().orElseThrow().location().toString());
                t.putInt("Amount",amount);
            }
        }
        @Override protected void loadAdditional(CompoundTag t,HolderLookup.Provider a){
            super.loadAdditional(t,a);
            output=t.getBoolean("Output");
            var id=ResourceLocation.tryParse(t.getString("Aspect"));
            aspect=id==null || kind!=Kind.ESSENTIA_POOL?null:
                a.lookupOrThrow(IAspect.REGISTRY_KEY).get(ResourceKey.create(IAspect.REGISTRY_KEY,id)).orElse(null);
            amount=aspect==null?0:Math.clamp(t.getInt("Amount"),0,ESSENCE);
            if(amount==0)aspect=null;
        }
        int feed(int room){
            if(aspect==null || amount<=0)return 0;
            int value=150*(1+MagicFlowers.depth(aspect.value(),6));
            if(room<value)return 0;
            if(--amount==0)aspect=null;
            setChanged();
            return value;
        }
        void exchange(ManaItem item){
            int before=item.getMana();
            if(output && item.canReceiveManaFromPool(this)){
                int give=move(mana,before,item.getMaxMana());
                if(give>0){
                    item.addMana(give);
                    receiveMana(-Math.clamp(item.getMana()-before,0,give));
                }
            }else if(!output && !item.isNoExport() && item.canExportManaToPool(this)){
                int draw=move(before,mana,getMaxMana());
                if(draw>0){
                    item.addMana(-draw);
                    receiveMana(Math.clamp(before-item.getMana(),0,draw));
                }
            }
        }
        void phial(ServerPlayer player,InteractionHand hand,ItemStack held){
            var contents=ComponentEssentia.phial(held).getAspects();
            ItemStack result;
            if(contents.isEmpty()){
                if(aspect==null || amount<=0)return;
                int n=Math.min(PhialItem.BASE_AMOUNT,amount);
                result=PhialItem.makeFilled(aspect,n);
                amount-=n;
                if(amount==0)aspect=null;
            }else{
                if(contents.size()!=1)return;
                var entry=contents.entries().getFirst();
                if(!fits(amount,entry.amount(),aspect==null || aspect.equals(entry.aspect())))return;
                aspect=entry.aspect();
                amount+=entry.amount();
                result=new ItemStack(held.getItem());
            }
            if(held.getCount()==1)player.setItemInHand(hand,result);
            else {
                held.shrink(1);
                if(!player.getInventory().add(result))player.drop(result,false);
            }
            setChanged();
        }
    }
}


