package com.monolith.f35b.test;

import com.monolith.f35b.client.KeyBinds;
import com.monolith.f35b.client.Sight;
import com.monolith.f35b.client.TankClient;
import com.monolith.f35b.client.cabin.CabinMesh;
import com.monolith.f35b.client.cabin.Under;
import com.monolith.f35b.client.menu.Catalog;
import com.monolith.f35b.client.os.Os;
import com.monolith.f35b.entity.Seats;
import com.monolith.f35b.entity.TankEntity;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.physics.TankModel;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.CameraType;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Under the armour: every machine of the tank family from each of its seats, and what can be done from in there. */
final class Rooms {
    private Rooms() { }

    static List<String> all() { List<String> r = new ArrayList<>(List.of("t90m", "m2a3", "raskol", "prigovor", "centurion", "jagdtiger", "fv4005", "sprut", "btr4")); for (var k : com.monolith.f35b.physics.Fleet.ALL) r.add(k.id); return r; }

    /** Something to look at through the glass: houses, trees, a road, tall grass that stands where the machine stands. */
    private static void stage(Autopilot a, int x) {
        a.cmd("fill " + (x - 6) + " -60 -5 " + (x + 6) + " -60 6 short_grass"); a.cmd("fill " + (x - 2) + " -61 -60 " + (x + 2) + " -61 -8 gray_concrete");
        a.cmd("fill " + (x - 12) + " -60 -34 " + (x - 6) + " -55 -30 bricks"); a.cmd("fill " + (x + 5) + " -60 -26 " + (x + 9) + " -56 -22 red_concrete"); a.cmd("fill " + (x + 14) + " -60 -6 " + (x + 16) + " -56 -2 blue_concrete"); a.cmd("fill " + (x - 16) + " -60 -4 " + (x - 14) + " -57 0 yellow_concrete");
        a.cmd("place feature oak " + (x - 5) + " -60 -18"); a.cmd("place feature oak " + (x + 4) + " -60 -40");
    }
    private static int board(Autopilot a, String k, double x, double z) {
        var c = a.get(m -> Catalog.all().stream().filter(q -> q.id.equals(k)).findFirst().orElseThrow());
        int e = a.put(k, x, -60 - c.box[1] + .02, z, Autopilot.NORTH, V3.ZERO); a.waitTicks(14);
        a.srv(l -> { l.players().get(0).startRiding(l.getEntity(e), true, true); return 0; }); a.waitTicks(24); a.view(CameraType.FIRST_PERSON);
        return e;
    }
    private static void seat(Autopilot a, int e, int n) { a.run(m -> ClientPlayNetworking.send(new ModNetwork.CrewSeat(e, n))); a.waitTicks(12); }
    private static void under(Autopilot a, boolean on) { a.run(m -> Os.set.under = on); a.waitTicks(4); }
    /** Turns the head in there: degrees to the right of straight ahead. */
    private static void head(Autopilot a, float yaw, float pitch) { a.run(m -> { try { var f = Under.class.getDeclaredField("base"); f.setAccessible(true); m.player.setYRot(f.getFloat(null) + yaw); m.player.yRotO = m.player.getYRot(); m.player.setXRot(pitch); m.player.xRotO = pitch; } catch (ReflectiveOperationException x) { throw new RuntimeException(x); } }); a.waitTicks(3); }

    static void look(Autopilot a, int part, int of) {
        final int X = 211000; List<String> ks = all(); a.say("=== rooms " + part + " of " + of + " ==="); a.russian(); a.cmd("gamemode creative @a");
        for (int n = part; n < ks.size(); n += of) {
            final String k = ks.get(n); final int x = X + 90 * n;
            a.each("inside of " + k, () -> {
                a.calm(); a.cmd("tp @a " + (x + 20) + " -50 20 135 20"); a.waitTicks(60); stage(a, x);
                CabinMesh low = a.get(m -> CabinMesh.of(k)), top = a.get(m -> CabinMesh.of(k + "_t")); a.check(low != null && !low.crew.isEmpty(), k + ": there is a room in it"); if (low == null) return;
                int e = board(a, k, x + .5, .5); under(a, true); a.run(m -> m.options.hideGui = true);
                int crew = a.get(m -> TankClient.tank == null ? 0 : TankClient.tank.crew()), seats = a.get(m -> TankClient.tank == null ? 0 : TankClient.tank.seats().count());
                String[] who = {"driver", "gunner", "chief", "loader"};
                for (int s = 0; s < Math.min(crew, 4); s++) {
                    seat(a, e, s); final int at = s;
                    a.check(a.get(m -> Under.inside), k + ": the " + who[s] + " is inside, seat " + a.get(m -> TankClient.tank == null ? -1 : TankClient.tank.seats().of(m.player)));
                    double off = a.get(m -> { var c = m.gameRenderer.getMainCamera().position(); var w = Under.eye(1f); return w == null ? 99 : c.distanceTo(w); }); if (off > .05) a.check(false, k + ": the camera is at his eyes: " + off);
                    head(a, 0, 6); a.shot("r_" + k + "_" + s + who[s] + "_1"); head(a, s == 0 ? 150 : top != null && s == 1 ? 70 * side(a) : 125, 16); a.shot("r_" + k + "_" + s + who[s] + "_2");
                }
                if (seats > crew && low.hold < low.crew.size()) { seat(a, e, crew); a.check(a.get(m -> Under.inside), k + ": a man of the squad sits in the hold, soldiers beside him: " + a.get(m -> TankClient.tank instanceof com.monolith.f35b.entity.BradleyEntity b ? b.troops : 0)); head(a, 20, 8); a.shot("r_" + k + "_5squad"); }
                a.run(m -> m.options.hideGui = false); a.cmd("ride @p dismount"); a.waitTicks(6);
            });
        }
        under(a, false);
    }
    private static float side(Autopilot a) { return a.get(m -> TankClient.tank.spec().eye.x > 0 ? -1f : 1f); }

    /** The launchers on tracks: two men before their screens; the head turns, the launcher does not. */
    static void rigs(Autopilot a) {
        final int X = 219000; int n = 0; a.say("=== rooms of the launchers ==="); a.russian(); a.cmd("gamemode creative @a");
        for (String k : new String[]{"tor", "buk", "shilka", "tunguska", "strela10", "gepard", "tos", "klyatva", "m270"}) {
            final int x = X + 90 * n++;
            a.each("inside of " + k, () -> {
                a.calm(); a.cmd("tp @a " + (x + 20) + " -50 20 135 20"); a.waitTicks(60); stage(a, x); int e = board(a, k, x + .5, .5); under(a, true); a.run(m -> m.options.hideGui = true);
                String[] who = {"driver", "operator"};
                for (int s = 0; s < 2; s++) {
                    seat(a, e, s); final int at = s; a.check(a.get(m -> Under.inside), k + ": the " + who[s] + " is inside"); double off = a.get(m -> { var w = Under.eye(1f); return w == null ? 99 : m.gameRenderer.getMainCamera().position().distanceTo(w); }); if (off > .05) a.check(false, k + ": the camera is at his eyes: " + off);
                    a.shot("r_" + k + "_" + s + who[s] + "_1"); float y0 = a.get(m -> m.player.getYRot()); a.run(m -> m.player.turn((at == 0 ? 1 : -1) * 700, 90)); a.waitTicks(4); a.shot("r_" + k + "_" + s + who[s] + "_2");
                    float cam = a.get(m -> { var q = Under.ahead(1f); return (float) Math.toDegrees(Math.atan2(-q.x, q.z)); }); a.check(a.get(m -> m.player.getYRot()) == y0 && Math.abs(Mth.wrapDegrees(cam - 180)) > 60, String.format(Locale.ROOT, "%s: he looks about, %.0f degrees, and the launcher keeps its aim", k, Mth.wrapDegrees(cam - 180)));
                }
                a.run(m -> m.options.hideGui = false); a.tap(KeyBinds.FLARES); a.waitTicks(4); a.check(!a.get(m -> Under.inside), k + ": the hatch is open again"); a.cmd("ride @p dismount"); a.waitTicks(6);
            });
        }
        cars(a, X + 90 * n); under(a, false);
    }

    /** Our own carriers and the bridge layer: they keep another book of seats and steer like cars. */
    private static void cars(Autopilot a, int X) {
        int n = 0;
        for (String k : new String[]{"bobr", "strazh", "shchuka", "mtu72"}) {
            final int x = X + 90 * n++;
            a.each("inside of " + k, () -> {
                a.calm(); a.cmd("tp @a " + (x + 20) + " -50 20 135 20"); a.waitTicks(60); stage(a, x); board(a, k, x + .5, .5); under(a, false); a.waitTicks(4);
                a.run(m -> m.options.hideGui = true); a.shot("r_" + k + "_0open"); a.run(m -> m.options.hideGui = false); a.tap(KeyBinds.FLARES); a.waitTicks(5); for (int i = 0; i < 40 && !a.get(m -> Under.inside); i++) a.waitTicks(2); a.check(a.get(m -> Under.inside), k + ": the key shuts the hatch"); a.shot("r_" + k + "_1shut"); a.run(m -> m.options.hideGui = true);
                int seats = a.get(m -> com.monolith.f35b.client.PickupClient.ride == null ? 0 : com.monolith.f35b.client.PickupClient.ride.spec.seats.length); a.check(seats > 1, k + ": seats " + seats);
                for (int s = 0; s < seats; s = s < 2 ? s + 1 : seats - 1 > s ? seats - 1 : seats) {
                    final int at = s; a.run(m -> ClientPlayNetworking.send(new ModNetwork.PickupOrder(com.monolith.f35b.client.PickupClient.ride.getId(), com.monolith.f35b.entity.PickupEntity.O_SEAT, at + 1))); a.waitTicks(12);
                    a.check(a.get(m -> Under.inside && com.monolith.f35b.client.PickupClient.seat == at), k + ": inside from seat " + (at + 1)); double off = a.get(m -> { var w = Under.eye(1f); return w == null ? 99 : m.gameRenderer.getMainCamera().position().distanceTo(w); }); if (off > .05) a.check(false, k + ": the camera is at his eyes: " + off);
                    a.shot("r_" + k + "_" + (2 + s) + "seat_1"); a.run(m -> m.player.turn(420, 90)); a.waitTicks(4); a.shot("r_" + k + "_" + (2 + s) + "seat_2");
                }
                if (seats > 2) { under(a, false); a.waitTicks(6); a.check(a.get(m -> Under.inside && !Under.has(m.player.getVehicle(), m.player)), k + ": the squad has no hatch, it sees its room with the hatch open too"); a.shot("r_" + k + "_7squad"); under(a, true); }
                a.run(m -> { m.options.hideGui = false; ClientPlayNetworking.send(new ModNetwork.PickupOrder(com.monolith.f35b.client.PickupClient.ride.getId(), com.monolith.f35b.entity.PickupEntity.O_SEAT, 1)); }); a.waitTicks(12);
                double z0 = a.get(m -> m.player.getVehicle().getZ()); a.run(m -> m.options.keyUp.setDown(true)); a.waitTicks(70); a.shot("r_" + k + "_8drives"); a.run(m -> m.options.keyUp.setDown(false)); double gone = a.get(m -> Math.abs(m.player.getVehicle().getZ() - z0)); a.check(gone > 4 && a.get(m -> Under.inside), String.format(Locale.ROOT, "%s: drives with the hatch shut, %.1f m", k, gone));
                a.cmd("ride @p dismount"); a.waitTicks(8); a.check(!a.get(m -> Under.inside), k + ": outside again");
            });
        }
    }

    static void live(Autopilot a) {
        final int X = 209000; a.say("=== under the armour ==="); a.russian(); a.cmd("gamemode creative @a"); under(a, false);
        a.each("the hatch and the drive", () -> {
            a.calm(); a.cmd("tp @a " + (X + 20) + " -50 20 135 20"); a.waitTicks(80); stage(a, X); int e = board(a, "t90m", X + .5, .5); a.shot("u_01_out");
            a.check(!a.get(m -> Under.inside), "he looks out of the hatch first"); double loud = a.get(com.monolith.f35b.client.sound.Ear::open); a.tap(KeyBinds.FLARES); a.waitTicks(4); a.check(a.get(m -> Under.inside && Os.set.under), "the key shuts the hatch"); a.check(loud > .5 && a.get(com.monolith.f35b.client.sound.Ear::open) < .3, "and less of the world is heard"); a.shot("u_02_driver"); head(a, -50, 18); a.shot("u_03_left"); head(a, 170, 10); a.shot("u_04_behind"); head(a, 0, 50); a.shot("u_05_down"); head(a, 0, 0);
            double z0 = a.get(m -> TankClient.tank.getZ()); a.hold(o -> o.keyUp); a.waitTicks(70); a.shot("u_06_drives"); double kmh = a.get(m -> TankClient.tank.st.vel.len() * 3.6), went = z0 - a.get(m -> TankClient.tank.getZ()); a.check(went > 3, String.format(Locale.ROOT, "it drives from in there: %.1f m, %.0f km/h", went, kmh));
            float yaw0 = a.get(m -> m.player.getYRot()); double hull0 = a.get(m -> (double) TankClient.tank.st.q.mcYaw()); a.hold(o -> o.keyRight); a.waitTicks(36); a.shot("u_07_turns"); a.release(o -> o.keyRight); a.release(o -> o.keyUp);
            double[] d = a.get(m -> { var q = Under.ahead(1f); double cam = Math.toDegrees(Math.atan2(-q.x, q.z)); return new double[]{Mth.wrapDegrees(TankClient.tank.st.q.mcYaw() - hull0), Mth.wrapDegrees(cam - TankClient.tank.st.q.mcYaw())}; });
            a.check(Math.abs(d[0]) > 12 && Math.abs(d[1]) < 1.5, String.format(Locale.ROOT, "the hull turned by %.0f degrees and his eyes with it, off by %.2f", d[0], d[1])); a.check(a.get(m -> m.player.getYRot()) == yaw0, "his own head stood still"); a.hold(o -> o.keyJump); a.waitTicks(30); a.release(o -> o.keyJump);
        });
        a.each("the gun from inside", () -> {
            a.calm(); a.cmd("tp @a " + (X + 220) + " -50 20 135 20"); a.waitTicks(80); stage(a, X + 200); int e = board(a, "t90m", X + 200.5, .5); under(a, true); seat(a, e, 1); a.check(a.get(m -> TankClient.guns && Under.inside), "the gunner sits inside"); head(a, 0, 4); a.shot("u_10_gunner");
            double t0 = a.get(m -> TankClient.tank.st.turret); head(a, 80, 10); a.waitTicks(30); a.check(Math.abs(Mth.wrapDegrees((float) Math.toDegrees(a.get(m -> TankClient.tank.st.turret) - t0))) < 1, "he looks about and the turret stands"); a.shot("u_11_breech");
            // through the sight: from where the gun looks, then thirty degrees to the side
            a.hold(o -> o.keyUse); a.waitTicks(10); double[] z = a.get(m -> { V3 b = TankModel.bore(TankClient.tank.st); var l = m.player.getViewVector(1f); return new double[]{Under.inside ? 1 : 0, Sight.zoomed ? 1 : 0, Math.toDegrees(Math.acos(Math.min(1, b.x * l.x + b.y * l.y + b.z * l.z)))}; });
            a.check(z[0] == 0 && z[1] == 1 && z[2] < 3, String.format(Locale.ROOT, "at the sight he looks where the gun looks: %.1f degrees off", z[2])); a.shot("u_12_sight"); a.run(m -> m.player.setYRot(m.player.getYRot() + 40)); a.waitTicks(50); double t1 = a.get(m -> TankClient.tank.st.turret); a.check(Math.abs(Math.toDegrees(t1 - t0)) > 25, String.format(Locale.ROOT, "the turret follows the sight: %.0f degrees", Math.toDegrees(t1 - t0)));
            a.release(o -> o.keyUse); a.waitTicks(12); a.check(a.get(m -> Under.inside), "his eye off the glass he is inside again"); a.waitTicks(20); a.check(Math.abs(Math.toDegrees(a.get(m -> TankClient.tank.st.turret) - t1)) < 2, "and the turret stays"); head(a, 0, 4); a.shot("u_13_again");
            a.srv(l -> { ((TankEntity) l.getEntity(e)).reload = 0; return 0; }); a.wait(12, m -> TankClient.tank.loadedUp()); int ap = a.get(m -> Math.round(TankClient.tank.vis[TankEntity.AMMO_AP])); head(a, 74, 14); a.waitTicks(4); a.shot("u_14_ready");
            a.hold(o -> o.keyAttack); a.waitTicks(2); a.shot("u_15_fires"); a.release(o -> o.keyAttack); a.check(!a.get(m -> TankClient.tank.loadedUp()), "it fires from inside"); seat(a, e, 2); a.check(a.get(m -> Under.inside), "and the commander watches it being loaded"); head(a, -22, 36);
            java.util.Set<String> heard = new java.util.LinkedHashSet<>(); String first = a.get(m -> com.monolith.f35b.client.sound.Ear.beside); heard.add(first);
            for (int i = 0; i < 9; i++) { a.waitTicks(11); String now = a.get(m -> com.monolith.f35b.client.sound.Ear.beside); heard.add(now); a.shot("u_16_loads_" + i); if (i == 1) a.check(a.get(m -> { var l = com.monolith.f35b.client.cabin.Gauges.of(TankClient.tank, TankClient.tank.renderQuat(1f), TankClient.tank.vis, 1f); return l.load > 0.05f && l.load < 0.98f && l.open() > 0.5f; }), "the breech is open and the next round is on its way"); }
            a.check(a.wait(12, m -> TankClient.tank.loadedUp()), "loaded"); String last = a.get(m -> com.monolith.f35b.client.sound.Ear.beside); heard.add(last); a.check(heard.containsAll(List.of("breech_case", "breech_ram", "breech_shut")), "every step of it is heard: " + heard); a.check(a.get(m -> Math.round(TankClient.tank.vis[TankEntity.AMMO_AP])) == ap - 1, "one round less: " + ap);
            head(a, 0, 2); a.shot("u_17_chief"); head(a, 0, -30); a.shot("u_17_chief_up"); head(a, 0, 40); a.shot("u_18_chief_down");
            a.srv(l -> { var t = l.getEntity(e); for (int i = 0; i < 2; i++) { var s = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(com.monolith.f35b.MonolithF35B.id("soldier")).create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND); s.setPos(t.getX() + 6, t.getY(), t.getZ() + i * 2); l.addFreshEntity(s); s.startRiding(t, true, true); } return 0; }); a.waitTicks(16);
            a.check(a.get(m -> TankClient.tank.getPassengers().size()) == 3, "two more men of the crew: " + a.get(m -> TankClient.tank.getPassengers().size())); a.shot("u_18_mates"); head(a, -40, 30); a.shot("u_18_mates_left"); head(a, 25, 40); a.shot("u_18_mates_right"); a.srv(l -> { for (var p : java.util.List.copyOf(l.getEntity(e).getPassengers())) if (!(p instanceof net.minecraft.world.entity.player.Player)) p.discard(); return 0; }); a.waitTicks(6);
            a.tap(KeyBinds.FLARES); a.waitTicks(5); a.check(!a.get(m -> Under.inside), "and out of the hatch again"); a.shot("u_19_out");
        });
        a.each("the squad gets out", () -> {
            a.calm(); a.cmd("tp @a " + (X + 820) + " -50 20 135 20"); a.waitTicks(60); int x = X + 800; stage(a, x); int e = board(a, "bmp2", x + .5, .5); under(a, true); seat(a, e, 2); int crew = a.get(m -> TankClient.tank.crew()), men = a.get(m -> ((com.monolith.f35b.entity.BradleyEntity) TankClient.tank).troops);
            a.check(men > 3, "soldiers in it: " + men); seat(a, e, crew); a.check(a.get(m -> Under.inside), "he sits among them"); head(a, 24, 6); a.waitTicks(4); a.shot("u_40_squad_0"); head(a, -30, 10); a.shot("u_40_squad_1"); seat(a, e, 2); a.tap(KeyBinds.GEAR); a.waitTicks(4); seat(a, e, crew); head(a, 34, 4);
            float wide = 0; for (int i = 0; i < 8; i++) { wide = Math.max(wide, a.get(m -> TankClient.tank.vis[TankEntity.RAMP])); a.shot("u_41_out_" + i); a.waitTicks(10); wide = Math.max(wide, a.get(m -> TankClient.tank.vis[TankEntity.RAMP])); } a.check(wide > .9 && a.get(m -> ((com.monolith.f35b.entity.BradleyEntity) TankClient.tank).troops) < men, "the doors stood open and the benches are empty: " + a.get(m -> ((com.monolith.f35b.entity.BradleyEntity) TankClient.tank).troops)); a.cmd("ride @p dismount"); a.waitTicks(6); under(a, false);
        });
        a.each("only what is in the picture is written", () -> {
            a.calm(); a.cmd("tp @a " + (X + 920) + " -50 20 135 20"); a.waitTicks(60); int x = X + 900; stage(a, x); int e = board(a, "m1a2", x + .5, .5); under(a, true); a.run(m -> m.options.hideGui = true); a.cmd("weather clear");
            for (int s = 0; s < 4; s++) { seat(a, e, s); for (int i = 0; i < 3; i++) { head(a, -100 + 100 * i, i == 1 ? 30 : 4); a.waitTicks(3); a.shot("u_50_cone_" + s + i); a.run(m -> com.monolith.f35b.client.mesh.Gaze.whole = true); a.waitTicks(2); a.shot("u_51_whole_" + s + i); a.run(m -> com.monolith.f35b.client.mesh.Gaze.whole = false); } }
            a.run(m -> m.options.hideGui = false); a.cmd("ride @p dismount"); a.waitTicks(6); under(a, false);
        });
        a.each("the key is pressed at once", () -> {                                                     // before the room has been read from the disk
            a.calm(); a.cmd("tp @a " + (X + 1020) + " -50 20 135 20"); a.waitTicks(60); int x = X + 1000; stage(a, x); board(a, "type10", x + .5, .5); under(a, false); a.tap(KeyBinds.FLARES); boolean set = a.get(m -> Os.set.under); int n = 0; while (!a.get(m -> Under.inside) && n++ < 60) a.waitTicks(2);
            a.check(set && a.get(m -> Under.inside), "the hatch falls shut as soon as the room is there"); a.cmd("ride @p dismount"); a.waitTicks(6); under(a, false);
        });
        a.each("another eye has the picture", () -> {
            a.calm(); a.cmd("tp @a " + (X + 620) + " -50 20 135 20"); a.waitTicks(60); int x = X + 600; stage(a, x); int e = board(a, "t90m", x + .5, .5); under(a, true); a.check(a.get(m -> Under.inside), "he sits inside"); a.cmd("summon cow " + (x + 7.5) + " -60 -8.5 {NoAI:1b,Rotation:[38f,6f]}"); a.waitTicks(12);
            a.run(m -> { for (var c : m.level.entitiesForRendering()) if (c instanceof net.minecraft.world.entity.animal.cow.Cow) m.setCameraEntity(c); }); a.waitTicks(6); a.check(a.get(m -> m.getCameraEntity() != m.player && !Under.inside), "a camera outside sees the whole tank"); a.shot("u_19_other_eye");
            a.run(m -> m.setCameraEntity(m.player)); a.waitTicks(6); a.check(a.get(m -> Under.inside), "and he is inside again"); a.shot("u_19_back"); a.cmd("ride @p dismount"); a.waitTicks(6); under(a, false);
        });
        a.each("grass, water, rain and night", () -> {
            a.calm(); a.cmd("tp @a " + (X + 420) + " -50 20 135 20"); a.waitTicks(80); int x = X + 400; stage(a, x); a.cmd("fill " + (x - 4) + " -60 -6 " + (x + 4) + " -60 6 tall_grass[half=lower] replace"); a.cmd("fill " + (x - 4) + " -59 -6 " + (x + 4) + " -59 6 tall_grass[half=upper] replace"); int e = board(a, "t90m", x + .5, .5); under(a, true); head(a, 0, 20); a.shot("u_20_grass"); head(a, 90, 30); a.shot("u_21_grass_side");
            a.cmd("weather rain"); a.waitTicks(120); head(a, 0, 6); a.shot("u_22_rain"); a.cmd("weather clear"); a.cmd("time set 18000"); a.waitTicks(20); a.shot("u_23_night"); seat(a, e, 2); head(a, 30, 25); a.shot("u_24_night_chief"); a.cmd("time set 3500"); a.cmd("ride @p dismount"); a.waitTicks(4); a.cmd("kill @e[type=!player]");
            a.cmd("fill " + (x - 20) + " -62 -60 " + (x + 20) + " -61 -20 water"); a.cmd("tp @a " + x + " -50 -70 0 20"); a.waitTicks(20); int b = a.put("btr82", x + .5, -59.4, -40, Autopilot.NORTH, V3.ZERO); a.waitTicks(40); a.srv(l -> { l.players().get(0).startRiding(l.getEntity(b), true, true); return 0; }); a.waitTicks(30); a.view(CameraType.FIRST_PERSON); under(a, true); a.hold(o -> o.keyUp); a.waitTicks(36); a.release(o -> o.keyUp); a.waitTicks(20); head(a, 0, 14); a.shot("u_25_afloat"); head(a, 0, 40); a.shot("u_25_afloat_down");
            String how = a.get(m -> String.format(Locale.ROOT, "eyes at %.2f, water up to -60.11, in water %s", m.gameRenderer.getMainCamera().position().y, m.gameRenderer.getMainCamera().getFluidInCamera())); a.say("afloat: " + how);
            seat(a, b, 2); head(a, 0, 20); a.shot("u_25_afloat_chief"); seat(a, b, 4); head(a, 20, 20); a.shot("u_26_afloat_hold"); a.run(m -> Os.set.under = false); a.waitTicks(4); a.shot("u_27_afloat_out"); a.run(m -> Os.set.under = true);
        });
        a.each("the settings", () -> { a.cmd("ride @p dismount"); a.waitTicks(6); under(a, false); a.run(m -> m.setScreen(com.monolith.f35b.client.menu.SetupScreen.at(null, 6))); a.sleep(900); a.shot("u_30_settings"); a.run(m -> m.setScreen(null)); });
    }

    /** Whoever sits in a machine or stands beside it sees the same picture, whether all of it is written or only what lies before him: the pictures come in pairs and are laid over each other afterwards. */
    static void gaze(Autopilot a) {
        final int X = 231000; int n = 0; a.say("=== only what lies before him ==="); a.russian(); a.cmd("gamemode creative @a"); a.cmd("weather clear"); a.run(m -> m.options.cloudStatus().set(net.minecraft.client.CloudStatus.OFF));
        for (String k : new String[]{"f35b", "an225", "ka52", "t90m", "m2a3", "himars", "buk", "tigr", "lun"}) {
            final int x = X + 200 * n++;
            a.each("before " + k, () -> {
                a.calm(); a.cmd("tp @a " + (x + 24) + " -50 44 135 20"); a.waitTicks(70); stage(a, x); board(a, k, x + .5, .5); under(a, false); a.run(m -> m.options.hideGui = true); a.waitTicks(20);
                float y0 = a.get(m -> m.player.getYRot());
                a.run(m -> com.monolith.f35b.client.mesh.Gaze.whole = true); a.waitTicks(60); int all = a.get(net.minecraft.client.Minecraft::getFps); a.run(m -> com.monolith.f35b.client.mesh.Gaze.whole = false); a.waitTicks(60); int part = a.get(net.minecraft.client.Minecraft::getFps);
                a.say("pictures a second in " + k + ": " + all + " with all of it, " + part + " with what lies before him");
                pair(a, "g_" + k + "_a", y0, 6); pair(a, "g_" + k + "_b", y0 + 75, 14); pair(a, "g_" + k + "_d", y0 - 20, 55); pair(a, "g_" + k + "_e", y0 + 160, 2);
                a.run(m -> m.options.fov().set(110)); pair(a, "g_" + k + "_w", y0 + 40, 30); a.run(m -> m.options.fov().set(70)); a.view(CameraType.THIRD_PERSON_BACK); pair(a, "g_" + k + "_t", y0 + 30, 12); a.view(CameraType.FIRST_PERSON);
                a.cmd("ride @p dismount"); a.waitTicks(8); double w = a.get(m -> { var c = Catalog.all().stream().filter(q -> q.id.equals(k)).findFirst().orElseThrow(); return (double) c.box[3]; });
                a.cmd(String.format(Locale.ROOT, "tp @a %.1f -60 2.5 90 0", x + .5 + Math.min(w * .8, 9) + 1.2)); a.waitTicks(20);
                pair(a, "g_" + k + "_f", 90, -4); pair(a, "g_" + k + "_g", 150, -8);
                a.run(m -> m.options.hideGui = false);
            });
        }
        a.run(m -> m.options.cloudStatus().set(net.minecraft.client.CloudStatus.FANCY));
    }
    private static void pair(Autopilot a, String n, float yaw, float pitch) {
        a.run(m -> { m.player.setYRot(yaw); m.player.yRotO = yaw; m.player.setXRot(pitch); m.player.xRotO = pitch; }); a.waitTicks(8); a.shot(n + "0"); a.run(m -> com.monolith.f35b.client.mesh.Gaze.whole = true); a.waitTicks(1); a.shot(n + "1"); a.run(m -> com.monolith.f35b.client.mesh.Gaze.whole = false);
    }
}
