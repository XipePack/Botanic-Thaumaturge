package dev.bt;

import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCrystalAccess;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICurioItem;
import velrondevs.botania.api.BotaniaCapabilities;
import velrondevs.botania.api.mana.ManaItem;

public final class VisWings extends Item implements ICurioItem {
   static final int CAP = 1000000;
   static final int UNIT = 10;
   private static final String KEY = "bt_universal_vis";

   VisWings() {
      super(new Properties().stacksTo(1).rarity(Rarity.EPIC));
   }

   static ItemStack worn(Player var0) {
      return CuriosApi.getCuriosInventory(var0)
         .flatMap(var0x -> var0x.findFirstCurio((Item)Relics.CRYSTAL.get()))
         .map(var0x -> var0x.stack())
         .orElse(ItemStack.EMPTY);
   }

   static int charge(ItemStack var0) {
      return Math.clamp((long)((CustomData)var0.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)).copyTag().getInt("bt_universal_vis"), 0, 1000000);
   }

   static void set(ItemStack var0, int var1) {
      CustomData.update(DataComponents.CUSTOM_DATA, var0, var1x -> var1x.putInt("bt_universal_vis", var1));
   }

   public static boolean spend(ServerPlayer var0, int var1) {
      ItemStack var2 = worn(var0);
      if (var1 > 0 && !var2.isEmpty() && charge(var2) >= var1) {
         set(var2, charge(var2) - var1);
         return true;
      } else {
         return false;
      }
   }

   public boolean isBarVisible(ItemStack var1) {
      return charge(var1) > 0;
   }

   public int getBarWidth(ItemStack var1) {
      return Math.max(1, 13 * charge(var1) / 1000000);
   }

   public int getBarColor(ItemStack var1) {
      return 5569751;
   }

   public void appendHoverText(ItemStack var1, TooltipContext var2, List<Component> var3, TooltipFlag var4) {
      var3.add(Component.translatable("bt.prism.legend").withColor(16759609));
      var3.add(Component.translatable("bt.prism.energy", new Object[]{charge(var1), 1000000}).withColor(6747610));
      var3.add(Component.translatable("bt.prism.info").withColor(13155583));
   }

   static void register(RegisterPayloadHandlersEvent var0) {
      var0.registrar("1")
         .playToServer(
            VisWings.Action.TYPE,
            StreamCodec.composite(ByteBufCodecs.BOOL, VisWings.Action::eye, VisWings.Action::new),
            (var0x, var1) -> var1.enqueueWork(() -> {
               if (var1.player() instanceof ServerPlayer var2) {
                  transfer(var2, var0x);
               }
            })
         );
   }

   private static void transfer(ServerPlayer var0, VisWings.Action var1) {
      if (var0.isAlive() && !var0.isSpectator() && var0.containerMenu == var0.inventoryMenu) {
         ItemStack var2 = worn(var0);
         ItemStack var3 = var0.getMainHandItem();
         if (!var2.isEmpty()) {
            if (var1.eye) {
               crush(var0, var2);
            } else {
               int var4 = 1000000 - charge(var2);
               int var5 = 0;
               ManaItem var6 = (ManaItem)var3.getCapability(BotaniaCapabilities.MANA_ITEM);
               IEnergyStorage var7 = (IEnergyStorage)var3.getCapability(EnergyStorage.ITEM);
               if (EssentiaCrystalAccess.isConfigured(var3)) {
                  int var8 = Math.min(var3.getCount(), var4 / 10);
                  var3.shrink(var8);
                  var5 = var8 * 10;
               } else if (var6 != null && !var6.isNoExport() && var6.canExportManaToItem(var2)) {
                  int var16 = var6.getMana();
                  int var17 = Math.min(var4, var16 / 100);
                  if (var17 > 0) {
                     var6.addMana(-100 * var17);
                     var5 = Math.clamp((long)((var16 - var6.getMana()) / 100), 0, var17);
                  }
               } else if (var7 != null && var7.canExtract()) {
                  int var15 = var7.extractEnergy(var4 * 100, true) / 100;
                  if (var15 > 0) {
                     var5 = var7.extractEnergy(var15 * 100, false) / 100;
                  }
               } else if (var3.isEmpty() && !var0.hasEffect(Spirits.LOCK)) {
                  BlockPos var14 = var0.blockPosition();
                  CompoundTag var9 = var0.getPersistentData();
                  String var10 = "botanic_thaumaturge:next_prism_draw";
                  long var11 = var0.serverLevel().getGameTime();
                  int var13 = ResonanceRules.auraWait(var11, var9.getLong(var10));
                  if (var13 > 0) {
                     Resonator.tell(var0, "draw_wait", (var13 + 19) / 20);
                     return;
                  }

                  if (var4 > 0 && AuraHelper.getVis(var0.serverLevel(), var14) - AuraHelper.getAuraBase(var0.serverLevel(), var14) * 0.5 >= 1.0) {
                     var5 = (int)(50.0F * AuraHelper.drainVis(var0.serverLevel(), var14, 1.0F, false));
                     if (var5 > 0) {
                        var9.putLong(var10, var11 + 100L);
                     }
                  }
               }

               if (var5 > 0) {
                  set(var2, charge(var2) + Math.min(var4, var5));
                  var0.getInventory().setChanged();
                  var0.inventoryMenu.broadcastChanges();
               }

               Resonator.tell(var0, var5 == 0 && var4 > 0 ? "source" : "power", charge(var2));
            }
         }
      }
   }

   static void crush(ServerPlayer var0, ItemStack var1) {
      if (var0.getCooldowns().isOnCooldown((Item)Relics.CRYSTAL.get())) {
         Resonator.tell(var0, "wait");
      } else if (charge(var1) < 5000) {
         Resonator.tell(var0, "low");
      } else {
         Vec3 var2 = var0.getEyePosition();
         Vec3 var3 = var0.pick(32.0, 1.0F, false).getLocation();
         EntityHitResult var4 = ProjectileUtil.getEntityHitResult(
            var0,
            var2,
            var3,
            new AABB(var2, var3).inflate(1.0),
            var1x -> var1x.isAlive()
               && !var0.isAlliedTo(var1x)
               && (
                  var1x instanceof Projectile var3x && var3x.getOwner() instanceof Enemy
                     || var1x instanceof LivingEntity var2x
                        && var2x.isPickable()
                        && var2x instanceof Enemy
                        && !(var2x instanceof TamableAnimal)
                        && !var2x.isInvulnerable()
               ),
            var2.distanceToSqr(var3)
         );
         if (var4 == null) {
            Resonator.tell(var0, "aim");
         } else {
            Entity var5 = var4.getEntity();
            Vec3 var6 = var5.getBoundingBox().getCenter();
            if (var5 instanceof Projectile) {
               var5.discard();
            } else if (!var5.hurt(var0.damageSources().indirectMagic(var0, var0), 60.0F)) {
               return;
            }

            set(var1, charge(var1) - 5000);
            var0.getCooldowns().addCooldown((Item)Relics.CRYSTAL.get(), 300);
            ServerLevel var7 = var0.serverLevel();
            Vec3 var8 = var2.add(var0.getLookAngle().scale(0.95)).add(0.0, -0.25, 0.0);

            for (int var9 = 0; var9 < 32; var9++) {
               double var10 = var9 * Math.PI / 16.0;
               Vec3 var12 = var8.add(var0.getLookAngle().cross(new Vec3(0.0, 1.0, 0.0)).normalize().scale(0.24 * Math.cos(var10)))
                  .add(0.0, 0.1 * Math.sin(var10), 0.0);
               var7.sendParticles(ParticleTypes.CRIMSON_SPORE, var12.x, var12.y, var12.z, 1, 0.0, 0.0, 0.0, 0.0);
               var7.sendParticles(ParticleTypes.REVERSE_PORTAL, var6.x + Math.cos(var10), var6.y, var6.z + Math.sin(var10), 2, 0.05, 0.22, 0.05, 0.06);
            }

            var7.sendParticles(ParticleTypes.FLASH, var6.x, var6.y, var6.z, 1, 0.0, 0.0, 0.0, 0.0);
            var7.playSound(null, var0.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.0F, 0.6F);
            Resonator.tell(var0, "power", charge(var1));
         }
      }
   }

   record Action(boolean eye) implements CustomPacketPayload {
      static final Type<VisWings.Action> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("botanic_thaumaturge", "prism_action"));

      public Type<VisWings.Action> type() {
         return TYPE;
      }
   }
}
