package dev.bt;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
enum MineKind {
    AMETHYST("mine"), LIGHT("luminarium_mine"), ENDER("ender_pearl_mine"), GOLD("gold_mine"), THAUM("thaumium_mine");
    final String texture;
    MineKind(String texture){ this.texture=texture; }
    Item item(){
        return switch(this){
            case AMETHYST -> Items.AMETHYST_SHARD;
            case LIGHT -> Meteor.LUMINARIUM.get();
            case THAUM -> net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("thaumaturge:ingot_thaumium"));
            case GOLD -> Items.GOLD_INGOT;
            case ENDER -> Items.ENDER_PEARL;
        };
    }
    boolean matches(Herald h){
        if(h.dark())return this==THAUM||this==LIGHT;
        var kind=switch(this){
            case THAUM -> Herald.Kind.DARK;
            case AMETHYST -> Herald.Kind.CRYSTAL;
            case LIGHT -> Herald.Kind.DREAM;
            case GOLD -> Herald.Kind.FRACTURED;
            case ENDER -> Herald.Kind.TWILIGHT;
        };
        return h.getType()==kind.type.get();
    }
}
