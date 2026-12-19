package dev.bt;
import net.minecraft.core.particles.*;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.*;
import net.minecraft.server.level.ServerLevel;

final class HeraldMagic {
    static Herald.Kind kind(Herald h){
        for(var k:Herald.Kind.values())if(h.getType()==k.type.get())return k;
        throw new IllegalStateException("Unknown Herald");
    }
    static Item ammo(Herald h){
        return switch(kind(h)){
            case DARK -> Items.OBSIDIAN;
            case CRYSTAL -> Items.AMETHYST_SHARD;
            case SOLAR -> Items.FIRE_CHARGE;
            case LUNAR -> Items.PRISMARINE_CRYSTALS;
            case DREAM -> Meteor.LUMINARIUM.get();
            case TWILIGHT -> Items.ENDER_PEARL;
            case FRACTURED -> Items.ECHO_SHARD;
        };
    }
    static ParticleOptions trail(ItemStack stack){
        if(stack.is(Items.OBSIDIAN))return ParticleTypes.REVERSE_PORTAL;
        if(stack.is(Items.FIRE_CHARGE))return ParticleTypes.FLAME;
        if(stack.is(Items.ENDER_PEARL))return ParticleTypes.PORTAL;
        if(stack.is(Items.PRISMARINE_CRYSTALS))return ParticleTypes.SNOWFLAKE;
        if(stack.is(Items.ECHO_SHARD))return ParticleTypes.SCULK_SOUL;
        if(stack.is(Meteor.LUMINARIUM.get()))return FlowerDust.dust(0xff9adf,.8f);
        return FlowerDust.dust(0xc893ff,.8f);
    }
    static void hit(CrystalBond.Shot shot,Herald h,LivingEntity target){
        var k=kind(h);
        float damage=switch(k){
            case CRYSTAL,SOLAR -> 5f;
            case LUNAR -> 4f;
            case DREAM -> 3f;
            case TWILIGHT,DARK -> 6f;
            case FRACTURED -> target.getHealth()<target.getMaxHealth()*.5f ? 8f:4f;
        };
        var src=switch(k){
            case DREAM,LUNAR,TWILIGHT,DARK -> h.damageSources().indirectMagic(shot,h);
            default -> h.damageSources().mobProjectile(shot,h);
        };
        if(!target.hurt(src,damage))return;
        ((ServerLevel)h.level()).sendParticles(trail(shot.getItem()),target.getX(),target.getY()+.65,target.getZ(),9,.25,.3,.25,.04);
        if(!target.isAlive())return;
        switch(k){
            case CRYSTAL -> target.knockback(.48,h.getX()-target.getX(),h.getZ()-target.getZ());
            case SOLAR -> target.igniteForSeconds(3);
            case LUNAR -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,60,1),h);
            case DREAM -> target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,80,0),h);
            case TWILIGHT -> {
                var pull=h.position().subtract(target.position()).multiply(1,0,1).normalize().scale(.36);
                target.push(pull.x,.07,pull.z);
            }
            case FRACTURED -> {}
        }
    }
}
