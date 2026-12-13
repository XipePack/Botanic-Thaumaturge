package dev.bt;

import com.leclowndu93150.thaumaturge.api.items.RechargeAccess;
import com.leclowndu93150.thaumaturge.api.wands.WandVis;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

final class VisLock {
   static final Map<ServerPlayer, IdentityHashMap<ItemStack, VisLock.Limit>> limits = new WeakHashMap<>();

   static void tick(Post var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         if (!var1.hasEffect(Spirits.LOCK)) {
            limits.remove(var1);
         } else {
            IdentityHashMap var12 = limits.get(var1);
            IdentityHashMap var3 = new IdentityHashMap();
            Inventory var4 = var1.getInventory();

            for (int var5 = 0; var5 < var4.getContainerSize(); var5++) {
               ItemStack var6 = var4.getItem(var5);
               if (!var6.isEmpty()) {
                  VisLock.Limit var7 = var12 == null ? null : (VisLock.Limit)var12.get(var6);
                  if (!(var6.getItem() instanceof ItemWand)) {
                     if (RechargeAccess.isRechargeable(var6)) {
                        int var13 = RechargeAccess.storedVis(var6);
                        if (var7 != null && var7.wand() == null && var13 > var7.charge()) {
                           RechargeAccess.spendVis(var6, var13 - var7.charge());
                        }

                        var3.put(var6, new VisLock.Limit(null, RechargeAccess.storedVis(var6)));
                     }
                  } else {
                     WandVis var8 = WandVisHelper.getAllVis(var6);
                     if (var7 != null && var7.wand() != null) {
                        WandVis var9 = var8;

                        for (ResourceKey var11 : var8.centivis().keySet()) {
                           if (var8.amount(var11) > var7.wand().amount(var11)) {
                              var9 = var9.with(var11, var7.wand().amount(var11));
                           }
                        }

                        if (var9 != var8) {
                           WandVisHelper.setAllVis(var6, var9);
                        }

                        var8 = var9;
                     }

                     var3.put(var6, new VisLock.Limit(var8, 0));
                  }
               }
            }

            limits.put(var1, var3);
         }
      }
   }

   record Limit(WandVis wand, int charge) {
   }
}
