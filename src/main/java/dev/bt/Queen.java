package dev.bt;

import java.util.UUID;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.*;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.effect.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animation.*;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;

final class Queen extends PathfinderMob implements GeoEntity, Merchant {
    static final EntityDataAccessor<Boolean> WALL=SynchedEntityData.defineId(Queen.class,EntityDataSerializers.BOOLEAN);
    final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
    final ServerBossEvent bar;
    static final EntityDataAccessor<Boolean> HIDDEN=SynchedEntityData.defineId(Queen.class,EntityDataSerializers.BOOLEAN);
    static final EntityDataAccessor<Integer> MOTION=SynchedEntityData.defineId(Queen.class,EntityDataSerializers.INT);
    static final int PAT=1,SPIN=2,WAVE=3,BOW=4,CAST=5,GAZE=6,STRETCH=7,SWAY=8;
    int restDelay=60,lastRest=-1;
    UUID owner,friend,foe;
    static final EntityDataAccessor<Boolean> MOON_COPY=SynchedEntityData.defineId(Queen.class,EntityDataSerializers.BOOLEAN);
    boolean lunarCopy(){return getType()==Court.echo&&entityData.get(MOON_COPY);}
    boolean follow;
    Mob guardTarget;
    int trust,giftTicks,motionTicks,absent;
    Player trader;
    MerchantOffers offers;
    long restockDay=-1;
    boolean keeper(){return getType()==Court.keeper;}
    boolean guard(){return getType()==Court.sunGuard||getType()==Court.moonGuard;}
    boolean moon(){return getType()==Court.moon||getType()==Court.moonGuard;}
    boolean hidden(){return entityData.get(HIDDEN);}
    void hide(boolean flag){entityData.set(HIDDEN,flag);setDeltaMovement(Vec3.ZERO);refreshDimensions();}
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key){
        super.onSyncedDataUpdated(key);if(key.equals(HIDDEN))refreshDimensions();
    }
    protected EntityDimensions getDefaultDimensions(Pose pose){
        return keeper()&&entityData!=null&&hidden()?EntityDimensions.fixed(.65f,.85f):super.getDefaultDimensions(pose);
    }
    int action(){return entityData.get(MOTION);}
    void act(int id,int duration){motionTicks=duration;entityData.set(MOTION,id);}
    void look(LivingEntity p){lookAt(p,50,45);yBodyRot=getYRot();yHeadRot=yBodyRot;}
    public boolean stillValid(Player p){return isAlive()&&p==trader&&distanceToSqr(p)<64&&foe==null;}
    public Player getTradingPlayer(){return trader;}
    public void setTradingPlayer(Player p){trader=p;}
    public MerchantOffers getOffers(){
        if(offers==null){offers=CourtLife.shop(moon());restockDay=level().getOverworldClockTime()/24000;}
        return offers;
    }
    public void overrideOffers(MerchantOffers list){offers=list;}
    public void notifyTrade(MerchantOffer offer){offer.increaseUses();act(BOW,28);playSound(getNotifyTradeSound(),1,1.3f);}
    public void notifyTradeUpdated(ItemStack stack){}
    public int getVillagerXp(){return 0;}
    public void overrideXp(int ignored){}
    public boolean showProgressBar(){return false;}
    public SoundEvent getNotifyTradeSound(){return SoundEvents.AMETHYST_BLOCK_CHIME;}
    public boolean isClientSide(){return level().isClientSide();}
    void closeShop(){if(trader!=null){var p=trader;trader=null;p.closeContainer();}}
    protected InteractionResult mobInteract(Player p,InteractionHand hand){
        if(!isAlive()||p.isSpectator())return InteractionResult.PASS;
        if(keeper())return CourtLife.interact(this,p,hand);
        if(!real()||foe!=null)return InteractionResult.PASS;
        if(!level().isClientSide() && trader==null){
            long day=level().getOverworldClockTime()/24000;
            if(day>restockDay)offers=null;
            trader=p;look(p);act(WAVE,32);openTradingScreen(p,getDisplayName(),1);
        }
        return InteractionResult.SUCCESS;
    }
    void ray(ServerLevel l,Vec3 end,int color){
        Vec3 start=position().add(0,guard()?.55:2,0),d=end.subtract(start);
        int n=Math.min(64,(int)(d.length()*3)+1);
        for(int i=0;i<n;i++){
            var a=start.add(d.scale(i/(double)n));
            l.sendParticles(FlowerDust.dust(color,1.15f),a.x,a.y,a.z,1,.04,.04,.04,0);
        }
    }
    int time,age,ward,charge;
    Vec3 goal;
    Queen(EntityType<? extends Queen> type,Level l){
        super(type,l);
        bar=real()?new ServerBossEvent(java.util.UUID.randomUUID(),getDisplayName(),moon()?BossEvent.BossBarColor.BLUE:BossEvent.BossBarColor.PINK,BossEvent.BossBarOverlay.NOTCHED_10):null;
        if(bar!=null)bar.setVisible(false);setPersistenceRequired();xpReward=real()?120:0;
        setNoGravity(!plant());
    }
    boolean real(){return getType()==Court.queen||getType()==Court.moon;}
    boolean plant(){return getType()==Court.thorn;}
    boolean shield(){return entityData.get(WALL);}
    static AttributeSupplier stats(int hp,int armor){
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,hp).add(Attributes.ARMOR,armor)
            .add(Attributes.KNOCKBACK_RESISTANCE,.85).add(Attributes.FOLLOW_RANGE,42).build();
    }
    protected void defineSynchedData(SynchedEntityData.Builder b){super.defineSynchedData(b);b.define(WALL,false);b.define(HIDDEN,false);b.define(MOTION,0);b.define(MOON_COPY,false);}
    public AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}
    static final RawAnimation IDLE=RawAnimation.begin().thenLoop("bloom");
    static final RawAnimation GLIDE=RawAnimation.begin().thenLoop("glide");
    static final RawAnimation[] ACTIONS={IDLE,clip("pat"),clip("spin"),clip("wave"),clip("bow"),clip("cast"),clip("gaze"),clip("stretch"),clip("sway")};
    static RawAnimation clip(String name){return RawAnimation.begin().thenPlayAndHold(name);}
    public void registerControllers(AnimatableManager.ControllerRegistrar r){
        r.add(new AnimationController<Queen>("petals",2,s->s.setAndContinue(guard()?GLIDE:plant()?IDLE:ACTIONS[action()])));
    }
    public void startSeenByPlayer(ServerPlayer p){super.startSeenByPlayer(p);if(bar!=null)bar.addPlayer(p);}
    public void stopSeenByPlayer(ServerPlayer p){super.stopSeenByPlayer(p);if(bar!=null)bar.removePlayer(p);}
    public void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput t){
        super.addAdditionalSaveData(t);t.putInt("Cycle",time);t.putInt("AgeTicks",age);t.putInt("Ward",ward);
        if(friend!=null)t.store("Friend",net.minecraft.core.UUIDUtil.CODEC,friend);
        if(foe!=null)t.store("Foe",net.minecraft.core.UUIDUtil.CODEC,foe);
        t.putBoolean("Following",follow);t.putBoolean("FlowerForm",hidden());
        t.putInt("Trust",trust);t.putInt("GiftTicks",giftTicks);t.putLong("ShopDay",restockDay);
        if(offers!=null)t.store("CourtOffers",MerchantOffers.CODEC,offers);
        if(owner!=null)t.store("Summoner",net.minecraft.core.UUIDUtil.CODEC,owner);
    }
    public void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput t){
        super.readAdditionalSaveData(t);time=t.getIntOr("Cycle",0);age=t.getIntOr("AgeTicks",0);ward=t.getIntOr("Ward",0);
        if(t.read("Friend",net.minecraft.core.UUIDUtil.CODEC).isPresent())friend=t.read("Friend",net.minecraft.core.UUIDUtil.CODEC).orElseThrow();
        if(t.read("Foe",net.minecraft.core.UUIDUtil.CODEC).isPresent())foe=t.read("Foe",net.minecraft.core.UUIDUtil.CODEC).orElseThrow();
        if(bar!=null){bar.setVisible(foe!=null);if(foe==null){ward=0;entityData.set(WALL,false);}}
        follow=t.getBooleanOr("Following",false);trust=t.getIntOr("Trust",0);giftTicks=t.getIntOr("GiftTicks",0);
        restockDay=t.getLongOr("ShopDay",0L);
        offers=t.read("CourtOffers",MerchantOffers.CODEC).orElse(null);
        if(keeper())hide(t.getBooleanOr("FlowerForm",false));
        if(t.read("Summoner",net.minecraft.core.UUIDUtil.CODEC).isPresent())owner=t.read("Summoner",net.minecraft.core.UUIDUtil.CODEC).orElseThrow();entityData.set(WALL,ward>0);
    }
    public boolean hurtServer(net.minecraft.server.level.ServerLevel serverLevel,DamageSource s,float damage){
        if(s.getEntity() instanceof Queen attacker && !(attacker.keeper() && real() && foe!=null && foe.equals(attacker.owner)))return false;
        if(real()&&!level().isClientSide()&&foe==null&&!s.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)){
            if(!(s.getEntity() instanceof Player p)||p.isSpectator()||damage<=0)return false;
            if(level().getDifficulty()==Difficulty.PEACEFUL){CourtLife.msg(p,"peaceful");return false;}
            closeShop();foe=p.getUUID();bar.setVisible(true);time=0;act(CAST,22);
        }
        if(shield()&&!s.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)){
            if(level() instanceof ServerLevel l && tickCount%4==0)burst(l);
            return false;
        }
        return super.hurtServer(serverLevel,s,damage);
    }
    @Override public void remove(RemovalReason reason){
        closeShop();super.remove(reason);
    }
    public void die(DamageSource s){
        closeShop();
        super.die(s);
        if(isDeadOrDying()&&level() instanceof ServerLevel l){
            burst(l);
            if(real())for(var q:l.getEntitiesOfClass(Queen.class,getBoundingBox().inflate(64),q->getUUID().equals(q.owner)))q.discard();
        }
    }
    protected SoundEvent getHurtSound(DamageSource s){return plant()?SoundEvents.AZALEA_BREAK:SoundEvents.ALLAY_HURT;}
    protected SoundEvent getDeathSound(){return plant()?SoundEvents.FLOWERING_AZALEA_BREAK:SoundEvents.ALLAY_DEATH;}
    void burst(ServerLevel l){
        l.sendParticles(ParticleTypes.CHERRY_LEAVES,getX(),getY()+1,getZ(),24,.75,.9,.75,.03);
    }
    void summon(ServerLevel l,Player p,boolean flower){
        for(int i=0;i<(flower?4:2);i++){
            double a=2*Math.PI*i/(flower?4:2)+time*.05;
            var at=p.blockPosition().offset((int)Math.round(Math.cos(a)*(flower?3:5)),flower?3:1,(int)Math.round(Math.sin(a)*(flower?3:5)));
            if(!l.hasChunkAt(at))continue;
            if(flower){
                for(int j=0;j<7&&l.getBlockState(at.below()).isAir();j++)at=at.below();
                if(!l.getBlockState(at.below()).isFaceSturdy(l,at.below(),Direction.UP))continue;
            }
            var q=(flower?Court.thorn:Court.echo).create(l,net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);if(q==null)continue;
            if(!flower)q.entityData.set(MOON_COPY,moon());
            q.owner=getUUID();q.snapTo(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);
            if(l.getWorldBorder().isWithinBounds(q.getBoundingBox())&&l.noCollision(q)&&l.addFreshEntity(q))q.burst(l);
        }
    }
    void callGuard(ServerLevel l){
        for(int i:new int[]{-1,1}){
            var q=(moon()?Court.moonGuard:Court.sunGuard).create(l,net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);if(q==null)continue;
            q.owner=getUUID();q.snapTo(getX()+i*2,getY()+1.4,getZ(),0,0);
            if(l.noCollision(q)&&l.addFreshEntity(q))q.burst(l);
        }
    }
    protected void customServerAiStep(net.minecraft.server.level.ServerLevel serverLevel){
        var l=(ServerLevel)level();
        if(motionTicks>0&&--motionTicks==0)act(0,0);
        if(keeper()){CourtLife.companion(this,l);return;}
        Queen leader=this;
        if(!real()){
            if(++age>(plant()?320:guard()?240:200)||owner==null||!(l.getEntity(owner) instanceof Queen q)||!q.isAlive()||q.foe==null){
                burst(l);discard();return;
            }
            leader=q;
            if(getType()==Court.echo && lunarCopy()!=leader.moon())entityData.set(MOON_COPY,leader.moon());
        }
        if(real()){
            bar.setProgress(getHealth()/getMaxHealth());
            if(foe==null){
                setDeltaMovement(Vec3.ZERO);
                if(trader!=null&&(!trader.isAlive()||trader.level()!=l||distanceToSqr(trader)>64))closeShop();
                var near=trader==null?l.getNearestPlayer(this,7):trader;
                if(near!=null){look(near);if(tickCount%180==0)act(WAVE,36);}
                return;
            }
        }
        if(ward>0&&--ward==0)entityData.set(WALL,false);
        Player p=l.getPlayerByUUID(leader.foe);
        if(p==null||p.isSpectator()||!p.isAlive()||distanceToSqr(p)>42*42||l.getDifficulty()==Difficulty.PEACEFUL){
            setDeltaMovement(Vec3.ZERO);charge=0;
            if(real()&&++absent>=200){foe=null;absent=0;bar.setVisible(false);ward=0;entityData.set(WALL,false);}
            return;
        }
        absent=0;
        if(plant()&&distanceToSqr(p)>144)return;
        time++;
        lookAt(p,50,45);yBodyRot=getYRot();yHeadRot=yBodyRot;
        if(real()){
            switch(time%460){
                case 95 -> {callGuard(l);act(CAST,24);}
                case 45 -> {act(CAST,24);summon(l,p,true);playSound(SoundEvents.BONE_MEAL_USE,2,.75f);}
                case 160 -> {ward=80;entityData.set(WALL,true);burst(l);playSound(SoundEvents.AMETHYST_BLOCK_CHIME,3,.6f);}
                case 285 -> {act(SPIN,42);summon(l,p,false);playSound(SoundEvents.ALLAY_AMBIENT_WITH_ITEM,2,1.3f);}
            }
        }
        if(!plant()){
            double a=time*.028+getId()*2.4;
            double radius=real()?4.5:guard()?3:6;
            Vec3 dest=p.position().add(Math.cos(a)*radius,.55+.55*Math.sin(a*2),Math.sin(a)*radius);
            Vec3 v=dest.subtract(position());
            setDeltaMovement(v.normalize().scale(Math.min(.25,v.length()*.13)).add(0,horizontalCollision?.18:0,0));
        }else setDeltaMovement(0,-.08,0);
        if(shield()){charge=0;return;}
        int delay=plant()?58:real()?50:78;
        if(time%delay==delay-14 && hasLineOfSight(p)){
            if(real())act(CAST,24);goal=p.position().add(0,.8,0);charge=14;
        }
        if(charge>0&&goal!=null){
            if(moon()&&real()&&charge%3==0)for(int j=0;j<12;j++){
                double angle=Math.PI*j/6;
                l.sendParticles(ParticleTypes.END_ROD,goal.x+Math.cos(angle)*1.75,goal.y-.65,goal.z+Math.sin(angle)*1.75,1,0,0,0,0);
            }
            Vec3 from=position().add(0,plant()?1:2.1,0);
            if(--charge>0){
                l.sendParticles(FlowerDust.dust(moon()?0x9fe5ff:0xffcd48,1),goal.x,goal.y,goal.z,3,.24,.25,.24,.01);
                return;
            }
            Vec3 delta=goal.subtract(from);
            var hit=l.clip(new net.minecraft.world.level.ClipContext(from,goal,net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,this));
            double length=from.distanceTo(hit.getLocation());
            for(double d=0;d<length;d+=.42){
                Vec3 at=from.add(delta.normalize().scale(d));
                l.sendParticles(FlowerDust.dust(plant()?0x7be64e:moon()?0xa687ff:0xffae35,1.2f),at.x,at.y,at.z,1,.04,.04,.04,0);
            }
            if(hit.getType()==HitResult.Type.MISS&&p.getBoundingBox().inflate(moon()&&real()?1.45:.55).contains(goal)&&hasLineOfSight(p))
            {
                if(p.hurtServer((net.minecraft.server.level.ServerLevel)level(),damageSources().mobAttack(this),plant()?5:real()?10:4)&&moon())
                    p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,35,0));
            }
            if(moon()&&real())for(int i=0;i<20;i++)l.sendParticles(ParticleTypes.END_ROD,goal.x,goal.y+i*.35,goal.z,2,.11,.08,.11,.01);
            playSound(SoundEvents.AMETHYST_BLOCK_HIT,1,1.4f);
        }
    }
    public void travel(Vec3 input){if(!level().isClientSide())move(MoverType.SELF,getDeltaMovement());}
}