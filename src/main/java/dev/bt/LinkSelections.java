package dev.bt;
import java.util.Map;
import java.util.WeakHashMap;

// Entity.equals compares only IDs, shared by both sides of an integrated game.
final class LinkSelections<P,S> {
    private final Map<P,S> client=new WeakHashMap<>(),server=new WeakHashMap<>();
    Map<P,S> side(boolean clientSide){return clientSide?client:server;}
}
