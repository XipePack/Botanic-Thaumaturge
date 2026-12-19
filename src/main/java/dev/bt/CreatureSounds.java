package dev.bt;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid=Bridge.ID)
public final class CreatureSounds {
    private static final Map<String,SoundEvent> VOICES=new LinkedHashMap<>();
    static {
        define("flower_fairy", "ambient hurt death power");
        define("astral_deer", "ambient hurt death power");
        define("mana_dragon", "ambient hurt death power strike");
        define("flux_parasite", "ambient hurt death strike power disable");
        define("void_watcher", "ambient hurt death strike power");
        define("tainted_ent", "ambient hurt death strike power");
        define("mana_eater", "ambient hurt death strike power");
        define("astral_guardian", "ambient hurt death strike power teleport");
        define("blood_maw", "ambient hurt death strike");
        define("void_wanderer", "ambient hurt death strike teleport");
        define("lunar_guardian", "ambient hurt death leap land fold roll stun bolt stone");
    }
    private static void define(String mob,String actions){
        for(String action:actions.split(" ")){
            String key="entity."+mob+"."+action;
            VOICES.put(key,SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(Bridge.ID,key)));
        }
    }
    @SubscribeEvent public static void register(RegisterEvent event){
        event.register(Registries.SOUND_EVENT,helper->VOICES.values().forEach(s->helper.register(s.getLocation(),s)));
    }
    static SoundEvent sound(String mob,String action){
        return java.util.Objects.requireNonNull(VOICES.get("entity."+mob+"."+action));
    }
}
