package com.monolith.world;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.monolith.world.core.Geo;
import com.monolith.world.core.Layout;
import com.monolith.world.core.Mark;
import com.monolith.world.core.Planet;
import com.monolith.world.core.Site;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** /mw: where am I, what is where, a journey between peaceful towns, the newcomer's kit; for the staff: gates, places, checks. */
final class Cmd {
    private Cmd() { }
    static boolean staff(CommandSourceStack s) { return !(s.getEntity() instanceof ServerPlayer p) || Peace.staff(p); }
    private static int say(CommandContext<CommandSourceStack> c, String s) { c.getSource().sendSuccess(() -> Component.literal(s), false); return 1; }
    private static int fail(CommandContext<CommandSourceStack> c, String s) { c.getSource().sendFailure(Component.literal(s)); return 0; }
    private static Layout L() { return Planet.get().layout; }
    private static String s(CommandContext<CommandSourceStack> c, String k) { return StringArgumentType.getString(c, k); }
    static Site find(String q) { q = q.trim(); for (Site s : L().sites) if (s.id.equalsIgnoreCase(q) || s.name.equalsIgnoreCase(q)) return s; String lo = q.toLowerCase(Locale.ROOT); for (Site s : L().sites) if (s.name.toLowerCase(Locale.ROOT).contains(lo) || s.id.contains(lo)) return s; return null; }
    /** Where one arrives at a place: its square, on the ground. */
    static int[] arrive(Site s) { return arrive(s, Planet.NOW); }
    /** The same as the map of an older edition had it. The fourth number is the way one looks. */
    static int[] arrive(Site s, int ed) { for (Mark m : s.marks(ed)) if (m.kind.equals("spawn") || m.kind.equals("plaza")) return new int[]{m.x, m.y, m.z, Math.round(Float.parseFloat(m.get("yaw", "0")))}; return new int[]{s.x, Planet.get().ground(s.x, s.z) + 1, s.z, 0}; }
    /** Every other square on which the maps before this one let people appear. */
    static List<int[]> arrivals(Site s) { int[] now = arrive(s); List<int[]> l = new ArrayList<>(); for (int ed = 0; ed < Planet.NOW; ed++) { int[] q = arrive(s, ed); if (q[0] == now[0] && q[2] == now[2]) continue; boolean had = false; for (int[] o : l) had |= o[0] == q[0] && o[2] == q[2]; if (!had) l.add(q); } return l; }
    static String code(int x, int z) { int a = Math.floorDiv(x + Geo.HALF, 512), b = Math.floorDiv(z + Geo.HALF, 512); return (a >= 26 ? "A" : "") + (char) ('A' + a % 26) + "-" + (b + 1); }

    static void init() {
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> {
            var places = (com.mojang.brigadier.suggestion.SuggestionProvider<CommandSourceStack>) (c, b) -> SharedSuggestionProvider.suggest(L().sites.stream().filter(x -> x.peace).map(x -> x.name), b);
            var all = (com.mojang.brigadier.suggestion.SuggestionProvider<CommandSourceStack>) (c, b) -> SharedSuggestionProvider.suggest(L().sites.stream().filter(x -> x.rank >= 1).map(x -> x.id), b);
            var gates = (com.mojang.brigadier.suggestion.SuggestionProvider<CommandSourceStack>) (c, b) -> SharedSuggestionProvider.suggest(Gates.ALL.keySet(), b);
            d.register(Commands.literal("mw").executes(Cmd::where)
                    .then(Commands.literal("where").executes(Cmd::where))
                    .then(Commands.literal("places").executes(c -> places(c, false)).then(Commands.literal("all").requires(Cmd::staff).executes(c -> places(c, true))))
                    .then(Commands.literal("go").then(Commands.argument("place", StringArgumentType.greedyString()).suggests(places).executes(Cmd::go)))
                    .then(Commands.literal("kit").executes(Cmd::kit))
                    .then(Commands.literal("tp").requires(Cmd::staff).then(Commands.argument("place", StringArgumentType.greedyString()).suggests(all).executes(Cmd::tp)))
                    .then(Commands.literal("gate").requires(Cmd::staff).executes(c -> { StringBuilder b = new StringBuilder(); for (Gates.Gate g : Gates.ALL.values()) b.append(g.id).append(" «").append(g.name).append("»: ").append(g.moving() ? "движется" : g.open() ? "открыты" : "закрыты").append('\n'); return say(c, b.isEmpty() ? "ворот нет" : b.toString().strip()); })
                            .then(Commands.argument("id", StringArgumentType.word()).suggests(gates)
                                    .then(Commands.literal("open").executes(c -> gate(c, 1))).then(Commands.literal("close").executes(c -> gate(c, 0))).then(Commands.literal("toggle").executes(c -> gate(c, -1)))))
                    .then(Commands.literal("wake").requires(Cmd::staff).executes(c -> { ServerLevel l = c.getSource().getLevel(); var p = c.getSource().getPosition(); Site st = L().at((int) p.x, (int) p.z); if (st == null) return fail(c, "здесь нет места с именем"); int left = Brain.wake(c.getSource().getServer(), l, st, 400, true); return say(c, st.name + ": оживлено, отметок " + st.marks().size()); })
                            .then(Commands.literal("again").executes(c -> { var p = c.getSource().getPosition(); Site st = L().at((int) p.x, (int) p.z); if (st == null) return fail(c, "здесь нет места с именем"); State.now.done.remove(st.id); State.dirty = true; return say(c, st.name + ": будет оживлено заново (старые бойцы и техника остаются)"); })))
                    .then(Commands.literal("season").executes(c -> say(c, Events.season()))
                            .then(Commands.literal("start").requires(Cmd::staff).executes(c -> { Events.restart(c.getSource().getServer().overworld()); return say(c, "Сезон начат заново: день 1, бункеры дают ключ I, замки хранилища пусты.\n" + Events.season()); })))
                    .then(Commands.literal("event").requires(Cmd::staff)
                            .then(Commands.literal("bunker").executes(c -> bunker(c, "")).then(Commands.argument("id", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(L().sites.stream().filter(x -> x.type.equals("bunker")).map(x -> x.id), b)).executes(c -> bunker(c, s(c, "id")))))
                            .then(Commands.literal("close").executes(c -> { Site b = Events.bunker(); if (b == null || State.now.bunkerUntil <= 0) return fail(c, "бункер не открыт"); Events.shut(c.getSource().getServer(), c.getSource().getLevel(), b, System.currentTimeMillis()); return say(c, b.name + ": закрыт"); }))
                            .then(Commands.literal("drop").executes(c -> drop(c, false)).then(Commands.literal("far").executes(c -> drop(c, true)))))
                    .then(Commands.literal("key").requires(Cmd::staff).then(Commands.argument("n", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 4)).executes(c -> { ServerPlayer p = c.getSource().getPlayerOrException(); int n = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "n"); if (!p.getInventory().add(Events.key(n))) p.drop(Events.key(n), false); return say(c, "выдан ключ Монолита " + Events.ROMAN[n - 1]); })))
                    .then(Commands.literal("pass").requires(Cmd::staff).executes(c -> say(c, Pass.state()))
                            .then(Commands.literal("on").executes(c -> { Conf.now.citadel_by_key = true; Conf.write(); return say(c, Pass.state()); })).then(Commands.literal("off").executes(c -> { Conf.now.citadel_by_key = false; Conf.write(); return say(c, Pass.state()); })))
                    .then(Commands.literal("locks").requires(Cmd::staff).executes(c -> say(c, Locks.state()))
                            .then(Commands.literal("fill").then(Commands.argument("n", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 4)).then(Commands.argument("who", StringArgumentType.word()).executes(c -> { Locks.fill(c.getSource().getServer().overworld(), s(c, "who"), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "n")); return say(c, Locks.state()); }))))
                            .then(Commands.literal("clear").executes(c -> { Locks.clear(c.getSource().getServer().overworld()); return say(c, "Замки пусты, хранилище заперто"); })))
                    // when the map is as rich again as at first; the staff may have it so at once
                    .then(Commands.literal("fresh").executes(c -> say(c, Fresh.when()))
                            .then(Commands.literal("now").requires(Cmd::staff).executes(c -> { if (Fresh.period() == 0) return fail(c, "обновление выключено: refill_hours 0"); Fresh.renew(c.getSource().getServer(), c.getSource().getServer().overworld(), Math.max(State.now.fresh + 1, System.currentTimeMillis())); return say(c, "Карта обновлена сейчас. " + Fresh.when()); })))
                    // the turn of the year: how long it is till then; the staff may have the show, the aircraft or an empty square at any time
                    .then(Commands.literal("newyear").executes(c -> say(c, NewYear.state()))
                            .then(Commands.literal("show").requires(Cmd::staff).executes(c -> newYear(c, Conf.now.new_year_minutes)).then(Commands.argument("minutes", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 60)).executes(c -> newYear(c, com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "minutes")))))
                            .then(Commands.literal("stop").requires(Cmd::staff).executes(c -> { NewYear.stop(); return say(c, "Салют остановлен"); }))
                            .then(Commands.literal("plane").requires(Cmd::staff).executes(c -> { NewYear.drop(c.getSource().getServer(), c.getSource().getServer().overworld()); return say(c, "Самолёт с подарками заходит на площадь Мирного"); }))
                            .then(Commands.literal("clock").requires(q -> staff(q) && System.getProperty("monolith.trial") != null).then(Commands.argument("at", StringArgumentType.greedyString()).executes(c -> say(c, NewYear.clock(s(c, "at"))))))        // only for trials: another hour than the world outside has
                            .then(Commands.literal("on").requires(Cmd::staff).executes(c -> { Conf.now.new_year = true; Conf.write(); return say(c, NewYear.state()); }))
                            .then(Commands.literal("off").requires(Cmd::staff).executes(c -> { Conf.now.new_year = false; Conf.write(); NewYear.stop(); return say(c, "Праздник выключен, площадь станет прежней за минуту, пока кто-нибудь рядом"); })))
                    .then(Commands.literal("board").requires(Cmd::staff).executes(c -> { List<String> l = new ArrayList<>(Events.board(c.getSource().getServer())); l.removeIf(q -> q.startsWith("mwboard citadel") || q.startsWith("mwboard fresh")); for (String q : l) c.getSource().sendSuccess(() -> Component.literal(q), false); return l.size(); }))
                    .then(Commands.literal("reload").requires(Cmd::staff).executes(c -> say(c, Conf.load())))
                    // how the block at his feet, or where the command is run, is kept from strangers
                    .then(Commands.literal("ward").requires(Cmd::staff).executes(c -> say(c, Ward.verdict(c.getSource().getLevel(), net.minecraft.core.BlockPos.containing(c.getSource().getPosition())))))
                    // the land and the places of the map as they were, where they have been blown up
                    .then(Commands.literal("land").requires(Cmd::staff).executes(c -> land(c, 60, false)).then(Commands.literal("look").executes(c -> land(c, 60, true)).then(Commands.argument("blocks", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 300)).executes(c -> land(c, com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "blocks"), true))))
                            .then(Commands.argument("blocks", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 300)).executes(c -> land(c, com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "blocks"), false))))
                    .then(Commands.literal("mend").requires(Cmd::staff).executes(Cmd::mended)
                            .then(Commands.literal("here").executes(c -> { var p = c.getSource().getPosition(); int n = Mend.again(c.getSource().getLevel(), (int) Math.floor(p.x), (int) Math.floor(p.z), 10); return say(c, "Чищу заново " + n + " чанков вокруг. Итог: /mw mend"); }))
                            .then(Commands.literal("look").executes(c -> { var p = c.getSource().getPosition(); int[] n = Mend.survey(c.getSource().getLevel(), (int) Math.floor(p.x), (int) Math.floor(p.z), 10); String s = "MWROADS chunks=" + n[0] + " columns=" + n[1] + " grown=" + n[2] + " light=" + n[4] + " beside=" + n[3] + " what=" + Mend.found; System.out.println(s); return say(c, "Дороги вокруг: чанков с дорогой " + n[0] + ", на дороге мешает проехать " + n[2] + ", свисает лиан и травы " + n[4] + ", рядом с дорогой растёт " + n[3] + "\n" + s); })))
                    .then(Commands.literal("check").requires(Cmd::staff).executes(Cmd::check)));
        });
    }

    /** Opens the bunker whose turn it is, or the one that is named. */
    private static int bunker(CommandContext<CommandSourceStack> c, String id) {
        if (State.now.bunkerUntil > 0) return fail(c, "бункер уже открыт: " + Events.bunker().name); if (!id.isEmpty()) { Site q = L().byId(id); if (q == null || !q.type.equals("bunker")) return fail(c, "нет такого бункера: " + id); State.now.bunkerAt = id; State.dirty = true; }
        Site b = Events.bunker(); if (b == null) return fail(c, "бункера в этом мире нет"); Events.open(c.getSource().getServer(), c.getSource().getServer().overworld(), b, System.currentTimeMillis()); return say(c, b.name + ": открыт, " + b.x + " " + b.z);
    }
    /** Calls the load down: near whoever asks for it, or anywhere in the world, as the hour does. */
    private static int drop(CommandContext<CommandSourceStack> c, boolean far) {
        if (State.now.dropAt != null) return fail(c, "прошлый груз ещё лежит: " + State.now.dropAt[0] + " " + State.now.dropAt[1] + " " + State.now.dropAt[2]); if (far) { State.now.dropNext = 1; State.dirty = true; return say(c, "груз падает где-то в мире, сейчас скажут где"); }
        var p = c.getSource().getPosition(); int[] q = Events.spot((int) p.x, (int) p.z); if (q == null) return fail(c, "рядом нет ничьей сухой земли"); Events.land(c.getSource().getServer(), c.getSource().getServer().overworld(), q[0], q[1], System.currentTimeMillis()); return say(c, "груз упал: " + q[0] + " " + q[1]);
    }
    private static int where(CommandContext<CommandSourceStack> c) {
        var p = c.getSource().getPosition(); int x = (int) Math.floor(p.x), z = (int) Math.floor(p.z); Layout.Col col = L().col(x, z, new Layout.Col()); Site s = L().at(x, z);
        Site near = null; double best = 1e9; for (Site q : L().sites) if (q.rank >= 1) { double dd = Geo.dist(x, z, q.x, q.z); if (dd < best) { best = dd; near = q; } }
        String t = (s != null ? "«" + s.name + "»" + (s.peace ? " (мирная зона)" : Ward.is(s) && Conf.now.ward ? " (приват Монолита: не ломают, не строят, не телепортируют)" : s.hostile ? " (запретная зона)" : "") + ", " : "") + Geo.LAND_RU[col.land < 0 ? Geo.ISLES : col.land] + ", область " + code(Geo.wrap(x), Geo.wrap(z)) + ", " + Geo.wrap(x) + " " + Geo.wrap(z);
        if (near != null && near != s) t += "\nБлижайшее: «" + near.name + "», " + (int) best + " блоков, " + side(Geo.delta(x, near.x), Geo.delta(z, near.z)) + " (" + near.x + " " + near.z + ")";
        return say(c, t);
    }
    static String side(double dx, double dz) { String[] n = {"на север", "на северо-восток", "на восток", "на юго-восток", "на юг", "на юго-запад", "на запад", "на северо-запад"}; return n[Math.floorMod((int) Math.round(Math.atan2(dx, -dz) / (Math.PI / 4)), 8)]; }

    private static int places(CommandContext<CommandSourceStack> c, boolean all) {
        StringBuilder b = new StringBuilder("Места мира (x z):\n"); int n = 0;
        for (Site s : L().sites) { if (!all && s.rank < 2 && !s.peace) continue; if (all && s.rank < 1) continue; b.append(s.peace ? "☮ " : s.hostile ? "⚔ " : "• ").append(s.name).append(": ").append(s.x).append(' ').append(s.z).append(all ? " [" + s.id + "]" : "").append('\n'); if (++n >= 70) break; }
        return say(c, b.toString().strip());
    }
    private static int go(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException(); Site to = find(s(c, "place")); if (to == null || !to.peace) return fail(c, "Такого мирного города нет. Список: /mw places");
        boolean boss = Peace.staff(p);
        if (!boss) {
            if (!Peace.at(p.getBlockX(), p.getBlockZ())) return fail(c, "В путь отправляются только из мирного города");
            if (p.getVehicle() != null) return fail(c, "Сначала выйди из техники: её возят сами");
            long left = State.now.travel.getOrDefault(p.getStringUUID(), 0L) + Conf.now.travel_minutes * 60_000L - System.currentTimeMillis(); if (left > 0) return fail(c, "Следующий рейс через " + (left / 60_000 + 1) + " мин");
            State.now.travel.put(p.getStringUUID(), System.currentTimeMillis()); State.dirty = true;
        }
        int[] q = arrive(to); p.teleportTo(c.getSource().getServer().overworld(), q[0] + 0.5, q[1] + 0.2, q[2] + 0.5, Set.of(), q[3], 0, true);
        return say(c, "Прибытие: " + to.name);
    }
    private static int tp(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException(); Site to = find(s(c, "place")); if (to == null) return fail(c, "нет такого места: /mw places all");
        int[] q = arrive(to); p.teleportTo(c.getSource().getServer().overworld(), q[0] + 0.5, q[1] + 0.2, q[2] + 0.5, Set.of(), p.getYRot(), p.getXRot(), true); return say(c, to.name + " " + q[0] + " " + q[1] + " " + q[2]);
    }
    private static int kit(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException(); if (!Peace.at(p.getBlockX(), p.getBlockZ())) return fail(c, "Набор новичка выдают в мирном городе");
        String r = giveKit(p); return r == null ? fail(c, "Набор новичка выдают один раз") : say(c, r);
    }
    /** Hands the newcomer's kit to a player; null if he has had it already. */
    /** The third number of a line of the kit: how many rounds are in the gun of the MONOLITH mod it names. */
    @SuppressWarnings("unchecked")
    private static void rounds(ItemStack st, String n) {
        var c = BuiltInRegistries.DATA_COMPONENT_TYPE.getOptional(Identifier.fromNamespaceAndPath("monolith_f35b", "gun_ammo")).orElse(null);
        try { if (c != null) st.set((net.minecraft.core.component.DataComponentType<Integer>) c, Math.max(0, Integer.parseInt(n))); } catch (NumberFormatException e) { /* it is given empty */ }
    }
    static String giveKit(ServerPlayer p) {
        if (State.now.kit.containsKey(p.getStringUUID())) return null;
        int n = 0; for (String line : Conf.now.kit) { String[] w = line.trim().split("\\s+"); Identifier id = Identifier.tryParse(w[0]); if (id == null) continue; Item it = BuiltInRegistries.ITEM.getOptional(id).orElse(null); if (it == null || it == Items.AIR) continue; int k = 1; try { if (w.length > 1) k = Math.max(1, Integer.parseInt(w[1])); } catch (NumberFormatException e) { k = 1; } ItemStack st = new ItemStack(it, k); if (w.length > 2) rounds(st, w[2]); if (!p.getInventory().add(st)) p.drop(st, false); n++; }
        State.now.kit.put(p.getStringUUID(), System.currentTimeMillis()); State.dirty = true; return "Набор новичка выдан: " + n + " предметов. Удачи, боец";
    }
    private static int newYear(CommandContext<CommandSourceStack> c, int minutes) { NewYear.begin(c.getSource().getServer(), true, minutes * 60, List.of()); return say(c, "Салют на " + minutes + " мин. Остановить: /mw newyear stop"); }
    private static int gate(CommandContext<CommandSourceStack> c, int want) {
        Gates.Gate g = Gates.find(s(c, "id")); if (g == null) return fail(c, "нет таких ворот: /mw gate"); Gates.set(g, want); return say(c, "«" + g.name + "»: " + (g.open() ? "открываются" : "закрываются"));
    }
    private static int land(CommandContext<CommandSourceStack> c, int r, boolean look) {
        ServerLevel l = c.getSource().getServer().overworld(); if (!WorldMod.on(l) || c.getSource().getLevel() != l) return fail(c, "это команда для мира карты"); var p = c.getSource().getPosition(); int n = Land.begin(c.getSource(), l, (int) Math.floor(p.x), (int) Math.floor(p.z), r, look);
        return say(c, look ? "Смотрю, что разбито в " + r + " блоках" : "Возвращаю землю и постройки карты в " + r + " блоках, чанков " + n + ". Скажу, когда закончу");
    }
    private static int mended(CommandContext<CommandSourceStack> c) {
        String s = "MWMEND on=" + Conf.now.tidy_roads + " looked=" + Mend.looked + " changed=" + Mend.changed + " columns=" + Mend.columns + " grown=" + Mend.grown + " waiting=" + Mend.waiting();
        System.out.println(s);
        return say(c, (Conf.now.tidy_roads ? "Порядок на дорогах включён" : "Порядок на дорогах выключен (tidy_roads)") + ". С запуска сервера: проверено чанков " + Mend.looked + ", поправлено " + Mend.changed + ", в городах заменено столбцов " + Mend.columns + ", с дорог убрано " + Mend.grown + ", в очереди " + Mend.waiting() + "\n" + s);
    }
    private static int check(CommandContext<CommandSourceStack> c) {
        ServerLevel l = c.getSource().getServer().overworld(); List<String> o = new ArrayList<>();
        o.add("MWCHECK world " + (WorldMod.on(l) ? "looped " + Geo.SIZE : "NOT the looped world")); o.add("MWCHECK places " + L().sites.size() + " roads " + L().roads.count() + " gates " + Gates.ALL.size());
        o.add("MWCHECK ward " + (Conf.now.ward ? String.join(",", Conf.now.ward_places) + (Conf.now.ward_no_escape ? "" : " way out free") : "off") + ", the mod " + Hook.wards); o.add("MWCHECK arsenal " + Brain.ARSENAL + " made " + Brain.made + " failed " + Brain.failed + " carried " + Wrap.moved + " hook " + Hook.state);
        o.add("MWCHECK missing blocks " + LoopGenerator.MISSING.size() + (LoopGenerator.MISSING.isEmpty() ? "" : " e.g. " + LoopGenerator.MISSING.iterator().next()) + " unknown blocks " + LoopGenerator.BAD.size() + (LoopGenerator.BAD.isEmpty() ? "" : " " + LoopGenerator.BAD));
        var rs = l.getRespawnData(); o.add("MWCHECK spawn " + rs.pos().getX() + " " + rs.pos().getY() + " " + rs.pos().getZ() + " yaw " + Math.round(rs.yaw()) + " edition " + State.now.edition + " bunker " + State.now.bunkerAt + " locks " + Locks.filled() + " of " + Locks.need());
        for (Gates.Gate g : Gates.ALL.values()) { int[] st = g.st(); o.add("MWCHECK gate " + g.id + " at " + st[0] + " of " + g.max + " wants " + st[1] + " leaves " + g.leaves.size() + " levers " + g.levers); }
        int marks = 0, done = 0; for (Site s : L().sites) { String dn = State.now.done.getOrDefault(s.id, ""); if (!dn.isEmpty()) { marks += s.marks().size(); for (char ch : dn.toCharArray()) if (ch == '1') done++; } } o.add("MWCHECK awake marks " + done + " of " + marks);
        o.add(NewYear.check());
        for (String s : o) { System.out.println(s); } return say(c, String.join("\n", o));
    }
}
