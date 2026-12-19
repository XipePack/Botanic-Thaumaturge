package dev.bt;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.*;
 import com.geckolib.constant.dataticket.DataTicket;
 import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
 import net.minecraft.client.renderer.item.ItemStackRenderState;

@EventBusSubscriber(modid=Bridge.ID,value=Dist.CLIENT)
public final class CourtRenderer extends GeoEntityRenderer<Queen,LivingEntityRenderState>{
     static final DataTicket<net.minecraft.world.entity.Entity> ENTITY=DataTicket.create("bt_courtrenderer",net.minecraft.world.entity.Entity.class);
     @Override public void adjustModelBonesForRender(RenderPassInfo info,BoneSnapshots bones){
         GeoRenderState state=info.renderState();
         ((Form) getGeoModel()).animate((Queen)state.getGeckolibData(ENTITY),state,bones);
     }
 
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e){
        e.registerEntityRenderer(Court.moon,CourtRenderer::new);
        e.registerEntityRenderer(Court.keeper,CourtRenderer::new);
        e.registerEntityRenderer(Court.sunGuard,CourtRenderer::new);
        e.registerEntityRenderer(Court.moonGuard,CourtRenderer::new);
        e.registerEntityRenderer(Court.queen,CourtRenderer::new);
        e.registerEntityRenderer(Court.echo,CourtRenderer::new);
        e.registerEntityRenderer(Court.thorn,CourtRenderer::new);
    }
    @SubscribeEvent public static void setup(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent e){
        e.enqueueWork(()->{
            top.theillusivec4.curios.api.client.ICurioRenderer.register(Court.crown,Wreath::new);
            top.theillusivec4.curios.api.client.ICurioRenderer.register(Court.moonCrown,Wreath::new);
        });
    }
    static final class Wreath implements top.theillusivec4.curios.api.client.ICurioRenderer {
        @Override public <T extends LivingEntityRenderState,M extends net.minecraft.client.model.EntityModel<? super T>>
         void render(net.minecraft.world.item.ItemStack stack,top.theillusivec4.curios.api.SlotContext ctx,
                 com.mojang.blaze3d.vertex.PoseStack pose,net.minecraft.client.renderer.SubmitNodeCollector buffers,int light,T state,
                 net.minecraft.client.renderer.entity.RenderLayerParent<T,M> parent,EntityRendererProvider.Context provider,float yaw,float pitch){
             if(!(parent.getModel() instanceof net.minecraft.client.model.HumanoidModel<?> model))return;
            var wearer=ctx.entity();
            pose.pushPose();
            model.head.translateAndRotate(pose);
            net.minecraft.client.renderer.entity.layers.CustomHeadLayer.translateToHead(pose,net.minecraft.client.renderer.entity.layers.CustomHeadLayer.Transforms.DEFAULT);
            if(!wearer.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).isEmpty())pose.scale(1.09f,1,1.09f);
            var item=new ItemStackRenderState();
             provider.getItemModelResolver().updateForLiving(item,stack,net.minecraft.world.item.ItemDisplayContext.HEAD,wearer);
             item.submit(pose,buffers,light,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,0);
             pose.popPose();
        }
    }
    CourtRenderer(EntityRendererProvider.Context c){super(c,new Form());shadowRadius=.62f;}
    static class Form extends GeoModel<Queen>{
        String path(Queen e){if(e.guard())return e.moon()?"lunar_herald":"solar_herald";
            return e.plant()?"royal_thorn":e.keeper()?"grove_keeper":(e.moon()||e.lunarCopy())?"lunar_queen":"flower_queen";}
        public void addAdditionalStateData(Queen entity,Object extra,GeoRenderState state){state.addGeckolibData(ENTITY,entity);}
        public Identifier getModelResource(GeoRenderState state){Queen e=(Queen)state.getGeckolibData(ENTITY);return Court.id(path(e));}
        public Identifier getTextureResource(GeoRenderState state){Queen e=(Queen)state.getGeckolibData(ENTITY);return Court.id("textures/entity/"+(e.lunarCopy()?"lunar_echo":e.getType()==Court.echo?"petal_echo":path(e))+".png");}
        public Identifier getAnimationResource(Queen e){return Court.id(path(e));}
        void animate(Queen e,GeoRenderState state,BoneSnapshots bones){
            
            if(e.guard()||e.plant())return;
            float t=e.tickCount+state.getPartialTick();
            float blink=(t+e.getId()*7)%92;
            bones.get("eyes").ifPresent(b->b.setScaleY(blink<4?Math.max(.07f,Math.abs(2-blink)*.5f):1));
            if(e.keeper()){
                bones.get("blossom").ifPresent(b->b.skipRender(!e.hidden()));
                bones.get("body").ifPresent(b->{
                    b.skipRender(e.hidden());float scale=e.hidden()?.001f:.88f;
                    b.setScaleX(scale);b.setScaleY(scale);b.setScaleZ(scale);
                });
            }
            bones.get("barrier").ifPresent(b->{b.skipRender(!e.shield());b.setRotY((e.tickCount+state.getPartialTick())*.043f);});
        }
    }
}
