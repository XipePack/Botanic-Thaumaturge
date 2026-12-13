package dev.bt;

import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.api.wands.WandCap;
import com.leclowndu93150.thaumaturge.api.wands.WandRod;
import com.leclowndu93150.thaumaturge.content.taint.block.BlockTaintFibre;
import com.leclowndu93150.thaumaturge.content.taint.block.BlockTaintSoil;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.leclowndu93150.thaumaturge.registry.TTWandParts;
import java.util.LinkedHashMap;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.neoforge.registries.DeferredBlock;
import velrondevs.botania.api.mana.ManaPool;

enum Grove {
   MANA("mana_tree", 150, "thalassite", "ice", 4188922),
   WILLOW("astral_willow", 200, "aurite", "silverwood", 13548543),
   BALANCE("balance_tree", 250, "aurite", "greatwood", 7466922),
   VOID("void_oak", 300, "thalassite", "obsidian", 13132799);

   static final TagKey<Biome> TAINT = TagKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("thaumaturge", "is_tainted"));
   final String id;
   final String cap;
   final String texture;
   final int vis;
   final int color;
   DeferredBlock<RotatedPillarBlock> log;
   DeferredBlock<LeavesBlock> leaves;
   DeferredBlock<SaplingBlock> sapling;

   private Grove(String nullxx, int nullxxx, String nullxxxx, String nullxxxxx, int nullxxxxxx) {
      this.id = nullxx;
      this.vis = nullxxx;
      this.cap = nullxxxx;
      this.texture = nullxxxxx;
      this.color = nullxxxxxx;
   }

   ResourceLocation key(String var1) {
      return ResourceLocation.fromNamespaceAndPath("botanic_thaumaturge", this.id + var1);
   }

   static void register() {
      for (Grove var3 : values()) {
         var3.setup();
      }
   }

   void setup() {
      TreeGrower var1 = new TreeGrower(
         this.key("").toString(), Optional.empty(), Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE, this.key(""))), Optional.empty()
      );
      this.log = Bridge.BLOCKS.registerBlock(this.id + "_log", var1x -> new RotatedPillarBlock(var1x) {
         protected void tick(BlockState var1, ServerLevel var2, BlockPos var3, RandomSource var4) {
            Grove.this.pulse(var2, var3);
         }
      }, Properties.ofFullCopy(Blocks.OAK_LOG));
      this.leaves = Bridge.BLOCKS.registerBlock(this.id + "_leaves", LeavesBlock::new, Properties.ofFullCopy(Blocks.OAK_LEAVES));
      this.sapling = Bridge.BLOCKS.registerBlock(this.id + "_sapling", var2 -> new SaplingBlock(var1, var2) {
         protected boolean mayPlaceOn(BlockState var1, BlockGetter var2x, BlockPos var3) {
            return super.mayPlaceOn(var1, var2x, var3) || Grove.this == Grove.VOID && Grove.this.tainted(var1);
         }

         protected boolean canSurvive(BlockState var1, LevelReader var2x, BlockPos var3) {
            return Grove.this.soil(var2x, var3);
         }
      }, Properties.ofFullCopy(Blocks.OAK_SAPLING));
      Bridge.ITEMS.registerSimpleBlockItem(this.log);
      Bridge.ITEMS.registerSimpleBlockItem(this.leaves);
      Bridge.ITEMS.registerSimpleBlockItem(this.sapling);
      Bridge.ITEMS.registerSimpleItem(this.id + "_branch");
      Bridge.RODS.register(this.id + "_wand", () -> new WandRod(this.vis, 20, Bridge.texture("rod_" + this.texture), (var0, var1x) -> {}, true, false, true));
      Wildflowers.FEATURES.register(this.id, () -> new Feature<NoneFeatureConfiguration>(NoneFeatureConfiguration.CODEC) {
         public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> var1) {
            return Grove.this.grow(var1.level(), var1.origin(), var1.random());
         }
      });
   }

   ItemStack wand() {
      ItemStack var1 = ItemWand.create(
         (Item)TTItems.WAND.get(),
         (WandCap)TTWandParts.caps().get(ResourceLocation.fromNamespaceAndPath("botanic_thaumaturge", this.cap)),
         (WandRod)TTWandParts.rods().get(this.key("_wand")),
         false
      );
      var1.set(DataComponents.ITEM_NAME, Component.translatable("item.botanic_thaumaturge." + this.id + "_wand"));
      return var1;
   }

   boolean tainted(BlockState var1) {
      return var1.getBlock() instanceof BlockTaintSoil;
   }

   boolean soil(LevelReader var1, BlockPos var2) {
      BlockState var3 = var1.getBlockState(var2.below());
      return this == VOID
         ? this.tainted(var3) || var3.is(BlockTags.DIRT) && var1.getBiome(var2).is(TAINT)
         : var3.is(BlockTags.DIRT) && !var1.getBiome(var2).is(TAINT);
   }

   boolean grow(WorldGenLevel var1, BlockPos var2, RandomSource var3) {
      if (var2.getY() > var1.getMinBuildHeight() && this.soil(var1, var2) && var2.getY() + 10 < var1.getMaxBuildHeight()) {
         int var4 = (this == WILLOW ? 7 : (this == VOID ? 5 : 6)) + var3.nextInt(2);
         LinkedHashMap<BlockPos, Integer> var5 = new LinkedHashMap<>();

         for (int var6 = var4 - 3; var6 <= var4 + 1; var6++) {
            int var7 = var6 == var4 + 1 ? 1 : (var6 == var4 ? 2 : (this == WILLOW ? 3 : 2));

            for (int var8 = -var7; var8 <= var7; var8++) {
               for (int var9 = -var7; var9 <= var7; var9++) {
                  int var10 = Math.abs(var8) + Math.abs(var9);
                  if ((var10 != 0 || var6 >= var4) && var10 <= var7 + 1 && (var10 != var7 + 1 || var3.nextInt(4) != 0)) {
                     BlockPos var11 = var2.offset(var8, var6, var9);
                     var5.put(var11, var10 + Math.max(0, var6 - var4 + 1));
                     if (this == WILLOW && var6 == var4 - 3 && var10 == 3 && var3.nextBoolean()) {
                        int var12 = 1 + var3.nextInt(3);

                        for (int var13 = 1; var13 <= var12; var13++) {
                           var5.put(var11.below(var13), var10 + var13);
                        }
                     }
                  }
               }
            }
         }

         for (int var14 = 0; var14 < var4; var14++) {
            if (!this.free(var1, var2.above(var14))) {
               return false;
            }
         }

         for (BlockPos var17 : var5.keySet()) {
            if (!this.free(var1, var17)) {
               return false;
            }
         }

         for (int var16 = 0; var16 < var4; var16++) {
            var1.setBlock(var2.above(var16), ((RotatedPillarBlock)this.log.get()).defaultBlockState(), 3);
         }

         var5.forEach(
            (var2x, var3x) -> var1.setBlock(var2x, (BlockState)((LeavesBlock)this.leaves.get()).defaultBlockState().setValue(LeavesBlock.DISTANCE, var3x), 3)
         );
         if (this != VOID) {
            var1.scheduleTick(var2, (Block)this.log.get(), 100);
         }

         return true;
      } else {
         return false;
      }
   }

   boolean free(WorldGenLevel var1, BlockPos var2) {
      BlockState var3 = var1.getBlockState(var2);
      return var3.isAir() || var3.is(Blocks.SHORT_GRASS) || var3.is(Blocks.SNOW) || this == VOID && var3.getBlock() instanceof BlockTaintFibre;
   }

   void pulse(ServerLevel var1, BlockPos var2) {
      int var3 = 1;

      while (var3 < 10 && var1.getBlockState(var2.above(var3)).is((Block)this.log.get())) {
         var3++;
      }

      if (var3 >= 5 && var1.getBlockState(var2.above(var3)).is((Block)this.leaves.get())) {
         var1.scheduleTick(var2, (Block)this.log.get(), 100);
         if (!var1.hasNeighborSignal(var2)) {
            if (this == WILLOW) {
               for (int var4 = -1; var4 <= 1; var4++) {
                  for (int var5 = -1; var5 <= 1; var5++) {
                     BlockPos var6 = var2.offset(var4 * 16, 0, var5 * 16);
                     if (var1.hasChunkAt(var6) && AuraHelper.canAcceptVis(var1, var6, 1.0F)) {
                        AuraHelper.addVis(var1, var6, 1.0F);
                     }
                  }
               }
            } else {
               if (this == BALANCE) {
                  AuraHelper.drainFlux(var1, var2, 1.0F, false);
               }

               for (BlockPos var9 : BlockPos.betweenClosed(var2.offset(-5, -2, -5), var2.offset(5, 2, 5))) {
                  if (var1.hasChunkAt(var9) && var1.getBlockState(var9).hasBlockEntity()) {
                     BlockEntity var10 = var1.getBlockEntity(var9);
                     if (this == MANA && var10 instanceof ManaPool var7 && !var7.isFull()) {
                        var7.receiveMana(Math.min(250, var7.getMaxMana() - var7.getCurrentMana()));
                        var10.setChanged();
                     }

                     if (this == BALANCE && var10 instanceof ManaBloom var11) {
                        var11.balanceUntil = var1.getGameTime() + 105L;
                     }
                  }
               }
            }

            var1.sendParticles(FlowerDust.dust(this.color, 1.0F), var2.getX() + 0.5, var2.getY() + var3 - 0.5, var2.getZ() + 0.5, 6, 1.0, 0.6, 1.0, 0.03);
         }
      }
   }
}
