package dev.bt;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICurioItem;
import velrondevs.botania.api.mana.ManaItemHandler;
import velrondevs.botania.xplat.XplatAbstractions;

public final class Relics {
   static final DeferredItem<Relics.Accessory> HEART = Bridge.ITEMS.register("absorption_heart", Relics.Accessory::new);
   static final DeferredItem<VisWings> CRYSTAL = Bridge.ITEMS.register("prismatic_wings", VisWings::new);
   static final DeferredItem<Relics.Accessory> WINGS = Bridge.ITEMS.register("astral_wings", Relics.Accessory::new);
   static final DeferredItem<Relics.Accessory> CLOAK = Bridge.ITEMS.register("void_cloak", Relics.Accessory::new);
   static final Set<ServerPlayer> jumped = Collections.newSetFromMap(new WeakHashMap<>());

   static void register(IEventBus var0) {
      var0.addListener(Relics::payloads);
      NeoForge.EVENT_BUS.addListener(Relics::tick);
      NeoForge.EVENT_BUS.addListener(Relics::damaged);
      NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, PredatoryLily::drops);
   }

   static boolean wears(Player var0, Item var1) {
      return CuriosApi.getCuriosInventory(var0).map(var1x -> var1x.isEquipped(var1)).orElse(false);
   }

   public static boolean waive(ItemStack var0, Player var1, int var2) {
      return var2 > 0
         && var1 instanceof ServerPlayer
         && !var0.isEmpty()
         && !var0.is((Item)Bridge.ESSENCE.get())
         && wears(var1, (Item)HEART.get())
         && XplatAbstractions.INSTANCE.findManaItem(var0) == null
         && RelicRules.save(var1.getRandom().nextInt(100));
   }

   static void damaged(Post var0) {
      if (!(var0.getNewDamage() <= 0.0F)
         && var0.getEntity() instanceof ServerPlayer var1
         && var1.isAlive()
         && !var1.getCooldowns().isOnCooldown((Item)CLOAK.get())
         && wears(var1, (Item)CLOAK.get())) {
         if (var1.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100, 0, false, false, true))) {
            var1.getCooldowns().addCooldown((Item)CLOAK.get(), 600);
            var1.serverLevel().sendParticles(FlowerDust.dust(10118650, 1.0F), var1.getX(), var1.getY() + 1.0, var1.getZ(), 16, 0.4, 0.6, 0.4, 0.04);
         }
      }
   }

   static boolean airborne(Player var0) {
      return var0.isAlive()
         && !var0.isSpectator()
         && !var0.onGround()
         && !var0.getAbilities().flying
         && !var0.isFallFlying()
         && !var0.isPassenger()
         && !var0.onClimbable()
         && !var0.isInLiquid()
         && !var0.isSwimming()
         && !var0.isSleeping();
   }

   static void tick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post var0) {
      Player var1 = var0.getEntity();
      if (var1 instanceof ServerPlayer var2 && var1.onGround()) {
         jumped.remove(var2);
      }

      if (airborne(var1) && !var1.isShiftKeyDown() && wears(var1, (Item)WINGS.get())) {
         Vec3 var3 = var1.getDeltaMovement();
         if (var3.y < 0.0) {
            var1.setDeltaMovement(var3.x, RelicRules.glide(var3.y), var3.z);
            var1.resetFallDistance();
         }
      }
   }

   static void payloads(RegisterPayloadHandlersEvent var0) {
      VisWings.register(var0);
      var0.registrar("1")
         .playToServer(
            Relics.Flight.TYPE, StreamCodec.composite(ByteBufCodecs.BOOL, Relics.Flight::dash, Relics.Flight::new), (var0x, var1) -> var1.enqueueWork(() -> {
               if (var1.player() instanceof ServerPlayer var2) {
                  launch(var2, var0x.dash());
               }
            })
         );
   }

   static void launch(ServerPlayer var0, boolean var1) {
      if (RelicRules.canJump(airborne(var0), jumped.contains(var0), var1, var0.getCooldowns().isOnCooldown((Item)WINGS.get()))
         && wears(var0, (Item)WINGS.get())) {
         if (var1) {
            if (!var0.isCreative() && !ManaItemHandler.instance().requestManaExact(new ItemStack((ItemLike)WINGS.get()), var0, 300, true)) {
               var0.displayClientMessage(Component.translatable("bt.tool.empty", new Object[]{300}), true);
               return;
            }

            var0.getCooldowns().addCooldown((Item)WINGS.get(), 60);
            Vec3 var2 = Vec3.directionFromRotation(0.0F, var0.getYRot()).scale(1.45);
            var0.setDeltaMovement(var2.x, 0.22, var2.z);
         } else {
            jumped.add(var0);
            Vec3 var3 = var0.getDeltaMovement();
            var0.setDeltaMovement(var3.x, 0.55, var3.z);
         }

         var0.hurtMarked = true;
         var0.resetFallDistance();
         var0.serverLevel().sendParticles(FlowerDust.dust(9169663, 0.9F), var0.getX(), var0.getY() + 0.8, var0.getZ(), 12, 0.4, 0.3, 0.4, 0.05);
      }
   }

   static class Accessory extends Item implements ICurioItem {
      Accessory() {
         super(new Properties().stacksTo(1));
      }
   }

   record Flight(boolean dash) implements CustomPacketPayload {
      static final Type<Relics.Flight> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("botanic_thaumaturge", "wing_motion"));

      public Type<Relics.Flight> type() {
         return TYPE;
      }
   }
}
