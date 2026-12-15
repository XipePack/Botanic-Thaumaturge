package dev.bt;

final class BloomRules {
    static final int CAPACITY=1_000_000;
    static int orbs(int stored,int count,long value) {
        return value<=0 ? 0 : (int)Math.min(count,(CAPACITY-stored)/value);
    }
    static final int LIFE=12000;
    static boolean minute(long age) {
        return age>0 && age<=LIFE && age%1200==0;
    }
    static boolean breedingTime(long age,boolean boosted) {
        return minute(age) || boosted && age>0 && age<=LIFE && age%1200==600;
    }
    static boolean ownsRoll(long born,long mate,long now,boolean blood) {
        return mate>=0 && now-mate<=LIFE && (born>mate || (born==mate && blood));
    }
    static int multiplier(boolean large,boolean hybrid) {
        return (large?2:1)*(hybrid?2:1);
    }
}


