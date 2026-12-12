import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

// The same pixel mark is used on GitHub and in NeoForge's mod list.
class ModIcon {
    static final int[] palette={0x1b102d,0x0d0a1f,0x0a573e,0x139856,0x56d954,0xb6fc72,0x562391,0x9143df,0xc17bff,0xf4ddff,0xffcb55,0xfff3ab};
    static String[] rows={
        "........................",
        ".........#######........",
        ".......##4455443##......",
        "......#44554433322#.....",
        ".....#45543322####......",
        "....#454332###.....a....",
        "...#45432##...#...aba...",
        "...#5432#....#9#...a....",
        "..#5432#....#998#.......",
        "..#5432#...#99888#......",
        ".#4532#...#9988887#.....",
        ".#4532#...#9878877#.....",
        ".#4532#...#8777776#.....",
        ".#34532#...#87776#......",
        "..#34532#...#876#..###..",
        "..#234532#...#7#..#454#.",
        "...#234532#...#...#3#3#.",
        "....#234532##......#32#.",
        ".....#2345544######42#..",
        "......##334455555443#...",
        "........##233333322#....",
        "..........#########.....",
        "........................",
        "........................"
    };
    public static void main(String[] args)throws Exception{
        BufferedImage image=new BufferedImage(240,240,BufferedImage.TYPE_INT_RGB);
        for(int y=0;y<240;y++)for(int x=0;x<240;x++)
            image.setRGB(x,y,palette[".#23456789ab".indexOf(rows[y/10].charAt(x/10))]);
        ImageIO.write(image,"png",new File("src/main/resources/botanic_thaumaturge.png"));
    }
}
