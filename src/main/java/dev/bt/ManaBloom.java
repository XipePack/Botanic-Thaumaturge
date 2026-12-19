package dev.bt;

import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;

import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import velrondevs.botania.api.mana.*;

final class ManaBloom extends BlockEntity {
    enum Kind { BLOOD, XP, BOTH, VIS, ESSENTIA, FLUX, CHRONO, MOON, VOID, REVIVAL, STAR, SNOW, ICE, PURE, RED, LILY, HEART, ECLIPSE, ROSE, ANCIENT, PREDATOR, SCARLET, WINTER, DEVOUR, ORCHID, ETERNAL, OBLIVION;
        boolean magic() { return this!=BLOOD && this!=XP && this!=BOTH; }
    }
    static final List<DeferredBlock<Plant>> plants = new ArrayList<>();
    static final DeferredRegister<BlockEntityType<?>> TYPES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,Bridge.ID);
    static final Supplier<BlockEntityType<ManaBloom>> TYPE = TYPES.register("mana_bloom",
        () -> BlockEntityType.Builder.of(ManaBloom::new,plants.stream().map(b -> b.get()).toArray(Block[]::new)).build(null));

    static void register(IEventBus bus) {
        for (var kind : Kind.values()) for (boolean large : new boolean[]{false,true}) {
            if(kind.magic() && large) continue;
            String name = (large ? "greater_" : "") + switch(kind) {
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
                case ICE -> "moonfrost";
                case PURE -> "aura_purifier";
                case RED -> "crimson_lotus";
                case LILY -> "chrono_lily";
                case HEART -> "life_heart";
                case ECLIPSE -> "eclipse";
                case ROSE -> "alchemy_rose";
                case ANCIENT -> "ancient_starbloom";
                case PREDATOR -> "predatory_lily";
                case SCARLET -> "blood_moon";
                case WINTER -> "winter_soul";
                case DEVOUR -> "blight_devourer";
                case ORCHID -> "void_orchid";
                case ETERNAL -> "eternal_chronobloom";
                case OBLIVION -> "oblivion_bloom";
                case SNOW -> "frostbell";
            };
            var props = Block.Properties.ofFullCopy(Blocks.POPPY).offsetType(net.minecraft.world.level.block.state.BlockBehaviour.OffsetType.NONE)
                .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK).lightLevel(s -> large ? 8 : 4);
            if (kind == Kind.BLOOD || kind == Kind.XP) props.noLootTable();
            var block = Bridge.BLOCKS.registerBlock(name,p -> new Plant(p,kind,large),props);
            plants.add(block);
            Bridge.ITEMS.registerSimpleBlockItem(block);
        }
        TYPES.register(bus);
        MagicFlowers.register();
        Eternity.register();
    }

    static final class Plant extends Block implements EntityBlock {
        final Kind kind;
        final boolean large;
        Plant(Properties p, Kind kind, boolean large) {
            super(p);
            this.kind=kind;
            this.large=large;
        }
        @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) {return new ManaBloom(pos,state);}
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c) {
            return box(2,0,2,14,16,14);
        }
        @Override protected boolean canSurvive(BlockState s,LevelReader l,BlockPos p) {
            var ground=l.getBlockState(p.below());
            if((kind==Kind.SNOW || kind==Kind.WINTER) && (ground.is(Blocks.SNOW_BLOCK) || ground.is(Blocks.PACKED_ICE)
                || ground.is(Blocks.ICE) || ground.is(Blocks.BLUE_ICE))) return true;
            return kind==Kind.BOTH ? !ground.isAir() && !(ground.getBlock() instanceof LiquidBlock)
                : ground.is(net.minecraft.tags.BlockTags.DIRT) || ground.is(Blocks.FARMLAND);
        }
        @Override protected BlockState updateShape(BlockState s,Direction side,BlockState neighbor,LevelAccessor l,BlockPos p,BlockPos q) {
            return side==Direction.DOWN && !s.canSurvive(l,p) ? Blocks.AIR.defaultBlockState() : s;
        }
        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> type) {
            if(type!=TYPE.get()) return null;
            if(l.isClientSide) return (level,pos,state,be) -> {
                long t=level.getGameTime()+net.minecraft.util.Mth.getSeed(pos);
                if(t%16==0) FlowerDust.idle(level,pos,level.random,FlowerDust.palette(kind,(t&16)!=0),large);
            };
            return (level,pos,state,be) -> ((ManaBloom)be).tick((ServerLevel)level,pos,this);
        }
    }

    long lastBoost=-100, born=-1;
    int mana,moonlight,xpReserve;
    long infectedUntil, balanceUntil;

    ManaBloom(BlockPos p,BlockState s) {super(TYPE.get(),p,s);}
    @Override protected void saveAdditional(CompoundTag t,HolderLookup.Provider a) {
        super.saveAdditional(t,a);
        t.putInt("Moonlight",moonlight);
        t.putInt("Reserve",xpReserve);
        t.putLong("Born",born);
        t.putInt("Mana",mana);
        t.putLong("InfectedUntil",infectedUntil);

    }
    @Override protected void loadAdditional(CompoundTag t,HolderLookup.Provider a) {
        super.loadAdditional(t,a);
        moonlight=t.getInt("Moonlight");
        xpReserve=t.getInt("Reserve");
        born=t.contains("Born") ? t.getLong("Born") : -1;
        infectedUntil=t.getLong("InfectedUntil");
        mana=Math.clamp(t.getInt("Mana"),0,BloomRules.CAPACITY);


    }

    void tick(ServerLevel l,BlockPos p,Plant plant) {
        long now=l.getGameTime();
        if(born<0) {born=now;setChanged();}
        long age=now-born;
        if(plant.kind==Kind.ORCHID && age%2==0 && !l.hasNeighborSignal(p)) Seasons.shield(this,l,p);
        if(plant.kind==Kind.BOTH && age>0 && age%1200==0 && !l.hasNeighborSignal(p))
            Seasons.special(l,p,"ancient_lotus",Kind.ORCHID,20);
        if(age>0 && age%1200==0 && !l.hasNeighborSignal(p)) Spirits.garden(l,p);
        if(age>0 && age%1200==0 && !l.hasNeighborSignal(p))Hybrids.cross(this,l,p,plant);
        if(plant.kind.magic()) {
            if(age>0 && age%20==0 && !l.hasNeighborSignal(p))
                MagicFlowers.tick(this,l,p,plant.kind,age);
            if(age%40==10 && !l.hasNeighborSignal(p))SkyFlowers.extra(this,l,p,plant.kind,age);
            return;
        }
        if(plant.kind!=Kind.BOTH && BloomRules.breedingTime(age,now<balanceUntil)) breed(l,p,plant);
        if(plant.kind!=Kind.BOTH && age>=BloomRules.LIFE) {
            l.removeBlock(p,false);
            return;
        }
        if(age==0 || age%20!=0 || l.hasNeighborSignal(p)) return;
        if(mana==BloomRules.CAPACITY) transfer(l,p);
        generate(l,p,plant);
        if(mana>0) transfer(l,p);
    }

    void transfer(ServerLevel l,BlockPos p) {
        // Manhattan order keeps adjacent receivers first. Never load a chunk to send mana.
        for(var q:BlockPos.withinManhattan(p,3,3,3)) {
            if(p.distManhattan(q)>3) break;
            if(!l.hasChunkAt(q) || !l.getBlockState(q).hasBlockEntity()) continue;
            var be=l.getBlockEntity(q);
            int max;
            if(be instanceof ManaPool pool) max=pool.getMaxMana();
            else if(be instanceof ManaSpreader spreader) max=spreader.getMaxMana();
            else if(be instanceof Relay relay) max=relay.capacity();
            else continue;
            var receiver=(ManaReceiver)be;
            if(receiver.isFull()) continue;
            int before=receiver.getCurrentMana();
            int amount=Math.min(mana,max-before);
            if(amount<=0) continue;
            receiver.receiveMana(amount);
            int accepted=Math.clamp(receiver.getCurrentMana()-before,0,amount);
            if(accepted==0) continue;
            mana-=accepted;
            be.setChanged();
            setChanged();
            if(mana==0) break;
        }
    }
    // The younger parent owns each roll. Blood wins ties on simultaneous planting.
    void breed(ServerLevel l,BlockPos p,Plant plant) {
        for(var d:Direction.Plane.HORIZONTAL) {
            var q=p.relative(d);
            if(!l.hasChunkAt(q)) continue;
            if(l.getBlockState(q).getBlock() instanceof Plant other && !other.kind.magic() && other.kind!=Kind.BOTH
                && other.kind!=plant.kind && other.large==plant.large
                && l.getBlockEntity(q) instanceof ManaBloom mate
                && BloomRules.ownsRoll(born,mate.born,l.getGameTime(),plant.kind==Kind.BLOOD)
                && Greenhouse.roll(l,p,q,50))
                sprout(l,plant.kind==Kind.BLOOD?p:q,plant.large);
        }
    }
    void sprout(ServerLevel l,BlockPos p,boolean large) {
        var state=plants.get(large?5:4).get().defaultBlockState();
        List<BlockPos> choices=new ArrayList<>();
        for(var q:BlockPos.betweenClosed(p.offset(-1,0,-1),p.offset(1,0,1)))
            if(l.hasChunkAt(q) && l.isEmptyBlock(q) && state.canSurvive(l,q)) choices.add(q.immutable());
        if(!choices.isEmpty()) {
            var q=choices.get(l.random.nextInt(choices.size()));
            l.setBlockAndUpdate(q,state);
            l.sendParticles(ParticleTypes.HAPPY_VILLAGER,q.getX()+.5,q.getY()+.6,q.getZ()+.5,15,.3,.3,.3,0);
        }
    }

    void generate(ServerLevel l,BlockPos p,Plant plant) {
        boolean large=plant.large;
        double r=large?5:2.5;
        double x=p.getX()+.5,z=p.getZ()+.5;
        var area=new AABB(x-r,p.getY()-2,z-r,x+r,p.getY()+3,z+r);
        int multiplier=BloomRules.multiplier(large,plant.kind==Kind.BOTH);
        int initial=mana;
        // Players and armor stands are not subclasses of Mob.
        if(plant.kind!=Kind.XP) {
            for(var e:l.getEntitiesOfClass(Mob.class,area)) {
                if(mana>=BloomRules.CAPACITY) break;
                if(!e.isAlive() || e.isSpectator() || !area.contains(e.position())) continue;
                float hp=e.getHealth();
                if(e.hurt(l.damageSources().magic(),large?3:2) && e.getHealth()<hp)
                    mana=Math.min(BloomRules.CAPACITY,mana+100*multiplier);
            }
        }
        if(plant.kind!=Kind.BLOOD) {
            for(var orb:l.getEntitiesOfClass(ExperienceOrb.class,area)) {
                if(mana>=BloomRules.CAPACITY) break;
                if(!orb.isAlive() || !area.contains(orb.position())) continue;
                var tag=orb.saveWithoutId(new CompoundTag());
                int count=Math.max(1,tag.getInt("Count"));
                long value=(long)orb.getValue()*50*multiplier;
                if(value<=0) continue;
                int take=BloomRules.orbs(mana,count,value);
                if(take==0) continue;
                if(take==count) orb.discard();
                else {tag.putInt("Count",count-take);orb.load(tag);}
                mana+=(int)(take*value);
            }
        }
        if(mana>initial) {
            setChanged();
            FlowerDust.active(l,p);
        }
    }
}


