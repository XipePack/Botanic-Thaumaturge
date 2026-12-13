package dev.bt;

final class HabitatRules {
   static final int PERIOD = 1200;
   static final int LIMIT = 64;

   static int pick(int var0) {
      if (var0 < 30) {
         return 0;
      } else if (var0 < 50) {
         return 1;
      } else if (var0 < 80) {
         return 2;
      } else if (var0 < 90) {
         return 3;
      } else {
         return var0 < 100 ? 4 : -1;
      }
   }

   static boolean full(int var0, int var1) {
      return var1 > 0 && 10L * var0 >= 9L * var1;
   }

   static int siphon(int var0, int var1) {
      return Math.max(0, Math.min(250, Math.min(var0, 5000 - var1)));
   }
}
