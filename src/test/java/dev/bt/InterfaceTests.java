package dev.bt;

import com.google.gson.*;
import java.util.*;
import java.nio.file.*;
import static dev.bt.CreativeGroup.*;

public final class InterfaceTests {
    static Path root=Path.of("src/main/resources");
    static JsonObject json(Path f)throws Exception{
        return JsonParser.parseString(Files.readString(f)).getAsJsonObject();
    }
    static void check(boolean ok,Object msg){if(!ok)throw new AssertionError(msg);}
    public static void main(String[] args)throws Exception{
        Path assets=root.resolve("assets/botanic_thaumaturge");
        var counts=new EnumMap<CreativeGroup,Integer>(CreativeGroup.class);
        try(var files=Files.list(assets.resolve("models/item"))){
            for(var file:files.toList()){
                String id=file.getFileName().toString().replace(".json","");
                if(id.startsWith("portrait_"))continue;
                counts.merge(group(id),1,Integer::sum);
            }
        }
        Path research=root.resolve("data/botanic_thaumaturge/thaumaturge/research_entry");
        for(String id:List.of("mana_tree_wand","astral_willow_wand","balance_tree_wand","void_oak_wand",
                             "aurite_staff","thalassite_staff","confluence_staff")){
            var entry=json(research.resolve(id+".json"));
            check(entry.get("name").getAsString().equals("item.botanic_thaumaturge."+id),id);
            check(entry.getAsJsonArray("icons").get(0).getAsString().equals("thaumaturge:wand"),id);
            counts.merge(group("wand"),1,Integer::sum);
        }
        check(counts.remove(ARCHITECTURE)==46,counts);
        check(counts.equals(Map.of(WANDS,7,FLOWERS,31,HYBRIDS,17,TREES,12,DOORS,19,MACHINES,40,GEAR,25,ACCESSORIES,5,MATERIALS,28,EGGS,20)),counts);
        for(String lang:List.of("ru_ru","en_us")){
            var dict=json(assets.resolve("lang/"+lang+".json"));
            for(var group:values()){
                String label=dict.get(group.label()).getAsString();
                check(!label.isBlank() && !label.contains("?"),label);
            }
        }
        Path lex=root.resolve("assets/botania/patchouli_books/lexicon/en_us/entries");
        Path bt=lex.resolve("botanic_thaumaturge");
        for(String id:List.of("absorption_heart","void_cloak","astral_wings"))
            check(json(bt.resolve(id+".json")).get("category").getAsString().equals("botania:baubles"),id);
        check(json(bt.resolve("bt_aura_compass.json")).get("category").getAsString().equals("botania:tools"),"compass");
        for(String id:List.of("mana_goggles","elementium_gauntlet","terrasteel_gauntlet")){
            check(!Files.exists(bt.resolve("bt_"+id+".json")),id);
            check(Files.exists(research.resolve(id+".json")),id);
        }
        try(var files=Files.list(lex.resolve("bt_flowers"))){
            for(var file:files.toList()){
                var entry=json(file);
                if(entry.get("category").getAsString().equals("botania:bt_hybrids"))
                    check(group(entry.get("icon").getAsString().split(":")[1])==HYBRIDS,file);
            }
        }
        System.out.println(counts);
    }
}
