package dev.bt;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import dev.bt.GlassRules.Cell;

final class Greenhouse {
    static final ResourceLocation MANA=ResourceLocation.fromNamespaceAndPath("botania","mana_glass");
    static final ResourceLocation ELF=ResourceLocation.fromNamespaceAndPath("botania","elf_glass");
    static int multiplier(Level l,BlockPos p,BlockPos q){
        if(p.getY()!=q.getY())return 1;
        return GlassRules.multiplier((x,y,z)->{
            var at=p.offset(x,y,z);
            if(!l.hasChunkAt(at))return Cell.MISSING;
            var state=l.getBlockState(at);
            var id=BuiltInRegistries.BLOCK.getKey(state.getBlock());
            if(MANA.equals(id))return Cell.MANA;
            if(ELF.equals(id))return Cell.ELF;
            if(state.is(Blocks.GLASS)||state.getBlock() instanceof StainedGlassBlock)return Cell.GLASS;
            if(state.is(BlockTags.LOGS))return Cell.LOG;
            if(state.getBlock() instanceof DoorBlock)return Cell.DOOR;
            return Cell.OPEN;
        },q.getX()-p.getX(),q.getZ()-p.getZ());
    }
    static boolean roll(Level l,BlockPos p,BlockPos q,int base){
        if(Spirits.blessing(l,p))base=SpiritRules.boosted(base);
        if(l instanceof net.minecraft.server.level.ServerLevel world && world.dimension()==Level.OVERWORLD)
            base=WorldEvents.current(world).chance(base);
        if(Court.aura(l,p)||Court.aura(l,q))base=Math.min(1000,base+(base+1)/2);
        int n=l.random.nextInt(1000);
        // Only the bonus slice needs a structure scan.
        return n<base || n<GlassRules.chance(base,4)&&n<GlassRules.chance(base,multiplier(l,p,q));
    }
}


