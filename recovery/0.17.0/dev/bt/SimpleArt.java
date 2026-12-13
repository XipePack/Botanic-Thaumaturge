package dev.bt;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import com.mojang.math.Axis;
import static java.lang.Math.*;
final class SimpleArt {
 static void render(Machines b,float partial,PoseStack p,MultiBufferSource src,int light,int overlay){
  if(b.kind==Machines.Kind.ESSENTIA_POOL||b.getLevel()==null)return;
  double t=b.getLevel().getGameTime()%36000+partial;
  double charge=max(0,min(1,(double)b.getCurrentMana()/max(1,b.getMaxMana())));
  double k=.8+.2*charge;
  ArcaneRenderer.Mesh m=new ArcaneRenderer.Mesh(p,src,overlay);
  p.pushPose();
  p.translate(.5,.625+.025*sin(t*.065),.5);
  p.mulPose(Axis.YP.rotation((float)(t*.022)));
  if(b.kind==Machines.Kind.AURA_STABILIZER){
   m.gem(.126,.25,0x9affbd,0x15936e,k);
   m.ring(.224,t*.018,.28,0xffda85);
  }else if(b.kind==Machines.Kind.MANA_CONDENSER){
   double r=.159+.009*sin(t*.095);
   for(int i=-4;i<4;i++){
    double a=i*PI/8,c=a+PI/8;
    m.band(r*cos(a),r*sin(a),r*cos(c),r*sin(c),i>=2?0xb4ffff:i>=0?0x59dbff:i>=-2?0x209af3:0x2245a8,k,12);
   }
  }else if(b.kind==Machines.Kind.VIS_CONVERTER){
   p.mulPose(Axis.ZP.rotation(.36f));
   m.gem(.142,.188,0xf0b0ff,0x8531d7,k);
  }else if(b.kind==Machines.Kind.ASTRAL_ACCUMULATOR){
   m.gem(.21,.302,0x3948ae,0x291963,k);
   for(int i=0;i<16;i++){
    double h=.19*sin(i*17.9),a=i*2.4,r=.21*(1-abs(h)/.302);
    double w=.26+.16*sin(i+t*.08);
    m.cube(16*r*cos(a),16*h,16*r*sin(a),w,w,w,i%3==0?0xffda87:0xb5eeff,1);
   }
  }
  p.popPose();
 }
 static void altar(Nexus b,float partial,PoseStack p,MultiBufferSource src,int overlay,float extra){
  if(b.getLevel()==null)return;
  double t=b.getLevel().getGameTime()%36000+partial;
  ArcaneRenderer.Mesh m=new ArcaneRenderer.Mesh(p,src,overlay);
  p.pushPose();p.translate(.5,.636,.5);
  m.ring(.273,t*.009,0,0xad70f7);
  p.mulPose(Axis.YP.rotationDegrees(45));
  for(int i=0;i<4;i++){
   p.mulPose(Axis.YP.rotationDegrees(90));
   m.cube(1.45,0,0,3.3,.08,.56,0xe9afff,.84+.16*sin(t*.07));
   m.cube(2.9,0,.78,.56,.08,1.6,0xbc7aff,1);
  }
  p.popPose();
 }
}
