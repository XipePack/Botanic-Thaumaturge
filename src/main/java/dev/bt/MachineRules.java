package dev.bt;

final class MachineRules {
    static final int BANK=100_000_000, BASIN=2_000_000, BUFFER=20_000, ESSENCE=1000;
    static final int VIS_COST=500, VIS_YIELD=200, CLEAN_COST=1000, RATE=10_000;
    static int limit(int amount,int change,int capacity) {
        return Math.clamp((long)amount+change,0,capacity);
    }
    static int move(int available,int stored,int capacity) {
        return Math.max(0,Math.min(RATE,Math.min(available,capacity-stored)));
    }
    static boolean canDrain(float vis,int base) {return vis>=1+base*.25f;}
    static boolean fits(int amount,int added,boolean compatible) {
        return compatible && added>0 && added<=ESSENCE-amount;
    }
}
