package dev.bt;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

final class PrismFocus extends BlockEntity {
   PrismFocus(BlockPos var1, BlockState var2) {
      super(Resonator.OPTICS.get(), var1, var2);
   }

   static final class Housing extends Block implements EntityBlock {
      Housing(Properties var1) {
         super(var1);
      }

      public BlockEntity newBlockEntity(BlockPos var1, BlockState var2) {
         return new PrismFocus(var1, var2);
      }

      protected VoxelShape getShape(BlockState var1, BlockGetter var2, BlockPos var3, CollisionContext var4) {
         return var1.is((Block)Resonator.GUIDE.get()) ? box(1.0, 2.0, 1.0, 15.0, 14.0, 15.0) : box(2.0, 0.0, 2.0, 14.0, 16.0, 14.0);
      }

      public void animateTick(BlockState var1, Level var2, BlockPos var3, RandomSource var4) {
         if (var4.nextInt(3) == 0) {
            double var5 = var4.nextDouble() * Math.PI * 2.0;
            boolean var7 = var1.is((Block)Resonator.GUIDE.get());
            var2.addParticle(
               var7 ? ParticleTypes.END_ROD : ParticleTypes.WITCH,
               var3.getX() + 0.5 + Math.cos(var5) * 0.38,
               var3.getY() + 0.25 + var4.nextDouble() * 0.55,
               var3.getZ() + 0.5 + Math.sin(var5) * 0.38,
               0.0,
               var7 ? -0.016 : 0.025,
               0.0
            );
         }
      }
   }
}
