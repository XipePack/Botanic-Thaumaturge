package dev.bt;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class ResonanceRenderer implements BlockEntityRenderer<Resonator> {
   static final int[] COLOR = new int[]{16729690, 16759609, 3407793, 10064127};

   public AABB getRenderBoundingBox(Resonator var1) {
      return new AABB(var1.getBlockPos()).inflate(var1.active ? 5.5 : 1.0);
   }

   public void render(Resonator var1, float var2, PoseStack var3, MultiBufferSource var4, int var5, int var6) {
      boolean var7 = var1.getBlockState().is((Block)Resonator.ALTAR.get());
      if (!var1.item.isEmpty() || var7) {
         Level var8 = var1.getLevel();
         float var9 = (float)(var8 == null ? 0L : var8.getGameTime() % 36000L) + var2;
         var3.pushPose();
         var3.translate(0.5, 0.0, 0.5);
         if (!var1.item.isEmpty()) {
            var3.pushPose();
            var3.translate(0.0, (var7 ? 1.32 : 1.28) + 0.055 * Math.sin(var9 * 0.075), 0.0);
            var3.mulPose(Axis.YP.rotation(var9 * 0.035F));
            float var10 = var7 ? 1.45F : 1.0F;
            var3.scale(var10, var10, var10);
            Minecraft.getInstance().getItemRenderer().renderStatic(var1.item, ItemDisplayContext.GROUND, 15728880, var6, var3, var4, var8, 0);
            var3.popPose();
         }

         if (var7) {
            ArcaneRenderer.Mesh var13 = new ArcaneRenderer.Mesh(var3, var4, var6);
            var3.pushPose();
            var3.translate(0.0, 0.84, 0.0);
            var13.ring(0.42, var9 * 0.016, 0.0, var1.charging ? 4912639 : 16751444);
            var3.popPose();
            if (var1.active) {
               var3.pushPose();
               var3.translate(0.0, 0.035, 0.0);
               var13.ring(1.7, var9 * 0.017, 0.0, 8904191);
               var13.ring(1.82, -var9 * 0.009, 0.0, 13079807);
               var3.popPose();
               FocusRenderer.soft(var13);
               var3.pushPose();
               var3.translate(0.0, 1.32, 0.0);
               FocusRenderer.flare(var13, var9, 10545919, 1.26);
               var3.popPose();
               var3.translate(0.0, 4.5, 0.0);

               for (int var11 = 0; var11 < 4; var11++) {
                  int[] var12 = ResonanceRules.TOWERS[var11];
                  this.beam(var3, var13, var12[0], -0.88F, var12[1], COLOR[var11], var9 + var11 * 12);
               }

               this.beam(var3, var13, 0.0F, -3.15F, 0.0F, 16775935, var9);
            }
         }

         var3.popPose();
      }
   }

   void beam(PoseStack var1, ArcaneRenderer.Mesh var2, float var3, float var4, float var5, int var6, float var7) {
      var1.pushPose();
      Vector3f var8 = new Vector3f(var3, var4, var5);
      float var9 = var8.length();
      var1.mulPose(new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), var8.normalize()));
      boolean var10 = var3 == 0.0F && var5 == 0.0F;
      double var11 = var7 % 54.0F / 54.0;
      double var13 = var10 ? var11 : 1.0 - var11;
      double var15 = (var10 ? 0.22 : 0.148) * (1.0 + 0.055 * Math.sin(var7 * 0.14));

      for (int var17 = 0; var17 < 3; var17++) {
         var1.mulPose(Axis.YP.rotationDegrees(60.0F));

         for (byte var18 = -1; var18 <= 1; var18 += 2) {
            this.strip(var2, 0.0, var9, var15 * var18, var6, 74, 74);
            this.strip(var2, 0.0, var9, var15 * var18 * 0.4, var6, 145, 145);
            this.strip(var2, 0.0, var9, var15 * var18 * 0.1, 16777215, 195, 195);
            double var19 = var9 * var13;
            int var21 = (int)(178.0 * Math.sin(Math.PI * var13));
            this.strip(var2, Math.max(0.0, var19 - 0.53), var19, var15 * var18 * 0.65, 16775935, 0, var21);
            this.strip(var2, var19, Math.min((double)var9, var19 + 0.53), var15 * var18 * 0.65, 16775935, var21, 0);
         }
      }

      var1.popPose();
   }

   void strip(ArcaneRenderer.Mesh var1, double var2, double var4, double var6, int var8, int var9, int var10) {
      FocusRenderer.pt(var1, 0.0, var2, var8, var9);
      FocusRenderer.pt(var1, var6, var2, var8, 0);
      FocusRenderer.pt(var1, var6, var4, var8, 0);
      FocusRenderer.pt(var1, 0.0, var4, var8, var10);
   }
}
