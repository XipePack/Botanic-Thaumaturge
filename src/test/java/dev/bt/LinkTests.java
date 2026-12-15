package dev.bt;
import java.util.WeakHashMap;
class LinkTests {
    record Avatar(int id){}
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        var client=new Avatar(42);
        var server=new Avatar(42);
        var other=new Avatar(41);
        var old=new WeakHashMap<Avatar,String>();
        old.put(client,"A");old.put(server,"A");old.remove(client);
        check(old.get(server)==null);
        var pending=new LinkSelections<Avatar,String>();
        for(boolean first:new boolean[]{true,false}){
            pending.side(true).put(client,"A");pending.side(false).put(server,"A");
            pending.side(false).put(other,"B");
            check("A".equals(pending.side(first).remove(first?client:server)));
            check("A".equals(pending.side(!first).remove(first?server:client)));
            check("B".equals(pending.side(false).remove(other)));
        }
        System.out.println("Reproduced old collision; both click orders and player isolation passed");
    }
}
