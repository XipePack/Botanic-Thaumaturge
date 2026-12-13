package dev.bt;

import java.util.ArrayDeque;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;

final class MiningPlane {
   private MiningPlane() {
   }

   static ArrayDeque<BlockPos> plane(BlockPos var0, Axis var1, int var2) {
      ArrayDeque var3 = new ArrayDeque();
      int var4 = -(var2 / 2);

      for (int var5 = 1; var5 <= var2 / 2; var5++) {
         for (int var6 = var4; var6 < var4 + var2; var6++) {
            for (int var7 = var4; var7 < var4 + var2; var7++) {
               if (Math.max(Math.abs(var6), Math.abs(var7)) == var5) {
                  var3.add(switch (var1) {
                     case X -> var0.offset(0, var6, var7);
                     case Y -> var0.offset(var6, 0, var7);
                     case Z -> var0.offset(var6, var7, 0);
                     default -> throw new MatchException(null, null);
                  });
               }
            }
         }
      }

      return var3;
   }
}
