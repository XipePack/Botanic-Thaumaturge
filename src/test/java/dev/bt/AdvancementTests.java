package dev.bt;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;

public final class AdvancementTests {
    static final String NS="botanic_thaumaturge:", PREFIX=NS+"craft/";
    static final Path DATA=Path.of("src/main/resources/data/botanic_thaumaturge");
    static JsonObject read(Path path)throws Exception{
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        Map<String,JsonObject> nodes=new HashMap<>();
        try(var files=Files.list(DATA.resolve("advancement/craft"))){
            for(var f:files.toList())nodes.put(f.getFileName().toString().replace(".json",""),read(f));
        }
        check(nodes.size()==33,"tree size");
        for(String id:nodes.keySet()){
            check(!id.endsWith("_wand")&&!id.endsWith("_spreader")&&(!id.endsWith("_staff")||id.equals("confluence_staff"))
                &&!Set.of("mana_goggles","aura_compass").contains(id),id);
            Set<String> visited=new HashSet<>();
            for(String at=id;!at.equals("root");){
                check(visited.add(at)&&nodes.containsKey(at),"cycle or missing parent "+at);
                String parent=nodes.get(at).get("parent").getAsString();
                check(parent.startsWith(PREFIX),parent);
                at=parent.substring(PREFIX.length());
            }
        }
        var armor=nodes.get("noctalium_armor");
        check(armor.get("parent").getAsString().equals(PREFIX+"noctalium_ingot"),"armor parent");
        var criteria=armor.getAsJsonObject("criteria");
        var groups=armor.getAsJsonArray("requirements");
        check(groups.size()==1&&groups.get(0).getAsJsonArray().size()==4&&criteria.size()==4,"one OR group");
        for(String piece:List.of("helmet","chestplate","leggings","boots")){
            String id="noctalium_"+piece;
            check(!nodes.containsKey(id)&&groups.get(0).getAsJsonArray().contains(new JsonPrimitive(piece)),piece);
            var criterion=criteria.getAsJsonObject(piece);
            check(criterion.get("trigger").getAsString().equals("minecraft:recipe_crafted"),piece);
            check(criterion.getAsJsonObject("conditions").get("recipe_id").getAsString().equals(NS+id),piece);
            check(read(DATA.resolve("recipe/"+id+".json")).getAsJsonObject("result").get("id").getAsString().equals(NS+id),piece);
        }
        for(String lang:List.of("ru_ru","en_us")){
            var dict=read(Path.of("src/main/resources/assets/botanic_thaumaturge/lang/"+lang+".json"));
            for(var node:nodes.values())for(String field:List.of("title","description")){
                String key=node.getAsJsonObject("display").getAsJsonObject(field).get("translate").getAsString();
                check(dict.has(key)&&!dict.get(key).getAsString().isBlank(),lang+" "+key);
            }
        }
    }
}
