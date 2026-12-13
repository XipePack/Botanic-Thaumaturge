package dev.bt;

import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.neoforged.neoforge.registries.DeferredBlock;

final class GlassDoors {
   static void register() {
      add("glass_door");

      for (DyeColor var3 : DyeColor.values()) {
         add(var3.getName() + "_stained_glass_door");
      }

      add("mana_glass_door");
      add("elf_glass_door");
   }

   private static void add(String var0) {
      DeferredBlock var1 = Bridge.BLOCKS
         .registerBlock(
            var0,
            var0x -> new DoorBlock(BlockSetType.COPPER, var0x),
            Properties.ofFullCopy(Blocks.OAK_DOOR)
               .sound(SoundType.GLASS)
               .noOcclusion()
               .strength(0.7F)
               .isViewBlocking((var0x, var1x, var2) -> false)
               .isSuffocating((var0x, var1x, var2) -> false)
         );
      Bridge.ITEMS.register(var0, () -> new DoubleHighBlockItem((Block)var1.get(), new net.minecraft.world.item.Item.Properties()));
   }
}
