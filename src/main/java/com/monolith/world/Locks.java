package com.monolith.world;

import com.monolith.world.core.Geo;
import com.monolith.world.core.Mark;
import com.monolith.world.core.Planet;
import com.monolith.world.core.Site;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The four sockets before the vault of the Citadel. A key of the Monolith is taken into the hand and pressed to a socket, any of them: it finds its own.
 * It stays there until the season ends, so the four may be brought by different people on different days. When as many are in as the owner asks for, the
 * door goes, and the reward is shared by those who have brought them.
 */
public final class Locks {
    private Locks() { }
    private record Socket(int k, BlockPos at, BlockPos behind) { }
    private static final List<Socket> ALL = new ArrayList<>();
    private static final Block[] LIT = {Blocks.SEA_LANTERN, Blocks.VERDANT_FROGLIGHT, Blocks.SHROOMLIGHT, Blocks.PEARLESCENT_FROGLIGHT};
    private static final int[] TINT = {0x6FD0FF, 0x7CE08A, 0xF0B04A, 0xE8605A};
    private static final Map<UUID, Long> TOLD = new HashMap<>();

    private static Site citadel() { for (Site s : Planet.get().layout.sites) if (s.type.equals("citadel")) return s; return null; }
    static void load() {
        ALL.clear(); Site s = citadel(); if (s == null) return;
        for (Mark m : s.marks()) if (m.kind.equals("lock")) { double a = Math.toRadians(Float.parseFloat(m.get("yaw", "0"))); BlockPos at = new BlockPos(m.x, m.y, m.z); ALL.add(new Socket(m.num("k", 1), at, at.offset((int) Math.round(Math.sin(a)), 0, (int) Math.round(-Math.cos(a))))); }
    }
    static int need() { return ALL.isEmpty() ? 0 : Math.max(0, Math.min(4, Conf.now.vault_keys)); }
    static int filled() { return Integer.bitCount(State.now.locks & 15); }
    static boolean done() { return filled() >= need(); }
    private static boolean in(int k) { return (State.now.locks >> (k - 1) & 1) != 0; }
    private static String list(boolean want) { StringBuilder b = new StringBuilder(); for (int k = 1; k <= 4; k++) if (in(k) == want) b.append(b.isEmpty() ? "" : ", ").append(Events.ROMAN[k - 1]); return b.toString(); }
    /** The plate over a socket. */
    static Component plate(int k) {
        MutableComponent c = Component.literal("ЗАМОК " + Events.ROMAN[k - 1] + "\n").withColor(TINT[k - 1]);
        return c.append(Component.literal(in(k) ? "ключ вставил\n" + State.now.lockBy[k - 1] : done() ? "не нужен" : "пусто").withColor(in(k) ? 0xF4F4F0 : 0x8A949A));
    }
    private static void tell(ServerPlayer p, String s, int col) { p.displayClientMessage(Component.literal(s).withColor(col), false); }

    /** A hand on a socket or on its pedestal. */
    static InteractionResult use(ServerLevel l, ServerPlayer p, BlockPos at, ItemStack held) {
        Socket hit = null; for (Socket s : ALL) if (s.at.equals(at) || s.at.below().equals(at)) hit = s; if (hit == null) return InteractionResult.PASS;
        press(l, p, held, hit.k); return InteractionResult.SUCCESS;
    }
    /** What he holds goes in, or, with nothing of the kind in his hand, a key out of his bag: the one this socket is for, if he has it. */
    private static void press(ServerLevel l, ServerPlayer p, ItemStack held, int here) {
        if (need() == 0 || done()) { tell(p, "Замки открыты, хранилище не заперто.", 0x4CD08C); return; }
        ItemStack key = Events.keyOf(held) > 0 ? held : ItemStack.EMPTY; var bag = p.getInventory();
        if (key.isEmpty()) for (int i = 0; i < bag.getContainerSize(); i++) { int k = Events.keyOf(bag.getItem(i)); if (k > 0 && !in(k) && (key.isEmpty() || k == here)) key = bag.getItem(i); }
        int k = Events.keyOf(key);
        if (k == 0) { tell(p, "Замок " + Events.ROMAN[here - 1] + (in(here) ? ": ключ уже вставлен, его принёс " + State.now.lockBy[here - 1] : " пуст. Ключ Монолита " + Events.ROMAN[here - 1] + " лежит в бункере, когда тот открыт") + ". Вставлено " + filled() + " из " + need() + ". Когда откроется бункер: /mw season", 0xE8B04A); l.playSound(null, p.blockPosition(), SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 1f, .7f); return; }
        if (in(k)) { tell(p, "Ключ " + Events.ROMAN[k - 1] + " уже вставлен, его принёс " + State.now.lockBy[k - 1] + ". Не хватает: " + list(false) + ". Твой остался у тебя.", 0xE8B04A); return; }
        put(l, p, key, k);
    }
    private static void put(ServerLevel l, ServerPlayer p, ItemStack key, int k) { if (!p.isCreative()) key.shrink(1); fill(l, p.getGameProfile().name(), k); }
    /** A key is in: everybody hears of it, and the last of them opens the vault. */
    static void fill(ServerLevel l, String who, int k) {
        State.now.locks |= 1 << (k - 1); State.now.lockBy[k - 1] = who; State.dirty = true; show(l); BlockPos at = BlockPos.ZERO; for (Socket s : ALL) if (s.k == k) at = s.at;
        l.playSound(null, at, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 4f, .8f); l.playSound(null, at, SoundEvents.VAULT_INSERT_ITEM, SoundSource.BLOCKS, 3f, .7f);
        Events.all(l.getServer(), who + " вставляет ключ Монолита " + Events.ROMAN[k - 1] + ": " + filled() + " из " + need() + (done() ? "." : ". Не хватает: " + list(false) + "."), TINT[k - 1]);
        if (done()) won(l, who, at);
    }
    /** All the keys are in. */
    private static void won(ServerLevel l, String who, BlockPos at) {
        long now = System.currentTimeMillis(); int d = Events.day(); Map<String, Integer> by = new LinkedHashMap<>(); for (int k = 1; k <= 4; k++) if (in(k)) by.merge(State.now.lockBy[k - 1], 1, Integer::sum);
        State.now.wins.add(who + " " + d + " " + now); State.now.won = now; State.dirty = true; Link.tell("mw:win", who, d + "|" + State.now.wins.size()); String all = String.join(", ", by.keySet());
        Events.all(l.getServer(), "МОНОЛИТ ПРОЙДЕН на " + d + "-й день сезона. Ключи принесли: " + all + ".", 0xF0B04A);
        for (ServerPlayer o : l.getServer().getPlayerList().getPlayers()) { o.connection.send(new ClientboundSetTitlesAnimationPacket(10, 100, 30)); o.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(all).withColor(0xF0B04A))); o.connection.send(new ClientboundSetTitleTextPacket(Component.literal("МОНОЛИТ ПРОЙДЕН"))); }
        l.playSound(null, at, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 60f, 1f); l.playSound(null, at, SoundEvents.VAULT_OPEN_SHUTTER, SoundSource.BLOCKS, 8f, .6f);
        if (Conf.now.vault_reward > 0 && now - State.now.vault >= Conf.now.vault_hours * 3_600_000L) {
            State.now.vault = now; int n = Math.max(1, filled()); for (var e : by.entrySet()) { long share = Conf.now.vault_reward * e.getValue() / n; if (Brain.ARSENAL) Brain.run(l.getServer(), l, "monolith money give " + e.getKey() + " " + share); Events.all(l.getServer(), e.getKey() + " получает " + share + " кр за " + (e.getValue() == 1 ? "ключ" : e.getValue() + " ключа") + ".", 0x4CD08C); }
        }
        Site s = citadel(); if (s != null) { Brain.refill(l, s, m -> m.kind.equals("loot") && m.y < s.y - 8 && (m.get("table", "").equals("vault") || m.get("table", "").equals("weapons"))); Gates.Gate g = Gates.find(s.id + ".vault"); if (g != null) Gates.set(g, 1); }
    }
    /** The handle on the top floor: it moves the door only when the locks are open. Whoever stands there with keys is told where they belong. */
    static boolean handle(ServerLevel l, ServerPlayer p) {
        if (done()) return true; BlockPos at = ALL.get(0).at;
        tell(p, "Дверь хранилища держат замки: вставлено " + filled() + " из " + need() + ". Они внизу, в подвале этой башни (" + at.getX() + " " + at.getY() + " " + at.getZ() + "): возьми ключ в руку и нажми на замок.", 0xE8605A); l.playSound(null, p.blockPosition(), SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 2f, .5f); return false;
    }
    /** A key pressed to nothing says where it belongs, and the pocket computer leads there. */
    static boolean ask(ServerPlayer p, ItemStack held) {
        int k = Events.keyOf(held); if (k == 0 || ALL.isEmpty()) return false; long now = System.currentTimeMillis(); Long was = TOLD.put(p.getUUID(), now); if (was != null && now - was < 1500) return true;
        BlockPos at = ALL.get(0).at; double dx = Geo.delta(p.getX(), at.getX()), dz = Geo.delta(p.getZ(), at.getZ()); int far = (int) Math.hypot(dx, dz);
        tell(p, "Ключ Монолита " + Events.ROMAN[k - 1] + ". Его место: замок в Цитадели, в подвале чёрной башни, " + at.getX() + " " + at.getY() + " " + at.getZ() + (far > 40 ? ". До него " + far + " блоков " + Cmd.side(dx, dz) : "") + ". Возьми ключ в руку и нажми на замок. " + (in(k) ? "Такой ключ уже вставил " + State.now.lockBy[k - 1] + "." : "Вставлено " + filled() + " из " + need() + "."), TINT[k - 1]);
        if (Brain.ARSENAL && far > 40) Brain.run(p.level().getServer(), p.level().getServer().overworld(), "monolith lead " + p.getGameProfile().name() + " " + at.getX() + " " + at.getY() + " " + at.getZ() + " Замки хранилища"); return true;
    }
    /** The sockets as they are to look: the eye of a filled one is open and the pillar behind it is lit. */
    static void show(ServerLevel l) {
        for (Socket s : ALL) {
            if (!l.isLoaded(s.at)) continue; BlockState b = l.getBlockState(s.at); if (!b.is(Blocks.END_PORTAL_FRAME)) continue; boolean on = in(s.k);
            if (b.getValue(EndPortalFrameBlock.HAS_EYE) != on) l.setBlock(s.at, b.setValue(EndPortalFrameBlock.HAS_EYE, on), 3);
            for (int y = -1; y <= 3; y++) { BlockPos q = s.behind.above(y); BlockState h = l.getBlockState(q); if (!h.is(Blocks.OBSIDIAN) && !h.is(LIT[s.k - 1])) continue; Block want = on ? LIT[s.k - 1] : Blocks.OBSIDIAN; if (!h.is(want)) l.setBlock(q, want.defaultBlockState(), 3); }
        }
    }
    /** How the locks stand, for the staff. */
    static String state() { StringBuilder b = new StringBuilder("Замки хранилища: " + filled() + " из " + need()); for (int k = 1; k <= 4; k++) b.append("\n").append(Events.ROMAN[k - 1]).append(": ").append(in(k) ? "ключ вставил " + State.now.lockBy[k - 1] : "пусто"); if (!ALL.isEmpty()) b.append("\nГде: ").append(ALL.get(0).at.toShortString()); return b.toString(); }
    /** A new season: the keys of the old one are gone, the door is shut. */
    static void clear(ServerLevel l) { State.now.locks = 0; State.now.lockBy = new String[]{"", "", "", ""}; State.dirty = true; Site s = citadel(); Gates.Gate g = s == null ? null : Gates.find(s.id + ".vault"); if (g != null) Gates.set(g, 0); if (l != null) show(l); }
}
