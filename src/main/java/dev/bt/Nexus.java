package dev.bt;

import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import velrondevs.botania.api.BotaniaCapabilities;
import velrondevs.botania.api.mana.ManaPool;
import velrondevs.botania.api.mana.ManaReceiver;

final class Nexus extends BlockEntity implements ManaReceiver {
   static final String MOD = "botanic_thaumaturge:";
   static final String ALTAR = "confluence_altar";
   static final DeferredBlock<Nexus.Altar> BLOCK = Bridge.BLOCKS
      .registerBlock(
         "confluence_altar",
         Nexus.Altar::new,
         Properties.ofFullCopy(Blocks.ENCHANTING_TABLE).strength(3.0F, 8.0F).noOcclusion().lightLevel(var0 -> 6).pushReaction(PushReaction.BLOCK)
      );
   static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "botanic_thaumaturge");
   static final Supplier<BlockEntityType<Nexus>> TYPE = TYPES.register(
      "confluence_altar", () -> Builder.of(Nexus::new, new Block[]{(Block)BLOCK.get()}).build(null)
   );
   static final List<Nexus.Rite> RITES = rites();
   private final List<ItemStack> inputs = new ArrayList<>();
   List<ItemStack> finishing = List.of();
   long finishTime = -100L;
   private boolean pendingSync;
   private int mana;
   private float vis;
   static final int CAP = 100000;

   static void register(IEventBus var0) {
      Bridge.ITEMS.registerSimpleBlockItem(BLOCK);
      Bridge.ITEMS.registerSimpleItem("noctalium_ingot");
      Bridge.ITEMS.registerSimpleItem("unstable_noctalium");
      TYPES.register(var0);
      var0.addListener(Nexus::capabilities);
   }

   static void capabilities(RegisterCapabilitiesEvent var0) {
      var0.registerBlockEntity(BotaniaCapabilities.MANA_RECEIVER, TYPE.get(), (var0x, var1) -> var0x);
   }

   private static List<Nexus.Rite> rites() {
      ArrayList var0 = new ArrayList();

      for (List var2 : NoctaliumRules.RECIPES) {
         var0.add(new Nexus.Rite("botanic_thaumaturge:noctalium_ingot", 75000, 75, var2));
      }

      var0.add(new Nexus.Rite("botania:manasteel_ingot", 1000, 1, "minecraft:iron_ingot", "thaumaturge:salis_mundus"));
      var0.add(new Nexus.Rite("botania:mana_diamond", 8000, 5, "minecraft:diamond", "thaumaturge:quicksilver"));
      var0.add(new Nexus.Rite("thaumaturge:ingot_thaumium", 2500, 3, "botania:manasteel_ingot", "thaumaturge:amber"));
      var0.add(new Nexus.Rite("thaumaturge:alumentum", 1200, 2, "minecraft:coal", "botania:mana_powder"));

      for (String var4 : NoctTools.KINDS) {
         var0.add(
            new Nexus.Rite(
               "botanic_thaumaturge:charged_noctalium_" + var4,
               30000,
               30,
               "botanic_thaumaturge:noctalium_" + var4,
               "thaumaturge:ingot_void",
               "thaumaturge:primal_charm",
               "thaumaturge:salis_mundus"
            )
         );
      }

      return List.copyOf(var0);
   }

   float storedVis() {
      return this.vis;
   }

   Nexus(BlockPos var1, BlockState var2) {
      super(TYPE.get(), var1, var2);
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
      return this.mana >= 100000;
   }

   public boolean canReceiveManaFromBursts() {
      return !this.isFull() && this.level != null && !this.level.hasNeighborSignal(this.worldPosition);
   }

   public void receiveMana(int var1) {
      if (this.level == null || !this.level.isClientSide) {
         int var2 = (int)Math.clamp((long)this.mana + var1, 0L, 100000L);
         this.pendingSync = this.pendingSync | var2 != this.mana;
         this.mana = var2;
         this.setChanged();
      }
   }

   private void charge(ServerLevel var1, BlockPos var2) {
      int var3 = this.mana;

      for (Direction var5 : Plane.HORIZONTAL) {
         if (this.isFull()) {
            break;
         }

         BlockPos var6 = var2.relative(var5);
         if (var1.hasChunkAt(var6) && var1.getBlockEntity(var6) instanceof ManaPool var7) {
            int var12 = Math.min(100000 - this.mana, Math.min(1000, var7.getCurrentMana()));
            if (var12 > 0) {
               var7.receiveMana(-var12);
               var1.getBlockEntity(var6).setChanged();
               this.receiveMana(var12);
               break;
            }
         }
      }

      float var9 = this.vis;
      if (this.vis < 100.0F) {
         float var10 = AuraHelper.getVis(var1, var2) - AuraHelper.getAuraBase(var1, var2) * 0.25F;
         float var11 = Math.min(Math.min(var10, 100.0F - this.vis), 1.0F);
         if (var11 > 0.0F) {
            this.vis = this.vis + AuraHelper.drainVis(var1, var2, var11, false);
            if (this.vis != var9) {
               this.setChanged();
            }
         }
      }

      if (var9 != this.vis || var3 != this.mana) {
         this.inputsChanged();
      }

      if (var9 != this.vis || var3 != this.mana) {
         var1.sendParticles(ParticleTypes.ENCHANT, var2.getX() + 0.5, var2.getY() + 1, var2.getZ() + 0.5, 4, 0.4, 0.3, 0.4, 0.25);
      }
   }

   private Nexus.Rite match() {
      for (Nexus.Rite var2 : RITES) {
         if (var2.items.size() == this.inputs.size() && var2.accepts(this.inputs)) {
            return var2;
         }
      }

      return null;
   }

   List<ItemStack> visibleInputs() {
      return this.inputs;
   }

   private void inputsChanged() {
      this.pendingSync = false;
      this.setChanged();
      if (this.level instanceof ServerLevel var1) {
         var1.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
      }
   }

   public CompoundTag getUpdateTag(Provider var1) {
      return this.saveWithoutMetadata(var1);
   }

   public ClientboundBlockEntityDataPacket getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }

   private void insert(ServerPlayer var1, ItemStack var2) {
      this.inputs.add(var2.copyWithCount(1));
      if (RITES.stream().noneMatch(var1x -> var1x.accepts(this.inputs))) {
         this.inputs.removeLast();
         var1.displayClientMessage(Component.translatable("bt.altar.reject"), true);
      } else {
         if (!var1.isCreative()) {
            var2.shrink(1);
         }

         this.inputsChanged();
         this.status(var1);
      }
   }

   private void status(ServerPlayer var1) {
      MutableComponent var2 = Component.empty();

      for (ItemStack var4 : this.inputs) {
         if (!var2.getString().isEmpty()) {
            var2.append(" + ");
         }

         var2.append(var4.getHoverName());
      }

      var1.displayClientMessage(Component.translatable("bt.altar.status", new Object[]{this.mana, (int)this.vis, var2}), true);
      Nexus.Rite var5 = this.match();
      if (var5 != null) {
         var1.sendSystemMessage(
            Component.translatable(
               "bt.altar.cost", new Object[]{((Item)BuiltInRegistries.ITEM.get(ResourceLocation.parse(var5.output))).getDescription(), var5.mana, var5.vis}
            )
         );
      }
   }

   private void activate(ServerPlayer var1) {
      if (var1.isShiftKeyDown()) {
         if (!this.inputs.isEmpty()) {
            var1.getInventory().placeItemBackInInventory(this.inputs.removeLast());
            this.inputsChanged();
         }

         this.status(var1);
      } else {
         Nexus.Rite var2 = this.match();
         if (var2 != null && this.mana >= var2.mana && !(this.vis < var2.vis)) {
            ItemStack var3 = new ItemStack((ItemLike)BuiltInRegistries.ITEM.get(ResourceLocation.parse(var2.output)));
            if (!var3.isEmpty()) {
               for (ItemStack var5 : this.inputs) {
                  if (var5.getItem() instanceof NoctTools) {
                     var3.applyComponents(var5.getComponentsPatch());
                  }
               }

               this.mana = this.mana - var2.mana;
               this.vis = this.vis - var2.vis;
               this.inputs.clear();
               this.inputsChanged();
               var1.getInventory().placeItemBackInInventory(var3);
               ServerLevel var7 = (ServerLevel)this.level;
               var7.sendParticles(
                  ParticleTypes.WITCH,
                  this.worldPosition.getX() + 0.5,
                  this.worldPosition.getY() + 1,
                  this.worldPosition.getZ() + 0.5,
                  35,
                  0.35,
                  0.2,
                  0.35,
                  0.05
               );
               var7.playSound(null, this.worldPosition, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0F, 0.9F);
               if (var2.output.startsWith("botanic_thaumaturge:")) {
                  ResourceLocation var8 = ResourceLocation.fromNamespaceAndPath("botanic_thaumaturge", "craft/" + ResourceLocation.parse(var2.output).getPath());
                  AdvancementHolder var6 = var7.getServer().getAdvancements().get(var8);
                  if (var6 != null) {
                     var1.getAdvancements().award(var6, "crafted");
                  }
               }

               this.status(var1);
            }
         } else {
            this.status(var1);
         }
      }
   }

   protected void saveAdditional(CompoundTag var1, Provider var2) {
      super.saveAdditional(var1, var2);
      var1.putInt("Mana", this.mana);
      var1.putFloat("Vis", this.vis);
      ListTag var3 = new ListTag();

      for (ItemStack var5 : this.inputs) {
         var3.add(var5.save(var2));
      }

      var1.put("Inputs", var3);
   }

   protected void loadAdditional(CompoundTag var1, Provider var2) {
      super.loadAdditional(var1, var2);
      this.mana = Math.clamp((long)var1.getInt("Mana"), 0, 100000);
      this.vis = Math.clamp(var1.getFloat("Vis"), 0.0F, 100.0F);
      if (this.level != null && this.level.isClientSide && this.inputs.size() > 1 && var1.getList("Inputs", 10).isEmpty()) {
         this.finishing = List.copyOf(this.inputs);
         this.finishTime = this.level.getGameTime();
      }

      this.inputs.clear();
      ListTag var3 = var1.getList("Inputs", 10);

      for (int var4 = 0; var4 < var3.size(); var4++) {
         ItemStack var5 = ItemStack.parseOptional(var2, var3.getCompound(var4));
         if (!var5.isEmpty()) {
            this.inputs.add(var5);
         }
      }
   }

   static final class Altar extends Block implements EntityBlock {
      static final VoxelShape SHAPE = Shapes.or(
         box(0.0, 6.0, 0.0, 16.0, 10.5, 16.0),
         new VoxelShape[]{
            box(0.25, 0.0, 0.25, 3.75, 6.0, 3.75),
            box(12.25, 0.0, 0.25, 15.75, 6.0, 3.75),
            box(0.25, 0.0, 12.25, 3.75, 6.0, 15.75),
            box(12.25, 0.0, 12.25, 15.75, 6.0, 15.75)
         }
      );

      Altar(Properties var1) {
         super(var1);
      }

      public BlockEntity newBlockEntity(BlockPos var1, BlockState var2) {
         return new Nexus(var1, var2);
      }

      protected VoxelShape getShape(BlockState var1, BlockGetter var2, BlockPos var3, CollisionContext var4) {
         return SHAPE;
      }

      public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level var1, BlockState var2, BlockEntityType<T> var3) {
         return !var1.isClientSide && var3 == Nexus.TYPE.get() ? (var0, var1x, var2x, var3x) -> {
            if ((var0.getGameTime() + var1x.asLong()) % 20L == 0L && !var0.hasNeighborSignal(var1x)) {
               ((Nexus)var3x).charge((ServerLevel)var0, var1x);
            }

            if (((Nexus)var3x).pendingSync && (var0.getGameTime() + var1x.asLong()) % 10L == 0L) {
               ((Nexus)var3x).inputsChanged();
            }
         } : null;
      }

      protected ItemInteractionResult useItemOn(
         ItemStack var1, BlockState var2, Level var3, BlockPos var4, Player var5, InteractionHand var6, BlockHitResult var7
      ) {
         if (var1.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
         } else {
            if (var5 instanceof ServerPlayer var8 && var3.getBlockEntity(var4) instanceof Nexus var9) {
               var9.insert(var8, var1);
            }

            return ItemInteractionResult.sidedSuccess(var3.isClientSide);
         }
      }

      protected InteractionResult useWithoutItem(BlockState var1, Level var2, BlockPos var3, Player var4, BlockHitResult var5) {
         if (var4 instanceof ServerPlayer var6 && var2.getBlockEntity(var3) instanceof Nexus var7) {
            var7.activate(var6);
         }

         return InteractionResult.sidedSuccess(var2.isClientSide);
      }

      protected void onRemove(BlockState var1, Level var2, BlockPos var3, BlockState var4, boolean var5) {
         if (!var4.is(this) && !var2.isClientSide && var2.getBlockEntity(var3) instanceof Nexus var6) {
            for (ItemStack var8 : var6.inputs) {
               Block.popResource(var2, var3, var8);
            }

            var6.inputs.clear();
         }

         super.onRemove(var1, var2, var3, var4, var5);
      }
   }

   record Rite(String output, int mana, int vis, List<String> items) {
      Rite(String var1, int var2, int var3, String... var4) {
         this(var1, var2, var3, List.of(var4));
      }

      boolean accepts(List<ItemStack> var1) {
         return NoctaliumRules.accepts(this.items, var1.stream().map(var0 -> BuiltInRegistries.ITEM.getKey(var0.getItem()).toString()).toList());
      }
   }
}
