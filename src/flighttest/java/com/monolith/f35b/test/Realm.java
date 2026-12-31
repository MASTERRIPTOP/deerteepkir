package com.monolith.f35b.test;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.act.Captive;
import com.monolith.f35b.client.os.Lands;
import com.monolith.f35b.entity.GunBridge;
import com.monolith.f35b.entity.Sides;
import com.monolith.f35b.entity.SoldierEntity;
import com.monolith.f35b.os.Probe;
import com.monolith.f35b.war.Rig;
import com.monolith.f35b.war.War;
import net.minecraft.client.CameraType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.UUID;

/** Within a country and between two: a vote, treaties, prisoners. */
final class Realm {
    private Realm() { }
    private static CompoundTag tag(Object... kv) { CompoundTag t = new CompoundTag(); for (int i = 0; i < kv.length; i += 2) switch (kv[i + 1]) { case Integer v -> t.putInt((String) kv[i], v); case Long v -> t.putLong((String) kv[i], v); case Boolean v -> t.putBoolean((String) kv[i], v); default -> t.putString((String) kv[i], String.valueOf(kv[i + 1])); } return t; }
    private static CompoundTag home() { return Lands.mine.getCompoundOrEmpty("in"); }
    private static CompoundTag pact(String id) { var l = home().getListOrEmpty("pacts"); for (int i = 0; i < l.size(); i++) if (l.getCompoundOrEmpty(i).getStringOr("id", "").equals(id)) return l.getCompoundOrEmpty(i); return new CompoundTag(); }
    private static void ask(Autopilot a) { a.run(m -> com.monolith.f35b.client.os.Os.send("w.open", "w", "nation")); }
    private static ServerPlayer me(net.minecraft.server.level.ServerLevel l) { return l.getServer().getPlayerList().getPlayerByName(net.minecraft.client.Minecraft.getInstance().getUser().getName()); }
    private static int near(Autopilot a, int id) { return a.srv(l -> (int) l.getEntity(id).distanceTo(me(l))); }
    private static void shut(Autopilot a) { a.run(m -> { if (m.screen != null) m.screen.onClose(); }); a.waitTicks(4); }

    static void politics(Autopilot a) {
        final int X = 152000; a.clean(X); a.sweep(); a.calm(); a.cmd("gamemode creative @a"); a.russian(); String me = a.get(m -> m.player.getStringUUID()), nick = a.get(m -> m.getUser().getName());
        a.srv(l -> { Rig.map(X, 0); return 0; }); int c = a.srv(l -> War.cell(X, 0)), gx = Rig.midX(c), gz = Rig.midZ(c); a.cmd("tp @a " + gx + " -60 " + (gz + 6) + " 180 20"); a.waitTicks(80); a.cmd("clear @a"); a.cmd("give @a monolith_f35b:pda"); a.waitTicks(10);
        String ours = a.srv(l -> Rig.rival(l, c, 1, "Монолит", "МОН", 0, "mono")), theirs = a.srv(l -> Rig.rival(l, c + 3, 1, "Северный союз", "СЕВ", 1, "se"));
        ServerPlayer john = a.srv(l -> Mate.join(l, "John", gx + 3, -60, gz + 4, 180)), emma = a.srv(l -> Mate.join(l, "Emma", gx - 3, -60, gz + 4, 180)), karl = a.srv(l -> Mate.join(l, "Karl", gx + 5, -60, gz + 6, 180)); for (String n : new String[]{"John", "Emma", "Karl"}) a.cmd("give " + n + " monolith_f35b:pda");
        a.srv(l -> { Rig.enlist(me, ours, War.LEADER); Rig.demote(ours); Rig.demote(theirs); Rig.enlist(john.getStringUUID(), ours, War.CITIZEN); Rig.enlist(emma.getStringUUID(), ours, War.CITIZEN); Rig.enlist(karl.getStringUUID(), theirs, War.LEADER); return 0; }); a.waitTicks(20);
        a.each("an election", () -> {
            a.os("nation"); a.key("Выборы"); Autopilot.sleep(400); a.shot("pol_01_before"); a.check(home().getCompoundOrEmpty("poll").getStringOr("noru", "").isEmpty(), "three citizens may vote: " + a.get(m -> home().getCompoundOrEmpty("poll").toString())); a.key("Объявить выборы"); Autopilot.sleep(300); a.key("Точно объявить?");
            a.check(a.wait(5, m -> home().getCompoundOrEmpty("poll").contains("left")), "the election is on"); a.srv(l -> { Probe.ask(john, "w.poll.run", tag("say", "Мир со всеми соседями и бензин каждому")); Probe.ask(emma, "w.poll.run", tag("say", "Больше танков")); return 0; }); ask(a); a.check(a.wait(4, m -> home().getCompoundOrEmpty("poll").getListOrEmpty("runs").size() == 3), "three stand, the leader among them");
            a.srv(l -> { Probe.ask(emma, "w.poll.vote", tag("id", me)); Probe.ask(emma, "w.poll.vote", tag("id", john.getStringUUID())); Probe.ask(john, "w.poll.vote", tag("id", john.getStringUUID())); Probe.ask(karl, "w.poll.vote", tag("id", me)); return 0; }); a.key("vote:" + nick); a.check(a.wait(4, m -> home().getCompoundOrEmpty("poll").getStringOr("mine", "").equals(me)), "his vote is counted"); Autopilot.sleep(300); a.shot("pol_02_votes");
            int given = a.get(m -> home().getCompoundOrEmpty("poll").getIntOr("given", 0)); a.check(given == 3, "one vote a citizen, the last word counts, a stranger has none: " + given); shut(a); a.srv(l -> { Rig.vote(ours); return 0; }); a.waitTicks(12); a.shot("pol_03_over"); String r = a.srv(l -> Rig.rule(ours)); a.check(r.equals("John 2, " + nick + " 1"), "two votes against one, John leads and he is an officer: " + r);
            a.os("nation"); a.key("Выборы"); Autopilot.sleep(500); a.shot("pol_04_after"); String no = a.get(m -> home().getCompoundOrEmpty("poll").getStringOr("noru", "")); a.check(no.startsWith("Следующие выборы через 7 дн"), "not again for a week: " + no); a.srv(l -> { Mate.leave(john); Rig.seen(john.getStringUUID(), 6); return 0; }); ask(a); a.check(a.wait(4, m -> home().getCompoundOrEmpty("poll").getStringOr("noru", "").isEmpty()), "unless the leader has not been seen for days"); shut(a);
            a.srv(l -> { Rig.enlist(john.getStringUUID(), ours, War.CITIZEN); Rig.enlist(me, ours, War.LEADER); return 0; }); a.waitTicks(10);
        });
        a.each("treaties", () -> {
            a.os("nation"); a.key("Договоры"); Autopilot.sleep(400); a.shot("pol_05_countries"); a.key("with:СЕВ"); Autopilot.sleep(300); a.key("Перемирие"); Autopilot.sleep(200); a.shot("pol_06_treaty"); a.key("Предложить"); a.check(a.wait(4, m -> !pact(theirs).getCompoundOrEmpty("bid").isEmpty()), "a truce is offered"); a.srv(l -> { Probe.ask(karl, "w.deal.yes", tag("id", ours)); return 0; });
            ask(a); a.check(a.wait(4, m -> pact(theirs).getListOrEmpty("deals").size() == 1), "and signed"); a.srv(l -> { Probe.ask(karl, "w.war", tag("id", ours)); return 0; }); a.check(a.srv(l -> Rig.relation(ours, theirs)) != War.ENEMY, "nobody declares war while it lasts");
            a.srv(l -> { Probe.ask(karl, "w.deal.bid", tag("id", ours, "kind", "trade", "days", 7)); return 0; }); ask(a); a.wait(4, m -> !pact(theirs).getCompoundOrEmpty("bid").isEmpty()); Autopilot.sleep(300); a.shot("pol_07_offer"); a.key("Подписать"); a.check(a.wait(4, m -> pact(theirs).getListOrEmpty("deals").size() == 2), "his trade treaty is signed in the window"); String b = a.srv(l -> Rig.bonus(me(l))); a.check(b.equals("0.05"), "both sell dearer: " + b);
            long gold = a.srv(l -> Rig.gold(ours)), his = a.srv(l -> Rig.gold(theirs)); a.key("Дань"); Autopilot.sleep(200); a.key("Платят нам"); a.run(m -> ((com.monolith.f35b.client.os.Ui.Field) Autopilot.part(com.monolith.f35b.client.os.OsScreen.front(), "daily")).set("700")); Autopilot.sleep(200); a.shot("pol_08_tribute"); a.key("Предложить"); a.wait(4, m -> !pact(theirs).getCompoundOrEmpty("bid").isEmpty()); a.srv(l -> { Probe.ask(karl, "w.deal.yes", tag("id", ours)); return 0; }); a.waitTicks(10);
            String g = a.srv(l -> (Rig.gold(ours) - gold) + " " + (Rig.gold(theirs) - his)); a.check(g.equals("700 -700"), "the first day is paid at once: " + g); a.srv(l -> { Rig.payday(ours, theirs); return 0; }); String g2 = a.srv(l -> (Rig.gold(ours) - gold) + " " + (Rig.gold(theirs) - his)); a.check(g2.equals("1400 -1400"), "and the next one a day later: " + g2);
            ask(a); Autopilot.sleep(700); a.shot("pol_09_three"); a.srv(l -> { Rig.gold(theirs, 100); Rig.payday(ours, theirs); return 0; }); a.check(a.srv(l -> Rig.deals(ours, theirs)).equals("truce trade"), "an empty treasury breaks it: " + a.srv(l -> Rig.deals(ours, theirs))); a.srv(l -> { Rig.expire(ours, theirs); return 0; }); a.check(a.srv(l -> Rig.deals(ours, theirs)).isEmpty(), "and their days run out"); a.srv(l -> { Probe.ask(karl, "w.war", tag("id", ours)); return 0; }); a.check(a.srv(l -> Rig.relation(ours, theirs)) == War.ENEMY, "after that war can be declared again"); shut(a);
            a.srv(l -> { String was = Rig.rule(ours); Rig.again(); return was.equals(Rig.rule(ours)) ? 0 : 1; }); a.check(a.srv(l -> Rig.nations()) == 2, "all of it is kept on the disk");
        });
        a.srv(l -> { Mate.leave(emma); Mate.leave(karl); return 0; });
    }

    private static int raider(Autopilot a, double x, double z, float yaw, int role) {
        return a.srv(l -> { SoldierEntity s = MonolithF35B.SOLDIER.create(l, EntitySpawnReason.TRIGGERED); s.side = Sides.ENEMY; s.role = role; s.home = UUID.randomUUID(); s.post = net.minecraft.core.BlockPos.containing(x, -60, z); s.watch = yaw; s.setPos(x, -60, z); s.setYRot(yaw); s.setYBodyRot(yaw); s.setYHeadRot(yaw); l.addFreshEntity(s); return s.getId(); });
    }
    private static SoldierEntity man(net.minecraft.server.level.ServerLevel l, int id) { return (SoldierEntity) l.getEntity(id); }
    /** Looks at him and presses the use key. */
    private static void use(Autopilot a, int id) { double[] p = a.srv(l -> { var e = l.getEntity(id); return new double[]{e.getX(), e.getY() + 1.1, e.getZ()}; }); a.look(p[0], p[1], p[2]); a.waitTicks(3); a.press(o -> o.keyUse); a.waitTicks(16); }

    static void prison(Autopilot a) {
        final int X = 153000; a.clean(X); a.sweep(); a.calm(); a.cmd("gamemode creative @a"); a.russian(); String me = a.get(m -> m.player.getStringUUID()); a.srv(l -> { Rig.map(X, 0); Rig.sure(true); return 0; }); int c = a.srv(l -> War.cell(X, 0)), gx = Rig.midX(c), gz = Rig.midZ(c);
        String ours = a.srv(l -> Rig.rival(l, c, 1, "Монолит", "МОН", 0, "mono")), theirs = a.srv(l -> Rig.rival(l, c + 3, 1, "Северный союз", "СЕВ", 1, "se")); a.srv(l -> { Rig.enlist(me, ours, War.LEADER); Rig.demote(ours); return 0; }); int fx = gx + 40, fz = gz + 40;
        a.each("hands up", () -> {
            a.cmd("tp @a " + fx + ".5 -60 " + fz + ".5 180 10"); a.waitTicks(60); a.cmd("clear @a"); a.cmd("give @a monolith_f35b:pda"); int id = raider(a, fx + 0.5, fz - 4.5, 0, SoldierEntity.RIFLE); a.waitTicks(30); a.shot("jail_01_raider"); double hp = a.srv(l -> { var s = man(l, id); for (int i = 0; i < 40 && s.yield == 0 && s.isAlive(); i++) { s.invulnerableTime = 0; s.hurtServer(l, l.damageSources().playerAttack(me(l)), 6); } return (double) s.getHealth() / s.getMaxHealth(); });
            a.waitTicks(12); a.check(a.srv(l -> man(l, id).yield) == 1 && a.get(m -> ((SoldierEntity) m.level.getEntity(id)).act()) == SoldierEntity.HANDS_UP, "hurt and alone he puts his hands up, with this much life left: " + hp); a.srv(l -> { var s = man(l, id); s.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO); s.setPos(fx + 0.5, -60, fz - 2.5); return 0; }); a.waitTicks(12); a.shot("jail_02_hands_up"); use(a, id); a.check(a.srv(l -> man(l, id).yield) == 1, "without a tie nothing happens"); a.cmd("item replace entity @a hotbar.0 with monolith_f35b:zip_tie 4"); a.run(m -> m.player.getInventory().setSelectedSlot(0)); a.waitTicks(5); use(a, id);
            a.check(a.srv(l -> man(l, id).yield) == 2, "with one he is tied"); a.waitTicks(10); a.shot("jail_03_tied"); a.cmd("tp @a " + (fx + 14) + ".5 -60 " + (fz + 6) + ".5 120 8"); a.waitTicks(130); int d = near(a, id); a.check(d <= 5, "he follows whoever has tied him: " + d + " m"); a.shot("jail_04_follows"); use(a, id); a.cmd("tp @a " + (fx + 4) + ".5 -60 " + (fz + 6) + ".5 -90 8"); a.waitTicks(60); a.check(near(a, id) > 6, "told to wait, he waits: " + near(a, id) + " m"); a.cmd("tp @a " + (fx + 11) + ".5 -60 " + (fz + 6) + ".5 -90 8"); a.waitTicks(10); use(a, id);
            // into a car and out of it
            int car = a.car("vega", fx + 8.5, fz + 12); a.waitTicks(20); a.sitIn(car); a.waitTicks(120); a.check(a.srv(l -> man(l, id).getVehicle() == l.getEntity(car)), "he gets into the car behind its driver"); a.view(CameraType.THIRD_PERSON_BACK); a.waitTicks(6); a.shot("jail_05_car"); a.srv(l -> { me(l).stopRiding(); return 0; }); a.waitTicks(20); a.view(CameraType.FIRST_PERSON); a.check(a.srv(l -> !man(l, id).isPassenger()), "and out of it with him");
            // enemies of his side and his own let him be
            a.check(a.srv(l -> !Sides.hostile(Sides.player(me(l)), man(l, id)) && !Sides.hostile(Sides.ENEMY, man(l, id))), "nobody takes him for an enemy any more");
            long money = a.srv(l -> Rig.money(me(l))); a.cmd("tp @a " + (gx + 6) + ".5 -60 " + (gz + 8) + ".5 140 8"); a.srv(l -> { man(l, id).setPos(gx + 8.5, -60, gz + 10.5); return 0; }); a.waitTicks(50); a.shot("jail_06_handed"); a.check(a.srv(l -> l.getEntity(id) == null) && a.srv(l -> Rig.cells(ours)).startsWith("1 "), "at the standard he is taken over: " + a.srv(l -> Rig.cells(ours))); long got = a.srv(l -> Rig.money(me(l))) - money; a.check(got == 160, "and paid for: " + got); a.sweep();
        });
        a.each("a barrel at the back", () -> {
            a.cmd("tp @a " + fx + ".5 -60 " + (fz + 30) + ".5 180 10"); a.waitTicks(40); int id = raider(a, fx + 0.5, fz + 24, 180, SoldierEntity.OFFICER); a.waitTicks(20); a.srv(l -> { me(l).setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.core.registries.BuiltInRegistries.ITEM.stream().filter(i -> i.getClass().getSimpleName().equals("GunItem")).findFirst().map(net.minecraft.world.item.ItemStack::new).orElseGet(() -> GunBridge.make("tacz:mil_ak12", 30, true))); return 0; }); a.waitTicks(10); a.check(a.srv(l -> man(l, id).yield) == 0, "from six metres nothing happens"); a.cmd("tp @a " + fx + ".5 -60 " + (fz + 27) + ".0 180 8"); boolean up = false; for (int i = 0; i < 12 && !up; i++) { a.waitTicks(10); up = a.srv(l -> man(l, id).yield) == 1; }
            a.shot("jail_07_behind"); a.check(up, "a gun at his back is enough"); a.cmd("item replace entity @a hotbar.0 with monolith_f35b:handcuffs"); a.waitTicks(5); use(a, id); a.check(a.srv(l -> man(l, id).yield == 2 && man(l, id).cuffed), "in cuffs"); a.srv(l -> { me(l).teleportTo(gx + 6.5, -60, gz + 8.5); man(l, id).setPos(gx + 8.5, -60, gz + 10.5); return 0; }); a.waitTicks(50); a.check(a.srv(l -> Rig.cells(ours)).startsWith("2 "), "two in the cells: " + a.srv(l -> Rig.cells(ours)));
        });
        a.each("the cells", () -> {
            a.cmd("gamemode creative @a"); a.cmd("item replace entity @a hotbar.5 with monolith_f35b:pda"); a.waitTicks(6); a.os("nation"); a.key("Люди"); Autopilot.sleep(300); a.key("Пленные 2", "Пленные"); Autopilot.sleep(500); a.shot("jail_08_cells"); String who = a.get(m -> home().getListOrEmpty("cells").getCompoundOrEmpty(1).getStringOr("n", "?")); a.key("ask:" + who); a.check(a.wait(6, m -> true) && a.srv(l -> Rig.caches()).startsWith("1 "), "the officer talks: " + a.srv(l -> Rig.caches())); Autopilot.sleep(700); a.shot("jail_09_talks");
            long gold = a.srv(l -> Rig.gold(ours)); a.key("Выкуп 240"); Autopilot.sleep(700); a.check(a.srv(l -> Rig.gold(ours)) == gold + 240 && a.srv(l -> Rig.cells(ours)).startsWith("1 "), "his own people pay for the other: " + (a.srv(l -> Rig.gold(ours)) - gold)); a.key("home"); a.key("app:map"); Autopilot.sleep(1500); a.shot("jail_10_map"); a.check(a.get(m -> com.monolith.f35b.client.os.Os.marks.stream().anyMatch(q -> q.getStringOr("n", "").equals("Тайник рейдеров"))), "it is on the map"); shut(a);
            int[] at = a.srv(l -> Rig.cache()); a.cmd("gamemode creative @a"); a.at(at[0] + 40, -40, at[1] + 30, at[0], -60, at[1]); boolean laid = false; for (int i = 0; i < 30 && !laid; i++) { a.waitTicks(10); laid = a.srv(l -> Rig.caches()).endsWith("laid"); } a.waitTicks(20); a.at(at[0] + 7, -55, at[1] + 8, at[0], -60, at[1]); a.waitTicks(10); a.shot("jail_11_cache"); a.check(laid, "it lies there when somebody comes: " + a.srv(l -> Rig.caches()));
            String in = a.srv(l -> { int men = l.getEntitiesOfClass(SoldierEntity.class, new net.minecraft.world.phys.AABB(at[0] - 12, -64, at[1] - 12, at[0] + 12, -50, at[1] + 12), s -> s.raider()).size(), n = 0; for (var p : net.minecraft.core.BlockPos.betweenClosed(at[0] - 1, -62, at[1] - 1, at[0] + 2, -56, at[1] + 1)) if (l.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity b) { b.unpackLootTable(me(l)); for (int i = 0; i < b.getContainerSize(); i++) if (!b.getItem(i).isEmpty()) n++; } return men + " men, " + n + " kinds of things"; }); a.check(in.startsWith("3 men") && !in.contains(" 0 kinds"), "guarded, and not empty: " + in);
            a.sweep(); a.cmd("tp @a " + (at[0] + 2) + " -60 " + (at[1] + 2)); a.waitTicks(40); a.check(a.srv(l -> Rig.caches()).equals("0 "), "found, and off the map: " + a.srv(l -> Rig.caches()));
        });
        a.each("a ransom", () -> {
            a.cmd("tp @a " + (gx + 6) + ".5 -60 " + (gz + 8) + ".5 140 8"); a.waitTicks(60); ServerPlayer john = a.srv(l -> Mate.join(l, "John", gx + 9, -60, gz + 9, 90)); a.srv(l -> { Rig.enlist(john.getStringUUID(), theirs, War.LEADER); Rig.demote(theirs); Rig.purse(john, 5000); john.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); Captive.testBind(john, me(l), 1); return 0; }); a.cmd("item replace entity @a hotbar.5 with monolith_f35b:pda"); a.cmd("give John monolith_f35b:pda"); a.waitTicks(10); a.os("nation"); a.key("Люди"); a.key("Пленные 2", "Пленные 1", "Пленные"); Autopilot.sleep(500); a.shot("jail_12_held");
            a.run(m -> ((com.monolith.f35b.client.os.Ui.Field) Autopilot.part(com.monolith.f35b.client.os.OsScreen.front(), "price")).set("1500")); Autopilot.sleep(200); a.key("Назвать цену"); a.check(a.wait(4, m -> home().getListOrEmpty("held").getCompoundOrEmpty(0).getLongOr("price", 0) == 1500), "a price is named"); Autopilot.sleep(400); a.shot("jail_13_price"); long gold = a.srv(l -> Rig.gold(ours)); a.srv(l -> { l.getServer().getCommands().performPrefixedCommand(john.createCommandSourceStack(), "ransom"); return 0; }); a.waitTicks(10);
            String r = a.srv(l -> { int cap = Rig.capital(theirs); return Captive.bound(john) + " " + Rig.purse(john) + " " + (Rig.gold(ours) - gold) + " " + (Math.hypot(john.getX() - Rig.midX(cap), john.getZ() - Rig.midZ(cap)) < 12); }); a.check(r.equals("false 3500 1500 true"), "he pays himself, is free and at home: " + r); shut(a);
            // the other way round: the player himself is taken
            a.cmd("gamemode survival @a"); a.srv(l -> { Rig.purse(me(l), 900); Rig.gold(ours, 4000); Captive.testBind(me(l), john, 2); Probe.ask(john, "w.cell.price", tag("id", me, "n", 1200)); return 0; }); a.waitTicks(20); a.shot("jail_14_taken"); a.os("nation"); a.key("Люди"); a.key("Пленные 2", "Пленные 1", "Пленные"); Autopilot.sleep(500); a.shot("jail_15_ours"); a.key("Из казны"); Autopilot.sleep(900); String q = a.srv(l -> Captive.bound(me(l)) + " " + Rig.gold(ours) + " " + Rig.purse(me(l))); a.check(q.equals("false 2800 900"), "the treasury buys him free: " + q); shut(a);
            // both sides let everybody go
            a.srv(l -> { Captive.testBind(john, me(l), 1); return 0; }); a.waitTicks(6); a.os("nation"); a.key("Договоры"); a.key("with:СЕВ"); Autopilot.sleep(300); a.key("Обмен"); Autopilot.sleep(200); a.shot("jail_16_swap"); a.key("Предложить"); Autopilot.sleep(500); a.srv(l -> { Probe.ask(john, "w.deal.yes", tag("id", ours)); return 0; }); a.check(!a.srv(l -> Captive.bound(john)), "an exchange frees him"); shut(a); a.srv(l -> { Mate.leave(john); Rig.sure(false); return 0; }); a.cmd("gamemode creative @a");
        });
    }
}
