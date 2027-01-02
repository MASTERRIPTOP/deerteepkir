package com.monolith.f35b.test;

import com.monolith.f35b.client.HullClient;
import com.monolith.f35b.client.menu.Catalog;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.Matter;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.physics.Hull;
import com.monolith.f35b.physics.V3;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Every machine is struck by the hand at its nose, its tail and its side, put away by it, shot to pieces and blown up at its very end; and what F3+B shows is what is hit. */
final class Hits {
    /** A place on the hull and the way out of it: 0 the nose, 1 the tail, 2 the side. */
    private static V3[] spot(Autopilot a, int e, int where) { return a.srv(l -> l.getEntity(e) instanceof Heavy h ? of(h, where) : null); }
    /** The same as the player sees it: his game has the machine a little later, and a hair higher or lower on its wheels. */
    private static V3[] seen(Autopilot a, int e, int where) { return a.get(m -> m.level.getEntity(e) instanceof Heavy h ? of(h, where) : null); }
    private static V3[] of(Heavy h, int where) {
            Matter.Form f = Matter.form(h); if (f == null || f.now == null) return null;
            int gi = 0; for (int i = 0; i < f.g.length; i++) if (f.g[i].name.equals("body")) gi = i; Hull.Group g = f.g[gi]; Hull.Pose p = f.now[gi];
            if (where < 2) for (int s = 0; s < g.nz; s++) {
                int k = where == 0 ? s : g.nz - 1 - s; double best = .25, x = 0, y = 0; for (int i = 0; i < g.nx; i++) { double[] q = g.solid(i, k); if (q != null && q[1] - q[0] > best) { best = q[1] - q[0]; x = g.x0 + (i + .5) * g.c; y = (q[0] + q[1]) / 2; } }
                if (best > .25) { double z = g.z0 + (where == 0 ? k : k + 1) * g.c; V3 on = p.out(new V3(x, y, z)); return new V3[]{on, p.q().rot(new V3(0, 0, where == 0 ? -1 : 1))}; }
            }
            for (double least : new double[]{.3, .12}) for (int d = 0; d < g.nz; d++) { int k = g.nz / 2 + (d % 2 == 0 ? d / 2 : -d / 2 - 1); if (k < 0 || k >= g.nz) continue; for (int i = g.nx - 1; i >= 0; i--) { double[] q = g.solid(i, k); if (q != null && q[1] - q[0] > least) return new V3[]{p.out(new V3(g.x0 + (i + 1) * g.c, (q[0] + q[1]) / 2, g.z0 + (k + .5) * g.c)), p.q().rot(new V3(1, 0, 0))}; } }
            return null;
    }
    private static boolean there(Autopilot a, int e) { return a.srv(l -> { Entity x = l.getEntity(e); return x != null && !x.isRemoved(); }); }
    private static int place(Autopilot a, Catalog.Entry c, double x, double z) { int e = a.put(c.id, x, -60 - c.box[1] + .05, z, Autopilot.NORTH, V3.ZERO); a.waitTicks(4); return e; }

    /** Strikes it there, crouching or not. Null if it went as it should. */
    private static String strike(Trials a, int e, int where, boolean crouch) {
        V3[] s = null; for (int i = 0; i < 60 && (s = seen(a, e, where)) == null; i++) a.waitTicks(1); if (s == null) return "no hull"; a.srv(l -> { a.first(l).setShiftKeyDown(crouch); return 0; }); String r = "the hand finds nothing";
        for (int go = 0; go < 4 && r != null; go++) {
            V3 from = s[0].add(s[1].mul(2.2)); double y = Math.max(-60, from.y - (crouch ? 1.27 : 1.62)), fx = from.x, fz = from.z; a.cmd(String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f", fx, y, fz)); a.run(m -> { m.player.getAbilities().flying = true; m.player.onUpdateAbilities(); });
            for (int i = 0; i < 100 && !a.get(m -> Math.abs(m.player.getX() - fx) < .3 && Math.abs(m.player.getZ() - fz) < .3 && Math.abs(m.player.getY() - y) < .6); i++) Autopilot.sleep(20);
            for (int i = 0; i < 25 && r != null; i++) {
                V3[] t = seen(a, e, where); if (t != null) s = t; a.look(s[0].x - s[1].x * .05, s[0].y, s[0].z - s[1].z * .05); a.waitTicks(2);
                r = a.get(m -> { var h = HullClient.touch; if (h == null) return "the hand finds nothing"; if (h.h().self().getId() != e) return "the hand finds something else"; return HullClient.strike(m.player, 1) ? null : "too far, " + String.format(Locale.ROOT, "%.2f", h.where().distanceTo(m.player.getEyePosition())); });
            }
        }
        for (int i = 0; i < 40 && crouch && there(a, e); i++) a.waitTicks(1); a.srv(l -> { a.first(l).setShiftKeyDown(false); return 0; }); return r;
    }

    /** A machine that has lost a wheel leans, and its side looks at the ground: the gun stands on the ground all the same, not under it. */
    private static V3 above(V3 p) { return new V3(p.x, Math.max(-59.3, p.y), p.z); }
    /** Why does this one take so many? Shell by shell. */
    private static void fire(Trials a, Catalog.Entry c, double x, double z) {
        a.cmd("kill @e[type=!player]"); a.waitTicks(2); int e = place(a, c, x, z); V3[] s = spot(a, e, 2);
        for (int n = 0; n < 5 && s != null && there(a, e); n++) {
            V3 from = above(s[0].add(s[1].mul(12))), way = s[0].sub(from).norm(), to = s[0].add(way.mul(3));
            a.say("  " + c.id + " shell " + n + ": " + a.srv(l -> { Entity m = l.getEntity(e); var h = com.monolith.f35b.entity.Matter.ray(l, new net.minecraft.world.phys.Vec3(from.x, from.y, from.z), new net.minecraft.world.phys.Vec3(to.x, to.y, to.z), null); ShellEntity.launch(l, null, from, way, ShellEntity.AP, V3.ZERO); return String.format(Locale.ROOT, "stands %.2f %.2f %.2f, from %.2f %.2f %.2f, the line meets %s", m.getX(), m.getY(), m.getZ(), from.x, from.y, from.z, h == null ? "nothing" : h.h().self().getId() == e ? "it" : "another"); }));
            a.waitTicks(4); a.say("    then " + a.srv(l -> { Entity m = l.getEntity(e); return m == null || m.isRemoved() ? "gone" : m instanceof com.monolith.f35b.entity.PickupEntity p ? "damage " + p.vis[com.monolith.f35b.entity.PickupEntity.DAMAGE] : "there"; })); V3[] t = spot(a, e, 2); if (t != null) s = t;
        }
        a.cmd("kill @e[type=!player]"); a.waitTicks(1);
    }

    static void live(Trials a, int part, int of) {
        final int X = 243000 + part * 3000; a.say("=== every machine by the hand, by a shell and by a blast, " + (part + 1) + " of " + of + " ==="); a.russian(); a.clean(X); a.calm(); a.cmd("gamemode creative @a"); a.cmd("clear @a"); a.waitTicks(10);
        a.cmd("fill " + (X - 40) + " -61 20 " + (X + 40) + " -61 100 bedrock"); List<String> shells = new ArrayList<>();          // no holes: a machine that has sunk into its crater is out of the next shell's way
        List<Catalog.Entry> all = new ArrayList<>(a.get(m -> Catalog.all())); all.removeIf(c -> c.group.equals("drone")); List<String> deaf = new ArrayList<>(), stay = new ArrayList<>(), tough = new ArrayList<>(), ends = new ArrayList<>(), apart = new ArrayList<>(); int hands = 0, n = 0;
        for (int i = part; i < all.size(); i += of) {
            Catalog.Entry c = all.get(i); double x = X + .5, z = 60.5; n++;
            try {
                boolean long_ = Math.max(c.box[5] - c.box[2], c.box[3] - c.box[0]) > 16;
                for (int w = long_ ? 0 : n % 3; w < (long_ ? 3 : n % 3 + 1); w++) {
                    int e = place(a, c, x, z); if (w == 0 || !long_) { a.waitTicks(20); double far = 0; for (int k = 0; k < 3; k++) { V3[] p = spot(a, e, k), q = seen(a, e, k); if (p != null && q != null) far = Math.max(far, p[0].sub(q[0]).len()); } if (far > .12) apart.add(c.id + " " + String.format(Locale.ROOT, "%.2f", far)); } String r = strike(a, e, w, true); hands++; String how = c.id + " " + new String[]{"nose", "tail", "side"}[w];
                    if (r != null) deaf.add(how + ": " + r); else if (there(a, e)) stay.add(how); a.cmd("kill @e[type=!player]"); a.waitTicks(1);
                }
                // a shell from twelve metres, as often as it takes; the player himself out of its way
                a.cmd(String.format(Locale.ROOT, "tp @a %.1f -20 %.1f", x - 40, z + 60)); a.waitTicks(3);
                int e = place(a, c, x, z); V3[] s = spot(a, e, 2); int shots = 0; boolean big = c.group.equals("sea");
                if (s != null) for (; shots < (big ? 260 : 12) && there(a, e); shots++) { V3 from = above(s[0].add(s[1].mul(12))), way = s[0].sub(from).norm(); a.srv(l -> ShellEntity.launch(l, null, from, way, ShellEntity.AP, V3.ZERO)); a.waitTicks(big ? 2 : 4); V3[] t = spot(a, e, 2); if (t != null) s = t; }
                if (there(a, e)) tough.add(c.id + " after " + shots); else if (shots > 2) shells.add(c.id + " " + shots); if (shots > 6 && !big) fire(a, c, x, z); a.cmd("kill @e[type=!player]"); a.waitTicks(1);
                // what blows up at the nose of a long one
                if (long_ && !big) {
                    e = place(a, c, x, z); s = spot(a, e, 0); int b = 0; if (s != null) for (; b < 16 && there(a, e); b++) { V3 at = s[0].add(s[1].mul(.6)); a.srv(l -> { l.explode(null, at.x, at.y, at.z, 4f, Level.ExplosionInteraction.NONE); return 0; }); a.waitTicks(3); V3[] t = spot(a, e, 0); if (t != null) s = t; }
                    if (there(a, e)) ends.add(c.id + " after " + b); a.cmd("kill @e[type=!player]"); a.waitTicks(1);
                }
            } catch (Exception t) { a.say("fell over at " + c.id + ": " + t); deaf.add(c.id + ": " + t); }
        }
        a.say(n + " machines, " + hands + " blows with the hand");
        a.check(deaf.isEmpty(), "the hand finds every one of them wherever it is touched: " + deaf); a.check(stay.isEmpty(), "crouching a blow puts it away: " + stay);
        a.say("the server strikes what the player sees, but for: " + apart); a.say("more than two shells in the side: " + shells); a.say("still there after the shells: " + tough); a.check(tough.isEmpty(), "shells destroy every one of them: " + tough); a.check(ends.isEmpty(), "a blast at the nose of a long one destroys it: " + ends);
        if (part == 0) look(a, X + 400); a.sweep(); a.clean(X);
    }

    private static void look(Trials a, int X) {
        a.each("what is seen of it", () -> {
            a.clean(X); a.calm(); a.cmd("gamemode creative @a"); a.run(m -> { m.options.hideGui = true; m.debugEntries.setStatus(DebugScreenEntries.ENTITY_HITBOXES, DebugScreenEntryStatus.ALWAYS_ON); });
            List<Catalog.Entry> all = a.get(m -> Catalog.all()); String[] id = {"su57", "t90m", "ka52", "taxi", "an124"}; double[] x = {0, 16, 28, 38, 74}; for (int i = 0; i < id.length; i++) { String k = id[i]; place(a, all.stream().filter(c -> c.id.equals(k)).findFirst().orElseThrow(), X + x[i], -24); }
            a.waitTicks(20); a.at(X + 8, -52, 4, X + 12, -60, -24); a.waitTicks(10); a.shot("hits_1_shapes"); a.at(X + 60, -46, 22, X + 72, -58, -24); a.waitTicks(10); a.shot("hits_2_long"); a.cmd("kill @e[type=!player]");
            // a hint without crouching, and the real key
            int e = place(a, all.stream().filter(c -> c.id.equals("an124")).findFirst().orElseThrow(), X, 60); String r = strike(a, e, 1, false); a.check(r == null && there(a, e), "a blow on one's feet leaves it there: " + r); a.run(m -> m.options.hideGui = false); a.shot("hits_3_hint");
            a.srv(l -> { a.first(l).setShiftKeyDown(true); return 0; }); a.tap(net.minecraft.client.Minecraft.getInstance().options.keyAttack); a.waitTicks(6); a.srv(l -> { a.first(l).setShiftKeyDown(false); return 0; }); a.check(!there(a, e), "the key itself puts it away, at the tail of the longest");
            // the command
            int c1 = place(a, all.stream().filter(c -> c.id.equals("an124")).findFirst().orElseThrow(), X, 60); V3[] s = spot(a, c1, 0); a.at(s[0].x, Math.max(-58, s[0].y), s[0].z - 50, s[0].x, s[0].y, s[0].z); a.waitTicks(4); List<String> said = Every.ask(a, "monolith remove", "me"); a.check(!there(a, c1) && !said.isEmpty(), "the command takes away what is looked at from fifty metres: " + said);
            for (int i = 0; i < 4; i++) place(a, all.stream().filter(c -> c.id.equals("taxi")).findFirst().orElseThrow(), X + 6 * i, 60); a.at(X, -60, 50, X, -58, 60); said = Every.ask(a, "monolith remove 40", "me"); a.check(said.toString().contains("4"), "and all that are empty round about: " + said);
            // on stairs, with the other mod of ours that bends the knees
            a.run(m -> { m.options.hideGui = true; }); for (int i = 0; i < 8; i++) { a.cmd("fill " + (X + i) + " -60 100 " + (X + i) + " " + (-54 - i) + " 106 deepslate_bricks"); a.cmd("fill " + (X + i) + " " + (-54 - i) + " 100 " + (X + i) + " " + (-54 - i) + " 106 deepslate_brick_stairs[facing=west]"); }
            a.cmd("tp @a " + (X + 3) + ".95 -56 103 0 12"); a.run(m -> { m.player.getAbilities().flying = false; m.options.setCameraType(CameraType.THIRD_PERSON_BACK); }); a.waitTicks(40); a.shot("hits_4_stairs"); a.say("on the stairs at " + a.get(m -> String.format(Locale.ROOT, "%.2f %.2f %.2f", m.player.getX(), m.player.getY(), m.player.getZ())) + ", the mod of knees is " + (a.get(m -> net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("monolith_physics")) ? "here" : "not here"));
            a.cmd("tp @a " + (X + 3) + ".95 -56 103 90 12"); a.waitTicks(30); a.shot("hits_5_stairs"); a.cmd("tp @a " + (X + 20) + " -60 103 0 12"); a.waitTicks(30); a.shot("hits_6_flat");
            a.run(m -> { m.options.setCameraType(CameraType.FIRST_PERSON); m.options.hideGui = false; m.debugEntries.setStatus(DebugScreenEntries.ENTITY_HITBOXES, DebugScreenEntryStatus.NEVER); });
        });
    }
}
