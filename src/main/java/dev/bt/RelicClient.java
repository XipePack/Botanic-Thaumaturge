package dev.bt;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.*;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.*;

@EventBusSubscriber(modid=Bridge.ID,value=Dist.CLIENT)
public final class RelicClient {
    static boolean held;
    @SubscribeEvent public static void input(ClientTickEvent.Pre event){
        var mc=Minecraft.getInstance();
        boolean jump=mc.options.keyJump.isDown();
        if(jump&&!held&&mc.screen==null&&mc.player!=null&&Relics.airborne(mc.player)
            &&Relics.wears(mc.player,Relics.WINGS.get()))
            net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new Relics.Flight(mc.options.keyShift.isDown()));
        held=jump;
    }
    @SubscribeEvent public static void setup(FMLClientSetupEvent e){
        e.enqueueWork(()->{
            top.theillusivec4.curios.api.client.ICurioRenderer.register(Relics.CRYSTAL.get(),CrystalRenderer::new);
            top.theillusivec4.curios.api.client.ICurioRenderer.register(Relics.WINGS.get(),()->new Garment(0));
            top.theillusivec4.curios.api.client.ICurioRenderer.register(Relics.CLOAK.get(),()->new Garment(1));
            top.theillusivec4.curios.api.client.ICurioRenderer.register(Relics.HEART.get(),()->new Garment(2));
        });
    }
    static class Garment implements ICurioRenderer {
        final int kind;
        final ModelPart root;
        static final Identifier TEX=Identifier.fromNamespaceAndPath(Bridge.ID,"textures/models/relics.png");
        Garment(int kind){
            this.kind=kind;
            var mesh=new MeshDefinition();
            var r=mesh.getRoot();
            if(kind==0)for(int s:new int[]{-1,1}){
                var wing=r.addOrReplaceChild("wing"+s,CubeListBuilder.create(),PartPose.offset(s*1.8f,4,4.7f));
                for(int i=0;i<6;i++){
                    int h=19-i*2;
                    wing.addOrReplaceChild("plume"+i,CubeListBuilder.create().texOffs(i%2*32,0).addBox(-1.5f,0,-.55f,3,h,1)
                        .texOffs(64,0).addBox(-1,h-.1f,-.5f,2,2,1),
                        PartPose.offsetAndRotation(s*(1+i*2.35f),-i*1.35f,i*.18f,.18f,0,-s*.28f));
                }
                wing.addOrReplaceChild("edge",CubeListBuilder.create().texOffs(64,0).addBox(-1,0,-1,2,16,2),
                    PartPose.offsetAndRotation(0,0,0,0,0,-s*2.1f));
            }
            if(kind==1){
                r.addOrReplaceChild("cape",CubeListBuilder.create().texOffs(0,32).addBox(-5.5f,0,0,11,19,1)
                    .texOffs(32,32).addBox(-5.5f,18,.1f,11,2,1),PartPose.offset(0,0,3.35f));
            }
            if(kind==2){
                for(int s:new int[]{-1,1})r.addOrReplaceChild("chain"+s,CubeListBuilder.create().texOffs(64,0)
                    .addBox(-.4f,0,-.4f,1,6,1),PartPose.offsetAndRotation(3*s,0,-3.3f,0,0,s*.52f));
                r.addOrReplaceChild("gem",CubeListBuilder.create().texOffs(64,32).addBox(-1.5f,-1.5f,-1,3,3,1),
                    PartPose.offsetAndRotation(0,5,-3.4f,0,0,.785f));
            }
            root=LayerDefinition.create(mesh,128,64).bakeRoot();
        }
        @Override public <S extends net.minecraft.client.renderer.entity.state.LivingEntityRenderState,M extends EntityModel<? super S>> void render(ItemStack stack,SlotContext slot,PoseStack pose,MultiBufferSource buffers,int light,S state,RenderLayerParent<S,M> parent,net.minecraft.client.renderer.entity.EntityRendererProvider.Context context,float yaw,float pitch){
        float time=state.ageInTicks,swing=state.walkAnimationPos,amount=state.walkAnimationSpeed;
            var wearer=slot.entity();
            if(wearer.isInvisible()||!(parent.getModel() instanceof HumanoidModel<?> human))return;
            pose.pushPose();
            human.body.translateAndRotate(pose);
            if(kind==0)for(int s:new int[]{-1,1}){
                var wing=root.getChild("wing"+s);
                wing.yRot=-s*(wearer.onGround()?.88f:.28f);
                wing.zRot=s*(wearer.onGround()?.86f:.18f+.13f*(float)Math.sin(time*.28));
            }
            if(kind==1)root.getChild("cape").xRot=.16f+amount*.48f+.05f*(float)Math.sin(time*.12);
            root.render(pose,buffers.getBuffer(net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(TEX)),light,OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }
}
