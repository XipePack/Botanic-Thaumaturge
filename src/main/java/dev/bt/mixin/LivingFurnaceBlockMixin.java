package dev.bt.mixin;

import dev.bt.LivingSmelter;
import com.leclowndu93150.thaumaturge.content.essentia.advancedfurnace.*;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.*;

@Mixin(value=BlockAdvancedAlchemicalFurnace.class,remap=false)
abstract class LivingFurnaceBlockMixin extends BaseEntityBlock {
    protected LivingFurnaceBlockMixin(BlockBehaviour.Properties properties) { super(properties); }

    @Inject(method="createBlockStateDefinition",at=@At("TAIL"))
    private void bt$addPlateState(StateDefinition.Builder<Block,BlockState> builder,CallbackInfo ci) {
        builder.add(LivingSmelter.PLATED);
    }

    @Inject(method="<init>",at=@At("RETURN"))
    private void bt$defaultPlain(BlockBehaviour.Properties props,CallbackInfo ci) {
        registerDefaultState(defaultBlockState().setValue(LivingSmelter.PLATED,false));
    }

    // Thaumaturge restores the original components. Refund only the added metal.
    @Inject(method="affectNeighborsAfterRemoval",at=@At("HEAD"))
    private void bt$returnPlates(BlockState state,net.minecraft.server.level.ServerLevel level,BlockPos pos,boolean moving,CallbackInfo ci) {
        if(level.isClientSide() || moving || level.getBlockState(pos).is(state.getBlock()) || !state.getValue(LivingSmelter.PLATED)) return;
        Block.popResource(level,pos,new ItemStack(LivingSmelter.item("plate_manasteel"),9));
        Block.popResource(level,pos,new ItemStack(LivingSmelter.item("plate_terrasteel"),9));
    }
}