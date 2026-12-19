package dev.bt;
import java.nio.file.*;
import javax.imageio.ImageIO;
import java.util.*;
import com.google.gson.JsonParser;

class SpiritTests {
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);}
    public static void main(String[] args)throws Exception{
        // Check the four axes, a diagonal, a full orbit and a wrap across north.
        check(SpiritRules.heading(0,1,1)==0 && SpiritRules.heading(1,0,1)==-90
            && SpiritRules.heading(-1,0,1)==90 && Math.abs(SpiritRules.heading(0,-1,1))==180
            && SpiritRules.heading(1,1,0)==-45 && SpiritRules.heading(0,0,17)==17,"flight axes");
        check(SpiritRules.steering(179,-179,30)==181 && SpiritRules.steering(-179,179,30)==-181,"short turn");
        float facing=0;
        for(int i=0;i<720;i++){
            double a=Math.toRadians(i);
            facing=SpiritRules.steering(facing,SpiritRules.heading(-Math.sin(a),Math.cos(a),facing),30);
            check(Math.abs(facing-i)<.01,"orbit "+i);
        }
        var b=Path.of("src/main/resources/assets/botanic_thaumaturge");
        for(String id:List.of("flower_fairy","astral_deer","mana_dragon","flux_parasite","void_watcher")){
            var design=new SpiritDesign(id);
            Set<String> nodes=new HashSet<>();nodes.add("root");
            for(var j:design.joints)check(nodes.contains(j.parent())&&nodes.add(j.name()),id);
            for(var box:design.boxes)check(nodes.contains(box.parent())&&box.v()+box.d()+box.h()<=256&&box.u()+2*(box.w()+box.d())<=256,id);
            int variants=id.equals("flower_fairy")?16:id.equals("mana_dragon")?4:0;
            for(int i=-2;i<variants;i++){
                var png=b.resolve("textures/entity/"+id+(i==-2?"_light":i==-1?"":"_"+i)+".png");
                var image=ImageIO.read(png.toFile());
                check(image.getWidth()==256&&image.getHeight()==256,id);
            }
            check(Files.exists(b.resolve("models/item/"+id+"_spawn_egg.json")),id);
            for(var lang:List.of("ru_ru","en_us")){
                var dict=JsonParser.parseString(Files.readString(b.resolve("lang/"+lang+".json"))).getAsJsonObject();
                for(var k:List.of("entity.botanic_thaumaturge."+id,"item.botanic_thaumaturge."+id+"_spawn_egg","bt.fauna."+id,"bt.fauna."+id+".loot"))
                    check(!dict.get(k).getAsString().contains("??"),k);
            }
        }
        var root=Path.of("src/main/resources");
        var lex=root.resolve("assets/botania/patchouli_books/lexicon/en_us/entries/bt_fauna");
        var research=root.resolve("data/botanic_thaumaturge/thaumaturge/research_entry");
        for(String id:List.of("mana_eater","tainted_ent","astral_guardian","blood_maw","void_wanderer","flower_fairy","astral_deer","mana_dragon","flux_parasite","void_watcher")){
            var png=ImageIO.read(b.resolve("textures/item/portrait_"+id+".png").toFile());
            check(png.getWidth()==48&&png.getHeight()==48&&png.getRGB(0,0)==0,id);
            var p=JsonParser.parseString(Files.readString(lex.resolve(id+".json"))).getAsJsonObject();
            var q=JsonParser.parseString(Files.readString(research.resolve("field_"+id+".json"))).getAsJsonObject();
            var item="botanic_thaumaturge:portrait_"+id;
            check(p.get("icon").getAsString().equals(item)&&q.getAsJsonArray("icons").get(0).getAsString().equals(item)
                &&p.getAsJsonArray("pages").get(0).getAsJsonObject().get("item").getAsString().equals(item),id);
            check(Files.exists(b.resolve("models/item/"+id+"_spawn_egg.json")),id);
        }
        var icon=ImageIO.read(b.resolve("textures/mob_effect/vis_lock.png").toFile());
        check(icon.getWidth()==18&&icon.getHeight()==18&&icon.getRGB(9,9)!=0,"vis icon");
        for(int i=0;i<4;i++)check(Files.exists(b.resolve("textures/entity/mana_dragon_"+i+"_light.png")),"light");
        for(int initial:new int[]{0,250,9900,10000})for(int source:new int[]{0,1,100,10000,500000}){
            int[] tablet={source};
            int amount=SpiritRules.draw(initial,()->tablet[0],change->tablet[0]+=change);
            check(amount==Math.min(10000-initial,source)&&amount+tablet[0]==source,"transfer");
            check(SpiritRules.draw(initial,()->source,change->{})==0,"refused transfer");
        }
        check(SpiritRules.boosted(50)==60&&SpiritRules.boosted(5)==6,"fairy");
        check(SpiritRules.skin(0)==0&&SpiritRules.skin(1)==1&&SpiritRules.skin(3000)==2&&SpiritRules.skin(7500)==3,"skin");
        for(int mana=0;mana<=10000;mana++)for(int stored:new int[]{0,960,999,1000}){
            int n=SpiritRules.charge(mana,stored,1000);
            check(n>=0&&n<=100&&n+stored<=1000&&mana-n>=Math.min(mana,100),"mana");
        }
    }
}
