package dev.bt;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.content.essentia.jar.AbstractBlockEntityJar;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Direction.Plane;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class Hybrids {
   static final List<Hybrids.Pair> pairs = List.of(
      new Hybrids.Pair(ManaBloom.Kind.SNOW, ManaBloom.Kind.MOON, ManaBloom.Kind.ICE, 50),
      new Hybrids.Pair(ManaBloom.Kind.VIS, ManaBloom.Kind.FLUX, ManaBloom.Kind.PURE, 30),
      new Hybrids.Pair(ManaBloom.Kind.BLOOD, ManaBloom.Kind.VOID, ManaBloom.Kind.RED, 30),
      new Hybrids.Pair(ManaBloom.Kind.CHRONO, ManaBloom.Kind.XP, ManaBloom.Kind.LILY, 30),
      new Hybrids.Pair(ManaBloom.Kind.REVIVAL, ManaBloom.Kind.XP, ManaBloom.Kind.HEART, 10),
      new Hybrids.Pair(ManaBloom.Kind.MOON, ManaBloom.Kind.VOID, ManaBloom.Kind.ECLIPSE, 50),
      new Hybrids.Pair(ManaBloom.Kind.ESSENTIA, ManaBloom.Kind.VIS, ManaBloom.Kind.ROSE, 10),
      new Hybrids.Pair(ManaBloom.Kind.STAR, ManaBloom.Kind.BOTH, ManaBloom.Kind.ANCIENT, 5)
   );

   static void cross(ManaBloom var0, ServerLevel var1, BlockPos var2, ManaBloom.Plant var3) {
      for (Direction var5 : Plane.HORIZONTAL) {
         BlockPos var6 = var2.relative(var5);
         if (var1.hasChunkAt(var6)
            && !var1.hasNeighborSignal(var6)
            && var1.getBlockEntity(var6) instanceof ManaBloom var7
            && var7.born >= 0L
            && var7.getBlockState().getBlock() instanceof ManaBloom.Plant var8) {
            for (Hybrids.Pair var10 : pairs) {
               if ((var3.kind == var10.a || var3.kind == var10.b)
                  && (var3.kind == var10.a ? var10.b : var10.a) == var8.kind
                  && var0.born >= var7.born
                  && (var0.born != var7.born || var3.kind == var10.a)
                  && (var10.child != ManaBloom.Kind.ANCIENT || Math.max(var0.balanceUntil, var7.balanceUntil) > var1.getGameTime())
                  && Greenhouse.roll(var1, var2, var6, var10.perThousand)) {
                  BlockState var11 = ManaBloom.plants
                     .stream()
                     .map(var0x -> (ManaBloom.Plant)var0x.get())
                     .filter(var1x -> var1x.kind == var10.child)
                     .findFirst()
                     .orElseThrow()
                     .defaultBlockState();
                  ArrayList var12 = new ArrayList();

                  for (BlockPos var14 : BlockPos.betweenClosed(var2.offset(-1, 0, -1), var2.offset(1, 0, 1))) {
                     if (var1.hasChunkAt(var14) && var1.isEmptyBlock(var14) && var11.canSurvive(var1, var14)) {
                        var12.add(var14.immutable());
                     }
                  }

                  if (!var12.isEmpty()) {
                     BlockPos var17 = (BlockPos)var12.get(var1.random.nextInt(var12.size()));
                     if (var1.setBlockAndUpdate(var17, var11)) {
                        FlowerDust.active(var1, var17);
                     }
                  }
               }
            }
         }
      }
   }

   static int tick(ManaBloom var0, ServerLevel var1, BlockPos var2, ManaBloom.Kind var3, int var4) {
      boolean var5 = var1.dimensionType().hasSkyLight() && !var1.dimensionType().hasFixedTime() && MagicRules.night(var1.getDayTime());
      AABB var6 = new AABB(var2).inflate(4.0, 2.0, 4.0);
      switch (var3) {
         case ICE:
            if (var1.dimensionType().hasSkyLight() && !var1.dimensionType().hasFixedTime()) {
               boolean var20 = var1.isRaining() && var1.canSeeSky(var2) && ((Biome)var1.getBiome(var2).value()).coldEnoughToSnow(var2);
               int var25 = var20 ? 600 : 300;
               if (var5 && var1.canSeeSky(var2)) {
                  var0.moonlight = Math.min(600000, var0.moonlight + var25);
                  var0.setChanged();
                  return 0;
               }

               if (!var1.isDay()) {
                  return 0;
               }

               int var30 = Math.min(var0.moonlight, Math.min(var4, var25));
               var0.moonlight -= var30;
               return var30;
            }

            return 0;
         case PURE:
            if (var4 >= 200 && !(AuraHelper.getFlux(var1, var2) < 1.0F)) {
               float var19 = AuraHelper.drainFlux(var1, var2, 1.0F, false);
               if (var19 > 0.0F && AuraHelper.canAcceptVis(var1, var2, 0.5F)) {
                  AuraHelper.addVis(var1, var2, var19 * 0.5F);
               }

               return (int)(var19 * 200.0F);
            }

            return 0;
         case ECLIPSE:
            int var18 = var1.getMoonPhase() % 4;
            return var5 && var1.canSeeSky(var2) ? Math.min(var4, var18 == 0 ? 450 : (var18 == 2 ? 150 : 225)) : 0;
         case ROSE:
            if (var4 < 300) {
               return 0;
            } else {
               for (Direction var34 : Direction.values()) {
                  BlockPos var11 = var2.relative(var34);
                  if (var1.hasChunkAt(var11) && var1.getBlockEntity(var11) instanceof AbstractBlockEntityJar var12 && var12.amount() >= 1) {
                     for (Holder var14 : var12.getContents(var1.registryAccess()).aspects()) {
                        if (var12.drain(var14, 1)) {
                           var12.setChanged();
                           if (AuraHelper.canAcceptVis(var1, var2, 1.0F)) {
                              AuraHelper.addVis(var1, var2, 1.0F);
                           }

                           var1.sendParticles(
                              FlowerDust.dust(((IAspect)var14.value()).color() & 16777215, 0.85F),
                              var2.getX() + 0.5,
                              var2.getY() + 0.8,
                              var2.getZ() + 0.5,
                              3,
                              0.18,
                              0.1,
                              0.18,
                              0.01
                           );
                           return 300;
                        }
                     }
                  }
               }
            }
         default:
            return 0;
         case HEART:
         case LILY:
            if ((var3 != ManaBloom.Kind.LILY || var4 >= 50) && fuel(var0, var1, var6, var4 >= 100 || var3 == ManaBloom.Kind.LILY)) {
               if (var3 != ManaBloom.Kind.HEART) {
                  for (BlockPos var23 : BlockPos.betweenClosed(var2.offset(-2, -2, -2), var2.offset(2, 2, 2))) {
                     if (var1.hasChunkAt(var23)
                        && var1.getBlockEntity(var23) instanceof Machines var28
                        && !var1.hasNeighborSignal(var23)
                        && var28.boostTick != var1.getGameTime() / 20L) {
                        var28.boostTick = var1.getGameTime() / 20L;
                        var28.run(var1, var23.immutable());
                     }
                  }
               } else {
                  for (LivingEntity var22 : var1.getEntitiesOfClass(LivingEntity.class, var6)) {
                     if (var22.isAlive()
                        && !var22.isSpectator()
                        && (
                           var22 instanceof ServerPlayer
                              || var22 instanceof TamableAnimal var26 && var26.isTame()
                              || var22 instanceof AbstractHorse var32 && var32.isTamed()
                        )) {
                        var var27 = var22.getActiveEffects()
                           .stream()
                           .map(var0x -> var0x.getEffect())
                           .filter(var0x -> ((MobEffect)var0x.value()).getCategory() == MobEffectCategory.HARMFUL)
                           .toList();
                        if (!var27.isEmpty() || !(var22.getHealth() >= var22.getMaxHealth())) {
                           var27.forEach(var22::removeEffect);
                           var22.heal(4.0F);
                           var0.xpReserve--;
                           var0.setChanged();
                           FlowerDust.active(var1, var2);
                           return 0;
                        }
                     }
                  }

                  if (var4 < 100) {
                     return 0;
                  }
               }

               var0.xpReserve--;
               var0.setChanged();
               return var3 == ManaBloom.Kind.LILY ? 50 : 100;
            }

            return 0;
         case RED:
         case ANCIENT:
            int var7 = 0;
            if (var3 == ManaBloom.Kind.ANCIENT) {
               if (AuraHelper.canAcceptVis(var1, var2, 1.0F)) {
                  AuraHelper.addVis(var1, var2, 1.0F);
               }

               if (var5) {
                  var7 = Math.min(var4, 300);
               }

               if (var4 - var7 >= 150 && fuel(var0, var1, var6, true)) {
                  int var8 = Math.min(10, Math.min(var0.xpReserve, (var4 - var7) / 150));
                  var0.xpReserve -= var8;
                  var7 += var8 * 150;
               }
            }

            for (Mob var9 : var1.getEntitiesOfClass(Mob.class, var6)) {
               if (var4 - var7 < 200) {
                  break;
               }

               if (var9 instanceof Enemy && var9.isAlive() && !(var9 instanceof TamableAnimal var10 && var10.isTame())) {
                  if (var3 == ManaBloom.Kind.RED) {
                     Vec3 var31 = var2.getCenter().subtract(var9.position()).normalize().scale(0.28);
                     var9.push(var31.x, 0.0, var31.z);
                  }

                  if (var9.hurt(var1.damageSources().magic(), var3 == ManaBloom.Kind.RED ? 3.0F : 4.0F)) {
                     var7 += var3 == ManaBloom.Kind.RED && !var9.isAlive() ? 800 : 200;
                  }
               }
            }

            return Math.min(var4, var7);
      }
   }

   static boolean fuel(ManaBloom var0, ServerLevel var1, AABB var2, boolean var3) {
      if (var0.xpReserve > 0) {
         return true;
      } else if (!var3) {
         return false;
      } else {
         for (ExperienceOrb var5 : var1.getEntitiesOfClass(ExperienceOrb.class, var2)) {
            if (var5.isAlive() && var5.getValue() >= 1) {
               CompoundTag var6 = var5.saveWithoutId(new CompoundTag());
               int var7 = var6.getInt("Count");
               var0.xpReserve = var5.getValue();
               if (var7 <= 1) {
                  var5.discard();
               } else {
                  var6.putInt("Count", var7 - 1);
                  var5.load(var6);
               }

               var0.setChanged();
               return true;
            }
         }

         return false;
      }
   }

   record Pair(ManaBloom.Kind a, ManaBloom.Kind b, ManaBloom.Kind child, int perThousand) {
   }
}
