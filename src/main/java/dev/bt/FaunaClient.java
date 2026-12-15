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
import static dev.bt.Fauna.*;

@EventBusSubscriber(modid=Bridge.ID,value=Dist.CLIENT)
public final class FaunaClient {
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e){
        for(var f:Fauna.values())e.registerEntityRenderer(f.type.get(),ctx->new Renderer(ctx,f));
    }
    static final class State extends net.minecraft.client.renderer.entity.state.LivingEntityRenderState { int skin,id; float attack; boolean aggressive; }
    static class Renderer extends MobRenderer<WildMob,State,Shape>{
        final Identifier texture;
        Renderer(EntityRendererProvider.Context ctx,Fauna f){
            super(ctx,new Shape(f),f.width*.48f);
            texture=Identifier.fromNamespaceAndPath(Bridge.ID,"textures/entity/"+f.id+".png");
            if(f!=VOID)addLayer(new EyesLayer<State,Shape>(this){
                final RenderType light=net.minecraft.client.renderer.rendertype.RenderTypes.eyes(Identifier.fromNamespaceAndPath(Bridge.ID,"textures/entity/"+f.id+"_light.png"));
                public RenderType renderType(){return light;}
            });
        }
        public State createRenderState(){return new State();}
        public void extractRenderState(WildMob entity,State state,float partial){
            super.extractRenderState(entity,state,partial);
            state.id=entity.getId();state.attack=entity.getAttackAnim(partial);state.aggressive=entity.isAggressive();
            
        }
        public Identifier getTextureLocation(State mob){return texture;}
    }
    static class Shape extends EntityModel<State>{
        
        final Fauna f;
        final Map<String,ModelPart> parts=new HashMap<>();
        static ModelPart bake(Fauna f){
            var model=new FaunaDesign(f.id);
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
        Shape(Fauna f){
            super(bake(f));this.f=f;var model=new FaunaDesign(f.id);
            parts.put("root",root);
            for(var j:model.joints)parts.put(j.name(),parts.get(j.parent()).getChild(j.name()));
        }
        
        public void setupAnim(State mob){
            float walk=mob.walkAnimationPos,amount=mob.walkAnimationSpeed,time=mob.ageInTicks,yaw=mob.yRot,pitch=mob.xRot;
            parts.values().forEach(ModelPart::resetPose);
            if(f==FLOWER||f==EATER)root.yRot=yaw*Mth.DEG_TO_RAD;
            float strike=Mth.sin(mob.attack*Mth.PI);
            if(f==FLOWER){
                boolean bite=mob.aggressive;
                parts.get("bud").visible=!bite;
                var mouth=parts.get("mouth");
                mouth.visible=bite;
                mouth.xRot=-.35f;
                mouth.z=-strike*2;
                for(int s:new int[]{-1,1})parts.get("jaw"+s).xRot=s*(.38f+.25f*Mth.sin(time*.32f));
                for(int i=0;i<8;i++)parts.get("petal"+i).xRot=.1f*Mth.sin(time*.09f+i*.4f);
                return;
            }
            if(f==EATER){
                root.y=.85f*Mth.sin(time*.14f);
                for(int i=0;i<6;i++)parts.get("tail"+i).zRot=.32f*Mth.sin(time*.18f+i);
                for(int s:new int[]{-1,1})parts.get("fin"+s).zRot+=s*.42f*Mth.sin(time*.27f);
                return;
            }
            var head=parts.get("head");
            head.xRot=pitch*Mth.DEG_TO_RAD*.7f;
            head.yRot=yaw*Mth.DEG_TO_RAD*.78f;
            if(f==GUARD)parts.get("halo").zRot=time*.012f;
            if(f==VOID){
                root.y=Mth.sin(time*.11f)*.9f;
                for(int i=0;i<7;i++)parts.get("strip"+i).xRot=.14f*Mth.sin(time*.13f+i)+.25f*amount;
            }
            for(int s:new int[]{-1,1}){
                float step=s*Mth.cos(walk*.66f)*amount;
                var arm=parts.get("arm"+s);
                arm.xRot=-step*.58f-strike*1.65f;
                arm.zRot-=s*(.08f+.04f*Mth.sin(time*.09f));
                if(f!=VOID)parts.get("leg"+s).xRot=step;
                if(f==GUARD)parts.get("wing"+s).zRot+=s*.17f*Mth.sin(time*.10f);
                if(f==VOID)for(int i=0;i<3;i++){
                    var a=parts.get("shard"+s+"_"+i);
                    a.y+=Mth.sin(time*.11f+i)*1.4f;
                    a.zRot+=time*.04f*s;
                }
            }
        }
    }
}

