package dev.bt;

import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.WoodType;

final class Architecture {
    static final net.neoforged.neoforge.registries.DeferredItem<net.minecraft.world.item.Item> INGOT=Bridge.ITEMS.registerSimpleItem("cuprium_ingot");
    static final net.neoforged.neoforge.registries.DeferredItem<net.minecraft.world.item.Item> NUGGET=Bridge.ITEMS.registerSimpleItem("cuprium_nugget");

    static void register(){
        for(var tree:Grove.values()){
            String id=tree.id+"_";
            Block wood=switch(tree){
                case MANA -> Blocks.WARPED_PLANKS;
                case WILLOW -> Blocks.CHERRY_PLANKS;
                case BALANCE -> Blocks.OAK_PLANKS;
                case VOID -> Blocks.CRIMSON_PLANKS;
            };
            family(id,wood,true);
            item(id+"fence",FenceBlock::new,Blocks.OAK_FENCE);
            item(id+"fence_gate",p->new FenceGateBlock(WoodType.OAK,p),Blocks.OAK_FENCE_GATE);
            item(id+"panel",Block::new,wood);
            item(id+"pillar",RotatedPillarBlock::new,wood);
            item(id+"lamp",p->new Block(p.lightLevel(state->15)),wood);
        }
        family("aurite_",Blocks.STONE_BRICKS,false);
        family("cuprium_",Blocks.STONE_BRICKS,false);
        item("cuprium_block",Block::new,Blocks.COPPER_BLOCK);

        family("thalassite_",Blocks.STONE_BRICKS,false);
    }

    private static void family(String id,Block base,boolean wood){
        item(id+(wood?"planks":"bricks"),Block::new,base);
        item(id+"slab",SlabBlock::new,wood?Blocks.OAK_SLAB:Blocks.STONE_BRICK_SLAB);
        item(id+"stairs",p->new StairBlock(base.defaultBlockState(),p),wood?Blocks.OAK_STAIRS:Blocks.STONE_BRICK_STAIRS);
        if(!wood)item(id+"relief",Block::new,base);
    }

    private static <B extends Block> void item(String id,java.util.function.Function<Properties,B> factory,Block template){
        var block=Bridge.BLOCKS.registerBlock(id,factory,()->Properties.ofFullCopy(template));
        Bridge.ITEMS.registerSimpleBlockItem(block);
    }
}
