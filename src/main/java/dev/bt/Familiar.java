package dev.bt;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import velrondevs.botania.common.item.ManaTabletItem;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.Vec3;
import velrondevs.botania.api.BotaniaCapabilities;
import velrondevs.botania.api.mana.ManaPool;
import static dev.bt.Spirits.*;

final class Familiar extends TamableAnimal implements CreatureMotion {
    private final Motion motion=new Motion(this);
    public Motion motion(){return motion;}
    public void handleEntityEvent(byte id){
        if(!motion.receive(this,id)) super.handleEntityEvent(id);
    }
    static final EntityDataAccessor<Integer> SKIN=SynchedEntityData.defineId(Familiar.class,EntityDataSerializers.INT);
    final Spirits kind;
    int mana, shed=24000;
    @Override protected void dropCustomDeathLoot(ServerLevel level,DamageSource cause,boolean hitByPlayer){
        super.dropCustomDeathLoot(level,cause,hitByPlayer);
        if(kind==STAG && !isBaby() && level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT))
            spawnAtLocation(ANTLER.get());
    }
    Vec3 perch,anchor;
    void energy(int n){
        mana=Math.clamp(n,0,10000);
        entityData.set(SKIN,SpiritRules.skin(mana));
    }
    void report(Player p,String key){
        p.displayClientMessage(Component.translatable(key,mana),true);
    }
    Familiar(EntityType<? extends Familiar> t,Level l,Spirits f){
        super(t,l);kind=f;
        if(f==STAG){
            goalSelector.addGoal(0,new FloatGoal(this));
            goalSelector.addGoal(1,new PanicGoal(this,1.3));
            goalSelector.addGoal(3,new WaterAvoidingRandomStrollGoal(this,.85));
            goalSelector.addGoal(4,new LookAtPlayerGoal(this,Player.class,8));
        }else{
            setNoGravity(true);
            if(f==FAIRY)entityData.set(SKIN,random.nextInt(16));
        }
    }
    protected void defineSynchedData(SynchedEntityData.Builder b){super.defineSynchedData(b);b.define(SKIN,0);}
    public AgeableMob getBreedOffspring(ServerLevel l,AgeableMob other){return null;}
    public boolean isFood(ItemStack i){return false;}
    public boolean causeFallDamage(float d,float mult,DamageSource source){return kind==STAG&&super.causeFallDamage(d,mult,source);}
    public void addAdditionalSaveData(CompoundTag t){
        super.addAdditionalSaveData(t);t.putInt("Variant",entityData.get(SKIN));t.putInt("Energy",mana);t.putInt("Shed",shed);
        if(anchor!=null){
            t.putDouble("OrbitX",anchor.x);t.putDouble("OrbitY",anchor.y);t.putDouble("OrbitZ",anchor.z);
        }
    }
    public void readAdditionalSaveData(CompoundTag t){
        super.readAdditionalSaveData(t);mana=Math.clamp(t.getInt("Energy"),0,10000);
        if(t.contains("Shed"))shed=Math.clamp(t.getInt("Shed"),1,24000);
        if(kind==DRAKE)energy(mana);
        if(kind!=STAG){
            if(t.contains("OrbitX"))anchor=new Vec3(t.getDouble("OrbitX"),t.getDouble("OrbitY"),t.getDouble("OrbitZ"));
            else if(isOrderedToSit())anchor=position();
            setOrderedToSit(false);setInSittingPose(false);setNoGravity(true);
        }
        if(kind==FAIRY&&t.contains("Variant"))entityData.set(SKIN,Math.clamp(t.getInt("Variant"),0,kind==FAIRY?15:3));
    }
    public LivingEntity getControllingPassenger(){
        return kind==STAG&&getFirstPassenger() instanceof Player p?p:null;
    }
    protected Vec3 getPassengerAttachmentPoint(Entity passenger,EntityDimensions dimensions,float scale){
        return new Vec3(0,1.26*scale,0);
    }
    protected void tickRidden(Player p,Vec3 v){
        super.tickRidden(p,v);setRot(p.getYRot(),p.getXRot()*.4f);
        yRotO=getYRot();yBodyRot=getYRot();yHeadRot=yBodyRot;
    }
    protected Vec3 getRiddenInput(Player p,Vec3 v){return new Vec3(p.xxa*.5,0,p.zza<0?p.zza*.35:p.zza);}
    protected float getRiddenSpeed(Player p){return .34f;}
    public InteractionResult mobInteract(Player p,InteractionHand hand){
        var stack=p.getItemInHand(hand);
        var key=BuiltInRegistries.ITEM.getKey(stack.getItem());
        if(kind==STAG && stack.isEmpty()&&!isVehicle()){
            if(!level().isClientSide){getNavigation().stop();p.startRiding(this);cue(2);voice("power",.5f);}
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if(kind==DRAKE&&isOwnedBy(p)&&stack.getItem() instanceof ManaTabletItem){
            if(!level().isClientSide){
                var item=stack.getCapability(BotaniaCapabilities.MANA_ITEM);
                if(item==null||item.isNoExport()||!item.canExportManaToItem(new ItemStack(Bridge.ESSENCE.get()))){
                    report(p,"bt.pet.unavailable");
                }else if(mana>=10000)report(p,"bt.pet.full");
                else{
                    int moved=SpiritRules.draw(mana,item::getMana,item::addMana);
                    if(moved>0){
                        energy(mana+moved); cue(2);voice("power",.5f);
                        p.getInventory().setChanged();
                        ((ServerLevel)level()).sendParticles(ParticleTypes.END_ROD,getX(),getY()+.5,getZ(),10,.22,.15,.22,.03);
                    }
                    report(p,moved>0?"bt.pet.energy":"bt.pet.empty");
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if(kind!=STAG&&isOwnedBy(p)&&hand==InteractionHand.MAIN_HAND&&stack.isEmpty()){
            if(!p.isShiftKeyDown()&&kind==DRAKE&&p.getOffhandItem().getItem() instanceof ManaTabletItem)
                return InteractionResult.PASS;
            if(!level().isClientSide){
                if(p.isShiftKeyDown()){
                    anchor=anchor==null?position():null;perch=null;setTarget(null);
                    report(p,anchor==null?"bt.pet.follow":"bt.pet.orbit");
                }else {cue(3);voice("ambient",.45f);report(p,kind==DRAKE?"bt.pet.energy":anchor==null?"bt.pet.follow":"bt.pet.orbit");}
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if(key.getNamespace().equals("botania")&&(!isTame()||isOwnedBy(p))){
            int dye=-1;
            for(var c:DyeColor.values())if(key.getPath().equals(c.getName()+"_petal"))dye=c.getId();
            if(kind==FAIRY&&dye>=0||kind==DRAKE&&key.getPath().equals("mana_diamond")&&!isTame()){
                if(!level().isClientSide){
                    if(!p.isCreative())stack.shrink(1);
                    if(!isTame()){tame(p);if(kind==DRAKE)energy(Math.max(mana,2000));}
                    if(kind==FAIRY)entityData.set(SKIN,dye);
                    cue(2);voice("power",.5f); level().broadcastEntityEvent(this,(byte)7);
                }
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
        }
        return super.mobInteract(p,hand);
    }
    void feed(ServerLevel l){
        var pool=isTame()?Fauna.pool(l,blockPosition(),5,false):null;
        if(pool!=null&&isTame()&&mana<10000&&l.getBlockEntity(pool) instanceof ManaPool tank
            &&(!(tank instanceof Machines m)||m.disabledUntil<=l.getGameTime())){
            int before=tank.getCurrentMana(),take=Math.min(250,Math.min(before,10000-mana));
            tank.receiveMana(-take); if(before>tank.getCurrentMana()){cue(2);voice("power",.38f);}mana+=Math.clamp(before-tank.getCurrentMana(),0,take);
            l.getBlockEntity(pool).setChanged();
        }
        if(mana>0 && isTame())mana--;
        if(getHealth()<getMaxHealth()&&mana>=40){heal(1);mana-=40;}
        if(getOwner() instanceof ServerPlayer p&&distanceToSqr(p)<64&&mana>100){
            var inv=p.getInventory();
            for(int i=0;i<inv.getContainerSize();i++){
                var stack=inv.getItem(i);
                if(stack.isEmpty()||stack.getItem() instanceof ManaTabletItem)continue;
                var item=stack.getCapability(BotaniaCapabilities.MANA_ITEM);
                if(item==null||!item.canReceiveManaFromItem(new ItemStack(Bridge.ESSENCE.get())))continue;
                int before=item.getMana(),send=SpiritRules.charge(mana,before,item.getMaxMana());
                if(send<=0)continue;
                item.addMana(send);mana-=Math.clamp(item.getMana()-before,0,send);
                inv.setChanged();break;
            }
        }
        entityData.set(SKIN,SpiritRules.skin(mana));
    }
    @Override public void tick(){
        super.tick();
        if(kind==STAG||isPassenger()||!isAlive())return;
        // The default body control treats small horizontal displacements as standing still.
        // On the client getYRot() already interpolates the server flight heading.
        yBodyRot=getYRot();
        if(!level().isClientSide){
            float look=SpiritRules.steering(yBodyRot,flightLook,25);
            setYHeadRot(SpiritRules.steering(yHeadRotO,look,32));
        }
    }
    private float flightLook;
    private Vec3 wildHome, destination;
    private int changeAt, restUntil, interestAt;
    private boolean clearFlight(ServerLevel l,Vec3 target){
        var delta=target.subtract(position());
        int steps=Math.max(1,(int)Math.ceil(delta.length()*2));
        for(int i=1;i<=steps;i++){
            var shift=delta.scale((double)i/steps);
            var box=getBoundingBox().move(shift);
            if(!l.hasChunksAt(net.minecraft.core.BlockPos.containing(box.minX,box.minY,box.minZ),
                    net.minecraft.core.BlockPos.containing(box.maxX,box.maxY,box.maxZ))||
                    !l.getWorldBorder().isWithinBounds(box)||!l.noCollision(this,box)||l.containsAnyLiquid(box))return false;
        }
        return true;
    }
    private Vec3 interest(ServerLevel l){
        if(tickCount<interestAt)return null;
        interestAt=tickCount+140+random.nextInt(160);
        if(kind==DRAKE){
            var pool=Fauna.pool(l,blockPosition(),9,false);
            if(pool!=null)return pool.getCenter().add(0,1.1,0);
        }else{
            int n=0;
            Vec3 pick=null;
            for(var q:net.minecraft.core.BlockPos.withinManhattan(blockPosition(),5,3,5)){
                if(!l.hasChunkAt(q))continue;
                var state=l.getBlockState(q);
                if((state.is(net.minecraft.tags.BlockTags.FLOWERS)||state.getBlock() instanceof ManaBloom.Plant||
                    state.getBlock() instanceof Bridge.Bloom) && random.nextInt(++n)==0)
                    pick=q.getCenter().add(0,.52,0);
            }
            return pick;
        }
        return null;
    }
    private Vec3 explore(ServerLevel l){
        if(wildHome==null||position().distanceToSqr(wildHome)>1024)wildHome=position();
        if(destination!=null && tickCount<changeAt && !horizontalCollision && !verticalCollision){
            if(tickCount<restUntil)return destination;
            if(restUntil==0 && destination.distanceToSqr(position())<.35){
                cue(3);restUntil=tickCount+12+random.nextInt(26);
                return destination;
            }
            if(restUntil==0 && (tickCount%8!=0||clearFlight(l,destination)))return destination;
        }
        restUntil=0;
        changeAt=tickCount+100;
        Vec3 point=interest(l);
        if(point!=null && point.distanceToSqr(position())>2 && point.distanceToSqr(wildHome)<324 && clearFlight(l,point))
            return destination=point;
        for(int i=0;i<14;i++){
            double angle=random.nextDouble()*Math.PI*2;
            double radius=i<8?(kind==FAIRY?2.5:4)+random.nextDouble()*(kind==FAIRY?4:6):1.6;
            Vec3 target=position().add(radius*Math.cos(angle),random.nextDouble()*3-1.5,radius*Math.sin(angle));
            if(i<8){
                var q=net.minecraft.core.BlockPos.containing(target);
                if(!l.hasChunkAt(q))continue;
                for(int dy=2;dy>=-6;dy--){
                    var ground=q.offset(0,dy,0);
                    if(!l.getBlockState(ground).isSolidRender(l,ground))continue;
                    if(i==0 && random.nextInt(4)==0){
                        var spot=new Vec3(target.x,ground.getY()+1.01,target.z);
                        if(clearFlight(l,spot))return destination=spot;
                    }
                    target=new Vec3(target.x,ground.getY()+1.35+random.nextDouble()*(kind==FAIRY?1.6:3.8),target.z);
                    break;
                }
            }
            if(target.distanceToSqr(wildHome)>324 && target.distanceToSqr(wildHome)>=position().distanceToSqr(wildHome))continue;
            if(clearFlight(l,target))return destination=target;
        }
        changeAt=tickCount+12;
        return destination=position();
    }
    protected void customServerAiStep(){
        super.customServerAiStep();
        var l=(ServerLevel)level();
        if(kind==STAG){
            if(--shed<=0){
                shed=24000;
                if(l.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT))spawnAtLocation(ANTLER.get());
            }
            return;
        }
        if(kind==DRAKE&&tickCount%20==0)feed(l);

        var owner=getOwner();
        Vec3 aim=null;
        if(!isTame()){
            aim=explore(l);
        }else if(anchor!=null){
            double angle=tickCount*.044+getId();
            aim=anchor;
            for(double radius:new double[]{2.3,1.4,.65}){
                var candidate=anchor.add(radius*Math.cos(angle),.15+.18*Math.sin(angle*2),radius*Math.sin(angle));
                if(l.noCollision(this,getBoundingBox().move(candidate.subtract(position())))){
                    aim=candidate;break;
                }
            }
        }else if(owner!=null&&owner.isAlive()){
            if(distanceToSqr(owner)>256)tryToTeleportToOwner();
            aim=owner.position().add(1.45*Math.cos(tickCount*.036),1.35,1.45*Math.sin(tickCount*.036));
            if(kind==DRAKE&&mana>=25){
                if(tickCount%10==0)setTarget(l.getEntitiesOfClass(Monster.class,owner.getBoundingBox().inflate(9),
                    m->m.isAlive()&&m.getTarget()==owner&&hasLineOfSight(m)).stream()
                    .min(java.util.Comparator.comparingDouble(m->m.distanceToSqr(owner))).orElse(null));
                var m=getTarget();
                if(m!=null&&m.isAlive()&&m.distanceToSqr(owner)<100){
                    aim=m.getEyePosition();
                    if(distanceToSqr(aim)<4&&tickCount%20==0&&hasLineOfSight(m)&&doHurtTarget(m)){cue(1);voice("strike",.63f);energy(mana-25);}
                }
            }
        }else{
            if(perch==null)perch=position().add(0,1,0);
            aim=perch.add(1.6*Math.cos(tickCount*.038),0,1.6*Math.sin(tickCount*.038));
        }
        var dir=aim.add(0,.15*Math.sin(tickCount*.12),0).subtract(position());
        setDeltaMovement(getDeltaMovement().scale(.45).add(dir.normalize().scale(Math.min(isTame()?.27:kind==FAIRY?.104:.155,dir.length()*.15))));
        var velocity=getDeltaMovement();
        float course=SpiritRules.heading(velocity.x,velocity.z,getYRot());
        setYRot(SpiritRules.steering(getYRot(),course,30));
        yBodyRot=getYRot();
        flightLook=SpiritRules.heading(dir.x,dir.z,course);
        float tilt=(float)Math.toDegrees(Math.atan2(-velocity.y,Math.max(.06,velocity.horizontalDistance())));
        setXRot(SpiritRules.steering(getXRot(),Math.clamp(tilt,-28f,28f),6));
        getLookControl().setLookAt(getX()+dir.x,getEyeY()+dir.y,getZ()+dir.z,32,28);
        if(tickCount%14==0)l.sendParticles(kind==FAIRY?ParticleTypes.CHERRY_LEAVES:ParticleTypes.END_ROD,getX(),getY()+.25,getZ(),1,.12,.08,.12,.01);
    }

    private int nextVoice;
    private net.minecraft.sounds.SoundEvent voiceOf(String action){
        return CreatureSounds.sound(kind.id,action);
    }
    private void voice(String action,float gain){
        if(level().isClientSide || tickCount<nextVoice && !action.equals("strike") && !action.equals("disable"))return;
        nextVoice=tickCount+34;
        playSound(voiceOf(action),gain,.97f+random.nextFloat()*.06f);
    }
    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound(){
        return tickCount<nextVoice || hurtTime>0 ? null:voiceOf("ambient");
    }
    @Override public int getAmbientSoundInterval(){return 215;}
    @Override protected float getSoundVolume(){return .44f;}
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source){return voiceOf("hurt");}
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound(){return voiceOf("death");}
}
