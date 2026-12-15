package dev.bt;

import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.*;
import velrondevs.botania.api.BotaniaCapabilities;
import velrondevs.botania.api.mana.*;

final class Relay extends BlockEntity implements ManaReceiver, velrondevs.botania.api.block.WandBindable {
    static DeferredBlock<Emitter> aurite,thalassite,noctalium;
    static final DeferredRegister<BlockEntityType<?>> TYPES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,Bridge.ID);
    static final Supplier<BlockEntityType<Relay>> TYPE=TYPES.register("mana_relay",()->
        new BlockEntityType<>(Relay::new,aurite.get(),thalassite.get(),noctalium.get()));
    static DeferredBlock<Emitter> add(String name,int range,int rate,int color){
        var b=Bridge.BLOCKS.registerBlock(name+"_spreader",p->new Emitter(p,range,rate,color),()->Block.Properties.ofFullCopy(Blocks.IRON_BLOCK)
            .noOcclusion().lightLevel(s->6).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));
        Bridge.ITEMS.registerSimpleBlockItem(b);
        return b;
    }
    static void register(IEventBus bus){
        aurite=add("aurite",12,250,0xff6497);
        thalassite=add("thalassite",20,500,0x33efda);
        noctalium=add("noctalium",32,1000,0xb968ff);
        TYPES.register(bus);
        bus.addListener(Relay::capabilities);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Relay::interact);
    }
    record Selection(BlockPos pos,net.minecraft.resources.ResourceKey<Level> dimension,long until,boolean wand){}
    private static final LinkSelections<Player,Selection> pending=new LinkSelections<>();

    static void interact(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock event){
        var user=event.getEntity();
        if(user.isSpectator())return;
        var stack=event.getItemStack();
        boolean wand=stack.getItem() instanceof velrondevs.botania.common.item.WandOfTheForestItem;
        if(!wand && !stack.is(net.minecraft.world.item.Items.STICK))return;
        var level=event.getLevel();
        var pos=event.getPos();
        var be=level.getBlockEntity(pos);
        var selections=pending.side(level.isClientSide());
        var selected=selections.get(user);
        if(be instanceof Machines && selected!=null && (selected.until<level.getGameTime() || selected.dimension!=level.dimension()))
            selections.remove(user);
        // A pending spreader link takes priority over changing the flow direction.
        if(wand && user.isShiftKeyDown() && be instanceof Machines machine && !selections.containsKey(user)){
            if(!level.mayInteract(user,pos)||!user.getAbilities().mayBuild)return;
            if(user instanceof net.minecraft.server.level.ServerPlayer server){
                machine.toggle();
                machine.status(server);
            }
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
            return;
        }
        if(!user.isShiftKeyDown() && !(RelayTarget.accepts(be)))return;
        if(be instanceof ManaBloom && !wand){
            if(!level.isClientSide()){
                int bonus=Greenhouse.multiplier(level,pos,pos);
                user.sendOverlayMessage(bonus==1?Component.translatable("bt.glass.no"):
                    Component.translatable("bt.glass.yes",bonus));
            }
        }else if(be instanceof Relay){
            if(!level.mayInteract(user,pos)||!user.getAbilities().mayBuild)return;
            selections.put(user,new Selection(pos.immutable(),level.dimension(),level.getGameTime()+1200,wand));
            if(!level.isClientSide()){
                if(wand)velrondevs.botania.common.item.WandOfTheForestItem.setBindingAttempt(stack,UNBOUND_POS);
                user.sendOverlayMessage(Component.translatable("bt.link.select",pos.toShortString()));
            }
        }else if(RelayTarget.accepts(be)){
            var pick=selections.get(user);
            if(pick==null)return;
            if(pick.dimension!=level.dimension()||pick.until<level.getGameTime()){
                selections.remove(user);
                if(!level.isClientSide())user.sendOverlayMessage(Component.translatable("bt.link.lost"));
                return;
            }
            if(pick.wand!=wand){
                if(!level.isClientSide())user.sendOverlayMessage(Component.translatable("bt.link.tool"));
                return;
            }
            if(level.isClientSide())selections.remove(user);
            else if(level.hasChunkAt(pick.pos)&&level.mayInteract(user,pick.pos)&&user.getAbilities().mayBuild
                &&level.getBlockEntity(pick.pos) instanceof Relay source){
                if(source.bindTo(user,stack,pos,event.getHitVec().getDirection()))selections.remove(user);
            }else{
                selections.remove(user);
                user.sendOverlayMessage(Component.translatable("bt.link.lost"));
            }
        }else{
            if(!level.isClientSide()&&selections.containsKey(user))
                user.sendOverlayMessage(Component.translatable("bt.link.aim"));
            return;
        }
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }
    static void capabilities(RegisterCapabilitiesEvent e){
        e.registerBlockEntity(BotaniaCapabilities.MANA_RECEIVER,TYPE.get(),(be,side)->be);
    }
    static final class Emitter extends Block implements EntityBlock {
        final int range,rate,color;
        Emitter(Properties p,int r,int n,int c){super(p);range=r;rate=n;color=c;}
        @Override protected RenderShape getRenderShape(BlockState state){return RenderShape.INVISIBLE;}
        @Override protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,net.minecraft.world.phys.shapes.CollisionContext context){
            return box(2,2,2,14,14,14);
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(BlockStateProperties.FACING);}
        @Override public BlockState getStateForPlacement(BlockPlaceContext c){
            return defaultBlockState().setValue(BlockStateProperties.FACING,c.getNearestLookingDirection());
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player user,BlockHitResult hit){
            if(!user.getMainHandItem().isEmpty())return InteractionResult.PASS;
            if(user.isShiftKeyDown())pending.side(l.isClientSide()).remove(user);
            if(user instanceof ServerPlayer player && l.getBlockEntity(p) instanceof Relay relay){
                if(user.isShiftKeyDown()){

                    relay.link(null);
                    l.setBlockAndUpdate(p,s.setValue(BlockStateProperties.FACING,hit.getDirection()));
                    player.sendOverlayMessage(Component.translatable("bt.link.reset"));
                }else{
                    var msg=Component.translatable("bt.device.mana",relay.mana,relay.capacity());
                    if(relay.destination!=null)msg.append(Component.translatable("bt.link.current",relay.destination.toShortString()));
                    player.sendOverlayMessage(msg);
                }
            }
            return InteractionResult.SUCCESS;
        }
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new Relay(pos,state);}
        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> type){
            if(l.isClientSide() || type!=TYPE.get())return null;
            return (level,p,state,be)->{
                var relay=(Relay)be;
                long tick=level.getGameTime()+p.asLong();
                if(tick%10==0 && !level.hasNeighborSignal(p))
                    relay.send((ServerLevel)level,p,state.getValue(BlockStateProperties.FACING),this);
                if(relay.manaDirty && tick%2==0){
                    relay.manaDirty=false;
                    level.sendBlockUpdated(p,state,state,Block.UPDATE_CLIENTS);
                }
            };
        }
    }
    BlockPos destination;
    public BlockPos getBinding(){return destination==null?UNBOUND_POS:destination;}
    public boolean canSelect(Player player,net.minecraft.world.item.ItemStack stack,BlockPos pos,Direction face){return true;}
    public boolean bindTo(Player player,net.minecraft.world.item.ItemStack stack,BlockPos pos,Direction face){
        var b=(Emitter)getBlockState().getBlock();
        if(pos.equals(worldPosition)||worldPosition.distSqr(pos)>b.range*b.range||!level.hasChunkAt(pos)
            || !(RelayTarget.accepts(level.getBlockEntity(pos)))){
            if(!level.isClientSide())player.sendOverlayMessage(Component.translatable("bt.link.invalid",b.range));
            return false;
        }
        if(!level.isClientSide()){
            var v=pos.subtract(worldPosition);
            var d=Direction.getNearest(v,Direction.NORTH);
            level.setBlockAndUpdate(worldPosition,getBlockState().setValue(BlockStateProperties.FACING,d));
            link(pos.immutable());
            if(level instanceof ServerLevel server){
                var ray=pos.getCenter().subtract(worldPosition.getCenter());
                for(double i=.5;i<ray.length();i+=.4){
                    var dot=worldPosition.getCenter().add(ray.normalize().scale(i));
                    server.sendParticles(FlowerDust.dust(b.color,1),dot.x,dot.y,dot.z,1,0,0,0,0);
                }
            }
            player.sendOverlayMessage(Component.translatable("bt.link.ok",pos.toShortString()));
        }
        return true;
    }
    void link(BlockPos pos){
        destination=pos;
        setChanged();
        level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider a){return saveWithoutMetadata(a);}
    @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket(){
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
    private boolean manaDirty;
    int mana;
    Relay(BlockPos p,BlockState s){super(TYPE.get(),p,s);}
    int capacity(){return ((Emitter)getBlockState().getBlock()).rate*10;}
    public Level getManaReceiverLevel(){return level;}
    public BlockPos getManaReceiverPos(){return worldPosition;}
    public int getCurrentMana(){return mana;}
    public boolean isFull(){return mana>=capacity();}
    public boolean canReceiveManaFromBursts(){return !isFull();}
    public void receiveMana(int delta){
        if(level!=null && level.isClientSide())return;
        int next=MachineRules.limit(mana,delta,capacity());
        if(next==mana)return;
        mana=next;
        manaDirty=true;
        setChanged();
    }
    @Override protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput t){super.saveAdditional(t);t.putInt("Mana",mana);if(destination!=null)t.putLong("Pool",destination.asLong());}
    @Override protected void loadAdditional(net.minecraft.world.level.storage.ValueInput t){super.loadAdditional(t);destination=t.getLong("Pool").isPresent()?BlockPos.of(t.getLongOr("Pool",0)):null;mana=MachineRules.limit(0,t.getIntOr("Mana",0),capacity());}
    void send(ServerLevel l,BlockPos p,Direction d,Emitter block){
        for(int i=1;i<=block.range;i++){
            var q=destination==null?p.relative(d,i):destination;
            if(destination!=null){
                if(!l.hasChunkAt(q)||!(RelayTarget.accepts(l.getBlockEntity(q)))||p.distSqr(q)>block.range*block.range)return;
                var startPoint=p.getCenter();
                var delta=q.getCenter().subtract(startPoint);
                for(double k=0;k<delta.length();k+=.5)
                    if(!l.hasChunkAt(BlockPos.containing(startPoint.add(delta.normalize().scale(k)))))return;
                var direction=delta.normalize();
                double edge=.501/Math.max(Math.abs(direction.x),Math.max(Math.abs(direction.y),Math.abs(direction.z)));
                var hit=l.clip(new ClipContext(startPoint.add(direction.scale(edge)),q.getCenter(),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,net.minecraft.world.phys.shapes.CollisionContext.empty()));
                if(hit.getType()!=net.minecraft.world.phys.HitResult.Type.MISS&&!hit.getBlockPos().equals(q))return;
            }
            if(!l.hasChunkAt(q))return;
            var state=l.getBlockState(q);
            if(state.isAir())continue;
            ManaReceiver target=l.getBlockEntity(q) instanceof ManaPool direct?direct:l.getCapability(BotaniaCapabilities.MANA_RECEIVER,q,d.getOpposite());
            if(target==null){
                if(state.getCollisionShape(l,q).isEmpty())continue;
                return;
            }
            if(target.isFull() || !target.canReceiveManaFromBursts())return;
            int before=target.getCurrentMana();
            int request=block.rate;
            if(target instanceof ManaPool pool)request=Math.min(request,pool.getMaxMana()-before);
            if(target instanceof ManaCollector c)request=Math.min(request,c.getMaxMana()-before);
            if(request<=0)return;
            for(var side:Direction.values()){
                if(mana>=request)break;
                if(destination==null && side==d)continue;
                var src=p.relative(side);
                if(src.equals(q)||!l.hasChunkAt(src) || !(l.getBlockEntity(src) instanceof ManaPool pool))continue;
                int start=pool.getCurrentMana();
                int draw=Math.min(start,request-mana);
                if(draw<=0)continue;
                pool.receiveMana(-draw);
                receiveMana(Math.clamp(start-pool.getCurrentMana(),0,draw));
                l.getBlockEntity(src).setChanged();
            }
            int amount=Math.min(request,mana);
            if(amount<=0)return;
            target.receiveMana(amount);
            int sent=Math.clamp(target.getCurrentMana()-before,0,amount);
            if(sent==0)return;
            receiveMana(-sent);
            if(target instanceof BlockEntity be)be.setChanged();
            var dust=FlowerDust.dust(block.color,.9f);
            var ray=q.getCenter().subtract(p.getCenter());
            for(double k=.6;k<ray.length();k+=.5){
                var dot=p.getCenter().add(ray.normalize().scale(k));
                l.sendParticles(dust,dot.x,dot.y,dot.z,1,0,0,0,0);
            }
            return;
        }
    }
}



