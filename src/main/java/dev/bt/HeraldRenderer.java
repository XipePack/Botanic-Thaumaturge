package dev.bt;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers;
import com.geckolib.renderer.base.*;
 import com.geckolib.constant.dataticket.DataTicket;
 import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
 import net.minecraft.client.renderer.item.ItemStackRenderState;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.geckolib.renderer.layer.builtin.BlockAndItemGeoLayer;

@EventBusSubscriber(
   modid = "botanic_thaumaturge",
   value = {Dist.CLIENT}
)
public final class HeraldRenderer extends GeoEntityRenderer<Herald,LivingEntityRenderState> {
     static final DataTicket<net.minecraft.world.entity.Entity> ENTITY=DataTicket.create("bt_heraldrenderer",net.minecraft.world.entity.Entity.class);
     @Override public void adjustModelBonesForRender(RenderPassInfo info,BoneSnapshots bones){
         GeoRenderState state=info.renderState();
         ((Form) getGeoModel()).animate((Herald)state.getGeckolibData(ENTITY),state,bones);
     }
 
   @Override public void submit(LivingEntityRenderState state,PoseStack pose,net.minecraft.client.renderer.SubmitNodeCollector nodes,net.minecraft.client.renderer.state.level.CameraRenderState camera){
       super.submit(state,pose,nodes,camera);
       var data=(GeoRenderState)state;
       if(data.getGeckolibData(ENTITY) instanceof Herald h && h.dark() && !h.isInvisible())
          TendrilRenderer.draw(h,data.getPartialTick(),pose,nodes);
    }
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
      withRenderLayer(new AutoGlowingGeoLayer(this));
       withRenderLayer((com.geckolib.renderer.layer.GeoRenderLayer)new BlockAndItemGeoLayer<Herald,Void,GeoRenderState>(var1,(GeoRenderer)this){
          public void addRenderData(Herald h,Void v,GeoRenderState state,float dt){state.addGeckolibData(CONTENTS,getRelevantBones(h,v,state,dt));}
          @Override protected void submitItemStackRender(PoseStack pose,GeoBone bone,ItemStackRenderState item,net.minecraft.world.item.ItemDisplayContext context,GeoRenderState state,net.minecraft.client.renderer.SubmitNodeCollector nodes,int light){
               pose.pushPose();
               pose.scale(.35f,.35f,.35f);
               super.submitItemStackRender(pose,bone,item,context,state,nodes,light);
               pose.popPose();
           }
           protected java.util.List<RenderData> getRelevantBones(Herald h,Void v,GeoRenderState state,float dt){
              if(h.cargo().isEmpty())return java.util.List.of();
              var item=new ItemStackRenderState();
              var context=net.minecraft.world.item.ItemDisplayContext.GROUND;
              var1.getItemModelResolver().updateForLiving(item,h.cargo(),context,h);
              return java.util.List.of(RenderData.item("grip",context,item));
          }
       });
    }
    @Override public int getRenderColor(Herald h,Void v,float dt){return h.dark()?0xa0ffffff:super.getRenderColor(h,v,dt);}
    @Override public net.minecraft.client.renderer.rendertype.RenderType getRenderType(LivingEntityRenderState state,Identifier id){
       return id.getPath().contains("dark_herald")?net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(id):super.getRenderType(state,id);
    }
    static final class Form extends GeoModel<Herald> {
      final Identifier mesh;
      final Identifier texture;
      final Identifier animation;

      Form(String var1) {
         this.mesh = Meteor.id(var1);
         this.texture = Meteor.id("textures/entity/" + var1 + ".png");
         this.animation = Meteor.id(var1);
      }

      void animate(Herald var1,GeoRenderState var4,BoneSnapshots bones){
         
         if (var1.crystal()) {
            for (int var5 = 0; var5 < 3; var5++) {
               boolean var6 = var5 >= var1.shots();
               bones.get("shard" + var5).ifPresent(var1x -> var1x.skipRender(var6));
            }
         }
      }

      public void addAdditionalStateData(Herald entity,Object extra,GeoRenderState state){state.addGeckolibData(ENTITY,entity);}
        public Identifier getModelResource(GeoRenderState state){Herald var1=(Herald)state.getGeckolibData(ENTITY);
         return this.mesh;
      }

      public Identifier getTextureResource(GeoRenderState state){Herald var1=(Herald)state.getGeckolibData(ENTITY);
         return this.texture;
      }

      public Identifier getAnimationResource(Herald var1) {
         return this.animation;
      }
   }
}
