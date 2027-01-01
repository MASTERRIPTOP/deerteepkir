package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.suit.Hide;
import com.monolith.f35b.suit.Look;
import com.monolith.f35b.item.EwItem;
import com.monolith.f35b.physics.V3;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * A soldier. Either one of those in the back of a Bradley or an Mi-24, or part of a garrison: then he holds a post in the building,
 * and by trade carries a rifle, a machine gun, a sniper rifle, a Javelin, an Igla or the anti-drone gun.
 */
public class SoldierEntity extends PathfinderMob {
    public static final int RIFLE = 0, MG = 1, SNIPER = 2, TANK_HUNTER = 3, AIR_DEFENCE = 4, JAMMER = 5, RESERVE = 6, /* dresses the wounds of the others */ MEDIC = 7, /* in a frame, with a machine gun */ HEAVY = 8, /* the men about him shoot better */ OFFICER = 9, /* see Warden */ WARDEN = 10;
    private static final int[] RANKS = {1, 2, 3, 4, 3, 5, 3, 3, 4, 7, 11};
    private static final EntityDataAccessor<Boolean> AIMING = SynchedEntityData.defineId(SoldierEntity.class, EntityDataSerializers.BOOLEAN),
            RAIDER = SynchedEntityData.defineId(SoldierEntity.class, EntityDataSerializers.BOOLEAN);
    /** Whose own flag he wears: number of the base or the player, 0 nobody. The picture itself is sent once, with that one. */
    private static final EntityDataAccessor<Integer> LORD = SynchedEntityData.defineId(SoldierEntity.class, EntityDataSerializers.INT);
    private byte[] shown;
    public byte[] banner() { byte[] own = getAttached(Look.BANNER); if (own != null) return own; Entity e = entityData.get(LORD) == 0 ? null : level().getEntity(entityData.get(LORD)); byte[] b = e == null ? null : e.getAttached(Look.BANNER); return b != null ? shown = b : shown; }
    private static final EntityDataAccessor<Float> CROUCH = SynchedEntityData.defineId(SoldierEntity.class, EntityDataSerializers.FLOAT);
    /** An actor: what he does with his hands, see the script of the trailer; 0 for a soldier like any other. */
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(SoldierEntity.class, EntityDataSerializers.INT), WOUNDS = SynchedEntityData.defineId(SoldierEntity.class, EntityDataSerializers.INT);
    /** His wounds, each where he was struck; null while he has none. What others see of them: {@link com.monolith.f35b.life.Body#look}. */
    private com.monolith.f35b.life.Body flesh;
    public int wounds() { return entityData.get(WOUNDS); }
    /** Somebody has put a bandage on all of it. */
    void dressed() { if (flesh != null) { flesh.kit(); entityData.set(WOUNDS, flesh.look()); } }
    private void struck(DamageSource s, float taken) {
        int kind = com.monolith.f35b.life.Life.kind(s); if (taken <= 0 || kind == com.monolith.f35b.life.Body.OTHER || kind == com.monolith.f35b.life.Body.BURN) return; if (flesh == null) flesh = new com.monolith.f35b.life.Body();
        int z = com.monolith.f35b.life.Life.zone(this, s, kind); flesh.hit(z, kind == com.monolith.f35b.life.Body.BLAST ? taken * .8f : kind == com.monolith.f35b.life.Body.CUT && taken >= .5f ? Math.max(taken, 2.1f) : taken, kind, 1, com.monolith.f35b.life.Life.conf);          /* a bullet that has come through leaves its mark, however much of it the plates have taken */ entityData.set(WOUNDS, flesh.look()); if (flesh.bleed[z] > 0) com.monolith.f35b.life.Life.blood(this, Math.min(10, 3 + (int) taken), z);
    }
    /** Once a second: blood runs from where it was let, takes some of his strength, though never the last of it, and stops in its time. */
    private void bleed() {
        int w = flesh.worst(); if (w >= com.monolith.f35b.life.Body.MEDIUM && role != WARDEN && getHealth() > 3) setHealth(getHealth() - (w == com.monolith.f35b.life.Body.HEAVY ? .5f : .2f)); if (w > 0 && tickCount / 20 % 2 == 0) com.monolith.f35b.life.Life.blood(this, w + 1, flesh.worstZone());
        flesh.idle(); int l = flesh.look(); if (l != wounds()) entityData.set(WOUNDS, l); if (l == 0 && !flesh.bleeding()) flesh = null;
    }
    private boolean staged;
    public int act() { return entityData.get(ACT); }
    /**
     * Puts him on a stage: he is nobody's man, sees no enemy, carries nothing and stands where he is put. He is not written to the disk.
     * @param bare no helmet, for whoever wears something else on his head
     */
    public void stage(Look look, int rank, boolean bare) {
        staged = true; equipped = true; kit = ""; setNoAi(true); setInvulnerable(true); setSilent(true); setCustomName(null);
        dress(look); setAttached(Look.RANK, rank); setAttached(com.monolith.f35b.suit.Gears.PACK, null); if (bare) setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
    }
    /** What an actor does with his hands when he is the man of the second film: his looks and all he does are the script's then, see the renderer. */
    public static final int STAR = 100;
    /** Puts him on a stage as himself: no uniform over what he wears in his own skin, nothing on his head, nothing in his hands. */
    public void star() {
        staged = true; equipped = true; kit = ""; setNoAi(true); setInvulnerable(true); setSilent(true); setCustomName(null);
        for (EquipmentSlot at : EquipmentSlot.values()) setItemSlot(at, ItemStack.EMPTY);
        setAttached(com.monolith.f35b.suit.Gears.PACK, null); entityData.set(ACT, STAR);
    }
    /** Where an actor stands, which way he looks and what his hands do. */
    public void stand(double x, double y, double z, float yaw, int act) { setPos(x, y, z); turn(yaw); setDeltaMovement(Vec3.ZERO); fallDistance = 0; if (act() != act) entityData.set(ACT, act); }
    @Override public boolean shouldBeSaved() { return !staged && unit < 0 && super.shouldBeSaved(); }
    private static final String[] MINE = {"tacz:mil_ak12", "tacz:mil_pecheneg", "tacz:mil_svdm"}, THEIRS = {"tacz:m4a1", "tacz:m249", "tacz:mk14"};
    private static final int[] ROUNDS = {30, 100, 10};

    /** The vehicle or the flag this soldier belongs to, and his side. Server only. */
    public UUID home;
    /** What his hands do when he has given himself up, and when they are tied: see act(). */
    public static final int HANDS_UP = 3, HANDS_TIED = 1;
    /** Whether he still fights, see war/Prison: who leads him, since when, whether he has been told to wait, has cuffs on, has once thought of giving up. */
    public int yield, lags; public UUID captor; public long since; public boolean waits, cuffed, wavered;
    /** He fights no more: the rifle is gone, his flag and his company count him no longer. */
    public void give(int how) {
        yield = how; enemy = big = null; grudge = null; if (company != null) { company.lose(this); company = null; } unit = -1; home = null; post = null; called = true; special = ItemStack.EMPTY; take(ItemStack.EMPTY); entityData.set(AIMING, false); entityData.set(CROUCH, 0f); getNavigation().stop(); act(how == com.monolith.f35b.war.Prison.UP ? HANDS_UP : how == com.monolith.f35b.war.Prison.TIED ? HANDS_TIED : 0);
    }
    public void halt() { getNavigation().stop(); }
    public void walk(Vec3 to, double speed) { go(to, speed); }
    public void eyes(Vec3 at) { aim(at); }
    /** So many times the life of his trade. */
    double life = 1;
    public String side;
    public int role;
    public BlockPos post;
    /** Blinded and deafened until this tick of the world: he sees nobody and does not fire. */
    public long dazed;
    /** Called by the Warden: he counts for no post. */
    boolean called;
    /** The way to look when nothing happens. */
    public float watch;
    /** His place in a marching company, or -1; and the company itself. Whoever marches is not written to the disk: his company is. */
    public int unit = -1; public com.monolith.f35b.army.Company company;

    private int slot, ramp = -1, burst, pause, reload, cooldown, locked, lost;           // ramp: ticks along the ramp, or -1
    private boolean leaving, equipped, arsenal;           // arsenal: the gun comes from the weapons mod
    private ItemStack gun = ItemStack.EMPTY, special = ItemStack.EMPTY;
    private Entity enemy, big;
    /** Whom he has in his eye. */
    public Entity enemy() { return enemy; }
    private LivingEntity grudge;

    public SoldierEntity(EntityType<? extends SoldierEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        getNavigation().setCanOpenDoors(true);
        xpReward = 0;
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.MOVEMENT_SPEED, 0.29)
                .add(Attributes.ARMOR, 10).add(Attributes.FOLLOW_RANGE, 64).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new OpenDoorGoal(this, true));
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(AIMING, false); b.define(RAIDER, false); b.define(CROUCH, 0f); b.define(LORD, 0); b.define(ACT, 0); b.define(WOUNDS, 0); }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    /** Bent double under the low roof of the bay, 0..1. */
    public float crouch() { return entityData.get(CROUCH); }
    public boolean aiming() { return entityData.get(AIMING); }
    public boolean raider() { return entityData.get(RAIDER); }

    @Override
    protected void addAdditionalSaveData(ValueOutput o) {
        super.addAdditionalSaveData(o);
        if (home != null) o.putString("home", home.toString());
        if (side != null) o.putString("side", side);
        o.putInt("slot", slot); o.putInt("role", role); o.putDouble("watch", watch); if (called) o.putBoolean("called", true); if (yield > 0) { o.putInt("yield", yield); o.putBoolean("cuffed", cuffed); o.putBoolean("waits", waits); if (captor != null) o.putString("captor", captor.toString()); }
        if (post != null) { o.putBoolean("posted", true); o.putInt("px", post.getX()); o.putInt("py", post.getY()); o.putInt("pz", post.getZ()); }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput n) {
        super.readAdditionalSaveData(n);
        String h = n.getStringOr("home", "");
        try { home = h.isEmpty() ? null : UUID.fromString(h); } catch (IllegalArgumentException e) { home = null; }
        side = n.getStringOr("side", ""); if (side.isEmpty()) side = null;
        slot = n.getIntOr("slot", 0); role = n.getIntOr("role", RIFLE); watch = (float) n.getDoubleOr("watch", 0); called = n.getBooleanOr("called", false); yield = n.getIntOr("yield", 0); cuffed = n.getBooleanOr("cuffed", false); waits = n.getBooleanOr("waits", false); captor = com.monolith.f35b.os.OsServer.uuid(n.getStringOr("captor", ""));
        if (n.getBooleanOr("posted", false)) post = new BlockPos(n.getIntOr("px", 0), n.getIntOr("py", 0), n.getIntOr("pz", 0));
    }

    // ===================================================================== kit
    private int calibre() { return role == MG || role == HEAVY || role == WARDEN ? 1 : role == SNIPER ? 2 : 0; }

    private void equip() {
        equipped = true;
        boolean raider = Sides.ENEMY.equals(side);
        entityData.set(RAIDER, raider);
        int c = calibre();
        gun = GunBridge.make((raider ? THEIRS : MINE)[c], ROUNDS[c], c != 2);
        arsenal = !gun.isEmpty();
        if (!arsenal) gun = new ItemStack(MonolithF35B.CARBINE);
        if (!hasCustomName()) setCustomName(net.minecraft.network.chat.Component.literal(nick(raider)));
        special = role == TANK_HUNTER ? new ItemStack(MonolithF35B.JAVELIN_ITEM) : role == AIR_DEFENCE ? new ItemStack(MonolithF35B.IGLA_ITEM) : role == JAMMER ? new ItemStack(MonolithF35B.EWGUN_ITEM) : ItemStack.EMPTY;
        setDropChance(EquipmentSlot.MAINHAND, 0);
        take(gun);
        if (level() instanceof ServerLevel l) { dress(colours(l)); strength(true); }
    }

    /** The colours of the flag he serves, or of the player whose man he is. */
    private Look colours(ServerLevel l) {
        if (home != null && l.getEntity(home) instanceof GarrisonEntity g) { kit = g.kit(); entityData.set(LORD, g.getId()); return g.look(); }
        kit = "";
        if (Sides.ENEMY.equals(side)) return Look.RAIDERS;
        if (side != null) for (Player p : l.getServer().getPlayerList().getPlayers()) if (side.equals(Sides.player(p))) { entityData.set(LORD, p.getId()); return p.getAttachedOrElse(Look.TYPE, Look.PLAIN); }
        Look had = getAttached(Look.TYPE); return had == null ? Look.PLAIN : had;
    }
    /** Helmet, vest, uniform, boots, for the heavy trades a pack. Only the looks: how much a soldier stands has nothing to do with it. */
    private String kit = "", cut;
    private void dress(Look l) {
        String n = kit.equals("black") || kit.isEmpty() && l.flag().equals(Look.NONE) ? "us" : kit.isEmpty() ? l.army() : kit; cut = kit;
        setAttached(Look.TYPE, l); setAttached(Look.RANK, RANKS[Math.max(0, Math.min(WARDEN, role))]);
        setAttached(com.monolith.f35b.suit.Gears.PACK, role == RIFLE || role == SNIPER || role == OFFICER || role == HEAVY || role == WARDEN ? null : n);
        wear(EquipmentSlot.HEAD, "suit_h_" + n); wear(EquipmentSlot.CHEST, "suit_" + n); wear(EquipmentSlot.LEGS, "suit_l_" + n); wear(EquipmentSlot.FEET, "suit_b_" + n);
        if (role == WARDEN) { Warden.dress(this); return; }
        // no two of them alike: a scarf, glasses, a radio; the officer goes without a helmet
        int h = Math.floorMod(getUUID().hashCode() / 7, 100); String own = role == OFFICER ? "beret." + (kit.equals("black") ? 4 : 12) + ",aviator.0,handset.0" : (h < 16 ? "balaclava.3" : h < 28 ? "shemagh." + (h % 2 == 0 ? 9 : 15) : h < 38 ? "aviator.0" : h < 46 ? "ski.5" : "") + (h % 5 == 0 ? ",handset.0" : "") + (h % 7 == 0 ? ",gloves.3" : "") + (h % 11 == 0 ? ",flask.0" : "");
        if (own.startsWith(",")) own = own.substring(1); setAttached(com.monolith.f35b.suit.Style.TYPE, own.isEmpty() ? null : own); if (role == OFFICER) setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY); if (role == MEDIC) setAttached(com.monolith.f35b.suit.Gears.PACK, "med");
        String f = role == HEAVY ? "heavy" : kit.equals("mono") && drill() == com.monolith.f35b.war.Npc.CORE && (getId() & 3) == 0 ? "assault" : "";
        if (!f.isEmpty()) { ItemStack c = getItemBySlot(EquipmentSlot.CHEST); com.monolith.f35b.suit.Exo.NONE.frame(f, com.monolith.f35b.suit.Exo.FULL).onto(c); setItemSlot(EquipmentSlot.CHEST, c); }
    }
    void wearIt(EquipmentSlot at, String id) { wear(at, id); }
    private void wear(EquipmentSlot at, String id) {
        ItemStack i = new ItemStack(com.monolith.f35b.suit.Gear.ALL.get(id).item);
        i.set(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS, net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY);
        setItemSlot(at, i); setDropChance(at, 0);
    }

    private static final String[] OURS = {"Boris", "Volk", "Sanya_PRO", "Tixiy", "KotBoris", "Dimon4ik", "Zubr", "Grom", "Lis_iz_lesa", "Medved", "Shustriy", "Kirpich", "Bublik", "Kapitan", "Pixel", "Sokol"},
            FOES = {"Raider", "Skull", "Ghost", "Viper", "Reaper", "Jackal", "Razor", "Shadow", "Cobra", "Hunter", "Rogue", "Crow", "Wolf", "Blade", "Nomad", "Storm"};
    private String nick(boolean raider) {
        String n = (raider ? FOES : OURS)[random.nextInt(16)];
        return random.nextInt(3) == 0 ? n : n + "_" + (random.nextBoolean() ? 1 + random.nextInt(99) : 2005 + random.nextInt(12));
    }

    private void take(ItemStack s) {
        if (getMainHandItem() == s) return;
        setItemSlot(EquipmentSlot.MAINHAND, s);
        burst = 0;
        if (s == gun && arsenal) GunBridge.draw(this);
    }

    // ===================================================================== ramp
    private int late;
    public boolean onRamp() { return ramp >= 0; }

    void comeOut(Entity vehicle, int slot) {
        Carrier b = (Carrier) vehicle;
        home = vehicle.getUUID();
        String s = Sides.of(vehicle);
        if (s != null) side = s;
        this.slot = slot;
        ramp = 0; leaving = true;
        entityData.set(CROUCH, 1f);
        setPos(b.onRamp(0, b.lane(slot)));
        face(b, true);
    }

    private void face(Carrier b, boolean outwards) {
        Vec3 d = b.onRamp(1, b.lane(slot)).subtract(b.onRamp(0, b.lane(slot))).scale(outwards ? 1 : -1);
        turn((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
    }

    private void turn(float yaw) { setYRot(yaw); setYBodyRot(yaw); setYHeadRot(yaw); }

    // ===================================================================== how well he fights
    private final Tactics mind = new Tactics(this);
    Tactics mind() { return mind; }
    private com.monolith.f35b.war.Npc.Level drill = com.monolith.f35b.war.Npc.NORMAL; private int turned = -1;
    /** His level: what his flag says, or what holds for all of its kind. */
    com.monolith.f35b.war.Npc.Level drill() { return drill; }
    private void strength(boolean fresh) {
        if (!(level() instanceof ServerLevel l)) return; GarrisonEntity g = home != null && l.getEntity(home) instanceof GarrisonEntity q ? q : null;
        com.monolith.f35b.war.Npc.Level k = com.monolith.f35b.war.Npc.of(Sides.ENEMY.equals(side), g == null ? "" : g.army(), g == null ? "" : g.drill()); if (!fresh && k == drill && turned == com.monolith.f35b.war.Npc.turn) return;
        drill = k; turned = com.monolith.f35b.war.Npc.turn; double many = role == HEAVY ? 2 : role == OFFICER ? 1.4 : role == WARDEN ? Warden.health(k) / 30 / k.health() : 1;
        double h = Math.min(1024, 30 * k.health() * (role == WARDEN ? 1 : com.monolith.f35b.war.Npc.now.health) * many * life); float share = fresh && getHealth() >= getMaxHealth() ? 1 : getHealth() / Math.max(1, getMaxHealth());
        base(Attributes.MAX_HEALTH, h); setHealth((float) (h * share)); base(Attributes.ARMOR, Math.min(30, k.armour() + (role == HEAVY ? 5 : role == WARDEN ? 8 : 0))); base(Attributes.MOVEMENT_SPEED, 0.29 * k.speed() * (role == HEAVY ? 0.84 : 1));
        base(Attributes.KNOCKBACK_RESISTANCE, role == HEAVY ? 0.8 : role == WARDEN ? 1 : 0); base(Attributes.SCALE, role == WARDEN ? 1.35 : role == HEAVY ? 1.08 : 1);
    }
    private void base(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> a, double v) { var i = getAttribute(a); if (i != null && Math.abs(i.getBaseValue() - v) > 1e-4) i.setBaseValue(v); }
    /** No window and no roof is his: he walks about, and goes where he is needed. */
    /** He goes there and fights whatever he meets on the way. */
    public void send(Vec3 at) { mind.march(at); }
    boolean roams() { return role == RESERVE || role == MEDIC || role == OFFICER || role == HEAVY; }
    boolean heavy() { return role == HEAVY || role == WARDEN; }
    boolean reloading() { return reload > 0; }
    /** What he is at, for trials: see Tactics. */
    public int doing() { return mind.state; }
    /** Bent double behind something, 0 to 1. */
    void stoop(float k) { if (entityData.get(CROUCH) != k) entityData.set(CROUCH, k); }
    /** So many ticks until the next burst at the least. */
    void hush(int n) { pause = Math.max(pause, n); }
    void lookTo(Vec3 at) { aim(at); }
    private long led;
    private boolean led(ServerLevel sl) { return sl.getGameTime() < led; }

    // ===================================================================== brain
    /** Somebody with a head of his own thinks here, and then nothing of what follows is done. */
    protected boolean brain(ServerLevel sl) { return false; }
    protected void raider(boolean v) { entityData.set(RAIDER, v); }
    /** He has seen to his kit himself. */
    protected void equipped() { equipped = true; }
    /** On the client: when he began what he is doing now. */
    public int acted;
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> k) { super.onSyncedDataUpdated(k); if (ACT.equals(k)) acted = tickCount; }
    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl) || !isAlive() || staged) return; if (flesh != null && (tickCount + getId()) % 20 == 0) bleed();
        if (brain(sl)) return;
        if (yield > 0) { if (!equipped) { equipped = true; dress(colours(sl)); take(ItemStack.EMPTY); act(yield == com.monolith.f35b.war.Prison.UP ? HANDS_UP : yield == com.monolith.f35b.war.Prison.TIED ? HANDS_TIED : 0); } com.monolith.f35b.war.Prison.tick(this, sl); return; }
        if (equipped && (tickCount + getId()) % 100 == 0) strength(false);
        if (!equipped) equip(); else if ((tickCount + getId()) % 60 == 0) { Look l = colours(sl); if (!l.equals(getAttached(Look.TYPE)) || !kit.equals(cut)) dress(l); }
        if (getVehicle() instanceof MonolithVehicle && !(getVehicle().getAttached(com.monolith.f35b.suit.Livery.TYPE) instanceof com.monolith.f35b.suit.Livery y && !y.flag().isEmpty()) && getAttached(Look.TYPE) instanceof Look l) { Look f = l.flag().isEmpty() ? l.flag(l.army()) : l; Entity b = home == null ? null : sl.getEntity(home); com.monolith.f35b.suit.Livery.mark(getVehicle(), f, b == null ? null : b.getAttached(Look.BANNER)); }
        if (getVehicle() instanceof MonolithVehicle) { enemy = null; return; }     // the vehicle does the shooting
        if (cooldown > 0) cooldown--;
        if (unit >= 0) { if (company == null || company.way() == null) discard(); else company(sl); return; }
        Entity h = home == null ? null : sl.getEntity(home);
        if (h instanceof Carrier b && h.isAlive()) { squad(sl, b); return; }
        if (ramp >= 0) { ramp = -1; noPhysics = false; entityData.set(CROUCH, 0f); }
        garrison(sl, h instanceof GarrisonEntity g ? g : null);
    }

    private void squad(ServerLevel sl, Carrier b) {
        if (ramp >= 0) {
            noPhysics = true;
            fallDistance = 0;
            double t = ramp / (double) b.walk(), way = leaving ? t : 1 - t;
            setPos(b.onRamp(way, b.lane(slot)));
            entityData.set(CROUCH, (float) Math.max(0, Math.min(1, (b.stoop() - way) / 0.18)));
            setDeltaMovement(Vec3.ZERO);
            face(b, leaving);
            if (++ramp > b.walk()) {
                ramp = -1; noPhysics = false;
                entityData.set(CROUCH, 0f);
                if (!leaving) { b.seat(this); return; }
                Vec3 f = b.foot(b.lane(slot));
                setPos(getX(), Math.max(f.y, getY()), getZ());
            }
            return;
        }
        if ((tickCount + getId()) % 8 == 0) look(sl);
        entityData.set(AIMING, enemy != null);
        if (!b.squadOut()) {                                                   // called back
            Vec3 f = b.foot(b.lane(slot));
            double dx = f.x - getX(), dz = f.z - getZ();
            late = dx * dx + dz * dz < 64 ? late + 1 : 0;                       // a wing or a pod in the way: his comrades give him a hand
            if (dx * dx + dz * dz < 2.6 && Math.abs(f.y - getY()) < 2 || late > 100) {
                getNavigation().stop();
                if (b.open() >= 1) { ramp = 0; leaving = false; late = 0; }
            } else if (tickCount % 10 == 0) go(f, 1.35);
            shoot(sl);
            return;
        }
        if (enemy != null) {
            if (distanceTo(enemy) > 30) { if (tickCount % 10 == 0) go(enemy.position(), 1.2); } else getNavigation().stop();
        } else if (tickCount % 10 == 0) {
            Vec3 p = b.ring(slot);                                           // a ring around the vehicle
            double d = p == null ? 0 : Math.hypot(p.x - getX(), p.z - getZ());
            if (d > 2.5) go(p, d > 16 ? 1.4 : 1.05);
        }
        shoot(sl);
    }

    // --------------------------------------------------------------- in a company
    private final double[] spot = new double[7]; private BlockPos cover; private int hid;
    /** Has he been shot at and not yet seen by whom? */
    public boolean wary() { return grudge != null && grudge.isAlive(); }
    /** The ranks break up: everybody for himself. */
    public void scatter() { cover = null; hid = 0; getNavigation().stop(); }
    protected void act(int a) { if (act() != a) entityData.set(ACT, a); }

    private void company(ServerLevel sl) {
        int beat = tickCount + getId(), st = company.state(); boolean fights = st == com.monolith.f35b.army.Company.FIGHT;
        // marching, every third man keeps his eyes open for the others; in a fight all do
        if (beat % (fights ? 8 : 12) == 0 && (fights || unit % 3 == 0)) look(sl);
        if (beat % 10 == 0 && !special.isEmpty()) lookBig(sl);
        entityData.set(AIMING, enemy != null);
        if (fights || enemy != null || big != null) { act(0); fight(sl, beat); return; }
        boolean flag = unit == 1; take(unit < 2 ? ItemStack.EMPTY : gun); company.place(this, spot);
        double dx = spot[0] - getX(), dz = spot[2] - getZ(), d = Math.hypot(dx, dz); float yaw = (float) Math.toDegrees(Math.atan2(-spot[3], spot[4]));
        if (d > 22 || d > 6 && Math.abs(spot[1] - getY()) > 5) { setPos(spot[0], spot[1] + 0.1, spot[2]); getNavigation().stop(); return; }
        if (d > 2.6) { act(flag ? com.monolith.f35b.army.Company.COLOURS : 0); if (beat % 8 == 0 || getNavigation().isDone() && beat % 3 == 0) go(new Vec3(spot[0], spot[1], spot[2]), d > 7 ? 1.5 : 1.2); return; }      // behind: he runs
        getNavigation().stop(); boolean on = st == com.monolith.f35b.army.Company.MARCH; double v = on ? com.monolith.f35b.army.Company.PACE : 0, k = d < 0.12 && !on ? 0 : 0.22;
        double px = (on ? spot[3] * v : 0) + dx * k, pz = (on ? spot[4] * v : 0) + dz * k, l = Math.hypot(px, pz), most = on ? 0.2 : 0.14; if (l > most) { px *= most / l; pz *= most / l; }
        Vec3 m = getDeltaMovement(); setDeltaMovement(px, m.y, pz); setXRot(0);
        float turn = net.minecraft.util.Mth.wrapDegrees(yaw - getYRot()), step = Math.max(-14, Math.min(14, turn)); setYRot(getYRot() + step); setYBodyRot(getYRot());
        Player boss = unit == 0 && beat % 5 == 0 ? passes(sl) : saluted; saluted = unit == 0 ? boss : null;
        setYHeadRot(saluted == null ? getYRot() : getYRot() + Math.max(-70, Math.min(70, net.minecraft.util.Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(getX() - saluted.getX(), saluted.getZ() - getZ())) - getYRot()))));
        act(saluted != null ? com.monolith.f35b.army.Company.SALUTE : flag ? com.monolith.f35b.army.Company.COLOURS : unit == 0 ? com.monolith.f35b.army.Company.LEAD : on ? com.monolith.f35b.army.Company.RANK : com.monolith.f35b.army.Company.EASE);
    }
    private Player saluted;
    /** Somebody of his own side whom the officer passes. */
    private Player passes(ServerLevel sl) { for (Player p : sl.players()) if (!p.isSpectator() && p.distanceToSqr(this) < 81 && friend(p) && getLookAngle().dot(p.position().subtract(position()).normalize()) > -0.2) return p; return null; }

    /** Out of the ranks: behind something, and from there. */
    private void fight(ServerLevel sl, int beat) {
        if (big != null && !special.isEmpty() && launcher(sl)) return;
        take(gun); Entity e = enemy != null ? enemy : grudge;
        if (e != null && (cover == null || ++hid > 260) && beat % 6 == 0) { cover = cover(sl, e.position()); hid = random.nextInt(80); }
        if (cover != null) {
            Vec3 c = Vec3.atBottomCenterOf(cover); double d = position().distanceTo(c); if (d > 0.7) { if (beat % 10 == 0) go(c, 1.35); } else if (enemy != null && distanceTo(enemy) > 40 && beat % 90 == 0) cover = null;
        } else if (enemy != null && distanceTo(enemy) > 34) { if (beat % 10 == 0) go(enemy.position(), 1.2); }
        if (enemy == null && e != null && beat % 10 == 0) aim(middle(e));
        shoot(sl);
    }
    /** Within some steps: a place with something before it that hides him to the chest and lets him shoot over it. Where there is none, a step aside does. */
    private BlockPos cover(ServerLevel sl, Vec3 from) {
        BlockPos at = blockPosition(), best = null; double bs = -1e9; Vec3 to = from.subtract(position()); double a = Math.atan2(to.z, to.x);
        for (int i = 0; i < 26; i++) {
            BlockPos p = at.offset(random.nextInt(17) - 8, 0, random.nextInt(17) - 8); int dy = 3; for (; dy >= -3; dy--) if (Posts.stand(sl, p.above(dy))) break; if (dy < -3) continue; p = p.above(dy);
            BlockPos q = p.offset((int) Math.round(Math.cos(a)), 0, (int) Math.round(Math.sin(a))); double low = Posts.top(sl, q), high = Posts.top(sl, q.above()); double s = -0.45 * Math.sqrt(p.distSqr(at)) + random.nextDouble() * 2;
            if (low > 0.4 && high <= 0.2) s += 9; else if (low > 0.4) s += 2.5;                      // over a parapet; or behind a corner
            if (dy > 0) s += 0.6 * dy; for (SoldierEntity m : company.men()) if (m != this && m.cover != null && m.cover.distSqr(p) < 4) s -= 7;
            if (s > bs) { bs = s; best = p; }
        }
        return best;
    }

    /** Holds the post, and goes back to it when pushed away. The reserve hunts whoever has come inside. */
    private void garrison(ServerLevel sl, GarrisonEntity g) {
        int beat = tickCount + getId();
        if (beat % 8 == 0) look(sl);
        if (enemy != null) mind.sees(enemy);
        if (role == OFFICER && beat % 40 == 0) for (SoldierEntity o : sl.getEntitiesOfClass(SoldierEntity.class, getBoundingBox().inflate(22), this::friend)) o.led = sl.getGameTime() + 60;
        if (role == WARDEN && Warden.tick(this, sl, g)) return;
        if (beat % 10 == 0 && !special.isEmpty()) lookBig(sl);
        if (big != null && !special.isEmpty() && launcher(sl)) return;
        take(gun);
        entityData.set(AIMING, enemy != null);
        boolean away = role == WARDEN ? enemy != null : mind.step(sl, g, drill, beat);
        if (!away && post != null) {
            Vec3 p = Vec3.atBottomCenterOf(post);
            double d = position().distanceTo(p);
            boolean hunt = role == RESERVE && enemy != null && g != null && enemy.distanceToSqr(g) < (g.radius() + 10) * (g.radius() + 10);
            if (hunt) {
                if (distanceTo(enemy) > 7) { if (beat % 10 == 0) go(enemy.position(), 1.3); } else getNavigation().stop();
            } else if (d > 0.45) {
                if (beat % 12 == 0 && (enemy == null || d > 4)) go(p, d > 8 ? 1.3 : 1.0);
                if (d < 1.4 && getNavigation().isDone()) setDeltaMovement(getDeltaMovement().add((p.x - getX()) * 0.05, 0, (p.z - getZ()) * 0.05));
            }
        }
        if (!away && enemy == null && getNavigation().isDone()) scan();
        shoot(sl);
    }
    /** Looks over his sector, or to where he has last seen somebody. */
    void scan() {
        Vec3 m = mind.mind(); float to = m == null ? watch : (float) Math.toDegrees(Math.atan2(getX() - m.x, m.z - getZ())), yaw = to + (m == null ? 34 : 14) * (float) Math.sin((tickCount + getId() * 37) * (m == null ? 0.022 : 0.05));
        setYBodyRot(to); setYHeadRot(yaw); setYRot(to); setXRot(4);
    }

    void go(Vec3 to, double speed) { getNavigation().moveTo(to.x, to.y, to.z, speed); }
    private static Vec3 middle(Entity e) { return e.position().add(0, e.getBbHeight() * (e instanceof MonolithVehicle ? 0.45 : 0.62), 0); }
    private static boolean safe(Entity e) { return e instanceof Player p && (p.isCreative() || p.isSpectator()); }

    /** The nearest enemy on foot, or a drone low enough to shoot at. */
    private void look(ServerLevel sl) {
        double r = (role == SNIPER ? 90 : role == WARDEN ? 70 : 52) * drill.sight() * com.monolith.f35b.war.Npc.now.sight;
        if (sl.getGameTime() < dazed) { enemy = null; return; }
        if (grudge != null && (!grudge.isAlive() || grudge.distanceToSqr(this) > r * r || safe(grudge) || friend(grudge) || com.monolith.f35b.act.Stance.fools(this, grudge))) grudge = null;
        Vec3 eye = getEyePosition();
        if (grudge != null && Posts.sees(sl, this, eye, middle(grudge))) { if (enemy != grudge) mind.spotted(sl, grudge, drill); enemy = grudge; return; }
        List<Entity> near = new ArrayList<>(sl.getEntities(this, getBoundingBox().inflate(r, 40, r), e -> e.isAlive() && e.distanceToSqr(this) < r * r && !safe(e) && !com.monolith.f35b.act.Stance.fools(this, e)
                && !(e.getVehicle() instanceof MonolithVehicle) && (e instanceof LivingEntity || e instanceof DroneEntity d && d.flying() && role != JAMMER) && Sides.hostile(side, e) && (!(e instanceof DroneEntity) || e == enemy || e.distanceTo(this) < r * Hide.seen(e))));
        near.sort(Comparator.comparingDouble(e -> e.distanceToSqr(this)));
        Entity was = enemy;
        enemy = null;
        for (int i = 0; i < Math.min(7, near.size()) && enemy == null; i++) if (Posts.sees(sl, this, eye, middle(near.get(i)))) enemy = near.get(i);
        if (enemy == null && was != null && was.isAlive() && !com.monolith.f35b.act.Stance.fools(this, was) && ++lost < 3) enemy = was; else lost = 0;
        if (enemy != null && enemy != was) mind.spotted(sl, enemy, drill);
    }

    /** Vehicles, aircraft and drones, depending on what is carried. */
    private void lookBig(ServerLevel sl) {
        double r = role == AIR_DEFENCE ? 190 : 150;
        Vec3 eye = getEyePosition();
        Entity best = null; double bd = r * r;
        for (Entity e : sl.getEntities(this, getBoundingBox().inflate(r), e -> e.isAlive() && (e instanceof MonolithVehicle) && Sides.hostile(side, e))) {
            boolean fits = role == TANK_HUNTER ? Sides.armour(e) && e.distanceToSqr(this) > 100 : role == AIR_DEFENCE ? Sides.air(e) : e instanceof DroneEntity d && d.flying() && !d.dud;
            double d = e.distanceToSqr(this);
            if (fits && d < bd && (e == big || d < r * r * Hide.seen(e) * Hide.seen(e)) && Posts.sees(sl, this, eye, middle(e))) { best = e; bd = d; }
        }
        if (best != big) locked = 0;
        big = best;
    }

    /** @return true while the big weapon is in use */
    private boolean launcher(ServerLevel sl) {
        if (!big.isAlive() || role != JAMMER && cooldown > 0) return false;
        take(special);
        entityData.set(AIMING, true);
        getNavigation().stop();
        Vec3 at = middle(big), eye = getEyePosition();
        aim(at);
        Vec3 d = at.subtract(eye).normalize();
        if (role == JAMMER) {
            EwItem.beam(sl, this, eye, d);
            if (tickCount % 10 == 0) sl.playSound(null, getX(), getY(), getZ(), MonolithF35B.SND_EW, SoundSource.NEUTRAL, 0.5f, 1f);
            return true;
        }
        if (locked % 8 == 1) com.monolith.f35b.item.LauncherItem.warn(sl, this, big, role == AIR_DEFENCE, locked > (role == TANK_HUNTER ? 36 : 24) ? 2 : 1);
        if (++locked % 8 == 0) sl.playSound(null, big.getX(), big.getY(), big.getZ(), MonolithF35B.SND_LOCK, SoundSource.HOSTILE, 1f, 0.8f + locked * 0.006f);   // the crew hears it coming
        if (locked < (role == TANK_HUNTER ? 50 : 34)) return true;
        locked = 0;
        cooldown = role == TANK_HUNTER ? 220 : 170;
        Posts.smash(sl, this, eye, at);
        V3 from = new V3(eye.x + d.x, eye.y + d.y, eye.z + d.z), dir = new V3(d.x, d.y, d.z);
        if (role == TANK_HUNTER) ShellEntity.javelin(sl, this, from, dir, big, at); else ShellEntity.sam(sl, this, this, from, dir.add(new V3(0, 0.08, 0)), big);
        sl.playSound(null, getX(), getY(), getZ(), MonolithF35B.SND_ATGM, SoundSource.NEUTRAL, 1f, role == TANK_HUNTER ? 0.9f : 1.15f);
        return true;
    }

    private float aim(Vec3 at) {
        double dx = at.x - getX(), dz = at.z - getZ();
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        turn(yaw);
        setXRot((float) -Math.toDegrees(Math.atan2(at.y - getEyeY(), Math.hypot(dx, dz))));
        return yaw;
    }

    private void shoot(ServerLevel sl) {
        if (sl.getGameTime() < dazed) { burst = 0; return; }
        if (pause > 0) pause--;
        if (reload > 0) { if (--reload == 0 && arsenal) GunBridge.fill(gun, ROUNDS[calibre()]); return; }
        if (enemy == null || !enemy.isAlive()) { burst = 0; return; }
        Vec3 eye = getEyePosition(), at = middle(enemy), v = enemy.getDeltaMovement();
        double dist = at.distanceTo(eye);
        at = at.add(v.scale(dist / 12));
        float yaw = aim(at);
        if (pause > 0) return;
        boolean real = arsenal;
        if (getMainHandItem() != gun) take(gun);
        if (burst == 0) {
            if (blocked(sl, eye, at)) { pause = 8; return; }                 // a friend is in the way
            Posts.smash(sl, this, eye, at);
            burst = role == SNIPER ? 1 : heavy() ? 14 + random.nextInt(12) : role == MG ? 8 + random.nextInt(8) : 3 + random.nextInt(3);
        }
        double e = (role == SNIPER ? 0.004 : role == MG || role == HEAVY ? 0.018 : 0.012) * drill.spread() / com.monolith.f35b.war.Npc.now.aim * (led(sl) && role != OFFICER ? 0.82 : 1) * (crouch() > 0.4f ? 0.85 : 1);
        if (real) {
            float p = getXRot() + (float) Math.toDegrees(random.nextGaussian() * e), y = yaw + (float) Math.toDegrees(random.nextGaussian() * e);
            String r = GunBridge.shoot(this, p, y);
            if (r == null) { arsenal = false; take(gun = new ItemStack(MonolithF35B.CARBINE)); return; }
            if (r.equals("NO_AMMO")) { reload = calibre() == 1 ? 90 : 50; burst = 0; return; }
            if (!r.equals("SUCCESS")) return;
        } else {
            if (tickCount % 2 != 0) return;
            double a = Math.toRadians(yaw), fx = -Math.sin(a), fz = Math.cos(a);
            V3 from = new V3(getX() + fx * 0.85 - fz * 0.075, getY() + 1.475, getZ() + fz * 0.85 + fx * 0.075);
            V3 d = new V3(at.x - from.x, at.y - from.y, at.z - from.z);
            e *= d.len();
            ShellEntity.launch(sl, this, from, d.add(new V3(random.nextGaussian() * e, random.nextGaussian() * e, random.nextGaussian() * e)), ShellEntity.MG, V3.ZERO);
            sl.playSound(null, from.x, from.y, from.z, MonolithF35B.SND_RIFLE, SoundSource.NEUTRAL, 0.7f, 0.95f + random.nextFloat() * 0.1f);
        }
        if (--burst == 0) pause = (int) ((role == SNIPER ? 34 : calibre() == 1 ? 10 + random.nextInt(10) : 14 + random.nextInt(16)) * (0.55 + 0.45 * drill.spread()));
    }

    private boolean blocked(ServerLevel sl, Vec3 a, Vec3 b) {
        for (Entity e : sl.getEntities(this, new AABB(a, b).inflate(0.5), this::friend))
            if (e != enemy && e.getVehicle() == null && !(e instanceof GarrisonEntity) && e.getBoundingBox().inflate(0.12).clip(a, b).isPresent()) return true;
        return false;
    }

    // =================================================================== friends
    public boolean friend(Entity e) {
        if (e == null) return false;
        if (home != null && (home.equals(e.getUUID()) || e instanceof SoldierEntity s && home.equals(s.home) || e.getVehicle() != null && home.equals(e.getVehicle().getUUID()))) return true;
        return side != null && side.equals(Sides.of(e));
    }

    /** Somebody of the garrison is under fire. */
    void alarm(LivingEntity by) { if (!friend(by) && !safe(by)) grudge = by; }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        Entity by = source.getEntity();
        if (friend(by) || onRamp() || role == WARDEN && Warden.shielded(this, level)) return false;
        mind.hurt();
        if (by instanceof LivingEntity le && le != this) {
            alarm(le);
            for (SoldierEntity s : level.getEntitiesOfClass(SoldierEntity.class, getBoundingBox().inflate(24), this::friend)) s.alarm(le);
        }
        float was = getHealth(); boolean hit = super.hurtServer(level, source, amount); if (hit) struck(source, was - getHealth()); if (hit && role == WARDEN) Warden.hurt(this, by, amount); if (hit) com.monolith.f35b.war.Prison.hurt(this, by); return hit;
    }
    @Override public void die(DamageSource source) { super.die(source); if (role == WARDEN && level() instanceof ServerLevel l) Warden.fell(this, l); }
    @Override public void remove(RemovalReason r) { if (role == WARDEN && !level().isClientSide()) Warden.gone(this); super.remove(r); }
    /** A raider's pockets are worth looking into, if the owner of the server wants it so; those of a friend are not. */
    @Override protected boolean shouldDropLoot(ServerLevel l) { return yield == 0 && Sides.ENEMY.equals(side) && com.monolith.f35b.war.Npc.now.loot; }
    @Override
    protected void dropCustomDeathLoot(ServerLevel l, DamageSource source, boolean byPlayer) {
        super.dropCustomDeathLoot(l, source, byPlayer); if (!byPlayer || !shouldDropLoot(l)) return;
        if (role == HEAVY) { spawnAtLocation(l, new ItemStack(com.monolith.f35b.ammo.Rounds.get("b127").item(), 1 + random.nextInt(2))); if (random.nextInt(3) == 0) spawnAtLocation(l, new ItemStack(com.monolith.f35b.suit.Exos.CELL)); }
        else if (role == MEDIC && random.nextInt(2) == 0) spawnAtLocation(l, new ItemStack(com.monolith.f35b.life.Med.of("medkit")));
        else if (role == TANK_HUNTER && random.nextInt(3) == 0) spawnAtLocation(l, new ItemStack(MonolithF35B.JAVELIN_MISSILE)); else if (role == AIR_DEFENCE && random.nextInt(3) == 0) spawnAtLocation(l, new ItemStack(MonolithF35B.IGLA_MISSILE));
    }

    /** What the crew of a tank should fire at: the worst threat it can see. One that is painted like the country must come closer; one they have found already they do not lose again. */
    Entity prey(ServerLevel sl, Entity vehicle, Vec3 eye, Entity had) {
        Entity best = null; double bd = 1e9;
        for (Entity e : sl.getEntities(vehicle, vehicle.getBoundingBox().inflate(130, 60, 130), e -> e.isAlive() && e != this && !safe(e) && !com.monolith.f35b.act.Stance.fools(vehicle, e) && Sides.hostile(side, e)
                && (e instanceof MonolithVehicle || e instanceof LivingEntity && !(e.getVehicle() instanceof MonolithVehicle)))) {
            double d = e.distanceTo(vehicle) * (Sides.armour(e) ? 0.35 : 1);
            if (d < bd && d > 4 && (e == had || !(e instanceof MonolithVehicle) || e.distanceTo(vehicle) < 130 * Hide.seen(e)) && Posts.sees(sl, vehicle, eye, middle(e))) { bd = d; best = e; }
        }
        return best;
    }
}
