package dev.bt;
import java.util.Comparator;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.*;

final class ShadowStrike {
    static final int HIT=7,END=12;
    static double reach(double age) {
        double t=Math.max(0,Math.min(1,Math.min(age/HIT,(END-age)/(END-HIT-1))));
        return t*t*(3-2*t);
    }
    private LivingEntity victim;
    private int age;
    private static boolean enemy(Herald h,Player owner,LivingEntity m){
        return m instanceof Mob mob && m.isAlive() && m.level()==h.level() && !(m instanceof Herald)
            && !owner.isAlliedTo(m) && !m.isAlliedTo(owner) && !(m instanceof OwnableEntity pet&&pet.getOwnerUUID()!=null)
            && (m instanceof Enemy || mob.getTarget()==owner)
            && h.distanceToSqr(m)<576 && owner.distanceToSqr(m)<576;
    }
    void begin(CrystalBond bond,Herald h){
        victim=bond.target;
        age=0;
        h.getEntityData().set(Herald.LASH,victim.getId());
        h.triggerAnim("bond","lash");
        h.shots(h.shots()-1);
        bond.fired(h.shots());
        h.playSound(h.chime(),.52f,.86f+h.shots()*.07f);
    }
    void tick(CrystalBond bond,Herald h,Player owner){
        boolean guard=bond.mode==2&&owner!=null&&owner.isAlive()&&!owner.isSpectator();
        if(!guard||!enemy(h,owner,bond.target))bond.target=null;
        if(victim!=null){
            if(!guard||victim!=bond.target||++age>=END||!h.hasLineOfSight(victim)){
                victim=null;
                h.getEntityData().set(Herald.LASH,-1);
            }else if(age==HIT&&victim.hurt(h.damageSources().indirectMagic(h,h),6)){
                ((ServerLevel)h.level()).sendParticles(FlowerDust.dust(0x9b59ef,1f),victim.getX(),victim.getY()+victim.getBbHeight()*.5,
                    victim.getZ(),12,.25,.3,.25,.025);
                if(victim.isAlive())victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,24,0),h);
            }
        }
        if(!guard||h.tickCount%8!=0)return;
        if(bond.target!=null&&h.hasLineOfSight(bond.target))return;
        bond.target=h.level().getEntitiesOfClass(Mob.class,owner.getBoundingBox().inflate(12),
            m->enemy(h,owner,m)&&owner.distanceToSqr(m)<=144&&h.hasLineOfSight(m)).stream()
            .min(Comparator.comparingDouble(m->owner.distanceToSqr(m))).orElse(null);
    }
}
