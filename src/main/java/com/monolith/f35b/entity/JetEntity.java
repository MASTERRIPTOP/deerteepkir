package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.Airframe;
import com.monolith.f35b.physics.V3;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.ArrayDeque;

/** Every aircraft of the bonus pack: the numbers come from its {@link JetKind}. */
public class JetEntity extends AircraftEntity implements MapFire, Holder {
    private JetKind kind;
    private final ArrayDeque<int[]> orders = new ArrayDeque<>();
    private int gap, patience;
    private Player ordered;
    /** Ticks for which the hold goes on emptying itself in the air. */
    int dropping;
    @Override public Hold hold() { return kind().hold; }
    @Override public boolean holdOpen() { return st.onGround && vis[BAY] > 0.95f; }
    @Override public com.monolith.f35b.physics.Body.Shape hullShape() { return hold() == null ? super.hullShape() : com.monolith.f35b.physics.Shapes.freighter(airframe(), core(), hold().edge(), hold() == Hold.AN225 ? 42 : hold().edge() < 0 ? 33 : 23); }
    /** Out of the belly of a wide one, not into its floor. */
    @Override protected double beside() { return Math.max(3.4, core().x + 1.3); }
    /** How far the swinging wings are folded back, 0..1; every client works it out by itself. */
    public float sweep, sweepOld;

    public JetEntity(EntityType<? extends JetEntity> type, Level level) { super(type, level); }

    /** Asked for while the parent is still being built, so it cannot be a constructor argument. */
    public JetKind kind() {
        if (kind == null) kind = JetKind.of(EntityType.getKey(getType()).getPath());
        return kind;
    }

    @Override public Airframe airframe() { return kind().airframe; }
    @Override public String assetKey() { return kind().id; }
    @Override protected V3 eyeOffset() { return kind().seats[0]; }
    @Override public V3 seat(int i) { return kind().seats[Math.min(i, kind().seats.length - 1)]; }
    @Override public int places() { return kind().seats.length; }
    @Override public JetArms.Slot[] arms() { return kind().arms; }
    @Override protected V3 core() { return kind().core; }

    @Override
    public void tick() {
        super.tick();
        sweepOld = sweep;
        double fast = Math.sqrt(position().distanceToSqr(xo, yo, zo)) * 20, want = Math.max(0, Math.min(1, (fast - 85) / 55)) * (1 - vis[GEAR]);
        sweep += (float) Math.max(-0.009, Math.min(0.009, want - sweep));
        if (level().isClientSide()) return;
        if (kind().hold != null) {
            LashEntity.work(this);
            if (dropping > 0 && (dropping-- == 1 || st.onGround || vis[BAY] > 0.85f && tickCount % 14 == 0 && !LashEntity.drop(this))) dropping = 0;
        }
        if (orders.isEmpty()) return;
        int i = mapSlot();
        if (i < 0 || ordered == null || seats().acts(Seats.GUNNER) != ordered || st.onGround || ammo[i] <= 0 || ++patience > 400) { orders.clear(); return; }
        if (--gap > 0 || arms()[i].bay() && vis[BAY] < 0.7f) return;
        int[] at = orders.poll();
        launch((ServerLevel) level(), i, at[0] + 0.5, at[1] + 0.5);
        gap = arms()[i].pause();
        patience = 0;
    }

    private void launch(ServerLevel sl, int i, double x, double z) {
        JetArms.Slot s = arms()[i];
        V3 from = mount(i, s.max() - ammo[i]);
        ammo[i]--;
        double far = Math.hypot(x - getX(), z - getZ());
        if (s.shell() == ShellEntity.ATACMS) {                       // straight up out of sight, then down on the point at Mach ten
            ShellEntity.fall(sl, this, ordered, from, st.q.forward().add(new V3(0, 0.55, 0)), ShellEntity.GMLRS).from("kinzhal");
            Strikes.schedule(sl, this, getControllingPassenger(), x, z, 1, 2.5 + far / 700, "kinzhal");
        } else {
            int gx = (int) Math.floor(x), gz = (int) Math.floor(z);
            sl.getChunk(gx >> 4, gz >> 4);
            double y = sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx, gz);
            ShellEntity m = ShellEntity.cruise(sl, this, ordered, from, st.q.forward().add(new V3(0, -0.15, 0)), drift(), new net.minecraft.world.phys.Vec3(x, y, z)); if (s.key().equals("x101")) m.from("kh101");
        }
        sl.playSound(null, getX(), getY(), getZ(), MonolithF35B.SND_MOSKIT, SoundSource.PLAYERS, 0.8f, 1.25f);
    }

    // --------------------------------------------------------------- weapons that go by the map
    /** The slot that is aimed on the map, or -1. */
    public int mapSlot() { for (int i = 0; i < 3; i++) if (arms()[i].map()) return i; return -1; }
    @Override public int mapMin() { return 120; }
    @Override public int mapMax() { return mapSlot() < 0 ? 0 : arms()[mapSlot()].max() > 4 ? 6000 : 4000; }
    @Override public int mapRounds() { return mapSlot() < 0 ? 0 : ammo[mapSlot()]; }
    @Override public boolean mapReady() { return !st.onGround && !Jam.on(this); }
    @Override public double mapReload() { return 0; }
    @Override public V3 mapNose() { return st.q.forward(); }
    @Override public String mapAmmo() { return "w_" + arms()[Math.max(0, mapSlot())].key(); }
    @Override
    public void mapFire(Player by, int[] xz) {
        int i = mapSlot();
        if (i < 0 || by != seats().acts(Seats.GUNNER) || st.onGround || Jam.on(this)) return;
        orders.clear();
        for (int k = 0; k + 1 < xz.length && orders.size() < ammo[i]; k += 2) {
            double d = Math.hypot(xz[k] - getX(), xz[k + 1] - getZ());
            if (d >= mapMin() * 0.8 && d <= mapMax() * 1.05) orders.add(new int[]{xz[k], xz[k + 1]});
        }
        ordered = by; gap = 1; patience = 0;
    }
}
