package dev.bt;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(
   modid = "botanic_thaumaturge",
   value = {Dist.CLIENT}
)
public class VaultScreen extends AbstractContainerScreen<VaultMenu> {
   @SubscribeEvent
   public static void register(RegisterMenuScreensEvent var0) {
      var0.register(VaultMenu.MINE.get(), VaultScreen::new);
      var0.register(VaultMenu.LIGHT.get(), VaultScreen::new);
      var0.register(VaultMenu.THAUM.get(), VaultScreen::new);
      var0.register(VaultMenu.GOLD.get(), VaultScreen::new);
      var0.register(VaultMenu.ENDER.get(), VaultScreen::new);
   }

   VaultScreen(VaultMenu var1, Inventory var2, Component var3) {
      super(var1, var2, var3);
      this.inventoryLabelY = 73;
   }

   protected void renderBg(GuiGraphics var1, float var2, int var3, int var4) {
      var1.blit(
         Meteor.id("textures/gui/"+menu.mine.texture+".png"), this.leftPos, this.topPos, 0.0F, 0.0F, 176, 166, 176, 166
      );
   }

   protected void renderLabels(GuiGraphics var1, int var2, int var3) {
      var1.drawString(this.font, this.font.plainSubstrByWidth(this.title.getString(), 139), 8, 6, -199425, false);
      var1.drawString(this.font, this.playerInventoryTitle, 8, 73, -199425, false);
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      super.render(var1, var2, var3, var4);
      this.renderTooltip(var1, var2, var3);
   }
}