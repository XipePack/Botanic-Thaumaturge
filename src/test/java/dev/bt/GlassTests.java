package dev.bt;
import static dev.bt.GlassRules.Cell.*;
class GlassTests {
    static int checks;
    static boolean inside(GlassRules.Grid h,int x,int z){return GlassRules.multiplier(h,x,z)>1;}
    static void check(boolean b){if(!b)throw new AssertionError(checks);checks++;}
    static GlassRules.Grid house(int w,int d,int px,int pz){
        return (rx,y,rz)->{
            int x=px+rx,z=pz+rz;
            if(x<0||x>w+1||z<0||z>d+1)return MISSING;
            boolean a=x==0||x==w+1,b=z==0||z==d+1;
            if(y==2)return a||b?OPEN:GLASS;
            if(a&&b)return LOG;
            if(x==1&&z==0)return DOOR;
            return a||b?GLASS:OPEN;
        };
    }
    public static void main(String[] args){
        for(int w:new int[]{1,2,3,12,33})for(int d:new int[]{1,2,5,17})
            for(int x=1;x<=w;x++)for(int z=1;z<=d;z++){
                var h=house(w,d,x,z);
                check(inside(h,0,0)==(w>=2&&d>=2));
                check(inside(h,1,0)==(w>=2&&d>=2&&x<w));
                check(!inside(h,-x,0));
            }
        var h=house(2,2,1,1);
        for(int x=-1;x<=2;x++)for(int y=0;y<=2;y++)for(int z=-1;z<=2;z++){
            if(h.at(x,y,z)==OPEN)continue;
            int a=x,b=y,c=z;
            for(var bad:new GlassRules.Cell[]{OPEN,MISSING})
                check(!inside((i,j,k)->i==a&&j==b&&k==c?bad:h.at(i,j,k),0,1));
        }
        check(inside((x,y,z)->h.at(x,y,z)==LOG?GLASS:h.at(x,y,z),1,0));
        for(var type:new GlassRules.Cell[]{GLASS,MANA,ELF}){
            GlassRules.Grid upgraded=(x,y,z)->h.at(x,y,z)==GLASS?type:h.at(x,y,z);
            check(GlassRules.multiplier(upgraded,1,0)==type.power);
            for(int x=-1;x<=2;x++)for(int y=0;y<=2;y++)for(int z=-1;z<=2;z++){
                if(h.at(x,y,z)!=GLASS)continue;
                int a=x,b=y,c=z;
                for(var swap:new GlassRules.Cell[]{GLASS,MANA,ELF,OPEN,MISSING}){
                    int result=GlassRules.multiplier((i,j,k)->i==a&&j==b&&k==c?swap:upgraded.at(i,j,k),0,1);
                    check(result==Math.min(type.power,swap.power));
                }
            }
        }
        check(GLASS.power==2&&MANA.power==3&&ELF.power==4);
        for(int base:new int[]{5,10,30,50}){
            check(GlassRules.chance(base,1)==base);
            check(GlassRules.chance(base,2)==2*base);
            check(GlassRules.chance(base,3)==3*base);
            check(GlassRules.chance(base,4)==4*base);
        }
        System.out.println(checks+" greenhouse checks passed");
    }
}

