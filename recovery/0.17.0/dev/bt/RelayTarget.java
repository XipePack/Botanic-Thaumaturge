package dev.bt;
import velrondevs.botania.api.mana.ManaPool;
public final class RelayTarget {
 public static boolean accepts(Object candidate){
   return candidate instanceof ManaPool || candidate instanceof Machines machine &&
     (machine.kind==Machines.Kind.MANA_CONDENSER || machine.kind==Machines.Kind.AURA_STABILIZER);
 }
}
