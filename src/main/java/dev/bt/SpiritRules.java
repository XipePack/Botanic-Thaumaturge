package dev.bt;

final class SpiritRules {
    // Minecraft yaw is zero towards +Z, increasing towards -X.
    static float heading(double vx,double vz,float previous){
        if(vx*vx+vz*vz<.000025)return previous;
        return (float)Math.toDegrees(Math.atan2(-vx,vz));
    }
    static float steering(float current,float target,float step){
        float delta=(target-current)%360f;
        if(delta>180)delta-=360;
        if(delta<-180)delta+=360;
        return current+Math.clamp(delta,-step,step);
    }
    static int draw(int current,java.util.function.IntSupplier read,java.util.function.IntConsumer add){
        int before=read.getAsInt();
        int request=Math.min(10000-current,before);
        if(request<=0)return 0;
        add.accept(-request);
        return Math.clamp(before-read.getAsInt(),0,request);
    }
    static int boosted(int base){return Math.min(1000,base+Math.max(1,base/5));}
    static int skin(int mana){return mana<=0?0:mana<3000?1:mana<7500?2:3;}
    static int charge(int mana,int stored,int capacity){
        return Math.max(0,Math.min(Math.min(mana-100,100),capacity-stored));
    }
}
