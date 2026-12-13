package dev.bt;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import velrondevs.botania.common.item.WandOfTheForestItem;

@EventBusSubscriber(
   modid = "botanic_thaumaturge",
   value = {Dist.CLIENT}
)
public final class Ranges {
   @SubscribeEvent
   public static void draw(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_PARTICLES) {
         Minecraft var1 = Minecraft.getInstance();

         if (var1.level != null
            && var1.player != null
            && var1.player.isHolding(var0x -> var0x.getItem() instanceof WandOfTheForestItem)
            && var1.hitResult instanceof BlockHitResult var2
            && var2.getType() == Type.BLOCK) {
            BlockPos var18 = var2.getBlockPos();
            Block var4 = var1.level.getBlockState(var18).getBlock();
            if (var4 instanceof ManaBloom.Plant || var4 instanceof Bridge.Bloom) {
               final PoseStack var5 = var0.getPoseStack();
               Vec3 var6 = var0.getCamera().getPosition();
               var5.pushPose();
               var5.translate(var18.getX() - var6.x, var18.getY() - var6.y, var18.getZ() - var6.z);
               BufferSource var7 = var1.renderBuffers().bufferSource();
               final VertexConsumer var8 = var7.getBuffer(RenderType.lines());
               class Outline {
                  int color = 6680319;

                  void box(double var1, double var3, double var5x, double var7, double var9, double var11) {
                     LevelRenderer.renderLineBox(
                        var5,
                        var8,
                        new AABB(var1, var3, var5x, var7, var9, var11).inflate(0.006),
                        (this.color >> 16 & 0xFF) / 255.0F,
                        (this.color >> 8 & 0xFF) / 255.0F,
                        (this.color & 0xFF) / 255.0F,
                        0.85F
                     );
                  }

                  void rows(int var1, boolean var2) {
                     for (int var3 = -var1; var3 <= var1; var3++) {
                        int var4 = var2 ? var1 - Math.abs(var3) : (int)Math.sqrt(var1 * var1 - var3 * var3);
                        this.box(-var4, 0.03, var3, var4 + 1, 0.04, var3 + 1);
                     }
                  }
               }

               Outline var9 = new Outline();
               if (var4 instanceof ManaBloom.Plant var10) {
                  if (var1.player.isShiftKeyDown()) {
                     var9.rows(3, true);
                  } else {
                     var9.color = FlowerDust.palette(var10.kind, true);
                     switch (var10.kind) {
                        case BLOOD:
                        case XP:
                        case BOTH:
                           double var20 = var10.large ? 5.0 : 2.5;
                           var9.box(0.5 - var20, -2.0, 0.5 - var20, 0.5 + var20, 3.0, 0.5 + var20);
                           break;
                        case RED:
                        case ANCIENT:
                        case HEART:
                        case LILY:
                        case PREDATOR:
                           var9.box(-4.0, -2.0, -4.0, 5.0, 3.0, 5.0);
                           if (var10.kind == ManaBloom.Kind.LILY) {
                              var9.color = 10026888;
                              var9.box(-2.0, -2.0, -2.0, 3.0, 3.0, 3.0);
                           }
                           break;
                        case CHRONO:
                           var9.box(-2.0, -1.0, -2.0, 3.0, 2.0, 3.0);
                           break;
                        case VOID:
                           var9.box(-0.5, -0.5, -0.5, 1.5, 1.5, 1.5);
                           break;
                        case REVIVAL:
                           var9.rows(5, false);
                           break;
                        case ESSENTIA:
                        case ROSE:
                           for (Direction var14 : Direction.values()) {
                              int var15 = var14.getStepX();
                              int var16 = var14.getStepY();
                              int var17 = var14.getStepZ();
                              var9.box(var15, var16, var17, var15 + 1, var16 + 1, var17 + 1);
                           }
                           break;
                        case VIS:
                        case FLUX:
                        case PURE:
                           int var11 = -(var18.getX() & 15);
                           int var12 = -(var18.getZ() & 15);
                           var9.box(var11, 0.03, var12, var11 + 16, 0.04, var12 + 16);
                           break;
                        default:
                           var9.rows(3, true);
                     }
                  }
               } else if (BuiltInRegistries.BLOCK.getKey(var4).getPath().contains("thistle")) {
                  var9.rows(4, false);
               } else {
                  var9.box(-0.5, -0.5, -0.5, 1.5, 1.5, 1.5);
               }

               var5.popPose();
               var7.endBatch(RenderType.lines());
            }
         }
      }
   }
}
