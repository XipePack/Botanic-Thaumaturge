package dev.bt;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.*;
 import com.geckolib.constant.dataticket.DataTicket;
 import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
 import net.minecraft.client.renderer.item.ItemStackRenderState;
import static dev.bt.Guardian.*;

final class GuardianRenderer extends GeoEntityRenderer<Guardian,LivingEntityRenderState>{
     static final DataTicket<net.minecraft.world.entity.Entity> ENTITY=DataTicket.create("bt_guardianrenderer",net.minecraft.world.entity.Entity.class);
     @Override public void adjustModelBonesForRender(RenderPassInfo info,BoneSnapshots bones){
         GeoRenderState state=info.renderState();
         ((Form) getGeoModel()).animate((Guardian)state.getGeckolibData(ENTITY),state,bones);
     }
 
    GuardianRenderer(EntityRendererProvider.Context c){
        super(c,new Form());shadowRadius=1.2f;
    }
    static class Form extends GeoModel<Guardian>{
        public void addAdditionalStateData(Guardian entity,Object extra,GeoRenderState state){state.addGeckolibData(ENTITY,entity);}
        public Identifier getModelResource(GeoRenderState state){Guardian e=(Guardian)state.getGeckolibData(ENTITY);return Meteor.id("lunar_guardian");}
        public Identifier getTextureResource(GeoRenderState state){Guardian e=(Guardian)state.getGeckolibData(ENTITY);return Meteor.id("textures/entity/lunar_guardian.png");}
        public Identifier getAnimationResource(Guardian e){return Meteor.id("lunar_guardian");}
        void animate(Guardian e,GeoRenderState state,BoneSnapshots bones){
            
            float t=e.tickCount+state.getPartialTick();
            int s=e.state();
            float fold=s==ROLL?1:s==FOLD?Math.min(1,(e.fold+state.getPartialTick())/21f):0;
            float f=fold*fold*(3-2*fold);
            float spin=e.spin+state.getPartialTick()*Math.min(.74f,.13f+e.spin*.05f);
            bones.get("shell").ifPresent(b->{
                b.setRotX(s==ROLL?-spin:0);
                b.setTranslateY(s==STUN?-5:-3*f+(1-f)*(float)Math.sin(t*.09)*.45f);
                b.setRotZ(s==STUN?.15f:0);
            });
            bones.get("head").ifPresent(b->{
                b.skipRender(s==ROLL);
                b.setTranslateZ(f*16);
                b.setTranslateY(-3*f+(s==STUN?-4:s==SHOOT?2:0));
                b.setRotX(s==STUN?.32f:0);
            });
            bones.get("heart").ifPresent(b->{b.setScaleX(s==SHOOT?1.22f:1);b.setScaleY(s==SHOOT?1.22f:1);});
            for(int i=0;i<4;i++){
                final int side=i%2==0?-1:1,front=i<2?-1:1;
                bones.get("leg"+i).ifPresent(b->{
                    b.skipRender(s==ROLL);
                    b.setTranslateY(14*f+(s==RISE?4:s==FALL?-2:0));
                    b.setTranslateX(-side*13*f);
                    b.setTranslateZ(-front*10*f);
                    b.setRotZ(side*(s==STUN?.46f:s==RISE?.28f:-.6f*f));
                });
            }
            bones.get("lower").ifPresent(b->{b.setTranslateY(-6*f);b.skipRender(f<.02f);});
            bones.get("visor").ifPresent(b->{b.setTranslateY(10*(1-f));b.skipRender(f<.24f);});
        }
    }
}