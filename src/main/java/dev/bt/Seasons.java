package dev.bt;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.content.taint.block.*;
import dev.bt.ManaBloom.Kind;

final class Seasons {
    static void special(ServerLevel l, BlockPos p,String mate,Kind child,int rate){
        var block=BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(Bridge.ID,mate));
        if(block==Blocks.AIR)return;
        for(var d:Direction.Plane.HORIZONTAL){
            var q=p.relative(d);
            if(!l.hasChunkAt(q)||!l.getBlockState(q).is(block)||l.hasNeighborSignal(q)||!Greenhouse.roll(l,p,q,rate))continue;
            var state=ManaBloom.plants.stream().map(b->b.get()).filter(b->b.kind==child).findFirst().orElseThrow().defaultBlockState();
            var places=new ArrayList<BlockPos>();
            for(var a:BlockPos.betweenClosed(p.offset(-1,0,-1),p.offset(1,0,1)))
                if(l.hasChunkAt(a)&&l.isEmptyBlock(a)&&state.canSurvive(l,a))places.add(a.immutable());
            if(!places.isEmpty()){
                var at=places.get(l.getRandom().nextInt(places.size()));
                if(l.setBlockAndUpdate(at,state))FlowerDust.active(l,at);
            }
        }
    }

    static void shield(ManaBloom f,ServerLevel l,BlockPos p){
        if(f.mana+250>BloomRules.CAPACITY)return;
        for(var shot:l.getEntitiesOfClass(Projectile.class,new AABB(p).inflate(4,3,4))){
            if(!(shot.getOwner() instanceof Enemy)||!shot.isAlive()||shot.getDeltaMovement().lengthSqr()<.0001)continue;
            shot.discard();
            f.mana+=250;
            f.setChanged();
            FlowerDust.active(l,p);
            if(f.mana+250>BloomRules.CAPACITY)break;
        }
    }

    static int tick(ManaBloom f,ServerLevel l,BlockPos p,Kind k,AABB area,int room,boolean night){
        switch(k){
            case SCARLET -> {
                if(!night)return 0;
                int rate=Math.floorMod(l.getOverworldClockTime()/24000L,8L)==0?480:240,n=0;
                for(var m:l.getEntitiesOfClass(Mob.class,area)){
                    if(n+rate>room)break;
                    if(m instanceof Enemy && m.isAlive() && m.hurtServer(l,l.damageSources().magic(),rate==480?5:3))n+=rate;
                }
                return n;
            }
            case WINTER -> {
                for(var m:l.getEntitiesOfClass(Mob.class,area))if(m instanceof Enemy && m.isAlive()){
                    m.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,30,5,false,false));
                    if(m.canFreeze())m.setTicksFrozen(Math.max(m.getTicksFrozen(),m.getTicksRequiredToFreeze()+25));
                }
                if(room<180||!Hybrids.fuel(f,l,area,true))return 0;
                int used=Math.min(8,Math.min(f.xpReserve,room/180));
                f.xpReserve-=used;
                return used*180;
            }
            case DEVOUR -> {
                int units=Math.min(2,room/400);
                if(units>0 && AuraHelper.getFlux(l,p)>=1)return (int)(400*AuraHelper.drainFlux(l,p,units,false));
            }
            case ETERNAL -> {
                if((l.getGameTime()-f.born)%80!=0)return 0;
                int boosts=0;
                for(var q:BlockPos.withinManhattan(p,3,1,3)){
                    if(!l.hasChunkAt(q)||!(l.getBlockEntity(q) instanceof ManaBloom b)||b.born<0||
                        b.lastBoost+80>l.getGameTime()||l.hasNeighborSignal(q)||!(b.getBlockState().getBlock() instanceof ManaBloom.Plant plant))continue;
                    switch(plant.kind){
                        case ETERNAL,CHRONO,REVIVAL,PREDATOR,HEART,OBLIVION,ORCHID -> {continue;}
                        default -> {}
                    }
                    b.lastBoost=l.getGameTime();
                    var at=q.immutable();
                    if(plant.kind.magic()) MagicFlowers.tick(b,l,at,plant.kind,21);
                    else {b.generate(l,at,plant);if(b.mana>0)b.transfer(l,at);}
                    if(++boosts>=8)break;
                }
                if(boosts>0)FlowerDust.active(l,p);
            }
            case OBLIVION -> {
                if((l.getGameTime()-f.born)%100!=0)return 0;
                for(var player:l.getEntitiesOfClass(ServerPlayer.class,area)){
                    if(player.isSpectator())continue;
                    var wings=VisWings.worn(player);
                    if(wings.isEmpty()||VisWings.charge(wings)>VisWings.CAP-500)continue;
                    for(var q:BlockPos.withinManhattan(p,4,2,4)){
                        if(!l.hasChunkAt(q)||!l.mayInteract(player,q)||!l.getWorldBorder().isWithinBounds(q))continue;
                        var s=l.getBlockState(q);
                        if(s.hasBlockEntity())continue;
                        var block=s.getBlock();
                        if(!(block instanceof BlockTaintFibre || block instanceof BlockTaintSoil))continue;
                        if(l.setBlockAndUpdate(q,block instanceof BlockTaintSoil?Blocks.DIRT.defaultBlockState():Blocks.AIR.defaultBlockState())){
                            VisWings.set(wings,VisWings.charge(wings)+500);
                            FlowerDust.active(l,p);
                            return 0;
                        }
                    }
                }
            }
            default -> {}
        }
        return 0;
    }
}
