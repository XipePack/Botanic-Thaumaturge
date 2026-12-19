package dev.bt;

import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.api.infusion.InfusionCraftedEvent;
import com.leclowndu93150.thaumaturge.api.wands.*;
import com.leclowndu93150.thaumaturge.content.wands.*;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.*;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import com.leclowndu93150.thaumaturge.api.taint.ITaintBlock;
import com.leclowndu93150.thaumaturge.api.spell.event.SpellCastEvent;
import com.leclowndu93150.thaumaturge.content.essentia.item.ComponentEssentia;
import com.leclowndu93150.thaumaturge.content.item.PhialItem;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredRegister;
import velrondevs.botania.api.mana.*;

@Mod(Bridge.ID)
public final class Bridge {
    @net.neoforged.fml.common.EventBusSubscriber(modid = Bridge.ID,
        value = net.neoforged.api.distmarker.Dist.CLIENT)
    public static final class CompassColors {
        @SubscribeEvent
        public static void register(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item event) {
            event.register((stack, index) -> index == 0 ? 0xFFFF996F : -1, Architecture.INGOT.get());
            event.register((stack, index) -> index == 0 ? 0xFFFF7343 : -1, Architecture.NUGGET.get());
            event.register((stack, index) -> index == 0 ? 0xFF81F1F4 : -1, COMPASS.get());
        }
    }
    static final String ID = "botanic_thaumaturge";
    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    static final DeferredRegister<WandCap> CAPS = DeferredRegister.create(WandCap.REGISTRY_KEY, ID);
    static final DeferredRegister<WandRod> RODS = DeferredRegister.create(WandRod.REGISTRY_KEY, ID);
    static final DeferredRegister<RecipeSerializer<?>> RECIPES = DeferredRegister.create(Registries.RECIPE_SERIALIZER, ID);
    static final java.util.function.Supplier<RecipeSerializer<Fusion>> FUSION =
        RECIPES.register("staff_fusion", FusionSerializer::new);
    static final List<String> STAFF_NAMES = List.of("aurite","thalassite","confluence");
    static ResourceLocation texture(String part) {
        return ResourceLocation.fromNamespaceAndPath("thaumaturge","textures/models/wand_"+part+".png");
    }
    // Research icons need the same cap and rod components as the playable items.
    public static Object researchArt(String key, Object fallback) {
        if (key == null || !key.startsWith("item.botanic_thaumaturge.")) return fallback;
        String id = key.substring("item.botanic_thaumaturge.".length());
        if (id.endsWith("_wand")) {
            for (var tree : Grove.values()) if (id.equals(tree.id+"_wand")) return tree.wand();
        } else if (id.endsWith("_staff")) {
            for (String material : STAFF_NAMES) if (id.equals(material+"_staff")) return staff(material);
        }
        return fallback;
    }
    static ItemStack staff(String name) {
        var stack = ItemWand.create(TTItems.WAND.get(),
            com.leclowndu93150.thaumaturge.registry.TTWandParts.caps().get(ResourceLocation.fromNamespaceAndPath(ID,name)),
            com.leclowndu93150.thaumaturge.registry.TTWandParts.rods().get(ResourceLocation.fromNamespaceAndPath(ID,name+"_staff")),false);
        stack.set(net.minecraft.core.component.DataComponents.ITEM_NAME,
            Component.translatable("item." + ID + "." + name + "_staff"));
        return stack;
    }
    static final DeferredRegister<CreativeModeTab> TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
    static final net.neoforged.neoforge.registries.DeferredItem<Item> GLOVE =
        ITEMS.registerSimpleItem("elementium_gauntlet", new Item.Properties().stacksTo(1));
    static final net.neoforged.neoforge.registries.DeferredItem<Item> TERRA_GLOVE =
        ITEMS.registerSimpleItem("terrasteel_gauntlet", new Item.Properties().stacksTo(1));

    static final net.neoforged.neoforge.registries.DeferredItem<Item> ESSENCE =
        ITEMS.registerSimpleItem("essentia");
    static final java.util.function.Supplier<Item> COMPASS =
        ITEMS.register("aura_compass", () -> new AuraTool(false));
    static final java.util.function.Supplier<Item> SEED =
        ITEMS.register("vis_seed", () -> new AuraTool(true));

    public Bridge(IEventBus bus) {
        Meteor.register(bus);
        Nexus.register(bus);
        Resonator.register();
        Machines.register(bus);
        Relay.register(bus);
        NoctArmor.register(bus);
        Grove.register();
        GlassDoors.register();
        Architecture.register();
        Wildflowers.register(bus);
        ManaBloom.register(bus);
        NoctTools.register();
        Spirits.register(bus);
        Fauna.register(bus);
        Relics.register(bus);
        SpiritBlade.register(bus);
        for (String material : List.of("aurite","thalassite")) {
            ITEMS.registerSimpleItem(material+"_ingot");
            ITEMS.registerSimpleItem(material+"_nugget");
        }
        for (String name : STAFF_NAMES) {
            boolean pink = name.equals("aurite"), teal = name.equals("thalassite");
            CAPS.register(name, () -> new WandCap(teal ? .8f : .5f, List.of(), 0f, 10,
                texture(pink ? "cap_copper" : teal ? "cap_silver" : "cap_gold")));
            RODS.register(name+"_staff", () -> new WandRod(pink ? 250 : 500, 32,
                texture(pink ? "rod_blaze" : teal ? "rod_ice" : "rod_primal"),
                new WandRodPrimalOnUpdate(), true, true, true,
                ResourceLocation.fromNamespaceAndPath("thaumaturge","staff_primal")));
        }
        CAPS.register(bus);
        RODS.register(bus);
        RECIPES.register(bus);
        for (String id : new String[]{"aspectbloom","taintthistle"}) {
            var block = BLOCKS.registerBlock(id, Bloom::new, Block.Properties.ofFullCopy(Blocks.POPPY));
            ITEMS.registerSimpleBlockItem(block);
        }
        BLOCKS.register(bus);
        // Plain item icons are understood by both book renderers, including spotlight pages.
        for(var mob:Fauna.values())ITEMS.registerSimpleItem("portrait_"+mob.id);
        for(var mob:Spirits.values())ITEMS.registerSimpleItem("portrait_"+mob.id);
        ITEMS.register(bus);
        TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("botanic_thaumaturge.category.title"))
            .icon(() -> new ItemStack(BuiltIn.BLOOM.get()))
            .displayItems((params, output) -> {
                ITEMS.getEntries().stream().filter(item -> !item.getId().getPath().startsWith("portrait_")).forEach(item -> output.accept(item.get()));
                STAFF_NAMES.forEach(name -> output.accept(staff(name)));
                for(var tree:Grove.values()) output.accept(tree.wand());
            })
            .build());
        TABS.register(bus);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Bridge::cast);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Bridge::infused);
    }

    // Keep the native wand stack so socketing, rendering and vis storage stay in Thaumaturge.
    static final class Fusion extends ShapelessRecipe {
        Fusion(ShapelessRecipe base) {
            super(base.getGroup(), base.category(), base.getResultItem(null), base.getIngredients());
        }
        @Override public RecipeSerializer<?> getSerializer() { return FUSION.get(); }
        @Override public boolean matches(CraftingInput input, Level level) {
            if (!super.matches(input,level)) return false;
            for (int i=0;i<input.size();i++) {
                ItemStack stack = input.getItem(i);
                if (stack.getItem() instanceof ItemWand wand && !wand.socketedFocus(stack).isEmpty()) return false;
            }
            return true;
        }
        @Override public ItemStack assemble(CraftingInput input, HolderLookup.Provider access) {
            ItemStack result = super.assemble(input,access);
            int limit = WandVisHelper.getMaxVis(result);
            WandVis total = WandVis.EMPTY;
            for (int i=0;i<input.size();i++) {
                ItemStack stack = input.getItem(i);
                if (!(stack.getItem() instanceof ItemWand)) continue;
                for (var entry : WandVisHelper.getAllVis(stack).centivis().entrySet()) {
                    var key = entry.getKey();
                    total = total.with(key,(int)Math.min(limit,(long)total.amount(key)+entry.getValue()));
                }
            }
            WandVisHelper.setAllVis(result,total);
            return result;
        }
    }
    static final class FusionSerializer implements RecipeSerializer<Fusion> {
        private final ShapelessRecipe.Serializer base = new ShapelessRecipe.Serializer();
        public MapCodec<Fusion> codec() { return base.codec().xmap(Fusion::new, value -> value); }
        public StreamCodec<RegistryFriendlyByteBuf,Fusion> streamCodec() {
            return base.streamCodec().map(Fusion::new, value -> value);
        }
    }

    private static void infused(InfusionCraftedEvent event) {
        ServerPlayer player = event.getPlayer();
        if (player == null || event.getResult().isEmpty()) return;
        var result = BuiltInRegistries.ITEM.getKey(event.getResult().getItem());
        String path = switch (result.toString()) {
            case ID + ":essentia", ID + ":elementium_gauntlet", ID + ":terrasteel_gauntlet" -> result.getPath();
            case ID + ":aurite_ingot", ID + ":thalassite_ingot" -> result.getPath();
            case "thaumaturge:wand_cap_thaumium" -> "mana_cap";
            case "thaumaturge:wand_rod_silverwood" -> "terra_rod";
            default -> null;
        };
        if (path == null) return;
        var advancement = event.getLevel().getServer().getAdvancements().get(
            ResourceLocation.fromNamespaceAndPath(ID,"craft/" + path));
        if (advancement != null) player.getAdvancements().award(advancement,"crafted");
    }

    private static final class AuraTool extends Item {
        private final boolean seed;
        AuraTool(boolean seed) {
            super(new Item.Properties().stacksTo(seed ? 16 : 1));
            this.seed = seed;
        }
        @Override public InteractionResultHolder<ItemStack> use(Level level, Player user, InteractionHand hand) {
            var stack = user.getItemInHand(hand);
            if (!(level instanceof ServerLevel world)) return InteractionResultHolder.success(stack);
            var pos = user.blockPosition();
            if (seed) {
                if (!AuraHelper.canAcceptVis(world,pos,5)) {
                    user.displayClientMessage(Component.translatable("bt.aura.full"),true);
                    return InteractionResultHolder.fail(stack);
                }
                if (!user.isCreative() && !ManaItemHandler.instance().requestManaExact(stack,user,500,true)) {
                    user.displayClientMessage(Component.translatable("bt.aura.mana"),true);
                    return InteractionResultHolder.fail(stack);
                }
                AuraHelper.addVis(world,pos,5);
                if (!user.isCreative()) stack.shrink(1);
                user.getCooldowns().addCooldown(this,20);
                world.sendParticles(ParticleTypes.END_ROD,user.getX(),user.getY()+1,user.getZ(),16,.5,.5,.5,.03);
            }
            user.displayClientMessage(Component.translatable("bt.aura.reading",
                String.format(java.util.Locale.ROOT,"%.1f",AuraHelper.getVis(world,pos)),
                AuraHelper.getAuraBase(world,pos),
                String.format(java.util.Locale.ROOT,"%.1f",AuraHelper.getFlux(world,pos))),true);
            return InteractionResultHolder.consume(stack);
        }
    }

    private static void cast(SpellCastEvent.Pre event) {
        if (!(event.caster() instanceof ServerPlayer player) || player.isCreative()
                || event.isCanceled() || event.visCost() <= 0) return;
        var glove = player.getOffhandItem();
        if (glove.is(TERRA_GLOVE.get())) {
            if (ManaItemHandler.instance().requestManaExact(glove, player, 100, true))
                event.setVisCost(event.visCost() * 0.5f);
            return;
        }
        if (glove.is(GLOVE.get()) && player.getRandom().nextBoolean()
                && ManaItemHandler.instance().requestManaExact(glove, player, 200, true))
            event.setVisCost(0);
    }

    public static final class Bloom extends BushBlock {
        static final MapCodec<Bloom> CODEC = simpleCodec(Bloom::new);
        Bloom(Properties props) { super(props); }
        @Override public void animateTick(BlockState s,Level l,BlockPos p,RandomSource random) {
            if(random.nextBoolean()) FlowerDust.idle(l,p,random,this==BuiltIn.BLOOM.get()?0x4fefff:0xc697ff,false);
        }
        protected MapCodec<Bloom> codec() { return CODEC; }
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return box(3,0,3,13,14,13);
        }
        protected void onPlace(BlockState s, Level l, BlockPos p, BlockState old, boolean moved) {
            super.onPlace(s,l,p,old,moved);
            if (!l.isClientSide) l.scheduleTick(p,this,20);
        }
        protected void tick(BlockState s, ServerLevel l, BlockPos p, RandomSource random) {
            l.scheduleTick(p,this,20);
            if (l.hasNeighborSignal(p)) return;
            boolean generate = this == BuiltIn.BLOOM.get();
            if(generate && Math.floorMod(l.getGameTime()/20 + p.asLong(),60)==0)
                Seasons.special(l,p,"taintthistle",ManaBloom.Kind.DEVOUR,30);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos q = p.relative(d);
                if (!l.hasChunkAt(q) || !(l.getBlockEntity(q) instanceof ManaPool pool)) continue;
                if (generate ? fuel(l,p,pool) : cleanse(l,p,pool)) {
                    l.getBlockEntity(q).setChanged();
                    l.sendParticles(FlowerDust.dust(generate?0x4fefff:0xc697ff,.8f),
                        p.getX()+.5,p.getY()+.65,p.getZ()+.5,1,.15,.15,.15,.01);
                    return;
                }
            }
        }
        private boolean cleanse(ServerLevel l, BlockPos p, ManaPool pool) {
            if (pool.getCurrentMana()<500) return false;
            if (pool.getCurrentMana() >= 1000) {
                for (BlockPos cursor : BlockPos.withinManhattan(p,4,2,4)) {
                    if (cursor.distSqr(p)>16 || !l.hasChunkAt(cursor)) continue;
                    var state = l.getBlockState(cursor);
                    if (!(state.getBlock() instanceof ITaintBlock taint) || state.hasBlockEntity()) continue;
                    var target = cursor.immutable();
                    taint.decay(l,target,state);
                    if (l.getBlockState(target) == state) continue;
                    pool.receiveMana(-1000);
                    l.sendParticles(ParticleTypes.HAPPY_VILLAGER, target.getX()+.5,
                        target.getY()+1.1,target.getZ()+.5,8,.25,.1,.25,.03);
                    return true;
                }
            }
            if (AuraHelper.drainFlux(l,p,1,true)<1) return false;
            if (AuraHelper.drainFlux(l,p,1,false)<=0) return false;
            pool.receiveMana(-500);
            return true;
        }
        private boolean fuel(ServerLevel l, BlockPos p, ManaPool pool) {
            if (pool.isFull()) return false;
            for (var entity : l.getEntitiesOfClass(ItemEntity.class,new AABB(p).inflate(.5))) {
                var stack = entity.getItem();
                if (stack.is(ESSENCE.get()) && pool.getMaxMana()-pool.getCurrentMana()>=2000) {
                    if (stack.getCount()==1) entity.discard();
                    else entity.setItem(stack.copyWithCount(stack.getCount()-1));
                    pool.receiveMana(2000);
                    return true;
                }
                if (!(stack.getItem() instanceof PhialItem)) continue;
                long mana = 0;
                for (var entry : ComponentEssentia.phial(stack).getAspects().entries()) {
                    String key = entry.aspect().unwrapKey().map(k -> k.location().getPath()).orElse("");
                    mana += (long)Math.max(0,entry.amount()) * switch(key) {
                        case "ignis" -> 150;
                        case "aer" -> 100;
                        default -> 75;
                    };
                }
                if (mana<=0 || mana>pool.getMaxMana()-pool.getCurrentMana()) continue;
                var empty = new ItemStack(stack.getItem());
                if (stack.getCount()==1) entity.setItem(empty);
                else {
                    entity.setItem(stack.copyWithCount(stack.getCount()-1));
                    Block.popResource(l,p,empty);
                }
                pool.receiveMana((int)mana);
                return true;
            }
            return false;
        }
    }
    private static class BuiltIn {
        static final java.util.function.Supplier<Block> BLOOM = () ->
            net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(ID,"aspectbloom"));
    }
}










