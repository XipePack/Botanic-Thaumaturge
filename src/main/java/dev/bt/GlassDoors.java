package dev.bt;

import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;

final class GlassDoors {
    static void register(){
        add("glass_door");
        for(var dye:DyeColor.values())add(dye.getName()+"_stained_glass_door");
        add("mana_glass_door");
        add("elf_glass_door");
    }
    private static void add(String name){
        var door=Bridge.BLOCKS.registerBlock(name,p->new DoorBlock(BlockSetType.COPPER,p),
            ()->BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_DOOR).sound(SoundType.GLASS)
            .noOcclusion().strength(0.7f).isViewBlocking((s,l,p)->false).isSuffocating((s,l,p)->false));
        Bridge.ITEMS.registerItem(name,pr->new DoubleHighBlockItem(door.get(),pr.useBlockDescriptionPrefix()));
    }
}
