import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
class AlloyArt {
    public static void main(String[] args)throws Exception{
        var image=new BufferedImage(16,16,2);
        String[] pattern={
            "................",
            ".........xx.....",
            "......xxxphxx...",
            "....xxhppmbbxx..",
            "...xhhpmbccmpvx.",
            "..xppmbbcvbhppvx",
            ".xhhmbcmhhpvvbbx",
            "xppmbcbppvbbbcvx",
            "xhpbcmhvbbbcvvx.",
            "xvpmhhpvbcvvxx..",
            ".xvppvvbbvxx....",
            "..xvvbbvxx......",
            "...xxxxxx.......",
            "................"};
        int[] rgb={0,0x211533,0x412063,0x7632a2,0xb05ad6,0xe6a8ff,0x319fbf,0x98faff};
        for(int y=0;y<pattern.length;y++)for(int x=0;x<16;x++){
            int i=".xvbmphc".indexOf(pattern[y].charAt(x));
            if(i>0)image.setRGB(x,y+1,0xff000000|rgb[i]);
        }
        ImageIO.write(image,"png",new File("src/main/resources/assets/botanic_thaumaturge/textures/item/unstable_noctalium.png"));
    }
}
