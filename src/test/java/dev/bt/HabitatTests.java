package dev.bt;
import java.util.Arrays;
class HabitatTests {
    public static void main(String[] args){
        int[] counts=new int[6];
        for(int i=0;i<1000;i++)counts[HabitatRules.pick(i)+1]++;
        if(!Arrays.equals(counts,new int[]{900,30,20,30,10,10}))throw new AssertionError(Arrays.toString(counts));
        if(HabitatRules.PERIOD!=1200||HabitatRules.LIMIT!=64)throw new AssertionError();
        if(HabitatRules.full(0,0)||HabitatRules.full(899999,1000000)||!HabitatRules.full(900000,1000000)
            ||!HabitatRules.full(Integer.MAX_VALUE,Integer.MAX_VALUE))throw new AssertionError();
        for(int total=0;total<=5000;total++)
            for(int available:new int[]{0,1,100,249,250,500,Integer.MAX_VALUE}){
                int n=HabitatRules.siphon(available,total);
                if(n<0||n>250||n>available||n+total>5000||n==0&&total<5000&&available>0)throw new AssertionError();
            }
        System.out.println("Spawn roll distribution: "+Arrays.toString(counts)+"; 35007 mana checks passed.");
    }
}
