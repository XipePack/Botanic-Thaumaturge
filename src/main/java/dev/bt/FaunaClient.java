package dev.bt;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers;

@EventBusSubscriber(
   modid = "botanic_thaumaturge",
   value = {Dist.CLIENT}
)
public final class FaunaClient {
   @SubscribeEvent
   public static void register(RegisterRenderers var0) {
      for (Fauna var4 : Fauna.values()) {
         var0.registerEntityRenderer(var4.type.get(), var1 -> new FaunaClient.Renderer(var1, var4));
      }
   }

   static class Renderer extends MobRenderer<WildMob, FaunaClient.Shape> {
      final ResourceLocation texture;

      Renderer(Context var1, final Fauna var2) {
         super(var1, new FaunaClient.Shape(var2), var2.width * 0.48F);
         this.texture = ResourceLocation.fromNamespaceAndPath("botanic_thaumaturge", "textures/entity/" + var2.id + ".png");
         if (var2 != Fauna.VOID) {
            this.addLayer(
               new EyesLayer<WildMob, FaunaClient.Shape>(this) {
                  final RenderType light = RenderType.eyes(
                     ResourceLocation.fromNamespaceAndPath("botanic_thaumaturge", "textures/entity/" + var2.id + "_light.png")
                  );

                  public RenderType renderType() {
                     return this.light;
                  }
               }
            );
         }
      }

      public ResourceLocation getTextureLocation(WildMob var1) {
         return this.texture;
      }
   }

   static class Shape extends HierarchicalModel<WildMob> {
      final ModelPart root;
      final Fauna f;
      final Map<String, ModelPart> parts = new HashMap<>();

      Shape(Fauna var1) {
         this.f = var1;
         FaunaDesign var2 = new FaunaDesign(var1.id);
         MeshDefinition var3 = new MeshDefinition();
         HashMap var4 = new HashMap();
         var4.put("root", var3.getRoot());

         for (FaunaDesign.Joint var6 : var2.joints) {
            var4.put(
               var6.name(),
               ((PartDefinition)var4.get(var6.parent()))
                  .addOrReplaceChild(
                     var6.name(), CubeListBuilder.create(), PartPose.offsetAndRotation(var6.x(), var6.y(), var6.z(), var6.pitch(), var6.yaw(), var6.roll())
                  )
            );
         }

         int var8 = 0;

         for (FaunaDesign.Box var7 : var2.boxes) {
            ((PartDefinition)var4.get(var7.parent()))
               .addOrReplaceChild(
                  "box" + var8++,
                  CubeListBuilder.create()
                     .texOffs(var7.u(), var7.v())
                     .addBox(-var7.w() / 2.0F, -var7.h() / 2.0F, -var7.d() / 2.0F, var7.w(), var7.h(), var7.d()),
                  PartPose.offsetAndRotation(var7.x(), var7.y(), var7.z(), var7.pitch(), var7.yaw(), var7.roll())
               );
         }

         this.root = LayerDefinition.create(var3, 256, 256).bakeRoot();
         this.parts.put("root", this.root);

         for (FaunaDesign.Joint var11 : var2.joints) {
            this.parts.put(var11.name(), this.parts.get(var11.parent()).getChild(var11.name()));
         }
      }

      public ModelPart root() {
         return this.root;
      }

      public void setupAnim(WildMob var1, float var2, float var3, float var4, float var5, float var6) {
         this.parts.values().forEach(ModelPart::resetPose);
         if (this.f == Fauna.FLOWER || this.f == Fauna.EATER) {
            this.root.yRot = var5 * (float) (Math.PI / 180.0);
         }

         float var7 = Mth.sin(var1.getAttackAnim(var4 % 1.0F) * (float) Math.PI);
         if (this.f == Fauna.FLOWER) {
            boolean var19 = var1.isAggressive();
            this.parts.get("bud").visible = !var19;
            ModelPart var22 = this.parts.get("mouth");
            var22.visible = var19;
            var22.xRot = -0.35F;
            var22.z = -var7 * 2.0F;

            for (int var29 : new int[]{-1, 1}) {
               this.parts.get("jaw" + var29).xRot = var29 * (0.38F + 0.25F * Mth.sin(var4 * 0.32F));
            }

            for (int var25 = 0; var25 < 8; var25++) {
               this.parts.get("petal" + var25).xRot = 0.1F * Mth.sin(var4 * 0.09F + var25 * 0.4F);
            }
         } else if (this.f == Fauna.EATER) {
            this.root.y = 0.85F * Mth.sin(var4 * 0.14F);

            for (int var17 = 0; var17 < 6; var17++) {
               this.parts.get("tail" + var17).zRot = 0.32F * Mth.sin(var4 * 0.18F + var17);
            }

            for (int var26 : new int[]{-1, 1}) {
               ModelPart var30 = this.parts.get("fin" + var26);
               var30.zRot = var30.zRot + var26 * 0.42F * Mth.sin(var4 * 0.27F);
            }
         } else {
            ModelPart var8 = this.parts.get("head");
            var8.xRot = var6 * (float) (Math.PI / 180.0) * 0.7F;
            var8.yRot = var5 * (float) (Math.PI / 180.0) * 0.78F;
            if (this.f == Fauna.GUARD) {
               this.parts.get("halo").zRot = var4 * 0.012F;
            }

            if (this.f == Fauna.VOID) {
               this.root.y = Mth.sin(var4 * 0.11F) * 0.9F;

               for (int var9 = 0; var9 < 7; var9++) {
                  this.parts.get("strip" + var9).xRot = 0.14F * Mth.sin(var4 * 0.13F + var9) + 0.25F * var3;
               }
            }

            for (int var12 : new int[]{-1, 1}) {
               float var13 = var12 * Mth.cos(var2 * 0.66F) * var3;
               ModelPart var14 = this.parts.get("arm" + var12);
               var14.xRot = -var13 * 0.58F - var7 * 1.65F;
               var14.zRot = var14.zRot - var12 * (0.08F + 0.04F * Mth.sin(var4 * 0.09F));
               if (this.f != Fauna.VOID) {
                  this.parts.get("leg" + var12).xRot = var13;
               }

               if (this.f == Fauna.GUARD) {
                  ModelPart var10000 = this.parts.get("wing" + var12);
                  var10000.zRot = var10000.zRot + var12 * 0.17F * Mth.sin(var4 * 0.1F);
               }

               if (this.f == Fauna.VOID) {
                  for (int var15 = 0; var15 < 3; var15++) {
                     ModelPart var16 = this.parts.get("shard" + var12 + "_" + var15);
                     var16.y = var16.y + Mth.sin(var4 * 0.11F + var15) * 1.4F;
                     var16.zRot += var4 * 0.04F * var12;
                  }
               }
            }
         }
      }
   }
}
