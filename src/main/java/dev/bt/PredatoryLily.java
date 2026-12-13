package dev.bt;

import java.util.Iterator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

final class PredatoryLily {
   private static final ThreadLocal<PredatoryLily.Hunt> current = new ThreadLocal<>();

   static void tick(ServerLevel var0, BlockPos var1) {
      Vec3 var2 = var1.getCenter();
      AABB var3 = new AABB(var1).inflate(4.0, 2.0, 4.0);
      Mob var4 = null;
      double var5 = Double.MAX_VALUE;
      boolean var7 = false;

      for (Mob var9 : var0.getEntitiesOfClass(Mob.class, var3)) {
         if (var9 instanceof Enemy && var9.isAlive() && !(var9 instanceof TamableAnimal var10 && var10.isTame())) {
            Vec3 var16 = var9.getBoundingBox().getCenter();
            if (var0.clip(new ClipContext(var2, var16, Block.COLLIDER, Fluid.NONE, var9)).getType() == Type.MISS) {
               if (!var7) {
                  if (!MagicFlowers.spend(var0, var1, 100)) {
                     return;
                  }

                  var7 = true;
                  FlowerDust.active(var0, var1);
               }

               Vec3 var11 = var2.subtract(var16);
               if (var11.horizontalDistanceSqr() > 0.5) {
                  Vec3 var12 = var11.normalize().scale(0.48);
                  var9.push(var12.x, 0.08, var12.z);
               }

               if (var11.lengthSqr() < var5) {
                  var5 = var11.lengthSqr();
                  var4 = var9;
               }
            }
         }
      }

      if (var4 != null) {
         current.set(new PredatoryLily.Hunt(var0, var1, var4));

         try {
            var4.hurt(var0.damageSources().magic(), 5.0F);
         } finally {
            current.remove();
         }
      }
   }

   static void drops(LivingDropsEvent var0) {
      PredatoryLily.Hunt var1 = current.get();
      if (var1 != null && var0.getEntity() == var1.target()) {
         ServerLevel var2 = var1.level();

         for (Direction var6 : Direction.values()) {
            BlockPos var7 = var1.pos().relative(var6);
            if (var2.hasChunkAt(var7)) {
               BlockState var8 = var2.getBlockState(var7);
               if (var8.getBlock() instanceof ChestBlock var9) {
                  Container var15 = ChestBlock.getContainer(var9, var8, var2, var7, false);
                  if (var15 != null) {
                     InvWrapper var11 = new InvWrapper(var15);
                     Iterator var12 = var0.getDrops().iterator();

                     while (var12.hasNext()) {
                        ItemEntity var13 = (ItemEntity)var12.next();
                        ItemStack var14 = ItemHandlerHelper.insertItemStacked(var11, var13.getItem().copy(), false);
                        if (var14.isEmpty()) {
                           var12.remove();
                        } else {
                           var13.setItem(var14);
                        }
                     }

                     if (var0.getDrops().isEmpty()) {
                        return;
                     }
                  }
               }
            }
         }
      }
   }

   record Hunt(ServerLevel level, BlockPos pos, Mob target) {
   }
}
