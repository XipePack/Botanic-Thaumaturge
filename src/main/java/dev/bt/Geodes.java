package dev.bt;

import java.util.ArrayDeque;
import java.util.Map;
import java.util.Queue;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.neoforged.neoforge.event.level.ChunkEvent.Load;
import net.neoforged.neoforge.event.tick.LevelTickEvent.Post;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

final class Geodes {
   static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, "botanic_thaumaturge");
   static final DeferredHolder<SoundEvent, SoundEvent> CHIME = sound("crystal_chime");
   static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("crystal_hurt");
   static final DeferredHolder<SoundEvent, SoundEvent> FADE = sound("crystal_fade");
   static final Map<ServerLevel, Queue<Long>> pending = new WeakHashMap<>();

   static DeferredHolder<SoundEvent, SoundEvent> sound(String var0) {
      return SOUNDS.register(var0, () -> SoundEvent.createVariableRangeEvent(Meteor.id(var0)));
   }

   static void load(Load var0) {
      if (var0.isNewChunk() && var0.getLevel() instanceof ServerLevel var1 && var1.dimension() == Level.OVERWORLD) {
         for (LevelChunkSection var5 : var0.getChunk().getSections()) {
            if (var5.maybeHas(var0x -> var0x.is(Blocks.BUDDING_AMETHYST))) {
               synchronized (pending) {
                  pending.computeIfAbsent(var1, var0x -> new ArrayDeque<>()).add(var0.getChunk().getPos().toLong());
                  return;
               }
            }
         }
      }
   }

   static void tick(Post var0) {
      if (var0.getLevel() instanceof ServerLevel var1 && var1.dimension() == Level.OVERWORLD) {
         Long var7;
         synchronized (pending) {
            Queue<Long> var4 = pending.get(var1);
            if (var4 == null || (var7 = (Long)var4.poll()) == null) {
               return;
            }
         }

         LevelChunk var8 = var1.getChunkSource().getChunkNow((int)var7.longValue(), (int)(var7 >> 32));
         if (var8 != null) {
            spawn(var1, var8);
         }
      }
   }

   static void spawn(ServerLevel var0, LevelChunk var1) {
      ChunkPos var2 = var1.getPos();
      HeraldData var3 = HeraldData.of(var0);

      for (int var4 = -1; var4 <= 1; var4++) {
         for (int var5 = -1; var5 <= 1; var5++) {
            if (var3.records.contains("geode_" + (var2.x + var4) + "_" + (var2.z + var5))) {
               return;
            }
         }
      }

      if (var0.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING) && var0.random.nextInt(3) == 0) {
         int var17 = 0;

         for (LevelChunkSection var8 : var1.getSections()) {
            int var9 = var0.getMinBuildHeight() + 16 * var17++;
            if (var8.maybeHas(var0x -> var0x.is(Blocks.BUDDING_AMETHYST))) {
               for (int var10 = 0; var10 < 16; var10++) {
                  for (int var11 = 0; var11 < 16; var11++) {
                     for (int var12 = 0; var12 < 16; var12++) {
                        if (var8.getBlockState(var11, var10, var12).is(Blocks.BUDDING_AMETHYST)) {
                           BlockPos var13 = new BlockPos(var2.getMinBlockX() + var11, var9 + var10, var2.getMinBlockZ() + var12);

                           for (BlockPos var15 : BlockPos.withinManhattan(var13, 3, 3, 3)) {
                              if (var15.getX() >> 4 == var2.x && var15.getZ() >> 4 == var2.z && var0.isEmptyBlock(var15) && var0.isEmptyBlock(var15.above())) {
                                 Herald var16 = (Herald)((EntityType)Herald.Kind.CRYSTAL.type.get()).create(var0);
                                 if (var16 == null) {
                                    return;
                                 }

                                 var16.moveTo(var15.getX() + 0.5, var15.getY() + 0.2, var15.getZ() + 0.5, var0.random.nextFloat() * 360.0F, 0.0F);
                                 if (var0.noCollision(var16) && var0.addFreshEntity(var16)) {
                                    var3.records.putBoolean("geode_" + var2.x + "_" + var2.z, true);
                                    var3.setDirty();
                                    return;
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
