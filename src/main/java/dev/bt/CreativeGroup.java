package dev.bt;

import java.util.Locale;

public enum CreativeGroup {
    ALL, WANDS, FLOWERS, HYBRIDS, TREES, ARCHITECTURE, DOORS, MACHINES, GEAR, ACCESSORIES, MATERIALS, EGGS;

    public String label() {return "bt.creative."+name().toLowerCase(Locale.ROOT);}

    public static CreativeGroup group(String path) {
        if (path.matches(".+_(planks|stairs|slab|fence|fence_gate|panel|pillar|lamp|bricks|relief)")) return ARCHITECTURE;
        if (path.endsWith("_door")) return DOORS;
        if (path.endsWith("_spawn_egg")) return EGGS;
        if (path.endsWith("_sapling")) return FLOWERS;
        if (path.endsWith("_branch") || path.endsWith("_log") || path.endsWith("_leaves")) return TREES;
        if (path.startsWith("module_") || path.startsWith("verdant_seal_") || path.endsWith("_spreader")) return MACHINES;
        return switch(path) {
            case "wand" -> WANDS;
            case "soulthorn","greater_soulthorn","starbloom","moonfrost","aura_purifier","crimson_lotus",
                 "chrono_lily","life_heart","eclipse","alchemy_rose","ancient_starbloom","blood_moon","winter_soul","blight_devourer","void_orchid","eternal_chronobloom","oblivion_bloom" -> HYBRIDS;
            case "moon_bell","moon_lotus","sun_aster","sun_poppy","diamond_reed","emerald_lily","gilded_bell","bullion_rose","blaze_star","rift_bell",
                 "watcher_iris","ancient_lotus","aspectbloom","taintthistle","bloodthorn","greater_bloodthorn",
                 "lorebloom","greater_lorebloom","visbloom","essentiaria","flux_eater","chronobloom",
                 "moon_orchid","void_lotus","revival_bloom","frostbell","predatory_lily" -> FLOWERS;
            case "living_alembic","living_construct","living_housing","living_smelter","resonance_block","thaumium_mine","gold_mine","amethyst_mine","luminarium_mine","ender_pearl_mine","confluence_altar","mana_condenser","vis_converter","essentia_pool","aura_stabilizer",
                 "astral_accumulator","prism_altar","prism_pedestal","prism_link","awakened_vis_crystal" -> MACHINES;
            case "cuprium_block" -> ARCHITECTURE;
            case "strength_gloves","prismatic_wings","absorption_heart","astral_wings","void_cloak" -> ACCESSORIES;
            case "orchid_crown","bloom_crown","pocket_watch","between_umbrella","aura_compass","vis_seed","ancient_ender_pearl","elementium_gauntlet","terrasteel_gauntlet",
                 "noctalium_helmet","noctalium_chestplate","noctalium_leggings","noctalium_boots",
                 "noctalium_pickaxe","noctalium_shovel","noctalium_axe","noctalium_sword","noctalium_multitool",
                 "charged_noctalium_pickaxe","charged_noctalium_shovel","charged_noctalium_axe",
                 "charged_noctalium_sword","charged_noctalium_multitool","long_sword","short_sword" -> GEAR;
            default -> MATERIALS;
        };
    }
}
