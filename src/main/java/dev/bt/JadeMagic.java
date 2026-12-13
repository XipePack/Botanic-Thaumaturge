package dev.bt;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import java.util.Locale;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.BoxStyle;
import snownee.jade.api.ui.IElementHelper;
import snownee.jade.api.ui.ProgressStyle;

@WailaPlugin
public final class JadeMagic implements IWailaPlugin {
   private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath("botanic_thaumaturge", "magic");

   public void register(IWailaCommonRegistration var1) {
      JadeMagic.Stats var2 = new JadeMagic.Stats();

      for (Class var6 : new Class[]{Nexus.class, Machines.class, Relay.class, ManaBloom.class}) {
         var1.registerBlockDataProvider(var2, var6);
      }
   }

   public void registerClient(IWailaClientRegistration var1) {
      JadeMagic.View var2 = new JadeMagic.View();
      var1.registerBlockComponent(var2, Nexus.Altar.class);
      var1.registerBlockComponent(var2, Machines.Device.class);
      var1.registerBlockComponent(var2, Relay.Emitter.class);
      var1.registerBlockComponent(var2, ManaBloom.Plant.class);
   }

   private static final class Stats implements IServerDataProvider<BlockAccessor> {
      public ResourceLocation getUid() {
         return JadeMagic.UID;
      }

      static void mana(CompoundTag var0, int var1, int var2) {
         var0.putInt("mana", var1);
         var0.putInt("max", var2);
      }

      public void appendServerData(CompoundTag var1, BlockAccessor var2) {
         CompoundTag var3 = new CompoundTag();
         BlockEntity var4 = var2.getBlockEntity();
         if (var4 instanceof Nexus var5) {
            mana(var3, var5.getCurrentMana(), 100000);
            var3.putFloat("vis", var5.storedVis());
            var3.putInt("inputs", var5.visibleInputs().size());
         } else if (var4 instanceof Machines var6) {
            mana(var3, var6.getCurrentMana(), var6.getMaxMana());
            if (var6 instanceof Machines.Reservoir var10 && var6.kind == Machines.Kind.ESSENTIA_POOL) {
               var3.putInt("amount", var10.amount);
               var3.putString("aspect", var10.aspect == null ? "—" : ((IAspect)var10.aspect.value()).tag());
               var3.putInt("tint", var10.aspect == null ? 8749204 : ((IAspect)var10.aspect.value()).color());
            }
         } else if (var4 instanceof Relay var7) {
            mana(var3, var7.getCurrentMana(), var7.capacity());
            if (var7.destination != null) {
               var3.putString("target", var7.destination.toShortString());
            }
         } else if (var4 instanceof ManaBloom var8 && var2.getBlock() instanceof ManaBloom.Plant var9) {
            switch (var9.kind) {
               case PREDATOR:
               case CHRONO:
               case REVIVAL:
                  break;
               default:
                  mana(var3, var8.mana, 1000000);
            }

            if ((var9.kind == ManaBloom.Kind.BLOOD || var9.kind == ManaBloom.Kind.XP) && var8.born >= 0L) {
               long var13 = var2.getLevel().getGameTime() - var8.born;
               var3.putInt("seconds", Math.clamp((12000L - var13 + 19L) / 20L, 0, 600));
            }
         }

         var1.put("bt_magic", var3);
      }
   }

   private static final class View implements IBlockComponentProvider {
      public ResourceLocation getUid() {
         return JadeMagic.UID;
      }

      private static void bar(ITooltip var0, float var1, String var2, int var3) {
         IElementHelper var4 = IElementHelper.get();
         ProgressStyle var5 = var4.progressStyle().color(0xFF000000 | var3).textColor(-1);
         var0.add(var4.progress(Math.clamp(var1, 0.0F, 1.0F), Component.literal(var2), var5, BoxStyle.getNestedBox(), false));
      }

      public void appendTooltip(ITooltip var1, BlockAccessor var2, IPluginConfig var3) {
         CompoundTag var4 = var2.getServerData().getCompound("bt_magic");
         int var5 = var4.getInt("max");
         int var6 = var4.getInt("mana");
         if (var5 > 0) {
            bar(var1, (float)var6 / var5, var6 + " / " + var5, 1207217);
         }

         if (var4.contains("vis")) {
            float var7 = var4.getFloat("vis");
            bar(var1, var7 / 100.0F, "Vis  " + (int)var7 + " / 100", 8933833);
            var1.add(Component.translatable("bt.jade.inputs", new Object[]{var4.getInt("inputs")}));
         }

         if (var4.contains("amount")) {
            int var8 = var4.getInt("amount");
            bar(var1, var8 / 1000.0F, var4.getString("aspect") + "  " + var8 + " / 1000", var4.getInt("tint"));
         }

         if (var4.contains("seconds")) {
            int var9 = var4.getInt("seconds");
            var1.add(Component.translatable("bt.jade.life", new Object[]{String.format(Locale.ROOT, "%d:%02d", var9 / 60, var9 % 60)}));
         }

         if (var4.contains("target")) {
            var1.add(Component.translatable("bt.link.current", new Object[]{var4.getString("target")}));
         }
      }
   }
}
