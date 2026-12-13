package dev.bt;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;

final class FocusRenderer implements BlockEntityRenderer<PrismFocus> {
   public AABB getRenderBoundingBox(PrismFocus var1) {
      return new AABB(var1.getBlockPos()).inflate(0.95);
   }

   public void render(PrismFocus var1, float var2, PoseStack var3, MultiBufferSource var4, int var5, int var6) {
      boolean var7 = var1.getBlockState().is((Block)Resonator.GUIDE.get());
      float var8 = (float)(var1.getLevel() == null ? 0L : var1.getLevel().getGameTime() % 36000L) + var2;
      var8 += Math.floorMod(var1.getBlockPos().hashCode(), 97);
      ArcaneRenderer.Mesh var9 = new ArcaneRenderer.Mesh(var3, var4, var6);
      var3.pushPose();
      var3.translate(0.5, var7 ? 0.5 : 0.62 + 0.045 * Math.sin(var8 * 0.064), 0.5);
      var3.pushPose();
      var3.mulPose(Axis.YP.rotation(var8 * 0.024F));
      if (var7) {
         var9.ring(0.35, var8 * 0.028, 1.08, 16764787);
         var9.ring(0.3, -var8 * 0.032, -1.08, 6881273);
         var9.gem(0.155, 0.265, 15532031, 7855871, 1.0);

         for (int var10 = 0; var10 < 4; var10++) {
            var3.mulPose(Axis.YP.rotationDegrees(90.0F));
            var3.pushPose();
            var3.translate(0.32, 0.08 * Math.sin(var8 * 0.08 + var10 * Math.PI / 2.0), 0.0);
            var9.gem(0.045, 0.085, 16773049, 13203945, 1.0);
            var3.popPose();
         }
      } else {
         var9.band(0.0, -0.335, 0.155, -0.09, 7029973, 1.0, 6);
         var9.band(0.155, -0.09, 0.135, 0.145, 3972846, 1.0, 6);
         var9.band(0.135, 0.145, 0.0, 0.33, 9895929, 1.0, 6);
         var9.band(0.157, -0.091, 0.156, -0.076, 10812671, 1.0, 6);

         for (int var12 = 0; var12 < 6; var12++) {
            var3.mulPose(Axis.YP.rotationDegrees(60.0F));
            var3.pushPose();
            var3.translate(0.25, 0.135 * Math.sin(var8 * 0.052 + var12 * Math.PI / 3.0), 0.0);
            var9.gem(0.029, 0.069, 13041663, 9859311, 1.0);
            var3.popPose();
         }
      }

      var3.popPose();
      soft(var9);
      flare(var9, var8, var7 ? 16768416 : 12615167, var7 ? 0.74 : 1.04);
      var3.popPose();
   }

   static void soft(ArcaneRenderer.Mesh var0) {
      var0.v = var0.buffers.getBuffer(RenderType.entityTranslucentEmissive(ArcaneRenderer.WHITE));
   }

   static void pt(ArcaneRenderer.Mesh var0, double var1, double var3, int var5, int var6) {
      var0.alpha = var6;
      var0.point(var1, var3, 0.0, var5, 1.0, 0.5, 0.5);
   }

   static void flare(ArcaneRenderer.Mesh var0, float var1, int var2, double var3) {
      PoseStack var5 = var0.p;
      var5.pushPose();
      var5.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
      var5.mulPose(Axis.ZP.rotation(var1 * 0.006F));

      for (int var6 = 0; var6 < 16; var6++) {
         var5.mulPose(Axis.ZP.rotationDegrees(22.5F));
         double var7 = var3 * (0.75 + 0.21 * Math.cos(var6 * 7.7 + var1 * 0.048)) * (var6 % 2 == 0 ? 1.0 : 0.6);
         double var9 = var7 * (var6 % 3 == 0 ? 0.14 : 0.062);
         pt(var0, -0.016, 0.0, 16777215, 132);
         pt(var0, 0.016, 0.0, 16777215, 132);
         pt(var0, var9, var7, var2, 0);
         pt(var0, -var9, var7, var2, 0);
         pt(var0, 0.0, 0.0, var2, 102);
         pt(var0, 0.135, 0.33, var2, 0);
         pt(var0, 0.0, 0.36, var2, 0);
         pt(var0, -0.135, 0.33, var2, 0);
      }

      var5.popPose();
      var0.alpha = 255;
   }
}
