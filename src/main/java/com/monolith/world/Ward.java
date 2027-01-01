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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.FireChargeItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseTorchBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.RedstoneTorchBlock;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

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
    /** The places with locks of the Monolith: they belong to nobody, and nobody leaves them by a command. A base with its walls kept may still be taken by a country. */
    private static final List<String> LOCKED = List.of("citadel", "bunker", "catacombs");
    static boolean sealed(Site s) { return is(s) && LOCKED.contains(s.type); }
    /** The same question from the MONOLITH mod: such a place belongs to no country, and no weapon of it opens a wall there. */
    public static final java.util.function.BiPredicate<Level, BlockPos> PLACE = (l, p) -> on(l) && sealed(Planet.get().layout.at(Geo.wrap(p.getX()), Geo.wrap(p.getZ())));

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
            if (p instanceof ServerPlayer sp && l instanceof ServerLevel sl && at(hit.getBlockPos().getX(), hit.getBlockPos().getZ()) && kept(l, hit.getBlockPos()) && !sees(sl, sp, hit.getBlockPos(), hit.getLocation())) { tell(p, "Приват Монолита: сквозь стену не достать"); return InteractionResult.FAIL; }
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

    // ------------------------------------------------------------------ the one door every change of a block goes through
    /** How many of the map's own hands are at work: its gates, its chests, its repairs, what its events set down; and the hands of the staff. */
    private static int hands;
    public static void work(Runnable r) { hands++; try { r.run(); } finally { hands--; } }
    public static <T> T work(java.util.function.Supplier<T> r) { hands++; try { return r.get(); } finally { hands--; } }
    /** What the plan of the map has at a place: the last few chunks somebody has asked about are kept. */
    private static final Map<Long, short[]> PLANS = new java.util.LinkedHashMap<>(64, 0.75f, true) { @Override protected boolean removeEldestEntry(Map.Entry<Long, short[]> e) { return size() > 48; } };
    private static Block planned(BlockPos p) {
        int cx = Geo.wrap(p.getX()) >> 4, cz = Geo.wrap(p.getZ()) >> 4; short[] b = PLANS.computeIfAbsent((long) cx << 32 | cz & 0xFFFFFFFFL, k -> Planet.get().chunk(cx, cz)); int i = Planet.index(p.getX(), p.getY(), p.getZ());
        return i < 0 || i >= b.length || b[i] <= 0 ? Blocks.AIR : LoopGenerator.state(b[i]).getBlock();
    }
    /**
     * May this block not become that one? Asked before every change in the world, whoever makes it: a hand, a piston, a machine that rolls over a wall, a bridge laid over it, a weapon, a fire,
     * another mod. What the plan has stays; what the plan has may come back; and nothing else is put up but a torch and the light of a lamp.
     */
    public static boolean refuses(Level l, BlockPos p, BlockState to) {
        if (hands > 0 || !on(l) || !at(p.getX(), p.getZ())) return false; MinecraftServer srv = l.getServer(); if (srv == null || !srv.isSameThread() || srv.getTickCount() - passed <= 1) return false;
        return against(l, p, to);
    }
    private static boolean against(Level l, BlockPos p, BlockState to) {
        BlockState from = l.getBlockState(p); Block a = from.getBlock(), b = to.getBlock(); if (a == b) return false;
        if (to.isAir() || b instanceof LiquidBlock && !from.isAir()) return !(a instanceof LiquidBlock || a instanceof FallingBlock || a instanceof LightBlock || brittle(l, p) || planned(p) != a);
        return !(b instanceof LightBlock || b instanceof BaseTorchBlock && !(b instanceof RedstoneTorchBlock) || b == planned(p));
    }
    /** Nothing was laid here, but his own game has taken the block out of his hand already: it is told what he really has. */
    public static void keeps(ServerPlayer p, Level l, BlockPos at) { if (on(l) && at(at.getX(), at.getZ())) p.containerMenu.sendAllDataToRemote(); }
    /** For the staff: how this very block is kept, as if a stranger were at it. */
    static String verdict(Level l, BlockPos p) {
        Site s = Planet.get().layout.at(Geo.wrap(p.getX()), Geo.wrap(p.getZ())); boolean in = on(l) && is(s); StringBuilder b = new StringBuilder("MWWARD " + p.toShortString() + " in=" + in + " sealed=" + (on(l) && sealed(s)) + " place=" + (s == null ? "-" : s.id) + " plan=" + net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(planned(p)).getPath());
        Object[][] q = {{"dig", Blocks.AIR}, {"stone", Blocks.STONE}, {"torch", Blocks.TORCH}, {"lamp", Blocks.LIGHT}, {"water", Blocks.WATER}, {"plan", planned(p)}}; for (Object[] k : q) b.append(' ').append(k[0]).append('=').append(in && against(l, p, ((Block) k[1]).defaultBlockState()) ? "no" : "yes"); return b.toString();
    }
    /** A piston moves all of its row or nothing of it: not a block goes into such a place, out of it or about in it. */
    public static boolean stuck(Level l, List<BlockPos> row, net.minecraft.core.Direction way) { if (hands > 0 || !on(l)) return false; for (BlockPos p : row) if (at(p.getX(), p.getZ()) || at(p.getX() + way.getStepX(), p.getZ() + way.getStepZ())) return true; return false; }

    /** Whoever uses a chest, a lever or a lock there has to see it: hands do not go through walls. */
    private static boolean sees(ServerLevel l, ServerPlayer p, BlockPos at, Vec3 touched) {
        Was w = LAST.get(p.getUUID()); Vec3 eye = p.getEyePosition(), c = Vec3.atCenterOf(at); List<Vec3> look = new ArrayList<>(List.of(touched, c)); for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) look.add(c.add(d.getStepX() * 0.46, d.getStepY() * 0.46, d.getStepZ() * 0.46));
        for (Vec3 from : w == null ? new Vec3[]{eye} : new Vec3[]{eye, new Vec3(w.x, w.y + p.getEyeHeight(), w.z)}) for (Vec3 to : look) {
            BlockHitResult h = l.clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p)); if (h.getType() == HitResult.Type.MISS || h.getBlockPos().equals(at) || h.getLocation().distanceToSqr(to) < 0.02) return true;
            BlockState s = l.getBlockState(h.getBlockPos()); if (s.getBlock() == l.getBlockState(at).getBlock() && h.getBlockPos().distManhattan(at) <= 1) return true;                                    // the other half of the same chest
        }
        return false;
    }
    /** What he may only use when he sees it. */
    private static boolean kept(Level l, BlockPos p) { BlockState s = l.getBlockState(p); Block b = s.getBlock(); return s.getMenuProvider(l, p) != null || b instanceof LeverBlock || b instanceof ButtonBlock || b instanceof EndPortalFrameBlock; }

    // ------------------------------------------------------------------ who comes in, and how
    /** A pearl or a fruit that would set him down there. */
    public static boolean refuses(ServerPlayer p, double x, double z) { if (!on(p.level()) || Peace.staff(p) || !is(site(x, z))) return false; tell(p, "Приват Монолита: сюда не телепортируют. Приходи по земле, по воде или с неба"); return true; }
    public static boolean trusted(ServerPlayer p) { return Peace.staff(p); }
    /** A command of the staff may put anybody anywhere: jumps in the same tick are theirs. */
    private static int passed = -100;
    public static void command(net.minecraft.commands.CommandSourceStack s) { if (Cmd.staff(s) && s.getServer() != null) passed = s.getServer().getTickCount(); }
    private record Was(ServerPlayer who, double x, double y, double z, float yaw, float pitch, boolean rode, Vec3 car, double wide) { }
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
                    Site from = site(w.x, w.z), to = site(p.getX(), p.getZ()); boolean in = is(to), out = !in && sealed(from) && Conf.now.ward_no_escape;
                    if (in || out) { p.teleportTo(l, w.x, w.y, w.z, java.util.Set.of(), w.yaw, w.pitch, true); p.fallDistance = 0; tell(p, in ? "Приват Монолита: сюда не телепортируют. Приходи по земле, по воде или с неба" : "Приват Монолита: отсюда не телепортируют, сначала выйди за ограду"); }
                }
            }
            if (w != null && w.who == p && !theirs && !Peace.staff(p) && (w.rode && !rides || rides && w.rode)) through(l, p, w, rides);
            Entity car = p.getRootVehicle(); LAST.put(id, new Was(p, p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot(), rides, car == p ? null : new Vec3(car.getX(), car.getY() + Math.min(1.2, car.getBbHeight() * 0.6), car.getZ()), car == p ? 0 : car.getBbWidth()));
        }
        if (s.getTickCount() % 20 == 9) rooms(l);
    }
    /** The first wall of such a place between two points, or null. */
    private static BlockHitResult wall(ServerLevel l, Vec3 a, Vec3 b, Entity who) { if (a.distanceToSqr(b) > 60 * 60) return null; BlockHitResult h = l.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who)); return h.getType() == HitResult.Type.BLOCK && keeps(l, h.getBlockPos()) && l.getBlockState(h.getBlockPos()).isCollisionShapeFullBlock(l, h.getBlockPos()) ? h : null; }
    /**
     * Who gets out of a machine, off a boat or a bed is set down where there is room, and that may be on the other side of a wall; and what flies fast enough is past a wall before anybody has
     * looked. Whoever has come through one so is put back on this side of it.
     */
    private static void through(ServerLevel l, ServerPlayer p, Was w, boolean rides) {
        if (w.car == null) return; Vec3 now = rides ? p.getRootVehicle().position().add(0, Math.min(1.2, p.getRootVehicle().getBbHeight() * 0.6), 0) : p.getEyePosition(); if (rides && now.distanceToSqr(w.car) < 1.5 * 1.5) return;
        if (!at((int) Math.floor(now.x), (int) Math.floor(now.z)) && !at((int) Math.floor(w.car.x), (int) Math.floor(w.car.z))) return; BlockHitResult h = wall(l, w.car, now, p); if (h == null) return;
        Vec3 back = null; double r = w.wide / 2 + 0.8;
        for (int i = 0; i < 16 && back == null; i++) for (int up = 0; up <= 2 && back == null; up++) { double a = i * Math.PI / 8; Vec3 q = new Vec3(w.car.x + r * Math.cos(a), Math.floor(w.car.y) + up - 0.99 + 1, w.car.z + r * Math.sin(a)); if (wall(l, w.car, q.add(0, 1, 0), p) == null && l.noCollision(p, p.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(q))) back = q; }
        if (back == null) { Vec3 way = w.car.subtract(now).normalize(); back = h.getLocation().add(way.scale(0.9)).subtract(0, 0.6, 0); }
        float yaw = p.getYRot(); double x = back.x, y = back.y, z = back.z; put(l, p, x, y, z, yaw); tell(p, "Приват Монолита: сквозь стену не пройти. Вход через ворота и ходы");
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
    /** Somebody has been put elsewhere by the map itself: that is no leap of his own. */
    static void known(ServerPlayer p) { LAST.remove(p.getUUID()); }
    static void forget() { LAST.clear(); PLANS.clear(); rooms = null; passed = -100; hands = 0; }
}
