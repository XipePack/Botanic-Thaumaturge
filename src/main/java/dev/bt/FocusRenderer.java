package dev.bt;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.phys.AABB;
import static java.lang.Math.*;

final class FocusRenderer implements DeviceRenderer<PrismFocus> {
    public AABB getRenderBoundingBox(PrismFocus f){return new AABB(f.getBlockPos()).inflate(.95);}
    public void render(PrismFocus f,float partial,PoseStack p,MultiBufferSource buffers,int light,int overlay){
        boolean link=f.getBlockState().is(Resonator.GUIDE.get());
        float t=(f.getLevel()==null?0:f.getLevel().getGameTime()%36000)+partial;
        t+=Math.floorMod(f.getBlockPos().hashCode(),97);
        var m=new ArcaneRenderer.Mesh(p,buffers,overlay);
        p.pushPose();
        p.translate(.5,link?.5:.62+.045*sin(t*.064),.5);
        p.pushPose();
        p.mulPose(Axis.YP.rotation(t*.024f));
        if(link){
            m.ring(.35,t*.028,1.08,0xffcf73);
            m.ring(.30,-t*.032,-1.08,0x68fff9);
            m.gem(.155,.265,0xecffff,0x77deff,1);
            for(int i=0;i<4;i++){
                p.mulPose(Axis.YP.rotationDegrees(90));
                p.pushPose();p.translate(.32,.08*sin(t*.08+i*PI/2),0);
                m.gem(.045,.085,0xffefb9,0xc979e9,1);p.popPose();
            }
        }else{
            m.band(0,-.335,.155,-.09,0x6b44d5,1,6);
            m.band(.155,-.09,.135,.145,0x3c9eee,1,6);
            m.band(.135,.145,0,.33,0x96fff9,1,6);
            m.band(.157,-.091,.156,-.076,0xa4fcff,1,6);
            for(int i=0;i<6;i++){
                p.mulPose(Axis.YP.rotationDegrees(60));
                p.pushPose();p.translate(.25,.135*sin(t*.052+i*PI/3),0);
                m.gem(.029,.069,0xc6ffff,0x9670ef,1);p.popPose();
            }
        }
        p.popPose();
        soft(m);
        flare(m,t,link?0xffdda0:0xc07dff,link?.74:1.04);
        p.popPose();
    }
    static void soft(ArcaneRenderer.Mesh m){
        m.v=m.buffers.getBuffer(net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucentEmissive(ArcaneRenderer.WHITE));
    }
    static void pt(ArcaneRenderer.Mesh m,double x,double y,int color,int alpha){
        m.alpha=alpha;m.point(x,y,0,color,1,.5,.5);
    }
    static void flare(ArcaneRenderer.Mesh m,float t,int color,double radius){
        var p=m.p;p.pushPose();
        p.mulPose(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
        p.mulPose(Axis.ZP.rotation(t*.006f));
        for(int i=0;i<16;i++){
            p.mulPose(Axis.ZP.rotationDegrees(22.5f));
            double h=radius*(.75+.21*cos(i*7.7+t*.048))*(i%2==0?1:.6);
            double w=h*(i%3==0?.14:.062);
            pt(m,-.016,0,0xffffff,132);pt(m,.016,0,0xffffff,132);
            pt(m,w,h,color,0);pt(m,-w,h,color,0);
            pt(m,0,0,color,102);pt(m,.135,.33,color,0);
            pt(m,0,.36,color,0);pt(m,-.135,.33,color,0);
        }
        p.popPose();m.alpha=255;
    }
}
