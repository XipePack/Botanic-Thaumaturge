package dev.bt;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent.EnderPearl;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

final class Wildflowers {
   static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, "botanic_thaumaturge");
   static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, "botanic_thaumaturge");
   static final Holder<MobEffect> SAFE = EFFECTS.register("soft_landing", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 5562306) {});
   static final Supplier<Item> PEARL = Bridge.ITEMS
      .register("ancient_ender_pearl", () -> new EnderpearlItem(new Properties().stacksTo(16).rarity(Rarity.RARE)) {
         public boolean isFoil(ItemStack var1) {
            return true;
         }
      });

   static void register(IEventBus var0) {
      int var1 = 0;

      for (String var5 : "diamond_reed emerald_lily gilded_bell bullion_rose blaze_star rift_bell watcher_iris ancient_lotus".split(" ")) {
         int var6 = var1 < 2 ? 0 : (var1 < 5 ? 1 : 2);
         var1++;
         DeferredBlock var7 = Bridge.BLOCKS.registerBlock(var5, var1x -> new FlowerBlock(MobEffects.MOVEMENT_SPEED, 1.0F, var1x) {
            protected boolean mayPlaceOn(BlockState var1, BlockGetter var2, BlockPos var3) {
               return switch (var6) {
                  case 1 -> var1.is(Blocks.NETHERRACK) || var1.is(Blocks.CRIMSON_NYLIUM) || var1.is(Blocks.WARPED_NYLIUM) || var1.is(Blocks.SOUL_SOIL);
                  case 2 -> var1.is(Blocks.END_STONE);
                  default -> super.mayPlaceOn(var1, var2, var3) || var1.is(Blocks.SAND) || var1.is(Blocks.GRAVEL) || var1.is(Blocks.CLAY);
               };
            }
         }, net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(Blocks.POPPY));
         Bridge.ITEMS.registerSimpleBlockItem(var7);
         FEATURES.register(var5, () -> new Wildflowers.Patch(var7, var6));
      }

      FEATURES.register(var0);
      EFFECTS.register(var0);
      NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Wildflowers::teleport);
      NeoForge.EVENT_BUS.addListener(Wildflowers::fall);
   }

   static void teleport(EnderPearl var0) {
      if (var0.getPearlEntity().getItem().is(PEARL.get())) {
         var0.setAttackDamage(0.0F);
         var0.getPlayer().addEffect(new MobEffectInstance(SAFE, 100));
      }
   }

   static void fall(LivingFallEvent var0) {
      if (var0.getEntity().hasEffect(SAFE)) {
         var0.setCanceled(true);
      }
   }

   static final class Patch extends Feature<NoneFeatureConfiguration> {
      final Supplier<? extends Block> flower;
      final int region;

      Patch(Supplier<? extends Block> var1, int var2) {
         super(NoneFeatureConfiguration.CODEC);
         this.flower = var1;
         this.region = var2;
      }

      public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> var1) {
         WorldGenLevel var2 = var1.level();
         RandomSource var3 = var1.random();
         BlockState var4 = this.flower.get().defaultBlockState();

         for (int var5 = 0; var5 < 16; var5++) {
            BlockPos var6 = var1.origin().offset(var3.nextInt(16), 0, var3.nextInt(16));
            if (this.region == 1) {
               int var7 = var3.nextInt(116);

               for (int var8 = 0; var8 < 116; var8++) {
                  BlockPos var9 = var6.atY(6 + (var7 + var8) % 116);
                  if (var2.isEmptyBlock(var9) && var4.canSurvive(var2, var9)) {
                     return var2.setBlock(var9, var4, 2);
                  }
               }
            } else {
               BlockPos var10 = var2.getHeightmapPos(Types.WORLD_SURFACE_WG, var6);
               if (var10.getY() > var2.getMinBuildHeight()
                  && var2.isEmptyBlock(var10)
                  && var4.canSurvive(var2, var10)
                  && (this.region != 0 || !Plane.HORIZONTAL.stream().noneMatch(var2x -> var2.getFluidState(var10.below().relative(var2x)).is(FluidTags.WATER)))
                  )
                {
                  return var2.setBlock(var10, var4, 2);
               }
            }
         }

         return false;
      }
   }
}
