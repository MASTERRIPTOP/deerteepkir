package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.TankModel;
import com.monolith.f35b.physics.V3;
import com.monolith.f35b.Fx;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** "Raskol": a 152 mm gun, the Repulsor-T that swats missiles out of the air, and a pulse that stops engines. The back is ordinary steel. */
public class RaskolEntity extends TankEntity {
    /** The same data slots the Bradley uses for its own things. */
    public static final int CHARGES = 32, CHARGE_T = 33, WAVE_CD = 34, EMP_CD = 35, WAVES = 36, PULSES = 37;
    public static final int MAX_152AP = 18, MAX_152HE = 14, MAX_CHARGES = 4;
    /** Not shells: orders that come down the same wire as the trigger. */
    public static final int WAVE = 101, PULSE = 102;
    /** The wave goes where the gun points. */
    @Override protected boolean mayPull(net.minecraft.world.entity.player.Player by, int code) { return code == WAVE ? seats().acts(Seats.GUNNER) == by : super.mayPull(by, code); }
    public static final double CHARGE_TIME = 7, WAVE_TIME = 12, EMP_TIME = 45, WAVE_REACH = 13, EMP_REACH = 48, SHIELD = 7.5;
    public static final int EMP_TICKS = 160;

    public int charges = MAX_CHARGES, waves, pulses;
    public double chargeT, waveCd, empCd;

    public RaskolEntity(EntityType<? extends RaskolEntity> type, Level level) {
        super(type, level);
        shell = ShellEntity.AP152;
    }

    @Override public TankModel.Spec spec() { return TankModel.RASKOL; }
    @Override public int maxAp() { return MAX_152AP; }
    @Override public int maxHe() { return MAX_152HE; }

    // ===================================================================== data
    @Override
    protected void readAdditionalSaveData(ValueInput n) {
        super.readAdditionalSaveData(n);
        charges = n.getIntOr("charges", MAX_CHARGES); empCd = n.getDoubleOr("emp_cd", 0); waveCd = n.getDoubleOr("wave_cd", 0);
    }
    @Override
    protected void addAdditionalSaveData(ValueOutput o) {
        super.addAdditionalSaveData(o);
        o.putInt("charges", charges); o.putDouble("emp_cd", empCd); o.putDouble("wave_cd", waveCd);
    }
    @Override
    public void fillVis() {
        super.fillVis();
        vis[CHARGES] = charges; vis[CHARGE_T] = (float) chargeT; vis[WAVE_CD] = (float) waveCd; vis[EMP_CD] = (float) empCd; vis[WAVES] = waves; vis[PULSES] = pulses;
    }
    @Override
    public void adopt(float[] v, boolean trusted) {
        super.adopt(v, trusted);
        if (trusted) read(v[CHARGES], v[CHARGE_T], v[WAVE_CD], v[EMP_CD], v[WAVES], v[PULSES]);
    }
    @Override
    protected void fromServer() {
        super.fromServer();
        read(synced(CHARGES), synced(CHARGE_T), synced(WAVE_CD), synced(EMP_CD), synced(WAVES), synced(PULSES));
    }
    private void read(float a, float b, float c, float d, float e, float f) {
        charges = Math.round(a); chargeT = b; waveCd = c; empCd = d; waves = Math.round(e); pulses = Math.round(f);
    }

    // =================================================================== weapons
    @Override protected void resupply() { ap = Math.min(maxAp(), ap + 3); he = Math.min(maxHe(), he + 3); }

    @Override protected int shellFor(boolean armour) { return armour ? ShellEntity.AP152 : ShellEntity.HE152; }

    @Override
    public void trigger(int type) {
        if (type == WAVE) { wave(); return; }
        if (type == PULSE) { pulse(); return; }
        if (type != ShellEntity.AP152 && type != ShellEntity.HE152) return;
        boolean he152 = type == ShellEntity.HE152;
        if (reload > 0.3 || (he152 ? he : ap) <= 0) return;
        if (he152) he--; else ap--;
        reload = spec().reload;
        ShellEntity.fire(this, type);
    }

    private Vec3 middle() { return new Vec3(getX(), getY() + 0.6, getZ()); }

    /** Everything loose is thrown away from the tank. Costs one charge of the shield. */
    private void wave() {
        if (waveCd > 0 || charges <= 0 || !(level() instanceof ServerLevel sl)) return;
        charges--; waveCd = WAVE_TIME; waves++;
        Vec3 c = middle();
        for (Entity e : sl.getEntities(this, getBoundingBox().inflate(WAVE_REACH))) {
            Vec3 d = e.position().subtract(c);
            double r = Math.hypot(d.x, d.z), k = 1 - r / (WAVE_REACH + 3);
            if (k <= 0 || e.getVehicle() != null || e instanceof MonolithVehicle) continue;
            if (e instanceof ShellEntity s) { if (s.vehicle() != this && ShellEntity.stoppable(s.kind())) swat(sl, s, s.position()); continue; }
            if (!(e instanceof LivingEntity || e instanceof ItemEntity || e instanceof Projectile)) continue;
            Vec3 out = new Vec3(d.x, 0, d.z).normalize().scale(1.1 + 1.9 * k);
            e.setDeltaMovement(out.x, 0.45 + 0.5 * k, out.z);
            e.hurtMarked = true;                                          // tells a player's client to move
            if (e instanceof LivingEntity) e.hurtServer(sl, sl.damageSources().explosion(this, gunner()), (float) (4 + 10 * k));
        }
    }

    /** Eight seconds without engines and weapons for every vehicle around, friends included. Drains the shield. */
    private void pulse() {
        if (empCd > 0 || !(level() instanceof ServerLevel sl)) return;
        empCd = EMP_TIME; charges = 0; chargeT = 0; pulses++;
        Vec3 c = middle();
        for (Entity e : sl.getEntities(this, getBoundingBox().inflate(EMP_REACH))) {
            if (e.getBoundingBox().distanceToSqr(c) > EMP_REACH * EMP_REACH) continue;
            if (e instanceof ShellEntity s && (s.kind() == ShellEntity.ATGM || s.kind() == ShellEntity.SAM)) { swat(sl, s, s.position()); continue; }
            if (e instanceof MonolithVehicle) Jam.hit(sl, e, e instanceof RaskolEntity ? EMP_TICKS / 2 : EMP_TICKS);
        }
    }

    /** The active shield: catches what flies slowly enough. Solid shot, long-range rockets and warheads from orbit go through. */
    private void shield(ServerLevel sl) {
        Vec3 c = middle();
        for (ShellEntity s : sl.getEntitiesOfClass(ShellEntity.class, getBoundingBox().inflate(34))) {
            if (charges <= 0) return;
            if (s.vehicle() == this || !ShellEntity.stoppable(s.kind()) || !s.isAlive()) continue;
            Vec3 v = s.flight(), to = c.subtract(s.position());
            double t = to.dot(v) / Math.max(1e-6, v.lengthSqr());
            if (t <= 0 || t > 2.2 && to.length() > SHIELD + 3) continue;              // flying away, or still far
            if (s.position().add(v.scale(t)).distanceTo(c) > SHIELD) continue;       // a miss
            charges--;
            Vec3 in = to.scale(-1);
            swat(sl, s, in.length() < 5 ? s.position() : c.add(in.normalize().scale(5.5)));
        }
    }

    private void swat(ServerLevel sl, ShellEntity s, Vec3 at) {
        s.discard();
        sl.sendParticles(Fx.EXPLOSION, true, true, at.x, at.y, at.z, 2, 0.3, 0.3, 0.3, 0);
        sl.sendParticles(Fx.ELECTRIC_SPARK, true, true, at.x, at.y, at.z, 60, 0.5, 0.5, 0.5, 0.9);
        sl.sendParticles(Fx.SMOKE, true, true, at.x, at.y, at.z, 20, 0.5, 0.5, 0.5, 0.05);
        Vec3 c = middle();
        for (int i = 1; i < 14; i++) {                                    // the beam
            Vec3 p = c.add(0, 0.7, 0).lerp(at, i / 14.0);
            sl.sendParticles(Fx.END_ROD, true, true, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0);
        }
        sl.playSound(null, at.x, at.y, at.z, MonolithF35B.SND_REPULSE, net.minecraft.sounds.SoundSource.NEUTRAL, 1f, 1.5f);
    }

    @Override
    public void tick() {
        if (level() instanceof ServerLevel sl) {
            waveCd = Math.max(0, waveCd - 0.05);
            empCd = Math.max(0, empCd - 0.05);
            if (charges < MAX_CHARGES) { if ((chargeT += 0.05) >= CHARGE_TIME) { chargeT = 0; charges++; } } else chargeT = 0;
            if (isVehicle() && !Jam.on(this)) shield(sl);
        }
        super.tick();
    }

    /** Emitter ring on the roof, for effects. */
    public V3 mast() { return TankModel.onTurret(st, new V3(0, 2.75, 1.10)); }
}
