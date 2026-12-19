package dev.bt;

import java.util.*;
import java.io.*;
import java.nio.file.*;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.*;
import net.minecraft.server.packs.repository.*;
import net.minecraft.server.packs.resources.IoSupplier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddPackFindersEvent;

@EventBusSubscriber(modid=Bridge.ID,value=Dist.CLIENT)
public final class AlloyColors extends AbstractPackResources {
    private static final Map<String,String> SOURCES=new HashMap<>();
    static {
        for(String metal:List.of("manasteel","terrasteel"))
            SOURCES.put("textures/item/plate_"+metal+".png","item/plate_iron.png");
        for(String path:List.of("metal_brass","base_metal","metal_thaumium","alchemical_construct",
            "advanced_alchemical_construct","smelter_basic_side","smelter_basic_front_off","smelter_top",
            "advanced_alchemical_furnace","advanced_alchemical_furnace_on","advanced_alchemical_furnace_tank","advanced_alchemical_furnace_tank_on"))
            SOURCES.put("textures/block/living_"+path+".png","block/"+path+".png");
    }
    private AlloyColors(PackLocationInfo info){super(info);}
    @SubscribeEvent public static void register(AddPackFindersEvent event){
        if(event.getPackType()!=PackType.CLIENT_RESOURCES)return;
        var info=new PackLocationInfo("botanic_thaumaturge:alloys",Component.literal("Botanic Thaumaturge"),PackSource.BUILT_IN,Optional.empty());
        event.addRepositorySource(out->{
            var pack=Pack.readMetaAndCreate(info,new Pack.ResourcesSupplier(){
                public PackResources openPrimary(PackLocationInfo i){return new AlloyColors(i);}
                public PackResources openFull(PackLocationInfo i,Pack.Metadata meta){return new AlloyColors(i);}
            },PackType.CLIENT_RESOURCES,new PackSelectionConfig(true,Pack.Position.BOTTOM,true));
            if(pack!=null)out.accept(pack.hidden());
        });
    }
    public IoSupplier<InputStream> getRootResource(String... path){
        if(path.length!=1||!"pack.mcmeta".equals(path[0]))return null;
        return ()->new ByteArrayInputStream("{\"pack\":{\"description\":\"Living alloys\",\"min_format\":84,\"max_format\":[101,1]}}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
    public IoSupplier<InputStream> getResource(PackType type,Identifier id){
        if(type!=PackType.CLIENT_RESOURCES||!Bridge.ID.equals(id.getNamespace()))return null;
        var source=SOURCES.get(id.getPath());
        return source==null?null:()->colorize(source,id.getPath());
    }
    public void listResources(PackType type,String namespace,String prefix,PackResources.ResourceOutput out){
        if(type!=PackType.CLIENT_RESOURCES||!Bridge.ID.equals(namespace))return;
        for(var path:SOURCES.keySet())if(path.startsWith(prefix+"/")||prefix.isEmpty()){
            var id=Identifier.fromNamespaceAndPath(namespace,path);
            out.accept(id,getResource(type,id));
        }
    }
    public Set<String> getNamespaces(PackType type){return type==PackType.CLIENT_RESOURCES?Set.of(Bridge.ID):Set.of();}
    public void close(){}
    private static InputStream colorize(String source,String target)throws IOException {
        var path=ModList.get().getModFileById("thaumaturge").getFile().getContents().findFile("assets/thaumaturge/textures/"+source).orElseThrow();
        boolean green=target.contains("terrasteel")||source.contains("advanced_alchemical")&&!source.contains("tank")||source.contains("smelter")||source.contains("thaumium");
        try(var stream=path.toURL().openStream();var out=new java.io.ByteArrayOutputStream()){
            var image=javax.imageio.ImageIO.read(stream);
            for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++){
                int c=image.getRGB(x,y),b=c&255,g=c>>8&255,r=c>>16&255;
                if((c>>>24)==0)continue;
                if(source.startsWith("block/") && !source.contains("metal") && (r>g*1.35 && g>b*1.4 || r>180&&g<75))continue;
                int v=(r*3+g*6+b)/10;
                int shine=Math.max(0,v-180);
                int red=green?v*52/100+shine:v*24/100+shine*2;
                int blue=green?v*29/100+shine*2:v*14/10;
                int mid=green?v*127/100:v*92/100+shine;
                image.setRGB(x,y,(c&0xff000000)|Math.min(255,blue)|(Math.min(255,mid)<<8)|(Math.min(255,red)<<16));
            }
            javax.imageio.ImageIO.write(image,"png",out);
            return new ByteArrayInputStream(out.toByteArray());
        }
    }
}
