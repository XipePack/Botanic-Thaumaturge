package dev.bt;
import java.util.*;
final class ResonanceRules {
    static final int EYE_DELAY=300, AURA_DELAY=100, AURA_YIELD=50;
    static int auraWait(long now,long ready){
        return (int)Math.clamp(ready-now,0L,(long)AURA_DELAY);
    }
    static final int[][] RING={{3,0},{2,2},{0,3},{-2,2},{-3,0},{-2,-2},{0,-3},{2,-2}};
    static final int[][] TOWERS={{5,0},{0,5},{-5,0},{0,-5}};
    static final List<String> PARTS=List.of("botanic_thaumaturge:noctalium_ingot","botanic_thaumaturge:noctalium_ingot",
        "botanic_thaumaturge:astral_antler","botanic_thaumaturge:astral_antler","botanic_thaumaturge:void_eye",
        "botanic_thaumaturge:ancient_ender_pearl","minecraft:nether_star","botania:terrasteel_ingot");
    static final String NS="botanic_thaumaturge:",BASE_SWORD=NS+"noctalium_sword";
    record Rite(String base,String result,List<String> parts){
        boolean accepts(String input,List<String> items){
            return base.equals(input)&&parts.stream().sorted().toList().equals(items.stream().sorted().toList());
        }
    }
    static final List<Rite> RITES=List.of(
        new Rite("minecraft:clock",NS+"pocket_watch",List.of(NS+"luminarium",NS+"luminarium",NS+"chrono_lily",NS+"chrono_lily",
            NS+"astral_antler",NS+"noctalium_ingot","minecraft:nether_star","botania:dragonstone")),
        new Rite("minecraft:ender_eye",NS+"between_umbrella",List.of(NS+"void_fabric",NS+"void_fabric",NS+"void_fabric",
            NS+"ancient_ender_pearl",NS+"ancient_ender_pearl",NS+"void_eye",NS+"noctalium_ingot","minecraft:nether_star")),
        new Rite(NS+"terrasteel_gauntlet",NS+"strength_gloves",List.of(NS+"noctalium_ingot",NS+"noctalium_ingot",
            NS+"devourer_core",NS+"blood_petal",NS+"blood_petal","botania:terrasteel_ingot","botania:terrasteel_ingot","minecraft:nether_star")),
        new Rite("minecraft:elytra",NS+"prismatic_wings",PARTS),
        new Rite(BASE_SWORD,NS+"long_sword",List.of(NS+"noctalium_ingot",NS+"noctalium_ingot",NS+"astral_antler",NS+"astral_antler",
            NS+"void_eye",NS+"devourer_core","botania:terrasteel_ingot","minecraft:nether_star")),
        new Rite(BASE_SWORD,NS+"short_sword",List.of(NS+"blood_petal",NS+"blood_petal",NS+"void_fabric",NS+"void_fabric",
            NS+"aurite_ingot",NS+"thalassite_ingot",NS+"ancient_ender_pearl","botania:dragonstone")));
    static boolean matches(List<String> items){
        var needed=new ArrayList<>(PARTS);
        for(String id:items)if(!needed.remove(id))return false;
        return needed.isEmpty();
    }
    // One step per ten game ticks, carrying thirds without rounding loss.
    static int gain(int step){return (step+1)*500/3-step*500/3;}
}

