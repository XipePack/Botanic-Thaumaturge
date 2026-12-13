package dev.bt;

import java.util.Map;
import java.util.WeakHashMap;

final class LinkSelections<P, S> {
   private final Map<P, S> client = new WeakHashMap<>();
   private final Map<P, S> server = new WeakHashMap<>();

   Map<P, S> side(boolean var1) {
      return var1 ? this.client : this.server;
   }
}
