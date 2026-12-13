package dev.bt;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType.Builder;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.OffsetType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import velrondevs.botania.api.mana.ManaPool;
import velrondevs.botania.api.mana.ManaReceiver;
import velrondevs.botania.api.mana.ManaSpreader;

final class ManaBloom extends BlockEntity {
   static final List<DeferredBlock<ManaBloom.Plant>> plants = new ArrayList<>();
   static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "botanic_thaumaturge");
   static final Supplier<BlockEntityType<ManaBloom>> TYPE = TYPES.register(
      "mana_bloom", () -> Builder.of(ManaBloom::new, plants.stream().map(var0 -> (ManaBloom.Plant)var0.get()).toArray(Block[]::new)).build(null)
   );
   long born = -1L;
   int mana;
   int moonlight;
   int xpReserve;
   long infectedUntil;
   long balanceUntil;

   static void register(IEventBus var0) {
      for (ManaBloom.Kind var4 : ManaBloom.Kind.values()) {
         for (boolean var8 : new boolean[]{false, true}) {
            if (!var4.magic() || !var8) {
               String var9 = (var8 ? "greater_" : "") + switch (var4) {
                  case BLOOD -> "bloodthorn";
                  case XP -> "lorebloom";
                  case BOTH -> "soulthorn";
                  case VIS -> "visbloom";
                  case ESSENTIA -> "essentiaria";
                  case FLUX -> "flux_eater";
                  case CHRONO -> "chronobloom";
                  case MOON -> "moon_orchid";
                  case VOID -> "void_lotus";
                  case REVIVAL -> "revival_bloom";
                  case STAR -> "starbloom";
                  case SNOW -> "frostbell";
                  case ICE -> "moonfrost";
                  case PURE -> "aura_purifier";
                  case RED -> "crimson_lotus";
                  case LILY -> "chrono_lily";
                  case HEART -> "life_heart";
                  case ECLIPSE -> "eclipse";
                  case ROSE -> "alchemy_rose";
                  case ANCIENT -> "ancient_starbloom";
                  case PREDATOR -> "predatory_lily";
               };
               Properties var10 = Properties.ofFullCopy(Blocks.POPPY)
                  .offsetType(OffsetType.NONE)
                  .pushReaction(PushReaction.BLOCK)
                  .lightLevel(var1 -> var8 ? 8 : 4);
               if (var4 == ManaBloom.Kind.BLOOD || var4 == ManaBloom.Kind.XP) {
                  var10.noLootTable();
               }

               DeferredBlock var11 = Bridge.BLOCKS.registerBlock(var9, var2 -> new ManaBloom.Plant(var2, var4, var8), var10);
               plants.add(var11);
               Bridge.ITEMS.registerSimpleBlockItem(var11);
            }
         }
      }

      TYPES.register(var0);
      MagicFlowers.register();
   }

   ManaBloom(BlockPos var1, BlockState var2) {
      super(TYPE.get(), var1, var2);
   }

   protected void saveAdditional(CompoundTag var1, Provider var2) {
      super.saveAdditional(var1, var2);
      var1.putInt("Moonlight", this.moonlight);
      var1.putInt("Reserve", this.xpReserve);
      var1.putLong("Born", this.born);
      var1.putInt("Mana", this.mana);
      var1.putLong("InfectedUntil", this.infectedUntil);
   }

   protected void loadAdditional(CompoundTag var1, Provider var2) {
      super.loadAdditional(var1, var2);
      this.moonlight = var1.getInt("Moonlight");
      this.xpReserve = var1.getInt("Reserve");
      this.born = var1.contains("Born") ? var1.getLong("Born") : -1L;
      this.infectedUntil = var1.getLong("InfectedUntil");
      this.mana = Math.clamp((long)var1.getInt("Mana"), 0, 1000000);
   }

   void tick(ServerLevel var1, BlockPos var2, ManaBloom.Plant var3) {
      long var4 = var1.getGameTime();
      if (this.born < 0L) {
         this.born = var4;
         this.setChanged();
      }

      long var6 = var4 - this.born;
      if (var6 > 0L && var6 % 1200L == 0L && !var1.hasNeighborSignal(var2)) {
         Spirits.garden(var1, var2);
      }

      if (var6 > 0L && var6 % 1200L == 0L && !var1.hasNeighborSignal(var2)) {
         Hybrids.cross(this, var1, var2, var3);
      }

      if (var3.kind.magic()) {
         if (var6 > 0L && var6 % 20L == 0L && !var1.hasNeighborSignal(var2)) {
            MagicFlowers.tick(this, var1, var2, var3.kind, var6);
         }
      } else {
         if (var3.kind != ManaBloom.Kind.BOTH && BloomRules.breedingTime(var6, var4 < this.balanceUntil)) {
            this.breed(var1, var2, var3);
         }

         if (var3.kind != ManaBloom.Kind.BOTH && var6 >= 12000L) {
            var1.removeBlock(var2, false);
         } else if (var6 != 0L && var6 % 20L == 0L && !var1.hasNeighborSignal(var2)) {
            if (this.mana == 1000000) {
               this.transfer(var1, var2);
            }

            this.generate(var1, var2, var3);
            if (this.mana > 0) {
               this.transfer(var1, var2);
            }
         }
      }
   }

   void transfer(ServerLevel var1, BlockPos var2) {
      for (BlockPos var4 : BlockPos.withinManhattan(var2, 3, 3, 3)) {
         if (var2.distManhattan(var4) > 3) {
            break;
         }

         if (var1.hasChunkAt(var4) && var1.getBlockState(var4).hasBlockEntity()) {
            BlockEntity var5 = var1.getBlockEntity(var4);
            int var6;
            if (var5 instanceof ManaPool var8) {
               var6 = var8.getMaxMana();
            } else if (var5 instanceof ManaSpreader var9) {
               var6 = var9.getMaxMana();
            } else {
               if (!(var5 instanceof Relay var7)) {
                  continue;
               }

               var6 = var7.capacity();
            }

            ManaReceiver var12 = (ManaReceiver)var5;
            if (!var12.isFull()) {
               int var13 = var12.getCurrentMana();
               int var10 = Math.min(this.mana, var6 - var13);
               if (var10 > 0) {
                  var12.receiveMana(var10);
                  int var11 = Math.clamp((long)(var12.getCurrentMana() - var13), 0, var10);
                  if (var11 != 0) {
                     this.mana -= var11;
                     var5.setChanged();
                     this.setChanged();
                     if (this.mana == 0) {
                        break;
                     }
                  }
               }
            }
         }
      }
   }

   void breed(ServerLevel var1, BlockPos var2, ManaBloom.Plant var3) {
      for (Direction var5 : Plane.HORIZONTAL) {
         BlockPos var6 = var2.relative(var5);
         if (var1.hasChunkAt(var6)
            && var1.getBlockState(var6).getBlock() instanceof ManaBloom.Plant var7
            && !var7.kind.magic()
            && var7.kind != ManaBloom.Kind.BOTH
            && var7.kind != var3.kind
            && var7.large == var3.large
            && var1.getBlockEntity(var6) instanceof ManaBloom var8
            && BloomRules.ownsRoll(this.born, var8.born, var1.getGameTime(), var3.kind == ManaBloom.Kind.BLOOD)
            && Greenhouse.roll(var1, var2, var6, 50)) {
            this.sprout(var1, var3.kind == ManaBloom.Kind.BLOOD ? var2 : var6, var3.large);
         }
      }
   }

   void sprout(ServerLevel var1, BlockPos var2, boolean var3) {
      BlockState var4 = ((ManaBloom.Plant)plants.get(var3 ? 5 : 4).get()).defaultBlockState();
      ArrayList var5 = new ArrayList();

      for (BlockPos var7 : BlockPos.betweenClosed(var2.offset(-1, 0, -1), var2.offset(1, 0, 1))) {
         if (var1.hasChunkAt(var7) && var1.isEmptyBlock(var7) && var4.canSurvive(var1, var7)) {
            var5.add(var7.immutable());
         }
      }

      if (!var5.isEmpty()) {
         BlockPos var8 = (BlockPos)var5.get(var1.random.nextInt(var5.size()));
         var1.setBlockAndUpdate(var8, var4);
         var1.sendParticles(ParticleTypes.HAPPY_VILLAGER, var8.getX() + 0.5, var8.getY() + 0.6, var8.getZ() + 0.5, 15, 0.3, 0.3, 0.3, 0.0);
      }
   }

   void generate(ServerLevel var1, BlockPos var2, ManaBloom.Plant var3) {
      boolean var4 = var3.large;
      double var5 = var4 ? 5.0 : 2.5;
      double var7 = var2.getX() + 0.5;
      double var9 = var2.getZ() + 0.5;
      AABB var11 = new AABB(var7 - var5, var2.getY() - 2, var9 - var5, var7 + var5, var2.getY() + 3, var9 + var5);
      int var12 = BloomRules.multiplier(var4, var3.kind == ManaBloom.Kind.BOTH);
      int var13 = this.mana;
      if (var3.kind != ManaBloom.Kind.XP) {
         for (Mob var15 : var1.getEntitiesOfClass(Mob.class, var11)) {
            if (this.mana >= 1000000) {
               break;
            }

            if (var15.isAlive() && !var15.isSpectator() && var11.contains(var15.position())) {
               float var16 = var15.getHealth();
               if (var15.hurt(var1.damageSources().magic(), var4 ? 3.0F : 2.0F) && var15.getHealth() < var16) {
                  this.mana = Math.min(1000000, this.mana + 100 * var12);
               }
            }
         }
      }

      if (var3.kind != ManaBloom.Kind.BLOOD) {
         for (ExperienceOrb var22 : var1.getEntitiesOfClass(ExperienceOrb.class, var11)) {
            if (this.mana >= 1000000) {
               break;
            }

            if (var22.isAlive() && var11.contains(var22.position())) {
               CompoundTag var23 = var22.saveWithoutId(new CompoundTag());
               int var17 = Math.max(1, var23.getInt("Count"));
               long var18 = var22.getValue() * 50L * var12;
               if (var18 > 0L) {
                  int var20 = BloomRules.orbs(this.mana, var17, var18);
                  if (var20 != 0) {
                     if (var20 == var17) {
                        var22.discard();
                     } else {
                        var23.putInt("Count", var17 - var20);
                        var22.load(var23);
                     }

                     this.mana += (int)(var20 * var18);
                  }
               }
            }
         }
      }

      if (this.mana > var13) {
         this.setChanged();
         FlowerDust.active(var1, var2);
      }
   }

   static enum Kind {
      BLOOD,
      XP,
      BOTH,
      VIS,
      ESSENTIA,
      FLUX,
      CHRONO,
      MOON,
      VOID,
      REVIVAL,
      STAR,
      SNOW,
      ICE,
      PURE,
      RED,
      LILY,
      HEART,
      ECLIPSE,
      ROSE,
      ANCIENT,
      PREDATOR;

      boolean magic() {
         return this != BLOOD && this != XP && this != BOTH;
      }
   }

   static final class Plant extends Block implements EntityBlock {
      final ManaBloom.Kind kind;
      final boolean large;

      Plant(Properties var1, ManaBloom.Kind var2, boolean var3) {
         super(var1);
         this.kind = var2;
         this.large = var3;
      }

      public BlockEntity newBlockEntity(BlockPos var1, BlockState var2) {
         return new ManaBloom(var1, var2);
      }

      protected VoxelShape getShape(BlockState var1, BlockGetter var2, BlockPos var3, CollisionContext var4) {
         return box(2.0, 0.0, 2.0, 14.0, 16.0, 14.0);
      }

      protected boolean canSurvive(BlockState var1, LevelReader var2, BlockPos var3) {
         BlockState var4 = var2.getBlockState(var3.below());
         if (this.kind != ManaBloom.Kind.SNOW
            || !var4.is(Blocks.SNOW_BLOCK) && !var4.is(Blocks.PACKED_ICE) && !var4.is(Blocks.ICE) && !var4.is(Blocks.BLUE_ICE)) {
            return this.kind == ManaBloom.Kind.BOTH
               ? !var4.isAir() && !(var4.getBlock() instanceof LiquidBlock)
               : var4.is(BlockTags.DIRT) || var4.is(Blocks.FARMLAND);
         } else {
            return true;
         }
      }

      protected BlockState updateShape(BlockState var1, Direction var2, BlockState var3, LevelAccessor var4, BlockPos var5, BlockPos var6) {
         return var2 == Direction.DOWN && !var1.canSurvive(var4, var5) ? Blocks.AIR.defaultBlockState() : var1;
      }

      public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level var1, BlockState var2, BlockEntityType<T> var3) {
         if (var3 != ManaBloom.TYPE.get()) {
            return null;
         } else {
            return var1.isClientSide ? (var1x, var2x, var3x, var4) -> {
               long var5 = var1x.getGameTime() + Mth.getSeed(var2x);
               if (var5 % 16L == 0L) {
                  FlowerDust.idle(var1x, var2x, var1x.random, FlowerDust.palette(this.kind, (var5 & 16L) != 0L), this.large);
               }
            } : (var1x, var2x, var3x, var4) -> ((ManaBloom)var4).tick((ServerLevel)var1x, var2x, this);
         }
      }
   }
}
