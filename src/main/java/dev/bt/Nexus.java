package dev.bt;

import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.*;
import velrondevs.botania.api.BotaniaCapabilities;
import velrondevs.botania.api.mana.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

final class Nexus extends BlockEntity implements ManaReceiver {
    static final String MOD = Bridge.ID + ":";
    static final String ALTAR = "confluence_altar";
    static final DeferredBlock<Altar> BLOCK = Bridge.BLOCKS.registerBlock(ALTAR,Altar::new,
        Block.Properties.ofFullCopy(Blocks.ENCHANTING_TABLE).strength(3,8).noOcclusion()
            .lightLevel(s -> 6).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));
    static final DeferredRegister<BlockEntityType<?>> TYPES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,Bridge.ID);
    static final Supplier<BlockEntityType<Nexus>> TYPE = TYPES.register(ALTAR,
        () -> BlockEntityType.Builder.of(Nexus::new,BLOCK.get()).build(null));
    static void register(IEventBus bus) {
        Bridge.ITEMS.registerSimpleBlockItem(BLOCK);
        Bridge.ITEMS.registerSimpleItem("noctalium_ingot");
        Bridge.ITEMS.registerSimpleItem("unstable_noctalium");
        TYPES.register(bus);
        bus.addListener(Nexus::capabilities);
    }
    static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(BotaniaCapabilities.MANA_RECEIVER,TYPE.get(),(be,side) -> be);
    }
    static final class Altar extends Block implements EntityBlock {
        static final VoxelShape SHAPE = Shapes.or(box(0,6,0,16,10.5,16),
            box(.25,0,.25,3.75,6,3.75),box(12.25,0,.25,15.75,6,3.75),
            box(.25,0,12.25,3.75,6,15.75),box(12.25,0,12.25,15.75,6,15.75));
        Altar(Properties props) { super(props); }
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) {return new Nexus(pos,state);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c) {return SHAPE;}
        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> type) {
            if (l.isClientSide || type != TYPE.get()) return null;
            return (level,pos,state,be) -> {
                if ((level.getGameTime()+pos.asLong())%20==0 && !level.hasNeighborSignal(pos))
                    ((Nexus)be).charge((ServerLevel)level,pos);
                if(((Nexus)be).pendingSync && (level.getGameTime()+pos.asLong())%10==0) ((Nexus)be).inputsChanged();
            };
        }
        @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState s, Level l, BlockPos p,
                Player user, InteractionHand hand, BlockHitResult hit) {
            if (stack.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (user instanceof ServerPlayer player && l.getBlockEntity(p) instanceof Nexus be)
                be.insert(player,stack);
            return ItemInteractionResult.sidedSuccess(l.isClientSide);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p,Player user,BlockHitResult hit) {
            if (user instanceof ServerPlayer player && l.getBlockEntity(p) instanceof Nexus be) be.activate(player);
            return InteractionResult.sidedSuccess(l.isClientSide);
        }
        @Override protected void onRemove(BlockState s, Level l, BlockPos p,BlockState next,boolean moved) {
            if (!next.is(this) && !l.isClientSide && l.getBlockEntity(p) instanceof Nexus be) {
                for (ItemStack stack : be.inputs) Block.popResource(l,p,stack);
                be.inputs.clear();
            }
            super.onRemove(s,l,p,next,moved);
        }
    }

    record Rite(String output,int mana,int vis,List<String> items) {
        Rite(String output,int mana,int vis,String... items) {this(output,mana,vis,List.of(items));}
        boolean accepts(List<ItemStack> stacks) {
            return NoctaliumRules.accepts(items,stacks.stream()
                .map(s->BuiltInRegistries.ITEM.getKey(s.getItem()).toString()).toList());
        }
    }
    private static List<Rite> rites() {
        var list=new ArrayList<Rite>();
        list.add(new Rite(MOD+"resonance_block",12000,10,"botania:livingrock",MOD+"moonstone",MOD+"luminarium","thaumaturge:ingot_thaumium"));
        for(var ingredients:NoctaliumRules.RECIPES)
            list.add(new Rite(MOD+"noctalium_ingot",NoctaliumRules.MANA,NoctaliumRules.VIS,ingredients));
        list.add(new Rite("botania:manasteel_ingot",1000,1,"minecraft:iron_ingot","thaumaturge:salis_mundus"));
        list.add(new Rite("botania:mana_diamond",8000,5,"minecraft:diamond","thaumaturge:quicksilver"));
        list.add(new Rite("thaumaturge:ingot_thaumium",2500,3,"botania:manasteel_ingot","thaumaturge:amber"));
        list.add(new Rite("thaumaturge:alumentum",1200,2,"minecraft:coal","botania:mana_powder"));
        for (String kind:NoctTools.KINDS)
            list.add(new Rite(MOD+"charged_noctalium_"+kind,30000,30,MOD+"noctalium_"+kind,
                "thaumaturge:ingot_void","thaumaturge:primal_charm","thaumaturge:salis_mundus"));
        return List.copyOf(list);
    }
    static final List<Rite> RITES=rites();
    private final List<ItemStack> inputs=new ArrayList<>();
    java.util.List<ItemStack> finishing=java.util.List.of();
    long finishTime=-100;
    private boolean pendingSync;
    private int mana;
    private float vis;
    float storedVis(){return vis;}
    static final int CAP=100000;
    Nexus(BlockPos pos,BlockState state) {super(TYPE.get(),pos,state);}
    public Level getManaReceiverLevel(){return level;}
    public BlockPos getManaReceiverPos(){return worldPosition;}
    public int getCurrentMana(){return mana;}
    public boolean isFull(){return mana>=CAP;}
    public boolean canReceiveManaFromBursts(){return !isFull() && level!=null && !level.hasNeighborSignal(worldPosition);}
    public void receiveMana(int delta){
        if(level!=null && level.isClientSide) return;
        int next=(int)Math.clamp((long)mana+delta,0L,CAP);
        pendingSync |= next!=mana; mana=next;
        setChanged();
    }
    private void charge(ServerLevel world,BlockPos p) {
        int before=mana;
        for(Direction side:Direction.Plane.HORIZONTAL) {
            if(isFull()) break;
            BlockPos q=p.relative(side);
            if(world.hasChunkAt(q) && world.getBlockEntity(q) instanceof ManaPool pool) {
                int amount=Math.min(CAP-mana,Math.min(1000,pool.getCurrentMana()));
                if(amount<=0) continue;
                pool.receiveMana(-amount);
                world.getBlockEntity(q).setChanged();
                receiveMana(amount);
                break;
            }
        }
        float old=vis;
        if(vis<100) {
            float spare=AuraHelper.getVis(world,p)-AuraHelper.getAuraBase(world,p)*.25f;
            float take=Math.min(Math.min(spare,100-vis),1f);
            if(take>0) {
                vis+=AuraHelper.drainVis(world,p,take,false);
                if(vis!=old) setChanged();
            }
        }
        if(old!=vis || before!=mana) inputsChanged();
        if(old!=vis || before!=mana)
            world.sendParticles(ParticleTypes.ENCHANT,p.getX()+.5,p.getY()+1,p.getZ()+.5,4,.4,.3,.4,.25);
    }
    private Rite match() {
        for(var r:RITES) if(r.items.size()==inputs.size() && r.accepts(inputs)) return r;
        return null;
    }
    List<ItemStack> visibleInputs(){return inputs;}
    private void inputsChanged(){
        pendingSync=false;
        setChanged();
        if(level instanceof ServerLevel server)
            server.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),Block.UPDATE_CLIENTS);
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider access){return saveWithoutMetadata(access);}
    @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket(){
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
    private void insert(ServerPlayer p,ItemStack held) {
        inputs.add(held.copyWithCount(1));
        if(RITES.stream().noneMatch(r->r.accepts(inputs))) {
            inputs.removeLast();
            p.displayClientMessage(Component.translatable("bt.altar.reject"),true);
            return;
        }
        if(!p.isCreative()) held.shrink(1);
        inputsChanged();
        status(p);
    }
    private void status(ServerPlayer p) {
        var label=Component.empty();
        for(var stack:inputs) {
            if(!label.getString().isEmpty()) label.append(" + ");
            label.append(stack.getHoverName());
        }
        p.displayClientMessage(Component.translatable("bt.altar.status",mana,(int)vis,label),true);
        var r=match();
        if(r!=null) p.sendSystemMessage(Component.translatable("bt.altar.cost",
            BuiltInRegistries.ITEM.get(ResourceLocation.parse(r.output)).getDescription(),r.mana,r.vis));
    }
    private void activate(ServerPlayer p) {
        if(p.isShiftKeyDown()) {
            if(!inputs.isEmpty()) {
                p.getInventory().placeItemBackInInventory(inputs.removeLast());
                inputsChanged();
            }
            status(p);
            return;
        }
        var r=match();
        if(r==null || mana<r.mana || vis<r.vis) {status(p);return;}
        var out=new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(r.output)));
        if(out.isEmpty()) return;
        for(var s:inputs) if(s.getItem() instanceof NoctTools) out.applyComponents(s.getComponentsPatch());
        mana-=r.mana;
        vis-=r.vis;
        inputs.clear();
        inputsChanged();
        p.getInventory().placeItemBackInInventory(out);
        var world=(ServerLevel)level;
        world.sendParticles(ParticleTypes.WITCH,worldPosition.getX()+.5,worldPosition.getY()+1,
            worldPosition.getZ()+.5,35,.35,.2,.35,.05);
        world.playSound(null,worldPosition,net.minecraft.sounds.SoundEvents.ENCHANTMENT_TABLE_USE,
            net.minecraft.sounds.SoundSource.BLOCKS,1,.9f);
        if(r.output.startsWith(MOD)){
            var id=ResourceLocation.fromNamespaceAndPath(Bridge.ID,"craft/"+ResourceLocation.parse(r.output).getPath());
            var adv=world.getServer().getAdvancements().get(id);
            if(adv!=null) p.getAdvancements().award(adv,"crafted");
        }
        status(p);
    }
    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider access) {
        super.saveAdditional(tag,access);
        tag.putInt("Mana",mana);tag.putFloat("Vis",vis);
        var list=new ListTag();
        for(var s:inputs) list.add(s.save(access));
        tag.put("Inputs",list);
    }
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider access) {
        super.loadAdditional(tag,access);
        mana=Math.clamp(tag.getInt("Mana"),0,CAP);vis=Math.clamp(tag.getFloat("Vis"),0f,100f);
        if(level!=null && level.isClientSide && inputs.size()>1 && tag.getList("Inputs",Tag.TAG_COMPOUND).isEmpty()){
            finishing=java.util.List.copyOf(inputs); finishTime=level.getGameTime();
        }
        inputs.clear();
        var list=tag.getList("Inputs",Tag.TAG_COMPOUND);
        for(int i=0;i<list.size();i++){
            var stack=ItemStack.parseOptional(access,list.getCompound(i));
            if(!stack.isEmpty()) inputs.add(stack);
        }
    }
}


