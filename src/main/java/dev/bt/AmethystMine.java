package dev.bt;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType.Builder;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

final class AmethystMine extends Block implements EntityBlock {
   static final DeferredBlock<AmethystMine> MINE = Meteor.BLOCKS.register("amethyst_mine", ()->new AmethystMine(MineKind.AMETHYST));
   static final DeferredBlock<AmethystMine> LIGHT = Meteor.BLOCKS.register("luminarium_mine",()->new AmethystMine(MineKind.LIGHT));
   static final DeferredBlock<AmethystMine> ENDER = Meteor.BLOCKS.register("ender_pearl_mine",()->new AmethystMine(MineKind.ENDER));
   static final DeferredBlock<AmethystMine> GOLD = Meteor.BLOCKS.register("gold_mine",()->new AmethystMine(MineKind.GOLD));
   static final DeferredBlock<AmethystMine> THAUM = Meteor.BLOCKS.register("thaumium_mine",()->new AmethystMine(MineKind.THAUM));
   final MineKind kind;
   static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "botanic_thaumaturge");
   static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AmethystMine.Storage>> STORAGE = TYPES.register(
      "amethyst_mine", () -> Builder.of(AmethystMine.Storage::new, new Block[]{MINE.get(),LIGHT.get(),ENDER.get(),GOLD.get(),THAUM.get()}).build(null)
   );

   static void register(IEventBus var0) {
      Meteor.ITEMS.registerSimpleBlockItem(MINE);
      Meteor.ITEMS.registerSimpleBlockItem(LIGHT);
      Meteor.ITEMS.registerSimpleBlockItem(ENDER);
      Meteor.ITEMS.registerSimpleBlockItem(GOLD);
      Meteor.ITEMS.registerSimpleBlockItem(THAUM);
      TYPES.register(var0);
      VaultMenu.MENUS.register(var0);
   }

   AmethystMine(MineKind kind) {
      super(Properties.ofFullCopy(Blocks.AMETHYST_BLOCK).noOcclusion().strength(2.5F).lightLevel(var0 -> 5).pushReaction(PushReaction.BLOCK));
      this.kind=kind;
   }

   protected VoxelShape getShape(BlockState var1, BlockGetter var2, BlockPos var3, CollisionContext var4) {
      return Shapes.or(box(0.0, 0.0, 0.0, 16.0, 8.0, 16.0), box(2.0, 8.0, 2.0, 14.0, 15.0, 14.0));
   }

   public AmethystMine.Storage newBlockEntity(BlockPos var1, BlockState var2) {
      return new AmethystMine.Storage(var1, var2);
   }

   protected InteractionResult useWithoutItem(BlockState var1, Level var2, BlockPos var3, Player var4, BlockHitResult var5) {
      if (!var2.isClientSide && var2.getBlockEntity(var3) instanceof AmethystMine.Storage var6) {
         var4.openMenu(var6);
      }

      return InteractionResult.sidedSuccess(var2.isClientSide);
   }

   protected void onRemove(BlockState var1, Level var2, BlockPos var3, BlockState var4, boolean var5) {
      if (!var4.is(this) && !var2.isClientSide && var2.getBlockEntity(var3) instanceof AmethystMine.Storage var6) {
         Containers.dropContents(var2, var3, var6);
         var2.updateNeighbourForOutputSignal(var3, this);
      }

      super.onRemove(var1, var2, var3, var4, var5);
   }

   static final class Storage extends BaseContainerBlockEntity {
      private NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);

      Storage(BlockPos var1, BlockState var2) {
         super((BlockEntityType)AmethystMine.STORAGE.get(), var1, var2);
      }

      public int getContainerSize() {
         return 27;
      }

      protected NonNullList<ItemStack> getItems() {
         return this.items;
      }

      protected void setItems(NonNullList<ItemStack> var1) {
         this.items = var1;
      }

      protected Component getDefaultName() {
         return this.getBlockState().getBlock().getName();
      }

      protected AbstractContainerMenu createMenu(int var1, Inventory var2) {
         return new VaultMenu(var1, var2, this, this.kind());
      }

      MineKind kind() {
         return ((AmethystMine)getBlockState().getBlock()).kind;
      }

      public boolean canPlaceItem(int var1, ItemStack var2) {
         return VaultMenu.accepts(this.kind(), var2);
      }

      protected void loadAdditional(CompoundTag var1, Provider var2) {
         super.loadAdditional(var1, var2);
         this.items.clear();
         ContainerHelper.loadAllItems(var1, this.items, var2);
      }

      protected void saveAdditional(CompoundTag var1, Provider var2) {
         super.saveAdditional(var1, var2);
         ContainerHelper.saveAllItems(var1, this.items, var2);
      }
   }
}