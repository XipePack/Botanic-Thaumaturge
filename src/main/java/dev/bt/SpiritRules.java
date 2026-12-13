package dev.bt;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

final class SpiritRules {
   static float heading(double var0, double var2, float var4) {
      return var0 * var0 + var2 * var2 < 2.5E-5 ? var4 : (float)Math.toDegrees(Math.atan2(-var0, var2));
   }

   static float steering(float var0, float var1, float var2) {
      float var3 = (var1 - var0) % 360.0F;
      if (var3 > 180.0F) {
         var3 -= 360.0F;
      }

      if (var3 < -180.0F) {
         var3 += 360.0F;
      }

      return var0 + Math.clamp(var3, -var2, var2);
   }

   static int draw(int var0, IntSupplier var1, IntConsumer var2) {
      int var3 = var1.getAsInt();
      int var4 = Math.min(10000 - var0, var3);
      if (var4 <= 0) {
         return 0;
      } else {
         var2.accept(-var4);
         return Math.clamp((long)(var3 - var1.getAsInt()), 0, var4);
      }
   }

   static int boosted(int var0) {
      return Math.min(1000, var0 + Math.max(1, var0 / 5));
   }

   static int skin(int var0) {
      return var0 <= 0 ? 0 : (var0 < 3000 ? 1 : (var0 < 7500 ? 2 : 3));
   }

   static int charge(int var0, int var1, int var2) {
      return Math.max(0, Math.min(Math.min(var0 - 100, 100), var2 - var1));
   }
}
