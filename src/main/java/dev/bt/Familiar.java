package dev.bt;

import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import velrondevs.botania.api.BotaniaCapabilities;
import velrondevs.botania.api.mana.ManaItem;
import velrondevs.botania.api.mana.ManaPool;
import velrondevs.botania.common.item.ManaTabletItem;

final class Familiar extends TamableAnimal {
   static final EntityDataAccessor<Integer> SKIN = SynchedEntityData.defineId(Familiar.class, EntityDataSerializers.INT);
   final Spirits kind;
   int mana;
   int shed = 24000;
   Vec3 perch;
   Vec3 anchor;
   private float flightLook;

   void energy(int var1) {
      this.mana = Math.clamp((long)var1, 0, 10000);
      this.entityData.set(SKIN, SpiritRules.skin(this.mana));
   }

   void report(Player var1, String var2) {
      var1.displayClientMessage(Component.translatable(var2, new Object[]{this.mana}), true);
   }

   Familiar(EntityType<? extends Familiar> var1, Level var2, Spirits var3) {
      super(var1, var2);
      this.kind = var3;
      if (var3 == Spirits.STAG) {
         this.goalSelector.addGoal(0, new FloatGoal(this));
         this.goalSelector.addGoal(1, new PanicGoal(this, 1.3));
         this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.85));
         this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8.0F));
      } else {
         this.setNoGravity(true);
         if (var3 == Spirits.FAIRY) {
            this.entityData.set(SKIN, this.random.nextInt(16));
         }
      }
   }

   protected void defineSynchedData(Builder var1) {
      super.defineSynchedData(var1);
      var1.define(SKIN, 0);
   }

   public AgeableMob getBreedOffspring(ServerLevel var1, AgeableMob var2) {
      return null;
   }

   public boolean isFood(ItemStack var1) {
      return false;
   }

   public boolean causeFallDamage(float var1, float var2, DamageSource var3) {
      return this.kind == Spirits.STAG && super.causeFallDamage(var1, var2, var3);
   }

   public void addAdditionalSaveData(CompoundTag var1) {
      super.addAdditionalSaveData(var1);
      var1.putInt("Variant", (Integer)this.entityData.get(SKIN));
      var1.putInt("Energy", this.mana);
      var1.putInt("Shed", this.shed);
      if (this.anchor != null) {
         var1.putDouble("OrbitX", this.anchor.x);
         var1.putDouble("OrbitY", this.anchor.y);
         var1.putDouble("OrbitZ", this.anchor.z);
      }
   }

   public void readAdditionalSaveData(CompoundTag var1) {
      super.readAdditionalSaveData(var1);
      this.mana = Math.clamp((long)var1.getInt("Energy"), 0, 10000);
      if (var1.contains("Shed")) {
         this.shed = Math.clamp((long)var1.getInt("Shed"), 1, 24000);
      }

      if (this.kind == Spirits.DRAKE) {
         this.energy(this.mana);
      }

      if (this.kind != Spirits.STAG) {
         if (var1.contains("OrbitX")) {
            this.anchor = new Vec3(var1.getDouble("OrbitX"), var1.getDouble("OrbitY"), var1.getDouble("OrbitZ"));
         } else if (this.isOrderedToSit()) {
            this.anchor = this.position();
         }

         this.setOrderedToSit(false);
         this.setInSittingPose(false);
         this.setNoGravity(true);
      }

      if (this.kind == Spirits.FAIRY && var1.contains("Variant")) {
         this.entityData.set(SKIN, Math.clamp((long)var1.getInt("Variant"), 0, this.kind == Spirits.FAIRY ? 15 : 3));
      }
   }

   public LivingEntity getControllingPassenger() {
      return this.kind == Spirits.STAG && this.getFirstPassenger() instanceof Player var1 ? var1 : null;
   }

   protected Vec3 getPassengerAttachmentPoint(Entity var1, EntityDimensions var2, float var3) {
      return new Vec3(0.0, 1.26 * var3, 0.0);
   }

   protected void tickRidden(Player var1, Vec3 var2) {
      super.tickRidden(var1, var2);
      this.setRot(var1.getYRot(), var1.getXRot() * 0.4F);
      this.yRotO = this.getYRot();
      this.yBodyRot = this.getYRot();
      this.yHeadRot = this.yBodyRot;
   }

   protected Vec3 getRiddenInput(Player var1, Vec3 var2) {
      return new Vec3(var1.xxa * 0.5, 0.0, var1.zza < 0.0F ? var1.zza * 0.35 : var1.zza);
   }

   protected float getRiddenSpeed(Player var1) {
      return 0.34F;
   }

   public InteractionResult mobInteract(Player var1, InteractionHand var2) {
      ItemStack var3 = var1.getItemInHand(var2);
      ResourceLocation var4 = BuiltInRegistries.ITEM.getKey(var3.getItem());
      if (this.kind == Spirits.STAG && var3.isEmpty() && !this.isVehicle()) {
         if (!this.level().isClientSide) {
            this.getNavigation().stop();
            var1.startRiding(this);
         }

         return InteractionResult.sidedSuccess(this.level().isClientSide);
      } else if (this.kind == Spirits.DRAKE && this.isOwnedBy(var1) && var3.getItem() instanceof ManaTabletItem) {
         if (!this.level().isClientSide) {
            ManaItem var10 = (ManaItem)var3.getCapability(BotaniaCapabilities.MANA_ITEM);
            if (var10 == null || var10.isNoExport() || !var10.canExportManaToItem(new ItemStack((ItemLike)Bridge.ESSENCE.get()))) {
               this.report(var1, "bt.pet.unavailable");
            } else if (this.mana >= 10000) {
               this.report(var1, "bt.pet.full");
            } else {
               int var11 = SpiritRules.draw(this.mana, var10::getMana, var10::addMana);
               if (var11 > 0) {
                  this.energy(this.mana + var11);
                  var1.getInventory().setChanged();
                  ((ServerLevel)this.level()).sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 0.5, this.getZ(), 10, 0.22, 0.15, 0.22, 0.03);
               }

               this.report(var1, var11 > 0 ? "bt.pet.energy" : "bt.pet.empty");
            }
         }

         return InteractionResult.sidedSuccess(this.level().isClientSide);
      } else if (this.kind == Spirits.STAG || !this.isOwnedBy(var1) || var2 != InteractionHand.MAIN_HAND || !var3.isEmpty()) {
         if (var4.getNamespace().equals("botania") && (!this.isTame() || this.isOwnedBy(var1))) {
            int var5 = -1;

            for (DyeColor var9 : DyeColor.values()) {
               if (var4.getPath().equals(var9.getName() + "_petal")) {
                  var5 = var9.getId();
               }
            }

            if (this.kind == Spirits.FAIRY && var5 >= 0 || this.kind == Spirits.DRAKE && var4.getPath().equals("mana_diamond") && !this.isTame()) {
               if (!this.level().isClientSide) {
                  if (!var1.isCreative()) {
                     var3.shrink(1);
                  }

                  if (!this.isTame()) {
                     this.tame(var1);
                     if (this.kind == Spirits.DRAKE) {
                        this.energy(Math.max(this.mana, 2000));
                     }
                  }

                  if (this.kind == Spirits.FAIRY) {
                     this.entityData.set(SKIN, var5);
                  }

                  this.level().broadcastEntityEvent(this, (byte)7);
               }

               return InteractionResult.sidedSuccess(this.level().isClientSide);
            }
         }

         return super.mobInteract(var1, var2);
      } else if (!var1.isShiftKeyDown() && this.kind == Spirits.DRAKE && var1.getOffhandItem().getItem() instanceof ManaTabletItem) {
         return InteractionResult.PASS;
      } else {
         if (!this.level().isClientSide) {
            if (var1.isShiftKeyDown()) {
               this.anchor = this.anchor == null ? this.position() : null;
               this.perch = null;
               this.setTarget(null);
               this.report(var1, this.anchor == null ? "bt.pet.follow" : "bt.pet.orbit");
            } else {
               this.report(var1, this.kind == Spirits.DRAKE ? "bt.pet.energy" : (this.anchor == null ? "bt.pet.follow" : "bt.pet.orbit"));
            }
         }

         return InteractionResult.sidedSuccess(this.level().isClientSide);
      }
   }

   void feed(ServerLevel var1) {
      BlockPos var2 = this.isTame() ? Fauna.pool(var1, this.blockPosition(), 5, false) : null;
      if (var2 != null
         && this.isTame()
         && this.mana < 10000
         && var1.getBlockEntity(var2) instanceof ManaPool var3
         && !(var3 instanceof Machines var4 && var4.disabledUntil > var1.getGameTime())) {
         int var13 = var3.getCurrentMana();
         int var6 = Math.min(250, Math.min(var13, 10000 - this.mana));
         var3.receiveMana(-var6);
         this.mana = this.mana + Math.clamp((long)(var13 - var3.getCurrentMana()), 0, var6);
         var1.getBlockEntity(var2).setChanged();
      }

      if (this.mana > 0 && this.isTame()) {
         this.mana--;
      }

      if (this.getHealth() < this.getMaxHealth() && this.mana >= 40) {
         this.heal(1.0F);
         this.mana -= 40;
      }

      if (this.getOwner() instanceof ServerPlayer var10 && this.distanceToSqr(var10) < 64.0 && this.mana > 100) {
         Inventory var12 = var10.getInventory();

         for (int var14 = 0; var14 < var12.getContainerSize(); var14++) {
            ItemStack var15 = var12.getItem(var14);
            if (!var15.isEmpty() && !(var15.getItem() instanceof ManaTabletItem)) {
               ManaItem var7 = (ManaItem)var15.getCapability(BotaniaCapabilities.MANA_ITEM);
               if (var7 != null && var7.canReceiveManaFromItem(new ItemStack((ItemLike)Bridge.ESSENCE.get()))) {
                  int var8 = var7.getMana();
                  int var9 = SpiritRules.charge(this.mana, var8, var7.getMaxMana());
                  if (var9 > 0) {
                     var7.addMana(var9);
                     this.mana = this.mana - Math.clamp((long)(var7.getMana() - var8), 0, var9);
                     var12.setChanged();
                     break;
                  }
               }
            }
         }
      }

      this.entityData.set(SKIN, SpiritRules.skin(this.mana));
   }

   public void tick() {
      super.tick();
      if (this.kind != Spirits.STAG && !this.isPassenger() && this.isAlive()) {
         this.yBodyRot = this.getYRot();
         if (!this.level().isClientSide) {
            float var1 = SpiritRules.steering(this.yBodyRot, this.flightLook, 25.0F);
            this.setYHeadRot(SpiritRules.steering(this.yHeadRotO, var1, 32.0F));
         }
      }
   }

   protected void customServerAiStep() {
      super.customServerAiStep();
      ServerLevel var1 = (ServerLevel)this.level();
      if (this.kind == Spirits.STAG) {
         if (--this.shed <= 0) {
            this.shed = 24000;
            if (var1.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
               this.spawnAtLocation((ItemLike)Spirits.ANTLER.get());
            }
         }
      } else {
         if (this.kind == Spirits.DRAKE && this.tickCount % 20 == 0) {
            this.feed(var1);
         }

         LivingEntity var2 = this.getOwner();
         Vec3 var3 = null;
         if (this.anchor != null) {
            double var4 = this.tickCount * 0.044 + this.getId();
            var3 = this.anchor;

            for (double var9 : new double[]{2.3, 1.4, 0.65}) {
               Vec3 var11 = this.anchor.add(var9 * Math.cos(var4), 0.15 + 0.18 * Math.sin(var4 * 2.0), var9 * Math.sin(var4));
               if (var1.noCollision(this, this.getBoundingBox().move(var11.subtract(this.position())))) {
                  var3 = var11;
                  break;
               }
            }
         } else if (var2 != null && var2.isAlive()) {
            if (this.distanceToSqr(var2) > 256.0) {
               this.tryToTeleportToOwner();
            }

            var3 = var2.position().add(1.45 * Math.cos(this.tickCount * 0.036), 1.35, 1.45 * Math.sin(this.tickCount * 0.036));
            if (this.kind == Spirits.DRAKE && this.mana >= 25) {
               if (this.tickCount % 10 == 0) {
                  this.setTarget(
                     var1.getEntitiesOfClass(
                           Monster.class,
                           var2.getBoundingBox().inflate(9.0),
                           var2x -> var2x.isAlive() && var2x.getTarget() == var2 && this.hasLineOfSight(var2x)
                        )
                        .stream()
                        .min(Comparator.comparingDouble(var1x -> var1x.distanceToSqr(var2)))
                        .orElse(null)
                  );
               }

               LivingEntity var13 = this.getTarget();
               if (var13 != null && var13.isAlive() && var13.distanceToSqr(var2) < 100.0) {
                  var3 = var13.getEyePosition();
                  if (this.distanceToSqr((Vec3)var3) < 4.0 && this.tickCount % 20 == 0 && this.hasLineOfSight(var13) && this.doHurtTarget(var13)) {
                     this.energy(this.mana - 25);
                  }
               }
            }
         } else {
            if (this.perch == null) {
               this.perch = this.position().add(0.0, 1.0, 0.0);
            }

            var3 = this.perch.add(1.6 * Math.cos(this.tickCount * 0.038), 0.0, 1.6 * Math.sin(this.tickCount * 0.038));
         }

         Vec3 var14 = var3.add(0.0, 0.15 * Math.sin(this.tickCount * 0.12), 0.0).subtract(this.position());
         this.setDeltaMovement(this.getDeltaMovement().scale(0.45).add(var14.normalize().scale(Math.min(0.27, var14.length() * 0.15))));
         Vec3 var5 = this.getDeltaMovement();
         float var15 = SpiritRules.heading(var5.x, var5.z, this.getYRot());
         this.setYRot(SpiritRules.steering(this.getYRot(), var15, 30.0F));
         this.yBodyRot = this.getYRot();
         this.flightLook = SpiritRules.heading(var14.x, var14.z, var15);
         float var16 = (float)Math.toDegrees(Math.atan2(-var5.y, Math.max(0.06, var5.horizontalDistance())));
         this.setXRot(SpiritRules.steering(this.getXRot(), Math.clamp(var16, -28.0F, 28.0F), 6.0F));
         this.getLookControl().setLookAt(this.getX() + var14.x, this.getEyeY() + var14.y, this.getZ() + var14.z, 32.0F, 28.0F);
         if (this.tickCount % 14 == 0) {
            var1.sendParticles(
               this.kind == Spirits.FAIRY ? ParticleTypes.CHERRY_LEAVES : ParticleTypes.END_ROD,
               this.getX(),
               this.getY() + 0.25,
               this.getZ(),
               1,
               0.12,
               0.08,
               0.12,
               0.01
            );
         }
      }
   }
}
