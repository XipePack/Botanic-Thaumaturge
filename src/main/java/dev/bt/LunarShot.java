package dev.bt;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;

final class LunarShot extends ThrowableItemProjectile {
    LunarShot(EntityType<? extends LunarShot> type,Level l){super(type,l);}
    protected Item getDefaultItem(){return Items.AMETHYST_SHARD;}
    static void fire(Guardian g,Player p,boolean stone){
        var shot=new LunarShot(Lunar.SHOT.get(),g.level());shot.setOwner(g);
        shot.setPos(g.getX(),g.getY()+2.1,g.getZ());
        if(stone)shot.setItem(new ItemStack(Meteor.ROCK.get()));else shot.setNoGravity(true);
        var delta=p.getBoundingBox().getCenter().subtract(shot.position());
        shot.shoot(delta.x,delta.y+(stone?.015*delta.horizontalDistanceSqr():0),delta.z,stone?1f:1.15f,.6f);
        g.level().addFreshEntity(shot);g.playSound(net.minecraft.sounds.SoundEvents.BLAZE_SHOOT,.8f,stone?.55f:1.3f);
    }
    boolean stone(){return getItem().is(Meteor.ROCK.get().asItem());}
    @Override public void tick(){
        super.tick();
        if(tickCount>90)discard();
        if(level().isClientSide())level().addParticle(stone()?ParticleTypes.SMOKE:FlowerDust.dust(0xdd1981,1.55f),getX(),getY(),getZ(),0,0,0);
    }
    @Override protected void onHit(HitResult hit){
        if(level() instanceof ServerLevel l){
            if(hit instanceof EntityHitResult ent&&ent.getEntity() instanceof Player p){
                p.hurt(stone()?damageSources().thrown(this,getOwner()):damageSources().indirectMagic(this,getOwner()),stone()?12:8);
            }
            l.sendParticles(ParticleTypes.CRIT,getX(),getY(),getZ(),8,.2,.2,.2,.03);discard();
        }
    }
}
