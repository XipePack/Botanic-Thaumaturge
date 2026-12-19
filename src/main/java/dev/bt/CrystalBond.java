package dev.bt;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post;
import net.neoforged.neoforge.registries.DeferredHolder;

final class CrystalBond extends BondState {
   static final DeferredHolder<EntityType<?>, EntityType<CrystalBond.Shot>> SHOT = Herald.TYPES
      .register(
         "orbit_crystal",
         () -> Builder.of(CrystalBond.Shot::new, MobCategory.MISC)
            .sized(0.24F, 0.24F)
            .noSave()
            .clientTrackingRange(6)
            .updateInterval(1)
            .build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE,net.minecraft.resources.Identifier.parse("botanic_thaumaturge:orbit_crystal")))
      );
   final Herald mob;
   Vec3 point;
   Vec3 roam;
   int wait;
   int perform;
   LivingEntity target;

   CrystalBond(Herald var1) {
      this.mob = var1;
   }

   boolean owned(Player var1) {
      return var1 != null && var1.getUUID().equals(this.owner);
   }

   void save(net.minecraft.world.level.storage.ValueOutput var1) {
      this.writeState(var1, this.mob.shots());
      this.mob.tasks.save(var1);
      if (this.point != null) {
         var1.putDouble("HomeX", this.point.x);
         var1.putDouble("HomeY", this.point.y);
         var1.putDouble("HomeZ", this.point.z);
      }
   }

   void read(net.minecraft.world.level.storage.ValueInput var1) {
      this.readState(var1);
      if (this.owner != null) {
         this.mob.shots(var1.getIntOr("Shots",0));
         this.mob.tasks.read(var1);
         if (!Double.isNaN(var1.getDoubleOr("HomeX",Double.NaN))) {
            this.point = new Vec3(var1.getDoubleOr("HomeX",0D), var1.getDoubleOr("HomeY",0D), var1.getDoubleOr("HomeZ",0D));
         }
      }
   }

   InteractionResult interact(Player var1, InteractionHand var2) {
      ItemStack var3 = var1.getItemInHand(var2);
      if (!this.mob.isAlive()) {
         return InteractionResult.PASS;
      } else if (var1.level().isClientSide()) {
         return InteractionResult.SUCCESS;
      } else if (this.owner == null && var3.is(Meteor.LUMINARIUM.get())) {
         if (!var1.getAbilities().instabuild) {
            var3.shrink(1);
         }

         boolean var5 = this.mob.getRandom().nextInt(100) < 35;
         if (var5) {
            this.owner = var1.getUUID();
            this.mob.setPersistenceRequired();
            this.mob.heal(12.0F);
            mob.affection("greet");
         }

         ((ServerLevel)var1.level())
            .sendParticles(var5 ? ParticleTypes.HEART : ParticleTypes.SMOKE, this.mob.getX(), this.mob.getY() + 1.0, this.mob.getZ(), 7, 0.26, 0.22, 0.26, 0.01);
         this.mob.playSound(mob.chime(), 0.65F, var5 ? 1.3F : 0.65F);
         tell(var1, var5 ? "tamed" : "retry");
         return InteractionResult.CONSUME;
      } else if (this.owned(var1) && var1.isShiftKeyDown()) {
         this.cycle();
         if(mob.dark())mob.getEntityData().set(Herald.LASH,-1);
         this.mob.tasks.changed();
         this.roam = null;
         this.wait = 0;
         this.point = this.mode == 0 ? this.mob.position() : null;
         this.target = null;
         tell(var1, "mode" + this.mode);
         this.mob.playSound(mob.chime(), 0.45F, 0.85F + this.mode * 0.12F);
         return InteractionResult.CONSUME;
      } else if (this.owned(var1) && var3.is(switch(HeraldMagic.kind(this.mob)){case FRACTURED -> Items.GOLD_INGOT; case DREAM -> Meteor.LUMINARIUM.get(); case TWILIGHT -> Items.ENDER_PEARL; default -> Items.AMETHYST_SHARD;})) {
         if (this.mob.getHealth() < this.mob.getMaxHealth()) {
            if (!var1.getAbilities().instabuild) {
               var3.shrink(1);
            }

            this.mob.heal(6.0F);
            ((ServerLevel)var1.level())
               .sendParticles(ParticleTypes.HAPPY_VILLAGER, this.mob.getX(), this.mob.getY() + 0.8, this.mob.getZ(), 9, 0.3, 0.28, 0.3, 0.01);
            this.mob.playSound(mob.chime(), 0.65F, 1.16F);
         } else {
            tell(var1, "full");
         }

         return InteractionResult.CONSUME;
      } else if (this.owned(var1)) {
         if (!this.mob.cargo().isEmpty()) {
            this.mob.tasks.give(var1);
         } else {
            if (var3.isEmpty()) {
               mob.affection("cuddle");
               return InteractionResult.CONSUME;
            }

            this.mob.tasks.take();
            int var4 = Math.min(16, var3.getCount());
            this.mob.cargo(var3.copyWithCount(var4));
            if (!var1.getAbilities().instabuild) {
               var3.shrink(var4);
            }
         }

         this.mob.playSound(mob.chime(), 0.38F, 1.2F);
         return InteractionResult.CONSUME;
      } else {
         return InteractionResult.PASS;
      }
   }

   static void tell(Player var0, String var1) {
      var0.sendOverlayMessage(Component.translatable("bt.herald." + var1));
   }

   static void attacked(Post var0) {
      if (!(var0.getInflictedDamage() <= 0.0F) && var0.getSource().getEntity() instanceof ServerPlayer var1) {
         LivingEntity var5 = var0.getEntity();
         if (var5 != var1
            && !(var5 instanceof Herald)
            && !var5.isAlliedTo(var1)
            && !(var5 instanceof OwnableEntity var3 && var1.equals(var3.getOwner()))) {
            if (!(var5 instanceof Player var6 && !var1.canHarmPlayer(var6))) {
               for (Herald var4 : var1.level().getEntitiesOfClass(Herald.class, var1.getBoundingBox().inflate(32.0))) {
                  if (var4.bond.owned(var1) && var4.bond.mode == 2) {
                     var4.bond.target = var5;
                  }
               }
            }
         }
      }
   }

   boolean valid(LivingEntity var1) {
      return this.mode == 2
         && var1 != null
         && var1 == this.target
         && var1.isAlive()
         && var1.level() == this.mob.level()
         && this.mob.distanceToSqr(var1) < 1024.0;
   }

   Vec3 wander() {
      if (this.point == null) {
         this.point = this.mob.position();
      }

      if (this.roam == null || --this.wait <= 0 || this.mob.horizontalCollision || this.mob.verticalCollision) {
         RandomSource var1 = this.mob.getRandom();
         this.wait = 55 + var1.nextInt(75);
         this.roam = this.point;

         for (int var2 = 0; var2 < 16; var2++) {
            Vec3 var3 = this.point.add(var1.nextDouble() * 9.0 - 4.5, var1.nextDouble() * 4.0 - 2.0, var1.nextDouble() * 9.0 - 4.5);
            if (!(var3.distanceToSqr(this.point) > 21.0)) {
               AABB var4 = this.mob.getBoundingBox().move(var3.subtract(this.mob.position()));
               if (this.mob.level().noCollision(this.mob, var4) && !this.mob.level().containsAnyLiquid(var4)) {
                  this.roam = var3;
                  break;
               }
            }
         }
      }

      return this.roam;
   }

   private final ShadowStrike shadow=new ShadowStrike();
   static boolean advanceCombat(BondState state,boolean bonus){
      boolean full=state.advance();
      if(bonus)full|=state.advance();
      return full;
   }
   void tick() {
      Player var1 = this.mob.level().getPlayerByUUID(this.owner);
      boolean bonus=(mob.tickCount&3)==0 && var1!=null && var1.isAlive() && !var1.isSpectator()
          && top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(var1)
              .map(inv->inv.isEquipped(Court.moonCrown)).orElse(false);
      if (advanceCombat(this,bonus)) {
         this.mob.shots(3);
         this.mob.playSound(mob.chime(), 0.4F, 1.45F);
      }

      if(mob.dark())shadow.tick(this,mob,var1);
      if (this.mode == 0 || var1 != null && var1.isAlive()) {
         if (var1==null || !this.valid(this.target) || var1.distanceToSqr(this.target) > 1024.0) {
            this.target = null;
         }

         if (this.mode == 0 && this.point == null) {
            this.point = this.mob.position();
         }

         Vec3 var2 = this.mode == 0 ? this.wander() : var1.position().add(1.35, 1.35, 1.0);
         if (this.mode != 0 && var1.distanceToSqr(this.mob) > 144.0) {
            Vec3 var3 = spot(this.mob, var1);
            if (var3 != null) {
               this.mob.teleportTo(var3.x, var3.y, var3.z);
            }
         }

         this.mob.tasks.tick(var1,bonus);
         Vec3 var8 = this.mob.tasks.focus();
         if (this.target == null && var8 != null) {
            Vec3 var4 = var8.add(0.0, 1.05, 0.0);
            if (this.mode != 0 || var4.distanceToSqr(this.point) < 24.0) {
               var2 = var4;
            }
         }

         Vec3 var9 = var2.subtract(this.mob.position());
         if (this.mob.horizontalCollision && this.mode != 0) {
            var9 = var9.add(0.0, 2.0, 0.0);
         }

         this.mob.setDeltaMovement(this.mob.getDeltaMovement().lerp(var9.scale(Math.min(0.18, 0.42 / Math.max(0.01, var9.length()))), 0.42));
         if (this.mode == 0) {
            Vec3 var5 = this.mob.getDeltaMovement();
            if (this.mob.position().add(var5).distanceToSqr(this.point) > 25.0) {
               this.mob.setDeltaMovement(this.point.subtract(this.mob.position()).normalize().scale(0.18));
            }
         }

         boolean var10 = var9.lengthSqr() > 0.14;
         Vec3 var6 = this.target != null
            ? this.target.position().subtract(this.mob.position())
            : (
               var8 != null
                  ? var8.subtract(this.mob.position())
                  : (
                     var10
                        ? var9
                        : (
                           var1 != null && this.mob.distanceToSqr(var1) < 64.0
                              ? var1.position().subtract(this.mob.position())
                              : new Vec3(Math.sin(this.mob.tickCount * 0.019), 0.0, Math.cos(this.mob.tickCount * 0.019))
                        )
                  )
            );
         if (var6.horizontalDistanceSqr() > 0.001) {
            float var7 = (float)Math.toDegrees(Math.atan2(-var6.x, var6.z));
            var7 = Mth.approachDegrees(this.mob.getYRot(), var7, 12.0F);
            this.mob.setYRot(var7);
            this.mob.setYHeadRot(var7);
            this.mob.setYBodyRot(var7);
         }

         if (this.target == null && var8 == null && --this.perform <= 0) {
            this.perform = 100 + this.mob.getRandom().nextInt(130);
            if(mob.dark() && var1!=null && mode==1 && mob.distanceToSqr(var1)<9)mob.affection("bow");
            else if(this.mob.crystal())this.mob.triggerAnim("tricks", var10 ? "flip" : (this.mob.getRandom().nextBoolean() ? "spin" : "sway"));
         }

         if (this.target != null) {
            this.mob.getLookControl().setLookAt(this.target, 30.0F, 30.0F);
            if (this.interval == 0
               && this.charge == 0
               && this.mob.shots() > 0
               && this.mob.hasLineOfSight(this.target)
               && this.mob.distanceToSqr(this.target) < 576.0) {
               if(mob.dark()){
                  shadow.begin(this,mob);
                  return;
               }
               CrystalBond.Shot var12 = new CrystalBond.Shot((EntityType<? extends CrystalBond.Shot>)SHOT.get(), this.mob.level());
               var12.setOwner(this.mob);
               var12.setItem(new ItemStack(HeraldMagic.ammo(this.mob)));
               var12.victim = this.target;
               var12.setPos(this.mob.getX(), this.mob.getY() + 0.88, this.mob.getZ());
               var12.aim();
               if (this.mob.level().addFreshEntity(var12)) {
                  this.mob.shots(this.mob.shots() - 1);
                  this.fired(this.mob.shots());
                  this.mob.playSound(mob.chime(), 0.55F, 1.45F - this.mob.shots() * 0.15F);
               }
            }
         }
      } else {
         this.target = null;
         this.mob.setDeltaMovement(this.mob.getDeltaMovement().scale(0.6));
      }
   }

   static Vec3 spot(Herald var0, Player var1) {
      for (int var2 = 1; var2 >= 0; var2--) {
         for (int var3 = 0; var3 < 8; var3++) {
            double var4 = var1.getYRot() * Math.PI / 180.0 + var3 * Math.PI / 4.0;
            Vec3 var6 = var1.position().add(-Math.sin(var4) * 1.6, var2, Math.cos(var4) * 1.6);
            AABB var7 = var0.getBoundingBox().move(var6.subtract(var0.position()));
            if (var1.level().getWorldBorder().isWithinBounds(var7) && var1.level().noCollision(var0, var7) && !var1.level().containsAnyLiquid(var7)) {
               return var6;
            }
         }
      }

      return null;
   }

   static void toggle(ServerPlayer var0, int var1) {
      if (var0.isAlive() && !var0.isSpectator()) {
         HeraldData var2 = HeraldData.of(var0.level());
         CompoundTag var3 = var2.records;
         String var4 = "companion_" + var0.getStringUUID();
         ServerLevel var5 = var0.level();
         if (var3.contains(var4)) {
            Herald var7 = (Herald)((EntityType)HeraldData.kind(var3.getCompoundOrEmpty(var4)).type.get())
               .create(var5,net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
            if (var7 == null) {
               return;
            }

            var7.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,var7.registryAccess(),var3.getCompoundOrEmpty(var4).copy()));
            if (!var7.bond.owned(var0)) {
               return;
            }

            Vec3 var8 = spot(var7, var0);
            if (var8 == null) {
               tell(var0, "blocked");
               return;
            }

            var7.setPos(var8);
            var7.setDeltaMovement(Vec3.ZERO);
            var7.bond.point = var8;
            if (!var5.addFreshEntity(var7)) {
               tell(var0, "blocked");
               return;
            }

            var3.remove(var4);
            var2.setDirty();
            tell(var0, "out");
            var7.playSound(var7.chime(), 0.8F, 1.23F);
         } else if (!(
            var5.getEntity(var1) instanceof Herald var6
               
               && var6.bond.owned(var0)
               && var6.isAlive()
               && !var6.isPassenger()
               && !var6.isVehicle()
               && !var6.isLeashed()
               && var0.distanceToSqr(var6) <= 36.0
               && var0.hasLineOfSight(var6)
               && (
                  var6.getBoundingBox().inflate(0.35).contains(var0.getEyePosition())
                     || var6.getBoundingBox().inflate(0.35).clip(var0.getEyePosition(), var0.getEyePosition().add(var0.getLookAngle().scale(6.0))).isPresent()
               )
         )) {
            tell(var0, "aim");
         } else {
            var out=net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING,var6.registryAccess());var6.saveWithoutId(out);CompoundTag var10=out.buildResult();
            for(var kind:Herald.Kind.values()) if(var6.getType()==kind.type.get())var10.putString("HeraldKind",kind.name());
            var3.put(var4, var10);
            var2.setDirty();
            var5.sendParticles(ParticleTypes.END_ROD, var6.getX(), var6.getY() + 0.7, var6.getZ(), 18, 0.24, 0.3, 0.24, 0.04);
            var6.playSound(var6.chime(), 0.75F, 0.8F);
            var6.discard();
            tell(var0, "in");
         }
      }
   }

   static final class Shot extends ThrowableItemProjectile {
      LivingEntity victim;

      Shot(EntityType<? extends CrystalBond.Shot> var1, Level var2) {
         super(var1, var2);
         this.setNoGravity(true);
      }

      protected Item getDefaultItem() {
         return Items.AMETHYST_SHARD;
      }

      void aim() {
         this.setDeltaMovement(this.victim.getBoundingBox().getCenter().subtract(this.position()).normalize().scale(1.15));
      }

      protected boolean canHitEntity(Entity var1) {
         return var1 == this.victim && super.canHitEntity(var1);
      }

      public void tick() {
         if (!this.level().isClientSide()) {
            if (this.tickCount > 42 || !(this.getOwner() instanceof Herald var1) || !var1.isAlive() || !var1.bond.valid(this.victim)) {
               this.discard();
               return;
            }

            this.aim();
         } else {
            this.level().addParticle(HeraldMagic.trail(this.getItem()), this.getX(), this.getY(), this.getZ(), 0.0, 0.0, 0.0);
         }

         super.tick();
      }

      protected void onHit(HitResult var1) {
         if (!this.level().isClientSide()) {
            if (var1 instanceof EntityHitResult var2
               && var2.getEntity() == this.victim
               && this.getOwner() instanceof Herald var3
               && var3.bond.valid(this.victim)) {
               HeraldMagic.hit(this,var3,this.victim);
            }

            if (getOwner() instanceof Herald caster) playSound(caster.chime(), 0.28F, 1.35F);
            this.discard();
         }
      }
   }
}

