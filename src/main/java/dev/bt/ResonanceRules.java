package dev.bt;

import java.util.ArrayList;
import java.util.List;

final class ResonanceRules {
   static final int EYE_DELAY = 300;
   static final int AURA_DELAY = 100;
   static final int AURA_YIELD = 50;
   static final int[][] RING = new int[][]{{3, 0}, {2, 2}, {0, 3}, {-2, 2}, {-3, 0}, {-2, -2}, {0, -3}, {2, -2}};
   static final int[][] TOWERS = new int[][]{{5, 0}, {0, 5}, {-5, 0}, {0, -5}};
   static final List<String> PARTS = List.of(
      "botanic_thaumaturge:noctalium_ingot",
      "botanic_thaumaturge:noctalium_ingot",
      "botanic_thaumaturge:astral_antler",
      "botanic_thaumaturge:astral_antler",
      "botanic_thaumaturge:void_eye",
      "botanic_thaumaturge:ancient_ender_pearl",
      "minecraft:nether_star",
      "botania:terrasteel_ingot"
   );
   static final String NS = "botanic_thaumaturge:";
   static final String BASE_SWORD = "botanic_thaumaturge:noctalium_sword";
   static final List<ResonanceRules.Rite> RITES = List.of(
      new ResonanceRules.Rite("minecraft:elytra", "botanic_thaumaturge:prismatic_wings", PARTS),
      new ResonanceRules.Rite(
         "botanic_thaumaturge:noctalium_sword",
         "botanic_thaumaturge:long_sword",
         List.of(
            "botanic_thaumaturge:noctalium_ingot",
            "botanic_thaumaturge:noctalium_ingot",
            "botanic_thaumaturge:astral_antler",
            "botanic_thaumaturge:astral_antler",
            "botanic_thaumaturge:void_eye",
            "botanic_thaumaturge:devourer_core",
            "botania:terrasteel_ingot",
            "minecraft:nether_star"
         )
      ),
      new ResonanceRules.Rite(
         "botanic_thaumaturge:noctalium_sword",
         "botanic_thaumaturge:short_sword",
         List.of(
            "botanic_thaumaturge:blood_petal",
            "botanic_thaumaturge:blood_petal",
            "botanic_thaumaturge:void_fabric",
            "botanic_thaumaturge:void_fabric",
            "botanic_thaumaturge:aurite_ingot",
            "botanic_thaumaturge:thalassite_ingot",
            "botanic_thaumaturge:ancient_ender_pearl",
            "botania:dragonstone"
         )
      )
   );

   static int auraWait(long var0, long var2) {
      return (int)Math.clamp(var2 - var0, 0L, 100L);
   }

   static boolean matches(List<String> var0) {
      ArrayList var1 = new ArrayList<>(PARTS);

      for (String var3 : var0) {
         if (!var1.remove(var3)) {
            return false;
         }
      }

      return var1.isEmpty();
   }

   static int gain(int var0) {
      return (var0 + 1) * 500 / 3 - var0 * 500 / 3;
   }

   record Rite(String base, String result, List<String> parts) {
      boolean accepts(String var1, List<String> var2) {
         return this.base.equals(var1) && this.parts.stream().sorted().toList().equals(var2.stream().sorted().toList());
      }
   }
}
