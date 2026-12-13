package dev.bt;

import com.leclowndu93150.thaumaturge.content.taint.effect.FluxTaintEffect;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.ArmorMaterial.Layer;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent.Applicable;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent.Applicable.Result;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import velrondevs.botania.api.mana.ManaItemHandler;

final class NoctArmor {
   static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("botanic_thaumaturge", "noctalium");
   static final ResourceLocation TAINT = ResourceLocation.fromNamespaceAndPath("thaumaturge", "taint");
   static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, "botanic_thaumaturge");
   static final Holder<ArmorMaterial> MATERIAL = MATERIALS.register(
      "noctalium",
      () -> new ArmorMaterial(
         Map.of(Type.HELMET, 3, Type.CHESTPLATE, 8, Type.LEGGINGS, 6, Type.BOOTS, 3),
         20,
         SoundEvents.ARMOR_EQUIP_NETHERITE,
         () -> Ingredient.EMPTY,
         List.of(new Layer(ID)),
         3.0F,
         0.1F
      )
   );
   static final Map<Type, DeferredItem<ArmorItem>> suit = new EnumMap<>(Type.class);

   static void register(IEventBus var0) {
      MATERIALS.register(var0);

      for (Type var2 : List.of(Type.HELMET, Type.CHESTPLATE, Type.LEGGINGS, Type.BOOTS)) {
         suit.put(
            var2,
            Bridge.ITEMS
               .register(
                  "noctalium_" + var2.getName(),
                  () -> new ArmorItem(
                     MATERIAL,
                     var2,
                     new Properties().durability(var2.getDurability(37)).component(DataComponents.UNBREAKABLE, new Unbreakable(true)).fireResistant()
                  )
               )
         );
      }

      NeoForge.EVENT_BUS.addListener(NoctArmor::tick);
      NeoForge.EVENT_BUS.addListener(NoctArmor::effect);
      NeoForge.EVENT_BUS.addListener(NoctArmor::damage);
   }

   static boolean full(Player var0) {
      for (Entry var2 : suit.entrySet()) {
         if (!var0.getItemBySlot(((Type)var2.getKey()).getSlot()).is((Item)((DeferredItem)var2.getValue()).get())) {
            return false;
         }
      }

      return true;
   }

   static void effect(Applicable var0) {
      if (var0.getEntity() instanceof Player var1 && var0.getEffectInstance().getEffect().value() instanceof FluxTaintEffect && full(var1)) {
         var0.setResult(Result.DO_NOT_APPLY);
      }
   }

   static void damage(LivingIncomingDamageEvent var0) {
      if (var0.getEntity() instanceof Player var1 && var0.getSource().typeHolder().is(ResourceKey.create(Registries.DAMAGE_TYPE, TAINT)) && full(var1)) {
         var0.setCanceled(true);
      }
   }

   static void tick(Post var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         AttributeInstance var7 = var1.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
         if (var7 != null) {
            boolean var3 = full(var1);
            if (var3 && var1.tickCount % 10 == 0) {
               for (MobEffectInstance var5 : List.copyOf(var1.getActiveEffects())) {
                  if (var5.getEffect().value() instanceof FluxTaintEffect) {
                     var1.removeEffect(var5.getEffect());
                  }
               }
            }

            boolean var8 = var7.getModifier(ID) != null;
            boolean var9 = var3
               && !var1.getAbilities().mayfly
               && !var1.isCreative()
               && !var1.isSpectator()
               && var1.isAlive()
               && var7.getValue() - (var8 ? 1 : 0) <= 0.0;
            boolean var6 = var9
               && ManaItemHandler.instance().requestManaExact(var1.getItemBySlot(Type.CHESTPLATE.getSlot()), var1, 5, var1.getAbilities().flying);
            if (var6 && !var8) {
               var7.addTransientModifier(new AttributeModifier(ID, 1.0, Operation.ADD_VALUE));
            }

            if (!var6 && var8) {
               var7.removeModifier(ID);
               if (!var1.mayFly() && var1.getAbilities().flying) {
                  var1.getAbilities().flying = false;
                  var1.onUpdateAbilities();
               }
            }
         }
      }
   }
}
