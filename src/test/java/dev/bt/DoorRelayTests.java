package dev.bt;
import java.nio.file.*;
import com.google.gson.*;
import java.util.*;
import javax.imageio.ImageIO;
import org.joml.Vector3f;
import org.joml.Quaternionf;

public class DoorRelayTests {
    static Path root=Path.of("src/main/resources");
    static JsonObject json(String path)throws Exception{
        return JsonParser.parseString(Files.readString(root.resolve(path+".json"))).getAsJsonObject();
    }
    static void check(boolean yes,String message){if(!yes)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        String a="assets/botanic_thaumaturge/",data="data/botanic_thaumaturge/";
        var ids=json("data/minecraft/tags/block/doors").getAsJsonArray("values");
        check(ids.size()==19 && ids.equals(json("data/minecraft/tags/item/doors").get("values")),"tags");
        Set<String> names=new HashSet<>();
        for(var element:ids){
            String key=element.getAsString(), id=key.split(":")[1];
            check(names.add(key),key);
            var variants=json(a+"blockstates/"+id).getAsJsonObject("variants");
            check(variants.size()==32,id);
            for(var variant:variants.entrySet()){
                var spec=variant.getValue().getAsJsonObject();
                var model=json(a+"models/"+spec.get("model").getAsString().split(":")[1]);
                check(model.get("render_type").getAsString().equals("minecraft:translucent"),id);
                check(spec.get("y").getAsJsonPrimitive().isNumber(),id);
            }
            for(String suffix:List.of("item/"+id,"block/"+id+"_top","block/"+id+"_bottom")){
                var tex=ImageIO.read(root.resolve(a+"textures/"+suffix+".png").toFile());
                check(tex.getWidth()==16 && tex.getHeight()==16 && tex.getColorModel().hasAlpha(),suffix);
            }
            for(String lang:List.of("ru_ru","en_us"))
                check(json(a+"lang/"+lang).has("block.botanic_thaumaturge."+id),id);
            var recipe=json(data+"recipe/"+id);
            check(recipe.getAsJsonObject("result").get("id").getAsString().equals(key),id);
            check(recipe.getAsJsonObject("result").get("count").getAsInt()==3,id);
            String base=id.substring(0,id.length()-5);
            String ns=base.equals("elf_glass")||base.equals("mana_glass")?"botania":"minecraft";
            check(recipe.getAsJsonObject("key").get("G").getAsString().equals(ns+":"+base),id);
            check(json(data+"loot_table/blocks/"+id).toString().contains("\"half\":\"lower\""),id);
        }
        int count=0;
        for(int x=-32;x<=32;x++)for(int y=-32;y<=32;y++)for(int z=-32;z<=32;z++){
            int length=x*x+y*y+z*z;
            if(length==0 || length>1024)continue;
            var aim=RelayAim.towards(x,y,z);
            var face=new Quaternionf().rotateY(aim.yaw()).rotateX(aim.pitch()).transform(new Vector3f(0,0,-1));
            if(!(face.distance(new Vector3f(x,y,z).normalize())<0.00001f))throw new AssertionError(face);
            count++;
        }
        System.out.println(count+" spreader targets verified, 19 doors and 608 block states");
    }
}

