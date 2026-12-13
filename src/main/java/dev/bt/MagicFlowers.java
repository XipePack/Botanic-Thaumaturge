package dev.bt;

import com.leclowndu93150.thaumaturge.api.aspect.AspectIndexAccess;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.content.essentia.jar.AbstractBlockEntityJar;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags.Biomes;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import velrondevs.botania.api.mana.ManaPool;

final class MagicFlowers {
   static void register() {
      NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, MagicFlowers::rescue);
   }

   static void tick(ManaBloom var0, ServerLevel var1, BlockPos var2, ManaBloom.Kind var3, long var4) {
      if (var3 != ManaBloom.Kind.REVIVAL) {
         if (var3 == ManaBloom.Kind.PREDATOR) {
            PredatoryLily.tick(var1, var2);
         } else if (var3 == ManaBloom.Kind.CHRONO) {
            if (accelerate(var1, var2)) {
               sparkle(var1, var2);
            }
         } else {
            if (var0.mana > 0) {
               var0.transfer(var1, var2);
            }

            int var6 = 1000000 - var0.mana;
            int var7 = 0;
            switch (var3) {
               case VIS:
                  if (var6 >= 200 && AuraHelper.getVis(var1, var2) >= AuraHelper.getAuraBase(var1, var2) * 0.25F + 1.0F) {
                     var7 = (int)(200.0F * AuraHelper.drainVis(var1, var2, 1.0F, false));
                  }
                  break;
               case ESSENTIA:
                  var7 = jar(var1, var2, var6);
                  break;
               case FLUX:
                  if (var0.infectedUntil > var1.getGameTime()) {
                     var1.sendParticles(ParticleTypes.WITCH, var2.getX() + 0.5, var2.getY() + 0.8, var2.getZ() + 0.5, 4, 0.2, 0.2, 0.2, 0.0);
                  } else if (var6 < 300 && AuraHelper.getFlux(var1, var2) > 0.0F && var1.random.nextInt(20) == 0) {
                     var0.infectedUntil = var1.getGameTime() + 1200L;
                     var0.setChanged();
                  } else if (var6 >= 300 && AuraHelper.getFlux(var1, var2) >= 1.0F) {
                     var7 = (int)(300.0F * AuraHelper.drainFlux(var1, var2, 1.0F, false));
                  }
                  break;
               case SNOW:
                  var7 = MagicRules.frost(var1.getBiome(var2).is(Biomes.IS_SNOWY), var6);
                  break;
               case MOON:
                  if (var1.dimensionType().hasSkyLight() && !var1.dimensionType().hasFixedTime() && MagicRules.night(var1.getDayTime()) && var1.canSeeSky(var2)
                     )
                   {
                     var7 = Math.min(var6, MagicRules.moon(var1.getMoonPhase()));
                     int var8 = var0.balanceUntil > var1.getGameTime() ? 600 : 1200;
                     if (var4 % var8 == 0L && var1.getMoonPhase() == 0) {
                        cross(var1, var2, var8);
                     }
                  }
                  break;
               case VOID:
                  var7 = recycle(var1, var2, var6);
                  break;
               case STAR:
                  var7 = Math.min(var6, 250);
                  if (AuraHelper.canAcceptVis(var1, var2, 1.0F)) {
                     AuraHelper.addVis(var1, var2, 1.0F);
                  }
                  break;
               default:
                  var7 = Hybrids.tick(var0, var1, var2, var3, var6);
            }

            if (var7 > 0) {
               var0.mana += var7;
               var0.setChanged();
               var0.transfer(var1, var2);
               sparkle(var1, var2);
            }
         }
      }
   }

   static int depth(IAspect var0, int var1) {
      if (var1 != 0 && !var0.isPrimal()) {
         int var2 = 0;

         for (Holder var4 : var0.components()) {
            var2 = Math.max(var2, 1 + depth((IAspect)var4.value(), var1 - 1));
         }

         return var2;
      } else {
         return 0;
      }
   }

   static int jar(ServerLevel var0, BlockPos var1, int var2) {
      for (Direction var6 : Direction.values()) {
         BlockPos var7 = var1.relative(var6);
         if (var0.hasChunkAt(var7)) {
            if (var0.getBlockEntity(var7) instanceof Machines.Reservoir var8) {
               int var13 = var8.feed(var2);
               if (var13 > 0) {
                  return var13;
               }
            }

            if (var0.getBlockEntity(var7) instanceof AbstractBlockEntityJar var12 && var12.amount() >= 1) {
               for (Holder var10 : var12.getContents(var0.registryAccess()).aspects()) {
                  int var11 = 150 * (1 + depth((IAspect)var10.value(), 6));
                  if (var2 >= var11 && var12.drain(var10, 1)) {
                     var12.setChanged();
                     return var11;
                  }
               }
            }
         }
      }

      return 0;
   }

   static int recycle(ServerLevel var0, BlockPos var1, int var2) {
      for (ItemEntity var4 : var0.getEntitiesOfClass(ItemEntity.class, new AABB(var1).inflate(0.5))) {
         if (var4.isAlive() && var4.getOwner() instanceof ServerPlayer && var4.getAge() >= 60) {
            ItemStack var5 = var4.getItem();
            int var6 = MagicRules.recycle(AspectIndexAccess.of(var5.copyWithCount(1)).totalAmount());
            if (var6 != 0 && var6 <= var2) {
               if (var5.getCount() == 1) {
                  var4.discard();
               } else {
                  var4.setItem(var5.copyWithCount(var5.getCount() - 1));
               }

               return var6;
            }
         }
      }

      return 0;
   }

   static boolean spend(ServerLevel var0, BlockPos var1, int var2) {
      for (BlockPos var4 : BlockPos.withinManhattan(var1, 3, 3, 3)) {
         if (var4.distManhattan(var1) > 3) {
            break;
         }

         if (var0.hasChunkAt(var4) && var0.getBlockEntity(var4) instanceof ManaPool var5 && var5.getCurrentMana() >= var2) {
            var5.receiveMana(-var2);
            var0.getBlockEntity(var4).setChanged();
            return true;
         }
      }

      return false;
   }

   static boolean accelerate(ServerLevel var0, BlockPos var1) {
      var var2 = new ArrayList<BlockPos>();

      for (BlockPos var4 : BlockPos.betweenClosed(var1.offset(-2, -1, -2), var1.offset(2, 1, 2))) {
         if (var0.hasChunkAt(var4)) {
            BlockState var5 = var0.getBlockState(var4);
            if (var5.getBlock() instanceof CropBlock var6 && !var6.isMaxAge(var5)
               || var5.hasBlockEntity()
                  && (var0.getBlockEntity(var4) instanceof AbstractFurnaceBlockEntity || var0.getBlockEntity(var4) instanceof BrewingStandBlockEntity)) {
               var2.add(var4.immutable());
            }
         }
      }

      if (!var2.isEmpty() && spend(var0, var1, 100)) {
         for (BlockPos var12 : var2) {
            BlockState var13 = var0.getBlockState(var12);
            if (var13.getBlock() instanceof CropBlock) {
               var13.randomTick(var0, var12, var0.random);
            } else {
               for (int var14 = 0; var14 < 20; var14++) {
                  BlockState var15 = var0.getBlockState(var12);
                  if (var0.getBlockEntity(var12) instanceof AbstractFurnaceBlockEntity var9) {
                     AbstractFurnaceBlockEntity.serverTick(var0, var12, var15, var9);
                  } else {
                     if (!(var0.getBlockEntity(var12) instanceof BrewingStandBlockEntity var8)) {
                        break;
                     }

                     BrewingStandBlockEntity.serverTick(var0, var12, var15, var8);
                  }
               }
            }
         }

         return true;
      } else {
         return false;
      }
   }

   static void cross(ServerLevel var0, BlockPos var1, int var2) {
      for (Direction var4 : Plane.HORIZONTAL) {
         BlockPos var5 = var1.relative(var4);
         if (var0.hasChunkAt(var5)
            && var0.canSeeSky(var5)
            && var0.getBlockEntity(var5) instanceof ManaBloom var6
            && var6.getBlockState().getBlock() instanceof ManaBloom.Plant var7
            && var7.kind == ManaBloom.Kind.VIS
            && var6.born >= 0L
            && var0.getGameTime() - var6.born >= var2
            && !var0.hasNeighborSignal(var5)
            && Greenhouse.roll(var0, var1, var5, 50)) {
            BlockState var12 = ManaBloom.plants
               .stream()
               .map(var0x -> (ManaBloom.Plant)var0x.get())
               .filter(var0x -> var0x.kind == ManaBloom.Kind.STAR)
               .findFirst()
               .orElseThrow()
               .defaultBlockState();

            for (BlockPos var10 : BlockPos.betweenClosed(var1.offset(-1, 0, -1), var1.offset(1, 0, 1))) {
               if (var0.hasChunkAt(var10) && var0.isEmptyBlock(var10) && var12.canSurvive(var0, var10)) {
                  var0.setBlockAndUpdate(var10.immutable(), var12);
                  sparkle(var0, var10);
                  return;
               }
            }
         }
      }
   }

   static void rescue(LivingDeathEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && !var0.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
         ServerLevel var8 = var1.serverLevel();
         BlockPos var3 = var1.blockPosition();

         for (BlockPos var5 : BlockPos.withinManhattan(var3, 5, 5, 5)) {
            if (!(var3.distSqr(var5) > 25.0)
               && var8.hasChunkAt(var5)
               && var8.getBlockState(var5).getBlock() instanceof ManaBloom.Plant var6
               && var6.kind == ManaBloom.Kind.REVIVAL
               && !var8.hasNeighborSignal(var5)
               && spend(var8, var5, 100000)) {
               var0.setCanceled(true);
               var1.setHealth(Math.min(10.0F, var1.getMaxHealth()));
               var1.clearFire();
               var1.resetFallDistance();
               var1.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
               var1.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200));
               var8.broadcastEntityEvent(var1, (byte)35);
               sparkle(var8, var5);
               return;
            }
         }
      }
   }

   static void sparkle(ServerLevel var0, BlockPos var1) {
      FlowerDust.active(var0, var1);
   }
}
