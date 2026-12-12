import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;

// Original 16x16 indexed pixel art. No external bitmaps or masks are used.
public class GardenArt {
    static final Path assets=Path.of("src/main/resources/assets/botanic_thaumaturge");
    static final String[] shapes={
        ".h../hmp./.pd.", // side flower
        "..hl./.hmmp/pmcpd/.ppd./..d..",
        "..h.../.hm.h./hpmmmp/.pccpd/..dpd.",
        ".h..h./hmphmp/.pccl./hmpmmp/.dppd.",
        "..l.l../.hmlmh./.mpmpm./hmpcpmh/.pcccp./..dpd..",
        ".h..h../hm..mh./.mpcmp./hmpcpml/.hpcpm./..dpd..",
        "..lh.../.hmm.l./.mppmmp/hmpccpd/.mpcpmh/.hmpmd./..dd...",
        "...h.../l..mh.l/hmpmphm/.hcccp./..pcp../.pd.dp.",
        "..h../.hmh./.mcmp/pmppd/.ddd.",
        "..h./.hmh/.mmp/hpmp/pdpd",
        "..h.h../.hmpmh./lmpdpmh/.pcccp./.mdpdm./h..d..h",
        "...h.../l..m..l/hmpmpmh/.hmcpm./hmpcpml/.ppmpd./..ddd..",
        "...l.../.h.m.h./..mcm../hmcwcmh/..mcm../.p.m.p./...p...",
        "..hh./.hmmh/hmccp/.mcpd/.pdp.",
        ".h.h./hmhmm/.mcpd/.ppd./..d..",
        ".lh../hmml./pmcph/.ppmd/..dm.",
        "..hl./hmpmh/.pcpp/.dppd",
        ".h.h./.mpmp/hmcmp/.pcpd/..d.."
    };
    static final String[] leaves={
        ".....a..a...../..a..bs.b..a../..ba..bsb.ab../.abbasbbbabs../..sbbabsbbs.a./...ssbbsbsab../......sssbs...",
        "..a.........../..ba.......a../a.sba..s..ab../ba.bb.as.absa./.bs.sbbsbb.ab./..sbbbsbssbs../....ssbsss....",
        "...a....a...../..ab....ba..a./..bs..ab.bsab./a..b.sbb.sbb../.abbsabsabb.s./..sbbbsbbsab../....ssbsss....",
        "....a....a..../.a..ba...b..a./.ba.sbs.ab.ab./..bb.sbsbsab../a.sbb.bssbbs../.bssbbsbbss.a./...sssbsbsbs..",
        "..a........a../..ba..s...ab../.asb..ba..bs../..bba.sbsabs../.a.sbbsbsbbsa./..bssbbssbbs../....ssbsss...."
    };
    static final String[] leafColors={"235538 409245 8ccc51","175442 289363 51cd89","293d65 437fa2 7ac7d3","452831 765137 a0ae43","32385a 47688f 69b4ae","1e505d 338893 83dcd1"};
    static int[] rgb(String s){return Arrays.stream(s.split(" ")).mapToInt(a->0xff000000|Integer.parseInt(a,16)).toArray();}
    record Flower(int shape,int x,int y,String colors){}
    static Flower f(int shape,int x,int y,String colors){return new Flower(shape,x,y,colors);}
    static final BufferedImage page=new BufferedImage(1190,720,1);
    static final Graphics2D g=page.createGraphics();
    static final Properties ru=new Properties();
    static int index;
    static final HashSet<String> seen=new HashSet<>();
    static void dot(BufferedImage tile,int x,int y,int c){
        if(x<0||y<0||x>=16||y>=16)throw new IllegalArgumentException(x+","+y);
        tile.setRGB(x,y,c);
    }
    static void plant(String id,int leaf,int form,Flower... flowers)throws Exception {
        BufferedImage im=new BufferedImage(16,16,2);
        int[] foliage=rgb(leafColors[leaf]);
        for(Flower a:flowers){
            int x=a.x,base=7+(a.x>8?1:0);
            for(int y=a.y+1;y<=15;y++){
                boolean branch=y>=8 && y<=14 && Math.abs(x-base)>0;
                dot(im,x,y,foliage[y%4==0?1:0]);
                if(branch)x+=Integer.signum(base-x);
                if(branch||y==9)dot(im,x,y,foliage[1]);
            }
        }
        int y=9;
        for(String row:leaves[form].split("/")){
            for(int x=0;x<row.length();x++){
                int shade="sba".indexOf(row.charAt(x));
                if(shade>=0)dot(im,x+1,y,foliage[shade]);
            }
            y++;
        }
        for(Flower a:flowers){
            var rows=shapes[a.shape].split("/");
            var color=rgb(a.colors);
            y=a.y-rows.length/2;
            for(var row:rows){
                for(int i=0;i<row.length();i++){
                    int shade="dpmhlcw".indexOf(row.charAt(i));
                    if(shade>=0)dot(im,a.x+i-row.length()/2,y,shade==6?0xffffffff:color[shade]);
                }
                y++;
            }
        }
        var file=assets.resolve("textures/block/"+id+".png").toFile();
        if(!file.exists()||!seen.add(id))throw new Error(id);
        ImageIO.write(im,"png",file);
        int x=13+index%6*194;
        y=12+index/6*234;
        g.setColor(new Color(0x303044));g.fillRoundRect(x,y,182,221,18,18);
        g.drawImage(im,x+11,y+9,160,160,null);
        var label=ru.getProperty("block.botanic_thaumaturge."+id);
        g.setColor(new Color(0xe4f6da));
        var lines=label.length()>17?label.split(" ",2):new String[]{label};
        for(int i=0;i<lines.length;i++){
            g.drawString(lines[i],x+91-g.getFontMetrics().stringWidth(lines[i])/2,y+194+i*18-(lines.length>1?6:0));
        }
        index++;
    }
    public static void main(String[] args)throws Exception{
        for(var line:Files.readAllLines(assets.resolve("lang/ru_ru.json"))){
            var fields=line.split("\"");
            if(fields.length>3&&fields[1].startsWith("block."))ru.load(new StringReader(fields[1]+"="+fields[3]));
        }
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(0x112125));g.fillRect(0,0,page.getWidth(),page.getHeight());
        g.setFont(new Font("Segoe UI",Font.BOLD,15));
        String red="621834 ab2538 dc3642 ff7460 ffa576 ffd76d",
            lime="47712c 76b927 aadd31 e1ff59 fffca7 fcfebd",
            soul="581531 98243e c93859 f6696a ffad7a c6f545",
            cyan="15549a 168bcc 20c4e7 77faff dbffff fff499",
            lilac="4b286d 8155bd ab73e1 d5adff f6e4ff f8f4ff",
            vis="4a2275 7b32a2 b051ee da8bff f2cdff 5af3fd",
            gold="9e401f e47519 f5ae20 ffe066 fff7cc fff0a3",
            rose="812147 d33262 ee6187 ff9bb1 fff0da ffd64d",
            moon="405c99 729cd9 abccff e0eeff ffffff 72faff",
            flux="381647 602775 8f46ae c479f6 eda0fc b3ef34",
            dark="271741 472363 71349a a54ed4 d887fc fd56b1",
            star="a46612 da9525 f7d555 fff3af ffffe5 589afd",
            ice="215e91 469bcd 78d9f3 ccffff ffffff f5ffff";
        plant("aspectbloom",1,1,f(0,4,8,cyan),f(16,12,7,cyan),f(3,7,4,cyan));
        plant("taintthistle",4,4,f(0,3,7,lilac),f(9,12,8,lilac),f(4,8,4,lilac));
        plant("visbloom",1,0,f(0,12,8,cyan),f(15,4,6,vis),f(5,9,4,vis));
        plant("essentiaria",0,3,f(1,4,5,gold),f(1,11,4,cyan),f(13,10,8,vis),f(0,5,9,rose));
        plant("flux_eater",3,2,f(0,3,7,lime),f(8,12,8,flux),f(10,7,4,flux));
        plant("chronobloom",1,1,f(0,12,9,gold),f(6,7,5,gold));
        plant("moon_orchid",2,3,f(15,12,7,moon),f(0,4,9,moon),f(7,6,4,moon));
        plant("void_lotus",4,0,f(0,4,9,dark),f(0,12,9,vis),f(11,8,6,dark));
        plant("revival_bloom",1,2,f(0,4,6,rose),f(14,12,8,rose),f(6,8,4,rose));
        plant("starbloom",0,1,f(0,4,8,star),f(0,11,6,star),f(12,7,4,star));
        plant("frostbell",5,0,f(9,4,7,ice),f(9,11,8,ice),f(9,8,4,ice));
        plant("bloodthorn",3,4,f(0,4,8,red),f(17,9,6,red));
        plant("greater_bloodthorn",3,3,f(9,3,8,red),f(17,12,7,red),f(4,7,4,red));
        plant("lorebloom",0,2,f(0,11,8,lime),f(1,6,6,lime));
        plant("greater_lorebloom",0,1,f(1,4,8,lime),f(1,12,6,lime),f(12,7,4,lime));
        plant("soulthorn",1,4,f(0,12,7,lime),f(5,6,6,soul));
        plant("greater_soulthorn",1,2,f(0,13,2,lime),f(17,3,7,soul),f(17,12,8,soul),f(10,8,4,soul));
        g.setColor(new Color(0x99dbb8));
        g.setFont(new Font("Segoe UI",Font.BOLD,22));
        g.drawString("BOTANIC",1005,555);
        g.drawString("THAUMATURGE",1005,582);
        g.setColor(new Color(0xc2aacd));
        g.setFont(new Font("Segoe UI",Font.PLAIN,16));
        g.drawString("0.16.2   /   16 × 16",1006,626);
        g.dispose();
        ImageIO.write(page,"png",new File("outputs/Flowers-0.16.2.png"));
    }
}
