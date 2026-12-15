package dev.bt;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import java.util.*;

interface DeviceRenderer<T extends BlockEntity> extends BlockEntityRenderer<T,DeviceRenderer.Frame> {
    interface Draw { void submit(PoseStack pose,SubmitNodeCollector out); }
    final class Frame extends BlockEntityRenderState implements MultiBufferSource {
        final List<Draw> draws=new ArrayList<>();
        final Map<RenderType,Mesh> meshes=new LinkedHashMap<>();
        public VertexConsumer getBuffer(RenderType type) {
            return meshes.computeIfAbsent(type,t->new Mesh());
        }
    }
    // Local geometry is recorded during extraction. No world access from the draw thread.
    final class Mesh implements VertexConsumer {
        float[] data=new float[512];
        int offset=-12;
        public VertexConsumer addVertex(float x,float y,float z){
            offset+=12;
            if(offset+12>data.length)data=Arrays.copyOf(data,data.length*2);
            data[offset]=x;data[offset+1]=y;data[offset+2]=z;return this;
        }
        public VertexConsumer setColor(int r,int g,int b,int a){return setColor(a<<24|r<<16|g<<8|b);}
        public VertexConsumer setColor(int rgba){data[offset+3]=Float.intBitsToFloat(rgba);return this;}
        public VertexConsumer setUv(float u,float v){data[offset+4]=u;data[offset+5]=v;return this;}
        public VertexConsumer setUv1(int u,int v){data[offset+6]=u;data[offset+7]=v;return this;}
        public VertexConsumer setUv2(int u,int v){data[offset+8]=u;data[offset+9]=v;return this;}
        public VertexConsumer setNormal(float x,float y,float z){data[offset+10]=Float.intBitsToFloat((Math.round(x*127)&255)|((Math.round(y*127)&255)<<8)|((Math.round(z*127)&255)<<16));return this;}
        public VertexConsumer setLineWidth(float w){data[offset+11]=w;return this;}
        void draw(PoseStack.Pose pose,VertexConsumer v){
            for(int i=0;i<=offset;i+=12){
                int n=Float.floatToRawIntBits(data[i+10]);
                v.addVertex(pose,data[i],data[i+1],data[i+2]).setColor(Float.floatToRawIntBits(data[i+3]))
                 .setUv(data[i+4],data[i+5]).setUv1((int)data[i+6],(int)data[i+7]).setUv2((int)data[i+8],(int)data[i+9])
                 .setNormal(pose,(byte)n/127f,(byte)(n>>8)/127f,(byte)(n>>16)/127f);
            }
        }
    }
    default Frame createRenderState(){return new Frame();}
    default void extractRenderState(T block, Frame state,float partial,Vec3 camera,ModelFeatureRenderer.CrumblingOverlay overlay){
        BlockEntityRenderState.extractBase(block,state,overlay);
        state.draws.clear();state.meshes.clear();
        render(block,partial,new PoseStack(),state,state.lightCoords,OverlayTexture.NO_OVERLAY);
    }
    void render(T block,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay);
    default void submit(Frame state,PoseStack pose,SubmitNodeCollector out,CameraRenderState camera){
        for(var draw:state.draws)draw.submit(pose,out);
        state.meshes.forEach((type,mesh)->{if(mesh.offset>=0)out.submitCustomGeometry(pose,type,mesh::draw);});
    }
    default void block(BlockState state,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var model=new BlockModelRenderState();
        Minecraft.getInstance().getBlockModelResolver().update(model,state,BlockDisplayContext.create());
        var transform=new Matrix4f(pose.last().pose());
        ((Frame)buffers).draws.add((p,out)->{p.pushPose();p.mulPose(transform);model.submit(p,out,light,overlay,0);p.popPose();});
    }
    default void item(ItemStack stack,ItemDisplayContext context,int light,int overlay,PoseStack pose,MultiBufferSource buffers,Level level,int seed){
        var model=new ItemStackRenderState();
        Minecraft.getInstance().getItemModelResolver().updateForTopItem(model,stack,context,level,null,seed);
        var transform=new Matrix4f(pose.last().pose());
        ((Frame)buffers).draws.add((p,out)->{p.pushPose();p.mulPose(transform);model.submit(p,out,light,overlay,0);p.popPose();});
    }
}
