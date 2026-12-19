package dev.bt;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;

final class Guardian extends Monster implements GeoEntity {
    static final int IDLE=0,RISE=1,FALL=2,FOLD=3,ROLL=4,STUN=5,SHOOT=6;
    static final EntityDataAccessor<Integer> STATE=SynchedEntityData.defineId(Guardian.class,EntityDataSerializers.INT);
    final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
    final ServerBossEvent bar=new ServerBossEvent(java.util.UUID.randomUUID(),getDisplayName(),BossEvent.BossBarColor.PURPLE,BossEvent.BossBarOverlay.NOTCHED_10);
    final Set<UUID> rolled=new HashSet<>();
    Vec3 heading=Vec3.ZERO;
    int clock,rest=45,leapDue,rollDue,shotDue,turn;
    double zenith;
    boolean rewarded;
    @Override public void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput tag){
        super.addAdditionalSaveData(tag);
        tag.putInt("NextAttack",turn);
        tag.putInt("JumpWait",Math.max(0,leapDue-tickCount));
        tag.putInt("RollWait",Math.max(0,rollDue-tickCount));
        tag.putInt("ShootWait",Math.max(0,shotDue-tickCount));
        tag.putInt("StunTicks",state()==STUN?120-clock:0);
        tag.putBoolean("Rewarded",rewarded);
    }
    @Override public void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput tag){
        super.readAdditionalSaveData(tag);
        turn=tag.getIntOr("NextAttack",0);leapDue=tickCount+tag.getIntOr("JumpWait",0);
        rollDue=tickCount+tag.getIntOr("RollWait",0);shotDue=tickCount+tag.getIntOr("ShootWait",0);
        if(tag.getIntOr("StunTicks",0)>0){phase(STUN);clock=120-tag.getIntOr("StunTicks",0);}
        rewarded=tag.getBooleanOr("Rewarded",false);
    }
    Guardian(EntityType<? extends Guardian> type,Level l){super(type,l);setPersistenceRequired();xpReward=150;}
    static AttributeSupplier.Builder stats(){
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,450).add(Attributes.ARMOR,12)
            .add(Attributes.KNOCKBACK_RESISTANCE,1).add(Attributes.FOLLOW_RANGE,48).add(Attributes.ATTACK_DAMAGE,14);
    }
    public AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}
    public void registerControllers(AnimatableManager.ControllerRegistrar c){
        c.add(new com.geckolib.animation.AnimationController<Guardian>("armor",3,
            s->s.setAndContinue(CLIPS[state()])));
    }
    static final com.geckolib.animation.RawAnimation[] CLIPS=java.util.stream.Stream.of(
        "breathe","ascend","plunge","close","wheel","stagger","volley")
        .map(n->com.geckolib.animation.RawAnimation.begin().thenLoop(n))
        .toArray(com.geckolib.animation.RawAnimation[]::new);
    protected void defineSynchedData(SynchedEntityData.Builder b){super.defineSynchedData(b);b.define(STATE,IDLE);}
    float spin,fold;
    int contact,rising,lastVisual;
    @Override public void tick(){
        super.tick();
        if(level().isClientSide()){
            contact=lastVisual==FALL&&state()==IDLE?7:Math.max(0,contact-1);
            rising=state()==RISE?rising+1:0;
            lastVisual=state();
            fold=state()==FOLD?fold+1:0;
            spin=state()==ROLL?spin+(float)Math.min(.74,.13+spin*.05):0;
        }
    }
    int state(){return entityData.get(STATE);}
    void phase(int next){clock=0;entityData.set(STATE,next);}
    void recover(int delay){phase(IDLE);rest=delay;setDeltaMovement(Vec3.ZERO);}
    @Override public void startSeenByPlayer(ServerPlayer p){super.startSeenByPlayer(p);bar.addPlayer(p);}
    @Override public void stopSeenByPlayer(ServerPlayer p){super.stopSeenByPlayer(p);bar.removePlayer(p);}
    @Override public boolean hurtServer(net.minecraft.server.level.ServerLevel serverLevel,DamageSource s,float amount){
        if(s.getDirectEntity() instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow && !(s.getDirectEntity() instanceof net.minecraft.world.entity.projectile.arrow.ThrownTrident)
          ||s.getDirectEntity() instanceof FireworkRocketEntity||s.is(net.minecraft.world.damagesource.DamageTypes.FALL))return false;
        return super.hurtServer(serverLevel,s,amount);
    }
    @Override public void die(DamageSource s){
        super.die(s);
        if(!rewarded&&isDeadOrDying()&&level() instanceof ServerLevel l){
            rewarded=true;bar.removeAllPlayers();
            var h=Herald.Kind.DARK.type.get().create(l,net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
            if(h!=null){h.snapTo(getX(),getY()+.65,getZ(),getYRot(),0);l.addFreshEntity(h);}
            l.sendParticles(ParticleTypes.REVERSE_PORTAL,getX(),getY()+1,getZ(),90,.8,1,.8,.06);
        }
    }
    void signal(int radius){
        var l=(ServerLevel)level();
        for(int i=0;i<32;i++){
            double a=i*Math.PI/16;
            l.sendParticles(FlowerDust.dust(0xba48ff,1.3f),getX()+radius*Math.sin(a),getY()+.15,getZ()+radius*Math.cos(a),2,.08,.08,.08,0);
        }
        
    }
    boolean valid(Player p){return p.isAlive()&&!p.isSpectator()&&!p.isCreative();}
    void strike(Player p,float damage){
        if(p.hurtServer((net.minecraft.server.level.ServerLevel)level(),damageSources().mobAttack(this),damage))p.knockback(1,getX()-p.getX(),getZ()-p.getZ());
    }
    void aim(Player p){
        heading=p.position().subtract(position()).multiply(1,0,1).normalize();
        if(heading.lengthSqr()<.1)heading=Vec3.directionFromRotation(0,getYRot());
        setYRot((float)Math.toDegrees(Math.atan2(-heading.x,heading.z)));yBodyRot=getYRot();yHeadRot=yBodyRot;
    }
    @Override protected void customServerAiStep(net.minecraft.server.level.ServerLevel serverLevel){
        bar.setProgress(Math.clamp(getHealth()/getMaxHealth(),0f,1f));
        var l=(ServerLevel)level();
        var target=l.getNearestPlayer(getX(),getY(),getZ(),48,true);
        clock++;
        if(state()==IDLE){
            if(target==null)return;
            aim(target);
            if(--rest>0||!onGround())return;
            for(int i=0;i<3;i++){
                int next=turn++%3;
                if(next==0&&tickCount>=leapDue){
                    leapDue=tickCount+240;zenith=getY()+6;phase(RISE);signal(4);voice("leap",1.3f);return;
                }
                if(next==1&&tickCount>=shotDue&&hasLineOfSight(target)){
                    shotDue=tickCount+160;phase(SHOOT);return;
                }
                if(next==2&&tickCount>=rollDue){
                    rollDue=tickCount+320;rolled.clear();phase(FOLD);voice("fold",1.1f);return;
                }
            }
        }else if(state()==RISE){
            if(clock<=22&&target!=null)aim(target);
            if(clock%4==0){
                var ground=new Vec3(getX(),zenith-5.92,getZ());
                for(int i=0;i<24;i++){
                    double a=Math.PI*i/12;
                    l.sendParticles(FlowerDust.dust(0xec246d,1.3f),ground.x+4*Math.sin(a),ground.y,ground.z+4*Math.cos(a),1,.03,.03,.03,0);
                }
            }
            if(clock>=32||getY()>=zenith-.001||verticalCollision&&clock>1)phase(FALL);
        }else if(state()==FOLD){
            if(clock<=12&&target!=null)aim(target);
            if(clock>=22)phase(ROLL);
        }else if(state()==STUN){
            if(clock%6==0)l.sendParticles(ParticleTypes.CRIT,getX(),getY()+2.6,getZ(),6,.55,.12,.55,.02);
            if(clock>=120)recover(15);
        }else if(state()==SHOOT){
            if(target!=null){
                aim(target);
                if((clock==15||clock==30||clock==45)&&hasLineOfSight(target)){voice(clock==30?"stone":"bolt",1f);LunarShot.fire(this,target,clock==30);}
            }
            if(clock>=50)recover(55);
        }
    }
    boolean pillar(AABB box){
        for(var p:BlockPos.betweenClosed(BlockPos.containing(box.minX,box.minY+.08,box.minZ),BlockPos.containing(box.maxX,box.maxY-.05,box.maxZ))){
            var b=level().getBlockState(p).getBlock();
            if(b==Blocks.QUARTZ_PILLAR||Lunar.quartz(b)&&Lunar.quartz(level().getBlockState(p.above()).getBlock()))return true;
        }
        return false;
    }
    @Override public void travel(Vec3 input){
        if(level().isClientSide()||!isAlive())return;
        double dy=Math.max(-1.6,getDeltaMovement().y-.08);
        Vec3 v=new Vec3(0,dy,0);
        switch(state()){
            case RISE -> v=heading.scale(.18).add(0,Math.min(.2,zenith-getY()),0);
            case FALL -> v=new Vec3(0,-1.55,0);
            case ROLL -> v=heading.scale(Math.min(.96,.18+.014*clock)).add(0,dy,0);
        }
        var wall=getBoundingBox().expandTowards(v.x,0,v.z);
        setDeltaMovement(v);move(MoverType.SELF,v);fallDistance=0;
        var l=(ServerLevel)level();
        if(state()==FALL&&onGround()){
            signal(4);voice("land",1.45f);
            for(var p:l.getEntitiesOfClass(Player.class,getBoundingBox().inflate(4),this::valid))
                if(p.distanceToSqr(this)<=16)strike(p,18);
            recover(65);
        }else if(state()==ROLL){
            if(clock%10==0)playSound(voiceOf("roll"),.81f,.81f+Math.min(.5f,clock*.009f));
            for(var p:l.getEntitiesOfClass(Player.class,getBoundingBox().inflate(.12),this::valid))if(rolled.add(p.getUUID()))strike(p,14);
            if(horizontalCollision&&pillar(wall)){
                phase(STUN);setDeltaMovement(Vec3.ZERO);voice("stun",1.35f);
            }else if(horizontalCollision||clock>=65)recover(60);
        }
    }

    private int nextVoice;
    private net.minecraft.sounds.SoundEvent voiceOf(String action){
        return CreatureSounds.sound("lunar_guardian",action);
    }
    private void voice(String action,float gain){
        if(level().isClientSide())return;
        nextVoice=tickCount+12;
        playSound(voiceOf(action),gain,.97f+random.nextFloat()*.06f);
    }
    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound(){
        return state()!=IDLE || tickCount<nextVoice || hurtTime>0 ? null:voiceOf("ambient");
    }
    @Override public int getAmbientSoundInterval(){return 160;}
    @Override protected float getSoundVolume(){return 1.1f;}
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source){return voiceOf("hurt");}
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound(){return voiceOf("death");}
}
