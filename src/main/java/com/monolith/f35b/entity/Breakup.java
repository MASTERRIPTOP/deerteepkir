package com.monolith.f35b.entity;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.monolith.f35b.physics.Body;
import com.monolith.f35b.physics.HeliModel;
import com.monolith.f35b.physics.Pickup;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.Rig;
import com.monolith.f35b.physics.Rigid;
import com.monolith.f35b.physics.TankModel;
import com.monolith.f35b.physics.TruckModel;
import com.monolith.f35b.physics.V3;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/** The end of a vehicle: the turret goes one way, the wheels another, the hull stays and burns. The list of pieces is made by tools/gen_chunks.py. */
public final class Breakup {
    public record Chunk(String name, String[] parts, double[] box, double mass, int n) {
        public V3 middle() { return new V3((box[0] + box[3]) / 2, (box[1] + box[4]) / 2, (box[2] + box[5]) / 2); }
        Body.Shape shape() {
            double hx = Math.max(0.12, (box[3] - box[0]) / 2), hy = Math.max(0.08, (box[4] - box[1]) / 2), hz = Math.max(0.12, (box[5] - box[2]) / 2);
            return Body.Shape.of(mass, new V3(mass * (hy * hy + hz * hz) / 3 + 1, mass * (hx * hx + hz * hz) / 3 + 1, mass * (hx * hx + hy * hy) / 3 + 1), mass / 2600, 0.5, -hx, -hy, -hz, hx, hy, hz);
        }
    }
    private static final Map<String, Map<String, Chunk>> ALL = new HashMap<>();
    static {
        try (var in = new InputStreamReader(Breakup.class.getResourceAsStream("/data/monolith_f35b/chunks.json"), StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(in).getAsJsonObject();
            for (String k : root.keySet()) {
                Map<String, Chunk> m = new java.util.LinkedHashMap<>();
                JsonObject o = root.getAsJsonObject(k);
                for (String c : o.keySet()) {
                    JsonObject x = o.getAsJsonObject(c);
                    String[] p = new String[x.getAsJsonArray("parts").size()]; double[] b = new double[6];
                    for (int i = 0; i < p.length; i++) p[i] = x.getAsJsonArray("parts").get(i).getAsString();
                    for (int i = 0; i < 6; i++) b[i] = x.getAsJsonArray("box").get(i).getAsDouble();
                    m.put(c, new Chunk(c, p, b, x.get("mass").getAsDouble(), x.get("n").getAsInt()));
                }
                ALL.put(k, m);
            }
        } catch (Exception e) { System.err.println("[monolith_f35b] chunks.json: " + e); }
    }
    public static Chunk chunk(String kind, String name) { return ALL.getOrDefault(kind, Map.of()).get(name); }

    /** The model is drawn standing on the ground; this is how high its centre of gravity is above that. */
    public static double height(Entity e) { return cg(e, EntityType.getKey(e.getType()).getPath()); }
    static double cg(Entity e, String kind) {
        if (e instanceof TankEntity t) return t.spec().cg;
        if (e instanceof RigEntity t) return t.spec.cg;
        if (e instanceof PickupEntity t) return t.spec.cg;
        if (e instanceof HeliEntity t) return t.spec().cg;
        if (e instanceof TruckEntity) return TruckModel.CG;
        if (e instanceof JetEntity t) return t.kind().cg;
        return switch (kind) { case "f35b" -> 1.8; case "su57" -> 2.0; case "su47" -> 2.15; case "a10" -> 1.95; default -> 3.05; };
    }

    public static void of(Entity e) { of(e, null); }
    /**
     * @param toss for a film: the turret, and nothing else, comes off and flies with this speed, every time; nobody is blamed for the wreck
     */
    public static WreckEntity of(Entity e, V3 toss) {
        if (!(e.level() instanceof ServerLevel l) || !(e instanceof Heavy h)) return null;
        if (toss == null) { com.monolith.f35b.war.Blame.wrecked(e); h.solid().spill(); }
        String kind = EntityType.getKey(e.getType()).getPath();
        Map<String, Chunk> have = ALL.get(kind);
        if (have == null) return null;
        RandomSource r = l.random;
        Rigid b = h.rigid();
        Body.Shape was = h.hullShape();
        double cg = cg(e, kind);
        V3 at = new V3(e.getX(), e.getY(), e.getZ()), v = b.speed3();
        List<Runnable> out = new ArrayList<>();
        TreeSet<String> gone = new TreeSet<>();
        boolean tossed = false, bare = false; double turret = 0, tx = 0, tz = 0;
        if (e instanceof TankEntity t) { turret = t.st.turret; tx = t.spec().turretX; tz = t.spec().turretZ; }
        else if (e instanceof RigEntity t) { turret = t.st.az; tz = t.spec.tableZ; }
        else if (e instanceof TruckEntity t) { turret = t.st.az; tz = 2.05; }

        for (Chunk c : have.values()) {
            double chance = switch (c.name) {
                case "turret" -> e instanceof BradleyEntity ? 0.55 : 0.8; case "table", "pod" -> 0.55;
                case "road", "roller", "wheel", "blade", "trotor", "gun", "canopy" -> 1; case "hullhatch", "tailgate", "gate_l", "gate_r", "boot" -> 0.8;
                default -> c.name.startsWith("wing") ? 0.75 : c.name.startsWith("door") ? 0.65 : 0.5;
            };
            if (toss != null && !c.name.equals("turret")) continue;
            for (int i = 0; i < c.n; i++) {
                if (toss == null && r.nextDouble() > (c.n > 1 && !(e instanceof PickupEntity) ? 0.75 : chance)) continue;
                V3 spot = c.middle(); Quat q = b.q;
                boolean big = c.name.equals("turret") || c.name.equals("table");
                if (big) {
                    tossed = true;
                    Quat y = Quat.axisAngle(new V3(0, 1, 0), turret);
                    spot = new V3(tx, 0, tz).add(y.rot(spot.sub(new V3(tx, 0, tz))));
                    q = b.q.mul(y);
                } else if (c.name.equals("blade")) {
                    HeliModel.Spec k = ((HeliEntity) e).spec();
                    Quat y = Quat.axisAngle(new V3(0, 1, 0), i * 2 * Math.PI / c.n + r.nextDouble());
                    spot = new V3(0, k.low, 0).add(y.rot(spot)); q = b.q.mul(y);
                } else if (c.name.equals("road") || c.name.equals("roller") || c.name.equals("wheel")) spot = wheel(e, i, r);
                // the clean break takes the part off the hull; copies like road wheels stay, there are plenty of them
                if (!(c.name.equals("road") || c.name.equals("roller") || c.name.equals("wheel") && !(e instanceof PickupEntity))) gone.addAll(List.of(c.parts));
                if (c.name.equals("wheel") && e instanceof PickupEntity) bare = true;
                V3 off = spot.sub(new V3(0, cg, 0)), side = b.q.rot(new V3(off.x, 0, off.z)).norm();
                double light = Math.min(1.6, Math.pow(400 / Math.max(25, c.mass), 0.3));
                V3 fly = big && toss != null ? toss : big ? new V3(r.nextGaussian() * 2.2, 7 + r.nextDouble() * 8, r.nextGaussian() * 2.2)
                        : side.mul((3 + 5 * r.nextDouble()) * light).add(new V3(r.nextGaussian(), (3 + 6 * r.nextDouble()) * light, r.nextGaussian()));
                double s = big ? 2.2 : 7 * light;
                V3 spin = new V3((r.nextDouble() - 0.5) * 2 * s, (r.nextDouble() - 0.5) * s, (r.nextDouble() - 0.5) * 2 * s);
                final Quat turned = q;
                out.add(() -> WreckEntity.make(l, kind, c.name, new float[0], "", c.shape(), at.add(b.q.rot(off)), turned, v.add(fly), spin, r.nextInt(3) > 0 ? 0.8f : 0f));
            }
        }
        if (e instanceof HeliEntity) gone.addAll(List.of("disc@glass", "tdisc@glass", "pilot_l", "pilot_r"));

        // what stays behind
        double[] x = was.boxes()[0].clone();
        if (e instanceof AircraftEntity) { x[1] = -Math.min(cg, ((AircraftEntity) e).airframe().bellyClearance) * 0.9; }
        else if (!(e instanceof HeliEntity)) x[1] = bare ? 0.32 - cg : -cg + 0.02;
        else x[1] = -cg * 0.62;
        double m = was.mass() * 0.8;
        List<double[]> boxes = new ArrayList<>(List.of(x));
        if (was.boxes().length > 1 && !tossed && !(e instanceof AircraftEntity && gone.contains("wing_l") && gone.contains("wing_r"))) boxes.add(was.boxes()[1]);
        double[] flat = new double[boxes.size() * 6];
        for (int i = 0; i < flat.length; i++) flat[i] = boxes.get(i / 6)[i % 6];
        V3 kick = new V3(r.nextGaussian() * 0.6, e instanceof PickupEntity ? 4 + r.nextDouble() * 4 : e instanceof TankEntity ? 0.6 : 2, r.nextGaussian() * 0.6);
        double tumble = e instanceof AircraftEntity || e instanceof HeliEntity ? 1.8 : e instanceof PickupEntity ? 1.4 : 0.25;
        V3 spin = b.spin().add(new V3(r.nextGaussian(), r.nextGaussian() * 0.7, r.nextGaussian()).mul(tumble));
        WreckEntity.source = e;
        WreckEntity hull = WreckEntity.make(l, kind, "", h.frozen(), String.join(",", gone), Body.Shape.of(m, was.inertia().mul(0.8), was.air() * 0.6, 0.35, flat), at, b.q, v.add(kick), spin, 1f);
        out.forEach(Runnable::run);
        WreckEntity.source = null;
        tidy(l);
        return hull;
    }

    /** One piece of a machine by itself, thrown from a place with a speed and a spin: for a film. */
    public static void piece(ServerLevel l, String kind, String name, V3 at, Quat q, V3 v, V3 spin) { Chunk c = chunk(kind, name); if (c != null) WreckEntity.make(l, kind, name, new float[0], "", c.shape(), at, q, v, spin, 0.8f); }

    private static V3 wheel(Entity e, int i, RandomSource r) {
        int s = i % 2 == 0 ? -1 : 1;
        if (e instanceof TankEntity t) { TankModel.Spec k = t.spec(); return new V3(s * (k.trackX + 0.35), 0.5, k.wheelZ[r.nextInt(k.wheelZ.length)]); }
        if (e instanceof RigEntity t) { Rig.Spec k = t.spec; return new V3(s * (k.wheelX + 0.35), k.wheelR + 0.1, k.axle[r.nextInt(k.axle.length)]); }
        if (e instanceof PickupEntity t) { Pickup.Spec k = t.spec; return new V3(s * (k.tx + 0.2), k.R + 0.05, k.axles[i / 2 % k.axles.length]); }
        return new V3(s * (TruckModel.WHEEL_X + 0.3), TruckModel.WHEEL_R + 0.1, TruckModel.AXLE[r.nextInt(TruckModel.AXLE.length)]);
    }

    /** A battlefield is fine, a slide show is not. */
    private static void tidy(ServerLevel l) {
        List<WreckEntity> hulls = new ArrayList<>(), bits = new ArrayList<>();
        for (Entity e : l.getAllEntities()) if (e instanceof WreckEntity w && !w.isRemoved()) (w.hull() ? hulls : bits).add(w);
        java.util.Comparator<WreckEntity> old = java.util.Comparator.comparingInt(w -> -w.tickCount);
        hulls.sort(old); bits.sort(old);
        for (int i = 0; i < hulls.size() - 14; i++) hulls.get(i).discard();
        for (int i = 0; i < bits.size() - 60; i++) bits.get(i).discard();
    }

    private Breakup() { }
}
