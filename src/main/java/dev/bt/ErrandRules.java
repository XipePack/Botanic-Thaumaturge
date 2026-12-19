package dev.bt;

final class ErrandRules {
   static final int FIVE_MINUTES = 6000;
   static final int RETURN = 600;
   static final int FLOWER = 1200;
   int worked;

   boolean mine(boolean var1, boolean var2) {
      if (var1 && var2) {
         if (++this.worked < 6000) {
            return false;
         } else {
            this.worked = 0;
            return true;
         }
      } else {
         this.worked = 0;
         return false;
      }
   }

   static int choose(int var0, int var1, boolean var2, boolean var3) {
      if (var3 && !var2) {
         return -1;
      } else {
         return var0 >= 0 ? var0 : var1;
      }
   }

   static boolean flower(int var0) {
      return var0 < 15;
   }
}
