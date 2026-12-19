package dev.bt;

import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.Vec3;
import velrondevs.botania.api.mana.ManaPool;
import static dev.bt.Fauna.*;

final class WildMob extends Monster implements CreatureMotion {
    private final Motion motion=new Motion(this);
    public Motion motion(){return motion;}
    public void handleEntityEvent(byte id){
        if(!motion.receive(this,id)) super.handleEntityEvent(id);
    }
    BlockPos home;
    int stolen;
    WildMob(EntityType<? extends WildMob> type,Level level){
        super(type,level);
        xpReward=kind()==VOID?15:kind()==FLOWER?4:8;
        if(kind()==EATER)setNoGravity(true);
    }
    Fauna kind(){
        for(var f:Fauna.values())if(getType()==f.type.get())return f;
        throw new IllegalStateException("Unknown magical mob");
    }
    @Override protected void registerGoals(){
        var f=kind();
        if(f!=FLOWER){
            goalSelector.addGoal(0,new FloatGoal(this));
            if(f!=EATER){
                goalSelector.addGoal(2,new MeleeAttackGoal(this,1,true));
                goalSelector.addGoal(4,new WaterAvoidingRandomStrollGoal(this,.75));
            }
            goalSelector.addGoal(5,new LookAtPlayerGoal(this,Player.class,10));
            goalSelector.addGoal(6,new RandomLookAroundGoal(this));
        }
        targetSelector.addGoal(1,new HurtByTargetGoal(this));
        if(f!=GUARD)targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));
    }
    public void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput t){
        super.addAdditionalSaveData(t);
        if(home!=null)t.putLong("Anchor",home.asLong());
        t.putInt("Stolen",stolen);
    }
    public void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput t){
        super.readAdditionalSaveData(t);
        if(t.getLong("Anchor").isPresent())home=BlockPos.of(t.getLongOr("Anchor",0));
        stolen=Math.clamp(t.getIntOr("Stolen",0),0,5000);
    }
    @Override public boolean hurtServer(ServerLevel serverLevel,DamageSource source,float hit){
        if(kind()==ENT && source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE))hit*=2;
        return super.hurtServer(serverLevel,source,hit);
    }
    @Override public boolean doHurtTarget(net.minecraft.server.level.ServerLevel serverLevel,Entity other){
        boolean ok=super.doHurtTarget(serverLevel,other);
        if(ok){cue(1);voice("strike",.77f);}
        if(ok && other instanceof LivingEntity victim){
            if(kind()==FLOWER)heal(2);
            if(kind()==VOID)victim.addEffect(new MobEffectInstance(DRAIN,120));
        }
        return ok;
    }
    void blink(LivingEntity victim,double distance){
        var offset=Vec3.directionFromRotation(0,victim.getYRot()).scale(-distance);
        var to=victim.position().add(offset);
        if(level().hasChunkAt(BlockPos.containing(to))&&level().getWorldBorder().isWithinBounds(BlockPos.containing(to))
            &&randomTeleport(to.x,to.y+1,to.z,true)){
            cue(3); getNavigation().stop();
            voice("teleport",.68f);
        }
    }
    @Override protected void customServerAiStep(net.minecraft.server.level.ServerLevel serverLevel){
        super.customServerAiStep(serverLevel);
        var l=(ServerLevel)level();
        var target=getTarget();
        if(target!=null && (!target.isAlive()||target.isSpectator()||target instanceof Player p&&p.isCreative()||distanceToSqr(target)>1024)){
            setTarget(null);target=null;
        }
        if((kind()==EATER||kind()==FLOWER)&&target!=null){
            float aim=(float)Math.toDegrees(Math.atan2(target.getZ()-getZ(),target.getX()-getX()))-90;
            float facing=net.minecraft.util.Mth.approachDegrees(getYRot(),aim,28);
            setYRot(facing);
            setYBodyRot(facing);
            setYHeadRot(facing);
            getLookControl().setLookAt(target,30,25);
        }
        if(kind()==EATER){fly(l,target);return;}
        if(kind()==FLOWER)setAggressive(target!=null&&distanceToSqr(target)<9);
        if(target==null){
            if(kind()==GUARD && home!=null && tickCount%40==0 && home.distSqr(blockPosition())>81)
                getNavigation().moveTo(home.getX()+.5,home.getY(),home.getZ()+.5,1);
            return;
        }
        double d=distanceToSqr(target);
        switch(kind()){
            case FLOWER -> {
                if(tickCount%20==0&&d<=6.25&&hasLineOfSight(target))doHurtTarget((ServerLevel)level(),target);
            }
            case ENT -> {
                if(tickCount%100==0&&d<144&&hasLineOfSight(target)){
                    cue(2);voice("power",.64f); target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,55,2));
                    for(int i=0;i<8;i++){
                        double a=i*Math.PI/4;
                        l.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK,Grove.VOID.log.get().defaultBlockState()),
                            target.getX()+Math.cos(a)*.55,target.getY()+.2,target.getZ()+Math.sin(a)*.55,7,.05,.35,.05,.05);
                    }
                }
            }
            case GUARD -> {
                if(tickCount%100==0 && d>9 && hasLineOfSight(target))
                    {cue(2);voice("power",.64f);l.addFreshEntity(new net.minecraft.world.entity.projectile.ShulkerBullet(l,this,target,Direction.Axis.Y));}
                if(tickCount%160==0 && d>36)blink(target,4);
            }
            case VOID -> {
                if(tickCount%160==119)cue(3);
                if(tickCount%160==120)addEffect(new MobEffectInstance(MobEffects.INVISIBILITY,35,0,false,false));
                if(tickCount%160==0&&d>4)blink(target,1.8);
            }
            default -> {}
        }
    }
    void fly(ServerLevel l,LivingEntity target){
        if(tickCount%40==1 && stolen<5000){
            var nearby=Fauna.pool(l,blockPosition(),14,false);
            if(nearby!=null)home=nearby;
        }
        Vec3 aim=null;
        if(home!=null && stolen<5000 && home.distSqr(blockPosition())<=256 && l.hasChunkAt(home) && l.getBlockEntity(home) instanceof ManaPool pool && pool.getCurrentMana()>0){
            aim=home.getCenter().add(0,1,0);
            if(tickCount%20==0 && position().distanceToSqr(aim)<4){
                int before=pool.getCurrentMana();
                int draw=HabitatRules.siphon(before,stolen);
                pool.receiveMana(-draw);
                int taken=Math.clamp(before-pool.getCurrentMana(),0,draw);
                if(taken>0){cue(2);voice("power",.64f);
                    stolen+=taken;heal(2);l.getBlockEntity(home).setChanged();
                    l.sendParticles(FlowerDust.dust(0x5bfcff,.9f),getX(),getY(),getZ(),6,.2,.4,.2,.03);
                }
            }
        }
        if(target!=null){
            if(aim==null||distanceToSqr(target)<9)aim=target.getEyePosition().add(0,-.6,0);
            if(tickCount%20==0&&distanceToSqr(target)<4&&hasLineOfSight(target))doHurtTarget((ServerLevel)level(),target);
        }
        if(aim!=null)setDeltaMovement(getDeltaMovement().scale(.6).add(aim.subtract(position()).normalize().scale(.11)));
        else setDeltaMovement(0,.018*Math.cos(tickCount*.1),0);
    }
    @Override public void die(DamageSource source){
        if(dead)return;
        super.die(source);
        if(dead && stolen>0 && level() instanceof ServerLevel l && home!=null && l.hasChunkAt(home)&&l.getBlockEntity(home) instanceof ManaPool pool){
            int refund=Math.min(stolen/2,pool.getMaxMana()-pool.getCurrentMana());
            if(refund>0){pool.receiveMana(refund);l.getBlockEntity(home).setChanged();}
            stolen=0;
        }
    }
    @Override protected void dropCustomDeathLoot(ServerLevel l,DamageSource cause,boolean player){
        super.dropCustomDeathLoot(l,cause,player);
        switch(kind()){
            case EATER -> {drop("mana_shard",100,2);drop("ether_dust",60,2);drop("devourer_core",10,1);}
            case ENT -> {drop("tainted_wood",100,3);drop("thaumaturge:void_seed",25,1);drop("void_oak_sapling",8,1);}
            case GUARD -> {drop("astral_feather",100,2);drop("thalassite_ingot",20,1);drop("astral_essence",35,1);}
            case FLOWER -> {drop("blood_petal",100,2);drop("predator_seed",15,1);}
            case VOID -> {drop("void_fabric",100,2);drop("ancient_ender_pearl",15,1);drop("noctalium_fragment",40,2);}
        }
    }
    void drop(String name,int chance,int max){
        if(random.nextInt(100)>=chance)return;
        var id=name.contains(":")?Identifier.parse(name):Identifier.fromNamespaceAndPath(Bridge.ID,name);
        BuiltInRegistries.ITEM.getOptional(id).ifPresent(item->spawnAtLocation((ServerLevel)level(),new ItemStack(item,1+random.nextInt(max))));
    }

    private int nextVoice;
    private net.minecraft.sounds.SoundEvent voiceOf(String action){
        return CreatureSounds.sound(kind().id,action);
    }
    private void voice(String action,float gain){
        if(level().isClientSide() || tickCount<nextVoice && !action.equals("strike") && !action.equals("disable"))return;
        nextVoice=tickCount+12;
        playSound(voiceOf(action),gain,.97f+random.nextFloat()*.06f);
    }
    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound(){
        return tickCount<nextVoice || hurtTime>0 ? null:voiceOf("ambient");
    }
    @Override public int getAmbientSoundInterval(){return 164;}
    @Override protected float getSoundVolume(){return .75f;}
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source){return voiceOf("hurt");}
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound(){return voiceOf("death");}
}
