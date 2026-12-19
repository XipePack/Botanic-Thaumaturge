package dev.bt;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;
import net.minecraft.util.Mth;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.geckolib.renderer.base.*;
 import com.geckolib.constant.dataticket.DataTicket;
 import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
 import net.minecraft.client.renderer.item.ItemStackRenderState;

final class CreatureRenderer<T extends Mob & CreatureMotion> extends GeoEntityRenderer<T,LivingEntityRenderState>{
     static final DataTicket<net.minecraft.world.entity.Entity> ENTITY=DataTicket.create("bt_creaturerenderer",net.minecraft.world.entity.Entity.class);
     @Override public void adjustModelBonesForRender(RenderPassInfo info,BoneSnapshots bones){
         GeoRenderState state=info.renderState();
         ((Form) getGeoModel()).animate((T)state.getGeckolibData(ENTITY),state,bones);
     }
 
    CreatureRenderer(EntityRendererProvider.Context c,String id,float width){
        super(c,new Form<T>(id));shadowRadius=.48f*width;
        withRenderLayer(new AutoGlowingGeoLayer(this));
    }
    @Override public net.minecraft.client.renderer.rendertype.RenderType getRenderType(LivingEntityRenderState state,Identifier id){
        T e=(T)((GeoRenderState)state).getGeckolibData(ENTITY);
        if(!e.isInvisible() && (e instanceof Familiar || e instanceof Menace || e instanceof WildMob w&&w.kind()==Fauna.VOID))
            return net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(id);
        return super.getRenderType(state,id);
    }
    protected float getDeathMaxRotation(GeoRenderState entity){return 0;}
    static class Form<T extends Mob & CreatureMotion> extends GeoModel<T>{
        final String name;
        final Identifier geo,anim;
        final Identifier[] skins;
        Form(String id){
            name=id;geo=Meteor.id(id);anim=Meteor.id(id);
            skins=new Identifier[id.equals("flower_fairy")?16:id.equals("mana_dragon")?4:1];
            for(int i=0;i<skins.length;i++)skins[i]=Meteor.id("textures/entity/"+id+(skins.length>1?"_"+i:"")+".png");
        }
        public void addAdditionalStateData(T entity,Object extra,GeoRenderState state){state.addGeckolibData(ENTITY,entity);}
        public Identifier getModelResource(GeoRenderState state){T e=(T)state.getGeckolibData(ENTITY);return geo;}
        public Identifier getTextureResource(GeoRenderState state){T e=(T)state.getGeckolibData(ENTITY);return skins[skins.length==1?0:Math.clamp(e.getEntityData().get(Familiar.SKIN),0,skins.length-1)];}
        public Identifier getAnimationResource(T e){return anim;}
        void animate(T e,GeoRenderState state,BoneSnapshots bones){
            
            float dt=state.getPartialTick(),t=e.tickCount+dt+e.getId()*7f;
            float yaw=Mth.wrapDegrees(Mth.rotLerp(dt,e.yHeadRotO,e.yHeadRot)-Mth.rotLerp(dt,e.yBodyRotO,e.yBodyRot));
            float pitch=e.getViewXRot(dt);
            var pose=e.pose();
            boolean dead=e.isDeadOrDying(),rest=pose==CreatureMotion.REST;
            boolean charge=pose==CreatureMotion.USE;
            if(name.equals("blood_maw")){
                boolean open=e.isAggressive()||pose==CreatureMotion.BITE;
                bones.get("bud").ifPresent(b->b.skipRender(open));
                bones.get("mouth").ifPresent(b->b.skipRender(!open));
            }
            if(dead)return;
            if(name.equals("mana_dragon")&&pose==CreatureMotion.CAST)bones.get("head").ifPresent(b->b.setRotX(.27f));
            bones.get("look").ifPresent(b->{b.setRotY(rest?0:-Mth.clamp(yaw,-62,62)*Mth.DEG_TO_RAD);b.setRotX(rest||pose==CreatureMotion.GRAZE?0:-Mth.clamp(pitch,-36,36)*Mth.DEG_TO_RAD);});
            bones.get("eyes").ifPresent(b->b.setScaleY(rest?.1f:e.hurtTime>6?.16f:Mth.clamp(Math.abs(t%87-43)*.74f,.09f,1)));
            bones.get("halo").ifPresent(b->b.setRotZ(t*.016f));
            if(name.equals("void_watcher"))for(int i=1;i<=2;i++){
                final int j=i;
                bones.get("orbit"+i).ifPresent(b->{b.setRotZ(t*(j==1?-.036f:.028f));b.setRotY(charge?0:(j==1?1:-1)*(.46f+.29f*Mth.sin(t*.04f)));});
            }
            if(name.equals("flux_parasite")){
                float size=1+e.getEntityData().get(Menace.SIZE)*.065f;
                bones.get("sac").ifPresent(b->{b.setScaleY(size+.05f*Mth.sin(t*.16f));b.setScaleX(size);});
            }
            if(e instanceof Familiar f&&f.kind!=Spirits.STAG){
                boolean drake=f.kind==Spirits.DRAKE;
                int level=drake?e.getEntityData().get(Familiar.SKIN):0;
                for(int s:new int[]{-1,1}){
                    bones.get("wing"+s).ifPresent(b->{
                        if(drake)b.setRotZ(s*(rest?-1.15f:.53f*Mth.sin(t*.47f)));
                        else b.setRotY(s*(rest?1.34f:.57f+.5f*Mth.sin(t*1.1f)));
                    });
                    if(drake)bones.get("ear"+s).ifPresent(b->b.setRotZ(s*(level==0?.64f:.09f*Mth.sin(t*.1f))));
                }
                if(drake)for(int i=0;i<6;i++){
                    final int j=i;
                    bones.get("tail"+i).ifPresent(b->b.setRotY(rest?.58f:.21f*Mth.sin(t*.14f-j*.69f)));
                    bones.get("crest"+i).ifPresent(b->b.setScaleY(charge?1.15f+.45f*Mth.sin(t*.54f-j*.85f):.73f+.12f*level));
                }
            }
        }
    }
}