package com.monolith.f35b.tech;

import com.monolith.f35b.block.Army;
import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.entity.DroneEntity;
import com.monolith.f35b.entity.HeliEntity;
import com.monolith.f35b.entity.RigEntity;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.os.OsServer;
import com.monolith.f35b.war.War;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * The air picture of a command post. A radar station of the base and the air-defence launchers joined to a system unit see what flies:
 * aircraft, helicopters, drones, the big missiles, a man under a canopy. The unit knows whose side it is on, so every mark is ours, theirs or nobody's;
 * a foe inside the ring sets the joined sirens off.
 */
public final class Radar {
    /** How far a station of the base sees, and a launcher with its own short radar. */
    public static final int RANGE = 640, NEAR = 320;
    public static final int JET = 0, HELI = 1, DRONE = 2, MISSILE = 3, MAN = 4;
    public static final int UNKNOWN = 0, FRIEND = 1, FOE = 2;

    private Radar() { }

    /** The station: a mast with a turning aerial. By itself it does nothing; a cable joins it to a system unit. */
    public static class Tower extends Army.Turned implements EntityBlock {
        public Tower(Properties p, VoxelShape[] s) { super(p, s); }
        @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new Dish(p, s); }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult h) { if (who instanceof ServerPlayer q) q.displayClientMessage(Component.translatable("hud.monolith_f35b.radar_needs"), true); return InteractionResult.SUCCESS; }
    }
    /** There for the turning aerial to be drawn. */
    public static class Dish extends BlockEntity { public Dish(BlockPos p, BlockState s) { super(Tech.DISH, p, s); } }

    /** Where the radars of a unit stand and how far each sees: x, y, z, range. */
    private static List<double[]> eyes(ServerLevel l, Unit.Box b) {
        List<double[]> eyes = new ArrayList<>();
        for (Unit.Link k : b.links) {
            if (!k.kind().equals(Unit.RADAR) && !k.kind().equals(Unit.RIG)) continue;
            Vec3 at = b.where(l, k); if (at == null) continue;
            double range = RANGE;
            if (k.kind().equals(Unit.RIG)) { Entity e; try { e = l.getEntity(UUID.fromString(k.uuid())); } catch (IllegalArgumentException x) { continue; } if (!(e instanceof RigEntity r)) continue; range = r.spec.far ? RigEntity.FAR_RANGE : NEAR; }
            eyes.add(new double[]{at.x, at.y, at.z, range});
        }
        // the small radar on three legs needs no cable
        for (com.monolith.f35b.entity.AirPostEntity e : l.getEntitiesOfClass(com.monolith.f35b.entity.AirPostEntity.class, new net.minecraft.world.phys.AABB(b.getBlockPos()).inflate(96), e -> e.radar() && e.mode() != 0 && b.ownerId() != null && e.ours("p:" + b.ownerId()))) eyes.add(new double[]{e.getX(), e.getY() + 2, e.getZ(), com.monolith.f35b.entity.AirPostEntity.HEARS});
        return eyes;
    }
    static int kind(Entity e) { return e instanceof HeliEntity ? HELI : e instanceof DroneEntity ? DRONE : e instanceof ShellEntity ? MISSILE : e instanceof Player ? MAN : JET; }
    /** Something of ours that is in the air now. The game's own creatures are not for the radar. */
    private static boolean flies(ServerLevel l, Entity e) {
        if (!e.isAlive() || e.isSpectator() || e.getVehicle() != null) return false;
        if (e instanceof ShellEntity s) { int k = s.kind(); return k == ShellEntity.GMLRS || k == ShellEntity.ATACMS || k == ShellEntity.WARHEAD || k == ShellEntity.MOSKIT || k == ShellEntity.CRUISE; }
        if (e instanceof DroneEntity d) { if (!d.flying()) return false; }
        else if (!(e instanceof AircraftEntity || e instanceof HeliEntity || e instanceof Player p && !p.onGround() && !p.isCreative())) return false;
        return e.getY() - l.getHeight(Heightmap.Types.MOTION_BLOCKING, e.getBlockX(), e.getBlockZ()) > 3.5;
    }
    /** How well it throws the beam back: a helicopter built to hide is seen at a fraction of the distance. */
    private static double echo(Entity e) { return e instanceof HeliEntity h ? Math.min(1, h.echo()) : e instanceof DroneEntity ? 0.6 : e instanceof Player ? 0.25 : 1; }

    /** Everything in the air that the radars of this unit see, the nearest to the unit first. */
    static List<Entity> seen(ServerLevel l, Unit.Box b) {
        List<double[]> eyes = eyes(l, b); List<Entity> out = new ArrayList<>();
        if (eyes.isEmpty()) return out;
        for (Entity e : l.getAllEntities()) {
            if (!flies(l, e)) continue;
            double k = echo(e);
            for (double[] eye : eyes) { double dx = e.getX() - eye[0], dy = e.getY() - eye[1], dz = e.getZ() - eye[2], r = eye[3] * k; if (dx * dx + dy * dy + dz * dz <= r * r) { out.add(e); break; } }
        }
        Vec3 c = b.getBlockPos().getCenter();
        out.sort(Comparator.comparingDouble(e -> e.distanceToSqr(c)));
        return out;
    }
    /** Whose it is, as the owner of the unit sees it. */
    static int iff(Unit.Box b, Entity e) {
        UUID mine = b.ownerId(); if (mine == null) return UNKNOWN;
        Entity who = e instanceof Player ? e : e instanceof DroneEntity d ? d.owner() : e instanceof ShellEntity s ? s.vehicle() != null ? s.vehicle().getControllingPassenger() : null : e.getControllingPassenger() != null ? e.getControllingPassenger() : e.getFirstPassenger();
        if (!(who instanceof Player p)) return UNKNOWN;
        return War.friends(mine, p.getUUID()) ? FRIEND : FOE;
    }
    /** A foe within the ring of the unit. */
    static boolean threat(ServerLevel l, Unit.Box b) {
        Vec3 c = b.getBlockPos().getCenter();
        for (Entity e : seen(l, b)) { if (e.distanceToSqr(c) > (double) b.ring * b.ring) break; if (iff(b, e) == FOE) return true; }
        return false;
    }

    /** When each man last asked for the picture: nobody gets it oftener than the best processor draws it. */
    private static final java.util.Map<UUID, Long> ASKED = new java.util.HashMap<>();
    static void hear(ServerPlayer p, String op, CompoundTag t) {
        if (!(p.level() instanceof ServerLevel l) || !op.equals("poll")) return;
        long now = l.getGameTime(); Long last = ASKED.put(p.getUUID(), now);
        if (last != null && now >= last && now - last < 4) { ASKED.put(p.getUUID(), last); return; }
        if (ASKED.size() > 400) ASKED.clear();
        Unit.Box b = Unit.of(p, t);
        CompoundTag o = new CompoundTag();
        if (b == null || !b.whole()) { o.putBoolean("none", true); o.putBoolean("unit", b != null); OsServer.tell(p, "tech.radar", o); return; }
        List<Entity> all = seen(l, b); int most = Unit.TRACKS[b.part[Tech.RAM]], n = Math.min(most, all.size());
        int[] id = new int[n], kind = new int[n]; int[] at = new int[n * 3];
        BlockPos c = b.getBlockPos();
        for (int i = 0; i < n; i++) {
            Entity e = all.get(i);
            id[i] = e.getId(); kind[i] = kind(e) | iff(b, e) << 4;
            at[i * 3] = (int) Math.round((e.getX() - c.getX()) * 4); at[i * 3 + 1] = (int) Math.round(e.getY()); at[i * 3 + 2] = (int) Math.round((e.getZ() - c.getZ()) * 4);
        }
        int eyes = eyes(l, b).size();
        o.putLong("pos", c.asLong()); o.putIntArray("id", id); o.putIntArray("kind", kind); o.putIntArray("at", at); o.putInt("more", all.size() - n); o.putInt("eyes", eyes);
        o.putInt("refresh", Unit.REFRESH[b.part[Tech.CPU]]); o.putInt("trail", Unit.TRAIL[b.part[Tech.SSD]]); o.putInt("ring", b.ring); o.putBoolean("auto", b.auto); o.putBoolean("wailing", b.wailing); o.putBoolean("hand", b.byHand); o.putInt("sirens", b.count(Unit.SIREN));
        OsServer.tell(p, "tech.radar", o);
    }
}
