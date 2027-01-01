package com.monolith.world;

import com.monolith.world.core.Geo;
import com.monolith.world.core.Layout;
import com.monolith.world.core.Mark;
import com.monolith.world.core.Planet;
import com.monolith.world.core.Site;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * What happens by the clock. The bunker opens at its hour: its guards are back, its chests are full, and in its strongroom lies the key
 * of the week; there are several bunkers, and each time another one opens. A load falls from the sky now and then for whoever gets to it first. And the
 * season counts its weeks: four keys, one more every week, and only all four together open the vault of the Citadel. Nothing happens on a server with
 * nobody on it: the hour waits.
 */
public final class Events {
    private Events() { }
    static final String[] ROMAN = {"I", "II", "III", "IV"};
    private static final int[] TINT = {0x6FD0FF, 0x7CE08A, 0xF0B04A, 0xE8605A};
    private static final Random RND = new Random();

    // ------------------------------------------------------------------ the season and its keys
    static long stage() { return Math.max(60_000L, (long) (Conf.now.key_days * 86_400_000d)); }
    /** Which key the season has come to: 1 to 4. */
    static int week() { return State.now.season <= 0 ? 1 : (int) Math.max(1, Math.min(4, 1 + (System.currentTimeMillis() - State.now.season) / stage())); }
    static int day() { return State.now.season <= 0 ? 1 : (int) (1 + (System.currentTimeMillis() - State.now.season) / 86_400_000L); }
    /** The keys of the MONOLITH mod, since its 9.14; before it, and without it, a key is a trial key with a name. */
    private static net.minecraft.world.item.Item[] own;
    static net.minecraft.world.item.Item own(int k) {
        if (own == null) { own = new net.minecraft.world.item.Item[4]; for (int i = 0; i < 4; i++) own[i] = net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.Identifier.fromNamespaceAndPath("monolith_f35b", "monolith_key_" + (i + 1))).orElse(null); }
        return own[k - 1];
    }
    static ItemStack key(int k) {
        k = Math.max(1, Math.min(4, k)); if (own(k) != null) return new ItemStack(own(k)); ItemStack s = new ItemStack(Items.TRIAL_KEY);
        s.set(DataComponents.CUSTOM_NAME, Component.literal("Ключ Монолита " + ROMAN[k - 1]).withColor(TINT[k - 1]));
        s.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("Один из четырёх. Все четыре вместе").withColor(0xB8C0C8), Component.literal("открывают хранилище Цитадели.").withColor(0xB8C0C8), Component.literal("Лежит в бункере, когда тот открыт.").withColor(0x808890))));
        s.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        CompoundTag t = new CompoundTag(); t.putInt("monolith_key", k); s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        return s;
    }
    static int keyOf(ItemStack s) { if (s == null || s.isEmpty()) return 0; for (int k = 1; k <= 4; k++) if (own(k) != null && s.is(own(k))) return k; return old(s); }
    /** A key as the map gave it out before. */
    private static int old(ItemStack s) { if (!s.is(Items.TRIAL_KEY)) return 0; CustomData d = s.get(DataComponents.CUSTOM_DATA); return d == null ? 0 : d.copyTag().getIntOr("monolith_key", 0); }
    static boolean[] keys(ServerPlayer p) { boolean[] has = new boolean[4]; var inv = p.getInventory(); for (int i = 0; i < inv.getContainerSize(); i++) { int k = keyOf(inv.getItem(i)); if (k >= 1 && k <= 4) has[k - 1] = true; } return has; }
    static String list(boolean[] has, boolean want) { StringBuilder b = new StringBuilder(); for (int i = 0; i < 4; i++) if (has[i] == want) b.append(b.length() > 0 ? ", " : "").append(ROMAN[i]); return b.length() == 0 ? "нет" : b.toString(); }

    static void restart(ServerLevel l) { if (State.now.bunkerUntil > 0 && bunker() != null) for (String g : new String[]{"door", "strongroom"}) { Gates.Gate q = Gates.find(bunker().id + "." + g); if (q != null) Gates.set(q, 0); }
        State.now.season = System.currentTimeMillis(); State.now.won = 0; State.now.bunkerNext = 0; State.now.bunkerUntil = 0; State.now.bunkerWarned = State.now.bunkerLast = State.now.bunkerFresh = false; State.now.seen.clear(); State.dirty = true; HELD.clear(); SAID.clear(); Locks.clear(l); Link.tell("mw:season", Link.NOBODY, Conf.now.key_days + "|" + Math.max(0, Math.min(4, Conf.now.vault_keys))); }
    /** A few lines for anybody who asks how the season stands. */
    static String season() {
        long now = System.currentTimeMillis(); Site b = bunker(); int w = week(); StringBuilder s = new StringBuilder();
        s.append("Сезон: день ").append(day()).append(". Ключей в игре: ").append(w).append(" из 4 (сейчас бункер даёт ключ ").append(ROMAN[w - 1]).append(")");
        if (w < 4) s.append(", следующий через ").append(span(State.now.season + w * stage() - now));
        if (Locks.need() > 0) s.append(".\nЗамки хранилища Цитадели: вставлено ключей ").append(Locks.filled()).append(" из ").append(Locks.need());
        if (State.now.won > 0) s.append("; в этом сезоне оно уже вскрыто");
        if (Pass.on()) s.append(".\nВ Цитадель входят те, у кого есть ключ или кто его уже вставил, и их союзники");
        if (b != null && Conf.now.bunker_minutes > 0) s.append(".\n").append(b.name).append(" (").append(b.x).append(' ').append(b.z).append("): ").append(State.now.bunkerUntil > now ? "открыт ещё " + span(State.now.bunkerUntil - now) : State.now.bunkerNext > now ? "откроется через " + span(State.now.bunkerNext - now) : "откроется, когда на сервере кто-нибудь будет");
        if (State.now.dropAt != null && State.now.dropUntil > now) s.append(".\nГруз лежит: ").append(State.now.dropAt[0]).append(' ').append(State.now.dropAt[1]).append(' ').append(State.now.dropAt[2]).append(", ещё ").append(span(State.now.dropUntil - now));
        return s.append(".\n").append(Fresh.when()).toString();
    }
    static String span(long ms) { long m = Math.max(0, ms) / 60_000; return m >= 2880 ? m / 1440 + " дн" : m >= 120 ? m / 60 + " ч" : m >= 1 ? m + " мин" : "минуту"; }
    static void all(MinecraftServer s, String text, int colour) { for (ServerPlayer o : s.getPlayerList().getPlayers()) o.sendSystemMessage(Component.literal(text).withColor(colour)); }
    static void horn(ServerLevel l, float pitch) { for (ServerPlayer o : l.players()) l.playSound(null, o.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.MASTER, 4f, pitch); }

    // ------------------------------------------------------------------ the clock
    static void tick(MinecraftServer s) {
        if (s.getTickCount() % 20 != 7) return; ServerLevel l = s.overworld(); if (!WorldMod.on(l)) return;
        long now = System.currentTimeMillis(); if (State.now.season <= 0) { State.now.season = now; State.dirty = true; }
        boolean anybody = false; for (ServerPlayer p : l.players()) if (!p.isSpectator()) { anybody = true; break; }
        try { bunker(s, l, now, anybody); drop(s, l, now, anybody); for (ServerPlayer p : s.getPlayerList().getPlayers()) { change(p); whole(s, l, p); } holders(s, now); } catch (Throwable e) { System.err.println("[monolith_world] events: " + e); }
    }

    // ------------------------------------------------------------------ who holds the keys
    /** Keys of the old kind in somebody's bag become those of the mod. */
    private static void change(ServerPlayer p) { if (own(1) == null) return; var bag = p.getInventory(); for (int i = 0; i < bag.getContainerSize(); i++) { int k = old(bag.getItem(i)); if (k >= 1 && k <= 4) bag.setItem(i, new ItemStack(own(k), bag.getItem(i).getCount())); } }
    /** With what he carries and what is in the locks already the vault can be opened: he sees it, once a season, and is led to the locks. */
    private static void whole(MinecraftServer s, ServerLevel l, ServerPlayer p) {
        int need = Locks.need(), b = bits(p); if (need == 0 || b == 0 || Locks.done() || p.isSpectator() || Integer.bitCount((b | State.now.locks) & 15) < need) return; BlockPos at = Locks.place(); if (at == null) return;
        Long was = State.now.seen.get(p.getStringUUID()); if (was != null && was == State.now.season) return; State.now.seen.put(p.getStringUUID(), State.now.season); State.dirty = true; String who = p.getGameProfile().name();
        p.sendSystemMessage(Component.literal("Ключей хватает! Хранилище Цитадели ждёт: замки в подвале чёрной башни, " + at.getX() + " " + at.getY() + " " + at.getZ() + ". Нажми любым ключом на любой замок, остальные встанут сами.").withColor(0xF0B04A));
        if (!Brain.ARSENAL) return; Brain.run(s, l, "monolith lead " + who + " " + at.getX() + " " + at.getY() + " " + at.getZ() + " Замки хранилища"); Brain.run(s, l, "monolith scene keys " + who + " " + (b & 15) + " " + need + " " + at.getX() + " " + at.getY() + " " + at.getZ());
    }
    /** The keys each man was last seen with, as bits; and when each of his keys was last spoken of. Not kept: after a restart the first look only notes what he has. */
    private static final java.util.Map<java.util.UUID, Integer> HELD = new java.util.HashMap<>(); private static final java.util.Map<String, Long> SAID = new java.util.HashMap<>();
    static int bits(ServerPlayer p) { boolean[] has = keys(p); int b = 0; for (int i = 0; i < 4; i++) if (has[i]) b |= 1 << i; return b; }
    /** A key has come into somebody's hands: everybody hears of it, so that the keys are fought for. A key that only changes pockets back and forth is not cried out twice in ten minutes. */
    private static void holders(MinecraftServer s, long now) {
        if (!Conf.now.key_news) return;
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (p.isSpectator() || p.isCreative()) continue; int b = bits(p); Integer was = HELD.put(p.getUUID(), b); if (was == null || (b & ~was) == 0) continue;
            int n = Integer.bitCount(b), need = Math.max(1, Math.min(4, Conf.now.vault_keys)); String who = p.getGameProfile().name();
            for (int i = 0; i < 4; i++) if ((b & ~was & 1 << i) != 0) {
                Long last = SAID.put(who + i, now); if (last != null && now - last < 600_000L) continue;
                all(s, who + " держит ключ Монолита " + ROMAN[i] + ": у него " + n + " из " + need + ".", TINT[i]); Link.tell("mw:key", who, ROMAN[i] + "|" + n + "|" + need);
            }
        }
    }
    /** For the bot of the owner, which reads the console: how the season, the bunker and the load stand, who holds keys and who has opened the vault. A name that may hold a space comes last in its line. */
    static List<String> board(MinecraftServer s) {
        long now = System.currentTimeMillis(); List<String> o = new ArrayList<>(); int w = week(); Site b = bunker();
        o.add("mwboard season day=" + day() + " week=" + w + " need=" + Math.max(0, Math.min(4, Conf.now.vault_keys)) + " next_key_min=" + (w < 4 && State.now.season > 0 ? Math.max(0, State.now.season + w * stage() - now) / 60_000 : -1) + " won=" + State.now.won + " key=" + ROMAN[w - 1]);
        if (b == null || Conf.now.bunker_minutes <= 0) o.add("mwboard bunker state=off");
        else o.add("mwboard bunker state=" + (State.now.bunkerUntil > now ? "open" : "shut") + " min=" + (State.now.bunkerUntil > now ? (State.now.bunkerUntil - now) / 60_000 : State.now.bunkerNext > now ? (State.now.bunkerNext - now) / 60_000 : -1) + " x=" + b.x + " z=" + b.z + " name=" + b.name);
        boolean lies = State.now.dropAt != null && State.now.dropUntil > now;
        o.add("mwboard drop state=" + (Conf.now.drop_minutes <= 0 ? "off" : lies ? "lies" : "none") + (lies ? " x=" + State.now.dropAt[0] + " y=" + State.now.dropAt[1] + " z=" + State.now.dropAt[2] + " min=" + (State.now.dropUntil - now) / 60_000 : "") + " next_min=" + (State.now.dropNext > now ? (State.now.dropNext - now) / 60_000 : -1));
        for (ServerPlayer p : s.getPlayerList().getPlayers()) { if (p.isSpectator() || p.isCreative()) continue; boolean[] has = keys(p); StringBuilder k = new StringBuilder(); for (int i = 0; i < 4; i++) if (has[i]) k.append(k.length() > 0 ? "+" : "").append(ROMAN[i]); if (k.length() > 0) o.add("mwboard keys " + k + " " + p.getGameProfile().name()); }
        o.add("mwboard locks need=" + Locks.need() + " in=" + Locks.filled()); for (int i = 0; i < 4; i++) if ((State.now.locks >> i & 1) != 0) o.add("mwboard lock " + ROMAN[i] + " " + State.now.lockBy[i]);
        List<String> wins = State.now.wins; for (int i = Math.max(0, wins.size() - 10); i < wins.size(); i++) { String[] q = wins.get(i).split(" "); if (q.length == 3) o.add("mwboard win " + (i + 1) + " " + q[1] + " " + q[2] + " " + q[0]); }
        // for the windows of the pocket computer; the bot is not shown these (see /mw board)
        if (Locks.place() != null) o.add("mwboard citadel x=" + Locks.place().getX() + " y=" + Locks.place().getY() + " z=" + Locks.place().getZ() + (Pass.on() ? " pass=1" : "")); if (Fresh.period() > 0) o.add("mwboard fresh min=" + Math.max(0, Fresh.next() - now) / 60_000);
        o.add("mwboard end"); return o;
    }

    // ------------------------------------------------------------------ the bunker
    /** The one that is open or opens next. There are several, and they take turns by chance: after each a different one. */
    static Site bunker() {
        Layout lay = Planet.get().layout; Site b = State.now.bunkerAt.isEmpty() ? null : lay.byId(State.now.bunkerAt); if (b != null && b.type.equals("bunker")) return b;
        for (Site x : lay.sites) if (x.type.equals("bunker")) { State.now.bunkerAt = x.id; State.dirty = true; return x; } return null;
    }
    private static void another(Site last) { List<Site> l = new ArrayList<>(); for (Site x : Planet.get().layout.sites) if (x.type.equals("bunker") && x != last) l.add(x); if (!l.isEmpty()) { State.now.bunkerAt = l.get(RND.nextInt(l.size())).id; State.dirty = true; } }
    private static void bunker(MinecraftServer s, ServerLevel l, long now, boolean anybody) {
        Site b = bunker(); if (b == null || Conf.now.bunker_minutes <= 0) return;
        if (State.now.bunkerUntil > 0) {
            if (State.now.bunkerFresh) fresh(s, l, b);
            long left = State.now.bunkerUntil - now;
            if (left <= 0) shut(s, l, b, now);
            else if (left <= 5 * 60_000L && !State.now.bunkerLast && Conf.now.bunker_open_minutes > 6) { State.now.bunkerLast = true; State.dirty = true; all(s, b.name + " закроется через 5 минут.", 0xF0B04A); Link.tell("mw:last", Link.NOBODY, b.x + " " + b.z + "|5|" + b.name); }
            return;
        }
        if (State.now.bunkerNext <= 0) { State.now.bunkerNext = now + Math.max(1, Conf.now.bunker_first_minutes) * 60_000L; State.dirty = true; }
        long warn = Math.max(0, Conf.now.bunker_warn_minutes) * 60_000L, to = State.now.bunkerNext - now;
        if (!anybody) { if (to < warn) { State.now.bunkerNext = now + warn; State.now.bunkerWarned = false; State.dirty = true; } return; }       // the hour waits for somebody to come
        if (to <= 0) open(s, l, b, now);
        else if (to <= warn && !State.now.bunkerWarned) { State.now.bunkerWarned = true; State.dirty = true; all(s, b.name + " откроется через " + span(to) + ": " + b.x + " " + b.z + ". В хранилище ключ Монолита " + ROMAN[week() - 1] + ".", 0xF0B04A); horn(l, 1.3f); Link.tell("mw:warn", Link.NOBODY, b.x + " " + b.z + "|" + Math.max(1, Math.round(to / 60_000f)) + "|" + ROMAN[week() - 1] + "|" + b.name); }
    }
    static void open(MinecraftServer s, ServerLevel l, Site b, long now) {
        for (String g : new String[]{"door", "strongroom"}) { Gates.Gate q = Gates.find(b.id + "." + g); if (q != null) Gates.set(q, 1); }
        State.now.bunkerUntil = now + Math.max(1, Conf.now.bunker_open_minutes) * 60_000L; State.now.bunkerWarned = false; State.now.bunkerLast = false; State.now.bunkerFresh = true; State.dirty = true;
        all(s, b.name + " ОТКРЫТ на " + span(State.now.bunkerUntil - now) + ": " + b.x + " " + b.z + ". Охрана на местах, в хранилище ключ Монолита " + ROMAN[week() - 1] + ".", 0xE8605A); horn(l, 0.8f); Link.tell("mw:open", Link.NOBODY, b.x + " " + b.z + "|" + Math.max(1, Conf.now.bunker_open_minutes) + "|" + ROMAN[week() - 1] + "|" + b.name);
    }
    static void shut(MinecraftServer s, ServerLevel l, Site b, long now) {
        for (String g : new String[]{"door", "strongroom"}) { Gates.Gate q = Gates.find(b.id + "." + g); if (q != null) Gates.set(q, 0); }
        State.now.bunkerUntil = 0; State.now.bunkerFresh = false; State.now.bunkerNext = now + Math.max(1, Conf.now.bunker_minutes) * 60_000L; State.dirty = true;
        another(b); Site n = bunker();
        all(s, b.name + " закрыт. Кто остался внутри, выйдет рычагом у ворот. Через " + span(State.now.bunkerNext - now) + " откроется " + n.name + ": " + n.x + " " + n.z + ".", 0xB8C0C8); Link.tell("mw:shut", Link.NOBODY, Math.max(1, Conf.now.bunker_minutes) + "|" + b.name);
    }
    /** When the first man is near enough for the place to be there: the guards are back at their posts, the chests are full again and the key lies in its box. */
    private static void fresh(MinecraftServer s, ServerLevel l, Site b) {
        List<Mark> ms = b.marks(); Mark box = null; for (Mark m : ms) if (m.kind.equals("keybox")) box = m;
        if (box == null) { State.now.bunkerFresh = false; return; }
        BlockPos kp = new BlockPos(box.x, box.y, box.z); if (!l.isLoaded(kp) || !Mend.ready(l, kp) || l.getNearestPlayer(b.x + 0.5, b.y, b.z + 0.5, 170, false) == null) return;
        String was = State.now.done.getOrDefault(b.id, ""); char[] d = new char[ms.size()]; for (int i = 0; i < d.length; i++) d[i] = i < was.length() ? was.charAt(i) : '0';
        for (int i = 0; i < d.length; i++) {
            Mark m = ms.get(i);
            if (m.kind.equals("loot")) d[i] = '0';
            else if (m.kind.equals("garrison")) {
                List<Entity> old = l.getEntities((Entity) null, new AABB(m.x - 1, m.y - 1, m.z - 1, m.x + 2, m.y + 3, m.z + 2), q -> Brain.id(q).equals("monolith_f35b:garrison"));
                if (old.isEmpty()) { d[i] = '0'; continue; }
                for (Entity e : old) try { e.getClass().getMethod("last", boolean.class).invoke(e, !Conf.now.bunker_reinforce); } catch (ReflectiveOperationException | RuntimeException x) { /* a mod from before 9.18: its fallen are replaced */ }
                for (Entity e : old) try { for (String name : new String[]{"withdraw", "deploy"}) { Method f = e.getClass().getDeclaredMethod(name, ServerLevel.class); f.setAccessible(true); f.invoke(e, l); } } catch (Throwable x) { e.discard(); d[i] = '0'; }
            }
        }
        State.now.done.put(b.id, new String(d)); State.dirty = true;
        Brain.wake(s, l, b, 64, true);
        Container c = HopperBlockEntity.getContainerAt(l, kp);
        if (c != null) {
            for (int i = 0; i < c.getContainerSize(); i++) if (keyOf(c.getItem(i)) > 0) c.setItem(i, ItemStack.EMPTY);
            int w = week(); c.setItem(13, key(w)); if (w > 1 && RND.nextInt(4) == 0) c.setItem(11, key(1 + RND.nextInt(w - 1))); c.setChanged();
        }
        State.now.bunkerFresh = false; State.dirty = true;
    }

    // ------------------------------------------------------------------ the load from the sky
    private static void drop(MinecraftServer s, ServerLevel l, long now, boolean anybody) {
        if (State.now.dropAt != null && now > State.now.dropUntil) {                               // nobody came for the last one in time
            BlockPos at = new BlockPos(State.now.dropAt[0], State.now.dropAt[1], State.now.dropAt[2]);
            if (l.isLoaded(at)) { clear(l, at); State.now.dropAt = null; State.dirty = true; } else if (now > State.now.dropUntil + 6 * 3_600_000L) { State.now.dropAt = null; State.dirty = true; } else l.getChunkSource().addTicketWithRadius(TicketType.PORTAL, new ChunkPos(at), 1);       // far from everybody: its land is brought up to be tidied
        }
        if (Conf.now.drop_minutes <= 0) return;
        if (State.now.dropNext <= 0) { State.now.dropNext = now + Math.max(1, Conf.now.drop_minutes) * 30_000L; State.dirty = true; }
        if (!anybody || now < State.now.dropNext || State.now.dropAt != null) return;
        List<ServerPlayer> ps = new ArrayList<>(); for (ServerPlayer p : l.players()) if (!p.isSpectator()) ps.add(p); if (ps.isEmpty()) return;
        // the spot is chosen, and only when its land is there does the load come down: far from everybody that takes the game a while
        if (coming == null) {
            ServerPlayer p = ps.get(RND.nextInt(ps.size())); coming = Conf.now.drop_anywhere ? anywhere() : spot(p.getBlockX(), p.getBlockZ()); waited = now; if (coming == null) { State.now.dropNext = now + 120_000L; State.dirty = true; return; }
        }
        ChunkPos at = new ChunkPos(coming[0] >> 4, coming[1] >> 4); l.getChunkSource().addTicketWithRadius(TicketType.PORTAL, at, 1);
        if (!l.hasChunk(at.x, at.z)) { if (now - waited > 120_000L) coming = null; return; }
        int[] q = coming; coming = null; State.now.dropNext = now + Math.max(1, Conf.now.drop_minutes) * 60_000L; State.dirty = true; land(s, l, q[0], q[1], now);
    }
    private static int[] coming; private static long waited;
    /** Dry land that is nobody's plot, anywhere in the world. */
    static int[] anywhere() {
        Layout lay = Planet.get().layout; Layout.Col c = new Layout.Col();
        for (int k = 0; k < 400; k++) {
            int x = RND.nextInt(Geo.SIZE - 256) - Geo.HALF + 128, z = RND.nextInt(Geo.SIZE - 256) - Geo.HALF + 128; if (lay.at(x, z) != null) continue;
            lay.col(x, z, c); if (c.site != null || c.wet || c.road != 0 || c.h < Geo.SEA + 1.5) continue; return new int[]{x, z};
        }
        return null;
    }
    /** How long a load lies: as long as the owner says, and longer when even the nearest man needs that time to come to it. */
    private static long lies(ServerLevel l, int x, int z) { double d = 1e9; for (ServerPlayer p : l.players()) if (!p.isSpectator()) d = Math.min(d, Geo.dist(x, z, p.getX(), p.getZ())); return Math.max(Math.max(1, Conf.now.drop_live_minutes), d > 1e8 ? 0 : 8 + Math.round(d / 420)) * 60_000L; }
    /** Dry land that is nobody's plot, a few hundred blocks from a point. */
    static int[] spot(int px, int pz) {
        Layout lay = Planet.get().layout; Layout.Col c = new Layout.Col();
        for (int k = 0; k < 24; k++) {
            double a = RND.nextDouble() * Math.PI * 2, r = 220 + RND.nextInt(480); int x = Geo.wrap(px + (int) (Math.cos(a) * r)), z = Geo.wrap(pz + (int) (Math.sin(a) * r));
            if (Math.abs(x) > Geo.HALF - 64 || Math.abs(z) > Geo.HALF - 64 || lay.at(x, z) != null) continue;
            lay.col(x, z, c); if (c.site != null || c.wet || c.road != 0 || c.h < Geo.SEA + 1.5) continue;
            return new int[]{x, z};
        }
        return null;
    }
    static void land(MinecraftServer s, ServerLevel l, int x, int z, long now) {
        l.getChunk(x >> 4, z >> 4); int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z); BlockPos at = new BlockPos(x, y, z);
        l.setBlock(at, Blocks.BARREL.defaultBlockState(), 3);
        Brain.run(s, l, "data merge block " + x + " " + y + " " + z + " {LootTable:\"monolith_world:chests/drop" + (Brain.ARSENAL ? "" : "_plain") + "\"}");
        BlockPos fire = hearth(l, at); if (!fire.equals(at.above())) l.setBlock(fire.below(), Blocks.HAY_BLOCK.defaultBlockState(), 3); Brain.run(s, l, "setblock " + fire.getX() + " " + fire.getY() + " " + fire.getZ() + " minecraft:campfire[lit=true,signal_fire=true]");
        State.now.dropAt = new int[]{x, y, z}; long live = lies(l, x, z); State.now.dropUntil = now + live; State.dirty = true;
        all(s, "Сброс груза: " + x + " " + y + " " + z + " (" + Planet.get().layout.where(x, z) + "). Дым видно издалека, лежит " + span(State.now.dropUntil - now) + ".", 0x6FD0FF); Link.tell("mw:drop", Link.NOBODY, x + " " + y + " " + z + "|" + Math.max(1, live / 60_000) + "|" + Planet.get().layout.where(x, z));
        for (ServerPlayer o : l.players()) l.playSound(null, o.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.MASTER, 3f, 0.7f);
    }
    /** Where its fire burns: beside it on bare ground, on grass, snow or a bed of flowers alike, and on the barrel itself when it has come down between trunks. */
    private static BlockPos hearth(ServerLevel l, BlockPos at) {
        for (Direction d : new Direction[]{Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH}) { BlockPos q = at.relative(d); var b = l.getBlockState(q); if (b.getFluidState().isEmpty() && (b.isAir() || b.canBeReplaced() || b.getCollisionShape(l, q).isEmpty())) return q; }
        return at.above();
    }
    private static void clear(ServerLevel l, BlockPos at) {
        BlockEntity be = l.getBlockEntity(at); if (be instanceof RandomizableContainerBlockEntity r) { r.setLootTable(null); r.clearContent(); }
        if (l.getBlockState(at).is(Blocks.BARREL)) l.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
        for (Direction d : new Direction[]{Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH, Direction.UP}) { BlockPos fire = at.relative(d); if (l.getBlockState(fire).is(Blocks.CAMPFIRE)) { l.setBlock(fire, Blocks.AIR.defaultBlockState(), 3); if (l.getBlockState(fire.below()).is(Blocks.HAY_BLOCK)) l.setBlock(fire.below(), Blocks.DIRT.defaultBlockState(), 3); } }
    }
}
