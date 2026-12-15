package dev.bt.mixin;

import com.leclowndu93150.thaumaturge.api.research.IResearchEntry;
import com.leclowndu93150.thaumaturge.client.render.research.EntryIconRenderer;
import dev.bt.Bridge;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=EntryIconRenderer.class, remap=false)
abstract class ResearchArtMixin {
    // The browser resolves its icons independently of the detail view.
    @ModifyVariable(method="render(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IILcom/leclowndu93150/thaumaturge/api/research/IResearchEntry;Lcom/leclowndu93150/thaumaturge/client/render/research/EntryIconRenderer$Status;Ljava/lang/Object;ZZZ)V",
            at=@At("HEAD"), argsOnly=true, index=5, remap=false)
    private static Object bt$browser(Object icon, GuiGraphicsExtractor graphics, int x, int y, IResearchEntry entry,
            EntryIconRenderer.Status status, Object original, boolean a, boolean b, boolean c) {
        return Bridge.researchArt(entry.nameKey(), icon);
    }

    @Inject(method="resolveIcon", at=@At("HEAD"), cancellable=true, remap=false)
    private static void bt$detail(IResearchEntry entry, long time, CallbackInfoReturnable<Object> result) {
        Object icon = Bridge.researchArt(entry.nameKey(), null);
        if (icon != null) result.setReturnValue(icon);
    }
}
