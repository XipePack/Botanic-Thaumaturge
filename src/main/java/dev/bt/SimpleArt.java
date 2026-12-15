package dev.bt;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;

final class SimpleArt {
   static void render(Machines var0, float var1, PoseStack var2, MultiBufferSource var3, int var4, int var5) {
      if (var0.kind != Machines.Kind.ESSENTIA_POOL && var0.getLevel() != null) {
         double var6 = (float)(var0.getLevel().getGameTime() % 36000L) + var1;
         double var8 = Math.max(0.0, Math.min(1.0, (double)var0.getCurrentMana() / Math.max(1, var0.getMaxMana())));
         double var10 = 0.8 + 0.2 * var8;
         ArcaneRenderer.Mesh var12 = new ArcaneRenderer.Mesh(var2, var3, var5);
         var2.pushPose();
         var2.translate(0.5, 0.625 + 0.025 * Math.sin(var6 * 0.065), 0.5);
         var2.mulPose(Axis.YP.rotation((float)(var6 * 0.022)));
         if (var0.kind == Machines.Kind.AURA_STABILIZER) {
            var12.gem(0.126, 0.25, 10158013, 1413998, var10);
            var12.ring(0.224, var6 * 0.018, 0.28, 16767621);
         } else if (var0.kind == Machines.Kind.MANA_CONDENSER) {
            double var13 = 0.159 + 0.009 * Math.sin(var6 * 0.095);

            for (int var15 = -4; var15 < 4; var15++) {
               double var16 = var15 * Math.PI / 8.0;
               double var18 = var16 + (Math.PI / 8);
               var12.band(
                  var13 * Math.cos(var16),
                  var13 * Math.sin(var16),
                  var13 * Math.cos(var18),
                  var13 * Math.sin(var18),
                  var15 >= 2 ? 11862015 : (var15 >= 0 ? 5889023 : (var15 >= -2 ? 2136819 : 2246056)),
                  var10,
                  12
               );
            }
         } else if (var0.kind == Machines.Kind.VIS_CONVERTER) {
            var2.mulPose(Axis.ZP.rotation(0.36F));
            var12.gem(0.142, 0.188, 15773951, 8729047, var10);
         } else if (var0.kind == Machines.Kind.ASTRAL_ACCUMULATOR) {
            var12.gem(0.21, 0.302, 3754158, 2693475, var10);

            for (int var22 = 0; var22 < 16; var22++) {
               double var14 = 0.19 * Math.sin(var22 * 17.9);
               double var23 = var22 * 2.4;
               double var24 = 0.21 * (1.0 - Math.abs(var14) / 0.302);
               double var20 = 0.26 + 0.16 * Math.sin(var22 + var6 * 0.08);
               var12.cube(
                  16.0 * var24 * Math.cos(var23), 16.0 * var14, 16.0 * var24 * Math.sin(var23), var20, var20, var20, var22 % 3 == 0 ? 16767623 : 11923199, 1.0
               );
            }
         }

         var2.popPose();
      }
   }

   static void altar(Nexus var0, float var1, PoseStack var2, MultiBufferSource var3, int var4, float var5) {
      if (var0.getLevel() != null) {
         double var6 = (float)(var0.getLevel().getGameTime() % 36000L) + var1;
         ArcaneRenderer.Mesh var8 = new ArcaneRenderer.Mesh(var2, var3, var4);
         var2.pushPose();
         var2.translate(0.5, 0.636, 0.5);
         var8.ring(0.273, var6 * 0.009, 0.0, 11366647);
         var2.mulPose(Axis.YP.rotationDegrees(45.0F));

         for (int var9 = 0; var9 < 4; var9++) {
            var2.mulPose(Axis.YP.rotationDegrees(90.0F));
            var8.cube(1.45, 0.0, 0.0, 3.3, 0.08, 0.56, 15314943, 0.84 + 0.16 * Math.sin(var6 * 0.07));
            var8.cube(2.9, 0.0, 0.78, 0.56, 0.08, 1.6, 12352255, 1.0);
         }

         var2.popPose();
      }
   }
}
