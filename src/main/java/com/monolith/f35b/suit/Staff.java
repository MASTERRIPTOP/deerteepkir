package com.monolith.f35b.suit;

import com.monolith.f35b.net.ModNetwork;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.WeakHashMap;

/** Ranks are handed out by the commander: the owner of the world or an operator of the server. He also has the last word on the pictures people wear. */
public final class Staff {
    public static final List<String> NAMES = List.of("none", "private", "corporal", "sergeant", "sergeant_major", "lieutenant", "captain", "colonel", "general");
    public static final int GIVE_RANK = 0, BAR_CHEVRON = 1;
    private static final WeakHashMap<ServerPlayer, Long> SEWN = new WeakHashMap<>();

    public static boolean commander(ServerPlayer p) { var s = p.level().getServer(); return s.isSingleplayerOwner(p.nameAndId()) || s.getPlayerList().isOp(p.nameAndId()); }
    private static Component t(String k, Object... a) { return Component.translatable("look.monolith_f35b." + k, a); }

    public static void promote(ServerPlayer who, int rank) {
        rank = Math.max(0, Math.min(Look.RANKS, rank));
        if (Look.rank(who) == rank) return;
        who.setAttached(Look.RANK, rank);
        who.displayClientMessage(t("promoted", t("rank_" + rank)), true);
    }
    /** Takes the picture off and allows no other until the bar is lifted. */
    public static void bar(ServerPlayer who, boolean on) {
        who.setAttached(Look.BARRED, on ? true : null);
        if (on) who.removeAttached(Look.CHEVRON);
        who.displayClientMessage(t(on ? "chevron_barred" : "chevron_allowed"), true);
    }

    /** From the list of the commander. */
    public static void order(ServerPlayer by, UUID whom, int what, int rank) {
        if (!commander(by)) return;
        ServerPlayer who = by.level().getServer().getPlayerList().getPlayer(whom);
        if (who != null) { if (what == GIVE_RANK) promote(who, rank); else if (what == BAR_CHEVRON) bar(who, rank != 0); }
        roster(by);
    }
    public static void roster(ServerPlayer to) {
        if (!commander(to)) { to.displayClientMessage(t("not_commander"), true); return; }
        List<ModNetwork.Man> l = new ArrayList<>();
        for (ServerPlayer p : to.level().getServer().getPlayerList().getPlayers()) l.add(new ModNetwork.Man(p.getUUID(), p.getGameProfile().name(), Look.rank(p), p.getAttachedOrElse(Look.TYPE, Look.PLAIN).flag(), p.hasAttached(Look.CHEVRON), p.getAttachedOrElse(Look.BARRED, false)));
        l.sort(java.util.Comparator.comparingInt((ModNetwork.Man m) -> -m.rank()).thenComparing(ModNetwork.Man::name, String.CASE_INSENSITIVE_ORDER));
        ServerPlayNetworking.send(to, new ModNetwork.Roster(l.size() > 500 ? l.subList(0, 500) : l));
    }

    /** A new picture, or none. Only the exact size is taken, and not more often than every two seconds. */
    public static void sew(ServerPlayer p, byte[] picture) {
        if (picture.length == 0) { p.removeAttached(Look.CHEVRON); return; }
        if (picture.length != Look.BYTES) return;
        if (p.getAttachedOrElse(Look.BARRED, false)) { p.displayClientMessage(t("chevron_barred"), true); return; }
        long now = System.currentTimeMillis(); if (now - SEWN.getOrDefault(p, 0L) < 2000) { p.displayClientMessage(t("chevron_wait"), true); return; }
        SEWN.put(p, now); p.setAttached(Look.CHEVRON, picture);
    }

    static void init() {
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(Commands.literal("army").requires(Staff::may)
                .then(Commands.literal("rank").then(Commands.argument("who", EntityArgument.players()).then(Commands.argument("rank", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(NAMES, b)).executes(c -> {
                    int r = NAMES.indexOf(StringArgumentType.getString(c, "rank"));
                    if (r < 0) { c.getSource().sendFailure(t("no_rank")); return 0; }
                    var all = EntityArgument.getPlayers(c, "who");
                    for (ServerPlayer p : all) { promote(p, r); c.getSource().sendSuccess(() -> t("given", p.getDisplayName(), t("rank_" + r)), true); }
                    return all.size();
                }))))
                .then(Commands.literal("chevron").then(Commands.literal("forbid").then(Commands.argument("who", EntityArgument.player()).executes(c -> { bar(EntityArgument.getPlayer(c, "who"), true); return 1; })))
                        .then(Commands.literal("allow").then(Commands.argument("who", EntityArgument.player()).executes(c -> { bar(EntityArgument.getPlayer(c, "who"), false); return 1; }))))));
    }
    private static boolean may(CommandSourceStack s) { return !(s.getEntity() instanceof ServerPlayer p) || commander(p); }
    private Staff() { }
}
