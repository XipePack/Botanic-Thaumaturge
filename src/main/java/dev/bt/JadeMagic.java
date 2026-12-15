package dev.bt;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.*;

@WailaPlugin
public final class JadeMagic implements IWailaPlugin {
    private static final Identifier UID=Identifier.fromNamespaceAndPath(Bridge.ID,"magic");
    public void register(IWailaCommonRegistration registration){
        var stats=new Stats();
        for(var type:new Class<?>[]{Nexus.class,Machines.class,Relay.class,ManaBloom.class})
            registration.registerBlockDataProvider(stats,type);
    }
    public void registerClient(IWailaClientRegistration registration){
        var view=new View();
        registration.registerBlockComponent(view,Nexus.Altar.class);
        registration.registerBlockComponent(view,Machines.Device.class);
        registration.registerBlockComponent(view,Relay.Emitter.class);
        registration.registerBlockComponent(view,ManaBloom.Plant.class);
    }
    private static final class Stats implements IServerDataProvider<BlockAccessor>{
        public Identifier getUid(){return UID;}
        static void mana(CompoundTag t,int n,int max){t.putInt("mana",n);t.putInt("max",max);}
        public void appendServerData(CompoundTag data,BlockAccessor a){
            var t=new CompoundTag();
            var entity=a.getBlockEntity();
            if(entity instanceof Nexus altar){
                mana(t,altar.getCurrentMana(),Nexus.CAP);
                t.putFloat("vis",altar.storedVis());
                t.putInt("inputs",altar.visibleInputs().size());
            }else if(entity instanceof Machines device){
                mana(t,device.getCurrentMana(),device.getMaxMana());
                if(device instanceof Machines.Reservoir tank && device.kind==Machines.Kind.ESSENTIA_POOL){
                    t.putInt("amount",tank.amount);
                    t.putString("aspect",tank.aspect==null?"—":tank.aspect.value().tag());
                    t.putInt("tint",tank.aspect==null?0x858094:tank.aspect.value().color());
                }
            }else if(entity instanceof Relay relay){
                mana(t,relay.getCurrentMana(),relay.capacity());
                if(relay.destination!=null)t.putString("target",relay.destination.toShortString());
            }else if(entity instanceof ManaBloom flower && a.getBlock() instanceof ManaBloom.Plant plant){
                switch(plant.kind){
                    case PREDATOR,CHRONO,REVIVAL -> {}
                    default -> mana(t,flower.mana,BloomRules.CAPACITY);
                }
                if((plant.kind==ManaBloom.Kind.BLOOD||plant.kind==ManaBloom.Kind.XP)&&flower.born>=0){
                    long age=a.getLevel().getGameTime()-flower.born;
                    t.putInt("seconds",Math.clamp((BloomRules.LIFE-age+19)/20,0,BloomRules.LIFE/20));
                }
            }
            data.put("bt_magic",t);
        }
    }
    private static final class View implements IBlockComponentProvider{
        public Identifier getUid(){return UID;}
        private static void bar(ITooltip tip,float fraction,String label,int tint){
            var part=snownee.jade.api.view.ProgressView.Part.of(Math.clamp(fraction,0f,1f),0xff000000|tint);
            tip.add(JadeUI.progress(new snownee.jade.api.view.ProgressView(part,Component.literal(label),JadeUI.progressStyle(),BoxStyle.nestedBox())));
        }
        public void appendTooltip(ITooltip tip,BlockAccessor a,IPluginConfig cfg){
            var t=a.getServerData().getCompoundOrEmpty("bt_magic");
            int max=t.getIntOr("max",0),mana=t.getIntOr("mana",0);
            if(max>0)bar(tip,(float)mana/max,mana+" / "+max,0x126bb1);
            if(!Float.isNaN(t.getFloatOr("vis",Float.NaN))){
                float v=t.getFloatOr("vis",0);
                bar(tip,v/100,"Vis  "+(int)v+" / 100",0x8851c9);
                tip.add(Component.translatable("bt.jade.inputs",t.getIntOr("inputs",0)));
            }
            if(t.getInt("amount").isPresent()){
                int n=t.getIntOr("amount",0);
                bar(tip,(float)n/MachineRules.ESSENCE,t.getStringOr("aspect","")+"  "+n+" / "+MachineRules.ESSENCE,t.getIntOr("tint",0));
            }
            if(t.getInt("seconds").isPresent()){
                int n=t.getIntOr("seconds",0);
                tip.add(Component.translatable("bt.jade.life",String.format(java.util.Locale.ROOT,"%d:%02d",n/60,n%60)));
            }
            if(t.getString("target").isPresent())tip.add(Component.translatable("bt.link.current",t.getStringOr("target","")));
        }
    }
}
