package dev.bt;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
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
    private static Identifier id(String key) { return Identifier.fromNamespaceAndPath(Bridge.ID,key); }
    public static Item item(String key) { return BuiltInRegistries.ITEM.getValue(id(key)); }

    @SubscribeEvent public static void register(RegisterEvent event) {
        event.register(Registries.BLOCK, h -> {
            for(String part : PARTS) h.register(id(part), new Block(BlockBehaviour.Properties.of().setId(net.minecraft.resources.ResourceKey.create(Registries.BLOCK,id(part)))
                    .strength(4,8).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
        });
        event.register(Registries.ITEM, h -> {
            for(String plate : PLATES) h.register(id(plate),new Item(new Item.Properties().setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM,id(plate)))));
            for(String part : PARTS) h.register(id(part),new BlockItem(BuiltInRegistries.BLOCK.getValue(id(part)),new Item.Properties().setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM,id(part)))));
        });
    }

    @SubscribeEvent public static void display(BuildCreativeModeTabContentsEvent event) {
        if(!event.getTabKey().identifier().equals(id("main"))) return;
        for(String plate : PLATES) event.accept(item(plate));
        for(String part : PARTS) event.accept(item(part));
    }
}