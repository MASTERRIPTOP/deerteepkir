package com.monolith.f35b.war;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.act.Captive;
import com.monolith.f35b.block.Army;
import com.monolith.f35b.entity.GarrisonEntity;
import com.monolith.f35b.entity.GunBridge;
import com.monolith.f35b.entity.MonolithVehicle;
import com.monolith.f35b.entity.PickupEntity;
import com.monolith.f35b.entity.Seats;
import com.monolith.f35b.entity.Sides;
import com.monolith.f35b.entity.SoldierEntity;
import com.monolith.f35b.os.OsServer;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Men who are taken alive. A raider who is badly hurt and alone, or feels a barrel at his back, puts his hands up; with a tie or cuffs on his wrists he goes where he is led,
 * also into a vehicle, and at a standard of one's country, at one's own flag or at the spawn he is taken over. In the cells he may tell of a cache, or his own people pay for him.
 * A player whom somebody holds can be bought free: his captor names a price, and he, a friend or his country's treasury pays it.
 */
public final class Prison {
    private Prison() { }
    /** What is with him: he fights; his hands are up; they are tied; he runs for his life. */
    public static final int FREE = 0, UP = 1, TIED = 2, RUNS = 3;
    /** One in the cells of a country. */
    public static final class Held { public String id = "", name = "", by = ""; public int role; public long at; public boolean asked; }
    /** Somebody has told where it is: what lies there is put down when the first man comes near. */
    public static final class Cache { public int x, y, z; public String nation = "", from = ""; public long till, mark; public boolean laid; }
    private static final int CELLS = 12, HOUR = 3_600_000, DAY = 86_400_000;
    private static final Random RND = new Random();
    /** For the trials: whoever can give himself up does, and whoever is asked talks. */
    public static volatile boolean sure;
    private static final Map<UUID, Integer> LAST = new HashMap<>(), BACK = new HashMap<>();

    static void init() {
        UseEntityCallback.EVENT.register((p, l, hand, e, hit) -> {
            if (hand != InteractionHand.MAIN_HAND || !(e instanceof SoldierEntity s) || !s.isAlive() || Captive.held(p)) return InteractionResult.PASS;
            if (!(p instanceof ServerPlayer q)) return s.act() == SoldierEntity.HANDS_UP || s.act() == SoldierEntity.HANDS_TIED ? InteractionResult.SUCCESS : InteractionResult.PASS;
            return s.yield == UP || s.yield == TIED ? touch(q, s) : InteractionResult.PASS;
        });
    }

    // ------------------------------------------------------------------ giving up
    /** The great men of the Monolith, the heavy ones and those who came to storm a hill do not give up. */
    private static boolean fit(SoldierEntity s) { return Conf.main.prisoners && s.yield == FREE && s.isAlive() && Sides.ENEMY.equals(s.side) && s.role != SoldierEntity.HEAVY && s.role != SoldierEntity.WARDEN && s.home != null && !(s instanceof com.monolith.f35b.entity.WarlordEntity) && !s.isPassenger() && !s.onRamp(); }
    private static boolean alone(SoldierEntity s, double r) { return s.level().getEntitiesOfClass(SoldierEntity.class, s.getBoundingBox().inflate(r), o -> o != s && o.isAlive() && o.yield == FREE && o.friend(s)).isEmpty(); }
    /** He has been hit and still stands: badly hurt and with nobody beside him he throws his rifle away. Each asks himself once. */
    public static void hurt(SoldierEntity s, Entity by) {
        if (!(by instanceof ServerPlayer p) || !fit(s) || s.wavered || s.getHealth() > s.getMaxHealth() * 0.4f || !alone(s, 14)) return; s.wavered = true; if (sure || RND.nextInt(100) < Conf.main.surrender_percent) up(s, p);
    }
    /** Our own guns and those of the weapons mod. */
    private static boolean gun(ItemStack s) { return !s.isEmpty() && (s.getItem().getClass().getSimpleName().contains("Gun") || GunBridge.isGun(s)); }
    /** Whoever comes up to a man from behind with a gun in his hands has him. */
    private static void behind(ServerPlayer p) {
        SoldierEntity best = null; if (!p.isSpectator() && !p.isPassenger() && p.isAlive() && gun(p.getMainHandItem())) {
            Vec3 e = p.getEyePosition(), d = p.getLookAngle();
            for (SoldierEntity s : p.level().getEntitiesOfClass(SoldierEntity.class, p.getBoundingBox().inflate(4.5), s -> fit(s) && s.enemy() != p)) { Vec3 v = s.position().add(0, 1.2, 0).subtract(e); if (v.length() < 4.2 && v.normalize().dot(d) > 0.93 && Vec3.directionFromRotation(0, s.getYRot()).dot(v) > 0 && alone(s, 7)) best = s; }
        }
        if (best == null) { BACK.remove(p.getUUID()); return; } if (BACK.merge(p.getUUID(), 1, Integer::sum) < 3) return; BACK.remove(p.getUUID()); up(best, p);
    }
    static void up(SoldierEntity s, ServerPlayer p) {
        s.give(UP); s.since = s.level().getGameTime(); s.level().playSound(null, s.getX(), s.getY(), s.getZ(), SoundEvents.VILLAGER_NO, SoundSource.HOSTILE, 1f, 0.75f);
        War.note(p, name(s) + " сдаётся! Свяжи его: стяжка или наручники, правая кнопка", name(s) + " gives up! Tie him: a zip tie or cuffs, right button");
    }
    private static String name(SoldierEntity s) { return s.getCustomName() == null ? "?" : s.getCustomName().getString(); }

    private static InteractionResult touch(ServerPlayer p, SoldierEntity s) {
        int now = War.server.getTickCount(); Integer was = LAST.put(p.getUUID(), now); if (was != null && now - was <= Captive.FRESH) return InteractionResult.SUCCESS; ItemStack it = p.getMainHandItem();
        if (s.yield == UP) {
            boolean cuffs = it.is(Captive.CUFFS); if (!cuffs && !it.is(Captive.TIE_ITEM)) { War.note(p, "Возьми в руку стяжку или наручники", "Take a zip tie or cuffs in your hand"); return InteractionResult.SUCCESS; }
            if (!p.isCreative()) it.shrink(1); s.cuffed = cuffs; s.captor = p.getUUID(); s.waits = false; s.since = s.level().getGameTime(); s.give(TIED); s.level().playSound(null, s.getX(), s.getY(), s.getZ(), cuffs ? SoundEvents.ARMOR_EQUIP_CHAIN.value() : SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.9f, 1.4f);
            War.note(p, name(s) + " в плену и идёт за тобой. Сдай его у своего штандарта, флага или на спавне", name(s) + " is your prisoner and follows you. Hand him over at your standard, flag or the spawn"); Ops.alive(s, p); return InteractionResult.SUCCESS;
        }
        if (!p.getUUID().equals(s.captor)) { s.captor = p.getUUID(); s.waits = false; War.note(p, "Теперь " + name(s) + " идёт за тобой", name(s) + " follows you now"); return InteractionResult.SUCCESS; }
        if (p.isShiftKeyDown()) { ItemStack back = new ItemStack(s.cuffed ? Captive.CUFFS : Captive.TIE_ITEM); if (!p.isCreative() && !p.getInventory().add(back)) p.drop(back, false); flee(s); War.note(p, "Ты отпустил его", "You let him go"); return InteractionResult.SUCCESS; }
        s.waits = !s.waits; War.note(p, s.waits ? name(s) + " стоит и ждёт. Присесть и нажать: отпустить" : name(s) + " идёт за тобой", s.waits ? name(s) + " waits here. Crouch and click to let him go" : name(s) + " follows you"); return InteractionResult.SUCCESS;
    }
    private static void flee(SoldierEntity s) { s.stopRiding(); s.captor = null; s.since = s.level().getGameTime(); s.give(RUNS); }

    // ------------------------------------------------------------------ led about
    /** Every tick of one who fights no more. */
    public static void tick(SoldierEntity s, ServerLevel l) {
        int beat = s.tickCount + s.getId(); long now = l.getGameTime();
        if (s.yield == RUNS) { if (beat % 20 == 0) { Player n = l.getNearestPlayer(s, 40); Vec3 v = n == null ? new Vec3(RND.nextGaussian(), 0, RND.nextGaussian()) : s.position().subtract(n.position()).multiply(1, 0, 1); v = v.normalize().scale(16); s.walk(s.position().add(v), 1.5); if (now - s.since > 160 && (n == null || n.distanceTo(s) > 22) || now - s.since > 500) s.discard(); } return; }
        if (s.yield == UP) {
            s.halt(); if (beat % 10 != 0) return; Player n = l.getNearestPlayer(s.getX(), s.getY(), s.getZ(), 16, e -> e instanceof Player q && !q.isSpectator() && q.isAlive()); if (n != null) { s.since = Math.max(s.since, now - 500); s.eyes(n.getEyePosition()); }
            if (now - s.since > 600) flee(s); return;                                                                                       // nobody has come for him
        }
        ServerPlayer c = s.captor == null ? null : l.getServer().getPlayerList().getPlayer(s.captor); if (c == null || c.level() != l || !c.isAlive() || c.distanceTo(s) > 90) { s.halt(); if (now - s.since > 2400) flee(s); return; } if (beat % 20 == 0) s.since = now;
        Entity v = c.getVehicle(); if (s.isPassenger()) { if (s.getVehicle() != v) { s.stopRiding(); Vec3 k = c.position().add(c.getLookAngle().multiply(-1.2, 0, -1.2)); if (c.distanceTo(s) > 3 || !l.noCollision(s)) s.setPos(k.x, c.getY(), k.z); } return; }
        double d = c.distanceTo(s); if (s.waits) { s.halt(); s.eyes(c.getEyePosition()); return; }
        if (v instanceof MonolithVehicle) { if (beat % 10 == 0) { if (s.getBoundingBox().inflate(3.5).intersects(v.getBoundingBox())) { if (!board(s, v)) { s.halt(); if (beat % 100 < 10) War.note(c, "Для пленного нет места", "No seat for the prisoner"); } } else s.walk(v.position(), 1.4); } return; }
        if (d > 3.4) { if (beat % 8 == 0) s.walk(c.position(), d > 9 ? 1.5 : 1.15); if (d > 14 && s.getNavigation().isDone() && c.onGround()) { if (++s.lags > 100) { s.lags = 0; Vec3 k = c.position().add(c.getLookAngle().multiply(-1.4, 0, -1.4)); if (l.noCollision(s, s.getBoundingBox().move(k.subtract(s.position())))) s.setPos(k.x, k.y, k.z); } } else s.lags = 0; } else { s.halt(); s.eyes(c.getEyePosition()); }
        if (beat % 20 == 0 && d < 12) { String at = place(l, c); if (at != null) hand(l, s, c); }
    }
    /** Only on a place that is not at any controls. */
    private static boolean board(SoldierEntity s, Entity v) {
        if (v instanceof PickupEntity c) { boolean room = false; for (int i = 1; i < c.spec.seats.length; i++) if (i != c.spec.gunner() && c.in(i) == null) room = true; return room && s.startRiding(v, true, false); }
        if (!(v instanceof Seats.Host h)) return false; Seats q = h.seats(); for (int i = q.count() - 1; i >= 1; i--) if (q.role(i) == Seats.RIDER && q.in(i) == null) return s.startRiding(v, true, false); return false;
    }
    /** Whether his own people are here to take a prisoner over; null: they are not. */
    private static String place(ServerLevel l, ServerPlayer c) {
        String n = War.side(c); if (l == War.server.overworld()) { if (!n.isEmpty()) for (War.Region r : War.st.regions.values()) if (r.own.equals(n) && r.at != 0) { BlockPos b = BlockPos.of(r.at); if (b.closerToCenterThan(c.position(), 16)) return "land"; } if (l.getRespawnData().pos().closerToCenterThan(c.position(), 40)) return "spawn"; }
        for (GarrisonEntity g : l.getEntitiesOfClass(GarrisonEntity.class, c.getBoundingBox().inflate(14), g -> g.owner() != null && !g.hostile())) if (g.owner().equals(c.getUUID()) || War.friends(g.owner(), c.getUUID())) return "flag"; return null;
    }
    private static int worth(int role) { return switch (role) { case SoldierEntity.OFFICER -> 600; case SoldierEntity.SNIPER, SoldierEntity.TANK_HUNTER, SoldierEntity.AIR_DEFENCE -> 260; case SoldierEntity.MG, SoldierEntity.JAMMER, SoldierEntity.MEDIC -> 210; default -> 160; }; }
    private static void hand(ServerLevel l, SoldierEntity s, ServerPlayer c) {
        War.Man m = War.man(c); long day = War.now() / DAY; if (m.tookDay != day) { m.tookDay = day; m.took = 0; } int pay = worth(s.role); if (++m.took > 10) pay /= 4; Jobs.pay(c, pay); Jobs.xp(c, s.role == SoldierEntity.OFFICER ? 80 : 30); Jobs.did(c, "raid", "", 1); War.Nation n = War.st.nations.get(m.nation); String who = name(s);
        if (n != null) { if (n.cells.size() >= CELLS) n.cells.remove(0); Held h = new Held(); h.id = s.getStringUUID(); h.name = who; h.role = s.role; h.by = c.getGameProfile().name(); h.at = War.now(); n.cells.add(h); War.note(n.id, h.by + " сдаёт пленного: " + who, h.by + " hands over a prisoner: " + who); }
        if (s.cuffed && !c.isCreative()) { ItemStack back = new ItemStack(Captive.CUFFS); if (!c.getInventory().add(back)) c.drop(back, false); } l.playSound(null, s.getX(), s.getY(), s.getZ(), SoundEvents.IRON_DOOR_CLOSE, SoundSource.PLAYERS, 1f, 0.8f); l.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, s.getX(), s.getY() + 1, s.getZ(), 10, 0.25, 0.5, 0.25, 0.01); s.discard();
        War.card(c, "ПЛЕННЫЙ СДАН", "PRISONER HANDED OVER", who + ": +" + War.num(pay) + " кр" + (n == null ? "" : ". Допросить: КПК, «Страна», «Люди»"), who + ": +" + War.num(pay) + " cr" + (n == null ? "" : ". Question him: PDA, Country, People"), 0x4CD08C); War.dirty = true; War.mine(c);
    }

    // ------------------------------------------------------------------ the cells
    static boolean hear(ServerPlayer p, String op, CompoundTag t) {
        if (!op.startsWith("cell.")) return false; War.Man m = War.man(p); War.Nation n = War.st.nations.get(m.nation); String id = t.getStringOr("id", "");
        switch (op) {
            case "cell.ask", "cell.sell", "cell.free" -> {
                if (n == null) return true; if (m.role < War.OFFICER) { War.note(p, "Это решает офицер", "An officer decides that"); return true; } Held h = null; for (Held q : n.cells) if (q.id.equals(id)) h = q; if (h == null) return true;
                if (op.equals("cell.ask")) { if (!h.asked) ask(p, n, h); }
                else { n.cells.remove(h); if (op.equals("cell.sell")) { int v = worth(h.role) * 3 / 2; n.gold += v; War.note(n.id, "За пленного " + h.name + " заплатили: в казну +" + War.num(v) + " кр", "Paid for " + h.name + ": +" + War.num(v) + " cr to the treasury"); } else War.note(n.id, h.name + " отпущен", h.name + " is set free"); }
            }
            case "cell.price" -> price(p, m, id, t.getLongOr("n", 0));
            case "cell.pay" -> pay(p, id, t.getBooleanOr("gold", false));
            default -> { }
        }
        War.dirty = true; return true;
    }
    private static void ask(ServerPlayer p, War.Nation n, Held h) {
        h.asked = true; if (!sure && h.role != SoldierEntity.OFFICER && RND.nextInt(100) >= 60) { War.note(p, h.name + " молчит", h.name + " says nothing"); return; }
        ServerLevel l = War.server.overworld(); double x = p.getX(), z = p.getZ(); if (p.level() != l) { x = l.getRespawnData().pos().getX(); z = l.getRespawnData().pos().getZ(); } int[] at = Ops.find(l, x, z, 320, 820, 0, Math.PI * 2, 6, 60); if (at == null) { War.note(p, h.name + " клянётся, что ничего не знает", h.name + " swears that he knows nothing"); return; }
        Cache c = new Cache(); c.x = at[0]; c.z = at[1]; c.y = Boss.height(l, c.x, c.z); c.nation = n.id; c.from = h.name; c.till = War.now() + 3L * HOUR; c.mark = OsServer.mark("n:" + n.id, c.x, c.y, c.z, 3, "Тайник рейдеров", h.name); War.st.caches.add(c);
        for (ServerPlayer q : War.citizens(n.id)) { War.card(q, "ОН ЗАГОВОРИЛ", "HE TALKS", "Тайник рейдеров: " + c.x + " / " + c.z + ". Метка на карте, три часа", "A cache of the raiders: " + c.x + " / " + c.z + ". It is on the map for three hours", 0xF0B04A); OsServer.freshen(q); } lead(p, c);
    }
    private static void lead(ServerPlayer p, Cache c) { CompoundTag t = new CompoundTag(); t.putInt("x", c.x); t.putInt("y", c.y); t.putInt("z", c.z); t.putString("n", "Тайник рейдеров"); OsServer.tell(p, "lead", t); }

    // ------------------------------------------------------------------ the caches
    static void second() {
        if (War.server == null) return; for (ServerPlayer p : List.copyOf(War.players())) behind(p); if (War.st.caches.isEmpty()) return; ServerLevel l = War.server.overworld(); long now = War.now();
        for (Cache c : List.copyOf(War.st.caches)) {
            if (now > c.till) { drop(c); continue; } ServerPlayer near = null; double d = 1e9; for (ServerPlayer p : l.players()) { if (p.isSpectator()) continue; double q = Math.hypot(p.getX() - c.x, p.getZ() - c.z); if (q < d) { d = q; near = p; } }
            if (!c.laid) { if (d < 72 && l.isPositionEntityTicking(new BlockPos(c.x, c.y, c.z))) lay(l, c); } else if (d < 4 && Math.abs(near.getY() - c.y) < 5) { War.note(c.nation, near.getGameProfile().name() + " находит тайник рейдеров", near.getGameProfile().name() + " finds the cache of the raiders"); Jobs.xp(near, 40); drop(c); }
        }
    }
    private static void drop(Cache c) { War.st.caches.remove(c); OsServer.unmark("n:" + c.nation, c.mark); War.dirty = true; for (ServerPlayer p : War.citizens(c.nation)) OsServer.freshen(p); }
    private static BlockState of(String id) { Block b = Army.BLOCKS.get(id); return b == null ? Blocks.BARREL.defaultBlockState() : b.defaultBlockState(); }
    private static BlockPos put(ServerLevel l, int x, int z, BlockState s) { BlockPos p = new BlockPos(x, l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z); if (!l.getBlockState(p).canBeReplaced() || !l.getBlockState(p).getFluidState().isEmpty()) return null; l.setBlock(p, s, 3); return p; }
    private static void goods(ServerLevel l, BlockPos b, String table) { if (b != null && l.getBlockEntity(b) instanceof RandomizableContainerBlockEntity c) c.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, MonolithF35B.id(table)), RND.nextLong()); }
    /** Two boxes under a net, a dead fire and three men who have been told to wait here. */
    private static void lay(ServerLevel l, Cache c) {
        c.laid = true; War.dirty = true; c.y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.x, c.z); goods(l, put(l, c.x, c.z, Blocks.BARREL.defaultBlockState()), "chests/cache"); goods(l, put(l, c.x + 1, c.z, of("ammo_crate")), "chests/rounds"); put(l, c.x, c.z + 1, of("drum_olive")); put(l, c.x - 2, c.z - 2, Blocks.CAMPFIRE.defaultBlockState()); put(l, c.x + 2, c.z - 1, of("sandbags_olive")); put(l, c.x + 2, c.z + 1, of("sandbags_olive"));
        for (int i = 0; i < 3; i++) { SoldierEntity s = MonolithF35B.SOLDIER.create(l, EntitySpawnReason.EVENT); if (s == null) return; double a = i * 2.1 + 0.6; int x = (int) Math.round(c.x + Math.cos(a) * 4), z = (int) Math.round(c.z + Math.sin(a) * 4); BlockPos at = new BlockPos(x, l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z); s.side = Sides.ENEMY; s.role = i == 1 ? SoldierEntity.MG : SoldierEntity.RIFLE; s.post = at; s.watch = (float) Math.toDegrees(a - Math.PI / 2); s.home = UUID.nameUUIDFromBytes(("cache" + c.x + ":" + c.z).getBytes(java.nio.charset.StandardCharsets.US_ASCII)); s.setPos(x + 0.5, at.getY() + 0.1, z + 0.5); l.addFreshEntity(s); }
    }

    // ------------------------------------------------------------------ players who are held
    private static void price(ServerPlayer p, War.Man m, String id, long n) {
        ServerPlayer o = War.online(id); String[] by = o == null ? null : Captive.captor(o); if (by == null) return; boolean mine = by[0].equals(p.getStringUUID()) || !by[1].isEmpty() && by[1].equals(m.nation) && m.role >= War.OFFICER; if (!mine || o == p) return; n = Math.max(0, Math.min(100_000, n)); Captive.price(o, n);
        if (n == 0) { War.note(p, "Цена снята", "The price is off"); return; } String land = War.side(o), a = by[1].isEmpty() ? War.nameOfMan(by[0]) : War.nameOf(by[1]);
        o.sendSystemMessage(Component.literal(a + " просит за тебя " + War.num(n) + " кр. ").withColor(0xF0B04A).append(Component.literal("[Заплатить]").withStyle(s -> s.withColor(0x4CD08C).withUnderlined(true).withClickEvent(new ClickEvent.RunCommand("/ransom")))));
        for (ServerPlayer q : War.citizens(land)) War.card(q, "ВЫКУП", "RANSOM", a + " просит за " + o.getGameProfile().name() + " " + War.num(n) + " кр. КПК, «Страна», «Люди»", a + " wants " + War.num(n) + " cr for " + o.getGameProfile().name() + ". PDA, Country, People", 0xF0B04A); War.note(p, "Цена названа: " + War.num(n) + " кр", "The price is named: " + War.num(n) + " cr");
    }
    /** He himself, a friend, or an officer out of the treasury of the captive's country. */
    static void pay(ServerPlayer p, String id, boolean gold) {
        ServerPlayer o = War.online(id); String[] by = o == null ? null : Captive.captor(o); long n = by == null ? 0 : Captive.price(o); if (n <= 0) { War.note(p, "Цену ещё не назвали", "No price has been named"); return; } War.Man m = War.man(p); War.Nation land = War.nation(o);
        if (gold) { if (land == null || !land.id.equals(m.nation) || m.role < War.OFFICER) return; if (land.gold < n) { War.note(p, "В казне не хватает денег", "The treasury has not enough"); return; } land.gold -= n; } else { if (m.money < n) { War.note(p, "Не хватает денег", "Not enough money"); return; } m.money -= n; }
        War.Nation to = War.st.nations.get(by[1]); if (to != null) to.gold += n; else { War.Man k = War.st.men.get(by[0]); if (k != null) k.money += n; } War.dirty = true; home(o); String who = o.getGameProfile().name(); War.log(who + " выкуплен из плена за " + War.num(n) + " кр", who + " is bought free for " + War.num(n) + " cr");
        ServerPlayer c = War.online(by[0]); if (c != null) { War.card(c, "ВЫКУП ПОЛУЧЕН", "RANSOM PAID", who + ": +" + War.num(n) + " кр" + (to == null ? "" : " в казну"), who + ": +" + War.num(n) + " cr" + (to == null ? "" : " to the treasury"), 0x4CD08C); War.mine(c); }
    }
    /** Free, and at the capital of his country, or where he would wake up. */
    static void home(ServerPlayer o) {
        Captive.testFree(o); o.stopRiding(); War.Nation n = War.nation(o); War.Region r = n == null || n.capital < 0 ? null : War.st.regions.get(n.capital); ServerLevel l = War.server.overworld(); BlockPos at = r != null && r.at != 0 ? BlockPos.of(r.at).offset(2, 0, 2) : null;
        if (at != null) at = new BlockPos(at.getX(), l.getChunk(at).getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()) + 1, at.getZ()); else { var c = o.getRespawnConfig(); if (c != null && c.respawnData().dimension() == l.dimension()) at = c.respawnData().pos().above(); else at = l.getRespawnData().pos().above(); }
        o.teleportTo(l, at.getX() + 0.5, at.getY() + 0.1, at.getZ() + 0.5, Set.of(), o.getYRot(), 0, true); o.fallDistance = 0; War.card(o, "ТЫ СВОБОДЕН", "YOU ARE FREE", n == null ? "" : n.name, n == null ? "" : n.name, 0x4CD08C); War.mine(o);
    }
    /** Two countries give each other back whomever they hold. */
    static int swap(String a, String b) { int k = 0; for (ServerPlayer o : List.copyOf(War.players())) { String[] by = Captive.captor(o); String land = War.side(o); if (by != null && (land.equals(a) && by[1].equals(b) || land.equals(b) && by[1].equals(a))) { home(o); k++; } } return k; }

    static void write(War.Nation n, ServerPlayer p, CompoundTag c) {
        ListTag l = new ListTag(); for (Held h : n.cells) { CompoundTag q = new CompoundTag(); q.putString("id", h.id); q.putString("n", h.name); q.putString("by", h.by); q.putInt("r", h.role); q.putBoolean("asked", h.asked); q.putInt("v", worth(h.role) * 3 / 2); l.add(q); } c.put("cells", l); ListTag k = new ListTag();
        for (ServerPlayer o : War.players()) { String[] by = Captive.captor(o); if (by == null) continue; boolean ours = by[1].equals(n.id), lost = War.side(o).equals(n.id); if (!ours && !lost) continue; CompoundTag q = new CompoundTag(); q.putString("id", o.getStringUUID()); q.putString("n", o.getGameProfile().name()); q.putBoolean("ours", ours); q.putString("by", War.nameOfMan(by[0])); q.putString("land", War.nameOf(ours ? War.side(o) : by[1])); q.putLong("price", Captive.price(o)); q.putInt("left", Captive.remains(o)); q.putBoolean("mine", by[0].equals(p.getStringUUID())); k.add(q); } c.put("held", k);
    }
}
