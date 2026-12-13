package dev.bt;

import java.util.function.Function;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

final class Architecture {
   static final DeferredItem<Item> INGOT = Bridge.ITEMS.registerSimpleItem("cuprium_ingot");
   static final DeferredItem<Item> NUGGET = Bridge.ITEMS.registerSimpleItem("cuprium_nugget");

   static void register() {
      for (Grove var3 : Grove.values()) {
         String var4 = var3.id + "_";

         Block var5 = switch (var3) {
            case MANA -> Blocks.WARPED_PLANKS;
            case WILLOW -> Blocks.CHERRY_PLANKS;
            case BALANCE -> Blocks.OAK_PLANKS;
            case VOID -> Blocks.CRIMSON_PLANKS;
         };
         family(var4, var5, true);
         item(var4 + "fence", FenceBlock::new, Blocks.OAK_FENCE);
         item(var4 + "fence_gate", var0 -> new FenceGateBlock(WoodType.OAK, var0), Blocks.OAK_FENCE_GATE);
         item(var4 + "panel", Block::new, var5);
         item(var4 + "pillar", RotatedPillarBlock::new, var5);
         item(var4 + "lamp", var0 -> new Block(var0.lightLevel(var0x -> 15)), var5);
      }

      family("aurite_", Blocks.STONE_BRICKS, false);
      family("cuprium_", Blocks.STONE_BRICKS, false);
      item("cuprium_block", Block::new, Blocks.COPPER_BLOCK);
      family("thalassite_", Blocks.STONE_BRICKS, false);
   }

   private static void family(String var0, Block var1, boolean var2) {
      item(var0 + (var2 ? "planks" : "bricks"), Block::new, var1);
      item(var0 + "slab", SlabBlock::new, var2 ? Blocks.OAK_SLAB : Blocks.STONE_BRICK_SLAB);
      item(var0 + "stairs", var1x -> new StairBlock(var1.defaultBlockState(), var1x), var2 ? Blocks.OAK_STAIRS : Blocks.STONE_BRICK_STAIRS);
      if (!var2) {
         item(var0 + "relief", Block::new, var1);
      }
   }

   private static <B extends Block> void item(String var0, Function<Properties, B> var1, Block var2) {
      DeferredBlock var3 = Bridge.BLOCKS.registerBlock(var0, var1, Properties.ofFullCopy(var2));
      Bridge.ITEMS.registerSimpleBlockItem(var3);
   }
}
