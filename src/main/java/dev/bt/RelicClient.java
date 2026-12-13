package dev.bt;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent.Pre;
import net.neoforged.neoforge.network.PacketDistributor;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.client.ICurioRenderer;

@EventBusSubscriber(
   modid = "botanic_thaumaturge",
   value = {Dist.CLIENT}
)
public final class RelicClient {
   static boolean held;

   @SubscribeEvent
   public static void input(Pre var0) {
      Minecraft var1 = Minecraft.getInstance();
      boolean var2 = var1.options.keyJump.isDown();
      if (var2 && !held && var1.screen == null && var1.player != null && Relics.airborne(var1.player) && Relics.wears(var1.player, (Item)Relics.WINGS.get())) {
         PacketDistributor.sendToServer(new Relics.Flight(var1.options.keyShift.isDown()), new CustomPacketPayload[0]);
      }

      held = var2;
   }

   @SubscribeEvent
   public static void setup(FMLClientSetupEvent var0) {
      var0.enqueueWork(() -> {
         CuriosRendererRegistry.register((Item)Relics.CRYSTAL.get(), CrystalRenderer::new);
         CuriosRendererRegistry.register((Item)Relics.WINGS.get(), () -> new RelicClient.Garment(0));
         CuriosRendererRegistry.register((Item)Relics.CLOAK.get(), () -> new RelicClient.Garment(1));
         CuriosRendererRegistry.register((Item)Relics.HEART.get(), () -> new RelicClient.Garment(2));
      });
   }

   static class Garment implements ICurioRenderer {
      final int kind;
      final ModelPart root;
      static final ResourceLocation TEX = ResourceLocation.fromNamespaceAndPath("botanic_thaumaturge", "textures/models/relics.png");

      Garment(int var1) {
         this.kind = var1;
         MeshDefinition var2 = new MeshDefinition();
         PartDefinition var3 = var2.getRoot();
         if (var1 == 0) {
            for (int var7 : new int[]{-1, 1}) {
               PartDefinition var8 = var3.addOrReplaceChild("wing" + var7, CubeListBuilder.create(), PartPose.offset(var7 * 1.8F, 4.0F, 4.7F));

               for (int var9 = 0; var9 < 6; var9++) {
                  int var10 = 19 - var9 * 2;
                  var8.addOrReplaceChild(
                     "plume" + var9,
                     CubeListBuilder.create()
                        .texOffs(var9 % 2 * 32, 0)
                        .addBox(-1.5F, 0.0F, -0.55F, 3.0F, var10, 1.0F)
                        .texOffs(64, 0)
                        .addBox(-1.0F, var10 - 0.1F, -0.5F, 2.0F, 2.0F, 1.0F),
                     PartPose.offsetAndRotation(var7 * (1.0F + var9 * 2.35F), -var9 * 1.35F, var9 * 0.18F, 0.18F, 0.0F, -var7 * 0.28F)
                  );
               }

               var8.addOrReplaceChild(
                  "edge",
                  CubeListBuilder.create().texOffs(64, 0).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 16.0F, 2.0F),
                  PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -var7 * 2.1F)
               );
            }
         }

         if (var1 == 1) {
            var3.addOrReplaceChild(
               "cape",
               CubeListBuilder.create()
                  .texOffs(0, 32)
                  .addBox(-5.5F, 0.0F, 0.0F, 11.0F, 19.0F, 1.0F)
                  .texOffs(32, 32)
                  .addBox(-5.5F, 18.0F, 0.1F, 11.0F, 2.0F, 1.0F),
               PartPose.offset(0.0F, 0.0F, 3.35F)
            );
         }

         if (var1 == 2) {
            for (int var14 : new int[]{-1, 1}) {
               var3.addOrReplaceChild(
                  "chain" + var14,
                  CubeListBuilder.create().texOffs(64, 0).addBox(-0.4F, 0.0F, -0.4F, 1.0F, 6.0F, 1.0F),
                  PartPose.offsetAndRotation(3 * var14, 0.0F, -3.3F, 0.0F, 0.0F, var14 * 0.52F)
               );
            }

            var3.addOrReplaceChild(
               "gem",
               CubeListBuilder.create().texOffs(64, 32).addBox(-1.5F, -1.5F, -1.0F, 3.0F, 3.0F, 1.0F),
               PartPose.offsetAndRotation(0.0F, 5.0F, -3.4F, 0.0F, 0.0F, 0.785F)
            );
         }

         this.root = LayerDefinition.create(var2, 128, 64).bakeRoot();
      }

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
         LivingEntity var13 = var2.entity();
         if (!var13.isInvisible() && var4.getModel() instanceof HumanoidModel var14) {
            var3.pushPose();
            var14.body.translateAndRotate(var3);
            if (this.kind == 0) {
               for (int var18 : new int[]{-1, 1}) {
                  ModelPart var19 = this.root.getChild("wing" + var18);
                  var19.yRot = -var18 * (var13.onGround() ? 0.88F : 0.28F);
                  var19.zRot = var18 * (var13.onGround() ? 0.86F : 0.18F + 0.13F * (float)Math.sin(var10 * 0.28));
               }
            }

            if (this.kind == 1) {
               this.root.getChild("cape").xRot = 0.16F + var8 * 0.48F + 0.05F * (float)Math.sin(var10 * 0.12);
            }

            this.root.render(var3, var5.getBuffer(RenderType.entityCutoutNoCull(TEX)), var6, OverlayTexture.NO_OVERLAY);
            var3.popPose();
         }
      }
   }
}
