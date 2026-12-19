package dev.bt.mixin;
import dev.bt.Court;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets="dev.bt.ManaBloom",remap=false)
abstract class CourtManaMixin {
    @Shadow int mana;
    @Unique private int bt$before;
    @Inject(method="tick",at=@At("HEAD"))
    private void bt$begin(CallbackInfo ci){bt$before=mana;}
    @Inject(method="transfer",at=@At("HEAD"))
    private void bt$bonus(ServerLevel l,BlockPos p,CallbackInfo ci){
        int produced=mana-bt$before;
        if(produced>0 && Court.aura(l,p))mana=Math.min(1000000,mana+Math.max(1,produced/4));
    }
    @Inject(method="transfer",at=@At("RETURN"))
    private void bt$reset(CallbackInfo ci){bt$before=mana;}
}
