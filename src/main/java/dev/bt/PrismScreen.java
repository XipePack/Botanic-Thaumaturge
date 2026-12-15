package dev.bt;
import net.minecraft.client.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid=Bridge.ID,value=Dist.CLIENT)
public final class PrismScreen {
    static final KeyMapping DASH=new KeyMapping("bt.blade.dash",86,KeyMapping.Category.GAMEPLAY);
    static final KeyMapping KEY=new KeyMapping("bt.prism.key",71,KeyMapping.Category.INVENTORY);
    static final KeyMapping EYE=new KeyMapping("bt.res.eye",82,KeyMapping.Category.GAMEPLAY);
    @SubscribeEvent public static void register(RegisterKeyMappingsEvent e){e.register(KEY);e.register(EYE);e.register(DASH);}
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        Minecraft mc=Minecraft.getInstance();
        while(DASH.consumeClick())if(mc.screen==null&&mc.player!=null&&mc.player.getMainHandItem().is(SpiritBlade.LONG.get()))
            net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new SpiritBlade.Dash());
        for(var k:new KeyMapping[]{KEY,EYE})while(k.consumeClick())if(mc.screen==null&&mc.player!=null&&!mc.player.isSpectator()
            &&!VisWings.worn(mc.player).isEmpty())net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new VisWings.Action(k==EYE));
    }
}
