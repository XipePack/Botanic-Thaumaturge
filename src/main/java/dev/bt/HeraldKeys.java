package dev.bt;
import net.minecraft.client.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.network.PacketDistributor;
@EventBusSubscriber(modid=Bridge.ID,value=Dist.CLIENT)
public final class HeraldKeys {
    static final KeyMapping CALL=new KeyMapping("bt.herald.key",72,KeyMapping.Category.GAMEPLAY);
    @SubscribeEvent public static void register(RegisterKeyMappingsEvent event){event.register(CALL);}
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        var client=Minecraft.getInstance();
        while(CALL.consumeClick())if(client.screen==null&&client.player!=null&&!client.player.isSpectator())
            net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new HeraldCall(client.crosshairPickEntity instanceof Herald h?h.getId():-1));
    }
}
