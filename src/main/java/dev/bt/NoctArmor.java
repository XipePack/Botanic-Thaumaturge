package dev.bt;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.Unbreakable;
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
import static net.minecraft.world.item.ArmorItem.Type.*;

final class NoctArmor {
    static final ResourceLocation ID=ResourceLocation.fromNamespaceAndPath(Bridge.ID,"noctalium");
    static final ResourceLocation TAINT=ResourceLocation.fromNamespaceAndPath("thaumaturge","taint");
    static final DeferredRegister<ArmorMaterial> MATERIALS=DeferredRegister.create(Registries.ARMOR_MATERIAL,Bridge.ID);
    static final Holder<ArmorMaterial> MATERIAL=MATERIALS.register("noctalium",()->new ArmorMaterial(
        Map.of(HELMET,3,CHESTPLATE,8,LEGGINGS,6,BOOTS,3),20,SoundEvents.ARMOR_EQUIP_NETHERITE,
        ()->Ingredient.EMPTY,List.of(new ArmorMaterial.Layer(ID)),3f,.1f));
    static final Map<ArmorItem.Type,DeferredItem<ArmorItem>> suit=new EnumMap<>(ArmorItem.Type.class);
    static void register(IEventBus bus){
        MATERIALS.register(bus);
        for(var type:List.of(HELMET,CHESTPLATE,LEGGINGS,BOOTS))
            suit.put(type,Bridge.ITEMS.register("noctalium_"+type.getName(),()->new ArmorItem(MATERIAL,type,
                new Item.Properties().durability(type.getDurability(37)).component(DataComponents.UNBREAKABLE,new Unbreakable(true)).fireResistant())));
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

