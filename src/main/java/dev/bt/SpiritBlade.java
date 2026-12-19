package dev.bt;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import java.util.*;

final class SpiritBlade extends SwordItem {
    static final DeferredItem<SpiritBlade> LONG=Bridge.ITEMS.register("long_sword",()->new SpiritBlade(true)),
        SHORT=Bridge.ITEMS.register("short_sword",()->new SpiritBlade(false));
    static final Holder<MobEffect> PEACE=Fauna.EFFECTS.register("peace",()->new MobEffect(MobEffectCategory.HARMFUL,0xaceedb){}),
        BLEED=Fauna.EFFECTS.register("bleeding",()->new MobEffect(MobEffectCategory.HARMFUL,0xb02c43){
            public boolean shouldApplyEffectTickThisTick(int ticks,int amplifier){return ticks%20==1;}
            public boolean applyEffectTick(LivingEntity e,int amp){
                if(!e.level().isClientSide)e.hurt(e.damageSources().magic(),1);
                return true;
            }
        });
    static ResourceLocation key(String path){return ResourceLocation.fromNamespaceAndPath(Bridge.ID,path);}
    static final TagKey<EntityType<?>> SPECIAL=TagKey.create(Registries.ENTITY_TYPE,key("spirit_targets"));
    static final TagKey<EntityType<?>> EXTRA=TagKey.create(Registries.ENTITY_TYPE,key("dash_extra"));
    static final String REST="botanic_thaumaturge:peace_ready";
    final boolean heavy;
    SpiritBlade(boolean heavy){
        super(Tiers.NETHERITE,new Properties().rarity(Rarity.EPIC).stacksTo(1)
            .attributes(SwordItem.createAttributes(Tiers.NETHERITE,heavy?30:20,heavy?-3.2f:-2.4f))
            .component(DataComponents.UNBREAKABLE,new Unbreakable(true)));
        this.heavy=heavy;
    }
    static void register(IEventBus bus){
        Artifacts.register();
        bus.addListener(SpiritBlade::payload);
        NeoForge.EVENT_BUS.addListener(SpiritBlade::attack);
        NeoForge.EVENT_BUS.addListener(SpiritBlade::pause);
    }
    static boolean special(Entity e){
        return e.getType().is(SPECIAL)||e instanceof Mob mob&&com.leclowndu93150.thaumaturge.api.entity.trait.MobTraits.isTainted(mob);
    }
    int cost(){return heavy?100:75;}
    static void warn(ServerPlayer p,String k,int n){
        p.displayClientMessage(Component.translatable("bt.blade."+k,n),true);
    }
    static void attack(AttackEntityEvent event){
        var player=event.getEntity();
        if(!(player.getMainHandItem().getItem() instanceof SpiritBlade blade)||player.isSpectator())return;
        if(VisWings.charge(VisWings.worn(player))<blade.cost()){
            event.setCanceled(true);
            if(player instanceof ServerPlayer p)warn(p,"low",blade.cost());
        }
    }
    @Override public float getAttackDamageBonus(Entity victim,float damage,DamageSource source){
        if(heavy&&special(victim))return 10*Math.clamp(damage/35f,0f,1f);
        if(!heavy&&victim instanceof Player)return 5*Math.clamp(damage/25f,0f,1f);
        return 0;
    }
    @Override public boolean hurtEnemy(ItemStack stack,LivingEntity target,LivingEntity attacker){
        if(!(attacker instanceof ServerPlayer p)||!VisWings.spend(p,cost())||heavy||!target.isAlive())return true;
        if(target instanceof Player){
            target.addEffect(new MobEffectInstance(BLEED,80),p);
        }else if(target instanceof Mob mob&&(special(target)||target.getType().is(EntityTypeTags.UNDEAD))){
            long now=p.serverLevel().getGameTime();
            if(!mob.hasEffect(PEACE)&&now>=p.getPersistentData().getLong(REST)&&p.getRandom().nextInt(100)<13
                &&mob.addEffect(new MobEffectInstance(PEACE,120),p)){
                mob.setTarget(null);mob.getNavigation().stop();mob.setDeltaMovement(Vec3.ZERO);
                p.getPersistentData().putLong(REST,now+200);
                p.serverLevel().sendParticles(ParticleTypes.END_ROD,mob.getX(),mob.getEyeY(),mob.getZ(),16,.3,.2,.3,.025);
            }
        }
        return true;
    }
    // Pause custom tick logic as well as vanilla AI. Advance the effect and damage immunity explicitly.
    static void pause(EntityTickEvent.Pre e){
        if(!(e.getEntity() instanceof Mob mob)||!mob.isAlive()||mob.level().isClientSide)return;
        var effect=mob.getEffect(PEACE);
        if(effect==null)return;
        mob.setDeltaMovement(Vec3.ZERO);
        if(mob.invulnerableTime>0)mob.invulnerableTime--;
        if(mob.hurtTime>0)mob.hurtTime--;
        if(!effect.tick(mob,()->{}))mob.removeEffect(PEACE);
        e.setCanceled(true);
    }
    record Dash() implements CustomPacketPayload{
        static final Type<Dash> TYPE=new Type<>(key("blade_dash"));
        public Type<Dash> type(){return TYPE;}
    }
    static void payload(RegisterPayloadHandlersEvent e){
        e.registrar("1").playToServer(Dash.TYPE,StreamCodec.unit(new Dash()),
            (a,c)->c.enqueueWork(()->{if(c.player() instanceof ServerPlayer p)dash(p);}));
    }
    static void dash(ServerPlayer p){
        if(!p.isAlive()||p.isSpectator()||p.isPassenger()||p.isSleeping()||p.containerMenu!=p.inventoryMenu||
            !p.getMainHandItem().is(LONG.get()))return;
        if(p.isShiftKeyDown()&&Artifacts.equipped(p)){Artifacts.cleave(p);return;}
        if(p.getCooldowns().isOnCooldown(LONG.get())){warn(p,"wait",0);return;}
        if(VisWings.charge(VisWings.worn(p))<2500){warn(p,"low",2500);return;}
        var l=p.serverLevel();
        var step=Vec3.directionFromRotation(0,p.getYRot()).scale(.25);
        var start=p.position();
        int steps=0;
        for(int i=1;i<=32;i++){
            var bounds=p.getBoundingBox().move(step.scale(i));
            if(!l.getWorldBorder().isWithinBounds(bounds)||!l.hasChunkAt(net.minecraft.core.BlockPos.containing(bounds.getCenter()))
               ||!l.noCollision(p,bounds))break;
            steps=i;
        }
        if(steps==0||!VisWings.spend(p,2500))return;
        p.getCooldowns().addCooldown(LONG.get(),300);
        Set<LivingEntity> hit=new HashSet<>();
        for(int i=0;i<=steps;i++){
            Vec3 offset=step.scale(i),at=start.add(offset);
            if(i%2==0)l.sendParticles(ParticleTypes.END_ROD,at.x,at.y+1,at.z,3,.24,.34,.24,.03);
            for(var mob:l.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().move(offset).inflate(.64,.1,.64))){
                if(mob==p||!mob.isAlive()||mob.isSpectator()||p.isAlliedTo(mob)||hit.contains(mob)||
                    mob instanceof Player other&&!p.canHarmPlayer(other)||mob instanceof TamableAnimal pet&&pet.isOwnedBy(p))continue;
                var origin=at.add(0,p.getEyeHeight(),0);
                if(l.clip(new net.minecraft.world.level.ClipContext(origin,mob.getBoundingBox().getCenter(),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,p))
                    .getType()!=net.minecraft.world.phys.HitResult.Type.MISS)continue;
                hit.add(mob);
                mob.hurt(p.damageSources().playerAttack(p),special(mob)||mob.getType().is(EXTRA)?50:40);
            }
        }
        Vec3 end=start.add(step.scale(steps));
        p.connection.teleport(end.x,end.y,end.z,p.getYRot(),p.getXRot());
        l.playSound(null,p.blockPosition(),net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_SWEEP,net.minecraft.sounds.SoundSource.PLAYERS,1,.7f);
    }
    public void appendHoverText(ItemStack s,TooltipContext c,List<Component> lines,TooltipFlag f){
        lines.add(Component.translatable(heavy?"bt.blade.heavy":"bt.blade.light").withColor(0x9fe5dc));
        lines.add(Component.translatable("bt.blade.cost",cost()).withColor(0xc9a3ff));
    }
}

