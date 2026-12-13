package dev.bt;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

final class FlowerDust {
   static int palette(ManaBloom.Kind var0, boolean var1) {
      return switch (var0) {
         case BLOOD -> var1 ? 16737392 : 12984901;
         case XP -> var1 ? 15531894 : 10216240;
         case BOTH -> var1 ? 13103948 : 15546971;
         case VIS -> var1 ? 5828351 : 12015356;
         case ESSENTIA -> var1 ? 16749140 : 13854969;
         case FLUX -> var1 ? 12053543 : 10046184;
         case CHRONO -> var1 ? 16762160 : 16286742;
         case MOON -> var1 ? 15005439 : 9484031;
         case VOID -> var1 ? 14890414 : 9455566;
         case REVIVAL -> var1 ? 16759926 : 16741275;
         case STAR -> var1 ? 16774847 : 16763976;
         case ICE -> var1 ? 15728639 : 9035775;
         case PURE -> var1 ? 10906111 : 15593471;
         case RED -> var1 ? 16720196 : 4395564;
         case LILY -> var1 ? 12448838 : 16760097;
         case HEART -> var1 ? 16749245 : 2152594;
         case ECLIPSE -> var1 ? 16765534 : 3490717;
         case ROSE -> var1 ? 6678015 : 15822253;
         case ANCIENT -> var1 ? 4325343 : 11038975;
         case PREDATOR -> var1 ? 16726111 : 10174583;
         case SNOW -> var1 ? 16056319 : 8577023;
      };
   }

   static DustParticleOptions dust(int var0, float var1) {
      return new DustParticleOptions(new Vector3f((var0 >> 16) / 255.0F, (var0 >> 8 & 0xFF) / 255.0F, (var0 & 0xFF) / 255.0F), var1);
   }

   static void idle(Level var0, BlockPos var1, RandomSource var2, int var3, boolean var4) {
      boolean var5 = var0.getBlockState(var1).getBlock() instanceof ManaBloom.Plant var6
         && (var6.kind == ManaBloom.Kind.LILY || var6.kind == ManaBloom.Kind.ANCIENT || var6.kind == ManaBloom.Kind.ECLIPSE);
      double var10 = var5 ? var0.getGameTime() * 0.068 : var2.nextDouble() * 2.0 * Math.PI;
      double var8 = var5 ? 0.32 : 0.12 + 0.21 * var2.nextDouble();
      var0.addParticle(
         dust(var3, var4 ? 0.78F : 0.66F),
         var1.getX() + 0.5 + var8 * Math.cos(var10),
         var1.getY() + (var5 ? 0.75 : 0.42 + 0.48 * var2.nextDouble()),
         var1.getZ() + 0.5 + var8 * Math.sin(var10),
         0.0,
         0.022,
         0.0
      );
   }

   static void active(ServerLevel var0, BlockPos var1) {
      if (var0.getBlockState(var1).getBlock() instanceof ManaBloom.Plant var2) {
         var0.sendParticles(
            dust(palette(var2.kind, var0.random.nextBoolean()), 0.8F), var1.getX() + 0.5, var1.getY() + 0.72, var1.getZ() + 0.5, 1, 0.14, 0.12, 0.14, 0.012
         );
      }
   }
}
