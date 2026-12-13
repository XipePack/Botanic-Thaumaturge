package dev.bt;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

final class MachineRules {
   static final int BANK = 100000000;
   static final int BASIN = 2000000;
   static final int BUFFER = 20000;
   static final int ESSENCE = 1000;
   static final int VIS_COST = 500;
   static final int VIS_YIELD = 200;
   static final int CLEAN_COST = 1000;
   static final int RATE = 10000;

   static int limit(int var0, int var1, int var2) {
      return Math.clamp((long)var0 + var1, 0, var2);
   }

   static int move(int var0, int var1, int var2) {
      return Math.max(0, Math.min(10000, Math.min(var0, var2 - var1)));
   }

   static int transfer(boolean var0, int var1, int var2, int var3, IntSupplier var4, IntConsumer var5) {
      int var6 = var4.getAsInt();
      int var7 = var0 ? move(var1, var6, var3) : move(var6, var1, var2);
      if (var7 == 0) {
         return 0;
      } else {
         var5.accept(var0 ? var7 : -var7);
         int var8 = var4.getAsInt() - var6;
         return var0 ? -Math.clamp((long)var8, 0, var7) : Math.clamp((long)(-var8), 0, var7);
      }
   }

   static boolean canDrain(float var0, int var1) {
      return var0 >= 1.0F + var1 * 0.25F;
   }

   static boolean fits(int var0, int var1, boolean var2) {
      return var2 && var1 > 0 && var1 <= 1000 - var0;
   }
}
