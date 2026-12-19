package dev.bt;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.animation.AnimationState;
import static dev.bt.Guardian.*;

final class GuardianRenderer extends GeoEntityRenderer<Guardian>{
    GuardianRenderer(EntityRendererProvider.Context c){
        super(c,new Form());shadowRadius=1.2f;
    }
    static class Form extends GeoModel<Guardian>{
        public ResourceLocation getModelResource(Guardian e){return Meteor.id("geo/lunar_guardian.geo.json");}
        public ResourceLocation getTextureResource(Guardian e){return Meteor.id("textures/entity/lunar_guardian.png");}
        public ResourceLocation getAnimationResource(Guardian e){return Meteor.id("animations/lunar_guardian.animation.json");}
        public void setCustomAnimations(Guardian e,long id,AnimationState<Guardian> state){
            super.setCustomAnimations(e,id,state);
            float t=e.tickCount+state.getPartialTick();
            int s=e.state();
            float fold=s==ROLL?1:s==FOLD?Math.min(1,(e.fold+state.getPartialTick())/21f):0;
            float f=fold*fold*(3-2*fold);
            float spin=e.spin+state.getPartialTick()*Math.min(.74f,.13f+e.spin*.05f);
            getBone("shell").ifPresent(b->{
                b.setRotX(s==ROLL?-spin:0);
                b.setPosY(s==STUN?-5:-3*f+(1-f)*(float)Math.sin(t*.09)*.45f);
                b.setRotZ(s==STUN?.15f:0);
            });
            getBone("head").ifPresent(b->{
                b.setHidden(s==ROLL);
                b.setPosZ(f*16);
                b.setPosY(-3*f+(s==STUN?-4:s==SHOOT?2:0));
                b.setRotX(s==STUN?.32f:0);
            });
            getBone("heart").ifPresent(b->{b.setScaleX(s==SHOOT?1.22f:1);b.setScaleY(s==SHOOT?1.22f:1);});
            for(int i=0;i<4;i++){
                final int side=i%2==0?-1:1,front=i<2?-1:1;
                getBone("leg"+i).ifPresent(b->{
                    b.setHidden(s==ROLL);
                    b.setPosY(14*f+(s==RISE?4:s==FALL?-2:0));
                    b.setPosX(-side*13*f);
                    b.setPosZ(-front*10*f);
                    b.setRotZ(side*(s==STUN?.46f:s==RISE?.28f:-.6f*f));
                });
            }
            getBone("lower").ifPresent(b->{b.setPosY(-6*f);b.setHidden(f<.02f);});
            getBone("visor").ifPresent(b->{b.setPosY(10*(1-f));b.setHidden(f<.24f);});
        }
    }
}