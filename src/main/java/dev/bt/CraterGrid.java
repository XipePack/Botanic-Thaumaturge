package dev.bt;

final class CraterGrid {
   static boolean candidate(long var0, int var2, int var3) {
      int var4 = Math.floorDiv(var2, 10);
      int var5 = Math.floorDiv(var3, 11);
      long var6 = var0 ^ var4 * -7046029254386353131L ^ var5 * -3335678366873096957L ^ 250581949221L;
      var6 = (var6 ^ var6 >>> 30) * -4658895280553007687L;
      var6 = (var6 ^ var6 >>> 27) * -7723592293110705685L;
      var6 ^= var6 >>> 31;
      return Math.floorMod(var2, 10) == 2L + Long.remainderUnsigned(var6, 6L) && Math.floorMod(var3, 11) == 2L + (var6 >>> 32) % 7L;
   }
}
