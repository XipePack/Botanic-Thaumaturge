package dev.bt;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;

@EventBusSubscriber(
   modid = "botanic_thaumaturge",
   value = {Dist.CLIENT}
)
public final class HeraldRenderer extends GeoEntityRenderer<Herald> {
   @SubscribeEvent
   public static void register(RegisterRenderers var0) {
      var0.registerEntityRenderer(Lunar.BOSS.get(),GuardianRenderer::new);
      var0.registerEntityRenderer(Lunar.SHOT.get(),ThrownItemRenderer::new);
      var0.registerEntityRenderer(CrystalBond.SHOT.get(), ThrownItemRenderer::new);

      for (Herald.Kind var4 : Herald.Kind.values()) {
         var0.registerEntityRenderer(var4.type.get(), var1 -> new HeraldRenderer(var1, var4));
      }
   }

   HeraldRenderer(Context var1, Herald.Kind var2) {
      super(var1, new HeraldRenderer.Form(var2.id));
      this.shadowRadius = 0.24F;
      this.addRenderLayer(new AutoGlowingGeoLayer(this));
      if (var2 == Herald.Kind.CRYSTAL || var2 == Herald.Kind.DREAM || var2==Herald.Kind.DARK) {
         this.addRenderLayer(
            new BlockAndItemGeoLayer<Herald>(this) {
               protected ItemStack getStackForBone(GeoBone var1, Herald var2x) {
                  return var1.getName().equals("grip") && !var2x.cargo().isEmpty() ? var2x.cargo() : null;
               }

               protected void renderStackForBone(
                  PoseStack var1, GeoBone var2x, ItemStack var3, Herald var4, MultiBufferSource var5, float var6, int var7, int var8
               ) {
                  var1.pushPose();
                  var1.scale(0.35F, 0.35F, 0.35F);
                  super.renderStackForBone(var1, var2x, var3, var4, var5, var6, var7, var8);
                  var1.popPose();
               }
            }
         );
      }
   }

   @Override public void render(Herald h,float yaw,float tick,PoseStack pose,MultiBufferSource buffers,int light){
      super.render(h,yaw,tick,pose,buffers,light);
      if(h.dark()&&!h.isInvisible())TendrilRenderer.draw(h,tick,pose,buffers);
   }
   @Override public net.minecraft.client.renderer.RenderType getRenderType(Herald h,ResourceLocation id,MultiBufferSource buffers,float tick){
      return h.dark()?net.minecraft.client.renderer.RenderType.entityTranslucent(id):super.getRenderType(h,id,buffers,tick);
   }
   @Override public software.bernie.geckolib.util.Color getRenderColor(Herald h,float tick,int light){
      return h.dark()?software.bernie.geckolib.util.Color.ofRGBA(255,255,255,160):super.getRenderColor(h,tick,light);
   }
   static final class Form extends GeoModel<Herald> {
      final ResourceLocation mesh;
      final ResourceLocation texture;
      final ResourceLocation animation;

      Form(String var1) {
         this.mesh = Meteor.id("geo/" + var1 + ".geo.json");
         this.texture = Meteor.id("textures/entity/" + var1 + ".png");
         this.animation = Meteor.id("animations/" + var1 + ".animation.json");
      }

      public void setCustomAnimations(Herald var1, long var2, AnimationState<Herald> var4) {
         super.setCustomAnimations(var1, var2, var4);
         if (var1.crystal()) {
            for (int var5 = 0; var5 < 3; var5++) {
               boolean var6 = var5 >= var1.shots();
               this.getBone("shard" + var5).ifPresent(var1x -> var1x.setHidden(var6));
            }
         }
      }

      public ResourceLocation getModelResource(Herald var1) {
         return this.mesh;
      }

      public ResourceLocation getTextureResource(Herald var1) {
         return this.texture;
      }

      public ResourceLocation getAnimationResource(Herald var1) {
         return this.animation;
      }
   }
}
