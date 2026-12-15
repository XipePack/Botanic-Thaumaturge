package dev.bt;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

final class PredatoryLily {
    record Hunt(ServerLevel level,BlockPos pos,Mob target){}
    private static final ThreadLocal<Hunt> current=new ThreadLocal<>();
    static void tick(ServerLevel l,BlockPos p){
        var center=p.getCenter();
        var area=new AABB(p).inflate(4,2,4);
        Mob closest=null;
        double distance=Double.MAX_VALUE;
        boolean active=false;
        for(var mob:l.getEntitiesOfClass(Mob.class,area)){
            if(!(mob instanceof Enemy)||!mob.isAlive()||mob instanceof TamableAnimal pet&&pet.isTame())continue;
            var mid=mob.getBoundingBox().getCenter();
            if(l.clip(new ClipContext(center,mid,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,mob)).getType()!=HitResult.Type.MISS)continue;
            if(!active){
                if(!MagicFlowers.spend(l,p,100))return;
                active=true;
                FlowerDust.active(l,p);
            }
            var pull=center.subtract(mid);
            if(pull.horizontalDistanceSqr()>.5){
                var v=pull.normalize().scale(.48);
                mob.push(v.x,.08,v.z);
            }
            if(pull.lengthSqr()<distance){distance=pull.lengthSqr();closest=mob;}
        }
        if(closest==null)return;
        current.set(new Hunt(l,p,closest));
        try{closest.hurt(l.damageSources().magic(),5);}
        finally{current.remove();}
    }
    static void drops(LivingDropsEvent e){
        var hunt=current.get();
        if(hunt==null||e.getEntity()!=hunt.target())return;
        var l=hunt.level();
        for(var side:Direction.values()){
            var q=hunt.pos().relative(side);
            if(!l.hasChunkAt(q))continue;
            var state=l.getBlockState(q);
            if(!(state.getBlock() instanceof ChestBlock chest))continue;
            var inv=ChestBlock.getContainer(chest,state,l,q,false);
            if(inv==null)continue;
            var handler=new InvWrapper(inv);
            var itr=e.getDrops().iterator();
            while(itr.hasNext()){
                var drop=itr.next();
                var left=ItemHandlerHelper.insertItemStacked(handler,drop.getItem().copy(),false);
                if(left.isEmpty())itr.remove();
                else drop.setItem(left);
            }
            if(e.getDrops().isEmpty())return;
        }
    }
}
