package dev.bt;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.ItemPickerMenu;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public final class CreativeSidebar {
   private static final ResourceLocation TAB = ResourceLocation.fromNamespaceAndPath("botanic_thaumaturge", "main");
   private static final CreativeGroup[] GROUPS = CreativeGroup.values();
   private static final int STEP = 12;

   public static boolean active(CreativeModeTab var0) {
      return var0 != null && TAB.equals(BuiltInRegistries.CREATIVE_MODE_TAB.getKey(var0));
   }

   private static int width(int var0) {
      return Math.min(108, Math.max(0, var0 - 2));
   }

   public static CreativeGroup hit(int var0, int var1, double var2, double var4) {
      double var6 = var4 - var1 - 3.0;
      return !(var2 < var0 - width(var0)) && !(var2 >= var0) && !(var6 < 0.0) && !(var6 >= 12 * GROUPS.length) && !(var6 % 12.0 >= 12.0)
         ? GROUPS[(int)var6 / 12]
         : null;
   }

   public static void draw(GuiGraphics var0, int var1, int var2, int var3, int var4, CreativeGroup var5) {
      int var6 = width(var1);
      if (var6 >= 12) {
         Font var7 = Minecraft.getInstance().font;
         CreativeGroup var8 = hit(var1, var2, var3, var4);

         for (CreativeGroup var12 : GROUPS) {
            int var13 = var2 + 3 + 12 * var12.ordinal();
            boolean var14 = var5 == var12;
            int var15 = var1 - var6 + (!var14 && var12 != var8 ? 3 : 0);
            var0.fill(var15, var13, var1, var13 + 12, -15067868);
            var0.fill(var15 + 1, var13 + 1, var1, var13 + 11, var14 ? -11979927 : (var12 == var8 ? -1648131 : -3685430));
            var0.fill(var15 + 1, var13 + 1, var1, var13 + 2, var14 ? -3301121 : -461057);
            var0.fill(var15 + 1, var13 + 10, var1, var13 + 11, var14 ? -13623218 : -8883072);
            if (var14) {
               var0.fill(var15 + 1, var13 + 2, var15 + 3, var13 + 10, -6619179);
            }

            MutableComponent var16 = Component.translatable(var12.label());
            int var17 = var7.width(var16);
            float var18 = Math.min(1.0F, (var1 - var15 - 7.0F) / Math.max(1, var17));
            var0.pose().pushPose();
            var0.pose().translate(var1 - 3 - var17 * var18, var13 + (12.0F - 9.0F * var18) / 2.0F + 0.5F, 0.0F);
            var0.pose().scale(var18, var18, 1.0F);
            var0.drawString(var7, var16, 0, 0, var14 ? -1 : -14672853, false);
            var0.pose().popPose();
         }
      }
   }

   public static void apply(CreativeModeInventoryScreen var0, CreativeModeTab var1, CreativeGroup var2) {
      ItemPickerMenu var3 = (ItemPickerMenu)var0.getMenu();
      var3.items.clear();

      for (ItemStack var5 : var1.getDisplayItems()) {
         ResourceLocation var6 = BuiltInRegistries.ITEM.getKey(var5.getItem());
         if (var2 == CreativeGroup.ALL || CreativeGroup.group(var6.getPath()) == var2) {
            var3.items.add(var5);
         }
      }

      var3.scrollTo(0.0F);
   }
}
