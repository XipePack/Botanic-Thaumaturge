import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.ImageIO;
class RelicArt {
    static File root=new File("src/main/resources/assets/botanic_thaumaturge/textures");
    static BufferedImage preview=new BufferedImage(640,160,1);
    static int idx=0;
    static String chars=".xvVpmwbBtgGyrRsL";
    static int[] colors={0,0x15122b,0x342157,0x683da3,0xae6bf3,0xf5aeff,0xfffffb,0x2053a1,0x469fe9,0x88f8ff,0x9f542a,0xe89b35,0xffe994,0x941b48,0xfb3c60,0x1e4d44,0x64af59};
    static void save(BufferedImage im,String name)throws Exception{
        File file=new File(root,name+".png");file.getParentFile().mkdirs();ImageIO.write(im,"png",file);
    }
    static void icon(String path,String... lines)throws Exception{
        var im=new BufferedImage(16,16,2);
        if(lines.length!=16)throw new Error(path);
        for(int y=0;y<16;y++){
            var row=lines[y];
            if(row.length()!=16)throw new Error(row);
            for(int x=0;x<16;x++){
                int c=chars.indexOf(row.charAt(x));
                if(c!=0)im.setRGB(x,y,0xff000000|colors[c]);
            }
        }
        var g=preview.createGraphics();
        g.setColor(new Color(0x282639));g.fillRect(idx*160,0,160,160);
        g.drawImage(im,idx*160+8,8,144,144,null);g.dispose();
        idx++;save(im,path);
    }
    public static void main(String[] args)throws Exception{
        icon("item/absorption_heart",
        "....x......x....",
        "...xGx....xGx...",
        "...xyGx..xGyx...",
        "....xgGyyGgx....",
        "..xxx.xGGx.xxx..",
        ".xGymxxxxmmyyGx.",
        "xGmpVpxxxVppVGgx",
        "xympVvGyyGvVVvGx",
        "xGpVvGttttGvvvgx",
        ".xGVvytwwtyvvgx.",
        "..xGVGBttBGvgx..",
        "...xGVGbbGvgx...",
        "....xGVGGvgx....",
        ".....xGvvGx.....",
        "......xGGx......",
        ".......xx.......");
        icon("item/astral_wings",
        "x..............x",
        "yG............Gy",
        "wyG..........Gyw",
        "twtG........Gtwt",
        "Bttwy......ywttB",
        ".bBttyG..GyttBb.",
        "wtbBtwGxxGwtBbtw",
        ".twtBtyGGytBtwt.",
        "..BtBbyttybBtB..",
        ".wBbtGtwwtGtbBw.",
        "..tBbyGttGybBt..",
        "...bBGbyybGBb...",
        "..wtbx.GG.xbtw..",
        "...Bb..xx..bB...",
        "...t........t...",
        "................");
        icon("item/void_cloak",
        "......xxxx......",
        ".....xVppVx.....",
        "....xVvvvvVx....",
        "...xVvxxxxvVx...",
        "...xpxxxxxxpx...",
        "..xVVpxxxxpVVx..",
        ".xvvvGyppyGvvvx.",
        "xVVvvxGmmGxvvVVx",
        "xpvVvxxGGxxvVvpx",
        "xVvVvxxxxxxvVvVx",
        "xvvVvxxxxxxvVvvx",
        "xvvVvxxppxxvVvvx",
        "xVvvxxpVVpxxvvVx",
        "xpVVxpVvvVpxVVpx",
        ".xpppxxxxx xpppx.".replace(" ",""),
        "..xxx......xxx..");
        icon("block/predatory_lily",
        "................",
        "..R..........R..",
        "..rR..r..r..Rr..",
        "..rRr.RrrR.rRr..",
        "...rRrrRRrrRr...",
        ".R.rwRrrrrRwr.R.",
        "..RrwxxGGxxwrR..",
        "...rRwxwwxwRr...",
        "....rRRrrRRr....",
        ".....srrrrs.....",
        "..L...sLs....L..",
        "..sLL..Ls..LLs..",
        "...sLLsLssLLs...",
        "....ssLLsLss....",
        "......sLs.......",
        ".......ss.......");
        var tex=new BufferedImage(128,64,2);
        for(int y=0;y<64;y++)for(int x=0;x<128;x++){
            int u=x%32,v=y%32;
            int c;
            if(y<32){
                c=x>=64?(u%3==0?12:11):x<32?(u%3==1?6:v<10?9:8):(u%3==1?9:v<14?8:7);
            }else if(x<32){
                int dx=Math.abs(u-6);
                c=dx==5?3:dx==4?2:1;
                if(dx+Math.abs(v-7)==4)c=4;
                if(dx+Math.abs(v-7)<=1)c=5;
                if(v==16-dx)c=3;
                if(v==18-dx)c=4;
            }else if(x<64)c=u%3==0?4:3;
            else c=u==2&&v==2?6:u==2||v==2?9:3;
            tex.setRGB(x,y,0xff000000|colors[c]);
        }
        save(tex,"models/relics");
        ImageIO.write(preview,"png",new File("outputs/Relics-0.16.0.png"));
    }
}

