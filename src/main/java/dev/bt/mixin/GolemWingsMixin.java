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
    @Inject(method="render(Lcom/leclowndu93150/thaumaturge/content/golem/EntityThaumaturgeGolem;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",at=@At("TAIL"))
    private void bt$wings(EntityThaumaturgeGolem e,float yaw,float dt,PoseStack pose,MultiBufferSource buffers,int light,CallbackInfo ci){
        if(e.isInvisible() || e.properties().addon().ability()!=GolemModules.Module.WINGS)return;
        var stack=new ItemStack(GolemModules.Module.WINGS.item());
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180-Mth.rotLerp(dt,e.yBodyRotO,e.yBodyRot)));
        pose.translate(0,e.getBbHeight()*.61,.155);
        float angle=28+(e.onGround()?5:26)*Mth.sin((e.tickCount+dt)*.72f);
        for(int sign=-1;sign<=1;sign+=2){
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-sign*angle));
            pose.translate(sign*.23,.09,0);
            pose.scale(sign*.56f,.56f,.56f);
            Minecraft.getInstance().getItemRenderer().renderStatic(stack,ItemDisplayContext.NONE,light,OverlayTexture.NO_OVERLAY,pose,buffers,e.level(),0);
            pose.popPose();
        }
        pose.popPose();
    }
}