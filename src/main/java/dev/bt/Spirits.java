package dev.bt;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.*;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;

enum Spirits {
    FAIRY("flower_fairy",10,.45f,.68f,0x71b760,0xff85bf),
    STAG("astral_deer",36,1.15f,1.92f,0x252253,0x88ecff),
    DRAKE("mana_dragon",26,.8f,.86f,0x125877,0x66ffd9),
    MITE("flux_parasite",24,1.1f,.68f,0x392340,0xcf53ff),
    EYE("void_watcher",52,.95f,1.55f,0x151327,0xe18fff);
    final String id;
    final int hp,base,spot;
    final float w,h;
    DeferredHolder<EntityType<?>,? extends EntityType<? extends Mob>> type;
    Spirits(String id,int hp,float w,float h,int base,int spot){
        this.id=id;this.hp=hp;this.w=w;this.h=h;this.base=base;this.spot=spot;
    }
    boolean hostile(){return this==MITE||this==EYE;}
    static final Holder<MobEffect> LOCK=Fauna.EFFECTS.register("vis_lock",()->new MobEffect(MobEffectCategory.HARMFUL,0x8c56d5){});
    static final net.neoforged.neoforge.registries.DeferredItem<Item> ANTLER=Bridge.ITEMS.registerSimpleItem("astral_antler"),
        FLUX=Bridge.ITEMS.registerSimpleItem("concentrated_flux"), ORB=Bridge.ITEMS.registerSimpleItem("void_eye");
    static void register(IEventBus bus){
        for(var f:values()){
            f.type=Fauna.TYPES.register(f.id,()->(f.hostile()?EntityType.Builder.<Menace>of((type,l)->new Menace(type,l,f),MobCategory.MONSTER):EntityType.Builder.<Familiar>of((type,l)->new Familiar(type,l,f),MobCategory.CREATURE)).sized(f.w,f.h).clientTrackingRange(9).build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE,net.minecraft.resources.Identifier.fromNamespaceAndPath(Bridge.ID,f.id))));
            Bridge.ITEMS.registerItem(f.id+"_spawn_egg",pr->new net.minecraft.world.item.SpawnEggItem(pr.spawnEgg(f.type.get())));
        }
        bus.addListener(Spirits::attributes);
        NeoForge.EVENT_BUS.addListener(Spirits::attempt);
        NeoForge.EVENT_BUS.addListener(VisLock::tick);
    }
    static void attributes(EntityAttributeCreationEvent e){
        for(var f:values())e.put(f.type.get(),Mob.createMobAttributes().add(Attributes.MAX_HEALTH,f.hp)
            .add(Attributes.MOVEMENT_SPEED,f==STAG?.31:.28).add(Attributes.FLYING_SPEED,.36)
            .add(Attributes.FOLLOW_RANGE,24).add(Attributes.ATTACK_DAMAGE,f==EYE?6:4)
            .add(Attributes.STEP_HEIGHT,f==STAG?1.1:.6).build());
    }
    static void attempt(PlayerTickEvent.Post event){
        if(!(event.getEntity() instanceof ServerPlayer p)||p.isSpectator()||!p.isAlive())return;
        var l=p.level();
        if((l.getGameTime()+p.getId())%1200!=600||!l.getGameRules().get(GameRules.SPAWN_MOBS))return;
        int n=l.getRandom().nextInt(1000);
        var at=p.blockPosition();
        if(n<50&&MagicRules.night(l.getOverworldClockTime())&&l.dimension()==Level.OVERWORLD){
            var q=Fauna.willow(l,at);if(q!=null)STAG.spawn(l,q);
        }else if(n>=50&&n<80){
            var q=Fauna.pool(l,at,24,true);if(q!=null)DRAKE.spawn(l,q);
        }else if(!p.isCreative()&&l.getDifficulty()!=Difficulty.PEACEFUL){
            if(n>=80&&n<100&&AuraHelper.getFlux(l,at)>=80)MITE.spawn(l,at);
            if(n>=100&&n<115&&l.dimension()==Level.END)EYE.spawn(l,at);
        }
    }
    void spawn(ServerLevel l,BlockPos origin){
        if(!l.getGameRules().get(GameRules.SPAWN_MOBS)
            ||!l.getEntitiesOfClass(Mob.class,new AABB(origin).inflate(hostile()?64:32),m->m.getType()==type.get()).isEmpty())return;
        for(int i=0;i<14;i++){
            double a=l.getRandom().nextDouble()*6.283185;
            int r=hostile()?17+l.getRandom().nextInt(9):2+l.getRandom().nextInt(5);
            var col=origin.offset((int)Math.round(r*Math.sin(a)),0,(int)Math.round(r*Math.cos(a)));
            if(!l.hasChunkAt(col)||!l.getWorldBorder().isWithinBounds(col))continue;
            for(int y=4;y>=-4;y--){
                var q=col.above(y);
                if(!l.isEmptyBlock(q)||!l.getBlockState(q.below()).isFaceSturdy(l,q.below(),Direction.UP))continue;
                if(this==MITE&&AuraHelper.getFlux(l,q)<80)continue;
                if(l.hasNearbyAlivePlayer(q.getX()+.5,q.getY(),q.getZ()+.5,hostile()?16:1))continue;
                var m=type.get().create(l,net.minecraft.world.entity.EntitySpawnReason.EVENT);if(m==null)return;
                m.snapTo(q.getX()+.5,q.getY(),q.getZ()+.5,l.getRandom().nextFloat()*360,0);
                if(!l.noCollision(m)||l.containsAnyLiquid(m.getBoundingBox())||!m.checkSpawnObstruction(l))continue;
                net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(m,l,l.getCurrentDifficultyAt(q),EntitySpawnReason.NATURAL,null);
                if(!m.isSpawnCancelled())l.addFreshEntity(m);
                return;
            }
        }
    }
    static void garden(ServerLevel l,BlockPos p){
        if(l.getRandom().nextInt(100)!=0||!l.hasNearbyAlivePlayer(p.getX(),p.getY(),p.getZ(),32))return;
        if(Greenhouse.multiplier(l,p,p)>1)FAIRY.spawn(l,p);
    }
    static boolean blessing(Level l,BlockPos p){
        return !l.getEntitiesOfClass(Familiar.class,new AABB(p).inflate(6),m->m.kind==FAIRY&&m.isTame()&&m.isAlive()).isEmpty();
    }
}
