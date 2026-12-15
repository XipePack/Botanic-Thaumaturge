package dev.bt;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

final class CrystalRenderer implements ICurioRenderer {
    static final int[] COLORS={0xff374c,0xff9638,0xffed57,0x88fa50,0x27e3be,0x33bfff,0x6862ff,0xd559ff};
    static final double[] X={0,5,11,19,25,29,30},Y={4,-4,-1,2,6,12,16};
    public <S extends net.minecraft.client.renderer.entity.state.LivingEntityRenderState,M extends EntityModel<? super S>> void render(ItemStack stack,SlotContext slot,PoseStack pose,MultiBufferSource buffers,int light,S state,RenderLayerParent<S,M> parent,net.minecraft.client.renderer.entity.EntityRendererProvider.Context context,float yaw,float pitch){
        float time=state.ageInTicks,swing=state.walkAnimationPos,amount=state.walkAnimationSpeed;
        if(slot.entity().isInvisible()||!(parent.getModel() instanceof HumanoidModel<?> human))return;
        pose.pushPose();
        human.body.translateAndRotate(pose);
        pose.translate(0,0,.235);
        var m=new ArcaneRenderer.Mesh(pose,buffers,OverlayTexture.NO_OVERLAY);
        m.cube(0,4,0,3,4,1.8,0xc79952,1);
        m.cube(0,4,.9,1.8,2.4,.6,0xbd284d,1);
        double power=Math.sqrt((double)VisWings.charge(stack)/VisWings.CAP);
        for(int side:new int[]{-1,1}){
            pose.pushPose();
            pose.mulPose(Axis.YP.rotation(-side*.25f));
            for(int i=1;i<X.length;i++){
                double dx=X[i]-X[i-1],dy=Y[i]-Y[i-1],w=2.2-.26*i;
                pose.pushPose();
                pose.translate(side*(X[i]-dx/2)/16,(Y[i]-dy/2)/16,0);
                pose.mulPose(Axis.ZP.rotation((float)(side*Math.atan2(dy,dx))));
                m.cube(0,0,0,Math.hypot(dx,dy)+.7,w,w,0x211c30,1);
                m.cube(0,-w*.31,w*.5,Math.hypot(dx,dy),w*.23,.08,0x635266,1);
                pose.popPose();
            }
            for(int i=0;i<8;i++){
                double x=6.5+i*3.2;
                int j=1;while(X[j]<x)j++;
                double y=Y[j-1]+(x-X[j-1])*(Y[j]-Y[j-1])/(X[j]-X[j-1]);
                pose.pushPose();
                pose.translate(side*x/16,y/16,0);
                pose.mulPose(Axis.XP.rotation((float)(.085*Math.sin(time*.12+i)+.23*amount*Math.cos(swing+i*.2))));
                m.cube(0,.8,0,.65,2,.65,0xac7741,1);
                m.cube(0,1.6,0,1.35,.55,1.35,0xffd77f,1);
                double h=2.8+.65*Math.sin(i*.65);
                pose.translate(0,(h+1.6)/16,0);
                pose.mulPose(Axis.YP.rotation(time*.028f+i));
                double glow=.66+.25*power+(power>0?.09*Math.sin(time*.12-i):0);
                m.gem(.082,h/16,COLORS[i],COLORS[i],glow);
                m.gem(.084,.035,0xffffff,COLORS[i],glow);
                pose.popPose();
            }
            pose.popPose();
        }
        pose.popPose();
    }
}
