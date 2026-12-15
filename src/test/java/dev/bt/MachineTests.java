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
        int cases=0;
        for(int capacity:new int[]{BANK,BASIN,BUFFER})
        for(boolean output:new boolean[]{false,true})
        for(int stored:new int[]{0,1,9999,capacity-1,capacity})
        for(int tablet:new int[]{0,1,499999,500000})
        for(int accepted:new int[]{0,277,10000}){
            var value=new java.util.concurrent.atomic.AtomicInteger(tablet);
            int delta=transfer(output,stored,capacity,500000,value::get,
                n->value.addAndGet(Math.clamp(n,-accepted,accepted)));
            int expected=Math.min(accepted,output?Math.min(stored,500000-tablet):Math.min(tablet,capacity-stored));
            check(delta==(output?-expected:expected));
            check(stored+delta+value.get()==stored+tablet);
            check(value.get()>=0 && value.get()<=500000 && stored+delta>=0 && stored+delta<=capacity);
            cases++;
        }
        System.out.println(cases+" tablet checks passed");
        check(fits(990,10,true) && !fits(991,10,true) && !fits(0,10,false) && !fits(1000,1,true));
        check(!canDrain(25,100) && canDrain(26,100) && !canDrain(25.5f,100));
        check(VIS_COST>VIS_YIELD && CLEAN_COST==1000);
        System.out.println("72 transfer cases, overflow, aspect limits and aura checks passed");
    }
}

