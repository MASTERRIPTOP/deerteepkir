package com.monolith.f35b.entity;

import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Rockets on their way. A round climbs out of sight as an entity, spends its flight here as a line in a list, so it
 * does not matter whether the chunks in between exist, and comes back as an entity above the target.
 */
public final class Strikes {
    private static final class Strike {
        ServerLevel level; Entity vehicle, gunner; double x, z, dx, dz; int kind, ticks, stage; double y; String body = "";
    }

    private static final List<Strike> LIST = new ArrayList<>();
    private static final int WARN = 60, FALL = 22;

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(s -> { tick(); for (ServerLevel l : s.getAllLevels()) LashEntity.carry(l); });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> LIST.clear());
    }

    public static void schedule(ServerLevel l, Entity vehicle, double x, double z, int kind, double seconds) { schedule(l, vehicle, vehicle.getControllingPassenger(), x, z, kind, seconds, ""); }
    /** @param body what comes down is seen as this missile, see ShellEntity.BODIES */
    public static void schedule(ServerLevel l, Entity vehicle, Entity gunner, double x, double z, int kind, double seconds, String body) {
        Strike s = new Strike();
        s.level = l; s.vehicle = vehicle; s.gunner = gunner; s.body = body;
        s.x = x; s.z = z; s.kind = kind;
        double dx = vehicle.getX() - x, dz = vehicle.getZ() - z, d = Math.max(1, Math.hypot(dx, dz));
        s.dx = dx / d; s.dz = dz / d;
        s.ticks = Math.max(FALL + 2, (int) (seconds * 20) - FALL);
        LIST.add(s);
        ticket(l, x, z);
    }

    /** A howitzer shell on its high arc. A guided one looks for a vehicle near the point in the last second. */
    public static void howitzer(ServerLevel l, Entity vehicle, double x, double z, boolean guided, double seconds) {
        schedule(l, vehicle, x, z, guided ? 11 : 10, seconds);
        if (!guided) { Strike s = LIST.get(LIST.size() - 1); s.x += l.random.nextGaussian() * 1.6; s.z += l.random.nextGaussian() * 1.6; }
    }

    /** A bomb of a mortar, straight down out of the sky: 12 light, 13 heavy, 14 smoke. */
    public static void mortar(ServerLevel l, Entity vehicle, double x, double z, int kind, double seconds) { schedule(l, vehicle, x, z, 12 + kind, seconds); }

    /** Six warheads one after another, each of them six glowing blocks: thirty-six strikes in under three seconds. */
    public static void oreshnik(ServerLevel l, Entity vehicle, double x, double z, double seconds) {
        double dx = vehicle.getX() - x, dz = vehicle.getZ() - z, d = Math.max(1, Math.hypot(dx, dz));
        for (int g = 0; g < 6; g++) {
            double a = g * Math.PI * 2 / 5 + 0.6, far = g == 0 ? 0 : 12 + l.random.nextDouble() * 6, gx = x + Math.cos(a) * far, gz = z + Math.sin(a) * far;
            for (int i = 0; i < 6; i++) {
                Strike s = new Strike();
                double b = i * Math.PI / 3 + g, r = i == 0 ? 0 : 4 + l.random.nextDouble() * 2.5;
                s.level = l; s.vehicle = vehicle; s.gunner = vehicle.getControllingPassenger(); s.kind = 2;
                s.x = gx + Math.cos(b) * r; s.z = gz + Math.sin(b) * r; s.dx = dx / d; s.dz = dz / d; s.y = i == 0 ? 1 : 0;
                s.ticks = Math.max(18, (int) (seconds * 20) - 16) + g * 9 + i / 2;
                LIST.add(s);
            }
        }
        ticket(l, x, z);
    }

    /** The designator of the Ark: a mark burns for six seconds, then the rod comes down where it was. */
    public static void nemesis(ServerLevel l, Entity by, Vec3 at) {
        Strike s = new Strike();
        s.level = l; s.vehicle = by; s.gunner = by; s.x = at.x; s.y = at.y; s.z = at.z; s.stage = 7; s.ticks = ROD_TICKS;
        LIST.add(s);
        ticket(l, at.x, at.z);
        tell(l, at, 8);
        l.playSound(null, at.x, at.y + 4, at.z, com.monolith.f35b.MonolithF35B.SND_SIREN, net.minecraft.sounds.SoundSource.BLOCKS, 1f, 1f);
    }
    public static final int ROD_TICKS = 120;
    private static void tell(ServerLevel l, Vec3 at, int kind) { double far = kind == 1 || kind == 9 ? 3000 : 1200; for (var p : l.players()) if (p.distanceToSqr(at) < far * far) ServerPlayNetworking.send(p, new ModNetwork.Blast(at.x, at.y, at.z, kind)); }

    /** Eight tonnes of tungsten at Mach ten: a bowl, a shaft that opens every bunker under it, and nothing alive for forty blocks. */
    private static void rod(ServerLevel l, Vec3 mark, Entity by) {
        // through roofs and floors, however many, until there is solid ground under it
        BlockPos.MutableBlockPos q0 = new BlockPos.MutableBlockPos();
        int solid = 0, down = 0;
        for (; down < 60 && solid < 3; down++) {
            var s = l.getBlockState(q0.set(BlockPos.containing(mark.x, mark.y - 0.5 - down, mark.z)));
            if (s.getDestroySpeed(l, q0) < 0 && !s.isAir()) break;
            solid = s.getCollisionShape(l, q0).isEmpty() ? 0 : solid + 1;
        }
        Vec3 at = down >= 60 ? mark : new Vec3(mark.x, mark.y - Math.max(0, down - 3), mark.z);
        tell(l, at, 9);
        Blow.burst(l, by, by, at.x, at.y + 1, at.z, 16f, Level.ExplosionInteraction.TNT);
        crater(l, at, 17, by);
        for (double y = at.y + 8; y < mark.y + 4; y += 7) crater(l, new Vec3(at.x, y, at.z), 14, by);      // the whole height of the building goes with it
        if (l.getGameRules().get(GameRules.MOB_GRIEFING)) {
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            for (int y = 0; y < 46; y++) for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
                double q = Math.hypot(x, z) + l.random.nextDouble() * 0.7;
                if (q > 4.2 - y * 0.03) continue;
                p.set((int) Math.floor(at.x) + x, (int) Math.floor(at.y) - y, (int) Math.floor(at.z) + z);
                var s = l.getBlockState(p);
                if (s.isAir() || s.getDestroySpeed(l, p) < 0 || com.monolith.f35b.war.War.safe(l, p)) continue;                               // even obsidian; only bedrock stays
                l.setBlock(p, q > 3.4 && l.random.nextInt(6) == 0 ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
            }
        }
        for (int i = 0; i < 10; i++) {
            Strike s = new Strike();
            double a = i * Math.PI / 5;
            s.level = l; s.vehicle = by; s.gunner = by; s.stage = 1; s.ticks = 2 + i % 5; s.x = at.x + Math.cos(a) * 14; s.z = at.z + Math.sin(a) * 14; s.y = at.y + 1;
            LIST.add(s);
        }
        double reach = 42;
        for (Entity e : l.getEntities((Entity) null, new net.minecraft.world.phys.AABB(at, at).inflate(reach))) {
            double k = 4.5 * (1 - Math.sqrt(e.distanceToSqr(at)) / reach);
            if (k <= 0) continue;
            if (e instanceof TankEntity t) t.damage += k / (t.spec().blast * t.cover()); else if (e instanceof TruckEntity t) t.damage += k * 1.3;
            else if (e instanceof HeliEntity t) t.damage += k * 1.3; else if (e instanceof AircraftEntity t) t.st.damage += k * 1.3; else if (e instanceof RigEntity t) t.damage += k;
            else if (e.getVehicle() == null) { e.invulnerableTime = 0; e.hurtServer(l, l.damageSources().explosion(by, by), (float) (k * 60)); }
        }
    }

    /** A white wall for twenty seconds. */
    private static void smoke(ServerLevel l, Vec3 at) {
        Smoke.put(l, at.add(0, 2, 0), 7, 400);
        l.playSound(null, at.x, at.y, at.z, net.minecraft.sounds.SoundEvents.FIREWORK_ROCKET_BLAST, net.minecraft.sounds.SoundSource.BLOCKS, 1.5f, 0.6f);
        for (int i = 0; i < 10; i++) { Strike s = new Strike(); s.level = l; s.stage = 9; s.ticks = 1 + i * 38; s.x = at.x; s.y = at.y; s.z = at.z; LIST.add(s); }
    }

    /** Loads the impact area for fifteen seconds; the ticket runs out by itself. */
    public static void ticket(ServerLevel l, double x, double z) {
        l.getChunkSource().addTicketWithRadius(TicketType.PORTAL, new ChunkPos(BlockPos.containing(x, 0, z)), 5);
    }

    /** A narrow strip that keeps ticking under something small that flies out of the country where things happen. */
    public static void ticket(ServerLevel l, double x, double z, int radius) {
        l.getChunkSource().addTicketWithRadius(TicketType.PORTAL, new ChunkPos(BlockPos.containing(x, 0, z)), radius);
    }

    /** So many come out of the clouds in one tick; twenty launchers at once would otherwise drop them all together. */
    private static final int DOWN = 5;
    private static void tick() { if (LIST.isEmpty()) return; com.monolith.f35b.war.Heal.open(); try { fall(); } finally { com.monolith.f35b.war.Heal.shut(); } }
    private static void fall() {
        int down = 0;
        for (int i = LIST.size() - 1; i >= 0; i--) {
            Strike s = LIST.get(i);
            if (--s.ticks == WARN) ticket(s.level, s.x, s.z);
            if (s.stage == 7 && s.ticks == 15)                             // seen for a moment, a scratch of light from the zenith
                ShellEntity.fall(s.level, s.vehicle, s.gunner, new V3(s.x, s.y + 300, s.z), new V3(0, -1, 0), ShellEntity.WARHEAD);
            if (s.ticks > 0) continue;
            if (s.stage == 0 && ++down > DOWN) { s.ticks = 1; continue; }
            LIST.remove(i);
            if (s.stage == 9) { s.level.sendParticles(com.monolith.f35b.Fx.CAMPFIRE_COSY_SMOKE, true, true, s.x, s.y + 1.6, s.z, 90, 3.2, 1.6, 3.2, 0.012); continue; }
            if (s.stage == 7) { rod(s.level, new Vec3(s.x, s.y, s.z), s.gunner); continue; }
            if (s.stage == 0) {                                          // out of the clouds, steeply, from the launcher's side
                int gx = (int) Math.floor(s.x), gz = (int) Math.floor(s.z);
                s.level.getChunk(gx >> 4, gz >> 4);
                if (s.kind >= 12) {
                    double y = s.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx, gz); V3 to = new V3(s.x, y, s.z), from = new V3(s.x + s.dx * 26, y + 120, s.z + s.dz * 26);
                    s.level.playSound(null, s.x, y + 8, s.z, com.monolith.f35b.MonolithF35B.SND_INCOMING, net.minecraft.sounds.SoundSource.BLOCKS, 0.45f, s.kind == 13 ? 1.35f : 1.8f);
                    if (s.kind == 14) smoke(s.level, new Vec3(s.x, y, s.z)); else ShellEntity.fall(s.level, s.vehicle, s.gunner, from, to.sub(from), s.kind == 13 ? ShellEntity.HE152 : ShellEntity.HE);
                    continue;
                }
                if (s.kind >= 10) {
                    double y = s.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx, gz), best = 22;
                    Vec3 at = new Vec3(s.x, y, s.z);
                    if (s.kind == 11) for (Entity e : s.level.getEntities(s.vehicle, new net.minecraft.world.phys.AABB(at, at).inflate(22))) {
                        double d = e.position().distanceTo(new Vec3(s.x, y, s.z));
                        if (Sides.armour(e) && d < best) { best = d; at = e.position().add(e.getDeltaMovement().scale(14)).add(0, e.getBbHeight() * 0.5, 0); }
                    }
                    V3 from = new V3(at.x + s.dx * 55, at.y + 150, at.z + s.dz * 55);
                    s.level.playSound(null, at.x, at.y + 15, at.z, com.monolith.f35b.MonolithF35B.SND_INCOMING, net.minecraft.sounds.SoundSource.BLOCKS, 0.8f, 1.5f);
                    ShellEntity.fall(s.level, s.vehicle, s.gunner, from, new V3(at.x, at.y, at.z).sub(from), ShellEntity.HE152);
                    continue;
                }
                boolean orb = s.kind == 2;
                double y = s.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gx, gz), h = orb ? 310 : 185, back = orb ? 34 : 26;
                V3 from = new V3(s.x + s.dx * back, y + h, s.z + s.dz * back), dir = new V3(s.x, y, s.z).sub(from);
                if (!orb || s.y > 0) s.level.playSound(null, s.x, y + 20, s.z, com.monolith.f35b.MonolithF35B.SND_INCOMING, net.minecraft.sounds.SoundSource.BLOCKS, 1f, orb ? 1.5f : s.kind == 1 ? 0.75f : 1f);
                ShellEntity f = ShellEntity.fall(s.level, s.vehicle, s.gunner, from, dir, orb ? ShellEntity.WARHEAD : s.kind == 1 ? ShellEntity.ATACMS : ShellEntity.GMLRS); if (!s.body.isEmpty()) f.from(s.body);
            } else if (s.stage == 2) {
                Blow.burst(s.level, s.vehicle, s.gunner, s.x, s.y, s.z, 5f, Level.ExplosionInteraction.TNT);
            } else {                                                     // the ring of secondary explosions of a heavy warhead
                Blow.burst(s.level, s.vehicle, s.gunner, s.x, s.y, s.z, 6.5f, Level.ExplosionInteraction.TNT);
            }
        }
    }

    /** Delayed fuse: the heavy warhead goes through a roof (up to three blocks) and bursts on the floor of the room under it. */
    private static Vec3 pierce(ServerLevel l, Vec3 at, int layers, int reach) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int solid = 0; boolean room = false; double y = at.y;
        for (int d = 0; d <= reach; d++) {
            var s = l.getBlockState(p.set(BlockPos.containing(at.x, at.y + 0.5 - d, at.z)));
            if (s.getCollisionShape(l, p).isEmpty()) { if (solid > 0) { room = true; y = p.getY(); } }
            else if (room || ++solid > layers || s.getBlock().getExplosionResistance() >= 1000) break;
        }
        return new Vec3(at.x, room || layers <= 3 ? y : at.y - 7, at.z);                 // no cellar found: it still goes off deep under ground
    }

    /** Seven tonnes of fuel-air explosive: a shallow bowl, but the fire and the pressure reach fifty blocks and go round corners. */
    private static void father(ServerLevel l, Vec3 at, Entity vehicle, Entity gunner) {
        tell(l, at, 1); tell(l, at, 2);
        Blow.burst(l, vehicle, gunner, at.x, at.y + 1.5, at.z, 14f, Level.ExplosionInteraction.TNT);
        crater(l, at, 9, vehicle);
        for (int ring = 1; ring <= 3; ring++) for (int i = 0; i < ring * 6; i++) {
            Strike s = new Strike();
            double a = i * Math.PI / (ring * 3) + ring, r = ring * 10 + l.random.nextDouble() * 4;
            s.level = l; s.vehicle = vehicle; s.gunner = gunner; s.stage = 2; s.ticks = ring * 3 + l.random.nextInt(3); s.x = at.x + Math.cos(a) * r; s.z = at.z + Math.sin(a) * r; s.y = at.y + 2;
            LIST.add(s);
        }
        double reach = 52;
        LunEntity.blast(l, at, reach, 0.5); ShipEntity.blast(l, at, reach, 0.5);
        for (Entity e : l.getEntities((Entity) null, new net.minecraft.world.phys.AABB(at, at).inflate(reach))) {
            double k = 3.2 * (1 - Math.sqrt(e.distanceToSqr(at)) / reach);
            if (k <= 0) continue;
            if (e instanceof PickupEntity t) t.blast(k); else if (e instanceof TankEntity t) t.damage += k * 0.8 / (t.spec().blast * t.cover()); else if (e instanceof TruckEntity t) t.damage += k * 1.3;
            else if (e instanceof HeliEntity t) t.damage += k * 1.3; else if (e instanceof AircraftEntity t) t.st.damage += k; else if (e instanceof RigEntity t) t.damage += k;
            else if (e.getVehicle() == null) { e.hurtServer(l, Blow.shell(l, vehicle, gunner), (float) (k * 55)); e.igniteForSeconds(8); }
        }
    }

    public static void blast(ServerLevel l, Vec3 hit, int kind, Entity vehicle, Entity gunner) { com.monolith.f35b.war.Heal.open(); try { blown(l, hit, kind, vehicle, gunner); } finally { com.monolith.f35b.war.Heal.shut(); } }
    private static void blown(ServerLevel l, Vec3 hit, int kind, Entity vehicle, Entity gunner) {
        if (kind == 6) { father(l, hit, vehicle, gunner); return; }
        boolean deep = kind == 5, light = kind == 4, heavy = kind == 1 || deep;
        Vec3 at = heavy ? pierce(l, hit, deep ? 14 : 3, deep ? 40 : 16) : hit;
        for (var p : l.players()) if (p.distanceToSqr(at) < (heavy ? 3000. * 3000 : 1100 * 1100)) ServerPlayNetworking.send(p, new ModNetwork.Blast(at.x, deep ? Math.max(at.y, hit.y) : at.y, at.z, deep ? 1 : kind));
        if (kind == 3) Blow.burst(l, vehicle, gunner, at.x, at.y + 1.2, at.z, 5f, Level.ExplosionInteraction.TNT);   // fire and pressure; the ground burns in BlastClient
        else Blow.burst(l, vehicle, gunner, at.x, at.y + 0.6, at.z, deep ? 16f : light ? 4.5f : heavy ? 13f : kind == 2 ? 7f : 6.5f, Level.ExplosionInteraction.TNT);
        if (heavy) for (int i = 0; i < 8; i++) {
            Strike s = new Strike();
            double a = i * Math.PI / 4;
            s.level = l; s.vehicle = vehicle; s.gunner = gunner; s.stage = 1; s.ticks = 2 + i % 4;
            s.x = at.x + Math.cos(a) * 9; s.z = at.z + Math.sin(a) * 9; s.y = at.y + 1;
            LIST.add(s);
        }
        crater(l, at, deep ? 14 : light ? 3.4 : heavy ? 12 : kind == 3 ? 3.6 : kind == 2 ? 6.2 : 4.6, vehicle);
        double reach = deep ? 32 : light ? 8 : heavy ? 28 : kind == 3 ? 12 : kind == 2 ? 15 : 9;
        LunEntity.blast(l, at, reach, heavy ? 0.45 : kind == 3 ? 0.08 : 0.20); ShipEntity.blast(l, at, reach, heavy ? 0.30 : kind == 3 ? 0.06 : 0.13);
        for (Entity e : l.getEntities((Entity) null, new net.minecraft.world.phys.AABB(at, at).inflate(reach))) {
            double k = (kind == 3 ? 0.9 : light ? 1.5 : 2.3) * (1 - Math.sqrt(e.distanceToSqr(at)) / reach);
            if (k <= 0) continue;
            if (e instanceof PickupEntity t) t.blast(k); else if (e instanceof TankEntity t) t.damage += k / (t.spec().blast * t.cover()); else if (e instanceof TruckEntity t) t.damage += k * 1.3;
            else if (e instanceof HeliEntity t) t.damage += k * 1.3; else if (e instanceof AircraftEntity t) t.st.damage += k * 1.3; else if (e instanceof RigEntity t) t.damage += k * (t.spec.kin == com.monolith.f35b.physics.Rig.TOS ? 0.8 : 1.2);
            else if (e.getVehicle() == null) e.hurtServer(l, Blow.shell(l, vehicle, gunner), (float) (k * (heavy ? 70 : kind == 3 ? 60 : 34)));
            if (kind == 3 && e.getVehicle() == null && k > 0.1) e.igniteForSeconds(6);
        }
    }

    /**
     * A 40 mm grenade: splinters for men and thin skins, nothing a tank would notice, and no holes in the ground.
     * The jumping one bursts over the heads of those behind cover, the thermobaric one burns, the smoke one hides.
     */
    /** Where the last one went off and how many it reached: for whoever wants to know afterwards. */
    public static String lastGrenade = "";
    /** The server's tick at which the last one went off. */
    public static int lastGrenadeTick;
    /** Under the wheels or the tracks of a machine: a blunt blow and no blast, by the will of whoever drives. */
    private static final net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> RUN_OVER = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE, com.monolith.f35b.MonolithF35B.id("run_over"));
    public static net.minecraft.world.damagesource.DamageSource wheels(ServerLevel l, Entity machine, Entity driver) { return new net.minecraft.world.damagesource.DamageSource(l.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getOrThrow(RUN_OVER), machine, driver); }

    public static void grenade(ServerLevel l, Vec3 at, int kind, Entity gunner) { grenade(l, at, kind, gunner, null); }
    /** @param charge the thing that goes off when it is not a round in flight: the blow is then its doing, by the gunner's will, and not a blow of the gunner's own hand */
    public static void grenade(ServerLevel l, Vec3 at, int kind, Entity gunner, Entity charge) {
        int reached = 0;
        lastGrenade = String.format(java.util.Locale.ROOT, "%.1f %.1f %.1f kind %d", at.x, at.y, at.z, kind); lastGrenadeTick = l.getServer().getTickCount();
        for (var p : l.players()) if (p.distanceToSqr(at) < 320 * 320) ServerPlayNetworking.send(p, new ModNetwork.Blast(at.x, at.y, at.z, 9 + kind));
        if (kind == GrenadeEntity.SMOKE) { Smoke.put(l, at.add(0, 1.6, 0), 6.5, 20 * 28); return; }
        boolean thermo = kind == GrenadeEntity.THERMO, jump = kind == GrenadeEntity.JUMP;
        if (charge == null) l.explode(gunner, at.x, at.y + 0.2, at.z, thermo ? 2.7f : 1.8f, thermo, Level.ExplosionInteraction.NONE);
        else l.explode(charge, l.damageSources().explosion(charge, gunner), null, at.x, at.y + 0.2, at.z, thermo ? 2.7f : 1.8f, thermo, Level.ExplosionInteraction.NONE);
        double reach = thermo ? 6 : jump ? 9.5 : 7.5;
        var src = l.damageSources().explosion(null, gunner);
        for (Entity e : l.getEntities((Entity) null, new net.minecraft.world.phys.AABB(at, at).inflate(reach))) {
            double k = 1 - Math.sqrt(e.distanceToSqr(at)) / reach;
            if (k <= 0) continue;
            if (e instanceof PickupEntity t) t.blast(k * (thermo ? 0.55 : 0.35)); else if (e instanceof TankEntity t) t.damage += k * 0.04 / (t.spec().blast * t.cover()); else if (e instanceof TruckEntity t) t.damage += k * 0.30;
            else if (e instanceof HeliEntity t) t.damage += k * 0.45; else if (e instanceof AircraftEntity t) t.st.damage += k * 0.35; else if (e instanceof RigEntity t) t.damage += k * 0.25;
            else if (e.getVehicle() == null && (e instanceof net.minecraft.world.entity.LivingEntity || e instanceof DroneEntity)) {
                Vec3 mid = e.position().add(0, e.getBbHeight() * 0.6, 0);
                boolean open = l.clip(new net.minecraft.world.level.ClipContext(at.add(0, 0.3, 0), mid, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, e)).getType() == net.minecraft.world.phys.HitResult.Type.MISS;
                if (!open && !thermo) continue;                                   // a wall stops splinters, not the pressure of the thermobaric one
                e.invulnerableTime = 0;
                e.hurtServer(l, src, (float) (k * (thermo ? open ? 26 : 12 : jump ? 20 : 22)));
                if (thermo && k > 0.3) e.igniteForSeconds(5);
                reached++;
            }
        }
        lastGrenade += " reached " + reached;
    }

    /**
     * A stun grenade: no splinters. Whoever has it before his eyes sees white for seconds, whoever stands near hears nothing but a ringing;
     * a wall keeps the light out and half of the noise. Beasts and men without a player behind them lose their mark and stagger.
     */
    public static void flash(ServerLevel l, Vec3 at, Entity thrower) {
        int reached = 0; final double far = 22;
        lastGrenade = String.format(java.util.Locale.ROOT, "%.1f %.1f %.1f flash", at.x, at.y, at.z); lastGrenadeTick = l.getServer().getTickCount();
        for (var p : l.players()) if (p.distanceToSqr(at) < 320 * 320) ServerPlayNetworking.send(p, new ModNetwork.Blast(at.x, at.y, at.z, 9 + GrenadeEntity.HAND_FLASH));
        l.playSound(null, at.x, at.y, at.z, net.minecraft.sounds.SoundEvents.FIREWORK_ROCKET_BLAST, net.minecraft.sounds.SoundSource.PLAYERS, 4f, 0.55f);
        for (Entity e : l.getEntities((Entity) null, new net.minecraft.world.phys.AABB(at, at).inflate(far))) {
            if (!(e instanceof net.minecraft.world.entity.LivingEntity le) || !le.isAlive()) continue;
            Vec3 eye = le.getEyePosition(); double d = eye.distanceTo(at);
            if (d > far) continue;
            boolean open = l.clip(new net.minecraft.world.level.ClipContext(at.add(0, 0.25, 0), eye, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, e)).getType() == net.minecraft.world.phys.HitResult.Type.MISS;
            boolean lit = open && !Smoke.hides(l, at.add(0, 0.25, 0), eye);                           // a wall or a cloud of smoke keeps the light out
            double near = 1 - d / far;
            if (le instanceof net.minecraft.server.level.ServerPlayer p) {
                if (p.isSpectator()) continue;
                double facing = d < 0.6 ? 1 : p.getLookAngle().dot(at.subtract(eye).normalize());
                float light = (float) Math.min(1, (lit ? near * (facing > 0.25 ? 1 : facing > -0.2 ? 0.5 : 0.18) : 0) * 1.7), noise = (float) Math.min(1, near * (open ? 1.3 : 0.55));
                if (light > 0.03f || noise > 0.03f) { ServerPlayNetworking.send(p, new ModNetwork.Flash(light, noise)); reached++; lastFlash = light; }
            } else if (lit && d < 12 && le instanceof net.minecraft.world.entity.Mob m) {
                m.setTarget(null); m.getNavigation().stop();
                if (m instanceof SoldierEntity s) s.dazed = l.getGameTime() + 100;                    // five seconds in which he sees nobody and does not fire
                m.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOWNESS, 100, 6, false, false));
                m.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, 100, 4, false, false));
                reached++;
            }
        }
        lastGrenade += " reached " + reached;
    }
    /** How bright the last stun grenade was for the last player it reached, 0 to 1. */
    public static float lastFlash;

    /**
     * What a hand grenade does to the world around it: window glass and leaves in sight of it are gone, and nothing else is touched.
     * @return how many blocks went
     */
    public static int shatter(ServerLevel l, Vec3 at, double reach) {
        int r = (int) Math.ceil(reach); BlockPos c = BlockPos.containing(at); List<BlockPos> near = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-r, -r, -r), c.offset(r, r, r))) {
            var s = l.getBlockState(p);
            if ((Posts.glass(s) || s.is(net.minecraft.tags.BlockTags.LEAVES)) && Vec3.atCenterOf(p).distanceToSqr(at) <= reach * reach) near.add(p.immutable());
        }
        near.sort(java.util.Comparator.comparingDouble(p -> Vec3.atCenterOf(p).distanceToSqr(at)));          // the near ones first: what stood behind them is then in sight
        int gone = 0; Vec3 eye = at.add(0, 0.3, 0);
        for (BlockPos p : near) {
            if (com.monolith.f35b.war.War.safe(l, p)) continue;
            var h = l.clip(new net.minecraft.world.level.ClipContext(eye, Vec3.atCenterOf(p), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
            if (h.getType() != net.minecraft.world.phys.HitResult.Type.MISS && !h.getBlockPos().equals(p)) continue;
            l.destroyBlock(p, false);
            if (++gone >= 48) break;
        }
        return gone;
    }

    /** High explosive from the 152 mm gun: fire and earth of a small rocket, a shallower hole. */
    static void shell152(ServerLevel l, Vec3 at, Entity hit, Entity vehicle, Entity gunner, double size) {
        for (var p : l.players()) if (p.distanceToSqr(at) < 900 * 900) ServerPlayNetworking.send(p, new ModNetwork.Blast(at.x, at.y, at.z, 0));
        Blow.burst(l, vehicle, gunner, at.x, at.y + 0.3, at.z, (float) (5.5 * Math.sqrt(size)), Level.ExplosionInteraction.TNT); if (hit instanceof net.minecraft.world.entity.LivingEntity && !(hit.getVehicle() instanceof MonolithVehicle)) Blow.body(l, hit, vehicle, gunner, ShellEntity.HE152);
        crater(l, at, 3.4 * Math.sqrt(size), vehicle);
        for (Entity e : l.getEntities(vehicle, new net.minecraft.world.phys.AABB(at, at).inflate(8 * size))) {
            double k = 0.5 * size * (1 - Math.sqrt(e.distanceToSqr(at)) / (8 * size));
            if (k <= 0 || e == hit) continue;
            if (e instanceof PickupEntity t) t.blast(k); else if (e instanceof TankEntity t) t.damage += k * 0.5 / (t.spec().blast * t.cover()); else if (e instanceof TruckEntity t) t.damage += k;
            else if (e instanceof RigEntity t) t.damage += k; else if (e instanceof HeliEntity t) t.damage += k;
        }
    }

    /** A fragmentation warhead next to an aircraft: little for the ground, a lot for thin skin. */
    static void flak(ServerLevel l, Vec3 at, Entity hit, Entity vehicle, Entity gunner) { flak(l, at, hit, vehicle, gunner, 1); }
    /** An interceptor meets a rocket in the air. */
    static void pop(ServerLevel l, Vec3 at) {
        l.sendParticles(com.monolith.f35b.Fx.EXPLOSION_EMITTER, true, true, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        l.sendParticles(com.monolith.f35b.Fx.FLAME, true, true, at.x, at.y, at.z, 40, 0.4, 0.4, 0.4, 0.25);
        l.sendParticles(com.monolith.f35b.Fx.CAMPFIRE_COSY_SMOKE, true, true, at.x, at.y, at.z, 14, 1.2, 1.2, 1.2, 0.02);
        l.playSound(null, at.x, at.y, at.z, com.monolith.f35b.MonolithF35B.SND_BLAST, net.minecraft.sounds.SoundSource.BLOCKS, 0.7f, 1.7f);
    }
    /** The warhead of a large missile: whatever it was meant for, and its splinters reach the others that fly beside it. */
    static void burst(ServerLevel l, Vec3 at, Entity hit, Entity vehicle, Entity gunner, ShellEntity.Body b, double k) {
        k = Math.max(k, b.k()); flak(l, at, hit, vehicle, gunner, k); if (b.half() <= 0) return; boolean great = b.k() >= 5;
        for (var p : l.players()) if (p.distanceToSqr(at) < (great ? 1600. * 1600 : 900. * 900)) ServerPlayNetworking.send(p, new ModNetwork.Blast(at.x, at.y, at.z, great ? 19 : 20));
        if (b.far() <= 0) return; String mine = Sides.of(gunner != null ? gunner : vehicle);
        for (Entity e : l.getEntities(vehicle, new net.minecraft.world.phys.AABB(at, at).inflate(b.far()))) {
            if (e == hit || e.isRemoved() || !(e instanceof AircraftEntity || e instanceof HeliEntity || e instanceof DroneEntity || e instanceof LunEntity) || e.onGround() || mine != null && mine.equals(Sides.of(e))) continue;
            double d = 1 - e.position().distanceTo(at) / b.far(); if (d > 0) flak(l, e.position(), e, vehicle, gunner, k * d * d * 0.6);
        }
    }
    static void flak(ServerLevel l, Vec3 at, Entity hit, Entity vehicle, Entity gunner, double k) {
        Blow.burst(l, vehicle, gunner, at.x, at.y, at.z, k > 1 ? 3.5f : 2.2f, Level.ExplosionInteraction.NONE);
        l.sendParticles(com.monolith.f35b.Fx.EXPLOSION_EMITTER, true, true, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        l.sendParticles(com.monolith.f35b.Fx.LARGE_SMOKE, true, true, at.x, at.y, at.z, 30, 1, 1, 1, 0.06);
        l.playSound(null, at.x, at.y, at.z, com.monolith.f35b.MonolithF35B.SND_BLAST, net.minecraft.sounds.SoundSource.BLOCKS, 0.7f, 1.5f);
        if (hit instanceof AircraftEntity t) t.hurtServer(l, l.damageSources().explosion(vehicle, gunner), (float) (130 * k));
        else if (hit instanceof HeliEntity t) t.damage += 0.6 * k; else if (hit instanceof TankEntity t) t.damage += 0.12 / (t.spec().blast * t.cover());
        else if (hit instanceof LunEntity t) t.damage += 0.07 * k;
        else if (hit instanceof PickupEntity t) t.blast(0.6);
        else if (hit instanceof TruckEntity t) t.damage += 0.5; else if (hit instanceof RigEntity t) t.damage += 0.35;
        else if (hit != null && hit.getVehicle() == null) hit.hurtServer(l, Blow.shell(l, vehicle, gunner), (float) (60 * k));
    }

    /** Vanilla explosions leave walls half standing. A warhead this size does not: a ragged bowl, sparing only obsidian and the like. */
    private static void crater(ServerLevel l, Vec3 at, double r, Entity by) {
        if (!l.getGameRules().get(GameRules.MOB_GRIEFING)) return;
        BlockPos c = BlockPos.containing(at.x, at.y - r * 0.22, at.z);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int n = (int) Math.ceil(r) + 1;
        for (int x = -n; x <= n; x++) for (int z = -n; z <= n; z++) {
            double ragged = 0.9 * Math.sin(x * 0.9 + z * 0.5) + 0.7 * Math.sin(z * 1.1 - x * 0.4);
            for (int y = n; y >= -n; y--) {
                double q = Math.sqrt(x * x + z * z + y * y * (y < 0 ? 2.6 : 0.8)) + ragged * (r > 8 ? 1 : 0.4) + l.random.nextDouble() * 0.5;
                if (q > r) continue;
                var s = l.getBlockState(p.set(c.getX() + x, c.getY() + y, c.getZ() + z));
                if (s.isAir() || s.getBlock().getExplosionResistance() >= 1000 || com.monolith.f35b.war.War.safe(l, p)) continue;
                l.setBlock(p, q > r - 1.2 && y < 0 && l.random.nextInt(9) == 0 && !s.getCollisionShape(l, p).isEmpty() ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
            }
        }
    }

    private Strikes() { }
}
