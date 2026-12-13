package dev.bt.mixin;

import dev.bt.CreativeGroup;
import dev.bt.CreativeSidebar;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {CreativeModeInventoryScreen.class},
   remap = false
)
abstract class CreativeSectionsMixin {
   @Shadow
   private static CreativeModeTab selectedTab;
   @Shadow
   private float scrollOffs;
   @Unique
   private CreativeGroup bt$current = CreativeGroup.ALL;

   @Inject(
      method = {"selectTab", "refreshCurrentTabContents"},
      at = {@At("TAIL")},
      remap = false
   )
   private void bt$restore(CallbackInfo var1) {
      if (CreativeSidebar.active(selectedTab) && this.bt$current != null && this.bt$current != CreativeGroup.ALL) {
         this.scrollOffs = 0.0F;
         CreativeSidebar.apply((CreativeModeInventoryScreen)(Object)this, selectedTab, this.bt$current);
      }
   }

   @Inject(
      method = {"renderBg"},
      at = {@At("TAIL")},
      remap = false
   )
   private void bt$draw(GuiGraphics var1, float var2, int var3, int var4, CallbackInfo var5) {
      if (CreativeSidebar.active(selectedTab)) {
         CreativeModeInventoryScreen var6 = (CreativeModeInventoryScreen)(Object)this;
         CreativeSidebar.draw(var1, var6.getGuiLeft(), var6.getGuiTop(), var3, var4, this.bt$current);
      }
   }

   @Inject(
      method = {"mouseClicked"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void bt$select(double var1, double var3, int var5, CallbackInfoReturnable<Boolean> var6) {
      if (CreativeSidebar.active(selectedTab)) {
         CreativeModeInventoryScreen var7 = (CreativeModeInventoryScreen)(Object)this;
         CreativeGroup var8 = CreativeSidebar.hit(var7.getGuiLeft(), var7.getGuiTop(), var1, var3);
         if (var8 != null) {
            if (var5 == 0) {
               this.bt$current = var8;
               this.scrollOffs = 0.0F;
               CreativeSidebar.apply(var7, selectedTab, var8);
            }

            var6.setReturnValue(true);
         }
      }
   }
}
