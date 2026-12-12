package dev.bt;
import java.awt.*;
import java.awt.image.*;
import java.util.*;
import java.io.*;
import javax.imageio.ImageIO;
import dev.bt.FaunaDesign.*;

class Art151 {
 static BufferedImage atlas,light,scene=new BufferedImage(1500,452,1);
 static double[] depth=new double[1500*452];
 static String[] ids={"mana_eater","tainted_ent","astral_guardian","blood_maw","void_wanderer"};
 static String[] colors={
 "210f42 49267e 8c4ac9 1699cf 50efff 439fc9 eb9ccc f6e0ff dbffff",
 "311928 683c36 9c6241 a23cc8 f4a0fc 475e36 e26546 e5bd7c fff19e",
 "101832 263575 547ec4 38acce 72f9ff 437b93 edb75d c0dbef edffff",
 "300c28 2a5547 c6294a b8345b ffad31 629337 ff6744 ffe8bf ffffc1",
 "0e0a1f 291940 513174 963dd8 a342f6 592583 b27c68 e6d3bc ff58c9"};
 static String[] labels={"Пожиратель маны","Заражённый древень","Астральный страж","Кровоцвет","Пустотный странник"};
 static Random rng=new Random(412);
 static int n;
 static int shade(int rgb,double f){
    int r=rgb>>16&255,g=rgb>>8&255,b=rgb&255;
    return 0xff000000|(int)Math.min(255,r*f)<<16|(int)Math.min(255,g*f)<<8|(int)Math.min(255,b*f);
 }
 static void face(Box b,int u,int v,int w,int h){
    int m=b.material(),rgb=Integer.parseInt(colors[n].split(" ")[m],16);
    for(int x=0;x<w;x++){
        double bark=n==1&&m<3?(rng.nextDouble()-.5)*.36:0;
        for(int y=0;y<h;y++){
            double f=1.04-.23*y/h+bark+(rng.nextDouble()-.5)*.11;
            if(y==0)f+=.21;
            if((x==0||x==w-1)&&w>=3)f-=.13;
            if(y==h-1&&h>2)f-=.18;
            if(m==5&&rng.nextInt(5)==0)f+=.26;
            if(n==4&&m<=2&&h>=9&&y>h-6&&Math.abs(2*x-w+1)==(h-y-1))f+=.65;
            if(n==2&&w>2&&h>=6&&m!=0&&(y==h-3||x==w/2&&y==h-4))f*=.64;
            if(n==3&&m==2&&x==w/2)f+=.24;
            if(n==0&&m==2&&(x+y)%5==0)f+=.24;
            if(m==6&&y==0)f+=.15;
            int pixel=shade(rgb,f);
            atlas.setRGB(b.u()+u+x,b.v()+v+y,pixel);
            if(m==4||m==8)light.setRGB(b.u()+u+x,b.v()+v+y,shade(pixel,.65));
        }
    }
 }
 static void paint(Box b){
    int w=b.w(),d=b.d(),h=b.h();
    face(b,d,0,w,d);face(b,d+w,0,w,d);
    face(b,0,d,d,h);face(b,d,d,w,h);face(b,d+w,d,d,h);face(b,d+w+d,d,w,h);
 }
 record V(double x,double y,double z){
    V turn(double a,double b,double c,double X,double Y,double Z){
        double j=y*Math.cos(a)-z*Math.sin(a),k=y*Math.sin(a)+z*Math.cos(a);
        double i=x*Math.cos(b)+k*Math.sin(b);
        return new V(X+i*Math.cos(c)-j*Math.sin(c),Y+i*Math.sin(c)+j*Math.cos(c),Z+k*Math.cos(b)-x*Math.sin(b));
    }
 }
 static Map<String,Joint> joints=new HashMap<>();
 static boolean closed;
 static V project(Box b,V p){
    p=p.turn(b.pitch(),b.yaw(),b.roll(),b.x(),b.y(),b.z());
    for(String name=b.parent();!name.equals("root");){
        var j=joints.get(name);
        double a=j.pitch(),c=j.roll();
        if(name.startsWith("jaw"))a=name.endsWith("-1")?-.46:.46;
        if(name.equals("mouth"))a=-.35;
        if(name.startsWith("arm"))c+=name.endsWith("-1")?.10:-.10;
        p=p.turn(a,j.yaw(),c,j.x(),j.y(),j.z());
        name=j.parent();
    }
    double scale=closed?5:new double[]{8.7,6.75,6.22,10.0,6.65}[n];
    double angle=n==3?.35:.32;
    double x=p.x*Math.cos(angle)+p.z*Math.sin(angle),z=-p.x*Math.sin(angle)+p.z*Math.cos(angle);
    return new V(150+n*300+x*scale+(closed?94:n==3?-15:0),355+(p.y-24-z*.17)*scale-(n==0?50:n==3&&!closed?45:0),z+p.y*.17);
 }
 static void quad(Box b,V p,V q,V r,int u,int v,int w,int h,double lum){
    p=project(b,p);q=project(b,q);r=project(b,r);
    double ax=q.x-p.x,ay=q.y-p.y,bx=r.x-p.x,by=r.y-p.y,det=ax*by-bx*ay;
    if(Math.abs(det)<.001)return;
    for(int y=(int)(p.y+Math.min(0,ay)+Math.min(0,by));y<=p.y+Math.max(0,ay)+Math.max(0,by);y++)
    for(int x=(int)(p.x+Math.min(0,ax)+Math.min(0,bx));x<=p.x+Math.max(0,ax)+Math.max(0,bx);x++){
        if(x<0||x>=1500||y<0||y>=452)continue;
        double i=((x-p.x)*by-(y-p.y)*bx)/det,j=((y-p.y)*ax-(x-p.x)*ay)/det;
        if(i<0||i>=1||j<0||j>=1)continue;
        double z=p.z+i*(q.z-p.z)+j*(r.z-p.z);
        if(z>=depth[y*1500+x])continue;
        depth[y*1500+x]=z;
        int col=atlas.getRGB(b.u()+u+(int)(i*w),b.v()+v+(int)(j*h));
        scene.setRGB(x,y,shade(col,b.material()==4||b.material()==8?1.4:lum));
    }
 }
 static void draw(Box b){
    if(n==3){
        if(!closed&&(b.parent().equals("bud")||b.parent().startsWith("petal")))return;
        if(closed&&(b.parent().equals("mouth")||b.parent().startsWith("lip")||b.parent().startsWith("jaw")))return;
    }
    int w=b.w(),h=b.h(),d=b.d();
    double x=w*.5,y=h*.5,z=d*.5;
    var a=new V(-x,-y,-z);var c=new V(x,-y,-z);var e=new V(-x,y,-z);var f=new V(x,y,-z);
    var g=new V(-x,-y,z);var i=new V(x,-y,z);var j=new V(-x,y,z);var k=new V(x,y,z);
    quad(b,a,c,e,d,d,w,h,1.05);quad(b,i,g,k,2*d+w,d,w,h,.77);
    quad(b,g,a,j,0,d,d,h,.78);quad(b,c,i,f,d+w,d,d,h,.76);
    quad(b,g,i,a,d,0,w,d,1.21);quad(b,e,f,j,d+w,0,w,d,.62);
 }
 public static void main(String[] args)throws Exception{
    Arrays.fill(depth,1e9);
    var gfx=scene.createGraphics();
    gfx.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    var dir=new File("src/main/resources/assets/botanic_thaumaturge/textures/entity");
    for(n=0;n<5;n++){
        var f=new FaunaDesign(ids[n]);
        System.out.println(ids[n]+" "+f.boxes.size()+" boxes, "+f.joints.size()+" joints");
        atlas=new BufferedImage(256,256,2);light=new BufferedImage(256,256,2);
        joints.clear();for(var a:f.joints)joints.put(a.name(),a);
        for(var b:f.boxes)paint(b);
        ImageIO.write(atlas,"png",new File(dir,ids[n]+".png"));
        if(n!=4)ImageIO.write(light,"png",new File(dir,ids[n]+"_light.png"));
        gfx.setPaint(new GradientPaint(0,0,new Color(0x151524),0,448,new Color(0x343448)));
        gfx.fillRect(n*300,0,300,452);
        gfx.setColor(new Color(0x171625));gfx.fillOval(300*n+60,n==0?341:350,180,22);
        for(var b:f.boxes)draw(b);
        if(n==3){closed=true;for(var b:f.boxes)draw(b);closed=false;}
        gfx.setColor(new Color(0xeeeafc));gfx.setFont(new Font("SansSerif",Font.BOLD,20));
        gfx.drawString(labels[n],300*n+(300-gfx.getFontMetrics().stringWidth(labels[n]))/2,411);
    }
    gfx.dispose();ImageIO.write(scene,"png",new File("outputs/Fauna-0.15.1.png"));
 }
}

