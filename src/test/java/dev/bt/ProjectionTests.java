package dev.bt;
import java.nio.file.*;
import com.google.gson.*;
public class ProjectionTests {
 public static void main(String[] args)throws Exception{
  var page=JsonParser.parseString(Files.readString(Path.of("src/main/resources/assets/botania/patchouli_books/lexicon/en_us/entries/botanic_thaumaturge/bt_resonator.json"))).getAsJsonObject().getAsJsonArray("pages").get(1).getAsJsonObject();
  if(!page.get("enable_visualize").getAsBoolean()||!page.get("type").getAsString().equals("patchouli:multiblock"))throw new AssertionError();
  var obj=page.getAsJsonObject("multiblock");
  var grid=obj.getAsJsonArray("pattern");
  var map=obj.getAsJsonObject("mapping");
  if(grid.size()!=5)throw new AssertionError();
  for(int y=0;y<5;y++)for(int x=-5;x<=5;x++)for(int z=-5;z<=5;z++){
   String expected="_";
   if(x==0&&z==0)expected=new String[]{"botanic_thaumaturge:prism_altar"," "," "," ","botanic_thaumaturge:prism_link"}[y];
   for(var d:ResonanceRules.RING)if(x==d[0]&&z==d[1]&&y==0)expected="botanic_thaumaturge:prism_pedestal";
   for(var d:ResonanceRules.TOWERS)if(x==d[0]&&z==d[1]&&y<4)expected=new String[]{"minecraft:quartz_bricks","minecraft:quartz_pillar[axis=y]","minecraft:quartz_pillar[axis=y]","botanic_thaumaturge:awakened_vis_crystal"}[y];
   var layer=grid.get(4-y).getAsJsonArray();
   String row=layer.get(5+z).getAsString(),key=row.substring(x+5,x+6);
   if(row.length()!=11||layer.size()!=11||!expected.equals(map.has(key)?map.get(key).getAsString():key)||key.equals("0")!=(x==0&&y==0&&z==0))throw new AssertionError(expected);
  }
 }
}
