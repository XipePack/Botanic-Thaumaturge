package dev.bt;

import com.leclowndu93150.thaumaturge.api.entity.trait.MobTraits;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent.Pre;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredItem;

final class SpiritBlade extends SwordItem {
   static final DeferredItem<SpiritBlade> LONG = Bridge.ITEMS.register("long_sword", () -> new SpiritBlade(true));
   static final DeferredItem<SpiritBlade> SHORT = Bridge.ITEMS.register("short_sword", () -> new SpiritBlade(false));
   static final Holder<MobEffect> PEACE = Fauna.EFFECTS.register("peace", () -> new MobEffect(MobEffectCategory.HARMFUL, 11333339) {});
   static final Holder<MobEffect> BLEED = Fauna.EFFECTS.register("bleeding", () -> new MobEffect(MobEffectCategory.HARMFUL, 11545667) {
      public boolean shouldApplyEffectTickThisTick(int var1, int var2) {
         return var1 % 20 == 1;
      }

      public boolean applyEffectTick(LivingEntity var1, int var2) {
         if (!var1.level().isClientSide) {
            var1.hurt(var1.damageSources().magic(), 1.0F);
         }

         return true;
      }
   });
   static final TagKey<EntityType<?>> SPECIAL = TagKey.create(Registries.ENTITY_TYPE, key("spirit_targets"));
   static final TagKey<EntityType<?>> EXTRA = TagKey.create(Registries.ENTITY_TYPE, key("dash_extra"));
   static final String REST = "botanic_thaumaturge:peace_ready";
   final boolean heavy;

   static ResourceLocation key(String var0) {
      return ResourceLocation.fromNamespaceAndPath("botanic_thaumaturge", var0);
   }

   SpiritBlade(boolean var1) {
      super(
         Tiers.NETHERITE,
         new Properties()
            .rarity(Rarity.EPIC)
            .stacksTo(1)
            .attributes(SwordItem.createAttributes(Tiers.NETHERITE, var1 ? 30 : 20, var1 ? -3.2F : -2.4F))
            .component(DataComponents.UNBREAKABLE, new Unbreakable(true))
      );
      this.heavy = var1;
   }

   static void register(IEventBus var0) {
      var0.addListener(SpiritBlade::payload);
      NeoForge.EVENT_BUS.addListener(SpiritBlade::attack);
      NeoForge.EVENT_BUS.addListener(SpiritBlade::pause);
   }

   static boolean special(Entity var0) {
      return var0.getType().is(SPECIAL) || var0 instanceof Mob var1 && MobTraits.isTainted(var1);
   }

   int cost() {
      return this.heavy ? 100 : 75;
   }

   static void warn(ServerPlayer var0, String var1, int var2) {
      var0.displayClientMessage(Component.translatable("bt.blade." + var1, new Object[]{var2}), true);
   }

   static void attack(AttackEntityEvent var0) {
      Player var1 = var0.getEntity();
      if (var1.getMainHandItem().getItem() instanceof SpiritBlade var2 && !var1.isSpectator()) {
         if (VisWings.charge(VisWings.worn(var1)) < var2.cost()) {
            var0.setCanceled(true);
            if (var1 instanceof ServerPlayer var4) {
               warn(var4, "low", var2.cost());
            }
         }
      }
   }

   public float getAttackDamageBonus(Entity var1, float var2, DamageSource var3) {
      if (this.heavy && special(var1)) {
         return 10.0F * Math.clamp(var2 / 35.0F, 0.0F, 1.0F);
      } else {
         return !this.heavy && var1 instanceof Player ? 5.0F * Math.clamp(var2 / 25.0F, 0.0F, 1.0F) : 0.0F;
      }
   }

   public boolean hurtEnemy(ItemStack var1, LivingEntity var2, LivingEntity var3) {
      if (var3 instanceof ServerPlayer var4 && VisWings.spend(var4, this.cost()) && !this.heavy && var2.isAlive()) {
         if (var2 instanceof Player) {
            var2.addEffect(new MobEffectInstance(BLEED, 80), var4);
         } else if (var2 instanceof Mob var5 && (special(var2) || var2.getType().is(EntityTypeTags.UNDEAD))) {
            long var6 = var4.serverLevel().getGameTime();
            if (!var5.hasEffect(PEACE)
               && var6 >= var4.getPersistentData().getLong("botanic_thaumaturge:peace_ready")
               && var4.getRandom().nextInt(100) < 13
               && var5.addEffect(new MobEffectInstance(PEACE, 120), var4)) {
               var5.setTarget(null);
               var5.getNavigation().stop();
               var5.setDeltaMovement(Vec3.ZERO);
               var4.getPersistentData().putLong("botanic_thaumaturge:peace_ready", var6 + 200L);
               var4.serverLevel().sendParticles(ParticleTypes.END_ROD, var5.getX(), var5.getEyeY(), var5.getZ(), 16, 0.3, 0.2, 0.3, 0.025);
            }
         }

         return true;
      } else {
         return true;
      }
   }

   static void pause(Pre var0) {
      if (var0.getEntity() instanceof Mob var1 && var1.isAlive() && !var1.level().isClientSide) {
         MobEffectInstance var3 = var1.getEffect(PEACE);
         if (var3 != null) {
            var1.setDeltaMovement(Vec3.ZERO);
            if (var1.invulnerableTime > 0) {
               var1.invulnerableTime--;
            }

            if (var1.hurtTime > 0) {
               var1.hurtTime--;
            }

            if (!var3.tick(var1, () -> {})) {
               var1.removeEffect(PEACE);
            }

            var0.setCanceled(true);
         }
      }
   }

   static void payload(RegisterPayloadHandlersEvent var0) {
      var0.registrar("1").playToServer(SpiritBlade.Dash.TYPE, StreamCodec.unit(new SpiritBlade.Dash()), (var0x, var1) -> var1.enqueueWork(() -> {
         if (var1.player() instanceof ServerPlayer var1x) {
            dash(var1x);
         }
      }));
   }

   static void dash(ServerPlayer var0) {
      if (var0.isAlive()
         && !var0.isSpectator()
         && !var0.isPassenger()
         && !var0.isSleeping()
         && var0.containerMenu == var0.inventoryMenu
         && var0.getMainHandItem().is((Item)LONG.get())) {
         if (var0.getCooldowns().isOnCooldown((Item)LONG.get())) {
            warn(var0, "wait", 0);
         } else if (VisWings.charge(VisWings.worn(var0)) < 2500) {
            warn(var0, "low", 2500);
         } else {
            ServerLevel var1 = var0.serverLevel();
            Vec3 var2 = Vec3.directionFromRotation(0.0F, var0.getYRot()).scale(0.25);
            Vec3 var3 = var0.position();
            int var4 = 0;

            for (int var5 = 1; var5 <= 32; var4 = var5++) {
               AABB var6 = var0.getBoundingBox().move(var2.scale(var5));
               if (!var1.getWorldBorder().isWithinBounds(var6) || !var1.hasChunkAt(BlockPos.containing(var6.getCenter())) || !var1.noCollision(var0, var6)) {
                  break;
               }
            }

            if (var4 != 0 && VisWings.spend(var0, 2500)) {
               var0.getCooldowns().addCooldown((Item)LONG.get(), 300);
               HashSet var13 = new HashSet();

               for (int var14 = 0; var14 <= var4; var14++) {
                  Vec3 var7 = var2.scale(var14);
                  Vec3 var8 = var3.add(var7);
                  if (var14 % 2 == 0) {
                     var1.sendParticles(ParticleTypes.END_ROD, var8.x, var8.y + 1.0, var8.z, 3, 0.24, 0.34, 0.24, 0.03);
                  }

                  for (LivingEntity var10 : var1.getEntitiesOfClass(LivingEntity.class, var0.getBoundingBox().move(var7).inflate(0.64, 0.1, 0.64))) {
                     if (var10 != var0
                        && var10.isAlive()
                        && !var10.isSpectator()
                        && !var0.isAlliedTo(var10)
                        && !var13.contains(var10)
                        && !(var10 instanceof Player var11 && !var0.canHarmPlayer(var11))
                        && !(var10 instanceof TamableAnimal var12 && var12.isOwnedBy(var0))) {
                        Vec3 var16 = var8.add(0.0, var0.getEyeHeight(), 0.0);
                        if (var1.clip(new ClipContext(var16, var10.getBoundingBox().getCenter(), Block.COLLIDER, Fluid.NONE, var0)).getType() == Type.MISS) {
                           var13.add(var10);
                           var10.hurt(var0.damageSources().playerAttack(var0), !special(var10) && !var10.getType().is(EXTRA) ? 40.0F : 50.0F);
                        }
                     }
                  }
               }

               Vec3 var15 = var3.add(var2.scale(var4));
               var0.connection.teleport(var15.x, var15.y, var15.z, var0.getYRot(), var0.getXRot());
               var1.playSound(null, var0.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 0.7F);
            }
         }
      }
   }

   public void appendHoverText(ItemStack var1, TooltipContext var2, List<Component> var3, TooltipFlag var4) {
      var3.add(Component.translatable(this.heavy ? "bt.blade.heavy" : "bt.blade.light").withColor(10479068));
      var3.add(Component.translatable("bt.blade.cost", new Object[]{this.cost()}).withColor(13214719));
   }

   record Dash() implements CustomPacketPayload {
      static final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<SpiritBlade.Dash> TYPE = new net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type(
         SpiritBlade.key("blade_dash")
      );

      public net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<SpiritBlade.Dash> type() {
         return TYPE;
      }
   }
}
