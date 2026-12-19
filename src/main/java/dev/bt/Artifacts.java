package dev.bt;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.sounds.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.*;
import net.neoforged.neoforge.registries.DeferredItem;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

final class Artifacts extends Item {
    static final DeferredItem<Artifacts> WATCH=Bridge.ITEMS.register("pocket_watch",()->new Artifacts("watch"));
    static final DeferredItem<Artifacts> UMBRELLA=Bridge.ITEMS.register("between_umbrella",()->new Artifacts("umbrella"));
    static final DeferredItem<Gloves> GLOVES=Bridge.ITEMS.register("strength_gloves",Gloves::new);
    static final String FREEZE=Bridge.ID+":time_stop", READY=Bridge.ID+":cleave_ready";
    static final AttributeModifier SPEED=new AttributeModifier(SpiritBlade.key("heavy_grip"),.8,AttributeModifier.Operation.ADD_VALUE);
    private final String tip;
    Artifacts(String tip){super(Court.ItemProps(tip.equals("watch")?"pocket_watch":"between_umbrella").stacksTo(1).rarity(Rarity.EPIC));this.tip=tip;}
    static class Gloves extends Item implements ICurioItem {
        Gloves(){super(Court.ItemProps("strength_gloves").stacksTo(1).rarity(Rarity.EPIC));}
        public void appendHoverText(ItemStack s,TooltipContext c,List<Component> lines,TooltipFlag f){
            lines.add(Component.translatable("bt.art.gloves").withColor(0xeac288));
        }
    }
    public void appendHoverText(ItemStack s,TooltipContext c,List<Component> lines,TooltipFlag f){
        lines.add(Component.translatable("bt.art."+tip).withColor(0xeac288));
    }
    static void register(){
        NeoForge.EVENT_BUS.addListener(Artifacts::freeze);
        NeoForge.EVENT_BUS.addListener(Artifacts::grip);
        NeoForge.EVENT_BUS.addListener(Gates::tick);
        NeoForge.EVENT_BUS.addListener(Gates::clear);
    }
    static void say(ServerPlayer p,String key,Object... values){
        p.sendOverlayMessage(Component.translatable("bt.art."+key,values));
    }
    public InteractionResult use(Level level,Player player,InteractionHand hand){
        ItemStack stack=player.getItemInHand(hand);
        if(player instanceof ServerPlayer p && !p.isSpectator()){
            if(this==WATCH.get())stopTime(p);
            else if(p.isShiftKeyDown())Gates.close(p);
            else say(p,"aim");
        }
        return InteractionResult.SUCCESS;
    }
    public InteractionResult useOn(UseOnContext c){
        if(this!=UMBRELLA.get())return InteractionResult.PASS;
        if(c.getPlayer() instanceof ServerPlayer p&&!p.isSpectator()){
            if(p.isShiftKeyDown())Gates.close(p);
            else if(c.getClickedFace()==Direction.UP)Gates.place(p,c.getClickedPos().above());
            else say(p,"aim");
        }
        return InteractionResult.SUCCESS;
    }
    static void stopTime(ServerPlayer p){
        if(p.getCooldowns().isOnCooldown(WATCH.get().getDefaultInstance()))return;
        var l=p.level();
        int n=0;
        for(var m:l.getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(12))){
            if(!m.isAlive()||m.distanceToSqr(p)>144||m.isPassengerOfSameVehicle(p))continue;
            m.getPersistentData().putLong(FREEZE,l.getGameTime()+100);
            m.setDeltaMovement(Vec3.ZERO);
            l.sendParticles(ParticleTypes.END_ROD,m.getX(),m.getEyeY(),m.getZ(),7,.3,.2,.3,.01);
            n++;
        }
        if(n==0){say(p,"empty");return;}
        p.getCooldowns().addCooldown(WATCH.get().getDefaultInstance(),900);
        l.playSound(null,p.blockPosition(),SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.PLAYERS,1,.55f);
        say(p,"stopped",n);
    }
    static void freeze(EntityTickEvent.Pre e){
        if(!(e.getEntity() instanceof Mob m)||!(m.level() instanceof ServerLevel l)||!m.isAlive())return;
        var tag=m.getPersistentData();
        if(!tag.contains(FREEZE))return;
        if(l.getGameTime()>=tag.getLongOr(FREEZE,0L)){tag.remove(FREEZE);return;}
        m.setDeltaMovement(Vec3.ZERO);
        if(m.invulnerableTime>0)m.invulnerableTime--;
        if(m.hurtTime>0)m.hurtTime--;
        if(l.getGameTime()%10==0)l.sendParticles(ParticleTypes.ENCHANTED_HIT,m.getX(),m.getEyeY(),m.getZ(),3,.3,.25,.3,.01);
        e.setCanceled(true);
    }
    static boolean equipped(Player p){
        return p.getMainHandItem().is(SpiritBlade.LONG.get())&&Relics.wears(p,GLOVES.get());
    }
    static void grip(PlayerTickEvent.Post e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var attr=p.getAttribute(Attributes.ATTACK_SPEED);
        if(attr==null)return;
        if(equipped(p)){
            if(!attr.hasModifier(SPEED.id()))attr.addTransientModifier(SPEED);
        }else if(attr.hasModifier(SPEED.id()))attr.removeModifier(SPEED.id());
    }
    static void cleave(ServerPlayer p){
        var l=p.level();
        long left=p.getPersistentData().getLongOr(READY,0L)-l.getGameTime();
        if(left>0){say(p,"rest",(left+19)/20);return;}
        var targets=l.getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(6),m->
            (m instanceof Enemy||SpiritBlade.special(m)||m.getType().builtInRegistryHolder().is(SpiritBlade.EXTRA))
            &&m.isAlive()&&!p.isAlliedTo(m)&&!(m instanceof TamableAnimal t&&t.isTame())
            &&p.distanceToSqr(m)<=36&&p.hasLineOfSight(m));
        if(targets.isEmpty()){say(p,"empty");return;}
        if(!VisWings.spend(p,3500)){SpiritBlade.warn(p,"low",3500);return;}
        p.getPersistentData().putLong(READY,l.getGameTime()+400);
        for(var m:targets){
            m.hurt(p.damageSources().playerAttack(p),SpiritBlade.special(m)||m.getType().builtInRegistryHolder().is(SpiritBlade.EXTRA)?55:45);
            m.knockback(1,p.getX()-m.getX(),p.getZ()-m.getZ());
        }
        for(int i=0;i<64;i++){
            double a=i*Math.PI/32;
            l.sendParticles(ParticleTypes.END_ROD,p.getX()+Math.cos(a)*3,p.getY()+1+.32*Math.sin(a*2),p.getZ()+Math.sin(a)*3,0,Math.cos(a),0,Math.sin(a),.33);
        }
        l.playSound(null,p.blockPosition(),SoundEvents.PLAYER_ATTACK_SWEEP,SoundSource.PLAYERS,1,.58f);
    }
}
