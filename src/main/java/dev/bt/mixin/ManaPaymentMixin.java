package dev.bt.mixin;
import dev.bt.Relics;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(targets="velrondevs.botania.common.impl.mana.ManaItemHandlerImpl",remap=false)
abstract class ManaPaymentMixin {
    @ModifyVariable(method={"requestManaExact","requestMana"},at=@At("HEAD"),argsOnly=true,index=4,require=2,remap=false)
    private boolean bt$heart(boolean consume,ItemStack tool,Player player,int amount,boolean original){
        return consume && !Relics.waive(tool,player,amount);
    }
}
