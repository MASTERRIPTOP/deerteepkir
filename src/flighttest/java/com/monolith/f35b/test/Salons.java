package com.monolith.f35b.test;

import com.monolith.f35b.client.menu.Catalog;
import com.monolith.f35b.physics.V3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The rooms of everything that carries people: seen from the seats and from the middle of the hold, by day and, where there are lamps, by night. The list of places: salons.txt. */
final class Salons {
    private Salons() { }

    static void look(Autopilot a, int part, int of) {
        Map<String, List<double[]>> all = new LinkedHashMap<>();
        try (var in = Salons.class.getResourceAsStream("/salons.txt")) { for (String l : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).split("\n")) { String[] q = l.trim().split("\\s+"); if (q.length < 6) continue; double[] v = new double[5]; for (int i = 0; i < 5; i++) v[i] = Double.parseDouble(q[i + 1]); all.computeIfAbsent(q[0], k -> new ArrayList<>()).add(v); } } catch (java.io.IOException e) { throw new AssertionError(e); }
        a.russian(); a.cmd("gamemode spectator @a"); int n = 0;
        for (var e : all.entrySet()) {
            int at = n++; if (at % of != part) continue; final String k = e.getKey(); final int x = 260000 + 90 * at;
            a.each("the room of " + k, () -> {
                a.calm(); a.cmd("gamemode spectator @a"); a.cmd("time set noon"); a.cmd("tp @a " + (x + 14) + " -52 14 135 20"); a.waitTicks(70);
                var c = a.get(m -> Catalog.all().stream().filter(q -> q.id.equals(k)).findFirst().orElse(null)); a.check(c != null, k + " is in the catalogue"); if (c == null) return;
                int id = a.put(k, x + .5, -60 - c.box[1] + .02, .5, Autopilot.NORTH, V3.ZERO); a.waitTicks(40); a.run(m -> m.options.hideGui = true); int i = 0;
                for (double[] v : e.getValue()) { see(a, x, v); a.shot("sal_" + k + "_" + i++); }
                double[] v = e.getValue().get(e.getValue().size() - 1); a.cmd("time set 18000"); see(a, x, v); a.waitTicks(10); a.shot("sal_" + k + "_night"); a.cmd("time set noon");
                // and with the eyes of the one at the wheel: the land ahead lies under the top of the windscreen, the door beside him has its window
                a.cmd("gamemode creative @a"); a.view(net.minecraft.client.CameraType.FIRST_PERSON); a.srv(l -> { var p = l.players().get(0); p.startRiding(l.getEntity(id), true, true); return 0; }); a.waitTicks(30); a.face(180, 3); a.waitTicks(10); a.shot("seat_" + k + "_0"); a.face(115, 8); a.waitTicks(10); a.shot("seat_" + k + "_1");
                a.srv(l -> { l.players().get(0).stopRiding(); return 0; }); a.waitTicks(4); a.cmd("gamemode spectator @a"); a.waitTicks(4);
                a.run(m -> m.options.hideGui = false); a.check(true, k + " looked at");
            });
        }
        a.cmd("gamemode creative @a");
    }
    private static void see(Autopilot a, int x, double[] v) {
        a.cmd(String.format(Locale.ROOT, "tp @a %.3f %.3f %.3f", x + .5 + v[0], -60 + .02 + v[1] - 1.62, .5 + v[2])); a.waitTicks(5); a.face((float) (180 + v[3]), (float) v[4]); a.waitTicks(9);
    }
}
