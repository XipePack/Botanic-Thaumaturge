package dev.bt;

import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import java.util.*;
import static dev.bt.ResonanceRules.*;

final class Resonator extends BlockEntity {
    static DeferredBlock<Stand> stand(String id,boolean center){
        var b=Bridge.BLOCKS.registerBlock(id,p->new Stand(p,center),()->Block.Properties.ofFullCopy(Blocks.QUARTZ_BLOCK)
            .noOcclusion().strength(3,8).lightLevel(s->6).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));
        Bridge.ITEMS.registerSimpleBlockItem(b);
        return b;
    }
    static DeferredBlock<Block> focus(String id){
        DeferredBlock<Block> b=Bridge.BLOCKS.registerBlock(id,PrismFocus.Housing::new,()->Block.Properties.ofFullCopy(Blocks.GLASS).strength(2).noOcclusion().lightLevel(s->13));
        Bridge.ITEMS.registerSimpleBlockItem(b);
        return b;
    }
    static final DeferredBlock<Stand> ALTAR=stand("prism_altar",true),BASE=stand("prism_pedestal",false);
    static final DeferredBlock<Block> GUIDE=focus("prism_link"),GEM=focus("awakened_vis_crystal");
    static final java.util.function.Supplier<BlockEntityType<Resonator>> TYPE=Machines.TYPES.register("prism_altar",
        ()->new BlockEntityType<>(Resonator::new,ALTAR.get(),BASE.get()));
    static final java.util.function.Supplier<BlockEntityType<PrismFocus>> OPTICS=Machines.TYPES.register("prism_optics",
        ()->new BlockEntityType<>(PrismFocus::new,GUIDE.get(),GEM.get()));
    static void register(){NeoForge.EVENT_BUS.addListener(Resonator::click);}
    static final class Stand extends Block implements EntityBlock {
        final boolean center;
        Stand(Properties p,boolean c){super(p);center=c;}
        public BlockEntity newBlockEntity(BlockPos pos,BlockState s){return new Resonator(pos,s);}
        protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){
            return center?box(0,0,0,16,13,16):box(2,0,2,14,16,14);
        }
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> type){
            if(!center||l.isClientSide()||type!=TYPE.get())return null;
            return (level,pos,state,be)->((Resonator)be).tick((ServerLevel)level);
        }

    }
    ItemStack item=ItemStack.EMPTY;
    boolean charging,active;
    int progress,phase,ticks;
    UUID owner;
    Resonator(BlockPos p,BlockState s){super(TYPE.get(),p,s);}
    void sync(){
        setChanged();
        level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);
    }
    void stop(){active=false;progress=ticks=0;owner=null;sync();}
    static void click(PlayerInteractEvent.RightClickBlock e){
        var player=e.getEntity();
        if(player.isSpectator()||e.getHand()!=InteractionHand.MAIN_HAND||!(e.getLevel().getBlockEntity(e.getPos()) instanceof Resonator r))return;
        e.setCancellationResult(InteractionResult.SUCCESS);
        e.setCanceled(true);
        if(!(player instanceof ServerPlayer p)||!p.mayBuild()||!e.getLevel().mayInteract(p,e.getPos()))return;
        var stack=e.getItemStack();
        boolean center=r.getBlockState().is(ALTAR.get());
        if(center&&stack.getItem() instanceof ItemWand){
            if(p.isShiftKeyDown()){
                r.charging=!r.charging;r.stop();
                tell(p,r.charging?"charge":"craft");return;
            }
            if(r.active){tell(p,r.charging?"power":"busy",VisWings.charge(r.item));return;}
            var ring=r.ring();
            if(ring==null){tell(p,"structure");return;}
            if(r.charging){tell(p,r.item.is(Relics.CRYSTAL.get())?"power":"fragile",VisWings.charge(r.item));return;}
            if(r.recipe(ring)==null){tell(p,"parts");return;}
            r.owner=p.getUUID();r.active=true;r.sync();tell(p,"start");return;
        }
        if(stack.isEmpty()){
            if(!r.item.isEmpty()){
                var out=r.item;r.item=ItemStack.EMPTY;r.stop();p.getInventory().placeItemBackInInventory(out);
            }else if(center)tell(p,r.charging?"charge":"craft");
        }else if(r.item.isEmpty()){
            if(center&&r.charging&&!stack.is(Relics.CRYSTAL.get())){tell(p,"fragile");return;}
            if(center&&!r.charging&&RITES.stream().noneMatch(recipe->recipe.base().equals(id(stack)))){tell(p,"craft");return;}
            if(!center&&RITES.stream().noneMatch(recipe->recipe.parts().contains(id(stack)))){tell(p,"parts");return;}
            r.item=stack.split(1);r.stop();
            if(center&&r.charging&&r.ring()==null)tell(p,"structure");
        }
    }
    static void tell(ServerPlayer p,String key,Object...args){p.sendOverlayMessage(Component.translatable("bt.res."+key,args));}
    static String id(ItemStack s){return BuiltInRegistries.ITEM.getKey(s.getItem()).toString();}
    List<Resonator> ring(){
        var o=worldPosition;
        if(!level.hasChunksAt(o.offset(-5,0,-5),o.offset(5,4,5))||!level.getBlockState(o.above(4)).is(GUIDE.get()))return null;
        for(int i=1;i<=3;i++)if(!level.isEmptyBlock(o.above(i)))return null;
        for(var d:TOWERS){
            var p=o.offset(d[0],0,d[1]);
            if(!level.getBlockState(p).is(Blocks.QUARTZ_BRICKS)||!level.getBlockState(p.above()).is(Blocks.QUARTZ_PILLAR)
                ||!level.getBlockState(p.above(2)).is(Blocks.QUARTZ_PILLAR)||!level.getBlockState(p.above(3)).is(GEM.get()))return null;
        }
        var result=new ArrayList<Resonator>();
        for(var d:RING){
            if(!(level.getBlockEntity(o.offset(d[0],0,d[1])) instanceof Resonator r)||!r.getBlockState().is(BASE.get()))return null;
            result.add(r);
        }
        return result;
    }
    Rite recipe(List<Resonator> ring){
        var items=ring.stream().map(r->id(r.item)).toList();
        return RITES.stream().filter(recipe->recipe.accepts(id(item),items)).findFirst().orElse(null);
    }
    void tick(ServerLevel l){
        if(!active&&(!charging||!item.is(Relics.CRYSTAL.get())||VisWings.charge(item)>=VisWings.CAP))return;
        if(++ticks<10)return;
        ticks=0;
        var ring=ring();
        if(ring==null){if(active)stop();return;}
        if(charging){
            if(!item.is(Relics.CRYSTAL.get())){stop();return;}
            int next=Math.min(VisWings.CAP,VisWings.charge(item)+gain(phase));
            phase=(phase+1)%3;VisWings.set(item,next);active=next<VisWings.CAP;sync();return;
        }
        var rite=recipe(ring);
        if(rite==null||owner==null){stop();return;}
        if(++progress<40){setChanged();return;}
        var p=l.getServer().getPlayerList().getPlayer(owner);
        if(p==null){stop();return;}
        for(var r:ring){r.item=ItemStack.EMPTY;r.sync();}
        item=new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(rite.result())));stop();
        var adv=l.getServer().getAdvancements().get(Identifier.fromNamespaceAndPath(Bridge.ID,"craft/prismatic_wings"));
        if(item.is(Relics.CRYSTAL.get())&&adv!=null)p.getAdvancements().award(adv,"ritual");
        l.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,worldPosition.getX()+.5,worldPosition.getY()+1.3,worldPosition.getZ()+.5,60,.35,.4,.35,.12);
    }
    protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput t){
        super.saveAdditional(t);
        if(!item.isEmpty())t.store("Held",ItemStack.CODEC,item);
        t.putBoolean("Charging",charging);t.putBoolean("Active",active);t.putInt("Progress",progress);t.putInt("Phase",phase);
        if(owner!=null)t.store("Owner",net.minecraft.core.UUIDUtil.CODEC,owner);
    }
    protected void loadAdditional(net.minecraft.world.level.storage.ValueInput t){
        super.loadAdditional(t);
        item=t.read("Held",ItemStack.CODEC).orElse(ItemStack.EMPTY);charging=t.getBooleanOr("Charging",false);active=t.getBooleanOr("Active",false);
        progress=t.getIntOr("Progress",0);phase=t.getIntOr("Phase",0);owner=t.read("Owner",net.minecraft.core.UUIDUtil.CODEC).orElse(null);
    }
    public CompoundTag getUpdateTag(HolderLookup.Provider a){return saveWithoutMetadata(a);}
    public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket(){
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
    @Override public void preRemoveSideEffects(BlockPos pos,BlockState state){if(level!=null&&!level.isClientSide()){Block.popResource(level,worldPosition,item); item=ItemStack.EMPTY;}super.preRemoveSideEffects(pos,state);}
}

