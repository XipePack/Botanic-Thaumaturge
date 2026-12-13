package dev.bt;

import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.level.BlockEvent.BreakEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;
import net.neoforged.neoforge.registries.DeferredRegister;
import velrondevs.botania.api.mana.ManaItemHandler;
import velrondevs.botania.api.mana.ManaPool;

enum Fauna {
   EATER("mana_eater", 40, 4, 0.28, 0.8F, 1.0F, 5382790, 5500927),
   ENT("tainted_ent", 80, 8, 0.21, 1.35F, 2.85F, 5256742, 12342772),
   GUARD("astral_guardian", 60, 5, 0.29, 0.85F, 2.0F, 3163538, 11009023),
   FLOWER("blood_maw", 30, 4, 0.0, 0.8F, 0.95F, 4026926, 13641800),
   VOID("void_wanderer", 100, 7, 0.29, 0.8F, 2.65F, 1577769, 11233261);

   final String id;
   final int hp;
   final int damage;
   final int shell;
   final int spots;
   final double speed;
   final float width;
   final float height;
   Supplier<EntityType<WildMob>> type;
   static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, "botanic_thaumaturge");
   static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, "botanic_thaumaturge");
   static final Holder<MobEffect> DRAIN = EFFECTS.register("mana_leak", () -> new MobEffect(MobEffectCategory.HARMFUL, 8736957) {
      public boolean shouldApplyEffectTickThisTick(int var1, int var2) {
         return var1 % 20 == 0;
      }

      public boolean applyEffectTick(LivingEntity var1, int var2) {
         if (var1 instanceof ServerPlayer var3 && !var3.isCreative()) {
            ManaItemHandler.instance().requestManaExact(new ItemStack((ItemLike)Bridge.ESSENCE.get()), var3, 15, true);
         }

         return true;
      }
   });

   private Fauna(String nullxx, int nullxxx, int nullxxxx, double nullxxxxx, float nullxxxxxx, float nullxxxxxxx, int nullxxxxxxxx, int nullxxxxxxxxx) {
      this.id = nullxx;
      this.hp = nullxxx;
      this.damage = nullxxxx;
      this.speed = nullxxxxx;
      this.width = nullxxxxxx;
      this.height = nullxxxxxxx;
      this.shell = nullxxxxxxxx;
      this.spots = nullxxxxxxxxx;
   }

   static boolean isWillow(BlockState var0) {
      return var0.is((Block)Grove.WILLOW.log.get()) || var0.is((Block)Grove.WILLOW.leaves.get());
   }

   static void register(IEventBus var0) {
      for (Fauna var4 : values()) {
         var4.type = TYPES.register(
            var4.id,
            () -> Builder.of(WildMob::new, MobCategory.MONSTER).sized(var4.width, var4.height).clientTrackingRange(9).build("botanic_thaumaturge:" + var4.id)
         );
         Bridge.ITEMS.register(var4.id + "_spawn_egg", () -> new DeferredSpawnEggItem(var4.type, var4.shell, var4.spots, new Properties()));
      }

      for (String var6 : List.of(
         "mana_shard",
         "ether_dust",
         "devourer_core",
         "tainted_wood",
         "astral_feather",
         "astral_essence",
         "blood_petal",
         "predator_seed",
         "void_fabric",
         "noctalium_fragment"
      )) {
         Bridge.ITEMS.registerSimpleItem(var6);
      }

      TYPES.register(var0);
      EFFECTS.register(var0);
      var0.addListener(Fauna::attributes);
      NeoForge.EVENT_BUS.addListener(Fauna::attempt);
      NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Fauna::broken);
   }

   static void attributes(EntityAttributeCreationEvent var0) {
      for (Fauna var4 : values()) {
         var0.put(
            var4.type.get(),
            Monster.createMonsterAttributes()
               .add(Attributes.MAX_HEALTH, var4.hp)
               .add(Attributes.MOVEMENT_SPEED, var4.speed)
               .add(Attributes.ATTACK_DAMAGE, var4.damage)
               .add(Attributes.FOLLOW_RANGE, var4 == FLOWER ? 3.0 : 24.0)
               .add(Attributes.FLYING_SPEED, 0.34)
               .add(Attributes.KNOCKBACK_RESISTANCE, var4 == FLOWER ? 1.0 : (var4 == ENT ? 0.65 : 0.0))
               .build()
         );
      }
   }

   static void broken(BreakEvent var0) {
      if (var0.getPlayer() instanceof ServerPlayer var1 && !var1.isCreative() && !var1.isSpectator() && isWillow(var0.getState())) {
         for (WildMob var3 : var1.serverLevel().getEntitiesOfClass(WildMob.class, new AABB(var0.getPos()).inflate(20.0))) {
            if (var3.kind() == GUARD && (var3.home == null || var3.home.distSqr(var0.getPos()) <= 144.0)) {
               var3.setTarget(var1);
            }
         }
      }
   }

   static BlockPos pool(ServerLevel var0, BlockPos var1, int var2, boolean var3) {
      BlockPos var4 = null;
      double var5 = var2 * var2;

      for (int var7 = var1.getX() - var2 >> 4; var7 <= var1.getX() + var2 >> 4; var7++) {
         for (int var8 = var1.getZ() - var2 >> 4; var8 <= var1.getZ() + var2 >> 4; var8++) {
            LevelChunk var9 = var0.getChunkSource().getChunkNow(var7, var8);
            if (var9 != null) {
               for (BlockEntity var11 : var9.getBlockEntities().values()) {
                  if (var11 instanceof ManaPool var12 && !var11.isRemoved()) {
                     double var13 = var11.getBlockPos().distSqr(var1);
                     if (var13 <= var5 && var12.getCurrentMana() > 0 && (!var3 || HabitatRules.full(var12.getCurrentMana(), var12.getMaxMana()))) {
                        var4 = var11.getBlockPos();
                        var5 = var13;
                     }
                  }
               }
            }
         }
      }

      return var4;
   }

   static BlockPos willow(ServerLevel var0, BlockPos var1) {
      for (BlockPos var3 : BlockPos.betweenClosed(var1.offset(-23, -7, -23), var1.offset(23, 7, 23))) {
         if (var0.hasChunkAt(var3)
            && var0.getBlockState(var3).is((Block)Grove.WILLOW.log.get())
            && var0.getBlockState(var3.above(3)).is((Block)Grove.WILLOW.log.get())) {
            for (int var4 = 4; var4 <= 10; var4++) {
               if (var0.getBlockState(var3.above(var4)).is((Block)Grove.WILLOW.leaves.get())) {
                  return var3.immutable();
               }
            }
         }
      }

      return null;
   }

   static void attempt(Post var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && !var1.isSpectator() && !var1.isCreative() && var1.isAlive()) {
         ServerLevel var17 = var1.serverLevel();
         if ((var17.getGameTime() + var1.getId()) % 1200L == 0L
            && var17.getDifficulty() != Difficulty.PEACEFUL
            && var17.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) {
            int var3 = HabitatRules.pick(var17.random.nextInt(1000));
            if (var3 >= 0) {
               Fauna var4 = values()[var3];
               BlockPos var5 = var1.blockPosition();

               BlockPos var6 = switch (var4) {
                  case EATER -> pool(var17, var5, 24, true);
                  case ENT -> AuraHelper.getFlux(var17, var5) >= 50.0F ? var5 : null;
                  case GUARD -> var17.isNight() ? willow(var17, var5) : null;
                  case FLOWER -> var17.dimension() == Level.OVERWORLD ? var5 : null;
                  case VOID -> var17.dimension() != Level.END
                        && !var17.getBiome(var5).is(Grove.TAINT)
                        && !Grove.VOID.tainted(var17.getBlockState(var5.below()))
                     ? null
                     : var5;
               };
               if (var6 != null) {
                  boolean var7 = var4 == EATER || var4 == GUARD;

                  for (int var8 = 0; var8 < 8; var8++) {
                     double var9 = var17.random.nextDouble() * 2.0 * Math.PI;
                     int var11 = var7 ? 4 + var17.random.nextInt(6) : 18 + var17.random.nextInt(15);
                     BlockPos var12 = var6.offset((int)Math.round(var11 * Math.cos(var9)), 0, (int)Math.round(var11 * Math.sin(var9)));
                     if (var17.hasChunkAt(var12)) {
                        for (int var13 = 5; var13 >= -5; var13--) {
                           BlockPos var14 = var12.above(var13);
                           BlockState var15 = var17.getBlockState(var14.below());
                           if (var15.isFaceSturdy(var17, var14.below(), Direction.UP)
                              && var17.isEmptyBlock(var14)
                              && (var4 != FLOWER || var15.is(BlockTags.DIRT) && Greenhouse.multiplier(var17, var14, var14) <= 1)
                              && (var4 != ENT || !(AuraHelper.getFlux(var17, var14) < 50.0F))
                              && (var4 != VOID || var17.dimension() == Level.END || var17.getBiome(var14).is(Grove.TAINT) || Grove.VOID.tainted(var15))
                              && var17.getWorldBorder().isWithinBounds(var14)
                              && !var17.hasNearbyAlivePlayer(var14.getX() + 0.5, var14.getY(), var14.getZ() + 0.5, var7 ? 8.0 : 16.0)) {
                              if (!var17.getEntitiesOfClass(WildMob.class, new AABB(var14).inflate(64.0)).isEmpty()) {
                                 return;
                              }

                              WildMob var16 = (WildMob)var4.type.get().create(var17);
                              if (var16 == null) {
                                 return;
                              }

                              var16.moveTo(var14.getX() + 0.5, var14.getY(), var14.getZ() + 0.5, var17.random.nextFloat() * 360.0F, 0.0F);
                              if (var17.noCollision(var16) && !var17.containsAnyLiquid(var16.getBoundingBox()) && var16.checkSpawnObstruction(var17)) {
                                 if (var7) {
                                    var16.home = var6;
                                 }

                                 EventHooks.finalizeMobSpawn(var16, var17, var17.getCurrentDifficultyAt(var14), MobSpawnType.NATURAL, null);
                                 if (var16.isSpawnCancelled()) {
                                    return;
                                 }

                                 var17.addFreshEntity(var16);
                                 return;
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
