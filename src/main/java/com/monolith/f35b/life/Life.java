package com.monolith.f35b.life;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.MonolithVehicle;
import com.monolith.f35b.os.Media;
import com.monolith.f35b.os.OsServer;
import com.monolith.f35b.suit.Exo;
import com.monolith.f35b.suit.Gear;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The body of every player on the server: who is wounded and how, who lies and waits for help, who has run out of breath, who is cold.
 * {@link Body} does the arithmetic; this class watches the game, tells the body what happened and makes the game feel what the body says.
 */
public final class Life {
    /** monolith/life.json beside the game. */
    public static final class Conf extends Body.Rules {
        public boolean enabled = true, seasons = true, snow_in_winter = true, crops_by_season = true, first_snow = true;
        public int season_days = 7; public double day_swing = .15;
        /** A blow this hard is the end at once, whoever stands by with a bandage. */
        public double fatal_blow = 24;
    }
    static final class State { Map<String, Body> bodies = new HashMap<>(); long shift; }
    /** What is known of a player only while he is here. */
    static final class Live {
        Body b; ServerPlayer who; int jumps = -1, climb, dealt = -1; Vec3 at; DamageSource fatal; boolean dying, own, sneak, fresh = true; long fast, all;
        /** The patient under his hands: who, with what, since when, last touched when. */
        int patient = -1, since, touched; Item with;
        /** The last blow: when, from whom, where it went in. */
        int hitAt = -99, hitBy = -1, hitZone, look;
        DragEntity drag; float fire; int air = 18, feels = 18; double load, clothes; boolean cabin; int[] levels; int rep = -999, reps;
    }
    public static Conf conf = new Conf();
    static State st = new State();
    static MinecraftServer server;
    static boolean dirty;
    private static final Map<UUID, Live> LIVE = new HashMap<>();
    /** Entity numbers of those who lie wounded, as every client is told. */
    private static final Set<Integer> DOWN = new HashSet<>();
    /** The same on a client, for the pose and for what the hands may do. Filled by the client's own listener. */
    /** What is to be seen of the wounds of everybody: on the client, by the number of the player. See {@link Body#look}. */
    public static final Map<Integer, Integer> looks = new java.util.concurrent.ConcurrentHashMap<>();
    public static final Set<Integer> downHere = java.util.concurrent.ConcurrentHashMap.newKeySet();
    /** The player at this screen, as his server last described him; null on a server. */
    public static volatile Body mine;
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create(), PRETTY = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public static void init() {
        Med.init(); Farm.init(); Fit.init(); Year.init(); Evac.init();
        ServerLifecycleEvents.SERVER_STARTED.register(s -> { server = s; load(); });
        ServerLifecycleEvents.BEFORE_SAVE.register((s, flush, force) -> save());
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { save(); st = new State(); server = null; LIVE.clear(); DOWN.clear(); Evac.forget(); });
        ServerPlayConnectionEvents.JOIN.register((h, out, s) -> s.execute(() -> { Year.tell(h.player); Live v = live(h.player); if (v.b.down) DOWN.add(h.player.getId()); down(v.b.down ? null : h.player); v.fresh = true; }));      // who left wounded comes back lying
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> s.execute(() -> { Live v = LIVE.remove(h.player.getUUID()); if (v != null && v.drag != null) v.drag.discard(); DragEntity.free(h.player); if (DOWN.remove(h.player.getId())) down(null); }));
        ServerTickEvents.END_SERVER_TICK.register(s -> { if (server != null) tick(); });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(Life::mayHurt);
        ServerLivingEntityEvents.AFTER_DAMAGE.register(Life::hurt);
        ServerLivingEntityEvents.ALLOW_DEATH.register(Life::mayDie);
        ServerPlayerEvents.AFTER_RESPAWN.register((old, now, alive) -> { if (!alive) { body(now).fresh(); live(now).fatal = null; } if (DOWN.remove(old.getId())) down(null); live(now).fresh = true; });
        EntitySleepEvents.STOP_SLEEPING.register((e, at) -> { if (e instanceof ServerPlayer p && p.level().getDayTime() % 24000 < 2000) body(p).slept(); });
        UseEntityCallback.EVENT.register((p, l, hand, e, hit) -> down(p) || com.monolith.f35b.entity.Trunks.hidden(e) ? InteractionResult.FAIL : hand == InteractionHand.MAIN_HAND && e instanceof Player o ? touch(p, o) : InteractionResult.PASS);      // lying he climbs into nothing
        // a man who lies wounded holds nothing but what may get him up again
        AttackEntityCallback.EVENT.register((p, l, hand, e, hit) -> down(p) ? InteractionResult.FAIL : InteractionResult.PASS);
        AttackBlockCallback.EVENT.register((p, l, hand, at, side) -> down(p) ? InteractionResult.FAIL : InteractionResult.PASS);
        UseBlockCallback.EVENT.register((p, l, hand, hit) -> !down(p) || p.getItemInHand(hand).getItem() instanceof Med m && m.kind.lying && !works(l, hit.getBlockPos()) ? InteractionResult.PASS : InteractionResult.FAIL);      // he mostly looks at the ground: the bandage in his hand must still be his to use
        UseItemCallback.EVENT.register((p, l, hand) -> down(p) && !(p.getItemInHand(hand).getItem() instanceof Med m && m.kind.lying) ? InteractionResult.FAIL : InteractionResult.PASS);
        PlayerBlockBreakEvents.BEFORE.register((l, p, at, s, be) -> !down(p));
        PlayerBlockBreakEvents.AFTER.register((l, p, at, s, be) -> { if (p instanceof ServerPlayer q && on(q)) gain(q, Body.STRENGTH, Math.min(3, Math.max(.2, s.getDestroySpeed(l, at)) * .6)); });
        Orders.init();
    }

    /** A block that does something when it is touched: a door, a chest, a button. */
    private static boolean works(Level l, BlockPos at) {
        BlockState s = l.getBlockState(at); return l.getBlockEntity(at) != null || s.getMenuProvider(l, at) != null || s.is(BlockTags.DOORS) || s.is(BlockTags.TRAPDOORS) || s.is(BlockTags.FENCE_GATES) || s.is(BlockTags.BUTTONS) || s.is(BlockTags.BEDS) || s.is(Blocks.LEVER);
    }

    // ------------------------------------------------------------------ who
    static boolean on(ServerPlayer p) { return conf.enabled && !p.isCreative() && !p.isSpectator() && p.isAlive() && !com.monolith.f35b.war.Arena.here(p.level()); }       // in the arena everybody fights with a body as good as new
    public static Body body(ServerPlayer p) { return live(p).b; }
    static Live live(ServerPlayer p) {
        Live v = LIVE.get(p.getUUID());
        if (v == null) { v = new Live(); v.b = st.bodies.computeIfAbsent(p.getStringUUID(), k -> new Body()); LIVE.put(p.getUUID(), v); dirty = true; }
        v.who = p; return v;
    }
    /** Lies wounded: on the server by what it knows, on a client by what it was told. */
    public static boolean down(Player p) {
        if (p instanceof ServerPlayer q) { Live v = LIVE.get(q.getUUID()); return v != null && v.b.down; }
        return p != null && p.level().isClientSide() && downHere.contains(p.getId());
    }
    /** May not break into a run: out of breath, a broken leg, too little blood. Asked by the game on both sides. */
    public static boolean noRun(Player p) {
        if (p instanceof ServerPlayer q) { Live v = LIVE.get(q.getUUID()); return v != null && on(q) && !v.b.mayRun(); }
        Body b = mine; return p != null && p.level().isClientSide() && b != null && p.isLocalPlayer() && !b.mayRun();
    }

    // ------------------------------------------------------------------ blows
    private static boolean mayHurt(LivingEntity e, DamageSource src, float amount) {
        if (!(e instanceof ServerPlayer p)) return true;
        Live v = LIVE.get(p.getUUID()); if (v == null || !v.b.down || v.dying || src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return true;
        if (v.b.struck(amount)) end(p, src);
        else if (v.b.safe == 0) { p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, .8f, .8f); blood(p, 4, Body.CHEST); }
        return false;
    }
    private static boolean mayDie(LivingEntity e, DamageSource src, float amount) {
        if (!(e instanceof ServerPlayer p) || !conf.enabled || !conf.wounds || !conf.downed || com.monolith.f35b.war.Arena.here(p.level())) return true;
        Live v = live(p);
        if (v.dying || v.b.down || p.isCreative() || src.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || amount >= conf.fatal_blow && !v.own) return true;
        if (!v.own) { v.fatal = src; wound(p, v, src, Math.min(amount, 12)); }
        if (!v.b.fall(conf)) return true;
        p.setHealth(1); if (p.isPassenger() && !Evac.stays(p)) p.stopRiding(); p.stopUsingItem(); p.setSprinting(false);
        DOWN.add(p.getId()); down(null); v.fresh = true; dirty = true; mods(p, v.b); com.monolith.f35b.war.Blame.fell(p); com.monolith.f35b.tech.Dispatch.down(p); OsServer.wounded(p);
        say(p, 48, "life.monolith_f35b.fell", p.getGameProfile().name());
        return false;
    }
    /** Down at once, whatever his health: blood loss does it, and so does the owner's command. */
    public static void fell(ServerPlayer p) {
        Live v = live(p); if (!on(p) || !v.b.fall(conf)) return;
        p.setHealth(Math.min(p.getHealth(), 2)); if (p.isPassenger() && !Evac.stays(p)) p.stopRiding(); p.stopUsingItem(); p.setSprinting(false);
        DOWN.add(p.getId()); down(null); v.fresh = true; dirty = true; mods(p, v.b); com.monolith.f35b.tech.Dispatch.down(p); OsServer.wounded(p);
    }
    /** The end of a man who is down: by the blow that finishes him, or by the one that felled him when nobody came. */
    public static void end(ServerPlayer p, DamageSource src) {
        Live v = live(p); if (v.dying) return;
        v.dying = true; DragEntity.free(p);
        try { p.invulnerableTime = 0; p.hurtServer(p.level(), src != null ? src : v.fatal != null ? v.fatal : p.level().damageSources().generic(), Float.MAX_VALUE); } finally { v.dying = false; }
        if (p.isAlive()) rise(p, 4);                                                    // something else has saved him: a totem, the medic of a suit
        else { v.b.down = false; if (DOWN.remove(p.getId())) down(null); com.monolith.f35b.tech.Dispatch.up(p); }
    }
    public static void rise(ServerPlayer p, float health) {
        Live v = live(p); if (!v.b.down) return;
        v.b.rise(conf); com.monolith.f35b.war.Blame.rose(p); DragEntity.free(p); p.setHealth(Math.max(p.getHealth(), Math.min(p.getMaxHealth(), health))); p.invulnerableTime = 40;
        if (DOWN.remove(p.getId())) down(null); v.fresh = true; v.fatal = null; dirty = true; mods(p, v.b); com.monolith.f35b.tech.Dispatch.up(p);
        sound(p, SoundEvents.PLAYER_BREATH, 1, 1);
        say(p, 48, "life.monolith_f35b.rose", p.getGameProfile().name());
    }

    private static void hurt(LivingEntity e, DamageSource src, float base, float taken, boolean blocked) {
        if (!(e instanceof ServerPlayer p) || taken <= 0 || !on(p) || !conf.wounds) return;
        Live v = live(p); if (!v.own && !v.b.down) wound(p, v, src, taken);
    }
    /** What a blow leaves behind. */
    private static void wound(ServerPlayer p, Live v, DamageSource src, float taken) {
        int kind = kind(src); if (kind == Body.OTHER) return;
        // one shot, one wound: the pellets of one charge, or a shell and its own blast, all go into the same place
        var r = p.getRandom(); int by = src.getEntity() == null ? -1 : src.getEntity().getId(); boolean same = clock == v.hitAt && by == v.hitBy && kind != Body.FALL;
        int z = same ? v.hitZone : zone(p, src, kind); v.hitAt = clock; v.hitBy = by; v.hitZone = z;
        v.b.hit(z, kind == Body.BLAST ? taken * .8f : taken, kind, same ? 1 : r.nextDouble(), conf);
        if (v.b.bleed[z] > 0) blood(p, Math.min(12, 2 + (int) taken), z);
        v.fresh = true; dirty = true; mods(p, v.b);
    }
    public static int kind(DamageSource s) {
        if (s.is(DamageTypeTags.IS_FALL)) return Body.FALL;
        if (s.is(net.minecraft.world.damagesource.DamageTypes.FLY_INTO_WALL) || s.getDirectEntity() instanceof MonolithVehicle && !s.is(DamageTypeTags.IS_EXPLOSION)) return Body.BLUNT;          // a crash, or under the wheels
        if (s.is(DamageTypeTags.IS_EXPLOSION)) return Body.BLAST;
        if (s.is(DamageTypeTags.IS_FIRE) || s.is(DamageTypeTags.BURN_FROM_STEPPING) || s.is(DamageTypeTags.IS_LIGHTNING)) return Body.BURN;
        if (s.is(DamageTypeTags.IS_DROWNING) || s.is(DamageTypeTags.IS_FREEZING) || s.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return Body.OTHER;
        if (s.is(DamageTypeTags.IS_PROJECTILE)) return Body.CUT;
        Entity by = s.getEntity(); if (by == null) return s.getDirectEntity() != null ? Body.BLUNT : Body.OTHER;       // hunger, magic, the cold: nothing to dress
        ItemStack w = s.getWeaponItem(); if (w == null && by instanceof LivingEntity l) w = l.getMainHandItem();
        return w != null && (w.is(ItemTags.SWORDS) || w.is(ItemTags.AXES) || w.is(Items.TRIDENT) || w.is(ItemTags.SPEARS)) ? Body.CUT : Body.BLUNT;
    }
    /** A zone by chance: the chest is the biggest, legs come next. From a fire the legs get more. */
    private static int any(double r, boolean low) {
        double[] w = low ? new double[]{.06, .26, .12, .12, .22, .22} : new double[]{.10, .40, .11, .11, .14, .14};
        for (int z = 0; z < Body.ZONES; z++) { r -= w[z]; if (r < 0) return z; } return Body.CHEST;
    }
    /** Where a blow landed: the way of the bullet, of the arrow, of the blade or of the blast, followed into the body as it stands, crouches or lies. See {@link Anatomy}. */
    public static int zone(LivingEntity p, DamageSource s, int kind) {
        var r = p.getRandom(); if (kind == Body.FALL) return r.nextBoolean() ? Body.LEG_L : Body.LEG_R; if (kind == Body.BURN) return any(r.nextDouble(), true);
        Entity d = s.getDirectEntity(), by = s.getEntity(); Vec3 feet = p.position(), from = null, way = null; double yaw = Math.toRadians(p.yBodyRot), high = p.getBbHeight();
        if (kind == Body.BLAST) { Vec3 c = s.getSourcePosition(); if (c == null && d != null) c = d.position(); if (c == null) return any(r.nextDouble(), true); c = c.subtract(feet); return Anatomy.torn(c.x, c.y, c.z, yaw, high, r.nextDouble()); }
        if (d != null && d != by) { Vec3 v = d.getDeltaMovement(), at = d.position().add(0, d.getBbHeight() / 2, 0); way = v.lengthSqr() > 1e-4 ? v : feet.add(0, high * .6, 0).subtract(at); from = at.subtract(way.normalize().scale(1.5)); }
        else if (by instanceof LivingEntity a) { from = a.getEyePosition(); way = a.getLookAngle(); if (p.getBoundingBox().inflate(.25).clip(from, from.add(way.scale(8))).isEmpty()) way = feet.add(0, high * (.45 + .4 * r.nextDouble()), 0).add(r.nextGaussian() * .16, 0, r.nextGaussian() * .16).subtract(from); }      // a beast that bites looks where it likes
        else if (d != null) { from = d.position().add(0, d.getBbHeight() * .4, 0); way = feet.add(0, high * .4, 0).subtract(from); }
        if (from == null || way == null || way.lengthSqr() < 1e-8) return any(r.nextDouble(), false); from = from.subtract(feet); return Anatomy.struck(from.x, from.y, from.z, way.x, way.y, way.z, yaw, high);
    }
    /** Blood, where the wound is. Of a man who lies it stays behind his head and on the ground: at the height of his own eyes it would fill his whole view with red squares. */
    public static void blood(LivingEntity p, int n, int zone) {
        double[] m = Anatomy.middle(zone, Math.toRadians(p.yBodyRot), p.getBbHeight()); boolean low = p.getBbHeight() < 1.2f; double a = Math.toRadians(p.getYRot()), ahead = -m[0] * Math.sin(a) + m[2] * Math.cos(a), back = low ? Math.max(0, ahead + .7) : zone == Body.HEAD ? .25 : 0;
        if (p.level() instanceof ServerLevel l) l.sendParticles(new DustParticleOptions(0x8E0A0A, .8f), p.getX() + m[0] + Math.sin(a) * back, p.getY() + m[1], p.getZ() + m[2] - Math.cos(a) * back, n, .09, low ? .03 : .10, .09, .02);
    }

    // ------------------------------------------------------------------ hands on another
    /** The use key on a player: a dressing, a syringe, a hand to get up, or dragging him away. */
    private static InteractionResult touch(Player by, Player whom) {
        ItemStack held = by.getMainHandItem(); boolean med = held.getItem() instanceof Med m && m.kind.other > 0, lying = down(whom);
        if (down(by) || !med && !(lying && held.isEmpty())) return InteractionResult.PASS;
        if (!(by instanceof ServerPlayer p) || !(whom instanceof ServerPlayer o)) return InteractionResult.SUCCESS;          // the client: the hand moves, the server decides
        if (!conf.enabled || !on(o) || p.distanceToSqr(o) > 16) return InteractionResult.PASS;
        Live v = live(p); Body b = body(o); int now = clock;
        if (!med) {
            if (p.isShiftKeyDown()) { if (v.drag != null && v.drag.casualty() == o) drop(p); else drag(p, o); v.sneak = true; return InteractionResult.SUCCESS; }
            if (b.worst() > Body.LIGHT) { bar(p, "life.monolith_f35b.stop_blood"); return InteractionResult.SUCCESS; }
        }
        Item with = held.getItem(); Med.Kind k = med ? ((Med) with).kind : null;
        if (v.patient != o.getId() || v.with != with || now - v.touched > 30) {
            if (k != null && !k.fits(b, true)) { bar(p, "life.monolith_f35b.no_need_" + k.why(b)); return InteractionResult.SUCCESS; }
            v.patient = o.getId(); v.with = with; v.since = now;
        }
        v.touched = now; int need = k == null ? 160 : k.other, done = now - v.since;
        if (done < need) {
            Component t = Component.translatable(k == null ? "life.monolith_f35b.helping" : "life.monolith_f35b.treating", o.getGameProfile().name(), done * 100 / need);
            p.displayClientMessage(t, true); o.displayClientMessage(Component.translatable("life.monolith_f35b.treated_by", p.getGameProfile().name(), done * 100 / need), true);
            return InteractionResult.SUCCESS;
        }
        v.patient = -1;
        if (k == null) { rise(o, 2); gain(p, Body.STRENGTH, 4); }
        else if (k.fits(b, true)) { k.apply(o, b, p); Med.spend(p, held, InteractionHand.MAIN_HAND); touched(o); }
        return InteractionResult.SUCCESS;
    }
    static void drag(ServerPlayer p, ServerPlayer o) {
        Live v = live(p); if (v.drag != null) drop(p);
        DragEntity.free(o);
        DragEntity d = new DragEntity(DragEntity.TYPE, p.level()); d.setPos(o.getX(), o.getY(), o.getZ()); d.puller(p); p.level().addFreshEntity(d);
        if (!o.startRiding(d, true, false)) { d.discard(); return; }
        v.drag = d; bar(p, "life.monolith_f35b.dragging", o.getGameProfile().name()); bar(o, "life.monolith_f35b.dragged", p.getGameProfile().name());
    }
    static void drop(ServerPlayer p) { Live v = live(p); if (v.drag != null) { v.drag.discard(); v.drag = null; bar(p, "life.monolith_f35b.dropped"); } }

    // ------------------------------------------------------------------ every tick
    /** Ticks this class has lived through: its own clock, so that a trial can let time pass for it alone. */
    static int clock;
    private static void tick() {
        int now = ++clock;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Live v = live(p); Body b = v.b;
            if (!on(p)) { if (b.down && p.isAlive()) { b.down = false; if (DOWN.remove(p.getId())) down(null); } if ((now + p.getId()) % 20 == 0) { mods(p, null); tell(p, v, false); } continue; }
            if (v.drag != null) {                                                       // sneaking once more lets go
                boolean s = p.isShiftKeyDown(); if (v.drag.isRemoved() || v.drag.casualty() == null) v.drag = null; else if (s && !v.sneak) drop(p); v.sneak = s;
            }
            int k = (now + p.getId()) % 20;
            if (k % 5 == 0) quarter(p, v);
            if (k == 0) second(p, v);
            if (k % 5 == 0) tell(p, v, k == 0);
        }
        if (now % 5 == 2) { boolean other = false; for (ServerPlayer p : server.getPlayerList().getPlayers()) { Live v = live(p); int l = on(p) && p.isAlive() ? v.b.look() : 0; if (l != v.look) { v.look = l; other = true; } } if (other) down(null); }          // whoever sees him sees his wounds
        if (now % 40 == 3) {
            for (var i = LIVE.entrySet().iterator(); i.hasNext(); ) if (server.getPlayerList().getPlayer(i.next().getKey()) == null) i.remove();
            // whoever is gone, however he went, is no longer told of as lying
            if (DOWN.removeIf(id -> { for (ServerPlayer p : server.getPlayerList().getPlayers()) if (p.getId() == id) return !live(p).b.down; return true; })) down(null);
        }
    }
    private static int stat(ServerPlayer p, Identifier s) { return p.getStats().getValue(Stats.CUSTOM.get(s)); }
    private static void quarter(ServerPlayer p, Live v) {
        Body b = v.b; Body.Move m = new Body.Move();
        int jumps = stat(p, Stats.JUMP), climb = stat(p, Stats.CLIMB_ONE_CM), dealt = stat(p, Stats.DAMAGE_DEALT);
        Vec3 at = p.position(); double moved = v.at == null || p.isPassenger() ? 0 : Math.min(4, at.subtract(v.at).horizontalDistance()); v.at = at;
        m.jumps = v.jumps < 0 ? 0 : Math.max(0, Math.min(3, jumps - v.jumps)); m.climbed = Math.max(0, Math.min(200, climb - v.climb)) / 100.0; v.jumps = jumps; v.climb = climb;
        m.sprint = p.isSprinting() && !p.isInWater() && moved > .2; m.swim = p.isInWater() && moved > .15 && !p.isPassenger(); m.still = moved < .05; m.metres = moved; m.drag = v.drag != null;
        boolean ran = b.winded; int[] was = v.levels == null ? levels(b) : v.levels;
        if (v.dealt >= 0 && dealt > v.dealt) b.gain(Body.STRENGTH, Math.min(20, (dealt - v.dealt) / 10.0) * .8, conf, null); v.dealt = dealt;
        b.quarter(m, v.load, conf);
        int[] is = levels(b); for (int s = 0; s < Body.STATS; s++) if (is[s] > was[s]) levelUp(p, s, is[s]); v.levels = is;
        if (b.winded != ran) { v.fresh = true; if (b.winded) { p.setSprinting(false); sound(p, SoundEvents.PLAYER_BREATH, .9f, .7f); } }
        if (b.winded && p.isSprinting()) p.setSprinting(false);
    }
    private static int[] levels(Body b) { int[] l = new int[Body.STATS]; for (int s = 0; s < Body.STATS; s++) l[s] = b.level(s); return l; }
    public static void gain(ServerPlayer p, int stat, double n) { if (on(p)) { body(p).gain(stat, n, conf, null); dirty = true; } }
    private static void levelUp(ServerPlayer p, int stat, int level) {
        CompoundTag t = new CompoundTag(); t.putInt("stat", stat); t.putInt("level", level); OsServer.tell(p, "fit", t);
        sound(p, SoundEvents.PLAYER_LEVELUP, .7f, 1.2f); live(p).fresh = true; dirty = true;
    }

    private static void second(ServerPlayer p, Live v) {
        Body b = v.b; ServerLevel l = p.level(); Body.In in = new Body.In();
        int food = p.getFoodData().getFoodLevel(); in.fedWell = food >= 16; in.hungry = food <= 6; in.inWater = p.isInWater(); in.wetsuit = (com.monolith.f35b.kit.Kit.state(p) & com.monolith.f35b.kit.Kit.SCUBA) != 0;
        wear(p, v); in.load = v.load; in.clothes = v.clothes; in.cabin = v.cabin;
        if ((clock / 20 + p.getId()) % 2 == 0) v.fire = fire(l, p.blockPosition());
        in.fire = v.fire; in.air = Year.air(p); in.rained = !in.cabin && l.isRainingAt(p.blockPosition().above());
        v.air = (int) Math.round(in.air); v.feels = (int) Math.round(b.feels(in));
        boolean bled = b.bleeding(); int climate = b.climate();
        for (Body.Event e : b.second(in, conf)) switch (e.kind()) {
            case Body.FAINTED -> { DOWN.add(p.getId()); down(null); com.monolith.f35b.tech.Dispatch.down(p); OsServer.wounded(p); p.setHealth(Math.min(p.getHealth(), 2)); if (p.isPassenger() && !Evac.stays(p)) p.stopRiding(); p.stopUsingItem(); p.setSprinting(false); v.fresh = true; mods(p, b); say(p, 48, "life.monolith_f35b.fainted", p.getGameProfile().name()); }
            case Body.DIED -> { end(p, null); return; }
            case Body.CLOSED -> bar(p, "life.monolith_f35b.closed");
            case Body.KNIT -> bar(p, "life.monolith_f35b.knit");
            case Body.STRAP_HURTS -> bar(p, "life.monolith_f35b.strap_hurts");
            default -> { }
        }
        if (b.worst() > 0 && clock / 20 % 2 == 0) blood(p, b.worst() + 1, b.worstZone());
        int sec = clock / 20;
        v.own = true;
        try {
            if (!b.down && b.weak() == 2 && sec % 5 == 0 && p.getHealth() > 1) p.hurtServer(l, l.damageSources().generic(), 1);
            if (conf.temperature && conf.temperature_damage && !b.down && Math.abs(b.climate()) == 3 && sec % 2 == 0) p.hurtServer(l, b.climate() < 0 ? l.damageSources().freeze() : l.damageSources().generic(), 1);
        } finally { v.own = false; }
        if (b.climate() >= 1) p.causeFoodExhaustion(.03f * b.climate());
        if (b.climate() != climate && b.climate() != 0) bar(p, "life.monolith_f35b.climate_" + (b.climate() < 0 ? "cold" : "hot") + Math.abs(b.climate()));
        if (b.freed > 0) { give(p, new ItemStack(Med.of("tourniquet"), b.freed)); b.freed = 0; }
        mods(p, b);
        if (bled || !b.whole() || b.heat != 0) dirty = true;
    }
    /** What he wears: kilograms against his breath, warmth against the cold, and whether it is a house of its own. */
    private static void wear(ServerPlayer p, Live v) {
        double warm = 0; boolean sealed = false, strong = false;
        for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack i = p.getItemBySlot(s); if (i.isEmpty()) continue; Gear g = Gear.of(i);
            if (g != null) { warm += s == EquipmentSlot.CHEST && !g.vest() ? 3 : 1; sealed |= g.sealed; strong |= g.strong; }
            else warm += i.is(Items.LEATHER_HELMET) || i.is(Items.LEATHER_CHESTPLATE) || i.is(Items.LEATHER_LEGGINGS) || i.is(Items.LEATHER_BOOTS) ? 1 : .5;
        }
        Gear suit = Gear.suit(p); if (suit != null && !suit.vest()) warm = Math.max(warm, 5);          // a suit covers the legs and the feet as well
        Exo x = Exo.of(p); boolean powered = !x.frame().isEmpty() && x.charge() > 0;
        v.clothes = warm; v.cabin = sealed && suit != null && !suit.vest() || p.getVehicle() instanceof MonolithVehicle && !(p.getVehicle() instanceof com.monolith.f35b.entity.PickupEntity c && c.spec.bike);       // a bike has no heater
        v.load = powered || strong ? -10 : Math.min(30, p.getArmorValue()) + (suit != null ? 6 : 0);
    }
    /** A fire close by, 0..1: a campfire two blocks away warms fully, five blocks away not at all. */
    private static float fire(ServerLevel l, BlockPos c) {
        float best = 0; BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) for (int dy = -2; dy <= 2; dy++) {
            at.set(c.getX() + dx, c.getY() + dy, c.getZ() + dz); BlockState s = l.getBlockState(at); if (s.isAir()) continue;
            float w = s.is(BlockTags.FIRE) || s.is(Blocks.LAVA) ? 1 : s.is(BlockTags.CAMPFIRES) ? s.getValue(BlockStateProperties.LIT) ? 1 : 0 : s.is(Blocks.MAGMA_BLOCK) ? .5f : s.hasProperty(BlockStateProperties.LIT) && s.getValue(BlockStateProperties.LIT) && (s.is(Blocks.FURNACE) || s.is(Blocks.BLAST_FURNACE) || s.is(Blocks.SMOKER)) ? .6f : 0;
            if (w > 0) best = Math.max(best, w * (float) Math.max(0, Math.min(1, (5.5 - Math.sqrt(dx * dx + dy * dy + dz * dz)) / 3.5)));
        }
        return best;
    }

    // ------------------------------------------------------------------ what the game is made to feel
    private static final Identifier PACE = MonolithF35B.id("life_pace"), SPRING = MonolithF35B.id("life_spring"), HANDS = MonolithF35B.id("life_hands"), DIG = MonolithF35B.id("life_dig"), PUNCH = MonolithF35B.id("life_punch"), HEARTS = MonolithF35B.id("life_hearts"), FALL = MonolithF35B.id("life_fall"), AIR = MonolithF35B.id("life_air");
    private static void mods(ServerPlayer p, Body b) {
        double drag = b != null && live(p).drag != null ? .55 + .03 * b.level(Body.STRENGTH) : 1;
        mod(p, Attributes.MOVEMENT_SPEED, PACE, b == null ? 0 : b.pace() * drag - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        mod(p, Attributes.JUMP_STRENGTH, SPRING, b == null ? 0 : b.spring() - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        mod(p, Attributes.ATTACK_SPEED, HANDS, b == null ? 0 : b.hands() - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        mod(p, Attributes.BLOCK_BREAK_SPEED, DIG, b == null ? 0 : b.hands() * (1 + .02 * b.level(Body.STRENGTH)) - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        mod(p, Attributes.ATTACK_DAMAGE, PUNCH, b == null ? 0 : b.punch(), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        mod(p, Attributes.MAX_HEALTH, HEARTS, b == null || !conf.fitness ? 0 : b.hearts(), AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.SAFE_FALL_DISTANCE, FALL, b == null ? 0 : .25 * b.level(Body.AGILITY), AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.OXYGEN_BONUS, AIR, b == null ? 0 : .2 * b.level(Body.STAMINA), AttributeModifier.Operation.ADD_VALUE);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }
    private static void mod(ServerPlayer p, Holder<Attribute> a, Identifier id, double v, AttributeModifier.Operation op) {
        AttributeInstance i = p.getAttribute(a); if (i == null) return;
        if (Math.abs(v) < 1e-4) { if (i.hasModifier(id)) i.removeModifier(id); return; }
        AttributeModifier m = i.getModifier(id); if (m == null || Math.abs(m.amount() - v) > 1e-4) i.addOrUpdateTransientModifier(new AttributeModifier(id, v, op));
    }

    // ------------------------------------------------------------------ told to the clients
    /** Breath moves four times a second and is told as often while it moves; everything else once a second, and only when it is not as it was. */
    private static void tell(ServerPlayer p, Live v, boolean whole) {
        Body b = v.b; long fast = Math.round(b.wind) * 31L + Math.round(b.windRate * 4) * 7L + (b.winded ? 3 : 0) + (b.down ? 5 : 0) + (on(p) ? 1 : 0), all = whole || v.fresh ? hash(b, v) : v.all;
        if (fast == v.fast && all == v.all && !v.fresh) return;
        v.fast = fast; v.all = all; v.fresh = false;
        OsServer.tell(p, "life", write(b, v));
    }
    private static long hash(Body b, Live v) {
        long h = Math.round(b.blood * 2) + Math.round(b.pain) * 131L + Math.round(b.heat) * 977L + Math.round(b.downLeft) * 7919L + v.air * 17L + v.feels * 23L;
        for (int z = 0; z < Body.ZONES; z++) h = h * 31 + b.bleed[z] + (b.broken[z] ? 4 : 0) + (b.splint[z] ? 8 : 0) + (b.strap[z] ? 16 : 0) + Math.round(b.hurt[z] * 10) * 32L;
        for (int s = 0; s < Body.STATS; s++) h = h * 31 + Math.round(b.xp[s]) + Math.round(b.weary(s) * 20) * 100_000L;
        return h * 31 + (b.numb > 0 ? 1 : 0) + (b.rush > 0 ? 2 : 0) + (b.stim > 0 ? 4 : 0) + (b.dazed > 0 ? 8 : 0) + (b.crash > 0 ? 16 : 0) + (b.drip > 0 ? 32 : 0) + (b.warm > 0 ? 64 : 0) + (b.cool > 0 ? 128 : 0) + (b.fed > 0 ? 256 : 0) + (v.drag != null ? 512 : 0);
    }
    /** The body as the wire carries it; {@link #read} is the other end. */
    static CompoundTag write(Body b, Live v) {
        CompoundTag t = new CompoundTag();
        t.putFloat("blood", b.blood); t.putFloat("pain", b.pain); t.putFloat("wind", b.wind); t.putFloat("rate", b.windRate); t.putFloat("heat", b.heat); t.putFloat("wet", b.wet); t.putFloat("left", b.downLeft);
        t.putIntArray("bleed", b.bleed); t.putIntArray("clot", b.clot); int[] f = new int[Body.ZONES], h = new int[Body.ZONES]; for (int z = 0; z < Body.ZONES; z++) { f[z] = (b.broken[z] ? 1 : 0) | (b.splint[z] ? 2 : 0) | (b.strap[z] ? 4 : 0); h[z] = Math.round(b.hurt[z] * 100); }
        t.putIntArray("flags", f); t.putIntArray("hurt", h);
        t.putIntArray("xp", new int[]{Math.round(b.xp[0] * 10), Math.round(b.xp[1] * 10), Math.round(b.xp[2] * 10), Math.round(b.xp[3] * 10)}); t.putIntArray("tired", new int[]{Math.round(b.tired[0]), Math.round(b.tired[1]), Math.round(b.tired[2]), Math.round(b.tired[3])});
        t.putIntArray("timers", new int[]{b.numb, b.rush, b.crash, b.stim, b.drip, b.dazed, b.clotting, b.warm, b.cool, b.fed, b.safe});
        t.putBoolean("down", b.down); t.putBoolean("winded", b.winded);
        if (v != null) { t.putInt("air", v.air); t.putInt("feels", v.feels); t.putBoolean("drag", v.drag != null); t.putBoolean("on", v.who != null && on(v.who)); t.putInt("total", conf.down_seconds); t.putInt("rules", (conf.wounds ? 1 : 0) | (conf.stamina ? 2 : 0) | (conf.fitness ? 4 : 0) | (conf.temperature ? 8 : 0) | (conf.downed ? 16 : 0)); }
        return t;
    }
    public static Body read(CompoundTag t) {
        Body b = new Body(); b.blood = t.getFloatOr("blood", 100); b.pain = t.getFloatOr("pain", 0); b.wind = t.getFloatOr("wind", 100); b.windRate = t.getFloatOr("rate", 0); b.heat = t.getFloatOr("heat", 0); b.wet = t.getFloatOr("wet", 0); b.downLeft = t.getFloatOr("left", 0);
        int[] bl = t.getIntArray("bleed").orElse(new int[0]), f = t.getIntArray("flags").orElse(new int[0]), h = t.getIntArray("hurt").orElse(new int[0]), x = t.getIntArray("xp").orElse(new int[0]), ti = t.getIntArray("tired").orElse(new int[0]), tm = t.getIntArray("timers").orElse(new int[0]);
        for (int z = 0; z < Body.ZONES; z++) { if (z < bl.length) b.bleed[z] = bl[z]; if (z < f.length) { b.broken[z] = (f[z] & 1) != 0; b.splint[z] = (f[z] & 2) != 0; b.strap[z] = (f[z] & 4) != 0; } if (z < h.length) b.hurt[z] = h[z] / 100f; }
        int[] cl = t.getIntArray("clot").orElse(new int[0]); for (int z = 0; z < Body.ZONES && z < cl.length; z++) b.clot[z] = cl[z];
        for (int s = 0; s < Body.STATS; s++) { if (s < x.length) b.xp[s] = x[s] / 10f; if (s < ti.length) b.tired[s] = ti[s]; }
        if (tm.length >= 11) { b.numb = tm[0]; b.rush = tm[1]; b.crash = tm[2]; b.stim = tm[3]; b.drip = tm[4]; b.dazed = tm[5]; b.clotting = tm[6]; b.warm = tm[7]; b.cool = tm[8]; b.fed = tm[9]; b.safe = tm[10]; }
        b.down = t.getBooleanOr("down", false); b.winded = t.getBooleanOr("winded", false);
        return b;
    }
    /** Everybody hears who lies; {@code to} null means all. */
    private static void down(ServerPlayer to) {
        if (server == null) return;
        CompoundTag t = new CompoundTag(); t.putIntArray("ids", DOWN.stream().mapToInt(Integer::intValue).toArray()); List<ServerPlayer> hurt = new ArrayList<>(); for (ServerPlayer p : server.getPlayerList().getPlayers()) { Live v = LIVE.get(p.getUUID()); if (v != null && v.look != 0) hurt.add(p); }
        t.putIntArray("who", hurt.stream().mapToInt(ServerPlayer::getId).toArray()); t.putIntArray("look", hurt.stream().mapToInt(p -> LIVE.get(p.getUUID()).look).toArray());
        if (to != null) OsServer.tell(to, "down", t); else for (ServerPlayer p : server.getPlayerList().getPlayers()) OsServer.tell(p, "down", t);
    }

    /** For the trials: air, what it feels like, tenths of clothing, kilograms carried, and whom he drags. */
    public static int[] feel(ServerPlayer p) { Live v = live(p); return new int[]{v.air, v.feels, (int) Math.round(v.clothes * 10), (int) Math.round(v.load), v.drag == null || v.drag.casualty() == null ? -1 : v.drag.casualty().getId()}; }
    /** Something about him has been changed by hand: tell his client, and look at his levels anew. */
    public static void touched(ServerPlayer p) { Live v = live(p); v.fresh = true; v.levels = null; dirty = true; mods(p, on(p) ? v.b : null); }
    public static java.util.Set<Integer> lying() { return java.util.Set.copyOf(DOWN); }
    /** So many ticks pass for the bodies and the year, whatever the rest of the server does. */
    public static void testTick(int n) { for (int i = 0; i < n; i++) { tick(); Year.tick(server); } }
    /** Written to disk and read again, as between two runs of the server. */
    public static void testKeep() { dirty = true; save(); load(); }

    // ------------------------------------------------------------------ small things
    static void bar(ServerPlayer p, String key, Object... a) { p.displayClientMessage(Component.translatable(key, a), true); }
    /** A line in the chat of everybody within so many blocks. */
    static void say(ServerPlayer about, double far, String key, Object... a) { for (ServerPlayer q : server.getPlayerList().getPlayers()) if (q.level() == about.level() && q.distanceToSqr(about) < far * far) q.sendSystemMessage(Component.translatable(key, a)); }
    static void sound(ServerPlayer p, SoundEvent s, float vol, float pitch) { p.level().playSound(null, p.getX(), p.getY(), p.getZ(), s, SoundSource.PLAYERS, vol, pitch); }
    static void give(ServerPlayer p, ItemStack s) { if (!p.getInventory().add(s)) p.drop(s, false); }
    /** What a client asks: to give up when nobody comes. */
    public static boolean hear(ServerPlayer p, String op, CompoundTag t) {
        if (!op.startsWith("life.")) return false;
        switch (op) {
            case "life.giveup" -> { if (body(p).down) end(p, null); }
            case "life.drop" -> drop(p);
            case "life.poll" -> live(p).fresh = true;
            default -> { }
        }
        return true;
    }

    // ------------------------------------------------------------------ between two games
    private static Path file() { return server.getWorldPath(LevelResource.ROOT).resolve("monolith_os").resolve("life.json"); }
    static void save() {
        if (server == null || !dirty) return; Path f = file();
        try {
            Files.createDirectories(f.getParent()); Path tmp = f.resolveSibling("life.tmp"); Files.write(tmp, GSON.toJson(st).getBytes(StandardCharsets.UTF_8));
            if (Files.isRegularFile(f)) Files.copy(f, f.resolveSibling("life.bak"), StandardCopyOption.REPLACE_EXISTING);
            Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING); dirty = false;
        } catch (IOException e) { System.err.println("[monolith_f35b] life.json: " + e); }
    }
    /** The rules again, from the file; the bodies stay as they are. */
    static void reload() { State keep = st; Map<UUID, Live> live = new HashMap<>(LIVE); Set<Integer> lying = new HashSet<>(DOWN); load(); st = keep; LIVE.putAll(live); DOWN.addAll(lying); }
    static void load() {
        st = new State(); dirty = false; LIVE.clear(); DOWN.clear();
        for (String n : new String[]{"life.json", "life.bak"}) {
            Path f = file().resolveSibling(n); if (!Files.isRegularFile(f)) continue;
            try { State s = GSON.fromJson(Files.readString(f), State.class); if (s != null && s.bodies != null) { st = s; break; } } catch (Exception e) { System.err.println("[monolith_f35b] " + n + ": " + e); }
        }
        for (Body b : st.bodies.values()) fix(b);
        Path c = Media.root().resolve("life.json");
        try {
            if (Files.isRegularFile(c)) { Conf r = GSON.fromJson(Files.readString(c), Conf.class); if (r != null) conf = r; } else conf = new Conf();
            conf.season_days = Math.max(1, Math.min(365, conf.season_days)); conf.down_seconds = Math.max(10, Math.min(3600, conf.down_seconds)); conf.day_swing = Math.max(0, Math.min(.3, conf.day_swing));
            Files.createDirectories(c.getParent()); Files.writeString(c, PRETTY.toJson(conf));
        } catch (Exception e) { System.err.println("[monolith_f35b] monolith/life.json is left as it is, the usual rules are used: " + e); conf = new Conf(); }
        Year.loaded();
    }
    /** A file from an older mod, or one a hand has been in: every list as long as it has to be. */
    private static void fix(Body b) {
        if (b.bleed == null || b.bleed.length != Body.ZONES) b.bleed = new int[Body.ZONES]; if (b.clot == null || b.clot.length != Body.ZONES) b.clot = new int[Body.ZONES]; if (b.strapFor == null || b.strapFor.length != Body.ZONES) b.strapFor = new int[Body.ZONES]; if (b.mend == null || b.mend.length != Body.ZONES) b.mend = new int[Body.ZONES];
        if (b.hurt == null || b.hurt.length != Body.ZONES) b.hurt = new float[Body.ZONES]; if (b.broken == null || b.broken.length != Body.ZONES) b.broken = new boolean[Body.ZONES]; if (b.splint == null || b.splint.length != Body.ZONES) b.splint = new boolean[Body.ZONES]; if (b.strap == null || b.strap.length != Body.ZONES) b.strap = new boolean[Body.ZONES];
        if (b.xp == null || b.xp.length != Body.STATS) b.xp = new float[Body.STATS]; if (b.tired == null || b.tired.length != Body.STATS) b.tired = new float[Body.STATS];
    }
    private Life() { }
}
