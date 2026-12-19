package dev.bt;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.effect.MobEffects;

final class SkyFlowers extends FlowerBlock {
    final boolean lunar;
    SkyFlowers(String key,boolean lunar){
        super(lunar?MobEffects.NIGHT_VISION:MobEffects.GLOWING,5f,BlockBehaviour.Properties.ofFullCopy(Blocks.POPPY).setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK,Meteor.id(key))).lightLevel(s->5));
        this.lunar=lunar;
    }
    static void register(){
        for(String name:new String[]{"moon_bell","moon_lotus","sun_aster","sun_poppy"}){
            var b=Bridge.BLOCKS.register(name,()->new SkyFlowers(name,name.startsWith("moon")));
            Bridge.ITEMS.registerSimpleBlockItem(b);
        }
    }
    @Override public void animateTick(BlockState s,Level l,BlockPos p,RandomSource r){
        if(r.nextInt(8)==0 && (lunar?MagicRules.night(l.getOverworldClockTime()):l.isBrightOutside()))
            l.addParticle(FlowerDust.dust(lunar?0x9ebaff:0xffcb43,.6f),p.getX()+.2+r.nextDouble()*.6,p.getY()+.65,p.getZ()+.2+r.nextDouble()*.6,0,.02,0);
    }
    static void extra(ManaBloom f,ServerLevel l,BlockPos p,ManaBloom.Kind kind,long age){
        if(!l.dimensionType().hasSkyLight()||l.dimensionType().hasFixedTime())return;
        boolean night=MagicRules.night(l.getOverworldClockTime());
        boolean eligible=switch(kind){
            case MOON,ECLIPSE,SCARLET,ANCIENT -> night;
            case ICE -> night||l.isBrightOutside();
            case STAR -> !night&&l.isBrightOutside()&&l.canSeeSky(p);
            default -> false;
        };
        if(!eligible)return;
        for(var q:BlockPos.withinManhattan(p,4,4,4)){
            if(p.distSqr(q)>16||!l.hasChunkAt(q)||!(l.getBlockState(q).getBlock() instanceof SkyFlowers b)||b.lunar!=night)continue;
            // Only the night component of Ancient Starbloom is lunar.
            if(kind==ManaBloom.Kind.ANCIENT){
                f.mana=Math.min(BloomRules.CAPACITY,f.mana+300);
                f.setChanged();f.transfer(l,p);
            }else MagicFlowers.tick(f,l,p,kind,age);
            return;
        }
    }
}
