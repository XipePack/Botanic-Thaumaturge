package dev.bt;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import static dev.bt.Spirits.*;

final class Menace extends Monster implements CreatureMotion {
    private final Motion motion=new Motion(this);
    public Motion motion(){return motion;}
    public void handleEntityEvent(byte id){
        if(!motion.receive(this,id)) super.handleEntityEvent(id);
    }
    final Spirits kind;
    int strength, illusion;
    static final net.minecraft.network.syncher.EntityDataAccessor<Integer> SIZE=net.minecraft.network.syncher.SynchedEntityData.defineId(Menace.class,net.minecraft.network.syncher.EntityDataSerializers.INT);
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder b){
        super.defineSynchedData(b);b.define(SIZE,0);
    }
    Menace(EntityType<? extends Menace> type,Level l,Spirits f){
        super(type,l);kind=f;xpReward=f==MITE?6:14;
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(1,new MeleeAttackGoal(this,1.08,false));
        goalSelector.addGoal(3,new WaterAvoidingRandomStrollGoal(this,.85));
        targetSelector.addGoal(1,new NearestAttackableTargetGoal<>(this,Player.class,true));
    }
    void power(int value){
        strength=Math.clamp(value,0,6);entityData.set(SIZE,strength);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(4+strength);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(.28+strength*.012);
    }
    public void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput t){
        super.addAdditionalSaveData(t);t.putInt("FluxPower",strength);t.putInt("Illusion",illusion);
    }
    public void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput t){
        super.readAdditionalSaveData(t);if(kind==MITE)power(t.getIntOr("FluxPower",0));
        illusion=t.getIntOr("Illusion",0);if(illusion>0)xpReward=0;
    }
    public boolean hurtServer(ServerLevel serverLevel,DamageSource source,float hit){
        if(illusion>0){if(!level().isClientSide())discard();return false;}
        return super.hurtServer(serverLevel,source,hit);
    }
    public boolean doHurtTarget(ServerLevel serverLevel,Entity target){
        if(illusion>0)return false;
        boolean hit=super.doHurtTarget(serverLevel,target);
        if(hit){cue(1);voice("strike",.64f);}
        if(hit&&kind==EYE&&target instanceof Player p)p.addEffect(new MobEffectInstance(LOCK,160));
        return hit;
    }
    boolean place(ServerLevel l,LivingEntity target,Menace m){
        for(int i=0;i<8;i++){
            double a=random.nextDouble()*Math.PI*2;
            var col=BlockPos.containing(target.getX()+4*Math.cos(a),target.getY(),target.getZ()+4*Math.sin(a));
            if(!l.hasChunkAt(col)||!l.getWorldBorder().isWithinBounds(col))continue;
            for(int y=2;y>=-2;y--){
                var q=col.above(y);
                if(!l.getBlockState(q.below()).isSolidRender())continue;
                var box=m.getBoundingBox().move(q.getX()+.5-m.getX(),q.getY()-m.getY(),q.getZ()+.5-m.getZ());
                if(!l.noCollision(m,box)||l.containsAnyLiquid(box))continue;
                if(m==this)m.teleportTo(q.getX()+.5,q.getY(),q.getZ()+.5);
                else m.snapTo(q.getX()+.5,q.getY(),q.getZ()+.5,0,0);
                m.getNavigation().stop();m.setTarget(target);
                l.sendParticles(ParticleTypes.PORTAL,m.getX(),m.getY()+.8,m.getZ(),16,.3,.5,.3,.1);
                return true;
            }
        }
        return false;
    }
    protected void customServerAiStep(net.minecraft.server.level.ServerLevel serverLevel){
        super.customServerAiStep(serverLevel);
        if(illusion>0){if(--illusion==0)discard();return;}
        var l=(ServerLevel)level();
        if(kind==EYE){
            if(tickCount%140==128&&getTarget() instanceof Player p&&distanceToSqr(p)<400){cue(2);voice("power",.7f);}
            if(tickCount%140==0&&getTarget() instanceof Player p&&distanceToSqr(p)<400&&place(l,p,this)){
                for(int i=0;i<2;i++){
                    var fake=(Menace)EYE.type.get().create(l,net.minecraft.world.entity.EntitySpawnReason.EVENT);
                    if(fake==null)break;
                    fake.illusion=80;fake.xpReward=0;
                    if(place(l,p,fake))l.addFreshEntity(fake);
                }
            }
        }else if(tickCount%80==0){
            if(strength<6&&AuraHelper.getFlux(l,blockPosition())>=2&&AuraHelper.drainFlux(l,blockPosition(),2,false)>0){
                cue(2);voice("power",.52f);power(strength+1);heal(2);
                l.sendParticles(ParticleTypes.WITCH,getX(),getY()+.5,getZ(),7,.3,.2,.3,.05);
            }
            if(tickCount%240==0){
                var pos=blockPosition();
                for(var q:BlockPos.betweenClosed(pos.offset(-4,-2,-4),pos.offset(4,2,4))){
                    if(!l.hasChunkAt(q)||!(l.getBlockEntity(q) instanceof Machines device))continue;
                    cue(3);voice("disable",.73f);device.disabledUntil=l.getGameTime()+100;
                    l.sendParticles(ParticleTypes.WITCH,q.getX()+.5,q.getY()+1,q.getZ()+.5,12,.3,.2,.3,.06);
                    break;
                }
            }
        }
    }
    protected void dropCustomDeathLoot(ServerLevel l,DamageSource cause,boolean player){
        if(illusion>0)return;
        super.dropCustomDeathLoot(l,cause,player);
        spawnAtLocation(l,kind==MITE?FLUX.get():ORB.get());
    }

    private int nextVoice;
    private net.minecraft.sounds.SoundEvent voiceOf(String action){
        return CreatureSounds.sound(kind.id,action);
    }
    private void voice(String action,float gain){
        if(level().isClientSide() || tickCount<nextVoice && !action.equals("strike") && !action.equals("disable"))return;
        nextVoice=tickCount+12;
        playSound(voiceOf(action),gain,.97f+random.nextFloat()*.06f);
    }
    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound(){
        return illusion>0 || tickCount<nextVoice || hurtTime>0 ? null:voiceOf("ambient");
    }
    @Override public int getAmbientSoundInterval(){return 156;}
    @Override protected float getSoundVolume(){return .62f;}
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source){return voiceOf("hurt");}
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound(){return voiceOf("death");}
}
