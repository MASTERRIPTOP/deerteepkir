package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.Fleet;
import com.monolith.f35b.physics.TankModel;
import com.monolith.f35b.physics.V3;
import net.minecraft.core.particles.DustParticleOptions;
import com.monolith.f35b.Fx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** The tanks of the nations. What makes each of them different stands in {@link Fleet}: gun, loader, armour, missiles, smoke, active protection. */
public class FleetTank extends DestroyerEntity implements Remote {
    /** Data slots, shared with other vehicles' equipment. RAMP opens the stern door of the Merkava. */
    public static final int SMOKES = 34, SALVOS = 36, SHIELD = 38, STOPS = 39;
    /** Order from the seat. */
    public static final int SMOKE = 131;
    public static final double SMOKE_TIME = 10, SHIELD_TIME = 18, DAZZLE_TIME = 9;
    public static final int SCREEN = 240;

    private Fleet.Kind kind;                       // no initialiser: it is asked for while the object is still being built
    public int smokes, salvos, shield, stops;
    public double smokeCd, shieldT;
    /** On the client: ticks the last screen will go on for, and where it hangs. */
    public int screen;
    public Vec3 screenAt = Vec3.ZERO;

    public FleetTank(EntityType<? extends FleetTank> type, Level level) {
        super(type, level);
        rockets = kind().missiles; smokes = kind().smoke; shield = full();
    }

    public Fleet.Kind kind() {
        if (kind == null) kind = Fleet.of(EntityType.getKey(getType()).getPath());
        return kind;
    }
    private int full() { return kind().dazzler ? 1 : kind().aps; }

    /** Four men where the gun is loaded by hand. */
    private static final java.util.Set<String> LOADERS = java.util.Set.of("leopard2a7", "leopard1", "tiger2", "t34", "m1a2", "challenger2", "challenger3", "merkava4", "pzh2000", "as90", "plz05", "type99sp", "malka", "t62m", "t55a", "is3", "kv2", "tiger1", "panther", "pz4", "maus", "sherman", "type74", "m60a3", "chieftain", "ariete", "msta", "akatsiya", "gvozdika", "paladin", "k9", "obj279", "t35", "kv1", "ferdinand", "isu152", "leo2a4");
    @Override public int crew() { return LOADERS.contains(kind().id) ? 4 : 3; }
    @Override public boolean jagd() { return false; }
    @Override public boolean fv() { return false; }
    @Override public boolean sprut() { return kind().missiles > 0; }
    @Override public boolean floats() { return false; }
    @Override public TankModel.Spec spec() { return kind().spec; }
    @Override public int maxAp() { return kind().ap; }
    @Override public int maxHe() { return kind().he; }
    @Override public int maxRockets() { return kind().missiles; }
    /** Howitzers: shortest and longest shot by the map, and how long a shell is on its way. */
    /** A howitzer may be told to shell the ground it stands on, like every launcher: the one who orders it is warned and knows what he does. */
    public static final int NEAR = 0, FAR = 1800;
    public static double flight(double d) { return 4.5 + d / 160; }
    /** Barrel up for that distance; the first shells of a burst go higher and take longer, so that all of them land at once. */
    public static double lift(double d, int early) { return Math.toRadians(Math.min(66, 58 - 14 * d / FAR + 4 * early)); }

    private int high() { return kind().hesh ? ShellEntity.HESH : ShellEntity.HE; }
    @Override public int[] kinds() { return kind().arty ? new int[]{ShellEntity.HE152, ShellEntity.AP} : kind().missiles > 0 ? new int[]{ShellEntity.AP, high(), ShellEntity.ATGM} : new int[]{ShellEntity.AP, high()}; }
    @Override public int ammo(int k) { return k == ShellEntity.HESH || k == ShellEntity.HE152 ? he : super.ammo(k); }
    @Override protected int shellFor(boolean armour) { return kind().arty ? ShellEntity.HE152 : armour ? ShellEntity.AP : high(); }
    @Override protected int mgKind() { return kind().hmg ? ShellEntity.HMG : ShellEntity.MG; }
    @Override public V3 exhaust() { double[] e = kind().exhaust; return new V3(kind().twin && random.nextBoolean() ? -e[0] : e[0], e[1], e[2]); }

    /** How hard a hit of this gun is, compared with the gun the damage tables were made for. */
    public double punch(int k) { return k == ShellEntity.AP ? kind().punch : k == ShellEntity.HE ? 0.5 + 0.5 * kind().punch : k == ShellEntity.HESH ? 0.46 : 1; }

    // ===================================================================== data
    @Override protected void readAdditionalSaveData(ValueInput n) { super.readAdditionalSaveData(n); smokes = n.getIntOr("smokes", kind().smoke); shield = n.getIntOr("shield", full()); }
    @Override protected void addAdditionalSaveData(ValueOutput o) { super.addAdditionalSaveData(o); o.putInt("smokes", smokes); o.putInt("shield", shield); }
    @Override public void fillVis() { super.fillVis(); vis[SMOKES] = smokes; vis[SALVOS] = salvos; vis[SHIELD] = shield; vis[STOPS] = stops; vis[RAMP] = (float) hatch; }
    @Override public void adopt(float[] v, boolean trusted) { super.adopt(v, trusted); if (trusted) take(v[SMOKES], v[SALVOS], v[SHIELD], v[STOPS]); }
    @Override protected void fromServer() { super.fromServer(); take(synced(SMOKES), synced(SALVOS), synced(SHIELD), synced(STOPS)); }
    private void take(float a, float b, float c, float d) { smokes = Math.round(a); salvos = Math.round(b); shield = Math.round(c); stops = Math.round(d); }

    // =================================================================== weapons
    @Override protected boolean wantsAmmo() { return super.wantsAmmo() || smokes < kind().smoke || !kind().dazzler && shield < full(); }
    @Override protected void resupply() { super.resupply(); smokes = Math.min(kind().smoke, smokes + 1); shield = Math.max(shield, Math.min(full(), shield + 1)); }

    @Override
    public void trigger(int type) {
        if (type == SMOKE) { screen(); return; }
        if (kind().arty && type == ShellEntity.AP) return;                       // guided shells fly by the map only
        if (type == ShellEntity.HESH && kind().hesh || type == ShellEntity.HE152 && kind().arty) {
            if (reload > 0.3 || he <= 0) return;
            he--; reload = spec().reload * quick();
            ShellEntity.fire(this, type);
            return;
        }
        super.trigger(type);
    }

    /** One shell of a fire mission: the gun already points there, the client has laid it. */
    public void mission(int x, int z, boolean guided, int wait) {
        double dx = x + 0.5 - getX(), dz = z + 0.5 - getZ(), d = Math.hypot(dx, dz);
        if (!kind().arty || !(level() instanceof ServerLevel sl) || reload > 0.3 || (guided ? ap : he) <= 0 || d < NEAR || d > FAR || st.vel.len() > 0.6 || Jam.on(this)) return;
        V3 b = TankModel.bore(st);
        if (b.y < 0.4 || d >= 2 && (b.x * dx + b.z * dz) / d / Math.max(0.05, Math.hypot(b.x, b.z)) < 0.995) return;          // straight overhead there is no bearing to keep
        if (guided) ap--; else he--;
        reload = spec().reload * quick();
        ShellEntity s = ShellEntity.launch(sl, this, TankModel.muzzle(st), b, ShellEntity.HE152, V3.ZERO);
        s.climbing = true;
        Strikes.howitzer(sl, this, x + 0.5, z + 0.5, guided, flight(d) + Math.max(0, Math.min(40, wait)));
        if (seats().acts(Seats.GUNNER) instanceof net.minecraft.world.entity.player.Player by) shotBy(by);
    }

    // ------------------------------------------------------------------ from a pocket computer
    private Mission mission; private int left; private double late;
    @Override public boolean remote() { return kind().arty; }
    @Override public Mission mission() { return mission; }
    @Override public void mission(Mission m) { mission = m; left = m == null ? 0 : Math.min(he, m.rounds >= PACK ? kind().burst : m.rounds); }
    @Override public int remoteMin() { return NEAR; }
    @Override public int remoteMax() { return FAR; }
    @Override public int remoteRounds() { return he; }
    @Override public int remotePack() { return Math.min(he, kind().burst); }
    @Override public double remoteReload() { return mission == null ? reload : 0; }
    @Override public float remoteProgress() { return mission == null ? 0 : (float) Math.max(0, Math.min(1, 1 - Math.acos(Math.max(-1, Math.min(1, TankModel.bore(st).dot(aimed(0))))) / 1.6)); }
    @Override public double remoteFlight(double d) { return flight(d) + late; }
    /** @param early shells of the burst that are still to come after this one: it flies higher, and all of them land together */
    private V3 aimed(int early) {
        double dx = mission.x + 0.5 - getX(), dz = mission.z + 0.5 - getZ(), d = Math.hypot(dx, dz), e = lift(d, early);
        if (d < 2) { V3 b = TankModel.bore(st); double h = Math.hypot(b.x, b.z); if (h < 0.05) { b = st.q.rot(new V3(0, 0, -1)); h = Math.max(1e-6, Math.hypot(b.x, b.z)); } dx = b.x / h; dz = b.z / h; d = 1; }      // its own place: the barrel only goes up, where it points already
        return new V3(dx / d * Math.cos(e), Math.sin(e), dz / d * Math.cos(e));
    }
    @Override
    protected boolean tablet(ServerLevel sl) {
        if (mission == null) return false;
        Remote.awake(this); mission.ticks++; in.engineOn = true;
        if (left <= 0) { if (mission.ticks > 40) mission = null; return true; }
        if (Jam.on(this)) { com.monolith.f35b.os.Guns.failed(sl, this, mission, "Помехи: установка не слышит планшет", "Jamming: the launcher does not hear the tablet"); mission(null); return false; }
        if (mission.ticks > 1200) { com.monolith.f35b.os.Guns.failed(sl, this, mission, "Установка не смогла навестись", "The launcher could not take aim"); mission(null); return false; }
        int early = (left - 1) % Math.max(1, kind().burst);
        V3 to = aimed(early), a = st.q.inv(to);
        double off = Math.atan2(-a.x, -a.z), wide = spec().yaw;
        if (wide < Math.PI && Math.abs(off) > wide * 0.8) { in.brake = false; in.turn = Math.max(-1, Math.min(1, off * 3)); return true; }         // the gun swings only a little: the hull has to come round
        in.aim = to.mul(500);
        if (reload > 0 || st.vel.len() > 0.4 || st.omega.len() > 0.05 || TankModel.bore(st).dot(to) < 0.9998) return true;
        int had = he, wait = (int) Math.ceil(early * spec().reload);
        mission(mission.x, mission.z, false, wait);
        if (he >= had) return true;
        TankModel.fire(st); shots++; left--; mission.ticks = 0;
        if (!mission.fired) { mission.fired = true; late = Math.min(40, wait); com.monolith.f35b.os.Guns.away(sl, this, mission); late = 0; }
        return true;
    }

    private void screen() {
        if (smokes <= 0 || smokeCd > 0 || !(level() instanceof ServerLevel sl)) return;
        smokes--; smokeCd = SMOKE_TIME; salvos++;
        Smoke.put(sl, cloud(), 11, SCREEN);
        sl.playSound(null, getX(), getY() + 1, getZ(), MonolithF35B.SND_ATGM, net.minecraft.sounds.SoundSource.NEUTRAL, 0.7f, 1.7f);
    }
    /** The grenades burst in front of the turret; the tank itself stands at the edge of the cloud. */
    public Vec3 cloud() { V3 b = TankModel.bore(st); double l = Math.max(1e-3, Math.hypot(b.x, b.z)); return new Vec3(getX() + b.x / l * 7, getY() + 1, getZ() + b.z / l * 7); }

    // ------------------------------------------------------------- active protection
    private static final double REACH = 5.5;

    private void protect(ServerLevel sl) {
        Vec3 c = new Vec3(getX(), getY() + 0.6, getZ());
        boolean dazzle = kind().dazzler;
        for (ShellEntity s : sl.getEntitiesOfClass(ShellEntity.class, getBoundingBox().inflate(dazzle ? 60 : 34))) {
            if (shield <= 0) return;
            int k = s.kind();
            boolean solid = kind().strong && (k == ShellEntity.AP || k == ShellEntity.AP128) && s.getId() % 3 == 0;        // one dart in three
            if (s.vehicle() == this || !s.isAlive() || !(dazzle ? s.guided() || k == ShellEntity.JAVELIN && s.prey() == this : ShellEntity.stoppable(k) || solid)) continue;
            Vec3 v = s.flight(), to = c.subtract(s.position());
            double t = to.dot(v) / Math.max(1e-6, v.lengthSqr()), len = to.length();
            if (t <= 0 || !dazzle && t > 2.2 && len > REACH + 3) continue;                            // flying away, or still far
            if (s.prey() != this && s.position().add(v.scale(t)).distanceTo(c) > REACH + (dazzle ? 2 : 0)) continue;          // a miss
            shield--; shieldT = 0; stops++;
            if (dazzle) {
                s.over("stopped", this); s.dazzle();
                var red = new DustParticleOptions(0xFF3020, 1.4f);
                for (int i = 1; i < 40; i++) { Vec3 p = c.add(0, 1.6, 0).lerp(s.position(), i / 40.0); sl.sendParticles(red, true, true, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0); }
                sl.playSound(null, getX(), getY() + 1, getZ(), MonolithF35B.SND_REPULSE, net.minecraft.sounds.SoundSource.NEUTRAL, 0.7f, 1.9f);
            } else {
                Vec3 at = len < 5 ? s.position() : c.add(to.scale(-5.5 / len));
                s.over("stopped", this); s.discard();
                sl.sendParticles(Fx.EXPLOSION, true, true, at.x, at.y, at.z, 3, 0.4, 0.4, 0.4, 0);
                sl.sendParticles(Fx.FLAME, true, true, at.x, at.y, at.z, 34, 0.2, 0.2, 0.2, 0.22);
                sl.sendParticles(Fx.LARGE_SMOKE, true, true, at.x, at.y, at.z, 26, 0.5, 0.5, 0.5, 0.06);
                sl.playSound(null, at.x, at.y, at.z, MonolithF35B.SND_BLAST, net.minecraft.sounds.SoundSource.NEUTRAL, 0.8f, 1.8f);
            }
        }
    }

    @Override
    public void tick() {
        if (level() instanceof ServerLevel sl) {
            if (mission != null && (getControllingPassenger() != null || seats().remote(Seats.GUNNER) != null)) mission(null);        // a man aboard outranks the tablet
            smokeCd = Math.max(0, smokeCd - 0.05);
            if (shield < full()) { if ((shieldT += 0.05) >= (kind().dazzler ? DAZZLE_TIME : SHIELD_TIME)) { shieldT = 0; shield++; } } else shieldT = 0;
            if (full() > 0 && isVehicle() && !Jam.on(this)) protect(sl);
        }
        super.tick();
        if (level().isClientSide() && kind().legs) { if (legs == null) legs = new Walker(); legs.tick(this); }
    }
    /** Legs of the walker, on the client only. */
    public Walker legs;
}
