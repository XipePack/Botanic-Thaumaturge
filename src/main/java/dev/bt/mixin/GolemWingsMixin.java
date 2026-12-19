package dev.bt.mixin;
import com.leclowndu93150.thaumaturge.client.golem.GolemRenderer;
import com.leclowndu93150.thaumaturge.content.golem.EntityThaumaturgeGolem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.bt.GolemModules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=GolemRenderer.class,remap=false)
abstract class GolemWingsMixin {
    @Inject(method="submit(Lcom/leclowndu93150/thaumaturge/client/golem/GolemRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",at=@At("TAIL"))
     private void bt$wings(com.leclowndu93150.thaumaturge.client.golem.GolemRenderState e,PoseStack pose,net.minecraft.client.renderer.SubmitNodeCollector buffers,net.minecraft.client.renderer.state.level.CameraRenderState camera,CallbackInfo ci){
         if(e.invisible || e.props==null || e.props.addon().ability()!=GolemModules.Module.WINGS)return;
         var item=new net.minecraft.client.renderer.item.ItemStackRenderState();
         Minecraft.getInstance().getItemModelResolver().updateForTopItem(item,new ItemStack(GolemModules.Module.WINGS.item()),ItemDisplayContext.NONE,Minecraft.getInstance().level,null,0);
         pose.pushPose();
         pose.mulPose(Axis.YP.rotationDegrees(180-e.bodyRot));
         pose.translate(0,e.boundingBoxHeight*.61,.155);
         float angle=28+(e.speedSq<.001?5:26)*Mth.sin(e.ageInTicks*.72f);
         for(int sign=-1;sign<=1;sign+=2){
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-sign*angle));
            pose.translate(sign*.23,.09,0);
            pose.scale(sign*.56f,.56f,.56f);
            item.submit(pose,buffers,e.lightCoords,OverlayTexture.NO_OVERLAY,0);
            pose.popPose();
        }
        pose.popPose();
    }
}