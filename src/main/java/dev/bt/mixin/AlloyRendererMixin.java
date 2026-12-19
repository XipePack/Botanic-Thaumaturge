package dev.bt.mixin;
import dev.bt.LivingSmelter;
import com.leclowndu93150.thaumaturge.client.render.blockentity.AdvancedAlchemicalFurnaceRenderer;
import com.leclowndu93150.thaumaturge.content.essentia.advancedfurnace.BlockEntityAdvancedAlchemicalFurnace;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.rendertype.*;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value=AdvancedAlchemicalFurnaceRenderer.class,remap=false)
abstract class AlloyRendererMixin {
    @Unique private static final ThreadLocal<Boolean> bt$plated = ThreadLocal.withInitial(()->false);
     @Inject(method="submit(Lcom/leclowndu93150/thaumaturge/client/render/blockentity/AdvancedAlchemicalFurnaceRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",at=@At("HEAD"))
     private void bt$begin(com.leclowndu93150.thaumaturge.client.render.blockentity.AdvancedAlchemicalFurnaceRenderState state,PoseStack pose,SubmitNodeCollector nodes,net.minecraft.client.renderer.state.level.CameraRenderState camera,org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){
         bt$plated.set(net.minecraft.client.Minecraft.getInstance().level.getBlockState(state.blockPos).getOptionalValue(LivingSmelter.PLATED).orElse(false));
     }
     @Inject(method="submit(Lcom/leclowndu93150/thaumaturge/client/render/blockentity/AdvancedAlchemicalFurnaceRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",at=@At("RETURN"))
     private void bt$end(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){bt$plated.remove();}
     @ModifyVariable(method="submitPart",at=@At("HEAD"),argsOnly=true,ordinal=0)
     private static Identifier bt$texture(Identifier texture){
         if(!bt$plated.get())return texture;
         String path=texture.getPath();
         return Identifier.fromNamespaceAndPath("botanic_thaumaturge","textures/block/living_"+path.substring(path.lastIndexOf('/')+1));
     }
 }
 