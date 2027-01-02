package com.monolith.f35b.client.cabin;

import com.monolith.f35b.client.F35BClient;
import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.entity.HeliEntity;
import com.monolith.f35b.entity.LunEntity;
import com.monolith.f35b.entity.PickupEntity;
import com.monolith.f35b.entity.RigEntity;
import com.monolith.f35b.entity.TruckEntity;
import com.monolith.f35b.physics.HeliModel;
import com.monolith.f35b.physics.Rig;
import com.monolith.f35b.physics.V3;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap;
import org.joml.Quaternionf;

import java.util.Map;
import java.util.Set;

/** Reads each vehicle for its cabin. Everything here is known on every client, so the needles also move for somebody looking in from outside. */
public final class Gauges {
    private static final Set<String> RU = Set.of("ka52", "mi24", "superhind", "il2", "su47", "su57", "lun", "topol", "pantsir", "s400", "krasukha", "su25", "tu160", "il76", "an124", "fantom", "grom", "mi26", "smerch", "iskander", "karakurt", "varshavyanka", "zubr", "angel", "klyatva", "su35", "su34", "mig29", "mig31", "an2", "an225", "mi8", "mi28", "ka32", "tu95", "tu22m", "mig21", "ka50");
    private static final Map<String, String[]> NAME = Map.ofEntries(n("gun30", "30ММ", "30MM"), n("gun23", "23ММ", "23MM"), n("gun20", "20ММ", "20MM"), n("s8", "С-8", "S-8"), n("vikhr", "ВИХРЬ", "VIKHR"), n("shturm", "ШТУРМ", "SHTURM"),
            n("hydra", "HYDRA", "HYDRA"), n("hellfire", "HELLF", "HELLF"), n("stinger", "STING", "STING"), n("gau22", "GAU22", "GAU22"), n("aim120", "AIM120", "AIM120"), n("gbu32", "GBU32", "GBU32"), n("gsh301", "ГШ-30", "GSH30"), n("r77", "Р-77", "R-77"),
            n("kab500", "КАБ500", "KAB500"), n("gau8", "GAU-8", "GAU-8"), n("maverick", "AGM65", "AGM65"), n("mk82", "MK-82", "MK-82"), n("gbu31", "GBU31", "GBU31"), n("gbu57", "GBU57", "GBU57"),
            n("m61", "M61", "M61"), n("gbu39", "GBU39", "GBU39"), n("pl15", "PL-15", "PL-15"), n("ls6", "LS-6", "LS-6"), n("m791", "M791", "M791"), n("mica", "MICA", "MICA"), n("aasm", "AASM", "AASM"), n("bk27", "BK27", "BK27"), n("meteor", "METEOR", "METEOR"),
            n("stormshadow", "STORM", "STORM"), n("gsh302", "ГШ302", "GSH302"), n("kh29", "Х-29", "KH-29"), n("fab3000", "ФАБ3000", "FAB3000"), n("x101", "Х-101", "KH-101"), n("fab9000", "ФАБ9000", "FAB9000"), n("fab500", "ФАБ500", "FAB500"), n("foab", "АВБПМ", "FOAB"),
            n("gsh630", "ГШ630", "GSH630"), n("r37", "Р-37М", "R-37M"), n("kinzhal", "КИНЖАЛ", "KINZHAL"),
            n("kh22", "Х-22", "KH-22"), n("aim54", "AIM54", "AIM54"), n("aim9", "AIM-9", "AIM-9"), n("gsh23", "ГШ-23", "GSH23"), n("r60", "Р-60", "R-60"), n("fab250", "ФАБ250", "FAB250"), n("gbu27", "GBU27", "GBU27"), n("gau23", "30ММ", "30MM"), n("l60", "40ММ", "40MM"), n("m102", "105ММ", "105MM"), n("gau17", "M134", "M134"), n("ingwe", "ИНГВЕ", "INGWE"), n("vya23", "ВЯ-23", "VYA23"), n("rs82", "РС-82", "RS-82"), n("fab100", "ФАБ100", "FAB100"));
    private static Map.Entry<String, String[]> n(String k, String ru, String en) { return Map.entry(k, new String[]{ru, en}); }
    private static String name(String k, boolean ru) { String[] a = NAME.get(k); return a == null ? k.toUpperCase() : a[ru ? 0 : 1]; }

    private static Live base(Entity e, String id, Quaternionf q, V3 own, float pt) {
        Live l = new Live().turn(q);
        l.name = id.toUpperCase(); l.ru = RU.contains(id);
        if (l.ru) l.name = switch (id) { case "ka52" -> "КА-52"; case "mi24", "superhind" -> "МИ-24"; case "il2" -> "ИЛ-2"; case "topol" -> "ТОПОЛЬ"; case "pantsir" -> "ПАНЦИРЬ"; case "s400" -> "С-400"; case "iskander" -> "ИСКАНДЕР"; case "krasukha" -> "КРАСУХА"; case "lun" -> "ЛУНЬ"; default -> l.name; };
        double vx = own == null ? (e.getX() - e.xo) * 20 : own.x, vy = own == null ? (e.getY() - e.yo) * 20 : own.y, vz = own == null ? (e.getZ() - e.zo) * 20 : own.z;
        l.kmh = (float) Math.sqrt(vx * vx + vy * vy + vz * vz) * 3.6f; l.climb = (float) vy;
        l.x = Mth.lerp(pt, e.xo, e.getX()); l.z = Mth.lerp(pt, e.zo, e.getZ());
        l.alt = (float) Math.max(0, e.getY() - e.level().getHeight(Heightmap.Types.WORLD_SURFACE, e.getBlockX(), e.getBlockZ()));
        l.time = e.tickCount % 100000 + pt;
        l.day = ((e.level().getDayTime() + 6000) % 24000) / 1000f;
        if (e instanceof com.monolith.f35b.entity.Heavy h) l.fuel = (float) h.solid().fuel.left();
        return l;
    }
    private static float unit(double v) { return (float) Math.max(-1, Math.min(1, v)); }

    public static Live of(HeliEntity e, Quaternionf q, float[] v, float pt) {
        HeliModel.Spec k = e.spec();
        Live l = base(e, k.id, q, e.locallyControlled ? e.st.vel : null, pt).aim(q, v[HeliEntity.AIM], v[HeliEntity.AIM + 1], v[HeliEntity.AIM + 2]);
        l.on = v[HeliEntity.ENGINE] > 0.05f; l.rpm = v[HeliEntity.ROTOR]; l.torque = v[HeliEntity.ROTOR] * (0.25f + 0.7f * v[HeliEntity.COLL]); l.temp = v[HeliEntity.ENGINE] * (0.42f + 0.3f * v[HeliEntity.COLL]); l.oil = v[HeliEntity.ROTOR] * 0.55f;
        l.door = smooth(e.seats().door(0, pt)); l.doorR = smooth(e.seats().door(1, pt));
        l.damage = v[HeliEntity.DAMAGE]; l.coll = v[HeliEntity.COLL]; l.stickY = unit(v[HeliEntity.TILT_X] / 0.14); l.stickX = unit(-v[HeliEntity.TILT_Z] / 0.14); l.yaw = unit(Mth.wrapDegrees(e.getYRot() - e.yRotO) / 3.5);
        l.gear = v[HeliEntity.GEAR]; l.arms = new String[3]; l.ammo = new int[]{Math.round(v[HeliEntity.N30]), Math.round(v[HeliEntity.NS8]), Math.round(v[HeliEntity.NATGM])}; l.weapon = Math.round(v[HeliEntity.WEAPON]);
        for (int i = 0; i < 3; i++) l.arms[i] = name(k.names[i], l.ru);
        l.g = 1 + unit(l.pitch * l.kmh / 9000);
        return l;
    }

    public static Live of(AircraftEntity e, Quaternionf q, float[] v, float pt) {
        Live l = base(e, e.assetKey(), q, e.locallyControlled ? e.st.vel : null, pt);
        l.fast = true; l.on = v[AircraftEntity.ENGINE] > 0.05f; l.rpm = v[AircraftEntity.N1]; l.temp = v[AircraftEntity.ENGINE] * (0.3f + 0.5f * v[AircraftEntity.N1]) + 0.12f * v[AircraftEntity.AB]; l.oil = v[AircraftEntity.ENGINE] * 0.5f; l.torque = v[AircraftEntity.N1];
        l.fuel = v[AircraftEntity.FUEL] > 1.5f ? (float) (v[AircraftEntity.FUEL] / e.airframe().fuelMax) : v[AircraftEntity.FUEL]; l.damage = v[AircraftEntity.DAMAGE]; l.gear = v[AircraftEntity.GEAR]; l.brake = v[AircraftEntity.DUMP] > 0.3f;
        l.stickY = unit(v[AircraftEntity.ELEV]); l.stickX = unit(v[AircraftEntity.AIL]); l.yaw = unit(v[AircraftEntity.RUD]); l.throttle = Math.min(1, v[AircraftEntity.N1] * 0.9f + 0.1f * v[AircraftEntity.AB]);
        l.g = e.locallyControlled ? (float) e.st.nz : 1; l.weapon = Math.round(v[AircraftEntity.WEAPON]);
        l.arms = new String[3]; l.ammo = e.ammo.clone();
        for (int i = 0; i < 3; i++) l.arms[i] = name(e.arms()[i].key(), l.ru);
        return l;
    }

    public static Live of(TruckEntity e, Quaternionf q, float[] v, float pt) {
        Live l = base(e, "himars", q, null, pt);
        l.on = v[TruckEntity.ENGINE] > 0.1f; l.rpm = v[TruckEntity.RPM]; l.kmh = Math.abs(v[TruckEntity.SPEED]) * 3.6f; l.temp = l.on ? 0.55f : 0.1f; l.oil = l.on ? 0.45f : 0; l.damage = v[TruckEntity.DAMAGE];
        l.steer = v[TruckEntity.STEER]; l.door = Math.max(smooth(v[TruckEntity.DOOR]), smooth(e.seats().doorSide(0, pt))); l.doorR = smooth(e.seats().doorSide(1, pt)); l.arms = new String[]{v[TruckEntity.KIND] > 0.5f ? "ATACMS" : "GMLRS"}; l.ammo = new int[]{Math.round(v[TruckEntity.AMMO])}; l.aimAz = v[TruckEntity.AZ]; l.aimEl = v[TruckEntity.EL];
        return l;
    }

    public static Live of(RigEntity e, Quaternionf q, float[] v, float pt) {
        Rig.Spec k = e.spec;
        Live l = base(e, k.id, q, null, pt);
        l.on = v[RigEntity.ENGINE] > 0.1f; l.rpm = v[RigEntity.RPM]; l.kmh = Math.abs(v[RigEntity.SPEED]) * 3.6f; l.temp = l.on ? 0.55f : 0.1f; l.oil = l.on ? 0.45f : 0; l.damage = v[RigEntity.DAMAGE];
        l.steer = v[RigEntity.STEER]; l.door = Math.max(smooth(v[RigEntity.DOOR]), smooth(e.seats().doorSide(0, pt))); l.doorR = smooth(e.seats().doorSide(1, pt)); l.aimAz = v[RigEntity.AZ]; l.aimEl = v[RigEntity.EL]; l.weapon = v[RigEntity.TRIGGER] > 0.5f ? 1 : 0;
        l.arms = new String[]{l.ru ? "РАКЕТ" : "MSL"}; l.ammo = new int[]{Math.round(v[RigEntity.AMMO])};
        if (k.jam) l.arms = new String[0];
        return l;
    }

    public static Live of(LunEntity e, Quaternionf q, float[] v, float pt) {
        Live l = base(e, "lun", q, null, pt).aim(q, v[LunEntity.AIM], v[LunEntity.AIM + 1], v[LunEntity.AIM + 2]);
        l.on = v[LunEntity.ENGINE] > 0.05f; l.kmh = Math.abs(v[LunEntity.SPEED]) * 3.6f; l.throttle = v[LunEntity.THROTTLE]; l.rpm = l.on ? 0.35f + 0.65f * v[LunEntity.THROTTLE] : 0; l.torque = v[LunEntity.THROTTLE]; l.temp = l.on ? 0.35f + 0.4f * v[LunEntity.THROTTLE] : 0.05f; l.oil = l.on ? 0.5f : 0; l.fuel = 0.76f; l.damage = v[LunEntity.DAMAGE];
        l.alt = Math.max(0, v[LunEntity.HEIGHT]); l.stickX = unit(-v[LunEntity.TURN]); l.stickY = unit(v[LunEntity.CLIMB]); l.yaw = l.stickX; l.gear = 0;
        l.arms = new String[]{l.ru ? "МОСКИТ" : "MOSKIT", l.ru ? "АО-18" : "AO-18"}; l.ammo = new int[]{Math.round(v[LunEntity.MISSILES]), Math.round(v[LunEntity.SHELLS])};
        return l;
    }

    public static Live of(PickupEntity e, Quaternionf q, float[] v, float pt) {
        Live l = base(e, e.spec.id, q, null, pt);
        l.ru = true; l.name = "";
        l.ramp = v[PickupEntity.GATE]; l.on = v[PickupEntity.ENGINE] > 0.1f; l.rpm = v[PickupEntity.RPM]; l.kmh = Math.abs(v[PickupEntity.SPEED]) * 3.6f; l.temp = l.on ? 0.55f : 0.1f; l.oil = l.on ? 0.45f : 0; l.damage = v[PickupEntity.DAMAGE];
        l.steer = v[PickupEntity.STEER] * (e.spec.mass < 800 ? 1f : 5.5f) / 4.2f; l.lights = v[PickupEntity.LIGHTS] > 0.5f; l.brake = v[PickupEntity.BRAKE] > 0.5f;
        l.door = smooth(v[PickupEntity.DOOR]) * 1.12f / 1.15f; l.doorR = smooth(v[PickupEntity.DOOR + 1]) * 1.12f / 1.15f; l.rear = smooth(v[PickupEntity.DOOR + 2]) * 1.12f / 1.15f; l.rearR = smooth(v[PickupEntity.DOOR + 3]) * 1.12f / 1.15f;          // the trim inside swings with the door it belongs to
        return l;
    }

    /** A tank, for the ones who sit inside it: see Under. */
    public static Live of(com.monolith.f35b.entity.TankEntity e, Quaternionf q, float[] v, float pt) {
        Live l = base(e, e.model(), q, e.locallyControlled ? e.st.vel : null, pt);
        l.ru = net.minecraft.client.resources.language.I18n.get("hud.monolith_f35b.speed", 0).contains("км"); l.name = net.minecraft.world.entity.EntityType.getKey(e.getType()).getPath().toUpperCase();
        float a = v[com.monolith.f35b.entity.TankEntity.SPEED_L], b = v[com.monolith.f35b.entity.TankEntity.SPEED_R], own = e.locallyControlled ? (float) -e.in.turn : Math.clamp((a - b) / 3.5f, -1, 1);
        l.on = v[com.monolith.f35b.entity.TankEntity.ENGINE] > 0.1f; l.rpm = v[com.monolith.f35b.entity.TankEntity.RPM]; l.kmh = Math.abs(a + b) / 2 * 3.6f; l.temp = l.on ? 0.42f + 0.25f * l.rpm : 0.1f; l.oil = l.on ? 0.45f : 0; l.torque = l.rpm; l.damage = v[com.monolith.f35b.entity.TankEntity.DAMAGE];
        l.ramp = e instanceof com.monolith.f35b.entity.BradleyEntity ? v[com.monolith.f35b.entity.TankEntity.RAMP] : 0; l.stickX = own; l.stickY = e.locallyControlled ? (float) -e.in.drive * 0.8f : 0; l.steer = -own * 0.14f; l.brake = e.locallyControlled && e.in.brake;
        l.aimAz = v[com.monolith.f35b.entity.TankEntity.TURRET]; l.aimEl = v[com.monolith.f35b.entity.TankEntity.GUN]; l.recoil = (float) e.spec().recoilLen * v[com.monolith.f35b.entity.TankEntity.RECOIL];
        int ap = Math.round(v[com.monolith.f35b.entity.TankEntity.AMMO_AP]), he = Math.round(v[com.monolith.f35b.entity.TankEntity.AMMO_HE]), all = e instanceof com.monolith.f35b.entity.FleetTank f ? f.kind().ap + f.kind().he : com.monolith.f35b.entity.TankEntity.MAX_AP + com.monolith.f35b.entity.TankEntity.MAX_HE;
        l.arms = new String[]{l.ru ? "БРОНЕБ" : "AP", l.ru ? "ФУГАС" : "HE"}; l.ammo = new int[]{ap, he}; l.weapon = Math.round(v[com.monolith.f35b.entity.TankEntity.SHELL]) == com.monolith.f35b.entity.ShellEntity.AP ? 0 : 1; l.left = Math.clamp((ap + he) / (float) Math.max(1, all), 0, 1);
        double full = e.fired() * e.quick(); l.load = full < 0.8 ? 1 : (float) Math.clamp(1 - (e.reload - (e.reload > 0 ? pt * 0.05 : 0)) / full, 0, 1);
        return l;
    }

    private static float smooth(float t) { t = Mth.clamp(t, 0, 1); return t * t * (3 - 2 * t); }
    /** Keeps the map under the plane fresh for the one who can see it. */
    public static void tick(Minecraft mc) {
        if (mc.player != null && mc.player.getVehicle() instanceof com.monolith.f35b.entity.MonolithVehicle && mc.options.getCameraType().isFirstPerson()) Cabin.tick(mc.player.getVehicle());
    }
    private Gauges() { }
}
