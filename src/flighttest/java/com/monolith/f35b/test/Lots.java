package com.monolith.f35b.test;

import com.monolith.f35b.client.menu.Catalog;
import com.monolith.f35b.client.mesh.Aside;
import com.monolith.f35b.client.mesh.ObjMesh;
import com.monolith.f35b.client.os.Os;
import com.monolith.f35b.physics.V3;

import java.util.List;
import java.util.Locale;

/** Twenty machines nobody has seen yet come into view in one and the same moment: how long does the game stand still, do all of them arrive, does what nobody looks at go again and come back. */
final class Lots {
    private Lots() { }
    private static long last, most; private static int slow;
    /** Called once for every picture of the game. */
    static void frame() { long n = System.nanoTime(); if (last != 0) { long d = n - last; most = Math.max(most, d); if (d > 400_000_000L) slow++; } last = n; }

    static void look(Autopilot a) {
        a.russian(); a.calm(); a.cmd("gamemode spectator @a");
        List<String> ids = a.get(m -> Catalog.all().stream().filter(c -> !c.group.equals("sea") && !c.group.equals("drone") && Math.max(c.box[3] - c.box[0], c.box[5] - c.box[2]) < 24).map(c -> c.id).toList());
        a.check(ids.size() >= 80, ids.size() + " kinds of machines to choose from");
        double[] one = new double[3], two = new double[3];
        a.each("twenty read on the spot", () -> column(a, ids.subList(0, 20), 300000, true, "lots_spot", one));
        a.each("twenty read beside the game", () -> column(a, ids.subList(20, 40), 300800, false, "lots_aside", two));
        a.say(String.format(Locale.ROOT, "on the spot the game stood %.2f s and its longest picture took %.2f s; beside it %.2f s and %.2f s", one[0], one[1], two[0], two[1]));
        a.check(two[0] < 0.05, String.format(Locale.ROOT, "nothing is read on the thread of the game: %.3f s", two[0]));
        a.check(two[1] < one[1] * 0.75 || two[1] < 1.2, String.format(Locale.ROOT, "the longest picture is shorter: %.2f s against %.2f s", two[1], one[1]));
        a.each("what nobody looks at goes, and comes back", () -> {
            List<String> l = ids.subList(40, 52); field(a, l, 301600); a.until("all of them read", 90, m -> ready(l)); a.waitTicks(40); a.shot("lots_kept");
            long p = a.get(m -> Aside.weight(false)), q = a.get(m -> Aside.weight(true)), rp = Aside.pictures, rm = Aside.models; int g = a.get(m -> Aside.gone()); a.say("pictures " + (p >> 20) + " MB, models " + (q >> 20) + " MB");
            a.cmd("tp @a 302400 -40 70 0 0"); a.run(m -> { Aside.pictures = 30L << 20; Aside.models = 10L << 20; Aside.idle = 60; }); a.waitTicks(320);
            long p2 = a.get(m -> Aside.weight(false)), q2 = a.get(m -> Aside.weight(true)); a.check(p2 < p / 3 && q2 < q / 3 && a.get(m -> Aside.gone()) > g, "put away: pictures " + (p >> 20) + " -> " + (p2 >> 20) + " MB, models " + (q >> 20) + " -> " + (q2 >> 20) + " MB");
            a.cmd("tp @a 301600 -46 62 180 12"); a.until("all of them back", 90, m -> ready(l)); a.waitTicks(40); a.shot("lots_back"); a.check(true, "they came back"); a.run(m -> { Aside.pictures = rp; Aside.models = rm; Aside.idle = 400; });
        });
        a.each("light pictures", () -> {
            List<String> l = ids.subList(52, 60); field(a, l, 303200); a.until("all of them read", 90, m -> ready(l)); a.waitTicks(40); a.shot("lots_sharp"); long p = weight(a, l); a.run(m -> { Os.set.pics = 1; Aside.resized(); }); a.waitTicks(20); a.until("all of them read again", 90, m -> ready(l)); a.waitTicks(40); a.shot("lots_light"); long q = weight(a, l);
            a.check(q < p * 0.3 && q > 0, "the light ones: " + (p >> 20) + " -> " + (q >> 20) + " MB"); a.run(m -> { Os.set.pics = 0; Aside.resized(); }); a.waitTicks(20); a.until("sharp again", 90, m -> ready(l)); a.check(weight(a, l) == p, "and sharp again");
        });
        a.each("other resources", () -> {
            List<String> l = ids.subList(60, 68); field(a, l, 304000); a.until("all of them read", 90, m -> ready(l)); a.run(m -> m.reloadResourcePacks()); a.sleep(500); a.until("the game is back", 120, m -> m.getOverlay() == null); a.waitTicks(20); a.until("all of them read anew", 90, m -> ready(l)); a.waitTicks(40); a.shot("lots_anew"); a.check(true, "drawn again after the resources were read anew, pictures " + (a.get(m -> Aside.weight(false)) >> 20) + " MB");
        });
        a.each("the hall of the arsenal", () -> {
            Aside.atOnce = false; a.run(m -> m.setScreen(new com.monolith.f35b.client.menu.ArsenalScreen(null))); a.sleep(500); int n = 0;
            for (String g : new String[]{"jet", "heli", "car", "sea"}) for (Catalog.Entry e : Catalog.of(g).subList(0, 3)) { a.run(m -> ((com.monolith.f35b.client.menu.ArsenalScreen) m.screen).open(g, e.id)); a.sleep(300); a.until(e.id + " is here", 60, m -> Aside.quiet()); a.sleep(900); a.shot("lots_hall_" + g + "_" + n++); }
            a.check(com.monolith.f35b.client.menu.Showcase.failed().isEmpty(), "every one of them stood there: " + com.monolith.f35b.client.menu.Showcase.failed()); a.run(m -> m.setScreen(null));
        });
        Aside.atOnce = true; a.cmd("gamemode creative @a");
    }

    private static boolean ready(List<String> l) { if (!Aside.quiet()) return false; for (String k : l) if (ObjMesh.later(k).parts.isEmpty() && com.monolith.f35b.guard.Guard.has(com.monolith.f35b.MonolithF35B.id("meshes/" + k + ".obj"))) return false; return true; }
    /** How much the pictures of these weigh. */
    private static long weight(Autopilot a, List<String> l) { return a.get(m -> { long all = 0; for (String k : l) if (m.getTextureManager().getTexture(com.monolith.f35b.guard.Guard.texture(com.monolith.f35b.MonolithF35B.id("textures/entity/" + k + "_mesh.skin"))) instanceof com.monolith.f35b.guard.SealedTexture t) all += t.weight(); return all; }); }
    private static void field(Autopilot a, List<String> l, int x) {
        Aside.atOnce = false; a.calm(); a.cmd("gamemode spectator @a"); a.cmd("tp @a " + x + " -46 62 180 12"); a.waitTicks(80);
        for (int i = 0; i < l.size(); i++) { final String k = l.get(i); float[] b = a.get(m -> Catalog.all().stream().filter(c -> c.id.equals(k)).findFirst().orElseThrow().box); a.put(k, x + 22 * (i % 5 - 2), -60 - b[1] + .03, 20 - 24 * (i / 5), Autopilot.yaw(150), V3.ZERO); }
    }
    private static void column(Autopilot a, List<String> l, int x, boolean spot, String name, double[] out) {
        Aside.atOnce = spot; a.calm(); a.cmd("gamemode spectator @a"); a.cmd("tp @a " + x + " -46 62 180 12"); a.waitTicks(100);
        float[][] b = a.get(m -> { float[][] r = new float[l.size()][]; for (int i = 0; i < r.length; i++) { String k = l.get(i); r[i] = Catalog.all().stream().filter(c -> c.id.equals(k)).findFirst().orElseThrow().box; } return r; });
        long was = Aside.stood; a.run(m -> { last = 0; most = 0; slow = 0; }); long t = System.nanoTime();
        a.server(w -> { for (int i = 0; i < l.size(); i++) {
            var e = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(com.monolith.f35b.MonolithF35B.id(l.get(i))).create(w, net.minecraft.world.entity.EntitySpawnReason.COMMAND); V3 p = new V3(x + 22 * (i % 5 - 2), -60 - b[i][1] + .03, 20 - 24 * (i / 5)); e.setPos(p.x, p.y, p.z); var r = ((com.monolith.f35b.entity.Heavy) e).rigid(); r.pos = p; r.q = Autopilot.yaw(150); r.vel = V3.ZERO; w.addFreshEntity(e); } return 0; });
        a.waitTicks(10); a.until("all of them read", 120, m -> ready(l)); double all = (System.nanoTime() - t) / 1e9; a.waitTicks(20); out[0] = (Aside.stood - was) / 1e9; out[1] = most / 1e9; out[2] = all; int s = slow;
        a.say(String.format(Locale.ROOT, "%s: stood %.2f s, longest picture %.2f s, %d slow ones, all there after %.1f s", name, out[0], out[1], s, all)); a.shot(name); a.check(true, l.size() + " machines, all drawn");
    }
}
