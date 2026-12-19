package dev.bt;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.CreativeModeTab.Row;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredRegister.Blocks;
import net.neoforged.neoforge.registries.DeferredRegister.Items;


class Meteor extends Feature<NoneFeatureConfiguration> {
   static final Blocks BLOCKS = Bridge.BLOCKS;
   static final Items ITEMS = Bridge.ITEMS;
   static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, "botanic_thaumaturge");
   static final DeferredBlock<Block> ROCK = BLOCKS.register(
      "moonstone", () -> new Block(Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.STONE).strength(1.6F, 6.0F))
   );
   static final DeferredBlock<Block> ORE = BLOCKS.register(
      "solid_luminarium", () -> new Block(Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.IRON_ORE).strength(2.5F, 4.0F).lightLevel(var0 -> 5))
   );

   static net.minecraft.resources.ResourceLocation id(String key){
      return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Bridge.ID,key);
   }
   static final DeferredItem<Item> LUMINARIUM = ITEMS.registerSimpleItem("luminarium");
   static final DeferredBlock<Block> BRICKS=BLOCKS.register("moon_bricks",()->new Block(Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.STONE_BRICKS)));
   static void register(IEventBus bus){
      Lunar.register(bus);
      for(var k:Herald.Kind.values())ITEMS.registerSimpleItem("portrait_"+k.id);
      SkyFlowers.register();
      ITEMS.registerSimpleBlockItem(BRICKS);
      ITEMS.registerSimpleBlockItem(ROCK);
      ITEMS.registerSimpleBlockItem(ORE);
      AmethystMine.register(bus);
      Herald.register(bus);
      FEATURES.register("crater", Meteor::new);
      FEATURES.register(bus);
      bus.addListener(HeraldCall::register);
      net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Lids::tick);
   }
   static int[][] core(int var0, int var1) {
      int[][] var2 = new int[var0][2];

      for (int var3 = 1; var3 < var0; var3++) {
         int var4 = (var3 - 1 + var1) % 4;
         var2[var3][0] = var4 == 0 ? 1 : (var4 == 2 ? -1 : 0);
         var2[var3][1] = var4 == 1 ? 1 : (var4 == 3 ? -1 : 0);
      }

      return var2;
   }
   Meteor() {
      super(NoneFeatureConfiguration.CODEC);
   }

   public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> var1) {
      WorldGenLevel var2 = var1.level();
      RandomSource var3 = var1.random();
      if (var2.getLevel().dimension()!=net.minecraft.world.level.Level.OVERWORLD) {
         return false;
      } else {
         BlockPos var4 = var1.origin();
         if (!(var2 instanceof ServerLevel) && !CraterGrid.candidate(var2.getSeed(), var4.getX() >> 4, var4.getZ() >> 4)) {
            return false;
         } else {
            int var5 = var2.getHeight(Types.WORLD_SURFACE_WG, var4.getX(), var4.getZ()) - 1;
            BlockPos var6 = new BlockPos(var4.getX(), var5, var4.getZ());
            if (var5 >= var2.getMinBuildHeight() + 5 && var5 + 4 < var2.getMaxBuildHeight()) {
               int[][] var7 = new int[9][9];

               for (int var8 = -4; var8 <= 4; var8++) {
                  for (int var9 = -4; var9 <= 4; var9++) {
                     if (var8 * var8 + var9 * var9 <= 16) {
                        int var10 = var2.getHeight(Types.WORLD_SURFACE_WG, var4.getX() + var8, var4.getZ() + var9) - 1 - var5;
                        if (Math.abs(var10) > 2) {
                           return false;
                        }

                        for (int var11 = var10; var11 >= -4; var11--) {
                           BlockPos var12 = var6.offset(var8, var11, var9);
                           BlockState var13 = var2.getBlockState(var12);
                           if (!var2.ensureCanWrite(var12) || !var13.getFluidState().isEmpty() || var13.hasBlockEntity()) {
                              return false;
                           }

                           if (!var13.is(BlockTags.DIRT)
                              && !var13.is(BlockTags.BASE_STONE_OVERWORLD)
                              && !var13.is(BlockTags.SAND)
                              && !var13.is(net.minecraft.world.level.block.Blocks.GRAVEL)
                              && !var13.is(net.minecraft.world.level.block.Blocks.SNOW)
                              && !var13.is(net.minecraft.world.level.block.Blocks.SNOW_BLOCK)
                              && !var13.is(net.minecraft.world.level.block.Blocks.SANDSTONE)) {
                              return false;
                           }
                        }

                        var7[var8 + 4][var9 + 4] = var10;
                     }
                  }
               }

               BlockState var15 = ((Block)ROCK.get()).defaultBlockState();

               for (int var16 = -4; var16 <= 4; var16++) {
                  for (int var18 = -4; var18 <= 4; var18++) {
                     int var20 = var16 * var16 + var18 * var18;
                     if (var20 <= 16) {
                        int var22 = var7[var16 + 4][var18 + 4];
                        int var24 = var20 <= 2 ? 0 : (var20 <= 5 ? -2 : (var20 <= 10 ? -1 : Math.min(1, var22 + 1)));
                        if (var20 == 0 || var20 == 1 && var3.nextInt(4) == 0) {
                           var24 = 1;
                        }

                        if (var20 == 2 && var3.nextBoolean()) {
                           var24 = -1;
                        }

                        if (var20 == 5 && var3.nextInt(3) == 0) {
                           var24 = -1;
                        }

                        if (var20 > 10 && var3.nextBoolean()) {
                           var24 = Math.min(var22, 1);
                        }

                        for (int var14 = var22; var14 > var24; var14--) {
                           var2.setBlock(var6.offset(var16, var14, var18), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                        }

                        for (int var26 = Math.min(var22, var20 <= 2 ? -3 : var24); var26 <= var24; var26++) {
                           var2.setBlock(
                              var6.offset(var16, var26, var18),
                              var20 > 10 && var3.nextBoolean() ? net.minecraft.world.level.block.Blocks.GRAVEL.defaultBlockState() : var15,
                              2
                           );
                        }
                     }
                  }
               }

               int var17 = 3 + var3.nextInt(3);
               int var19 = var3.nextInt(4);

               for (int[] var27 : core(var17, var19)) {
                  var2.setBlock(var6.offset(var27[0], -1, var27[1]), ((Block)ORE.get()).defaultBlockState(), 2);
               }

               return true;
            } else {
               return false;
            }
         }
      }
   }
}
