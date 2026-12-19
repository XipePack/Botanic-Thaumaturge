package dev.bt;

import net.minecraft.world.level.block.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid=Bridge.ID)
public final class Court {
    static EntityType<Queen> queen,echo,thorn,moon,keeper,sunGuard,moonGuard;
    static Item crown,egg,portrait,moonEgg,keeperEgg,moonCrown;
    static Identifier id(String key){return Identifier.fromNamespaceAndPath(Bridge.ID,key);}
    private static EntityType<Queen> type(String path,float w,float h){
        return EntityType.Builder.<Queen>of(Queen::new,MobCategory.MISC).sized(w,h).clientTrackingRange(12)
            .updateInterval(2).build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE,net.minecraft.resources.Identifier.parse(id(path).toString())));
    }
    @SubscribeEvent public static void register(RegisterEvent e){
        e.register(Registries.ENTITY_TYPE,h->{
            h.register(id("flower_queen"),queen=type("flower_queen",1.65f,3.55f));
            h.register(id("lunar_queen"),moon=type("lunar_queen",1.65f,3.55f));
            h.register(id("grove_keeper"),keeper=type("grove_keeper",1.4f,3.35f));
            h.register(id("royal_sun_herald"),sunGuard=type("royal_sun_herald",.7f,1.1f));
            h.register(id("royal_moon_herald"),moonGuard=type("royal_moon_herald",.7f,1.1f));
            h.register(id("petal_echo"),echo=type("petal_echo",1.65f,3.55f));
            h.register(id("royal_thorn"),thorn=type("royal_thorn",.94f,1.35f));
        });
        e.register(Registries.ITEM,h->{
            h.register(id("orchid_crown"),moonCrown=new Crown("orchid_crown"));
            for(String key:new String[]{"portrait_lunar_queen","portrait_grove_keeper"})h.register(id(key),new Item(ItemProps(key)));
            h.register(id("lunar_queen_spawn_egg"),moonEgg=new SpawnEggItem(ItemProps("lunar_queen_spawn_egg").spawnEgg(moon)));
            h.register(id("grove_keeper_spawn_egg"),keeperEgg=new SpawnEggItem(ItemProps("grove_keeper_spawn_egg").spawnEgg(keeper)));
            h.register(id("bloom_crown"),crown=new Crown("bloom_crown"));
            h.register(id("portrait_flower_queen"),portrait=new Item(ItemProps("portrait_flower_queen")));
            h.register(id("flower_queen_spawn_egg"),egg=new SpawnEggItem(ItemProps("flower_queen_spawn_egg").spawnEgg(queen)));
        });
    }
    @SubscribeEvent public static void attributes(EntityAttributeCreationEvent e){
        e.put(moon,Queen.stats(380,9));e.put(keeper,Queen.stats(120,7));
        e.put(sunGuard,Queen.stats(28,3));e.put(moonGuard,Queen.stats(28,3));
        e.put(queen,Queen.stats(380,9));e.put(echo,Queen.stats(1,0));e.put(thorn,Queen.stats(24,2));
    }
    @SubscribeEvent public static void display(BuildCreativeModeTabContentsEvent e){
        if(e.getTabKey().identifier().equals(id("main"))){e.accept(crown);e.accept(moonCrown);e.accept(egg);e.accept(moonEgg);e.accept(keeperEgg);}
    }
    public static boolean aura(Level level,BlockPos pos){
        return !level.getEntitiesOfClass(Queen.class,new AABB(pos).inflate(10),
            q->q.keeper()&&q.isAlive()&&!q.hidden()&&pos.closerToCenterThan(q.position(),10)).isEmpty();
    }
    static Item.Properties ItemProps(String key){return new Item.Properties().setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM,id(key)));}
    static class Crown extends Item implements top.theillusivec4.curios.api.type.capability.ICurioItem {
        Crown(String key){super(ItemProps(key).stacksTo(1).rarity(Rarity.EPIC));}
        @Override public void appendHoverText(ItemStack stack,Item.TooltipContext ctx,net.minecraft.world.item.component.TooltipDisplay display,java.util.function.Consumer<Component> text,TooltipFlag flags){
            super.appendHoverText(stack,ctx,display,text,flags);
            if(this==moonCrown)text.accept(Component.translatable("bt.court.moonbonus").withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE));
        }
        public boolean canEquip(top.theillusivec4.curios.api.SlotContext ctx,ItemStack stack){
            return ctx.identifier().equals("head");
        }
        public boolean canEquipFromUse(top.theillusivec4.curios.api.SlotContext ctx,ItemStack stack){
            return canEquip(ctx,stack);
        }
    }
    @EventBusSubscriber(modid=Bridge.ID)
    public static final class Ritual {
        @SubscribeEvent public static void heal(PlayerTickEvent.Post event){
            var p=event.getEntity();
            if(p instanceof ServerPlayer player && p.tickCount%1200==0)CourtLife.visit(player);
            if(!(p.level() instanceof ServerLevel l)||p.tickCount%80!=0||!p.isAlive()||
               p.getHealth()>=p.getMaxHealth()||!top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(p)
                    .map(h->h.isEquipped(crown)||h.isEquipped(moonCrown)).orElse(false))return;
            for(var at:BlockPos.betweenClosed(p.blockPosition().offset(-4,-2,-4),p.blockPosition().offset(4,2,4))){
                if(!l.hasChunkAt(at))continue;
                var state=l.getBlockState(at);
                if(state.is(net.minecraft.tags.BlockTags.FLOWERS)||state.getBlock() instanceof ManaBloom.Plant){
                    p.heal(1);l.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,p.getX(),p.getY()+1.8,p.getZ(),4,.2,.1,.2,0);return;
                }
            }
        }
        // Scan only when an apple is deliberately used. Include the raised roots and soil.
        static BlockPos findRoot(BlockPos click,java.util.function.Function<BlockPos,Block> read,
                                 Block heart,Block mana,Block leaves){
            for(var a:BlockPos.betweenClosed(click.offset(-6,-6,-6),click.offset(6,1,6))){
                if(read.apply(a)!=heart)continue;
                var trunk=read.apply(a.above());
                if(trunk!=read.apply(a.above(10)))continue;
                var top=read.apply(a.above(17));
                if((trunk==Blocks.DARK_OAK_LOG && (top instanceof LeavesBlock || top==leaves)) ||
                   (trunk==mana && top==leaves))return a.immutable();
            }
            return null;
        }
        static BlockPos openSpot(BlockPos root,java.util.function.Predicate<BlockPos> clear){
            for(int y:new int[]{1,2,0,3,4})for(int radius=5;radius<=10;radius++)for(int i=0;i<16;i++){
                double a=i*Math.PI/8;
                var at=root.offset((int)Math.round(radius*Math.cos(a)),y,(int)Math.round(radius*Math.sin(a)));
                if(clear.test(at))return at;
            }
            return null;
        }
        @SubscribeEvent public static void invoke(PlayerInteractEvent.RightClickBlock e){
            var p=e.getEntity();
            if(!p.isShiftKeyDown()||!e.getItemStack().is(BuiltInRegistries.ITEM.getValue(id("astral_apple"))))return;
            e.setCancellationResult(InteractionResult.SUCCESS);
            e.setCanceled(true);
            if(!(e.getLevel() instanceof ServerLevel world))return;
            var root=findRoot(e.getPos(),pos->world.hasChunkAt(pos)?world.getBlockState(pos).getBlock():Blocks.AIR,
                Eternity.HEART.get(),Grove.MANA.log.get(),Grove.MANA.leaves.get());
            if(root==null){p.sendOverlayMessage(Component.translatable("bt.court.missing"));return;}
            var form=world.isDarkOutside()?moon:queen;
            if(!world.getEntitiesOfClass(Queen.class,new AABB(root).inflate(80),q->q.getType()==form&&q.isAlive()).isEmpty()){
                p.sendOverlayMessage(Component.translatable("bt.court.busy"));return;
            }
            var boss=form.create(world,net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
            if(boss==null){p.sendOverlayMessage(Component.translatable("bt.court.failed"));return;}
            var spot=openSpot(root,at->{
                if(!world.hasChunkAt(at))return false;
                boss.snapTo(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);
                return world.getWorldBorder().isWithinBounds(boss.getBoundingBox())&&world.noCollision(boss)
                    && !world.containsAnyLiquid(boss.getBoundingBox());
            });
            if(spot==null){p.sendOverlayMessage(Component.translatable("bt.court.space"));return;}
            if(!world.addFreshEntity(boss)){p.sendOverlayMessage(Component.translatable("bt.court.failed"));return;}
            if(!p.isCreative())e.getItemStack().shrink(1);
            boss.burst(world);
            world.playSound(null,spot,SoundEvents.ALLAY_AMBIENT_WITH_ITEM,SoundSource.HOSTILE,2,.56f);
            p.sendOverlayMessage(Component.translatable("bt.court.summoned",spot.getX(),spot.getY(),spot.getZ()));
        }
    }
}
