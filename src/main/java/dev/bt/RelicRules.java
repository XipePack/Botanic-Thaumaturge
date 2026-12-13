package dev.bt;

final class RelicRules {
   static final int DASH_COST = 300;
   static final int DASH_DELAY = 60;
   static final int CLOAK_TIME = 100;
   static final int CLOAK_DELAY = 600;

   static boolean save(int var0) {
      return var0 < 15;
   }

   static boolean canJump(boolean var0, boolean var1, boolean var2, boolean var3) {
      return var0 && (var2 ? !var3 : !var1);
   }

   static double glide(double var0) {
      return Math.max(var0, -0.14);
   }
}
