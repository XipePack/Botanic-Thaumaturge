package dev.bt;
import net.minecraft.world.entity.Mob;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

interface CreatureMotion extends GeoEntity {
    Motion motion();
    final class Motion {
        final AnimatableInstanceCache cache;
        int action,until;
        Motion(CreatureMotion e){cache=GeckoLibUtil.createInstanceCache(e);}
        boolean receive(Mob m,byte id){
            if(id<91||id>93)return false;
            action=id-90;
            until=m.tickCount+(action==1?10:action==2?19:15);
            return true;
        }
    }
    default void cue(int action){
        Mob m=(Mob)this;
        if(!m.level().isClientSide)m.level().broadcastEntityEvent(m,(byte)(90+action));
    }
    default AnimatableInstanceCache getAnimatableInstanceCache(){return motion().cache;}
    RawAnimation TROT=RawAnimation.begin().thenLoop("trot"),GALLOP=RawAnimation.begin().thenLoop("gallop"),GRAZE=RawAnimation.begin().thenLoop("graze");
    RawAnimation IDLE=RawAnimation.begin().thenLoop("idle"),MOVE=RawAnimation.begin().thenLoop("move"),
        BITE=RawAnimation.begin().thenPlayAndHold("strike"), USE=RawAnimation.begin().thenPlayAndHold("power"),
        CAST=RawAnimation.begin().thenPlayAndHold("cast"),DIE=RawAnimation.begin().thenPlayAndHold("death"),
        REST=RawAnimation.begin().thenPlayAndHold("rest"),FLAIR=RawAnimation.begin().thenPlayAndHold("flair");
    default RawAnimation pose(){
        Mob e=(Mob)this;
        if(e.isDeadOrDying())return DIE;
        if(e.tickCount<motion().until)return motion().action==1?BITE:motion().action==2?USE:CAST;
        int t=e.tickCount+e.getId()*43;
        if(e instanceof Familiar f){
            if(f.kind==Spirits.STAG){
                double speed=Math.hypot(e.getX()-e.xo,e.getZ()-e.zo);
                if(speed>.23)return GALLOP;
                if(speed>.118)return TROT;
                if(!e.isVehicle()&&!e.walkAnimation.isMoving()){
                    if(t%600>=240 && t%600<300&&f.onGround())return GRAZE;
                    if(t%600<98)return REST;
                    if(t%221<45)return FLAIR;
                }
            }else{
                if(!f.isInWater() && (f.onGround()||Math.abs(f.getY()-Math.rint(f.getY()))<.14 &&
                    !f.level().noCollision(f,f.getBoundingBox().move(0,-.17,0)) && f.getDeltaMovement().horizontalDistanceSqr()<.008))return REST;
                if(t%280<40&&(f.kind==Spirits.FAIRY||f.getEntityData().get(Familiar.SKIN)==3))return FLAIR;
            }
        }
        return e.walkAnimation.isMoving()||e.isAggressive()?MOVE:IDLE;
    }
    default void registerControllers(AnimatableManager.ControllerRegistrar c){
        c.add(new AnimationController<CreatureMotion>(this,"motion",2,s->s.setAndContinue(pose())));
    }
}