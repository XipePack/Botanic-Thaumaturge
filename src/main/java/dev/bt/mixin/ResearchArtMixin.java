package dev.bt.mixin;

import com.leclowndu93150.thaumaturge.api.research.IResearchEntry;
import com.leclowndu93150.thaumaturge.client.render.research.EntryIconRenderer;
import com.leclowndu93150.thaumaturge.client.render.research.EntryIconRenderer.Status;
import dev.bt.Bridge;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {EntryIconRenderer.class},
   remap = false
)
abstract class ResearchArtMixin {
   @ModifyVariable(
      method = {"render(Lnet/minecraft/client/gui/GuiGraphics;IILcom/leclowndu93150/thaumaturge/api/research/IResearchEntry;Lcom/leclowndu93150/thaumaturge/client/render/research/EntryIconRenderer$Status;Ljava/lang/Object;ZZZ)V"},
      at = @At("HEAD"),
      argsOnly = true,
      index = 5,
      remap = false
   )
   private static Object bt$browser(
      Object var0, GuiGraphics var1, int var2, int var3, IResearchEntry var4, Status var5, Object var6, boolean var7, boolean var8, boolean var9
   ) {
      return Bridge.researchArt(var4.nameKey(), var0);
   }

   @Inject(
      method = {"resolveIcon"},
      at = @At("HEAD"),
      cancellable = true,
      remap = false
   )
   private static void bt$detail(IResearchEntry var0, long var1, CallbackInfoReturnable<Object> var3) {
      Object var4 = Bridge.researchArt(var0.nameKey(), null);
      if (var4 != null) {
         var3.setReturnValue(var4);
      }
   }
}
