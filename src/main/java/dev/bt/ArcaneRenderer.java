package dev.bt;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.resources.Identifier;

final class ArcaneRenderer<T extends Machines> implements DeviceRenderer<T> {
   static final Identifier WHITE = texture("white");
   static final Identifier SKY = block("galaxy");
   static final Identifier PRISM = block("prism");
   static final Identifier IVORY = block("ivory");
   static final int[] ASPECT = new int[]{16774268, 6873087, 16737598, 6347865, 16709115, 11694591};
   static final double TAU = Math.PI * 2;

   static Identifier block(String var0) {
      return Identifier.fromNamespaceAndPath("botanic_thaumaturge", "textures/block/arcane_" + var0 + ".png");
   }

   static Identifier texture(String var0) {
      return Identifier.fromNamespaceAndPath("botanic_thaumaturge", "textures/effect/" + var0 + ".png");
   }

   static void altar(Nexus var0, float var1, PoseStack var2, MultiBufferSource var3, int var4, float var5) {
      SimpleArt.altar(var0, var1, var2, var3, var4, var5);
   }

   public void render(T var1, float var2, PoseStack var3, MultiBufferSource var4, int var5, int var6) {
      SimpleArt.render(var1, var2, var3, var4, var5, var6);
   }

   static class Mesh {
      final PoseStack p;
      final MultiBufferSource buffers;
      final int overlay;
      VertexConsumer v;
      int alpha = 255;
      static final int[][] SIDES = new int[][]{{0, 2, 3, 1}, {4, 5, 7, 6}, {0, 4, 6, 2}, {1, 3, 7, 5}, {2, 6, 7, 3}, {0, 1, 5, 4}};
      static final double[] LUMA = new double[]{0.86, 0.94, 0.76, 0.82, 1.0, 0.65};

      Mesh(PoseStack var1, MultiBufferSource var2, int var3) {
         this.p = var1;
         this.buffers = var2;
         this.overlay = var3;
         this.plain();
      }

      void plain() {
         this.v = this.buffers.getBuffer(net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(ArcaneRenderer.WHITE));
      }

      void point(double var1, double var3, double var5, int var7, double var8, double var10, double var12) {
         this.v
            .addVertex(this.p.last(), (float)var1, (float)var3, (float)var5)
            .setColor((int)((var7 >> 16 & 0xFF) * var8), (int)((var7 >> 8 & 0xFF) * var8), (int)((var7 & 0xFF) * var8), this.alpha)
            .setUv((float)var10, (float)var12)
            .setOverlay(this.overlay)
            .setLight(15728880)
            .setNormal(this.p.last(), 0.0F, 1.0F, 0.0F);
      }

      void vertex(double var1, double var3, double var5, int var7, double var8) {
         this.point(var1 * Math.cos(var5), var3, var1 * Math.sin(var5), var7, var8, 0.0, 0.0);
      }

      void band(double var1, double var3, double var5, double var7, int var9, double var10, int var12) {
         for (int var13 = 0; var13 < var12; var13++) {
            double var14 = (Math.PI * 2) * var13 / var12;
            double var16 = (Math.PI * 2) * (var13 + 1) / var12;
            double var18 = var10 * (0.82 + 0.18 * Math.cos(var14 + 0.4));
            this.vertex(var1, var3, var14, var9, var18);
            this.vertex(var1, var3, var16, var9, var18);
            this.vertex(var5, var7, var16, var9, var18);
            this.vertex(var5, var7, var14, var9, var18);
         }
      }

      void gem(double var1, double var3, int var5, int var6, double var7) {
         this.band(var1, 0.0, 0.0, var3, var5, var7, 6);
         this.band(var1, 0.0, 0.0, -var3, var6, var7 * 0.87, 6);
      }

      void ring(double var1, double var3, double var5, int var7) {
         this.p.pushPose();
         this.p.mulPose(Axis.YP.rotation((float)(var3 % (Math.PI * 2))));
         this.p.mulPose(Axis.XP.rotation((float)var5));
         this.band(var1, 0.0, var1 - 0.021, 0.0, var7, 1.0, 32);
         this.band(var1, -0.008, var1, 0.008, var7, 0.85, 32);

         for (int var8 = 0; var8 < 4; var8++) {
            this.p.mulPose(Axis.YP.rotationDegrees(90.0F));
            this.p.pushPose();
            this.p.translate(var1, 0.0, 0.0);
            this.gem(0.025, 0.033, 16777151, var7, 1.0);
            this.p.popPose();
         }

         this.p.popPose();
      }

      void cube(double var1, double var3, double var5, double var7, double var9, double var11, int var13, double var14) {
         for (int var16 = 0; var16 < 6; var16++) {
            for (int var17 = 0; var17 < 4; var17++) {
               int var18 = SIDES[var16][var17];
               double var19 = var16 >= 2 && var16 <= 3 ? var18 >> 2 & 1 : var18 & 1;
               double var21 = var16 > 3 ? var18 >> 2 & 1 : 1 - (var18 >> 1 & 1);
               this.point(
                  (var1 + ((var18 & 1) - 0.5) * var7) / 16.0,
                  (var3 + ((var18 >> 1 & 1) - 0.5) * var9) / 16.0,
                  (var5 + ((var18 >> 2 & 1) - 0.5) * var11) / 16.0,
                  var13,
                  var14 * LUMA[var16],
                  var19,
                  var21
               );
            }
         }
      }

      void surface(Identifier var1) {
         this.v = this.buffers.getBuffer(net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(var1));
      }

      void petal(double var1, double var3) {
         this.p.pushPose();
         this.p.translate(0.13, 0.0, 0.0);
         this.p.mulPose(Axis.ZP.rotation((float)(0.86 - 0.48 * var1)));
         this.surface(ArcaneRenderer.IVORY);
         this.cube(2.85, 0.0, 0.0, 5.7, 1.65, 4.1, 16777215, 0.94);
         this.cube(5.8, 0.0, 0.0, 0.7, 1.45, 3.2, 16777215, 1.0);
         this.plain();
         this.cube(2.85, 0.85, 0.0, 3.7, 0.1, 0.76, 3398346, 0.53 + 0.4 * var3);
         this.cube(4.0, 0.87, 0.0, 0.75, 0.11, 2.1, 7269850, 0.59 + 0.38 * var3);
         this.cube(0.48, 0.0, 0.0, 1.0, 1.85, 4.23, 16763749, 0.97);
         this.p.popPose();
      }
   }
}
