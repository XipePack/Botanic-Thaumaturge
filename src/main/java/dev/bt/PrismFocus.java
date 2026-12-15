package dev.bt;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.*;

final class PrismFocus extends BlockEntity {
    PrismFocus(BlockPos pos,BlockState state){super(Resonator.OPTICS.get(),pos,state);}
    static final class Housing extends Block implements EntityBlock {
        Housing(Properties props){super(props);}
        public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new PrismFocus(pos,state);}
        protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext ctx){
            return state.is(Resonator.GUIDE.get())?box(1,2,1,15,14,15):box(2,0,2,14,16,14);
        }
        public void animateTick(BlockState state,Level level,BlockPos pos,RandomSource random){
            if(random.nextInt(3)!=0)return;
            double a=random.nextDouble()*Math.PI*2;
            boolean link=state.is(Resonator.GUIDE.get());
            level.addParticle(link?ParticleTypes.END_ROD:ParticleTypes.WITCH,
                pos.getX()+.5+Math.cos(a)*.38,pos.getY()+.25+random.nextDouble()*.55,
                pos.getZ()+.5+Math.sin(a)*.38,0,link?-.016:.025,0);
        }
    }
}
