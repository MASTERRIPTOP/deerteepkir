package com.monolith.f35b.test;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.StoryScene;
import com.monolith.f35b.entity.AirPostEntity;
import com.monolith.f35b.entity.DroneEntity;
import com.monolith.f35b.physics.V3;
import com.monolith.f35b.war.Ops;
import com.monolith.f35b.war.Story;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;

/** «Тень Монолита» from the first chapter to the last: the films, what is given, what has to happen for each chapter to be over. */
final class Tale {
    private Tale() { }
    private static ServerPlayer me(net.minecraft.server.level.ServerLevel l) { return l.players().get(0); }
    private static int chapter(Autopilot a) { return a.srv(l -> Story.man(me(l)).chapter); }
    private static boolean on(Autopilot a) { return a.srv(l -> Story.man(me(l)).on); }
    private static int have(Autopilot a, String what) { return a.srv(l -> { int n = 0; for (var s : me(l).getInventory().getNonEquipmentItems()) if (net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().equals(what)) n += s.getCount(); return n; }); }
    /** Empty pockets, but for the pocket computer: without it nobody hears him. */
    private static void fresh(Autopilot a) { a.cmd("clear @a"); a.cmd("item replace entity @a hotbar.8 with monolith_f35b:pda"); a.waitTicks(4); }
    /** The film comes, two pictures of it, and it is tapped through. */
    private static boolean film(Autopilot a, String name) {
        boolean came = false; for (int i = 0; i < 40 && !came; i++) { a.waitTicks(3); came = a.get(m -> StoryScene.now != null); } if (!came) { a.shot(name + "_none"); return false; }
        if (name.endsWith("begin")) { a.waitTicks(18); a.shot(name + "_title"); a.run(m -> { if (m.screen != null) m.screen.onClose(); }); a.waitTicks(4); return true; }
        a.waitTicks(24); a.shot(name + "_line"); a.run(m -> { if (m.screen != null) m.screen.onClose(); }); a.waitTicks(4); return true;
    }
    private static void begin(Autopilot a) { a.run(m -> com.monolith.f35b.client.os.Os.send("story.begin")); a.waitTicks(6); }
    private static int[] mark(Autopilot a) { return a.srv(l -> { var m = Story.man(me(l)); return new int[]{m.x, m.y, m.z, m.stage, m.got}; }); }

    static void story(Autopilot a) {
        final int X = 226000; a.keep = true;
        a.each("the program and the first film", () -> {
            a.clean(X); a.sweep(); a.calm(); a.russian(); a.cmd("gamemode survival @a"); fresh(a); a.srv(l -> { Story.to(me(l), 0); return 0; }); a.cmd("item replace entity @a hotbar.0 with monolith_f35b:pda"); a.waitTicks(10);
            a.os("story"); a.waitTicks(20); a.shot("story_1_program"); a.key("Начать главу"); a.waitTicks(6); boolean came = false; for (int i = 0; i < 40 && !came; i++) { a.waitTicks(2); came = a.get(m -> StoryScene.now != null); } a.check(came, "the film begins"); a.waitTicks(16); a.shot("story_2_title"); a.waitTicks(46); a.shot("story_3_line_1"); a.check(a.srv(l -> com.monolith.f35b.relic.Scenes.inside(me(l))), "nothing hurts him while he looks at it");
            a.run(m -> m.screen.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(9, 99, new net.minecraft.client.input.MouseButtonInfo(0, 0)), false)); a.waitTicks(3); a.run(m -> m.screen.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(9, 99, new net.minecraft.client.input.MouseButtonInfo(0, 0)), false)); a.waitTicks(26); a.shot("story_4_line_2"); int left = 0; for (int i = 0; i < 900 && a.get(m -> StoryScene.now != null); i += 10) { a.waitTicks(10); left = i; } a.check(a.get(m -> StoryScene.now == null), "it ends by itself after " + left + " ticks more"); a.waitTicks(6); a.check(!a.srv(l -> com.monolith.f35b.relic.Scenes.inside(me(l))), "and he can be hurt again"); a.check(on(a), "the chapter is on");
        });
        a.each("1: to the wreck", () -> {
            int[] q = mark(a); a.check(Math.hypot(q[0] - X, q[2]) > 100, "the mark is " + (int) Math.hypot(q[0] - X, q[2]) + " m away"); a.cmd("tp @a " + (q[0] + 12) + " -60 " + (q[2] + 6)); a.waitTicks(60); q = mark(a); a.look(q[0] + .5, -59.4, q[2] + .5); a.waitTicks(6); a.shot("story_5_wreck"); a.cmd("tp @a " + (q[0] + 3) + " -60 " + (q[2] + 1)); a.waitTicks(100); a.check(chapter(a) == 1, "three seconds beside it, and the chapter is done: " + chapter(a)); a.check(film(a, "story_6_after"), "with a film after it");
        });
        int[] kind = {Ops.RAID, Ops.HEIST, -1, Ops.HUNT, Ops.HOLD};
        for (int c = 1; c <= 5; c++) { int n = c, k = kind[c - 1]; if (k < 0) continue; a.each((c + 1) + ": an operation", () -> {
            a.srv(l -> { Story.to(me(l), n); return 0; }); a.waitTicks(4); begin(a); a.check(film(a, "story_c" + (n + 1) + "_begin"), "its film"); String o = a.srv(l -> { Ops.Op q = Ops.of(me(l)); return q == null ? "none" : q.kind + " " + q.grade + " " + q.stage + " " + q.name + " " + q.prize + q.chief; }); a.check(o.startsWith(k + " " + Story.ALL[n].b() + " " + Ops.ROAD + " " + Story.ALL[n].ru()) && o.endsWith(Story.ALL[n].arg()), "a camp of its own: " + o); if (n == 1) { a.os("story"); a.waitTicks(16); a.shot("story_7_op"); a.shut(); }
            a.srv(l -> { Ops.finish(me(l)); return 0; }); a.waitTicks(4); a.check(chapter(a) == n + 1, "won, and the chapter is done: " + chapter(a)); a.check(film(a, "story_c" + (n + 1) + "_after"), "its second film"); }); }
        a.each("a chapter put off", () -> { a.srv(l -> { Story.to(me(l), 1); return 0; }); begin(a); film(a, "story_x_begin"); a.run(m -> com.monolith.f35b.client.os.Os.send("story.stop")); a.waitTicks(6); a.check(!on(a) && chapter(a) == 1 && a.srv(l -> Ops.of(me(l)) == null), "off, and its camp with it"); });
        a.each("4: a drone over the mark", () -> {
            fresh(a); a.srv(l -> { Story.to(me(l), 3); return 0; }); begin(a); film(a, "story_c4_begin"); a.check(have(a, "terminal") == 1 && have(a, "quad") == 1, "he is given a terminal and a drone"); int[] q = mark(a);
            a.srv(l -> { DroneEntity d = MonolithF35B.QUAD.create(l, EntitySpawnReason.TRIGGERED); double x = q[0] + 20, y = -20, z = q[2]; d.setPos(x, y, z); d.st.pos = new V3(x, y, z); d.st.dir = new V3(1, 0, 0); d.st.phase = 1; d.st.speed = 6; d.st.armed = true; d.cruise = 40; d.hold(q[0], q[2]); d.ownedBy(me(l)); com.monolith.f35b.entity.Strikes.ticket(l, x, z); l.addFreshEntity(d); return 0; }); a.waitTicks(60); a.check(chapter(a) == 4, "his drone over the mark is enough: " + chapter(a)); film(a, "story_c4_after"); a.sweepAll(DroneEntity.class);
        });
        a.each("7: six drones against his tower", () -> {
            fresh(a); int x = X + 1500; a.cmd("tp @a " + x + " -60 0"); a.waitTicks(80); a.srv(l -> { Story.to(me(l), 6); return 0; }); begin(a); film(a, "story_c7_begin"); a.check(have(a, "smd") == 1 && have(a, "rosa") == 1 && have(a, "round_zur1") == 6, "he is given a tower, a radar and missiles");
            a.srv(l -> { AirPostEntity e = new AirPostEntity(MonolithF35B.SMD, l); e.place(x + .5, -60, -12.5, 0, me(l)); e.rounds(24); e.mode(1); l.addFreshEntity(e); return 0; }); int st = 0; for (int i = 0; i < 40 && st < 2; i++) { a.waitTicks(20); st = mark(a)[3]; } a.check(st == 2, "they come a quarter of a minute after it is turned on"); a.at(x + 14, -54, 6, x, -44, -30); a.waitTicks(50); a.shot("story_8_drones"); a.waitTicks(30); a.shot("story_8_drones_b"); int t = 0; for (; t < 1900 && chapter(a) == 6 && on(a); t += 20) a.waitTicks(20); int[] q = mark(a);
            a.check(chapter(a) == 7, "all of them are down after " + t + " ticks: " + q[4] + ", chapter " + chapter(a)); film(a, "story_c7_after"); a.sweep();
        });
        a.each("8: a battery and the case", () -> {
            fresh(a); int x = X + 3000; a.cmd("gamemode creative @a"); a.cmd("tp @a " + x + " -60 0"); a.waitTicks(80); a.srv(l -> { Story.to(me(l), 7); return 0; }); begin(a); film(a, "story_c8_begin"); a.check(have(a, "command_case") == 1 && have(a, "round_x101") == 3 && have(a, "round_zircon") == 1, "he is given the case and four missiles"); int st = 0; for (int i = 0; i < 30 && st < 1; i++) { a.waitTicks(20); st = mark(a)[3]; } int[] q = mark(a); a.check(st == 1, "the battery stands at " + q[0] + " " + q[2]);
            a.os("story"); a.waitTicks(10); a.shot("story_9_battery"); a.shut(); a.run(m -> { for (int i = 0; i < 9; i++) if (net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(m.player.getInventory().getItem(i).getItem()).getPath().equals("command_case")) m.player.getInventory().setSelectedSlot(i); }); a.waitTicks(6);
            CompoundTag t = new CompoundTag(); t.putIntArray("p", new int[]{q[0] - 9, q[2], 0, q[0], q[2] - 5, 0, q[0] + 9, q[2], 0, q[0], q[2], 2}); a.run(m -> com.monolith.f35b.client.os.Os.send("case.fire", t)); int n = 0; for (; n < 700 && chapter(a) == 7; n += 20) a.waitTicks(20); int[] r = mark(a); a.check(chapter(a) == 8, "three machines are gone after " + n + " ticks: " + r[4] + ", chapter " + chapter(a)); film(a, "story_c8_after");
        });
        a.each("9 and 10: the rocket and the Warden", () -> {
            a.srv(l -> { Story.to(me(l), 8); return 0; }); begin(a); film(a, "story_c9_begin"); a.check(have(a, "launch_pad") == 1 && have(a, "rocket_core") == 1 && have(a, "sat_eye") == 1, "he is given the pad and the rocket"); a.srv(l -> { Story.launched(me(l).getUUID()); return 0; }); a.waitTicks(4); a.check(chapter(a) == 9, "a satellite is up: " + chapter(a)); film(a, "story_c9_after");
            fresh(a); a.cmd("item replace entity @a hotbar.0 with monolith_f35b:pda"); begin(a); film(a, "story_c10_begin"); a.srv(l -> { Story.warden(me(l)); return 0; }); a.waitTicks(4); a.check(chapter(a) == 10 && have(a, "suit_monolith") == 1, "the Warden is down, and the suit is his: " + chapter(a)); film(a, "story_c10_after"); a.os("story"); a.waitTicks(16); a.shot("story_a_all_done"); a.shut(); begin(a); a.check(!on(a), "after the last there is none");
        });
        a.each("over the radio at the wheel", () -> {
            int x = X + 4500; a.cmd("tp @a " + x + " -60 6"); a.waitTicks(60); int c = a.car("vega", x + 0.5, 0); a.waitTicks(20); a.sitIn(c); CompoundTag t = new CompoundTag(); t.putInt("c", 4); a.run(m -> com.monolith.f35b.client.os.Os.send("story.again", t)); int line = -1; for (int i = 0; i < 40 && line < 0; i++) { a.waitTicks(3); line = a.get(m -> StoryScene.radio()); } a.waitTicks(24); a.shot("story_b_radio"); a.check(line >= 0 && a.get(m -> m.screen == null && m.player.isPassenger()), "he stays at the wheel and hears it: line " + line); a.sweep(); a.keep = false;
        });
    }
}
