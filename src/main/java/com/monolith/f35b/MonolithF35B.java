package com.monolith.f35b;

import com.monolith.f35b.entity.F35BEntity;
import com.monolith.f35b.entity.Su57Entity;
import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.entity.Su47Entity;
import com.monolith.f35b.entity.A10Entity;
import com.monolith.f35b.entity.B2Entity;
import com.monolith.f35b.entity.BradleyEntity;
import com.monolith.f35b.entity.GarrisonEntity;
import com.monolith.f35b.entity.HeliEntity;
import com.monolith.f35b.entity.SoldierEntity;
import com.monolith.f35b.entity.DroneEntity;
import com.monolith.f35b.entity.MissileEntity;
import com.monolith.f35b.entity.Operators;
import com.monolith.f35b.entity.RampEntity;
import com.monolith.f35b.entity.PickupEntity;
import com.monolith.f35b.entity.RigEntity;
import com.monolith.f35b.entity.CenturionEntity;
import com.monolith.f35b.entity.RaskolEntity;
import com.monolith.f35b.entity.DestroyerEntity;
import com.monolith.f35b.entity.Jam;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.entity.Strikes;
import com.monolith.f35b.entity.TankEntity;
import com.monolith.f35b.entity.TruckEntity;
import com.monolith.f35b.item.AircraftItem;
import com.monolith.f35b.item.EwItem;
import com.monolith.f35b.item.GarrisonItem;
import com.monolith.f35b.item.HeliItem;
import com.monolith.f35b.item.LauncherItem;
import com.monolith.f35b.item.DroneItem;
import com.monolith.f35b.item.PickupItem;
import com.monolith.f35b.item.RigItem;
import com.monolith.f35b.item.TankItem;
import com.monolith.f35b.item.TruckItem;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.physics.DroneModel;
import com.monolith.f35b.physics.Convoy;
import com.monolith.f35b.physics.Pickup;
import com.monolith.f35b.physics.Rig;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;

public class MonolithF35B implements ModInitializer {
    public static final String MODID = "monolith_f35b";

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }

    // ------------------------------------------------------------------ entity
    public static final ResourceKey<EntityType<?>> F35B_KEY =
            ResourceKey.create(Registries.ENTITY_TYPE, id("f35b"));

    public static final EntityType<F35BEntity> F35B = Registry.register(
            BuiltInRegistries.ENTITY_TYPE, F35B_KEY,
            EntityType.Builder.<F35BEntity>of(F35BEntity::new, MobCategory.MISC)
                    .sized(11.0f, 4.6f)
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .build(F35B_KEY));

    // -------------------------------------------------------------------- item
    public static final ResourceKey<Item> F35B_ITEM_KEY =
            ResourceKey.create(Registries.ITEM, id("f35b"));

    public static final Item F35B_ITEM = Registry.register(
            BuiltInRegistries.ITEM, F35B_ITEM_KEY,
            new AircraftItem(new Item.Properties().stacksTo(1).setId(F35B_ITEM_KEY), () -> F35B));

    // -------------------------------------------------------------------- Su-57
    public static final ResourceKey<EntityType<?>> SU57_KEY =
            ResourceKey.create(Registries.ENTITY_TYPE, id("su57"));

    public static final EntityType<Su57Entity> SU57 = Registry.register(
            BuiltInRegistries.ENTITY_TYPE, SU57_KEY,
            EntityType.Builder.<Su57Entity>of(Su57Entity::new, MobCategory.MISC)
                    .sized(15.0f, 5.0f)
                    .clientTrackingRange(16)
                    .updateInterval(1)
                    .build(SU57_KEY));

    public static final ResourceKey<Item> SU57_ITEM_KEY =
            ResourceKey.create(Registries.ITEM, id("su57"));

    public static final Item SU57_ITEM = Registry.register(
            BuiltInRegistries.ITEM, SU57_ITEM_KEY,
            new AircraftItem(new Item.Properties().stacksTo(1).setId(SU57_ITEM_KEY), () -> SU57));

    // ---------------------------------------------------- Su-47, A-10C, B-2A
    private static <T extends AircraftEntity> EntityType<T> jet(String name, EntityType.EntityFactory<T> make, float w, float h) {
        ResourceKey<EntityType<?>> k = ResourceKey.create(Registries.ENTITY_TYPE, id(name));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, k, EntityType.Builder.<T>of(make, MobCategory.MISC).sized(w, h).clientTrackingRange(20).updateInterval(1).build(k));
    }
    private static Item jetItem(String name, java.util.function.Supplier<EntityType<? extends AircraftEntity>> type) {
        ResourceKey<Item> k = ResourceKey.create(Registries.ITEM, id(name));
        return Registry.register(BuiltInRegistries.ITEM, k, new AircraftItem(new Item.Properties().stacksTo(1).setId(k), type));
    }
    public static final EntityType<Su47Entity> SU47 = jet("su47", Su47Entity::new, 15f, 5f);
    public static final EntityType<A10Entity> A10 = jet("a10", A10Entity::new, 15f, 4.4f);
    public static final EntityType<B2Entity> B2 = jet("b2", B2Entity::new, 18f, 5f);
    public static final Item SU47_ITEM = jetItem("su47", () -> SU47), A10_ITEM = jetItem("a10", () -> A10), B2_ITEM = jetItem("b2", () -> B2);

    /** The bonus squadron by name, see {@link com.monolith.f35b.entity.JetKind}. */
    public static final java.util.Map<String, EntityType<com.monolith.f35b.entity.JetEntity>> JETS = new java.util.LinkedHashMap<>();
    public static final java.util.Map<String, Item> JET_ITEMS = new java.util.LinkedHashMap<>();
    static {
        for (var k : com.monolith.f35b.entity.JetKind.ALL.values()) {
            JETS.put(k.id, jet(k.id, com.monolith.f35b.entity.JetEntity::new, k.width, k.height));
            JET_ITEMS.put(k.id, jetItem(k.id, () -> JETS.get(k.id)));
        }
    }

    // -------------------------------------------------------------------- T-90M
    public static final ResourceKey<EntityType<?>> T90M_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("t90m"));
    public static final EntityType<TankEntity> T90M = Registry.register(BuiltInRegistries.ENTITY_TYPE, T90M_KEY,
            EntityType.Builder.<TankEntity>of(TankEntity::new, MobCategory.MISC)
                    .sized(5.2f, 2.35f).clientTrackingRange(16).updateInterval(1).build(T90M_KEY));
    public static final ResourceKey<Item> T90M_ITEM_KEY = ResourceKey.create(Registries.ITEM, id("t90m"));
    public static final Item T90M_ITEM = Registry.register(BuiltInRegistries.ITEM, T90M_ITEM_KEY,
            new TankItem(new Item.Properties().stacksTo(1).setId(T90M_ITEM_KEY), () -> T90M));

    // ------------------------------------------------------------------ Raskol
    public static final ResourceKey<EntityType<?>> RASKOL_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("raskol"));
    public static final EntityType<RaskolEntity> RASKOL = Registry.register(BuiltInRegistries.ENTITY_TYPE, RASKOL_KEY,
            EntityType.Builder.<RaskolEntity>of(RaskolEntity::new, MobCategory.MISC)
                    .sized(5.2f, 2.6f).clientTrackingRange(16).updateInterval(1).build(RASKOL_KEY));
    public static final ResourceKey<Item> RASKOL_ITEM_KEY = ResourceKey.create(Registries.ITEM, id("raskol"));
    public static final Item RASKOL_ITEM = Registry.register(BuiltInRegistries.ITEM, RASKOL_ITEM_KEY,
            new TankItem(new Item.Properties().stacksTo(1).setId(RASKOL_ITEM_KEY), () -> RASKOL));

    // -------------------------------------------------------------- Centurion-M
    public static final ResourceKey<EntityType<?>> CENTURION_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("centurion"));
    public static final EntityType<CenturionEntity> CENTURION = Registry.register(BuiltInRegistries.ENTITY_TYPE, CENTURION_KEY,
            EntityType.Builder.<CenturionEntity>of(CenturionEntity::new, MobCategory.MISC)
                    .sized(5.2f, 3.1f).clientTrackingRange(16).updateInterval(1).build(CENTURION_KEY));
    public static final ResourceKey<Item> CENTURION_ITEM_KEY = ResourceKey.create(Registries.ITEM, id("centurion"));
    public static final Item CENTURION_ITEM = Registry.register(BuiltInRegistries.ITEM, CENTURION_ITEM_KEY,
            new TankItem(new Item.Properties().stacksTo(1).setId(CENTURION_ITEM_KEY), () -> CENTURION));

    // ------------------------------------------------------------- M2A3 Bradley
    public static final ResourceKey<EntityType<?>> M2A3_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("m2a3"));
    public static final EntityType<BradleyEntity> M2A3 = Registry.register(BuiltInRegistries.ENTITY_TYPE, M2A3_KEY,
            EntityType.Builder.<BradleyEntity>of(BradleyEntity::new, MobCategory.MISC)
                    .sized(5.2f, 3.05f).clientTrackingRange(16).updateInterval(1).build(M2A3_KEY));
    public static final ResourceKey<Item> M2A3_ITEM_KEY = ResourceKey.create(Registries.ITEM, id("m2a3"));
    public static final Item M2A3_ITEM = Registry.register(BuiltInRegistries.ITEM, M2A3_ITEM_KEY,
            new TankItem(new Item.Properties().stacksTo(1).setId(M2A3_ITEM_KEY), () -> M2A3));
    public static final ResourceKey<EntityType<?>> SOLDIER_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("soldier"));
    public static final EntityType<SoldierEntity> SOLDIER = Registry.register(BuiltInRegistries.ENTITY_TYPE, SOLDIER_KEY,
            EntityType.Builder.<SoldierEntity>of(SoldierEntity::new, MobCategory.MISC)
                    .sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(10).build(SOLDIER_KEY));

    /** The warlord: a soldier in the making of his model, and nobody's soldier. */
    public static final ResourceKey<EntityType<?>> WARLORD_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("warlord"));
    public static final EntityType<com.monolith.f35b.entity.WarlordEntity> WARLORD = Registry.register(BuiltInRegistries.ENTITY_TYPE, WARLORD_KEY,
            EntityType.Builder.<com.monolith.f35b.entity.WarlordEntity>of(com.monolith.f35b.entity.WarlordEntity::new, MobCategory.MISC).sized(0.6f, 1.8f).eyeHeight(1.62f).fireImmune().clientTrackingRange(10).build(WARLORD_KEY));

    public static final ResourceKey<EntityType<?>> KA52_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("ka52"));
    public static final EntityType<HeliEntity> KA52 = Registry.register(BuiltInRegistries.ENTITY_TYPE, KA52_KEY,
            EntityType.Builder.<HeliEntity>of((t, l) -> new HeliEntity(t, l, com.monolith.f35b.physics.HeliModel.KA52), MobCategory.MISC)
                    .sized(7.2f, 3.2f).clientTrackingRange(16).updateInterval(1).build(KA52_KEY));
    public static final ResourceKey<Item> KA52_ITEM_KEY = ResourceKey.create(Registries.ITEM, id("ka52"));
    public static final Item KA52_ITEM = Registry.register(BuiltInRegistries.ITEM, KA52_ITEM_KEY,
            new HeliItem(new Item.Properties().stacksTo(1).setId(KA52_ITEM_KEY), () -> KA52));

    // ------------------------------------------------------------ Mi-24VP, AH-64D Longbow, RAH-66 Comanche
    public static final EntityType<HeliEntity> MI24 = heli(com.monolith.f35b.physics.HeliModel.MI24, 7.2f, 3.4f), AH64 = heli(com.monolith.f35b.physics.HeliModel.AH64, 6.4f, 3.2f), RAH66 = heli(com.monolith.f35b.physics.HeliModel.RAH66, 6f, 2.9f);
    public static final Item MI24_ITEM = heliItem("mi24", () -> MI24), AH64_ITEM = heliItem("ah64", () -> AH64), RAH66_ITEM = heliItem("rah66", () -> RAH66);
    /** Tiger, Grom-50, Mi-26. */
    public static final java.util.Map<String, EntityType<HeliEntity>> HELIS = new java.util.LinkedHashMap<>();
    public static final java.util.Map<String, Item> HELI_ITEMS = new java.util.LinkedHashMap<>();
    static {
        for (var k : com.monolith.f35b.physics.HeliModel.BONUS) {
            HELIS.put(k.id, heli(k, k.ramp > 0 ? 9f : 6.6f, k.ramp > 0 ? 6f : 3.2f));
            HELI_ITEMS.put(k.id, heliItem(k.id, () -> HELIS.get(k.id)));
        }
    }

    private static EntityType<HeliEntity> heli(com.monolith.f35b.physics.HeliModel.Spec k, float width, float height) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id(k.id));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<HeliEntity>of((t, l) -> new HeliEntity(t, l, k), MobCategory.MISC)
                .sized(width, height).clientTrackingRange(16).updateInterval(1).build(key));
    }
    private static Item heliItem(String name, java.util.function.Supplier<EntityType<HeliEntity>> type) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
        return Registry.register(BuiltInRegistries.ITEM, key, new HeliItem(new Item.Properties().stacksTo(1).setId(key), type));
    }

    public static final ResourceKey<EntityType<?>> HIMARS_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("himars"));
    public static final EntityType<TruckEntity> HIMARS = Registry.register(BuiltInRegistries.ENTITY_TYPE, HIMARS_KEY,
            EntityType.Builder.<TruckEntity>of(TruckEntity::new, MobCategory.MISC)
                    .sized(5.4f, 3.05f).clientTrackingRange(16).updateInterval(1).build(HIMARS_KEY));
    public static final ResourceKey<Item> HIMARS_ITEM_KEY = ResourceKey.create(Registries.ITEM, id("himars"));
    public static final Item HIMARS_ITEM = Registry.register(BuiltInRegistries.ITEM, HIMARS_ITEM_KEY,
            new TruckItem(new Item.Properties().stacksTo(1).setId(HIMARS_ITEM_KEY)));

    // ------------------------------------------------------------ the ekranoplan
    public static final EntityType<com.monolith.f35b.entity.LunEntity> LUN;
    public static final Item LUN_ITEM;
    static {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id("lun"));
        LUN = Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<com.monolith.f35b.entity.LunEntity>of(com.monolith.f35b.entity.LunEntity::new, MobCategory.MISC)
                .sized(6f, 8.4f).clientTrackingRange(20).updateInterval(1).build(key));
        ResourceKey<Item> item = ResourceKey.create(Registries.ITEM, id("lun"));
        LUN_ITEM = Registry.register(BuiltInRegistries.ITEM, item, new com.monolith.f35b.item.LunItem(new Item.Properties().stacksTo(1).setId(item)));
    }

    /** Karakurt, Varshavyanka, Zubr, Raptor, jet ski. */
    public static final java.util.Map<String, EntityType<com.monolith.f35b.entity.ShipEntity>> SHIPS = new java.util.LinkedHashMap<>();
    public static final java.util.Map<String, Item> SHIP_ITEMS = new java.util.LinkedHashMap<>();
    static {
        for (var k : com.monolith.f35b.physics.Ship.ALL) {
            ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id(k.id));
            SHIPS.put(k.id, Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<com.monolith.f35b.entity.ShipEntity>of(com.monolith.f35b.entity.ShipEntity::new, MobCategory.MISC)
                    .sized((float) Math.min(9, Math.max(1.4, 2 * k.half)), (float) Math.min(6, k.freeboard + 1)).clientTrackingRange(k.lever ? 24 : 16).updateInterval(1).build(key)));
            ResourceKey<Item> item = ResourceKey.create(Registries.ITEM, id(k.id));
            SHIP_ITEMS.put(k.id, Registry.register(BuiltInRegistries.ITEM, item, new com.monolith.f35b.item.ShipItem(new Item.Properties().stacksTo(1).setId(item), k)));
        }
    }

    // ------------------------------------------------ Topol with the Oreshnik, Pantsir-S1, TOS-1A
    public static final EntityType<RigEntity> TOPOL = rig(Rig.TOPOL), PANTSIR = rig(Rig.PANTSIR), TOS = rig(Rig.TOS);
    public static final Item TOPOL_ITEM = rigItem("topol", () -> TOPOL), PANTSIR_ITEM = rigItem("pantsir", () -> PANTSIR), TOS_ITEM = rigItem("tos", () -> TOS);

    // --------------------------------------------------------------- Prigovor
    public static final ResourceKey<EntityType<?>> PRIGOVOR_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("prigovor"));
    public static final EntityType<com.monolith.f35b.entity.PrigovorEntity> PRIGOVOR = Registry.register(BuiltInRegistries.ENTITY_TYPE, PRIGOVOR_KEY,
            EntityType.Builder.<com.monolith.f35b.entity.PrigovorEntity>of(com.monolith.f35b.entity.PrigovorEntity::new, MobCategory.MISC)
                    .sized(5.2f, 2.7f).clientTrackingRange(16).updateInterval(1).build(PRIGOVOR_KEY));
    public static final ResourceKey<Item> PRIGOVOR_ITEM_KEY = ResourceKey.create(Registries.ITEM, id("prigovor"));
    public static final Item PRIGOVOR_ITEM = Registry.register(BuiltInRegistries.ITEM, PRIGOVOR_ITEM_KEY,
            new TankItem(new Item.Properties().stacksTo(1).setId(PRIGOVOR_ITEM_KEY), () -> PRIGOVOR));

    // ------------------------------------------- S-400, Gepard, Iron Dome; Jagdtiger, FV4005, Sprut-SDM1
    public static final EntityType<RigEntity> S400 = rig(Rig.S400), GEPARD = rig(Rig.GEPARD), DOME = rig(Rig.DOME), KRASUKHA = rig(Rig.KRASUKHA), FUCHS = rig(Rig.FUCHS);
    public static final Item S400_ITEM = rigItem("s400", () -> S400), GEPARD_ITEM = rigItem("gepard", () -> GEPARD), DOME_ITEM = rigItem("dome", () -> DOME),
            KRASUKHA_ITEM = rigItem("krasukha", () -> KRASUKHA), FUCHS_ITEM = rigItem("fuchs", () -> FUCHS);
    /** Smerch, Patriot, the Bloody Oath. */
    public static final java.util.Map<String, EntityType<RigEntity>> RIGS = new java.util.LinkedHashMap<>();
    public static final java.util.Map<String, Item> RIG_ITEMS = new java.util.LinkedHashMap<>();
    static { for (Rig.Spec k : Rig.BONUS) { RIGS.put(k.id, rig(k)); RIG_ITEMS.put(k.id, rigItem(k.id, () -> RIGS.get(k.id))); } }
    public static final ResourceKey<EntityType<?>> CAR_LIFT_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("car_lift"));
    public static final EntityType<com.monolith.f35b.entity.LiftEntity> CAR_LIFT = Registry.register(BuiltInRegistries.ENTITY_TYPE, CAR_LIFT_KEY,
            EntityType.Builder.<com.monolith.f35b.entity.LiftEntity>of(com.monolith.f35b.entity.LiftEntity::new, MobCategory.MISC).sized(4.6f, 3f).fireImmune().clientTrackingRange(8).updateInterval(1).build(CAR_LIFT_KEY));
    public static final ResourceKey<EntityType<?>> BUKOVEL_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("bukovel"));
    public static final EntityType<com.monolith.f35b.entity.BukovelEntity> BUKOVEL = Registry.register(BuiltInRegistries.ENTITY_TYPE, BUKOVEL_KEY,
            EntityType.Builder.<com.monolith.f35b.entity.BukovelEntity>of(com.monolith.f35b.entity.BukovelEntity::new, MobCategory.MISC).sized(0.7f, 2.3f).clientTrackingRange(12).updateInterval(20).build(BUKOVEL_KEY));
    public static final EntityType<DestroyerEntity> JAGDTIGER = destroyer("jagdtiger", 2.95f), FV4005 = destroyer("fv4005", 3.6f), SPRUT = destroyer("sprut", 2.5f);
    public static final Item JAGDTIGER_ITEM = destroyerItem("jagdtiger", () -> JAGDTIGER), FV4005_ITEM = destroyerItem("fv4005", () -> FV4005), SPRUT_ITEM = destroyerItem("sprut", () -> SPRUT);

    /** The tanks of the nations, by name. */
    public static final java.util.Map<String, EntityType<com.monolith.f35b.entity.FleetTank>> FLEET = new java.util.LinkedHashMap<>();
    public static final java.util.Map<String, Item> FLEET_ITEMS = new java.util.LinkedHashMap<>();
    static {
        for (var k : com.monolith.f35b.physics.Fleet.ALL) {
            if (k.ifv) continue;
            ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id(k.id));
            FLEET.put(k.id, Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<com.monolith.f35b.entity.FleetTank>of(com.monolith.f35b.entity.FleetTank::new, MobCategory.MISC)
                    .sized(5.2f, (float) (k.spec.top + k.spec.cg)).clientTrackingRange(16).updateInterval(1).build(key)));
            FLEET_ITEMS.put(k.id, destroyerItem(k.id, () -> FLEET.get(k.id)));
        }
    }

    /** Terminator and BTR-4: an automatic gun and missiles. */
    public static final java.util.Map<String, EntityType<com.monolith.f35b.entity.IfvEntity>> IFVS = new java.util.LinkedHashMap<>();
    public static final java.util.Map<String, Item> IFV_ITEMS = new java.util.LinkedHashMap<>();
    static {
        for (var k : com.monolith.f35b.entity.IfvEntity.ALL.values()) {
            ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id(k.id()));
            IFVS.put(k.id(), Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<com.monolith.f35b.entity.IfvEntity>of(com.monolith.f35b.entity.IfvEntity::new, MobCategory.MISC)
                    .sized(5.2f, 3f).clientTrackingRange(16).updateInterval(1).build(key)));
            IFV_ITEMS.put(k.id(), destroyerItem(k.id(), () -> IFVS.get(k.id())));
        }
    }

    private static EntityType<DestroyerEntity> destroyer(String name, float height) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id(name));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<DestroyerEntity>of(DestroyerEntity::new, MobCategory.MISC)
                .sized(5.2f, height).clientTrackingRange(16).updateInterval(1).build(key));
    }
    private static Item destroyerItem(String name, java.util.function.Supplier<EntityType<? extends com.monolith.f35b.entity.TankEntity>> type) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
        return Registry.register(BuiltInRegistries.ITEM, key, new TankItem(new Item.Properties().stacksTo(1).setId(key), type));
    }

    private static EntityType<RigEntity> rig(Rig.Spec k) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id(k.id));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<RigEntity>of((t, l) -> new RigEntity(t, l, k), MobCategory.MISC)
                .sized(6f, (float) k.top).clientTrackingRange(16).updateInterval(1).build(key));
    }
    private static Item rigItem(String name, java.util.function.Supplier<EntityType<RigEntity>> type) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
        return Registry.register(BuiltInRegistries.ITEM, key, new RigItem(new Item.Properties().stacksTo(1).setId(key), type));
    }

    // ------------------------------------------------------------- pickups: V9, Shakal, Shershen
    public static final EntityType<PickupEntity> V9 = pickup(Pickup.V9), SHAKAL = pickup(Pickup.SHAKAL), SHERSHEN = pickup(Pickup.SHERSHEN), ANGEL = pickup(Pickup.ANGEL_M);
    public static final Item V9_ITEM = pickupItem("v9", () -> V9), SHAKAL_ITEM = pickupItem("shakal", () -> SHAKAL), SHERSHEN_ITEM = pickupItem("shershen", () -> SHERSHEN), ANGEL_ITEM = pickupItem("angel", () -> ANGEL);

    /** Army transport, fifteen kinds; see {@link Convoy}. */
    public static final java.util.List<EntityType<PickupEntity>> CONVOY = java.util.Arrays.stream(Convoy.ALL).map(MonolithF35B::pickup).toList();
    public static final java.util.List<Item> CONVOY_ITEMS = java.util.stream.IntStream.range(0, Convoy.ALL.length).mapToObj(i -> pickupItem(Convoy.ALL[i].id, () -> CONVOY.get(i))).toList();

    private static EntityType<PickupEntity> pickup(Pickup.Spec k) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id(k.id));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<PickupEntity>of((t, l) -> new PickupEntity(t, l, k), MobCategory.MISC)
                .sized((float) (2 * PickupEntity.radius(k)), (float) k.roof).clientTrackingRange(16).updateInterval(1).build(key));
    }
    private static Item pickupItem(String name, java.util.function.Supplier<EntityType<PickupEntity>> type) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
        return Registry.register(BuiltInRegistries.ITEM, key, new PickupItem(new Item.Properties().stacksTo(1).setId(key), type));
    }

    // ------------------------------------------------------------------ drones
    /** Every kind with its item, in the order of the creative menu. */
    public static final java.util.Map<String, EntityType<DroneEntity>> DRONES = new java.util.LinkedHashMap<>();
    private static final java.util.Map<String, Item> DRONE_ITEMS = new java.util.LinkedHashMap<>();
    public static final EntityType<DroneEntity> LIUTYI = drone(DroneModel.LIUTYI), KOSA = drone(DroneModel.KOSA), LIS = drone(DroneModel.LIS), TU141 = drone(DroneModel.TU141);
    public static final EntityType<DroneEntity> ORLAN = drone(DroneModel.ORLAN), QUAD = drone(DroneModel.QUAD), AGRO = drone(DroneModel.AGRO);
    public static final Item LIUTYI_ITEM = droneItem("liutyi", () -> LIUTYI), KOSA_ITEM = droneItem("kosa", () -> KOSA), LIS_ITEM = droneItem("lis", () -> LIS), TU141_ITEM = droneItem("tu141", () -> TU141);
    public static final Item ORLAN_ITEM = droneItem("orlan", () -> ORLAN), QUAD_ITEM = droneItem("quad", () -> QUAD), AGRO_ITEM = droneItem("agro", () -> AGRO);

    // Palianytsia, Bober; LUCAS, Switchblade 600, MQ-9; TB2; Harop; Geran-2 to -5, Filin, Lancet-3
    static { for (DroneModel.Spec k : new DroneModel.Spec[]{DroneModel.PALIANYTSIA, DroneModel.BOBER, DroneModel.LUCAS, DroneModel.SWITCHBLADE, DroneModel.MQ9, DroneModel.TB2, DroneModel.HAROP, DroneModel.GERAN2, DroneModel.GERAN3, DroneModel.GERAN4, DroneModel.GERAN5, DroneModel.FILIN, DroneModel.LANCET}) { EntityType<DroneEntity> t = drone(k); droneItem(k.id(), () -> t); } }

    public static final ResourceKey<EntityType<?>> TERMINAL_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("terminal"));
    public static final EntityType<com.monolith.f35b.entity.TerminalEntity> TERMINAL = Registry.register(BuiltInRegistries.ENTITY_TYPE, TERMINAL_KEY,
            EntityType.Builder.<com.monolith.f35b.entity.TerminalEntity>of(com.monolith.f35b.entity.TerminalEntity::new, MobCategory.MISC).sized(0.95f, 1.4f).clientTrackingRange(10).updateInterval(20).build(TERMINAL_KEY));

    private static EntityType<DroneEntity> drone(DroneModel.Spec k) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id(k.id()));
        EntityType<DroneEntity> made = Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.<DroneEntity>of((t, l) -> new DroneEntity(t, l, k), MobCategory.MISC)
                .sized(1.6f, 0.9f).clientTrackingRange(32).updateInterval(1).build(key));
        DRONES.put(k.id(), made);
        return made;
    }
    private static Item droneItem(String name, java.util.function.Supplier<EntityType<DroneEntity>> type) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
        Item i = Registry.register(BuiltInRegistries.ITEM, key, new DroneItem(new Item.Properties().stacksTo(8).setId(key), type));
        DRONE_ITEMS.put(name, i);
        return i;
    }
    public static Item droneItem(DroneModel.Spec k) { return DRONE_ITEMS.get(k.id()); }

    public static final ResourceKey<EntityType<?>> RAMP_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("ramp"));
    public static final EntityType<RampEntity> RAMP = Registry.register(BuiltInRegistries.ENTITY_TYPE, RAMP_KEY,
            EntityType.Builder.<RampEntity>of(RampEntity::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(10).updateInterval(20).noSummon().build(RAMP_KEY));
    public static final ResourceKey<EntityType<?>> CATAPULT_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("catapult"));
    public static final EntityType<com.monolith.f35b.entity.CatapultEntity> CATAPULT = Registry.register(BuiltInRegistries.ENTITY_TYPE, CATAPULT_KEY,
            EntityType.Builder.<com.monolith.f35b.entity.CatapultEntity>of(com.monolith.f35b.entity.CatapultEntity::new, MobCategory.MISC).sized(1.9f, 1.5f).clientTrackingRange(12).updateInterval(1).build(CATAPULT_KEY));

    // ------------------------------------------------------------- what is left, and what tows it
    public static final EntityType<com.monolith.f35b.entity.WreckEntity> WRECK;
    public static final EntityType<com.monolith.f35b.entity.RopeEntity> ROPE;
    /** Chains in a hold, or the parachute over what was dropped from it. */
    public static final EntityType<com.monolith.f35b.entity.LashEntity> LASH;
    static {
        ResourceKey<EntityType<?>> w = ResourceKey.create(Registries.ENTITY_TYPE, id("wreck")), r = ResourceKey.create(Registries.ENTITY_TYPE, id("rope")), a = ResourceKey.create(Registries.ENTITY_TYPE, id("lash"));
        LASH = Registry.register(BuiltInRegistries.ENTITY_TYPE, a, EntityType.Builder.<com.monolith.f35b.entity.LashEntity>of(com.monolith.f35b.entity.LashEntity::new, MobCategory.MISC)
                .sized(0.5f, 0.5f).clientTrackingRange(24).updateInterval(2).noSummon().noSave().fireImmune().build(a));
        WRECK = Registry.register(BuiltInRegistries.ENTITY_TYPE, w, EntityType.Builder.<com.monolith.f35b.entity.WreckEntity>of(com.monolith.f35b.entity.WreckEntity::new, MobCategory.MISC)
                .sized(3f, 2f).clientTrackingRange(16).updateInterval(1).noSummon().noSave().fireImmune().build(w));
        ROPE = Registry.register(BuiltInRegistries.ENTITY_TYPE, r, EntityType.Builder.<com.monolith.f35b.entity.RopeEntity>of(com.monolith.f35b.entity.RopeEntity::new, MobCategory.MISC)
                .sized(0.4f, 0.4f).clientTrackingRange(12).updateInterval(20).noSummon().noSave().fireImmune().build(r));
    }

    public static final ResourceKey<EntityType<?>> MISSILE_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("missile"));
    public static final EntityType<MissileEntity> MISSILE = Registry.register(BuiltInRegistries.ENTITY_TYPE, MISSILE_KEY,
            EntityType.Builder.<MissileEntity>of(MissileEntity::new, MobCategory.MISC)
                    .sized(2f, 16f).clientTrackingRange(32).updateInterval(200).noSummon().build(MISSILE_KEY));

    public static final ResourceKey<EntityType<?>> SHELL_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("shell"));
    public static final EntityType<ShellEntity> SHELL = Registry.register(BuiltInRegistries.ENTITY_TYPE, SHELL_KEY,
            EntityType.Builder.<ShellEntity>of(ShellEntity::new, MobCategory.MISC)
                    .sized(0.2f, 0.2f).clientTrackingRange(16).updateInterval(100).noSummon().build(SHELL_KEY));

    private static EntityType<com.monolith.f35b.entity.MortarEntity> mortar(String n, float w, float h) { ResourceKey<EntityType<?>> k = ResourceKey.create(Registries.ENTITY_TYPE, id(n)); return Registry.register(BuiltInRegistries.ENTITY_TYPE, k, EntityType.Builder.<com.monolith.f35b.entity.MortarEntity>of(com.monolith.f35b.entity.MortarEntity::new, MobCategory.MISC).sized(w, h).fireImmune().clientTrackingRange(10).updateInterval(20).build(k)); }
    public static final EntityType<com.monolith.f35b.entity.MortarEntity> MORTAR82 = mortar("mortar82", 0.9f, 1.25f), MORTAR120 = mortar("mortar120", 1.2f, 1.7f);
    private static EntityType<com.monolith.f35b.entity.AirPostEntity> post(String n, float w, float h) { ResourceKey<EntityType<?>> k = ResourceKey.create(Registries.ENTITY_TYPE, id(n)); return Registry.register(BuiltInRegistries.ENTITY_TYPE, k, EntityType.Builder.<com.monolith.f35b.entity.AirPostEntity>of(com.monolith.f35b.entity.AirPostEntity::new, MobCategory.MISC).sized(w, h).fireImmune().clientTrackingRange(14).updateInterval(2).build(k)); }
    public static final ResourceKey<EntityType<?>> ROCKET_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("rocket"));
    /** The rocket on its pad. */
    public static final EntityType<com.monolith.f35b.space.RocketEntity> ROCKET = Registry.register(BuiltInRegistries.ENTITY_TYPE, ROCKET_KEY, EntityType.Builder.<com.monolith.f35b.space.RocketEntity>of(com.monolith.f35b.space.RocketEntity::new, MobCategory.MISC).sized(3.2f, 1.2f).fireImmune().clientTrackingRange(32).updateInterval(20).build(ROCKET_KEY));
    /** The tower that guards by itself and the small radar beside it. */
    public static final EntityType<com.monolith.f35b.entity.AirPostEntity> SMD = post("smd", 3.0f, 3.4f), ROSA = post("rosa", 1.0f, 2.4f);
    // ---------------------------------------------------- infantry weapons, garrison
    private static Item item(String name, java.util.function.Function<Item.Properties, Item> make, int stack) {
        ResourceKey<Item> k = ResourceKey.create(Registries.ITEM, id(name));
        return Registry.register(BuiltInRegistries.ITEM, k, make.apply(new Item.Properties().stacksTo(stack).setId(k)));
    }
    /** The golden pistol of the man of the second trailer. In the film it fires as the script says; in a hand it is a thing to carry and to show. */
    public static final Item DEAGLE_ITEM = item("golden_deagle", Item::new, 1);
    /** 40 mm grenades of the Bulldog: fragmentation, the jumping one, thermobaric, smoke, and the sticky one that waits for the button. */
    public static final Item[] VOG = {item("vog25", Item::new, 24), item("vog25p", Item::new, 24), item("vg40tb", Item::new, 24), item("gdm40", Item::new, 24), item("vog_sticky", com.monolith.f35b.item.TipItem::new, 24)};
    /** A block of C-4 and the button that sets off everything its owner has stuck somewhere. */
    public static final Item C4_ITEM = item("c4", com.monolith.f35b.item.ChargeItem::new, 16), DETONATOR_ITEM = item("detonator", com.monolith.f35b.item.DetonatorItem::new, 1);
    public static final ResourceKey<EntityType<?>> CHARGE_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("charge"));
    public static final EntityType<com.monolith.f35b.entity.ChargeEntity> CHARGE = Registry.register(BuiltInRegistries.ENTITY_TYPE, CHARGE_KEY,
            EntityType.Builder.<com.monolith.f35b.entity.ChargeEntity>of(com.monolith.f35b.entity.ChargeEntity::new, MobCategory.MISC).sized(0.3f, 0.3f).clientTrackingRange(8).updateInterval(10).noSummon().build(CHARGE_KEY));
    public static final Item BULLDOG_ITEM = item("bulldog", com.monolith.f35b.item.BulldogItem::new, 1);
    /** Hand grenades: fragmentation, smoke, stun. */
    public static final Item[] NADES = {item("grenade_frag", p -> new com.monolith.f35b.item.HandGrenadeItem(p, com.monolith.f35b.entity.GrenadeEntity.HAND_FRAG), 8),
            item("grenade_smoke", p -> new com.monolith.f35b.item.HandGrenadeItem(p, com.monolith.f35b.entity.GrenadeEntity.HAND_SMOKE), 8), item("grenade_flash", p -> new com.monolith.f35b.item.HandGrenadeItem(p, com.monolith.f35b.entity.GrenadeEntity.HAND_FLASH), 8)};
    public static final net.minecraft.core.component.DataComponentType<Integer> DRUM = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id("drum"), com.monolith.f35b.item.BulldogItem.DRUM);
    private static Item section(String n, int bit) { return item(n, p -> new com.monolith.f35b.space.Cosmodrome.Section(p, bit), 1); }
    public static final ResourceKey<EntityType<?>> GRENADE_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("grenade"));
    public static final EntityType<com.monolith.f35b.entity.GrenadeEntity> GRENADE = Registry.register(BuiltInRegistries.ENTITY_TYPE, GRENADE_KEY,
            EntityType.Builder.<com.monolith.f35b.entity.GrenadeEntity>of(com.monolith.f35b.entity.GrenadeEntity::new, MobCategory.MISC).sized(0.15f, 0.15f).clientTrackingRange(16).updateInterval(100).noSummon().build(GRENADE_KEY));
    public static final Item MORTAR82_ITEM = item("mortar82", p -> new com.monolith.f35b.entity.MortarEntity.Set(p, false), 1), MORTAR120_ITEM = item("mortar120", p -> new com.monolith.f35b.entity.MortarEntity.Set(p, true), 1);
    public static final Item JAVELIN_MISSILE = item("javelin_missile", Item::new, 16), IGLA_MISSILE = item("igla_missile", Item::new, 16),
            JAVELIN_ITEM = item("javelin", p -> new LauncherItem(p, false, 200, 120, () -> JAVELIN_MISSILE), 1),
            IGLA_ITEM = item("igla", p -> new LauncherItem(p, true, 260, 100, () -> IGLA_MISSILE), 1),
            EWGUN_ITEM = item("ewgun", EwItem::new, 1), NEMESIS_ITEM = item("nemesis", com.monolith.f35b.item.NemesisItem::new, 1), TERMINAL_ITEM = item("terminal", com.monolith.f35b.item.TerminalItem::new, 1), GARRISON_ITEM = item("garrison", GarrisonItem::new, 16), BUKOVEL_ITEM = item("bukovel", com.monolith.f35b.item.BukovelItem::new, 4),
            ROPE_ITEM = item("tow_rope", Item::new, 16), CATAPULT_ITEM = item("catapult", com.monolith.f35b.entity.CatapultEntity.Set::new, 1), PAD_ITEM = item("launch_pad", com.monolith.f35b.space.Cosmodrome.PadItem::new, 1), ROCKET_CORE = section("rocket_core", com.monolith.f35b.space.RocketEntity.CORE), ROCKET_SIDE = section("rocket_side", com.monolith.f35b.space.RocketEntity.SIDE), ROCKET_TOP = section("rocket_top", com.monolith.f35b.space.RocketEntity.TOP), SAT_EYE = section("sat_eye", com.monolith.f35b.space.RocketEntity.EYE), SAT_LINK = section("sat_link", com.monolith.f35b.space.RocketEntity.LINK), SAT_ROD = section("sat_rod", com.monolith.f35b.space.RocketEntity.ROD),
            CASE_ITEM = item("command_case", com.monolith.f35b.os.Plans.Case::new, 1), SMD_ITEM = item("smd", p -> new com.monolith.f35b.entity.AirPostEntity.Set(p, false), 1), ROSA_ITEM = item("rosa", p -> new com.monolith.f35b.entity.AirPostEntity.Set(p, true), 4), FACTORY_ITEM = item("factory", com.monolith.f35b.item.FactoryItem::new, 1), LINE_ITEM = item("line", com.monolith.f35b.item.LineItem::new, 1),
            /* what soldiers carry when the weapons mod is not there; not for players */ CARBINE = item("carbine", com.monolith.f35b.item.CarbineItem::new, 1);
    /** What the assembly shop makes everything else from. */
    public static final java.util.List<Item> PARTS = java.util.stream.Stream.of("steel", "alloy", "engine", "board", "gun", "rocket").map(n -> item("part_" + n, Item::new, 64)).toList();
    public static final ResourceKey<EntityType<?>> FACTORY_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("factory"));
    public static final EntityType<com.monolith.f35b.entity.FactoryEntity> FACTORY = Registry.register(BuiltInRegistries.ENTITY_TYPE, FACTORY_KEY,
            EntityType.Builder.<com.monolith.f35b.entity.FactoryEntity>of(com.monolith.f35b.entity.FactoryEntity::new, MobCategory.MISC).sized(4.6f, 2.85f).fireImmune().clientTrackingRange(10).updateInterval(20).build(FACTORY_KEY));
    public static final ResourceKey<EntityType<?>> LINE_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("line"));
    public static final EntityType<com.monolith.f35b.entity.LineEntity> LINE = Registry.register(BuiltInRegistries.ENTITY_TYPE, LINE_KEY,
            EntityType.Builder.<com.monolith.f35b.entity.LineEntity>of(com.monolith.f35b.entity.LineEntity::new, MobCategory.MISC).sized(1.0f, 1.6f).fireImmune().clientTrackingRange(20).updateInterval(20).build(LINE_KEY));
    public static final ResourceKey<EntityType<?>> GARRISON_KEY = ResourceKey.create(Registries.ENTITY_TYPE, id("garrison"));
    public static final EntityType<GarrisonEntity> GARRISON = Registry.register(BuiltInRegistries.ENTITY_TYPE, GARRISON_KEY,
            EntityType.Builder.<GarrisonEntity>of(GarrisonEntity::new, MobCategory.MISC).sized(1.6f, 2.2f).clientTrackingRange(16).updateInterval(20).build(GARRISON_KEY));

    // ------------------------------------------------------------------ sounds
    /** Outside loops carry 160 blocks; cockpit and contact sounds stay close. */
    public static final SoundEvent SND_FACTORY = sound("factory_weld", 24), SND_FACTORY_DONE = sound("factory_done", 32), SND_AIRRAID = sound("air_siren", 700),
            SND_OS_STREAM = sound("os_stream", 36), SND_OS_NOTE = sound("os_note", 16), SND_OS_OPEN = sound("os_open", 12), SND_OS_SHUTTER = sound("os_shutter", 16), SND_GATE = sound("gate", 48), SND_MORTAR = sound("mortar", 620);
    public static final SoundEvent SND_ENGINE = sound("f35b_engine", 160), SND_SU57_ENGINE = sound("su57_engine", 160),
            SND_IDLE = sound("jet_idle", 64), SND_AB = sound("f35b_afterburner", 160),
            SND_FAN = sound("f35b_liftfan", 128), SND_COCKPIT = sound("jet_cockpit", 16),
            SND_START = sound("jet_start", 180), SND_TOUCH = sound("jet_touch", 120),
            SND_TOUCH_HARD = sound("jet_touch_hard", 160), SND_SERVO = sound("jet_servo", 24),
            SND_TANK_ENGINE = sound("tank_engine", 80), SND_TANK_TRACKS = sound("tank_tracks", 64),
            SND_TANK_TURRET = sound("tank_turret", 24), SND_TANK_START = sound("tank_start", 90),
            SND_TANK_SHOT = sound("tank_shot", 1000), SND_TANK_SHOT_IN = sound("tank_shot_in", 16),
            SND_TANK_LOAD = sound("tank_load", 16), SND_TANK_MG = sound("tank_mg", 480), SND_TANK_HIT = sound("tank_hit", 360),
            SND_HELI_ROTOR = sound("heli_rotor", 140), SND_HELI_TURBINE = sound("heli_turbine", 64), SND_HELI_START = sound("heli_start", 160),
            SND_HELI_CANNON = sound("heli_cannon", 760), SND_ROCKET = sound("rocket", 460), SND_ATGM = sound("atgm", 460),
            SND_TRUCK = sound("truck_engine", 72), SND_LAUNCH = sound("himars_launch", 1400),
            SND_BLAST = sound("blast", 1200), SND_BLAST_BIG = sound("blast_big", 3200), SND_INCOMING = sound("incoming", 220), SND_ORESHNIK = sound("oreshnik_launch", 3000),
            SND_BUSHMASTER = sound("bushmaster", 760), SND_RIFLE = sound("rifle", 520), SND_RAMP = sound("ramp", 60),
            SND_RASKOL_SHOT = sound("raskol_shot", 1300), SND_REPULSE = sound("repulse", 260), SND_EMP = sound("emp", 420), SND_PLASMA = sound("plasma", 260),
            SND_RAIL = sound("rail_shot", 700), SND_RAIL_CHARGE = sound("rail_charge", 64), SND_SIREN = sound("siren", 500), SND_WAIL = sound("police_wail", 320), SND_PISTON = sound("piston_engine", 220), SND_TURBOPROP = sound("turboprop_engine", 380), SND_JET_WATER = sound("water_jet", 48), SND_LOCK = sound("lock", 48), SND_BULLDOG_SHOT = sound("bulldog_shot", 260), SND_BULLDOG_LOAD = sound("bulldog_load", 20), SND_EW = sound("ew_beam", 32),
            SND_A10_ENGINE = sound("a10_engine", 160), SND_B2_ENGINE = sound("b2_engine", 160), SND_GAU8 = sound("gau8", 640), SND_GAU8_END = sound("gau8_end", 700),
            SND_LUN = sound("lun_engine", 340), SND_LUN_WATER = sound("lun_water", 120), SND_MOSKIT = sound("moskit", 900),
            SND_PICKUP = sound("pickup_engine", 56), SND_HORN = sound("car_horn", 180), SND_CAR_DOOR = sound("car_door", 24), SND_SKID = sound("tyre_skid", 48), SND_CAR_LIFT = sound("car_lift", 24), SND_CAR_LOCK = sound("car_lock", 24), SND_CAR_UNLOCK = sound("car_unlock", 24), SND_CAR_ALARM = sound("car_alarm", 160), SND_TYRE_BURST = sound("tyre_burst", 120), SND_TYRE_HISS = sound("tyre_hiss", 16), SND_TYRE_FLAP = sound("tyre_flap", 32), SND_RIM = sound("rim_grind", 48), SND_RATCHET = sound("wheel_ratchet", 16), SND_IMPACT = sound("impact_wrench", 24), SND_PUMP = sound("tyre_pump", 16), SND_HMG = sound("hmg", 640),
            SND_DRONE_PISTON = sound("drone_piston", 190), SND_DRONE_ELECTRIC = sound("drone_electric", 110),
            SND_BIKE = sound("bike_engine", 64), SND_BIKE_TWO = sound("bike_two", 56), SND_BIKE_ELECTRIC = sound("bike_electric", 22);

    /** Thirty pairs of boots set down as one. */
    public static final SoundEvent SND_MARCH = sound("march_step", 56);
    /** The range is how far the server tells of it and how far it is heard; how it gets thinner, later and duller on the way is in client.sound.Ear. */
    private static SoundEvent sound(String name, float range) {
        Identifier rl = id(name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, rl, SoundEvent.createFixedRangeEvent(rl, range));
    }

    @Override
    public void onInitialize() {
        ModNetwork.registerCommon();
        com.monolith.f35b.net.Tracks.init(); com.monolith.f35b.entity.Lap.init();
        com.monolith.f35b.guard.GuardNet.registerCommon();
        Fx.init();
        Strikes.init();
        Operators.init();
        // a burst from a friend does not hurt, whatever it was fired with
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register((who, source, amount) -> !(source.getEntity() instanceof SoldierEntity s && s != who && s.friend(who)));
        // a crew is not buried because its vehicle lies on the roof
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register((who, source, amount) -> !(source.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL) && who.getVehicle() instanceof com.monolith.f35b.entity.Heavy));
        Jam.init();
        com.monolith.f35b.entity.Free.init();
        com.monolith.f35b.entity.Runs.init();
        com.monolith.f35b.entity.Charges.init();
        com.monolith.f35b.entity.RopeEntity.init();
        com.monolith.f35b.suit.Gears.init(); com.monolith.f35b.ammo.Rounds.init(); com.monolith.f35b.entity.Shells.init(); com.monolith.f35b.relic.Relics.init();
        com.monolith.f35b.block.Army.init(); com.monolith.f35b.os.OsBlocks.init(); com.monolith.f35b.war.Standard.init(); com.monolith.f35b.war.War.init();
        com.monolith.f35b.oil.Oil.init();
        com.monolith.f35b.act.Acts.init(); com.monolith.f35b.army.Company.init(); com.monolith.f35b.army.Mounted.init();
        com.monolith.f35b.entity.Rescue.init();
        com.monolith.f35b.life.Life.init();
        com.monolith.f35b.kit.Nades.init();
        com.monolith.f35b.tech.Tech.init();
        com.monolith.f35b.kit.Kit.init();
        com.monolith.f35b.entity.Workshop.load();
        com.monolith.f35b.entity.LineEntity.config();
        com.monolith.f35b.physics.Hull.load(); com.monolith.f35b.physics.Panes.load(); com.monolith.f35b.entity.Glass.init(); com.monolith.f35b.entity.Wheels.init(); com.monolith.f35b.entity.Tracks.init(); com.monolith.f35b.entity.Burn.init(); com.monolith.f35b.garage.Garage.init(); com.monolith.f35b.garage.Lift.init(); com.monolith.f35b.garage.Keys.init(); com.monolith.f35b.os.Stereo.init(); com.monolith.f35b.os.Bazaar.init(); com.monolith.f35b.entity.Panels.init(); com.monolith.f35b.entity.Timber.init();
        net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(SOLDIER, SoldierEntity.attributes()); net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(WARLORD, com.monolith.f35b.entity.WarlordEntity.attributes()); com.monolith.f35b.entity.WarlordEntity.init();
        tab("arsenal", "itemGroup.monolith_f35b.air", () -> JET_ITEMS.get("f22"), () -> {
            var l = new java.util.ArrayList<>(java.util.List.of(F35B_ITEM, SU57_ITEM, SU47_ITEM, A10_ITEM, B2_ITEM));
            l.addAll(JET_ITEMS.values()); l.addAll(java.util.List.of(KA52_ITEM, MI24_ITEM, AH64_ITEM, RAH66_ITEM)); l.addAll(HELI_ITEMS.values());
            return l;
        });
        tab("arsenal_ground", "itemGroup.monolith_f35b.ground", () -> FLEET_ITEMS.get("leopard2a7"), () -> {
            var l = new java.util.ArrayList<>(java.util.List.of(T90M_ITEM));
            l.addAll(FLEET_ITEMS.values()); l.addAll(java.util.List.of(M2A3_ITEM)); l.addAll(IFV_ITEMS.values());
            l.addAll(java.util.List.of(RASKOL_ITEM, CENTURION_ITEM, JAGDTIGER_ITEM, FV4005_ITEM, SPRUT_ITEM, PRIGOVOR_ITEM));
            return l;
        });
        tab("arsenal_rockets", "itemGroup.monolith_f35b.rockets", () -> S400_ITEM, () -> {
            var l = new java.util.ArrayList<>(java.util.List.of(HIMARS_ITEM, RIG_ITEMS.get("smerch"), RIG_ITEMS.get("iskander"), TOPOL_ITEM, TOS_ITEM, S400_ITEM, RIG_ITEMS.get("patriot"), PANTSIR_ITEM, GEPARD_ITEM, DOME_ITEM, RIG_ITEMS.get("klyatva"), KRASUKHA_ITEM, FUCHS_ITEM, BUKOVEL_ITEM));
            for (Item r : RIG_ITEMS.values()) if (!l.contains(r)) l.add(r);          // Grad, Uragan, Katyusha, M270, Tor, Buk, Tunguska, Shilka, Strela-10, IRIS-T: they were on no page of the inventory at all
            l.addAll(java.util.List.of(NEMESIS_ITEM, JAVELIN_ITEM, JAVELIN_MISSILE, IGLA_ITEM, IGLA_MISSILE, EWGUN_ITEM, BULLDOG_ITEM, VOG[0], VOG[1], VOG[2], VOG[3], VOG[4], C4_ITEM, DETONATOR_ITEM, NADES[0], NADES[1], NADES[2]));
            return l;
        });
        tab("arsenal_rounds", "itemGroup.monolith_f35b.rounds", () -> com.monolith.f35b.ammo.Rounds.get("he125").item(), () -> { var l = new java.util.ArrayList<>(com.monolith.f35b.ammo.Rounds.items()); l.add(0, com.monolith.f35b.tech.Tech.item("shell_press")); return l; });
        tab("arsenal_navy", "itemGroup.monolith_f35b.navy", () -> SHIP_ITEMS.get("karakurt"), () -> { var l = new java.util.ArrayList<>(SHIP_ITEMS.values()); l.add(LUN_ITEM); return l; });
        tab("arsenal_armor", "itemGroup.monolith_f35b.armor", () -> com.monolith.f35b.suit.Gear.SARCOPHAGUS.item, com.monolith.f35b.suit.Gears::items);
        tab("arsenal_blocks", "itemGroup.monolith_f35b.blocks", () -> com.monolith.f35b.block.Army.ITEMS.get("sandbags"), () -> { var l = new java.util.ArrayList<>(com.monolith.f35b.block.Army.all()); l.add(0, com.monolith.f35b.os.OsBlocks.PDA); return l; });
        tab("arsenal_kit", "itemGroup.monolith_f35b.kit", () -> com.monolith.f35b.kit.Kit.PARACHUTE, () -> { var l = new java.util.ArrayList<>(com.monolith.f35b.kit.Kit.all()); l.addAll(java.util.List.of(com.monolith.f35b.relic.Relics.KEYS)); l.add(com.monolith.f35b.relic.Relics.SHARD); return l; });
        tab("arsenal_tech", "itemGroup.monolith_f35b.tech", () -> com.monolith.f35b.tech.Tech.item("chip_3"), () -> com.monolith.f35b.tech.Tech.all());
        tab("arsenal_life", "itemGroup.monolith_f35b.life", () -> com.monolith.f35b.life.Med.of("medkit"), () -> { var l = new java.util.ArrayList<>(com.monolith.f35b.life.Med.all()); l.addAll(com.monolith.f35b.life.Fit.all()); l.addAll(com.monolith.f35b.life.Farm.all()); return l; });
        tab("arsenal_support", "itemGroup.monolith_f35b.support", () -> ANGEL_ITEM, () -> {
            var l = new java.util.ArrayList<>(java.util.List.of(FACTORY_ITEM, LINE_ITEM));
            l.addAll(PARTS); l.addAll(com.monolith.f35b.garage.Garage.all()); l.add(com.monolith.f35b.garage.Lift.KIT); l.addAll(com.monolith.f35b.oil.Oil.all()); l.addAll(java.util.List.of(ANGEL_ITEM, V9_ITEM, SHAKAL_ITEM, SHERSHEN_ITEM));
            l.addAll(CONVOY_ITEMS); l.addAll(DRONE_ITEMS.values()); l.add(CATAPULT_ITEM); l.add(CASE_ITEM); l.addAll(java.util.List.of(PAD_ITEM, ROCKET_CORE, ROCKET_SIDE, ROCKET_TOP, SAT_EYE, SAT_LINK, SAT_ROD)); l.add(SMD_ITEM); l.add(ROSA_ITEM); l.addAll(java.util.List.of(MORTAR82_ITEM, MORTAR120_ITEM, TERMINAL_ITEM, GARRISON_ITEM, ROPE_ITEM));
            return l;
        });
    }

    private static void tab(String name, String title, java.util.function.Supplier<Item> icon, java.util.function.Supplier<java.util.List<Item>> what) {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id(name), net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup.builder()
                .title(net.minecraft.network.chat.Component.translatable(title)).icon(() -> new net.minecraft.world.item.ItemStack(icon.get()))
                .displayItems((p, out) -> { for (Item i : what.get()) out.accept(i); }).build());
    }

    /** Everything that can be driven, flown or set up, sorted: aircraft, helicopters, tanks, launchers, air defence, jammers, drones, the rest. */
    public static java.util.List<Item> vehicles() {
        var l = new java.util.ArrayList<>(java.util.List.of(F35B_ITEM, SU57_ITEM, SU47_ITEM, A10_ITEM, B2_ITEM, LUN_ITEM, KA52_ITEM, MI24_ITEM, AH64_ITEM, RAH66_ITEM, T90M_ITEM));
        l.addAll(FLEET_ITEMS.values());
        l.addAll(java.util.List.of(M2A3_ITEM, RASKOL_ITEM, CENTURION_ITEM, JAGDTIGER_ITEM, FV4005_ITEM, SPRUT_ITEM, PRIGOVOR_ITEM, HIMARS_ITEM, TOPOL_ITEM, TOS_ITEM, PANTSIR_ITEM, S400_ITEM, GEPARD_ITEM, DOME_ITEM,
                KRASUKHA_ITEM, FUCHS_ITEM, BUKOVEL_ITEM, V9_ITEM, SHAKAL_ITEM, SHERSHEN_ITEM));
        l.addAll(JET_ITEMS.values()); l.addAll(HELI_ITEMS.values()); l.addAll(IFV_ITEMS.values()); l.addAll(RIG_ITEMS.values()); l.addAll(SHIP_ITEMS.values()); l.add(ANGEL_ITEM);
        l.addAll(CONVOY_ITEMS); l.addAll(DRONE_ITEMS.values()); l.add(CATAPULT_ITEM); l.add(CASE_ITEM); l.addAll(java.util.List.of(PAD_ITEM, ROCKET_CORE, ROCKET_SIDE, ROCKET_TOP, SAT_EYE, SAT_LINK, SAT_ROD)); l.add(SMD_ITEM); l.add(ROSA_ITEM); l.add(com.monolith.f35b.oil.Oil.of("pumpjack")); l.add(com.monolith.f35b.oil.Oil.of("refinery"));
        l.addAll(java.util.List.of(MORTAR82_ITEM, MORTAR120_ITEM)); l.addAll(java.util.List.of(TERMINAL_ITEM, NEMESIS_ITEM, GARRISON_ITEM, JAVELIN_ITEM, JAVELIN_MISSILE, IGLA_ITEM, IGLA_MISSILE, EWGUN_ITEM, ROPE_ITEM));
        l.addAll(java.util.List.of(BULLDOG_ITEM, VOG[0], VOG[1], VOG[2], VOG[3], VOG[4], C4_ITEM, DETONATOR_ITEM, NADES[0], NADES[1], NADES[2]));
        l.add(DEAGLE_ITEM);
        return l;
    }
}
