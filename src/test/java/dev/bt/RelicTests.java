package dev.bt;
import java.nio.file.*;
import com.google.gson.*;
import static dev.bt.RelicRules.*;
public class RelicTests {
    static void check(boolean b){if(!b)throw new AssertionError();}
    static JsonObject read(String path)throws Exception{
        return JsonParser.parseString(Files.readString(Path.of("src/main/resources/"+path+".json"))).getAsJsonObject();
    }
    public static void main(String[] args)throws Exception{
        int skips=0;
        for(int i=0;i<100;i++)if(save(i))skips++;
        check(skips==15);
        for(int mask=0;mask<16;mask++){
            boolean air=(mask&1)>0,used=(mask&2)>0,dash=(mask&4)>0,cd=(mask&8)>0;
            boolean expect=air&&((dash&&!cd)||(!dash&&!used));
            check(canJump(air,used,dash,cd)==expect);
        }
        check(glide(-3)==-.14&&glide(-.05)==-.05&&glide(.23)==.23);
        check(CLOAK_DELAY==600&&CLOAK_TIME==100&&DASH_DELAY==60&&DASH_COST==300);
        var slots=read("data/botanic_thaumaturge/curios/entities/bt_player").getAsJsonArray("slots");
        for(var pair:new String[]{"necklace absorption_heart","back astral_wings","body void_cloak"}){
            String[] parts=pair.split(" ");
            String slot=parts[0],name=parts[1],id="botanic_thaumaturge:"+name;
            check(slots.contains(new JsonPrimitive(slot)));
            check(read("data/curios/tags/item/"+slot).getAsJsonArray("values").contains(new JsonPrimitive(id)));
            var recipe=read("data/botanic_thaumaturge/recipe/"+name);
            check(recipe.getAsJsonObject("result").get("id").getAsString().equals(id));
            for(var row:recipe.getAsJsonArray("pattern"))for(char key:row.getAsString().toCharArray())
                check(key==' '||recipe.getAsJsonObject("key").has(""+key));
        }
        var recipe=read("data/botanic_thaumaturge/recipe/predatory_lily");
        check(recipe.get("type").getAsString().equals("botania:petal_apothecary"));
        check(recipe.getAsJsonArray("ingredients").size()==6);
        check(recipe.getAsJsonObject("output").get("id").getAsString().equals("botanic_thaumaturge:predatory_lily"));
        System.out.println("Relic rules, Curios slots and recipes passed");
    }
}
