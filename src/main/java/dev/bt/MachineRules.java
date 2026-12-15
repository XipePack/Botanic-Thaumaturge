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
    // Debit only what the other side actually accepted, even when it clamps a request.
    static int transfer(boolean output,int mana,int capacity,int maxItem,
            java.util.function.IntSupplier read,java.util.function.IntConsumer add) {
        int before=read.getAsInt();
        int request=output?move(mana,before,maxItem):move(before,mana,capacity);
        if(request==0)return 0;
        add.accept(output?request:-request);
        int delta=read.getAsInt()-before;
        return output?-Math.clamp(delta,0,request):Math.clamp(-delta,0,request);
    }
    static boolean canDrain(float vis,int base) {return vis>=1+base*.25f;}
    static boolean fits(int amount,int added,boolean compatible) {
        return compatible && added>0 && added<=ESSENCE-amount;
    }
}

