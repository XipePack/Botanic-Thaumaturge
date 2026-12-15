package dev.bt;

import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICurioItem;
import velrondevs.botania.api.mana.ManaItemHandler;

public final class Relics {
    static class Accessory extends Item implements ICurioItem {
        Accessory(Properties pr){super(pr.stacksTo(1));}
    }
    static final DeferredItem<Accessory> HEART=Bridge.ITEMS.registerItem("absorption_heart",Accessory::new);
    static final DeferredItem<VisWings> CRYSTAL=Bridge.ITEMS.registerItem("prismatic_wings",VisWings::new);
    static final DeferredItem<Accessory> WINGS=Bridge.ITEMS.registerItem("astral_wings",Accessory::new);
    static final DeferredItem<Accessory> CLOAK=Bridge.ITEMS.registerItem("void_cloak",Accessory::new);
    static final Set<ServerPlayer> jumped=Collections.newSetFromMap(new WeakHashMap<>());
    static void register(IEventBus bus){
        bus.addListener(Relics::payloads);
        NeoForge.EVENT_BUS.addListener(Relics::tick);
        NeoForge.EVENT_BUS.addListener(Relics::damaged);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,PredatoryLily::drops);
    }
    static boolean wears(Player p,Item item){
        return CuriosApi.getCuriosInventory(p).map(inv->inv.isEquipped(item)).orElse(false);
    }
    public static boolean waive(ItemStack stack,Player p,int amount){
        // A simulated withdrawal must still check the real balance. Never duplicate mana transfers.
        return amount>0 && p instanceof ServerPlayer && !stack.isEmpty() && !stack.is(Bridge.ESSENCE.get())
            && wears(p,HEART.get()) && velrondevs.botania.xplat.XplatAbstractions.INSTANCE.findManaItem(stack)==null
            && RelicRules.save(p.getRandom().nextInt(100));
    }
    static void damaged(LivingDamageEvent.Post event){
        if(event.getInflictedDamage()<=0 || !(event.getEntity() instanceof ServerPlayer p)||!p.isAlive()
            ||p.getCooldowns().isOnCooldown(CLOAK.get().getDefaultInstance())||!wears(p,CLOAK.get()))return;
        if(p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY,RelicRules.CLOAK_TIME,0,false,false,true))){
            p.getCooldowns().addCooldown(CLOAK.get().getDefaultInstance(),RelicRules.CLOAK_DELAY);
            p.level().sendParticles(FlowerDust.dust(0x9a65fa,1),p.getX(),p.getY()+1,p.getZ(),16,.4,.6,.4,.04);
        }
    }
    static boolean airborne(Player p){
        return p.isAlive()&&!p.isSpectator()&&!p.onGround()&&!p.getAbilities().flying&&!p.isFallFlying()
            &&!p.isPassenger()&&!p.onClimbable()&&!p.isInLiquid()&&!p.isSwimming()&&!p.isSleeping();
    }
    static void tick(PlayerTickEvent.Post event){
        var p=event.getEntity();
        if(p instanceof ServerPlayer sp&&p.onGround())jumped.remove(sp);
        if(!airborne(p)||p.isShiftKeyDown()||!wears(p,WINGS.get()))return;
        var v=p.getDeltaMovement();
        if(v.y<0){
            p.setDeltaMovement(v.x,RelicRules.glide(v.y),v.z);
            p.resetFallDistance();
        }
    }
    record Flight(boolean dash) implements CustomPacketPayload {
        static final Type<Flight> TYPE=new Type<>(Identifier.fromNamespaceAndPath(Bridge.ID,"wing_motion"));
        public Type<Flight> type(){return TYPE;}
    }
    static void payloads(RegisterPayloadHandlersEvent event){
        VisWings.register(event);
        event.registrar("1").playToServer(Flight.TYPE,StreamCodec.composite(ByteBufCodecs.BOOL,Flight::dash,Flight::new),
            (msg,ctx)->ctx.enqueueWork(()->{if(ctx.player() instanceof ServerPlayer p)launch(p,msg.dash());}));
    }
    static void launch(ServerPlayer p,boolean dash){
        if(!RelicRules.canJump(airborne(p),jumped.contains(p),dash,p.getCooldowns().isOnCooldown(WINGS.get().getDefaultInstance()))
            ||!wears(p,WINGS.get()))return;
        if(dash){
            if(!p.isCreative()&&!ManaItemHandler.instance().requestManaExact(new ItemStack(WINGS.get()),p,RelicRules.DASH_COST,true)){
                p.sendOverlayMessage(Component.translatable("bt.tool.empty",RelicRules.DASH_COST));return;
            }
            p.getCooldowns().addCooldown(WINGS.get().getDefaultInstance(),RelicRules.DASH_DELAY);
            var v=Vec3.directionFromRotation(0,p.getYRot()).scale(1.45);
            p.setDeltaMovement(v.x,.22,v.z);
        }else{
            jumped.add(p);
            var v=p.getDeltaMovement();
            p.setDeltaMovement(v.x,.55,v.z);
        }
        p.hurtMarked=true;
        p.resetFallDistance();
        p.level().sendParticles(FlowerDust.dust(0x8beaff,.9f),p.getX(),p.getY()+.8,p.getZ(),12,.4,.3,.4,.05);
    }
}
