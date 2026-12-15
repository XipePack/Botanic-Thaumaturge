package dev.bt;

final class HabitatRules {
    static final int PERIOD=1200, LIMIT=64;
    // Disjoint slices of one roll per eligible player per minute.
    static int pick(int n){
        if(n<30)return 0;
        if(n<50)return 1;
        if(n<80)return 2;
        if(n<90)return 3;
        return n<100?4:-1;
    }
    static boolean full(int stored,int max){return max>0 && 10L*stored>=9L*max;}
    static int siphon(int available,int stolen){return Math.max(0,Math.min(250,Math.min(available,5000-stolen)));}
}

