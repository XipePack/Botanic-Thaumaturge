package dev.bt;

import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

enum Spirits {
   FAIRY("flower_fairy", 10, 0.45F, 0.68F, 7452512, 16745919),
   STAG("astral_deer", 36, 1.15F, 1.92F, 2433619, 8973567),
   DRAKE("mana_dragon", 26, 0.8F, 0.86F, 1202295, 6750169),
   MITE("flux_parasite", 24, 1.1F, 0.68F, 3744576, 13587455),
   EYE("void_watcher", 52, 0.95F, 1.55F, 1381159, 14782463);

   final String id;
   final int hp;
   final int base;
   final int spot;
   final float w;
   final float h;
   DeferredHolder<EntityType<?>, ? extends EntityType<? extends Mob>> type;
   static final Holder<MobEffect> LOCK = Fauna.EFFECTS.register("vis_lock", () -> new MobEffect(MobEffectCategory.HARMFUL, 9197269) {});
   static final DeferredItem<Item> ANTLER = Bridge.ITEMS.registerSimpleItem("astral_antler");
   static final DeferredItem<Item> FLUX = Bridge.ITEMS.registerSimpleItem("concentrated_flux");
   static final DeferredItem<Item> ORB = Bridge.ITEMS.registerSimpleItem("void_eye");

   private Spirits(String nullxx, int nullxxx, float nullxxxx, float nullxxxxx, int nullxxxxxx, int nullxxxxxxx) {
      this.id = nullxx;
      this.hp = nullxxx;
      this.w = nullxxxx;
      this.h = nullxxxxx;
      this.base = nullxxxxxx;
      this.spot = nullxxxxxxx;
   }

   boolean hostile() {
      return this == MITE || this == EYE;
   }

   static void register(IEventBus var0) {
      for (Spirits var4 : values()) {
         var4.type = Fauna.TYPES
            .register(
               var4.id,
               () -> (var4.hostile()
                     ? Builder.<Menace>of((var1, var2) -> new Menace(var1, var2, var4), MobCategory.MONSTER)
                     : Builder.<Familiar>of((var1, var2) -> new Familiar(var1, var2, var4), MobCategory.CREATURE))
                  .sized(var4.w, var4.h)
                  .clientTrackingRange(9)
                  .build("botanic_thaumaturge:" + var4.id)
            );
         Bridge.ITEMS.register(var4.id + "_spawn_egg", () -> new DeferredSpawnEggItem(var4.type, var4.base, var4.spot, new Properties()));
      }

      var0.addListener(Spirits::attributes);
      NeoForge.EVENT_BUS.addListener(Spirits::attempt);
      NeoForge.EVENT_BUS.addListener(VisLock::tick);
   }

   static void attributes(EntityAttributeCreationEvent var0) {
      for (Spirits var4 : values()) {
         var0.put(
            (EntityType)var4.type.get(),
            Mob.createMobAttributes()
               .add(Attributes.MAX_HEALTH, var4.hp)
               .add(Attributes.MOVEMENT_SPEED, var4 == STAG ? 0.31 : 0.28)
               .add(Attributes.FLYING_SPEED, 0.36)
               .add(Attributes.FOLLOW_RANGE, 24.0)
               .add(Attributes.ATTACK_DAMAGE, var4 == EYE ? 6.0 : 4.0)
               .add(Attributes.STEP_HEIGHT, var4 == STAG ? 1.1 : 0.6)
               .build()
         );
      }
   }

   static void attempt(Post var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && !var1.isSpectator() && var1.isAlive()) {
         ServerLevel var6 = var1.serverLevel();
         if ((var6.getGameTime() + var1.getId()) % 1200L == 600L && var6.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) {
            int var3 = var6.random.nextInt(1000);
            BlockPos var4 = var1.blockPosition();
            if (var3 < 50 && var6.isNight() && var6.dimension() == Level.OVERWORLD) {
               BlockPos var7 = Fauna.willow(var6, var4);
               if (var7 != null) {
                  STAG.spawn(var6, var7);
               }
            } else if (var3 >= 50 && var3 < 80) {
               BlockPos var5 = Fauna.pool(var6, var4, 24, true);
               if (var5 != null) {
                  DRAKE.spawn(var6, var5);
               }
            } else if (!var1.isCreative() && var6.getDifficulty() != Difficulty.PEACEFUL) {
               if (var3 >= 80 && var3 < 100 && AuraHelper.getFlux(var6, var4) >= 80.0F) {
                  MITE.spawn(var6, var4);
               }

               if (var3 >= 100 && var3 < 115 && var6.dimension() == Level.END) {
                  EYE.spawn(var6, var4);
               }
            }
         }
      }
   }

   void spawn(ServerLevel var1, BlockPos var2) {
      if (var1.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)
         && var1.getEntitiesOfClass(Mob.class, new AABB(var2).inflate(this.hostile() ? 64.0 : 32.0), var1x -> var1x.getType() == this.type.get()).isEmpty()) {
         for (int var3 = 0; var3 < 14; var3++) {
            double var4 = var1.random.nextDouble() * 6.283185;
            int var6 = this.hostile() ? 17 + var1.random.nextInt(9) : 2 + var1.random.nextInt(5);
            BlockPos var7 = var2.offset((int)Math.round(var6 * Math.sin(var4)), 0, (int)Math.round(var6 * Math.cos(var4)));
            if (var1.hasChunkAt(var7) && var1.getWorldBorder().isWithinBounds(var7)) {
               for (int var8 = 4; var8 >= -4; var8--) {
                  BlockPos var9 = var7.above(var8);
                  if (var1.isEmptyBlock(var9)
                     && var1.getBlockState(var9.below()).isFaceSturdy(var1, var9.below(), Direction.UP)
                     && (this != MITE || !(AuraHelper.getFlux(var1, var9) < 80.0F))
                     && !var1.hasNearbyAlivePlayer(var9.getX() + 0.5, var9.getY(), var9.getZ() + 0.5, this.hostile() ? 16.0 : 1.0)) {
                     Mob var10 = (Mob)((EntityType)this.type.get()).create(var1);
                     if (var10 == null) {
                        return;
                     }

                     var10.moveTo(var9.getX() + 0.5, var9.getY(), var9.getZ() + 0.5, var1.random.nextFloat() * 360.0F, 0.0F);
                     if (var1.noCollision(var10) && !var1.containsAnyLiquid(var10.getBoundingBox()) && var10.checkSpawnObstruction(var1)) {
                        EventHooks.finalizeMobSpawn(var10, var1, var1.getCurrentDifficultyAt(var9), MobSpawnType.NATURAL, null);
                        if (!var10.isSpawnCancelled()) {
                           var1.addFreshEntity(var10);
                        }

                        return;
                     }
                  }
               }
            }
         }
      }
   }

   static void garden(ServerLevel var0, BlockPos var1) {
      if (var0.random.nextInt(100) == 0 && var0.hasNearbyAlivePlayer(var1.getX(), var1.getY(), var1.getZ(), 32.0)) {
         if (Greenhouse.multiplier(var0, var1, var1) > 1) {
            FAIRY.spawn(var0, var1);
         }
      }
   }

   static boolean blessing(Level var0, BlockPos var1) {
      return !var0.getEntitiesOfClass(Familiar.class, new AABB(var1).inflate(6.0), var0x -> var0x.kind == FAIRY && var0x.isTame() && var0x.isAlive()).isEmpty();
   }
}
