package dev.bt;

public class BloomTests {
    public static void main(String[] args) {
        int regular=0,boosted=0;
        for(int tick=0;tick<=13000;tick++){
            if(BloomRules.breedingTime(tick,false))regular++;
            if(BloomRules.breedingTime(tick,true))boosted++;
        }
        if(regular!=10 || boosted!=20)throw new AssertionError("Tree of Balance");
        System.out.println("10 normal and 20 accelerated breeding windows passed");
        for(int delay:new int[]{0,1,19,20,600,1200,1201,11999,12000}) {
            for(boolean bloodFirst:new boolean[]{true,false}) {
                int rolls=0;
                for(int t=delay;t<=12000;t++) {
                    if(BloomRules.minute(t) && BloomRules.ownsRoll(0,delay,t,bloodFirst)) rolls++;
                    if(BloomRules.minute(t-delay) && BloomRules.ownsRoll(delay,0,t,!bloodFirst)) rolls++;
                }
                if(rolls!=(12000-delay)/1200) throw new AssertionError(delay);
            }
        }
        if(BloomRules.multiplier(false,false)!=1 || BloomRules.multiplier(true,false)!=2
           || BloomRules.multiplier(false,true)!=2 || BloomRules.multiplier(true,true)!=4
           || BloomRules.minute(13200)) throw new AssertionError();
        if(BloomRules.orbs(0,7,50)!=7 || BloomRules.orbs(999850,5,50)!=3
           || BloomRules.orbs(1000000,1,100)!=0 || BloomRules.orbs(999980,1,50)!=0
           || BloomRules.orbs(0,1,2477L*200)!=1) throw new AssertionError();
        System.out.println("Orb capacity tests passed");
        System.out.println("18 pairing scenarios and all four yield multipliers passed");
    }
}


