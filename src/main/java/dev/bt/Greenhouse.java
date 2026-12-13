package dev.bt;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.state.BlockState;

final class Greenhouse {
   static final ResourceLocation MANA = ResourceLocation.fromNamespaceAndPath("botania", "mana_glass");
   static final ResourceLocation ELF = ResourceLocation.fromNamespaceAndPath("botania", "elf_glass");

   static int multiplier(Level var0, BlockPos var1, BlockPos var2) {
      return var1.getY() != var2.getY() ? 1 : GlassRules.multiplier((var2x, var3, var4) -> {
         BlockPos var5 = var1.offset(var2x, var3, var4);
         if (!var0.hasChunkAt(var5)) {
            return GlassRules.Cell.MISSING;
         } else {
            BlockState var6 = var0.getBlockState(var5);
            ResourceLocation var7 = BuiltInRegistries.BLOCK.getKey(var6.getBlock());
            if (MANA.equals(var7)) {
               return GlassRules.Cell.MANA;
            } else if (ELF.equals(var7)) {
               return GlassRules.Cell.ELF;
            } else if (var6.is(Blocks.GLASS) || var6.getBlock() instanceof StainedGlassBlock) {
               return GlassRules.Cell.GLASS;
            } else if (var6.is(BlockTags.LOGS)) {
               return GlassRules.Cell.LOG;
            } else {
               return var6.getBlock() instanceof DoorBlock ? GlassRules.Cell.DOOR : GlassRules.Cell.OPEN;
            }
         }
      }, var2.getX() - var1.getX(), var2.getZ() - var1.getZ());
   }

   static boolean roll(Level var0, BlockPos var1, BlockPos var2, int var3) {
      if (Spirits.blessing(var0, var1)) {
         var3 = SpiritRules.boosted(var3);
      }

      int var4 = var0.random.nextInt(1000);
      return var4 < var3 || var4 < GlassRules.chance(var3, 4) && var4 < GlassRules.chance(var3, multiplier(var0, var1, var2));
   }
}
