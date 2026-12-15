package dev.bt;
public class MagicTests {
    public static void main(String[] args) {
        for(int room:new int[]{0,1,99,100,101,1000000}) {
            if(MagicRules.frost(false,room)!=0 || MagicRules.frost(true,room)!=Math.min(room,100))
                throw new AssertionError("Frostbell");
        }
        System.out.println("12 snow and capacity cases passed");
        for(int p=0;p<8;p++) {
            if(MagicRules.moon(p)!=(p==0?250:50)) throw new AssertionError();
            for(int t=0;t<24000;t++) {
                if(MagicRules.night(p*24000L+t)!=(t>=13000 && t<23000)) throw new AssertionError();
            }
        }
        if(MagicRules.recycle(0)!=0 || MagicRules.recycle(1)!=25 || MagicRules.recycle(17)!=425
           || MagicRules.recycle(Integer.MAX_VALUE)!=25000) throw new AssertionError();
        System.out.println("8 phases, 192000 day ticks and 4 recycling calculations passed");
    }
}

