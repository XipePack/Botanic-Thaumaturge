package dev.bt;
final class MineClock {
    int thaum,light;
    int tick(boolean hasThaum,boolean hasLight){
        int due=0;
        thaum=hasThaum?thaum+1:0; light=hasLight?light+1:0;
        if(thaum>=2400){due|=1;thaum=0;}
        if(light>=3600){due|=2;light=0;}
        return due;
    }
    static int cell(int x,int z){
        if((x==0||x==5)&&(z==0||z==5))return 0;
        return x>=2&&x<=3&&z>=2&&z<=3?2:1;
    }
}
