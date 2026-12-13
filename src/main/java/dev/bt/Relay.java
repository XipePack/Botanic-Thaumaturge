package dev.bt;

import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType.Builder;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import velrondevs.botania.api.BotaniaCapabilities;
import velrondevs.botania.api.block.WandBindable;
import velrondevs.botania.api.mana.ManaCollector;
import velrondevs.botania.api.mana.ManaPool;
import velrondevs.botania.api.mana.ManaReceiver;
import velrondevs.botania.common.item.WandOfTheForestItem;

final class Relay extends BlockEntity implements ManaReceiver, WandBindable {
   static DeferredBlock<Relay.Emitter> aurite;
   static DeferredBlock<Relay.Emitter> thalassite;
   static DeferredBlock<Relay.Emitter> noctalium;
   static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "botanic_thaumaturge");
   static final Supplier<BlockEntityType<Relay>> TYPE = TYPES.register(
      "mana_relay", () -> Builder.of(Relay::new, new Block[]{(Block)aurite.get(), (Block)thalassite.get(), (Block)noctalium.get()}).build(null)
   );
   private static final LinkSelections<Player, Relay.Selection> pending = new LinkSelections<>();
   BlockPos destination;
   private boolean manaDirty;
   int mana;

   static DeferredBlock<Relay.Emitter> add(String var0, int var1, int var2, int var3) {
      DeferredBlock var4 = Bridge.BLOCKS
         .registerBlock(
            var0 + "_spreader",
            var3x -> new Relay.Emitter(var3x, var1, var2, var3),
            Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion().lightLevel(var0x -> 6).pushReaction(PushReaction.BLOCK)
         );
      Bridge.ITEMS.registerSimpleBlockItem(var4);
      return var4;
   }

   static void register(IEventBus var0) {
      aurite = add("aurite", 12, 250, 16737431);
      thalassite = add("thalassite", 20, 500, 3403738);
      noctalium = add("noctalium", 32, 1000, 12151039);
      TYPES.register(var0);
      var0.addListener(Relay::capabilities);
      NeoForge.EVENT_BUS.addListener(Relay::interact);
   }

   static void interact(RightClickBlock var0) {
      Player var1 = var0.getEntity();
      if (!var1.isSpectator()) {
         ItemStack var2 = var0.getItemStack();
         boolean var3 = var2.getItem() instanceof WandOfTheForestItem;
         if (var3 || var2.is(Items.STICK)) {
            Level var4 = var0.getLevel();
            BlockPos var5 = var0.getPos();
            BlockEntity var6 = var4.getBlockEntity(var5);
            Map var7 = pending.side(var4.isClientSide);
            Relay.Selection var8 = (Relay.Selection)var7.get(var1);
            if (var6 instanceof Machines && var8 != null && (var8.until < var4.getGameTime() || var8.dimension != var4.dimension())) {
               var7.remove(var1);
            }

            if (var3 && var1.isShiftKeyDown() && var6 instanceof Machines var9 && !var7.containsKey(var1)) {
               if (var4.mayInteract(var1, var5) && var1.getAbilities().mayBuild) {
                  if (var1 instanceof ServerPlayer var14) {
                     var9.toggle();
                     var9.status(var14);
                  }

                  var0.setCancellationResult(InteractionResult.sidedSuccess(var4.isClientSide));
                  var0.setCanceled(true);
               }
            } else if (var1.isShiftKeyDown() || RelayTarget.accepts(var6)) {
               if (var6 instanceof ManaBloom && !var3) {
                  if (!var4.isClientSide) {
                     int var13 = Greenhouse.multiplier(var4, var5, var5);
                     var1.displayClientMessage(
                        var13 == 1 ? Component.translatable("bt.glass.no") : Component.translatable("bt.glass.yes", new Object[]{var13}), true
                     );
                  }
               } else if (var6 instanceof Relay) {
                  if (!var4.mayInteract(var1, var5) || !var1.getAbilities().mayBuild) {
                     return;
                  }

                  var7.put(var1, new Relay.Selection(var5.immutable(), var4.dimension(), var4.getGameTime() + 1200L, var3));
                  if (!var4.isClientSide) {
                     if (var3) {
                        WandOfTheForestItem.setBindingAttempt(var2, UNBOUND_POS);
                     }

                     var1.displayClientMessage(Component.translatable("bt.link.select", new Object[]{var5.toShortString()}), true);
                  }
               } else {
                  label143: {
                     if (RelayTarget.accepts(var6)) {
                        Relay.Selection var12 = (Relay.Selection)var7.get(var1);
                        if (var12 == null) {
                           return;
                        }

                        if (var12.dimension == var4.dimension() && var12.until >= var4.getGameTime()) {
                           if (var12.wand != var3) {
                              if (!var4.isClientSide) {
                                 var1.displayClientMessage(Component.translatable("bt.link.tool"), true);
                              }

                              return;
                           }

                           if (var4.isClientSide) {
                              var7.remove(var1);
                           } else if (!(
                              var4.hasChunkAt(var12.pos)
                                 && var4.mayInteract(var1, var12.pos)
                                 && var1.getAbilities().mayBuild
                                 && var4.getBlockEntity(var12.pos) instanceof Relay var10
                           )) {
                              var7.remove(var1);
                              var1.displayClientMessage(Component.translatable("bt.link.lost"), true);
                           } else if (var10.bindTo(var1, var2, var5, var0.getHitVec().getDirection())) {
                              var7.remove(var1);
                           }
                           break label143;
                        }

                        var7.remove(var1);
                        if (!var4.isClientSide) {
                           var1.displayClientMessage(Component.translatable("bt.link.lost"), true);
                        }

                        return;
                     }

                     if (!var4.isClientSide && var7.containsKey(var1)) {
                        var1.displayClientMessage(Component.translatable("bt.link.aim"), true);
                     }

                     return;
                  }
               }

               var0.setCancellationResult(InteractionResult.sidedSuccess(var4.isClientSide));
               var0.setCanceled(true);
            }
         }
      }
   }

   static void capabilities(RegisterCapabilitiesEvent var0) {
      var0.registerBlockEntity(BotaniaCapabilities.MANA_RECEIVER, TYPE.get(), (var0x, var1) -> var0x);
   }

   public BlockPos getBinding() {
      return this.destination == null ? UNBOUND_POS : this.destination;
   }

   public boolean canSelect(Player var1, ItemStack var2, BlockPos var3, Direction var4) {
      return true;
   }

   public boolean bindTo(Player var1, ItemStack var2, BlockPos var3, Direction var4) {
      Relay.Emitter var5 = (Relay.Emitter)this.getBlockState().getBlock();
      if (!var3.equals(this.worldPosition)
         && !(this.worldPosition.distSqr(var3) > var5.range * var5.range)
         && this.level.hasChunkAt(var3)
         && RelayTarget.accepts(this.level.getBlockEntity(var3))) {
         if (!this.level.isClientSide) {
            BlockPos var6 = var3.subtract(this.worldPosition);
            Direction var7 = Direction.getNearest(var6.getX(), var6.getY(), var6.getZ());
            this.level.setBlockAndUpdate(this.worldPosition, (BlockState)this.getBlockState().setValue(BlockStateProperties.FACING, var7));
            this.link(var3.immutable());
            if (this.level instanceof ServerLevel var8) {
               Vec3 var13 = var3.getCenter().subtract(this.worldPosition.getCenter());

               for (double var10 = 0.5; var10 < var13.length(); var10 += 0.4) {
                  Vec3 var12 = this.worldPosition.getCenter().add(var13.normalize().scale(var10));
                  var8.sendParticles(FlowerDust.dust(var5.color, 1.0F), var12.x, var12.y, var12.z, 1, 0.0, 0.0, 0.0, 0.0);
               }
            }

            var1.displayClientMessage(Component.translatable("bt.link.ok", new Object[]{var3.toShortString()}), true);
         }

         return true;
      } else {
         if (!this.level.isClientSide) {
            var1.displayClientMessage(Component.translatable("bt.link.invalid", new Object[]{var5.range}), true);
         }

         return false;
      }
   }

   void link(BlockPos var1) {
      this.destination = var1;
      this.setChanged();
      this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
   }

   public CompoundTag getUpdateTag(Provider var1) {
      return this.saveWithoutMetadata(var1);
   }

   public ClientboundBlockEntityDataPacket getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }

   Relay(BlockPos var1, BlockState var2) {
      super(TYPE.get(), var1, var2);
   }

   int capacity() {
      return ((Relay.Emitter)this.getBlockState().getBlock()).rate * 10;
   }

   public Level getManaReceiverLevel() {
      return this.level;
   }

   public BlockPos getManaReceiverPos() {
      return this.worldPosition;
   }

   public int getCurrentMana() {
      return this.mana;
   }

   public boolean isFull() {
      return this.mana >= this.capacity();
   }

   public boolean canReceiveManaFromBursts() {
      return !this.isFull();
   }

   public void receiveMana(int var1) {
      if (this.level == null || !this.level.isClientSide) {
         int var2 = MachineRules.limit(this.mana, var1, this.capacity());
         if (var2 != this.mana) {
            this.mana = var2;
            this.manaDirty = true;
            this.setChanged();
         }
      }
   }

   protected void saveAdditional(CompoundTag var1, Provider var2) {
      super.saveAdditional(var1, var2);
      var1.putInt("Mana", this.mana);
      if (this.destination != null) {
         var1.putLong("Pool", this.destination.asLong());
      }
   }

   protected void loadAdditional(CompoundTag var1, Provider var2) {
      super.loadAdditional(var1, var2);
      this.destination = var1.contains("Pool") ? BlockPos.of(var1.getLong("Pool")) : null;
      this.mana = MachineRules.limit(0, var1.getInt("Mana"), this.capacity());
   }

   void send(ServerLevel var1, BlockPos var2, Direction var3, Relay.Emitter var4) {
      for (int var5 = 1; var5 <= var4.range; var5++) {
         BlockPos var6 = this.destination == null ? var2.relative(var3, var5) : this.destination;
         if (this.destination != null) {
            if (!var1.hasChunkAt(var6) || !RelayTarget.accepts(var1.getBlockEntity(var6)) || var2.distSqr(var6) > var4.range * var4.range) {
               return;
            }

            Vec3 var7 = var2.getCenter();
            Vec3 var8 = var6.getCenter().subtract(var7);

            for (double var9 = 0.0; var9 < var8.length(); var9 += 0.5) {
               if (!var1.hasChunkAt(BlockPos.containing(var7.add(var8.normalize().scale(var9))))) {
                  return;
               }
            }

            Vec3 var21 = var8.normalize();
            double var10 = 0.501 / Math.max(Math.abs(var21.x), Math.max(Math.abs(var21.y), Math.abs(var21.z)));
            BlockHitResult var12 = var1.clip(
               new ClipContext(
                  var7.add(var21.scale(var10)), var6.getCenter(), net.minecraft.world.level.ClipContext.Block.COLLIDER, Fluid.NONE, CollisionContext.empty()
               )
            );
            if (var12.getType() != Type.MISS && !var12.getBlockPos().equals(var6)) {
               return;
            }
         }

         if (!var1.hasChunkAt(var6)) {
            return;
         }

         BlockState var19 = var1.getBlockState(var6);
         if (!var19.isAir()) {
            ManaReceiver var20 = var1.getBlockEntity(var6) instanceof ManaPool var22
               ? var22
               : (ManaReceiver)var1.getCapability(BotaniaCapabilities.MANA_RECEIVER, var6, var3.getOpposite());
            if (var20 != null) {
               if (!var20.isFull() && var20.canReceiveManaFromBursts()) {
                  int var23 = var20.getCurrentMana();
                  int var25 = var4.rate;
                  if (var20 instanceof ManaPool var11) {
                     var25 = Math.min(var25, var11.getMaxMana() - var23);
                  }

                  if (var20 instanceof ManaCollector var26) {
                     var25 = Math.min(var25, var26.getMaxMana() - var23);
                  }

                  if (var25 <= 0) {
                     return;
                  }

                  for (Direction var14 : Direction.values()) {
                     if (this.mana >= var25) {
                        break;
                     }

                     if (this.destination != null || var14 != var3) {
                        BlockPos var15 = var2.relative(var14);
                        if (!var15.equals(var6) && var1.hasChunkAt(var15) && var1.getBlockEntity(var15) instanceof ManaPool var16) {
                           int var35 = var16.getCurrentMana();
                           int var18 = Math.min(var35, var25 - this.mana);
                           if (var18 > 0) {
                              var16.receiveMana(-var18);
                              this.receiveMana(Math.clamp((long)(var35 - var16.getCurrentMana()), 0, var18));
                              var1.getBlockEntity(var15).setChanged();
                           }
                        }
                     }
                  }

                  int var28 = Math.min(var25, this.mana);
                  if (var28 <= 0) {
                     return;
                  }

                  var20.receiveMana(var28);
                  int var30 = Math.clamp((long)(var20.getCurrentMana() - var23), 0, var28);
                  if (var30 == 0) {
                     return;
                  }

                  this.receiveMana(-var30);
                  if (var20 instanceof BlockEntity var31) {
                     var31.setChanged();
                  }

                  DustParticleOptions var32 = FlowerDust.dust(var4.color, 0.9F);
                  Vec3 var33 = var6.getCenter().subtract(var2.getCenter());

                  for (double var34 = 0.6; var34 < var33.length(); var34 += 0.5) {
                     Vec3 var36 = var2.getCenter().add(var33.normalize().scale(var34));
                     var1.sendParticles(var32, var36.x, var36.y, var36.z, 1, 0.0, 0.0, 0.0, 0.0);
                  }

                  return;
               }

               return;
            }

            if (!var19.getCollisionShape(var1, var6).isEmpty()) {
               return;
            }
         }
      }
   }

   static final class Emitter extends Block implements EntityBlock {
      final int range;
      final int rate;
      final int color;

      Emitter(Properties var1, int var2, int var3, int var4) {
         super(var1);
         this.range = var2;
         this.rate = var3;
         this.color = var4;
      }

      protected RenderShape getRenderShape(BlockState var1) {
         return RenderShape.ENTITYBLOCK_ANIMATED;
      }

      protected VoxelShape getShape(BlockState var1, BlockGetter var2, BlockPos var3, CollisionContext var4) {
         return box(2.0, 2.0, 2.0, 14.0, 14.0, 14.0);
      }

      protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> var1) {
         var1.add(new Property[]{BlockStateProperties.FACING});
      }

      public BlockState getStateForPlacement(BlockPlaceContext var1) {
         return (BlockState)this.defaultBlockState().setValue(BlockStateProperties.FACING, var1.getNearestLookingDirection());
      }

      protected InteractionResult useWithoutItem(BlockState var1, Level var2, BlockPos var3, Player var4, BlockHitResult var5) {
         if (!var4.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
         } else {
            if (var4.isShiftKeyDown()) {
               Relay.pending.side(var2.isClientSide).remove(var4);
            }

            if (var4 instanceof ServerPlayer var6 && var2.getBlockEntity(var3) instanceof Relay var7) {
               if (var4.isShiftKeyDown()) {
                  var7.link(null);
                  var2.setBlockAndUpdate(var3, (BlockState)var1.setValue(BlockStateProperties.FACING, var5.getDirection()));
                  var6.displayClientMessage(Component.translatable("bt.link.reset"), true);
               } else {
                  MutableComponent var9 = Component.translatable("bt.device.mana", new Object[]{var7.mana, var7.capacity()});
                  if (var7.destination != null) {
                     var9.append(Component.translatable("bt.link.current", new Object[]{var7.destination.toShortString()}));
                  }

                  var6.displayClientMessage(var9, true);
               }
            }

            return InteractionResult.sidedSuccess(var2.isClientSide);
         }
      }

      public BlockEntity newBlockEntity(BlockPos var1, BlockState var2) {
         return new Relay(var1, var2);
      }

      public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level var1, BlockState var2, BlockEntityType<T> var3) {
         return !var1.isClientSide && var3 == Relay.TYPE.get() ? (var1x, var2x, var3x, var4) -> {
            Relay var5 = (Relay)var4;
            long var6 = var1x.getGameTime() + var2x.asLong();
            if (var6 % 10L == 0L && !var1x.hasNeighborSignal(var2x)) {
               var5.send((ServerLevel)var1x, var2x, (Direction)var3x.getValue(BlockStateProperties.FACING), this);
            }

            if (var5.manaDirty && var6 % 2L == 0L) {
               var5.manaDirty = false;
               var1x.sendBlockUpdated(var2x, var3x, var3x, 2);
            }
         } : null;
      }
   }

   record Selection(BlockPos pos, ResourceKey<Level> dimension, long until, boolean wand) {
   }
}
