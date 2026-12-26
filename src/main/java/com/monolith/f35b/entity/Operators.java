package com.monolith.f35b.entity;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * People flying a drone. The player himself travels with the camera, out of sight and out of harm's way; a mannequin with
 * his face stands where he left. Hit the mannequin and the operator is back in his body, with the damage.
 */
public final class Operators {
    private record Post(ServerLevel level, Vec3 at, float yaw, float pitch, UUID body, DroneEntity drone) { }
    private static final Map<UUID, Post> POSTS = new HashMap<>();
    /** Upper half of every mannequin's UUID, so that a leftover from a crash can be recognised. */
    private static final long MARK = 0x4D4F4E4F4C495448L;

    public static void init() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, src, amount) -> {
            if (e instanceof ServerPlayer p && POSTS.containsKey(p.getUUID())) return src.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
            if (e.getUUID().getMostSignificantBits() != MARK || !(e.level() instanceof ServerLevel sl)) return true;
            for (var en : new ArrayList<>(POSTS.entrySet())) if (en.getValue().body.equals(e.getUUID())) {
                ServerPlayer p = sl.getServer().getPlayerList().getPlayer(en.getKey());
                if (p == null) continue;
                recall(p);
                p.hurtServer(sl, src, amount);
            }
            return false;
        });
        ServerEntityEvents.ENTITY_LOAD.register((e, l) -> {
            if (e.getUUID().getMostSignificantBits() == MARK && POSTS.values().stream().noneMatch(p -> p.body.equals(e.getUUID()))) e.discard();
        });
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> { Entity v = h.player.getVehicle(); recall(h.player); if (!s.isDedicatedServer()) DroneEntity.giveBackAll(h.player, v); });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { POSTS.clear(); DroneEntity.forget(); Fleet.forget(); });
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            DroneEntity.watch(s);
            if (POSTS.isEmpty()) return;
            for (var en : new ArrayList<>(POSTS.entrySet())) {
                ServerPlayer p = s.getPlayerList().getPlayer(en.getKey());
                if (p == null) POSTS.remove(en.getKey());
                else if (p.getVehicle() != en.getValue().drone) recall(p);
                else if (s.getTickCount() % 100 == 0)                              // somebody may come for him: his place stays loaded
                    en.getValue().level.getChunkSource().addTicketWithRadius(net.minecraft.server.level.TicketType.PORTAL, new net.minecraft.world.level.ChunkPos(net.minecraft.core.BlockPos.containing(en.getValue().at)), 3);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> { for (ServerPlayer p : new ArrayList<>(s.getPlayerList().getPlayers())) { Entity v = p.getVehicle(); recall(p); DroneEntity.giveBackAll(p, v); } });
    }

    public static void take(ServerPlayer p, DroneEntity d) {
        if (POSTS.containsKey(p.getUUID()) || p.isPassenger() || !(d.level() instanceof ServerLevel sl)) return;
        UUID body = new UUID(MARK, sl.random.nextLong());
        Post post = new Post(sl, p.position(), p.getYRot(), p.getXRot(), body, d);
        POSTS.put(p.getUUID(), post);
        long m = body.getMostSignificantBits(), l = body.getLeastSignificantBits();
        String name = p.getScoreboardName();
        var src = sl.getServer().createCommandSourceStack().withLevel(sl).withSuppressedOutput();
        sl.getServer().getCommands().performPrefixedCommand(src, String.format(Locale.ROOT,
                "summon minecraft:mannequin %.3f %.3f %.3f {UUID:[I;%d,%d,%d,%d],Rotation:[%.1ff,%.1ff],immovable:1b,hide_description:1b,profile:{name:\"%s\"},CustomName:\"%s\",equipment:{mainhand:{id:\"monolith_f35b:%s\",count:1}}}",
                post.at.x, post.at.y, post.at.z, (int) (m >> 32), (int) m, (int) (l >> 32), (int) l, post.yaw, 25f, name, name, d.spec.id()));
        if (!p.startRiding(d)) { POSTS.remove(p.getUUID()); drop(post); }
    }

    /** Back into the body. Safe to call for anybody at any time. */
    public static void recall(ServerPlayer p) {
        Post post = POSTS.remove(p.getUUID());
        if (post == null) return;
        p.stopRiding();
        p.fallDistance = 0;
        p.teleportTo(post.level, post.at.x, post.at.y, post.at.z, Set.of(), post.yaw, post.pitch, true);
        p.setDeltaMovement(Vec3.ZERO);
        drop(post);
    }

    private static void drop(Post post) {
        Entity e = post.level.getEntity(post.body);
        if (e != null) e.discard();
    }
    public static boolean flying(Entity e) { return POSTS.containsKey(e.getUUID()); }

    private Operators() { }
}
