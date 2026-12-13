package dev.bt.mixin;

import dev.bt.Relics;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(
   targets = {"velrondevs.botania.common.impl.mana.ManaItemHandlerImpl"},
   remap = false
)
abstract class ManaPaymentMixin {
   @ModifyVariable(
      method = {"requestManaExact", "requestMana"},
      at = @At("HEAD"),
      argsOnly = true,
      index = 4,
      require = 2,
      remap = false
   )
   private boolean bt$heart(boolean var1, ItemStack var2, Player var3, int var4, boolean var5) {
      return var1 && !Relics.waive(var2, var3, var4);
   }
}
