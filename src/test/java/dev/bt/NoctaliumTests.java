package dev.bt;
import java.util.*;
import static dev.bt.NoctaliumRules.*;
class NoctaliumTests {
    static int checks;
    static void check(boolean ok){if(!ok)throw new AssertionError(checks);checks++;}
    static boolean complete(List<String> items){
        return RECIPES.stream().anyMatch(r->r.size()==items.size()&&accepts(r,items));
    }
    public static void main(String[] args){
        check(MANA==75000&&VIS==75&&RECIPES.size()==2);
        String mod="botanic_thaumaturge:";
        var rng=new Random(1);
        for(var base:List.of(List.of(mod+"unstable_noctalium"),List.of(mod+"aurite_ingot",mod+"thalassite_ingot"))){
            var items=new ArrayList<>(base);
            check(!complete(items));
            items.addAll(List.of("botania:life_essence","botania:life_essence","botania:terrasteel_ingot","thaumaturge:primal_charm",mod+"astral_essence"));
            for(int i=0;i<100;i++){
                Collections.shuffle(items,rng);
                check(complete(items));
                for(int j=0;j<items.size();j++){
                    var partial=items.subList(0,j);
                    check(RECIPES.stream().anyMatch(r->accepts(r,partial)));
                    check(!complete(partial));
                    var wrong=new ArrayList<>(items);
                    wrong.set(j,mod+"noctalium_fragment");
                    check(!complete(wrong));
                }
            }
            items.add("botania:life_essence");
            check(!complete(items));
        }
        System.out.println(checks+" recipe checks passed");
    }
}
