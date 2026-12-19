package dev.bt;
import com.google.gson.*;
import java.util.*;
import java.nio.file.*;

public class ProgressionTests {
    static void check(boolean ok, String error) {
        if (!ok) throw new AssertionError(error);
    }
    public static void main(String[] args) throws Exception {
        Path res=Path.of("src/main/resources");
        var nodes=new HashMap<String,Set<String>>();
        var coords=new HashSet<String>();
        try(var files=Files.list(res.resolve("data/botanic_thaumaturge/thaumaturge/research_entry"))) {
            for(var f:files.toList()){
                var obj=JsonParser.parseString(Files.readString(f)).getAsJsonObject();
                String key="botanic_thaumaturge:"+f.getFileName().toString().replace(".json","");
                for(String axis:List.of("column","row")){
                    var value=obj.getAsJsonPrimitive(axis);
                    check(value.isNumber() && value.getAsString().matches("-?[0-9]+"),key+" "+axis+" "+value);
                    value.getAsBigDecimal().intValueExact();
                }
                check(coords.add(obj.get("category")+":"+obj.get("column")+","+obj.get("row")),key);
                var parents=new HashSet<String>();
                for(var p:obj.getAsJsonArray("parents")) parents.add(p.getAsString());
                check(parents.isEmpty()==key.equals("botanic_thaumaturge:essentia"),key);
                nodes.put(key,parents);
            }
        }
        var done=new HashSet<String>();
        while(done.size()<nodes.size()){
            int before=done.size();
            nodes.forEach((id,parents)->{if(parents.stream().allMatch(parent->parent.startsWith("thaumaturge:")||done.contains(parent)))done.add(id);});
            check(before<done.size(),"Unreachable research");
        }
        check(done.size()==113,"Research count");
        var original=JsonParser.parseString(args.length>0 ? Files.readString(Path.of(args[0])) :
            "{'name':'botania.entry.flowers','category':'botania:basics','pages':[{'type':'text'}]}").getAsJsonObject();
        var result=MysticalPages.extend(original);
        var pages=result.getAsJsonArray("pages");
        int start=original.getAsJsonArray("pages").size();
        for(int i=0;i<start;i++)check(original.getAsJsonArray("pages").get(i).equals(pages.get(i)),"Original page "+i);
        check(MysticalPages.extend(result)==result,"Duplicate pages");
        var flowers=new HashSet<String>();
        for(int i=start;i<pages.size();i++){
            var p=pages.get(i).getAsJsonObject();
            if(p.has("item")) flowers.add(p.get("item").getAsString());
        }
        check(flowers.size()==11,"Mystical flowers");
        System.out.println(done.size()+" reachable nodes, "+start+" original pages + "+(pages.size()-start)+" new pages");
    }
}

