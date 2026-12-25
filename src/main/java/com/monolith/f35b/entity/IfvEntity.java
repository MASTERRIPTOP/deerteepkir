package com.monolith.f35b.entity;

import com.monolith.f35b.physics.Fleet;
import com.monolith.f35b.physics.TankModel;
import com.monolith.f35b.physics.V3;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.Map;

/** Relatives of the Bradley: an automatic gun, guided missiles, perhaps a squad behind. */
public class IfvEntity extends BradleyEntity {
    /**
     * @param soak  share of the Bradley's damage that gets through
     * @param door  how far behind the middle the doors are, and the height of the floor there; null: nobody rides in the back
     */
    public record Kind(String id, TankModel.Spec spec, int darts, int heis, int rack, int spares, int squad, int seats, double steady, double soak, double[] door, double roof, double tone, V3... tubes) { }
    private static V3 v(double x, double y, double z) { return new V3(x, y, z); }

    public static final Map<String, Kind> ALL = new LinkedHashMap<>();
    static {
        add(new Kind("terminator", Fleet.of("terminator").spec, 850, 850, 4, 8, 0, 1, 9, 0.34, null, 2.4, 0.80, v(-1.12, 2.68, -1.0), v(1.12, 2.68, -1.0), v(-1.12, 2.44, -1.0), v(1.12, 2.44, -1.0)));
        add(new Kind("btr4", TankModel.BTR4, 150, 300, 2, 4, 7, 9, 3, 1.25, new double[]{3.9, 1.0}, 2.95, 1.15, v(0.86, 2.94, -0.9), v(0.86, 2.72, -0.9)));
    }
    static {                                                   // the rest stands in the table, see tools/fleet_hundred.py
        for (Fleet.Kind k : Fleet.ALL) if (k.ifv && k.tubes != null)
            add(new Kind(k.id, k.spec, k.ap, k.he, k.rack, k.spares, k.squad, k.seats, k.steady, k.soak, k.door, k.roof, k.tone, k.tubes));
    }
    private static void add(Kind k) { ALL.put(k.id, k); }

    private Kind kind;
    /** Front wheels, radians; every client works it out from how the machine turns. */
    public float steer, steerOld;

    public IfvEntity(EntityType<? extends IfvEntity> type, Level level) { super(type, level); }
    public Kind kind() { if (kind == null) kind = ALL.get(EntityType.getKey(getType()).getPath()); return kind; }

    @Override public TankModel.Spec spec() { return kind().spec; }
    @Override protected int darts() { return kind().darts; }
    @Override protected int heis() { return kind().heis; }
    @Override protected int spares() { return kind().spares; }
    @Override public int rack() { return kind().rack; }
    @Override public int squadSize() { return kind().squad; }
    @Override protected int seatCount() { return kind().seats; }
    @Override public double steady() { return kind().steady; }
    @Override public boolean folds() { return false; }
    @Override public V3 tube(int n) { V3[] t = kind().tubes; return t.length == 0 ? TankModel.muzzle(st) : TankModel.onTurret(st, t[Math.floorMod(kind().rack - n, t.length)]); }
    @Override public V3 standing(int i) { return new V3(i % 2 == 0 ? -0.55 : 0.55, kind().roof, 2.05 + (i - 1) / 2 * 0.62); }

    @Override public Vec3 foot() {
        if (kind().door == null) return super.foot();
        V3 p = st.pos.add(st.q.rot(new V3(0, 0, kind().door[0] + 1.2)));
        return new Vec3(p.x, surface(p.x, p.z), p.z);
    }
    @Override public Vec3 onRamp(double t, double x) {
        double[] d = kind().door;
        if (d == null) return super.onRamp(t, x);
        double z = d[0] - 1.6 + 2.8 * t, y = z < d[0] ? d[1] : d[1] * (1 - (z - d[0]) / 1.2);
        V3 p = st.pos.add(st.q.rot(new V3(x * 0.8, Math.max(0, y) - spec().cg, z)));
        return new Vec3(p.x, p.y, p.z);
    }

    @Override public void shellHit(int face, int type) { double was = damage; super.shellHit(face, type); damage = was + (damage - was) * kind().soak; }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() || !spec().wheeled) return;
        steerOld = steer;
        double l = vis[TRACK_L] - visOld[TRACK_L], r = vis[TRACK_R] - visOld[TRACK_R], v = (l + r) / 2, w = (r - l) / (2 * spec().trackX);
        double want = Math.abs(v) < 0.01 ? 0 : Math.max(-0.55, Math.min(0.55, Math.atan(w * 4.6 / v)));
        steer += (float) ((want - steer) * 0.35);
    }
}
