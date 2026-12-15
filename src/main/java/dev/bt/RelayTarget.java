package dev.bt;

import velrondevs.botania.api.mana.ManaPool;

public final class RelayTarget {
   public static boolean accepts(Object var0) {
      return var0 instanceof ManaPool
         || var0 instanceof Machines var1 && (var1.kind == Machines.Kind.MANA_CONDENSER || var1.kind == Machines.Kind.AURA_STABILIZER);
   }
}
