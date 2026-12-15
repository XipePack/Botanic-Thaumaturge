package dev.bt;
import java.util.*;
import net.minecraft.core.*;
class PlaneTests {
 public static void main(String[] args) {
  BlockPos center=new BlockPos(-17,68,33);
  for(var axis: Direction.Axis.values())for(int n:new int[]{1,3,5,10}){
    var queue=MiningPlane.plane(center,axis,n);
    var all=new HashSet<>(queue);
    if(!all.add(center)||all.size()!=n*n||queue.size()!=n*n-1)throw new AssertionError();
    for(var pos:all){
     var delta=pos.subtract(center);
     int[] v={delta.getX(),delta.getY(),delta.getZ()};
     if(v[axis.ordinal()]!=0)throw new AssertionError();
     for(int i:v)if(i<-(n/2)||i>=n-n/2)throw new AssertionError();
    }
    System.out.println(axis+" "+n+" OK "+all.size());
  }
 }
}
