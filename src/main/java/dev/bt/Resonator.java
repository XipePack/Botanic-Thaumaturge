package dev.bt;

import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType.Builder;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.neoforged.neoforge.registries.DeferredBlock;

final class Resonator extends BlockEntity {
   static final DeferredBlock<Resonator.Stand> ALTAR = stand("prism_altar", true);
   static final DeferredBlock<Resonator.Stand> BASE = stand("prism_pedestal", false);
   static final DeferredBlock<Block> GUIDE = focus("prism_link");
   static final DeferredBlock<Block> GEM = focus("awakened_vis_crystal");
   static final Supplier<BlockEntityType<Resonator>> TYPE = Machines.TYPES
      .register("prism_altar", () -> Builder.of(Resonator::new, new Block[]{(Block)ALTAR.get(), (Block)BASE.get()}).build(null));
   static final Supplier<BlockEntityType<PrismFocus>> OPTICS = Machines.TYPES
      .register("prism_optics", () -> Builder.of(PrismFocus::new, new Block[]{(Block)GUIDE.get(), (Block)GEM.get()}).build(null));
   ItemStack item = ItemStack.EMPTY;
   boolean charging;
   boolean active;
   int progress;
   int phase;
   int ticks;
   UUID owner;

   static DeferredBlock<Resonator.Stand> stand(String var0, boolean var1) {
      DeferredBlock var2 = Bridge.BLOCKS
         .registerBlock(
            var0,
            var1x -> new Resonator.Stand(var1x, var1),
            Properties.ofFullCopy(Blocks.QUARTZ_BLOCK).noOcclusion().strength(3.0F, 8.0F).lightLevel(var0x -> 6).pushReaction(PushReaction.BLOCK)
         );
      Bridge.ITEMS.registerSimpleBlockItem(var2);
      return var2;
   }

   static DeferredBlock<Block> focus(String var0) {
      DeferredBlock var1 = Bridge.BLOCKS
         .registerBlock(var0, PrismFocus.Housing::new, Properties.ofFullCopy(Blocks.GLASS).strength(2.0F).noOcclusion().lightLevel(var0x -> 13));
      Bridge.ITEMS.registerSimpleBlockItem(var1);
      return var1;
   }

   static void register() {
      NeoForge.EVENT_BUS.addListener(Resonator::click);
   }

   Resonator(BlockPos var1, BlockState var2) {
      super(TYPE.get(), var1, var2);
   }

   void sync() {
      this.setChanged();
      this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
   }

   void stop() {
      this.active = false;
      this.progress = this.ticks = 0;
      this.owner = null;
      this.sync();
   }

   static void click(RightClickBlock var0) {
      Player var1 = var0.getEntity();
      if (!var1.isSpectator() && var0.getHand() == InteractionHand.MAIN_HAND && var0.getLevel().getBlockEntity(var0.getPos()) instanceof Resonator var2) {
         var0.setCancellationResult(InteractionResult.sidedSuccess(var0.getLevel().isClientSide));
         var0.setCanceled(true);
         if (var1 instanceof ServerPlayer var7 && var7.mayBuild() && var0.getLevel().mayInteract(var7, var0.getPos())) {
            ItemStack var4 = var0.getItemStack();
            boolean var5 = var2.getBlockState().is((Block)ALTAR.get());
            if (var5 && var4.getItem() instanceof ItemWand) {
               if (var7.isShiftKeyDown()) {
                  var2.charging = !var2.charging;
                  var2.stop();
                  tell(var7, var2.charging ? "charge" : "craft");
               } else if (var2.active) {
                  tell(var7, var2.charging ? "power" : "busy", VisWings.charge(var2.item));
               } else {
                  List var8 = var2.ring();
                  if (var8 == null) {
                     tell(var7, "structure");
                  } else if (var2.charging) {
                     tell(var7, var2.item.is((Item)Relics.CRYSTAL.get()) ? "power" : "fragile", VisWings.charge(var2.item));
                  } else if (var2.recipe(var8) == null) {
                     tell(var7, "parts");
                  } else {
                     var2.owner = var7.getUUID();
                     var2.active = true;
                     var2.sync();
                     tell(var7, "start");
                  }
               }
            } else {
               if (var4.isEmpty()) {
                  if (!var2.item.isEmpty()) {
                     ItemStack var6 = var2.item;
                     var2.item = ItemStack.EMPTY;
                     var2.stop();
                     var7.getInventory().placeItemBackInInventory(var6);
                  } else if (var5) {
                     tell(var7, var2.charging ? "charge" : "craft");
                  }
               } else if (var2.item.isEmpty()) {
                  if (var5 && var2.charging && !var4.is((Item)Relics.CRYSTAL.get())) {
                     tell(var7, "fragile");
                     return;
                  }

                  if (var5 && !var2.charging && ResonanceRules.RITES.stream().noneMatch(var1x -> var1x.base().equals(id(var4)))) {
                     tell(var7, "craft");
                     return;
                  }

                  if (!var5 && ResonanceRules.RITES.stream().noneMatch(var1x -> var1x.parts().contains(id(var4)))) {
                     tell(var7, "parts");
                     return;
                  }

                  var2.item = var4.split(1);
                  var2.stop();
                  if (var5 && var2.charging && var2.ring() == null) {
                     tell(var7, "structure");
                  }
               }
            }
         }
      }
   }

   static void tell(ServerPlayer var0, String var1, Object... var2) {
      var0.displayClientMessage(Component.translatable("bt.res." + var1, var2), true);
   }

   static String id(ItemStack var0) {
      return BuiltInRegistries.ITEM.getKey(var0.getItem()).toString();
   }

   List<Resonator> ring() {
      BlockPos var1 = this.worldPosition;
      if (this.level.hasChunksAt(var1.offset(-5, 0, -5), var1.offset(5, 4, 5)) && this.level.getBlockState(var1.above(4)).is((Block)GUIDE.get())) {
         for (int var2 = 1; var2 <= 3; var2++) {
            if (!this.level.isEmptyBlock(var1.above(var2))) {
               return null;
            }
         }

         for (int[] var5 : ResonanceRules.TOWERS) {
            BlockPos var6 = var1.offset(var5[0], 0, var5[1]);
            if (!this.level.getBlockState(var6).is(Blocks.QUARTZ_BRICKS)
               || !this.level.getBlockState(var6.above()).is(Blocks.QUARTZ_PILLAR)
               || !this.level.getBlockState(var6.above(2)).is(Blocks.QUARTZ_PILLAR)
               || !this.level.getBlockState(var6.above(3)).is((Block)GEM.get())) {
               return null;
            }
         }

         ArrayList var10 = new ArrayList();

         for (int[] var14 : ResonanceRules.RING) {
            if (!(this.level.getBlockEntity(var1.offset(var14[0], 0, var14[1])) instanceof Resonator var7) || !var7.getBlockState().is((Block)BASE.get())) {
               return null;
            }

            var10.add(var7);
         }

         return var10;
      } else {
         return null;
      }
   }

   ResonanceRules.Rite recipe(List<Resonator> var1) {
      List var2 = var1.stream().map(var0 -> id(var0.item)).toList();
      return ResonanceRules.RITES.stream().filter(var2x -> var2x.accepts(id(this.item), var2)).findFirst().orElse(null);
   }

   void tick(ServerLevel var1) {
      if (this.active || this.charging && this.item.is((Item)Relics.CRYSTAL.get()) && VisWings.charge(this.item) < 1000000) {
         if (++this.ticks >= 10) {
            this.ticks = 0;
            var var2 = this.ring();
            if (var2 == null) {
               if (this.active) {
                  this.stop();
               }
            } else if (!this.charging) {
               ResonanceRules.Rite var7 = this.recipe(var2);
               if (var7 == null || this.owner == null) {
                  this.stop();
               } else if (++this.progress < 40) {
                  this.setChanged();
               } else {
                  ServerPlayer var4 = var1.getServer().getPlayerList().getPlayer(this.owner);
                  if (var4 == null) {
                     this.stop();
                  } else {
                     for (Resonator var6 : var2) {
                        var6.item = ItemStack.EMPTY;
                        var6.sync();
                     }

                     this.item = new ItemStack((ItemLike)BuiltInRegistries.ITEM.get(ResourceLocation.parse(var7.result())));
                     this.stop();
                     AdvancementHolder var8 = var1.getServer()
                        .getAdvancements()
                        .get(ResourceLocation.fromNamespaceAndPath("botanic_thaumaturge", "craft/prismatic_wings"));
                     if (this.item.is((Item)Relics.CRYSTAL.get()) && var8 != null) {
                        var4.getAdvancements().award(var8, "ritual");
                     }

                     var1.sendParticles(
                        ParticleTypes.END_ROD,
                        this.worldPosition.getX() + 0.5,
                        this.worldPosition.getY() + 1.3,
                        this.worldPosition.getZ() + 0.5,
                        60,
                        0.35,
                        0.4,
                        0.35,
                        0.12
                     );
                  }
               }
            } else if (!this.item.is((Item)Relics.CRYSTAL.get())) {
               this.stop();
            } else {
               int var3 = Math.min(1000000, VisWings.charge(this.item) + ResonanceRules.gain(this.phase));
               this.phase = (this.phase + 1) % 3;
               VisWings.set(this.item, var3);
               this.active = var3 < 1000000;
               this.sync();
            }
         }
      }
   }

   protected void saveAdditional(CompoundTag var1, Provider var2) {
      super.saveAdditional(var1, var2);
      if (!this.item.isEmpty()) {
         var1.put("Held", this.item.save(var2));
      }

      var1.putBoolean("Charging", this.charging);
      var1.putBoolean("Active", this.active);
      var1.putInt("Progress", this.progress);
      var1.putInt("Phase", this.phase);
      if (this.owner != null) {
         var1.putUUID("Owner", this.owner);
      }
   }

   protected void loadAdditional(CompoundTag var1, Provider var2) {
      super.loadAdditional(var1, var2);
      this.item = ItemStack.parseOptional(var2, var1.getCompound("Held"));
      this.charging = var1.getBoolean("Charging");
      this.active = var1.getBoolean("Active");
      this.progress = var1.getInt("Progress");
      this.phase = var1.getInt("Phase");
      this.owner = var1.hasUUID("Owner") ? var1.getUUID("Owner") : null;
   }

   public CompoundTag getUpdateTag(Provider var1) {
      return this.saveWithoutMetadata(var1);
   }

   public ClientboundBlockEntityDataPacket getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }

   static final class Stand extends Block implements EntityBlock {
      final boolean center;

      Stand(Properties var1, boolean var2) {
         super(var1);
         this.center = var2;
      }

      public BlockEntity newBlockEntity(BlockPos var1, BlockState var2) {
         return new Resonator(var1, var2);
      }

      protected VoxelShape getShape(BlockState var1, BlockGetter var2, BlockPos var3, CollisionContext var4) {
         return this.center ? box(0.0, 0.0, 0.0, 16.0, 13.0, 16.0) : box(2.0, 0.0, 2.0, 14.0, 16.0, 14.0);
      }

      public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level var1, BlockState var2, BlockEntityType<T> var3) {
         return this.center && !var1.isClientSide && var3 == Resonator.TYPE.get()
            ? (var0, var1x, var2x, var3x) -> ((Resonator)var3x).tick((ServerLevel)var0)
            : null;
      }

      protected void onRemove(BlockState var1, Level var2, BlockPos var3, BlockState var4, boolean var5) {
         if (!var4.is(this) && !var2.isClientSide && var2.getBlockEntity(var3) instanceof Resonator var6) {
            Block.popResource(var2, var3, var6.item);
            var6.item = ItemStack.EMPTY;
         }

         super.onRemove(var1, var2, var3, var4, var5);
      }
   }
}
