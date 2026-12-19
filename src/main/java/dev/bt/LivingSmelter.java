package dev.bt;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid=Bridge.ID)
public final class LivingSmelter {
    public static final BooleanProperty PLATED = BooleanProperty.create("bt_plated");
    private static final List<String> PLATES = List.of("plate_manasteel","plate_terrasteel");
    private static final List<String> PARTS = List.of("living_alembic","living_construct","living_housing","living_smelter");
    private static ResourceLocation id(String key) { return ResourceLocation.fromNamespaceAndPath(Bridge.ID,key); }
    public static Item item(String key) { return BuiltInRegistries.ITEM.get(id(key)); }

    @SubscribeEvent public static void register(RegisterEvent event) {
        event.register(Registries.BLOCK, h -> {
            for(String part : PARTS) h.register(id(part), new Block(BlockBehaviour.Properties.of()
                    .strength(4,8).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
        });
        event.register(Registries.ITEM, h -> {
            for(String plate : PLATES) h.register(id(plate),new Item(new Item.Properties()));
            for(String part : PARTS) h.register(id(part),new BlockItem(BuiltInRegistries.BLOCK.get(id(part)),new Item.Properties()));
        });
    }

    @SubscribeEvent public static void display(BuildCreativeModeTabContentsEvent event) {
        if(!event.getTabKey().location().equals(id("main"))) return;
        for(String plate : PLATES) event.accept(item(plate));
        for(String part : PARTS) event.accept(item(part));
    }
}