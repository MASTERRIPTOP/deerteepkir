package com.monolith.f35b.net;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.entity.DroneEntity;
import com.monolith.f35b.entity.HeliEntity;
import com.monolith.f35b.entity.LunEntity;
import com.monolith.f35b.entity.Jam;
import com.monolith.f35b.entity.PickupEntity;
import com.monolith.f35b.entity.RigEntity;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.entity.TankEntity;
import com.monolith.f35b.entity.TruckEntity;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * The pilot's client flies and streams the result once a tick; the server passes it on to
 * everyone in range through entity data, so a late joiner gets the full picture too.
 */
public final class ModNetwork {

    public record JetState(int id, double x, double y, double z, float vx, float vy, float vz, float[] vis)
            implements CustomPacketPayload {
        public static final Type<JetState> TYPE = new Type<>(MonolithF35B.id("jet_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, JetState> CODEC =
                StreamCodec.of(JetState::write, JetState::read);

        private static void write(RegistryFriendlyByteBuf b, JetState p) {
            b.writeVarInt(p.id);
            b.writeDouble(p.x); b.writeDouble(p.y); b.writeDouble(p.z);
            b.writeFloat(p.vx); b.writeFloat(p.vy); b.writeFloat(p.vz);
            for (int i = 0; i < AircraftEntity.COUNT; i++) b.writeFloat(p.vis[i]);
        }

        private static JetState read(RegistryFriendlyByteBuf b) {
            int id = b.readVarInt();
            double x = b.readDouble(), y = b.readDouble(), z = b.readDouble();
            float vx = b.readFloat(), vy = b.readFloat(), vz = b.readFloat();
            float[] v = new float[AircraftEntity.COUNT];
            for (int i = 0; i < v.length; i++) v[i] = b.readFloat();
            return new JetState(id, x, y, z, vx, vy, vz, v);
        }

        boolean sane() {
            if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) return false;
            if (!Float.isFinite(vx) || !Float.isFinite(vy) || !Float.isFinite(vz)) return false;
            for (float f : vis) if (!Float.isFinite(f)) return false;
            return Math.abs(vx) < 900 && Math.abs(vy) < 900 && Math.abs(vz) < 900;
        }

        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

        public static JetState of(AircraftEntity e) {
            e.fillVis();
            return new JetState(e.getId(), e.getX(), e.getY(), e.getZ(),
                    (float) e.st.vel.x, (float) e.st.vel.y, (float) e.st.vel.z, e.vis.clone());
        }
    }

    /** The jet has stopped and the canopy is up: let me out. */
    public record LeaveJet(int id, boolean eject) implements CustomPacketPayload {
        public static final Type<LeaveJet> TYPE = new Type<>(MonolithF35B.id("leave_jet"));
        public static final StreamCodec<RegistryFriendlyByteBuf, LeaveJet> CODEC =
                StreamCodec.of((b, p) -> { b.writeVarInt(p.id); b.writeBoolean(p.eject); },
                        b -> new LeaveJet(b.readVarInt(), b.readBoolean()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record TankState(int id, double x, double y, double z, float vx, float vy, float vz, float[] vis)
            implements CustomPacketPayload {
        public static final Type<TankState> TYPE = new Type<>(MonolithF35B.id("tank_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, TankState> CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.id);
            b.writeDouble(p.x); b.writeDouble(p.y); b.writeDouble(p.z);
            b.writeFloat(p.vx); b.writeFloat(p.vy); b.writeFloat(p.vz);
            for (int i = 0; i < TankEntity.COUNT; i++) b.writeFloat(p.vis[i]);
        }, b -> {
            int id = b.readVarInt();
            double x = b.readDouble(), y = b.readDouble(), z = b.readDouble();
            float vx = b.readFloat(), vy = b.readFloat(), vz = b.readFloat();
            float[] v = new float[TankEntity.COUNT];
            for (int i = 0; i < v.length; i++) v[i] = b.readFloat();
            return new TankState(id, x, y, z, vx, vy, vz, v);
        });

        boolean sane() {
            double sum = x + y + z + vx + vy + vz;
            for (float f : vis) sum += f;
            return Double.isFinite(sum) && Math.abs(vx) < 60 && Math.abs(vy) < 120 && Math.abs(vz) < 60;
        }
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record HeliState(int id, double x, double y, double z, float vx, float vy, float vz, float[] vis)
            implements CustomPacketPayload {
        public static final Type<HeliState> TYPE = new Type<>(MonolithF35B.id("heli_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, HeliState> CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.id);
            b.writeDouble(p.x); b.writeDouble(p.y); b.writeDouble(p.z);
            b.writeFloat(p.vx); b.writeFloat(p.vy); b.writeFloat(p.vz);
            for (int i = 0; i < HeliEntity.COUNT; i++) b.writeFloat(p.vis[i]);
        }, b -> {
            int id = b.readVarInt();
            double x = b.readDouble(), y = b.readDouble(), z = b.readDouble();
            float vx = b.readFloat(), vy = b.readFloat(), vz = b.readFloat();
            float[] v = new float[HeliEntity.COUNT];
            for (int i = 0; i < v.length; i++) v[i] = b.readFloat();
            return new HeliState(id, x, y, z, vx, vy, vz, v);
        });

        boolean sane() {
            double sum = x + y + z + vx + vy + vz;
            for (float f : vis) sum += f;
            return Double.isFinite(sum) && Math.abs(vx) < 160 && Math.abs(vy) < 120 && Math.abs(vz) < 160;
        }
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    public record LunState(int id, double x, double y, double z, float vx, float vy, float vz, float[] vis)
            implements CustomPacketPayload {
        public static final Type<LunState> TYPE = new Type<>(MonolithF35B.id("lun_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, LunState> CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.id);
            b.writeDouble(p.x); b.writeDouble(p.y); b.writeDouble(p.z);
            b.writeFloat(p.vx); b.writeFloat(p.vy); b.writeFloat(p.vz);
            for (int i = 0; i < LunEntity.COUNT; i++) b.writeFloat(p.vis[i]);
        }, b -> {
            int id = b.readVarInt();
            double x = b.readDouble(), y = b.readDouble(), z = b.readDouble();
            float vx = b.readFloat(), vy = b.readFloat(), vz = b.readFloat();
            float[] v = new float[LunEntity.COUNT];
            for (int i = 0; i < v.length; i++) v[i] = b.readFloat();
            return new LunState(id, x, y, z, vx, vy, vz, v);
        });

        boolean sane() {
            double sum = x + y + z + vx + vy + vz;
            for (float f : vis) sum += f;
            return Double.isFinite(sum) && Math.abs(vx) < 160 && Math.abs(vy) < 120 && Math.abs(vz) < 160;
        }
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record ShipState(int id, double x, double y, double z, float vx, float vy, float vz, float[] vis)
            implements CustomPacketPayload {
        public static final Type<ShipState> TYPE = new Type<>(MonolithF35B.id("ship_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ShipState> CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.id);
            b.writeDouble(p.x); b.writeDouble(p.y); b.writeDouble(p.z);
            b.writeFloat(p.vx); b.writeFloat(p.vy); b.writeFloat(p.vz);
            for (int i = 0; i < com.monolith.f35b.entity.ShipEntity.COUNT; i++) b.writeFloat(p.vis[i]);
        }, b -> {
            int id = b.readVarInt();
            double x = b.readDouble(), y = b.readDouble(), z = b.readDouble();
            float vx = b.readFloat(), vy = b.readFloat(), vz = b.readFloat();
            float[] v = new float[com.monolith.f35b.entity.ShipEntity.COUNT];
            for (int i = 0; i < v.length; i++) v[i] = b.readFloat();
            return new ShipState(id, x, y, z, vx, vy, vz, v);
        });

        boolean sane() {
            double sum = x + y + z + vx + vy + vz;
            for (float f : vis) sum += f;
            return Double.isFinite(sum) && Math.abs(vx) < 160 && Math.abs(vy) < 120 && Math.abs(vz) < 160;
        }
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** The bridge of the Lun: a missile at an entity (or -1) or a spot; or a hand on its ladder. */
    public record LunOrder(int id, int what, int target, double x, double y, double z) implements CustomPacketPayload {
        public static final Type<LunOrder> TYPE = new Type<>(MonolithF35B.id("lun_order"));
        public static final StreamCodec<RegistryFriendlyByteBuf, LunOrder> CODEC = StreamCodec.of(
                (b, p) -> { b.writeVarInt(p.id); b.writeVarInt(p.what); b.writeInt(p.target); b.writeDouble(p.x); b.writeDouble(p.y); b.writeDouble(p.z); },
                b -> new LunOrder(b.readVarInt(), b.readVarInt(), b.readInt(), b.readDouble(), b.readDouble(), b.readDouble()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }


    public record RigState(int id, double x, double y, double z, float vx, float vy, float vz, float[] vis)
            implements CustomPacketPayload {
        public static final Type<RigState> TYPE = new Type<>(MonolithF35B.id("rig_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, RigState> CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.id);
            b.writeDouble(p.x); b.writeDouble(p.y); b.writeDouble(p.z);
            b.writeFloat(p.vx); b.writeFloat(p.vy); b.writeFloat(p.vz);
            for (int i = 0; i < RigEntity.COUNT; i++) b.writeFloat(p.vis[i]);
        }, b -> {
            int id = b.readVarInt();
            double x = b.readDouble(), y = b.readDouble(), z = b.readDouble();
            float vx = b.readFloat(), vy = b.readFloat(), vz = b.readFloat();
            float[] v = new float[RigEntity.COUNT];
            for (int i = 0; i < v.length; i++) v[i] = b.readFloat();
            return new RigState(id, x, y, z, vx, vy, vz, v);
        });

        boolean sane() {
            double sum = x + y + z + vx + vy + vz;
            for (float f : vis) sum += f;
            return Double.isFinite(sum) && Math.abs(vx) < 60 && Math.abs(vy) < 120 && Math.abs(vz) < 60;
        }
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** The driver's half of {@link PickupEntity#vis}. */
    public record PickupState(int id, double x, double y, double z, float vx, float vy, float vz, float[] vis) implements CustomPacketPayload {
        public static final Type<PickupState> TYPE = new Type<>(MonolithF35B.id("pickup_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, PickupState> CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.id);
            b.writeDouble(p.x); b.writeDouble(p.y); b.writeDouble(p.z);
            b.writeFloat(p.vx); b.writeFloat(p.vy); b.writeFloat(p.vz);
            for (int i = 0; i < PickupEntity.DRIVEN; i++) b.writeFloat(p.vis[i]);
        }, b -> {
            int id = b.readVarInt();
            double x = b.readDouble(), y = b.readDouble(), z = b.readDouble();
            float vx = b.readFloat(), vy = b.readFloat(), vz = b.readFloat();
            float[] v = new float[PickupEntity.DRIVEN];
            for (int i = 0; i < v.length; i++) v[i] = b.readFloat();
            return new PickupState(id, x, y, z, vx, vy, vz, v);
        });
        boolean sane() {
            double sum = x + y + z + vx + vy + vz;
            for (float f : vis) sum += f;
            return Double.isFinite(sum) && Math.abs(vx) < 80 && Math.abs(vy) < 120 && Math.abs(vz) < 80;
        }
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** One of the orders of {@link PickupEntity}. */
    public record PickupOrder(int id, int what, int arg) implements CustomPacketPayload {
        public static final Type<PickupOrder> TYPE = new Type<>(MonolithF35B.id("pickup_order"));
        public static final StreamCodec<RegistryFriendlyByteBuf, PickupOrder> CODEC = StreamCodec.of(
                (b, p) -> { b.writeVarInt(p.id); b.writeVarInt(p.what); b.writeVarInt(p.arg); }, b -> new PickupOrder(b.readVarInt(), b.readVarInt(), b.readVarInt()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** The spot under the crosshair of whoever works the weapon, and the trigger. */
    public record PickupAim(int id, double x, double y, double z, boolean fire) implements CustomPacketPayload {
        public static final Type<PickupAim> TYPE = new Type<>(MonolithF35B.id("pickup_aim"));
        public static final StreamCodec<RegistryFriendlyByteBuf, PickupAim> CODEC = StreamCodec.of(
                (b, p) -> { b.writeVarInt(p.id); b.writeDouble(p.x); b.writeDouble(p.y); b.writeDouble(p.z); b.writeBoolean(p.fire); }, b -> new PickupAim(b.readVarInt(), b.readDouble(), b.readDouble(), b.readDouble(), b.readBoolean()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    private static void registerPickup() {
        PayloadTypeRegistry.playC2S().register(PickupState.TYPE, PickupState.CODEC);
        PayloadTypeRegistry.playC2S().register(PickupOrder.TYPE, PickupOrder.CODEC);
        PayloadTypeRegistry.playC2S().register(PickupAim.TYPE, PickupAim.CODEC);
        com.monolith.f35b.net.Hands.on(PickupState.TYPE, (p, ctx) -> {
            var player = ctx.player();
            if (!(player.level().getEntity(p.id()) instanceof PickupEntity t)) return;
            if (t.getControllingPassenger() != player || !p.sane() || Tracks.far(player, t, p.x(), p.y(), p.z(), 50)) return;
            V3 at = com.monolith.f35b.entity.Lap.near(t, p.x(), p.y(), p.z());
            t.moved(at.x, at.y, at.z, new V3(p.vx(), p.vy(), p.vz()), p.vis());
            Tracks.told(player, t);
        });
        com.monolith.f35b.net.Hands.on(PickupOrder.TYPE, (p, ctx) -> {
            if (com.monolith.f35b.life.Life.down(ctx.player())) return;                     // a wounded man in the back gives no orders
            if (ctx.player().getVehicle() instanceof PickupEntity t && t.getId() == p.id()) t.order(ctx.player(), p.what(), p.arg());
        });
        com.monolith.f35b.net.Hands.on(PickupAim.TYPE, (p, ctx) -> {
            if (ctx.player().getVehicle() instanceof PickupEntity t && t.getId() == p.id() && Double.isFinite(p.x() + p.y() + p.z())) t.aim(ctx.player(), new net.minecraft.world.phys.Vec3(p.x(), p.y(), p.z()), p.fire());
        });
    }

    /** The flight program, so that the drone can finish it without its operator. */
    public record DroneRoute(int id, boolean swarm, int[] way) implements CustomPacketPayload {
        public static final Type<DroneRoute> TYPE = new Type<>(MonolithF35B.id("drone_route"));
        public static final StreamCodec<RegistryFriendlyByteBuf, DroneRoute> CODEC = StreamCodec.of(
                (b, p) -> { b.writeVarInt(p.id); b.writeBoolean(p.swarm); b.writeVarIntArray(p.way); }, b -> new DroneRoute(b.readVarInt(), b.readBoolean(), b.readVarIntArray(384)));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** The terminal: an order from {@link com.monolith.f35b.entity.Fleet} for some drones, with a route when it needs one. */
    /** The use key on a machine: which one, and where the player looks. */
    /** The plan of an autopilot, whichever way it is handed over. */
    /** An autopilot asks the server to look along the run it means to take, farther than its own side is shown. */
    public record RunAsk(int id, double x, double z, float dx, float dz, float need, float half, int kind) implements CustomPacketPayload {
        public static final Type<RunAsk> TYPE = new Type<>(MonolithF35B.id("run_ask"));
        public static final StreamCodec<RegistryFriendlyByteBuf, RunAsk> CODEC = StreamCodec.of((b, p) -> { b.writeVarInt(p.id); b.writeDouble(p.x); b.writeDouble(p.z); b.writeFloat(p.dx); b.writeFloat(p.dz); b.writeFloat(p.need); b.writeFloat(p.half); b.writeByte(p.kind); }, b -> new RunAsk(b.readVarInt(), b.readDouble(), b.readDouble(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readByte()));
        @Override public Type<RunAsk> type() { return TYPE; }
    }
    /** The server's word about a strip: blocks of clear run, and which question it answers. */
    public record RunSay(int id, float clear, int kind) implements CustomPacketPayload {
        public static final Type<RunSay> TYPE = new Type<>(MonolithF35B.id("run_say"));
        public static final StreamCodec<RegistryFriendlyByteBuf, RunSay> CODEC = StreamCodec.of((b, p) -> { b.writeVarInt(p.id); b.writeFloat(p.clear); b.writeByte(p.kind); }, b -> new RunSay(b.readVarInt(), b.readFloat(), b.readByte()));
        @Override public Type<RunSay> type() { return TYPE; }
    }
    public record AutoPlan(int id, int mode, int leg, int stage, int height, float cx, float cz, float vx, float vy, float vz, int[] points) implements CustomPacketPayload {
        public static final Type<AutoPlan> TYPE = new Type<>(MonolithF35B.id("auto_plan"));
        public static final StreamCodec<RegistryFriendlyByteBuf, AutoPlan> CODEC = StreamCodec.of(
                (b, p) -> { b.writeVarInt(p.id); b.writeByte(p.mode); b.writeByte(p.leg); b.writeByte(p.stage); b.writeVarInt(p.height); b.writeFloat(p.cx); b.writeFloat(p.cz); b.writeFloat(p.vx); b.writeFloat(p.vy); b.writeFloat(p.vz); b.writeVarIntArray(p.points); },
                b -> new AutoPlan(b.readVarInt(), b.readByte(), b.readByte(), b.readByte(), b.readVarInt(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readVarIntArray(128)));
        @Override public Type<AutoPlan> type() { return TYPE; }
    }
    /** How full the tank is, a share of one. */
    public record FuelState(int id, float left) implements CustomPacketPayload {
        public static final Type<FuelState> TYPE = new Type<>(MonolithF35B.id("fuel"));
        public static final StreamCodec<RegistryFriendlyByteBuf, FuelState> CODEC = StreamCodec.of((b, p) -> { b.writeVarInt(p.id); b.writeFloat(p.left); }, b -> new FuelState(b.readVarInt(), b.readFloat()));
        @Override public Type<FuelState> type() { return TYPE; }
    }
    /** A button of the refinery. */
    public record PlantAsk(int id, int what) implements CustomPacketPayload {
        public static final Type<PlantAsk> TYPE = new Type<>(MonolithF35B.id("plant_ask"));
        public static final StreamCodec<RegistryFriendlyByteBuf, PlantAsk> CODEC = StreamCodec.of((b, p) -> { b.writeVarInt(p.id); b.writeByte(p.what); }, b -> new PlantAsk(b.readVarInt(), b.readByte()));
        @Override public Type<PlantAsk> type() { return TYPE; }
    }
    /** A place taken by looking at it where the hand finds no hull. */
    public record SeatUse(int entity, int seat, float ex, float ey, float ez) implements CustomPacketPayload {
        public static final Type<SeatUse> TYPE = new Type<>(MonolithF35B.id("seat_use"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SeatUse> CODEC = StreamCodec.of((b, p) -> { b.writeVarInt(p.entity); b.writeVarInt(p.seat); b.writeFloat(p.ex); b.writeFloat(p.ey); b.writeFloat(p.ez); }, b -> new SeatUse(b.readVarInt(), b.readVarInt(), b.readFloat(), b.readFloat(), b.readFloat()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    /** x y z: where he looks; ex ey ez: where his eyes are. Both as the machine sees them, so that it does not matter how far it has flown on by the time the server hears of it. */
    /** A man on foot strikes a machine where his eye meets its hull: look and eye in its own frame. */
    public record HullHit(int entity, float x, float y, float z, float ex, float ey, float ez) implements CustomPacketPayload {
        public static final Type<HullHit> TYPE = new Type<>(MonolithF35B.id("hull_hit"));
        public static final StreamCodec<RegistryFriendlyByteBuf, HullHit> CODEC = StreamCodec.of(
                (b, p) -> { b.writeVarInt(p.entity); b.writeFloat(p.x); b.writeFloat(p.y); b.writeFloat(p.z); b.writeFloat(p.ex); b.writeFloat(p.ey); b.writeFloat(p.ez); }, b -> new HullHit(b.readVarInt(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    public record HullUse(int entity, float x, float y, float z, float ex, float ey, float ez) implements CustomPacketPayload {
        public static final Type<HullUse> TYPE = new Type<>(MonolithF35B.id("hull_use"));
        public static final StreamCodec<RegistryFriendlyByteBuf, HullUse> CODEC = StreamCodec.of(
                (b, p) -> { b.writeVarInt(p.entity); b.writeFloat(p.x); b.writeFloat(p.y); b.writeFloat(p.z); b.writeFloat(p.ex); b.writeFloat(p.ey); b.writeFloat(p.ez); }, b -> new HullUse(b.readVarInt(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    /** Somebody sits in a machine on the platform of a ship's lift and wants it to go. */
    public record LiftCall(int n) implements CustomPacketPayload {
        public static final Type<LiftCall> TYPE = new Type<>(MonolithF35B.id("lift_call"));
        public static final StreamCodec<RegistryFriendlyByteBuf, LiftCall> CODEC = StreamCodec.of((b, p) -> b.writeVarInt(p.n), b -> new LiftCall(b.readVarInt()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    /** The screen of the assembly shop: a look, an order, a cancellation. */
    public record FactoryAsk(int entity, int what, String id, int n) implements CustomPacketPayload {
        public static final Type<FactoryAsk> TYPE = new Type<>(MonolithF35B.id("factory_ask"));
        public static final StreamCodec<RegistryFriendlyByteBuf, FactoryAsk> CODEC = StreamCodec.of(
                (b, p) -> { b.writeVarInt(p.entity); b.writeVarInt(p.what); b.writeUtf(p.id); b.writeVarInt(p.n); }, b -> new FactoryAsk(b.readVarInt(), b.readVarInt(), b.readUtf(64), b.readVarInt()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    public record FactoryJob(String id, int times, int left, int total) { }
    /** What lies in the pockets and in the chests round the shop, and what has been ordered. */
    public record FactoryPicture(int entity, int[] items, int[] counts, java.util.List<FactoryJob> jobs) implements CustomPacketPayload {
        public static final Type<FactoryPicture> TYPE = new Type<>(MonolithF35B.id("factory_picture"));
        public static final StreamCodec<RegistryFriendlyByteBuf, FactoryPicture> CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.entity); b.writeVarIntArray(p.items); b.writeVarIntArray(p.counts); b.writeVarInt(p.jobs.size());
            for (FactoryJob j : p.jobs) { b.writeUtf(j.id); b.writeVarInt(j.times); b.writeVarInt(j.left); b.writeVarInt(j.total); }
        }, b -> {
            int e = b.readVarInt(); int[] i = b.readVarIntArray(256), n = b.readVarIntArray(256); int k = Math.min(16, b.readVarInt());
            var l = new java.util.ArrayList<FactoryJob>();
            for (int q = 0; q < k; q++) l.add(new FactoryJob(b.readUtf(64), b.readVarInt(), b.readVarInt(), b.readVarInt()));
            return new FactoryPicture(e, i, n, l);
        });
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record FleetAsk(int what, int[] ids, int[] way) implements CustomPacketPayload {
        public static final Type<FleetAsk> TYPE = new Type<>(MonolithF35B.id("fleet_ask"));
        public static final StreamCodec<RegistryFriendlyByteBuf, FleetAsk> CODEC = StreamCodec.of(
                (b, p) -> { b.writeVarInt(p.what); b.writeVarIntArray(p.ids); b.writeVarIntArray(p.way); }, b -> new FleetAsk(b.readVarInt(), b.readVarIntArray(64), b.readVarIntArray(48)));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** One drone on the terminal. way: x, z, height of every point it is flying to. */
    public record Row(int id, int kind, float x, float y, float z, float heading, float speed, int phase, boolean starting, int auto, int leg, int arms, float hp, int[] way) { }
    public record FleetPicture(java.util.List<Row> rows) implements CustomPacketPayload {
        public static final Type<FleetPicture> TYPE = new Type<>(MonolithF35B.id("fleet_picture"));
        public static final StreamCodec<RegistryFriendlyByteBuf, FleetPicture> CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.rows.size());
            for (Row r : p.rows) {
                b.writeVarInt(r.id); b.writeByte(r.kind); b.writeFloat(r.x); b.writeFloat(r.y); b.writeFloat(r.z); b.writeFloat(r.heading); b.writeFloat(r.speed);
                b.writeByte(r.phase); b.writeBoolean(r.starting); b.writeByte(r.auto); b.writeVarInt(r.leg); b.writeVarInt(r.arms); b.writeFloat(r.hp); b.writeVarIntArray(r.way);
            }
        }, b -> {
            int n = Math.min(64, b.readVarInt());
            java.util.List<Row> l = new java.util.ArrayList<>(n);
            for (int i = 0; i < n; i++) l.add(new Row(b.readVarInt(), b.readByte(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readByte(), b.readBoolean(), b.readByte(), b.readVarInt(), b.readVarInt(), b.readFloat(), b.readVarIntArray(96)));
            return new FleetPicture(l);
        });
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** kind 0: a missile at x y z, 1: flares. */
    public record DroneShot(int id, int kind, double x, double y, double z) implements CustomPacketPayload {
        public static final Type<DroneShot> TYPE = new Type<>(MonolithF35B.id("drone_shot"));
        public static final StreamCodec<RegistryFriendlyByteBuf, DroneShot> CODEC = StreamCodec.of(
                (b, p) -> { b.writeVarInt(p.id); b.writeVarInt(p.kind); b.writeDouble(p.x); b.writeDouble(p.y); b.writeDouble(p.z); }, b -> new DroneShot(b.readVarInt(), b.readVarInt(), b.readDouble(), b.readDouble(), b.readDouble()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** @param ay height of the spot being dived at, -9999: none */
    public record DroneState(int id, double x, double y, double z, float ay, float[] vis) implements CustomPacketPayload {
        public static final Type<DroneState> TYPE = new Type<>(MonolithF35B.id("drone_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, DroneState> CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.id); b.writeDouble(p.x); b.writeDouble(p.y); b.writeDouble(p.z); b.writeFloat(p.ay);
            for (int i = 0; i < DroneEntity.COUNT; i++) b.writeFloat(p.vis[i]);
        }, b -> {
            int id = b.readVarInt();
            double x = b.readDouble(), y = b.readDouble(), z = b.readDouble();
            float ay = b.readFloat();
            float[] v = new float[DroneEntity.COUNT];
            for (int i = 0; i < v.length; i++) v[i] = b.readFloat();
            return new DroneState(id, x, y, z, ay, v);
        });
        boolean sane() { double sum = x + y + z + ay; for (float f : vis) sum += f; return Double.isFinite(sum) && Math.abs(vis[DroneEntity.SPEED]) < 220; }
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** What the crew wants done, see the constants in {@link RigEntity}: launch at x/z, missile at an entity, reload. */
    public record RigOrder(int id, int what, int a, int b) implements CustomPacketPayload {
        public static final Type<RigOrder> TYPE = new Type<>(MonolithF35B.id("rig_order"));
        public static final StreamCodec<RegistryFriendlyByteBuf, RigOrder> CODEC = StreamCodec.of(
                (b, p) -> { b.writeVarInt(p.id); b.writeInt(p.what); b.writeInt(p.a); b.writeInt(p.b); }, b -> new RigOrder(b.readVarInt(), b.readInt(), b.readInt(), b.readInt()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record TruckState(int id, double x, double y, double z, float vx, float vy, float vz, float[] vis)
            implements CustomPacketPayload {
        public static final Type<TruckState> TYPE = new Type<>(MonolithF35B.id("truck_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, TruckState> CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.id);
            b.writeDouble(p.x); b.writeDouble(p.y); b.writeDouble(p.z);
            b.writeFloat(p.vx); b.writeFloat(p.vy); b.writeFloat(p.vz);
            for (int i = 0; i < TruckEntity.COUNT; i++) b.writeFloat(p.vis[i]);
        }, b -> {
            int id = b.readVarInt();
            double x = b.readDouble(), y = b.readDouble(), z = b.readDouble();
            float vx = b.readFloat(), vy = b.readFloat(), vz = b.readFloat();
            float[] v = new float[TruckEntity.COUNT];
            for (int i = 0; i < v.length; i++) v[i] = b.readFloat();
            return new TruckState(id, x, y, z, vx, vy, vz, v);
        });

        boolean sane() {
            double sum = x + y + z + vx + vy + vz;
            for (float f : vis) sum += f;
            return Double.isFinite(sum) && Math.abs(vx) < 60 && Math.abs(vy) < 120 && Math.abs(vz) < 60;
        }
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Fire mission: x and z of every target, and how many rockets to spend on them. rounds = -1 or -2 asks for another pod instead. */
    public record TruckOrder(int id, int rounds, int[] xz) implements CustomPacketPayload {
        public static final Type<TruckOrder> TYPE = new Type<>(MonolithF35B.id("truck_order"));
        public static final StreamCodec<RegistryFriendlyByteBuf, TruckOrder> CODEC = StreamCodec.of(
                (b, p) -> { b.writeVarInt(p.id); b.writeInt(p.rounds); b.writeVarIntArray(p.xz); }, b -> new TruckOrder(b.readVarInt(), b.readInt(), b.readVarIntArray(80)));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Something very large went off. Clients draw it, shake and hear it as late as sound travels. */
    /** A stun grenade went off: how much of its light reached these eyes and how much of its noise these ears, 0 to 1. */
    public record Flash(float light, float noise) implements CustomPacketPayload {
        public static final Type<Flash> TYPE = new Type<>(MonolithF35B.id("flash"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Flash> CODEC = StreamCodec.of((b, p) -> { b.writeFloat(p.light); b.writeFloat(p.noise); }, b -> new Flash(b.readFloat(), b.readFloat()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record Blast(double x, double y, double z, int kind) implements CustomPacketPayload {
        public static final Type<Blast> TYPE = new Type<>(MonolithF35B.id("blast"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Blast> CODEC = StreamCodec.of(
                (b, p) -> { b.writeDouble(p.x); b.writeDouble(p.y); b.writeDouble(p.z); b.writeVarInt(p.kind); }, b -> new Blast(b.readDouble(), b.readDouble(), b.readDouble(), b.readVarInt()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** What the S-400 sees, relative to the launcher: ids, then x, y, z of each. */
    public record RadarPicture(int[] id, float[] at) implements CustomPacketPayload {
        public static final Type<RadarPicture> TYPE = new Type<>(MonolithF35B.id("radar_picture"));
        public static final StreamCodec<RegistryFriendlyByteBuf, RadarPicture> CODEC = StreamCodec.of(
                (b, p) -> { b.writeVarIntArray(p.id); for (float f : p.at) b.writeFloat(f); },
                b -> { int[] i = b.readVarIntArray(256); float[] f = new float[i.length * 3]; for (int k = 0; k < f.length; k++) f[k] = b.readFloat(); return new RadarPicture(i, f); });
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** A vehicle lost its electronics for so many ticks. */
    public record Jammed(int id, int ticks) implements CustomPacketPayload {
        public static final Type<Jammed> TYPE = new Type<>(MonolithF35B.id("jammed"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Jammed> CODEC = StreamCodec.of((b, p) -> { b.writeVarInt(p.id); b.writeVarInt(p.ticks); }, b -> new Jammed(b.readVarInt(), b.readVarInt()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Where the carrier is, where its landing path points and how it moves, for whoever flies. */
    public record DeckCue(int id, double x, double y, double z, float yaw, float vx, float vz) implements CustomPacketPayload {
        public static final Type<DeckCue> TYPE = new Type<>(MonolithF35B.id("deck_cue"));
        public static final StreamCodec<RegistryFriendlyByteBuf, DeckCue> CODEC = StreamCodec.of((b, p) -> { b.writeVarInt(p.id); b.writeDouble(p.x); b.writeDouble(p.y); b.writeDouble(p.z); b.writeFloat(p.yaw); b.writeFloat(p.vx); b.writeFloat(p.vz); },
                b -> new DeckCue(b.readVarInt(), b.readDouble(), b.readDouble(), b.readDouble(), b.readFloat(), b.readFloat(), b.readFloat()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Somebody jams what this player is looking through, 0..1. */
    public record Noise(float level) implements CustomPacketPayload {
        public static final Type<Noise> TYPE = new Type<>(MonolithF35B.id("noise"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Noise> CODEC = StreamCodec.of((b, p) -> b.writeFloat(p.level), b -> new Noise(b.readFloat()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Trigger pulled; the server checks the autoloader and the ammunition. */
    public record TankFire(int id, int shell) implements CustomPacketPayload {
        public static final Type<TankFire> TYPE = new Type<>(MonolithF35B.id("tank_fire"));
        public static final StreamCodec<RegistryFriendlyByteBuf, TankFire> CODEC =
                StreamCodec.of((b, p) -> { b.writeVarInt(p.id); b.writeVarInt(p.shell); }, b -> new TankFire(b.readVarInt(), b.readVarInt()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** A helicopter's rocket or missile with the target its seeker holds (or -1) and the spot under the crosshair; or one of the orders of HeliEntity. */
    public record HeliFire(int id, int what, int target, double x, double y, double z) implements CustomPacketPayload {
        public static final Type<HeliFire> TYPE = new Type<>(MonolithF35B.id("heli_fire"));
        public static final StreamCodec<RegistryFriendlyByteBuf, HeliFire> CODEC = StreamCodec.of(
                (b, p) -> { b.writeVarInt(p.id); b.writeVarInt(p.what); b.writeInt(p.target); b.writeDouble(p.x); b.writeDouble(p.y); b.writeDouble(p.z); },
                b -> new HeliFire(b.readVarInt(), b.readVarInt(), b.readInt(), b.readDouble(), b.readDouble(), b.readDouble()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Trigger of a shoulder-launched missile: the locked target, or -1 and a point. */
    /** The grenade launcher in the hand: 0 the trigger, 1 to 4 a grenade of that kind into the cylinder, 9 of any kind, -1 everything out again. */
    public record Gun(int what) implements CustomPacketPayload {
        public static final Type<Gun> TYPE = new Type<>(MonolithF35B.id("gun"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Gun> CODEC = StreamCodec.of((b, p) -> b.writeInt(p.what), b -> new Gun(b.readInt()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    /** @param target what it holds, -1: only the point  @param flat straight at it and not from above */
    public record ArmsFire(int target, double x, double y, double z, boolean flat) implements CustomPacketPayload {
        public static final Type<ArmsFire> TYPE = new Type<>(MonolithF35B.id("arms_fire"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ArmsFire> CODEC = StreamCodec.of(
                (b, p) -> { b.writeInt(p.target); b.writeDouble(p.x); b.writeDouble(p.y); b.writeDouble(p.z); b.writeBoolean(p.flat); }, b -> new ArmsFire(b.readInt(), b.readDouble(), b.readDouble(), b.readDouble(), b.readBoolean()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    /** The eye of a launcher is on something: whose is it (0), it is taking hold (1), it has it (2). Those who sit in it hear of that. */
    public record ArmsAim(int target, int state) implements CustomPacketPayload {
        public static final Type<ArmsAim> TYPE = new Type<>(MonolithF35B.id("arms_aim"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ArmsAim> CODEC = StreamCodec.of((b, p) -> { b.writeInt(p.target); b.writeByte(p.state); }, b -> new ArmsAim(b.readInt(), b.readByte()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** The garrison menu. */
    public record GarrisonOrder(int id, int action, boolean hostile, int size, int radius, boolean crew, String army, String kit, int marchers, boolean ride) implements CustomPacketPayload {
        public static final Type<GarrisonOrder> TYPE = new Type<>(MonolithF35B.id("garrison_order"));
        public static final StreamCodec<RegistryFriendlyByteBuf, GarrisonOrder> CODEC = StreamCodec.of(
                (b, p) -> { b.writeVarInt(p.id); b.writeVarInt(p.action); b.writeBoolean(p.hostile); b.writeVarInt(p.size); b.writeVarInt(p.radius); b.writeBoolean(p.crew); b.writeUtf(p.army, 16); b.writeUtf(p.kit, 16); b.writeVarInt(p.marchers); b.writeBoolean(p.ride); },
                b -> new GarrisonOrder(b.readVarInt(), b.readVarInt(), b.readBoolean(), b.readVarInt(), b.readVarInt(), b.readBoolean(), b.readUtf(16), b.readUtf(16), b.isReadable() ? b.readVarInt() : 0, b.isReadable() && b.readBoolean()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** A blow the driver's client has to add to its own simulation: newton seconds, and where, from the centre of gravity. */
    public record Shove(int id, float jx, float jy, float jz, float rx, float ry, float rz) implements CustomPacketPayload {
        public static final Type<Shove> TYPE = new Type<>(MonolithF35B.id("shove"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Shove> CODEC = StreamCodec.of(
                (b, p) -> { b.writeVarInt(p.id); b.writeFloat(p.jx); b.writeFloat(p.jy); b.writeFloat(p.jz); b.writeFloat(p.rx); b.writeFloat(p.ry); b.writeFloat(p.rz); },
                b -> new Shove(b.readVarInt(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    /** The driver lets the tow rope go. */
    public record Unhook(int id) implements CustomPacketPayload {
        public static final Type<Unhook> TYPE = new Type<>(MonolithF35B.id("unhook"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Unhook> CODEC = StreamCodec.of((b, p) -> b.writeVarInt(p.id), b -> new Unhook(b.readVarInt()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** To the next free seat of the vehicle I sit in (seat < 0), or out of it from a seat without controls. */
    public record CrewSeat(int id, int seat) implements CustomPacketPayload {
        public static final Type<CrewSeat> TYPE = new Type<>(MonolithF35B.id("crew_seat"));
        public static final StreamCodec<RegistryFriendlyByteBuf, CrewSeat> CODEC =
                StreamCodec.of((b, p) -> { b.writeVarInt(p.id); b.writeVarInt(p.seat + 2); }, b -> new CrewSeat(b.readVarInt(), b.readVarInt() - 2));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Somebody other than the driver works a station: the spot under his crosshair, what he holds down and the weapon he has chosen. */
    public record CrewAim(int id, int station, double x, double y, double z, int bits) implements CustomPacketPayload {
        public static final Type<CrewAim> TYPE = new Type<>(MonolithF35B.id("crew_aim"));
        public static final StreamCodec<RegistryFriendlyByteBuf, CrewAim> CODEC = StreamCodec.of(
                (b, p) -> { b.writeVarInt(p.id); b.writeVarInt(p.station); b.writeDouble(p.x); b.writeDouble(p.y); b.writeDouble(p.z); b.writeVarInt(p.bits); },
                b -> new CrewAim(b.readVarInt(), b.readVarInt(), b.readDouble(), b.readDouble(), b.readDouble(), b.readVarInt()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    private static void registerCrew() {
        PayloadTypeRegistry.playC2S().register(CrewSeat.TYPE, CrewSeat.CODEC);
        PayloadTypeRegistry.playC2S().register(CrewAim.TYPE, CrewAim.CODEC);
        com.monolith.f35b.net.Hands.on(CrewSeat.TYPE, (p, ctx) -> {
            if (com.monolith.f35b.life.Life.down(ctx.player())) return;
            if (!(ctx.player().getVehicle() instanceof com.monolith.f35b.entity.Seats.Host h) || ctx.player().getVehicle().getId() != p.id()) return;
            if (p.seat() == -1) h.seats().next(ctx.player());
            else if (p.seat() >= 0) h.seats().to(ctx.player(), p.seat());
            else if (p.seat() == -2) h.stepOut(ctx.player());
        });
        com.monolith.f35b.net.Hands.on(CrewAim.TYPE, (p, ctx) -> {
            if (ctx.player().getVehicle() instanceof com.monolith.f35b.entity.Seats.Host h && ctx.player().getVehicle().getId() == p.id())
                h.seats().report(ctx.player(), p.station(), p.x(), p.y(), p.z(), p.bits());
        });
    }

    private static void registerTank() {
        registerCrew();
        PayloadTypeRegistry.playS2C().register(Shove.TYPE, Shove.CODEC);
        PayloadTypeRegistry.playC2S().register(Unhook.TYPE, Unhook.CODEC);
        com.monolith.f35b.net.Hands.on(Unhook.TYPE, (p, ctx) -> {
            if (ctx.player().getVehicle() instanceof com.monolith.f35b.entity.HeliEntity he && he.getId() == p.id() && com.monolith.f35b.entity.LashEntity.count(he) == 0 && com.monolith.f35b.entity.Sling.key(he, ctx.player())) return;      // the hook under a helicopter
            if (com.monolith.f35b.entity.LashEntity.release(ctx.player())) return;
            if (ctx.player().getVehicle() instanceof com.monolith.f35b.entity.Heavy h && h.self().getId() == p.id()) for (int i = 0; i < 2; i++) { var r = h.solid().rope(i); if (r != null) r.let(!r.winch); }
        });
        PayloadTypeRegistry.playC2S().register(ArmsFire.TYPE, ArmsFire.CODEC);
        PayloadTypeRegistry.playC2S().register(Gun.TYPE, Gun.CODEC);
        com.monolith.f35b.net.Hands.on(Gun.TYPE, (p, ctx) -> { if (com.monolith.f35b.life.Life.down(ctx.player())) return; if (p.what() == 0) com.monolith.f35b.item.BulldogItem.fire(ctx.player()); else com.monolith.f35b.item.BulldogItem.load(ctx.player(), p.what() == 9 ? 0 : p.what()); });
        PayloadTypeRegistry.playC2S().register(GarrisonOrder.TYPE, GarrisonOrder.CODEC);
        com.monolith.f35b.net.Hands.on(ArmsFire.TYPE, (p, ctx) -> { if (!com.monolith.f35b.life.Life.down(ctx.player())) com.monolith.f35b.item.LauncherItem.fire(ctx.player(), p.target(), new net.minecraft.world.phys.Vec3(p.x(), p.y(), p.z()), p.flat()); });
        PayloadTypeRegistry.playC2S().register(ArmsAim.TYPE, ArmsAim.CODEC);
        com.monolith.f35b.net.Hands.on(ArmsAim.TYPE, (p, ctx) -> { if (!com.monolith.f35b.life.Life.down(ctx.player())) com.monolith.f35b.item.LauncherItem.aim(ctx.player(), p.target(), p.state()); });
        com.monolith.f35b.net.Hands.on(GarrisonOrder.TYPE, (p, ctx) -> {
            if (ctx.player().level().getEntity(p.id()) instanceof com.monolith.f35b.entity.GarrisonEntity g) g.order(ctx.player(), p.action(), p.hostile(), p.size(), p.radius(), p.crew(), p.army(), p.kit(), p.marchers(), p.ride());
        });
        PayloadTypeRegistry.playC2S().register(TankState.TYPE, TankState.CODEC);
        PayloadTypeRegistry.playC2S().register(TankFire.TYPE, TankFire.CODEC);
        PayloadTypeRegistry.playS2C().register(Blast.TYPE, Blast.CODEC); Din.init();
        PayloadTypeRegistry.playS2C().register(Flash.TYPE, Flash.CODEC);
        PayloadTypeRegistry.playS2C().register(Jammed.TYPE, Jammed.CODEC);
        PayloadTypeRegistry.playS2C().register(DeckCue.TYPE, DeckCue.CODEC);
        PayloadTypeRegistry.playS2C().register(Noise.TYPE, Noise.CODEC);
        PayloadTypeRegistry.playS2C().register(RadarPicture.TYPE, RadarPicture.CODEC);
        PayloadTypeRegistry.playC2S().register(TruckState.TYPE, TruckState.CODEC);
        PayloadTypeRegistry.playC2S().register(TruckOrder.TYPE, TruckOrder.CODEC);
        PayloadTypeRegistry.playS2C().register(FleetPicture.TYPE, FleetPicture.CODEC);
        PayloadTypeRegistry.playS2C().register(FactoryPicture.TYPE, FactoryPicture.CODEC);
        PayloadTypeRegistry.playC2S().register(RunAsk.TYPE, RunAsk.CODEC);
        PayloadTypeRegistry.playS2C().register(RunSay.TYPE, RunSay.CODEC);
        com.monolith.f35b.net.Hands.on(RunAsk.TYPE, (p, ctx) -> { if (ctx.player().level().getEntity(p.id()) instanceof AircraftEntity jet && jet.getControllingPassenger() == ctx.player() && jet.distanceToSqr(p.x(), jet.getY(), p.z()) < (p.kind() == 1 ? 2.56e8 : 3600)) com.monolith.f35b.entity.Runs.ask(ctx.player(), jet, p.x(), p.z(), p.dx(), p.dz(), p.need(), p.half(), p.kind() == 1 ? 1 : 0); });      // the run it stands on, or a strip within sixteen kilometres that it is to land on
        PayloadTypeRegistry.playC2S().register(AutoPlan.TYPE, AutoPlan.CODEC);
        PayloadTypeRegistry.playS2C().register(AutoPlan.TYPE, AutoPlan.CODEC);
        com.monolith.f35b.net.Hands.on(AutoPlan.TYPE, (p, ctx) -> { if (ctx.player().level().getEntity(p.id()) instanceof AircraftEntity jet && jet.getControllingPassenger() == ctx.player()) jet.plan(p); });
        PayloadTypeRegistry.playC2S().register(LiftCall.TYPE, LiftCall.CODEC);
        com.monolith.f35b.net.Hands.on(LiftCall.TYPE, (p, ctx) -> {
            var d = ctx.player().getVehicle() instanceof com.monolith.f35b.entity.Heavy h && h.self().getControllingPassenger() == ctx.player() ? com.monolith.f35b.entity.Doors.lifted(h) : null;
            if (d != null) com.monolith.f35b.entity.Doors.lift(ctx.player(), d.ship(), d.n());
        });
        PayloadTypeRegistry.playC2S().register(HullHit.TYPE, HullHit.CODEC); com.monolith.f35b.net.Hands.on(HullHit.TYPE, (p, ctx) -> com.monolith.f35b.entity.Doors.strike(ctx.player(), p.entity(), new com.monolith.f35b.physics.V3(p.x(), p.y(), p.z()), new com.monolith.f35b.physics.V3(p.ex(), p.ey(), p.ez())));
        PayloadTypeRegistry.playC2S().register(HullUse.TYPE, HullUse.CODEC); com.monolith.f35b.entity.Trunks.init();
        PayloadTypeRegistry.playC2S().register(SeatUse.TYPE, SeatUse.CODEC);
        com.monolith.f35b.net.Hands.on(SeatUse.TYPE, (p, ctx) -> com.monolith.f35b.entity.Doors.take(ctx.player(), p.entity(), p.seat(), new com.monolith.f35b.physics.V3(p.ex(), p.ey(), p.ez())));
        com.monolith.f35b.net.Hands.on(HullUse.TYPE, (p, ctx) -> com.monolith.f35b.entity.Doors.use(ctx.player(), p.entity(), new com.monolith.f35b.physics.V3(p.x(), p.y(), p.z()), new com.monolith.f35b.physics.V3(p.ex(), p.ey(), p.ez())));
        PayloadTypeRegistry.playC2S().register(FactoryAsk.TYPE, FactoryAsk.CODEC);
        com.monolith.f35b.net.Hands.on(FactoryAsk.TYPE, (p, ctx) -> com.monolith.f35b.entity.FactoryEntity.ask(ctx.player(), p.entity(), p.what(), p.id(), p.n()));
        PayloadTypeRegistry.playC2S().register(FleetAsk.TYPE, FleetAsk.CODEC);
        com.monolith.f35b.net.Hands.on(FleetAsk.TYPE, (p, ctx) -> com.monolith.f35b.entity.Fleet.ask(ctx.player(), p.what(), p.ids(), p.way()));
        PayloadTypeRegistry.playC2S().register(DroneShot.TYPE, DroneShot.CODEC);
        com.monolith.f35b.net.Hands.on(DroneShot.TYPE, (p, ctx) -> {
            if (!(ctx.player().level().getEntity(p.id()) instanceof DroneEntity t) || t.getControllingPassenger() != ctx.player() || !Double.isFinite(p.x() + p.y() + p.z())) return;
            if (p.kind() == 1) t.flare(); else t.shoot(new net.minecraft.world.phys.Vec3(p.x(), p.y(), p.z()));
        });
        PayloadTypeRegistry.playC2S().register(DroneRoute.TYPE, DroneRoute.CODEC);
        com.monolith.f35b.net.Hands.on(DroneRoute.TYPE, (p, ctx) -> {
            if (!(ctx.player().level().getEntity(p.id()) instanceof DroneEntity t) || t.getControllingPassenger() != ctx.player() || p.way().length % 3 != 0) return;
            int[] way = p.way();
            for (int i = 2; i < way.length; i += 3) way[i] = Math.max(t.spec.copter() ? 3 : 4, Math.min(400, way[i]));
            t.program = way;
            if (p.swarm() && way.length >= 3) t.swarm(ctx.player(), way);
        });
        PayloadTypeRegistry.playC2S().register(DroneState.TYPE, DroneState.CODEC);
        com.monolith.f35b.net.Hands.on(DroneState.TYPE, (p, ctx) -> {
            var player = ctx.player();
            if (!(player.level().getEntity(p.id()) instanceof DroneEntity t)) return;
            if (t.getControllingPassenger() != player || !p.sane() || Tracks.far(player, t, p.x(), p.y(), p.z(), 60)) return;
            t.adopt(p.vis());
            t.ay = p.ay() < -9000 ? Double.NaN : p.ay();
            V3 at = com.monolith.f35b.entity.Lap.near(t, p.x(), p.y(), p.z());
            t.follow(at.x, at.y, at.z);
            Tracks.told(player, t);
        });
        PayloadTypeRegistry.playC2S().register(RigState.TYPE, RigState.CODEC);
        PayloadTypeRegistry.playC2S().register(RigOrder.TYPE, RigOrder.CODEC);
        com.monolith.f35b.net.Hands.on(RigState.TYPE, (p, ctx) -> {
            var player = ctx.player();
            if (!(player.level().getEntity(p.id()) instanceof RigEntity t)) return;
            if (t.getControllingPassenger() != player || !p.sane() || Tracks.far(player, t, p.x(), p.y(), p.z(), 40)) return;
            t.adopt(p.vis(), false);
            t.st.vel = new V3(p.vx(), p.vy(), p.vz());
            t.st.pos = com.monolith.f35b.entity.Lap.near(t, p.x(), p.y(), p.z());
            t.applyToEntity();
            Tracks.told(player, t);
        });
        com.monolith.f35b.net.Hands.on(RigOrder.TYPE, (p, ctx) -> {
            if (ctx.player().level().getEntity(p.id()) instanceof RigEntity t && t.seats().acts(com.monolith.f35b.entity.Seats.GUNNER) == ctx.player()) t.order(ctx.player(), p.what(), p.a(), p.b());
        });
        com.monolith.f35b.net.Hands.on(TruckState.TYPE, (p, ctx) -> {
            var player = ctx.player();
            if (!(player.level().getEntity(p.id()) instanceof TruckEntity t)) return;
            if (t.getControllingPassenger() != player || !p.sane() || Tracks.far(player, t, p.x(), p.y(), p.z(), 40)) return;
            t.adopt(p.vis(), false);
            t.st.vel = new V3(p.vx(), p.vy(), p.vz());
            t.st.pos = com.monolith.f35b.entity.Lap.near(t, p.x(), p.y(), p.z());
            t.applyToEntity();
            Tracks.told(player, t);
        });
        com.monolith.f35b.net.Hands.on(TruckOrder.TYPE, (p, ctx) -> {
            if (p.xz().length > 80) return;
            if (ctx.player().level().getEntity(p.id()) instanceof com.monolith.f35b.entity.MapFire m && ctx.player().getVehicle() == m) { m.mapFire(ctx.player(), p.xz()); return; }
            if (ctx.player().level().getEntity(p.id()) instanceof com.monolith.f35b.entity.FleetTank f && f.seats().acts(com.monolith.f35b.entity.Seats.GUNNER) == ctx.player() && p.xz().length == 3) { f.mission(p.xz()[0], p.xz()[1], p.rounds() == 1, p.xz()[2]); return; }
            if (!(ctx.player().level().getEntity(p.id()) instanceof TruckEntity t) || t.seats().acts(com.monolith.f35b.entity.Seats.GUNNER) != ctx.player()) return;
            if (p.rounds() < 0) t.swapPod(-1 - p.rounds()); else t.order(p.xz(), Math.min(6, p.rounds()));
        });
        PayloadTypeRegistry.playC2S().register(HeliState.TYPE, HeliState.CODEC);
        com.monolith.f35b.net.Hands.on(HeliState.TYPE, (p, ctx) -> {
            var player = ctx.player();
            if (!(player.level().getEntity(p.id()) instanceof HeliEntity t)) return;
            if (t.getControllingPassenger() != player || !p.sane() || Tracks.far(player, t, p.x(), p.y(), p.z(), 80)) return;
            t.adopt(p.vis(), false);
            t.st.vel = new V3(p.vx(), p.vy(), p.vz());
            t.st.pos = com.monolith.f35b.entity.Lap.near(t, p.x(), p.y(), p.z());
            t.applyToEntity();
            Tracks.told(player, t);
            com.monolith.f35b.physics.Ahead.wake(t, p.vx(), p.vz());
        });
        com.monolith.f35b.net.Hands.on(TankState.TYPE, (p, ctx) -> {
            var player = ctx.player();
            if (!(player.level().getEntity(p.id()) instanceof TankEntity t)) return;
            if (t.getControllingPassenger() != player || !p.sane() || Tracks.far(player, t, p.x(), p.y(), p.z(), 40)) return;
            t.adopt(p.vis(), false);
            t.st.vel = new V3(p.vx(), p.vy(), p.vz());
            t.st.pos = com.monolith.f35b.entity.Lap.near(t, p.x(), p.y(), p.z());
            t.applyToEntity();
            Tracks.told(player, t);
        });
        PayloadTypeRegistry.playC2S().register(LunState.TYPE, LunState.CODEC);
        PayloadTypeRegistry.playC2S().register(LunOrder.TYPE, LunOrder.CODEC);
        com.monolith.f35b.net.Hands.on(LunState.TYPE, (p, ctx) -> {
            var player = ctx.player();
            if (!(player.level().getEntity(p.id()) instanceof LunEntity t)) return;
            if (t.getControllingPassenger() != player || !p.sane() || Tracks.far(player, t, p.x(), p.y(), p.z(), 80)) return;
            t.adopt(p.vis(), false);
            t.st.vel = new V3(p.vx(), p.vy(), p.vz());
            t.st.pos = com.monolith.f35b.entity.Lap.near(t, p.x(), p.y(), p.z());
            t.applyToEntity();
            Tracks.told(player, t);
        });
        PayloadTypeRegistry.playC2S().register(ShipState.TYPE, ShipState.CODEC);
        com.monolith.f35b.net.Hands.on(ShipState.TYPE, (p, ctx) -> {
            var player = ctx.player();
            if (!(player.level().getEntity(p.id()) instanceof com.monolith.f35b.entity.ShipEntity t)) return;
            if (t.getControllingPassenger() != player || !p.sane() || Tracks.far(player, t, p.x(), p.y(), p.z(), 80)) return;
            t.adopt(p.vis(), false);
            t.st.vel = new V3(p.vx(), p.vy(), p.vz());
            t.st.pos = com.monolith.f35b.entity.Lap.near(t, p.x(), p.y(), p.z());
            t.applyToEntity();
            Tracks.told(player, t);
        });
        com.monolith.f35b.net.Hands.on(LunOrder.TYPE, (p, ctx) -> {
            if (ctx.player().level().getEntity(p.id()) instanceof com.monolith.f35b.entity.ShipEntity s && Double.isFinite(p.x() + p.y() + p.z())) { s.order(ctx.player(), p.what(), p.target(), new net.minecraft.world.phys.Vec3(p.x(), p.y(), p.z())); return; }
            if (!(ctx.player().level().getEntity(p.id()) instanceof LunEntity t) || !Double.isFinite(p.x() + p.y() + p.z())) return;
            if (p.what() == LunEntity.BOARD) t.board(ctx.player());
            else if (t.seats().acts(com.monolith.f35b.entity.Seats.GUNNER) == ctx.player()) t.launch(p.target() < 0 ? null : ctx.player().level().getEntity(p.target()), new net.minecraft.world.phys.Vec3(p.x(), p.y(), p.z()));
        });
        PayloadTypeRegistry.playC2S().register(HeliFire.TYPE, HeliFire.CODEC);
        com.monolith.f35b.net.Hands.on(HeliFire.TYPE, (p, ctx) -> {
            if (!(ctx.player().level().getEntity(p.id()) instanceof HeliEntity h) || !h.hasPassenger(ctx.player()) || !Double.isFinite(p.x() + p.y() + p.z())) return;
            boolean pilot = h.getControllingPassenger() == ctx.player(), guns = h.gunner() == ctx.player();
            if (p.what() == HeliEntity.ORDER) { if (pilot) h.order(); return; }
            if (Jam.on(h)) return;
            if (p.what() == HeliEntity.FLARE) { if (pilot || guns) h.flare(); }
            else if (guns) h.launch(p.what(), p.target() < 0 ? null : ctx.player().level().getEntity(p.target()), new net.minecraft.world.phys.Vec3(p.x(), p.y(), p.z()));
        });
        com.monolith.f35b.net.Hands.on(TankFire.TYPE, (p, ctx) -> {
            if (ctx.player().getVehicle() != null && Jam.on(ctx.player().getVehicle())) return;
            if (ctx.player().level().getEntity(p.id()) instanceof AircraftEntity a) {
                boolean flares = (p.shell() & 15) == AircraftEntity.FLARES;
                if (a.seats().acts(com.monolith.f35b.entity.Seats.GUNNER) == ctx.player() || flares && a.getControllingPassenger() == ctx.player()) a.release(ctx.player(), p.shell() & 15, (p.shell() >> 4) - 1);     // slot, target + 1
                return;
            }
            if (ctx.player().level().getEntity(p.id()) instanceof TankEntity t && t.hasPassenger(ctx.player())) t.pull(ctx.player(), p.shell());
        });
    }

    /** A key of the armour. */
    public record SuitAct(int what) implements CustomPacketPayload {
        public static final Type<SuitAct> TYPE = new Type<>(MonolithF35B.id("suit_act"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SuitAct> CODEC = StreamCodec.of((b, p) -> b.writeVarInt(p.what), b -> new SuitAct(b.readVarInt()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    /** One line of the commander's list. */
    public record Man(java.util.UUID id, String name, int rank, String flag, boolean chevron, boolean barred) { }
    public record Roster(java.util.List<Man> men) implements CustomPacketPayload {
        public static final Type<Roster> TYPE = new Type<>(MonolithF35B.id("roster"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Roster> CODEC = StreamCodec.of((b, p) -> { b.writeVarInt(p.men.size()); for (Man m : p.men) { b.writeUUID(m.id); b.writeUtf(m.name); b.writeVarInt(m.rank); b.writeUtf(m.flag); b.writeBoolean(m.chevron); b.writeBoolean(m.barred); } },
                b -> { int n = Math.min(1000, b.readVarInt()); java.util.List<Man> l = new java.util.ArrayList<>(n); for (int i = 0; i < n; i++) l.add(new Man(b.readUUID(), b.readUtf(), b.readVarInt(), b.readUtf(), b.readBoolean(), b.readBoolean())); return new Roster(l); });
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    /** The commander gives a rank or bars a chevron, see {@link com.monolith.f35b.suit.Staff}. */
    public record StaffOrder(java.util.UUID who, int what, int n) implements CustomPacketPayload {
        public static final Type<StaffOrder> TYPE = new Type<>(MonolithF35B.id("staff_order"));
        public static final StreamCodec<RegistryFriendlyByteBuf, StaffOrder> CODEC = StreamCodec.of((b, p) -> { b.writeUUID(p.who); b.writeVarInt(p.what); b.writeVarInt(p.n); }, b -> new StaffOrder(b.readUUID(), b.readVarInt(), b.readVarInt()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    /** The own picture for the sleeve, the own flag or that of a base, see Staff; empty: take it off. */
    public record ChevronPick(int what, int base, byte[] picture) implements CustomPacketPayload {
        public static final Type<ChevronPick> TYPE = new Type<>(MonolithF35B.id("chevron_pick"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ChevronPick> CODEC = StreamCodec.of((b, p) -> { b.writeVarInt(p.what); b.writeVarInt(p.base); b.writeByteArray(p.picture); }, b -> new ChevronPick(b.readVarInt(), b.readVarInt(), b.readByteArray(com.monolith.f35b.suit.Look.BYTES)));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    /** The paint shop: what the driver wants on his vehicle. */
    public record PaintPick(int id, String flag, String camo, int all) implements CustomPacketPayload {
        public static final Type<PaintPick> TYPE = new Type<>(MonolithF35B.id("paint_pick"));
        public static final StreamCodec<RegistryFriendlyByteBuf, PaintPick> CODEC = StreamCodec.of((b, p) -> { b.writeVarInt(p.id); b.writeUtf(p.flag, 16); b.writeUtf(p.camo, 40); b.writeByte(p.all); }, b -> new PaintPick(b.readVarInt(), b.readUtf(16), b.readUtf(40), b.readByte()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    /** The choice of a soldier: flag, camouflage, armband. */
    public record LookPick(com.monolith.f35b.suit.Look look) implements CustomPacketPayload {
        public static final Type<LookPick> TYPE = new Type<>(MonolithF35B.id("look_pick"));
        public static final StreamCodec<RegistryFriendlyByteBuf, LookPick> CODEC = StreamCodec.of((b, p) -> com.monolith.f35b.suit.Look.STREAM.encode(b, p.look), b -> new LookPick(com.monolith.f35b.suit.Look.STREAM.decode(b)));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    /** The cloak: on and how long it lasts (-1 for ever), or off and how long it rests. */
    /** The answer to {@link com.monolith.f35b.suit.Gears#HERE}: what we send reaches the game now. A server that asks for a password holds everything back until it is right. */
    public record Heard() implements CustomPacketPayload {
        public static final Type<Heard> TYPE = new Type<>(MonolithF35B.id("heard"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Heard> CODEC = StreamCodec.of((b, p) -> { }, b -> new Heard());
        @Override public Type<Heard> type() { return TYPE; }
    }
    public record SuitState(boolean on, int ticks, int shield, int pulse, int medic, int energy) implements CustomPacketPayload {
        public static final Type<SuitState> TYPE = new Type<>(MonolithF35B.id("suit_state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SuitState> CODEC = StreamCodec.of((b, p) -> { b.writeBoolean(p.on); b.writeInt(p.ticks); b.writeVarInt(p.shield); b.writeVarInt(p.pulse); b.writeVarInt(p.medic); b.writeVarInt(p.energy); },
                b -> new SuitState(b.readBoolean(), b.readInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt()));
        public static final SuitState NONE = new SuitState(false, 0, 0, 0, 0, 0);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void registerCommon() {
        PayloadTypeRegistry.playC2S().register(SuitAct.TYPE, SuitAct.CODEC);
        PayloadTypeRegistry.playS2C().register(SuitState.TYPE, SuitState.CODEC);
        PayloadTypeRegistry.playS2C().register(Heard.TYPE, Heard.CODEC);
        PayloadTypeRegistry.playC2S().register(LookPick.TYPE, LookPick.CODEC);
        PayloadTypeRegistry.playS2C().register(Roster.TYPE, Roster.CODEC);
        PayloadTypeRegistry.playC2S().register(StaffOrder.TYPE, StaffOrder.CODEC);
        PayloadTypeRegistry.playC2S().register(ChevronPick.TYPE, ChevronPick.CODEC);
        PayloadTypeRegistry.playC2S().register(PaintPick.TYPE, PaintPick.CODEC);
        com.monolith.f35b.net.Hands.on(PaintPick.TYPE, (p, ctx) -> com.monolith.f35b.suit.Livery.paint(ctx.player(), p.id(), p.flag(), p.camo(), p.all()));
        com.monolith.f35b.net.Hands.on(StaffOrder.TYPE, (p, ctx) -> com.monolith.f35b.suit.Staff.order(ctx.player(), p.who(), p.what(), p.n()));
        com.monolith.f35b.net.Hands.on(ChevronPick.TYPE, (p, ctx) -> com.monolith.f35b.suit.Staff.sew(ctx.player(), p.what(), p.base(), p.picture()));
        com.monolith.f35b.net.Hands.on(LookPick.TYPE, (p, ctx) -> com.monolith.f35b.suit.Staff.look(ctx.player(), p.look().clean()));
        com.monolith.f35b.net.Hands.on(SuitAct.TYPE, (p, ctx) -> com.monolith.f35b.suit.Gears.act(ctx.player(), p.what()));
        registerTank();
        registerPickup();
        PayloadTypeRegistry.playC2S().register(JetState.TYPE, JetState.CODEC);
        PayloadTypeRegistry.playC2S().register(LeaveJet.TYPE, LeaveJet.CODEC);

        com.monolith.f35b.net.Hands.on(JetState.TYPE, (p, ctx) -> {
            var player = ctx.player();
            if (!(player.level().getEntity(p.id()) instanceof AircraftEntity jet)) return;
            if (jet.getControllingPassenger() != player || !p.sane()) return;   // only the pilot may drive
            if (Tracks.far(player, jet, p.x(), p.y(), p.z(), 200)) return;     // and not teleport
            jet.adopt(p.vis());
            jet.st.vel = new V3(p.vx(), p.vy(), p.vz());
            jet.st.pos = com.monolith.f35b.entity.Lap.near(jet, p.x(), p.y(), p.z());
            jet.applyToEntity();
            Tracks.told(player, jet);
            double ws = com.monolith.f35b.physics.FlightModel.worldScale(jet.st.vel.len());
            com.monolith.f35b.physics.Ahead.wake(jet, p.vx() * ws, p.vz() * ws);                                       // and the land ahead is made before he is there
        });
        com.monolith.f35b.net.Hands.on(LeaveJet.TYPE, (p, ctx) -> {
            if (com.monolith.f35b.life.Life.down(ctx.player())) return;
            if (ctx.player().level().getEntity(p.id()) instanceof AircraftEntity jet) jet.letPilotOut(ctx.player(), p.eject());
            else if (ctx.player().level().getEntity(p.id()) instanceof TankEntity t) t.letOut(ctx.player(), p.eject());
            else if (ctx.player().level().getEntity(p.id()) instanceof HeliEntity h) h.letOut(ctx.player(), p.eject());
            else if (ctx.player().level().getEntity(p.id()) instanceof LunEntity h) h.letOut(ctx.player(), p.eject());
            else if (ctx.player().level().getEntity(p.id()) instanceof com.monolith.f35b.entity.ShipEntity h) h.letOut(ctx.player(), p.eject());
            else if (ctx.player().level().getEntity(p.id()) instanceof TruckEntity h) h.letOut(ctx.player(), p.eject());
            else if (ctx.player().level().getEntity(p.id()) instanceof RigEntity h) h.letOut(ctx.player(), p.eject());
            else if (ctx.player().level().getEntity(p.id()) instanceof DroneEntity h) h.letOut(ctx.player(), p.eject());
        });
    }

    private ModNetwork() { }
}
