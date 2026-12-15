package dev.bt;
import java.util.*;

class FaunaDesign {
    record Joint(String name,String parent,float x,float y,float z,float pitch,float yaw,float roll){}
    record Box(String parent,int u,int v,int material,float x,float y,float z,int w,int h,int d,float pitch,float yaw,float roll){}
    final List<Joint> joints=new ArrayList<>();
    final List<Box> boxes=new ArrayList<>();
    int u,v,row;
    void joint(String name,String parent,float x,float y,float z,float pitch,float yaw,float roll){
        joints.add(new Joint(name,parent,x,y,z,pitch,yaw,roll));
    }
    void b(String parent,int material,float x,float y,float z,int w,int h,int d,float... angles){
        int width=2*(w+d),height=h+d;
        if(u+width>256){u=0;v+=row+1;row=0;}
        if(v+height>256)throw new IllegalStateException("Atlas overflow");
        boxes.add(new Box(parent,u,v,material,x,y,z,w,h,d,
            angles.length>0?angles[0]:0,angles.length>1?angles[1]:0,angles.length>2?angles[2]:0));
        row=Math.max(row,height);u+=width+1;
    }
    static final String R="root";
    FaunaDesign(){}
    FaunaDesign(String id){
        switch(id){
            case "mana_eater" -> medusa();
            case "tainted_ent" -> elder();
            case "astral_guardian" -> owl();
            case "blood_maw" -> bloom();
            case "void_wanderer" -> shade();
            default -> throw new IllegalArgumentException(id);
        }
    }

    void medusa(){
        b(R,0,0,13,0,12,5,10);
        b(R,1,0,10,0,10,3,9);
        b(R,2,0,8,0,6,2,6);
        b(R,6,0,15,0,13,1,11);
        b(R,3,0,16,0,9,2,8);
        b(R,4,0,13,-5.24f,5,5,2,0,0,.785f);
        b(R,8,0,13,-6.12f,3,3,1,0,0,.785f);
        b(R,0,0,13,-6.74f,1,3,1);
        for(int s:new int[]{-1,1}){
            joint("fin"+s,R,5*s,12,0,0,0,.35f*s);
            String a="fin"+s;
            for(int j=0;j<3;j++){
                b(a,j==0?6:2,s*(4-j),-1+j,2*j-3,9-2*j,2,2,0,0,-s*.2f);
                b(a,4,s*(8-2*j),-2+j,2*j-3,2,1,2);
            }
            b(R,6,s*4,11,-4.18f,4,1,2,0,0,-s*.42f);
            b(R,3,s*3,7,-1,1,5,1,0,0,s*.48f);
            b(R,8,s*4,5,-1,1,1,1);
        }
        for(int i=0;i<6;i++){
            float a=(float)(i*Math.PI/3);
            String tail="tail"+i;
            joint(tail,R,3*(float)Math.cos(a),16,3*(float)Math.sin(a),0,0,0);
            b(tail,1,0,2,0,2,4,2);
            b(tail,3,0,4,0,1,2+i%3,1);
            b(tail,4,0,5+i%3,0,1,2,1);
        }
    }

    void elder(){
        b(R,0,0,5,1,13,10,10,-.18f);
        b(R,1,0,-3,0,18,14,12,.26f);
        b(R,2,0,-7,4,21,8,12,.32f);
        for(int i=-2;i<=2;i++){
            b(R,i%2==0?1:0,i*3,0,-6,3,14-Math.abs(i)*2,3,.2f,0,-i*.13f);
            b(R,5,i*4,-11,4,6,4+(i+2)%3,9,0,0,i*.16f);
        }
        b(R,3,0,0,-8,4,4,2,0,0,.785f);
        b(R,8,0,0,-9,2,2,1,0,0,.785f);
        joint("head",R,0,-5,-6,0,0,0);
        String h="head";
        b(h,0,0,-2,-2,11,9,7);
        b(h,1,0,-5,-3,13,4,7);
        b(h,2,0,-2,-6,2,6,3);
        b(h,0,0,1,-6,7,2,1);
        for(int s:new int[]{-1,1}){
            b(h,4,2.7f*s,-2,-6,3,2,1,0,0,-s*.3f);
            b(h,2,3*s,-3.5f,-7,6,2,2,0,0,-s*.32f);
            b(h,1,5*s,-1,-5,2,7,3,0,0,s*.16f);
            b(h,7,3*s,1,-7,1,3,1,0,0,s*.22f);
            b(h,1,s*6,-8,0,3,8,3,0,0,s*.55f);
            b(h,2,s*8,-13,0,2,5,2,0,0,-s*.1f);
            b(h,1,s*10,-11,0,5,2,2,0,0,-s*.5f);
            b(h,5,s*10,-13,0,6,3,5);
            b(h,5,s*6,-15,0,4,2,4);
            for(int i=0;i<2;i++)b(h,i==0?5:1,s*(1+2*i),4-i,-5,2,6-2*i,2,.22f,0,-s*.18f);
            String arm="arm"+s,leg="leg"+s;
            joint(arm,R,s*11,-6,0,0,0,-s*.14f);
            b(arm,1,0,4,0,6,13,7);
            b(arm,0,0,13,-1,8,10,8,.15f);
            b(arm,2,0,15,-2,9,3,9,.15f);
            for(int j=-1;j<=1;j++)b(arm,1,j*3,20,-3,2,6-Math.abs(j),4,.24f);
            b(arm,5,0,-1,1,10,5,10,0,0,s*.2f);
            if(s==1){
                for(int j=0;j<3;j++){
                    b(arm,3,2*j-2,-5-j,0,2,6+2*j,3,0,0,j*.3f);
                    b(arm,4,3*j-2,-8-2*j,0,2,1,2);
                }
            }else{
                for(int j=0;j<3;j++){
                    b(arm,7,-4,-1-2*j,-2+j,2,3+j,2);
                    b(arm,6,-5,-3-2*j,-2+j,6-j,2,5);
                }
            }
            joint(leg,R,5*s,9,1,0,0,0);
            b(leg,0,0,6,0,6,13,7);
            b(leg,1,0,11,-1,8,6,9);
            for(int j=-1;j<=1;j++)b(leg,2,3*j,13,-4,3,4,7,.16f,j*-.2f,0);
        }
    }

    void owl(){
        b(R,0,0,6,0,9,11,6);
        b(R,1,0,2,0,12,6,8);
        b(R,6,0,8,0,10,2,7);
        b(R,6,0,3,-5,5,5,2,0,0,.785f);
        b(R,4,0,3,-6,3,3,1,0,0,.785f);
        joint("head",R,0,0,0,0,0,0);
        joint("halo",R,0,-3,6,0,0,0);
        String h="head";
        b(h,0,0,-4,0,10,8,8);
        b(h,6,0,-2,-5,2,4,3,.28f,0,0);
        b(h,8,0,-7,-5,2,2,1,0,0,.785f);
        for(int j=0;j<12;j++){
            float a=j*.523599f;
            b("halo",j%3==0?4:6,(float)Math.cos(a)*10,(float)Math.sin(a)*10,0,1,j%3==0?3:5,1,0,0,a);
        }
        for(int s:new int[]{-1,1}){
            b(h,7,s*3,-4,-4,5,5,2,0,0,.45f*s);
            b(h,0,s*3,-4,-5,4,3,1,0,0,-.28f*s);
            b(h,4,s*3,-4,-5.7f,2,2,1);
            b(h,6,s*4,-6,-6,8,1,1,0,0,-s*.46f);
            b(h,1,s*5,-8,0,3,7,4,0,0,s*.48f);
            b(h,3,s*7,-11,0,2,3,2,0,0,s*.48f);
            String arm="arm"+s,wing="wing"+s,leg="leg"+s;
            joint(arm,R,s*7,1,0,0,0,0);
            b(arm,1,0,4,0,3,10,4);
            b(arm,6,0,1,0,5,2,6);
            b(arm,7,0,8,-1,4,5,5);
            b(arm,6,0,10,-1,5,1,6);
            b(arm,0,0,12,-2,3,3,3);
            joint(wing,R,5*s,3,4,0,0,s*.2f);
            b(wing,6,s*6,-3,0,15,2,2,0,0,-s*.63f);
            for(int i=0;i<5;i++){
                b(wing,i%2==0?7:2,s*(3+3*i),4-i*2,1+i*.36f,3,15-i,2,0,0,-s*.31f);
                b(wing,3,s*(5+3*i),11-i*2.5f,1+i*.36f,2,3,2,0,0,-s*.31f);
            }
            joint(leg,R,2.6f*s,10,0,0,0,0);
            b(leg,1,0,5,0,4,10,4);
            b(leg,6,0,10,0,4,2,5);
            b(leg,0,0,12,-1,4,4,6);
            b(R,2,s*4,12,.10f,4,7,7,0,0,-s*.21f);
            b(R,6,s*5,15,-.09f,4,1,7,0,0,-s*.21f);
        }
    }

    void bloom(){
        b(R,1,0,19,0,2,10,2);
        b(R,5,0,21,0,5,4,5);
        joint("bud",R,0,13,0,0,0,0);
        joint("mouth",R,0,14,0,0,0,0);
        b("bud",6,0,-1,0,5,3,5);
        b("bud",7,0,-3,0,3,2,3);
        b("mouth",0,0,0,0,9,7,6);
        b("mouth",4,0,0,-4,4,3,2);
        b("mouth",0,0,0,-5,1,3,1);
        for(int i=0;i<8;i++){
            float a=i*.785398f;
            String leaf="leaf"+i,petal="petal"+i,lip="lip"+i;
            joint(leaf,R,0,23,0,0,a,0);
            b(leaf,i%2==0?1:5,0,-2,-4,3,2,7,-.45f);
            b(leaf,5,0,-4,-7,2,1,3,-.6f);
            joint(petal,"bud",0,0,0,0,a,0);
            b(petal,i%2==0?2:6,0,-1,-3,3,4,2,.36f);
            b(petal,2,0,-3,-4,2,2,1,.44f);
            joint(lip,"mouth",0,0,0,0,0,a);
            b(lip,i%2==0?6:2,0,-5,-1,4,6,3,-.5f);
            b(lip,2,0,-8,1,2,3,2,-.55f);
        }
        for(int s:new int[]{-1,1}){
            String jaw="jaw"+s;
            joint(jaw,"mouth",0,0,1,0,0,0);
            b(jaw,2,0,s*3,-5,11,4,9);
            b(jaw,0,0,s*1.3f,-5,10,1,8);
            b(jaw,6,0,s*3,-10,10,2,2);
            for(int i=-2;i<=2;i++)b(jaw,7,2*i+(s==1?.5f:0),s*.1f,-9,1,Math.abs(i)==2?4:2,1,0,0,i*s*.15f);
        }
    }

    void shade(){
        b(R,0,0,0,0,8,15,5);
        b(R,1,0,-5,0,12,6,6);
        b(R,2,0,-7,0,14,3,8);
        b(R,6,0,-5,-4,4,4,1,0,0,.785f);
        b(R,4,0,-5,-5,2,2,1,0,0,.785f);
        joint("head",R,0,-8,0,0,0,0);
        String h="head";
        b(h,0,0,-4,0,8,9,8);
        b(h,1,0,-8,0,10,3,10);
        b(h,2,0,-10,1,6,2,7);
        b(h,7,0,-4,-5,5,7,2);
        b(h,7,0,0,-5,3,2,2);
        b(h,0,0,-4,-6,2,6,1);
        b(h,8,0,-4,-6.7f,1,4,1);
        for(int i=0;i<7;i++){
            float angle=i*.8976f;
            String strip="strip"+i;
            joint(strip,R,4*(float)Math.sin(angle),4,3*(float)Math.cos(angle),0,angle,0);
            int length=11+(i*7%8);
            b(strip,i%2==0?1:0,0,length*.5f,1,4,length,2,.15f);
            b(strip,2,0,length,2,3,3,2,.15f);
            b(strip,3,0,length+2,2,1,2,1);
        }
        for(int s:new int[]{-1,1}){
            b(h,1,s*4,-4,-3,2,9,6,0,0,-s*.13f);
            b(h,6,s*4,-7,-5,2,6,2,0,0,s*.65f);
            b(h,7,s*7,-10,-4,2,6,2,0,0,s*.38f);
            b(h,7,s*8,-14,-4,1,4,1,0,0,-s*.12f);
            String arm="arm"+s;
            joint(arm,R,7*s,-6,0,0,0,0);
            b(arm,2,0,0,0,5,3,6,0,0,s*.38f);
            b(arm,0,0,4,0,2,8,3);
            b(arm,6,0,8,0,4,2,4);
            b(arm,1,0,13,-1,3,8,3,.2f);
            b(arm,3,0,16,-2,4,1,4);
            for(int j=-1;j<=1;j++)b(arm,7,j*1.5f,19,-3,1,5-Math.abs(j),1,.38f,0,-j*.13f);
            for(int i=0;i<3;i++){
                String shard="shard"+s+"_"+i;
                joint(shard,R,s*(11+i),-7+i*5,1,0,0,s*.65f);
                b(shard,i==0?3:2,0,0,0,3,3,2);
                b(shard,4,0,0,-1,1,1,1);
            }
        }
    }
}

