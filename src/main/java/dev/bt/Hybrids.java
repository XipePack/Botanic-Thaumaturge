package dev.bt;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.phys.AABB;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.content.essentia.jar.AbstractBlockEntityJar;
import dev.bt.ManaBloom.Kind;
import static dev.bt.ManaBloom.Kind.*;

final class Hybrids {
    record Pair(Kind a,Kind b,Kind child,int perThousand){}
    static final List<Pair> pairs=List.of(
        new Pair(SNOW,MOON,ICE,50),
        new Pair(VIS,FLUX,PURE,30),
        new Pair(BLOOD,VOID,RED,30),
        new Pair(CHRONO,XP,LILY,30),
        new Pair(REVIVAL,XP,HEART,10),
        new Pair(MOON,VOID,ECLIPSE,50),
        new Pair(ESSENTIA,VIS,ROSE,10),
        new Pair(STAR,BOTH,ANCIENT,5),
        new Pair(BLOOD,MOON,SCARLET,40),
        new Pair(SNOW,XP,WINTER,40),
        new Pair(LILY,ECLIPSE,ETERNAL,10),
        new Pair(BOTH,DEVOUR,OBLIVION,10));

    static void cross(ManaBloom flower,ServerLevel l,BlockPos p,ManaBloom.Plant plant){
        for(var d:Direction.Plane.HORIZONTAL){
            var q=p.relative(d);
            if(!l.hasChunkAt(q)||l.hasNeighborSignal(q)||!(l.getBlockEntity(q) instanceof ManaBloom mate)
                || mate.born<0 || !(mate.getBlockState().getBlock() instanceof ManaBloom.Plant other))continue;
            for(var pair:pairs){
                if(plant.kind!=pair.a && plant.kind!=pair.b)continue;
                if((plant.kind==pair.a?pair.b:pair.a)!=other.kind)continue;
                // The younger parent rolls, with the first listed parent breaking ties.
                if(flower.born<mate.born || flower.born==mate.born && plant.kind!=pair.a)continue;
                if(pair.child==ANCIENT && Math.max(flower.balanceUntil,mate.balanceUntil)<=l.getGameTime())continue;
                if(!Greenhouse.roll(l,p,q,pair.perThousand))continue;
                var state=ManaBloom.plants.stream().map(b->b.get()).filter(b->b.kind==pair.child).findFirst().orElseThrow().defaultBlockState();
                var spots=new ArrayList<BlockPos>();
                for(var pos:BlockPos.betweenClosed(p.offset(-1,0,-1),p.offset(1,0,1)))
                    if(l.hasChunkAt(pos)&&l.isEmptyBlock(pos)&&state.canSurvive(l,pos))spots.add(pos.immutable());
                if(spots.isEmpty())continue;
                var at=spots.get(l.random.nextInt(spots.size()));
                if(l.setBlockAndUpdate(at,state))FlowerDust.active(l,at);
            }
        }
    }

    static int tick(ManaBloom f,ServerLevel l,BlockPos p,Kind k,int room){
        boolean night=l.dimensionType().hasSkyLight()&&!l.dimensionType().hasFixedTime()&&MagicRules.night(l.getDayTime());
        var area=new AABB(p).inflate(4,2,4);
        switch(k){
            case ICE -> {
                if(!l.dimensionType().hasSkyLight()||l.dimensionType().hasFixedTime())return 0;
                boolean snow=l.isRaining()&&l.canSeeSky(p)&&l.getBiome(p).value().coldEnoughToSnow(p);
                int rate=snow?600:300;
                if(night && l.canSeeSky(p)){
                    f.moonlight=Math.min(600000,f.moonlight+rate);
                    f.setChanged();
                    return 0;
                }
                if(!l.isDay())return 0;
                int n=Math.min(f.moonlight,Math.min(room,rate));
                f.moonlight-=n;
                return n;
            }
            case PURE -> {
                if(room<200||AuraHelper.getFlux(l,p)<1)return 0;
                float taken=AuraHelper.drainFlux(l,p,1,false);
                if(taken>0 && AuraHelper.canAcceptVis(l,p,.5f))AuraHelper.addVis(l,p,taken*.5f);
                return (int)(taken*200);
            }
            case ECLIPSE -> {
                int phase=l.getMoonPhase()%4;
                return night&&l.canSeeSky(p)?Math.min(room,phase==0?450:phase==2?150:225):0;
            }
            case ROSE -> {
                if(room<300)return 0;
                for(var d:Direction.values()){
                    var q=p.relative(d);
                    if(!l.hasChunkAt(q)||!(l.getBlockEntity(q) instanceof AbstractBlockEntityJar jar)||jar.amount()<1)continue;
                    for(var a:jar.getContents(l.registryAccess()).aspects())if(jar.drain(a,1)){
                        jar.setChanged();
                        if(AuraHelper.canAcceptVis(l,p,1))AuraHelper.addVis(l,p,1);
                        l.sendParticles(FlowerDust.dust(a.value().color()&0xffffff,.85f),p.getX()+.5,p.getY()+.8,p.getZ()+.5,3,.18,.1,.18,.01);
                        return 300;
                    }
                }
            }
            case HEART,LILY -> {
                if(k==LILY && room<50 || !fuel(f,l,area,room>=100||k==LILY))return 0;
                if(k==HEART){
                    for(var e:l.getEntitiesOfClass(LivingEntity.class,area)){
                        if(!e.isAlive()||e.isSpectator()||!(e instanceof ServerPlayer || e instanceof TamableAnimal pet && pet.isTame() || e instanceof net.minecraft.world.entity.animal.horse.AbstractHorse h && h.isTamed()))continue;
                        var bad=e.getActiveEffects().stream().map(m->m.getEffect()).filter(m->m.value().getCategory()==MobEffectCategory.HARMFUL).toList();
                        if(bad.isEmpty()&&e.getHealth()>=e.getMaxHealth())continue;
                        bad.forEach(e::removeEffect);
                        e.heal(4);
                        f.xpReserve--;f.setChanged();FlowerDust.active(l,p);
                        return 0;
                    }
                    if(room<100)return 0;
                }else{
                    for(var q:BlockPos.betweenClosed(p.offset(-2,-2,-2),p.offset(2,2,2)))
                        if(l.hasChunkAt(q)&&l.getBlockEntity(q) instanceof Machines machine&&!l.hasNeighborSignal(q)
                            && machine.boostTick!=l.getGameTime()/20){
                            machine.boostTick=l.getGameTime()/20;
                            machine.run(l,q.immutable());
                        }
                }
                f.xpReserve--;f.setChanged();
                return k==LILY?50:100;
            }
            case RED,ANCIENT -> {
                int n=0;
                if(k==ANCIENT){
                    if(AuraHelper.canAcceptVis(l,p,1))AuraHelper.addVis(l,p,1);
                    if(night)n=Math.min(room,300);
                    if(room-n>=150 && fuel(f,l,area,true)){
                        int used=Math.min(10,Math.min(f.xpReserve,(room-n)/150));
                        f.xpReserve-=used;n+=used*150;
                    }
                }
                for(var e:l.getEntitiesOfClass(Mob.class,area)){
                    if(room-n<200)break;
                    if(!(e instanceof Enemy)||!e.isAlive()||e instanceof TamableAnimal pet&&pet.isTame())continue;
                    if(k==RED){
                        var pull=p.getCenter().subtract(e.position()).normalize().scale(.28);
                        e.push(pull.x,0,pull.z);
                    }
                    if(e.hurt(l.damageSources().magic(),k==RED?3:4))n+=k==RED&&!e.isAlive()?800:200;
                }
                return Math.min(room,n);
            }
            default -> {return Seasons.tick(f,l,p,k,area,room,night);}
        }
        return 0;
    }
    static boolean fuel(ManaBloom f,ServerLevel l,AABB area,boolean collect){
        if(f.xpReserve>0)return true;
        if(!collect)return false;
        for(var orb:l.getEntitiesOfClass(ExperienceOrb.class,area)){
            if(!orb.isAlive()||orb.getValue()<1)continue;
            var t=orb.saveWithoutId(new CompoundTag());
            int count=t.getInt("Count");
            f.xpReserve=orb.getValue();
            if(count<=1)orb.discard();
            else {t.putInt("Count",count-1);orb.load(t);}
            f.setChanged();
            return true;
        }
        return false;
    }
}

