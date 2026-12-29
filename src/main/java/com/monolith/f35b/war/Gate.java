package com.monolith.f35b.war;

import com.monolith.f35b.os.Link;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.StoredUserEntry;
import net.minecraft.server.players.UserWhiteList;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The white list of a server that does not ask Mojang who its players are. The game keeps that list by a player's number, and on such a
 * server the number is made from the name as the player writes it, letter for letter. A name put on the list before its player has ever
 * come is written down by the game with the number of a licensed stranger of that name, or in small letters with the number of that
 * spelling: the player the owner meant is then turned away at the door though his name stands on the list.
 * Here the list is read by name, whatever the case of its letters, and a name taken off it goes with every spelling of it.
 * A server that does ask Mojang keeps the game's own way: there the number is the player and a name may change hands.
 */
public final class Gate {
    private static boolean busy;
    private static final Map<String, Long> KNOCKED = new HashMap<>();

    /** A server that knows its players by name only, and the owner has left the reading by name on (server.json: whitelist_by_name). */
    public static boolean byName() { var s = War.server; return s != null && !s.usesAuthentication() && Conf.main.whitelist_by_name; }

    /** Everyone on the list who bears this name, however it is written. */
    public static List<NameAndId> alike(UserWhiteList list, String name) {
        List<NameAndId> l = new ArrayList<>();
        if (name == null) return l;
        for (StoredUserEntry<NameAndId> e : new ArrayList<>(list.getEntries())) { NameAndId u = e.getUser(); if (u != null && name.equalsIgnoreCase(u.name())) l.add(u); }
        return l;
    }

    /** Is he let in by his name, when the game has not found his number on the list. */
    public static boolean named(UserWhiteList list, NameAndId who) { return who != null && byName() && !alike(list, who.name()).isEmpty(); }

    /** Before the game takes him off the list by his number: every other spelling of the name goes too, or he would still be let in by it. */
    public static void drop(UserWhiteList list, NameAndId who) {
        if (busy || who == null || !byName()) return;
        busy = true;
        try { for (NameAndId u : alike(list, who.name())) if (!u.id().equals(who.id())) list.remove(u); }
        finally { busy = false; }
    }

    /** Somebody has been turned away because he is not on the list: the owner's bot hears of it, of one name not more often than once in ten minutes. */
    public static void knocked(NameAndId who, Component why) {
        if (who == null || why == null || !(why.getContents() instanceof TranslatableContents t) || !"multiplayer.disconnect.not_whitelisted".equals(t.getKey())) return;
        long now = System.currentTimeMillis(); String key = String.valueOf(who.name()).toLowerCase(Locale.ROOT);
        KNOCKED.values().removeIf(at -> now - at > 600_000L);
        if (KNOCKED.size() > 500 || KNOCKED.putIfAbsent(key, now) != null) return;
        Link.tell("ml:gate", who.name(), "");
    }

    /** One line in the server's log at its start, so that the owner can see which way the list is read. */
    static void hello() {
        var s = War.server; if (s == null || !s.isDedicatedServer()) return;
        // the first words in plain letters: a server that nobody has told its language writes question marks for Russian ones, and the installer looks for this line
        System.out.println("[MONOLITH] " + (s.usesAuthentication() ? "whitelist by number: белый список читается по номеру игрока, как в игре (сервер проверяет лицензию)"
                : Conf.main.whitelist_by_name ? "whitelist by name: белый список читается по нику, регистр букв не важен (сервер без проверки лицензии)"
                : "whitelist by number: белый список читается по номеру игрока, как в игре (whitelist_by_name выключен в server.json)"));
    }

    private Gate() { }
}
