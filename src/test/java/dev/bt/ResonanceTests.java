package dev.bt;
import java.util.*;
import static dev.bt.ResonanceRules.*;
public class ResonanceTests {
    public static void main(String[] args){
        if(EYE_DELAY!=15*20||auraWait(0,100)!=100||auraWait(99,100)!=1||auraWait(100,100)!=0)throw new AssertionError();
        long next=0;
        int energy=0;
        for(int tick=0;tick<6000;tick++)if(auraWait(tick,next)==0){
            energy+=AURA_YIELD;next=tick+AURA_DELAY;
        }
        if(energy!=3000)throw new AssertionError(energy);
        for(int phase=0;phase<3;phase++){
            int v=0;
            for(int i=0;i<600;i++)v+=gain((i+phase)%3);
            if(v!=100000)throw new AssertionError(v);
        }
        for(var rite:RITES){
            var reversed=new ArrayList<>(rite.parts());Collections.reverse(reversed);
            if(reversed.size()!=8||!rite.accepts(rite.base(),reversed)||RITES.stream().filter(r->r.accepts(rite.base(),reversed)).count()!=1)throw new AssertionError();
            if(rite.accepts("minecraft:air",reversed))throw new AssertionError();
        }
        var recipe=new ArrayList<>(PARTS);
        Collections.reverse(recipe);
        if(recipe.size()!=8||!matches(recipe))throw new AssertionError();
        recipe.set(0,"minecraft:air");
        if(matches(recipe)||matches(PARTS.subList(1,8)))throw new AssertionError();
        var positions=new HashSet<String>();
        for(var group:List.of(RING,TOWERS))for(var d:group)positions.add(Arrays.toString(d));
        if(positions.size()!=12)throw new AssertionError();
    }
}

