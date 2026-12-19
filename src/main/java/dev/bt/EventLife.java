package dev.bt;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.*;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.common.NeoForge;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import static dev.bt.Phenomenon.*;

@EventBusSubscriber(modid=Bridge.ID)
public final class EventLife {
    static final String MARK=Bridge.ID+":visitor_epoch";
    static boolean cultist(Entity e){
        if(!(e instanceof Mob))return false;
        var id=BuiltInRegistries.ENTITY_TYPE.getKey(e.getType());
        return id.getNamespace().equals("thaumaturge")&&id.getPath().startsWith("cultist_")&&!id.getPath().contains("portal");
    }
    @SubscribeEvent public static void damage(LivingIncomingDamageEvent e){
        if(e.getEntity().level() instanceof ServerLevel l&&l.dimension()==Level.OVERWORLD&&
           (cultist(e.getSource().getEntity())||cultist(e.getEntity()))&&WorldEvents.current(l)==CRIMSON_ECLIPSE){
            if(cultist(e.getSource().getEntity()))e.setAmount(e.getAmount()*1.3f);
            if(cultist(e.getEntity()))e.setAmount(e.getAmount()*.8f);
        }
    }
    @SubscribeEvent public static void loaded(EntityJoinLevelEvent event){
        if(!(event.getLevel() instanceof ServerLevel l)||!(event.getEntity() instanceof Mob m))return;
        var tag=m.getPersistentData();
        if(tag.contains(MARK)&&(l.dimension()!=Level.OVERWORLD||!WorldEvents.belongs(l,tag.getLongOr(MARK,0L)))){
            event.setCanceled(true);m.discard();
        }
    }
    static void release(ServerLevel l,long epoch){
        var leaving=new ArrayList<Mob>();
        for(var e:l.getAllEntities())if(e instanceof Mob m&&m.getPersistentData().getLongOr(MARK,0L)==epoch&&m.getPersistentData().contains(MARK))leaving.add(m);
        for(var m:leaving){
            l.sendParticles(ParticleTypes.REVERSE_PORTAL,m.getX(),m.getEyeY(),m.getZ(),16,.4,.6,.4,.04);
            m.discard();
        }
    }
    static void pulse(ServerLevel l,ServerPlayer p,Phenomenon k,long epoch,long now,boolean wave,Set<Long> chunks){
        var pos=p.blockPosition();
        boolean outside=l.canSeeSky(pos.above());
        if(k==ASTRAL_AURORA){
            if(now%100==0)for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++){
                var q=pos.offset(16*dx,0,16*dz);
                if(l.hasChunkAt(q)&&chunks.add(ChunkPos.pack(q.getX()>>4,q.getZ()>>4))&&AuraHelper.canAcceptVis(l,q,1))AuraHelper.addVis(l,q,1);
            }
            if(outside){
                double t=now*.025;
                for(int i=-8;i<=8;i++){
                    double a=i*.18+t*.12;
                    l.sendParticles(FlowerDust.dust(i%3==0?0xab9aff:0x55ffdc,1.65f),
                        p.getX()+16*Math.cos(a),p.getY()+14+3*Math.sin(t+i*.42),p.getZ()+16*Math.sin(a),3,.4,1.2,.4,.005);
                }
            }
        }else if(k==MAGIC_SPRING){
            spring(l,pos,now);
        }else if(k==FLOWER_MOON){
            if(outside)l.sendParticles(ParticleTypes.CHERRY_LEAVES,p.getX(),p.getY()+5,p.getZ(),6,5,1.4,5,.02);
        }else if(k==CRIMSON_ECLIPSE||k==VOID_RIFT){
            if(outside)l.sendParticles(k==VOID_RIFT?ParticleTypes.REVERSE_PORTAL:ParticleTypes.CRIMSON_SPORE,
                p.getX(),p.getY()+2,p.getZ(),12,4,2,4,.02);
            if(k==CRIMSON_ECLIPSE&&now%20==0)for(var m:l.getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(40),EventLife::cultist))
                l.sendParticles(FlowerDust.dust(0xff3048,1f),m.getX(),m.getEyeY(),m.getZ(),4,.35,.3,.35,.01);
            if(wave&&l.getDifficulty()!=Difficulty.PEACEFUL&&l.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.SPAWN_MOBS))
                invade(l,p,k,epoch);
        }
    }
    static final Grove[] TREES=Grove.values();
    static void spring(ServerLevel l,BlockPos pos,long now){
        // Visit one strip per pulse, up to 2,048 block reads, without loading terrain.
        int offset=(int)((now/10)%8)*4-16;
        var q=new BlockPos.MutableBlockPos();
        int petals=0;
        for(int x=offset;x<offset+4;x++)for(int z=-16;z<16;z++){
            q.set(pos.getX()+x,pos.getY(),pos.getZ()+z);
            if(!l.hasChunkAt(q))continue;
            for(int y=13;y>=-2;y--){
                q.setY(pos.getY()+y);
                var state=l.getBlockState(q);
                if(state.isAir())continue;
                for(var tree:TREES)if(state.is(tree.leaves.get())){
                    if(l.getRandom().nextInt(4)!=0)break;
                    l.sendParticles(ParticleTypes.CHERRY_LEAVES,q.getX()+.5,q.getY()+.2,q.getZ()+.5,4,.65,.6,.65,.015);
                    l.sendParticles(FlowerDust.dust(0xffb6db,1.2f),q.getX()+.5,q.getY()+1,q.getZ()+.5,4,.5,.25,.5,0);
                    if(petals==0&&l.getRandom().nextInt(40)==0)Spirits.FAIRY.spawn(l,q.below(3));
                    if(++petals>=8)return;
                    break;
                }
            }
        }
    }
    static void invade(ServerLevel l,ServerPlayer p,Phenomenon k,long epoch){
        if(l.getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(56),m->m.getPersistentData().contains(MARK)).size()>=3)return;
        int n=l.getRandom().nextInt(100);
        EntityType<?> type;
        if(k==CRIMSON_ECLIPSE){
            String path=n<10?"ranger_captain":n<30?"cleric":n<60?"ranger":"knight";
            type=BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.fromNamespaceAndPath("thaumaturge","cultist_"+path)).orElse(null);
        }else type=n<10?Spirits.EYE.type.get():n<25?Fauna.VOID.type.get():n<55?EntityType.ENDERMITE:EntityType.ENDERMAN;
        if(type==null||!(type.create(l,net.minecraft.world.entity.EntitySpawnReason.TRIGGERED) instanceof Mob m))return;
        for(int i=0;i<16;i++){
            double a=l.getRandom().nextDouble()*Math.PI*2;
            int r=20+l.getRandom().nextInt(13);
            var col=p.blockPosition().offset((int)(r*Math.cos(a)),0,(int)(r*Math.sin(a)));
            if(!l.hasChunkAt(col))continue;
            var at=l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,col);
            if(Math.abs(at.getY()-p.getY())>14||!l.getWorldBorder().isWithinBounds(at)||!l.canSeeSky(at)
                ||!l.getBlockState(at.below()).isFaceSturdy(l,at.below(),Direction.UP)
                ||l.hasNearbyAlivePlayer(at.getX()+.5,at.getY(),at.getZ()+.5,16))continue;
            m.snapTo(at.getX()+.5,at.getY(),at.getZ()+.5,l.getRandom().nextFloat()*360,0);
            if(!l.noCollision(m)||l.containsAnyLiquid(m.getBoundingBox())||!m.checkSpawnObstruction(l))continue;
            net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(m,l,l.getCurrentDifficultyAt(at),net.minecraft.world.entity.EntitySpawnReason.NATURAL,null);
            m.getPersistentData().putLong(MARK,epoch);
            if(!m.isSpawnCancelled()&&l.addFreshEntity(m))
                l.sendParticles(k==VOID_RIFT?ParticleTypes.PORTAL:ParticleTypes.FLAME,m.getX(),m.getY()+1,m.getZ(),32,.4,.75,.4,.04);
            return;
        }
    }
}
