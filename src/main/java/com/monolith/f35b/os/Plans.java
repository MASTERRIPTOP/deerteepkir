package com.monolith.f35b.os;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.ammo.Rounds;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.entity.Shells;
import com.monolith.f35b.entity.Strikes;
import com.monolith.f35b.physics.V3;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The command case: up to twelve blows by the map in one plan, each with a missile of its own kind. The missiles are things out of the pockets or out of a crate
 * near by, and every one of them really flies: whoever has air defence can bring it down on its way. They arrive all at once or one after another.
 */
public final class Plans {
    /** Blows in a plan, plans in a case, ticks from the button to the first launch, and how long the case rests after that. */
    public static final int MOST = 12, KEEP = 8, COUNT = 200, REST = 1200;
    public enum Kind {
        X101("x101", "kh101", ShellEntity.CRUISE), KALIBR("kalibr", "", ShellEntity.CRUISE), ZIRCON("zircon", "zircon", ShellEntity.MOSKIT), KINZHAL("kinzhal", "kinzhal", -1);
        public final String round, body; public final int shell;
        Kind(String round, String body, int shell) { this.round = round; this.body = body; this.shell = shell; }
    }
    private static final class Blow { Kind k; int x, z; long at; Vec3 from; }
    private static final class Plan { ServerLevel l; UUID by; List<Blow> blows = new ArrayList<>(); long start; boolean wave, laid; }
    private static final List<Plan> RUN = new ArrayList<>();
    private static final Map<UUID, Long> RESTS = new HashMap<>();
    /** How many missiles have left on the orders of a case. */
    public static int sent;

    private Plans() { }
    static void clear() { RUN.clear(); RESTS.clear(); }

    // ------------------------------------------------------------------ the thing itself
    /** Client: opens the program. */
    public static Runnable clientOpen;
    public static class Case extends Item {
        public Case(Properties p) { super(p); }
        @Override public InteractionResult use(Level l, Player p, InteractionHand h) { if (l.isClientSide() && clientOpen != null) clientOpen.run(); return InteractionResult.SUCCESS; }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, net.minecraft.world.item.component.TooltipDisplay d, java.util.function.Consumer<net.minecraft.network.chat.Component> out, net.minecraft.world.item.TooltipFlag f) {
            out.accept(net.minecraft.network.chat.Component.translatable("item.monolith_f35b.command_case.tip").withStyle(net.minecraft.ChatFormatting.GRAY)); int n = plans(s).size(); if (n > 0) out.accept(net.minecraft.network.chat.Component.translatable("item.monolith_f35b.command_case.plans", n).withStyle(net.minecraft.ChatFormatting.GOLD));
        }
    }
    private static ItemStack held(ServerPlayer p) { for (InteractionHand h : InteractionHand.values()) if (p.getItemInHand(h).is(MonolithF35B.CASE_ITEM)) return p.getItemInHand(h); return ItemStack.EMPTY; }
    /** The plans lie in the case: whoever gets it gets them too. */
    private static ListTag plans(ItemStack s) { return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getListOrEmpty("plans"); }
    private static void plans(ItemStack s, ListTag l) { CompoundTag t = s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag(); if (l.isEmpty()) t.remove("plans"); else t.put("plans", l); if (t.isEmpty()) s.remove(DataComponents.CUSTOM_DATA); else s.set(DataComponents.CUSTOM_DATA, CustomData.of(t)); }

    // ------------------------------------------------------------------ orders
    /** @return whether this was for us */
    static boolean hear(ServerPlayer p, String op, CompoundTag t) {
        if (!op.startsWith("case.")) return false; ItemStack s = held(p); if (s.isEmpty()) return true;
        switch (op.substring(5)) {
            case "keep" -> { int[] q = sane(t); ListTag l = plans(s); if (q.length == 0) break; if (l.size() >= KEEP) { OsServer.note(p, "В кейсе уже " + KEEP + " планов, удали лишний", KEEP + " plans are in the case already, delete one"); break; } CompoundTag c = new CompoundTag(); String n = t.getStringOr("n", "").strip(); c.putString("n", n.length() > 18 ? n.substring(0, 18) : n); c.putIntArray("p", q); c.putBoolean("w", t.getBooleanOr("w", false)); l.add(c); plans(s, l); }
            case "drop" -> { ListTag l = plans(s); int i = t.getIntOr("i", -1); if (i >= 0 && i < l.size()) { l.remove(i); plans(s, l); } }
            case "stop" -> { if (RUN.removeIf(q -> q.by.equals(p.getUUID()) && !q.laid && back(p, q))) OsServer.note(p, "Пуск отменён, ракеты вернулись", "The launch is called off, the missiles are back"); }
            case "fire" -> fire(p, sane(t), t.getBooleanOr("w", false));
            default -> { }
        }
        tell(p, s); return true;
    }
    /** Threes of x, z and kind, and nothing else. */
    private static int[] sane(CompoundTag t) {
        int[] q = t.getIntArray("p").orElse(new int[0]); if (q.length % 3 != 0 || q.length > MOST * 3) return new int[0];
        for (int i = 0; i < q.length; i += 3) if (Math.abs((long) q[i]) > 29_000_000 || Math.abs((long) q[i + 1]) > 29_000_000 || q[i + 2] < 0 || q[i + 2] >= Kind.values().length) return new int[0]; return q;
    }
    private static int[] have(ServerPlayer p) {
        int[] n = new int[Kind.values().length]; List<Container> near = Shells.stores(p.level(), p, 6);
        for (Kind k : Kind.values()) { Rounds.Round r = Rounds.get(k.round); if (r == null) continue; for (ItemStack s : p.getInventory().getNonEquipmentItems()) if (Rounds.of(s) == r) n[k.ordinal()] += s.getCount(); for (Container c : near) for (int i = 0; i < c.getContainerSize(); i++) if (Rounds.of(c.getItem(i)) == r) n[k.ordinal()] += c.getItem(i).getCount(); }
        return n;
    }
    private static boolean take(ServerPlayer p, Kind k) {
        Rounds.Round r = Rounds.get(k.round); for (ItemStack s : p.getInventory().getNonEquipmentItems()) if (Rounds.of(s) == r) { s.shrink(1); return true; }
        for (Container c : Shells.stores(p.level(), p, 6)) for (int i = 0; i < c.getContainerSize(); i++) if (Rounds.of(c.getItem(i)) == r) { c.removeItem(i, 1); c.setChanged(); return true; } return false;
    }
    private static boolean back(ServerPlayer p, Plan q) { if (!p.hasInfiniteMaterials()) for (Blow b : q.blows) { ItemStack s = Rounds.get(b.k.round).one(); if (!p.getInventory().add(s)) p.drop(s, false); } RESTS.remove(p.getUUID()); return true; }
    private static long rest(ServerPlayer p) { return p.hasInfiniteMaterials() ? 0 : Math.max(0, RESTS.getOrDefault(p.getUUID(), 0L) - p.level().getGameTime()); }

    private static void fire(ServerPlayer p, int[] q, boolean wave) {
        if (q.length == 0) return; if (!com.monolith.f35b.war.Conf.main.command_case) { OsServer.note(p, "Командный кейс на этом сервере выключен", "The command case is switched off on this server"); return; } for (Plan r : RUN) if (r.by.equals(p.getUUID())) return;
        long rest = rest(p); if (rest > 0) { OsServer.note(p, "Кейс остывает: ещё " + rest / 20 + " с", "The case is cooling down: " + rest / 20 + " s more"); return; }
        if (!p.hasInfiniteMaterials()) {
            int[] have = have(p), want = new int[have.length]; for (int i = 0; i < q.length; i += 3) want[q[i + 2]]++; StringBuilder no = new StringBuilder(); for (Kind k : Kind.values()) if (want[k.ordinal()] > have[k.ordinal()]) no.append(no.isEmpty() ? "" : ", ").append(Rounds.get(k.round).name().getString()).append(" ×").append(want[k.ordinal()] - have[k.ordinal()]);
            if (!no.isEmpty()) { OsServer.note(p, "Не хватает: " + no, "Missing: " + no); return; }
        }
        Plan r = new Plan(); r.l = p.level(); r.by = p.getUUID(); r.wave = wave; r.start = r.l.getGameTime() + COUNT;
        for (int i = 0; i < q.length; i += 3) { Blow b = new Blow(); b.x = q[i]; b.z = q[i + 1]; b.k = Kind.values()[q[i + 2]]; if (!p.hasInfiniteMaterials() && !take(p, b.k)) continue; r.blows.add(b); Strikes.ticket(r.l, b.x + 0.5, b.z + 0.5); } way(r, p);
        if (r.blows.isEmpty()) return; RUN.add(r); RESTS.put(p.getUUID(), r.start + REST); p.level().playSound(null, p.blockPosition(), MonolithF35B.SND_LOCK, net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 0.8f);
    }

    static void tick(MinecraftServer s) {
        for (Iterator<Plan> i = RUN.iterator(); i.hasNext(); ) {
            Plan q = i.next(); ServerPlayer p = s.getPlayerList().getPlayer(q.by); if (p == null || p.level() != q.l) { i.remove(); continue; } long now = q.l.getGameTime();
            if (!q.laid) { if ((q.start - now) % 100 == 0) { for (Blow b : q.blows) Strikes.ticket(q.l, b.x + 0.5, b.z + 0.5); way(q, p); } if (now >= q.start) lay(q, p, now); continue; }
            q.blows.removeIf(b -> { if (b.at > now) return false; launch(q.l, p, b); return true; }); if (q.blows.isEmpty()) i.remove();
        }
    }
    /** How far before the points the land is woken up, so that whoever is there sees them come and has time to shoot: on a server only, where that land has been made long ago. */
    public static int wide = 304;
    private static void way(Plan q, ServerPlayer p) {
        if (wide <= 0 || !q.l.getServer().isDedicatedServer() && !woken) return; java.util.Set<Long> done = new java.util.HashSet<>();
        for (Blow b : q.blows) { double dx = p.getX() - b.x, dz = p.getZ() - b.z, d = Math.max(1, Math.hypot(dx, dz)); for (int far = 64; far <= wide; far += 40) { double x = b.x + dx / d * far, z = b.z + dz / d * far; if (done.add(((long) Math.floorDiv((int) x, 32) << 32) ^ (Math.floorDiv((int) z, 32) & 0xffffffffL)) && done.size() < 60) Strikes.ticket(q.l, x, z, 3); } }
    }
    /** For the trials: as on a server. */
    public static boolean woken;
    /** Where each comes from and when it has to leave for all to arrive together. */
    private static void lay(Plan q, ServerPlayer p, long now) {
        q.laid = true; double most = 0; double[] time = new double[q.blows.size()];
        for (int i = 0; i < time.length; i++) { Blow b = q.blows.get(i); if (b.k.shell < 0) time[i] = 108; else { b.from = edge(q.l, b.x + 0.5, b.z + 0.5, p.getX(), p.getZ()); double v = ShellEntity.SPEED[b.k.shell] / 20; time[i] = Math.hypot(b.from.x - b.x, b.from.z - b.z) / v + (v - 2) * (v - 2) / (0.84 * v); } /* it starts slowly and gains 0.42 a tick */ most = Math.max(most, time[i]); }
        for (int i = 0; i < time.length; i++) q.blows.get(i).at = now + Math.round(most - time[i]) + (q.wave ? i * 26L : 0);
    }
    /** As far out as the land is alive, on the side of whoever gives the order. */
    private static Vec3 edge(ServerLevel l, double x, double z, double px, double pz) {
        double dx = px - x, dz = pz - z, d = Math.hypot(dx, dz); if (d < 1) { dx = 0; dz = 1; d = 1; } dx /= d; dz /= d;
        for (int far = 640; far > 60; far -= 16) { double a = x + dx * far, b = z + dz * far; if (l.isPositionEntityTicking(BlockPos.containing(a, 0, b)) && l.isPositionEntityTicking(BlockPos.containing(a - dx * 26, 0, b - dz * 26))) return new Vec3(a, 0, b); }
        return new Vec3(x + dx * 60, 0, z + dz * 60);
    }
    private static double ground(ServerLevel l, double x, double z) { int a = (int) Math.floor(x), b = (int) Math.floor(z); l.getChunk(a >> 4, b >> 4); return l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, a, b); }
    private static void launch(ServerLevel l, ServerPlayer p, Blow b) {
        sent++; double x = b.x + 0.5, z = b.z + 0.5; if (b.k.shell < 0) { Strikes.schedule(l, p, p, x, z, 1, 5.4, b.k.body); return; }
        double y = Math.max(ground(l, b.from.x, b.from.z), ground(l, x, z)) + 46; V3 from = new V3(b.from.x, y, b.from.z), dir = new V3(x - from.x, 0, z - from.z).norm();
        ShellEntity m = ShellEntity.cruise(l, p, p, from, dir, V3.ZERO, new Vec3(x, ground(l, x, z), z), b.k.shell); if (!b.k.body.isEmpty()) m.from(b.k.body);
        l.playSound(null, from.x, from.y, from.z, MonolithF35B.SND_MOSKIT, net.minecraft.sounds.SoundSource.NEUTRAL, 0.8f, b.k == Kind.ZIRCON ? 1.3f : 1);
    }

    private static void tell(ServerPlayer p, ItemStack s) {
        CompoundTag t = new CompoundTag(); t.putIntArray("have", have(p)); t.put("plans", plans(s)); t.putBoolean("free", p.hasInfiniteMaterials()); t.putInt("rest", (int) rest(p)); int left = -1; for (Plan q : RUN) if (q.by.equals(p.getUUID())) left = q.laid ? 0 : (int) Math.max(0, q.start - q.l.getGameTime()); t.putInt("left", left); OsServer.tell(p, "case", t);
    }
}
