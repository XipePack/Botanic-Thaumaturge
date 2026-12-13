package dev.bt;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.content.essentia.item.ComponentEssentia;
import com.leclowndu93150.thaumaturge.content.item.PhialItem;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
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
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import velrondevs.botania.api.BotaniaCapabilities;
import velrondevs.botania.api.mana.ManaItem;
import velrondevs.botania.api.mana.ManaPool;
import velrondevs.botania.api.mana.ManaReceiver;
import velrondevs.botania.common.item.ManaTabletItem;

class Machines extends BlockEntity implements ManaReceiver {
   static final Map<Machines.Kind, DeferredBlock<Machines.Device>> blocks = new EnumMap<>(Machines.Kind.class);
   static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "botanic_thaumaturge");
   static final Supplier<BlockEntityType<Machines>> ENGINE = TYPES.register("aura_engine", () -> Builder.of(Machines::new, matching(false)).build(null));
   static final Supplier<BlockEntityType<Machines.Reservoir>> TANK = TYPES.register(
      "mana_reservoir", () -> Builder.of(Machines.Reservoir::new, matching(true)).build(null)
   );
   final Machines.Kind kind;
   int mana;
   boolean output;
   long disabledUntil;
   boolean dirtyHud;
   long lastWork = -100L;
   long boostTick = -1L;

   static Block[] matching(boolean var0) {
      return blocks.entrySet()
         .stream()
         .filter(var1 -> var1.getKey().storage() == var0)
         .map(var0x -> (Machines.Device)var0x.getValue().get())
         .toArray(Block[]::new);
   }

   static void register(IEventBus var0) {
      for (Machines.Kind var4 : Machines.Kind.values()) {
         DeferredBlock var5 = Bridge.BLOCKS
            .registerBlock(
               var4.name().toLowerCase(Locale.ROOT),
               var1 -> new Machines.Device(var1, var4),
               Properties.ofFullCopy(Blocks.IRON_BLOCK)
                  .strength(3.0F, 8.0F)
                  .noOcclusion()
                  .lightLevel(var1 -> var4.storage() ? 9 : 6)
                  .pushReaction(PushReaction.BLOCK)
            );
         blocks.put(var4, var5);
         Bridge.ITEMS.registerSimpleBlockItem(var5);
      }

      TYPES.register(var0);
      var0.addListener(Machines::capabilities);
   }

   static void capabilities(RegisterCapabilitiesEvent var0) {
      var0.registerBlockEntity(BotaniaCapabilities.MANA_RECEIVER, ENGINE.get(), (var0x, var1) -> var0x);
      var0.registerBlockEntity(BotaniaCapabilities.MANA_RECEIVER, TANK.get(), (var0x, var1) -> var0x);
   }

   public CompoundTag getUpdateTag(Provider var1) {
      return this.saveWithoutMetadata(var1);
   }

   public ClientboundBlockEntityDataPacket getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }

   void sync() {
      this.dirtyHud = false;
      if (this.level instanceof ServerLevel var1) {
         var1.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
      }
   }

   void toggle() {
      this.output = !this.output;
      this.setChanged();
      this.sync();
   }

   private void tablet(ServerLevel var1, BlockPos var2) {
      if (this.output ? this.mana > 0 : !this.isFull()) {
         double var3 = var2.getY() + (this.kind == Machines.Kind.ESSENTIA_POOL ? 0.625 : 1.0);
         AABB var5 = new AABB(var2.getX(), var3 - 0.04, var2.getZ(), var2.getX() + 1, var3 + 0.38, var2.getZ() + 1);

         for (ItemEntity var7 : var1.getEntitiesOfClass(ItemEntity.class, var5)) {
            if (var7.isAlive() && var5.contains(var7.position()) && var7.getItem().getItem() instanceof ManaTabletItem) {
               ItemStack var8 = var7.getItem().copy();
               ManaItem var9 = (ManaItem)var8.getCapability(BotaniaCapabilities.MANA_ITEM);
               if (var9 != null) {
                  int var10 = this.mana;
                  this.exchange(var9);
                  if (var10 != this.mana) {
                     var7.setItem(var8);
                     return;
                  }
               }
            }
         }
      }
   }

   void exchange(ManaItem var1) {
      if (this.level == null || this.disabledUntil <= this.level.getGameTime()) {
         if (this.output ? var1.canReceiveManaFromPool(this) : !var1.isNoExport() && var1.canExportManaToPool(this)) {
            int var2 = MachineRules.transfer(this.output, this.mana, this.getMaxMana(), var1.getMaxMana(), var1::getMana, var1::addMana);
            if (var2 != 0) {
               this.receiveMana(var2);
            }
         }
      }
   }

   Machines(BlockPos var1, BlockState var2) {
      this(ENGINE.get(), var1, var2);
   }

   Machines(BlockEntityType<?> var1, BlockPos var2, BlockState var3) {
      super(var1, var2, var3);
      this.kind = ((Machines.Device)var3.getBlock()).kind;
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

   public int getMaxMana() {
      return switch (this.kind) {
         case ESSENTIA_POOL -> 2000000;
         case ASTRAL_ACCUMULATOR -> 100000000;
         default -> 20000;
      };
   }

   public boolean isFull() {
      return this.mana >= this.getMaxMana();
   }

   public boolean canReceiveManaFromBursts() {
      return this.kind != Machines.Kind.VIS_CONVERTER && !this.isFull();
   }

   public void receiveMana(int var1) {
      if (this.level == null || !this.level.isClientSide) {
         int var2 = MachineRules.limit(this.mana, var1, this.getMaxMana());
         if (var2 != this.mana) {
            this.mana = var2;
            this.setChanged();
            this.dirtyHud = true;
         }
      }
   }

   protected void saveAdditional(CompoundTag var1, Provider var2) {
      super.saveAdditional(var1, var2);
      var1.putLong("LastWork", this.lastWork);
      var1.putInt("Mana", this.mana);
      var1.putBoolean("Output", this.output);
   }

   protected void loadAdditional(CompoundTag var1, Provider var2) {
      super.loadAdditional(var1, var2);
      this.lastWork = var1.contains("LastWork") ? var1.getLong("LastWork") : -100L;
      this.mana = MachineRules.limit(0, var1.getInt("Mana"), this.getMaxMana());
      this.output = var1.getBoolean("Output");
   }

   void status(ServerPlayer var1) {
      MutableComponent var2 = Component.translatable("bt.device.mana", new Object[]{this.mana, this.getMaxMana()});
      var2.append(Component.translatable(this.output ? "bt.device.out" : "bt.device.in"));
      if (this instanceof Machines.Reservoir var3 && this.kind == Machines.Kind.ESSENTIA_POOL) {
         var2.append(Component.translatable("bt.device.aspect", new Object[]{var3.aspect == null ? "—" : ((IAspect)var3.aspect.value()).tag(), var3.amount}));
      }

      if (this.disabledUntil > this.level.getGameTime() || this.level.hasNeighborSignal(this.worldPosition)) {
         var2.append(Component.translatable("bt.device.paused"));
      }

      var1.displayClientMessage(var2, true);
   }

   void run(ServerLevel var1, BlockPos var2) {
      if (this.disabledUntil <= var1.getGameTime()) {
         if (this instanceof Machines.Reservoir var14) {
            if (var14.output) {
               this.push(var1, var2);
            }
         } else {
            if (this.kind == Machines.Kind.VIS_CONVERTER) {
               this.push(var1, var2);
               if (this.mana > 19800 || !MachineRules.canDrain(AuraHelper.getVis(var1, var2), AuraHelper.getAuraBase(var1, var2))) {
                  return;
               }

               float var3 = AuraHelper.drainVis(var1, var2, 1.0F, false);
               if (var3 <= 0.0F) {
                  return;
               }

               this.receiveMana((int)(var3 * 200.0F));
               this.push(var1, var2);
            } else {
               boolean var13 = this.kind == Machines.Kind.AURA_STABILIZER;
               int var4 = var13 ? 1000 : 500;
               if (var13 ? AuraHelper.getFlux(var1, var2) < 1.0F : !AuraHelper.canAcceptVis(var1, var2, 1.0F)) {
                  return;
               }

               for (Direction var8 : Direction.values()) {
                  if (this.mana >= var4) {
                     break;
                  }

                  BlockPos var9 = var2.relative(var8);
                  if (var1.hasChunkAt(var9) && var1.getBlockEntity(var9) instanceof ManaPool var10) {
                     int var15 = var10.getCurrentMana();
                     int var12 = Math.min(var4 - this.mana, var15);
                     if (var12 > 0) {
                        var10.receiveMana(-var12);
                        this.receiveMana(Math.clamp((long)(var15 - var10.getCurrentMana()), 0, var12));
                        var1.getBlockEntity(var9).setChanged();
                     }
                  }
               }

               if (this.mana < var4) {
                  return;
               }

               if (var13) {
                  if (AuraHelper.drainFlux(var1, var2, 1.0F, false) <= 0.0F) {
                     return;
                  }
               } else {
                  AuraHelper.addVis(var1, var2, 1.0F);
               }

               this.receiveMana(-var4);
            }

            this.lastWork = var1.getGameTime();
            this.dirtyHud = true;
            var1.sendParticles(ParticleTypes.END_ROD, var2.getX() + 0.5, var2.getY() + 1.1, var2.getZ() + 0.5, 4, 0.2, 0.1, 0.2, 0.02);
         }
      }
   }

   void push(ServerLevel var1, BlockPos var2) {
      int var3 = Math.min(this.mana, 10000);

      for (Direction var7 : Direction.values()) {
         if (var3 <= 0) {
            break;
         }

         BlockPos var8 = var2.relative(var7);
         if (var1.hasChunkAt(var8)) {
            BlockEntity var9 = var1.getBlockEntity(var8);
            if (!(var9 instanceof Machines.Reservoir var10 && var10.output) && var9 instanceof ManaPool var14) {
               int var11 = var14.getCurrentMana();
               int var12 = MachineRules.move(var3, var11, var14.getMaxMana());
               if (var12 > 0 && !var14.isFull()) {
                  var14.receiveMana(var12);
                  int var13 = Math.clamp((long)(var14.getCurrentMana() - var11), 0, var12);
                  this.receiveMana(-var13);
                  var3 -= var13;
                  var9.setChanged();
               }
            }
         }
      }
   }

   static final class Device extends Block implements EntityBlock {
      final Machines.Kind kind;

      Device(Properties var1, Machines.Kind var2) {
         super(var1);
         this.kind = var2;
      }

      public BlockEntity newBlockEntity(BlockPos var1, BlockState var2) {
         return (BlockEntity)(this.kind.storage() ? new Machines.Reservoir(var1, var2) : new Machines(var1, var2));
      }

      public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level var1, BlockState var2, BlockEntityType<T> var3) {
         return !var1.isClientSide && var3 == (this.kind.storage() ? (BlockEntityType)Machines.TANK.get() : (BlockEntityType)Machines.ENGINE.get())
            ? (var0, var1x, var2x, var3x) -> {
               Machines var4 = (Machines)var3x;
               long var5 = var0.getGameTime() + var1x.asLong();
               if (var5 % 4L == 0L && !var0.hasNeighborSignal(var1x)) {
                  var4.tablet((ServerLevel)var0, var1x);
                  if (var5 % 20L == 0L) {
                     var4.run((ServerLevel)var0, var1x);
                  }
               }

               if (var4.dirtyHud && var5 % 4L == 0L) {
                  var4.sync();
               }
            }
            : null;
      }

      protected VoxelShape getShape(BlockState var1, BlockGetter var2, BlockPos var3, CollisionContext var4) {
         return this.kind == Machines.Kind.ESSENTIA_POOL ? box(0.0, 0.0, 0.0, 16.0, 10.0, 16.0) : box(0.0, 0.0, 0.0, 16.0, 16.0, 16.0);
      }

      protected List<ItemStack> getDrops(BlockState var1, net.minecraft.world.level.storage.loot.LootParams.Builder var2) {
         var var3 = super.getDrops(var1, var2);
         if (var2.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof Machines var4) {
            for (ItemStack var6 : var3) {
               if (var6.is(this.asItem())) {
                  var4.saveToItem(var6, var2.getLevel().registryAccess());
               }
            }
         }

         return var3;
      }

      protected InteractionResult useWithoutItem(BlockState var1, Level var2, BlockPos var3, Player var4, BlockHitResult var5) {
         if (var4 instanceof ServerPlayer var6 && var2.getBlockEntity(var3) instanceof Machines var7) {
            if (var4.isShiftKeyDown() && var4.getMainHandItem().isEmpty() && var4.getAbilities().mayBuild) {
               var7.toggle();
            }

            var7.status(var6);
         }

         return InteractionResult.sidedSuccess(var2.isClientSide);
      }

      protected ItemInteractionResult useItemOn(
         ItemStack var1, BlockState var2, Level var3, BlockPos var4, Player var5, InteractionHand var6, BlockHitResult var7
      ) {
         if (!var1.isEmpty() && var1.getCapability(BotaniaCapabilities.MANA_ITEM) != null) {
            if (var5 instanceof ServerPlayer var11 && var3.getBlockEntity(var4) instanceof Machines var12) {
               var12.exchange((ManaItem)var1.getCapability(BotaniaCapabilities.MANA_ITEM));
               var12.status(var11);
            }

            return ItemInteractionResult.sidedSuccess(var3.isClientSide);
         } else if (this.kind == Machines.Kind.ESSENTIA_POOL && var1.getItem() instanceof PhialItem) {
            if (var5 instanceof ServerPlayer var8 && var3.getBlockEntity(var4) instanceof Machines.Reservoir var9) {
               var9.phial(var8, var6, var1);
               var9.status(var8);
            }

            return ItemInteractionResult.sidedSuccess(var3.isClientSide);
         } else {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
         }
      }
   }

   static enum Kind {
      MANA_CONDENSER,
      VIS_CONVERTER,
      ESSENTIA_POOL,
      AURA_STABILIZER,
      ASTRAL_ACCUMULATOR;

      boolean storage() {
         return this == ESSENTIA_POOL || this == ASTRAL_ACCUMULATOR;
      }
   }

   static final class Reservoir extends Machines implements ManaPool {
      Holder<IAspect> aspect;
      int amount;

      Reservoir(BlockPos var1, BlockState var2) {
         super(TANK.get(), var1, var2);
      }

      public boolean isOutputtingPower() {
         return this.output;
      }

      public Optional<DyeColor> getColor() {
         return Optional.empty();
      }

      public void setColor(Optional<DyeColor> var1) {
      }

      @Override
      protected void saveAdditional(CompoundTag var1, Provider var2) {
         super.saveAdditional(var1, var2);
         if (this.aspect != null && this.amount > 0) {
            var1.putString("Aspect", ((ResourceKey)this.aspect.unwrapKey().orElseThrow()).location().toString());
            var1.putInt("Amount", this.amount);
         }
      }

      @Override
      protected void loadAdditional(CompoundTag var1, Provider var2) {
         super.loadAdditional(var1, var2);
         ResourceLocation var3 = ResourceLocation.tryParse(var1.getString("Aspect"));
         this.aspect = var3 != null && this.kind == Machines.Kind.ESSENTIA_POOL
            ? (Holder)var2.lookupOrThrow(IAspect.REGISTRY_KEY).get(ResourceKey.create(IAspect.REGISTRY_KEY, var3)).orElse(null)
            : null;
         this.amount = this.aspect == null ? 0 : Math.clamp((long)var1.getInt("Amount"), 0, 1000);
         if (this.amount == 0) {
            this.aspect = null;
         }
      }

      int feed(int var1) {
         if (this.aspect != null && this.amount > 0) {
            int var2 = 150 * (1 + MagicFlowers.depth((IAspect)this.aspect.value(), 6));
            if (var1 < var2) {
               return 0;
            } else {
               if (--this.amount == 0) {
                  this.aspect = null;
               }

               this.setChanged();
               this.dirtyHud = true;
               return var2;
            }
         } else {
            return 0;
         }
      }

      void phial(ServerPlayer var1, InteractionHand var2, ItemStack var3) {
         AspectList var4 = ComponentEssentia.phial(var3).getAspects();
         ItemStack var5;
         if (var4.isEmpty()) {
            if (this.aspect == null || this.amount <= 0) {
               return;
            }

            int var6 = Math.min(10, this.amount);
            var5 = PhialItem.makeFilled(this.aspect, var6);
            this.amount -= var6;
            if (this.amount == 0) {
               this.aspect = null;
            }
         } else {
            if (var4.size() != 1) {
               return;
            }

            AspectInstance var7 = (AspectInstance)var4.entries().getFirst();
            if (!MachineRules.fits(this.amount, var7.amount(), this.aspect == null || this.aspect.equals(var7.aspect()))) {
               return;
            }

            this.aspect = var7.aspect();
            this.amount = this.amount + var7.amount();
            var5 = new ItemStack(var3.getItem());
         }

         if (var3.getCount() == 1) {
            var1.setItemInHand(var2, var5);
         } else {
            var3.shrink(1);
            if (!var1.getInventory().add(var5)) {
               var1.drop(var5, false);
            }
         }

         this.setChanged();
         this.sync();
      }
   }
}
