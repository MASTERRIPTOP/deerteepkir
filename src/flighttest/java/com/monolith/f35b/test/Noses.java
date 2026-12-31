package com.monolith.f35b.test;

import com.monolith.f35b.client.cabin.CabinMesh;
import com.monolith.f35b.client.menu.Catalog;
import net.minecraft.client.CameraType;

/** Cabins that had looked out of their hulls or had got lost: every one of them from outside and from the pilot's seat. */
final class Noses {
    private Noses() { }
    static final String[] ALL = {"ah6", "ka32", "uh1", "uh60", "mi26", "mi8", "ch47", "il76", "an2", "v22", "h6", "vulcan", "tu160", "su34", "c17", "b52", "spitfire", "an225", "angel", "tu95", "tu22m", "ac130", "mirage4", "f117"};

    static void run(Autopilot a) {
        final int X = 201000; int n = 0; a.say("=== noses ==="); a.russian(); a.cmd("gamemode creative @a");
        for (String k : ALL) {
            final int x = X + 150 * n++;
            a.each("the nose of " + k, () -> {
                a.calm(); a.cmd("tp @a " + (x + 30) + " -50 -20 90 20"); a.waitTicks(70);
                var c = a.get(m -> Catalog.all().stream().filter(q -> q.id.equals(k)).findFirst().orElseThrow()); double lift = -60 - c.box[1] + .02; int e = a.put(k, x + .5, lift, .5, Autopilot.NORTH, com.monolith.f35b.physics.V3.ZERO); a.waitTicks(20);
                CabinMesh cab = a.get(m -> CabinMesh.of(k)); a.check(cab != null && !cab.crew.isEmpty(), k + ": it has a cabin"); if (cab == null) return;
                float[] b = a.get(m -> cab.span()); var eye = cab.crew.get(0).eye();
                a.check(eye.x > b[0] - .5 && eye.x < b[3] + .5 && eye.y > b[1] && eye.y < b[4] + 1.2 && eye.z > b[2] && eye.z < b[5] + .5, String.format(java.util.Locale.ROOT, "%s: the pilot sits in his cabin: eyes at %.1f %.1f %.1f, the cabin from %.1f %.1f %.1f to %.1f %.1f %.1f", k, eye.x, eye.y, eye.z, b[0], b[1], b[2], b[3], b[4], b[5]));
                double r = Math.max(3.2, Math.min(7, (b[3] - b[0]) * 1.5 + 1.6)), ex = x + .5 + eye.x, ey = lift + eye.y, ez = .5 + eye.z; a.run(m -> { m.options.hideGui = true; m.player.getAbilities().flying = true; m.player.onUpdateAbilities(); });
                a.at(ex + r * .8, ey - 1.0, ez - r * 1.1, x + .5, ey - .4, ez); a.waitTicks(6); a.shot("n_" + k + "_1_front"); a.at(ex + r, ey + r * .55 - 1.62, ez + .2, x + .5, ey - .3, ez - .3); a.waitTicks(4); a.shot("n_" + k + "_2_side");
                a.srv(l -> { l.players().get(0).startRiding(l.getEntity(e), true, true); return 0; }); a.waitTicks(30); a.view(CameraType.FIRST_PERSON); a.face(180, 6); a.waitTicks(10); a.shot("n_" + k + "_3_seat"); a.face(200, 36); a.waitTicks(8); a.shot("n_" + k + "_4_panel"); a.face(180, 0);
                a.run(m -> m.options.hideGui = false); a.cmd("ride @a dismount"); a.waitTicks(8);
            });
        }
    }
}
