package dev.bt.mixin;

import dev.bt.LivingSmelter;
import com.leclowndu93150.thaumaturge.content.essentia.advancedfurnace.*;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value=BlockEntityAdvancedAlchemicalFurnace.class,remap=false)
abstract class LivingFurnaceCycleMixin {
    @Shadow private int cooldown;

    @Inject(method="runCycle",at=@At("HEAD"))
    private void bt$accelerate(ServerLevel level,BlockPos pos,CallbackInfo ci) {
        if(cooldown<=1 || level.getGameTime()%4!=0) return;
        var furnace=(BlockEntityAdvancedAlchemicalFurnace)(Object)this;
        if(!furnace.getBlockState().getValue(LivingSmelter.PLATED)) return;
        --cooldown;
        if(level.getGameTime()%12==0)
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER,pos.getX()+0.5,pos.getY()+2.1,pos.getZ()+0.5,2,0.42,0.08,0.42,0);
    }
}