package dev.bt;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

final class VaultMenu extends AbstractContainerMenu {
   static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, "botanic_thaumaturge");
   static final DeferredHolder<MenuType<?>, MenuType<VaultMenu>> MINE = menu("amethyst_mine", MineKind.AMETHYST);
   static final DeferredHolder<MenuType<?>, MenuType<VaultMenu>> LIGHT=menu("luminarium_mine",MineKind.LIGHT);
   static final DeferredHolder<MenuType<?>, MenuType<VaultMenu>> ENDER=menu("ender_pearl_mine",MineKind.ENDER);
   static final DeferredHolder<MenuType<?>, MenuType<VaultMenu>> GOLD=menu("gold_mine",MineKind.GOLD);
   static final DeferredHolder<MenuType<?>, MenuType<VaultMenu>> THAUM=menu("thaumium_mine",MineKind.THAUM);
   final MineKind mine;
   private final Container box;

   private static DeferredHolder<MenuType<?>, MenuType<VaultMenu>> menu(String var0, MineKind var1) {
      return MENUS.register(var0, () -> IMenuTypeExtension.create((var1x, var2, var3) -> new VaultMenu(var1x, var2, new SimpleContainer(27), var1)));
   }

   static boolean accepts(MineKind var0, ItemStack var1) {
      return var1.is(var0.item());
   }

   VaultMenu(int var1, Inventory var2, Container var3, final MineKind var4) {
      super(switch(var4){case AMETHYST->MINE.get();case LIGHT->LIGHT.get();case ENDER->ENDER.get();case GOLD->GOLD.get();case THAUM->THAUM.get();},var1);
      this.mine = var4;
      this.box = var3;
      var3.startOpen(var2.player);

      for (int var5 = 0; var5 < 27; var5++) {
         this.addSlot(new Slot(var3, var5, 8 + var5 % 9 * 18, 18 + var5 / 9 * 18) {
            public boolean mayPlace(ItemStack var1) {
               return VaultMenu.accepts(var4, var1);
            }
         });
      }

      for (int var6 = 0; var6 < 27; var6++) {
         this.addSlot(new Slot(var2, var6 + 9, 8 + var6 % 9 * 18, 85 + var6 / 9 * 18));
      }

      for (int var7 = 0; var7 < 9; var7++) {
         this.addSlot(new Slot(var2, var7, 8 + var7 * 18, 143));
      }
   }

   public boolean stillValid(Player var1) {
      return this.box.stillValid(var1);
   }

   public void removed(Player var1) {
      super.removed(var1);
      this.box.stopOpen(var1);
   }

   public ItemStack quickMoveStack(Player var1, int var2) {
      Slot var3 = this.getSlot(var2);
      ItemStack var4 = var3.getItem();
      if (!var4.isEmpty() && (var2 < 27 || accepts(this.mine, var4))) {
         ItemStack var5 = var4.copy();
         if (var2 < 27 ? this.moveItemStackTo(var4, 27, 63, true) : this.moveItemStackTo(var4, 0, 27, false)) {
            if (var4.isEmpty()) {
               var3.setByPlayer(ItemStack.EMPTY);
            } else {
               var3.setChanged();
            }

            var3.onTake(var1, var4);
            return var5;
         } else {
            return ItemStack.EMPTY;
         }
      } else {
         return ItemStack.EMPTY;
      }
   }
}
