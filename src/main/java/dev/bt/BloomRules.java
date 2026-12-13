package dev.bt;

final class BloomRules {
   static final int CAPACITY = 1000000;
   static final int LIFE = 12000;

   static int orbs(int var0, int var1, long var2) {
      return var2 <= 0L ? 0 : (int)Math.min((long)var1, (1000000 - var0) / var2);
   }

   static boolean minute(long var0) {
      return var0 > 0L && var0 <= 12000L && var0 % 1200L == 0L;
   }

   static boolean breedingTime(long var0, boolean var2) {
      return minute(var0) || var2 && var0 > 0L && var0 <= 12000L && var0 % 1200L == 600L;
   }

   static boolean ownsRoll(long var0, long var2, long var4, boolean var6) {
      return var2 >= 0L && var4 - var2 <= 12000L && (var0 > var2 || var0 == var2 && var6);
   }

   static int multiplier(boolean var0, boolean var1) {
      return (var0 ? 2 : 1) * (var1 ? 2 : 1);
   }
}
