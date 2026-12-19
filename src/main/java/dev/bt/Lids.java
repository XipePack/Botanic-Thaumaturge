package dev.bt;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.neoforged.neoforge.event.tick.LevelTickEvent.Post;

final class Lids {
   static final Map<ServerLevel, Map<BlockPos, Long>> timers = new WeakHashMap<>();

   static void open(ServerLevel var0, BlockPos var1, int var2) {
      BlockState var3 = var0.getBlockState(var1);
      if (var3.getBlock() instanceof ChestBlock) {
         lift(var0, var1, var2);
         if (var3.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            lift(var0, var1.relative(ChestBlock.getConnectedDirection(var3)), var2);
         }
      }
   }

   static void lift(ServerLevel var0, BlockPos var1, int var2) {
      timers.computeIfAbsent(var0, var0x -> new HashMap<>()).merge(var1.immutable(), var0.getGameTime() + var2, Math::max);
      var0.blockEvent(var1, var0.getBlockState(var1).getBlock(), 1, 1);
   }

   static void tick(Post var0) {
      if (var0.getLevel() instanceof ServerLevel var1 && timers.containsKey(var1)) {
         timers.get(var1).entrySet().removeIf(var1x -> {
            if (var1x.getValue() > var1.getGameTime()) {
               return false;
            } else {
               BlockPos var2 = var1x.getKey();
               if (var1.hasChunkAt(var2) && var1.getBlockEntity(var2) instanceof ChestBlockEntity) {
                  var1.blockEvent(var2, var1.getBlockState(var2).getBlock(), 1, ChestBlockEntity.getOpenCount(var1, var2));
               }

               return true;
            }
         });
      }
   }
}
