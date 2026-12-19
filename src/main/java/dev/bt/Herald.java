package dev.bt;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class Herald extends FlyingMob implements GeoEntity {
   private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("hover");
   private static final RawAnimation FLY = RawAnimation.begin().thenLoop("glide");
   private static final RawAnimation AURA = RawAnimation.begin().thenLoop("aura");
   private static final RawAnimation FADE = RawAnimation.begin().thenPlayAndHold("fade");
   private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);
   static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, "botanic_thaumaturge");
   private static final EntityDataAccessor<Integer> AMMO = SynchedEntityData.defineId(Herald.class, EntityDataSerializers.INT);
   static final EntityDataAccessor<ItemStack> CARGO = SynchedEntityData.defineId(Herald.class, EntityDataSerializers.ITEM_STACK);
   final Errands tasks = new Errands(this);
   final CrystalBond bond = new CrystalBond(this);
   private Vec3 anchor;
   private Vec3 destination;
   private int retry;

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.animations;
   }

   public void registerControllers(ControllerRegistrar var1) {
      var1.add(new AnimationController<Herald>(this, "motion", 5, var1x -> var1x.setAndContinue(this.isDeadOrDying() ? FADE : (this.inFlight() ? FLY : IDLE))));
      if (this.crystal()) {
         var1.add(
            new AnimationController<Herald>(this, "tricks", 0, var0 -> PlayState.STOP)
               .triggerableAnim("flip", RawAnimation.begin().thenPlay("flip"))
               .triggerableAnim("spin", RawAnimation.begin().thenPlay("spin"))
               .triggerableAnim("peek", RawAnimation.begin().thenPlay("peek"))
               .triggerableAnim("sway", RawAnimation.begin().thenPlay("sway"))
         );
      }

      if(dark())var1.add(new AnimationController<Herald>(this,"bond",2,c->PlayState.STOP)
         .triggerableAnim("greet",RawAnimation.begin().thenPlay("greet"))
         .triggerableAnim("cuddle",RawAnimation.begin().thenPlay("cuddle"))
         .triggerableAnim("bow",RawAnimation.begin().thenPlay("bow"))
         .triggerableAnim("lash",RawAnimation.begin().thenPlay("lash")));
      var1.add(new AnimationController<Herald>(this, "magic", 0, var0 -> var0.setAndContinue(AURA)));
   }

   private boolean inFlight() {
      double var1 = this.getX() - this.xo;
      double var3 = this.getZ() - this.zo;
      return var1 * var1 + var3 * var3 > 6.5E-4 || this.getDeltaMovement().horizontalDistanceSqr() > 6.5E-4;
   }

   static void register(IEventBus var0) {
      Herald.Kind.values();
      DeferredHolder var1 = CrystalBond.SHOT;
      TYPES.register(var0);
      Geodes.SOUNDS.register(var0);
      NeoForge.EVENT_BUS.addListener(Geodes::load);
      NeoForge.EVENT_BUS.addListener(Visitors::morning);
      NeoForge.EVENT_BUS.addListener(Visitors::endChunk);
      NeoForge.EVENT_BUS.addListener(Visitors::afterTick);
      NeoForge.EVENT_BUS.addListener(Geodes::tick);
      NeoForge.EVENT_BUS.addListener(CrystalBond::attacked);
      var0.addListener(Herald::attributes);
   }

   static void attributes(EntityAttributeCreationEvent var0) {
      for (Herald.Kind var4 : Herald.Kind.values()) {
         var0.put(
            (EntityType)var4.type.get(),
            Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 12.0).add(Attributes.MOVEMENT_SPEED, 0.18).add(Attributes.FLYING_SPEED, 0.22).build()
         );
      }
   }

   ItemStack cargo() {
      return (ItemStack)this.entityData.get(CARGO);
   }

   void cargo(ItemStack var1) {
      this.entityData.set(CARGO, var1);
   }

   protected void dropAllDeathLoot(ServerLevel var1, DamageSource var2) {
      if (!this.cargo().isEmpty()) {
         this.spawnAtLocation(this.tasks.take());
      }

      super.dropAllDeathLoot(var1, var2);
   }

   protected void defineSynchedData(Builder var1) {
      super.defineSynchedData(var1);
      var1.define(AMMO, 3);
      var1.define(LASH,-1);
      var1.define(CARGO, ItemStack.EMPTY);
   }

   int shots() {
      return (Integer)this.entityData.get(AMMO);
   }

   void shots(int var1) {
      this.entityData.set(AMMO, var1);
   }

   static final EntityDataAccessor<Integer> LASH=SynchedEntityData.defineId(Herald.class,EntityDataSerializers.INT);
   int lashStart,affectionReady;
   @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key){
      super.onSyncedDataUpdated(key);
      if(LASH.equals(key))lashStart=tickCount;
   }
   void affection(String pose){
      if(!dark()||tickCount<affectionReady||bond.target!=null||!(level() instanceof ServerLevel l))return;
      affectionReady=tickCount+60;
      triggerAnim("bond",pose);
      l.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART,getX(),getY()+1.42,getZ(),3,.2,.13,.2,.01);
      playSound(chime(),.36f,1.14f);
   }
   SoundEvent chime(){return HeraldMagic.kind(this).chime.get();}
   boolean dark(){return getType()==Kind.DARK.type.get();}
   boolean dreamer() {
      return this.getType() == Herald.Kind.DREAM.type.get();
   }

   boolean crystal() {
      return dark() || this.dreamer() || this.getType() == Herald.Kind.CRYSTAL.type.get();
   }

   public void addAdditionalSaveData(CompoundTag var1) {
      super.addAdditionalSaveData(var1);
      {
         this.bond.save(var1);
      }
   }

   public void readAdditionalSaveData(CompoundTag var1) {
      super.readAdditionalSaveData(var1);
      {
         this.bond.read(var1);
      }
   }

   protected SoundEvent getAmbientSound() {
      return chime();
   }

   protected SoundEvent getHurtSound(DamageSource var1) {
      return HeraldMagic.kind(this).hurt.get();
   }

   protected SoundEvent getDeathSound() {
      return HeraldMagic.kind(this).fade.get();
   }

   public int getAmbientSoundInterval() {
      return 220;
   }

   protected InteractionResult mobInteract(Player var1, InteractionHand var2) {
      {
         InteractionResult var3 = this.bond.interact(var1, var2);
         if (var3 != InteractionResult.PASS) {
            return var3;
         }
      }

      return super.mobInteract(var1, var2);
   }

   public Herald(EntityType<? extends Herald> var1, Level var2) {
      super(var1, var2);
      this.setNoGravity(true);
      this.setPersistenceRequired();
   }

   public boolean canAttackType(EntityType<?> var1) {
      return false;
   }

   public boolean canAttack(LivingEntity var1) {
      return false;
   }

   public boolean doHurtTarget(Entity var1) {
      return false;
   }

   protected void customServerAiStep() {
      super.customServerAiStep();
      if (this.isPassenger() || this.isLeashed()) {
         this.anchor = null;
         this.destination = null;
      } else if (this.bond.owner != null) {
         this.bond.tick();
      } else {
         if (this.anchor == null || this.position().distanceToSqr(this.anchor) > 100.0) {
            this.anchor = this.position();
         }

         if (this.destination == null || --this.retry <= 0 || this.horizontalCollision || this.verticalCollision) {
            this.retry = 50 + this.random.nextInt(65);
            this.destination = this.position();

            for (int var1 = 0; var1 < 8; var1++) {
               Vec3 var2 = this.anchor.add(this.random.nextDouble() * 6.0 - 3.0, 0.35 + this.random.nextDouble() * 1.7, this.random.nextDouble() * 6.0 - 3.0);
               AABB var3 = this.getBoundingBox().move(var2.subtract(this.position()));
               if (this.level().noCollision(this, var3) && !this.level().containsAnyLiquid(var3)) {
                  this.destination = var2;
                  break;
               }
            }
         }

         Vec3 var6 = this.destination.subtract(this.position());
         double var7 = 0.011 * Math.sin((this.tickCount + this.getId() * 11) * 0.1);
         Vec3 var4 = var6.scale(Math.min(0.075, 0.084 / Math.max(0.001, var6.length()))).add(0.0, var7, 0.0);
         this.setDeltaMovement(this.getDeltaMovement().lerp(var4, 0.24));
         if (var6.horizontalDistanceSqr() > 0.1) {
            float var5 = (float)Math.toDegrees(Math.atan2(-var6.x, var6.z));
            this.setYRot(Mth.approachDegrees(this.getYRot(), var5, 5.0F));
            this.setYHeadRot(this.getYRot());
            this.setYBodyRot(this.getYRot());
         }
      }
   }

   static enum Kind {
      DARK("dark",0x110e1b,0xb183e6),
      SOLAR("solar", 16770723, 16755753),
      LUNAR("lunar", 8576473, 5860016),
      DREAM("dream", 2695999, 16764784),
      CRYSTAL("crystal", 12092922, 16177919),
      TWILIGHT("twilight", 3155531, 10515932),
      FRACTURED("fractured", 2564661, 16762461);

      final String id;
      final DeferredHolder<SoundEvent,SoundEvent> chime,hurt,fade;
      final DeferredHolder<EntityType<?>, EntityType<Herald>> type;

      private Kind(String nullxx, int nullxxx, int nullxxxx) {
         this.id = nullxx + "_herald";
         boolean original=nullxx.equals("crystal");
         chime=original?Geodes.CHIME:Geodes.sound(nullxx+"_chime");
         hurt=original?Geodes.HURT:Geodes.sound(nullxx+"_hurt");
         fade=original?Geodes.FADE:Geodes.sound(nullxx+"_fade");
         this.type = Herald.TYPES
            .register(
               this.id,
               () -> net.minecraft.world.entity.EntityType.Builder.of(Herald::new, MobCategory.CREATURE)
                  .sized(0.65F, 1.35F)
                  .eyeHeight(0.94F)
                  .clientTrackingRange(8)
                  .build("botanic_thaumaturge:" + this.id)
            );
         Meteor.ITEMS.register(this.id + "_spawn_egg", () -> new DeferredSpawnEggItem(this.type, nullxxx, nullxxxx, new Properties()));
      }
   }
}