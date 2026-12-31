package com.monolith.f35b.show;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.os.OsServer;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import com.monolith.f35b.suit.Livery;
import com.monolith.f35b.suit.Staff;
import com.monolith.f35b.war.War;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The aerobatic team of the MONOLITH: five machines that fly a programme of a minute before whoever has sent for them. They come past in a wedge and roll one after another, go up
 * like a fountain, two of them draw a heart and a third goes through it, two wind themselves round a third, all five go round in one ring of five colours, and at the end they
 * come over the heads with burners lit and flares falling. The stage lies before the one who looks: to the right of him, upwards, and away from him.
 */
public final class AirShow {
    private AirShow() { }
    private static final String TAG = "monolith_show"; public static final long PRICE = 15000; private static final long REST = 8 * 60_000;
    /** How far the stage lies before his eyes, in blocks. */
    private static final double BEFORE = 72;

    // ------------------------------------------------------------------ the ways
    /** A way drawn with a pen, on the stage: to the right, up, away. It is flown at one speed. */
    static final class Pen {
        final List<V3> p = new ArrayList<>(); final List<Double> s = new ArrayList<>(); final double speed; int from, till = Integer.MAX_VALUE;
        Pen(double speed) { this.speed = speed; }
        Pen dot(double x, double y, double z) { V3 q = new V3(x, y, z); s.add(p.isEmpty() ? 0 : s.get(s.size() - 1) + q.sub(p.get(p.size() - 1)).len()); p.add(q); return this; }
        Pen line(double x, double y, double z) { V3 a = p.get(p.size() - 1), b = new V3(x, y, z).sub(a); int n = Math.max(1, (int) Math.ceil(b.len() / 3)); for (int i = 1; i <= n; i++) { V3 q = a.add(b.mul(i / (double) n)); dot(q.x, q.y, q.z); } return this; }
        /** Smoke from here, and no further than here. */
        Pen smoke() { from = p.size() - 1; return this; } Pen clear() { till = p.size() - 1; return this; }
        double time() { return s.get(s.size() - 1) / speed; }
        private int where(double t) { double d = t * speed; int lo = 0, hi = p.size() - 1; while (hi - lo > 1) { int m = (lo + hi) >>> 1; if (s.get(m) <= d) lo = m; else hi = m; } return lo; }
        V3 at(double t) { int i = where(t); double a = s.get(i), b = s.get(i + 1), k = (t * speed - a) / Math.max(1e-6, b - a); V3 q = p.get(i); return q.add(p.get(i + 1).sub(q).mul(k)); }
        boolean smokes(double t) { int i = where(t); return i >= from && i < till; }
    }
    /** One machine on one way: when it begins, the colour behind it, and what it does besides. */
    private static final class Act { double from; Pen way; String paint; double roll0 = 1e9, roll1 = 1e9, flares = -1; int life = 215; boolean burn; AircraftEntity e; Quat q; boolean over; Act(double from, Pen way, String paint) { this.from = from; this.way = way; this.paint = paint; } Act rolls(double a, double b) { roll0 = a; roll1 = b; return this; } Act burns() { burn = true; return this; } }

    private static List<Act> programme(String[] land) {
        List<Act> o = new ArrayList<>(); String a = land[0], b = land[1], c = land[2]; double v = 46;
        // one: a wedge from the left, they roll one after another
        double[][] at = {{0, 0, 0}, {-12, 0.6, 11}, {-12, -0.6, -11}, {-24, 1.2, 22}, {-24, -1.2, -22}}; String[] five = {b, a, a, c, c};
        for (int i = 0; i < 5; i++) { Pen p = new Pen(v); p.dot(-172 + at[i][0], 38 + at[i][1], 22 + at[i][2]); p.line(172 + at[i][0], 38 + at[i][1], 22 + at[i][2]); double mid = p.time() / 2 - 0.9 + at[i][0] / v * 0.5 + i * 0.22; o.add(new Act(0, p, five[i]).rolls(mid, mid + 1.5)); }
        // two: the fountain
        String[] bow = {"F02A22", "FF9A1E", "FFE01E", "2FD24C", "2A8BFF"}; double t = 8.6;
        for (int i = 0; i < 5; i++) { double x = (i - 2) * 11, lean = (i - 2) * Math.toRadians(31); Pen p = new Pen(v); p.dot(x, 26, 168); p.line(x, 26, 66); for (int k = 1; k <= 14; k++) { double f = k * Math.PI / 28; p.dot(x, 58 - 32 * Math.cos(f), 66 - 32 * Math.sin(f)); if (k == 7) p.smoke(); } double y = 58, r = 46; for (int k = 1; k <= 12; k++) { double f = lean * k / 12, s = lean == 0 ? 0 : 1; p.dot(x + s * Math.signum(lean) * r * (1 - Math.cos(f)), y + (lean == 0 ? 2.6 * k : r * Math.abs(Math.sin(f))), 34); } V3 e = p.p.get(p.p.size() - 1); double far = 118 - Math.abs(i - 2) * 6; p.line(e.x + Math.sin(lean) * far, e.y + Math.cos(lean) * far, 34 - 6); o.add(new Act(t, p, bow[i])); }
        // three: a heart, and an arrow through it
        t = 15.2; double k3 = 3.05, my = 106;
        for (int side = -1; side <= 1; side += 2) { Pen p = new Pen(v); double low = my - 17 * k3, x = side * 2.2; p.dot(x, low - 30, 168); p.line(x, low - 30, 44); for (int k = 1; k <= 14; k++) { double f = k * Math.PI / 28; p.dot(x, low - 30 * Math.cos(f), 44 - 30 * Math.sin(f)); } p.smoke(); for (int k = 1; k <= 60; k++) { double f = Math.PI * (1 - k / 60.0), s = Math.sin(f); double hx = 16 * s * s * s * k3, hy = (13 * Math.cos(f) - 5 * Math.cos(2 * f) - 2 * Math.cos(3 * f) - Math.cos(4 * f)) * k3; p.dot(side * Math.max(2.2, hx), my + hy, 14); } p.clear(); V3 e = p.p.get(p.p.size() - 1); for (int k = 1; k <= 12; k++) { double f = k * Math.PI / 24; p.dot(e.x, e.y - 30 * Math.sin(f), 14 + 30 * (1 - Math.cos(f))); } e = p.p.get(p.p.size() - 1); p.line(e.x + side * 26, e.y + 10, 172); o.add(new Act(t, p, "FF2A48")); }
        { Pen p = new Pen(v + 6); p.dot(-160, 60, 26); p.line(-92, 78, 26); p.smoke(); p.line(96, 128, 4); p.clear(); p.line(160, 146, -4); o.add(new Act(t + 5.6, p, "F4F6F8")); }
        // four: two round a third
        t = 27.6; { Pen p = new Pen(v); p.dot(-172, 58, 16); p.line(172, 58, 16); o.add(new Act(t, p, b)); }
        for (int side = 0; side < 2; side++) { Pen p = new Pen(v * 1.17); for (int k = 0; k <= 172; k++) { double x = -172 + k * 2, f = x / 344 * 2 * Math.PI * 3.4 + side * Math.PI; p.dot(x - 9, 58 + 11 * Math.sin(f), 16 + 11 * Math.cos(f)); } o.add(new Act(t, p, side == 0 ? a : c)); }
        // five: one ring of five colours
        t = 35.4; for (int i = 0; i < 5; i++) { double z = 2 + i * 9, r = 45, y = 30; Pen p = new Pen(v + 5); p.dot(-172, y, z); p.line(0, y, z); for (int k = 1; k <= 72; k++) { double f = k * Math.PI / 36; p.dot(r * Math.sin(f), y + r - r * Math.cos(f), z); } p.line(172, y, z); p.from = 18; o.add(new Act(t, p, bow[i])); }
        // six: over the heads, and the last one alone and fast
        t = 48.6; for (int i = 0; i < 5; i++) { double x = at[i][2] * 0.95, z = -at[i][0] * 0.9; Pen p = new Pen(56); p.dot(x, 62 + at[i][1], 172 + z); p.line(x, 40 + at[i][1], 60 + z); p.line(x, 34 + at[i][1], -72 + z); p.line(x * 1.6, 60 + at[i][1], -232 + z); Act q = new Act(t, p, five[i]).burns(); q.life = 420; q.flares = 1.7 + i * 0.05; o.add(q); }
        { Pen p = new Pen(235); p.dot(-172, 24, -6); p.line(172, 30, -2); p.till = 0; o.add(new Act(t + 7.2, p, "").burns()); }
        return o;
    }
    /** The nose along f, the back towards u. */
    private static Quat frame(V3 f, V3 u) {
        f = f.norm(); V3 r = f.cross(u); if (r.len() < 1e-6) r = f.cross(new V3(1, 0, 0.01)); r = r.norm(); u = r.cross(f); V3 z = f.neg();
        double m00 = r.x, m10 = r.y, m20 = r.z, m01 = u.x, m11 = u.y, m21 = u.z, m02 = z.x, m12 = z.y, m22 = z.z, t = m00 + m11 + m22, x, y, zz, w;
        if (t > 0) { double s = Math.sqrt(t + 1) * 2; w = s / 4; x = (m21 - m12) / s; y = (m02 - m20) / s; zz = (m10 - m01) / s; }
        else if (m00 > m11 && m00 > m22) { double s = Math.sqrt(1 + m00 - m11 - m22) * 2; w = (m21 - m12) / s; x = s / 4; y = (m01 + m10) / s; zz = (m02 + m20) / s; }
        else if (m11 > m22) { double s = Math.sqrt(1 + m11 - m00 - m22) * 2; w = (m02 - m20) / s; x = (m01 + m10) / s; y = s / 4; zz = (m12 + m21) / s; }
        else { double s = Math.sqrt(1 + m22 - m00 - m11) * 2; w = (m10 - m01) / s; x = (m02 + m20) / s; y = (m12 + m21) / s; zz = s / 4; }
        return new Quat(x, y, zz, w).normalize();
    }

    // ------------------------------------------------------------------ one showing
    private static final class Showing {
        ServerLevel l; V3 o, right, away; String by; int n; List<Act> acts; double end;
        V3 world(V3 s) { return o.add(right.mul(s.x)).add(away.mul(s.z)).add(new V3(0, s.y, 0)); }
    }
    private static Showing now; private static long rested; public static int flown;
    static { }
    public static void init() {
        Smoke.init(); ServerTickEvents.END_SERVER_TICK.register(s -> { if (now != null) try { tick(); } catch (RuntimeException e) { System.err.println("[monolith_f35b] the air show broke off: " + e); stop(); } });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> { stop(); rested = 0; });
        // one that was saved with the land while the server stopped has nobody to fly it
        ServerEntityEvents.ENTITY_LOAD.register((e, l) -> { if (e.getTags().contains(TAG) && (now == null || now.acts.stream().noneMatch(a -> a.e == e))) l.getServer().execute(e::discard); });
    }
    public static void hear(ServerPlayer p, CompoundTag t) {
        switch (t.getStringOr("what", "")) { case "smoke", "lamps" -> Smoke.ask(p, t.getStringOr("what", ""), t.getIntOr("n", -1)); case "team" -> order(p); case "stop" -> { if (now != null && (Staff.commander(p) || now.by.equals(p.getGameProfile().name()))) { stop(); OsServer.note(p, "Шоу остановлено", "The show is stopped"); } } default -> { } }
    }
    private static void order(ServerPlayer p) {
        boolean staff = Staff.commander(p); long left = rested + REST - System.currentTimeMillis();
        if (now != null) { OsServer.note(p, "Группа уже в небе: " + where(now), "The team is in the air already: " + where(now)); return; }
        if (!staff && left > 0) { OsServer.note(p, "Самолёты заправляются. Снова через " + (left / 60_000 + 1) + " мин", "The machines are being fuelled. Again in " + (left / 60_000 + 1) + " min"); return; }
        if (p.level().dimension() != net.minecraft.world.level.Level.OVERWORLD || !p.level().canSeeSky(p.blockPosition().above())) { OsServer.note(p, "Выйди под открытое небо", "Go out under the open sky"); return; }
        if (!staff && !War.pay(p, PRICE)) { OsServer.note(p, "Нужно " + PRICE + " кр", "It costs " + PRICE + " cr"); return; }
        start((ServerLevel) p.level(), p.getX(), p.getZ(), p.getYRot(), p.getGameProfile().name(), Smoke.land(p));
    }
    private static String where(Showing w) { return Math.round(w.o.x) + " " + Math.round(w.o.z); }
    /** @param yaw which way the one looks before whom it is flown, @param land three colours with strokes between them */
    public static void start(ServerLevel l, double x, double z, float yaw, String by, String land) {
        stop(); Showing w = new Showing(); double a = Math.toRadians(yaw), fx = -Math.sin(a), fz = Math.cos(a), ground = -1e9; w.l = l; w.away = new V3(fx, 0, fz); w.right = new V3(-fz, 0, fx);
        for (int i = -2; i <= 2; i++) for (int k = -1; k <= 2; k++) { int gx = (int) Math.floor(x + fx * (BEFORE + k * 30) - fz * i * 40), gz = (int) Math.floor(z + fz * (BEFORE + k * 30) + fx * i * 40); if (l.hasChunk(gx >> 4, gz >> 4)) ground = Math.max(ground, l.getHeight(Heightmap.Types.MOTION_BLOCKING, gx, gz)); }
        if (ground < -1e8) ground = l.getSeaLevel(); w.o = new V3(x + fx * BEFORE, ground, z + fz * BEFORE); w.by = by; String[] c = land.split("/"); w.acts = programme(c.length == 3 ? c : new String[]{"F4F6F8", "2A6BFF", "F02A22"}); for (Act q : w.acts) w.end = Math.max(w.end, q.from + q.way.time()); now = w;
        MinecraftServer s = l.getServer(); String text = "Авиашоу! Пилотажная группа «Монолит» над " + where(w) + ", смотри в небо. Заказал " + by; for (ServerPlayer p : s.getPlayerList().getPlayers()) { p.sendSystemMessage(Component.literal(text).withColor(0xF0B04A)); if (p.level() == l && Math.hypot(p.getX() - x, p.getZ() - z) < 220) { p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 50, 20)); p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("Пилотажная группа «Монолит»").withColor(0xF4F4F0))); p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("АВИАШОУ").withColor(0xE8605A))); } }
        System.out.println("[monolith_f35b] an air show for " + by + " at " + where(w) + ", " + w.acts.size() + " flights, " + Math.round(w.end) + " s");
    }
    public static boolean on() { return now != null; }
    public static void stop() { Showing w = now; now = null; if (w == null) return; rested = System.currentTimeMillis(); for (Act a : w.acts) if (a.e != null) a.e.discard(); }
    /** For the trials: how many machines of the team are in the air, and how far the programme is. */
    public static String told() { return now == null ? "none, flown " + flown : now.acts.stream().filter(a -> a.e != null).count() + " in the air at " + String.format(Locale.ROOT, "%.1f", now.n / 20.0 - 1.5) + " s of " + Math.round(now.end); }

    private static void tick() {
        Showing w = now; double t = w.n++ / 20.0 - 1.5; if (t > w.end + 0.2) { stop(); return; }
        for (Act a : w.acts) {
            double d = t - a.from; if (d < 0 || a.over) continue; if (d >= a.way.time()) { a.over = true; if (a.e != null) a.e.discard(); a.e = null; continue; }
            if (a.e == null) { a.e = MonolithF35B.SU57.create(w.l, EntitySpawnReason.COMMAND); if (a.e == null) { a.over = true; continue; } a.e.addTag(TAG); a.e.rails = true; a.e.setInvulnerable(true); a.e.setAttached(Livery.TYPE, new Livery("mono", "")); flown++; lead(w, a, d); w.l.addFreshEntity(a.e); }
            else { if (a.e.isRemoved()) { a.over = true; a.e = null; continue; } lead(w, a, d); }
            String s = a.way.smokes(d) && !a.paint.isEmpty() ? a.paint + "~" + a.life : ""; if (!Smoke.of(a.e).equals(s)) { if (s.isEmpty()) a.e.removeAttached(Smoke.SMOKE); else a.e.setAttached(Smoke.SMOKE, s); }
            if (a.flares >= 0 && d >= a.flares) { a.flares = -1; a.e.release(null, AircraftEntity.FLARES, 0); }
        }
    }
    /** Puts a machine where its way has it now: held up by its wings, so that it leans into its bends, and never all at once. */
    private static void lead(Showing w, Act a, double t) {
        double h = 0.22, T = a.way.time(); V3 p0 = a.way.at(Math.max(0, t - h)), p1 = a.way.at(t), p2 = a.way.at(Math.min(T - 1e-4, t + h)), vel = p2.sub(p0).mul(1 / Math.max(1e-3, Math.min(T, t + h) - Math.max(0, t - h))), acc = t < h || t > T - h ? V3.ZERO : p2.add(p0).sub(p1.mul(2)).mul(1 / (h * h));
        V3 f = w.right.mul(vel.x).add(w.away.mul(vel.z)).add(new V3(0, vel.y, 0)), g = w.right.mul(acc.x).add(w.away.mul(acc.z)).add(new V3(0, acc.y + 9.8, 0)), n = f.norm(); g = g.sub(n.mul(g.dot(n))); if (g.len() < 2.5) g = a.q == null ? new V3(0, 1, 0) : a.q.up();
        Quat q = frame(n, g); if (a.q != null) { double dot = a.q.x * q.x + a.q.y * q.y + a.q.z * q.z + a.q.w * q.w, m = dot < 0 ? -0.34 : 0.34; q = new Quat(a.q.x * 0.66 + q.x * m, a.q.y * 0.66 + q.y * m, a.q.z * 0.66 + q.z * m, a.q.w * 0.66 + q.w * m).normalize(); q = frame(n, q.up()); } a.q = q;
        if (t > a.roll0 && t < a.roll1) { double x = (t - a.roll0) / (a.roll1 - a.roll0); q = q.mul(Quat.axisAngle(new V3(0, 0, 1), -2 * Math.PI * x * x * (3 - 2 * x))).normalize(); }
        AircraftEntity e = a.e; V3 at = w.world(p1); e.st.pos = at; e.st.vel = f; e.st.q = q; e.st.omega = V3.ZERO; e.st.onGround = false; e.st.gear = 0; e.st.canopy = 0; e.st.engine = 1; e.st.n1 = a.burn ? 1 : 0.86; e.st.strut[0] = e.st.strut[1] = e.st.strut[2] = 0; e.st.lef = Math.max(0, Math.min(1, (acc.len() / 9.8 - 1.5) / 6)); e.ctl.afterburner = a.burn; e.ctl.throttle = a.burn ? 1 : 0.8; e.ctl.gearUp = true; e.ctl.engineOn = true; e.setPos(at.x, at.y, at.z);
    }
}
