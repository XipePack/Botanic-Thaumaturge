package dev.bt;
import com.google.gson.*;
import java.util.*;
import java.nio.file.*;
import java.io.*;

public class LexiconTests {
    public static void main(String[] args) throws Exception {
        Path assets=Path.of("src/main/resources/assets");
        Set<String> keys=new TreeSet<>();
        try(var files=Files.walk(assets.resolve("botania/patchouli_books/lexicon/en_us"))) {
            for(Path file:files.filter(p->p.toString().endsWith(".json")).toList()){
                JsonObject obj=JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                for(String field:List.of("name","description")) if(obj.has(field))keys.add(obj.get(field).getAsString());
                if(obj.has("pages")) for(var p:obj.getAsJsonArray("pages"))
                    if(p.getAsJsonObject().has("text"))keys.add(p.getAsJsonObject().get("text").getAsString());
            }
        }
        for(String lang:List.of("ru_ru","en_us")){
            JsonObject dict=JsonParser.parseString(Files.readString(assets.resolve("botanic_thaumaturge/lang/"+lang+".json"))).getAsJsonObject();
            for(int n:new int[]{1,3,5,10}){
                String label=String.format(Locale.ROOT,dict.get("bt.mode.size").getAsString(),n,n);
                if(!label.endsWith(n+"×"+n)||label.contains("%"))throw new AssertionError(label);
                System.out.println(lang+" "+label);
            }
            int rates=0;
            for(String key:keys){
                if(!dict.has(key))throw new AssertionError(key);
                String raw=dict.get(key).getAsString();
                String rendered=String.format(Locale.ROOT,raw);
                if(rendered.contains("%%") || rendered.contains("Format error"))throw new AssertionError(key);
                if(rendered.contains("%"))rates++;
                if(key.equals("bt.flowers.diamond_reed") && !rendered.contains("15%"))throw new AssertionError(key);
            }
            System.out.println(lang+" "+keys.size()+" entries formatted including "+rates+" rates");
        }
    }
}

