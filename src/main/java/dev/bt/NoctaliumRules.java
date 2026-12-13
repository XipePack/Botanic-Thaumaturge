package dev.bt;

import java.util.ArrayList;
import java.util.List;

final class NoctaliumRules {
   static final int MANA = 75000;
   static final int VIS = 75;
   static final List<List<String>> RECIPES = List.of(
      stabilize("botanic_thaumaturge:unstable_noctalium"), stabilize("botanic_thaumaturge:aurite_ingot", "botanic_thaumaturge:thalassite_ingot")
   );

   private static List<String> stabilize(String... var0) {
      ArrayList var1 = new ArrayList<>(List.of(var0));
      var1.addAll(
         List.of("botania:life_essence", "botania:life_essence", "botania:terrasteel_ingot", "thaumaturge:primal_charm", "botanic_thaumaturge:astral_essence")
      );
      return List.copyOf(var1);
   }

   static boolean accepts(List<String> var0, List<String> var1) {
      ArrayList var2 = new ArrayList(var0);

      for (String var4 : var1) {
         if (!var2.remove(var4)) {
            return false;
         }
      }

      return true;
   }
}
