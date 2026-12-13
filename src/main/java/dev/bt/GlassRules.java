package dev.bt;

final class GlassRules {
   static int chance(int var0, int var1) {
      return Math.min(1000, var0 * var1);
   }

   static int edge(GlassRules.Grid var0, int var1, int var2) {
      int var3 = 1;

      while (true) {
         GlassRules.Cell var4 = var0.at(var3 * var1, 0, var3 * var2);
         if (var4 == GlassRules.Cell.MISSING) {
            return 0;
         }

         if (var4.glass() || var4 == GlassRules.Cell.DOOR) {
            return var3;
         }

         if (!var0.at(var3 * var1, 2, var3 * var2).glass()) {
            return 0;
         }

         var3++;
      }
   }

   static int multiplier(GlassRules.Grid var0, int var1, int var2) {
      int var3 = var0.at(0, 2, 0).power;
      if (var3 == 1) {
         return 1;
      } else {
         int var4 = -edge(var0, -1, 0);
         int var5 = edge(var0, 1, 0);
         if (var4 != 0 && var5 != 0 && var5 - var4 >= 3 && var1 > var4 && var1 < var5) {
            int var6 = -edge(var0, 0, -1);
            int var7 = edge(var0, 0, 1);
            if (var6 != 0 && var7 != 0 && var7 - var6 >= 3 && var2 > var6 && var2 < var7) {
               for (int var8 = var4; var8 <= var5; var8++) {
                  for (int var9 = var6; var9 <= var7; var9++) {
                     boolean var10 = var8 == var4 || var8 == var5;
                     boolean var11 = var9 == var6 || var9 == var7;
                     if (!var10 && !var11) {
                        var3 = Math.min(var3, var0.at(var8, 2, var9).power);
                        if (var3 == 1) {
                           return 1;
                        }
                     } else {
                        GlassRules.Cell var12 = var0.at(var8, 0, var9);
                        GlassRules.Cell var13 = var0.at(var8, 1, var9);
                        if (var12.glass() && var13.glass()) {
                           var3 = Math.min(var3, Math.min(var12.power, var13.power));
                        } else if (var10 && var11
                           ? var12 != GlassRules.Cell.LOG || var13 != GlassRules.Cell.LOG
                           : var12 != GlassRules.Cell.DOOR || var13 != GlassRules.Cell.DOOR) {
                           return 1;
                        }
                     }
                  }
               }

               return var3;
            } else {
               return 1;
            }
         } else {
            return 1;
         }
      }
   }

   static enum Cell {
      OPEN(1),
      GLASS(2),
      MANA(3),
      ELF(4),
      LOG(1),
      DOOR(1),
      MISSING(1);

      final int power;

      private Cell(int nullxx) {
         this.power = nullxx;
      }

      boolean glass() {
         return this.power > 1;
      }
   }

   interface Grid {
      GlassRules.Cell at(int var1, int var2, int var3);
   }
}
