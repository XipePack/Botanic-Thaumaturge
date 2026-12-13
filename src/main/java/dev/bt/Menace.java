package dev.bt;

import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

final class Menace extends Monster {
   final Spirits kind;
   int strength;
   int illusion;

   Menace(EntityType<? extends Menace> var1, Level var2, Spirits var3) {
      super(var1, var2);
      this.kind = var3;
      this.xpReward = var3 == Spirits.MITE ? 6 : 14;
      this.goalSelector.addGoal(0, new FloatGoal(this));
      this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.08, false));
      this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.85));
      this.targetSelector.addGoal(1, new NearestAttackableTargetGoal(this, Player.class, true));
   }

   void power(int var1) {
      this.strength = Math.clamp((long)var1, 0, 6);
      this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(4 + this.strength);
      this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.28 + this.strength * 0.012);
   }

   public void addAdditionalSaveData(CompoundTag var1) {
      super.addAdditionalSaveData(var1);
      var1.putInt("FluxPower", this.strength);
      var1.putInt("Illusion", this.illusion);
   }

   public void readAdditionalSaveData(CompoundTag var1) {
      super.readAdditionalSaveData(var1);
      if (this.kind == Spirits.MITE) {
         this.power(var1.getInt("FluxPower"));
      }

      this.illusion = var1.getInt("Illusion");
      if (this.illusion > 0) {
         this.xpReward = 0;
      }
   }

   public boolean hurt(DamageSource var1, float var2) {
      if (this.illusion > 0) {
         if (!this.level().isClientSide) {
            this.discard();
         }

         return false;
      } else {
         return super.hurt(var1, var2);
      }
   }

   public boolean doHurtTarget(Entity var1) {
      if (this.illusion > 0) {
         return false;
      } else {
         boolean var2 = super.doHurtTarget(var1);
         if (var2 && this.kind == Spirits.EYE && var1 instanceof Player var3) {
            var3.addEffect(new MobEffectInstance(Spirits.LOCK, 160));
         }

         return var2;
      }
   }

   boolean place(ServerLevel var1, LivingEntity var2, Menace var3) {
      for (int var4 = 0; var4 < 8; var4++) {
         double var5 = this.random.nextDouble() * Math.PI * 2.0;
         BlockPos var7 = BlockPos.containing(var2.getX() + 4.0 * Math.cos(var5), var2.getY(), var2.getZ() + 4.0 * Math.sin(var5));
         if (var1.hasChunkAt(var7) && var1.getWorldBorder().isWithinBounds(var7)) {
            for (int var8 = 2; var8 >= -2; var8--) {
               BlockPos var9 = var7.above(var8);
               if (var1.getBlockState(var9.below()).isSolidRender(var1, var9.below())) {
                  AABB var10 = var3.getBoundingBox().move(var9.getX() + 0.5 - var3.getX(), var9.getY() - var3.getY(), var9.getZ() + 0.5 - var3.getZ());
                  if (var1.noCollision(var3, var10) && !var1.containsAnyLiquid(var10)) {
                     if (var3 == this) {
                        var3.teleportTo(var9.getX() + 0.5, var9.getY(), var9.getZ() + 0.5);
                     } else {
                        var3.moveTo(var9.getX() + 0.5, var9.getY(), var9.getZ() + 0.5, 0.0F, 0.0F);
                     }

                     var3.getNavigation().stop();
                     var3.setTarget(var2);
                     var1.sendParticles(ParticleTypes.PORTAL, var3.getX(), var3.getY() + 0.8, var3.getZ(), 16, 0.3, 0.5, 0.3, 0.1);
                     return true;
                  }
               }
            }
         }
      }

      return false;
   }

   protected void customServerAiStep() {
      super.customServerAiStep();
      if (this.illusion > 0) {
         if (--this.illusion == 0) {
            this.discard();
         }
      } else {
         ServerLevel var1 = (ServerLevel)this.level();
         if (this.kind == Spirits.EYE) {
            if (this.tickCount % 140 == 0 && this.getTarget() instanceof Player var2 && this.distanceToSqr(var2) < 400.0 && this.place(var1, var2, this)) {
               for (int var8 = 0; var8 < 2; var8++) {
                  Menace var4 = (Menace)((EntityType)Spirits.EYE.type.get()).create(var1);
                  if (var4 == null) {
                     break;
                  }

                  var4.illusion = 80;
                  var4.xpReward = 0;
                  if (this.place(var1, var2, var4)) {
                     var1.addFreshEntity(var4);
                  }
               }
            }
         } else if (this.tickCount % 80 == 0) {
            if (this.strength < 6
               && AuraHelper.getFlux(var1, this.blockPosition()) >= 2.0F
               && AuraHelper.drainFlux(var1, this.blockPosition(), 2.0F, false) > 0.0F) {
               this.power(this.strength + 1);
               this.heal(2.0F);
               var1.sendParticles(ParticleTypes.WITCH, this.getX(), this.getY() + 0.5, this.getZ(), 7, 0.3, 0.2, 0.3, 0.05);
            }

            if (this.tickCount % 240 == 0) {
               BlockPos var7 = this.blockPosition();

               for (BlockPos var10 : BlockPos.betweenClosed(var7.offset(-4, -2, -4), var7.offset(4, 2, 4))) {
                  if (var1.hasChunkAt(var10) && var1.getBlockEntity(var10) instanceof Machines var5) {
                     var5.disabledUntil = var1.getGameTime() + 100L;
                     var1.sendParticles(ParticleTypes.WITCH, var10.getX() + 0.5, var10.getY() + 1, var10.getZ() + 0.5, 12, 0.3, 0.2, 0.3, 0.06);
                     break;
                  }
               }
            }
         }
      }
   }

   protected void dropCustomDeathLoot(ServerLevel var1, DamageSource var2, boolean var3) {
      if (this.illusion <= 0) {
         super.dropCustomDeathLoot(var1, var2, var3);
         this.spawnAtLocation(this.kind == Spirits.MITE ? (ItemLike)Spirits.FLUX.get() : (ItemLike)Spirits.ORB.get());
      }
   }
}
