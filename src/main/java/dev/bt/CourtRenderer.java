package dev.bt;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.animation.AnimationState;

@EventBusSubscriber(modid=Bridge.ID,value=Dist.CLIENT)
public final class CourtRenderer extends GeoEntityRenderer<Queen>{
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
            top.theillusivec4.curios.api.client.CuriosRendererRegistry.register(Court.crown,Wreath::new);
            top.theillusivec4.curios.api.client.CuriosRendererRegistry.register(Court.moonCrown,Wreath::new);
        });
    }
    static final class Wreath implements top.theillusivec4.curios.api.client.ICurioRenderer {
        @Override public <T extends net.minecraft.world.entity.LivingEntity,M extends net.minecraft.client.model.EntityModel<T>>
        void render(net.minecraft.world.item.ItemStack stack,top.theillusivec4.curios.api.SlotContext ctx,
                com.mojang.blaze3d.vertex.PoseStack pose,net.minecraft.client.renderer.entity.RenderLayerParent<T,M> parent,
                net.minecraft.client.renderer.MultiBufferSource buffers,int light,float swing,float amount,float partial,float age,float yaw,float pitch){
            if(!(parent.getModel() instanceof net.minecraft.client.model.HumanoidModel<?> model))return;
            var wearer=ctx.entity();
            pose.pushPose();
            model.head.translateAndRotate(pose);
            net.minecraft.client.renderer.entity.layers.CustomHeadLayer.translateToHead(pose,false);
            if(!wearer.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).isEmpty())pose.scale(1.09f,1,1.09f);
            net.minecraft.client.Minecraft.getInstance().getItemRenderer().renderStatic(wearer,stack,
                net.minecraft.world.item.ItemDisplayContext.HEAD,false,pose,buffers,wearer.level(),light,
                net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,wearer.getId());
            pose.popPose();
        }
    }
    CourtRenderer(EntityRendererProvider.Context c){super(c,new Form());shadowRadius=.62f;}
    static class Form extends GeoModel<Queen>{
        String path(Queen e){if(e.guard())return e.moon()?"lunar_herald":"solar_herald";
            return e.plant()?"royal_thorn":e.keeper()?"grove_keeper":(e.moon()||e.lunarCopy())?"lunar_queen":"flower_queen";}
        public ResourceLocation getModelResource(Queen e){return Court.id("geo/"+path(e)+".geo.json");}
        public ResourceLocation getTextureResource(Queen e){return Court.id("textures/entity/"+(e.lunarCopy()?"lunar_echo":e.getType()==Court.echo?"petal_echo":path(e))+".png");}
        public ResourceLocation getAnimationResource(Queen e){return Court.id("animations/"+path(e)+".animation.json");}
        public void setCustomAnimations(Queen e,long id,AnimationState<Queen> state){
            super.setCustomAnimations(e,id,state);
            if(e.guard()||e.plant())return;
            float t=e.tickCount+state.getPartialTick();
            float blink=(t+e.getId()*7)%92;
            getBone("eyes").ifPresent(b->b.setScaleY(blink<4?Math.max(.07f,Math.abs(2-blink)*.5f):1));
            if(e.keeper()){
                getBone("blossom").ifPresent(b->b.setHidden(!e.hidden()));
                getBone("body").ifPresent(b->{
                    b.setHidden(e.hidden());float scale=e.hidden()?.001f:.88f;
                    b.setScaleX(scale);b.setScaleY(scale);b.setScaleZ(scale);
                });
            }
            getBone("barrier").ifPresent(b->{b.setHidden(!e.shield());b.setRotY((e.tickCount+state.getPartialTick())*.043f);});
        }
    }
}
