package dev.bt;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.util.Mth;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;
import software.bernie.geckolib.animation.AnimationState;

final class CreatureRenderer<T extends Mob & CreatureMotion> extends GeoEntityRenderer<T>{
    CreatureRenderer(EntityRendererProvider.Context c,String id,float width){
        super(c,new Form<T>(id));shadowRadius=.48f*width;
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
    @Override public net.minecraft.client.renderer.RenderType getRenderType(T e,ResourceLocation id,net.minecraft.client.renderer.MultiBufferSource buffers,float tick){
        if(!e.isInvisible() && (e instanceof Familiar || e instanceof Menace || e instanceof WildMob w&&w.kind()==Fauna.VOID))
            return net.minecraft.client.renderer.RenderType.entityTranslucent(id);
        return super.getRenderType(e,id,buffers,tick);
    }
    protected float getDeathMaxRotation(T entity){return 0;}
    static class Form<T extends Mob & CreatureMotion> extends GeoModel<T>{
        final String name;
        final ResourceLocation geo,anim;
        final ResourceLocation[] skins;
        Form(String id){
            name=id;geo=Meteor.id("geo/"+id+".geo.json");anim=Meteor.id("animations/"+id+".animation.json");
            skins=new ResourceLocation[id.equals("flower_fairy")?16:id.equals("mana_dragon")?4:1];
            for(int i=0;i<skins.length;i++)skins[i]=Meteor.id("textures/entity/"+id+(skins.length>1?"_"+i:"")+".png");
        }
        public ResourceLocation getModelResource(T e){return geo;}
        public ResourceLocation getTextureResource(T e){return skins[skins.length==1?0:Math.clamp(e.getEntityData().get(Familiar.SKIN),0,skins.length-1)];}
        public ResourceLocation getAnimationResource(T e){return anim;}
        public void setCustomAnimations(T e,long instance,AnimationState<T> state){
            super.setCustomAnimations(e,instance,state);
            float dt=state.getPartialTick(),t=e.tickCount+dt+e.getId()*7f;
            float yaw=Mth.wrapDegrees(Mth.rotLerp(dt,e.yHeadRotO,e.yHeadRot)-Mth.rotLerp(dt,e.yBodyRotO,e.yBodyRot));
            float pitch=e.getViewXRot(dt);
            var pose=e.pose();
            boolean dead=e.isDeadOrDying(),rest=pose==CreatureMotion.REST;
            boolean charge=pose==CreatureMotion.USE;
            if(name.equals("blood_maw")){
                boolean open=e.isAggressive()||pose==CreatureMotion.BITE;
                getBone("bud").ifPresent(b->b.setHidden(open));
                getBone("mouth").ifPresent(b->b.setHidden(!open));
            }
            if(dead)return;
            if(name.equals("mana_dragon")&&pose==CreatureMotion.CAST)getBone("head").ifPresent(b->b.setRotX(.27f));
            getBone("look").ifPresent(b->{b.setRotY(rest?0:-Mth.clamp(yaw,-62,62)*Mth.DEG_TO_RAD);b.setRotX(rest||pose==CreatureMotion.GRAZE?0:-Mth.clamp(pitch,-36,36)*Mth.DEG_TO_RAD);});
            getBone("eyes").ifPresent(b->b.setScaleY(rest?.1f:e.hurtTime>6?.16f:Mth.clamp(Math.abs(t%87-43)*.74f,.09f,1)));
            getBone("halo").ifPresent(b->b.setRotZ(t*.016f));
            if(name.equals("void_watcher"))for(int i=1;i<=2;i++){
                final int j=i;
                getBone("orbit"+i).ifPresent(b->{b.setRotZ(t*(j==1?-.036f:.028f));b.setRotY(charge?0:(j==1?1:-1)*(.46f+.29f*Mth.sin(t*.04f)));});
            }
            if(name.equals("flux_parasite")){
                float size=1+e.getEntityData().get(Menace.SIZE)*.065f;
                getBone("sac").ifPresent(b->{b.setScaleY(size+.05f*Mth.sin(t*.16f));b.setScaleX(size);});
            }
            if(e instanceof Familiar f&&f.kind!=Spirits.STAG){
                boolean drake=f.kind==Spirits.DRAKE;
                int level=drake?e.getEntityData().get(Familiar.SKIN):0;
                for(int s:new int[]{-1,1}){
                    getBone("wing"+s).ifPresent(b->{
                        if(drake)b.setRotZ(s*(rest?-1.15f:.53f*Mth.sin(t*.47f)));
                        else b.setRotY(s*(rest?1.34f:.57f+.5f*Mth.sin(t*1.1f)));
                    });
                    if(drake)getBone("ear"+s).ifPresent(b->b.setRotZ(s*(level==0?.64f:.09f*Mth.sin(t*.1f))));
                }
                if(drake)for(int i=0;i<6;i++){
                    final int j=i;
                    getBone("tail"+i).ifPresent(b->b.setRotY(rest?.58f:.21f*Mth.sin(t*.14f-j*.69f)));
                    getBone("crest"+i).ifPresent(b->b.setScaleY(charge?1.15f+.45f*Mth.sin(t*.54f-j*.85f):.73f+.12f*level));
                }
            }
        }
    }
}