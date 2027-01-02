package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.TankModel;
import com.monolith.f35b.physics.V3;
import net.minecraft.core.BlockPos;
import com.monolith.f35b.Fx;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** "Prigovor", a tank destroyer without a turret: a rail gun that goes through a row of tanks and the wall behind them, six missiles from above, and a cloak for the ambush. */
public class PrigovorEntity extends TankEntity {
    /** Data slots shared with what the Bradley uses for its own things. CHARGE is the gunner's, the rest the server's. BOLT fades from one after a shot, BEAM is its length. */
    public static final int CHARGE = 32, CLOAK = 33, CELL = 34, VOLLEY_CD = 35, BEAM = 37, BOLT = 38;
    /** Orders that come down the same wire as the trigger. */
    public static final int VOLLEY = 104, HIDE = 105;
    /** The volley is a shot like any other. */
    @Override protected boolean mayPull(net.minecraft.world.entity.player.Player by, int code) { return code == VOLLEY ? seats().acts(Seats.GUNNER) == by : super.mayPull(by, code); }
    @Override protected boolean straight() { return true; }
    public static final int SLUGS = 20, MISSILES = 6;
    public static final double REACH = 500, CHARGE_TICKS = 28, HIDDEN = 30, REST = 45, VOLLEY_TIME = 25;
    /** How many blocks of wall one slug goes through. */
    private static final int WALL = 16;

    public double charge, cloak, cell = 1, volleyCd, bolt;
    public float beam;
    public boolean hide;
    private double hurt;
    private final List<Entity> queue = new ArrayList<>();
    private int launched;

    public PrigovorEntity(EntityType<? extends PrigovorEntity> type, Level level) { super(type, level); }

    @Override public TankModel.Spec spec() { return TankModel.PRIGOVOR; }
    @Override public int maxAp() { return SLUGS; }
    @Override public int maxHe() { return 0; }
    @Override protected int shellFor(boolean armour) { return ShellEntity.AP; }
    @Override protected void resupply() { ap = Math.min(maxAp(), ap + 4); }
    /** Nobody finds it now: no lock, no soldier, no camera. */
    public boolean hidden() { return cloak > 0.7; }

    // ===================================================================== data
    @Override
    protected void readAdditionalSaveData(ValueInput n) { super.readAdditionalSaveData(n); cell = n.getDoubleOr("cell", 1); volleyCd = n.getDoubleOr("volley", 0); }
    @Override
    protected void addAdditionalSaveData(ValueOutput o) { super.addAdditionalSaveData(o); o.putDouble("cell", cell); o.putDouble("volley", volleyCd); }
    @Override
    public void fillVis() {
        super.fillVis();
        vis[CHARGE] = (float) charge; vis[CLOAK] = (float) cloak; vis[CELL] = (float) cell; vis[VOLLEY_CD] = (float) volleyCd; vis[BEAM] = beam; vis[BOLT] = (float) bolt;
    }
    @Override
    public void adopt(float[] v, boolean trusted) {
        super.adopt(v, trusted);
        charge = Math.max(0, Math.min(1, v[CHARGE]));
        if (trusted) read(v[CLOAK], v[CELL], v[VOLLEY_CD], v[BEAM], v[BOLT]);
    }
    @Override
    protected void fromServer() { super.fromServer(); read(synced(CLOAK), synced(CELL), synced(VOLLEY_CD), synced(BEAM), synced(BOLT)); }
    private void read(float a, float b, float c, float d, float e) { cloak = a; cell = b; volleyCd = c; beam = d; bolt = e; }

    // =================================================================== weapons
    @Override
    public void trigger(int type) {
        if (!(level() instanceof ServerLevel sl)) return;
        if (type == VOLLEY) { aim(sl); return; }
        if (type == HIDE) { hide = !hide && cell > 0.15; return; }
        if (type != ShellEntity.AP && type != ShellEntity.HE || reload > 0.3 || ap <= 0) return;
        ap--;
        reload = spec().reload;
        reveal();
        rail(sl);
    }

    private void reveal() { hide = false; }

    /** The slug is there at once. Everything on the line is hit; walls only shorten it. */
    private void rail(ServerLevel sl) {
        V3 root = TankModel.onTurret(st, new V3(0, spec().gunY, spec().gunZ - 1)), m = TankModel.muzzle(st), b = TankModel.bore(st);
        Vec3 breech = new Vec3(root.x, root.y, root.z), from = new Vec3(m.x, m.y, m.z), dir = new Vec3(b.x, b.y, b.z);
        boolean grief = sl.getGameRules().get(GameRules.MOB_GRIEFING);
        double len = REACH;
        int thick = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        BlockPos last = null;
        List<BlockPos> holes = new ArrayList<>();
        for (double d = 0; d < REACH; d += 0.25) {
            Vec3 a = from.add(dir.scale(d));
            BlockPos at = BlockPos.containing(a);
            if (at.equals(last)) continue;
            last = at;
            if (!sl.hasChunk(at.getX() >> 4, at.getZ() >> 4) || at.getY() < sl.getMinY() || at.getY() > sl.getMaxY() + 40) { len = d; break; }
            var s = sl.getBlockState(at);
            if (s.getCollisionShape(sl, at).isEmpty()) continue;
            if (s.getDestroySpeed(sl, at) < 0) { len = d; break; }
            thick += s.getBlock().getExplosionResistance() >= 1000 ? 4 : 1;
            if (thick > WALL) { len = d; break; }
            holes.add(at);
        }
        Vec3 end = from.add(dir.scale(len));
        for (Entity e : sl.getEntities(this, new AABB(breech, end).inflate(8))) {
            int[] face = {0};
            double t = ShellEntity.meet(e, breech, end, face);
            if (t < 0) t = ShellEntity.meet(e, breech.add(0, -0.18, 0), end.add(0, -0.18, 0), face);          // the sleeve of plasma around the slug grazes roofs
            if (t < 0 || t > 1 || !e.isAlive() || !e.isPickable() || e.getVehicle() instanceof MonolithVehicle) continue;
            Vec3 at = breech.lerp(end, t);
            if (e instanceof TankEntity k) k.railed(face[0]);
            else if (e instanceof TruckEntity k) k.damage += 1.6; else if (e instanceof RigEntity k) k.damage += 1.4;
            else if (e instanceof HeliEntity k) k.damage += 1.6; else if (e instanceof AircraftEntity k) k.st.damage += 1.6;
            else { e.invulnerableTime = 0; e.hurtServer(sl, sl.damageSources().explosion(this, gunner()), 400); }
            sl.sendParticles(Fx.ELECTRIC_SPARK, true, true, at.x, at.y, at.z, 60, 0.4, 0.4, 0.4, 1.1);
            sl.sendParticles(Fx.EXPLOSION, true, true, at.x, at.y, at.z, 2, 0.4, 0.4, 0.4, 0);
        }
        if (grief) for (BlockPos h : holes) for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
            if (Math.abs(x) + Math.abs(y) + Math.abs(z) > 1) continue;
            p.set(h.getX() + x, h.getY() + y, h.getZ() + z);
            var s = sl.getBlockState(p);
            if (s.isAir() || s.getDestroySpeed(sl, p) < 0 || com.monolith.f35b.war.War.safe(sl, p) || x + y + z != 0 && s.getBlock().getExplosionResistance() >= 1000) continue;
            com.monolith.f35b.war.Heal.open(); if (sl.getBlockEntity(p) != null) sl.destroyBlock(p, false, this);
            else sl.setBlock(p, x + y + z != 0 && random.nextInt(10) == 0 && s.isCollisionShapeFullBlock(sl, p) ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3); com.monolith.f35b.war.Heal.shut();
        }
        if (len < REACH - 1 && thick > 0) {
            sl.explode(this, end.x, end.y, end.z, 4.5f, Level.ExplosionInteraction.TNT);
            sl.sendParticles(Fx.ELECTRIC_SPARK, true, true, end.x, end.y, end.z, 80, 0.6, 0.6, 0.6, 1.2);
        }
        beam = (float) len;
        bolt = 1;
    }

    /** Six missiles share out what is in front: vehicles first, two or more on each when there are few, then soldiers. */
    private void aim(ServerLevel sl) {
        if (volleyCd > 0 || !queue.isEmpty()) return;
        String me = Sides.of(this);
        V3 f = st.q.forward();
        List<Entity> cars = new ArrayList<>(), rest = new ArrayList<>();
        for (Entity e : sl.getEntities(this, getBoundingBox().inflate(230, 90, 230))) {
            boolean car = Sides.armour(e) || e instanceof AircraftEntity || e instanceof DroneEntity d && d.flying();
            if (!car && !(e instanceof SoldierEntity) || !e.isAlive() || e.getVehicle() != null || me != null && me.equals(Sides.of(e))) continue;
            double dx = e.getX() - getX(), dz = e.getZ() - getZ(), d = Math.hypot(dx, dz);
            if (d < 12 || d > 230 || (dx * f.x + dz * f.z) / d < 0.35) continue;
            (car ? cars : rest).add(e);
        }
        Comparator<Entity> near = Comparator.comparingDouble(e -> e.distanceToSqr(this));
        cars.sort(near); rest.sort(near);
        while (queue.size() < MISSILES && !cars.isEmpty()) {
            for (Entity e : cars) if (queue.size() < MISSILES) queue.add(e);
            if (!rest.isEmpty()) break;
        }
        for (Entity e : rest) if (queue.size() < MISSILES) queue.add(e);
        if (queue.isEmpty()) { if (gunner() instanceof ServerPlayer sp) sp.displayClientMessage(Component.translatable("hud.monolith_f35b.volley_none"), true); return; }
        volleyCd = VOLLEY_TIME;
        launched = 0;
        reveal();
    }

    private void launch(ServerLevel sl) {
        Entity prey = queue.remove(0);
        int side = launched % 2 == 0 ? -1 : 1, k = launched / 2;
        launched++;
        V3 from = st.pos.add(st.q.rot(new V3(side * (0.75 + 0.17 * k), 2.55 - spec().cg, 1.6))), dir = st.q.rot(new V3(side * 0.12, 0.85, -0.55));
        ShellEntity.hellfire(sl, this, from, dir, V3.ZERO, prey.isAlive() ? prey : null, prey.position());
        sl.sendParticles(Fx.CLOUD, true, true, from.x, from.y, from.z, 16, 0.2, 0.2, 0.2, 0.12);
        sl.playSound(null, getX(), getY(), getZ(), MonolithF35B.SND_ATGM, SoundSource.NEUTRAL, 1f, 0.95f + random.nextFloat() * 0.2f);
    }

    @Override
    public void tick() {
        if (level() instanceof ServerLevel sl) {
            boolean jam = Jam.on(this);
            volleyCd = Math.max(0, volleyCd - 0.05);
            bolt = Math.max(0, bolt - 0.045);
            if (!isVehicle() && !rails) { charge = 0; hide = false; }                             // led by a script it hides and shows itself when the script says, with nobody in it
            if (damage > hurt + 1e-4 || jam) reveal();                         // a hit or a pulse tears the picture
            hurt = damage;
            if (hide && rails) cell = 1;
            else if (hide) { cell -= 0.05 / HIDDEN * (st.vel.len() > 1.5 ? 2 : 1); if (cell <= 0) { cell = 0; hide = false; } }
            else if (cloak <= 0) cell = Math.min(1, cell + 0.05 / REST);
            double was = cloak;
            cloak = Math.max(0, Math.min(1, cloak + (hide ? 0.04 : -0.10)));
            if (was == 0 && cloak > 0 || was == 1 && cloak < 1) sl.playSound(null, getX(), getY(), getZ(), MonolithF35B.SND_REPULSE, SoundSource.NEUTRAL, 0.35f, hide ? 1.8f : 1.4f);
            if (!queue.isEmpty() && !jam && tickCount % 4 == 0) launch(sl);
        }
        super.tick();
    }
}
