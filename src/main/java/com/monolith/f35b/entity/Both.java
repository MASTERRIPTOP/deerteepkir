package com.monolith.f35b.entity;

import net.minecraft.world.entity.Entity;

import java.util.AbstractSet;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Entities of both sides in one list. In a single-player game the server's and the client's copy of a thing are equal() to each other, and an ordinary set would keep only one of them. */
final class Both<E extends Entity> extends AbstractSet<E> {
    private final Map<Long, E> map = new ConcurrentHashMap<>();
    private static long key(Entity e) { return e.getId() * 2L + (e.level().isClientSide() ? 1 : 0); }

    @Override public boolean add(E e) { return map.put(key(e), e) != e; }
    @Override public boolean contains(Object o) { return o instanceof Entity e && map.get(key(e)) == e; }
    @Override public boolean remove(Object o) { return o instanceof Entity e && map.get(key(e)) == e && map.remove(key(e)) != null; }
    @Override public Iterator<E> iterator() { return map.values().iterator(); }
    @Override public int size() { return map.size(); }
    @Override public void clear() { map.clear(); }
}
