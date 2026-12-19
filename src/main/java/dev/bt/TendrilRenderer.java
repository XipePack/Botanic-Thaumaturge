package dev.bt;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;

final class TendrilRenderer {
    static final int SIDES=7,STEPS=24;
    static void draw(Herald h,float delta,PoseStack poses,SubmitNodeCollector buffers){
        int id=h.getEntityData().get(Herald.LASH);
        if(id<0)return;
        var target=h.level().getEntity(id);
        float age=h.tickCount-h.lashStart+delta;
        if(target==null||age<0||age>=ShadowStrike.END)return;
        var aim=target.getPosition(delta).subtract(h.getPosition(delta)).add(0,target.getBbHeight()*.52-.79,0);
        if(aim.lengthSqr()>625||aim.lengthSqr()<.01)return;
        var dir=aim.normalize();
        var side=dir.cross(Math.abs(dir.y)>.96?new Vec3(1,0,0):new Vec3(0,1,0)).normalize();
        var up=side.cross(dir).normalize();
        buffers.submitCustomGeometry(poses,net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(Meteor.id("textures/entity/shadow_lash.png")),(pose,out)->{
        double reach=ShadowStrike.reach(age);
        for(int sign:new int[]{-1,1}){
            Vec3[] last=null;
            for(int j=0;j<=STEPS;j++){
                double v=j/(double)STEPS,t=v*reach,wave=Math.sin(Math.PI*t);
                double theta=sign*1.9+6.6*t-age*.34;
                Vec3 middle=aim.scale(t).add(0,.79,0).add(side.scale(sign*.18*(1-t)+wave*.59*Math.cos(theta)))
                    .add(up.scale(wave*(.66*Math.sin(theta)-.12)));
                double radius=(.098*(1-v)+.014)*Math.min(1,reach*5);
                Vec3[] ring=new Vec3[SIDES];
                for(int s=0;s<SIDES;s++){
                    double a=s*2*Math.PI/SIDES+t*4;
                    ring[s]=middle.add(side.scale(radius*Math.cos(a))).add(up.scale(radius*Math.sin(a)));
                }
                if(last!=null)for(int s=0;s<SIDES;s++){
                    int next=(s+1)%SIDES;
                    float a=s/(float)SIDES,b=(s+1)/(float)SIDES,y=(j-1f)/STEPS,z=j/(float)STEPS;
                    vertex(out,pose,last[s],a,y);vertex(out,pose,last[next],b,y);
                    vertex(out,pose,ring[next],b,z);vertex(out,pose,ring[s],a,z);
                }
                last=ring;
            }
        }
        });
    }
    static void vertex(VertexConsumer out,PoseStack.Pose poses,Vec3 v,float u,float t){
        out.addVertex(poses,(float)v.x,(float)v.y,(float)v.z).setColor(255,255,255,240)
           .setUv(u,t).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xf000f0).setNormal(poses,0,1,0);
    }
}
