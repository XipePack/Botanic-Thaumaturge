package dev.bt;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class ResonanceRenderer implements DeviceRenderer<Resonator> {
    static final int[] COLOR={0xff465a,0xffbb39,0x33ffb1,0x9990ff};
    public AABB getRenderBoundingBox(Resonator r){return new AABB(r.getBlockPos()).inflate(r.active?5.5:1);}
    public void render(Resonator r,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        boolean altar=r.getBlockState().is(Resonator.ALTAR.get());
        if(r.item.isEmpty()&&!altar)return;
        var level=r.getLevel();
        float t=(level==null?0:level.getGameTime()%36000)+partial;
        pose.pushPose();
        pose.translate(.5,0,.5);
        if(!r.item.isEmpty()){
            pose.pushPose();
            pose.translate(0,(altar?1.32:1.28)+.055*Math.sin(t*.075),0);
            pose.mulPose(Axis.YP.rotation(t*.035f));
            float size=altar?1.45f:1;
            pose.scale(size,size,size);
            item(r.item,ItemDisplayContext.GROUND,0xf000f0,overlay,pose,buffers,level,0);
            pose.popPose();
        }
        if(altar){
            var m=new ArcaneRenderer.Mesh(pose,buffers,overlay);
            pose.pushPose();pose.translate(0,.84,0);
            m.ring(.42,t*.016,0,r.charging?0x4af5ff:0xff9b54);
            pose.popPose();
            if(r.active){
                pose.pushPose();pose.translate(0,.035,0);
                m.ring(1.7,t*.017,0,0x87ddff);m.ring(1.82,-t*.009,0,0xc794ff);pose.popPose();
                FocusRenderer.soft(m);
                pose.pushPose();pose.translate(0,1.32,0);
                FocusRenderer.flare(m,t,0xa0eaff,1.26);pose.popPose();
                pose.translate(0,4.5,0);
                for(int i=0;i<4;i++){
                    var d=ResonanceRules.TOWERS[i];
                    beam(pose,m,d[0],-.88f,d[1],COLOR[i],t+i*12);
                }
                beam(pose,m,0,-3.15f,0,0xfffaff,t);
            }
        }
        pose.popPose();
    }
    // Crossed ribbons fade to transparent at both edges. The bright pulse moves inward.
    void beam(PoseStack pose,ArcaneRenderer.Mesh m,float x,float y,float z,int color,float t){
        pose.pushPose();
        var v=new Vector3f(x,y,z);
        float h=v.length();
        pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0,1,0),v.normalize()));
        boolean down=x==0&&z==0;
        double phase=(t%54)/54.;
        double pulse=down?phase:1-phase;
        double width=(down?.22:.148)*(1+.055*Math.sin(t*.14));
        for(int plane=0;plane<3;plane++){
            pose.mulPose(Axis.YP.rotationDegrees(60));
            for(int side=-1;side<=1;side+=2){
                strip(m,0,h,width*side,color,74,74);
                strip(m,0,h,width*side*.4,color,145,145);
                strip(m,0,h,width*side*.10,0xffffff,195,195);
                double mid=h*pulse;
                int a=(int)(178*Math.sin(Math.PI*pulse));
                strip(m,Math.max(0,mid-.53),mid,width*side*.65,0xfffaff,0,a);
                strip(m,mid,Math.min(h,mid+.53),width*side*.65,0xfffaff,a,0);
            }
        }
        pose.popPose();
    }
    void strip(ArcaneRenderer.Mesh m,double a,double b,double width,int color,int start,int end){
        FocusRenderer.pt(m,0,a,color,start);FocusRenderer.pt(m,width,a,color,0);
        FocusRenderer.pt(m,width,b,color,0);FocusRenderer.pt(m,0,b,color,end);
    }
}

