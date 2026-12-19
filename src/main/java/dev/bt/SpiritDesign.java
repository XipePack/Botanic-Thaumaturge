package dev.bt;

/** Joint coordinates in sixteenths of a block, with the ground at y=24. */
final class SpiritDesign extends FaunaDesign {
    SpiritDesign(String id){
        super();
        switch(id){
            case "flower_fairy" -> fairy();
            case "astral_deer" -> stag();
            case "mana_dragon" -> drake();
            case "flux_parasite" -> mite();
            case "void_watcher" -> watcher();
            default -> throw new IllegalArgumentException(id);
        }
    }
    void fairy(){
        joint("head",R,0,15,0,0,0,0);
        b("head",7,0,0,0,5,4,4);
        b("head",1,0,-2,0,6,2,5);
        b("head",5,0,0,2,5,5,1);
        b(R,5,0,18,0,3,4,3);
        b(R,8,0,17.8f,-1.7f,1,1,1,0,0,.78f);
        for(int i=0;i<6;i++){
            float a=i*1.0472f;
            float x=(float)Math.sin(a),z=(float)Math.cos(a);
            b(R,2,x*2,20,z*2,2,3,1,.6f,a,0);
            b("head",2,x*2,-3,z*2,2,2,1,-.65f,a,0);
        }
        b("head",6,0,-3.6f,0,2,1,2);
        for(int s:new int[]{-1,1}){
            b("head",0,s*1.3f,.2f,-2,1,2,1);
            b("head",4,s*1.3f,.6f,-2.1f,1,1,1);
            b("head",5,s*2.7f,-.5f,-1,1,3,2,0,0,.3f*s);
            joint("arm"+s,R,s*1.7f,16.7f,0,0,0,-s*.5f);
            b("arm"+s,7,0,1.5f,0,1,3,1);
            b(R,1,s,22,0,1,3,1,-.25f);
            String w="wing"+s;
            joint(w,R,s,17,1.5f,0,0,0);
            b(w,3,3*s,-2,0,6,3,1,0,0,-.55f*s);
            b(w,4,5*s,-4,0,3,1,1,0,0,-.55f*s);
            b(w,3,2*s,1,0,4,2,1,0,0,.45f*s);
            b(w,8,4*s,2,0,1,1,1);
        }
    }
    void stag(){
        b(R,1,0,8,0,10,10,19);
        b(R,2,0,6,0,11,5,17);
        b(R,7,0,11,-7,7,5,5,.25f);
        b(R,1,0,2,-9,7,13,7,.38f);
        b(R,6,0,1,-9.6f,8,2,8,.38f);
        b(R,8,0,2,-14,2,2,1,0,0,.78f);
        b(R,7,0,6,10,3,6,3,-.55f);
        joint("head",R,0,-5,-11,0,0,0);
        b("head",2,0,0,0,7,7,8);
        b("head",7,0,2,-5,5,4,5,.23f);
        b("head",0,0,1,-7,4,2,2);
        b("head",6,0,-1,-4,2,2,1,0,0,.78f);
        for(int s:new int[]{-1,1}){
            b("head",4,3*s,.2f,-3.8f,1,2,1);
            b("head",1,5*s,-2,1,5,2,3,0,0,-s*.48f);
            b("head",3,3*s,-5,0,2,6,2,.22f,0,s*.38f);
            b("head",4,6*s,-8,1,2,7,2,-.26f,0,s*.8f);
            b("head",8,8*s,-12,2,1,5,1,-.15f,0,s*.12f);
            for(int j=0;j<2;j++){
                b("head",4,(4+j*2)*s,-9-j,0,1,5,1,.5f,0,-s*.22f);
                b("head",8,(3.5f+j*2)*s,-11-j,-1,1,1,1);
            }
            for(int i=0;i<6;i++){
                double a=i*1.5;
                b(R,8,5.55f*s,6+(float)Math.sin(a),i*2.5f-6,1,1,1);
                if(i<5)b(R,4,5.56f*s,6+.5f*(float)(Math.sin(a)+Math.sin(a+1.5)),i*2.5f-4.75f,1,1,2,-.46f*(float)Math.cos(a+.75));
            }
            for(int z:new int[]{-1,1}){
                String l="leg"+s+"_"+z;
                joint(l,R,s*3,10,z*6,0,0,0);
                b(l,1,0,2,0,4,6,5);b(l,2,0,8,0,2,9,2);
                b(l,6,0,10,0,3,1,3);b(l,0,0,13,-.5f,3,2,4);
            }
        }
    }
    void drake(){
        b(R,1,0,17,0,7,7,10);
        b(R,7,0,19,-1,6,4,9);
        joint("head",R,0,14,-5,0,0,0);
        b("head",2,0,0,0,8,7,7);b("head",1,0,1,-4,6,3,4);
        b("head",7,0,2.7f,-4,5,1,4);
        b("head",8,0,-2,-3.6f,2,2,1,0,0,.78f);
        for(int s:new int[]{-1,1}){
            b("head",0,3*s,0,-3.5f,2,3,1);
            b("head",4,3*s,.4f,-3.7f,1,2,1);
            b("head",6,3*s,-4,2,2,5,2,-.65f,0,s*.3f);
            b("head",3,4.5f*s,0,1,1,3,5,-.4f,0,s*.4f);
            String w="wing"+s;
            joint(w,R,3*s,15,0,0,0,0);
            for(int i=0;i<3;i++){
                b(w,3,(5-i)*s,-2+i,2*i,9-i*2,1,2,0,0,-s*.45f);
                b(w,4,(9-2*i)*s,-4+2*i,2*i,2,1,2);
            }
            b(w,6,5*s,-2.3f,-1,11,1,1,0,0,-s*.45f);
            for(int j:new int[]{-1,1}){
                joint("paw"+s+"_"+j,R,s*3,18,3*j,-.3f,0,0);
                b("paw"+s+"_"+j,2,0,2,0,3,4,3);
                b("paw"+s+"_"+j,7,0,4,0,2,1,3);
            }
        }
        for(int i=0;i<4;i++){
            joint("tail"+i,i==0?R:"tail"+(i-1),0,i==0?17:0,i==0?4:3,-.13f,0,0);
            b("tail"+i,i==3?4:1,0,0,1.5f,4-i,4-i,4);
            b("tail"+i,4,0,-2+i*.4f,1,1,2,2,.45f);
        }
    }
    void mite(){
        b(R,0,0,18,-3,9,6,7);b(R,1,0,16,4,11,9,10);
        b(R,2,0,12,4,9,3,8);b(R,4,0,11,4,4,2,4,0,.785f,0);
        for(int s:new int[]{-1,1}){
            b(R,6,2*s,21,-7,2,5,2,.45f,0,-s*.28f);
            b(R,4,2*s,17,-6.7f,2,2,1);
            for(int j=0;j<3;j++){
                b(R,8,(1+j)*s,15.5f,-6.6f,1,1,1);
                b(R,3,(3+j)*s,13+j,4,1,2,8,0,0,s*.5f);
            }
            for(int j=0;j<4;j++){
                String leg="leg"+s+"_"+j;
                joint(leg,R,4*s,18,-4+j*3,0,s*(.8f-j*.53f),0);
                b(leg,1,3*s,-2,0,8,2,2,0,0,-s*.55f);
                b(leg,4,6*s,-4,0,2,2,2);
                b(leg,0,7.5f*s,1,0,2,10,2,0,0,-s*.29f);
            }
        }
    }
    void watcher(){
        joint("head",R,0,10,0,0,0,0);
        b("head",1,0,0,0,11,11,8,0,0,.785f);
        b("head",3,0,0,-4,9,9,1,0,0,.785f);
        b("head",7,0,0,-4.7f,10,5,1);
        b("head",4,0,0,-5,5,6,1);b("head",0,0,0,-5.7f,2,5,1);b("head",8,-1,-1,-6,1,1,1);
        joint("halo",R,0,10,1,0,0,0);
        for(int i=0;i<8;i++){
            float a=i*.785398f,x=(float)Math.sin(a),y=-(float)Math.cos(a);
            b("halo",6,10*x,10*y,0,7,1,2,0,0,a);
            b("halo",2,11*x,11*y,0,3,4,3,0,0,a);
            b("halo",8,11*x,11*y,-1.7f,1,2,1,0,0,a);
        }
        for(int j=-2;j<=2;j++){
            String t="veil"+j;joint(t,R,j*2.4f,14,0,0,0,0);
            b(t,1,0,4,0,2,10-Math.abs(j)*2,2);
            b(t,4,0,9-Math.abs(j),0,1,2,1);
        }
    }
}
