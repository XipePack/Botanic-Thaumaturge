package dev.bt;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.*;

final class CourtLife {
    static final String[] HYBRIDS={"soulthorn","greater_soulthorn","starbloom","moonfrost","aura_purifier","crimson_lotus",
        "chrono_lily","life_heart","eclipse","alchemy_rose","ancient_starbloom","blood_moon","winter_soul","blight_devourer",
        "void_orchid","eternal_chronobloom","oblivion_bloom"};
    static Item item(String key){return BuiltInRegistries.ITEM.get(key.contains(":")?ResourceLocation.parse(key):Court.id(key));}
    static boolean gift(ItemStack stack){
        if(stack.isEmpty())return false;
        var id=BuiltInRegistries.ITEM.getKey(stack.getItem());
        if(stack.is(ItemTags.FLOWERS)||Block.byItem(stack.getItem()) instanceof ManaBloom.Plant)return true;
        if(id.getNamespace().equals("botania"))return id.getPath().endsWith("_petal")||id.getPath().endsWith("_mystical_flower");
        return id.getNamespace().equals(Bridge.ID)&&Set.of("sun_poppy","sun_aster","moon_bell","moon_lotus","diamond_reed",
           "emerald_lily","gilded_bell","bullion_rose","blaze_star","rift_bell","watcher_iris","ancient_lotus","aspectbloom","taintthistle").contains(id.getPath());
    }
    static void offer(MerchantOffers list,String cost,int price,String product,int count,int uses){
        var payment=item(cost);var out=item(product);
        if(payment!=Items.AIR&&out!=Items.AIR)list.add(new MerchantOffer(new ItemCost(payment,price),new ItemStack(out,count),uses,0,0));
    }
    static MerchantOffers shop(boolean moon){
        var list=new MerchantOffers();
        for(String dye:(moon?"white light_gray gray black purple magenta blue light_blue":"red orange yellow pink lime green cyan brown").split(" "))
            offer(list,"minecraft:emerald",1,"botania:"+dye+"_petal",4,12);
        for(String k:(moon?"moon_bell moon_lotus moon_orchid frostbell":"sun_aster sun_poppy chronobloom bloodthorn").split(" "))
            offer(list,"minecraft:emerald",8,k,1,4);
        for(String k:(moon?"moonfrost eclipse winter_soul":"soulthorn chrono_lily aura_purifier").split(" "))
            offer(list,"botania:mana_diamond",3,k,1,1);
        return list;
    }
    static void visit(ServerPlayer player){
        if(player.isSpectator()||!player.isAlive())return;
        var l=player.serverLevel();
        var fairies=l.getEntitiesOfClass(Familiar.class,player.getBoundingBox().inflate(32),
            f->f.kind==Spirits.FAIRY&&f.isAlive()&&f.isTame()&&f.isOwnedBy(player));
        if(fairies.size()<3)return;
        for(var f:fairies){
            if(fairies.stream().filter(a->a.distanceToSqr(f)<=64).limit(3).count()<3)continue;
            if(l.random.nextInt(100)>=3||!l.getEntitiesOfClass(Queen.class,f.getBoundingBox().inflate(48),q->q.keeper()&&q.isAlive()).isEmpty())return;
            var q=Court.keeper.create(l);if(q==null)return;
            for(var at:BlockPos.withinManhattan(f.blockPosition(),5,3,5)){
                if(!l.hasChunkAt(at))continue;
                q.moveTo(at.getX()+.5,at.getY()+.1,at.getZ()+.5,0,0);
                if(l.noCollision(q)&&l.getWorldBorder().isWithinBounds(q.getBoundingBox())&&!l.containsAnyLiquid(q.getBoundingBox())){
                    if(l.addFreshEntity(q)){q.burst(l);q.act(Queen.SPIN,45);msg(player,"visit");}
                    return;
                }
            }
            return;
        }
    }
    static void msg(Player p,String suffix,Object... args){p.displayClientMessage(Component.translatable("bt.court."+suffix,args),true);}
    static InteractionResult interact(Queen q,Player p,InteractionHand hand){
        if(q.level().isClientSide)return InteractionResult.SUCCESS;
        var held=p.getItemInHand(hand);
        var l=(ServerLevel)q.level();
        if(q.owner!=null&&!q.owner.equals(p.getUUID())){msg(p,"taken");return InteractionResult.CONSUME;}
        if(q.hidden()){
            var box=Court.keeper.getDimensions().makeBoundingBox(q.position());
            if(!l.noCollision(q,box)){msg(p,"space");return InteractionResult.CONSUME;}
            q.hide(false);q.act(Queen.SPIN,40);q.burst(l);msg(p,q.follow?"follow":"stay");
        }else if(q.owner!=null&&p.isShiftKeyDown()){
            for(int i=0;i<8;i++){
                var foot=q.blockPosition().below(i);
                if(l.getBlockState(foot.below()).isFaceSturdy(l,foot.below(),Direction.UP)&&l.getBlockState(foot).isAir()){
                    q.teleportTo(foot.getX()+.5,foot.getY(),foot.getZ()+.5);break;
                }
            }
            q.hide(true);q.burst(l);msg(p,"hide");
        }else if(gift(held)){
            if(q.owner==null){
                if(!p.getUUID().equals(q.friend)){q.friend=p.getUUID();q.trust=0;}
                if(!p.isCreative())held.shrink(1);
                q.trust++;
                if(q.trust>=3){q.owner=p.getUUID();q.follow=true;msg(p,"friend");}
                else msg(p,"trust",q.trust);
            }else msg(p,"thanks");
            q.act(q.trust==3?Queen.PAT:Queen.BOW,42);q.look(p);
            l.sendParticles(ParticleTypes.HEART,q.getX(),q.getY()+2,q.getZ(),6,.45,.2,.45,.05);
        }else if(q.owner==null){msg(p,"invite");q.act(Queen.WAVE,36);q.look(p);}
        else if(held.isEmpty()){
            q.follow=!q.follow;q.act(q.follow?Queen.SPIN:Queen.BOW,40);msg(p,q.follow?"follow":"stay");
        }else msg(p,"commands");
        return InteractionResult.CONSUME;
    }
    static void idle(Queen q){
        if(q.action()!=0 || --q.restDelay>0)return;
        int choice=q.lastRest<0?q.getRandom().nextInt(3):(q.lastRest+1+q.getRandom().nextInt(2))%3;
        q.lastRest=choice;
        q.act(Queen.GAZE+choice,80);
        q.restDelay=80+q.getRandom().nextInt(121);
    }
    static void companion(Queen q,ServerLevel l){
        q.setDeltaMovement(Vec3.ZERO);
        if(q.hidden())return;
        if(q.owner==null||!q.follow)idle(q);
        if(q.tickCount%60==0)l.sendParticles(ParticleTypes.HAPPY_VILLAGER,q.getX(),q.getY()+1.3,q.getZ(),4,.6,.35,.6,.02);
        if(q.owner==null){
            var visitor=l.getNearestPlayer(q,7);
            if(visitor!=null){q.look(visitor);if(q.action()==0&&q.tickCount%320==0)q.act(Queen.WAVE,36);}
            return;
        }
        var p=l.getPlayerByUUID(q.owner);
        if(p==null||!p.isAlive()||p.isSpectator())return;
        if(!q.follow){q.guardTarget=null;q.look(p);return;}
        if(q.distanceToSqr(p)>100){
            for(var a:BlockPos.withinManhattan(p.blockPosition(),3,2,3)){
                var dest=Vec3.atBottomCenterOf(a);
                var box=q.getDimensions(q.getPose()).makeBoundingBox(dest);
                if(dest.subtract(p.position()).horizontalDistanceSqr()>=6.25&&l.hasChunkAt(a)&&l.noCollision(q,box)&&l.getWorldBorder().isWithinBounds(box)&&!l.containsAnyLiquid(box)){
                    q.teleportTo(dest.x,dest.y,dest.z);break;
                }
            }
        }
        if(q.distanceToSqr(p)>100)return;
        if(++q.giftTicks>=36000){
            q.giftTicks=0;
            var stack=new ItemStack(item(HYBRIDS[l.random.nextInt(HYBRIDS.length)]));
            msg(p,"present",stack.getHoverName());
            if(!p.addItem(stack))p.drop(stack,false);
            q.burst(l);q.act(Queen.SPIN,48);
        }
        if(q.tickCount%24==0){
            q.guardTarget=l.getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(10),
                m->threat(q,p,m)&&q.hasLineOfSight(m))
                .stream().min(Comparator.comparingDouble(m->m.distanceToSqr(p)+(m.getTarget()==p?0:150))).orElse(null);
            var enemy=q.guardTarget;
            if(enemy!=null){
                q.look(enemy);q.act(Queen.CAST,18);
                q.ray(l,enemy.getBoundingBox().getCenter(),0x93f26b);
                enemy.hurt(q.damageSources().mobAttack(q),9);
                q.playSound(SoundEvents.AMETHYST_BLOCK_CHIME,1,1.3f);
            }
        }
        if(q.action()==Queen.CAST && q.guardTarget!=null && q.guardTarget.isAlive())q.look(q.guardTarget);else q.look(p);
        if(q.tickCount%240==0&&q.distanceToSqr(p)<16&&q.action()==0)q.act(l.random.nextBoolean()?Queen.PAT:Queen.SPIN,44);
        var velocity=followVelocity(q.position().subtract(p.position()));
        if(q.horizontalCollision&&velocity.horizontalDistanceSqr()>.001)velocity=velocity.add(0,.22,0);
        q.setDeltaMovement(velocity);
    }
    static Vec3 followVelocity(Vec3 offset){
        // Stay on the same side of the owner even when the camera turns.
        double r=offset.horizontalDistance();
        Vec3 out=r<.001?new Vec3(1,0,0):new Vec3(offset.x/r,0,offset.z/r);
        double move=r<2.1?2.45-r:r>3.4?2.95-r:0;
        double dy=.12-offset.y;
        Vec3 delta=out.scale(move).add(0,Math.abs(dy)<.2?0:dy,0);
        return delta.scale(Math.min(.22,.38/Math.max(.001,delta.length())));
    }
    static boolean threat(Queen q,Player p,Mob m){
        if(m==q||!m.isAlive()||m.isInvulnerable()||m.isAlliedTo(p)||m.isAlliedTo(q)||
            m instanceof TamableAnimal t&&t.isTame()||m.distanceToSqr(p)>100)return false;
        if(m instanceof Queen other)return p.getUUID().equals(other.foe);
        if(m.getTarget()==p || (m==p.getLastHurtByMob()&&p.tickCount-p.getLastHurtByMobTimestamp()<120))return true;
        return m instanceof net.minecraft.world.entity.monster.Enemy && !(m instanceof NeutralMob)
            && !(m instanceof net.minecraft.world.entity.monster.Spider && m.getTarget()==null && m.level().isDay());
    }
}
