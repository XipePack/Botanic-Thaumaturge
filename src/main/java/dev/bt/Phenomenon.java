package dev.bt;

import java.util.Locale;

enum Phenomenon {
    NONE, FLOWER_MOON, ASTRAL_AURORA, CRIMSON_ECLIPSE, MAGIC_SPRING, VOID_RIFT;
    static final int DURATION=9600;
    String key(){return name().toLowerCase(Locale.ROOT);}
    static long phase(long time){return Math.floorDiv(time,24000L)*2+(Math.floorMod(time,24000L)>=13000?1:0);}
    static Phenomenon roll(long phase,int ticket){
        if((phase&1)==0)return ticket<4?MAGIC_SPRING:NONE;
        return ticket<3?FLOWER_MOON:ticket<6?ASTRAL_AURORA:ticket<9?CRIMSON_ECLIPSE:ticket<12?VOID_RIFT:NONE;
    }
    int chance(int base){return this==FLOWER_MOON?Math.min(1000,base*2):base;}
    static Phenomenon from(String key){
        for(var e:values())if(e.key().equals(key))return e;
        return NONE;
    }
}
