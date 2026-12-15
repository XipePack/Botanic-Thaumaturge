package dev.bt;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.world.phys.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import velrondevs.botania.common.item.WandOfTheForestItem;

@EventBusSubscriber(modid=Bridge.ID,value=Dist.CLIENT)
public final class Ranges {
    @SubscribeEvent public static void draw(RenderLevelStageEvent.AfterTranslucentParticles e){
        
        var mc=Minecraft.getInstance();
        if(mc.level==null || mc.player==null || !mc.player.isHolding(i->i.getItem() instanceof WandOfTheForestItem)
            || !(mc.hitResult instanceof BlockHitResult h) || h.getType()!=HitResult.Type.BLOCK)return;
        var p=h.getBlockPos();
        var block=mc.level.getBlockState(p).getBlock();
        if(!(block instanceof ManaBloom.Plant || block instanceof Bridge.Bloom))return;
        var pose=e.getPoseStack();
        var cam=mc.gameRenderer.getMainCamera().position();
        pose.pushPose();
        pose.translate(p.getX()-cam.x,p.getY()-cam.y,p.getZ()-cam.z);
        var src=mc.renderBuffers().bufferSource();
        var v=src.getBuffer(net.minecraft.client.renderer.rendertype.RenderTypes.lines());
        class Outline {
            int color=0x65eeff;
            void box(double a,double b,double c,double d,double f,double g){
                var bounds=new AABB(a,b,c,d,f,g).inflate(.006);
                net.minecraft.world.phys.shapes.Shapes.create(bounds).forAllEdges((x,y,z,xx,yy,zz)->{
                    var normal=new org.joml.Vector3f((float)(xx-x),(float)(yy-y),(float)(zz-z)).normalize();
                    v.addVertex(pose.last(),(float)x,(float)y,(float)z).setColor(color|0xd9000000).setNormal(pose.last(),normal.x,normal.y,normal.z).setLineWidth(1.5f);
                    v.addVertex(pose.last(),(float)xx,(float)yy,(float)zz).setColor(color|0xd9000000).setNormal(pose.last(),normal.x,normal.y,normal.z).setLineWidth(1.5f);
                });
            }
            void rows(int radius,boolean transfer){
                for(int z=-radius;z<=radius;z++){
                    int x=transfer?radius-Math.abs(z):(int)Math.sqrt(radius*radius-z*z);
                    box(-x,.03,z,x+1,.04,z+1);
                }
            }
        }
        var o=new Outline();
        if(block instanceof ManaBloom.Plant plant){
            if(mc.player.isShiftKeyDown())o.rows(3,true);
            else {
                o.color=FlowerDust.palette(plant.kind,true);
                switch(plant.kind){
                    case BLOOD,XP,BOTH -> {double r=plant.large?5:2.5;o.box(.5-r,-2,.5-r,.5+r,3,.5+r);}
                    case RED,ANCIENT,HEART,LILY,PREDATOR -> {
                        o.box(-4,-2,-4,5,3,5);
                        if(plant.kind==ManaBloom.Kind.LILY){o.color=0x98ff88;o.box(-2,-2,-2,3,3,3);}
                    }
                    case CHRONO -> o.box(-2,-1,-2,3,2,3);
                    case VOID -> o.box(-.5,-.5,-.5,1.5,1.5,1.5);
                    case REVIVAL -> o.rows(5,false);
                    case ESSENTIA,ROSE -> {for(var dir:net.minecraft.core.Direction.values()){
                        int x=dir.getStepX(),y=dir.getStepY(),z=dir.getStepZ();o.box(x,y,z,x+1,y+1,z+1);}}
                    case VIS,FLUX,PURE -> {int x=-(p.getX()&15),z=-(p.getZ()&15);o.box(x,.03,z,x+16,.04,z+16);}
                    default -> o.rows(3,true);
                }
            }
        }else if(BuiltInRegistries.BLOCK.getKey(block).getPath().contains("thistle"))o.rows(4,false);
        else o.box(-.5,-.5,-.5,1.5,1.5,1.5);
        pose.popPose();
        src.endBatch(net.minecraft.client.renderer.rendertype.RenderTypes.lines());
    }
}
