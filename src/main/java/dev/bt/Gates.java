package dev.bt;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.*;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

final class Gates {
    record End(ResourceKey<Level> world,BlockPos pos){
        Vec3 feet(){return Vec3.atBottomCenterOf(pos);}
        boolean contains(ServerPlayer p){
            return world.equals(p.level().dimension())&&pos.equals(p.blockPosition());
        }
        boolean safe(ServerLevel l){
            return l!=null&&l.getWorldBorder().isWithinBounds(pos)&&!l.isOutsideBuildHeight(pos.above())
                &&l.getBlockState(pos.below()).isFaceSturdy(l,pos.below(),Direction.UP)
                &&l.isEmptyBlock(pos)&&l.isEmptyBlock(pos.above());
        }
        void draw(MinecraftServer server,boolean second,long now){
            var l=server.getLevel(world);
            if(l==null||!l.hasChunkAt(pos))return;
            var center=feet().add(0,1,0);
            for(int i=0;i<16;i++){
                double a=(i+now*.04)*Math.PI/8;
                l.sendParticles(FlowerDust.dust(second?0x68f4ed:0xc986ff,1.1f),center.x+.57*Math.cos(a),center.y+.96*Math.sin(a),center.z,1,.01,.01,.01,0);
            }
            l.sendParticles(ParticleTypes.PORTAL,center.x,center.y,center.z,5,.1,.4,.1,.12);
        }
    }
    record Pair(End first,End second,long expires){}
    static final Map<UUID,Pair> links=new HashMap<>();
    static final Set<UUID> inside=new HashSet<>();
    static void clear(ServerStoppedEvent e){links.clear();inside.clear();}
    static void close(ServerPlayer p){
        links.remove(p.getUUID());Artifacts.say(p,"closed");
    }
    static void place(ServerPlayer p,BlockPos pos){
        var l=p.level();
        var point=new End(l.dimension(),pos.immutable());
        var pair=links.get(p.getUUID());
        if(pair!=null&&pair.second!=null){Artifacts.say(p,"busy");return;}
        if(!point.safe(l)||!l.mayInteract(p,pos.below())){Artifacts.say(p,"blocked");return;}
        for(var link:links.values())if(point.equals(link.first)||point.equals(link.second)){Artifacts.say(p,"overlap");return;}
        links.put(p.getUUID(),new Pair(pair==null?point:pair.first,pair==null?null:point,l.getServer().overworld().getGameTime()+12000));
        Artifacts.say(p,pair==null?"first":"linked");
        l.playSound(null,pos,SoundEvents.ENDERMAN_TELEPORT,SoundSource.PLAYERS,.6f,1.4f);
    }
    static void tick(ServerTickEvent.Post event){
        if(links.isEmpty()){inside.clear();return;}
        var server=event.getServer();
        long now=server.overworld().getGameTime();
        links.values().removeIf(pair->now>=pair.expires);
        if(now%6==0)for(var pair:links.values()){
            pair.first.draw(server,false,now);
            if(pair.second!=null)pair.second.draw(server,true,now);
        }
        for(var p:List.copyOf(server.getPlayerList().getPlayers())){
            if(!p.isAlive()||p.isSpectator()||p.isPassenger()||p.isVehicle()||p.isSleeping())continue;
            End dest=null;
            for(var link:links.values()){
                if(link.second==null)continue;
                if(link.first.contains(p)){dest=link.second;break;}
                if(link.second.contains(p)){dest=link.first;break;}
            }
            if(dest==null){inside.remove(p.getUUID());continue;}
            if(!inside.add(p.getUUID()))continue;
            var l=server.getLevel(dest.world);
            var v=dest.feet();
            if(l==null||!l.getWorldBorder().isWithinBounds(dest.pos)){Artifacts.say(p,"blocked");continue;}
            l.getChunkAt(dest.pos);
            if(!dest.safe(l)||!l.noCollision(p,p.getBoundingBox().move(v.subtract(p.position())))){Artifacts.say(p,"blocked");continue;}
            p.teleportTo(l,v.x,v.y,v.z,java.util.Set.of(),p.getYRot(),p.getXRot(),true);
            p.setDeltaMovement(Vec3.ZERO);p.fallDistance=0;
            l.playSound(null,dest.pos,SoundEvents.ENDERMAN_TELEPORT,SoundSource.PLAYERS,.75f,1f);
        }
    }
}
