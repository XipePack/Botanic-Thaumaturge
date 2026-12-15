package dev.bt;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import velrondevs.botania.api.BotaniaClientCapabilities;
import velrondevs.botania.api.block.WandHUD;
import velrondevs.botania.client.core.helper.RenderHelper;
import velrondevs.botania.client.gui.HUDHandler;
import velrondevs.botania.common.item.ManaTabletItem;
import velrondevs.botania.registry.BotaniaItems;

@EventBusSubscriber(modid=Bridge.ID,value=Dist.CLIENT)
public final class DeviceClient {
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event){
        event.registerBlockEntityRenderer(Relay.TYPE.get(),context->new Spreader());
        event.registerBlockEntityRenderer(Machines.ENGINE.get(),ctx->new ArcaneRenderer<>());
        event.registerBlockEntityRenderer(Machines.TANK.get(),ctx->new ArcaneRenderer<>());
        event.registerBlockEntityRenderer(Resonator.OPTICS.get(),context->new FocusRenderer());
        event.registerBlockEntityRenderer(Resonator.TYPE.get(),context->new ResonanceRenderer());
        event.registerBlockEntityRenderer(Nexus.TYPE.get(),context->new Orbit());
    }
    @SubscribeEvent public static void hud(RegisterCapabilitiesEvent event){
        event.registerBlockEntity(BotaniaClientCapabilities.WAND_HUD,Relay.TYPE.get(),(be,side)->new SpreaderHud(be));
        event.registerBlockEntity(BotaniaClientCapabilities.WAND_HUD,Machines.ENGINE.get(),(be,side)->new Meter(be));
        event.registerBlockEntity(BotaniaClientCapabilities.WAND_HUD,Machines.TANK.get(),(be,side)->new Meter(be));
    }

    private static final class Spreader implements DeviceRenderer<Relay>{
        @Override public AABB getRenderBoundingBox(Relay relay){
            return new AABB(relay.getBlockPos()).inflate(.2);
        }
        @Override public void render(Relay relay,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
            var facing=net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;
            var state=relay.getBlockState();
            var pos=relay.getBlockPos();
            var goal=relay.destination!=null ? relay.destination : pos.relative(state.getValue(facing));
            var d=goal.subtract(pos);
            var aim=RelayAim.towards(d.getX(),d.getY(),d.getZ());
            var north=state.setValue(facing,net.minecraft.core.Direction.NORTH);
            pose.pushPose();
            pose.translate(.5,.5,.5);
            pose.mulPose(Axis.YP.rotation(aim.yaw()));
            pose.mulPose(Axis.XP.rotation(aim.pitch()));
            pose.translate(-.5,-.5,-.5);
            block(north,pose,buffers,light,overlay);
            pose.popPose();
        }
    }

    private record SpreaderHud(Relay relay) implements WandHUD {
        @Override public void renderHUD(GuiGraphicsExtractor g,Minecraft mc){
            int x=g.guiWidth()/2,y=g.guiHeight()/2;
            String title=relay.getBlockState().getBlock().getName().getString();
            var target=relay.destination;
            var level=relay.getLevel();
            var icon=ItemStack.EMPTY;
            if(target!=null && level!=null && level.hasChunkAt(target)
                && RelayTarget.accepts(level.getBlockEntity(target)))
                icon=new ItemStack(level.getBlockState(target).getBlock());
            String label=icon.isEmpty()?"":icon.getHoverName().getString();
            int half=5+Math.max(102,Math.max(mc.font.width(title),mc.font.width(label)+20))/2;
            RenderHelper.renderHUDBox(g,x-half,y+8,x+half,y+(icon.isEmpty()?29:49));
            velrondevs.botania.api.BotaniaAPIClient.instance().drawSimpleManaHUD(
                g,0x55ff55,relay.getCurrentMana(),relay.capacity(),title);
            if(!icon.isEmpty()){
                int start=x-(mc.font.width(label)+20)/2;
                g.item(icon,start,y+30);
                g.text(mc.font,label,start+20,y+34,0xff55ff55);
            }
        }
    }
    private record Meter(Machines machine) implements WandHUD {
        @Override public void renderHUD(GuiGraphicsExtractor g,Minecraft mc){
            int x=g.guiWidth()/2, y=g.guiHeight()/2;
            var block=new ItemStack(machine.getBlockState().getBlock());
            String title=block.getHoverName().getString();
            String mana=machine.getCurrentMana()+" / "+machine.getMaxMana();
            boolean basin=machine.kind==Machines.Kind.ESSENTIA_POOL;
            int half=Math.max(54,Math.max(mc.font.width(title),mc.font.width(mana))/2+5);
            String label="";
            int color=0x9b94bc, amount=0;
            if(basin && machine instanceof Machines.Reservoir tank){
                amount=tank.amount;
                if(tank.aspect!=null)color=tank.aspect.value().color() & 0xffffff;
                label=(tank.aspect==null?"—":tank.aspect.value().tag())+"  "+amount+" / "+MachineRules.ESSENCE;
                half=Math.max(half,mc.font.width(label)/2+5);
            }
            int arrowY=y+(basin?60:41);
            RenderHelper.renderHUDBox(g,x-half,y+8,x+half,arrowY+19);
            g.centeredText(mc.font,title,x,y+10,0xff51caff);
            g.centeredText(mc.font,mana,x,y+21,0xffe6f8ff);
            HUDHandler.renderManaBar(g,x-51,y+32,0x0095ff,1f,machine.getCurrentMana(),machine.getMaxMana());
            if(basin){
                g.centeredText(mc.font,label,x,y+40,0xfff0eafa);
                HUDHandler.renderManaBar(g,x-51,y+51,color,1f,amount,MachineRules.ESSENCE);
            }
            RenderHelper.drawTexturedModalRect(g,HUDHandler.manaBar,x-11,arrowY,machine.output?22:0,38,22,15);
            var tablet=new ItemStack(BotaniaItems.manaTablet);
            ManaTabletItem.setStackCreative(tablet);
            g.item(tablet,x-31,arrowY);
            g.item(block,x+15,arrowY);
        }
    }

    private static final class Orbit implements DeviceRenderer<Nexus> {
        @Override public AABB getRenderBoundingBox(Nexus altar){
            return new AABB(altar.getBlockPos()).inflate(.55,.95,.55);
        }
        @Override public void render(Nexus altar,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
            var inputs=altar.visibleInputs();
            var level=altar.getLevel();
            if(level==null)return;
            float age=level.getGameTime()-altar.finishTime+partial;
            boolean finish=age>=0 && age<12 && inputs.isEmpty();
            ArcaneRenderer.altar(altar,partial,pose,buffers,overlay,finish?age:-1);
            if(finish)inputs=altar.finishing;
            if(inputs.isEmpty())return;
            double ticks=(level.getGameTime()%4800+partial);
            for(int i=0;i<inputs.size();i++){
                double phase=2*Math.PI*i/inputs.size();
                double angle=phase+ticks*Math.PI/120;
                double radius=(.56+.035*Math.max(0,inputs.size()-3))*(finish?Math.max(0,1-age/10):1);
                pose.pushPose();
                pose.translate(.5+radius*Math.cos(angle),1.14+.066*Math.sin(ticks*Math.PI/32+phase)-(finish?.24*Math.min(age/10,1):0),
                    .5+radius*Math.sin(angle));
                pose.mulPose(Axis.YP.rotation((float)(-angle+ticks*Math.PI/60)));
                float scale=.73f*(finish?Math.max(0,1-age/10):1); pose.scale(scale,scale,scale);
                item(inputs.get(i),ItemDisplayContext.GROUND,light,overlay,pose,buffers,level,i);
                pose.popPose();
            }
        }
    }
}


