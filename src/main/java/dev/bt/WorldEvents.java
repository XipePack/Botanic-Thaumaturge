package dev.bt;

import java.util.*;
import net.minecraft.commands.Commands;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.BossEvent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import static dev.bt.Phenomenon.*;

@EventBusSubscriber(modid=Bridge.ID)
public final class WorldEvents extends SavedData {
    private Phenomenon active=NONE;
    private long checked=Long.MIN_VALUE, ends, epoch;
    private boolean manual;
    private ServerBossEvent bar;
    private final Map<UUID,Long> nextWave=new HashMap<>();
    private static final net.minecraft.world.level.saveddata.SavedDataType<WorldEvents> FACTORY=new net.minecraft.world.level.saveddata.SavedDataType<>(Meteor.id("world_events"),WorldEvents::new,CompoundTag.CODEC.xmap(t->WorldEvents.read(t,null),v->v.save(new CompoundTag(),null)));
    static WorldEvents data(ServerLevel l){
        return l.getDataStorage().computeIfAbsent(FACTORY);
    }
    static Phenomenon current(ServerLevel l){return data(l).active;}
    static boolean belongs(ServerLevel l,long token){
        var s=data(l);
        return token==s.epoch && (s.active==VOID_RIFT||s.active==CRIMSON_ECLIPSE);
    }
    static WorldEvents read(CompoundTag t,HolderLookup.Provider access){
        var s=new WorldEvents();
        s.active=Phenomenon.from(t.getStringOr("event",""));s.ends=t.getLongOr("ends",0L);
        s.checked=t.getLongOr("checked",0L);s.epoch=t.getLongOr("epoch",0L);s.manual=t.getBooleanOr("manual",false);
        return s;
    }
    public CompoundTag save(CompoundTag t,HolderLookup.Provider access){
        t.putString("event",active.key());t.putLong("ends",ends);t.putLong("checked",checked);
        t.putLong("epoch",epoch);t.putBoolean("manual",manual);return t;
    }
    static Component nameOf(Phenomenon k){return Component.translatable("bt.event."+k.key());}
    void change(ServerLevel l,Phenomenon k,boolean forced){
        if(bar!=null){bar.removeAllPlayers();bar=null;}
        if(active!=NONE){
            for(var p:l.players())p.sendSystemMessage(Component.translatable("bt.event.end",nameOf(active)));
            if(active==VOID_RIFT||active==CRIMSON_ECLIPSE)EventLife.release(l,epoch);
        }
        active=k;manual=forced;epoch++;checked=phase(l.getOverworldClockTime());
        ends=l.getGameTime()+DURATION;nextWave.clear();setDirty();
        if(k==NONE)return;
        for(var p:l.players()){
            p.sendSystemMessage(Component.translatable("bt.event.begin",nameOf(k),Component.translatable("bt.event."+k.key()+".hint")));
            p.playSound(k==VOID_RIFT||k==CRIMSON_ECLIPSE?SoundEvents.ENDERMAN_STARE:SoundEvents.AMETHYST_BLOCK_CHIME,.55f,.85f);
        }
        display(l);
    }
    private void display(ServerLevel l){
        if(bar==null)bar=new ServerBossEvent(java.util.UUID.randomUUID(),nameOf(active),switch(active){
            case MAGIC_SPRING -> BossEvent.BossBarColor.GREEN;
            case FLOWER_MOON -> BossEvent.BossBarColor.PINK;
            case CRIMSON_ECLIPSE -> BossEvent.BossBarColor.RED;
            case VOID_RIFT -> BossEvent.BossBarColor.PURPLE;
            default -> BossEvent.BossBarColor.BLUE;
        },BossEvent.BossBarOverlay.PROGRESS);
        bar.setProgress(Math.clamp((ends-l.getGameTime())/(float)DURATION,0f,1f));
        for(var p:List.copyOf(bar.getPlayers()))if(!l.players().contains(p))bar.removePlayer(p);
        for(var p:l.players())if(!bar.getPlayers().contains(p))bar.addPlayer(p);
    }
    @SubscribeEvent public static void onTick(LevelTickEvent.Post e){
        if(!(e.getLevel() instanceof ServerLevel l)||l.dimension()!=Level.OVERWORLD)return;
        var s=data(l);
        long now=l.getGameTime(),phase=phase(l.getOverworldClockTime());
        if(s.checked==Long.MIN_VALUE){s.checked=phase;s.setDirty();}
        if(s.active!=NONE&&(now>=s.ends||(!s.manual&&phase!=s.checked))){
            s.change(l,NONE,false);
            return;
        }
        if(phase>s.checked){
            s.checked=phase;s.setDirty();
            if(s.active==NONE&&!l.players().isEmpty()){
                var k=roll(phase,l.getRandom().nextInt(100));
                if(k!=NONE)s.change(l,k,false);
            }
        }
        if(s.active==NONE||now%10!=0)return;
        if(now%20==0)s.display(l);
        var chunks=new HashSet<Long>();
        for(var p:l.players()){
            if(!p.isAlive()||p.isSpectator())continue;
            boolean wave=now>=s.nextWave.getOrDefault(p.getUUID(),0L);
            if(wave)s.nextWave.put(p.getUUID(),now+1200);
            EventLife.pulse(l,p,s.active,s.epoch,now,wave,chunks);
        }
    }
    @SubscribeEvent public static void commands(RegisterCommandsEvent e){
        var root=Commands.literal("btevent");
        root.then(Commands.literal("status").executes(c->{
            var l=c.getSource().getServer().overworld();var s=data(l);
            c.getSource().sendSuccess(()->s.active==NONE?nameOf(NONE):Component.translatable("bt.event.status",nameOf(s.active),Math.max(0,(s.ends-l.getGameTime()+19)/20)),false);
            return 1;
        }));
        var start=Commands.literal("start").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        for(var k:values())if(k!=NONE)start.then(Commands.literal(k.key()).executes(c->{
            var l=c.getSource().getServer().overworld();data(l).change(l,k,true);return 1;
        }));
        root.then(start);
        root.then(Commands.literal("stop").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).executes(c->{
            var l=c.getSource().getServer().overworld();data(l).change(l,NONE,false);return 1;
        }));
        e.getDispatcher().register(root);
    }
}
