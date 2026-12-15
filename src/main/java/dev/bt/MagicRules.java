package dev.bt;
final class MagicRules {
    static boolean night(long time) {
        long t=Math.floorMod(time,24000L);
        return t>=13000 && t<23000;
    }
    static int frost(boolean snowy,int room) {return snowy?Math.min(100,Math.max(room,0)):0;}
    static int moon(int phase) { return phase==0?250:50; }
    static int recycle(int aspects) { return Math.clamp(25L*aspects,0,25000); }
}


