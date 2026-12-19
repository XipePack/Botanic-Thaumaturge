package dev.bt;

import java.util.List;
import java.util.function.Supplier;
import com.leclowndu93150.thaumaturge.api.golems.GolemTrait;
import com.leclowndu93150.thaumaturge.api.golems.parts.GolemMaterial;
import com.leclowndu93150.thaumaturge.api.golems.seals.*;
import com.leclowndu93150.thaumaturge.content.golem.ItemSealPlacer;
import com.leclowndu93150.thaumaturge.content.golem.seals.behavior.HarvestBehavior;
import com.leclowndu93150.thaumaturge.registry.TTSeals;
import static com.leclowndu93150.thaumaturge.registry.TTGolemTraits.*;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid=Bridge.ID)
public final class BotanicalGolemancy {
    private static Identifier id(String key){return Identifier.fromNamespaceAndPath(Bridge.ID,key);}
    private static Item item(Identifier key){return BuiltInRegistries.ITEM.getOptional(key).orElseThrow();}
    private record Upgrade(String key,Supplier<SealType> source){
        Identifier name(){return id("verdant_seal_"+key);}
        @SuppressWarnings("unchecked")
        SealType create(){
            var original=source.get();
            var b=SealType.builder(original::newBehavior)
                    .placement(original.placement()).placer(()->item(name()))
                    .icon(id("item/"+name().getPath()));
            original.filter().ifPresent(f->b.filter(f.slots(),f.mode()));
            if(original.hasArea()) b.area();
            if(!original.settings().isEmpty()) b.settings(original.settings().toArray(SealSetting[]::new));
            if(original.showsSettings()) b.showSettings();
            if(!original.requiredTraits().isEmpty()) b.requires(original.requiredTraits().toArray(Holder[]::new));
            if(!original.forbiddenTraits().isEmpty()) b.forbids(original.forbiddenTraits().toArray(Holder[]::new));
            if(key.equals("harvest")) b.persistent(HarvestBehavior.CODEC,HarvestBehavior.class);
            return b.build();
        }
    }
    private static final List<Upgrade> SEALS=List.of(
        new Upgrade("pickup",()->TTSeals.PICKUP_ADVANCED.get()),new Upgrade("fill",()->TTSeals.FILL_ADVANCED.get()),
        new Upgrade("empty",()->TTSeals.EMPTY_ADVANCED.get()),new Upgrade("guard",()->TTSeals.GUARD_ADVANCED.get()),
        new Upgrade("breaker",()->TTSeals.BREAKER_ADVANCED.get()),new Upgrade("harvest",()->TTSeals.HARVEST.get()),
        new Upgrade("lumber",()->TTSeals.LUMBER.get()),new Upgrade("butcher",()->TTSeals.BUTCHER.get()),
        new Upgrade("use",()->TTSeals.USE.get()),new Upgrade("provider",()->TTSeals.PROVIDER.get()),new Upgrade("stock",()->TTSeals.STOCK.get()));

    private static void material(RegisterEvent.RegisterHelper<GolemMaterial> registry,String key,String metal,
         int rgb,int health,int armor,int damage,boolean complex,List<Holder<GolemTrait>> traits){
        var ingot=Identifier.parse(metal+"_ingot");
        var gear=Identifier.parse("thaumaturge:mechanism_"+(complex?"complex":"simple"));
        registry.register(id(key),new GolemMaterial(List.of(id("frame_"+key)),
                id("textures/block/frame_"+key+".png"),rgb,health,armor,damage,
                ()->new ItemStack(item(ingot)),()->new ItemStack(item(gear)),traits));
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void register(RegisterEvent event){
        event.register(Registries.ITEM,h->{
            for(var seal:SEALS)h.register(seal.name(),new ItemSealPlacer(seal.name(),new Item.Properties().setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM,seal.name()))));
        });
        event.register(GolemMaterial.REGISTRY_KEY,h->{
            material(h,"manasteel","botania:manasteel",0x459be6,18,5,3,false,List.of(LIGHT,DEFT));
            material(h,"terrasteel","botania:terrasteel",0x65bf35,30,11,6,true,List.of(HEAVY,ARMORED,REPAIR));
            material(h,"aurite",Bridge.ID+":aurite",0xff8a82,20,6,3,true,List.of(SMART,DEFT));
            material(h,"thalassite",Bridge.ID+":thalassite",0x26ddbb,24,7,4,true,List.of(LIGHT,HAULER));
        });
        event.register(SealType.REGISTRY_KEY,h->{
            for(var seal:SEALS)h.register(seal.name(),seal.create());
        });
    }
    @SubscribeEvent public static void display(BuildCreativeModeTabContentsEvent event){
        if(event.getTabKey().identifier().equals(id("main")))for(var s:SEALS)event.accept(item(s.name()));
    }
}