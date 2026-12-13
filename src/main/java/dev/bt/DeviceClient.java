package dev.bt;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.neoforged.neoforge.client.model.data.ModelData;
import velrondevs.botania.api.BotaniaAPIClient;
import velrondevs.botania.api.BotaniaClientCapabilities;
import velrondevs.botania.api.block.WandHUD;
import velrondevs.botania.api.mana.ManaPool;
import velrondevs.botania.client.core.helper.RenderHelper;
import velrondevs.botania.client.gui.HUDHandler;
import velrondevs.botania.common.item.ManaTabletItem;
import velrondevs.botania.registry.BotaniaItems;

@EventBusSubscriber(
   modid = "botanic_thaumaturge",
   value = {Dist.CLIENT}
)
public final class DeviceClient {
   @SubscribeEvent
   public static void register(RegisterRenderers var0) {
      var0.registerBlockEntityRenderer(Relay.TYPE.get(), var0x -> new DeviceClient.Spreader());
      var0.registerBlockEntityRenderer(Machines.ENGINE.get(), var0x -> new ArcaneRenderer());
      var0.registerBlockEntityRenderer(Machines.TANK.get(), var0x -> new ArcaneRenderer());
      var0.registerBlockEntityRenderer(Resonator.OPTICS.get(), var0x -> new FocusRenderer());
      var0.registerBlockEntityRenderer(Resonator.TYPE.get(), var0x -> new ResonanceRenderer());
      var0.registerBlockEntityRenderer(Nexus.TYPE.get(), var0x -> new DeviceClient.Orbit());
   }

   @SubscribeEvent
   public static void hud(RegisterCapabilitiesEvent var0) {
      var0.registerBlockEntity(BotaniaClientCapabilities.WAND_HUD, Relay.TYPE.get(), (var0x, var1) -> new DeviceClient.SpreaderHud(var0x));
      var0.registerBlockEntity(BotaniaClientCapabilities.WAND_HUD, Machines.ENGINE.get(), (var0x, var1) -> new DeviceClient.Meter(var0x));
      var0.registerBlockEntity(BotaniaClientCapabilities.WAND_HUD, Machines.TANK.get(), (var0x, var1) -> new DeviceClient.Meter(var0x));
   }

   private record Meter(Machines machine) implements WandHUD {
      public void renderHUD(GuiGraphics var1, Minecraft var2) {
         int var3 = var1.guiWidth() / 2;
         int var4 = var1.guiHeight() / 2;
         ItemStack var5 = new ItemStack(this.machine.getBlockState().getBlock());
         String var6 = var5.getHoverName().getString();
         String var7 = this.machine.getCurrentMana() + " / " + this.machine.getMaxMana();
         boolean var8 = this.machine.kind == Machines.Kind.ESSENTIA_POOL;
         int var9 = Math.max(54, Math.max(var2.font.width(var6), var2.font.width(var7)) / 2 + 5);
         String var10 = "";
         int var11 = 10196156;
         int var12 = 0;
         if (var8 && this.machine instanceof Machines.Reservoir var13) {
            var12 = var13.amount;
            if (var13.aspect != null) {
               var11 = ((IAspect)var13.aspect.value()).color() & 16777215;
            }

            var10 = (var13.aspect == null ? "—" : ((IAspect)var13.aspect.value()).tag()) + "  " + var12 + " / 1000";
            var9 = Math.max(var9, var2.font.width(var10) / 2 + 5);
         }

         int var15 = var4 + (var8 ? 60 : 41);
         RenderHelper.renderHUDBox(var1, var3 - var9, var4 + 8, var3 + var9, var15 + 19);
         var1.drawCenteredString(var2.font, var6, var3, var4 + 10, -11416833);
         var1.drawCenteredString(var2.font, var7, var3, var4 + 21, -1640193);
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         HUDHandler.renderManaBar(var1, var3 - 51, var4 + 32, 38399, 1.0F, this.machine.getCurrentMana(), this.machine.getMaxMana());
         if (var8) {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            var1.drawCenteredString(var2.font, var10, var3, var4 + 40, -988422);
            HUDHandler.renderManaBar(var1, var3 - 51, var4 + 51, var11, 1.0F, var12, 1000);
         }

         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         RenderHelper.drawTexturedModalRect(var1, HUDHandler.manaBar, var3 - 11, var15, this.machine.output ? 22 : 0, 38, 22, 15);
         ItemStack var16 = new ItemStack(BotaniaItems.manaTablet);
         ManaTabletItem.setStackCreative(var16);
         var1.renderItem(var16, var3 - 31, var15);
         var1.renderItem(var5, var3 + 15, var15);
         RenderSystem.disableBlend();
      }
   }

   private static final class Orbit implements BlockEntityRenderer<Nexus> {
      public AABB getRenderBoundingBox(Nexus var1) {
         return new AABB(var1.getBlockPos()).inflate(0.55, 0.95, 0.55);
      }

      public void render(Nexus var1, float var2, PoseStack var3, MultiBufferSource var4, int var5, int var6) {
         List var7 = var1.visibleInputs();
         Level var8 = var1.getLevel();
         if (var8 != null) {
            float var9 = (float)(var8.getGameTime() - var1.finishTime) + var2;
            boolean var10 = var9 >= 0.0F && var9 < 12.0F && var7.isEmpty();
            ArcaneRenderer.altar(var1, var2, var3, var4, var6, var10 ? var9 : -1.0F);
            if (var10) {
               var7 = var1.finishing;
            }

            if (!var7.isEmpty()) {
               double var11 = (float)(var8.getGameTime() % 4800L) + var2;
               ItemRenderer var13 = Minecraft.getInstance().getItemRenderer();

               for (int var14 = 0; var14 < var7.size(); var14++) {
                  double var15 = (Math.PI * 2) * var14 / var7.size();
                  double var17 = var15 + var11 * Math.PI / 120.0;
                  double var19 = (0.56 + 0.035 * Math.max(0, var7.size() - 3)) * (var10 ? Math.max(0.0F, 1.0F - var9 / 10.0F) : 1.0F);
                  var3.pushPose();
                  var3.translate(
                     0.5 + var19 * Math.cos(var17),
                     1.14 + 0.066 * Math.sin(var11 * Math.PI / 32.0 + var15) - (var10 ? 0.24 * Math.min(var9 / 10.0F, 1.0F) : 0.0),
                     0.5 + var19 * Math.sin(var17)
                  );
                  var3.mulPose(Axis.YP.rotation((float)(-var17 + var11 * Math.PI / 60.0)));
                  float var21 = 0.73F * (var10 ? Math.max(0.0F, 1.0F - var9 / 10.0F) : 1.0F);
                  var3.scale(var21, var21, var21);
                  var13.renderStatic((ItemStack)var7.get(var14), ItemDisplayContext.GROUND, var5, var6, var3, var4, var8, var14);
                  var3.popPose();
               }
            }
         }
      }
   }

   private static final class Spreader implements BlockEntityRenderer<Relay> {
      public AABB getRenderBoundingBox(Relay var1) {
         return new AABB(var1.getBlockPos()).inflate(0.2);
      }

      public void render(Relay var1, float var2, PoseStack var3, MultiBufferSource var4, int var5, int var6) {
         DirectionProperty var7 = BlockStateProperties.FACING;
         BlockState var8 = var1.getBlockState();
         BlockPos var9 = var1.getBlockPos();
         BlockPos var10 = var1.destination != null ? var1.destination : var9.relative((Direction)var8.getValue(var7));
         BlockPos var11 = var10.subtract(var9);
         RelayAim var12 = RelayAim.towards(var11.getX(), var11.getY(), var11.getZ());
         BlockState var13 = (BlockState)var8.setValue(var7, Direction.NORTH);
         BlockRenderDispatcher var14 = Minecraft.getInstance().getBlockRenderer();
         BakedModel var15 = var14.getBlockModel(var13);
         var3.pushPose();
         var3.translate(0.5, 0.5, 0.5);
         var3.mulPose(Axis.YP.rotation(var12.yaw()));
         var3.mulPose(Axis.XP.rotation(var12.pitch()));
         var3.translate(-0.5, -0.5, -0.5);
         var14.getModelRenderer()
            .renderModel(
               var3.last(), var4.getBuffer(Sheets.cutoutBlockSheet()), var13, var15, 1.0F, 1.0F, 1.0F, var5, var6, ModelData.EMPTY, RenderType.cutout()
            );
         var3.popPose();
      }
   }

   private record SpreaderHud(Relay relay) implements WandHUD {
      public void renderHUD(GuiGraphics var1, Minecraft var2) {
         int var3 = var1.guiWidth() / 2;
         int var4 = var1.guiHeight() / 2;
         String var5 = this.relay.getBlockState().getBlock().getName().getString();
         BlockPos var6 = this.relay.destination;
         Level var7 = this.relay.getLevel();
         ItemStack var8 = ItemStack.EMPTY;
         if (var6 != null && var7 != null && var7.hasChunkAt(var6) && var7.getBlockEntity(var6) instanceof ManaPool) {
            var8 = new ItemStack(var7.getBlockState(var6).getBlock());
         }

         String var9 = var8.isEmpty() ? "" : var8.getHoverName().getString();
         int var10 = 5 + Math.max(102, Math.max(var2.font.width(var5), var2.font.width(var9) + 20)) / 2;
         RenderHelper.renderHUDBox(var1, var3 - var10, var4 + 8, var3 + var10, var4 + (var8.isEmpty() ? 29 : 49));
         BotaniaAPIClient.instance().drawSimpleManaHUD(var1, 5635925, this.relay.getCurrentMana(), this.relay.capacity(), var5);
         if (!var8.isEmpty()) {
            int var11 = var3 - (var2.font.width(var9) + 20) / 2;
            var1.renderItem(var8, var11, var4 + 30);
            var1.drawString(var2.font, var9, var11 + 20, var4 + 34, -11141291);
         }
      }
   }
}
