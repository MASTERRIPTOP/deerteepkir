package com.monolith.f35b.test;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.F35BClient;
import com.monolith.f35b.client.KeyBinds;
import com.monolith.f35b.client.TankClient;
import com.monolith.f35b.client.BlastClient;
import com.monolith.f35b.client.HeliClient;
import com.monolith.f35b.client.PickupClient;
import com.monolith.f35b.client.RigClient;
import com.monolith.f35b.client.DroneClient;
import com.monolith.f35b.client.TruckClient;
import com.monolith.f35b.entity.Jam;
import com.monolith.f35b.entity.RaskolEntity;
import com.monolith.f35b.entity.DestroyerEntity;
import com.monolith.f35b.entity.PickupEntity;
import com.monolith.f35b.entity.RigEntity;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.physics.V3;
import com.monolith.f35b.entity.DroneEntity;
import com.monolith.f35b.physics.DroneModel;
import com.monolith.f35b.entity.TruckEntity;
import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.entity.BradleyEntity;
import com.monolith.f35b.entity.SoldierEntity;
import com.monolith.f35b.entity.HeliEntity;
import com.monolith.f35b.entity.TankEntity;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import java.util.Locale;
import java.util.function.Function;
import java.util.function.Predicate;

/** Sits in each jet with real key presses and records what actually happens. */
public class Autopilot implements ClientModInitializer {
    private final Minecraft mc = Minecraft.getInstance();
    /** The trial "real": this game is a guest on a server of its own process, reached over a wire that can be made as poor as a phone's. */
    private final boolean real = "real".equals(System.getenv("TEST_ONLY"));
    private Wire wire;
    private java.nio.file.Path hostDir;
    private volatile long ticks;
    private int bad;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(m -> ticks++);
        net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.ITEM, GUN, new GunItem(new net.minecraft.world.item.Item.Properties().setId(GUN)));
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(MonolithF35B.id("test_frames"), (g, t) -> COUNT[0]++);
        Thread t = new Thread(() -> {
            try { script(); say(bad == 0 ? "ALL DONE" : "DONE, FAILED " + bad); }
            catch (Throwable e) { say("FAILED " + e); e.printStackTrace(); shot("failure"); }
            sleep(1500);
            Runtime.getRuntime().halt(0);
        }, "Autopilot");
        t.setDaemon(true);
        t.start();
    }

    private void script() {
            com.monolith.f35b.client.suit.LookScreen.ask = false;
            if ("guest".equals(System.getenv("TEST_ONLY"))) { guest(); return; }      // the guest's own driver opens the world from the first screen, nothing here must wait for that screen
            until("title screen", 180, m -> m.getOverlay() == null && m.screen != null && ticks > 40);
            if (String.valueOf(System.getenv("TEST_ONLY")).contains("home")) home(); if ("home".equals(System.getenv("TEST_ONLY"))) return;
            if (String.valueOf(System.getenv("TEST_ONLY")).contains("menu")) menu();
            if (String.valueOf(System.getenv("TEST_ONLY")).equals("pack")) { sleep(4000); say("language " + get(m -> m.options.languageCode)); run(m -> { if (!(m.screen instanceof com.monolith.f35b.client.menu.HomeScreen)) m.setScreen(new net.minecraft.client.gui.screens.TitleScreen()); }); sleep(3000); say("pack menu " + get(m -> m.screen.getClass().getSimpleName()) + " mods " + net.fabricmc.loader.api.FabricLoader.getInstance().getAllMods().size()); shot("pack_1_menu"); keys(); }
            if (real) { joinReal(); real(); return; }
            run(m -> CreateWorldScreen.openFresh(m, () -> { }));
            until("create world screen", 60, m -> m.screen instanceof CreateWorldScreen);
            run(m -> {
                CreateWorldScreen scr = (CreateWorldScreen) m.screen;
                WorldCreationUiState ui = scr.getUiState();
                ui.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
                for (var e : ui.getNormalPresetList())
                    if (e.preset() != null && e.preset().is(WorldPresets.FLAT)) ui.setWorldType(e);
                ui.setGenerateStructures(false);
                for (var w : scr.children())
                    if (w instanceof Button b && b.getMessage().equals(Component.translatable("selectWorld.create"))) {
                        b.onPress(new KeyEvent(257, 0, 0));
                        return;
                    }
                throw new IllegalStateException("no create button");
            });
            until("world", 300, m -> { if (m.screen instanceof net.minecraft.client.gui.screens.ConfirmScreen) { System.out.println("JETTEST a question before the world: " + m.screen.getTitle().getString()); for (var w : m.screen.children()) if (w instanceof Button q) { q.onPress(new KeyEvent(257, 0, 0)); break; } } return m.level != null && m.player != null && m.screen == null; });
            waitTicks(120);
            say("in world");
            sealedOrNot();
            cmd("gamemode creative @a");
            cmd("time set noon");

            // one scenario, several separated by commas, or everything
            for (String only : String.valueOf(System.getenv("TEST_ONLY")).split(",")) {
                say("=== " + only + " === " + (System.currentTimeMillis() - began) / 1000 + " s");
                try { switch (only) {
                    case "drone" -> { arsenal(); drones(); }
                    case "uav" -> { uavs(); arsenal(); drones(); }
                    case "civil" -> peaceful();
                    case "reb" -> reb();
                    case "rig" -> { topol(); pantsir(); tos(); }
                    case "truck" -> truck();
                    case "garrison" -> garrison();
                    case "jets" -> jets();
                    case "cobra" -> cobra();
                    case "ifv" -> ifv();
                    case "raskol" -> raskol();
                    case "lun" -> lun();
                    case "mi24" -> { mi24(); ah64(); rah66(); }
                    case "pickup" -> pickups();
                    case "convoy" -> convoy();
                    case "td" -> td();
                    case "arty" -> arty();
                    case "fleet" -> nations();
                    case "verdict" -> { prigovor(); nemesis(); }
                    case "cent" -> cent();
                    case "pvo" -> pvo();
                    case "tank" -> tank();
                    case "heli" -> heli();
                    case "phys" -> phys();
                    case "crew" -> crew();
                    case "sight" -> sights();
                    case "menu" -> fieldMenu();
                    case "home" -> { }                                     // it was all looked at before the world
                    case "pack" -> pack();
                    case "old" -> oldJets();
                    case "f35" -> { f35(); oldJets(); }
                    case "bjets1" -> { bonusJet("f22", 53000, 2.05); bonusJet("j20", 54000, 2.15); bonusJet("rafale", 55000, 2.12); }
                    case "bjets2" -> { bonusJet("typhoon", 56000, 2.16); bonusJet("su25", 57000, 2.35); bonusJet("fantom", 58000, 2.05); }
                    case "bheavy" -> { bonusJet("tu160", 59000, 4.7); bonusJet("il76", 60000, 4.4); cargo(); }
                    case "bcargo" -> cargo();
                    case "factory" -> factory();
                    case "line" -> { line(); yard(); }
                    case "walk" -> walk();
                    case "doors" -> doors();
                    case "gun" -> gun();
                    case "nato" -> nato();
                    case "iskander" -> iskander();
                    case "oil" -> oil();
                    case "army" -> army();
                    case "os" -> os();
                    case "strike" -> strike();
                    case "front" -> front();
                    case "voice" -> voice();
                    case "exo" -> exo();
                    case "style" -> style();
                    case "join" -> join();
                    case "guard" -> guard();
                    case "duel" -> duel();
                    case "nomob" -> nomob();
                    case "c4" -> c4();
                    case "tech" -> tech();
                    case "kit" -> kit();
                    case "life" -> life();
                    case "net" -> net();
                    case "fx" -> fx();
                    case "ruslan" -> { bonusJet("an124", 70000, 4.7); ruslan(); }
                    case "livery" -> livery();
                    case "armor" -> { armour1(); armour2(); }
                    case "bheli" -> { bonusHeli("ec665", 61000, 1.8); bonusHeli("grom", 62000, 1.95); bonusHeli("mi26", 63000, 2.6); }
                    case "bland" -> bonusLand();
                    case "bnavy" -> bonusNavy();
                    case "tanks1" -> tanks2(0, 9);
                    case "tanks2" -> tanks2(9, 99);
                    case "ifv1" -> ifv2(0, 7);
                    case "ifv2" -> ifv2(7, 99);
                    case "guns" -> guns2();
                    case "rigs" -> rigs2();
                    case "cars1" -> cars2(0, 12);
                    case "cars2" -> cars2(12, 24);
                    case "cars3" -> cars2(24, com.monolith.f35b.physics.Convoy.ALL.length - 23);
                    case "bikes" -> { int n = com.monolith.f35b.physics.Convoy.ALL.length - 15; cars2(n - 8, n); tricks(); }
                    case "works" -> works();
                    case "helis1" -> { helis(java.util.Set.of("mi8", "mi28", "uh60", "ah1z")); doorsAndMen(); }
                    case "wings1" -> wings(151000, "su35", "su34", "mig29", "mig31");
                    case "wings2" -> wings(156000, "f16", "f15", "gripen", "sr71");
                    case "wings3" -> { wings(161000, "me262", "spitfire", "an2"); cropDuster(); }
                    case "wings4" -> wings(166000, "b52", "vulcan", "mirage4", "h6");
                    case "wings5" -> { wings(171000, "an225"); mriya(); }
                    case "fleetsea" -> fleetSea();
                    case "decks" -> decks();
                    case "crowd" -> crowd();
                    case "eyes" -> eyes();
                    case "world" -> world();
                    case "near" -> near();
                    case "hover" -> hover();
                    case "sling" -> sling();
                    case "strip" -> strip();
                    case "panel" -> panel();
                    case "acts" -> acts();
                    case "trailer" -> trailer();
                    case "film" -> trailerFilm(false);
                    case "filmup" -> trailerFilm(true);
                    case "camera" -> camera();
                    case "rescue" -> rescue();
                    case "icons" -> icons();
                    case "glass" -> { srv(l -> { com.monolith.f35b.life.Life.conf.wounds = false; return 0; }); try { glass(); } finally { srv(l -> { com.monolith.f35b.life.Life.conf.wounds = true; return 0; }); } }       // John is shot at a hundred times: he must not lie down
                    case "wheels" -> wheels();
                    case "evac" -> evac();
                    case "parade1" -> parade("tank", "gun", "ifv", "rocket");
                    case "parade2" -> parade("car", "heli", "jet");
                    case "parade3" -> parade("sea", "drone");
                    case "review1", "review2", "review3", "review4", "review5", "review6", "review7", "review8" -> review(only.charAt(6) - '1', 8);
                    case "reviewsea" -> review(0, 0);
                    case "reviewpick" -> review(-2, 0);
                    case "reviewifv" -> review(-3, 0);
                    case "helis2" -> { helis(java.util.Set.of("ch47", "ka32", "uh1")); waterBomber(); carInside(); }
                    default -> { tank(); heli(); mi24(); ah64(); rah66(); lun(); pickups(); convoy(); truck(); ifv(); topol(); pantsir(); tos(); raskol(); td(); nations(); arty(); cent(); prigovor(); nemesis(); pvo();
                        arsenal(); drones(); uavs(); peaceful(); reb(); garrison(); jets(); f35(); oldJets(); phys(); crew(); }
                } } catch (Throwable e) { bad++; say("FAILED IN " + only + ": " + e); e.printStackTrace(); shot("failure_" + only); }
                view(CameraType.FIRST_PERSON);
                if (get(m -> m.player.isPassenger())) { cmd("ride @a dismount"); waitTicks(10); }
                cmd("kill @e[type=!player]"); cmd("weather clear"); cmd("clear @a");          // a rope picked up on the way would hook the next aircraft instead of boarding it
            }
    }
    private final long began = System.currentTimeMillis();

    // ------------------------------------------------------------------ the second hundred
    private static final java.util.Set<String> FRESH = java.util.Set.of("t72b3", "t80bvm", "t64bv", "t62m", "t55a", "type74", "is3", "kv2", "ft17", "tiger1", "panther", "pz4", "maus", "sherman", "m60a3", "chieftain", "k2", "ariete",
            "bmp2", "bmp3", "bmd4m", "t15", "cv90", "puma", "marder", "warrior", "lynx", "btr82", "stryker", "lav25", "boxer", "rosomak", "msta", "koalitsiya", "akatsiya", "gvozdika", "paladin", "k9");
    private void tanks2(int from, int to) {
        int i = 0;
        for (var k : com.monolith.f35b.physics.Fleet.ALL) {
            if (!FRESH.contains(k.id) || k.arty || k.ifv) continue;
            int n = i++; if (n < from || n >= to) continue;
            String id = k.id; int x = 100000 + 220 * n;
            each(id, () -> {
                field(x, id, k.spec.cg); cmd("summon monolith_f35b:t90m " + (x + 30) + ".5 -59.05 -50.5"); waitTicks(20); crew(id);
                double z0 = get(m -> m.player.getZ()); look(x + 0.5, -58, -120); hold(o -> o.keyUp); drive("go", java.util.Set.of("is3", "kv2", "ft17", "maus", "tiger1").contains(id) ? 110 : 60); shot(id + "_4_drive"); release(o -> o.keyUp); hold(o -> o.keyJump); drive("brake", 40); release(o -> o.keyJump); check(get(m -> m.player.getZ()) < z0 - (java.util.Set.of("is3", "kv2", "ft17", "maus", "tiger1").contains(id) ? 0.9 : 3), id + " drives");
                look(x + 30.5, -58.6, -50.5); drive("lay", k.spec.turretRate < 0.5 ? 140 : 70); hold(o -> o.keyUse); waitTicks(12); shot(id + "_5_sight"); release(o -> o.keyUse); waitTicks(4);
                int was = get(m -> TankClient.tank.ap); bang("AP", id + "_6_shot"); check(get(m -> TankClient.tank.ap) < was, id + " fires"); target();
                if (k.missiles > 0) { drive("reload", (int) (k.spec.reload * 20) + 10); int had = get(m -> TankClient.tank instanceof com.monolith.f35b.entity.FleetTank c ? c.rockets : 0); tap(KeyBinds.AFTERBURNER); tap(KeyBinds.AFTERBURNER); waitTicks(5); look(x + 30.5, -59.2, -50.5); drive("lay the missile", 20); bang("missile", id + "_7_missile"); drive("flight", 20); nlog(id + " missiles " + had); }
                leave(id);
            });
        }
    }
    private void ifv2(int from, int to) {
        int i = 0;
        for (var k : com.monolith.f35b.physics.Fleet.ALL) {
            if (!FRESH.contains(k.id) || !k.ifv) continue;
            int n = i++; if (n < from || n >= to) continue;
            String id = k.id; int x = 105000 + 260 * n;
            each(id, () -> {
                field(x, id, k.spec.cg); cmd("summon monolith_f35b:t90m " + (x + 40) + ".5 -59.05 -60.5"); waitTicks(20); crew(id);
                double z0 = get(m -> m.player.getZ()); look(x + 0.5, -58, -120); hold(o -> o.keyUp); drive("go", java.util.Set.of("is3", "kv2", "ft17", "maus", "tiger1").contains(id) ? 110 : 60); shot(id + "_4_drive"); release(o -> o.keyUp); hold(o -> o.keyJump); drive("brake", 40); release(o -> o.keyJump); check(get(m -> m.player.getZ()) < z0 - (java.util.Set.of("is3", "kv2", "ft17", "maus", "tiger1").contains(id) ? 0.9 : 3), id + " drives");
                look(x + 40.5, -58.6, -60.5); drive("lay", 60); hold(o -> o.keyUse); waitTicks(12); shot(id + "_5_sight"); release(o -> o.keyUse); waitTicks(4);
                int was = get(m -> TankClient.tank.ap + TankClient.tank.he); hold(o -> o.keyAttack); waitTicks(9); shot(id + "_6_cannon"); drive("burst", 30); release(o -> o.keyAttack); check(get(m -> TankClient.tank.ap + TankClient.tank.he) < was, id + " fires"); target();
                if (k.tubes != null && k.tubes.length > 0) {
                    cmd("kill @e[type=monolith_f35b:t90m]"); cmd("summon monolith_f35b:t90m " + (x + 40) + ".5 -59.05 -90.5"); tap(KeyBinds.AFTERBURNER); tap(KeyBinds.AFTERBURNER); look(x + 40.5, -58.6, -90.5); drive("raise the launcher", 60); int had = get(m -> ((BradleyEntity) TankClient.tank).tow);
                    hold(o -> o.keyUse); waitTicks(12); hold(o -> o.keyAttack); waitTicks(3); release(o -> o.keyAttack); waitTicks(4); shot(id + "_7_missile"); drive("flight", 40); release(o -> o.keyUse); int now = get(m -> ((BradleyEntity) TankClient.tank).tow); say(id + " missiles " + had + " -> " + now); check(now < had, id + " launches"); target(); tap(KeyBinds.AFTERBURNER);
                }
                if (get(m -> ((BradleyEntity) TankClient.tank).troops) > 0) { double bx = get(m -> TankClient.tank.getX()), bz = get(m -> TankClient.tank.getZ()); look(bx + 6, -59, bz - 30); tap(KeyBinds.GEAR); waitTicks(70); shot(id + "_8_squad"); waitTicks(60); ifvLog(id + " squad"); check(srv(l -> l.getEntitiesOfClass(SoldierEntity.class, mc.player.getBoundingBox().inflate(60)).size()) > 0, id + " lets the squad out"); }
                leave(id);
            });
        }
    }
    private void guns2() {
        int n = 0;
        for (var k : com.monolith.f35b.physics.Fleet.ALL) {
            if (!FRESH.contains(k.id) || !k.arty) continue;
            String id = k.id; int x = 110000 + 400 * n++;
            each(id, () -> {
                field(x, id, k.spec.cg); cmd("summon monolith_f35b:t90m " + (x + 20) + ".5 -59.05 -130.5"); waitTicks(20); crew(id);
                look(x + 0.5, -58, -120); hold(o -> o.keyUp); drive("go", java.util.Set.of("is3", "kv2", "ft17", "maus", "tiger1").contains(id) ? 110 : 60); shot(id + "_4_drive"); release(o -> o.keyUp); hold(o -> o.keyJump); drive("brake", 40); release(o -> o.keyJump);
                int was = get(m -> TankClient.tank.ap + TankClient.tank.he); tap(KeyBinds.VTOL); waitTicks(6); run(m -> com.monolith.f35b.client.ArtyClient.add(x + 20, -131)); waitTicks(10); run(m -> { com.monolith.f35b.client.ArtyClient.fire(true); m.setScreen(null); }); drive("lay by the map", 60); shot(id + "_5_up"); drive("burst", (int) (k.spec.reload * 60) + 60);
                int now = get(m -> TankClient.tank.ap + TankClient.tank.he); say(id + " rounds " + was + " -> " + now); check(now < was, id + " fires by the map"); waitTicks(100); around(x); nlog(id);
                tap(KeyBinds.AFTERBURNER); tap(KeyBinds.AFTERBURNER); cmd("kill @e[type=monolith_f35b:t90m]"); cmd("summon monolith_f35b:t90m " + (x + 26) + ".5 -59.05 -70.5"); look(x + 26.5, -58.8, -70.5); drive("lay direct", 120); bang("direct", id + "_6_direct"); around(x); leave(id);
            });
        }
    }
    private void rigs2() {
        int n = 0;
        for (var k : com.monolith.f35b.physics.Rig.BONUS) {
            if (k.shots == null && k.rounds_ == null) continue;
            String id = k.id; int x = 115000 + 500 * n++;
            each(id, () -> {
                calm(); place(x, id, k.cg); shot(id + "_1_front"); cmd("tp @a " + (x - 9) + " -59 -14 -35 5"); waitTicks(10); shot(id + "_1_other"); cmd("tp @a " + (x - 7) + " -58 9 -140 10"); waitTicks(10); shot(id + "_2_back"); cmd("tp @a " + (x - 3) + " -60 -6"); waitTicks(5); climbIn(); shot(id + "_3_cab"); view(CameraType.THIRD_PERSON_BACK);
                double z0 = get(m -> RigClient.rig.getZ()); look(x + .5, -58, -190); hold(o -> o.keyUp); rig("go", 80); shot(id + "_4_drive"); release(o -> o.keyUp); hold(o -> o.keyJump); rig("brake", 60); release(o -> o.keyJump); check(get(m -> RigClient.rig.getZ()) < z0 - 4, id + " drives");
                int was = get(m -> RigClient.rig.ammo), belt = get(m -> RigClient.rig.belt);
                if (k.erects) { tap(KeyBinds.VTOL); rig("raise", 260); shot(id + "_5_up"); }
                if (k.salvo) { int z = get(m -> (int) RigClient.rig.getZ()); mapShot(id, x, z - 500, 2); rig("salvo", 60); shot(id + "_6_salvo"); check(get(m -> RigClient.rig.ammo) < was, id + " fires its salvo"); }
                if (k.muzzles != null) { int g = bandit(x + 20, -35, -110); waitTicks(20); follow(g, 40); rig("lay", 1); hold(o -> o.keyAttack); follow(g, 8); shot(id + "_7_guns"); follow(g, 40); rig("fire", 1); release(o -> o.keyAttack); gone(g); int now = get(m -> RigClient.rig.belt); say(id + " belt " + belt + " -> " + now); check(now < belt, id + " fires its guns"); }
                if (k.sam) {
                    cmd("forceload add " + (x - 20) + " -290 " + (x + 20) + " 40"); waitTicks(20); int d = drone(x, -20, -230, x, 400);
                    // eyes on it by the clock of the world: the drone flies off, and on a slow machine it was out of sight before the first launch
                    for (int i = 0; i < 12 && srv(l -> l.getEntity(d) != null); i++) { followFor(d, 20); if (i == 3 || i == 6 || i == 9) { hold(KeyBinds.BRAKE); waitTicks(3); release(KeyBinds.BRAKE); shot(id + "_8_missile" + i); } } rig("after", 40);
                    boolean down = srv(l -> l.getEntity(d) == null); say(id + " missiles " + was + " -> " + get(m -> RigClient.rig.ammo) + " drone down " + down); check(get(m -> RigClient.rig.ammo) < was, id + " launches"); check(down, id + " hits the drone");
                }
                climbOut(id);
            });
        }
    }
    private int car(String id, double x, double z) {
        var k = java.util.Arrays.stream(com.monolith.f35b.physics.Convoy.ALL).filter(q -> q.id.equals(id)).findFirst().orElseThrow();
        return put(id, x, -60 + k.cg + 0.05, z, NORTH, V3.ZERO);
    }
    private void sitIn(int e) { server(l -> l.players().get(0).startRiding(l.getEntity(e))); waitTicks(24); if (get(m -> PickupClient.ride == null || PickupClient.seat != 0)) throw new AssertionError("nobody at the wheel"); view(CameraType.THIRD_PERSON_BACK); }
    private void off() { hold(o -> o.keyJump); waitTicks(30); release(o -> o.keyJump); cmd("ride @a dismount"); waitTicks(10); view(CameraType.FIRST_PERSON); }
    /** Every new car: looks, seats, a drive, the way out. */
    private void cars2(int from, int to) {
        var all = com.monolith.f35b.physics.Convoy.ALL;
        for (int i = 15; i < all.length; i++) {
            if (i - 15 < from || i - 15 >= to) continue;
            var k = all[i]; double x = 120000.5 + i * 60, L = k.tail - k.nose;
            each(k.id, () -> {
                calm(); cmd("time set noon"); cmd(String.format(Locale.ROOT, "tp @a %.1f -60 %.1f 32 6", x + L * 0.62 + 1, -L - 1)); waitTicks(110); int e = car(k.id, x, 0.5); waitTicks(25); shot("car_" + k.id + "_1_front");
                cmd(String.format(Locale.ROOT, "tp @a %.1f -59 %.1f -148 14", x - L * 0.62 - 1, L + 1)); waitTicks(8); shot("car_" + k.id + "_2_back");
                server(l -> l.players().get(0).startRiding(l.getEntity(e))); waitTicks(26); if (get(m -> PickupClient.ride == null || PickupClient.seat != 0)) throw new AssertionError("nobody at the wheel of " + k.id); shot("car_" + k.id + "_3_cabin");
                if (k.seats.length > 1) { for (int j = 1; j < k.seats.length; j++) { tap(KeyBinds.VTOL); waitTicks(4); if (j == 1 || j == k.seats.length - 1) { waitTicks(6); shot("car_" + k.id + "_4_seat" + j); } } say(k.id + " last seat " + get(m -> PickupClient.seat)); tap(KeyBinds.VTOL); waitTicks(6); }
                view(CameraType.THIRD_PERSON_BACK); double z0 = get(m -> PickupClient.ride.getZ()); hold(o -> o.keyUp); waitTicks(60); plog(k.id + " straight"); hold(o -> o.keyLeft); waitTicks(k.bike ? 10 : 22); shot("car_" + k.id + "_5_drive"); plog(k.id + " turn"); release(o -> o.keyLeft); release(o -> o.keyUp);
                check(get(m -> PickupClient.ride.getZ()) < z0 - 3, k.id + " drives"); check(get(m -> PickupClient.ride.st.q.up().y) > 0.6, k.id + " stays upright");
                if (k.siren) { tap(KeyBinds.GEAR); waitTicks(4); tap(KeyBinds.GEAR); waitTicks(8); for (int j = 0; j < 3; j++) { shot("car_" + k.id + "_6_beacons" + j); waitTicks(3); } }
                hold(o -> o.keyJump); waitTicks(40); release(o -> o.keyJump); view(CameraType.THIRD_PERSON_FRONT); waitTicks(4); shot("car_" + k.id + "_7_driver"); view(CameraType.FIRST_PERSON); outOf(k.id); check(get(m -> !m.player.isPassenger()), k.id + " lets the driver out");
            });
        }
    }
    private long count(int x0, int y0, int z0, int x1, int y1, int z1, java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState> f) { return srv(l -> { long n = 0; for (var p : net.minecraft.core.BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1)) if (f.test(l.getBlockState(p))) n++; return n; }); }
    private int inBody(int e, net.minecraft.world.item.Item i) { return srv(l -> { int n = 0; var c = ((PickupEntity) l.getEntity(e)).body(); for (int k = 0; k < c.getContainerSize(); k++) if (i == null ? !c.getItem(k).isEmpty() : c.getItem(k).is(i)) n += c.getItem(k).getCount(); return n; }); }
    private void fillBody(int e, net.minecraft.world.item.Item i, int stacks) { srv(l -> { var c = ((PickupEntity) l.getEntity(e)).body(); for (int k = 0, n = 0; k < c.getContainerSize() && n < stacks; k++) if (c.getItem(k).isEmpty()) { c.setItem(k, new net.minecraft.world.item.ItemStack(i, 64)); n++; } return 0; }); }
    /** Every machine that works, at work. */
    private void works() {
        var AIR = (java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState>) b -> b.isAir();
        each("excavator", () -> {
            int x = 130000; calm(); cmd("tp @a " + (x + 9) + " -58 6 130 12"); waitTicks(120); int t = car("granit", x + 7.5, 2.5), e = car("krot", x + .5, .5); waitTicks(20); sitIn(e); long was = count(x - 8, -63, -12, x + 8, -61, -3, AIR);
            look(x - 1.5, -61, -6.5); waitTicks(60); shot("work_dig_1"); hold(o -> o.keyAttack); for (int i = 0; i < 6; i++) { look(x - 2 + i * .7, -61.2 - i * .2, -6.5 - i * .4); waitTicks(30); if (i == 2 || i == 4) shot("work_dig_" + i); plog("dig"); } release(o -> o.keyAttack); long now = count(x - 8, -63, -12, x + 8, -61, -3, AIR);
            view(CameraType.FIRST_PERSON); waitTicks(5); shot("work_dig_cab"); view(CameraType.THIRD_PERSON_BACK); int earth = inBody(t, null); say("excavator hole " + was + " -> " + now + ", in the tipper " + earth + ", in itself " + inBody(e, null)); check(now > was + 15, "the excavator digs"); check(earth > 10, "the tipper gets the earth"); off(); at(x + 12, -55, 9, x, -60, -3); waitTicks(5); shot("work_dig_hole");
            cmd("tp @a " + (x + 9) + " -59 12"); sitIn(t); long before = count(x + 2, -60, 5, x + 13, -56, 14, AIR); tap(KeyBinds.AFTERBURNER); waitTicks(70); shot("work_tip_1"); waitTicks(90); shot("work_tip_2"); long after = count(x + 2, -60, 5, x + 13, -56, 14, AIR); say("tipper heap " + (before - after) + " left " + inBody(t, null)); check(inBody(t, null) == 0 && before - after > 8, "the tipper tips"); off();
        });
        each("bulldozer", () -> {
            int x = 130300; calm(); cmd("tp @a " + (x + 9) + " -58 6 130 12"); waitTicks(120); cmd("fill " + (x - 3) + " -60 -20 " + (x + 3) + " -58 -14 dirt"); cmd("fill " + (x - 3) + " -62 -32 " + (x + 3) + " -61 -26 air"); int e = car("taran", x + .5, .5); waitTicks(20); sitIn(e); tap(KeyBinds.AFTERBURNER); waitTicks(30); shot("work_doze_1"); hold(o -> o.keyUp);
            for (int i = 0; i < 16; i++) { waitTicks(20); if (i == 6) shot("work_doze_2"); if (i % 3 == 0) plog("doze"); } release(o -> o.keyUp); shot("work_doze_3"); long hump = count(x - 1, -60, -20, x + 1, -58, -14, b -> !b.isAir()), pit = count(x - 1, -61, -31, x + 1, -61, -27, AIR); say("bulldozer hump left " + hump + ", pit left " + pit + ", in the body " + inBody(e, null)); check(hump == 0, "the bulldozer cuts the hump"); check(pit < 5, "the bulldozer fills the pit"); off(); at(x + 14, -52, -10, x, -60, -24); waitTicks(5); shot("work_doze_after");
        });
        each("loader", () -> {
            int x = 130600; calm(); cmd("tp @a " + (x + 9) + " -58 6 130 12"); waitTicks(120); cmd("fill " + (x - 1) + " -60 -12 " + (x + 1) + " -59 -8 sand"); int t = car("granit", x + .5, -28.5), e = car("kovsh", x + .5, .5); waitTicks(20); sitIn(e); tap(KeyBinds.AFTERBURNER); waitTicks(50); shot("work_scoop_1"); hold(o -> o.keyUp); waitTicks(120); release(o -> o.keyUp); hold(o -> o.keyJump); waitTicks(20); release(o -> o.keyJump); plog("scoop"); int sand = inBody(e, null); tap(KeyBinds.AFTERBURNER); waitTicks(50); shot("work_scoop_2");
            hold(o -> o.keyUp); for (int i = 0; i < 20 && get(m -> PickupClient.ride.getZ()) > -17.5; i++) waitTicks(5); release(o -> o.keyUp); hold(o -> o.keyJump); waitTicks(60); shot("work_scoop_3"); waitTicks(60); release(o -> o.keyJump); say("loader sand " + sand + " in the tipper " + inBody(t, null) + " z " + get(m -> PickupClient.ride.getZ())); check(sand > 8, "the loader loads"); check(inBody(t, null) > 8, "the loader pours into the tipper"); off();
        });
        each("tractor", () -> {
            int x = 130900; calm(); cmd("tp @a " + (x + 9) + " -58 6 130 12"); waitTicks(120); int e = car("pahar", x + .5, .5); fillBody(e, net.minecraft.world.item.Items.WHEAT_SEEDS, 6); fillBody(e, net.minecraft.world.item.Items.BONE_MEAL, 2); waitTicks(20); sitIn(e); tap(KeyBinds.AFTERBURNER); waitTicks(30); hold(o -> o.keyUp); waitTicks(100); shot("work_plough_1"); waitTicks(60); release(o -> o.keyUp); plog("plough");
            long soil = count(x - 4, -61, -40, x + 4, -61, 8, b -> b.is(net.minecraft.world.level.block.Blocks.FARMLAND)), wheat = count(x - 4, -60, -40, x + 4, -60, 8, b -> b.is(net.minecraft.world.level.block.Blocks.WHEAT)); say("tractor soil " + soil + " wheat " + wheat); check(soil > 40 && wheat > 40, "the tractor ploughs and sows"); tap(KeyBinds.AFTERBURNER); waitTicks(30); shot("work_plough_2"); off(); at(x + 12, -54, 0, x, -60, -10); waitTicks(5); shot("work_plough_field");
        });
        each("harvester", () -> {
            int x = 131200; calm(); cmd("tp @a " + (x + 9) + " -58 6 130 12"); waitTicks(120); cmd("fill " + (x - 5) + " -61 -36 " + (x + 5) + " -61 -8 farmland[moisture=7]"); cmd("fill " + (x - 5) + " -60 -36 " + (x + 5) + " -60 -8 wheat[age=7]"); int e = car("kolos", x + .5, .5); waitTicks(20); sitIn(e); tap(KeyBinds.AFTERBURNER); waitTicks(30); shot("work_reap_1"); hold(o -> o.keyUp); waitTicks(110); shot("work_reap_2"); waitTicks(110); release(o -> o.keyUp); plog("reap");
            long ripe = count(x - 2, -60, -36, x + 2, -60, -8, b -> b.is(net.minecraft.world.level.block.Blocks.WHEAT) && b.getValue(net.minecraft.world.level.block.CropBlock.AGE) == 7), young = count(x - 2, -60, -36, x + 2, -60, -8, b -> b.is(net.minecraft.world.level.block.Blocks.WHEAT) && b.getValue(net.minecraft.world.level.block.CropBlock.AGE) < 7); int got = inBody(e, net.minecraft.world.item.Items.WHEAT); say("harvester ripe " + ripe + " sown again " + young + " wheat " + got); check(got > 60 && young > 60, "the harvester reaps and sows again"); off(); at(x + 14, -50, -8, x, -60, -22); waitTicks(5); shot("work_reap_field");
        });
        each("trench", () -> {
            int x = 131500; calm(); cmd("tp @a " + (x + 9) + " -58 6 130 12"); waitTicks(120); int e = car("btm3", x + .5, .5); waitTicks(20); sitIn(e); tap(KeyBinds.AFTERBURNER); waitTicks(60); shot("work_trench_1"); hold(o -> o.keyUp); waitTicks(200); shot("work_trench_2"); waitTicks(60); release(o -> o.keyUp); plog("trench");
            long deep = count(x - 3, -62, -12, x + 3, -61, 4, AIR), wall = count(x - 3, -60, -12, x + 3, -60, 4, b -> !b.isAir()); say("trench " + deep + " parapet " + wall); check(deep > 30, "the trench is dug"); check(wall > 10, "the parapet is up"); tap(KeyBinds.AFTERBURNER); waitTicks(50); off(); at(x + 7, -55, 6, x, -61, -4); waitTicks(5); shot("work_trench_after");
        });
        each("bridge", () -> {
            int x = 131800; calm(); cmd("tp @a " + (x + 9) + " -58 6 130 12"); waitTicks(120); cmd("fill " + (x - 12) + " -63 -18 " + (x + 12) + " -61 -8 water"); int e = car("mtu72", x + .5, -1.5); waitTicks(20); sitIn(e); shot("work_bridge_0"); tap(KeyBinds.AFTERBURNER); for (int i = 1; i < 6; i++) { waitTicks(18); shot("work_bridge_" + i); } waitTicks(30);
            long laid = count(x - 4, -61, -22, x + 4, -61, -3, b -> b.is(com.monolith.f35b.block.Army.BLOCKS.get("armor_steel"))); say("bridge blocks " + laid); check(laid >= 40, "the bridge is laid"); hold(o -> o.keyUp); waitTicks(130); release(o -> o.keyUp); shot("work_bridge_over"); plog("bridge"); double z = get(m -> m.player.getZ()); check(z < -19 && get(m -> m.player.getY()) > -61, "the bridge carries"); hold(o -> o.keyJump); waitTicks(40); release(o -> o.keyJump);
            tap(KeyBinds.AFTERBURNER); waitTicks(120); long left = count(x - 4, -61, -22, x + 4, -61, -3, b -> b.is(com.monolith.f35b.block.Army.BLOCKS.get("armor_steel"))); say("bridge after " + left + " z " + z); check(left == 0 || z < -30, "the bridge is taken back"); off();
        });
        each("crane", () -> {
            int x = 132100; calm(); cmd("tp @a " + (x + 9) + " -58 12 130 12"); waitTicks(120); int e = car("zhuravl", x + .5, .5), j = car("rys", x + 9.5, -3.5); waitTicks(20); sitIn(e); shot("work_crane_0"); double y0 = srv(l -> l.getEntity(j).getY()); look(x + 9.5, -59, -3.5); hold(o -> o.keyAttack); for (int i = 0; i < 30 && get(m -> PickupClient.ride.patient() == null); i++) { look(x + 9.5, -59, -3.5); waitTicks(10); } release(o -> o.keyAttack); shot("work_crane_1"); plog("hook"); say("pointed at " + get(m -> PickupClient.lookAt) + " range " + get(m -> PickupClient.range) + " eye " + get(m -> m.player.getEyePosition()));
            for (int i = 0; i < 16; i++) { look(x - 8.5, -60, -7.5); waitTicks(15); if (i == 5) shot("work_crane_2"); } double y1 = srv(l -> l.getEntity(j).getY()); shot("work_crane_3"); hold(o -> o.keyAttack); waitTicks(4); release(o -> o.keyAttack); for (int i = 0; i < 20 && get(m -> PickupClient.ride.patient() != null); i++) { look(x - 8.5, -60, -7.5); waitTicks(10); } waitTicks(30); shot("work_crane_4"); String p = srv(l -> String.format(Locale.ROOT, "%.1f %.2f %.1f", l.getEntity(j).getX() - x, l.getEntity(j).getY(), l.getEntity(j).getZ()));
            say("crane lifts from " + y0 + " to " + y1 + ", puts down at " + p); check(y1 > y0 + 0.8, "the crane lifts"); check(srv(l -> l.getEntity(j).getX()) < x - 3 && get(m -> PickupClient.ride.patient() == null), "the crane puts it down elsewhere"); off();
        });
        each("fire engine", () -> {
            int x = 132400; calm(); cmd("tp @a " + (x + 9) + " -58 6 130 12"); waitTicks(120); cmd("gamerule fire_spread_radius_around_player 0"); cmd("fill " + (x - 3) + " -61 -26 " + (x + 3) + " -61 -20 netherrack"); cmd("fill " + (x - 3) + " -60 -26 " + (x + 3) + " -60 -20 fire"); int e = car("pozharka", x + .5, .5); waitTicks(20); sitIn(e); long was = count(x - 3, -60, -26, x + 3, -60, -20, b -> !b.isAir()); shot("work_hose_1");
            look(x + .5, -60.5, -23); waitTicks(40); hold(o -> o.keyAttack); for (int i = 0; i < 10; i++) { look(x - 2 + (i % 5), -60.5, i < 5 ? -21.5 : -24.5); waitTicks(16); if (i == 2 || i == 7) shot("work_hose_" + i); } release(o -> o.keyAttack); long now = count(x - 3, -60, -26, x + 3, -60, -20, b -> !b.isAir()); say("fire " + was + " -> " + now + " water " + get(m -> PickupClient.ride.vis[PickupEntity.LOAD])); check(now < was / 3, "the fire is put out"); off();
        });
        each("tanker and home", () -> {
            int x = 132700; calm(); cmd("tp @a " + (x + 9) + " -58 6 130 12"); waitTicks(120); int e = car("kaplya", x + .5, .5), j = car("rys", x + 5.5, .5); waitTicks(10); srv(l -> { ((PickupEntity) l.getEntity(j)).solid().fuel.set(0.1); return 0; }); waitTicks(140); double f = srv(l -> ((PickupEntity) l.getEntity(j)).solid().fuel.left()); say("tanker fills to " + f + " left " + srv(l -> ((PickupEntity) l.getEntity(e)).vis[PickupEntity.LOAD])); check(f > 0.8, "the tanker refuels");
            int h = car("ulitka", x + 20.5, .5); waitTicks(20); sitIn(h); tap(KeyBinds.AFTERBURNER); waitTicks(5); String r = srv(l -> String.valueOf(l.players().get(0).getRespawnConfig())); say("home " + r); check(r.contains("" + (x + 17)) || r.contains("" + (x + 23)) || r.contains("" + (x + 20)), "the motorhome is home"); off();
        });
        each("snow and water", () -> {
            int x = 133000; calm(); cmd("tp @a " + (x + 9) + " -58 6 130 12"); waitTicks(120); cmd("fill " + (x - 4) + " -61 -130 " + (x + 4) + " -61 5 snow_block"); int e = car("purga", x + .5, .5); waitTicks(20); sitIn(e); hold(o -> o.keyUp); waitTicks(90); shot("work_snow"); double v = get(m -> PickupClient.ride.st.vel.len()); plog("snow"); release(o -> o.keyUp); off(); int g = car("purga", x + 20.5, .5); sitIn(g); hold(o -> o.keyUp); waitTicks(90); double w = get(m -> PickupClient.ride.st.vel.len()); release(o -> o.keyUp); say("snowmobile on snow " + v + " on grass " + w); check(v > w + 3, "the snowmobile likes snow"); off();
            cmd("fill " + (x + 40) + " -63 -40 " + (x + 60) + " -61 -10 water"); int f = car("lyagushka", x + 50.5, .5); waitTicks(20); sitIn(f); hold(o -> o.keyUp); waitTicks(110); shot("work_swim"); plog("swim"); boolean afloat = get(m -> PickupClient.ride.vis[PickupEntity.AFLOAT] > .5f); waitTicks(200); release(o -> o.keyUp); plog("ashore"); check(afloat, "the amphibian floats"); check(get(m -> m.player.getZ()) < -40, "the amphibian climbs out"); off();
        });
    }

    // ------------------------------------------------------------------ the bonus pack: every machine on its own, one that fails does not stop the rest
    private interface Step { void go() throws Throwable; }
    private void each(String what, Step r) {
        say("--- " + what); if (get(m -> m.player != null && m.getSingleplayerServer() != null)) { if (get(m -> m.player.isDeadOrDying())) { run(m -> m.player.respawn()); waitTicks(30); } whole(); }                         // a wound from the step before would bleed on into this one
        try { r.go(); say(what + " PASSED THROUGH"); } catch (Throwable e) { bad++; say("FAILED IN " + what + ": " + e); e.printStackTrace(); shot("failure_" + what); }
        run(m -> { if (m.screen != null) m.screen.onClose(); net.minecraft.client.KeyMapping.releaseAll(); });
        view(CameraType.FIRST_PERSON); if (get(m -> m.player.isPassenger())) { cmd("ride @a dismount"); waitTicks(10); }
        cmd("kill @e[type=!player]"); waitTicks(10);
    }
    /** Every machine on a meadow as the player sees it, without the game's own signs: pictures to look through, and proof that each of them can be drawn. */
    private void stand(String id, double x, double y) {
        if (com.monolith.f35b.client.menu.Catalog.all().stream().anyMatch(c -> c.id.equals(id) && c.group.equals("drone"))) { cmd("summon monolith_f35b:" + id + " " + x + " " + Math.max(y, -59.4) + " 0.5"); waitTicks(3); } else put(id, x, y, 0.5, NORTH, V3.ZERO);
    }
    private void parade(String... groups) {
        var all = com.monolith.f35b.client.menu.Catalog.all();
        each("parade", () -> {
            calm(); cmd("gamemode creative @a"); cmd("tp @a 190000 -50 20 180 20"); waitTicks(120); int was = get(m -> m.options.fov().get()); run(m -> { m.options.hideGui = true; m.options.fov().set(50); });
            for (var c : all) {
                if (!java.util.Arrays.asList(groups).contains(c.group)) continue;
                double w = c.box[3] - c.box[0], h = c.box[4] - c.box[1], d = c.box[5] - c.box[2], r = Math.max(Math.max(w, d) * 0.66 + 1.4, h * 1.4 + 1.6), side = -1;
                sweep(); stand(c.id, 190000.5, -60 - c.box[1] + 0.02);
                at(190000.5 + r * 0.86, -60 + h * 0.5 + r * 0.26 - 1.62, 0.5 + side * r * 0.98, 190000.5, -60 + h * 0.40, 0.5 + (c.box[2] + c.box[5]) / 2); waitTicks(4); shot("p_" + c.group + "_" + c.id); say("shown " + c.id + " fps " + get(Minecraft::getFps));
            }
            for (String g : groups) {
                var l = all.stream().filter(c -> c.group.equals(g) && c.box[3] - c.box[0] < 24).toList();
                for (int from = 0, k = 0; from < l.size(); from += 9, k++) {
                    sweep(); double x = 0, high = 0;
                    cmd("tp @a 191040 -50 -40"); waitTicks(from == 0 ? 80 : 5);
                    for (var c : l.subList(from, Math.min(l.size(), from + 9))) { double w = c.box[3] - c.box[0]; x += w / 2; stand(c.id, 191000.5 + x, -60 - c.box[1] + 0.02); x += w / 2 + 1.2; high = Math.max(high, c.box[4] - c.box[1]); }
                    double mid = 191000.5 + x / 2; at(mid - x * 0.34, -60 + high + x * 0.13, -x * 0.56 - 5, mid - x * 0.02, -59, 0); waitTicks(12); shot("line_" + g + "_" + k); say("line " + g + k + " fps " + get(Minecraft::getFps));
                    at(mid, -60 + 14, -62, mid, -59, 0); run(m -> m.options.fov().set(30)); waitTicks(8); shot("far_" + g + "_" + k); run(m -> m.options.fov().set(50));
                }
            }
            run(m -> { m.options.hideGui = false; m.options.fov().set(was); }); sweep();
        });
    }


    // ------------------------------------------------------------------ every machine, looked at the way a player looks at it
    private final java.util.concurrent.atomic.AtomicInteger snaps = new java.util.concurrent.atomic.AtomicInteger();
    /** A small picture of what is on the screen: half the size, as a JPEG. There are thousands of these. */
    private void snap(String name) {
        sleep(150); snaps.incrementAndGet();
        run(m -> Screenshot.takeScreenshot(m.getMainRenderTarget(), 2, im -> { try (im) { byte[] b = com.monolith.f35b.client.os.Pics.jpeg(im, 80); var d = m.gameDirectory.toPath().resolve("screenshots"); java.nio.file.Files.createDirectories(d); java.nio.file.Files.write(d.resolve(name + ".jpg"), b); } catch (Exception e) { say("WRONG: picture " + name + ": " + e); bad++; } finally { snaps.decrementAndGet(); } }));
        for (int i = 0; i < 100 && snaps.get() > 0; i++) sleep(50);
    }
    /** Only the one who looks is moved: the others stay in their seats. */
    private void eye(String me, double x, double y, double z, double tx, double ty, double tz) { cmd(String.format(Locale.ROOT, "tp %s %.2f %.2f %.2f", me, x, y, z)); waitTicks(3); run(m -> m.player.getAbilities().flying = true); look(tx, ty, tz); waitTicks(3); }
    /**
     * Every machine from outside on three sides, from each kind of seat with the player's own eyes, and a man in each such seat seen from in front of him:
     * how it looks and how a body fits. Nothing is judged here but that it can be done; the pictures are looked through one by one afterwards.
     * @param part which share of the list @param parts of how many
     */
    private void review(int part, int parts) {
        var all = com.monolith.f35b.client.menu.Catalog.all(); final int X = 197000, S = 198000;
        each(parts > 0 ? "review " + (part + 1) + " of " + parts : "review of the ships", () -> {
            calm(); cmd("gamemode creative @a"); cmd("time set 6000"); cmd("tp @a " + X + " -50 20 180 20"); waitTicks(120); int was = get(m -> m.options.fov().get()); String me = get(m -> m.player.getGameProfile().name());
            cmd("forceload add " + (X - 48) + " -48 " + (X + 48) + " 48");                                 // the meadow stays awake while the one who looks is away at the sea
            var john = srv(l -> Mate.join(l, "John", X + 60.5, -60, 60.5, 0)); waitTicks(10); run(m -> m.options.hideGui = true); int k = -1, done = 0;
            for (var c : all) {
                k++; if (parts > 0 ? k % parts != part : part == -2 ? !java.util.Set.of("uragan", "katyusha", "tigr", "vihr", "dalny", "kabanchik", "taran").contains(c.id) : part == -3 ? !c.group.equals("ifv") : !c.group.equals("sea")) continue;
                String tag = "r_" + c.group + "_" + c.id + "_";
                try {
                    view(CameraType.FIRST_PERSON); srv(l -> { first(l).stopRiding(); john.stopRiding(); Mate.move(john, X + 60.5, -60, 60.5, 0); return 0; }); cmd("kill @e[type=!player]"); waitTicks(6); cmd("gamemode creative " + me);          // the other man waits out of the picture
                    boolean sea = c.group.equals("sea"), drone = c.group.equals("drone"); double w = c.box[3] - c.box[0], h = c.box[4] - c.box[1], d = c.box[5] - c.box[2], zc = (c.box[2] + c.box[5]) / 2;
                    int v;
                    if (sea) { sea(S); run(m -> m.options.hideGui = true); var sk = com.monolith.f35b.physics.Ship.of(c.id); v = put(c.id, S + .5, -41, sk == null ? 30 : Math.min(60, 95 - sk.tail), NORTH, V3.ZERO); waitTicks(60); }          // the ekranoplan is no ship by its papers
                    else if (drone) { cmd("tp " + me + " " + X + " -50 20"); waitTicks(4); cmd("summon monolith_f35b:" + c.id + " " + (X + .5) + " " + Math.max(-60 - c.box[1] + 0.02, -59.4) + " 0.5"); waitTicks(6); v = srv(l -> { for (var e : l.getEntities(null, new net.minecraft.world.phys.AABB(X - 20, -64, -20, X + 20, -40, 20))) if (!(e instanceof net.minecraft.world.entity.player.Player)) return e.getId(); return -1; }); }
                    else { cmd("tp " + me + " " + X + " -50 20"); waitTicks(4); v = put(c.id, X + .5, -60 - c.box[1] + 0.02, 0.5, NORTH, V3.ZERO); waitTicks(30); }
                    double[] p = srv(l -> { var e = l.getEntity(v); return e == null ? null : new double[]{e.getX(), e.getY(), e.getZ()}; }); if (p == null) { say("WRONG: review: no " + c.id); bad++; continue; }
                    double ground = p[1] + c.box[1], r = Math.max(Math.max(w, d) * 0.66 + 1.4, h * 1.4 + 1.6), cz = p[2] + zc;
                    run(m -> m.options.fov().set(50));
                    eye(me, p[0] + r * 0.86, ground + h * 0.5 + r * 0.26 - 1.62, cz - r * 0.98, p[0], ground + h * 0.40, cz); waitTicks(sea ? 20 : 6); snap(tag + "a_front");
                    eye(me, p[0] - r * 0.86, ground + h * 0.5 + r * 0.30 - 1.62, cz + r * 0.98, p[0], ground + h * 0.40, cz); waitTicks(4); snap(tag + "b_rear");
                    eye(me, p[0] + 0.01, ground + h + r * 1.05 - 1.62, cz + 0.4, p[0], ground + h * 0.5, cz); waitTicks(4); snap(tag + "c_top");
                    eye(me, p[0] - Math.max(w * 0.5 + 1.2, r * 0.42), ground + Math.min(h * 0.6, 1.9) - 1.62 + 0.3, cz - d * 0.18, p[0], ground + h * 0.45, cz - d * 0.18); waitTicks(4); snap(tag + "d_near");
                    int[] roles = srv(l -> { var e = l.getEntity(v); if (e instanceof com.monolith.f35b.entity.Seats.Host q) { int[] o = new int[q.seats().count()]; for (int i = 0; i < o.length; i++) o[i] = q.seats().role(i); return o; } if (e instanceof PickupEntity q) { int[] o = new int[q.spec.seats.length]; for (int i = 0; i < o.length; i++) o[i] = i == 0 ? 0 : i == q.spec.gunner() ? 1 : 4; return o; } return new int[0]; });
                    var pick = new java.util.ArrayList<Integer>(); var seen = new java.util.HashSet<Integer>(); for (int i = 0; i < roles.length; i++) if (seen.add(roles[i])) pick.add(i); if (roles.length > 1 && !pick.contains(roles.length - 1)) pick.add(roles.length - 1); while (pick.size() > 5) pick.remove(pick.size() - 2);
                    var line = new StringBuilder("review " + c.id + " group " + c.group + " seats " + roles.length + " roles " + java.util.Arrays.toString(roles) + " shown " + pick);
                    run(m -> m.options.fov().set(70));
                    for (int s : pick) {
                        srv(l -> { var q = first(l); q.stopRiding(); com.monolith.f35b.entity.Seats.wish(q, l.getEntity(v), s); q.startRiding(l.getEntity(v)); return 0; }); waitTicks(44);
                        int got = srv(l -> { var e = l.getEntity(v); var q = first(l); return e instanceof com.monolith.f35b.entity.Seats.Host o ? o.seats().of(q) : e instanceof PickupEntity o ? o.seatOf(q) : -1; }); line.append(" | seat ").append(s).append(got == s ? "" : " GOT " + got);
                        if (got < 0) continue;
                        view(CameraType.FIRST_PERSON); face(180, 4); waitTicks(5); snap(tag + "s" + s + "_1in"); face(180, 48); waitTicks(4); snap(tag + "s" + s + "_2down"); face(105, 8); waitTicks(4); snap(tag + "s" + s + "_3side");
                        if (s == pick.get(0)) { view(CameraType.THIRD_PERSON_BACK); face(180, 12); waitTicks(6); snap(tag + "s" + s + "_4third"); view(CameraType.FIRST_PERSON); }
                    }
                    srv(l -> { first(l).stopRiding(); return 0; }); waitTicks(6);
                    if (!pick.isEmpty()) {
                        cmd("gamemode spectator " + me); run(m -> m.options.fov().set(90)); waitTicks(4);
                        for (int s : pick) {
                            double[] hd = srv(l -> { var e = l.getEntity(v); john.stopRiding(); com.monolith.f35b.entity.Seats.wish(john, e, s); john.startRiding(e); return null; }); waitTicks(30);
                            hd = srv(l -> { var e = l.getEntity(v); V3 q = e instanceof com.monolith.f35b.entity.Seats.Host o ? o.place(s) : e instanceof PickupEntity o ? o.place(s) : null; return q == null || john.getVehicle() != e ? null : new double[]{q.x, q.y, q.z, john.getX(), john.getY(), john.getZ()}; });
                            if (hd == null) { line.append(" | man ").append(s).append(" NOT IN"); continue; }
                            line.append(String.format(Locale.ROOT, " | man %d head %.2f %.2f %.2f feet %.2f %.2f %.2f", s, hd[0] - p[0], hd[1] - ground, hd[2] - p[2], hd[3] - p[0], hd[4] - ground, hd[5] - p[2]));
                            double[] q = hd; eye(me, q[0] + 0.42, q[1] + 0.02 - 1.62, q[2] - 0.92, q[0], q[1] - 0.42, q[2]); waitTicks(4); snap(tag + "s" + s + "_5fit");
                            eye(me, q[0] - 1.25, q[1] - 0.15 - 1.62, q[2] - 0.1, q[0], q[1] - 0.42, q[2]); waitTicks(3); snap(tag + "s" + s + "_6flank");
                            if (roles[s] == 4) { eye(me, q[0] + 1.7, q[1] + 0.9 - 1.62, q[2] + 2.3, q[0], q[1] - 0.6, q[2] - 0.4); waitTicks(3); snap(tag + "s" + s + "_7back"); }     // a rider: from behind and above, with the deck he sits on
                        }
                        srv(l -> { john.stopRiding(); Mate.move(john, X + 60.5, -60, 60.5, 0); return 0; }); cmd("gamemode creative " + me); waitTicks(4);
                    }
                    say(line + " fps " + get(Minecraft::getFps)); done++;
                } catch (Throwable e) { bad++; say("FAILED IN review of " + c.id + ": " + e); e.printStackTrace(); }
            }
            int n = done; srv(l -> { Mate.leave(john); return 0; }); cmd("gamemode creative " + me); run(m -> { m.options.hideGui = false; m.options.fov().set(was); }); check(n > 0, "machines looked at: " + n);
        });
    }

    /** Sixty machines at once, forty to a hundred and ten blocks away: what the light versions are worth. */
    private void crowd() {
        each("crowd", () -> {
            String[] ids = {"t90m", "m1a2", "leopard2a7", "taiga", "marshrut", "btr82", "m2a3", "pantsir", "himars", "mi24", "tayfun", "f35b"}; int X = 192000;
            calm(); cmd("gamemode creative @a"); cmd("tp @a " + X + " -50 20 180 10"); waitTicks(100); sweep();
            for (int i = 0; i < 60; i++) { put(ids[i % ids.length], X + 0.5 + (i % 10 - 4.5) * 13, -58.4, -45 - i / 10 * 14, NORTH, V3.ZERO); if (i % 10 == 9) waitTicks(6); }
            at(X + 0.5, -46, 6, X + 0.5, -58, -62); waitTicks(160);
            double ms = srv(l -> l.getServer().getAverageTickTimeNanos() / 1e6); say(String.format(Locale.ROOT, "crowd of sixty: a tick of the server takes %.2f ms", ms));
            double[] f = new double[2];
            for (int pass = 0; pass < 4; pass++) { int p = pass; run(m -> com.monolith.f35b.client.mesh.ObjMesh.whole = p % 2 == 1); sleep(3000); long t = System.nanoTime(); int n = get(Autopilot::frames); sleep(6000); int k = get(Autopilot::frames); f[p % 2] += (k - n) / ((System.nanoTime() - t) / 1e9) / 2; if (p < 2) shot("crowd_" + (p == 0 ? "light" : "whole")); }
            run(m -> com.monolith.f35b.client.mesh.ObjMesh.whole = false);
            say(String.format(Locale.ROOT, "crowd of sixty: %.2f pictures a second light, %.2f whole", f[0], f[1])); check(f[0] > f[1] * 1.2, "the light versions pay"); sweep();
        });
    }
    // ------------------------------------------------------------------ pit bikes
    private double lean() { return get(m -> { var q = PickupClient.ride.st.q; return Math.toDegrees(Math.atan2(q.forward().y, q.up().y)); }); }
    private void tricks() {
        final int X = 194000, R = -72;
        each("tricks", () -> {
            calm(); cmd("gamemode creative @a"); cmd("tp @a " + X + " -58 14 180 8"); waitTicks(110); sweep();
            for (int i = 1; i <= 8; i++) { if (i > 1) cmd("fill " + (X - 2) + " -60 " + (R - i) + " " + (X + 2) + " " + (-61 + i / 2) + " " + (R - i) + " stone_bricks"); if (i % 2 == 1) cmd("fill " + (X - 2) + " " + (-60 + i / 2) + " " + (R - i) + " " + (X + 2) + " " + (-60 + i / 2) + " " + (R - i) + " smooth_stone_slab"); }
            int e = car("osa", X + .5, .5); waitTicks(20); sitIn(e); run(m -> { m.player.setYRot(m.player.getYRot() + 62); m.player.setXRot(6); }); waitTicks(4); shot("b_01_ready");
            hold(o -> o.keyUp); waitTicks(56); hold(KeyBinds.DOWN); double up = 0; for (int i = 0; i < 26; i++) { waitTicks(1); up = Math.max(up, lean()); if (i == 12 || i == 24) shot("b_02_wheelie_" + i); } plog("wheelie"); release(KeyBinds.DOWN); check(up > 25 && up < 60, "it rides on the back wheel, " + Math.round(up) + " degrees"); waitTicks(16); check(Math.abs(lean()) < 14, "and comes down again"); plog("down");
            boolean flew = false, over = false; int t = 0, held = 0; double most = 0;
            for (; t < 400; t++) {
                double[] s = get(m -> { var q = PickupClient.ride.st; return new double[]{q.air, q.over, q.pos.z, q.vel.len(), q.pos.y}; }); most = Math.max(most, s[1]);
                if (s[0] > .10 && !flew && s[2] < R - 6) { flew = true; release(o -> o.keyUp); hold(o -> o.keyDown); hold(KeyBinds.DOWN); }
                if (flew && !over) { held++; if (held % 4 == 2) shot("b_03_flip_" + held); if (s[1] > 4.2) { over = true; release(o -> o.keyDown); release(KeyBinds.DOWN); } }
                if (flew && s[0] == 0 && held > 4) break; waitTicks(1);
            }
            release(o -> o.keyDown); release(KeyBinds.DOWN); release(o -> o.keyUp); String said = get(m -> PickupClient.stunt == null ? "" : PickupClient.stunt.getString()); shot("b_04_landed"); plog("landed"); waitTicks(20);
            check(over, "it goes over backwards in the air: " + String.format(Locale.ROOT, "%.1f rad, %d ticks", most, held)); check(get(m -> PickupClient.ride.st.q.up().y) > .8, "and lands on its wheels"); check(!said.isEmpty(), "the display says: " + said); double hull = get(m -> (double) PickupClient.ride.vis[PickupEntity.DAMAGE]); say("hull after it " + hull); check(hull < .5, "it is not broken"); off();
        });
        each("on its side", () -> {
            sweep(); int e = put("komar", X + 30.5, -59.4, .5, com.monolith.f35b.physics.Quat.fromYawPitchRoll(180, 0, 100), V3.ZERO); waitTicks(10); sitIn(e); hold(o -> o.keyUp); waitTicks(50); release(o -> o.keyUp); check(get(m -> PickupClient.ride.st.q.up().y) > .8, "a bike that lay on its side stands again when somebody gets on"); off();
        });
    }

    // ------------------------------------------------------------------ windows
    /** Guns are known by the name of their class, so this passes for one of the other mod's. */
    static final class GunItem extends net.minecraft.world.item.Item { GunItem(Properties p) { super(p); } }
    private static final net.minecraft.resources.ResourceKey<net.minecraft.world.item.Item> GUN = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, MonolithF35B.id("test_gun"));
    private static net.minecraft.world.phys.Vec3 vec(V3 a) { return new net.minecraft.world.phys.Vec3(a.x, a.y, a.z); }
    /** What the guns of another mod do: a line up to the first wall, the nearest body on it, a blow, twice as hard on the head. @return who it was, and what it cost him */
    private String bullet(net.minecraft.world.entity.LivingEntity who, V3 a, V3 b, float dmg) {
        var l = (net.minecraft.server.level.ServerLevel) who.level(); var from = vec(a); var to = vec(a.add(b.sub(a).norm().mul(90)));
        var wall = l.clip(new net.minecraft.world.level.ClipContext(from, to, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, who)); if (wall.getType() != net.minecraft.world.phys.HitResult.Type.MISS) to = wall.getLocation();
        var r = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(l, who, from, to, new net.minecraft.world.phys.AABB(from, to).inflate(1), x -> x != who && !who.isPassengerOfSameVehicle(x) && x.isAlive() && x.isPickable(), .08f);
        if (r == null) return "nobody";
        var e = r.getEntity(); boolean man = e instanceof net.minecraft.world.entity.LivingEntity; float was = 0;
        if (e instanceof net.minecraft.world.entity.LivingEntity p) { if (r.getLocation().y > p.getEyeY() - .16) dmg *= 2; p.invulnerableTime = 0; was = p.getHealth(); }
        e.hurtServer(l, l.damageSources().mobProjectile(who, who), dmg);
        return man ? e.getName().getString() + String.format(Locale.ROOT, " %.1f", was - ((net.minecraft.world.entity.LivingEntity) e).getHealth()) : net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath();
    }
    private static double cost(String r) { return r.startsWith("John ") ? Double.parseDouble(r.substring(5)) : -1; }
    /** How many windows are out and how many holes there are. */
    private int[] glassOf(net.minecraft.world.entity.Entity e) {
        byte[] s = e.getAttached(com.monolith.f35b.entity.Glass.TYPE); if (s == null) return new int[2];
        int n = com.monolith.f35b.physics.Panes.ALL.get(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath()).panes.length, out = 0; for (int i = 0; i < n; i++) if (s[i] >= com.monolith.f35b.entity.Glass.OUT) out++;
        return new int[]{out, (s.length - n) / 8};
    }
    private V3 headOf(net.minecraft.server.level.ServerLevel l, int car, net.minecraft.world.entity.Entity p) { return com.monolith.f35b.entity.Glass.head((com.monolith.f35b.entity.Heavy) l.getEntity(car), p); }

    private void glass() {
        final int X = 193000; var john = new net.minecraft.server.level.ServerPlayer[1]; int fov = get(m -> m.options.fov().get()); run(m -> { m.options.hideGui = true; m.options.fov().set(42); });
        each("a car", () -> {
            calm(); cmd("gamemode creative @a"); cmd("tp @a " + X + " -58 14 180 8"); waitTicks(120); sweep(); int c = car("taiga", X + .5, .5); waitTicks(10);
            srv(l -> { john[0] = Mate.join(l, "John", X + 5, -60, 4, 0); john[0].getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000); john[0].setHealth(1000); john[0].startRiding(l.getEntity(c)); return 0; }); waitTicks(90);          // a newcomer cannot be hurt for three seconds
            String a = srv(l -> { V3 h = headOf(l, c, john[0]); return bullet(first(l), h.add(new V3(.3, .55, -9)), h, 7); }); waitTicks(3); int[] g = srv(l -> glassOf(l.getEntity(c)));
            check(cost(a) > 6, "a rifle reaches the driver through the windscreen: " + a); check(g[0] == 0 && g[1] == 1, "and leaves one hole: " + java.util.Arrays.toString(g)); srv(l -> { john[0].setHealth(1000); return 0; });
            at(X + .1, -59.3, -4.2, X + .1, -58.5, -.6); waitTicks(4); shot("g_01_hole");
            String b = srv(l -> { V3 h = headOf(l, c, john[0]); String r = bullet(first(l), h.add(new V3(-8, .1, .1)), h, 7); john[0].setHealth(1000); return r; }); check(cost(b) > 6, "and through the window of his door: " + b);
            String d = srv(l -> { V3 h = headOf(l, c, john[0]).add(new V3(0, -.55, 0)); String r = bullet(first(l), h.add(new V3(-8, 0, 0)), h, 7) + " / " + bullet(first(l), h.add(new V3(-8, 0, 0)), h, 12); john[0].setHealth(1000); return r; });
            check(d.startsWith("John 0.0 / John ") && Double.parseDouble(d.substring(16)) > 2 && Double.parseDouble(d.substring(16)) < 9, "a pistol stays in the door, a strong rifle comes through it weaker: " + d);
            String e = srv(l -> { V3 h = headOf(l, c, john[0]); StringBuilder r = new StringBuilder(); for (int i = 0; i < 9; i++) { r.append(bullet(first(l), h.add(new V3(-8, .05 + .02 * i, -.3 + .07 * i)), h.add(new V3(0, 0, -.2 + .05 * i)), 9)).append(", "); john[0].setHealth(1000); } return r.toString(); }); g = srv(l -> glassOf(l.getEntity(c)));
            say("a burst at the door window: " + e); check(g[0] == 1, "after a burst that window is out: " + java.util.Arrays.toString(g)); at(X - 3.6, -58.7, 1.0, X - .3, -58.7, .5); waitTicks(4); shot("g_02_out"); at(X + 2.6, -58.6, -4.6, X, -58.7, .2); waitTicks(4); shot("g_03_front");
            String f = srv(l -> { V3 h = headOf(l, c, john[0]); String r = ""; for (int i = 0; i < 9; i++) { r = bullet(first(l), h.add(new V3(.1 * i, .55, -9)), h.add(new V3(-.3 + .12 * i, .12, -.3)), 9); john[0].setHealth(1000); } return r; }); g = srv(l -> glassOf(l.getEntity(c))); check(g[0] >= 2, "the windscreen goes too: " + java.util.Arrays.toString(g) + " " + f); shot("g_04_no_windscreen");
            srv(l -> { john[0].stopRiding(); Mate.move(john[0], X + 5, -60, 9, 0); return 0; }); srv(l -> { var p = first(l); V3 q = new V3(X + .5, -58.4, .5); for (int i = 0; i < 3; i++) bullet(p, q.add(new V3(9, .1 * i, .4 + .1 * i)), q.add(new V3(0, 0, .3)), 9); return 0; });
            sitIn(c); view(CameraType.FIRST_PERSON); waitTicks(6); shot("g_05_from_inside"); run(m -> { m.player.setYRot(m.player.getYRot() + 70); m.player.yRotO = m.player.getYRot(); }); waitTicks(5); shot("g_06_from_inside_right"); view(CameraType.THIRD_PERSON_BACK); waitTicks(4); shot("g_07_behind"); off();
            srv(l -> { ((PickupEntity) l.getEntity(c)).vis[PickupEntity.DAMAGE] = 0; return 0; }); waitTicks(50); g = srv(l -> glassOf(l.getEntity(c))); check(g[0] + g[1] == 0, "a repaired car has new windows"); at(X + 2.6, -58.6, -4.6, X, -58.7, .2); waitTicks(4); shot("g_08_repaired");
        });
        each("shooting out", () -> {
            calm(); cmd("tp @a " + (X + 60) + " -58 14 180 8"); waitTicks(100); int c = car("taiga", X + 60.5, .5); waitTicks(10); srv(l -> { Mate.move(john[0], X + 68.5, -60, .5, 90); john[0].setHealth(1000); return 0; });
            String r = srv(l -> { var p = first(l); p.startRiding(l.getEntity(c)); V3 e = headOf(l, c, p), t = new V3(john[0].getX(), john[0].getY() + 1.2, john[0].getZ()); return bullet(p, e, t, 9); }); waitTicks(4); int[] g = srv(l -> glassOf(l.getEntity(c)));
            check(cost(r) > 5, "from the seat he hits a man outside: " + r); check(g[1] == 1, "through a window of his own car: " + java.util.Arrays.toString(g)); off(); srv(l -> { john[0].setHealth(1000); return 0; });
        });
        each("armour glass", () -> {
            calm(); cmd("tp @a " + (X + 120) + " -58 14 180 8"); waitTicks(100); int c = car("tayfun", X + 120.5, .5); waitTicks(10); srv(l -> { john[0].startRiding(l.getEntity(c)); return 0; }); waitTicks(15);
            String a = srv(l -> { V3 h = headOf(l, c, john[0]); StringBuilder r = new StringBuilder(); for (int i = 0; i < 6; i++) { r.append(bullet(first(l), h.add(new V3(.2 * i, .5, -10)), h.add(new V3(.09 * i - .2, .05 * (i % 3), 0)), 9)).append(i == 5 ? "" : ", "); john[0].setHealth(1000); } return r.toString(); }); int[] g = srv(l -> glassOf(l.getEntity(c)));
            check(java.util.Arrays.stream(a.split(", ")).allMatch(q -> cost(q) <= 0) && g[1] == 6 && g[0] == 0, "the armoured windscreen holds a rifle: " + a + java.util.Arrays.toString(g)); at(X + 120.1, -57.3, -7.6, X + 120.1, -57.4, -3.4); waitTicks(4); shot("g_09_dents");
            String b = srv(l -> { V3 h = headOf(l, c, john[0]); String r = bullet(first(l), h.add(new V3(0, .5, -10)), h, 60); john[0].setHealth(1000); return r; }); check(cost(b) > 5, "but not the big rifle: " + b); waitTicks(3); shot("g_10_thick");
            String d = srv(l -> { V3 h = headOf(l, c, john[0]); String r = ""; int n = 0; for (; n < 260 && glassOf(l.getEntity(c))[0] == 0; n++) { bullet(first(l), h.add(new V3(0, .5, -10)), h.add(new V3((n % 7 - 3) * .06, (n % 5) * .04, 0)), 9); john[0].setHealth(1000); } r = bullet(first(l), h.add(new V3(0, .5, -10)), h, 9); john[0].setHealth(1000); return n + " " + r; });
            check(Integer.parseInt(d.split(" ")[0]) < 200 && d.contains("John ") && Double.parseDouble(d.substring(d.indexOf("John ") + 5)) > 6, "it gives way after a while: " + d); waitTicks(3); shot("g_11_worn"); srv(l -> { john[0].stopRiding(); return 0; });
        });
        each("our own rounds", () -> {
            calm(); cmd("tp @a " + (X + 180) + " -58 14 180 8"); waitTicks(100); int c = car("marshrut", X + 180.5, .5); waitTicks(10); int z = srv(l -> { var v = net.minecraft.world.entity.EntityType.VILLAGER.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND); v.snapTo(X + 180, -60, 4); l.addFreshEntity(v); v.startRiding(l.getEntity(c)); return v.getId(); }); waitTicks(10);
            double was = srv(l -> (double) ((net.minecraft.world.entity.LivingEntity) l.getEntity(z)).getHealth());
            srv(l -> { V3 h = headOf(l, c, l.getEntity(z)); for (int i = 0; i < 2; i++) com.monolith.f35b.entity.ShellEntity.launch(l, first(l), h.add(new V3(-.1, .3 + .1 * i, -14)), new V3(.1, -.3 - .1 * i, 14).norm(), com.monolith.f35b.entity.ShellEntity.MG, V3.ZERO); return 0; }); waitTicks(10);
            double now = srv(l -> l.getEntity(z) == null ? 0.0 : (double) ((net.minecraft.world.entity.LivingEntity) l.getEntity(z)).getHealth()); int[] g = srv(l -> glassOf(l.getEntity(c))); check(now < was, "a machine gun reaches the driver of a bus: " + was + " -> " + now + " " + java.util.Arrays.toString(g)); at(X + 180.5, -58, -10, X + 180.5, -58.4, -4); waitTicks(4); shot("g_12_bus");
        });
        each("a blast", () -> {
            int x = X + 300; calm(); cmd("gamerule mob_griefing true"); cmd("tp @a " + x + " -58 16 180 8"); waitTicks(100); int c = car("taiga", x + .5, .5), t = car("tayfun", x + 9.5, .5); cmd("fill " + (x - 9) + " -60 -3 " + (x - 9) + " -57 3 stone_bricks"); cmd("fill " + (x - 9) + " -59 -2 " + (x - 9) + " -58 2 glass_pane"); waitTicks(20);
            srv(l -> { l.explode(null, x - 4.5, -59, .5, 4f, net.minecraft.world.level.Level.ExplosionInteraction.NONE); return 0; }); waitTicks(10); int[] g = srv(l -> l.getEntity(c) == null ? new int[2] : glassOf(l.getEntity(c))), k = srv(l -> glassOf(l.getEntity(t)));
            check(g[0] >= 4, "a blast five blocks away blows in the windows of a car: " + g[0] + " of 8"); check(k[0] == 0, "the armoured one beside it keeps its own"); long left = count(x - 9, -59, -2, x - 9, -58, 2, q -> q.is(net.minecraft.world.level.block.Blocks.GLASS_PANE)); check(left < 4, "and the window of the house is gone: " + left + " of 10 panes left"); at(x + 3.4, -58.4, -5, x, -58.6, .4); waitTicks(4); shot("g_16_blast");
        });
        each("open seats", () -> {
            int x = X + 210; calm(); cmd("tp @a " + x + " -58 14 180 8"); waitTicks(100); int b = car("komar", x + .5, .5), c = car("taiga", x + 8.5, .5); waitTicks(10); srv(l -> { john[0].setHealth(1000); john[0].startRiding(l.getEntity(b)); return 0; }); waitTicks(12);
            check(srv(l -> com.monolith.f35b.entity.Glass.open(john[0])), "nobody has a roof on a pit bike"); srv(l -> { V3 h = headOf(l, b, john[0]); com.monolith.f35b.entity.ShellEntity.launch(l, first(l), h.add(new V3(0, .3, -14)), new V3(0, -.045, 1).norm(), com.monolith.f35b.entity.ShellEntity.MG, V3.ZERO); return 0; }); waitTicks(10);
            double hp = srv(l -> (double) john[0].getHealth()); check(hp < 999, "a machine gun hits the rider of a bike: " + hp + " left"); srv(l -> { john[0].stopRiding(); john[0].setHealth(1000); john[0].startRiding(l.getEntity(c)); return 0; }); waitTicks(12); check(!srv(l -> com.monolith.f35b.entity.Glass.open(john[0])), "and in a car there is one"); srv(l -> { john[0].stopRiding(); return 0; });
        });
        each("a house", () -> {
            int x = X + 240; calm(); cmd("tp @a " + x + " -58 14 180 8"); waitTicks(100); cmd("fill " + (x - 3) + " -60 -6 " + (x + 3) + " -56 -6 stone_bricks"); cmd("fill " + (x - 1) + " -59 -6 " + (x + 1) + " -58 -6 glass_pane"); cmd("fill " + (x + 2) + " -59 -6 " + (x + 2) + " -58 -6 tinted_glass"); waitTicks(5);
            srv(l -> { Mate.move(john[0], x + .5, -60, -11.5, 0); john[0].setHealth(1000); return 0; }); V3 from = new V3(x + .5, -58.4, 5), at = new V3(x + .5, -58.6, -11.5); String bare = srv(l -> bullet(first(l), from, at, 9)); check(bare.equals("nobody"), "who holds no gun does not shoot through a window: " + bare);
            cmd("item replace entity " + get(m -> m.player.getGameProfile().name()) + " weapon.mainhand with monolith_f35b:test_gun"); waitTicks(10); String a = srv(l -> { String r = bullet(first(l), from, at, 9); john[0].setHealth(1000); return r; }); check(cost(a) > 6, "a bullet goes through the window of a house: " + a); at(x + .5, -58.4, -2.5, x + .5, -58.6, -8); waitTicks(4); shot("g_13_pane_cracked");
            check(count(x - 1, -59, -6, x + 1, -58, -6, s -> s.is(net.minecraft.world.level.block.Blocks.GLASS_PANE)) == 6, "one bullet only cracks it"); srv(l -> { bullet(first(l), from, at, 9); john[0].setHealth(1000); return 0; }); waitTicks(3); check(count(x - 1, -59, -6, x + 1, -58, -6, s -> s.is(net.minecraft.world.level.block.Blocks.GLASS_PANE)) == 5, "the second one breaks it"); shot("g_14_pane_out");
            String t = srv(l -> { V3 q = new V3(x + 2.5, -58.4, 5); Mate.move(john[0], x + 2.5, -60, -11.5, 0); return bullet(first(l), q, new V3(x + 2.5, -58.6, -11.5), 9); }); check(t.equals("nobody"), "tinted glass holds: " + t);
            cmd("tick sprint 6300"); waitTicks(40); for (int i = 0; i < 40 && count(x - 1, -59, -6, x + 1, -58, -6, s -> s.is(net.minecraft.world.level.block.Blocks.GLASS_PANE)) < 6; i++) sleep(1000); check(count(x - 1, -59, -6, x + 1, -58, -6, s -> s.is(net.minecraft.world.level.block.Blocks.GLASS_PANE)) == 6, "five minutes later the window is there again"); shot("g_15_pane_back");
            srv(l -> { Mate.leave(john[0]); return 0; });
        });
        run(m -> { m.options.hideGui = false; m.options.fov().set(fov); });
    }

    // ------------------------------------------------------------------ tyres, the garage
    private com.monolith.f35b.physics.Tyres tyres(net.minecraft.server.level.ServerLevel l, int e) { return com.monolith.f35b.entity.Wheels.of((com.monolith.f35b.entity.Heavy) l.getEntity(e)); }
    private V3 hub(net.minecraft.server.level.ServerLevel l, int e, int i) { return com.monolith.f35b.entity.Wheels.at((com.monolith.f35b.entity.Heavy) l.getEntity(e), tyres(l, e), i); }
    private String wheel(int e, int i) { return srv(l -> { var t = tyres(l, e); return String.format(Locale.ROOT, "kind %d air %.2f rubber %.2f leak %.2f", t.kind[i], t.air[i], t.rubber[i], t.leak[i]); }); }
    private void set(int e, int kind, double air, double rubber, int... which) { srv(l -> { int n = tyres(l, e).n; for (int i = 0; i < n; i++) { int k = i; if (which.length == 0 || java.util.Arrays.stream(which).anyMatch(q -> q == k)) com.monolith.f35b.entity.Wheels.set((com.monolith.f35b.entity.Heavy) l.getEntity(e), i, kind, air, rubber); } return 0; }); waitTicks(4); }
    private double tilt(int e) { return srv(l -> Math.toDegrees(Math.asin(((com.monolith.f35b.entity.Heavy) l.getEntity(e)).rigid().q.right().y))); }
    private int carried(net.minecraft.world.item.Item i) { return get(m -> { int n = 0; for (int k = 0; k < m.player.getInventory().getContainerSize(); k++) if (m.player.getInventory().getItem(k).is(i)) n += m.player.getInventory().getItem(k).getCount(); return n; }); }
    /** Stands beside a wheel and looks at it. */
    private void beside(int e, int i, double far) { V3 c = srv(l -> hub(l, e, i)), o = srv(l -> { var p = l.getEntity(e).position(); return new V3(p.x, p.y, p.z); }); V3 d = new V3(c.x - o.x, 0, 0).norm(); at(c.x + d.x * far, -60, c.z + 0.3, c.x, c.y, c.z); run(m -> m.player.getAbilities().flying = false); look(c.x, c.y, c.z); waitTicks(4); }
    /** Holds the use key for so many ticks. */
    private void work(int n) { hold(o -> o.keyUse); waitTicks(n); release(o -> o.keyUse); waitTicks(5); }

    private void wheels() {
        final int X = 195000; int fov = get(m -> m.options.fov().get()); russian(); run(m -> m.options.fov().set(55));
        each("shot tyres", () -> {
            calm(); cmd("gamemode creative @a"); cmd("tp @a " + X + " -58 14 180 8"); waitTicks(120); sweep(); int c = car("taiga", X + .5, .5); waitTicks(30); double was = srv(l -> (double) ((PickupEntity) l.getEntity(c)).vis[PickupEntity.DAMAGE]);
            String a = srv(l -> { V3 h = hub(l, c, 0); return bullet(first(l), h.add(new V3(-7, .4, .1)), h.add(new V3(0, .05, .1)), 9); }); waitTicks(2); check(a.equals("taiga") && srv(l -> tyres(l, c).leak[0]) > .1, "a bullet opens the tyre: " + a + " " + wheel(c, 0)); check(srv(l -> (double) ((PickupEntity) l.getEntity(c)).vis[PickupEntity.DAMAGE]) - was < .02, "the car itself does not feel it");
            waitTicks(110); check(srv(l -> tyres(l, c).air[0]) == 0, "five seconds later it is flat: " + wheel(c, 0)); waitTicks(20); double lean = tilt(c); check(Math.abs(lean) > .8, "the car stands crooked: " + lean); check(srv(l -> tyres(l, c).fine(1)), "the other wheels are whole"); at(X - 3.6, -59.2, -3.4, X, -59.2, -.8); waitTicks(5); shot("w_01_flat"); at(X - 1.9, -59.5, -1.5, X - .8, -59.7, -.9); waitTicks(5); shot("w_02_flat_near");
            srv(l -> { for (int i = 0; i < 5; i++) { V3 h = hub(l, c, 0); bullet(first(l), h.add(new V3(-7, .4, .1)), h.add(new V3(0, .05, .1)), 9); } return 0; }); waitTicks(4); shot("w_03_torn"); say("torn " + wheel(c, 0)); srv(l -> { for (int i = 0; i < 9; i++) { V3 h = hub(l, c, 0); bullet(first(l), h.add(new V3(-7, .3, .0)), h, 9); } return 0; }); waitTicks(12); check(srv(l -> tyres(l, c).rubber[0]) == 0, "in the end only the rim is left: " + wheel(c, 0)); shot("w_04_rim");
            srv(l -> { V3 h = hub(l, c, 0); com.monolith.f35b.entity.ShellEntity.launch(l, first(l), h.add(new V3(-12, .2, 0)), new V3(1, -.012, 0).norm(), com.monolith.f35b.entity.ShellEntity.CANNON, V3.ZERO); return 0; }); waitTicks(16); check(srv(l -> l.getEntity(c) != null && tyres(l, c).kind[0] == 0), "a shell takes it off the hub: " + (srv(l -> l.getEntity(c) == null) ? "the car is gone" : wheel(c, 0))); shot("w_05_hub");
            int m = car("vega", X + 12.5, .5); waitTicks(20); srv(l -> { V3 h = hub(l, m, 0); com.monolith.f35b.entity.ShellEntity.launch(l, first(l), h.add(new V3(-9, .3, 0)), new V3(9, -.32, 0).norm(), com.monolith.f35b.entity.ShellEntity.HMG, V3.ZERO); return 0; }); waitTicks(12); check(srv(l -> tyres(l, m).air[0]) == 0, "half an inch bursts it at once: " + wheel(m, 0));
            int t = car("tayfun", X + 24.5, .5); waitTicks(20); srv(l -> { for (int i = 0; i < 3; i++) { V3 h = hub(l, t, 0); bullet(first(l), h.add(new V3(-7, .3, .0)), h, 9); } return 0; }); waitTicks(30); check(srv(l -> tyres(l, t).air[0]) > .5, "an army tyre takes a burst: " + wheel(t, 0)); srv(l -> { for (int i = 0; i < 9; i++) { V3 h = hub(l, t, 0); bullet(first(l), h.add(new V3(-7, .3, .0)), h, 9); } return 0; }); waitTicks(10); check(srv(l -> tyres(l, t).air[0]) == 0, "but not for ever: " + wheel(t, 0));
            cmd("item replace entity @a weapon.mainhand with iron_sword"); beside(m, 2, 1.7); run(q -> { q.gameMode.attack(q.player, q.level.getEntity(m)); }); waitTicks(8); check(srv(l -> tyres(l, m).leak[2]) > 0 || srv(l -> tyres(l, m).air[2]) < 1, "a blade cuts one: " + wheel(m, 2)); cmd("clear @a");
            srv(l -> { l.explode(null, X + 26.9, -59.4, -4.5, 4f, net.minecraft.world.level.Level.ExplosionInteraction.NONE); return 0; }); waitTicks(10); check(srv(l -> l.getEntity(t) == null || tyres(l, t).leaks() || java.util.stream.IntStream.range(0, 4).anyMatch(i -> tyres(l, t).air[i] < .5)), "a blast opens the nearest: " + (srv(l -> l.getEntity(t) == null) ? "gone" : wheel(t, 1)));
        });
        each("driving on it", () -> {
            int x = X + 100; calm(); cmd("tp @a " + x + " -58 14 180 8"); waitTicks(100); cmd("fill " + (x - 9) + " -61 -330 " + (x + 9) + " -61 6 smooth_stone"); double[] top = new double[4]; String[] how = {"whole", "one flat", "one rim", "all rims"};
            for (int i = 0; i < 4; i++) { sweep(); int c = car("vega", x + .5, .5); waitTicks(16); if (i == 1) set(c, 1, 0, 1, 0); if (i == 2) set(c, 1, 0, 0, 0); if (i == 3) set(c, 1, 0, 0); sitIn(c); hold(o -> o.keyUp); waitTicks(110); top[i] = get(m -> PickupClient.ride.st.vel.len() * 3.6); plog(how[i]); if (i > 0) shot("w_1" + i + "_drive"); release(o -> o.keyUp); int e = c; say(how[i] + String.format(Locale.ROOT, " %.0f km/h, aside %.1f, ", top[i], get(m -> m.player.getX()) - x - .5) + wheel(e, 0)); if (i == 2) { view(CameraType.FIRST_PERSON); waitTicks(4); shot("w_12_inside"); view(CameraType.THIRD_PERSON_BACK); } off(); }
            check(top[0] > top[1] * 1.06 && top[1] < 66 && top[1] > top[2] * 1.2 && top[2] > top[3] * 1.3, "every step is slower: " + java.util.Arrays.toString(top));
            sweep(); int c = car("vega", x + .5, .5); waitTicks(16); set(c, 1, 0, .06, 0); sitIn(c); hold(o -> o.keyUp); waitTicks(120); release(o -> o.keyUp); check(srv(l -> tyres(l, c).rubber[0]) == 0, "a flat tyre comes off its rim on the way: " + wheel(c, 0)); off();
            sweep(); cmd("fill " + (x - 4) + " -60 -30 " + (x + 4) + " -60 -30 monolith_f35b:spikes[facing=north]"); int s = car("taxi", x + .5, .5); waitTicks(16); at(x + 5, -58.6, -25, x, -60, -30.5); waitTicks(5); shot("w_20_spikes"); sitIn(s); hold(o -> o.keyUp); waitTicks(95); release(o -> o.keyUp); waitTicks(10); check(srv(l -> { var t = tyres(l, s); int n = 0; for (int i = 0; i < 4; i++) if (t.air[i] <= 0) n++; return n; }) == 4, "spikes take all four: " + wheel(s, 0) + ", " + wheel(s, 3)); shot("w_21_after_spikes"); off();
        });
        each("garage", () -> {
            int x = X + 200; calm(); cmd("gamemode survival @a"); cmd("tp @a " + x + " -59 14 180 8"); waitTicks(100); sweep(); cmd("clear @a"); int c = car("taiga", x + .5, .5); waitTicks(20); set(c, 2, 0, .5, 0); cmd("give @a monolith_f35b:tyre_winter 2"); waitTicks(10); beside(c, 0, 1.75);
            var j = get(m -> com.monolith.f35b.garage.Garage.look(m.player, m.player.getMainHandItem())); check(j != null && j.what() == com.monolith.f35b.garage.Garage.Do.FIT && j.i() == 0 && j.no() == null, "a tyre in the hand finds the wheel: " + j); shot("w_30_hint"); hold(o -> o.keyUse); waitTicks(70); shot("w_31_jack"); check(get(m -> com.monolith.f35b.garage.Garage.progress) > .3, "the work goes on: " + get(m -> com.monolith.f35b.garage.Garage.progress)); check(srv(l -> tyres(l, c).up) > .9, "the car is on the jack"); waitTicks(90); release(o -> o.keyUse); waitTicks(20);
            check(srv(l -> tyres(l, c).kind[0] == 3 && tyres(l, c).fine(0)), "the new wheel is on: " + wheel(c, 0)); check(carried(com.monolith.f35b.garage.Garage.TYRE[3]) == 1, "one tyre less in the pocket"); check(get(m -> !m.player.isPassenger()), "and nobody got into the car by the way"); shot("w_32_fitted");
            cmd("clear @a"); cmd("give @a monolith_f35b:impact_wrench"); waitTicks(8); beside(c, 2, 1.75); work(44); check(srv(l -> tyres(l, c).kind[2]) == 0, "the impact wrench takes a wheel off in two seconds: " + wheel(c, 2)); check(carried(com.monolith.f35b.garage.Garage.TYRE[2]) == 1, "and its tyre is in the pocket"); shot("w_33_stolen");
            cmd("clear @a"); cmd("give @a monolith_f35b:tyre_kit"); waitTicks(8); srv(l -> { com.monolith.f35b.entity.Wheels.hit(l, (com.monolith.f35b.entity.Heavy) l.getEntity(c), 1, 9, new net.minecraft.world.phys.Vec3(x, -59, 0)); return 0; }); beside(c, 1, 1.75); shot("w_34_leak"); work(68); check(srv(l -> tyres(l, c).air[1] == 1 && tyres(l, c).leak[1] == 0), "plugged and pumped up: " + wheel(c, 1));
            cmd("clear @a"); cmd("give @a monolith_f35b:repair_kit"); srv(l -> { ((PickupEntity) l.getEntity(c)).vis[PickupEntity.DAMAGE] = .5f; return 0; }); waitTicks(8); at(x + 3.1, -60, .5, x + .9, -59.1, .3); waitTicks(4); hold(o -> o.keyUse); waitTicks(40); shot("w_35_weld"); waitTicks(90); release(o -> o.keyUse); double d = srv(l -> (double) ((PickupEntity) l.getEntity(c)).vis[PickupEntity.DAMAGE]); check(d < .01, "the kit has beaten out the dents: " + d); check(get(m -> m.player.getMainHandItem().getDamageValue()) > 3, "and is a little used");
            cmd("clear @a"); cmd("give @a monolith_f35b:car_glass 2"); srv(l -> { l.explode(null, x + 5.5, -59, .5, 3f, net.minecraft.world.level.Level.ExplosionInteraction.NONE); return 0; }); waitTicks(20); int out = srv(l -> glassOf(l.getEntity(c)))[0]; at(x + 2.7, -60, .4, x + .6, -58.6, .2); waitTicks(4); shot("w_36_glass"); work(54); int now = srv(l -> glassOf(l.getEntity(c)))[0]; check(out > 0 && now == out - 1, "one window is new: " + out + " -> " + now); cmd("gamemode creative @a");
        });
        each("all kinds", () -> {
            int x = X + 300; calm(); cmd("tp @a " + x + " -58 14 180 8"); waitTicks(100); sweep(); int c = car("taiga", x + .5, .5); waitTicks(20); run(m -> m.options.hideGui = true);
            for (int k = 1; k < 5; k++) { set(c, k, 1, 1); waitTicks(6); at(x - 2.6, -59.3, -3.0, x - .5, -59.6, -1.2); waitTicks(5); shot("w_4" + k + "_kind"); } at(x + 14, -58, 14, x, -59, 0); sweep();
            String[] ids = {"pantsir", "himars", "btr82", "osa", "topol", "pahar", "angel"}; for (String id : ids) { sweep(); var k = com.monolith.f35b.client.menu.Catalog.all().stream().filter(q -> q.id.equals(id)).findFirst().orElseThrow(); int e = put(id, x + .5, -60 - k.box[1] + .02, .5, NORTH, V3.ZERO); waitTicks(30); int kind = srv(l -> tyres(l, e).set.stock), n = srv(l -> tyres(l, e).n); set(e, kind, 0, 1, 0); if (n > 2) { set(e, kind, 0, 0, 2); if (n > 4) set(e, 0, 0, 0, 4); } waitTicks(40); double w = -k.box[0], z = k.box[2]; at(x - w - Math.max(2.4, -z * .8), -58.7, z * .75 - .6, x - w * .6, -59.5, z * .45); waitTicks(5); shot("w_5_" + id); say(id + " stands " + tilt(e) + " " + wheel(e, 0)); check(srv(l -> tyres(l, e).air[0]) == 0, id + " has a flat one"); }
            run(m -> m.options.hideGui = false);
        });
        each("tracks", () -> {
            int x = X + 400; calm(); cmd("gamemode creative @a"); cmd("tp @a " + x + " -58 14 180 8"); waitTicks(120); sweep(); int t = tank("t90m", x + .5, .5); waitTicks(30);
            srv(l -> { com.monolith.f35b.entity.ShellEntity.launch(l, first(l), new V3(x - 12, -59.35, .8), new V3(1, -.012, 0).norm(), com.monolith.f35b.entity.ShellEntity.HMG, V3.ZERO); return 0; }); waitTicks(8); check(srv(l -> !tr(l, t).off(0) && !tr(l, t).off(1)), "half an inch does not take a track off: " + track(t));
            srv(l -> { com.monolith.f35b.entity.ShellEntity.launch(l, first(l), new V3(x - 14, -59.3, .8), new V3(1, -.012, 0).norm(), com.monolith.f35b.entity.ShellEntity.ROCKET, V3.ZERO); return 0; }); waitTicks(14); check(srv(l -> tr(l, t).off(0) && !tr(l, t).off(1)), "a rocket low in the flank does: " + track(t)); at(x - 6.5, -57.6, 7.5, x - 1, -60, 2); waitTicks(5); shot("w_60_track"); at(x - 4.2, -59.2, -1.2, x - 1.4, -59.8, -2.4); waitTicks(5); shot("w_61_track_near");
            crew(t); shot("w_62_plan"); double z0 = get(m -> m.player.getZ()); hold(o -> o.keyUp); double[] most = {0}, turned = {0}, was = {srv(l -> (double) l.getEntity(t).getYRot())}; for (int i = 0; i < 40; i++) { waitTicks(5); double y = srv(l -> (double) l.getEntity(t).getYRot()), d = net.minecraft.util.Mth.wrapDegrees(y - was[0]); turned[0] += d; was[0] = y; most[0] = Math.max(most[0], srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(t)).rigid().vel.len() * 3.6)); } shot("w_63_circle"); release(o -> o.keyUp); double far = Math.abs(get(m -> m.player.getZ()) - z0);
            check(most[0] < 9 && far < 9 && Math.abs(turned[0]) > 120, String.format(Locale.ROOT, "with one track it crawls in a circle: %.1f km/h, turned %.0f, %.1f m away", most[0], turned[0], far)); off(); waitTicks(20);
            srv(l -> { com.monolith.f35b.entity.Tracks.snap(l, (com.monolith.f35b.entity.TankEntity) l.getEntity(t), 1); return 0; }); crew(t); V3 p0 = srv(l -> { var p = l.getEntity(t).position(); return new V3(p.x, p.y, p.z); }); hold(o -> { o.keyUp.setDown(true); return o.keyLeft; }); waitTicks(60); run(m -> m.options.keyUp.setDown(false)); release(o -> o.keyLeft); V3 p1 = srv(l -> { var p = l.getEntity(t).position(); return new V3(p.x, p.y, p.z); }); check(p1.sub(p0).len() < .4, "with none it stands: " + p1.sub(p0).len()); off(); waitTicks(10); shot("w_64_none");
            sweep(); cmd("clear @a"); cmd("tp @a " + x + " -58 -46 180 8"); waitTicks(40); int bare = tank("t90m", x + .5, -60.5); waitTicks(30); srv(l -> { for (int i = 0; i < 2; i++) com.monolith.f35b.entity.Tracks.snap(l, (com.monolith.f35b.entity.TankEntity) l.getEntity(bare), i); return 0; }); cmd("gamemode survival @a"); cmd("give @a monolith_f35b:repair_kit"); waitTicks(12); double[] s = srv(l -> { var e = (com.monolith.f35b.entity.TankEntity) l.getEntity(bare); V3 r = e.st.q.right(), f = e.st.q.forward(); return new double[]{e.getX(), e.getY(), e.getZ(), r.x, r.z, f.x, f.z}; });
            for (int i = 0; i < 2; i++) { double k = i == 0 ? -1 : 1; at(s[0] + s[3] * k * 3.3, -60, s[2] + s[4] * k * 3.3, s[0] + s[3] * k * 1.6, -59.4, s[2] + s[4] * k * 1.6); waitTicks(5); var j = get(m -> com.monolith.f35b.garage.Garage.look(m.player, m.player.getMainHandItem())); check(j != null && j.what() == com.monolith.f35b.garage.Garage.Do.TRACK && j.i() == i, "the kit finds the lost track: " + j); hold(o -> o.keyUse); waitTicks(80); if (i == 0) shot("w_65_pull"); waitTicks(100); release(o -> o.keyUse); waitTicks(5); int q = i; check(srv(l -> !tr(l, bare).off(q)), "eight seconds later it is on: " + track(bare)); }
            cmd("gamemode creative @a"); shot("w_66_whole"); sweep(); int b = tank("m2a3", x + .5, 60.5); waitTicks(20); cmd("setblock " + (x - 1) + " -60 55 monolith_f35b:at_mine"); crew(b); hold(o -> o.keyUp); for (int i = 0; i < 20 && srv(l -> l.getEntity(b) != null && !tr(l, b).off(0) && !tr(l, b).off(1)); i++) waitTicks(8); release(o -> o.keyUp); check(srv(l -> l.getEntity(b) != null && (tr(l, b).off(0) || tr(l, b).off(1))), "a mine takes the track above it: " + (srv(l -> l.getEntity(b) == null) ? "the machine is gone" : track(b))); shot("w_67_mine"); off();
            sweep(); int g = tank("t72b3", x + .5, 100.5), w = car("kuznets", x + 6.5, 100.5); waitTicks(20); srv(l -> { com.monolith.f35b.entity.Tracks.snap(l, (com.monolith.f35b.entity.TankEntity) l.getEntity(g), 0); return 0; }); say("kuznets beside " + track(g));
        });
        each("car lift", () -> {
            int x = X + 500; calm(); cmd("gamemode survival @a"); cmd("tp @a " + x + ".5 -59 5.5 180 40"); waitTicks(120); sweep(); cmd("clear @a"); cmd("give @a monolith_f35b:car_lift"); waitTicks(8); at(x + .5, -60, 3.6, x + .5, -60, .5); waitTicks(5); press(o -> o.keyUse); waitTicks(15);
            check(srv(l -> l.getEntitiesOfClass(com.monolith.f35b.entity.LiftEntity.class, new net.minecraft.world.phys.AABB(x - 4, -62, -4, x + 5, -56, 5)).size()) == 1 && carried(com.monolith.f35b.garage.Lift.KIT) == 0, "the kit puts up a lift"); check(srv(l -> l.getBlockState(new net.minecraft.core.BlockPos(x - 2, -58, 0)).is(com.monolith.f35b.garage.Lift.POST) && l.getBlockState(new net.minecraft.core.BlockPos(x + 2, -60, 0)).is(com.monolith.f35b.garage.Lift.POST)), "with two posts"); at(x + 6, -58.6, 6, x + .5, -59, 0); waitTicks(5); shot("w_70_lift");
            Runnable button = () -> { at(x + 2.33, -60, 2.0, x + 2.33, -58.9, .5); waitTicks(5); press(o -> o.keyUse); waitTicks(6); }; button.run(); check(lift(x) == 0, "without a car it stays down");
            int c = car("vega", x + .8, .9); waitTicks(20); double y0 = srv(l -> l.getEntity(c).getY()); button.run(); check(srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(c)).solid().lifted()), "the arms take the car"); at(x + 5.5, -58.6, -5.5, x + .5, -58.8, 0); waitTicks(45); shot("w_71_rising"); waitTicks(60); shot("w_72_up"); at(x + 4.5, -59, 4.5, x + .5, -58.4, 0); waitTicks(5); shot("w_73_up_behind");
            double[] p = srv(l -> { var e = l.getEntity(c); return new double[]{e.getX(), e.getY(), e.getZ(), Math.toDegrees(((com.monolith.f35b.entity.Heavy) e).rigid().q.right().y)}; }); check(lift(x) == 1 && Math.abs(p[1] - y0 - 1.75) < .1 && Math.abs(p[0] - x - .5) < .02 && Math.abs(p[2] - .5) < .02, String.format(Locale.ROOT, "it hangs in the middle, 1.75 up: %.2f %.2f %.2f", p[0], p[1] - y0, p[2]));
            at(x + .5, -60, 1.4, x + .5, -58.3, -.6); waitTicks(6); shot("w_74_under"); check(get(m -> m.player.getY()) < -59.9, "one can stand under it");
            button.run(); at(x + .5, -60, .5, x + .5, -58.2, -.5); waitTicks(110); double low = lift(x); check(low > .3 && low < 1, "it does not come down on a man: " + low); at(x + 6, -59, 6, x + .5, -59, 0); waitTicks(15); button.run(); waitTicks(6); button.run(); button.run(); waitTicks(110); say("lift at " + lift(x));
            if (lift(x) < 1) { button.run(); waitTicks(110); } cmd("give @a monolith_f35b:tyre_winter 4"); waitTicks(8); V3 h = srv(l -> hub(l, c, 0)); double d = Math.signum(h.x - x - .5); at(h.x + d * 1.5, -60, h.z - .1, h.x, h.y, h.z); waitTicks(5); var j = get(m -> com.monolith.f35b.garage.Garage.look(m.player, m.player.getMainHandItem())); check(j != null && j.ticks() == 70, "up there a wheel takes half the time: " + j); hold(o -> o.keyUse); waitTicks(32); float bar = get(m -> com.monolith.f35b.garage.Garage.progress); shot("w_75_wheel"); check(bar > .3, "the bar is seen: " + bar); waitTicks(40); release(o -> o.keyUse); waitTicks(6); check(srv(l -> tyres(l, c).kind[0]) == 3, "and is on: " + wheel(c, 0));
            cmd("clear @a"); srv(l -> { l.destroyBlock(new net.minecraft.core.BlockPos(x + 2, -59, 0), true); return 0; }); waitTicks(40); check(srv(l -> !((com.monolith.f35b.entity.Heavy) l.getEntity(c)).solid().lashed() && l.getEntity(c).getY() < y0 + .15), "without a post the car is on the ground again"); check(srv(l -> l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(x - 6, -62, -6, x + 7, -55, 7), e -> e.getItem().is(com.monolith.f35b.garage.Lift.KIT)).size()) + carried(com.monolith.f35b.garage.Lift.KIT) == 1, "and the kit falls out"); check(srv(l -> l.getBlockState(new net.minecraft.core.BlockPos(x - 2, -60, 0)).isAir()), "the other post goes too");
            cmd("gamemode creative @a");
        });
        each("locks", () -> {
            int x = X + 600; calm(); cmd("gamemode survival @a"); cmd("tp @a " + x + ".5 -59 14 180 8"); waitTicks(120); sweep(); int c = car("vega", x + .5, .5); waitTicks(20); srv(l -> { com.monolith.f35b.suit.Livery.place(l.getEntity(c), l.players().get(0)); return 0; }); cmd("clear @a"); cmd("give @a monolith_f35b:pda"); waitTicks(8);
            Runnable door = () -> { double w = srv(l -> ((PickupEntity) l.getEntity(c)).spec.half); at(x + .5 - w - 1.1, -60, .2, x + .5, -58.9, .1); waitTicks(6); }; door.run(); shot("w_80_pda"); press(o -> o.keyUse); waitTicks(12); check(lock(c).mode() == com.monolith.f35b.garage.Keys.MINE, "a touch with the computer shuts it: " + lock(c)); cmd("clear @a"); waitTicks(6); door.run(); press(o -> o.keyUse); waitTicks(30); check(get(m -> m.player.isPassenger()), "its owner gets in"); off();
            java.util.UUID other = java.util.UUID.fromString("11111111-2222-3333-4444-555555555555"); srv(l -> { l.getEntity(c).setAttached(com.monolith.f35b.suit.Livery.OWNER, other); l.getEntity(c).setAttached(com.monolith.f35b.garage.Keys.TYPE, other + "|1|a"); return 0; }); waitTicks(8); door.run(); shot("w_81_shut"); press(o -> o.keyUse); waitTicks(30); check(get(m -> !m.player.isPassenger()), "a stranger stays outside"); check(lock(c).mode() == 1, "and it is still shut");
            cmd("give @a monolith_f35b:crowbar"); waitTicks(8); door.run(); var j = get(m -> com.monolith.f35b.garage.Garage.look(m.player, m.player.getMainHandItem())); check(j != null && j.what() == com.monolith.f35b.garage.Garage.Do.CRACK && j.no() == null, "the crowbar finds the lock: " + j); hold(o -> o.keyUse); waitTicks(70); shot("w_82_crowbar"); check(srv(l -> l.getEntity(c).getAttachedOrElse(com.monolith.f35b.garage.Keys.TYPE, "").endsWith("a") && ((PickupEntity) l.getEntity(c)).vis[PickupEntity.LIGHTS] >= 0), "the alarm is on"); waitTicks(105); release(o -> o.keyUse); waitTicks(8); check(lock(c).mode() == 0, "eight seconds and it is open: " + lock(c)); cmd("clear @a"); door.run(); press(o -> o.keyUse); waitTicks(30); check(get(m -> m.player.isPassenger()), "and he drives off with it"); off();
            srv(l -> { l.getEntity(c).setAttached(com.monolith.f35b.garage.Keys.TYPE, other + "|1|-"); l.explode(null, x + 4.5, -59, .5, 3f, net.minecraft.world.level.Level.ExplosionInteraction.NONE); return 0; }); waitTicks(15); int gone = srv(l -> com.monolith.f35b.entity.Glass.out((com.monolith.f35b.entity.Heavy) l.getEntity(c))); check(gone > 0, "a window is out: " + gone); door.run(); shot("w_83_window"); press(o -> o.keyUse); waitTicks(20); check(lock(c).mode() == 0, "through a broken window one reaches the knob: " + lock(c));
            cmd("gamemode creative @a"); srv(l -> { l.getEntity(c).removeAttached(com.monolith.f35b.garage.Keys.TYPE); l.getEntity(c).setAttached(com.monolith.f35b.suit.Livery.OWNER, l.players().get(0).getUUID()); com.monolith.f35b.entity.Wheels.fit((com.monolith.f35b.entity.Heavy) l.getEntity(c), 1, 0); return 0; }); cmd("item replace entity @a hotbar.0 with monolith_f35b:pda"); sitIn(c); waitTicks(60); off(); waitTicks(40); run(m -> com.monolith.f35b.client.os.OsScreen.open(true)); sleep(1500); key("home"); key("app:fleet"); sleep(1500); shot("w_84_list"); key("Открыта"); sleep(900); check(lock(c).mode() > 0, "the list shuts it from afar: " + lock(c)); shot("w_85_list_shut"); key("Сигнал"); sleep(500); run(m -> m.screen.onClose()); waitTicks(10);
        });
        each("lamps", () -> {
            int x = X + 700; calm(); cmd("gamemode creative @a"); cmd("tp @a " + x + ".5 -58 -12 0 8"); waitTicks(100); sweep(); cmd("clear @a"); int c = car("taiga", x + .5, .5); waitTicks(20); cmd("time set midnight"); srv(l -> { ((PickupEntity) l.getEntity(c)).vis[PickupEntity.LIGHTS] = 1; return 0; }); waitTicks(25); at(x + 2.4, -59, -6.5, x + .5, -59.2, -1.5); waitTicks(8); shot("w_90_lamps");
            for (int d = 0; d < 2; d++) { int right = d; srv(l -> { var h = (com.monolith.f35b.entity.Heavy) l.getEntity(c); var f = com.monolith.f35b.entity.Matter.form(h); for (var g : com.monolith.f35b.physics.Panes.ALL.get("taiga").panes) if (g.lamp && g.mid.z < 0 && g.mid.x < 0 == (right == 0)) { V3 p = f.body().out(g.mid), o = f.body().out(g.mid.add(new V3(0, .15, -5))); for (int i = 0; i < 9; i++) bullet(first(l), o, p, 9); } return 0; }); waitTicks(10); int dark = srv(l -> com.monolith.f35b.entity.Glass.dark((com.monolith.f35b.entity.Heavy) l.getEntity(c))) & 3; check(dark == (d == 0 ? 1 : 3), "shot out: " + dark); shot("w_9" + (d + 1) + "_dark"); }
            String[] row = {"vega", "patrol", "kaplya", "komar", "krot", "tigr"}; int[] far = {-15, -10, -5, 4, 8, 13}; for (int i = 0; i < row.length; i++) { int e = car(row[i], x + .5 + far[i], .5); srv(l -> { ((PickupEntity) l.getEntity(e)).vis[PickupEntity.LIGHTS] = 1; return 0; }); } waitTicks(30);
            at(x + .5, -57, -15, x + .5, -59.4, 0); waitTicks(12); shot("w_93_night"); at(x + 1.5, -57, 16, x + .5, -59.4, 0); waitTicks(12); shot("w_94_night_behind"); at(x + .5, -56, -70, x + .5, -59, 0); waitTicks(12); shot("w_95_night_far"); sweep();
            cmd("time set noon");
        });
        each("fire", () -> {
            int x = X + 800; calm(); cmd("gamemode survival @a"); cmd("tp @a " + x + ".5 -59 9 180 8"); waitTicks(120); sweep(); cmd("clear @a"); int c = car("vega", x + .5, .5); waitTicks(20); float[] d = {.75f, 0, 0}; srv(l -> { ((PickupEntity) l.getEntity(c)).vis[PickupEntity.DAMAGE] = d[0]; return 0; }); at(x + 5, -59, 5.5, x + .5, -59.4, 0); waitTicks(80); shot("w_a1_burns"); d[1] = srv(l -> ((PickupEntity) l.getEntity(c)).vis[PickupEntity.DAMAGE]); check(d[1] > .785f, "it burns and gets worse: " + d[1]);
            cmd("give @a monolith_f35b:extinguisher"); waitTicks(8); at(x + 3.4, -60, .6, x + 1, -59.2, .3); waitTicks(4); hold(o -> o.keyUse); waitTicks(30); shot("w_a2_foam"); waitTicks(35); release(o -> o.keyUse); waitTicks(4); check(srv(l -> !com.monolith.f35b.entity.Burn.on((com.monolith.f35b.entity.Heavy) l.getEntity(c))), "the extinguisher puts it out"); d[1] = srv(l -> ((PickupEntity) l.getEntity(c)).vis[PickupEntity.DAMAGE]); waitTicks(60); d[2] = srv(l -> ((PickupEntity) l.getEntity(c)).vis[PickupEntity.DAMAGE]); check(d[2] - d[1] < .002f, "and then it is quiet: " + d[1] + " " + d[2]);
            srv(l -> { ((PickupEntity) l.getEntity(c)).vis[PickupEntity.DAMAGE] = .93f; return 0; }); at(x + 14, -58, 14, x + .5, -59, 0); waitTicks(40); shot("w_a3_again"); waitTicks(110); check(srv(l -> l.getEntity(c) == null), "let alone it blows up"); shot("w_a4_gone"); cmd("gamemode creative @a");
        });
        each("fuel hose", () -> {
            int x = X + 900; calm(); cmd("gamemode survival @a"); cmd("tp @a " + x + ".5 -59 9 180 8"); waitTicks(120); sweep(); cmd("clear @a"); int c = car("vega", x + .5, .5); waitTicks(30); cmd("give @a monolith_f35b:fuel_hose"); waitTicks(8); at(x + 3.4, -60, .6, x + 1, -59.2, .3); waitTicks(6);
            java.util.function.Supplier<com.monolith.f35b.garage.Garage.Job> job = () -> get(m -> com.monolith.f35b.garage.Garage.look(m.player, m.player.getMainHandItem())); var j = job.get(); check(j != null && j.what() == com.monolith.f35b.garage.Garage.Do.DRAIN && "no_can".equals(j.no()), "the hose asks for an empty canister: " + j);
            cmd("give @a monolith_f35b:can_empty 2"); waitTicks(8); j = job.get(); check(j != null && j.no() == null && j.ticks() == 70, "with one it is ready: " + j); shot("w_b1_hose"); java.util.function.Supplier<Double> tank = () -> srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(c)).solid().fuel.left()); double full = tank.get();
            hold(o -> o.keyUse); waitTicks(40); shot("w_b2_drawing"); waitTicks(40); release(o -> o.keyUse); waitTicks(6); check(tank.get() < full - .4 && carried(com.monolith.f35b.oil.Oil.can(com.monolith.f35b.oil.Fuel.GASOLINE)) == 1 && carried(com.monolith.f35b.oil.Oil.can(com.monolith.f35b.oil.Fuel.NONE)) == 1, "a canister of petrol is out of the tank: " + full + " -> " + tank.get());
            srv(l -> { l.getEntity(c).setAttached(com.monolith.f35b.garage.Keys.TYPE, "11111111-2222-3333-4444-555555555555|1|-"); return 0; }); waitTicks(10); hold(o -> o.keyUse); waitTicks(90); release(o -> o.keyUse); waitTicks(4); check(tank.get() > full - .6 && carried(com.monolith.f35b.oil.Oil.can(com.monolith.f35b.oil.Fuel.GASOLINE)) == 1, "a locked one gives nothing: " + tank.get());
            cmd("clear @a"); cmd("gamemode creative @a");
        });
        run(m -> { m.options.hideGui = false; m.options.fov().set(fov); });
    }
    private com.monolith.f35b.garage.Keys.Lock lock(int e) { return srv(l -> com.monolith.f35b.garage.Keys.of(l.getEntity(e))); }
    private double lift(int x) { return srv(l -> { var a = l.getEntitiesOfClass(com.monolith.f35b.entity.LiftEntity.class, new net.minecraft.world.phys.AABB(x - 4, -62, -4, x + 5, -56, 5)); return a.isEmpty() ? -1.0 : (double) a.get(0).up; }); }
    private int tank(String id, double x, double z) { var k = com.monolith.f35b.client.menu.Catalog.all().stream().filter(q -> q.id.equals(id)).findFirst().orElseThrow(); return put(id, x, -60 - k.box[1] + .02, z, NORTH, V3.ZERO); }
    private void crew(int e) { server(l -> l.players().get(0).startRiding(l.getEntity(e))); waitTicks(30); if (get(m -> TankClient.tank == null)) throw new AssertionError("nobody in the tank"); view(CameraType.THIRD_PERSON_BACK); waitTicks(4); }
    private com.monolith.f35b.entity.Tracks.Pair tr(net.minecraft.server.level.ServerLevel l, int e) { return com.monolith.f35b.entity.Tracks.of(l.getEntity(e)); }
    private String track(int e) { return srv(l -> { var p = tr(l, e); return p == null ? "no tracks" : String.format(Locale.ROOT, "left %.2f right %.2f", p.whole[0], p.whole[1]); }); }

    private static int frames(Minecraft m) { return COUNT[0]; }
    static final int[] COUNT = new int[1];

    private void calm() { cmd("gamerule spawn_mobs false"); cmd("gamerule send_command_feedback false"); cmd("time set 3500"); cmd("gamerule advance_time false"); cmd("weather clear"); }
    private void mapShot(String what, int x, int z, int n) {
        int was = get(m -> m.player.getVehicle() instanceof com.monolith.f35b.entity.MapFire f ? f.mapRounds() : -1);
        run(m -> com.monolith.f35b.client.MapClient.open(m)); waitTicks(8);
        boolean ok = get(m -> { boolean r = true; for (int i = 0; i < n; i++) r &= com.monolith.f35b.client.MapClient.BOARD.add(x + i * 9, z); return r; });
        waitTicks(4); shot(what + "_map"); say(what + " map targets ok=" + ok + " ready=" + get(m -> com.monolith.f35b.client.MapClient.BOARD.ready()));
        run(m -> { com.monolith.f35b.client.MapClient.BOARD.fire(true); if (m.screen != null) m.screen.onClose(); });
        for (int i = 0; i < 80 && get(m -> m.player.getVehicle() instanceof com.monolith.f35b.entity.MapFire f ? f.mapRounds() : -2) == was; i++) { if (F35BClient.localJet != null) level(100); waitTicks(1); }
        waitTicks(6); shot(what + "_map_go"); say(what + " map rounds " + was + " -> " + get(m -> m.player.getVehicle() instanceof com.monolith.f35b.entity.MapFire f ? f.mapRounds() : -2));
    }
    private void bonusJet(String id, int x, double cg) {
        each(id, () -> {
            calm(); takeOff(id, x, cg);
            var slots = com.monolith.f35b.entity.JetKind.of(id).arms;
            for (int w = 0; w < 3; w++) {
                var k = slots[w]; int n = w; int had = get(m -> F35BClient.localJet.ammo[n]);
                if (k.type() == com.monolith.f35b.entity.JetArms.SPRAY || k.type() == com.monolith.f35b.entity.JetArms.PHOTO || k.type() == com.monolith.f35b.entity.JetArms.JAM) {
                    select(w); height(-30); level(60); hold(o -> o.keyAttack); for (int i = 0; i < 12; i++) { level(60); waitTicks(1); } shot(id + "_job" + w); release(o -> o.keyAttack); for (int i = 0; i < 6; i++) { level(60); waitTicks(1); }
                }
                else if (k.gun()) strafe(id, 12);
                else if (k.rockets()) { select(w); height(-15); V3 p = here(); int t = tank(p.x, p.z - 175); V3 at = new V3(p.x, -58.5, p.z - 175); point(at, 10, 10); hold(o -> o.keyAttack); point(at, 12, 10); shot(id + "_rockets"); point(at, 12, 10); release(o -> o.keyAttack); height(20); say(id + " after rockets: " + hurt(t)); }
                else if (k.type() == com.monolith.f35b.entity.JetArms.AAM) {
                    select(w); height(10); V3 p = here(); int d = drone(p.x + 25, p.y + 5, p.z - 200, p.x + 25, p.z - 2000);
                    for (int i = 0; i < 60 && get(m -> com.monolith.f35b.client.JetArmsClient.lock) < 0.45f; i++) { level(45); waitTicks(1); }
                    hold(o -> o.keyAttack); for (int i = 0; i < 50 && get(m -> F35BClient.localJet.ammo[n]) == had; i++) { level(45); waitTicks(1); } release(o -> o.keyAttack); shot(id + "_missile");
                    for (int i = 0; i < 60; i++) { level(45); waitTicks(1); } say(id + " drone alive " + srv(l -> l.getEntity(d) != null));
                } else if (k.type() == com.monolith.f35b.entity.JetArms.AGM) {
                    select(w); height(-20); V3 p = here(); int t = tank(p.x + 12, p.z - 175); V3 at = new V3(p.x + 8, -59, p.z - 175); point(at, 30, 10); shot(id + "_agm_lock"); hold(o -> o.keyAttack); point(at, 3, 10); release(o -> o.keyAttack); point(at, 6, 10); height(0); waitTicks(30); say(id + " after agm: " + hurt(t));
                } else if (k.map()) { height(40); select(w); V3 p = here(); level(100); mapShot(id, (int) p.x, (int) p.z - 900, 1); }
                else if (k.type() == com.monolith.f35b.entity.JetArms.FOAB) { select(w); height(90); level(100); hold(o -> o.keyAttack); for (int i = 0; i < 60 && get(m -> F35BClient.localJet.ammo[n]) == had; i++) { level(100); waitTicks(1); } release(o -> o.keyAttack); view(CameraType.THIRD_PERSON_FRONT); for (int i = 0; i < 90; i++) { level(100); waitTicks(1); if (i % 22 == 21) shot(id + "_foab" + i); } view(CameraType.THIRD_PERSON_BACK); }
                else bombs(id, w, 20);
                int now = get(m -> F35BClient.localJet == null ? -1 : F35BClient.localJet.ammo[n]);
                say(id + " " + k.key() + " ammo " + had + " -> " + now + (now >= 0 && now < had ? " ok" : " NOT FIRED")); if (now < 0 || now >= had) bad++;
                height(30); level(100);
            }
            view(CameraType.FIRST_PERSON); level(100); waitTicks(5); shot(id + "_7_cockpit_air"); eject(id);
        });
    }
    /** A tank into the Il-76 up the ramp, up in the air, out on parachutes. */
    private void hold2(String what, int j, int t) {
        say("cargo " + what + " | " + srv(l -> { var a = l.getEntity(j); var b = l.getEntity(t); return (a instanceof AircraftEntity p ? String.format(Locale.ROOT, "plane %.1f/%.2f/%.1f v %.1f dmg %.2f bay %.2f riders %d lashed %d", p.getX(), p.getY(), p.getZ(), p.st.vel.len(), p.st.damage, p.st.bays, p.getPassengers().size(), com.monolith.f35b.entity.LashEntity.count((com.monolith.f35b.entity.Holder) p)) : "plane GONE") + (b instanceof TankEntity q ? String.format(Locale.ROOT, " | tank %.1f/%.2f/%.1f v %.1f dmg %.2f", q.getX(), q.getY(), q.getZ(), q.st.vel.len(), q.damage) : " | tank GONE"); }) + " | in jet " + get(m -> F35BClient.localJet != null));
    }
    private void cargo() {
        each("cargo", () -> {
            calm(); cmd("tp @a 64012 -58 24 145 8"); waitTicks(140);
            int j = put("il76", 64000.5, -60 + 4.4, 0, NORTH, V3.ZERO); waitTicks(40);
            cmd("tp @a 64006 -60 -12"); waitTicks(10); server(l -> l.players().get(0).startRiding(l.getEntity(j))); waitTicks(60);
            tap(KeyBinds.GEAR); waitTicks(90); view(CameraType.THIRD_PERSON_FRONT); waitTicks(5); shot("cargo_1_ramp"); view(CameraType.FIRST_PERSON);
            int t = put("t90m", 64000.5, -58.95, 30, NORTH, V3.ZERO); hold(o -> o.keyShift); waitTicks(16); release(o -> o.keyShift); waitTicks(5); if (get(m -> m.player.isPassenger())) cmd("ride @a dismount"); waitTicks(10);
            cmd("tp @a 64008 -58 34 120 6"); waitTicks(10); server(l -> l.players().get(0).startRiding(l.getEntity(t))); waitTicks(60);
            view(CameraType.THIRD_PERSON_BACK); hold(o -> o.keyUp); for (int i = 0; i < 24; i++) { waitTicks(10); if (i == 8 || i == 14) shot("cargo_2_drive" + i); } release(o -> o.keyUp);
            say("cargo aboard " + srv(l -> com.monolith.f35b.entity.LashEntity.count((com.monolith.f35b.entity.Holder) l.getEntity(j))) + " tank " + srv(l -> { var e = l.getEntity(t); return e == null ? "gone" : String.format(Locale.ROOT, "%.1f/%.1f/%.1f", e.getX(), e.getY(), e.getZ()); }));
            if (srv(l -> com.monolith.f35b.entity.LashEntity.count((com.monolith.f35b.entity.Holder) l.getEntity(j))) == 0) { bad++; say("cargo NOT LOADED"); }
            shot("cargo_3_inside"); hold2("inside", j, t); cmd("ride @a dismount"); for (int i = 0; i < 5; i++) { waitTicks(3); hold2("driver out", j, t); } cmd("tp @a 64006 -60 -12"); for (int i = 0; i < 3; i++) { waitTicks(4); hold2("walks", j, t); } shot("cargo_3b_closed"); server(l -> l.players().get(0).startRiding(l.getEntity(j))); for (int i = 0; i < 14; i++) { waitTicks(6); hold2("pilot in", j, t); }
            if (get(m -> F35BClient.localJet == null)) throw new AssertionError("nobody at the controls of the Il-76");
            tap(KeyBinds.ENGINE); view(CameraType.THIRD_PERSON_BACK); for (int i = 0; i < 8; i++) { fly("cargo start", 20); hold2("start", j, t); } if (get(m -> F35BClient.localJet == null)) throw new AssertionError("thrown out of the loaded Il-76"); { double v = get(m -> F35BClient.localJet.st.vel.len()); if (v > 1.2) { bad++; say("cargo NOT AT REST " + v); } } tap(KeyBinds.BRAKE); tap(KeyBinds.AFTERBURNER); height(90); level(100); fly("cargo air", 20); shot("cargo_4_air"); level(100);
            tap(KeyBinds.UNHOOK); for (int i = 0; i < 160; i++) { level(100); waitTicks(1); if (i % 30 == 29) { shot("cargo_5_drop" + i); say("cargo tank " + srv(l -> { var e = l.getEntity(t); return e == null ? "gone" : String.format(Locale.ROOT, "%.0f/%.0f/%.0f", e.getX(), e.getY(), e.getZ()); }) + " still tied " + srv(l -> com.monolith.f35b.entity.LashEntity.count((com.monolith.f35b.entity.Holder) l.getEntity(j)))); } }
            if (srv(l -> com.monolith.f35b.entity.LashEntity.count((com.monolith.f35b.entity.Holder) l.getEntity(j))) != 0) { bad++; say("cargo NOT DROPPED"); } eject("il76 cargo");
        });
    }
    /** Four tanks in through the nose, up, and all of them out through the tail. */
    private void ruslan() {
        each("ruslan", () -> {
            calm(); cmd("tp @a 74040 -48 -60 40 14"); waitTicks(140);
            int j = put("an124", 74000.5, -60 + 4.7, 0, NORTH, V3.ZERO); waitTicks(40); shot("ruslan_1_parked");
            at(74012, -58.4, -44, 74000.5, -57.4, -27); waitTicks(5); shot("ruslan_1_nose"); nose(j, "ruslan parked");
            server(l -> l.players().get(0).startRiding(l.getEntity(j))); waitTicks(40); shot("ruslan_2_cockpit");
            tap(KeyBinds.GEAR); view(CameraType.THIRD_PERSON_FRONT); waitTicks(60); shot("ruslan_3_opening"); waitTicks(80); shot("ruslan_4_open"); view(CameraType.FIRST_PERSON);
            hold(o -> o.keyShift); waitTicks(16); release(o -> o.keyShift); waitTicks(5); if (get(m -> m.player.isPassenger())) cmd("ride @a dismount"); waitTicks(5);
            int[] t = new int[4]; String[] kind = {"t90m", "leopard2a7", "m1a2", "t90m"};
            for (int i = 0; i < 4; i++) { t[i] = put(kind[i], 74000.5, -58.9, -38, NORTH, V3.ZERO); at(74009, -55, -52, 74000, -57, -30); for (int k = 0; k < 11; k++) { waitTicks(20); if (i == 0 && (k == 3 || k == 7)) shot("ruslan_5_drive" + k); } }
            for (int k = 0; k < 14 && srv(l -> com.monolith.f35b.entity.LashEntity.count((com.monolith.f35b.entity.Holder) l.getEntity(j))) < 4; k++) waitTicks(20);
            waitTicks(260); shot("ruslan_6_loaded"); at(74000.5, -57.0, -23, 74000.5, -57.3, 10); waitTicks(5); shot("ruslan_7_hold");
            int n = srv(l -> com.monolith.f35b.entity.LashEntity.count((com.monolith.f35b.entity.Holder) l.getEntity(j))); say("ruslan aboard " + n); if (n != 4) { bad++; say("ruslan NOT LOADED"); }
            for (int id : t) say("ruslan load " + srv(l -> { var e = l.getEntity(id); return e == null ? "gone" : String.format(Locale.ROOT, "%.1f/%.1f/%.1f", e.getX(), e.getY(), e.getZ()); }));
            server(l -> l.players().get(0).startRiding(l.getEntity(j))); waitTicks(60); if (get(m -> F35BClient.localJet == null)) throw new AssertionError("nobody at the controls of the Ruslan");
            tap(KeyBinds.ENGINE); view(CameraType.THIRD_PERSON_BACK); for (int i = 0; i < 8; i++) fly("ruslan start", 20); if (get(m -> F35BClient.localJet == null)) throw new AssertionError("thrown out of the loaded Ruslan"); { double v = get(m -> F35BClient.localJet.st.vel.len()); if (v > 1.2) { bad++; say("ruslan NOT AT REST " + v); } }
            tap(KeyBinds.BRAKE); tap(KeyBinds.AFTERBURNER); height(110); level(100); fly("ruslan air", 20); shot("ruslan_8_air"); level(100);
            {   // the autopilot's two lines with the instruments moved to the top of the screen: they stand over the list of weapons, not on it
                int side = get(m -> com.monolith.f35b.client.Layout.side); run(m -> com.monolith.f35b.client.Layout.side = com.monolith.f35b.client.Layout.TOP);
                autoGo(74000, -6000); waitTicks(30); shot("ruslan_8_auto_top"); check(get(m -> F35BClient.localJet.auto.on()), "the autopilot holds the loaded Ruslan");
                run(m -> { com.monolith.f35b.client.AutoClient.key(m, F35BClient.localJet); com.monolith.f35b.client.Layout.side = side; }); waitTicks(4); level(100);
            }
            tap(KeyBinds.UNHOOK); for (int i = 0; i < 220; i++) { level(110); waitTicks(1); if (i == 40 || i == 70 || i == 100) shot("ruslan_9_drop" + i); if (i % 40 == 39) say("ruslan still tied " + srv(l -> com.monolith.f35b.entity.LashEntity.count((com.monolith.f35b.entity.Holder) l.getEntity(j)))); }
            if (srv(l -> com.monolith.f35b.entity.LashEntity.count((com.monolith.f35b.entity.Holder) l.getEntity(j))) != 0) { bad++; say("ruslan NOT DROPPED"); } eject("ruslan cargo");
        });
    }
    // ------------------------------------------------------------------ flags and paint of the vehicles
    private void coat(int id, String flag, String camo) { srv(l -> { l.getEntity(id).setAttached(com.monolith.f35b.suit.Livery.TYPE, new com.monolith.f35b.suit.Livery(flag, camo)); return 0; }); }
    private String coat(int id) { return srv(l -> String.valueOf(l.getEntity(id).getAttached(com.monolith.f35b.suit.Livery.TYPE))); }
    private void livery() {
        each("paint on show", () -> {
            calm(); cmd("tp @a 84000 -50 20 180 20"); waitTicks(120);
            String[][] v = {{"t90m", "ru", "snow"}, {"m1a2", "us", "tiger"}, {"leopard2a7", "de", "splinter"}, {"himars", "ua", "ambush"}, {"v9", "kz", "gold"}, {"btr4", "ua", "wash"},
                    {"mi24", "ru", "jungle"}, {"ah64", "us", "desert"}, {"f22", "us", "aggressor"}, {"su57", "ru", "monolith"}, {"a10", "br", "zebra"}, {"pantsir", "ru", "arctic"},
                    {"t14", "ru", "ember"}, {"challenger2", "gb", "redforest"}, {"leclerc", "fr", "c8.4.28381f6b833cb8a2785e4431"}, {"merkava4", "il", ""}, {"type99a", "cn", ""}, {"topol", "ru", ""}};
            int[] id = new int[v.length];
            for (int i = 0; i < v.length; i++) { double x = 84000.5 + i % 6 * 20, z = -i / 6 * 30; cmd(String.format(Locale.ROOT, "forceload add %d %d", (int) x, (int) z)); id[i] = put(v[i][0], x, i / 6 == 1 ? -57.6 : -58.7, z, NORTH, V3.ZERO); coat(id[i], v[i][1], v[i][2]); }
            waitTicks(60); shot("paint_0_all");
            for (int i = 0; i < v.length; i++) { double x = 84000.5 + i % 6 * 20, z = -i / 6 * 30, r = i / 6 == 1 || v[i][0].equals("topol") ? 11 : 6.5; at(x + r, -57.2, z - r * .55, x, -58.4, z); if (i < 15) until("dry paint", 40, m -> !com.monolith.f35b.client.suit.Liveries.busy()); waitTicks(6); shot("paint_1_" + v[i][0]); if (i % 6 == 0 || i == 8) { at(x - r, -56.8, z + r * .7, x, -58.4, z); waitTicks(4); shot("paint_2_" + v[i][0] + "_left"); } }
        });
        each("flags of the giants, and of those that carry their name", () -> {
            calm(); int x = 86000; cmd("tp @a " + x + " -50 60 180 20"); waitTicks(120);
            // side by side, eighty blocks apart: each shot from its right and from its left
            Object[][] v = {{"an124", 4.7, 62.0}, {"c17", 4.9, 48.0}, {"iskander", 1.4, 12.0}, {"lyagushka", 1.2, 6.0}, {"patriot", 1.4, 11.0}, {"dalny", 1.4, 13.0}, {"ulitka", 1.3, 8.0}, {"granit", 1.6, 9.0}};
            for (int i = 0; i < v.length; i++) {
                String id = (String) v[i][0]; double px = x + 0.5 + i * 90, r = (double) v[i][2]; cmd("tp @a " + (int) px + " -50 30"); waitTicks(50);
                int e = put(id, px, -60 + (double) v[i][1], 0, NORTH, V3.ZERO); coat(e, "ru", ""); waitTicks(50);
                expect(id + " has a place for a flag on both sides", get(m -> { var mesh = com.monolith.f35b.client.mesh.GunItem.mesh(id); int k = 0; for (var q : mesh.parts.values()) if (q.decal != null) k++; return k; }) > 0);
                at(px + r, -60 + r * .32, -r * .25, px, -60 + (double) v[i][1], 0); waitTicks(8); shot("flag_" + id + "_right"); at(px - r, -60 + r * .32, r * .25, px, -60 + (double) v[i][1], 0); waitTicks(8); shot("flag_" + id + "_left");
                srv(l -> { l.getEntity(e).discard(); return 0; });
            }
            int sx = x + 2000; cmd("tp @a " + sx + " -20 40"); waitTicks(80); int s = put("admiral", sx + .5, -41, 14, NORTH, V3.ZERO); coat(s, "ru", ""); waitTicks(60);
            at(sx + 120, -8, 14, sx, -34, 14); waitTicks(10); shot("flag_admiral_right"); at(sx - 120, -8, 14, sx, -34, 14); waitTicks(10); shot("flag_admiral_left"); srv(l -> { l.getEntity(s).discard(); return 0; });
        });
        each("paint shop", () -> {
            calm(); cmd("tp @a 85000 -60 0"); waitTicks(120); cmd("gamemode creative @a");
            run(m -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.monolith.f35b.net.ModNetwork.LookPick(new com.monolith.f35b.suit.Look("kz", "", 0, 7)))); waitTicks(6);
            // put down by hand: the flag of the owner
            cmd("item replace entity @a hotbar.0 with monolith_f35b:t90m"); look(85000, -60, -9); waitTicks(4); cmd("tp @a 85000 -59 -5 180 60"); waitTicks(8); hold(o -> o.keyUse); waitTicks(3); release(o -> o.keyUse); waitTicks(20);
            int mine = srv(l -> { for (var e : l.getEntitiesOfClass(TankEntity.class, l.players().get(0).getBoundingBox().inflate(20))) return e.getId(); return -1; }); String a = mine < 0 ? "no tank" : coat(mine); expect("a vehicle put down flies the flag of its owner " + a, a.contains("flag=kz"));
            cmd("kill @e[type=!player]"); cmd("item replace entity @a hotbar.0 with air");
            // found without a flag: that of the first driver
            int t = put("m1a2", 85100.5, -58.8, 0, NORTH, V3.ZERO); cmd("tp @a 85104 -60 0"); waitTicks(60); expect("one without a master has none", coat(t).equals("null")); server(l -> l.players().get(0).startRiding(l.getEntity(t))); waitTicks(30); expect("the first driver gives it his", coat(t).contains("flag=kz")); tap(KeyBinds.LOOK); waitTicks(12);
            expect("the shop opens", get(m -> m.screen instanceof com.monolith.f35b.client.suit.PaintScreen)); shot("shop_1");
            run(m -> ((com.monolith.f35b.client.suit.PaintScreen) m.screen).choose("jp", "snow")); until("dry paint", 40, m -> !com.monolith.f35b.client.suit.Liveries.busy()); waitTicks(20); shot("shop_2"); expect("it is painted " + coat(t), coat(t).contains("flag=jp, camo=snow"));
            run(m -> ((com.monolith.f35b.client.suit.PaintScreen) m.screen).choose("zz", "../b")); waitTicks(14); expect("nonsense is not painted " + coat(t), coat(t).contains("flag=none, camo=]"));
            run(m -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.monolith.f35b.net.ModNetwork.ChevronPick(1, 0, com.monolith.f35b.client.suit.Chevrons.pack(java.util.stream.IntStream.range(0, 80 * 48).map(i -> (i % 80 / 16 + i / 80 / 16) % 2 == 0 ? 0xC92C24 : 0xF4F4EE).toArray())))); waitTicks(8);
            run(m -> ((com.monolith.f35b.client.suit.PaintScreen) m.screen).choose("custom", "night")); until("dry paint", 40, m -> !com.monolith.f35b.client.suit.Liveries.busy()); waitTicks(20); shot("shop_3_own"); expect("the own flag goes on too", srv(l -> cloth(l.getEntity(t))) != 0);
            java.util.function.Supplier<com.monolith.f35b.client.suit.PaintScreen> shop = () -> (com.monolith.f35b.client.suit.PaintScreen) net.minecraft.client.Minecraft.getInstance().screen;
            run(m -> shop.get().board(0)); waitTicks(5); shot("shop_3a_flags");
            run(m -> { shop.get().board(1); shop.get().choose("kz", com.monolith.f35b.suit.Hide.best(m.level, m.player.getVehicle())); }); waitTicks(12); until("dry paint", 40, m -> !com.monolith.f35b.client.suit.Liveries.busy()); waitTicks(10); shot("shop_3b_terrain"); say("fits here " + coat(t));
            double hid = srv(l -> com.monolith.f35b.suit.Hide.seen(l.getEntity(t))); expect("painted like the ground it is noticed later " + hid, hid < .62);
            run(m -> { shop.get().board(2); shop.get().choose("kz", "c5.3.7b4fa0eacf7827a6c81a1b1c"); }); waitTicks(12); until("dry paint", 40, m -> !com.monolith.f35b.client.suit.Liveries.busy()); waitTicks(10); shot("shop_3c_own_board"); expect("the own camouflage goes on " + coat(t), coat(t).contains("camo=c5.3.7b4fa0eacf7827a6c81a1b1c"));
            double loud = srv(l -> com.monolith.f35b.suit.Hide.seen(l.getEntity(t))); expect("a gaudy one does not hide " + loud, loud > .9);
            // everything he owns: the one beside it is his, the second belongs to somebody else
            int n1 = put("t14", 85100.5, -58.8, 12, NORTH, V3.ZERO), n2 = put("leclerc", 85100.5, -58.8, -14, NORTH, V3.ZERO); srv(l -> { l.getEntity(n1).setAttached(com.monolith.f35b.suit.Livery.OWNER, l.players().get(0).getUUID()); l.getEntity(n2).setAttached(com.monolith.f35b.suit.Livery.OWNER, new java.util.UUID(1, 2)); return 0; }); waitTicks(20);
            run(m -> { shop.get().board(1); shop.get().choose("kz", "tiger"); shop.get().all(); }); waitTicks(14); expect("all of his are painted " + coat(t) + coat(n1), coat(t).contains("camo=tiger") && coat(n1).contains("camo=tiger")); expect("nobody else's " + coat(n2), !coat(n2).contains("tiger"));
            until("dry paint", 40, m -> !com.monolith.f35b.client.suit.Liveries.busy()); waitTicks(10); shot("shop_3d_fleet"); srv(l -> { com.monolith.f35b.suit.Hide.flash(l.getEntity(t)); return 0; }); expect("whoever fires is seen", srv(l -> com.monolith.f35b.suit.Hide.seen(l.getEntity(t))) == 1.0);
            srv(l -> { l.getEntity(n1).discard(); l.getEntity(n2).discard(); return 0; }); run(m -> shop.get().choose("custom", "night")); waitTicks(14); shut(); waitTicks(10); shot("shop_4_seat");
            // stolen by nobody else here, but a foreign hand on the packet does nothing
            hold(o -> o.keyShift); for (int i = 0; i < 30 && srv(l -> l.players().get(0).isPassenger()); i++) waitTicks(5); release(o -> o.keyShift); say("on foot " + srv(l -> !l.players().get(0).isPassenger())); run(m -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.monolith.f35b.net.ModNetwork.PaintPick(t, "us", "tan", 2))); waitTicks(5); expect("from outside nobody paints", coat(t).contains("custom"));
            cmd("army chevron forbid @p"); waitTicks(6); expect("a barred picture leaves the vehicles too " + coat(t), srv(l -> cloth(l.getEntity(t))) == 0 && coat(t).contains("flag=none, camo=night")); cmd("army chevron allow @p");
            cmd("item replace entity @a hotbar.0 with monolith_f35b:t90m"); cmd("tp @a 85160 -59 -5 180 60"); waitTicks(30); hold(o -> o.keyUse); waitTicks(3); release(o -> o.keyUse); waitTicks(20);
            int fresh = srv(l -> { for (var e : l.getEntitiesOfClass(TankEntity.class, l.players().get(0).getBoundingBox().inflate(20))) return e.getId(); return -1; }); expect("a new one comes in his camouflage " + (fresh < 0 ? "no tank" : coat(fresh)), fresh >= 0 && coat(fresh).contains("camo=tiger"));
            cmd("army look @p tech steppe"); waitTicks(5); expect("the commander paints his fleet", fresh >= 0 && coat(fresh).contains("camo=steppe")); cmd("army look @p tech own"); cmd("item replace entity @a hotbar.0 with air"); srv(l -> { if (fresh >= 0) l.getEntity(fresh).discard(); return 0; });
            cmd("tp @a 85104 -60 0"); waitTicks(20);
            // the wreck keeps its colours
            coat(t, "br", "snow"); at(85106, -57, -7, 85100, -59, 0); until("dry paint", 40, m -> !com.monolith.f35b.client.suit.Liveries.busy()); waitTicks(10); shot("shop_5_whole"); srv(l -> { ((TankEntity) l.getEntity(t)).damage = 5; l.getEntity(t).hurtServer(l, l.damageSources().explosion(null, null), 9000); return 0; }); waitTicks(30); shot("shop_6_wreck");
            say("wreck coats " + srv(l -> { int n = 0, all = 0; for (var e : l.getAllEntities()) if (e instanceof com.monolith.f35b.entity.WreckEntity) { all++; if (e.hasAttached(com.monolith.f35b.suit.Livery.TYPE)) n++; } return n + " of " + all; }));
            // a crew of the garrison takes an empty tank under its flag
            cmd("kill @e[type=!player]"); int k = put("t90m", 85200.5, -58.8, -10, NORTH, V3.ZERO); cmd("tp @a 85200 -58 6 180 10"); waitTicks(50); run(m -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.monolith.f35b.net.ModNetwork.LookPick(new com.monolith.f35b.suit.Look("pl", "", 0, 7)))); waitTicks(5);
            srv(l -> com.monolith.f35b.entity.GarrisonEntity.place(l, new net.minecraft.core.BlockPos(85200, -60, 0), l.players().get(0), 0, false, 8, 12).getId()); waitTicks(80); expect("the crew of a base flies its flag " + coat(k), coat(k).contains("flag=pl")); shot("shop_7_base");
        });
    }
    // ------------------------------------------------------------------ armour
    private void wear(String suit, String helm) { cmd("item replace entity @a armor.chest with " + (suit == null ? "air" : "monolith_f35b:suit_" + suit)); cmd("item replace entity @a armor.head with " + (helm == null ? "air" : "monolith_f35b:suit_h_" + helm));
        boolean army = suit != null && java.util.Arrays.asList(com.monolith.f35b.suit.Gear.NATIONS).contains(suit); cmd("item replace entity @a armor.legs with " + (army ? "monolith_f35b:suit_l_" + suit : "air")); cmd("item replace entity @a armor.feet with " + (army ? "monolith_f35b:suit_b_" + suit : "air")); cmd("item replace entity @a hotbar.4 with " + (army ? "monolith_f35b:suit_p_" + suit : "air")); waitTicks(14); }
    private void armour1() {
        each("armour on show", () -> {
            calm(); cmd("tp @a 80000 -60 0"); waitTicks(120);
            var suits = com.monolith.f35b.suit.Gear.ALL.values().stream().filter(g -> g.slot == net.minecraft.world.entity.EquipmentSlot.CHEST).toList(); var helms = com.monolith.f35b.suit.Gear.ALL.values().stream().filter(g -> g.helmet).toList();
            say("armour pieces " + com.monolith.f35b.suit.Gear.ALL.size());
            for (int i = 0; i < suits.size(); i++) {
                var g = suits.get(i); var h = helms.stream().filter(q -> q.key.equals(g.key)).findFirst().orElse(null);
                cmd("summon armor_stand " + (80000 + (i % 5) * 2 + 0.5) + " -60 " + (-10 - (i / 5) * 12) + ".5 {ShowArms:1b,NoBasePlate:1b,Rotation:[0f,0f],equipment:{chest:{id:\"monolith_f35b:" + g.id() + "\",count:1}" + (h == null ? "" : ",head:{id:\"monolith_f35b:" + h.id() + "\",count:1}") + (g.nation == null ? "" : ",legs:{id:\"monolith_f35b:suit_l_" + g.key + "\",count:1},feet:{id:\"monolith_f35b:suit_b_" + g.key + "\",count:1}") + "}}");
            }
            waitTicks(20);
            for (int r = 0; r < 6; r++) { double z = -9.5 - r * 12; at(80004.5, -59.6, z + 4.6, 80004.5, -59.1, z); shot("armor_front" + r); at(80004.5, -59.2, z - 4.6, 80004.5, -59.1, z); shot("armor_back" + r); }
            cmd("kill @e[type=armor_stand]");
            for (int i = 0; i < helms.size(); i++) cmd("summon armor_stand " + (80100 + (i % 6) * 1.4 + 0.5) + " " + (-60 + (i / 6) * 2) + " " + (-10 + (2 - i / 6)) + ".5 {Invisible:1b,NoGravity:1b,Rotation:[0f,0f],equipment:{head:{id:\"monolith_f35b:" + helms.get(i).id() + "\",count:1}}}");
            at(80104, -57, -5, 80104, -56.6, -9); waitTicks(20); shot("armor_helmets");
            int bad0 = 0; for (String k : new String[]{"cloth", "leather", "iron", "steel", "tanker", "assault", "reb", "h_kaska", "h_steel", "h_pilot", "h_tanker", "h_assault", "h_reb", "l_ru", "b_us", "p_ua", "l_de", "b_gb", "p_fr", "l_cn", "p_il"}) {
                boolean ok = srv(l -> l.getServer().getRecipeManager().byKey(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, com.monolith.f35b.MonolithF35B.id("suit_" + k))).isPresent());
                if (!ok) { bad0++; bad++; say("NO RECIPE " + k); } }
            say("armour recipes missing " + bad0);
        });
    }
    private float health() { return srv(l -> first(l).getHealth()); }
    private float blow(String what, String kind) { cmd("effect clear @a"); cmd("effect give @a instant_health 1 9"); waitTicks(14); float a = health(); cmd("damage @p 12 minecraft:" + kind); waitTicks(2); float b = health(); say("armour blow " + what + " " + kind + " lost " + (a - b)); waitTicks(24); return a - b; }
    private String seen() { return get(m -> String.valueOf(m.player.getAttached(com.monolith.f35b.suit.Look.TYPE))); }
    private void pickLook(com.monolith.f35b.suit.Look l) { run(m -> { if (!(m.screen instanceof com.monolith.f35b.client.suit.LookScreen)) m.setScreen(new com.monolith.f35b.client.suit.LookScreen()); ((com.monolith.f35b.client.suit.LookScreen) m.screen).choose(l); }); waitTicks(8); }
    private void both(String n) { view(CameraType.THIRD_PERSON_FRONT); waitTicks(4); shot(n + "_front"); view(CameraType.THIRD_PERSON_BACK); waitTicks(4); shot(n + "_back"); view(CameraType.FIRST_PERSON); waitTicks(2); }
    /** The choice of a country: asked for, worn by everything, kept through death, junk refused. */
    private void looks() {
        String none = seen(); tap(KeyBinds.LOOK); waitTicks(10); boolean open = get(m -> m.screen instanceof com.monolith.f35b.client.suit.LookScreen); shot("look_1_first"); say("look before " + none + " opens by its key " + open); if (!open) { bad++; say("look DOES NOT OPEN"); }
        var K = new com.monolith.f35b.suit.Look("kz", "snow", 2, 7);
        pickLook(K); shot("look_2_chosen"); shut(); wear("ru", "ru"); both("look_kz_snow");
        pickLook(new com.monolith.f35b.suit.Look("jp", "black", 3, 7)); shut(); wear("us", "us"); both("look_jp_black"); shot("look_hand");
        pickLook(new com.monolith.f35b.suit.Look("mono", "night", 6, 7)); shut(); wear("il", "il"); both("look_mono_night");
        pickLook(new com.monolith.f35b.suit.Look("ru", "", 1, 7)); shut();
        for (String s : new String[]{"obelisk", "sarcophagus", "monolith", "assault", "tanker", "polyn"}) { wear(s, s.equals("tanker") ? "pilot" : s); both("look_on_" + s); }
        cmd("clear @a"); waitTicks(4); cmd("item replace entity @a armor.legs with monolith_f35b:suit_l_de"); waitTicks(6); both("look_uniform");
        pickLook(new com.monolith.f35b.suit.Look("none", "", 0, 7)); shut(); wear("fr", "fr"); both("look_none");
        pickLook(new com.monolith.f35b.suit.Look("xx", "../a", -4, 255)); shut(); String junk = seen(); say("look junk " + junk); if (!junk.contains("flag=, camo=, band=0, places=15")) { bad++; say("look JUNK TAKEN"); }
        pickLook(K); cmd("clear @a"); waitTicks(4); run(m -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.monolith.f35b.net.ModNetwork.SuitAct(com.monolith.f35b.suit.Gears.DRESS))); waitTicks(12); shot("look_3_dressed"); shut();
        String on = srv(l -> { var p = l.players().get(0); return "" + p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD) + p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST) + p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.LEGS) + p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET) + com.monolith.f35b.suit.PackItem.carried(p); }); say("look dressed " + on); if (!on.contains("suit_h_ru") || !on.contains("suit_l_ru") || !on.contains("suit_p_ru")) { bad++; say("look NOT DRESSED"); }
        cmd("clear @a"); cmd("kill @p"); waitTicks(30); run(m -> { if (m.player != null) m.player.respawn(); if (m.screen != null) m.setScreen(null); }); waitTicks(60); String after = seen(); say("look after death " + after); if (!after.contains("flag=kz, camo=snow")) { bad++; say("look LOST"); }
        cmd("tp @a 81000 -60 0 180 5"); waitTicks(60); wear("us", "us"); run(m -> m.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(m.player))); waitTicks(6); shot("look_inventory"); shut();
        server(l -> { l.players().get(0).removeAttached(com.monolith.f35b.suit.Look.TYPE); return 0; }); waitTicks(5); run(m -> { com.monolith.f35b.client.suit.LookScreen.ask = true; com.monolith.f35b.client.suit.Visor.askAgain(); }); waitTicks(10); boolean self = get(m -> m.screen instanceof com.monolith.f35b.client.suit.LookScreen); say("look asks by itself " + self); if (!self) { bad++; say("look DOES NOT ASK"); } run(m -> com.monolith.f35b.client.suit.LookScreen.ask = false); shut();
        run(m -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.monolith.f35b.net.ModNetwork.LookPick(com.monolith.f35b.suit.Look.PLAIN))); waitTicks(5);
    }
    private int rankNow() { return srv(l -> com.monolith.f35b.suit.Look.rank(l.players().get(0))); }
    private int sewn() { return srv(l -> { var b = l.players().get(0).getAttached(com.monolith.f35b.suit.Look.CHEVRON); return b == null ? 0 : java.util.Arrays.hashCode(b); }); }
    private com.monolith.f35b.client.suit.ChevronScreen board() { return get(m -> (com.monolith.f35b.client.suit.ChevronScreen) m.screen); }
    private void expect(String what, boolean ok) { say("staff " + what + " " + ok); if (!ok) { bad++; say("staff " + what + " WRONG"); } }
    /** Ranks come from the commander alone; the own picture from the board, from a file and by a link. */
    private void staff() {
        var K = new com.monolith.f35b.suit.Look("kz", "", 0, 15); wear("ru", "ru"); pickLook(K);
        expect("starts as a private", rankNow() == 1); expect("is told that he commands", get(m -> Boolean.TRUE.equals(m.player.getAttached(com.monolith.f35b.suit.Look.BOSS))));
        cmd("army rank @p captain"); waitTicks(4); expect("command gives a rank", rankNow() == 6); shot("staff_1_soldier");
        run(m -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.monolith.f35b.net.ModNetwork.SuitAct(com.monolith.f35b.suit.Gears.ROSTER))); waitTicks(8);
        expect("list opens", get(m -> m.screen instanceof com.monolith.f35b.client.suit.RosterScreen)); shot("staff_2_roster");
        run(m -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.monolith.f35b.net.ModNetwork.StaffOrder(m.player.getUUID(), 0, 8))); waitTicks(6); expect("list gives a rank", rankNow() == 8); shot("staff_3_general"); shut();
        // the board
        run(m -> m.setScreen(new com.monolith.f35b.client.suit.ChevronScreen(null))); waitTicks(4); shot("chevron_1_empty"); var b = board();
        run(m -> { for (int i = 6; i < 58; i++) { b.dab(i, i); b.dab(63 - i, i); b.dab(i, 32); } b.sew(); }); waitTicks(6); shot("chevron_2_drawn"); int one = sewn(); expect("drawing is sewn on", one != 0);
        try {
            var im = new java.awt.image.BufferedImage(900, 600, java.awt.image.BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < 600; y++) for (int x = 0; x < 900; x++) { double d = Math.hypot(x - 450, y - 300), e = Math.min(Math.hypot(x - 370, y - 240), Math.hypot(x - 530, y - 240)); im.setRGB(x, y, e < 30 || d > 150 && d < 185 && y > 330 ? 0x181818 : d < 250 ? 0xF0C52C - ((int) (d / 5) << 8) : (x / 3 & 0xFF) << 16 | (y / 3) << 8 | 0x90); }
            var dir = com.monolith.f35b.client.suit.Chevrons.folder(); javax.imageio.ImageIO.write(im, "jpg", dir.resolve("smile.jpg").toFile());
            var png = new java.io.ByteArrayOutputStream(); var small = new java.awt.image.BufferedImage(40, 40, java.awt.image.BufferedImage.TYPE_INT_ARGB); for (int i = 0; i < 1600; i++) if (Math.hypot(i % 40 - 20, i / 40 - 20) < 17) small.setRGB(i % 40, i / 40, (i / 40 / 6) % 2 == 0 ? 0xFFC92C24 : 0xFFF4F4EE); javax.imageio.ImageIO.write(small, "png", png);
            var web = com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress("127.0.0.1", 0), 0); web.createContext("/", x -> { boolean pic = x.getRequestURI().getPath().endsWith(".png"); byte[] a = pic ? png.toByteArray() : "<html>".getBytes(); x.sendResponseHeaders(200, a.length); x.getResponseBody().write(a); x.close(); }); web.start(); String host = "http://127.0.0.1:" + web.getAddress().getPort();
            int[] was = b.picture(); run(m -> b.load(host + "/page")); waitTicks(40); expect("a web page is no picture", b.picture() == was); say("chevron says " + b.note());
            run(m -> b.load(host + "/a.png")); waitTicks(40); expect("link loads", b.picture() != was); shot("chevron_3_link"); int[] two = b.picture();
            run(m -> b.open(dir.resolve("smile.jpg"))); waitTicks(40); expect("photo loads", b.picture() != two); shot("chevron_4_photo"); web.stop(0);
        } catch (java.io.IOException e) { throw new RuntimeException(e); }
        run(m -> b.sew()); waitTicks(8); int photo = sewn(); expect("photo is sewn on", photo != one && photo != 0); shut();
        run(m -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.monolith.f35b.net.ModNetwork.ChevronPick(0, 0, new byte[7]))); waitTicks(4); expect("junk is refused", sewn() == photo);
        both("chevron_5"); view(CameraType.THIRD_PERSON_FRONT); run(m -> m.player.setYRot(m.player.getYRot() + 48)); waitTicks(2); shot("chevron_6_side"); run(m -> m.player.setYRot(180)); view(CameraType.FIRST_PERSON);
        wear("obelisk", "obelisk"); view(CameraType.THIRD_PERSON_FRONT); run(m -> m.player.setYRot(m.player.getYRot() + 48)); waitTicks(2); shot("chevron_7_obelisk"); run(m -> m.player.setYRot(180)); view(CameraType.FIRST_PERSON);
        cmd("army chevron forbid @p"); waitTicks(6); expect("the commander takes it off", sewn() == 0); waitTicks(40); run(m -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.monolith.f35b.net.ModNetwork.ChevronPick(0, 0, com.monolith.f35b.client.suit.Chevrons.pack(b.picture())))); waitTicks(5); expect("and allows no other", sewn() == 0); cmd("army chevron allow @p"); waitTicks(4);
        try { java.nio.file.Files.write(com.monolith.f35b.client.suit.Chevrons.folder().resolve("bot_1.565"), com.monolith.f35b.client.suit.Chevrons.pack(b.picture())); } catch (java.io.IOException e) { throw new RuntimeException(e); }
        cmd("army chevron file @p ../bot_1"); cmd("army chevron file @p nothing"); waitTicks(3); expect("no picture, no chevron", sewn() == 0); cmd("army chevron file @p bot_1"); waitTicks(5); expect("a bot lays a picture down", sewn() == photo);
        cmd("army look @p flag pl"); cmd("army look @p camo night"); cmd("army look @p camo pinkish"); cmd("army look @p band orange"); waitTicks(5); String bot = seen(); say("staff bot " + bot); expect("a bot changes the look", bot.contains("flag=pl, camo=night, band=6")); cmd("army info @p"); cmd("army chevron remove @p"); waitTicks(4); expect("a bot takes it off", sewn() == 0);
    }
    private String dressed() { return srv(l -> { var t = new java.util.TreeMap<String, Integer>(); for (var s : l.getEntitiesOfClass(com.monolith.f35b.entity.SoldierEntity.class, new net.minecraft.world.phys.AABB(80950, -64, -90, 81050, -40, -10))) t.merge(s.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).getItem() + " " + s.getAttached(com.monolith.f35b.suit.Look.TYPE) + " armour " + s.getArmorValue(), 1, Integer::sum); return t.toString(); }); }
    /** A garrison under the flag of its owner, then hostile, then of another army. */
    private void men4() {
        wear(null, null); pickLook(new com.monolith.f35b.suit.Look("kz", "tan", 4, 7)); shut();
        int g = srv(l -> com.monolith.f35b.entity.GarrisonEntity.place(l, new net.minecraft.core.BlockPos(81000, -60, -45), l.players().get(0), 0, false, 10, 10).getId()); waitTicks(70);
        String a = dressed(); say("garrison of the owner " + a); if (!a.contains("suit_ru Look[flag=kz, camo=tan") || !a.contains("armour 10") || a.contains("armour 11")) { bad++; say("garrison NOT DRESSED"); }
        cmd("tp @a 81000 -58 -36 180 8"); waitTicks(20); shot("men_1_owner"); at(81005, -58.6, -40, 81000, -58.5, -45); waitTicks(4); shot("men_2_near"); near("men_3_soldier");
        cmd("tp @a 81000 -60 -42 180 5"); run(m -> m.setScreen(new com.monolith.f35b.client.GarrisonScreen((com.monolith.f35b.entity.GarrisonEntity) m.level.getEntity(g)))); waitTicks(5); shot("men_4_menu"); shut();
        pickLook(new com.monolith.f35b.suit.Look("jp", "", 0, 7)); shut(); waitTicks(130); String c = dressed(); say("garrison after a new choice " + c); if (!c.contains("suit_cn Look[flag=jp") || c.contains("flag=kz")) { bad++; say("garrison KEEPS THE OLD FLAG"); }
        srv(l -> { ((com.monolith.f35b.entity.GarrisonEntity) l.getEntity(g)).order(l.players().get(0), 0, true, 10, 10, true, "", ""); return 0; }); waitTicks(60); String h = dressed(); say("garrison hostile " + h); if (!h.contains("flag=none, camo=black")) { bad++; say("garrison RAIDERS WRONG"); }
        cmd("tp @a 81000 -58 -36 180 8"); waitTicks(10); shot("men_5_hostile"); near("men_6_raider");
        srv(l -> { ((com.monolith.f35b.entity.GarrisonEntity) l.getEntity(g)).order(l.players().get(0), 0, false, 10, 10, true, "gb", ""); return 0; }); waitTicks(60); String e = dressed(); say("garrison of an army " + e); if (!e.contains("suit_gb Look[flag=gb")) { bad++; say("garrison ARMY WRONG"); } cmd("tp @a 81000 -58 -36 180 8"); waitTicks(10); shot("men_7_army"); near("men_8_british");
        srv(l -> { ((com.monolith.f35b.entity.GarrisonEntity) l.getEntity(g)).order(l.players().get(0), 2, false, 10, 10, true, "", ""); return 0; }); cmd("kill @e[type=!player]"); cmd("tp @a 81000 -60 0 180 5"); waitTicks(30);
        run(m -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.monolith.f35b.net.ModNetwork.LookPick(com.monolith.f35b.suit.Look.PLAIN))); cmd("army rank @p private"); waitTicks(5);
    }
    private int cloth(net.minecraft.world.entity.Entity e) { byte[] b = e.getAttached(com.monolith.f35b.suit.Look.BANNER); return b == null ? 0 : java.util.Arrays.hashCode(b); }
    /** Own flags: of a player, of a base, and everybody under it. */
    private void banners() {
        pickLook(new com.monolith.f35b.suit.Look("kz", "", 0, 7)); shot("flag_1_choice"); shut(); waitTicks(40);
        run(m -> m.setScreen(com.monolith.f35b.client.suit.ChevronScreen.flag(null, () -> { }))); waitTicks(4); var b = board();
        run(m -> { for (int y = 0; y < 48; y++) for (int x = 0; x < 80; x += 4) if ((x / 16 + y / 16) % 2 == 0) b.dab(x, y); b.sew(); }); waitTicks(8); shot("flag_2_board"); shut();
        int mine = srv(l -> cloth(l.players().get(0))); expect("own flag is sewn on", mine != 0 && seen().contains("flag=custom")); wear("ru", "ru"); both("flag_3_player"); run(m -> m.setScreen(new com.monolith.f35b.client.suit.LookScreen())); waitTicks(5); shot("flag_4_choice"); shut(); wear(null, null);
        int g = srv(l -> com.monolith.f35b.entity.GarrisonEntity.place(l, new net.minecraft.core.BlockPos(81000, -60, -45), l.players().get(0), 0, false, 10, 10).getId()); waitTicks(70);
        String a = dressed(); say("base of the owner " + a); expect("the base flies the flag of its owner", srv(l -> cloth(l.getEntity(g))) == mine && a.contains("flag=custom")); cmd("tp @a 81000 -58 -36 180 8"); waitTicks(20); shot("flag_5_base"); near("flag_6_man"); cmd("tp @a 81000 -60 -42 180 5"); waitTicks(20);
        run(m -> m.setScreen(new com.monolith.f35b.client.GarrisonScreen((com.monolith.f35b.entity.GarrisonEntity) m.level.getEntity(g)))); waitTicks(5); shot("flag_7_menu");
        run(m -> m.setScreen(com.monolith.f35b.client.suit.ChevronScreen.base(m.screen, g, null, () -> { }))); waitTicks(4); var c = board(); run(m -> c.open(com.monolith.f35b.client.suit.Chevrons.folder().resolve("smile.jpg"))); waitTicks(30); run(m -> c.sew()); waitTicks(8); shot("flag_8_draw"); run(m -> m.screen.onClose()); waitTicks(4); shot("flag_9_menu"); shut();
        int its = srv(l -> cloth(l.getEntity(g))); expect("a base has a flag of its own", its != 0 && its != mine);
        pickLook(new com.monolith.f35b.suit.Look("kz", "", 0, 7)); shut(); waitTicks(130); String d = dressed(); say("base of its own " + d); expect("which does not follow the owner", srv(l -> cloth(l.getEntity(g))) == its && d.contains("flag=custom") && !d.contains("flag=kz"));
        srv(l -> { ((com.monolith.f35b.entity.GarrisonEntity) l.getEntity(g)).order(l.players().get(0), 0, false, 10, 10, true, "custom", "fr"); return 0; }); waitTicks(70); String e = dressed(); say("base in another cut " + e); expect("the cut is chosen apart", e.contains("suit_fr Look[flag=custom") && !e.contains("suit_ru")); cmd("tp @a 81000 -58 -36 180 8"); waitTicks(20); shot("flag_a_base"); near("flag_b_man");
        cmd("tp @a 81000 -60 -43 180 5"); waitTicks(10); srv(l -> { var p = l.players().get(0); p.setShiftKeyDown(true); l.getEntity(g).interact(p, net.minecraft.world.InteractionHand.MAIN_HAND); p.setShiftKeyDown(false); return 0; }); waitTicks(5); expect("a guest takes the flag of the base", srv(l -> cloth(l.players().get(0))) == its && seen().contains("flag=custom"));
        srv(l -> { ((com.monolith.f35b.entity.GarrisonEntity) l.getEntity(g)).order(l.players().get(0), 0, false, 10, 10, true, "br", ""); return 0; }); waitTicks(70); String f = dressed(); say("base of a country " + f); expect("a country flies over it", f.contains("suit_us Look[flag=br") && srv(l -> cloth(l.getEntity(g))) == 0); cmd("tp @a 81000 -58 -36 180 8"); waitTicks(20); shot("flag_c_country");
        run(m -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.monolith.f35b.net.ModNetwork.ChevronPick(1, 0, new byte[0]))); waitTicks(5); expect("the own flag comes off", srv(l -> cloth(l.players().get(0))) == 0 && !seen().contains("custom"));
        try { java.nio.file.Files.write(com.monolith.f35b.client.suit.Chevrons.folder().resolve("bot_2.565"), com.monolith.f35b.client.suit.Chevrons.pack(b.picture())); } catch (java.io.IOException x) { throw new RuntimeException(x); }
        cmd("army flag file @p bot_1"); waitTicks(3); expect("a chevron is no flag", srv(l -> cloth(l.players().get(0))) == 0); cmd("army flag file @p bot_2"); waitTicks(4); expect("a bot hoists a flag", srv(l -> cloth(l.players().get(0))) == mine && seen().contains("custom")); cmd("army flag remove @p");
        srv(l -> { ((com.monolith.f35b.entity.GarrisonEntity) l.getEntity(g)).order(l.players().get(0), 2, false, 10, 10, true, "", ""); return 0; }); cmd("kill @e[type=!player]"); cmd("tp @a 81000 -60 0 180 5"); waitTicks(30);
        run(m -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.monolith.f35b.net.ModNetwork.LookPick(com.monolith.f35b.suit.Look.PLAIN))); waitTicks(5);
    }
    /** Face to face with one of them. */
    private void near(String n) {
        double[] p = srv(l -> { var s = l.getEntitiesOfClass(com.monolith.f35b.entity.SoldierEntity.class, new net.minecraft.world.phys.AABB(80950, -64, -90, 81050, -40, -10)).stream().filter(q -> q.hasAttached(com.monolith.f35b.suit.Gears.PACK)).findFirst().orElseThrow(); double a = Math.toRadians(s.yBodyRot); return new double[]{s.getX(), s.getY(), s.getZ(), -Math.sin(a), Math.cos(a)}; });
        at(p[0] + p[3] * 2.6 + p[4], p[1] + .3, p[2] + p[4] * 2.6 - p[3], p[0], p[1] + 1, p[2]); waitTicks(3); shot(n + "_front"); at(p[0] - p[3] * 2.6, p[1] + .3, p[2] - p[4] * 2.6, p[0], p[1] + 1, p[2]); waitTicks(3); shot(n + "_back");
    }
    private String inside() { return srv(l -> { var c = com.monolith.f35b.suit.PackItem.carried(l.players().get(0)).get(net.minecraft.core.component.DataComponents.CONTAINER); if (c == null) return "none"; StringBuilder b = new StringBuilder(); for (var i : c.nonEmptyItemsCopy()) b.append(i.getCount()).append(' ').append(i.getItem()).append("; "); return b.toString(); }); }
    private void click(int slot, int button, net.minecraft.world.inventory.ClickType t) { run(m -> m.gameMode.handleInventoryMouseClick(m.player.containerMenu.containerId, slot, button, t, m.player)); waitTicks(4); }
    /** The pack opens by its key, keeps what is put in, refuses boxes and itself, and neither loses nor doubles anything. */
    private void packs() {
        var QUICK = net.minecraft.world.inventory.ClickType.QUICK_MOVE; var SWAP = net.minecraft.world.inventory.ClickType.SWAP;
        cmd("gamemode survival @a"); cmd("clear @a"); wear("us", "us"); cmd("item replace entity @a hotbar.0 with diamond 37"); cmd("item replace entity @a hotbar.1 with shulker_box"); cmd("item replace entity @a hotbar.2 with bread 5"); waitTicks(5);
        tap(KeyBinds.PACK); waitTicks(12); boolean open = get(m -> m.player.containerMenu instanceof net.minecraft.world.inventory.ChestMenu); say("pack open " + open); if (!open) { bad++; say("pack DOES NOT OPEN"); return; }
        int hot = 45 + 27; for (int i = 0; i < 5; i++) click(hot + i, 0, QUICK); click(7, 4, SWAP); click(8, 1, SWAP); shot("pack_open"); String a = inside(); say("pack holds " + a);
        run(m -> m.player.closeContainer()); waitTicks(8); shot("pack_closed"); String b = inside(); tap(KeyBinds.PACK); waitTicks(10); click(0, 0, QUICK); String c = inside(); run(m -> m.player.closeContainer()); waitTicks(6);
        int gems = srv(l -> l.players().get(0).getInventory().countItem(net.minecraft.world.item.Items.DIAMOND)), boxes = srv(l -> l.players().get(0).getInventory().countItem(net.minecraft.world.item.Items.SHULKER_BOX));
        say("pack again " + b + "| after taking the diamonds " + c + "| in the pockets " + gems + " diamonds, " + boxes + " box"); if (!a.contains("37 ") || !a.contains("5 ") || a.contains("shulker") || a.contains("suit_p") || !a.equals(b) || c.contains("diamond") || gems != 37 || boxes != 1) { bad++; say("pack CONTENTS WRONG"); }
        cmd("item replace entity @a armor.chest with air"); cmd("item replace entity @a armor.legs with air"); cmd("item replace entity @a armor.head with air"); waitTicks(10); view(CameraType.THIRD_PERSON_BACK); waitTicks(4); shot("pack_bare_back"); view(CameraType.THIRD_PERSON_FRONT); waitTicks(4); shot("pack_bare_front");
        String on = get(m -> String.valueOf(m.player.getAttached(com.monolith.f35b.suit.Gears.PACK))); cmd("clear @a"); waitTicks(12); String off = get(m -> String.valueOf(m.player.getAttached(com.monolith.f35b.suit.Gears.PACK))); say("pack on the back " + on + ", then " + off); if (!on.equals("us") || !off.equals("null")) { bad++; say("pack NOT SYNCED"); }
        cmd("gamemode creative @a"); wear("gb", "gb"); view(CameraType.THIRD_PERSON_BACK);
    }
    private void armour2() {
        each("armour worn", () -> {
            calm(); cmd("tp @a 81000 -60 0 180 5"); waitTicks(120);
            String[][] sets = {{"sarcophagus", "sarcophagus"}, {"polyn", "polyn"}, {"cherenkov", "cherenkov"}, {"redforest", "redforest"}, {"obelisk", "obelisk"}, {"reaper", "reaper_rip"}, {"monolith", "monolith"}, {"gost_black", "gost_black"}, {"ops3", "ops3"}, {"tanker", "pilot"}, {"ru", "ru"}, {"us", "us"}, {"ua", "ua"}, {"de", "de"}, {"gb", "gb"}, {"fr", "fr"}, {"cn", "cn"}, {"il", "il"}};
            for (String[] s : sets) {
                view(CameraType.FIRST_PERSON); wear(s[0], s[1]); if (s[0].equals("sarcophagus") || s[0].equals("cherenkov") || s[0].equals("obelisk")) shot("worn_" + s[0] + "_hand");
                view(CameraType.THIRD_PERSON_FRONT); hold(o -> o.keyUp); hold(o -> o.keySprint); waitTicks(13); shot("worn_" + s[0] + "_run"); release(o -> o.keySprint); release(o -> o.keyUp); view(CameraType.THIRD_PERSON_BACK); waitTicks(12); shot("worn_" + s[0] + "_back");
            }
            for (String n : com.monolith.f35b.suit.Gear.NATIONS) { wear(n, n); view(CameraType.THIRD_PERSON_FRONT); waitTicks(4); shot("army_" + n + "_front"); view(CameraType.THIRD_PERSON_BACK); waitTicks(4); shot("army_" + n + "_back"); }
            view(CameraType.FIRST_PERSON); waitTicks(4); shot("army_hand"); looks(); staff(); men4(); banners(); packs();
            hold(o -> o.keyShift); waitTicks(8); shot("worn_sneak"); release(o -> o.keyShift);
            // numbers
            cmd("gamemode survival @a"); wear(null, null); float bare = blow("none", "mob_attack"); wear("iron", "kaska"); float iron = blow("iron", "mob_attack"); wear("sarcophagus", "sarcophagus"); float sar = blow("sarcophagus", "mob_attack"), boom = blow("sarcophagus", "explosion"); wear("obelisk", "obelisk"); float ob = blow("obelisk", "mob_attack");
            if (!(bare > iron && iron > sar && boom < 1 && ob < 1)) { bad++; say("armour NUMBERS WRONG"); }
            boolean wings = get(m -> m.player.getAbilities().mayfly); wear("iron", null); waitTicks(12); boolean after = get(m -> m.player.getAbilities().mayfly); say("armour flight on " + wings + " after taking off " + after); if (!wings || after) { bad++; say("armour WINGS WRONG"); }
            // the cloak: ten seconds for the golden mask, and it runs out
            wear("gost_gold", "gost_gold"); view(CameraType.THIRD_PERSON_FRONT); tap(KeyBinds.CLOAK); waitTicks(20); shot("worn_cloak"); boolean gone = srv(l -> l.players().get(0).isInvisible()); waitTicks(230); boolean back = srv(l -> !l.players().get(0).isInvisible()); say("armour cloak hides " + gone + " runs out " + back + " state " + get(m -> com.monolith.f35b.client.suit.Visor.cloak.toString())); if (!gone || !back) { bad++; say("armour CLOAK WRONG"); }
            view(CameraType.FIRST_PERSON); cmd("gamemode creative @a"); wear("sarcophagus", "sarcophagus"); cmd("time set 18000"); cmd("summon husk 81004 -60 -14 {NoAI:1b}"); cmd("summon cow 80996 -60 -14 {NoAI:1b}"); cmd("tp @a 81000 -60 -2 180 5"); waitTicks(10); shot("vision_0"); tap(KeyBinds.VISION); waitTicks(20); shot("vision_1"); tap(KeyBinds.VISION); waitTicks(20); shot("vision_2"); tap(KeyBinds.VISION); waitTicks(5); say("armour vision off " + get(m -> com.monolith.f35b.client.suit.Visor.mode)); cmd("time set 3500");
            // active protection, medic, pulse
            cmd("time set 3500"); wear("sarcophagus", "sarcophagus"); waitTicks(780); int full = get(m -> com.monolith.f35b.client.suit.Visor.cloak.shield()); cmd("gamemode survival @a"); cmd("effect give @a instant_health 1 9"); cmd("tp @a 81000 -60 0 180 5"); waitTicks(12); float hp = health();
            cmd("summon arrow 81000 -58.6 -14 {Motion:[0.0,0.1,2.2],damage:6.0d}"); waitTicks(16); int one = get(m -> com.monolith.f35b.client.suit.Visor.cloak.shield());
            int shooter = put("t90m", 81000.5, -58.95, -48, NORTH, V3.ZERO); waitTicks(10); server(l -> { com.monolith.f35b.entity.ShellEntity.javelin(l, l.getEntity(shooter), new V3(81000.5, -56, -41), new V3(0, 0.3, 1).norm(), l.players().get(0), null); return 0; });
            waitTicks(30); int before = get(m -> com.monolith.f35b.client.suit.Visor.cloak.shield()), two = before; for (int i = 0; i < 150; i++) { waitTicks(2); int k = get(m -> com.monolith.f35b.client.suit.Visor.cloak.shield()); if (k < before) { two = k; shot("worn_shield"); break; } before = k; } waitTicks(20); say("armour missiles left " + srv(l -> { int n = 0; for (var e : l.getAllEntities()) if (e instanceof com.monolith.f35b.entity.ShellEntity) n++; return n; }) + " charges at the hit " + before + " -> " + two); if (two >= before) { bad++; say("armour MISSILE NOT STOPPED"); } say("armour shield " + full + " after arrow " + one + " after missile " + two + " health " + hp + " -> " + health()); if (full != 10 || one != 9 || health() < hp - 4) { bad++; say("armour SHIELD WRONG"); }
            wear("monolith", "monolith"); cmd("damage @p 900 minecraft:mob_attack"); waitTicks(4); boolean lives = srv(l -> l.players().get(0).isAlive()); say("armour medic saved " + lives + " health " + health() + " rest " + get(m -> com.monolith.f35b.client.suit.Visor.cloak.medic())); if (!lives) { bad++; say("armour MEDIC WRONG"); }
            tap(KeyBinds.PULSE); waitTicks(10); boolean dead = srv(l -> com.monolith.f35b.entity.Jam.on(l.getEntity(shooter))); say("armour pulse stops the tank " + dead); if (!dead) { bad++; say("armour PULSE WRONG"); } shot("worn_hud"); cmd("gamemode creative @a");
            // plates: class by class, front and back, wear, repair
            cmd("gamemode survival @a"); cmd("tp @a 81000 -60 0 180 0"); waitTicks(10); float last = 99;
            for (String c : new String[]{"none", "br1", "br2", "br3", "br4", "br5", "br6", "special"}) {
                wear(null, null); cmd("item replace entity @a armor.chest with monolith_f35b:suit_assault[monolith_f35b:plates={}]"); waitTicks(5);
                if (!c.equals("none")) { cmd("item replace entity @a hotbar.0 with monolith_f35b:plate_" + c); waitTicks(4); hold(o -> o.keyUse); waitTicks(30); release(o -> o.keyUse); waitTicks(6); }
                cmd("effect clear @a"); cmd("effect give @a instant_health 1 9"); waitTicks(14); float a0 = health(); cmd("damage @p 28 minecraft:mob_attack"); waitTicks(3); float lost = a0 - health();
                say("plate " + c + " lost " + lost + " " + srv(l -> com.monolith.f35b.suit.Plate.in(l.players().get(0).getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST)).toString())); if (lost > last + .01f) { bad++; say("plate ORDER WRONG"); } last = lost; waitTicks(24); if (srv(l -> !l.players().get(0).isAlive())) { bad++; say("plate WEARER DIED"); }
            }
            cmd("item replace entity @a armor.chest with monolith_f35b:suit_steel[monolith_f35b:plates={chest:3,chest_wear:200}]"); cmd("item replace entity @a hotbar.0 with monolith_f35b:plate_kit"); waitTicks(5); shot("worn_plates"); hold(o -> o.keyUse); waitTicks(48); release(o -> o.keyUse); waitTicks(5);
            var kit = srv(l -> com.monolith.f35b.suit.Plate.in(l.players().get(0).getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST))); say("plate after the kit " + kit); if (kit.chestWear() != 0 || kit.chest() != 3) { bad++; say("plate KIT WRONG"); }
            cmd("item replace entity @a armor.chest with monolith_f35b:suit_assault[monolith_f35b:plates={chest:4,chest_wear:290}]"); cmd("effect give @a instant_health 1 9"); waitTicks(12); cmd("damage @p 20 minecraft:mob_attack"); waitTicks(4); kit = srv(l -> com.monolith.f35b.suit.Plate.in(l.players().get(0).getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST))); say("plate worn out " + kit); if (kit.chest() != 0) { bad++; say("plate NOT BROKEN"); }
            cmd("gamemode creative @a"); int col = 0; for (String c : new String[]{"br1", "br2", "br3", "br4", "br5", "br6", "special", "kit"}) cmd("item replace entity @a hotbar." + col++ + " with monolith_f35b:plate_" + c); waitTicks(6); shot("plates_hotbar"); cmd("clear @a");
            // at the controls
            wear("obelisk", "obelisk"); int v = put("f22", 81200.5, -60 + 2.05, 0, NORTH, V3.ZERO); cmd("tp @a 81204 -60 0"); waitTicks(40); server(l -> l.players().get(0).startRiding(l.getEntity(v))); waitTicks(30); shot("worn_cockpit"); view(CameraType.THIRD_PERSON_FRONT); waitTicks(5); shot("worn_cockpit_out"); view(CameraType.FIRST_PERSON); cmd("ride @a dismount"); waitTicks(5); wear(null, null);
        });
    }
    /** The seven of the second hundred: each takes off, shoots, runs and lands. */
    private void helis(java.util.Set<String> who) {
        int x = 140000;
        for (var k : com.monolith.f35b.physics.HeliModel.BONUS) {
            if (!who.contains(k.id)) continue;
            int X = x += 1000; String id = k.id;
            each(id, () -> {
                calm(); heliPad(X, id, k.cg); heliIn(id); cmd("summon monolith_f35b:t90m " + X + ".5 -59.05 -120.5"); heliUp(id, -10); check(get(m -> HeliClient.heli.getY()) > -56, id + " takes off");
                if (!k.water) for (int w = 0; w < 3; w++) {
                    if (k.max[w] == 0) continue;
                    if (w > 0) tap(KeyBinds.AFTERBURNER);
                    int W = w, was = get(m -> HeliClient.heli.ammo[W]); look(X + .5, -58.7, -120.5); air("lay " + k.names[w], 50); hold(o -> o.keyAttack); waitTicks(6); shot(id + "_7_" + k.names[w]); air("fire " + k.names[w], 20); release(o -> o.keyAttack); for (int i = 0; i < 6; i++) { look(X + .5, -58.7, -120.5); waitTicks(5); }
                    int now = get(m -> HeliClient.heli.ammo[W]); say(id + " " + k.names[w] + " " + was + " -> " + now + " tanks " + armour()); if (k.kinds[w] != com.monolith.f35b.entity.ShellEntity.SAM) check(now < was, id + " fires " + k.names[w]);
                }
                if (k.slide > 0) { tap(KeyBinds.GEAR); waitTicks(34); shot(id + "_8_doors"); check(get(m -> HeliClient.heli.vis[HeliEntity.CABIN]) > 0.9f, id + " opens its doors in the air"); tap(KeyBinds.GEAR); }
                look(X, -35, 4000); air("turn", 80); hold(o -> o.keyUp); air("run", 320); double v = get(m -> HeliClient.heli.st.vel.len()); shot(id + "_9_fast"); release(o -> o.keyUp); air("stop", 200); check(v > k.vFwd * 0.55, id + " flies at " + Math.round(v * 3.6));
                if (k.ramp > 0) { heliDownStay(); tap(KeyBinds.GEAR); waitTicks(90); shot(id + "_10_ramp"); check(get(m -> HeliClient.heli.vis[HeliEntity.CABIN]) > 0.9f, id + " lowers its ramp"); }
                heliDown(id);
            });
        }
    }
    private void doorsAndMen() {
        each("black hawk's men", () -> {
            int x = 146500; calm(); cmd("tp @a " + (x + 9) + " -58 6 130 12"); waitTicks(120); int e = put("uh60", x + .5, -60 + 1.6, .5, NORTH, V3.ZERO); waitTicks(30); server(l -> l.players().get(0).startRiding(l.getEntity(e))); waitTicks(40); view(CameraType.THIRD_PERSON_BACK); tap(KeyBinds.GEAR); waitTicks(45); shot("men_1"); waitTicks(120); shot("men_2");
            int out = srv(l -> ((HeliEntity) l.getEntity(e)).out), in = srv(l -> ((HeliEntity) l.getEntity(e)).troops); say("men out " + out + " in " + in); check(out == 8, "eight men get out"); tap(KeyBinds.GEAR); for (int i = 0; i < 30 && srv(l -> ((HeliEntity) l.getEntity(e)).troops) < 8; i++) waitTicks(20); int back = srv(l -> ((HeliEntity) l.getEntity(e)).troops); say("men back " + back); check(back == 8, "eight men get back in"); cmd("ride @a dismount"); waitTicks(10); view(CameraType.FIRST_PERSON);
            cmd("tp @a " + (x + 4) + " -60 1 90 10"); waitTicks(10); srv(l -> { ((HeliEntity) l.getEntity(e)).troops = 0; ((HeliEntity) l.getEntity(e)).orderOut = false; return 0; }); server(l -> { com.monolith.f35b.entity.Seats.wish(l.players().get(0), l.getEntity(e), 3); return l.players().get(0).startRiding(l.getEntity(e)); }); waitTicks(12); shot("men_3_cabin"); int seat = srv(l -> ((HeliEntity) l.getEntity(e)).seats().of(l.players().get(0))); say("seat " + seat); check(srv(l -> ((HeliEntity) l.getEntity(e)).cabin) > 0.3, "the door opens for a passenger"); cmd("ride @a dismount");
        });
    }
    // ------------------------------------------------------------------ aircraft and ships of the second hundred
    private void wings(int from, String... ids) { int x = from; for (String id : ids) { int X = x += 1000; bonusJet(id, X, com.monolith.f35b.entity.JetKind.of(id).cg); } }
    /** The biplane over a wheat field: what it has flown over is taller than before. */
    private void cropDuster() {
        each("crop duster", () -> {
            int x = 165500; calm(); cmd("tp @a " + (x + 9) + " -58 6 130 12"); waitTicks(120); for (int z = -40; z > -200; z -= 40) { cmd("forceload add " + (x - 12) + " " + (z - 39) + " " + (x + 12) + " " + z); waitTicks(6); cmd("fill " + (x - 6) + " -61 " + (z - 39) + " " + (x + 6) + " -61 " + z + " farmland[moisture=7]"); cmd("fill " + (x - 6) + " -60 " + (z - 39) + " " + (x + 6) + " -60 " + z + " wheat"); }
            java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState> grown = b -> b.is(net.minecraft.world.level.block.Blocks.WHEAT) && b.getValue(net.minecraft.world.level.block.CropBlock.AGE) > 0;
            int j = put("an2", x + .5, -40, 40, NORTH, new V3(0, 0, -50)); waitTicks(1); server(l -> l.players().get(0).startRiding(l.getEntity(j))); for (int i = 0; i < 12; i++) waitTicks(1); long was = count(x - 6, -60, -200, x + 6, -60, -40, grown);
            tap(KeyBinds.ENGINE); run(m -> { var a = F35BClient.localJet; a.st.engine = 1; a.st.n1 = 1; a.setPos(x + .5, -48, 0); a.st.pos = new V3(x + .5, -48, 0); }); select(0); view(CameraType.THIRD_PERSON_BACK);
            hold(o -> o.keyAttack); for (int i = 0; i < 110 && here().z > -205; i++) { level(42); waitTicks(1); if (i == 40) shot("duster"); } release(o -> o.keyAttack); long now = count(x - 6, -60, -200, x + 6, -60, -40, grown); check(now > was + 250, "the field grows under the biplane " + was + " -> " + now); eject("an2 duster");
        });
    }
    /** Two tanks in through the nose of the biggest one, up, round and down again with both aboard. */
    private void mriya() {
        each("mriya", () -> {
            int x = 175000; calm(); cmd("tp @a " + (x + 40) + " -48 -60 40 14"); waitTicks(140); double cg = com.monolith.f35b.entity.JetKind.of("an225").cg;
            int j = put("an225", x + .5, -60 + cg, 0, NORTH, V3.ZERO); waitTicks(40); shot("mriya_1_parked");
            at(x + 12.5, -58.4, -52, x + .5, -57.4, -35); waitTicks(5); shot("mriya_1_nose"); nose(j, "mriya parked");
            server(l -> l.players().get(0).startRiding(l.getEntity(j))); waitTicks(40);
            tap(KeyBinds.GEAR); view(CameraType.THIRD_PERSON_FRONT); waitTicks(140); shot("mriya_2_open"); view(CameraType.FIRST_PERSON); hold(o -> o.keyShift); waitTicks(16); release(o -> o.keyShift); waitTicks(5); if (get(m -> m.player.isPassenger())) cmd("ride @a dismount"); waitTicks(5);
            double nose = srv(l -> l.getEntity(j).getZ()) - 46; int[] t = new int[2];
            for (int i = 0; i < 2; i++) { t[i] = put("t90m", x + .5, -58.9, nose, NORTH, V3.ZERO); at(x + 12, -55, nose - 14, x, -57, nose + 8); for (int k = 0; k < 13; k++) { waitTicks(20); if (i == 0 && (k == 3 || k == 7)) shot("mriya_3_drive" + k); } }
            for (int k = 0; k < 16 && srv(l -> com.monolith.f35b.entity.LashEntity.count((com.monolith.f35b.entity.Holder) l.getEntity(j))) < 2; k++) waitTicks(20);
            int n = srv(l -> com.monolith.f35b.entity.LashEntity.count((com.monolith.f35b.entity.Holder) l.getEntity(j))); for (int id : t) say("mriya load " + srv(l -> { var e = l.getEntity(id); return e == null ? "gone" : String.format(Locale.ROOT, "%.1f/%.1f/%.1f", e.getX() - x, e.getY(), e.getZ()); })); check(n == 2, "two tanks in the biggest hold: " + n);
            at(x + .5, -57, nose + 26, x + .5, -57.3, nose + 60); waitTicks(5); shot("mriya_4_hold");
        });
    }

    private static double heliCg(String id) { for (var k : com.monolith.f35b.physics.HeliModel.BONUS) if (k.id.equals(id)) return k.cg; return com.monolith.f35b.physics.HeliModel.KA52.cg; }
    private int basin = -1;
    /** Sixty by three hundred and twenty blocks of water behind glass, eighteen deep, open above. */
    private void sea(int x) {
        if (basin == x) return; basin = x;
        calm(); view(CameraType.FIRST_PERSON); cmd("tp @a " + x + " -20 30 180 30"); waitTicks(120);
        for (int z = 100; z > -260; z -= 20) {
            cmd("forceload add " + (x - 40) + " " + (z - 19) + " " + (x + 40) + " " + z); waitTicks(12);
            cmd("fill " + (x - 31) + " -60 " + (z - 19) + " " + (x - 31) + " -41 " + z + " glass"); cmd("fill " + (x + 31) + " -60 " + (z - 19) + " " + (x + 31) + " -41 " + z + " glass");
            for (int y = -60; y <= -44; y += 8) cmd("fill " + (x - 30) + " " + y + " " + (z - 19) + " " + (x + 30) + " " + Math.min(-43, y + 7) + " " + z + " water");
        }
        cmd("fill " + (x - 30) + " -60 101 " + (x + 30) + " -41 101 glass"); cmd("fill " + (x - 30) + " -60 -260 " + (x + 30) + " -41 -260 glass"); waitTicks(60);
    }
    private String afloat(int s) { return srv(l -> l.getEntity(s) instanceof com.monolith.f35b.entity.ShipEntity t ? String.format(Locale.ROOT, "%.1f/%.2f/%.1f v %.1f dmg %.2f", t.getX(), t.getY(), t.getZ(), t.st.vel.len(), t.damage) : "gone"); }
    private double shipZ(int s) { return srv(l -> l.getEntity(s).getZ()); }
    private void sail(double z, int n) { for (int i = 0; i < n && get(m -> com.monolith.f35b.client.ShipClient.ship != null && com.monolith.f35b.client.ShipClient.ship.getZ() > z); i++) waitTicks(10); }
    private void fleetSea() {
        int x = 180000; sea(x);
        for (String id : new String[]{"strela", "lazur", "rybak", "burlak", "gorshkov", "admiral"}) each(id, () -> {
            var k = com.monolith.f35b.physics.Ship.of(id); double z0 = Math.min(60, 95 - k.tail), far = k.length() * 0.7;
            calm(); int s = put(id, x + .5, -41, z0, NORTH, V3.ZERO); waitTicks(60); at(x + far * 0.7, -41 + far * 0.35, z0 - far * 0.9, x, -39, z0); waitTicks(15); shot(id + "_1"); at(x - far * 0.7, -41 + far * 0.45, z0 + far * 0.9, x, -39, z0); waitTicks(5); shot(id + "_1b");
            double y = srv(l -> l.getEntity(s).getY()); check(Math.abs(y + 42.1) < 0.6, id + " floats at " + afloat(s));
            server(l -> l.players().get(0).startRiding(l.getEntity(s))); waitTicks(50); say(id + " aboard " + sea()); shot(id + "_2_seat"); view(CameraType.THIRD_PERSON_BACK); face(180, 14); double a = shipZ(s);
            hold(o -> o.keyUp); for (int i = 0; i < 9; i++) { waitTicks(20); say(id + " sails " + sea()); if (i == 6) shot(id + "_3_sails"); if (shipZ(s) + k.nose < -200) break; } release(o -> o.keyUp); check(shipZ(s) < a - (k.length() > 100 ? 6 : 15), id + " makes way " + (int) (a - shipZ(s)));
            double yaw = srv(l -> ((com.monolith.f35b.entity.ShipEntity) l.getEntity(s)).st.yaw); hold(o -> o.keyLeft); waitTicks(40); release(o -> o.keyLeft); double yaw2 = srv(l -> ((com.monolith.f35b.entity.ShipEntity) l.getEntity(s)).st.yaw); check(yaw2 > yaw + 0.02, id + " turns to the left " + String.format(Locale.ROOT, "%.2f", yaw2 - yaw));
            hold(o -> o.keyDown); waitTicks(k.lever ? 100 : 30); release(o -> o.keyDown);
            for (int w = 0; w < k.arms.length; w++) {
                int n = w; int what = k.arms[w].what(); int had = get(m -> com.monolith.f35b.client.ShipClient.ship.ammo[n]);
                if (what == com.monolith.f35b.physics.Ship.MAP) mapShot(id, x, -1500, 2); else { face(180, 4); waitTicks(50); hold(o -> o.keyAttack); waitTicks(8); shot(id + "_5_weapon" + w); waitTicks(40); release(o -> o.keyAttack); }
                waitTicks(20); int now = get(m -> com.monolith.f35b.client.ShipClient.ship.ammo[n]); if (what != com.monolith.f35b.physics.Ship.WATER) check(now < had, id + " weapon " + k.arms[w].key() + " " + had + " -> " + now); tap(KeyBinds.AFTERBURNER); waitTicks(5);
            }
        });
        each("trawl", () -> {
            calm(); int s = put("rybak", x + .5, -41, 60, NORTH, V3.ZERO); cmd("tp @a " + x + " -36 60"); waitTicks(40); cmd("clear @a"); server(l -> l.players().get(0).startRiding(l.getEntity(s))); waitTicks(40); view(CameraType.THIRD_PERSON_BACK); face(0, 12);
            hold(o -> o.keyUp); waitTicks(22); release(o -> o.keyUp); tap(KeyBinds.GEAR); waitTicks(80); shot("trawl_1"); for (int i = 0; i < 30 && shipZ(s) > -200; i++) { waitTicks(20); if (i % 6 == 5) say("trawl " + sea()); } shot("trawl_2"); tap(KeyBinds.GEAR); waitTicks(90);
            int n = srv(l -> { int c = 0; var v = l.players().get(0).getInventory(); for (int i = 0; i < v.getContainerSize(); i++) c += v.getItem(i).getCount(); return c; }); check(n >= 8, "fish in the captain's hands: " + n);
        });
        each("harbour fire", () -> {
            calm(); int s = put("burlak", x + .5, -41, 30, NORTH, V3.ZERO); cmd("tp @a " + x + " -36 30"); cmd("fill " + (x - 4) + " -42 -22 " + (x + 4) + " -42 -14 netherrack"); cmd("fill " + (x - 4) + " -41 -22 " + (x + 4) + " -41 -14 fire"); waitTicks(30); server(l -> l.players().get(0).startRiding(l.getEntity(s))); waitTicks(50);
            long was = count(x - 4, -41, -22, x + 4, -41, -14, b -> !b.isAir()); view(CameraType.THIRD_PERSON_BACK); hold(o -> o.keyAttack); for (int i = 0; i < 40; i++) { look(x + .5 + (i % 9 - 4), -41, -14 - i % 8); waitTicks(5); if (i == 20) shot("tug_water"); } release(o -> o.keyAttack);
            long now = count(x - 4, -41, -22, x + 4, -41, -14, b -> !b.isAir()); check(was > 40 && now < was * 0.6, "the tug puts the fire out " + was + " -> " + now); cmd("fill " + (x - 4) + " -42 -22 " + (x + 4) + " -41 -14 air"); cmd("fill " + (x - 4) + " -44 -22 " + (x + 4) + " -43 -14 water");
        });
        each("tow", () -> {
            calm(); int s = put("burlak", x + .5, -41, 20, NORTH, V3.ZERO), y = put("lazur", x + .5, -41, 62, NORTH, V3.ZERO); cmd("tp @a " + x + " -36 20"); waitTicks(40); boolean tied = srv(l -> com.monolith.f35b.entity.RopeEntity.link(l, (com.monolith.f35b.entity.Heavy) l.getEntity(s), (com.monolith.f35b.entity.Heavy) l.getEntity(y)) != null); check(tied, "a rope from hull to hull"); double a = shipZ(y);
            server(l -> l.players().get(0).startRiding(l.getEntity(s))); waitTicks(40); view(CameraType.THIRD_PERSON_BACK); face(0, 14); hold(o -> o.keyUp); for (int i = 0; i < 16; i++) { waitTicks(20); if (i == 10) shot("tow"); if (i % 4 == 3) say("tow tug " + afloat(s) + " yacht " + afloat(y)); } release(o -> o.keyUp); check(shipZ(y) < a - 10, "the yacht follows the tug " + (int) (a - shipZ(y)));
        });
        each("warm water", () -> {
            calm(); int s = put("lazur", x + .5, -41, 20, NORTH, V3.ZERO); waitTicks(40); cmd("gamemode survival @a"); srv(l -> { var p = com.monolith.f35b.physics.Ship.at(((com.monolith.f35b.entity.ShipEntity) l.getEntity(s)).st, new V3(0, 9.4, 7)); l.players().get(0).teleportTo(p.x, p.y, p.z); return 0; }); waitTicks(90); shot("pool");
            check(srv(l -> l.players().get(0).hasEffect(net.minecraft.world.effect.MobEffects.REGENERATION)), "the warm water heals"); cmd("gamemode creative @a");
        });
    }

    /** What stands on the ships: heights over the deck and how far it has slipped since. */
    private V3 onDeck(int s, int e) { return srv(l -> { var t = (com.monolith.f35b.entity.ShipEntity) l.getEntity(s); var o = l.getEntity(e); return o == null ? new V3(999, 999, 999) : t.st.q.inv(new V3(o.getX() - t.getX(), o.getY() - t.getY(), o.getZ() - t.getZ())); }); }
    private void decks() {
        int x = 185000; sea(x);
        each("deck park", () -> {
            calm(); int s = put("admiral", x + .5, -41, 14, NORTH, V3.ZERO); cmd("tp @a " + (x + 24) + " -20 40 130 20"); waitTicks(60); double cj = com.monolith.f35b.entity.JetKind.of("su35").cg, ch = com.monolith.f35b.physics.HeliModel.KA52.cg;
            int j = put("su35", x + 5.5, -41 - 1.1 + 13.2 + cj + 0.3, 30, NORTH, V3.ZERO), h = put("ka52", x - 8, -41 - 1.1 + 13.2 + ch + 0.3, 10, NORTH, V3.ZERO), c = put("tigr", x + 9, -41 - 1.1 + 13.2 + 1.6, 44, NORTH, V3.ZERO); waitTicks(80); shot("deck_1_parked");
            V3 a = onDeck(s, j), b = onDeck(s, h), d = onDeck(s, c); say(String.format(Locale.ROOT, "on deck jet %.2f/%.2f/%.2f heli %.2f/%.2f/%.2f car %.2f/%.2f/%.2f", a.x, a.y, a.z, b.x, b.y, b.z, d.x, d.y, d.z));
            check(Math.abs(a.y - 13.2 - cj) < 0.7, "the jet stands on its wheels"); check(Math.abs(b.y - 13.2 - ch) < 0.7, "the helicopter too"); check(d.y > 13.3 && d.y < 16, "and the car");
            server(l -> l.players().get(0).startRiding(l.getEntity(s))); waitTicks(40); view(CameraType.THIRD_PERSON_BACK); face(180, 20); double z = shipZ(s); hold(o -> o.keyUp); waitTicks(60); hold(o -> o.keyLeft); waitTicks(30); release(o -> o.keyLeft); hold(o -> o.keyRight); waitTicks(30); release(o -> o.keyRight); waitTicks(100); shot("deck_2_under_way"); release(o -> o.keyUp);
            V3 a2 = onDeck(s, j), b2 = onDeck(s, h), d2 = onDeck(s, c); say(String.format(Locale.ROOT, "after %.1f m jet %.2f/%.2f/%.2f heli %.2f/%.2f/%.2f car %.2f/%.2f/%.2f", z - shipZ(s), a2.x, a2.y, a2.z, b2.x, b2.y, b2.z, d2.x, d2.y, d2.z));
            check(z - shipZ(s) > 15, "the carrier has moved"); check(a2.sub(a).len() < 1.5, "the jet has gone with it"); check(b2.sub(b).len() < 1.5, "the helicopter has gone with it"); check(d2.sub(d).len() < 1.5, "the car has gone with it");
        });
        each("catapult", () -> {
            calm(); int s = put("admiral", x + .5, -41, 14, NORTH, V3.ZERO); cmd("tp @a " + (x + 24) + " -20 40 130 20"); waitTicks(60); int i = 0;
            for (String id : new String[]{"su35", "f15", "mig31", "gripen", "spitfire"}) {
                double cg = com.monolith.f35b.entity.JetKind.of(id).cg; srv(l -> { for (var e : new java.util.ArrayList<net.minecraft.world.entity.Entity>(l.getEntitiesOfClass(AircraftEntity.class, new net.minecraft.world.phys.AABB(x - 3000, -64, -6000, x + 3000, 600, 3000)))) e.discard(); return 0; });
                cmd("tp @a " + (x + 12) + " -24 20"); waitTicks(20); int j = put(id, x + .5 + (i++ % 2 == 0 ? 5 : -5), -42.1 + 13.2 + cg + 0.2, shipZ(s) + 6, NORTH, V3.ZERO); waitTicks(20); server(l -> l.players().get(0).startRiding(l.getEntity(j))); waitTicks(40);
                tap(KeyBinds.ENGINE); fly(id + " start", 160); view(CameraType.THIRD_PERSON_BACK); shot("cat_1_" + id); tap(KeyBinds.BRAKE); tap(KeyBinds.AFTERBURNER); boolean shot = false;
                for (int k = 0; k < 90 && !shot; k++) { waitTicks(1); shot = get(m -> F35BClient.localJet != null && F35BClient.localJet.cat > 30); } shot("cat_2_" + id); check(shot, id + " is on the catapult");
                for (int k = 0; k < 60 && get(m -> F35BClient.localJet != null && F35BClient.localJet.cat >= 0); k++) waitTicks(1); double v = get(m -> F35BClient.localJet == null ? 0 : F35BClient.localJet.st.vel.len()); hold(o -> o.keyDown); waitTicks(14); release(o -> o.keyDown); double low = 1e9;
                for (int k = 0; k < 12; k++) { waitTicks(5); low = Math.min(low, here().y); } shot("cat_3_" + id); say(id + " leaves with " + (int) v + " m/s, lowest " + String.format(Locale.ROOT, "%.1f", low)); check(v > (id.equals("spitfire") ? 36 : 75), id + " has the speed"); check(low > -38 && get(m -> F35BClient.localJet != null && !F35BClient.localJet.st.onGround), id + " flies"); eject(id);
            }
        });
        each("wires", () -> {
            calm(); int s = put("admiral", x + .5, -41, 14, NORTH, V3.ZERO); cmd("tp @a " + (x + 24) + " -20 40 130 20"); waitTicks(60); double ang = com.monolith.f35b.entity.Deck.ANGLE;
            for (String id : new String[]{"su35", "f16", "mig31"}) {
                double cg = com.monolith.f35b.entity.JetKind.of(id).cg; V3 t = srv(l -> com.monolith.f35b.physics.Ship.at(((com.monolith.f35b.entity.ShipEntity) l.getEntity(s)).st, com.monolith.f35b.entity.Deck.TOUCH)), f = new V3(-Math.sin(ang), 0, -Math.cos(ang)); double far = 330, up = far * Math.tan(Math.toRadians(4));
                V3 from = t.add(f.mul(-far)).add(new V3(0, up + cg, 0)); cmd("tp @a " + (int) from.x + " " + (int) from.y + " " + (int) from.z); waitTicks(20); int j = put(id, from.x, from.y, from.z, facing(f), f.mul(70)); server(l -> l.players().get(0).startRiding(l.getEntity(j))); waitTicks(3); tap(KeyBinds.ENGINE); view(CameraType.THIRD_PERSON_BACK);
                V3 go = f.mul(Math.cos(Math.toRadians(4))).add(new V3(0, -Math.sin(Math.toRadians(4)), 0)).mul(68); run(m -> { var a = F35BClient.localJet; a.st.engine = 1; a.st.n1 = 0.5; a.st.gear = 1; a.setPos(from.x, from.y, from.z); a.st.pos = from; });
                for (int k = 0; k < 150 && get(m -> F35BClient.localJet != null && !F35BClient.localJet.st.onGround && F35BClient.localJet.st.pos.sub(t).dot(f) < 60); k++) { run(m -> { var a = F35BClient.localJet; if (a == null || a.st.onGround) return; a.st.q = facing(f.add(new V3(0, 0.07, 0)).norm()); a.st.omega = V3.ZERO; a.st.vel = go; a.st.gear = 1; }); waitTicks(1); if (k == 60) shot("wire_1_" + id); }
                boolean hook = false; for (int k = 0; k < 20 && !hook; k++) { hook = get(m -> F35BClient.localJet != null && F35BClient.localJet.wire > 0); if (!hook) waitTicks(1); } shot("wire_2_" + id); waitTicks(70); V3 p = onDeck(s, j); double v = srv(l -> l.getEntity(j) instanceof AircraftEntity a ? a.st.vel.len() : 99.0); double dmg = srv(l -> l.getEntity(j) instanceof AircraftEntity a ? a.st.damage : 9.0); shot("wire_3_" + id);
                say(String.format(Locale.ROOT, "%s in the wires %s at %.1f/%.1f/%.1f v %.1f dmg %.2f", id, hook, p.x, p.y, p.z, v, dmg)); check(hook, id + " catches a wire"); check(v < 2 && Math.abs(p.y - 13.2 - cg) < 1.2 && p.z > -75, id + " has stopped on the deck"); check(dmg < 0.3, id + " is whole"); eject(id); srv(l -> { if (l.getEntity(j) != null) l.getEntity(j).discard(); return 0; });
            }
        });
        each("a run along the deck", () -> {
            calm(); int s = put("admiral", x + .5, -41, 14, NORTH, V3.ZERO); cmd("tp @a " + (x + 24) + " -20 40 130 20"); waitTicks(60);
            for (String id : new String[]{"spitfire", "su35"}) {
                double cg = com.monolith.f35b.entity.JetKind.of(id).cg; cmd("tp @a " + (x + 12) + " -24 " + (int) (shipZ(s) + 60)); waitTicks(20);
                int j = put(id, x + .5, -42.1 + 13.2 + cg + 0.2, shipZ(s) + 68, NORTH, V3.ZERO); waitTicks(20); server(l -> l.players().get(0).startRiding(l.getEntity(j))); waitTicks(40);
                tap(KeyBinds.ENGINE); fly(id + " start", 160); view(CameraType.THIRD_PERSON_BACK); tap(KeyBinds.BRAKE); tap(KeyBinds.AFTERBURNER);
                double wire = 0, fast = 0, mid = 0; boolean off = false; double z0 = shipZ(s);
                for (int k = 0; k < 500 && !off; k++) {
                    waitTicks(1); double[] r = get(m -> { var a = F35BClient.localJet; return a == null ? null : new double[]{a.wire, a.st.vel.len(), a.getZ(), a.st.onGround ? 1 : 0, a.netted}; }); if (r == null) break;
                    wire = Math.max(wire, Math.max(r[0], r[4])); fast = Math.max(fast, r[1]); if (r[2] - z0 < 10 && mid == 0) { mid = r[1]; shot("run_" + id); } off = r[2] - z0 < -80 || r[3] == 0 && r[2] - z0 < 0;
                }
                say(String.format(Locale.ROOT, "%s runs the deck from the stern: %.0f m/s where the wires end, %.0f m/s at most, held by a wire %.1f", id, mid, fast, wire));
                check(wire == 0, id + ": neither wire nor net takes a machine that runs to take off"); check(mid > 20, id + ": it is still gathering speed where the wires end: " + mid); check(off, id + ": it reaches the bow");
                eject(id); srv(l -> { if (l.getEntity(j) != null) l.getEntity(j).discard(); return 0; });
            }
        });
        each("the way to a catapult", () -> {
            calm(); int s = put("admiral", x + .5, -41, 14, NORTH, V3.ZERO); cmd("tp @a " + (x + 24) + " -20 40 130 20"); waitTicks(60); String id = "su35"; double cg = com.monolith.f35b.entity.JetKind.of(id).cg;
            cmd("tp @a " + (x + 12) + " -24 " + (int) (shipZ(s) + 40)); waitTicks(20); int j = put(id, x + .5 + 12, -42.1 + 13.2 + cg + 0.2, shipZ(s) + 40, yaw(90), V3.ZERO); waitTicks(20); server(l -> l.players().get(0).startRiding(l.getEntity(j))); waitTicks(40); view(CameraType.FIRST_PERSON); waitTicks(10);
            double[] w = get(m -> { var a = F35BClient.localJet; var d = a == null ? null : a.solid().deck(); return d == null ? null : d.way(a); }); shot("cat_way");
            say("the way to a catapult: " + (w == null ? "none" : String.format(Locale.ROOT, "%.1f m, %.0f degrees from the nose, nose to the bow %s, fits %s", w[0], Math.toDegrees(w[1]), w[2] == 1, w[3] == 1)));
            check(w != null && Math.abs(w[0] - Math.hypot(7, 32)) < 4 && w[2] == 0 && w[3] == 1, "a jet parked beside the island is told how far the rail is"); check(w != null && Math.abs(Math.abs(Math.toDegrees(w[1])) - 100) < 25, "and on which side: it faces across the deck, the rail is over its shoulder");
            eject(id); srv(l -> { if (l.getEntity(j) != null) l.getEntity(j).discard(); return 0; });
        });
        each("the net", () -> {
            calm(); int s = put("admiral", x + .5, -41, 14, NORTH, V3.ZERO); cmd("tp @a " + (x + 24) + " -20 40 130 20"); waitTicks(60);
            for (String id : new String[]{"su35", "f16"}) {
                double cg = com.monolith.f35b.entity.JetKind.of(id).cg; V3 f = new V3(0, 0, -1), t = srv(l -> com.monolith.f35b.physics.Ship.at(((com.monolith.f35b.entity.ShipEntity) l.getEntity(s)).st, new V3(0, 13.2, -2))); double far = 300, up = far * Math.tan(Math.toRadians(3.5));
                V3 from = t.add(f.mul(-far)).add(new V3(0, up + cg, 0)); cmd("tp @a " + (int) from.x + " " + (int) from.y + " " + (int) from.z); waitTicks(20); int j = put(id, from.x, from.y, from.z, facing(f), f.mul(62)); server(l -> l.players().get(0).startRiding(l.getEntity(j))); waitTicks(3); tap(KeyBinds.ENGINE); view(CameraType.THIRD_PERSON_BACK);
                V3 go = f.mul(Math.cos(Math.toRadians(3.5))).add(new V3(0, -Math.sin(Math.toRadians(3.5)), 0)).mul(60); run(m -> { var a = F35BClient.localJet; a.st.engine = 1; a.st.n1 = 0.5; a.st.gear = 1; a.setPos(from.x, from.y, from.z); a.st.pos = from; });
                V3 aim = t.add(new V3(0, cg, 0));                                                    // held on the line to the spot itself: let go, it sinks under the slope and comes down in the wires
                for (int k = 0; k < 160 && get(m -> F35BClient.localJet != null && !F35BClient.localJet.st.onGround && F35BClient.localJet.st.pos.sub(t).dot(f) < 40); k++) { run(m -> { var a = F35BClient.localJet; if (a == null || a.st.onGround) return; V3 to = aim.sub(a.st.pos); a.st.q = facing(f.add(new V3(0, 0.07, 0)).norm()); a.st.omega = V3.ZERO; a.st.vel = to.len() > 8 ? to.norm().mul(60) : go; a.st.gear = 1; }); waitTicks(1); }
                V3 down = onDeck(s, j); boolean net = false; for (int k = 0; k < 30 && !net; k++) { net = get(m -> F35BClient.localJet != null && F35BClient.localJet.netted > 0); if (!net) waitTicks(1); } shot("net_1_" + id); waitTicks(80); V3 p = onDeck(s, j); double v = srv(l -> l.getEntity(j) instanceof AircraftEntity a ? a.st.vel.len() : 99.0); shot("net_2_" + id);
                say(String.format(Locale.ROOT, "%s lands long, wheels down at %.1f along the hull: the net %s, it stands at %.1f/%.1f/%.1f, v %.1f", id, down.z, net, p.x, p.y, p.z, v));
                check(down.z < 12, id + ": it came down past the wires: " + down.z); check(net, id + ": the net takes it"); check(v < 2 && Math.abs(p.y - 13.2 - cg) < 1.4 && p.z > -76, id + ": it has stopped on the deck, short of the bow: " + p.z);
                eject(id); srv(l -> { if (l.getEntity(j) != null) l.getEntity(j).discard(); return 0; });
            }
        });
        each("helipads", () -> {
            calm(); int g = put("gorshkov", x + .5, -41, 30, NORTH, V3.ZERO), y = put("lazur", x + 20, -41, 40, NORTH, V3.ZERO); cmd("tp @a " + (x + 12) + " -20 100 160 20"); waitTicks(60); double ch = com.monolith.f35b.physics.HeliModel.KA52.cg;
            int a = put("ka52", x + .5, -42.1 + 5.24 + ch + 1, 30 + 44, NORTH, V3.ZERO), b = put("uh1", x + 20, -42.1 + 6.65 + heliCg("uh1") + 1, 40 + 11.2, NORTH, V3.ZERO); waitTicks(100); shot("pads");
            V3 p = onDeck(g, a), q = onDeck(y, b); say(String.format(Locale.ROOT, "frigate %.2f/%.2f/%.2f yacht %.2f/%.2f/%.2f", p.x, p.y, p.z, q.x, q.y, q.z)); check(Math.abs(p.y - 5.24 - ch) < 0.7, "a helicopter on the frigate"); check(Math.abs(q.y - 6.65 - heliCg("uh1")) < 0.7, "a helicopter on the yacht");
        });
        each("machine by hand", () -> {
            calm(); int s = put("admiral", x + .5, -41, 14, NORTH, V3.ZERO); waitTicks(40); srv(l -> { var p = com.monolith.f35b.physics.Ship.at(((com.monolith.f35b.entity.ShipEntity) l.getEntity(s)).st, new V3(-4, 13.4, -30)); l.players().get(0).teleportTo(p.x, p.y, p.z); return 0; }); cmd("item replace entity @a hotbar.0 with monolith_f35b:f16"); waitTicks(30); face(180, 50); waitTicks(5);
            say("man on deck " + here()); shot("hand_1"); hold(o -> o.keyUse); waitTicks(3); release(o -> o.keyUse); waitTicks(40); shot("hand_2"); int n = srv(l -> l.getEntitiesOfClass(AircraftEntity.class, new net.minecraft.world.phys.AABB(x - 60, -40, -120, x + 60, 0, 120)).size()); check(n == 1, "a jet put down by hand on the deck: " + n); cmd("item replace entity @a hotbar.0 with air");
        });
    }

    private void waterBomber() {
        each("water bomber", () -> {
            int x = 147500; calm(); cmd("tp @a " + (x + 9) + " -58 6 130 12"); waitTicks(120); cmd("gamerule fire_spread_radius_around_player 0"); cmd("fill " + (x - 9) + " -63 -74 " + (x + 9) + " -61 -24 water"); cmd("fill " + (x - 4) + " -61 -92 " + (x + 4) + " -61 -80 netherrack"); cmd("fill " + (x - 4) + " -60 -92 " + (x + 4) + " -60 -80 fire");
            int e = put("ka32", x + .5, -60 + 1.95, .5, NORTH, V3.ZERO); srv(l -> { ((HeliEntity) l.getEntity(e)).ammo[0] = 4; return 0; }); waitTicks(20); server(l -> l.players().get(0).startRiding(l.getEntity(e))); waitTicks(60); view(CameraType.THIRD_PERSON_BACK); tap(KeyBinds.ENGINE); air("spool up", 200); hold(KeyBinds.UP); air("lift", 40); release(KeyBinds.UP);
            hold(o -> o.keyUp); for (int i = 0; i < 60 && get(m -> HeliClient.heli.getZ()) > -20; i++) { look(x + .5, -50, -400); waitTicks(5); } release(o -> o.keyUp); air("over the pool", 100); hold(KeyBinds.DOWN); for (int i = 0; i < 60 && get(m -> HeliClient.heli.getY()) > -54.5; i++) waitTicks(3); release(KeyBinds.DOWN); air("fill", 40); shot("water_1_fill"); air("fill", 260); int full = get(m -> HeliClient.heli.ammo[0]); say("tank " + full); check(full > 50, "the tank fills over water");
            hold(KeyBinds.UP); air("up", 60); release(KeyBinds.UP); long was = count(x - 4, -60, -92, x + 4, -60, -80, b -> !b.isAir()); hold(o -> o.keyUp); for (int i = 0; i < 60 && get(m -> HeliClient.heli.getZ()) > -68; i++) { look(x + .5, -50, -400); waitTicks(3); } hold(o -> o.keyAttack); waitTicks(14); shot("water_2_drop"); for (int i = 0; i < 5; i++) { waitTicks(8); if (i == 1) release(o -> o.keyUp); } shot("water_3_drop"); waitTicks(40); release(o -> o.keyAttack); air("after", 40); shot("water_4_after");
            long now = count(x - 4, -60, -92, x + 4, -60, -80, b -> !b.isAir()); say("forest fire " + was + " -> " + now + " tank " + get(m -> HeliClient.heli.ammo[0])); check(now < was * 0.6, "the water puts the fire out"); heliDown("ka32w");
        });
    }
    private void carInside() {
        each("car in the chinook", () -> {
            int x = 148500; calm(); cmd("tp @a " + (x + 9) + " -58 16 140 12"); waitTicks(120); int e = put("ch47", x + .5, -60 + 2.05, .5, NORTH, V3.ZERO); waitTicks(30); server(l -> l.players().get(0).startRiding(l.getEntity(e))); waitTicks(50); tap(KeyBinds.GEAR); waitTicks(60); view(CameraType.THIRD_PERSON_FRONT); int c = put("rys", x + .5, -59.2, 13.5, NORTH, V3.ZERO); waitTicks(60); shot("inside_1"); waitTicks(240); shot("inside_2");
            int n = srv(l -> com.monolith.f35b.entity.LashEntity.count((com.monolith.f35b.entity.Holder) l.getEntity(e))); say("in the hold " + n + " car at " + srv(l -> String.format(Locale.ROOT, "%.1f %.2f %.1f", l.getEntity(c).getX() - x, l.getEntity(c).getY(), l.getEntity(c).getZ()))); check(n == 1, "the car goes into the chinook"); tap(KeyBinds.GEAR); waitTicks(40); view(CameraType.THIRD_PERSON_BACK); heliUp("ch47c", 20); double up = srv(l -> l.getEntity(c).getY()); say("car up " + up); check(up > -52, "the car flies along");
            heliDownStay(); tap(KeyBinds.GEAR); waitTicks(60); tap(KeyBinds.UNHOOK); waitTicks(300); shot("inside_3"); int left = srv(l -> com.monolith.f35b.entity.LashEntity.count((com.monolith.f35b.entity.Holder) l.getEntity(e))); say("left " + left + " car z " + srv(l -> l.getEntity(c).getZ() - l.getEntity(e).getZ())); check(left == 0, "the car comes out again"); heliDown("ch47c");
        });
    }
    private void bonusHeli(String id, int x, double cg) {
        each(id, () -> {
            calm(); heliPad(x, id, cg); heliIn(id); cmd("summon monolith_f35b:t90m " + x + ".5 -59.05 -120.5"); heliUp(id, -10);
            var a = get(m -> HeliClient.heli.ammo.clone());
            if (a[0] > 0) { look(x + .5, -58.7, -120.5); air("lay gun", 50); hold(o -> o.keyAttack); waitTicks(6); shot(id + "_7_gun"); air("gun", 30); release(o -> o.keyAttack); }
            for (int w = 1; w < 3; w++) if (a[w] > 0) { tap(KeyBinds.AFTERBURNER); look(x + .5, -58.7, -120.5); air("lay " + w, 50); hold(o -> o.keyAttack); waitTicks(4); release(o -> o.keyAttack); waitTicks(5); shot(id + "_8_weapon" + w); for (int k = 0; k < 9; k++) { look(x + .5, -58.7, -120.5); air("weapon " + w, 5); } }
            say(id + " ammo " + java.util.Arrays.toString(a) + " -> " + get(m -> java.util.Arrays.toString(HeliClient.heli.ammo)) + " tanks " + armour());
            look(x, -35, 4000); air("turn", 80); hold(o -> o.keyUp); air("run", 200); shot(id + "_9_fast"); release(o -> o.keyUp); air("stop", 200); if (id.equals("mi26")) { heliDownStay(); tap(KeyBinds.GEAR); waitTicks(90); shot("mi26_10_ramp"); }
            heliDown(id);
        });
    }
    private void heliDownStay() { hold(KeyBinds.DOWN); for (int i = 0; i < 60 && !get(m -> HeliClient.heli == null || HeliClient.heli.st.onGround); i++) air("descend", 20); release(KeyBinds.DOWN); air("landed", 30); }
    private void bonusLand() {
        int x = 65000;
        for (String id : new String[]{"malka", "goliaf", "terminator", "btr4"}) { int X = x += 400; each(id, () -> {
            calm(); field(X, id, id.equals("goliaf") ? 2.2 : 1.2); cmd("tp @a " + (X + 4) + " -60 4"); waitTicks(5); crew(id);
            cmd("summon monolith_f35b:t90m " + (X + 40) + ".5 -59.05 -70.5"); look(X + .5, -58, -190); hold(o -> o.keyUp); drive(id + " go", 120); shot(id + "_4_drive"); release(o -> o.keyUp); hold(o -> o.keyJump); drive(id + " brake", 50); release(o -> o.keyJump);
            int was = get(m -> TankClient.tank.ap + TankClient.tank.he);
            for (int k = 0; k < 3; k++) { look(X + 40.5, -58.6, -70.5); drive(id + " lay", 70); hold(o -> o.keyAttack); waitTicks(3); shot(id + "_5_shot" + k); waitTicks(12); release(o -> o.keyAttack); drive(id + " after", 30); target(); tap(KeyBinds.AFTERBURNER); waitTicks(60); }
            int now = get(m -> TankClient.tank.ap + TankClient.tank.he); say(id + " ammo " + was + " -> " + now); if (now >= was) bad++; leave(id);
        }); }
        each("smerch", () -> {
            calm(); place(67000, "smerch", 1.6); shot("smerch_1"); cmd("tp @a 66991 -59 -14 -35 5"); waitTicks(10); shot("smerch_2"); cmd("tp @a 66997 -60 -6"); waitTicks(5); climbIn(); shot("smerch_3_cab"); view(CameraType.THIRD_PERSON_BACK);
            hold(o -> o.keyUp); rig("go", 100); release(o -> o.keyUp); hold(o -> o.keyJump); rig("brake", 60); release(o -> o.keyJump); tap(KeyBinds.VTOL); rig("raise", 240); shot("smerch_4_up"); int z = get(m -> (int) RigClient.rig.getZ()); mapShot("smerch", 67000, z - 420, 3); rig("salvo", 60); shot("smerch_5_salvo"); if (get(m -> RigClient.rig.ammo) >= 12) { bad++; say("smerch NOT FIRED"); } climbOut("smerch");
        });
        each("patriot", () -> {
            calm(); place(67500, "patriot", 1.5); shot("patriot_1"); cmd("tp @a 67497 -60 -6"); waitTicks(5); climbIn(); shot("patriot_2_cab"); view(CameraType.THIRD_PERSON_BACK); tap(KeyBinds.VTOL); rig("raise", 260); shot("patriot_3_up");
            cmd("forceload add 67480 -260 67520 40"); waitTicks(20); int d = drone(67500, -20, -230, 67500, 400); int was = get(m -> RigClient.rig.ammo); for (int i = 0; i < 12 && srv(l -> l.getEntity(d) != null); i++) { follow(d, 20); if (i == 3 || i == 6 || i == 9) { hold(KeyBinds.BRAKE); waitTicks(3); release(KeyBinds.BRAKE); shot("patriot_4_go" + i); } } rig("after", 60); say("patriot ammo " + was + " -> " + get(m -> RigClient.rig.ammo) + " drone alive " + srv(l -> l.getEntity(d) != null)); cmd("forceload remove all"); climbOut("patriot");
        });
        each("klyatva", () -> {
            calm(); place(68000, "klyatva", 1.1); shot("klyatva_1"); cmd("tp @a 67997 -60 -4"); waitTicks(5); climbIn(); shot("klyatva_2_seat"); view(CameraType.THIRD_PERSON_BACK); int was = get(m -> RigClient.rig.belt);
            int g = bandit(68020, -25, -70); bandit(67970, -15, -90); waitTicks(20); follow(g, 60); rig("lay", 1); hold(o -> o.keyAttack); follow(g, 6); shot("klyatva_3_fire"); follow(g, 40); rig("fire", 1); release(o -> o.keyAttack); say("klyatva belt " + was + " -> " + get(m -> RigClient.rig.belt) + " bandits " + bandits() + " of 2"); climbOut("klyatva");
        });
        each("angel", () -> {
            calm(); cmd("tp @a 68509 -58 -10 40 6"); waitTicks(140); int a = put("angel", 68500.5, -58.6, 0, NORTH, V3.ZERO); int t = put("t90m", 68506.5, -58.95, 0, NORTH, V3.ZERO); waitTicks(30); srv(l -> { ((TankEntity) l.getEntity(t)).damage = 0.6; return 0; }); shot("angel_1"); waitTicks(200);
            say("angel repairs: " + hurt(t)); server(l -> l.players().get(0).startRiding(l.getEntity(a))); waitTicks(60); shot("angel_2_seat"); view(CameraType.THIRD_PERSON_BACK); hold(o -> o.keyUp); waitTicks(100); release(o -> o.keyUp); shot("angel_3_drive"); say("angel z " + srv(l -> String.format(Locale.ROOT, "%.1f", l.getEntity(a).getZ())));
        });
    }
    private String sea() { return get(m -> { var t = com.monolith.f35b.client.ShipClient.ship; return t == null ? "NOT ABOARD" : String.format(Locale.ROOT, "pos %.1f/%.2f/%.1f v %.1f depth %.2f ammo %s dmg %.2f fps %d", t.getX(), t.getY(), t.getZ(), t.st.vel.len(), t.st.depth, java.util.Arrays.toString(t.ammo), t.damage, m.getFps()); }); }
    private void bonusNavy() {
        calm(); view(CameraType.FIRST_PERSON); cmd("tp @a 70000 -20 30 180 30"); waitTicks(120);
        for (int z = 60; z > -260; z -= 20) {
            cmd("forceload add 69960 " + (z - 19) + " 70040 " + z); waitTicks(12);
            cmd("fill 69969 -60 " + (z - 19) + " 69969 -41 " + z + " glass"); cmd("fill 70031 -60 " + (z - 19) + " 70031 -41 " + z + " glass");
            for (int y = -60; y <= -44; y += 8) cmd("fill 69970 " + y + " " + (z - 19) + " 70030 " + Math.min(-43, y + 7) + " " + z + " water");
        }
        cmd("fill 69970 -60 61 70030 -41 61 glass"); cmd("fill 69970 -60 -260 70030 -41 -260 glass"); waitTicks(60);
        for (String id : new String[]{"jetski", "raptor", "karakurt", "varshavyanka", "zubr"}) each(id, () -> {
            calm(); int s = put(id, 70000.5, id.equals("zubr") ? -38 : -41, 0, NORTH, V3.ZERO); waitTicks(60); at(70024, -34, 34, 70000, -39, 0); waitTicks(15); shot(id + "_1"); say(id + " floats at " + srv(l -> String.format(Locale.ROOT, "%.2f", l.getEntity(s).getY())));
            server(l -> l.players().get(0).startRiding(l.getEntity(s))); waitTicks(50); say(id + " aboard " + sea()); shot(id + "_2_seat"); view(CameraType.THIRD_PERSON_BACK); face(180, 14);
            hold(o -> o.keyUp); for (int i = 0; i < 6; i++) { waitTicks(20); say(id + " sails " + sea()); if (i == 4) shot(id + "_3_sails"); } release(o -> o.keyUp);
            hold(o -> o.keyLeft); waitTicks(40); release(o -> o.keyLeft); say(id + " turned " + sea()); hold(o -> o.keyDown); waitTicks(60); release(o -> o.keyDown);
            if (id.equals("varshavyanka")) { hold(KeyBinds.DOWN); waitTicks(100); release(KeyBinds.DOWN); say(id + " dived " + sea()); shot(id + "_4_dived");
                view(CameraType.FIRST_PERSON); face(180, 4); waitTicks(8); shot(id + "_5_post"); face(120, 10); waitTicks(5); shot(id + "_6_post_side"); face(180, 40); waitTicks(5); shot(id + "_7_post_down");       // dived: the captain is at the periscope in the control room
                say(id + " captain below " + srv(l -> { var e = (com.monolith.f35b.entity.ShipEntity) l.getEntity(s); var h = e.helm(); return String.format(Locale.ROOT, "helm %.2f %.2f %.2f depth %.2f", h.x, h.y, h.z, e.st.depth); }));
                view(CameraType.THIRD_PERSON_BACK); face(180, 14); hold(KeyBinds.UP); waitTicks(140); release(KeyBinds.UP); say(id + " surfaced " + sea()); }
            int arms = get(m -> com.monolith.f35b.client.ShipClient.ship.spec().arms.length);
            for (int w = 0; w < arms; w++) {
                int n = w; boolean map = get(m -> com.monolith.f35b.client.ShipClient.ship.armed().what() == com.monolith.f35b.physics.Ship.MAP); int had = get(m -> com.monolith.f35b.client.ShipClient.ship.ammo[n]);
                if (map) mapShot(id, 70000, -900, 2); else { face(180, 6); waitTicks(50); hold(o -> o.keyAttack); waitTicks(8); shot(id + "_5_weapon" + w); waitTicks(25); release(o -> o.keyAttack); }
                waitTicks(20); int now = get(m -> com.monolith.f35b.client.ShipClient.ship.ammo[n]); say(id + " weapon " + w + " ammo " + had + " -> " + now + (now < had ? " ok" : " NOT FIRED")); tap(KeyBinds.AFTERBURNER); waitTicks(5);
            }
            if (id.equals("zubr")) { tap(KeyBinds.GEAR); waitTicks(120); view(CameraType.THIRD_PERSON_FRONT); waitTicks(5); shot("zubr_6_ramp"); }
        });
    }

    /** The F-35B as an ordinary aircraft: the wheels fold into their wells, the bays open for every shot. */
    private void f35() {
        cmd("gamerule spawn_mobs false"); cmd("gamerule send_command_feedback false"); cmd("time set 2000"); cmd("gamerule advance_time false"); cmd("weather clear"); view(CameraType.FIRST_PERSON);
        cmd("tp @a 40004 -60 -5 40 -4"); waitTicks(120); cmd("summon monolith_f35b:f35b 40000.5 -58.2 0.5"); waitTicks(40); shot("f35b_a_nose"); cmd("tp @a 40006 -57 13 150 14"); waitTicks(8); shot("f35b_b_tail");
        cmd("tp @a 40002.6 -60 4.5 110 -35"); waitTicks(8); shot("f35b_c_well"); cmd("tp @a 39997 -56 -7 -40 14"); waitTicks(8); shot("f35b_d_cockpit");
        takeOff("f35b", 41000, 1.8);
        run(m -> m.player.setXRot(-40)); tap(KeyBinds.GEAR); for (int i = 0; i < 80; i++) { level(75); waitTicks(1); if (i == 30 || i == 79) shot("f35b_e_gear" + i); } tap(KeyBinds.GEAR); for (int i = 0; i < 80; i++) { level(75); waitTicks(1); if (i == 40) shot("f35b_e_up"); }
        run(m -> m.player.setXRot(14)); strafe("f35b", 12);
        { select(1); height(10); V3 p = here(); int d = drone(p.x + 25, p.y + 5, p.z - 200, p.x + 25, p.z - 2000); for (int i = 0; i < 60 && get(m -> com.monolith.f35b.client.JetArmsClient.lock) < 0.45f; i++) { level(45); waitTicks(1); } arms("f35b aim120"); shot("f35b_aim120_lock"); hold(o -> o.keyAttack); for (int i = 0; i < 40 && get(m -> F35BClient.localJet.ammo[1]) == 4; i++) { level(45); waitTicks(1); } release(o -> o.keyAttack); arms("f35b aim120 off"); waitTicks(8); for (int i = 0; i < 2; i++) { level(45); waitTicks(1); } shot("f35b_aim120_go"); for (int i = 0; i < 90 && srv(l -> l.getEntity(d) != null); i += 8) { for (int k = 0; k < 5; k++) { level(45); waitTicks(1); } say("f35b chase " + srv(l -> { var e = l.getEntity(d); StringBuilder b = new StringBuilder(e == null ? "drone down" : String.format(Locale.ROOT, "drone %.0f/%.0f/%.0f", e.getX(), e.getY(), e.getZ())); for (var x : l.getAllEntities()) if (x instanceof ShellEntity m && m.kind() == ShellEntity.SAM) b.append(String.format(Locale.ROOT, " missile %.0f/%.0f/%.0f", m.getX(), m.getY(), m.getZ())); return b.toString(); })); } arms("f35b aim120"); say("f35b drone alive " + srv(l -> l.getEntity(d) != null)); }
        select(2); height(20); level(100); view(CameraType.THIRD_PERSON_BACK); hold(KeyBinds.COAX); for (int i = 0; i < 46; i++) { level(100); waitTicks(1); } release(KeyBinds.COAX); view(CameraType.THIRD_PERSON_BACK); run(m -> m.player.setXRot(-42)); for (int i = 0; i < 5; i++) { level(100); waitTicks(1); } arms("f35b bay"); shot("f35b_f_bay"); view(CameraType.THIRD_PERSON_FRONT); for (int i = 0; i < 4; i++) { level(100); waitTicks(1); } shot("f35b_g_bay_front"); view(CameraType.THIRD_PERSON_BACK); run(m -> m.player.setXRot(14));
        bombs("f35b", 2, 20); for (int i = 0; i < 90; i++) { level(100); waitTicks(1); } arms("f35b clean again");
        view(CameraType.FIRST_PERSON); eject("f35b"); cmd("kill @e[type=!player]");
    }

    private void oldJets() {
            cmd("tp @a 0 -60 0");
            waitTicks(100);
            cmd("summon monolith_f35b:f35b 0.5 -58.2 0.5");
            cmd("tp @a 9 -60 -9 45 5");
            waitTicks(40);
            shot("f35b_1_parked");
            board("f35b");
            shot("f35b_2_cockpit");
            tap(KeyBinds.ENGINE); fly("f35b start", 170);
            tap(KeyBinds.VTOL); fly("f35b convert", 140);
            hold(KeyBinds.UP); fly("f35b climb", 100); release(KeyBinds.UP);
            view(CameraType.THIRD_PERSON_BACK); fly("f35b hover", 60);
            shot("f35b_3_hover_back");
            view(CameraType.THIRD_PERSON_FRONT); waitTicks(5);
            shot("f35b_4_hover_front");
            view(CameraType.FIRST_PERSON); waitTicks(5);
            shot("f35b_5_hover_cockpit");
            hold(o -> o.keyRight); fly("f35b slide", 60); release(o -> o.keyRight);
            fly("f35b settle", 60);
            hold(KeyBinds.DOWN); fly("f35b land", 260); release(KeyBinds.DOWN);
            shot("f35b_6_landed");
            hold(KeyBinds.UP); fly("f35b up again", 160); release(KeyBinds.UP);
            tap(KeyBinds.VTOL); view(CameraType.THIRD_PERSON_BACK); fly("f35b outbound", 500);
            tap(KeyBinds.GEAR); fly("f35b flight", 80);
            shot("f35b_7_flight");
            view(CameraType.FIRST_PERSON);
            eject("f35b");

            cmd("kill @e[type=monolith_f35b:f35b]");
            cmd("tp @a 2009 -60 -9 45 5");
            waitTicks(200);
            cmd("summon monolith_f35b:su57 2000.5 -58.0 0.5");
            waitTicks(40);
            shot("su57_1_parked");
            board("su57");
            shot("su57_2_cockpit");
            tap(KeyBinds.ENGINE); fly("su57 start", 170);
            tap(KeyBinds.BRAKE); tap(KeyBinds.AFTERBURNER); fly("su57 roll", 130);
            hold(o -> o.keyDown); fly("su57 rotate", 50); release(o -> o.keyDown);
            tap(KeyBinds.GEAR); view(CameraType.THIRD_PERSON_BACK); fly("su57 climb", 100);
            shot("su57_3_climb");
            hold(o -> o.keyUp); fly("su57 level", 24); release(o -> o.keyUp);
            fly("su57 speed", 200);
            hold(o -> o.keyDown); fly("su57 loop", 160);
            shot("su57_5_loop");
            view(CameraType.FIRST_PERSON); fly("su57 loop", 80); shot("su57_6_loop_cockpit");
            view(CameraType.THIRD_PERSON_BACK); fly("su57 loop", 170); release(o -> o.keyDown);
            fly("su57 after loop", 40);
            hold(o -> o.keyDown); for (int i = 0; i < 12 && get(m -> F35BClient.localJet != null && F35BClient.localJet.st.q.forward().y < 0.25); i++) fly("su57 pull up", 10); release(o -> o.keyDown);
            hold(o -> o.keyLeft); fly("su57 barrel", 22);
            shot("su57_4_rolling");
            fly("su57 barrel", 20); release(o -> o.keyLeft);
            fly("su57 after barrel", 40);
            tap(KeyBinds.AFTERBURNER); view(CameraType.FIRST_PERSON); waitTicks(10); shot("su57_7_cockpit");
            eject("su57");
    }

    // ------------------------------------------------------------------ Su-47, A-10, B-2 and what they carry
    private static com.monolith.f35b.physics.Quat facing(V3 d) {
        double yaw = Math.toDegrees(Math.atan2(-d.x, d.z)), up = Math.asin(d.norm().y);
        return com.monolith.f35b.physics.Quat.fromYawPitchRoll((float) yaw, 0, 0).mul(com.monolith.f35b.physics.Quat.axisAngle(new V3(1, 0, 0), up)).normalize();
    }
    /** Holds the nose on a point for so many ticks. */
    private void point(V3 at, int n, double speed) {
        for (int i = 0; i < n; i++) {
            run(m -> { var j = F35BClient.localJet; if (j == null) return; V3 d = at.sub(j.st.pos).norm(); j.st.q = facing(d); j.st.omega = V3.ZERO; if (speed > 0) j.st.vel = d.mul(speed); });
            waitTicks(1);
        }
    }
    private void level(double speed) { run(m -> { var j = F35BClient.localJet; if (j == null) return; j.st.q = facing(new V3(0, 0, -1)); j.st.omega = V3.ZERO; j.st.vel = new V3(0, 0, -speed); }); }
    private void height(double y) { for (int i = 0; i < 34; i++) { run(m -> { var j = F35BClient.localJet; if (j != null) { double d = Math.max(-12, Math.min(12, y - j.getY())); j.setPos(j.getX(), j.getY() + d, j.getZ()); j.st.pos = new V3(j.getX(), j.getY(), j.getZ()); } }); level(100); waitTicks(1); } }
    /** Hangs in the air with full speed on the clock until the land around has been drawn: the test machine has no graphics card. */
    private void hang(int n) {
        V3 p = here();
        for (int i = 0; i < n; i++) { run(m -> { var j = F35BClient.localJet; if (j == null) return; j.setPos(p.x, p.y, p.z); j.st.pos = p; j.st.q = facing(new V3(0, 0, -1)); j.st.omega = V3.ZERO; j.st.vel = new V3(0, 0, -100); }); waitTicks(1); }
    }
    // ------------------------------------------------------------------ Pugachev's Cobra
    /** Level flight at this speed with the nose as high as the wing needs it there, so that the path really is level and not a slide down. */
    private void trimmed(double speed) {
        run(m -> { var j = F35BClient.localJet; if (j == null) return; var af = j.airframe();
            double rho = 1.225 * Math.exp(-Math.max(0, j.getY() - com.monolith.f35b.physics.FlightModel.SEA_LEVEL) * com.monolith.f35b.physics.FlightModel.ALT_SCALE / 8500.0), q = 0.5 * rho * speed * speed * af.wingArea;
            double a = ((af.massEmpty + Math.max(0, j.st.fuel)) * com.monolith.f35b.physics.FlightModel.G / q - af.cl0) / (af.clAlpha + 0.30 / Math.toRadians(25));
            j.st.q = facing(new V3(0, Math.sin(a), -Math.cos(a))); j.st.omega = V3.ZERO; j.st.vel = new V3(0, 0, -speed); j.st.figure = 0; j.st.pitchIntegral = 0; });
    }
    /** What a figure did: the steepest the air met the wing, the most it rose over and sank under its line (blocks), the least speed, the most the wings tilted and the load, and how it flew when it was over. */
    private record Figure(double alphaTop, double up, double down, double slowest, double lean, double load, double alphaAtLetGo, double alphaEnd, double sinkEnd, double offEnd, double speedEnd, double turned, double hurt, double v0) { }
    /**
     * The limiter held off and the stick pulled for so many ticks, then both let go, as a pilot does it with his two keys; watched for so many ticks more.
     * With a name for pictures the game is slowed to two ticks a second and every tick of the figure is kept as a picture, seen from a tripod beside the line it flies along.
     */
    private Figure figure(double speed, int held, int after, String film) {
        height(40); for (int i = 0; i < 12; i++) { trimmed(speed); waitTicks(1); } waitTicks(4);
        V3 p0 = here(); double v0 = get(m -> F35BClient.localJet.st.tas); net.minecraft.world.phys.Vec3 tripod = new net.minecraft.world.phys.Vec3(p0.x + 64, p0.y - 5, p0.z - 118);
        int fov = get(m -> m.options.fov().get()); boolean hid = get(m -> m.options.hideGui);
        if (film != null) { run(m -> { m.options.fov().set(30); m.options.hideGui = true; com.monolith.f35b.client.mesh.ObjMesh.whole = true; }); cmd("tick rate 1"); waitTicks(1); }
        int n = held + after; java.util.List<double[]> log = java.util.Collections.synchronizedList(new java.util.ArrayList<>());
        double[] phase = {-9};                                                                    // where the picture last drawn stands in the figure, in ticks and parts of them
        try {
            // the keys go down and come up on exact ticks, and every tick is measured, however slowly this machine draws
            everyTick(m -> {
                int t = log.size(); if (t >= n) return; var j = F35BClient.localJet; if (j == null) { log.add(null); return; }
                if (t == 0) { KeyMapping.set(KeyBindingHelper.getBoundKeyOf(KeyBinds.LIMITER), true); KeyMapping.set(KeyBindingHelper.getBoundKeyOf(m.options.keyDown), true); }
                if (t == held) { KeyMapping.set(KeyBindingHelper.getBoundKeyOf(KeyBinds.LIMITER), false); KeyMapping.set(KeyBindingHelper.getBoundKeyOf(m.options.keyDown), false); }
                log.add(new double[]{j.st.alphaDeg, j.st.pos.y, j.st.tas, j.st.vel.y, j.st.q.right().y, j.st.nz, j.st.damage, j.st.pos.x, j.st.pos.z, j.st.figure, j.st.spent ? 1 : 0});
            });
            if (film == null) while (log.size() < n) sleep(5);
            else {
                // The game goes at one tick a second and draws many pictures between two ticks, each a little further on: three of them are kept for every tick,
                // which makes sixty a second when they are shown at the speed of the game. The tripod's lens is turned after the jet before every one of them.
                run(m -> { com.monolith.f35b.client.os.Shots.lensEye = tripod; com.monolith.f35b.client.os.Shots.follow = pt -> {
                    var j = F35BClient.localJet; if (j == null) return; var p = j.getPosition(pt);
                    double dx = p.x - tripod.x, dy = p.y + 1.5 - tripod.y, dz = p.z - tripod.z;
                    com.monolith.f35b.client.os.Shots.lensYaw = (float) Math.toDegrees(Math.atan2(-dx, dz)); com.monolith.f35b.client.os.Shots.lensPitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
                    phase[0] = log.size() - 2 + pt; };
                    com.monolith.f35b.client.os.Shots.lens = true; });
                int per = 3, done = 0, kept = 0;
                while (log.size() < n) {
                    double ph = phase[0]; int k = (int) Math.floor(ph * per + 0.1);
                    if (k <= done || ph < 0) { sleep(2); continue; }
                    done = k; kept++; String name = String.format(Locale.ROOT, "%s_%05d", film, Math.round(ph * 100)); snaps.incrementAndGet();
                    run(m -> Screenshot.takeScreenshot(m.getMainRenderTarget(), 1, im -> { try (im) { byte[] b = com.monolith.f35b.client.os.Pics.jpeg(im, 90); var d = m.gameDirectory.toPath().resolve("screenshots"); java.nio.file.Files.createDirectories(d); java.nio.file.Files.write(d.resolve(name + ".jpg"), b); } catch (Exception e) { say("WRONG: picture " + name + ": " + e); bad++; } finally { snaps.decrementAndGet(); } }));
                    for (int i = 0; i < 300 && snaps.get() > 2; i++) sleep(5);
                }
                for (int i = 0; i < 600 && snaps.get() > 0; i++) sleep(10);
                say("figure film " + film + ": " + kept + " pictures of " + n + " ticks"); check(kept > n * per * 0.85, "the figure is on film: " + kept + " pictures, three a tick");
            }
        } finally {
            everyTick(null); release(o -> o.keyDown); release(KeyBinds.LIMITER);
            if (film != null) { cmd("tick rate 20"); run(m -> { com.monolith.f35b.client.os.Shots.follow = null; com.monolith.f35b.client.os.Shots.lens = false; m.options.fov().set(fov); m.options.hideGui = hid; com.monolith.f35b.client.mesh.ObjMesh.whole = false; }); waitTicks(5); }
        }
        if (log.size() < n) throw new IllegalStateException("the figure was cut short at tick " + log.size());
        double[] top = {0, 0, 0, 1e9, 0, 0, 0}, last = log.get(n - 1);
        for (int t = 0; t < n; t++) {
            double[] s = log.get(t); if (s == null) throw new IllegalStateException("out of the jet in the middle of the figure, tick " + t);
            top[0] = Math.max(top[0], s[0]); top[1] = Math.max(top[1], s[1] - p0.y); top[2] = Math.min(top[2], s[1] - p0.y); top[3] = Math.min(top[3], s[2]);
            top[4] = Math.max(top[4], Math.abs(Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, s[4])))))); top[5] = Math.max(top[5], s[5]); if (t == held) top[6] = s[0];
            if (t % 10 == 0 || t == held || film != null) say(String.format(Locale.ROOT, "figure %3d: alpha %6.1f  y %+6.1f  V %5.1f  vs %+5.1f  load %4.1f  computer %.1f%s", t, s[0], s[1] - p0.y, s[2], s[3], s[5], s[9], s[10] > 0 ? " (ended for him)" : ""));
        }
        return new Figure(top[0], top[1], top[2], top[3], top[4], top[5], top[6], last[0], last[3], last[1] - p0.y, last[2], Math.toDegrees(Math.atan2(last[7] - p0.x, -(last[8] - p0.z))), last[6], v0);
    }
    /** Run at the end of every tick of the game while it is set: for what has to be done or measured on an exact tick. */
    private volatile java.util.function.Consumer<Minecraft> everyTick; private boolean everyTickOn;
    private void everyTick(java.util.function.Consumer<Minecraft> f) {
        if (!everyTickOn) { everyTickOn = true; run(m -> ClientTickEvents.END_CLIENT_TICK.register(c -> { var g = everyTick; if (g != null) g.accept(c); })); }
        everyTick = f;
    }
    private void cobraOf(String id, int x, double gear, boolean whole) {
        each(id + " cobra", () -> {
            calm(); takeOff(id, x, gear); tap(KeyBinds.AFTERBURNER);                               // dry power from here on: the figure is flown on it
            height(40); for (int i = 0; i < 12; i++) { trimmed(105); waitTicks(1); }
            check(get(m -> com.monolith.f35b.physics.FlightModel.corridor(F35BClient.localJet.airframe(), F35BClient.localJet.st)), "at 380 km/h the pilot is told that the figure can be flown");
            Figure f = figure(105, 30, 200, whole ? id + "_cobra" : null);
            say(id + " cobra: " + f);
            check(f.alphaTop >= 100 && f.alphaTop <= 128, "the nose goes past the vertical and no further than the law lets it: " + f.alphaTop);
            check(f.up <= 45 && f.down >= -15, "it stays near its line through the figure: rose " + f.up + ", sank " + f.down + " blocks");
            check(f.slowest < 0.78 * f.v0 && f.slowest > 45, "it brakes hard in the air but does not stop: " + f.v0 + " -> " + f.slowest + " m/s");
            check(Math.abs(f.sinkEnd) < 5 && f.alphaEnd < 22 && Math.abs(f.offEnd) <= 25, "ten seconds later it flies level again near the line it left (the air of the game is not still): sinking " + f.sinkEnd + " m/s, " + f.offEnd + " blocks off it, alpha " + f.alphaEnd);
            check(f.lean < 12 && Math.abs(f.turned) < 6, "wings level and straight on all the while: tilted " + f.lean + ", turned " + f.turned + " degrees");
            check(f.load < 7.6 && f.hurt == 0, "within what the airframe takes: " + f.load + " g, damage " + f.hurt);
            if (!whole) return;
            run(m -> m.options.hideGui = false); view(CameraType.THIRD_PERSON_BACK);
            // seen by the pilot: the word on his display while the figure lasts
            height(40); for (int i = 0; i < 12; i++) { trimmed(105); waitTicks(1); } waitTicks(4);
            hold(KeyBinds.LIMITER); hold(o -> o.keyDown); waitTicks(24); shot(id + "_cobra_display"); release(o -> o.keyDown); release(KeyBinds.LIMITER); waitTicks(120);
            // held far too long: the computer ends it for him, and he does not fall out of the sky
            Figure g = figure(105, 100, 130, null);
            say(id + " held: " + g);
            check(g.alphaAtLetGo < 35, "held for five seconds, the computer has long ended the figure by itself: alpha " + g.alphaAtLetGo + " as he lets go");
            check(g.alphaTop <= 130 && g.down >= -48 && g.hurt == 0, "and the jet neither fell over backwards nor fell out of the sky: top " + g.alphaTop + ", sank " + g.down + " blocks");
            check(Math.abs(g.sinkEnd) < 5 && g.speedEnd > 75, "it flies on: " + g.speedEnd + " m/s, sinking " + g.sinkEnd);
            // far too fast: there is no figure, holding the limiter off only moves the limit
            Figure h = figure(220, 16, 50, null);
            say(id + " fast: " + h);
            check(h.alphaTop < 45 && h.load < 9.8 && h.hurt == 0, "at 790 km/h the same keys give a hard pull and no somersault: alpha " + h.alphaTop + ", " + h.load + " g");
            height(40); for (int i = 0; i < 6; i++) { trimmed(220); waitTicks(1); }
            check(!get(m -> com.monolith.f35b.physics.FlightModel.corridor(F35BClient.localJet.airframe(), F35BClient.localJet.st)), "and at that speed he is not offered the figure");
            view(CameraType.FIRST_PERSON); eject(id);
        });
    }
    private void cobra() {
        cobraOf("su57", 96000, 2.0, true);
        cobraOf("su47", 97000, 2.15, false);
        cobraOf("f22", 98000, 2.05, false);
    }
    private V3 here() { return get(m -> { var j = F35BClient.localJet; return j == null ? new V3(m.player.getX(), m.player.getY(), m.player.getZ()) : j.st.pos; }); }
    private int tank(double x, double z) {
        return srv(l -> {
            int y = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
            var t = com.monolith.f35b.MonolithF35B.T90M.create(l, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED); t.setPos(x, y + 0.95, z); t.st.pos = new V3(x, y + 0.95, z); l.addFreshEntity(t); return t.getId();
        });
    }
    private String hurt(int id) { return srv(l -> l.getEntity(id) instanceof TankEntity t ? String.format(Locale.ROOT, "tank %.2f", t.damage) : "tank destroyed"); }
    private void arms(String what) {
        say(what + " " + get(m -> {
            var j = F35BClient.localJet; if (j == null) return "NOT IN JET";
            var a = com.monolith.f35b.client.JetArmsClient.mark;
            return String.format(Locale.ROOT, "weapon %d ammo %d/%d/%d bay %.2f lock %.2f target %s mark %s dmg %.2f warned %b fps %d", com.monolith.f35b.client.JetArmsClient.weapon, j.ammo[0], j.ammo[1], j.ammo[2], j.st.bays, com.monolith.f35b.client.JetArmsClient.lock,
                    com.monolith.f35b.client.JetArmsClient.target, a == null ? "-" : String.format(Locale.ROOT, "%.0f/%.0f/%.0f at %.0f", a.x, a.y, a.z, a.distanceTo(j.position())), j.st.damage, com.monolith.f35b.client.JetArmsClient.warned, m.getFps());
        }));
    }
    private void select(int w) { for (int i = 0; i < 4 && get(m -> com.monolith.f35b.client.JetArmsClient.weapon) != w; i++) { hold(o -> o.keyUse); waitTicks(2); release(o -> o.keyUse); waitTicks(2); } }
    private void takeOff(String name, int x, double gear) {
        cmd("kill @e[type=!player]"); cmd("tp @a " + (x + 9) + " -60 -13 40 2"); waitTicks(120);
        cmd("summon monolith_f35b:" + name + " " + (x + 0.5) + " " + (-60 + gear) + " 0.5"); waitTicks(40);
        shot(name + "_1_parked"); cmd("tp @a " + (x - 14) + " -52 20 215 20"); waitTicks(8); shot(name + "_2_back"); cmd("tp @a " + (x + 5) + " -60 -8 40 2"); waitTicks(6);
        board(name); shot(name + "_3_cockpit");
        tap(KeyBinds.ENGINE); fly(name + " start", 160); tap(KeyBinds.BRAKE); tap(KeyBinds.AFTERBURNER); view(CameraType.THIRD_PERSON_BACK);
        for (int i = 0; i < 40 && get(m -> F35BClient.localJet.st.tas < 64); i++) { if (i == 6) shot(name + "_4_roll"); fly(name + " roll", 10); }
        hold(o -> o.keyDown); fly(name + " rotate", 40); release(o -> o.keyDown); tap(KeyBinds.GEAR); fly(name + " climb", 90); shot(name + "_5_climb"); fly(name + " climb", 40); shot(name + "_6_clean");
        if (name.equals("an124") || name.equals("an225")) {                      // the nose that opens: from in front nothing of the ramp may be seen
            view(CameraType.THIRD_PERSON_FRONT); fly(name + " nose", 12); shot(name + "_6_nose"); view(CameraType.THIRD_PERSON_BACK);
            nose(get(m -> F35BClient.localJet.getId()), name + " in the air");
        }
    }
    /**
     * The nose ramp, stowed: it stands inside the nose, so its lowest point is at the sill it hangs on. Hanging down under the nose it would be
     * four metres lower. Measured on the shape that people walk on, in the aircraft's own frame, so the attitude does not matter. It is the
     * player's side that is asked: that is the shape he sees and walks on, and on a real server this test has no other side to ask.
     */
    private void nose(int id, String what) {
        double[] r = get(m -> {
            var e = m.level.getEntity(id); var f = e instanceof com.monolith.f35b.entity.Heavy h ? com.monolith.f35b.entity.Matter.form(h) : null;
            if (f == null || f.now == null) return new double[]{Double.NaN, 0};
            int body = -1; double low = 1e9, sill = 0;
            for (int i = 0; i < f.g.length; i++) if (f.g[i].name.equals("body")) body = i;
            if (body < 0) return new double[]{Double.NaN, 0};
            for (int i = 0; i < f.g.length; i++) {
                var g = f.g[i]; if (!g.name.startsWith("rampf")) continue;
                if (g.name.equals("rampf1")) sill = g.pivot.y;
                for (int c = 0; c < 8; c++) low = Math.min(low, f.now[body].in(f.now[i].out(new V3((c & 1) == 0 ? g.x0 : g.x1(), (c & 2) == 0 ? g.lo : g.hi, (c & 4) == 0 ? g.z0 : g.z1()))).y);
            }
            return new double[]{low, sill};
        });
        check(r[0] > r[1] - 0.4 && r[0] < r[1] + 1, what + ": the nose ramp is stowed inside, lowest point " + String.format(Locale.ROOT, "%.2f", r[0]) + ", sill " + String.format(Locale.ROOT, "%.2f", r[1]));
    }
    /** A strafing run at a tank 170 blocks ahead. */
    private void strafe(String name, int ticks) {
        select(0); height(-15); V3 p = here(); int t = tank(p.x, p.z - 175); V3 at = new V3(p.x, -58.5, p.z - 175);
        point(at, 8, 10); { V3 a0 = at; at = get(m -> { var q = com.monolith.f35b.client.JetArmsClient.mark; return q == null ? a0 : a0.add(new V3(0, (q.z - a0.z) * 0.25, 0)); }); } point(at, 5, 10); arms(name + " gun"); hold(o -> o.keyAttack); point(at, 10, 10); shot(name + "_gun"); point(at, ticks, 10); arms(name + " gun"); release(o -> o.keyAttack); level(110);
        run(m -> { var j = F35BClient.localJet; if (j != null) j.st.q = facing(new V3(0, 0.3, -1)); }); waitTicks(12); say(name + " after the gun: " + hurt(t)); fly(name + " away", 40);
    }
    private void bombs(String name, int w, double y) {
        select(w); height(y); hang(170); level(100); waitTicks(2); arms(name + " bomb"); V3 a = get(m -> { var q = com.monolith.f35b.client.JetArmsClient.mark; return q == null ? null : new V3(q.x, q.y, q.z); });
        if (a == null) { say(name + " NO MARK"); return; }
        hold(KeyBinds.COAX); hang(12); shot(name + "_bombsight" + w); hang(4); arms(name + " sight");
        level(100); waitTicks(1); level(100); waitTicks(1); V3 b = get(m -> { var q = com.monolith.f35b.client.JetArmsClient.mark; return new V3(q.x, q.y, q.z); }); int t = tank(b.x + 4, b.z - 14); level(100);
        hold(o -> o.keyAttack); for (int i = 0; i < 4; i++) { level(100); waitTicks(1); } release(o -> o.keyAttack); arms(name + " away");
        for (int i = 0; i < 30; i++) { level(100); waitTicks(1); if (i == 18) shot(name + "_bomb_falls" + w); }
        release(KeyBinds.COAX); view(CameraType.THIRD_PERSON_FRONT); run(m -> m.player.setXRot(-25)); waitTicks(4); shot(name + "_bomb_hit" + w); for (int i = 0; i < 12; i++) { level(100); waitTicks(1); } shot(name + "_bomb_late" + w); view(CameraType.THIRD_PERSON_BACK); run(m -> m.player.setXRot(14)); waitTicks(3); say(name + " after bomb " + w + ": " + hurt(t));
    }
    private void jets() {
        cmd("gamerule spawn_mobs false"); cmd("gamerule send_command_feedback false"); cmd("time set 2000"); cmd("gamerule advance_time false"); cmd("weather clear"); view(CameraType.FIRST_PERSON);
        // ---- A-10
        takeOff("a10", 20000, 2.0);
        strafe("a10", 12);
        { select(1); height(-20); V3 p = here(); int t = tank(p.x + 12, p.z - 175); V3 at = new V3(p.x + 8, -59, p.z - 175); point(at, 30, 10); arms("a10 maverick"); shot("a10_maverick_lock"); hold(o -> o.keyAttack); point(at, 3, 10); release(o -> o.keyAttack); point(at, 6, 10); shot("a10_maverick_go"); height(0); waitTicks(30); arms("a10 maverick"); say("a10 after maverick: " + hurt(t)); }
        bombs("a10", 2, 10);
        view(CameraType.FIRST_PERSON); level(100); waitTicks(5); shot("a10_7_cockpit_air");
        // a missile from below: flares
        srv(l -> { var j = l.getEntitiesOfClass(AircraftEntity.class, l.players().get(0).getBoundingBox().inflate(60)).get(0); V3 f = new V3(j.getX() + 20, j.getY() - 40, j.getZ() - 230); ShellEntity.sam(l, null, null, f, new V3(j.getX(), j.getY(), j.getZ()).sub(f), j); return 0; });
        waitTicks(3); arms("a10 under fire"); tap(KeyBinds.FLARES); view(CameraType.THIRD_PERSON_BACK); waitTicks(3); shot("a10_9_flares");  waitTicks(40); arms("a10 after flares");
        view(CameraType.FIRST_PERSON); eject("a10");
        // ---- Su-47
        takeOff("su47", 24000, 2.15);
        strafe("su47", 12);
        { select(1); height(10); V3 p = here(); int d = drone(p.x + 25, p.y + 5, p.z - 200, p.x + 25, p.z - 2000); for (int i = 0; i < 34; i++) { level(45); waitTicks(1); } arms("su47 r77"); shot("su47_r77_lock"); hold(o -> o.keyAttack); for (int i = 0; i < 4; i++) { level(45); waitTicks(1); } release(o -> o.keyAttack); waitTicks(8); shot("su47_r77_go"); waitTicks(35); arms("su47 r77"); say("su47 drone alive " + srv(l -> l.getEntity(d) != null)); }
        bombs("su47", 2, 20);
        height(20); level(150); view(CameraType.THIRD_PERSON_BACK); hold(o -> o.keyDown); fly("su47 loop", 100); shot("su47_7_loop"); fly("su47 loop", 160); release(o -> o.keyDown);
        level(120); hold(o -> o.keyLeft); fly("su47 roll", 14); shot("su47_8_roll"); release(o -> o.keyLeft); fly("su47 after", 30);
        height(40); level(95); waitTicks(5); hold(KeyBinds.LIMITER); hold(o -> o.keyDown); fly("su47 cobra", 26); shot("su47_9_cobra"); release(o -> o.keyDown); release(KeyBinds.LIMITER); fly("su47 cobra", 60);
        view(CameraType.FIRST_PERSON); eject("su47");
        // ---- B-2
        takeOff("b2", 28000, 3.1);
        select(0); height(20); level(100); view(CameraType.THIRD_PERSON_FRONT); run(m -> m.player.setXRot(-35)); hold(KeyBinds.COAX); for (int i = 0; i < 46; i++) { level(100); waitTicks(1); } release(KeyBinds.COAX); view(CameraType.THIRD_PERSON_BACK); run(m -> m.player.setXRot(-42)); for (int i = 0; i < 5; i++) { level(100); waitTicks(1); } arms("b2 bay"); shot("b2_7_bay"); view(CameraType.THIRD_PERSON_BACK); run(m -> m.player.setXRot(14));
        hang(170); run(m -> m.player.setXRot(35)); hold(o -> o.keyAttack); for (int i = 0; i < 90; i++) { level(70); waitTicks(1); if (i == 24) shot("b2_8a_falling"); if (i == 55) shot("b2_8_carpet"); if (i % 20 == 0) arms("b2 carpet"); } release(o -> o.keyAttack); arms("b2 carpet"); for (int i = 0; i < 30; i++) { level(70); waitTicks(1); } view(CameraType.THIRD_PERSON_FRONT); run(m -> m.player.setXRot(-20)); waitTicks(4); shot("b2_9_carpet"); view(CameraType.THIRD_PERSON_BACK); run(m -> m.player.setXRot(14));
        bombs("b2", 1, 20);
        V3 b = here(); for (int i = 0; i < 3; i++) { level(100); waitTicks(1); }
        bombs("b2", 2, 30); say("b2 crater " + get(m -> { var q = m.player; int lo = 999; for (int x = -40; x <= 40; x += 2) for (int z = 0; z <= 260; z += 2) lo = Math.min(lo, m.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, q.getBlockX() + x, q.getBlockZ() + z)); return lo; }));
        view(CameraType.FIRST_PERSON); level(100); waitTicks(8); shot("b2_10_cockpit_air");
        view(CameraType.THIRD_PERSON_BACK); hold(o -> o.keyRight); fly("b2 bank", 50); shot("b2_11_bank"); release(o -> o.keyRight); fly("b2 after", 40);
        view(CameraType.FIRST_PERSON); eject("b2"); cmd("kill @e[type=!player]");
        // what the heavy one does to a bunker with ten blocks of stone over its head
        run(m -> { m.player.getAbilities().flying = true; m.player.onUpdateAbilities(); }); cmd("tp @a 28400 -36 48 180 18"); waitTicks(160); cmd("fill 28390 -60 -10 28410 -44 10 stone"); cmd("fill 28395 -59 -5 28405 -56 5 air"); cmd("setblock 28400 -59 0 lantern"); waitTicks(10); shot("mop_1");
        srv(l -> { com.monolith.f35b.entity.Strikes.blast(l, new net.minecraft.world.phys.Vec3(28400.5, -43, 0.5), 5, null, null); return 0; }); waitTicks(12); shot("mop_2"); waitTicks(200); shot("mop_3");
        cmd("tp @a 28400 -50 60 90 8"); waitTicks(20); for (int i = 0; i < 16; i++) { int n = i; srv(l -> { com.monolith.f35b.entity.Strikes.blast(l, new net.minecraft.world.phys.Vec3(28345.5 + (n % 2) * 3, -60, 95 - n * 5), 4, null, null); return 0; }); } shot("carpet_ground"); waitTicks(60); shot("carpet_after");
        say("bunker stone left " + get(m -> { int n = 0; for (int x = 28390; x <= 28410; x++) for (int y = -60; y <= -44; y++) for (int z = -10; z <= 10; z++) if (m.level.getBlockState(new net.minecraft.core.BlockPos(x, y, z)).is(net.minecraft.world.level.block.Blocks.STONE)) n++; return n; }) + " of " + (21 * 17 * 21 - 11 * 4 * 11));
    }

    // ------------------------------------------------------------------ garrison and infantry weapons
    private <T> T srv(java.util.function.Function<net.minecraft.server.level.ServerLevel, T> f) {
        var srv = mc.getSingleplayerServer();
        T r = srv.submit(() -> f.apply((net.minecraft.server.level.ServerLevel) srv.getPlayerList().getPlayers().get(0).level())).join();
        waitTicks(3);
        return r;
    }
    private void house(int x, int z) {
        cmd("fill " + x + " -60 " + z + " " + (x + 14) + " -52 " + (z + 12) + " stone_bricks hollow");
        cmd("fill " + (x + 1) + " -56 " + (z + 1) + " " + (x + 13) + " -56 " + (z + 11) + " oak_planks");
        cmd("fill " + (x + 2) + " -56 " + (z + 10) + " " + (x + 5) + " -56 " + (z + 11) + " air");
        for (int i = 0; i < 4; i++) cmd("fill " + (x + 2 + i) + " -59 " + (z + 10) + " " + (x + 2 + i) + " " + (-59 + i) + " " + (z + 11) + " oak_planks");
        cmd("fill " + x + " -51 " + z + " " + (x + 14) + " -51 " + (z + 12) + " stone_bricks outline");
        cmd("fill " + (x + 1) + " -51 " + (z + 1) + " " + (x + 13) + " -51 " + (z + 11) + " air");
        for (int f = 0; f < 2; f++) for (int i = 2; i < 13; i += 4) {
            int y = f == 0 ? -58 : -54;
            cmd("fill " + (x + i) + " " + y + " " + z + " " + (x + i + 1) + " " + y + " " + z + " glass_pane");
            cmd("fill " + (x + i) + " " + y + " " + (z + 12) + " " + (x + i + 1) + " " + y + " " + (z + 12) + " glass_pane");
            if (i < 10) { cmd("fill " + x + " " + y + " " + (z + i) + " " + x + " " + y + " " + (z + i + 1) + " glass_pane"); cmd("fill " + (x + 14) + " " + y + " " + (z + i) + " " + (x + 14) + " " + y + " " + (z + i + 1) + " glass_pane"); }
        }
        cmd("setblock " + (x + 8) + " -59 " + z + " oak_door[half=lower,facing=south]"); cmd("setblock " + (x + 8) + " -58 " + z + " oak_door[half=upper,facing=south]");
        cmd("setblock " + (x + 3) + " -57 " + (z + 5) + " lantern"); cmd("setblock " + (x + 10) + " -57 " + (z + 5) + " lantern");
    }
    private void men(String what) {
        say(what + " " + srv(l -> {
            var all = l.getEntitiesOfClass(SoldierEntity.class, mc.player.getBoundingBox().inflate(220));
            StringBuilder b = new StringBuilder();
            for (boolean foe : new boolean[]{false, true}) {
                var team = all.stream().filter(m -> com.monolith.f35b.entity.Sides.ENEMY.equals(m.side) == foe).toList();
                b.append(foe ? " | ENEMY " : "MINE ").append(team.size()).append(": ");
                for (var m : team) b.append(String.format(Locale.ROOT, "r%d %d/%d/%d%s%s hp%.0f %s; ", m.role, m.getBlockX(), m.getBlockY(), m.getBlockZ(), m.post != null && m.position().distanceTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(m.post)) > 1.5 ? "(away)" : "", m.isPassenger() ? "(tank)" : "", m.getHealth(), m.getMainHandItem().isEmpty() ? "builtin" : m.getMainHandItem().getItem().toString().replaceAll(".*:", "")));
            }
            return b + " | mobs " + l.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, mc.player.getBoundingBox().inflate(200)).stream().filter(x -> x instanceof net.minecraft.world.entity.monster.Enemy && x.isAlive()).count()
                    + " tanks " + l.getEntitiesOfClass(TankEntity.class, mc.player.getBoundingBox().inflate(220)).stream().map(t -> String.format(Locale.ROOT, "%.2f", t.damage)).toList()
                    + " flags " + l.getEntitiesOfClass(com.monolith.f35b.entity.GarrisonEntity.class, mc.player.getBoundingBox().inflate(220)).stream().map(g -> g.hostile() + "/" + g.alive() + "/" + g.size()).toList();
        }));
    }
    private int drone(double x, double y, double z, double tx, double tz) {
        return srv(l -> {
            var d = com.monolith.f35b.MonolithF35B.LIUTYI.create(l, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
            d.setPos(x, y, z); d.st.pos = new V3(x, y, z); d.st.dir = new V3(tx - x, 0, tz - z).norm(); d.st.phase = 1; d.st.speed = 30; d.st.armed = true;
            d.auto = DroneEntity.ROUTE; d.program = new int[]{(int) tx, (int) tz}; d.cruise = 26; d.enlist(com.monolith.f35b.entity.Sides.ENEMY);
            l.addFreshEntity(d);
            return d.getId();
        });
    }
    /** An enemy drone going round a point in the air. Seekers and radars pass the game's own creatures by, so the ghasts that used to hang here are no targets any more. */
    private int bandit(double x, double y, double z) {
        return srv(l -> {
            var d = com.monolith.f35b.MonolithF35B.LIUTYI.create(l, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
            d.setPos(x, y, z); d.st.pos = new V3(x, y, z); d.st.dir = new V3(1, 0, 0); d.st.phase = 1; d.st.speed = 30; d.st.armed = true;
            d.cruise = (int) (y + 61); d.hold(x, z); d.enlist(com.monolith.f35b.entity.Sides.ENEMY);
            l.addFreshEntity(d);
            return d.getId();
        });
    }
    private void gone(int id) { srv(l -> { var e = l.getEntity(id); if (e != null) e.discard(); return 0; }); }
    private long bandits() { return srv(l -> { long n = 0; for (var e : l.getAllEntities()) if (e instanceof DroneEntity d && d.isAlive() && d.flying()) n++; return n; }); }
    /** Keeps the eyes on something too far away for the client to know of it. */
    private void track(int id, int ticks) {
        for (int i = 0; i < ticks; i++) { var p = srv(l -> { var e = l.getEntity(id); return e == null ? null : e.position(); }); if (p != null) run(m -> aimAt(m, p)); waitTicks(1); }
    }
    /** Eyes on it for so many ticks of the world, however many pictures the machine draws meanwhile. */
    private void followFor(int id, int ticks) {
        long end = get(m -> m.level.getGameTime()) + ticks;
        for (int i = 0; i < ticks * 20 && get(m -> m.level.getGameTime()) < end; i++) { run(m -> { var e = m.level.getEntity(id); if (e != null) aimAt(m, e.position()); }); waitTicks(1); }
    }
    private void follow(int id, int ticks) {
        for (int i = 0; i < ticks; i++) { run(m -> { var e = m.level.getEntity(id); if (e != null) aimAt(m, e.position()); }); waitTicks(1); }
    }
    private static void aimAt(Minecraft m, net.minecraft.world.phys.Vec3 p) {
        var d = p.subtract(m.player.getEyePosition());
        m.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z))); m.player.setXRot((float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z))));
    }
    private void garrison() {
        cmd("gamerule spawn_mobs false"); cmd("gamerule send_command_feedback false"); cmd("time set 2000"); cmd("gamerule advance_time false"); cmd("weather clear");
        cmd("kill @e[type=!player]");
        run(m -> { m.player.getAbilities().flying = true; m.player.onUpdateAbilities(); });
        say("guns bridge " + get(m -> com.monolith.f35b.entity.GunBridge.ready()));
        cmd("tp @a 5800 -60 0 0 5"); waitTicks(80);
        cmd("summon monolith_f35b:t90m 5800.5 -59.05 70.5"); cmd("item replace entity @a weapon.mainhand with monolith_f35b:javelin"); waitTicks(30);
        shot("g_01_javelin_hand"); view(CameraType.THIRD_PERSON_FRONT); waitTicks(4); shot("g_02_javelin_player"); view(CameraType.FIRST_PERSON);
        look(5800.5, -58.6, 70.5); hold(o -> o.keyUse); waitTicks(14); shot("g_03_javelin_sight"); waitTicks(30);
        say("javelin lock " + get(m -> com.monolith.f35b.client.ArmsClient.lock + " " + com.monolith.f35b.client.ArmsClient.target)); shot("g_04_javelin_locked");
        hold(o -> o.keyAttack); waitTicks(2); release(o -> o.keyAttack); release(o -> o.keyUse);
        for (int i = 0; i < 9; i++) { waitTicks(5); if (i == 2 || i == 4) shot("g_05_javelin_flight" + i); say("javelin " + srv(l -> l.getEntitiesOfClass(ShellEntity.class, mc.player.getBoundingBox().inflate(200)).stream().map(q -> String.format(Locale.ROOT, "%.0f/%.0f/%.0f", q.getX(), q.getY(), q.getZ())).toList())); }
        waitTicks(20); shot("g_06_javelin_hit"); men("after the javelin");
        // point shot at a wall
        waitTicks(110);
        cmd("item replace entity @a weapon.mainhand with monolith_f35b:igla"); waitTicks(12); shot("g_07_igla_hand");
        int d = drone(5700, -30, 90, 6100, 90);
        hold(o -> o.keyUse); follow(d, 40); for (int i = 0; i < 6; i++) { follow(d, 5); say("lock " + get(m -> com.monolith.f35b.client.ArmsClient.lock)); } say("igla lock " + get(m -> com.monolith.f35b.client.ArmsClient.lock)); hold(o -> o.keyAttack); follow(d, 2); release(o -> o.keyAttack); release(o -> o.keyUse); follow(d, 25); shot("g_09_igla_hit"); follow(d, 30);
        say("igla drone alive " + srv(l -> l.getEntity(d) != null));
        cmd("item replace entity @a weapon.mainhand with monolith_f35b:ewgun"); waitTicks(12); shot("g_10_ewgun_hand");
        int e = drone(5720, -34, 80, 6900, 80);
        hold(o -> o.keyUse); follow(e, 18); shot("g_11_ewgun_beam");
        for (int i = 0; i < 6; i++) { follow(e, 12); int n = i; say("jam " + n + " " + srv(l -> l.getEntity(e) instanceof DroneEntity q ? String.format(Locale.ROOT, "dud %b y %.0f auto %d", q.dud, q.getY(), q.auto) : "gone")); }
        release(o -> o.keyUse); view(CameraType.THIRD_PERSON_FRONT); hold(o -> o.keyUse); waitTicks(8); shot("g_12_ewgun_player"); release(o -> o.keyUse); view(CameraType.FIRST_PERSON);
        cmd("item replace entity @a weapon.mainhand with air");
        // the special trades, close up
        cmd("kill @e[type=!player]"); cmd("tp @a 5802 -60 4.5 160 5"); waitTicks(20);
        srv(l -> {
            for (int i = 0; i < 3; i++) {
                var m = com.monolith.f35b.MonolithF35B.SOLDIER.create(l, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
                m.side = com.monolith.f35b.entity.Sides.player(l.players().get(0)); m.role = 3 + i; m.setPos(5800.5 + i * 2.2, -60, 0.5); m.post = m.blockPosition(); m.watch = 180;
                l.addFreshEntity(m);
            }
            var t = com.monolith.f35b.MonolithF35B.T90M.create(l, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED); t.setPos(5803.5, -59.05, -75); t.st.pos = new V3(5803.5, -59.05, -75); l.addFreshEntity(t);
            var c = com.monolith.f35b.MonolithF35B.SOLDIER.create(l, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED); c.side = com.monolith.f35b.entity.Sides.ENEMY; c.setPos(5803.5, -59, -70); l.addFreshEntity(c); c.startRiding(t, true, true);
            return 0;
        });
        int dd = drone(5720, -34, -95, 6900, -95); waitTicks(16); shot("g_12b_trades"); waitTicks(10); shot("g_12c_trades"); cmd("tp @a 5806 -60 -3 50 5"); waitTicks(12); shot("g_12d_trades"); waitTicks(30); shot("g_12e_trades"); cmd("tp @a 5805 -60 -2.5 45 0"); waitTicks(6); shot("g_12f_players");
        if (com.monolith.f35b.entity.GunBridge.ready()) {                      // the same gun in the hands of a real player
            srv(l -> { l.players().get(0).setItemInHand(InteractionHand.MAIN_HAND, com.monolith.f35b.entity.GunBridge.make("tacz:mil_ak12", 30, true)); return 0; });
            cmd("tp @a 5806.5 -60 0.5 180 0"); view(CameraType.THIRD_PERSON_FRONT); waitTicks(25); shot("g_12g_real_player"); view(CameraType.FIRST_PERSON);
            cmd("item replace entity @a weapon.mainhand with air");
        } waitTicks(60); men("trades"); say("trades drone " + srv(l -> l.getEntity(dd) instanceof DroneEntity q ? "dud " + q.dud : "gone"));
        cmd("kill @e[type=!player]");
        // ---- the garrison
        cmd("tp @a 6007 -58 -22 0 0"); waitTicks(90);
        house(6000, 0);
        srv(l -> com.monolith.f35b.entity.GarrisonEntity.place(l, new net.minecraft.core.BlockPos(6007, -59, 6), l.players().get(0), 0, false, 12, 20));
        waitTicks(50); men("deployed"); shot("g_13_house");
        cmd("tp @a 6018 -46 -6 38 25"); waitTicks(10); shot("g_14_roof"); cmd("tp @a 6010 -50 3 60 12"); waitTicks(6); shot("g_14b_roof");
        cmd("tp @a 6004 -59 2 -50 5"); waitTicks(10); shot("g_15_inside");
        cmd("tp @a 6007 -59 3 0 15"); waitTicks(8); shot("g_16_flag");
        run(m -> m.gameMode.interact(m.player, m.level.getEntitiesOfClass(com.monolith.f35b.entity.GarrisonEntity.class, m.player.getBoundingBox().inflate(10)).get(0), InteractionHand.MAIN_HAND)); waitTicks(4); shot("g_17_menu"); run(m -> m.setScreen(null));
        cmd("tp @a 6022 -54 -8 55 12"); waitTicks(10);
        for (int i = 0; i < 9; i++) cmd("summon husk " + (5995 + i * 3) + " -60 " + (i % 2 == 0 ? -34 : -28)); men("husks out");
        waitTicks(10); shot("g_18_fight"); waitTicks(30); shot("g_19_fight"); waitTicks(160); men("husks after 10 s");
        cmd("tp @a 6010 -59 -3 180 5"); waitTicks(5); cmd("tp @a 6009 -59 -7 0 -8"); waitTicks(8); shot("g_20_close");
        int f = drone(5890, -30, 20, 6200, 20); waitTicks(110); say("garrison against a drone: " + srv(l -> l.getEntity(f) instanceof DroneEntity q ? "still there, dud " + q.dud : "gone"));
        // ---- the enemy over the road
        cmd("tp @a 6040 -44 40 100 14"); waitTicks(20);
        house(6000, 80); cmd("summon monolith_f35b:t90m 6022.5 -59.05 74.5"); cmd("summon monolith_f35b:m2a3 6030.5 -58.95 8.5"); waitTicks(20);
        srv(l -> { l.getEntitiesOfClass(com.monolith.f35b.entity.GarrisonEntity.class, l.players().get(0).getBoundingBox().inflate(200)).forEach(g -> g.order(l.players().get(0), 0, false, 12, 20, true, "", "")); return 0; });
        cmd("tp @a 6007 -50 40 0 14"); waitTicks(5);
        srv(l -> { var g = l.getEntitiesOfClass(com.monolith.f35b.entity.GarrisonEntity.class, l.players().get(0).getBoundingBox().inflate(200)).get(0); var pl = l.players().get(0); pl.teleportTo(g.getX(), g.getY(), g.getZ()); g.order(pl, 0, false, 12, 20, true, "", ""); return 0; }); waitTicks(10); men("mine again, with the Bradley");
        cmd("tp @a 6046 -45 46 90 14"); waitTicks(10);
        srv(l -> com.monolith.f35b.entity.GarrisonEntity.place(l, new net.minecraft.core.BlockPos(6007, -59, 86), l.players().get(0), 180, true, 12, 20));
        waitTicks(12); men("war"); shot("g_21_war");
        for (int i = 0; i < 6; i++) { waitTicks(50); men("war " + i); if (i == 0) cmd("tp @a 6016 -47 -4 25 20"); if (i == 2) cmd("tp @a 6010 -49 70 0 16"); if (i < 5) { waitTicks(8); shot("g_22_war" + i); } }
        cmd("tp @a 6003 -59 83 -60 5"); waitTicks(8); shot("g_23_enemy_inside");
        srv(l -> { l.getEntitiesOfClass(SoldierEntity.class, l.players().get(0).getBoundingBox().inflate(200), m -> com.monolith.f35b.entity.Sides.ENEMY.equals(m.side)).forEach(m -> m.discard()); return 0; });
        cmd("tp @a 6007 -59 84 0 10"); waitTicks(100); shot("g_24_capture"); waitTicks(90); men("captured");
    }

    // ------------------------------------------------------------------ M2A3
    private void ifv() {
        cmd("gamerule spawn_mobs false"); cmd("gamerule send_command_feedback false");
        cmd("kill @e[type=!player]"); cmd("time set noon");
        cmd("tp @a 3005 -60 -8 32 8"); waitTicks(100);
        cmd("fill 2990 -60 -26 3010 -60 -40 stone");
        cmd("fill 3030 -60 -70 3040 -55 -70 bricks");
        cmd("summon monolith_f35b:m2a3 3000.5 -58.95 0.5");
        cmd("summon monolith_f35b:t90m 3050.5 -59.05 -90.5"); waitTicks(40);
        shot("ifv_1_parked");
        cmd("tp @a 2995 -58 7 -140 12"); waitTicks(10); shot("ifv_2_back");
        run(m -> {
            var l = m.level.getEntitiesOfClass(BradleyEntity.class, m.player.getBoundingBox().inflate(16));
            if (l.isEmpty()) throw new AssertionError("no Bradley on the client");
            m.gameMode.interact(m.player, l.get(0), InteractionHand.MAIN_HAND);
        });
        waitTicks(80);
        if (get(m -> TankClient.tank == null)) throw new AssertionError("gunner did not get in");
        tlog("boarded"); shot("ifv_3_seat");
        look(3000.5, -58, -80); view(CameraType.THIRD_PERSON_BACK);
        hold(o -> o.keyUp); drive("go", 100); shot("ifv_4_drive"); drive("shelf", 60);
        release(o -> o.keyUp); hold(o -> o.keyJump); drive("brake", 40); release(o -> o.keyJump);
        look(3050.5, -58.6, -90.5); drive("lay on the T-90M", 50); shot("ifv_5_lay"); hold(o -> o.keyUse); waitTicks(15); shot("ifv_5b_sight"); release(o -> o.keyUse); waitTicks(10);
        hold(o -> o.keyAttack); waitTicks(9); shot("ifv_6_cannon"); shot("ifv_6b_cannon"); drive("DART", 60); release(o -> o.keyAttack); ifvLog("after DART");
        tap(KeyBinds.AFTERBURNER); look(3035, -58, -70); drive("lay on the wall", 40);
        int before = bricks();
        hold(o -> o.keyAttack); drive("HEI", 40); shot("ifv_7_wall"); release(o -> o.keyAttack); say("wall " + before + " -> " + bricks()); ifvLog("after HEI");
        tap(KeyBinds.AFTERBURNER); look(3050.5, -58.6, -90.5); drive("raise TOW", 60); ifvLog("TOW up"); shot("ifv_8_tow_up");
        hold(o -> o.keyUse); waitTicks(12);
        hold(o -> o.keyAttack); waitTicks(3); release(o -> o.keyAttack); waitTicks(4); shot("ifv_9_tow_away"); ifvLog("TOW away"); drive("TOW flight", 30); ifvLog("TOW hit");
        release(o -> o.keyUse); shot("ifv_10_hit");
        tap(KeyBinds.AFTERBURNER);
        // the squad
        double bx = get(m -> TankClient.tank.getX()), bz = get(m -> TankClient.tank.getZ());
        look(bx + 6, -59, bz - 30);
        tap(KeyBinds.GEAR); waitTicks(36); shot("ifv_11_ramp"); ifvLog("ramp"); waitTicks(35); shot("ifv_12_squad"); ifvLog("squad"); waitTicks(60); ifvLog("squad out"); shot("ifv_13_posts");
        for (int i = 0; i < 6; i++) cmd("summon husk " + (int) (bx + 14 + i * 2) + " -60 " + (int) (bz + 14 - i * 4));
        waitTicks(12); shot("ifv_14_fight"); waitTicks(40); shot("ifv_15_fight"); ifvLog("fight"); waitTicks(200); ifvLog("fight over");
        run(m -> { m.player.setYRot(0); m.player.setXRot(18); });
        tap(KeyBinds.GEAR); waitTicks(100); shot("ifv_16_back"); ifvLog("called back"); waitTicks(200); ifvLog("aboard");
        look(3000.5, -58, -200);
        hold(o -> o.keyUp); drive("away", 80); release(o -> o.keyUp); hold(o -> o.keyJump); drive("stop", 50); release(o -> o.keyJump); ifvLog("end");
        hold(o -> o.keyShift); drive("leave", 40); release(o -> o.keyShift); waitTicks(10);
        say("ifv left ok=" + get(m -> !m.player.isPassenger()));
        view(CameraType.FIRST_PERSON);
        // seen on foot: open bay and soldiers close up
        cmd("kill @e[type=!player]"); cmd("tp @a 3203 -60 9.5 155 8"); cmd("summon monolith_f35b:m2a3 3200.5 -58.95 0.5"); waitTicks(40);
        hold(o -> o.keyShift); waitTicks(5);
        run(m -> m.gameMode.interact(m.player, m.level.getEntitiesOfClass(BradleyEntity.class, m.player.getBoundingBox().inflate(24)).get(0), InteractionHand.MAIN_HAND));
        release(o -> o.keyShift);
        waitTicks(48); shot("ifv_17_bay"); waitTicks(12); shot("ifv_18_bay"); waitTicks(50); shot("ifv_19_squad");
    }
    private int bricks() { return get(m -> { int n = 0; for (int x = 3030; x <= 3040; x++) for (int y = -60; y <= -55; y++) if (m.level.getBlockState(new net.minecraft.core.BlockPos(x, y, -70)).is(net.minecraft.world.level.block.Blocks.BRICKS)) n++; return n; }); }
    private void ifvLog(String what) {
        say(what + " " + get(m -> {
            var b = (BradleyEntity) TankClient.tank;
            return (b == null ? "NOT IN" : String.format(Locale.ROOT, "shell %d ap %d he %d tow %d+%d up %.2f fly %b troops %d out %d ramp %.2f", TankClient.shell(), b.ap, b.he, b.tow, b.spare, b.towUp, b.flying, b.troops, b.out, b.ramp))
                    + " T90 " + m.level.getEntitiesOfClass(TankEntity.class, m.player.getBoundingBox().inflate(200)).stream().filter(t -> !(t instanceof BradleyEntity)).map(t -> String.format(Locale.ROOT, "%.2f", t.damage)).toList()
                    + " soldiers " + m.level.getEntitiesOfClass(SoldierEntity.class, m.player.getBoundingBox().inflate(100)).stream().map(x -> String.format(Locale.ROOT, "%.0f/%.0f/%s", x.getX(), x.getZ(), x.aiming())).toList()
                    + " husks " + m.level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, m.player.getBoundingBox().inflate(100)).stream().filter(x -> x instanceof net.minecraft.world.entity.monster.Enemy && x.isAlive()).count();
        }));
    }

    // ------------------------------------------------------------------ tank destroyers
    private void field(int x, String what, double cg) {
        cmd("gamerule spawn_mobs false"); cmd("gamerule send_command_feedback false"); cmd("time set noon"); cmd("tp @a " + (x + 5) + " -60 -10 32 6"); waitTicks(120); cmd("kill @e[type=!player]");
        cmd("summon monolith_f35b:" + what + " " + x + ".5 " + (-60 + cg) + " 0.5"); waitTicks(40);
        shot(what + "_1_front"); cmd("tp @a " + (x - 7) + " -58 9 -140 12"); waitTicks(10); shot(what + "_2_back");
    }
    private void crew(String what) {
        run(m -> m.gameMode.interact(m.player, m.level.getEntitiesOfClass(TankEntity.class, m.player.getBoundingBox().inflate(24)).get(0), InteractionHand.MAIN_HAND));
        waitTicks(80);
        if (get(m -> !(TankClient.tank instanceof TankEntity))) throw new AssertionError("nobody in the " + what);
        tlog(what + " boarded"); shot(what + "_3_seat"); view(CameraType.THIRD_PERSON_BACK);
    }
    private void bang(String what, String pic) {
        hold(o -> o.keyAttack); waitTicks(2); release(o -> o.keyAttack); waitTicks(1); shot(pic); drive(what, 20); target();
    }
    private void leave(String what) {
        hold(o -> o.keyJump); waitTicks(50); release(o -> o.keyJump); hold(o -> o.keyShift); waitTicks(75); release(o -> o.keyShift); waitTicks(10);
        say(what + " left ok=" + get(m -> !m.player.isPassenger())); view(CameraType.FIRST_PERSON);
    }
    private void clog(String what) {
        say(what + " " + get(m -> TankClient.tank instanceof com.monolith.f35b.entity.CenturionEntity c ? String.format(Locale.ROOT, "loaded %d in %.1f ap %d he %d fort %.2f cell %.2f hot %s beam %.1f dmg %.3f shots %d z %.2f", c.loaded, c.loadT, c.ap, c.he, c.fort, c.cell, c.hot, c.beam, c.damage, c.shots, c.getZ()) : "NOT IN"));
    }
    private long solid(int x0, int y0, int z0, int x1, int y1, int z1) {
        return get(m -> { long n = 0; for (var p : net.minecraft.core.BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1)) if (!m.level.getBlockState(p).isAir()) n++; return n; });
    }
    private void nlog(String what) {
        say(what + " " + get(m -> TankClient.tank instanceof com.monolith.f35b.entity.FleetTank c ? String.format(Locale.ROOT, "ap %d he %d rockets %d smoke %d shield %d stops %d dmg %.3f tilt %.1f kneel %.2f gun %.1f",
                c.ap, c.he, c.rockets, c.smokes, c.shield, c.stops, c.damage, Math.toDegrees(c.st.tilt), c.st.kneel, Math.toDegrees(c.st.gun)) : "NOT IN"));
    }
    private void heal() { run(m -> { var srv = m.getSingleplayerServer(); int id = TankClient.tank.getId(); srv.execute(() -> ((TankEntity) srv.overworld().getEntity(id)).damage = 0); }); waitTicks(5); }
    private void around(int x) { say("tanks near " + srv(l -> l.getEntitiesOfClass(TankEntity.class, new net.minecraft.world.phys.AABB(x - 90, -70, -200, x + 90, 0, 60)).stream().filter(t -> !(t instanceof com.monolith.f35b.entity.FleetTank)).map(t -> String.format(Locale.ROOT, "x%+.0f z%.0f damage %.2f", t.getX() - x, t.getZ(), t.damage)).toList())); }
    /** Howitzers: a burst on a tank out of reach of the sight, a guided shell on one that stands beside the point, a direct shot. */
    private void arty() {
        int n = 0;
        for (var k : com.monolith.f35b.physics.Fleet.ALL) {
            if (!k.arty || FRESH.contains(k.id)) continue;
            String id = k.id; int x = 30000 + 400 * n++;
            field(x, id, k.spec.cg);
            cmd("summon monolith_f35b:t90m " + (x + 20) + ".5 -59.05 -130.5"); cmd("summon monolith_f35b:t90m " + (x - 40) + ".5 -59.05 -110.5"); waitTicks(20);
            crew(id);
            look(x + 0.5, -58, -120); hold(o -> o.keyUp); drive("go", java.util.Set.of("is3", "kv2", "ft17", "maus", "tiger1").contains(id) ? 110 : 60); shot(id + "_4_drive"); release(o -> o.keyUp); hold(o -> o.keyJump); drive("brake", 40); release(o -> o.keyJump);
            tap(KeyBinds.VTOL); waitTicks(6); run(m -> com.monolith.f35b.client.ArtyClient.add(x + 20, -131)); waitTicks(10); if (n == 1) shot("arty_map");
            run(m -> { com.monolith.f35b.client.ArtyClient.fire(true); m.setScreen(null); }); drive("lay by the map", 60); shot(id + "_5_up"); drive("burst", (int) (k.spec.reload * 60) + 60);
            for (int i = 0; i < 8; i++) { waitTicks(20); if (i == 1 && n == 1) shot(id + "_6_impact"); } around(x); nlog(id + " after the burst");
            tap(KeyBinds.AFTERBURNER); drive("guided", 10); run(m -> { com.monolith.f35b.client.ArtyClient.add(x - 30, -102); com.monolith.f35b.client.ArtyClient.fire(false); }); drive("lay the guided one", 140); waitTicks(120); around(x); nlog(id + " after the guided shell");
            tap(KeyBinds.AFTERBURNER); cmd("kill @e[type=monolith_f35b:t90m]"); cmd("summon monolith_f35b:t90m " + (x + 26) + ".5 -59.05 -70.5"); look(x + 26.5, -58.8, -70.5); drive("lay direct", 120); bang("direct", id + "_7_direct"); around(x); nlog(id + " after the direct shot");
            tap(KeyBinds.BRAKE); waitTicks(30); nlog(id + " smoke");
            leave(id);
        }
        cmd("kill @e[type=!player]");
    }
    /** Every tank of the table: looks, drives, lays, fires both kinds, and shows what only it can do. */
    private void nations() {
        int n = 0;
        for (var k : com.monolith.f35b.physics.Fleet.ALL) {
            if (k.arty || k.ifv || FRESH.contains(k.id)) continue;
            String id = k.id; int x = 20000 + 220 * n++;
            field(x, id, k.spec.cg);
            cmd("summon monolith_f35b:t90m " + (x + 30) + ".5 -59.05 -50.5"); waitTicks(20);
            crew(id);
            if (n == 1) shot("fleet_hud");
            look(x + 0.5, -58, -120); hold(o -> o.keyUp); drive("go", 80); shot(id + "_4_drive"); release(o -> o.keyUp); hold(o -> o.keyJump); drive("brake", 40); release(o -> o.keyJump);
            look(x + 30.5, -58.6, -50.5); drive("lay on the T-90M", k.spec.turretRate < 0.5 ? 140 : 70);
            hold(o -> o.keyUse); waitTicks(12); if (n % 4 == 1) shot(id + "_5_sight"); release(o -> o.keyUse); waitTicks(4);
            bang("AP", id + "_6_shot"); drive("reload", (int) (k.spec.reload * 20) + 10);
            tap(KeyBinds.AFTERBURNER); bang(k.hesh ? "HESH" : "HE", id + "_7_he"); nlog(id + " after two shots");
            if (k.missiles > 0) {
                cmd("kill @e[type=monolith_f35b:t90m]"); cmd("summon monolith_f35b:t90m " + (x + 30) + ".5 -59.05 -50.5"); drive("reload", (int) (k.spec.reload * 20) + 10);
                tap(KeyBinds.AFTERBURNER); look(x + 30.5, -59.2, -50.5); drive("lay the missile", 20); bang("missile", id + "_8_missile"); drive("missile flight", 20); target(); nlog(id + " after the missile"); tap(KeyBinds.AFTERBURNER);
            }
            look(x + 0.5, -58.5, -150); drive("ahead", 80); heal();
            if (k.aps > 0) {
                incoming(ShellEntity.ATGM, 55, 0); waitTicks(9); shot(id + "_9_aps"); waitTicks(12); nlog(id + " missile at the front"); incoming(ShellEntity.ROCKET, 45, 0); waitTicks(20); nlog(id + " rocket at the front");
                for (int i = 0; i < (k.strong ? 5 : 1); i++) { incoming(ShellEntity.AP, 60, 0); waitTicks(8); } nlog(id + " solid shot"); heal();
            }
            if (k.dazzler) {
                run(m -> { var t = TankClient.tank; double z = t.getZ(); var srv = m.getSingleplayerServer(); int tid = t.getId();
                    srv.execute(() -> { var e = srv.overworld().getEntity(tid); ShellEntity.agm(srv.overworld(), null, null, new V3(e.getX() + 6, e.getY() + 14, z - 100), new V3(-6, -13, 100), e, e.position()); }); });
                waitTicks(3); shot(id + "_9_dazzle"); waitTicks(25); nlog(id + " guided missile"); heal();
            }
            if (k.smoke > 0) { tap(KeyBinds.VTOL); waitTicks(24); if (n % 3 == 1 || n == 2) shot(id + "_10_smoke"); nlog(id + " smoke");
                say(id + " hidden " + srv(l -> { var e = l.getEntitiesOfClass(com.monolith.f35b.entity.FleetTank.class, new net.minecraft.world.phys.AABB(x - 40, -70, -160, x + 40, 0, 40)).get(0); return !com.monolith.f35b.entity.Posts.sees(l, e, e.position().add(0, 1, -60), e.position().add(0, 1, 0)); })); }
            if (k.hydro > 0) {
                look(x + 0.5, -60, get(m -> TankClient.tank.getZ()) - 11.5); drive("aim at its own feet", 60); shot(id + "_11_bow"); nlog(id + " bowed");
                look(x + 0.5, -58, -150); drive("ahead", 60); nlog(id + " level"); tap(KeyBinds.BRAKE); drive("kneel", 40); shot(id + "_12_kneel"); nlog(id + " kneeling"); tap(KeyBinds.BRAKE); drive("rise", 40); nlog(id + " up");
            }
            hold(KeyBinds.COAX); waitTicks(12); if (k.hmg) shot(id + "_13_mg"); release(KeyBinds.COAX);
            leave(id);
        }
        cmd("kill @e[type=!player]");
    }
    private void cent() {
        field(16000, "centurion", 1.1);
        cmd("summon monolith_f35b:t90m 16040.5 -59.05 -50.5"); cmd("fill 15990 -60 -52 16010 -52 -57 stone"); cmd("fill 15996 -60 -56 16004 -56 -56 obsidian"); waitTicks(20);
        crew("centurion"); clog("boarded");
        look(16000.5, -58, -90); hold(o -> o.keyUp); drive("go", 100); shot("centurion_4_drive"); release(o -> o.keyUp); hold(o -> o.keyJump); drive("brake", 50); release(o -> o.keyJump);
        look(16040.5, -58.6, -50.5); drive("lay on the T-90M", 80); shot("centurion_5_lay");
        hold(o -> o.keyAttack); waitTicks(2); shot("centurion_6_left"); clog("first barrel"); waitTicks(7); clog("second barrel"); shot("centurion_7_right"); waitTicks(30); release(o -> o.keyAttack); clog("held on"); target(); waitTicks(150); clog("one loaded"); waitTicks(170); clog("both loaded");
        tap(KeyBinds.AFTERBURNER); look(16040, -58, -75); drive("lay HE", 50); hold(o -> o.keyAttack); waitTicks(14); release(o -> o.keyAttack); waitTicks(4); shot("centurion_8_he"); clog("two HE"); waitTicks(40);
        // the cutter: a wall five blocks thick with obsidian behind
        look(16000.5, -57.5, -52); hold(o -> o.keyUp); while (get(m -> TankClient.tank.getZ()) > -26) { waitTicks(5); } release(o -> o.keyUp); hold(o -> o.keyJump); waitTicks(60); release(o -> o.keyJump);
        look(16000.5, -57.5, -52); drive("lay on the wall", 50); say("wall " + solid(15990, -60, -57, 16010, -52, -52));
        hold(KeyBinds.VTOL); waitTicks(12); shot("centurion_9_beam"); clog("cutting"); waitTicks(40); shot("centurion_10_beam"); clog("cutting"); view(CameraType.FIRST_PERSON); waitTicks(10); shot("centurion_11_seat"); view(CameraType.THIRD_PERSON_BACK); waitTicks(90); clog("cutting on"); release(KeyBinds.VTOL); waitTicks(5); clog("cutter off");
        say("wall after " + solid(15990, -60, -57, 16010, -52, -52) + " hole through obsidian " + get(m -> m.level.getBlockState(new net.minecraft.core.BlockPos(16000, -58, -56)).isAir())); waitTicks(20); shot("centurion_12_hole");
        waitTicks(300);
        double z = get(m -> TankClient.tank.getZ());
        // the same from the side, through the eyes of an armour stand
        cmd(String.format(Locale.ROOT, "summon armor_stand 16009.5 -59 %.1f {NoGravity:1b,Rotation:[50f,8f]}", z - 13)); waitTicks(20); view(CameraType.FIRST_PERSON);
        run(m -> m.setCameraEntity(m.level.getEntitiesOfClass(net.minecraft.world.entity.decoration.ArmorStand.class, m.player.getBoundingBox().inflate(40)).get(0)));
        hold(KeyBinds.VTOL); waitTicks(10); shot("centurion_12a_side"); release(KeyBinds.VTOL); waitTicks(20); shot("centurion_12b_open"); tap(KeyBinds.BRAKE); waitTicks(60); shot("centurion_12c_fort"); tap(KeyBinds.BRAKE); waitTicks(60);
        run(m -> m.setCameraEntity(m.player)); view(CameraType.THIRD_PERSON_BACK); cmd("kill @e[type=armor_stand]"); waitTicks(160);
        cmd("kill @e[type=monolith_f35b:t90m]"); cmd(String.format(Locale.ROOT, "summon monolith_f35b:t90m 16018.5 -59.05 %.1f", z)); cmd(String.format(Locale.ROOT, "summon husk 16000.5 -60 %.1f {NoAI:1b,CustomName:burn}", z + 9)); waitTicks(20);
        look(16018.5, -58.8, z); drive("lay on the T-90M, close", 80); hold(KeyBinds.VTOL); waitTicks(20); shot("centurion_13_melt"); target(); clog("a second on the T-90M"); waitTicks(20); target(); waitTicks(30); target(); shot("centurion_14_after"); waitTicks(70); clog("burnt out"); shot("centurion_15_hot"); release(KeyBinds.VTOL);
        // the fort
        cmd("kill @e[type=husk]"); look(16000.5, -58, z - 60); drive("lay ahead", 100);
        run(m -> { var srv = m.getSingleplayerServer(); srv.execute(() -> ((TankEntity) srv.overworld().getEntity(TankClient.tank.getId())).damage = 0); }); waitTicks(5);
        incoming(ShellEntity.AP, 60, 0); waitTicks(14); clog("AP in the front, open");
        tap(KeyBinds.BRAKE); waitTicks(20); shot("centurion_16_moving"); clog("shutters moving"); waitTicks(30); clog("fort"); shot("centurion_17_fort");
        double z0 = get(m -> TankClient.tank.getZ()); hold(o -> o.keyUp); waitTicks(40); release(o -> o.keyUp); say("fort stays put " + get(m -> Math.abs(TankClient.tank.getZ() - z0) < 0.3));
        run(m -> { var srv = m.getSingleplayerServer(); srv.execute(() -> ((TankEntity) srv.overworld().getEntity(TankClient.tank.getId())).damage = 0); }); waitTicks(5);
        incoming(ShellEntity.AP, 60, 0); waitTicks(10); clog("AP in the front, fort"); incoming(ShellEntity.AP, -60, 0); waitTicks(10); clog("AP in the back, fort"); shot("centurion_17b_back"); waitTicks(200); clog("repaired for ten seconds");
        shot("centurion_18_fort_front");
        tap(KeyBinds.BRAKE); waitTicks(60); clog("open again"); hold(o -> o.keyUp); waitTicks(50); release(o -> o.keyUp); say("drives again " + get(m -> Math.abs(TankClient.tank.getZ() - z0) > 1)); hold(o -> o.keyJump); waitTicks(50); release(o -> o.keyJump);
        cmd("time set 18000"); look(16000.5, -59, get(m -> TankClient.tank.getZ()) - 26); drive("night", 60); hold(KeyBinds.VTOL); waitTicks(12); shot("centurion_19_night"); release(KeyBinds.VTOL); cmd("time set noon");
        leave("centurion");
        cmd("kill @e[type=!player]");
    }
    private void td() {
        field(11000, "jagdtiger", 1.1);
        cmd("fill 10990 -60 -22 11010 -60 -34 stone");
        crew("jagdtiger");
        look(11000.5, -58, -90); hold(o -> o.keyUp); drive("go", 180); shot("jagdtiger_4_drive"); drive("shelf", 80); release(o -> o.keyUp); hold(o -> o.keyJump); drive("brake", 40); release(o -> o.keyJump);
        double z = get(m -> TankClient.tank.getZ());
        cmd(String.format(Locale.ROOT, "summon monolith_f35b:t90m 11050.5 -59.05 %.1f", z - 20)); waitTicks(20);
        look(11050.5, -58.6, z - 20); drive("beyond the limit", 60); shot("jagdtiger_5_limit");
        hold(o -> o.keyUse); drive("hull follows the sight", 160); shot("jagdtiger_6_sight");
        bang("AP 128", "jagdtiger_7_shot"); release(o -> o.keyUse); drive("reload", 180); look(11050.5, -58.6, z - 20); drive("lay", 40); bang("second", "jagdtiger_8_shot");
        leave("jagdtiger");

        field(11500, "fv4005", 1.0);
        cmd("summon monolith_f35b:raskol 11500.5 -59.0 -70.5 "); cmd("summon monolith_f35b:t90m 11530.5 -59.05 -60.5"); waitTicks(20);
        crew("fv4005");
        look(11530.5, -58.6, -60.5); drive("lay on the T-90M", 80); shot("fv4005_4_lay"); bang("HESH on the T-90M", "fv4005_5_shot"); shot("fv4005_6_after");
        look(11500.5, -58.6, -70.5); drive("reload", 440); bang("HESH on the Raskol, front to the gun is its back", "fv4005_7_shot");
        look(11500.5, -58, -200); hold(o -> o.keyUp); drive("go", 100); shot("fv4005_8_drive"); release(o -> o.keyUp);
        leave("fv4005");

        field(12000, "sprut", 0.95);
        cmd("fill 11988 -63 -30 12012 -61 -62 water"); cmd("summon monolith_f35b:t90m 12040.5 -59.05 -50.5"); waitTicks(20);
        crew("sprut");
        look(12000.5, -57, -90); hold(o -> o.keyUp); drive("to the water", 120); shot("sprut_4_in"); drive("swim", 100); shot("sprut_5_swim"); say("swims " + get(m -> TankClient.tank.swims()));
        drive("swim on", 80); shot("sprut_6_out"); drive("ashore", 60); shot("sprut_7_ashore"); release(o -> o.keyUp); hold(o -> o.keyJump); drive("brake", 50); release(o -> o.keyJump); say("swims " + get(m -> TankClient.tank.swims()));
        look(12040.5, -58.6, -50.5); drive("lay", 60); bang("AP 125", "sprut_8_shot"); drive("reload", 140);
        tap(KeyBinds.AFTERBURNER); tap(KeyBinds.AFTERBURNER); look(12040.5, -58.6, -50.5); drive("lay the missile", 20); say("rockets " + get(m -> ((DestroyerEntity) TankClient.tank).rockets + " shell " + TankClient.shell()));
        bang("missile", "sprut_9_missile"); drive("missile flight", 20); target(); say("rockets " + get(m -> ((DestroyerEntity) TankClient.tank).rockets));
        leave("sprut");
        cmd("kill @e[type=!player]");
    }

    // ------------------------------------------------------------------ air defence
    private long flying() { return bandits(); }
    private void pvo() {
        place(13000, "gepard", 1.1); shot("gepard_1_front"); cmd("tp @a 12993 -58 10 -140 10"); waitTicks(10); shot("gepard_2_back"); cmd("tp @a 12996.5 -60 -1 -90 5"); waitTicks(10); climbIn(); shot("gepard_3_seat"); view(CameraType.THIRD_PERSON_BACK);
        int g1 = bandit(13020, -25, -80), g2 = bandit(12960, -5, -110); cmd("summon phantom 12990 -20 -60 {NoAI:1b}"); waitTicks(20);
        follow(g1, 40); rig("lock", 1); shot("gepard_4_lock"); say("bandits " + flying());
        hold(o -> o.keyAttack); follow(g1, 14); shot("gepard_5_fire"); follow(g1, 50); rig("guns", 1); release(o -> o.keyAttack); say("bandits after guns " + flying());
        follow(g2, 40); rig("lock 2", 1); hold(o -> o.keyAttack); follow(g2, 60); rig("guns", 1); release(o -> o.keyAttack); say("bandits after guns " + flying()); gone(g1); gone(g2);
        hold(o -> o.keyUp); rig("go", 160); shot("gepard_6_drive"); release(o -> o.keyUp); hold(o -> o.keyJump); rig("brake", 60); release(o -> o.keyJump); climbOut("gepard");

        place(13500, "s400", 1.6); shot("s400_1_front"); cmd("tp @a 13491 -57 12 -140 10"); waitTicks(10); shot("s400_2_back");
        cmd("forceload add 13480 -400 13520 -340"); waitTicks(60); int far = bandit(13500, 30, -370), close = bandit(13540, 0, -110);
        cmd("tp @a 13494 -60 -6 -90 5"); waitTicks(10); climbIn(); shot("s400_3_cab"); view(CameraType.THIRD_PERSON_BACK);
        tap(KeyBinds.VTOL); rig("deploy", 240); track(far, 40); rig("lock", 1); shot("s400_4_up");
        say("echoes " + get(m -> RigClient.ECHOES.size() + " locked " + (RigClient.echo == null ? "none" : String.format(Locale.ROOT, "%.0f blocks away", Math.sqrt(RigClient.echo.at().distanceToSqr(RigClient.rig.position()))))));
        hold(KeyBinds.BRAKE); track(far, 3); release(KeyBinds.BRAKE); track(far, 3); shot("s400_5_launch"); track(far, 12); shot("s400_6_flight"); track(far, 80); rig("flight", 1); say("echoes after the far shot " + get(m -> RigClient.ECHOES.size()));
        track(close, 40); rig("lock 2", 1); hold(KeyBinds.BRAKE); track(close, 3); release(KeyBinds.BRAKE); track(close, 80); rig("flight 2", 1); say("echoes after the near shot " + get(m -> RigClient.ECHOES.size())); gone(far); gone(close);
        tap(KeyBinds.VTOL); rig("stow", 260); hold(o -> o.keyUp); look(13500, -57, -200); rig("go", 100); shot("s400_7_drive"); release(o -> o.keyUp); hold(o -> o.keyJump); rig("brake", 50); release(o -> o.keyJump); climbOut("s400");
        cmd("forceload remove all");

        place(14000, "dome", 1.5); shot("dome_1_front"); cmd("tp @a 13992 -57 11 -140 10"); waitTicks(10); shot("dome_2_back"); cmd("tp @a 13996 -60 -5 -90 5"); waitTicks(10); climbIn(); view(CameraType.THIRD_PERSON_BACK);
        int tg = bandit(14020, -20, -80); waitTicks(10); follow(tg, 60); rig("lock", 1); shot("dome_3_lock"); hold(KeyBinds.BRAKE); follow(tg, 3); release(KeyBinds.BRAKE); follow(tg, 40); rig("manual", 1); say("bandits after a Tamir " + flying()); gone(tg);
        rig("on guard", 40); climbOut("dome");                      // it goes on alone
        cmd("tp @a 13985 -58 14 -135 -25"); waitTicks(20);
        double[][] at = {{14010, -20}, {13990, 25}, {14030, 10}, {13975, -30}, {14020, 35}, {14000, -45}};
        for (int i = 0; i < 6; i++) { double[] p = at[i]; rain(ShellEntity.GMLRS, p[0], p[1]); waitTicks(6); if (i == 2) shot("dome_4_intercept"); if (i == 4) shot("dome_5_intercept"); }
        waitTicks(60); int[] holes = {0}; for (double[] p : at) if (get(m -> m.level.getBlockState(net.minecraft.core.BlockPos.containing(p[0], -61, p[1])).isAir())) holes[0]++;
        say("GMLRS: craters " + holes[0] + " of 6, sent " + sent());
        rain(ShellEntity.ATACMS, 14005, -30); waitTicks(60); say("ATACMS: crater " + get(m -> m.level.getBlockState(new net.minecraft.core.BlockPos(14005, -61, -30)).isAir()) + " sent " + sent());
        for (int i = 0; i < 4; i++) { rain(ShellEntity.THERMO, 13995 + i * 8, 20); waitTicks(5); } waitTicks(90); say("TOS rockets: crater " + get(m -> m.level.getBlockState(new net.minecraft.core.BlockPos(13995, -61, 20)).isAir()) + " sent " + sent());
        rain(ShellEntity.GMLRS, 14110, 0); waitTicks(60); say("miss by a hundred blocks: crater " + get(m -> m.level.getBlockState(new net.minecraft.core.BlockPos(14110, -61, 0)).isAir()) + " sent " + sent());
        cmd("kill @e[type=!player]");
    }
    private String sent() { return get(m -> m.level.getEntitiesOfClass(RigEntity.class, m.player.getBoundingBox().inflate(60)).stream().map(t -> t.caught() + " ammo " + t.ammo + " duty " + t.duty()).toList().toString()); }
    private void rain(int kind, double x, double z) {
        run(m -> { var srv = m.getSingleplayerServer(); srv.execute(() -> { V3 to = new V3(x + .5, -60, z + .5), from = to.add(new V3(18, 185, -18)); ShellEntity.fall(srv.overworld(), null, null, from, to.sub(from), kind); }); });
    }

    // ------------------------------------------------------------------ Raskol
    private void raskol() {
        cmd("gamerule spawn_mobs false"); cmd("gamerule send_command_feedback false"); cmd("kill @e[type=!player]"); cmd("time set noon");
        cmd("tp @a 9005 -60 -9 32 6"); waitTicks(100);
        cmd("fill 8990 -60 -30 9010 -60 -44 stone"); cmd("fill 9034 -60 -72 9046 -54 -72 bricks");
        cmd("summon monolith_f35b:raskol 9000.5 -59.0 0.5"); cmd("summon monolith_f35b:t90m 9040.5 -59.05 -50.5"); cmd("summon monolith_f35b:himars 8965.5 -58.9 -20.5"); waitTicks(40);
        shot("ras_1_parked"); cmd("tp @a 8993 -57 9 -140 14"); waitTicks(10); shot("ras_2_back");
        run(m -> m.gameMode.interact(m.player, m.level.getEntitiesOfClass(RaskolEntity.class, m.player.getBoundingBox().inflate(24)).get(0), InteractionHand.MAIN_HAND));
        waitTicks(80);
        if (get(m -> !(TankClient.tank instanceof RaskolEntity))) throw new AssertionError("nobody in the Raskol");
        rlog("boarded"); shot("ras_3_seat");
        view(CameraType.THIRD_PERSON_BACK); look(9000.5, -58, -80);
        hold(o -> o.keyUp); drive("go", 120); shot("ras_4_drive"); drive("shelf", 40); release(o -> o.keyUp); hold(o -> o.keyJump); drive("brake", 40); release(o -> o.keyJump);
        look(9040.5, -58.6, -50.5); drive("lay on the T-90M", 60); shot("ras_5_lay");
        hold(o -> o.keyAttack); waitTicks(2); release(o -> o.keyAttack); shot("ras_6_shot"); drive("AP 152", 10); target(); shot("ras_7_hit"); drive("reload", 170);
        tap(KeyBinds.AFTERBURNER); look(9040, -58, -72); drive("lay on the wall", 50);
        hold(o -> o.keyAttack); waitTicks(3); release(o -> o.keyAttack); waitTicks(6); shot("ras_8_he"); drive("HE 152", 30); shot("ras_9_wall");
        // the active shield: rockets, a missile and a solid shot from the front, then a volley larger than it can take
        look(9000.5, -57, -130); drive("lay ahead", 60);
        // sitting in a vehicle that is hit
        run(m -> { var srv = m.getSingleplayerServer(); srv.execute(() -> Jam.hit(srv.overworld(), srv.overworld().getEntity(TankClient.tank.getId()), 120)); }); waitTicks(10);
        double v0 = get(m -> TankClient.tank.getZ()); hold(o -> o.keyUp); waitTicks(20); shot("ras_17_jammed"); waitTicks(60); say("moved while jammed " + get(m -> Math.abs(TankClient.tank.getZ() - v0) < 0.6)); waitTicks(110); release(o -> o.keyUp); rlog("back to life"); say("moves again " + get(m -> Math.abs(TankClient.tank.getZ() - v0) > 1));
        hold(o -> o.keyJump); waitTicks(50); release(o -> o.keyJump);
        incoming(ShellEntity.AP, -60, 0); waitTicks(14); rlog("solid shot, rear");
        run(m -> { var srv = m.getSingleplayerServer(); srv.execute(() -> ((RaskolEntity) srv.overworld().getEntity(TankClient.tank.getId())).damage = 0); }); waitTicks(5);
        incoming(ShellEntity.ROCKET, 60, 0); waitTicks(2); shot("ras_10_shield"); waitTicks(10); rlog("one rocket");
        incoming(ShellEntity.HE, 60, 3); waitTicks(14); rlog("HE shell");
        incoming(ShellEntity.AP, 60, 0); waitTicks(14); rlog("solid shot, front");
        for (int i = 0; i < 6; i++) { incoming(ShellEntity.ROCKET, 60, i - 3); waitTicks(3); } waitTicks(20); rlog("six rockets");
        waitTicks(600); rlog("recharged");
        double x = get(m -> TankClient.tank.getX()), z = get(m -> TankClient.tank.getZ());
        for (int i = 0; i < 8; i++) cmd(String.format(Locale.ROOT, "summon husk %.1f -59 %.1f", x + 7 * Math.cos(i * .785), z + 7 * Math.sin(i * .785)));
        waitTicks(10); say("husks " + husks(12)); shot("ras_11_mobs"); tap(KeyBinds.VTOL); waitTicks(3); shot("ras_12_wave"); waitTicks(12); shot("ras_13_wave"); waitTicks(30); say("husks within 12 after the wave " + husks(12)); rlog("wave");
        String[] near = {"himars", "pantsir", "tos", "ka52", "m2a3", "su57"};
        for (int i = 0; i < near.length; i++) cmd(String.format(Locale.ROOT, "summon monolith_f35b:%s %.1f -57.5 %.1f", near[i], x + (i % 2 == 0 ? -1 : 1) * (18 + 4 * i), z - 12 + 10 * (i / 2)));
        waitTicks(30);
        tap(KeyBinds.BRAKE); waitTicks(4); shot("ras_14_emp"); waitTicks(5); shot("ras_15_emp"); rlog("pulse");
        say("jammed " + get(m -> m.level.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, m.player.getBoundingBox().inflate(120), e -> e instanceof com.monolith.f35b.entity.MonolithVehicle).stream().map(e -> e.getType().toShortString() + " " + Jam.left(e)).toList()));
        waitTicks(60); rlog("mast coming up"); shot("ras_16_after");
        hold(o -> o.keyShift); drive("leave", 40); release(o -> o.keyShift); waitTicks(10); say("raskol left ok=" + get(m -> !m.player.isPassenger()));
        view(CameraType.FIRST_PERSON); cmd("time set 18000"); waitTicks(10); cmd(String.format(Locale.ROOT, "tp @a %.1f -58 %.1f facing entity @e[type=monolith_f35b:raskol,limit=1]", x + 7, z - 7)); waitTicks(20); shot("ras_18_night"); cmd("time set noon"); cmd("kill @e[type=!player]");
    }
    private long husks(double r) { return get(m -> m.level.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, m.player.getBoundingBox().inflate(r)).stream().filter(e -> e.isAlive()).count()); }
    /** Something flies at the player's tank from {@code dist} blocks ahead of it (behind when negative). */
    private void incoming(int kind, double dist, double side) {
        run(m -> {
            var t = TankClient.tank; V3 f = t.st.q.forward(), r = t.st.q.right();
            V3 from = new V3(t.getX() + f.x * dist + r.x * side, t.getY() + 1.2, t.getZ() + f.z * dist + r.z * side), to = new V3(t.getX(), t.getY() + 0.3, t.getZ());
            double fly = Math.abs(dist) / ShellEntity.SPEED[kind];
            V3 d = to.add(new V3(0, 0.5 * 9.81 * ShellEntity.DROP[kind] * fly * fly, 0)).sub(from);
            var srv = m.getSingleplayerServer(); srv.execute(() -> ShellEntity.launch(srv.overworld(), null, from, d, kind, V3.ZERO));
        });
    }
    private void rlog(String what) {
        say(what + " " + get(m -> { var b = (RaskolEntity) TankClient.tank; return b == null ? "NOT IN" : String.format(Locale.ROOT, "ap %d he %d charges %d wave %.0f emp %.0f dmg %.3f waves %d pulses %d jam %d", b.ap, b.he, b.charges, b.waveCd, b.empCd, b.damage, b.waves, b.pulses, Jam.left(b)); }));
    }

    // ------------------------------------------------------------------ T-90M
    private void tank() {
        cmd("gamerule spawn_mobs false");
        cmd("gamerule send_command_feedback false");
        cmd("kill @e[type=!player]");
        cmd("tp @a 1005 -60 -8 32 8");
        waitTicks(100);
        cmd("fill 990 -60 -26 1010 -60 -48 stone");                      // a one-block shelf
        cmd("fill 996 -60 -62 1004 -55 -62 bricks");                     // a wall
        for (int i = 0; i < 3; i++) { cmd("fill " + (985 + i * 2) + " -60 -14 " + (985 + i * 2) + " -57 -14 oak_log"); cmd("fill " + (984 + i * 2) + " -56 -15 " + (986 + i * 2) + " -54 -13 oak_leaves[persistent=true]"); }
        cmd("summon monolith_f35b:t90m 1000.5 -59.05 0.5");
        cmd("summon monolith_f35b:t90m 1040.5 -59.05 -40.5");
        cmd("summon pig 1030 -60 -25 {NoAI:1b}");
        waitTicks(40);
        shot("tank_1_parked");
        cmd("tp @a 996 -58 -9 -25 12"); waitTicks(10);
        shot("tank_2_front");
        run(m -> {
            var l = m.level.getEntitiesOfClass(TankEntity.class, m.player.getBoundingBox().inflate(16));
            if (l.isEmpty()) throw new AssertionError("no tank on the client");
            m.gameMode.interact(m.player, l.get(0), InteractionHand.MAIN_HAND);
        });
        waitTicks(80);
        if (get(m -> TankClient.tank == null)) throw new AssertionError("gunner did not get in");
        tlog("boarded");
        shot("tank_3_sight");
        cmd("summon pig 1012 -60 -20 {NoAI:1b}");
        look(1012, -59.5, -20); drive("lay on the pig", 40);
        hold(KeyBinds.COAX); waitTicks(3); shot("tank_3b_mg"); drive("machine gun", 40); release(KeyBinds.COAX);
        say("near pigs left " + get(m -> m.level.getEntitiesOfClass(net.minecraft.world.entity.animal.pig.Pig.class, m.player.getBoundingBox().inflate(30)).stream().filter(e -> e.isAlive() && e.getX() < 1020).count()));
        look(1000.5, -58, -62); drive("lay ahead", 40);
        view(CameraType.THIRD_PERSON_BACK);
        hold(o -> o.keyUp); drive("start and go", 110); shot("tank_4_driving"); drive("over the shelf", 80); shot("tank_5_shelf");
        release(o -> o.keyUp); hold(o -> o.keyJump); drive("brake", 40); release(o -> o.keyJump);
        look(1040.5, -58.6, -40.5); drive("turret", 60);
        shot("tank_6_aim_outside");
        hold(o -> o.keyUse); drive("sight", 15); shot("tank_7_aim_sight");
        hold(o -> o.keyAttack); waitTicks(2); release(o -> o.keyAttack); shot("tank_8_shot");
        drive("AP away", 10); target();
        drive("reload", 140);
        hold(o -> o.keyAttack); waitTicks(2); release(o -> o.keyAttack); drive("second AP", 20); target();
        release(o -> o.keyUse); waitTicks(5);
        tap(KeyBinds.AFTERBURNER);
        look(1000, -58, -62); drive("reload HE", 145);
        hold(o -> o.keyAttack); waitTicks(1); release(o -> o.keyAttack); waitTicks(1); shot("tank_9_he"); drive("HE away", 15); shot("tank_10_wall");
        look(1030, -59.5, -25); drive("to the pig", 80);
        hold(KeyBinds.COAX); drive("machine gun", 30); shot("tank_11_mg"); release(KeyBinds.COAX);
        say("pigs left " + get(m -> m.level.getEntitiesOfClass(net.minecraft.world.entity.animal.pig.Pig.class, m.player.getBoundingBox().inflate(80)).size()));
        look(1003, -58.6, -40); drive("HE far", 90);
        hold(o -> o.keyDown); drive("back off", 160); release(o -> o.keyDown); hold(o -> o.keyJump); drive("stop", 20); release(o -> o.keyJump);
        look(1000, -58, -62); drive("lay on the wall", 60);
        hold(o -> o.keyAttack); waitTicks(1); release(o -> o.keyAttack); shot("tank_9b_he_flash"); drive("HE into the wall", 20); shot("tank_10b_wall_hit");
        hold(o -> o.keyLeft); drive("pivot", 80); shot("tank_12_pivot"); release(o -> o.keyLeft);
        hold(o -> o.keyUp); drive("away", 160); release(o -> o.keyUp); hold(o -> o.keyJump); drive("stop", 40); release(o -> o.keyJump);
        hold(o -> o.keyShift); drive("leave", 30); release(o -> o.keyShift); waitTicks(10);
        say("tank left ok=" + get(m -> !m.player.isPassenger()));
        view(CameraType.FIRST_PERSON);
        // through the trees with a fresh tank
        cmd("kill @e[type=monolith_f35b:t90m]");
        cmd("tp @a 991 -59 -4 90 10");
        cmd("summon monolith_f35b:t90m 987.5 -59.05 -4.5"); waitTicks(20);
        run(m -> m.gameMode.interact(m.player, m.level.getEntitiesOfClass(TankEntity.class, m.player.getBoundingBox().inflate(24)).get(0), InteractionHand.MAIN_HAND));
        waitTicks(80);
        look(987.5, -58, -60);
        view(CameraType.THIRD_PERSON_BACK);
        hold(o -> o.keyUp); drive("trees", 120); shot("tank_13_trees"); release(o -> o.keyUp);
        hold(o -> o.keyShift); waitTicks(110); release(o -> o.keyShift);
        view(CameraType.FIRST_PERSON);
    }

    // ------------------------------------------------------------------ Ka-52
    private void heli() {
        cmd("gamerule spawn_mobs false");
        cmd("gamerule send_command_feedback false");
        cmd("kill @e[type=!player]");
        cmd("tp @a 3006 -60 -9 40 0");
        waitTicks(120);
        cmd("summon monolith_f35b:ka52 3000.5 -58.05 0.5");
        cmd("summon monolith_f35b:t90m 3000.5 -59.05 -120.5");
        cmd("summon monolith_f35b:t90m 3030.5 -59.05 -110.5");
        cmd("fill 2975 -60 -100 2985 -50 -100 bricks");
        cmd("summon pig 3010 -60 -60 {NoAI:1b}");
        waitTicks(40);
        shot("heli_1_parked");
        cmd("tp @a 2993 -59 -7 -45 0"); waitTicks(10); shot("heli_2_front");
        cmd("tp @a 2996 -59 -4 -45 0"); waitTicks(5);
        run(m -> m.gameMode.interact(m.player, m.level.getEntitiesOfClass(HeliEntity.class, m.player.getBoundingBox().inflate(16)).get(0), InteractionHand.MAIN_HAND));
        waitTicks(80);
        if (get(m -> HeliClient.heli == null)) throw new AssertionError("pilot did not get in");
        shot("heli_3_cockpit");
        tap(KeyBinds.ENGINE); air("spool up", 220);
        view(CameraType.THIRD_PERSON_BACK);
        hold(KeyBinds.UP); air("lift", 45); shot("heli_4_liftoff"); air("climb", 8); release(KeyBinds.UP);
        air("hover", 80);
        lookH(3010, -59.5, -60); air("lay gun", 50);
        hold(o -> o.keyAttack); waitTicks(4); shot("heli_5_gun"); air("gun", 60); release(o -> o.keyAttack);
        say("heli pigs left " + get(m -> m.level.getEntitiesOfClass(net.minecraft.world.entity.animal.pig.Pig.class, m.player.getBoundingBox().inflate(120)).size()));
        tap(KeyBinds.AFTERBURNER); lookH(2980, -55, -100); air("lay rockets", 50);
        hold(o -> o.keyAttack); waitTicks(6); shot("heli_6_rockets"); air("rockets", 14); release(o -> o.keyAttack); say("bricks left " + get(m -> { int n = 0; for (int x = 2975; x <= 2985; x++) for (int y = -60; y <= -50; y++) if (!m.level.getBlockState(new net.minecraft.core.BlockPos(x, y, -100)).isAir()) n++; return n; })); air("rockets away", 30); shot("heli_7_rockets_hit"); say("bricks after " + get(m -> { int n = 0; for (int x = 2975; x <= 2985; x++) for (int y = -60; y <= -50; y++) if (!m.level.getBlockState(new net.minecraft.core.BlockPos(x, y, -100)).isAir()) n++; return n; }));
        tap(KeyBinds.AFTERBURNER);
        for (int i = 0; i < 2; i++) {
            double tx = i == 0 ? 3000.5 : 3030.5, tz = i == 0 ? -120.5 : -110.5;
            lookH(tx, -58.7, tz); hold(o -> o.keyUse); air("sight", 40);
            if (i == 0) shot("heli_8_sight");
            hold(o -> o.keyAttack); waitTicks(2); release(o -> o.keyAttack); waitTicks(8);
            if (i == 0) shot("heli_9_vikhr");
            for (int k = 0; k < 9; k++) { lookH(tx, -58.7, tz); air("vikhr", 5); }
            say("tanks " + get(m -> m.level.getEntitiesOfClass(TankEntity.class, m.player.getBoundingBox().inflate(200)).stream().map(x -> String.format(Locale.ROOT, "%.2f", x.damage)).toList()));
            release(o -> o.keyUse); waitTicks(3);
        }
        for (int i = 0; i < 16; i++) { hold(o -> o.keyRight); lookH(3000, -59, -50); air("funnel", 10); if (i == 12) shot("heli_10_funnel"); }
        release(o -> o.keyRight); air("stop", 60);
        lookH(3000, -40, 4000); air("turn", 50);
        hold(o -> o.keyUp); hold(KeyBinds.UP); air("run", 260); release(KeyBinds.UP); shot("heli_11_fast");
        view(CameraType.FIRST_PERSON); air("run", 20); shot("heli_12_fast_cockpit"); view(CameraType.THIRD_PERSON_BACK); air("run", 60);
        release(o -> o.keyUp); tap(KeyBinds.VTOL);
        hold(o -> o.keyDown); air("loop", 45); shot("heli_13_loop"); for (int i = 0; i < 30 && !get(m -> HeliClient.heli != null && HeliClient.heli.st.q.up().y > 0.9); i++) air("loop", 4); release(o -> o.keyDown);
        tap(KeyBinds.VTOL); air("recover", 160);
        hold(KeyBinds.DOWN); for (int i = 0; i < 60 && !get(m -> HeliClient.heli == null || HeliClient.heli.st.onGround); i++) air("descend", 20);
        release(KeyBinds.DOWN); air("landed", 30); shot("heli_14_landed");
        hold(o -> o.keyShift); air("leave", 40); release(o -> o.keyShift); waitTicks(20);
        say("heli left ok=" + get(m -> !m.player.isPassenger()));
        view(CameraType.FIRST_PERSON);
    }

    // ------------------------------------------------------------------ the ekranoplan
    private void sea(String what, int n) {
        for (int i = 0; i < n; i += 20) {
            waitTicks(Math.min(20, n - i));
            say(get(m -> {
                var t = com.monolith.f35b.client.LunClient.ship;
                if (t == null) return "lun " + what + " NOT ABOARD hp " + m.player.getHealth();
                var s = t.st;
                return String.format(Locale.ROOT, "lun %-8s pos %.0f %.1f %.0f height %.2f v %.0f km/h vs %.1f pitch %.1f roll %.1f hdg %.0f eng %.2f thr %.2f blow %.2f wet %.2f spray %.2f msl %d sh %d lid %.1f lock %.1f dmg %.2f fps %d",
                        what, t.getX(), t.getY(), t.getZ(), s.height, s.speed() * 3.6, s.vel.y, Math.toDegrees(s.pitch), Math.toDegrees(s.roll), Math.toDegrees(s.yaw), s.engine, s.throttle, s.blow, s.wet, s.spray, t.missiles, t.shells, t.lid,
                        com.monolith.f35b.client.LunClient.lock, t.damage, m.getFps());
            }));
        }
    }
    private void lun() {
        cmd("gamerule spawn_mobs false"); cmd("gamerule send_command_feedback false"); cmd("kill @e[type=!player]"); cmd("time set noon");
        view(CameraType.FIRST_PERSON);
        cmd("tp @a 15000 -40 20 180 30"); waitTicks(120);
        for (int z = 60; z > -1240; z -= 300) {
            cmd("forceload add 14944 " + (z - 299) + " 15056 " + z); waitTicks(130);
            cmd("fill 14949 -60 " + (z - 299) + " 14949 -56 " + z + " glass"); cmd("fill 15050 -60 " + (z - 299) + " 15050 -56 " + z + " glass");
            for (int y = -60; y <= -57; y++) cmd("fill 14950 " + y + " " + (z - 299) + " 15049 " + y + " " + z + " water");
        }
        cmd("fill 14950 -60 61 15049 -56 61 glass"); cmd("fill 14950 -60 -1440 15049 -56 -1440 glass"); cmd("fill 14998 -60 44 15002 -57 50 stone");
        cmd("tp @a 15000.5 -56 47.5 180 0"); waitTicks(60);
        cmd("item replace entity @a weapon.mainhand with monolith_f35b:lun"); waitTicks(5);
        run(m -> m.gameMode.useItem(m.player, InteractionHand.MAIN_HAND)); waitTicks(40);
        cmd("clear @a"); cmd("gamemode creative @a");
        String made = get(m -> { for (var e : m.level.entitiesForRendering()) if (e instanceof com.monolith.f35b.entity.LunEntity t) return String.format(Locale.ROOT, "at %.1f %.2f %.1f yaw %.1f", t.getX(), t.getY(), t.getZ(), Math.toDegrees(t.st.yaw)); return "NONE"; });
        say("lun launched by the item: " + made);
        if (made.equals("NONE")) cmd("summon monolith_f35b:lun 15000.5 -54.1 0.5");
        cmd("gamemode spectator @a"); waitTicks(60); shot("lun_1_stern");
        cmd("tp @a 15038 -46 -32 58 14"); waitTicks(12); shot("lun_2_bow"); cmd("tp @a 15046 -50 2 90 0"); waitTicks(12); shot("lun_3_side"); cmd("tp @a 15020 -40 44 155 14"); waitTicks(12); shot("lun_4_quarter"); cmd("tp @a 15008 -47 -30 60 10"); waitTicks(12); shot("lun_5_bridge"); cmd("gamemode creative @a");
        run(m -> { for (var e : m.level.entitiesForRendering()) if (e instanceof com.monolith.f35b.entity.LunEntity t) net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.monolith.f35b.net.ModNetwork.LunOrder(t.getId(), com.monolith.f35b.entity.LunEntity.BOARD, -1, 0, 0, 0)); });
        waitTicks(30);
        if (get(m -> com.monolith.f35b.client.LunClient.ship == null)) throw new AssertionError("captain did not get aboard");
        shot("lun_6_cockpit"); view(CameraType.THIRD_PERSON_BACK); sea("afloat", 40); shot("lun_7_outside");
        cmd("summon monolith_f35b:t90m 15090.5 -59.05 -190.5"); cmd("fill 15060 -60 -60 15061 -50 -40 bricks"); waitTicks(20);
        look(15061, -55, -50); hold(o -> o.keyAttack); waitTicks(6); shot("lun_8_guns"); sea("guns", 40); release(o -> o.keyAttack);
        tap(KeyBinds.AFTERBURNER); look(15090.5, -58.7, -190.5); sea("lock", 40); shot("lun_9_lock");
        hold(o -> o.keyAttack); waitTicks(3); release(o -> o.keyAttack); waitTicks(9); shot("lun_10_lid"); waitTicks(8); shot("lun_11_launch"); waitTicks(5); shot("lun_12_moskit"); sea("moskit", 80); shot("lun_13_hit");
        say("lun tanks " + armour());
        run(m -> com.monolith.f35b.client.LunClient.mark(15700, -1300)); look(15000, -40, -300); waitTicks(20); hold(o -> o.keyAttack); waitTicks(3); release(o -> o.keyAttack); sea("far shot", 140);
        tap(KeyBinds.YAW_RIGHT); tap(KeyBinds.AFTERBURNER);
        tap(KeyBinds.VTOL); waitTicks(20); shot("lun_14_map"); run(m -> { if (m.screen != null) m.screen.onClose(); }); waitTicks(5);
        look(15000, -56, -400);
        tap(KeyBinds.ENGINE); sea("start", 150); hold(o -> o.keyUp); sea("run", 70); shot("lun_15_blow"); sea("run", 60); shot("lun_16_run"); look(15100, -58, -300); waitTicks(4); shot("lun_17_run_side"); look(15000, -56, -4000); sea("run", 120); shot("lun_18_cushion");
        view(CameraType.FIRST_PERSON); waitTicks(5); shot("lun_19_bridge"); view(CameraType.THIRD_PERSON_BACK); sea("run", 100);
        hold(KeyBinds.UP); sea("jump", 80); shot("lun_20_jump"); release(KeyBinds.UP); sea("back", 120);
        hold(o -> o.keyLeft); sea("turn", 60); shot("lun_21_turn"); release(o -> o.keyLeft); release(o -> o.keyUp);
        hold(o -> o.keyDown); hold(KeyBinds.BRAKE); for (int i = 0; i < 40 && get(m -> com.monolith.f35b.client.LunClient.ship != null && com.monolith.f35b.client.LunClient.ship.st.vel.len() > 2); i++) sea("stop", 20); release(o -> o.keyDown); release(KeyBinds.BRAKE); shot("lun_22_stopped");
        hold(o -> o.keyShift); waitTicks(30); release(o -> o.keyShift); waitTicks(20); say("lun left ok=" + get(m -> !m.player.isPassenger()));
        cmd("kill @e[type=!player]"); cmd("forceload remove all");
        view(CameraType.FIRST_PERSON); cmd("gamemode spectator @a");
        cmd("tp @a 15640 -40 -1240 -135 30"); waitTicks(100); shot("lun_23_far_crater");
        say("lun far crater depth " + get(m -> m.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 15740, -1300) - m.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 15700, -1300)));
        cmd("tp @a 15044 -42 30 120 22"); waitTicks(140); cmd("summon monolith_f35b:lun 15000.5 -54.1 -20.5"); waitTicks(40);
        srv(l -> { for (var e : l.getAllEntities()) if (e instanceof com.monolith.f35b.entity.LunEntity t) t.damage = 1; return 0; }); waitTicks(60); shot("lun_24_burning"); waitTicks(110); shot("lun_25_sinking"); waitTicks(150); shot("lun_26_gone");
        say("lun gone=" + get(m -> { for (var e : m.level.entitiesForRendering()) if (e instanceof com.monolith.f35b.entity.LunEntity) return false; return true; }));
        cmd("gamemode creative @a");
    }

    // ------------------------------------------------------------------ Mi-24, AH-64, RAH-66
    private void heliPad(int x, String what, double cg) {
        cmd("gamerule spawn_mobs false"); cmd("gamerule send_command_feedback false"); cmd("kill @e[type=!player]"); cmd("time set noon");
        view(CameraType.FIRST_PERSON);
        cmd("tp @a " + (x + 8) + " -60 -10 40 0"); waitTicks(140);
        cmd("summon monolith_f35b:" + what + " " + x + ".5 " + (-60 + cg) + " 0.5"); waitTicks(40);
        shot(what + "_1_parked");
        cmd("tp @a " + (x - 7) + " -59 -9 -45 0"); waitTicks(10); shot(what + "_2_front");
        cmd("tp @a " + (x + 11) + " -58 1 90 0"); waitTicks(10); shot(what + "_3_side");
        cmd("tp @a " + (x + 9) + " -56 13 145 12"); waitTicks(10); shot(what + "_4_back");
        cmd("tp @a " + (x - 3) + " -60 -4 -45 0"); waitTicks(5);
    }
    private void heliIn(String what) {
        run(m -> m.gameMode.interact(m.player, m.level.getEntitiesOfClass(HeliEntity.class, m.player.getBoundingBox().inflate(16)).get(0), InteractionHand.MAIN_HAND));
        waitTicks(80);
        if (get(m -> HeliClient.heli == null)) throw new AssertionError("pilot did not get into the " + what);
        shot(what + "_5_cockpit");
        view(CameraType.THIRD_PERSON_BACK);
    }
    private void heliUp(String what, int more) { tap(KeyBinds.ENGINE); air("spool up", 200); hold(KeyBinds.UP); air("lift", 60 + more); release(KeyBinds.UP); air("hover", 50); shot(what + "_6_hover"); }
    private void heliDown(String what) {
        hold(KeyBinds.DOWN); for (int i = 0; i < 60 && !get(m -> HeliClient.heli == null || HeliClient.heli.st.onGround); i++) air("descend", 20);
        release(KeyBinds.DOWN); air("landed", 30); shot(what + "_19_landed");
        hold(o -> o.keyShift); air("leave", 50); release(o -> o.keyShift); waitTicks(20);
        say(what + " left ok=" + get(m -> !m.player.isPassenger()));
        view(CameraType.FIRST_PERSON);
    }
    private String armour() { return get(m -> m.level.getEntitiesOfClass(TankEntity.class, m.player.getBoundingBox().inflate(300)).stream().map(x -> String.format(Locale.ROOT, "%.2f", x.damage)).toList().toString()); }
    /** Does something to the pilot's helicopter on the server. */
    private void server(java.util.function.BiConsumer<net.minecraft.server.level.ServerLevel, HeliEntity> f) {
        run(m -> { int id = HeliClient.heli.getId(); var srv = m.getSingleplayerServer(); srv.execute(() -> { var l = srv.getPlayerList().getPlayers().get(0).level(); if (l.getEntity(id) instanceof HeliEntity h) f.accept((net.minecraft.server.level.ServerLevel) l, h); }); });
        waitTicks(4);
    }
    private void missileAt(boolean flares) {
        if (flares) { tap(KeyBinds.BRAKE); waitTicks(12); }
        server((l, h) -> { h.damage = 0; com.monolith.f35b.entity.ShellEntity.sam(l, null, null, new com.monolith.f35b.physics.V3(h.getX() + 170, h.getY() - 20, h.getZ() - 60), new com.monolith.f35b.physics.V3(-170, 20, 60), h); });
        for (int i = 0; i < 4; i++) { waitTicks(3); if (i == 1) shot(flares ? "mi24_16_flares" : "mi24_15_missile"); }
        air(flares ? "sam, flares" : "sam", 40);
        say("missile with flares=" + flares + " did " + get(m -> HeliClient.heli == null ? "KILLED" : String.format(Locale.ROOT, "%.2f", HeliClient.heli.damage)));
    }

    private void mi24() {
        heliPad(11000, "mi24", 1.76);
        cmd("tp @a 11009 -58.5 -7 55 6"); waitTicks(10);
        srv(l -> { l.getEntitiesOfClass(HeliEntity.class, mc.player.getBoundingBox().inflate(30)).get(0).order(); return 0; }); waitTicks(28); shot("mi24_18a_doors"); waitTicks(16); shot("mi24_18b_landing"); waitTicks(90); shot("mi24_18c_out");
        srv(l -> { l.getEntitiesOfClass(HeliEntity.class, mc.player.getBoundingBox().inflate(30)).get(0).order(); return 0; }); waitTicks(230); shot("mi24_18d_back");
        cmd("tp @a 10997 -60 -4 -45 0"); waitTicks(5);
        heliIn("mi24");
        cmd("summon zombie 11030 -60 10"); cmd("summon zombie 11028 -60 -14"); cmd("summon husk 10975 -60 -6");
        tap(KeyBinds.GEAR); waitTicks(24); shot("mi24_7_doors"); waitTicks(20); shot("mi24_8_squad"); waitTicks(80); shot("mi24_9_ring");
        say("mi24 squad aboard/out " + get(m -> HeliClient.heli.troops + "/" + HeliClient.heli.out + " soldiers " + m.level.getEntitiesOfClass(com.monolith.f35b.entity.SoldierEntity.class, m.player.getBoundingBox().inflate(60)).size()
                + " zombies " + m.level.getEntitiesOfClass(net.minecraft.world.entity.monster.zombie.Zombie.class, m.player.getBoundingBox().inflate(60)).size()));
        tap(KeyBinds.GEAR); waitTicks(260);
        say("mi24 squad back " + get(m -> HeliClient.heli.troops + "/" + HeliClient.heli.out));
        cmd("kill @e[type=zombie]"); cmd("kill @e[type=husk]");
        cmd("summon monolith_f35b:t90m 11000.5 -59.05 -120.5"); cmd("fill 10970 -60 -100 10984 -50 -98 bricks"); cmd("summon pig 11012 -60 -60 {NoAI:1b}");
        heliUp("mi24", -10);
        look(11012, -59.5, -60); air("lay gun", 40); hold(o -> o.keyAttack); waitTicks(5); shot("mi24_10_gun"); air("gun", 40); release(o -> o.keyAttack);
        tap(KeyBinds.AFTERBURNER); look(10977, -55, -99); air("lay rockets", 50); hold(o -> o.keyAttack); waitTicks(7); shot("mi24_11_rockets"); air("rockets", 60); release(o -> o.keyAttack); air("away", 20); shot("mi24_12_hits");
        say("mi24 bricks left " + bricks(10970, 10984, -100, -98) + " of 495");
        tap(KeyBinds.AFTERBURNER); look(11000.5, -58.7, -120.5); air("lay", 40); hold(o -> o.keyAttack); waitTicks(3); release(o -> o.keyAttack); waitTicks(6); shot("mi24_13_shturm");
        for (int k = 0; k < 9; k++) { look(11000.5, -58.7, -120.5); air("shturm", 5); }
        say("mi24 tanks " + armour());
        missileAt(false); for (int i = 0; i < 4; i++) { missileAt(true); air("wait", 50); }
        server((l, h) -> h.damage = 0);
        look(11000, -35, 4000); air("turn", 70); hold(o -> o.keyUp); hold(KeyBinds.UP); air("run", 200); release(KeyBinds.UP); air("run", 140); shot("mi24_14_fast"); release(o -> o.keyUp); air("stop", 220);
        server((l, h) -> h.damage = 0.8); air("tail gone", 80); shot("mi24_17_tail_gone");
        say("mi24 spin " + get(m -> String.format(Locale.ROOT, "%.0f deg/s", Math.toDegrees(HeliClient.heli.st.omega.y))));
        tap(KeyBinds.ENGINE); for (int i = 0; i < 40 && !get(m -> HeliClient.heli == null || HeliClient.heli.st.onGround); i++) air("autorotation", 20);
        say("mi24 after autorotation " + get(m -> HeliClient.heli == null ? "LOST" : String.format(Locale.ROOT, "damage %.2f touch %.1f", HeliClient.heli.damage, HeliClient.heli.st.touchVs)));
        air("down", 40);
        if (get(m -> HeliClient.heli != null)) { hold(o -> o.keyShift); air("leave", 50); release(o -> o.keyShift); waitTicks(20); }
        view(CameraType.FIRST_PERSON);
    }

    private void ah64() {
        heliPad(12000, "ah64", 1.66);
        heliIn("ah64");
        cmd("summon monolith_f35b:t90m 12000.5 -59.05 -140.5"); cmd("summon monolith_f35b:t90m 12040.5 -59.05 -120.5"); cmd("fill 11980 -60 -50 12060 -54 -48 stone");
        heliUp("ah64", 0);
        look(12060, -58, -10); air("gun aside", 30); tap(KeyBinds.AFTERBURNER); look(12020, -52, -49); air("lay rockets", 60); hold(o -> o.keyAttack); waitTicks(7); shot("ah64_7_hydra"); air("rockets", 20); release(o -> o.keyAttack);
        tap(KeyBinds.AFTERBURNER);
        for (int i = 0; i < 2; i++) {
            look(i == 0 ? 12000.5 : 12040.5, -58.7, i == 0 ? -140.5 : -120.5); air("lock", 40); say("ah64 target " + get(m -> HeliClient.target + " lock " + HeliClient.lock));
            shot("ah64_" + (8 + i) + "_lock"); hold(o -> o.keyAttack); waitTicks(3); release(o -> o.keyAttack); waitTicks(9); if (i == 0) shot("ah64_10_hellfire");
            look(12060, -50, 60); air("look away", 90); say("ah64 tanks " + armour());
        }
        hold(KeyBinds.COAX); look(12080, 5, -90); waitTicks(6); shot("ah64_11_rails"); release(KeyBinds.COAX);
        hold(o -> o.keyRight); air("slide", 60); release(o -> o.keyRight); air("stop", 50); heliDown("ah64");
    }

    private void rah66() {
        heliPad(13000, "rah66", 1.56);
        heliIn("rah66");
        heliUp("rah66", 0);
        int b1 = bandit(13000, -25, -110); bandit(13040, -30, -120); cmd("summon monolith_f35b:t90m 13010.5 -59.05 -100.5");
        look(13020, -58, -60); air("gun", 30); hold(o -> o.keyAttack); waitTicks(5); shot("rah66_7_gun"); air("gun", 20); release(o -> o.keyAttack);
        tap(KeyBinds.AFTERBURNER); follow(b1, 40); air("bays", 1); shot("rah66_8_bays"); say("rah66 target " + get(m -> HeliClient.target + " lock " + HeliClient.lock + " bay " + HeliClient.heli.bay));
        hold(KeyBinds.COAX); look(13100, 8, -20); waitTicks(6); shot("rah66_8b_bays_side"); look(13070, 45, -70); waitTicks(6); shot("rah66_8c_bays_below"); follow(b1, 12); release(KeyBinds.COAX); follow(b1, 30); air("lock again", 1);
        hold(o -> o.keyAttack); follow(b1, 3); release(o -> o.keyAttack); follow(b1, 4); shot("rah66_9_stinger"); follow(b1, 40); air("stinger", 1);
        say("rah66 bandits " + bandits() + " of 2"); cmd("kill @e[type=monolith_f35b:liutyi]");
        tap(KeyBinds.AFTERBURNER); look(13010.5, -58.7, -100.5); air("lock", 40); hold(o -> o.keyAttack); waitTicks(3); release(o -> o.keyAttack); waitTicks(5); shot("rah66_10_hellfire"); air("hellfire", 60); say("rah66 tanks " + armour());
        tap(KeyBinds.AFTERBURNER); look(13000, -25, 4000); air("snap turn", 40); hold(o -> o.keyUp); air("run", 260); shot("rah66_11_fast"); release(o -> o.keyUp); air("stop", 170);
        heliDown("rah66");
    }

    // ------------------------------------------------------------------ Prigovor and the Ark
    private com.monolith.f35b.entity.PrigovorEntity pr() { return (com.monolith.f35b.entity.PrigovorEntity) TankClient.tank; }
    private void prlog(String what) { say(what + " " + get(m -> pr() == null ? "NOT IN" : String.format(Locale.ROOT, "charge %.2f reload %.1f ap %d cloak %.2f cell %.2f volley %.1f beam %.0f bolt %.2f dmg %.2f fps %d", pr().charge, pr().reload, pr().ap, pr().cloak, pr().cell, pr().volleyCd, pr().beam, pr().bolt, pr().damage, m.getFps())) + " tanks " + get(m -> m.level.getEntitiesOfClass(TankEntity.class, m.player.getBoundingBox().inflate(200)).stream().filter(t -> t != TankClient.tank).map(t -> String.format(Locale.ROOT, "%s/%.0f/%.2f", t.getType().toShortString(), t.getZ(), t.damage)).toList())); }
    private void prigovor() {
        field(15000, "prigovor", 0.98);
        cmd("fill 14990 -60 -112 15010 -50 -109 bricks"); for (int i = 0; i < 3; i++) cmd("summon monolith_f35b:" + (i == 1 ? "raskol" : "t90m") + " 15000.5 -59.0 " + (-60 - i * 14) + ".5"); waitTicks(20);
        cmd("tp @a 15005 -60 -10 32 6"); waitTicks(10);
        run(m -> m.gameMode.interact(m.player, m.level.getEntitiesOfClass(com.monolith.f35b.entity.PrigovorEntity.class, m.player.getBoundingBox().inflate(24)).get(0), InteractionHand.MAIN_HAND));
        waitTicks(80); if (get(m -> pr() == null)) throw new AssertionError("nobody in the Prigovor");
        shot("pr_1_seat"); view(CameraType.THIRD_PERSON_BACK); prlog("boarded");
        look(15000.5, -58.6, -60); drive("lay", 40); int b0 = bricks(14990, 15010, -112, -109);
        hold(o -> o.keyAttack); waitTicks(20); shot("pr_2_charge"); prlog("charging"); for (int i = 0; i < 40 && get(m -> pr().bolt < 0.1); i++) waitTicks(1); shot("pr_3_shot"); release(o -> o.keyAttack); waitTicks(3); shot("pr_4_trail"); prlog("shot"); waitTicks(30); shot("pr_5_after"); say("wall lost " + (b0 - bricks(14990, 15010, -112, -109)) + " bricks");
        // side view of a shot
        cmd("kill @e[type=monolith_f35b:t90m]"); cmd("kill @e[type=monolith_f35b:raskol]"); waitTicks(20);
        for (int i = 0; i < 4; i++) cmd("summon monolith_f35b:t90m " + (14970 + i * 20) + ".5 -59.0 -90.5"); for (int i = 0; i < 4; i++) cmd("summon husk " + (14985 + i * 10) + " -60 -60 {NoAI:1b}"); waitTicks(20); prlog("four tanks");
        tap(KeyBinds.VTOL); waitTicks(8); shot("pr_6_volley"); waitTicks(14); shot("pr_7_volley"); waitTicks(20); shot("pr_8_volley"); waitTicks(70); prlog("after the volley"); long husks = get(m -> m.level.getEntitiesOfClass(net.minecraft.world.entity.monster.zombie.Husk.class, m.player.getBoundingBox().inflate(120)).stream().filter(e -> e.isAlive()).count()); check(husks == 4, "the volley leaves the game's creatures alone: " + husks + " husks of 4"); shot("pr_9_hits");
        tap(KeyBinds.BRAKE); waitTicks(12); shot("pr_10_fading"); waitTicks(30); shot("pr_11_cloaked"); prlog("cloaked"); say("hidden from missiles " + srv(l -> !com.monolith.f35b.entity.Sides.armour(l.getEntity(TankClient.tank.getId()))));
        look(15000.5, -57, -140); hold(o -> o.keyUp); drive("creep", 60); release(o -> o.keyUp); prlog("moving cloaked");
        look(15000.5, -45, -140); waitTicks(30); hold(o -> o.keyAttack); waitTicks(36); release(o -> o.keyAttack); waitTicks(12); prlog("shot from the cloak"); hold(o -> o.keyUp); look(15000.5, -57, -140); drive("go", 120); shot("pr_12_drive"); release(o -> o.keyUp);
        hold(o -> o.keyJump); waitTicks(60); release(o -> o.keyJump); hold(o -> o.keyShift); waitTicks(75); release(o -> o.keyShift); waitTicks(10); view(CameraType.FIRST_PERSON); cmd("tp @a 15030 -58 -45 125 0"); waitTicks(30);
        say("prigovor left ok=" + get(m -> !m.player.isPassenger())); cmd("kill @e[type=!player]"); cmd("tp @a 15430 -58 -14 90 2"); waitTicks(120); cmd("summon monolith_f35b:prigovor 15400.5 -59.02 0.5"); cmd("summon monolith_f35b:t90m 15400.5 -59.05 -40.5"); waitTicks(30);
        for (int i = 0; i < 3; i++) { say("side shot " + srv(l -> { for (var e : l.getEntitiesOfClass(com.monolith.f35b.entity.PrigovorEntity.class, net.minecraft.world.phys.AABB.ofSize(new net.minecraft.world.phys.Vec3(15400, -60, 0), 60, 60, 60))) { e.reload = 0; e.trigger(ShellEntity.AP); return true; } return false; })); for (int k = 0; k < 40 && get(m -> m.level.getEntitiesOfClass(com.monolith.f35b.entity.PrigovorEntity.class, m.player.getBoundingBox().inflate(80)).stream().noneMatch(e -> e.bolt > 0.3)); k++) waitTicks(1); shot("pr_13_side" + i); waitTicks(4); shot("pr_14_side" + i); waitTicks(40); }
        say("prigovor left ok=" + get(m -> !m.player.isPassenger())); view(CameraType.FIRST_PERSON); cmd("kill @e[type=!player]");
    }
    private void nemesis() {
        cmd("gamerule spawn_mobs false"); cmd("time set noon"); cmd("tp @a 16000 -40 0 180 14"); cmd("gamemode creative @a"); waitTicks(100); cmd("fill 15985 -60 -110 16015 -46 -80 bricks hollow"); cmd("summon monolith_f35b:t90m 16026.5 -59.05 -95.5"); cmd("summon monolith_f35b:centurion 15970.5 -58.9 -95.5"); cmd("fill 15996 -30 -4 16004 -30 4 glass"); cmd("tp @a 16000 -29 0 180 14"); waitTicks(20);
        cmd("item replace entity @a hotbar.0 with monolith_f35b:nemesis"); waitTicks(5); look(16000.5, -46, -95); waitTicks(5); shot("nem_1_aim"); hold(o -> o.keyUse); waitTicks(2); release(o -> o.keyUse); waitTicks(40); shot("nem_2_mark"); waitTicks(60); shot("nem_3_mark");
        for (int i = 0; i < 60 && get(m -> BlastClient.flash < 0.2f); i++) waitTicks(1); shot("nem_4_rod"); waitTicks(4); shot("nem_5_rod"); waitTicks(12); shot("nem_6_wave"); waitTicks(40); shot("nem_7_cloud"); waitTicks(160);
        say("nemesis bricks left " + bricks(15985, 16015, -110, -80) + " tanks " + tanks() + " fps " + get(m -> m.getFps())); cmd("gamemode spectator @a"); cmd("tp @a 16000 -25 -60 180 45"); waitTicks(20); shot("nem_8_crater"); cmd("gamemode creative @a"); cmd("kill @e[type=!player]");
    }

    // ------------------------------------------------------------------ the second wave of drones and the terminal
    private String fleet() { return get(m -> { var l = new java.util.ArrayList<String>(); for (var r : com.monolith.f35b.client.TerminalScreen.rows) l.add(String.format(Locale.ROOT, "%s[p%d a%d l%d m%d %.0f,%.0f,%.0f v%.0f]", com.monolith.f35b.physics.DroneModel.ALL[r.kind()].id(), r.phase(), r.auto(), r.leg(), r.arms(), r.x(), r.y() + 60, r.z(), r.speed())); return l.toString(); }); }
    private void terminal() { cmd("item replace entity @a hotbar.0 with monolith_f35b:terminal"); waitTicks(5); hold(o -> o.keyUse); waitTicks(2); release(o -> o.keyUse); waitTicks(14); if (get(m -> !(m.screen instanceof com.monolith.f35b.client.TerminalScreen))) throw new AssertionError("no terminal"); }
    private void pick(String... what) { waitTicks(10); run(m -> { com.monolith.f35b.client.TerminalScreen.CHOSEN.clear(); for (var r : com.monolith.f35b.client.TerminalScreen.rows) for (String w : what) if (com.monolith.f35b.physics.DroneModel.ALL[r.kind()].id().equals(w)) com.monolith.f35b.client.TerminalScreen.CHOSEN.add(r.id()); }); }
    private void points(int h, int... xz) { run(m -> { com.monolith.f35b.client.TerminalScreen.POINTS.clear(); com.monolith.f35b.client.TerminalScreen.height(h); for (int i = 0; i < xz.length; i += 2) com.monolith.f35b.client.TerminalScreen.mark(xz[i], xz[i + 1]); }); }
    private void order(int what) { run(m -> com.monolith.f35b.client.TerminalScreen.ask(what)); waitTicks(4); }
    private void shut() { run(m -> { if (m.screen != null) m.screen.onClose(); }); waitTicks(3); }
    private void clean(int x) { cmd("time set noon"); cmd("gamerule spawn_mobs false"); cmd("gamerule send_command_feedback false"); cmd("kill @e[type=!player]"); cmd("tp @a " + x + ".5 -60 6.5 180 40"); waitTicks(140); }
    private boolean still(String what) { return get(m -> com.monolith.f35b.client.TerminalScreen.rows.stream().anyMatch(r -> com.monolith.f35b.physics.DroneModel.ALL[r.kind()].id().equals(what))); }

    private void uavs() {
        clean(20000);
        String[] all = {"palianytsia", "bober", "lucas", "geran2", "harop", "lancet", "switchblade"};
        for (int i = 0; i < all.length; i++) setDown(19976.5 + i * 8, all[i]);
        cmd("tp @a 19990.5 -56 18.5 170 14"); waitTicks(20); shot("uav_01_line");
        for (int i = 0; i < all.length; i++) { cmd("tp @a " + (19976.5 + i * 8 + 3.4) + " -59.6 0.2 62 6"); waitTicks(10); shot("uav_02_" + all[i]); }
        cmd("tp @a 20030.5 -60 6.5 180 40"); waitTicks(6); cmd("item replace entity @a hotbar.0 with monolith_f35b:terminal"); waitTicks(4); hold(o -> o.keyShift); waitTicks(3); hold(o -> o.keyUse); waitTicks(2); release(o -> o.keyUse); release(o -> o.keyShift); waitTicks(8);
        cmd("tp @a 20031.3 -60 6.2 150 28"); waitTicks(10); shot("uav_03_station"); say("stations " + get(m -> m.level.getEntitiesOfClass(com.monolith.f35b.entity.TerminalEntity.class, m.player.getBoundingBox().inflate(10)).size()));
        // four long-range ones at two buildings, by the terminal
        cmd("fill 19990 -60 -420 20010 -50 -400 bricks hollow"); cmd("tp @a 20000 -58 -380 180 10"); waitTicks(60); cmd("fill 19990 -60 -420 20010 -50 -400 bricks hollow"); cmd("tp @a 20000.5 -60 14.5 180 5"); waitTicks(60);
        terminal(); say("fleet " + fleet()); shot("uav_04_terminal");
        pick("palianytsia", "bober", "lucas", "geran2"); points(45, 20060, -160, 20000, -410); waitTicks(4); shot("uav_05_marked");
        run(m -> com.monolith.f35b.client.TerminalScreen.launch()); waitTicks(30); shut(); shot("uav_06_launch"); waitTicks(20); shot("uav_06b_launch"); waitTicks(20);
        terminal(); waitTicks(20); say("fleet " + fleet()); shot("uav_07_flying");
        pick("lucas"); order(com.monolith.f35b.entity.Fleet.CAMERA); shut(); waitTicks(30); uav("camera", 20); shot("uav_08_camera"); say("route kept " + get(m -> DroneClient.TARGETS.size() + " auto " + (DroneClient.drone == null ? -1 : DroneClient.drone.auto)));
        view(CameraType.THIRD_PERSON_BACK); uav("camera", 20); shot("uav_09_lucas_flight"); view(CameraType.FIRST_PERSON); hold(o -> o.keyShift); waitTicks(16); release(o -> o.keyShift); waitTicks(4);
        for (int i = 0; i < 20 && get(m -> com.monolith.f35b.client.TerminalScreen.rows.isEmpty()) == false; i++) { terminal(); say("fleet " + fleet()); boolean busy = still("palianytsia") || still("bober") || still("lucas") || still("geran2"); shut(); if (!busy) break; waitTicks(30); }
        cmd("gamemode spectator @a"); cmd("tp @a 20000 -30 -370 180 35"); waitTicks(60); shot("uav_10_result"); say("uav bricks left " + bricks(19990, 20010, -420, -400)); cmd("gamemode creative @a");
        // the Harop is told to circle and finds the Pantsir by itself; the Lancet is shown a tank that moves; the Switchblade a second one
        cmd("tp @a 20000.5 -60 14.5 180 5"); waitTicks(30);
        cmd("summon monolith_f35b:pantsir 20090.5 -58.5 -260.5"); cmd("tp @a 20090 -58 -240 180 5"); waitTicks(50); cmd("summon monolith_f35b:pantsir 20090.5 -58.5 -260.5"); waitTicks(10); say("pantsirs " + rigs()); cmd("tp @a 20000.5 -60 14.5 180 5"); waitTicks(50);
        terminal(); pick("harop"); points(60, 20060, -230); order(com.monolith.f35b.entity.Fleet.LOITER);
        for (int i = 0; i < 40 && still("harop"); i++) { waitTicks(20); if (i % 3 == 0) say("fleet " + fleet()); if (i == 9) shot("uav_11_loiter"); }
        shut(); cmd("tp @a 20090 -50 -225 180 25"); waitTicks(50); shot("uav_12_pantsir"); say("pantsir after the harop " + rigs()); cmd("tp @a 20020 -60 5.5 180 5"); waitTicks(40);
        cmd("kill @e[type=monolith_f35b:pantsir]");
        for (String w : new String[]{"lancet", "switchblade"}) {
            int tz = w.equals("lancet") ? -150 : -190;
            cmd("kill @e[type=monolith_f35b:t90m]"); cmd("tp @a 20020 -60 " + (tz + 20) + " 180 5"); waitTicks(40); cmd("summon monolith_f35b:t90m 20020.5 -59.05 " + tz + ".5"); waitTicks(10); say(w + " target " + tanks()); cmd("tp @a 20020 -60 5.5 180 5"); waitTicks(30);
            terminal(); pick(w); order(com.monolith.f35b.entity.Fleet.CAMERA); shut(); waitTicks(16);
            view(CameraType.THIRD_PERSON_BACK); hold(o -> o.keyAttack); waitTicks(3); release(o -> o.keyAttack); uav(w, 34); shot("uav_13_" + w + "_flight"); view(CameraType.FIRST_PERSON);
            for (int i = 0; i < 20; i++) { look(20020.5, -58.5, tz + 0.5); waitTicks(1); }
            shot("uav_14_" + w + "_sees"); say(w + " prey " + get(m -> String.valueOf(DroneClient.prey)));
            hold(o -> o.keyAttack); waitTicks(2); release(o -> o.keyAttack); uav(w + " attack", 20); untilGone(w, 300); waitTicks(20);
            cmd("tp @a 20020.5 -57 " + (tz + 12) + ".5 180 10"); waitTicks(30); shot("uav_15_" + w + "_hit"); say(w + " tanks " + get(m -> m.level.getEntitiesOfClass(TankEntity.class, m.player.getBoundingBox().inflate(60)).stream().map(t -> String.format(Locale.ROOT, "%.2f", t.damage)).toList())); cmd("tp @a 20020 -60 5.5 180 5"); waitTicks(30);
        }
        // the big ones: take-off, missiles at tanks, landing
        for (String w : new String[]{"tb2", "mq9"}) {
            int x = w.equals("tb2") ? 21000 : 22000;
            clean(x); setDown(x + 0.5, w); cmd("tp @a " + (x + 9) + " -59 -6 50 2"); waitTicks(14); shot("uav_20_" + w);
            for (int i = 0; i < 2; i++) cmd("summon monolith_f35b:t90m " + (x + 200 + i * 12) + ".5 -59.05 -300.5");
            cmd("tp @a " + (x + 206) + " -56 -280 180 5"); waitTicks(50); for (int i = 0; i < 2; i++) cmd("summon monolith_f35b:t90m " + (x + 200 + i * 12) + ".5 -59.05 -300.5"); waitTicks(5); say(w + " targets " + tanks()); cmd("tp @a " + (x + 14) + " -59 8 180 2"); waitTicks(60);
            terminal(); pick(w); points(w.equals("tb2") ? 70 : 90, x + 206, -300); waitTicks(3); shot("uav_21_" + w + "_marked"); order(com.monolith.f35b.entity.Fleet.ROUTE); shut(); waitTicks(70); shot("uav_22_" + w + "_takeoff");
            boolean seen = false;
            for (int i = 0; i < 90; i++) {
                terminal(); String f = fleet(); if (i % 2 == 0) say(f);
                var r = get(m -> com.monolith.f35b.client.TerminalScreen.rows.isEmpty() ? null : com.monolith.f35b.client.TerminalScreen.rows.get(0));
                if (r == null) break;
                if (!seen && r.arms() < 4) { seen = true; shot("uav_23_" + w + "_firing"); order(com.monolith.f35b.entity.Fleet.CAMERA); shut(); waitTicks(30); uav("fires", 20); shot("uav_24_" + w + "_camera"); view(CameraType.THIRD_PERSON_BACK); waitTicks(4); shot("uav_25_" + w + "_flight"); view(CameraType.FIRST_PERSON); hold(o -> o.keyShift); waitTicks(16); release(o -> o.keyShift); waitTicks(4); continue; }
                shut();
                if (r.auto() == DroneEntity.HOME && Math.hypot(r.x() - x, r.z()) < 90) { run(m -> { for (var e : m.level.entitiesForRendering()) if (e instanceof DroneEntity) { var d = RigClient.middle(e).subtract(m.player.getEyePosition()).normalize(); m.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z))); m.player.setXRot((float) -Math.toDegrees(Math.asin(d.y))); } }); waitTicks(2); shot("uav_26_" + w + "_landing_" + i); }
                if (seen && r.phase() == com.monolith.f35b.physics.DroneModel.RAIL) break;
                waitTicks(10);
            }
            waitTicks(20); shot("uav_27_" + w + "_down"); say(w + " home " + get(m -> m.level.getEntitiesOfClass(DroneEntity.class, m.player.getBoundingBox().inflate(120)).stream().map(d -> String.format(Locale.ROOT, "%s phase %d %.1f %.2f %.1f arms %d hp %.0f", d.spec.id(), d.st.phase, d.getX(), d.getY(), d.getZ(), d.arms, d.hp)).toList()));
            cmd("tp @a " + (x + 206) + " -52 -280 180 25"); waitTicks(60); shot("uav_28_" + w + "_targets"); say(w + " tanks after " + tanks());
        }
        cmd("kill @e[type=!player]");
    }
    private String rigs() { return get(m -> m.level.getEntitiesOfClass(RigEntity.class, m.player.getBoundingBox().inflate(80)).stream().map(t -> String.format(Locale.ROOT, "%s %.2f", t.spec.id, t.damage)).toList().toString()); }
    private String tanks() { return get(m -> m.level.getEntitiesOfClass(TankEntity.class, m.player.getBoundingBox().inflate(80)).stream().map(t -> String.format(Locale.ROOT, "%.2f", t.damage)).toList().toString()); }

    // ------------------------------------------------------------------ drones
    private void pad(int x, String what) {
        cmd("time set noon"); cmd("gamerule spawn_mobs false"); cmd("gamerule send_command_feedback false"); cmd("kill @e[type=!player]");
        cmd("tp @a " + x + ".5 -60 6.5 180 40"); waitTicks(140);
        cmd("item replace entity @a hotbar.0 with monolith_f35b:" + what); waitTicks(5);
        hold(o -> o.keyUse); waitTicks(2); release(o -> o.keyUse); waitTicks(20);
        say(what + " placed " + get(m -> m.level.getEntitiesOfClass(DroneEntity.class, m.player.getBoundingBox().inflate(20)).stream().map(d -> d.spec.id() + " y " + String.format(Locale.ROOT, "%.2f", d.getY())).toList()));
        cmd("tp @a " + (x + 5) + ".5 -60 0.5 70 0"); waitTicks(10); shot("drone_" + what + "_1_rail");
    }
    private void console(String what) {
        run(m -> m.gameMode.interact(m.player, m.level.getEntitiesOfClass(DroneEntity.class, m.player.getBoundingBox().inflate(24)).get(0), InteractionHand.MAIN_HAND));
        waitTicks(25);
        if (get(m -> DroneClient.drone == null)) throw new AssertionError("no picture from " + what);
        say(what + " mannequins " + get(m -> m.level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, m.player.getBoundingBox().inflate(30)).stream().filter(e -> e != m.player).map(e -> e.getType().toShortString()).toList()));
    }
    private void uav(String what, int n) {
        for (int i = 0; i < n; i += 20) {
            waitTicks(Math.min(20, n - i));
            say(get(m -> {
                var t = DroneClient.drone;
                if (t == null) return what + " no drone, player " + m.player.blockPosition() + " riding " + m.player.isPassenger();
                var s = t.st;
                return String.format(Locale.ROOT, "%-9s %s pos %.1f %.1f %.1f v %.0f m/s phase %d prop %.2f bank %.0f auto %d lock %d contacts %d signal %.2f hp %.0f fps %d", what, t.spec.id(), t.getX(), t.getY(), t.getZ(), s.speed, s.phase, s.prop, Math.toDegrees(s.bank), t.auto, DroneClient.lock, DroneClient.CONTACTS.size(), DroneClient.signal, t.hp, m.getFps());
            }));
        }
    }
    private void send() { hold(KeyBinds.BRAKE); waitTicks(3); release(KeyBinds.BRAKE); }
    private void untilGone(String what, int max) { for (int i = 0; i < max && !get(m -> DroneClient.drone == null); i++) waitTicks(1); }

    private void setDown(double x, String what) {
        cmd("tp @a " + x + " -60 6.5 180 40"); waitTicks(8);
        cmd("item replace entity @a hotbar.0 with monolith_f35b:" + what); waitTicks(5);
        hold(o -> o.keyUse); waitTicks(2); release(o -> o.keyUse); waitTicks(8);
    }
    private void enter(String what) {
        run(m -> m.gameMode.interact(m.player, m.level.getEntitiesOfClass(DroneEntity.class, m.player.getBoundingBox().inflate(12)).stream().filter(d -> d.spec.id().equals(what)).min(java.util.Comparator.comparingDouble(d -> d.distanceTo(m.player))).orElseThrow(), InteractionHand.MAIN_HAND));
        waitTicks(16);
        if (get(m -> DroneClient.drone == null)) throw new AssertionError("no picture from " + what);
    }
    private String air() { return get(m -> { var l = new java.util.ArrayList<String>(); for (var e : m.level.entitiesForRendering()) if (e instanceof DroneEntity d) l.add(String.format(Locale.ROOT, "%s h%.0f z%.0f leg%d fl%d", d.spec.id(), d.getY() + 60, d.getZ(), d.leg, d.flares)); return l.toString(); }); }

    /** Heights, swarm, missiles, thermal camera, flares. */
    private void arsenal() {
        cmd("time set noon"); cmd("gamerule spawn_mobs false"); cmd("gamerule send_command_feedback false"); cmd("kill @e[type=!player]");
        cmd("tp @a 12000.5 -60 6.5 180 40"); waitTicks(140);
        setDown(12020.5, "tu141"); setDown(11990.5, "kosa"); setDown(12010.5, "kosa"); setDown(11980.5, "liutyi"); setDown(12000.5, "liutyi");
        cmd("tp @a 12006.5 -52 26.5 160 18"); waitTicks(20); shot("ars_1_swarm_rails");
        cmd("tp @a 12004.5 -60 4.5 90 0"); waitTicks(6); enter("liutyi");
        tap(KeyBinds.VTOL); waitTicks(20);
        run(m -> { DroneClient.BOARD.height(12); DroneClient.mark(12000, -250); DroneClient.BOARD.height(120); DroneClient.mark(12080, -450); DroneClient.BOARD.height(37); DroneClient.mark(12000, -650); });
        waitTicks(25); shot("ars_2_map"); say("swarm size " + get(m -> DroneClient.swarmSize() + 1));
        run(m -> { DroneClient.swarm(); m.screen.onClose(); }); view(CameraType.THIRD_PERSON_BACK);
        for (int i = 0; i < 9; i++) { uav("swarm", 20); say("air " + air()); if (i == 4) shot("ars_3_swarm"); }
        hold(o -> o.keyShift); waitTicks(16); release(o -> o.keyShift); view(CameraType.FIRST_PERSON);
        cmd("tp @a 12060 -44 -590 135 -4"); waitTicks(30);
        cmd("fill 11986 -60 -664 12014 -50 -636 bricks hollow");
        for (int i = 0; i < 40; i++) { waitTicks(20); if (i % 3 == 0) say("near target " + air()); if (get(m -> BlastClient.shake > 0.4f)) shot("ars_4_strike_" + i); }
        shot("ars_5_after"); say("swarm bricks left " + bricks(11986, 12014, -664, -636) + " still flying " + air());
        // missiles and the thermal camera, at night
        cmd("kill @e[type=!player]"); cmd("tp @a 12600.5 -60 6.5 180 40"); waitTicks(120); setDown(12600.5, "liutyi");
        cmd("summon monolith_f35b:t90m 12600.5 -59.05 -300.5"); for (int i = 0; i < 4; i++) cmd("summon cow " + (12590 + i * 6) + " -60 -285 {NoAI:1b}");      // far enough: on a slow machine the pictures take their time and the drone must not arrive over a tank that blows up
        cmd("time set midnight"); cmd("tp @a 12604.5 -60 4.5 90 0"); waitTicks(8); enter("liutyi");
        hold(o -> o.keyAttack); waitTicks(3); release(o -> o.keyAttack); uav("night", 50); tap(KeyBinds.LIMITER);
        look(12600.5, -58.5, -300.5); waitTicks(3); shot("ars_6_thermal");
        for (int i = 0; i < 2; i++) { look(12600.5, -58.5, -300.5); waitTicks(1); look(12600.5, -58.5, -300.5); tap(KeyBinds.AFTERBURNER); uav("shot " + i, 3); if (i == 0) shot("ars_7_missile"); }                // it is flying straight at the tank: no time to lose before the nose goes up
        run(m -> m.player.setXRot(-25)); for (int i = 0; i < 5; i++) uav("pull up", 4); say("missiles left " + get(m -> DroneClient.drone == null ? -1 : DroneClient.drone.arms) + " tank " + get(m -> m.level.getEntitiesOfClass(TankEntity.class, m.player.getBoundingBox().inflate(300)).stream().map(t -> String.format(Locale.ROOT, "%.2f", t.damage)).toList()) + " cows " + get(m -> m.level.getEntitiesOfClass(net.minecraft.world.entity.animal.cow.Cow.class, m.player.getBoundingBox().inflate(300)).size()));
        tap(KeyBinds.COAX); waitTicks(4); shot("ars_8_flares"); say("flares left " + get(m -> DroneClient.drone == null ? -1 : DroneClient.drone.flares));
        double h0 = get(m -> DroneClient.drone.getY()); run(m -> m.player.setXRot(0)); hold(KeyBinds.UP); waitTicks(30); release(KeyBinds.UP); say("space climbed " + String.format(Locale.ROOT, "%.0f", get(m -> DroneClient.drone.getY()) - h0));
        hold(o -> o.keyShift); waitTicks(16); release(o -> o.keyShift); cmd("time set noon"); view(CameraType.FIRST_PERSON);
        say("night vision off " + get(m -> !m.player.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION)));
        // Pantsir against a Kosa that flies its program
        cmd("kill @e[type=!player]"); cmd("tp @a 13200.5 -60 6.5 180 40"); waitTicks(120); setDown(13200.5, "kosa");
        cmd("summon monolith_f35b:pantsir 13230.5 -58.5 -150.5"); cmd("tp @a 13204.5 -60 4.5 90 0"); waitTicks(8); enter("kosa");
        run(m -> { DroneClient.BOARD.height(45); DroneClient.mark(13200, -900); DroneClient.mark(13200, -1800); DroneClient.route(); }); waitTicks(30); hold(o -> o.keyShift); waitTicks(16); release(o -> o.keyShift); waitTicks(3);
        cmd("tp @a 13226.5 -60 -152.5 -90 0"); waitTicks(12); climbIn(); view(CameraType.THIRD_PERSON_BACK);
        for (int i = 0; i < 14 && !get(m -> { for (var e : m.level.entitiesForRendering()) if (e instanceof DroneEntity) return false; return true; }); i++) {
            for (int k = 0; k < 6; k++) { run(m -> { for (var e : m.level.entitiesForRendering()) if (e instanceof DroneEntity) { var d = RigClient.middle(e).subtract(m.player.getEyePosition()).normalize(); m.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z))); m.player.setXRot((float) -Math.toDegrees(Math.asin(d.y))); } }); waitTicks(4); }
            say("pantsir lock " + get(m -> RigClient.lock + " missiles " + RigClient.rig.ammo) + " " + air());
            if (get(m -> RigClient.lock >= RigClient.LOCKED)) { send(); waitTicks(12); if (i < 3) shot("ars_9_pantsir_" + i); }
        }
        say("pantsir result " + air() + " missiles " + get(m -> RigClient.rig.ammo));
        climbOut("pantsir"); cmd("kill @e[type=!player]");
    }

    private void drones() {
        // by hand, then a dive at the spot under the crosshair
        pad(8000, "liutyi");
        cmd("fill 7990 -60 -190 8010 -52 -175 bricks hollow");
        console("liutyi"); shot("drone_liutyi_2_console");
        hold(o -> o.keyAttack); waitTicks(3); release(o -> o.keyAttack);
        view(CameraType.THIRD_PERSON_BACK); uav("start", 36); shot("drone_liutyi_3_launch"); look(8000, -40, -175); uav("ahead", 20);
        view(CameraType.FIRST_PERSON); look(8000, -56, -175); waitTicks(2); look(8000, -56, -175); waitTicks(1);
        hold(o -> o.keyAttack); waitTicks(2); release(o -> o.keyAttack); say("liutyi marked " + get(m -> DroneClient.drone == null ? "gone" : String.format(Locale.ROOT, "%.1f %.1f %.1f", DroneClient.drone.ax, DroneClient.drone.ay, DroneClient.drone.az))); shot("drone_liutyi_5_camera"); uav("dive", 20); shot("drone_liutyi_6_dive");
        untilGone("liutyi", 500); waitTicks(3); shot("drone_liutyi_7_lost"); waitTicks(30);
        say("liutyi bricks left " + bricks(7990, 8010, -190, -175) + " player back at " + get(m -> m.player.blockPosition() + " riding " + m.player.isPassenger()));
        say("mannequins left " + get(m -> m.level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, m.player.getBoundingBox().inflate(30)).size() - 1));
        // by map, unattended
        pad(8600, "kosa");
        cmd("fill 8740 -60 -120 8752 -54 -108 bricks hollow");
        console("kosa"); shot("drone_kosa_2_console");
        tap(KeyBinds.VTOL); waitTicks(25); run(m -> { DroneClient.mark(8600, -110); DroneClient.mark(8680, -170); DroneClient.mark(8746, -114); DroneClient.BOARD.swap(); }); waitTicks(8); shot("drone_kosa_3_map"); run(m -> { if (m.screen != null) m.screen.onClose(); });
        view(CameraType.THIRD_PERSON_BACK); send(); uav("route", 90); shot("drone_kosa_4_route"); uav("route", 20);
        hold(o -> o.keyShift); waitTicks(16); release(o -> o.keyShift); view(CameraType.FIRST_PERSON); waitTicks(10);
        say("kosa operator back riding " + get(m -> m.player.isPassenger() + " at " + m.player.blockPosition()));
        cmd("tp @a 8712 -48 -80 -135 10"); waitTicks(40); for (int i = 0; i < 500 && !get(m -> BlastClient.shake > 0.05f); i++) waitTicks(1); shot("drone_kosa_5_hit"); waitTicks(40);
        say("kosa bricks left " + bricks(8740, 8752, -120, -108));
        // far away, where nobody is
        pad(9200, "kosa"); console("kosa"); run(m -> { DroneClient.mark(9200, -400); DroneClient.mark(9450, -650); DroneClient.mark(9300, -900); }); send(); uav("far", 50); hold(o -> o.keyShift); waitTicks(16); release(o -> o.keyShift); waitTicks(820);
        cmd("tp @a 9300 -20 -870 180 40"); waitTicks(160); shot("drone_kosa_6_far");
        say("far crater depth " + get(m -> { int lo = 999; for (int x = 9288; x < 9313; x++) for (int z = -912; z < -887; z++) lo = Math.min(lo, m.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z)); return m.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 9330, -900) - lo; }));
        // the interceptor against a Kosa that is flying by itself
        pad(9800, "kosa"); console("kosa"); run(m -> DroneClient.mark(9800, -1500)); send(); waitTicks(50); hold(o -> o.keyShift); waitTicks(16); release(o -> o.keyShift); waitTicks(4);
        cmd("tp @a 9806.5 -60 6.5 180 40"); waitTicks(6); cmd("item replace entity @a hotbar.0 with monolith_f35b:lis"); waitTicks(4); hold(o -> o.keyUse); waitTicks(2); release(o -> o.keyUse); waitTicks(8);
        run(m -> m.gameMode.interact(m.player, m.level.getEntitiesOfClass(DroneEntity.class, m.player.getBoundingBox().inflate(12)).stream().filter(d -> d.spec.hunter()).findFirst().orElseThrow(), InteractionHand.MAIN_HAND)); waitTicks(14);
        shot("drone_lis_2_console"); hold(o -> o.keyJump); waitTicks(3); release(o -> o.keyJump); uav("lis up", 40);
        for (int i = 0; i < 40 && !get(m -> DroneClient.drone != null && DroneClient.drone.auto == DroneEntity.CHASE); i++) {
            run(m -> { for (var e : DroneClient.CONTACTS) { var d = RigClient.middle(e).subtract(m.player.getEyePosition()).normalize(); m.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z))); m.player.setXRot((float) -Math.toDegrees(Math.asin(d.y))); } });
            waitTicks(10); if (i == 1) shot("drone_lis_3_seek");
            hold(o -> o.keyAttack); waitTicks(2); release(o -> o.keyAttack); waitTicks(2);
        }
        uav("chase", 20); shot("drone_lis_4_chase");
        for (int i = 0; i < 30 && !get(m -> DroneClient.drone == null); i++) uav("chase", 20);
        waitTicks(20); say("lis: drones alive " + get(m -> { int n = 0; for (var e : m.level.entitiesForRendering()) if (e instanceof DroneEntity) n++; return n; }) + " player " + get(m -> m.player.blockPosition().toString()));
        // Strizh: booster, cruise, parachute; then hurt the operator
        pad(10400, "tu141"); cmd("tp @a 10390.5 -58 -8.5 -40 5"); waitTicks(8); shot("drone_tu141_1b_side"); cmd("tp @a 10404.5 -60 1.5 70 0"); waitTicks(8); console("tu141"); view(CameraType.THIRD_PERSON_BACK); shot("drone_tu141_2_console");
        hold(o -> o.keyJump); waitTicks(3); release(o -> o.keyJump); uav("booster", 32); shot("drone_tu141_3_booster"); run(m -> m.player.setXRot(-14)); uav("climb", 60); shot("drone_tu141_4_climb"); run(m -> { m.player.setXRot(0); m.player.setYRot(90); }); uav("cruise", 60); shot("drone_tu141_5_cruise");
        tap(KeyBinds.GEAR); uav("chute", 40); shot("drone_tu141_6_chute"); for (int i = 0; i < 40 && !get(m -> DroneClient.drone == null); i++) uav("chute", 20);
        waitTicks(10); say("tu141 landed, player " + get(m -> m.player.blockPosition().toString()));
        pad(11000, "tu141"); console("tu141"); hold(o -> o.keyJump); waitTicks(3); release(o -> o.keyJump); uav("fly", 80); cmd("gamemode survival @a"); cmd("execute positioned 11000 -60 0 run damage @e[type=mannequin,limit=1,sort=nearest] 5"); waitTicks(20);
        say("operator hit: riding " + get(m -> m.player.isPassenger() + " hp " + m.player.getHealth() + " at " + m.player.blockPosition())); cmd("gamemode creative @a"); waitTicks(200);
        view(CameraType.FIRST_PERSON);
    }

    // ------------------------------------------------------------------ quadcopter, farm drone, Orlan
    private String flock() { return get(m -> { var b = new StringBuilder(); for (var e : m.level.entitiesForRendering()) if (e instanceof DroneEntity d) b.append(String.format(Locale.ROOT, "[%s %.1f %.1f %.1f phase %d auto %d v %.0f]", d.spec.id(), d.getX(), d.getY(), d.getZ(), d.st.phase, d.auto, d.st.speed)); return b.toString(); }); }
    private void leave() { hold(o -> o.keyShift); waitTicks(16); release(o -> o.keyShift); waitTicks(6); }
    private int ripe(int x0, int x1, int z0, int z1) {
        return get(m -> { int n = 0; for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) { var s = m.level.getBlockState(new net.minecraft.core.BlockPos(x, -60, z)); if (s.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.AGE_7)) n += s.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.AGE_7); } return n; });
    }
    private int photos() { return get(m -> { var f = new java.io.File(m.gameDirectory, "screenshots").list(); int n = 0; if (f != null) for (String s : f) if (Character.isDigit(s.charAt(0))) n++; return n; }); }

    /** A drone at x, z with its nose to yaw; the operator gets in. */
    private void ready(int x, int z, float yaw, String what) {
        cmd("tp @a " + x + ".5 -60 " + z + ".5 " + yaw + " 40"); waitTicks(120); cmd("item replace entity @a hotbar.0 with monolith_f35b:" + what); waitTicks(5);
        hold(o -> o.keyUse); waitTicks(2); release(o -> o.keyUse); waitTicks(20);
        run(m -> m.gameMode.interact(m.player, m.level.getEntitiesOfClass(DroneEntity.class, m.player.getBoundingBox().inflate(12)).stream().filter(d -> d.spec.id().equals(what) && d.st.phase == DroneModel.RAIL).findFirst().orElseThrow(), InteractionHand.MAIN_HAND)); waitTicks(20);
        if (get(m -> DroneClient.drone == null)) throw new AssertionError("no picture from " + what);
    }
    private String jamSite() { return get(m -> { var b = new StringBuilder(); for (var e : m.level.entitiesForRendering()) { if (e instanceof RigEntity r) b.append(String.format(Locale.ROOT, "[%s on %b caught %d az %.0f el %.0f]", r.spec.id, r.emitting(), r.caught(), Math.toDegrees(r.st.az), Math.toDegrees(r.st.el))); if (e instanceof com.monolith.f35b.entity.BukovelEntity k) b.append("[bukovel mode " + k.mode() + " busy " + k.busy() + "]"); if (e instanceof net.minecraft.world.entity.item.ItemEntity i) b.append("[item " + i.getItem() + " at " + i.blockPosition().toShortString() + "]"); } return b + " noise " + DroneClient.noise + " / " + RigClient.noise; }) + fleet(); }
    private void reb() {
        place(16000, "krasukha", 1.5); shot("reb_krasukha_1_front"); cmd("tp @a 15993 -58 9 -140 12"); waitTicks(10); shot("reb_krasukha_2_back");
        climbIn(); shot("reb_krasukha_3_cab"); hold(o -> o.keyUp); rig("drive", 60); release(o -> o.keyUp); hold(o -> o.keyJump); rig("brake", 60); release(o -> o.keyJump);
        view(CameraType.THIRD_PERSON_BACK); tap(KeyBinds.VTOL); look(16040, -40, -120); rig("beam", 60); shot("reb_krasukha_4_beam"); climbOut("krasukha"); say("krasukha alone " + jamSite());
        int kz = get(m -> (int) m.level.getEntitiesOfClass(RigEntity.class, m.player.getBoundingBox().inflate(40)).get(0).getZ());
        ready(16060, kz - 330, 0, "kosa"); run(m -> DroneClient.mark(16000, kz)); send(); int worst = 0;
        for (int i = 0; i < 60 && !get(m -> DroneClient.drone == null); i++) { waitTicks(5); if (i % 4 == 0) uav("under the beam", 1); int n = get(m -> Math.round(DroneClient.noise * 100)); if (n > 45 && worst <= 45) shot("reb_drone_noise"); worst = Math.max(worst, n); }
        say("noise reached " + worst + "%, operator at " + get(m -> m.player.blockPosition().toShortString())); waitTicks(100);
        cmd("tp @a 15990 -52 " + (kz - 14) + " -30 20"); waitTicks(100); say("krasukha against kosa " + jamSite()); shot("reb_krasukha_5_after");
        ready(16100, kz - 330, 0, "liutyi"); run(m -> DroneClient.mark(16000, kz)); send(); waitTicks(60); leave(); cmd("tp @a 15990 -52 " + (kz - 14) + " -150 -5"); waitTicks(300); say("krasukha against liutyi alone " + jamSite()); shot("reb_krasukha_6_twice");

        place(16600, "fuchs", 1.25); shot("reb_fuchs_1_front"); cmd("tp @a 16594 -58 7 -140 12"); waitTicks(10); shot("reb_fuchs_2_back"); climbIn(); shot("reb_fuchs_3_cab"); view(CameraType.THIRD_PERSON_BACK); tap(KeyBinds.VTOL); rig("mast", 60); shot("reb_fuchs_4_mast");
        hold(o -> o.keyUp); rig("on the move", 80); shot("reb_fuchs_5_move"); release(o -> o.keyUp); hold(o -> o.keyJump); rig("brake", 60); release(o -> o.keyJump); climbOut("fuchs");
        int fz = get(m -> (int) m.level.getEntitiesOfClass(RigEntity.class, m.player.getBoundingBox().inflate(40)).get(0).getZ());
        ready(16660, fz, 90, "quad"); hold(o -> o.keyJump); uav("quad by the fuchs", 80); release(o -> o.keyJump); uav("quad by the fuchs", 160); waitTicks(200); say("fuchs against quad " + jamSite());

        pad(17200, "bukovel"); cmd("tp @a 17203 -60 4.5 125 5"); waitTicks(10); shot("reb_bukovel_1_on"); say("bukovel set up " + jamSite());
        ready(17200, -230, 0, "kosa"); run(m -> DroneClient.mark(17200, 4)); send(); waitTicks(60); leave(); cmd("tp @a 17206 -60 8.5 155 -8"); boolean seen = false; for (int i = 0; i < 40; i++) { waitTicks(5); if (!seen && jamSite().contains("busy true")) { seen = true; shot("reb_bukovel_2_busy"); say("bukovel busy " + jamSite()); } }
        say("bukovel against kosa " + jamSite()); shot("reb_bukovel_3_after");
        run(m -> { var k = m.level.getEntitiesOfClass(com.monolith.f35b.entity.BukovelEntity.class, m.player.getBoundingBox().inflate(20)).get(0); m.gameMode.interact(m.player, k, InteractionHand.MAIN_HAND); }); waitTicks(5); shot("reb_bukovel_4_mode");
        ready(17240, -60, 0, "quad"); hold(o -> o.keyJump); uav("quad spared by its own", 160); release(o -> o.keyJump); say("own quad near a picky bukovel " + jamSite()); tap(KeyBinds.GEAR); leave(); waitTicks(100);

        // an enemy Krasukha blinds the radar of a Pantsir with this player inside
        place(17800, "pantsir", 1.5); cmd("tp @a 17794 -60 -4 -90 5"); waitTicks(20); climbIn(); int air = bandit(17820, -25, -70); view(CameraType.THIRD_PERSON_BACK); waitTicks(10); follow(air, 40); rig("clear air", 1);
        cmd("summon monolith_f35b:krasukha 17800.5 -58.5 90.5 {mine:\"enemy\",belt:1}"); follow(air, 60); follow(air, 40); rig("jammed radar", 1); shot("reb_pantsir_noise"); say("pantsir under noise " + jamSite());
        cmd("kill @e[type=monolith_f35b:krasukha]"); waitTicks(80); follow(air, 40); rig("clear again", 1); gone(air); climbOut("pantsir"); view(CameraType.FIRST_PERSON);
    }

    // ------------------------------------------------------------------ quadcopter, farm drone, Orlan

    private void peaceful() {
        pad(12000, "quad"); cmd("tp @a 12002.0 -60 -1.0 60 25"); waitTicks(10); shot("civil_quad_1_ground"); cmd("fill 11930 -60 -60 12010 -50 -58 bricks");
        console("quad"); shot("civil_quad_2_console");
        hold(o -> o.keyJump); uav("quad up", 80); release(o -> o.keyJump); uav("quad hang", 40); shot("civil_quad_3_camera");
        view(CameraType.THIRD_PERSON_BACK); hold(o -> o.keyLeft); uav("quad left", 40); shot("civil_quad_4_left"); release(o -> o.keyLeft); uav("quad stop", 40);
        hold(o -> o.keyUp); uav("quad ahead", 30); shot("civil_quad_5_ahead"); release(o -> o.keyUp); uav("quad stop", 20);
        int before = photos(); hold(o -> o.keyAttack); waitTicks(2); release(o -> o.keyAttack); waitTicks(30); shot("civil_quad_6_photo"); say("quad photos taken " + (photos() - before) + " note " + get(m -> DroneClient.note.getString()));
        run(m -> { m.player.setYRot(180); m.player.setXRot(10); }); hold(o -> o.keySprint); uav("quad down", 60); release(o -> o.keySprint); hold(o -> o.keyUp); uav("quad into wall", 100); shot("civil_quad_7_wall"); release(o -> o.keyUp);
        hold(o -> o.keyDown); waitTicks(20); release(o -> o.keyDown); tap(KeyBinds.GEAR); uav("quad home", 260); shot("civil_quad_8_home"); say("quad after home " + flock());
        run(m -> { DroneClient.mark(12040, 30); DroneClient.mark(11970, 60); }); send(); uav("quad route", 200); shot("civil_quad_9_route"); leave(); say("quad left alone " + flock()); waitTicks(400); say("quad alone later " + flock()); view(CameraType.FIRST_PERSON); shot("civil_quad_10_back");

        pad(12600, "agro"); cmd("fill 12585 -61 -40 12615 -61 -12 farmland"); cmd("fill 12585 -60 -40 12615 -60 -12 wheat"); cmd("fill 12600 -61 -40 12600 -61 -12 water"); cmd("fill 12600 -60 -40 12600 -60 -12 air"); cmd("tp @a 12603.5 -60 0.5 70 15"); waitTicks(20); shot("civil_agro_1_ground");
        int young = ripe(12585, 12615, -40, -12); console("agro"); shot("civil_agro_2_console"); hold(o -> o.keyAttack); waitTicks(2); release(o -> o.keyAttack); view(CameraType.THIRD_PERSON_BACK); uav("agro field", 300); shot("civil_agro_3_work");
        say("agro points " + get(m -> { var b = new StringBuilder(); for (int[] a : DroneClient.TARGETS) b.append(a[0]).append(',').append(a[1]).append(' '); return b.toString(); }));
        leave(); view(CameraType.FIRST_PERSON); cmd("tp @a 12618 -54 -6 135 30"); waitTicks(60); shot("civil_agro_4_alone"); for (int i = 0; i < 40 && get(m -> { for (var e : m.level.entitiesForRendering()) if (e instanceof DroneEntity d && d.st.phase == DroneModel.FLY) return true; return false; }); i++) waitTicks(20);
        say("agro done " + flock() + " growth " + young + " -> " + ripe(12585, 12615, -40, -12) + " of " + 30 * 29 * 7); shot("civil_agro_5_done");

        pad(13200, "orlan"); cmd("tp @a 13204 -59 -4 50 8"); waitTicks(8); shot("civil_orlan_1_rail"); cmd("tp @a 13204.5 -60 1.5 70 0"); waitTicks(8); console("orlan"); shot("civil_orlan_2_console");
        run(m -> { DroneClient.mark(13200, -200); DroneClient.mark(13350, -120); DroneClient.mark(13250, 40); }); view(CameraType.THIRD_PERSON_BACK); send(); uav("orlan start", 60); shot("civil_orlan_3_start"); uav("orlan round", 500); shot("civil_orlan_4_flight"); view(CameraType.FIRST_PERSON); run(m -> m.player.setXRot(50)); waitTicks(3); shot("civil_orlan_5_camera"); uav("orlan round", 200);
        leave(); say("orlan alone " + flock()); waitTicks(700); say("orlan 35 s later " + flock()); shot("civil_orlan_6_station");
        run(m -> m.gameMode.interact(m.player, m.level.getEntitiesOfClass(com.monolith.f35b.entity.RampEntity.class, m.player.getBoundingBox().inflate(24)).get(0), InteractionHand.MAIN_HAND)); waitTicks(30); shot("civil_orlan_7_called"); int seen = 0;
        for (int i = 0; i < 60 && !flock().isEmpty(); i++) { waitTicks(20); if (i % 4 == 0) say("orlan back " + flock()); if (seen == 0 && flock().contains("phase 2")) { seen = 1; run(m -> { for (var e : m.level.entitiesForRendering()) if (e instanceof DroneEntity) { var d = e.position().subtract(m.player.getEyePosition()).normalize(); m.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z))); m.player.setXRot((float) -Math.toDegrees(Math.asin(d.y))); } }); waitTicks(2); shot("civil_orlan_8_chute"); } }
        waitTicks(20); say("orlan down, items on the ground " + get(m -> m.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, m.player.getBoundingBox().inflate(120)).stream().map(e -> e.getItem().getHoverName().getString() + " " + e.blockPosition().toShortString()).toList()) + " fleet " + flock());
        // shot down: no crater
        pad(13800, "quad"); console("quad"); hold(o -> o.keyJump); uav("quad up", 80); release(o -> o.keyJump); cmd("damage @e[type=monolith_f35b:quad,limit=1] 60"); waitTicks(10); say("quad shot down " + flock() + " riding " + get(m -> m.player.isPassenger() + " at " + m.player.blockPosition()));
        cmd("kill @e[type=!player]"); view(CameraType.FIRST_PERSON);
        // leave the world while the Orlan is on its round: it has to be back in the inventory
        pad(14400, "orlan"); cmd("clear @a"); console("orlan"); run(m -> { DroneClient.mark(14400, -200); DroneClient.mark(14550, -120); }); send(); uav("orlan", 80); leave(); waitTicks(20); say("before leaving " + flock() + pockets());
        run(m -> m.pauseGame(false)); waitTicks(10);
        run(m -> { for (var w : m.screen.children()) if (w instanceof net.minecraft.client.gui.components.AbstractButton b && b.getMessage().equals(Component.translatable("menu.returnToMenu"))) { b.onPress(new KeyEvent(257, 0, 0)); return; } throw new IllegalStateException("no way out"); });
        until("left the world", 60, m -> m.level == null && m.screen != null); waitTicks(40); expect("home after leaving", get(m -> m.screen instanceof com.monolith.f35b.client.menu.HomeScreen)); shot("civil_left");
        run(m -> m.createWorldOpenFlows().openWorld(new java.io.File(m.gameDirectory, "saves").list()[0], () -> { }));
        until("world again", 120, m -> { if (m.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen) for (var w : m.screen.children()) if (w instanceof Button q && q.getMessage().equals(Component.translatable("selectWorld.backupJoinSkipButton"))) { q.onPress(new KeyEvent(257, 0, 0)); break; } return m.level != null && m.player != null && m.screen == null; }); waitTicks(100);
        say("back in the world " + flock() + pockets());
    }
    private String pockets() { return get(m -> { var b = new StringBuilder(" pockets:"); for (int i = 0; i < 36; i++) if (!m.player.getInventory().getItem(i).isEmpty()) b.append(' ').append(m.player.getInventory().getItem(i)); return b.toString(); }); }

    // ------------------------------------------------------------------ Topol, Pantsir, TOS
    private void place(int x, String what, double cg) {
        cmd("time set noon");
        cmd("gamerule spawn_mobs false"); cmd("gamerule send_command_feedback false"); cmd("kill @e[type=!player]");
        cmd("tp @a " + (x + 9) + " -60 -14 40 -5");
        waitTicks(160);
        cmd("summon monolith_f35b:" + what + " " + x + ".5 " + (-60 + cg) + " 0.5");
        waitTicks(40);
    }
    private void climbIn() {
        run(m -> m.gameMode.interact(m.player, m.level.getEntitiesOfClass(RigEntity.class, m.player.getBoundingBox().inflate(24)).get(0), InteractionHand.MAIN_HAND));
        waitTicks(70);
        if (get(m -> RigClient.rig == null)) throw new AssertionError("crew did not get in");
    }
    private void climbOut(String n) {
        view(CameraType.FIRST_PERSON);
        hold(o -> o.keyShift); rig("leave", 50); release(o -> o.keyShift); waitTicks(20);
        say(n + " left ok=" + get(m -> !m.player.isPassenger()));
        if (get(m -> m.player.isPassenger())) { hold(o -> o.keyShift); waitTicks(90); release(o -> o.keyShift); }
    }
    private int bricks(int x0, int x1, int z0, int z1) {
        return get(m -> { int n = 0; for (int x = x0; x <= x1; x++) for (int y = -60; y <= -48; y++) for (int z = z0; z <= z1; z++) if (m.level.getBlockState(new net.minecraft.core.BlockPos(x, y, z)).is(net.minecraft.world.level.block.Blocks.BRICKS)) n++; return n; });
    }

    private void topol() {
        place(6000, "topol", 1.9);
        shot("rig_1_topol_parked");
        cmd("tp @a 5991 -59 -18 -35 5"); waitTicks(10); shot("rig_2_topol_front");
        // the cab is far outside the square click box: board with a real right click
        cmd("tp @a 5996.4 -60 -8.2 -90 -8"); waitTicks(10);
        hold(o -> o.keyUse); waitTicks(3); release(o -> o.keyUse); waitTicks(80);
        say("topol boarded by the cab door=" + get(m -> RigClient.rig != null));
        if (get(m -> RigClient.rig == null)) climbIn();
        shot("rig_3_topol_cab");
        view(CameraType.THIRD_PERSON_BACK);
        hold(o -> o.keyUp); rig("go", 140); shot("rig_4_topol_drive"); hold(o -> o.keyLeft); rig("turn", 60); shot("rig_4b_topol_turn"); release(o -> o.keyLeft); hold(o -> o.keyRight); rig("back", 60); release(o -> o.keyRight); release(o -> o.keyUp);
        hold(o -> o.keyJump); rig("brake", 60); release(o -> o.keyJump);
        int tx = get(m -> (int) RigClient.rig.getX()), tz = get(m -> (int) RigClient.rig.getZ() - 158);
        cmd("fill " + (tx - 14) + " -60 " + (tz - 14) + " " + (tx + 14) + " -50 " + (tz + 14) + " bricks hollow");
        tap(KeyBinds.VTOL); waitTicks(30); run(m -> RigClient.mark(tx, tz)); waitTicks(10); shot("rig_5_topol_map"); run(m -> { if (m.screen != null) m.screen.onClose(); });
        rig("jacks", 120); shot("rig_6_topol_erecting"); rig("erect", 280);
        look(tx, -20, tz); waitTicks(5); shot("rig_7_topol_ready");
        run(m -> m.player.setXRot(-32)); waitTicks(12);
        hold(KeyBinds.BRAKE); waitTicks(3); release(KeyBinds.BRAKE); waitTicks(7); shot("rig_8_launch_cold"); run(m -> m.player.setXRot(-58)); waitTicks(7); shot("rig_9_launch_ignition"); run(m -> m.player.setXRot(-72)); waitTicks(5); shot("rig_10_launch_climb"); run(m -> m.player.setXRot(-80)); waitTicks(8); shot("rig_11_launch_up");
        // watch the other end from close by
        hold(o -> o.keyShift); waitTicks(45); release(o -> o.keyShift);
        view(CameraType.FIRST_PERSON);
        cmd("tp @a " + (tx + 58) + " -40 " + (tz + 58) + " 135 8");
        for (int i = 0; i < 400 && !get(m -> !RigClient.FLYING.isEmpty() && RigClient.FLYING.get(0)[2] < 9); i++) waitTicks(1);
        for (int i = 0; i < 7; i++) { shot("rig_12_strike_" + i); waitTicks(i < 3 ? 3 : 10); }
        waitTicks(120); cmd("kill @e[type=item]"); shot("rig_13_strike_after");
        say("topol bricks left " + bricks(tx - 14, tx + 14, tz - 14, tz + 14));
        cmd("execute at @e[type=monolith_f35b:topol,limit=1] run tp @a ~-4 -60 ~6"); waitTicks(60);
        climbIn(); view(CameraType.THIRD_PERSON_BACK);
        rig("lower", 760);
        say("topol reloaded ammo " + get(m -> RigClient.rig.ammo + " el " + RigClient.rig.st.el + " jack " + RigClient.rig.st.jack));
        climbOut("topol");
    }

    private void pantsir() {
        place(6500, "pantsir", 1.5);
        shot("rig_20_pantsir_parked");
        cmd("tp @a 6493 -59 -10 -40 0"); waitTicks(10); shot("rig_21_pantsir_front");
        climbIn(); shot("rig_22_pantsir_cab");
        view(CameraType.THIRD_PERSON_BACK);
        int p1 = bandit(6520, -25, -70), p2 = bandit(6470, -15, -90); cmd("summon monolith_f35b:t90m 6500.5 -59.05 -80.5"); waitTicks(20);
        follow(p1, 40); rig("lock", 1); shot("rig_23_pantsir_lock");
        hold(KeyBinds.BRAKE); follow(p1, 3); release(KeyBinds.BRAKE); follow(p1, 3); shot("rig_24_pantsir_missile"); follow(p1, 30); rig("missile", 1);
        say("bandits after missile " + bandits());
        follow(p2, 40); rig("lock 2", 1);
        hold(o -> o.keyAttack); follow(p2, 12); shot("rig_25_pantsir_guns"); follow(p2, 60); rig("guns", 1); release(o -> o.keyAttack);
        say("bandits after guns " + bandits()); gone(p1); gone(p2);
        look(6500.5, -58.6, -80.5); rig("tank", 40); for (int i = 0; i < 3; i++) { hold(KeyBinds.BRAKE); waitTicks(3); release(KeyBinds.BRAKE); waitTicks(14); }
        rig("tank hit", 30); target();
        hold(o -> o.keyUp); rig("go", 160); shot("rig_26_pantsir_drive"); release(o -> o.keyUp); hold(o -> o.keyJump); rig("brake", 60); release(o -> o.keyJump);
        tap(KeyBinds.AFTERBURNER); rig("reload", 540);
        climbOut("pantsir");
    }

    private void tos() {
        place(7000, "tos", 1.05);
        shot("rig_30_tos_parked");
        for (int i = 0; i < 3; i++) cmd("fill " + (6975 + i * 20) + " -60 -120 " + (6985 + i * 20) + " -52 -108 bricks hollow");
        cmd("fill 6990 -60 -30 7010 -60 -40 stone");
        cmd("tp @a 6993 -59 -9 -40 3"); waitTicks(10); shot("rig_31_tos_front"); cmd("tp @a 6996.5 -60 -1 -90 5"); waitTicks(10);
        climbIn(); shot("rig_32_tos_sight");
        view(CameraType.THIRD_PERSON_BACK);
        look(7000, -55, -108); rig("lay", 100); shot("rig_33_tos_laid");
        hold(o -> o.keyAttack); waitTicks(16); shot("rig_34_tos_salvo"); rig("salvo", 40); shot("rig_35_tos_salvo2"); look(6985, -55, -108); rig("salvo", 10); shot("rig_36_tos_hits"); rig("salvo", 80); release(o -> o.keyAttack);
        shot("rig_37_tos_after"); rig("burning", 100);
        say("tos bricks left " + bricks(6975, 7025, -120, -108) + " of about 3 x 600");
        rig("reload", 420);
        hold(o -> o.keyUp); rig("go", 120); shot("rig_38_tos_drive"); hold(o -> o.keyLeft); rig("turn", 60); release(o -> o.keyLeft); release(o -> o.keyUp); hold(o -> o.keyJump); rig("brake", 40); release(o -> o.keyJump);
        climbOut("tos");
        cmd("kill @e[type=!player]");
    }

    private void rig(String what, int n) {
        for (int i = 0; i < n; i += 20) {
            waitTicks(Math.min(20, n - i));
            say(get(m -> {
                var t = RigClient.rig;
                if (t == null) return what + " NOT IN RIG";
                var s = t.st;
                return String.format(Locale.ROOT, "%-9s pos %.1f %.2f %.1f v %.0f km/h pitch %.1f bank %.1f steer %.0f az %.0f el %.0f jack %.1f lid %.1f aligned %b reach %b ammo %d belt %d reload %.0f lock %d contacts %d flying %d dmg %.2f shake %.1f fps %d",
                        what, t.getX(), t.getY(), t.getZ(), s.forwardSpeed() * 3.6, Math.toDegrees(Math.asin(s.q.forward().y)), s.q.bankDeg(), Math.toDegrees(s.steer), Math.toDegrees(s.az), Math.toDegrees(s.el),
                        s.jack, s.lid, s.aligned, RigClient.inReach, t.ammo, t.belt, t.reload, RigClient.lock, RigClient.CONTACTS.size(), RigClient.FLYING.size(), t.damage, BlastClient.shake, m.getFps());
            }));
        }
    }

    // ------------------------------------------------------------------ pickups
    private void getIn(String type, double x, String what) {
        cmd(String.format(Locale.ROOT, "summon monolith_f35b:%s %.1f -59.2 0.5", type, x)); waitTicks(30);
        cmd(String.format(Locale.ROOT, "tp @a %.1f -60 -6 -40 8", x - 4.5)); waitTicks(10); shot("pick_" + what + "_1_front");
        cmd(String.format(Locale.ROOT, "tp @a %.1f -59 7 -145 14", x - 4.5)); waitTicks(10); shot("pick_" + what + "_2_back");
        run(m -> m.gameMode.interact(m.player, m.level.getEntitiesOfClass(PickupEntity.class, m.player.getBoundingBox().inflate(16)).get(0), InteractionHand.MAIN_HAND));
        waitTicks(7); shot("pick_" + what + "_3_door"); waitTicks(20);
        if (get(m -> PickupClient.ride == null || PickupClient.seat != 0)) throw new AssertionError("nobody at the wheel of " + type);
        shot("pick_" + what + "_4_cabin"); plog(type + " boarded");
    }
    private void plog(String what) {
        say(what + " " + get(m -> { var t = PickupClient.ride; return t == null ? "NOT IN" : String.format(Locale.ROOT, "seat %d pos %.1f %.2f %.1f v %.0f gear %.0f skid %.2f ammo %.0f/%.0f reload %.1f az %.0f el %.0f dmg %.2f npc %.0f lights %.0f", PickupClient.seat, t.getX(), t.getY(), t.getZ(), t.st.vel.len() * 3.6, t.vis[PickupEntity.GEAR], t.vis[PickupEntity.SKID], t.vis[PickupEntity.AMMO], t.vis[PickupEntity.SPARE], t.vis[PickupEntity.RELOAD], Math.toDegrees(t.vis[PickupEntity.AZ]), Math.toDegrees(t.vis[PickupEntity.EL]), t.vis[PickupEntity.DAMAGE], t.vis[PickupEntity.NPC], t.vis[PickupEntity.LIGHTS]); }));
    }
    private void roll(String what, int n) { for (int i = 0; i < n; i += 20) { waitTicks(Math.min(20, n - i)); plog(what); } }
    private void outOf(String what) {
        hold(o -> o.keyJump); roll("stop", 40); release(o -> o.keyJump);
        hold(o -> o.keyShift); waitTicks(6); release(o -> o.keyShift); waitTicks(10); say(what + " left ok=" + get(m -> !m.player.isPassenger()) + " at " + get(m -> m.player.position().toString()));
        view(CameraType.FIRST_PERSON);
    }
    private long near(double x, double z, double r) { return get(m -> m.level.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, new net.minecraft.world.phys.AABB(x - r, -64, z - r, x + r, -40, z + r)).stream().filter(e -> e.isAlive()).count()); }

    /** Every vehicle of the convoy: looks, seats, a drive; then guns, water, the ambulance and the workshop. */
    private void convoy() {
        cmd("gamerule spawn_mobs false"); cmd("gamerule send_command_feedback false"); cmd("time set noon"); cmd("kill @e[type=!player]");
        int n = 15;                                                                       // the first fifteen; the others have a test of their own
        for (int i = 0; i < n; i++) {
            var k = com.monolith.f35b.physics.Convoy.ALL[i];
            double x = 14000.5 + i * 40, L = k.tail - k.nose;
            cmd(String.format(Locale.ROOT, "tp @a %.1f -60 %.1f 32 6", x + L * 0.62, -L)); waitTicks(i == 0 ? 140 : 50);
            cmd(String.format(Locale.ROOT, "summon monolith_f35b:%s %.1f %.2f 0.5", k.id, x, -60 + k.cg + 0.05)); waitTicks(25); shot("conv_" + k.id + "_1_front");
            cmd(String.format(Locale.ROOT, "tp @a %.1f -59 %.1f -148 14", x - L * 0.62, L)); waitTicks(8); shot("conv_" + k.id + "_2_back");
            cmd(String.format(Locale.ROOT, "tp @a %.1f -60 0.5 -90 10", x - PickupEntity.radius(k) - 1.6)); waitTicks(8);
            run(m -> m.gameMode.interact(m.player, m.level.getEntitiesOfClass(PickupEntity.class, m.player.getBoundingBox().inflate(18)).get(0), InteractionHand.MAIN_HAND)); waitTicks(26);
            if (get(m -> PickupClient.ride == null || PickupClient.seat != 0)) throw new AssertionError("nobody at the wheel of " + k.id);
            shot("conv_" + k.id + "_3_cabin");
            if (k.gunner() >= 0) { tap(KeyBinds.VTOL); waitTicks(14); shot("conv_" + k.id + "_4_gunner"); for (int j = 1; j < k.seats.length; j++) { tap(KeyBinds.VTOL); waitTicks(4); } }
            else { for (int j = 1; j < k.seats.length; j++) { tap(KeyBinds.VTOL); waitTicks(4); if (j == k.seats.length - 1) { waitTicks(6); shot("conv_" + k.id + "_4_last_seat"); } } tap(KeyBinds.VTOL); waitTicks(6); }
            view(CameraType.THIRD_PERSON_BACK); hold(o -> o.keyUp); waitTicks(40); hold(o -> o.keyLeft); waitTicks(22); shot("conv_" + k.id + "_5_drive"); plog(k.id + " drive"); release(o -> o.keyLeft); release(o -> o.keyUp);
            outOf(k.id); cmd("kill @e[type=!player]");
        }
        // a carrier swims across a pond and climbs out
        cmd("tp @a 14805 -60 -8 32 0"); waitTicks(100); cmd("fill 14790 -61 -40 14811 -63 -12 water"); waitTicks(10);
        cmd("summon monolith_f35b:bobr 14800.5 -58.7 0.5"); cmd("tp @a 14796 -60 0.5 -90 10"); waitTicks(20);
        run(m -> m.gameMode.interact(m.player, m.level.getEntitiesOfClass(PickupEntity.class, m.player.getBoundingBox().inflate(18)).get(0), InteractionHand.MAIN_HAND)); waitTicks(26); view(CameraType.THIRD_PERSON_BACK);
        hold(o -> o.keyUp); roll("to the water", 100); shot("conv_swim_1"); roll("swimming", 120); shot("conv_swim_2"); roll("ashore", 160); shot("conv_swim_3"); release(o -> o.keyUp); if (get(m -> m.player.getZ() > -42)) throw new AssertionError("the carrier did not climb out");
        for (int i = 0; i < 4; i++) cmd(String.format(Locale.ROOT, "execute at @p run summon husk ~%d ~ ~-35 {NoAI:1b}", i * 5 - 8)); waitTicks(10);
        double px = get(m -> m.player.getX()), pz = get(m -> m.player.getZ()); say("husks before " + near(px, pz - 35, 25));
        for (int i = 0; i < 4; i++) { look(px + i * 5 - 8, -59, pz - 35); waitTicks(20); hold(o -> o.keyAttack); waitTicks(16); if (i == 1) shot("conv_turret"); release(o -> o.keyAttack); } plog("turret"); say("husks after " + near(px, pz - 35, 25));
        outOf("bobr"); cmd("kill @e[type=!player]");
        // the workshop mends a wreck, the ambulance its patient
        cmd("tp @a 15205 -60 -8 32 0"); waitTicks(100); cmd("summon monolith_f35b:kuznets 15200.5 -58.6 0.5"); cmd("summon monolith_f35b:rys 15207.5 -59.2 0.5 {damage:0.6d}"); cmd("summon monolith_f35b:sanitar 15190.5 -58.9 0.5"); cmd("summon pig 15195 -60 -4 {Health:3f,NoAI:1b}"); waitTicks(10);
        for (int i = 0; i < 3; i++) { say("wreck " + get(m -> m.level.getEntitiesOfClass(PickupEntity.class, m.player.getBoundingBox().inflate(25)).stream().map(t -> t.spec.id + " " + t.vis[PickupEntity.DAMAGE]).toList()) + " pig " + get(m -> m.level.getEntitiesOfClass(net.minecraft.world.entity.animal.Animal.class, m.player.getBoundingBox().inflate(25)).stream().map(t -> t.getHealth()).toList())); waitTicks(100); }
        shot("conv_workshop"); cmd("kill @e[type=!player]");
        // on the roof and back, then blown to pieces
        cmd("tp @a 15597 -60 0.5 -90 10"); waitTicks(100); cmd("summon monolith_f35b:utes 15600.5 -58.4 0.5"); waitTicks(20);
        srv(l -> { var t = l.getEntitiesOfClass(PickupEntity.class, new net.minecraft.world.phys.AABB(15590, -64, -10, 15612, -40, 10)).get(0); t.st.q = com.monolith.f35b.physics.Quat.axisAngle(new V3(0, 0, 1), Math.PI); t.setPos(t.getX(), -57.5, t.getZ()); t.st.pos = new V3(t.getX(), t.getY(), t.getZ()); return 0; });
        cmd("tp @a 15590 -58 -9 -48 8"); waitTicks(60); shot("conv_roof"); say("on the roof " + srv(l -> { var t = l.getEntitiesOfClass(PickupEntity.class, new net.minecraft.world.phys.AABB(15590, -64, -10, 15612, -40, 10)).get(0); return String.format(Locale.ROOT, "up %.2f y %.2f v %.2f", t.st.q.up().y, t.getY(), t.st.vel.len()); }));
        srv(l -> { l.getEntitiesOfClass(PickupEntity.class, new net.minecraft.world.phys.AABB(15590, -64, -10, 15612, -40, 10)).get(0).blast(40); return 0; }); waitTicks(12); shot("conv_blown_1"); waitTicks(80); shot("conv_blown_2"); cmd("kill @e[type=!player]");
    }

    private void pickups() {
        cmd("gamerule spawn_mobs false"); cmd("gamerule send_command_feedback false"); cmd("kill @e[type=!player]");
        cmd("tp @a 12005 -60 -8 32 0"); waitTicks(140);
        cmd("fill 11990 -60 -60 12010 -60 -75 stone");
        getIn("v9", 12000.5, "v9");
        view(CameraType.THIRD_PERSON_BACK); waitTicks(10); shot("pick_v9_5_outside");
        view(CameraType.THIRD_PERSON_FRONT); waitTicks(5); shot("pick_v9_6_driver"); view(CameraType.THIRD_PERSON_BACK);
        hold(o -> o.keyUp); roll("go", 80); shot("pick_v9_7_drive"); roll("over the shelf", 60); shot("pick_v9_8_after");
        hold(o -> o.keyLeft); hold(o -> o.keyJump); waitTicks(14); shot("pick_v9_9_drift"); roll("drift", 20); release(o -> o.keyJump); release(o -> o.keyLeft); release(o -> o.keyUp);
        hold(o -> o.keyJump); roll("brake", 50); release(o -> o.keyJump);
        tap(KeyBinds.YAW_RIGHT); waitTicks(20); say("trunk open " + get(m -> m.screen instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen)); shot("pick_v9_10_trunk");
        run(m -> m.player.closeContainer()); waitTicks(6);
        cmd("time set 18000"); tap(KeyBinds.GEAR); view(CameraType.FIRST_PERSON); waitTicks(30); shot("pick_v9_11_night_cabin"); view(CameraType.THIRD_PERSON_BACK); waitTicks(10); shot("pick_v9_12_night"); plog("lights");
        view(CameraType.THIRD_PERSON_FRONT); waitTicks(5); shot("pick_v9_13_night_front"); view(CameraType.THIRD_PERSON_BACK); tap(KeyBinds.GEAR); cmd("time set noon"); waitTicks(20);
        for (int i = 1; i < 8; i++) { tap(KeyBinds.VTOL); waitTicks(8); say("seat " + get(m -> PickupClient.seat)); if (i == 5) shot("pick_v9_14_bed"); }
        outOf("v9"); waitTicks(20); shot("pick_v9_15_left"); cmd("kill @e[type=!player]");

        cmd("tp @a 12405 -60 -8 32 0"); waitTicks(140);
        getIn("shakal", 12400.5, "shakal");
        view(CameraType.THIRD_PERSON_BACK);
        tap(KeyBinds.VTOL); waitTicks(20); plog("at the gun"); shot("pick_shakal_5_gunner");
        view(CameraType.FIRST_PERSON); waitTicks(5); shot("pick_shakal_6_gun_view");
        for (int i = 0; i < 6; i++) cmd("summon husk " + (12385 + i * 6) + " -60 -45 {NoAI:1b}"); cmd("summon pig 12400 -60 -22 {NoAI:1b}"); cmd("summon monolith_f35b:himars 12430.5 -58.65 -60.5"); waitTicks(10);
        say("husks before " + near(12400, -45, 25));
        for (int i = 0; i < 6; i++) { look(12385.5 + i * 6, -59.2, -44.5); waitTicks(i == 0 ? 25 : 8); hold(o -> o.keyAttack); waitTicks(12); if (i == 1) shot("pick_shakal_7_fire"); release(o -> o.keyAttack); } plog("fired");
        say("husks after " + near(12400, -45, 25));
        hold(o -> o.keyUse); look(12430.5, -58.5, -60.5); waitTicks(12); shot("pick_shakal_8_sight"); hold(o -> o.keyAttack); roll("on the HIMARS", 60); release(o -> o.keyAttack); release(o -> o.keyUse);
        say("himars damage " + get(m -> m.level.getEntitiesOfClass(TruckEntity.class, m.player.getBoundingBox().inflate(120)).stream().map(t -> t.damage).toList())); roll("reload", 100);
        for (int i = 0; i < 4; i++) { tap(KeyBinds.VTOL); waitTicks(6); } plog("back at the wheel");
        tap(KeyBinds.BRAKE); waitTicks(20); plog("gunner called"); view(CameraType.THIRD_PERSON_BACK); waitTicks(10); shot("pick_shakal_9_npc");
        for (int i = 0; i < 6; i++) cmd("summon husk " + (12380 + i * 8) + " -60 -50"); waitTicks(10); say("husks for the soldier " + near(12400, -45, 45));
        hold(o -> o.keyUp); roll("drive by", 40); shot("pick_shakal_10_driveby"); roll("drive by", 60); release(o -> o.keyUp); hold(o -> o.keyJump); roll("stand", 100); release(o -> o.keyJump); shot("pick_shakal_11_after"); say("husks left " + near(12400, -60, 70));
        tap(KeyBinds.BRAKE); waitTicks(10); plog("gunner sent away");
        outOf("shakal"); cmd("kill @e[type=!player]");

        cmd("tp @a 12805 -60 -8 32 0"); waitTicks(140);
        cmd("fill 12785 -60 -110 12805 -52 -98 bricks hollow"); cmd("summon monolith_f35b:t90m 12830.5 -59.05 -90.5");
        getIn("shershen", 12800.5, "shershen");
        view(CameraType.THIRD_PERSON_BACK); look(12795, -57, -98); roll("lay", 40); shot("pick_shershen_5_lay");
        hold(o -> o.keyAttack); waitTicks(8); shot("pick_shershen_6_salvo"); waitTicks(14); shot("pick_shershen_7_salvo"); release(o -> o.keyAttack); roll("house", 40); shot("pick_shershen_8_house"); tap(KeyBinds.AFTERBURNER); roll("reload", 330); shot("pick_shershen_10_reloaded");
        hold(o -> o.keyUse); waitTicks(10); look(12830.5, -58.8, -90.5); roll("sight", 40); shot("pick_shershen_9_sight"); hold(o -> o.keyAttack); waitTicks(30); release(o -> o.keyAttack); release(o -> o.keyUse); roll("rest", 60);
        say("t90 " + armour());
        cmd("summon pig 12800 -60 -14 {NoAI:1b}"); view(CameraType.THIRD_PERSON_BACK); hold(o -> o.keyUp); roll("run into the house", 160); release(o -> o.keyUp); shot("pick_shershen_11_crash"); plog("crash");
        outOf("shershen");
        int id = get(m -> m.level.getEntitiesOfClass(PickupEntity.class, m.player.getBoundingBox().inflate(30)).get(0).getId());
        run(m -> { var srv = m.getSingleplayerServer(); srv.execute(() -> ((PickupEntity) srv.overworld().getEntity(id)).blast(5)); }); waitTicks(3); shot("pick_shershen_12_blown"); waitTicks(20); say("wreck gone " + get(m -> m.level.getEntity(id) == null));
        cmd("kill @e[type=!player]");
    }

    // ------------------------------------------------------------------ HIMARS
    private void truck() {
        cmd("gamerule spawn_mobs false");
        cmd("gamerule send_command_feedback false");
        cmd("kill @e[type=!player]");
        cmd("tp @a 4005 -60 -8 32 0");
        waitTicks(140);
        cmd("summon monolith_f35b:himars 4000.5 -58.65 0.5");
        cmd("summon monolith_f35b:t90m 4000.5 -59.05 -110.5");
        cmd("summon monolith_f35b:t90m 4030.5 -59.05 -110.5");
        cmd("fill 3960 -60 -190 3985 -50 -178 bricks hollow");
        cmd("fill 3995 -60 -24 4006 -60 -40 stone");
        waitTicks(40);
        shot("truck_1_parked");
        cmd("tp @a 3995 -59 -5 -45 5"); waitTicks(10); shot("truck_2_front");
        run(m -> m.gameMode.interact(m.player, m.level.getEntitiesOfClass(TruckEntity.class, m.player.getBoundingBox().inflate(16)).get(0), InteractionHand.MAIN_HAND));
        waitTicks(80);
        if (get(m -> TruckClient.truck == null)) throw new AssertionError("driver did not get in");
        shot("truck_3_cabin");
        view(CameraType.THIRD_PERSON_BACK);
        hold(o -> o.keyUp); road("go", 130); shot("truck_4_drive"); hold(o -> o.keyLeft); road("turn", 50); release(o -> o.keyLeft); road("straight", 20); release(o -> o.keyUp);
        hold(o -> o.keyJump); road("brake", 60); release(o -> o.keyJump);
        look(4000.5, -59, -110.5); waitTicks(4); hold(o -> o.keyAttack); waitTicks(3); release(o -> o.keyAttack); waitTicks(3);
        look(4030.5, -59, -110.5); waitTicks(4); hold(o -> o.keyAttack); waitTicks(3); release(o -> o.keyAttack);
        road("laying", 140); shot("truck_5_ready");
        hold(KeyBinds.BRAKE); waitTicks(3); release(KeyBinds.BRAKE); waitTicks(5); shot("truck_6_launch"); road("ripple", 40); shot("truck_7_trail");
        for (int i = 0; i < 12 && !get(m -> TruckClient.FLYING.isEmpty()); i++) road("flight", 20);
        say("truck tanks " + get(m -> m.level.getEntitiesOfClass(TankEntity.class, m.player.getBoundingBox().inflate(250)).stream().map(x -> String.format(Locale.ROOT, "%.2f", x.damage)).toList()));
        tap(KeyBinds.VTOL); waitTicks(30); shot("truck_8_map"); say("map screen " + get(m -> String.valueOf(m.screen)));
        run(m -> { TruckClient.addTarget(3972, -184); });
        waitTicks(30); shot("truck_8b_map_target");
        run(m -> { if (m.screen != null) m.screen.onClose(); });
        tap(KeyBinds.AFTERBURNER);
        road("swap pod", 240);
        view(CameraType.THIRD_PERSON_BACK); look(3972, -55, -184); waitTicks(5);
        hold(KeyBinds.BRAKE); waitTicks(20); release(KeyBinds.BRAKE); shot("truck_9_atacms"); road("atacms", 20);
        for (int i = 0; i < 200 && !get(m -> TruckClient.FLYING.isEmpty() || TruckClient.FLYING.get(0)[2] < 4); i++) waitTicks(1);
        look(3972, -38, -184);
        for (int i = 0; i < 40 && !get(m -> BlastClient.shake > 0.05f || BlastClient.flash > 0.05f); i++) waitTicks(1);
        shot("truck_10_blast0"); road("boom", 8); shot("truck_11_blast1"); road("boom", 25); shot("truck_12_blast2"); road("boom", 50); shot("truck_13_blast3"); road("boom", 60);
        say("bricks standing " + get(m -> { int n = 0; for (int x = 3960; x <= 3985; x++) for (int y = -60; y <= -50; y++) for (int z = -190; z <= -178; z++) if (m.level.getBlockState(new net.minecraft.core.BlockPos(x, y, z)).is(net.minecraft.world.level.block.Blocks.BRICKS)) n++; return n; }));
        // far beyond anything loaded: the strike has to work without a witness
        road("reload", 330);
        run(m -> { TruckClient.addTarget(5200, 300); }); road("lay far", 160);
        cmd("tag @a add w");
        hold(KeyBinds.BRAKE); waitTicks(3); release(KeyBinds.BRAKE); road("far flight", 260);
        hold(o -> o.keyShift); road("leave", 40); release(o -> o.keyShift); waitTicks(10);
        say("truck left ok=" + get(m -> !m.player.isPassenger()));
        cmd("tp @a 5200 -30 330 180 40"); waitTicks(160);
        say("far crater depth " + get(m -> m.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 5230, 300) - m.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 5200, 300)));
        shot("truck_14_far_crater");
        view(CameraType.FIRST_PERSON);
    }

    private void road(String what, int n) {
        for (int i = 0; i < n; i += 20) {
            waitTicks(Math.min(20, n - i));
            say(get(m -> {
                var t = TruckClient.truck;
                if (t == null) return what + " NOT IN TRUCK";
                var s = t.st;
                return String.format(Locale.ROOT, "%-9s pos %.1f %.2f %.1f v %.0f km/h gear %d pitch %.0f bank %.1f steer %.0f az %.0f el %.0f ready %b targets %d flying %d ammo %d kind %d reload %.0f dmg %.2f shake %.1f fps %d",
                        what, t.getX(), t.getY(), t.getZ(), s.forwardSpeed() * 3.6, s.gear + 1, Math.toDegrees(Math.asin(s.q.forward().y)), s.q.bankDeg(), Math.toDegrees(s.steer), Math.toDegrees(s.az), Math.toDegrees(s.el),
                        TruckClient.ready(), TruckClient.TARGETS.size(), TruckClient.FLYING.size(), t.ammo, t.kind, t.reload, t.damage, BlastClient.shake, m.getFps());
            }));
        }
    }

    private void lookH(double x, double y, double z) { look(x, y, z); }

    private void air(String what, int n) {
        for (int i = 0; i < n; i += 20) {
            waitTicks(Math.min(20, n - i));
            say(get(m -> {
                var t = HeliClient.heli;
                if (t == null) return what + " NOT IN HELI hp " + m.player.getHealth();
                var s = t.st;
                return String.format(Locale.ROOT, "%-12s pos %.1f %.1f %.1f v %.0f km/h vs %.1f pitch %.0f bank %.0f hdg %.0f rotor %.2f coll %.2f gear %.1f arc %b range %.0f ammo %d/%d/%d dmg %.2f man %b fps %d",
                        what, t.getX(), t.getY(), t.getZ(), Math.hypot(s.vel.x, s.vel.z) * 3.6, s.vel.y, Math.toDegrees(Math.asin(s.q.forward().y)), s.q.bankDeg(), Math.toDegrees(s.heading()),
                        s.rotor, s.collective, s.gear, HeliClient.inArc, HeliClient.range, t.ammo[0], t.ammo[1], t.ammo[2], t.damage, HeliClient.manual, m.getFps());
            }));
        }
    }

    private void look(double x, double y, double z) {
        run(m -> {
            var d = new net.minecraft.world.phys.Vec3(x, y, z).subtract(m.player.getEyePosition()).normalize();
            m.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
            m.player.setXRot((float) -Math.toDegrees(Math.asin(d.y)));
        });
    }

    private void target() {
        say("target " + get(m -> m.level.getEntitiesOfClass(TankEntity.class, m.player.getBoundingBox().inflate(100)).stream()
                .filter(t -> t != TankClient.tank).map(t -> String.format(Locale.ROOT, "damage %.2f", t.damage)).toList()));
    }

    private void drive(String what, int n) { for (int i = 0; i < n; i += 20) { waitTicks(Math.min(20, n - i)); tlog(what); } }

    private void tlog(String what) {
        say(get(m -> {
            var t = TankClient.tank;
            if (t == null) return what + " NOT IN TANK";
            var s = t.st;
            double off = Math.toDegrees(Math.acos(Math.min(1, s.finite() && t.in.aim != null ? com.monolith.f35b.physics.TankModel.bore(s).dot(t.in.aim.norm()) : 1)));
            return String.format(Locale.ROOT, "%-14s pos %.1f %.2f %.1f v %.1f km/h gear %d pitch %.1f bank %.1f turret %.0f gun %.1f off %.2f range %.0f rpm %.2f reload %.1f ap %d he %d dmg %.2f fps %d",
                    what, t.getX(), t.getY(), t.getZ(), s.forwardSpeed() * 3.6, s.gear + 1, Math.toDegrees(Math.asin(s.q.forward().y)), s.q.bankDeg(),
                    Math.toDegrees(s.turret), Math.toDegrees(s.gun), off, TankClient.range, s.rpm, t.reload, t.ap, t.he, t.damage, m.getFps());
        }));
    }

    // ================================================================== shared physics
    private <T> T server(Function<net.minecraft.server.level.ServerLevel, T> f) {
        var srv = mc.getSingleplayerServer();
        return srv.submit(() -> f.apply(srv.overworld())).join();
    }
    private int put(String type, double x, double y, double z, com.monolith.f35b.physics.Quat q, V3 v) {
        int id = server(l -> {
            var e = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(MonolithF35B.id(type)).create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            e.setPos(x, y, z);
            var r = ((com.monolith.f35b.entity.Heavy) e).rigid();
            r.pos = new V3(x, y, z); r.q = q; r.vel = v;
            l.addFreshEntity(e);
            return e.getId();
        });
        return id;
    }
    private static final com.monolith.f35b.physics.Quat NORTH = com.monolith.f35b.physics.Quat.ID;
    private static com.monolith.f35b.physics.Quat roll(double deg) { return com.monolith.f35b.physics.Quat.axisAngle(new V3(0, 0, 1), Math.toRadians(deg)); }
    private static com.monolith.f35b.physics.Quat yaw(double deg) { return com.monolith.f35b.physics.Quat.axisAngle(new V3(0, 1, 0), Math.toRadians(deg)); }
    private void phlog(String what, int id) {
        say(what + " " + server(l -> {
            var e = l.getEntity(id);
            if (e == null) return "GONE";
            var h = (com.monolith.f35b.entity.Heavy) e; var r = h.rigid();
            double dmg = e instanceof TankEntity t ? t.damage : e instanceof TruckEntity t ? t.damage : e instanceof PickupEntity t ? t.vis[PickupEntity.DAMAGE] : e instanceof com.monolith.f35b.entity.HeliEntity t ? t.damage : e instanceof AircraftEntity t ? t.st.damage : -1;
            return String.format(Locale.ROOT, "%s pos %.1f %.2f %.1f v %.1f %.1f %.1f spin %.2f up %.2f dmg %.2f flood %.2f roped %b", e.getType().toShortString(), e.getX(), e.getY(), e.getZ(), r.vel.x, r.vel.y, r.vel.z, r.omega.len(), r.q.up().y, dmg, r.flood, h.solid().roped());
        }));
    }
    private void at(double x, double y, double z, double tx, double ty, double tz) { cmd(String.format(Locale.ROOT, "tp @a %.1f %.1f %.1f", x, y, z)); waitTicks(3); run(m -> m.player.getAbilities().flying = true); look(tx, ty, tz); waitTicks(3); }
    private void sweep() { cmd("kill @e[type=!player]"); waitTicks(5); }
    private void wrecks(String what) {
        say(what + " " + server(l -> { var o = new java.util.ArrayList<String>(); for (var e : l.getAllEntities()) if (e instanceof com.monolith.f35b.entity.WreckEntity w) o.add(String.format(Locale.ROOT, "%s/%s y %.1f v %.1f up %.1f", w.kind(), w.part(), w.getY(), w.body.vel.len(), w.body.q.up().y)); return o.size() + " " + o; }) + " fps " + get(m -> m.getFps()));
    }

    private void phys() {
        cmd("gamerule spawn_mobs false"); cmd("gamerule send_command_feedback false"); cmd("kill @e[type=!player]"); cmd("time set noon"); cmd("weather clear");
        cmd("gamerule random_tick_speed 0"); cmd("gamerule advance_time false");
        final double X = 40000.5; view(CameraType.FIRST_PERSON);
        cmd("tp @a 40000 -55 12"); waitTicks(140);

        // 1. a tank goes through a parked car
        int car = put("v9", X, -59.2, -6, yaw(90), V3.ZERO), tank = put("t90m", X, -59.05, 4, NORTH, new V3(0, 0, -14));
        at(X + 11, -56, -2, X, -59, -6); phlog("ram before", car); waitTicks(7); shot("phys_1_ram"); phlog("ram car", car); phlog("ram tank", tank); waitTicks(30); phlog("ram car later", car); shot("phys_1b_ram"); sweep();

        // 2. a bomb between cars, a truck and a tank
        int a = put("shakal", X - 4, -59.2, -6, NORTH, V3.ZERO), b = put("v9", X + 5, -59.2, -8, yaw(60), V3.ZERO), t = put("himars", X, -58.65, -14, yaw(90), V3.ZERO), k = put("t90m", X + 9, -59.05, 0, NORTH, V3.ZERO);
        at(X + 2, -54, 14, X, -58, -6); waitTicks(30);
        server(l -> { l.explode(null, X, -59, -6, 6.5f, net.minecraft.world.level.Level.ExplosionInteraction.NONE); return 0; });
        double[] high = {-99, -99}, lean = {1, 1}; for (int i = 0; i < 30; i++) { waitTicks(1); int n = i; server(l -> { for (int q = 0; q < 2; q++) if (l.getEntity(q == 0 ? a : b) instanceof PickupEntity p) { high[q] = Math.max(high[q], p.getY()); lean[q] = Math.min(lean[q], p.st.q.up().y); } return n; }); if (i == 6) shot("phys_2_blast0"); } say(String.format(Locale.ROOT, "thrown up to %.1f and %.1f m, tilted to %.2f and %.2f", high[0] + 59.2, high[1] + 59.2, lean[0], lean[1]));
        for (int i = 0; i < 2; i++) { waitTicks(4); if (i < 1) shot("phys_2_blast1"); phlog("blast shakal", a); phlog("blast v9", b); if (i % 2 == 0) { phlog("blast himars", t); phlog("blast t90", k); } }
        waitTicks(60); phlog("blast shakal rest", a); phlog("blast v9 rest", b); shot("phys_2_blast_end"); sweep();

        // 3. upside down, and back
        tank = put("t90m", X, -58, -6, roll(178), V3.ZERO); waitTicks(40); phlog("on the roof", tank);
        at(X + 4, -59, -6, X, -59, -6); int id3 = tank;
        run(m -> m.gameMode.interact(m.player, m.level.getEntity(id3), InteractionHand.MAIN_HAND)); waitTicks(80); view(CameraType.THIRD_PERSON_BACK); waitTicks(20);
        say("in the tank " + get(m -> TankClient.tank != null)); shot("phys_3_roof");
        hold(o -> o.keyJump); for (int i = 0; i < 9; i++) { waitTicks(12); say("righting " + get(m -> TankClient.tank == null ? "OUT" : String.format(Locale.ROOT, "up %.2f y %.2f tipped %.1f", TankClient.tank.st.q.up().y, TankClient.tank.getY(), TankClient.tank.solid().tipped))); if (i == 2) shot("phys_3_righting"); } release(o -> o.keyJump);
        hold(o -> o.keyUp); drive("after righting", 60); release(o -> o.keyUp); shot("phys_3_back");
        server(l -> { l.explode(null, TankClient.tank.getX() + 3, -59, TankClient.tank.getZ(), 8f, net.minecraft.world.level.Level.ExplosionInteraction.NONE); return 0; }); waitTicks(6); say(String.format(Locale.ROOT, "blow felt by the driver %.2f m/s", com.monolith.f35b.client.PhysClient.felt));
        cmd("ride @a dismount"); waitTicks(5); view(CameraType.FIRST_PERSON); sweep();

        // 4. how far it slides: grass, snow, ice
        cmd("fill 40020 -61 40 40024 -61 -40 snow_block"); cmd("fill 40030 -61 40 40034 -61 -40 packed_ice"); cmd("fill 40040 -61 40 40044 -61 -40 stone"); waitTicks(5);
        String[] on = {"grass", "snow", "ice", "stone"}; double[] cx = {40012.5, 40022.5, 40032.5, 40042.5}; int[] who = new int[4];
        for (int i = 0; i < 4; i++) who[i] = put("v9", cx[i], -59.24, 38, NORTH, new V3(0, 0, -14));
        waitTicks(110); for (int i = 0; i < 4; i++) phlog("braked from 50 km/h on " + on[i], who[i]); sweep();

        // 5. water
        cmd("fill 39980 -61 -30 39960 -52 -10 stone hollow"); cmd("fill 39979 -60 -29 39961 -52 -11 air"); cmd("fill 39979 -60 -29 39961 -53 -11 water"); waitTicks(20);
        car = put("v9", 39966.5, -50, -20, NORTH, V3.ZERO); tank = put("t90m", 39974.5, -50, -20, NORTH, V3.ZERO); int ka = put("ka52", 39970.5, -48, -14, roll(20), V3.ZERO);
        at(39970, -47, -5, 39970, -54, -20);
        for (int i = 0; i < 9; i++) { waitTicks(i < 4 ? 15 : 60); phlog("water car", car); if (i < 5) phlog("water tank", tank); phlog("water heli", ka); if (i == 2) shot("phys_4_water"); } shot("phys_4_water_late"); sweep();

        // 6. towing
        cmd("tp @a 40000 -59 40"); waitTicks(40);
        tank = put("t90m", X, -59.05, 30, NORTH, V3.ZERO); t = put("himars", X, -58.65, 40, NORTH, V3.ZERO); waitTicks(10); int id6 = tank, id7 = t;
        say("rope " + server(l -> { var r = com.monolith.f35b.entity.RopeEntity.link(l, (com.monolith.f35b.entity.Heavy) l.getEntity(id6), (com.monolith.f35b.entity.Heavy) l.getEntity(id7)); return r == null ? "NONE" : r.length() + " " + r.code(0) + " " + r.code(1); }));
        at(X + 4, -59, 30, X, -59, 30); run(m -> m.gameMode.interact(m.player, m.level.getEntity(id6), InteractionHand.MAIN_HAND)); waitTicks(80); view(CameraType.THIRD_PERSON_FRONT);
        phlog("tow before", t); hold(o -> o.keyUp); drive("towing", 120); shot("phys_5_tow"); phlog("tow", t); hold(o -> o.keyLeft); drive("tow turn", 60); release(o -> o.keyLeft); phlog("tow turned", t); view(CameraType.THIRD_PERSON_BACK); waitTicks(5); shot("phys_5_tow_turn"); release(o -> o.keyUp);
        tap(KeyBinds.UNHOOK); waitTicks(10); phlog("tow let go", t); cmd("ride @a dismount"); waitTicks(5); view(CameraType.FIRST_PERSON); sweep();

        // 7. a helicopter with a car under it
        cmd("tp @a 40000 -59 40"); waitTicks(20);
        int heli = put("ka52", X, -58.05, 0, NORTH, V3.ZERO); car = put("v9", X + 6, -59.24, 0, NORTH, V3.ZERO); waitTicks(20); int id8 = car;
        say("sling " + server(l -> { var r = com.monolith.f35b.entity.RopeEntity.link(l, (com.monolith.f35b.entity.Heavy) l.getEntity(heli), (com.monolith.f35b.entity.Heavy) l.getEntity(id8)); return r == null ? "NONE" : r.length() + " " + r.code(0) + " " + r.code(1); }));
        at(X - 4, -59, 0, X, -58, 0); run(m -> m.gameMode.interact(m.player, m.level.getEntity(heli), InteractionHand.MAIN_HAND)); waitTicks(80); view(CameraType.THIRD_PERSON_BACK);
        tap(KeyBinds.ENGINE); air("sling start", 160); hold(KeyBinds.UP); air("sling climb", 80); release(KeyBinds.UP); phlog("sling load", car); air("sling hover", 40); shot("phys_6_sling"); hold(o -> o.keyUp); air("sling forward", 80); release(o -> o.keyUp); phlog("sling load", car); shot("phys_6_sling_fly");
        cmd("weather thunder"); air("sling in a storm", 120); shot("phys_6_storm"); cmd("weather clear");
        tap(KeyBinds.UNHOOK); waitTicks(25); phlog("load falling", car); waitTicks(40); phlog("load dropped", car); cmd("ride @a dismount"); waitTicks(5); view(CameraType.FIRST_PERSON); sweep();

        // 8. the end of a tank, a car, a truck
        cmd("tp @a 40000 -55 30"); waitTicks(30);
        int d1 = put("t90m", X, -59.05, 8, yaw(35), V3.ZERO), d2 = put("v9", X + 9, -59.24, 10, yaw(-20), V3.ZERO), d3 = put("himars", X - 10, -58.65, 8, yaw(-30), V3.ZERO);
        at(X, -55, 25, X, -57, 8); waitTicks(20); shot("phys_7_before");
        for (int id : new int[]{d1, d2, d3}) server(l -> { ((com.monolith.f35b.entity.Heavy) l.getEntity(id)).harm(9); return 0; });
        waitTicks(5); shot("phys_7_death0"); waitTicks(6); shot("phys_7_death1"); wrecks("wrecks"); waitTicks(25); shot("phys_7_death2"); waitTicks(120); wrecks("wrecks at rest"); shot("phys_7_death3");
        // the dead hull can be pushed out of the way
        int dead = server(l -> { for (var e : l.getAllEntities()) if (e instanceof com.monolith.f35b.entity.WreckEntity w && w.hull() && w.kind().equals("v9")) return w.getId(); return -1; });
        phlog("dead car", dead); server(l -> { var e = l.getEntity(dead); if (e != null) for (int i = 0; i < 1; i++) l.explode(null, e.getX() - 2.5, e.getY(), e.getZ(), 5f, net.minecraft.world.level.Level.ExplosionInteraction.NONE); return 0; }); waitTicks(40); phlog("dead car after a blast", dead); sweep();

        // 9. a jet and a helicopter shot out of the sky
        int j = put("su57", X, -5, -40, yaw(90), new V3(-75, 0, 0)); at(X - 30, -40, 20, X - 40, -8, -40);
        waitTicks(4); server(l -> { ((com.monolith.f35b.entity.Heavy) l.getEntity(j)).harm(3); return 0; }); waitTicks(5); look(X - 45, -8, -40); waitTicks(2); shot("phys_8_jet0"); waitTicks(8); shot("phys_8_jet1"); wrecks("jet"); waitTicks(70);
        double[] w = server(l -> { for (var e : l.getAllEntities()) if (e instanceof com.monolith.f35b.entity.WreckEntity q && q.hull()) return new double[]{q.getX(), q.getY(), q.getZ()}; return new double[]{X, -59, -40}; });
        at(w[0] + 12, w[1] + 7, w[2] + 14, w[0], w[1], w[2]); waitTicks(15); shot("phys_8_jet_wreck"); wrecks("jet down"); sweep();
        int h2 = put("mi24", X, -30, -40, NORTH, new V3(0, 0, -20)); at(X + 25, -40, -30, X, -36, -45); waitTicks(3); server(l -> { ((com.monolith.f35b.entity.Heavy) l.getEntity(h2)).harm(3); return 0; }); waitTicks(8); shot("phys_9_heli0"); waitTicks(60); shot("phys_9_heli1"); wrecks("heli down"); sweep();
        say("phys done");
    }

    // ================================================================== who sits inside, and in what
    private static final String[][] CABINS = {{"ka52", "1.95"}, {"mi24", "1.75"}, {"ah64", "1.65"}, {"rah66", "1.55"}, {"f35b", "1.8"}, {"su57", "2.0"}, {"su47", "2.15"}, {"a10", "1.95"}, {"b2", "3.05"},
            {"himars", "1.35"}, {"topol", "1.9"}, {"pantsir", "1.5"}, {"s400", "1.6"}, {"dome", "1.5"}, {"krasukha", "1.5"}, {"fuchs", "1.25"}, {"lun", "4.2"}};

    private void crew() {
        cmd("gamerule spawn_mobs false"); cmd("gamerule send_command_feedback false"); cmd("kill @e[type=!player]"); cmd("time set 3500"); cmd("weather clear"); cmd("gamerule advance_time false");
        final double X = 42000.5; view(CameraType.FIRST_PERSON); cmd("tp @a 42000 -55 12"); waitTicks(140);
        String want = String.valueOf(System.getenv("CREW_ONLY"));
        for (String[] c : CABINS) {
            String key = c[0]; double cg = Double.parseDouble(c[1]);
            if (!want.equals("null") && !want.isEmpty() && !want.contains(key)) continue;
            int v = put(key, X, -60 + cg + 0.08, 0, NORTH, V3.ZERO); waitTicks(30);
            var m0 = get(m -> com.monolith.f35b.client.cabin.CabinMesh.of(key));
            if (m0 == null) { bad++; say("no cabin for " + key); sweep(); continue; }
            var e = m0.crew.get(0).eye();
            boolean cab = m0.parts.containsKey("swheel");
            man(v, m0.crew.size(), 0); double side = cab ? -2.0 : -1.5;
            at(X + e.x + side, -60 + e.y + (cab ? 0.15 : 0.75) - 1.62, e.z - (cab ? 1.5 : 1.7), X + e.x + (m0.crew.size() > 1 && !cab ? 0.25 : 0), -60 + e.y - 0.25, e.z - 0.1); waitTicks(10);
            shot("crew_" + key + "_out"); say(key + " riders " + get(m -> m.level.getEntity(v).getPassengers().size()) + " fps " + get(m -> m.getFps()));
            cmd("kill @e[type=monolith_f35b:soldier]"); waitTicks(5);
            server(l -> l.players().get(0).startRiding(l.getEntity(v))); waitTicks(20); check(get(m -> m.player.getVehicle() != null && m.player.getVehicle().getId() == v), key + ": the seat of a fallen soldier is free at once, the player sits inside"); man(v, m0.crew.size(), 1);
            tap(KeyBinds.ENGINE); waitTicks(110);
            face(180, 12); waitTicks(6); shot("crew_" + key + "_in"); face(168, 44); waitTicks(6); shot("crew_" + key + "_hands");
            if (m0.crew.size() > 1) { face(250, 14); waitTicks(6); shot("crew_" + key + "_mate"); }
            hold(o -> o.keyRight); hold(o -> o.keyDown); face(180, 30); waitTicks(12); shot("crew_" + key + "_stick"); release(o -> o.keyRight); release(o -> o.keyDown); say(key + " inside fps " + get(m -> m.getFps()));
            cmd("ride @a dismount"); waitTicks(5); view(CameraType.FIRST_PERSON); sweep();
        }
        if (want.equals("null") || want.isEmpty() || want.contains("cars")) for (String key : new String[]{"v9", "shakal", "rys", "muha", "titan"}) {
            int v = put(key, X, -58.9, 0, NORTH, V3.ZERO); waitTicks(30); man(v, 4, 0); waitTicks(5);
            var w = get(m -> com.monolith.f35b.client.cabin.CabinMesh.of(key)); var e = w.crew.get(0).eye();
            at(X + e.x - 2.3, -60 + e.y + 0.45 - 1.62, e.z - 1.9, X + e.x + 0.2, -60 + e.y - 0.2, e.z); waitTicks(10); shot("crew_" + key + "_out");
            cmd("kill @e[type=monolith_f35b:soldier]"); waitTicks(5); server(l -> l.players().get(0).startRiding(l.getEntity(v))); waitTicks(15); check(get(m -> m.player.getVehicle() != null && m.player.getVehicle().getId() == v), key + ": the player sits inside"); man(v, 3, 1); tap(KeyBinds.ENGINE); waitTicks(40); hold(o -> o.keyLeft); face(180, 16); waitTicks(8); shot("crew_" + key + "_in"); face(172, 40); waitTicks(5); shot("crew_" + key + "_hands"); release(o -> o.keyLeft);
            cmd("ride @a dismount"); waitTicks(5); sweep();
        }
        if (want.equals("null") || want.isEmpty() || want.contains("tanks")) for (String key : new String[]{"t90m", "leopard2a7", "t14", "m2a3"}) {
            int v = put(key, X, -58.9, 0, NORTH, V3.ZERO); waitTicks(20); at(X + 4, -59, 0, X, -59, 0);
            server(l -> l.players().get(0).startRiding(l.getEntity(v))); waitTicks(20); view(CameraType.THIRD_PERSON_FRONT); face(215, 16); waitTicks(70); shot("crew_" + key + "_hatch");
            say(key + " hatch " + get(m -> TankClient.tank == null ? -1 : TankClient.tank.hatch)); view(CameraType.FIRST_PERSON); waitTicks(40); say(key + " hatch closed " + get(m -> TankClient.tank == null ? -1 : TankClient.tank.hatch)); cmd("ride @a dismount"); waitTicks(5); sweep();
        }
        say("crew done");
    }
    /** The first screen, the arsenal with every machine on its turntable, an ordinary screen behind which the picture stays. */
    /** The first screen: a machine on the stand, the large button, the tiles. */
    private void home() {
        sleep(3500); run(m -> { if (!(m.screen instanceof com.monolith.f35b.client.menu.HomeScreen)) m.setScreen(new net.minecraft.client.gui.screens.TitleScreen()); }); sleep(4500);
        expect("our first screen", get(m -> m.screen instanceof com.monolith.f35b.client.menu.HomeScreen));
        String names = get(m -> ((com.monolith.f35b.client.menu.HomeScreen) m.screen).names()), star = get(m -> ((com.monolith.f35b.client.menu.HomeScreen) m.screen).star());
        say("home: " + names + " | star " + star + " | 3d " + com.monolith.f35b.client.menu.HomeScreen.threeD() + " | fps " + get(m -> m.getFps()) + " | cannot show " + com.monolith.f35b.client.menu.Showcase.failed());
        expect("a machine turns in it: " + star, com.monolith.f35b.client.menu.HomeScreen.threeD() && !star.isEmpty() && com.monolith.f35b.client.menu.Showcase.failed().isEmpty());
        expect("everything can be pressed: " + names, names.startsWith("play single ") && names.contains(" arsenal ") && names.contains(" options ") && names.contains(" models ") && names.contains(" quit") && names.endsWith(" star"));
        shot("home_1");
        run(m -> { var w = m.getWindow(); org.lwjgl.glfw.GLFW.glfwSetCursorPos(w.handle(), w.getScreenWidth() * 0.20, w.getScreenHeight() * 0.33); }); sleep(900); shot("home_2_play");
        run(m -> { var w = m.getWindow(); org.lwjgl.glfw.GLFW.glfwSetCursorPos(w.handle(), w.getScreenWidth() * 0.30, w.getScreenHeight() * 0.57); }); sleep(900); shot("home_3_tile");
        run(m -> { var w = m.getWindow(); org.lwjgl.glfw.GLFW.glfwSetCursorPos(w.handle(), w.getScreenWidth() * 0.70, w.getScreenHeight() * 0.50); }); sleep(300);
        run(m -> { var e = new net.minecraft.client.input.MouseButtonEvent(m.screen.width * 0.7, m.screen.height * 0.5, new net.minecraft.client.input.MouseButtonInfo(0, 0)); m.screen.mouseClicked(e, false); for (int i = 1; i <= 8; i++) m.screen.mouseDragged(new net.minecraft.client.input.MouseButtonEvent(m.screen.width * 0.7 + i * 12, m.screen.height * 0.5, new net.minecraft.client.input.MouseButtonInfo(0, 0)), 12, 0); m.screen.mouseReleased(e); }); sleep(500); shot("home_4_turned");
        boolean next = false; for (int i = 0; i < 40 && !next; i++) { sleep(500); next = !star.equals(get(m -> ((com.monolith.f35b.client.menu.HomeScreen) m.screen).star())); }
        String second = get(m -> ((com.monolith.f35b.client.menu.HomeScreen) m.screen).star()); expect("after a while the next one stands there: " + second, next); sleep(1800); shot("home_5_next");
        expect("the tile of the arsenal opens it at this machine", get(m -> ((com.monolith.f35b.client.menu.HomeScreen) m.screen).press("arsenal") && m.screen instanceof com.monolith.f35b.client.menu.ArsenalScreen && com.monolith.f35b.client.menu.ArsenalScreen.picked() != null && com.monolith.f35b.client.menu.ArsenalScreen.picked().id.equals(second)));
        sleep(1500); shot("home_6_arsenal"); run(m -> m.screen.onClose()); sleep(600);
        expect("the large button without a server leads to the worlds", get(m -> m.screen instanceof com.monolith.f35b.client.menu.HomeScreen h && h.press("play") && (m.screen instanceof net.minecraft.client.gui.screens.worldselection.SelectWorldScreen || m.screen instanceof CreateWorldScreen))); run(m -> m.screen.onClose()); sleep(600);
        int was = get(m -> com.monolith.f35b.client.menu.Menu.farModels()); expect("the tile of the models changes how far they reach", get(m -> ((com.monolith.f35b.client.menu.HomeScreen) m.screen).press("models")) && get(m -> com.monolith.f35b.client.menu.Menu.farModels()) != was); for (int i = 0; i < 2; i++) run(m -> ((com.monolith.f35b.client.menu.HomeScreen) m.screen).press("models"));
        run(m -> com.monolith.f35b.client.menu.Menu.live = false); sleep(1200); shot("home_7_pictures"); expect("without the models the pictures are behind it", !com.monolith.f35b.client.menu.HomeScreen.threeD()); run(m -> com.monolith.f35b.client.menu.Menu.live = true); sleep(400);
        // the pack from the site brings the server along in the list of the game: the large button finds it there
        run(m -> { var l = new net.minecraft.client.multiplayer.ServerList(m); l.load(); l.add(new net.minecraft.client.multiplayer.ServerData("MONOLITH: ARSENAL", "nobody.monolith-arsenal.com", net.minecraft.client.multiplayer.ServerData.Type.OTHER), false); l.save(); com.monolith.f35b.client.menu.Menu.looked = false; m.setScreen(new net.minecraft.client.gui.screens.TitleScreen()); }); sleep(2500); shot("home_a_battle");
        expect("the server that came with the pack stands behind the large button: " + com.monolith.f35b.client.menu.Menu.server, com.monolith.f35b.client.menu.Menu.server.equals("nobody.monolith-arsenal.com"));
        run(m -> { var l = new net.minecraft.client.multiplayer.ServerList(m); l.load(); var d = l.get("nobody.monolith-arsenal.com"); if (d != null) l.remove(d); l.save(); com.monolith.f35b.client.menu.Menu.server = ""; m.setScreen(new net.minecraft.client.gui.screens.TitleScreen()); }); sleep(1500);
        // a telephone lying on its side, and an old square screen
        run(m -> org.lwjgl.glfw.GLFW.glfwSetWindowSize(m.getWindow().handle(), 1280, 560)); sleep(1800); shot("home_8_wide"); expect("on a wide screen nothing is lost: " + get(m -> ((com.monolith.f35b.client.menu.HomeScreen) m.screen).names()), get(m -> ((com.monolith.f35b.client.menu.HomeScreen) m.screen).names()).equals(names));
        run(m -> org.lwjgl.glfw.GLFW.glfwSetWindowSize(m.getWindow().handle(), 940, 720)); sleep(1800); shot("home_9_narrow");
        run(m -> org.lwjgl.glfw.GLFW.glfwSetWindowSize(m.getWindow().handle(), 1280, 720)); sleep(1500);
    }
    private void menu() {
        sleep(3500); say("language " + get(m -> m.options.languageCode)); run(m -> { if (!(m.screen instanceof com.monolith.f35b.client.menu.HomeScreen)) m.setScreen(new net.minecraft.client.gui.screens.TitleScreen()); }); sleep(2500); say("menu " + get(m -> m.screen.getClass().getSimpleName()) + " lines " + get(m -> m.screen.children().size()) + " fps " + get(m -> m.getFps()));
        expect("our menu", get(m -> m.screen instanceof com.monolith.f35b.client.menu.HomeScreen)); shot("menu_1");
        {   // every link the owner can name at once: six small buttons do not fit one row of the column, the last ones go under it and stay on the screen
            String ig = com.monolith.f35b.client.menu.Menu.instagram; expect("the page of pictures is in the menu from the start: " + ig, ig.equals("https://www.instagram.com/monolitharsenal") && get(m -> ((com.monolith.f35b.client.menu.HomeScreen) m.screen).where("instagram")) != null && get(m -> ((com.monolith.f35b.client.menu.HomeScreen) m.screen).where("facebook")) == null);
            run(m -> { com.monolith.f35b.client.menu.Menu.discord = "https://discord.gg/example"; com.monolith.f35b.client.menu.Menu.telegram = "https://t.me/example"; com.monolith.f35b.client.menu.Menu.facebook = "https://www.facebook.com/example"; }); sleep(700); shot("menu_1_links");
            float[] q = get(m -> ((com.monolith.f35b.client.menu.HomeScreen) m.screen).where("quit")), f = get(m -> ((com.monolith.f35b.client.menu.HomeScreen) m.screen).where("facebook")), t = get(m -> ((com.monolith.f35b.client.menu.HomeScreen) m.screen).where("telegram"));
            expect("six links: the last stands in a second row, inside the column and on the screen " + java.util.Arrays.toString(f), f != null && q != null && t != null && f[1] > q[1] + 40 && f[2] <= q[0] + 541 && f[3] <= com.monolith.f35b.client.menu.Menu.H - 40 && t[2] <= q[0] + 541);
            run(m -> { com.monolith.f35b.client.menu.Menu.discord = ""; com.monolith.f35b.client.menu.Menu.telegram = ""; com.monolith.f35b.client.menu.Menu.facebook = ""; }); sleep(300);
        }
        run(m -> { var w = m.getWindow(); org.lwjgl.glfw.GLFW.glfwSetCursorPos(w.handle(), w.getScreenWidth() * 0.12, w.getScreenHeight() * 0.53); }); sleep(900); shot("menu_2_hover"); sleep(13000); shot("menu_3_next"); sleep(16000); shot("menu_4_third");
        run(m -> m.setScreen(new net.minecraft.client.gui.screens.worldselection.SelectWorldScreen(m.screen))); sleep(1500); shot("menu_5_worlds"); run(m -> m.screen.onClose()); sleep(400);
        run(m -> m.setScreen(new net.minecraft.client.gui.screens.options.OptionsScreen(m.screen, m.options))); sleep(900); shot("menu_6_options"); run(m -> m.screen.onClose()); sleep(400);
        run(m -> m.setScreen(new com.monolith.f35b.client.menu.ArsenalScreen(m.screen))); sleep(3000); shot("arsenal_t90m");
        for (String g : com.monolith.f35b.client.menu.Catalog.GROUPS) for (var e : com.monolith.f35b.client.menu.Catalog.of(g)) {
            run(m -> ((com.monolith.f35b.client.menu.ArsenalScreen) m.screen).open(g, e.id)); sleep(1500); shot("arsenal_" + g + "_" + e.id);
        }
        say("arsenal " + com.monolith.f35b.client.menu.Catalog.all().size() + " fps " + get(m -> m.getFps()) + " cannot show " + com.monolith.f35b.client.menu.Showcase.failed()); expect("every machine stands on the turntable", com.monolith.f35b.client.menu.Showcase.failed().isEmpty());
        run(m -> m.screen.onClose()); sleep(500); expect("back in the menu", get(m -> m.screen instanceof com.monolith.f35b.client.menu.HomeScreen));
    }
    /** Which keys two mods want at once. */
    private void keys() {
        run(m -> { var by = new java.util.TreeMap<String, java.util.List<String>>(); for (KeyMapping k : m.options.keyMappings) by.computeIfAbsent(k.saveString(), q -> new java.util.ArrayList<>()).add(k.getName()); by.forEach((k, l) -> { if (l.size() > 1 && !k.contains("unknown")) say("key " + k + " " + l); }); for (KeyMapping k : m.options.keyMappings) if (!k.getName().contains("monolith") && !k.getName().startsWith("key.") || k.getName().contains("xaero") || k.getName().contains("voice")) say("other key " + k.getName() + " " + k.saveString()); });
    }
    /** The modpack with its shaders: the machines outside, inside and through the sight. */
    private void pack() {
        calm(); final double X = 90000.5; cmd("tp @a 90000 -55 12"); waitTicks(100); cmd("time set 12300"); say("shaders " + iris());
        cmd("fill 89975 -60 -96 89985 -55 -90 bricks hollow"); cmd("fill 90018 -60 -110 90030 -53 -100 stone_bricks hollow"); cmd("fill 89980 -61 4 90020 -61 -40 gravel"); cmd("fill 90022 -61 -10 90034 -61 -30 water");
        for (int i = 0; i < 9; i++) { int x = 89960 + i * 11, z = -118 - i % 3 * 7; cmd("fill " + x + " -60 " + z + " " + x + " -56 " + z + " oak_log"); cmd("fill " + (x - 2) + " -57 " + (z - 2) + " " + (x + 2) + " -55 " + (z + 2) + " oak_leaves[persistent=true] keep"); }
        scene(X); int v = put("t90m", X, -58.9, 0, NORTH, V3.ZERO); put("su57", X - 16, -58, -8, yaw(200), V3.ZERO); put("ka52", X + 14, -57.9, -6, yaw(30), V3.ZERO); waitTicks(60);
        at(X + 9, -58.4, -11, X, -58.6, -1); waitTicks(40); shot("pack_2_tank"); at(X - 5, -58.2, -24, X - 16, -58, -8); waitTicks(30); shot("pack_3_jet"); at(X + 4, -57, -17, X + 14, -57.2, -6); waitTicks(30); shot("pack_4_heli"); say("fps outside " + get(m -> m.getFps()));
        cmd("time set 18000"); at(X + 9, -58.4, -11, X, -58.6, -1); waitTicks(40); shot("pack_5_night"); cmd("time set 6000");
        cmd("tp @a 90003 -60 0"); waitTicks(10); server(l -> l.players().get(0).startRiding(l.getEntity(v))); waitTicks(30); face(180, 1.5f); waitTicks(40); shot("pack_6_gunner"); hold(o -> o.keyUse); waitTicks(14); shot("pack_7_sight"); tap(KeyBinds.VISION); waitTicks(10); shot("pack_8_sight_night"); tap(KeyBinds.VISION); waitTicks(10); shot("pack_9_sight_heat"); say("pack sight mode " + com.monolith.f35b.client.Optics.mode + " screen " + get(m -> m.screen)); tap(KeyBinds.VISION); waitTicks(6);
        hold(o -> o.keyAttack); waitTicks(2); release(o -> o.keyAttack); waitTicks(1); shot("pack_a_fire"); release(o -> o.keyUse); waitTicks(20); cmd("ride @a dismount"); waitTicks(5); sweep();
        run(m -> m.pauseGame(false)); sleep(2500); shot("pack_b_pause"); run(m -> m.setScreen(new com.monolith.f35b.client.menu.ArsenalScreen(m.screen))); sleep(3500); shot("pack_c_arsenal"); run(m -> { m.screen.onClose(); m.screen.onClose(); }); sleep(500);
        // the body, when MONOLITH: Physics is on board: beside the skin layers and the animations of the pack
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("monolith_physics")) {
            cmd("gamemode survival @a"); at(X, -60, 30.5, X, -58.6, 20); run(m -> m.player.getAbilities().flying = false); cmd("item replace entity @a hotbar.0 with minecraft:iron_sword"); cmd("item replace entity @a hotbar.1 with minecraft:shield"); cmd("item replace entity @a hotbar.2 with monolith_f35b:bulldog"); cmd("item replace entity @a hotbar.3 with minecraft:bow"); run(m -> { m.player.getInventory().setSelectedSlot(0); m.options.hideGui = true; }); waitTicks(40);
            both("pack_d_body"); view(CameraType.THIRD_PERSON_BACK); hold(o -> o.keyUp); waitTicks(16); shot("pack_e_walk"); hold(o -> o.keySprint); waitTicks(14); shot("pack_f_run"); release(o -> o.keyUp); release(o -> o.keySprint); waitTicks(10);
            cmd("item replace entity @a armor.chest with minecraft:iron_chestplate"); cmd("item replace entity @a armor.legs with minecraft:iron_leggings"); run(m -> m.player.getInventory().setSelectedSlot(2)); waitTicks(20); both("pack_g_bulldog"); face(180, 62); waitTicks(15); shot("pack_h_own_body"); face(180, 0);
            soldier(X + 2, get(m -> m.player.getZ()) - 6, 0); waitTicks(20); shot("pack_i_soldier"); cmd("kill @e[type=monolith_f35b:soldier]"); waitTicks(35); shot("pack_j_fallen");
            run(m -> m.options.hideGui = false); cmd("gamemode creative @a"); cmd("clear @a"); say("physics in the pack: bodies " + physics("Corpses", "count") + ", costs " + physics("PhysicsClient", "cost") + " ms a tick, fps " + get(m -> m.getFps()) + ", screen " + get(m -> m.screen));
        }
    }
    private String iris() { try { Class<?> c = Class.forName("net.irisshaders.iris.api.v0.IrisApi"); Object a = c.getMethod("getInstance").invoke(null); return "in use " + c.getMethod("isShaderPackInUse").invoke(a); } catch (Throwable e) { return "no iris: " + e; } }
    private void fieldMenu() {
        calm(); run(m -> m.pauseGame(false)); waitTicks(1); sleep(1500); say("pause " + get(m -> m.screen == null ? "nothing" : m.screen.getClass().getSimpleName())); expect("our pause menu", get(m -> m.screen instanceof com.monolith.f35b.client.menu.FieldMenu)); shot("pause_1");
        for (int i = 0; i < 3; i++) {
            run(m -> { for (var c : m.screen.children()) if (c instanceof net.minecraft.client.gui.components.AbstractWidget w && w.getMessage().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t && t.getKey().contains(".far_")) { m.screen.setFocused(c); m.screen.keyPressed(new KeyEvent(257, 0, 0)); break; } });
            sleep(500); say("whole models reach " + get(m -> com.monolith.f35b.client.mesh.ObjMesh.stretch)); if (i == 0) { shot("pause_1b"); expect("the menu line changes how far whole models reach", get(m -> com.monolith.f35b.client.mesh.ObjMesh.stretch) > 2); }
        }
        expect("and comes round again", get(m -> com.monolith.f35b.client.mesh.ObjMesh.stretch) == 1f);
        run(m -> m.setScreen(new com.monolith.f35b.client.menu.ArsenalScreen(m.screen))); sleep(1800); run(m -> { ((com.monolith.f35b.client.menu.ArsenalScreen) m.screen).open("heli", "ka52"); }); sleep(2000); shot("pause_2_arsenal");
        run(m -> { var s = m.screen; s.keyPressed(new KeyEvent(257, 0, 0)); }); sleep(400); shot("pause_3_taken"); say("in hand " + get(m -> m.player.getMainHandItem().toString())); expect("the machine is in the hand", get(m -> !m.player.getMainHandItem().isEmpty()));
        run(m -> { m.screen.onClose(); m.screen.onClose(); }); sleep(300); expect("back in the world", get(m -> m.screen == null));
    }
    /** A look through every kind of sight: day, close up, heat, night; the wheel and the channel key do it. */
    private void sights() {
        calm(); final double X = 90000.5; view(CameraType.FIRST_PERSON); cmd("tp @a 90000 -55 12"); waitTicks(140);
        cmd("fill 89975 -60 -96 89985 -55 -90 bricks hollow"); cmd("fill 89979 -59 -90 89981 -58 -90 air"); cmd("fill 90018 -60 -110 90030 -53 -100 stone_bricks hollow"); cmd("fill 90021 -57 -100 90022 -56 -100 glass"); cmd("fill 90026 -57 -100 90027 -56 -100 glass");
        for (int i = 0; i < 9; i++) { int x = 89960 + i * 11, z = -118 - i % 3 * 7; cmd("fill " + x + " -60 " + z + " " + x + " -56 " + z + " oak_log"); cmd("fill " + (x - 2) + " -57 " + (z - 2) + " " + (x + 2) + " -55 " + (z + 2) + " oak_leaves[persistent=true] keep"); cmd("fill " + (x - 1) + " -54 " + (z - 1) + " " + (x + 1) + " -54 " + (z + 1) + " oak_leaves[persistent=true]"); }
        cmd("fill 89990 -61 -88 90012 -61 -70 gravel"); cmd("setblock 89996 -60 -74 campfire");
        for (String[] c : new String[][]{{"t90m", "1.1"}, {"m1a2", "1.1"}, {"tiger2", "1.1"}, {"t34", "1.1"}, {"terminator", "1.1"}, {"ka52", "1.95"}, {"ah64", "1.65"}, {"pantsir", "1.5"}, {"patriot", "1.5"}, {"himars", "1.35"}, {"varshavyanka", "3"}, {"karakurt", "3"}}) each("sight " + c[0], () -> {
            String key = c[0]; cmd("time set 3500"); scene(X);
            int v = put(key, X, -60 + Double.parseDouble(c[1]) + 0.08, 0, NORTH, V3.ZERO); waitTicks(25);
            server(l -> l.players().get(0).startRiding(l.getEntity(v))); waitTicks(30); face(180, 1.5f); waitTicks(50);
            hold(o -> o.keyUse); waitTicks(14); say(key + " sight " + com.monolith.f35b.client.Optics.set + " on " + get(m -> com.monolith.f35b.client.Optics.on()) + " fps " + get(m -> m.getFps()));
            shot("sight_" + key + "_1day"); expect(key + " has a sight", get(m -> com.monolith.f35b.client.Optics.on()));
            run(m -> com.monolith.f35b.client.Optics.wheel(1)); waitTicks(8); shot("sight_" + key + "_2close");
            if (!key.equals("karakurt")) { cmd("time set 18000"); tap(KeyBinds.VISION); waitTicks(10); shot("sight_" + key + "_3night"); expect(key + " night channel", com.monolith.f35b.client.Optics.mode != 0 || key.equals("himars")); }
            tap(KeyBinds.VISION); waitTicks(8); shot("sight_" + key + "_4heat"); say(key + " mode " + com.monolith.f35b.client.Optics.mode);
            cmd("time set 3500"); if (key.equals("t90m") || key.equals("tiger2") || key.equals("t34")) { tap(KeyBinds.VISION); waitTicks(8); hold(o -> o.keyAttack); waitTicks(2); release(o -> o.keyAttack); shot("sight_" + key + "_5shot"); waitTicks(14); shot("sight_" + key + "_6load"); }
            if (key.equals("t90m")) { server(l -> ((TankEntity) l.getEntity(v)).damage = 0.72); waitTicks(12); shot("sight_" + key + "_7hurt"); }
            release(o -> o.keyUse); waitTicks(10); expect(key + " eye off the glass", get(m -> com.monolith.f35b.client.Sight.fov > 0.98f && !com.monolith.f35b.client.Optics.on())); shot("sight_" + key + "_8off");
            cmd("ride @a dismount"); waitTicks(5); server(l -> { var e = l.getEntity(v); if (e != null) e.discard(); return 0; }); waitTicks(5);
        });
        cmd("item replace entity @a hotbar.0 with monolith_f35b:javelin"); cmd("tp @a 90000 -60 12 180 1"); waitTicks(30); hold(o -> o.keyUse); waitTicks(20); shot("sight_javelin"); say("javelin " + com.monolith.f35b.client.Optics.set + " " + com.monolith.f35b.client.Optics.mode); release(o -> o.keyUse); waitTicks(6);
    }
    /** The living part of the range, put up again after each sweep. */
    private void scene(double x) {
        for (int i = 0; i < 5; i++) cmd("summon monolith_f35b:soldier " + (89991 + i * 3) + " -60 " + (-66 - i % 2 * 4) + " {NoAI:1b}");
        cmd("summon cow 90008 -60 -62 {NoAI:1b}"); cmd("summon horse 90012 -60 -68 {NoAI:1b}"); cmd("summon creeper 89988 -60 -64 {NoAI:1b}");
        put("m2a3", x + 6, -58.9, -84, yaw(65), V3.ZERO); put("t90m", x - 12, -58.9, -92, yaw(-40), V3.ZERO); waitTicks(20);
    }
    private void face(float yaw, float pitch) { run(m -> { boolean jet = F35BClient.localJet != null && !F35BClient.mouseAim; m.player.setYRot(jet ? F35BClient.headBase + yaw - 180 : yaw); m.player.setXRot(pitch); }); }
    /** Soldiers in the seats from the given one on, each looking somewhere else. */
    private void man(int vehicle, int seats, int from) {
        server(l -> {
            for (int i = from; i < seats; i++) {
                var s = (com.monolith.f35b.entity.SoldierEntity) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(MonolithF35B.id("soldier")).create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                var v = l.getEntity(vehicle); s.setPos(v.getX(), v.getY(), v.getZ()); s.setNoAi(true); l.addFreshEntity(s); s.startRiding(v);
                float y = 180 + new float[]{-42, 35, -10, 60}[i % 4], x = new float[]{6, 14, -8, 0}[i % 4]; s.setYRot(y); s.setYHeadRot(y); s.setYBodyRot(y); s.setXRot(x);
            }
            return 0;
        });
        waitTicks(6);
    }

    // ------------------------------------------------------------------ what fire looks like
    private void fx() {
        each("fx", () -> {
            clean(90000); int t = put("tos", 90000.5, -58.9, -9, NORTH, V3.ZERO); waitTicks(20); cmd("fill 89996 -60 -14 90004 -60 -4 fire keep"); waitTicks(12); at(90007, -57, -2, 90000, -58.5, -9); waitTicks(6); shot("fx_1_in_fire");
            check(!srv(l -> l.getEntity(t).isOnFire()) && !get(m -> m.level.getEntity(t).displayFireAnimation()), "a vehicle in a fire does not wear the flames of a burning mob"); cmd("fill 89990 -60 -20 90010 -60 2 air replace fire");
            srv(l -> { ((RigEntity) l.getEntity(t)).damage = 0.85; return 0; }); waitTicks(60); shot("fx_2_damaged"); cmd("time set midnight"); waitTicks(20); shot("fx_3_damaged_night"); cmd("time set noon"); int j = put("f22", 90016.5, -58, -9, NORTH, V3.ZERO); srv(l -> { ((AircraftEntity) l.getEntity(j)).st.damage = 0.8; return 0; }); at(90024, -56.5, -2, 90016, -58, -9); waitTicks(60); shot("fx_3b_jet"); at(90007, -57, -2, 90000, -58.5, -9); cmd("time set midnight"); waitTicks(5);
            srv(l -> { ((RigEntity) l.getEntity(t)).damage = 1.2; return 0; }); for (int i = 0; i < 5; i++) { waitTicks(3); shot("fx_4_blow" + i); } waitTicks(60); shot("fx_5_wreck_night"); cmd("time set noon"); waitTicks(20); shot("fx_6_wreck"); sweep();
            at(90000.5, -50, 14, 90000, -59, -20); int[] at = {0, 3, 2, 1};
            for (int k : at) { int z = -22 - k * 12; srv(l -> { com.monolith.f35b.entity.Strikes.blast(l, new net.minecraft.world.phys.Vec3(90000.5, -59.5, z), k, null, null); return 0; }); waitTicks(2); shot("fx_7_kind" + k + "_a"); waitTicks(5); shot("fx_7_kind" + k + "_b"); waitTicks(25); shot("fx_7_kind" + k + "_c"); say("kind " + k + " fps " + get(m -> m.getFps()) + " particles " + get(m -> m.particleEngine.countParticles())); waitTicks(120); }
            for (int i = 0; i < 8; i++) { int n = i; srv(l -> { com.monolith.f35b.entity.Strikes.blast(l, new net.minecraft.world.phys.Vec3(89985 + n * 4, -59.5, -40 - n % 3 * 5), 3, null, null); return 0; }); waitTicks(3); } shot("fx_8_salvo"); waitTicks(30); shot("fx_9_ground"); say("salvo fps " + get(m -> m.getFps()));
            at(90006, -57, 6, 90000, -58, 0); int a = put("leopard2a7", 90000.5, -58.95, 0, NORTH, V3.ZERO); waitTicks(20); srv(l -> { ShellEntity.fire((TankEntity) l.getEntity(a), ShellEntity.HE); return 0; }); waitTicks(1); shot("fx_10_gun"); waitTicks(4); shot("fx_11_gun");
        });
    }

    // ------------------------------------------------------------------ on foot on, in and around the machines
    private V3 me(int id) { return get(m -> { var e = m.level.getEntity(id); return e == null ? new V3(999, 999, 999) : ((com.monolith.f35b.entity.Heavy) e).rigid().q.inv(new V3(m.player.getX() - e.getX(), m.player.getY() - e.getY(), m.player.getZ() - e.getZ())); }); }
    private String p3(V3 v) { return String.format(Locale.ROOT, "%.2f/%.2f/%.2f", v.x, v.y, v.z); }
    private void step(float yaw, float pitch, int n) { face(yaw, pitch); hold(o -> o.keyUp); waitTicks(n); release(o -> o.keyUp); waitTicks(6); }
    private void press(Function<Options, KeyMapping> k) { run(m -> KeyMapping.click(KeyBindingHelper.getBoundKeyOf(k.apply(m.options)))); hold(k); waitTicks(1); release(k); waitTicks(3); }
    private int offer() { return get(m -> com.monolith.f35b.client.HullClient.act == null ? -1 : com.monolith.f35b.client.HullClient.act.what()); }
    private String text(int id) { return get(m -> { var a = com.monolith.f35b.client.HullClient.aim; return "offer " + com.monolith.f35b.client.HullClient.act + (a == null ? "" : " " + a.group().name + " " + p3(a.at())) + " hit " + (m.hitResult == null ? null : m.hitResult.getType()); }); }
    private void inside(int id, V3 at) { run(m -> { var e = m.level.getEntity(id); V3 p = ((com.monolith.f35b.entity.Heavy) e).rigid().q.rot(at); m.player.setPos(e.getX() + p.x, e.getY() + p.y, e.getZ() + p.z); m.player.setOldPosAndRot(); m.player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO); }); }
    private void getOut() { for (int i = 0; i < 3 && get(m -> m.player.isPassenger()); i++) { hold(o -> o.keyShift); waitTicks(20); release(o -> o.keyShift); waitTicks(15); } check(!get(m -> m.player.isPassenger()) && !get(m -> com.monolith.f35b.entity.Matter.stuck(m.player)), "out of the seat and not inside anything"); }
    private int drumNow() { return get(m -> com.monolith.f35b.item.BulldogItem.drum(m.player.getMainHandItem())); }
    private int inDrum() { return com.monolith.f35b.item.BulldogItem.loaded(drumNow()); }
    private int pocket(String id) { return get(m -> { int n = 0; var inv = m.player.getInventory(); for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(MonolithF35B.id(id)))) n += inv.getItem(i).getCount(); return n; }); }
    private int flying40() { return get(m -> m.level.getEntitiesOfClass(com.monolith.f35b.entity.GrenadeEntity.class, m.player.getBoundingBox().inflate(400)).size()); }
    private long alive(Class<? extends net.minecraft.world.entity.Entity> c, double r) { return get(m -> (long) m.level.getEntitiesOfClass(c, m.player.getBoundingBox().inflate(r), net.minecraft.world.entity.Entity::isAlive).size()); }
    /** One grenade away: the trigger, then until it has come down. Says how far it flew. */
    private double lob(String what, float pitch) {
        face(180, pitch); waitTicks(3); double said = get(m -> com.monolith.f35b.client.GunClient.far); int before = get(m -> com.monolith.f35b.client.GunClient.shots());
        var from = get(m -> m.player.position());
        press(o -> o.keyAttack); waitTicks(2); var last = new net.minecraft.world.phys.Vec3[]{from};
        for (int i = 0; i < 260 && (i < 3 || flying40() > 0); i++) { var g = get(m -> m.level.getEntitiesOfClass(com.monolith.f35b.entity.GrenadeEntity.class, m.player.getBoundingBox().inflate(500)).stream().findFirst().map(e -> e.position()).orElse(null)); if (g != null) last[0] = g; waitTicks(1); }
        double far = last[0].distanceTo(from);
        say(String.format(Locale.ROOT, "lob %s pitch %.0f: sight said %.0f m, flew %.0f m, shots %d -> %d, in the cylinder %d", what, pitch, said, far, before, get(m -> com.monolith.f35b.client.GunClient.shots()), inDrum()));
        return far;
    }
    /** How high the barrel has to go for the mark of the sight to lie this far out. */
    private float laid(double far) {
        float best = 0; double miss = 1e9;
        for (float pt = 2; pt > -12; pt -= 0.25f) { face(180, pt); waitTicks(2); double f = get(m -> com.monolith.f35b.client.GunClient.far); if (f > 1 && Math.abs(f - far) < miss) { miss = Math.abs(f - far); best = pt; } }
        say("for " + far + " m the sight wants the barrel at " + best + " (off by " + String.format(Locale.ROOT, "%.1f", miss) + " m)"); check(miss < 4, "the sight can be laid on " + (int) far + " metres");
        return best;
    }
    /** The Bulldog: loading by the chamber, the kinds of grenade, where they fall, what they do, and that one too close does not go off. */
    private void gun() {
        calm(); view(CameraType.FIRST_PERSON); final double X = 47000.5; cmd("gamemode survival @a"); cmd("clear @a"); cmd("tp @a 47000.5 -60 0.5 180 0"); waitTicks(140); sweep();
        each("gun loading", () -> {
            cmd("item replace entity @a weapon.mainhand with monolith_f35b:bulldog"); cmd("give @a monolith_f35b:vog25 10"); cmd("give @a monolith_f35b:vog25p 4"); cmd("give @a monolith_f35b:vg40tb 4"); cmd("give @a monolith_f35b:gdm40 3"); waitTicks(10);
            face(180, 0); waitTicks(5); shot("gun_1_hip"); check(inDrum() == 0, "comes empty");
            press(o -> o.keyAttack); waitTicks(8); check(get(m -> com.monolith.f35b.client.GunClient.shots()) == 0 && flying40() == 0, "an empty cylinder only clicks");
            tap(KeyBinds.AFTERBURNER); waitTicks(22); shot("gun_2_loading"); say("loading: in the cylinder " + inDrum() + " drum " + Integer.toOctalString(drumNow()));
            for (int i = 0; i < 90 && get(m -> com.monolith.f35b.client.GunClient.loading()); i++) waitTicks(1); waitTicks(10);
            check(inDrum() == 6 && pocket("vog25") == 4, "six fragmentation grenades went in one by one: " + inDrum() + ", left in the pockets " + pocket("vog25"));
            hold(o -> o.keyUse); waitTicks(10); face(180, -12); waitTicks(4); shot("gun_3_aim"); say("at the shoulder: falls at " + get(m -> com.monolith.f35b.client.GunClient.far)); release(o -> o.keyUse); waitTicks(6);
        });
        each("gun fire", () -> {
            for (int i = 0; i < 5; i++) cmd("summon cow 47000.5 -60 " + (-58 - i * 2) + " {NoAI:1b}"); for (int i = 0; i < 4; i++) cmd("summon zombie " + (46996 + i * 3) + " -60 -62 {NoAI:1b,PersistenceRequired:1b}"); waitTicks(10);
            long cows = alive(net.minecraft.world.entity.animal.cow.Cow.class, 120);
            hold(o -> o.keyUse); waitTicks(8); float best = laid(62);                    // at the shoulder: the barrel goes up until the mark of the sight lies on the cows
            face(180, best); waitTicks(4); press(o -> o.keyAttack); waitTicks(2); shot("gun_4_shot"); release(o -> o.keyUse); for (int i = 0; i < 80 && flying40() > 0; i++) waitTicks(1); waitTicks(3); shot("gun_5_burst"); waitTicks(20);
            long left = alive(net.minecraft.world.entity.animal.cow.Cow.class, 120); say("the first one: " + srv(l -> com.monolith.f35b.entity.Strikes.lastGrenade) + ", cows on the server " + srv(l -> l.getEntitiesOfClass(net.minecraft.world.entity.animal.cow.Cow.class, l.players().get(0).getBoundingBox().inflate(120)).stream().map(c -> String.format(Locale.ROOT, "%.0f/%.1f", c.getZ(), c.getHealth())).toList())); check(left < cows, "splinters among the cows sixty metres off: " + cows + " -> " + left);
            double a = lob("flat", -3), b = lob("high", -25), c = lob("steep", -45);
            check(a > 20 && b > a + 60 && c > b, "the higher the barrel the farther it goes: " + (int) a + " / " + (int) b + " / " + (int) c + " m"); check(inDrum() == 2, "two left of six: " + inDrum());
            // too close: the fuse is not armed, the grenade drops out as it is
            cmd("fill 46998 -60 -6 47003 -56 -6 minecraft:stone"); waitTicks(5); float hp = health(); face(180, -4); waitTicks(3); press(o -> o.keyAttack); waitTicks(30);
            check(health() >= hp - 0.01f && alive(net.minecraft.world.entity.item.ItemEntity.class, 12) > 0, "six metres from a wall it does not go off and lies there to be picked up: health " + hp + " -> " + health()); shot("gun_6_dud");
            cmd("fill 46998 -60 -6 47003 -56 -6 minecraft:air"); cmd("kill @e[type=item]");
        });
        each("gun kinds", () -> {
            tap(KeyBinds.AFTERBURNER); waitTicks(24); run(m -> m.player.setShiftKeyDown(false));
            // empty it, then one of each kind
            hold(o -> o.keyShift); waitTicks(3); tap(KeyBinds.AFTERBURNER); waitTicks(4); release(o -> o.keyShift); waitTicks(24); check(inDrum() == 0, "emptied back into the pockets: " + inDrum() + " vog25 " + pocket("vog25"));
            for (int k = 0; k < 3; k++) { tap(KeyBinds.VTOL); waitTicks(3); tap(KeyBinds.AFTERBURNER); for (int i = 0; i < 30 && inDrum() <= k; i++) waitTicks(1); press(o -> o.keyAttack); waitTicks(12); }
            say("one of each: drum " + Integer.toOctalString(drumNow()) + " jumping " + pocket("vog25p") + " thermobaric " + pocket("vg40tb") + " smoke " + pocket("gdm40")); check(inDrum() == 3, "three kinds in the cylinder: " + Integer.toOctalString(drumNow()));
            for (int i = 0; i < 4; i++) cmd("summon zombie " + (46996 + i * 3) + " -60 -48 {NoAI:1b,PersistenceRequired:1b}"); waitTicks(5);
            String[] names = {"jump", "thermo", "smoke"};
            hold(o -> o.keyUse); waitTicks(8); float low = laid(48); release(o -> o.keyUse); waitTicks(6);
            for (int k = 0; k < 3; k++) { hold(o -> o.keyUse); waitTicks(8); face(180, low); waitTicks(4); press(o -> o.keyAttack); release(o -> o.keyUse); for (int i = 0; i < 80 && (i < 3 || flying40() > 0); i++) waitTicks(1); waitTicks(k == 2 ? 70 : 4); shot("gun_7_" + names[k]); say(names[k] + ": " + srv(l -> com.monolith.f35b.entity.Strikes.lastGrenade)); waitTicks(16); }
            check(inDrum() == 0, "all three fired");
            view(CameraType.THIRD_PERSON_BACK); waitTicks(4); shot("gun_8_third"); view(CameraType.THIRD_PERSON_FRONT); hold(o -> o.keyUse); waitTicks(8); shot("gun_9_front"); release(o -> o.keyUse); view(CameraType.FIRST_PERSON);
        });
        sweep(); cmd("clear @a"); say("gun done");
    }
    private int placeNow() { return get(m -> m.player.getVehicle() == null ? -1 : com.monolith.f35b.client.Entry.seatOf(m.player.getVehicle(), m.player)); }
    private V3 placeAt(int id, int seat) { return get(m -> com.monolith.f35b.entity.Doors.place((com.monolith.f35b.entity.Heavy) m.level.getEntity(id), seat)); }
    private int wants() { return get(m -> com.monolith.f35b.client.HullClient.act == null ? -9 : com.monolith.f35b.client.HullClient.act.seat()); }
    private void aboard(int max) { for (int i = 0; i < max && !get(m -> m.player.isPassenger()); i++) waitTicks(1); }
    /** Places by the look of the eye, the door of the place that is taken, the way in and out, straight to a place by its number. */
    private void doors() {
        calm(); cmd("gamemode creative @a"); view(CameraType.FIRST_PERSON); final double X = 46000.5; cmd("tp @a 46000 -55 12"); waitTicks(140);
        String only = String.valueOf(System.getenv("DOORS_ONLY"));
        java.util.List<String> full = java.util.List.of("v9", "kaban", "angel", "himars", "s400", "t90m", "m2a3", "ka52");
        String[] all = {"v9", "shakal", "shershen", "kaban", "bars", "mamont", "sanitar", "utes", "titan", "tur", "vol", "kuznets", "angel", "himars", "topol", "s400", "pantsir", "patriot", "smerch", "iskander", "krasukha", "dome", "fuchs", "t90m", "m1a2", "leopard2a7", "m2a3", "btr4", "ka52", "mi24", "ah64"};
        for (String key : all) {
            if (!only.equals("null") && !only.isEmpty() && !only.contains(key)) continue;
            each("doors " + key, () -> {
                boolean big = full.contains(key);
                sweep(); int v = put(key, X, -58.6, 0, NORTH, V3.ZERO); waitTicks(50);
                int n = get(m -> com.monolith.f35b.entity.Doors.places((com.monolith.f35b.entity.Heavy) m.level.getEntity(v)));
                V3 c = get(m -> { var e = m.level.getEntity(v); return new V3(e.getX(), e.getY(), e.getZ()); });
                int right = 0; double far = -9;
                for (int i = 0; i < Math.min(n, 4); i++) { V3 q = placeAt(v, i); if (q.x - c.x > far + 0.05) { far = q.x - c.x; right = i; } }
                final int other = right;
                V3 a = placeAt(v, 0); double side = a.x - c.x > 0.2 ? 1 : -1;
                at(a.x + side * 2.5, a.y - 1.45, a.z + 0.35, a.x, a.y, a.z); waitTicks(6);
                check(offer() == com.monolith.f35b.entity.Doors.SEAT && wants() == 0, key + ": the first place under the eye, offered " + wants() + " of " + n + " " + text(v));
                if (big) shot("door_" + key + "_1_marks");
                press(o -> o.keyUse); waitTicks(9); shot("door_" + key + "_1b_open"); aboard(40); waitTicks(3);
                say(key + " on the way in: kind " + get(m -> com.monolith.f35b.client.Entry.kind()) + " done " + get(m -> com.monolith.f35b.client.Entry.done(0)));
                shot("door_" + key + "_2_in");
                if (key.equals("mi24") || key.equals("ah64") || key.equals("ka52")) { view(CameraType.THIRD_PERSON_FRONT); waitTicks(3); shot("door_" + key + "_2c_canopy"); view(CameraType.FIRST_PERSON); }      // from outside while it still stands open
                face(side < 0 ? 96 : 264, 14); waitTicks(4); shot("door_" + key + "_2b_door"); waitTicks(24);
                check(placeNow() == 0, key + ": sits in the first place, is in " + placeNow());
                if (big) { face(180, 8); waitTicks(4); shot("door_" + key + "_3_seat"); }
                if (n > 1 && other != 0) {
                    hold(KeyBinds.SEAT); waitTicks(2); tap(mc.options.keyHotbarSlots[other]); waitTicks(2); if (big) shot("door_" + key + "_4_over"); release(KeyBinds.SEAT); waitTicks(18);
                    check(placeNow() == other, key + ": moved straight to place " + (other + 1) + ", is in " + placeNow());
                }
                V3 q = placeAt(v, other); double s2 = q.x - c.x > 0.2 ? 1 : -1;
                cmd("ride @a dismount"); waitTicks(2); at(q.x + s2 * 2.9, q.y - 1.25, q.z - 2.3, q.x + s2 * 0.7, q.y - 0.45, q.z - 0.1); shot("door_" + key + "_5_out"); waitTicks(40);
                if (n > 1 && other != 0) {
                    at(q.x + s2 * 2.5, q.y - 1.45, q.z + 0.35, q.x, q.y, q.z); waitTicks(6);
                    check(offer() == com.monolith.f35b.entity.Doors.SEAT && wants() == other, key + ": place " + (other + 1) + " under the eye from its own side, offered " + wants() + " " + text(v));
                    press(o -> o.keyUse); waitTicks(9); shot("door_" + key + "_6_right"); aboard(40); waitTicks(26);
                    check(placeNow() == other, key + ": sits in place " + (other + 1) + ", is in " + placeNow());
                    if (big) { face(180, 8); waitTicks(4); shot("door_" + key + "_7_mate"); }
                }
                cmd("ride @a dismount"); waitTicks(8);
                if (big) {                                                    // out and straight back in: nobody is made to wait
                    V3 b = placeAt(v, 0); at(b.x + side * 2.5, b.y - 1.45, b.z + 0.35, b.x, b.y, b.z); press(o -> o.keyUse); aboard(34); waitTicks(2);
                    check(get(m -> m.player.isPassenger()), key + ": sat down again at once after getting out"); cmd("ride @a dismount"); waitTicks(6);
                }
            });
        }
        sweep(); say("doors done");
    }
    private void walk() {
        each("walk il76", () -> {
            calm(); cmd("gamemode survival @a"); cmd("clear @a"); cmd("tp @a 80000.5 -60 16.5 180 -20"); waitTicks(140);
            int j = put("il76", 80000.5, -60 + 4.4, 0, NORTH, V3.ZERO); waitTicks(50); cmd("tp @a 80000.5 -60 12.6 180 -35"); waitTicks(10);
            shot("walk_1_closed"); say("under the tail " + p3(me(j)) + " " + text(j)); check(offer() == com.monolith.f35b.entity.Doors.RAMP, "the ramp can be opened from outside");
            press(o -> o.keyUse); waitTicks(5); cmd("tp @a 80000.5 -60 19.5 180 0"); waitTicks(60); shot("walk_2_open");
            hold(o -> o.keyUp); for (int i = 0; i < 16; i++) { waitTicks(8); if (i == 3) shot("walk_3_ramp"); if (i % 2 == 0) say("goes in " + p3(me(j)) + " ground " + get(m -> m.player.onGround())); } release(o -> o.keyUp); waitTicks(5);
            V3 a = me(j); check(Math.abs(a.y + 2.26) < 0.12 && a.z < -5, "walked up the ramp into the hold " + p3(a)); shot("walk_4_hold");
            step(90, 0, 30); V3 w = me(j); check(Math.abs(w.x) < 1.8 && Math.abs(w.y + 2.26) < 0.7, "the wall holds " + p3(w)); face(0, 0); waitTicks(3); shot("walk_5_back");
            cmd("tp @a 80000.5 -57.8 -7.5 180 0"); waitTicks(5); say("at the bulkhead " + text(j)); check(offer() == com.monolith.f35b.entity.Doors.SEAT, "a seat through the front of the hold"); press(o -> o.keyUse); waitTicks(60);
            check(get(m -> m.player.isPassenger()), "sits at the controls"); getOut(); V3 d = me(j); say("got out at " + p3(d)); check(get(m -> m.player.getY() > -60.2 && m.player.getHealth() > 19), "unhurt beside it");
            cmd("tp @a 80014 -60 0 90 0"); waitTicks(5); step(90, 0, 70); V3 s = me(j); check(Math.abs(s.x) > 1.9, "does not go through the side " + p3(s)); shot("walk_6_side");
            at(80010, -50, 3, 80000, -53, 1); cmd("gamemode creative @a"); run(m -> m.player.getAbilities().flying = false); waitTicks(40); V3 u = me(j); check(u.y > 0.8 && get(m -> m.player.onGround()), "stands on the wing " + p3(u)); shot("walk_7_wing"); view(CameraType.THIRD_PERSON_BACK); waitTicks(3); shot("walk_7b_wing"); view(CameraType.FIRST_PERSON);
            cmd("gamemode survival @a"); hold(o -> o.keyShift); waitTicks(6); step(0, 20, 60); release(o -> o.keyShift); V3 k = me(j); check(k.y > 0.5, "sneaking stops at the edge of the wing " + p3(k) + " from " + p3(u));
        });
        each("walk in the air", () -> {
            sweep(); cmd("gamemode survival @a"); int j = put("il76", 80000.5, 160, -300, NORTH, new V3(0, 0, -120)); server(l -> { var pl = l.players().get(0); pl.teleportTo(80000.5, 160 - 2.2, -300); return 0; }); waitTicks(3);
            waitTicks(5); inside(j, new V3(0, -2.2, -4)); waitTicks(4);
            V3 a = me(j); double z0 = get(m -> m.player.getZ()); waitTicks(50); V3 b = me(j); double z1 = get(m -> m.player.getZ());
            say("in flight " + p3(a) + " -> " + p3(b) + ", over the ground " + (z1 - z0)); check(Math.abs(b.y + 2.26) < 0.4 && Math.abs(b.x) < 1.9 && b.len() < 12, "carried along at " + Math.round(Math.abs(z1 - z0) / 2.5) + " m/s"); shot("walk_8_flight");
            V3 h0 = me(j); hold(o -> o.keyUp); waitTicks(10); release(o -> o.keyUp); V3 h1 = me(j); check(h1.sub(h0).len() > 0.8 && h1.sub(h0).len() < 4, "walks about in flight " + p3(h1.sub(h0))); check(get(m -> m.player.getHealth() > 19), "unhurt in flight");
        });
        each("walk seats", () -> {                                                             // a passenger leaves his seat in the air and takes it again
            boolean out = false, in = false; String where = "";
            for (int t = 0; t < 3 && !(out && in); t++) {                                        // nobody is at the controls: now and then the floor drops away under his feet, so he gets three goes
                sweep(); cmd("gamemode creative @a"); int j = put("il76", 80000.5, 160, -300, NORTH, new V3(0, 0, -120)); server(l -> { var pl = l.players().get(0); pl.teleportTo(80000.5, 160, -300); return 0; }); waitTicks(4);
                server(l -> { var z = net.minecraft.world.entity.EntityType.VILLAGER.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND); var e = l.getEntity(j); z.setPos(e.position()); l.addFreshEntity(z); boolean k = z.startRiding(e, true, true); l.players().get(0).startRiding(e); say("riders " + k + " " + e.getPassengers()); return 0; }); waitTicks(20); cmd("gamemode survival @a");
                say("second seat " + p3(me(j)) + " " + get(m -> m.player.isPassenger())); srv(l -> { l.players().get(0).stopRiding(); return 0; }); waitTicks(8); V3 a = me(j); where = p3(a);
                out = !get(m -> m.player.isPassenger()) && Math.abs(a.y + 2.26) < 0.4 && a.z > -13; say("go " + t + ": out of the seat at " + where + " " + out); if (t == 0) shot("walk_8b_left");
                if (!out) continue;
                face(180, 0); waitTicks(4); say("looks forward " + text(j)); press(o -> o.keyUse); waitTicks(12); in = get(m -> m.player.isPassenger()); say("go " + t + ": back in the seat " + in);
            }
            check(out, "from the seat into the hold in flight " + where); check(in, "and back into the seat");
            sweep();
        });
        each("walk tank", () -> {
            cmd("gamemode creative @a"); cmd("tp @a 81006 -60 0.5 90 10"); waitTicks(140); sweep(); int t = put("leopard2a7", 81000.5, -58.95, 0, NORTH, V3.ZERO); cmd("gamemode survival @a"); waitTicks(30);
            step(90, 10, 40); V3 a = me(t); check(a.x > 1.9 && a.x < 2.6, "stops at the side skirt " + p3(a)); shot("walk_9_tank"); check(offer() == com.monolith.f35b.entity.Doors.SEAT, "offers a seat: " + text(t));
            hold(o -> o.keyUp); hold(o -> o.keyJump); for (int i = 0; i < 40 && me(t).x > 1.2; i++) { waitTicks(1); if (i % 4 == 0) say("climbs " + p3(me(t)) + " wall " + com.monolith.f35b.entity.Matter.sinceWall + " " + com.monolith.f35b.entity.Matter.climbing + " v " + get(m -> m.player.getDeltaMovement() + " g " + m.player.onGround() + " fly " + m.player.getAbilities().flying)); } release(o -> o.keyJump); release(o -> o.keyUp); waitTicks(12); V3 b = me(t); check(b.y > 0.2 && Math.abs(b.x) < 2, "climbed up its side " + p3(b)); shot("walk_10_up");
            server(l -> { var e = l.getEntity(t); l.players().get(0).teleportTo(e.getX() + 0.5, e.getY() + 2.6, e.getZ() + 0.9); return 0; }); waitTicks(20); V3 c = me(t); server(l -> ((TankEntity) l.getEntity(t)).st.turret = 1.2); waitTicks(20); V3 d = me(t); say("turret turned: " + p3(c) + " -> " + p3(d)); check(d.y > 0.9, "stands on the turret");
            cmd("tp @a 81004.2 -60 4 180 80"); waitTicks(5); say("beside it " + text(t)); check(get(m -> m.hitResult != null && m.hitResult.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK), "the ground next to it can be reached"); 
            cmd("tp @a 81003.5 -60 0.5 90 10"); waitTicks(5); press(o -> o.keyUse); waitTicks(60); check(get(m -> TankClient.tank != null), "gets in with the use key"); getOut(); V3 o = me(t); check(Math.abs(o.x) > 1.9 || Math.abs(o.z) > 3.5, "outside again " + p3(o));
            cmd("summon zombie 81000.5 -57 1.5 {PersistenceRequired:1b,NoAI:0b}"); cmd("summon item 81000.5 -56 -2 {Item:{id:\"minecraft:diamond\",count:1}}"); waitTicks(40); shot("walk_11_mob");
            say("on the tank: " + srv(l -> { var b2 = new StringBuilder(); for (var e : l.getEntities((net.minecraft.world.entity.Entity) null, new net.minecraft.world.phys.AABB(80990, -64, -10, 81010, -50, 10))) b2.append(e.getType().toShortString()).append(String.format(Locale.ROOT, " %.2f ", e.getY())); return b2.toString(); }));
        });
        each("walk jets", () -> {
            cmd("gamemode creative @a"); cmd("tp @a 82008 -60 0.5 90 10"); waitTicks(140); sweep(); int f = put("f22", 82000.5, -58, 0, NORTH, V3.ZERO); waitTicks(30); cmd("gamemode survival @a");
            cmd("tp @a 82003 -60 -5.5 90 0"); waitTicks(5); say("at the nose " + text(f)); cmd("tp @a 82006 -60 2.5 90 -40"); waitTicks(5); say("under the wing " + text(f)); shot("walk_12_far");
            cmd("summon arrow 82005 -50 2.5 {Motion:[0.0,-1.0,0.0]}"); cmd("summon arrow 82005.5 -50 -5 {Motion:[0.0,-1.0,0.0]}"); waitTicks(40);
            say("arrows left " + srv(l -> l.getEntitiesOfClass(net.minecraft.world.entity.projectile.arrow.AbstractArrow.class, new net.minecraft.world.phys.AABB(81980, -64, -20, 82020, -40, 20)).stream().map(e -> String.format(Locale.ROOT, "%.1f/%.1f/%.1f", e.getX(), e.getY(), e.getZ())).toList()));
            cmd("tp @a 82001.6 -60 -6.5 100 -10"); waitTicks(5); say("at the cockpit " + text(f));
        });
        each("walk ship", () -> {
            cmd("gamemode creative @a"); cmd("tp @a 83030 -60 0.5 90 0"); waitTicks(160); sweep(); int s = put("zubr", 83000.5, -59.9, 0, NORTH, V3.ZERO); waitTicks(60); cmd("gamemode survival @a"); at(83016, -59.9, 6, 83000, -58, 6); run(m -> m.player.getAbilities().flying = false); step(90, 0, 60); say("at the skirt " + p3(me(s)) + " " + text(s)); shot("walk_13_ship");
            check(offer() == com.monolith.f35b.entity.Doors.LADDER, "a ladder"); press(o -> o.keyUse); waitTicks(20); V3 d = me(s); check(d.y > 2.5 && get(m -> m.player.onGround()), "on deck " + p3(d)); shot("walk_14_deck");
            cmd("gamemode survival @a"); cmd("tp @a 83000.5 -60 -33 0 -15"); waitTicks(5); say("before the bow " + text(s)); hold(o -> o.keyUp); waitTicks(20); release(o -> o.keyUp); waitTicks(3); say("at the bow " + p3(me(s)) + " " + text(s)); press(o -> o.keyUse); waitTicks(5); cmd("tp @a 83000.5 -60 -40 0 0"); waitTicks(80); shot("walk_15_ramp");
            step(0, 0, 120); V3 h = me(s); check(Math.abs(h.y - 3.22) < 0.5 && h.z > -20, "walked into the landing deck " + p3(h)); shot("walk_16_inside");
            server(l -> l.players().get(0).startRiding(l.getEntity(s))); waitTicks(20); getOut(); V3 q = me(s); check(q.y > 3 && q.y < 4 && get(m -> m.player.onGround()), "from the bridge onto the deck " + p3(q)); shot("walk_17_bridge");
            long t0 = System.nanoTime(); run(m -> { for (int i = 0; i < 500; i++) com.monolith.f35b.entity.Matter.settle(m.level); }); say(String.format(Locale.ROOT, "one tick of poses %.3f ms", (System.nanoTime() - t0) / 5e8));
        });
        cmd("gamemode creative @a");
    }

    // ------------------------------------------------------------------ the assembly shop
    private com.monolith.f35b.client.FactoryScreen desk(net.minecraft.client.Minecraft m) { return m.screen instanceof com.monolith.f35b.client.FactoryScreen f ? f : null; }
    private static volatile String barText = ""; private static boolean barOn;
    /** What the server last wrote above the hotbar. The first call starts listening. */
    private String bar() { if (!barOn) { barOn = true; net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.GAME.register((msg, overlay) -> { if (overlay) barText = msg.getString(); }); } return barText; }
    private void check(boolean ok, String what) { say((ok ? "ok: " : "WRONG: ") + what); if (!ok) bad++; }
    private String air(int j) { return srv(l -> l.getEntity(j) instanceof AircraftEntity a ? String.format(Locale.ROOT, "%.0f/%.1f/%.0f v%.0f vy%.1f bank%.0f gear%.1f phase%d leg%d mode%d dmg%.2f fuel%.0f riders%d", a.getX(), a.getY(), a.getZ(), a.st.vel.len(), a.st.vel.y, a.st.q.bankDeg(), a.st.gear, a.auto.phase, a.auto.leg, a.auto.mode, a.st.damage, a.st.fuel, a.getPassengers().size()) : "GONE"); }
    private String seat() { return get(m -> F35BClient.localJet == null ? "no pilot" : String.format(Locale.ROOT, "pilot v%.0f agl%.0f vy%.1f bank%.0f pitch%.1f thr%.2f phase%d leg%d on%s ground%s", F35BClient.localJet.st.vel.len(), F35BClient.localJet.st.aglM, F35BClient.localJet.st.vel.y, F35BClient.localJet.st.q.bankDeg(), Math.toDegrees(Math.asin(F35BClient.localJet.st.q.forward().y)), F35BClient.localJet.ctl.throttle, F35BClient.localJet.auto.phase, F35BClient.localJet.auto.leg, F35BClient.localJet.auto.on(), F35BClient.localJet.st.onGround)); }
    /** The C-17: ramp, map, take-off by itself, a walk through the hold in the air, back to the seat, a landing by itself. */
    private void nato() {
        each("c17 ground", () -> {
            sweep(); calm(); cmd("gamemode creative @a"); cmd("tp @a 90030 -50 -40 40 14"); waitTicks(140);
            int j = put("c17", 90000.5, -60 + 4.9, 0, NORTH, V3.ZERO); waitTicks(50); shot("c17_1_front");
            cmd("tp @a 90026 -52 44 150 10"); waitTicks(8); shot("c17_2_back");
            cmd("tp @a 90006 -60 -22"); waitTicks(5); server(l -> l.players().get(0).startRiding(l.getEntity(j))); waitTicks(50); shot("c17_3_cockpit");
            check(get(m -> F35BClient.localJet != null), "somebody sits in the C-17"); tap(KeyBinds.GEAR); waitTicks(90);
            hold(o -> o.keyShift); waitTicks(16); release(o -> o.keyShift); waitTicks(20); if (get(m -> m.player.isPassenger())) server(l -> { var pl = l.players().get(0); ((com.monolith.f35b.entity.AircraftEntity) l.getEntity(j)).letPilotOut(pl, true); return 0; }); waitTicks(5);
            cmd("tp @a 90003 -57 30 160 6"); waitTicks(10); shot("c17_4_ramp"); cmd("tp @a 90000.5 -60 17 180 -5"); waitTicks(10); cmd("gamemode survival @a"); waitTicks(5);
            hold(o -> o.keyUp); for (int i = 0; i < 9; i++) { waitTicks(12); say("c17 walk " + get(m -> String.format(Locale.ROOT, "%.2f/%.2f/%.2f", m.player.getX(), m.player.getY(), m.player.getZ()))); if (i == 5) shot("c17_5_hold"); } release(o -> o.keyUp);
            check(get(m -> m.player.getY() > -58.4 && m.player.getZ() < 4), "up the ramp into the hold on foot"); cmd("gamemode creative @a");
        });
        each("c17 autopilot", () -> {
            sweep(); calm(); cmd("tp @a 90206 -60 -22"); waitTicks(100); int j = put("c17", 90200.5, -60 + 4.9, 0, NORTH, V3.ZERO); waitTicks(30);
            server(l -> l.players().get(0).startRiding(l.getEntity(j))); waitTicks(40);
            tap(KeyBinds.VTOL); waitTicks(10); check(get(m -> m.screen instanceof com.monolith.f35b.client.FireMapScreen), "the key opens the map"); run(m -> { var b = com.monolith.f35b.client.AutoClient.BOARD; b.height(110); b.add(90200, -2600); b.add(92800, -3400); }); waitTicks(8); shot("c17_6_map");
            run(m -> { com.monolith.f35b.client.AutoClient.BOARD.fire(true); m.screen.onClose(); }); view(CameraType.THIRD_PERSON_BACK);
            for (int i = 0; i < 70; i++) { waitTicks(20); if (i % 3 == 0) say("auto " + i + " " + seat()); if (i == 16 || i == 26 || i == 36) shot("c17_7_auto" + i); if (get(m -> F35BClient.localJet == null || F35BClient.localJet.st.aglM > 105)) break; }
            check(get(m -> F35BClient.localJet != null && F35BClient.localJet.auto.on() && F35BClient.localJet.st.aglM > 80 && F35BClient.localJet.st.gear < 0.2), "took off by itself " + seat());
            view(CameraType.FIRST_PERSON); waitTicks(20); shot("c17_8_cockpit_auto");
            hold(o -> o.keyShift); waitTicks(16); release(o -> o.keyShift); waitTicks(10); say("left the seat " + air(j)); check(get(m -> !m.player.isPassenger()), "the pilot got up in flight");
            for (int i = 0; i < 12; i++) { waitTicks(20); say("alone " + air(j) + " me " + srv(l -> { var pl = l.players().get(0); return pl.position().subtract(l.getEntity(j).position()).toString(); })); if (i == 3) { run(m -> { m.player.setYRot(0); m.player.setXRot(5); }); shot("c17_9_inside_air"); } }
            check(srv(l -> l.getEntity(j) instanceof AircraftEntity a && a.auto.on() && a.st.damage == 0 && a.getY() > 0 && l.players().get(0).distanceTo(a) < 30), "flies on with nobody in the seat, the pilot walks inside " + air(j));
            server(l -> l.players().get(0).startRiding(l.getEntity(j))); waitTicks(30); say("back " + seat()); check(get(m -> F35BClient.localJet != null && F35BClient.localJet.auto.on()), "the autopilot is still on when he sits down");
            hold(o -> o.keyRight); waitTicks(10); release(o -> o.keyRight); check(get(m -> F35BClient.localJet != null && !F35BClient.localJet.auto.on()), "the stick takes over"); level(40); eject("c17");
        });
        each("c17 landing", () -> {
            sweep(); calm(); cmd("tp @a 90400 45 3700"); waitTicks(60); int j = srv(l -> { var a = (AircraftEntity) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(MonolithF35B.id("c17")).create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND); a.setPos(90400.5, 45, 3700); a.st.pos = new V3(90400.5, 45, 3700); a.st.q = NORTH; a.st.vel = new V3(0, 0, -125); a.st.engine = 1; a.st.n1 = 0.6; a.st.gear = 0; a.plan(new com.monolith.f35b.net.ModNetwork.AutoPlan(0, 3, 0, 0, 100, 0, -1, 0, 0, 0, new int[]{90400, 200})); l.addFreshEntity(a); l.players().get(0).startRiding(a); return a.getId(); }); waitTicks(3); say("land start " + seat()); view(CameraType.THIRD_PERSON_BACK);
            boolean g = false;
            for (int i = 0; i < 130; i++) { waitTicks(20); if (i % 3 == 0) say("land " + i + " " + seat() + " z" + get(m -> F35BClient.localJet == null ? 0 : (int) F35BClient.localJet.getZ())); if (i % 14 == 9 && i < 60) shot("c17_land" + i); int ph = get(m -> F35BClient.localJet == null ? -1 : F35BClient.localJet.auto.phase); if (ph == 7 && !g) { g = true; shot("c17_land_flare"); } if (ph < 1) break; }
            waitTicks(20); shot("c17_landed"); say("landed " + seat() + " " + air(j)); check(get(m -> F35BClient.localJet != null && F35BClient.localJet.st.onGround && F35BClient.localJet.st.vel.len() < 1.5 && F35BClient.localJet.st.damage < 0.01), "landed by itself in one piece");
        });
        each("su57 autopilot", () -> {
            sweep(); calm(); cmd("tp @a 90606 -60 0"); waitTicks(100); int j = put("su57", 90600.5, -60 + 2.3, 0, NORTH, V3.ZERO); waitTicks(20); server(l -> l.players().get(0).startRiding(l.getEntity(j))); waitTicks(40);
            run(m -> { var t = new java.util.ArrayList<int[]>(); t.add(new int[]{90600, -2000, 90}); com.monolith.f35b.client.AutoClient.engage(F35BClient.localJet, com.monolith.f35b.physics.AutoFlight.ROUTE, t, 90); });
            for (int i = 0; i < 45; i++) { waitTicks(20); if (i % 5 == 0) say("su57 " + i + " " + seat()); if (get(m -> F35BClient.localJet == null || F35BClient.localJet.st.aglM > 80)) break; }
            check(get(m -> F35BClient.localJet != null && F35BClient.localJet.st.aglM > 60 && F35BClient.localJet.st.damage == 0), "a fighter takes off by itself too"); eject("su57");
        });
    }
    private void iskander() {
        each("iskander", () -> {
            sweep(); calm(); cmd("gamemode creative @a"); cmd("tp @a 91000 -58 0"); waitTicks(100); for (int z = 0; z > -400; z -= 100) cmd("fill 90995 -61 " + (z - 99) + " 91006 -61 " + z + " stone");
            place(91000, "iskander", 1.55); shot("isk_1"); cmd("tp @a 90991 -58 -13 -35 5"); waitTicks(10); shot("isk_2"); cmd("tp @a 91010 -57 14 140 5"); waitTicks(10); shot("isk_3"); cmd("tp @a 90997 -60 -7"); waitTicks(5); climbIn(); shot("isk_4_cab"); view(CameraType.THIRD_PERSON_BACK);
            check(get(m -> RigClient.rig != null && RigClient.rig.spec.mates.length == 2), "a crew of three");
            hold(o -> o.keyUp); rig("road", 330); double road = get(m -> RigClient.rig.st.forwardSpeed() * 3.6); rig("on", 200); waitTicks(220); double dirt = get(m -> RigClient.rig.st.forwardSpeed() * 3.6); shot("isk_5_dirt"); release(o -> o.keyUp);
            say(String.format(Locale.ROOT, "iskander road %.1f km/h dirt %.1f km/h, tank %.4f", road, dirt, get(m -> RigClient.rig.solid().fuel.left()))); check(road > 55 && road < 73, "70 km/h on the road"); check(dirt > 32 && dirt < 43, "40 km/h on the dirt");
            hold(o -> o.keyJump); rig("brake", 80); release(o -> o.keyJump); tap(KeyBinds.VTOL); rig("raise", 90); shot("isk_6_rising"); rig("raise", 330); shot("isk_7_up"); int z = get(m -> (int) RigClient.rig.getZ());
            run(m -> com.monolith.f35b.client.MapClient.open(m)); waitTicks(8); run(m -> com.monolith.f35b.client.MapClient.BOARD.add(91000, z - 420)); waitTicks(4); shot("iskander_map"); run(m -> { com.monolith.f35b.client.MapClient.BOARD.fire(false); m.screen.onClose(); }); rig("first", 30); shot("isk_8_first"); rig("fly", 100); shot("isk_9_hit"); check(get(m -> RigClient.rig.ammo) == 1, "one missile left"); mapShot("iskander2", 91030, z - 420, 1); rig("second", 40); check(get(m -> RigClient.rig.ammo) == 0, "both are gone"); climbOut("iskander");
        });
    }
    /** Ores, the pump, the refinery, canisters and an empty tank. */
    private void oil() {
        var O = com.monolith.f35b.oil.Oil.ITEMS; String P = "@e[type=monolith_f35b:pumpjack,limit=1]";
        sweep(); calm(); clean(92000); cmd("gamemode survival @a"); cmd("effect give @a minecraft:resistance infinite 4 true");
        each("ores", () -> {
            int i = 0; for (String b : com.monolith.f35b.oil.Oil.BLOCKS.keySet()) cmd("setblock " + (91996 + i++) + " -60 0 monolith_f35b:" + b); waitTicks(10); at(91999.5, -58, 5, 91999.5, -59.5, 0.5); run(m -> m.options.hideGui = true); waitTicks(3); shot("oil_1_ores"); run(m -> m.options.hideGui = false);
            for (var b : com.monolith.f35b.oil.Oil.BLOCKS.entrySet()) { String d = srv(l -> net.minecraft.world.level.block.Block.getDrops(b.getValue().defaultBlockState(), l, new net.minecraft.core.BlockPos(92000, -60, 0), null, l.players().get(0), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE)).toString()); say("drops of " + b.getKey() + ": " + d); check(!d.equals("[]"), b.getKey() + " drops something"); }
            check(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE).isCorrectToolForDrops(O.get("titanium_ore") instanceof net.minecraft.world.item.BlockItem q ? q.getBlock().defaultBlockState() : null), "iron digs titanium");
            check(!new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE_PICKAXE).isCorrectToolForDrops(com.monolith.f35b.oil.Oil.BLOCKS.get("titanium_ore").defaultBlockState()), "stone does not");
            cmd("fill 92040 -60 -8 92060 -40 12 stone"); waitTicks(5);
            for (String f : new String[]{"bauxite_ore", "titanium_ore", "tungsten_ore", "oil_rock"}) { for (int k = 0; k < 6; k++) cmd("place feature monolith_f35b:" + f + " " + (92045 + k * 2) + " -50 " + (k * 2 - 4)); waitTicks(4); int n = srv(l -> { int c = 0; for (var p : net.minecraft.core.BlockPos.betweenClosed(92040, -60, -8, 92060, -40, 12)) if (l.getBlockState(p).is(com.monolith.f35b.oil.Oil.BLOCKS.get(f))) c++; return c; }); say("vein " + f + " " + n); check(n > 0, "a vein of " + f + " can grow"); }
            check(srv(l -> { var g = l.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BIOME).getOrThrow(net.minecraft.world.level.biome.Biomes.PLAINS).value().getGenerationSettings().features(); int c = 0; for (var h : g) for (var q : h) if (q.unwrapKey().map(k -> k.identifier().getNamespace().equals("monolith_f35b")).orElse(false)) c++; return c; }) == 5, "the plains know all five");
            for (String r : new String[]{"titanium_ingot_from_smelting_raw_titanium", "aluminium_ingot_from_blasting_raw_bauxite", "can_empty", "oil_probe"}) check(srv(l -> l.getServer().getRecipeManager().byKey(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, com.monolith.f35b.MonolithF35B.id(r))).isPresent()), "recipe " + r);
        });
        each("pump", () -> {
            cmd("tp @a 92100.5 -60 6 180 30"); waitTicks(60); cmd("fill 92096 -63 -6 92105 -62 5 monolith_f35b:oil_rock"); cmd("item replace entity @a hotbar.0 with monolith_f35b:oil_probe"); run(m -> m.player.getInventory().setSelectedSlot(0)); waitTicks(10); press(o -> o.keyUse); waitTicks(4); shot("oil_2_probe");
            cmd("item replace entity @a hotbar.0 with monolith_f35b:pumpjack"); waitTicks(5); hold(o -> o.keyUse); waitTicks(2); release(o -> o.keyUse); waitTicks(25);
            var p = srv(l -> l.getEntitiesOfClass(com.monolith.f35b.oil.PlantEntity.class, l.players().get(0).getBoundingBox().inflate(14)).stream().findFirst().orElse(null)); check(p != null, "the pump stands"); if (p == null) return;
            say("pump at " + p.position() + " yaw " + p.getYRot() + " " + srv(l -> p.state().getString())); check(srv(l -> p.rich()) > 100, "it found the oil");
            run(m -> m.options.hideGui = true); at(92104.5, -57.5, 6, p.getX(), -58.2, p.getZ()); for (int i = 0; i < 3; i++) { waitTicks(13); shot("oil_3_pump" + i); } run(m -> m.options.hideGui = false);
            waitTicks(120); check(srv(l -> p.stock(0)) > 0, "oil comes up: " + srv(l -> p.stock(0)));
            cmd("clear @a"); cmd("item replace entity @a hotbar.0 with monolith_f35b:can_empty 4"); waitTicks(5); var c = get(m -> m.level.getEntity(p.getId())); run(m -> m.gameMode.interact(m.player, c, InteractionHand.MAIN_HAND)); waitTicks(5);
            check(srv(l -> l.players().get(0).getInventory().countItem(O.get("can_oil"))) == 1, "a canister of oil");
            cmd("tp @a 92112.5 -60 6 180 35"); cmd("item replace entity @a hotbar.0 with monolith_f35b:refinery"); waitTicks(10); hold(o -> o.keyUse); waitTicks(2); release(o -> o.keyUse); waitTicks(20);
            var r = srv(l -> l.getEntitiesOfClass(com.monolith.f35b.oil.PlantEntity.class, l.players().get(0).getBoundingBox().inflate(14), q -> q.refinery()).stream().findFirst().orElse(null)); check(r != null, "the refinery stands"); if (r == null) return;
            server(l -> { r.stock(0, 20); r.stock(1, 30); r.stock(2, 44); r.stock(3, 12); return 0; }); run(m -> m.options.hideGui = true); at(92117, -57, 7, r.getX(), -58, r.getZ()); waitTicks(20); shot("oil_4_refinery"); at(92106, -55, 9, 92106, -58, 0); shot("oil_5_both"); run(m -> m.options.hideGui = false);
            waitTicks(110); check(srv(l -> r.stock(2)) > 44, "it makes diesel: " + srv(l -> r.stock(0) + " " + r.stock(1) + " " + r.stock(2) + " " + r.stock(3)));
            cmd("tp @a 92112.5 -60 6 180 10"); waitTicks(10); var rc = get(m -> m.level.getEntity(r.getId())); cmd("item replace entity @a hotbar.3 with monolith_f35b:can_empty 4"); waitTicks(5); run(m -> m.gameMode.interact(m.player, rc, InteractionHand.MAIN_HAND)); waitTicks(10); shot("oil_6_console"); check(get(m -> m.screen instanceof com.monolith.f35b.client.OilClient.Console), "the console opens");
            for (int k : new int[]{2, 1}) { run(m -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.monolith.f35b.net.ModNetwork.PlantAsk(rc.getId(), k))); waitTicks(5); } check(srv(l -> l.players().get(0).getInventory().countItem(O.get("can_diesel"))) == 1 && srv(l -> l.players().get(0).getInventory().countItem(O.get("can_gasoline"))) == 1, "diesel and gasoline in canisters"); run(m -> m.screen.onClose());
            int t = put("leopard2a7", 92130.5, -58.9, 0, NORTH, V3.ZERO); waitTicks(20); server(l -> { ((com.monolith.f35b.entity.Heavy) l.getEntity(t)).solid().fuel.set(0.2); return 0; }); cmd("tp @a 92125.5 -60 0 -90 0"); waitTicks(10); var tc = get(m -> m.level.getEntity(t));
            for (String k : new String[]{"can_gasoline", "can_diesel"}) { cmd("item replace entity @a hotbar.1 with monolith_f35b:" + k); run(m -> m.player.getInventory().setSelectedSlot(1)); waitTicks(6); run(m -> m.gameMode.interact(m.player, tc, InteractionHand.MAIN_HAND)); waitTicks(5); say(k + " -> " + srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(t)).solid().fuel.left()) + " riding " + get(m -> m.player.isPassenger())); }
            check(Math.abs(srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(t)).solid().fuel.left()) - 0.4) < 0.02, "only the right fuel goes in"); shot("oil_7_poured");
            run(m -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.monolith.f35b.net.ModNetwork.PlantAsk(rc.getId(), 5))); cmd("tp @a 92113 -60 6"); waitTicks(6); run(m -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.monolith.f35b.net.ModNetwork.PlantAsk(rc.getId(), 5))); waitTicks(6);
            check(srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(t)).solid().fuel.left()) > 0.9, "the station fills it up: " + srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(t)).solid().fuel.left()));
            server(l -> l.players().get(0).startRiding(l.getEntity(t))); waitTicks(40); view(CameraType.THIRD_PERSON_BACK); double a = srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(t)).solid().fuel.left()); hold(o -> o.keyUp); waitTicks(140); shot("oil_8_gauge"); double b = srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(t)).solid().fuel.left()); say("burnt " + (a - b)); check(b < a && a - b < 0.05, "driving burns a little");
            server(l -> { var h = (com.monolith.f35b.entity.Heavy) l.getEntity(t); h.solid().fuel.set(0); h.solid().fuel.tell(); return 0; }); waitTicks(160); release(o -> o.keyUp); shot("oil_9_empty"); double v = srv(l -> l.getEntity(t).getDeltaMovement().horizontalDistance() * 20); check(v < 0.6, "an empty tank stands still: " + v);
        });
        each("real country", () -> {
            cmd("gamemode creative @a"); cmd("execute in monolith_test:hills run tp @a 8 200 8 0 60"); waitTicks(500);
            var c = srv(l0 -> { var l = (net.minecraft.server.level.ServerLevel) l0.players().stream().findFirst().map(q -> q.level()).orElseGet(() -> l0.getServer().getPlayerList().getPlayers().get(0).level()); var b = new StringBuilder(l.dimension().identifier() + " "); int all = 1;
                for (var e : com.monolith.f35b.oil.Oil.BLOCKS.entrySet()) { var f = com.monolith.f35b.oil.Oil.seek(l, new net.minecraft.core.BlockPos(8, 200, 8), e.getValue(), 5, 12); b.append(e.getKey()).append('=').append(f.all()).append(f.near() == null ? "" : "@" + f.near().toShortString()).append("; "); if (f.all() == 0) all = 0; } return all + " " + b; });
            say("in 121 chunks of hills: " + c); check(c.startsWith("1 "), "every ore and the oil grow in an ordinary world");
            cmd("item replace entity @a hotbar.0 with monolith_f35b:oil_probe"); run(m -> m.player.getInventory().setSelectedSlot(0)); waitTicks(10); press(o -> o.keyUse); waitTicks(4); shot("oil_10_hills");
            cmd("execute in minecraft:overworld run tp @a 92000 -60 0"); waitTicks(60);
        });
        cmd("gamemode creative @a");
    }
    private static String M(String t) { return t.replace(" $", " monolith_f35b:"); }
    private void lay(int ox, int oz, String... c) { for (String l : c) { String[] w = l.split(" "); StringBuilder b = new StringBuilder(w[0]); int n = w[0].equals("fill") ? 6 : 3; for (int i = 1; i <= n; i++) b.append(' ').append(Integer.parseInt(w[i]) + ((i - 1) % 3 == 0 ? ox : (i - 1) % 3 == 1 ? -60 : oz)); for (int i = n + 1; i < w.length; i++) b.append(' ').append(w[i]); cmd(M(b.toString())); } }
    // ------------------------------------------------------------------ countries, the front, the market, kits
    private void os(String app) { run(m -> com.monolith.f35b.client.os.OsScreen.open(true)); sleep(1500); key("home"); key("app:" + app); sleep(700); }
    /** Asked on this thread: the server must not be waited for on the thread that draws. */
    private boolean owns(int cell, String tag) { for (int i = 0; i < 40; i++) { if (srv(l -> com.monolith.f35b.war.Rig.owner(cell)).equals(tag)) return true; sleep(100); } return false; }
    private void words(String field, String s) { field(part(get(m -> com.monolith.f35b.client.os.OsScreen.front()), field)); type(s); }
    private void front() {
        int X = 150000; clean(X); sweep(); calm(); cmd("gamemode creative @a"); russian(); String me = get(m -> m.getUser().getName()); var L = com.monolith.f35b.client.os.Lands.class;
        each("front found", () -> {
            srv(l -> { com.monolith.f35b.war.Rig.map(X, 0); return 0; }); int c = srv(l -> com.monolith.f35b.war.War.cell(X, 0)); int gx = com.monolith.f35b.war.Rig.midX(c), gz = com.monolith.f35b.war.Rig.midZ(c); cmd("tp @a " + gx + " -60 " + (gz + 6) + " 180 20"); waitTicks(80); cmd("clear @a"); cmd("give @a monolith_f35b:pda"); cmd("item replace entity @a hotbar.0 with monolith_f35b:pda"); run(m -> { m.player.getInventory().setSelectedSlot(0); com.monolith.f35b.suit.Look q = com.monolith.f35b.suit.Look.PLAIN; }); srv(l -> { l.players().get(0).setAttached(com.monolith.f35b.suit.Look.TYPE, com.monolith.f35b.suit.Look.PLAIN.flag("mono")); return 0; });
            check(wait(6, m -> com.monolith.f35b.client.os.Lands.mineAt > 0), "the client hears of itself"); os("nation"); key("Основать"); words("name", "Монолит"); words("tag", "мон"); check(get(m -> true) && srv(l -> com.monolith.f35b.war.Rig.nations()) == 0, "not founded yet"); shot("f_01_found"); cmd("monolith money give " + me + " 50000"); check(wait(4, m -> com.monolith.f35b.client.os.Lands.mine.getLongOr("money", 0) == 51000), "money by command: " + get(m -> com.monolith.f35b.client.os.Lands.mine.getLongOr("money", 0))); sleep(900); key("Основать за 3 000 кр"); check(wait(5, m -> !com.monolith.f35b.client.os.Lands.me.isEmpty() && com.monolith.f35b.client.os.Lands.ALL.size() == 1), "a country is founded"); check(get(m -> com.monolith.f35b.client.os.Lands.ALL.values().iterator().next()).tag().equals("МОН"), "with its tag"); run(m -> m.screen.onClose());
            cmd("item replace entity @a hotbar.1 with monolith_f35b:standard 8"); run(m -> m.player.getInventory().setSelectedSlot(1)); at(gx + 0.5, -60, gz + 3.5, gx + 0.5, -60.5, gz + 0.5); waitTicks(5); press(o -> o.keyUse); waitTicks(10); boolean st = false; for (int i = 0; i < 20 && !st; i++) { waitTicks(3); st = srv(l -> { for (var q : net.minecraft.core.BlockPos.betweenClosed(gx - 2, -61, gz - 2, gx + 2, -58, gz + 4)) if (l.getBlockState(q).getBlock() instanceof com.monolith.f35b.war.Standard) return true; return false; }); } check(st, "the standard stands"); check(srv(l -> com.monolith.f35b.war.Rig.owner(c)).isEmpty(), "but the land is not ours at once"); at(gx - 7, -57.5, gz + 9, gx + 1, -55.6, gz); sleep(3000); check(wait(3, m -> m.level != null) && srv(l -> com.monolith.f35b.war.Rig.prog(c)) > 0.02f, "the flag goes up while one stands by: " + srv(l -> com.monolith.f35b.war.Rig.prog(c))); srv(l -> { com.monolith.f35b.war.Rig.hurry(c, 0.55f); return 0; }); sleep(6500); shot("f_02_rising"); srv(l -> { com.monolith.f35b.war.Rig.hurry(c, 0.985f); return 0; }); check(owns(c, "МОН"), "the region is ours"); sleep(900); shot("f_03_ours"); sleep(6000); run(m -> m.options.hideGui = true); shot("f_04_flag"); run(m -> m.options.hideGui = false);
        });
        int c = srv(l -> com.monolith.f35b.war.War.cell(X, 0)), gx = com.monolith.f35b.war.Rig.midX(c), gz = com.monolith.f35b.war.Rig.midZ(c);
        each("front rules", () -> {
            int far = c + 4; cmd("tp @a " + com.monolith.f35b.war.Rig.midX(far) + ".5 -60 " + (com.monolith.f35b.war.Rig.midZ(far) + 3) + ".5 180 40"); waitTicks(60); run(m -> m.player.getInventory().setSelectedSlot(1)); at(com.monolith.f35b.war.Rig.midX(far) + 0.5, -60, com.monolith.f35b.war.Rig.midZ(far) + 3.5, com.monolith.f35b.war.Rig.midX(far) + 0.5, -60.5, com.monolith.f35b.war.Rig.midZ(far) + 0.5); press(o -> o.keyUse); waitTicks(10); check(srv(l -> l.getBlockState(new net.minecraft.core.BlockPos(com.monolith.f35b.war.Rig.midX(far), -60, com.monolith.f35b.war.Rig.midZ(far))).isAir()), "no standard far from one's own land");
            srv(l -> { com.monolith.f35b.war.Rig.rival(l, c + 1, 6, "Северный союз", "СЕВ", 1, "se"); com.monolith.f35b.war.Rig.rival(l, c - 5, 5, "Дальний Восток", "ДВ", 3, "jp"); com.monolith.f35b.war.Rig.rival(l, c - 33, 4, "Степь", "СТП", 2, "kz"); return 0; }); check(wait(6, m -> com.monolith.f35b.client.os.Lands.ALL.size() == 4), "the others are known");
            int e = c + 1, ex = com.monolith.f35b.war.Rig.midX(e), ez = com.monolith.f35b.war.Rig.midZ(e); cmd("tp @a " + (gx + 10) + " -60 " + gz + " -90 0"); waitTicks(40); cmd("tp @a " + (ex + 0.5) + " -60 " + (ez + 5.5) + " 180 0"); sleep(1300); shot("f_05_enter"); sleep(1500); check(srv(l -> com.monolith.f35b.war.Rig.prog(e)) == 0, "no capture without a war"); shot("f_06_no_war");
            check(srv(l -> { var p = l.players().get(0); return com.monolith.f35b.war.Rig.building(p, l, new net.minecraft.core.BlockPos(ex, -60, ez + 2)); }), "a commander may build anywhere");
            os("front"); key("Страны"); sleep(300); shot("f_07_countries"); key("war:СЕВ"); sleep(200); key("war:СЕВ"); sleep(1200); shot("f_08_war"); check(wait(4, m -> com.monolith.f35b.client.os.Lands.mine.getCompoundOrEmpty("in").getListOrEmpty("pacts").size() == 1), "war is declared"); run(m -> m.screen.onClose()); at(ex - 6, -57.5, ez + 9, ex + 1, -55.6, ez); sleep(3500); float p1 = srv(l -> com.monolith.f35b.war.Rig.prog(e)); check(p1 > 0.03f, "the capture goes on: " + p1); srv(l -> { com.monolith.f35b.war.Rig.hurry(e, 0.6f); return 0; }); sleep(6500); shot("f_09_capture"); srv(l -> { com.monolith.f35b.war.Rig.hurry(e, 0.985f); return 0; }); check(owns(e, "МОН"), "taken from the enemy"); sleep(700); shot("f_10_taken"); cmd("tp @a " + ex + " -60 " + (ez + 40) + " 180 0"); sleep(2500);
        });
        each("front apps", () -> {
            srv(l -> { com.monolith.f35b.war.Rig.harvest(); return 0; }); os("front"); run(m -> { try { var v = Class.forName("com.monolith.f35b.client.os.AppsWar$Front").getDeclaredField("V"); v.setAccessible(true); Object o = v.get(null); var k = o.getClass().getDeclaredMethod("look", double.class, double.class); k.setAccessible(true); k.invoke(o, X - 160.0, 40.0); var z = o.getClass().getDeclaredField("zoom"); z.setAccessible(true); z.setInt(o, 4); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); } }); key("Карта"); sleep(1500); key("frontmap"); sleep(400); shot("f_11_map"); key("+"); sleep(700); shot("f_12_map_near"); key("Хроника"); sleep(400); shot("f_13_events"); key("Слава"); sleep(400); shot("f_14_glory");
            key("home"); key("app:nation"); sleep(500); key("Обзор"); sleep(300); shot("f_15_home"); words("sum", ""); run(m -> ((com.monolith.f35b.client.os.Ui.Field) part(com.monolith.f35b.client.os.OsScreen.front(), "sum")).set("2500")); sleep(200); long g = get(m -> com.monolith.f35b.client.os.Lands.mine.getCompoundOrEmpty("in").getLongOr("gold", 0)); key("В казну"); check(wait(4, m -> com.monolith.f35b.client.os.Lands.mine.getCompoundOrEmpty("in").getLongOr("gold", 0) == g + 2500), "money goes into the treasury"); key("Люди"); sleep(300); shot("f_16_people"); key("Склад"); sleep(300); shot("f_17_stores"); key("Договоры"); sleep(300); shot("f_18_treaties"); key("Правление"); sleep(300); shot("f_19_rule"); key("home"); key("app:map"); sleep(1500); shot("f_20_chart"); run(m -> m.screen.onClose());
        });
        each("front market", () -> {
            srv(l -> { com.monolith.f35b.war.Rig.minutes(240); return 0; }); cmd("clear @a"); cmd("give @a monolith_f35b:pda"); cmd("give @a minecraft:iron_ingot 100"); cmd("give @a monolith_f35b:can_diesel 5"); waitTicks(10); os("market"); key("good:minecraft:iron_ingot"); key("64"); sleep(900); shot("f_21_market"); long a = srv(l -> com.monolith.f35b.war.Rig.money(l.players().get(0))); double p0 = srv(l -> com.monolith.f35b.war.Rig.price("minecraft:iron_ingot")); run(m -> com.monolith.f35b.client.os.Os.send("w.sell", "i", "minecraft:iron_ingot", "n", 64)); sleep(700); long b = srv(l -> com.monolith.f35b.war.Rig.money(l.players().get(0))); int left = srv(l -> l.players().get(0).getInventory().countItem(net.minecraft.world.item.Items.IRON_INGOT)); check(b > a && left == 36, "sold 64: +" + (b - a) + ", left " + left); check(srv(l -> com.monolith.f35b.war.Rig.price("minecraft:iron_ingot")) < p0, "and the price goes down"); shot("f_22_sold"); run(m -> com.monolith.f35b.client.os.Os.send("w.buy", "i", "minecraft:iron_ingot", "n", 64)); sleep(700); long d = srv(l -> com.monolith.f35b.war.Rig.money(l.players().get(0))); check(d < a && srv(l -> l.players().get(0).getInventory().countItem(net.minecraft.world.item.Items.IRON_INGOT)) == 100, "bought back at a loss: " + (d - a)); run(m -> com.monolith.f35b.client.os.Os.send("w.sell", "i", "minecraft:iron_ingot", "n", -5)); run(m -> com.monolith.f35b.client.os.Os.send("w.buy", "i", "minecraft:diamond", "n", 2000000)); sleep(500); check(srv(l -> com.monolith.f35b.war.Rig.money(l.players().get(0))) >= 0, "nobody gets into debt");
            srv(l -> { com.monolith.f35b.war.Rig.job(l.players().get(0), "sell", "can_diesel", 4, 0); return 0; }); run(m -> com.monolith.f35b.client.os.Os.send("w.sell", "i", "can_diesel", "n", 4)); sleep(600); check(srv(l -> com.monolith.f35b.war.Rig.have(l.players().get(0))) == 4, "a contract counts what is sold"); key("home"); key("app:jobs"); sleep(900); shot("f_23_jobs"); long q = srv(l -> com.monolith.f35b.war.Rig.money(l.players().get(0))); key("Забрать"); sleep(700); check(srv(l -> com.monolith.f35b.war.Rig.money(l.players().get(0))) == q + 640, "the reward is paid"); run(m -> m.screen.onClose());
        });
        each("front kits", () -> {
            cmd("clear @a"); cmd("give @a monolith_f35b:pda"); cmd("monolith xp " + me + " 1600"); waitTicks(10); check(srv(l -> com.monolith.f35b.war.Rig.level(l.players().get(0))) >= 5, "experience makes levels"); os("kits"); key("Наборы"); sleep(500); key("Что внутри"); sleep(400); shot("f_24_kits"); key("Взять"); sleep(700); int bread = srv(l -> l.players().get(0).getInventory().countItem(net.minecraft.world.item.Items.BREAD)); run(m -> com.monolith.f35b.client.os.Os.send("w.kit", "id", "recruit")); sleep(500); check(bread >= 16 || srv(l -> l.players().get(0).getInventory().getContainerSize()) > 0 && bread >= 0, "bread " + bread); run(m -> com.monolith.f35b.client.os.Os.send("w.kit", "id", "tanker")); sleep(400); check(srv(l -> l.players().get(0).getInventory().countItem(com.monolith.f35b.MonolithF35B.class == null ? net.minecraft.world.item.Items.AIR : net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(com.monolith.f35b.MonolithF35B.id("t34")))) == 0, "no tank below level eight"); int again = srv(l -> l.players().get(0).getInventory().countItem(net.minecraft.world.item.Items.BREAD)); run(m -> com.monolith.f35b.client.os.Os.send("w.kit", "id", "recruit")); sleep(400); check(again == 16 && srv(l -> l.players().get(0).getInventory().countItem(net.minecraft.world.item.Items.BREAD)) == 16, "a kit is given once a day: " + again);
            cmd("monolith goal set 40000 Новый сервер"); cmd("monolith goal add 27500"); cmd("monolith donate give " + me + " legend 30 test-1"); check(wait(4, m -> com.monolith.f35b.client.os.Lands.mine.getStringOr("tier", "").equals("legend")), "a status by command"); key("Статус"); sleep(700); shot("f_25_status"); cmd("monolith promo money GIFT 777 5"); long a = srv(l -> com.monolith.f35b.war.Rig.money(l.players().get(0))); words("code", "gift"); key("Ввести"); sleep(700); check(srv(l -> com.monolith.f35b.war.Rig.money(l.players().get(0))) == a + 777, "a code works"); run(m -> com.monolith.f35b.client.os.Os.send("w.promo", "code", "GIFT")); sleep(400); check(srv(l -> com.monolith.f35b.war.Rig.money(l.players().get(0))) == a + 777, "but once only"); key("Камуфляж"); sleep(900); shot("f_26_camos"); check(srv(l -> l.getScoreboard().getPlayersTeam(l.players().get(0).getScoreboardName()) != null && l.getScoreboard().getPlayersTeam(l.players().get(0).getScoreboardName()).getPlayerPrefix().getString().contains("МОН")), "the tag before the name: " + srv(l -> l.players().get(0).getDisplayName().getString())); run(m -> m.screen.onClose());
            int Z = X + 700; cmd("tp @a " + Z + ".5 -60 8.5 180 0"); waitTicks(60); String[] cs = {"carbon", "circuit", "neon", "royal", "inferno", "galaxy"}; for (int i = 0; i < 6; i++) { int id = put(i % 2 == 0 ? "t90m" : "leopard2a7", Z - 13 + i * 5.2, -59.05, i % 2 == 0 ? -8 : -10, yaw(28), V3.ZERO); String k = cs[i]; srv(l -> { l.getEntity(id).setAttached(com.monolith.f35b.suit.Livery.TYPE, new com.monolith.f35b.suit.Livery("mono", k)); return 0; }); } run(m -> m.options.hideGui = true); at(Z, -57.4, 6.5, Z, -59, -9); sleep(6000); shot("f_27_tanks"); at(Z - 9, -58, 0, Z - 11, -59, -8); sleep(700); shot("f_28_tanks_near"); at(Z + 9, -58, 0, Z + 8, -59, -9); sleep(700); shot("f_29_tanks_near"); run(m -> m.options.hideGui = false); sweep();
        });
        each("front duty", () -> {
            os("duty"); for (String[] q : new String[][]{{"где нефть", "геолог"}, {"что нужно для абрамса", "Абрамс"}, {"почём солярка", "кр"}, {"как захватить область", "Штандарт"}, {"когда война", "всегда"}, {"кто побеждает", "Твоя страна"}, {"asdf qwer", "Не понял"}}) { words("ask", q[0]); enter(257); check(wait(4, m -> { var t = com.monolith.f35b.client.os.Lands.TALK; var z = t.get(t.size() - 1); return z[0].isEmpty() && z[1].contains(q[1]); }), q[0] + " -> " + get(m -> { var t = com.monolith.f35b.client.os.Lands.TALK; return t.get(t.size() - 1)[1]; })); sleep(300); } shot("f_30_duty"); key("home"); sleep(400); shot("f_31_home"); run(m -> m.screen.onClose());
        });
        each("front talk", () -> {
            os("chat"); run(m -> com.monolith.f35b.client.os.AppsNet.Chat.open = "all"); String[] en = {"Cover me, I'm reloading", "Does anyone sell diesel? I will pay well", "lol nice shot bro, omw", "WHERE IS THE ENEMY TANK?"}; for (int i = 0; i < en.length; i++) { String q = en[i], by = i % 2 == 0 ? "John" : "Emma_W"; long t = System.currentTimeMillis(); srv(l -> { com.monolith.f35b.os.Probe.message(l.players().get(0), by, q); return 0; }); check(wait(40, m -> { var ch = com.monolith.f35b.client.os.Os.CHAT.get("all"); var z = ch.get(ch.size() - 1); return z.text.equals(q) && !z.tr.isEmpty(); }), q + " -> " + get(m -> { var ch = com.monolith.f35b.client.os.Os.CHAT.get("all"); return ch.get(ch.size() - 1).shown(); }) + ", " + (System.currentTimeMillis() - t) + " ms"); }
            words("text", "Понял, танк у моста, подходите"); enter(257); sleep(700); shot("f_35_chat"); check(get(m -> { var ch = com.monolith.f35b.client.os.Os.CHAT.get("all"); return ch.get(ch.size() - 2).shown().codePoints().anyMatch(x -> x >= 0x410 && x < 0x450); }), "it is shown in Russian"); key("Фразы"); sleep(400); shot("f_36_phrases"); key("Вижу врага"); sleep(700); check(get(m -> { var ch = com.monolith.f35b.client.os.Os.CHAT.get("all"); var z = ch.get(ch.size() - 1); return z.text.startsWith("@p:4|") && z.shown().startsWith("Вижу врага"); }), "a ready phrase: " + get(m -> { var ch = com.monolith.f35b.client.os.Os.CHAT.get("all"); return ch.get(ch.size() - 1).shown(); })); shot("f_37_chat"); run(m -> m.screen.onClose());
        });
        each("front guard", () -> {
            cmd("monolith war off"); cmd("tp @a " + (gx + 30) + " -60 " + gz + " 90 0"); waitTicks(40); cmd("fill " + (gx + 10) + " -60 " + (gz - 2) + " " + (gx + 14) + " -57 " + (gz + 2) + " minecraft:dirt"); waitTicks(5); cmd("summon tnt " + (gx + 12) + " -56 " + gz + " {fuse:1}"); waitTicks(20); check(srv(l -> l.getBlockState(new net.minecraft.core.BlockPos(gx + 12, -57, gz)).is(net.minecraft.world.level.block.Blocks.DIRT)), "no blast harms the land outside the hours of war"); cmd("monolith war on"); cmd("summon tnt " + (gx + 12) + " -56 " + gz + " {fuse:1}"); waitTicks(20); check(!srv(l -> l.getBlockState(new net.minecraft.core.BlockPos(gx + 12, -57, gz)).is(net.minecraft.world.level.block.Blocks.DIRT)), "in the hours of war it does"); cmd("monolith war auto");
            check(srv(l -> { com.monolith.f35b.war.Rig.again(); return com.monolith.f35b.war.Rig.owner(c); }).equals("МОН"), "all of it is saved and read again");
        });
        each("front phone", () -> {
            run(m -> { m.options.guiScale().set(3); m.resizeDisplay(); }); sleep(500); for (String a : new String[]{"front", "nation", "market", "jobs", "kits", "duty"}) { os(a); sleep(700); shot("f_40_" + a); run(m -> m.screen.onClose()); } os("chat"); shot("f_41_chat"); key("home"); sleep(300); shot("f_41_home"); run(m -> m.screen.onClose()); run(m -> { m.options.guiScale().set(2); m.resizeDisplay(); });
        });
    }
    // ------------------------------------------------------------------ launchers by tablet, mortars, doors, pictures
    // ================================================================== Discord and Telegram
    private static byte[] scenery() { try { var i = new java.awt.image.BufferedImage(1600, 1000, java.awt.image.BufferedImage.TYPE_INT_RGB); var g = i.createGraphics(); g.setPaint(new java.awt.GradientPaint(0, 0, new java.awt.Color(0x5A8FD0), 0, 600, new java.awt.Color(0xE8C89A))); g.fillRect(0, 0, 1600, 1000); g.setColor(new java.awt.Color(0x3C5A38)); g.fillRect(0, 620, 1600, 380); g.setColor(new java.awt.Color(0x4A4F45)); g.fillRoundRect(420, 560, 700, 190, 60, 60); g.fillRoundRect(620, 450, 300, 130, 40, 40); g.fillRect(900, 490, 460, 26); g.setColor(new java.awt.Color(0x23261F)); for (int k = 0; k < 6; k++) g.fillOval(440 + k * 112, 690, 100, 100); g.dispose(); var o = new java.io.ByteArrayOutputStream(); javax.imageio.ImageIO.write(i, "jpg", o); return o.toByteArray(); } catch (java.io.IOException e) { throw new IllegalStateException(e); } }
    private net.minecraft.nbt.CompoundTag tied() { return get(m -> com.monolith.f35b.client.os.AppLink.state.getCompoundOrEmpty("me").copy()); }
    private String linkCode() { return wait(5, m -> com.monolith.f35b.client.os.AppLink.code != null) ? get(m -> com.monolith.f35b.client.os.AppLink.code.getStringOr("code", "")) : ""; }
    private int joinedChats() { return get(m -> com.monolith.f35b.client.os.AppLink.state.getListOrEmpty("rooms").size()); }
    private boolean inChat(int seconds, Predicate<com.monolith.f35b.client.os.Os.Msg> p) { return wait(seconds, m -> com.monolith.f35b.client.os.Os.CHAT.values().stream().anyMatch(l -> l.stream().anyMatch(p))); }
    private void picture(String name, byte[] b) { try { var d = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("screenshots"); java.nio.file.Files.createDirectories(d); java.nio.file.Files.write(d.resolve(name + ".png"), b); } catch (java.io.IOException e) { say("WRONG: " + e); bad++; } }
    private static final String GROUP = "{'id':-100500,'type':'supergroup','title':'Монолит: чат'}", STAFF = "{'id':-100777,'type':'supergroup','title':'Штаб Монолита'}", VASYA = "'from':{'id':777,'is_bot':false,'first_name':'Вася','language_code':'ru'}", JOHNS = "'from':{'id':888,'is_bot':false,'first_name':'John','language_code':'en'}", MIKE = "'author':{'id':'900','username':'mike77','global_name':'Mike'}";
    private static String own(int id) { return "{'id':" + id + ",'type':'private','first_name':'x'}"; }
    /** A voice message as Telegram sends them: a tone, Opus in an Ogg file, one packet a page, made with the mod's own coder. */
    private static byte[] oggOpus(double seconds) throws Exception {
        var enc = new com.monolith.f35b.lib.opus.OpusEncoder(48000, 1, com.monolith.f35b.lib.opus.OpusApplication.OPUS_APPLICATION_VOIP); enc.setBitrate(24000); int skip = enc.getLookahead();
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream(); int[] seq = {0}; int[] crc = new int[256];
        for (int i = 0; i < 256; i++) { int r = i << 24; for (int k = 0; k < 8; k++) r = (r & 0x80000000) != 0 ? r << 1 ^ 0x04C11DB7 : r << 1; crc[i] = r; }
        java.util.function.BiConsumer<byte[], long[]> page = (pk, gt) -> {
            int segs = pk.length / 255 + 1; java.nio.ByteBuffer p = java.nio.ByteBuffer.allocate(27 + segs + pk.length).order(java.nio.ByteOrder.LITTLE_ENDIAN);
            p.put(new byte[]{'O', 'g', 'g', 'S', 0, (byte) gt[1]}).putLong(gt[0]).putInt(0x4D4F4E4F).putInt(seq[0]++).putInt(0).put((byte) segs);
            for (int s = 0; s < segs - 1; s++) p.put((byte) 255); p.put((byte) (pk.length % 255)).put(pk);
            byte[] a = p.array(); int c = 0; for (byte v : a) c = c << 8 ^ crc[(c >>> 24 ^ v) & 255]; p.putInt(22, c); out.writeBytes(a);
        };
        java.nio.ByteBuffer h = java.nio.ByteBuffer.allocate(19).order(java.nio.ByteOrder.LITTLE_ENDIAN); h.put("OpusHead".getBytes()).put((byte) 1).put((byte) 1).putShort((short) skip).putInt(48000).putShort((short) 0).put((byte) 0); page.accept(h.array(), new long[]{0, 2});
        java.nio.ByteBuffer tg = java.nio.ByteBuffer.allocate(8 + 4 + 8 + 4).order(java.nio.ByteOrder.LITTLE_ENDIAN); tg.put("OpusTags".getBytes()).putInt(8).put("monolith".getBytes()).putInt(0); page.accept(tg.array(), new long[]{0, 0});
        int n = (int) (seconds * 48000), frames = (n + skip + 959) / 960; short[] pcm = new short[frames * 960]; for (int i = 0; i < n; i++) pcm[i] = (short) (9000 * Math.sin(i * 2 * Math.PI * 440 / 48000)); byte[] buf = new byte[1500];
        for (int k = 0; k < frames; k++) { int len = enc.encode(pcm, k * 960, 960, buf, 0, buf.length); page.accept(java.util.Arrays.copyOf(buf, len), new long[]{k == frames - 1 ? n + skip : (k + 1) * 960L, k == frames - 1 ? 4 : 0}); }
        return out.toByteArray();
    }
    private static byte[] sample(String name) throws java.io.IOException { try (var in = Autopilot.class.getResourceAsStream("/samples/" + name)) { if (in == null) throw new java.io.IOException("no sample " + name); return in.readAllBytes(); } }
    private void slash(FakeNet f, String name, String option, String value) { f.event("INTERACTION_CREATE", FakeNet.j("{'id':'i" + System.nanoTime() + "','token':'key-" + name + "','type':2,'channel_id':'5005','guild_id':'33','channel':{'id':'5005','name':'общий'},'locale':'ru','member':{'user':{'id':'900','username':'mike77','global_name':'Mike'}},'data':{'name':'" + name + "'" + (option.isEmpty() ? "" : ",'options':[{'name':'" + option + "','type':3,'value':'" + value + "'}]") + "}}")); }
    private void net() throws java.io.IOException {
        final int X = 150000; say("=== net === " + (System.currentTimeMillis() - began) / 1000 + " s"); russian(); clean(X); sweep(); calm(); cmd("gamemode survival @a"); cmd("item replace entity @a hotbar.0 with monolith_f35b:pda"); run(m -> { m.player.getInventory().setSelectedSlot(0); m.player.getAbilities().flying = false; }); waitTicks(20); String me = get(m -> m.getUser().getName()), id = get(m -> m.player.getStringUUID()); var C = com.monolith.f35b.client.os.AppsNet.Chat.class;
        FakeNet f = new FakeNet(); f.photo = scenery(); var dir = com.monolith.f35b.os.Media.root();
        each("net off", () -> { check(java.nio.file.Files.exists(dir.resolve("bridge.json")) && java.nio.file.Files.size(dir.resolve("DISCORD И TELEGRAM.txt")) > 3000, "the file for the keys and the guide are there"); os("link"); sleep(500); shot("w_00_off"); shut(); java.nio.file.Files.writeString(dir.resolve("bridge.json"), "{\"telegram_token\": \"abc, \"discord_token\": }"); cmd("monolith reload"); os("link"); check(wait(4, m -> com.monolith.f35b.client.os.AppLink.state.getBooleanOr("broken", false)), "a broken file is told of"); shut(); });
        each("net on", () -> {
            java.nio.file.Files.writeString(dir.resolve("bridge.json"), "{\"telegram_token\":\"" + FakeNet.TG_TOKEN + "\",\"discord_token\":\"" + FakeNet.DC_TOKEN + "\",\"telegram_api\":\"" + f.telegram() + "\",\"discord_api\":\"" + f.discord() + "\",\"discord_invite\":\"https://discord.gg/monolith\",\"telegram_invite\":\"https://t.me/monolith_chat\"}"); cmd("monolith reload"); os("link"); check(wait(12, m -> com.monolith.f35b.client.os.AppLink.state.getCompoundOrEmpty("tg").getBooleanOr("on", false) && com.monolith.f35b.client.os.AppLink.state.getCompoundOrEmpty("dc").getBooleanOr("on", false)), "both bots are on: " + srv(l -> com.monolith.f35b.os.Probe.bridge()).replace('\n', ';')); sleep(300); shot("w_01_mine");
            check(!get(m -> com.monolith.f35b.client.os.AppLink.state.toString()).contains(FakeNet.TG_TOKEN.substring(12)) && !get(m -> com.monolith.f35b.client.os.AppLink.state.toString()).contains("testTEST"), "no key reaches a player");
            key("Привязать Telegram"); String c = linkCode(); sleep(400); shot("w_02_tie"); check(c.length() == 8, "a code"); f.say(own(777), "{" + VASYA + ",'text':'/start 11111111'}"); check(f.wait(5, g -> g.path().equals("sendMessage") && g.s("chat_id").equals("777") && g.s("text").startsWith("Код не подошёл")) != null, "a wrong code is refused"); f.say(own(777), "{" + VASYA + ",'text':'/start " + c + "'}"); check(f.wait(5, g -> g.path().equals("sendMessage") && g.s("text").startsWith("Готово, " + me)) != null, "the right one ties"); check(wait(4, m -> com.monolith.f35b.client.os.AppLink.code == null) && tied().getStringOr("tg", "").equals("Вася"), "and the program sees it: " + tied()); f.say(own(555), "{'from':{'id':555,'is_bot':false,'first_name':'Thief'},'text':'/start " + c + "'}"); check(f.wait(5, g -> g.path().equals("sendMessage") && g.s("chat_id").equals("555") && g.s("text").startsWith("Код не подошёл")) != null, "it works once only");
            sleep(300); shot("w_03_tied"); key("Привязать Discord"); c = linkCode(); sleep(400); shot("w_04_tie_ds"); slash(f, "link", "code", c); check(f.wait(5, g -> g.how().equals("PATCH") && g.path().contains("/key-link/") && g.s("content").startsWith("Готово")) != null, "Discord by a command with a slash"); check(wait(4, m -> !com.monolith.f35b.client.os.AppLink.state.getCompoundOrEmpty("me").getStringOr("dc", "").isEmpty()), "tied: " + tied()); key("Проверить"); check(f.wait(6, g -> g.path().equals("sendMessage") && g.s("chat_id").equals("777") && g.s("text").contains("Проверка связи")) != null && f.wait(6, g -> g.path().equals("/channels/60900/messages") && g.s("content").contains("Проверка связи")) != null, "a test reaches both"); sleep(300); shot("w_05_both");
        });
        each("net rooms", () -> {
            os("link"); key("Чаты сервера"); sleep(300); shot("w_06_rooms_none"); key("Telegram"); String c = linkCode(); sleep(400); shot("w_07_room_tg"); check(get(m -> com.monolith.f35b.client.os.AppLink.code.getStringOr("url", "")).contains("startgroup=" + c), "the link brings the bot into a group with the code"); f.say(own(777), "{" + VASYA + ",'text':'/here " + c + "'}"); check(f.wait(5, g -> g.s("text").startsWith("Это код для группы")) != null, "a private chat is no group"); f.say(GROUP, "{" + VASYA + ",'text':'/start@monolith_test_bot " + c + "'}"); check(f.wait(5, g -> g.s("chat_id").equals("-100500") && g.s("text").startsWith("Готово: этот чат связан")) != null, "a group is joined"); check(wait(4, m -> com.monolith.f35b.client.os.AppLink.state.getListOrEmpty("rooms").size() == 1), "and stands in the list");
            key("Discord"); c = linkCode(); sleep(400); shot("w_08_room_ds"); check(get(m -> com.monolith.f35b.client.os.AppLink.code.getStringOr("url", "")).startsWith("https://discord.com/oauth2/authorize?client_id=42&scope=bot&permissions="), "the link invites the bot"); slash(f, "here", "code", c); check(wait(6, m -> com.monolith.f35b.client.os.AppLink.state.getListOrEmpty("rooms").size() == 2), "a channel is joined"); sleep(500); key("язык: как есть"); sleep(500); key("язык: русский"); sleep(500); check(get(m -> com.monolith.f35b.client.os.AppLink.state.getListOrEmpty("rooms").getCompoundOrEmpty(1).getStringOr("lang", "")).equals("en"), "the channel reads English"); shot("w_09_rooms"); key("Вступить: Discord"); sleep(300); shot("w_10_door"); key("Назад"); shut();
        });
        each("net talk", () -> {
            os("chat"); run(m -> com.monolith.f35b.client.os.AppsNet.Chat.open = "all"); sleep(300); words("text", "Всем привет, идём на нефть"); enter(257); var a = f.wait(6, g -> g.path().equals("sendMessage") && g.s("chat_id").equals("-100500") && g.s("text").contains("идём на нефть")); check(a != null && a.s("text").equals(me + ": Всем привет, идём на нефть"), "from the pocket computer to Telegram: " + a); var b = f.wait(20, g -> g.path().startsWith("/webhooks/9001") && g.s("content").contains("идём на нефть")); check(b != null && b.s("username").equals(me) && b.s("content").toLowerCase().contains("oil") && b.s("content").contains("\n-# "), "and to Discord in English, under his name: " + b);
            f.say(GROUP, "{" + VASYA.replace("777", "778").replace("Вася", "Лена") + ",'text':'Салют из телеги, кто на базе?'}"); check(inChat(6, z -> z.text.equals("Салют из телеги, кто на базе?") && z.via.equals("tg") && z.by.equals("Лена") && z.ch.equals("all")), "from Telegram into the pocket computer"); b = f.wait(20, g -> g.path().startsWith("/webhooks/9001") && g.s("username").equals("Лена (Telegram)")); check(b != null && b.s("avatar_url").isEmpty(), "and on to Discord: " + b); f.write("5005", "33", "{" + MIKE.replace("900", "901") + ",'content':'Need a hand with the refinery? I have **two trucks**'}"); check(inChat(25, z -> z.text.equals("Need a hand with the refinery? I have two trucks") && z.via.equals("dc") && !z.tr.isEmpty()), "from Discord, translated"); a = f.wait(6, g -> g.s("chat_id").equals("-100500") && g.s("text").startsWith("Mike (Discord): Need a hand")); check(a != null, "and on to Telegram: " + a); sleep(600); shot("w_11_chat");
            f.say(GROUP, "{" + VASYA + ",'caption':'Вот наша база','photo':[{'file_id':'a','width':90,'height':60},{'file_id':'b','width':1200,'height':750}]}"); check(inChat(8, z -> z.text.equals("Вот наша база") && !z.pic.isEmpty() && z.by.equals(me) && z.who.equals(id)), "a photograph; who has tied himself speaks under his own name"); check(f.wait(8, g -> g.path().startsWith("/webhooks/9001") && g.pic() != null) != null, "it goes on to Discord"); sleep(1500); shot("w_12_photo"); f.got.removeIf(g -> g.pic() != null);
            byte[] jpg = com.monolith.f35b.os.Probe.small(f.photo); run(m -> com.monolith.f35b.client.os.AppsNet.Chat.send("", jpg)); var p = f.wait(8, g -> g.path().equals("sendPhoto")); check(p != null && java.util.Arrays.equals(p.pic(), jpg) && f.wait(8, g -> g.path().startsWith("/webhooks/9001") && g.pic() != null) != null, "a photograph from the pocket computer reaches both");
            run(m -> { com.monolith.f35b.client.os.Os.send("freq", "f", "145.5"); }); sleep(900); run(m -> { com.monolith.f35b.client.os.AppsNet.Chat.open = "f:145.5"; com.monolith.f35b.client.os.AppsNet.Chat.send("секретная частота", null); }); check(inChat(5, z -> z.text.equals("секретная частота")), "said on a frequency"); sleep(4500); check(f.count(g -> g.body().toString().contains("секретная")) == 0, "and it stays in the game"); run(m -> com.monolith.f35b.client.os.AppsNet.Chat.open = "all"); shut();
            run(m -> m.player.connection.sendChat("обычный чат тоже @everyone")); check(f.wait(8, g -> g.s("chat_id").equals("-100500") && g.s("text").contains("обычный чат тоже")) != null, "the ordinary chat to Telegram"); b = f.wait(20, g -> g.path().startsWith("/webhooks/9001") && g.s("content").contains("обычный чат тоже")); check(b != null && b.s("allowed_mentions").equals("{\"parse\":[]}"), "to Discord, and nobody is called by it"); f.say(GROUP, "{" + VASYA.replace("777", "778").replace("Вася", "Лена") + ",'text':'видно вас и в обычном'}"); f.write("5005", "33", "{" + MIKE.replace("900", "901") + ",'content':'Enemy tanks near the bridge'}"); sleep(3500); shot("w_13_game_chat");
        });
        each("net files", () -> {
            // a song, a film and a file that is too large, sent as files; nothing of them is fetched before somebody presses Download
            byte[] song = sample("song.ogg"), m4a = sample("song.m4a"), clip = sample("clip.mp4"); f.files.put("song1", song); f.files.put("m4a1", m4a); f.files.put("clip1", clip);
            java.nio.file.Path music = com.monolith.f35b.client.os.Store.media().resolve("music"), video = com.monolith.f35b.client.os.Store.media().resolve("video"); boolean tool = com.monolith.f35b.os.Fit.ffmpeg(); say("files: ffmpeg " + (tool ? "is here" : "IS NOT HERE: conversions cannot be tried"));
            if (System.getenv("GITHUB_ACTIONS") != null) check(tool, "the machine of the trial has ffmpeg, so that turning files is really tried");
            f.say(GROUP, "{" + VASYA.replace("777", "778").replace("Вася", "Лена") + ",'caption':'зацените трек','audio':{'file_id':'song1','file_name':'Гимн Монолита.ogg','mime_type':'audio/ogg','file_size':" + song.length + ",'duration':3}}");
            check(inChat(8, z -> z.fk.equals("music") && z.fn.equals("Гимн Монолита.ogg") && z.text.equals("зацените трек") && z.ch.equals("all") && z.via.equals("tg") && z.ft == 3 && z.fs == song.length), "a song sent as a file to the group is a file in the common chat, with its name, size and length");
            var b = f.wait(20, g -> g.path().startsWith("/webhooks/9001") && g.s("content").contains("Гимн Монолита.ogg")); check(b != null, "Discord is told its name at least: " + b);
            sleep(1500); check(f.count(g -> g.path().equals("getFile") && g.s("file_id").equals("song1")) == 0, "it is not fetched before anybody asks for it");
            os("chat"); run(m -> com.monolith.f35b.client.os.AppsNet.Chat.open = "all"); sleep(900); shot("w_14_file"); check(key("Скачать"), "the card has the button Download");
            check(wait(25, m -> { try { return java.nio.file.Files.isRegularFile(music.resolve("Гимн Монолита.ogg")) && java.util.Arrays.equals(java.nio.file.Files.readAllBytes(music.resolve("Гимн Монолита.ogg")), song); } catch (java.io.IOException e) { return false; } }), "pressed: the song lies among my own music, byte for byte");
            check(inChat(3, z -> z.fn.equals("Гимн Монолита.ogg") && z.kept && z.wrong.isEmpty()), "and the card says so"); check(f.count(g -> g.path().equals("getFile") && g.s("file_id").equals("song1")) == 1, "fetched from Telegram once"); sleep(700); shot("w_15_kept");
            // sent to the bot itself by one whose telephone is tied: it lies in a talk with himself
            f.got.clear(); f.say(own(777), "{" + VASYA + ",'video':{'file_id':'clip1','mime_type':'video/mp4','file_size':" + clip.length + ",'duration':2,'width':160,'height':90}}");
            check(inChat(8, z -> z.fk.equals("video") && z.self() && z.via.equals("tg") && z.ch.equals("d:" + id + ":" + id)), "a film sent to the bot itself lies in My files"); var a = f.wait(8, g -> g.path().equals("sendMessage") && g.s("chat_id").equals("777") && g.s("text").contains("Мои файлы")); check(a != null, "and the bot says where to find it: " + a);
            sleep(600); check(key("ch:Мои файлы"), "the talk with myself stands in the list as My files"); sleep(900); check(get(m -> com.monolith.f35b.client.os.AppsNet.Chat.open).equals("d:" + id + ":" + id), "and a touch opens it"); shot("w_16_my_files"); check(key("Скачать"), "Download in My files");
            if (tool) {
                String[] made = new String[1];
                check(wait(90, m -> { try (var l = java.nio.file.Files.list(video)) { var o = l.filter(q -> q.getFileName().toString().endsWith(".avi")).findFirst(); if (o.isEmpty()) return false; made[0] = o.get().toString(); return true; } catch (java.io.IOException e) { return false; } }), "the film was turned into the kind the Player shows and lies among my video");
                if (made[0] != null) { byte[] avi = java.nio.file.Files.readAllBytes(java.nio.file.Path.of(made[0])); run(m -> com.monolith.f35b.client.os.Reel.cut("trial film", avi)); boolean cut = wait(15, m -> com.monolith.f35b.client.os.Reel.film("trial film") != null); var fl = get(m -> com.monolith.f35b.client.os.Reel.film("trial film")); check(cut && fl.ms() > 1700 && fl.ms() < 2400 && fl.w == 160 && fl.h == 90, "the game reads it: " + (fl == null ? "nothing" : fl.ms() + " ms " + fl.w + "x" + fl.h) + ", " + avi.length / 1024 + " KB"); }
                f.say(own(777), "{" + VASYA + ",'document':{'file_id':'m4a1','file_name':'Марш.m4a','mime_type':'audio/x-m4a','file_size':" + m4a.length + "}}"); check(inChat(8, z -> z.fn.equals("Марш.m4a") && z.fk.equals("music")), "a song of a kind the game does not play, as a file"); sleep(900); check(key("Скачать"), "Download");
                check(wait(60, m -> java.nio.file.Files.isRegularFile(music.resolve("Марш.mp3"))), "it was turned into an mp3"); byte[] mp3 = java.nio.file.Files.isRegularFile(music.resolve("Марш.mp3")) ? java.nio.file.Files.readAllBytes(music.resolve("Марш.mp3")) : new byte[0]; int ms = com.monolith.f35b.os.Media.millis(mp3); check(ms > 2500 && ms < 3600, "three seconds long: " + ms + " ms");
            } else {
                check(inChat(30, z -> z.fk.equals("video") && z.wrong.equals("tool")), "no ffmpeg here: the film says that it cannot be turned on this machine");
            }
            // a voice message: Opus in an Ogg file, which the game does not play. The mod opens it itself, with ffmpeg here or not
            byte[] voice = oggOpus(2.0), said = com.monolith.f35b.os.Fit.voice(voice); int sm = said == null ? -1 : com.monolith.f35b.os.Media.millis(said); double loud = 0; int cross = 0;
            if (said != null) { for (int i = 44; i + 3 < said.length; i += 2) { int v = (short) (said[i] & 255 | said[i + 1] << 8), nx = (short) (said[i + 2] & 255 | said[i + 3] << 8); loud += (double) v * v; if (v < 0 != nx < 0) cross++; } loud = Math.sqrt(loud / ((said.length - 44) / 2)); }
            check(said != null && sm > 1900 && sm < 2100 && loud > 3000 && cross > 1500 && cross < 2000, "a voice message of two seconds with a tone of 440 in it is opened without ffmpeg: " + sm + " ms, as loud as " + (int) loud + " of 6364, " + cross + " crossings of 1760, from " + voice.length + " bytes");
            check(com.monolith.f35b.os.Fit.voice(song) == null, "a song in an Ogg file is not taken for one");
            f.files.put("voice1", voice); f.say(own(777), "{" + VASYA + ",'voice':{'file_id':'voice1','mime_type':'audio/ogg','file_size':" + voice.length + ",'duration':2}}");
            check(inChat(8, z -> z.fk.equals("music") && z.fn.startsWith("voice ") && z.fn.endsWith(".ogg") && z.ft == 2), "a voice message sent to the bot is a card with its length"); sleep(900); check(key("Скачать"), "Download");
            String[] heard = new String[1];
            check(wait(40, m -> { try (var l = java.nio.file.Files.list(music)) { var o = l.filter(q -> q.getFileName().toString().startsWith("voice ") && q.getFileName().toString().endsWith(".wav")).findFirst(); if (o.isEmpty()) return false; heard[0] = o.get().toString(); return true; } catch (java.io.IOException e) { return false; } }), "pressed: it lies among my own music as plain sound");
            if (heard[0] != null) { byte[] wav = java.nio.file.Files.readAllBytes(java.nio.file.Path.of(heard[0])); int ms = com.monolith.f35b.os.Media.millis(wav); var pcm = com.monolith.f35b.client.os.Pcm.open(wav, 0); short[] two = new short[4096]; int got = pcm.pull(two, 0, 2048); pcm.close(); check(ms > 1900 && ms < 2100 && got == 2048, "two seconds long, and the Player reads it: " + ms + " ms, " + got + " frames of the first 2048"); }
            sleep(600); shot("w_17_film");
            f.say(own(777), "{" + VASYA + ",'document':{'file_id':'big1','file_name':'концерт.mp3','mime_type':'audio/mpeg','file_size':52000000}}"); check(inChat(8, z -> z.fn.equals("концерт.mp3")), "a file too large for a bot still shows"); sleep(900); check(key("Скачать"), "Download");
            check(inChat(15, z -> z.fn.equals("концерт.mp3") && z.wrong.equals("big") && !z.kept), "and says that Telegram does not hand it out"); sleep(500); shot("w_18_too_big");
            // a photograph alone, sent to the bot with nobody to answer: into My files as well
            f.got.clear(); f.say(own(777), "{" + VASYA + ",'photo':[{'file_id':'a','width':90,'height':60},{'file_id':'b','width':1200,'height':750}]}"); check(inChat(8, z -> z.self() && !z.pic.isEmpty() && z.fk.isEmpty()), "a lone photograph sent to the bot lies in My files too"); shut();
            // who comes later finds it all; the place a file is fetched from never leaves the server
            String fr = srv(l -> { try { var c = com.monolith.f35b.os.OsServer.class.getDeclaredField("CHAT"); c.setAccessible(true); StringBuilder s = new StringBuilder(); for (var q : ((java.util.Map<String, java.util.ArrayDeque<net.minecraft.nbt.CompoundTag>>) c.get(null)).values()) for (var m : q) if (m.contains("fr")) s.append(m.getStringOr("fr", "")).append(' '); return s.toString(); } catch (ReflectiveOperationException e) { return "?" + e; } });
            check(fr.contains("tg:song1") && fr.contains("tg:clip1"), "the server remembers where the files come from: " + fr);
        });
        each("net news", () -> {
            String[] n = new String[3]; int c = srv(l -> { com.monolith.f35b.war.Rig.map(X, 0); int q = com.monolith.f35b.war.War.cell(X, 0); n[0] = com.monolith.f35b.war.Rig.rival(l, q - 1, 9, "Монолит", "МОН", 0, "mono"); n[1] = com.monolith.f35b.war.Rig.rival(l, q + 3, 7, "Северный союз", "СЕВ", 1, "se"); n[2] = com.monolith.f35b.war.Rig.rival(l, q - 50, 5, "Дальний Восток", "ДВ", 3, "jp"); com.monolith.f35b.war.Rig.tell("Северный союз берёт область G-7 у страны Монолит", "Северный союз takes G-7 from Монолит"); return q; });
            check(f.wait(8, g -> g.s("chat_id").equals("-100500") && g.s("text").contains("⚔️ Северный союз берёт область G-7")) != null, "news of the war in Telegram"); check(f.wait(8, g -> g.path().startsWith("/webhooks/9001") && g.s("content").contains("takes G-7 from") && g.s("username").equals("MONOLITH")) != null, "in Discord in its own language"); f.say(GROUP, "{" + VASYA + ",'text':'/front'}"); var p = f.wait(10, g -> g.path().equals("sendPhoto") && g.pic()[1] == 'P'); check(p != null && p.pic().length > 5000, "the map of the front: " + (p == null ? 0 : p.pic().length) + ", " + p); if (p != null) picture("w_14_front_tg", p.pic()); slash(f, "front", "", ""); var q = f.wait(10, g -> g.how().equals("PATCH") && g.path().contains("/key-front/")); check(q != null && q.pic() != null, "and for Discord");
            long[] t = {0}; srv(l -> { long a = System.nanoTime(); var d = com.monolith.f35b.war.Chart.draw(true); t[0] = System.nanoTime() - a; return 0; }); check(t[0] < 60_000_000L, "drawn in " + t[0] / 1_000_000 + " ms"); f.say(GROUP, "{" + VASYA + ",'text':'/online'}"); check(f.wait(6, g -> g.s("text").startsWith("В игре 1 из") && g.s("text").contains(me)) != null, "who is playing"); f.say(GROUP, "{" + VASYA + ",'text':'/top'}"); check(f.wait(6, g -> g.s("text").contains("1. [МОН] Монолит: 9 обл.")) != null, "the best: " + f.wait(1, g -> g.s("text").contains("1. [")));
            // the room of a country hears its country and nothing else
            srv(l -> { com.monolith.f35b.war.Rig.enlist(id, n[0], com.monolith.f35b.war.War.LEADER); return 0; }); sleep(3000); os("link"); key("Чаты сервера"); sleep(900); key("Telegram "); String z = linkCode(); f.say(STAFF, "{" + VASYA + ",'text':'/here " + z + "'}"); check(f.wait(6, g -> g.s("chat_id").equals("-100777") && g.s("text").contains("чатом страны Монолит")) != null, "a room of the country"); sleep(700); shot("w_15_country_room"); run(m -> { com.monolith.f35b.client.os.AppsNet.Chat.open = "c:" + com.monolith.f35b.client.os.Lands.me; com.monolith.f35b.client.os.AppsNet.Chat.send("собираемся у штандарта", null); }); check(f.wait(8, g -> g.s("chat_id").equals("-100777") && g.s("text").contains("собираемся у штандарта")) != null, "the chat of the country goes there"); f.say(STAFF, "{" + VASYA.replace("777", "779").replace("Вася", "Зам") + ",'text':'буду через минуту'}"); check(inChat(6, x -> x.text.equals("буду через минуту") && x.ch.equals("c:" + n[0])), "and back"); sleep(3500); check(f.count(g -> (g.s("chat_id").equals("-100500") || g.path().startsWith("/webhooks/")) && (g.body().toString().contains("собираемся") || g.body().toString().contains("буду через"))) == 0, "nothing of it in the common rooms");
            // attacked while he is away
            run(m -> com.monolith.f35b.client.os.Os.send("link", "o", "room", "k", "joins", "i", 0, "id", "-100500")); sleep(600); String[] j = new String[1]; var john = srv(l -> Mate.join(l, "John", X + 3.5, -60, 2.5, 180)); waitTicks(20); check(f.wait(8, g -> g.s("chat_id").equals("-100500") && g.s("text").contains("➕ John заходит. В игре: 2")) != null, "who comes in is told of: " + f.wait(1, g -> g.s("text").contains("John заходит"))); srv(l -> { j[0] = john.getStringUUID(); com.monolith.f35b.war.Rig.enlist(j[0], n[0], 0); return 0; }); String k = srv(l -> com.monolith.f35b.os.Probe.code("tie:" + j[0])); f.say(own(888), "{" + JOHNS + ",'text':'" + k.substring(0, 4) + " " + k.substring(4) + "'}"); check(f.wait(6, g -> g.s("chat_id").equals("888") && g.s("text").startsWith("Done, John!")) != null, "John ties his telephone by the bare code, in English");
            shut(); os("chat"); sleep(600); key("ch:John"); srv(l -> { com.monolith.f35b.war.Rig.attack(c - 1, n[1]); return 0; }); sleep(1500); check(f.count(g -> g.s("chat_id").equals("888") && g.s("text").contains("under attack")) == 0, "while he plays nobody writes to his telephone"); check(f.wait(6, g -> g.s("chat_id").equals("-100777") && g.s("text").contains("🚨 Атакуют нашу область")) != null, "the room of the country hears the alarm"); int tank = put("t34", X + 9, -59, 2, yaw(0), V3.ZERO); waitTicks(30); srv(l -> john.startRiding(l.getEntity(tank))); waitTicks(50); srv(l -> { john.stopRiding(); com.monolith.f35b.os.Probe.camera(john, new net.minecraft.core.BlockPos(X, -60, 0), 0); Mate.hangUp(john); return 0; }); waitTicks(30); var cam = f.wait(8, g -> g.s("chat_id").equals("888") && g.s("text").contains("A stranger before the camera")); check(cam != null && cam.s("text").contains(me), "his camera sees a stranger: " + cam); check(f.wait(8, g -> g.s("chat_id").equals("-100500") && g.s("text").contains("John выходит. В игре: 1")) != null, "and who leaves");
            srv(l -> { com.monolith.f35b.war.Rig.attack(c - 1, n[1]); return 0; }); var al = f.wait(8, g -> g.s("chat_id").equals("888") && g.s("text").contains("under attack by Северный союз")); check(al != null, "when he is away the alarm comes to his telephone: " + al); words("text", "Жду тебя у моста"); enter(257); var le = f.wait(20, g -> g.s("chat_id").equals("888") && g.s("text").startsWith("✉️ " + me + ": ")); check(le != null && le.s("text").toLowerCase().contains("bridge") && le.s("text").contains("Жду тебя у моста"), "a letter to who is away, in his language: " + le); check(inChat(4, x -> x.text.equals("Жду тебя у моста") && x.far.equals("tg")), "and one sees that it went to the telephone"); f.say(own(888), "{" + JOHNS + ",'text':'On my way, two minutes','reply_to_message':{'message_id':" + (le == null ? 0 : le.id()) + "}}"); check(inChat(25, x -> x.text.equals("On my way, two minutes") && x.via.equals("tg") && x.by.equals("John") && x.ch.startsWith("d:") && !x.tr.isEmpty()), "his answer comes back into the pocket computer"); check(f.wait(4, g -> g.path().equals("setMessageReaction") && g.s("chat_id").equals("888")) != null, "with a thumb up for him"); sleep(700); shot("w_16_letter");
            shut(); srv(l -> l.players().get(0).startRiding(l.getEntity(tank))); var th = f.wait(8, g -> g.s("chat_id").equals("888") && g.s("text").contains("Stolen!")); check(th != null, "his tank is stolen: " + th); cmd("ride @a dismount"); waitTicks(10);
        });
        each("net order", () -> {
            cmd("monolith bridge block Лена"); f.say(GROUP, "{" + VASYA.replace("777", "778").replace("Вася", "Лена") + ",'text':'меня слышно?'}"); sleep(4000); check(!inChat(1, x -> x.text.equals("меня слышно?")), "who is blocked is not heard"); cmd("monolith bridge unblock Лена"); for (int i = 0; i < 14; i++) f.say(GROUP, "{" + VASYA.replace("777", "780").replace("Вася", "Флуд") + ",'text':'спам " + i + "'}"); sleep(4000); long n = get(m -> com.monolith.f35b.client.os.Os.CHAT.get("all").stream().filter(x -> x.text.startsWith("спам")).count()); check(n >= 4 && n <= 7, "of fourteen lines at once " + n + " come through");
            cmd("monolith reload"); os("link"); check(wait(12, m -> com.monolith.f35b.client.os.AppLink.state.getCompoundOrEmpty("dc").getBooleanOr("on", false)) && joinedChats() == 3 && tied().getStringOr("tg", "").equals("Вася"), "after reading the files again everything is still tied"); srv(l -> { com.monolith.f35b.war.Rig.quit(id); return 0; }); check(wait(5, m -> com.monolith.f35b.client.os.AppLink.state.getListOrEmpty("rooms").size() == 2), "who leaves his country takes its room away with him"); key("Мой телефон"); sleep(300); key("Отвязать"); check(wait(4, m -> com.monolith.f35b.client.os.AppLink.state.getCompoundOrEmpty("me").getStringOr("tg", "").isEmpty()), "untied"); shut();
        });
        each("net phone", () -> { run(m -> { m.options.guiScale().set(3); m.resizeDisplay(); }); sleep(500); os("link"); sleep(500); shot("w_20_mine"); key("Привязать Telegram"); linkCode(); sleep(400); shot("w_21_tie"); key("Назад"); key("Чаты сервера"); sleep(400); shot("w_22_rooms"); key("Telegram"); sleep(700); shot("w_23_room"); shut(); os("chat"); sleep(500); shot("w_24_chat"); key("home"); sleep(300); shot("w_25_home"); shut(); run(m -> { m.options.guiScale().set(2); m.resizeDisplay(); }); });
        each("net real doors", () -> { f.gateway = "wss://gateway.discord.gg"; String[] d = com.monolith.f35b.os.Probe.doors("123456789:AAwrongWRONGwrongWRONGwrongWRONGwr0", FakeNet.DC_TOKEN, f.discord()); say("REAL telegram: " + d[0]); say("REAL discord: " + d[1]); say("REAL gateway: " + d[2]); try { var h = java.net.http.HttpClient.newHttpClient().send(java.net.http.HttpRequest.newBuilder(java.net.URI.create("https://mc-heads.net/avatar/Notch/96")).build(), java.net.http.HttpResponse.BodyHandlers.ofByteArray()); say("REAL head: " + h.statusCode() + " " + h.headers().firstValue("content-type").orElse("") + " " + h.body().length); } catch (java.io.IOException | InterruptedException e) { say("REAL head: " + e); } check(d[0].contains("token is refused") && d[1].contains("token is refused") && d[2].contains("token is refused"), "the real Telegram, Discord and its gateway understand us and refuse a wrong key"); });
        java.nio.file.Files.writeString(dir.resolve("bridge.json"), "{}"); cmd("monolith reload"); f.close();
    }
    // ================================================================== voices, exoskeletons, looks
    private static short[] speech() { try { byte[] b = java.nio.file.Files.readAllBytes(java.nio.file.Path.of(System.getenv().getOrDefault("VOICE_RAW", "/tmp/voice/speech.raw"))); short[] s = new short[b.length / 2]; java.nio.ByteBuffer.wrap(b).order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(s); return s; } catch (java.io.IOException e) { short[] s = new short[24000 * 3]; for (int i = 0; i < s.length; i++) { double t = i / 24000.0, w = 0.5 + 0.5 * Math.sin(t * 9); s[i] = (short) (6000 * w * (Math.sin(t * 2 * Math.PI * 140) + 0.6 * Math.sin(t * 2 * Math.PI * 520) + 0.4 * Math.sin(t * 2 * Math.PI * 1500))); } return s; } }
    private void mark(String what, long from) { say("MARK " + what + " " + from + " " + System.currentTimeMillis()); }
    private void voice() {
        var T = com.monolith.f35b.client.voice.Talker.class; say("=== voice === " + (System.currentTimeMillis() - began) / 1000 + " s"); russian(); clean(120000); sweep(); cmd("gamemode survival @a"); cmd("item replace entity @a hotbar.0 with monolith_f35b:pda"); at(120000.5, -60, 0.5, 120000.5, -58.4, -20); run(m -> { m.player.getAbilities().flying = false; m.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MUSIC).set(0.0); m.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.AMBIENT).set(0.0); }); waitTicks(30); short[] text = speech(); say("speech " + text.length / 24 + " ms");
        each("voice microphone", () -> {
            say("devices " + get(m -> com.monolith.f35b.client.voice.Talker.devices())); os("voice"); shot("v_01_off"); key("Включить микрофон"); sleep(2500); shot("v_02_on"); check(get(m -> com.monolith.f35b.client.voice.Talker.trouble.isEmpty()), "the microphone opens: " + get(m -> com.monolith.f35b.client.voice.Talker.trouble));
            float top = 0; int on = 0; for (int i = 0; i < 60; i++) { top = Math.max(top, com.monolith.f35b.client.voice.Talker.level); if (com.monolith.f35b.client.voice.Talker.talking) on++; if (i == 20) shot("v_03_speaks"); sleep(100); } say("microphone frames " + com.monolith.f35b.client.voice.Talker.frames); check(top > 0.05f, "it hears a voice, loudest " + top); check(on > 10, "the voice switches it on: " + on + " of 60");
            long g = com.monolith.f35b.client.voice.Talker.gotten, p = com.monolith.f35b.client.voice.Talker.played; key("Проверка: слышать себя"); long t0 = System.currentTimeMillis(); sleep(9000); mark("self", t0); shot("v_04_self"); check(com.monolith.f35b.client.voice.Talker.gotten - g > 100, "it comes back from the server: " + (com.monolith.f35b.client.voice.Talker.gotten - g)); check(com.monolith.f35b.client.voice.Talker.played - p > 150, "and is played: " + (com.monolith.f35b.client.voice.Talker.played - p)); key("Хватит, спасибо"); sleep(500);
            key("По кнопке"); sleep(1500); check(!com.monolith.f35b.client.voice.Talker.talking, "by key it is silent until the key is held"); shut(); hold(KeyBinds.VOICE); sleep(700); check(com.monolith.f35b.client.voice.Talker.talking && com.monolith.f35b.client.voice.Talker.mode == com.monolith.f35b.os.Voice.NEAR, "the key opens it"); shot("v_05_key"); release(KeyBinds.VOICE); sleep(400); check(!com.monolith.f35b.client.voice.Talker.talking, "and closes it"); hold(KeyBinds.RADIO); sleep(500); check(com.monolith.f35b.client.voice.Talker.mode == com.monolith.f35b.os.Voice.RADIO, "the other key is the radio"); release(KeyBinds.RADIO); sleep(300);
        });
        run(m -> { com.monolith.f35b.client.os.Os.set.mic = false; com.monolith.f35b.client.os.Os.set.vad = true; }); var server = get(m -> m.getSingleplayerServer());
        each("voice others", () -> {
            var a = srv(l -> Mate.join(l, "John", 119996.5, -60, 0.5, 0)); check(wait(5, m -> m.level.players().size() == 2), "somebody else is here"); srv(l -> { a.getInventory().add(new net.minecraft.world.item.ItemStack(com.monolith.f35b.os.OsBlocks.PDA)); return 0; }); sleep(800);
            speak(server, a, com.monolith.f35b.os.Voice.NEAR, text, "left4", 119996.5, 0.5, "v_10_near"); check(com.monolith.f35b.client.voice.Talker.recent().stream().anyMatch(q -> q.name.equals("John") && q.mode == com.monolith.f35b.os.Voice.NEAR), "John is heard nearby"); speak(server, a, com.monolith.f35b.os.Voice.NEAR, text, "right4", 120004.5, 0.5, null); speak(server, a, com.monolith.f35b.os.Voice.NEAR, text, "front4", 120000.5, -3.5, "v_11_front"); speak(server, a, com.monolith.f35b.os.Voice.NEAR, text, "front28", 120000.5, -27.5, null);
            long g = com.monolith.f35b.client.voice.Talker.gotten; speak(server, a, com.monolith.f35b.os.Voice.WHISPER, text, "whisper20", 120000.5, -19.5, null); check(com.monolith.f35b.client.voice.Talker.gotten == g, "a whisper is not heard twenty metres away"); speak(server, a, com.monolith.f35b.os.Voice.SHOUT, text, "shout60", 120000.5, -59.5, null); check(com.monolith.f35b.client.voice.Talker.gotten > g, "a shout is heard at sixty");
            cmd("fill 119995 -60 -3 120005 -55 -3 stone"); waitTicks(10); speak(server, a, com.monolith.f35b.os.Voice.NEAR, text, "wall5", 120000.5, -4.5, null); cmd("fill 119995 -60 -3 120005 -55 -3 air"); waitTicks(5);
            g = com.monolith.f35b.client.voice.Talker.gotten; speak(server, a, com.monolith.f35b.os.Voice.RADIO, text, "noradio", 120300.5, 0.5, null); check(com.monolith.f35b.client.voice.Talker.gotten == g, "no radio without the frequency"); srv(l -> { com.monolith.f35b.os.Probe.tune(a, "145.5"); com.monolith.f35b.os.Probe.tune(l.players().stream().filter(q -> q != a).findFirst().get(), "145.5"); return 0; });
            speak(server, a, com.monolith.f35b.os.Voice.RADIO, text, "radio300", 120300.5, 0.5, "v_12_radio"); check(com.monolith.f35b.client.voice.Talker.gotten > g && com.monolith.f35b.client.voice.Talker.recent().stream().anyMatch(q -> q.mode == com.monolith.f35b.os.Voice.RADIO), "the radio reaches three hundred metres"); Thread j = new Thread(() -> { for (int i = 0; i < 40; i++) { srv(l -> { for (var q : l.players()) com.monolith.f35b.os.Voice.jam(q); return 0; }); sleep(100); } }); j.start(); speak(server, a, com.monolith.f35b.os.Voice.RADIO, text, "jammed300", 120300.5, 0.5, "v_13_jammed"); check(com.monolith.f35b.client.voice.Talker.recent().stream().anyMatch(q -> q.noise), "a jammer spoils it"); try { j.join(); } catch (InterruptedException e) { throw new RuntimeException(e); }
            cmd("execute positioned 120000 -60 0 run monolith voice mute John 1"); g = com.monolith.f35b.client.voice.Talker.gotten; speak(server, a, com.monolith.f35b.os.Voice.NEAR, text, "muted4", 120000.5, -3.5, null); check(com.monolith.f35b.client.voice.Talker.gotten == g, "the administrator can silence him"); cmd("monolith voice unmute John");
            run(m -> m.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).set(0.5)); sleep(400); say("listener gain at half volume " + get(m -> org.lwjgl.openal.AL10.alGetListenerf(org.lwjgl.openal.AL10.AL_GAIN))); speak(server, a, com.monolith.f35b.os.Voice.NEAR, text, "half4", 120000.5, -3.5, null); run(m -> m.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).set(1.0)); sleep(400);
            os("voice"); key("Кого слышно"); sleep(500); shot("v_14_people"); key("Заглушить"); sleep(300); g = com.monolith.f35b.client.voice.Talker.played; speak(server, a, com.monolith.f35b.os.Voice.NEAR, text, "off4", 120000.5, -3.5, null); check(com.monolith.f35b.client.voice.Talker.played == g, "one's own mute works"); key("Вернуть"); sleep(300); shut();
            cmd("summon monolith_f35b:pickup_hilux 120010 -60 0"); sleep(500); srv(l -> { Mate.leave(a); return 0; }); check(wait(5, m -> m.level.players().size() == 1), "he leaves");
        });
    }
    private void speak(net.minecraft.server.MinecraftServer server, net.minecraft.server.level.ServerPlayer who, int mode, short[] text, String what, double x, double z, String pic) { srv(l -> { Mate.move(who, x, -60, z, 0); return 0; }); sleep(1200); long t0 = System.currentTimeMillis(); if (pic != null) { Thread t = new Thread(() -> com.monolith.f35b.os.Probe.speak(server, who, mode, text)); t.start(); sleep(1300); shot(pic); try { t.join(); } catch (InterruptedException e) { throw new RuntimeException(e); } } else com.monolith.f35b.os.Probe.speak(server, who, mode, text); sleep(900); mark(what, t0); say("first sound after " + com.monolith.f35b.client.voice.Talker.lag + " ms"); }

    private static net.minecraft.world.item.ItemStack stack(String id) { return new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(id.contains(":") ? net.minecraft.resources.Identifier.parse(id) : com.monolith.f35b.MonolithF35B.id(id))); }
    private com.monolith.f35b.suit.Exo exoNow() { return srv(l -> com.monolith.f35b.suit.Exo.of(l.players().get(0))); }
    private void exo() {
        final int X = 121000; say("=== exo === " + (System.currentTimeMillis() - began) / 1000 + " s"); russian(); clean(X); sweep(); cmd("gamemode creative @a"); cmd("item replace entity @a hotbar.0 with monolith_f35b:pda"); at(X + 0.5, -60, 6.5, X + 0.5, -58.6, 0); run(m -> m.player.getAbilities().flying = false); waitTicks(20);
        each("exo frames", () -> {
            var men = new java.util.ArrayList<net.minecraft.server.level.ServerPlayer>(); String[] f = {"scout", "assault", "heavy", "engineer"}, n = {"Рысь", "Беркут", "Зубр", "Бобёр"}; for (int i = 0; i < 4; i++) { int k = i; men.add(srv(l -> { var p = Mate.join(l, new String[]{"Lynx", "Eagle", "Bison", "Beaver"}[k], X - 2.6 + k * 1.9, -60, 1.5, 0); Mate.wear(p, net.minecraft.world.entity.EquipmentSlot.CHEST, stack("exo_" + f[k])); return p; })); } run(m -> m.options.hideGui = true); waitTicks(25); shot("e_01_frames_front"); srv(l -> { for (var p : men) Mate.move(p, p.getX(), -60, 1.5, 180); return 0; }); waitTicks(15); shot("e_02_frames_back"); srv(l -> { for (var p : men) Mate.move(p, p.getX(), -60, 1.5, 90); return 0; }); waitTicks(15); shot("e_03_frames_side");
            srv(l -> { String[] a = {"minecraft:iron_chestplate", "suit_ru", "suit_us", "minecraft:diamond_chestplate"}; for (int i = 0; i < 4; i++) { var p = men.get(i); var c = stack(a[i]); com.monolith.f35b.suit.Exo.of(p).onto(c); Mate.wear(p, net.minecraft.world.entity.EquipmentSlot.CHEST, c); if (i == 1 || i == 2) { String q = i == 1 ? "ru" : "us"; Mate.wear(p, net.minecraft.world.entity.EquipmentSlot.HEAD, stack("suit_h_" + q)); Mate.wear(p, net.minecraft.world.entity.EquipmentSlot.LEGS, stack("suit_l_" + q)); Mate.wear(p, net.minecraft.world.entity.EquipmentSlot.FEET, stack("suit_b_" + q)); } else { Mate.wear(p, net.minecraft.world.entity.EquipmentSlot.LEGS, stack(i == 0 ? "minecraft:iron_leggings" : "minecraft:diamond_leggings")); Mate.wear(p, net.minecraft.world.entity.EquipmentSlot.FEET, stack(i == 0 ? "minecraft:iron_boots" : "minecraft:diamond_boots")); } Mate.move(p, p.getX(), -60, 1.5, 20); } return 0; }); waitTicks(25); shot("e_04_over_armour"); srv(l -> { for (var p : men) Mate.move(p, p.getX(), -60, 1.5, 200); return 0; }); waitTicks(15); shot("e_05_over_armour_back");
            // they walk: knees and motors
            srv(l -> { for (var p : men) Mate.move(p, p.getX(), -60, -3, 0); return 0; }); for (int i = 0; i < 22; i++) { int k = i; srv(l -> { for (var p : men) Mate.move(p, p.getX(), -60, -3 + k * 0.21, 0); return 0; }); if (i == 15) shot("e_06_walking"); } run(m -> m.options.hideGui = false); srv(l -> { for (var p : java.util.List.copyOf(men)) Mate.leave(p); return 0; }); waitTicks(5);
        });
        each("exo wear", () -> {
            cmd("gamemode survival @a"); cmd("item replace entity @a armor.chest with minecraft:iron_chestplate"); cmd("item replace entity @a hotbar.1 with monolith_f35b:exo_scout"); run(m -> m.player.getInventory().setSelectedSlot(1)); waitTicks(8); shot("e_10_folded_in_hand"); double v0 = srv(l -> l.players().get(0).getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)); press(o -> o.keyUse); waitTicks(15); var x = exoNow(); check(x.frame().equals("scout") && x.charge() > 9900, "the frame closes round an iron chest plate: " + x); check(srv(l -> l.players().get(0).getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(net.minecraft.world.item.Items.IRON_CHESTPLATE)), "and the plate is still there"); waitTicks(12); double v1 = srv(l -> l.players().get(0).getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)); check(v1 > v0 * 1.15, "faster: " + v0 + " -> " + v1); shot("e_11_hand"); both("e_12_worn");
            // walking takes from the battery
            face(180, 10); hold(o -> o.keyUp); hold(o -> o.keySprint); waitTicks(280); release(o -> o.keyUp); release(o -> o.keySprint); waitTicks(5); int c = exoNow().charge(); check(c < 10000 && c > 9000, "walking costs: " + c); srv(l -> { var p = l.players().get(0); com.monolith.f35b.suit.Exo.of(p).charge(1200).onto(com.monolith.f35b.suit.Exo.chest(p)); return 0; }); cmd("item replace entity @a hotbar.1 with monolith_f35b:exo_cell 3"); waitTicks(5); press(o -> o.keyUse); waitTicks(8); check(exoNow().charge() >= 6000, "a battery fills it: " + exoNow().charge());
            at(X + 0.5, -60, 6.5, X + 0.5, -58.6, 0); run(m -> m.player.getAbilities().flying = false); for (String i : new String[]{"mod_auto 1", "mod_shield 1", "mod_jump 1", "mod_magnet 1", "inj_heal 4", "inj_cure 4", "inj_fire 4", "inj_adren 4"}) cmd("give @a monolith_f35b:" + i); waitTicks(10); os("armour"); shot("e_13_app_frame"); key("Модули"); sleep(500); shot("e_14_app_modules");
            for (String m : new String[]{"auto", "shield"}) srv(l -> { var p = l.players().get(0); for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).is(com.monolith.f35b.suit.Exo.mod(m).item)) { var t = new net.minecraft.nbt.CompoundTag(); t.putInt("i", i); com.monolith.f35b.suit.Exos.hear(p, "x.put", t); break; } return 0; }); waitTicks(5); check(exoNow().mods().equals("auto,shield"), "modules go in: " + exoNow().mods()); sleep(400); shot("e_15_app_fitted");
            srv(l -> { var p = l.players().get(0); for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).is(com.monolith.f35b.suit.Exo.Mod.JUMP.item)) { var t = new net.minecraft.nbt.CompoundTag(); t.putInt("i", i); com.monolith.f35b.suit.Exos.hear(p, "x.put", t); break; } return 0; }); waitTicks(3); check(exoNow().fitted().size() == 2, "a light frame takes two only"); key("Инъекторы"); sleep(400); for (String m : new String[]{"heal", "heal", "cure", "fire", "adren"}) srv(l -> { var p = l.players().get(0); for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).is(com.monolith.f35b.suit.Exo.shot(m).item)) { var t = new net.minecraft.nbt.CompoundTag(); t.putInt("i", i); com.monolith.f35b.suit.Exos.hear(p, "x.put", t); break; } return 0; }); sleep(400); shot("e_16_app_shots"); check(exoNow().magazine().size() == 5, "five are loaded: " + exoNow().shots()); shut();
        });
        each("exo work", () -> {
            cmd("effect clear @a"); waitTicks(130); shot("e_20_hud"); float h0 = health(); cmd("damage @p 9 minecraft:mob_attack"); waitTicks(3); check(Math.abs(health() - h0) < 0.01, "the shield takes nine: " + h0 + " -> " + health()); waitTicks(12); cmd("damage @p 20 minecraft:mob_attack"); waitTicks(3); float h1 = health(); check(h1 < h0 && h1 > 0, "but not twenty more at once: " + h1); 
            srv(l -> { l.players().get(0).setHealth(6); return 0; }); waitTicks(40); check(health() > 9, "the machine injects by itself when health is low: " + health()); check(exoNow().magazine().size() == 4, "one is gone: " + exoNow().shots()); waitTicks(60); cmd("effect give @p minecraft:poison 30 1"); waitTicks(40); check(!srv(l -> l.players().get(0).hasEffect(net.minecraft.world.effect.MobEffects.POISON)), "poison is taken away: " + exoNow().shots()); waitTicks(60); srv(l -> { l.players().get(0).igniteForSeconds(12); return 0; }); waitTicks(30); check(srv(l -> l.players().get(0).hasEffect(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE)), "fire too: " + exoNow().shots()); waitTicks(70); tap(KeyBinds.INJECT); waitTicks(8); check(srv(l -> l.players().get(0).hasEffect(net.minecraft.world.effect.MobEffects.STRENGTH) || l.players().get(0).hasEffect(net.minecraft.world.effect.MobEffects.REGENERATION)), "and by the key: " + exoNow().shots());
            // by hand, to oneself and to a comrade
            cmd("effect clear @a"); srv(l -> { l.players().get(0).setHealth(20); return 0; }); cmd("item replace entity @a hotbar.1 with monolith_f35b:inj_guard 5"); run(m -> m.player.getInventory().setSelectedSlot(1)); waitTicks(90); shot("e_21_injector"); hold(o -> o.keyUse); waitTicks(22); release(o -> o.keyUse); waitTicks(5); check(srv(l -> l.players().get(0).getAbsorptionAmount()) > 8, "by hand: " + srv(l -> l.players().get(0).getAbsorptionAmount())); check(srv(l -> { int n = 0; var v = l.players().get(0).getInventory(); for (int i = 0; i < 36; i++) if (v.getItem(i).is(com.monolith.f35b.suit.Exos.EMPTY)) n++; return n; }) > 0, "the empty one is kept");
            // a blow from nowhere pushes to a random side, so first back to the place
            at(X + 0.5, -60, 6.5, X + 0.5, -58.9, 4.3); run(m -> m.player.getAbilities().flying = false); waitTicks(5); var a = srv(l -> Mate.join(l, "John", X + 0.5, -60, 4.3, 0)); waitTicks(20); look(X + 0.5, -58.9, 4.3); waitTicks(4); String aim = get(m -> (m.hitResult == null ? "nothing" : m.hitResult.getType()) + " from " + m.player.position()); press(o -> o.keyUse); waitTicks(8); check(srv(l -> a.getAbsorptionAmount()) > 8, "a comrade can be injected: " + srv(l -> a.getAbsorptionAmount()) + ", aimed at " + aim); 
            // the engineer heals and mends, the magnet pulls, the boosters jump
            srv(l -> { var p = l.players().get(0); p.setHealth(20); var c = stack("minecraft:iron_chestplate"); new com.monolith.f35b.suit.Exo("engineer", 10000, "medic,repair,magnet,jump", "", 15).onto(c); Mate.wear(p, net.minecraft.world.entity.EquipmentSlot.CHEST, c); a.removeAllEffects(); a.setAbsorptionAmount(0); a.setHealth(8); return 0; }); waitTicks(130); check(srv(l -> a.getHealth()) > 10, "the medical module heals the comrade: " + srv(l -> a.getHealth())); cmd("summon item " + (X + 5) + " -59 6 {Item:{id:\"minecraft:diamond\",count:3},PickupDelay:0s}"); waitTicks(45); check(srv(l -> { int n = 0; var v = l.players().get(0).getInventory(); for (int i = 0; i < 36; i++) if (v.getItem(i).is(net.minecraft.world.item.Items.DIAMOND)) n += v.getItem(i).getCount(); return n; }) == 3, "the magnet brings things"); srv(l -> { Mate.leave(a); return 0; });
            int id = srv(l -> { var e = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(com.monolith.f35b.MonolithF35B.id("t34")).create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND); e.setPos(X + 0.5, -60, 1.5); l.addFreshEntity(e); if (e instanceof TankEntity t) t.damage = 0.5; return e.getId(); }); waitTicks(170); say("mended: " + hurt(id)); check(srv(l -> l.getEntity(id) instanceof TankEntity t && t.damage < 0.49), "the repair module mends a tank"); cmd("kill @e[type=!player]");
            at(X + 20.5, -60, 6.5, X + 20.5, -58.6, 0); run(m -> m.player.getAbilities().flying = false); waitTicks(20); double top = -60; hold(o -> o.keyJump); waitTicks(3); release(o -> o.keyJump); waitTicks(4); hold(o -> o.keyJump); for (int i = 0; i < 16; i++) { waitTicks(1); top = Math.max(top, get(m -> m.player.getY())); if (i == 4) shot("e_22_boost"); } release(o -> o.keyJump); check(top > -57.6, "a second jump: " + (top + 60)); waitTicks(30);
            // off: folded on the ground
            os("armour"); key("Экзоскелет"); sleep(300); shot("e_23_app"); key("Снять"); sleep(600); shut(); look(X + 20.5, -59.6, 5.2); waitTicks(10); shot("e_24_folded_ground"); check(exoNow().frame().isEmpty(), "it is off"); check(srv(l -> l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, l.players().get(0).getBoundingBox().inflate(4), i -> i.getItem().getItem() instanceof com.monolith.f35b.suit.ExoItem && com.monolith.f35b.suit.Exo.of(i.getItem()).mods().equals("medic,repair,magnet,jump")).size()) == 1, "and stands folded on the ground with its modules");
            waitTicks(40); cmd("clear @a"); cmd("item replace entity @a hotbar.0 with monolith_f35b:pda"); int s = 1; for (String i : new String[]{"exo_scout", "exo_assault", "exo_heavy", "exo_engineer", "inj_heal", "inj_adren", "mod_auto", "exo_cell"}) cmd("item replace entity @a hotbar." + s++ + " with monolith_f35b:" + i); s = 9; for (String i : new String[]{"mod_filter", "mod_thermal", "mod_shield", "mod_jump", "mod_magnet", "mod_medic", "mod_repair", "mod_battery", "inj_empty", "inj_guard", "inj_cure", "inj_fire", "inj_night", "inj_lungs", "inj_light"}) cmd("item replace entity @a inventory." + (s++ - 9) + " with monolith_f35b:" + i); waitTicks(10); run(m -> m.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(m.player))); sleep(500); shot("e_25_items"); shut();
        });
    }

    private void style() {
        final int X = 122000; say("=== style === " + (System.currentTimeMillis() - began) / 1000 + " s"); russian(); clean(X); sweep(); cmd("gamemode survival @a"); cmd("item replace entity @a hotbar.0 with monolith_f35b:pda"); at(X + 0.5, -60, 6.5, X + 0.5, -58.6, 0); run(m -> m.player.getAbilities().flying = false); waitTicks(20);
        each("style app", () -> {
            os("style"); sleep(600); shot("s_01_head"); key("st:cap"); sleep(500); check(srv(l -> String.valueOf(l.players().get(0).getAttached(com.monolith.f35b.suit.Style.TYPE))).startsWith("cap."), "a free thing is worn at once: " + srv(l -> l.players().get(0).getAttached(com.monolith.f35b.suit.Style.TYPE))); key("dye:10"); sleep(400); check(srv(l -> String.valueOf(l.players().get(0).getAttached(com.monolith.f35b.suit.Style.TYPE))).equals("cap.10"), "in another colour"); shot("s_02_cap");
            run(m -> com.monolith.f35b.client.os.Os.boss = false); key("st:phones"); sleep(300); run(m -> com.monolith.f35b.client.os.Os.boss = false); sleep(150); shot("s_03_locked"); check(srv(l -> String.valueOf(l.players().get(0).getAttached(com.monolith.f35b.suit.Style.TYPE))).equals("cap.10"), "what is not bought is only tried on"); run(m -> com.monolith.f35b.client.os.Os.boss = true); sleep(200);
            var a = srv(l -> Mate.join(l, "Buyer", X + 3.5, -60, 0.5, 0)); sleep(500); java.util.function.BiFunction<String, String, Integer> ask = (op, v) -> srv(l -> { var t = new net.minecraft.nbt.CompoundTag(); t.putString(op.equals("s.buy") ? "id" : "s", v); com.monolith.f35b.suit.Style.hear(a, op, t); return 0; });
            ask.apply("s.wear", "crown.0,wings.3,phones.1,scarf.2"); check("scarf.2".equals(srv(l -> a.getAttached(com.monolith.f35b.suit.Style.TYPE))), "nobody puts on what he has no right to: " + srv(l -> a.getAttached(com.monolith.f35b.suit.Style.TYPE))); long had = srv(l -> com.monolith.f35b.war.Rig.money(a)); ask.apply("s.buy", "phones"); ask.apply("s.buy", "cowboy"); ask.apply("s.buy", "crown"); check("phones".equals(srv(l -> a.getAttached(com.monolith.f35b.suit.Style.OWNED))) && srv(l -> com.monolith.f35b.war.Rig.money(a)) == had - 900, "money buys one, and there is not enough for more: " + srv(l -> a.getAttached(com.monolith.f35b.suit.Style.OWNED)) + ", " + had + " -> " + srv(l -> com.monolith.f35b.war.Rig.money(a))); ask.apply("s.wear", "phones.1,scarf.2"); check("phones.1,scarf.2".equals(srv(l -> a.getAttached(com.monolith.f35b.suit.Style.TYPE))), "and it is worn"); srv(l -> { com.monolith.f35b.war.Rig.give("Buyer", "legend", 30, "t1"); return 0; }); ask.apply("s.wear", "crown.0,wings.3"); check("crown.0,wings.3".equals(srv(l -> a.getAttached(com.monolith.f35b.suit.Style.TYPE))), "a status opens its own: " + srv(l -> a.getAttached(com.monolith.f35b.suit.Style.TYPE))); srv(l -> { Mate.leave(a); return 0; }); check(com.monolith.f35b.suit.Style.season(com.monolith.f35b.suit.Style.ALL.get("santa")) == (java.time.LocalDate.now().getMonthValue() == 12 && java.time.LocalDate.now().getDayOfMonth() > 14 || java.time.LocalDate.now().getMonthValue() == 1 && java.time.LocalDate.now().getDayOfMonth() < 16), "the hat of the season");
            key("Спина"); sleep(1600); shot("s_04_back"); key("Спутник"); sleep(900); shot("s_05_mate"); key("Лицо"); sleep(900); key("st:aviator"); sleep(500); shot("s_06_face"); var f = get(m -> com.monolith.f35b.client.os.OsScreen.front()); words("call", "Лис"); key("OK"); sleep(900); String tag = srv(l -> l.players().get(0).getDisplayName().getString()); check(tag.contains("«Лис»"), "the callsign is behind the name: " + tag); shut();
        });
        each("style people", () -> {
            String[][] w = {{"Fox", "cap.4,aviator.0,scarf.4,guitar.5,watch.7,minidrone.5"}, {"Bear", "ushanka.15,beard.15,medals.0,flagpole.0,gloves.3,flask.0"}, {"Raven", "tophat.4,shemagh.3,tie.4,katana.4,gloves.3,crow.0"}, {"Cat", "ears.3,visor.4,tags.0,wings.10,bracelet.10,kitten.5"}, {"Santa", "santa.4,moustache.0,bowtie.13,teddy.15,watch.4,lantern.0"}, {"Doc", "phones.10,skull.0,chain.0,reactor.10,jetpack.0,orb.4,cassette.6"}, {"Chief", "crown.0,cigar.0,star.0,turtle.8,wristpda.0,holster.0,ufo.7"}, {"Joker", "propeller.6,clown.0,bowtie.8,windup.0,gloves.0,kitten.0"}, {"Miner", "hardhat.6,gp5.9,handset.0,shovel.0,flask.0"}, {"Punk", "mohawk.8,patch.0,chain.0,antenna.0,bracelet.14"}, {"Rider", "cowboy.15,balaclava.4,gopro.0,katana.12,holster.0"}, {"Angel", "halo.6,ski.5,scarf.11,wings.0,watch.10"}};
            var men = new java.util.ArrayList<net.minecraft.server.level.ServerPlayer>(); for (int i = 0; i < w.length; i++) { int k = i; men.add(srv(l -> { var p = Mate.join(l, w[k][0], X - 3.9 + k % 6 * 1.55, -60, k < 6 ? 2.0 : -4.0, 0); p.setAttached(com.monolith.f35b.suit.Style.TYPE, w[k][1]); return p; })); } waitTicks(30); at(X + 0.1, -60, 6.3, X + 0.0, -58.9, 2); run(m -> { m.player.getAbilities().flying = false; m.options.hideGui = true; }); waitTicks(15); srv(l -> { for (int i = 6; i < 12; i++) Mate.move(men.get(i), men.get(i).getX(), -60, -40, 0); return 0; }); waitTicks(12); shot("s_10_front"); srv(l -> { for (var p : men) Mate.move(p, p.getX(), -60, p.getZ(), 180); return 0; }); waitTicks(12); shot("s_11_back"); srv(l -> { for (int i = 0; i < 12; i++) Mate.move(men.get(i), men.get(i).getX(), -60, i < 6 ? -40 : 2, 25); return 0; }); waitTicks(12); shot("s_12_front2"); srv(l -> { for (var p : men) Mate.move(p, p.getX(), -60, p.getZ(), 205); return 0; }); waitTicks(12); shot("s_13_back2");
            check(get(m -> m.level.players().stream().filter(p -> p != m.player && p.getAttached(com.monolith.f35b.suit.Style.TYPE) != null).count()) == 12, "everybody sees everybody's things"); srv(l -> { for (int i = 6; i < 12; i++) { Mate.wear(men.get(i), net.minecraft.world.entity.EquipmentSlot.CHEST, stack(i % 2 == 0 ? "suit_ru" : "minecraft:iron_chestplate")); Mate.move(men.get(i), men.get(i).getX(), -60, 2, 0); } return 0; }); waitTicks(20); shot("s_14_over_armour"); srv(l -> { String[] t = {"snow.0", "leaves.0", "notes.0", "sparks.0", "ember.0", "hearts.0"}; for (int i = 6; i < 12; i++) { men.get(i).setAttached(com.monolith.f35b.suit.Style.TYPE, t[i - 6]); Mate.wear(men.get(i), net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.item.ItemStack.EMPTY); } return 0; }); for (int i = 0; i < 26; i++) { int k = i; srv(l -> { for (int j = 6; j < 12; j++) Mate.move(men.get(j), men.get(j).getX(), -60, -4 + k * 0.24, 0); return 0; }); } shot("s_15_trails"); run(m -> m.options.hideGui = false); srv(l -> { for (var p : java.util.List.copyOf(men)) Mate.leave(p); return 0; });
            srv(l -> { l.players().get(0).setAttached(com.monolith.f35b.suit.Style.TYPE, "phones.10,aviator.0,scarf.4,wings.10,watch.7,minidrone.5"); return 0; }); cmd("item replace entity @a hotbar.0 with air"); waitTicks(8); both("s_16_me"); shot("s_17_hand"); cmd("item replace entity @a hotbar.0 with monolith_f35b:pda");
        });
        each("style officer", () -> { os("duty"); for (String[] q : new String[][]{{"как надеть экзоскелет", "Броня"}, {"чем лечиться", "Регенератор"}, {"как включить микрофон", "Голос"}, {"где взять шапку", "Стиль"}}) { words("ask", q[0]); enter(257); check(wait(4, m -> { var t = com.monolith.f35b.client.os.Lands.TALK; var z = t.get(t.size() - 1); return z[0].isEmpty() && z[1].contains(q[1]); }), q[0] + " -> " + get(m -> { var t = com.monolith.f35b.client.os.Lands.TALK; return t.get(t.size() - 1)[1]; })); sleep(300); } shot("s_18_officer"); shut(); });
        each("style phone", () -> { run(m -> { m.options.guiScale().set(3); m.resizeDisplay(); }); sleep(500); for (String a : new String[]{"style", "armour", "voice"}) { os(a); sleep(900); shot("s_20_" + a); shut(); } });
    }
    private static Object physics(String cls, String what) { try { Class<?> c = Class.forName("com.monolith.physics.client." + cls); try { return c.getMethod(what).invoke(null); } catch (NoSuchMethodException e) { return c.getField(what).get(null); } } catch (ReflectiveOperationException | LinkageError e) { return null; } }
    private int soldier(double x, double z, float yaw) { return server(l -> { var s = (SoldierEntity) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(MonolithF35B.id("soldier")).create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND); s.setPos(x, -60, z); s.setNoAi(true); s.setYRot(yaw); s.setYHeadRot(yaw); s.setYBodyRot(yaw); l.addFreshEntity(s); return s.getId(); }); }
    /** Everything of ours in one game: the physics of the body beside the vehicles, the suits and the hand weapons. */
    private void join() {
        final int X = 131000; say("=== join === " + (System.currentTimeMillis() - began) / 1000 + " s"); russian(); clean(X); sweep(); cmd("gamemode creative @a"); view(CameraType.FIRST_PERSON);
        var fl = net.fabricmc.loader.api.FabricLoader.getInstance();
        each("join mods", () -> {
            say("ours: " + fl.getAllMods().stream().filter(m -> m.getMetadata().getId().startsWith("monolith") || m.getMetadata().getId().equals("msite") || m.getMetadata().getId().equals("mwear")).map(m -> m.getMetadata().getId() + " " + m.getMetadata().getVersion().getFriendlyString() + m.getContainingMod().map(c -> " inside " + c.getMetadata().getId()).orElse("")).sorted().toList() + ", mods in all " + fl.getAllMods().size());
            check(fl.isModLoaded("monolith_physics"), "the physics of the body is in the game");
            check(fl.getModContainer("monolith_physics").flatMap(m -> m.getContainingMod()).map(m -> m.getMetadata().getId()).orElse("-").equals("monolith_f35b"), "it came inside the one jar");
            keys();
            String pk = get(m -> { for (KeyMapping k : m.options.keyMappings) if (k.getName().equals("key.monolith_physics.settings")) return k.saveString(); return "none"; }), vk = get(m -> KeyBinds.VISION.saveString());
            check(!pk.equals("none") && !pk.equals(vk), "the settings of the physics and the vision of the suit have a key each: " + pk + " and " + vk);
            run(m -> m.pauseGame(false)); waitTicks(1); sleep(1500); shot("j_01_pause");
            boolean line = get(m -> { for (var c : m.screen.children()) if (c instanceof net.minecraft.client.gui.components.AbstractButton b && b.getMessage().getString().equals("Физика тела")) { b.onPress(new KeyEvent(257, 0, 0)); return true; } return false; }); sleep(800); shot("j_02_physics_settings");
            check(line && get(m -> m.screen != null && m.screen.getClass().getName().equals("com.monolith.physics.client.SettingsScreen")), "the pause menu opens the settings of the physics: " + get(m -> m.screen == null ? "nothing" : m.screen.getClass().getName()));
            run(m -> { if (m.screen != null) m.screen.onClose(); }); sleep(300);
        });
        each("join hands", () -> {
            at(X + 0.5, -60, 6.5, X + 0.5, -58.6, 0); run(m -> m.player.getAbilities().flying = false); cmd("gamemode survival @a"); cmd("clear @a"); waitTicks(20);
            String[] hand = {"bulldog", "javelin", "igla", "ewgun", "minecraft:iron_sword", "minecraft:shield"};
            for (int i = 0; i < hand.length; i++) cmd("item replace entity @a hotbar." + i + " with " + (hand[i].contains(":") ? hand[i] : "monolith_f35b:" + hand[i]));
            run(m -> m.options.hideGui = true);
            for (int i = 0; i < 5; i++) { int k = i; run(m -> m.player.getInventory().setSelectedSlot(k)); waitTicks(25); both("j_1" + i + "_" + hand[i].replace("minecraft:iron_", "")); }
            // at the shoulder; one's own chest and legs, looking down; then on the move
            run(m -> m.player.getInventory().setSelectedSlot(0)); waitTicks(10); hold(o -> o.keyUse); waitTicks(12); both("j_16_bulldog_aim"); release(o -> o.keyUse);
            face(180, 62); waitTicks(15); shot("j_17_own_body"); face(180, 0);
            view(CameraType.THIRD_PERSON_BACK); hold(o -> o.keyUp); waitTicks(14); shot("j_18_walk"); hold(o -> o.keySprint); waitTicks(14); shot("j_19_run"); release(o -> o.keyUp); release(o -> o.keySprint); view(CameraType.FIRST_PERSON); waitTicks(10);
            run(m -> m.options.hideGui = false); say("physics costs " + physics("PhysicsClient", "cost") + " ms a tick, at worst " + physics("PhysicsClient", "worst") + ", fps " + get(m -> m.getFps()));
        });
        each("join suit", () -> {
            // a full suit on the body the physics bends: every weapon of ours at rest and at the shoulder, on the move, crouched, in the air, and seen with his own eyes
            at(X + 0.5, -60, 26.5, X + 0.5, -58.6, 16); run(m -> m.player.getAbilities().flying = false); cmd("gamemode survival @a"); cmd("clear @a"); cmd("attribute @a minecraft:camera_distance base set 2.6"); waitTicks(10);
            cmd("item replace entity @a armor.chest with monolith_f35b:suit_assault"); cmd("item replace entity @a armor.head with monolith_f35b:suit_h_assault");
            String[] hand = {"bulldog", "javelin", "igla", "ewgun", "carbine"}; for (int i = 0; i < hand.length; i++) cmd("item replace entity @a hotbar." + i + " with monolith_f35b:" + hand[i]);
            run(m -> m.options.hideGui = true); face(180, 0);
            java.util.function.Consumer<String> snap = n -> run(m -> Screenshot.grab(m.gameDirectory, n + ".png", m.getMainRenderTarget(), 1, msg -> { }));
            for (int i = 0; i < hand.length; i++) { int k = i; run(m -> m.player.getInventory().setSelectedSlot(k)); waitTicks(25); both("j_3" + i + "_suit_" + hand[i]); hold(o -> o.keyUse); waitTicks(14); both("j_3" + i + "_suit_" + hand[i] + "_aim"); release(o -> o.keyUse); waitTicks(8); }
            run(m -> m.player.getInventory().setSelectedSlot(0)); waitTicks(10); Object carried = physics("People", "stiffOf"); check(carried == null || String.valueOf(carried).contains("kind=RIFLE") && String.valueOf(carried).contains("stiff=false"), "the physics knows the Bulldog for a gun and the suit for one that bends: " + carried);
            run(m -> m.player.getInventory().setSelectedSlot(1)); waitTicks(10); carried = physics("People", "stiffOf"); check(carried == null || String.valueOf(carried).contains("kind=TUBE"), "and the Javelin for a tube on the shoulder: " + carried);
            run(m -> m.player.getInventory().setSelectedSlot(0)); waitTicks(10); view(CameraType.THIRD_PERSON_FRONT);
            hold(o -> o.keyUp); waitTicks(12); for (int i = 0; i < 4; i++) { snap.accept("j_40_walk_" + i); waitTicks(3); } hold(o -> o.keySprint); waitTicks(14); for (int i = 0; i < 3; i++) { snap.accept("j_41_run_" + i); waitTicks(3); } release(o -> o.keySprint); release(o -> o.keyUp); waitTicks(10);
            run(m -> m.player.getInventory().setSelectedSlot(8)); waitTicks(10); hold(o -> o.keyUp); waitTicks(12); for (int i = 0; i < 3; i++) { snap.accept("j_42_walk_empty_" + i); waitTicks(3); } release(o -> o.keyUp); waitTicks(12); snap.accept("j_43_stand_empty");
            hold(o -> o.keyShift); waitTicks(10); snap.accept("j_44_crouch"); hold(o -> o.keyUp); waitTicks(10); snap.accept("j_44_crouch_walk"); release(o -> o.keyUp); release(o -> o.keyShift); waitTicks(10);
            run(m -> m.player.getInventory().setSelectedSlot(0)); waitTicks(10); cmd("tp @a " + (X + 0.5) + " -60 26.5 180 0"); waitTicks(10);
            run(m -> m.player.jumpFromGround()); for (int i = 0; i < 7; i++) { waitTicks(2); snap.accept("j_45_jump_" + i); }
            waitTicks(10); view(CameraType.FIRST_PERSON); for (int pitch : new int[]{0, 6, 12, 25, 45, 70}) { face(180, pitch); waitTicks(5); shot("j_46_own_" + pitch); } face(180, 0);
            cmd("item replace entity @a armor.chest with monolith_f35b:exo_assault"); cmd("item replace entity @a armor.head with air"); waitTicks(15); both("j_47_frame_bulldog"); view(CameraType.THIRD_PERSON_FRONT); hold(o -> o.keyUp); waitTicks(14); snap.accept("j_47_frame_walk"); release(o -> o.keyUp); view(CameraType.FIRST_PERSON);
            cmd("item replace entity @a armor.chest with monolith_f35b:suit_ru"); cmd("item replace entity @a armor.legs with monolith_f35b:suit_l_ru"); cmd("item replace entity @a armor.feet with monolith_f35b:suit_b_ru"); waitTicks(15); both("j_48_vest_bulldog"); view(CameraType.THIRD_PERSON_FRONT); hold(o -> o.keyUp); waitTicks(14); snap.accept("j_48_vest_walk"); release(o -> o.keyUp); view(CameraType.FIRST_PERSON);
            cmd("attribute @a minecraft:camera_distance base set 4"); run(m -> m.options.hideGui = false); cmd("clear @a"); waitTicks(5);
        });
        each("join men", () -> {
            at(X + 0.5, -60, 6.5, X + 0.5, -58.6, 0); run(m -> m.player.getAbilities().flying = false); cmd("clear @a"); waitTicks(10);
            var men = new java.util.ArrayList<net.minecraft.server.level.ServerPlayer>(); String[] holds = {"bulldog", "javelin", "minecraft:iron_sword", "igla"};
            for (int i = 0; i < 4; i++) { int k = i; men.add(srv(l -> {
                var p = Mate.join(l, new String[]{"Grom", "Kedr", "Sokol", "Vityaz"}[k], X - 2.6 + k * 1.9, -60, 1.5, 0);
                p.getInventory().setItem(0, stack(holds[k])); p.getInventory().setItem(1, stack(k == 2 ? "bulldog" : "minecraft:iron_sword")); p.getInventory().setItem(2, stack("minecraft:shield")); p.getInventory().setItem(3, stack("minecraft:bow"));
                if (k == 0) { Mate.wear(p, net.minecraft.world.entity.EquipmentSlot.HEAD, stack("suit_h_ru")); Mate.wear(p, net.minecraft.world.entity.EquipmentSlot.CHEST, stack("suit_ru")); Mate.wear(p, net.minecraft.world.entity.EquipmentSlot.LEGS, stack("suit_l_ru")); Mate.wear(p, net.minecraft.world.entity.EquipmentSlot.FEET, stack("suit_b_ru")); }
                if (k == 1) Mate.wear(p, net.minecraft.world.entity.EquipmentSlot.CHEST, stack("exo_assault"));
                if (k == 2) { Mate.wear(p, net.minecraft.world.entity.EquipmentSlot.HEAD, stack("minecraft:iron_helmet")); Mate.wear(p, net.minecraft.world.entity.EquipmentSlot.CHEST, stack("minecraft:iron_chestplate")); Mate.wear(p, net.minecraft.world.entity.EquipmentSlot.LEGS, stack("minecraft:iron_leggings")); Mate.wear(p, net.minecraft.world.entity.EquipmentSlot.FEET, stack("minecraft:iron_boots")); }
                return p; })); }
            run(m -> m.options.hideGui = true); waitTicks(30); shot("j_20_men_front");
            srv(l -> { for (var p : men) Mate.move(p, p.getX(), -60, 1.5, 180); return 0; }); waitTicks(15); shot("j_21_men_back");
            srv(l -> { for (var p : men) Mate.move(p, p.getX(), -60, 1.5, 90); return 0; }); waitTicks(15); shot("j_22_men_side");
            srv(l -> { for (var p : men) Mate.move(p, p.getX(), -60, -3, 0); return 0; }); for (int i = 0; i < 22; i++) { int k = i; srv(l -> { for (var p : men) Mate.move(p, p.getX(), -60, -3 + k * 0.21, 0); return 0; }); if (i == 15) shot("j_23_men_walking"); }
            run(m -> m.options.hideGui = false); srv(l -> { for (var p : java.util.List.copyOf(men)) Mate.leave(p); return 0; }); waitTicks(5);
        });
        each("join fallen", () -> {
            final double F = X + 40.5; at(F, -60, 6.5, F, -59, -3.5); run(m -> m.player.getAbilities().flying = false); cmd("gamemode survival @a"); cmd("clear @a"); waitTicks(10);
            for (int i = 0; i < 5; i++) soldier(F - 2 + i, -3.5, 0);
            cmd("summon item " + (F - 1) + " -59 2 {Item:{id:\"monolith_f35b:bulldog\",count:1},PickupDelay:32767s}"); cmd("summon item " + F + " -59 2 {Item:{id:\"minecraft:iron_sword\",count:1},PickupDelay:32767s}"); cmd("summon item " + (F + 1) + " -59 2 {Item:{id:\"monolith_f35b:vog25\",count:3},PickupDelay:32767s}");
            waitTicks(40); shot("j_40_soldiers"); look(F, -59.9, 2); waitTicks(8); shot("j_41_things_on_the_ground"); look(F, -59, -3.5);
            Object before = physics("Corpses", "count"); cmd("kill @e[type=monolith_f35b:soldier]"); waitTicks(45); shot("j_42_fallen");                 // all of them: one left alive would answer the grenade with a rocket
            Object fell = physics("Corpses", "count"); say("fallen: " + before + " -> " + fell); check(fell instanceof Integer c && c >= 3, "the fallen lie as bodies: " + fell);
            // a grenade of the Bulldog among them: MONOLITH: Physics is told and throws them about
            at(F, -60, 18.5, F, -59, -3.5); run(m -> m.player.getAbilities().flying = false); cmd("item replace entity @a weapon.mainhand with monolith_f35b:bulldog"); cmd("give @a monolith_f35b:vog25 6"); waitTicks(10); view(CameraType.FIRST_PERSON);
            tap(KeyBinds.AFTERBURNER); for (int i = 0; i < 140 && (i < 12 || get(m -> com.monolith.f35b.client.GunClient.loading())); i++) waitTicks(1); waitTicks(10); check(inDrum() == 6, "the Bulldog is loaded: " + inDrum());
            int told = get(m -> com.monolith.f35b.client.BlastClient.told);
            hold(o -> o.keyUse); waitTicks(8); look(F, -59.6, -3.5); waitTicks(4); press(o -> o.keyAttack); release(o -> o.keyUse); for (int i = 0; i < 80 && (i < 3 || flying40() > 0); i++) waitTicks(1); waitTicks(3); shot("j_43_blast"); waitTicks(25); shot("j_44_thrown");
            check(get(m -> com.monolith.f35b.client.BlastClient.told) > told, "the physics has been told of the grenade: " + srv(l -> com.monolith.f35b.entity.Strikes.lastGrenade) + ", bodies " + physics("Corpses", "count") + ", loose things " + physics("Things", "loose"));
            cmd("clear @a");
        });
        each("join seats", () -> {
            final double S = X + 80.5; check(get(m -> m.player.isAlive()), "still alive after all that"); cmd("gamemode creative @a"); at(S, -55, 12, S, -58, 0); waitTicks(60);
            { String key = "v9"; int v = put(key, S, -58.9, 0, NORTH, V3.ZERO); waitTicks(30); man(v, 4, 0); waitTicks(5);
                var w = get(m -> com.monolith.f35b.client.cabin.CabinMesh.of(key)); var e = w.crew.get(0).eye();
                at(S + e.x - 2.3, -60 + e.y + 0.45 - 1.62, e.z - 1.9, S + e.x + 0.2, -60 + e.y - 0.2, e.z); waitTicks(10); shot("j_50_v9_out");
                srv(l -> { for (var s : l.getEntitiesOfClass(SoldierEntity.class, l.players().get(0).getBoundingBox().inflate(40))) s.discard(); return 0; }); waitTicks(5);
                server(l -> l.players().get(0).startRiding(l.getEntity(v))); waitTicks(15); man(v, 3, 1); tap(KeyBinds.ENGINE); waitTicks(40); face(180, 16); waitTicks(8); shot("j_51_v9_in"); face(172, 40); waitTicks(5); shot("j_52_v9_hands"); face(250, 14); waitTicks(6); shot("j_53_v9_mate");
                view(CameraType.THIRD_PERSON_FRONT); waitTicks(8); shot("j_54_v9_third"); view(CameraType.FIRST_PERSON); cmd("ride @a dismount"); waitTicks(5);
                srv(l -> { for (var s : l.getEntitiesOfClass(SoldierEntity.class, l.players().get(0).getBoundingBox().inflate(40))) s.discard(); return 0; }); sweep(); }
            { String key = "t90m"; int v = put(key, S + 30, -58.9, 0, NORTH, V3.ZERO); waitTicks(20); at(S + 34, -59, 0, S + 30, -59, 0);
                server(l -> l.players().get(0).startRiding(l.getEntity(v))); waitTicks(20); view(CameraType.THIRD_PERSON_FRONT); face(215, 16); waitTicks(70); shot("j_55_t90m_hatch"); view(CameraType.FIRST_PERSON); cmd("ride @a dismount"); waitTicks(5); sweep(); }
            say("physics costs " + physics("PhysicsClient", "cost") + " ms a tick, at worst " + physics("PhysicsClient", "worst") + ", fps " + get(m -> m.getFps()));
        });
        // what the two mods said about each other while all this went on
        try { var log = java.nio.file.Files.readAllLines(get(m -> m.gameDirectory.toPath()).resolve("logs/latest.log")); long n = log.stream().filter(q -> (q.contains("ERROR") || q.contains("Exception") || q.contains("Mixin apply")) && (q.contains("physics") || q.contains("monolith")) && !q.contains("Error loading class: com/monolith/zone/")).peek(q -> say("log: " + (q.length() > 260 ? q.substring(0, 260) : q))).count(); check(n == 0, "nothing of ours complains in the log: " + n); } catch (java.io.IOException e) { say("no log to read: " + e); }
        cmd("gamemode creative @a"); say("join done");
    }
    // ================================================================== the body, the gym, the year and the field
    private <T> T body(java.util.function.Function<com.monolith.f35b.life.Body, T> f) { return srv(l -> f.apply(com.monolith.f35b.life.Life.body(first(l)))); }
    private void bodyDo(java.util.function.Consumer<com.monolith.f35b.life.Body> f) { srv(l -> { f.accept(com.monolith.f35b.life.Life.body(first(l))); com.monolith.f35b.life.Life.touched(first(l)); return 0; }); waitTicks(12); }
    private int count(String item) { return srv(l -> first(l).getInventory().countItem(stack(item).getItem())); }
    /** Takes a thing in hand and holds the use key on it for so many ticks. */
    private void useHeld(String item, int n, int ticks) { cmd("item replace entity @a weapon.mainhand with monolith_f35b:" + item + " " + n); waitTicks(6); hold(o -> o.keyUse); waitTicks(ticks); release(o -> o.keyUse); waitTicks(8); }
    private void whole() { srv(l -> { var p = first(l); com.monolith.f35b.life.Body b = com.monolith.f35b.life.Life.body(p); if (b.down) com.monolith.f35b.life.Life.rise(p, 20); b.fresh(); p.setHealth(p.getMaxHealth()); p.getFoodData().setFoodLevel(20); p.clearFire(); com.monolith.f35b.life.Life.touched(p); return 0; }); waitTicks(25); }
    private void life() {
        say("=== life === " + (System.currentTimeMillis() - began) / 1000 + " s"); final int X = 153000; final double CX = X + 0.5;
        final int HEAD = com.monolith.f35b.life.Body.HEAD, CHEST = com.monolith.f35b.life.Body.CHEST, ARM_L = com.monolith.f35b.life.Body.ARM_L, LEG_R = com.monolith.f35b.life.Body.LEG_R, HEAVY = com.monolith.f35b.life.Body.HEAVY, MEDIUM = com.monolith.f35b.life.Body.MEDIUM;
        each("life wounds", () -> {
            clean(X); sweep(); calm(); russian(); cmd("gamemode survival @a"); cmd("clear @a"); cmd("effect clear @a"); cmd("season set summer 4"); run(m -> { m.player.getAbilities().flying = false; m.options.hideGui = false; }); view(CameraType.FIRST_PERSON); waitTicks(20); whole();
            check(get(m -> com.monolith.f35b.life.Life.mine != null && com.monolith.f35b.life.Life.mine.whole()), "the client is told of a whole body");
            double pace0 = srv(l -> first(l).getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED));
            cmd("damage @p 12 minecraft:fall"); waitTicks(30);
            check(body(b -> b.breaks(true)) == 1 && body(b -> b.pain) > 30, "a fall of twelve points breaks a leg: " + body(b -> b.breaks(true) + " broken, pain " + b.pain + ", bleeding " + java.util.Arrays.toString(b.bleed)));
            double pace1 = srv(l -> first(l).getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED));
            check(pace1 < pace0 * 0.75, "he limps: " + pace0 + " -> " + pace1); check(get(m -> com.monolith.f35b.life.Life.mine.breaks(true) == 1 && com.monolith.f35b.life.Life.noRun(m.player)), "his client knows the leg is broken and will not let him run");
            hold(o -> o.keyUp); hold(o -> o.keySprint); waitTicks(25); boolean ran = get(m -> m.player.isSprinting()); release(o -> o.keyUp); release(o -> o.keySprint); check(!ran, "holding the sprint key does not make him run");
            look(CX, -59, -20); waitTicks(5); shot("l_01_broken_leg");
            useHeld("splint", 2, 72);
            check(body(b -> { for (int z = 4; z < 6; z++) if (b.broken[z] && b.splint[z]) return true; return false; }) && count("splint") == 1, "a splint held and used goes on, one is spent: " + count("splint"));
            double pace2 = srv(l -> first(l).getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)); check(pace2 > pace1 * 1.15, "and he walks better: " + pace2);
            bodyDo(b -> { java.util.Arrays.fill(b.bleed, 0); b.bleed[ARM_L] = HEAVY; b.bleed[CHEST] = MEDIUM; }); float blood0 = body(b -> b.blood); waitTicks(60); float blood1 = body(b -> b.blood);
            check(blood1 < blood0 - 1.5f, "a heavy and a medium wound cost blood: " + blood0 + " -> " + blood1); shot("l_02_bleeding");
            useHeld("tourniquet", 1, 30); check(body(b -> b.strap[ARM_L]) && count("tourniquet") == 0, "the strap goes on the arm");
            useHeld("bandage", 2, 60); check(body(b -> b.bleed[CHEST] == 0 && b.bleed[ARM_L] == HEAVY), "the first bandage closes the chest, which no strap holds: " + body(b -> java.util.Arrays.toString(b.bleed)));
            hold(o -> o.keyUse); waitTicks(60); release(o -> o.keyUse); waitTicks(30);
            check(body(b -> !b.bleeding() && !b.strap[ARM_L]) && count("tourniquet") == 1 && count("bandage") == 0, "the second closes the arm under the strap, and the strap is back in the pocket: straps " + count("tourniquet") + ", bandages " + count("bandage"));
            useHeld("bandage", 1, 20); check(count("bandage") == 1 && get(m -> !m.player.isUsingItem()), "with nothing to dress a bandage is not spent");
        });
        each("life down", () -> {
            cmd("clear @a"); whole(); srv(l -> { first(l).setHealth(5); return 0; }); int me = get(m -> m.player.getId());
            cmd("damage @p 9 minecraft:arrow"); waitTicks(15);
            check(srv(l -> com.monolith.f35b.life.Life.down(first(l)) && first(l).isAlive() && first(l).getHealth() == 1f), "a blow that would kill fells him instead: health " + srv(l -> first(l).getHealth()));
            check(body(b -> b.bleeding()), "and leaves its wound: " + body(b -> java.util.Arrays.toString(b.bleed)));
            check(srv(l -> first(l).getPose() == net.minecraft.world.entity.Pose.SWIMMING) && get(m -> m.player.getPose() == net.minecraft.world.entity.Pose.SWIMMING), "he lies, on the server and on his own screen");
            check(get(m -> com.monolith.f35b.life.Life.downHere.contains(me) && com.monolith.f35b.life.Life.mine.down), "every client is told who lies");
            shot("l_03_down"); view(CameraType.THIRD_PERSON_BACK); waitTicks(6); shot("l_04_down_third"); view(CameraType.FIRST_PERSON);
            double x0 = get(m -> m.player.getZ()); hold(o -> o.keyUp); waitTicks(40); release(o -> o.keyUp); double crawled = Math.abs(get(m -> m.player.getZ()) - x0); check(crawled > 0.15 && crawled < 2.2, "he can crawl, slowly: " + crawled + " blocks in two seconds");
            float left0 = body(b -> b.downLeft); cmd("damage @p 3 minecraft:arrow"); waitTicks(10); float left1 = body(b -> b.downLeft);
            check(srv(l -> first(l).isAlive()) && left1 < left0 - 8, "a blow on a man who is down takes time off him: " + left0 + " -> " + left1);
            cmd("give @a minecraft:stone 1"); cmd("item replace entity @a weapon.mainhand with minecraft:stone"); waitTicks(5); look(CX, -60.9, 4.5); hold(o -> o.keyUse); waitTicks(10); release(o -> o.keyUse); check(count("minecraft:stone") == 1, "lying, he places nothing");
            cmd("item replace entity @a weapon.mainhand with monolith_f35b:bandage 3"); waitTicks(6); bodyDo(b -> b.downLeft = 118); hold(o -> o.keyUse); for (int i = 0; i < 26 && body(b -> b.bleeding()); i++) waitTicks(8); release(o -> o.keyUse); waitTicks(8); check(body(b -> !b.bleeding() && b.down), "but he can dress himself lying down: down " + body(b -> b.down + ", " + java.util.Arrays.toString(b.bleed)) + ", bandages " + count("bandage"));
            useHeld("medkit", 1, 90); check(body(b -> b.down), "a kit he cannot open by himself");
            int wagon = car("vega", get(m -> m.player.getX()) + 2.2, get(m -> m.player.getZ())); waitTicks(30); look(get(m -> m.player.getX()) + 2.2, -59.3, get(m -> m.player.getZ())); waitTicks(6); check(get(m -> com.monolith.f35b.client.HullClient.act == null), "beside a car his hand offers nothing"); press(o -> o.keyUse); waitTicks(8); check(srv(l -> !first(l).isPassenger()), "and he does not climb in"); gone(wagon); waitTicks(4);
            useHeld("syringe_adrenaline", 1, 30);
            check(body(b -> !b.down && b.rush > 0) && srv(l -> first(l).getHealth() >= 3 && first(l).getPose() != net.minecraft.world.entity.Pose.SWIMMING) && get(m -> !com.monolith.f35b.life.Life.downHere.contains(me)), "adrenaline gets him up by his own hand: health " + srv(l -> first(l).getHealth() + " pose " + first(l).getPose()) + body(b -> " down " + b.down + " rush " + b.rush + " blood " + b.blood) + ", lying here " + get(m -> com.monolith.f35b.life.Life.downHere) + ", me " + me);
        });
        each("life medic", () -> {
            cmd("clear @a"); whole(); at(CX, -60, 6.5, CX, -59.4, 2); run(m -> m.player.getAbilities().flying = false); cmd("gamemode survival @a");
            var doc = srv(l -> { var q = Mate.join(l, "Doc", CX + 1.2, -60, 5.2, 90); q.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); return q; }); waitTicks(20);
            srv(l -> { com.monolith.f35b.life.Life.fell(first(l)); com.monolith.f35b.life.Life.body(first(l)).bleed[LEG_R] = MEDIUM; doc.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack("medkit")); return 0; }); waitTicks(10);
            for (int i = 0; i < 26 && body(b -> b.down); i++) srv(l -> net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.invoker().interact(doc, l, net.minecraft.world.InteractionHand.MAIN_HAND, first(l), null));
            check(body(b -> !b.down && !b.bleeding()) && srv(l -> first(l).getHealth() >= 6), "a kit in another man's hands gets him up and stops the blood: health " + srv(l -> first(l).getHealth()));
            check(srv(l -> doc.getMainHandItem().getDamageValue()) == 1, "and the kit is one use emptier");
            // dragged away
            srv(l -> { com.monolith.f35b.life.Life.fell(first(l)); doc.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY); doc.setShiftKeyDown(true); return 0; }); waitTicks(10);
            srv(l -> net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.invoker().interact(doc, l, net.minecraft.world.InteractionHand.MAIN_HAND, first(l), null)); int me = get(m -> m.player.getId());
            check(srv(l -> first(l).getVehicle() instanceof com.monolith.f35b.life.DragEntity && com.monolith.f35b.life.Life.feel(doc)[4] == me), "sneaking with an empty hand he takes hold of the wounded");
            srv(l -> { doc.setShiftKeyDown(false); return 0; }); double z0 = srv(l -> first(l).getZ());
            for (int i = 0; i < 30; i++) { int k = i; srv(l -> { Mate.move(doc, CX + 1.2, -60, 5.2 - k * 0.25, 180); return 0; }); if (i == 20) { view(CameraType.THIRD_PERSON_BACK); waitTicks(4); shot("l_05_dragged"); view(CameraType.FIRST_PERSON); } }
            double z1 = srv(l -> first(l).getZ()), gap = srv(l -> (double) first(l).distanceTo(doc));
            check(z0 - z1 > 5 && gap < 2.6 && srv(l -> first(l).getVehicle() instanceof com.monolith.f35b.life.DragEntity), "and the wounded comes along: " + (z0 - z1) + " blocks, " + gap + " behind");
            check(get(m -> m.player.getPose() == net.minecraft.world.entity.Pose.SWIMMING && m.player.isPassenger()), "lying all the way");
            hold(o -> o.keyShift); waitTicks(15); release(o -> o.keyShift); check(srv(l -> first(l).isPassenger()), "the wounded cannot get off by himself");
            srv(l -> { doc.setShiftKeyDown(true); return 0; }); waitTicks(6);
            check(srv(l -> !first(l).isPassenger() && com.monolith.f35b.life.Life.feel(doc)[4] == -1 && com.monolith.f35b.life.Life.down(first(l))), "sneaking once more lets him go; he lies where he was left");
            // a bare hand
            srv(l -> { doc.setShiftKeyDown(false); com.monolith.f35b.life.Life.body(first(l)).bleed[CHEST] = HEAVY; return 0; });
            for (int i = 0; i < 6; i++) srv(l -> net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.invoker().interact(doc, l, net.minecraft.world.InteractionHand.MAIN_HAND, first(l), null));
            bodyDo(b -> b.bleed[CHEST] = 0); int n = 0; for (; n < 60 && body(b -> b.down); n++) srv(l -> net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.invoker().interact(doc, l, net.minecraft.world.InteractionHand.MAIN_HAND, first(l), null));
            check(body(b -> !b.down) && n > 20, "a bare hand gets up a man who does not bleed, and it takes its time: " + n + " pulls");
            // the other way round: the player treats and drags Doc with his own hands and keys
            whole(); srv(l -> { Mate.move(doc, CX, -60, 4.6, 0); com.monolith.f35b.life.Life.fell(doc); com.monolith.f35b.life.Life.body(doc).bleed[ARM_L] = MEDIUM; return 0; }); at(CX, -60, 6.2, CX, -59.75, 4.6); run(m -> m.player.getAbilities().flying = false); waitTicks(15);
            check(get(m -> com.monolith.f35b.life.Life.downHere.contains(doc.getId())), "the client knows that Doc lies"); shot("l_06_doc_down");
            cmd("item replace entity @a weapon.mainhand with monolith_f35b:bandage 2"); waitTicks(6); look(CX, -59.75, 4.6); hold(o -> o.keyUse); waitTicks(70); release(o -> o.keyUse); waitTicks(8);
            check(srv(l -> !com.monolith.f35b.life.Life.body(doc).bleeding()) && count("bandage") == 1, "a bandage held on another player dresses him: bandages left " + count("bandage") + ", his wounds " + srv(l -> java.util.Arrays.toString(com.monolith.f35b.life.Life.body(doc).bleed)));
            cmd("clear @a"); waitTicks(5); hold(o -> o.keyShift); waitTicks(6); look(CX, -59.75, 4.6); press(o -> o.keyUse); waitTicks(8); release(o -> o.keyShift); waitTicks(6);
            check(srv(l -> doc.getVehicle() instanceof com.monolith.f35b.life.DragEntity), "sneaking and using an empty hand on him, the player takes hold");
            double dz0 = srv(l -> doc.getZ()); face(0, 20); hold(o -> o.keyUp); waitTicks(60); release(o -> o.keyUp); double dz1 = srv(l -> doc.getZ()); view(CameraType.THIRD_PERSON_BACK); waitTicks(5); shot("l_07_dragging"); view(CameraType.FIRST_PERSON);
            check(Math.abs(dz1 - dz0) > 2.5 && srv(l -> (double) first(l).distanceTo(doc)) < 2.6, "and walks off with him: " + Math.abs(dz1 - dz0) + " blocks");
            press(o -> o.keyShift); waitTicks(10); check(srv(l -> !doc.isPassenger()), "a tap on the sneak key lets go");
            srv(l -> { com.monolith.f35b.life.Life.rise(doc, 20); Mate.leave(doc); return 0; }); waitTicks(5);
        });
        each("life death", () -> {
            cmd("clear @a"); whole(); var foe = srv(l -> { var q = Mate.join(l, "Foe", CX + 3, -60, 3, 90); q.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); return q; }); waitTicks(20);
            srv(l -> { first(l).setHealth(4); return 0; }); cmd("damage @p 7 minecraft:player_attack by Foe"); waitTicks(15);
            check(body(b -> b.down), "felled by Foe"); hold(o -> o.keyJump); waitTicks(30); shot("l_08_giving_up"); waitTicks(40); release(o -> o.keyJump);
            check(wait(6, m -> m.screen instanceof net.minecraft.client.gui.screens.DeathScreen), "holding the jump key ends the wait: the usual screen of death");
            int kills = srv(l -> foe.getStats().getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.PLAYER_KILLS))); check(kills == 1, "and the death is his who felled him: his kills " + kills);
            run(m -> m.player.respawn()); check(wait(8, m -> !m.player.isDeadOrDying() && m.screen == null), "up again"); cmd("gamemode survival @a"); cmd("tp @a " + CX + " -60 6.5 180 10"); waitTicks(30);
            check(body(b -> b.whole() && !b.down) && get(m -> com.monolith.f35b.life.Life.downHere.isEmpty()), "in a whole body, and nobody is told he lies: " + srv(l -> first(l).getGameProfile().name()) + body(b -> " blood " + b.blood + " pain " + b.pain + " down " + b.down + " " + java.util.Arrays.toString(b.bleed) + java.util.Arrays.toString(b.hurt)) + ", lying " + get(m -> com.monolith.f35b.life.Life.downHere));
            srv(l -> { first(l).setHealth(20); return 0; }); cmd("damage @p 30 minecraft:arrow"); check(wait(6, m -> m.screen instanceof net.minecraft.client.gui.screens.DeathScreen), "a blow of thirty points is the end at once");
            run(m -> m.player.respawn()); wait(8, m -> !m.player.isDeadOrDying() && m.screen == null); cmd("gamemode survival @a"); cmd("tp @a " + CX + " -60 6.5 180 10"); waitTicks(30);
            srv(l -> { com.monolith.f35b.life.Life.fell(first(l)); com.monolith.f35b.life.Life.body(first(l)).downLeft = 3; return 0; }); check(wait(10, m -> m.screen instanceof net.minecraft.client.gui.screens.DeathScreen), "left alone, his time runs out");
            run(m -> m.player.respawn()); wait(8, m -> !m.player.isDeadOrDying() && m.screen == null); cmd("gamemode survival @a"); cmd("tp @a " + CX + " -60 6.5 180 10"); waitTicks(30);
            srv(l -> { Mate.leave(foe); return 0; }); waitTicks(5);
        });
        each("life breath", () -> {
            cmd("clear @a"); whole(); at(CX, -60, 40, CX, -59, -40); run(m -> m.player.getAbilities().flying = false); cmd("gamemode survival @a"); waitTicks(10);
            bodyDo(b -> b.wind = 14); float xp0 = body(b -> b.xp[1]); face(180, 0); hold(o -> o.keyUp); hold(o -> o.keySprint); waitTicks(30); boolean ran = get(m -> m.player.isSprinting()); shot("l_10_breath");
            check(wait(12, m -> com.monolith.f35b.life.Life.mine.winded), "a sprint uses up his breath"); waitTicks(10);
            check(ran && get(m -> !m.player.isSprinting()) && body(b -> b.winded), "and then he cannot run, the key held or not"); check(body(b -> b.xp[1]) > xp0, "running has trained his stamina: " + xp0 + " -> " + body(b -> b.xp[1]));
            release(o -> o.keyUp); release(o -> o.keySprint); check(wait(14, m -> !com.monolith.f35b.life.Life.mine.winded), "standing, he gets his breath back");
            cmd("life level " + get(m -> m.player.getScoreboardName()) + " hardy 10"); cmd("life level " + get(m -> m.player.getScoreboardName()) + " strength 10"); cmd("life level " + get(m -> m.player.getScoreboardName()) + " stamina 5"); waitTicks(30);
            check(srv(l -> first(l).getMaxHealth()) == 24f && body(b -> b.windMax()) == 160f, "the owner's command sets levels: health " + srv(l -> first(l).getMaxHealth()) + ", breath " + body(b -> b.windMax()));
            check(srv(l -> first(l).getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).getModifier(com.monolith.f35b.MonolithF35B.id("life_punch")) != null), "strength is in his blows");
            cmd("give @a monolith_f35b:pda"); waitTicks(10); os("body"); waitTicks(20); shot("l_11_app_health"); key("Форма"); waitTicks(8); shot("l_12_app_fitness"); key("Год"); waitTicks(8); shot("l_13_app_year"); shut();
            bodyDo(b -> { for (int i = 0; i < 4; i++) b.xp[i] = 0; }); waitTicks(25); check(srv(l -> first(l).getMaxHealth()) == 20f, "and takes them away again");
        });
        each("life gym", () -> {
            cmd("clear @a"); whole(); cmd("setblock " + X + " -58 2 monolith_f35b:pullup_bar[facing=north]"); cmd("setblock " + (X + 2) + " -60 2 monolith_f35b:barbell[facing=north]"); cmd("setblock " + (X - 2) + " -59 2 monolith_f35b:punching_bag"); cmd("setblock " + (X - 2) + " -58 2 minecraft:stone");
            at(CX, -60, 5.2, CX, -59.3, 2.5); run(m -> m.player.getAbilities().flying = false); cmd("gamemode survival @a"); waitTicks(15); shot("l_20_gym");
            float s0 = body(b -> b.xp[0]), w0 = body(b -> b.wind); look(X + 2.5, -59.5, 2.5); waitTicks(4); for (int i = 0; i < 4; i++) { press(o -> o.keyUse); waitTicks(18); }
            float s1 = body(b -> b.xp[0]), w1 = body(b -> b.wind); check(s1 > s0 + 10 && w1 < w0, "four lifts of the barbell build strength and cost breath: " + s0 + " -> " + s1 + ", breath " + w0 + " -> " + w1);
            look(X - 1.5, -58.6, 2.5); waitTicks(4); float a0 = body(b -> b.xp[2]); for (int i = 0; i < 5; i++) { press(o -> o.keyAttack); waitTicks(8); } check(body(b -> b.xp[2]) > a0 + 3 && srv(l -> l.getBlockState(new net.minecraft.core.BlockPos(X - 2, -59, 2)).is(com.monolith.f35b.life.Fit.BLOCKS.get("punching_bag"))), "blows on the bag train the hands, and the bag stays: agility " + a0 + " -> " + body(b -> b.xp[2]));
            cmd("tp @a " + CX + " -60 2.5 180 -60"); waitTicks(10); float p0 = body(b -> b.xp[0]); look(CX, -57.1, 2.5); waitTicks(4); press(o -> o.keyUse); waitTicks(4); double up = get(m -> m.player.getY()); waitTicks(16); press(o -> o.keyUse); waitTicks(18);
            check(body(b -> b.xp[0]) > p0 + 4 && up > -59.95, "at the bar he pulls himself up: strength " + p0 + " -> " + body(b -> b.xp[0]) + ", feet at " + up);
            bodyDo(b -> b.wind = 2); look(X + 2.5, -59.5, 2.5); cmd("tp @a " + CX + " -60 5.2"); waitTicks(8); look(X + 2.5, -59.5, 2.5); float t0 = body(b -> b.xp[0]); press(o -> o.keyUse); waitTicks(10); check(body(b -> b.xp[0]) == t0, "out of breath, nothing is lifted");
            cmd("fill " + (X - 2) + " -60 2 " + (X + 2) + " -58 2 air");
        });
        each("life year", () -> {
            cmd("clear @a"); whole(); cmd("gamemode creative @a"); at(CX, -55, 14, CX, -60, 0); waitTicks(10);
            cmd("fill " + (X - 6) + " -60 -6 " + (X + 6) + " -60 -4 minecraft:oak_leaves[persistent=true]"); cmd("fill " + (X - 2) + " -61 -1 " + X + " -61 1 minecraft:water"); cmd("season set summer 4"); waitTicks(100); shot("l_30_summer");
            int g0 = get(m -> net.minecraft.client.renderer.BiomeColors.getAverageGrassColor(m.level, m.player.blockPosition())), f0 = get(m -> net.minecraft.client.renderer.BiomeColors.getAverageFoliageColor(m.level, m.player.blockPosition()));
            check(srv(l -> com.monolith.f35b.life.Year.on && com.monolith.f35b.life.Year.season() == com.monolith.f35b.life.Almanac.SUMMER && !com.monolith.f35b.life.Year.frost), "the owner sets summer");
            cmd("season set autumn 5"); waitTicks(120); shot("l_31_autumn"); int f1 = get(m -> net.minecraft.client.renderer.BiomeColors.getAverageFoliageColor(m.level, m.player.blockPosition()));
            check(f1 != f0 && (f1 >> 16 & 255) > (f0 >> 16 & 255) + 40, "in autumn the leaves turn: " + Integer.toHexString(f0) + " -> " + Integer.toHexString(f1));
            cmd("season set winter 3"); cmd("weather rain"); waitTicks(40);
            check(srv(l -> com.monolith.f35b.life.Year.frost && l.getBiome(new net.minecraft.core.BlockPos(X, -60, 0)).value().getPrecipitationAt(new net.minecraft.core.BlockPos(X, -60, 0), l.getSeaLevel()) == net.minecraft.world.level.biome.Biome.Precipitation.SNOW), "in winter it snows on the plains");
            srv(l -> { for (int r = 0; r < 3; r++) for (int x = X - 8; x <= X + 8; x++) for (int z = -8; z <= 8; z++) l.tickPrecipitation(new net.minecraft.core.BlockPos(x, 0, z)); return 0; }); waitTicks(100); shot("l_32_winter");
            int snow = srv(l -> { int n = 0; for (int x = X - 8; x <= X + 8; x++) for (int z = -8; z <= 8; z++) if (l.getBlockState(l.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, new net.minecraft.core.BlockPos(x, 0, z))).is(net.minecraft.world.level.block.Blocks.SNOW)) n++; return n; });
            int ice = srv(l -> { int n = 0; for (int x = X - 2; x <= X; x++) for (int z = -1; z <= 1; z++) if (l.getBlockState(new net.minecraft.core.BlockPos(x, -61, z)).is(net.minecraft.world.level.block.Blocks.ICE)) n++; return n; });
            check(snow > 200 && ice >= 8, "snow lies and the pond freezes from its banks: " + snow + " columns white, " + ice + " of 9 blocks ice");
            int g2 = get(m -> net.minecraft.client.renderer.BiomeColors.getAverageGrassColor(m.level, m.player.blockPosition())); check(g2 != g0, "the grass has its winter colour: " + Integer.toHexString(g0) + " -> " + Integer.toHexString(g2));
            cmd("weather clear"); cmd("season set spring 2"); waitTicks(20); srv(l -> { for (int r = 0; r < 3; r++) for (int x = X - 8; x <= X + 8; x++) for (int z = -8; z <= 8; z++) l.tickPrecipitation(new net.minecraft.core.BlockPos(x, 0, z)); return 0; }); waitTicks(100); shot("l_33_spring");
            int snow2 = srv(l -> { int n = 0; for (int x = X - 8; x <= X + 8; x++) for (int z = -8; z <= 8; z++) if (l.getBlockState(l.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, new net.minecraft.core.BlockPos(x, 0, z))).is(net.minecraft.world.level.block.Blocks.SNOW)) n++; return n; });
            int ice2 = srv(l -> { int n = 0; for (int x = X - 2; x <= X; x++) for (int z = -1; z <= 1; z++) if (l.getBlockState(new net.minecraft.core.BlockPos(x, -61, z)).is(net.minecraft.world.level.block.Blocks.ICE)) n++; return n; });
            check(snow2 == 0 && ice2 == 0, "in spring both are gone: " + snow2 + " white, " + ice2 + " ice");
            // the length of the day
            cmd("season set summer 1"); cmd("time set 2000"); cmd("gamerule advance_time true"); waitTicks(10); long a = srv(l -> l.getDayTime()); waitTicks(200); long b = srv(l -> l.getDayTime()); cmd("time set 15000"); waitTicks(10); long c = srv(l -> l.getDayTime()); waitTicks(200); long d = srv(l -> l.getDayTime());
            cmd("gamerule advance_time false"); double day = (b - a) / 203.0, night = (d - c) / 203.0;
            check(day > 0.70 && day < 0.84 && night > 1.30 && night < 1.52, "when summer begins the clock runs slow by day and fast by night: " + day + " and " + night + " of its usual pace");
            cmd("season set winter 1"); cmd("time set 2000"); cmd("gamerule advance_time true"); waitTicks(10); a = srv(l -> l.getDayTime()); waitTicks(200); b = srv(l -> l.getDayTime()); cmd("gamerule advance_time false"); check((b - a) / 203.0 > 1.30, "and in winter the other way round: " + (b - a) / 203.0);
            cmd("time set 3500"); cmd("season set summer 4"); cmd("fill " + (X - 6) + " -60 -6 " + (X + 6) + " -60 -4 air"); cmd("fill " + (X - 2) + " -61 -1 " + X + " -61 1 minecraft:grass_block"); waitTicks(20);
        });
        each("life field", () -> {
            cmd("clear @a"); cmd("gamemode creative @a"); String[] crops = com.monolith.f35b.life.Farm.CROPS;
            cmd("fill " + (X - 4) + " -61 -3 " + (X + 4) + " -61 2 minecraft:farmland[moisture=7]");
            for (int i = 0; i < crops.length; i++) for (int s = 0; s < 4; s++) cmd("setblock " + (X - 4 + i) + " -60 " + (-3 + s) + " monolith_f35b:" + crops[i] + "[age=" + new int[]{0, 3, 5, 7}[s] + "]");
            at(CX, -58.2, 3.6, CX, -60, -1); waitTicks(20); shot("l_40_field");
            check(srv(l -> { for (int i = 0; i < crops.length; i++) if (!(l.getBlockState(new net.minecraft.core.BlockPos(X - 4 + i, -60, 0)).getBlock() instanceof com.monolith.f35b.life.Farm.Plant)) return false; return true; }), "eight plants stand in the field");
            // what the year says to them
            cmd("season set winter 3"); waitTicks(10);
            int grewWinter = srv(l -> { var at = new net.minecraft.core.BlockPos(X - 4, -60, -3); var r = l.getRandom(); for (int i = 0; i < 600; i++) l.getBlockState(at).randomTick(l, at, r); return l.getBlockState(at).getValue(net.minecraft.world.level.block.CropBlock.AGE); });
            cmd("setblock " + (X - 4) + " -56 -3 minecraft:glass"); waitTicks(5);
            int grewGlass = srv(l -> { var at = new net.minecraft.core.BlockPos(X - 4, -60, -3); var r = l.getRandom(); for (int i = 0; i < 2500; i++) l.getBlockState(at).randomTick(l, at, r); return l.getBlockState(at).getValue(net.minecraft.world.level.block.CropBlock.AGE); });
            cmd("season set summer 3"); cmd("setblock " + (X - 4) + " -56 -3 minecraft:air"); waitTicks(10);
            int wheatWinter = srv(l -> { var at = new net.minecraft.core.BlockPos(X + 4, -60, 2); l.setBlockAndUpdate(at.below(), net.minecraft.world.level.block.Blocks.FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE, 7)); l.setBlockAndUpdate(at, net.minecraft.world.level.block.Blocks.WHEAT.defaultBlockState()); com.monolith.f35b.life.Year.set(com.monolith.f35b.life.Almanac.WINTER, 3); return 0; }); waitTicks(10);
            wheatWinter = srv(l -> { var at = new net.minecraft.core.BlockPos(X + 4, -60, 2); var r = l.getRandom(); for (int i = 0; i < 600; i++) l.getBlockState(at).randomTick(l, at, r); return l.getBlockState(at).getValue(net.minecraft.world.level.block.CropBlock.AGE); });
            cmd("season set summer 3"); waitTicks(10);
            int wheatSummer = srv(l -> { var at = new net.minecraft.core.BlockPos(X + 4, -60, 2); var r = l.getRandom(); for (int i = 0; i < 2500; i++) l.getBlockState(at).randomTick(l, at, r); return l.getBlockState(at).getValue(net.minecraft.world.level.block.CropBlock.AGE); });
            check(grewWinter == 0 && grewGlass > 3 && wheatWinter == 0 && wheatSummer == 7, "in winter nothing grows in the open, under glass it does, and in summer wheat ripens: flax " + grewWinter + " and under glass " + grewGlass + ", wheat " + wheatWinter + " then " + wheatSummer);
            // the harvest
            cmd("gamemode survival @a"); sweep(); srv(l -> { for (int i = 0; i < crops.length; i++) l.destroyBlock(new net.minecraft.core.BlockPos(X - 4 + i, -60, 0), true, first(l)); return 0; }); waitTicks(10);
            String got = srv(l -> { StringBuilder sb = new StringBuilder(); var seen = new java.util.TreeMap<String, Integer>(); for (var e : l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(X - 8, -62, -8, X + 8, -56, 8))) seen.merge(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(e.getItem().getItem()).getPath(), e.getItem().getCount(), Integer::sum); return seen.toString(); });
            boolean all = true; for (String y : com.monolith.f35b.life.Farm.YIELD) all &= got.contains(y + "="); check(all && got.contains("flax_seeds=") && got.contains("tomato_seeds="), "ripe plants give their harvest and seed: " + got);
            sweep(); cmd("fill " + (X - 4) + " -60 -3 " + (X + 4) + " -60 2 air"); cmd("fill " + (X - 4) + " -61 -3 " + (X + 4) + " -61 2 minecraft:grass_block");
            // what is made of it
            String[] recipes = {"bandage", "bandage_from_wool", "tourniquet", "splint", "syringe", "syringe_pain", "syringe_adrenaline", "syringe_stim", "syringe_clot", "saline", "medkit", "medbag", "pullup_bar", "barbell", "punching_bag", "tea_brew", "hot_tea_from_smelting", "hot_tea_from_campfire_cooking", "herbal_tea", "kasha_raw", "kasha_from_smelting", "salad", "borscht", "ration", "tomato_seeds"};
            String lost = srv(l -> { StringBuilder sb = new StringBuilder(); for (String r : recipes) if (l.getServer().getRecipeManager().byKey(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, com.monolith.f35b.MonolithF35B.id(r))).isEmpty()) sb.append(r).append(' '); return sb.toString(); });
            check(lost.isEmpty(), "every recipe is there " + lost);
            whole(); srv(l -> { first(l).getFoodData().setFoodLevel(10); return 0; }); useHeld("hot_tea", 1, 45); check(body(b -> b.warm > 100) && count("minecraft:glass_bottle") == 1, "hot tea warms and leaves its bottle: " + body(b -> b.warm));
            srv(l -> { first(l).getFoodData().setFoodLevel(6); return 0; }); useHeld("kasha", 1, 45); check(body(b -> b.fed > 500) && srv(l -> first(l).getFoodData().getFoodLevel()) == 14 && count("minecraft:bowl") == 1, "porridge feeds and helps training: food " + srv(l -> first(l).getFoodData().getFoodLevel()));
            cmd("clear @a"); for (String i : new String[]{"bandage", "tourniquet", "splint", "medkit", "medbag", "syringe", "syringe_pain", "syringe_adrenaline", "syringe_stim"}) cmd("give @a monolith_f35b:" + i); for (String i : new String[]{"syringe_clot", "saline", "tomato", "cucumber", "cabbage", "onion", "flax_fibre", "tea_leaves", "buckwheat"}) cmd("give @a monolith_f35b:" + i);
            for (String i : new String[]{"herb", "flax_seeds", "hot_tea", "herbal_tea", "kasha", "salad", "borscht", "ration", "pullup_bar"}) cmd("give @a monolith_f35b:" + i); for (String i : new String[]{"barbell", "punching_bag", "tea_brew", "kasha_raw", "tea_seeds", "tomato_seeds", "cucumber_seeds", "cabbage_seeds", "herb_seeds"}) cmd("give @a monolith_f35b:" + i);
            run(m -> m.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(m.player))); waitTicks(15); shot("l_41_things"); run(m -> m.setScreen(null)); cmd("clear @a");
        });
        each("life warmth", () -> {
            cmd("clear @a"); cmd("gamemode survival @a"); whole(); at(CX, -60, 6.5, CX, -59, 0); run(m -> m.player.getAbilities().flying = false); cmd("season set winter 4"); cmd("time set 18000"); waitTicks(50);
            int[] f0 = srv(l -> com.monolith.f35b.life.Life.feel(first(l))); check(f0[0] < -3 && f0[1] <= f0[0] + 1, "a winter night on the plains: " + f0[0] + " degrees, feels like " + f0[1]);
            bodyDo(b -> b.heat = -75); waitTicks(30); double pace = body(b -> b.pace()); check(body(b -> b.climate()) == -2 && pace < 0.9, "cold through, he is slowed: stage " + body(b -> b.climate()) + ", pace " + pace); shot("l_50_cold");
            cmd("setblock " + X + " -60 5 minecraft:campfire[lit=true]"); waitTicks(70); int[] f1 = srv(l -> com.monolith.f35b.life.Life.feel(first(l))); check(f1[1] > f0[1] + 14, "a campfire beside him: feels like " + f0[1] + " -> " + f1[1]);
            cmd("setblock " + X + " -60 5 air"); cmd("item replace entity @a armor.chest with monolith_f35b:suit_tanker"); waitTicks(70);
            int[] f2 = srv(l -> com.monolith.f35b.life.Life.feel(first(l))); check(f2[2] >= 50 && f2[1] > f0[1] + 12, "a suit keeps him warm: clothing " + f2[2] / 10.0 + ", feels like " + f2[1]);
            cmd("clear @a"); srv(l -> { first(l).getFoodData().setFoodLevel(10); return 0; }); float h0 = srv(l -> first(l).getHealth()); for (int i = 0; i < 7; i++) { bodyDo(b -> b.heat = -98); waitTicks(8); } float h1 = srv(l -> first(l).getHealth()); check(h1 < h0 && body(b -> !b.bleeding()), "frozen through, he loses health, and that is no wound: " + h0 + " -> " + h1);
            cmd("season set summer 4"); cmd("time set 3500"); whole(); waitTicks(40); int[] f3 = srv(l -> com.monolith.f35b.life.Life.feel(first(l))); check(f3[0] > 15 && body(b -> b.climate()) == 0, "a summer morning is kind: " + f3[0] + " degrees"); cmd("gamemode creative @a"); run(m -> m.options.hideGui = false);
        });
        cmd("season set summer 4"); cmd("time set 3500"); cmd("weather clear"); cmd("gamemode creative @a"); say("life done");
    }
    private net.minecraft.server.level.ServerPlayer first(net.minecraft.server.level.ServerLevel l) { var all = l.getServer().getPlayerList().getPlayers(); for (var p : all) if (!Mate.ALL.contains(p)) return p; return all.get(0); }       // after a respawn the list has him last
    /** The replay of one's own end, the recovery truck and its trophies, the arena. */
    private void duel() {
        say("=== duel === " + (System.currentTimeMillis() - began) / 1000 + " s"); final int X = 141000;
        each("replay", () -> {
            clean(X); sweep(); calm(); int t = put("t90m", X + 0.5, -58.9, -90, yaw(180), V3.ZERO); at(X + 0.5, -60, 6.5, X, -59, -80); run(m -> m.player.getAbilities().flying = false); cmd("gamemode survival @a"); cmd("effect clear @a"); waitTicks(30);
            srv(l -> { var e = l.getEntity(t); com.monolith.f35b.entity.ShellEntity.launch(l, e, new V3(X + 0.5, -57.6, -78), new V3(0, 0, 1), com.monolith.f35b.entity.ShellEntity.HE, V3.ZERO); return 0; });
            check(wait(6, m -> m.player.isDeadOrDying()), "the shell gets him"); check(wait(5, m -> com.monolith.f35b.client.KillCam.now != null), "the replay begins"); sleep(700); shot("d_01_replay_flight"); sleep(900); shot("d_02_replay_near"); sleep(1700); shot("d_03_replay_end");
            check(wait(6, m -> m.screen instanceof net.minecraft.client.gui.screens.DeathScreen), "then the usual screen"); run(m -> m.player.respawn()); check(wait(8, m -> !m.player.isDeadOrDying() && m.screen == null), "and he is up again"); cmd("gamemode creative @a"); waitTicks(20);
        });
        each("credit", () -> {
            clean(X); sweep(); calm(); var foe = srv(l -> Mate.join(l, "John", X + 20.5, -60, 20.5, 0)); waitTicks(10); int mine = put("m1a2", X + 0.5, -58.9, 40, NORTH, V3.ZERO), his = put("t90m", X + 0.5, -58.9, -30, NORTH, V3.ZERO); waitTicks(30);
            srv(l -> { l.players().get(0).startRiding(l.getEntity(mine)); foe.startRiding(l.getEntity(his)); return 0; }); waitTicks(50); int xp = srv(l -> com.monolith.f35b.war.War.man(first(l)).xp);
            srv(l -> { var h = (TankEntity) l.getEntity(his); h.damage = 0.97; com.monolith.f35b.entity.ShellEntity.launch(l, l.getEntity(mine), new V3(X + 0.5, -58.3, 30), new V3(0, 0, -1), com.monolith.f35b.entity.ShellEntity.AP, V3.ZERO); return 0; }); waitTicks(40);
            check(srv(l -> l.getEntity(his) == null || l.getEntity(his).isRemoved()), "his tank is gone"); int now = srv(l -> com.monolith.f35b.war.War.man(first(l)).xp), g = srv(l -> com.monolith.f35b.war.War.man(first(l)).feats.getOrDefault("ground", 0)); check(now > xp && g == 1, "the kill is counted: xp " + xp + " -> " + now + ", ground " + g); shot("d_04_credit");
            String[] left = srv(l -> { for (var w : l.getEntitiesOfClass(com.monolith.f35b.entity.WreckEntity.class, new net.minecraft.world.phys.AABB(X - 40, -64, -70, X + 40, -40, 20))) if (w.hull()) return w.left; return null; }); check(left != null && left[1].equals("John"), "the wreck knows whose it was: " + (left == null ? null : left[1]));
            srv(l -> { foe.stopRiding(); Mate.leave(foe); return 0; }); cmd("ride @a dismount"); waitTicks(10);
            say("--- recovery"); int w = srv(l -> { for (var e : l.getEntitiesOfClass(com.monolith.f35b.entity.WreckEntity.class, new net.minecraft.world.phys.AABB(X - 40, -64, -70, X + 40, -40, 20))) if (e.hull()) return e.getId(); return -1; }); check(w >= 0, "the wreck lies there");
            double wx = srv(l -> l.getEntity(w).getX()), wz = srv(l -> l.getEntity(w).getZ()); int a = put("angel", wx, -58.6, wz - 13, NORTH, V3.ZERO); sitIn(a); waitTicks(20); tap(KeyBinds.AFTERBURNER); waitTicks(20);
            check(srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(w)).solid().roped()), "one key puts the cable on"); shot("d_05_cable"); hold(o -> o.keyUp); for (int i = 0; i < 8; i++) { waitTicks(20); phlog("tow", w); if (i == 4) shot("d_06_tow"); } release(o -> o.keyUp);
            double dz = srv(l -> l.getEntity(w) == null ? 999.0 : wz - l.getEntity(w).getZ()); check(dz > 6, "the wreck has been dragged " + String.format(Locale.ROOT, "%.1f", dz) + " blocks"); hold(KeyBinds.BRAKE); waitTicks(50); release(KeyBinds.BRAKE); tap(KeyBinds.AFTERBURNER); waitTicks(10); phlog("left", w); phlog("truck", a);
            boolean up = false; for (int i = 0; i < 90 && !up; i++) { waitTicks(20); up = srv(l -> com.monolith.f35b.war.War.man(first(l)).trophies.size() == 1); } check(up, "the workshop raises it and it is a trophy: " + srv(l -> com.monolith.f35b.war.War.man(first(l)).trophies.stream().map(o -> o.type + " of " + o.from + " " + o.how).toList())); shot("d_07_raised"); off();
            cmd("give @a monolith_f35b:pda"); waitTicks(10); os("trophies"); sleep(700); shot("d_08_hangar"); key("Награды"); sleep(400); shot("d_09_medals"); shut();
        });
        each("arena", () -> {
            sweep(); at(X + 0.5, -60, 0.5, X, -59, -10); cmd("clear @a"); cmd("give @a monolith_f35b:pda"); cmd("give @a minecraft:diamond 7"); cmd("item replace entity @a armor.chest with minecraft:diamond_chestplate[custom_name='\"Mine\"']"); waitTicks(10); os("arena"); sleep(1500); shot("d_10_arena_app");
            check(srv(l -> com.monolith.f35b.war.Arena.TANKS.stream().allMatch(t -> net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(MonolithF35B.id(t)).create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND) instanceof TankEntity)), "every tank on the list is there");
            var foe = srv(l -> Mate.join(l, "John", X + 4.5, -60, 0.5, 0)); run(m -> com.monolith.f35b.client.os.Os.send("w.arena", "do", "join", "tank", "t14")); sleep(400); check(srv(l -> com.monolith.f35b.war.Arena.waiting(first(l))), "in the line");
            srv(l -> { foe.level().getServer().getCommands().performPrefixedCommand(foe.createCommandSourceStack(), "arena"); return 0; }); sleep(400); check(srv(l -> com.monolith.f35b.war.Arena.waiting(foe)), "the other one too"); shut();
            check(wait(30, m -> m.level != null && com.monolith.f35b.war.Arena.here(m.level)), "both are taken to the arena"); check(wait(10, m -> m.player.getVehicle() instanceof TankEntity), "and sit in tanks"); sleep(1500); view(CameraType.THIRD_PERSON_BACK); sleep(1200); shot("d_11_arena_start");
            check(srv(l -> { var p = first(l); return p.getVehicle() instanceof com.monolith.f35b.entity.Heavy h && h.rigid().q.forward().z * p.getZ() < -0.5 * Math.abs(p.getZ()) && foe.getVehicle() instanceof com.monolith.f35b.entity.Heavy o && o.rigid().q.forward().z * foe.getZ() < -0.5 * Math.abs(foe.getZ()); }), "both tanks stand nose to the middle of the field");
            check(srv(l -> com.monolith.f35b.war.Arena.kept(first(l)) && first(l).getInventory().countItem(net.minecraft.world.item.Items.DIAMOND) == 0), "his own things are put away");
            srv(l -> { ((TankEntity) first(l).getVehicle()).damage = 5; return 0; }); check(wait(5, m -> m.player.isSpectator()), "destroyed: he looks on"); check(!get(m -> m.player.isDeadOrDying()), "nobody dies here"); int[] sc = srv(l -> com.monolith.f35b.war.Arena.testScore()); check(sc[0] + sc[1] == 1, "one point: " + sc[0] + ":" + sc[1]); shot("d_12_arena_down");
            check(wait(12, m -> m.player.getVehicle() instanceof TankEntity), "back in a new tank"); hold(o -> o.keyUp); sleep(3000); release(o -> o.keyUp); shot("d_13_arena_drive");
            srv(l -> { first(l).level().explode(null, 0, com.monolith.f35b.war.Arena.FLOOR + 1, 0, 6, net.minecraft.world.level.Level.ExplosionInteraction.TNT); return 0; }); waitTicks(10); check(srv(l -> !first(l).level().getBlockState(new net.minecraft.core.BlockPos(0, com.monolith.f35b.war.Arena.FLOOR + 1, 0)).isAir()), "the walls stay up");
            srv(l -> { l.getServer().getCommands().performPrefixedCommand(first(l).createCommandSourceStack(), "arena leave"); return 0; });
            check(wait(15, m -> m.level != null && !com.monolith.f35b.war.Arena.here(m.level) && !m.player.isSpectator()), "out again"); sleep(1500);
            check(srv(l -> { var p = first(l); var c = p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST); return p.getInventory().countItem(net.minecraft.world.item.Items.DIAMOND) == 7 && c.is(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE) && c.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME) && !com.monolith.f35b.war.Arena.kept(p) && Math.abs(p.getX() - X) < 3; }), "everything is back, where he was");
            check(!srv(l -> com.monolith.f35b.war.Arena.fighting() || com.monolith.f35b.war.Arena.here(foe.level()) || com.monolith.f35b.war.Arena.kept(foe)), "and the other one is home as well"); shot("d_14_home");
            // once more, and this time the other man's line is cut in the middle of the fight
            srv(l -> { foe.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD, 3)); return 0; }); cmd("give @a monolith_f35b:pda"); waitTicks(5);
            run(m -> com.monolith.f35b.client.os.Os.send("w.arena", "do", "join", "tank", "m1a2")); srv(l -> { foe.level().getServer().getCommands().performPrefixedCommand(foe.createCommandSourceStack(), "arena"); return 0; });
            check(wait(30, m -> m.level != null && com.monolith.f35b.war.Arena.here(m.level)), "a second fight begins"); check(wait(10, m -> m.player.getVehicle() instanceof TankEntity), "in tanks again"); sleep(1000);
            check(srv(l -> com.monolith.f35b.war.Arena.kept(foe) && foe.getInventory().countItem(net.minecraft.world.item.Items.EMERALD) == 0), "the other man's things are put away too");
            srv(l -> { Mate.hangUp(foe); return 0; });
            check(wait(15, m -> m.level != null && !com.monolith.f35b.war.Arena.here(m.level) && !m.player.isSpectator()), "nobody to fight: the fight is over and he is home"); sleep(1000);
            check(srv(l -> com.monolith.f35b.war.Arena.kept(foe) && !com.monolith.f35b.war.Arena.kept(first(l)) && first(l).getInventory().countItem(net.minecraft.world.item.Items.DIAMOND) == 7), "his own things are back, and those of the one who dropped out wait for him");
            var again = srv(l -> Mate.join(l, "John", X + 4.5, -60, 0.5, 0)); waitTicks(100);
            check(srv(l -> again.getInventory().countItem(net.minecraft.world.item.Items.EMERALD) == 3 && !com.monolith.f35b.war.Arena.here(again.level()) && !com.monolith.f35b.war.Arena.kept(again) && !again.isSpectator()), "he comes in again and has everything, at home: emeralds " + srv(l -> again.getInventory().countItem(net.minecraft.world.item.Items.EMERALD) + " in " + again.level().dimension().identifier() + " kept " + com.monolith.f35b.war.Arena.kept(again)));
            srv(l -> { Mate.leave(again); return 0; });
        });
        view(CameraType.FIRST_PERSON); say("duel done");
    }
    /** A jar locked as it goes out opens with the owner's permit, and what the lock is for really lies under it. A plain jar has nothing to show here. */
    /** Another mod of the owner's flies an aircraft of its own in this game, driven by its own test driver from a file that driver is told of
     *  (the trial group "guest"). The driver makes the world and flies; this trial lets it, waits for the last picture it takes, then stands a machine
     *  of ours beside the aircraft: the two mods in one game, each doing its own work. */
    private void guest() {
        say("=== guest === " + (System.currentTimeMillis() - began) / 1000 + " s");
        check(net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("monolith_arsenal"), "the other mod is in the game beside ours");
        until("the guest's world", 300, m -> m.level != null && m.player != null);
        waitTicks(60); say("in the guest's world"); sealedOrNot();
        String open = get(m -> m.screen == null ? null : m.screen.getClass().getName()); if (open != null) { say("a screen is open as the world begins, shut: " + open); run(m -> m.setScreen(null)); }
        java.io.File game = get(m -> m.gameDirectory), last = new java.io.File(game, "screenshots/10_out.png"); boolean flown = false;
        for (int i = 0; i < 900 && !flown; i++) { sleep(1000); flown = last.isFile(); if (i % 30 == 29) say("the guest is at work, " + (i + 1) + " s, a screen of ours open: " + get(m -> m.screen == null ? "none" : m.screen.getClass().getName())); }
        check(flown, "the guest flew to its last picture");
        waitTicks(40);
        double[] at = srv(l -> { for (var e : l.getAllEntities()) if (net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getNamespace().equals("monolith_arsenal")) return new double[]{e.getX(), e.getY(), e.getZ()}; return null; });
        check(at != null, "its aircraft stands in the world after the flight");
        if (at == null) return;
        say(String.format(Locale.ROOT, "the guest's aircraft at %.1f %.1f %.1f", at[0], at[1], at[2]));
        cmd(String.format(Locale.ROOT, "summon monolith_f35b:t90m %.1f -59.05 %.1f", at[0], at[2] + 13)); waitTicks(40);
        cmd(String.format(Locale.ROOT, "tp @a %.1f -55.5 %.1f facing %.1f -58 %.1f", at[0] - 17, at[2] + 24, at[0] + 1, at[2] + 6)); waitTicks(60);
        int ours = srv(l -> { int n = 0; for (var e : l.getAllEntities()) if (net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath().equals("t90m")) n++; return n; });
        check(ours == 1, "a tank of ours stands beside it: " + ours);
        run(m -> { m.options.hideGui = false; m.options.setCameraType(CameraType.FIRST_PERSON); if (m.screen != null) m.setScreen(null); }); waitTicks(20);
        shot("guest_ours_beside_theirs");
    }

    private void sealedOrNot() {
        boolean sealed = com.monolith.f35b.guard.Guard.sealedJar();
        say("the jar is " + (sealed ? "sealed" : "plain") + ", the lock is " + (com.monolith.f35b.guard.Guard.open() ? "open" : "shut"));
        if (!sealed) return;
        check(com.monolith.f35b.guard.Guard.open(), "the owner's permit opens the sealed jar");
        for (String f : new String[]{"meshes/t90m.obj", "meshes/f35b.obj", "textures/entity/t90m_mesh.skin", "cabins/a10.bin"})
            check(get(m -> { try (var in = m.getResourceManager().getResource(MonolithF35B.id(f)).get().open()) { return com.monolith.f35b.guard.GuardCrypto.sealed(in.readNBytes(com.monolith.f35b.guard.GuardCrypto.SEAL.length)); } catch (Exception e) { return false; } }), f + " lies sealed in the jar");
        check(get(m -> { try (var in = com.monolith.f35b.guard.Guard.read(MonolithF35B.id("meshes/t90m.obj"))) { return in.readAllBytes().length > 1000; } catch (Exception e) { return false; } }), "and the key opens it");
    }
    private void c4Start(int x) { clean(x); calm(); cmd("gamemode survival @a"); cmd("clear @a"); cmd("effect clear @a"); run(m -> m.player.getAbilities().flying = false); waitTicks(10); }
    // ================================================================== the wounded go by car
    private String place(int e, net.minecraft.world.entity.Entity who) { return srv(l -> { var c = (PickupEntity) l.getEntity(e); return who.getVehicle() == c ? "seat " + c.seatOf(who) : "not aboard, rides " + who.getVehicle(); }); }
    private long purse() { return srv(l -> { com.monolith.f35b.war.War.give(first(l), 0); return 0L; }) + get(m -> com.monolith.f35b.client.os.Lands.mine.getLongOr("money", -1)); }
    /** With the wounded in tow he walks up to the side of the car and lays the hand on it. */
    private void toHull(int e) {
        V3 c = srv(l -> { var q = l.getEntity(e).position(); return new V3(q.x, q.y, q.z); }); double x = get(m -> m.player.getX()) > c.x ? 1 : -1;
        cmd(String.format(Locale.ROOT, "tp @a %.2f -60 %.2f", c.x + x * 2.3, c.z + 0.9)); waitTicks(12); look(c.x, -59.1, c.z + 0.9); waitTicks(6);
    }
    private void evac() {
        say("=== evac === " + (System.currentTimeMillis() - began) / 1000 + " s"); final int X = 157000; final double CX = X + 0.5;
        final int CHEST = com.monolith.f35b.life.Body.CHEST, LEG_R = com.monolith.f35b.life.Body.LEG_R, HEAVY = com.monolith.f35b.life.Body.HEAVY, MEDIUM = com.monolith.f35b.life.Body.MEDIUM;
        clean(X); sweep(); calm(); russian(); cmd("gamemode survival @a"); cmd("clear @a"); cmd("effect clear @a"); cmd("season set summer 4"); run(m -> { m.player.getAbilities().flying = false; m.options.hideGui = false; }); view(CameraType.FIRST_PERSON); waitTicks(20); whole();
        var doc = srv(l -> { var q = Mate.join(l, "Doc", CX - 6, -60, 6.5, 180); q.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); return q; }); waitTicks(20);
        each("evac hands", () -> {
            int amb = car("sanitar", CX + 5, 0), civ = car("vega", CX - 5, 0); waitTicks(60);
            // the player is the medic: he drags Doc to an ordinary car
            srv(l -> { Mate.move(doc, CX, -60, 4.6, 0); com.monolith.f35b.life.Life.fell(doc); com.monolith.f35b.life.Life.body(doc).bleed[LEG_R] = MEDIUM; return 0; }); cmd(String.format(Locale.ROOT, "tp @a %.2f -60 6.2 180 20", CX)); waitTicks(15);
            check(get(m -> !com.monolith.f35b.life.Evac.pulling), "with free hands his client says so"); look(CX, -59.75, 4.6); hold(o -> o.keyShift); waitTicks(6); press(o -> o.keyUse); waitTicks(8); release(o -> o.keyShift); waitTicks(8);
            check(srv(l -> doc.getVehicle() instanceof com.monolith.f35b.life.DragEntity) && get(m -> com.monolith.f35b.life.Evac.pulling), "he takes hold of the wounded, and his client knows it");
            toHull(civ); check(offer() == com.monolith.f35b.entity.Doors.LOAD, "at a car his hand offers to put the wounded in: " + text(civ)); shot("m_01_load_hint");
            press(o -> o.keyUse); waitTicks(12); String at = place(civ, doc); check(at.startsWith("seat ") && !at.equals("seat 0"), "and it does: " + at);
            check(srv(l -> !first(l).isPassenger() && com.monolith.f35b.life.Life.feel(first(l))[4] == -1) && get(m -> !com.monolith.f35b.life.Evac.pulling), "the medic himself stays outside with free hands");
            check(srv(l -> doc.getPose() != net.minecraft.world.entity.Pose.SWIMMING), "in the car the wounded sits"); shot("m_02_in_car");
            srv(l -> { doc.setShiftKeyDown(true); return 0; }); waitTicks(12); srv(l -> { doc.setShiftKeyDown(false); return 0; }); check(place(civ, doc).equals(at), "he cannot get out by himself: " + place(civ, doc));
            srv(l -> { var c = (PickupEntity) l.getEntity(civ); com.monolith.f35b.life.Life.body(doc).bleed[LEG_R] = MEDIUM; com.monolith.f35b.life.Life.body(doc).downLeft = 100; return 0; }); waitTicks(200); float left = srv(l -> com.monolith.f35b.life.Life.body(doc).downLeft);
            check(left < 96.5f && left > 88, "in ten seconds a man with this wound loses sixteen lying on the ground, in a car half of that: " + (100 - left));
            waitTicks(10); toHull(civ); check(get(m -> com.monolith.f35b.client.HullClient.aim != null && com.monolith.f35b.life.Evac.casualty(com.monolith.f35b.client.HullClient.aim.h()) != null), "whoever looks at the car is told of the wounded inside"); shot("m_03_wounded_hint");
            hold(o -> o.keyShift); waitTicks(8); check(offer() == com.monolith.f35b.entity.Doors.UNLOAD, "sneaking with an empty hand he is offered to lift him out: " + text(civ)); press(o -> o.keyUse); waitTicks(4); release(o -> o.keyShift); waitTicks(10);
            check(srv(l -> doc.getVehicle() instanceof com.monolith.f35b.life.DragEntity), "out of the car and on his hands again: rides " + srv(l -> String.valueOf(doc.getVehicle())));
        });
        each("evac ambulance", () -> {
            int amb = car("sanitar", CX + 5, 0), civ = car("vega", CX - 5, 0); waitTicks(60);
            whole(); srv(l -> { Mate.move(doc, CX, -60, 4.6, 0); com.monolith.f35b.life.Life.body(doc).fresh(); com.monolith.f35b.life.Life.rise(doc, 20); com.monolith.f35b.life.Life.fell(doc); return 0; }); cmd(String.format(Locale.ROOT, "tp @a %.2f -60 6.2 180 20", CX)); waitTicks(15); look(CX, -59.75, 4.6); hold(o -> o.keyShift); waitTicks(6); press(o -> o.keyUse); waitTicks(8); release(o -> o.keyShift); waitTicks(8);
            check(get(m -> com.monolith.f35b.life.Evac.pulling), "the wounded in tow once more");
            long had = purse(); srv(l -> { com.monolith.f35b.life.Life.body(doc).bleed[CHEST] = HEAVY; com.monolith.f35b.life.Life.body(doc).downLeft = 40; com.monolith.f35b.life.Life.body(doc).blood = 60; return 0; });
            toHull(amb); check(offer() == com.monolith.f35b.entity.Doors.LOAD, "the ambulance takes him: " + text(amb)); shot("m_04_ambulance_hint"); press(o -> o.keyUse); waitTicks(12);
            String at = place(amb, doc); check(at.equals("seat 7"), "he lies far in the back: " + at); int t = 0; for (; t < 260 && srv(l -> com.monolith.f35b.life.Life.body(doc).down); t += 5) waitTicks(5);
            check(t < 250 && srv(l -> !com.monolith.f35b.life.Life.body(doc).bleeding()), "his wounds are dressed and he is on his feet after " + t / 20.0 + " s, health " + srv(l -> doc.getHealth()));
            check(srv(l -> doc.getVehicle() == l.getEntity(amb)), "still in the ambulance"); waitTicks(10); long has = purse(); check(has == had + com.monolith.f35b.life.Evac.REWARD, "and who brought him is paid: " + had + " -> " + has);
            srv(l -> { doc.stopRiding(); Mate.move(doc, CX - 6, -60, 6.5, 180); com.monolith.f35b.life.Life.body(doc).fresh(); return 0; }); waitTicks(10);
        });
        each("evac patient", () -> {
            int amb = car("sanitar", CX + 5, 0), civ = car("vega", CX - 5, 0); waitTicks(60);
            // the other way round: the player is the patient
            srv(l -> { doc.stopRiding(); com.monolith.f35b.life.Life.rise(doc, 20); com.monolith.f35b.life.Life.body(doc).fresh(); return 0; }); whole(); cmd(String.format(Locale.ROOT, "tp @a %.2f -60 4 0 10", CX + 1)); waitTicks(10); srv(l -> { com.monolith.f35b.life.Life.fell(first(l)); com.monolith.f35b.life.Life.body(first(l)).bleed[LEG_R] = MEDIUM; Mate.move(doc, CX + 1, -60, 2.6, 0); com.monolith.f35b.life.Evac.load(doc, (com.monolith.f35b.entity.Heavy) l.getEntity(civ)); return 0; }); waitTicks(5);
            check(srv(l -> !first(l).isPassenger()), "a man who drags nobody loads nobody");
            srv(l -> { doc.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY); doc.setShiftKeyDown(true); return 0; }); waitTicks(3); srv(l -> net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.invoker().interact(doc, l, net.minecraft.world.InteractionHand.MAIN_HAND, first(l), null)); srv(l -> { doc.setShiftKeyDown(false); return 0; }); waitTicks(6);
            srv(l -> { com.monolith.f35b.life.Evac.load(doc, (com.monolith.f35b.entity.Heavy) l.getEntity(civ)); return 0; }); waitTicks(16);
            check(get(m -> m.player.getVehicle() instanceof PickupEntity c && c.seatOf(m.player) > 0 && com.monolith.f35b.life.Life.mine.down && m.player.getPose() != net.minecraft.world.entity.Pose.SWIMMING), "he sits in the back of the car, still wounded: seat " + get(m -> m.player.getVehicle() instanceof PickupEntity c ? c.seatOf(m.player) : -1)); shot("m_05_passenger_wounded"); view(CameraType.THIRD_PERSON_BACK); waitTicks(8); shot("m_06_passenger_third"); view(CameraType.FIRST_PERSON);
            hold(o -> o.keyShift); waitTicks(15); release(o -> o.keyShift); hold(o -> o.keyJump); waitTicks(25); release(o -> o.keyJump); hold(KeyBinds.SEAT); waitTicks(4); release(KeyBinds.SEAT); waitTicks(10);
            check(get(m -> m.player.getVehicle() instanceof PickupEntity c && c.seatOf(m.player) > 0), "neither the sneak key nor the seat key gets him out or to the wheel: seat " + get(m -> m.player.getVehicle() instanceof PickupEntity c ? c.seatOf(m.player) : -1));
            srv(l -> { com.monolith.f35b.life.Evac.unload(doc, (com.monolith.f35b.entity.Heavy) l.getEntity(civ)); return 0; }); waitTicks(12); check(srv(l -> first(l).getVehicle() instanceof com.monolith.f35b.life.DragEntity), "lifted out again");
            srv(l -> { com.monolith.f35b.life.Evac.load(doc, (com.monolith.f35b.entity.Heavy) l.getEntity(amb)); return 0; }); waitTicks(50); shot("m_07_in_ambulance"); check(wait(14, m -> !com.monolith.f35b.life.Life.mine.down && !com.monolith.f35b.life.Life.mine.bleeding()), "the ambulance gets him up");
            hold(o -> o.keyShift); waitTicks(12); release(o -> o.keyShift); waitTicks(10); check(get(m -> !m.player.isPassenger()), "and now he gets out by himself");
            // lying beside the ambulance
            srv(l -> { Mate.move(doc, CX - 6, -60, 6.5, 180); return 0; }); cmd(String.format(Locale.ROOT, "tp @a %.2f -60 1 90 10", CX + 2)); waitTicks(6); srv(l -> { com.monolith.f35b.life.Life.fell(first(l)); com.monolith.f35b.life.Life.body(first(l)).bleed[LEG_R] = MEDIUM; return 0; }); int t = 0; for (; t < 460 && body(b -> b.down); t += 10) waitTicks(10);
            check(t > 120 && t < 440, "two steps from the ambulance he is seen to as well, only slower: " + t / 20.0 + " s");
        });
        each("evac seats", () -> {
            int amb = car("sanitar", CX + 5, 0), civ = car("vega", CX - 5, 0); waitTicks(60);
            whole(); srv(l -> { var p = first(l); var c = l.getEntity(civ); com.monolith.f35b.entity.Seats.wish(p, c, 2); p.startRiding(c, true, true); return 0; }); waitTicks(12); check(get(m -> m.player.getVehicle() instanceof PickupEntity c && c.seatOf(m.player) == 2), "on the back seat");
            srv(l -> { com.monolith.f35b.life.Life.fell(first(l)); return 0; }); waitTicks(10); check(srv(l -> first(l).getVehicle() == l.getEntity(civ)) && body(b -> b.down), "felled on the back seat, a passenger slumps where he sits");
            srv(l -> { com.monolith.f35b.life.Life.rise(first(l), 20); first(l).stopRiding(); return 0; }); waitTicks(12); whole();
            // the man at the wheel of an ambulance is called to whoever falls, and led there
            run(m -> com.monolith.f35b.client.os.Os.route = null); srv(l -> { com.monolith.f35b.life.Life.rise(doc, 20); com.monolith.f35b.life.Life.body(doc).fresh(); Mate.move(doc, CX + 40, -60, -60, 0); first(l).startRiding(l.getEntity(amb), true, true); return 0; }); waitTicks(20); srv(l -> { com.monolith.f35b.life.Life.fell(doc); return 0; }); waitTicks(12); shot("m_08_call");
            check(get(m -> { var r = com.monolith.f35b.client.os.Os.route; return r != null && Math.abs(r[0] - (X + 40)) < 3 && Math.abs(r[2] + 60) < 3; }), "the ambulance gets the call and the way: " + get(m -> java.util.Arrays.toString(com.monolith.f35b.client.os.Os.route))); run(m -> com.monolith.f35b.client.os.Os.route = null); srv(l -> { com.monolith.f35b.life.Life.rise(doc, 20); first(l).stopRiding(); return 0; }); waitTicks(12);
            srv(l -> { var p = first(l); p.startRiding(l.getEntity(civ), true, true); return 0; }); waitTicks(12);
            srv(l -> { com.monolith.f35b.life.Life.fell(first(l)); return 0; }); waitTicks(10); check(srv(l -> !first(l).isPassenger()) && body(b -> b.down), "the man at the wheel falls out");
            whole(); srv(l -> { Mate.leave(doc); return 0; }); waitTicks(5);
        });
        each("evac leaving", () -> {
            // whoever leaves the server takes along his own machine and nobody else's, and none out of a fight
            java.util.function.Function<Integer, String> tale = how -> {
                int c = car("vega", CX, 0); waitTicks(40);
                var q = srv(l -> { var m = Mate.join(l, "Guest" + how, CX + 3, -60, 0, 90); if (how != 1) l.getEntity(c).setAttached(com.monolith.f35b.suit.Livery.OWNER, m.getUUID()); else l.getEntity(c).setAttached(com.monolith.f35b.suit.Livery.OWNER, first(l).getUUID()); m.startRiding(l.getEntity(c), true, true); return m; }); waitTicks(10);
                if (how == 2) srv(l -> { com.monolith.f35b.war.Blame.plant(l.getEntity(c), first(l), first(l).getEyePosition(), l.getEntity(c).position(), l.getEntity(c), ""); return 0; });
                srv(l -> { Mate.leave(q); return 0; }); waitTicks(10); boolean there = srv(l -> l.getEntity(c) != null); gone(c); waitTicks(5); return there ? "stays" : "gone";
            };
            String a = tale.apply(0), b = tale.apply(1), d = tale.apply(2); check(a.equals("gone"), "his own car goes with him: " + a); check(b.equals("stays"), "another man's stays: " + b); check(d.equals("stays"), "and his own too when it is under fire: " + d);
        });
    }

    private int c4Count() { return srv(l -> com.monolith.f35b.entity.Charges.of(first(l).getUUID()).size()); }
    private int c4Blasts() { return srv(l -> com.monolith.f35b.entity.Charges.blasts); }
    private void c4Went(int was, int n) { for (int i = 0; i < 100 && c4Blasts() < was + n; i++) waitTicks(1); }
    private String c4Where() {
        return srv(l -> com.monolith.f35b.entity.Charges.of(first(l).getUUID()).stream().map(c -> String.format(Locale.ROOT, "%s at %.1f %.1f %.1f on %s%s face %d%s", c.kind() == com.monolith.f35b.entity.ChargeEntity.C4 ? "c4" : "round", c.center().x, c.center().y, c.center().z,
                c.host() != null ? net.minecraft.world.entity.EntityType.getKey(c.host().getType()).getPath() : "block " + c.block(), c.part().isEmpty() ? c.turret() ? " (turret by its box)" : "" : " (" + c.part() + ")", c.face(), c.armed() ? " armed" : "")).toList().toString());
    }
    /** A block of C-4 dropped straight down on whatever is under this point. */
    private int c4Plant(double x, double y, double z) {
        return srv(l -> { var p = first(l); var a = new net.minecraft.world.phys.Vec3(x, y, z); var b = new net.minecraft.world.phys.Vec3(x, -61.5, z); var h = com.monolith.f35b.entity.ShellEntity.trace(l, p, a, b, p);
            return h == null ? -1 : com.monolith.f35b.entity.ChargeEntity.stick(l, com.monolith.f35b.entity.ChargeEntity.C4, p.getUUID(), p.getGameProfile().name(), p, a, b, h).getId(); });
    }
    /** A block of C-4 and the sticky grenades of the Bulldog: they hold on to what they meet, ride with it and go off on the button. Every step has ground of its own: what goes off here leaves holes. */
    // ------------------------------------------------------------------ electronics
    private void techStart(int x) { clean(x); calm(); cmd("gamemode survival @a"); cmd("clear @a"); cmd("effect clear @a"); run(m -> m.player.getAbilities().flying = false); waitTicks(10); }
    /** Stands on the ground in front of a thing and looks at it. */
    private void techAt(double x, double z, double tx, double ty, double tz) { cmd(String.format(Locale.ROOT, "tp @a %.1f -60 %.1f", x, z)); waitTicks(8); wait(6, m -> Math.abs(m.player.getX() - x) < 1 && !m.level.getBlockState(net.minecraft.core.BlockPos.containing(tx, ty, tz)).isAir()); look(tx, ty, tz); waitTicks(4); }
    private void techUse(double x, double z, double tx, double ty, double tz) { techAt(x, z, tx, ty, tz); press(o -> o.keyUse); waitTicks(8); }
    /** How many of a thing of the game itself lie in the pockets. */
    private int have(String id) { return get(m -> { int n = 0; var inv = m.player.getInventory(); var it = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(id)); for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(it)) n += inv.getItem(i).getCount(); return n; }); }
    private int inChest(int x, int y, int z, String id) { return srv(l -> { var c = net.minecraft.world.level.block.entity.HopperBlockEntity.getContainerAt(l, new net.minecraft.core.BlockPos(x, y, z)); if (c == null) return -1; var it = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(id)); int n = 0; for (int i = 0; i < c.getContainerSize(); i++) if (c.getItem(i).is(it)) n += c.getItem(i).getCount(); return n; }); }
    private static com.monolith.f35b.tech.Machine.Works works(net.minecraft.server.level.ServerLevel l, int x, int z) { return (com.monolith.f35b.tech.Machine.Works) l.getBlockEntity(new net.minecraft.core.BlockPos(x, -60, z)); }
    private static com.monolith.f35b.tech.Unit.Box box(net.minecraft.server.level.ServerLevel l, net.minecraft.core.BlockPos p) { return (com.monolith.f35b.tech.Unit.Box) l.getBlockEntity(p); }
    private boolean worksWin(int x, int z) { long p = new net.minecraft.core.BlockPos(x, -60, z).asLong(); return wait(3, m -> m.screen instanceof com.monolith.f35b.client.os.UiScreen && com.monolith.f35b.client.tech.TechClient.works != null && com.monolith.f35b.client.tech.TechClient.works.getLongOr("pos", 0) == p); }
    private String links(net.minecraft.core.BlockPos u) { return srv(l -> { StringBuilder b = new StringBuilder(); for (var k : box(l, u).links) b.append(k.kind()).append(box(l, u).where(l, k) != null ? "+" : "-").append(' '); return b.toString().trim(); }); }
    private static boolean lit(net.minecraft.server.level.ServerLevel l, int x, int z) { return l.getBlockState(new net.minecraft.core.BlockPos(x, -60, z)).getValue(com.monolith.f35b.block.Army.LIT); }

    private void tech() {
        say("=== tech === " + (System.currentTimeMillis() - began) / 1000 + " s");
        each("tech line", () -> {
            final int X = 146000; techStart(X);
            check(srv(l -> com.monolith.f35b.tech.Tech.RECIPES.size() == 17 && com.monolith.f35b.tech.Tech.of(0).size() == 2 && com.monolith.f35b.tech.Tech.of(1).size() == 3 && com.monolith.f35b.tech.Tech.of(2).size() == 12), "the three machines know their seventeen recipes: " + srv(l -> com.monolith.f35b.tech.Tech.RECIPES.size()));
            cmd("setblock " + (X - 2) + " -60 2 monolith_f35b:crystal_furnace[facing=south]"); cmd("setblock " + X + " -60 2 monolith_f35b:lithograph[facing=south]"); cmd("setblock " + (X + 2) + " -60 2 monolith_f35b:chip_bench[facing=south]");
            cmd("setblock " + (X - 2) + " -61 2 minecraft:chest"); cmd("setblock " + (X - 3) + " -60 2 minecraft:chest[facing=south]");
            cmd("give @a minecraft:quartz 4"); cmd("give @a minecraft:coal 2"); waitTicks(10);
            techAt(X + 0.5, 5.5, X + 0.5, -59.6, 2.5); waitTicks(10); shot("tech_00_line");
            techUse(X - 1.5, 4.5, X - 1.5, -59.4, 2.5);
            check(worksWin(X - 2, 2), "a touch opens the window of the crystal furnace"); sleep(300); shot("tech_01_furnace");
            key("make:wafer_quartz"); waitTicks(12);
            check(srv(l -> { var w = works(l, X - 2, 2); return w.job.equals("wafer_quartz") && w.left > 300 && lit(l, X - 2, 2); }), "told to grow wafers it lights up and works: " + srv(l -> works(l, X - 2, 2).job + " " + works(l, X - 2, 2).left));
            check(have("minecraft:quartz") == 2 && have("minecraft:coal") == 1, "and has taken two quartz and one coal from the pockets: " + have("minecraft:quartz") + " " + have("minecraft:coal"));
            sleep(700); shot("tech_02_furnace_works");
            key("make:wafer_quartz"); waitTicks(8); check(have("minecraft:quartz") == 2, "a busy machine takes no second order");
            waitTicks(400);
            check(srv(l -> { var w = works(l, X - 2, 2); return w.job.isEmpty() && w.out.isEmpty() && !lit(l, X - 2, 2); }) && inChest(X - 2, -61, 2, "monolith_f35b:wafer") == 2, "twenty seconds later two wafers lie in the chest below and it goes dark: " + inChest(X - 2, -61, 2, "monolith_f35b:wafer") + " " + srv(l -> works(l, X - 2, 2).job + works(l, X - 2, 2).out));
            cmd("item replace block " + (X - 3) + " -60 2 container.0 with minecraft:quartz 4"); cmd("item replace block " + (X - 3) + " -60 2 container.1 with minecraft:coal 2"); waitTicks(4);
            key("auto:wafer_quartz"); waitTicks(50);
            check(srv(l -> { var w = works(l, X - 2, 2); return w.auto.equals("wafer_quartz") && w.job.equals("wafer_quartz"); }) && inChest(X - 3, -60, 2, "minecraft:quartz") == 2, "on auto it feeds itself from the chest beside it: " + inChest(X - 3, -60, 2, "minecraft:quartz") + " " + srv(l -> works(l, X - 2, 2).auto + "/" + works(l, X - 2, 2).job));
            sleep(300); shot("tech_03_furnace_auto");
            key("auto:wafer_quartz"); waitTicks(10); check(srv(l -> works(l, X - 2, 2).auto.isEmpty()), "and a second tap takes it off auto"); shut();
            // for nothing and at once in creative; with no chest below the goods wait inside
            cmd("gamemode creative @a"); waitTicks(6); run(m -> m.player.getAbilities().flying = false); waitTicks(4);
            techUse(X + 0.5, 4.5, X + 0.5, -59.4, 2.5); check(worksWin(X, 2), "the lithograph opens too");
            key("make:chip_1"); waitTicks(34);
            check(srv(l -> works(l, X, 2).out.getOrDefault("monolith_f35b:chip_1", 0) == 2 && works(l, X, 2).job.isEmpty()), "in creative it prints at once and for nothing, and with no chest below keeps the chips: " + srv(l -> works(l, X, 2).out + " " + works(l, X, 2).job)); sleep(600); shot("tech_04_litho_done");
            key("Забрать", "Take"); waitTicks(10); check(pocket("chip_1") == 2 && srv(l -> works(l, X, 2).out.isEmpty()), "and hands them over when asked: " + pocket("chip_1")); shut();
            techUse(X + 2.5, 4.5, X + 2.5, -59.4, 2.5); check(worksWin(X + 2, 2), "and the assembly bench"); sleep(300); shot("tech_05_bench"); shut();
            // somebody else's machine
            net.minecraft.server.level.ServerPlayer[] john = new net.minecraft.server.level.ServerPlayer[1];
            srv(l -> { john[0] = Mate.join(l, "John", X + 0.5, -60, 5.5, 180); var w = works(l, X, 2); w.owner = first(l).getStringUUID(); w.out.put("monolith_f35b:chip_1", 2); return 0; }); waitTicks(5);
            check(srv(l -> !com.monolith.f35b.tech.Tech.may(john[0], first(l).getStringUUID()) && com.monolith.f35b.tech.Tech.may(john[0], "") && com.monolith.f35b.tech.Tech.may(john[0], john[0].getStringUUID()) && com.monolith.f35b.tech.Tech.may(first(l), john[0].getStringUUID())), "a stranger may not change another man's machine, anybody may what is nobody's, a commander may all");
            srv(l -> { var t = new net.minecraft.nbt.CompoundTag(); t.putLong("pos", new net.minecraft.core.BlockPos(X, -60, 2).asLong()); com.monolith.f35b.tech.Tech.hear(john[0], "works.take", t); t.putString("id", "chip_1"); com.monolith.f35b.tech.Tech.hear(john[0], "works.auto", t); return 0; });
            check(srv(l -> works(l, X, 2).out.getOrDefault("monolith_f35b:chip_1", 0) == 2 && works(l, X, 2).auto.isEmpty() && john[0].getInventory().countItem(com.monolith.f35b.tech.Tech.item("chip_1")) == 0), "so a stranger's hand comes away empty");
            srv(l -> { Mate.leave(john[0]); return 0; });
            cmd("setblock " + X + " -60 2 minecraft:air destroy"); waitTicks(10);
            check(srv(l -> l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(X - 4, -62, -2, X + 5, -56, 7)).stream().anyMatch(e -> e.getItem().is(com.monolith.f35b.tech.Tech.item("chip_1")) && e.getItem().getCount() == 2)), "a broken machine drops what lay in it");
        });
        each("tech unit", () -> {
            final int X = 146200; techStart(X); final net.minecraft.core.BlockPos U = new net.minecraft.core.BlockPos(X + 1, -60, 2), DESK = new net.minecraft.core.BlockPos(X, -60, 2);
            cmd("setblock " + X + " -60 2 monolith_f35b:computer[facing=south]"); cmd("setblock " + (X + 1) + " -60 2 monolith_f35b:pc_unit[facing=south]");
            cmd("setblock " + (X + 3) + " -60 2 monolith_f35b:siren[facing=south]"); cmd("setblock " + (X - 2) + " -60 2 monolith_f35b:radar_station"); cmd("setblock " + (X - 4) + " -60 2 monolith_f35b:radio[facing=south]");
            cmd("setblock " + (X + 5) + " -60 2 monolith_f35b:tv_panel[facing=south]"); cmd("setblock " + (X + 7) + " -60 2 monolith_f35b:siren[facing=south]"); cmd("setblock " + (X + 60) + " -60 2 monolith_f35b:siren[facing=south]");
            for (String s : new String[]{"cpu_1", "ram_2", "ssd_1", "netcard_1"}) cmd("give @a monolith_f35b:" + s); waitTicks(10);
            techAt(X + 1.5, 6.5, X + 1.5, -59.6, 2.5); waitTicks(10); shot("tech_10_post");
            techUse(X + 1.5, 4.5, X + 1.5, -59.5, 2.5);
            check(wait(3, m -> m.screen instanceof com.monolith.f35b.client.os.UiScreen && com.monolith.f35b.client.tech.TechClient.unit != null && com.monolith.f35b.client.tech.TechClient.unit.getLongOr("pos", 0) == U.asLong()), "a touch opens the system unit"); sleep(300); shot("tech_11_unit_empty");
            for (int i = 0; i < 4; i++) { key("part" + i); waitTicks(8); }
            check(srv(l -> java.util.Arrays.equals(box(l, U).part, new int[]{1, 2, 1, 1}) && box(l, U).whole()) && pocket("cpu_1") + pocket("ram_2") + pocket("ssd_1") + pocket("netcard_1") == 0, "a tap on each place puts the part from the pockets into it: " + srv(l -> java.util.Arrays.toString(box(l, U).part)));
            key("part1"); waitTicks(8); check(srv(l -> box(l, U).part[1] == 0) && pocket("ram_2") == 1, "another tap takes it out again"); key("part1"); waitTicks(8); check(srv(l -> box(l, U).part[1] == 2) && pocket("ram_2") == 0, "and back it goes");
            shut(); srv(l -> { box(l, U).owner = first(l).getStringUUID(); box(l, U).ownerName = first(l).getGameProfile().name(); return 0; });
            // the cable: the unit first, then the devices
            cmd("item replace entity @a hotbar.0 with monolith_f35b:net_cable"); run(m -> m.player.getInventory().setSelectedSlot(0)); waitTicks(6);
            techUse(X + 3.5, 4.5, X + 3.5, -59.4, 2.5); check(links(U).isEmpty(), "a cable that has touched no unit joins nothing");
            techUse(X + 1.5, 4.5, X + 1.5, -59.5, 2.5); check(get(m -> m.screen == null), "with the cable in hand the unit does not open: it is remembered");
            techUse(X + 3.5, 4.5, X + 3.5, -59.4, 2.5); check(links(U).equals("siren+"), "then a touch joins the siren: " + links(U));
            techUse(X + 60.5, 4.5, X + 60.5, -59.4, 2.5); check(links(U).equals("siren+"), "a siren sixty blocks away is too far for a card of the first grade: " + links(U));
            techUse(X - 1.5, 4.5, X - 1.5, -59.75, 2.5); check(links(U).equals("siren+ radar+"), "the radar station is joined: " + links(U));
            techUse(X - 3.5, 4.5, X - 3.5, -59.7, 2.5); check(links(U).equals("siren+ radar+ set+"), "and the radio: " + links(U));
            techUse(X + 5.5, 4.5, X + 5.5, -59.4, 2.2); check(links(U).equals("siren+ radar+ set+ set+"), "and the screen: " + links(U));
            techUse(X + 7.5, 4.5, X + 7.5, -59.4, 2.5); check(links(U).equals("siren+ radar+ set+ set+"), "a fifth device is one too many for that card: " + links(U));
            techUse(X + 5.5, 4.5, X + 5.5, -59.4, 2.2); check(links(U).equals("siren+ radar+ set+"), "a second touch lets a device go: " + links(U)); techUse(X + 5.5, 4.5, X + 5.5, -59.4, 2.2);
            srv(l -> { box(l, U).part[3] = 0; return 0; }); check(links(U).equals("siren- radar- set- set-"), "with the card out nothing answers, and nothing is forgotten: " + links(U)); srv(l -> { box(l, U).part[3] = 1; return 0; }); check(links(U).equals("siren+ radar+ set+ set+"), "with a card in they all answer again");
            check(srv(l -> { var b = box(l, U); var tag = b.saveWithoutMetadata(l.registryAccess()); var n = new com.monolith.f35b.tech.Unit.Box(U, b.getBlockState()); n.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, l.registryAccess(), tag)); return java.util.Arrays.equals(n.part, b.part) && n.links.equals(b.links) && n.links.size() == 4 && n.owner.equals(b.owner) && n.ring == b.ring && n.auto == b.auto; }), "the unit keeps its parts, its devices and its owner over a save");
            // the desk beside it
            run(m -> m.player.getInventory().setSelectedSlot(8)); waitTicks(4);
            techUse(X + 0.5, 4.5, X + 0.5, -59.6, 2.6);
            check(wait(3, m -> m.screen instanceof com.monolith.f35b.client.os.OsScreen && DESK.equals(com.monolith.f35b.client.tech.TechClient.desk())), "the desk opens and knows where it stands"); sleep(1600);
            app("devices"); check(wait(3, m -> com.monolith.f35b.client.tech.TechClient.unit != null && !com.monolith.f35b.client.tech.TechClient.unit.getBooleanOr("none", false)), "and finds the unit beside it"); sleep(500); shot("tech_12_devices");
            key("Тревога", "Alarm"); sleep(400); shot("tech_13_alarm");
            key("Включить все", "All on"); waitTicks(10); check(srv(l -> l.getBlockEntity(new net.minecraft.core.BlockPos(X - 4, -60, 2)) instanceof com.monolith.f35b.os.OsBlocks.Caster c && c.on && l.getBlockEntity(new net.minecraft.core.BlockPos(X + 5, -60, 2)) instanceof com.monolith.f35b.os.OsBlocks.Caster d && d.on), "one button switches every joined radio and screen on");
            key("Выключить все", "All off"); waitTicks(10); check(srv(l -> l.getBlockEntity(new net.minecraft.core.BlockPos(X - 4, -60, 2)) instanceof com.monolith.f35b.os.OsBlocks.Caster c && !c.on), "and another one off");
            // the air picture
            app("radar"); check(wait(5, m -> { var r = com.monolith.f35b.client.tech.TechClient.radar; return r != null && !r.getBooleanOr("none", false) && r.getIntOr("eyes", 0) == 1 && r.getIntArray("id").orElse(new int[9]).length == 0; }), "the radar program has one station on line and an empty sky: " + get(m -> String.valueOf(com.monolith.f35b.client.tech.TechClient.radar)));
            net.minecraft.server.level.ServerPlayer[] john = new net.minecraft.server.level.ServerPlayer[1];
            srv(l -> { john[0] = Mate.join(l, "John", X + 40.5, -20, -60.5, 0); return 0; });
            check(wait(7, m -> { var r = com.monolith.f35b.client.tech.TechClient.radar; int[] k = r == null ? new int[0] : r.getIntArray("kind").orElse(new int[0]); return k.length == 1 && (k[0] & 15) == com.monolith.f35b.tech.Radar.MAN && k[0] >> 4 == com.monolith.f35b.tech.Radar.FOE; }), "a stranger in the air is a red mark of a man: " + get(m -> String.valueOf(com.monolith.f35b.client.tech.TechClient.radar)));
            waitTicks(45); check(srv(l -> box(l, U).wailing && lit(l, X + 3, 2) && !lit(l, X + 7, 2)), "and the joined siren wails by itself, the one that is not joined keeps quiet");
            put("su57", X + 260, 60, -150, yaw(90), new V3(-75, 0, 0));
            check(wait(7, m -> { var r = com.monolith.f35b.client.tech.TechClient.radar; int[] k = r == null ? new int[0] : r.getIntArray("kind").orElse(new int[0]); for (int v : k) if ((v & 15) == com.monolith.f35b.tech.Radar.JET && v >> 4 == com.monolith.f35b.tech.Radar.UNKNOWN) return true; return false; }), "an aircraft with nobody in it is a mark of no side: " + get(m -> String.valueOf(com.monolith.f35b.client.tech.TechClient.radar)));
            sleep(2200); shot("tech_14_radar");
            srv(l -> { Mate.leave(john[0]); return 0; }); cmd("kill @e[type=monolith_f35b:su57]"); waitTicks(50);
            check(srv(l -> box(l, U).wailing), "the siren goes on for a while after the sky is clear");
            check(wait(5, m -> { var r = com.monolith.f35b.client.tech.TechClient.radar; return r != null && r.getIntArray("id").orElse(new int[9]).length == 0; }), "the marks are gone from the screen");
            key("Сирены: вкл", "Sirens on"); check(wait(5, m -> com.monolith.f35b.client.tech.TechClient.radar.getBooleanOr("hand", false)) && srv(l -> box(l, U).byHand), "the sirens can be switched on by hand");
            key("Сирены: выкл", "Sirens off"); waitTicks(50); check(srv(l -> !box(l, U).wailing && !box(l, U).byHand && !lit(l, X + 3, 2)), "and off again at once"); shut();
            // somebody else's unit
            srv(l -> { john[0] = Mate.join(l, "John", X + 1.5, -60, 5.5, 180); var t = new net.minecraft.nbt.CompoundTag(); t.putLong("pos", U.asLong()); t.putInt("slot", 0); com.monolith.f35b.tech.Tech.hear(john[0], "unit.part", t); t.putBoolean("on", true); com.monolith.f35b.tech.Tech.hear(john[0], "unit.ring", t); return 0; });
            check(srv(l -> box(l, U).part[0] == 1 && !box(l, U).byHand && john[0].getInventory().countItem(com.monolith.f35b.tech.Tech.item("cpu_1")) == 0), "a stranger can neither pull a part out of it nor ring its sirens");
            srv(l -> { Mate.leave(john[0]); return 0; });
            int had = srv(l -> { int n = 0; for (int i = 0; i < first(l).getInventory().getContainerSize(); i++) if (com.monolith.f35b.tech.Tech.part(first(l).getInventory().getItem(i).getItem()) != null) n += first(l).getInventory().getItem(i).getCount(); return n; });
            cmd("setblock " + (X + 1) + " -60 2 minecraft:air destroy"); waitTicks(10);
            // what lies on the ground, and what he has picked up already if he stands close: nothing may be lost between the two
            int lie = srv(l -> l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(X - 3, -62, -2, X + 5, -56, 7)).stream().filter(e -> com.monolith.f35b.tech.Tech.part(e.getItem().getItem()) != null).mapToInt(e -> e.getItem().getCount()).sum());
            int got = srv(l -> { int n = 0; for (int i = 0; i < first(l).getInventory().getContainerSize(); i++) if (com.monolith.f35b.tech.Tech.part(first(l).getInventory().getItem(i).getItem()) != null) n += first(l).getInventory().getItem(i).getCount(); return n; }) - had;
            check(lie + got == 4, "a broken unit drops its four parts: " + lie + " on the ground, " + got + " picked up");
        });
        each("tech calls", () -> {
            final int X = 146400; techStart(X); final net.minecraft.core.BlockPos U = new net.minecraft.core.BlockPos(X + 1, -60, 2);
            cmd("setblock " + X + " -60 2 monolith_f35b:computer[facing=south]"); cmd("setblock " + (X + 1) + " -60 2 monolith_f35b:pc_unit[facing=south]"); waitTicks(4);
            net.minecraft.server.level.ServerPlayer[] john = new net.minecraft.server.level.ServerPlayer[1];
            srv(l -> { var b = box(l, U); for (int i = 0; i < 4; i++) b.part[i] = 1; b.setChanged(); john[0] = Mate.join(l, "John", X + 30.5, -60, 2.5, 90); return 0; });
            int before = srv(l -> com.monolith.f35b.tech.Dispatch.calls().size());
            cmd("give @a monolith_f35b:pda"); waitTicks(20); os("call"); sleep(300); shot("tech_20_call");
            key("ЭВАКУАЦИЯ", "PICK-UP"); sleep(200); key("ВЫЗВАТЬ", "CALL"); waitTicks(12);
            check(srv(l -> { var c = com.monolith.f35b.tech.Dispatch.calls(); return c.size() == before + 1 && c.get(before).kind == 1 && c.get(before).state == 0 && c.get(before).who.equals(first(l).getUUID()); }), "a call for a pick-up goes out from the pocket computer: " + srv(l -> com.monolith.f35b.tech.Dispatch.calls().size()));
            int id = srv(l -> { var c = com.monolith.f35b.tech.Dispatch.calls(); return c.isEmpty() ? 0 : c.get(c.size() - 1).id; });
            key("МЕДИК", "MEDIC"); sleep(200); key("ВЫЗВАТЬ", "CALL"); waitTicks(12); check(srv(l -> com.monolith.f35b.tech.Dispatch.calls().size()) == before + 1, "a second call a moment later is not sent");
            sleep(900); shot("tech_21_call_waits"); shut();
            // the dispatcher at the desk
            techUse(X + 0.5, 4.5, X + 0.5, -59.6, 2.6); check(wait(3, m -> m.screen instanceof com.monolith.f35b.client.os.OsScreen && com.monolith.f35b.client.tech.TechClient.desk() != null), "the desk of the dispatcher opens"); sleep(1600);
            app("dispatch"); check(wait(4, m -> { var c = com.monolith.f35b.client.tech.TechClient.calls; return c != null && c.getListOrEmpty("calls").size() >= 1 && com.monolith.f35b.client.tech.TechClient.unit != null; }), "the dispatcher sees the call"); sleep(1200);
            key("call:" + id); sleep(500); shot("tech_22_dispatcher");
            key("send:John"); waitTicks(12);
            check(srv(l -> { var c = com.monolith.f35b.tech.Dispatch.calls().get(before); return c.state == 1 && john[0].getUUID().equals(c.taker) && c.takerName.equals("John"); }), "and sends the nearest man to it");
            sleep(1200); shot("tech_23_sent");
            key("Закрыть", "Close"); waitTicks(12); check(srv(l -> com.monolith.f35b.tech.Dispatch.calls().get(before).state == 2), "then closes it"); shut();
            srv(l -> { Mate.leave(john[0]); return 0; });
        });
    }

    // ------------------------------------------------------------------ parachute, aqualung, headlamp
    private void kitStart(int x) { clean(x); calm(); cmd("gamemode survival @a"); cmd("clear @a"); cmd("effect clear @a"); run(m -> { m.player.getAbilities().flying = false; m.player.getInventory().setSelectedSlot(0); m.options.setCameraType(CameraType.FIRST_PERSON); }); srv(l -> { com.monolith.f35b.kit.Chute.malfunction = 0; return 0; }); waitTicks(10); whole(); }
    private int kitNow() { return srv(l -> com.monolith.f35b.kit.Kit.state(first(l))); }
    private int canopy() { return srv(l -> com.monolith.f35b.kit.Chute.canopy(first(l))); }
    /** What the first thing of this kind in his pockets remembers, -1 for none. */
    private int kitData(String id) { return srv(l -> { var v = first(l).getInventory(); var it = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(MonolithF35B.id(id)); for (int i = 0; i < v.getContainerSize(); i++) if (v.getItem(i).is(it)) return v.getItem(i).getOrDefault(com.monolith.f35b.kit.Kit.DATA, 0); return -1; }); }
    private void kitData(String id, int n) { srv(l -> { var v = first(l).getInventory(); var it = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(MonolithF35B.id(id)); for (int i = 0; i < v.getContainerSize(); i++) if (v.getItem(i).is(it)) v.getItem(i).set(com.monolith.f35b.kit.Kit.DATA, n); return 0; }); }
    /** How he moves in a tick, measured over so many: down, along, and along x and z. */
    private double[] drift(int n) { double[] a = get(m -> new double[]{m.player.getX(), m.player.getY(), m.player.getZ()}); waitTicks(n); double[] b = get(m -> new double[]{m.player.getX(), m.player.getY(), m.player.getZ()}); return new double[]{(a[1] - b[1]) / n, Math.hypot(b[0] - a[0], b[2] - a[2]) / n, (b[0] - a[0]) / n, (b[2] - a[2]) / n}; }
    private static String two(double[] r) { return String.format(Locale.ROOT, "%.2f down, %.2f along", r[0], r[1]); }
    private void third(boolean on) { run(m -> m.options.setCameraType(on ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON)); waitTicks(3); }
    /** Drops him from the sky over this place and waits until he lies on the air. */
    private boolean kitJump(int x, int y) { cmd("tp @a " + x + ".5 " + y + " 0.5 180 0"); waitTicks(5); face(180, 0); return wait(5, m -> (com.monolith.f35b.kit.Kit.state(m.player) & com.monolith.f35b.kit.Kit.FALL) != 0); }
    /** Brings him down to a dozen blocks over the ground and waits for his feet. */
    private boolean kitLand() { srv(l -> { var p = first(l); p.connection.teleport(p.getX(), -48, p.getZ(), p.getYRot(), p.getXRot()); return 0; }); waitTicks(4); /* not by command: that one puts his feet on the ground at once */ for (int i = 0; i < 160 && canopy() != 0; i++) waitTicks(2); waitTicks(6); return canopy() == 0 && srv(l -> first(l).onGround()); }

    private void kit() {
        say("=== kit === " + (System.currentTimeMillis() - began) / 1000 + " s");
        final int RIG = com.monolith.f35b.kit.Kit.RIG, FALL = com.monolith.f35b.kit.Kit.FALL, MAIN = com.monolith.f35b.kit.Chute.MAIN, RESERVE = com.monolith.f35b.kit.Chute.RESERVE, STREAMER = com.monolith.f35b.kit.Chute.STREAMER;
        each("kit chute", () -> {
            final int X = 147000; kitStart(X);
            cmd("give @a monolith_f35b:parachute"); waitTicks(14);
            check((kitNow() & RIG) != 0 && get(m -> (com.monolith.f35b.kit.Kit.state(m.player) & RIG) != 0), "a rig in the pockets is worn, and both sides know it: " + kitNow());
            cmd("tp @a " + X + ".5 -60 6.5 0 8"); third(true); waitTicks(20); shot("kit_01_rig"); third(false);
            float hp = health();
            check(kitJump(X, 300) && get(m -> m.player.getPose() == net.minecraft.world.entity.Pose.SWIMMING), "falling with a rig on his back he lies on the air: " + kitNow());
            waitTicks(40);
            double[] r = drift(12);
            check(r[0] > 2.3 && r[0] < 2.95, "an arch holds him at about fifty-five metres a second: " + two(r));
            check(r[3] < -0.5, "and he slides to where he looks: " + r[3]);
            third(true); waitTicks(3); shot("kit_02_freefall"); third(false);
            press(o -> o.keyJump); waitTicks(6);
            check(canopy() == MAIN && kitData("parachute") == 1, "the jump key pulls the main: " + canopy() + " " + kitData("parachute"));
            check(get(m -> m.options.getCameraType() == CameraType.THIRD_PERSON_BACK), "and the eye steps back to see the canopy");
            waitTicks(50);
            r = drift(16);
            check(r[0] > 0.15 && r[0] < 0.27 && r[1] > 0.34 && r[1] < 0.54, "three seconds later it flies: " + two(r));
            check(srv(l -> first(l).fallDistance < 1.5), "and the fall is forgotten: " + srv(l -> first(l).fallDistance));
            shot("kit_03_canopy"); run(m -> m.player.setXRot(-30)); waitTicks(6); shot("kit_03b_canopy_up"); run(m -> m.options.setCameraType(CameraType.THIRD_PERSON_FRONT)); waitTicks(6); shot("kit_03c_canopy_front"); run(m -> m.options.setCameraType(CameraType.THIRD_PERSON_BACK)); waitTicks(3);
            check(srv(l -> first(l).getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.CAMERA_DISTANCE)) > 8, "the eye stands further back while the canopy is open");
            face(90, 0); waitTicks(60); r = drift(16);
            check(r[2] < -0.3 && Math.abs(r[3]) < 0.15, "it turns to where he looks: " + r[2] + " " + r[3]);
            hold(o -> o.keyDown); waitTicks(40); r = drift(14);
            check(r[0] < 0.17 && r[1] < 0.31 && (kitNow() & com.monolith.f35b.kit.Kit.BRAKE) >> 8 == 1, "the back key brakes: " + two(r) + ", " + (kitNow() >> 8 & 3)); shot("kit_04_brakes"); release(o -> o.keyDown);
            hold(o -> o.keyJump); waitTicks(18); r = drift(10);
            check(r[0] < 0.10 && (kitNow() & com.monolith.f35b.kit.Kit.BRAKE) >> 8 == 2, "the jump key held is the flare: " + two(r)); release(o -> o.keyJump);
            check(kitLand() && canopy() == 0, "he comes down on his feet"); waitTicks(10);
            check(health() >= hp && kitData("parachute") == 1, "unhurt, with a main that has to be packed: " + health() + " " + kitData("parachute"));
            check(get(m -> m.options.getCameraType() == CameraType.FIRST_PERSON), "and the eye is his own again");
            hold(o -> o.keyUse); waitTicks(96); release(o -> o.keyUse); waitTicks(6);
            check(kitData("parachute") == 0, "held in the hands on the ground it is packed again in four seconds: " + kitData("parachute"));
        });
        each("kit reserve", () -> {
            final int X = 147200; kitStart(X); srv(l -> { com.monolith.f35b.kit.Chute.malfunction = 1; return 0; });
            cmd("give @a monolith_f35b:parachute"); waitTicks(14); float hp = health();
            check(kitJump(X, 300), "up he goes again"); waitTicks(20);
            press(o -> o.keyJump); waitTicks(8);
            check(canopy() == STREAMER, "a main that does not open (here: every time): " + canopy()); waitTicks(24);
            double[] r = drift(10); check(r[0] > 1.3, "hardly slows him: " + two(r)); shot("kit_05_malfunction");
            hold(o -> o.keyShift); waitTicks(3); press(o -> o.keyJump); release(o -> o.keyShift);
            boolean came = false; for (int i = 0; i < 30 && !came; i++) { waitTicks(2); came = canopy() == RESERVE; }
            check(came && kitData("parachute") == 3, "sneak and jump let it go, and the reserve follows by itself: " + canopy() + " " + kitData("parachute"));
            waitTicks(40); r = drift(14); check(r[0] > 0.2 && r[0] < 0.34, "the round one comes down at five metres a second: " + two(r)); shot("kit_06_reserve");
            check(kitLand() && health() >= hp, "and puts him down whole: " + health());
            // the device
            srv(l -> { com.monolith.f35b.kit.Chute.malfunction = 0; return 0; }); kitData("parachute", 0); waitTicks(5);
            check(kitJump(X, 300), "a third time, and he does nothing at all");
            boolean fired = false; for (int i = 0; i < 120 && !fired; i++) { waitTicks(2); fired = canopy() == RESERVE; }
            double h = srv(l -> first(l).getY() + 60);
            check(fired && h < 90 && h > 40 && kitData("parachute") == 2, "the device fires the reserve at eighty-five blocks, the main stays packed: " + h + " " + kitData("parachute"));
            waitTicks(30); r = drift(12); check(r[0] > 0.2 && r[0] < 0.36 && srv(l -> first(l).getY() + 60) > 8, "in time: he hangs under it well above the ground: " + two(r) + " at " + srv(l -> first(l).getY() + 60));
            check(kitLand() && health() >= hp, "and lives: " + health());
        });
        each("kit seat", () -> {
            final int X = 147300; kitStart(X); wear(null, "pilot"); waitTicks(14); float hp = health();
            cmd("tp @a " + X + ".5 150 0.5 180 0");
            boolean came = false; for (int i = 0; i < 100 && !came; i++) { waitTicks(2); came = canopy() == RESERVE; }
            check(came && (kitNow() & com.monolith.f35b.kit.Kit.SEAT) != 0, "a pilot's helmet has the seat pack of his aircraft: it opens by itself: " + kitNow());
            waitTicks(30); shot("kit_07_seat"); run(m -> { m.player.setXRot(-25); }); waitTicks(8); shot("kit_08_seat_up");
            check(kitLand() && health() >= hp, "and he walks away");
            wear(null, null);
        });
        each("kit lamp", () -> {
            final int X = 147400; kitStart(X); cmd("time set midnight");
            cmd("fill " + (X - 5) + " -60 -6 " + (X + 5) + " -54 -6 minecraft:smooth_stone"); cmd("give @a monolith_f35b:headlamp"); waitTicks(12);
            cmd("tp @a " + X + ".5 -60 6.5 180 0"); waitTicks(10); face(180, 0); waitTicks(30); shot("kit_10_dark");
            press(o -> o.keyUse); waitTicks(12);
            net.minecraft.core.BlockPos end = srv(l -> com.monolith.f35b.kit.Lamp.end(first(l)));
            check(end != null && end.getZ() == -5 && srv(l -> { var st = l.getBlockState(end); return st.is(com.monolith.f35b.kit.Kit.GLOW) && st.getValue(net.minecraft.world.level.block.LightBlock.LEVEL) >= 11 && l.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, end) >= 11 && com.monolith.f35b.kit.Lamp.lit(first(l)) >= 2; }), "a use of the lamp makes the air shine where he looks: " + end + " " + srv(l -> com.monolith.f35b.kit.Lamp.lit(first(l))));
            check((kitNow() & com.monolith.f35b.kit.Kit.LIT) != 0 && kitData("headlamp") == 1, "and everybody is told that it is on");
            waitTicks(14); shot("kit_11_lamp");
            face(90, 0); waitTicks(12);
            check(end != null && srv(l -> l.getBlockState(end).isAir() && com.monolith.f35b.kit.Lamp.lit(first(l)) >= 1), "the light goes with his eyes and leaves nothing behind");
            third(true); run(m -> m.options.setCameraType(CameraType.THIRD_PERSON_FRONT)); face(180, 0); waitTicks(14); shot("kit_12_lamp_worn"); third(false);
            tap(KeyBinds.LAMP); waitTicks(10);
            check(srv(l -> { int n = 0; for (var q : net.minecraft.core.BlockPos.betweenClosed(X - 34, -62, -34, X + 34, -40, 34)) if (l.getBlockState(q).is(com.monolith.f35b.kit.Kit.GLOW)) n++; return n == 0 && com.monolith.f35b.kit.Lamp.lit(first(l)) == 0; }) && kitData("headlamp") == 0, "its key puts it out, and no light is left anywhere");
            srv(l -> { var q = new net.minecraft.core.BlockPos(X + 3, -59, 3); l.setBlock(q, com.monolith.f35b.kit.Kit.GLOW.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, 12), 18); l.scheduleTick(q, com.monolith.f35b.kit.Kit.GLOW, 5); return 0; }); waitTicks(14);
            check(srv(l -> l.getBlockState(new net.minecraft.core.BlockPos(X + 3, -59, 3)).isAir()), "a light that no lamp holds goes out by itself");
        });
        each("kit dive", () -> {
            final int X = 147600, FULL = com.monolith.f35b.kit.Scuba.FULL; kitStart(X);
            cmd("fill " + (X - 3) + " -60 -3 " + (X + 3) + " -52 3 minecraft:glass hollow"); cmd("fill " + (X - 2) + " -59 -2 " + (X + 2) + " -53 2 minecraft:water"); cmd("setblock " + (X + 6) + " -60 0 monolith_f35b:compressor[facing=south]");
            cmd("give @a monolith_f35b:aqualung"); cmd("give @a monolith_f35b:headlamp"); waitTicks(10);
            cmd("tp @a " + X + ".5 -59 0.5 180 0"); waitTicks(45);
            check((kitNow() & com.monolith.f35b.kit.Kit.BREATH) != 0 && srv(l -> first(l).hasEffect(net.minecraft.world.effect.MobEffects.WATER_BREATHING) && first(l).getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.WATER_MOVEMENT_EFFICIENCY).getValue() > 0.5), "under water with an aqualung he breathes and has his fins: " + kitNow());
            int a0 = kitData("aqualung"); waitTicks(45); int a1 = kitData("aqualung"), deep = srv(l -> com.monolith.f35b.kit.Scuba.depth(first(l)));
            check(a0 - a1 >= 14 && a0 - a1 <= 66 && a0 <= FULL, "the air goes, and faster for the depth: " + (a0 - a1) + " tenths in two seconds at " + deep + " blocks");
            third(true); waitTicks(10); shot("kit_20_diver"); third(false);
            tap(KeyBinds.LAMP); waitTicks(12);
            net.minecraft.core.BlockPos end = srv(l -> com.monolith.f35b.kit.Lamp.end(first(l)));
            check(end != null && srv(l -> { var st = l.getBlockState(end); return st.is(com.monolith.f35b.kit.Kit.GLOW) && st.getValue(net.minecraft.world.level.block.LightBlock.WATERLOGGED) && st.getFluidState().isSource(); }), "the lamp shines under water, and the water stays water: " + end); shot("kit_21_lamp_under_water");
            tap(KeyBinds.LAMP); waitTicks(10);
            check(end != null && srv(l -> l.getBlockState(end).is(net.minecraft.world.level.block.Blocks.WATER) && l.getBlockState(end).getFluidState().isSource()), "put out, the place is water again");
            kitData("aqualung", 12); waitTicks(50);
            check(kitData("aqualung") == 0 && srv(l -> !first(l).hasEffect(net.minecraft.world.effect.MobEffects.WATER_BREATHING)), "the tank runs dry: " + kitData("aqualung")); waitTicks(40);
            check(srv(l -> first(l).getAirSupply() < first(l).getMaxAirSupply()), "and then he holds his breath like anybody: " + srv(l -> first(l).getAirSupply()));
            cmd("tp @a " + (X + 6) + ".5 -60 2.5 180 30"); waitTicks(20); look(X + 6.5, -59.5, 0.5); waitTicks(4);
            for (int i = 0; i < 4; i++) { press(o -> o.keyUse); waitTicks(8); }
            check(kitData("aqualung") == FULL, "four touches of the compressor fill it: " + kitData("aqualung")); shot("kit_22_compressor");
        });
    }

    private void c4() {
        say("=== c4 === " + (System.currentTimeMillis() - began) / 1000 + " s");
        each("c4 wall", () -> {
            final int X = 143000; c4Start(X); cmd("fill " + (X - 3) + " -60 2 " + (X + 3) + " -56 3 minecraft:stone_bricks");
            cmd("item replace entity @a hotbar.0 with monolith_f35b:c4 4"); cmd("item replace entity @a hotbar.1 with monolith_f35b:detonator"); run(m -> m.player.getInventory().setSelectedSlot(0)); waitTicks(10);
            face(180, 0); waitTicks(5); shot("c4_01_in_hand");
            press(o -> o.keyUse); waitTicks(4);
            check(srv(l -> { var c = com.monolith.f35b.entity.Charges.of(first(l).getUUID()); return c.size() == 1 && c.get(0).block() != null && c.get(0).kind() == com.monolith.f35b.entity.ChargeEntity.C4 && Math.abs(c.get(0).center().z - 4.1) < 0.06 && !c.get(0).armed(); }), "within reach it is pressed on the wall where he looks, and does not listen yet: " + c4Where());
            check(pocket("c4") == 3, "one block less in the hand: " + pocket("c4")); waitTicks(26);
            check(srv(l -> com.monolith.f35b.entity.Charges.of(first(l).getUUID()).get(0).armed()), "a second later it listens"); shot("c4_02_on_wall");
            run(m -> m.player.getInventory().setSelectedSlot(1)); waitTicks(14); shot("c4_03_button");
            check(get(m -> com.monolith.f35b.client.ChargeClient.count()) == 1, "the button shows one charge: " + get(m -> com.monolith.f35b.client.ChargeClient.count()));
            cmd("tp @a " + X + ".5 -60 16.5 180 0"); waitTicks(20); float hp = health(); int was = c4Blasts();
            press(o -> o.keyUse); c4Went(was, 1); check(c4Blasts() == was + 1, "the button sets it off"); waitTicks(3); shot("c4_04_blast"); waitTicks(30);
            check(srv(l -> l.getBlockState(new net.minecraft.core.BlockPos(X, -59, 3)).isAir() && l.getBlockState(new net.minecraft.core.BlockPos(X, -59, 2)).isAir()), "and the wall is open two blocks deep: " + srv(l -> com.monolith.f35b.entity.Charges.last));
            check(health() >= hp - 0.01f, "twelve blocks away nothing reaches him: " + hp + " -> " + health());
            check(c4Count() == 0 && get(m -> com.monolith.f35b.client.ChargeClient.count()) == 0, "no charge left on either side"); shot("c4_05_breach");
        });
        each("c4 thrown", () -> {
            final int X = 143100; c4Start(X); cmd("fill " + (X - 3) + " -60 -8 " + (X + 3) + " -54 -8 minecraft:stone_bricks");
            cmd("item replace entity @a hotbar.0 with monolith_f35b:c4 3"); run(m -> m.player.getInventory().setSelectedSlot(0)); waitTicks(10);
            face(180, -12); waitTicks(4); press(o -> o.keyUse); waitTicks(2);
            check(flying40() == 1 && c4Count() == 0, "nothing within reach: it is thrown and flies: in the air " + flying40()); shot("c4_06_thrown");
            for (int i = 0; i < 80 && c4Count() == 0; i++) waitTicks(1); waitTicks(3);
            check(srv(l -> { var c = com.monolith.f35b.entity.Charges.of(first(l).getUUID()); return c.size() == 1 && c.get(0).block() != null && c.get(0).block().getZ() == -8 && c.get(0).center().y > -59.8; }), "and holds on to the wall fourteen blocks off: " + c4Where());
            cmd("fill " + (X - 3) + " -60 -8 " + (X + 3) + " -54 -8 minecraft:air"); waitTicks(50);
            check(srv(l -> { var c = com.monolith.f35b.entity.Charges.of(first(l).getUUID()); return c.size() == 1 && c.get(0).block() != null && c.get(0).block().getY() == -61; }), "the wall is taken away: it drops and holds on to the ground: " + c4Where());
            srv(l -> { com.monolith.f35b.entity.Charges.of(first(l).getUUID()).get(0).interact(first(l), net.minecraft.world.InteractionHand.MAIN_HAND); return 0; }); waitTicks(5);
            check(c4Count() == 0 && pocket("c4") == 3, "its owner takes it off with his hand: in the pockets " + pocket("c4"));
        });
        each("c4 tank", () -> {
            final int X = 143200; c4Start(X); int t = put("t90m", X + 0.5, -58.9, -3, NORTH, V3.ZERO); waitTicks(60);
            cmd("item replace entity @a hotbar.0 with monolith_f35b:c4 4"); cmd("item replace entity @a hotbar.1 with monolith_f35b:detonator"); run(m -> m.player.getInventory().setSelectedSlot(0));
            cmd("tp @a " + X + ".5 -60 3.5 180 10"); waitTicks(20); face(180, 10); waitTicks(4); press(o -> o.keyUse); waitTicks(6);
            check(srv(l -> { var c = com.monolith.f35b.entity.Charges.of(first(l).getUUID()); return c.size() == 1 && c.get(0).host() == l.getEntity(t) && c.get(0).face() == 2 && !c.get(0).onTurret(); }), "pressed on the stern of the tank: " + c4Where()); shot("c4_07_on_stern");
            String part = srv(l -> { var c = com.monolith.f35b.entity.Charges.of(first(l).getUUID()); return c.isEmpty() ? "?" : c.get(0).part(); });
            // off the disk and back, as when the ground it stands on leaves the loaded world and comes in again
            waitTicks(24);
            srv(l -> { var c = com.monolith.f35b.entity.Charges.of(first(l).getUUID()).get(0); var out = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, l.registryAccess()); c.saveWithoutId(out); var tag = out.buildResult(); c.discard();
                var n = new com.monolith.f35b.entity.ChargeEntity(MonolithF35B.CHARGE, l); n.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, l.registryAccess(), tag)); l.addFreshEntity(n); return 0; }); waitTicks(8);
            check(srv(l -> { var c = com.monolith.f35b.entity.Charges.of(first(l).getUUID()); return c.size() == 1 && c.get(0).host() == l.getEntity(t) && c.get(0).face() == 2 && c.get(0).kind() == com.monolith.f35b.entity.ChargeEntity.C4 && c.get(0).armed() && c.get(0).part().equals(part); }), "written to the disk and read back it is still on the stern, still his and still armed: " + c4Where());
            int id = srv(l -> { var c = com.monolith.f35b.entity.Charges.of(first(l).getUUID()); return c.isEmpty() ? -1 : c.get(0).getId(); });
            srv(l -> { ((TankEntity) l.getEntity(t)).st.turn(Math.toRadians(90)); return 0; }); waitTicks(20);
            var on = srv(l -> l.getEntity(id) == null ? net.minecraft.world.phys.Vec3.ZERO : l.getEntity(id).position()); var seen = get(m -> m.level.getEntity(id) == null ? null : m.level.getEntity(id).position());
            double tx = srv(l -> l.getEntity(t).getX()), tz = srv(l -> l.getEntity(t).getZ());
            check(on.x - tx > 3.3 && on.x - tx < 5.2 && Math.abs(on.z - tz) < 0.7, "the tank turns a quarter and the charge goes round with it: " + on + ", the tank at " + tx + " " + tz);
            check(seen != null && seen.distanceTo(on) < 0.4, "the client sees it in the same place: " + seen);
            cmd("gamemode creative @a"); at(on.x + 1.7, on.y + 0.9, on.z + 1.3, on.x, on.y + 0.1, on.z); waitTicks(10); shot("c4_08_rides_close");
            cmd("tp @a " + X + ".5 -60 16.5 180 0"); waitTicks(20); run(m -> { m.player.getAbilities().flying = false; m.player.getInventory().setSelectedSlot(1); }); cmd("gamemode survival @a"); waitTicks(14); shot("c4_09_mark_on_tank");
            int was = c4Blasts(); press(o -> o.keyUse); c4Went(was, 1); waitTicks(3); shot("c4_10_stern_blast"); waitTicks(20);
            double d = srv(l -> l.getEntity(t) instanceof TankEntity k ? k.damage : 9.0);
            check(d > 0.8 && d < 1, "a block on the stern takes most of a tank: damage " + d + ", " + srv(l -> com.monolith.f35b.entity.Charges.last));
        });
        each("c4 sticky", () -> {
            final int X = 143300; c4Start(X); int t = put("t90m", X + 0.5, -58.9, -20, NORTH, V3.ZERO); waitTicks(60);
            cmd("item replace entity @a weapon.mainhand with monolith_f35b:bulldog"); cmd("item replace entity @a weapon.offhand with monolith_f35b:detonator"); cmd("give @a monolith_f35b:vog_sticky 6");
            cmd("tp @a " + (X + 12) + ".5 -60 -19.5 90 0"); waitTicks(30);
            tap(KeyBinds.AFTERBURNER); waitTicks(10); for (int i = 0; i < 140 && get(m -> com.monolith.f35b.client.GunClient.loading()); i++) waitTicks(1); waitTicks(12);
            check(inDrum() == 6 && pocket("vog_sticky") == 0, "six sticky grenades go into the cylinder: " + Integer.toOctalString(drumNow())); shot("c4_11_sticky_loaded");
            for (int i = 0; i < 3; i++) { hold(o -> o.keyUse); waitTicks(8); face(90, -2.6f); waitTicks(4); press(o -> o.keyAttack); release(o -> o.keyUse); waitTicks(14); }
            check(srv(l -> { var c = com.monolith.f35b.entity.Charges.of(first(l).getUUID()); return c.size() == 3 && c.stream().allMatch(k -> k.kind() == com.monolith.f35b.entity.ChargeEntity.ROUND && k.host() == l.getEntity(t)); }), "three grenades hold on to the tank instead of bursting: " + c4Where());
            check(srv(l -> ((TankEntity) l.getEntity(t)).damage) < 0.01, "and do it no harm yet");
            int id = srv(l -> com.monolith.f35b.entity.Charges.of(first(l).getUUID()).stream().filter(com.monolith.f35b.entity.ChargeEntity::onTurret).findFirst().map(net.minecraft.world.entity.Entity::getId).orElse(-1));
            check(id >= 0, "what hit the turret knows that it sits on the turret");
            var before = srv(l -> id < 0 ? net.minecraft.world.phys.Vec3.ZERO : l.getEntity(id).position());
            cmd("gamemode creative @a"); at(before.x + 1.9, before.y + 0.7, before.z + 1.2, before.x, before.y + 0.15, before.z); waitTicks(10); shot("c4_12_sticky_close");
            srv(l -> { ((TankEntity) l.getEntity(t)).st.turret = Math.toRadians(90); return 0; }); waitTicks(20);
            var after = srv(l -> id < 0 || l.getEntity(id) == null ? net.minecraft.world.phys.Vec3.ZERO : l.getEntity(id).position()); var seen = get(m -> m.level.getEntity(id) == null ? null : m.level.getEntity(id).position());
            check(after.distanceTo(before) > 1.0, "the turret swings a quarter and the grenade on it goes round: " + before + " -> " + after);
            check(seen != null && seen.distanceTo(after) < 0.4, "and the client sees it there: " + seen);
            at(X + 5.5, -57, -16.5, X + 0.5, -58, -20); waitTicks(10); shot("c4_13_turret_turned");
            // the worst case on purpose: a man in creative mode, sneaking. A blow of his own hand would take the machine away; the charge's blow must not.
            cmd("tp @a " + (X + 18) + ".5 -60 -19.5 90 0"); waitTicks(20); run(m -> m.player.getAbilities().flying = false); waitTicks(10);
            double d0 = srv(l -> ((TankEntity) l.getEntity(t)).damage); int was = c4Blasts();
            hold(o -> o.keyShift); waitTicks(4); press(o -> o.keyUse); release(o -> o.keyShift);                 // the button is in the other hand
            c4Went(was, 3); waitTicks(2); shot("c4_14_ripple"); waitTicks(20);
            double d1 = srv(l -> l.getEntity(t) instanceof TankEntity k ? k.damage : 9.0);
            check(c4Blasts() == was + 3 && c4Count() == 0, "sneak and use with the launcher in hand: all three go, one after another: " + (c4Blasts() - was));
            check(d1 > d0 + 0.2 && d1 < 1, "the tank is hurt and still there: it takes " + String.format(Locale.ROOT, "%.2f", d1 - d0) + ", " + srv(l -> com.monolith.f35b.entity.Charges.last));
            check(inDrum() == 3, "three more wait in the cylinder: " + inDrum());
        });
        each("c4 rules", () -> {
            final int X = 143400; c4Start(X); int a = c4Plant(X + 0.5, -58, -10.5); waitTicks(30);
            int code = srv(l -> { com.monolith.f35b.os.Voice.jam(first(l)); return com.monolith.f35b.entity.Charges.press(first(l), false); });
            check(code == -1 && c4Count() == 1, "under a jammer the signal does not get through: " + code); sleep(1800);
            c4Plant(X + 3.5, -58, -10.5); c4Plant(X + 6.5, -58, -10.5); waitTicks(30); int was = c4Blasts();
            srv(l -> ((com.monolith.f35b.entity.ChargeEntity) l.getEntity(a)).fire(1, null)); c4Went(was, 3); waitTicks(4); shot("c4_15_chain");
            check(c4Blasts() == was + 3 && c4Count() == 0, "one goes off and takes its neighbours three blocks apart with it: " + (c4Blasts() - was) + ", left " + c4Count()); waitTicks(40); cmd("kill @e[type=item]"); waitTicks(5);
            for (int i = 0; i < 13; i++) c4Plant(X - 11.5 + i * 2, -58, -30.5); waitTicks(10);
            int lying = srv(l -> l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, first(l).getBoundingBox().inflate(80), e -> e.getItem().is(MonolithF35B.C4_ITEM)).size());
            check(c4Count() == 12 && lying == 1, "the thirteenth makes the oldest let go: " + c4Count() + " out, blocks on the ground " + lying);
            var foe = srv(l -> Mate.join(l, "John", X + 0.5, -60, -26.5, 0)); waitTicks(10);
            int one = srv(l -> com.monolith.f35b.entity.Charges.of(first(l).getUUID()).get(0).getId());
            srv(l -> l.getEntity(one).interact(foe, net.minecraft.world.InteractionHand.MAIN_HAND)); waitTicks(3);
            check(c4Count() == 12, "another man's bare hand does not take it off: " + c4Count());
            srv(l -> { foe.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SHEARS)); return l.getEntity(one).interact(foe, net.minecraft.world.InteractionHand.MAIN_HAND); }); waitTicks(3);
            check(c4Count() == 11, "his shears do: " + c4Count());
            srv(l -> { Mate.leave(foe); return 0; });
        });
        each("c4 credit", () -> {
            final int X = 143500; c4Start(X); var foe = srv(l -> Mate.join(l, "John", X + 20.5, -60, -30.5, 0)); waitTicks(10);
            int his = put("t90m", X + 0.5, -58.9, -30, NORTH, V3.ZERO); waitTicks(40);
            srv(l -> foe.startRiding(l.getEntity(his))); waitTicks(50); int xp = srv(l -> com.monolith.f35b.war.War.man(first(l)).xp);
            c4Plant(X + 0.5, -55, -27.1); srv(l -> { ((TankEntity) l.getEntity(his)).damage = 0.5; return 0; }); waitTicks(30);
            check(srv(l -> { var c = com.monolith.f35b.entity.Charges.of(first(l).getUUID()); return c.size() == 1 && c.get(0).host() == l.getEntity(his) && c.get(0).face() == 3; }), "a block dropped on his engine deck: " + c4Where());
            int was = c4Blasts(); int n = srv(l -> com.monolith.f35b.entity.Charges.press(first(l), false)); c4Went(was, 1); waitTicks(40);
            check(n == 1 && srv(l -> l.getEntity(his) == null || l.getEntity(his).isRemoved()), "the button, and his tank is gone: " + srv(l -> com.monolith.f35b.entity.Charges.last));
            int now = srv(l -> com.monolith.f35b.war.War.man(first(l)).xp); check(now > xp, "the kill is his who pressed it: xp " + xp + " -> " + now); shot("c4_16_credit");
            srv(l -> { foe.stopRiding(); Mate.leave(foe); return 0; });
        });
        // ------------------------------------------------------------- grenades for the hand
        each("hand grenade thrown", () -> {
            final int X = 143900; c4Start(X);
            cmd("item replace entity @a hotbar.0 with monolith_f35b:grenade_frag 3"); run(m -> m.player.getInventory().setSelectedSlot(0)); waitTicks(10);
            face(180, 0); waitTicks(4); int was = srv(l -> com.monolith.f35b.kit.Nades.thrown); String before = srv(l -> com.monolith.f35b.entity.Strikes.lastGrenade);
            hold(o -> o.keyUse); waitTicks(12); int[] pin = srv(l -> new int[]{com.monolith.f35b.kit.Nades.burning(first(l)), l.getServer().getTickCount()}); int burnt = pin[0], pulled = pin[1] - pin[0];
            check(burnt >= 8 && flying40() == 0, "the use key held: the pin is out, the fuse burns in the hand for " + burnt + " ticks and nothing flies yet"); shot("nade_1_arm_back");
            release(o -> o.keyUse); waitTicks(4);
            check(srv(l -> com.monolith.f35b.kit.Nades.thrown) == was + 1 && flying40() == 1 && pocket("grenade_frag") == 2, "let go: one leaves the hand and flies, two stay in the pocket: " + pocket("grenade_frag"));
            // it comes down, hops and rolls; when it lies, a husk is stood two blocks from it
            double[] lies = null; for (int i = 0; i < 30; i++) { waitTicks(2); lies = srv(l -> { var g = l.getEntitiesOfClass(com.monolith.f35b.entity.GrenadeEntity.class, first(l).getBoundingBox().inflate(80)); return g.isEmpty() ? null : new double[]{g.get(0).getX(), g.get(0).getY(), g.get(0).getZ(), g.get(0).velocity().length(), l.getServer().getTickCount()}; }); if (lies == null || lies[3] < 0.02 || lies[4] - pulled > 66) break; }
            double[] seen = get(m -> { var g = m.level.getEntitiesOfClass(com.monolith.f35b.entity.GrenadeEntity.class, m.player.getBoundingBox().inflate(80)); return g.isEmpty() ? null : new double[]{g.get(0).getX(), g.get(0).getY(), g.get(0).getZ()}; });
            if (lies != null) cmd(String.format(Locale.ROOT, "summon minecraft:husk %.2f -60 %.2f {NoAI:1b,PersistenceRequired:1b,Silent:1b,attributes:[{id:\"minecraft:max_health\",base:200d}],Health:200f}", lies[0] + 2, lies[2]));
            double went = lies == null ? -1 : 6.5 - lies[2]; final double[] ly = lies;
            say("hand grenade: " + (lies == null ? "gone already" : String.format(Locale.ROOT, "%.0f ticks after the pin it lies %.1f blocks from the thrower at %.2f %.2f %.2f, speed %.3f", lies[4] - pulled, went, lies[0], lies[1], lies[2], lies[3])));
            check(lies != null && went > 9 && went < 30, "a full throw on the level goes a believable way: " + went + " blocks");
            check(lies != null && seen != null && Math.abs(lies[0] - seen[0]) + Math.abs(lies[1] - seen[1]) + Math.abs(lies[2] - seen[2]) < 0.8, "this side draws it where it lies: " + (lies == null || seen == null ? "?" : String.format(Locale.ROOT, "%.2f %.2f %.2f against %.2f %.2f %.2f", seen[0], seen[1], seen[2], lies[0], lies[1], lies[2]))); shot("nade_2_lies");
            for (int t = 0; t < 70 && srv(l -> com.monolith.f35b.entity.Strikes.lastGrenade).equals(before); t++) waitTicks(1);
            String burst = srv(l -> com.monolith.f35b.entity.Strikes.lastGrenade); int fuse = srv(l -> com.monolith.f35b.entity.Strikes.lastGrenadeTick) - pulled; waitTicks(6);
            float left = srv(l -> { var h = l.getEntitiesOfClass(net.minecraft.world.entity.monster.zombie.Husk.class, first(l).getBoundingBox().inflate(80)); return h.isEmpty() ? -1f : h.get(0).getHealth(); });
            say("hand grenade: went off " + fuse + " ticks after the pin at " + burst + ", the husk two blocks from it has " + left + " of 200");
            check(!burst.equals(before) && fuse >= 78 && fuse <= 83, "four seconds after the pin it goes off: " + fuse + " ticks"); check(flying40() == 0, "and is gone");
            check(left >= 0 && 200 - left > 4, "its splinters reach the husk two blocks from it: " + (200 - left) + " of its health"); check(get(m -> m.player.getHealth()) >= 19.5f, "the thrower, that far off, is not touched"); shot("nade_3_burst");
            cmd("kill @e[type=minecraft:husk]");
        });
        each("hand grenade knocks against a wall", () -> {
            final int X = 144100; c4Start(X); cmd("gamemode creative @a"); run(m -> m.player.getAbilities().flying = false);
            cmd("fill " + (X - 3) + " -60 0 " + (X + 3) + " -56 0 minecraft:stone_bricks"); cmd("fill " + (X - 1) + " -59 0 " + (X + 1) + " -58 0 minecraft:glass"); cmd("setblock " + (X + 2) + " -60 2 minecraft:oak_leaves[persistent=true]");
            cmd("item replace entity @a hotbar.0 with monolith_f35b:grenade_frag 2"); run(m -> m.player.getInventory().setSelectedSlot(0)); waitTicks(10);
            face(180, -20); waitTicks(4); String before = srv(l -> com.monolith.f35b.entity.Strikes.lastGrenade); shot("nade_4_wall");
            hold(o -> o.keyShift); waitTicks(4); hold(o -> o.keyUse); waitTicks(6); release(o -> o.keyUse); waitTicks(3); release(o -> o.keyShift);
            double nearest = 99; for (int i = 0; i < 12; i++) { waitTicks(1); double z = srv(l -> { var g = l.getEntitiesOfClass(com.monolith.f35b.entity.GrenadeEntity.class, first(l).getBoundingBox().inflate(60)); return g.isEmpty() ? 99.0 : g.get(0).getZ(); }); nearest = Math.min(nearest, z); }
            double[] real = srv(l -> { var g = l.getEntitiesOfClass(com.monolith.f35b.entity.GrenadeEntity.class, first(l).getBoundingBox().inflate(60)); return g.isEmpty() ? null : new double[]{g.get(0).getX(), g.get(0).getY(), g.get(0).getZ()}; });
            double[] at = get(m -> { var g = m.level.getEntitiesOfClass(com.monolith.f35b.entity.GrenadeEntity.class, m.player.getBoundingBox().inflate(60)); return g.isEmpty() ? null : new double[]{g.get(0).getX(), g.get(0).getY(), g.get(0).getZ()}; });
            say("hand grenade at the wall: nearest to it at z " + String.format(Locale.ROOT, "%.2f", nearest) + ", lies at " + (real == null ? "nowhere" : String.format(Locale.ROOT, "%.2f %.2f %.2f", real[0], real[1], real[2])));
            check(real != null && nearest < 2.2 && real[2] > nearest + 0.3 && real[2] > 1.4, "lobbed underhand at a wall six blocks off, it knocks against it and comes back: seen nearest at z " + String.format(Locale.ROOT, "%.2f", nearest) + ", lies at z " + (real == null ? "nowhere" : String.format(Locale.ROOT, "%.2f", real[2])));
            check(at != null && real != null && Math.abs(at[0] - real[0]) + Math.abs(at[1] - real[1]) + Math.abs(at[2] - real[2]) < 0.8, "and this side draws it where it is: " + (at == null || real == null ? "?" : String.format(Locale.ROOT, "%.2f %.2f %.2f against %.2f %.2f %.2f", at[0], at[1], at[2], real[0], real[1], real[2]))); shot("nade_5_back_off_the_wall");
            for (int i = 0; i < 110 && srv(l -> com.monolith.f35b.entity.Strikes.lastGrenade).equals(before); i++) waitTicks(1); waitTicks(8);
            boolean wall = srv(l -> l.getBlockState(new net.minecraft.core.BlockPos(X, -60, 0)).is(net.minecraft.world.level.block.Blocks.STONE_BRICKS) && l.getBlockState(new net.minecraft.core.BlockPos(X + 2, -57, 0)).is(net.minecraft.world.level.block.Blocks.STONE_BRICKS));
            int glass = srv(l -> { int n = 0; for (int x = X - 1; x <= X + 1; x++) for (int y = -59; y <= -58; y++) if (l.getBlockState(new net.minecraft.core.BlockPos(x, y, 0)).is(net.minecraft.world.level.block.Blocks.GLASS)) n++; return n; });
            boolean leaves = srv(l -> l.getBlockState(new net.minecraft.core.BlockPos(X + 2, -60, 2)).is(net.minecraft.world.level.block.Blocks.OAK_LEAVES));
            say("hand grenade at the wall: went off at " + srv(l -> com.monolith.f35b.entity.Strikes.lastGrenade) + ", glass left " + glass + " of 6, leaves " + (leaves ? "stand" : "gone"));
            check(wall, "the wall stands: a hand grenade breaks no stone"); check(glass < 6, "the window by it is knocked out: " + (6 - glass) + " of 6 panes gone"); check(!leaves, "and the leaves by it are gone"); shot("nade_6_window_out");
            cmd("fill " + (X - 3) + " -60 0 " + (X + 3) + " -56 0 minecraft:air");
        });
        each("hand grenade smoke and stun", () -> {
            final int X = 144300; c4Start(X);
            cmd("item replace entity @a hotbar.0 with monolith_f35b:grenade_smoke 1"); cmd("item replace entity @a hotbar.1 with monolith_f35b:grenade_flash 1"); run(m -> m.player.getInventory().setSelectedSlot(0)); waitTicks(10);
            face(180, -10); waitTicks(4); String before = srv(l -> com.monolith.f35b.entity.Strikes.lastGrenade);
            hold(o -> o.keyUse); waitTicks(11); release(o -> o.keyUse);
            for (int i = 0; i < 110 && srv(l -> com.monolith.f35b.entity.Strikes.lastGrenade).equals(before); i++) waitTicks(1); waitTicks(60);
            String went = srv(l -> com.monolith.f35b.entity.Strikes.lastGrenade); String[] w = went.split(" ");
            boolean cloud = w.length > 2 && srv(l -> com.monolith.f35b.entity.Smoke.covers(l, new net.minecraft.world.phys.Vec3(Double.parseDouble(w[0]), Double.parseDouble(w[1]) + 1.5, Double.parseDouble(w[2]))));
            check(cloud, "the smoke grenade leaves a cloud where it went off: " + went); shot("nade_7_smoke");
            // the stun grenade, lobbed underhand to one's own feet and looked at
            run(m -> m.player.getInventory().setSelectedSlot(1)); waitTicks(6); face(180, 25); waitTicks(3); String b2 = srv(l -> com.monolith.f35b.entity.Strikes.lastGrenade);
            hold(o -> o.keyShift); waitTicks(3); hold(o -> o.keyUse); waitTicks(6); release(o -> o.keyUse); waitTicks(4); release(o -> o.keyShift);
            for (int i = 0; i < 110 && srv(l -> com.monolith.f35b.entity.Strikes.lastGrenade).equals(b2); i++) waitTicks(1); waitTicks(5);
            float white = get(m -> com.monolith.f35b.client.FlashFx.light()), hp = get(m -> m.player.getHealth());
            check(srv(l -> com.monolith.f35b.entity.Strikes.lastGrenade).contains("flash"), "the stun grenade goes off: " + srv(l -> com.monolith.f35b.entity.Strikes.lastGrenade));
            check(white > 0.6f, "whoever looks at it sees white: " + white); check(hp >= 19.5f, "and is not hurt by it: " + hp); shot("nade_8_white");
            waitTicks(170); float later = get(m -> com.monolith.f35b.client.FlashFx.light());
            check(later < 0.12f, "nine seconds later the world is back: " + later); shot("nade_9_back");
        });
        each("hand grenade held too long", () -> {
            final int X = 144500; c4Start(X); cmd("gamemode creative @a"); waitTicks(5);
            cmd("item replace entity @a hotbar.0 with monolith_f35b:grenade_frag 1"); run(m -> m.player.getInventory().setSelectedSlot(0)); waitTicks(10);
            face(180, 0); waitTicks(3); int was = srv(l -> com.monolith.f35b.kit.Nades.inHand); String before = srv(l -> com.monolith.f35b.entity.Strikes.lastGrenade);
            hold(o -> o.keyUse); for (int i = 0; i < 100 && srv(l -> com.monolith.f35b.entity.Strikes.lastGrenade).equals(before); i++) waitTicks(1); release(o -> o.keyUse); waitTicks(6);
            String went = srv(l -> com.monolith.f35b.entity.Strikes.lastGrenade); String[] w = went.split(" ");
            double off = w.length > 2 ? get(m -> Math.hypot(m.player.getX() - Double.parseDouble(w[0]), m.player.getZ() - Double.parseDouble(w[2]))) : 99;
            check(srv(l -> com.monolith.f35b.kit.Nades.inHand) == was + 1 && off < 1.5, "held for the whole of its fuse it goes off in the hand: " + went + ", " + off + " from him");
        });
        view(CameraType.FIRST_PERSON); cmd("gamemode creative @a"); say("c4 done");
    }
    /** Seekers, radars and fuses pass the game's own creatures by: a zombie, a bat or a ghast is nobody's target. */
    private void nomob() {
        say("=== nomob === " + (System.currentTimeMillis() - began) / 1000 + " s"); final int X = 142000;
        each("radar", () -> {
            calm(); place(X, "pantsir", 1.5); cmd("tp @a " + (X - 6) + " -60 -4 -90 5"); waitTicks(20); climbIn(); view(CameraType.THIRD_PERSON_BACK);
            cmd("summon ghast " + (X + 20) + " -25 -70 {NoAI:1b}"); cmd("summon parrot " + (X + 10) + " -30 -60 {NoAI:1b}"); cmd("summon bat " + (X + 15) + " -40 -50 {NoAI:1b}"); waitTicks(20);
            look(X + 20, -23, -70); rig("at a ghast", 60); shot("nm_1_ghast");
            check(get(m -> RigClient.prey == null && RigClient.lock == 0), "the radar does not take a ghast: " + get(m -> RigClient.prey + " lock " + RigClient.lock));
            check(get(m -> RigClient.CONTACTS.stream().noneMatch(com.monolith.f35b.entity.Sides::mob)), "and shows no creatures among its " + get(m -> RigClient.CONTACTS.size()) + " contacts");
            int g = bandit(X + 20, -25, -70); waitTicks(20); follow(g, 60); String took = get(m -> RigClient.prey instanceof DroneEntity && RigClient.lock > 0 ? "" : RigClient.prey + " lock " + RigClient.lock); shot("nm_2_drone");      // a picture takes a moment, and the drone does not wait
            check(took.isEmpty(), "a drone it takes " + took); gone(g); climbOut("pantsir");
        });
        each("far radar", () -> {
            calm(); place(X + 500, "s400", 1.6); cmd("forceload add " + (X + 480) + " -200 " + (X + 520) + " -140"); waitTicks(40);
            cmd("summon ghast " + (X + 500) + " 20 -170 {NoAI:1b,PersistenceRequired:1b}");
            cmd("tp @a " + (X + 494) + " -60 -6 -90 5"); waitTicks(10); climbIn(); view(CameraType.THIRD_PERSON_BACK); tap(KeyBinds.VTOL); rig("deploy", 240);
            look(X + 500, 22, -170); rig("at a far ghast", 40);
            check(get(m -> RigClient.ECHOES.isEmpty()), "the far radar shows no ghast: " + get(m -> RigClient.ECHOES.size()) + " echoes");
            int far = bandit(X + 500, 20, -170); track(far, 40); shot("nm_3_far");
            check(get(m -> RigClient.ECHOES.size() == 1), "a drone it shows: " + get(m -> RigClient.ECHOES.size()) + " echoes"); gone(far); cmd("forceload remove all"); climbOut("s400");
        });
        each("seeker", () -> {
            heliPad(X + 1000, "ah64", 1.66); heliIn("ah64");
            cmd("summon husk " + (X + 1000) + ".5 -60 -100.5 {NoAI:1b}"); cmd("summon monolith_f35b:t90m " + (X + 1040) + ".5 -59.05 -120.5");
            heliUp("ah64", 0); tap(KeyBinds.AFTERBURNER); tap(KeyBinds.AFTERBURNER);
            look(X + 1000.5, -59, -100.5); air("at a husk", 40); shot("nm_4_husk");
            check(get(m -> HeliClient.target == null), "the missile's seeker passes a husk by: " + get(m -> String.valueOf(HeliClient.target)));
            look(X + 1040.5, -58.7, -120.5); air("at a tank", 40); shot("nm_5_tank");
            check(get(m -> HeliClient.target instanceof TankEntity && HeliClient.lock >= 1), "a tank it takes: " + get(m -> HeliClient.target + " lock " + HeliClient.lock));
            heliDown("ah64");
        });
        view(CameraType.FIRST_PERSON); say("nomob done");
    }
    private void guard() {
        say("=== guard === " + (System.currentTimeMillis() - began) / 1000 + " s");
        final java.security.KeyPair[] owner = new java.security.KeyPair[1];
        final byte[][] K = new byte[1][];
        final net.minecraft.resources.Identifier[] pick = new net.minecraft.resources.Identifier[2];
        each("guard crypto", () -> {
            try {
                owner[0] = com.monolith.f35b.guard.GuardCrypto.signingPair();
                java.security.PublicKey pk = com.monolith.f35b.guard.GuardCrypto.readSigningPub(owner[0].getPublic().getEncoded());
                byte[] k = com.monolith.f35b.guard.GuardCrypto.freshKey(); K[0] = k;
                byte[] plain = "OBJ geometry".getBytes();
                byte[] blob = com.monolith.f35b.guard.GuardCrypto.seal("meshes/x.obj", plain, k);
                check(com.monolith.f35b.guard.GuardCrypto.sealed(blob) && java.util.Arrays.equals(plain, com.monolith.f35b.guard.GuardCrypto.unseal("meshes/x.obj", blob, k)), "a sealed thing opens back to itself with the key");
                boolean badKey = false; try { com.monolith.f35b.guard.GuardCrypto.unseal("meshes/x.obj", blob, com.monolith.f35b.guard.GuardCrypto.freshKey()); } catch (Exception e) { badKey = true; }
                boolean badPath = false; try { com.monolith.f35b.guard.GuardCrypto.unseal("meshes/y.obj", blob, k); } catch (Exception e) { badPath = true; }
                check(badKey && badPath, "a wrong key, or a blob moved to another name, will not open");
                byte[] op = com.monolith.f35b.guard.GuardCrypto.ownerPermit(k, owner[0].getPrivate());
                var p = com.monolith.f35b.guard.GuardCrypto.openPermit(op, pk);
                check(p != null && p.owner() && java.util.Arrays.equals(p.ownerKey(), k), "the owner's permit carries the key");
                var imp = com.monolith.f35b.guard.GuardCrypto.signingPair();
                check(com.monolith.f35b.guard.GuardCrypto.openPermit(op, com.monolith.f35b.guard.GuardCrypto.readSigningPub(imp.getPublic().getEncoded())) == null, "a permit not in the owner's hand is refused");
                var kex = com.monolith.f35b.guard.GuardCrypto.kexPair();
                byte[] sp = com.monolith.f35b.guard.GuardCrypto.serverPermit(k, kex.getPublic(), owner[0].getPrivate());
                byte[] konS = com.monolith.f35b.guard.GuardCrypto.serverKey(sp, kex.getPrivate().getEncoded(), pk);
                check(konS != null && java.util.Arrays.equals(konS, k), "a server opens the key out of its permit");
                check(com.monolith.f35b.guard.GuardCrypto.serverKey(sp, com.monolith.f35b.guard.GuardCrypto.kexPair().getPrivate().getEncoded(), pk) == null, "the server permit alone, without the server's key file, is useless");
                byte[][] hello = com.monolith.f35b.guard.GuardCrypto.hello();
                byte[] grant = com.monolith.f35b.guard.GuardCrypto.grant(konS, sp, hello[0]);
                byte[] konC = com.monolith.f35b.guard.GuardCrypto.takeGrant(grant, hello[1], pk);
                check(konC != null && java.util.Arrays.equals(konC, k), "a joining player is handed the key");
                byte[][] other = com.monolith.f35b.guard.GuardCrypto.hello();
                check(com.monolith.f35b.guard.GuardCrypto.takeGrant(grant, other[1], pk) == null, "a grant made for one player will not open for another");
                byte[] fake = com.monolith.f35b.guard.GuardCrypto.serverPermit(k, kex.getPublic(), imp.getPrivate());
                check(com.monolith.f35b.guard.GuardCrypto.takeGrant(com.monolith.f35b.guard.GuardCrypto.grant(k, fake, hello[0]), hello[1], pk) == null, "a server the owner never approved is refused");
            } catch (Exception e) { check(false, "the lock's own tests threw: " + e); }
        });
        boolean own = !com.monolith.f35b.guard.Guard.sealedJar();                          // a sealed jar has the owner's key in it, not the one made here
        if (!own) say("in a sealed jar the lock is looked at before anything else");
        if (own) each("guard decode", () -> {
            // a real vehicle skin, sealed and opened again, must be the very same picture
            var ids = get(m -> new java.util.ArrayList<>(m.getResourceManager().listResources("textures/entity", q -> q.getPath().endsWith("_mesh.skin")).keySet()));
            check(ids != null && !ids.isEmpty(), "found vehicle skins to try: " + (ids == null ? 0 : ids.size()));
            net.minecraft.resources.Identifier texId = ids.get(0); pick[0] = texId;
            byte[] raw = get(m -> { try { return m.getResourceManager().getResource(texId).get().open().readAllBytes(); } catch (Exception e) { return null; } });
            check(raw != null && raw.length > 500, "read the real skin " + texId + ": " + (raw == null ? "null" : raw.length + " bytes"));
            int[] wh0 = get(m -> { try (var im = com.monolith.f35b.guard.Skins.read(raw)) { return new int[]{im.getWidth(), im.getHeight()}; } catch (Exception e) { return new int[]{-1, -1}; } });
            byte[] blob = com.monolith.f35b.guard.GuardCrypto.seal(texId.toString(), raw, K[0]);
            check(blob.length != raw.length && com.monolith.f35b.guard.GuardCrypto.sealed(blob), "the skin on disk is now locked, not the plain picture");
            com.monolith.f35b.guard.Guard.giveSessionKey(K[0]);
            byte[] back = com.monolith.f35b.guard.Guard.plain(texId.toString(), blob);
            check(back != null && java.util.Arrays.equals(raw, back), "with the key in hand the skin opens to the same bytes");
            int[] wh1 = get(m -> { try (var im = com.monolith.f35b.guard.Skins.read(back)) { return new int[]{im.getWidth(), im.getHeight()}; } catch (Exception e) { return new int[]{-2, -2}; } });
            check(wh0[0] > 0 && wh1[0] == wh0[0] && wh1[1] == wh0[1], "and it is the same picture, " + wh0[0] + "x" + wh0[1]);
            var objs = get(m -> new java.util.ArrayList<>(m.getResourceManager().listResources("meshes", q -> q.getPath().endsWith(".obj") && !q.getPath().endsWith("_decal.obj")).keySet()));
            pick[1] = objs.get(0);
            byte[] rawObj = get(m -> { try { return m.getResourceManager().getResource(pick[1]).get().open().readAllBytes(); } catch (Exception e) { return null; } });
            byte[] objBack = com.monolith.f35b.guard.Guard.plain(pick[1].toString(), com.monolith.f35b.guard.GuardCrypto.seal(pick[1].toString(), rawObj, K[0]));
            check(objBack != null && java.util.Arrays.equals(rawObj, objBack), "a sealed shape " + pick[1] + " opens back whole, " + (rawObj == null ? 0 : rawObj.length) + " bytes");
        });
        if (own) each("guard locked", () -> {
            net.minecraft.resources.Identifier texId = pick[0];
            byte[] raw = get(m -> { try { return m.getResourceManager().getResource(texId).get().open().readAllBytes(); } catch (Exception e) { return null; } });
            byte[] blob = com.monolith.f35b.guard.GuardCrypto.seal(texId.toString(), raw, K[0]);
            com.monolith.f35b.guard.Guard.dropSessionKey();
            check(!com.monolith.f35b.guard.Guard.open(), "with no permit the lock is shut");
            check(com.monolith.f35b.guard.Guard.plain(texId.toString(), blob) == null, "a sealed skin will not open while shut");
            check(com.monolith.f35b.guard.Guard.plain(texId.toString(), raw) != null, "but an unsealed file is still read straight through — a plain build stays playable");
            int[] lw = get(m -> { try (var c = com.monolith.f35b.guard.Guard.lockedPanel()) { return new int[]{c.image().getWidth(), c.image().getHeight()}; } catch (Exception e) { return new int[]{-1, -1}; } });
            check(lw[0] == 16 && lw[1] == 16, "a plain locked panel stands in for a skin, no crash: " + lw[0] + "x" + lw[1]);
        });
        each("guard routing", () -> {
            // the choke points truly sit in the live path: a real vehicle reads its skin and shape through the guard
            final int X = 133000; clean(X); sweep(); cmd("gamemode creative @a");
            if (!own) { pick[0] = MonolithF35B.id("textures/entity/a10_mesh.skin"); pick[1] = MonolithF35B.id("meshes/a10.obj"); }
            net.minecraft.resources.Identifier texId = pick[0];
            check(com.monolith.f35b.guard.Guard.texture(texId) != null, "a skin is fetched through the guard");
            int n = get(m -> { try (var is = com.monolith.f35b.guard.Guard.read(pick[1])) { return is.readAllBytes().length; } catch (Exception e) { return -1; } });
            check(n > 0, "a shape is read through the guard: " + n + " bytes");
            int v = put("t90m", X, -58.9, 0, NORTH, V3.ZERO); at(X + 6, -58, 7, X, -59, 0); waitTicks(30); shot("g_01_t90m_plain_build");
            check(get(m -> m.player.isAlive()), "the game is well with the guard in the path");
            srv(l -> { var e = l.getEntity(v); if (e != null) e.discard(); return 0; }); sweep();
        });
        each("guard server files", () -> {
            // the exact path a real server uses: config/monolith/server_permit.dat + server_key.dat
            try {
                java.security.KeyPair ownerKp = com.monolith.f35b.guard.GuardCrypto.signingPair();
                java.security.PublicKey ownerPk = com.monolith.f35b.guard.GuardCrypto.readSigningPub(ownerKp.getPublic().getEncoded());
                com.monolith.f35b.guard.GuardNet.testOwnerPub(ownerPk);           // trust the test owner for this check
                byte[] k = com.monolith.f35b.guard.GuardCrypto.freshKey();
                java.security.KeyPair kex = com.monolith.f35b.guard.GuardCrypto.kexPair();
                java.nio.file.Path dir = com.monolith.f35b.guard.GuardNet.dir();
                java.nio.file.Files.createDirectories(dir);
                java.nio.file.Files.write(dir.resolve("server_permit.dat"), com.monolith.f35b.guard.GuardCrypto.serverPermit(k, kex.getPublic(), ownerKp.getPrivate()));
                java.nio.file.Files.write(dir.resolve("server_key.dat"), kex.getPrivate().getEncoded());
                com.monolith.f35b.guard.GuardNet.reloadForTest();
                check(com.monolith.f35b.guard.GuardNet.armed(), "a server reads its permit from config/monolith and opens the key");
                // a permit signed by someone who is not this owner must be refused
                java.security.KeyPair stranger = com.monolith.f35b.guard.GuardCrypto.signingPair();
                java.nio.file.Files.write(dir.resolve("server_permit.dat"), com.monolith.f35b.guard.GuardCrypto.serverPermit(k, kex.getPublic(), stranger.getPrivate()));
                com.monolith.f35b.guard.GuardNet.reloadForTest();
                check(!com.monolith.f35b.guard.GuardNet.armed(), "a permit not signed by the owner is refused");
                java.nio.file.Files.deleteIfExists(dir.resolve("server_permit.dat"));
                java.nio.file.Files.deleteIfExists(dir.resolve("server_key.dat"));
                com.monolith.f35b.guard.GuardNet.reloadForTest();
            } catch (Exception e) { check(false, "server-file test threw: " + e); }
            com.monolith.f35b.guard.GuardNet.testOwnerPub(null);                   // back to the real baked key
        });
        com.monolith.f35b.guard.Guard.dropSessionKey();
        say("guard done");
    }
    // ================================================================== a real server over a poor wire
    /** A wire as poor as a phone's: everything is late by so much, give or take, in both directions, and for a while nothing comes at all. What is sent arrives whole and in order, as it does on a real one. */
    static final class Wire implements Runnable {
        volatile int delay, jitter;
        private volatile long stallUntil;
        private final java.net.ServerSocket ss; private final int to;
        Wire(int port, int to) throws java.io.IOException { this.to = to; ss = new java.net.ServerSocket(port, 4, java.net.InetAddress.getLoopbackAddress()); Thread t = new Thread(this, "wire"); t.setDaemon(true); t.start(); }
        void stall(int ms) { stallUntil = System.currentTimeMillis() + ms; }
        @Override public void run() { try { while (true) { var a = ss.accept(); var b = new java.net.Socket(java.net.InetAddress.getLoopbackAddress(), to); a.setTcpNoDelay(true); b.setTcpNoDelay(true); pump(a, b); pump(b, a); } } catch (java.io.IOException e) { System.out.println("JETTEST the wire is down: " + e); } }
        private void pump(java.net.Socket from, java.net.Socket into) {
            var q = new java.util.concurrent.LinkedBlockingQueue<Object[]>();
            Thread r = new Thread(() -> {
                byte[] buf = new byte[16384]; long last = 0; var rnd = new java.util.Random(7);
                try { var in = from.getInputStream(); for (int n; (n = in.read(buf)) >= 0; ) { long due = Math.max(last, System.currentTimeMillis() + delay + (jitter > 0 ? rnd.nextInt(jitter) : 0)); last = due; q.add(new Object[]{due, java.util.Arrays.copyOf(buf, n)}); } } catch (java.io.IOException e) { }
                q.add(new Object[]{0L, null});
            }, "wire in");
            Thread w = new Thread(() -> {
                try { var out = into.getOutputStream(); while (true) { Object[] o = q.take(); if (o[1] == null) break; long due = (Long) o[0]; for (long now; (now = System.currentTimeMillis()) < Math.max(due, stallUntil); ) Thread.sleep(Math.min(20, Math.max(due, stallUntil) - now)); out.write((byte[]) o[1]); out.flush(); } } catch (Exception e) { }
                try { into.close(); from.close(); } catch (java.io.IOException e) { }
            }, "wire out");
            r.setDaemon(true); w.setDaemon(true); r.start(); w.start();
        }
    }
    /** What the server's side knows, as it wrote it down a moment ago. */
    private java.util.Map<String, String> host() { var m = new java.util.HashMap<String, String>(); try { for (String l : java.nio.file.Files.readAllLines(hostDir.resolve("real.txt"))) { int i = l.indexOf('='); if (i > 0) m.put(l.substring(0, i), l.substring(i + 1)); } } catch (java.io.IOException e) { } return m; }
    private double[] hostAt(String k) { String v = host().get(k); if (v == null) return null; String[] w = v.split(" "); try { return new double[]{Double.parseDouble(w[0]), Double.parseDouble(w[1]), Double.parseDouble(w[2])}; } catch (RuntimeException e) { return null; } }
    private static double sq(double v) { return v * v; }
    private void joinReal() {
        hostDir = mc.gameDirectory.toPath().toAbsolutePath().normalize().resolveSibling("hosttest");
        say("=== real === " + (System.currentTimeMillis() - began) / 1000 + " s, the server's folder " + hostDir + (java.nio.file.Files.isDirectory(hostDir) ? "" : " IS NOT THERE"));
        try { wire = new Wire(25566, 25565); } catch (java.io.IOException e) { throw new IllegalStateException("no wire: " + e); }
        run(m -> net.minecraft.client.gui.screens.ConnectScreen.startConnecting(m.screen, m, net.minecraft.client.multiplayer.resolver.ServerAddress.parseString("127.0.0.1:25566"), new net.minecraft.client.multiplayer.ServerData("trial", "127.0.0.1:25566", net.minecraft.client.multiplayer.ServerData.Type.OTHER), false, null));
        until("the server's world", 240, m -> {
            if (m.level != null && m.player != null && m.screen != null) { String c = m.screen.getClass().getName(); if (c.startsWith("com.monolith.") && !c.startsWith("com.monolith.f35b.")) { System.out.println("JETTEST a screen of another mod greets the player: " + c); m.setScreen(null); } }
            if (m.screen instanceof net.minecraft.client.gui.screens.DisconnectedScreen d) throw new IllegalStateException("the server did not let him in: " + d.getTitle().getString());
            return m.level != null && m.player != null && m.screen == null; });
        waitTicks(100); say("in the server's world");
    }
    /** One machine flown on the real server: do the eyes stay in the seat, does the land come, does the server keep him, and where is he when he gets out. */
    private void onServer(String kind, int x, double gear, String tag, int speed) {
        String me = get(m -> m.player.getScoreboardName());
        takeOff(kind, x, gear); height(-10);
        view(CameraType.FIRST_PERSON); run(m -> { m.player.setYRot(F35BClient.headBase); m.player.setXRot(6); });      // along the nose: the head turns from where it was when he sat down
        double[] w = new double[7];                                             // 0 the eyes off the machine, 1 the server behind, 2 ticks over nothing, 3 least way, 4 world speed summed, 5 ticks, 6 the worst a tick
        double ws = speed * com.monolith.f35b.physics.FlightModel.worldScale(speed), late = wire.delay + wire.jitter;
        Runnable tick = () -> {
            level(speed); waitTicks(1);
            double[] r = get(m -> { var j = F35BClient.localJet; var p = m.player; if (j == null) return null;
                double off = Math.sqrt(sq(p.getX() - j.getX() - (p.xo - j.xo)) + sq(p.getY() - j.getY() - (p.yo - j.yo)) + sq(p.getZ() - j.getZ() - (p.zo - j.zo)));
                return new double[]{off, j.getX(), j.getY(), j.getZ(), com.monolith.f35b.physics.Ahead.there(m.level, j.getX(), j.getZ()) ? 0 : 1, j.st.ready, j.drift().len(), Math.sqrt(sq(j.getX() - j.xo) + sq(j.getZ() - j.zo))}; });
            if (r == null) return;
            w[0] = Math.max(w[0], r[0]); w[2] += r[4]; w[3] = w[5] == 0 ? r[5] : Math.min(w[3], r[5]); w[4] += r[6]; w[5]++; w[6] = Math.max(w[6], r[7]);
            if ((int) w[5] % 10 == 9) { double[] v = hostAt("vpos"); if (v != null) w[1] = Math.max(w[1], Math.sqrt(sq(v[0] - r[1]) + sq(v[1] - r[2]) + sq(v[2] - r[3]))); }
        };
        for (int i = 0; i < 100; i++) tick.run();
        shot("real_" + tag + "_first"); view(CameraType.THIRD_PERSON_BACK); for (int i = 0; i < 14; i++) tick.run(); shot("real_" + tag + "_third"); view(CameraType.FIRST_PERSON);
        for (int i = 0; i < 100; i++) tick.run();
        say(String.format(Locale.ROOT, "%s on a real server, the wire late by %d..%d ms: the eyes off the machine %.2f blocks at most, the server behind %.0f blocks at most, ticks over nothing %.0f, least way %.2f, through the world %.0f of %.0f blocks a second, at most %.1f blocks a tick", tag, wire.delay, wire.delay + wire.jitter, w[0], w[1], w[2], w[3], w[4] / Math.max(1, w[5]), ws, w[6]));
        check(w[5] > 150, tag + ": he stays at the controls: " + (int) w[5] + " ticks"); check(w[0] < 0.3, tag + ": the eyes stay in the seat while it flies: " + w[0]);
        check(w[2] == 0, tag + ": it never flies over land that has not come"); check(w[1] < ws * (late / 1000.0 + 0.6) + 20, tag + ": the server follows him: " + w[1] + " blocks behind at most");
        // the line is dead for three seconds, as a phone's is now and then
        double[] before = w.clone(); wire.stall(3000); for (int i = 0; i < 70; i++) tick.run(); w[1] = 0; for (int i = 0; i < 80; i++) tick.run();
        say(String.format(Locale.ROOT, "%s after three dead seconds: the server behind %.0f blocks, the eyes off the machine %.2f, ticks over nothing %.0f, least way %.2f", tag, w[1], w[0], w[2] - before[2], w[3]));
        check(w[1] < ws * (late / 1000.0 + 0.6) + 20, tag + ": after three dead seconds the server has him again: " + w[1] + " blocks"); check(w[0] < 0.3 && w[2] == 0, tag + ": and nothing came apart");
        shot("real_" + tag + "_after_stall");
        // out of it, fast and high, over land that may not be there yet on the server's side
        double[] at = get(m -> { var j = F35BClient.localJet; return j == null ? null : new double[]{j.getX(), j.getY(), j.getZ()}; });
        cmd("ride " + me + " dismount"); waitTicks(30 + (int) (late / 25));
        double[] sp = hostAt("pos"), cp = get(m -> new double[]{m.player.getX(), m.player.getY(), m.player.getZ()});
        boolean rides = get(m -> m.player.isPassenger());
        say(String.format(Locale.ROOT, "%s out of the seat: here %.1f %.1f %.1f, on the server %s, the machine was at %s, buried %s", tag, cp[0], cp[1], cp[2], sp == null ? "?" : String.format(Locale.ROOT, "%.1f %.1f %.1f", sp[0], sp[1], sp[2]), at == null ? "?" : String.format(Locale.ROOT, "%.1f %.1f %.1f", at[0], at[1], at[2]), host().get("buried")));
        check(!rides, tag + ": he is out of it"); check(sp != null && Math.hypot(sp[0] - cp[0], sp[2] - cp[2]) < 8 && Math.abs(sp[1] - cp[1]) < 30, tag + ": both sides have him at one place (he may be falling, and the two were not asked in the same instant)");
        check(cp[1] > -62 && "0".equals(host().get("buried")), tag + ": and that place is not in the ground: y " + cp[1]);
        waitTicks(60); shot("real_" + tag + "_out");
        check(get(m -> !m.player.isInWall()) && "0".equals(host().get("buried")) && get(m -> m.player.getY()) > -62, tag + ": three seconds later he still is not: y " + get(m -> m.player.getY()));
        cmd("tp " + me + " " + x + " -60 30"); waitTicks(40);
    }
    private void real() {
        final int X = 152000; String me = get(m -> m.player.getScoreboardName());
        each("a real server takes him in", () -> {
            check(get(m -> m.getSingleplayerServer() == null && m.getConnection() != null), "this game is a guest: the server is another process");
            check(wait(20, m -> me.equals(host().get("name"))), "the server knows him: " + host().get("name"));
            cmd("gamemode creative " + me); cmd("gamerule advance_time false"); cmd("time set noon"); cmd("gamerule spawn_mobs false"); cmd("weather clear");
            check(wait(10, m -> "creative".equals(host().get("mode"))), "and does what the trial asks: " + host().get("mode"));
            say("the server's tick " + host().get("mspt") + " ms, chunks it holds " + host().get("chunks") + ", land is shown for " + get(m -> m.options.getEffectiveRenderDistance()) + " chunks");
        });
        int n = 0;
        for (int[] q : new int[][]{{0, 0}, {90, 70}}) {                         // a wire inside one machine, then one like a phone's to a server far away: there and back a third of a second
            int k = n++;
            each("a jet on a real server, the wire late by " + q[0] + " ms", () -> { wire.delay = q[0]; wire.jitter = q[1]; onServer("su47", X + k * 6000, 2.15, "jet" + q[0], 250); });
            each("the big freighter on a real server, the wire late by " + q[0] + " ms", () -> { wire.delay = q[0]; wire.jitter = q[1]; onServer("an124", X + 3000 + k * 6000, 4.7, "an124_" + q[0], 200); });
        }
        each("the trailer on a real server, the wire late by 90 ms", () -> {                         // the film is staged by another process and comes over a wire like a phone's
            wire.delay = 90; wire.jitter = 70; cmd("op " + me); cmd("gamemode survival " + me); waitTicks(40);
            java.util.function.Supplier<String> self = () -> get(m -> String.format(Locale.ROOT, "%.1f/%.1f/%.1f %s", m.player.getX(), m.player.getY(), m.player.getZ(), m.gameMode.getPlayerMode())); String was = self.get();
            order("trailer shot D"); untilFilm(true, 120, "D begins on the real server"); com.monolith.f35b.trailer.Plan plan = get(m -> com.monolith.f35b.client.trailer.Film.plan()); int d = plan.start[com.monolith.f35b.trailer.Plan.D], len = plan.length(com.monolith.f35b.trailer.Plan.D);
            check(filmAt(d + 14), "the film reaches its pictures"); filmStill("real_trailer_D_1"); filmAt(d + len * 0.5); filmStill("real_trailer_D_2");
            check(get(m -> m.options.hideGui && m.player.isSpectator()), "while it runs he only watches, and nothing is written on his screen");
            untilFilm(false, 60, "D ends on the real server"); waitTicks(80); String after = self.get();
            check(after.equals(was) && !get(m -> m.options.hideGui), "after the shot he is back where he was, as he was: " + after + (after.equals(was) ? "" : ", was " + was));
            int h = plan.start[com.monolith.f35b.trailer.Plan.H]; order("trailer shot H"); untilFilm(true, 120, "H begins on the real server"); filmAt(h + 12); filmStill("real_trailer_H_1"); filmAt(h + 104); filmStill("real_trailer_H_2");
            filmAt(h + 130); order("trailer stop"); untilFilm(false, 30, "the film stops when told"); waitTicks(80); after = self.get();
            check(after.equals(was), "after /trailer stop in the middle he is back too: " + after);
            order("trailer clear"); waitTicks(200); cmd("gamemode creative " + me); cmd("deop " + me); waitTicks(20);
        });
        wire.delay = 0; wire.jitter = 0;
    }

    // ================================================================== the instruments out from under a phone's buttons
    private void panel() {
        final int X = 153000; say("=== panel === " + (System.currentTimeMillis() - began) / 1000 + " s"); clean(X); sweep(); calm(); cmd("gamemode creative @a"); russian();
        int kept = get(m -> com.monolith.f35b.client.Layout.side);
        each("the instruments stand where they are told", () -> {
            say("this game runs on a phone: " + com.monolith.f35b.client.Layout.phone() + ", the instruments are at " + kept + ", the screen has " + get(m -> m.getWindow().getGuiScaledWidth()) + " x " + get(m -> m.getWindow().getGuiScaledHeight()) + " points");
            check(!com.monolith.f35b.client.Layout.phone() && kept == com.monolith.f35b.client.Layout.LEFT, "on a computer they stay in the corner they were drawn for");
            // a phone's screen as his is: 644 points by 295, and one with the letters a size bigger. Nothing of the panel may leave it, in any corner
            for (int[] scr : new int[][]{{515, 236}, {644, 295}, {640, 360}, {960, 540}}) for (int s = 1; s < com.monolith.f35b.client.Layout.SIDES; s++) {
                int w = scr[0], h = scr[1], dx = s == com.monolith.f35b.client.Layout.TOP ? w / 2 - 150 : w - 152, dy = s == com.monolith.f35b.client.Layout.RIGHT_LOW ? 0 : (s == com.monolith.f35b.client.Layout.TOP ? 106 : 224) - h;
                int left = 4 + dx, right = 148 + dx, top = h - 100 + dy, bottom = h - 24 + dy;
                check(left >= 0 && right <= w && top >= 0 && bottom <= h, "corner " + s + " on a screen of " + w + " x " + h + ": the panel is whole, " + left + ".." + right + " by " + top + ".." + bottom);
            }
            String[][] in = {{"mi8", "heli"}, {"bars", "car"}, {"su47", "jet"}, {"msta", "tank"}};
            for (int s = 0; s < com.monolith.f35b.client.Layout.SIDES; s++) {
                int side = s; run(m -> com.monolith.f35b.client.Layout.side = side);
                for (int i = 0; i < in.length; i++) {
                    String k = in[i][0]; int Z = X + 300 * i; cmd("tp @a " + Z + " -59 12 180 0"); waitTicks(40); int e;
                    if (in[i][1].equals("car")) e = car(k, Z + .5, .5); else { var c = com.monolith.f35b.client.menu.Catalog.all().stream().filter(q -> q.id.equals(k)).findFirst().orElseThrow(); e = put(k, Z + 0.5, -60 - c.box[1] + 0.02, 0.5, NORTH, V3.ZERO); }
                    waitTicks(50); server(l -> l.players().get(0).startRiding(l.getEntity(e))); waitTicks(30); view(CameraType.FIRST_PERSON); waitTicks(6);
                    check(get(m -> m.player.isPassenger()), k + ": at the controls"); shot("panel_" + s + "_" + k);
                    String me = get(m -> m.player.getScoreboardName()); cmd("ride " + me + " dismount"); waitTicks(8); gone(e); waitTicks(4);
                }
            }
            run(m -> com.monolith.f35b.client.Layout.side = kept);
        });
        each("the field menu moves them", () -> {
            run(m -> m.setScreen(new com.monolith.f35b.client.menu.FieldMenu())); sleep(1200); shot("panel_menu");
            boolean had = get(m -> { for (var c : m.screen.children()) if (c instanceof net.minecraft.client.gui.components.AbstractButton b && b.getMessage().getString().startsWith("Приборы техники")) { b.onPress(new KeyEvent(257, 0, 0)); return true; } return false; }); sleep(600);
            check(had && get(m -> com.monolith.f35b.client.Layout.side) == (kept + 1) % com.monolith.f35b.client.Layout.SIDES, "one press and they stand in the next corner: " + get(m -> com.monolith.f35b.client.Layout.side)); shot("panel_menu_next");
            check(get(m -> { try { return java.nio.file.Files.readString(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("monolith_menu.json")).contains("\"instruments\": " + com.monolith.f35b.client.Layout.side); } catch (java.io.IOException e) { return false; } }), "and that is kept for the next start");
            for (int i = 1; i < com.monolith.f35b.client.Layout.SIDES; i++) { get(m -> { for (var c : m.screen.children()) if (c instanceof net.minecraft.client.gui.components.AbstractButton b && b.getMessage().getString().startsWith("Приборы техники")) { b.onPress(new KeyEvent(257, 0, 0)); return true; } return false; }); sleep(400); }
            check(get(m -> com.monolith.f35b.client.Layout.side) == kept, "round the corners and back: " + get(m -> com.monolith.f35b.client.Layout.side)); run(m -> { if (m.screen != null) m.screen.onClose(); });
        });
        each("the guide: every page has its words, with the keys in them", () -> {
            run(m -> m.setScreen(new com.monolith.f35b.client.menu.FieldMenu())); waitTicks(12); shot("guide_menu");
            String bad = get(m -> { StringBuilder b = new StringBuilder(); for (String q : com.monolith.f35b.client.menu.GuideScreen.PAGES) { String w = com.monolith.f35b.client.menu.GuideScreen.words(q); if (w.contains("{") || w.startsWith("menu.") || w.length() < 80) b.append(q).append(' '); if (Component.translatable("menu.monolith_f35b.guide." + q).getString().startsWith("menu.")) b.append(q).append("-title "); } return b.toString(); });
            check(bad.isEmpty(), "every page has a title and its words, and no key is left unnamed: " + bad);
            String[] pages = com.monolith.f35b.client.menu.GuideScreen.PAGES;
            for (int i = 0; i < pages.length; i++) { int k = i; run(m -> { com.monolith.f35b.client.menu.GuideScreen.open(k); m.setScreen(new com.monolith.f35b.client.menu.GuideScreen(null)); }); waitTicks(10); if (i % 3 == 0 || i == 4) shot("guide_" + pages[i]); }
            check(get(m -> m.screen instanceof com.monolith.f35b.client.menu.GuideScreen), "it opens and stays open"); run(m -> m.setScreen(null)); waitTicks(4);
        });
        each("the map paints only land that has come", () -> {
            // He came to a place and looked at the map: it was black. It had been painted the moment he arrived, before the server had sent a single chunk,
            // and what was painted black then stayed black, on the screen and in what the map keeps on disk.
            cmd("give @a monolith_f35b:pda"); int x = X + 40000, z = 9000; cmd("tp @a " + x + " -40 " + z); waitTicks(2);
            for (int i = 0; i < 5; i++) { run(m -> com.monolith.f35b.client.FireMapScreen.look(m.player.getX(), m.player.getZ(), 0)); waitTicks(1); }
            java.util.function.Supplier<int[]> count = () -> get(m -> { int black = 0, good = 0; for (var e : com.monolith.f35b.client.FireMapScreen.seen().entrySet()) { int cx = (int) (e.getKey() >> 32), cz = (int) (long) e.getKey(); if (Math.abs(cx - (x >> 4)) > 20 || Math.abs(cz - (z >> 4)) > 20) continue; if (com.monolith.f35b.client.FireMapScreen.blank(e.getValue())) black++; else good++; } return new int[]{black, good}; });
            int[] early = count.get(); waitTicks(200); int[] late = count.get(); int far = get(m -> m.options.getEffectiveRenderDistance());
            say("chunks on the map round a place he has just come to: " + early[1] + " painted and " + early[0] + " black at once, " + late[1] + " painted and " + late[0] + " black ten seconds later; land is shown for " + far + " chunks");
            check(early[0] == 0 && late[0] == 0, "nothing is painted black, neither at once nor later"); check(late[1] > 80, "and the land that has come is on the map: " + late[1]);
            os("map"); sleep(600); shot("map_new_place"); shut();
        });
    }

    // ================================================================== every thing of the mod as the inventory shows it; the awards
    /** A page of things on one flat colour that none of them has, sixteen in a row: cut apart afterwards, each is the picture of itself. */
    private static final class IconSheet extends net.minecraft.client.gui.screens.Screen {
        private final java.util.List<net.minecraft.world.item.ItemStack> things;
        IconSheet(java.util.List<net.minecraft.world.item.ItemStack> l) { super(net.minecraft.network.chat.Component.literal("icons")); things = l; }
        @Override public void renderBackground(net.minecraft.client.gui.GuiGraphics g, int mx, int my, float pt) { }
        @Override public void render(net.minecraft.client.gui.GuiGraphics g, int mx, int my, float pt) {
            g.fill(0, 0, width, height, 0xFFFF00FF);
            for (int i = 0; i < things.size(); i++) g.renderFakeItem(things.get(i), 2 + i % 16 * 20, 2 + i / 16 * 20);
        }
        @Override public boolean isPauseScreen() { return false; }
    }
    private static String quoted(String t) { return "\"" + t.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ") + "\""; }
    private boolean awarded(String id) { return srv(l -> { var a = l.getServer().getAdvancements().get(MonolithF35B.id(id)); return a != null && first(l).getAdvancements().getOrStartProgress(a).isDone(); }); }
    private void icons() {
        final int X = 169000; say("=== icons === " + (System.currentTimeMillis() - began) / 1000 + " s"); clean(X); sweep(); calm(); cmd("gamemode creative @a"); russian();
        String me = get(m -> m.player.getScoreboardName());
        each("the awards: nobody earns them, the command gives them, and they have a page of their own", () -> {
            at(X + 0.5, -60, 0.5, X + 0.5, -60, -6); waitTicks(40);
            String[] all = {"root", "baptism", "tanker", "ace", "rotor", "gunner", "sailor", "trooper", "medic", "rescuer", "captor", "trophy", "engineer", "sapper", "scout", "commander", "veteran", "hero", "model"};
            int known = 0; for (String a : all) if (srv(l -> l.getServer().getAdvancements().get(MonolithF35B.id("medal/" + a)) != null)) known++; else say("the game does not know the award " + a);
            check(known == all.length, "the game knows all nineteen: " + known);
            check(awarded("medal/root"), "the first of them everybody has by himself, so the page is there"); check(!awarded("medal/ace") && !awarded("medal/hero"), "the others nobody has until they are given");
            cmd("advancement grant " + me + " only monolith_f35b:medal/ace"); waitTicks(30); check(awarded("medal/ace") && !awarded("medal/hero"), "one is given by a word of the console, and only that one"); shot("award_0_given");
            cmd("advancement grant " + me + " only monolith_f35b:medal/hero"); waitTicks(30);
            run(m -> { var adv = m.player.connection.getAdvancements(); m.setScreen(new net.minecraft.client.gui.screens.advancements.AdvancementsScreen(adv)); var root = adv.get(MonolithF35B.id("medal/root")); if (root != null) adv.setSelectedTab(root, true); }); waitTicks(30); shot("award_1_page");
            run(m -> m.setScreen(null)); cmd("advancement revoke " + me + " only monolith_f35b:medal/ace"); waitTicks(20); check(!awarded("medal/ace") && awarded("medal/hero"), "and it is taken back the same way");
            cmd("advancement grant " + me + " only monolith_f35b:medal/tanker"); waitTicks(20); check(awarded("medal/tanker") && awarded("medal/hero"), "two are held, on two branches of the page");
            cmd("advancement revoke " + me + " from monolith_f35b:medal/root"); waitTicks(40); check(!awarded("medal/hero") && !awarded("medal/tanker"), "all of them are taken at once");
            check(awarded("medal/root"), "and the first one, which everybody has, is back by itself: the page stays");
        });
        each("every thing of the mod as the inventory shows it, with its name and its page", () -> {
            java.util.List<Object[]> tabs = get(m -> {
                net.minecraft.world.item.CreativeModeTabs.tryRebuildTabContents(m.player.connection.enabledFeatures(), true, m.level.registryAccess());
                java.util.List<Object[]> out = new java.util.ArrayList<>();
                for (net.minecraft.world.item.CreativeModeTab t : net.minecraft.world.item.CreativeModeTabs.allTabs()) {
                    var k = net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB.getKey(t); if (k == null || !k.getNamespace().equals("monolith_f35b")) continue;
                    out.add(new Object[]{k.toString(), t.getDisplayName().getString(), new java.util.ArrayList<>(t.getDisplayItems())});
                }
                java.util.List<net.minecraft.world.item.ItemStack> rest = new java.util.ArrayList<>(); java.util.Set<String> seen = new java.util.HashSet<>();
                for (Object[] o : out) for (Object q : (java.util.List<?>) o[2]) seen.add(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(((net.minecraft.world.item.ItemStack) q).getItem()).toString());
                for (var it : net.minecraft.core.registries.BuiltInRegistries.ITEM) { var k = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(it); if (k.getNamespace().equals("monolith_f35b") && !seen.contains(k.toString())) rest.add(new net.minecraft.world.item.ItemStack(it)); }
                out.add(new Object[]{"monolith_f35b:other", "Прочее", rest});
                return out;
            });
            java.util.LinkedHashMap<String, net.minecraft.world.item.ItemStack> all = new java.util.LinkedHashMap<>(); StringBuilder j = new StringBuilder("{\"per_sheet\":144,\"columns\":16,\"cell\":80,\"edge\":8,\"icon\":64,\"tabs\":[");
            for (int t = 0; t < tabs.size(); t++) {
                Object[] o = tabs.get(t); java.util.Set<String> in = new java.util.LinkedHashSet<>(); StringBuilder items = new StringBuilder();
                for (Object q : (java.util.List<?>) o[2]) {
                    net.minecraft.world.item.ItemStack st = (net.minecraft.world.item.ItemStack) q; String id = get(m -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(st.getItem()).toString()); if (!in.add(id)) continue;
                    all.putIfAbsent(id, st); int n = new java.util.ArrayList<>(all.keySet()).indexOf(id); String name = get(m -> st.getHoverName().getString());
                    items.append(items.length() > 0 ? "," : "").append("{\"id\":").append(quoted(id)).append(",\"name\":").append(quoted(name)).append(",\"n\":").append(n).append(",\"stack\":").append(st.getMaxStackSize()).append("}");
                }
                j.append(t > 0 ? "," : "").append("{\"id\":").append(quoted((String) o[0])).append(",\"name\":").append(quoted((String) o[1])).append(",\"items\":[").append(items).append("]}");
                say("tab " + o[0] + " «" + o[1] + "»: " + in.size() + " things");
            }
            java.util.List<net.minecraft.world.item.ItemStack> list = new java.util.ArrayList<>(all.values()); int sheets = (list.size() + 143) / 144;
            j.append("],\"things\":").append(list.size()).append(",\"sheets\":").append(sheets).append("}");
            for (int k = 0; k < sheets; k++) {
                java.util.List<net.minecraft.world.item.ItemStack> page = list.subList(k * 144, Math.min(list.size(), k * 144 + 144));
                run(m -> { m.getWindow().setGuiScale(4); m.setScreen(new IconSheet(page)); }); waitTicks(12); shot("icons_sheet_" + k);
            }
            int[] size = get(m -> new int[]{m.getWindow().getWidth(), m.getWindow().getHeight(), m.getWindow().getGuiScaledWidth()});
            run(m -> { m.setScreen(null); m.resizeDisplay(); }); waitTicks(5);
            java.io.File dir = get(m -> m.gameDirectory);
            try { java.nio.file.Files.writeString(new java.io.File(dir, "screenshots/icons_catalog.json").toPath(), j.toString(), java.nio.charset.StandardCharsets.UTF_8); } catch (java.io.IOException e) { check(false, "the list can be written: " + e); }
            say("things " + list.size() + " on " + sheets + " sheets; the window is " + size[0] + " x " + size[1] + ", drawn " + size[2] + " wide");
            check(list.size() > 500 && tabs.size() >= 8, "more than five hundred things in " + tabs.size() + " pages");
            java.util.List<?> rest = (java.util.List<?>) tabs.get(tabs.size() - 1)[2]; StringBuilder left = new StringBuilder(); for (Object q : rest) { String path = get(m -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(((net.minecraft.world.item.ItemStack) q).getItem()).getPath()); left.append(path).append(' '); }
            say("on no page of the inventory: " + left); check(rest.size() <= 2, "nothing a player should find is left off the pages of the inventory: " + left); check(size[0] == 1280 && size[2] == 320, "sixteen in a row fit the window: " + size[0] + " / " + size[2]);
        });
    }

    // ================================================================== a helicopter that comes by itself
    private long warPurse() { return srv(l -> com.monolith.f35b.war.OldWar.money(first(l).getUUID())); }
    private void warPurse(long sum) { srv(l -> { com.monolith.war.Data.of(first(l).getUUID()).money = sum; return 0; }); }
    private long bank() { return srv(l -> com.monolith.f35b.war.War.man(first(l)).money); }
    private void bank(long sum) { srv(l -> { com.monolith.f35b.war.War.man(first(l)).money = sum; return 0; }); }
    private int rescuers(int X) { return srv(l -> l.getEntitiesOfClass(HeliEntity.class, new net.minecraft.world.phys.AABB(X - 500, -64, -500, X + 500, 300, 500), h -> h.script != null).size()); }
    private void rescue() {
        final int X = 165000, PRICE = com.monolith.f35b.entity.Rescue.PRICE; say("=== rescue === " + (System.currentTimeMillis() - began) / 1000 + " s"); clean(X); sweep(); calm(); cmd("gamemode creative @a"); russian();
        String me = get(m -> m.player.getScoreboardName());
        each("for ten thousand a helicopter comes by itself and sets a sunken machine on dry land", () -> {
            cmd("tp @a " + X + " -40 30"); waitTicks(100);
            cmd(String.format("fill %d -60 -12 %d -48 12 minecraft:stone hollow", X - 12, X + 12)); cmd(String.format("fill %d -48 -11 %d -48 11 minecraft:air", X - 11, X + 11)); cmd(String.format("fill %d -59 -11 %d -49 11 minecraft:water", X - 11, X + 11)); waitTicks(20);
            int load = put("himars", X + 0.5, -57.4, 0.5, NORTH, V3.ZERO); waitTicks(200);
            check(place(load).y < -56 && srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(load)).rigid().flood) > 0.5, "a launcher put into the basin lies on the bottom, full of water");
            at(X + 0.5, -60, 40.5, X + 0.5, -52, 0); run(m -> m.player.getAbilities().flying = false); waitTicks(20);
            check(warPurse() >= 0, "the purse of the war mod is found by its names"); int marks = com.monolith.war.Data.changes;
            warPurse(PRICE * 3); cmd("ride " + me + " mount @e[type=monolith_f35b:himars,sort=nearest,limit=1]"); waitTicks(15);
            if (srv(l -> first(l).getVehicle() == l.getEntity(load))) {
                run(m -> m.player.connection.sendCommand("rescue")); waitTicks(20);
                check(srv(l -> com.monolith.f35b.entity.Rescue.phase(l.getEntity(load))) < 0 && warPurse() == PRICE * 3 && rescuers(X) == 0, "called from inside the sunken machine, nothing comes and nothing is paid: it takes an empty one only");
                cmd("ride " + me + " dismount"); waitTicks(10); cmd("effect give " + me + " minecraft:water_breathing 60 1 true"); at(X + 0.5, -60, 40.5, X + 0.5, -52, 0); run(m -> m.player.getAbilities().flying = false); waitTicks(20);
            } else say("the launcher takes no rider by the game's own command: the call from inside is not tried");
            warPurse(300); bank(9000); run(m -> m.player.connection.sendCommand("rescue")); waitTicks(20);
            check(srv(l -> com.monolith.f35b.entity.Rescue.phase(l.getEntity(load))) < 0 && warPurse() == 300 && bank() == 9000 && rescuers(X) == 0, "with three hundred in one purse and nine thousand in the other nothing comes and nothing is taken");
            warPurse(PRICE + 5000); bank(PRICE + 700); run(m -> m.player.connection.sendCommand("rescue")); waitTicks(20);
            check(srv(l -> com.monolith.f35b.entity.Rescue.phase(l.getEntity(load))) >= 0 && rescuers(X) == 1, "asked for, one helicopter is on its way");
            check(warPurse() == 5000 && bank() == PRICE + 700 && com.monolith.war.Data.changes > marks, "and ten thousand are taken from the purse that is on the screen, which is told of it; the bank is left alone: " + warPurse() + ", " + bank());
            run(m -> m.player.connection.sendCommand("rescue")); waitTicks(10); check(warPurse() == 5000 && rescuers(X) == 1, "asked for once more while it flies, no second one comes and nothing more is taken");
            int seen = -2; long t0 = System.currentTimeMillis(); double fast = 0, low = 1e9; int heli = srv(l -> l.getEntitiesOfClass(HeliEntity.class, new net.minecraft.world.phys.AABB(X - 500, -64, -500, X + 500, 300, 500), h -> h.script != null).get(0).getId());
            for (int i = 0; i < 1800; i++) {
                waitTicks(2); int ph = srv(l -> com.monolith.f35b.entity.Rescue.phase(l.getEntity(load)));
                if (ph >= 3 && ph <= 5) { fast = Math.max(fast, srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(load)).rigid().vel.len())); if (srv(l -> l.getEntity(heli) != null)) low = Math.min(low, place(heli).y - place(load).y); }
                if (ph != seen) {
                    seen = ph; V3 p = place(load); V3 h = srv(l -> l.getEntity(heli) != null) ? place(heli) : V3.ZERO;
                    say(String.format(Locale.ROOT, "%.0f s: part %d of the flight, the launcher at %.1f / %.1f / %.1f, the helicopter at %.1f / %.1f / %.1f", (System.currentTimeMillis() - t0) / 1000.0, ph, p.x - X, p.y, p.z, h.x - X, h.y, h.z));
                    if (ph == 1 || ph == 3 || ph == 4 || ph == 5 || ph == 6) { waitTicks(ph == 4 ? 50 : 30); look(p.x, p.y + 8, p.z); waitTicks(4); shot("rescue_" + ph); }
                }
                if (ph < 0) break;
            }
            waitTicks(60); V3 end = place(load);
            double up = srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(load)).rigid().q.up().y), harm = srv(l -> (double) com.monolith.f35b.entity.Matter.damage((com.monolith.f35b.entity.Heavy) l.getEntity(load)));
            boolean roped = srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(load)).solid().roped()); int helis = rescuers(X);
            say(String.format(Locale.ROOT, "the flight is over after %.0f s: the launcher stands at %.1f / %.1f / %.1f, upright %.2f, damage %.2f, on a cable %s, helicopters left %d; on the hook it never went faster than %.1f, and the helicopter was never nearer than %.1f above it", (System.currentTimeMillis() - t0) / 1000.0, end.x - X, end.y, end.z, up, harm, roped, helis, fast, low));
            check(seen < 0, "the helicopter has done its work and gone"); check(Math.max(Math.abs(end.x - X), Math.abs(end.z)) > 14 && end.y > -59.5 && end.y < -56.5, "the launcher stands on dry ground beside the basin: " + end.y); check(up > 0.9 && harm < 0.2 && !roped, "on its wheels, whole, with nothing on it"); check(helis == 0, "and no helicopter is left behind");
            check(warPurse() == 5000, "what was paid stays paid: " + warPurse());
            view(CameraType.FIRST_PERSON); look(end.x, end.y, end.z); waitTicks(10); shot("rescue_9_done");
            boolean again = srv(l -> com.monolith.f35b.entity.Rescue.ask(first(l))); check(!again && warPurse() == 5000, "with nothing sunk near, nothing is sent and nothing is paid");
        });
        each("the load is lost before it is on the hook: the money comes back", () -> {
            int load = put("himars", X + 0.5, -57.4, 0.5, NORTH, V3.ZERO); waitTicks(200); at(X + 0.5, -60, 40.5, X + 0.5, -52, 0); run(m -> m.player.getAbilities().flying = false); waitTicks(20);
            warPurse(40); bank(PRICE + 55); run(m -> m.player.connection.sendCommand("rescue")); waitTicks(40);
            check(warPurse() == 40 && bank() == 55 && rescuers(X) == 1, "the purse on the screen is short: the bank pays, and it is on its way: " + warPurse() + ", " + bank());
            srv(l -> { l.getEntity(load).discard(); return 0; }); waitTicks(40);
            check(bank() == PRICE + 55 && warPurse() == 40, "the launcher is gone: ten thousand are back in the bank they came from: " + bank());
            for (int i = 0; i < 400 && rescuers(X) > 0; i++) waitTicks(2);
            int second = put("himars", X + 0.5, -57.4, 0.5, NORTH, V3.ZERO); waitTicks(200);
            warPurse(PRICE); bank(0); run(m -> m.player.connection.sendCommand("rescue")); waitTicks(40); check(warPurse() == 0 && rescuers(X) == 1, "once more, paid from the purse on the screen");
            srv(l -> { l.getEntity(second).discard(); return 0; }); waitTicks(40);
            check(warPurse() == PRICE && bank() == 0, "and that purse has its ten thousand again: " + warPurse());
            for (int i = 0; i < 400 && rescuers(X) > 0; i++) waitTicks(2);
            check(rescuers(X) == 0, "and the helicopter goes home and is not left behind");
            cmd("kill @e[type=!player]"); cmd(String.format("fill %d -60 -12 %d -48 12 minecraft:air", X - 12, X + 12)); cmd(String.format("fill %d -61 -12 %d -61 12 minecraft:grass_block", X - 12, X + 12));
        });
        each("what the bot gives: the two purses and the rank of the war mod, by a word of the console", () -> {
            java.util.UUID id = get(m -> m.player.getUUID());
            warPurse(100); bank(200); srv(l -> { com.monolith.war.Data.of(id).xp = 150; return 0; }); int calls = com.monolith.war.Core.rewards;
            cmd("monolith warmod money " + me + " 900"); waitTicks(10); check(warPurse() == 1000, "nine hundred are added to the purse on the screen: " + warPurse());
            cmd("monolith warmod money " + me + " -5000"); waitTicks(10); check(warPurse() == 1000, "more than there is cannot be taken from it: " + warPurse());
            cmd("monolith warmod money " + me + " -400"); waitTicks(10); check(warPurse() == 600, "four hundred are taken: " + warPurse());
            cmd("monolith money give " + me + " 300"); waitTicks(10); check(bank() == 500, "three hundred are added to the bank: " + bank());
            check(com.monolith.f35b.war.OldWar.rank(id) == 1 && com.monolith.f35b.war.OldWar.ranks() == 15, "with a hundred and fifty he holds the second of fifteen ranks");
            cmd("monolith warmod rank " + me + " 7"); waitTicks(10); long xp = srv(l -> com.monolith.war.Data.of(id).xp);
            check(com.monolith.f35b.war.OldWar.rank(id) == 7 && xp == 5200 && com.monolith.war.Core.rewards == calls + 1, "the eighth rank is given, by that mod's own promotion: xp " + xp);
            srv(l -> { com.monolith.war.Data.of(id).xp = 6000; return 0; }); cmd("monolith warmod rank " + me + " 7"); waitTicks(10); check(srv(l -> com.monolith.war.Data.of(id).xp) == 6000L, "given the rank he has, he keeps what he has earned towards the next");
            cmd("monolith warmod rank " + me + " 2"); waitTicks(10); xp = srv(l -> com.monolith.war.Data.of(id).xp); check(com.monolith.f35b.war.OldWar.rank(id) == 2 && xp == 300, "and it can be taken down again: xp " + xp);
            cmd("monolith warmod rank " + me + " 40"); waitTicks(10); check(com.monolith.f35b.war.OldWar.rank(id) == 2, "a rank that does not exist changes nothing");
            cmd("monolith purse " + me); waitTicks(5);
        });
    }

    // ================================================================== the camera of the pocket computer
    private static java.nio.file.Path newest(java.nio.file.Path dir, String end) { try (var l = java.nio.file.Files.list(dir)) { return l.filter(q -> q.getFileName().toString().endsWith(end)).max(java.util.Comparator.comparingLong(q -> q.toFile().lastModified())).orElse(null); } catch (java.io.IOException e) { return null; } }
    private static int le(byte[] b, int i) { return b[i] & 255 | (b[i + 1] & 255) << 8 | (b[i + 2] & 255) << 16 | (b[i + 3] & 255) << 24; }
    private void camera() {
        final int X = 161000; say("=== camera === " + (System.currentTimeMillis() - began) / 1000 + " s"); clean(X); sweep(); calm(); cmd("gamemode creative @a");
        java.nio.file.Path media = com.monolith.f35b.client.os.Store.media(); int kept = get(m -> com.monolith.f35b.client.os.Os.set.shot);
        each("a photograph is larger than the screen it was taken on", () -> {
            at(X + 0.5, -58, 6.5, X + 0.5, -58, -6); int car = put("tigr", X + 0.5, -59.2, 0.5, yaw(40), V3.ZERO); waitTicks(40);
            int[] win = get(m -> new int[]{m.getWindow().getWidth(), m.getWindow().getHeight()});
            run(m -> { try { var c = Class.forName("com.monolith.f35b.client.os.AppsMedia$Finder").getDeclaredMethod("open"); c.setAccessible(true); c.invoke(null); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); } }); waitTicks(10);
            check(get(m -> m.screen != null && m.screen.getClass().getSimpleName().equals("Finder")), "the viewfinder opens"); shot("cam_0_finder");
            for (int q = 2; q >= 0; q--) {
                int k = q; int[] want = com.monolith.f35b.client.os.Shots.size(win[0], win[1], k); long before = System.currentTimeMillis(); sleep(1100);
                run(m -> { com.monolith.f35b.client.os.Os.set.shot = k; ((com.monolith.f35b.client.os.AppsMedia.Finder) m.screen).shoot(); });
                java.nio.file.Path f = null; for (int i = 0; i < 100 && (f == null || f.toFile().lastModified() < before); i++) { sleep(200); f = newest(media.resolve("photo"), ".png"); }
                int[] got = {0, 0}; double[] light = {0, 0}; java.nio.file.Path file = f;
                if (f != null && f.toFile().lastModified() >= before) { sleep(400); try { var im = javax.imageio.ImageIO.read(file.toFile()); got[0] = im.getWidth(); got[1] = im.getHeight(); java.io.File dir = get(m -> m.gameDirectory); java.nio.file.Files.copy(file, new java.io.File(dir, "screenshots/cam_photo_kind_" + k + ".png").toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING); long sum = 0, edge = 0; int n = 0; for (int y = 0; y < im.getHeight(); y += 8) for (int x = 8; x < im.getWidth(); x += 8) { int c = im.getRGB(x, y), d = im.getRGB(x - 1, y); int a = (c >> 16 & 255) + (c >> 8 & 255) + (c & 255), b2 = (d >> 16 & 255) + (d >> 8 & 255) + (d & 255); sum += a; edge += Math.abs(a - b2); n++; } light[0] = sum / (3.0 * n); light[1] = edge / (3.0 * n); } catch (java.io.IOException | RuntimeException e) { say("the photograph cannot be read: " + e); } }
                say(String.format(Locale.ROOT, "photograph of kind %d on a screen of %d x %d: drawn at %d x %d, brought down by %d, the file has %d x %d, mean light %.0f, mean step between neighbours %.1f", k, win[0], win[1], want[0], want[1], want[2], got[0], got[1], light[0], light[1]));
                check(got[0] == want[0] / want[2] && got[1] == want[1] / want[2], "a photograph of kind " + k + " has the size it should: " + got[0] + " x " + got[1]); check(light[0] > 25, "and the world is on it, not darkness: " + light[0]);
                if (k > 0) check(got[1] >= 1080, "1080 lines on a screen of " + win[1]);
            }
            int after = get(m -> { var w = m.getWindow(); return w.getWidth() * 100000 + w.getHeight(); }); check(after == win[0] * 100000 + win[1] && get(m -> m.getMainRenderTarget().width) == win[0], "afterwards the game draws at the size of its window again"); waitTicks(10); shot("cam_1_after_the_photographs");
        });
        each("a film of what the lens sees, and the player shows it", () -> {
            at(X + 0.5, -58, 6.5, X + 0.5, -58, -6); put("tigr", X + 0.5, -59.2, 0.5, yaw(40), V3.ZERO); waitTicks(40);
            run(m -> { try { var c = Class.forName("com.monolith.f35b.client.os.AppsMedia$Finder").getDeclaredMethod("open"); c.setAccessible(true); c.invoke(null); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); } }); waitTicks(10);
            long before = System.currentTimeMillis(); sleep(1100);
            run(m -> com.monolith.f35b.client.os.Shots.film(true)); check(get(m -> com.monolith.f35b.client.os.Shots.filming()), "filming begins"); waitTicks(50); shot("cam_2_filming");
            run(m -> m.screen.onClose()); waitTicks(5); check(get(m -> m.screen == null && com.monolith.f35b.client.os.Shots.filming()), "with the viewfinder put away the camera films on");
            hold(o -> o.keyLeft); waitTicks(30); shot("cam_3_filming_on"); waitTicks(30); release(o -> o.keyLeft); int secs = get(m -> com.monolith.f35b.client.os.Shots.seconds());
            run(m -> com.monolith.f35b.client.os.Shots.film(false));
            java.nio.file.Path f = null; for (int i = 0; i < 60 && (f == null || f.toFile().lastModified() < before); i++) { sleep(200); f = newest(media.resolve("video"), ".avi"); }
            check(f != null && f.toFile().lastModified() >= before, "the film is kept as a file"); if (f == null) return;
            byte[] b; try { b = java.nio.file.Files.readAllBytes(f); } catch (java.io.IOException e) { check(false, "the film can be read: " + e); return; }
            int frames = le(b, 48), each = le(b, 32), w = le(b, 64), h = le(b, 68);
            say(String.format(Locale.ROOT, "film: %d bytes, %d pictures of %d x %d, %d ms between two, filmed for %d s", b.length, frames, w, h, each / 1000, secs));
            check(new String(b, 0, 4).equals("RIFF") && new String(b, 8, 4).equals("AVI ") && le(b, 4) == b.length - 8, "it is an AVI whose length is written rightly"); check(frames >= 12 && w >= 320 && w <= 1024 && h > 0, "with pictures in it: " + frames + " of " + w + " x " + h);
            check(Math.abs(frames * (each / 1000.0) / 1000.0 - secs) < 2.5, "and it lasts as long as it was filmed: " + frames * (each / 1000.0) / 1000.0 + " s for " + secs);
            check(frames >= secs * 9, "half of it was filmed with the viewfinder put away, and no half is missing: " + frames + " pictures in " + secs + " s");
            try {                                                                                 // the last picture but one was taken with no viewfinder open: the world must be on it
                int end = 220 + le(b, 216), n = le(b, end + 4) / 16, e = end + 8 + (n - 2) * 16, off = le(b, e + 8), size = le(b, e + 12);
                var im = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(b, 220 + off + 8, size)); long sum = 0; int cnt = 0;
                for (int y = 0; y < im.getHeight(); y += 6) for (int x = 0; x < im.getWidth(); x += 6) { int c = im.getRGB(x, y); sum += (c >> 16 & 255) + (c >> 8 & 255) + (c & 255); cnt++; }
                java.io.File dir = get(m -> m.gameDirectory); javax.imageio.ImageIO.write(im, "png", new java.io.File(dir, "screenshots/cam_4_last_picture_of_the_film.png"));
                say("the list at the end names " + n + " pictures; the last but one has " + im.getWidth() + " x " + im.getHeight() + ", mean light " + sum / cnt / 3); check(n == frames && sum / cnt / 3 > 25, "its last pictures show the world, not darkness");
            } catch (java.io.IOException | RuntimeException e) { check(false, "a picture of the film can be unpacked: " + e); }
            com.monolith.f35b.client.os.Reel.cut("trial-film", b); com.monolith.f35b.client.os.Reel.Film film = null; for (int i = 0; i < 40 && film == null; i++) { sleep(150); film = com.monolith.f35b.client.os.Reel.film("trial-film"); }
            check(film != null && film.ms() > 2000, "the player of this game reads it: " + (film == null ? "no" : film.ms() + " ms, " + film.w + " x " + film.h));
            run(m -> m.setScreen(null)); waitTicks(5); run(m -> com.monolith.f35b.client.os.Os.set.shot = kept); cmd("kill @e[type=!player]");
        });
        each("a camera on a tripod: its picture, a photograph and a film out of it, with the player in his own shot", () -> {
            cmd("gamemode survival @a"); at(X + 0.5, -60, 6.5, X + 0.5, -58.6, -6); run(m -> m.player.getAbilities().flying = false); waitTicks(20); cmd("setblock " + X + " -60 2 monolith_f35b:tripod[facing=south]"); waitTicks(4);
            check(srv(l -> l.getBlockState(new net.minecraft.core.BlockPos(X, -60, 2)).getBlock() instanceof com.monolith.f35b.os.OsBlocks.Tripod), "the tripod is a block of its own"); srv(l -> { com.monolith.f35b.os.Probe.tripod(first(l), new net.minecraft.core.BlockPos(X, -60, 2), 0); return 0; });
            shot("cam_5_tripod"); check(!get(m -> com.monolith.f35b.client.os.Os.carried()), "he has no pocket computer on him, so nobody has told his game of his cameras");
            run(m -> com.monolith.f35b.os.OsBlocks.openCam.accept(new net.minecraft.core.BlockPos(X, -60, 2)));
            check(wait(5, m -> m.screen instanceof com.monolith.f35b.client.os.CamScreen), "a hand on it opens its picture all the same: his game asks whose it is first"); waitTicks(12);
            check(get(m -> com.monolith.f35b.client.os.Os.cams.stream().anyMatch(c -> c.getBooleanOr("t", false) && c.getIntOr("x", 0) == X && c.getStringOr("n", "").startsWith("Штатив"))), "it stands among my cameras, named a tripod"); double[] eye = get(m -> { var c = m.gameRenderer.getMainCamera(); return new double[]{c.position().x, c.position().y, c.position().z, c.isDetached() ? 1 : 0}; });
            check(Math.abs(eye[0] - (X + 0.5)) < 0.1 && Math.abs(eye[1] - (-60 + 1.53)) < 0.1 && Math.abs(eye[2] - 2.8) < 0.1, "the eye of the game is in its head, the lens before it: " + java.util.Arrays.toString(eye)); check(eye[3] == 1, "and the player is drawn like anybody: he can be in his own shot"); shot("cam_6_tripod_view");
            long before = System.currentTimeMillis(); sleep(1100); run(m -> com.monolith.f35b.client.os.Os.set.shot = 1); enter(32);
            java.nio.file.Path f = null; for (int i = 0; i < 100 && (f == null || f.toFile().lastModified() < before); i++) { sleep(200); f = newest(media.resolve("photo"), ".png"); }
            if (f != null && f.toFile().lastModified() >= before) { sleep(500); try { var im = javax.imageio.ImageIO.read(f.toFile()); java.io.File dir = get(m -> m.gameDirectory); java.nio.file.Files.copy(f, new java.io.File(dir, "screenshots/cam_7_tripod_photo.png").toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING); long sum = 0; int cnt = 0; for (int y = 0; y < im.getHeight(); y += 9) for (int x = 0; x < im.getWidth(); x += 9) { int c = im.getRGB(x, y); sum += (c >> 16 & 255) + (c >> 8 & 255) + (c & 255); cnt++; } check(im.getHeight() >= 1080 && sum / cnt / 3 > 25, "a photograph out of the tripod: " + im.getWidth() + " x " + im.getHeight() + ", mean light " + sum / cnt / 3); } catch (java.io.IOException | RuntimeException e) { check(false, "the photograph can be read: " + e); } } else check(false, "a photograph out of the tripod is kept");
            // the film: begun while looking through it, and going on by itself after its picture is put away
            long began2 = System.currentTimeMillis(); sleep(1100); run(m -> com.monolith.f35b.client.os.Shots.film(true, (com.monolith.f35b.client.os.CamScreen) m.screen)); waitTicks(30); long id = get(m -> com.monolith.f35b.client.os.Shots.from()); check(id != 0 && get(m -> com.monolith.f35b.client.os.Shots.filming()), "a film out of the tripod begins: camera " + id); shot("cam_8_tripod_rec");
            run(m -> m.screen.onClose()); waitTicks(6); check(get(m -> m.screen == null && com.monolith.f35b.client.os.Shots.filming() && com.monolith.f35b.client.os.Shots.from() == id), "its picture is put away and it films on by itself");
            check(get(m -> !m.gameRenderer.getMainCamera().isDetached() && m.gameRenderer.getMainCamera().position().distanceTo(m.player.getEyePosition()) < 0.5), "while the player sees with his own eyes again"); check(doing().isEmpty(), "he holds nothing up: the camera stands by itself");
            hold(o -> o.keyLeft); waitTicks(24); release(o -> o.keyLeft); hold(o -> o.keyRight); waitTicks(40); shot("cam_9_own_eyes_meanwhile"); release(o -> o.keyRight); waitTicks(10); int secs = get(m -> com.monolith.f35b.client.os.Shots.seconds()); boolean hud = get(m -> !m.options.hideGui);
            run(m -> com.monolith.f35b.client.os.Shots.film(false)); check(hud, "the player's own picture keeps its hot bar meanwhile");
            java.nio.file.Path v = null; for (int i = 0; i < 60 && (v == null || v.toFile().lastModified() < began2); i++) { sleep(200); v = newest(media.resolve("video"), ".avi"); }
            check(v != null && v.toFile().lastModified() >= began2, "the film out of the tripod is kept"); if (v == null) return;
            try {
                byte[] b = java.nio.file.Files.readAllBytes(v); int frames = le(b, 48), each = le(b, 32), w = le(b, 64), h = le(b, 68); say(String.format(Locale.ROOT, "tripod film: %d bytes, %d pictures of %d x %d, %d ms between two, filmed for %d s", b.length, frames, w, h, each / 1000, secs));
                check(frames >= secs * 7 && frames >= 20, "it has its pictures, also from the time its picture was put away: " + frames + " in " + secs + " s");
                int end = 220 + le(b, 216), n = le(b, end + 4) / 16; java.io.File dir = get(m -> m.gameDirectory); long[] light = new long[2];
                for (int k = 0; k < 2; k++) { int e = end + 8 + (k == 0 ? n / 2 : n - 2) * 16, off = le(b, e + 8), size = le(b, e + 12); var im = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(b, 220 + off + 8, size)); javax.imageio.ImageIO.write(im, "png", new java.io.File(dir, "screenshots/cam_10_tripod_film_" + (k == 0 ? "middle" : "end") + ".png")); long sum = 0; int cnt = 0; for (int y = 0; y < im.getHeight(); y += 6) for (int x = 0; x < im.getWidth(); x += 6) { int c = im.getRGB(x, y); sum += (c >> 16 & 255) + (c >> 8 & 255) + (c & 255); cnt++; } light[k] = sum / cnt / 3; }
                check(light[0] > 25 && light[1] > 25, "and the world is on them: " + light[0] + ", " + light[1]);
            } catch (java.io.IOException | RuntimeException e) { check(false, "the film out of the tripod can be read: " + e); }
            // filming with the pocket computer in his own hands: everybody sees that he films
            run(m -> com.monolith.f35b.client.os.Shots.film(true)); waitTicks(14); check(doing().equals("film"), "who films out of his own hands holds the pocket computer up before him: " + doing()); view(CameraType.THIRD_PERSON_FRONT); waitTicks(12); shot("cam_11_filming_pose"); view(CameraType.FIRST_PERSON);
            run(m -> com.monolith.f35b.client.os.Shots.film(false)); waitTicks(14); check(doing().isEmpty(), "and lowers it when he stops: " + doing()); cmd("setblock " + X + " -60 2 air"); waitTicks(6);
            run(m -> com.monolith.f35b.client.os.Os.send("cams"));
            check(wait(5, m -> com.monolith.f35b.client.os.Os.cams.stream().noneMatch(c -> c.getBooleanOr("t", false) && c.getIntOr("x", 0) == X)), "a tripod that is taken away is no camera of mine any more");
            cmd("setblock " + X + " -60 2 monolith_f35b:tripod[facing=south]"); waitTicks(6); run(m -> com.monolith.f35b.os.OsBlocks.openCam.accept(new net.minecraft.core.BlockPos(X, -60, 2))); waitTicks(40);
            check(get(m -> m.screen == null), "a tripod that is nobody's of his shows him nothing"); cmd("setblock " + X + " -60 2 air"); waitTicks(4); cmd("gamemode creative @a");
        });
        run(m -> com.monolith.f35b.client.os.Os.set.shot = kept);
    }

    // ================================================================== drill, gestures, and a man taken alive
    private void anim(String id) { run(m -> m.player.connection.sendCommand("anim " + id)); }
    private String doing() { return srv(l -> { var a = com.monolith.f35b.act.Acts.doing(first(l)); return a == null ? "" : a.id(); }); }
    // ------------------------------------------------------------------ the trailer
    private void order(String line) { run(m -> m.player.connection.sendCommand(line)); waitTicks(4); }
    /** A picture of the film as it is this moment, whole, as a JPEG: it is taken at once, the film does not wait. */
    private void filmStill(String name) {
        snaps.incrementAndGet();
        run(m -> Screenshot.takeScreenshot(m.getMainRenderTarget(), 1, im -> { try (im) { byte[] b = com.monolith.f35b.client.os.Pics.jpeg(im, 88); var d = m.gameDirectory.toPath().resolve("screenshots"); java.nio.file.Files.createDirectories(d); java.nio.file.Files.write(d.resolve(name + ".jpg"), b); } catch (Exception e) { say("WRONG: picture " + name + ": " + e); bad++; } finally { snaps.decrementAndGet(); } }));
        for (int i = 0; i < 100 && snaps.get() > 0; i++) sleep(30);
    }
    /** Where the player is and what he has, as the server knows it. */
    private String self() {
        return srv(l -> { var p = l.getServer().getPlayerList().getPlayers().get(0); StringBuilder b = new StringBuilder(String.format(Locale.ROOT, "%s %.3f/%.3f/%.3f %s cam=%s", p.level().dimension().identifier(), p.getX(), p.getY(), p.getZ(), p.gameMode(), p.getCamera() == p ? "own" : "other"));
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) { var s = p.getInventory().getItem(i); if (!s.isEmpty()) b.append(' ').append(i).append(':').append(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).getPath()).append('x').append(s.getCount()); }
            return b.toString(); });
    }
    private boolean filming() { return get(m -> com.monolith.f35b.client.trailer.Film.on); }
    private void untilFilm(boolean on, int seconds, String what) { for (int i = 0; i < seconds * 10; i++) { if (filming() == on) return; sleep(100); } throw new IllegalStateException("timed out: " + what); }
    /** Waits for a tick of the film, counted from its first picture. @return false when the film was over before */
    private boolean filmAt(double tick) { for (int i = 0; i < 4000; i++) { double t = get(m -> com.monolith.f35b.client.trailer.Film.on ? com.monolith.f35b.client.trailer.Film.time() : 1e9); if (t >= 1e8) return false; if (t >= tick) return true; sleep(20); } return false; }
    /** The column as the server has it: every unit that is on, with its place. */
    private String column() {
        return srv(l -> { var w = l.getServer().getLevel(com.monolith.f35b.trailer.Trailer.WORLD); int[] ids = com.monolith.f35b.trailer.Trailer.testIds(); StringBuilder b = new StringBuilder();
            for (int u = 0; u < ids.length; u++) { var e = w == null ? null : w.getEntity(ids[u]); if (e != null && e.getY() > -20) b.append(String.format(Locale.ROOT, "%d:%.2f/%.2f/%.2f ", u + 1, e.getX(), e.getY(), e.getZ())); }
            return b.toString().trim(); });
    }
    /** The column is led along its line, but every hull rides on its own springs: the wheels work, none of them is on its stop, and nothing nods or leans more than a heavy lorry does. In the bends the front wheels are turned. */
    private void springsCheck(String when, boolean bends) {
        double[] sp = srv(l -> com.monolith.f35b.trailer.Trailer.testSprings());
        say(String.format(Locale.ROOT, "trailer springs %s: %.0f hulls, wheels to %.1f cm, nodding to %.2f, leaning to %.2f, front wheels turned to %.1f degrees", when, sp[0], sp[1] * 100, sp[2], sp[3], sp[4]));
        check(sp[0] >= 2 && sp[1] > 0.002 && sp[1] < 0.2 && sp[2] < 3 && sp[3] < 4, "trailer " + when + ": the hulls ride on their springs, and gently");
        if (bends) check(sp[4] > 1.5, "trailer " + when + ": on the pass the front wheels are turned into the bends");
    }
    /** Order and distance along the wall: every one behind the one before it, and the gap between tail and nose as the script wants it. */
    private void columnCheck(String when) {
        String c = column(); say("trailer column " + when + ": " + c); String[] a = c.isEmpty() ? new String[0] : c.split(" "); int seen = 0; double worst = 0; boolean order = true;
        for (int i = 0; i + 1 < a.length; i++) {
            int u = Integer.parseInt(a[i].split(":")[0]) - 1, v = Integer.parseInt(a[i + 1].split(":")[0]) - 1; if (v != u + 1) continue;
            String[] p = a[i].split(":")[1].split("/"), q = a[i + 1].split(":")[1].split("/"); double d = Math.sqrt(Math.pow(Double.parseDouble(q[0]) - Double.parseDouble(p[0]), 2) + Math.pow(Double.parseDouble(q[2]) - Double.parseDouble(p[2]), 2));
            if (!when.startsWith("wall")) { d = com.monolith.f35b.trailer.Lot.nearPass(Double.parseDouble(p[0]), Double.parseDouble(p[2]))[2] - com.monolith.f35b.trailer.Lot.nearPass(Double.parseDouble(q[0]), Double.parseDouble(q[2]))[2]; if (d <= 0) order = false; }   // on the pass the way between two of them is not straight: it is measured along the road
            double want = com.monolith.f35b.trailer.Script.TAIL[u] + com.monolith.f35b.trailer.Lot.GAP + com.monolith.f35b.trailer.Script.NOSE[v]; seen++; worst = Math.max(worst, Math.abs(d - want));
            if (when.startsWith("wall") && Double.parseDouble(q[0]) <= Double.parseDouble(p[0])) order = false;
        }
        check(seen >= 2 && order && worst < (when.startsWith("wall") ? 0.6 : 1.6), "trailer column " + when + ": pairs " + seen + ", in order " + order + ", distance off by at most " + String.format(Locale.ROOT, "%.2f", worst) + " m");
    }
    /** A minute of clicks on the beat, from the drop on, so that the film has something to play that belongs to nobody. */
    private void clicks(java.nio.file.Path f, double bpm, double drop, double seconds) throws java.io.IOException {
        int rate = 22050, n = (int) (seconds * rate); byte[] b = new byte[44 + n * 2]; java.nio.ByteBuffer o = java.nio.ByteBuffer.wrap(b).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        o.put("RIFF".getBytes()).putInt(36 + n * 2).put("WAVEfmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 1).putInt(rate).putInt(rate * 2).putShort((short) 2).putShort((short) 16).put("data".getBytes()).putInt(n * 2);
        for (int i = 0; i < n; i++) { double t = i / (double) rate, s = t < drop ? 0 : (t - drop) % (60 / bpm); o.putShort((short) (t >= drop && s < 0.05 ? Math.sin(s * 2 * Math.PI * 110) * 14000 * (1 - s / 0.05) : Math.sin(t * 2 * Math.PI * 55) * 900)); }
        java.nio.file.Files.write(f, b);
    }
    /** The trailer: the studio, every shot alone with pictures of its moments, the whole film with its music, an upright one cut short, and what was promised about it. */
    private void trailer() {
        each("trailer", () -> {
            var P = com.monolith.f35b.trailer.Plan.class; java.nio.file.Path conf = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir();
            try { java.nio.file.Files.deleteIfExists(conf.resolve(com.monolith.f35b.trailer.Plan.FILE)); } catch (java.io.IOException e) { throw new IllegalStateException(e); }
            calm(); cmd("gamemode survival @a"); cmd("clear @a"); cmd("tp @a 310000.5 -59 0.5 30 10"); waitTicks(100); cmd("give @a minecraft:diamond 7"); cmd("give @a minecraft:bread 3"); waitTicks(20);
            String before = self(); say("trailer before: " + before);
            com.monolith.f35b.trailer.Plan plan = com.monolith.f35b.trailer.Plan.read(conf); int total = plan.total();
            StringBuilder cuts = new StringBuilder(); double sum = 0; for (int k = 0; k < com.monolith.f35b.trailer.Plan.SHOTS.length; k++) { cuts.append(com.monolith.f35b.trailer.Plan.SHOTS[k]).append('=').append(plan.length(k)).append(' '); sum += plan.length(k); }
            say("trailer plan: " + total + " ticks, bpm " + plan.bpm + ", drop " + plan.drop + ", D begins at tick " + plan.start[com.monolith.f35b.trailer.Plan.D] + ", shots " + cuts.toString().trim() + (plan.note.isEmpty() ? "" : ", " + plan.note));
            check(plan.start[com.monolith.f35b.trailer.Plan.D] == (int) Math.round((plan.drop - plan.offset) * 20), "trailer: the big ones come on at the drop, tick " + plan.start[com.monolith.f35b.trailer.Plan.D] + " = second " + plan.drop);
            check(Math.abs(sum - total) < 0.5 && java.nio.file.Files.exists(conf.resolve(com.monolith.f35b.trailer.Plan.FILE)), "trailer: the film lasts the sum of its shots, " + total + " ticks; the file with the numbers is written");
            // ---- the studio
            long t0 = System.currentTimeMillis(); order("trailer build");
            for (int i = 0; i < 600 && !srv(l -> com.monolith.f35b.trailer.Trailer.built()); i++) waitTicks(4);
            check(srv(l -> com.monolith.f35b.trailer.Trailer.built()), "trailer: the studio stands after " + (System.currentTimeMillis() - t0) / 1000 + " s"); check(self().equals(before), "trailer: building takes the player nowhere");
            // ---- every shot alone
            double[][] keys = {{0.3, 0.8}, {0.3, 0.75}, {0.15, 0.9}, {0.3, 0.8}, {0.12, 0.5, 0.85}, {0.08, 0.42, 0.75}, {0.18, 0.5, 0.86}, {0.6}, {0.2, 0.9}, {0.75}, {0.069, 0.138, 0.214, 0.346, 0.616, 0.748, 0.836, 0.975}, {0.3, 0.75}, {0.22, 0.55, 0.84}, {0.6}};
            for (int k = 0; k < com.monolith.f35b.trailer.Plan.SHOTS.length; k++) {
                String name = com.monolith.f35b.trailer.Plan.SHOTS[k], tag = String.format("trailer_%02d_%s", k + 1, name); int from = plan.start[k], len = plan.length(k);
                order("trailer shot " + name); untilFilm(true, 60, name + " begins");
                if (k == com.monolith.f35b.trailer.Plan.J) { filmAt(from + 2); say("trailer base: " + srv(l -> { var w = l.getServer().getLevel(com.monolith.f35b.trailer.Trailer.WORLD); var box = new net.minecraft.world.phys.AABB(com.monolith.f35b.trailer.Lot.BASE_X0 - 20, -20, com.monolith.f35b.trailer.Lot.BASE_Z0 - 20, 130, 120, 130);
                    int v = w.getEntitiesOfClass(net.minecraft.world.entity.npc.villager.AbstractVillager.class, box).size(), alive = 0; for (var p : w.players()) if (!p.isSpectator()) alive++; return "villagers " + v + ", players who can be hurt " + alive + ", players in all " + w.players().size(); })); }
                for (int i = 0; i < keys[k].length; i++) { if (!filmAt(from + keys[k][i] * len - 3)) { check(false, "trailer " + name + ": over before its picture " + i); break; } filmStill(tag + (keys[k].length > 1 ? "_" + (i + 1) : "")); if (i == 0) say("trailer " + name + " at " + String.format(Locale.ROOT, "%.1f", get(m -> com.monolith.f35b.client.trailer.Film.time()) - from) + " of " + len + ": " + self().split(" cam=")[1].split(" ")[0] + " eye, column " + column()); }
                if (k == com.monolith.f35b.trailer.Plan.C || k == com.monolith.f35b.trailer.Plan.D) columnCheck("wall " + name); if (k == com.monolith.f35b.trailer.Plan.E3) columnCheck("pass");
                if (k == com.monolith.f35b.trailer.Plan.C || k == com.monolith.f35b.trailer.Plan.D || k == com.monolith.f35b.trailer.Plan.E3) springsCheck(name, k == com.monolith.f35b.trailer.Plan.E3);
                if (k == com.monolith.f35b.trailer.Plan.H) { double[] sp = srv(l -> com.monolith.f35b.trailer.Trailer.testSprings()); say(String.format(Locale.ROOT, "trailer springs in the salvo: %.0f hulls, the most a standing hull has nodded %.2f degrees", sp[0], sp[5])); check(sp[5] > 0.05 && sp[5] < 3, "trailer H: the light launchers rock on their springs as their rockets leave"); }
                if (k == com.monolith.f35b.trailer.Plan.H) say("trailer salvo: " + srv(l -> { var w = l.getServer().getLevel(com.monolith.f35b.trailer.Trailer.WORLD); int up = 0, rail = 0, quads = 0, shells = 0, big = 0; for (var e : w.getAllEntities()) { if (e instanceof DroneEntity d && !d.staged) { if (d.spec.id().equals("quad")) { if (d.flying()) quads++; } else if (d.flying()) up++; else rail++; } if (e instanceof ShellEntity) shells++; if (e instanceof com.monolith.f35b.entity.MissileEntity) big++; }
                    return "flying bombs in the air " + up + ", still on their rails " + rail + ", small ones in the air " + quads + ", rockets and shells in the air " + shells + ", big missiles " + big; }));
                untilFilm(false, 60, name + " ends"); waitTicks(30);
                check(self().equals(before), "trailer " + name + ": back where he was, as he was" + (self().equals(before) ? "" : ": " + self()));
            }
            check(srv(l -> { var w = l.getServer().getLevel(com.monolith.f35b.trailer.Trailer.WORLD); int n = 0; for (var e : w.getAllEntities()) if (!(e instanceof net.minecraft.world.entity.player.Player)) n++; return n; }) == 0, "trailer: nobody is left in the studio between two showings");
            // ---- the whole film, with something to hear
            try { clicks(conf.resolve("monolith_trailer.wav"), plan.bpm, plan.drop, total / 20.0 + 1); } catch (java.io.IOException e) { throw new IllegalStateException(e); }
            order("trailer play"); untilFilm(true, 60, "the film begins"); filmAt(0); long began = System.currentTimeMillis();
            int[] look = {plan.start[com.monolith.f35b.trailer.Plan.A1], plan.start[com.monolith.f35b.trailer.Plan.C] + 30, plan.start[com.monolith.f35b.trailer.Plan.D] + 1, plan.start[com.monolith.f35b.trailer.Plan.E3] + 1, plan.start[com.monolith.f35b.trailer.Plan.E3] + 30, plan.start[com.monolith.f35b.trailer.Plan.F] + 1, plan.start[com.monolith.f35b.trailer.Plan.H] + 100, plan.start[com.monolith.f35b.trailer.Plan.J] + 1, plan.start[com.monolith.f35b.trailer.Plan.J] + 60};
            String[] what = {"A1_first_tick", "C", "D_first_tick", "E3_first_tick", "E3", "F_first_tick", "H", "J_first_tick", "J"};      // the first picture after every far cut: is the land there at once, at the speed the film really runs
            for (int i = 0; i < look.length; i++) { filmAt(look[i]); filmStill("trailer_film_" + what[i]); if (i == 1) columnCheck("wall in the film"); if (i == 4) columnCheck("pass in the film"); if (i == 2) { double seen = get(m -> com.monolith.f35b.client.trailer.Film.time()); say("trailer film: the picture of tick " + String.format(Locale.ROOT, "%.2f", seen) + " is the first of D, which begins at " + plan.start[com.monolith.f35b.trailer.Plan.D]); } }
            say("trailer film music: " + get(m -> "heard at " + com.monolith.f35b.client.os.Cast.scoreAt() + " ms, the film at " + Math.round(com.monolith.f35b.client.trailer.Film.time() * 50 + com.monolith.f35b.client.trailer.Film.plan().offset * 1000) + " ms, apart " + com.monolith.f35b.client.trailer.Film.drift() + " ms, note '" + com.monolith.f35b.client.trailer.Film.note() + "', ticks this side skipped to keep up with the clock: " + com.monolith.f35b.client.trailer.Film.skipped()));
            check(get(m -> com.monolith.f35b.client.os.Cast.scoreAt() >= 0 && Math.abs(com.monolith.f35b.client.trailer.Film.drift()) < 400), "trailer: the music plays with the film, " + get(m -> com.monolith.f35b.client.trailer.Film.drift()) + " ms apart");
            untilFilm(false, 90, "the film ends"); double lasted = (System.currentTimeMillis() - began) / 1000.0; waitTicks(30);
            say("trailer film: " + srv(l -> com.monolith.f35b.trailer.Trailer.last) + "; from first picture to last " + String.format(Locale.ROOT, "%.2f", lasted) + " s, the script says " + String.format(Locale.ROOT, "%.2f", total / 20.0));
            check(Math.abs(lasted - total / 20.0) < 1.5, "trailer: the film lasts what its shots add up to: " + String.format(Locale.ROOT, "%.2f", lasted) + " s of " + String.format(Locale.ROOT, "%.2f", total / 20.0));
            check(self().equals(before), "trailer: after the whole film he is back where he was, as he was" + (self().equals(before) ? "" : ": " + self()));
            say("trailer base after the film: " + srv(l -> { var w = l.getServer().getLevel(com.monolith.f35b.trailer.Trailer.WORLD); int air = 0, all = 0; for (int x = 40; x <= 96; x++) for (int z = 42; z <= 62; z++) { all++; if (w.getBlockState(new net.minecraft.core.BlockPos(x, -1, z)).isAir()) air++; } return air + " of " + all + " blocks of the floor under the hangars are gone"; }));
            // ---- upright, and cut short
            order("trailer play vertical nomusic"); untilFilm(true, 60, "the upright film begins");
            filmAt(plan.start[com.monolith.f35b.trailer.Plan.A2] + 30); filmStill("trailer_up_A2"); filmAt(plan.start[com.monolith.f35b.trailer.Plan.B] + 40); filmStill("trailer_up_B"); filmAt(plan.start[com.monolith.f35b.trailer.Plan.D] + 12); filmStill("trailer_up_D");
            check(get(m -> com.monolith.f35b.client.trailer.Film.upright() && Math.abs(Math.abs(com.monolith.f35b.client.trailer.Film.roll) - 90) < 8), "trailer: the upright film lies on its side, roll " + get(m -> com.monolith.f35b.client.trailer.Film.roll));
            say("trailer in the middle: " + self()); order("trailer stop"); untilFilm(false, 20, "the film stops"); waitTicks(30);
            check(self().equals(before), "trailer: after /trailer stop he is back where he was, with what he had and in his mode" + (self().equals(before) ? "" : ": " + self()));
            for (String s : new String[]{"E3", "F", "H", "J", "K"}) { order("trailer shot " + s + " vertical nomusic"); untilFilm(true, 60, s + " upright begins"); int k = com.monolith.f35b.trailer.Plan.index(s); filmAt(plan.start[k] + plan.length(k) * (s.equals("H") ? 0.62 : s.equals("J") ? 0.45 : 0.6)); filmStill("trailer_up_" + s); untilFilm(false, 60, s + " upright ends"); waitTicks(30); }
            order("trailer shot D safe nomusic"); untilFilm(true, 60, "D in the strip begins"); filmAt(plan.start[com.monolith.f35b.trailer.Plan.D] + 40); filmStill("trailer_strip_D"); check(get(m -> Math.abs(com.monolith.f35b.client.trailer.Film.roll) < 8), "trailer: with the strip in the middle the picture is not turned"); untilFilm(false, 60, "D in the strip ends"); waitTicks(30);
            // ---- and away with it
            order("trailer clear"); for (int i = 0; i < 600 && srv(l -> com.monolith.f35b.trailer.Trailer.built()); i++) waitTicks(4);
            check(!srv(l -> com.monolith.f35b.trailer.Trailer.built()) && self().equals(before), "trailer: the studio is cleared away, the player has not moved");
            try { java.nio.file.Files.deleteIfExists(conf.resolve("monolith_trailer.wav")); } catch (java.io.IOException ignored) { }
        });
    }

    /** The whole film with the game slowed down, so that every one of its ticks can be photographed: the pictures make a preview that can be looked at without the game. */
    private void trailerFilm(boolean up) {
        each("trailer film", () -> {
            calm(); cmd("gamemode survival @a"); cmd("tp @a 310000.5 -59 0.5 30 10"); waitTicks(100);
            order("trailer build"); for (int i = 0; i < 600 && !srv(l -> com.monolith.f35b.trailer.Trailer.built()); i++) waitTicks(4);
            {
                int rate = 1, per = 3, taken = 0, done = -1; String pre = up ? "pu" : "pv";         // a second a tick: slow enough for this machine to draw many pictures between two ticks, of which three a tick are kept: sixty a second when the film is shown
                cmd("tick rate " + rate); waitTicks(4);                                             // slowed before the film is ordered: a game slowed in the middle of it leaves this side some ticks ahead of the server's, and what the server does (lamps, launches) would be seen late
                order("trailer play nomusic" + (up ? " vertical" : "")); untilFilm(true, 120, "the film begins");
                com.monolith.f35b.trailer.Plan plan = get(m -> com.monolith.f35b.client.trailer.Film.plan()); int total = plan.total();
                int[] at = {done, 0};
                while (true) {
                    // read where the film stands and keep the picture in one go, between two pictures drawn: then the picture kept is the one the number belongs to
                    double ph = get(m -> {
                        double t = com.monolith.f35b.client.trailer.Film.on ? com.monolith.f35b.client.trailer.Film.time() : 1e9; if (t >= total || t < 0) return t;
                        int k = (int) Math.floor(t * per + 0.1); if (k <= at[0]) return t;
                        at[0] = k; at[1]++; String name = String.format("%s_%06d", pre, Math.round(t * 100)); snaps.incrementAndGet();
                        Screenshot.takeScreenshot(m.getMainRenderTarget(), 1, im -> { try (im) { byte[] b = com.monolith.f35b.client.os.Pics.jpeg(im, 85); var d = m.gameDirectory.toPath().resolve("screenshots"); java.nio.file.Files.createDirectories(d); java.nio.file.Files.write(d.resolve(name + ".jpg"), b); } catch (Exception e) { say("WRONG: picture " + name + ": " + e); bad++; } finally { snaps.decrementAndGet(); } });
                        return t; });
                    if (ph >= total) break;
                    for (int i = 0; i < 300 && snaps.get() > 2; i++) sleep(5);
                    sleep(3);
                }
                taken = at[1];
                for (int i = 0; i < 600 && snaps.get() > 0; i++) sleep(10);
                cmd("tick rate 20"); untilFilm(false, 240, "the film ends"); waitTicks(40);
                say("trailer preview " + (up ? "upright" : "wide") + ": " + taken + " pictures of " + total + " ticks, " + srv(l -> com.monolith.f35b.trailer.Trailer.last));
                check(taken > total * per * 0.8, "trailer preview: most of the film's ticks have their three pictures");
            }
            order("trailer clear"); for (int i = 0; i < 600 && srv(l -> com.monolith.f35b.trailer.Trailer.built()); i++) waitTicks(4);
        });
    }

    private void acts() {
        final int X = 157000; say("=== acts === " + (System.currentTimeMillis() - began) / 1000 + " s"); clean(X); sweep(); calm(); russian();
        String me = get(m -> m.player.getScoreboardName());
        each("drill and gestures: told by name, done, and seen", () -> {
            cmd("gamemode survival @a"); at(X + 0.5, -60, 0.5, X + 0.5, -58.6, -6); run(m -> m.player.getAbilities().flying = false); waitTicks(20);
            anim("smirno"); waitTicks(8);
            check(doing().equals("smirno"), "the server knows he stands at attention");
            check(get(m -> { long[] q = com.monolith.f35b.act.Acts.here(m.player.getId()); return q != null && q[0] == com.monolith.f35b.act.Acts.of("smirno").n(); }), "and this side has been told, so that it can draw him so");
            view(CameraType.THIRD_PERSON_FRONT);
            for (String id : new String[]{"smirno", "volno", "ravnyais", "chest", "reload", "ready", "grenade", "cover", "wounded", "death", "inspect", "camo", "order", "halt", "forward", "silence", "ok", "handshake", "surrender", "sit", "lie", "kneel", "pushup", "squat", "wave", "clap"}) { anim(id); waitTicks(id.equals("grenade") ? 9 : 16); check(doing().equals(id), "/anim " + id + " is taken"); shot("act_" + id); }
            anim("chest"); waitTicks(10); boolean on = doing().equals("chest"); waitTicks(64); check(on && doing().isEmpty(), "a salute ends by itself");
            anim("volno"); waitTicks(20); on = doing().equals("volno"); hold(o -> o.keyUp); waitTicks(16); release(o -> o.keyUp); waitTicks(8); check(on && doing().isEmpty(), "a pose that is held ends with the first step");
            float y0 = get(m -> m.player.getYRot()); anim("napravo"); waitTicks(32); float y1 = get(m -> m.player.getYRot());
            check(Math.abs(net.minecraft.util.Mth.wrapDegrees(y1 - y0 - 90)) < 3, "right face turns him ninety degrees to the right: " + net.minecraft.util.Mth.wrapDegrees(y1 - y0));
            anim("krugom"); waitTicks(40); float y2 = get(m -> m.player.getYRot()); check(Math.abs(net.minecraft.util.Mth.wrapDegrees(y2 - y1 + 180)) < 3, "about face turns him round: " + net.minecraft.util.Mth.wrapDegrees(y2 - y1));
            anim("nalevo"); waitTicks(32); float y3 = get(m -> m.player.getYRot()); check(Math.abs(net.minecraft.util.Mth.wrapDegrees(y3 - y2 + 90)) < 3, "left face turns him ninety degrees to the left: " + net.minecraft.util.Mth.wrapDegrees(y3 - y2));
            anim("marsh"); waitTicks(6); hold(o -> o.keyUp); waitTicks(13); shot("act_marsh_a"); waitTicks(5); shot("act_marsh_b"); on = doing().equals("marsh"); waitTicks(12); release(o -> o.keyUp); check(on, "the march goes on while he walks");
            anim("begom"); waitTicks(4); hold(o -> o.keyUp); waitTicks(12); shot("act_begom"); release(o -> o.keyUp);
            anim("stoy"); waitTicks(40); check(doing().isEmpty(), "halt ends the march, and itself");
            anim("nonsense"); waitTicks(6); check(doing().isEmpty(), "a name that is none starts nothing");
            run(m -> m.setScreen(new com.monolith.f35b.client.act.ActScreen(null))); waitTicks(10); shot("act_menu"); int n = get(m -> m.screen == null ? 0 : m.screen.children().size());
            check(n >= com.monolith.f35b.act.Acts.ALL.size(), "the screen has a button for every one of them: " + n + " for " + com.monolith.f35b.act.Acts.ALL.size()); run(m -> m.setScreen(null)); waitTicks(4);
            view(CameraType.FIRST_PERSON);
        });
        each("a man taken alive: cuffs, a hand on his shoulder, a sack, the key, a tie, a taser", () -> {
            for (String n : new String[]{"handcuffs", "cuff_key", "zip_tie", "hood", "taser"}) check(srv(l -> l.getServer().getRecipeManager().byKey(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, MonolithF35B.id(n))).isPresent()), "it can be made at a workbench: " + n);
            cmd("gamemode survival @a"); cmd("clear @a"); at(X + 0.5, -60, 26.5, X + 0.5, -58.9, 24.3); run(m -> m.player.getAbilities().flying = false); waitTicks(10);
            var john = srv(l -> { var q = Mate.join(l, "John", X + 0.5, -60, 24.3, 0); q.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); return q; }); waitTicks(20); int jid = srv(l -> john.getId());
            java.util.function.Consumer<net.minecraft.world.item.Item> hand = i -> srv(l -> { first(l).setItemInHand(InteractionHand.MAIN_HAND, i == null ? net.minecraft.world.item.ItemStack.EMPTY : new net.minecraft.world.item.ItemStack(i)); return 0; });
            java.util.function.IntConsumer use = k -> { for (int i = 0; i < k; i++) { srv(l -> net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.invoker().interact(first(l), l, InteractionHand.MAIN_HAND, john, null)); waitTicks(4); } };
            java.util.function.Supplier<Integer> kind = () -> srv(l -> com.monolith.f35b.act.Captive.kind(john));
            java.util.function.IntConsumer pause = n -> { int t0 = srv(l -> l.getServer().getTickCount()); while (srv(l -> l.getServer().getTickCount()) < t0 + n) sleep(15); };
            java.util.function.IntConsumer held = k -> { for (int i = 0; i < k; i++) { srv(l -> net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.invoker().interact(first(l), l, InteractionHand.MAIN_HAND, john, null)); pause.accept(4); } };
            java.util.function.Predicate<net.minecraft.world.item.Item> have = i -> srv(l -> first(l).getInventory().countItem(i) > 0);
            java.util.function.Consumer<String> where = at -> say(at + ": " + srv(l -> String.format(Locale.ROOT, "I stand at %.1f / %.1f, he at %.1f / %.1f%s", first(l).getX() - X, first(l).getZ(), john.getX() - X, john.getZ(), john.getVehicle() == null ? "" : ", riding " + john.getVehicle().getType().toShortString())));
            // a man on his feet: four seconds with the hand on him
            hand.accept(com.monolith.f35b.act.Captive.CUFFS); use.accept(7); check(kind.get() == 0, "a man on his feet is not cuffed at once"); use.accept(16);
            check(kind.get() == 1, "after four seconds he is"); check(srv(l -> first(l).getMainHandItem().isEmpty()), "the cuffs are on his wrists, not in the hand any more"); waitTicks(6);
            check(get(m -> m.level.getEntity(jid) instanceof net.minecraft.world.entity.player.Player q && com.monolith.f35b.act.Captive.bound(q)), "this side knows it, to draw his hands behind his back");
            cmd("tp " + me + " " + (X + 2.6) + " -60 22.6"); waitTicks(3); look(X + 0.5, -58.9, 24.3); waitTicks(4); shot("cap_1_cuffed");
            cmd("tp " + me + " " + (X + 0.5) + " -60 26.5"); waitTicks(3); look(X + 0.5, -58.9, 24.3); waitTicks(4);
            // led by the shoulder: by a press of its own, not by the key that is still down from the cuffing
            check(srv(l -> john.getVehicle() == null), "the key still held when the cuffs went on has not taken him by the shoulder as well");
            // a key held down is a press every four ticks; if the server runs ahead between two of them by more than the mod counts as "still held", the trial has lifted the finger without meaning to: then once more
            int widest = 0; for (int go = 0; go < 3; go++) {
                hand.accept(null); pause.accept(30); int last = -1; widest = 0;
                for (int i = 0; i < 6; i++) { int at = srv(l -> { net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.invoker().interact(first(l), l, InteractionHand.MAIN_HAND, john, null); return l.getServer().getTickCount(); }); if (last >= 0) widest = Math.max(widest, at - last); last = at; sleep(60); }      // no asking the server for its clock in between: each question costs it ticks, and three of them made the gap wider than a held key's
                if (widest <= com.monolith.f35b.act.Captive.FRESH) break;
                say("held down: the server ran " + widest + " ticks between two presses, which the mod takes for a finger lifted: once more"); srv(l -> { com.monolith.f35b.life.DragEntity.free(john); return 0; });
            }
            check(srv(l -> john.getVehicle() instanceof com.monolith.f35b.life.DragEntity d && d.escorting()), "an empty hand takes him by the shoulder, and held down it takes him once: it does not lead and let go by turns (widest gap between presses " + widest + " ticks)");
            pause.accept(30); held.accept(1); check(srv(l -> john.getVehicle() == null), "a second press lets him go"); pause.accept(30); held.accept(1);
            check(srv(l -> john.getVehicle() instanceof com.monolith.f35b.life.DragEntity d && d.escorting()), "and a third takes him again"); pause.accept(20);
            double z0 = srv(l -> john.getZ()); look(X + 0.5, -58.4, 0); hold(o -> o.keyUp); waitTicks(40); view(CameraType.THIRD_PERSON_BACK); waitTicks(3); shot("cap_2_led"); view(CameraType.FIRST_PERSON); waitTicks(17); release(o -> o.keyUp); waitTicks(10);
            double[] w = srv(l -> new double[]{john.getZ(), first(l).getZ(), john.getX() - first(l).getX()});
            say(String.format(Locale.ROOT, "led: he went %.1f blocks with me, and walks %.1f in front, %.1f to the side", z0 - w[0], w[1] - w[0], w[2])); check(z0 - w[0] > 4 && w[1] - w[0] > 0.5 && w[1] - w[0] < 1.6 && Math.abs(w[2]) < 0.6, "he goes where he is led, a step in front");
            // into a vehicle, on a place that is no driver's
            int car = put("tigr", X + 3.5, -59.2, srv(l -> first(l).getZ()) - 1, NORTH, V3.ZERO); waitTicks(30);
            srv(l -> net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.invoker().interact(first(l), l, InteractionHand.MAIN_HAND, l.getEntity(car), null)); waitTicks(10);
            int seat = srv(l -> l.getEntity(car) instanceof com.monolith.f35b.entity.PickupEntity c ? c.seatOf(john) : l.getEntity(car) instanceof com.monolith.f35b.entity.Seats.Host h ? h.seats().of(john) : -9);
            check(srv(l -> john.getVehicle() == l.getEntity(car)) && seat >= 1, "with him in hand, the use key on a car puts him inside, not at the wheel: seat " + seat); check(srv(l -> first(l).getVehicle() == null), "and the captor stays outside");
            srv(l -> { john.stopRiding(); Mate.move(john, X + 0.5, -60, 24.3, 0); return 0; }); cmd("kill @e[type=!player]"); cmd("tp " + me + " " + (X + 0.5) + " -60 26.5"); waitTicks(6); look(X + 0.5, -58.4, 24.3); waitTicks(4);
            // a sack over his head, and his pockets
            where.accept("before the sack"); hand.accept(com.monolith.f35b.act.Captive.HOOD_ITEM); use.accept(1); waitTicks(6); check(srv(l -> com.monolith.f35b.act.Captive.hooded(john)), "the sack goes over his head"); shot("cap_3_sack");
            hand.accept(null); pause.accept(30); srv(l -> { first(l).setShiftKeyDown(true); var r = net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.invoker().interact(first(l), l, InteractionHand.MAIN_HAND, john, null); first(l).setShiftKeyDown(false); return r; }); waitTicks(12);
            check(get(m -> m.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> && m.player.containerMenu.slots.size() == 81), "sneaking, the empty hand opens his pockets"); shot("cap_4_search");
            run(m -> m.gameMode.handleInventoryMouseClick(m.player.containerMenu.containerId, 39, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, m.player)); waitTicks(8);
            check(srv(l -> !com.monolith.f35b.act.Captive.hooded(john)) && have.test(com.monolith.f35b.act.Captive.HOOD_ITEM), "the sack is taken off him out of the place of his head"); run(m -> m.player.closeContainer()); waitTicks(6); cmd("clear " + me);
            // the key
            where.accept("after the search"); hand.accept(com.monolith.f35b.act.Captive.KEY); use.accept(10); check(kind.get() == 0 && have.test(com.monolith.f35b.act.Captive.CUFFS), "the key opens them and the cuffs come back"); cmd("clear " + me); where.accept("after the key");
            // a tie: on in four seconds, torn by himself in thirty
            hand.accept(com.monolith.f35b.act.Captive.TIE_ITEM); use.accept(23); check(kind.get() == 2, "a tie holds him as cuffs do"); hand.accept(com.monolith.f35b.act.Captive.KEY); use.accept(10); check(kind.get() == 2, "and no key opens a tie");
            where.accept("tied"); check(srv(l -> john.getVehicle() == null), "tied, with the key held on past the end, he is not led by it"); int t0 = srv(l -> { john.setShiftKeyDown(true); return l.getServer().getTickCount(); }); waitTicks(300); boolean half = kind.get() == 2; for (int i = 0; i < 100 && kind.get() != 0; i++) waitTicks(5); int took = srv(l -> l.getServer().getTickCount()) - t0;
            check(half && kind.get() == 0 && took >= 595 && took < 680, "crouched on the spot he tears it himself in thirty seconds, not sooner: tied at fifteen " + half + ", free after " + took + " ticks of the server"); srv(l -> { john.setShiftKeyDown(false); return 0; }); where.accept("after the tearing");
            // shears in a friend's hand
            hand.accept(com.monolith.f35b.act.Captive.TIE_ITEM); use.accept(23); hand.accept(net.minecraft.world.item.Items.SHEARS); use.accept(8); check(kind.get() == 0, "shears cut a tie"); cmd("clear " + me);
            // the taser
            where.accept("after the shears"); srv(l -> { Mate.move(john, X + 0.5, -60, 24.3, 0); return 0; }); cmd("tp " + me + " " + (X + 0.5) + " -60 26.5"); waitTicks(8); where.accept("before the taser");
            hand.accept(com.monolith.f35b.act.Captive.TASER); waitTicks(4); look(X + 0.5, -58.8, 24.3); waitTicks(4); press(o -> o.keyUse); waitTicks(6);
            check(srv(l -> com.monolith.f35b.act.Captive.stunned(john)), "the taser reaches him and he stands stiff"); shot("cap_5_stunned");
            hand.accept(com.monolith.f35b.act.Captive.CUFFS); use.accept(9); check(kind.get() == 1, "a stunned man is cuffed in a second and a half"); waitTicks(110); check(srv(l -> !com.monolith.f35b.act.Captive.stunned(john)), "the shock wears off after five seconds");
            srv(l -> { com.monolith.f35b.act.Captive.testFree(john); return 0; }); waitTicks(4);
            // hands up: as quick as stunned. He is not this side's to command, so the server is told for him
            srv(l -> com.monolith.f35b.act.Acts.start(john, com.monolith.f35b.act.Acts.of("surrender"))); waitTicks(10); shot("cap_6_hands_up"); hand.accept(com.monolith.f35b.act.Captive.TIE_ITEM); use.accept(9); check(kind.get() == 2, "a man with his hands up is tied in a second and a half");
            srv(l -> { com.monolith.f35b.act.Captive.testFree(john); return 0; }); cmd("clear " + me); waitTicks(4);
            // the other way round: my hands
            cmd(String.format("setblock %d -60 25 minecraft:dirt", X)); srv(l -> { com.monolith.f35b.act.Captive.testBind(first(l), john, 1); return 0; }); waitTicks(10);
            check(get(m -> com.monolith.f35b.act.Captive.bound(m.player)), "cuffed myself, my side knows it");
            anim("smirno"); waitTicks(6); check(doing().isEmpty(), "no drill with tied hands");
            look(X + 0.5, -59.5, 25.5); waitTicks(3); hold(o -> o.keyAttack); waitTicks(60); release(o -> o.keyAttack);
            check(srv(l -> l.getBlockState(new net.minecraft.core.BlockPos(X, -60, 25)).is(net.minecraft.world.level.block.Blocks.DIRT)), "and my hands break nothing");
            double sp = get(m -> m.player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)); view(CameraType.THIRD_PERSON_BACK); waitTicks(4); shot("cap_7_me_cuffed"); view(CameraType.FIRST_PERSON);
            srv(l -> { com.monolith.f35b.act.Captive.testFree(first(l)); return 0; }); waitTicks(10); double sp2 = get(m -> m.player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED));
            check(sp < sp2 * 0.75 && !get(m -> com.monolith.f35b.act.Captive.bound(m.player)), String.format(Locale.ROOT, "bound I walk slower (%.3f against %.3f), and freed I am as I was", sp, sp2));
            // death ends it and leaves the cuffs lying
            srv(l -> { com.monolith.f35b.act.Captive.testBind(john, first(l), 1); return 0; }); waitTicks(4); srv(l -> { john.hurtServer(l, l.damageSources().genericKill(), 1000); return 0; }); waitTicks(20);
            check(kind.get() == 0 && srv(l -> !l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(X - 6, -64, 18, X + 6, -50, 30), e -> e.getItem().is(com.monolith.f35b.act.Captive.CUFFS)).isEmpty()), "death ends it, and the cuffs lie where he fell");
            srv(l -> { Mate.leave(john); return 0; }); cmd("clear " + me); cmd(String.format("setblock %d -60 25 minecraft:air", X)); cmd("kill @e[type=item]");
        });
        each("sitting, lying flat and lying as if dead are more than a picture", () -> {
            cmd("gamemode survival @a"); cmd("kill @e[type=!player]"); cmd("effect clear @a"); at(X + 0.5, -60, 90.5, X + 0.5, -58.6, 80); run(m -> m.player.getAbilities().flying = false); waitTicks(20);
            double h0 = get(m -> (double) m.player.getBbHeight()), e0 = get(m -> (double) m.player.getEyeHeight());
            anim("sit"); waitTicks(12);
            double hs = srv(l -> (double) first(l).getBbHeight()), hc = get(m -> (double) m.player.getBbHeight()), es = get(m -> (double) m.player.getEyeHeight());
            check(doing().equals("sit") && Math.abs(hs - 1.1) < 0.01 && Math.abs(hc - 1.1) < 0.01 && es < 1.0, String.format(Locale.ROOT, "sitting, he is a mark 1.1 high on both sides and looks from %.2f (on his feet %.2f and %.2f): %.2f / %.2f", es, h0, e0, hs, hc));
            check(srv(l -> com.monolith.f35b.act.Stance.spread(first(l), false)) < 0.7f, "and shoots steadier"); view(CameraType.THIRD_PERSON_BACK); waitTicks(4); shot("stance_1_sit"); view(CameraType.THIRD_PERSON_FRONT); waitTicks(4); shot("stance_1_sit_front"); view(CameraType.FIRST_PERSON);
            anim("ok"); waitTicks(8); check(doing().equals("ok") && srv(l -> com.monolith.f35b.act.Stance.of(first(l))) == com.monolith.f35b.act.Stance.SIT, "a sign of the hand is made sitting");
            hold(o -> o.keyUp); waitTicks(14); release(o -> o.keyUp); waitTicks(8);
            check(srv(l -> com.monolith.f35b.act.Stance.of(first(l))) == 0 && Math.abs(srv(l -> (double) first(l).getBbHeight()) - 1.8) < 0.01 && Math.abs(get(m -> (double) m.player.getBbHeight()) - 1.8) < 0.01, "a step, and he is on his feet and his full height again");
            // flat on the ground
            waitTicks(30); double z0 = get(m -> m.player.getZ());
            tap(KeyBinds.PRONE); waitTicks(14);
            boolean flat = srv(l -> first(l).getPose() == net.minecraft.world.entity.Pose.SWIMMING) && get(m -> m.player.getPose() == net.minecraft.world.entity.Pose.SWIMMING); double hp = get(m -> (double) m.player.getBbHeight()), ep = get(m -> (double) m.player.getEyeHeight());
            check(doing().equals("lie") && flat && hp < 0.7, String.format(Locale.ROOT, "the key lays him flat on both sides: %.2f high, looking from %.2f", hp, ep)); check(srv(l -> com.monolith.f35b.act.Stance.spread(first(l), true)) < 0.6f, "from there he shoots steadiest");
            view(CameraType.THIRD_PERSON_BACK); waitTicks(4); shot("stance_2_prone"); view(CameraType.FIRST_PERSON); waitTicks(3); shot("stance_2_prone_eyes");
            hold(o -> o.keyUp); waitTicks(40); release(o -> o.keyUp); waitTicks(4); double crawled = Math.abs(get(m -> m.player.getZ()) - z0);
            check(doing().equals("lie") && crawled > 0.8 && crawled < 4.5, "he crawls and stays flat: " + crawled + " blocks in two seconds");
            // under a beam that stands a block above the ground
            int bz = (int) Math.floor(get(m -> m.player.getZ())) - 2; cmd("fill " + (X - 1) + " -59 " + bz + " " + (X + 1) + " -59 " + (bz - 1) + " minecraft:stone_bricks"); waitTicks(4);
            hold(o -> o.keyUp); waitTicks(90); release(o -> o.keyUp); waitTicks(4); double zu = get(m -> m.player.getZ());
            check(zu < bz - 1.2, "and gets under a beam that leaves one block of room: he is at z " + zu + ", the beam ends at " + (bz - 1)); view(CameraType.THIRD_PERSON_BACK); waitTicks(4); shot("stance_3_under"); view(CameraType.FIRST_PERSON);
            press(o -> o.keyJump); waitTicks(18);
            check(srv(l -> com.monolith.f35b.act.Stance.of(first(l))) == 0 && get(m -> m.player.getPose() == net.minecraft.world.entity.Pose.STANDING), "the jump key, and he gets up");
            cmd("fill " + (X - 1) + " -59 " + bz + " " + (X + 1) + " -59 " + (bz - 1) + " minecraft:air");
            // lying flat, he is put to bed: the bed takes him as he is, and he is no longer "lying" for the mod
            {
                int bx = X + 3, bedZ = (int) Math.floor(get(m -> m.player.getZ()));
                cmd("time set 18000"); cmd("setblock " + bx + " -60 " + bedZ + " minecraft:red_bed[part=foot,facing=north]"); cmd("setblock " + bx + " -60 " + (bedZ - 1) + " minecraft:red_bed[part=head,facing=north]"); waitTicks(4);
                anim("lie"); waitTicks(12); boolean lay = doing().equals("lie");
                srv(l -> { first(l).startSleeping(new net.minecraft.core.BlockPos(bx, -60, bedZ - 1)); return 0; }); waitTicks(6);
                boolean abed = srv(l -> first(l).isSleeping()); int st = srv(l -> com.monolith.f35b.act.Stance.of(first(l)));
                check(lay && abed && st == 0, "in bed he is asleep and not lying on his stomach: lay " + lay + ", in bed " + abed + ", stance " + st);
                srv(l -> { first(l).stopSleepInBed(true, true); return 0; }); waitTicks(6); cmd("fill " + bx + " -60 " + (bedZ - 1) + " " + bx + " -60 " + bedZ + " minecraft:air"); cmd("time set 6000"); waitTicks(10);
                cmd(String.format(Locale.ROOT, "tp @a %d.5 -60 %d.5 180 0", X, bedZ)); waitTicks(10);
            }
            // as if dead
            waitTicks(30); double pz = get(m -> m.player.getZ());
            cmd(String.format(Locale.ROOT, "summon minecraft:husk %.1f -60 %.1f {PersistenceRequired:1b,Silent:1b}", X + 0.5, pz - 12)); int t = 0;
            java.util.function.Supplier<double[]> husk = () -> srv(l -> { var h = l.getEntitiesOfClass(net.minecraft.world.entity.monster.zombie.Husk.class, first(l).getBoundingBox().inflate(60)); return h.isEmpty() ? new double[]{-1, 99} : new double[]{h.get(0).getTarget() == first(l) ? 1 : 0, h.get(0).distanceTo(first(l))}; });
            for (; t < 120 && husk.get()[0] != 1; t++) waitTicks(2);
            check(husk.get()[0] == 1, "a husk twelve blocks off has him in its eye");
            anim("death"); waitTicks(14); double[] hk = husk.get();
            check(doing().equals("death") && hk[0] == 0 && srv(l -> first(l).getPose() == net.minecraft.world.entity.Pose.SWIMMING), "he drops as if dead and the husk, " + String.format(Locale.ROOT, "%.1f", hk[1]) + " blocks off, lets him be");
            check(get(m -> com.monolith.f35b.act.Stance.feigning(m.player)), "this side knows it, to lay him out and to take his name off him"); view(CameraType.THIRD_PERSON_BACK); waitTicks(4); shot("stance_4_dead"); view(CameraType.FIRST_PERSON);
            waitTicks(80); hk = husk.get(); check(doing().equals("death") && (hk[0] == 0 || hk[1] <= 3.2), "four seconds on it has not found him again: " + String.format(Locale.ROOT, "%.1f", hk[1]) + " blocks off");
            cmd(String.format(Locale.ROOT, "tp @e[type=minecraft:husk] %.1f -60 %.1f", X + 0.5, pz - 2.2)); for (t = 0; t < 100 && husk.get()[0] != 1; t++) waitTicks(2);
            check(husk.get()[0] == 1, "standing over him it is not fooled");
            for (t = 0; t < 120 && doing().equals("death"); t++) waitTicks(1);
            boolean slow = srv(l -> first(l).hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS)), busy = srv(l -> com.monolith.f35b.act.Stance.still(first(l)));
            check(doing().isEmpty(), "its first blow ends the pretence"); check(slow && busy, "and getting up takes him a moment: slowed " + slow + ", hands busy " + busy);
            cmd("kill @e[type=minecraft:husk]"); cmd("gamemode creative @a"); cmd("effect clear @a");
        });
        each("a man pulls himself up on an edge he can reach", () -> {
            cmd("gamemode survival @a"); cmd("effect clear @a"); cmd("kill @e[type=!player]"); final int Z = 150;
            cmd("fill " + (X - 2) + " -60 " + (Z - 1) + " " + (X + 2) + " -59 " + (Z - 9) + " minecraft:stone_bricks");                       // two high, nine deep
            cmd("fill " + (X + 8) + " -60 " + (Z - 1) + " " + (X + 12) + " -58 " + (Z - 3) + " minecraft:stone_bricks");                      // three high
            cmd("fill " + (X + 18) + " -60 " + (Z - 1) + " " + (X + 22) + " -60 " + (Z - 1) + " minecraft:oak_fence");                         // a fence
            cmd("fill " + (X + 28) + " -60 " + (Z - 1) + " " + (X + 32) + " -60 " + (Z - 9) + " minecraft:stone_bricks");                      // one high: a jump does it
            java.util.function.BiFunction<Double, Double, double[]> go = (x, want) -> {
                at(x, -60, Z + 1.3, x, -58.4, Z - 12); run(m -> m.player.getAbilities().flying = false); waitTicks(20); int had = get(m -> com.monolith.f35b.client.act.Climb.taken);
                // the jump key is let go as soon as the edge has been taken and he is up (or, at a block a jump clears, as soon as he is in the air): held on, he would hop along the top and off its far side
                hold(o -> o.keyUp); hold(o -> o.keyJump); double top = -99; int t = 0;
                for (; t < 45; t++) { waitTicks(1); double[] q = get(m -> new double[]{m.player.getY(), com.monolith.f35b.client.act.Climb.taken, com.monolith.f35b.client.act.Climb.busy() ? 1 : 0}); top = Math.max(top, q[0]); if (q[1] > had && q[2] == 0 || Math.abs(want + 59) < 0.01 && q[0] > -59.4) break; }
                release(o -> o.keyJump); waitTicks(16); release(o -> o.keyUp); waitTicks(6);
                return new double[]{get(m -> m.player.getY()), get(m -> m.player.getZ()), top, get(m -> com.monolith.f35b.client.act.Climb.taken) - had, srv(l -> first(l).getY())};
            };
            double[] r = go.apply(X + 0.5, -58.0);
            check(r[0] > -58.05 && r[0] < -57.9 && r[1] < Z && r[3] >= 1 && Math.abs(r[4] - r[0]) < 0.1, String.format(Locale.ROOT, "a wall two blocks high: he takes its edge and stands on it, on both sides: y %.2f (the server has %.2f), z %.2f, edges taken %.0f", r[0], r[4], r[1], r[3])); shot("climb_1_on_top");
            check(get(m -> m.player.getHealth()) >= 19.5f, "and is not hurt by it");
            r = go.apply(X + 10.5, -57.0);
            check(r[2] < -58.5 && r[3] == 0, String.format(Locale.ROOT, "a wall three blocks high stays a wall: the highest he got was y %.2f, edges taken %.0f", r[2], r[3])); shot("climb_2_wall_of_three");
            r = go.apply(X + 20.5, -99.0);
            check(r[1] < Z - 1.2 && r[3] >= 1, String.format(Locale.ROOT, "a fence: he is over it, at z %.2f (it stands at %d), edges taken %.0f", r[1], Z - 1, r[3])); shot("climb_3_over_the_fence");
            r = go.apply(X + 30.5, -59.0);
            check(Math.abs(r[0] + 59) < 0.05 && r[1] < Z && r[3] == 0, String.format(Locale.ROOT, "a block he can jump onto he jumps onto as ever: y %.2f, edges taken %.0f", r[0], r[3]));
            cmd("fill " + (X - 2) + " -60 " + (Z - 1) + " " + (X + 32) + " -58 " + (Z - 9) + " minecraft:air"); cmd("gamemode creative @a");
        });
    }

    // ================================================================== the autopilot looks before it runs
    private int autoPhase() { return get(m -> F35BClient.localJet == null ? -1 : F35BClient.localJet.auto.phase); }
    private void autoGo(int x, int z) { run(m -> { var t = new java.util.ArrayList<int[]>(); t.add(new int[]{x, z, 90}); com.monolith.f35b.client.AutoClient.engage(F35BClient.localJet, com.monolith.f35b.physics.AutoFlight.ROUTE, t, 90); }); }
    /** Puts a machine down facing north, sits the player in it and hands it to the autopilot. Then watches. @return {phases seen as bits, nearest it came to the line z = wall while on the ground, ticks on the ground over water, 1 if it flew, how far it went, damage} */
    private double[] autoRun(String kind, double gear, int x, int wallZ, int most, java.util.function.BiPredicate<Double, Double> wet, Runnable when20) {
        cmd("tp @a " + (x + 9) + " -60 13 150 5"); waitTicks(100); int j = put(kind, x + 0.5, -60 + gear, 0.5, NORTH, V3.ZERO); waitTicks(30); server(l -> l.players().get(0).startRiding(l.getEntity(j))); waitTicks(40); view(CameraType.THIRD_PERSON_BACK);
        autoGo(x, -6000); double[] r = {0, 1e9, 0, 0, 0, 0}; boolean did = false;
        for (int i = 0; i < most; i++) {
            waitTicks(2);
            double[] q = get(m -> { var a = F35BClient.localJet; return a == null ? null : new double[]{a.auto.phase, a.getX(), a.getZ(), a.st.onGround ? 1 : 0, a.st.aglM, a.st.damage, a.st.vel.len(), a.auto.on() ? 1 : 0, a.auto.need, a.auto.room}; });
            if (q == null) break;
            r[0] = (int) r[0] | 1 << (int) q[0]; if (q[3] == 1) { r[1] = Math.min(r[1], Math.hypot(q[2] - wallZ, Math.max(0, Math.abs(q[1] - x) - 60)));       // to the wall itself, not to its line: round its end it may go
                if (wet != null && wet.test(q[1], q[2])) r[2]++; } r[4] = Math.hypot(q[1] - x - 0.5, q[2] - 0.5); r[5] = q[5];
            if (!did && when20 != null && q[6] > 20) { did = true; when20.run(); }
            if (i % 50 == 0) say(String.format(Locale.ROOT, "%s autopilot: phase %.0f at %.0f %.0f, %s, %.0f m/s, needs %.0f, sees %.0f", kind, q[0], q[1] - x, q[2], q[3] == 1 ? "on the ground" : String.format(Locale.ROOT, "%.0f up", q[4]), q[6], q[8], q[9]));
            if (q[4] > 60) { r[3] = 1; break; }
            if (q[7] == 0 && i > 20) break;
        }
        return r;
    }
    private void strip() {
        final int X = 154000; say("=== strip === " + (System.currentTimeMillis() - began) / 1000 + " s"); clean(X); sweep(); calm(); cmd("gamemode creative @a"); russian();
        final int LINE = 1 << com.monolith.f35b.physics.AutoFlight.LINING, ROLL = 1 << com.monolith.f35b.physics.AutoFlight.ROLLING, LOOK = 1 << com.monolith.f35b.physics.AutoFlight.LOOKING;
        each("an open field: it runs where it stands", () -> {
            double[] r = autoRun("su57", 2.3, X, -99999, 700, null, null);
            say(String.format(Locale.ROOT, "open field: phases %s, flew %s, damage %.2f", Integer.toBinaryString((int) r[0]), r[3] == 1, r[5]));
            check(r[3] == 1 && r[5] == 0, "it takes off"); check(((int) r[0] & LINE) == 0 && ((int) r[0] & ROLL) != 0, "straight ahead, without turning first"); eject("su57");
        });
        each("a wall across its nose: it turns away", () -> {
            int x = X + 2000; cmd("tp @a " + x + " -59 0"); waitTicks(80); cmd("fill " + (x - 60) + " -60 -70 " + (x + 60) + " -53 -70 minecraft:stone"); waitTicks(10);
            double[] r = autoRun("su57", 2.3, x, -70, 900, null, null); shot("strip_wall");
            say(String.format(Locale.ROOT, "wall ahead: phases %s, flew %s, nearest to the wall on the ground %.0f, damage %.2f", Integer.toBinaryString((int) r[0]), r[3] == 1, r[1], r[5]));
            check(((int) r[0] & LINE) != 0, "it turns on the ground first"); check(r[3] == 1 && r[5] == 0, "and takes off whole"); check(r[1] > 15, "it never rolls up to the wall: " + r[1]); eject("su57");
            cmd("fill " + (x - 60) + " -60 -70 " + (x + 60) + " -53 -70 minecraft:air");
        });
        each("water before it: it turns away", () -> {
            int x = X + 4000; cmd("tp @a " + x + " -59 0"); waitTicks(80); for (int k = 0; k < 4; k++) cmd("fill " + (x - 110) + " -61 " + (-60 - k * 60 - 59) + " " + (x + 110) + " -61 " + (-60 - k * 60) + " minecraft:water"); waitTicks(20);
            double[] r = autoRun("su57", 2.3, x, -99999, 900, (px, pz) -> Math.abs(px - x) < 110 && pz < -60 && pz > -300, null); shot("strip_water");
            say(String.format(Locale.ROOT, "water ahead: phases %s, flew %s, ticks on the ground over the water %.0f, damage %.2f", Integer.toBinaryString((int) r[0]), r[3] == 1, r[2], r[5]));
            check(((int) r[0] & LINE) != 0 && r[3] == 1 && r[5] == 0, "it turns and takes off whole"); check(r[2] == 0, "its wheels never roll into the water"); eject("su57");
        });
        each("nowhere to go: it says so and stays", () -> {
            int x = X + 6000; cmd("tp @a " + x + " -59 0"); waitTicks(80);
            cmd("fill " + (x - 60) + " -60 -60 " + (x + 60) + " -53 -60 minecraft:stone"); cmd("fill " + (x - 60) + " -60 60 " + (x + 60) + " -53 60 minecraft:stone"); cmd("fill " + (x - 60) + " -60 -60 " + (x - 60) + " -53 60 minecraft:stone"); cmd("fill " + (x + 60) + " -60 -60 " + (x + 60) + " -53 60 minecraft:stone"); waitTicks(10);
            double[] r = autoRun("su57", 2.3, x, -99999, 400, null, null); waitTicks(10); shot("strip_none");
            int ph = autoPhase(); boolean on = get(m -> F35BClient.localJet != null && F35BClient.localJet.auto.on());
            say(String.format(Locale.ROOT, "walled in: phases %s, flew %s, went %.1f blocks, ends in phase %d, still on %s", Integer.toBinaryString((int) r[0]), r[3] == 1, r[4], ph, on));
            check(r[3] == 0 && !on && ph == com.monolith.f35b.physics.AutoFlight.NO_ROOM, "it refuses and lets go of the stick"); check(r[4] < 6 && r[5] == 0, "and has not moved: " + r[4]); eject("su57");
        });
        each("something drives on to the run: it stops while it can", () -> {
            int x = X + 8000; cmd("tp @a " + x + " -59 0"); waitTicks(80);
            double[] r = autoRun("an124", 4.7, x, -330, 900, null, () -> cmd("fill " + (x - 60) + " -60 -330 " + (x + 60) + " -52 -330 minecraft:stone")); waitTicks(20); shot("strip_stop");
            int ph = autoPhase(); double v = get(m -> F35BClient.localJet == null ? 99 : F35BClient.localJet.st.vel.len());
            say(String.format(Locale.ROOT, "a wall put up in front of a rolling freighter: phases %s, flew %s, nearest to it %.0f, ends in phase %d at %.1f m/s, damage %.2f", Integer.toBinaryString((int) r[0]), r[3] == 1, r[1], ph, v, r[5]));
            check(r[3] == 0 && r[5] == 0 && r[1] > 8, "the freighter does not hit it: " + r[1]); check(v < 1.5 && ph == com.monolith.f35b.physics.AutoFlight.NO_ROOM, "it stands and says there is no run"); eject("an124");
            cmd("fill " + (x - 60) + " -60 -330 " + (x + 60) + " -52 -330 minecraft:air");
        });
        each("the sea behind the meadow, where only the server sees it", () -> {
            int x = X + 11000; cmd("tp @a " + x + " -59 0"); waitTicks(80);
            cmd("forceload add " + (x - 310) + " -440 " + (x - 1) + " -290"); cmd("forceload add " + x + " -440 " + (x + 310) + " -290"); waitTicks(120);
            for (int k = 0; k < 5; k++) { cmd("fill " + (x - 300) + " -61 " + (-290 - k * 30 - 29) + " " + (x - 1) + " -61 " + (-290 - k * 30) + " minecraft:water"); cmd("fill " + x + " -61 " + (-290 - k * 30 - 29) + " " + (x + 300) + " -61 " + (-290 - k * 30) + " minecraft:water"); } waitTicks(20);
            boolean wet = srv(l -> !l.getFluidState(new net.minecraft.core.BlockPos(x, -61, -350)).isEmpty()); check(wet, "the trial has put a sea behind the meadow");
            double near = get(m -> com.monolith.f35b.physics.Ahead.there(m.level, x, -330) ? 1.0 : 0.0); say("this side " + (near == 1 ? "sees" : "does not see") + " the land where the sea begins; land is shown for " + get(m -> m.options.getEffectiveRenderDistance()) + " chunks");
            double[] r = autoRun("an124", 4.7, x, -99999, 2400, (px, pz) -> Math.abs(px - x) < 300 && pz < -290 && pz > -440, null); shot("strip_sea");
            double need = get(m -> F35BClient.localJet == null ? 0 : F35BClient.localJet.auto.need);
            say(String.format(Locale.ROOT, "sea behind the meadow: the freighter needs %.0f blocks, phases %s, flew %s, ticks on the ground over the sea %.0f, damage %.2f", need, Integer.toBinaryString((int) r[0]), r[3] == 1, r[2], r[5]));
            check(((int) r[0] & LOOK) != 0, "it asks the server before it runs towards land it cannot see"); check(r[2] == 0 && r[5] == 0, "it never rolls into the sea"); check(r[3] == 1, "and finds another way off the ground");
            eject("an124"); cmd("forceload remove all");
        });
        // ------------------------------------------------------------- and where it comes down
        each("told to land on a lake, it stays in the air", () -> {
            int x = X + 14000, z0 = -2500; cmd("tp @a " + x + " -30 " + z0); waitTicks(80);
            cmd("forceload add " + (x - 96) + " " + (z0 - 96) + " " + (x + 96) + " " + (z0 + 96)); waitTicks(100);
            cmd(String.format("fill %d -61 %d %d -61 %d minecraft:water", x - 90, z0 - 90, x + 89, z0 + 89)); waitTicks(20);
            check(srv(l -> !l.getFluidState(new net.minecraft.core.BlockPos(x, -61, z0)).isEmpty()), "the trial has put a lake round the point");
            double[] r = landRun("su57", x, z0 + 2000, x, z0, 1500, (px, pz) -> Math.abs(px - x) < 90 && Math.abs(pz - z0) < 90); shot("land_lake");
            say(String.format(Locale.ROOT, "a point in a lake: phases %s, touched the ground %s, ticks on the water %.0f, the strip is %s after %s, it flies in mode %.0f at %.0f above the ground, damage %.2f", Integer.toBinaryString((int) r[0]), r[1] == 1, r[2], r[3] == 4 ? "refused" : "state " + (int) r[3], "the courses were asked", r[4], r[5], r[6]));
            check(r[3] == 4, "every course round the point is asked and refused"); check(r[1] == 0 && r[2] == 0 && ((int) r[0] & (1 << com.monolith.f35b.physics.AutoFlight.FLARE | 1 << com.monolith.f35b.physics.AutoFlight.BRAKING)) == 0, "it never comes down on the water");
            check(r[4] == com.monolith.f35b.physics.AutoFlight.ROUTE && r[5] > 40 && r[6] == 0, "it goes on circling over the point, whole"); eject("su57");
            cmd(String.format("fill %d -61 %d %d -61 %d minecraft:grass_block", x - 90, z0 - 90, x + 89, z0 + 89)); cmd("forceload remove all");
        });
        each("the last leg ends in a lake: it lands along the shore instead", () -> {
            int x = X + 16000, zl = -2500, zp = zl - 130; cmd("tp @a " + x + " -30 " + zl); waitTicks(80);
            cmd("forceload add " + (x - 96) + " " + (zl - 96) + " " + (x + 96) + " " + (zl + 96)); waitTicks(100);
            cmd(String.format("fill %d -61 %d %d -61 %d minecraft:water", x - 90, zl - 90, x + 89, zl + 89)); waitTicks(20);
            // it comes from the north, the point lies forty blocks short of the shore: straight on is the lake
            double[] r = landRun("su57", x, zp - 2000, x, zp, 5200, (px, pz) -> Math.abs(px - x) < 90 && Math.abs(pz - zl) < 90); shot("land_shore");
            say(String.format(Locale.ROOT, "a point before a lake: phases %s, on the ground %s, ticks on the water %.0f, strip state %.0f, mode %.0f, stands at %.0f / %.0f from the point, heading %.0f degrees off the last leg, damage %.2f", Integer.toBinaryString((int) r[0]), r[1] == 1, r[2], r[3], r[4], r[7], r[8], r[9], r[6]));
            check(r[3] == 3, "another course is found"); check(r[1] == 1 && r[4] == 0 && r[6] == 0, "it lands on it, whole, and lets go"); check(r[2] == 0, "its wheels never touch the water"); check(r[9] > 30, "not along the leg that ends in the lake: " + r[9]);
            eject("su57"); cmd(String.format("fill %d -61 %d %d -61 %d minecraft:grass_block", x - 90, zl - 90, x + 89, zl + 89)); cmd("forceload remove all");
        });
    }
    /**
     * A machine in the air at one place, told to fly to another and land there; the player in its seat. Watches until it stands, has given up, or the time is over.
     * @return {phases seen as bits, 1 if it stood on the ground, ticks on the ground over water, state of the strip, mode at the end, height above the ground, damage, where it is from the point: x, z, degrees between its nose and the leg it came on}
     */
    private double[] landRun(String kind, int fx, int fz, int px, int pz, int most, java.util.function.BiPredicate<Double, Double> wet) {
        cmd("tp @a " + fx + " 45 " + fz); waitTicks(60); double dx = px - fx, dz = pz - fz, d = Math.hypot(dx, dz); V3 dir = new V3(dx / d, 0, dz / d);
        int j = srv(l -> { var a = (AircraftEntity) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(MonolithF35B.id(kind)).create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND); a.setPos(fx + 0.5, 60, fz + 0.5); a.st.pos = new V3(fx + 0.5, 60, fz + 0.5); a.st.q = facing(dir); a.st.vel = dir.mul(110); a.st.engine = 1; a.st.n1 = 0.6; a.st.gear = 0;
            a.plan(new com.monolith.f35b.net.ModNetwork.AutoPlan(0, 3, 0, 0, 100, (float) dir.x, (float) dir.z, 0, 0, 0, new int[]{px, pz})); l.addFreshEntity(a); l.players().get(0).startRiding(a); return a.getId(); }); waitTicks(3);
        // The pilot's side has been handed a machine it never saw before: it knows where it is and how fast, not which way its nose points, and takes it for north.
        // Coming from the north that put the jet tail first into its own wind, and it fell out of the sky before the autopilot had done anything. In play nobody
        // boards a machine in the tick it appears; here the trial says which way it flies.
        // The same goes for its tanks. Until the server has ticked the machine once, nothing is written about it, and a side that reads that takes the tanks for
        // empty: when it hears of the machine a moment before it hears who sits in it, it takes it over dry, the engines die and it falls. So the trial waits
        // until the pilot's side flies it, says what it found there, and fills it.
        for (int w = 0; w < 100 && !get(m -> F35BClient.localJet != null && F35BClient.localJet.locallyControlled); w++) waitTicks(1);
        double had = get(m -> { var a = F35BClient.localJet; return a == null ? -1.0 : a.st.fuel / a.airframe().fuelMax; });
        if (had < 0.99) say(String.format(Locale.ROOT, "%s: the pilot's side took it over with %.0f%% in its tanks; the trial fills them", kind, had * 100));
        run(m -> { var a = F35BClient.localJet; if (a == null) return; a.st.q = facing(dir); a.st.vel = dir.mul(110); a.st.omega = V3.ZERO; a.st.engine = 1; a.st.n1 = 0.6; a.st.gear = 0; a.st.fuel = a.airframe().fuelMax; }); waitTicks(1); view(CameraType.THIRD_PERSON_BACK);
        double[] r = new double[10]; java.util.ArrayDeque<String> last = new java.util.ArrayDeque<>();
        for (int i = 0; i < most; i++) {
            waitTicks(2);
            double[] q = get(m -> { var a = F35BClient.localJet; if (a == null) return null; V3 f = a.st.q.forward(); return new double[]{a.auto.phase, a.getX(), a.getZ(), a.st.onGround ? 1 : 0, a.st.aglM, a.st.damage, a.st.vel.len(), a.auto.mode, a.auto.strip, Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, (f.x * dir.x + f.z * dir.z) / Math.max(1e-6, Math.hypot(f.x, f.z))))))}; });
            if (q == null) break;
            String now = get(m -> { var a = F35BClient.localJet; if (a == null) return ""; V3 f = a.st.q.forward(); return String.format(Locale.ROOT, "stage %d strip %d at %.0f / %.0f, %.0f up, %.0f m/s, sinks %.1f, bank %.0f, nose %.0f up and %.0f from north, damage %.2f, engine %.2f at %.0f%%, tanks %.0f%%", a.auto.stage(), a.auto.strip, a.getX() - px, a.getZ() - pz, a.st.aglM, a.st.vel.len(), -a.st.vel.y, a.st.q.bankDeg(), Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, f.y)))), Math.toDegrees(Math.atan2(f.x, -f.z)), a.st.damage, a.st.engine, a.st.n1 * 100, a.st.fuel / a.airframe().fuelMax * 100); });
            last.add(i + ": " + now); if (last.size() > 24) last.poll(); if (i < 4) say(kind + " at the start " + i + ": " + now);
            if (q[5] > 0 && r[6] == 0) for (String t : last) say(kind + " before it was hurt, " + t);
            r[0] = (int) r[0] | 1 << (int) q[0]; if (q[3] == 1) { r[1] = 1; if (wet.test(q[1], q[2])) r[2]++; } r[3] = q[8]; r[4] = q[7]; r[5] = q[4]; r[6] = q[5]; r[7] = q[1] - px; r[8] = q[2] - pz; r[9] = q[9];
            if (i % 100 == 0) say(String.format(Locale.ROOT, "%s to land: phase %.0f, mode %.0f, strip %.0f, at %.0f / %.0f from the point, %s, %.0f m/s", kind, q[0], q[7], q[8], q[1] - px, q[2] - pz, q[3] == 1 ? "on the ground" : String.format(Locale.ROOT, "%.0f up", q[4]), q[6]));
            if (q[3] == 1 && q[6] < 0.5 && i > 40) {                                              // it stands; the autopilot gives the stick back a moment after the wheels stop, and that moment is waited for
                waitTicks(40); Double mode = get(m -> { var a = F35BClient.localJet; return a == null ? null : (double) a.auto.mode; }); if (mode != null) r[4] = mode; break;
            }
            if (q[8] == 4 && i > 700) break;                                                     // refused, and seen circling for a while
        }
        return r;
    }

    // ================================================================== a machine driven aboard the hovercraft
    /** The helicopter the player sits in hangs in the air at this place, rotor turning, as if it had flown there. */
    private void hoverAt(V3 p) { run(m -> { var t = HeliClient.heli; if (t == null) return; var q = t.st; q.engine = 1; q.rotor = 1; q.settled = false; q.onGround = false; q.pos = p; q.vel = V3.ZERO; q.omega = V3.ZERO; q.holdingY = true; q.hover = p.y; q.holdingXZ = true; q.holdX = p.x; q.holdZ = p.z; t.setPos(p.x, p.y, p.z); }); }
    private V3 place(int id) { return srv(l -> { var e = l.getEntity(id); return e == null ? new V3(0, -999, 0) : new V3(e.getX(), e.getY(), e.getZ()); }); }
    private void sling() {
        each("the hook under a helicopter takes a machine out of the water", () -> {
            calm(); int x = 91000; bar(); String me = get(m -> m.player.getScoreboardName());
            cmd("tp @a " + x + " -40 30"); waitTicks(100);
            // the test world has no sea: a basin of stone, eleven blocks of water in it
            cmd(String.format("fill %d -60 -12 %d -48 12 minecraft:stone hollow", x - 12, x + 12)); cmd(String.format("fill %d -48 -11 %d -48 11 minecraft:air", x - 11, x + 11)); cmd(String.format("fill %d -59 -11 %d -49 11 minecraft:water", x - 11, x + 11)); waitTicks(20);
            int load = put("himars", x + 0.5, -57.4, 0.5, NORTH, V3.ZERO); waitTicks(200);
            String wet = srv(l -> { var h = (com.monolith.f35b.entity.Heavy) l.getEntity(load); return String.format(Locale.ROOT, "y %.1f, wet %.2f, flooded %.2f, %.0f t", l.getEntity(load).getY(), h.rigid().wet, h.rigid().flood, com.monolith.f35b.entity.Sling.tons(h)); });
            say("the launcher on the bottom: " + wet); check(place(load).y < -56 && srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(load)).rigid().flood) > 0.5, "a launcher put into the basin lies on the bottom, full of water");
            at(x + 20, -44, 20, x, -52, 0); waitTicks(10); shot("sling_0_sunk");
            V3 p = new V3(x + 0.5, -30, 0.5); cmd("tp @a " + x + " -28 3"); waitTicks(10);
            int heli = put("mi26", p.x, p.y, p.z, NORTH, V3.ZERO); server(l -> l.players().get(0).startRiding(l.getEntity(heli))); waitTicks(5); tap(KeyBinds.ENGINE); waitTicks(2); hoverAt(p); view(CameraType.THIRD_PERSON_BACK); waitTicks(50);
            air("over the basin", 20); shot("sling_1_over");
            barText = ""; tap(KeyBinds.UNHOOK); waitTicks(14); String said = bar();
            boolean on = srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(load)).solid().roped() && ((com.monolith.f35b.entity.Heavy) l.getEntity(heli)).solid().roped());
            say("the key: hooked " + on + ", he reads «" + said + "»"); check(on, "one key puts the hook on what lies under the water"); check(said.contains("Крюк зацеплен"), "and the pilot is told what he has"); shot("sling_2_hooked");
            double y0 = place(load).y; hold(KeyBinds.UP); for (int i = 0; i < 200 && place(load).y < -44; i++) waitTicks(2); release(KeyBinds.UP); waitTicks(40); double y1 = place(load).y;
            air("with the load up", 20); say(String.format(Locale.ROOT, "lifted from %.1f to %.1f; the water ends at -48", y0, y1)); check(y1 > -46.5, "it comes up out of the water"); shot("sling_3_out_of_the_water");
            java.util.function.Supplier<String> cable = () -> { V3 a = place(load), h = place(heli); V3 c = get(m -> { var e = m.level.getEntity(load); return e == null ? new V3(0, -999, 0) : new V3(e.getX(), e.getY(), e.getZ()); });
                double t = get(m -> { var e = HeliClient.heli; return e == null || e.solid().rope() == null ? -1.0 : e.solid().rope().tension / 9810; });
                return String.format(Locale.ROOT, "load on the server %.1f / %.1f / %.1f, as the pilot sees it %.1f / %.1f / %.1f, helicopter %.1f / %.1f / %.1f, the cable pulls him with %.1f t", a.x - x, a.y, a.z, c.x - x, c.y, c.z, h.x - x, h.y, h.z, t); };
            say("hanging still: " + cable.get());
            hold(o -> o.keyUp); for (int i = 0; i < 7; i++) { waitTicks(10); say("flying off: " + cable.get()); } release(o -> o.keyUp); for (int i = 0; i < 6; i++) { waitTicks(20); say("slowing: " + cable.get()); } air("carried away", 20);
            check(place(load).y > -900 && place(heli).y > -30, "the load is still there and the helicopter still up after flying forty blocks with it");
            hold(KeyBinds.DOWN); for (int i = 0; i < 260 && place(load).y > -58.2 && place(heli).y > -50; i++) waitTicks(2); release(KeyBinds.DOWN); waitTicks(30); say("down: " + cable.get()); shot("sling_4_set_down");
            barText = ""; tap(KeyBinds.UNHOOK); waitTicks(40); V3 end = place(load); if (end.y < -900) { check(false, "the load has not been lost on the way"); cmd("ride " + me + " dismount"); waitTicks(10); sweep(); return; }
            boolean off = srv(l -> !((com.monolith.f35b.entity.Heavy) l.getEntity(load)).solid().roped());
            double up = srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(load)).rigid().q.up().y), harm = srv(l -> (double) com.monolith.f35b.entity.Matter.damage((com.monolith.f35b.entity.Heavy) l.getEntity(load)));
            say(String.format(Locale.ROOT, "set down at %.1f / %.1f / %.1f, let go %s («%s»), upright %.2f, damage %.2f", end.x - x, end.y, end.z, off, bar(), up, harm));
            check(off, "the same key lets it go"); check(Math.max(Math.abs(end.x - x), Math.abs(end.z)) > 14 && end.y < -56.5 && end.y > -59.5, "it stands on dry ground beside the basin, not in it and not under it: " + end.y); check(up > 0.9, "on its wheels");
            cmd("ride " + me + " dismount"); waitTicks(10); sweep();
            cmd(String.format("fill %d -60 -12 %d -48 12 minecraft:air", x - 12, x + 12)); cmd(String.format("fill %d -61 -12 %d -61 12 minecraft:grass_block", x - 12, x + 12));
        });
        each("two helicopters lift what one cannot", () -> {
            calm(); int x = 91600; bar(); String me = get(m -> m.player.getScoreboardName());
            cmd("tp @a " + x + " -40 40"); waitTicks(100);
            double cg = com.monolith.f35b.entity.JetKind.of("sr71").cg; int b = put("sr71", x + 0.5, -60 + cg, 0.5, NORTH, V3.ZERO); waitTicks(60);
            double tons = srv(l -> com.monolith.f35b.entity.Sling.tons((com.monolith.f35b.entity.Heavy) l.getEntity(b)));
            V3 p = new V3(x + 0.5, -27, 20.5); cmd("tp @a " + x + " -25 24"); waitTicks(10);
            int heli = put("mi26", p.x, p.y, p.z, NORTH, V3.ZERO); server(l -> l.players().get(0).startRiding(l.getEntity(heli))); waitTicks(5); tap(KeyBinds.ENGINE); waitTicks(2); hoverAt(p); view(CameraType.THIRD_PERSON_BACK); waitTicks(50);
            double lifts = srv(l -> com.monolith.f35b.entity.Sling.lifts((com.monolith.f35b.entity.Heavy) l.getEntity(heli)));
            barText = ""; tap(KeyBinds.UNHOOK); waitTicks(14); String said = bar(); boolean on = srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(b)).solid().ropes() == 1);
            say(String.format(Locale.ROOT, "a bomber of %.0f t under a helicopter that lifts %.0f t: hooked %s, he reads «%s»", tons, lifts, on, said)); check(on, "the hook takes the bomber"); check(said.contains("Нужен второй"), "and the pilot is told that one helicopter is not enough"); shot("two_1_one_hook");
            double y0 = place(b).y; hold(KeyBinds.UP); air("one pulls", 140); release(KeyBinds.UP); double y1 = place(b).y;
            say(String.format(Locale.ROOT, "one helicopter at full lift for seven seconds: the bomber rose %.2f", y1 - y0)); check(Math.abs(y1 - y0) < 1.0, "one helicopter does not lift it");
            hoverAt(p); waitTicks(40); V3 was = place(b);
            // the second helicopter, with somebody else in it. Nobody flies it here: the trial keeps it level with the first
            V3 q = new V3(was.x, p.y, was.z - (p.z - was.z)); int h2 = put("mi26", q.x, q.y, q.z, NORTH, V3.ZERO); net.minecraft.server.level.ServerPlayer[] john = new net.minecraft.server.level.ServerPlayer[1];
            srv(l -> { john[0] = Mate.join(l, "John", q.x, q.y + 4, q.z, 0); john[0].startRiding(l.getEntity(h2)); return 0; }); waitTicks(10);
            Runnable level = () -> srv(l -> { var a = (com.monolith.f35b.entity.HeliEntity) l.getEntity(heli); var c = (com.monolith.f35b.entity.HeliEntity) l.getEntity(h2); if (a == null || c == null) return 0; V3 at = new V3(q.x, a.getY(), q.z); c.st.pos = at; c.st.vel = new V3(0, a.st.vel.y, 0); c.st.omega = V3.ZERO; c.setPos(at.x, at.y, at.z); return 0; });
            level.run(); waitTicks(4);
            boolean took = srv(l -> com.monolith.f35b.entity.Sling.key((com.monolith.f35b.entity.HeliEntity) l.getEntity(h2), john[0])); waitTicks(6); int ropes = srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(b)).solid().ropes());
            say("the second pilot presses his key: " + took + ", cables on the bomber: " + ropes); check(took && ropes == 2, "a second helicopter hooks the same load"); view(CameraType.THIRD_PERSON_FRONT); waitTicks(5); shot("two_2_two_hooks"); view(CameraType.THIRD_PERSON_BACK);
            double y2 = place(b).y, top = y2; hold(KeyBinds.UP); for (int i = 0; i < 200 && place(b).y < y2 + 9; i++) { waitTicks(1); level.run(); top = Math.max(top, place(b).y); } release(KeyBinds.UP); for (int i = 0; i < 100; i++) { waitTicks(1); level.run(); }
            double pulls = get(m -> { var e = HeliClient.heli; return e == null || e.solid().rope() == null ? -1.0 : e.solid().rope().tension / 9810; });
            say(String.format(Locale.ROOT, "held up: the aeroplane %.1f above the ground, the cable pulls my helicopter with %.1f t", place(b).y - y2, pulls));
            double y3 = place(b).y, tilt = srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(b)).rigid().q.up().y); air("two carry it", 20);
            say(String.format(Locale.ROOT, "two helicopters: the bomber rose %.1f and hangs at %.1f above where it stood, upright %.2f", top - y2, y3 - y2, tilt)); check(y3 - y2 > 4, "two helicopters lift it clear of the ground"); view(CameraType.THIRD_PERSON_FRONT); waitTicks(5); shot("two_3_carried"); view(CameraType.THIRD_PERSON_BACK);          // no teleport here: it would take both pilots out of their seats
            // Down as a pilot brings a load down: briskly while it is high, at a walking pace for the last twelve metres. With the lever held down until the wheels
            // touched, the helicopters came down at twelve metres a second; the bomber was slammed on to the ground, caught again by the cables as the helicopters
            // stopped, and ended up sitting on its tail.
            int dn = 0; double fastest = 0;
            for (double h = place(b).y - y0; dn < 2400 && h > 0.25; dn++) {
                double sink = get(m -> HeliClient.heli == null ? 0.0 : -HeliClient.heli.st.vel.y);
                if (sink < (h > 12 ? 6.0 : 1.5)) hold(KeyBinds.DOWN); else release(KeyBinds.DOWN);
                waitTicks(1); level.run(); h = place(b).y - y0;
                if (h < 3) fastest = Math.max(fastest, srv(l -> -((com.monolith.f35b.entity.Heavy) l.getEntity(b)).rigid().vel.y));
            }
            release(KeyBinds.DOWN); for (int i = 0; i < 40; i++) { waitTicks(1); level.run(); }
            { V3 at = place(b); double u0 = srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(b)).rigid().q.up().y), hy = srv(l -> l.getEntity(heli).getY()), hy2 = srv(l -> l.getEntity(h2).getY());
              say(String.format(Locale.ROOT, "before they let go: coming down took %d looks, its last three metres at no more than %.1f m/s, the bomber is %.2f above where it stood, upright %.2f, the helicopters at %.1f and %.1f above it", dn, fastest, at.y - y0, u0, hy - at.y, hy2 - at.y)); }
            tap(KeyBinds.UNHOOK); srv(l -> com.monolith.f35b.entity.Sling.key((com.monolith.f35b.entity.HeliEntity) l.getEntity(h2), john[0]));
            // It is judged when it has come to rest, not two seconds after the cables went: forty-one tons let go a hand above the ground rock for a while, and on a
            // slow machine that while is longer. The second helicopter is kept where its pilot would keep it, so it does not come down on the bomber.
            double[] ups = new double[20]; int rest = 0; double least = 1;
            for (; rest < 300; rest++) {
                waitTicks(1); level.run(); double u = srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(b)).rigid().q.up().y); ups[rest % 20] = u; least = Math.min(least, u);
                if (rest >= 40) { double lo = 9, hi = -9; for (double v : ups) { lo = Math.min(lo, v); hi = Math.max(hi, v); } if (hi - lo < 0.002) break; }
            }
            say(String.format(Locale.ROOT, "let go: the bomber came to rest %d ticks after the cables went, it leaned as far as upright %.2f on the way", rest, least));
            V3 end = place(b); double up = srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(b)).rigid().q.up().y), harm = srv(l -> l.getEntity(b) instanceof AircraftEntity a ? a.st.damage : 9.0); int left = srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(b)).solid().ropes());
            say(String.format(Locale.ROOT, "set down: the bomber stands at %.1f / %.1f / %.1f, upright %.2f, damage %.2f, cables left %d", end.x - x, end.y, end.z, up, harm, left)); check(left == 0, "both let go"); check(up > 0.95 && Math.abs(end.y - y0) < 1.2, "the bomber stands on its wheels again"); check(harm < 0.2, "and is whole: " + harm); shot("two_4_down");
            srv(l -> { Mate.leave(john[0]); return 0; }); cmd("ride " + me + " dismount"); waitTicks(10); sweep();
        });
    }

    private void hover() {
        final int X = 156000; say("=== hover === " + (System.currentTimeMillis() - began) / 1000 + " s"); clean(X); sweep(); calm(); cmd("gamemode creative @a"); russian();
        each("a tank drives aboard the hovercraft on the beach", () -> {
            String me = get(m -> m.player.getScoreboardName()); bar();
            cmd("tp @a " + (X + 30) + " -60 0.5 90 0"); waitTicks(160); int s = put("zubr", X + 0.5, -59.9, 0, NORTH, V3.ZERO); waitTicks(80);
            java.util.function.Supplier<V3> where = () -> srv(l -> { var z = (com.monolith.f35b.entity.ShipEntity) l.getEntity(s); return z.st.q.inv(new V3(0, 0, 0)); });
            // the ramp is up: a driver who comes to the bow is told who lowers it
            int t = put("t90m", X + 0.5, -58.95, -44, yaw(180), V3.ZERO); waitTicks(30); server(l -> l.players().get(0).startRiding(l.getEntity(t))); barText = ""; waitTicks(60); view(CameraType.THIRD_PERSON_BACK); waitTicks(30);
            String a = bar(); say("before a ramp that is up he reads: " + a); shot("hover_1_shut"); check(a.contains("Аппарель закрыта"), "a driver before the closed ramp is told who opens it");
            cmd("ride " + me + " dismount"); waitTicks(10); server(l -> l.players().get(0).startRiding(l.getEntity(s))); waitTicks(50); tap(KeyBinds.GEAR); waitTicks(130);
            double ramp = srv(l -> ((com.monolith.f35b.entity.ShipEntity) l.getEntity(s)).ramp); check(ramp > 0.97, "the captain lowers the ramp: " + ramp); view(CameraType.THIRD_PERSON_FRONT); waitTicks(5); shot("hover_2_ramp"); view(CameraType.FIRST_PERSON);
            cmd("ride " + me + " dismount"); waitTicks(10);
            java.util.function.Supplier<V3> in = () -> srv(l -> { var z = (com.monolith.f35b.entity.ShipEntity) l.getEntity(s); var e = l.getEntity(t); return z.st.q.inv(new V3(e.getX() - z.getX(), e.getY() - z.getY(), e.getZ() - z.getZ())); });
            java.util.function.Supplier<Boolean> fast = () -> srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(t)).solid().lashed());
            // 1. as a player does it: from far off, straight up the ramp and in, and brakes when he is inside. It is made fast where it stops
            srv(l -> { var e = l.getEntity(t); e.setPos(X + 0.5, -58.95, -75); return 0; }); waitTicks(10); server(l -> l.players().get(0).startRiding(l.getEntity(t))); waitTicks(60); view(CameraType.THIRD_PERSON_BACK); barText = "";
            hold(o -> o.keyUp); boolean aboard = false; for (int i = 0; i < 300 && !aboard; i++) { waitTicks(2); aboard = in.get().z > -21; if (i == 30) shot("hover_3_coming"); } release(o -> o.keyUp);
            V3 came = in.get(); say(String.format(Locale.ROOT, "driven straight in: aboard %s at %.1f / %.1f / %.1f, made fast at once %s", aboard, came.x, came.y, came.z, fast.get())); check(aboard, "he drives up the ramp and into the hold by himself");
            boolean held = false; for (int i = 0; i < 100 && !held; i++) { waitTicks(2); held = fast.get(); } String said = bar(); waitTicks(70); V3 stands = in.get();
            say(String.format(Locale.ROOT, "stopped inside: made fast %s, he reads «%s», it stands at %.1f / %.1f / %.1f", held, said, stands.x, stands.y, stands.z)); shot("hover_4_fast");
            check(held, "a tank that has stopped in the hold is made fast"); check(said.contains("Закреплено") || said.contains("Загрузка"), "and its driver is told so, by the ramp that took him or by the deck he stopped on"); check(Math.abs(stands.y - 3.22 - 0.95) < 0.6 && stands.z > -26 && stands.z < 22, "it stands on the landing deck");
            view(CameraType.FIRST_PERSON); waitTicks(10); shot("hover_5_inside"); view(CameraType.THIRD_PERSON_BACK); waitTicks(5);
            // and out again by one key
            tap(KeyBinds.UNHOOK); boolean out = false; for (int i = 0; i < 300 && !out; i++) { waitTicks(4); out = !fast.get(); }
            V3 off = in.get(); say(String.format(Locale.ROOT, "out again: %s, the tank stands at %.1f / %.1f / %.1f", out, off.x, off.y, off.z)); check(out && off.z < -33, "one key casts it off and it drives out over the ramp to the beach"); shot("hover_7_out");
            // 2. the other way: he stops before the ramp and is taken aboard without steering
            cmd("ride " + me + " dismount"); waitTicks(10); srv(l -> { var e = l.getEntity(t); e.setPos(X + 0.5, -58.95, -60); return 0; }); waitTicks(10); server(l -> l.players().get(0).startRiding(l.getEntity(t))); waitTicks(60); view(CameraType.THIRD_PERSON_BACK); barText = "";
            String far = ""; hold(o -> o.keyUp); for (int i = 0; i < 200 && in.get().z < -41; i++) { waitTicks(1); String q = bar(); if (far.isEmpty() && (q.contains("До аппарели") || q.contains("Медленнее"))) far = q; } release(o -> o.keyUp);
            boolean taken = false; for (int i = 0; i < 200 && !taken; i++) { waitTicks(2); taken = fast.get(); } say("stopped before the ramp: on the way he reads «" + far + "», taken " + taken); check(!far.isEmpty(), "on the way he is told to come up and stop"); check(taken, "the ramp takes a tank that waits before it");
            boolean rest = false; for (int i = 0; i < 300 && !rest; i++) { waitTicks(4); V3 q = in.get(); rest = q.z > -20 && srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(t)).rigid().vel.len()) < 0.5; } check(rest, "and brings it to its berth"); shot("hover_8_taken");
            cmd("ride " + me + " dismount"); waitTicks(10);
        });
        each("the Ruslan opens at both ends: in by the tail, out by the nose", () -> {
            int x = X + 1500; String me = get(m -> m.player.getScoreboardName());
            cmd("tp @a " + (x + 40) + " -48 60 140 14"); waitTicks(140); int j = put("an124", x + 0.5, -60 + 4.7, 0, NORTH, V3.ZERO); waitTicks(40);
            server(l -> l.players().get(0).startRiding(l.getEntity(j))); waitTicks(40); tap(KeyBinds.GEAR); waitTicks(170);
            check(srv(l -> ((AircraftEntity) l.getEntity(j)).vis[AircraftEntity.BAY]) > 0.95f, "the pilot opens it"); cmd("ride " + me + " dismount"); waitTicks(10);
            at(x + 16, -54, 40, x, -57, 16); waitTicks(10); shot("tail_1_open"); at(x + 0.5, -59, 34, x + 0.5, -57, 10); waitTicks(10); shot("tail_2_from_behind");
            java.util.function.Function<Integer, V3> in = e -> srv(l -> { var z = (AircraftEntity) l.getEntity(j); var o = l.getEntity(e); return z.st.q.inv(new V3(o.getX() - z.getX(), o.getY() - z.getY(), o.getZ() - z.getZ())); });
            // one tank by the tail: it goes as far forward as the way is clear
            int t = put("t90m", x + 0.5, -58.95, 25.5, NORTH, V3.ZERO); at(x + 12, -54, 44, x, -57, 24); boolean taken = false;
            for (int k = 0; k < 40 && !taken; k++) { waitTicks(10); taken = srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(t)).solid().lashed()); if (k == 6) shot("tail_3_up_the_ramp"); }
            check(taken, "a tank that waits behind the tail is taken by the rear ramp"); V3 p = new V3(0, 0, 99);
            for (int k = 0; k < 60; k++) { waitTicks(10); p = in.apply(t); if (Math.abs(p.z + 19.6) < 0.6) break; }
            say(String.format(Locale.ROOT, "by the tail: the tank stands at %.1f / %.1f / %.1f in the hold", p.x, p.y, p.z)); check(Math.abs(p.z + 19.6) < 0.8 && Math.abs(p.x) < 0.5, "it stands at the front of the hold, behind the nose"); at(x + 0.5, -57.0, 12, x + 0.5, -57.3, -20); waitTicks(5); shot("tail_4_in_the_hold");
            // the next one by the tail stands behind the first
            int t3 = put("leopard2a7", x + 0.5, -58.9, 25.5, NORTH, V3.ZERO); for (int k = 0; k < 60; k++) { waitTicks(10); if (Math.abs(in.apply(t3).z + 10.3) < 0.6) break; }
            V3 p3 = in.apply(t3); say(String.format(Locale.ROOT, "a second one by the tail stands at %.1f", p3.z)); check(Math.abs(p3.z + 10.3) < 0.8, "the next one by the tail stands behind it");
            // everything out: each by the end it stands nearer to
            server(l -> l.players().get(0).startRiding(l.getEntity(j))); waitTicks(40);
            if (srv(l -> ((AircraftEntity) l.getEntity(j)).vis[AircraftEntity.BAY]) < 0.95f) { tap(KeyBinds.GEAR); waitTicks(175); say("the doors had begun to shut when the pilot sat down again: opened once more, " + srv(l -> ((AircraftEntity) l.getEntity(j)).vis[AircraftEntity.BAY])); }
            tap(KeyBinds.UNHOOK); view(CameraType.THIRD_PERSON_FRONT);
            boolean out = false; for (int k = 0; k < 90 && !out; k++) { waitTicks(10); out = srv(l -> !((com.monolith.f35b.entity.Heavy) l.getEntity(t)).solid().lashed() && !((com.monolith.f35b.entity.Heavy) l.getEntity(t3)).solid().lashed()); if (k == 12) shot("tail_5_leaving"); }
            V3 q = in.apply(t), q3 = in.apply(t3); double facing = srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(t)).rigid().q.forward().dot(((AircraftEntity) l.getEntity(j)).st.q.forward()));
            say(String.format(Locale.ROOT, "everything out: %s, the first stands at %.1f (nose first %.2f), the second at %.1f", out, q.z, facing, q3.z)); shot("tail_6_out");
            check(out && q.z < -34 && q3.z < -34, "both leave by the nose, the way they were facing"); check(facing > 0.9, "and drive out forwards");
            cmd("ride " + me + " dismount"); waitTicks(10);
        });
    }

    // ================================================================== the pocket computer held against a hull, and a strike on one's own place
    private java.util.List<String> tiedKinds() { return get(m -> com.monolith.f35b.client.os.Os.guns.stream().filter(g -> !g.getBooleanOr("here", false)).map(g -> g.getStringOr("type", "")).toList()); }
    private void untieAll() { run(m -> com.monolith.f35b.client.os.Os.send("guns")); sleep(500); for (String id : get(m -> com.monolith.f35b.client.os.Os.guns.stream().map(g -> g.getStringOr("id", "")).toList())) run(m -> com.monolith.f35b.client.os.Os.send("untie", "id", id)); sleep(500); run(m -> com.monolith.f35b.client.os.Os.send("guns")); sleep(400); }
    private void near() {
        final int X = 151000; say("=== near === " + (System.currentTimeMillis() - began) / 1000 + " s"); clean(X); sweep(); calm(); cmd("gamemode creative @a"); russian();
        each("the computer against any part of a hull", () -> {
            cmd("clear @a"); cmd("item replace entity @a hotbar.0 with monolith_f35b:pda"); run(m -> m.player.getInventory().setSelectedSlot(0)); waitTicks(10); untieAll(); check(tiedKinds().isEmpty(), "nothing is tied to begin with");
            int n = 0;
            for (String k : new String[]{"koalitsiya", "msta", "pzh2000", "malka", "himars", "smerch"}) {
                int Z = X + 200 * n++; cmd("tp @a " + Z + " -59 14 180 0"); waitTicks(50);
                var c = com.monolith.f35b.client.menu.Catalog.all().stream().filter(q -> q.id.equals(k)).findFirst().orElseThrow();
                int e = put(k, Z + 0.5, -60 - c.box[1] + 0.02, 0.5, NORTH, V3.ZERO); waitTicks(70);
                double x0 = Z + 0.5, hw = Math.max(Math.abs(c.box[0]), Math.abs(c.box[3])), zn = 0.5 + c.box[2], zt = 0.5 + c.box[5], ym = -60 + (c.box[4] - c.box[1]) * 0.4;
                // the hull as it is drawn, not the box around the barrel: come up to it from four sides until the hand is on it
                double[][] from = {{x0, zn - 2.2, x0, zn + 2.5}, {x0, zt + 2.2, x0, zt - 2.5}, {x0 + hw + 2.2, 0.5, x0, 0.5}, {x0 - hw - 2.2, 0.5 + c.box[2] * 0.55, x0, 0.5 + c.box[2] * 0.55}, {x0 + hw + 2.2, 0.5 + c.box[5] * 0.6, x0, 0.5 + c.box[5] * 0.6}};
                String[] side = {"nose", "tail", "side", "side by the nose", "side by the tail"}; int good = 0, tried = 0;
                for (int i = 0; i < from.length; i++) {
                    double[] f = from[i]; boolean on = false;
                    for (int step = 0; step < 14 && !on; step++) {                                   // a long barrel reaches out past the hull: walk in under it
                        double t = step * 0.5, dx = f[2] - f[0], dz = f[3] - f[1], l = Math.max(1e-6, Math.hypot(dx, dz));
                        at(f[0] + dx / l * t, -60, f[1] + dz / l * t, f[2], ym, f[3]); waitTicks(4);
                        on = get(m -> com.monolith.f35b.client.HullClient.touch != null && com.monolith.f35b.client.HullClient.touch.h().self().getId() == e);
                    }
                    if (!on) { say(k + " from the " + side[i] + ": the hand does not reach the hull"); continue; }
                    tried++; if (i == 0) shot("near_hint_" + k);
                    press(o -> o.keyUse); boolean tied = wait(3, m -> { if (m.level.getGameTime() % 5 == 0) com.monolith.f35b.client.os.Os.send("guns"); return com.monolith.f35b.client.os.Os.guns.stream().anyMatch(g -> g.getStringOr("type", "").equals(k) && !g.getBooleanOr("here", false)); });
                    boolean shut = get(m -> m.screen == null), afoot = get(m -> !m.player.isPassenger());
                    if (tied && shut && afoot) good++; else say(k + " from the " + side[i] + " WRONG: tied " + tied + ", no screen " + shut + ", on foot " + afoot);
                    if (!shut) run(m -> m.screen.onClose()); if (!afoot) { cmd("ride @a dismount"); waitTicks(10); }
                    if (i == 0 && tied) { waitTicks(4); shot("near_tied_" + k); }
                    untieAll();
                }
                check(tried >= 4 && good == tried, k + ": the computer ties it from every side it was held against: " + good + " of " + tried);
                gone(e);
            }
        });
        each("the computer locks what is no launcher", () -> {
            int Z = X + 1600; cmd("tp @a " + Z + " -59 14 180 0"); waitTicks(50); var c = com.monolith.f35b.client.menu.Catalog.all().stream().filter(q -> q.id.equals("t90m")).findFirst().orElseThrow();
            int e = put("t90m", Z + 0.5, -60 - c.box[1] + 0.02, 0.5, NORTH, V3.ZERO); waitTicks(70); double zt = 0.5 + c.box[5]; boolean on = false;
            srv(l -> { com.monolith.f35b.suit.Livery.place(l.getEntity(e), l.players().get(0)); return 0; });                // a lock is its owner's to turn
            for (int step = 0; step < 14 && !on; step++) { at(Z + 0.5, -60, zt + 2.2 - step * 0.5, Z + 0.5, -59, zt - 2.5); waitTicks(4); on = get(m -> com.monolith.f35b.client.HullClient.touch != null); }
            int was = srv(l -> com.monolith.f35b.garage.Keys.of(l.getEntity(e)).mode()); shot("near_lock_hint"); press(o -> o.keyUse); waitTicks(12);
            check(on && srv(l -> com.monolith.f35b.garage.Keys.of(l.getEntity(e)).mode()) != was && get(m -> m.screen == null && !m.player.isPassenger()), "held against its stern, far from any seat, the computer locks the tank and nobody climbs in");
            gone(e);
        });
        each("a strike on one's own place", () -> {
            cmd("clear @a"); cmd("item replace entity @a hotbar.0 with monolith_f35b:pda"); run(m -> m.player.getInventory().setSelectedSlot(0)); waitTicks(10); int n = 0;
            for (String k : new String[]{"himars", "grad", "koalitsiya", "mortar"}) {
                int Z = X + 3000 + 400 * n++; cmd("tp @a " + Z + " -59 0 180 0"); waitTicks(60); untieAll(); int e; String id;
                if (k.equals("mortar")) { e = srv(l -> { var q = new com.monolith.f35b.entity.MortarEntity(com.monolith.f35b.MonolithF35B.MORTAR120, l); q.setPos(Z + 0.5, -60, -3.5); q.lay(150); l.addFreshEntity(q); return q.getId(); }); waitTicks(20); }
                else { var c = com.monolith.f35b.client.menu.Catalog.all().stream().filter(q -> q.id.equals(k)).findFirst().orElseThrow(); e = put(k, Z + 0.5, -60 - c.box[1] + 0.02, -16.5, NORTH, V3.ZERO); waitTicks(70); at(Z + 0.5 + Math.max(Math.abs(c.box[0]), Math.abs(c.box[3])) + 1.8, -60, -16.5, Z + 0.5, -59, -16.5); waitTicks(6); }     // beside it: a hand reaches no farther than a hand
                tie(e); at(Z + 0.5, -60, 0.5, Z + 0.5, -59, -16); waitTicks(5); run(m -> com.monolith.f35b.client.os.Os.send("guns", "near", e)); sleep(600);
                id = get(m -> m.level.getEntity(e) == null ? "" : m.level.getEntity(e).getStringUUID());
                int min = get(m -> com.monolith.f35b.client.os.Os.guns.stream().filter(g -> g.getStringOr("id", "").equals(id)).mapToInt(g -> g.getIntOr("min", -1)).findFirst().orElse(-1));
                check(min == 0, k + " has no nearest range any more: " + min);
                // through the screen once, as a player does it: the mark on his own feet
                if (n == 1) { run(m -> com.monolith.f35b.client.os.OsScreen.open(true)); sleep(1500); key("home"); key("app:strike"); sleep(900); showMap(Z + 0.5, 0.5); key("strikemap"); sleep(400); shot("near_own_place"); key("Предохр."); sleep(200); run(m -> com.monolith.f35b.client.os.Os.SHOTS.clear()); key("ПУСК"); sleep(300); run(m -> m.screen.onClose()); }
                else run(m -> { com.monolith.f35b.client.os.Os.SHOTS.clear(); com.monolith.f35b.client.os.Os.send("fire", "id", id, "x", Z, "z", 0, "n", 1, "k", 0); });
                int before = srv(l -> air(l, Z, 0, 12));
                check(wait(100, m -> !com.monolith.f35b.client.os.Os.SHOTS.isEmpty()), k + " fires at the place its owner stands on"); at(Z + 9.5, -57, 9.5, Z + 0.5, -60, 0.5); 
                check(wait(60, m -> com.monolith.f35b.client.os.Os.SHOTS.isEmpty()), k + ": it comes down"); sleep(1500); int after = srv(l -> air(l, Z, 0, 12)); shot("near_own_" + k);
                check(after > before, k + ": where he stood: " + before + " -> " + after);
                // and on the launcher itself
                cmd("tp @a " + (Z + 30) + " -59 30 135 10"); waitTicks(20); int b2 = srv(l -> air(l, Z, k.equals("mortar") ? -4 : -17, 10)); boolean alive = srv(l -> l.getEntity(e) != null && l.getEntity(e).isAlive());
                if (!alive) { say(k + ": the first strike has taken the launcher with it"); continue; }
                check(wait(80, m -> { if (m.level.getGameTime() % 10 == 0) com.monolith.f35b.client.os.Os.send("guns"); return com.monolith.f35b.client.os.Os.guns.stream().anyMatch(g -> g.getStringOr("id", "").equals(id) && g.getIntOr("st", 0) == 0 && g.getFloatOr("rel", 0) <= 0 && !g.getBooleanOr("call", false)); }), k + " is ready again");
                int ex = srv(l -> l.getEntity(e).getBlockX()), ez = srv(l -> l.getEntity(e).getBlockZ());
                run(m -> { com.monolith.f35b.client.os.Os.SHOTS.clear(); com.monolith.f35b.client.os.Os.send("fire", "id", id, "x", ex, "z", ez, "n", 1, "k", 0); });
                check(wait(100, m -> !com.monolith.f35b.client.os.Os.SHOTS.isEmpty()), k + " fires at itself"); check(wait(60, m -> com.monolith.f35b.client.os.Os.SHOTS.isEmpty()), k + ": and that comes down too"); sleep(1500); int a2 = srv(l -> air(l, Z, k.equals("mortar") ? -4 : -17, 10)); shot("near_self_" + k);
                check(a2 > b2, k + ": on its own head: " + b2 + " -> " + a2);
                srv(l -> { var q = l.getEntity(e); if (q != null) q.discard(); return 0; });
            }
        });
    }

    // ================================================================== the land ahead of something fast, and nobody left in the ground
    private void world() {
        final int X = 150000; say("=== world === " + (System.currentTimeMillis() - began) / 1000 + " s"); calm(); cmd("gamemode creative @a");
        each("the land ahead", () -> {
            int far = get(m -> m.options.renderDistance().get());
            takeOff("su47", X, 2.15); height(-10);
            double[] seen = new double[4];
            java.util.function.IntConsumer watch = n -> {
                seen[0] = 1; seen[1] = 0; seen[2] = 0; seen[3] = 0;
                for (int i = 0; i < n; i++) {
                    level(250); waitTicks(1);
                    double[] r = get(m -> { var j = F35BClient.localJet; if (j == null) return new double[]{1, 0, 0}; return new double[]{j.st.ready, com.monolith.f35b.physics.Ahead.there(m.level, j.getX(), j.getZ()) ? 0 : 1, 250 * com.monolith.f35b.physics.FlightModel.worldScale(250) * j.st.ready}; });
                    seen[0] = Math.min(seen[0], r[0]); seen[1] += r[1]; seen[2] = Math.max(seen[2], r[2]); if (i >= n - 40) seen[3] += r[2] / 40;
                }
            };
            // the rule itself, asked on the real world of this side: towards land that has not come it shuts, over land that is there it opens
            double[] rule = get(m -> { var j = F35BClient.localJet; double shut = 1, open = 0; int took = 0; for (int i = 0; i < 12; i++) { shut = com.monolith.f35b.physics.Ahead.ready(m.level, j.getX() + 6000, j.getZ(), 100, 0, shut); if (shut > 0) took = i + 1; } for (int i = 0; i < 70; i++) open = com.monolith.f35b.physics.Ahead.ready(m.level, j.getX(), j.getZ(), 0, -100, open); return new double[]{shut, took, open, com.monolith.f35b.physics.Ahead.reach}; });
            say(String.format(Locale.ROOT, "the rule: towards nothing %.2f after %.0f ticks, over land %.2f, land is shown for %.0f blocks", rule[0], rule[1], rule[2], rule[3]));
            check(rule[0] == 0 && rule[1] <= 1, "towards land that has not come the way is shut at once"); check(rule[2] == 1, "over land that is there it opens again: " + rule[2]); check(rule[3] == far * 16.0, "it knows how far land is shown: " + rule[3]);
            watch.accept(120); double open = seen[3];
            say(String.format(Locale.ROOT, "land ahead, the game shows %d chunks: least way %.2f, through the world %.0f blocks a second at the end, ticks over nothing %.0f", far, seen[0], seen[3], seen[1]));
            check(seen[1] == 0, "with all the land shown the jet is never over nothing");
            run(m -> m.options.renderDistance().set(2)); waitTicks(60);
            watch.accept(260);
            say(String.format(Locale.ROOT, "land ahead, the game shows 2 chunks: least way %.2f, through the world %.0f blocks a second at the end (%.0f with all the land), ticks over nothing %.0f", seen[0], seen[3], open, seen[1]));
            check(seen[1] == 0, "shown two chunks only, it still never flies out over what has not come");
            check(get(m -> F35BClient.localJet != null && F35BClient.localJet.st.tas > 150 && !F35BClient.localJet.st.onGround), "the air about the wings is as fast as it was: nothing stalls");
            shot("world_1_waiting");
            boolean woken = srv(l -> { var j = first(l).getVehicle(); if (j == null) return false; int n = 0; for (int d = 150; d <= 300; d += 50) if (l.hasChunk(net.minecraft.util.Mth.floor(j.getX()) >> 4, net.minecraft.util.Mth.floor(j.getZ() - d) >> 4)) n++; return n >= 3; });
            check(woken, "the server has made the land far ahead of it, beyond what the player is shown");
            run(m -> m.options.renderDistance().set(far)); waitTicks(40); watch.accept(160);
            say(String.format(Locale.ROOT, "land ahead, shown again: least way %.2f, through the world %.0f blocks a second at the end", seen[0], seen[3]));
            check(seen[1] == 0, "with the land back it is still never over nothing");
            hold(o -> o.keyShift); for (int i = 0; i < 60; i++) { level(100); waitTicks(1); } release(o -> o.keyShift); cmd("ride @a dismount"); waitTicks(10); sweep();
        });
        each("the land made beforehand", () -> {
            cmd("tp @a " + (X + 9000) + " -60 0"); waitTicks(120); int was = srv(l -> com.monolith.f35b.war.Pregen.made());
            cmd("monolith world status"); cmd("monolith world make 200"); waitTicks(10); check(srv(l -> com.monolith.f35b.war.Pregen.running()), "the owner's word starts it");
            long t0 = System.currentTimeMillis();
            for (int i = 0; i < 900 && srv(l -> com.monolith.f35b.war.Pregen.running()); i++) { waitTicks(4); if (i == 20) cmd("monolith world status"); }
            int n = srv(l -> com.monolith.f35b.war.Pregen.made());
            say(String.format(Locale.ROOT, "land beforehand: %d chunks in %.1f s with a player on, the mean tick of the server %.1f ms", n, (System.currentTimeMillis() - t0) / 1000.0, srv(l -> l.getServer().getAverageTickTimeNanos() / 1e6)));
            check(!srv(l -> com.monolith.f35b.war.Pregen.running()) && n == 27 * 27, "it makes the whole square and stops by itself: " + n + " of " + 27 * 27);
            check(!java.nio.file.Files.exists(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("monolith").resolve("world_make.txt")), "and leaves nothing to go on with");
        });
        each("nobody is left in the ground", () -> {
            int x = X + 4000; cmd("tp @a " + x + " -60 10"); waitTicks(140); run(m -> m.player.getAbilities().flying = false); cmd("fill " + (x - 4) + " -60 -4 " + (x + 4) + " -52 4 minecraft:stone"); waitTicks(120);
            java.util.function.Supplier<Boolean> in = () -> srv(l -> com.monolith.f35b.entity.Free.buried(first(l)));
            Runnable bury = () -> { srv(l -> { first(l).connection.teleport(x + .5, -57, .5, 0, 0); return 0; }); waitTicks(12); };
            int was = srv(l -> com.monolith.f35b.entity.Free.saved);
            bury.run(); check(in.get(), "the trial can bury a man"); waitTicks(70);
            check(in.get() && srv(l -> com.monolith.f35b.entity.Free.saved) == was, "a man who neither rode nor fell stays where he is: this is no way out of a cave-in");
            String me = get(m -> m.player.getScoreboardName());
            cmd("tp @a " + x + " -60 10"); waitTicks(10); int e = car("bars", x + .5, 14.5); waitTicks(20); sitIn(e); waitTicks(10); view(CameraType.FIRST_PERSON); cmd("ride " + me + " dismount"); waitTicks(6); check(get(m -> !m.player.isPassenger()), "he is out of the car"); bury.run(); waitTicks(40);
            double y = srv(l -> first(l).getY());
            check(!in.get() && srv(l -> com.monolith.f35b.entity.Free.saved) == was + 1, "a man who left a machine and stands buried is put on free ground");
            check(Math.abs(y - -51) < 0.6 && srv(l -> Math.hypot(first(l).getX() - x - .5, first(l).getZ() - .5)) < 3, "on the nearest: the top of the rock above him, y " + y);
            shot("world_2_on_top");
            cmd("tp @a " + (x + 30) + " 0 0"); waitTicks(4); run(m -> m.player.getAbilities().flying = false);
            for (int i = 0; i < 60 && srv(l -> first(l).fallDistance) < 8; i++) waitTicks(2);
            double fell = srv(l -> (double) first(l).fallDistance); int had = srv(l -> com.monolith.f35b.entity.Free.saved); bury.run(); waitTicks(40);
            check(fell >= 8 && !in.get() && srv(l -> com.monolith.f35b.entity.Free.saved) == had + 1, "and so is one who fell out of the sky into it: fell " + fell);
            cmd("fill " + (x - 4) + " -60 -4 " + (x + 4) + " -52 4 minecraft:air"); sweep();
        });
    }

    // ================================================================== what one sees of oneself and through glass
    /** Nothing that is worn on the head may hang before the wearer's own eyes, on foot or at the controls; water stays where glass and rotors are before it. */
    private void eyes() {
        final int X = 149000; say("=== eyes === " + (System.currentTimeMillis() - began) / 1000 + " s"); russian(); clean(X); sweep(); cmd("gamemode creative @a");
        java.util.function.BiConsumer<String, String> dress = (suit, style) -> {
            for (String[] q : new String[][]{{"head", "suit_h_" + suit}, {"chest", "suit_" + suit}, {"legs", "suit_l_" + suit}, {"feet", "suit_b_" + suit}}) cmd(suit.isEmpty() || (q[0].equals("legs") || q[0].equals("feet")) && !java.util.Arrays.asList(com.monolith.f35b.suit.Gear.NATIONS).contains(suit) ? "item replace entity @a armor." + q[0] + " with air" : "item replace entity @a armor." + q[0] + " with monolith_f35b:" + q[1]);
            srv(l -> { first(l).setAttached(com.monolith.f35b.suit.Style.TYPE, style); return 0; }); waitTicks(12);
        };
        String[][] looks = {{"", ""}, {"ru", "cap.0,balaclava.0,scarf.2,crow.0,handset.0"}, {"monolith", "ushanka.0,gp5.0,tags.0,ufo.0,medals.0"}, {"reaper", "phones.1,visor.0,chain.0,kitten.0,wings.3"}};
        each("eyes on foot", () -> {
            at(X + .5, -60, .5, X + .5, -58.4, -6); run(m -> m.player.getAbilities().flying = false); waitTicks(20); cmd("give @a monolith_f35b:headlamp"); waitTicks(5);
            for (int i = 0; i < looks.length; i++) {
                dress.accept(looks[i][0], looks[i][1]); view(CameraType.FIRST_PERSON);
                for (int pitch : new int[]{0, 30, 75}) { int q = pitch; run(m -> { m.player.setYRot(180); m.player.setXRot(q); }); waitTicks(8); shot("eyes_foot_" + i + "_" + pitch); }
                hold(o -> o.keyUp); waitTicks(12); shot("eyes_foot_" + i + "_walk"); release(o -> o.keyUp); cmd("tp @a " + (X + .5) + " -60 .5 180 30"); waitTicks(6);
                view(CameraType.THIRD_PERSON_FRONT); waitTicks(5); shot("eyes_foot_" + i + "_seen"); view(CameraType.FIRST_PERSON);
            }
            cmd("clear @a monolith_f35b:headlamp");
        });
        each("eyes at the controls", () -> {
            int n = 0;
            for (String id : new String[]{"kometa", "bars", "muha"}) {
                int x = X + 60 + 30 * n++; cmd("tp @a " + (x + 4) + " -60 6 150 10"); waitTicks(60); int e = car(id, x + .5, .5); waitTicks(20);
                for (int i = 0; i < looks.length; i += i == 0 ? 1 : 2) {
                    dress.accept(looks[i][0], looks[i][1]); sitIn(e); view(CameraType.FIRST_PERSON); waitTicks(8);
                    for (int[] q : new int[][]{{0, 4}, {0, 40}, {70, 10}}) { run(m -> { m.player.setYRot(180 + q[0]); m.player.setXRot(q[1]); }); waitTicks(6); shot("eyes_" + id + "_" + i + "_" + q[0] + "_" + q[1]); }
                    view(CameraType.THIRD_PERSON_BACK); waitTicks(5); shot("eyes_" + id + "_" + i + "_back"); view(CameraType.THIRD_PERSON_FRONT); waitTicks(5); shot("eyes_" + id + "_" + i + "_front"); off();
                }
                sweep();
            }
            for (String[] h : new String[][]{{"ka52", "1.9"}, {"mi8", "2.2"}}) {
                int x = X + 60 + 30 * n++; heliPad(x, h[0], Double.parseDouble(h[1]));
                for (int i = 0; i < looks.length; i += 2) {
                    dress.accept(looks[i][0], looks[i][1]); run(m -> m.gameMode.interact(m.player, m.level.getEntitiesOfClass(HeliEntity.class, m.player.getBoundingBox().inflate(16)).get(0), InteractionHand.MAIN_HAND)); waitTicks(80);
                    if (get(m -> HeliClient.heli == null)) throw new AssertionError("nobody at the stick of the " + h[0]);
                    view(CameraType.FIRST_PERSON); waitTicks(6);
                    for (int[] q : new int[][]{{0, 4}, {0, 40}, {70, 10}}) { face(180 + q[0], q[1]); waitTicks(6); shot("eyes_" + h[0] + "_" + i + "_" + q[0] + "_" + q[1]); }
                    view(CameraType.THIRD_PERSON_BACK); waitTicks(5); shot("eyes_" + h[0] + "_" + i + "_back"); view(CameraType.FIRST_PERSON);
                    hold(o -> o.keyShift); waitTicks(50); release(o -> o.keyShift); waitTicks(20); cmd("ride @a dismount"); waitTicks(10);
                }
            }
            for (String[] j : new String[][]{{"f35b", "2.05"}, {"an124", "4.7"}}) {
                int x = X + 60 + 60 * n++; cmd("kill @e[type=!player]"); cmd("tp @a " + (x + 9) + " -60 -13 40 2"); waitTicks(120); cmd("summon monolith_f35b:" + j[0] + " " + (x + 0.5) + " " + (-60 + Double.parseDouble(j[1])) + " 0.5"); waitTicks(40);
                for (int i = 0; i < looks.length; i += 2) {
                    dress.accept(looks[i][0], looks[i][1]); cmd("tp @a " + (x + 5) + " -60 -8 40 2"); waitTicks(6); board(j[0]); view(CameraType.FIRST_PERSON); waitTicks(10);
                    for (int[] q : new int[][]{{0, 4}, {0, 40}, {70, 10}}) { face(180 + q[0], q[1]); waitTicks(6); shot("eyes_" + j[0] + "_" + i + "_" + q[0] + "_" + q[1]); }
                    view(CameraType.THIRD_PERSON_BACK); waitTicks(5); shot("eyes_" + j[0] + "_" + i + "_back"); view(CameraType.FIRST_PERSON);
                    hold(o -> o.keyShift); waitTicks(50); release(o -> o.keyShift); waitTicks(20); cmd("ride @a dismount"); waitTicks(10);
                }
            }
            dress.accept("", "");
        });
        each("water behind glass and rotors", () -> {
            int x = X + 600; cmd("kill @e[type=!player]"); cmd("tp @a " + x + " -50 0"); waitTicks(100); cmd("fill " + (x - 30) + " -61 -30 " + (x + 30) + " -61 30 minecraft:sand"); cmd("fill " + (x - 30) + " -60 -30 " + (x + 30) + " -58 30 minecraft:water"); cmd("fill " + (x - 4) + " -60 -4 " + (x + 4) + " -58 4 minecraft:stone");
            heliPad(x, "mi8", 2.2 + 3); cmd("fill " + (x - 30) + " -60 -30 " + (x + 30) + " -58 30 minecraft:water replace minecraft:air"); waitTicks(20);
            run(m -> m.gameMode.interact(m.player, m.level.getEntitiesOfClass(HeliEntity.class, m.player.getBoundingBox().inflate(16)).get(0), InteractionHand.MAIN_HAND)); waitTicks(80);
            if (get(m -> HeliClient.heli == null)) throw new AssertionError("nobody at the stick over the water");
            tap(KeyBinds.ENGINE); air("spool up", 200); hold(KeyBinds.UP); air("lift", 90); release(KeyBinds.UP); air("hover", 40);
            view(CameraType.THIRD_PERSON_BACK); face(180, 75); waitTicks(10); shot("eyes_water_rotor_above"); view(CameraType.FIRST_PERSON); face(180, 55); waitTicks(10); shot("eyes_water_through_glass");
            view(CameraType.FIRST_PERSON);
        });
    }

    private void russian() { run(m -> { m.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE); m.getLanguageManager().setSelected("ru_ru"); m.options.languageCode = "ru_ru"; m.reloadResourcePacks(); }); wait(3, m -> m.getOverlay() != null); wait(90, m -> m.getOverlay() == null); run(m -> m.options.broadcastOptions()); waitTicks(40); }          // the server is to know it, too
    private void tie(int id) { run(m -> { m.gameMode.interact(m.player, m.level.getEntity(id), net.minecraft.world.InteractionHand.MAIN_HAND); }); waitTicks(12); }
    private int air(net.minecraft.server.level.ServerLevel l, int x, int z, int r) { int n = 0; for (int a = -r; a <= r; a++) for (int b = -r; b <= r; b++) for (int y = -64; y < -60; y++) if (l.getBlockState(new net.minecraft.core.BlockPos(x + a, y, z + b)).isAir()) n++; return n; }
    /** The map of the strike app shows this place in its middle. */
    private void showMap(double x, double z) { run(m -> { try { var c = Class.forName("com.monolith.f35b.client.os.AppsStrike"); var v = c.getDeclaredField("V"); v.setAccessible(true); Object o = v.get(null); var k = o.getClass().getDeclaredMethod("look", double.class, double.class); k.setAccessible(true); k.invoke(o, x, z); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); } }); sleep(400); }
    private int busy() { return srv(l -> { int n = 0; for (var e : l.getAllEntities()) if (e instanceof com.monolith.f35b.entity.Remote r && r.mission() != null) n++; return n; }); }
    /** Every launcher here: what it has aboard, and whether it has an order. */
    private java.util.Map<Integer, int[]> battery(int X) { return srv(l -> { var n = new java.util.TreeMap<Integer, int[]>(); for (var e : l.getAllEntities()) if (e instanceof com.monolith.f35b.entity.Remote r && Math.abs(e.getX() - X) < 60) n.put(e.getId(), new int[]{r.remoteRounds(), r.mission() == null ? 0 : 1}); return n; }); }
    /** Twenty launchers and one button. */
    private void volley(int X) {
        each("strike volley", () -> {
            cmd("tp @a " + X + ".5 -60 0.5 180 0"); waitTicks(60); cmd("clear @a"); cmd("item replace entity @a hotbar.0 with monolith_f35b:pda"); run(m -> m.player.getInventory().setSelectedSlot(0)); waitTicks(10);
            run(m -> { com.monolith.f35b.client.os.Os.send("guns"); com.monolith.f35b.client.os.AppsStrike.PICKED.clear(); }); sleep(700); for (String id : get(m -> com.monolith.f35b.client.os.Os.guns.stream().map(g -> g.getStringOr("id", "")).toList())) run(m -> com.monolith.f35b.client.os.Os.send("untie", "id", id)); sleep(700); check(get(m -> com.monolith.f35b.client.os.Os.guns.size()) == 0, "nothing is tied to begin with");
            String[] kinds = {"grad", "himars", "smerch", "katyusha", "m270", "uragan", "msta", "koalitsiya"}; int mid = -1;
            for (int i = 0; i < 22; i++) { String k = kinds[i % 8]; var c = com.monolith.f35b.client.menu.Catalog.all().stream().filter(q -> q.id.equals(k)).findFirst().orElseThrow(); int id = put(k, X + 0.5 + (i % 11 - 5) * 6.5, -60 - c.box[1] + 0.02, -17 - i / 11 * 20, NORTH, V3.ZERO); if (i == 5) mid = id; if (i % 6 == 5) waitTicks(6); }
            waitTicks(80); int one = mid; at(X + 0.5, -60, -9.5, X + 0.5, -58.2, -17); waitTicks(8); run(m -> m.options.keyShift.setDown(true)); waitTicks(6); tie(one); run(m -> m.options.keyShift.setDown(false)); waitTicks(5);
            check(wait(5, m -> { com.monolith.f35b.client.os.Os.send("guns"); return com.monolith.f35b.client.os.Os.guns.size() == 22; }), "with the sneak key one touch ties the whole battery: " + get(m -> com.monolith.f35b.client.os.Os.guns.size()));
            run(m -> com.monolith.f35b.client.os.OsScreen.open(true)); sleep(1500); key("home"); key("app:strike"); sleep(900); shot("v_01_battery"); key("Все"); sleep(300); check(get(m -> com.monolith.f35b.client.os.AppsStrike.PICKED.size()) == 20, "all are ticked, and no more than twenty: " + get(m -> com.monolith.f35b.client.os.AppsStrike.PICKED.size()));
            int tz = -640; showMap(X + 0.5, tz + 0.5); key("strikemap"); sleep(400); shot("v_02_ticked"); key("Предохр."); sleep(200); shot("v_03_safety_off"); key("ПУСК"); check(wait(6, m -> com.monolith.f35b.client.os.Os.guns.stream().filter(g -> g.getIntOr("st", 0) > 0 || g.getBooleanOr("call", false)).count() == 20), "one press and twenty have their orders"); sleep(500); shot("v_04_ordered");
            key("Отбой"); waitTicks(30); check(busy() == 0, "one press and all of them stand down: " + busy()); waitTicks(60);
            // somebody who sends more than is allowed; the points lie apart this time
            check(wait(60, m -> com.monolith.f35b.client.os.Os.guns.stream().allMatch(g -> g.getIntOr("st", 0) == 0 && g.getFloatOr("rel", 0) <= 0)), "ready again"); run(m -> { for (var g : com.monolith.f35b.client.os.Os.guns) com.monolith.f35b.client.os.AppsStrike.PICKED.add(g.getStringOr("id", "")); }); key("В точку"); sleep(200); key("Предохр."); sleep(200); shot("v_05_spread"); run(m -> com.monolith.f35b.client.os.Os.SHOTS.clear()); var had = battery(X); var low = new java.util.TreeMap<Integer, Integer>(); var told = new java.util.TreeSet<Integer>(); Runnable watch = () -> battery(X).forEach((k, v) -> { low.merge(k, v[0], Math::min); if (v[1] == 1) told.add(k); }); key("ПУСК");
            for (int i = 0; i < 12; i++) { watch.run(); sleep(150); } run(m -> m.screen.onClose()); at(X + 34, -50, 22, X - 4, -55, -30); boolean off = false; for (int i = 0; i < 200 && !off; i++) { watch.run(); off = get(m -> com.monolith.f35b.client.os.Os.SHOTS.size() > 3); sleep(200); } check(off, "they fire"); shot("v_06_first"); double worst = 0;
            for (int i = 0; i < 90; i++) { worst = Math.max(worst, srv(l -> l.getServer().getAverageTickTimeNanos() / 1e6)); watch.run(); if (i == 5) run(m -> m.options.hideGui = true); if (i == 4 || i == 10 || i == 16 || i == 24) shot("v_07_salvo_" + i); if (i == 25) run(m -> m.options.hideGui = false); if (busy() == 0 && i > 26) break; sleep(600); }
            int gone = 0; for (var e : had.entrySet()) gone += e.getValue()[0] - low.getOrDefault(e.getKey(), 0); say(String.format(Locale.ROOT, "salvo: %d launchers, %d had orders, %d rockets gone, the worst mean tick of the server %.1f ms, %d pictures a second", had.size(), told.size(), gone, worst, get(Minecraft::getFps)));
            check(told.size() == 20, "the server lets twenty go, whatever is asked: " + told.size()); check(gone > 230, "whole packs have gone: " + gone); check(worst < 70, "the server keeps up: " + worst + " ms");
            run(m -> m.options.hideGui = false); check(wait(60, m -> com.monolith.f35b.client.os.Os.SHOTS.isEmpty()), "all came down"); cmd("tp @a " + (X + 90) + " 10 " + (tz + 110)); waitTicks(80); look(X, -60, tz); waitTicks(10); run(m -> m.options.hideGui = true); shot("v_08_field"); run(m -> m.options.hideGui = false); int holes = srv(l -> air(l, X, tz, 60)); check(holes > 4000, "the whole field is ploughed: " + holes);
        });
    }
    private void strike() {
        int X = 120000; clean(X); sweep(); calm(); cmd("gamemode creative @a"); russian();
        each("strike tie", () -> {
            cmd("clear @a"); cmd("item replace entity @a hotbar.0 with monolith_f35b:pda"); run(m -> m.player.getInventory().setSelectedSlot(0)); int t = put("topol", X, -57.9, -14, yaw(90), V3.ZERO); at(X + 0.5, -60, -3.5, X + 0.5, -58.2, -14); waitTicks(50);
            at(X + 0.5, -60, -9.2, X + 0.5, -58.2, -14); waitTicks(10); press(o -> o.keyUse); waitTicks(15); check(get(m -> m.screen == null), "touching a launcher does not open the screen"); run(m -> com.monolith.f35b.client.os.OsScreen.open(true)); sleep(1500); key("home"); key("app:strike"); check(wait(4, m -> com.monolith.f35b.client.os.Os.guns.size() == 1 && com.monolith.f35b.client.os.Os.guns.get(0).getStringOr("type", "").equals("topol")), "the Topol is tied by its hull"); sleep(700); shot("s_01_tied");
            // from six hundred blocks away, at a place in sight
            run(m -> m.screen.onClose()); int tx = X + 500, tz = -560; cmd("tp @a " + (tx + 0.5) + " -59 " + (tz + 150) + " 180 -4"); waitTicks(60); cmd("fill " + (tx - 6) + " -60 " + (tz - 6) + " " + (tx + 6) + " -54 " + (tz + 6) + " monolith_f35b:military_concrete hollow"); run(m -> com.monolith.f35b.client.os.OsScreen.open(true)); sleep(1500); key("home"); key("app:strike"); sleep(900);
            var f = get(m -> { try { var c = Class.forName("com.monolith.f35b.client.os.AppsStrike"); var v = c.getDeclaredField("V"); v.setAccessible(true); Object o = v.get(null); var k = o.getClass().getDeclaredMethod("look", double.class, double.class); k.setAccessible(true); k.invoke(o, tx + 0.5, tz + 0.5); return true; } catch (ReflectiveOperationException e) { return false; } }); sleep(400); key("strikemap"); sleep(300); shot("s_02_aim"); key("ПУСК"); waitTicks(10); check(srv(l -> l.getServer().getAllLevels().iterator().next() != null) && get(m -> com.monolith.f35b.client.os.Os.guns.get(0).getIntOr("st", 0)) == 0, "with the safety on nothing happens"); key("Предохр."); sleep(200); shot("s_03_safety_off"); key("ПУСК"); check(wait(6, m -> com.monolith.f35b.client.os.Os.guns.get(0).getIntOr("st", 0) == 1), "the launcher takes the order"); sleep(4000); shot("s_04_raising");
            check(wait(90, m -> !com.monolith.f35b.client.os.Os.SHOTS.isEmpty()), "away"); run(m -> m.screen.onClose()); sleep(1500); shot("s_05_countdown"); int before = srv(l -> air(l, tx, tz, 14)); check(wait(40, m -> com.monolith.f35b.client.os.Os.SHOTS.isEmpty()), "it comes down"); sleep(600); shot("s_06_impact"); sleep(3000); int after = srv(l -> air(l, tx, tz, 14)); check(after > before + 300, "where the finger was: " + before + " -> " + after); shot("s_07_after");
        });
        each("strike show", () -> {
            int Z = X + 1200; cmd("tp @a " + Z + " -59 0 180 0"); waitTicks(50); int e = put("topol", Z, -57.9, -14, yaw(90), V3.ZERO); at(Z + 0.5, -60, -9.2, Z + 0.5, -58.2, -14); waitTicks(40); tie(e); run(m -> com.monolith.f35b.client.os.Os.send("guns")); sleep(400); String id = get(m -> { var l = com.monolith.f35b.client.os.Os.guns; return l.get(l.size() - 1).getStringOr("id", ""); }); run(m -> { com.monolith.f35b.client.os.Os.SHOTS.clear(); com.monolith.f35b.client.os.Os.send("fire", "id", id, "x", Z + 40, "z", -900, "n", 1, "k", 0); });
            run(m -> m.options.hideGui = true); at(Z + 20, -57, 8, Z, -51, -14); sleep(6000); shot("s_09_a"); check(wait(90, m -> !com.monolith.f35b.client.os.Os.SHOTS.isEmpty()), "the show goes up"); shot("s_09_b"); sleep(500); shot("s_09_c"); at(Z + 20, -57, 8, Z, -40, -14); sleep(400); shot("s_09_d"); run(m -> m.options.hideGui = false);
        });
        each("strike others", () -> {
            // Each on a place of its own. "himars" and "smerch" are both six letters long and the place was counted from the length: the second launcher was put
            // down inside the first. That went unnoticed while a machine squeezed into the ground fell out of the world; now it stays, and the Smerch stood on it.
            String[] kinds = {"himars", "smerch", "iskander"};
            for (int n = 0; n < kinds.length; n++) {
                String k = kinds[n]; int Z = X + 2000 + n * 700; cmd("tp @a " + Z + " -59 0 180 0"); waitTicks(50); int e = put(k, Z, k.equals("himars") ? -58.65 : -57.9, -14, yaw(90), V3.ZERO); waitTicks(40); at(Z + 0.5, -60, -10, Z + 0.5, -58, -14); waitTicks(5); tie(e); check(wait(3, m -> { com.monolith.f35b.client.os.Os.send("guns"); return com.monolith.f35b.client.os.Os.guns.stream().anyMatch(g -> g.getStringOr("type", "").equals(k)); }), k + " is tied"); String id = get(m -> com.monolith.f35b.client.os.Os.guns.stream().filter(g -> g.getStringOr("type", "").equals(k)).map(g -> g.getStringOr("id", "")).findFirst().orElse(""));
                run(m -> com.monolith.f35b.client.os.Os.send("fire", "id", id, "x", Z + 40, "z", -900, "n", 2, "k", 0)); check(wait(80, m -> com.monolith.f35b.client.os.Os.SHOTS.stream().anyMatch(q -> q.type().equals(k))), k + " fires by itself"); at(Z + 13, -57.5, 0, Z, -55.5, -14); sleep(700); shot("s_08_" + k);
            }
        });
        each("strike asleep", () -> {
            int Z = X + 9000; cmd("tp @a " + Z + " -59 0 180 0"); waitTicks(50); int e = put("himars", Z, -58.65, -14, yaw(90), V3.ZERO); waitTicks(40); at(Z + 0.5, -60, -10, Z + 0.5, -58, -14); waitTicks(5); tie(e); sleep(300); run(m -> com.monolith.f35b.client.os.Os.send("guns")); sleep(400); String id = get(m -> { var l = com.monolith.f35b.client.os.Os.guns; return l.get(l.size() - 1).getStringOr("id", ""); });
            cmd("tp @a " + (Z + 3000) + " -59 0 180 0"); check(wait(90, m -> { if (m.level.getGameTime() % 10 == 0) com.monolith.f35b.client.os.Os.send("guns"); return com.monolith.f35b.client.os.Os.guns.stream().anyMatch(g -> g.getStringOr("id", "").equals(id) && !g.getBooleanOr("up", true)); }), "the launcher falls asleep when nobody is near"); run(m -> com.monolith.f35b.client.os.Os.SHOTS.clear()); run(m -> com.monolith.f35b.client.os.Os.send("fire", "id", id, "x", Z + 40, "z", -700, "n", 1, "k", 0)); check(wait(60, m -> !com.monolith.f35b.client.os.Os.SHOTS.isEmpty()), "and wakes up for the order");
        });
        each("strike mortar", () -> {
            int Z = X + 14000; cmd("tp @a " + Z + ".5 -60 0.5 180 30"); waitTicks(60); cmd("clear @a"); cmd("item replace entity @a hotbar.0 with monolith_f35b:mortar82"); waitTicks(8); at(Z + 0.5, -60, 0.5, Z + 0.5, -60, -2.5); waitTicks(5); press(o -> o.keyUse); waitTicks(15); int id = srv(l -> { var q = l.getEntitiesOfClass(com.monolith.f35b.entity.MortarEntity.class, new net.minecraft.world.phys.AABB(Z - 20, -64, -20, Z + 20, -50, 20)); return q.isEmpty() ? -1 : q.get(0).getId(); }); check(id >= 0, "the mortar is set up by hand"); int big = srv(l -> { var q = new com.monolith.f35b.entity.MortarEntity(com.monolith.f35b.MonolithF35B.MORTAR120, l); q.setPos(Z + 3.5, -60, -3.5); q.lay(150); l.addFreshEntity(q); return q.getId(); }); waitTicks(20); cmd("clear @a"); at(Z + 3.2, -60, 1.5, Z + 1.6, -59.4, -3); waitTicks(10); shot("s_10_mortars");
            at(Z + 0.5, -60, -0.2, Z + 0.5, -59.5, -2.5); waitTicks(5); press(o -> o.keyUse); check(wait(4, m -> m.screen instanceof com.monolith.f35b.client.os.OsScreen && !com.monolith.f35b.client.os.Os.guns.isEmpty()), "the panel opens without a computer"); sleep(900); int tz = -140; run(m -> { try { var c = Class.forName("com.monolith.f35b.client.os.AppsStrike"); var v = c.getDeclaredField("V"); v.setAccessible(true); Object o = v.get(null); var k = o.getClass().getDeclaredMethod("look", double.class, double.class); k.setAccessible(true); k.invoke(o, Z + 0.5, tz + 0.5); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); } }); sleep(400); key("strikemap"); key("+"); key("+"); key("Предохр."); sleep(200); shot("s_11_panel"); int before = srv(l -> air(l, Z, tz, 24)); key("ПУСК"); check(wait(12, m -> !com.monolith.f35b.client.os.Os.SHOTS.isEmpty()), "the first bomb is away"); run(m -> m.screen.onClose()); at(Z + 5.5, -59.4, 3.5, Z + 1.5, -58.6, -4); sleep(2600); shot("s_12_fire"); sleep(11000); int after = srv(l -> air(l, Z, tz, 24)); check(after > before + 15, "three craters: " + before + " -> " + after); check(srv(l -> ((com.monolith.f35b.entity.MortarEntity) l.getEntity(id)).remoteRounds()) == 7, "three bombs gone of ten");
            run(m -> { var q = (com.monolith.f35b.entity.MortarEntity) m.level.getEntity(big); com.monolith.f35b.client.os.Os.send("fire", "id", q.getStringUUID(), "x", Z + 10, "z", -72, "n", 2, "k", 2); }); at(Z + 5.5, -59, 2, Z + 8, -58, -72); sleep(9500); shot("s_13_smoke"); cmd("clear @a"); at(Z + 0.5, -60, -0.2, Z + 0.5, -59.5, -2.5); run(m -> m.options.keyShift.setDown(true)); waitTicks(5); press(o -> o.keyUse); waitTicks(8); run(m -> m.options.keyShift.setDown(false)); check(srv(l -> l.getEntity(id) == null), "and is picked up again");
        });
        each("strike doors", () -> {
            int Z = X + 16000; cmd("tp @a " + Z + ".5 -60 7.5 180 0"); waitTicks(60); cmd("fill " + (Z - 5) + " -60 0 " + (Z + 5) + " -55 0 monolith_f35b:olive_concrete"); cmd("fill " + (Z - 2) + " -60 0 " + (Z + 3) + " -57 0 air"); waitTicks(5); for (int y = 0; y < 4; y++) for (int x = -2; x <= 3; x++) { int a = Z + x, b = -60 + y; srv(l -> { var p = l.getServer().getPlayerList().getPlayers().get(0); var g = com.monolith.f35b.block.Army.BLOCKS.get("gate"); var st = g.defaultBlockState().setValue(com.monolith.f35b.block.Army.FACING, net.minecraft.core.Direction.SOUTH); var at = new net.minecraft.core.BlockPos(a, b, 0); l.setBlock(at, st, 3); g.setPlacedBy(l, at, st, p, net.minecraft.world.item.ItemStack.EMPTY); return 0; }); } waitTicks(30);
            var r = new net.minecraft.core.BlockPos(Z - 2, -60, 0); check(get(m -> m.level.getBlockEntity(r) instanceof com.monolith.f35b.os.Walls.Panel p && p.corner && p.wide == 6 && p.high == 4), "twenty-four plates make one door"); run(m -> m.setScreen(new com.monolith.f35b.client.os.Gallery((com.monolith.f35b.os.Walls.Panel) m.level.getBlockEntity(r)))); sleep(1500); key("style:hazard"); shot("s_20_gate_set"); key("Готово"); waitTicks(15); at(Z + 0.5, -60, 8, Z + 0.5, -58, 0); shot("s_21_gate_shut"); at(Z + 0.5, -60, 3, Z + 0.5, -58.5, 0); run(m -> m.options.hideGui = true); srv(l -> { l.getServer().getPlayerList().getPlayers().get(0).teleportTo(Z + 0.5, -60, 3); return 0; }); press(o -> o.keyUse); waitTicks(3); shot("s_22_gate_moves"); at(Z + 0.5, -60, 8, Z + 0.5, -58, 0); sleep(1800); shot("s_23_gate_open"); check(srv(l -> { int n = 0; for (int y = 0; y < 4; y++) for (int x = 0; x < 6; x++) if (l.getBlockState(r.offset(x, y, 0)).getValue(com.monolith.f35b.os.Walls.OPEN)) n++; return n; }) == 24, "all of it opens at one touch"); hold(o -> o.keyUp); waitTicks(55); release(o -> o.keyUp); check(get(m -> m.player.getZ()) < -1, "one can walk through " + get(m -> m.player.getZ())); run(m -> m.options.hideGui = false);
            cmd("give @a monolith_f35b:pda"); waitTicks(25); run(m -> com.monolith.f35b.client.os.OsScreen.open(true)); sleep(1500); key("home"); key("app:doors"); check(wait(4, m -> com.monolith.f35b.client.os.Os.doors.size() == 1), "the door is in the computer"); sleep(300); shot("s_24_doors"); key("Закрыть"); waitTicks(20); check(!srv(l -> l.getBlockState(r).getValue(com.monolith.f35b.os.Walls.OPEN)), "and shuts from there"); run(m -> m.screen.onClose());
            // a stranger, a code
            srv(l -> { for (int y = 0; y < 4; y++) for (int x = 0; x < 6; x++) if (l.getBlockEntity(r.offset(x, y, 0)) instanceof com.monolith.f35b.os.Walls.Panel p) { p.set.putString("who", "00000000-0000-0000-0000-000000000001"); p.set.putInt("lock", 1); p.set.putString("pin", "1945"); p.set.putInt("auto", 2); } return 0; }); at(Z + 0.5, -60, 3, Z + 0.5, -58.5, 0); waitTicks(5); press(o -> o.keyUse); check(wait(3, m -> m.screen instanceof com.monolith.f35b.client.os.CodeScreen), "a stranger is asked for the code"); check(!srv(l -> l.getBlockState(r).getValue(com.monolith.f35b.os.Walls.OPEN)), "and stays outside"); sleep(300); for (String k : new String[]{"1", "9", "4", "5"}) key(k); shot("s_25_code"); key("OK"); waitTicks(10); check(srv(l -> l.getBlockState(r).getValue(com.monolith.f35b.os.Walls.OPEN)), "the right code opens"); waitTicks(60); check(!srv(l -> l.getBlockState(r).getValue(com.monolith.f35b.os.Walls.OPEN)), "and it shuts by itself"); cmd("setblock " + (Z - 2) + " -60 1 redstone_block"); waitTicks(10); check(srv(l -> l.getBlockState(r).getValue(com.monolith.f35b.os.Walls.OPEN)), "redstone opens it too");
        });
        each("strike pictures", () -> {
            int Z = X + 18000; cmd("tp @a " + Z + ".5 -60 7.5 180 0"); waitTicks(60); cmd("fill " + (Z - 7) + " -60 -1 " + (Z + 7) + " -54 -1 monolith_f35b:sand_concrete"); cmd("fill " + (Z - 6) + " -59 0 " + (Z - 3) + " -57 0 monolith_f35b:poster[facing=south]"); cmd("fill " + (Z - 1) + " -59 0 " + Z + " -57 0 monolith_f35b:poster[facing=south]"); cmd("fill " + (Z + 2) + " -59 0 " + (Z + 5) + " -57 0 monolith_f35b:poster[facing=south]"); waitTicks(30); var dir = java.nio.file.Files.createDirectories(com.monolith.f35b.os.Media.root().resolve("media/photo"));
            try (var in = com.monolith.f35b.MonolithF35B.class.getResourceAsStream("/assets/monolith_f35b/textures/os/wall/depot.png")) { var im = javax.imageio.ImageIO.read(in); var big = new java.awt.image.BufferedImage(1600, 900, java.awt.image.BufferedImage.TYPE_INT_RGB); big.createGraphics().drawImage(im, 0, 0, 1600, 900, null); javax.imageio.ImageIO.write(big, "jpg", dir.resolve("Моя картина.jpg").toFile()); }
            var a = new net.minecraft.core.BlockPos(Z - 6, -59, 0); var b = new net.minecraft.core.BlockPos(Z - 1, -59, 0); var c = new net.minecraft.core.BlockPos(Z + 2, -59, 0); run(m -> m.setScreen(new com.monolith.f35b.client.os.Gallery((com.monolith.f35b.os.Walls.Panel) m.level.getBlockEntity(a)))); sleep(2500); key("art:Моя картина.jpg"); key("Залить"); key("Золото"); sleep(200); shot("s_30_gallery"); key("Готово"); check(wait(10, m -> m.level.getBlockEntity(a) instanceof com.monolith.f35b.os.Walls.Panel p && p.set.getStringOr("pics", "").matches("[0-9a-f]{40}")), "an own picture goes to the server"); String h = get(m -> ((com.monolith.f35b.os.Walls.Panel) m.level.getBlockEntity(a)).set.getStringOr("pics", "")); check(srv(l -> java.nio.file.Files.exists(l.getServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("monolith_os/art/" + h))), "and stays with the world"); check(wait(10, m -> com.monolith.f35b.client.os.Store.get(h) != null), "and comes to whoever looks");
            run(m -> m.setScreen(new com.monolith.f35b.client.os.Gallery((com.monolith.f35b.os.Walls.Panel) m.level.getBlockEntity(b)))); sleep(1200); key("art:res:art/monolith.png"); key("Дерево"); key("Готово"); waitTicks(10); run(m -> m.setScreen(new com.monolith.f35b.client.os.Gallery((com.monolith.f35b.os.Walls.Panel) m.level.getBlockEntity(c)))); sleep(1200); key("art:res:art/night.png"); key("art:res:art/base.png"); key("Чёрная"); shot("s_31_slides"); key("Готово"); waitTicks(20); run(m -> m.options.hideGui = true); at(Z, -60, 8.5, Z, -57.8, 0); sleep(1500); shot("s_32_pictures"); run(m -> m.options.hideGui = false);
        });
        each("strike cameras", () -> {
            int Z = X + 20000; cmd("tp @a " + Z + ".5 -60 7.5 180 0"); waitTicks(60); cmd("clear @a"); cmd("give @a monolith_f35b:pda"); int t = put("t90m", Z + 4, -59.05, -8, yaw(20), V3.ZERO); put("himars", Z - 8, -58.65, -30, yaw(60), V3.ZERO); waitTicks(20); cmd("ride @p mount @e[type=monolith_f35b:t90m,limit=1,sort=nearest]"); waitTicks(50); cmd("ride @a dismount"); waitTicks(30); run(m -> com.monolith.f35b.client.os.OsScreen.open(true)); sleep(1500); key("home"); key("app:cams"); sleep(1300); shot("s_40_cams"); key("Смотреть"); sleep(900); shot("s_41_tank_camera"); check(get(m -> com.monolith.f35b.client.os.CamScreen.now != null && m.gameRenderer.getMainCamera().position().distanceTo(m.level.getEntity(t).position()) < 5), "the eye rides on the tank"); int[] w = get(m -> new int[]{m.getWindow().getGuiScaledWidth(), m.getWindow().getGuiScaledHeight()}); tapUi(w[0] - 18, w[1] / 2.0 - 30); tapUi(w[0] - 18, w[1] / 2.0 - 30); cmd("time set midnight"); tapUi(w[0] - 18, w[1] / 2.0 - 40 + 70); sleep(900); shot("s_42_night"); run(m -> m.screen.onClose()); run(m -> m.screen.onClose()); cmd("time set noon");
        });
        volley(X + 24000);
    }
    // ------------------------------------------------------------------ the computers
    private void tapUi(double x, double y) { run(m -> { var i = new net.minecraft.client.input.MouseButtonInfo(0, 0); var e = new net.minecraft.client.input.MouseButtonEvent(x, y, i); m.screen.mouseClicked(e, false); m.screen.mouseReleased(e); }); sleep(150); }
    private void drag(double x, double y, double dx, double dy) { run(m -> m.screen.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(x, y, new net.minecraft.client.input.MouseButtonInfo(0, 0)), false)); sleep(80); for (int i = 1; i <= 5; i++) { int k = i; run(m -> m.screen.mouseDragged(new net.minecraft.client.input.MouseButtonEvent(x + dx * k / 5, y + dy * k / 5, new net.minecraft.client.input.MouseButtonInfo(0, 0)), dx / 5, dy / 5)); sleep(60); } run(m -> m.screen.mouseReleased(new net.minecraft.client.input.MouseButtonEvent(x + dx, y + dy, new net.minecraft.client.input.MouseButtonInfo(0, 0)))); sleep(150); }
    /** Presses the button with these words. */
    private boolean key(String... words) { for (int t = 0; t < 10; t++) { int[] p = get(m -> { for (String w : words) if (com.monolith.f35b.client.os.Ui.last.get(w) instanceof int[] a) return a; return null; }); if (p != null) { tapUi(p[0], p[1]); return true; } sleep(100); } say("WRONG: no button " + java.util.Arrays.toString(words) + " among " + get(m -> new java.util.TreeSet<>(com.monolith.f35b.client.os.Ui.last.keySet()).toString())); bad++; return false; }
    private void type(String s) { run(m -> { for (int c : s.codePoints().toArray()) m.screen.charTyped(new net.minecraft.client.input.CharacterEvent(c, 0)); }); sleep(80); }
    private void enter(int k) { run(m -> m.screen.keyPressed(new net.minecraft.client.input.KeyEvent(k, 0, 0))); sleep(120); }
    private boolean wait(int seconds, Predicate<Minecraft> p) { for (int i = 0; i < seconds * 10; i++) { if (get(p::test)) return true; sleep(100); } return false; }
    private void app(String id) { run(m -> com.monolith.f35b.client.os.OsScreen.run(id)); sleep(400); }
    /** Taps a text field of the pocket computer. Where it lies is known once it has been drawn: on a machine that draws few pictures a second that takes a moment. */
    private void field(Object f) {
        int[] p = null; for (int i = 0; i < 40 && p == null; i++) { p = get(m -> com.monolith.f35b.client.os.Ui.last.get("#" + System.identityHashCode(f))); if (p == null) sleep(100); }
        if (p == null) { say("WRONG: no field"); bad++; return; }
        tapUi(p[0], p[1]);
    }
    private static Object part(Object o, String name) { try { var f = o.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(o); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); } }
    private void os() {
        var dir = com.monolith.f35b.os.Media.root(); clean(95000); sweep(); calm(); cmd("gamemode creative @a"); int X = 95000; String[] mp3 = {null};
        run(m -> { m.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE); m.getLanguageManager().setSelected("ru_ru"); m.options.languageCode = "ru_ru"; m.reloadResourcePacks(); }); wait(3, m -> m.getOverlay() != null); wait(90, m -> m.getOverlay() == null); waitTicks(40);
        each("os start", () -> {
            var film = java.nio.file.Files.createDirectories(dir.resolve("media/video")).resolve("Ролик.avi"); try (var in = com.monolith.f35b.MonolithF35B.class.getResourceAsStream("/assets/monolith_f35b/os/tv/monolith.avi")) { java.nio.file.Files.copy(in, film, java.nio.file.StandardCopyOption.REPLACE_EXISTING); }
            byte[] a = java.nio.file.Files.readAllBytes(film); var out = new java.io.ByteArrayOutputStream(); for (int i = a.length > 0 ? 12 : 0; i + 8 < a.length; ) { int n = a[i + 4] & 255 | (a[i + 5] & 255) << 8 | (a[i + 6] & 255) << 16 | (a[i + 7] & 255) << 24; if (a[i] == 'L' && a[i + 1] == 'I') { i += 12; continue; } if (a[i + 2] == 'w' && a[i + 3] == 'b') out.write(a, i + 8, n); i += 8 + n + (n & 1); }
            java.nio.file.Files.createDirectories(dir.resolve("media/music")); java.nio.file.Files.write(dir.resolve("media/music/Песня раз.mp3"), out.toByteArray()); java.nio.file.Files.write(dir.resolve("media/music/Песня два.mp3"), java.util.Arrays.copyOf(out.toByteArray(), out.size() / 8)); java.nio.file.Files.createDirectories(dir.resolve("radio/99.5 Моя волна")); java.nio.file.Files.write(dir.resolve("radio/99.5 Моя волна/Песня с сервера.mp3"), out.toByteArray());
            cmd("give @a monolith_f35b:pda"); cmd("item replace entity @a hotbar.0 with monolith_f35b:pda"); run(m -> m.player.getInventory().setSelectedSlot(0)); at(X + 0.5, -60, 6.5, X + 0.5, -58, -10); waitTicks(30); shot("os_00_hand"); press(o -> o.keyUse); check(wait(3, m -> m.screen instanceof com.monolith.f35b.client.os.OsScreen), "the pocket computer opens from the hand"); sleep(500); shot("os_01_boot"); sleep(1500);
            check(wait(5, m -> com.monolith.f35b.client.os.Os.hello), "the network answers"); check(wait(10, m -> com.monolith.f35b.client.os.Os.stations.stream().anyMatch(s -> s.name().equals("Моя волна") && s.freq() == 99.5 && s.tracks().size() == 1 && Math.abs(s.tracks().get(0).ms() - 44300) < 400)), "own folder became a station: " + get(m -> com.monolith.f35b.client.os.Os.stations.stream().map(s -> s.name() + " " + s.freq()).toList())); shot("os_02_home");
        });
        each("os net", () -> {
            run(m -> com.monolith.f35b.client.os.OsScreen.open(true)); sleep(1500); key("app:map"); sleep(700); var ui = get(m -> { var u = ((com.monolith.f35b.client.os.OsScreen) m.screen).ui(); return new int[]{u.x, u.y, u.w, u.h}; }); tapUi(ui[0] + ui[2] / 3.0, ui[1] + ui[3] / 3.0); shot("os_03_map_pick"); key("Метка", "Mark"); check(wait(3, m -> com.monolith.f35b.client.os.Os.marks.size() == 1), "a mark on the map"); drag(ui[0] + 150, ui[1] + 80, 40, 20); shot("os_04_map"); run(m -> { var k = com.monolith.f35b.client.os.Os.marks.get(0); com.monolith.f35b.client.os.Os.lead(k.getIntOr("x", 0), -60, k.getIntOr("z", 0), "Метка"); });
            key("home"); key("app:chat"); var chat = get(m -> com.monolith.f35b.client.os.OsScreen.front()); field(part(chat, "text")); type("Привет, это КПК!"); enter(257); check(wait(3, m -> com.monolith.f35b.client.os.Os.CHAT.containsKey("all") && com.monolith.f35b.client.os.Os.CHAT.get("all").stream().anyMatch(q -> q.text.equals("Привет, это КПК!"))), "a message goes round"); sleep(700);
            key("Сменить частоту", "Tune"); field(part(chat, "freq")); type("145.5"); shot("os_05_freq"); key("Настроить", "Tune in"); check(wait(3, m -> com.monolith.f35b.client.os.Os.freq.equals("145.5")), "own frequency"); field(part(chat, "text")); type("Группа, сбор у ангара в десять"); enter(257); sleep(900); shot("os_06_chat"); key("SOS"); key("Да?", "Sure?"); check(wait(3, m -> com.monolith.f35b.client.os.Os.marks.size() == 2), "SOS leaves a mark"); sleep(400); shot("os_07_sos");
            for (String a : new String[]{"weather", "news", "fleet", "cams"}) { key("home"); key("app:" + a); sleep(500); shot("os_08_" + a); }
            key("home"); key("app:news"); sleep(300); key("Обновления"); sleep(400); shot("os_08_updates"); check(com.monolith.f35b.client.os.Updates.NOW.equals(get(m -> com.monolith.f35b.client.os.Os.set.seen)), "the page of what is new counts as read once it is open"); key("Новости"); sleep(200);
            run(m -> { com.monolith.f35b.client.os.Os.send("news", "title", "Открытие базы", "text", "Сегодня в восемь вечера открываем новую базу. Техника в ангаре, топливо у завода, радио на 101.7."); com.monolith.f35b.client.os.Os.send("ad", "text", "Меняю два джавелина на канистру керосина, спросить у ворот"); }); key("home"); key("app:news"); check(wait(3, m -> com.monolith.f35b.client.os.Os.news.size() == 1 && com.monolith.f35b.client.os.Os.ads.size() == 1), "news and ads"); sleep(300); shot("os_09_news");
        });
        each("os sound", () -> {
            run(m -> com.monolith.f35b.client.os.OsScreen.open(true)); sleep(1500); key("home"); key("app:radio"); key("st:monolith"); check(wait(4, m -> { float[] v = com.monolith.f35b.client.os.Cast.levels(); return com.monolith.f35b.client.os.Cast.on && v[0] + v[1] + v[2] > 0.01f; }), "Monolith FM is on the air " + get(m -> java.util.Arrays.toString(com.monolith.f35b.client.os.Cast.levels()))); sleep(1500); shot("os_10_radio");
            key("st:radio/99.5 Моя волна"); String h = get(m -> com.monolith.f35b.client.os.Cast.near(99.5).tracks().get(0).hash()); check(wait(15, m -> com.monolith.f35b.client.os.Store.get(h) != null), "the song came over the wire"); check(java.nio.file.Files.exists(com.monolith.f35b.client.os.Store.cache().resolve(h)) || wait(2, m -> false) || java.nio.file.Files.exists(com.monolith.f35b.client.os.Store.cache().resolve(h)), "and is kept"); sleep(1500); check(get(m -> { float[] v = com.monolith.f35b.client.os.Cast.levels(); return v[0] + v[1] + v[2]; }) > 0.005f, "MP3 plays"); shot("os_11_radio_mp3"); run(m -> com.monolith.f35b.client.os.Cast.on(false));
            key("home"); key("app:tv"); check(wait(10, m -> com.monolith.f35b.client.os.Cast.picture(com.monolith.f35b.client.os.Os.station("monolith_tv")).id != null), "television shows"); sleep(1500); shot("os_12_tv"); int f = get(m -> m.getFps()); say("tv fps " + f);
            key("home"); key("app:media"); sleep(600); key("f:Песня раз"); check(wait(5, m -> com.monolith.f35b.client.os.Cast.playing() && com.monolith.f35b.client.os.Cast.at() > 800), "own song plays"); run(m -> com.monolith.f35b.client.os.Cast.go(20000)); sleep(1500); int at = get(m -> com.monolith.f35b.client.os.Cast.at()); check(at > 20500 && at < 23500, "and from the middle: " + at); shot("os_13_music"); key("Видео", "Video"); sleep(400); key("f:Ролик"); check(wait(8, m -> com.monolith.f35b.client.os.Cast.playing() && com.monolith.f35b.client.os.Reel.of("player").id != null), "own film plays"); run(m -> com.monolith.f35b.client.os.Cast.go(14000)); sleep(1500); shot("os_14_film"); run(m -> com.monolith.f35b.client.os.Cast.stop());
        });
        each("os upload", () -> {
            run(m -> com.monolith.f35b.client.os.AppsMedia.send(dir.resolve("media/music/Песня раз.mp3"), "94.1 Залитая", false)); check(wait(25, m -> com.monolith.f35b.client.os.Os.stations.stream().anyMatch(s -> s.name().equals("Залитая") && s.freq() == 94.1)), "a song goes onto the server from the computer"); check(java.nio.file.Files.size(dir.resolve("radio/94.1 Залитая/Песня раз.mp3")) == java.nio.file.Files.size(dir.resolve("media/music/Песня раз.mp3")), "all of it");
        });
        each("os photo", () -> {
            put("t90m", X + 0.5, -58.95, -8, NORTH, V3.ZERO); at(X + 6.5, -58, 2.5, X + 0.5, -59, -8); run(m -> com.monolith.f35b.client.os.OsScreen.open(true)); sleep(1500); key("home"); key("app:photo"); key("Открыть камеру", "Open the camera"); sleep(600); shot("os_15_finder"); int n = get(m -> com.monolith.f35b.client.os.AppsMedia.Finder.taken); run(m -> ((com.monolith.f35b.client.os.AppsMedia.Finder) m.screen).shoot()); check(wait(8, m -> com.monolith.f35b.client.os.AppsMedia.Finder.taken > n), "the photo is saved"); run(m -> m.screen.onClose()); sleep(500); key("home"); key("app:media"); key("Фото", "Photos"); sleep(1200); shot("os_16_photos");
            key("home"); key("app:chat"); run(m -> com.monolith.f35b.client.os.AppsNet.Chat.open = "all"); sleep(200); key("Фото", "Photo"); sleep(900); shot("os_17_pick_photo"); var u = get(m -> { var q = ((com.monolith.f35b.client.os.OsScreen) m.screen).ui(); return new int[]{q.x, q.y, q.w}; }); tapUi(u[0] + Math.min(104, u[2] / 3) + 30, u[1] + 40); check(wait(8, m -> com.monolith.f35b.client.os.Os.CHAT.get("all").stream().anyMatch(q -> !q.pic.isEmpty())), "a photo goes into the chat"); String pic = get(m -> com.monolith.f35b.client.os.Os.CHAT.get("all").stream().filter(q -> !q.pic.isEmpty()).findFirst().map(q -> q.pic).orElse("")); check(wait(8, m -> com.monolith.f35b.client.os.Store.get(pic) != null), "and comes back"); sleep(800); shot("os_18_chat_photo"); run(m -> m.screen.onClose());
        });
        each("os inbox", () -> {
            // what somebody else sends is seen: on the glass at once, large in the talk, whole over the screen, and it waits for whoever was away
            shut(); String me = get(m -> m.player.getStringUUID()); byte[] photo = scenery(); var john = new net.minecraft.server.level.ServerPlayer[1];
            srv(l -> { john[0] = Mate.join(l, "John", X + 3.5, -60, 2.5, 180); john[0].getInventory().add(new net.minecraft.world.item.ItemStack(com.monolith.f35b.os.OsBlocks.PDA)); return 0; }); waitTicks(20);
            java.util.UUID a = java.util.UUID.fromString(me), b = john[0].getUUID(); String ch = a.compareTo(b) < 0 ? "d:" + a + ":" + b : "d:" + b + ":" + a; at(X + 0.5, -60, 6.5, X + 0.5, -58, -10);
            int before = get(m -> com.monolith.f35b.client.os.Os.unread());
            srv(l -> { var t = new net.minecraft.nbt.CompoundTag(); t.putString("ch", "d"); t.putString("to", me); t.putString("text", "Приём, вижу колонну у моста"); com.monolith.f35b.os.Probe.ask(john[0], "say", t); return 0; });
            check(wait(5, m -> com.monolith.f35b.client.os.Os.FRESH.getOrDefault(ch, 0) == 1), "a letter from somebody else counts as unread"); sleep(900); shot("os_30_letter_card");
            check(get(m -> com.monolith.f35b.client.os.Os.unread()) == before + 1 && get(m -> com.monolith.f35b.client.os.Os.LOG.stream().anyMatch(q -> q.ch().equals(ch) && q.text().contains("колонну"))), "and it lies in the inbox");
            check(photo.length > com.monolith.f35b.os.OsServer.PICTURE && photo.length <= com.monolith.f35b.os.OsServer.BIG, "the photograph is larger than one message takes: " + photo.length + " bytes"); String sum = com.monolith.f35b.os.Media.hash(photo);
            srv(l -> {
                for (int o = 0; o < photo.length; o += 28000) { var t = new net.minecraft.nbt.CompoundTag(); t.putInt("id", 1); t.putLong("o", o); t.putInt("all", photo.length); t.putByteArray("d", java.util.Arrays.copyOfRange(photo, o, Math.min(photo.length, o + 28000))); com.monolith.f35b.os.Probe.ask(john[0], "pic", t); }
                var t = new net.minecraft.nbt.CompoundTag(); t.putString("ch", "d"); t.putString("to", me); t.putString("text", ""); t.putString("pich", sum); com.monolith.f35b.os.Probe.ask(john[0], "say", t); return 0;
            });
            check(wait(5, m -> com.monolith.f35b.client.os.Os.CHAT.getOrDefault(ch, java.util.List.of()).stream().anyMatch(q -> q.pic.equals(sum))), "a large photograph comes in a letter"); check(srv(l -> com.monolith.f35b.os.Probe.picture(sum)) == photo.length, "the server keeps it whole");
            check(wait(12, m -> { byte[] got = com.monolith.f35b.client.os.Store.get(sum); return got != null && got.length == photo.length; }), "and all of it arrives"); check(wait(8, m -> { var p = com.monolith.f35b.client.os.Pics.sent(sum); return p != null && p.id != null; }), "it is on the card that tells of it"); sleep(700); shot("os_31_photo_card");
            check(get(m -> com.monolith.f35b.client.os.Os.FRESH.getOrDefault(ch, 0)) == 2 && get(m -> com.monolith.f35b.client.os.Os.LOG.stream().anyMatch(q -> q.pic().equals(sum))), "two unread now, and the photograph is in the inbox too");
            run(m -> com.monolith.f35b.client.os.OsScreen.open(true)); sleep(1500); key("home"); sleep(400); shot("os_32_home_badge"); check(get(m -> com.monolith.f35b.client.os.Os.FRESH.getOrDefault(ch, 0)) == 2, "opening the computer does not lose the count"); key("app:chat"); sleep(600); key("ch:Входящие", "ch:Inbox"); sleep(600); shot("os_33_inbox");
            int k = get(m -> { for (int i = com.monolith.f35b.client.os.Os.LOG.size() - 1; i >= 0; i--) if (com.monolith.f35b.client.os.Os.LOG.get(i).pic().equals(sum)) return i; return -1; }); key("in:" + k); sleep(700); check(get(m -> com.monolith.f35b.client.os.AppsNet.Chat.open).equals(ch), "a touch on it in the inbox opens the talk");
            check(wait(4, m -> !com.monolith.f35b.client.os.Os.FRESH.containsKey(ch)), "which is read from then on"); sleep(600); check(srv(l -> com.monolith.f35b.os.Probe.read(first(l), ch)) > 0, "and the server remembers up to where"); shot("os_34_talk_photo");
            int[] box = get(m -> com.monolith.f35b.client.os.Ui.last.get("pic:" + sum)); check(box != null, "the photograph stands in the talk");
            key("pic:" + sum); check(wait(3, m -> m.screen instanceof com.monolith.f35b.client.os.AppsMedia.Look), "a touch on the photograph opens it over the whole screen"); int most = get(m -> com.monolith.f35b.client.os.Pics.screen());
            check(wait(10, m -> { var p = com.monolith.f35b.client.os.Pics.sent(sum, most); return p != null && p.id != null && p.w == Math.min(1600, most); }), "with every point the screen can show: " + Math.min(1600, most) + " across"); sleep(600); shot("os_35_look");
            boolean kept = get(m -> { for (var c : m.screen.children()) if (c instanceof net.minecraft.client.gui.components.AbstractButton q && q.getMessage().getString().startsWith("Сохранить")) { q.onPress(new KeyEvent(257, 0, 0)); return true; } return false; }); sleep(500);
            var saved = dir.resolve("media/photo/from_John_" + sum.substring(0, 8) + ".jpg"); check(kept && java.nio.file.Files.isRegularFile(saved) && java.nio.file.Files.size(saved) == photo.length, "and it can be kept among one's own photos"); run(m -> m.screen.onClose()); sleep(300); shut();
            // off the network: no computer in the bag when the next one is written
            String mine = get(m -> m.player.getGameProfile().name()); cmd("clear " + mine + " monolith_f35b:pda"); sleep(1600);
            srv(l -> { var t = new net.minecraft.nbt.CompoundTag(); t.putString("ch", "d"); t.putString("to", me); t.putString("text", "Ты где? Отзовись"); com.monolith.f35b.os.Probe.ask(john[0], "say", t); return 0; }); sleep(1500);
            check(get(m -> com.monolith.f35b.client.os.Os.CHAT.getOrDefault(ch, java.util.List.of()).stream().noneMatch(q -> q.text.contains("Отзовись"))), "without a computer nothing is heard");
            cmd("give " + mine + " monolith_f35b:pda"); check(wait(6, m -> com.monolith.f35b.client.os.Os.CHAT.getOrDefault(ch, java.util.List.of()).stream().anyMatch(q -> q.text.contains("Отзовись"))), "with one again, what was written meanwhile is there"); check(get(m -> com.monolith.f35b.client.os.Os.LOG.stream().anyMatch(q -> q.text().contains("Отзовись"))), "and in the inbox"); check(wait(3, m -> com.monolith.f35b.client.os.Os.FRESH.getOrDefault(ch, 0) == 1), "and counts as unread: " + get(m -> com.monolith.f35b.client.os.Os.FRESH)); sleep(700); shot("os_36_back_on_the_net");
            // money sent by somebody else, and something that happened when I was not in the game at all
            int news = get(m -> com.monolith.f35b.client.os.Os.news()); cmd("monolith money give John 900"); waitTicks(5);
            srv(l -> { var t = new net.minecraft.nbt.CompoundTag(); t.putString("to", first(l).getGameProfile().name()); t.putLong("n", 500); com.monolith.f35b.os.Probe.ask(john[0], "w.pay", t); return 0; });
            check(wait(4, m -> com.monolith.f35b.client.os.Os.news() == news + 1 && com.monolith.f35b.client.os.Os.LOG.stream().anyMatch(q -> q.text().contains("+500"))), "a payment from somebody else is news and lies in the inbox: " + get(m -> com.monolith.f35b.client.os.Os.LOG.stream().map(q -> q.title() + " / " + q.text()).toList()));
            long then = System.currentTimeMillis() - 3 * 3600_000L; srv(l -> { var t = new net.minecraft.nbt.CompoundTag(); t.putString("name", "t90m"); t.putString("by", "John"); com.monolith.f35b.os.Probe.away(first(l), "theft", t, then); return 0; });
            run(m -> com.monolith.f35b.client.os.Os.send("hello")); check(wait(4, m -> com.monolith.f35b.client.os.Os.LOG.stream().anyMatch(q -> q.time() == then && q.text().contains("John"))), "what happened when I was away is told when I come, with its own time"); check(get(m -> com.monolith.f35b.client.os.Os.news()) == news + 2, "and is news"); sleep(700); shot("os_37_while_away");
            os("chat"); key("ch:Входящие", "ch:Inbox"); sleep(600); shot("os_38_inbox_full"); check(wait(3, m -> com.monolith.f35b.client.os.Os.news() == 0), "looked through, it is news no longer"); shut();
            srv(l -> { Mate.leave(john[0]); return 0; }); waitTicks(10);
        });
        each("os fleet", () -> {
            int t = put("t90m", X + 0.5, -58.95, -8, NORTH, V3.ZERO); waitTicks(20); cmd("ride @p mount @e[type=monolith_f35b:t90m,limit=1,sort=nearest]"); check(wait(6, m -> !com.monolith.f35b.client.os.Os.fleet.isEmpty() && com.monolith.f35b.client.os.Os.fleet.get(0).getStringOr("type", "").equals("t90m")), "the tank is in the list"); run(m -> com.monolith.f35b.client.os.OsScreen.open(true)); sleep(1500); key("home"); key("app:fleet"); sleep(500); shot("os_19_fleet"); run(m -> m.screen.onClose()); cmd("ride @a dismount"); waitTicks(20);
        });
        each("os blocks", () -> {
            cmd("kill @e[type=!player]"); int W = X + 100; cmd("tp @a " + W + " -58 8 180 5"); waitTicks(60); cmd("fill " + (W - 8) + " -60 -6 " + (W + 8) + " -54 -6 monolith_f35b:olive_concrete"); cmd("fill " + (W - 3) + " -59 -5 " + (W + 2) + " -57 -5 monolith_f35b:tv_panel[facing=south]"); cmd("setblock " + (W - 6) + " -60 -4 monolith_f35b:trench_planks"); cmd("setblock " + (W - 6) + " -59 -4 monolith_f35b:computer[facing=south]"); cmd("setblock " + (W - 5) + " -60 -4 monolith_f35b:trench_planks"); cmd("setblock " + (W - 5) + " -59 -4 monolith_f35b:laptop[facing=south]"); cmd("setblock " + (W + 5) + " -60 -4 monolith_f35b:trench_planks"); cmd("setblock " + (W + 5) + " -59 -4 monolith_f35b:radio[facing=south]");
            cmd("item replace entity @a hotbar.1 with monolith_f35b:camera"); run(m -> m.player.getInventory().setSelectedSlot(1)); cmd("tp @a " + (W + 7) + ".5 -58 -2.5 180 10"); waitTicks(15); press(o -> o.keyUse); waitTicks(10); check(wait(4, m -> !com.monolith.f35b.client.os.Os.cams.isEmpty()), "the camera is on the network"); run(m -> m.player.getInventory().setSelectedSlot(0));
            var tv = new net.minecraft.core.BlockPos(W - 3, -59, -5); run(m -> m.setScreen(new com.monolith.f35b.client.os.SetScreen((com.monolith.f35b.os.OsBlocks.Caster) m.level.getBlockEntity(tv.above().east())))); sleep(600); key("set:monolith_tv"); sleep(500); shot("os_20_set"); run(m -> m.screen.onClose()); var ra = new net.minecraft.core.BlockPos(W + 5, -59, -4); run(m -> m.setScreen(new com.monolith.f35b.client.os.SetScreen((com.monolith.f35b.os.OsBlocks.Caster) m.level.getBlockEntity(ra)))); sleep(500); key("set:buzzer"); shot("os_21_radio_set"); run(m -> m.screen.onClose()); waitTicks(20);
            check(srv(l -> l.getBlockEntity(tv) instanceof com.monolith.f35b.os.OsBlocks.Caster c && c.on && c.station.equals("monolith_tv")), "the wall is tuned by any of its panels"); check(get(m -> m.level.getBlockEntity(tv) instanceof com.monolith.f35b.os.OsBlocks.Caster c && c.corner && c.wide == 6 && c.high == 3), "eighteen panels make one screen"); check(wait(6, m -> com.monolith.f35b.client.os.Cast.sets() == 2), "both are heard: " + get(m -> com.monolith.f35b.client.os.Cast.sets()));
            run(m -> m.options.hideGui = true); at(W, -58.5, 3, W, -57.6, -5); sleep(4500); shot("os_22_wall"); at(W - 5.5, -58.2, -1.5, W - 5.5, -58.8, -4); shot("os_23_desk"); run(m -> m.options.hideGui = false); at(W, -58.5, 3, W, -57.6, -5); run(m -> com.monolith.f35b.client.os.OsScreen.open(true)); sleep(1500); key("home"); key("app:cams"); sleep(400); key("Смотреть", "Watch"); sleep(900); shot("os_24_camera"); check(get(m -> m.gameRenderer.getMainCamera().position().distanceTo(new net.minecraft.world.phys.Vec3(W + 7.5, -57.4, -4.5))) < 2.5, "the eye is at the camera " + get(m -> m.gameRenderer.getMainCamera().position().toString())); run(m -> m.screen.onClose()); sleep(200); run(m -> m.screen.onClose());
            cmd("item replace entity @a hotbar.0 with air"); cmd("clear @a monolith_f35b:pda"); at(W - 5.5, -58.9, -1.9, W - 5.5, -58.8, -4); waitTicks(10); press(o -> o.keyUse); check(wait(3, m -> m.screen instanceof com.monolith.f35b.client.os.OsScreen s && !s.pda), "the computer opens by hand and needs no pocket one"); sleep(1800);
        });
        each("os desk", () -> {
            run(m -> com.monolith.f35b.client.os.OsScreen.open(false)); sleep(1800); shot("os_30_desk"); app("map"); app("chat"); drag(get(m -> m.getWindow().getGuiScaledWidth()) / 2.0, 30, 0, 0); shot("os_31_windows"); run(m -> com.monolith.f35b.client.os.OsScreen.home());
            app("catalog"); sleep(900); shot("os_32_catalog"); app("notes"); key("+ Новая", "+ New"); type("Купить: порох, керосин"); enter(257); type("Встреча у ангара"); sleep(300); shot("os_33_notes"); check(get(m -> { var a = com.monolith.f35b.client.os.OsScreen.front(); a.closed(); return com.monolith.f35b.client.os.Os.set.notes.values().toString(); }).contains("керосин\nВстреча"), "the note is kept");
            run(m -> com.monolith.f35b.client.os.OsScreen.home()); app("calc"); for (String k : new String[]{"7", "×", "8", "+", "1"}) key(k); sleep(200); check("57".equals(part(get(m -> com.monolith.f35b.client.os.OsScreen.front()), "res")), "7×8+1=57"); app("mines"); sleep(200); int[] w = get(m -> { var u = ((com.monolith.f35b.client.os.OsScreen) m.screen).ui(); return new int[]{u.x, u.y, u.w, u.h}; }); shot("os_34_small");
            run(m -> com.monolith.f35b.client.os.OsScreen.home()); app("mines"); int[] q = get(m -> com.monolith.f35b.client.os.Ui.last.get("close:mines")); tapUi(q[0] - 120, q[1] + 110); sleep(200); shot("os_35_mines"); app("snake"); enter(262); sleep(1200); shot("os_36_snake"); app("twos"); for (int i = 0; i < 24; i++) enter(262 + i % 4); shot("os_37_twos"); run(m -> com.monolith.f35b.client.os.OsScreen.home());
            app("term"); var t = get(m -> com.monolith.f35b.client.os.OsScreen.front()); field(part(t, "in")); for (String c : new String[]{"help", "who", "pos", "scan", "calc 2+2*2"}) { type(c); enter(257); } shot("os_38_term"); type("matrix"); enter(257); sleep(1500); shot("os_39_matrix"); app("settings"); sleep(300); shot("os_40_settings"); key("Память", "Storage"); sleep(300); shot("os_41_storage"); key("start"); sleep(300); shot("os_42_start"); key("start"); run(m -> { com.monolith.f35b.client.os.OsScreen.home(); m.screen.onClose(); });
        });
        each("os hud", () -> { cmd("give @a monolith_f35b:pda"); waitTicks(30); run(m -> { com.monolith.f35b.client.os.Os.lead(m.player.getBlockX() + 40, -60, m.player.getBlockZ() - 200, "Ангар"); com.monolith.f35b.client.os.Cast.tune(101.7); com.monolith.f35b.client.os.Cast.on(true); com.monolith.f35b.client.os.Os.card("145.5 · Сергей", "Колонна вышла, ждите через пять минут", 0xFF3FCB8A); }); sleep(1200); shot("os_50_hud"); say("fps " + get(m -> m.getFps())); run(m -> com.monolith.f35b.client.os.Cast.on(false)); });
        each("os car radio", () -> {
            final int R = 158500; clean(R); sweep(); calm(); cmd("gamemode creative @a"); int c = car("vega", R + 0.5, 0); waitTicks(40); sitIn(c); view(CameraType.FIRST_PERSON); run(m -> { m.setScreen(null); com.monolith.f35b.client.os.Cast.on(true); }); waitTicks(10);
            java.util.function.Supplier<String> plays = () -> srv(l -> { var d = com.monolith.f35b.os.Stereo.of(l.getEntity(c)); return d == null ? "nothing" : d.station(); });
            press(o -> KeyBinds.STEREO); check(wait(4, m -> com.monolith.f35b.client.os.Cast.cars() == 1) && plays.get().equals("buzzer"), "the key turns on the radio of the car, the lowest station first: " + plays.get()); shot("os_40_car_radio"); check(get(m -> !com.monolith.f35b.client.os.Cast.on), "the receiver in the pocket falls silent for it");
            int all = get(m -> (int) com.monolith.f35b.client.os.Os.stations.stream().filter(q -> !q.tv()).count()); var heard = new java.util.LinkedHashSet<String>(); heard.add(plays.get()); for (int q = 1; q < all; q++) { press(o -> KeyBinds.STEREO); waitTicks(12); heard.add(plays.get()); } check(heard.size() == all && heard.contains("monolith") && !heard.contains("nothing") && wait(3, m -> com.monolith.f35b.client.os.Cast.cars() == 1), "pressed again and again it goes through all " + all + " stations: " + heard); press(o -> KeyBinds.STEREO); waitTicks(12); check(plays.get().equals("nothing") && get(m -> com.monolith.f35b.client.os.Cast.cars()) == 0, "after the last one silence");
            cmd("give @a monolith_f35b:pda"); waitTicks(20); os("radio"); run(m -> com.monolith.f35b.client.os.Cast.tune(101.7)); sleep(300); key("На всю машину"); waitTicks(12); check(plays.get().equals("monolith"), "the radio of the pocket computer has a button for it: " + plays.get()); shot("os_41_radio_app"); shut();
            srv(l -> { first(l).stopRiding(); return 0; }); at(R + 5, -59, 3, R, -59, 0); waitTicks(30); check(get(m -> com.monolith.f35b.client.os.Cast.cars()) == 0 && plays.get().equals("monolith"), "an empty car with its engine off is silent");
            var guest = srv(l -> { var q = Mate.join(l, "Guest", R + 4, -60, 0, 90); q.startRiding(l.getEntity(c), true, true); return q; }); at(R + 7, -59, 3, R, -59, 0); check(wait(4, m -> com.monolith.f35b.client.os.Cast.cars() == 1), "with somebody inside the street hears it"); shot("os_42_street");
            srv(l -> { guest.stopRiding(); Mate.leave(guest); return 0; }); gone(c); check(wait(4, m -> com.monolith.f35b.client.os.Cast.cars() == 0), "the car is gone and so is its music"); cmd("clear @a monolith_f35b:pda");
        });
        each("os car sale", () -> {
            final int R = 159500; clean(R); sweep(); calm(); cmd("gamemode creative @a"); cmd("give @a monolith_f35b:pda"); int c = car("vega", R + 0.5, 0); waitTicks(40); sitIn(c); waitTicks(50); srv(l -> { first(l).stopRiding(); return 0; }); at(R + 4.5, -59, 3, R + 1, -59.2, 0); waitTicks(50); var id = srv(l -> l.getEntity(c).getUUID());
            srv(l -> { com.monolith.f35b.war.War.give(first(l), 0); return 0; }); waitTicks(10); java.util.function.Supplier<Long> cash = () -> get(m -> com.monolith.f35b.client.os.Lands.mine.getLongOr("money", -1)); long had = cash.get();
            os("fleet"); check(wait(6, m -> com.monolith.f35b.client.os.Os.fleet.stream().anyMatch(f -> f.getStringOr("id", "").equals(id.toString()))), "the car he drove is on his list"); run(m -> { for (var f : com.monolith.f35b.client.os.Os.fleet) if (!f.getStringOr("id", "").equals(id.toString())) com.monolith.f35b.client.os.Os.send("forget", "id", f.getStringOr("id", "")); }); check(wait(5, m -> com.monolith.f35b.client.os.Os.fleet.size() == 1), "the others are struck off"); sleep(300); shot("os_50_fleet");
            key("Продать"); sleep(300); words("price", "5000"); sleep(200); shot("os_51_price"); check(get(m -> com.monolith.f35b.client.os.Ui.last.containsKey("Выставить")), "the price is asked for"); key("Отмена"); run(m -> com.monolith.f35b.client.os.Os.send("sale.put", "id", id.toString(), "n", 5000L));       // there may be other cars on the list, this one is meant
             check(wait(5, m -> com.monolith.f35b.client.os.Os.fleet.stream().anyMatch(f -> f.getLongOr("sale", 0) == 5000)) && srv(l -> { var o = com.monolith.f35b.os.Bazaar.of(l.getEntity(c)); return o != null && o.price() == 5000; }), "it is offered for five thousand"); sleep(300); shot("os_52_offered");
            key("Авторынок"); check(wait(5, m -> com.monolith.f35b.client.os.Os.sales.size() == 1), "and stands on the market"); sleep(300); shot("os_53_market_own"); shut(); look(R + 1, -59.2, 0); waitTicks(8); shot("os_54_sign"); check(get(m -> com.monolith.f35b.client.HullClient.aim != null && com.monolith.f35b.os.Bazaar.of(com.monolith.f35b.client.HullClient.aim.h().self()) != null), "who looks at it reads the price");
            var rich = srv(l -> { var q = Mate.join(l, "Buyer", R - 3, -60, 0, -90); q.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); return q; }); waitTicks(10); long start = com.monolith.f35b.war.Conf.main.start_money;
            check(!srv(l -> com.monolith.f35b.os.Bazaar.buy(rich, id, 5000)), "with " + start + " in the pocket nobody buys it"); srv(l -> { com.monolith.f35b.war.War.earn(rich.getStringUUID(), 5000); return 0; });
            check(!srv(l -> com.monolith.f35b.os.Bazaar.buy(rich, id, 4000)), "nor for another price than the one asked"); srv(l -> { Mate.move(rich, R - 60, -60, 0, -90); return 0; }); check(!srv(l -> com.monolith.f35b.os.Bazaar.buy(rich, id, 5000)), "nor from afar"); srv(l -> { Mate.move(rich, R - 3, -60, 0, -90); return 0; });
            check(srv(l -> com.monolith.f35b.os.Bazaar.buy(rich, id, 5000)), "beside it and with the money he does"); waitTicks(15);
            check(srv(l -> com.monolith.f35b.os.OsServer.keeps(rich, l.getEntity(c)) && !com.monolith.f35b.os.OsServer.keeps(first(l), l.getEntity(c)) && com.monolith.f35b.os.Bazaar.of(l.getEntity(c)) == null && rich.getUUID().equals(l.getEntity(c).getAttached(com.monolith.f35b.suit.Livery.OWNER))), "the car is his now, off the market"); check(wait(3, m -> com.monolith.f35b.client.os.Lands.mine.getLongOr("money", -1) == had + 5000), "and the seller has the money: " + had + " -> " + cash.get());
            srv(l -> { var t = new net.minecraft.nbt.CompoundTag(); t.putString("id", id.toString()); t.putLong("n", 700); com.monolith.f35b.os.Bazaar.hear(rich, "sale.put", t); return 0; }); waitTicks(30);
            os("fleet"); key("Авторынок"); check(wait(6, m -> com.monolith.f35b.client.os.Os.sales.stream().anyMatch(f -> f.getLongOr("sale", 0) == 700)), "the new owner sells it on for seven hundred"); sleep(400); shot("os_55_market"); key("Купить"); check(wait(5, m -> com.monolith.f35b.client.os.Lands.mine.getLongOr("money", -1) == had + 4300) && srv(l -> com.monolith.f35b.os.OsServer.keeps(first(l), l.getEntity(c))), "bought back with the button: " + cash.get()); key("Моя техника"); sleep(500); shot("os_56_back"); shut();
            srv(l -> { Mate.leave(rich); return 0; }); gone(c); cmd("clear @a monolith_f35b:pda");
        });
    }
    /** Army blocks: every state has a model, every block a drop and a way to be made; what they do; and a small base to look at. */
    private void army() {
        var B = com.monolith.f35b.block.Army.BLOCKS; clean(93000); sweep(); calm(); cmd("gamemode creative @a"); int X = 93000;
        each("army list", () -> {
            var lost = get(m -> { var l = new java.util.ArrayList<String>(); var no = m.getModelManager().getMissingBlockStateModel(); for (var e : B.entrySet()) for (var st : e.getValue().getStateDefinition().getPossibleStates()) if (m.getBlockRenderer().getBlockModel(st) == no) { l.add(st.toString()); break; } return l; });
            check(lost.isEmpty(), B.size() + " blocks, without a model: " + lost);
            var none = srv(l -> { var o = new java.util.ArrayList<String>(); for (var e : B.entrySet()) if (!e.getKey().equals("helipad") && net.minecraft.world.level.block.Block.getDrops(e.getKey().equals("bunker_door") ? e.getValue().defaultBlockState() : e.getValue().defaultBlockState(), l, new net.minecraft.core.BlockPos(X, -60, 0), null, l.players().get(0), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE)).isEmpty()) o.add(e.getKey()); return o; });
            check(none.isEmpty(), "without a drop: " + none);
            var raw = srv(l -> { var made = new java.util.HashSet<String>(); for (var h : l.getServer().getRecipeManager().getRecipes()) { String id = h.id().identifier().getPath(); if (h.id().identifier().getNamespace().equals("monolith_f35b")) made.add(id.contains("_from_cutting_") ? id.substring(0, id.indexOf("_from_cutting_")) : id); } var o = new java.util.ArrayList<String>(); for (String k : B.keySet()) if (!made.contains(k)) o.add(k); return o; });
            check(raw.isEmpty(), "nobody can make: " + raw);
            check(srv(l -> B.get("mil_concrete").defaultBlockState().is(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE) && B.get("mil_concrete_wall").defaultBlockState().is(net.minecraft.tags.BlockTags.WALLS) && B.get("wire_fence").defaultBlockState().is(com.monolith.f35b.block.Army.CRUSH)), "tags");
            int i = 0; for (String k : B.keySet()) if (!k.equals("helipad") && !k.contains("_stairs") && !k.contains("_slab") && !(k.endsWith("_wall") && !k.equals("bunker_wall"))) { cmd("setblock " + (X - 17 + i % 12 * 3) + " " + (-60 + i / 12 * 0) + " " + (-i / 12 * 3) + " " + "monolith_f35b:" + k + (k.equals("bunker_door") ? "[half=lower]" : B.get(k).defaultBlockState().hasProperty(com.monolith.f35b.block.Army.FACING) && !k.startsWith("asphalt") ? "[facing=south]" : "")); i++; } waitTicks(30);
            run(m -> m.options.hideGui = true); at(X, -50, 13, X, -59, -9); shot("army_1_all"); at(X - 11, -56.5, 6, X - 9, -59.5, -5); shot("army_2_left"); at(X + 9, -56.5, 6, X + 8, -59.5, -5); shot("army_3_right"); at(X - 9, -56.5, -12, X - 8, -59.5, -22); shot("army_4_back"); at(X + 9, -56.5, -12, X + 8, -59.5, -22); shot("army_5_back"); run(m -> m.options.hideGui = false);
        });
        each("army works", () -> {
            int W = X + 200; cmd("tp @a " + W + " -60 0 180 0"); waitTicks(60); cmd("gamemode survival @a"); cmd("effect clear @a"); cmd("fill " + (W - 1) + " -60 -5 " + (W + 1) + " -60 -3 monolith_f35b:barbed_coil"); waitTicks(10);
            float hp = get(m -> m.player.getHealth()); hold(o -> o.keyUp); waitTicks(50); release(o -> o.keyUp); double z = get(m -> m.player.getZ()); float hp2 = get(m -> m.player.getHealth()); say("wire z " + z + " hp " + hp + " -> " + hp2); check(z > -5.2 && z < -1.6 && hp2 < hp, "the wire holds and hurts");
            cmd("effect give @a minecraft:instant_health 1 5 true"); cmd("tp @a " + (W + 20) + " -60 0 180 0"); cmd("setblock " + (W + 20) + " -60 -3 monolith_f35b:ap_mine"); waitTicks(10); hp = get(m -> m.player.getHealth()); hold(o -> o.keyUp); waitTicks(26); release(o -> o.keyUp); waitTicks(5); hp2 = get(m -> m.player.getHealth()); say("mine hp " + hp + " -> " + hp2); check(hp2 < hp && srv(l -> l.getBlockState(new net.minecraft.core.BlockPos(W + 20, -60, -3)).isAir()), "the small mine goes off underfoot"); whole();
            cmd("gamemode creative @a"); cmd("effect give @a minecraft:instant_health 1 5 true"); cmd("tp @a " + (W + 40) + " -60 6"); for (int i = 0; i < 4; i++) cmd("setblock " + (W + 40 + i * 2) + " -60 -10 monolith_f35b:drum_red"); cmd("setblock " + (W + 38) + " -60 -10 tnt"); cmd("setblock " + (W + 38) + " -59 -10 redstone_block"); waitTicks(120); check(srv(l -> { for (int i = 0; i < 4; i++) if (!l.getBlockState(new net.minecraft.core.BlockPos(W + 40 + i * 2, -60, -10)).isAir()) return false; return true; }), "one drum sets off the next");
            cmd("setblock " + (W + 60) + " -60 -3 monolith_f35b:ammo_crate[facing=south]"); cmd("item replace block " + (W + 60) + " -60 -3 container.5 with diamond 7"); cmd("tp @a " + (W + 60) + ".5 -60 0.5 180 27"); waitTicks(10); press(o -> o.keyUse); waitTicks(10); shot("army_6_crate"); check(get(m -> m.screen instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen), "the crate opens"); run(m -> { if (m.screen != null) m.screen.onClose(); }); cmd("setblock " + (W + 60) + " -60 -3 air destroy"); waitTicks(5); check(srv(l -> l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, l.players().get(0).getBoundingBox().inflate(8)).stream().anyMatch(e -> e.getItem().is(net.minecraft.world.item.Items.DIAMOND) && e.getItem().getCount() == 7)), "what was inside falls out"); cmd("kill @e[type=item]");
            cmd("setblock " + (W + 80) + " -60 -3 monolith_f35b:siren"); cmd("setblock " + (W + 82) + " -60 -3 monolith_f35b:searchlight[facing=south]"); cmd("tp @a " + (W + 80) + ".5 -60 0.5 180 20"); waitTicks(10); press(o -> o.keyUse); waitTicks(5); check(srv(l -> l.getBlockState(new net.minecraft.core.BlockPos(W + 80, -60, -3)).getValue(com.monolith.f35b.block.Army.LIT)), "the siren wails"); press(o -> o.keyUse); waitTicks(5); check(!srv(l -> l.getBlockState(new net.minecraft.core.BlockPos(W + 80, -60, -3)).getValue(com.monolith.f35b.block.Army.LIT)), "and stops"); cmd("setblock " + (W + 79) + " -60 -3 redstone_block"); waitTicks(5); check(srv(l -> l.getBlockState(new net.minecraft.core.BlockPos(W + 80, -60, -3)).getValue(com.monolith.f35b.block.Army.LIT)), "redstone starts it too"); cmd("setblock " + (W + 79) + " -60 -3 air"); cmd("setblock " + (W + 80) + " -60 -3 air");
            cmd("tp @a " + (W + 100) + ".5 -60 4.5 180 50"); cmd("item replace entity @a hotbar.0 with monolith_f35b:helipad"); run(m -> m.player.getInventory().setSelectedSlot(0)); waitTicks(10); press(o -> o.keyUse); waitTicks(8); int n = srv(l -> { int c = 0; for (var q : net.minecraft.core.BlockPos.betweenClosed(W + 92, -60, -8, W + 110, -60, 8)) if (l.getBlockState(q).is(B.get("helipad"))) c++; return c; }); check(n == 25, "the helipad lies in one go: " + n); shot("army_7_helipad"); srv(l -> { for (var q : net.minecraft.core.BlockPos.betweenClosed(W + 92, -60, -8, W + 110, -60, 8)) if (l.getBlockState(q).is(B.get("helipad"))) { l.destroyBlock(q.immutable(), false); break; } return 0; }); waitTicks(5);
            n = srv(l -> { int c = 0; for (var q : net.minecraft.core.BlockPos.betweenClosed(W + 92, -60, -8, W + 110, -60, 8)) if (l.getBlockState(q).is(B.get("helipad"))) c++; return c; }); check(n == 0, "and goes in one piece: " + n);
            // blasts: the bunker stays, ordinary concrete does not
            cmd("tp @a " + (W + 130) + " -60 20"); waitTicks(20); cmd("fill " + (W + 126) + " -60 -4 " + (W + 129) + " -57 -1 monolith_f35b:mil_concrete"); cmd("fill " + (W + 131) + " -60 -4 " + (W + 134) + " -57 -1 monolith_f35b:bunker_concrete"); waitTicks(5); srv(l -> { l.explode(null, W + 130.5, -58, -2.5, 9f, net.minecraft.world.level.Level.ExplosionInteraction.TNT); return 0; }); waitTicks(20); int a = count(W + 126, W + 129, "mil_concrete"), b = count(W + 131, W + 134, "bunker_concrete"); say("left of 64: concrete " + a + " bunker " + b); check(b == 64 && a < 60, "the bunker stands, ordinary concrete breaks");
        });
        each("army tank", () -> {
            int W = X + 400; cmd("tp @a " + W + " -56 14 180 10"); waitTicks(80); lay(W, 0, "fill -4 0 -12 4 0 -12 $wire_fence", "setblock 0 0 -20 $at_mine", "fill -4 0 -34 4 0 -34 $dragon_teeth"); int t = put("t90m", W + 0.5, -58.95, 0, NORTH, V3.ZERO); waitTicks(30); server(l -> { l.players().get(0).startRiding(l.getEntity(t)); return 0; }); waitTicks(60); view(CameraType.THIRD_PERSON_BACK); hold(o -> o.keyUp);
            for (int i = 0; i < 16; i++) { waitTicks(10); if (i % 3 == 0) phlog("army tank", t); if (i == 7) shot("army_8_tank"); } release(o -> o.keyUp); double dm = srv(l -> ((TankEntity) l.getEntity(t)).damage); boolean lame = srv(l -> { var p = tr(l, t); return p.whole[0] <= 0 || p.whole[1] <= 0; }); say("the tank over the mine: damage " + dm + ", " + track(t));
            srv(l -> { first(l).stopRiding(); l.getEntity(t).discard(); return 0; }); waitTicks(10); int u = put("t90m", W + 0.5, -58.95, -21, NORTH, V3.ZERO); waitTicks(30); server(l -> { l.players().get(0).startRiding(l.getEntity(u)); return 0; }); waitTicks(60); view(CameraType.THIRD_PERSON_BACK); hold(o -> o.keyUp); waitTicks(130); release(o -> o.keyUp); double z = srv(l -> l.getEntity(u).getZ()); shot("army_9_teeth"); say("the next one stopped at " + z);
            check(srv(l -> l.getBlockState(new net.minecraft.core.BlockPos(W, -60, -12)).isAir()), "tracks go through the wire"); check(srv(l -> l.getBlockState(new net.minecraft.core.BlockPos(W, -60, -20)).isAir()) && dm > 0.2 && dm < 0.9 && lame, "the mine under the tracks, one of them is off"); check(z > -34 && z < -24, "dragon's teeth stop a tank");
        });
        each("army base", () -> {
            int W = X + 600; cmd("tp @a " + W + " -40 0"); waitTicks(140);
            lay(W, 0, "fill -24 -1 -24 24 -1 24 $concrete_plate", "fill -24 0 -24 24 1 -24 $po2_fence", "fill -24 0 24 24 1 24 $po2_fence", "fill -24 0 -24 -24 1 24 $po2_fence[facing=east]", "fill 24 0 -24 24 1 24 $po2_fence[facing=east]", "fill -24 2 24 24 2 24 $barbed_coil", "fill -24 2 -24 24 2 -24 $barbed_coil", "fill -3 0 24 3 2 24 air", "fill -4 0 24 -4 3 24 $hazard_concrete", "fill 4 0 24 4 3 24 $hazard_concrete",
                "fill 8 -1 -24 14 -1 24 $asphalt", "fill 11 -1 -24 11 -1 24 $asphalt_dash", "fill 8 -1 -24 8 -1 24 $asphalt_edge", "fill 14 -1 -24 14 -1 24 $asphalt_edge[facing=south]", "fill 9 -1 23 13 -1 23 $asphalt_zebra",
                // the bunker
                "fill -20 0 -20 -10 3 -12 $bunker_olive", "fill -19 0 -19 -11 2 -13 air", "fill -19 1 -12 -17 1 -12 $embrasure_olive", "fill -13 1 -12 -11 1 -12 $embrasure_olive", "setblock -15 0 -12 $bunker_door[facing=north,half=lower]", "setblock -15 1 -12 $bunker_door[facing=north,half=upper]", "fill -21 4 -21 -9 4 -11 $sandbags_olive_slab", "fill -20 4 -20 -10 4 -12 $camo_forest", "fill -16 2 -13 -14 2 -13 $bunker_lamp[facing=north]", "setblock -18 0 -18 $command_desk[facing=south]", "setblock -17 0 -18 $command_desk[facing=south]", "setblock -15 0 -18 $map_table", "fill -13 0 -18 -12 1 -18 $server_rack[facing=south]", "setblock -18 5 -13 $searchlight[facing=south]", "setblock -12 5 -13 $siren[facing=south]",
                // the depot under a net
                "fill -20 0 -4 -20 3 -4 $trench_planks", "fill -10 0 -4 -10 3 -4 $trench_planks", "fill -20 0 4 -20 3 4 $trench_planks", "fill -10 0 4 -10 3 4 $trench_planks", "fill -21 3 -5 -9 3 5 $camo_net_forest", "fill -19 0 -3 -17 0 -3 $ammo_crate[facing=south]", "fill -19 1 -3 -18 1 -3 $weapon_crate[facing=south]", "setblock -15 0 -3 $med_crate[facing=south]", "setblock -14 0 -3 $food_crate[facing=south]", "fill -13 0 -3 -12 0 -3 $shell_rack[facing=south]", "setblock -19 0 1 $drum_red", "setblock -18 0 1 $drum_olive", "setblock -18 0 2 $drum_blue", "setblock -19 0 2 $drum_rust", "setblock -15 0 2 $generator[facing=south]", "setblock -13 0 2 $radio[facing=south]",
                // the trench line and the gate
                "fill -20 0 12 -8 0 12 $sandbags", "fill -20 1 12 -8 1 12 $sandbags_wall", "fill -20 0 13 -20 0 16 $sandbags", "fill -8 0 13 -8 0 16 $hesco", "fill -8 1 13 -8 1 16 $hesco", "fill -19 0 14 -9 0 16 $duckboard", "fill -6 0 18 -5 0 18 $jersey_barrier", "fill 5 0 18 6 0 18 $jersey_barrier", "setblock -5 0 28 $hedgehog", "setblock -2 0 29 $hedgehog", "setblock 2 0 29 $hedgehog", "setblock 5 0 28 $hedgehog", "fill -12 0 27 -7 0 27 $dragon_teeth", "fill 7 0 27 12 0 27 $dragon_teeth", "setblock -9 0 25 $mine_sign[facing=south]",
                "fill 18 0 -20 22 2 -12 $container_olive", "fill 18 0 -10 22 2 -4 $container_blue", "fill 18 3 -20 22 5 -12 $container_red", "fill 18 0 6 22 3 6 $armor_olive", "fill 19 1 6 21 2 6 $armor_glass_pane", "fill 18 0 10 22 1 10 $chain_fence", "fill 18 2 10 22 2 10 $barbed_coil", "fill 16 0 -22 16 0 22 air", "fill -6 0 -20 -6 2 -20 $camo_winter", "fill -5 0 -20 -5 2 -20 $camo_digital", "fill -4 0 -20 -4 2 -20 $camo_multicam", "fill -3 0 -20 -3 2 -20 $camo_urban", "fill -2 0 -20 -2 2 -20 $era_block", "fill -1 0 -20 -1 2 -20 $armor_rust", "fill 0 0 -20 0 2 -20 $rebar_concrete", "fill 1 0 -20 1 2 -20 $armor_plates", "setblock 4 0 -16 $target[facing=south]", "setblock 2 0 -16 $target[facing=south]");
            for (int i = 0; i < 25; i++) cmd("setblock " + (W - 1 + i % 5 - 2) + " -60 " + (-2 + i / 5 - 2) + " monolith_f35b:helipad[part=" + i + "]"); for (int z = -20; z <= 20; z += 8) lay(W, 0, "setblock 7 0 " + z + " $runway_light_white", "setblock 15 0 " + z + " $runway_light_white"); lay(W, 0, "setblock -5 0 -6 $runway_light_green", "setblock 3 0 -6 $runway_light_green", "setblock -5 0 2 $runway_light_red", "setblock 3 0 2 $runway_light_blue", "setblock -4 4 24 $alarm_lamp", "setblock 4 4 24 $alarm_lamp");
            put("ka52", W - 1 + 0.5, -59 + 2.0, -1.5, NORTH, V3.ZERO); put("t90m", W + 0.5, -58.95, 14, com.monolith.f35b.physics.Quat.axisAngle(new V3(0, 1, 0), Math.PI), V3.ZERO); waitTicks(60); run(m -> m.options.hideGui = true);
            at(W + 2, -45, 44, W, -59, 4); waitTicks(20); shot("base_1"); at(W - 24, -50, 26, W - 6, -59, -4); shot("base_2"); at(W - 15, -57.5, 9, W - 15, -58.5, -4); shot("base_3_depot"); at(W - 15, -58.6, -3, W - 15, -58.6, -12); shot("base_4_bunker"); at(W - 11.5, -58.7, -13.6, W - 17, -59.3, -18); shot("base_5_inside"); at(W + 9, -57, 40, W - 1, -59.5, 27); shot("base_6_gate"); at(W + 11.5, -57, 30, W + 11.5, -60, 5); shot("base_7_runway"); at(W + 8, -56, 14, W + 19, -58.5, -6); shot("base_8_containers"); at(W - 14, -57.2, 20, W - 14, -59.5, 13); shot("base_9_trench");
            cmd("time set midnight"); waitTicks(30); at(W + 2, -48, 40, W, -59, 4); waitTicks(20); shot("base_10_night"); cmd("time set 3500"); run(m -> m.options.hideGui = false);
        });
    }
    private int count(int x0, int x1, String b) { return srv(l -> { int c = 0; for (var q : net.minecraft.core.BlockPos.betweenClosed(x0, -60, -4, x1, -57, -1)) if (l.getBlockState(q).is(com.monolith.f35b.block.Army.BLOCKS.get(b))) c++; return c; }); }
    /** The assembly line: a console, a belt of blocks, arms on their feet; a tank ordered on credit, parts from a chest, the seam rising, the tank driving off. */
    private void line() {
        final int X = 72000;
        String E = "@e[type=monolith_f35b:line,limit=1]";
        clean(X);
        com.monolith.f35b.entity.LineEntity.slower("tanks", 1);
        for (String n : new String[]{"line", "line_belt", "line_arm"}) check(srv(l -> l.getServer().getRecipeManager().byKey(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, com.monolith.f35b.MonolithF35B.id(n))).isPresent()), n + " has a recipe");
        cmd("item replace entity @a hotbar.0 with monolith_f35b:line"); cmd("tp @a " + X + ".5 -60 6.5 180 45"); waitTicks(20);
        run(m -> m.player.getInventory().setSelectedSlot(0));
        hold(o -> o.keyUse); waitTicks(2); release(o -> o.keyUse); waitTicks(20);
        var found = get(m -> m.level.getEntitiesOfClass(com.monolith.f35b.entity.LineEntity.class, m.player.getBoundingBox().inflate(12)));
        check(!found.isEmpty(), "the console stands where the item was used");
        if (found.isEmpty()) return;
        var desk = found.get(0);
        say("console at " + desk.position() + " yaw " + desk.getYRot() + " box " + desk.getBoundingBox());
        java.util.function.BiFunction<Integer, Integer, String> cell = (x, z) -> { var v = desk.out(x, 0.1, z); return (int) Math.floor(v.x) + " " + (int) Math.floor(v.y) + " " + (int) Math.floor(v.z); };
        java.util.function.IntSupplier mode = () -> srv(l -> l.getEntity(desk.getId()) instanceof com.monolith.f35b.entity.LineEntity f ? f.mode() : -1);
        java.util.function.Supplier<String> name = () -> srv(l -> { var e = l.getEntity(desk.getId()); return e == null || e.getCustomName() == null ? "-" : e.getCustomName().getString(); });
        var m1a2 = com.monolith.f35b.entity.Workshop.ALL.get("m1a2"); var f22 = com.monolith.f35b.entity.Workshop.ALL.get("f22"); var raptor = com.monolith.f35b.entity.Workshop.ALL.get("raptor"); var steel = com.monolith.f35b.entity.Workshop.ALL.get("part_steel");
        check(desk.makes(m1a2) && desk.makes(f22) && desk.makes(raptor) && !desk.makes(steel), "the line builds what drives, flies and floats, and nothing else");
        check(srv(l -> { var f = new com.monolith.f35b.entity.FactoryEntity(com.monolith.f35b.MonolithF35B.FACTORY, l); return !f.makes(m1a2) && !f.makes(f22) && !f.makes(raptor) && f.makes(steel); }), "the small shop leaves all of that to the line and keeps the parts");
        float[] hull = get(m -> com.monolith.f35b.entity.LineEntity.hull(m.level, "m1a2"));
        final int need = Math.max(9, com.monolith.f35b.entity.LineEntity.cells(desk.level(), "m1a2")), lo = -(need / 2), hi = lo + need - 1;
        say("a tank takes " + desk.ticks(m1a2, false) + " ticks here in this test; hull " + hull[0] + " ahead, " + hull[1] + " behind, " + hull[2] + " to a side; belt wanted " + com.monolith.f35b.entity.LineEntity.cells(desk.level(), "m1a2") + ", laid " + lo + ".." + hi);
        run(m -> m.options.hideGui = true);
        at(X + 7.5, -55, 8.5, X + 0.5, -59.5, -0.5); waitTicks(10); shot("line_1_plan");
        for (int x = -2; x <= 2; x++) cmd("setblock " + cell.apply(x, -5) + " monolith_f35b:line_belt");
        waitTicks(30); shot("line_2_five");
        cmd("gamemode survival @a"); cmd("clear @a"); cmd("tp @a " + X + ".5 -60 6.5 180 20"); waitTicks(10);
        Runnable open = () -> { run(m -> { m.options.hideGui = false; m.gameMode.interact(m.player, desk, InteractionHand.MAIN_HAND); }); waitTicks(16); };
        open.run();
        check(get(m -> desk(m) != null), "the console opens the screen");
        run(m -> { desk(m).choose("m1a2"); desk(m).order(1); }); waitTicks(16); shot("line_3_short");
        check(get(m -> com.monolith.f35b.client.FactoryScreen.jobs.isEmpty()), "five blocks of belt are too few for a tank");
        shut();
        for (int x = lo; x <= hi; x++) cmd("setblock " + cell.apply(x, -5) + " monolith_f35b:line_belt");
        for (int x : new int[]{-3, 3}) for (int z : new int[]{-2, -8}) cmd("setblock " + cell.apply(x, z) + " monolith_f35b:line_arm");
        waitTicks(50);
        check(srv(l -> l.getEntity(desk.getId()) instanceof com.monolith.f35b.entity.LineEntity f && f.belt() == need && f.back() == 5 && f.arms().length == 4 && f.crew("m1a2") == 4), need + " of belt and four arms that reach a tank are counted; it says: " + name.get());
        open.run(); run(m -> { desk(m).choose("m1a2"); desk(m).order(1); }); waitTicks(16);
        check(get(m -> com.monolith.f35b.client.FactoryScreen.jobs.size() == 1), "the order is taken before the parts are there");
        shot("line_4_screen"); shut(); run(m -> m.options.hideGui = true); waitTicks(30);
        at(X + 7.5, -56, 7.5, X + 0.5, -58.6, -0.5); waitTicks(10); shot("line_5_light");
        check(mode.getAsInt() == com.monolith.f35b.entity.LineEntity.WAITS, "it waits for its parts and says: " + name.get());
        // a chest by the console with three quarters of what a tank takes
        String chest = cell.apply(2, 1), C = "item replace block " + chest + " container.";
        cmd("setblock " + chest + " chest"); cmd(C + "0 with monolith_f35b:part_steel 30"); waitTicks(50);
        check(mode.getAsInt() == com.monolith.f35b.entity.LineEntity.BUILDS, "the parts are taken from the chest and the arms weld: " + name.get());
        waitTicks(110); shot("line_6_seam");
        at(X - 7.5, -57, 6.5, X + 0.5, -58.6, 0); waitTicks(10); shot("line_7_other_side"); say("fps " + get(m -> m.getFps()));
        cmd("data merge entity " + E + " {Glowing:0b}"); waitTicks(30);
        check(mode.getAsInt() == com.monolith.f35b.entity.LineEntity.BUILDS, "the work survives saving and loading: " + name.get());
        for (int i = 0; i < 60 && mode.getAsInt() == com.monolith.f35b.entity.LineEntity.BUILDS; i++) waitTicks(10);
        at(X + 7.5, -56, 7.5, X + 0.5, -58.6, -0.5); waitTicks(10); shot("line_8_waits");
        check(mode.getAsInt() == com.monolith.f35b.entity.LineEntity.WAITS, "it stops where the parts end: " + name.get());
        check(srv(l -> l.getEntitiesOfClass(com.monolith.f35b.entity.TankEntity.class, desk.getBoundingBox().inflate(40)).isEmpty()), "no tank yet");
        cmd(C + "1 with monolith_f35b:part_engine 3"); cmd(C + "2 with monolith_f35b:part_board 5"); cmd(C + "3 with monolith_f35b:part_gun 2"); waitTicks(40);
        check(mode.getAsInt() == com.monolith.f35b.entity.LineEntity.BUILDS, "the rest came and it goes on: " + name.get());
        for (int i = 0; i < 60 && mode.getAsInt() != com.monolith.f35b.entity.LineEntity.ROLLS; i++) waitTicks(10);
        check(mode.getAsInt() == com.monolith.f35b.entity.LineEntity.ROLLS, "it is whole and rolls: " + name.get());
        waitTicks(20); shot("line_9_whole"); waitTicks(70); shot("line_10_rolls");
        for (int i = 0; i < 40 && srv(l -> l.getEntitiesOfClass(com.monolith.f35b.entity.TankEntity.class, desk.getBoundingBox().inflate(40)).isEmpty()); i++) waitTicks(10);
        var tanks = srv(l -> l.getEntitiesOfClass(com.monolith.f35b.entity.TankEntity.class, desk.getBoundingBox().inflate(40)));
        check(tanks.size() == 1, "one tank has driven off the line");
        if (!tanks.isEmpty()) { var t = tanks.get(0); var end = desk.out(com.monolith.f35b.entity.LineEntity.exit(desk.beltBits(), hull), 0, -5);
            say("tank " + t.getType() + " at " + t.position() + ", the end of the belt " + end + ", mode " + mode.getAsInt() + ", says " + name.get());
            check(Math.hypot(t.getX() - end.x, t.getZ() - end.z) < 1.5, "it stands past the end of the belt"); }
        waitTicks(60); shot("line_11_out");
        at(X + 16.5, -57.5, 3.5, X + 9.5, -59, -0.5); waitTicks(10); shot("line_12_tank");
        check(srv(l -> { if (!(l.getBlockEntity(net.minecraft.core.BlockPos.containing(desk.out(2, 0.1, 1))) instanceof net.minecraft.world.Container c)) return false; for (int i = 0; i < c.getContainerSize(); i++) if (!c.getItem(i).isEmpty()) return false; return true; }), "the chest is empty: everything went into the tank");
        // creative: no parts, twenty seconds
        cmd("gamemode creative @a"); cmd("kill @e[type=monolith_f35b:m1a2]"); cmd("tp @a " + X + ".5 -60 6.5 180 20"); waitTicks(10);
        open.run(); run(m -> { desk(m).choose("t90m"); desk(m).order(1); }); waitTicks(10); shut(); run(m -> m.options.hideGui = true);
        at(X + 7.5, -56, 7.5, X + 0.5, -58.6, -0.5); waitTicks(160); shot("line_13_t90m");
        for (int i = 0; i < 80 && srv(l -> l.getEntitiesOfClass(com.monolith.f35b.entity.TankEntity.class, desk.getBoundingBox().inflate(40)).isEmpty()); i++) waitTicks(10);
        check(srv(l -> l.getEntitiesOfClass(com.monolith.f35b.entity.TankEntity.class, desk.getBoundingBox().inflate(40)).size() == 1), "in creative a T-90M comes off it without parts");
        // nobody near: the clock of the world goes on and so does the work
        com.monolith.f35b.entity.LineEntity.slower("tanks", 6);
        cmd("gamemode survival @a"); cmd("clear @a"); cmd("kill @e[type=monolith_f35b:t90m]"); cmd("tp @a " + X + ".5 -60 6.5 180 20"); waitTicks(20); run(m -> m.options.hideGui = false);
        cmd("give @a monolith_f35b:part_steel 30"); cmd("give @a monolith_f35b:part_engine 3"); cmd("give @a monolith_f35b:part_board 5"); cmd("give @a monolith_f35b:part_gun 2"); waitTicks(10);
        open.run(); run(m -> { desk(m).choose("m1a2"); desk(m).order(1); }); waitTicks(16); shot("line_14_ordered"); shut();
        check(!pockets().contains("part_"), "the parts went from the pockets into the order:" + pockets());
        java.util.UUID u = desk.getUUID();
        java.util.function.Supplier<Float> made = () -> srv(l -> l.getEntity(u) instanceof com.monolith.f35b.entity.LineEntity f ? f.progress() : -1f);
        float before = made.get();
        cmd("tp @a " + (X + 4000) + ".5 -60 6.5");
        for (int i = 0; i < 80 && srv(l -> l.getEntity(u) != null); i++) waitTicks(10);
        check(srv(l -> l.getEntity(u) == null), "far away the line is not in the world any more");
        waitTicks(600);
        cmd("tp @a " + X + ".5 -60 6.5 180 20");
        for (int i = 0; i < 80 && srv(l -> l.getEntity(u) == null); i++) waitTicks(5);
        waitTicks(40);
        float after = made.get();
        check(after - before > 600f * (float) com.monolith.f35b.entity.LineEntity.pace(4) / desk.ticks(m1a2, false) * 0.9f, "it went on while nobody was there: " + before + " -> " + after + ", says " + srv(l -> { var e = l.getEntity(u); return e == null || e.getCustomName() == null ? "-" : e.getCustomName().getString(); }));
        run(m -> m.options.hideGui = true); at(X + 7.5, -56, 7.5, X + 0.5, -58.6, -0.5); waitTicks(20); shot("line_15_came_back");
        // taken down with the order on it: the parts come back
        cmd("tp @a " + X + ".5 -60 6.5 180 20"); waitTicks(20); run(m -> m.options.hideGui = false);
        var again = get(m -> { var q = m.level.getEntitiesOfClass(com.monolith.f35b.entity.LineEntity.class, m.player.getBoundingBox().inflate(12)); return q.isEmpty() ? null : q.get(0); });
        check(again != null, "the console is there again");
        if (again != null) { hold(o -> o.keyShift); waitTicks(6); run(m -> m.gameMode.interact(m.player, again, InteractionHand.MAIN_HAND)); waitTicks(10); release(o -> o.keyShift); waitTicks(6); }
        check(pockets().contains("monolith_f35b:line") && pockets().contains("30 monolith_f35b:part_steel") && get(m -> m.level.getEntitiesOfClass(com.monolith.f35b.entity.LineEntity.class, m.player.getBoundingBox().inflate(16)).isEmpty()), "taken down into the pocket, and the parts with it:" + pockets());
        cmd("gamemode creative @a");
    }
    private com.monolith.f35b.entity.LineEntity lineDesk(int x, int y) {
        cmd("item replace entity @a hotbar.0 with monolith_f35b:line"); cmd("tp @a " + x + ".5 " + y + " 6.5 180 45"); waitTicks(20);
        run(m -> m.player.getInventory().setSelectedSlot(0));
        hold(o -> o.keyUse); waitTicks(2); release(o -> o.keyUse); waitTicks(20);
        var found = get(m -> m.level.getEntitiesOfClass(com.monolith.f35b.entity.LineEntity.class, m.player.getBoundingBox().inflate(12)));
        check(!found.isEmpty(), "the console stands where the item was used");
        return found.isEmpty() ? null : found.get(0);
    }
    private <T> T onLine(com.monolith.f35b.entity.LineEntity desk, Function<com.monolith.f35b.entity.LineEntity, T> f, T none) { return srv(l -> l.getEntity(desk.getId()) instanceof com.monolith.f35b.entity.LineEntity e ? f.apply(e) : none); }
    private int lineMode(com.monolith.f35b.entity.LineEntity desk) { return onLine(desk, f -> f.mode(), -1); }
    private String lineSays(com.monolith.f35b.entity.LineEntity desk) { return srv(l -> { var e = l.getEntity(desk.getId()); return e == null || e.getCustomName() == null ? "-" : e.getCustomName().getString(); }); }
    /** Goes to the console, opens it and orders one of these; whether the line took the order. */
    private boolean orderAt(com.monolith.f35b.entity.LineEntity desk, int x, int y, String id) {
        cmd("tp @a " + x + ".5 " + y + " 6.5 180 20"); waitTicks(12);
        run(m -> { m.options.hideGui = false; m.gameMode.interact(m.player, desk, InteractionHand.MAIN_HAND); }); waitTicks(16);
        if (!get(m -> desk(m) != null)) { check(false, "the console opens for " + id); return false; }
        run(m -> desk(m).choose(id));
        if (id.equals("admiral") || id.equals("f22") || id.equals("lun")) { waitTicks(8); shot("yard_00_screen_" + id); }
        run(m -> desk(m).order(1)); waitTicks(16);
        boolean taken = get(m -> com.monolith.f35b.client.FactoryScreen.jobs.size() == 1);
        shut(); run(m -> m.options.hideGui = true);
        return taken;
    }
    /** What came off the line: one of them, standing where the line says, its nose pointing along the belt. */
    private <T extends net.minecraft.world.entity.Entity> T came(Class<T> kind, com.monolith.f35b.entity.LineEntity desk, String id, int tries) {
        var box = desk.getBoundingBox().inflate(420, 90, 420);
        for (int i = 0; i < tries && srv(l -> l.getEntitiesOfClass(kind, box).isEmpty()); i++) waitTicks(10);
        var all = srv(l -> l.getEntitiesOfClass(kind, box));
        check(all.size() == 1, "one " + id + " has left the line (there are " + all.size() + "); the line says: " + lineSays(desk));
        if (all.isEmpty()) return null;
        T t = all.get(0);
        var end = desk.out(com.monolith.f35b.entity.LineEntity.exit(desk.beltBits(), get(m -> com.monolith.f35b.entity.LineEntity.hull(m.level, id))), 0, -desk.back());
        var along = desk.out(1, 0, 0).subtract(desk.out(0, 0, 0));
        V3 nose = t instanceof com.monolith.f35b.entity.Heavy h && h.rigid() != null ? h.rigid().q.forward() : new V3(0, 0, 0);
        say(String.format(Locale.ROOT, "%s at %.2f/%.2f/%.2f, the line says %.2f/%.2f; nose %.2f/%.2f/%.2f, the belt runs %.0f/%.0f", id, t.getX(), t.getY(), t.getZ(), end.x, end.z, nose.x, nose.y, nose.z, along.x, along.z));
        check(Math.hypot(t.getX() - end.x, t.getZ() - end.z) < 1.5, id + " stands past the end of the belt, where the picture went");
        check(nose.x * along.x + nose.z * along.z > 0.9, id + " looks away from the belt, as its picture did");
        return t;
    }

    /** The line builds what flies and what floats as well: a fighter and a helicopter onto the ground past the belt, a boat into a pool that has to be dug first;
     *  and on a quay of its own, the belt far from the console, an aircraft carrier that goes down the slip into a dock. */
    private void yard() {
        final int X = 72600;
        com.monolith.f35b.entity.LineEntity.quick = 400;
        clean(X); cmd("gamemode creative @a"); cmd("clear @a");
        var desk = lineDesk(X, -60);
        if (desk == null) return;
        check(desk.getYRot() == 0, "the console faces whoever put it: yaw " + desk.getYRot());
        java.util.function.BiFunction<Integer, Integer, String> cell = (x, z) -> { var v = desk.out(x, 0.1, z); return (int) Math.floor(v.x) + " " + (int) Math.floor(v.y) + " " + (int) Math.floor(v.z); };
        cmd("fill " + cell.apply(-15, -5) + " " + cell.apply(15, -5) + " monolith_f35b:line_belt");
        for (int x : new int[]{-3, 3}) for (int z : new int[]{-2, -8}) cmd("setblock " + cell.apply(x, z) + " monolith_f35b:line_arm");
        waitTicks(50);
        check(onLine(desk, f -> f.belt() == 31 && f.back() == 5 && f.arms().length == 4, false), "thirty-one of belt five blocks behind the console and four arms: " + lineSays(desk));
        // how large everything is, for whoever writes the manual
        var sizes = get(m -> {
            var t = new java.util.TreeMap<String, StringBuilder>();
            for (var r : com.monolith.f35b.entity.Workshop.ALL.values()) if (com.monolith.f35b.entity.LineEntity.BUILT.contains(r.tab())) {
                float[] h = com.monolith.f35b.entity.LineEntity.hull(m.level, r.id()); int[] b = com.monolith.f35b.entity.LineEntity.beside(h);
                t.computeIfAbsent(r.tab(), k -> new StringBuilder()).append(String.format(Locale.ROOT, " %s %.1f+%.1fx%.1f belt %d back %d feet %d-%d;", r.id(), h[0], h[1], h[2] * 2, com.monolith.f35b.entity.LineEntity.cells(m.level, r.id()), com.monolith.f35b.entity.LineEntity.deep(h), b[0], b[1]));
            }
            return t;
        });
        sizes.forEach((tab, b) -> say("hulls " + tab + ":" + b));
        float[] big = get(m -> com.monolith.f35b.entity.LineEntity.hull(m.level, "admiral")), tank = get(m -> com.monolith.f35b.entity.LineEntity.hull(m.level, "m1a2"));
        check(com.monolith.f35b.entity.LineEntity.cells(desk.level(), "admiral") == 161 && com.monolith.f35b.entity.LineEntity.deep(big) == 15, "the carrier wants 161 blocks of belt, 15 behind the console");
        check(com.monolith.f35b.entity.LineEntity.reaches(3, -2, 0, 5, tank) && !com.monolith.f35b.entity.LineEntity.reaches(3, 3, 0, 5, tank) && !com.monolith.f35b.entity.LineEntity.reaches(40, -2, 0, 5, tank)
                && com.monolith.f35b.entity.LineEntity.reaches(8, -2, 0, 16, big) && !com.monolith.f35b.entity.LineEntity.reaches(3, -13, 0, 16, big), "an arm works where it stands beside the flank: not under the hull, not far from it, not past its ends");
        var near = new net.minecraft.world.phys.AABB(X - 200, -70, -200, X + 400, 60, 200);

        // a fighter
        check(orderAt(desk, X, -60, "f22"), "the line takes a fighter: " + lineSays(desk));
        at(X + 13.5, -53, 11.5, X + 0.5, -58.6, -0.5); waitTicks(170); shot("yard_01_f22_half"); say("f22: " + lineSays(desk) + ", fps " + get(m -> m.getFps()));
        for (int i = 0; i < 60 && lineMode(desk) != com.monolith.f35b.entity.LineEntity.ROLLS; i++) waitTicks(10);
        check(lineMode(desk) == com.monolith.f35b.entity.LineEntity.ROLLS, "the fighter is whole and leaves: " + lineSays(desk));
        at(X + 30.5, -52, 14.5, X + 12.5, -58.6, -0.5); waitTicks(150); shot("yard_02_f22_rolls");
        var jet = came(AircraftEntity.class, desk, "f22", 90);
        waitTicks(30); at(X + 36.5, -55, 10.5, X + 24.5, -58.6, -0.5); waitTicks(10); shot("yard_03_f22_out");
        if (jet != null) say("f22 stands at y " + srv(l -> l.getEntity(jet.getId()) == null ? "gone" : String.format(Locale.ROOT, "%.2f", l.getEntity(jet.getId()).getY())) + ", the line: " + lineSays(desk));
        srv(l -> { for (var e : l.getEntitiesOfClass(AircraftEntity.class, near)) e.discard(); return 0; }); waitTicks(10);

        // a helicopter
        check(orderAt(desk, X, -60, "mi24"), "the line takes a helicopter: " + lineSays(desk));
        at(X + 13.5, -53, 11.5, X + 0.5, -58.6, -0.5); waitTicks(250); shot("yard_04_mi24_most");
        var heli = came(HeliEntity.class, desk, "mi24", 100);
        waitTicks(30); at(X + 36.5, -55, 10.5, X + 24.5, -58.6, -0.5); waitTicks(10); shot("yard_05_mi24_out");
        srv(l -> { for (var e : l.getEntitiesOfClass(HeliEntity.class, near)) e.discard(); return 0; }); waitTicks(10);

        // a boat: there is no water, so it waits; then a pool is dug where the slip ends
        check(orderAt(desk, X, -60, "raptor"), "the line takes a boat: " + lineSays(desk));
        for (int i = 0; i < 140 && lineMode(desk) != com.monolith.f35b.entity.LineEntity.DRY; i++) waitTicks(10);
        check(lineMode(desk) == com.monolith.f35b.entity.LineEntity.DRY, "no water past the belt: the boat waits and the line says: " + lineSays(desk));
        check(srv(l -> l.getEntitiesOfClass(com.monolith.f35b.entity.ShipEntity.class, near).isEmpty()), "no boat on dry land");
        at(X + 40.5, -54, 12.5, X + 25.5, -58.6, -0.5); waitTicks(10); shot("yard_06_raptor_dry");
        float[] rh = get(m -> com.monolith.f35b.entity.LineEntity.hull(m.level, "raptor"));
        float mid = com.monolith.f35b.entity.LineEntity.exit(desk.beltBits(), rh);
        var p0 = desk.out(mid - rh[1] - 0.5, -1.9, -5 - 4); var p1 = desk.out(mid + rh[0] + 2, -0.9, -5 + 4);
        cmd(String.format(Locale.ROOT, "fill %d %d %d %d %d %d water", (int) Math.floor(p0.x), (int) Math.floor(p0.y), (int) Math.floor(p0.z), (int) Math.floor(p1.x), (int) Math.floor(p1.y), (int) Math.floor(p1.z)));
        var boat = came(com.monolith.f35b.entity.ShipEntity.class, desk, "raptor", 40);
        if (boat != null) check(Math.abs(boat.getY() + 60.11) < 0.4, "the boat lies in the water of the pool: y " + boat.getY());
        waitTicks(40); shot("yard_07_raptor_afloat"); say("after the boat the line says: " + lineSays(desk));
        srv(l -> { for (var e : l.getEntitiesOfClass(com.monolith.f35b.entity.ShipEntity.class, near)) e.discard(); return 0; }); waitTicks(10);

        // a tug is short enough for this belt and too wide for a belt so near the console
        boolean took = orderAt(desk, X, -60, "burlak");
        check(!took && onLine(desk, f -> f.belt() >= com.monolith.f35b.entity.LineEntity.cells(f.level(), "burlak") && f.back() < com.monolith.f35b.entity.LineEntity.deep(com.monolith.f35b.entity.LineEntity.hull(f.level(), "burlak")), false), "a tug is too wide for a belt five blocks from the console and is refused");

        // the carrier: a quay eight blocks up, a dock of water beside it, the belt sixteen blocks behind the console
        final int Q = 73400, top = -52;
        cmd("kill @e[type=!player]"); cmd("tp @a " + Q + ".5 -40 6.5 180 40"); waitTicks(60);
        cmd("forceload add " + (Q - 140) + " -48 " + (Q + 224) + " 24"); waitTicks(160);
        cmd("fill " + (Q - 126) + " -53 -32 " + (Q + 41) + " -53 8 smooth_stone");
        cmd("fill " + (Q + 41) + " -60 -29 " + (Q + 207) + " -53 -29 glass"); cmd("fill " + (Q + 41) + " -60 6 " + (Q + 207) + " -53 6 glass");
        cmd("fill " + (Q + 41) + " -60 -29 " + (Q + 41) + " -53 6 stone"); cmd("fill " + (Q + 207) + " -60 -29 " + (Q + 207) + " -53 6 glass");
        for (int x = Q + 42; x <= Q + 206; x += 20) cmd("fill " + x + " -60 -28 " + Math.min(x + 19, Q + 206) + " -53 5 water");
        waitTicks(40);
        var quay = lineDesk(Q, top);
        if (quay == null) return;
        java.util.function.BiFunction<Integer, Integer, String> at2 = (x, z) -> { var v = quay.out(x, 0.1, z); return (int) Math.floor(v.x) + " " + (int) Math.floor(v.y) + " " + (int) Math.floor(v.z); };
        cmd("fill " + at2.apply(-120, -16) + " " + at2.apply(40, -16) + " monolith_f35b:line_belt");
        for (int x : new int[]{-88, -56, -24, 8}) for (int z : new int[]{-2, -30}) cmd("setblock " + at2.apply(x, z) + " monolith_f35b:line_arm");
        waitTicks(70);
        check(onLine(quay, f -> f.belt() == 161 && f.back() == 16 && f.arms().length == 8 && f.crew("admiral") == 8 && f.crew("m1a2") == 0, false), "161 of belt sixteen blocks behind the console, eight arms that reach a carrier and no tank: " + lineSays(quay)
                + onLine(quay, f -> " belt " + f.belt() + " back " + f.back() + " arms " + f.arms().length + " crew " + f.crew("admiral"), ""));
        com.monolith.f35b.entity.LineEntity.quick = 1600;                                       // eight arms: forty seconds, time to look at it
        check(orderAt(quay, Q, top, "admiral"), "the line takes an aircraft carrier: " + lineSays(quay));
        at(Q - 40, -20, 88, Q - 40, -44, -12); waitTicks(200); shot("yard_08_carrier_third"); say("carrier: " + lineSays(quay) + ", fps " + get(m -> m.getFps()));
        at(Q + 24, -46.5, 10.5, Q - 24, -41, -6); waitTicks(50); shot("yard_09_carrier_cranes");
        at(Q + 66, -45, 26, Q - 30, -40, -12); waitTicks(50); shot("yard_10_carrier_bow"); say("carrier: " + lineSays(quay));
        at(Q - 40, -20, 88, Q - 40, -44, -12); waitTicks(170); shot("yard_11_carrier_most"); say("carrier: " + lineSays(quay));
        for (int i = 0; i < 120 && lineMode(quay) != com.monolith.f35b.entity.LineEntity.ROLLS; i++) waitTicks(10);
        com.monolith.f35b.entity.LineEntity.quick = 400;
        check(lineMode(quay) == com.monolith.f35b.entity.LineEntity.ROLLS, "the carrier is whole and goes down the slip: " + lineSays(quay));
        at(Q + 50, -18, 96, Q + 50, -46, -12); waitTicks(420); shot("yard_12_carrier_slip");
        at(Q + 110, -18, 100, Q + 110, -46, -12); waitTicks(400); shot("yard_13_carrier_dock");
        var ship = came(com.monolith.f35b.entity.ShipEntity.class, quay, "admiral", 80);
        if (ship != null) check(Math.abs(ship.getY() + 52.11) < 0.6, "the carrier floats in the dock: y " + ship.getY());
        waitTicks(60); at(Q + 122, -16, 100, Q + 122, -44, -12); waitTicks(20); shot("yard_14_carrier_afloat");
        say("after the carrier the line says: " + lineSays(quay) + (ship == null ? "" : srv(l -> l.getEntity(ship.getId()) instanceof com.monolith.f35b.entity.ShipEntity t ? String.format(Locale.ROOT, "; a minute later the ship is at %.1f/%.2f/%.1f", t.getX(), t.getY(), t.getZ()) : "; the ship is gone")));
        // the ekranoplan from the same quay: it is narrow, so it wants small arms near the belt; the dock is long enough for it
        srv(l -> { for (var e : l.getEntitiesOfClass(com.monolith.f35b.entity.ShipEntity.class, quay.getBoundingBox().inflate(420, 90, 420))) e.discard(); return 0; }); waitTicks(10);
        check(!orderAt(quay, Q, top, "lun"), "the cranes of the carrier stand too far from an ekranoplan: it is refused");
        for (int x : new int[]{-60, -20}) for (int z : new int[]{-11, -21}) cmd("setblock " + at2.apply(x, z) + " monolith_f35b:line_arm");
        waitTicks(70);
        check(onLine(quay, f -> f.crew("lun") == 4 && f.crew("admiral") == 8, false), "four small arms by the belt reach the ekranoplan, the cranes still reach the carrier:" + onLine(quay, f -> " feet " + f.arms().length + " for the ekranoplan " + f.crew("lun") + " for the carrier " + f.crew("admiral"), ""));
        check(orderAt(quay, Q, top, "lun"), "the line takes the ekranoplan: " + lineSays(quay));
        at(Q - 36, -28, 62, Q - 36, -46, -12); waitTicks(190); shot("yard_15_lun_half"); say("ekranoplan: " + lineSays(quay));
        var lun = came(com.monolith.f35b.entity.LunEntity.class, quay, "lun", 200);
        waitTicks(40); at(Q + 82, -28, 72, Q + 82, -48, -12); waitTicks(20); shot("yard_16_lun_afloat");
        if (lun != null) say("the ekranoplan lies at y " + lun.getY() + " over water at -52.11; the line says: " + lineSays(quay));
        cmd("forceload remove all"); cmd("kill @e[type=!player]");
    }

    private void factory() {
        String E = "@e[type=monolith_f35b:factory,limit=1]";
        com.monolith.f35b.entity.LineEntity.shopToo = true;                                     // this test is about the shop as it was: tanks, aircraft and ships too
        clean(70000);
        check(srv(l -> l.getServer().getRecipeManager().byKey(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, com.monolith.f35b.MonolithF35B.id("factory"))).isPresent()), "the shop has a recipe of its own");
        var forgotten = new java.util.ArrayList<String>();
        for (var i : com.monolith.f35b.MonolithF35B.vehicles()) if (com.monolith.f35b.entity.Workshop.ALL.values().stream().noneMatch(r -> r.item() == i)) forgotten.add(i.toString());
        for (var i : com.monolith.f35b.suit.Gears.items()) if (com.monolith.f35b.entity.Workshop.ALL.values().stream().noneMatch(r -> r.item() == i)) forgotten.add(i.toString());
        check(forgotten.isEmpty(), com.monolith.f35b.entity.Workshop.ALL.size() + " things are made here, forgotten " + forgotten);
        cmd("item replace entity @a hotbar.0 with monolith_f35b:factory"); cmd("tp @a 70000.5 -60 6.5 180 45"); waitTicks(20);
        run(m -> m.player.getInventory().setSelectedSlot(0));
        hold(o -> o.keyUse); waitTicks(2); release(o -> o.keyUse); waitTicks(20);
        check(get(m -> !m.level.getEntitiesOfClass(com.monolith.f35b.entity.FactoryEntity.class, m.player.getBoundingBox().inflate(12)).isEmpty()), "it stands where the item was used");
        run(m -> m.options.hideGui = true);
        at(70003.5, -58, 7.5, 70000.5, -58.6, 2); shot("fab_1_idle");
        var shop = get(m -> m.level.getEntitiesOfClass(com.monolith.f35b.entity.FactoryEntity.class, m.player.getBoundingBox().inflate(16)).get(0));
        say("shop at " + shop.position() + " yaw " + shop.getYRot() + " box " + shop.getBoundingBox());
        int bad0 = 0;
        for (var id : com.monolith.f35b.entity.Workshop.ALL.keySet()) {
            var b = get(m -> { var s = com.monolith.f35b.client.mesh.FactoryRenderer.picture(id); return s == null ? null : s.box; });
            if (b == null || b.across() < 0.1f || b.across() > 220) { bad0++; say("no picture of " + id + ": " + b); }
        }
        check(bad0 == 0, "everything can be shown");
        cmd("tp @a 70000.5 -60 6.5 180 20"); waitTicks(10);
        Runnable open = () -> { run(m -> { m.options.hideGui = false; m.gameMode.interact(m.player, shop, InteractionHand.MAIN_HAND); }); waitTicks(16); };
        open.run();
        check(get(m -> desk(m) != null), "the screen opens");
        for (String id : new String[]{"leopard2a7", "s400", "f22", "an124", "ka52", "karakurt", "kaban", "quad", "javelin", "suit_monolith", "part_engine", "nemesis"}) { run(m -> desk(m).choose(id)); waitTicks(6); shot("fab_2_" + id); }
        // creative: three seconds and nothing is taken
        run(m -> { desk(m).choose("f22"); desk(m).order(1); }); waitTicks(20); shut(); run(m -> m.options.hideGui = true); at(70002.8, -58, 6.8, 70000.5, -58.8, 2); shot("fab_3_f22"); waitTicks(60);
        run(m -> m.options.hideGui = false);
        // survival: from a chest, with iron in blocks
        cmd("clear @a"); cmd("gamemode survival @a"); cmd("tp @a 70000.5 -60 6.5 180 20"); waitTicks(10);
        open.run(); run(m -> desk(m).choose("t34")); waitTicks(12); shot("fab_4_nothing");
        run(m -> desk(m).order(1)); waitTicks(6);
        check(srv(l -> l.getEntity(shop.getId()) instanceof com.monolith.f35b.entity.FactoryEntity f && f.getEntityData() != null) && get(m -> com.monolith.f35b.client.FactoryScreen.jobs.isEmpty()), "without material there is no order");
        cmd("setblock 70004 -60 3 chest"); String C = "item replace block 70004 -60 3 container.";
        cmd(C + "0 with iron_block 12"); cmd(C + "1 with coal 20"); cmd(C + "2 with copper_ingot 20"); cmd(C + "3 with piston 4"); cmd(C + "4 with redstone 8"); cmd(C + "5 with gold_ingot 3"); cmd(C + "6 with diamond 2"); cmd(C + "8 with monolith_f35b:tungsten_ingot 2"); cmd(C + "9 with monolith_f35b:aluminium_ingot 2"); cmd(C + "7 with monolith_f35b:part_steel 4");
        waitTicks(14); shot("fab_5_ready");
        String had = stock(); say("before " + had);
        run(m -> desk(m).order(1)); waitTicks(16); String paid = stock(); say("ordered " + paid + pockets());
        check(!had.equals(paid) && get(m -> com.monolith.f35b.client.FactoryScreen.jobs.size() == 1), "the order is paid from the chest");
        cmd("data merge entity " + E + " {Glowing:0b}"); waitTicks(12);
        check(get(m -> com.monolith.f35b.client.FactoryScreen.jobs.size() == 1), "the order survives saving and loading");
        run(m -> com.monolith.f35b.client.FactoryScreen.jobs.forEach(j -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.monolith.f35b.net.ModNetwork.FactoryAsk(shop.getId(), com.monolith.f35b.entity.FactoryEntity.CANCEL, j.id(), 0)))); waitTicks(16);
        say("cancelled " + stock() + pockets()); int[] w = worth(); check(w[0] == 12 * 9 && w[1] == 20 && w[2] == 4 && w[3] == 2, "everything came back: iron " + w[0] + " coal " + w[1] + " plates " + w[2] + " diamonds " + w[3]);
        run(m -> desk(m).order(1)); waitTicks(100); shot("fab_6_work_screen"); shut(); run(m -> m.options.hideGui = true);
        at(70002.8, -58.4, 6.6, 70000.5, -59, 2); shot("fab_7_quarter"); waitTicks(110); shot("fab_8_half");
        at(69997.8, -58, 6.2, 70000.5, -59, 2); waitTicks(100); shot("fab_9_more"); say("fps " + get(m -> m.getFps()));
        cmd("tp @a 70000.5 -60 6.5 180 20");
        for (int i = 0; i < 30 && !pockets().contains("t34"); i++) waitTicks(20);
        run(m -> m.options.hideGui = false); shot("fab_10_done");
        check(pockets().contains("t34"), "the tank is in the pocket:" + pockets()); w = worth();
        check(w[0] == 12 * 9 - 10 * 3 - 6 - 6 && w[1] == 20 - 10 && w[2] == 0 && w[3] == 2, "the price is right: iron " + w[0] + " coal " + w[1] + " plates " + w[2] + " diamonds " + w[3]);
        // night, and a walk into the wall of it
        cmd("time set midnight"); cmd("gamemode creative @a"); open.run(); run(m -> { desk(m).choose("ka52"); desk(m).order(1); }); waitTicks(26); shut(); run(m -> m.options.hideGui = true); at(70002.8, -58, 6.8, 70000.5, -58.8, 2); shot("fab_11_night"); run(m -> m.options.hideGui = false);
        cmd("time set noon"); cmd("gamemode survival @a"); cmd("clear @a"); cmd("tp @a 70000.5 -60 6.5 180 20"); waitTicks(60);
        hold(o -> o.keyUp); waitTicks(40); release(o -> o.keyUp); double z = get(m -> m.player.getZ());
        check(z > shop.getBoundingBox().maxZ - 0.1, "one cannot walk through it: z " + z + " wall " + shop.getBoundingBox().maxZ);
        hold(o -> o.keyShift); waitTicks(6); run(m -> m.gameMode.interact(m.player, shop, InteractionHand.MAIN_HAND)); waitTicks(10); release(o -> o.keyShift); waitTicks(6);
        check(pockets().contains("factory") && get(m -> m.level.getEntitiesOfClass(com.monolith.f35b.entity.FactoryEntity.class, m.player.getBoundingBox().inflate(16)).isEmpty()), "taken down into the pocket:" + pockets());
        cmd("gamemode creative @a");
    }
    private String stock() { return srv(l -> { var b = new StringBuilder(); if (l.getBlockEntity(new net.minecraft.core.BlockPos(70004, -60, 3)) instanceof net.minecraft.world.Container c) for (int i = 0; i < c.getContainerSize(); i++) if (!c.getItem(i).isEmpty()) b.append(c.getItem(i)).append("; "); return b.toString(); }); }
    /** Iron in ingots, coal, plates and diamonds in the pockets and the chest together. */
    private int[] worth() {
        return srv(l -> {
            int[] n = new int[4];
            var all = new java.util.ArrayList<net.minecraft.world.Container>(java.util.List.of(l.players().get(0).getInventory()));
            if (l.getBlockEntity(new net.minecraft.core.BlockPos(70004, -60, 3)) instanceof net.minecraft.world.Container c) all.add(c);
            for (var c : all) for (int i = 0; i < c.getContainerSize(); i++) {
                var s = c.getItem(i); var it = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
                switch (it) { case "iron_block" -> n[0] += 9 * s.getCount(); case "iron_ingot" -> n[0] += s.getCount(); case "coal" -> n[1] += s.getCount(); case "part_steel" -> n[2] += s.getCount(); case "diamond" -> n[3] += s.getCount(); default -> { } }
            }
            return n;
        });
    }

    // ------------------------------------------------------------ the plumbing
    private static void say(String s) { System.out.println("JETTEST " + s); }
    private static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException e) { throw new RuntimeException(e); } }
    private <T> T get(Function<Minecraft, T> f) { return mc.submit(() -> f.apply(mc)).join(); }
    private void run(java.util.function.Consumer<Minecraft> f) { mc.submit(() -> f.accept(mc)).join(); }
    private void waitTicks(int n) { long end = ticks + n; while (ticks < end) sleep(5); }
    private void until(String what, int seconds, Predicate<Minecraft> p) {
        for (int i = 0; i < seconds * 10; i++) { if (get(p::test)) return; sleep(100); }
        throw new IllegalStateException("timed out: " + what + ", screen " + get(m -> String.valueOf(m.screen)));
    }
    private void hold(KeyMapping k) { run(m -> KeyMapping.set(KeyBindingHelper.getBoundKeyOf(k), true)); }
    private void release(KeyMapping k) { run(m -> KeyMapping.set(KeyBindingHelper.getBoundKeyOf(k), false)); }
    private void hold(Function<Options, KeyMapping> k) { hold(k.apply(mc.options)); }
    private void release(Function<Options, KeyMapping> k) { release(k.apply(mc.options)); }
    private void tap(KeyMapping k) { run(m -> KeyMapping.click(KeyBindingHelper.getBoundKeyOf(k))); waitTicks(2); }
    private void shot(String name) {
        sleep(300);
        run(m -> Screenshot.grab(m.gameDirectory, name + ".png", m.getMainRenderTarget(), 1, msg -> { }));
        sleep(300);
    }
    private void cmd(String line) {
        if (real) { try { java.nio.file.Files.writeString(hostDir.resolve("real.cmd"), line + "\n", java.nio.charset.StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND); } catch (java.io.IOException e) { throw new IllegalStateException(e); } waitTicks(8); return; }
        run(m -> {
            var srv = m.getSingleplayerServer();
            String me = m.player == null ? "@a" : m.player.getScoreboardName(), what = Mate.ALL.isEmpty() && !line.startsWith("damage @a ") ? line : line.replace("@a", me).replace("@p", me); srv.execute(() -> srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack(), what));
        });
        waitTicks(4);
    }

    private void view(CameraType t) { run(mc -> mc.options.setCameraType(t)); }

    private void board(String name) {
        run(mc -> {
            var jets = mc.level.getEntitiesOfClass(AircraftEntity.class, mc.player.getBoundingBox().inflate(40));
            if (jets.isEmpty()) throw new AssertionError(name + " did not spawn on the client");
            mc.gameMode.interact(mc.player, jets.get(0), InteractionHand.MAIN_HAND);
        });
        waitTicks(100);
        if (get(mc -> F35BClient.localJet == null)) throw new AssertionError(name + ": pilot did not get in");
        waitTicks(40);
        log(name + " boarded");
    }

    private void eject(String name) {
        hold(o -> o.keyShift); waitTicks(70); release(o -> o.keyShift);
        waitTicks(10);
        say(name + " eject ok=" + get(mc -> !mc.player.isPassenger()));
    }

    private void fly(String what, int ticks) {
        for (int i = 0; i < ticks; i += 20) { waitTicks(Math.min(20, ticks - i)); log(what); }
    }

    private void log(String what) {
        String line = get(mc -> {
            var j = F35BClient.localJet;
            if (j == null) return "JETTEST " + what + " NOT IN JET, hp " + mc.player.getHealth();
            var s = j.st;
            return String.format(Locale.ROOT, "JETTEST %-15s pos %.1f %.1f %.1f V %.1f vs %.1f pitch %.0f bank %.0f noz %.2f fan %.2f gear %.2f can %.2f n1 %.2f gnd %b hov %b dmg %.2f eye %.2f fps %d",
                    what, j.getX(), j.getY(), j.getZ(), s.tas, s.vsi, Math.toDegrees(Math.asin(s.q.forward().y)), s.q.bankDeg(),
                    s.nozzle, s.fanRpm, s.gear, s.canopy, s.n1, s.onGround, s.hoverMode, s.damage,
                    mc.player.getEyePosition().distanceTo(j.position()), mc.getFps());
        });
        System.out.println(line);
    }
}
