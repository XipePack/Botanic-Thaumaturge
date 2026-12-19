package dev.bt.mixin;
import com.leclowndu93150.thaumaturge.content.golem.seals.SealEntity;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=SealEntity.class,remap=false)
abstract class VerdantSealMixin {
    // TAIL is after the native pulse. Stopped seals return before it.
    @Inject(method="tick(Lnet/minecraft/server/level/ServerLevel;)V",at=@At("TAIL"),remap=false)
    private void bt$secondPulse(ServerLevel level,CallbackInfo ci){
        SealEntity seal=(SealEntity)(Object)this;
        var id=seal.typeId();
        if(id.getNamespace().equals("botanic_thaumaturge") && id.getPath().startsWith("verdant_seal_")
                && !seal.isStoppedByRedstone(level))seal.behavior().tick(level,seal);
    }
}