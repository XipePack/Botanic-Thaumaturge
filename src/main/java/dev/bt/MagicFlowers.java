package dev.bt;

import com.leclowndu93150.thaumaturge.api.aspect.*;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.content.essentia.jar.AbstractBlockEntityJar;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.*;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import velrondevs.botania.api.mana.ManaPool;
import dev.bt.ManaBloom.Kind;

final class MagicFlowers {
    static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,MagicFlowers::rescue);
    }

    static void tick(ManaBloom flower,ServerLevel l,BlockPos p,Kind kind,long age) {
        if(kind==Kind.REVIVAL) return;
        if(kind==Kind.PREDATOR){PredatoryLily.tick(l,p);return;}
        if(kind==Kind.CHRONO) {
            if(accelerate(l,p)) sparkle(l,p);
            return;
        }
        if(flower.mana>0) flower.transfer(l,p);
        int room=BloomRules.CAPACITY-flower.mana;
        int made=0;
        switch(kind) {
            case VIS -> {
                if(room>=200 && AuraHelper.getVis(l,p)>=AuraHelper.getAuraBase(l,p)*.25f+1)
                    made=(int)(200*AuraHelper.drainVis(l,p,1,false));
            }
            case ESSENTIA -> made=jar(l,p,room);
            case FLUX -> {
                if(flower.infectedUntil>l.getGameTime()) {
                    l.sendParticles(ParticleTypes.WITCH,p.getX()+.5,p.getY()+.8,p.getZ()+.5,4,.2,.2,.2,0);
                } else if(room<300 && AuraHelper.getFlux(l,p)>0 && l.getRandom().nextInt(20)==0) {
                    flower.infectedUntil=l.getGameTime()+1200;
                    flower.setChanged();
                } else if(room>=300 && AuraHelper.getFlux(l,p)>=1) {
                    made=(int)(300*AuraHelper.drainFlux(l,p,1,false));
                }
            }
            case SNOW -> made=MagicRules.frost(l.getBiome(p).is(net.neoforged.neoforge.common.Tags.Biomes.IS_SNOWY),room);
            case MOON -> {
                if(l.dimensionType().hasSkyLight() && !l.dimensionType().hasFixedTime()
                   && MagicRules.night(l.getOverworldClockTime()) && l.canSeeSky(p)) {
                    made=Math.min(room,MagicRules.moon(((int)Math.floorMod(l.getOverworldClockTime()/24000L,8L))));
                    int interval=flower.balanceUntil>l.getGameTime()?600:1200;
                    if(age%interval==0 && ((int)Math.floorMod(l.getOverworldClockTime()/24000L,8L))==0) cross(l,p,interval);
                }
            }
            case VOID -> made=recycle(l,p,room);
            case STAR -> {
                made=Math.min(room,250);
                if(AuraHelper.canAcceptVis(l,p,1)) AuraHelper.addVis(l,p,1);
            }
            default -> made=Hybrids.tick(flower,l,p,kind,room);
        }
        if(made>0) {
            flower.mana+=made;
            flower.setChanged();
            flower.transfer(l,p);
            sparkle(l,p);
        }
    }

    static int depth(IAspect a,int limit) {
        if(limit==0 || a.isPrimal()) return 0;
        int n=0;
        for(var part:a.components()) n=Math.max(n,1+depth(part.value(),limit-1));
        return n;
    }

    static int jar(ServerLevel l,BlockPos p,int room) {
        for(Direction d:Direction.values()) {
            var q=p.relative(d);
            if(!l.hasChunkAt(q)) continue;
            if(l.getBlockEntity(q) instanceof Machines.Reservoir tank) {
                int value=tank.feed(room);
                if(value>0) return value;
            }
            if(!(l.getBlockEntity(q) instanceof AbstractBlockEntityJar jar) || jar.amount()<1) continue;
            for(var aspect:jar.getContents(l.registryAccess()).aspects()) {
                int value=150*(1+depth(aspect.value(),6));
                if(room>=value && jar.drain(aspect,1)) {
                    jar.setChanged();
                    return value;
                }
            }
        }
        return 0;
    }

    static int recycle(ServerLevel l,BlockPos p,int room) {
        for(var e:l.getEntitiesOfClass(ItemEntity.class,new AABB(p).inflate(.5))) {
            if(!e.isAlive() || !(e.getOwner() instanceof ServerPlayer) || e.getAge()<60) continue;
            var stack=e.getItem();
            int value=MagicRules.recycle(AspectIndexAccess.of(stack.copyWithCount(1)).totalAmount());
            if(value==0 || value>room) continue;
            if(stack.getCount()==1) e.discard();
            else e.setItem(stack.copyWithCount(stack.getCount()-1));
            return value;
        }
        return 0;
    }

    static boolean spend(ServerLevel l,BlockPos p,int cost) {
        for(var q:BlockPos.withinManhattan(p,3,3,3)) {
            if(q.distManhattan(p)>3) break;
            if(l.hasChunkAt(q) && l.getBlockEntity(q) instanceof ManaPool pool && pool.getCurrentMana()>=cost) {
                pool.receiveMana(-cost);
                l.getBlockEntity(q).setChanged();
                return true;
            }
        }
        return false;
    }

    static boolean accelerate(ServerLevel l,BlockPos p) {
        var targets=new java.util.ArrayList<BlockPos>();
        for(var cursor:BlockPos.betweenClosed(p.offset(-2,-1,-2),p.offset(2,1,2))) {
            if(!l.hasChunkAt(cursor)) continue;
            var s=l.getBlockState(cursor);
            if(s.getBlock() instanceof CropBlock crop && !crop.isMaxAge(s)
                || s.hasBlockEntity() && (l.getBlockEntity(cursor) instanceof AbstractFurnaceBlockEntity
                || l.getBlockEntity(cursor) instanceof BrewingStandBlockEntity)) targets.add(cursor.immutable());
        }
        if(targets.isEmpty() || !spend(l,p,100)) return false;
        for(var q:targets) {
            var s=l.getBlockState(q);
            if(s.getBlock() instanceof CropBlock) s.randomTick(l,q,l.getRandom());
            else for(int i=0;i<20;i++) {
                var state=l.getBlockState(q);
                if(l.getBlockEntity(q) instanceof AbstractFurnaceBlockEntity furnace)
                    AbstractFurnaceBlockEntity.serverTick(l,q,state,furnace);
                else if(l.getBlockEntity(q) instanceof BrewingStandBlockEntity stand)
                    BrewingStandBlockEntity.serverTick(l,q,state,stand);
                else break;
            }
        }
        return true;
    }

    static void cross(ServerLevel l,BlockPos p,int interval) {
        for(var d:Direction.Plane.HORIZONTAL) {
            var q=p.relative(d);
            if(!l.hasChunkAt(q) || !l.canSeeSky(q) || !(l.getBlockEntity(q) instanceof ManaBloom mate)
               || !(mate.getBlockState().getBlock() instanceof ManaBloom.Plant plant)
               || plant.kind!=Kind.VIS || mate.born<0 || l.getGameTime()-mate.born<interval
               || l.hasNeighborSignal(q) || !Greenhouse.roll(l,p,q,50)) continue;
            var star=ManaBloom.plants.stream().map(b->b.get()).filter(b->b.kind==Kind.STAR)
                .findFirst().orElseThrow().defaultBlockState();
            for(var pos:BlockPos.betweenClosed(p.offset(-1,0,-1),p.offset(1,0,1))) {
                if(l.hasChunkAt(pos) && l.isEmptyBlock(pos) && star.canSurvive(l,pos)) {
                    l.setBlockAndUpdate(pos.immutable(),star);
                    sparkle(l,pos);
                    return;
                }
            }
        }
    }

    static void rescue(LivingDeathEvent e) {
        if(!(e.getEntity() instanceof ServerPlayer player) || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        var l=player.level();
        var center=player.blockPosition();
        for(var p:BlockPos.withinManhattan(center,5,5,5)) {
            if(center.distSqr(p)>25 || !l.hasChunkAt(p) || !(l.getBlockState(p).getBlock() instanceof ManaBloom.Plant plant)
                || plant.kind!=Kind.REVIVAL || l.hasNeighborSignal(p) || !spend(l,p,100000)) continue;
            e.setCanceled(true);
            player.setHealth(Math.min(10,player.getMaxHealth()));
            player.clearFire();
            player.resetFallDistance();
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION,200,1));
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE,200));
            l.broadcastEntityEvent(player,(byte)35);
            sparkle(l,p);
            return;
        }
    }

    static void sparkle(ServerLevel l,BlockPos p) {
        FlowerDust.active(l,p);
    }
}


