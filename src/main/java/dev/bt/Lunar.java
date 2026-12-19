package dev.bt;
import net.minecraft.core.*;import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.*;

final class Lunar {
    static final DeferredBlock<Block> BLOCK=Bridge.BLOCKS.register("resonance_block",()->new Block(Block.Properties.ofFullCopy(Blocks.AMETHYST_BLOCK).setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK,Meteor.id("resonance_block"))).strength(3).lightLevel(s->9)));
    static final DeferredHolder<EntityType<?>,EntityType<Guardian>> BOSS=Herald.TYPES.register("lunar_guardian",()->
        EntityType.Builder.of(Guardian::new,MobCategory.MONSTER).sized(2.4f,3.4f).fireImmune().clientTrackingRange(12).updateInterval(2).build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE,net.minecraft.resources.Identifier.parse(Bridge.ID+":lunar_guardian"))));
    static final DeferredHolder<EntityType<?>,EntityType<LunarShot>> SHOT=Herald.TYPES.register("lunar_shot",()->
        EntityType.Builder.<LunarShot>of(LunarShot::new,MobCategory.MISC).sized(.35f,.35f).clientTrackingRange(8).updateInterval(1).build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE,net.minecraft.resources.Identifier.parse(Bridge.ID+":lunar_shot"))));
    static void register(IEventBus bus){
        Bridge.ITEMS.registerSimpleBlockItem(BLOCK);
        Bridge.ITEMS.registerSimpleItem("portrait_lunar_guardian");
        bus.addListener(Lunar::attributes);
        NeoForge.EVENT_BUS.addListener(Lunar::offer);
    }
    static void attributes(EntityAttributeCreationEvent e){e.put(BOSS.get(),Guardian.stats().build());}
    static boolean quartz(Block b){
        return b==Blocks.QUARTZ_BLOCK||b==Blocks.QUARTZ_BRICKS||b==Blocks.QUARTZ_PILLAR||b==Blocks.QUARTZ_STAIRS||
            b==Blocks.SMOOTH_QUARTZ||b==Blocks.SMOOTH_QUARTZ_STAIRS||b==Blocks.CHISELED_QUARTZ_BLOCK;
    }
    static boolean layout(ServerLevel l,BlockPos origin){
        for(int x=0;x<6;x++)for(int z=0;z<6;z++){
            int cell=MineClock.cell(x,z);
            if(cell==0)continue;
            var at=origin.offset(x,0,z);
            if(!l.hasChunkAt(at))return false;
            Block block=l.getBlockState(at).getBlock();
            if(cell==2?block!=BLOCK.get():!quartz(block))return false;
        }
        return true;
    }
    static void offer(EntityTickEvent.Post e){
        if(!(e.getEntity() instanceof ItemEntity item)||!(item.level() instanceof ServerLevel l)||!item.isAlive()
            ||!item.onGround()||item.tickCount%5!=0||!item.getItem().is(Meteor.LUMINARIUM.get())||l.getDifficulty()==Difficulty.PEACEFUL)return;
        if(item.getPersistentData().getBooleanOr(Bridge.ID+":offered",false))return;
        var below=item.blockPosition().below();
        if(!l.getBlockState(below).is(BLOCK.get()))return;
        for(int x=2;x<=3;x++)for(int z=2;z<=3;z++){
            var o=below.offset(-x,0,-z);
            if(!layout(l,o))continue;
            if(!l.getEntitiesOfClass(Guardian.class,new AABB(o.offset(3,1,3)).inflate(80),Entity::isAlive).isEmpty())return;
            Guardian g=BOSS.get().create(l,net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
            if(g==null)return;
            g.snapTo(o.getX()+3,o.getY()+1.01,o.getZ()+3,0,0);
            if(!l.noCollision(g)||!l.getWorldBorder().isWithinBounds(g.getBoundingBox())||!l.addFreshEntity(g))return;
            var stack=item.getItem().copy();stack.shrink(1);
            if(stack.isEmpty())item.discard();else {item.setItem(stack);item.getPersistentData().putBoolean(Bridge.ID+":offered",true);}
            g.signal(3);return;
        }
    }
}

