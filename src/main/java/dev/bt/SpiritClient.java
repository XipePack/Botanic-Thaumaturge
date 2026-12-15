package dev.bt;

import java.util.*;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import static dev.bt.Spirits.*;

@EventBusSubscriber(modid=Bridge.ID,value=Dist.CLIENT)
public final class SpiritClient {
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e){
        for(var f:Spirits.values())e.registerEntityRenderer(f.type.get(),ctx->new Renderer(ctx,f));
    }
    static final class State extends net.minecraft.client.renderer.entity.state.LivingEntityRenderState { int skin,id; float attack; boolean aggressive; }
    static class Renderer extends MobRenderer<net.minecraft.world.entity.Mob,State,Shape>{
        final Identifier texture; final Spirits kind;
        Renderer(EntityRendererProvider.Context ctx,Spirits f){
            super(ctx,new Shape(f),f.w*.48f);
            kind=f;texture=Identifier.fromNamespaceAndPath(Bridge.ID,"textures/entity/"+f.id+".png");
            for(int i=0;i<(f==DRAKE?4:1);i++){
            int variant=i;
            addLayer(new EyesLayer<State,Shape>(this){
                final RenderType light=net.minecraft.client.renderer.rendertype.RenderTypes.eyes(Identifier.fromNamespaceAndPath(Bridge.ID,"textures/entity/"+f.id+(f==DRAKE?"_"+variant:"")+"_light.png"));
                @Override public void submit(com.mojang.blaze3d.vertex.PoseStack pose,net.minecraft.client.renderer.SubmitNodeCollector src,int lightLevel,State mob,float yaw,float pitch){
                    if(f!=DRAKE||mob.skin==variant)super.submit(pose,src,lightLevel,mob,yaw,pitch);
                }
                public RenderType renderType(){return light;}
            });
            }
        }
        public State createRenderState(){return new State();}
        public void extractRenderState(net.minecraft.world.entity.Mob entity,State state,float partial){
            super.extractRenderState(entity,state,partial);
            state.id=entity.getId();state.attack=entity.getAttackAnim(partial);state.aggressive=entity.isAggressive();
            state.skin=entity instanceof Familiar pet ? pet.getEntityData().get(Familiar.SKIN) : 0;
        }
        public Identifier getTextureLocation(State mob){if((kind==FAIRY||kind==DRAKE))
                return Identifier.fromNamespaceAndPath(Bridge.ID,"textures/entity/"+kind.id+"_"+mob.skin+".png");
            return texture;}
    }
    static class Shape extends EntityModel<State>{
        
        final Spirits f;
        final Map<String,ModelPart> parts=new HashMap<>();
        static ModelPart bake(Spirits f){
            var model=new SpiritDesign(f.id);
            var mesh=new MeshDefinition();
            Map<String,PartDefinition> nodes=new HashMap<>();
            nodes.put("root",mesh.getRoot());
            for(var j:model.joints)nodes.put(j.name(),nodes.get(j.parent()).addOrReplaceChild(j.name(),CubeListBuilder.create(),
                PartPose.offsetAndRotation(j.x(),j.y(),j.z(),j.pitch(),j.yaw(),j.roll())));
            int i=0;
            for(var b:model.boxes)nodes.get(b.parent()).addOrReplaceChild("box"+i++,
                CubeListBuilder.create().texOffs(b.u(),b.v()).addBox(-b.w()/2f,-b.h()/2f,-b.d()/2f,b.w(),b.h(),b.d()),
                PartPose.offsetAndRotation(b.x(),b.y(),b.z(),b.pitch(),b.yaw(),b.roll()));
            return LayerDefinition.create(mesh,256,256).bakeRoot();
        }
        Shape(Spirits f){
            super(bake(f));this.f=f;var model=new SpiritDesign(f.id);
            parts.put("root",root);
            for(var j:model.joints)parts.put(j.name(),parts.get(j.parent()).getChild(j.name()));
        }
        
        public void setupAnim(State mob){
            float walk=mob.walkAnimationPos,amount=mob.walkAnimationSpeed,time=mob.ageInTicks,yaw=mob.yRot,pitch=mob.xRot;
            parts.values().forEach(ModelPart::resetPose);
            var head=parts.get("head");
            if(head!=null){
                head.yRot=Mth.clamp(yaw,-60,60)*Mth.DEG_TO_RAD;
                head.xRot=Mth.clamp(pitch,-40,40)*Mth.DEG_TO_RAD;
            }
            if(f==FAIRY||f==DRAKE){

                root.y=Mth.sin(time*.15f);
                head.yRot+=.11f*Mth.sin(time*.11f+mob.id);
                head.xRot+=.07f*Mth.sin(time*.16f);
                head.zRot=.055f*Mth.sin(time*.085f+mob.id);
                for(int s:new int[]{-1,1}){
                    var wing=parts.get("wing"+s);
                    if(f==FAIRY)wing.yRot=-s*(.52f+.53f*Mth.sin(time*1.12f));
                    else wing.zRot=s*(.57f*Mth.sin(time*.46f));
                }
                if(f==DRAKE)for(int i=0;i<4;i++)parts.get("tail"+i).yRot=.2f*Mth.sin(time*.13f-i*.7f);
            }else if(f==STAG){
                for(int s:new int[]{-1,1})for(int z:new int[]{-1,1})
                    parts.get("leg"+s+"_"+z).xRot=s*z*amount*Mth.cos(walk*.66f);
            }else if(f==MITE){
                for(int s:new int[]{-1,1})for(int i=0;i<4;i++){
                    var leg=parts.get("leg"+s+"_"+i);
                    leg.yRot+=.48f*amount*Mth.sin(walk*.75f+i*1.57f);
                    leg.zRot=s*.22f*amount*Mth.cos(walk*.75f+i*1.57f);
                }
            }else{
                root.y=Mth.sin(time*.1f);
                parts.get("halo").zRot=time*.024f;
                for(int j=-2;j<=2;j++)parts.get("veil"+j).xRot=.32f*Mth.sin(time*.12f+j);
            }
        }
    }
}
