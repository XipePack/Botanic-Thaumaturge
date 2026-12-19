package dev.bt;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import velrondevs.botania.api.mana.ManaPool;

final class Eternity extends Item {
    static final String KEY="bt_astral_apple_end";
    static final java.util.function.Supplier<Block> HEART=Bridge.BLOCKS.registerBlock("eternity_heart",
        p->new Block(p){
            @Override protected void tick(BlockState state,ServerLevel l,BlockPos p,RandomSource random){
                boolean legacy=l.getBlockState(p.above()).is(Grove.MANA.log.get()) &&
                    l.getBlockState(p.above(10)).is(Grove.MANA.log.get()) && l.getBlockState(p.above(17)).is(Grove.MANA.leaves.get());
                if(!legacy && (!l.getBlockState(p.above()).is(Blocks.DARK_OAK_LOG) ||
                   !l.getBlockState(p.above(10)).is(Blocks.DARK_OAK_LOG) ||
                   !l.getBlockState(p.above(17)).is(net.minecraft.tags.BlockTags.LEAVES)))return;
                l.scheduleTick(p,this,100);
                if(l.hasNeighborSignal(p))return;
                AuraHelper.drainFlux(l,p,2,false);
                if(AuraHelper.canAcceptVis(l,p,2))AuraHelper.addVis(l,p,2);
                for(var at:BlockPos.betweenClosed(p.offset(-6,-2,-6),p.offset(6,2,6))){
                    if(!l.hasChunkAt(at)||!l.getBlockState(at).hasBlockEntity())continue;
                    var be=l.getBlockEntity(at);
                    if(be instanceof ManaPool pool&&!pool.isFull()){
                        pool.receiveMana(Math.min(400,pool.getMaxMana()-pool.getCurrentMana()));
                        be.setChanged();
                    }
                    if(be instanceof ManaBloom b)b.balanceUntil=l.getGameTime()+105;
                }
                l.sendParticles(FlowerDust.dust(0x69ffdf,1),p.getX()+.5,p.getY()+2,p.getZ()+.5,9,1.8,1,1.8,.02);
            }
        },Block.Properties.ofFullCopy(Blocks.OAK_PLANKS).lightLevel(s->12).noLootTable());
    static void register(){
        Bridge.ITEMS.register("astral_apple",Eternity::new);
        NeoForge.EVENT_BUS.addListener(Eternity::restore);
    }
    Eternity(){super(new Properties().food(new FoodProperties.Builder().nutrition(5).saturationModifier(.6f).alwaysEdible().build()));}
    @Override public ItemStack finishUsingItem(ItemStack stack,Level level,LivingEntity entity){
        if(entity instanceof ServerPlayer p){
            p.getPersistentData().putLong(KEY,level.getGameTime()+2400);
            p.displayClientMessage(Component.translatable("bt.apple.buff"),true);
        }
        return super.finishUsingItem(stack,level,entity);
    }
    static void restore(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p)||p.tickCount%20!=0||!p.isAlive())return;
        var data=p.getPersistentData();
        if(!data.contains(KEY))return;
        var l=p.serverLevel();
        if(l.getGameTime()>=data.getLong(KEY)){data.remove(KEY);return;}
        if(AuraHelper.canAcceptVis(l,p.blockPosition(),1))AuraHelper.addVis(l,p.blockPosition(),1);
    }
    static InteractionResult fail(ServerPlayer p,String id){
        p.displayClientMessage(Component.translatable("bt.ritual."+id),true);
        return InteractionResult.FAIL;
    }
    @Override public InteractionResult useOn(UseOnContext ctx){
        var level=ctx.getLevel();
        var floor=ctx.getClickedPos();
        if(ctx.getPlayer()==null||!ctx.getPlayer().isShiftKeyDown()||
            !BuiltInRegistries.BLOCK.getKey(level.getBlockState(floor).getBlock()).toString().equals("botania:livingrock"))return InteractionResult.PASS;
        if(level.isClientSide)return InteractionResult.SUCCESS;
        if(!(ctx.getPlayer() instanceof ServerPlayer player)||!player.mayBuild())return InteractionResult.FAIL;
        var l=player.serverLevel();
        List<ItemStack> costs=new ArrayList<>();
        if(!player.isCreative())for(var g:Grove.values()){
            var ingredient=player.getInventory().items.stream().filter(s->s.is(g.sapling.get().asItem())).findFirst();
            if(ingredient.isEmpty())return fail(player,"missing");
            costs.add(ingredient.get());
        }
        var root=floor.above();
        var plan=plan(root);
        for(var q:plan.keySet()){
            if(l.isOutsideBuildHeight(q)||!l.getWorldBorder().isWithinBounds(q)||!l.hasChunkAt(q)||
                !l.mayInteract(player,q)||!l.isEmptyBlock(q)||!l.isUnobstructed(plan.get(q),q,net.minecraft.world.phys.shapes.CollisionContext.empty()))return fail(player,"space");
        }
        List<BlockPos> placed=new ArrayList<>();
        for(var entry:plan.entrySet()){
            if(!l.setBlock(entry.getKey(),entry.getValue(),2)){
                for(var q:placed)l.removeBlock(q,false);
                return fail(player,"space");
            }
            placed.add(entry.getKey());
        }
        l.scheduleTick(root,HEART.get(),100);
        costs.forEach(s->s.shrink(1));
        if(!player.isCreative())ctx.getItemInHand().shrink(1);
        player.displayClientMessage(Component.translatable("bt.ritual.done"),true);
        for(int i=1;i<=16;i+=2)l.sendParticles(FlowerDust.dust(0x66ffe1,1f),root.getX()+1,root.getY()+i,root.getZ()+1,14,1.3,.5,1.3,.03);
        return InteractionResult.CONSUME;
    }
    static Map<BlockPos,BlockState> plan(BlockPos root){
        Map<BlockPos,BlockState> out=new LinkedHashMap<>();
        var wood=Blocks.DARK_OAK_LOG.defaultBlockState();
        var bark=Blocks.DARK_OAK_WOOD.defaultBlockState();
        // Leave the north face of the heart exposed.
        for(int y=0;y<=16;y++){
            for(int x=-2;x<=2;x++)for(int z=-1;z<=3;z++){
                double dx=x-.32*Math.sin(y*.58),dz=z-(y<10?1:.4);
                double width=y<=2?2.16:y<8?1.67:y<12?1.86:y<15?1.34:.88;
                if(dx*dx+dz*dz<=width*width && (z>=0||x!=0||y>=3))
                    out.put(root.offset(x,y,z),wood);
            }
            out.put(root.offset(0,y,0),wood);
        }
        for(int i=0;i<8;i++){
            double a=i*Math.PI/4+.22;
            int len=3+i%3;
            int px=0,pz=1;
            for(int r=1;r<=len;r++){
                int x=(int)Math.round(r*Math.cos(a)),z=1+(int)Math.round(r*Math.sin(a));
                int height=r==1?4+i%3:r==2?2:r==3&&len>3?1:0;
                for(int y=0;y<=height;y++){
                    if(x!=0||z>=0)out.putIfAbsent(root.offset(x,y,z),bark);
                    if(x!=px && z!=pz && (x!=0||pz>=0))out.putIfAbsent(root.offset(x,y,pz),bark);
                }
                px=x;pz=z;
            }
        }
        for(int x=-1;x<=1;x++)for(int z=-3;z<0;z++)for(int y=0;y<2;y++)out.remove(root.offset(x,y,z));
        out.put(root,HEART.get().defaultBlockState());
        var crown=new HashSet<BlockPos>();
        // Each scaffold branch supports a separate rounded cluster.
        for(int i=0;i<19;i++){
            int tier=i<8?0:i<15?1:2;
            double a=i*2.39996323;
            double radius=tier==0?6.2:tier==1?4.6:2.5;
            int top=tier==0?8+i%3:tier==1?14+i%2:15+i%2;
            int start=top-(tier==0?3:4);
            int px=0,py=start,pz=0;
            for(int r=1;r<=6;r++){
                double t=r/6.0;
                int x=(int)Math.round(radius*t*Math.cos(a)),z=(int)Math.round(radius*t*Math.sin(a));
                int y=start+(int)Math.round((top-start)*t*t);
                while(px!=x){px+=Integer.signum(x-px);out.putIfAbsent(root.offset(px,py,pz),bark);}
                while(pz!=z){pz+=Integer.signum(z-pz);out.putIfAbsent(root.offset(px,py,pz),bark);}
                while(py<y){py++;out.putIfAbsent(root.offset(px,py,pz),bark);}
                if(r<4)out.putIfAbsent(root.offset(px,py+1,pz),bark);
            }
            double w=tier==0?2.65:3.62,h=tier==0?1.44:3.08;
            for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++)for(int y=-3;y<=4;y++){
                if(Math.abs(x+px)>8||Math.abs(z+pz)>8||py+y>19)continue;
                double n=(x*x+z*z)/(w*w)+(y-.6)*(y-.6)/(h*h);
                if(n<1+.17*Math.sin(33*x+71*z+13*y+i))crown.add(root.offset(px+x,py+y,pz+z));
            }
        }
        for(int y=17;y<=19;y++)for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)
            if(x*x+z*z<=20-y)crown.add(root.offset(x,y,z));
        var connected=new HashSet<BlockPos>();
        var paths=new ArrayDeque<BlockPos>();
        paths.add(root);
        while(!paths.isEmpty()){
            var pos=paths.remove();
            if(!connected.add(pos))continue;
            for(var side:Direction.values()){
                var near=pos.relative(side);
                if(out.containsKey(near))paths.add(near);
            }
        }
        out.keySet().retainAll(connected);
        var queue=new ArrayDeque<>(out.keySet());
        queue.remove(root);
        Map<BlockPos,Integer> dist=new HashMap<>();
        while(!queue.isEmpty()){
            var q=queue.remove();
            int d=dist.getOrDefault(q,0)+1;
            if(d>6)continue;
            for(var side:Direction.values()){
                var a=q.relative(side);
                if(out.containsKey(a)||!crown.contains(a))continue;
                var leaves=a.getY()-root.getY()>=15?Blocks.OAK_LEAVES:Blocks.DARK_OAK_LEAVES;
                out.put(a,leaves.defaultBlockState().setValue(LeavesBlock.DISTANCE,d));
                dist.put(a,d);queue.add(a);
            }
        }
        return out;
    }
}
