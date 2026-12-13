package dev.bt;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers;

@EventBusSubscriber(
   modid = "botanic_thaumaturge",
   value = {Dist.CLIENT}
)
public final class SpiritClient {
   @SubscribeEvent
   public static void register(RegisterRenderers var0) {
      for (Spirits var4 : Spirits.values()) {
         var0.registerEntityRenderer((EntityType)var4.type.get(), var1 -> new SpiritClient.Renderer(var1, var4));
      }
   }

   static class Renderer extends MobRenderer<Mob, SpiritClient.Shape> {
      final ResourceLocation texture;
      final Spirits kind;

      Renderer(Context var1, final Spirits var2) {
         super(var1, new SpiritClient.Shape(var2), var2.w * 0.48F);
         this.kind = var2;
         this.texture = ResourceLocation.fromNamespaceAndPath("botanic_thaumaturge", "textures/entity/" + var2.id + ".png");

         for (int i = 0; i < (var2 == Spirits.DRAKE ? 4 : 1); i++) {
            final int var3 = i;
            this.addLayer(
               new EyesLayer<Mob, SpiritClient.Shape>(this) {
                  final RenderType light = RenderType.eyes(
                     ResourceLocation.fromNamespaceAndPath(
                        "botanic_thaumaturge", "textures/entity/" + var2.id + (var2 == Spirits.DRAKE ? "_" + var3 : "") + "_light.png"
                     )
                  );

                  public void render(
                     PoseStack var1, MultiBufferSource var2x, int var3x, Mob var4, float var5, float var6, float var7, float var8, float var9, float var10
                  ) {
                     if (var2 != Spirits.DRAKE || (Integer)var4.getEntityData().get(Familiar.SKIN) == var3) {
                        super.render(var1, var2x, var3x, var4, var5, var6, var7, var8, var9, var10);
                     }
                  }

                  public RenderType renderType() {
                     return this.light;
                  }
               }
            );
         }
      }

      public ResourceLocation getTextureLocation(Mob var1) {
         return !(var1 instanceof Familiar var2 && (this.kind == Spirits.FAIRY || this.kind == Spirits.DRAKE))
            ? this.texture
            : ResourceLocation.fromNamespaceAndPath(
               "botanic_thaumaturge", "textures/entity/" + this.kind.id + "_" + var2.getEntityData().get(Familiar.SKIN) + ".png"
            );
      }
   }

   static class Shape extends HierarchicalModel<Mob> {
      final ModelPart root;
      final Spirits f;
      final Map<String, ModelPart> parts = new HashMap<>();

      Shape(Spirits var1) {
         this.f = var1;
         SpiritDesign var2 = new SpiritDesign(var1.id);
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

      public void setupAnim(Mob var1, float var2, float var3, float var4, float var5, float var6) {
         this.parts.values().forEach(ModelPart::resetPose);
         ModelPart var7 = this.parts.get("head");
         if (var7 != null) {
            var7.yRot = Mth.clamp(var5, -60.0F, 60.0F) * (float) (Math.PI / 180.0);
            var7.xRot = Mth.clamp(var6, -40.0F, 40.0F) * (float) (Math.PI / 180.0);
         }

         if (this.f == Spirits.FAIRY || this.f == Spirits.DRAKE) {
            this.root.y = Mth.sin(var4 * 0.15F);
            var7.yRot = var7.yRot + 0.11F * Mth.sin(var4 * 0.11F + var1.getId());
            var7.xRot = var7.xRot + 0.07F * Mth.sin(var4 * 0.16F);
            var7.zRot = 0.055F * Mth.sin(var4 * 0.085F + var1.getId());

            for (int var25 : new int[]{-1, 1}) {
               ModelPart var27 = this.parts.get("wing" + var25);
               if (this.f == Spirits.FAIRY) {
                  var27.yRot = -var25 * (0.52F + 0.53F * Mth.sin(var4 * 1.12F));
               } else {
                  var27.zRot = var25 * (0.57F * Mth.sin(var4 * 0.46F));
               }
            }

            if (this.f == Spirits.DRAKE) {
               for (int var19 = 0; var19 < 4; var19++) {
                  this.parts.get("tail" + var19).yRot = 0.2F * Mth.sin(var4 * 0.13F - var19 * 0.7F);
               }
            }
         } else if (this.f == Spirits.STAG) {
            for (int var11 : new int[]{-1, 1}) {
               for (int var15 : new int[]{-1, 1}) {
                  this.parts.get("leg" + var11 + "_" + var15).xRot = var11 * var15 * var3 * Mth.cos(var2 * 0.66F);
               }
            }
         } else if (this.f == Spirits.MITE) {
            for (int var24 : new int[]{-1, 1}) {
               for (int var26 = 0; var26 < 4; var26++) {
                  ModelPart var28 = this.parts.get("leg" + var24 + "_" + var26);
                  var28.yRot = var28.yRot + 0.48F * var3 * Mth.sin(var2 * 0.75F + var26 * 1.57F);
                  var28.zRot = var24 * 0.22F * var3 * Mth.cos(var2 * 0.75F + var26 * 1.57F);
               }
            }
         } else {
            this.root.y = Mth.sin(var4 * 0.1F);
            this.parts.get("halo").zRot = var4 * 0.024F;

            for (int var17 = -2; var17 <= 2; var17++) {
               this.parts.get("veil" + var17).xRot = 0.32F * Mth.sin(var4 * 0.12F + var17);
            }
         }
      }
   }
}
