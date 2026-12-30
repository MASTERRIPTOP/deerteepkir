package com.monolith.world;

import com.monolith.world.core.Geo;
import com.monolith.world.core.Mark;
import com.monolith.world.core.Planet;
import com.monolith.world.core.Site;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseTorchBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneTorchBlock;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * The places whose locks are part of the game: the Citadel, the bunkers and the catacombs. Nobody digs himself a way round a key there. What stands stays, whether a pickaxe,
 * a drill or a shell is at it; nothing is put up but a torch; and one comes in by land, by water or from the sky, and not by a pearl, a command or a home set behind the door.
 * Panes may be broken, levers and chests are for everybody. The staff may do everything.
 */
public final class Ward {
    private Ward() { }
    /** Does this level have such places at all? */
    public static boolean on(Level l) { return Conf.now.ward && l instanceof ServerLevel s && WorldMod.on(s); }
    static boolean is(Site s) { return s != null && !s.peace && (Conf.now.ward_places.contains(s.type) || Conf.now.ward_places.contains(s.id)); }
    private static Site site(double x, double z) { return Planet.get().layout.at(Geo.wrap((int) Math.floor(x)), Geo.wrap((int) Math.floor(z))); }
    public static boolean at(int x, int z) { return is(Planet.get().layout.at(Geo.wrap(x), Geo.wrap(z))); }
    /** The same question from the MONOLITH mod: such a place belongs to no country, and no weapon of it opens a wall there. */
    public static final java.util.function.BiPredicate<Level, BlockPos> PLACE = (l, p) -> on(l) && at(p.getX(), p.getZ());

    /** What may be broken even there: panes, leaves, whatever one walks through; but not the levers of the gates. */
    private static boolean brittle(Level l, BlockPos p) {
        BlockState s = l.getBlockState(p); Block b = s.getBlock(); if (b instanceof LeverBlock || b instanceof ButtonBlock) return false;
        return s.isAir() || s.is(BlockTags.IMPERMEABLE) || s.is(BlockTags.LEAVES) || s.is(Blocks.GLASS_PANE) || b instanceof StainedGlassPaneBlock || s.getCollisionShape(l, p).isEmpty();
    }
    /** Does this block stay where it is, whatever is done to it by blasts, beasts and machines? */
    public static boolean keeps(Level l, BlockPos p) { return on(l) && at(p.getX(), p.getZ()) && !brittle(l, p); }
    /** Does a hand that touches this block use it, whatever it holds, instead of putting something against it? */
    static boolean handled(Level l, BlockPos p, Player who) {
        if (who.isSecondaryUseActive()) return false; BlockState s = l.getBlockState(p); Block b = s.getBlock();
        return s.getMenuProvider(l, p) != null || b instanceof LeverBlock || b instanceof ButtonBlock || b instanceof DoorBlock || b instanceof TrapDoorBlock || b instanceof FenceGateBlock || b instanceof EndPortalFrameBlock;
    }
    private static final Map<Player, Long> TOLD = new WeakHashMap<>();
    static void tell(Player p, String s) { long now = System.currentTimeMillis(); if (now - TOLD.getOrDefault(p, 0L) > 2000) { TOLD.put(p, now); p.displayClientMessage(Component.literal(s).withColor(0xF0B04A), true); } }

    static void init() {
        PlayerBlockBreakEvents.BEFORE.register((l, p, pos, state, be) -> {
            if (!on(l) || Peace.staff(p) || !at(pos.getX(), pos.getZ()) || brittle(l, pos)) return true;
            tell(p, "Приват Монолита: здесь ничего не ломается, ищи ключи и ходы"); return false;
        });
        UseBlockCallback.EVENT.register((p, l, hand, hit) -> {
            if (!on(l) || p.isSpectator() || Peace.staff(p)) return InteractionResult.PASS;
            Item i = p.getItemInHand(hand).getItem(); if (!(i instanceof BlockItem || i instanceof BucketItem || i instanceof FlintAndSteelItem || i instanceof FireChargeItem)) return InteractionResult.PASS;
            BlockPos on = hit.getBlockPos(), to = on.relative(hit.getDirection()); if (!at(to.getX(), to.getZ()) && !at(on.getX(), on.getZ())) return InteractionResult.PASS;
            if (i instanceof BlockItem b && b.getBlock() instanceof BaseTorchBlock && !(b.getBlock() instanceof RedstoneTorchBlock) || handled(l, on, p)) return InteractionResult.PASS;
            tell(p, "Приват Монолита: здесь ничего не ставят, кроме факелов"); return InteractionResult.FAIL;
        });
        // a bucket finds its place by itself: it is asked where it looks
        UseItemCallback.EVENT.register((p, l, hand) -> {
            if (!(p.getItemInHand(hand).getItem() instanceof BucketItem) || !on(l) || p.isSpectator() || Peace.staff(p)) return InteractionResult.PASS;
            HitResult h = p.pick(6, 0, true); BlockPos q = h instanceof BlockHitResult b ? b.getBlockPos() : p.blockPosition(); if (!at(q.getX(), q.getZ())) return InteractionResult.PASS;
            tell(p, "Приват Монолита: здесь ничего не льют"); return InteractionResult.FAIL;
        });
    }

    // ------------------------------------------------------------------ who comes in, and how
    /** A pearl or a fruit that would set him down there. */
    public static boolean refuses(ServerPlayer p, double x, double z) { if (!on(p.level()) || Peace.staff(p) || !is(site(x, z))) return false; tell(p, "Приват Монолита: сюда не телепортируют. Приходи по земле, по воде или с неба"); return true; }
    /** A command of the staff may put anybody anywhere: jumps in the same tick are theirs. */
    private static int passed = -100;
    public static void command(net.minecraft.commands.CommandSourceStack s) { if (Cmd.staff(s) && s.getServer() != null) passed = s.getServer().getTickCount(); }
    private record Was(ServerPlayer who, double x, double y, double z, float yaw, float pitch, boolean rode) { }
    private static final Map<UUID, Was> LAST = new HashMap<>();
    /** The step no legs, wings or lag make in a twentieth of a second. */
    private static final double LEAP = 40;

    static void tick(MinecraftServer s) {
        ServerLevel l = s.overworld(); if (!on(l)) { LAST.clear(); return; } boolean theirs = s.getTickCount() - passed <= 1;
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            UUID id = p.getUUID(); if (p.level() != l || !p.isAlive() || p.isSpectator()) { LAST.remove(id); continue; }
            Was w = LAST.get(id); boolean rides = p.getVehicle() != null;
            // another body after a death, or a man who has just come out of a machine: that is no leap
            if (w != null && w.who == p && !rides && !w.rode && !theirs && !Peace.staff(p)) {
                double dx = Geo.delta(w.x, p.getX()), dy = p.getY() - w.y, dz = Geo.delta(w.z, p.getZ());
                if (dx * dx + dy * dy + dz * dz > LEAP * LEAP) {
                    Site from = site(w.x, w.z), to = site(p.getX(), p.getZ()); boolean in = is(to), out = !in && is(from) && Conf.now.ward_no_escape;
                    if (in || out) { p.teleportTo(l, w.x, w.y, w.z, java.util.Set.of(), w.yaw, w.pitch, true); p.fallDistance = 0; tell(p, in ? "Приват Монолита: сюда не телепортируют. Приходи по земле, по воде или с неба" : "Приват Монолита: отсюда не телепортируют, сначала выйди за ограду"); }
                }
            }
            LAST.put(id, new Was(p, p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot(), rides));
        }
        if (s.getTickCount() % 20 == 9) rooms(l);
    }
    /** Puts somebody somewhere without taking it for a leap of his own. */
    private static void put(ServerLevel l, ServerPlayer p, double x, double y, double z, float yaw) { p.stopRiding(); p.teleportTo(l, x, y, z, java.util.Set.of(), yaw, 0, true); p.fallDistance = 0; LAST.remove(p.getUUID()); }

    /** A locked room: its gate, what lies within, and where whoever has got into it past the gate is set down. */
    private record Room(Gates.Gate gate, boolean vault, int x0, int y0, int z0, int x1, int y1, int z1, double x, double y, double z, float yaw) { }
    private static List<Room> rooms;
    private static List<Room> found() {
        List<Room> r = new ArrayList<>();
        for (Site s : Planet.get().layout.sites) {
            boolean vault = s.type.equals("citadel"); if (!vault && !s.type.equals("bunker")) continue; Gates.Gate g = Gates.ALL.get(s.id + (vault ? ".vault" : ".strongroom")); if (g == null) continue;
            int[] b = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
            for (Mark m : s.marks()) if (m.kind.equals("keybox") || m.kind.equals("loot") && m.get("table", "").equals(vault ? "vault" : "bunker")) { b[0] = Math.min(b[0], m.x); b[1] = Math.min(b[1], m.y); b[2] = Math.min(b[2], m.z); b[3] = Math.max(b[3], m.x); b[4] = Math.max(b[4], m.y); b[5] = Math.max(b[5], m.z); }
            if (b[0] > b[3]) continue; int u = vault ? 242 : 0, v = vault ? 262 : 32, x = s.wx(u, v), z = s.wz(u, v);
            r.add(new Room(g, vault, b[0], b[1] - 1, b[2], b[3], b[4] + 4, b[5], x + 0.5, vault ? s.y - 16 : Planet.get().ground(x, z) + 1, z + 0.5, 0));
        }
        return r;
    }
    /** Whoever stands in a room that is locked has not come in by its door, or the door has shut behind him: he is set down before it. */
    private static void rooms(ServerLevel l) {
        if (rooms == null) rooms = found();
        for (Room r : rooms) {
            int[] st = r.gate.st(); if (st[0] != 0 || st[1] != 0 || r.vault && Locks.done()) continue;
            for (ServerPlayer p : l.players()) if (p.isAlive() && !p.isSpectator() && !Peace.staff(p) && p.getX() > r.x0 - 2 && p.getX() < r.x1 + 3 && p.getZ() > r.z0 - 2 && p.getZ() < r.z1 + 3 && p.getY() > r.y0 - 1 && p.getY() < r.y1 + 2) {
                put(l, p, r.x, r.y, r.z, r.yaw); p.displayClientMessage(Component.literal(r.vault ? "Хранилище заперто: сюда только через четыре замка" : "Хранилище бункера закрылось, ты снаружи").withColor(0xF0B04A), false);
            }
        }
    }
    static void forget() { LAST.clear(); rooms = null; passed = -100; }
}
