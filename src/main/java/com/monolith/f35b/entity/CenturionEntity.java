package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.TankModel;
import com.monolith.f35b.physics.V3;
import net.minecraft.core.BlockPos;
import com.monolith.f35b.Fx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** "Centurion-M": two 152 mm guns, a plasma cutter that goes through anything within thirty blocks, and shutters that turn the tank into a fort. Slow, and no active shield. */
public class CenturionEntity extends TankEntity {
    /** Data slots shared with what the Bradley uses for its own things. CUT is the driver's wish, BEAM the length the server allows. */
    public static final int LOADED = 32, LOAD_T = 33, FORT = 34, CELL = 36, BEAM = 37, HOT = 38, CUT = 39;
    /** Not a shell: the order to lower or raise the shutters. */
    public static final int SHUTTERS = 103;
    public static final int MAX_152AP = 24, MAX_152HE = 20;
    public static final double LOAD = 8, LOAD_FORT = 4.5, GAP = 0.5, REACH = 30, BURN = 7, COOL = 14, DROP = 0.52, BORE = 0.33;

    public int loaded = 2;
    /** Seconds until the next barrel is loaded; how far the shutters are down; plasma left; burnt out until it has cooled. */
    public double loadT, fort, cell = 1;
    public boolean fortWanted, hot;
    public float beam;
    private int dwell;
    private BlockPos spot;

    public CenturionEntity(EntityType<? extends CenturionEntity> type, Level level) {
        super(type, level);
        shell = ShellEntity.AP152;
    }

    @Override public TankModel.Spec spec() { return TankModel.CENTURION; }
    @Override public int maxAp() { return MAX_152AP; }
    @Override public int maxHe() { return MAX_152HE; }

    // ===================================================================== data
    @Override
    protected void readAdditionalSaveData(ValueInput n) {
        super.readAdditionalSaveData(n);
        loaded = Math.max(0, Math.min(2, n.getIntOr("loaded", 2))); cell = n.getDoubleOr("cell", 1); hot = n.getIntOr("hot", 0) > 0;
        fort = n.getDoubleOr("fort", 0); fortWanted = fort > 0.5;
    }
    @Override
    protected void addAdditionalSaveData(ValueOutput o) {
        super.addAdditionalSaveData(o);
        o.putInt("loaded", loaded); o.putDouble("cell", cell); o.putInt("hot", hot ? 1 : 0); o.putDouble("fort", fort);
    }
    @Override
    public void fillVis() {
        super.fillVis();
        vis[LOADED] = loaded; vis[LOAD_T] = (float) loadT; vis[FORT] = (float) fort; vis[CELL] = (float) cell; vis[BEAM] = beam; vis[HOT] = hot ? 1 : 0;
    }
    @Override
    public void adopt(float[] v, boolean trusted) {
        super.adopt(v, trusted);
        if (trusted) read(v[LOADED], v[LOAD_T], v[FORT], v[CELL], v[BEAM], v[HOT]);
    }
    @Override
    protected void fromServer() {
        super.fromServer();
        read(synced(LOADED), synced(LOAD_T), synced(FORT), synced(CELL), synced(BEAM), synced(HOT));
    }
    private void read(float a, float b, float c, float d, float e, float f) {
        loaded = Math.round(a); loadT = b; fort = c; cell = d; beam = e; hot = f > 0.5f;
    }

    // =================================================================== weapons
    @Override protected void resupply() { ap = Math.min(maxAp(), ap + 4); he = Math.min(maxHe(), he + 4); }
    @Override protected int shellFor(boolean armour) { return armour ? ShellEntity.AP152 : ShellEntity.HE152; }
    @Override public boolean loadedUp() { return reload <= 0 && loaded > 0; }
    @Override public boolean anchored() { return fort > 0.02; }

    /** Real seconds until the next barrel is ready: behind the shutters the loader works faster. */
    public double untilLoaded() { return fort > 0.98 ? loadT * LOAD_FORT / LOAD : loadT; }
    /** The other barrel is half a second away; {@link #loadedUp} knows when both are empty. */
    @Override
    public double fired() {
        if (loaded == 2) loadT = LOAD;
        loaded = Math.max(0, loaded - 1);
        return GAP;
    }

    @Override
    public void trigger(int type) {
        if (type == SHUTTERS) { if (fortWanted || st.vel.len() < 1) fortWanted = !fortWanted; return; }
        if (type != ShellEntity.AP152 && type != ShellEntity.HE152) return;
        boolean he152 = type == ShellEntity.HE152;
        if (loaded <= 0 || loaded < 2 && reload > 0.3 || (he152 ? he : ap) <= 0) return;
        if (he152) he--; else ap--;
        ShellEntity.fire(this, type, loaded == 2 ? -BORE : BORE);
        reload = fired();
    }

    /** End of the plasma cutter; it hangs under the guns and moves with them. */
    public V3 nozzle() {
        double y = -0.33, l = 3.95 - 1.45, s = Math.sin(st.gun), c = Math.cos(st.gun);
        return TankModel.onTurret(st, new V3(0, spec().gunY + y * c + l * s, spec().gunZ - l * c + y * s));
    }

    /** Metal, stone and engines alike: everything but bedrock gives way in the end. */
    private void cut(ServerLevel sl) {
        V3 n = nozzle(), d = TankModel.bore(st);
        Vec3 from = new Vec3(n.x, n.y, n.z), dir = new Vec3(d.x, d.y, d.z), to = from.add(dir.scale(REACH));
        V3 b = TankModel.onTurret(st, new V3(0, spec().gunY - 0.33, spec().gunZ - 0.4));
        ShellEntity.Hit wall = ShellEntity.trace(sl, this, new Vec3(b.x, b.y, b.z), from, this);     // the nozzle itself is in a wall
        ShellEntity.Hit h = wall != null ? wall : ShellEntity.trace(sl, this, from, to, this);
        beam = (float) Math.max(0.3, h == null ? REACH : h.at().distanceTo(from));
        if (wall != null) beam = 0.3f;
        if (h == null) { spot = null; dwell = 0; return; }
        Vec3 at = h.at();
        if (tickCount % 2 == 0) {
            sl.sendParticles(Fx.ELECTRIC_SPARK, true, true, at.x, at.y, at.z, 10, 0.15, 0.15, 0.15, 0.7);
            sl.sendParticles(Fx.LAVA, true, true, at.x, at.y, at.z, 2, 0.1, 0.1, 0.1, 0);
            sl.sendParticles(Fx.SMOKE, true, true, at.x, at.y, at.z, 3, 0.2, 0.2, 0.2, 0.05);
        }
        Entity e = h.entity();
        if (e != null) {
            spot = null; dwell = 0;
            if (e instanceof CenturionEntity t) t.damage += 0.008 * (t.fort > 0.9 ? 0.5 : 1);
            else if (e instanceof TankEntity t) t.damage += t instanceof RaskolEntity ? 0.012 : 0.018;     // about three seconds for a T-90M
            else if (e instanceof HeliEntity t) t.damage += 0.05; else if (e instanceof TruckEntity t) t.damage += 0.04; else if (e instanceof RigEntity t) t.damage += 0.035;
            else if (tickCount % 4 == 0) {
                e.invulnerableTime = 0;
                e.hurtServer(sl, sl.damageSources().explosion(this, gunner()), e instanceof MonolithVehicle ? 30 : 16);
                if (e instanceof LivingEntity) e.igniteForSeconds(5);
            }
            return;
        }
        if (!sl.getGameRules().get(GameRules.MOB_GRIEFING)) return;
        BlockPos c = BlockPos.containing(at.add(dir.scale(0.1)));
        if (spot == null || spot.distSqr(c) > 6) dwell = 0;
        spot = c;
        if (++dwell % 3 != 0) return;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        Vec3 mid = at.add(dir.scale(0.7));
        for (int x = -2; x <= 2; x++) for (int y = -2; y <= 2; y++) for (int z = -2; z <= 2; z++) {
            p.set(c.getX() + x, c.getY() + y, c.getZ() + z);
            double r = Vec3.atCenterOf(p).distanceTo(mid);
            var s = sl.getBlockState(p);
            if (r > 1.75 || s.isAir()) continue;
            float hard = s.getDestroySpeed(sl, p);
            if (hard < 0 || hard >= 25 && dwell < 24 || com.monolith.f35b.war.War.safe(sl, p)) continue;                 // bedrock never, obsidian after a while
            com.monolith.f35b.war.Heal.open(); if (sl.getBlockEntity(p) != null) sl.destroyBlock(p, false, this);
            else sl.setBlock(p, r > 1.45 && random.nextInt(12) == 0 && s.isCollisionShapeFullBlock(sl, p) ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3); com.monolith.f35b.war.Heal.shut();
        }
    }

    // ===================================================================== tick
    @Override
    public void tick() {
        if (level() instanceof ServerLevel sl) {
            boolean jam = Jam.on(this);
            Entity who = gunner();
            if (who == null && !rails) fortWanted = fortWanted && fort > 0.5;   // left as it was; led by a script, its shutters and its cutter are the script's
            if (!jam) {
                double was = fort;
                fort = Math.max(0, Math.min(1, fort + (fortWanted ? 0.025 : -0.025)));
                if (was != fort && (was == 0 || was == 1)) sl.playSound(null, getX(), getY(), getZ(), MonolithF35B.SND_RAMP, SoundSource.NEUTRAL, 1f, 0.7f);
                if (was < 1 && fort == 1) sl.playSound(null, getX(), getY(), getZ(), MonolithF35B.SND_TANK_HIT, SoundSource.NEUTRAL, 0.7f, 0.6f);
                if (loaded < 2 && ap + he > loaded) { loadT -= fort > 0.98 ? 0.05 * LOAD / LOAD_FORT : 0.05; if (loadT <= 0) { loaded++; loadT = loaded < 2 ? LOAD : 0; } }
                if (fort > 0.98 && damage > 0) damage = Math.max(0, damage - 0.05 / 60);                 // the crew repairs behind the shutters
            }
            boolean on = !jam && (who instanceof Player || rails) && vis[CUT] > 0.5f && !hot && cell > 0;
            if (on) {
                cell -= 0.05 / BURN;
                if (cell <= 0) { cell = 0; hot = true; }
                cut(sl);
                if (tickCount % 10 == 0) sl.playSound(null, getX(), getY(), getZ(), MonolithF35B.SND_PLASMA, SoundSource.NEUTRAL, 1f, 0.96f + random.nextFloat() * 0.08f);
            } else {
                beam = 0; dwell = 0; spot = null;
                cell = Math.min(1, cell + 0.05 / COOL);
                if (cell > 0.4) hot = false;
            }
            if (who == null && !rails) vis[CUT] = 0;
        }
        super.tick();
    }

    /** Behind the shutters everything that comes in is halved. */
    @Override public double cover() { return 1 + fort; }
}
