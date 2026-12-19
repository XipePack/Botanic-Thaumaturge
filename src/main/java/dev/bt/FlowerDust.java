package dev.bt;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

final class FlowerDust {
    static int palette(ManaBloom.Kind kind,boolean second) {
        return switch(kind) {
            case BLOOD -> second?0xff6470:0xc62245;
            case XP -> second?0xecff76:0x9be330;
            case BOTH -> second?0xc7f34c:0xed3a5b;
            case VIS -> second?0x58eeff:0xb756fc;
            case ESSENTIA -> second?0xff9254:0xd368f9;
            case FLUX -> second?0xb7ec27:0x994ae8;
            case CHRONO -> second?0xffc530:0xf88416;
            case MOON -> second?0xe4f6ff:0x90b6ff;
            case VOID -> second?0xe335ae:0x9047ce;
            case REVIVAL -> second?0xffbc76:0xff739b;
            case STAR -> second?0xfff6bf:0xffcc48;
            case ICE -> second?0xefffff:0x89dfff;
            case PURE -> second?0xa669ff:0xedefff;
            case RED -> second?0xff2144:0x43122c;
            case LILY -> second?0xbdf446:0xffbd21;
            case HEART -> second?0xff92bd:0x20d892;
            case ECLIPSE -> second?0xffd25e:0x35439d;
            case ROSE -> second?0x65e5ff:0xf16dad;
            case ANCIENT -> second?0x41ffdf:0xa870ff;
            case PREDATOR -> second?0xff385f:0x9b4077;
            case SCARLET -> second?0xff9496:0xab1544;
            case WINTER -> second?0xd1ff74:0x69cdfc;
            case DEVOUR -> second?0xb2fb66:0x714197;
            case ORCHID -> second?0x39f5ce:0x582d9e;
            case ETERNAL -> second?0x78edff:0xeea12c;
            case OBLIVION -> second?0xf960cf:0x321653;
            case SNOW -> second?0xf4ffff:0x82dfff;
        };
    }
    static DustParticleOptions dust(int rgb,float size) {
        return new DustParticleOptions(new Vector3f((rgb>>16)/255f,((rgb>>8)&255)/255f,(rgb&255)/255f),size);
    }
    static void idle(Level l,BlockPos p,RandomSource random,int rgb,boolean large) {
        boolean orbit=l.getBlockState(p).getBlock() instanceof ManaBloom.Plant f && (f.kind==ManaBloom.Kind.LILY || f.kind==ManaBloom.Kind.ANCIENT || f.kind==ManaBloom.Kind.ECLIPSE);
        double angle=orbit?l.getGameTime()*.068:random.nextDouble()*2*Math.PI;
        double radius=orbit?.32:.12+.21*random.nextDouble();
        l.addParticle(dust(rgb,large?.78f:.66f),p.getX()+.5+radius*Math.cos(angle),
            p.getY()+(orbit?.75:.42+.48*random.nextDouble()),p.getZ()+.5+radius*Math.sin(angle),0,.022,0);
    }
    static void active(ServerLevel l,BlockPos p) {
        if(l.getBlockState(p).getBlock() instanceof ManaBloom.Plant plant)
            l.sendParticles(dust(palette(plant.kind,l.random.nextBoolean()),.8f),
                p.getX()+.5,p.getY()+.72,p.getZ()+.5,1,.14,.12,.14,.012);
    }
}

