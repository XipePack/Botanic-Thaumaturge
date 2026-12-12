package dev.bt;
import static dev.bt.MachineRules.*;

public class MachineTests {
    static void check(boolean ok) {if(!ok) throw new AssertionError();}
    public static void main(String[] args) {
        check(BANK==100000000 && BASIN==2000000 && BUFFER==20000);
        for(int cap:new int[]{BANK,BASIN,BUFFER}){
            check(limit(cap-1,Integer.MAX_VALUE,cap)==cap);
            check(limit(1,Integer.MIN_VALUE,cap)==0);
            for(int available:new int[]{0,1,9999,10000,50001,BANK})
                for(int stored:new int[]{0,1,cap-1,cap}){
                    int n=move(available,stored,cap);
                    check(n>=0 && n<=RATE && n<=available && n<=cap-stored);
                    check(available-n+limit(stored,n,cap)==available+stored);
                }
        }
        check(fits(990,10,true) && !fits(991,10,true) && !fits(0,10,false) && !fits(1000,1,true));
        check(!canDrain(25,100) && canDrain(26,100) && !canDrain(25.5f,100));
        check(VIS_COST>VIS_YIELD && CLEAN_COST==1000);
        System.out.println("72 transfer cases, overflow, aspect limits and aura checks passed");
    }
}
