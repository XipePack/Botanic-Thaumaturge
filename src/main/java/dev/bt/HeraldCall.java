package dev.bt;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.*;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
record HeraldCall(int target) implements CustomPacketPayload {
    static final Type<HeraldCall> TYPE=new Type<>(Meteor.id("herald_call"));
    public Type<HeraldCall> type(){return TYPE;}
    static void register(RegisterPayloadHandlersEvent e){
        e.registrar("1").playToServer(TYPE,StreamCodec.composite(ByteBufCodecs.VAR_INT,HeraldCall::target,HeraldCall::new),
            (a,c)->c.enqueueWork(()->{
                if(c.player() instanceof ServerPlayer p && p.containerMenu==p.inventoryMenu)
                    CrystalBond.toggle(p,a.target());
            }));
    }
}
