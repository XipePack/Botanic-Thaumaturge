package dev.bt;

final class RelicRules {
    static final int DASH_COST=300, DASH_DELAY=60, CLOAK_TIME=100, CLOAK_DELAY=600;
    static boolean save(int roll){return roll<15;}
    static boolean canJump(boolean airborne,boolean used,boolean dash,boolean cooling){
        return airborne && (dash?!cooling:!used);
    }
    static double glide(double speed){return Math.max(speed,-.14);}
}
