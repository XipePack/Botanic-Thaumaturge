package dev.bt;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(
   modid = "botanic_thaumaturge",
   value = {Dist.CLIENT}
)
public final class PrismScreen {
   static final KeyMapping DASH = new KeyMapping("bt.blade.dash", 86, "key.categories.gameplay");
   static final KeyMapping KEY = new KeyMapping("bt.prism.key", 71, "key.categories.inventory");
   static final KeyMapping EYE = new KeyMapping("bt.res.eye", 82, "key.categories.gameplay");

   @SubscribeEvent
   public static void register(RegisterKeyMappingsEvent var0) {
      var0.register(KEY);
      var0.register(EYE);
      var0.register(DASH);
   }

   @SubscribeEvent
   public static void tick(Post var0) {
      Minecraft var1 = Minecraft.getInstance();

      while (DASH.consumeClick()) {
         if (var1.screen == null && var1.player != null && var1.player.getMainHandItem().is((Item)SpiritBlade.LONG.get())) {
            PacketDistributor.sendToServer(new SpiritBlade.Dash(), new CustomPacketPayload[0]);
         }
      }

      for (KeyMapping var5 : new KeyMapping[]{KEY, EYE}) {
         while (var5.consumeClick()) {
            if (var1.screen == null && var1.player != null && !var1.player.isSpectator() && !VisWings.worn(var1.player).isEmpty()) {
               PacketDistributor.sendToServer(new VisWings.Action(var5 == EYE), new CustomPacketPayload[0]);
            }
         }
      }
   }
}
