package com.monolith.f35b.war;

import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.PickupEntity;
import com.monolith.f35b.entity.RopeEntity;
import com.monolith.f35b.entity.WreckEntity;
import com.monolith.f35b.os.OsServer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.UUID;

/** What was taken from others, and the medals for it. */
public final class Trophies {
    public static final class Trophy { public String id = "", type = "", from = "", whose = "", how = ""; public long time; public int kills; }
    private static final int MOST = 60;
    /** What has to be done how often, and what it is called. */
    private record Medal(String feat, int n, String ru, String en) { }
    private static final Medal[] MEDALS = {
            new Medal("ground", 1, "Первая кровь", "First blood"), new Medal("ground", 10, "Истребитель танков", "Tank killer"), new Medal("ground", 50, "Гроза брони", "Scourge of armour"),
            new Medal("air", 1, "Первый сбитый", "First one down"), new Medal("air", 5, "Ас", "Ace"), new Medal("air", 25, "Хозяин неба", "Master of the sky"),
            new Medal("sea", 1, "Потопитель", "Ship breaker"), new Medal("sea", 5, "Морской волк", "Sea wolf"),
            new Medal("far", 1, "За горизонт", "Beyond the horizon"), new Medal("far", 10, "Дальнобойщик", "Long arm"),
            new Medal("trophy", 1, "Трофейщик", "Trophy hunter"), new Medal("trophy", 5, "Чужой гараж", "Somebody else's garage"), new Medal("trophy", 20, "Коллекционер", "Collector"),
            new Medal("warden", 1, "Гроза Монолита", "Bane of the Monolith"), new Medal("warden", 10, "Охотник на Хранителей", "Warden hunter"),
            new Medal("arena", 1, "Первая победа", "First victory"), new Medal("arena", 10, "Гладиатор", "Gladiator"), new Medal("arena", 50, "Легенда арены", "Legend of the arena")};

    // ------------------------------------------------------------------ feats
    /** How many medals so many of this feat have brought. */
    static int medals(String feat, int n) { int k = 0; for (Medal d : MEDALS) if (d.feat.equals(feat) && n >= d.n) k++; return k; }
    static void feat(ServerPlayer p, String what) {
        War.Man m = War.man(p); int n = m.feats.merge(what, 1, Integer::sum); War.dirty = true;
        for (Medal d : MEDALS) if (d.feat.equals(what) && d.n == n) { War.card(p, "Награда: " + d.ru, "Medal: " + d.en, "КПК → «Трофеи»", "Pocket computer, Trophies", 0xF0B04A); Jobs.xp(p, 50); com.monolith.f35b.os.Link.tell("ml:medal", p.getGameProfile().name(), d.ru); }
    }
    /** The machine that made the kill keeps count, if it is a trophy of its driver. */
    static void scored(ServerPlayer p, UUID mount) { if (mount != null) for (Trophy t : War.man(p).trophies) if (t.id.equals(mount.toString())) { t.kills++; War.dirty = true; } }

    // ------------------------------------------------------------------ taking
    private static void add(ServerPlayer p, UUID id, String type, String whose, String from, String how) {
        War.Man m = War.man(p); long now = War.now();
        for (Trophy t : m.trophies) if (t.id.equals(id.toString()) || t.whose.equals(whose) && t.type.equals(type) && now - t.time < 86_400_000L) return;       // two friends driving off in each other's tank all day
        Trophy t = new Trophy(); t.id = id.toString(); t.type = type; t.whose = whose; t.from = from; t.how = how; t.time = now; m.trophies.add(t);
        while (m.trophies.size() > MOST) m.trophies.remove(0);
        War.dirty = true; feat(p, "trophy"); Jobs.xp(p, 60); Jobs.pay(p, 200);
        CompoundTag c = new CompoundTag(); c.putString("type", type); c.putString("from", from); c.putString("how", how); OsServer.tell(p, "trophy", c);
    }
    /** Driven off and kept long enough for the beacon to be found. */
    public static void stolen(String thief, UUID id, String type, UUID owner) {
        if (War.server == null || War.friends(UUID.fromString(thief), owner)) return;
        ServerPlayer p = War.server.getPlayerList().getPlayer(UUID.fromString(thief)); if (p == null) return;
        add(p, id, type, owner.toString(), War.nameOfMan(owner.toString()), "stolen");
    }
    /** A wreck stands on its feet again: it belongs to whoever dragged it here, or to the nearest man if it was mended where it lay. */
    public static void raised(ServerLevel l, Entity made, String[] left, UUID hauler) {
        if (War.server == null || Arena.here(l)) return;
        ServerPlayer p = hauler == null ? null : l.getServer().getPlayerList().getPlayer(hauler);
        if (p == null && l.getNearestPlayer(made, 40) instanceof ServerPlayer n) p = n;
        if (p == null || left == null || left[0].equals(p.getStringUUID()) || War.friends(p.getUUID(), UUID.fromString(left[0]))) return;
        add(p, made.getUUID(), Blame.type(made), left[0], left[1], "raised");
    }

    // ------------------------------------------------------------------ the recovery truck
    /** One key at the wheel of a repair truck: the cable goes onto the nearest dead or empty machine, or comes off. */
    public static void hook(PickupEntity truck, Player p) {
        RopeEntity old = truck.solid().rope(); if (old != null) { old.let(false); say(p, "winch_off"); return; }
        if (!(truck.level() instanceof ServerLevel l)) return;
        Entity best = null; double near = 1e9;
        for (Entity e : l.getEntities(truck, truck.getBoundingBox().inflate(14, 6, 14).expandTowards(0, -12, 0), e -> e instanceof Heavy h && h.solid().rope() == null && !e.isVehicle() && (!(e instanceof WreckEntity w) || w.hull()))) {
            double d = e.distanceToSqr(truck) * (e instanceof WreckEntity ? 0.25 : 1); if (d < near) { near = d; best = e; }
        }
        RopeEntity r = best == null ? null : RopeEntity.link(l, truck, (Heavy) best);
        if (r == null) { say(p, "winch_none"); return; }
        r.winch = true; if (best instanceof WreckEntity w) w.hauler = p.getUUID();
        say(p, "winch_on");
    }
    private static void say(Player p, String k) { p.displayClientMessage(Component.translatable("hud.monolith_f35b." + k), true); }

    // ------------------------------------------------------------------ to the screen
    static void write(ServerPlayer p) {
        War.Man m = War.man(p); CompoundTag t = new CompoundTag(), f = new CompoundTag(); ListTag l = new ListTag(), d = new ListTag();
        m.feats.forEach(f::putInt); t.put("feats", f);
        for (int i = m.trophies.size() - 1; i >= 0; i--) { Trophy o = m.trophies.get(i); CompoundTag c = new CompoundTag(); c.putString("t", o.type); c.putString("f", o.from); c.putString("h", o.how); c.putLong("at", o.time); c.putInt("k", o.kills); l.add(c); }
        for (Medal o : MEDALS) { CompoundTag c = new CompoundTag(); c.putString("ru", o.ru); c.putString("en", o.en); c.putString("f", o.feat); c.putInt("n", o.n); d.add(c); }
        t.put("list", l); t.put("medals", d); OsServer.tell(p, "trophies", t);
    }
    static List<Trophy> of(ServerPlayer p) { return War.man(p).trophies; }
    private Trophies() { }
}
