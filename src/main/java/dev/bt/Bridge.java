package dev.bt;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.api.infusion.InfusionCraftedEvent;
import com.leclowndu93150.thaumaturge.api.spell.event.SpellCastEvent.Pre;
import com.leclowndu93150.thaumaturge.api.taint.ITaintBlock;
import com.leclowndu93150.thaumaturge.api.wands.WandCap;
import com.leclowndu93150.thaumaturge.api.wands.WandRod;
import com.leclowndu93150.thaumaturge.api.wands.WandVis;
import com.leclowndu93150.thaumaturge.content.essentia.item.ComponentEssentia;
import com.leclowndu93150.thaumaturge.content.item.PhialItem;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.leclowndu93150.thaumaturge.content.wands.WandRodPrimalOnUpdate;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.leclowndu93150.thaumaturge.registry.TTWandParts;
import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Locale;
import java.util.Map.Entry;
import java.util.function.Supplier;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe.Serializer;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredRegister.Blocks;
import net.neoforged.neoforge.registries.DeferredRegister.Items;
import velrondevs.botania.api.mana.ManaItemHandler;
import velrondevs.botania.api.mana.ManaPool;

@Mod("botanic_thaumaturge")
public final class Bridge {
   static final String ID = "botanic_thaumaturge";
   static final Blocks BLOCKS = DeferredRegister.createBlocks("botanic_thaumaturge");
   static final Items ITEMS = DeferredRegister.createItems("botanic_thaumaturge");
   static final DeferredRegister<WandCap> CAPS = DeferredRegister.create(WandCap.REGISTRY_KEY, "botanic_thaumaturge");
   static final DeferredRegister<WandRod> RODS = DeferredRegister.create(WandRod.REGISTRY_KEY, "botanic_thaumaturge");
   static final DeferredRegister<RecipeSerializer<?>> RECIPES = DeferredRegister.create(Registries.RECIPE_SERIALIZER, "botanic_thaumaturge");
   static final Supplier<RecipeSerializer<Bridge.Fusion>> FUSION = RECIPES.register("staff_fusion", Bridge.FusionSerializer::new);
   static final List<String> STAFF_NAMES = List.of("aurite", "thalassite", "confluence");
   static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "botanic_thaumaturge");
   static final DeferredItem<Item> GLOVE = ITEMS.registerSimpleItem("elementium_gauntlet", new Properties().stacksTo(1));
   static final DeferredItem<Item> TERRA_GLOVE = ITEMS.registerSimpleItem("terrasteel_gauntlet", new Properties().stacksTo(1));
   static final DeferredItem<Item> ESSENCE = ITEMS.registerSimpleItem("essentia");
   static final Supplier<Item> COMPASS = ITEMS.register("aura_compass", () -> new Bridge.AuraTool(false));
   static final Supplier<Item> SEED = ITEMS.register("vis_seed", () -> new Bridge.AuraTool(true));

   static ResourceLocation texture(String var0) {
      return ResourceLocation.fromNamespaceAndPath("thaumaturge", "textures/models/wand_" + var0 + ".png");
   }

   public static Object researchArt(String var0, Object var1) {
      if (var0 != null && var0.startsWith("item.botanic_thaumaturge.")) {
         String var2 = var0.substring("item.botanic_thaumaturge.".length());
         if (var2.endsWith("_wand")) {
            for (Grove var6 : Grove.values()) {
               if (var2.equals(var6.id + "_wand")) {
                  return var6.wand();
               }
            }
         } else if (var2.endsWith("_staff")) {
            for (String var8 : STAFF_NAMES) {
               if (var2.equals(var8 + "_staff")) {
                  return staff(var8);
               }
            }
         }

         return var1;
      } else {
         return var1;
      }
   }

   static ItemStack staff(String var0) {
      ItemStack var1 = ItemWand.create(
         (Item)TTItems.WAND.get(),
         (WandCap)TTWandParts.caps().get(ResourceLocation.fromNamespaceAndPath("botanic_thaumaturge", var0)),
         (WandRod)TTWandParts.rods().get(ResourceLocation.fromNamespaceAndPath("botanic_thaumaturge", var0 + "_staff")),
         false
      );
      var1.set(DataComponents.ITEM_NAME, Component.translatable("item.botanic_thaumaturge." + var0 + "_staff"));
      return var1;
   }

   public Bridge(IEventBus var1) {
      Nexus.register(var1);
      Resonator.register();
      Machines.register(var1);
      Relay.register(var1);
      NoctArmor.register(var1);
      Grove.register();
      GlassDoors.register();
      Architecture.register();
      Wildflowers.register(var1);
      ManaBloom.register(var1);
      NoctTools.register();
      Spirits.register(var1);
      Fauna.register(var1);
      Relics.register(var1);
      SpiritBlade.register(var1);

      for (String var3 : List.of("aurite", "thalassite")) {
         ITEMS.registerSimpleItem(var3 + "_ingot");
         ITEMS.registerSimpleItem(var3 + "_nugget");
      }

      for (String var11 : STAFF_NAMES) {
         boolean var4 = var11.equals("aurite");
         boolean var5 = var11.equals("thalassite");
         CAPS.register(var11, () -> new WandCap(var5 ? 0.8F : 0.5F, List.of(), 0.0F, 10, texture(var4 ? "cap_copper" : (var5 ? "cap_silver" : "cap_gold"))));
         RODS.register(
            var11 + "_staff",
            () -> new WandRod(
               var4 ? 250 : 500,
               32,
               texture(var4 ? "rod_blaze" : (var5 ? "rod_ice" : "rod_primal")),
               new WandRodPrimalOnUpdate(),
               true,
               true,
               true,
               ResourceLocation.fromNamespaceAndPath("thaumaturge", "staff_primal")
            )
         );
      }

      CAPS.register(var1);
      RODS.register(var1);
      RECIPES.register(var1);

      for (String var18 : new String[]{"aspectbloom", "taintthistle"}) {
         DeferredBlock var6 = BLOCKS.registerBlock(
            var18, Bridge.Bloom::new, net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.POPPY)
         );
         ITEMS.registerSimpleBlockItem(var6);
      }

      BLOCKS.register(var1);

      for (Fauna var19 : Fauna.values()) {
         ITEMS.registerSimpleItem("portrait_" + var19.id);
      }

      for (Spirits var20 : Spirits.values()) {
         ITEMS.registerSimpleItem("portrait_" + var20.id);
      }

      ITEMS.register(var1);
      TABS.register(
         "main",
         () -> CreativeModeTab.builder()
            .title(Component.translatable("botanic_thaumaturge.category.title"))
            .icon(() -> new ItemStack((ItemLike)Bridge.BuiltIn.BLOOM.get()))
            .displayItems(
               (var0, var1x) -> {
                  ITEMS.getEntries()
                     .stream()
                     .filter(var0x -> !var0x.getId().getPath().startsWith("portrait_"))
                     .forEach(var1xx -> var1x.accept((ItemLike)var1xx.get()));
                  STAFF_NAMES.forEach(var1xx -> var1x.accept(staff(var1xx)));

                  for (Grove var5x : Grove.values()) {
                     var1x.accept(var5x.wand());
                  }
               }
            )
            .build()
      );
      TABS.register(var1);
      NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Bridge::cast);
      NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Bridge::infused);
   }

   private static void infused(InfusionCraftedEvent var0) {
      ServerPlayer var1 = var0.getPlayer();
      if (var1 != null && !var0.getResult().isEmpty()) {
         ResourceLocation var2 = BuiltInRegistries.ITEM.getKey(var0.getResult().getItem());
         String var4 = var2.toString();

         String var3 = switch (var4) {
            case "botanic_thaumaturge:essentia", "botanic_thaumaturge:elementium_gauntlet", "botanic_thaumaturge:terrasteel_gauntlet" -> var2.getPath();
            case "botanic_thaumaturge:aurite_ingot", "botanic_thaumaturge:thalassite_ingot" -> var2.getPath();
            case "thaumaturge:wand_cap_thaumium" -> "mana_cap";
            case "thaumaturge:wand_rod_silverwood" -> "terra_rod";
            default -> null;
         };
         if (var3 != null) {
            AdvancementHolder var6 = var0.getLevel()
               .getServer()
               .getAdvancements()
               .get(ResourceLocation.fromNamespaceAndPath("botanic_thaumaturge", "craft/" + var3));
            if (var6 != null) {
               var1.getAdvancements().award(var6, "crafted");
            }
         }
      }
   }

   private static void cast(Pre var0) {
      if (var0.caster() instanceof ServerPlayer var1 && !var1.isCreative() && !var0.isCanceled() && !(var0.visCost() <= 0.0F)) {
         ItemStack var3 = var1.getOffhandItem();
         if (var3.is((Item)TERRA_GLOVE.get())) {
            if (ManaItemHandler.instance().requestManaExact(var3, var1, 100, true)) {
               var0.setVisCost(var0.visCost() * 0.5F);
            }
         } else {
            if (var3.is((Item)GLOVE.get()) && var1.getRandom().nextBoolean() && ManaItemHandler.instance().requestManaExact(var3, var1, 200, true)) {
               var0.setVisCost(0.0F);
            }
         }
      }
   }

   private static final class AuraTool extends Item {
      private final boolean seed;

      AuraTool(boolean var1) {
         super(new Properties().stacksTo(var1 ? 16 : 1));
         this.seed = var1;
      }

      public InteractionResultHolder<ItemStack> use(Level var1, Player var2, InteractionHand var3) {
         ItemStack var4 = var2.getItemInHand(var3);
         if (var1 instanceof ServerLevel var5) {
            BlockPos var6 = var2.blockPosition();
            if (this.seed) {
               if (!AuraHelper.canAcceptVis(var5, var6, 5.0F)) {
                  var2.displayClientMessage(Component.translatable("bt.aura.full"), true);
                  return InteractionResultHolder.fail(var4);
               }

               if (!var2.isCreative() && !ManaItemHandler.instance().requestManaExact(var4, var2, 500, true)) {
                  var2.displayClientMessage(Component.translatable("bt.aura.mana"), true);
                  return InteractionResultHolder.fail(var4);
               }

               AuraHelper.addVis(var5, var6, 5.0F);
               if (!var2.isCreative()) {
                  var4.shrink(1);
               }

               var2.getCooldowns().addCooldown(this, 20);
               var5.sendParticles(ParticleTypes.END_ROD, var2.getX(), var2.getY() + 1.0, var2.getZ(), 16, 0.5, 0.5, 0.5, 0.03);
            }

            var2.displayClientMessage(
               Component.translatable(
                  "bt.aura.reading",
                  new Object[]{
                     String.format(Locale.ROOT, "%.1f", AuraHelper.getVis(var5, var6)),
                     AuraHelper.getAuraBase(var5, var6),
                     String.format(Locale.ROOT, "%.1f", AuraHelper.getFlux(var5, var6))
                  }
               ),
               true
            );
            return InteractionResultHolder.consume(var4);
         } else {
            return InteractionResultHolder.success(var4);
         }
      }
   }

   public static final class Bloom extends BushBlock {
      static final MapCodec<Bridge.Bloom> CODEC = simpleCodec(Bridge.Bloom::new);

      Bloom(net.minecraft.world.level.block.state.BlockBehaviour.Properties var1) {
         super(var1);
      }

      public void animateTick(BlockState var1, Level var2, BlockPos var3, RandomSource var4) {
         if (var4.nextBoolean()) {
            FlowerDust.idle(var2, var3, var4, this == Bridge.BuiltIn.BLOOM.get() ? 5238783 : 13015039, false);
         }
      }

      protected MapCodec<Bridge.Bloom> codec() {
         return CODEC;
      }

      protected VoxelShape getShape(BlockState var1, BlockGetter var2, BlockPos var3, CollisionContext var4) {
         return box(3.0, 0.0, 3.0, 13.0, 14.0, 13.0);
      }

      protected void onPlace(BlockState var1, Level var2, BlockPos var3, BlockState var4, boolean var5) {
         super.onPlace(var1, var2, var3, var4, var5);
         if (!var2.isClientSide) {
            var2.scheduleTick(var3, this, 20);
         }
      }

      protected void tick(BlockState var1, ServerLevel var2, BlockPos var3, RandomSource var4) {
         var2.scheduleTick(var3, this, 20);
         if (!var2.hasNeighborSignal(var3)) {
            boolean var5 = this == Bridge.BuiltIn.BLOOM.get();

            for (Direction var7 : Plane.HORIZONTAL) {
               BlockPos var8 = var3.relative(var7);
               if (var2.hasChunkAt(var8)
                  && var2.getBlockEntity(var8) instanceof ManaPool var9
                  && (var5 ? this.fuel(var2, var3, var9) : this.cleanse(var2, var3, var9))) {
                  var2.getBlockEntity(var8).setChanged();
                  var2.sendParticles(
                     FlowerDust.dust(var5 ? 5238783 : 13015039, 0.8F), var3.getX() + 0.5, var3.getY() + 0.65, var3.getZ() + 0.5, 1, 0.15, 0.15, 0.15, 0.01
                  );
                  return;
               }
            }
         }
      }

      private boolean cleanse(ServerLevel var1, BlockPos var2, ManaPool var3) {
         if (var3.getCurrentMana() < 500) {
            return false;
         } else {
            if (var3.getCurrentMana() >= 1000) {
               for (BlockPos var5 : BlockPos.withinManhattan(var2, 4, 2, 4)) {
                  if (!(var5.distSqr(var2) > 16.0) && var1.hasChunkAt(var5)) {
                     BlockState var6 = var1.getBlockState(var5);
                     if (var6.getBlock() instanceof ITaintBlock var7 && !var6.hasBlockEntity()) {
                        BlockPos var9 = var5.immutable();
                        var7.decay(var1, var9, var6);
                        if (var1.getBlockState(var9) != var6) {
                           var3.receiveMana(-1000);
                           var1.sendParticles(ParticleTypes.HAPPY_VILLAGER, var9.getX() + 0.5, var9.getY() + 1.1, var9.getZ() + 0.5, 8, 0.25, 0.1, 0.25, 0.03);
                           return true;
                        }
                     }
                  }
               }
            }

            if (AuraHelper.drainFlux(var1, var2, 1.0F, true) < 1.0F) {
               return false;
            } else if (AuraHelper.drainFlux(var1, var2, 1.0F, false) <= 0.0F) {
               return false;
            } else {
               var3.receiveMana(-500);
               return true;
            }
         }
      }

      private boolean fuel(ServerLevel var1, BlockPos var2, ManaPool var3) {
         if (var3.isFull()) {
            return false;
         } else {
            for (ItemEntity var5 : var1.getEntitiesOfClass(ItemEntity.class, new AABB(var2).inflate(0.5))) {
               ItemStack var6 = var5.getItem();
               if (var6.is((Item)Bridge.ESSENCE.get()) && var3.getMaxMana() - var3.getCurrentMana() >= 2000) {
                  if (var6.getCount() == 1) {
                     var5.discard();
                  } else {
                     var5.setItem(var6.copyWithCount(var6.getCount() - 1));
                  }

                  var3.receiveMana(2000);
                  return true;
               }

               if (var6.getItem() instanceof PhialItem) {
                  long var7 = 0L;

                  for (AspectInstance var10 : ComponentEssentia.phial(var6).getAspects().entries()) {
                     String var11 = var10.aspect().unwrapKey().map(var0 -> var0.location().getPath()).orElse("");
                     long var10001 = Math.max(0, var10.amount());

                     var7 += var10001 * switch (var11) {
                        case "ignis" -> 150;
                        case "aer" -> 100;
                        default -> 75;
                     };
                  }

                  if (var7 > 0L && var7 <= var3.getMaxMana() - var3.getCurrentMana()) {
                     ItemStack var14 = new ItemStack(var6.getItem());
                     if (var6.getCount() == 1) {
                        var5.setItem(var14);
                     } else {
                        var5.setItem(var6.copyWithCount(var6.getCount() - 1));
                        Block.popResource(var1, var2, var14);
                     }

                     var3.receiveMana((int)var7);
                     return true;
                  }
               }
            }

            return false;
         }
      }
   }

   private static class BuiltIn {
      static final Supplier<Block> BLOOM = () -> (Block)BuiltInRegistries.BLOCK
         .get(ResourceLocation.fromNamespaceAndPath("botanic_thaumaturge", "aspectbloom"));
   }

   @EventBusSubscriber(
      modid = "botanic_thaumaturge",
      value = {Dist.CLIENT}
   )
   public static final class CompassColors {
      @SubscribeEvent
      public static void register(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item var0) {
         var0.register((var0x, var1) -> var1 == 0 ? -26257 : -1, new ItemLike[]{(ItemLike)Architecture.INGOT.get()});
         var0.register((var0x, var1) -> var1 == 0 ? -36029 : -1, new ItemLike[]{(ItemLike)Architecture.NUGGET.get()});
         var0.register((var0x, var1) -> var1 == 0 ? -8261132 : -1, new ItemLike[]{(ItemLike)Bridge.COMPASS.get()});
      }
   }

   static final class Fusion extends ShapelessRecipe {
      Fusion(ShapelessRecipe var1) {
         super(var1.getGroup(), var1.category(), var1.getResultItem(null), var1.getIngredients());
      }

      public RecipeSerializer<?> getSerializer() {
         return Bridge.FUSION.get();
      }

      public boolean matches(CraftingInput var1, Level var2) {
         if (!super.matches(var1, var2)) {
            return false;
         } else {
            for (int var3 = 0; var3 < var1.size(); var3++) {
               ItemStack var4 = var1.getItem(var3);
               if (var4.getItem() instanceof ItemWand var5 && !var5.socketedFocus(var4).isEmpty()) {
                  return false;
               }
            }

            return true;
         }
      }

      public ItemStack assemble(CraftingInput var1, Provider var2) {
         ItemStack var3 = super.assemble(var1, var2);
         int var4 = WandVisHelper.getMaxVis(var3);
         WandVis var5 = WandVis.EMPTY;

         for (int var6 = 0; var6 < var1.size(); var6++) {
            ItemStack var7 = var1.getItem(var6);
            if (var7.getItem() instanceof ItemWand) {
               for (Entry var9 : WandVisHelper.getAllVis(var7).centivis().entrySet()) {
                  ResourceKey var10 = (ResourceKey)var9.getKey();
                  var5 = var5.with(var10, (int)Math.min((long)var4, (long)var5.amount(var10) + ((Integer)var9.getValue()).intValue()));
               }
            }
         }

         WandVisHelper.setAllVis(var3, var5);
         return var3;
      }
   }

   static final class FusionSerializer implements RecipeSerializer<Bridge.Fusion> {
      private final Serializer base = new Serializer();

      public MapCodec<Bridge.Fusion> codec() {
         return this.base.codec().xmap(Bridge.Fusion::new, var0 -> var0);
      }

      public StreamCodec<RegistryFriendlyByteBuf, Bridge.Fusion> streamCodec() {
         return this.base.streamCodec().map(Bridge.Fusion::new, var0 -> var0);
      }
   }
}
