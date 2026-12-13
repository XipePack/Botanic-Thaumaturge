package dev.bt;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.item.component.ItemAttributeModifiers.Builder;
import net.minecraft.world.item.component.Tool.Rule;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.level.BlockEvent.BreakEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;
import velrondevs.botania.api.mana.ManaItemHandler;

final class NoctTools extends Item {
   static final List<String> KINDS = List.of("pickaxe", "shovel", "axe", "sword", "multitool");
   private static final int[] SIZES = new int[]{1, 3, 5, 10};
   private final String kind;
   private final boolean charged;
   private static final String MODE = "bt_mode";
   private static final int BLOCK_COST = 25;
   private static final int HIT_COST = 100;
   private static final Map<ServerPlayer, NoctTools.Job> jobs = new WeakHashMap<>();
   private static final Set<ServerPlayer> running = new HashSet<>();

   static void register() {
      for (String var1 : KINDS) {
         for (boolean var5 : new boolean[]{false, true}) {
            Bridge.ITEMS.register((var5 ? "charged_" : "") + "noctalium_" + var1, () -> new NoctTools(var1, var5));
         }
      }

      NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, NoctTools::breaking);
      NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, NoctTools::attacking);
      NeoForge.EVENT_BUS.addListener(NoctTools::finish);
   }

   private static ItemAttributeModifiers attributes(String var0, boolean var1) {
      int var2 = switch (var0) {
         case "sword", "multitool" -> var1 ? 12 : 20;
         case "axe" -> 11;
         default -> 7;
      };
      Builder var3 = ItemAttributeModifiers.builder()
         .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, var2 - 1, Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
         .add(
            Attributes.ATTACK_SPEED,
            new AttributeModifier(BASE_ATTACK_SPEED_ID, var0.equals("axe") ? -3.0 : -2.4, Operation.ADD_VALUE),
            EquipmentSlotGroup.MAINHAND
         );
      if (var1) {
         var3.add(
            Attributes.ENTITY_INTERACTION_RANGE,
            new AttributeModifier(ResourceLocation.fromNamespaceAndPath("botanic_thaumaturge", "reach"), 2.0, Operation.ADD_VALUE),
            EquipmentSlotGroup.MAINHAND
         );
      }

      return var3.build();
   }

   private static Properties props(String var0, boolean var1) {
      ArrayList var2 = new ArrayList();
      var2.add(Rule.deniesDrops(BlockTags.INCORRECT_FOR_NETHERITE_TOOL));
      boolean var3 = var0.equals("multitool");
      if (var3 || var0.equals("pickaxe")) {
         var2.add(Rule.minesAndDrops(BlockTags.MINEABLE_WITH_PICKAXE, 14.0F));
      }

      if (var3 || var0.equals("shovel")) {
         var2.add(Rule.minesAndDrops(BlockTags.MINEABLE_WITH_SHOVEL, 14.0F));
      }

      if (var3 || var0.equals("axe")) {
         var2.add(Rule.minesAndDrops(BlockTags.MINEABLE_WITH_AXE, 14.0F));
      }

      if (var3 || var0.equals("sword")) {
         var2.add(Rule.minesAndDrops(List.of(Blocks.COBWEB), 15.0F));
      }

      return new Properties()
         .stacksTo(1)
         .rarity(var1 ? Rarity.EPIC : Rarity.RARE)
         .component(DataComponents.UNBREAKABLE, new Unbreakable(true))
         .component(DataComponents.TOOL, new Tool(var2, 1.0F, 0))
         .attributes(attributes(var0, false));
   }

   private NoctTools(String var1, boolean var2) {
      super(props(var1, var2));
      this.kind = var1;
      this.charged = var2;
   }

   private int count() {
      String var1 = this.kind;

      return switch (var1) {
         case "multitool" -> 6;
         case "sword", "axe" -> 2;
         default -> 4;
      };
   }

   private int mode(ItemStack var1) {
      return Math.floorMod(((CustomData)var1.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)).copyTag().getInt("bt_mode"), this.count());
   }

   private boolean reach(int var1) {
      return this.kind.equals("sword") && var1 == 1 || this.kind.equals("multitool") && var1 == 5;
   }

   private boolean fell(int var1) {
      return this.kind.equals("axe") && var1 == 1 || this.kind.equals("multitool") && var1 == 4;
   }

   private Component label(int var1) {
      if (this.reach(var1)) {
         return Component.translatable("bt.mode.reach");
      } else if (this.fell(var1)) {
         return Component.translatable("bt.mode.fell");
      } else if (this.kind.equals("sword")) {
         return Component.translatable("bt.mode.sword");
      } else {
         int var2 = SIZES[var1];
         return Component.translatable("bt.mode.size", new Object[]{var2, var2});
      }
   }

   private void cycle(Player var1, ItemStack var2) {
      if (!var1.level().isClientSide) {
         int var3 = (this.mode(var2) + 1) % this.count();
         CustomData.update(DataComponents.CUSTOM_DATA, var2, var1x -> var1x.putInt("bt_mode", var3));
         if (this.kind.equals("sword") || this.kind.equals("multitool")) {
            var2.set(DataComponents.ATTRIBUTE_MODIFIERS, attributes(this.kind, this.reach(var3)));
         }

         var1.displayClientMessage(this.label(var3), true);
      }
   }

   public InteractionResultHolder<ItemStack> use(Level var1, Player var2, InteractionHand var3) {
      ItemStack var4 = var2.getItemInHand(var3);
      if (!var2.isShiftKeyDown()) {
         return InteractionResultHolder.pass(var4);
      } else {
         this.cycle(var2, var4);
         return InteractionResultHolder.sidedSuccess(var4, var1.isClientSide);
      }
   }

   public InteractionResult useOn(UseOnContext var1) {
      if (var1.getPlayer() != null && var1.getPlayer().isShiftKeyDown()) {
         this.cycle(var1.getPlayer(), var1.getItemInHand());
         return InteractionResult.sidedSuccess(var1.getLevel().isClientSide);
      } else {
         return InteractionResult.PASS;
      }
   }

   public boolean isFoil(ItemStack var1) {
      return this.charged || super.isFoil(var1);
   }

   public void appendHoverText(ItemStack var1, TooltipContext var2, List<Component> var3, TooltipFlag var4) {
      var3.add(this.label(this.mode(var1)));
      var3.add(Component.translatable(this.charged ? "bt.tool.free" : "bt.tool.mana"));
      var3.add(Component.translatable("bt.tool.switch"));
   }

   private boolean pay(ServerPlayer var1, ItemStack var2, int var3) {
      if (!this.charged && !var1.isCreative() && !ManaItemHandler.instance().requestManaExact(var2, var1, var3, true)) {
         var1.displayClientMessage(Component.translatable("bt.tool.empty", new Object[]{var3}), true);
         return false;
      } else {
         return true;
      }
   }

   private static void attacking(AttackEntityEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1 && !var0.isCanceled()) {
         ItemStack var5 = var1.getMainHandItem();
         if (var5.getItem() instanceof NoctTools var3 && !var3.pay(var1, var5, 100)) {
            var0.setCanceled(true);
         }
      }
   }

   private static void breaking(BreakEvent var0) {
      if (!var0.isCanceled() && var0.getPlayer() instanceof ServerPlayer var1) {
         ItemStack var13 = var1.getMainHandItem();
         if (var13.getItem() instanceof NoctTools var3) {
            if (!var3.pay(var1, var13, 25)) {
               var0.setCanceled(true);
            } else if (!running.contains(var1)) {
               int var14 = var3.mode(var13);
               if (var14 != 0 && !var3.reach(var14) && !var1.isShiftKeyDown()) {
                  BlockPos var5 = var0.getPos().immutable();
                  ServerLevel var6 = var1.serverLevel();
                  BlockState var7 = var0.getState();
                  boolean var8 = var3.fell(var14);
                  ArrayDeque var9;
                  if (var8) {
                     if (!var7.is(BlockTags.LOGS) || var7.hasBlockEntity()) {
                        return;
                     }

                     var9 = tree(var6, var5, var7);
                  } else {
                     if (!var13.isCorrectToolForDrops(var7)) {
                        return;
                     }

                     Direction var11 = var1.pick(var1.blockInteractionRange() + 1.0, 1.0F, false) instanceof BlockHitResult var12
                           && var12.getBlockPos().equals(var5)
                        ? var12.getDirection()
                        : Direction.getNearest(var1.getLookAngle().x, var1.getLookAngle().y, var1.getLookAngle().z);
                     var9 = MiningPlane.plane(var5, var11.getAxis(), SIZES[var14]);
                  }

                  if (!var9.isEmpty()) {
                     jobs.put(var1, new NoctTools.Job(var6, var5, var7, var13, var14, var9, var8));
                  }
               }
            }
         }
      }
   }

   private static ArrayDeque<BlockPos> tree(ServerLevel var0, BlockPos var1, BlockState var2) {
      HashSet var3 = new HashSet();
      ArrayDeque var4 = new ArrayDeque();
      ArrayDeque var5 = new ArrayDeque();
      boolean var6 = false;
      var3.add(var1);
      var4.add(var1);

      while (!var4.isEmpty() && var5.size() < 511) {
         BlockPos var7 = (BlockPos)var4.remove();

         for (BlockPos var9 : BlockPos.betweenClosed(var7.offset(-1, -1, -1), var7.offset(1, 1, 1))) {
            if (Math.abs(var9.getX() - var1.getX()) <= 9
               && Math.abs(var9.getZ() - var1.getZ()) <= 9
               && var9.getY() >= var1.getY() - 2
               && var9.getY() <= var1.getY() + 48
               && var0.hasChunkAt(var9)) {
               BlockPos var10 = var9.immutable();
               if (var3.add(var10)) {
                  BlockState var11 = var0.getBlockState(var10);
                  if (var11.is(BlockTags.LEAVES) && !var11.getOptionalValue(BlockStateProperties.PERSISTENT).orElse(false)) {
                     var6 = true;
                  }

                  if (var11.is(var2.getBlock()) && !var11.hasBlockEntity() && var5.size() < 511) {
                     var5.add(var10);
                     var4.add(var10);
                  }
               }
            }
         }
      }

      if (!var6) {
         var5.clear();
      }

      return var5;
   }

   private static void finish(Post var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         NoctTools.Job var11 = jobs.remove(var1);
         if (var11 != null
            && var1.isAlive()
            && !var1.isSpectator()
            && var1.serverLevel() == var11.level
            && var1.getMainHandItem() == var11.tool
            && var11.tool.getItem() instanceof NoctTools var3
            && var3.mode(var11.tool) == var11.mode
            && var1.blockPosition().closerThan(var11.origin, 10.0)
            && !var11.level.getBlockState(var11.origin).is(var11.initial.getBlock())) {
            running.add(var1);

            try {
               int var12 = 100;

               while (!var11.targets.isEmpty() && var12-- > 0) {
                  if (var1.getMainHandItem() != var11.tool) {
                     return;
                  }

                  BlockPos var5 = var11.targets.remove();
                  ServerLevel var6 = var11.level;
                  if (var6.hasChunkAt(var5) && var6.getWorldBorder().isWithinBounds(var5) && var6.mayInteract(var1, var5)) {
                     BlockState var7 = var6.getBlockState(var5);
                     if (!var7.isAir()
                        && !var7.hasBlockEntity()
                        && !(var7.getDestroySpeed(var6, var5) < 0.0F)
                        && var11.tool.isCorrectToolForDrops(var7)
                        && (!var11.tree || var7.is(var11.initial.getBlock()))) {
                        if (!var3.charged && !var1.isCreative() && !ManaItemHandler.instance().requestManaExact(var11.tool, var1, 25, false)) {
                           return;
                        }

                        var1.gameMode.destroyBlock(var5);
                     }
                  }
               }

               if (!var11.targets.isEmpty()) {
                  jobs.put(var1, var11);
               }
            } finally {
               running.remove(var1);
            }
         }
      }
   }

   private record Job(ServerLevel level, BlockPos origin, BlockState initial, ItemStack tool, int mode, ArrayDeque<BlockPos> targets, boolean tree) {
   }
}
