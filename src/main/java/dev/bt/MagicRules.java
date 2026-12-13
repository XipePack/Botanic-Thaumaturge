package dev.bt;

final class MagicRules {
   static boolean night(long var0) {
      long var2 = Math.floorMod(var0, 24000L);
      return var2 >= 13000L && var2 < 23000L;
   }

   static int frost(boolean var0, int var1) {
      return var0 ? Math.min(100, Math.max(var1, 0)) : 0;
   }

   static int moon(int var0) {
      return var0 == 0 ? 250 : 50;
   }

   static int recycle(int var0) {
      return Math.clamp(25L * var0, 0, 25000);
   }
}
