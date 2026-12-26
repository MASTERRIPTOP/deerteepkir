package com.monolith.f35b.tech;

import com.monolith.f35b.block.Army;
import com.monolith.f35b.entity.RigEntity;
import com.monolith.f35b.item.TipItem;
import com.monolith.f35b.os.OsBlocks;
import com.monolith.f35b.os.OsServer;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The system unit that stands beside a desk. Four parts go into it, and each one counts:
 * the network card decides how many devices it holds and how far away they may be, the processor how often the radar picture is drawn anew,
 * the memory how many targets it follows at once, the drive how many calls and how long a trail it keeps.
 * Devices are joined with the network cable: first the unit, then a radar, an air-defence launcher, a siren, a radio or a screen.
 */
public final class Unit {
    /** What a part of each grade gives; grade 0 is an empty place. */
    public static final int[] DEVICES = {0, 4, 12, 32}, REACH = {0, 48, 160, 512}, REFRESH = {0, 40, 20, 5}, TRACKS = {0, 8, 24, 64}, KEEPS = {0, 20, 100, 500}, TRAIL = {0, 4, 12, 30};
    public static final String RADAR = "radar", RIG = "rig", SIREN = "siren", SET = "set";
    /** How near a desk has to stand to its unit, in blocks. */
    public static final int BESIDE = 2;

    /** Something joined to a unit: a block by its place, a machine by its lasting number. */
    public record Link(String kind, long pos, String uuid, String name) { }
    /** The unit each player has last touched with his cable. */
    private static final Map<UUID, GlobalPos> CABLES = new HashMap<>();

    private Unit() { }

    public static class Case extends Army.Turned implements EntityBlock {
        public Case(Properties p, VoxelShape[] s) { super(p, s); }
        @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new Box(p, s); }
        @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult h) { if (l.isClientSide()) Tech.openUnit.accept(p); return InteractionResult.SUCCESS; }
        @Override public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity who, ItemStack i) { if (who instanceof ServerPlayer q && l.getBlockEntity(p) instanceof Box b) { b.owner = q.getStringUUID(); b.ownerName = q.getGameProfile().name(); b.setChanged(); } }
        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) { return !l.isClientSide() && t == Tech.BOX ? (w, p, st, e) -> ((Box) e).tick((ServerLevel) w) : null; }
    }

    /** A cable for joining devices to a system unit. It is not used up. */
    public static class Cable extends TipItem { public Cable(Properties p) { super(p); } }

    public static class Box extends BlockEntity {
        public final int[] part = new int[4];
        public final List<Link> links = new ArrayList<>();
        public String owner = "", ownerName = "";
        /** The sirens go by themselves when the radars see a foe within so many blocks; somebody has switched them on by hand. */
        public boolean auto = true, byHand; public int ring = 400;
        public boolean wailing; private long quiet; private int beat;
        /** The radar picture of this unit as it was last drawn, for the trails. */
        final Map<Integer, float[]> trails = new HashMap<>();

        public Box(BlockPos p, BlockState s) { super(Tech.BOX, p, s); }
        public int reach() { return REACH[part[Tech.NET]]; }
        public int room() { return DEVICES[part[Tech.NET]]; }
        /** All four parts are in: only then is it a computer. */
        public boolean whole() { for (int g : part) if (g < 1) return false; return true; }
        public UUID ownerId() { try { return owner.isEmpty() ? null : UUID.fromString(owner); } catch (IllegalArgumentException e) { return null; } }
        public int count(String kind) { int n = 0; for (Link k : links) if (k.kind.equals(kind)) n++; return n; }

        @Override
        protected void loadAdditional(ValueInput n) {
            super.loadAdditional(n);
            int[] p = n.getIntArray("parts").orElse(new int[4]); for (int i = 0; i < 4; i++) part[i] = i < p.length ? Math.max(0, Math.min(Tech.TOP, p[i])) : 0;
            owner = n.getStringOr("owner", ""); ownerName = n.getStringOr("owner_name", ""); auto = n.getBooleanOr("auto", true); ring = n.getIntOr("ring", 400);
            links.clear();
            for (String s : n.getStringOr("links", "").split("\n")) { String[] w = s.split("\t", 4); if (w.length == 4) try { links.add(new Link(w[0], Long.parseLong(w[1]), w[2], w[3])); } catch (NumberFormatException e) { /* not a link */ } }
        }
        @Override
        protected void saveAdditional(ValueOutput o) {
            super.saveAdditional(o);
            o.putIntArray("parts", part.clone()); o.putString("owner", owner); o.putString("owner_name", ownerName); o.putBoolean("auto", auto); o.putInt("ring", ring);
            StringBuilder b = new StringBuilder(); for (Link k : links) b.append(k.kind).append('\t').append(k.pos).append('\t').append(k.uuid).append('\t').append(k.name.replace('\t', ' ').replace('\n', ' ')).append('\n');
            o.putString("links", b.toString());
        }
        @Override
        public void preRemoveSideEffects(BlockPos p, BlockState s) {
            if (level == null || level.isClientSide()) return;
            for (int i = 0; i < 4; i++) { Item it = Tech.part(i, part[i]); if (it != null) Containers.dropItemStack(level, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, new ItemStack(it)); part[i] = 0; }
            if (wailing && level instanceof ServerLevel l) sirens(l, false);
        }

        /**
         * Where a joined thing is now, or null when it cannot be reached: gone, not loaded, too far for the card, or one more than the card holds.
         * Nothing is forgotten when a card is taken out: with a card in again, and a better one for more, they all answer as before.
         */
        public net.minecraft.world.phys.Vec3 where(ServerLevel l, Link k) {
            int i = links.indexOf(k); if (i < 0 || i >= room()) return null;
            net.minecraft.world.phys.Vec3 at;
            if (k.kind.equals(RIG)) { Entity e; try { e = l.getEntity(UUID.fromString(k.uuid)); } catch (IllegalArgumentException x) { return null; } if (e == null || !e.isAlive()) return null; at = e.position(); }
            else { BlockPos p = BlockPos.of(k.pos); if (!l.isLoaded(p) || !kind(l.getBlockState(p)).equals(k.kind)) return null; at = p.getCenter(); }
            return at.distanceTo(worldPosition.getCenter()) <= reach() ? at : null;
        }

        void tick(ServerLevel l) {
            if (++beat % 20 != 0) return;
            if (count(SIREN) == 0) { wailing = false; return; }
            boolean threat = auto && whole() && Radar.threat(l, this);
            long now = l.getGameTime();
            if (threat) quiet = now;
            boolean want = byHand || threat || wailing && !byHandOff && now - quiet < 300;             // fifteen seconds after the last of them has gone
            byHandOff = false;
            if (want == wailing) return;
            wailing = want; sirens(l, want);
            if (want && threat) for (ServerPlayer p : l.players()) if (p.blockPosition().closerThan(worldPosition, 160)) OsServer.note(p, "ВОЗДУШНАЯ ТРЕВОГА: радар видит чужого", "AIR RAID: the radar sees a stranger");
        }
        boolean byHandOff;
        void sirens(ServerLevel l, boolean on) { for (Link k : links) if (k.kind.equals(SIREN) && where(l, k) != null) Army.Siren.set(l, BlockPos.of(k.pos), on); }

        /** What the windows show. */
        CompoundTag picture(ServerLevel l, ServerPlayer p) {
            CompoundTag t = new CompoundTag(); t.putBoolean("mine", Tech.may(p, owner));
            t.putLong("pos", worldPosition.asLong()); t.putIntArray("parts", part.clone()); t.putString("owner", ownerName); t.putBoolean("auto", auto); t.putInt("ring", ring); t.putBoolean("wailing", wailing); t.putBoolean("hand", byHand);
            ListTag a = new ListTag();
            for (Link k : links) { CompoundTag c = new CompoundTag(); c.putString("kind", k.kind); c.putString("name", k.name); net.minecraft.world.phys.Vec3 at = where(l, k); c.putBoolean("on", at != null); if (at != null) c.putInt("far", (int) Math.round(at.distanceTo(worldPosition.getCenter()))); a.add(c); }
            t.put("links", a);
            return t;
        }
    }

    // ------------------------------------------------------------------ finding and joining
    /** What kind of device this block is, "" for none. */
    static String kind(BlockState s) {
        if (s.getBlock() instanceof Army.Siren) return SIREN;
        if (s.getBlock() instanceof OsBlocks.SetBlock) return SET;
        if (s.getBlock() instanceof Radar.Tower) return RADAR;
        return "";
    }
    static boolean radar(Entity e) { return e instanceof RigEntity r && (r.spec.far || r.spec.sam); }

    /** The unit a desk works with: the nearest one within two blocks. */
    public static Box near(Level l, BlockPos desk) {
        Box best = null; double far = 99;
        for (BlockPos p : BlockPos.betweenClosed(desk.offset(-BESIDE, -1, -BESIDE), desk.offset(BESIDE, 1, BESIDE))) if (l.isLoaded(p) && l.getBlockEntity(p) instanceof Box b) { double d = p.distSqr(desk); if (d < far) { far = d; best = b; } }
        return best;
    }
    /** The unit a request is about: named itself, or by the desk beside it. The asker has to stand there. */
    static Box of(ServerPlayer p, CompoundTag t) {
        BlockPos at = BlockPos.of(t.getLongOr("pos", 0));
        if (!p.blockPosition().closerThan(at, 10) || !p.level().isLoaded(at)) return null;
        return p.level().getBlockEntity(at) instanceof Box b ? b : near(p.level(), at);
    }

    static void init() {
        UseBlockCallback.EVENT.register((p, l, hand, hit) -> {
            if (hand != InteractionHand.MAIN_HAND || p.isSpectator() || !p.getMainHandItem().is(Tech.CABLE)) return InteractionResult.PASS;
            BlockPos at = hit.getBlockPos(); BlockState s = l.getBlockState(at);
            boolean unit = s.getBlock() instanceof Case; String kind = kind(s);
            if (!unit && kind.isEmpty()) return InteractionResult.PASS;
            if (p instanceof ServerPlayer sp && l instanceof ServerLevel sl) {
                if (unit && sl.getBlockEntity(at) instanceof Box own && !Tech.may(sp, own.owner)) Tech.notYours(sp);
                else if (unit) { CABLES.put(sp.getUUID(), GlobalPos.of(sl.dimension(), at.immutable())); say(sp, "cable_unit"); sl.playSound(null, at, SoundEvents.TRIPWIRE_ATTACH, SoundSource.BLOCKS, 0.6f, 1.2f); }
                else join(sp, sl, new Link(kind, at.asLong(), "", name(kind, s, at)), at.getCenter());
            }
            return InteractionResult.SUCCESS;
        });
        UseEntityCallback.EVENT.register((p, l, hand, e, hit) -> {
            if (hand != InteractionHand.MAIN_HAND || p.isSpectator() || !p.getMainHandItem().is(Tech.CABLE) || !radar(e)) return InteractionResult.PASS;
            if (p instanceof ServerPlayer sp && l instanceof ServerLevel sl) join(sp, sl, new Link(RIG, 0, e.getStringUUID(), EntityType.getKey(e.getType()).getPath()), e.position());
            return InteractionResult.SUCCESS;
        });
    }
    private static String name(String kind, BlockState s, BlockPos at) { return (kind.equals(SET) ? s.getBlock() instanceof OsBlocks.SetBlock b && b.tv ? "tv" : "radio" : kind) + " " + at.getX() + " " + at.getY() + " " + at.getZ(); }
    private static void say(ServerPlayer p, String key, Object... a) { p.displayClientMessage(Component.translatable("hud.monolith_f35b." + key, a), true); }

    /** The cable touches a device: it is joined to the unit the cable touched last, or let go if it was joined already. */
    private static void join(ServerPlayer p, ServerLevel l, Link k, net.minecraft.world.phys.Vec3 at) {
        GlobalPos g = CABLES.get(p.getUUID());
        Box b = g != null && g.dimension() == l.dimension() && l.isLoaded(g.pos()) && l.getBlockEntity(g.pos()) instanceof Box x ? x : null;
        if (b == null) { say(p, "cable_first"); return; }
        if (!Tech.may(p, b.owner)) { Tech.notYours(p); return; }
        for (int i = 0; i < b.links.size(); i++) { Link o = b.links.get(i); if (o.kind.equals(k.kind) && o.pos == k.pos && o.uuid.equals(k.uuid)) { b.links.remove(i); b.setChanged(); say(p, "cable_off"); l.playSound(null, BlockPos.containing(at), SoundEvents.TRIPWIRE_DETACH, SoundSource.BLOCKS, 0.6f, 1f); return; } }
        if (b.part[Tech.NET] < 1) { say(p, "cable_no_card"); return; }
        if (b.links.size() >= b.room()) { say(p, "cable_full", b.room()); return; }
        if (at.distanceTo(b.getBlockPos().getCenter()) > b.reach()) { say(p, "cable_far", b.reach()); return; }
        b.links.add(k); b.setChanged();
        say(p, "cable_on", b.links.size(), b.room());
        l.playSound(null, BlockPos.containing(at), SoundEvents.TRIPWIRE_ATTACH, SoundSource.BLOCKS, 0.6f, 1.5f);
    }

    static void hear(ServerPlayer p, String op, CompoundTag t) {
        Box b = of(p, t);
        if (!(p.level() instanceof ServerLevel l)) return;
        if (b == null) { CompoundTag none = new CompoundTag(); none.putBoolean("none", true); OsServer.tell(p, "tech.unit", none); return; }
        if (!op.equals("poll") && !Tech.may(p, b.owner)) { Tech.notYours(p); OsServer.tell(p, "tech.unit", b.picture(l, p)); return; }
        switch (op) {
            case "part" -> {                                                         // a tap on a place: what is in it comes out, or the best part in the pockets goes in
                int slot = t.getIntOr("slot", -1); if (slot < 0 || slot > 3) break;
                if (b.part[slot] > 0) { ItemStack s = new ItemStack(Tech.part(slot, b.part[slot])); if (!p.getInventory().add(s)) p.drop(s, false); b.part[slot] = 0; }
                else for (int g = Tech.TOP; g >= 1; g--) { int at = p.getInventory().findSlotMatchingItem(new ItemStack(Tech.part(slot, g))); if (at >= 0) { if (!p.hasInfiniteMaterials()) p.getInventory().removeItem(at, 1); b.part[slot] = g; break; } }
                if (slot == Tech.NET && b.wailing && b.room() < b.links.size()) for (Link k : b.links) if (k.kind.equals(SIREN) && b.where(l, k) == null && l.isLoaded(BlockPos.of(k.pos))) Army.Siren.set(l, BlockPos.of(k.pos), false);   // a siren the card has let go of must not wail for ever
                b.setChanged(); l.playSound(null, b.getBlockPos(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.5f, 1.4f);
            }
            case "unlink" -> { int i = t.getIntOr("i", -1); if (i >= 0 && i < b.links.size()) { b.links.remove(i); b.setChanged(); } }
            case "alarm" -> { b.auto = t.getBooleanOr("auto", b.auto); b.ring = Math.max(100, Math.min(640, t.getIntOr("ring", b.ring))); b.setChanged(); }
            case "ring" -> { b.byHand = t.getBooleanOr("on", false); if (!b.byHand) b.byHandOff = true; }
            case "sets" -> {                                                         // every joined radio and screen to one station, or all of them off
                String st = t.getStringOr("s", ""); boolean on = t.getBooleanOr("on", true); if (st.length() > 120) break;
                for (Link k : b.links) if (k.kind.equals(SET) && b.where(l, k) != null && l.getBlockEntity(BlockPos.of(k.pos)) instanceof OsBlocks.Caster c) { if (on && !st.isEmpty()) c.station = st; c.on = on; c.setChanged(); l.sendBlockUpdated(c.getBlockPos(), c.getBlockState(), c.getBlockState(), 3); }
            }
            default -> { }
        }
        OsServer.tell(p, "tech.unit", b.picture(l, p));
    }
}
