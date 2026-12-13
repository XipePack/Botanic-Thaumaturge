package dev.bt;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.phys.Vec3;
import velrondevs.botania.api.mana.ManaPool;

final class WildMob extends Monster {
   BlockPos home;
   int stolen;

   WildMob(EntityType<? extends WildMob> var1, Level var2) {
      super(var1, var2);
      this.xpReward = this.kind() == Fauna.VOID ? 15 : (this.kind() == Fauna.FLOWER ? 4 : 8);
      if (this.kind() == Fauna.EATER) {
         this.setNoGravity(true);
      }
   }

   Fauna kind() {
      for (Fauna var4 : Fauna.values()) {
         if (this.getType() == var4.type.get()) {
            return var4;
         }
      }

      throw new IllegalStateException("Unknown magical mob");
   }

   protected void registerGoals() {
      Fauna var1 = this.kind();
      if (var1 != Fauna.FLOWER) {
         this.goalSelector.addGoal(0, new FloatGoal(this));
         if (var1 != Fauna.EATER) {
            this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
            this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.75));
         }

         this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 10.0F));
         this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
      }

      this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class[0]));
      if (var1 != Fauna.GUARD) {
         this.targetSelector.addGoal(2, new NearestAttackableTargetGoal(this, Player.class, true));
      }
   }

   public void addAdditionalSaveData(CompoundTag var1) {
      super.addAdditionalSaveData(var1);
      if (this.home != null) {
         var1.putLong("Anchor", this.home.asLong());
      }

      var1.putInt("Stolen", this.stolen);
   }

   public void readAdditionalSaveData(CompoundTag var1) {
      super.readAdditionalSaveData(var1);
      if (var1.contains("Anchor")) {
         this.home = BlockPos.of(var1.getLong("Anchor"));
      }

      this.stolen = Math.clamp((long)var1.getInt("Stolen"), 0, 5000);
   }

   public boolean hurt(DamageSource var1, float var2) {
      if (this.kind() == Fauna.ENT && var1.is(DamageTypeTags.IS_FIRE)) {
         var2 *= 2.0F;
      }

      return super.hurt(var1, var2);
   }

   public boolean doHurtTarget(Entity var1) {
      boolean var2 = super.doHurtTarget(var1);
      if (var2 && var1 instanceof LivingEntity var3) {
         if (this.kind() == Fauna.FLOWER) {
            this.heal(2.0F);
         }

         if (this.kind() == Fauna.VOID) {
            var3.addEffect(new MobEffectInstance(Fauna.DRAIN, 120));
         }
      }

      return var2;
   }

   void blink(LivingEntity var1, double var2) {
      Vec3 var4 = Vec3.directionFromRotation(0.0F, var1.getYRot()).scale(-var2);
      Vec3 var5 = var1.position().add(var4);
      if (this.level().hasChunkAt(BlockPos.containing(var5))
         && this.level().getWorldBorder().isWithinBounds(BlockPos.containing(var5))
         && this.randomTeleport(var5.x, var5.y + 1.0, var5.z, true)) {
         this.getNavigation().stop();
         this.playSound(SoundEvents.ENDERMAN_TELEPORT, 0.8F, 1.15F);
      }
   }

   protected void customServerAiStep() {
      super.customServerAiStep();
      ServerLevel var1 = (ServerLevel)this.level();
      LivingEntity var2 = this.getTarget();
      if (var2 != null && (!var2.isAlive() || var2.isSpectator() || var2 instanceof Player var3 && var3.isCreative() || this.distanceToSqr(var2) > 1024.0)) {
         this.setTarget(null);
         var2 = null;
      }

      if ((this.kind() == Fauna.EATER || this.kind() == Fauna.FLOWER) && var2 != null) {
         float var8 = (float)Math.toDegrees(Math.atan2(var2.getZ() - this.getZ(), var2.getX() - this.getX())) - 90.0F;
         float var4 = Mth.approachDegrees(this.getYRot(), var8, 28.0F);
         this.setYRot(var4);
         this.setYBodyRot(var4);
         this.setYHeadRot(var4);
         this.getLookControl().setLookAt(var2, 30.0F, 25.0F);
      }

      if (this.kind() == Fauna.EATER) {
         this.fly(var1, var2);
      } else {
         if (this.kind() == Fauna.FLOWER) {
            this.setAggressive(var2 != null && this.distanceToSqr(var2) < 9.0);
         }

         if (var2 == null) {
            if (this.kind() == Fauna.GUARD && this.home != null && this.tickCount % 40 == 0 && this.home.distSqr(this.blockPosition()) > 81.0) {
               this.getNavigation().moveTo(this.home.getX() + 0.5, this.home.getY(), this.home.getZ() + 0.5, 1.0);
            }
         } else {
            double var9 = this.distanceToSqr(var2);
            switch (this.kind()) {
               case FLOWER:
                  if (this.tickCount % 20 == 0 && var9 <= 6.25 && this.hasLineOfSight(var2)) {
                     this.doHurtTarget(var2);
                  }
                  break;
               case ENT:
                  if (this.tickCount % 100 == 0 && var9 < 144.0 && this.hasLineOfSight(var2)) {
                     var2.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 55, 2));

                     for (int var5 = 0; var5 < 8; var5++) {
                        double var6 = var5 * Math.PI / 4.0;
                        var1.sendParticles(
                           new BlockParticleOption(ParticleTypes.BLOCK, ((RotatedPillarBlock)Grove.VOID.log.get()).defaultBlockState()),
                           var2.getX() + Math.cos(var6) * 0.55,
                           var2.getY() + 0.2,
                           var2.getZ() + Math.sin(var6) * 0.55,
                           7,
                           0.05,
                           0.35,
                           0.05,
                           0.05
                        );
                     }
                  }
                  break;
               case GUARD:
                  if (this.tickCount % 100 == 0 && var9 > 9.0 && this.hasLineOfSight(var2)) {
                     var1.addFreshEntity(new ShulkerBullet(var1, this, var2, Axis.Y));
                  }

                  if (this.tickCount % 160 == 0 && var9 > 36.0) {
                     this.blink(var2, 4.0);
                  }
                  break;
               case VOID:
                  if (this.tickCount % 160 == 120) {
                     this.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 35, 0, false, false));
                  }

                  if (this.tickCount % 160 == 0 && var9 > 4.0) {
                     this.blink(var2, 1.8);
                  }
            }
         }
      }
   }

   void fly(ServerLevel var1, LivingEntity var2) {
      if (this.tickCount % 40 == 1 && this.stolen < 5000) {
         BlockPos var3 = Fauna.pool(var1, this.blockPosition(), 14, false);
         if (var3 != null) {
            this.home = var3;
         }
      }

      Vec3 var8 = null;
      if (this.home != null
         && this.stolen < 5000
         && this.home.distSqr(this.blockPosition()) <= 256.0
         && var1.hasChunkAt(this.home)
         && var1.getBlockEntity(this.home) instanceof ManaPool var4
         && var4.getCurrentMana() > 0) {
         var8 = this.home.getCenter().add(0.0, 1.0, 0.0);
         if (this.tickCount % 20 == 0 && this.position().distanceToSqr(var8) < 4.0) {
            int var9 = var4.getCurrentMana();
            int var6 = HabitatRules.siphon(var9, this.stolen);
            var4.receiveMana(-var6);
            int var7 = Math.clamp((long)(var9 - var4.getCurrentMana()), 0, var6);
            if (var7 > 0) {
               this.stolen += var7;
               this.heal(2.0F);
               var1.getBlockEntity(this.home).setChanged();
               var1.sendParticles(FlowerDust.dust(6028543, 0.9F), this.getX(), this.getY(), this.getZ(), 6, 0.2, 0.4, 0.2, 0.03);
            }
         }
      }

      if (var2 != null) {
         if (var8 == null || this.distanceToSqr(var2) < 9.0) {
            var8 = var2.getEyePosition().add(0.0, -0.6, 0.0);
         }

         if (this.tickCount % 20 == 0 && this.distanceToSqr(var2) < 4.0 && this.hasLineOfSight(var2)) {
            this.doHurtTarget(var2);
         }
      }

      if (var8 != null) {
         this.setDeltaMovement(this.getDeltaMovement().scale(0.6).add(var8.subtract(this.position()).normalize().scale(0.11)));
      } else {
         this.setDeltaMovement(0.0, 0.018 * Math.cos(this.tickCount * 0.1), 0.0);
      }
   }

   public void die(DamageSource var1) {
      if (!this.dead) {
         super.die(var1);
         if (this.dead
            && this.stolen > 0
            && this.level() instanceof ServerLevel var2
            && this.home != null
            && var2.hasChunkAt(this.home)
            && var2.getBlockEntity(this.home) instanceof ManaPool var3) {
            int var6 = Math.min(this.stolen / 2, var3.getMaxMana() - var3.getCurrentMana());
            if (var6 > 0) {
               var3.receiveMana(var6);
               var2.getBlockEntity(this.home).setChanged();
            }

            this.stolen = 0;
         }
      }
   }

   protected void dropCustomDeathLoot(ServerLevel var1, DamageSource var2, boolean var3) {
      super.dropCustomDeathLoot(var1, var2, var3);
      switch (this.kind()) {
         case FLOWER:
            this.drop("blood_petal", 100, 2);
            this.drop("predator_seed", 15, 1);
            break;
         case ENT:
            this.drop("tainted_wood", 100, 3);
            this.drop("thaumaturge:void_seed", 25, 1);
            this.drop("void_oak_sapling", 8, 1);
            break;
         case GUARD:
            this.drop("astral_feather", 100, 2);
            this.drop("thalassite_ingot", 20, 1);
            this.drop("astral_essence", 35, 1);
            break;
         case VOID:
            this.drop("void_fabric", 100, 2);
            this.drop("ancient_ender_pearl", 15, 1);
            this.drop("noctalium_fragment", 40, 2);
            break;
         case EATER:
            this.drop("mana_shard", 100, 2);
            this.drop("ether_dust", 60, 2);
            this.drop("devourer_core", 10, 1);
      }
   }

   void drop(String var1, int var2, int var3) {
      if (this.random.nextInt(100) < var2) {
         ResourceLocation var4 = var1.contains(":") ? ResourceLocation.parse(var1) : ResourceLocation.fromNamespaceAndPath("botanic_thaumaturge", var1);
         BuiltInRegistries.ITEM.getOptional(var4).ifPresent(var2x -> this.spawnAtLocation(new ItemStack(var2x, 1 + this.random.nextInt(var3))));
      }
   }

   protected SoundEvent getHurtSound(DamageSource var1) {
      return this.kind() == Fauna.ENT ? SoundEvents.WOOD_BREAK : SoundEvents.VEX_HURT;
   }

   protected SoundEvent getDeathSound() {
      return this.kind() == Fauna.ENT ? SoundEvents.IRON_GOLEM_DEATH : SoundEvents.VEX_DEATH;
   }
}
