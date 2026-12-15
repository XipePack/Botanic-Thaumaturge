package dev.bt;

import java.util.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import com.leclowndu93150.thaumaturge.api.wands.WandVis;
import com.leclowndu93150.thaumaturge.content.wands.*;
import com.leclowndu93150.thaumaturge.api.items.RechargeAccess;

final class VisLock {
    record Limit(WandVis wand,int charge){}
    static final Map<ServerPlayer,IdentityHashMap<ItemStack,Limit>> limits=new WeakHashMap<>();
    static void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        if(!p.hasEffect(Spirits.LOCK)){limits.remove(p);return;}
        var before=limits.get(p);
        var now=new IdentityHashMap<ItemStack,Limit>();
        var inv=p.getInventory();
        for(int i=0;i<inv.getContainerSize();i++){
            var stack=inv.getItem(i);
            if(stack.isEmpty())continue;
            var prior=before==null?null:before.get(stack);
            if(stack.getItem() instanceof ItemWand){
                var value=WandVisHelper.chargeOf(stack);
                if(prior!=null&&prior.wand()!=null){
                    var capped=value;
                    for(var k:value.centivis().keySet())if(value.amount(k)>prior.wand().amount(k))
                        capped=capped.with(k,prior.wand().amount(k));
                    if(capped!=value)WandVisHelper.writeCharge(stack,capped);
                    value=capped;
                }
                now.put(stack,new Limit(value,0));
            }else if(RechargeAccess.isRechargeable(stack)){
                int n=RechargeAccess.getCharge(stack);
                if(prior!=null&&prior.wand()==null&&n>prior.charge())RechargeAccess.consumeCharge(stack,p,n-prior.charge());
                now.put(stack,new Limit(null,RechargeAccess.getCharge(stack)));
            }
        }
        limits.put(p,now);
    }
}
