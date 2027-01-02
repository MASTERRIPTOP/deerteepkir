package com.monolith.f35b.entity;

import com.monolith.f35b.physics.EkranoModel;
import com.monolith.f35b.physics.Hull;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Machines are not air. Whoever walks bumps into their real shape, stands on wings and decks, goes up a ramp into the hold and travels along
 * with what is under his feet. The poses are taken once a tick, when everything has moved, so for a whole tick the world stands still.
 */
public final class Matter {
    /** One machine: where its groups are now, and where they were a tick ago. */
    public static final class Form {
        public final Heavy h; public final String id; public final Hull hull; public final Hull.Group[] g;
        public Hull.Pose[] now, was;
        private int age;
        private boolean moved;
        /** Where the hull has been lately: somebody who walks about in it is heard of late, and is where it was then. */
        private final java.util.ArrayDeque<Hull.Pose> past = new java.util.ArrayDeque<>();
        private final boolean[] off;
        Form(Heavy h, String id, Hull hull) { this.h = h; this.id = id; this.hull = hull; g = hull.groups.values().toArray(Hull.Group[]::new); off = new boolean[g.length]; }
        public Hull.Pose body() { return now[0]; }
        /** A part that is out of the way just now: a door that has swung open, a fence that lies down. */
        public boolean gone(int i) { return off[i]; }
        /** A place on top of the hull, not far from its middle line. */
        public V3 spot(net.minecraft.util.RandomSource r) {
            Hull.Group b = g[0];
            V3 s = null;
            for (int i = 0; i < 6; i++) {
                double x = (r.nextDouble() - 0.5) * Math.min(3, b.x1() - b.x0), z = b.z0 + (0.2 + 0.6 * r.nextDouble()) * (b.z1() - b.z0), y = b.top(x, z, 99);
                if (s == null && !Double.isNaN(y)) s = new V3(x, y, z);
            }
            return s;
        }
    }
    /** Somebody stands on it, or is in the air above it after a jump. */
    private static final class Ride { Form f; int g, air; V3 v = V3.ZERO; double walked; }
    private static final class World { final Map<Integer, Form> forms = new LinkedHashMap<>(); final Map<Entity, Ride> rides = new WeakHashMap<>(); }
    /** What a line meets. @param at in the frame of the body, metres above the ground it was drawn on */
    public record Hit(Heavy h, Form form, Hull.Group group, double t, Vec3 where, V3 at) { }

    private static final Map<Level, World> WORLD = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<String, Double> CG = new HashMap<>();
    /** For the player at this screen: ticks since a side was last in his way, and whether he is pulling himself up. */
    public static int sinceWall = 99;
    public static boolean climbing;

    private Matter() { }

    static V3 v(Vec3 p) { return new V3(p.x, p.y, p.z); }
    static Vec3 v(V3 p) { return new Vec3(p.x, p.y, p.z); }
    private static World world(Level l) { return WORLD.computeIfAbsent(l, k -> new World()); }

    // ================================================================== poses
    /** Height of the entity's own position above the ground plane of its mesh. */
    private static double cg(Entity e, String id) {
        if (e instanceof WreckEntity) return CG.getOrDefault(id, 0.0);
        double c = e instanceof ShipEntity ? 0 : e instanceof LunEntity ? EkranoModel.CG : Breakup.cg(e, id);
        CG.put(id, c);
        return c;
    }
    static double up(Heavy h) { Form f = form(h); return f == null ? 0 : cg(h.self(), f.id); }
    /** Players on foot in this machine or on top of it, on the server: their own games move them, and their word comes late. */
    public static List<net.minecraft.server.level.ServerPlayer> aboard(Heavy h) {
        Form f = world(h.self().level()).forms.get(h.self().getId());
        if (f == null || f.now == null || !(h.self().level() instanceof ServerLevel l)) return List.of();
        List<net.minecraft.server.level.ServerPlayer> o = new ArrayList<>(2);
        for (net.minecraft.server.level.ServerPlayer p : l.players()) if (!p.isPassenger() && !p.isSpectator() && in(f, p)) o.add(p);
        return o;
    }
    /** So many poses, two ticks apart: whoever hears of the machine late and is heard late himself is in it all the same. */
    private static final int PAST = 32;
    private static boolean in(Form f, Entity e) { return in(f, v(e.position())); }
    private static boolean in(Form f, V3 at) {
        if (f.past.isEmpty()) return false;
        V3 now = v(f.h.self().position());
        if (at.sub(now).lenSq() > sq(f.hull.reach + 12 + f.past.getFirst().at().sub(now).len())) return false;
        Hull.Group g = f.g[0];
        for (Hull.Pose p : f.past) {
            V3 q = p.in(at);
            if (q.x > g.x0 - 0.8 && q.x < g.x1() + 0.8 && q.z > g.z0 - 0.8 && q.z < g.z1() + 0.8 && q.y > g.lo - 0.8 && q.y < g.hi + 2.6) return true;
        }
        return false;
    }
    /** What somebody who is on foot is in or on: by where he stands, and on his own screen by what carries him. */
    public static Heavy machine(Entity e) {
        World w = WORLD.get(e.level());
        if (w == null || e.isPassenger()) return null;
        Ride r = w.rides.get(e); if (r != null) return r.f.h;
        if (!e.level().isClientSide()) for (Form f : w.forms.values()) if (f.hull.reach > 7 && f.now != null && in(f, e)) return f.h;
        return null;
    }
    /** Server: somebody on foot in a fast machine says he has got to there. @return whether the machine has carried him: then no speed is too high */
    public static boolean carried(net.minecraft.server.level.ServerPlayer p, double x, double y, double z) {
        World w = WORLD.get(p.level());
        if (w == null) return false;
        V3 to = new V3(x, y, z);
        for (Form f : w.forms.values()) if (f.hull.reach > 7 && f.now != null && !f.past.isEmpty() && f.past.getFirst().at().sub(f.now[0].at()).lenSq() > 25 && in(f, to) && in(f, p)) return true;
        return false;
    }
    /** Walks about in something that moves by itself. */
    static boolean in(net.minecraft.server.level.ServerPlayer p) {
        World w = WORLD.get(p.level());
        if (w != null && !p.isPassenger() && !p.isSpectator()) for (Form f : w.forms.values()) if (f.hull.reach > 7 && f.now != null && in(f, p)) return true;
        return false;
    }

    /** Stands in the middle of something solid. */
    public static boolean stuck(Entity e) {
        World w = WORLD.get(e.level());
        V3 at = v(e.position());
        if (w != null) for (Form f : w.forms.values()) if (f.now != null && at.sub(v(f.h.self().position())).lenSq() < sq(f.hull.reach + 3)) for (int i = 0; i < f.g.length; i++) if (!f.off[i] && Hull.inside(f.g[i], f.now[i], at, e.getBbWidth() / 2 - 0.05, e.getBbHeight() - 0.1)) return true;
        return false;
    }
    private static double smooth(double t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }
    /**
     * The nose ramp of the Ruslan and the Mriya, in degrees about its hinge at the sill: stowed it stands upright inside the nose, behind the
     * closed visor, and open it slopes down to the ground. The inner half comes down first and the outer half unfolds over it afterwards, so
     * nothing sweeps through the flight deck above. One law for what is drawn and for what is walked on.
     */
    public static double bow1(double fold) { return 88 - 102.7 * smooth(fold / 0.6); }
    /** The outer half about its own hinge at the end of the inner one: 176 lies folded back on it, 0 is its straight continuation. */
    public static double bow2(double fold) { return 176 * (1 - smooth((fold - 0.4) / 0.6)); }
    private static final V3 X = new V3(1, 0, 0), Y = new V3(0, 1, 0);

    private static void lap(Form f, V3 d) {
        for (int i = 0; i < f.now.length; i++) f.now[i] = new Hull.Pose(f.now[i].at().add(d), f.now[i].q());
        for (int i = f.past.size(); i > 0; i--) { Hull.Pose q = f.past.removeFirst(); f.past.addLast(new Hull.Pose(q.at().add(d), q.q())); }
    }
    /** The machine under somebody's feet has gone one lap on with him, in the same moment. */
    public static void lap(Heavy h, V3 d) { Form f = world(h.self().level()).forms.get(h.self().getId()); if (f != null && f.now != null) lap(f, d); }

    private static void pose(Form f) {
        Entity e = f.h.self();
        Quat q = f.h.rigid().q;
        Hull.Pose b = new Hull.Pose(v(e.position()).sub(q.rot(new V3(0, cg(e, f.id), 0))), q);
        Hull.Pose[] n = new Hull.Pose[f.g.length];
        for (int i = 0; i < n.length; i++) { f.off[i] = false; n[i] = f.g[i].name.equals("body") ? b : part(f, i, b); }
        V3 lap = f.now == null ? null : Lap.of(f.now[0].at(), b.at());
        if (lap != null) {                                                                   // past the edge of the world: whoever stands on it goes along
            lap(f, lap);
            for (var r : world(e.level()).rides.entrySet()) if (r.getValue().f == f && r.getKey() != null && Lap.of(v(r.getKey().position()), b.at()) != null) Lap.shift(r.getKey(), lap);
        }
        if (!e.level().isClientSide() && f.hull.reach > 7 && (f.age & 1) == 0) { f.past.addLast(b); if (f.past.size() > PAST) f.past.removeFirst(); }
        f.was = f.now == null || v(e.position()).sub(b.at()).len() > 1e4 || f.now[0].at().sub(b.at()).len() > leap(f) ? n : f.now;
        f.now = n;
        f.moved = false;
        for (int i = 0; i < n.length && !f.moved; i++) f.moved = differ(n[i], f.was[i]);
        f.age++;
    }
    private static boolean differ(Hull.Pose a, Hull.Pose b) { return a != b && (a.at().sub(b.at()).lenSq() > 1e-7 || Math.abs(a.q().x * b.q().x + a.q().y * b.q().y + a.q().z * b.q().z + a.q().w * b.q().w) < 1 - 1e-9); }

    /** The same turns that the renderers make. */
    private static Hull.Pose part(Form f, int i, Hull.Pose b) {
        Hull.Group g = f.g[i];
        double deg = Math.PI / 180;
        if (f.h instanceof TankEntity t) return switch (g.name) {
            case "turret" -> b.turned(g.pivot, Y, t.vis[TankEntity.TURRET]);
            case "ramp" -> b.turned(g.pivot, X, t instanceof BradleyEntity ? 2.05 * smooth(t.vis[TankEntity.RAMP]) : 0);
            default -> b;
        };
        if (f.h instanceof RigEntity t) {
            Hull.Pose p = b.turned(new V3(0, 0, t.spec.tableZ), Y, t.vis[RigEntity.AZ]);
            return g.name.equals("cage") ? p.turned(new V3(0, t.spec.hingeY, t.spec.hingeZ), X, t.vis[RigEntity.EL]) : p;
        }
        if (f.h instanceof TruckEntity t) {
            Hull.Pose p = b.turned(f.hull.groups.get("table").pivot, Y, t.vis[TruckEntity.AZ]);
            return g.name.equals("cage") ? p.turned(g.pivot, X, t.vis[TruckEntity.EL]) : p;
        }
        if (f.h instanceof HeliEntity t) {
            if (g.name.equals("ramp")) return b.turned(g.pivot, X, t.spec().turn * smooth(t.vis[HeliEntity.CABIN]));
            if (t.vis[HeliEntity.CABIN] > 0.15) f.off[i] = true;                                // the doors have swung out of the way
            return b;
        }
        if (f.h instanceof ShipEntity t && t.spec().carrier) {                                    // platforms go down, and a fence comes up round the hole they leave
            int n = g.name.charAt(g.name.length() - 1) - '0';
            if (g.name.startsWith("lift")) return b.moved(new V3(0, t.liftTop(n) - ShipEntity.TOP, 0));
            if (g.name.startsWith("fence") && t.lift[n] < 0.04) f.off[i] = true;
            return b;
        }
        if (f.h instanceof ShipEntity t) {
            double a = -2.426 * smooth(t.vis[ShipEntity.RAMP]);
            return b.turned(g.pivot, g.axis, g.name.equals("ramp~") ? a + 2.426 : a);
        }
        if (f.h instanceof AircraftEntity t) {
            double bay = t.vis[AircraftEntity.BAY];
            if (!f.id.equals("an124") && !f.id.equals("an225")) return b.turned(g.pivot, g.axis, (g.name.equals("ramp") ? f.id.equals("c17") ? 24 : 42 : g.name.equals("aftDoor") ? 35 : 105) * deg * smooth(bay));
            boolean parked = t.vis[AircraftEntity.STRUT_L] > 0.01f || t.vis[AircraftEntity.STRUT_R] > 0.01f;
            double bow = parked ? bay : 0, lift = smooth(bow * 1.9), fold = smooth(bow * 1.9 - 0.9), tail = parked ? f.id.equals("an124") ? fold : 0 : smooth(bay);     // on the ground the Ruslan opens at both ends
            return switch (g.name) {
                case "visor" -> b.turned(g.pivot, g.axis, 90 * deg * lift);
                case "rampf1" -> b.turned(g.pivot, g.axis, bow1(fold) * deg);
                case "rampf2" -> { Hull.Group r = f.hull.groups.get("rampf1"); yield b.turned(r.pivot, r.axis, bow1(fold) * deg).turned(g.pivot, g.axis, bow2(fold) * deg); }
                case "rampr" -> b.turned(g.pivot, g.axis, (-33 + (parked ? 50.5 : 40) * tail) * deg);          // in the air it lies level, on the ground it comes down to it
                default -> b.turned(g.pivot, g.axis, (g.name.endsWith("l") ? -75 : 75) * tail * deg);
            };
        }
        return b;
    }

    // ================================================================== once a tick, when everything has moved
    public static void settle(Level l) {
        World w = world(l);
        for (Iterator<Form> it = w.forms.values().iterator(); it.hasNext(); ) { Form f = it.next(); if (f.h.self().isRemoved() || f.h.self().level() != l) it.remove(); }
        for (Heavy h : Solid.all(l)) {
            Entity e = h.self();
            if (e.isRemoved()) continue;
            Form f = w.forms.get(e.getId());
            if (f == null || f.h != h) {
                String id = e instanceof WreckEntity k ? k.hull() ? k.kind() : "" : EntityType.getKey(e.getType()).getPath();
                Hull u = Hull.ALL.get(id);
                if (u == null) continue;
                w.forms.put(e.getId(), f = new Form(h, id, u));
            }
            pose(f);
        }
        carry(w);
        shove(l, w);
        if (l.isClientSide()) sinceWall++;
    }

    /** How far a machine may get in one tick and still take along whoever stands in it. On the server that is its own speed. The picture is played by the clock: when the game has stood still for half a second,
     *  the machine makes up for all of it in one step, and a man who was left behind for that fell out of the aircraft he stood in. */
    private static double leap(Form f) { return !f.h.self().level().isClientSide() ? 12 : f.hull.reach > 7 ? 260 : 45; }
    /** He has just been put into the hold, and from now on he goes where it goes. His own feet find the floor with his first step; but over land that has not been sent yet a player's game does not move him at all, and the aircraft fell away from round him. */
    public static void take(Entity e, Heavy h) {
        World w = WORLD.get(e.level()); Form f = w == null ? null : w.forms.get(h.self().getId()); if (f == null || f.now == null || e.isPassenger() || w.rides.containsKey(e)) return;
        Ride r = new Ride(); r.f = f; for (int i = 0; i < f.g.length; i++) if (f.g[i].name.equals("body")) r.g = i; w.rides.put(e, r);
    }
    /** Whoever stands on something goes where it goes. */
    private static void carry(World w) {
        for (Iterator<Map.Entry<Entity, Ride>> it = w.rides.entrySet().iterator(); it.hasNext(); ) {
            var x = it.next();
            Entity e = x.getKey();
            Ride r = x.getValue();
            if (e == null || e.isRemoved() || e.isPassenger() || r.f.h.self().isRemoved() || r.f.now == null) { it.remove(); continue; }
            V3 p = v(e.position()), d = r.f.now[r.g].out(r.f.was[r.g].in(p)).sub(p);
            if (r.air > 0) {
                V3 q = r.f.was[r.g].in(p);
                Hull.Group g = r.f.g[r.g];
                boolean above = q.x > g.x0 - 0.4 && q.x < g.x1() + 0.4 && q.z > g.z0 - 0.4 && q.z < g.z1() + 0.4 && q.y > g.lo - 0.5 && q.y < g.hi + 2.6;
                if (!above || r.air > 40) { it.remove(); if (r.v.lenSq() > 4e-4) e.setDeltaMovement(e.getDeltaMovement().add(v(r.v.clampLen(3)))); continue; }          // off the edge with the speed of the machine
            }
            r.v = d;
            if (d.lenSq() < 1e-12) continue;
            double far = d.len();
            if (far > leap(r.f) + 2) { it.remove(); continue; }
            Vec3 m = far > 14 ? v(d) : Entity.collideBoundingBox(e, v(d), e.getBoundingBox(), e.level(), List.of());
            e.setPos(e.getX() + m.x, e.getY() + m.y, e.getZ() + m.z);
            float yaw = r.f.now[r.g].q().mcYaw() - r.f.was[r.g].q().mcYaw();
            yaw -= 360 * Math.round(yaw / 360);
            if (Math.abs(yaw) < 40 && !(e instanceof ItemEntity)) { e.setYRot(e.getYRot() + yaw); e.setYHeadRot(e.getYHeadRot() + yaw); if (e instanceof LivingEntity le) le.yBodyRot += yaw; }
        }
    }

    /** Nobody stays inside a machine that has driven into him. */
    private static void shove(Level l, World w) {
        for (Form f : w.forms.values()) {
            Entity c = f.h.self();
            if (l.isClientSide()) {
                for (Player p : l.players()) if (p.isLocalPlayer() && touchable(p) && p.position().distanceToSqr(c.position()) < sq(f.hull.reach + 3)) out(f, p);
                continue;
            }
            if (!f.moved && f.age > 5 && (l.getGameTime() + c.getId()) % 20 != 0) continue;
            double r = f.hull.reach;
            if (l instanceof ServerLevel) for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, new AABB(c.getX() - r, c.getY() - 6, c.getZ() - r, c.getX() + r, c.getY() + r * 0.7 + 3, c.getZ() + r), Matter::touchable)) out(f, e);
        }
    }
    private static double sq(double a) { return a * a; }
    private static void out(Form f, Entity e) {
        double w = e.getBbWidth() / 2 - 0.02, h = e.getBbHeight() - 0.05;
        for (int i = 0; i < f.g.length; i++) {
            if (f.off[i] || f.now[i].q().up().y < 0.45) continue;
            V3 p = v(e.position()), d = Hull.push(f.g[i], f.now[i], p, w, h, 2.8);
            if (d == null) continue;
            Vec3 m = Entity.collideBoundingBox(e, v(d), e.getBoundingBox(), e.level(), List.of());
            e.setPos(e.getX() + m.x, e.getY() + m.y, e.getZ() + m.z);
            V3 s = f.now[i].out(f.was[i].in(p)).sub(p);
            if (s.lenSq() > 4e-4) { Vec3 was = e.getDeltaMovement(); s = s.clampLen(1.2); e.setDeltaMovement(was.x * 0.5 + s.x * 0.6, Math.max(was.y, Math.min(0.35, s.len() * 0.4)), was.z * 0.5 + s.z * 0.6); }
        }
    }

    // ================================================================== walking
    /** Players move themselves: their own copy on their own screen meets the machines, the server believes it. */
    private static boolean touchable(Entity e) {
        if (e.noPhysics || e.isPassenger() || e.isSpectator() || e instanceof Heavy) return false;
        if (e instanceof Player p) return p.isLocalPlayer();
        if (e instanceof SoldierEntity s) return !s.onRamp();
        return e instanceof LivingEntity || e instanceof ItemEntity || e instanceof ExperienceOrb;
    }

    /** What is left of a step after the machines have been asked too. @param want before the blocks were asked, @param m after */
    public static Vec3 collide(Entity e, Vec3 want, Vec3 m) {
        World w = WORLD.get(e.level());
        if (w == null || w.forms.isEmpty() || !touchable(e)) return m;
        double half = e.getBbWidth() / 2, high = e.getBbHeight(), step = e.maxUpStep(), far = m.length() + 3;
        boolean me = e instanceof Player, ground = e.onGround() || me && climbing, landed = m.y != want.y && want.y < 0;
        Ride r = w.rides.get(e);
        V3 at = v(e.position()), go = v(m), was = go;
        Form on = null; int og = 0; boolean wall = false;
        List<Form> near = null;
        for (Form f : w.forms.values()) if (f.now != null && at.sub(v(f.h.self().position())).lenSq() < sq(f.hull.reach + far)) { if (near == null) near = new ArrayList<>(2); near.add(f); }
        if (near == null) { if (r != null && landed) w.rides.remove(e); return m; }
        for (int pass = 0; pass < 2; pass++) for (Form f : near) for (int i = 0; i < f.g.length; i++) {
            if (f.off[i]) continue;
            boolean mine = r != null && r.f == f && r.air == 0;
            Hull.Way k = Hull.walk(f.g[i], f.now[i], at, half, high, go, ground || on != null, step, mine && ground && want.y <= 0 ? 0.35 : 0);
            go = k.m;
            wall |= k.wall;
            if (k.floor) { on = f; og = i; }
        }
        if (go != was) {                                                                          // the machine may not push anybody into the wall behind him
            Vec3 t = v(go);
            if (!e.level().noBlockCollision(e, e.getBoundingBox().move(t).deflate(1e-5))) go = v(Entity.collideBoundingBox(e, t, e.getBoundingBox(), e.level(), List.of()));
        }
        if (on != null) {
            if (r == null || r.f != on) { r = new Ride(); w.rides.put(e, r); }
            r.f = on; r.g = og; r.air = 0;
            e.resetFallDistance();
            r.walked += Math.hypot(go.x, go.z);
            if (r.walked > 1.7 && me && e.onGround()) { r.walked = 0; e.level().playLocalSound(e.getX(), e.getY(), e.getZ(), SoundEvents.NETHERITE_BLOCK_STEP, SoundSource.PLAYERS, e.isShiftKeyDown() ? 0.04f : 0.18f, 0.9f + e.getRandom().nextFloat() * 0.2f, false); }
        } else if (r != null) { if (landed) w.rides.remove(e); else r.air++; }
        if (me && wall) sinceWall = 0;
        return v(go);
    }

    /** A sneaking player does not step off a wing either. */
    public static Vec3 edge(Player p, Vec3 m) {
        World w = WORLD.get(p.level());
        Ride r = w == null ? null : w.rides.get(p);
        if (r == null || r.air > 0 || !p.isShiftKeyDown() || m.y > 0 || p.getAbilities().flying) return null;
        double x = m.x, z = m.z;
        for (int i = 0; i < 40 && x != 0 && !held(p, x, 0); i++) x = less(x);
        for (int i = 0; i < 40 && z != 0 && !held(p, 0, z); i++) z = less(z);
        for (int i = 0; i < 40 && (x != 0 || z != 0) && !held(p, x, z); i++) { x = less(x); z = less(z); }
        return new Vec3(x, m.y, z);
    }
    private static double less(double a) { return Math.abs(a) < 0.05 ? 0 : a - Math.signum(a) * 0.05; }
    private static boolean held(Entity e, double x, double z) { return !e.level().noBlockCollision(e, e.getBoundingBox().move(x, -e.maxUpStep(), z)) || under(e, null, x, z, e.maxUpStep()); }

    private static boolean under(Entity e, Heavy only, double x, double z, double far) {
        World w = WORLD.get(e.level());
        if (w == null) return false;
        V3 at = v(e.position()).add(new V3(x, 0.02, z));
        for (Form f : w.forms.values()) {
            if (f.now == null || only != null && f.h != only || at.sub(v(f.h.self().position())).lenSq() > sq(f.hull.reach + 3)) continue;
            for (int i = 0; i < f.g.length; i++) if (!f.off[i] && Hull.under(f.g[i], f.now[i], at, e.getBbWidth() / 2, far)) return true;
        }
        return false;
    }
    /** Somebody has this machine under his feet, or walks about in it. */
    public static boolean aboard(Entity e, Heavy h) { return under(e, h, 0, 0, 1.6); }
    /** Has something of ours to stand on or to hold on to; the server takes others for flying. */
    public static boolean held(Entity e) {
        if (under(e, null, 0, 0, 0.8)) return true;
        World w = WORLD.get(e.level());
        if (w != null) for (Form f : w.forms.values()) if (near(f, e, 0.7)) return true;
        return false;
    }
    private static boolean near(Form f, Entity e, double margin) {
        V3 at = v(e.position()).sub(new V3(0, margin * 0.5, 0));
        if (f.now == null || at.sub(v(f.h.self().position())).lenSq() > sq(f.hull.reach + margin + 3)) return false;
        for (int i = 0; i < f.g.length; i++) if (Hull.inside(f.g[i], f.now[i], at, e.getBbWidth() / 2 + margin, e.getBbHeight() + margin)) return true;
        return false;
    }
    /** The machine has really touched him, and he is not simply riding on it. */
    public static boolean struck(Heavy h, Entity e) {
        World w = WORLD.get(e.level());
        Form f = w == null ? null : w.forms.get(h.self().getId());
        return f == null || near(f, e, 0.55) && !aboard(e, h);
    }

    public static java.util.Collection<Form> forms(Level l) { World w = WORLD.get(l); return w == null ? List.of() : w.forms.values(); }
    /** 0 whole .. 1 lost, as this side knows it; wrecks have a fire of their own. */
    public static float damage(Heavy h) {
        return h instanceof TankEntity t ? t.vis[TankEntity.DAMAGE] : h instanceof RigEntity t ? t.vis[RigEntity.DAMAGE] : h instanceof TruckEntity t ? t.vis[TruckEntity.DAMAGE] : h instanceof HeliEntity t ? t.vis[HeliEntity.DAMAGE]
                : h instanceof AircraftEntity t ? t.vis[AircraftEntity.DAMAGE] : h instanceof PickupEntity t ? t.vis[PickupEntity.DAMAGE] : h instanceof ShipEntity t ? t.vis[ShipEntity.DAMAGE] : h instanceof LunEntity t ? t.vis[LunEntity.DAMAGE] : 0;
    }

    // ================================================================== lines
    public static Form form(Heavy h) { World w = WORLD.get(h.self().level()); return w == null ? null : w.forms.get(h.self().getId()); }
    /** Where a segment meets one machine. */
    public static Hit ray(Form f, Vec3 from, Vec3 to) {
        if (f == null || f.now == null) return null;
        V3 a = v(from), b = v(to), c = v(f.h.self().position()), d = b.sub(a);
        double l = Math.max(1e-9, d.lenSq()), s = Math.max(0, Math.min(1, c.sub(a).dot(d) / l));
        if (a.add(d.mul(s)).sub(c).lenSq() > sq(f.hull.reach + 1)) return null;
        double best = 9; int g = 0;
        for (int i = 0; i < f.g.length; i++) { if (f.off[i]) continue; double t = f.g[i].ray(f.now[i].in(a), f.now[i].in(b)); if (t >= 0 && t < best) { best = t; g = i; } }
        return best > 1 ? null : new Hit(f.h, f, f.g[g], best, from.lerp(to, best), f.body().in(a.add(d.mul(best))));
    }
    /** About how far a point is from the nearest part of a machine; far more than `most` if it is beyond that. */
    static double gap(Heavy h, Vec3 at, double most) {
        Form f = form(h); if (f == null || f.now == null) return 1e9; V3 a = v(at); if (a.sub(v(h.self().position())).len() > f.hull.reach + most + 1) return 1e9;
        for (double k = .25; k <= most; k *= 1.35) for (int i = 0; i < f.g.length; i++) { if (f.off[i]) continue; V3 p = f.now[i].in(a); if (f.g[i].overlaps(new double[]{p.x - k, p.y - k, p.z - k, p.x + k, p.y + k, p.z + k})) return k; }
        return 1e9;
    }
    /** From its middle to its farthest end. */
    static double reach(Heavy h) { Form f = form(h); return f == null ? 0 : f.hull.reach; }
    /** Would a man who stands there be in something of this machine. */
    static boolean hits(Form f, V3 at) { if (f != null && f.now != null) for (int i = 0; i < f.g.length; i++) if (!f.off[i] && Hull.inside(f.g[i], f.now[i], at, 0.32, 1.8)) return true; return false; }
    /** The first machine on a segment. */
    public static Hit ray(Level l, Vec3 from, Vec3 to, Entity ignore) {
        World w = WORLD.get(l);
        Hit best = null;
        if (w != null) for (Form f : w.forms.values()) { if (f.h.self() == ignore || f.h.self().isRemoved()) continue; Hit h = ray(f, from, to); if (h != null && (best == null || h.t < best.t)) best = h; }
        return best;
    }
    /** The same for a round in flight, nearer than something it has already met. */
    static Hit ray(Level l, Vec3 from, Vec3 to, Entity self, Entity ignore, double nearer) {
        World w = WORLD.get(l);
        Hit best = null;
        if (w != null) for (Form f : w.forms.values()) {
            Entity e = f.h.self();
            if (e == self || e == ignore || !e.isAlive() || !ShellEntity.skinned(e) || ShellEntity.friendly(ignore, e)) continue;
            Hit h = ray(f, from, to);
            if (h != null && h.t < nearer) { best = h; nearer = h.t; }
        }
        return best;
    }
    /** For everything that asks the game which entity a line meets: a speck where the hull is hit, nowhere if it goes past. */
    public static AABB box(Entity e, Vec3 from, Vec3 to) {
        Form f = e instanceof Heavy h ? form(h) : null;
        if (f == null) return e.getBoundingBox();
        Hit h = ray(f, from, to);
        return h == null ? new AABB(e.getX(), -1e7, e.getZ(), e.getX(), -1e7, e.getZ()) : new AABB(h.where, h.where);
    }
}
