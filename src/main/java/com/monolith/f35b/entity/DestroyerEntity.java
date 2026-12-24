package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.TankModel;
import com.monolith.f35b.physics.V3;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** Tank destroyers: Jagdtiger (no turret, a wall in front), FV4005 (183 mm in a tin box), Sprut-SDM1 (light, swims, fires missiles through the barrel). */
public class DestroyerEntity extends TankEntity implements Guide {
    /** Data slots shared with the Bradley's launcher. */
    public static final int ROCKETS = 33, FLYING = 37;
    private static final int[] JAGD = {ShellEntity.AP128, ShellEntity.HE}, FV = {ShellEntity.HESH}, SPRUT = {ShellEntity.AP, ShellEntity.HE, ShellEntity.ATGM};
    public static final int MAX_ROCKETS = 5;

    public int rockets = MAX_ROCKETS;
    public boolean flying;
    private ShellEntity missile;

    public DestroyerEntity(EntityType<? extends DestroyerEntity> type, Level level) {
        super(type, level);
        shell = kinds()[0];
    }

    public int maxRockets() { return MAX_ROCKETS; }
    @Override public int crew() { return sprut() ? 3 : 4; }
    public boolean jagd() { return getType() == MonolithF35B.JAGDTIGER; }
    public boolean fv() { return getType() == MonolithF35B.FV4005; }
    public boolean sprut() { return getType() == MonolithF35B.SPRUT; }

    @Override public TankModel.Spec spec() { return fv() ? TankModel.FV4005 : sprut() ? TankModel.SPRUT : TankModel.JAGDTIGER; }
    @Override public int maxAp() { return fv() ? 12 : sprut() ? 22 : 24; }
    @Override public int maxHe() { return fv() ? 0 : sprut() ? 13 : 14; }
    @Override public boolean floats() { return sprut(); }

    /** What this gun fires, in the order the selector goes through. */
    public int[] kinds() { return fv() ? FV : sprut() ? SPRUT : JAGD; }
    public int ammo(int kind) { return kind == ShellEntity.ATGM ? flying ? 0 : rockets : kind == ShellEntity.HE ? he : ap; }

    // ===================================================================== data
    @Override
    protected void readAdditionalSaveData(ValueInput n) { super.readAdditionalSaveData(n); rockets = n.getIntOr("rockets", maxRockets()); }
    @Override
    protected void addAdditionalSaveData(ValueOutput o) { super.addAdditionalSaveData(o); o.putInt("rockets", rockets); }
    @Override
    public void fillVis() { super.fillVis(); vis[ROCKETS] = rockets; vis[FLYING] = flying ? 1 : 0; }
    @Override
    public void adopt(float[] v, boolean trusted) {
        super.adopt(v, trusted);
        if (trusted) { rockets = Math.round(v[ROCKETS]); flying = v[FLYING] > 0.5f; }
    }
    @Override
    protected void fromServer() { super.fromServer(); rockets = Math.round(synced(ROCKETS)); flying = synced(FLYING) > 0.5f; }

    // =================================================================== weapons
    @Override protected boolean wantsAmmo() { return super.wantsAmmo() || sprut() && rockets < maxRockets(); }
    @Override protected void resupply() { super.resupply(); rockets = Math.min(maxRockets(), rockets + 2); }

    @Override
    public void trigger(int type) {
        boolean mine = false;
        for (int k : kinds()) mine |= k == type;
        if (!mine || reload > 0.3 || ammo(type) <= 0 || !(level() instanceof ServerLevel sl)) return;
        reload = spec().reload * quick();
        if (type == ShellEntity.ATGM) {
            rockets--;
            missile = ShellEntity.launch(sl, this, TankModel.muzzle(st), TankModel.bore(st), type, V3.ZERO);
            flying = true;
            return;
        }
        if (type == ShellEntity.HE) he--; else ap--;
        ShellEntity.fire(this, type);
    }

    @Override public V3 sightOrigin() { return eyeAt(); }
    @Override public V3 sightDir() {
        LivingEntity g = gunner();
        if (g == null) return TankModel.bore(st);
        Vec3 v = g.getViewVector(1f);
        return new V3(v.x, v.y, v.z).norm();
    }
    @Override public boolean guiding() { return gunner() != null; }

    @Override
    public void tick() {
        if (!level().isClientSide()) { if (missile != null && !missile.isAlive()) missile = null; flying = missile != null; }
        super.tick();
    }

    /** Where the diesel breathes out, metres above the ground / right / behind. */
    public V3 exhaust() { return jagd() ? new V3(random.nextBoolean() ? 0.42 : -0.42, 1.95, 3.85) : fv() ? new V3(random.nextBoolean() ? 1.5 : -1.5, 1.45, 2.7) : new V3(1.45, 1.55, 1.9); }
}
