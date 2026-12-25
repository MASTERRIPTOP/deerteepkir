package com.monolith.f35b.os;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;

/** Hands of the tests inside the network of the computers. */
public final class Probe {
    public static String turn(String text, String from) { return Talk.turn(text, from); }
    public static String lang(String s) { return Talk.lang(s); }
    /** A message from somebody who is not here. */
    @SuppressWarnings("unchecked")
    public static void message(ServerPlayer to, String by, String text) {
        try {
            var next = OsServer.class.getDeclaredField("next"); next.setAccessible(true); long id = next.getLong(null); next.setLong(null, id + 1); CompoundTag m = new CompoundTag(); m.putLong("id", id); m.putString("ch", "all"); m.putString("who", "00000000-0000-0000-0000-0000000000aa"); m.putString("by", by); m.putString("text", text); m.putLong("time", System.currentTimeMillis()); m.putString("lang", Talk.lang(text));
            var chat = OsServer.class.getDeclaredField("CHAT"); chat.setAccessible(true); ((Map<String, ArrayDeque<CompoundTag>>) chat.get(null)).computeIfAbsent("all", k -> new ArrayDeque<>()).addLast(m); OsServer.tell(to, "msg", m.copy());
            var tr = OsServer.class.getDeclaredMethod("translate", CompoundTag.class, List.class); tr.setAccessible(true); tr.invoke(null, m, List.of(to));
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }
}
