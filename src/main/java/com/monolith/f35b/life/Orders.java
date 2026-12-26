package com.monolith.f35b.life;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.monolith.f35b.suit.Staff;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/** /life and /season: a look at oneself for everybody, the rest for the owner and the console. */
final class Orders {
    private static final String[] STAT = {"strength", "stamina", "agility", "hardy"};
    private static final SuggestionProvider<CommandSourceStack> NAMES = (c, b) -> SharedSuggestionProvider.suggest(c.getSource().getServer().getPlayerList().getPlayers().stream().map(p -> p.getGameProfile().name()), b),
            STATS = (c, b) -> SharedSuggestionProvider.suggest(List.of(STAT), b), SEASONS = (c, b) -> SharedSuggestionProvider.suggest(List.of(Almanac.ID), b);
    private static boolean may(CommandSourceStack s) { return !(s.getEntity() instanceof ServerPlayer p) || Staff.commander(p); }
    private static int say(CommandContext<CommandSourceStack> c, Component t) { c.getSource().sendSuccess(() -> t, false); return 1; }
    /** The player named, or the one who asks. */
    private static ServerPlayer who(CommandContext<CommandSourceStack> c, boolean named) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        if (!named) return c.getSource().getPlayerOrException();
        ServerPlayer p = c.getSource().getServer().getPlayerList().getPlayerByName(StringArgumentType.getString(c, "who"));
        if (p == null) throw new com.mojang.brigadier.exceptions.SimpleCommandExceptionType(Component.translatable("life.monolith_f35b.cmd_nobody")).create();
        return p;
    }
    private static int heal(CommandContext<CommandSourceStack> c, boolean named) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = who(c, named); Body b = Life.body(p); if (b.down) Life.rise(p, p.getMaxHealth()); b.fresh(); p.setHealth(p.getMaxHealth()); Life.live(p).fresh = true; Life.dirty = true;
        return say(c, Component.translatable("life.monolith_f35b.cmd_healed", p.getGameProfile().name()));
    }
    private static int status(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException(); Body b = Life.body(p); Life.Live v = Life.live(p);
        return say(c, Component.translatable("life.monolith_f35b.cmd_status", Math.round(b.blood), Math.round(b.pain()), Math.round(b.wind), Math.round(b.windMax()), v.air, v.feels, b.level(0), b.level(1), b.level(2), b.level(3)));
    }
    private static int season(CommandContext<CommandSourceStack> c) {
        if (!Year.on) return say(c, Component.translatable("life.monolith_f35b.cmd_no_seasons"));
        double share = Almanac.dayShare(Year.y, Year.swing);
        return say(c, Component.translatable("life.monolith_f35b.cmd_season", Component.translatable("life.monolith_f35b.name_" + Almanac.ID[Year.season()]), Almanac.dayOf(Year.y, Year.seasonDays), Year.seasonDays, String.format("%.1f", Almanac.minutesOfLight(share)), String.format("%.1f", 20 - Almanac.minutesOfLight(share))));
    }
    private static int set(CommandContext<CommandSourceStack> c, int day) {
        String s = StringArgumentType.getString(c, "season"); int k = List.of(Almanac.ID).indexOf(s); if (k < 0) { c.getSource().sendFailure(Component.translatable("life.monolith_f35b.cmd_bad_season")); return 0; }
        Year.set(k, day); return say(c, Component.translatable("life.monolith_f35b.cmd_season_set", Component.translatable("life.monolith_f35b.name_" + s), day));
    }

    static void init() {
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> {
            d.register(literal("life").executes(Orders::status)
                    .then(literal("heal").requires(Orders::may).executes(c -> heal(c, false)).then(argument("who", StringArgumentType.word()).suggests(NAMES).executes(c -> heal(c, true))))
                    .then(literal("down").requires(Orders::may).then(argument("who", StringArgumentType.word()).suggests(NAMES).executes(c -> { ServerPlayer p = who(c, true); Life.fell(p); return say(c, Component.literal("ok")); })))
                    .then(literal("level").requires(Orders::may).then(argument("who", StringArgumentType.word()).suggests(NAMES).then(argument("stat", StringArgumentType.word()).suggests(STATS).then(argument("level", IntegerArgumentType.integer(0, Body.TOP)).executes(c -> {
                        ServerPlayer p = who(c, true); int s = List.of(STAT).indexOf(StringArgumentType.getString(c, "stat")), l = IntegerArgumentType.getInteger(c, "level"); if (s < 0) { c.getSource().sendFailure(Component.translatable("life.monolith_f35b.cmd_bad_stat")); return 0; }
                        Life.body(p).xp[s] = Body.need(l); Life.live(p).fresh = true; Life.live(p).levels = null; Life.dirty = true; return say(c, Component.translatable("life.monolith_f35b.cmd_level", p.getGameProfile().name(), STAT[s], l)); })))))
                    .then(literal("reload").requires(Orders::may).executes(c -> { Life.save(); Life.reload(); return say(c, Component.translatable("life.monolith_f35b.cmd_reloaded")); })));
            d.register(literal("season").executes(Orders::season)
                    .then(literal("set").requires(Orders::may).then(argument("season", StringArgumentType.word()).suggests(SEASONS).executes(c -> set(c, 1)).then(argument("day", IntegerArgumentType.integer(1, 365)).executes(c -> set(c, IntegerArgumentType.getInteger(c, "day")))))));
        });
    }
    private Orders() { }
}
