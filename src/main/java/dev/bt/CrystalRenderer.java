package dev.bt;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

final class CrystalRenderer implements ICurioRenderer {
   static final int[] COLORS = new int[]{16725836, 16750136, 16772439, 8976976, 2614206, 3391487, 6841087, 13982207};
   static final double[] X = new double[]{0.0, 5.0, 11.0, 19.0, 25.0, 29.0, 30.0};
   static final double[] Y = new double[]{4.0, -4.0, -1.0, 2.0, 6.0, 12.0, 16.0};

   public <T extends LivingEntity, M extends EntityModel<T>> void render(
      ItemStack var1,
      SlotContext var2,
      PoseStack var3,
      RenderLayerParent<T, M> var4,
      MultiBufferSource var5,
      int var6,
      float var7,
      float var8,
      float var9,
      float var10,
      float var11,
      float var12
   ) {
      if (!var2.entity().isInvisible() && var4.getModel() instanceof HumanoidModel var13) {
         var3.pushPose();
         var13.body.translateAndRotate(var3);
         var3.translate(0.0, 0.0, 0.235);
         ArcaneRenderer.Mesh var31 = new ArcaneRenderer.Mesh(var3, var5, OverlayTexture.NO_OVERLAY);
         var31.cube(0.0, 4.0, 0.0, 3.0, 4.0, 1.8, 13080914, 1.0);
         var31.cube(0.0, 4.0, 0.9, 1.8, 2.4, 0.6, 12396621, 1.0);
         double var15 = Math.sqrt(VisWings.charge(var1) / 1000000.0);

         for (int var20 : new int[]{-1, 1}) {
            var3.pushPose();
            var3.mulPose(Axis.YP.rotation(-var20 * 0.25F));

            for (int var21 = 1; var21 < X.length; var21++) {
               double var22 = X[var21] - X[var21 - 1];
               double var24 = Y[var21] - Y[var21 - 1];
               double var26 = 2.2 - 0.26 * var21;
               var3.pushPose();
               var3.translate(var20 * (X[var21] - var22 / 2.0) / 16.0, (Y[var21] - var24 / 2.0) / 16.0, 0.0);
               var3.mulPose(Axis.ZP.rotation((float)(var20 * Math.atan2(var24, var22))));
               var31.cube(0.0, 0.0, 0.0, Math.hypot(var22, var24) + 0.7, var26, var26, 2169904, 1.0);
               var31.cube(0.0, -var26 * 0.31, var26 * 0.5, Math.hypot(var22, var24), var26 * 0.23, 0.08, 6509158, 1.0);
               var3.popPose();
            }

            for (int var32 = 0; var32 < 8; var32++) {
               double var33 = 6.5 + var32 * 3.2;
               int var34 = 1;

               while (X[var34] < var33) {
                  var34++;
               }

               double var25 = Y[var34 - 1] + (var33 - X[var34 - 1]) * (Y[var34] - Y[var34 - 1]) / (X[var34] - X[var34 - 1]);
               var3.pushPose();
               var3.translate(var20 * var33 / 16.0, var25 / 16.0, 0.0);
               var3.mulPose(Axis.XP.rotation((float)(0.085 * Math.sin(var10 * 0.12 + var32) + 0.23 * var8 * Math.cos(var7 + var32 * 0.2))));
               var31.cube(0.0, 0.8, 0.0, 0.65, 2.0, 0.65, 11302721, 1.0);
               var31.cube(0.0, 1.6, 0.0, 1.35, 0.55, 1.35, 16766847, 1.0);
               double var27 = 2.8 + 0.65 * Math.sin(var32 * 0.65);
               var3.translate(0.0, (var27 + 1.6) / 16.0, 0.0);
               var3.mulPose(Axis.YP.rotation(var10 * 0.028F + var32));
               double var29 = 0.66 + 0.25 * var15 + (var15 > 0.0 ? 0.09 * Math.sin(var10 * 0.12 - var32) : 0.0);
               var31.gem(0.082, var27 / 16.0, COLORS[var32], COLORS[var32], var29);
               var31.gem(0.084, 0.035, 16777215, COLORS[var32], var29);
               var3.popPose();
            }

            var3.popPose();
         }

         var3.popPose();
      }
   }
}
