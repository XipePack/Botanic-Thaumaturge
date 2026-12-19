package dev.bt;

import java.util.List;
import com.leclowndu93150.thaumaturge.api.golems.IGolemAPI;
import com.leclowndu93150.thaumaturge.api.golems.parts.*;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.registry.TTGolemTraits;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import velrondevs.botania.api.BotaniaAPI;

@EventBusSubscriber(modid=Bridge.ID)
public final class GolemModules {
    private static Identifier id(String key){return Identifier.fromNamespaceAndPath(Bridge.ID,key);}
    public enum Module implements IGolemPartAbility {
        HEART("mana_heart"), WINGS("elementium_wings"), SIGHT("astral_sight"),
        PLATING("noctalium_plating"), MAGNET("magnet"), REPAIR("vis_repair");

        public final String key;
        Module(String name){key="module_"+name;}
        public Item item(){return BuiltInRegistries.ITEM.getValue(id(key));}
        GolemAddon addon(){
            return new GolemAddon(List.of(id(key)),id("textures/item/"+key+".png"),null,
                List.of(GolemComponent.of(()->new ItemStack(item()))),this,
                switch(this){
                    case WINGS -> List.of(TTGolemTraits.FLYER);
                    case SIGHT -> List.of(TTGolemTraits.SCOUT);
                    default -> List.of();
                });
        }

        public void tick(IGolemAPI api){
            if(!(api.level() instanceof ServerLevel level))return;
            var e=api.asEntity();
            if(!e.isAlive())return;
            var pos=e.blockPosition();
            switch(this){
                case PLATING -> {
                    bonus(e.getAttribute(Attributes.ARMOR),6);
                    bonus(e.getAttribute(Attributes.KNOCKBACK_RESISTANCE),.5);
                }
                case HEART -> {
                    if(e.tickCount%40!=0 || e.getHealth()>=e.getMaxHealth())return;
                    var pool=BotaniaAPI.instance().getManaNetworkInstance().getClosestPool(pos,level,8);
                    if(pool==null || pool.getCurrentMana()<100 || !level.hasChunkAt(pool.getManaReceiverPos())
                       || !pool.getManaReceiverPos().closerThan(pos,8.01))return;
                    pool.receiveMana(-100);
                    e.heal(2);
                    level.sendParticles(ParticleTypes.HEART,e.getX(),e.getY()+1,e.getZ(),1,.12,.08,.12,0);
                }
                case REPAIR -> {
                    if(e.tickCount%60!=0 || e.getHealth()>=e.getMaxHealth())return;
                    if(AuraHelper.drainVis(level,pos,.5f,true)<.5f)return;
                    if(AuraHelper.drainVis(level,pos,.5f,false)<.5f)return;
                    e.heal(1);
                    level.sendParticles(ParticleTypes.HAPPY_VILLAGER,e.getX(),e.getY()+.8,e.getZ(),3,.2,.1,.2,0);
                }
                case MAGNET -> {
                    if(e.tickCount%4!=0)return;
                    for(var drop:level.getEntitiesOfClass(ItemEntity.class,e.getBoundingBox().inflate(6))){
                        if(!drop.isAlive() || drop.hasPickUpDelay() || drop.distanceToSqr(e)>36 ||
                           drop.distanceToSqr(e)<.64 || !e.hasLineOfSight(drop))continue;
                        var pull=e.position().add(0,.35,0).subtract(drop.position()).normalize();
                        drop.setDeltaMovement(drop.getDeltaMovement().scale(.45).add(pull.scale(.32)));
                        drop.hurtMarked=true;
                    }
                }
                default -> {} // Movement and detection use the native Flyer and Scout traits.
            }
        }
        private void bonus(AttributeInstance a,double amount){
            if(a!=null && !a.hasModifier(id(key)))
                a.addTransientModifier(new AttributeModifier(id(key),amount,AttributeModifier.Operation.ADD_VALUE));
        }
    }
    @SubscribeEvent public static void register(RegisterEvent event){
        event.register(Registries.ITEM,h->{for(var m:Module.values())h.register(id(m.key),new Item(new Item.Properties().setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM,id(m.key)))));});
        event.register(GolemAddon.REGISTRY_KEY,h->{for(var m:Module.values())h.register(id(m.key),m.addon());});
    }
    @SubscribeEvent public static void display(BuildCreativeModeTabContentsEvent event){
        if(event.getTabKey().identifier().equals(id("main")))for(var m:Module.values())event.accept(m.item());
    }
}