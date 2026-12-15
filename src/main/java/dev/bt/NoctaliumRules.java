package dev.bt;

import java.util.ArrayList;
import java.util.List;

final class NoctaliumRules {
    static final int MANA=75_000,VIS=75;
    static final List<List<String>> RECIPES=List.of(
        stabilize("botanic_thaumaturge:unstable_noctalium"),
        stabilize("botanic_thaumaturge:aurite_ingot","botanic_thaumaturge:thalassite_ingot")
    );
    private static List<String> stabilize(String... base){
        var items=new ArrayList<>(List.of(base));
        items.addAll(List.of("botania:life_essence","botania:life_essence",
            "botania:terrasteel_ingot","thaumaturge:primal_charm","botanic_thaumaturge:astral_essence"));
        return List.copyOf(items);
    }
    // Altar inputs arrive one at a time, in arbitrary order, including duplicates.
    static boolean accepts(List<String> recipe,List<String> partial){
        var remaining=new ArrayList<>(recipe);
        for(String id:partial)if(!remaining.remove(id))return false;
        return true;
    }
}
