package dev.bt;

import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCrystalAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import top.theillusivec4.curios.api.CuriosApi;
import java.util.List;

public final class VisWings extends Item implements top.theillusivec4.curios.api.type.capability.ICurioItem {
    static final int CAP=1000000, UNIT=10;
    private static final String KEY="bt_universal_vis";
    VisWings(Properties pr){super(pr.stacksTo(1).rarity(Rarity.EPIC));}
    static ItemStack worn(Player p){
        return CuriosApi.getCuriosInventory(p).flatMap(i->i.findFirstCurio(Relics.CRYSTAL.get()))
            .map(r->r.stack()).orElse(ItemStack.EMPTY);
    }
    static int charge(ItemStack w){
        return Math.clamp(w.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getIntOr(KEY,0),0,CAP);
    }
    static void set(ItemStack w,int v){
        CustomData.update(DataComponents.CUSTOM_DATA,w,t->t.putInt(KEY,v));
    }
    public static boolean spend(ServerPlayer player,int amount){
        ItemStack w=worn(player);
        if(amount<=0||w.isEmpty()||charge(w)<amount)return false;
        set(w,charge(w)-amount);
        return true;
    }
    public boolean isBarVisible(ItemStack s){return charge(s)>0;}
    public int getBarWidth(ItemStack s){return Math.max(1,13*charge(s)/CAP);}
    public int getBarColor(ItemStack s){return 0x54fcd7;}
    @Override public void appendHoverText(ItemStack s,TooltipContext c,net.minecraft.world.item.component.TooltipDisplay td,java.util.function.Consumer<Component> lines,TooltipFlag f){
        lines.accept(Component.translatable("bt.prism.legend").withColor(0xffbb39));
        lines.accept(Component.translatable("bt.prism.energy",charge(s),CAP).withColor(0x66f5da));
        lines.accept(Component.translatable("bt.prism.info").withColor(0xc8bcff));
    }
    record Action(boolean eye) implements CustomPacketPayload {
        static final Type<Action> TYPE=new Type<>(Identifier.fromNamespaceAndPath(Bridge.ID,"prism_action"));
        public Type<Action> type(){return TYPE;}
    }
    static void register(RegisterPayloadHandlersEvent e){
        e.registrar("1").playToServer(Action.TYPE,StreamCodec.composite(ByteBufCodecs.BOOL,Action::eye,Action::new),
            (a,c)->c.enqueueWork(()->{if(c.player() instanceof ServerPlayer p)transfer(p,a);}));
    }
    private static void transfer(ServerPlayer p,Action a){
        if(!p.isAlive()||p.isSpectator()||p.containerMenu!=p.inventoryMenu)return;
        ItemStack wings=worn(p),hand=p.getMainHandItem();
        if(wings.isEmpty())return;
        if(a.eye){crush(p,wings);return;}
        int room=CAP-charge(wings),gain=0;
        var mana=hand.getCapability(velrondevs.botania.api.BotaniaCapabilities.MANA_ITEM);
        var fe=net.neoforged.neoforge.transfer.access.ItemAccess.forPlayerInteraction(p,net.minecraft.world.InteractionHand.MAIN_HAND).getCapability(net.neoforged.neoforge.capabilities.Capabilities.Energy.ITEM);
        if(EssentiaCrystalAccess.isConfigured(hand)){
            int n=Math.min(hand.getCount(),room/UNIT);
            hand.shrink(n);gain=n*UNIT;
        }else if(mana!=null&&!mana.isNoExport()&&mana.canExportManaToItem(wings)){
            int before=mana.getMana(),n=Math.min(room,before/100);
            if(n>0){mana.addMana(-100*n);gain=Math.clamp((before-mana.getMana())/100,0,n);}
        }else if(fe!=null){
            try(var tx=net.neoforged.neoforge.transfer.transaction.Transaction.openRoot()){
                int n;
                try(var sim=net.neoforged.neoforge.transfer.transaction.Transaction.open(tx)){n=fe.extract(room*100,sim)/100;}
                if(n>0&&fe.extract(n*100,tx)==n*100){tx.commit();gain=n;}
            }
        }else if(hand.isEmpty()&&!p.hasEffect(Spirits.LOCK)){
            var pos=p.blockPosition();
            var data=p.getPersistentData();
            String key="botanic_thaumaturge:next_prism_draw";
            long now=p.level().getGameTime();
            int wait=ResonanceRules.auraWait(now,data.getLongOr(key,0));
            if(wait>0){Resonator.tell(p,"draw_wait",(wait+19)/20);return;}
            if(room>0 && AuraHelper.getVis(p.level(),pos)-AuraHelper.getAuraBase(p.level(),pos)*.5>=1){
                gain=(int)(ResonanceRules.AURA_YIELD*AuraHelper.drainVis(p.level(),pos,1,false));
                if(gain>0)data.putLong(key,now+ResonanceRules.AURA_DELAY);
            }
        }
        if(gain>0){
            set(wings,charge(wings)+Math.min(room,gain));
            p.getInventory().setChanged();p.inventoryMenu.broadcastChanges();
        }
        Resonator.tell(p,gain==0&&room>0?"source":"power",charge(wings));
    }
    static void crush(ServerPlayer p,ItemStack w){
        if(p.getCooldowns().isOnCooldown(Relics.CRYSTAL.get().getDefaultInstance())){Resonator.tell(p,"wait");return;}
        if(charge(w)<5000){Resonator.tell(p,"low");return;}
        var from=p.getEyePosition();
        var end=p.pick(32,1,false).getLocation();
        var hit=net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(p,from,end,
            new net.minecraft.world.phys.AABB(from,end).inflate(1),
            e->e.isAlive()&&!p.isAlliedTo(e)&&
              (e instanceof net.minecraft.world.entity.projectile.Projectile projectile&&projectile.getOwner() instanceof net.minecraft.world.entity.monster.Enemy
                || e instanceof net.minecraft.world.entity.LivingEntity mob&&mob.isPickable()&&mob instanceof net.minecraft.world.entity.monster.Enemy
                    &&!(mob instanceof net.minecraft.world.entity.TamableAnimal)&&!mob.isInvulnerable()),from.distanceToSqr(end));
        if(hit==null){Resonator.tell(p,"aim");return;}
        var target=hit.getEntity();
        var center=target.getBoundingBox().getCenter();
        if(target instanceof net.minecraft.world.entity.projectile.Projectile)target.discard();
        else if(!target.hurtServer(p.level(),p.damageSources().indirectMagic(p,p),60))return;
        set(w,charge(w)-5000);
        p.getCooldowns().addCooldown(Relics.CRYSTAL.get().getDefaultInstance(),ResonanceRules.EYE_DELAY);
        var l=p.level();
        var palm=from.add(p.getLookAngle().scale(.95)).add(0,-.25,0);
        for(int i=0;i<32;i++){
            double angle=i*Math.PI/16;
            var point=palm.add(p.getLookAngle().cross(new net.minecraft.world.phys.Vec3(0,1,0)).normalize().scale(.24*Math.cos(angle))).add(0,.1*Math.sin(angle),0);
            l.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIMSON_SPORE,point.x,point.y,point.z,1,0,0,0,0);
            l.sendParticles(net.minecraft.core.particles.ParticleTypes.REVERSE_PORTAL,center.x+Math.cos(angle),center.y,center.z+Math.sin(angle),2,.05,.22,.05,.06);
        }
        l.sendParticles(net.minecraft.core.particles.ColorParticleOption.create(net.minecraft.core.particles.ParticleTypes.FLASH,0xffffffff),center.x,center.y,center.z,1,0,0,0,0);
        l.playSound(null,p.blockPosition(),net.minecraft.sounds.SoundEvents.GLASS_BREAK,net.minecraft.sounds.SoundSource.PLAYERS,1,.6f);
        Resonator.tell(p,"power",charge(w));
    }
}

