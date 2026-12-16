package dev.bt;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.*;
import java.util.function.Supplier;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.*;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.*;
import velrondevs.botania.api.mana.*;

enum Fauna {
    EATER("mana_eater",40,4,.28,.8f,1f,0x522286,0x53efff),
    ENT("tainted_ent",80,8,.21,1.35f,2.85f,0x503626,0xbc55f4),
    GUARD("astral_guardian",60,5,.29,.85f,2f,0x304592,0xa7fbff),
    FLOWER("blood_maw",30,4,0,.8f,.95f,0x3d722e,0xd02848),
    VOID("void_wanderer",100,7,.29,.8f,2.65f,0x181329,0xab67ed);

    final String id;
    final int hp,damage,shell,spots;
    final double speed;
    final float width,height;
    Supplier<EntityType<WildMob>> type;
    Fauna(String id,int hp,int damage,double speed,float w,float h,int shell,int spots){
        this.id=id;this.hp=hp;this.damage=damage;this.speed=speed;width=w;height=h;this.shell=shell;this.spots=spots;
    }
    static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,Bridge.ID);
    static final DeferredRegister<MobEffect> EFFECTS=DeferredRegister.create(Registries.MOB_EFFECT,Bridge.ID);
    static final Holder<MobEffect> DRAIN=EFFECTS.register("mana_leak",()->new MobEffect(MobEffectCategory.HARMFUL,0x8550bd){
        public boolean shouldApplyEffectTickThisTick(int time,int amp){return time%20==0;}
        @Override public boolean applyEffectTick(net.minecraft.server.level.ServerLevel server,LivingEntity e,int amp){
            if(e instanceof ServerPlayer p && !p.isCreative())
                ManaItemHandler.instance().requestManaExact(new ItemStack(Bridge.ESSENCE.get()),p,15,true);
            return true;
        }
    });
    static boolean isWillow(net.minecraft.world.level.block.state.BlockState s){
        return s.is(Grove.WILLOW.log.get())||s.is(Grove.WILLOW.leaves.get());
    }
    static void register(IEventBus bus){
        for(var f:values()){
            f.type=TYPES.register(f.id,()->EntityType.Builder.<WildMob>of(WildMob::new,MobCategory.MONSTER)
                .sized(f.width,f.height).clientTrackingRange(9).build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE,net.minecraft.resources.Identifier.fromNamespaceAndPath(Bridge.ID,f.id))));
            Bridge.ITEMS.registerItem(f.id+"_spawn_egg",pr->new net.minecraft.world.item.SpawnEggItem(pr.spawnEgg(f.type.get())));
        }
        for(String id:List.of("mana_shard","ether_dust","devourer_core","tainted_wood","astral_feather","astral_essence",
            "blood_petal","predator_seed","void_fabric","noctalium_fragment"))Bridge.ITEMS.registerSimpleItem(id);
        TYPES.register(bus);EFFECTS.register(bus);
        bus.addListener(Fauna::attributes);
        NeoForge.EVENT_BUS.addListener(Fauna::attempt);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST,Fauna::broken);
    }
    static void attributes(EntityAttributeCreationEvent event){
        for(var f:values())event.put(f.type.get(),Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH,f.hp).add(Attributes.MOVEMENT_SPEED,f.speed)
            .add(Attributes.ATTACK_DAMAGE,f.damage).add(Attributes.FOLLOW_RANGE,f==FLOWER?3:24)
            .add(Attributes.FLYING_SPEED,.34).add(Attributes.KNOCKBACK_RESISTANCE,f==FLOWER?1:f==ENT?.65:0).build());
    }
    static void broken(net.neoforged.neoforge.event.level.block.BreakBlockEvent e){
        if(!(e.getPlayer() instanceof ServerPlayer p)||p.isCreative()||p.isSpectator()||!isWillow(e.getState()))return;
        for(var m:p.level().getEntitiesOfClass(WildMob.class,new AABB(e.getPos()).inflate(20)))
            if(m.kind()==GUARD && (m.home==null||m.home.distSqr(e.getPos())<=144))m.setTarget(p);
    }
    static BlockPos pool(ServerLevel l,BlockPos p,int radius,boolean full){
        BlockPos best=null;
        double distance=radius*radius;
        for(int x=(p.getX()-radius)>>4;x<=(p.getX()+radius)>>4;x++)
            for(int z=(p.getZ()-radius)>>4;z<=(p.getZ()+radius)>>4;z++){
                var chunk=l.getChunkSource().getChunkNow(x,z);
                if(chunk==null)continue;
                for(var be:chunk.getBlockEntities().values())if(be instanceof ManaPool tank && !be.isRemoved()){
                    double d=be.getBlockPos().distSqr(p);
                    if(d<=distance && tank.getCurrentMana()>0 && (!full||HabitatRules.full(tank.getCurrentMana(),tank.getMaxMana()))){
                        best=be.getBlockPos();distance=d;
                    }
                }
            }
        return best;
    }
    static BlockPos willow(ServerLevel l,BlockPos p){
        for(var q:BlockPos.betweenClosed(p.offset(-23,-7,-23),p.offset(23,7,23))){
            if(!l.hasChunkAt(q)||!l.getBlockState(q).is(Grove.WILLOW.log.get())||!l.getBlockState(q.above(3)).is(Grove.WILLOW.log.get()))continue;
            for(int h=4;h<=10;h++)if(l.getBlockState(q.above(h)).is(Grove.WILLOW.leaves.get()))return q.immutable();
        }
        return null;
    }
    static void attempt(PlayerTickEvent.Post event){
        if(!(event.getEntity() instanceof ServerPlayer p)||p.isSpectator()||p.isCreative()||!p.isAlive())return;
        var l=p.level();
        if((l.getGameTime()+p.getId())%HabitatRules.PERIOD!=0 || l.getDifficulty()==Difficulty.PEACEFUL
            || !l.getGameRules().get(GameRules.SPAWN_MOBS))return;
        int n=HabitatRules.pick(l.getRandom().nextInt(1000));
        if(n<0)return;
        var f=values()[n];
        var origin=p.blockPosition();
        BlockPos focus=switch(f){
            case EATER -> pool(l,origin,24,true);
            case GUARD -> MagicRules.night(l.getOverworldClockTime())?willow(l,origin):null;
            case ENT -> AuraHelper.getFlux(l,origin)>=50?origin:null;
            case FLOWER -> l.dimension()==Level.OVERWORLD?origin:null;
            case VOID -> l.dimension()==Level.END||l.getBiome(origin).is(Grove.TAINT)||Grove.VOID.tainted(l.getBlockState(origin.below()))?origin:null;
        };
        if(focus==null)return;
        boolean anchored=f==EATER||f==GUARD;
        for(int i=0;i<8;i++){
            double angle=l.getRandom().nextDouble()*2*Math.PI;
            int r=anchored?4+l.getRandom().nextInt(6):18+l.getRandom().nextInt(15);
            var col=focus.offset((int)Math.round(r*Math.cos(angle)),0,(int)Math.round(r*Math.sin(angle)));
            if(!l.hasChunkAt(col))continue;
            for(int dy=5;dy>=-5;dy--){
                var q=col.above(dy);
                var soil=l.getBlockState(q.below());
                if(!soil.isFaceSturdy(l,q.below(),Direction.UP)||!l.isEmptyBlock(q))continue;
                if(f==FLOWER && (!soil.is(net.minecraft.tags.BlockTags.SUBSTRATE_OVERWORLD)||Greenhouse.multiplier(l,q,q)>1))continue;
                if(f==ENT && AuraHelper.getFlux(l,q)<50)continue;
                if(f==VOID && l.dimension()!=Level.END&&!l.getBiome(q).is(Grove.TAINT)&&!Grove.VOID.tainted(soil))continue;
                if(!l.getWorldBorder().isWithinBounds(q)||l.hasNearbyAlivePlayer(q.getX()+.5,q.getY(),q.getZ()+.5,anchored?8:16))continue;
                if(!l.getEntitiesOfClass(WildMob.class,new AABB(q).inflate(HabitatRules.LIMIT)).isEmpty())return;
                var m=f.type.get().create(l,net.minecraft.world.entity.EntitySpawnReason.EVENT);
                if(m==null)return;
                m.snapTo(q.getX()+.5,q.getY(),q.getZ()+.5,l.getRandom().nextFloat()*360,0);
                if(!l.noCollision(m)||l.containsAnyLiquid(m.getBoundingBox())||!m.checkSpawnObstruction(l))continue;
                if(anchored)m.home=focus;
                net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(m,l,l.getCurrentDifficultyAt(q),EntitySpawnReason.NATURAL,null);
                if(m.isSpawnCancelled())return;
                l.addFreshEntity(m);
                return;
            }
        }
    }
}

