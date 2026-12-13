package dev.bt;

import java.util.Locale;

public enum CreativeGroup {
   ALL,
   WANDS,
   FLOWERS,
   HYBRIDS,
   TREES,
   ARCHITECTURE,
   DOORS,
   MACHINES,
   GEAR,
   ACCESSORIES,
   MATERIALS,
   EGGS;

   public String label() {
      return "bt.creative." + this.name().toLowerCase(Locale.ROOT);
   }

   public static CreativeGroup group(String var0) {
      if (var0.matches(".+_(planks|stairs|slab|fence|fence_gate|panel|pillar|lamp|bricks|relief)")) {
         return ARCHITECTURE;
      } else if (var0.endsWith("_door")) {
         return DOORS;
      } else if (var0.endsWith("_spawn_egg")) {
         return EGGS;
      } else if (var0.endsWith("_sapling")) {
         return FLOWERS;
      } else if (var0.endsWith("_branch") || var0.endsWith("_log") || var0.endsWith("_leaves")) {
         return TREES;
      } else if (var0.endsWith("_spreader")) {
         return MACHINES;
      } else {
         return switch (var0) {
            case "wand" -> WANDS;
            case "soulthorn", "greater_soulthorn", "starbloom", "moonfrost", "aura_purifier", "crimson_lotus", "chrono_lily", "life_heart", "eclipse", "alchemy_rose", "ancient_starbloom" -> HYBRIDS;
            case "diamond_reed", "emerald_lily", "gilded_bell", "bullion_rose", "blaze_star", "rift_bell", "watcher_iris", "ancient_lotus", "aspectbloom", "taintthistle", "bloodthorn", "greater_bloodthorn", "lorebloom", "greater_lorebloom", "visbloom", "essentiaria", "flux_eater", "chronobloom", "moon_orchid", "void_lotus", "revival_bloom", "frostbell", "predatory_lily" -> FLOWERS;
            case "confluence_altar", "mana_condenser", "vis_converter", "essentia_pool", "aura_stabilizer", "astral_accumulator", "prism_altar", "prism_pedestal", "prism_link", "awakened_vis_crystal" -> MACHINES;
            case "cuprium_block" -> ARCHITECTURE;
            case "prismatic_wings", "absorption_heart", "astral_wings", "void_cloak" -> ACCESSORIES;
            case "aura_compass", "vis_seed", "ancient_ender_pearl", "elementium_gauntlet", "terrasteel_gauntlet", "noctalium_helmet", "noctalium_chestplate", "noctalium_leggings", "noctalium_boots", "noctalium_pickaxe", "noctalium_shovel", "noctalium_axe", "noctalium_sword", "noctalium_multitool", "charged_noctalium_pickaxe", "charged_noctalium_shovel", "charged_noctalium_axe", "charged_noctalium_sword", "charged_noctalium_multitool", "long_sword", "short_sword" -> GEAR;
            default -> MATERIALS;
         };
      }
   }
}
