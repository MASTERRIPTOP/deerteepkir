package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.suit.Look;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * The flag a garrison is tied to. Put it into a building and it mans the windows and the roof, sends replacements for the
 * fallen, and changes hands when the other side stands under it with nobody left to object.
 */
public class GarrisonEntity extends Entity {
    public static final int DEPLOY = 0, WITHDRAW = 1, PACK = 2, MAX = 16;
    private static final EntityDataAccessor<Integer> SIZE = SynchedEntityData.defineId(GarrisonEntity.class, EntityDataSerializers.INT),
            RADIUS = SynchedEntityData.defineId(GarrisonEntity.class, EntityDataSerializers.INT), ALIVE = SynchedEntityData.defineId(GarrisonEntity.class, EntityDataSerializers.INT),
            CAPTURE = SynchedEntityData.defineId(GarrisonEntity.class, EntityDataSerializers.INT),
            /** How many men march round the base, and how far from the flag. */
            COMPANY = SynchedEntityData.defineId(GarrisonEntity.class, EntityDataSerializers.INT), BEAT = SynchedEntityData.defineId(GarrisonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> HOSTILE = SynchedEntityData.defineId(GarrisonEntity.class, EntityDataSerializers.BOOLEAN),
            CREW = SynchedEntityData.defineId(GarrisonEntity.class, EntityDataSerializers.BOOLEAN),
            /** Its machines go round it, see Mounted. */
            RIDE = SynchedEntityData.defineId(GarrisonEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> OWNER = SynchedEntityData.defineId(GarrisonEntity.class, EntityDataSerializers.STRING),
            /** ARMY: chosen in the menu, "" for that of the owner. FLAG: what flies on the pole, "" for the plain cloth. */
            ARMY = SynchedEntityData.defineId(GarrisonEntity.class, EntityDataSerializers.STRING), FLAG = SynchedEntityData.defineId(GarrisonEntity.class, EntityDataSerializers.STRING),
            /** The cut of the uniform: "" as goes with the flag, one of Gear.NATIONS, "black" for mercenaries. */
            KIT = SynchedEntityData.defineId(GarrisonEntity.class, EntityDataSerializers.STRING);
    /** Trades in the order they are filled. */
    private static final int[] TRADES = {SoldierEntity.RIFLE, SoldierEntity.MG, SoldierEntity.TANK_HUNTER, SoldierEntity.SNIPER, SoldierEntity.JAMMER, SoldierEntity.AIR_DEFENCE, SoldierEntity.RESERVE, SoldierEntity.RIFLE,
            SoldierEntity.RIFLE, SoldierEntity.MG, SoldierEntity.TANK_HUNTER, SoldierEntity.RESERVE, SoldierEntity.SNIPER, SoldierEntity.AIR_DEFENCE, SoldierEntity.RIFLE, SoldierEntity.RIFLE};
    private static final int CAPTURE_TICKS = 160;
    /** Who stands at the n-th place: with the ordinary trades go a medic, an officer, and in a hard army men in frames. */
    private int trade(int i) {
        int t = TRADES[i % TRADES.length]; var c = com.monolith.f35b.war.Npc.now; var k = com.monolith.f35b.war.Npc.of(hostile(), army(), drill());
        if (c.medics && (i == 7 || i == 12)) return SoldierEntity.MEDIC; if (c.officers && i == 8) return SoldierEntity.OFFICER;
        if (c.heavies && hostile() && (k == com.monolith.f35b.war.Npc.CORE || army().equals("mono") && k == com.monolith.f35b.war.Npc.HARD) && (i == 0 && size() > 4 || i == 9 || i == 14)) return SoldierEntity.HEAVY;
        return i == 15 ? SoldierEntity.RESERVE : t;
    }
    /** The men a flag of the raiders really has: as many as it says, times what the owner of the server has set. */
    private int force() { return hostile() ? Math.max(1, Math.min(28, (int) Math.round(size() * com.monolith.f35b.war.Npc.now.numbers))) : size(); }
    /** The level it was given for itself, "" for that of its kind; whether the Warden of the Monolith stands under it. */
    private String drill = ""; private boolean warden;
    /** Nobody takes the place of a man who has fallen here: a bunker that has been cleared stays clear. */
    private boolean last; public void last(boolean y) { last = y; } public boolean last() { return last; }
    public String drill() { return drill; }
    public boolean warden() { return warden; }

    /** Opens the menu; set by the client. */
    public static Consumer<GarrisonEntity> clientMenu;

    /** Free height over the flag, for the renderer. */
    public float room = -1;
    private double hp = 80;
    private int capture, reinforce;
    private List<Posts.Post> posts = List.of();

    public GarrisonEntity(EntityType<? extends GarrisonEntity> type, Level level) { super(type, level); noPhysics = true; }

    /** Raises the flag and mans the building at once. */
    public static GarrisonEntity place(ServerLevel l, BlockPos at, Entity owner, float yaw, boolean hostile, int size, int radius) {
        GarrisonEntity g = MonolithF35B.GARRISON.create(l, EntitySpawnReason.SPAWN_ITEM_USE);
        if (g == null) return null;
        g.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        g.setYRot(yaw);
        g.entityData.set(OWNER, owner == null ? "" : owner.getUUID().toString());
        g.set(hostile, size, radius, true);
        l.addFreshEntity(g);
        g.deploy(l);
        return g;
    }

    // ===================================================================== data
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(SIZE, 8); b.define(RADIUS, 20); b.define(ALIVE, 0); b.define(CAPTURE, 0); b.define(COMPANY, 0); b.define(BEAT, 0); b.define(HOSTILE, false); b.define(CREW, true); b.define(RIDE, false); b.define(OWNER, ""); b.define(ARMY, ""); b.define(FLAG, ""); b.define(KIT, ""); }
    public String army() { return entityData.get(ARMY); }
    public String flag() { return entityData.get(FLAG); }
    /** How the owner looked when he was last seen: the men keep wearing it while he is away. */
    private Look own = Look.PLAIN;
    /** The own flag of this base, and the one of the owner when he was last seen. */
    private byte[] drawn, his;
    public String kit() { return entityData.get(KIT); }
    public Look look() {
        Look l = !army().isEmpty() ? new Look(army(), "", hostile() ? 2 : 0, 7) : hostile() ? Look.RAIDERS : own;
        return kit().isEmpty() ? l : l.camo(kit().equals("black") ? "black" : "");
    }
    /** From the drawing board; null: the flag of the owner again. */
    public void paint(byte[] picture) { if (!(level() instanceof ServerLevel l)) return; drawn = picture; if (picture != null) entityData.set(ARMY, Look.CUSTOM); else if (army().equals(Look.CUSTOM)) entityData.set(ARMY, ""); colours(l); }
    private void colours(ServerLevel l) {
        UUID id = owner(); Player p = id == null ? null : l.getServer().getPlayerList().getPlayer(id);
        if (p != null) { own = p.getAttachedOrElse(Look.TYPE, Look.PLAIN); his = p.getAttached(Look.BANNER); }
        String f = look().flag(); byte[] b = !f.equals(Look.CUSTOM) ? null : army().equals(Look.CUSTOM) ? drawn : his;
        if (!java.util.Arrays.equals(b, getAttached(Look.BANNER))) setAttached(Look.BANNER, b);
        entityData.set(FLAG, f.isEmpty() ? look().army() : f.equals(Look.NONE) || f.equals(Look.CUSTOM) && b == null ? "" : f);
    }
    public int size() { return entityData.get(SIZE); }
    public int radius() { return entityData.get(RADIUS); }
    public int alive() { return entityData.get(ALIVE); }
    /** The company that marches round it. */
    public final com.monolith.f35b.army.Company company = new com.monolith.f35b.army.Company(this);
    public int marchers() { return entityData.get(COMPANY); }
    public int beat() { return entityData.get(BEAT); }
    public void march(int men, int round) { company.order(men, round <= 0 ? radius() + 14 : round); entityData.set(COMPANY, company.want); entityData.set(BEAT, company.beat); }
    /** Its machines on their round. */
    public final com.monolith.f35b.army.Mounted patrol = new com.monolith.f35b.army.Mounted(this);
    public boolean rides() { return entityData.get(RIDE); }
    public void ride(boolean on) { patrol.order(on); entityData.set(RIDE, on); if (on && level() instanceof ServerLevel l && !isRemoved() && tickCount > 0) { man(l); patrol.enlist(); } }
    /** Whether somebody, a man or the server, has said if this base has a company and machines on the round. */
    private boolean settled;
    /** A camp of the raiders that nobody has said anything about: a large one sends out a company and its machines, unless the next one does so already. */
    private void settle(ServerLevel l) {
        if (settled) return; settled = true; var c = com.monolith.f35b.war.Conf.main; if (!hostile() || !entityData.get(OWNER).isEmpty() || !crews() || size() < 6 || radius() < 30 || idle) return;
        if (!l.getEntitiesOfClass(GarrisonEntity.class, getBoundingBox().inflate(110, 40, 110), g -> g != this && g.hostile() && (g.marchers() > 0 || g.rides())).isEmpty()) return;
        if (c.raiders_company > 0) march(Math.min(c.raiders_company, com.monolith.f35b.army.Company.MOST), 0); if (c.raiders_ride) ride(true);
    }
    public boolean hostile() { return entityData.get(HOSTILE); }
    public boolean crews() { return entityData.get(CREW); }
    public String side() { return hostile() ? Sides.ENEMY : entityData.get(OWNER).isEmpty() ? null : "p:" + entityData.get(OWNER); }
    public boolean ownedBy(Player p) { return p.getUUID().toString().equals(entityData.get(OWNER)) || p.hasInfiniteMaterials(); }
    private void set(boolean hostile, int size, int radius, boolean crew) {
        entityData.set(HOSTILE, hostile); entityData.set(SIZE, Math.max(1, Math.min(MAX, size))); entityData.set(RADIUS, Math.max(6, Math.min(48, radius))); entityData.set(CREW, crew);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput n) {
        entityData.set(OWNER, n.getStringOr("owner", ""));
        set(n.getBooleanOr("hostile", false), n.getIntOr("size", 8), n.getIntOr("radius", 20), n.getBooleanOr("crew", true));
        entityData.set(ARMY, n.getStringOr("army", "")); own = n.read("look", Look.CODEC).orElse(Look.PLAIN); entityData.set(KIT, n.getStringOr("kit", "")); drawn = n.read("drawn", Look.PICTURE).orElse(null); his = n.read("his", Look.PICTURE).orElse(null);
        int men = n.getIntOr("company", -1); settled = men >= 0; ride(n.getBooleanOr("ride", false)); if (men > 0) { march(men, n.getIntOr("beat", 0)); company.left = Math.max(0, Math.min(men, n.getIntOr("company_left", men))); company.at = n.getDoubleOr("company_at", 0) + com.monolith.f35b.army.Company.PACE * Math.max(0, level().getGameTime() - n.getLongOr("company_time", level().getGameTime())); }
        hp = n.getDoubleOr("hp", 80); reinforce = n.getIntOr("reinforce", 0); drill = n.getStringOr("drill", ""); warden = n.getBooleanOr("warden", false); single = n.getBooleanOr("single", false); last = n.getBooleanOr("last", false);
    }
    @Override
    protected void addAdditionalSaveData(ValueOutput o) {
        o.putString("owner", entityData.get(OWNER)); o.putBoolean("hostile", hostile()); o.putInt("size", size()); o.putInt("radius", radius()); o.putBoolean("crew", crews());
        o.putString("army", army()); o.store("look", Look.CODEC, own); o.putString("kit", kit()); if (drawn != null) o.store("drawn", Look.PICTURE, drawn); if (his != null) o.store("his", Look.PICTURE, his);
        if (settled || company.want > 0) o.putInt("company", company.want); if (rides()) o.putBoolean("ride", true);
        if (company.want > 0) { o.putInt("beat", company.beat); o.putLong("company_time", level().getGameTime()); o.putInt("company_left", company.left); o.putDouble("company_at", company.at); }
        o.putDouble("hp", hp); o.putInt("reinforce", reinforce); if (!drill.isEmpty()) o.putString("drill", drill); if (warden) o.putBoolean("warden", true); if (single) o.putBoolean("single", true); if (last) o.putBoolean("last", true);
    }

    // ================================================================ behaviour
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean isPushable() { return false; }

    @Override
    public InteractionResult interact(Player p, InteractionHand hand) {
        if (p.isSecondaryUseActive()) { if (p instanceof net.minecraft.server.level.ServerPlayer sp && !hostile()) com.monolith.f35b.suit.Staff.join(sp, this); return InteractionResult.SUCCESS; }       // under this flag from now on
        if (!level().isClientSide()) return InteractionResult.SUCCESS;
        if (!ownedBy(p)) p.displayClientMessage(Component.translatable("hud.monolith_f35b.g_not_yours"), true);
        else if (clientMenu != null) clientMenu.accept(this);
        return InteractionResult.SUCCESS;
    }

    /** Everything but the company and the machines, which stay as they are. */
    public void order(Player p, int action, boolean hostile, int size, int radius, boolean crew, String army, String kit) { order(p, action, hostile, size, radius, crew, army, kit, marchers(), rides()); }
    /** From the menu. */
    public void order(Player p, int action, boolean hostile, int size, int radius, boolean crew, String army, String kit, int marchers, boolean ride) {
        if (!(level() instanceof ServerLevel l) || !ownedBy(p) || p.distanceToSqr(this) > 24 * 24) return;
        withdraw(l);
        if (action == PACK) {
            if (!p.hasInfiniteMaterials()) spawnAtLocation(l, new ItemStack(MonolithF35B.GARRISON_ITEM));
            discard();
            return;
        }
        set(hostile, size, radius, crew); entityData.set(ARMY, Look.FLAGS.contains(army) || army.equals(Look.CUSTOM) && drawn != null ? army : "");
        entityData.set(KIT, kit.equals("black") || java.util.Arrays.asList(com.monolith.f35b.suit.Gear.NATIONS).contains(kit) ? kit : "");
        if (action == DEPLOY) {
            if (entityData.get(OWNER).isEmpty()) entityData.set(OWNER, p.getUUID().toString());
            deploy(l);
            p.displayClientMessage(Component.translatable("hud.monolith_f35b.g_deployed", alive()), true);
        } else entityData.set(SIZE, Math.max(1, size));
        idle = action == WITHDRAW;
        march(action == DEPLOY ? Math.min(marchers, p.hasInfiniteMaterials() ? com.monolith.f35b.army.Company.MOST : com.monolith.f35b.war.Conf.main.company_men) : 0, 0); ride(action == DEPLOY && ride); settled = true;
    }
    private boolean idle;

    private List<SoldierEntity> men(ServerLevel l) { return l.getEntitiesOfClass(SoldierEntity.class, getBoundingBox().inflate(radius() + 90), s -> s.isAlive() && s.unit < 0 && getUUID().equals(s.home)); }
    private void withdraw(ServerLevel l) { company.dismiss(); for (SoldierEntity s : men(l)) { s.stopRiding(); s.discard(); } entityData.set(ALIVE, 0); }

    private void deploy(ServerLevel l) {
        colours(l);
        int n = force();
        posts = Posts.find(l, blockPosition(), radius(), n);
        List<Posts.Post> free = new ArrayList<>(posts);
        // whoever needs a view chooses first
        int[] order = {SoldierEntity.SNIPER, SoldierEntity.AIR_DEFENCE, SoldierEntity.TANK_HUNTER, SoldierEntity.JAMMER, SoldierEntity.MG, SoldierEntity.RIFLE, SoldierEntity.HEAVY, SoldierEntity.OFFICER, SoldierEntity.MEDIC, SoldierEntity.RESERVE};
        int made = 0;
        for (int role : order) for (int i = 0; i < n; i++) {
            if (trade(i) != role || free.isEmpty()) continue;
            Posts.Post best = null; double bs = -1e9;
            for (Posts.Post q : free) {
                boolean walks = role == SoldierEntity.RESERVE || role >= SoldierEntity.MEDIC;
                double s = q.score() + (q.high() ? role == SoldierEntity.SNIPER || role == SoldierEntity.AIR_DEFENCE ? 12 : walks ? -12 : 0 : 0) - (walks ? 2 * q.score() : 0);
                if (s > bs) { bs = s; best = q; }
            }
            free.remove(best);
            if (recruit(l, best, role, true) != null) made++;
        }
        if (warden && hostile() && com.monolith.f35b.war.Npc.now.warden && men(l).stream().noneMatch(s -> s.role == SoldierEntity.WARDEN)) recruit(l, new Posts.Post(blockPosition(), getYRot(), 0, false), SoldierEntity.WARDEN, true);
        entityData.set(ALIVE, made);
        idle = false;
        reinforce = 0;
        if (crews()) man(l);
    }

    private SoldierEntity recruit(ServerLevel l, Posts.Post q, int role, boolean atPost) {
        SoldierEntity s = MonolithF35B.SOLDIER.create(l, EntitySpawnReason.TRIGGERED);
        if (s == null) return null;
        s.home = getUUID(); s.side = side(); s.role = role; s.post = q.at(); s.watch = q.yaw();
        Vec3 p = atPost ? Vec3.atBottomCenterOf(q.at()) : position().add(0.4, 0.1, 1.2);
        s.setPos(p);
        s.setYRot(q.yaw()); s.setYBodyRot(q.yaw()); s.setYHeadRot(q.yaw());
        l.addFreshEntity(s);
        return s;
    }

    /** Somebody more than the flag has places for: called for this fight, and gone with it. */
    SoldierEntity helper(ServerLevel l, BlockPos at, int role) { SoldierEntity s = recruit(l, new Posts.Post(at, random.nextFloat() * 360 - 180, 0, false), role, true); if (s != null) { s.called = true; s.post = null; } return s; }
    void hold(int men, String level, boolean warden) { set(true, men, 24, false); entityData.set(ARMY, "mono"); entityData.set(KIT, "black"); drill = com.monolith.f35b.war.Npc.find(level) == null ? "" : level; this.warden = warden; }
    void raise(ServerLevel l) { deploy(l); }

    /** Somewhere about the flag where a man on his rounds may go; null: there is nothing to stand on. */
    BlockPos somewhere(net.minecraft.util.RandomSource r) {
        if (!posts.isEmpty() && r.nextInt(3) == 0) return posts.get(r.nextInt(posts.size())).at();
        double a = r.nextDouble() * Math.PI * 2, d = 3 + r.nextDouble() * Math.min(30, radius() * 0.9); BlockPos p = BlockPos.containing(getX() + Math.cos(a) * d, getY(), getZ() + Math.sin(a) * d);
        for (int dy : new int[]{0, 1, -1, 2, -2, 3, -3, 4}) if (Posts.stand(level(), p.above(dy))) return p.above(dy); return null;
    }
    private long called;
    /** A camp of one fight: nobody comes after the fallen, and nobody takes its flag over. */
    private boolean single;
    public static GarrisonEntity camp(ServerLevel l, BlockPos at, float yaw, int size, int radius, boolean crews, String level) {
        GarrisonEntity g = MonolithF35B.GARRISON.create(l, EntitySpawnReason.SPAWN_ITEM_USE); if (g == null) return null; g.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5); g.setYRot(yaw); g.set(true, size, radius, crews); g.drill = com.monolith.f35b.war.Npc.find(level) == null ? "" : level; g.single = true; g.settled = true; l.addFreshEntity(g); g.deploy(l); return g;
    }
    /** The one the others guard: he has a name, more life than an officer, and stays where he is put. */
    public SoldierEntity chief(ServerLevel l, BlockPos at, String name, int grade) {
        SoldierEntity s = recruit(l, new Posts.Post(at, getYRot(), 0, false), SoldierEntity.OFFICER, true); if (s == null) return null; s.called = true; s.setCustomName(Component.literal(name)); s.setCustomNameVisible(true); s.life = 1.5 + grade; return s;
    }
    /** From which tick on the next grenade may fly from here. */
    long nades;
    /** Men of this flag are in a fight: the flags of the same side within reach send those who have no window to hold. */
    void radio(ServerLevel l, Vec3 at, double far) {
        if (l.getGameTime() - called < 300) return; called = l.getGameTime();
        for (GarrisonEntity o : l.getEntitiesOfClass(GarrisonEntity.class, getBoundingBox().inflate(far, 24, far), o -> o != this && side() != null && side().equals(o.side()))) {
            int n = 0; for (SoldierEntity s : o.men(l)) if (s.roams() && n < Math.max(1, o.size() / 4)) { s.mind().help(at); n++; }
        }
    }

    /** How willingly he is spared for a tank: 0 at once, 1 for the round only, 2 never. */
    private static int fits(SoldierEntity s) { return s.role == SoldierEntity.RIFLE || s.role == SoldierEntity.RESERVE ? 0 : s.role == SoldierEntity.MG || s.role == SoldierEntity.MEDIC || s.role == SoldierEntity.OFFICER ? 1 : 2; }
    /** Puts gunners into empty tanks standing by. */
    private void man(ServerLevel l) {
        for (TankEntity t : l.getEntitiesOfClass(TankEntity.class, getBoundingBox().inflate(radius() + 12), t -> t.isAlive() && t.getPassengers().isEmpty())) {
            SoldierEntity best = null;
            // riflemen first; for machines that are to go on the round a machine gunner or the medic leaves his place as well
            for (SoldierEntity s : men(l)) if (s.getVehicle() == null && fits(s) < (rides() ? 2 : 1) && (best == null || fits(s) < fits(best) || fits(s) == fits(best) && s.distanceToSqr(t) < best.distanceToSqr(t))) best = s;
            if (best == null) return;
            best.startRiding(t, true, true); t.seats().post(best, t.seats().seat(Seats.DRIVER)); if (hostile()) Shells.fill(t);                        // nobody has shot at them for a while: they have had time to load
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel l)) return;
        if (tickCount % 40 == 1) { colours(l); if (tickCount > 60) settle(l); company.enlist(); patrol.enlist(); if (rides() && !idle && tickCount % 200 == 41) man(l); }
        if (tickCount % 10 == 0 && !idle) {
            List<SoldierEntity> men = men(l);
            entityData.set(ALIVE, men.size());
            boolean contested = !l.getEntities(this, getBoundingBox().inflate(12, 5, 12), e -> e.isAlive() && (e instanceof Player p && !p.isSpectator() || e instanceof SoldierEntity) && Sides.hostile(side(), e)).isEmpty();
            men.removeIf(s -> s.role == SoldierEntity.WARDEN || s.called); int force = force();
            // while a foe who is alive stands anywhere on this ground nobody new comes: what has been cleared is clear until he goes
            if (men.size() < force && !contested && !single && !last && !foes(l)) {
                if ((reinforce += 10) >= com.monolith.f35b.war.Npc.now.reinforce_seconds * 20) {
                    reinforce = 0;
                    if (posts.isEmpty()) posts = Posts.find(l, blockPosition(), radius(), force);
                    int[] have = new int[SoldierEntity.WARDEN + 1];
                    for (SoldierEntity s : men) have[s.role]++;
                    int role = SoldierEntity.RIFLE;
                    for (int i = 0; i < force; i++) if (--have[trade(i)] < 0) { role = trade(i); break; }
                    for (Posts.Post q : posts) if (men.stream().noneMatch(s -> q.at().equals(s.post))) { recruit(l, q, role, false); break; }
                }
            } else if (men.size() >= force) reinforce = 0;
        }
        capture(l);
    }

    private boolean foes(ServerLevel l) { if (side() == null) return false; double r = radius() + 24; for (Player p : l.players()) if (p.isAlive() && !p.isSpectator() && !p.isCreative() && Math.abs(p.getY() - getY()) < 40 && Math.hypot(p.getX() - getX(), p.getZ() - getZ()) < r && Sides.hostile(side(), p)) return true; return false; }
    private void capture(ServerLevel l) {
        if (single) return;
        Player by = null;
        if (side() != null) for (Player p : l.players()) if (p.isAlive() && !p.isSpectator() && p.distanceToSqr(this) < 12 && Sides.hostile(side(), p)) by = p;
        boolean held = by != null && l.getEntitiesOfClass(SoldierEntity.class, getBoundingBox().inflate(9, 4, 9), s -> s.isAlive() && getUUID().equals(s.home)).isEmpty();
        if (!held) { if (capture > 0) { capture -= 2; if (capture <= 0) { capture = 0; } } if (tickCount % 5 == 0) entityData.set(CAPTURE, capture * 100 / CAPTURE_TICKS); return; }
        capture++;
        if (tickCount % 5 == 0) { entityData.set(CAPTURE, capture * 100 / CAPTURE_TICKS); by.displayClientMessage(Component.translatable("hud.monolith_f35b.g_capture", capture * 100 / CAPTURE_TICKS), true); }
        if (capture < CAPTURE_TICKS) return;
        capture = 0;
        withdraw(l);
        entityData.set(OWNER, by.getUUID().toString());
        entityData.set(HOSTILE, false); entityData.set(ARMY, ""); entityData.set(KIT, ""); own = Look.PLAIN; his = drawn = null;
        deploy(l);
        by.displayClientMessage(Component.translatable("hud.monolith_f35b.g_taken"), true);
    }

    @Override
    public boolean hurtServer(ServerLevel l, DamageSource source, float amount) {
        if (isRemoved()) return false;
        Entity by = source.getEntity();
        if (source.getDirectEntity() instanceof Player p && p.hasInfiniteMaterials() && p.isShiftKeyDown()) { withdraw(l); discard(); return true; }
        if (by != null && side() != null && side().equals(Sides.of(by))) return false;
        hp -= amount;
        if (hp <= 0) { l.explode(this, getX(), getY() + 1, getZ(), 1.5f, Level.ExplosionInteraction.NONE); discard(); }
        return true;
    }

    protected AABB makeBoundingBox(Vec3 at) { return new AABB(at.x - 0.8, at.y, at.z - 0.8, at.x + 0.8, at.y + 2.2, at.z + 0.8); }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 300 * 300; }
    public UUID owner() { try { return UUID.fromString(entityData.get(OWNER)); } catch (IllegalArgumentException e) { return null; } }
}
