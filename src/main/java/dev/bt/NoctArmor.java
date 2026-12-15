package dev.bt;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.*;

import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.*;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.*;
import velrondevs.botania.api.mana.ManaItemHandler;
import com.leclowndu93150.thaumaturge.content.taint.effect.FluxTaintEffect;
import net.minecraft.world.item.equipment.*;
import static net.minecraft.world.item.equipment.ArmorType.*;

final class NoctArmor {
    static final Identifier ID=Identifier.fromNamespaceAndPath(Bridge.ID,"noctalium");
    static final Identifier TAINT=Identifier.fromNamespaceAndPath("thaumaturge","taint");
    static final ArmorMaterial MATERIAL=new ArmorMaterial(37,Map.of(HELMET,3,CHESTPLATE,8,LEGGINGS,6,BOOTS,3),20,SoundEvents.ARMOR_EQUIP_NETHERITE,3f,.1f,net.minecraft.tags.ItemTags.REPAIRS_NETHERITE_ARMOR,net.minecraft.resources.ResourceKey.create(EquipmentAssets.ROOT_ID,ID));
    static final Map<ArmorType,DeferredItem<Item>> suit=new EnumMap<>(ArmorType.class);
    static void register(IEventBus bus){
        for(var type:List.of(HELMET,CHESTPLATE,LEGGINGS,BOOTS))
            suit.put(type,Bridge.ITEMS.registerItem("noctalium_"+type.getName(),pr->new Item(pr.humanoidArmor(MATERIAL,type).component(DataComponents.UNBREAKABLE,net.minecraft.util.Unit.INSTANCE).fireResistant())));
        NeoForge.EVENT_BUS.addListener(NoctArmor::tick);
        NeoForge.EVENT_BUS.addListener(NoctArmor::effect);
        NeoForge.EVENT_BUS.addListener(NoctArmor::damage);
    }
    static boolean full(Player p){
        for(var e:suit.entrySet())if(!p.getItemBySlot(e.getKey().getSlot()).is(e.getValue().get()))return false;
        return true;
    }
    static void effect(MobEffectEvent.Applicable e){
        if(e.getEntity() instanceof Player p && e.getEffectInstance().getEffect().value() instanceof FluxTaintEffect && full(p))
            e.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
    }
    static void damage(LivingIncomingDamageEvent e){
        if(e.getEntity() instanceof Player p && e.getSource().typeHolder().is(ResourceKey.create(Registries.DAMAGE_TYPE,TAINT)) && full(p))
            e.setCanceled(true);
    }
    static void tick(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var flight=p.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if(flight==null)return;
        boolean wearing=full(p);
        if(wearing && p.tickCount%10==0)
            for(var active:List.copyOf(p.getActiveEffects()))
                if(active.getEffect().value() instanceof FluxTaintEffect)p.removeEffect(active.getEffect());
        boolean granted=flight.getModifier(ID)!=null;
        boolean need=wearing && !p.getAbilities().mayfly && !p.isCreative() && !p.isSpectator() && p.isAlive()
            && flight.getValue()-(granted?1:0)<=0;
        boolean allow=need && ManaItemHandler.instance().requestManaExact(p.getItemBySlot(CHESTPLATE.getSlot()),p,5,p.getAbilities().flying);
        if(allow && !granted)flight.addTransientModifier(new AttributeModifier(ID,1,AttributeModifier.Operation.ADD_VALUE));
        if(!allow && granted){
            flight.removeModifier(ID);
            if(!p.mayFly() && p.getAbilities().flying){
                p.getAbilities().flying=false;
                p.onUpdateAbilities();
            }
        }
    }
}

