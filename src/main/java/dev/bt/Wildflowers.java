package dev.bt;

import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

final class Wildflowers {
    static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, Bridge.ID);
    static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, Bridge.ID);
    static final Holder<MobEffect> SAFE = EFFECTS.register("soft_landing",
        () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x54dfc2) {});
    static final Supplier<Item> PEARL = Bridge.ITEMS.registerItem("ancient_ender_pearl",
        pr -> new EnderpearlItem(pr.stacksTo(16).rarity(Rarity.RARE)) {
            public boolean isFoil(ItemStack stack) { return true; }
        });

    static void register(IEventBus bus) {
        int i = 0;
        for (String id : "diamond_reed emerald_lily gilded_bell bullion_rose blaze_star rift_bell watcher_iris ancient_lotus".split(" ")) {
            int region = i < 2 ? 0 : i < 5 ? 1 : 2;
            i++;
            var flower = Bridge.BLOCKS.registerBlock(id, p -> new FlowerBlock(MobEffects.SPEED, 1, p) {
                @Override protected boolean mayPlaceOn(BlockState s, BlockGetter level, BlockPos pos) {
                    return switch(region) {
                        case 1 -> s.is(Blocks.NETHERRACK) || s.is(Blocks.CRIMSON_NYLIUM) || s.is(Blocks.WARPED_NYLIUM) || s.is(Blocks.SOUL_SOIL);
                        case 2 -> s.is(Blocks.END_STONE);
                        default -> super.mayPlaceOn(s, level, pos) || s.is(Blocks.SAND) || s.is(Blocks.GRAVEL) || s.is(Blocks.CLAY);
                    };
                }
            }, ()->Block.Properties.ofFullCopy(Blocks.POPPY));
            Bridge.ITEMS.registerSimpleBlockItem(flower);
            FEATURES.register(id, () -> new Patch(flower, region));
        }
        FEATURES.register(bus);
        EFFECTS.register(bus);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Wildflowers::teleport);
        NeoForge.EVENT_BUS.addListener(Wildflowers::fall);
    }

    static void teleport(EntityTeleportEvent.EnderPearl e) {
        if (e.getPearlEntity().getItem().is(PEARL.get())) {
            e.setAttackDamage(0);
            e.getPlayer().addEffect(new MobEffectInstance(SAFE, 100));
        }
    }

    static void fall(LivingFallEvent e) {
        if (e.getEntity().hasEffect(SAFE)) e.setCanceled(true);
    }

    static final class Patch extends Feature<NoneFeatureConfiguration> {
        final Supplier<? extends Block> flower;
        final int region;
        Patch(Supplier<? extends Block> flower, int region) {
            super(NoneFeatureConfiguration.CODEC);
            this.flower = flower;
            this.region = region;
        }
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
            var level = ctx.level();
            var random = ctx.random();
            var state = flower.get().defaultBlockState();
            for (int n=0; n<16; n++) {
                var column = ctx.origin().offset(random.nextInt(16), 0, random.nextInt(16));
                if (region == 1) {
                    int start = random.nextInt(116);
                    for (int j=0; j<116; j++) {
                        var pos = column.atY(6 + (start+j)%116);
                        if (level.isEmptyBlock(pos) && state.canSurvive(level,pos))
                            return level.setBlock(pos,state,2);
                    }
                } else {
                    var pos = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG, column);
                    if (pos.getY() <= level.getMinY() || !level.isEmptyBlock(pos) || !state.canSurvive(level,pos)) continue;
                    if (region == 0 && Direction.Plane.HORIZONTAL.stream().noneMatch(d ->
                        level.getFluidState(pos.below().relative(d)).is(FluidTags.WATER))) continue;
                    return level.setBlock(pos,state,2);
                }
            }
            return false;
        }
    }
}

