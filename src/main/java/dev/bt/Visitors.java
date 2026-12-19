package dev.bt;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.level.*;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

final class Visitors {
    private static final Map<ServerLevel,Set<UUID>> sleepers=new WeakHashMap<>();
    private static final Map<ServerLevel,Queue<ChunkPos>> islands=new WeakHashMap<>();
    static boolean dreamRoll(int roll){return roll<14;}
    static void morning(SleepFinishedTimeEvent e){
        if(!(e.getLevel() instanceof ServerLevel l)||l.dimension()!=Level.OVERWORLD||e.isCanceled())return;
        for(var player:l.players())if(player.isSleepingLongEnough() && !player.isSpectator())
            sleepers.computeIfAbsent(l,x->new HashSet<>()).add(player.getUUID());
    }
    static void endChunk(ChunkEvent.Load e){
        if(!e.isNewChunk()||!(e.getLevel() instanceof ServerLevel l)||l.dimension()!=Level.END)return;
        synchronized(islands){islands.computeIfAbsent(l,x->new ArrayDeque<>()).add(e.getChunk().getPos());}
    }
    static void afterTick(LevelTickEvent.Post e){
        if(!(e.getLevel() instanceof ServerLevel l))return;
        boolean allowed=l.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.SPAWN_MOBS);
        if(allowed && l.getGameTime()%1200==0 && (l.dimension()==Level.OVERWORLD||l.dimension()==Level.NETHER))wander(l);
        if(l.dimension()==Level.OVERWORLD){
            var night=sleepers.remove(l);
            if(!allowed||night==null)return;
            for(var id:night){
                var p=l.getPlayerByUUID(id);
                if(p==null||p.isSleeping()||!p.isAlive()||p.isSpectator()||!dreamRoll(l.getRandom().nextInt(100)))continue;
                var h=Herald.Kind.DREAM.type.get().create(l,net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
                if(h==null)continue;
                for(var at:BlockPos.withinManhattan(p.blockPosition().above(),4,2,4)){
                    if(at.distSqr(p.blockPosition())<3||!l.hasChunkAt(at))continue;
                    if(spawn(l,h,at))break;
                }
            }
        }else if(l.dimension()==Level.END){
            for(int i=0;i<8;i++){
                ChunkPos cp;
                synchronized(islands){
                    var q=islands.get(l);
                    if(q==null||(cp=q.poll())==null)return;
                }
                if(!allowed||l.getRandom().nextInt(100)!=0||l.getChunkSource().getChunkNow(cp.x(),cp.z())==null)continue;
                var h=Herald.Kind.TWILIGHT.type.get().create(l,net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
                if(h==null)continue;
                for(int j=0;j<6;j++){
                    int x=cp.getMinBlockX()+1+l.getRandom().nextInt(14),z=cp.getMinBlockZ()+1+l.getRandom().nextInt(14);
                    int y=l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z);
                    var pos=new BlockPos(x,y,z);
                    if(y>l.getMinY()&&l.getBlockState(pos.below()).is(Blocks.END_STONE)&&spawn(l,h,pos.above()))break;
                }
            }
        }
    }
    static boolean visitRoll(boolean nether,int roll){return roll<(nether?6:3);}
    private static boolean keep(ServerLevel l,BlockPos p){
        var sm=l.structureManager();
        return sm.getStructureWithPieceAt(p,key->key.is(net.minecraft.world.level.levelgen.structure.BuiltinStructures.FORTRESS)).isValid()
            || sm.getStructureWithPieceAt(p,key->key.is(net.minecraft.world.level.levelgen.structure.BuiltinStructures.BASTION_REMNANT)).isValid();
    }
    private static void wander(ServerLevel l){
        boolean nether=l.dimension()==Level.NETHER;
        var kind=nether?Herald.Kind.FRACTURED:MagicRules.night(l.getOverworldClockTime())?Herald.Kind.LUNAR:Herald.Kind.SOLAR;
        if(!nether && kind==Herald.Kind.SOLAR && !l.isBrightOutside())return;
        for(var player:l.players()){
            if(player.isSpectator()||!player.isAlive()||!visitRoll(nether,l.getRandom().nextInt(100)))continue;
            var center=player.blockPosition();
            if(nether && !keep(l,center))continue;
            if(!l.getEntitiesOfClass(Herald.class,player.getBoundingBox().inflate(64),h->h.getType()==kind.type.get()&&h.bond.owner==null).isEmpty())continue;
            var h=kind.type.get().create(l,net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
            if(h==null)continue;
            for(int i=0;i<24;i++){
                double angle=l.getRandom().nextDouble()*Math.PI*2;
                int distance=nether?5+l.getRandom().nextInt(12):18+l.getRandom().nextInt(24);
                var col=center.offset((int)(distance*Math.cos(angle)),0,(int)(distance*Math.sin(angle)));
                if(!l.hasChunkAt(col))continue;
                if(nether){
                    for(int dy=4;dy>=-4;dy--){
                        var pos=col.above(dy);
                        if(l.isEmptyBlock(pos)&&l.getBlockState(pos.below()).isFaceSturdy(l,pos.below(),net.minecraft.core.Direction.UP)
                            &&keep(l,pos)&&spawn(l,h,pos))break;
                    }
                    if(h.isAddedToLevel())break;
                }else{
                    var pos=l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING,col);
                    if(Math.abs(pos.getY()-center.getY())<=32&&pos.getY()>l.getMinY()&&l.canSeeSky(pos)&&spawn(l,h,pos.above()))break;
                }
            }
        }
    }
    private static boolean spawn(ServerLevel l,Herald h,BlockPos pos){
        if(!l.getWorldBorder().isWithinBounds(pos)||l.isOutsideBuildHeight(pos.above())||
             !l.isEmptyBlock(pos)||!l.isEmptyBlock(pos.above()))return false;
        h.snapTo(pos.getX()+.5,pos.getY()+.15,pos.getZ()+.5,l.getRandom().nextFloat()*360f,0f);
        return l.noCollision(h)&&l.addFreshEntity(h);
    }
}

