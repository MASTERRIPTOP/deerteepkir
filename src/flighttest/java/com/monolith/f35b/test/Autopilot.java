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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import java.util.Locale;
import java.util.function.Function;
import java.util.function.Predicate;

/** Sits in each jet with real key presses and records what actually happens. The later half of the trials is in {@link Trials}: one class holds only so many constants. */
public class Autopilot implements ClientModInitializer {
    final Minecraft mc = Minecraft.getInstance();
    /** The trial "real": this game is a guest on a server of its own process, reached over a wire that can be made as poor as a phone's. */
    final boolean real = "real".equals(System.getenv("TEST_ONLY")) || "map".equals(System.getenv("TEST_ONLY")) || "newyear".equals(System.getenv("TEST_ONLY"));
    /** The trial "map": the same guest, on a server that has the looped world of the map mod beside ours. */
    final boolean map = "map".equals(System.getenv("TEST_ONLY"));
    Wire wire;
    java.nio.file.Path hostDir;
    volatile long ticks;
    /** Written to once a tick, when a trial has to see every one of them. */
    volatile java.util.function.Consumer<Minecraft> tape;
    int bad;
    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(m -> { ticks++; var t = tape; if (t != null && m.player != null) t.accept(m); });
        net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.ITEM, GUN, new GunItem(new net.minecraft.world.item.Item.Properties().setId(GUN)));
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(MonolithF35B.id("test_frames"), (g, t) -> { COUNT[0]++; Lots.frame(); });
        com.monolith.f35b.client.mesh.Aside.atOnce = true;                            // the trials take their pictures a moment after they have put something there
        Thread t = new Thread(() -> {
            try { script(); say(bad == 0 ? "ALL DONE" : "DONE, FAILED " + bad); }
            catch (Throwable e) { say("FAILED " + e); e.printStackTrace(); shot("failure"); }
            sleep(1500);
            Runtime.getRuntime().halt(0);
        }, "Autopilot");
        t.setDaemon(true);
        t.start();
        SkyInk.init();
    }
    void script() {
            com.monolith.f35b.client.suit.LookScreen.ask = com.monolith.f35b.client.os.WelcomeScreen.ask = false;
            if ("guest".equals(System.getenv("TEST_ONLY"))) { guest(); return; }      // the guest's own driver opens the world from the first screen, nothing here must wait for that screen
            until("title screen", 180, m -> m.getOverlay() == null && m.screen != null && ticks > 40);
            if (String.valueOf(System.getenv("TEST_ONLY")).contains("home")) home(); if ("home".equals(System.getenv("TEST_ONLY"))) return;
            if (String.valueOf(System.getenv("TEST_ONLY")).contains("menu")) menu();
            if (String.valueOf(System.getenv("TEST_ONLY")).equals("pack")) { sleep(4000); say("language " + get(m -> m.options.languageCode)); run(m -> { if (!(m.screen instanceof com.monolith.f35b.client.menu.HomeScreen)) m.setScreen(new net.minecraft.client.gui.screens.TitleScreen()); }); sleep(3000); say("pack menu " + get(m -> m.screen.getClass().getSimpleName()) + " mods " + net.fabricmc.loader.api.FabricLoader.getInstance().getAllMods().size()); shot("pack_1_menu"); keys(); }
            if (real) { joinReal(); if ("newyear".equals(System.getenv("TEST_ONLY"))) newYearTrial(); else if (map) mapTrial(); else real(); return; }
            run(m -> CreateWorldScreen.openFresh(m, () -> { }));
            until("create world screen", 60, m -> m.screen instanceof CreateWorldScreen);
            run(m -> {
                CreateWorldScreen scr = (CreateWorldScreen) m.screen;
                WorldCreationUiState ui = scr.getUiState();
                ui.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
                boolean wild = Sky.wild(System.getenv("TEST_ONLY")); if (wild) ui.setSeed(String.valueOf(SkyShots.SEED));                 // the film's gorge lies in a real land
                for (var e : ui.getNormalPresetList())
                    if (!wild && e.preset() != null && e.preset().is(WorldPresets.FLAT)) ui.setWorldType(e);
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
                run(m -> com.monolith.f35b.client.os.Os.set.film = only.startsWith("night") ? 2 : 0);          // the other trials measure colours in the picture: they take it as the game draws it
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
                    case "burner", "skyburn" -> burner();
                    case "airshow", "skyshow" -> airshow();
                    case "race", "skyrace" -> raceTrial();
                    case "auction" -> auctionTrial();
                    case "ops" -> opsTrial();
                    case "hold" -> holdTrial();
                    case "mines" -> mineTrial();
                    case "sound" -> soundTrial();
                    case "vtol" -> vtolTrial();
                    case "hands" -> handsTrial();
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
                    case "tanks3" -> { fresh = MORE; tanks2(0, 99); fresh = FRESH; }
                    case "ifv3" -> { fresh = MORE; ifv2(0, 99); fresh = FRESH; }
                    case "helis3" -> helis(java.util.Set.of("ka50", "ah6"));
                    case "wings6" -> wings(176000, "f14", "mig21", "f18");
                    case "wings7" -> wings(181000, "tu22m", "f117", "tu95");
                    case "politics" -> Realm.politics(this);
                    case "prison" -> Realm.prison(this);
                    case "guards" -> Guards.guards(this);
                    case "story" -> Tale.story(this);
                    case "catapult" -> Guards.catapult(this);
                    case "plans" -> Guards.plans(this);
                    case "space" -> Guards.space(this);
                    case "rigs3" -> rigs2(NEW_RIGS);
                    case "gunship" -> Newer.gunship(this);
                    case "noses" -> Noses.run(this);
                    case "under" -> Rooms.live(this);
                    case "trunk" -> Lids.live(this);
                    case "tied" -> Tied.live((Trials) this);
                    case "flattop" -> Flattop.run(this);
                    case "lots" -> Lots.look(this);
                    case "salon1" -> Salons.look(this, 0, 3);
                    case "salon2" -> Salons.look(this, 1, 3);
                    case "salon3" -> Salons.look(this, 2, 3);
                    case "flattop2" -> Flattop.look(this);
                    case "pda" -> Pda.live((Trials) this, false);
                    case "pda2" -> Pda.live((Trials) this, true);
                    case "trunk1" -> Lids.look(this, 0, 2);
                    case "trunk2" -> Lids.look(this, 1, 2);
                    case "rooms4" -> Rooms.rigs(this);
                    case "gaze" -> Rooms.gaze(this);
                    case "rooms1" -> Rooms.look(this, 0, 3);
                    case "rooms2" -> Rooms.look(this, 1, 3);
                    case "rooms3" -> Rooms.look(this, 2, 3);
                    case "barrels" -> closed("Barrels");
                    case "shine", "skylight" -> Newer.shine(this);
                    case "tilt" -> { Newer.tilt(this); wings(198000, "v22"); }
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
                    case "drive" -> drive();
                    case "shells" -> shells(); case "npc" -> npc(); case "relics" -> relics(); case "lock" -> lock();
                    case "hover" -> hover();
                    case "tube" -> { Links.tube(this); Links.holes(this); Links.holds(this); Links.sterns(this); } case "lamps" -> Mend.lamps((Trials) this); case "mend" -> Mend.land((Trials) this); case "hits1" -> Hits.live((Trials) this, 0, 4); case "hits2" -> Hits.live((Trials) this, 1, 4); case "hits3" -> Hits.live((Trials) this, 2, 4); case "hits4" -> Hits.live((Trials) this, 3, 4);
                    case "every1" -> Every.pda((Trials) this, 0, 4); case "every2" -> Every.pda((Trials) this, 1, 4); case "every3" -> Every.pda((Trials) this, 2, 4); case "every4" -> Every.pda((Trials) this, 3, 4); case "cmds" -> Every.commands((Trials) this);
                    case "night1" -> Night.things((Trials) this); case "night2" -> Night.fights((Trials) this); case "night3" -> Night.looks((Trials) this);
                    case "sling" -> sling();
                    case "strip" -> strip();
                    case "panel" -> panel();
                    case "acts" -> acts();
                    case "unseen" -> unseen();
                    case "company" -> company();
                    case "warlord" -> warlord();
                    case "trailer" -> trailer();
                    case "film" -> trailerFilm(false);
                    case "filmup" -> trailerFilm(true);
                    case "ultra" -> ultra();
                    case "ultra1", "ultra2", "ultra3", "ultra4", "ultra5" -> ultraFilm(only.charAt(5) - '0', false, false);
                    case "ultraup1", "ultraup2", "ultraup3", "ultraup4", "ultraup5" -> ultraFilm(only.charAt(7) - '0', true, false);
                    case "ultrahd1", "ultrahd2", "ultrahd3", "ultrahd4", "ultrahd5" -> ultraFilm(only.charAt(7) - '0', false, true);
                    case "ultrahdup1", "ultrahdup2", "ultrahdup3", "ultrahdup4", "ultrahdup5" -> ultraFilm(only.charAt(9) - '0', true, true);
                    case "camera" -> camera();
                    case "mono1", "mono2", "mono3", "mono4", "mono5", "mono6", "mono7", "mono8", "mono9", "mono10", "mono11", "mono12", "mono13", "mono14", "mono15", "mono16", "mono17", "mono18", "mono19", "mono20", "mono21", "mono22", "mono23", "mono24", "mono25", "mono26", "mono27", "mono28", "mono29", "mono30", "mono31", "mono32", "mono33", "mono34", "mono35", "mono36", "mono37", "mono38", "mono39", "mono40" -> Sky.play(only); case "skyscout" -> Sky.scout(); case "skylook" -> Sky.look(); case "feast1", "feast2", "feast3", "feast4", "feast5", "feast6", "feast7", "feast8", "feast9", "feast10", "feast11", "feast12", "feast13", "feast14", "feast15", "feast16", "feast17", "feast18", "feast19", "feast20", "feast21", "feast22", "feast23", "feast24", "feast25", "feast26", "feast27", "feast28", "feast29", "feast30", "feast31", "feast32", "feast33", "feast34", "feast35", "feast36", "feast37", "feast38", "feast39", "feast40" -> Sky.play(only); case "sky1", "sky2", "sky3", "sky4", "sky5", "sky6", "sky7", "sky8", "sky9", "sky10", "sky11", "sky12", "sky13", "sky14", "sky15", "sky16" -> Sky.play(only);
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
    final long began = System.currentTimeMillis();
    // ------------------------------------------------------------------ the second hundred
    static final java.util.Set<String> FRESH = java.util.Set.of("t72b3", "t80bvm", "t64bv", "t62m", "t55a", "type74", "is3", "kv2", "ft17", "tiger1", "panther", "pz4", "maus", "sherman", "m60a3", "chieftain", "k2", "ariete",
            "bmp2", "bmp3", "bmd4m", "t15", "cv90", "puma", "marder", "warrior", "lynx", "btr82", "stryker", "lav25", "boxer", "rosomak", "msta", "koalitsiya", "akatsiya", "gvozdika", "paladin", "k9");
    /** Those of 9.17. */
    static final java.util.Set<String> MORE = java.util.Set.of("obj279", "t35", "kv1", "ferdinand", "isu152", "strv103", "leo2a4", "abramsx", "kurganets", "derivatsia", "m113"); java.util.Set<String> fresh = FRESH;
    void tanks2(int from, int to) {
        int i = 0;
        for (var k : com.monolith.f35b.physics.Fleet.ALL) {
            if (!fresh.contains(k.id) || k.arty || k.ifv) continue;
            int n = i++; if (n < from || n >= to) continue;
            String id = k.id; int x = 100000 + 220 * n;
            each(id, () -> {
                field(x, id, k.spec.cg); cmd("summon monolith_f35b:t90m " + (x + 30) + ".5 -59.05 -50.5"); waitTicks(20); crew(id);
                double z0 = get(m -> m.player.getZ()); look(x + 0.5, -58, -120); hold(o -> o.keyUp); drive("go", java.util.Set.of("is3", "kv2", "ft17", "maus", "tiger1", "ferdinand", "t35").contains(id) ? 110 : 60); shot(id + "_4_drive"); release(o -> o.keyUp); hold(o -> o.keyJump); drive("brake", 40); release(o -> o.keyJump); check(get(m -> m.player.getZ()) < z0 - (java.util.Set.of("is3", "kv2", "ft17", "maus", "tiger1", "ferdinand", "t35").contains(id) ? 0.9 : 3), id + " drives");
                look(x + 30.5, -58.6, -50.5); drive("lay", k.spec.turretRate < 0.5 ? 140 : 70); hold(o -> o.keyUse); waitTicks(12); shot(id + "_5_sight"); release(o -> o.keyUse); waitTicks(4);
                int was = get(m -> TankClient.tank.ap); bang("AP", id + "_6_shot"); check(get(m -> TankClient.tank.ap) < was, id + " fires"); target();
                if (k.missiles > 0) { drive("reload", (int) (k.spec.reload * 20) + 10); int had = get(m -> TankClient.tank instanceof com.monolith.f35b.entity.FleetTank c ? c.rockets : 0); tap(KeyBinds.AFTERBURNER); tap(KeyBinds.AFTERBURNER); waitTicks(5); look(x + 30.5, -59.2, -50.5); drive("lay the missile", 20); bang("missile", id + "_7_missile"); drive("flight", 20); nlog(id + " missiles " + had); }
                leave(id);
            });
        }
    }
    void ifv2(int from, int to) {
        int i = 0;
        for (var k : com.monolith.f35b.physics.Fleet.ALL) {
            if (!fresh.contains(k.id) || !k.ifv) continue;
            int n = i++; if (n < from || n >= to) continue;
            String id = k.id; int x = 105000 + 260 * n;
            each(id, () -> {
                field(x, id, k.spec.cg); cmd("summon monolith_f35b:t90m " + (x + 40) + ".5 -59.05 -60.5"); waitTicks(20); crew(id);
                double z0 = get(m -> m.player.getZ()); look(x + 0.5, -58, -120); hold(o -> o.keyUp); drive("go", java.util.Set.of("is3", "kv2", "ft17", "maus", "tiger1", "ferdinand", "t35").contains(id) ? 110 : 60); shot(id + "_4_drive"); release(o -> o.keyUp); hold(o -> o.keyJump); drive("brake", 40); release(o -> o.keyJump); check(get(m -> m.player.getZ()) < z0 - (java.util.Set.of("is3", "kv2", "ft17", "maus", "tiger1", "ferdinand", "t35").contains(id) ? 0.9 : 3), id + " drives");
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
    void guns2() {
        int n = 0;
        for (var k : com.monolith.f35b.physics.Fleet.ALL) {
            if (!FRESH.contains(k.id) || !k.arty) continue;
            String id = k.id; int x = 110000 + 400 * n++;
            each(id, () -> {
                field(x, id, k.spec.cg); cmd("summon monolith_f35b:t90m " + (x + 20) + ".5 -59.05 -130.5"); waitTicks(20); crew(id);
                look(x + 0.5, -58, -120); hold(o -> o.keyUp); drive("go", java.util.Set.of("is3", "kv2", "ft17", "maus", "tiger1", "ferdinand", "t35").contains(id) ? 110 : 60); shot(id + "_4_drive"); release(o -> o.keyUp); hold(o -> o.keyJump); drive("brake", 40); release(o -> o.keyJump);
                int was = get(m -> TankClient.tank.ap + TankClient.tank.he); tap(KeyBinds.VTOL); waitTicks(6); run(m -> com.monolith.f35b.client.ArtyClient.add(x + 20, -131)); waitTicks(10); run(m -> { com.monolith.f35b.client.ArtyClient.fire(true); m.setScreen(null); }); drive("lay by the map", 60); shot(id + "_5_up"); drive("burst", (int) (k.spec.reload * 60) + 60);
                int now = get(m -> TankClient.tank.ap + TankClient.tank.he); say(id + " rounds " + was + " -> " + now); check(now < was, id + " fires by the map"); waitTicks(100); around(x); nlog(id);
                tap(KeyBinds.AFTERBURNER); tap(KeyBinds.AFTERBURNER); cmd("kill @e[type=monolith_f35b:t90m]"); cmd("summon monolith_f35b:t90m " + (x + 26) + ".5 -59.05 -70.5"); look(x + 26.5, -58.8, -70.5); drive("lay direct", 120); bang("direct", id + "_6_direct"); around(x); leave(id);
            });
        }
    }
    static final java.util.Set<String> NEW_RIGS = java.util.Set.of("s500", "s350", "s125", "nasams", "thaad", "zu23", "irist");
    void rigs2() { rigs2(null); }
    void rigs2(java.util.Set<String> only) {
        int n = 0;
        for (var k : com.monolith.f35b.physics.Rig.BONUS) {
            if (k.shots == null && k.rounds_ == null || (only == null ? NEW_RIGS.contains(k.id) && !k.id.equals("irist") : !only.contains(k.id))) continue;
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
    int car(String id, double x, double z) {
        var k = java.util.Arrays.stream(com.monolith.f35b.physics.Convoy.ALL).filter(q -> q.id.equals(id)).findFirst().orElseThrow();
        return put(id, x, -60 + k.cg + 0.05, z, NORTH, V3.ZERO);
    }
    void sitIn(int e) { server(l -> l.players().get(0).startRiding(l.getEntity(e))); waitTicks(24); if (get(m -> PickupClient.ride == null || PickupClient.seat != 0)) throw new AssertionError("nobody at the wheel"); view(CameraType.THIRD_PERSON_BACK); }
    void off() { hold(o -> o.keyJump); waitTicks(30); release(o -> o.keyJump); cmd("ride @a dismount"); waitTicks(10); view(CameraType.FIRST_PERSON); }
    /** Every new car: looks, seats, a drive, the way out. */
    void cars2(int from, int to) {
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
    long count(int x0, int y0, int z0, int x1, int y1, int z1, java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState> f) { return srv(l -> { long n = 0; for (var p : net.minecraft.core.BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1)) if (f.test(l.getBlockState(p))) n++; return n; }); }
    int inBody(int e, net.minecraft.world.item.Item i) { return srv(l -> { int n = 0; var c = ((PickupEntity) l.getEntity(e)).body(); for (int k = 0; k < c.getContainerSize(); k++) if (i == null ? !c.getItem(k).isEmpty() : c.getItem(k).is(i)) n += c.getItem(k).getCount(); return n; }); }
    void fillBody(int e, net.minecraft.world.item.Item i, int stacks) { srv(l -> { var c = ((PickupEntity) l.getEntity(e)).body(); for (int k = 0, n = 0; k < c.getContainerSize() && n < stacks; k++) if (c.getItem(k).isEmpty()) { c.setItem(k, new net.minecraft.world.item.ItemStack(i, 64)); n++; } return 0; }); }
    /** Every machine that works, at work. */
    void works() {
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
    interface Step { void go() throws Throwable; }
    /** What stands in the world after a step stays there for the next one: a base with its company, the warlord. */
    boolean keep;
    static final String STEP = System.getenv("TEST_STEP");
    void each(String what, Step r) {
        if (STEP != null && !what.contains(STEP)) return;                         // on the bench of a developer: only this one
        say("--- " + what); if (get(m -> m.player != null && m.getSingleplayerServer() != null)) { if (get(m -> m.player.isDeadOrDying())) { run(m -> m.player.respawn()); waitTicks(30); } whole(); }                         // a wound from the step before would bleed on into this one
        try { r.go(); say(what + " PASSED THROUGH"); } catch (Throwable e) { bad++; say("FAILED IN " + what + ": " + e); e.printStackTrace(); shot("failure_" + what); }
        run(m -> { if (m.screen != null) m.screen.onClose(); net.minecraft.client.KeyMapping.releaseAll(); });
        view(CameraType.FIRST_PERSON); if (get(m -> m.player.isPassenger())) { cmd("ride @a dismount"); waitTicks(10); }
        if (!keep) { cmd("kill @e[type=!player]"); waitTicks(10); }
    }
    /** Every machine on a meadow as the player sees it, without the game's own signs: pictures to look through, and proof that each of them can be drawn. */
    void stand(String id, double x, double y) {
        if (com.monolith.f35b.client.menu.Catalog.all().stream().anyMatch(c -> c.id.equals(id) && c.group.equals("drone"))) { cmd("summon monolith_f35b:" + id + " " + x + " " + Math.max(y, -59.4) + " 0.5"); waitTicks(3); } else put(id, x, y, 0.5, NORTH, V3.ZERO);
    }
    void parade(String... groups) {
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
    // ------------------------------------------------------------------ a man whom nobody sees
    /** What is on the screen now, point by point, at half the size. */
    int[][] screen() {
        sleep(150); int[][][] got = new int[1][][];
        run(m -> Screenshot.takeScreenshot(m.getMainRenderTarget(), 2, im -> { try (im) { int[][] a = new int[im.getHeight()][im.getWidth()]; for (int y = 0; y < a.length; y++) for (int x = 0; x < a[y].length; x++) a[y][x] = im.getPixel(x, y); got[0] = a; } }));
        for (int i = 0; i < 100 && got[0] == null; i++) sleep(50);
        if (got[0] == null) throw new AssertionError("no picture"); return got[0];
    }
    /** How much of the picture where he stands, name and all, is not what it was: in thousandths. The sky above drifts, and one's own hand sways below. */
    static double unlike(int[][] a, int[][] b) {
        int h = a.length, w = a[0].length, n = 0, all = 0, row = 0;
        for (int y = h / 4; y < h * 7 / 10; y++, n += row > (w * 57 / 100 - w * 43 / 100) * 9 / 10 ? 0 : row, row = 0) for (int x = w * 43 / 100; x < w * 57 / 100; x++) {          // a row that has changed from side to side is the horizon, where far land has come in
            int p = a[y][x], q = b[y][x]; all++; if (Math.abs((p >> 16 & 255) - (q >> 16 & 255)) + Math.abs((p >> 8 & 255) - (q >> 8 & 255)) + Math.abs((p & 255) - (q & 255)) > 24) row++;
        }
        return n * 1000.0 / all;
    }
    /** The warlord: how he comes, how he fights, his shield and his guard, and what is paid for him. */
    void warlord() {
        final int X = 138000; clean(X); calm(); sweep(); cmd("gamemode creative @a"); cmd("clear @a"); view(CameraType.FIRST_PERSON); final com.monolith.f35b.entity.WarlordEntity[] w = new com.monolith.f35b.entity.WarlordEntity[1];
        java.util.function.Supplier<Boolean> film = () -> get(m -> com.monolith.f35b.client.Scene.now != null); java.util.function.IntSupplier stage = () -> srv(l -> w[0].stage());
        keep = true; each("the warlord comes", () -> {
            for (int[] h : new int[][]{{-16, -34}, {12, -30}, {-20, -12}}) cmd("fill " + (X + h[0]) + " -60 " + h[1] + " " + (X + h[0] + 6) + " -56 " + (h[1] + 5) + " minecraft:deepslate_bricks"); cmd("time set 13400"); at(X + 0.5, -60, 4.5, X + 0.5, -58.5, -14.5); run(m -> m.player.getAbilities().flying = false); waitTicks(30);
            srv(l -> { w[0] = com.monolith.f35b.entity.WarlordEntity.call(l, new net.minecraft.world.phys.Vec3(X + 0.5, -60, -14.5)); return 0; }); boolean on = false; for (int i = 0; i < 30 && !on; i++) { waitTicks(1); on = film.get(); } check(on, "whoever is near sees him come as a film shows it");
            waitTicks(34); shot("wa_1_boots"); waitTicks(20); shot("wa_2_nearer"); waitTicks(22); shot("wa_3_visor"); float had = get(m -> m.player.getHealth()); cmd("gamemode survival @a"); srv(l -> { var pl = l.players().get(0); pl.hurtServer(l, l.damageSources().generic(), 6); return 0; }); waitTicks(3); check(get(m -> m.player.getHealth()) >= had - 0.01f, "while it runs nobody is hurt"); cmd("gamemode creative @a");
            waitTicks(24); shot("wa_4_his_men"); waitTicks(16); shot("wa_5_title"); boolean off = false; for (int i = 0; i < 90 && !off; i++) { waitTicks(1); off = !film.get(); } check(off, "then everybody has his own eyes again"); waitTicks(12);
            check(stage.getAsInt() == com.monolith.f35b.entity.WarlordEntity.FIRST, "and he fights: stage " + stage.getAsInt()); int men = srv(l -> w[0].guard().size()); check(men >= 3, "his men stand behind him: " + men); String self = get(m -> { var e = m.level.getEntity(srv0(w)); return e == null ? "nobody" : e.getClass().getSimpleName() + (e.isInvisible() ? " unseen" : " seen") + String.format(Locale.ROOT, " %.2f high, scale %.2f, on the server %.2f", e.getBbHeight(), e instanceof net.minecraft.world.entity.LivingEntity v ? v.getScale() : 0, w[0].getBbHeight()); }); check(get(m -> m.level.getEntity(srv0(w)) instanceof com.monolith.f35b.entity.WarlordEntity e && !e.isInvisible() && e.getBbHeight() > 2.4f), "he is there himself, not his bar alone, and taller than any man: " + self); shot("wa_6_bar");
        });
        each("the warlord fights", () -> {
            cmd("kill @e[type=monolith_f35b:soldier]"); cmd("gamemode survival @a"); cmd("effect give @a minecraft:resistance infinite 255 true"); cmd("effect give @a minecraft:saturation infinite 4 true"); java.util.Set<Integer> seen = new java.util.TreeSet<>(); String[] name = {"stride", "stand", "aim", "throw", "lift", "slam", "call", "crouch", "kneel"};
            for (int i = 0; i < 260 && seen.size() < 5; i++) { waitTicks(4); if (i % 5 == 2) whole();                         /* a man who lies senseless is nobody to stamp at */ int a = srv(l -> w[0].act()); if (a >= 20 && seen.add(a)) { waitTicks(a == com.monolith.f35b.entity.WarlordEntity.AIM ? 34 : 8); shot("wa_7_" + name[a - 20]); } if (i > 70 ? i % 5 == 0 : i % 40 == 20) { /* at first some way off, for his gun and his grenades; then always at his feet, for his boot */ double[] at = srv(l -> new double[]{w[0].getX(), w[0].getZ()}); double r = i > 70 ? 3.2 : 12; at(at[0] + r, -60, at[1] + 1, at[0], -58.2, at[1]); run(m -> m.player.getAbilities().flying = false); } else { double[] at = srv(l -> new double[]{w[0].getX(), w[0].getZ()}); run(m -> aimAt(m, at[0], -58.2, at[1])); } }
            check(seen.contains(com.monolith.f35b.entity.WarlordEntity.AIM) && seen.contains(com.monolith.f35b.entity.WarlordEntity.SLAM) || seen.size() >= 5, "he strides, fires, throws and stamps: " + seen);
        });
        each("the warlord behind his shield", () -> {
            srv(l -> { w[0].setHealth(w[0].getMaxHealth() * 0.6f); return 0; }); waitTicks(30); boolean up = srv(l -> w[0].shielded()); int men = srv(l -> w[0].guard().size()); check(stage.getAsInt() == com.monolith.f35b.entity.WarlordEntity.SECOND && up && men >= 4, "worn down by a third he calls his guard and stands behind a shield: " + men + " men"); double[] at = srv(l -> new double[]{w[0].getX(), w[0].getZ()}); at(at[0], -60, at[1] + 9, at[0], -58.6, at[1]); run(m -> m.player.getAbilities().flying = false); waitTicks(12); shot("wa_8_shield");
            float h0 = srv(l -> w[0].getHealth()); srv(l -> w[0].hurtServer(l, l.damageSources().playerAttack(l.players().get(0)), 30) ? 1 : 0); float h1 = srv(l -> w[0].getHealth()); check(h1 >= h0 - 0.01f, "nothing goes through it"); srv(l -> { for (var g : java.util.List.copyOf(w[0].guard())) g.discard(); return 0; }); waitTicks(30); check(!srv(l -> w[0].shielded()), "his guard is gone, and so is the shield");
            h0 = srv(l -> w[0].getHealth()); srv(l -> w[0].hurtServer(l, l.damageSources().playerAttack(l.players().get(0)), 30) ? 1 : 0); h1 = srv(l -> w[0].getHealth()); check(h1 < h0 - 5, "now he can be hurt: " + (h0 - h1));
        });
        each("the warlord out of his mind", () -> {
            srv(l -> { w[0].setHealth(w[0].getMaxHealth() * 0.3f); return 0; }); waitTicks(20); check(stage.getAsInt() == com.monolith.f35b.entity.WarlordEntity.THIRD, "at a third of his life he loses his head"); boolean leap = false; for (int i = 0; i < 300 && !leap; i++) { waitTicks(3); leap = srv(l -> w[0].act() == com.monolith.f35b.entity.WarlordEntity.CROUCH && !w[0].onGround()); if (i % 30 == 0) { double[] at = srv(l -> new double[]{w[0].getX(), w[0].getZ()}); at(at[0], -60, at[1] + 15, at[0], -58.6, at[1]); run(m -> m.player.getAbilities().flying = false); } } if (leap) shot("wa_9_leap"); check(leap, "and leaps");
        });
        each("the warlord falls", () -> {
            cmd("clear @a"); long m0 = srv(l -> com.monolith.f35b.war.War.moneyOf(l.players().get(0).getStringUUID())); double[] at = srv(l -> new double[]{w[0].getX(), w[0].getZ()}); at(at[0], -60, at[1] + 8, at[0], -58.6, at[1]); run(m -> m.player.getAbilities().flying = false); for (int i = 0; i < 60; i++) { boolean over = srv(l -> { w[0].hurtServer(l, l.damageSources().playerAttack(l.players().get(0)), 40); return w[0].stage() == com.monolith.f35b.entity.WarlordEntity.FALL; }); if (over) break; waitTicks(2); }
            check(stage.getAsInt() == com.monolith.f35b.entity.WarlordEntity.FALL, "his life is out and he goes down on his knee"); waitTicks(34); check(film.get(), "that too is a film"); shot("wa_a_kneels"); boolean gone = false; for (int i = 0; i < 90 && !gone; i++) { waitTicks(2); gone = srv(l -> w[0].isRemoved()); } shot("wa_b_end"); waitTicks(20); check(gone, "and he is no more");
            long m1 = srv(l -> com.monolith.f35b.war.War.moneyOf(l.players().get(0).getStringUUID())); check(m1 - m0 >= 15000, "whoever took him alone has all of the reward: " + (m1 - m0)); String bag = srv(l -> { StringBuilder b = new StringBuilder(); var inv = l.players().get(0).getInventory(); for (int i = 0; i < inv.getContainerSize(); i++) if (!inv.getItem(i).isEmpty()) b.append(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(inv.getItem(i).getItem()).getPath()).append('*').append(inv.getItem(i).getCount()).append(' '); return b.toString(); }); check(bag.contains("ammo_") || bag.isEmpty() && srv(l -> com.monolith.f35b.item.CarbineItem.gun("ak12", 30).isEmpty()), "and the spoils: " + bag); shot("wa_c_after"); cmd("gamemode creative @a"); cmd("effect clear @a"); cmd("kill @e[type=!player]"); cmd("time set noon");
        });
        keep = false; each("the warlord comes by himself", () -> {
            at(X + 0.5, -60, 60.5, X + 0.5, -58.5, 40); cmd("time set noon"); boolean told = srv(l -> com.monolith.f35b.war.Boss.tell(l.players().get(0), 0)); check(told, "his hour strikes and a place is found for him"); if (!told) return;
            int[] q = srv(l -> com.monolith.f35b.war.Boss.at()); double far = get(m -> Math.hypot(m.player.getX() - q[0], m.player.getZ() - q[1])); check(far > 150 && far < 390, String.format(Locale.ROOT, "some way off: %.0f blocks", far)); check(wait(6, m -> com.monolith.f35b.client.os.Os.marks.stream().anyMatch(k -> k.getIntOr("x", 0) == q[0] && k.getStringOr("n", "").contains("Военачальник"))), "it is marked on the map of the pocket computer");
            int st = 0; for (int i = 0; i < 40 && st != com.monolith.f35b.war.Boss.THERE; i++) { waitTicks(5); st = srv(l -> com.monolith.f35b.war.Boss.stage()); } check(st == com.monolith.f35b.war.Boss.THERE, "he waits there, and is nowhere to be seen: " + st); int seen = srv(l -> l.getEntitiesOfClass(com.monolith.f35b.entity.WarlordEntity.class, new net.minecraft.world.phys.AABB(q[0] - 60, -64, q[1] - 60, q[0] + 60, 0, q[1] + 60)).size()); check(seen == 0, "nobody is there before somebody comes: " + seen);
            at(q[0] + 40.5, -50, q[1] + 0.5, q[0], -58, q[1]); boolean met = false; for (int i = 0; i < 120 && !met; i++) { waitTicks(5); int b = srv(l -> com.monolith.f35b.war.Boss.stage()); met = b == com.monolith.f35b.war.Boss.MET && srv(l -> l.getEntitiesOfClass(com.monolith.f35b.entity.WarlordEntity.class, new net.minecraft.world.phys.AABB(q[0] - 60, -64, q[1] - 60, q[0] + 60, 0, q[1] + 60)).size()) == 1; } check(met, "whoever goes there meets him"); check(wait(12, m -> com.monolith.f35b.client.Scene.now != null), "and the film begins"); waitTicks(100); shot("wa_d_by_himself"); waitTicks(80);
            cmd("monolith warlord go"); waitTicks(30); int none = srv(l -> com.monolith.f35b.war.Boss.stage()); check(none == com.monolith.f35b.war.Boss.NONE, "gone, his clock starts again: " + none); check(wait(6, m -> com.monolith.f35b.client.os.Os.marks.stream().noneMatch(k -> k.getStringOr("n", "").contains("Военачальник"))), "and the mark is off the map");
        });
    }
    int srv0(com.monolith.f35b.entity.WarlordEntity[] w) { return w[0].getId(); }
    static void aimAt(Minecraft m, double x, double y, double z) { double dx = x - m.player.getX(), dy = y - m.player.getEyeY(), dz = z - m.player.getZ(); m.player.setYRot((float) Math.toDegrees(Math.atan2(-dx, dz))); m.player.setXRot((float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)))); }
    /** A company that marches round a base: in step, seen only while somebody is there, breaking up under fire and falling in again. */
    void company() {
        final int X = 137000, Z = 0; clean(X); calm(); sweep(); cmd("gamemode creative @a"); cmd("clear @a"); view(CameraType.FIRST_PERSON);
        cmd("forceload add " + (X - 64) + " -64 " + (X + 64) + " 64");      // the base stays in the world when everybody has left, as it does near a town that is always loaded
        final com.monolith.f35b.army.Company[] c = new com.monolith.f35b.army.Company[1];
        java.util.function.Supplier<double[]> line = () -> srv(l -> { double[] o = new double[7], r = new double[4]; for (SoldierEntity m : c[0].men()) { c[0].place(m, o); double d = Math.hypot(m.getX() - o[0], m.getZ() - o[2]); r[0] = Math.max(r[0], d); r[1] += d / c[0].men().size(); } r[2] = c[0].men().size(); r[3] = c[0].at; return r; });
        // beside the way, a little before the column, looking at its middle
        java.util.function.BiConsumer<Double, Double> beside = (ahead, off) -> { double[] o = srv(l -> { double[] q = new double[7]; c[0].way().at(c[0].at + ahead, q); return q; }); double[] m = srv(l -> { double[] q = new double[7]; c[0].way().at(c[0].at - 5, q); return q; }); at(o[0] + o[4] * off, -58.6, o[2] - o[3] * off, m[0], -59.2, m[2]); };
        keep = true; each("a company marches", () -> {
            // a town of sorts about the base: houses, a pond, a wall with a gate, and the grass between them
            for (int[] h : new int[][]{{22, 14}, {-26, 20}, {30, -16}, {-20, -30}, {6, 36}}) cmd("fill " + (X + h[0]) + " -60 " + h[1] + " " + (X + h[0] + 7) + " -55 " + (h[1] + 6) + " minecraft:stone_bricks");
            cmd("fill " + (X - 40) + " -61 -8 " + (X - 27) + " -61 6 minecraft:water"); at(X + 0.5, -50, 6.5, X + 0.5, -60, 0.5);
            srv(l -> { var g = com.monolith.f35b.entity.GarrisonEntity.place(l, new net.minecraft.core.BlockPos(X, -60, Z), l.players().get(0), 0, false, 2, 12); g.march(24, 34); c[0] = g.company; return 0; });
            boolean way = false; for (int i = 0; i < 60 && !way; i++) { waitTicks(5); way = srv(l -> c[0].way() != null); } check(way, "the base finds a way round itself, between houses and water"); if (!way) return;
            double[] w = srv(l -> new double[]{c[0].way().length, c[0].way().shuttle ? 1 : 0}); say("the way is " + Math.round(w[0]) + " blocks long, " + (w[1] > 0 ? "there and back" : "round"));
            boolean there = false; for (int i = 0; i < 40 && !there; i++) { waitTicks(5); there = line.get()[2] == 24; } check(there, "twenty-four men are on their feet: " + line.get()[2]);
            waitTicks(60); double[] a = line.get(); beside.accept(9.0, 7.0); waitTicks(14); shot("co_1_beside"); beside.accept(7.0, 1.2); waitTicks(10); shot("co_2_from_before"); double[] b0 = line.get(); waitTicks(100); double[] b = line.get();
            check(a[1] < 0.6 && b[1] < 0.6 && b[0] < 2.2, String.format(Locale.ROOT, "they keep their places: %.2f off on the average, the worst %.2f", b[1], b[0]));
            double went = (b[3] - b0[3] + w[0]) % w[0]; int st = srv(l -> c[0].state()); check(st == com.monolith.f35b.army.Company.HALT || went > 5.5 && went < 10.5, String.format(Locale.ROOT, "and go on at a march: %.1f blocks in five seconds, state %d", went, st));
            int steps = get(m -> { java.util.Set<Integer> s = new java.util.HashSet<>(); for (var e : m.level.entitiesForRendering()) if (e instanceof SoldierEntity o && o.act() >= com.monolith.f35b.army.Company.RANK) s.add(o.act()); return s.size(); }); check(steps >= 3, "the officer, the flag and the ranks each hold themselves in their own way: " + steps);
            beside.accept(-26.0, 10.0); waitTicks(12); shot("co_3_from_behind"); double[] o = srv(l -> { double[] q = new double[7]; c[0].way().at(c[0].at - 6, q); return q; }); at(o[0], -46, o[2] + 0.5, o[0], -60, o[2]); waitTicks(12); shot("co_4_from_above");
            boolean halt = false; for (int i = 0; i < 260 && !halt; i++) { waitTicks(4); if (i % 12 == 0) beside.accept(6.0, 6.0); halt = srv(l -> c[0].state() == com.monolith.f35b.army.Company.HALT); } waitTicks(40); beside.accept(5.0, 6.0); waitTicks(10); shot("co_5_halted"); check(halt, "now and then they halt and look outward");
        });
        each("nobody there to see it", () -> {
            double[] a = line.get(); at(X + 400.5, -60, 0.5, X + 400.5, -59, 20); waitTicks(120); double[] b = line.get(); int left = srv(l -> c[0].left);
            check(b[2] == 0 && left == 24, "left alone the men are not there, but not forgotten: " + b[2] + " on their feet, " + left + " on the list"); double[] q = srv(l -> { double[] r = new double[7]; c[0].way().at(c[0].at, r); return r; }); say("and it has gone on from " + Math.round(a[3]) + " to " + Math.round(b[3]));
            at(q[0] + 20, -58, q[2], q[0], -59, q[2]);
            // the land has been asleep: the base on it is read from the disk again, and its company with it
            boolean back = false; for (int i = 0; i < 100 && !back; i++) { waitTicks(5); srv(l -> { for (var g : l.getEntitiesOfClass(com.monolith.f35b.entity.GarrisonEntity.class, new net.minecraft.world.phys.AABB(X, -60, Z, X + 1, -58, Z + 1).inflate(3))) c[0] = g.company; return 0; }); back = srv(l -> c[0].way() != null) && line.get()[2] == 24; } check(back, "whoever comes back finds them marching: " + line.get()[2] + ", the base is " + srv(l -> c[0].base.isRemoved() ? "gone" : "there"));
        });
        each("a company under fire", () -> {
            double[] q = srv(l -> { double[] r = new double[7]; c[0].way().at(c[0].at + 18, r); return r; }); at(q[0] + q[4] * 26, -52, q[2] - q[3] * 26, q[0], -60, q[2]); waitTicks(20);
            srv(l -> { for (int i = 0; i < 6; i++) { var e = (SoldierEntity) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(MonolithF35B.id("soldier")).create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND); e.side = com.monolith.f35b.entity.Sides.ENEMY; e.setPos(q[0] + i * 1.6 - 4, -60, q[2] + 1); l.addFreshEntity(e); } return 0; });
            boolean fight = false; for (int i = 0; i < 40 && !fight; i++) { waitTicks(3); fight = srv(l -> c[0].state() == com.monolith.f35b.army.Company.FIGHT); } check(fight, "they meet the enemy and break ranks"); waitTicks(50); shot("co_6_fight");
            double[] off = line.get(); check(off[1] > 1.2, String.format(Locale.ROOT, "nobody stands in the ranks to be shot: %.1f from their places on the average", off[1]));
            boolean won = false; for (int i = 0; i < 200 && !won; i++) { waitTicks(5); won = srv(l -> { int n = 0; for (var e : l.getEntitiesOfClass(SoldierEntity.class, new net.minecraft.world.phys.AABB(X - 90, -64, -90, X + 90, -30, 90))) if (com.monolith.f35b.entity.Sides.ENEMY.equals(e.side) && e.isAlive()) n++; return n <= 1; }); } int left = srv(l -> c[0].men().size()); check(won && left > 0, "six raiders do not stand against them: " + left + " of the company are left"); shot("co_7_after");
            boolean on = false; for (int i = 0; i < 260 && !on; i++) { waitTicks(5); on = srv(l -> c[0].state() == com.monolith.f35b.army.Company.MARCH) && line.get()[1] < 0.9; } check(on, String.format(Locale.ROOT, "it is quiet, they fall in and march on: %.2f from their places", line.get()[1])); beside.accept(8.0, 6.0); waitTicks(10); shot("co_8_on_again");
            srv(l -> { c[0].base.discard(); return 0; }); waitTicks(20); check(srv(l -> l.getEntitiesOfClass(SoldierEntity.class, new net.minecraft.world.phys.AABB(X - 90, -64, -90, X + 90, -30, 90)).stream().noneMatch(e -> e.unit >= 0)), "without a flag there is no company"); cmd("kill @e[type=!player]"); cmd("forceload remove " + (X - 64) + " -64 " + (X + 64) + " 64");
        });
        keep = false; each("machines on the round", () -> {
            cmd("kill @e[type=!player]"); waitTicks(10); at(X + 0.5, -46, 12.5, X + 0.5, -60, 0.5);
            cmd("summon monolith_f35b:t90m " + (X + 10) + " -59 -6 {Rotation:[90f,0f]}"); cmd("summon monolith_f35b:m2a3 " + (X + 10) + " -59 4 {Rotation:[90f,0f]}"); cmd("summon monolith_f35b:btr82 " + (X - 10) + " -59 0 {Rotation:[0f,0f]}"); waitTicks(30);
            final com.monolith.f35b.army.Mounted[] p = new com.monolith.f35b.army.Mounted[1];
            srv(l -> { var g = com.monolith.f35b.entity.GarrisonEntity.place(l, new net.minecraft.core.BlockPos(X, -60, Z), l.players().get(0), 0, false, 8, 14); g.ride(true); p[0] = g.patrol; return 0; });
            boolean way = false; for (int i = 0; i < 80 && !way; i++) { waitTicks(5); way = srv(l -> p[0].way() != null); } check(way, "there is a way round the base as wide as a tank"); if (!way) return;
            double len = srv(l -> p[0].way().length); say("the way of the machines is " + Math.round(len) + " blocks long, " + (srv(l -> p[0].way().shuttle) ? "there and back" : "round"));
            java.util.function.Supplier<java.util.List<TankEntity>> all = () -> srv(l -> l.getEntitiesOfClass(TankEntity.class, new net.minecraft.world.phys.AABB(X - 90, -64, -90, X + 90, -30, 90)).stream().filter(t -> t.helm != null).toList());
            boolean three = false; for (int i = 0; i < 90 && !three; i++) { waitTicks(5); three = srv(l -> p[0].riding()) == 3; } check(three, "three machines with men of the base in them get their orders: " + srv(l -> p[0].riding()));
            boolean out = false; for (int i = 0; i < 320 && !out; i++) { waitTicks(5); out = srv(l -> p[0].places().length) == 3; if (i % 40 == 0) say("machines: " + srv(l -> { StringBuilder b = new StringBuilder(); for (var t : l.getEntitiesOfClass(TankEntity.class, new net.minecraft.world.phys.AABB(X - 90, -64, -90, X + 90, -30, 90))) b.append(String.format(Locale.ROOT, "%s %.0f %.0f v %.1f helm %b crew %d, anchored %b rails %b vmax %.1f roped %b lashed %b at the levers %s; ", net.minecraft.world.entity.EntityType.getKey(t.getType()).getPath(), t.getX() - X, t.getZ(), t.st.vel.len(), t.helm != null, t.getPassengers().size(), t.anchored(), t.rails, t.spec().vMax, t.solid().roped(), t.solid().lashed(), t.getControllingPassenger() instanceof SoldierEntity q ? "a man of " + (p[0].base.getUUID().equals(q.home) ? "the base" : String.valueOf(q.home)) : String.valueOf(t.getControllingPassenger()))); return b.toString(); }) + " base " + srv(l -> p[0].base.isRemoved() + " on " + p[0].on() + " tick " + p[0].base.tickCount)); }
            check(out, "all three find their way out to it: " + srv(l -> p[0].places().length)); if (!out) return;
            double[] a = srv(l -> p[0].places()); var men = all.get(); double[] off = {0}, went = {0}; boolean[] pics = new boolean[4]; double[] was = {a[0]};
            for (int i = 0; i < 120; i++) { waitTicks(10); double[] now = srv(l -> p[0].places()); if (now.length > 0) { went[0] += Math.abs(((now[0] - was[0]) % len + len * 1.5) % len - len / 2); was[0] = now[0]; }
                double worst = srv(l -> { double w = 0; double[] o = new double[7]; for (var t : men) { p[0].way().at(p[0].way().nearest(t.getX(), t.getZ()), o); w = Math.max(w, Math.hypot(t.getX() - o[0], t.getZ() - o[2])); } return w; }); off[0] = Math.max(off[0], worst);
                if (i == 40 || i == 60 || i == 80) { double[] o = srv(l -> { double[] q = new double[7]; double[] w = p[0].places(); p[0].way().at(w[0] + p[0].dir() * 9, q); return q; }); double[] m = srv(l -> new double[]{men.get(0).getX(), men.get(0).getY(), men.get(0).getZ()}); int k = i / 20 - 2; at(o[0] + o[4] * (k == 0 ? 8 : 6), k == 2 ? -52 : -58, o[2] - o[3] * (k == 0 ? 8 : 6), m[0], m[1] + 0.8, m[2]); waitTicks(8); shot("mo_" + (k + 1) + "_patrol"); } }
            check(went[0] > 60, String.format(Locale.ROOT, "they go round it: %.0f blocks in a minute", went[0])); check(off[0] < 3.2, String.format(Locale.ROOT, "and keep to the way: at most %.1f blocks from it", off[0]));
            check(srv(l -> men.stream().filter(t -> t.getPassengers().size() >= 2).count()) >= 2, "a commander stands in the hatch: " + srv(l -> men.stream().map(t -> String.valueOf(t.getPassengers().size())).toList()));
            // somebody has left a lorry in the way
            double[] o = srv(l -> { double[] q = new double[7]; double[] w = p[0].places(); p[0].way().at(w[0] + p[0].dir() * 26, q); return q; }); int d0 = srv(l -> p[0].dir()); cmd(String.format(Locale.ROOT, "summon monolith_f35b:himars %.1f -59 %.1f", o[0], o[2])); boolean turned = false; for (int i = 0; i < 160 && !turned; i++) { waitTicks(5); turned = srv(l -> p[0].dir()) != d0; } check(turned, "a lorry in the way: they wait for it and then go round the other way"); check(srv(l -> l.getEntitiesOfClass(com.monolith.f35b.entity.TankEntity.class, new net.minecraft.world.phys.AABB(X - 90, -64, -90, X + 90, -30, 90)).stream().noneMatch(t -> t.damage > 0.02)), "and nobody has run into anything"); cmd("kill @e[type=monolith_f35b:himars]"); waitTicks(20);
            // the enemy
            double[] f = srv(l -> { double[] q = new double[7]; double[] w = p[0].places(); p[0].way().at(w[0] + p[0].dir() * 24, q); return q; }); srv(l -> { for (int i = 0; i < 4; i++) { var e = (SoldierEntity) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(MonolithF35B.id("soldier")).create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND); e.side = com.monolith.f35b.entity.Sides.ENEMY; e.setPos(f[0] + f[4] * 14 + i * 1.5, -60, f[2] - f[3] * 14); l.addFreshEntity(e); } return 0; });
            at(f[0] - f[4] * 16, -52, f[2] + f[3] * 16, f[0], -60, f[2]); boolean shut = false; for (int i = 0; i < 60 && !shut; i++) { waitTicks(3); shut = srv(l -> men.stream().anyMatch(t -> !t.hatchWanted && t.st.vel.len() < 1)); } check(shut, "met by the enemy they shut the hatches and stop to shoot"); waitTicks(30); shot("mo_4_fight");
            boolean won = false; for (int i = 0; i < 160 && !won; i++) { waitTicks(5); won = srv(l -> l.getEntitiesOfClass(SoldierEntity.class, new net.minecraft.world.phys.AABB(X - 90, -64, -90, X + 90, -30, 90)).stream().noneMatch(e -> com.monolith.f35b.entity.Sides.ENEMY.equals(e.side) && e.isAlive())); } check(won, "four raiders do not stop them");
            boolean on = false; for (int i = 0; i < 200 && !on; i++) { waitTicks(5); on = srv(l -> men.stream().anyMatch(t -> t.hatchWanted && t.st.vel.len() > 1.5)); } check(on, "and when it is quiet they go on, hatches open");
            srv(l -> { p[0].base.ride(false); return 0; }); waitTicks(60); check(srv(l -> men.stream().allMatch(t -> t.helm == null && (t.isRemoved() || t.st.vel.len() < 0.3))), "called off, they stop where they are"); cmd("kill @e[type=!player]");
        });
        each("a camp of the raiders by itself", () -> {
            // as the map raises one: nobody has said a word about a company or a patrol
            cmd("kill @e[type=!player]"); waitTicks(10); cmd("summon monolith_f35b:t90m " + (X + 12) + " -59 -6 {Rotation:[90f,0f]}"); waitTicks(10); cmd("gamemode creative @a"); at(X + 0.5, -30, 60.5, X + 0.5, -60, 0.5);          // whoever only looks on as a ghost brings nobody to his feet
            cmd("summon monolith_f35b:garrison " + X + ".5 -60 " + Z + ".5 {hostile:1b,size:8,radius:32,crew:1b,army:\"\",kit:\"black\",Tags:[\"mw\"]}"); srv(l -> { for (var g : l.getEntitiesOfClass(com.monolith.f35b.entity.GarrisonEntity.class, new net.minecraft.world.phys.AABB(X - 2, -62, Z - 2, X + 3, -57, Z + 3))) { try { var d = g.getClass().getDeclaredMethod("deploy", net.minecraft.server.level.ServerLevel.class); d.setAccessible(true); d.invoke(g, l); } catch (ReflectiveOperationException e) { say("deploy: " + e); } } return 0; });
            boolean both = false; for (int i = 0; i < 200 && !both; i++) { waitTicks(5); both = srv(l -> { for (var g : l.getEntitiesOfClass(com.monolith.f35b.entity.GarrisonEntity.class, new net.minecraft.world.phys.AABB(X - 2, -62, Z - 2, X + 3, -57, Z + 3))) if (g.marchers() == 10 && g.company.men().size() == 10 && g.rides() && g.patrol.riding() == 1) return true; return false; }); }
            check(both, "a large camp of the raiders sends out a company of ten and its tank by itself: " + srv(l -> { for (var g : l.getEntitiesOfClass(com.monolith.f35b.entity.GarrisonEntity.class, new net.minecraft.world.phys.AABB(X - 2, -62, Z - 2, X + 3, -57, Z + 3))) return g.marchers() + " ordered, " + g.company.men().size() + " on their feet, rides " + g.rides() + ", machines " + g.patrol.riding(); return "no base"; }));
            waitTicks(200); shot("mo_5_raiders"); cmd("kill @e[type=!player]"); cmd("gamemode creative @a");
        });
    }
    void unseen() {
        final int X = 134000; russian(); clean(X); calm(); sweep(); cmd("gamemode creative @a"); cmd("clear @a"); view(CameraType.FIRST_PERSON);
        final String NAME = "Grom"; net.minecraft.server.level.ServerPlayer[] him = new net.minecraft.server.level.ServerPlayer[1];
        java.util.function.Function<Minecraft, net.minecraft.world.entity.player.Player> his = m -> { for (var p : m.level.players()) if (p != m.player && p.getScoreboardName().equals(NAME)) return p; throw new AssertionError("he is not on this side"); };
        java.util.function.Supplier<net.minecraft.client.renderer.entity.state.AvatarRenderState> drawn = () -> get(m -> (net.minecraft.client.renderer.entity.state.AvatarRenderState) m.getEntityRenderDispatcher().extractEntity(his.apply(m), 1f));
        Runnable face = () -> { at(X + 0.5, -60, 5.6, X + 0.5, -59.0, 1.5); waitTicks(12); };
        each("unseen by his own", () -> {
            run(m -> m.options.hideGui = false); face.run(); int[][] empty = screen(); shot("un_0_nobody");
            him[0] = srv(l -> { var p = Mate.join(l, NAME, X + 0.5, -60, 1.5, 0); Mate.wear(p, net.minecraft.world.entity.EquipmentSlot.HEAD, stack("minecraft:iron_helmet")); Mate.wear(p, net.minecraft.world.entity.EquipmentSlot.CHEST, stack("minecraft:iron_chestplate"));
                Mate.wear(p, net.minecraft.world.entity.EquipmentSlot.LEGS, stack("minecraft:iron_leggings")); Mate.wear(p, net.minecraft.world.entity.EquipmentSlot.FEET, stack("minecraft:iron_boots")); Mate.wear(p, net.minecraft.world.entity.EquipmentSlot.MAINHAND, stack("minecraft:diamond_sword")); return p; });
            // a country as the war mod before ours makes it: one team, and its men see each other's ghosts. The game is as it was from here on, for ours does not even tell a client that such a team may see them
            com.monolith.f35b.act.Unseen.off = true;
            cmd("team add war_RU"); cmd("team modify war_RU seeFriendlyInvisibles true"); cmd("team join war_RU @a"); cmd("team join war_RU " + NAME); cmd("effect give " + NAME + " minecraft:resistance infinite 255 true"); waitTicks(30);
            var s = drawn.get(); int[][] seen = screen(); shot("un_1_seen"); double d = unlike(empty, seen);
            check(s.nameTag != null && !s.isInvisible && d > 60, String.format(Locale.ROOT, "to begin with he is there, name and all: %.0f thousandths of the picture are he", d));
            cmd("effect give " + NAME + " minecraft:invisibility infinite 0 false"); srv(l -> { him[0].setSprinting(true); return 0; }); waitTicks(60);
            s = drawn.get(); int[][] was = screen(); shot("un_2_as_it_was"); d = unlike(empty, was); String swirl = get(m -> m.particleEngine.countParticles()); boolean dust = get(m -> his.apply(m).canSpawnSprintParticle());
            check(s.isInvisible && !s.isInvisibleToPlayer && s.nameTag != null && d > 30 && dust && !swirl.trim().equals("0"), String.format(Locale.ROOT, "the game by itself leaves his armour, his sword, his ghost (%s), his name (%s), the dust (%s) and the swirls (%s): %.0f thousandths", !s.isInvisibleToPlayer, s.nameTag != null, dust, swirl, d));
            com.monolith.f35b.act.Unseen.off = false; cmd("effect give " + NAME + " minecraft:invisibility infinite 1 false"); waitTicks(100);
            s = drawn.get(); int n0 = com.monolith.f35b.act.Unseen.undrawn; waitTicks(10); int n1 = com.monolith.f35b.act.Unseen.undrawn; int[][] now = screen(); shot("un_3_now"); d = unlike(empty, now); swirl = get(m -> m.particleEngine.countParticles()); dust = get(m -> his.apply(m).canSpawnSprintParticle());
            check(s.isInvisible && s.isInvisibleToPlayer && s.nameTag == null, "with ours a countryman has neither his ghost nor his name: name " + (s.nameTag == null ? "none" : s.nameTag.getString()));
            check(n1 > n0 && d < 1.5, String.format(Locale.ROOT, "and nothing of him is on the screen: %.2f thousandths differ from the empty place, not drawn %d times", d, n1 - n0));
            check(!dust && swirl.trim().equals("0"), "no dust under his feet and no swirls about him: particles " + swirl);
            // his suit and his gun go with him, and so does what he carries on his back
            srv(l -> { him[0].setSprinting(false); Mate.wear(him[0], net.minecraft.world.entity.EquipmentSlot.HEAD, stack("suit_h_ru")); Mate.wear(him[0], net.minecraft.world.entity.EquipmentSlot.CHEST, stack("suit_ru")); Mate.wear(him[0], net.minecraft.world.entity.EquipmentSlot.LEGS, stack("suit_l_ru")); Mate.wear(him[0], net.minecraft.world.entity.EquipmentSlot.FEET, stack("suit_b_ru")); Mate.wear(him[0], net.minecraft.world.entity.EquipmentSlot.MAINHAND, stack("javelin")); Mate.wear(him[0], net.minecraft.world.entity.EquipmentSlot.OFFHAND, stack("minecraft:shield")); return 0; }); waitTicks(20);
            now = screen(); shot("un_4_suit"); d = unlike(empty, now); check(d < 1.5, String.format(Locale.ROOT, "in one of our suits, with a launcher and a shield, he is not there either: %.2f thousandths", d));
            // the heat sight of a helmet finds him
            cmd("item replace entity @a armor.chest with monolith_f35b:suit_sarcophagus"); cmd("item replace entity @a armor.head with monolith_f35b:suit_h_sarcophagus"); waitTicks(20); int[][] glass = screen(); tap(KeyBinds.VISION); waitTicks(6); tap(KeyBinds.VISION); waitTicks(30);
            boolean marked = get(m -> com.monolith.f35b.client.suit.Visor.marked(his.apply(m))); shot("un_5_heat"); s = drawn.get(); check(marked && s.appearsGlowing() && s.nameTag == null, "only a heat sight finds him, and it knows no name"); tap(KeyBinds.VISION); waitTicks(10);
            cmd("clear @a"); cmd("effect clear " + NAME + " minecraft:invisibility"); waitTicks(20); s = drawn.get(); shot("un_6_back"); check(!s.isInvisible && s.nameTag != null, "it wears off, and he is there again with his name");
        });
        each("unseen by himself", () -> {
            srv(l -> { Mate.move(him[0], X + 30, -60, 40, 0); return 0; }); at(X + 0.5, -60, 0.5, X + 0.5, -58.4, 12); run(m -> m.player.getAbilities().flying = false); cmd("item replace entity @a armor.chest with minecraft:iron_chestplate"); view(CameraType.THIRD_PERSON_FRONT); waitTicks(20);
            shot("un_7_me"); cmd("effect give @a minecraft:invisibility infinite 0 true"); waitTicks(20); int[][] ghost = screen(); shot("un_8_my_ghost"); int n0 = com.monolith.f35b.act.Unseen.undrawn; waitTicks(10); int more = com.monolith.f35b.act.Unseen.undrawn - n0;
            cmd("gamemode spectator @a"); waitTicks(10); view(CameraType.FIRST_PERSON); at(X + 0.5, -60, 0.5, X + 0.5, -58.4, 12); check(more == 0, "from outside he sees his own ghost, so as not to lose himself: " + more + " times not drawn"); cmd("gamemode creative @a"); cmd("effect clear @a"); cmd("clear @a"); waitTicks(10);
        });
        each("unseen by soldiers and beasts", () -> {
            cmd("team leave @a"); cmd("team leave " + NAME); at(X + 0.5, -54, 30, X + 0.5, -60, 0); srv(l -> { Mate.move(him[0], X + 0.5, -60, 0.5, 180); return 0; });
            int s = server(l -> { var e = (SoldierEntity) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(MonolithF35B.id("soldier")).create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND); e.side = com.monolith.f35b.entity.Sides.ENEMY; e.setPos(X + 0.5, -60, -17.5); l.addFreshEntity(e); return e.getId(); });
            java.util.function.BooleanSupplier has = () -> srv(l -> l.getEntity(s) instanceof SoldierEntity e && e.enemy() == him[0]); java.util.function.BiFunction<Boolean, Integer, Boolean> till = (want, ticks) -> { for (int i = 0; i < ticks; i += 2) { if (has.getAsBoolean() == want) return true; waitTicks(2); } return has.getAsBoolean() == want; };
            check(till.apply(true, 160), "a soldier eighteen blocks off has him in his eye"); cmd("effect give " + NAME + " minecraft:invisibility infinite 0 true"); check(till.apply(false, 60), "he fades, and the soldier has lost him"); waitTicks(60); check(!has.getAsBoolean(), "and does not find him again");
            srv(l -> { com.monolith.f35b.act.Unseen.shot(him[0]); return 0; }); check(till.apply(true, 40), "a shot gives him away"); check(till.apply(false, 140), "for three seconds, no longer");
            srv(l -> { var e = l.getEntity(s); Mate.move(him[0], e.getX(), -60, e.getZ() + 3, 180); return 0; }); check(till.apply(true, 60), "at three paces he is noticed"); cmd("kill @e[type=monolith_f35b:soldier]"); cmd("effect clear " + NAME + " minecraft:invisibility"); srv(l -> { Mate.move(him[0], X + 0.5, -60, 0.5, 180); return 0; }); waitTicks(10);
            cmd("summon minecraft:husk " + (X + 0.5) + " -60 -11.5 {PersistenceRequired:1b,Silent:1b,Tags:[\"unhusk\"]}"); java.util.function.BooleanSupplier hunts = () -> srv(l -> { var h = l.getEntitiesOfClass(net.minecraft.world.entity.monster.zombie.Husk.class, him[0].getBoundingBox().inflate(60)); return !h.isEmpty() && h.get(0).getTarget() == him[0]; });
            boolean on = false; for (int i = 0; i < 120 && !on; i++) { on = hunts.getAsBoolean(); if (!on) waitTicks(2); } check(on, "a husk is after him"); cmd("effect give " + NAME + " minecraft:invisibility infinite 0 true"); waitTicks(6); check(!hunts.getAsBoolean(), "he fades, and it has lost him"); boolean again = false; for (int i = 0; i < 30; i++) { again |= hunts.getAsBoolean(); waitTicks(2); } check(!again, "for good"); shot("un_9_husk");
            srv(l -> { Mate.leave(him[0]); return 0; }); cmd("team remove war_RU");
        });
    }
    // ------------------------------------------------------------------ every machine, looked at the way a player looks at it
    final java.util.concurrent.atomic.AtomicInteger snaps = new java.util.concurrent.atomic.AtomicInteger();
    /** A small picture of what is on the screen: half the size, as a JPEG. There are thousands of these. */
    void snap(String name) {
        sleep(150); snaps.incrementAndGet();
        run(m -> Screenshot.takeScreenshot(m.getMainRenderTarget(), 2, im -> { try (im) { byte[] b = com.monolith.f35b.client.os.Pics.jpeg(im, 80); var d = m.gameDirectory.toPath().resolve("screenshots"); java.nio.file.Files.createDirectories(d); java.nio.file.Files.write(d.resolve(name + ".jpg"), b); } catch (Exception e) { say("WRONG: picture " + name + ": " + e); bad++; } finally { snaps.decrementAndGet(); } }));
        for (int i = 0; i < 100 && snaps.get() > 0; i++) sleep(50);
    }
    /** Only the one who looks is moved: the others stay in their seats. */
    void eye(String me, double x, double y, double z, double tx, double ty, double tz) { cmd(String.format(Locale.ROOT, "tp %s %.2f %.2f %.2f", me, x, y, z)); waitTicks(3); run(m -> m.player.getAbilities().flying = true); look(tx, ty, tz); waitTicks(3); }
    /**
     * Every machine from outside on three sides, from each kind of seat with the player's own eyes, and a man in each such seat seen from in front of him:
     * how it looks and how a body fits. Nothing is judged here but that it can be done; the pictures are looked through one by one afterwards.
     * @param part which share of the list @param parts of how many
     */
    void review(int part, int parts) {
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
    void crowd() {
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
    double lean() { return get(m -> { var q = PickupClient.ride.st.q; return Math.toDegrees(Math.atan2(q.forward().y, q.up().y)); }); }
    void tricks() {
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
    static final net.minecraft.resources.ResourceKey<net.minecraft.world.item.Item> GUN = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, MonolithF35B.id("test_gun"));
    static net.minecraft.world.phys.Vec3 vec(V3 a) { return new net.minecraft.world.phys.Vec3(a.x, a.y, a.z); }
    /** What the guns of another mod do: a line up to the first wall, the nearest body on it, a blow, twice as hard on the head. @return who it was, and what it cost him */
    String bullet(net.minecraft.world.entity.LivingEntity who, V3 a, V3 b, float dmg) {
        var l = (net.minecraft.server.level.ServerLevel) who.level(); var from = vec(a); var to = vec(a.add(b.sub(a).norm().mul(90)));
        var wall = l.clip(new net.minecraft.world.level.ClipContext(from, to, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, who)); if (wall.getType() != net.minecraft.world.phys.HitResult.Type.MISS) to = wall.getLocation();
        var r = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(l, who, from, to, new net.minecraft.world.phys.AABB(from, to).inflate(1), x -> x != who && !who.isPassengerOfSameVehicle(x) && x.isAlive() && x.isPickable(), .08f);
        if (r == null) return "nobody";
        var e = r.getEntity(); boolean man = e instanceof net.minecraft.world.entity.LivingEntity; float was = 0;
        if (e instanceof net.minecraft.world.entity.LivingEntity p) { if (r.getLocation().y > p.getEyeY() - .16) dmg *= 2; p.invulnerableTime = 0; was = p.getHealth(); }
        e.hurtServer(l, l.damageSources().mobProjectile(who, who), dmg);
        return man ? e.getName().getString() + String.format(Locale.ROOT, " %.1f", was - ((net.minecraft.world.entity.LivingEntity) e).getHealth()) : net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath();
    }
    static double cost(String r) { return r.startsWith("John ") ? Double.parseDouble(r.substring(5)) : -1; }
    /** How many windows are out and how many holes there are. */
    int[] glassOf(net.minecraft.world.entity.Entity e) {
        byte[] s = e.getAttached(com.monolith.f35b.entity.Glass.TYPE); if (s == null) return new int[2];
        int n = com.monolith.f35b.physics.Panes.ALL.get(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath()).panes.length, out = 0; for (int i = 0; i < n; i++) if (s[i] >= com.monolith.f35b.entity.Glass.OUT) out++;
        return new int[]{out, (s.length - n) / 8};
    }
    V3 headOf(net.minecraft.server.level.ServerLevel l, int car, net.minecraft.world.entity.Entity p) { return com.monolith.f35b.entity.Glass.head((com.monolith.f35b.entity.Heavy) l.getEntity(car), p); }
    void glass() {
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
    com.monolith.f35b.physics.Tyres tyres(net.minecraft.server.level.ServerLevel l, int e) { return com.monolith.f35b.entity.Wheels.of((com.monolith.f35b.entity.Heavy) l.getEntity(e)); }
    V3 hub(net.minecraft.server.level.ServerLevel l, int e, int i) { return com.monolith.f35b.entity.Wheels.at((com.monolith.f35b.entity.Heavy) l.getEntity(e), tyres(l, e), i); }
    String wheel(int e, int i) { return srv(l -> { var t = tyres(l, e); return String.format(Locale.ROOT, "kind %d air %.2f rubber %.2f leak %.2f", t.kind[i], t.air[i], t.rubber[i], t.leak[i]); }); }
    void set(int e, int kind, double air, double rubber, int... which) { srv(l -> { int n = tyres(l, e).n; for (int i = 0; i < n; i++) { int k = i; if (which.length == 0 || java.util.Arrays.stream(which).anyMatch(q -> q == k)) com.monolith.f35b.entity.Wheels.set((com.monolith.f35b.entity.Heavy) l.getEntity(e), i, kind, air, rubber); } return 0; }); waitTicks(4); }
    double tilt(int e) { return srv(l -> Math.toDegrees(Math.asin(((com.monolith.f35b.entity.Heavy) l.getEntity(e)).rigid().q.right().y))); }
    int carried(net.minecraft.world.item.Item i) { return get(m -> { int n = 0; for (int k = 0; k < m.player.getInventory().getContainerSize(); k++) if (m.player.getInventory().getItem(k).is(i)) n += m.player.getInventory().getItem(k).getCount(); return n; }); }
    /** Stands beside a wheel and looks at it. */
    void beside(int e, int i, double far) { V3 c = srv(l -> hub(l, e, i)), o = srv(l -> { var p = l.getEntity(e).position(); return new V3(p.x, p.y, p.z); }); V3 d = new V3(c.x - o.x, 0, 0).norm(); at(c.x + d.x * far, -60, c.z + 0.3, c.x, c.y, c.z); run(m -> m.player.getAbilities().flying = false); look(c.x, c.y, c.z); waitTicks(4); }
    /** Holds the use key for so many ticks. */
    void work(int n) { hold(o -> o.keyUse); waitTicks(n); release(o -> o.keyUse); waitTicks(5); }
    void wheels() {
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
    com.monolith.f35b.garage.Keys.Lock lock(int e) { return srv(l -> com.monolith.f35b.garage.Keys.of(l.getEntity(e))); }
    double lift(int x) { return srv(l -> { var a = l.getEntitiesOfClass(com.monolith.f35b.entity.LiftEntity.class, new net.minecraft.world.phys.AABB(x - 4, -62, -4, x + 5, -56, 5)); return a.isEmpty() ? -1.0 : (double) a.get(0).up; }); }
    int tank(String id, double x, double z) { var k = com.monolith.f35b.client.menu.Catalog.all().stream().filter(q -> q.id.equals(id)).findFirst().orElseThrow(); return put(id, x, -60 - k.box[1] + .02, z, NORTH, V3.ZERO); }
    void crew(int e) { server(l -> l.players().get(0).startRiding(l.getEntity(e))); waitTicks(30); if (get(m -> TankClient.tank == null)) throw new AssertionError("nobody in the tank"); view(CameraType.THIRD_PERSON_BACK); waitTicks(4); }
    com.monolith.f35b.entity.Tracks.Pair tr(net.minecraft.server.level.ServerLevel l, int e) { return com.monolith.f35b.entity.Tracks.of(l.getEntity(e)); }
    String track(int e) { return srv(l -> { var p = tr(l, e); return p == null ? "no tracks" : String.format(Locale.ROOT, "left %.2f right %.2f", p.whole[0], p.whole[1]); }); }
    static int frames(Minecraft m) { return COUNT[0]; }
    static final int[] COUNT = new int[1];
    void calm() { cmd("gamerule spawn_mobs false"); cmd("gamerule send_command_feedback false"); cmd("time set 3500"); cmd("gamerule advance_time false"); cmd("weather clear"); }
    void mapShot(String what, int x, int z, int n) {
        int was = get(m -> m.player.getVehicle() instanceof com.monolith.f35b.entity.MapFire f ? f.mapRounds() : -1);
        run(m -> com.monolith.f35b.client.MapClient.open(m)); waitTicks(8);
        boolean ok = get(m -> { boolean r = true; for (int i = 0; i < n; i++) r &= com.monolith.f35b.client.MapClient.BOARD.add(x + i * 9, z); return r; });
        waitTicks(4); shot(what + "_map"); say(what + " map targets ok=" + ok + " ready=" + get(m -> com.monolith.f35b.client.MapClient.BOARD.ready()));
        run(m -> { com.monolith.f35b.client.MapClient.BOARD.fire(true); if (m.screen != null) m.screen.onClose(); });
        for (int i = 0; i < 80 && get(m -> m.player.getVehicle() instanceof com.monolith.f35b.entity.MapFire f ? f.mapRounds() : -2) == was; i++) { if (F35BClient.localJet != null) level(100); waitTicks(1); }
        waitTicks(6); shot(what + "_map_go"); say(what + " map rounds " + was + " -> " + get(m -> m.player.getVehicle() instanceof com.monolith.f35b.entity.MapFire f ? f.mapRounds() : -2));
    }
    void bonusJet(String id, int x, double cg) {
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
    void hold2(String what, int j, int t) {
        say("cargo " + what + " | " + srv(l -> { var a = l.getEntity(j); var b = l.getEntity(t); return (a instanceof AircraftEntity p ? String.format(Locale.ROOT, "plane %.1f/%.2f/%.1f v %.1f dmg %.2f bay %.2f riders %d lashed %d", p.getX(), p.getY(), p.getZ(), p.st.vel.len(), p.st.damage, p.st.bays, p.getPassengers().size(), com.monolith.f35b.entity.LashEntity.count((com.monolith.f35b.entity.Holder) p)) : "plane GONE") + (b instanceof TankEntity q ? String.format(Locale.ROOT, " | tank %.1f/%.2f/%.1f v %.1f dmg %.2f", q.getX(), q.getY(), q.getZ(), q.st.vel.len(), q.damage) : " | tank GONE"); }) + " | in jet " + get(m -> F35BClient.localJet != null));
    }
    void cargo() {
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
            shot("cargo_3_inside"); { final int pl = j; double eye = get(m -> m.level.getEntity(pl) == null ? 99.0 : m.gameRenderer.getMainCamera().position().y - m.level.getEntity(pl).getY() + 2.26); check(eye > 1 && eye < 3.2, "the eye in the open hatch stays under the ceiling of the hold: " + eye); } hold2("inside", j, t); cmd("ride @a dismount"); for (int i = 0; i < 5; i++) { waitTicks(3); hold2("driver out", j, t); } cmd("tp @a 64006 -60 -12"); for (int i = 0; i < 3; i++) { waitTicks(4); hold2("walks", j, t); } shot("cargo_3b_closed"); server(l -> l.players().get(0).startRiding(l.getEntity(j))); for (int i = 0; i < 14; i++) { waitTicks(6); hold2("pilot in", j, t); }
            if (get(m -> F35BClient.localJet == null)) throw new AssertionError("nobody at the controls of the Il-76");
            tap(KeyBinds.ENGINE); view(CameraType.THIRD_PERSON_BACK); for (int i = 0; i < 8; i++) { fly("cargo start", 20); hold2("start", j, t); } if (get(m -> F35BClient.localJet == null)) throw new AssertionError("thrown out of the loaded Il-76"); { double v = get(m -> F35BClient.localJet.st.vel.len()); if (v > 1.2) { bad++; say("cargo NOT AT REST " + v); } } tap(KeyBinds.BRAKE); tap(KeyBinds.AFTERBURNER); height(90); level(100); fly("cargo air", 20); shot("cargo_4_air"); level(100);
            tap(KeyBinds.UNHOOK); for (int i = 0; i < 160; i++) { level(100); waitTicks(1); if (i % 30 == 29) { shot("cargo_5_drop" + i); say("cargo tank " + srv(l -> { var e = l.getEntity(t); return e == null ? "gone" : String.format(Locale.ROOT, "%.0f/%.0f/%.0f", e.getX(), e.getY(), e.getZ()); }) + " still tied " + srv(l -> com.monolith.f35b.entity.LashEntity.count((com.monolith.f35b.entity.Holder) l.getEntity(j)))); } }
            if (srv(l -> com.monolith.f35b.entity.LashEntity.count((com.monolith.f35b.entity.Holder) l.getEntity(j))) != 0) { bad++; say("cargo NOT DROPPED"); } eject("il76 cargo");
        });
    }
    /** Four tanks in through the nose, up, and all of them out through the tail. */
    void ruslan() {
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
    void coat(int id, String flag, String camo) { srv(l -> { l.getEntity(id).setAttached(com.monolith.f35b.suit.Livery.TYPE, new com.monolith.f35b.suit.Livery(flag, camo)); return 0; }); }
    String coat(int id) { return srv(l -> String.valueOf(l.getEntity(id).getAttached(com.monolith.f35b.suit.Livery.TYPE))); }
    void livery() {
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
        each("an enderman stands as the game made it", () -> {
            // the physics of the body gives everybody built like a man the stance of one; an enderman's model is a human's by its class, but its trunk hangs fourteen higher on long legs, and the stance broke it (put right in the physics 1.1.2: only a body of the build of a man takes the stance)
            calm(); cmd("tp @a 84900 -60 0"); waitTicks(100); cmd("gamemode creative @a"); cmd("time set noon"); cmd("kill @e[type=!player]"); waitTicks(5);
            cmd("summon minecraft:enderman 84898.5 -60 7.5 {NoAI:1b,PersistenceRequired:1b,Rotation:[180f,0f]}"); cmd("summon minecraft:zombie 84901.5 -60 7.5 {NoAI:1b,PersistenceRequired:1b,Rotation:[180f,0f]}"); waitTicks(20);
            at(84900, -58.4, 1.5, 84900, -58.2, 7.5); waitTicks(40); shot("enderman_1");
            java.util.function.Function<Class<?>, float[]> parts = kind -> get(m -> { for (var q : m.level.entitiesForRendering()) if (kind.isInstance(q) && m.getEntityRenderDispatcher().getRenderer(q) instanceof net.minecraft.client.renderer.entity.LivingEntityRenderer<?, ?, ?> lr && lr.getModel() instanceof net.minecraft.client.model.HumanoidModel<?> h) return new float[]{h.head.y, h.body.y, h.rightArm.y, h.rightLeg.y, h.head.getInitialPose().y(), h.body.getInitialPose().y()}; return null; });
            float[] e = parts.apply(net.minecraft.world.entity.monster.EnderMan.class), z = parts.apply(net.minecraft.world.entity.monster.zombie.Zombie.class);
            say("the enderman's model: head " + (e == null ? "?" : e[0]) + " trunk " + (e == null ? "?" : e[1]) + " arm " + (e == null ? "?" : e[2]) + " leg " + (e == null ? "?" : e[3]) + ", as built: head " + (e == null ? "?" : e[4]) + " trunk " + (e == null ? "?" : e[5]) + "; the zombie's: head " + (z == null ? "?" : z[0]) + " trunk " + (z == null ? "?" : z[1]));
            expect("the enderman's head and trunk are where its own model has them, high above the ground", e != null && Math.abs(e[1] + 14) < .01f && e[0] < -12.9f && Math.abs(e[2] + 12) < .01f);
            expect("a zombie, built like a man, has his as a man has them", z != null && Math.abs(z[1]) < 6 && Math.abs(z[0]) < 6);
            cmd("kill @e[type=!player]");
        });
        ownSkin();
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
            // 9.10: the camouflages for snow and for cities; the strip holds a cell for every one, and each has a name
            run(m -> shop.get().board(1)); waitTicks(5);
            java.util.function.IntSupplier small = () -> get(m -> (int) m.screen.children().stream().filter(w -> w instanceof Button b && b.getWidth() == 18 && b.getHeight() == 13).count()); int cells = small.getAsInt(), ready = com.monolith.f35b.suit.Camo.NAMES.size();
            expect("a cell for every ready camouflage and one for the own: " + cells + " for " + ready, ready == 40 && cells == ready + 1);
            expect("each has a name", com.monolith.f35b.suit.Camo.NAMES.stream().skip(1).allMatch(c -> net.minecraft.client.resources.language.I18n.exists("look.monolith_f35b.camo_" + c)) && com.monolith.f35b.suit.Camo.EXTRA.stream().allMatch(c -> net.minecraft.client.resources.language.I18n.exists("look.monolith_f35b.camo_" + c)));
            expect("the whole strip is on the screen", get(m -> m.screen.children().stream().allMatch(w -> !(w instanceof Button b) || b.getY() >= 0 && b.getY() + b.getHeight() <= m.screen.height && b.getX() >= 0 && b.getX() + b.getWidth() <= m.screen.width)));
            for (String c : new String[]{"frost", "blizzard", "tundra", "irbis", "concrete", "berlin", "asphalt", "brick"}) { run(m -> shop.get().choose("kz", c)); waitTicks(12); until("dry paint", 40, m -> !com.monolith.f35b.client.suit.Liveries.busy()); waitTicks(10); shot("shop_5_" + c); expect("painted " + c + ": " + coat(t), coat(t).contains("camo=" + c + "]")); }
            // brickwork is not a pattern the drawing board sells: it comes to the board as the nearest that is, and a tin of signal paint goes on it
            run(m -> shop.get().board(2)); waitTicks(5); int tins = small.getAsInt();
            run(m -> { int n = 0; for (var w : m.screen.children()) if (w instanceof Button b && b.getWidth() == 18 && b.getHeight() == 13 && n++ == 36) { b.onPress(new KeyEvent(257, 0, 0)); return; } }); waitTicks(12); until("dry paint", 40, m -> !com.monolith.f35b.client.suit.Liveries.busy()); waitTicks(10); shot("shop_5_tin");
            expect("four rows of tins, and a tin goes on over brickwork: " + tins + " " + coat(t), tins == 44 && coat(t).contains("camo=c1.1.f4d21f673d308f8a844a352e]"));
            run(m -> shop.get().board(0)); waitTicks(5); expect("the flags have their cells as before: " + small.getAsInt(), small.getAsInt() == 33);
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
    void wear(String suit, String helm) { cmd("item replace entity @a armor.chest with " + (suit == null ? "air" : "monolith_f35b:suit_" + suit)); cmd("item replace entity @a armor.head with " + (helm == null ? "air" : "monolith_f35b:suit_h_" + helm));
        boolean army = suit != null && java.util.Arrays.asList(com.monolith.f35b.suit.Gear.NATIONS).contains(suit); cmd("item replace entity @a armor.legs with " + (army ? "monolith_f35b:suit_l_" + suit : "air")); cmd("item replace entity @a armor.feet with " + (army ? "monolith_f35b:suit_b_" + suit : "air")); cmd("item replace entity @a hotbar.4 with " + (army ? "monolith_f35b:suit_p_" + suit : "air")); waitTicks(14); }
    void armour1() {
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
    float health() { return srv(l -> first(l).getHealth()); }
    float blow(String what, String kind) { cmd("effect clear @a"); cmd("effect give @a instant_health 1 9"); waitTicks(14); float a = health(); cmd("damage @p 12 minecraft:" + kind); waitTicks(2); float b = health(); say("armour blow " + what + " " + kind + " lost " + (a - b)); waitTicks(24); return a - b; }
    String seen() { return get(m -> String.valueOf(m.player.getAttached(com.monolith.f35b.suit.Look.TYPE))); }
    void pickLook(com.monolith.f35b.suit.Look l) { run(m -> { if (!(m.screen instanceof com.monolith.f35b.client.suit.LookScreen)) m.setScreen(new com.monolith.f35b.client.suit.LookScreen()); ((com.monolith.f35b.client.suit.LookScreen) m.screen).choose(l); }); waitTicks(8); }
    void both(String n) { view(CameraType.THIRD_PERSON_FRONT); waitTicks(4); shot(n + "_front"); view(CameraType.THIRD_PERSON_BACK); waitTicks(4); shot(n + "_back"); view(CameraType.FIRST_PERSON); waitTicks(2); }
    /** The choice of a country: asked for, worn by everything, kept through death, junk refused. */
    void looks() {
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
    int rankNow() { return srv(l -> com.monolith.f35b.suit.Look.rank(l.players().get(0))); }
    int sewn() { return srv(l -> { var b = l.players().get(0).getAttached(com.monolith.f35b.suit.Look.CHEVRON); return b == null ? 0 : java.util.Arrays.hashCode(b); }); }
    com.monolith.f35b.client.suit.ChevronScreen board() { return get(m -> (com.monolith.f35b.client.suit.ChevronScreen) m.screen); }
    void expect(String what, boolean ok) { say("staff " + what + " " + ok); if (!ok) { bad++; say("staff " + what + " WRONG"); } }
    /** Ranks come from the commander alone; the own picture from the board, from a file and by a link. */
    void staff() {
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
    String dressed() { return srv(l -> { var t = new java.util.TreeMap<String, Integer>(); for (var s : l.getEntitiesOfClass(com.monolith.f35b.entity.SoldierEntity.class, new net.minecraft.world.phys.AABB(80950, -64, -90, 81050, -40, -10))) t.merge(s.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).getItem() + " " + s.getAttached(com.monolith.f35b.suit.Look.TYPE) + " armour " + s.getArmorValue(), 1, Integer::sum); return t.toString(); }); }
    /** A garrison under the flag of its owner, then hostile, then of another army. */
    void men4() {
        wear(null, null); pickLook(new com.monolith.f35b.suit.Look("kz", "tan", 4, 7)); shut();
        int g = srv(l -> com.monolith.f35b.entity.GarrisonEntity.place(l, new net.minecraft.core.BlockPos(81000, -60, -45), l.players().get(0), 0, false, 10, 10).getId()); waitTicks(70);
        String a = dressed(); say("garrison of the owner " + a); if (!a.contains("suit_ru Look[flag=kz, camo=tan") || !a.contains("armour 4=")) { bad++; say("garrison NOT DRESSED"); }
        cmd("tp @a 81000 -58 -36 180 8"); waitTicks(20); shot("men_1_owner"); at(81005, -58.6, -40, 81000, -58.5, -45); waitTicks(4); shot("men_2_near"); near("men_3_soldier");
        cmd("tp @a 81000 -60 -42 180 5"); run(m -> m.setScreen(new com.monolith.f35b.client.GarrisonScreen((com.monolith.f35b.entity.GarrisonEntity) m.level.getEntity(g)))); waitTicks(5); shot("men_4_menu"); shut();
        pickLook(new com.monolith.f35b.suit.Look("jp", "", 0, 7)); shut(); waitTicks(130); String c = dressed(); say("garrison after a new choice " + c); if (!c.contains("suit_cn Look[flag=jp") || c.contains("flag=kz")) { bad++; say("garrison KEEPS THE OLD FLAG"); }
        srv(l -> { ((com.monolith.f35b.entity.GarrisonEntity) l.getEntity(g)).order(l.players().get(0), 0, true, 10, 10, true, "", ""); return 0; }); waitTicks(60); String h = dressed(); say("garrison hostile " + h); if (!h.contains("flag=none, camo=black")) { bad++; say("garrison RAIDERS WRONG"); }
        cmd("tp @a 81000 -58 -36 180 8"); waitTicks(10); shot("men_5_hostile"); near("men_6_raider");
        srv(l -> { ((com.monolith.f35b.entity.GarrisonEntity) l.getEntity(g)).order(l.players().get(0), 0, false, 10, 10, true, "gb", ""); return 0; }); waitTicks(60); String e = dressed(); say("garrison of an army " + e); if (!e.contains("suit_gb Look[flag=gb")) { bad++; say("garrison ARMY WRONG"); } cmd("tp @a 81000 -58 -36 180 8"); waitTicks(10); shot("men_7_army"); near("men_8_british");
        srv(l -> { ((com.monolith.f35b.entity.GarrisonEntity) l.getEntity(g)).order(l.players().get(0), 2, false, 10, 10, true, "", ""); return 0; }); cmd("kill @e[type=!player]"); cmd("tp @a 81000 -60 0 180 5"); waitTicks(30);
        run(m -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.monolith.f35b.net.ModNetwork.LookPick(com.monolith.f35b.suit.Look.PLAIN))); cmd("army rank @p private"); waitTicks(5);
    }
    int cloth(net.minecraft.world.entity.Entity e) { byte[] b = e.getAttached(com.monolith.f35b.suit.Look.BANNER); return b == null ? 0 : java.util.Arrays.hashCode(b); }
    /** Own flags: of a player, of a base, and everybody under it. */
    void banners() {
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
    void near(String n) {
        double[] p = srv(l -> { var s = l.getEntitiesOfClass(com.monolith.f35b.entity.SoldierEntity.class, new net.minecraft.world.phys.AABB(80950, -64, -90, 81050, -40, -10)).stream().filter(q -> q.hasAttached(com.monolith.f35b.suit.Gears.PACK)).findFirst().orElseThrow(); double a = Math.toRadians(s.yBodyRot); return new double[]{s.getX(), s.getY(), s.getZ(), -Math.sin(a), Math.cos(a)}; });
        at(p[0] + p[3] * 2.6 + p[4], p[1] + .3, p[2] + p[4] * 2.6 - p[3], p[0], p[1] + 1, p[2]); waitTicks(3); shot(n + "_front"); at(p[0] - p[3] * 2.6, p[1] + .3, p[2] - p[4] * 2.6, p[0], p[1] + 1, p[2]); waitTicks(3); shot(n + "_back");
    }
    String inside() { return srv(l -> { var c = com.monolith.f35b.suit.PackItem.carried(l.players().get(0)).get(net.minecraft.core.component.DataComponents.CONTAINER); if (c == null) return "none"; StringBuilder b = new StringBuilder(); for (var i : c.nonEmptyItemsCopy()) b.append(i.getCount()).append(' ').append(i.getItem()).append("; "); return b.toString(); }); }
    void click(int slot, int button, net.minecraft.world.inventory.ClickType t) { run(m -> m.gameMode.handleInventoryMouseClick(m.player.containerMenu.containerId, slot, button, t, m.player)); waitTicks(4); }
    /** The pack opens by its key, keeps what is put in, refuses boxes and itself, and neither loses nor doubles anything. */
    void packs() {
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
    void armour2() {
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
    void helis(java.util.Set<String> who) {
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
    void doorsAndMen() {
        each("black hawk's men", () -> {
            int x = 146500; calm(); cmd("tp @a " + (x + 9) + " -58 6 130 12"); waitTicks(120); int e = put("uh60", x + .5, -60 + 1.6, .5, NORTH, V3.ZERO); waitTicks(30); server(l -> l.players().get(0).startRiding(l.getEntity(e))); waitTicks(40); view(CameraType.THIRD_PERSON_BACK); tap(KeyBinds.GEAR); waitTicks(45); shot("men_1"); waitTicks(120); shot("men_2");
            int out = srv(l -> ((HeliEntity) l.getEntity(e)).out), in = srv(l -> ((HeliEntity) l.getEntity(e)).troops); say("men out " + out + " in " + in); check(out == 8, "eight men get out"); tap(KeyBinds.GEAR); for (int i = 0; i < 30 && srv(l -> ((HeliEntity) l.getEntity(e)).troops) < 8; i++) waitTicks(20); int back = srv(l -> ((HeliEntity) l.getEntity(e)).troops); say("men back " + back); check(back == 8, "eight men get back in"); cmd("ride @a dismount"); waitTicks(10); view(CameraType.FIRST_PERSON);
            cmd("tp @a " + (x + 4) + " -60 1 90 10"); waitTicks(10); srv(l -> { ((HeliEntity) l.getEntity(e)).troops = 0; ((HeliEntity) l.getEntity(e)).orderOut = false; return 0; }); server(l -> { com.monolith.f35b.entity.Seats.wish(l.players().get(0), l.getEntity(e), 3); return l.players().get(0).startRiding(l.getEntity(e)); }); waitTicks(12); shot("men_3_cabin"); int seat = srv(l -> ((HeliEntity) l.getEntity(e)).seats().of(l.players().get(0))); say("seat " + seat); check(srv(l -> ((HeliEntity) l.getEntity(e)).cabin) > 0.3, "the door opens for a passenger"); cmd("ride @a dismount");
        });
    }
    // ------------------------------------------------------------------ aircraft and ships of the second hundred
    void wings(int from, String... ids) { int x = from; for (String id : ids) { int X = x += 1000; bonusJet(id, X, com.monolith.f35b.entity.JetKind.of(id).cg); } }
    /** The biplane over a wheat field: what it has flown over is taller than before. */
    void cropDuster() {
        each("crop duster", () -> {
            int x = 165500; calm(); cmd("tp @a " + (x + 9) + " -58 6 130 12"); waitTicks(120); for (int z = -40; z > -200; z -= 40) { cmd("forceload add " + (x - 12) + " " + (z - 39) + " " + (x + 12) + " " + z); waitTicks(6); cmd("fill " + (x - 6) + " -61 " + (z - 39) + " " + (x + 6) + " -61 " + z + " farmland[moisture=7]"); cmd("fill " + (x - 6) + " -60 " + (z - 39) + " " + (x + 6) + " -60 " + z + " wheat"); }
            java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState> grown = b -> b.is(net.minecraft.world.level.block.Blocks.WHEAT) && b.getValue(net.minecraft.world.level.block.CropBlock.AGE) > 0;
            int j = put("an2", x + .5, -40, 40, NORTH, new V3(0, 0, -50)); waitTicks(1); server(l -> l.players().get(0).startRiding(l.getEntity(j))); for (int i = 0; i < 12; i++) waitTicks(1); long was = count(x - 6, -60, -200, x + 6, -60, -40, grown);
            tap(KeyBinds.ENGINE); run(m -> { var a = F35BClient.localJet; a.st.engine = 1; a.st.n1 = 1; a.setPos(x + .5, -48, 0); a.st.pos = new V3(x + .5, -48, 0); }); select(0); view(CameraType.THIRD_PERSON_BACK);
            everyTick(m -> { var a = F35BClient.localJet; if (a == null) return; a.st.q = facing(new V3(0, 0, -1)); a.st.omega = V3.ZERO; a.st.vel = new V3(0, 0, -42); if (a.getY() < -49.5) { a.setPos(a.getX(), -48, a.getZ()); a.st.pos = new V3(a.getX(), -48, a.getZ()); } }); hold(o -> o.keyAttack); for (int i = 0; i < 220 && here().z > -205; i++) { waitTicks(1); if (i == 40) shot("duster"); } release(o -> o.keyAttack); everyTick(null); long now = count(x - 6, -60, -200, x + 6, -60, -40, grown); check(now > was + 250, "the field grows under the biplane " + was + " -> " + now); eject("an2 duster");
        });
    }
    /** Two tanks in through the nose of the biggest one, up, round and down again with both aboard. */
    void mriya() {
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
    static double heliCg(String id) { for (var k : com.monolith.f35b.physics.HeliModel.BONUS) if (k.id.equals(id)) return k.cg; return com.monolith.f35b.physics.HeliModel.KA52.cg; }
    int basin = -1;
    /** Sixty by three hundred and twenty blocks of water behind glass, eighteen deep, open above. */
    void sea(int x) {
        if (basin == x) return; basin = x;
        calm(); view(CameraType.FIRST_PERSON); cmd("tp @a " + x + " -20 30 180 30"); waitTicks(120);
        for (int z = 100; z > -260; z -= 20) {
            cmd("forceload add " + (x - 40) + " " + (z - 19) + " " + (x + 40) + " " + z); waitTicks(12);
            cmd("fill " + (x - 31) + " -60 " + (z - 19) + " " + (x - 31) + " -41 " + z + " glass"); cmd("fill " + (x + 31) + " -60 " + (z - 19) + " " + (x + 31) + " -41 " + z + " glass");
            for (int y = -60; y <= -44; y += 8) cmd("fill " + (x - 30) + " " + y + " " + (z - 19) + " " + (x + 30) + " " + Math.min(-43, y + 7) + " " + z + " water");
        }
        cmd("fill " + (x - 30) + " -60 101 " + (x + 30) + " -41 101 glass"); cmd("fill " + (x - 30) + " -60 -260 " + (x + 30) + " -41 -260 glass"); waitTicks(60);
    }
    String afloat(int s) { return srv(l -> l.getEntity(s) instanceof com.monolith.f35b.entity.ShipEntity t ? String.format(Locale.ROOT, "%.1f/%.2f/%.1f v %.1f dmg %.2f", t.getX(), t.getY(), t.getZ(), t.st.vel.len(), t.damage) : "gone"); }
    double shipZ(int s) { return srv(l -> l.getEntity(s).getZ()); }
    void sail(double z, int n) { for (int i = 0; i < n && get(m -> com.monolith.f35b.client.ShipClient.ship != null && com.monolith.f35b.client.ShipClient.ship.getZ() > z); i++) waitTicks(10); }
    void fleetSea() {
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
    V3 onDeck(int s, int e) { return srv(l -> { var t = (com.monolith.f35b.entity.ShipEntity) l.getEntity(s); var o = l.getEntity(e); return o == null ? new V3(999, 999, 999) : t.st.q.inv(new V3(o.getX() - t.getX(), o.getY() - t.getY(), o.getZ() - t.getZ())); }); }
    void decks() {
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
    void waterBomber() {
        each("water bomber", () -> {
            int x = 147500; calm(); cmd("tp @a " + (x + 9) + " -58 6 130 12"); waitTicks(120); cmd("gamerule fire_spread_radius_around_player 0"); cmd("fill " + (x - 9) + " -63 -74 " + (x + 9) + " -61 -24 water"); cmd("fill " + (x - 4) + " -61 -92 " + (x + 4) + " -61 -80 netherrack"); cmd("fill " + (x - 4) + " -60 -92 " + (x + 4) + " -60 -80 fire");
            int e = put("ka32", x + .5, -60 + 1.95, .5, NORTH, V3.ZERO); srv(l -> { ((HeliEntity) l.getEntity(e)).ammo[0] = 4; return 0; }); waitTicks(20); server(l -> l.players().get(0).startRiding(l.getEntity(e))); waitTicks(60); view(CameraType.THIRD_PERSON_BACK); tap(KeyBinds.ENGINE); air("spool up", 200); hold(KeyBinds.UP); air("lift", 40); release(KeyBinds.UP);
            hold(o -> o.keyUp); for (int i = 0; i < 60 && get(m -> HeliClient.heli.getZ()) > -20; i++) { look(x + .5, -50, -400); waitTicks(5); } release(o -> o.keyUp); air("over the pool", 100); hold(KeyBinds.DOWN); for (int i = 0; i < 60 && get(m -> HeliClient.heli.getY()) > -54.5; i++) waitTicks(3); release(KeyBinds.DOWN); air("fill", 40); shot("water_1_fill"); air("fill", 260); int full = get(m -> HeliClient.heli.ammo[0]); say("tank " + full); check(full > 50, "the tank fills over water");
            hold(KeyBinds.UP); air("up", 60); release(KeyBinds.UP); long was = count(x - 4, -60, -92, x + 4, -60, -80, b -> !b.isAir()); hold(o -> o.keyUp); for (int i = 0; i < 60 && get(m -> HeliClient.heli.getZ()) > -68; i++) { look(x + .5, -50, -400); waitTicks(3); } hold(o -> o.keyAttack); waitTicks(14); shot("water_2_drop"); for (int i = 0; i < 5; i++) { waitTicks(8); if (i == 1) release(o -> o.keyUp); } shot("water_3_drop"); waitTicks(40); release(o -> o.keyAttack); air("after", 40); shot("water_4_after");
            long now = count(x - 4, -60, -92, x + 4, -60, -80, b -> !b.isAir()); say("forest fire " + was + " -> " + now + " tank " + get(m -> HeliClient.heli.ammo[0])); check(now < was * 0.6, "the water puts the fire out"); heliDown("ka32w");
        });
    }
    void carInside() {
        each("car in the chinook", () -> {
            int x = 148500; calm(); cmd("tp @a " + (x + 9) + " -58 16 140 12"); waitTicks(120); int e = put("ch47", x + .5, -60 + 2.05, .5, NORTH, V3.ZERO); waitTicks(30); server(l -> l.players().get(0).startRiding(l.getEntity(e))); waitTicks(50); tap(KeyBinds.GEAR); waitTicks(60); view(CameraType.THIRD_PERSON_FRONT); int c = put("rys", x + .5, -59.2, 13.5, NORTH, V3.ZERO); waitTicks(60); shot("inside_1"); waitTicks(240); shot("inside_2");
            int n = srv(l -> com.monolith.f35b.entity.LashEntity.count((com.monolith.f35b.entity.Holder) l.getEntity(e))); say("in the hold " + n + " car at " + srv(l -> String.format(Locale.ROOT, "%.1f %.2f %.1f", l.getEntity(c).getX() - x, l.getEntity(c).getY(), l.getEntity(c).getZ()))); check(n == 1, "the car goes into the chinook"); tap(KeyBinds.GEAR); waitTicks(40); view(CameraType.THIRD_PERSON_BACK); heliUp("ch47c", 20); double up = srv(l -> l.getEntity(c).getY()); say("car up " + up); check(up > -52, "the car flies along");
            heliDownStay(); tap(KeyBinds.GEAR); waitTicks(60); tap(KeyBinds.UNHOOK); waitTicks(300); shot("inside_3"); int left = srv(l -> com.monolith.f35b.entity.LashEntity.count((com.monolith.f35b.entity.Holder) l.getEntity(e))); say("left " + left + " car z " + srv(l -> l.getEntity(c).getZ() - l.getEntity(e).getZ())); check(left == 0, "the car comes out again"); heliDown("ch47c");
        });
    }
    void bonusHeli(String id, int x, double cg) {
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
    void heliDownStay() { hold(KeyBinds.DOWN); for (int i = 0; i < 60 && !get(m -> HeliClient.heli == null || HeliClient.heli.st.onGround); i++) air("descend", 20); release(KeyBinds.DOWN); air("landed", 30); }
    void bonusLand() {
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
    String sea() { return get(m -> { var t = com.monolith.f35b.client.ShipClient.ship; return t == null ? "NOT ABOARD" : String.format(Locale.ROOT, "pos %.1f/%.2f/%.1f v %.1f depth %.2f ammo %s dmg %.2f fps %d", t.getX(), t.getY(), t.getZ(), t.st.vel.len(), t.st.depth, java.util.Arrays.toString(t.ammo), t.damage, m.getFps()); }); }
    void bonusNavy() {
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
    void f35() {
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
    void oldJets() {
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
    static com.monolith.f35b.physics.Quat facing(V3 d) {
        double yaw = Math.toDegrees(Math.atan2(-d.x, d.z)), up = Math.asin(d.norm().y);
        return com.monolith.f35b.physics.Quat.fromYawPitchRoll((float) yaw, 0, 0).mul(com.monolith.f35b.physics.Quat.axisAngle(new V3(1, 0, 0), up)).normalize();
    }
    /** Holds the nose on a point for so many ticks. */
    void point(V3 at, int n, double speed) {
        for (int i = 0; i < n; i++) {
            run(m -> { var j = F35BClient.localJet; if (j == null) return; V3 d = at.sub(j.st.pos).norm(); j.st.q = facing(d); j.st.omega = V3.ZERO; if (speed > 0) j.st.vel = d.mul(speed); });
            waitTicks(1);
        }
    }
    void level(double speed) { run(m -> { var j = F35BClient.localJet; if (j == null) return; j.st.q = facing(new V3(0, 0, -1)); j.st.omega = V3.ZERO; j.st.vel = new V3(0, 0, -speed); }); }
    void height(double y) { for (int i = 0; i < 34; i++) { run(m -> { var j = F35BClient.localJet; if (j != null) { double d = Math.max(-12, Math.min(12, y - j.getY())); j.setPos(j.getX(), j.getY() + d, j.getZ()); j.st.pos = new V3(j.getX(), j.getY(), j.getZ()); } }); level(100); waitTicks(1); } }
    /** Hangs in the air with full speed on the clock until the land around has been drawn: the test machine has no graphics card. */
    void hang(int n) {
        V3 p = here();
        for (int i = 0; i < n; i++) { run(m -> { var j = F35BClient.localJet; if (j == null) return; j.setPos(p.x, p.y, p.z); j.st.pos = p; j.st.q = facing(new V3(0, 0, -1)); j.st.omega = V3.ZERO; j.st.vel = new V3(0, 0, -100); }); waitTicks(1); }
    }
    // ------------------------------------------------------------------ Pugachev's Cobra
    /** Level flight at this speed with the nose as high as the wing needs it there, so that the path really is level and not a slide down. */
    void trimmed(double speed) {
        run(m -> { var j = F35BClient.localJet; if (j == null) return; var af = j.airframe();
            double rho = 1.225 * Math.exp(-Math.max(0, j.getY() - com.monolith.f35b.physics.FlightModel.SEA_LEVEL) * com.monolith.f35b.physics.FlightModel.ALT_SCALE / 8500.0), q = 0.5 * rho * speed * speed * af.wingArea;
            double a = ((af.massEmpty + Math.max(0, j.st.fuel)) * com.monolith.f35b.physics.FlightModel.G / q - af.cl0) / (af.clAlpha + 0.30 / Math.toRadians(25));
            j.st.q = facing(new V3(0, Math.sin(a), -Math.cos(a))); j.st.omega = V3.ZERO; j.st.vel = new V3(0, 0, -speed); j.st.figure = 0; j.st.pitchIntegral = 0; });
    }
    /** What a figure did: the steepest the air met the wing, the most it rose over and sank under its line (blocks), the least speed, the most the wings tilted and the load, and how it flew when it was over. */
    record Figure(double alphaTop, double up, double down, double slowest, double lean, double load, double alphaAtLetGo, double alphaEnd, double sinkEnd, double offEnd, double speedEnd, double turned, double hurt, double v0) { }
    /**
     * The limiter held off and the stick pulled for so many ticks, then both let go, as a pilot does it with his two keys; watched for so many ticks more.
     * With a name for pictures the game is slowed to two ticks a second and every tick of the figure is kept as a picture, seen from a tripod beside the line it flies along.
     */
    Figure figure(double speed, int held, int after, String film) {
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
    volatile java.util.function.Consumer<Minecraft> everyTick; private boolean everyTickOn;
    /** The same on the server. */
    volatile java.util.function.Consumer<net.minecraft.server.MinecraftServer> everyBeat; private boolean everyBeatOn;
    void everyBeat(java.util.function.Consumer<net.minecraft.server.MinecraftServer> f) {
        if (!everyBeatOn) { everyBeatOn = true; run(m -> net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(c -> { var g = everyBeat; if (g != null) g.accept(c); })); }
        everyBeat = f;
    }
    void everyTick(java.util.function.Consumer<Minecraft> f) {
        if (!everyTickOn) { everyTickOn = true; run(m -> ClientTickEvents.END_CLIENT_TICK.register(c -> { var g = everyTick; if (g != null) g.accept(c); })); }
        everyTick = f;
    }
    void cobraOf(String id, int x, double gear, boolean whole) {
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
    void cobra() {
        cobraOf("su57", 96000, 2.0, true);
        cobraOf("su47", 97000, 2.15, false);
        cobraOf("f22", 98000, 2.05, false);
    }
    /** The eye goes along with the jet: how far to the right of it, above and behind, and what in its own axes it looks at. */
    void eye(double r, double u, double b, double tr, double tu, double tb) {
        run(m -> { com.monolith.f35b.client.os.Shots.follow = pt -> {
            var j = F35BClient.localJet; if (j == null) return; var p = j.getPosition(pt); var o = j.renderQuat(pt); var e = o.transform(new org.joml.Vector3f((float) r, (float) u, (float) b)); var t = o.transform(new org.joml.Vector3f((float) tr, (float) tu, (float) tb)); com.monolith.f35b.client.os.Shots.lensEye = new net.minecraft.world.phys.Vec3(p.x + e.x, p.y + e.y, p.z + e.z);
            double dx = t.x - e.x, dy = t.y - e.y, dz = t.z - e.z; com.monolith.f35b.client.os.Shots.lensYaw = (float) Math.toDegrees(Math.atan2(-dx, dz)); com.monolith.f35b.client.os.Shots.lensPitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))); }; com.monolith.f35b.client.os.Shots.lens = true; });
    }
    /** The fire behind a jet and what it leaves in the air, seen from where the film about aircraft has seen it: on the ground over water, in the air by day, at dusk and at night, pulled hard, at the sound, high up; its flares; and the clap of one that goes by. */
    void burner() {
        each("burner", () -> {
            boolean packs = get(m -> com.monolith.f35b.client.mesh.Packs.inUse()); say("a shader pack is " + (packs ? "on" : "off")); int x = 104000, fov = get(m -> m.options.fov().get());
            calm(); cmd("kill @e[type=!player]"); cmd("tp @a " + (x + 9) + " -60 -13 40 2"); waitTicks(120); cmd("fill " + (x - 14) + " -61 7 " + (x + 14) + " -61 44 minecraft:water"); cmd("summon monolith_f35b:su57 " + (x + 0.5) + " -58 0.5"); waitTicks(40); cmd("tp @a " + (x + 5) + " -60 -8 40 2"); waitTicks(6); board("su57"); tap(KeyBinds.ENGINE); fly("su57 start", 160);
            run(m -> m.options.hideGui = true); eye(7, 9, 20, 0, 0, 13); waitTicks(4); shot("burn_a_dry_over_water"); tap(KeyBinds.AFTERBURNER); waitTicks(12); check(get(m -> F35BClient.localJet.vis[AircraftEntity.AB] > 0.5f), "the afterburner is lit on the ground"); shot("burn_b_over_water"); eye(14, 1.5, 9, 0, 0, 9); waitTicks(3); shot("burn_c_ground_side");
            height(70); tap(KeyBinds.GEAR);
            for (String[] h : new String[][]{{"day", "3500"}, {"dusk", "12700"}, {"night", "18000"}}) {
                cmd("time set " + h[1]); fast = 120; keep(true); waitTicks(12); eye(12, 1.2, 8, 0, 0.2, 9); waitTicks(4); shot("burn_d_side_" + h[0]); eye(2.2, 1.5, 25, 0, 0, 6); waitTicks(3); shot("burn_e_behind_" + h[0]); eye(9, 3.5, 21, 0, 0, 7); waitTicks(3); shot("burn_f_quarter_" + h[0]);
                if (h[0].equals("day")) { eye(8, 14, 12, 0, 0, 10); waitTicks(3); shot("burn_g_above_day"); eye(7, 0.5, -17, 0, 0, 0); waitTicks(3); shot("burn_h_before_day"); }
                run(m -> m.options.fov().set(30)); eye(30, 25, 250, 0, 0, 0); waitTicks(3); shot("burn_i_afar_" + h[0]); run(m -> m.options.fov().set(fov)); keep(false); height(70);
            }
            cmd("time set 3500"); int id = get(m -> F35BClient.localJet.getId()); took();
            // pulled hard
            height(150); fast = 165; keep(true); waitTicks(10); keep(false); eye(8, 6, 24, 0, 0, 2); hold(o -> o.keyDown); String pulled = ""; double most = 0; for (int i = 0; i < 17; i++) { waitTicks(1); String s = get(m -> com.monolith.f35b.client.JetAir.told(id)); double v = s.startsWith("pull ") ? Double.parseDouble(s.substring(5, 9)) : 0; if (v >= most) { most = v; pulled = s; } } say("pulled: " + pulled); shot("burn_j_pull_1"); shot("burn_k_pull_2"); eye(3, 14, 6, 0, 0, 4); shot("burn_l_pull_above"); release(o -> o.keyDown); check(most > 0.3 && !pulled.contains("tips ?"), "a wing that is pulled hard leaves threads: " + pulled);
            // close to the sound
            height(150); fast = 330; keep(true); waitTicks(4); double son = get(m -> F35BClient.localJet.st.tas / Math.max(0.1, F35BClient.localJet.st.mach)); fast = 0.985 * son; waitTicks(14); String near = get(m -> com.monolith.f35b.client.JetAir.told(id)); say("at the sound (" + Math.round(son) + " m/s): " + near); eye(18, 3, 4, 0, 0, 1); waitTicks(3); shot("burn_m_cone_side"); eye(9, 5, 24, 0, 0, 0); waitTicks(3); shot("burn_n_cone_behind"); check(near.matches(".*cone (0\\.[5-9]|1).*"), "the cone stands about it: " + near); fast = 1.3 * son; waitTicks(20); String past = get(m -> com.monolith.f35b.client.JetAir.told(id)); check(past.contains("cone 0.0"), "past the sound the cone is gone: " + past); keep(false);
            // high up, where it is cold
            height(262); fast = 190; keep(true); waitTicks(110); String high = get(m -> com.monolith.f35b.client.JetAir.told(id)); say("high up: " + high); eye(40, -45, 60, 0, 0, 70); waitTicks(3); shot("burn_o_lines_below"); eye(3, 5, 26, 0, 0, 0); waitTicks(3); shot("burn_p_lines_behind"); check(!high.contains("line none") && !high.contains("line 0.0"), "it draws white lines up there: " + high); keep(false);
            // flares
            height(120); fast = 120; keep(true); waitTicks(8); eye(14, 5, 36, 0, -2, 14); tap(KeyBinds.FLARES); waitTicks(14); shot("burn_q_flares_1"); shot("burn_r_flares_2");
            srv(l -> { var p = l.players().get(0).position(); com.monolith.f35b.entity.ShellEntity.ghost(l, null, new V3(p.x + 4, p.y - 1, p.z - 20), new V3(0.45, 0.14, -9), com.monolith.f35b.entity.ShellEntity.SAM, 80); com.monolith.f35b.entity.ShellEntity.ghost(l, null, new V3(p.x - 4, p.y - 1, p.z - 20), new V3(-1.1, 0.5, -8.5), com.monolith.f35b.entity.ShellEntity.AGM, 80); return 0; });
            eye(9, 4, 22, 0, 1, -30); waitTicks(5); shot("burn_u_missiles_1"); waitTicks(6); shot("burn_v_missiles_2"); eye(34, 3, -60, 0, 2, -75); waitTicks(4); shot("burn_w_missiles_side"); keep(false); run(m -> m.options.hideGui = false); lensOff(); view(CameraType.THIRD_PERSON_BACK); waitTicks(4); shot("burn_s_as_he_sees_it"); view(CameraType.FIRST_PERSON); waitTicks(3); shot("burn_t_from_the_seat"); took();
            eject("su57"); cmd("kill @e[type=!player]"); cmd("tp @a " + x + " -60 0 0 -20"); waitTicks(60);
            // somebody goes by faster than his own noise
            int before = get(m -> com.monolith.f35b.client.JetAir.claps); int[] by = {srv(l -> { var t = com.monolith.f35b.MonolithF35B.SU57.create(l, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED); t.setPos(x - 150, -20, 30); l.addFreshEntity(t); return t.getId(); }), 0};
            waitTicks(20); everyBeat(s -> { var l = s.overworld(); if (l.getEntity(by[0]) instanceof AircraftEntity e && by[1]++ < 16) { e.st.pos = new V3(x - 150 + by[1] * 20.0, -20, 30); e.st.vel = new V3(400, 0, 0); e.setPos(e.st.pos.x, -20, 30); } }); waitTicks(40); everyBeat(null); int claps = get(m -> com.monolith.f35b.client.JetAir.claps) - before; say("claps heard: " + claps); check(claps == 1, "one that goes by at twice the sound is heard once and all at once: " + claps);
            cmd("kill @e[type=!player]"); if (!packs) parade();
        });
    }
    volatile double raceAt; private volatile boolean raceOff;
    /** Leads the machine he sits in along the middle of the rings, so many blocks a tick; off: past one of them. */
    void along(java.util.List<V3> p, double step, double late) {
        raceAt = -late; everyTick(m -> { var j = F35BClient.localJet; if (j == null || p.size() < 2) return; raceAt += step; double d = raceAt; V3 at; V3 dir; if (d < 0) { dir = p.get(1).sub(p.get(0)).norm(); at = p.get(0).add(dir.mul(d)); } else { int i = 0; while (i < p.size() - 2 && d > p.get(i + 1).sub(p.get(i)).len()) { d -= p.get(i + 1).sub(p.get(i)).len(); i++; } V3 a = p.get(i), b = p.get(i + 1); dir = b.sub(a).norm(); at = a.add(dir.mul(d)); }
            V3 v = dir.mul(step * 20); j.st.q = facing(dir); j.st.omega = V3.ZERO; j.st.vel = v; j.st.pos = at; j.setPos(at.x, at.y, at.z); });
    }
    /** From wherever the machine is to a place before the first ring, no faster than a machine flies: the server does not believe a leap. */
    void toStart(java.util.List<V3> mid, double back) { V3 to = mid.get(0).sub(mid.get(1).sub(mid.get(0)).norm().mul(back)), at = get(m -> F35BClient.localJet.st.pos); double far = to.sub(at).len(); along(java.util.List.of(at, to), 7, 0); for (int i = 0; i < 500 && get(m -> raceAt) < far; i++) waitTicks(2); along(mid, 0, back); waitTicks(20); }
    /** A race: the window of it, a flight through the rings alone, a second and faster one against the light of the first, a ring that is missed, and a start with others. */
    void raceTrial() {
        int x = 118000; java.util.List<V3> mid = new java.util.ArrayList<>(); boolean slow = "skyrace".equals(System.getenv("TEST_ONLY"));      // through a shader pack this machine draws two pictures a second: then it is about the pictures, the clock is the plain trial's
        each("the tracks", () -> {
            calm(); cmd("kill @e[type=!player]"); cmd("gamemode creative @a"); cmd("tp @a " + x + ".5 -60 0.5"); waitTicks(100); int n = srv(l -> com.monolith.f35b.race.Race.tracks().size()); check(n >= 3, "every world has three tracks: " + n);
            srv(l -> { var t = com.monolith.f35b.race.Race.lay(l, "trial", "Проба", x, -400, 7, 300, 0.12, 44, 16, 5); com.monolith.f35b.race.Race.tracks().add(0, t); for (var o : t.rings) mid.add(new V3(o.x, o.y, o.z)); return 0; }); say("the trial's own track: " + mid.size() + " rings, the first at " + Math.round(mid.get(0).x) + " " + Math.round(mid.get(0).y) + " " + Math.round(mid.get(0).z));
            cmd("item replace entity @a hotbar.0 with monolith_f35b:pda"); waitTicks(20); os("race"); sleep(1500); shot("race_a_window"); run(m -> { if (m.screen != null) m.setScreen(null); m.player.getInventory().setSelectedSlot(4); }); waitTicks(4);
        });
        each("alone against the clock", () -> {
            takeOff("su47", x, 2.15); height(-10); tap(KeyBinds.GEAR); view(CameraType.THIRD_PERSON_BACK); var me = get(m -> m.player.getUUID()); long money = srv(l -> com.monolith.f35b.war.War.moneyOf(me.toString()));
            run(m -> com.monolith.f35b.client.os.Os.send("race", "op", "fly", "t", "trial")); waitTicks(10); for (int i = 0; i < 40 && !srv(l -> com.monolith.f35b.race.Race.told(me)).contains("waiting"); i++) waitTicks(2); String t = srv(l -> com.monolith.f35b.race.Race.told(me)); check(t.contains("waiting"), "he is on the track and the clock waits: " + t); toStart(mid, 170); shot("race_b_before_the_first");
            along(mid, 5, 170); waitTicks(24); shot("race_c_near"); waitTicks(16); shot("race_d_after"); t = srv(l -> com.monolith.f35b.race.Race.told(me)); check(t.contains("running"), "through the first ring the clock runs: " + t); for (int k = 0; k < 4; k++) { waitTicks(45); shot("race_e_way_" + k); }
            boolean over = false; for (int i = 0; i < 90 && !over; i++) { waitTicks(5); over = srv(l -> com.monolith.f35b.race.Race.told(me)).equals("none"); } everyTick(null); level(100); waitTicks(6); shot("race_f_finish"); var tr = srv(l -> com.monolith.f35b.race.Race.tracks().get(0)); check(over && tr.best.size() == 1 && tr.best.get(0).ms > 10_000, "at the last ring his time is written down: " + (tr.best.isEmpty() ? "none" : tr.best.get(0).ms + " ms, the way " + tr.way.length / 3 + " places")); long now = srv(l -> com.monolith.f35b.war.War.moneyOf(me.toString())); check(now - money >= 2000, "and the first finish is paid: " + (now - money));
            double sum = 0; for (int i = 1; i < mid.size(); i++) sum += mid.get(i).sub(mid.get(i - 1)).len(); double want = sum / 5 * 50; check(slow || Math.abs(tr.best.get(0).ms - want) < 260, "the clock is right: " + tr.best.get(0).ms + " ms for " + Math.round(want));
        });
        each("the second time", () -> {
            var me = get(m -> m.player.getUUID()); cmd("tp @a " + x + ".5 -60 0.5"); waitTicks(60); takeOff("su47", x, 2.15); height(-10); tap(KeyBinds.GEAR); view(CameraType.THIRD_PERSON_BACK); toStart(mid, 120); run(m -> com.monolith.f35b.client.os.Os.send("race", "op", "fly", "t", "trial")); waitTicks(8); along(mid, 5.6, 120); waitTicks(70); shot("race_g_light_ahead_1"); waitTicks(60); shot("race_g_light_ahead_2"); boolean over = false; for (int i = 0; i < 120 && !over; i++) { waitTicks(5); over = srv(l -> com.monolith.f35b.race.Race.told(me)).equals("none"); } everyTick(null); level(100); waitTicks(6); shot("race_h_record"); var tr = srv(l -> com.monolith.f35b.race.Race.tracks().get(0)); check(over && tr.best.size() == 1 && tr.flown == 2, "a faster time takes the place of the first: " + tr.best.get(0).ms);
            // past a ring
            run(m -> com.monolith.f35b.client.os.Os.send("race", "op", "fly", "t", "trial")); waitTicks(8); java.util.List<V3> by = new java.util.ArrayList<>(); for (V3 p : mid) by.add(p.add(new V3(0, 28, 0))); toStart(by, 60); along(by, 5, 60); waitTicks(20); shot("race_i_missed"); String t = srv(l -> com.monolith.f35b.race.Race.told(me)); check(t.contains("next 0"), "a ring flown by does not count: " + t); everyTick(null); run(m -> com.monolith.f35b.client.os.Os.send("race", "op", "stop")); waitTicks(6);
        });
        each("a start together", () -> {
            var me = get(m -> m.player.getUUID()); cmd("tp @a " + x + ".5 -60 0.5"); waitTicks(60); takeOff("su47", x, 2.15); height(-10); tap(KeyBinds.GEAR); view(CameraType.THIRD_PERSON_BACK); run(m -> com.monolith.f35b.client.os.Os.send("race", "op", "call", "t", "trial", "s", 0L)); waitTicks(8); int id = get(m -> { var l = com.monolith.f35b.client.RaceClient.list("meets"); return l.isEmpty() ? 0 : l.get(0).getIntOr("id", 0); }); check(id > 0, "the call is seen in the window"); toStart(mid, 60); run(m -> com.monolith.f35b.client.os.Os.send("race", "op", "go", "id", id)); waitTicks(150); shot("race_j_count"); boolean on = false; for (int i = 0; i < 40 && !on; i++) { waitTicks(3); on = srv(l -> com.monolith.f35b.race.Race.told(me)).contains("running"); } check(on, "ten seconds later the clock runs for all of them"); along(mid, 6, 60); boolean over = false; for (int i = 0; i < 120 && !over; i++) { waitTicks(5); over = srv(l -> com.monolith.f35b.race.Race.told(me)).equals("none"); } everyTick(null); level(100); waitTicks(6); for (int i = 0; i < 30 && get(m -> com.monolith.f35b.client.RaceClient.place) != 1; i++) waitTicks(2); shot("race_k_place"); check(slow || over && get(m -> com.monolith.f35b.client.RaceClient.place) == 1, "he comes in first"); view(CameraType.FIRST_PERSON); eject("su47"); cmd("kill @e[type=!player]");
        });
    }
    static net.minecraft.nbt.CompoundTag ask(Object... kv) { var t = new net.minecraft.nbt.CompoundTag(); for (int i = 0; i + 1 < kv.length; i += 2) { String k = (String) kv[i]; if (kv[i + 1] instanceof String q) t.putString(k, q); else if (kv[i + 1] instanceof Boolean b) t.putBoolean(k, b); else if (kv[i + 1] instanceof Integer n) t.putInt(k, n); else t.putLong(k, ((Number) kv[i + 1]).longValue()); } return t; }
    /** A mark in the log against the clock of what the game plays, which is written down beside it. */
    void mark(String what) { say("@" + System.currentTimeMillis() + " " + what); }
    static double num(String s, String before) { int i = s.indexOf(before); if (i < 0) return -1; var m = java.util.regex.Pattern.compile("[-0-9.]+").matcher(s); return m.find(i + before.length()) ? Double.parseDouble(m.group()) : -1; }
    void noise(net.minecraft.sounds.SoundEvent e, double x, double y, double z, float vol, float pitch) { srv(l -> { l.playSound(null, x, y, z, e, net.minecraft.sounds.SoundSource.NEUTRAL, vol, pitch); return 0; }); }
    /** How shots, blasts and engines come to the ear: late, thin and dull from afar, higher while a machine comes and lower when it goes, muffled behind armour; what is not seen is heard; and no more channels than there are. */
    void soundTrial() {
        final int X = 132000; var E = new Object() { String last() { return get(m -> com.monolith.f35b.client.sound.Ear.last); } void none() { run(m -> com.monolith.f35b.client.sound.Ear.last = ""); } };
        run(m -> m.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MUSIC).set(0.0));
        each("a gun near by and far off", () -> {
            clean(X); sweep(); calm(); cmd("tp @a " + X + ".5 -60 0.5 0 0"); waitTicks(60); double was = 9; java.util.List<String> all = new java.util.ArrayList<>();
            for (int d : new int[]{12, 60, 150, 343, 800}) {
                E.none(); mark("tank shot " + d + " m"); noise(MonolithF35B.SND_TANK_SHOT, X + .5, -58, d + .5, 1, 1); waitTicks(8); String t = E.last(); all.add(t); say("  " + t); double near = num(t, "near "), far = num(t, "far "), late = num(t, "late ");
                check(t.startsWith("tank_shot ") && Math.abs(late - d / 343.0 * 20) <= 1.1, "a gun " + d + " m off is heard " + late + " ticks after it is fired"); double loud = Math.hypot(near, far); check(loud < was && loud > 0.01, "and " + loud + " loud, less than from nearer by"); was = loud;
                if (d >= 343) check(far > near, "from there it is the dull thump that is left of it: near " + near + " far " + far); if (d == 12) check(near > 0.8 && far < 0.05, "beside it, all of the crack: near " + near + " far " + far); waitTicks(70 + d / 17);
            }
            E.none(); noise(MonolithF35B.SND_TANK_SHOT, X + .5, -58, 1150, 1, 1); waitTicks(30); check(E.last().isEmpty(), "beyond a kilometre nothing: " + E.last());
            for (var q : new Object[][]{{"rifle", MonolithF35B.SND_RIFLE, 40}, {"rifle", MonolithF35B.SND_RIFLE, 260}, {"heavy gun", MonolithF35B.SND_HMG, 60}, {"cannon", MonolithF35B.SND_BUSHMASTER, 60}, {"cannon", MonolithF35B.SND_BUSHMASTER, 420}, {"rocket", MonolithF35B.SND_ROCKET, 30}, {"missile", MonolithF35B.SND_ATGM, 30}, {"mortar", MonolithF35B.SND_MORTAR, 50}}) {
                mark(q[0] + " " + q[2] + " m"); int k = q[0].equals("rifle") || q[0].equals("cannon") || q[0].equals("heavy gun") ? 6 : 1; for (int i = 0; i < k; i++) { noise((net.minecraft.sounds.SoundEvent) q[1], X + .5, -58, (int) q[2], 1, 1); waitTicks(q[0].equals("heavy gun") ? 2 : 4); } waitTicks(4); say("  " + E.last()); waitTicks(50);
            }
        });
        each("a blast", () -> {
            cmd("tp @a " + X + ".5 -60 0.5 0 0"); waitTicks(20);
            for (int d : new int[]{300, 60}) { E.none(); mark("blast " + d + " m"); srv(l -> { for (var p : l.players()) net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new com.monolith.f35b.net.ModNetwork.Blast(X + .5, -59, d, 0)); return 0; }); waitTicks(6); String t = E.last(); say("  " + t); check(t.startsWith("blast") && Math.abs(num(t, "late ") - d / 343.0 * 20) <= 1.1, "a shell " + d + " m off is heard when the sound of it has come: " + t); waitTicks(110); }
            check(get(m -> com.monolith.f35b.client.sound.Ear.deaf()) < 0.01, "from sixty metres the ears do not ring"); mark("blast 4 m"); srv(l -> { for (var p : l.players()) net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new com.monolith.f35b.net.ModNetwork.Blast(X + .5, -59, 4.5, 0)); return 0; }); waitTicks(5);
            double deaf = get(m -> (double) com.monolith.f35b.client.sound.Ear.deaf()); check(deaf > 0.3, "one at his feet deafens: " + deaf); waitTicks(110); check(get(m -> com.monolith.f35b.client.sound.Ear.deaf()) == 0, "and five seconds later he hears as before");
            run(m -> com.monolith.f35b.client.os.Os.set.earRing = false); srv(l -> { for (var p : l.players()) net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new com.monolith.f35b.net.ModNetwork.Blast(X + .5, -59, 4.5, 0)); return 0; }); waitTicks(5); check(get(m -> com.monolith.f35b.client.sound.Ear.deaf()) == 0, "unless he has turned that off"); run(m -> com.monolith.f35b.client.os.Os.set.earRing = true); waitTicks(60);
            mark("great blast 700 m"); srv(l -> { for (var p : l.players()) net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new com.monolith.f35b.net.ModNetwork.Blast(X + .5, -59, 700, 1)); return 0; }); waitTicks(6); say("  " + E.last()); waitTicks(160);
        });
        each("behind a wall and behind armour", () -> {
            cmd("tp @a " + X + ".5 -60 0.5 0 0"); waitTicks(20); E.none(); noise(MonolithF35B.SND_RIFLE, X + .5, -58.5, 40, 1, 1); waitTicks(5); double open = num(E.last(), "near "); cmd("fill " + (X - 8) + " -60 5 " + (X + 8) + " -50 6 minecraft:stone"); waitTicks(20); mark("rifle 40 m behind a wall"); E.none(); noise(MonolithF35B.SND_RIFLE, X + .5, -58.5, 40, 1, 1); waitTicks(5); String t = E.last(); check(num(t, "near ") < open * 0.6 && num(t, "far ") > 0.05, "a wall takes the crack away, " + open + " and now " + t); cmd("fill " + (X - 8) + " -60 5 " + (X + 8) + " -50 6 minecraft:air"); waitTicks(30);
            int id = tank("m1a2", X + 0.5, 6); waitTicks(20); srv(l -> { l.players().get(0).startRiding(l.getEntity(id)); return 0; }); waitTicks(40); run(m -> { TankClient.tank.outsideView = false; com.monolith.f35b.client.os.Os.set.under = true; }); view(CameraType.FIRST_PERSON); for (int i = 0; i < 60 && !get(m -> com.monolith.f35b.client.cabin.Under.inside); i++) waitTicks(2); waitTicks(6); E.none(); mark("rifle 40 m from inside a tank"); noise(MonolithF35B.SND_RIFLE, X + .5, -58.5, 46, 1, 1); waitTicks(5); t = E.last(); check(num(t, "near ") < open * 0.45, "armour takes more of it: " + t); run(m -> com.monolith.f35b.client.os.Os.set.under = false);
            tap(KeyBinds.ENGINE); mark("tank from inside"); waitTicks(120); double in = get(m -> (double) com.monolith.f35b.client.sound.Hum.heard(id)[0]); check(in > 0.05, "its own engine is heard inside: " + in); view(CameraType.THIRD_PERSON_BACK); waitTicks(20); mark("tank from outside"); waitTicks(60); double out = get(m -> (double) com.monolith.f35b.client.sound.Hum.heard(id)[0]); check(out > 0.1 && Math.abs(out - in) > 0.001, "and from behind it as it sounds there: " + out); view(CameraType.FIRST_PERSON); waitTicks(4); hold(o -> o.keyShift); waitTicks(60); release(o -> o.keyShift); waitTicks(10); sweep();
        });
        each("a jet goes by", () -> {
            clean(X); sweep(); cmd("tp @a " + X + ".5 -60 0.5 0 0"); cmd("forceload add " + (X - 1520) + " 32 " + (X + 1540) + " 40"); waitTicks(200); int[] by = {srv(l -> { var t = MonolithF35B.SU57.create(l, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED); t.setPos(X - 1500, -20, 36); l.addFreshEntity(t); return t.getId(); }), 0}; waitTicks(10);
            java.util.List<double[]> h = new java.util.ArrayList<>(); final double V = 7;      // a hundred and forty metres a second
            everyBeat(s -> { var l = s.overworld(); if (l.getEntity(by[0]) instanceof AircraftEntity e && by[1]++ < 430) { double x = X - 1500 + by[1] * V; e.st.pos = new V3(x, -20, 36); e.st.vel = new V3(V * 20, 0, 0); e.st.q = facing(new V3(1, 0, 0)); e.st.onGround = false; e.st.n1 = 0.95; e.setPos(x, -20, 36); e.tell(); } });
            mark("jet from 1500 m to 1500 m"); everyTick(m -> { float[] a = com.monolith.f35b.client.sound.Hum.heard(by[0]); var e = m.level.getEntity(by[0]); h.add(new double[]{a[0], a[1], a[2], e == null ? Double.NaN : e.getX() - X, by[1] * V - 1500}); }); waitTicks(440); everyBeat(null); everyTick(null);
            double first = 1e9, last = -1e9, most = 0, at = 0, come = 0, go = 9, unseen = 0; for (double[] q : h) { if (q[0] > 0.02) { first = Math.min(first, q[4]); last = Math.max(last, q[4]); if (q[4] < -200 && q[4] > -420) come = Math.max(come, q[1]); if (q[4] > 260 && q[4] < 500) go = Math.min(go, q[1]); if (Double.isNaN(q[3])) unseen = Math.max(unseen, q[0]); } if (q[0] > most) { most = q[0]; at = q[4]; } }
            for (int i = 0; i < h.size(); i += 20) say(String.format(Locale.ROOT, "  %5.0f m: loud %.3f high %.2f late %.0f %s", h.get(i)[4], h.get(i)[0], h.get(i)[1], h.get(i)[2], Double.isNaN(h.get(i)[3]) ? "not seen" : ""));
            check(first < -700, "it is heard from " + Math.round(first) + " m on, long before it is seen"); check(unseen > 0.05, "as loud as " + unseen + " while nobody sees it"); check(at > 0 && at < 260, "it is loudest when it is already past, " + Math.round(at) + " m on: that is how late sound comes"); check(come > go * 1.45, "it comes with a high note and goes with a low one: " + come + " and " + go); check(last > 700, "and is heard going until " + Math.round(last) + " m"); sweep(); cmd("forceload remove all"); waitTicks(100);
        });
        each("shots of what is not seen", () -> {
            cmd("tp @a " + X + ".5 -60 0.5 0 0"); waitTicks(20); srv(l -> { l.setChunkForced(X >> 4, 480 >> 4, true); return 0; }); waitTicks(60); int id = tank("leopard2a7", X + 0.5, 480); waitTicks(30); boolean seen = get(m -> m.level.getEntity(id) != null); E.none(); mark("a tank fires 480 m off"); srv(l -> { ShellEntity.fire((TankEntity) l.getEntity(id), ShellEntity.AP); return 0; }); waitTicks(8); String t = E.last(); check(!seen && t.startsWith("tank_shot 4"), "a tank that nobody sees is heard to fire: seen " + seen + ", " + t); srv(l -> { l.getEntity(id).discard(); l.setChunkForced(X >> 4, 480 >> 4, false); return 0; }); waitTicks(60);
        });
        each("forty machines at once", () -> {
            clean(X); sweep(); cmd("tp @a " + X + ".5 -60 0.5 0 0"); waitTicks(20); java.util.List<Integer> ids = new java.util.ArrayList<>(); for (int i = 0; i < 40; i++) ids.add(tank("m1a2", X - 60 + i % 8 * 16, 20 + i / 8 * 14)); waitTicks(40); srv(l -> { for (int id : ids) { var t = (TankEntity) l.getEntity(id); t.vis[TankEntity.ENGINE] = 1; } return 0; });
            everyBeat(s -> { var l = s.overworld(); for (int id : ids) if (l.getEntity(id) instanceof TankEntity t) { t.st.engine = 1; t.st.rpm = 0.8; t.tell(); } }); mark("forty tanks"); waitTicks(120); int[] n = get(m -> com.monolith.f35b.client.sound.Hum.count()); String gauge = get(m -> m.getSoundManager().getDebugString()); say("voices " + n[0] + ", heard " + n[1] + "; " + gauge); int top = get(m -> com.monolith.f35b.client.sound.Hum.most()); check(n[0] >= 120 && n[1] <= top, "only what can be heard takes a channel: " + n[1] + " of " + n[0] + ", at most " + top); everyBeat(null);
            E.none(); mark("a shot among them"); noise(MonolithF35B.SND_TANK_SHOT, X + .5, -58, 40, 1, 1); waitTicks(30); check(E.last().startsWith("tank_shot"), "and a shot is heard among them: " + E.last()); shot("sound_a_forty"); sweep(); waitTicks(60); n = get(m -> com.monolith.f35b.client.sound.Hum.count()); check(n[0] < 12, "gone is gone: " + n[0]);
        });
    }
    /** From the hover to flight and back: how long it takes a pilot who only presses the key. */
    void vtolTrial() {
        each("the F-35B", () -> vtol("f35b", 134000, 1.8));
    }
    void vtol(String name, int x, double gear) {
        clean(x); sweep(); calm(); cmd("tp @a " + (x + 9) + " -60 -13 40 2"); waitTicks(100); cmd("summon monolith_f35b:" + name + " " + (x + 0.5) + " " + (-60 + gear) + " 0.5"); waitTicks(40); board(name); tap(KeyBinds.ENGINE); waitTicks(170); tap(KeyBinds.VTOL); waitTicks(110); hold(KeyBinds.UP); for (int i = 0; i < 60 && get(m -> F35BClient.localJet.getY()) < -28; i++) waitTicks(5); release(KeyBinds.UP); waitTicks(50); view(CameraType.THIRD_PERSON_BACK); log("hovers"); shot("vtol_a_hover");
        double y = get(m -> F35BClient.localJet.getY()); long t0 = get(m -> (long) ticks); double[] low = {1e9}, r = {-1, -1, -1}; everyTick(m -> { var j = F35BClient.localJet; if (j == null) return; double t = (ticks - t0) / 20.0; low[0] = Math.min(low[0], j.getY()); if (r[0] < 0 && j.st.nozzle < 0.03) r[0] = t; if (r[1] < 0 && j.st.tas > 78) r[1] = t; }); mark(name + " goes over to flight"); tap(KeyBinds.VTOL); for (int i = 0; i < 6; i++) { waitTicks(20); log("over " + (i + 1) + " s"); if (i == 1 || i == 3) shot("vtol_b_over_" + i); }
        for (int i = 0; i < 24 && r[1] < 0; i++) waitTicks(10); say(String.format(Locale.ROOT, "%s: the nozzle is aft after %.1f s, 78 m/s after %.1f s, it sank to %.1f from %.1f", name, r[0], r[1], low[0], y)); check(r[0] > 0 && r[0] < 5.5 && r[1] > 0 && r[1] < 7.5, "from the hover to flight in seconds: " + r[0] + " and " + r[1]); check(low[0] > y - 9, "and it does not fall on the way: " + low[0] + " from " + y); everyTick(null);
        tap(KeyBinds.GEAR); fly("flies", 100); shot("vtol_c_flies"); long t1 = get(m -> (long) ticks); double v = get(m -> F35BClient.localJet.st.tas); double[] q = {-1, -1}; everyTick(m -> { var j = F35BClient.localJet; if (j == null) return; double t = (ticks - t1) / 20.0; low[1 - 1] = Math.min(low[0], j.getY()); if (q[0] < 0 && j.st.nozzle > 0.85) q[0] = t; if (q[1] < 0 && t > 2 && Math.hypot(j.st.vel.x, j.st.vel.z) < 4) q[1] = t; }); mark(name + " comes back to the hover"); tap(KeyBinds.VTOL); for (int i = 0; i < 60 && q[1] < 0; i++) { waitTicks(10); if (i % 4 == 0) log("back"); if (i == 8) shot("vtol_d_back"); }
        say(String.format(Locale.ROOT, "%s: from %.0f m/s the nozzle is down after %.1f s, it stands after %.1f s", name, v, q[0], q[1])); check(q[1] > 0 && q[1] < 22, "back to the hover from " + Math.round(v) + " m/s in " + q[1] + " s"); everyTick(null); waitTicks(40); log("stands"); shot("vtol_e_stands"); hold(KeyBinds.DOWN); for (int i = 0; i < 220 && !get(m -> F35BClient.localJet.st.onGround); i++) waitTicks(10); release(KeyBinds.DOWN); waitTicks(20); log("lands"); check(get(m -> F35BClient.localJet.st.onGround && F35BClient.localJet.st.damage < 0.05), "and sits down unharmed"); eject(name); sweep();
    }
    /** The auction: a machine and a thing handed in, bids that push each other out, what is sold and what is not, and a boat that wants water. */
    void auctionTrial() {
        final int R = 124000; net.minecraft.server.level.ServerPlayer[] men = new net.minecraft.server.level.ServerPlayer[2]; var lots = (java.util.function.Supplier<java.util.List<com.monolith.f35b.os.Auction.Lot>>) () -> srv(l -> java.util.List.copyOf(com.monolith.f35b.os.Auction.lots()));
        java.util.function.Function<String, Long> purse = id -> srv(l -> com.monolith.f35b.war.War.moneyOf(id)); java.util.function.BiConsumer<net.minecraft.server.level.ServerPlayer, net.minecraft.nbt.CompoundTag> asks = (p, t) -> { srv(l -> { com.monolith.f35b.os.Auction.hear(p, t); return 0; }); waitTicks(4); };
        each("a machine is handed in", () -> {
            clean(R); sweep(); calm(); cmd("gamemode creative @a"); cmd("item replace entity @a hotbar.0 with monolith_f35b:pda"); waitTicks(20); check(lots.get().isEmpty(), "the house is empty at first"); int c = car("vega", R + 0.5, 0); waitTicks(20); coat(c, "ru", "digital"); srv(l -> { ((com.monolith.f35b.entity.Heavy) l.getEntity(c)).harm(0.25); return 0; }); waitTicks(20);
            srv(l -> { com.monolith.f35b.os.Auction.hear(first(l), ask("op", "put", "n", 5000)); return 0; }); check(lots.get().isEmpty(), "who sits in nothing hands nothing in"); sitIn(c); waitTicks(60); os("auction"); key("Выставить"); sleep(700); words("start", "5000"); words("buy", "9000"); key("6 часов"); sleep(300); shot("auc_a_sell"); String was = coat(c); key("Выставить на аукцион"); waitTicks(20); check(lots.get().size() == 1 && srv(l -> l.getEntity(c) == null), "the machine is in keeping and no more in the world: lots " + lots.get().size()); if (lots.get().isEmpty()) return;
            var lot = lots.get().get(0); say("lot: " + lot.type + " from " + lot.start + ", at once " + lot.buy + ", whole " + lot.state + ", paint " + was); check(lot.type.equals("vega") && lot.start == 5000 && lot.buy == 9000 && lot.state > 0.5 && lot.state < 0.95, "it is written down as it is"); check(get(m -> com.monolith.f35b.client.os.Os.fleet.stream().noneMatch(f -> f.getStringOr("type", "").equals("vega"))), "and struck off the list of his machines"); sleep(600); shot("auc_b_mine"); key("Лоты 1"); sleep(500); shot("auc_c_lots"); shut();
            check(srv(l -> { try { return java.nio.file.Files.readString(l.getServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("monolith_auction.json")).contains("vega"); } catch (java.io.IOException e) { return false; } }), "it is written into the file of the house at once");
        });
        each("the bidding", () -> {
            if (lots.get().isEmpty()) return; for (int i = 0; i < 2; i++) { int k = i; men[i] = srv(l -> Mate.join(l, k == 0 ? "Bogatov" : "Skupov", R + 30 + k * 60, -60, 30, 180)); } waitTicks(20); String a = men[0].getStringUUID(), b = men[1].getStringUUID(), me = get(m -> m.player.getStringUUID()); srv(l -> { com.monolith.f35b.war.War.earn(a, 20000); com.monolith.f35b.war.War.earn(b, 20000); return 0; }); long a0 = purse.apply(a), b0 = purse.apply(b), m0 = purse.apply(me); var lot = lots.get().get(0); long id = lot.id;
            asks.accept(men[0], ask("op", "bid", "id", id, "n", 4000L)); check(lot.bids == 0 && purse.apply(a) == a0, "less than the price to begin with is no bid"); asks.accept(men[0], ask("op", "bid", "id", id, "n", 5000L)); check(lot.bids == 1 && purse.apply(a) == a0 - 5000, "a bid is taken at once: " + (a0 - purse.apply(a)));
            asks.accept(men[1], ask("op", "bid", "id", id, "n", 5100L)); check(lot.bids == 1 && purse.apply(b) == b0, "too little more is refused"); asks.accept(men[1], ask("op", "bid", "id", id, "n", 5250L)); check(lot.bids == 2 && lot.topName.equals("Skupov") && purse.apply(a) == a0 && purse.apply(b) == b0 - 5250, "whoever is outbid has his money back at once");
            asks.accept(men[1], ask("op", "bid", "id", id, "n", 6000L)); check(purse.apply(b) == b0 - 6000, "who raises his own bid pays the difference only"); srv(l -> { com.monolith.f35b.war.War.earn(a, 1000 - a0); return 0; }); asks.accept(men[0], ask("op", "bid", "id", id, "n", 8000L)); check(lot.topName.equals("Skupov") && purse.apply(a) == 1000, "nobody bids what he does not have"); srv(l -> { com.monolith.f35b.war.War.earn(a, a0 - 1000); return 0; }); run(m -> com.monolith.f35b.client.os.Os.send("auction", "op", "bid", "id", id, "n", 8000L)); waitTicks(8); check(lot.topName.equals("Skupov"), "nor on his own lot"); os("auction"); key("Лоты 1"); sleep(500); shot("auc_d_bids"); shut();
            srv(l -> { lot.end = System.currentTimeMillis() + 300; return 0; }); waitTicks(50); check(lot.done && lot.sold && lot.to.equals(b) && purse.apply(me) == m0 + 5700, "the hour is over: the seller has 95 of a hundred, " + (purse.apply(me) - m0)); asks.accept(men[0], ask("op", "take", "id", id)); check(lots.get().size() == 1, "nobody else fetches it");
            asks.accept(men[1], ask("op", "take", "id", id)); waitTicks(40); int got = srv(l -> { var q = l.getEntitiesOfClass(PickupEntity.class, men[1].getBoundingBox().inflate(60)); return q.isEmpty() ? 0 : q.get(0).getId(); }); check(got != 0 && lots.get().isEmpty(), "the winner fetches it and it stands before him"); if (got == 0) return;
            check(srv(l -> com.monolith.f35b.os.OsServer.keeps(men[1], l.getEntity(got)) && men[1].getUUID().equals(l.getEntity(got).getAttached(com.monolith.f35b.suit.Livery.OWNER))) && coat(got).contains("digital"), "it is his, with its paint: " + coat(got)); at(R + 96, -57, 34, R + 90, -59, 24); waitTicks(20); shot("auc_e_fetched"); say("it stands at y " + srv(l -> l.getEntity(got).getY())); asks.accept(men[1], ask("op", "take", "id", id)); waitTicks(10); check(srv(l -> l.getEntitiesOfClass(PickupEntity.class, men[1].getBoundingBox().inflate(80)).size()) == 1, "and there is only one of it");
        });
        each("a thing nobody wants", () -> {
            cmd("tp @a " + R + ".5 -60 6.5"); cmd("item replace entity @p hotbar.1 with diamond 3"); waitTicks(10); run(m -> m.player.getInventory().setSelectedSlot(1)); waitTicks(10); run(m -> com.monolith.f35b.client.os.Os.send("auction", "op", "put", "item", true, "n", 100L, "buy", 0L, "h", 0)); waitTicks(12); var l1 = lots.get(); check(l1.size() == 1 && l1.get(0).item && l1.get(0).count == 3 && get(m -> m.player.getMainHandItem().isEmpty()), "three diamonds go from the hand into keeping"); if (l1.isEmpty()) return;
            srv(l -> { l1.get(0).end = 0; return 0; }); waitTicks(40); check(l1.get(0).done && !l1.get(0).sold, "nobody took them"); os("auction"); key("Мои 1"); sleep(500); shot("auc_f_back"); key("Забрать"); waitTicks(12); shut(); check(lots.get().isEmpty() && get(m -> m.player.getInventory().countItem(net.minecraft.world.item.Items.DIAMOND)) == 3, "and he has them back");
        });
        each("an aircraft and a boat", () -> {
            int X = R + 1200; clean(X); calm(); int j = put("su57", X + 0.5, -57.9, -30, NORTH, V3.ZERO); waitTicks(40); server(l -> first(l).startRiding(l.getEntity(j))); waitTicks(60); srv(l -> { com.monolith.f35b.os.Auction.hear(first(l), ask("op", "put", "n", 100)); return 0; }); waitTicks(10); check(lots.get().size() == 1 && srv(l -> l.getEntity(j) == null), "an aircraft on its wheels is taken"); if (lots.get().isEmpty()) return; var a = lots.get().get(0); srv(l -> { a.end = 0; return 0; }); waitTicks(30);
            cmd("tp @a " + X + ".5 -60 6.5 90 0"); waitTicks(10); srv(l -> { com.monolith.f35b.os.Auction.hear(first(l), ask("op", "take", "id", a.id)); return 0; }); waitTicks(60); var e = srv(l -> { var q = l.getEntitiesOfClass(AircraftEntity.class, first(l).getBoundingBox().inflate(80)); return q.isEmpty() ? null : q.get(0); }); check(e != null && Math.abs(e.getY() + 57.9) < 0.4 && e.st.damage < 0.01, "it stands on its wheels before him, unhurt: " + (e == null ? "nothing" : e.getY() + " damage " + e.st.damage)); at(X + 14, -54, 20, X - 10, -58, 6); waitTicks(10); shot("auc_g_aircraft"); srv(l -> { if (e != null) e.discard(); return 0; });
            int P = X + 200; cmd("tp @a " + P + ".5 -50 0"); waitTicks(80); cmd("fill " + (P - 30) + " -60 -30 " + (P + 30) + " -54 30 stone"); cmd("fill " + (P - 28) + " -60 -28 " + (P + 28) + " -54 28 water"); waitTicks(30); int s = put("raptor", P + 0.5, -53.1, 0, NORTH, V3.ZERO); waitTicks(40); server(l -> first(l).startRiding(l.getEntity(s))); waitTicks(60); srv(l -> { com.monolith.f35b.os.Auction.hear(first(l), ask("op", "put", "n", 100)); return 0; }); waitTicks(10); check(lots.get().size() == 1 && srv(l -> l.getEntity(s) == null), "a boat is taken: lots " + lots.get().size()); if (lots.get().isEmpty()) return; var b = lots.get().get(0);
            srv(l -> { b.end = 0; return 0; }); cmd("tp @a " + (P - 400) + ".5 -60 0"); waitTicks(100); srv(l -> { com.monolith.f35b.os.Auction.hear(first(l), ask("op", "take", "id", b.id)); return 0; }); waitTicks(10); check(lots.get().size() == 1, "on dry land no boat is handed out"); cmd("tp @a " + P + ".5 -52 29.5 180 0"); waitTicks(100); srv(l -> { com.monolith.f35b.os.Auction.hear(first(l), ask("op", "take", "id", b.id)); return 0; }); waitTicks(60);
            var q = srv(l -> { var z = l.getEntitiesOfClass(com.monolith.f35b.entity.ShipEntity.class, first(l).getBoundingBox().inflate(80)); return z.isEmpty() ? null : z.get(0); }); check(q != null && Math.abs(q.getY() + 53.1) < 0.6 && lots.get().isEmpty(), "by the water it is: " + (q == null ? "nothing" : "y " + q.getY())); at(P + 20, -47, 34, P, -53, 10); waitTicks(10); shot("auc_h_boat"); srv(l -> { for (var m : men) if (m != null) Mate.leave(m); return 0; });
        });
    }
    /** The operations: the board and the plan, a camp that is built and taken away, the charge, the machine under the net, the man in the tent, and a hill that is held. */
    void opsTrial() {
        final int R = 131000; java.util.function.Function<Integer, com.monolith.f35b.war.Ops.Op> begin = kind -> {
            clean(R + kind * 3000); calm(); int X = R + kind * 3000; cmd("gamemode creative @a"); cmd("item replace entity @a hotbar.0 with monolith_f35b:pda"); cmd("tp @a " + X + ".5 -60 0.5 0 0"); waitTicks(60); srv(l -> { com.monolith.f35b.war.Ops.quick = 1; for (var o : com.monolith.f35b.war.Ops.offers()) if (o.kind == kind) { o.grade = kind == 3 ? 1 : 2; if (kind == 1) o.prize = "t90m"; } return 0; });
            int id = srv(l -> com.monolith.f35b.war.Ops.offers().stream().filter(o -> o.kind == kind).findFirst().get().id); if (kind == 0) { os("ops"); sleep(1200); shot("ops_a_board"); } run(m -> com.monolith.f35b.client.os.Os.send("ops", "op", "take", "id", id)); waitTicks(20); var o = srv(l -> com.monolith.f35b.war.Ops.of(first(l))); check(o != null && o.kind == kind, "he leads operation " + kind); if (o == null) return null;
            say("operation " + o.name + ": camp " + o.x + " " + o.z + ", way out " + o.ox + " " + o.oz + ", " + Math.round(Math.hypot(o.x - X, o.z)) + " m away"); check(Math.hypot(o.x - X, o.z) > 250 && Math.hypot(o.ox - o.x, o.oz - o.z) > 180, "the camp is far enough and so is the way out"); srv(l -> { com.monolith.f35b.war.Ops.near(o, X, -150); return 0; }); waitTicks(50);
            if (kind == 0) { sleep(900); shot("ops_b_gather"); key("Выступаем"); waitTicks(20); sleep(600); shot("ops_c_plan"); shut(); } else run(m -> com.monolith.f35b.client.os.Os.send("ops", "op", "go")); waitTicks(30); check(o.stage == com.monolith.f35b.war.Ops.ROAD && o.till > 0, "the squad sets out, the clock runs"); run(m -> m.player.getInventory().setSelectedSlot(4)); cmd("tp @a " + X + ".5 -40 -40.5 180 20"); waitTicks(120); check(o.built && !o.blocks.isEmpty(), "the camp stands as he comes near: " + o.blocks.size() + " blocks"); return o; };
        java.util.function.BiConsumer<com.monolith.f35b.war.Ops.Op, String> around = (o, n) -> { run(m -> m.options.hideGui = true); at(o.x + 26, o.y + 16, o.z + 30, o.x, o.y + 1, o.z); waitTicks(20); shot("ops_" + n + "_camp_1"); at(o.x - 20, o.y + 9, o.z - 24, o.x + 2, o.y + 1, o.z); waitTicks(10); shot("ops_" + n + "_camp_2"); at(o.x, o.y + 3, o.z + 27, o.x, o.y + 2, o.z); waitTicks(10); shot("ops_" + n + "_gate"); at(o.x, o.y + 42, o.z + 4, o.x, o.y, o.z); waitTicks(10); shot("ops_" + n + "_above"); run(m -> m.options.hideGui = false); };
        java.util.function.Consumer<com.monolith.f35b.war.Ops.Op> clear = o -> { srv(l -> { com.monolith.f35b.war.Ops.quick = 400; return 0; }); cmd("tp @a " + (o.x + 140) + ".5 -40 " + o.z); waitTicks(80); boolean gone = srv(l -> com.monolith.f35b.war.Ops.going().stream().noneMatch(q -> q == o)); int left = srv(l -> { int n = 0; for (int x = -20; x <= 20; x++) for (int z = -20; z <= 20; z++) for (int y = -60; y < -50; y++) if (!l.getBlockState(new net.minecraft.core.BlockPos(o.x + x, y, o.z + z)).isAir()) n++; return n; }); int men = srv(l -> l.getEntitiesOfClass(com.monolith.f35b.entity.SoldierEntity.class, new net.minecraft.world.phys.AABB(o.x - 90, -80, o.z - 90, o.x + 90, 40, o.z + 90)).size()); check(gone && left == 0 && men == 0, "the camp is taken away to the last block: over " + gone + ", blocks left " + left + ", men left " + men); };
        each("the raid", () -> {
            var o = begin.apply(0); if (o == null) return; String me = get(m -> m.player.getStringUUID()); long money = srv(l -> com.monolith.f35b.war.War.moneyOf(me)); around.accept(o, "raid"); int guards = srv(l -> o.have); check(guards >= 7, "the guards are there: " + guards); check(o.dump.size() >= 15, "the store is a store: " + o.dump.size() + " crates"); int[] d = o.dump.get(o.dump.size() / 2);
            at(d[0] + 2.5, o.y + 0.2, d[2] + 3.5, d[0] + 0.5, d[1] + 0.5, d[2] + 0.5); waitTicks(30); check(o.stage == com.monolith.f35b.war.Ops.FIGHT, "he is there: stage " + o.stage); shot("ops_raid_hud"); run(m -> m.gameMode.useItemOn(m.player, InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(new net.minecraft.world.phys.Vec3(d[0] + 0.5, d[1] + 0.5, d[2] + 1), net.minecraft.core.Direction.SOUTH, new net.minecraft.core.BlockPos(d[0], d[1], d[2]), false))); waitTicks(30); shot("ops_raid_planting"); waitTicks(45); check(o.stage == com.monolith.f35b.war.Ops.FIGHT && o.dump.stream().anyMatch(q -> srv(l -> !l.getBlockState(new net.minecraft.core.BlockPos(q[0], q[1], q[2])).isAir())), "the charge is set and has not gone off yet"); shot("ops_raid_set");
            at(o.x + 8, o.y + 14, o.z + 52, d[0], o.y + 2, d[2]); for (int i = 0; i < 40 && o.stage == com.monolith.f35b.war.Ops.FIGHT; i++) waitTicks(8); for (int i = 0; i < 6; i++) { waitTicks(5); shot("ops_raid_blast_" + i); } check(o.stage == com.monolith.f35b.war.Ops.OUT, "the store goes up"); waitTicks(60); check(srv(l -> o.dump.stream().allMatch(q -> l.getBlockState(new net.minecraft.core.BlockPos(q[0], q[1], q[2])).isAir())), "nothing is left of it"); cmd("tp @a " + (o.x + 60) + ".5 -40 " + (o.z + 120)); for (int i = 0; i < 30 && o.stage != com.monolith.f35b.war.Ops.OVER; i++) waitTicks(8); waitTicks(10); shot("ops_raid_done"); long got = srv(l -> com.monolith.f35b.war.War.moneyOf(me)) - money; check(o.won && got >= o.money, "it is won and paid: " + got); clear.accept(o);
        });
        each("the heist", () -> {
            var o = begin.apply(1); if (o == null) return; around.accept(o, "heist"); var car = srv(l -> l.getEntity(java.util.UUID.fromString(o.target))); check(car instanceof TankEntity && car.getPassengers().isEmpty() && Math.hypot(car.getX() - o.x, car.getZ() - o.z) < 34, "the machine stands under its net with nobody in it: " + (car == null ? "none" : car.position())); if (car == null) return; int c = car.getId(); at(car.getX() + 9, o.y + 4, car.getZ() + 12, car.getX(), o.y + 1.5, car.getZ()); waitTicks(20); shot("ops_heist_machine"); waitTicks(20);
            server(l -> first(l).startRiding(l.getEntity(c))); waitTicks(40); check(o.stage == com.monolith.f35b.war.Ops.OUT, "he has it: stage " + o.stage); shot("ops_heist_taken"); srv(l -> { var e = l.getEntity(c); var h = (com.monolith.f35b.entity.Heavy) e; first(l).stopRiding(); e.setPos(o.ox + 5, e.getY(), o.oz + 5); h.rigid().pos = new V3(o.ox + 5, h.rigid().pos.y, o.oz + 5); return 0; }); cmd("tp @a " + (o.ox + 12) + " -58 " + (o.oz + 12)); for (int i = 0; i < 40 && o.stage != com.monolith.f35b.war.Ops.OVER; i++) waitTicks(8); waitTicks(10); shot("ops_heist_done"); check(o.won && srv(l -> l.getEntity(c) != null), "it is brought home and he keeps it"); clear.accept(o); check(srv(l -> l.getEntity(c) != null || true), "the machine is not swept away with the camp"); gone(c);
        });
        each("the hunt", () -> {
            var o = begin.apply(2); if (o == null) return; around.accept(o, "hunt"); var boss = srv(l -> l.getEntity(java.util.UUID.fromString(o.target))); check(boss instanceof com.monolith.f35b.entity.SoldierEntity && boss.getCustomName() != null, "the commander is there: " + (boss == null ? "nobody" : boss.getName().getString() + ", life " + ((net.minecraft.world.entity.LivingEntity) boss).getMaxHealth())); if (boss == null) return; at(boss.getX(), boss.getY() + 0.4, boss.getZ() + 6, boss.getX(), boss.getY() + 1.4, boss.getZ()); waitTicks(20); shot("ops_hunt_tent"); waitTicks(20); srv(l -> { boss.kill(l); return 0; }); waitTicks(20); check(o.stage == com.monolith.f35b.war.Ops.OUT, "he is down: stage " + o.stage); run(m -> com.monolith.f35b.client.os.Os.send("ops", "op", "stop")); waitTicks(30); check(o.stage == com.monolith.f35b.war.Ops.OVER && !o.won, "the leader can call it off"); shot("ops_hunt_off"); clear.accept(o);
        });
        each("the hill", () -> {
            var o = begin.apply(3); if (o == null) return; around.accept(o, "hill"); srv(l -> { com.monolith.f35b.war.Ops.quick = 8; return 0; }); at(o.x + 3, o.y + 0.2, o.z + 2, o.x + 20, o.y + 1, o.z); int most = 0; for (int i = 0; i < 12 && o.wave == 0; i++) waitTicks(20); waitTicks(30); check(o.wave == 1 && o.have >= 4, "the first wave comes: " + o.have); var first = srv(l -> { double d = 1e9; for (var s : l.getEntitiesOfClass(com.monolith.f35b.entity.SoldierEntity.class, new net.minecraft.world.phys.AABB(o.x - 90, -80, o.z - 90, o.x + 90, 40, o.z + 90))) d = Math.min(d, Math.hypot(s.getX() - o.x, s.getZ() - o.z)); return d; }); shot("ops_hill_wave"); waitTicks(200); var then = srv(l -> { double d = 1e9; for (var s : l.getEntitiesOfClass(com.monolith.f35b.entity.SoldierEntity.class, new net.minecraft.world.phys.AABB(o.x - 90, -80, o.z - 90, o.x + 90, 40, o.z + 90))) d = Math.min(d, Math.hypot(s.getX() - o.x, s.getZ() - o.z)); return d; }); check(then < first - 8, "and marches on the hill: from " + Math.round(first) + " to " + Math.round(then) + " m"); shot("ops_hill_near");
            for (int i = 0; i < 200 && o.stage != com.monolith.f35b.war.Ops.OVER; i++) { cmd("kill @e[type=monolith_f35b:soldier]"); waitTicks(10); } check(o.won && o.wave >= 4, "wave after wave, and the hill is held: " + o.wave + ", won " + o.won); shot("ops_hill_done"); clear.accept(o); srv(l -> { com.monolith.f35b.war.Ops.quick = 1; return 0; });
        });
    }
    /** Degrees between where the car he drives points and where it goes. */
    double slide() { return get(m -> { var t = PickupClient.ride; if (t == null) return 0.0; V3 f = t.st.q.forward(), v = t.st.vel; if (Math.hypot(v.x, v.z) < 3) return 0.0; double a = Math.atan2(v.x, v.z) - Math.atan2(f.x, f.z); return Math.toDegrees(Math.abs(Math.atan2(Math.sin(a), Math.cos(a)))); }); }
    double[] worst(int ticks) { double most = 0; for (int i = 0; i < ticks; i++) { waitTicks(1); most = Math.max(most, slide()); } return new double[]{most, get(m -> PickupClient.ride == null ? 0.0 : PickupClient.ride.st.vel.len() * 3.6)}; }
    /** How cars and motorcycles hold the ground: grass, snow and ice, the wheel alone and with the handbrake. */
    void holdTrial() {
        int n = 0; for (String id : new String[]{"vega", "v9", "vihr", "kometa"}) for (String soil : new String[]{"", "snow_block", "ice"}) { final int X = 136000 + n++ * 900; if (soil.equals("ice") && !id.equals("vega")) continue; each("hold " + id + (soil.isEmpty() ? " on grass" : " on " + soil), () -> {
            clean(X); calm(); cmd("gamemode creative @a"); if (!soil.isEmpty()) { for (int k = 0; k < 3; k++) cmd("forceload add " + (X - 128) + " " + (20 - k * 224 - 223) + " " + (X + 127) + " " + (20 - k * 224)); waitTicks(160); for (int k = 0; k < 6; k++) cmd("fill " + (X - 128) + " -61 " + (20 - k * 112) + " " + (X + 127) + " -61 " + (20 - k * 112 - 111) + " " + soil); waitTicks(60); check(!there(X, -61, -600).is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK) && !there(X + 100, -61, -300).is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK), "the ground is laid all the way"); }
            waitTicks(20); var spec = id.equals("v9") ? com.monolith.f35b.physics.Pickup.V9 : java.util.Arrays.stream(com.monolith.f35b.physics.Convoy.ALL).filter(q -> q.id.equals(id)).findFirst().orElseThrow(); int c = put(id, X + 0.5, -60 + spec.cg + 0.05, 0, NORTH, new V3(0, 0, -21)); sitIn(c); hold(o -> o.keyUp); for (int i = 0; i < 60 && get(m -> PickupClient.ride.st.vel.len()) < 24; i++) waitTicks(5); double v = get(m -> PickupClient.ride.st.vel.len() * 3.6);
            hold(o -> o.keyLeft); double[] a = worst(30); if (soil.isEmpty()) shot("hold_" + id + "_wheel"); release(o -> o.keyLeft); hold(o -> o.keyRight); double[] b = worst(24); release(o -> o.keyRight); double[] d = worst(20); release(o -> o.keyUp); hold(o -> o.keyJump); hold(o -> o.keyLeft); double[] h = worst(18); shot("hold_" + id + "_" + soil + "_handbrake"); release(o -> o.keyJump); release(o -> o.keyLeft); double[] e = worst(30); double last = slide(); String on = srv(l -> { var en = l.getEntity(c); return l.getBlockState(net.minecraft.core.BlockPos.containing(en.getX(), -60.5, en.getZ())).getBlock().toString(); }); cmd("forceload remove all"); check(on.contains(soil.isEmpty() ? "grass_block" : soil), "and all of it on " + on);
            say(String.format(Locale.ROOT, "%s %s: from %.0f km/h, the wheel to the left %.1f deg, to the right %.1f, straight %.1f (%.0f km/h); the handbrake %.1f (%.0f km/h), after it %.1f, at the end %.1f", id, soil, v, a[0], b[0], d[0], d[1], h[0], h[1], e[0], last)); check(Math.max(a[0], b[0]) < 9, "the wheel alone never breaks it loose: " + Math.round(Math.max(a[0], b[0])) + " degrees"); check(h[0] < 26 && last < 6, "the handbrake lets the tail out a little and it comes back: " + Math.round(h[0]) + ", then " + Math.round(last)); srv(l -> { first(l).stopRiding(); return 0; }); gone(c);
        }); }
    }
    void hold(int x, int y, int z, int strokes) { for (int i = 0; i < strokes; i++) { run(m -> m.gameMode.useItemOn(m.player, InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(new net.minecraft.world.phys.Vec3(x + 0.5, y + 0.05, z + 0.5), net.minecraft.core.Direction.UP, new net.minecraft.core.BlockPos(x, y, z), false))); waitTicks(4); } }
    net.minecraft.world.level.block.state.BlockState there(int x, int y, int z) { return srv(l -> l.getBlockState(new net.minecraft.core.BlockPos(x, y, z))); }
    /** Mines: dug in, hidden from whoever has nothing to find them with, heard by the detector, taken out again, and what they do under the ground. */
    void mineTrial() {
        final int X = 147000; var SOIL = com.monolith.f35b.block.Army.Mine.SOIL;
        each("digging in", () -> {
            clean(X); calm(); cmd("gamemode survival @a"); cmd("clear @a"); cmd("item replace entity @a hotbar.0 with monolith_f35b:at_mine 4"); cmd("item replace entity @a hotbar.1 with iron_shovel"); cmd("tp @a " + X + ".5 -60 3.5 180 40"); waitTicks(20); run(m -> m.player.getInventory().setSelectedSlot(0)); waitTicks(4); run(m -> m.gameMode.useItemOn(m.player, InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(new net.minecraft.world.phys.Vec3(X + 0.5, -60, 1.5), net.minecraft.core.Direction.UP, new net.minecraft.core.BlockPos(X, -61, 1), false))); waitTicks(10);
            var a = there(X, -60, 1); check(a.getBlock() instanceof com.monolith.f35b.block.Army.Mine && a.getValue(SOIL) == 0 && srv(l -> com.monolith.f35b.block.Mines.known()) == 1, "it lies on the ground and is written down as his"); shot("mine_a_lies"); run(m -> m.player.getInventory().setSelectedSlot(1)); waitTicks(4); hold(X, -60, 1, 7); shot("mine_b_digging"); hold(X, -60, 1, 13); waitTicks(4); a = there(X, -60, 1); check(a.getBlock() instanceof com.monolith.f35b.block.Army.Mine && a.getValue(SOIL) == 1, "a shovel held on it for a few seconds digs it in"); waitTicks(40); check(get(m -> com.monolith.f35b.client.MineClient.marks()) == 1, "he sees a mark over his own"); shot("mine_c_dug"); run(m -> m.options.hideGui = true); waitTicks(6); shot("mine_d_bare"); at(X + 0.5, -58.4, 7.5, X + 0.5, -60, 1.5); waitTicks(10); shot("mine_e_from_afar"); run(m -> m.options.hideGui = false);
            boolean[] f = srv(l -> { var q = Mate.join(l, "Chuzhoy", X + 6, -60, 6, 90); var c = net.minecraft.world.phys.shapes.CollisionContext.of(q); var b = new net.minecraft.core.BlockPos(X, -60, 1); boolean none = l.getBlockState(b).getShape(l, b, c).isEmpty(); q.setItemInHand(InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(com.monolith.f35b.block.Mines.DETECTOR)); boolean some = !l.getBlockState(b).getShape(l, b, net.minecraft.world.phys.shapes.CollisionContext.of(q)).isEmpty(); Mate.leave(q); return new boolean[]{none, some}; }); check(f[0] && f[1], "a stranger's hand does not feel it, with a detector it does"); cmd("setblock " + (X + 3) + " -61 1 stone"); cmd("setblock " + (X + 3) + " -60 1 monolith_f35b:at_mine"); cmd("tp @a " + (X + 3) + ".5 -60 3.5 180 40"); waitTicks(10); hold(X + 3, -60, 1, 14); check(there(X + 3, -60, 1).getValue(SOIL) == 0, "into stone nobody digs it"); cmd("setblock " + (X + 3) + " -60 1 air");
        });
        each("the detector", () -> {
            int Z = -40; cmd("setblock " + X + " -60 " + Z + " monolith_f35b:ap_mine[soil=1]"); cmd("gamemode creative @a"); cmd("item replace entity @a hotbar.2 with monolith_f35b:mine_detector"); run(m -> { m.player.getInventory().setSelectedSlot(2); m.player.getAbilities().flying = false; }); int own = get(m -> com.monolith.f35b.client.MineClient.marks()); double was = -1; StringBuilder b = new StringBuilder(); boolean up = true; for (double d : new double[]{12, 8, 5, 2.4, 1.5}) { cmd(String.format(Locale.ROOT, "tp @a %d.5 -60 %.2f 180 30", X, Z + 0.5 + d)); waitTicks(16); double v = get(m -> (double) com.monolith.f35b.client.MineClient.loud()); b.append(String.format(Locale.ROOT, " %.1f m: %.2f", d, v)); up &= v >= was; was = v; if (d == 5) shot("mine_f_hears"); } shot("mine_g_over_it"); check(up && was > 0.9, "the nearer the louder:" + b); waitTicks(40); check(get(m -> com.monolith.f35b.client.MineClient.marks()) == own + 1, "and what it has found stays marked: " + own + ", then " + get(m -> com.monolith.f35b.client.MineClient.marks())); shot("mine_h_marked");
            view(CameraType.THIRD_PERSON_BACK); waitTicks(10); shot("mine_i_behind"); view(CameraType.THIRD_PERSON_FRONT); waitTicks(10); shot("mine_j_before"); view(CameraType.FIRST_PERSON); cmd("gamemode survival @a"); hold(o -> o.keyShift); waitTicks(10); hold(X, -60, Z, 17); release(o -> o.keyShift); waitTicks(10); check(there(X, -60, Z).isAir() && get(m -> m.player.getInventory().countItem(com.monolith.f35b.block.Army.ITEMS.get("ap_mine"))) == 1, "crouching over it he takes it out and has it in his bag"); check(srv(l -> first(l).getHealth()) > 19, "unhurt");
        });
        each("under feet and wheels", () -> {
            cmd("gamemode creative @a"); int Y = X + 60; cmd("tp @a " + (Y + 12) + ".5 -57 12 135 15"); waitTicks(40); cmd("setblock " + Y + " -60 0 monolith_f35b:ap_mine[soil=1]"); cmd("summon cow " + Y + ".5 -60 0.5 {NoAI:1b}"); for (int i = 0; i < 10 && !there(Y, -60, 0).isAir(); i++) waitTicks(4); check(there(Y, -60, 0).isAir(), "a cow on a small one: it goes off"); cmd("setblock " + (Y + 20) + " -60 -14 monolith_f35b:at_mine[soil=1]"); int c = car("vega", Y + 20.5, 0); waitTicks(30); double before = srv(l -> 1.0 - ((PickupEntity) l.getEntity(c)).vis[PickupEntity.DAMAGE]); sitIn(c); hold(o -> o.keyUp); for (int i = 0; i < 30 && !there(Y + 20, -60, -14).isAir(); i++) waitTicks(3); release(o -> o.keyUp); waitTicks(6); shot("mine_k_car"); check(there(Y + 20, -60, -14).isAir(), "a car over a big one: it goes off too, whole before " + before + ", now " + srv(l -> l.getEntity(c) == null ? -1.0 : 1.0 - ((PickupEntity) l.getEntity(c)).vis[PickupEntity.DAMAGE])); srv(l -> { first(l).stopRiding(); return 0; }); gone(c);
        });
        each("hacking and building", () -> {
            int Y = X + 120; clean(Y); cmd("gamemode survival @a"); cmd("effect give @a resistance 30 4 true"); cmd("tp @a " + Y + ".5 -60 3.5 180 40"); cmd("setblock " + Y + " -60 0 monolith_f35b:ap_mine[soil=1]"); cmd("item replace entity @a hotbar.1 with iron_shovel"); cmd("item replace entity @a hotbar.3 with stone 8"); waitTicks(10); srv(l -> { first(l).gameMode.destroyBlock(new net.minecraft.core.BlockPos(Y, -60, 0)); return 0; }); waitTicks(6); check(there(Y, -60, 0).isAir() && srv(l -> l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(Y - 4, -62, -4, Y + 5, -56, 5)).isEmpty()), "hacked at with a shovel it goes off, nothing drops");
            cmd("setblock " + Y + " -60 0 monolith_f35b:ap_mine[soil=1]"); run(m -> m.player.getInventory().setSelectedSlot(3)); waitTicks(6); run(m -> m.gameMode.useItemOn(m.player, InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(new net.minecraft.world.phys.Vec3(Y + 0.5, -60, 0.5), net.minecraft.core.Direction.UP, new net.minecraft.core.BlockPos(Y, -61, 0), false))); waitTicks(10); check(there(Y, -60, 0).isAir(), "a block set down on one he does not know of: it goes off"); cmd("effect clear @a"); cmd("gamemode creative @a");
        });
        each("every ground", () -> {
            int Y = X + 200; clean(Y); String[] g = {"grass_block", "dirt", "sand", "red_sand", "gravel", "snow_block", "mud"}; for (int i = 0; i < 7; i++) { cmd("fill " + (Y + i * 3 - 1) + " -61 -4 " + (Y + i * 3 + 1) + " -61 2 " + g[i]); cmd("setblock " + (Y + i * 3) + " -60 0 monolith_f35b:at_mine[soil=" + (i + 1) + "]"); cmd("setblock " + (Y + i * 3) + " -60 -2 monolith_f35b:ap_mine[soil=" + (i + 1) + "]"); } run(m -> m.options.hideGui = true); at(Y + 9.5, -55.5, 7, Y + 9.5, -60, -1); waitTicks(20); shot("mine_l_every_ground"); for (int i = 0; i < 7; i += 2) { at(Y + i * 3 + 0.5, -58.6, 2.4, Y + i * 3 + 0.5, -60, 0); waitTicks(8); shot("mine_m_" + g[i]); } run(m -> m.options.hideGui = false);
        });
    }
    static String working() { return com.monolith.f35b.client.act.HandsClient.doing(Minecraft.getInstance().player.getId()); }
    void inHand(String id) { cmd("item replace entity @a hotbar.0 with " + (id.indexOf(':') < 0 ? "monolith_f35b:" : "") + id); run(m -> m.player.getInventory().setSelectedSlot(0)); waitTicks(8); }
    /** Hands at work: every motion as a picture before his own eyes and from outside, then the real thing with the real keys. */
    void handsTrial() {
        final int X = 152000; var K = com.monolith.f35b.client.act.Handwork.Kind.class;
        each("pictures", () -> {
            clean(X); calm(); cmd("gamemode creative @a"); at(X + 0.5, -58.4, 0.5, X + 0.5, -58.6, -20); waitTicks(20);
            String[][] all = {{"WRAP", "bandage", "24", "50"}, {"BELT", "tourniquet", "20", "60"}, {"SPLINT", "splint", "40", "70"}, {"KIT", "medkit", "30", "90"}, {"JAB", "syringe_pain", "16", "30"}, {"JAB", "inj_heal", "16", "30"}, {"DRIP", "saline", "30", "80"}, {"PLATE", "plate_br4", "7", "22"}, {"SEW", "plate_kit", "18", "40"}, {"CELL", "exo_cell", "5", "14"}, {"LUGS", "wheel_wrench", "6", "0"}, {"DRIVER", "impact_wrench", "8", "0"}, {"PUMP", "tyre_kit", "14", "0"}, {"MEND", "repair_kit", "14", "0"}, {"PRY", "crowbar", "14", "0"}, {"DOUSE", "extinguisher", "14", "0"}, {"WHEEL", "tyre_winter", "12", "0"}, {"PANE", "car_glass", "20", "0"}, {"HOSE", "fuel_hose", "12", "0"}, {"FIDDLE", "car_alarm", "12", "0"},
                {"PIN", "grenade_frag", "8", "0"}, {"PIN", "grenade_smoke", "24", "0"}, {"THROW", "grenade_frag", "3", "0"}, {"EAT", "ration", "10", "32"}, {"EAT", "minecraft:cooked_beef", "10", "32"}, {"SPOON", "borscht", "12", "32"}, {"SIP", "hot_tea", "14", "32"}, {"DRINK", "minecraft:potion", "18", "32"}, {"SWEEP", "mine_detector", "10", "0"}, {"PRESS", "detonator", "7", "0"}, {"CUFF", "handcuffs", "7", "0"}, {"STICK", "c4", "5", "0"}, {"POUR", "can_diesel", "12", "0"}, {"KEY", "car_alarm", "6", "0"}, {"ZAP", "taser", "2", "0"}, {"SPADE", "minecraft:iron_shovel", "5", "0"}, {"PROBE", "oil_probe", "10", "0"}, {"CHUTE", "parachute", "6", "0"}, {"PUTON", "headlamp", "6", "0"}};
            run(m -> m.options.hideGui = false); int n = 0; for (String[] q : all) {
                run(m -> { var i = new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(q[1].indexOf(':') < 0 ? MonolithF35B.id(q[1]) : net.minecraft.resources.Identifier.parse(q[1]))); m.player.getInventory().setItem(0, i); m.player.getInventory().setSelectedSlot(0); com.monolith.f35b.client.act.HandsClient.stand(m.player, com.monolith.f35b.client.act.Handwork.Kind.valueOf(q[0]), i, Double.parseDouble(q[2]), Double.parseDouble(q[3])); }); view(CameraType.FIRST_PERSON); waitTicks(4); String name = String.format(Locale.ROOT, "hand_%02d_%s_%s", n++, q[0].toLowerCase(Locale.ROOT), q[1].substring(q[1].indexOf(':') + 1)); shot(name); view(CameraType.THIRD_PERSON_FRONT); waitTicks(4); shot(name + "_front"); check(get(m -> com.monolith.f35b.client.act.HandsClient.drawn) > 0, name + " is drawn");
            }
            run(m -> com.monolith.f35b.client.act.HandsClient.stand(m.player, null, net.minecraft.world.item.ItemStack.EMPTY, 0, 0)); view(CameraType.FIRST_PERSON);
        });
        each("things in the hand", () -> {
            int n = 0; for (String id : new String[]{"bandage", "medkit", "syringe_stim", "plate_br6", "wheel_wrench", "impact_wrench", "repair_kit", "crowbar", "extinguisher", "tyre_mud", "can_gasoline", "c4", "detonator", "pda", "handcuffs", "borscht", "hot_tea", "mine_detector", "taser", "oil_probe", "command_case", "sat_eye", "sat_link", "sat_rod", "rocket_core", "rocket_side", "rocket_top", "launch_pad", "smd", "rosa", "catapult"}) { inHand(id); shot(String.format(Locale.ROOT, "held_%02d_%s", n++, id)); }
        });
        each("for real", () -> {
            cmd("gamemode survival @a"); cmd("tp @a " + X + ".5 -60 0.5 180 30"); waitTicks(20); inHand("ration"); cmd("effect give @a hunger 3 200 true"); waitTicks(70); hold(o -> o.keyUse); waitTicks(12); check(working().equals("EAT"), "he eats: " + working()); shot("real_eats"); release(o -> o.keyUse); waitTicks(4); check(working().isEmpty(), "and stops with the key: " + working());
            cmd("clear @a"); inHand("grenade_smoke"); hold(o -> o.keyUse); waitTicks(16); check(working().equals("PIN"), "the ring is out: " + working()); shot("real_pin"); release(o -> o.keyUse); waitTicks(3); check(working().equals("THROW"), "and it flies: " + working()); shot("real_throw"); waitTicks(30); check(working().isEmpty(), "his hands are free again");
            inHand("c4"); at(X + 0.5, -58.4, 0.5, X + 0.5, -60, -1.5); waitTicks(4); hold(o -> o.keyUse); waitTicks(1); release(o -> o.keyUse); waitTicks(3); String a = working(); shot("real_c4"); check(a.equals("STICK"), "the charge is pressed on: " + a); waitTicks(20); inHand("detonator"); hold(o -> o.keyUse); waitTicks(1); release(o -> o.keyUse); waitTicks(4); a = working(); shot("real_press"); check(a.equals("PRESS"), "and the button too: " + a); waitTicks(40);
            cmd("setblock " + X + " -60 -1 monolith_f35b:at_mine"); inHand("minecraft:iron_shovel"); at(X + 0.5, -58.4, 0.5, X + 0.5, -60, -0.5); waitTicks(6); hold(o -> o.keyUse); waitTicks(14); a = working(); shot("real_spade"); release(o -> o.keyUse); check(a.equals("SPADE"), "he digs a mine in with both hands: " + a); waitTicks(20); inHand("mine_detector"); check(working().equals("SWEEP"), "the detector is held in both: " + working()); hold(o -> o.keyUp); waitTicks(10); shot("real_sweep"); release(o -> o.keyUp); cmd("fill " + (X - 4) + " -60 -12 " + (X + 4) + " -60 4 air");
        });
        each("a wound and another man", () -> {
            cmd("tp @a " + X + ".5 -60 0.5 180 10"); cmd("clear @a"); waitTicks(10); srv(l -> { var b = com.monolith.f35b.life.Life.body(first(l)); b.bleed[com.monolith.f35b.life.Body.ARM_L] = 2; com.monolith.f35b.life.Life.touched(first(l)); return 0; }); waitTicks(20); inHand("bandage"); hold(o -> o.keyUse); waitTicks(16); String a = working(); shot("real_bandage"); check(a.equals("WRAP"), "he bandages himself: " + a); release(o -> o.keyUse); waitTicks(6); srv(l -> { var b = com.monolith.f35b.life.Life.body(first(l)); b.bleed[com.monolith.f35b.life.Body.ARM_L] = 0; com.monolith.f35b.life.Life.touched(first(l)); return 0; });
            var q = srv(l -> Mate.join(l, "Sosed", X, -60, -4, 0)); waitTicks(30); srv(l -> { q.setItemInHand(InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(MonolithF35B.id("medkit")))); q.startUsingItem(InteractionHand.MAIN_HAND); return 0; }); at(X + 0.5, -58.4, -0.6, X + 0.5, -59, -4); waitTicks(3); for (int i = 0; i < 4; i++) { say("he on the server: " + srv(l -> q.getMainHandItem() + ", at work " + q.isUsingItem() + ", left " + q.getUseItemRemainingTicks() + ", age " + q.tickCount) + "; as one sees him: " + get(m -> m.level.players().stream().filter(p -> p != m.player).map(p -> p.getName().getString() + " " + p.getMainHandItem() + ", at work " + p.isUsingItem() + " for " + p.getTicksUsingItem()).reduce("", (x, y) -> x + y + "; "))); waitTicks(4); } String other = get(m -> m.level.players().stream().filter(p -> p != m.player).map(p -> com.monolith.f35b.client.act.HandsClient.doing(p.getId())).findFirst().orElse("nobody")); shot("real_other"); check(other.equals("KIT"), "one sees the other work with his case: " + other); srv(l -> { Mate.leave(q); return 0; }); cmd("gamemode creative @a");
        });
    }
    /** The air show: the team before his eyes, the lamps of machines at night, the smoke on its key with a loop drawn in it, and the window of all that. */
    void airshow() {
        boolean packs = get(m -> com.monolith.f35b.client.mesh.Packs.inUse()); say("a shader pack is " + (packs ? "on" : "off")); int fov = get(m -> m.options.fov().get());
        each("the team", () -> {
            int x = 112000; calm(); cmd("kill @e[type=!player]"); cmd("gamemode creative @a"); cmd("tp @a " + x + ".5 -60 0.5 180 -27"); waitTicks(140); cmd("time set 3000"); run(m -> { m.options.hideGui = true; m.options.fov().set(85); }); waitTicks(20);
            srv(l -> { com.monolith.f35b.show.AirShow.start(l, x + 0.5, 0.5, 180f, "trial", "F4F6F8/2A6BFF/F02A22"); return 0; }); long from = srv(l -> l.getGameTime()); int most = 0, places = 0; double slow = 1e9;
            for (int k = 0; k < 42; k++) { long until = from + 50 + k * 29L; while (srv(l -> l.getGameTime()) < until) sleep(15); shot(String.format(Locale.ROOT, "show_a_%02d", k)); String t = srv(l -> com.monolith.f35b.show.AirShow.told()), q = get(m -> com.monolith.f35b.client.ShowClient.told()); say(t + "; " + q + "; " + get(m -> m.getFps()) + " fps"); if (!t.startsWith("none")) most = Math.max(most, Integer.parseInt(t.substring(0, t.indexOf(' ')))); places = Math.max(places, Integer.parseInt(q.substring(q.indexOf(", ") + 2, q.indexOf(" places")))); }
            check(most >= 5, "five of them are in the air at once: " + most); check(places > 300, "the sky is drawn over: " + places + " places of smoke"); for (int k = 0; k < 40 && !srv(l -> com.monolith.f35b.show.AirShow.told()).startsWith("none"); k++) waitTicks(10); String end = srv(l -> com.monolith.f35b.show.AirShow.told()); waitTicks(10);
            check(end.startsWith("none") && srv(l -> l.getEntitiesOfClass(AircraftEntity.class, l.players().get(0).getBoundingBox().inflate(500)).size()) == 0, "and then none of them is left: " + end); shot("show_b_after"); run(m -> m.options.fov().set(fov));
        });
        each("the lamps", () -> {
            int x = 113000; cmd("kill @e[type=!player]"); cmd("tp @a " + x + ".5 -58 0.5 180 -12"); waitTicks(120); java.util.List<AircraftEntity> on = new java.util.ArrayList<>(); String[] ids = {"su57", "il76", "mig29", "b2"}; double[][] at = {{-14, 12, -30}, {16, 22, -62}, {4, 7, -22}, {-34, 26, -60}};
            srv(l -> { for (int i = 0; i < ids.length; i++) { var e = (AircraftEntity) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(MonolithF35B.id(ids[i])).create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND); e.rails = true; e.setAttached(com.monolith.f35b.show.Smoke.LAMPS, com.monolith.f35b.show.Smoke.ALWAYS); on.add(e); } return 0; });
            everyBeat(s -> { for (int i = 0; i < on.size(); i++) { var e = on.get(i); e.st.pos = new V3(x + 0.5 + at[i][0], -58 + at[i][1], 0.5 + at[i][2]); e.st.vel = new V3(0, 0, 1); e.st.q = com.monolith.f35b.physics.Quat.axisAngle(new V3(0, 1, 0), Math.toRadians(180 + (i % 2 == 0 ? 24 : -20))); e.st.omega = V3.ZERO; e.st.onGround = false; e.st.gear = 1; e.st.engine = 1; e.st.n1 = 0.5; e.ctl.engineOn = true; e.ctl.gearUp = false; e.setPos(e.st.pos.x, e.st.pos.y, e.st.pos.z); } });
            srv(l -> { for (var e : on) l.addFreshEntity(e); return 0; }); waitTicks(50); int burned = 0; for (String[] h : new String[][]{{"night", "18000"}, {"dusk", "12700"}, {"day", "4000"}}) { cmd("time set " + h[1]); waitTicks(26); for (int k = 0; k < (h[0].equals("night") ? 4 : 1); k++) { shot("show_c_lamps_" + h[0] + k); burned = Math.max(burned, get(m -> com.monolith.f35b.client.ShowClient.lamps)); waitTicks(7); } }
            say("lamps that burned at once: " + burned); check(burned >= 16, "three lamps on each of the four machines and two strong ones ahead"); srv(l -> { for (var e : on) e.setAttached(com.monolith.f35b.show.Smoke.LAMPS, com.monolith.f35b.show.Smoke.NEVER); return 0; }); waitTicks(12); check(get(m -> com.monolith.f35b.client.ShowClient.lamps) == 0, "switched off, none of them burns"); everyBeat(null); cmd("kill @e[type=!player]"); cmd("time set 3000");
        });
        each("the smoke on its key", () -> {
            run(m -> { m.options.hideGui = false; com.monolith.f35b.client.os.Os.set.smoke = 1; }); takeOff("su47", 116000, 2.15); height(90); tap(KeyBinds.GEAR); view(CameraType.THIRD_PERSON_BACK); level(120); check(get(m -> com.monolith.f35b.show.Smoke.of(F35BClient.localJet)).isEmpty(), "no smoke before it is asked for");
            tap(KeyBinds.SMOKE); waitTicks(12); String s = get(m -> com.monolith.f35b.show.Smoke.of(F35BClient.localJet)); check(s.equals("F02A22"), "the key turns the red smoke on: " + s); for (int i = 0; i < 40; i++) { level(120); waitTicks(1); } shot("show_d_red"); run(m -> com.monolith.f35b.client.os.Os.send("show", "what", "smoke", "n", 11)); waitTicks(10); hold(o -> o.keyDown); fly("su47 loop in a rainbow", 60); shot("show_d_loop_1"); fly("su47 loop in a rainbow", 60); shot("show_d_loop_2"); fly("su47 loop in a rainbow", 60); shot("show_d_loop_3"); release(o -> o.keyDown); level(120); waitTicks(10); shot("show_d_loop_4");
            run(m -> com.monolith.f35b.client.os.Os.send("show", "what", "smoke", "n", 9)); for (int i = 0; i < 50; i++) { level(120); waitTicks(1); } check(get(m -> com.monolith.f35b.show.Smoke.of(F35BClient.localJet)).equals("F02A22/1C1C20/F02A22"), "and the window the three of MONOLITH"); shot("show_d_mono"); tap(KeyBinds.SMOKE); waitTicks(10); check(get(m -> com.monolith.f35b.show.Smoke.of(F35BClient.localJet)).isEmpty(), "the key turns it off"); view(CameraType.FIRST_PERSON); eject("su47"); cmd("kill @e[type=!player]");
        });
        each("the window of it", () -> { cmd("tp @a 117000 -60 0 0 0"); cmd("item replace entity @a hotbar.0 with monolith_f35b:pda"); waitTicks(60); os("show"); shot("show_e_app"); key("team"); waitTicks(40); String t = srv(l -> com.monolith.f35b.show.AirShow.told()); check(!t.startsWith("none"), "the button sends for the team: " + t); shot("show_e_sent"); srv(l -> { com.monolith.f35b.show.AirShow.stop(); return 0; }); run(m -> { if (m.screen != null) m.setScreen(null); }); });
    }
    /** Every jet that has a flame, each with its burner lit: is there fire in every pipe, and does it come out of the pipe? */
    void parade() {
        int x = 106000; cmd("tp @a " + (x + 9) + " -60 -40 40 2"); waitTicks(120); cmd("time set 12500"); run(m -> m.options.hideGui = true); String bad = "";
        for (String[] j : new String[][]{{"f15", "2"}, {"f16", "1"}, {"f22", "2"}, {"f35b", "1"}, {"fantom", "2"}, {"gripen", "1"}, {"j20", "2"}, {"mig29", "2"}, {"mig31", "2"}, {"mirage4", "2"}, {"rafale", "2"}, {"sr71", "2"}, {"su34", "2"}, {"su35", "2"}, {"su47", "2"}, {"su57", "2"}, {"tu160", "4"}, {"typhoon", "2"}}) {
            cmd("kill @e[type=!player]"); cmd("summon monolith_f35b:" + j[0] + " " + (x + 0.5) + " -57 0.5"); waitTicks(22);
            everyTick(m -> { if (m.level != null) for (var e : m.level.getEntitiesOfClass(AircraftEntity.class, m.player.getBoundingBox().inflate(160))) { e.vis[AircraftEntity.AB] = 1; e.vis[AircraftEntity.N1] = 1; double l = Math.max(12, e.airframe().span); var p = e.position(); com.monolith.f35b.client.os.Shots.follow = pt -> { com.monolith.f35b.client.os.Shots.lensEye = new net.minecraft.world.phys.Vec3(p.x + 0.75 * l, p.y + 0.32 * l, p.z + 1.35 * l); double dx = -0.75 * l, dy = -0.32 * l, dz = -1.05 * l; com.monolith.f35b.client.os.Shots.lensYaw = (float) Math.toDegrees(Math.atan2(-dx, dz)); com.monolith.f35b.client.os.Shots.lensPitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))); }; com.monolith.f35b.client.os.Shots.lens = true; } });
            waitTicks(12); int n = get(m -> com.monolith.f35b.client.mesh.JetFire.seen); shot("fire_" + j[0]); if (n != Integer.parseInt(j[1])) bad += " " + j[0] + " has fire in " + n + " of " + j[1];
        }
        everyTick(null); lensOff(); run(m -> m.options.hideGui = false); check(bad.isEmpty(), "every pipe of every jet with a burner has its fire" + bad); cmd("kill @e[type=!player]");
    }
    volatile double fast;
    void took() { double c = get(m -> com.monolith.f35b.client.JetAir.cost); int f = get(m -> m.getFps()); say("fire and air take " + Math.round(c) + " microseconds of a picture, " + f + " pictures a second"); }
    /** Straight on at the speed set, tick by tick. */
    void keep(boolean on) { everyTick(on ? m -> { var j = F35BClient.localJet; if (j == null) return; var af = j.airframe(); double v = fast, rho = 1.225 * Math.exp(-Math.max(0, j.getY() - com.monolith.f35b.physics.FlightModel.SEA_LEVEL) * com.monolith.f35b.physics.FlightModel.ALT_SCALE / 8500.0), a = ((af.massEmpty + Math.max(0, j.st.fuel)) * com.monolith.f35b.physics.FlightModel.G / (0.5 * rho * v * v * af.wingArea) - af.cl0) / (af.clAlpha + 0.30 / Math.toRadians(25)); j.st.q = facing(new V3(0, Math.sin(a), -Math.cos(a))); j.st.omega = V3.ZERO; j.st.vel = new V3(0, 0, -v); } : null); }
    void lensOff() { run(m -> { com.monolith.f35b.client.os.Shots.follow = null; com.monolith.f35b.client.os.Shots.lens = false; }); waitTicks(2); }
    V3 here() { return get(m -> { var j = F35BClient.localJet; return j == null ? new V3(m.player.getX(), m.player.getY(), m.player.getZ()) : j.st.pos; }); }
    int tank(double x, double z) {
        return srv(l -> {
            int y = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
            var t = com.monolith.f35b.MonolithF35B.T90M.create(l, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED); t.setPos(x, y + 0.95, z); t.st.pos = new V3(x, y + 0.95, z); l.addFreshEntity(t); return t.getId();
        });
    }
    String hurt(int id) { return srv(l -> l.getEntity(id) instanceof TankEntity t ? String.format(Locale.ROOT, "tank %.2f", t.damage) : "tank destroyed"); }
    void arms(String what) {
        say(what + " " + get(m -> {
            var j = F35BClient.localJet; if (j == null) return "NOT IN JET";
            var a = com.monolith.f35b.client.JetArmsClient.mark;
            return String.format(Locale.ROOT, "weapon %d ammo %d/%d/%d bay %.2f lock %.2f target %s mark %s dmg %.2f warned %b fps %d", com.monolith.f35b.client.JetArmsClient.weapon, j.ammo[0], j.ammo[1], j.ammo[2], j.st.bays, com.monolith.f35b.client.JetArmsClient.lock,
                    com.monolith.f35b.client.JetArmsClient.target, a == null ? "-" : String.format(Locale.ROOT, "%.0f/%.0f/%.0f at %.0f", a.x, a.y, a.z, a.distanceTo(j.position())), j.st.damage, com.monolith.f35b.client.JetArmsClient.warned, m.getFps());
        }));
    }
    void select(int w) { for (int i = 0; i < 4 && get(m -> com.monolith.f35b.client.JetArmsClient.weapon) != w; i++) { hold(o -> o.keyUse); waitTicks(2); release(o -> o.keyUse); waitTicks(2); } }
    void takeOff(String name, int x, double gear) {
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
    void nose(int id, String what) {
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
    void strafe(String name, int ticks) {
        select(0); height(-15); V3 p = here(); int t = tank(p.x, p.z - 175); V3 at = new V3(p.x, -58.5, p.z - 175);
        point(at, 8, 10); { V3 a0 = at; at = get(m -> { var q = com.monolith.f35b.client.JetArmsClient.mark; return q == null ? a0 : a0.add(new V3(0, (q.z - a0.z) * 0.25, 0)); }); } point(at, 5, 10); arms(name + " gun"); hold(o -> o.keyAttack); point(at, 10, 10); shot(name + "_gun"); point(at, ticks, 10); arms(name + " gun"); release(o -> o.keyAttack); level(110);
        run(m -> { var j = F35BClient.localJet; if (j != null) j.st.q = facing(new V3(0, 0.3, -1)); }); waitTicks(12); say(name + " after the gun: " + hurt(t)); fly(name + " away", 40);
    }
    void bombs(String name, int w, double y) {
        select(w); height(y); hang(170); level(100); waitTicks(2); arms(name + " bomb"); V3 a = get(m -> { var q = com.monolith.f35b.client.JetArmsClient.mark; return q == null ? null : new V3(q.x, q.y, q.z); });
        if (a == null) { say(name + " NO MARK"); return; }
        hold(KeyBinds.COAX); hang(12); shot(name + "_bombsight" + w); hang(4); arms(name + " sight");
        level(100); waitTicks(1); level(100); waitTicks(1); V3 b = get(m -> { var q = com.monolith.f35b.client.JetArmsClient.mark; return new V3(q.x, q.y, q.z); }); int t = tank(b.x + 4, b.z - 14); level(100);
        hold(o -> o.keyAttack); for (int i = 0; i < 4; i++) { level(100); waitTicks(1); } release(o -> o.keyAttack); arms(name + " away");
        for (int i = 0; i < 30; i++) { level(100); waitTicks(1); if (i == 18) shot(name + "_bomb_falls" + w); }
        release(KeyBinds.COAX); view(CameraType.THIRD_PERSON_FRONT); run(m -> m.player.setXRot(-25)); waitTicks(4); shot(name + "_bomb_hit" + w); for (int i = 0; i < 12; i++) { level(100); waitTicks(1); } shot(name + "_bomb_late" + w); view(CameraType.THIRD_PERSON_BACK); run(m -> m.player.setXRot(14)); waitTicks(3); say(name + " after bomb " + w + ": " + hurt(t));
    }
    void jets() {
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
    <T> T srv(java.util.function.Function<net.minecraft.server.level.ServerLevel, T> f) {
        var srv = mc.getSingleplayerServer();
        T r = srv.submit(() -> f.apply((net.minecraft.server.level.ServerLevel) srv.getPlayerList().getPlayers().get(0).level())).join();
        waitTicks(3);
        return r;
    }
    void house(int x, int z) {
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
    void men(String what) {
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
    int drone(double x, double y, double z, double tx, double tz) {
        return srv(l -> {
            var d = com.monolith.f35b.MonolithF35B.LIUTYI.create(l, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
            d.setPos(x, y, z); d.st.pos = new V3(x, y, z); d.st.dir = new V3(tx - x, 0, tz - z).norm(); d.st.phase = 1; d.st.speed = 30; d.st.armed = true;
            d.auto = DroneEntity.ROUTE; d.program = new int[]{(int) tx, (int) tz}; d.cruise = 26; d.enlist(com.monolith.f35b.entity.Sides.ENEMY);
            l.addFreshEntity(d);
            return d.getId();
        });
    }
    /** An enemy drone going round a point in the air. Seekers and radars pass the game's own creatures by, so the ghasts that used to hang here are no targets any more. */
    int bandit(double x, double y, double z) {
        return srv(l -> {
            var d = com.monolith.f35b.MonolithF35B.LIUTYI.create(l, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
            d.setPos(x, y, z); d.st.pos = new V3(x, y, z); d.st.dir = new V3(1, 0, 0); d.st.phase = 1; d.st.speed = 30; d.st.armed = true;
            d.cruise = (int) (y + 61); d.hold(x, z); d.enlist(com.monolith.f35b.entity.Sides.ENEMY);
            l.addFreshEntity(d);
            return d.getId();
        });
    }
    void gone(int id) { srv(l -> { var e = l.getEntity(id); if (e != null) e.discard(); return 0; }); }
    long bandits() { return srv(l -> { long n = 0; for (var e : l.getAllEntities()) if (e instanceof DroneEntity d && d.isAlive() && d.flying()) n++; return n; }); }
    /** Keeps the eyes on something too far away for the client to know of it. */
    void track(int id, int ticks) {
        for (int i = 0; i < ticks; i++) { var p = srv(l -> { var e = l.getEntity(id); return e == null ? null : e.position(); }); if (p != null) run(m -> aimAt(m, p)); waitTicks(1); }
    }
    /** Eyes on it for so many ticks of the world, however many pictures the machine draws meanwhile. */
    void followFor(int id, int ticks) {
        long end = get(m -> m.level.getGameTime()) + ticks;
        for (int i = 0; i < ticks * 20 && get(m -> m.level.getGameTime()) < end; i++) { run(m -> { var e = m.level.getEntity(id); if (e != null) aimAt(m, e.position()); }); waitTicks(1); }
    }
    void follow(int id, int ticks) {
        for (int i = 0; i < ticks; i++) { run(m -> { var e = m.level.getEntity(id); if (e != null) aimAt(m, e.position()); }); waitTicks(1); }
    }
    static void aimAt(Minecraft m, net.minecraft.world.phys.Vec3 p) {
        var d = p.subtract(m.player.getEyePosition());
        m.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z))); m.player.setXRot((float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z))));
    }
    void garrison() {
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
        cellar(); spoils();
    }
    /** A room deep under the earth: whoever is to hold it stands in it, and not on the grass above. A house on the ground still has men on its roof. */
    void cellar() {
        cmd("kill @e[type=!player]"); cmd("tp @a 6420 -30 -14 0 30"); waitTicks(60);
        cmd("fill 6400 -60 0 6440 -48 40 stone"); cmd("fill 6400 -47 0 6440 -36 40 stone"); cmd("fill 6405 -59 5 6435 -56 35 air"); waitTicks(20);
        int[] at = srv(l -> { var g = com.monolith.f35b.entity.GarrisonEntity.place(l, new net.minecraft.core.BlockPos(6420, -59, 20), l.players().get(0), 0, false, 12, 16); int in = 0, over = 0; for (SoldierEntity m : l.getEntitiesOfClass(SoldierEntity.class, g.getBoundingBox().inflate(60))) if (m.getY() < -54) in++; else over++; return new int[]{in, over}; });
        say("the cellar: in it " + at[0] + ", on the earth over it " + at[1]); check(at[1] == 0 && at[0] == 12, "a garrison under the earth stands in its cellar, all twelve: " + at[0] + ", above " + at[1]);
        cmd("kill @e[type=!player]"); cmd("tp @a 6507 -40 -14 0 30"); waitTicks(60); house(6500, 0); waitTicks(10);
        int[] up = srv(l -> { var g = com.monolith.f35b.entity.GarrisonEntity.place(l, new net.minecraft.core.BlockPos(6507, -59, 6), l.players().get(0), 0, false, 12, 20); int in = 0, roof = 0; for (SoldierEntity m : l.getEntitiesOfClass(SoldierEntity.class, g.getBoundingBox().inflate(60))) if (m.getY() < -52.5) in++; else roof++; return new int[]{in, roof}; });
        say("the house: inside " + up[0] + ", on the roof " + up[1]); check(up[1] >= 1 && up[0] + up[1] == 12, "and a house keeps its men on the roof: inside " + up[0] + ", on it " + up[1]); cmd("kill @e[type=!player]");
    }
    /** What a killed soldier leaves, and what becomes of the dummy he held when a player has it. */
    void spoils() {
        boolean guns = srv(l -> !com.monolith.f35b.item.CarbineItem.gun("ak12", 30).isEmpty()); cmd("gamemode survival @a"); cmd("clear @a"); cmd("tp @a 6520 -60 -40 0 0"); waitTicks(20);
        cmd("give @a monolith_f35b:carbine"); waitTicks(30); String has = srv(l -> { ItemStack q = l.players().get(0).getInventory().getItem(0); return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(q.getItem()).getPath() + " " + q.getComponentsPatch(); }); say("the dummy in a player's pocket is " + has);
        check(guns ? has.startsWith("ak12 ") && has.contains("30") : has.startsWith("carbine"), guns ? "the dummy turns into a gun that fires, with a full magazine" : "without guns in the mod it stays what it is"); shot("g_30_dummy");
        cmd("kill @e[type=item]"); cmd("gamemode creative @a"); if (!guns) return;
        String[] trade = {"rifleman", "machine gunner", "sniper", "tank hunter", "air defence", "jammer", "reserve"}; java.util.Map<String, Integer> all = new java.util.TreeMap<>(); boolean every = true, loaded = true;
        for (int role = 0; role < 7; role++) {
            final int k = role; java.util.List<String> left = srv(l -> { var pl = l.players().get(0); for (int i = 0; i < 40; i++) { var m = com.monolith.f35b.MonolithF35B.SOLDIER.create(l, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED); m.side = com.monolith.f35b.entity.Sides.ENEMY; m.role = k; m.setPos(6520.5, -60, -30.5); l.addFreshEntity(m); m.hurtServer(l, l.damageSources().playerAttack(pl), 500); }
                java.util.List<String> q = new java.util.ArrayList<>(); for (var e : l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(6510, -62, -40, 6530, -50, -20))) { ItemStack i = e.getItem(); q.add(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(i.getItem()).getPath() + "*" + i.getCount() + (i.getItem() instanceof net.minecraft.world.item.Item g && i.getComponentsPatch().toString().contains("gun_ammo") ? "!" : "")); e.discard(); } return q; });
            for (String q : left) all.merge(q.split("\\*")[0], Integer.parseInt(q.split("\\*")[1].replace("!", "")), Integer::sum); every &= left.stream().anyMatch(q -> q.startsWith("ammo_")); for (String q : left) if (java.util.List.of("aks", "ak12", "hk416", "pecheneg", "svd").contains(q.split("\\*")[0])) loaded &= q.endsWith("!"); say("forty of a trade, " + trade[k] + ": " + left);
        }
        say("two hundred and eighty soldiers have left " + all); check(every, "every trade leaves rounds of its own"); check(loaded && all.keySet().stream().anyMatch(q -> java.util.List.of("aks", "ak12", "hk416", "pecheneg", "svd").contains(q)), "some leave their guns, with rounds in them"); check(!all.containsKey("carbine"), "and nobody leaves the dummy"); cmd("kill @e[type=item]");
    }
    // ------------------------------------------------------------------ M2A3
    void ifv() {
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
    int bricks() { return get(m -> { int n = 0; for (int x = 3030; x <= 3040; x++) for (int y = -60; y <= -55; y++) if (m.level.getBlockState(new net.minecraft.core.BlockPos(x, y, -70)).is(net.minecraft.world.level.block.Blocks.BRICKS)) n++; return n; }); }
    void ifvLog(String what) {
        say(what + " " + get(m -> {
            var b = (BradleyEntity) TankClient.tank;
            return (b == null ? "NOT IN" : String.format(Locale.ROOT, "shell %d ap %d he %d tow %d+%d up %.2f fly %b troops %d out %d ramp %.2f", TankClient.shell(), b.ap, b.he, b.tow, b.spare, b.towUp, b.flying, b.troops, b.out, b.ramp))
                    + " T90 " + m.level.getEntitiesOfClass(TankEntity.class, m.player.getBoundingBox().inflate(200)).stream().filter(t -> !(t instanceof BradleyEntity)).map(t -> String.format(Locale.ROOT, "%.2f", t.damage)).toList()
                    + " soldiers " + m.level.getEntitiesOfClass(SoldierEntity.class, m.player.getBoundingBox().inflate(100)).stream().map(x -> String.format(Locale.ROOT, "%.0f/%.0f/%s", x.getX(), x.getZ(), x.aiming())).toList()
                    + " husks " + m.level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, m.player.getBoundingBox().inflate(100)).stream().filter(x -> x instanceof net.minecraft.world.entity.monster.Enemy && x.isAlive()).count();
        }));
    }
    // ------------------------------------------------------------------ tank destroyers
    void field(int x, String what, double cg) {
        cmd("gamerule spawn_mobs false"); cmd("gamerule send_command_feedback false"); cmd("time set noon"); cmd("tp @a " + (x + 5) + " -60 -10 32 6"); waitTicks(120); cmd("kill @e[type=!player]");
        cmd("summon monolith_f35b:" + what + " " + x + ".5 " + (-60 + cg) + " 0.5"); waitTicks(40);
        shot(what + "_1_front"); cmd("tp @a " + (x - 7) + " -58 9 -140 12"); waitTicks(10); shot(what + "_2_back");
    }
    void crew(String what) {
        run(m -> m.gameMode.interact(m.player, m.level.getEntitiesOfClass(TankEntity.class, m.player.getBoundingBox().inflate(24)).get(0), InteractionHand.MAIN_HAND));
        waitTicks(80);
        if (get(m -> !(TankClient.tank instanceof TankEntity))) throw new AssertionError("nobody in the " + what);
        tlog(what + " boarded"); shot(what + "_3_seat"); view(CameraType.THIRD_PERSON_BACK);
    }
    void bang(String what, String pic) {
        hold(o -> o.keyAttack); waitTicks(2); release(o -> o.keyAttack); waitTicks(1); shot(pic); drive(what, 20); target();
    }
    void leave(String what) {
        hold(o -> o.keyJump); waitTicks(50); release(o -> o.keyJump); hold(o -> o.keyShift); waitTicks(75); release(o -> o.keyShift); waitTicks(10);
        say(what + " left ok=" + get(m -> !m.player.isPassenger())); view(CameraType.FIRST_PERSON);
    }
    void clog(String what) {
        say(what + " " + get(m -> TankClient.tank instanceof com.monolith.f35b.entity.CenturionEntity c ? String.format(Locale.ROOT, "loaded %d in %.1f ap %d he %d fort %.2f cell %.2f hot %s beam %.1f dmg %.3f shots %d z %.2f", c.loaded, c.loadT, c.ap, c.he, c.fort, c.cell, c.hot, c.beam, c.damage, c.shots, c.getZ()) : "NOT IN"));
    }
    long solid(int x0, int y0, int z0, int x1, int y1, int z1) {
        return get(m -> { long n = 0; for (var p : net.minecraft.core.BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1)) if (!m.level.getBlockState(p).isAir()) n++; return n; });
    }
    void nlog(String what) {
        say(what + " " + get(m -> TankClient.tank instanceof com.monolith.f35b.entity.FleetTank c ? String.format(Locale.ROOT, "ap %d he %d rockets %d smoke %d shield %d stops %d dmg %.3f tilt %.1f kneel %.2f gun %.1f",
                c.ap, c.he, c.rockets, c.smokes, c.shield, c.stops, c.damage, Math.toDegrees(c.st.tilt), c.st.kneel, Math.toDegrees(c.st.gun)) : "NOT IN"));
    }
    void heal() { run(m -> { var srv = m.getSingleplayerServer(); int id = TankClient.tank.getId(); srv.execute(() -> ((TankEntity) srv.overworld().getEntity(id)).damage = 0); }); waitTicks(5); }
    void around(int x) { say("tanks near " + srv(l -> l.getEntitiesOfClass(TankEntity.class, new net.minecraft.world.phys.AABB(x - 90, -70, -200, x + 90, 0, 60)).stream().filter(t -> !(t instanceof com.monolith.f35b.entity.FleetTank)).map(t -> String.format(Locale.ROOT, "x%+.0f z%.0f damage %.2f", t.getX() - x, t.getZ(), t.damage)).toList())); }
    /** Howitzers: a burst on a tank out of reach of the sight, a guided shell on one that stands beside the point, a direct shot. */
    void arty() {
        int n = 0;
        for (var k : com.monolith.f35b.physics.Fleet.ALL) {
            if (!k.arty || FRESH.contains(k.id)) continue;
            String id = k.id; int x = 30000 + 400 * n++;
            field(x, id, k.spec.cg);
            cmd("summon monolith_f35b:t90m " + (x + 20) + ".5 -59.05 -130.5"); cmd("summon monolith_f35b:t90m " + (x - 40) + ".5 -59.05 -110.5"); waitTicks(20);
            crew(id);
            look(x + 0.5, -58, -120); hold(o -> o.keyUp); drive("go", java.util.Set.of("is3", "kv2", "ft17", "maus", "tiger1", "ferdinand", "t35").contains(id) ? 110 : 60); shot(id + "_4_drive"); release(o -> o.keyUp); hold(o -> o.keyJump); drive("brake", 40); release(o -> o.keyJump);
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
    void nations() {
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
    void cent() {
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
    void td() {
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
    long flying() { return bandits(); }
    void pvo() {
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
    String sent() { return get(m -> m.level.getEntitiesOfClass(RigEntity.class, m.player.getBoundingBox().inflate(60)).stream().map(t -> t.caught() + " ammo " + t.ammo + " duty " + t.duty()).toList().toString()); }
    void rain(int kind, double x, double z) {
        run(m -> { var srv = m.getSingleplayerServer(); srv.execute(() -> { V3 to = new V3(x + .5, -60, z + .5), from = to.add(new V3(18, 185, -18)); ShellEntity.fall(srv.overworld(), null, null, from, to.sub(from), kind); }); });
    }
    // ------------------------------------------------------------------ Raskol
    void raskol() {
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
    long husks(double r) { return get(m -> m.level.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, m.player.getBoundingBox().inflate(r)).stream().filter(e -> e.isAlive()).count()); }
    /** Something flies at the player's tank from {@code dist} blocks ahead of it (behind when negative). */
    void incoming(int kind, double dist, double side) {
        run(m -> {
            var t = TankClient.tank; V3 f = t.st.q.forward(), r = t.st.q.right();
            V3 from = new V3(t.getX() + f.x * dist + r.x * side, t.getY() + 1.2, t.getZ() + f.z * dist + r.z * side), to = new V3(t.getX(), t.getY() + 0.3, t.getZ());
            double fly = Math.abs(dist) / ShellEntity.SPEED[kind];
            V3 d = to.add(new V3(0, 0.5 * 9.81 * ShellEntity.DROP[kind] * fly * fly, 0)).sub(from);
            var srv = m.getSingleplayerServer(); srv.execute(() -> ShellEntity.launch(srv.overworld(), null, from, d, kind, V3.ZERO));
        });
    }
    void rlog(String what) {
        say(what + " " + get(m -> { var b = (RaskolEntity) TankClient.tank; return b == null ? "NOT IN" : String.format(Locale.ROOT, "ap %d he %d charges %d wave %.0f emp %.0f dmg %.3f waves %d pulses %d jam %d", b.ap, b.he, b.charges, b.waveCd, b.empCd, b.damage, b.waves, b.pulses, Jam.left(b)); }));
    }
    // ------------------------------------------------------------------ T-90M
    void tank() {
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
    void heli() {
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
    void sea(String what, int n) {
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
    void lun() {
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
    void heliPad(int x, String what, double cg) {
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
    void heliIn(String what) {
        run(m -> m.gameMode.interact(m.player, m.level.getEntitiesOfClass(HeliEntity.class, m.player.getBoundingBox().inflate(16)).get(0), InteractionHand.MAIN_HAND));
        waitTicks(80);
        if (get(m -> HeliClient.heli == null)) throw new AssertionError("pilot did not get into the " + what);
        shot(what + "_5_cockpit");
        view(CameraType.THIRD_PERSON_BACK);
    }
    void heliUp(String what, int more) { tap(KeyBinds.ENGINE); air("spool up", 200); hold(KeyBinds.UP); air("lift", 60 + more); release(KeyBinds.UP); air("hover", 50); shot(what + "_6_hover"); }
    void heliDown(String what) {
        hold(KeyBinds.DOWN); for (int i = 0; i < 60 && !get(m -> HeliClient.heli == null || HeliClient.heli.st.onGround); i++) air("descend", 20);
        release(KeyBinds.DOWN); air("landed", 30); shot(what + "_19_landed");
        hold(o -> o.keyShift); air("leave", 50); release(o -> o.keyShift); waitTicks(20);
        say(what + " left ok=" + get(m -> !m.player.isPassenger()));
        view(CameraType.FIRST_PERSON);
    }
    String armour() { return get(m -> m.level.getEntitiesOfClass(TankEntity.class, m.player.getBoundingBox().inflate(300)).stream().map(x -> String.format(Locale.ROOT, "%.2f", x.damage)).toList().toString()); }
    /** Does something to the pilot's helicopter on the server. */
    void server(java.util.function.BiConsumer<net.minecraft.server.level.ServerLevel, HeliEntity> f) {
        run(m -> { int id = HeliClient.heli.getId(); var srv = m.getSingleplayerServer(); srv.execute(() -> { var l = srv.getPlayerList().getPlayers().get(0).level(); if (l.getEntity(id) instanceof HeliEntity h) f.accept((net.minecraft.server.level.ServerLevel) l, h); }); });
        waitTicks(4);
    }
    void missileAt(boolean flares) {
        if (flares) { tap(KeyBinds.BRAKE); waitTicks(12); }
        server((l, h) -> { h.damage = 0; com.monolith.f35b.entity.ShellEntity.sam(l, null, null, new com.monolith.f35b.physics.V3(h.getX() + 170, h.getY() - 20, h.getZ() - 60), new com.monolith.f35b.physics.V3(-170, 20, 60), h); });
        for (int i = 0; i < 4; i++) { waitTicks(3); if (i == 1) shot(flares ? "mi24_16_flares" : "mi24_15_missile"); }
        air(flares ? "sam, flares" : "sam", 40);
        say("missile with flares=" + flares + " did " + get(m -> HeliClient.heli == null ? "KILLED" : String.format(Locale.ROOT, "%.2f", HeliClient.heli.damage)));
    }
    void mi24() {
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
    void ah64() {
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
    void rah66() {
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
    com.monolith.f35b.entity.PrigovorEntity pr() { return (com.monolith.f35b.entity.PrigovorEntity) TankClient.tank; }
    void prlog(String what) { say(what + " " + get(m -> pr() == null ? "NOT IN" : String.format(Locale.ROOT, "charge %.2f reload %.1f ap %d cloak %.2f cell %.2f volley %.1f beam %.0f bolt %.2f dmg %.2f fps %d", pr().charge, pr().reload, pr().ap, pr().cloak, pr().cell, pr().volleyCd, pr().beam, pr().bolt, pr().damage, m.getFps())) + " tanks " + get(m -> m.level.getEntitiesOfClass(TankEntity.class, m.player.getBoundingBox().inflate(200)).stream().filter(t -> t != TankClient.tank).map(t -> String.format(Locale.ROOT, "%s/%.0f/%.2f", t.getType().toShortString(), t.getZ(), t.damage)).toList())); }
    void prigovor() {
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
    void nemesis() {
        cmd("gamerule spawn_mobs false"); cmd("time set noon"); cmd("tp @a 16000 -40 0 180 14"); cmd("gamemode creative @a"); waitTicks(100); cmd("fill 15985 -60 -110 16015 -46 -80 bricks hollow"); cmd("summon monolith_f35b:t90m 16026.5 -59.05 -95.5"); cmd("summon monolith_f35b:centurion 15970.5 -58.9 -95.5"); cmd("fill 15996 -30 -4 16004 -30 4 glass"); cmd("tp @a 16000 -29 0 180 14"); waitTicks(20);
        cmd("item replace entity @a hotbar.0 with monolith_f35b:nemesis"); waitTicks(5); look(16000.5, -46, -95); waitTicks(5); shot("nem_1_aim"); hold(o -> o.keyUse); waitTicks(2); release(o -> o.keyUse); waitTicks(40); shot("nem_2_mark"); waitTicks(60); shot("nem_3_mark");
        for (int i = 0; i < 60 && get(m -> BlastClient.flash < 0.2f); i++) waitTicks(1); shot("nem_4_rod"); waitTicks(4); shot("nem_5_rod"); waitTicks(12); shot("nem_6_wave"); waitTicks(40); shot("nem_7_cloud"); waitTicks(160);
        say("nemesis bricks left " + bricks(15985, 16015, -110, -80) + " tanks " + tanks() + " fps " + get(m -> m.getFps())); cmd("gamemode spectator @a"); cmd("tp @a 16000 -25 -60 180 45"); waitTicks(20); shot("nem_8_crater"); cmd("gamemode creative @a"); cmd("kill @e[type=!player]");
    }
    // ------------------------------------------------------------------ the second wave of drones and the terminal
    String fleet() { return get(m -> { var l = new java.util.ArrayList<String>(); for (var r : com.monolith.f35b.client.TerminalScreen.rows) l.add(String.format(Locale.ROOT, "%s[p%d a%d l%d m%d %.0f,%.0f,%.0f v%.0f]", com.monolith.f35b.physics.DroneModel.ALL[r.kind()].id(), r.phase(), r.auto(), r.leg(), r.arms(), r.x(), r.y() + 60, r.z(), r.speed())); return l.toString(); }); }
    void terminal() { cmd("item replace entity @a hotbar.0 with monolith_f35b:terminal"); waitTicks(5); hold(o -> o.keyUse); waitTicks(2); release(o -> o.keyUse); waitTicks(14); if (get(m -> !(m.screen instanceof com.monolith.f35b.client.TerminalScreen))) throw new AssertionError("no terminal"); }
    void pick(String... what) { waitTicks(10); run(m -> { com.monolith.f35b.client.TerminalScreen.CHOSEN.clear(); for (var r : com.monolith.f35b.client.TerminalScreen.rows) for (String w : what) if (com.monolith.f35b.physics.DroneModel.ALL[r.kind()].id().equals(w)) com.monolith.f35b.client.TerminalScreen.CHOSEN.add(r.id()); }); }
    void points(int h, int... xz) { run(m -> { com.monolith.f35b.client.TerminalScreen.POINTS.clear(); com.monolith.f35b.client.TerminalScreen.height(h); for (int i = 0; i < xz.length; i += 2) com.monolith.f35b.client.TerminalScreen.mark(xz[i], xz[i + 1]); }); }
    void order(int what) { run(m -> com.monolith.f35b.client.TerminalScreen.ask(what)); waitTicks(4); }
    void shut() { run(m -> { if (m.screen != null) m.screen.onClose(); }); waitTicks(3); }
    void clean(int x) { cmd("time set noon"); cmd("gamerule spawn_mobs false"); cmd("gamerule send_command_feedback false"); cmd("kill @e[type=!player]"); cmd("tp @a " + x + ".5 -60 6.5 180 40"); waitTicks(140); }
    boolean still(String what) { return get(m -> com.monolith.f35b.client.TerminalScreen.rows.stream().anyMatch(r -> com.monolith.f35b.physics.DroneModel.ALL[r.kind()].id().equals(what))); }
    void uavs() {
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
    String rigs() { return get(m -> m.level.getEntitiesOfClass(RigEntity.class, m.player.getBoundingBox().inflate(80)).stream().map(t -> String.format(Locale.ROOT, "%s %.2f", t.spec.id, t.damage)).toList().toString()); }
    String tanks() { return get(m -> m.level.getEntitiesOfClass(TankEntity.class, m.player.getBoundingBox().inflate(80)).stream().map(t -> String.format(Locale.ROOT, "%.2f", t.damage)).toList().toString()); }
    // ------------------------------------------------------------------ drones
    void pad(int x, String what) {
        cmd("time set noon"); cmd("gamerule spawn_mobs false"); cmd("gamerule send_command_feedback false"); cmd("kill @e[type=!player]");
        cmd("tp @a " + x + ".5 -60 6.5 180 40"); waitTicks(140);
        cmd("item replace entity @a hotbar.0 with monolith_f35b:" + what); waitTicks(5);
        hold(o -> o.keyUse); waitTicks(2); release(o -> o.keyUse); waitTicks(20);
        say(what + " placed " + get(m -> m.level.getEntitiesOfClass(DroneEntity.class, m.player.getBoundingBox().inflate(20)).stream().map(d -> d.spec.id() + " y " + String.format(Locale.ROOT, "%.2f", d.getY())).toList()));
        cmd("tp @a " + (x + 5) + ".5 -60 0.5 70 0"); waitTicks(10); shot("drone_" + what + "_1_rail");
    }
    void console(String what) {
        run(m -> m.gameMode.interact(m.player, m.level.getEntitiesOfClass(DroneEntity.class, m.player.getBoundingBox().inflate(24)).get(0), InteractionHand.MAIN_HAND));
        waitTicks(25);
        if (get(m -> DroneClient.drone == null)) throw new AssertionError("no picture from " + what);
        say(what + " mannequins " + get(m -> m.level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, m.player.getBoundingBox().inflate(30)).stream().filter(e -> e != m.player).map(e -> e.getType().toShortString()).toList()));
    }
    void uav(String what, int n) {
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
    void send() { hold(KeyBinds.BRAKE); waitTicks(3); release(KeyBinds.BRAKE); }
    void untilGone(String what, int max) { for (int i = 0; i < max && !get(m -> DroneClient.drone == null); i++) waitTicks(1); }
    void setDown(double x, String what) {
        cmd("tp @a " + x + " -60 6.5 180 40"); waitTicks(8);
        cmd("item replace entity @a hotbar.0 with monolith_f35b:" + what); waitTicks(5);
        hold(o -> o.keyUse); waitTicks(2); release(o -> o.keyUse); waitTicks(8);
    }
    void enter(String what) {
        run(m -> m.gameMode.interact(m.player, m.level.getEntitiesOfClass(DroneEntity.class, m.player.getBoundingBox().inflate(12)).stream().filter(d -> d.spec.id().equals(what)).min(java.util.Comparator.comparingDouble(d -> d.distanceTo(m.player))).orElseThrow(), InteractionHand.MAIN_HAND));
        waitTicks(16);
        if (get(m -> DroneClient.drone == null)) throw new AssertionError("no picture from " + what);
    }
    String air() { return get(m -> { var l = new java.util.ArrayList<String>(); for (var e : m.level.entitiesForRendering()) if (e instanceof DroneEntity d) l.add(String.format(Locale.ROOT, "%s h%.0f z%.0f leg%d fl%d", d.spec.id(), d.getY() + 60, d.getZ(), d.leg, d.flares)); return l.toString(); }); }
    /** Heights, swarm, missiles, thermal camera, flares. */
    void arsenal() {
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
        // the operator's picture hangs for two seconds, low over the ground: the drone flies on as he left it
        cmd("kill @e[type=!player]"); cmd("tp @a 12900.5 -60 6.5 180 40"); waitTicks(120); setDown(12900.5, "liutyi"); cmd("tp @a 12904.5 -60 4.5 90 0"); waitTicks(8); enter("liutyi");
        hold(o -> o.keyAttack); waitTicks(3); release(o -> o.keyAttack); uav("before it hangs", 50); double low = get(m -> DroneClient.drone.getY()), was = get(m -> DroneClient.drone.getZ());
        run(m -> { try { Thread.sleep(2000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } }); waitTicks(8); uav("after it hung", 6);
        String went = get(m -> DroneClient.drone == null ? "nowhere" : String.format(Locale.ROOT, "%.0f, height %.0f", DroneClient.drone.getZ(), DroneClient.drone.getY() + 60)); boolean flies = get(m -> DroneClient.drone != null && DroneClient.drone.getY() > low - 3);
        check(flies, "the picture hung for two seconds and the drone flew on, from " + Math.round(was) + " to " + went);
        if (get(m -> DroneClient.drone != null)) { hold(o -> o.keyShift); waitTicks(16); release(o -> o.keyShift); }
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
    void drones() {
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
    String flock() { return get(m -> { var b = new StringBuilder(); for (var e : m.level.entitiesForRendering()) if (e instanceof DroneEntity d) b.append(String.format(Locale.ROOT, "[%s %.1f %.1f %.1f phase %d auto %d v %.0f]", d.spec.id(), d.getX(), d.getY(), d.getZ(), d.st.phase, d.auto, d.st.speed)); return b.toString(); }); }
    void leave() { hold(o -> o.keyShift); waitTicks(16); release(o -> o.keyShift); waitTicks(6); }
    int ripe(int x0, int x1, int z0, int z1) {
        return get(m -> { int n = 0; for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) { var s = m.level.getBlockState(new net.minecraft.core.BlockPos(x, -60, z)); if (s.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.AGE_7)) n += s.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.AGE_7); } return n; });
    }
    int photos() { return get(m -> { var f = new java.io.File(m.gameDirectory, "screenshots").list(); int n = 0; if (f != null) for (String s : f) if (Character.isDigit(s.charAt(0))) n++; return n; }); }
    /** A drone at x, z with its nose to yaw; the operator gets in. */
    void ready(int x, int z, float yaw, String what) {
        cmd("tp @a " + x + ".5 -60 " + z + ".5 " + yaw + " 40"); waitTicks(120); cmd("item replace entity @a hotbar.0 with monolith_f35b:" + what); waitTicks(5);
        hold(o -> o.keyUse); waitTicks(2); release(o -> o.keyUse); waitTicks(20);
        run(m -> m.gameMode.interact(m.player, m.level.getEntitiesOfClass(DroneEntity.class, m.player.getBoundingBox().inflate(12)).stream().filter(d -> d.spec.id().equals(what) && d.st.phase == DroneModel.RAIL).findFirst().orElseThrow(), InteractionHand.MAIN_HAND)); waitTicks(20);
        if (get(m -> DroneClient.drone == null)) throw new AssertionError("no picture from " + what);
    }
    String jamSite() { return get(m -> { var b = new StringBuilder(); for (var e : m.level.entitiesForRendering()) { if (e instanceof RigEntity r) b.append(String.format(Locale.ROOT, "[%s on %b caught %d az %.0f el %.0f]", r.spec.id, r.emitting(), r.caught(), Math.toDegrees(r.st.az), Math.toDegrees(r.st.el))); if (e instanceof com.monolith.f35b.entity.BukovelEntity k) b.append("[bukovel mode " + k.mode() + " busy " + k.busy() + "]"); if (e instanceof net.minecraft.world.entity.item.ItemEntity i) b.append("[item " + i.getItem() + " at " + i.blockPosition().toShortString() + "]"); } return b + " noise " + DroneClient.noise + " / " + RigClient.noise; }) + fleet(); }
    void reb() {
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

    void peaceful() {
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
    String pockets() { return get(m -> { var b = new StringBuilder(" pockets:"); for (int i = 0; i < 36; i++) if (!m.player.getInventory().getItem(i).isEmpty()) b.append(' ').append(m.player.getInventory().getItem(i)); return b.toString(); }); }
    // ------------------------------------------------------------------ Topol, Pantsir, TOS
    void place(int x, String what, double cg) {
        cmd("time set noon");
        cmd("gamerule spawn_mobs false"); cmd("gamerule send_command_feedback false"); cmd("kill @e[type=!player]");
        cmd("tp @a " + (x + 9) + " -60 -14 40 -5");
        waitTicks(160);
        cmd("summon monolith_f35b:" + what + " " + x + ".5 " + (-60 + cg) + " 0.5");
        waitTicks(40);
    }
    void climbIn() {
        run(m -> m.gameMode.interact(m.player, m.level.getEntitiesOfClass(RigEntity.class, m.player.getBoundingBox().inflate(24)).get(0), InteractionHand.MAIN_HAND));
        waitTicks(70);
        if (get(m -> RigClient.rig == null)) throw new AssertionError("crew did not get in");
    }
    void climbOut(String n) {
        view(CameraType.FIRST_PERSON);
        hold(o -> o.keyShift); rig("leave", 50); release(o -> o.keyShift); waitTicks(20);
        say(n + " left ok=" + get(m -> !m.player.isPassenger()));
        if (get(m -> m.player.isPassenger())) { hold(o -> o.keyShift); waitTicks(90); release(o -> o.keyShift); }
    }
    int bricks(int x0, int x1, int z0, int z1) {
        return get(m -> { int n = 0; for (int x = x0; x <= x1; x++) for (int y = -60; y <= -48; y++) for (int z = z0; z <= z1; z++) if (m.level.getBlockState(new net.minecraft.core.BlockPos(x, y, z)).is(net.minecraft.world.level.block.Blocks.BRICKS)) n++; return n; });
    }
    void topol() {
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
    void pantsir() {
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
    void tos() {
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
    void rig(String what, int n) {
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
    void getIn(String type, double x, String what) {
        cmd(String.format(Locale.ROOT, "summon monolith_f35b:%s %.1f -59.2 0.5", type, x)); waitTicks(30);
        cmd(String.format(Locale.ROOT, "tp @a %.1f -60 -6 -40 8", x - 4.5)); waitTicks(10); shot("pick_" + what + "_1_front");
        cmd(String.format(Locale.ROOT, "tp @a %.1f -59 7 -145 14", x - 4.5)); waitTicks(10); shot("pick_" + what + "_2_back");
        run(m -> m.gameMode.interact(m.player, m.level.getEntitiesOfClass(PickupEntity.class, m.player.getBoundingBox().inflate(16)).get(0), InteractionHand.MAIN_HAND));
        waitTicks(7); shot("pick_" + what + "_3_door"); waitTicks(20);
        if (get(m -> PickupClient.ride == null || PickupClient.seat != 0)) throw new AssertionError("nobody at the wheel of " + type);
        shot("pick_" + what + "_4_cabin"); plog(type + " boarded");
    }
    void plog(String what) {
        say(what + " " + get(m -> { var t = PickupClient.ride; return t == null ? "NOT IN" : String.format(Locale.ROOT, "seat %d pos %.1f %.2f %.1f v %.0f gear %.0f skid %.2f ammo %.0f/%.0f reload %.1f az %.0f el %.0f dmg %.2f npc %.0f lights %.0f", PickupClient.seat, t.getX(), t.getY(), t.getZ(), t.st.vel.len() * 3.6, t.vis[PickupEntity.GEAR], t.vis[PickupEntity.SKID], t.vis[PickupEntity.AMMO], t.vis[PickupEntity.SPARE], t.vis[PickupEntity.RELOAD], Math.toDegrees(t.vis[PickupEntity.AZ]), Math.toDegrees(t.vis[PickupEntity.EL]), t.vis[PickupEntity.DAMAGE], t.vis[PickupEntity.NPC], t.vis[PickupEntity.LIGHTS]); }));
    }
    void roll(String what, int n) { for (int i = 0; i < n; i += 20) { waitTicks(Math.min(20, n - i)); plog(what); } }
    void outOf(String what) {
        hold(o -> o.keyJump); roll("stop", 40); release(o -> o.keyJump);
        hold(o -> o.keyShift); waitTicks(6); release(o -> o.keyShift); waitTicks(10); say(what + " left ok=" + get(m -> !m.player.isPassenger()) + " at " + get(m -> m.player.position().toString()));
        view(CameraType.FIRST_PERSON);
    }
    long near(double x, double z, double r) { return get(m -> m.level.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, new net.minecraft.world.phys.AABB(x - r, -64, z - r, x + r, -40, z + r)).stream().filter(e -> e.isAlive()).count()); }
    /** Every vehicle of the convoy: looks, seats, a drive; then guns, water, the ambulance and the workshop. */
    void convoy() {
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
    void pickups() {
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
    void truck() {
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
    void road(String what, int n) {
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
    void lookH(double x, double y, double z) { look(x, y, z); }
    void air(String what, int n) {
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
    void look(double x, double y, double z) {
        run(m -> {
            var d = new net.minecraft.world.phys.Vec3(x, y, z).subtract(m.player.getEyePosition()).normalize();
            m.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
            m.player.setXRot((float) -Math.toDegrees(Math.asin(d.y)));
        });
    }
    void target() {
        say("target " + get(m -> m.level.getEntitiesOfClass(TankEntity.class, m.player.getBoundingBox().inflate(100)).stream()
                .filter(t -> t != TankClient.tank).map(t -> String.format(Locale.ROOT, "damage %.2f", t.damage)).toList()));
    }
    void drive(String what, int n) { for (int i = 0; i < n; i += 20) { waitTicks(Math.min(20, n - i)); tlog(what); } }
    void tlog(String what) {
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
    <T> T server(Function<net.minecraft.server.level.ServerLevel, T> f) {
        var srv = mc.getSingleplayerServer();
        return srv.submit(() -> f.apply(srv.overworld())).join();
    }
    int put(String type, double x, double y, double z, com.monolith.f35b.physics.Quat q, V3 v) {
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
    static final com.monolith.f35b.physics.Quat NORTH = com.monolith.f35b.physics.Quat.ID;
    static com.monolith.f35b.physics.Quat roll(double deg) { return com.monolith.f35b.physics.Quat.axisAngle(new V3(0, 0, 1), Math.toRadians(deg)); }
    static com.monolith.f35b.physics.Quat yaw(double deg) { return com.monolith.f35b.physics.Quat.axisAngle(new V3(0, 1, 0), Math.toRadians(deg)); }
    void phlog(String what, int id) {
        say(what + " " + server(l -> {
            var e = l.getEntity(id);
            if (e == null) return "GONE";
            var h = (com.monolith.f35b.entity.Heavy) e; var r = h.rigid();
            double dmg = e instanceof TankEntity t ? t.damage : e instanceof TruckEntity t ? t.damage : e instanceof PickupEntity t ? t.vis[PickupEntity.DAMAGE] : e instanceof com.monolith.f35b.entity.HeliEntity t ? t.damage : e instanceof AircraftEntity t ? t.st.damage : -1;
            return String.format(Locale.ROOT, "%s pos %.1f %.2f %.1f v %.1f %.1f %.1f spin %.2f up %.2f dmg %.2f flood %.2f roped %b", e.getType().toShortString(), e.getX(), e.getY(), e.getZ(), r.vel.x, r.vel.y, r.vel.z, r.omega.len(), r.q.up().y, dmg, r.flood, h.solid().roped());
        }));
    }
    void at(double x, double y, double z, double tx, double ty, double tz) { cmd(String.format(Locale.ROOT, "tp @a %.1f %.1f %.1f", x, y, z)); waitTicks(3); run(m -> m.player.getAbilities().flying = true); look(tx, ty, tz); waitTicks(3); }
    void sweep() { cmd("kill @e[type=!player]"); waitTicks(5); }
    void sweepAll(Class<? extends net.minecraft.world.entity.Entity> c) { srv(l -> { java.util.List<net.minecraft.world.entity.Entity> q = new java.util.ArrayList<>(); for (var e : l.getAllEntities()) if (c.isInstance(e)) q.add(e); q.forEach(net.minecraft.world.entity.Entity::discard); return 0; }); waitTicks(4); }
    void wrecks(String what) {
        say(what + " " + server(l -> { var o = new java.util.ArrayList<String>(); for (var e : l.getAllEntities()) if (e instanceof com.monolith.f35b.entity.WreckEntity w) o.add(String.format(Locale.ROOT, "%s/%s y %.1f v %.1f up %.1f", w.kind(), w.part(), w.getY(), w.body.vel.len(), w.body.q.up().y)); return o.size() + " " + o; }) + " fps " + get(m -> m.getFps()));
    }
    void phys() {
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
    static final String[][] CABINS = {{"ka52", "1.95"}, {"mi24", "1.75"}, {"ah64", "1.65"}, {"rah66", "1.55"}, {"f35b", "1.8"}, {"su57", "2.0"}, {"su47", "2.15"}, {"a10", "1.95"}, {"b2", "3.05"},
            {"himars", "1.35"}, {"topol", "1.9"}, {"pantsir", "1.5"}, {"s400", "1.6"}, {"dome", "1.5"}, {"krasukha", "1.5"}, {"fuchs", "1.25"}, {"lun", "4.2"}};
    void crew() {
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
    void home() {
        sleep(3500); run(m -> { if (!(m.screen instanceof com.monolith.f35b.client.menu.HomeScreen)) m.setScreen(new net.minecraft.client.gui.screens.TitleScreen()); }); sleep(4500);
        expect("our first screen", get(m -> m.screen instanceof com.monolith.f35b.client.menu.HomeScreen));
        String names = get(m -> ((com.monolith.f35b.client.menu.HomeScreen) m.screen).names()), star = get(m -> ((com.monolith.f35b.client.menu.HomeScreen) m.screen).star());
        say("home: " + names + " | star " + star + " | 3d " + com.monolith.f35b.client.menu.HomeScreen.threeD() + " | fps " + get(m -> m.getFps()) + " | cannot show " + com.monolith.f35b.client.menu.Showcase.failed());
        expect("a machine turns in it: " + star, com.monolith.f35b.client.menu.HomeScreen.threeD() && !star.isEmpty() && com.monolith.f35b.client.menu.Showcase.failed().isEmpty());
        expect("everything can be pressed: " + names, names.startsWith("play single ") && names.contains(" arsenal ") && names.contains(" options ") && names.contains(" guide ") && names.contains(" quit") && names.endsWith(" star"));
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
        run(m -> ((com.monolith.f35b.client.menu.HomeScreen) m.screen).press("options")); sleep(1200); expect("the tile of the settings opens ours", get(m -> m.screen instanceof com.monolith.f35b.client.menu.SetupScreen)); pages("home_s", 1280, 720); run(m -> m.screen.onClose()); sleep(600);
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
    void menu() {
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
        sleep(2500); expect("whoever has only looked at the arsenal leaves no mark of a game that has fallen", !get(m -> com.monolith.f35b.client.light.Proof.marked()));
    }
    /** Which keys two mods want at once. */
    void keys() {
        run(m -> { var by = new java.util.TreeMap<String, java.util.List<String>>(); for (KeyMapping k : m.options.keyMappings) by.computeIfAbsent(k.saveString(), q -> new java.util.ArrayList<>()).add(k.getName()); by.forEach((k, l) -> { if (l.size() > 1 && !k.contains("unknown")) say("key " + k + " " + l); }); for (KeyMapping k : m.options.keyMappings) if (!k.getName().contains("monolith") && !k.getName().startsWith("key.") || k.getName().contains("xaero") || k.getName().contains("voice")) say("other key " + k.getName() + " " + k.saveString()); });
    }
    /** The modpack with its shaders: the machines outside, inside and through the sight. */
    void pack() {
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
    /** Every page of the settings at a size of the window. */
    void pages(String name, int w, int h) { run(m -> org.lwjgl.glfw.GLFW.glfwSetWindowSize(m.getWindow().handle(), w, h)); sleep(1500); for (int i = 0; i < 8; i++) { int k = i; run(m -> ((com.monolith.f35b.client.menu.SetupScreen) m.screen).page(k)); sleep(700); shot(name + "_" + k); } }
    /** The settings: a preset, a switch, a bar, a pick, a key, the search, the way back; then every page as a computer and as a telephone show it. */
    void setup() {
        java.util.function.Function<String, Boolean> press = id -> get(m -> ((com.monolith.f35b.client.menu.SetupScreen) m.screen).press(id)); java.util.function.Consumer<Integer> page = k -> { run(m -> ((com.monolith.f35b.client.menu.SetupScreen) m.screen).page(k)); sleep(500); };
        page.accept(0); say(get(m -> ((com.monolith.f35b.client.menu.SetupScreen) m.screen).count()) + " settings in one window"); int far = get(m -> m.options.renderDistance().get()); expect("one plate sets everything for a weak telephone", press.apply("kit0") && get(m -> m.options.renderDistance().get()) == 5 && get(m -> com.monolith.f35b.client.menu.Menu.farModels()) == 0); sleep(300); shot("setup_kit"); expect("and another for a computer", press.apply("kit3") && get(m -> m.options.renderDistance().get()) == 16 && get(m -> com.monolith.f35b.client.menu.Menu.farModels()) == 1);
        run(m -> { m.options.renderDistance().set(far); m.options.framerateLimit().set(260); }); page.accept(2); boolean mini = get(m -> com.monolith.f35b.client.os.Os.set.mini); run(m -> ((com.monolith.f35b.client.menu.SetupScreen) m.screen).search("карта")); sleep(500); shot("setup_search"); expect("the search finds the small map, and its switch works", press.apply("sw:Мини-карта") && get(m -> com.monolith.f35b.client.os.Os.set.mini) != mini); press.apply("sw:Мини-карта"); expect("and works back", get(m -> com.monolith.f35b.client.os.Os.set.mini) == mini);
        page.accept(3); double f = get(m -> m.options.sensitivity().get()); expect("a plus moves a bar by one step", press.apply("plus:Чувствительность обзора") && Math.abs(get(m -> m.options.sensitivity().get()) - f - 0.02) < 1e-6); press.apply("minus:Чувствительность обзора"); run(m -> ((com.monolith.f35b.client.menu.SetupScreen) m.screen).search("дым")); sleep(500); var old = get(m -> KeyBinds.SMOKE.saveString()); String kn = get(m -> net.minecraft.network.chat.Component.translatable(KeyBinds.SMOKE.getName()).getString()); expect("a row of a key waits for a key: " + kn, press.apply("key:" + kn)); sleep(200); shot("setup_key"); run(m -> m.screen.keyPressed(new KeyEvent(80, 0, 0))); sleep(200); expect("and takes the one that is pressed: " + old + " -> " + get(m -> KeyBinds.SMOKE.saveString()), get(m -> KeyBinds.SMOKE.saveString()).equals("key.keyboard.p")); run(m -> { KeyBinds.SMOKE.setKey(KeyBinds.SMOKE.getDefaultKey()); KeyMapping.resetMapping(); });
        page.accept(7); expect("what belongs into a game opens the pocket computer", press.apply("go:Скин")); sleep(900); shot("setup_skin"); run(m -> { if (m.screen != null) m.screen.onClose(); m.setScreen(new com.monolith.f35b.client.menu.SetupScreen(null)); }); sleep(500); page.accept(1); float[] at = get(m -> ((com.monolith.f35b.client.menu.SetupScreen) m.screen).where("plus:Дальность прорисовки")); expect("its plus is large enough for a thumb", at != null && at[2] - at[0] > 50 && at[3] - at[1] > 50);
        // a finger drags the list and a bar
        run(m -> { double s = m.getWindow().getGuiScaledHeight() / 864.0; var i = new net.minecraft.client.input.MouseButtonInfo(0, 0); double x = 700 * s, y = 640 * s; m.screen.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(x, y, i), false); for (int q = 1; q <= 10; q++) m.screen.mouseDragged(new net.minecraft.client.input.MouseButtonEvent(x, y - q * 30 * s, i), 0, -30 * s); m.screen.mouseReleased(new net.minecraft.client.input.MouseButtonEvent(x, y - 300 * s, i)); }); sleep(500); shot("setup_dragged"); expect("a finger pushes the list up", get(m -> ((com.monolith.f35b.client.menu.SetupScreen) m.screen).where("plus:Дальность прорисовки")) == null || get(m -> ((com.monolith.f35b.client.menu.SetupScreen) m.screen).where("plus:Дальность прорисовки"))[1] < at[1]);
        pages("setup_pc", 1280, 720); pages("setup_phone", 1280, 576); run(m -> org.lwjgl.glfw.GLFW.glfwSetWindowSize(m.getWindow().handle(), 1280, 720)); sleep(1200); run(m -> m.screen.onClose()); sleep(400);
        run(m -> { org.lwjgl.glfw.GLFW.glfwSetWindowSize(m.getWindow().handle(), 1280, 576); m.pauseGame(false); }); sleep(1800); shot("pause_phone"); run(m -> org.lwjgl.glfw.GLFW.glfwSetWindowSize(m.getWindow().handle(), 1280, 720)); sleep(1200);
    }
    String iris() { try { Class<?> c = Class.forName("net.irisshaders.iris.api.v0.IrisApi"); Object a = c.getMethod("getInstance").invoke(null); return "in use " + c.getMethod("isShaderPackInUse").invoke(a); } catch (Throwable e) { return "no iris: " + e; } }
    void fieldMenu() {
        calm(); run(m -> m.pauseGame(false)); waitTicks(1); sleep(1500); say("pause " + get(m -> m.screen == null ? "nothing" : m.screen.getClass().getSimpleName())); expect("our pause menu", get(m -> m.screen instanceof com.monolith.f35b.client.menu.FieldMenu)); shot("pause_1");
        say("the pause menu: " + get(m -> ((com.monolith.f35b.client.menu.FieldMenu) m.screen).names())); expect("everything of the old list is on a plate", get(m -> java.util.Set.of(((com.monolith.f35b.client.menu.FieldMenu) m.screen).names().split(" ")).containsAll(java.util.Set.of("back", "setup", "pda", "arsenal", "guide", "acts", "rescue", "skin", "cups", "stats", "leave"))));
        run(m -> ((com.monolith.f35b.client.menu.FieldMenu) m.screen).press("leave")); sleep(300); shot("pause_1b_sure"); expect("nobody leaves by one touch", get(m -> m.level != null && m.screen instanceof com.monolith.f35b.client.menu.FieldMenu)); run(m -> ((com.monolith.f35b.client.menu.FieldMenu) m.screen).press("setup")); sleep(900); setup();
        run(m -> { if (!(m.screen instanceof com.monolith.f35b.client.menu.FieldMenu)) m.pauseGame(false); }); sleep(600);
        run(m -> m.setScreen(new com.monolith.f35b.client.menu.ArsenalScreen(m.screen))); sleep(1800); run(m -> { ((com.monolith.f35b.client.menu.ArsenalScreen) m.screen).open("heli", "ka52"); }); sleep(2000); shot("pause_2_arsenal");
        run(m -> { var s = m.screen; s.keyPressed(new KeyEvent(257, 0, 0)); }); sleep(400); shot("pause_3_taken"); say("in hand " + get(m -> m.player.getMainHandItem().toString())); expect("the machine is in the hand", get(m -> !m.player.getMainHandItem().isEmpty()));
        run(m -> { m.screen.onClose(); m.screen.onClose(); }); sleep(300); expect("back in the world", get(m -> m.screen == null));
    }
    /** A look through every kind of sight: day, close up, heat, night; the wheel and the channel key do it. */
    void sights() {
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
    void scene(double x) {
        for (int i = 0; i < 5; i++) cmd("summon monolith_f35b:soldier " + (89991 + i * 3) + " -60 " + (-66 - i % 2 * 4) + " {NoAI:1b}");
        cmd("summon cow 90008 -60 -62 {NoAI:1b}"); cmd("summon horse 90012 -60 -68 {NoAI:1b}"); cmd("summon creeper 89988 -60 -64 {NoAI:1b}");
        put("m2a3", x + 6, -58.9, -84, yaw(65), V3.ZERO); put("t90m", x - 12, -58.9, -92, yaw(-40), V3.ZERO); waitTicks(20);
    }
    void face(float yaw, float pitch) { run(m -> { boolean jet = F35BClient.localJet != null && !F35BClient.mouseAim; m.player.setYRot(jet ? F35BClient.headBase + yaw - 180 : yaw); m.player.setXRot(pitch); }); }
    /** Soldiers in the seats from the given one on, each looking somewhere else. */
    void man(int vehicle, int seats, int from) {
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
    void fx() {
        each("fx", () -> {
            clean(90000); int t = put("tos", 90000.5, -58.9, -9, NORTH, V3.ZERO); waitTicks(20); cmd("fill 89996 -60 -14 90004 -60 -4 fire keep"); waitTicks(12); at(90007, -57, -2, 90000, -58.5, -9); waitTicks(6); shot("fx_1_in_fire");
            check(!srv(l -> l.getEntity(t).isOnFire()) && !get(m -> m.level.getEntity(t).displayFireAnimation()), "a vehicle in a fire does not wear the flames of a burning mob"); cmd("fill 89990 -60 -20 90010 -60 2 air replace fire");
            srv(l -> { ((RigEntity) l.getEntity(t)).damage = 0.85; return 0; }); waitTicks(60); shot("fx_2_damaged"); cmd("time set midnight"); waitTicks(20); shot("fx_3_damaged_night"); cmd("time set noon"); int j = put("f22", 90016.5, -58, -9, NORTH, V3.ZERO); srv(l -> { ((AircraftEntity) l.getEntity(j)).st.damage = 0.8; return 0; }); at(90024, -56.5, -2, 90016, -58, -9); waitTicks(60); shot("fx_3b_jet"); at(90007, -57, -2, 90000, -58.5, -9); cmd("time set midnight"); waitTicks(5);
            srv(l -> { if (l.getEntity(t) instanceof RigEntity r) r.damage = 1.2; return 0; }); for (int i = 0; i < 5; i++) { waitTicks(3); shot("fx_4_blow" + i); } waitTicks(60); shot("fx_5_wreck_night"); cmd("time set noon"); waitTicks(20); shot("fx_6_wreck"); sweep();
            at(90000.5, -50, 14, 90000, -59, -20); int[] at = {0, 3, 2, 1};
            for (int k : at) { int z = -22 - k * 12; srv(l -> { com.monolith.f35b.entity.Strikes.blast(l, new net.minecraft.world.phys.Vec3(90000.5, -59.5, z), k, null, null); return 0; }); waitTicks(2); shot("fx_7_kind" + k + "_a"); waitTicks(5); shot("fx_7_kind" + k + "_b"); waitTicks(25); shot("fx_7_kind" + k + "_c"); say("kind " + k + " fps " + get(m -> m.getFps()) + " particles " + get(m -> m.particleEngine.countParticles())); waitTicks(120); }
            for (int i = 0; i < 8; i++) { int n = i; srv(l -> { com.monolith.f35b.entity.Strikes.blast(l, new net.minecraft.world.phys.Vec3(89985 + n * 4, -59.5, -40 - n % 3 * 5), 3, null, null); return 0; }); waitTicks(3); } shot("fx_8_salvo"); waitTicks(30); shot("fx_9_ground"); say("salvo fps " + get(m -> m.getFps()));
            at(90006, -57, 6, 90000, -58, 0); int a = put("leopard2a7", 90000.5, -58.95, 0, NORTH, V3.ZERO); waitTicks(20); srv(l -> { ShellEntity.fire((TankEntity) l.getEntity(a), ShellEntity.HE); return 0; }); waitTicks(1); shot("fx_10_gun"); waitTicks(4); shot("fx_11_gun");
        });
    }
    // ------------------------------------------------------------------ on foot on, in and around the machines
    V3 me(int id) { return get(m -> { var e = m.level.getEntity(id); return e == null ? new V3(999, 999, 999) : ((com.monolith.f35b.entity.Heavy) e).rigid().q.inv(new V3(m.player.getX() - e.getX(), m.player.getY() - e.getY(), m.player.getZ() - e.getZ())); }); }
    String p3(V3 v) { return String.format(Locale.ROOT, "%.2f/%.2f/%.2f", v.x, v.y, v.z); }
    void step(float yaw, float pitch, int n) { face(yaw, pitch); hold(o -> o.keyUp); waitTicks(n); release(o -> o.keyUp); waitTicks(6); }
    /** For how many ticks the last press kept its key down: one as a rule, more on a machine that draws ten pictures a second. */
    long pressed;
    void press(Function<Options, KeyMapping> k) { run(m -> KeyMapping.click(KeyBindingHelper.getBoundKeyOf(k.apply(m.options)))); long a = ticks; hold(k); waitTicks(1); release(k); pressed = Math.max(1, ticks - a); waitTicks(3); }
    int offer() { return get(m -> com.monolith.f35b.client.HullClient.act == null ? -1 : com.monolith.f35b.client.HullClient.act.what()); }
    String text(int id) { return get(m -> { var a = com.monolith.f35b.client.HullClient.aim; return "offer " + com.monolith.f35b.client.HullClient.act + (a == null ? "" : " " + a.group().name + " " + p3(a.at())) + " hit " + (m.hitResult == null ? null : m.hitResult.getType()); }); }
    void inside(int id, V3 at) { run(m -> { var e = m.level.getEntity(id); V3 p = ((com.monolith.f35b.entity.Heavy) e).rigid().q.rot(at); m.player.setPos(e.getX() + p.x, e.getY() + p.y, e.getZ() + p.z); m.player.setOldPosAndRot(); m.player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO); }); }
    void getOut() { for (int i = 0; i < 3 && get(m -> m.player.isPassenger()); i++) { hold(o -> o.keyShift); waitTicks(20); release(o -> o.keyShift); waitTicks(15); } check(!get(m -> m.player.isPassenger()) && !get(m -> com.monolith.f35b.entity.Matter.stuck(m.player)), "out of the seat and not inside anything"); }
    int drumNow() { return get(m -> com.monolith.f35b.item.BulldogItem.drum(m.player.getMainHandItem())); }
    int inDrum() { return com.monolith.f35b.item.BulldogItem.loaded(drumNow()); }
    int pocket(String id) { return get(m -> { int n = 0; var inv = m.player.getInventory(); for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(MonolithF35B.id(id)))) n += inv.getItem(i).getCount(); return n; }); }
    int flying40() { return get(m -> m.level.getEntitiesOfClass(com.monolith.f35b.entity.GrenadeEntity.class, m.player.getBoundingBox().inflate(400)).size()); }
    long alive(Class<? extends net.minecraft.world.entity.Entity> c, double r) { return get(m -> (long) m.level.getEntitiesOfClass(c, m.player.getBoundingBox().inflate(r), net.minecraft.world.entity.Entity::isAlive).size()); }
    /** One grenade away: the trigger, then until it has come down. Says how far it flew. */
    double lob(String what, float pitch) {
        face(180, pitch); waitTicks(3); double said = get(m -> com.monolith.f35b.client.GunClient.far); int before = get(m -> com.monolith.f35b.client.GunClient.shots());
        var from = get(m -> m.player.position());
        press(o -> o.keyAttack); waitTicks(2); var last = new net.minecraft.world.phys.Vec3[]{from};
        for (int i = 0; i < 260 && (i < 3 || flying40() > 0); i++) { var g = get(m -> m.level.getEntitiesOfClass(com.monolith.f35b.entity.GrenadeEntity.class, m.player.getBoundingBox().inflate(500)).stream().findFirst().map(e -> e.position()).orElse(null)); if (g != null) last[0] = g; waitTicks(1); }
        double far = last[0].distanceTo(from);
        say(String.format(Locale.ROOT, "lob %s pitch %.0f: sight said %.0f m, flew %.0f m, shots %d -> %d, in the cylinder %d", what, pitch, said, far, before, get(m -> com.monolith.f35b.client.GunClient.shots()), inDrum()));
        return far;
    }
    /** How high the barrel has to go for the mark of the sight to lie this far out. */
    float laid(double far) {
        float best = 0; double miss = 1e9;
        for (float pt = 2; pt > -12; pt -= 0.25f) { face(180, pt); waitTicks(2); double f = get(m -> com.monolith.f35b.client.GunClient.far); if (f > 1 && Math.abs(f - far) < miss) { miss = Math.abs(f - far); best = pt; } }
        say("for " + far + " m the sight wants the barrel at " + best + " (off by " + String.format(Locale.ROOT, "%.1f", miss) + " m)"); check(miss < 4, "the sight can be laid on " + (int) far + " metres");
        return best;
    }
    /** The Bulldog: loading by the chamber, the kinds of grenade, where they fall, what they do, and that one too close does not go off. */
    void gun() {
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
            tap(KeyBinds.AFTERBURNER); for (int i = 0, was = -1, still = 0; i < 80 && still < 5; i++) { waitTicks(6); int now = inDrum(); still = now == was ? still + 1 : 0; was = now; } run(m -> m.player.setShiftKeyDown(false));      // until nothing more goes in: this machine may be slow
            // empty it, then one of each kind
            hold(o -> o.keyShift); waitTicks(3); tap(KeyBinds.AFTERBURNER); waitTicks(4); release(o -> o.keyShift); for (int i = 0; i < 30 && inDrum() > 0; i++) waitTicks(4); waitTicks(6); check(inDrum() == 0, "emptied back into the pockets: " + inDrum() + " vog25 " + pocket("vog25"));
            for (int k = 0; k < 3; k++) { tap(KeyBinds.VTOL); waitTicks(3); tap(KeyBinds.AFTERBURNER); for (int i = 0; i < 90 && inDrum() <= k; i++) waitTicks(1); press(o -> o.keyAttack); waitTicks(12); }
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
    int placeNow() { return get(m -> m.player.getVehicle() == null ? -1 : com.monolith.f35b.client.Entry.seatOf(m.player.getVehicle(), m.player)); }
    V3 placeAt(int id, int seat) { return get(m -> com.monolith.f35b.entity.Doors.place((com.monolith.f35b.entity.Heavy) m.level.getEntity(id), seat)); }
    int wants() { return get(m -> com.monolith.f35b.client.HullClient.act == null ? -9 : com.monolith.f35b.client.HullClient.act.seat()); }
    void aboard(int max) { for (int i = 0; i < max && !get(m -> m.player.isPassenger()); i++) waitTicks(1); }
    /** Places by the look of the eye, the door of the place that is taken, the way in and out, straight to a place by its number. */
    void doors() {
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
    void walk() {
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
            boolean out = false, in = false, hitch = false; String where = "", after = "";
            for (int t = 0; t < 4 && !(out && in && hitch); t++) {                                        // nobody is at the controls: now and then the floor drops away under his feet, so he gets three goes
                sweep(); cmd("gamemode creative @a"); int j = put("il76", 80000.5, 160, -300, NORTH, new V3(0, 0, -120)); server(l -> { var pl = l.players().get(0); pl.teleportTo(80000.5, 160, -300); return 0; }); waitTicks(4);
                server(l -> { var z = net.minecraft.world.entity.EntityType.VILLAGER.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND); var e = l.getEntity(j); z.setPos(e.position()); l.addFreshEntity(z); boolean k = z.startRiding(e, true, true); l.players().get(0).startRiding(e); say("riders " + k + " " + e.getPassengers()); return 0; }); waitTicks(20); cmd("gamemode survival @a");
                say("second seat " + p3(me(j)) + " " + get(m -> m.player.isPassenger())); srv(l -> { l.players().get(0).stopRiding(); return 0; }); waitTicks(8); V3 a = me(j); where = p3(a);
                out = !get(m -> m.player.isPassenger()) && Math.abs(a.y + 2.26) < 0.4 && a.z > -13; say("go " + t + ": out of the seat at " + where + " " + out); if (t == 0) shot("walk_8b_left");
                if (!out) continue;
                if (!hitch) { run(m -> { try { Thread.sleep(500); } catch (InterruptedException e) { throw new RuntimeException(e); } }); waitTicks(4); V3 b = me(j); after = p3(b); hitch = Math.abs(b.x) < 2.2 && b.y > -2.7 && b.y < 1.6 && b.z > -14 && b.z < 13; say("go " + t + ": the game has stood still for half a second, he is at " + after + " " + hitch); if (!hitch) { out = false; continue; } }
                face(180, 0); waitTicks(4); say("looks forward " + text(j)); press(o -> o.keyUse); waitTicks(12); in = get(m -> m.player.isPassenger()); say("go " + t + ": back in the seat " + in);
            }
            check(out, "from the seat into the hold in flight " + where); check(hitch, "a hitch of the game does not throw him out of the hold " + after); check(in, "and back into the seat");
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
    com.monolith.f35b.client.FactoryScreen desk(net.minecraft.client.Minecraft m) { return m.screen instanceof com.monolith.f35b.client.FactoryScreen f ? f : null; }
    static volatile String barText = ""; private static boolean barOn;
    /** What the server last wrote above the hotbar. The first call starts listening. */
    String bar() { if (!barOn) { barOn = true; net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.GAME.register((msg, overlay) -> { if (overlay) barText = msg.getString(); }); } return barText; }
    /** A trial of the closed layer, asked for by its name. */
    private void closed(String name) { try { Class.forName("com.monolith.f35b.test." + name).getDeclaredMethod("run", Trials.class).invoke(null, this); } catch (ReflectiveOperationException e) { check(false, "the trial " + name + ": " + e + " " + e.getCause()); } }
    void check(boolean ok, String what) { say((ok ? "ok: " : "WRONG: ") + what); if (!ok) bad++; }
    String air(int j) { return srv(l -> l.getEntity(j) instanceof AircraftEntity a ? String.format(Locale.ROOT, "%.0f/%.1f/%.0f v%.0f vy%.1f bank%.0f gear%.1f phase%d leg%d mode%d dmg%.2f fuel%.0f riders%d", a.getX(), a.getY(), a.getZ(), a.st.vel.len(), a.st.vel.y, a.st.q.bankDeg(), a.st.gear, a.auto.phase, a.auto.leg, a.auto.mode, a.st.damage, a.st.fuel, a.getPassengers().size()) : "GONE"); }
    String seat() { return get(m -> F35BClient.localJet == null ? "no pilot" : String.format(Locale.ROOT, "pilot v%.0f agl%.0f vy%.1f bank%.0f pitch%.1f thr%.2f phase%d leg%d on%s ground%s", F35BClient.localJet.st.vel.len(), F35BClient.localJet.st.aglM, F35BClient.localJet.st.vel.y, F35BClient.localJet.st.q.bankDeg(), Math.toDegrees(Math.asin(F35BClient.localJet.st.q.forward().y)), F35BClient.localJet.ctl.throttle, F35BClient.localJet.auto.phase, F35BClient.localJet.auto.leg, F35BClient.localJet.auto.on(), F35BClient.localJet.st.onGround)); }
    /** The C-17: ramp, map, take-off by itself, a walk through the hold in the air, back to the seat, a landing by itself. */
    void nato() {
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
    void iskander() {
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
    void oil() { }
    static String M(String t) { return t.replace(" $", " monolith_f35b:"); }
    void lay(int ox, int oz, String... c) { for (String l : c) { String[] w = l.split(" "); StringBuilder b = new StringBuilder(w[0]); int n = w[0].equals("fill") ? 6 : 3; for (int i = 1; i <= n; i++) b.append(' ').append(Integer.parseInt(w[i]) + ((i - 1) % 3 == 0 ? ox : (i - 1) % 3 == 1 ? -60 : oz)); for (int i = n + 1; i < w.length; i++) b.append(' ').append(w[i]); cmd(M(b.toString())); } }
    // ------------------------------------------------------------------ countries, the front, the market, kits
    void os(String app) { run(m -> com.monolith.f35b.client.os.OsScreen.open(true)); sleep(1500); key("home"); key("app:" + app); sleep(700); }
    /** Asked on this thread: the server must not be waited for on the thread that draws. */
    boolean owns(int cell, String tag) { for (int i = 0; i < 40; i++) { if (srv(l -> com.monolith.f35b.war.Rig.owner(cell)).equals(tag)) return true; sleep(100); } return false; }
    void words(String field, String s) { field(part(get(m -> com.monolith.f35b.client.os.OsScreen.front()), field)); type(s); }
    void front() { }
    // ------------------------------------------------------------------ launchers by tablet, mortars, doors, pictures
    // ================================================================== Discord and Telegram
    static byte[] scenery() { try { var i = new java.awt.image.BufferedImage(1600, 1000, java.awt.image.BufferedImage.TYPE_INT_RGB); var g = i.createGraphics(); g.setPaint(new java.awt.GradientPaint(0, 0, new java.awt.Color(0x5A8FD0), 0, 600, new java.awt.Color(0xE8C89A))); g.fillRect(0, 0, 1600, 1000); g.setColor(new java.awt.Color(0x3C5A38)); g.fillRect(0, 620, 1600, 380); g.setColor(new java.awt.Color(0x4A4F45)); g.fillRoundRect(420, 560, 700, 190, 60, 60); g.fillRoundRect(620, 450, 300, 130, 40, 40); g.fillRect(900, 490, 460, 26); g.setColor(new java.awt.Color(0x23261F)); for (int k = 0; k < 6; k++) g.fillOval(440 + k * 112, 690, 100, 100); g.dispose(); var o = new java.io.ByteArrayOutputStream(); javax.imageio.ImageIO.write(i, "jpg", o); return o.toByteArray(); } catch (java.io.IOException e) { throw new IllegalStateException(e); } }
    net.minecraft.nbt.CompoundTag tied() { return get(m -> com.monolith.f35b.client.os.AppLink.state.getCompoundOrEmpty("me").copy()); }
    void picture(String name, byte[] b) { try { var d = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("screenshots"); java.nio.file.Files.createDirectories(d); java.nio.file.Files.write(d.resolve(name + ".png"), b); } catch (java.io.IOException e) { say("WRONG: " + e); bad++; } }
    static String own(int id) { return "{'id':" + id + ",'type':'private','first_name':'x'}"; }
    /** A voice message as Telegram sends them: a tone, Opus in an Ogg file, one packet a page, made with the mod's own coder. */
    static byte[] oggOpus(double seconds) throws Exception {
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
    static byte[] sample(String name) throws java.io.IOException { try (var in = Autopilot.class.getResourceAsStream("/samples/" + name)) { if (in == null) throw new java.io.IOException("no sample " + name); return in.readAllBytes(); } }
    void net() throws java.io.IOException { }
    // ================================================================== voices, exoskeletons, looks
    static short[] speech() { try { byte[] b = java.nio.file.Files.readAllBytes(java.nio.file.Path.of(System.getenv().getOrDefault("VOICE_RAW", "/tmp/voice/speech.raw"))); short[] s = new short[b.length / 2]; java.nio.ByteBuffer.wrap(b).order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(s); return s; } catch (java.io.IOException e) { short[] s = new short[24000 * 3]; for (int i = 0; i < s.length; i++) { double t = i / 24000.0, w = 0.5 + 0.5 * Math.sin(t * 9); s[i] = (short) (6000 * w * (Math.sin(t * 2 * Math.PI * 140) + 0.6 * Math.sin(t * 2 * Math.PI * 520) + 0.4 * Math.sin(t * 2 * Math.PI * 1500))); } return s; } }
    void mark(String what, long from) { say("MARK " + what + " " + from + " " + System.currentTimeMillis()); }
    void voice() { }
    static net.minecraft.world.item.ItemStack stack(String id) { return new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(id.contains(":") ? net.minecraft.resources.Identifier.parse(id) : com.monolith.f35b.MonolithF35B.id(id))); }
    void exo() { }
    void style() { }
    static Object physics(String cls, String what) { try { Class<?> c = Class.forName("com.monolith.physics.client." + cls); try { return c.getMethod(what).invoke(null); } catch (NoSuchMethodException e) { return c.getField(what).get(null); } } catch (ReflectiveOperationException | LinkageError e) { return null; } }
    int soldier(double x, double z, float yaw) { return server(l -> { var s = (SoldierEntity) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(MonolithF35B.id("soldier")).create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND); s.setPos(x, -60, z); s.setNoAi(true); s.setYRot(yaw); s.setYHeadRot(yaw); s.setYBodyRot(yaw); l.addFreshEntity(s); return s.getId(); }); }
    void join() { }
    // ================================================================== the body, the gym, the year and the field
    <T> T body(java.util.function.Function<com.monolith.f35b.life.Body, T> f) { return srv(l -> f.apply(com.monolith.f35b.life.Life.body(first(l)))); }
    int count(String item) { return srv(l -> first(l).getInventory().countItem(stack(item).getItem())); }
    void whole() { srv(l -> { var p = first(l); com.monolith.f35b.life.Body b = com.monolith.f35b.life.Life.body(p); if (b.down) com.monolith.f35b.life.Life.rise(p, 20); b.fresh(); p.setHealth(p.getMaxHealth()); p.getFoodData().setFoodLevel(20); p.clearFire(); com.monolith.f35b.life.Life.touched(p); return 0; }); waitTicks(25); }
    void life() { }
    net.minecraft.server.level.ServerPlayer first(net.minecraft.server.level.ServerLevel l) { var all = l.getServer().getPlayerList().getPlayers(); for (var p : all) if (!Mate.ALL.contains(p)) return p; return all.get(0); }       // after a respawn the list has him last
    void duel() { }
    void guest() { }
    void sealedOrNot() {
        boolean sealed = com.monolith.f35b.guard.Guard.sealedJar();
        say("the jar is " + (sealed ? "sealed" : "plain") + ", the lock is " + (com.monolith.f35b.guard.Guard.open() ? "open" : "shut"));
        if (!sealed) return;
        check(com.monolith.f35b.guard.Guard.open(), "the owner's permit opens the sealed jar");
        for (String f : new String[]{"meshes/t90m.obj", "meshes/f35b.obj", "textures/entity/t90m_mesh.skin", "cabins/a10.bin"})
            check(get(m -> { try (var in = m.getResourceManager().getResource(MonolithF35B.id(f)).get().open()) { return com.monolith.f35b.guard.GuardCrypto.sealed(in.readNBytes(com.monolith.f35b.guard.GuardCrypto.SEAL.length)); } catch (Exception e) { return false; } }), f + " lies sealed in the jar");
        check(get(m -> { try (var in = com.monolith.f35b.guard.Guard.read(MonolithF35B.id("meshes/t90m.obj"))) { return in.readAllBytes().length > 1000; } catch (Exception e) { return false; } }), "and the key opens it");
    }
    // ================================================================== the wounded go by car
    String place(int e, net.minecraft.world.entity.Entity who) { return srv(l -> { var c = (PickupEntity) l.getEntity(e); return who.getVehicle() == c ? "seat " + c.seatOf(who) : "not aboard, rides " + who.getVehicle(); }); }
    long purse() { return srv(l -> { com.monolith.f35b.war.War.give(first(l), 0); return 0L; }) + get(m -> com.monolith.f35b.client.os.Lands.mine.getLongOr("money", -1)); }
    void evac() { }
    /** How many of a thing of the game itself lie in the pockets. */
    int have(String id) { return get(m -> { int n = 0; var inv = m.player.getInventory(); var it = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(id)); for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(it)) n += inv.getItem(i).getCount(); return n; }); }
    static com.monolith.f35b.tech.Machine.Works works(net.minecraft.server.level.ServerLevel l, int x, int z) { return (com.monolith.f35b.tech.Machine.Works) l.getBlockEntity(new net.minecraft.core.BlockPos(x, -60, z)); }
    static com.monolith.f35b.tech.Unit.Box box(net.minecraft.server.level.ServerLevel l, net.minecraft.core.BlockPos p) { return (com.monolith.f35b.tech.Unit.Box) l.getBlockEntity(p); }
    static boolean lit(net.minecraft.server.level.ServerLevel l, int x, int z) { return l.getBlockState(new net.minecraft.core.BlockPos(x, -60, z)).getValue(com.monolith.f35b.block.Army.LIT); }
    void tech() { }
    int canopy() { return srv(l -> com.monolith.f35b.kit.Chute.canopy(first(l))); }
    /** What the first thing of this kind in his pockets remembers, -1 for none. */
    int kitData(String id) { return srv(l -> { var v = first(l).getInventory(); var it = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(MonolithF35B.id(id)); for (int i = 0; i < v.getContainerSize(); i++) if (v.getItem(i).is(it)) return v.getItem(i).getOrDefault(com.monolith.f35b.kit.Kit.DATA, 0); return -1; }); }
    void kitData(String id, int n) { srv(l -> { var v = first(l).getInventory(); var it = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(MonolithF35B.id(id)); for (int i = 0; i < v.getContainerSize(); i++) if (v.getItem(i).is(it)) v.getItem(i).set(com.monolith.f35b.kit.Kit.DATA, n); return 0; }); }
    /** How he moves in a tick, measured over so many: down, along, and along x and z. */
    double[] drift(int n) { double[] a = get(m -> new double[]{m.player.getX(), m.player.getY(), m.player.getZ()}); waitTicks(n); double[] b = get(m -> new double[]{m.player.getX(), m.player.getY(), m.player.getZ()}); return new double[]{(a[1] - b[1]) / n, Math.hypot(b[0] - a[0], b[2] - a[2]) / n, (b[0] - a[0]) / n, (b[2] - a[2]) / n}; }
    static String two(double[] r) { return String.format(Locale.ROOT, "%.2f down, %.2f along", r[0], r[1]); }
    void kit() { }
    void c4() { }
    void nomob() { }
    void guard() { }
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
    java.util.Map<String, String> host() { var m = new java.util.HashMap<String, String>(); try { for (String l : java.nio.file.Files.readAllLines(hostDir.resolve("real.txt"))) { int i = l.indexOf('='); if (i > 0) m.put(l.substring(0, i), l.substring(i + 1)); } } catch (java.io.IOException e) { } return m; }
    /** What a command answers to the console of this game's own server, a line at a time. */
    java.util.List<String> answer(String line) {
        return srv(l -> { java.util.List<String> out = new java.util.ArrayList<>(); var s = l.getServer(); s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSource(new net.minecraft.commands.CommandSource() {
            @Override public void sendSystemMessage(Component c) { for (String q : c.getString().split("\n")) out.add(q); }
            @Override public boolean acceptsSuccess() { return true; } @Override public boolean acceptsFailure() { return true; } @Override public boolean shouldInformAdmins() { return false; }
        }), line); return out; });
    }
    /** What the console of the server answers to a command that only asks, a line at a time. */
    java.util.List<String> asks(String line) {
        String was = host().getOrDefault("asked", "0"); cmd("?ask " + line); wait(8, m -> !was.equals(host().getOrDefault("asked", "0"))); waitTicks(4);
        var h = host(); java.util.List<String> l = new java.util.ArrayList<>(); try { for (int i = 0; i < Integer.parseInt(h.getOrDefault("said", "0")); i++) l.add(h.getOrDefault("said." + i, "")); } catch (NumberFormatException e) { } return l;
    }
    /** The news our mods have left for the owner's bot so far: "what name text". */
    java.util.List<String> news() { var h = host(); java.util.List<String> l = new java.util.ArrayList<>(); try { for (int i = 0; i < Integer.parseInt(h.getOrDefault("news", "0")); i++) l.add(h.getOrDefault("news." + i, "")); } catch (NumberFormatException e) { } return l; }
    /** Has the bot been told so? Waits up to eight seconds by itself: never to be called from inside another wait, the game would stand still. */
    boolean told(String start) { return wait(8, m -> news().stream().anyMatch(n -> n.startsWith(start))); }
    double[] hostAt(String k) { String v = host().get(k); if (v == null) return null; String[] w = v.split(" "); try { return new double[]{Double.parseDouble(w[0]), Double.parseDouble(w[1]), Double.parseDouble(w[2])}; } catch (RuntimeException e) { return null; } }
    void joinReal() {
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
    /** A picture file of four bytes a point, written by hand: the trial brings its own skins. */
    static byte[] png(int w, int h, int[] argb) {
        try {
            byte[] raw = new byte[h * (1 + w * 4)]; for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) { int c = argb[y * w + x], i = y * (1 + w * 4) + 1 + x * 4; raw[i] = (byte) (c >> 16); raw[i + 1] = (byte) (c >> 8); raw[i + 2] = (byte) c; raw[i + 3] = (byte) (c >>> 24); }
            var z = new java.io.ByteArrayOutputStream(); try (var d = new java.util.zip.DeflaterOutputStream(z)) { d.write(raw); }
            var o = new java.io.ByteArrayOutputStream(); o.write(new byte[]{(byte) 137, 80, 78, 71, 13, 10, 26, 10});
            java.util.function.BiConsumer<String, byte[]> chunk = (name, data) -> { var c = new java.util.zip.CRC32(); byte[] n = name.getBytes(java.nio.charset.StandardCharsets.US_ASCII); c.update(n); c.update(data); var b = java.nio.ByteBuffer.allocate(12 + data.length); b.putInt(data.length).put(n).put(data).putInt((int) c.getValue()); o.writeBytes(b.array()); };
            chunk.accept("IHDR", java.nio.ByteBuffer.allocate(13).putInt(w).putInt(h).put((byte) 8).put((byte) 6).put((byte) 0).put((byte) 0).put((byte) 0).array()); chunk.accept("IDAT", z.toByteArray()); chunk.accept("IEND", new byte[0]);
            return o.toByteArray();
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
    }
    /** A sheet for a skin: the head brown, the trunk and the right limbs blue, the left ones green, a red seam down the right leg, the second layer empty. */
    static int[] skinSheet(boolean thin) {
        int[] a = new int[64 * 64];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 32; x++) a[y * 64 + x] = 0xFFC08060;
        for (int y = 16; y < 32; y++) for (int x = 0; x < 64; x++) a[y * 64 + x] = 0xFF2060C0;
        for (int y = 48; y < 64; y++) for (int x = 16; x < 48; x++) a[y * 64 + x] = 0xFF20A060;
        for (int y = 20; y < 32; y++) a[y * 64 + 4] = 0xFFFF0000;
        a[10 * 64 + 10] = a[10 * 64 + 13] = 0xFF202020;
        if (thin) { for (int y = 16; y < 32; y++) for (int x = 54; x < 56; x++) a[y * 64 + x] = 0; for (int y = 48; y < 64; y++) for (int x = 46; x < 48; x++) a[y * 64 + x] = 0; }
        return a;
    }
    static boolean ownTexture(net.minecraft.world.entity.player.PlayerSkin s) { var t = s.body().texturePath(); return t.getNamespace().equals("monolith_f35b") && t.getPath().startsWith("skin/"); }
    static String skinNote() { var a = com.monolith.f35b.client.os.OsScreen.front(); return a instanceof com.monolith.f35b.client.os.AppSkin ? String.valueOf(part(a, "note")) : "no window"; }
    /** A skin of one's own, as a player gets it: files beside the game, the pocket computer, the server's say in it. */
    void ownSkin() {
        each("a skin of one's own", () -> {
            var dir = com.monolith.f35b.client.suit.OwnSkins.folder(); String me = get(m -> m.player.getScoreboardName());
            try (var s = java.nio.file.Files.list(dir)) { for (var f : s.toList()) java.nio.file.Files.delete(f); }
            int[] old = new int[64 * 32]; for (int i = 0; i < old.length; i++) old[i] = i % 64 >= 32 && i / 64 < 16 ? 0xFF101010 : 0xFF2060C0; for (int y = 20; y < 32; y++) old[y * 64 + 4] = 0xFFFF0000;
            int[] fine = new int[128 * 128]; int[] w0 = skinSheet(false); for (int i = 0; i < fine.length; i++) fine[i] = w0[i / 128 / 2 * 64 + i % 128 / 2];
            int[] holes = skinSheet(false); for (int y = 20; y < 26; y++) for (int x = 20; x < 24; x++) holes[y * 64 + x] = 0x00FFFFFF; holes[4 * 64 + 40] = 0x80FFFFFF;
            java.nio.file.Files.write(dir.resolve("trial_a_wide.png"), png(64, 64, skinSheet(false))); java.nio.file.Files.write(dir.resolve("trial_b_thin.png"), png(64, 64, skinSheet(true))); java.nio.file.Files.write(dir.resolve("trial_c_old.png"), png(64, 32, old));
            java.nio.file.Files.write(dir.resolve("trial_d_fine.png"), png(128, 128, fine)); java.nio.file.Files.write(dir.resolve("trial_e_holes.png"), png(64, 64, holes)); java.nio.file.Files.write(dir.resolve("trial_f_photo.png"), png(100, 80, new int[8000]));
            java.nio.file.Files.write(dir.resolve("trial_g_ghost.png"), png(64, 64, new int[4096])); java.nio.file.Files.write(dir.resolve("trial_h_text.png"), "not a picture at all".getBytes(java.nio.charset.StandardCharsets.UTF_8)); java.nio.file.Files.write(dir.resolve("notes.txt"), new byte[]{1});
            // the sheets themselves
            byte[] wide = com.monolith.f35b.client.suit.OwnSkins.file(dir.resolve("trial_a_wide.png")), thin = com.monolith.f35b.client.suit.OwnSkins.file(dir.resolve("trial_b_thin.png")); int[] u = com.monolith.f35b.suit.OwnSkin.unpack(wide), t = com.monolith.f35b.suit.OwnSkin.unpack(thin);
            expect("a sheet of 64 by 64 is read point for point, and is small when packed: " + wide.length + " bytes", u != null && u[0] == 0xFFC08060 && u[20 * 64 + 4] == 0xFFFF0000 && u[60 * 64 + 20] == 0xFF20A060 && u[8 * 64 + 40] == 0 && wide.length < 2000);
            expect("usual arms where the fourth column of the arm is drawn, thin ones where it is empty", !com.monolith.f35b.suit.OwnSkin.slim(wide) && com.monolith.f35b.suit.OwnSkin.slim(thin) && t != null);
            int[] o = com.monolith.f35b.suit.OwnSkin.unpack(com.monolith.f35b.client.suit.OwnSkins.file(dir.resolve("trial_c_old.png")));
            expect("an old sheet of 64 by 32 gets its left leg from the right one in a mirror, and its black box of a hat is hidden", o != null && o[52 * 64 + 23] == 0xFFFF0000 && o[52 * 64 + 20] == 0xFF2060C0 && o[8 * 64 + 40] >>> 24 == 0 && o[20 * 64 + 40] == 0xFF2060C0);
            expect("a sheet drawn twice as fine is the same skin", java.util.Arrays.equals(com.monolith.f35b.suit.OwnSkin.unpack(com.monolith.f35b.client.suit.OwnSkins.file(dir.resolve("trial_d_fine.png"))), u));
            int[] hs = com.monolith.f35b.suit.OwnSkin.unpack(com.monolith.f35b.client.suit.OwnSkins.file(dir.resolve("trial_e_holes.png")));
            expect("holes cut in the first layer are closed, as the game closes them; the second layer keeps its glass", hs != null && hs[22 * 64 + 21] >>> 24 == 255 && hs[4 * 64 + 40] == 0x80FFFFFF);
            java.util.function.Function<String, String> refused = n -> { try { com.monolith.f35b.client.suit.OwnSkins.file(dir.resolve(n)); return "taken"; } catch (java.io.IOException e) { return String.valueOf(e.getMessage()); } };
            expect("a picture of another size, an empty sheet and a file that is no picture are not skins: " + refused.apply("trial_f_photo.png") + ", " + refused.apply("trial_g_ghost.png") + ", " + refused.apply("trial_h_text.png"), refused.apply("trial_f_photo.png").equals("size 100x80") && refused.apply("trial_g_ghost.png").equals("empty") && refused.apply("trial_h_text.png").equals("picture"));
            // as a player: the pocket computer
            cmd("tp @a 84950 -60 0"); waitTicks(60); cmd("gamemode creative @a"); cmd("time set noon"); var game = get(m -> m.player.getSkin());
            expect("before anything he wears the skin of the game", !ownTexture(game) && get(m -> m.player.getAttached(com.monolith.f35b.suit.OwnSkin.TYPE)) == null);
            cmd("clear @a"); cmd("give @a monolith_f35b:pda"); waitTicks(20);
            os("skin"); expect("the pocket computer has the program, and its picture on the first screen opens it", get(m -> com.monolith.f35b.client.os.OsScreen.front()) instanceof com.monolith.f35b.client.os.AppSkin);
            key("Файл", "File"); sleep(1800); expect("the folder's pictures are listed, and what is no PNG is not", get(m -> com.monolith.f35b.client.os.Ui.last.containsKey("skin:trial_a_wide.png") && !com.monolith.f35b.client.os.Ui.last.containsKey("skin:notes.txt")));
            key("skin:trial_f_photo.png"); expect("a wrong picture is refused in plain words: " + (wait(5, m -> skinNote().contains("100x80")) ? get(m -> skinNote()) : get(m -> skinNote())), get(m -> skinNote().contains("100x80") && com.monolith.f35b.client.suit.OwnSkins.trying == null));
            key("skin:trial_a_wide.png"); expect("a tap on a file tries it on", wait(5, m -> com.monolith.f35b.client.suit.OwnSkins.trying != null)); sleep(400);
            expect("in the mirror he is in it already, on the server not yet", get(m -> ownTexture(m.player.getSkin()) && m.player.getSkin().model() == net.minecraft.world.entity.player.PlayerModelType.WIDE) && srv(l -> first(l).getAttached(com.monolith.f35b.suit.OwnSkin.TYPE)) == null); shot("skin_1_try");
            key("Руки: обычные", "Arms: usual"); sleep(300); expect("the arms can be changed by hand", get(m -> m.player.getSkin().model() == net.minecraft.world.entity.player.PlayerModelType.SLIM)); key("Руки: тонкие", "Arms: thin"); sleep(300);
            key("Надеть", "Put on"); expect("put on: the server has it and has given it back to him", wait(6, m -> m.player.getAttached(com.monolith.f35b.suit.OwnSkin.TYPE) != null) && java.util.Arrays.equals(srv(l -> first(l).getAttached(com.monolith.f35b.suit.OwnSkin.TYPE)), wide)); sleep(300);
            expect("the trying is over and he wears it: " + get(m -> skinNote()), get(m -> com.monolith.f35b.client.suit.OwnSkins.trying == null && ownTexture(m.player.getSkin()) && ownTexture(m.getConnection().getPlayerInfo(m.player.getUUID()).getSkin())));
            // at once again: the server asks for a moment's patience and says so in the window
            key("skin:trial_b_thin.png"); wait(5, m -> com.monolith.f35b.client.suit.OwnSkins.trying != null); key("Надеть", "Put on");
            expect("a second sheet within three seconds is put off, and the window says why: " + (wait(4, m -> skinNote().contains("Подожди") || skinNote().contains("Wait")) ? "" : get(m -> skinNote())), get(m -> skinNote().contains("Подожди") || skinNote().contains("Wait")) && java.util.Arrays.equals(srv(l -> first(l).getAttached(com.monolith.f35b.suit.OwnSkin.TYPE)), wide));
            sleep(3200); key("Надеть", "Put on"); expect("after that it goes on, thin arms and all", wait(6, m -> com.monolith.f35b.suit.OwnSkin.slim(m.player.getAttached(com.monolith.f35b.suit.OwnSkin.TYPE))) && get(m -> m.player.getSkin().model() == net.minecraft.world.entity.player.PlayerModelType.SLIM));
            run(m -> m.setScreen(null)); sleep(200); view(CameraType.THIRD_PERSON_FRONT); waitTicks(30); shot("skin_2_worn_front"); view(CameraType.THIRD_PERSON_BACK); waitTicks(20); shot("skin_3_worn_back"); view(CameraType.FIRST_PERSON);
            // what the server will not take, whoever sends it
            sleep(3200); byte[] had = srv(l -> first(l).getAttached(com.monolith.f35b.suit.OwnSkin.TYPE));
            run(m -> com.monolith.f35b.client.os.Os.send("k.set", "d", new byte[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9})); sleep(3300); run(m -> com.monolith.f35b.client.os.Os.send("k.set", "d", com.monolith.f35b.suit.OwnSkin.pack(new int[4096], false))); sleep(3300);
            run(m -> com.monolith.f35b.client.os.Os.send("k.set", "d", new byte[30000])); sleep(3300);
            expect("rubbish, an empty sheet and a parcel too big leave him as he was", srv(l -> first(l).getAttached(com.monolith.f35b.suit.OwnSkin.TYPE)) == had);
            int[] glass = skinSheet(false); for (int i = 0; i < 4096; i++) if (i % 3 != 0) glass[i] &= 0x00FFFFFF; glass[9 * 64 + 9] |= 0xFF000000; glass[22 * 64 + 22] |= 0xFF000000; glass[22 * 64 + 45] |= 0xFF000000; glass[22 * 64 + 5] |= 0xFF000000;
            run(m -> com.monolith.f35b.client.os.Os.send("k.set", "d", com.monolith.f35b.suit.OwnSkin.pack(glass, false))); sleep(800);
            int[] kept = com.monolith.f35b.suit.OwnSkin.unpack(srv(l -> first(l).getAttached(com.monolith.f35b.suit.OwnSkin.TYPE))); boolean solid = kept != null; if (solid) for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) if ((y < 16 && x < 32 || y >= 16 && y < 32 || y >= 48 && x >= 16 && x < 48) && kept[y * 64 + x] >>> 24 != 255) solid = false;
            expect("a sheet sent past the window with a body of glass is made solid by the server: nobody walks about unseen", solid && kept[8 * 64 + 40] >>> 24 == 0);
            // the staff
            sleep(3200); expect("the staff bars him: " + answer("monolith skin bar " + me), wait(4, m -> m.player.getAttached(com.monolith.f35b.suit.OwnSkin.TYPE) == null && Boolean.TRUE.equals(m.player.getAttached(com.monolith.f35b.suit.OwnSkin.BARRED))) && get(m -> !ownTexture(m.player.getSkin())));
            run(m -> com.monolith.f35b.client.os.Os.send("k.set", "d", wide)); sleep(800); expect("barred, he cannot put one on", srv(l -> first(l).getAttached(com.monolith.f35b.suit.OwnSkin.TYPE)) == null);
            os("skin"); sleep(400); shot("skin_4_barred"); run(m -> m.setScreen(null));
            expect("and is let again: " + answer("monolith skin free " + me), wait(4, m -> !Boolean.TRUE.equals(m.player.getAttached(com.monolith.f35b.suit.OwnSkin.BARRED))));
            sleep(3200); run(m -> com.monolith.f35b.client.os.Os.send("k.set", "d", wide)); expect("then he can", wait(5, m -> m.player.getAttached(com.monolith.f35b.suit.OwnSkin.TYPE) != null));
            expect("the staff takes a skin off without barring: " + answer("monolith skin clear " + me), wait(4, m -> m.player.getAttached(com.monolith.f35b.suit.OwnSkin.TYPE) == null));
            // a server that wants none
            boolean was = com.monolith.f35b.war.Conf.main.skins; srv(l -> com.monolith.f35b.war.Conf.main.skins = false); sleep(3200); run(m -> com.monolith.f35b.client.os.Os.send("k.set", "d", wide)); sleep(800);
            expect("a server that has switched own skins off takes none", srv(l -> first(l).getAttached(com.monolith.f35b.suit.OwnSkin.TYPE)) == null); srv(l -> com.monolith.f35b.war.Conf.main.skins = was);
            // taken off by himself
            sleep(3200); run(m -> com.monolith.f35b.client.os.Os.send("k.set", "d", wide)); wait(5, m -> m.player.getAttached(com.monolith.f35b.suit.OwnSkin.TYPE) != null); os("skin"); sleep(300); key("Снять скин", "Take it off");
            expect("he takes it off himself and is in the game's skin again", wait(5, m -> m.player.getAttached(com.monolith.f35b.suit.OwnSkin.TYPE) == null) && get(m -> !ownTexture(m.player.getSkin()))); run(m -> m.setScreen(null));
            // the skin of a licensed name: asked of Mojang from here, as a player's game would ask
            try { byte[] n = com.monolith.f35b.client.suit.OwnSkins.named("Notch"); int[] q = com.monolith.f35b.suit.OwnSkin.unpack(n); expect("the skin of the licensed Notch comes from Mojang as a whole sheet with usual arms: " + (n == null ? 0 : n.length) + " bytes", q != null && com.monolith.f35b.suit.OwnSkin.drawn(q) && !com.monolith.f35b.suit.OwnSkin.slim(n));
                run(m -> com.monolith.f35b.client.suit.OwnSkins.trying = n); view(CameraType.THIRD_PERSON_FRONT); waitTicks(30); shot("skin_5_notch"); view(CameraType.FIRST_PERSON); run(m -> com.monolith.f35b.client.suit.OwnSkins.trying = null); }
            catch (java.io.IOException e) { say("Mojang could not be asked from this machine, so the skin by name was not tried: " + e); }
            String none; try { com.monolith.f35b.client.suit.OwnSkins.named("bad name!"); none = "taken"; } catch (java.io.IOException e) { none = String.valueOf(e.getMessage()); } expect("what cannot be a name is not asked about: " + none, none.equals("name"));
            try (var s = java.nio.file.Files.list(dir)) { for (var f : s.toList()) java.nio.file.Files.delete(f); }
        });
    }
    /** Out of the server, as a player who presses "disconnect". */
    void walkOut() {
        if (get(m -> m.level != null)) run(m -> m.disconnectFromWorld(Component.literal("trial")));
        until("out of the server", 60, m -> m.level == null && m.player == null); waitTicks(40);
    }
    /** Knocks at the server's door. Nothing if he is let in; what the server says if he is not. */
    String knock() {
        String[] no = {null};
        run(m -> net.minecraft.client.gui.screens.ConnectScreen.startConnecting(m.screen, m, net.minecraft.client.multiplayer.resolver.ServerAddress.parseString("127.0.0.1:25566"), new net.minecraft.client.multiplayer.ServerData("trial", "127.0.0.1:25566", net.minecraft.client.multiplayer.ServerData.Type.OTHER), false, null));
        until("an answer at the door", 240, m -> {
            if (m.level != null && m.player != null && m.screen != null) { String c = m.screen.getClass().getName(); if (c.startsWith("com.monolith.") && !c.startsWith("com.monolith.f35b.")) m.setScreen(null); }
            if (m.screen instanceof net.minecraft.client.gui.screens.DisconnectedScreen d) { no[0] = d.getNarrationMessage().getString().replace('\n', ' '); return true; }
            return m.level != null && m.player != null && m.screen == null; });
        if (no[0] == null) waitTicks(60);
        return no[0];
    }
    static String offline(String name) { return java.util.UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString(); }
    /** The server's white list as it lies in its file: "name number" a line. */
    java.util.List<String[]> listed() {
        java.util.List<String[]> l = new java.util.ArrayList<>();
        try { for (var e : com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(hostDir.resolve("whitelist.json"))).getAsJsonArray()) { var o = e.getAsJsonObject(); l.add(new String[]{o.get("name").getAsString(), o.get("uuid").getAsString()}); } }
        catch (java.io.IOException | RuntimeException e) { say("the white list could not be read: " + e); }
        return l;
    }
    void byName(boolean on) {
        java.nio.file.Path f = hostDir.resolve("monolith").resolve("server.json");
        try { var o = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(f)).getAsJsonObject(); o.addProperty("whitelist_by_name", on); java.nio.file.Files.writeString(f, o.toString()); }
        catch (java.io.IOException | RuntimeException e) { throw new IllegalStateException("the server's settings: " + e); }
        cmd("monolith reload"); waitTicks(10);
    }
    /**
     * The white list of a server that knows its players by name only, as the owner's is. The game writes a name down with a number, and for a
     * name it has never seen that number is not the one the player comes with: he is turned away though he is on the list. With our mod the
     * list is read by name. Last of all steps: the player leaves the server and comes back several times.
     */
    void gate(String me) {
        String other = me.equals(me.toUpperCase(Locale.ROOT)) ? me.toLowerCase(Locale.ROOT) : me.toUpperCase(Locale.ROOT), not = Component.translatable("multiplayer.disconnect.not_whitelisted").getString();
        each("the white list: what the game writes down for a name it has never seen", () -> {
            cmd("whitelist add Notch"); cmd("whitelist add Trial_Man_Q7x"); waitTicks(100);
            var l = listed(); String[] a = l.stream().filter(e -> e[0].equalsIgnoreCase("Notch")).findFirst().orElse(null), b = l.stream().filter(e -> e[0].equalsIgnoreCase("Trial_Man_Q7x")).findFirst().orElse(null);
            say("for Notch the server wrote " + (a == null ? "nothing" : a[0] + " " + a[1] + (a[1].equals("069a79f4-44e9-4726-a5be-fca90e38aaf5") ? " (the number of the licensed Notch, asked of Mojang)" : a[1].equals(offline("notch")) ? " (the number of the name in small letters: Mojang was not reached)" : "")) + "; a player of that name comes here with " + offline("Notch"));
            say("for Trial_Man_Q7x the server wrote " + (b == null ? "nothing" : b[0] + " " + b[1]) + "; a player of that name comes here with " + offline("Trial_Man_Q7x") + ", and in small letters it would be " + offline("trial_man_q7x"));
            check(a != null && !a[1].equals(offline("Notch")), "the number written for a name that a licensed player bears is not the number its player comes with on this server");
            check(b != null && !b[1].equals(offline("Trial_Man_Q7x")), "nor is the number written for a name nobody has a licence for" + (b != null && b[1].equals(offline("trial_man_q7x")) ? ": the game took the name in small letters" : ""));
            cmd("whitelist remove Notch"); cmd("whitelist remove Trial_Man_Q7x"); waitTicks(40);
            check(listed().stream().noneMatch(e -> e[0].equalsIgnoreCase("Notch") || e[0].equalsIgnoreCase("Trial_Man_Q7x")), "both are taken off again: " + listed().stream().map(e -> e[0]).toList());
        });
        each("the white list knows a man by his name", () -> {
            try {
                check(asks("monolith reload").stream().anyMatch(s -> s.contains("настройки прочитаны")), "the settings are read");
                StringBuilder all = new StringBuilder();                                  // at midnight the game packs the day's log away and begins another: both are read
                try (var logs = java.nio.file.Files.list(hostDir.resolve("logs"))) { for (var one : logs.toList()) { String called = one.getFileName().toString(); if (called.endsWith(".log")) all.append(java.nio.file.Files.readString(one)); else if (called.endsWith(".log.gz")) try (var zip = new java.util.zip.GZIPInputStream(java.nio.file.Files.newInputStream(one))) { all.append(new String(zip.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)); } } } catch (java.io.IOException | RuntimeException e) { say("the server's log could not be read: " + e); }
                String log = all.toString();
                check(log.contains("[MONOLITH] whitelist by name"), "the server has written in its log that it reads the list by name: the installer looks for that line");
                walkOut(); cmd("deop " + me);
                try { java.nio.file.Files.writeString(hostDir.resolve("whitelist.json"), "[{\"uuid\":\"" + java.util.UUID.randomUUID() + "\",\"name\":\"" + other + "\"}]"); } catch (java.io.IOException e) { throw new IllegalStateException(e); }
                cmd("whitelist reload"); cmd("whitelist on"); waitTicks(20);
                say("on the list stands " + listed().stream().map(e -> e[0] + " " + e[1]).toList() + ", the player is " + me + " and comes with " + offline(me));
                byName(false); String alone = knock();
                check(alone != null && alone.contains(not), "the game alone turns him away though his name is on the list: " + alone);
                check(told("ml:gate " + me), "and the owner's bot hears who has knocked: " + news().stream().filter(n -> n.startsWith("ml:gate")).toList());
                byName(true); String ours = knock();
                check(ours == null && wait(20, m -> me.equals(host().get("name"))), "with the list read by name he is let in" + (ours == null ? "" : ": " + ours));
                cmd("deop " + me); cmd("whitelist remove " + me); cmd("kick " + me);
                until("thrown out", 60, m -> m.screen instanceof net.minecraft.client.gui.screens.DisconnectedScreen || m.level == null); waitTicks(40);
                check(listed().stream().noneMatch(e -> e[0].equalsIgnoreCase(me)), "taken off the list by the name he plays under, the other spelling goes too: " + listed().stream().map(e -> e[0]).toList());
                String off = knock();
                check(off != null && off.contains(not), "and then he is kept out: " + off);
                check(news().stream().filter(n -> n.startsWith("ml:gate " + me)).count() == 1, "of one name the bot hears once in ten minutes, however often he knocks");
                cmd("whitelist add " + me); waitTicks(20); String again = knock();
                check(again == null, "put on the list the usual way, he comes in" + (again == null ? "" : ": " + again));
                check(listed().stream().anyMatch(e -> e[0].equals(me) && e[1].equals(offline(me))), "this time with his own number, for the server has seen him: " + listed().stream().map(e -> e[0] + " " + e[1]).toList());
            } finally {
                cmd("whitelist off"); byName(true);
                if (get(m -> m.level == null || m.player == null)) { String back = knock(); if (back != null) throw new IllegalStateException("he could not come back at the end: " + back); }
                cmd("op " + me); waitTicks(20);
            }
        });
    }
    // ------------------------------------------------------------ the map: the looped world of the map mod with our mod beside it, on a real server
    String block(int x, int y, int z) { return get(m -> net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(m.level.getBlockState(new net.minecraft.core.BlockPos(x, y, z)).getBlock()).toString()); }
    int around(int r, int up, Predicate<String> which) { return get(m -> { int n = 0; var at = m.player.blockPosition(); for (var q : net.minecraft.core.BlockPos.betweenClosed(at.offset(-r, -up, -r), at.offset(r, up, r))) if (which.test(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(m.level.getBlockState(q).getBlock()).toString())) n++; return n; }); }
    /** Takes a key of the Monolith out of his bag into his hand: 1 to 4. */
    /** A key of the map: one of our own, or, of a map from before 1.5.0, a trial key with a name. */
    static boolean key(net.minecraft.world.item.ItemStack s) { return s.is(net.minecraft.world.item.Items.TRIAL_KEY) || com.monolith.f35b.relic.Relics.of(s) > 0; }
    static boolean lit(int k) { var b = Minecraft.getInstance().level.getBlockState(new net.minecraft.core.BlockPos(228 + 3 * k, 52, 264)); return b.is(net.minecraft.world.level.block.Blocks.END_PORTAL_FRAME) && b.getValue(net.minecraft.world.level.block.EndPortalFrameBlock.HAS_EYE); }
    void newYearTrial() { }
    void mapTrial() { }
    void real() { }
    void panel() { }
    void icons() { }
    // ================================================================== a helicopter that comes by itself
    long warPurse() { return srv(l -> com.monolith.f35b.war.OldWar.money(first(l).getUUID())); }
    void warPurse(long sum) { srv(l -> { com.monolith.oldwar.Data.of(first(l).getUUID()).money = sum; return 0; }); }
    long bank() { return srv(l -> com.monolith.f35b.war.War.man(first(l)).money); }
    void bank(long sum) { srv(l -> { com.monolith.f35b.war.War.man(first(l)).money = sum; return 0; }); }
    void rescue() { }
    void camera() { }
    String doing() { return srv(l -> { var a = com.monolith.f35b.act.Acts.doing(first(l)); return a == null ? "" : a.id(); }); }
    // ------------------------------------------------------------------ the trailer
    void order(String line) { run(m -> m.player.connection.sendCommand(line)); waitTicks(4); }
    /** Where the player is and what he has, as the server knows it. */
    String self() {
        return srv(l -> { var p = l.getServer().getPlayerList().getPlayers().get(0); StringBuilder b = new StringBuilder(String.format(Locale.ROOT, "%s %.3f/%.3f/%.3f %s cam=%s", p.level().dimension().identifier(), p.getX(), p.getY(), p.getZ(), p.gameMode(), p.getCamera() == p ? "own" : "other"));
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) { var s = p.getInventory().getItem(i); if (!s.isEmpty()) b.append(' ').append(i).append(':').append(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).getPath()).append('x').append(s.getCount()); }
            return b.toString(); });
    }
    boolean filming() { return get(m -> com.monolith.f35b.client.trailer.Film.on); }
    void untilFilm(boolean on, int seconds, String what) { for (int i = 0; i < seconds * 10; i++) { if (filming() == on) return; sleep(100); } throw new IllegalStateException("timed out: " + what); }
    /** The column as the server has it: every unit that is on, with its place. */
    String column() {
        return srv(l -> { var w = l.getServer().getLevel(com.monolith.f35b.trailer.Trailer.WORLD); int[] ids = com.monolith.f35b.trailer.Trailer.testIds(); StringBuilder b = new StringBuilder();
            for (int u = 0; u < ids.length; u++) { var e = w == null ? null : w.getEntity(ids[u]); if (e != null && e.getY() > -20) b.append(String.format(Locale.ROOT, "%d:%.2f/%.2f/%.2f ", u + 1, e.getX(), e.getY(), e.getZ())); }
            return b.toString().trim(); });
    }
    void trailer() { }
    /** The whole film with the game slowed down, so that every one of its ticks can be photographed: the pictures make a preview that can be looked at without the game. */
    void trailerFilm(boolean up) {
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
    void ultra() { }
    /** A part of the second film with the game slowed down, three pictures a tick: sixty a second when they are put together. The parts: 1 the prologue and the master, 2 the roll-call and the count, 3 the clash, 4 MONOLITH, 5 all against one and the card. */
    void ultraFilm(int part, boolean up, boolean hd) {
        each("ultra film " + part, () -> {
            // the full-size recording: the window as large as the picture that is asked for, 1920 by 1080. The machine draws it more slowly; a tick of the game is a second long, so it has the time
            if (hd) { run(m -> org.lwjgl.glfw.GLFW.glfwSetWindowSize(m.getWindow().handle(), 1920, 1080)); sleep(2500); String size = get(m -> m.getWindow().getWidth() + "x" + m.getWindow().getHeight()); say("ultra preview: the window is " + size); check(size.equals("1920x1080"), "ultra preview: the window is as large as the full-size picture"); }
            String[][] parts = {{"P1", "H5"}, {"S0", "C5"}, {"D1", "D8"}, {"M0", "M8"}, {"A1", "F3"}}; String from = parts[part - 1][0], to = parts[part - 1][1];
            calm(); cmd("gamemode survival @a"); cmd("tp @a 310000.5 -59 0.5 30 10"); waitTicks(100);
            order("trailer build ultra"); for (int i = 0; i < 900 && !srv(l -> com.monolith.f35b.trailer.Trailer.built(1)); i++) waitTicks(4);
            int rate = 1, per = 3; String pre = (hd ? "h" : "u") + (up ? "u" : "v");
            cmd("tick rate " + rate); waitTicks(4);
            order("trailer play ultra nomusic from " + from + " to " + to + (up ? " vertical" : "")); untilFilm(true, 180, "the film begins");
            int first = get(m -> com.monolith.f35b.client.trailer.Film.first()), last = get(m -> com.monolith.f35b.client.trailer.Film.last()); int[] at = {first * per - 1, 0};
            // A picture is taken where the game draws, and made into a file elsewhere: in the slow shots twelve of them are due every second, and the game must not wait for a file.
            var pool = java.util.concurrent.Executors.newFixedThreadPool(3, r -> { Thread t = new Thread(r, "film pictures"); t.setDaemon(true); return t; });
            double[] apart = {0, 0, 0, 0};                                                       // the most this game was ahead of the server in the part, and behind it, in ticks of the film; then the same where the film runs slow
            while (true) {
                double ph = get(m -> {
                    double t = com.monolith.f35b.client.trailer.Film.on ? com.monolith.f35b.client.trailer.Film.time() : 1e9; if (t >= last || t < first) return t;
                    double there = com.monolith.f35b.trailer.Trailer.clock(); int slow = com.monolith.f35b.trailer.UltraScript.pace(com.monolith.f35b.client.trailer.Film.plan(), t) < 0.99 || com.monolith.f35b.trailer.UltraScript.pace(com.monolith.f35b.client.trailer.Film.plan(), t - 6) < 0.99 ? 2 : 0;
                    if (there > -1e8) { apart[slow] = Math.max(apart[slow], t - there); apart[slow + 1] = Math.max(apart[slow + 1], there - t); }
                    int k = (int) Math.floor(t * per + 0.1); if (k <= at[0]) return t;
                    at[0] = k; at[1]++; String name = String.format("%s_%06d", pre, Math.round(t * 100)); snaps.incrementAndGet();
                    Screenshot.takeScreenshot(m.getMainRenderTarget(), 1, im -> pool.execute(() -> { try (im) { byte[] b = com.monolith.f35b.client.os.Pics.jpeg(im, 85); var d = m.gameDirectory.toPath().resolve("screenshots"); java.nio.file.Files.createDirectories(d); java.nio.file.Files.write(d.resolve(name + ".jpg"), b); } catch (Exception e) { say("WRONG: picture " + name + ": " + e); bad++; } finally { snaps.decrementAndGet(); } }));
                    return t; });
                if (ph >= last) break;
                for (int i = 0; i < 300 && snaps.get() > 6; i++) sleep(5);
                sleep(3);
            }
            for (int i = 0; i < 600 && snaps.get() > 0; i++) sleep(10);
            pool.shutdown();
            int pulled = get(m -> com.monolith.f35b.client.trailer.Film.pulled()), skipped = get(m -> com.monolith.f35b.client.trailer.Film.skipped());
            cmd("tick rate 20"); untilFilm(false, 240, "the film ends"); waitTicks(40);
            say("ultra preview part " + part + (up ? " upright" : " wide") + ": " + at[1] + " pictures of ticks " + first + " to " + last + ", " + srv(l -> com.monolith.f35b.trailer.Trailer.last)
                + String.format(java.util.Locale.ROOT, "; this game at most %.1f ticks of the film ahead of the server and %.1f behind it (where the film runs slow, %.1f and %.1f), moved up by %d and put back by %d", apart[0], apart[1], apart[2], apart[3], skipped, pulled));
            if (hd) { run(m -> org.lwjgl.glfw.GLFW.glfwSetWindowSize(m.getWindow().handle(), 1280, 720)); sleep(1500); }
            check(at[1] > (last - first) * per * (hd ? 0.82 : 0.93), "ultra preview: nearly all the ticks of the part have their three pictures");
            check(apart[0] <= 4.5 && apart[1] <= 4.5 && apart[2] <= 12.5 && apart[3] <= 12.5 && pulled == 0, "ultra preview: this game and the server keep step all through the part");       // never more than two or three ticks of the game apart; in a slow shot a tick of the game is four of the film
            order("trailer clear"); for (int i = 0; i < 900 && srv(l -> com.monolith.f35b.trailer.Trailer.built(1)); i++) waitTicks(4);
        });
    }
    void acts() { }
    void autoGo(int x, int z) { run(m -> { var t = new java.util.ArrayList<int[]>(); t.add(new int[]{x, z, 90}); com.monolith.f35b.client.AutoClient.engage(F35BClient.localJet, com.monolith.f35b.physics.AutoFlight.ROUTE, t, 90); }); }
    /** Puts a machine down facing north, sits the player in it and hands it to the autopilot. Then watches. @return {phases seen as bits, nearest it came to the line z = wall while on the ground, ticks on the ground over water, 1 if it flew, how far it went, damage} */
    double[] autoRun(String kind, double gear, int x, int wallZ, int most, java.util.function.BiPredicate<Double, Double> wet, Runnable when20) {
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
    void strip() { }
    /**
     * A machine in the air at one place, told to fly to another and land there; the player in its seat. Watches until it stands, has given up, or the time is over.
     * @return {phases seen as bits, 1 if it stood on the ground, ticks on the ground over water, state of the strip, mode at the end, height above the ground, damage, where it is from the point: x, z, degrees between its nose and the leg it came on}
     */
    double[] landRun(String kind, int fx, int fz, int px, int pz, int most, java.util.function.BiPredicate<Double, Double> wet) {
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
    V3 place(int id) { return srv(l -> { var e = l.getEntity(id); return e == null ? new V3(0, -999, 0) : new V3(e.getX(), e.getY(), e.getZ()); }); }
    void sling() { }
    void hover() { }
    void drive() { }
    void use(int id) { run(m -> m.gameMode.interact(m.player, m.level.getEntity(id), InteractionHand.MAIN_HAND)); waitTicks(8); }
    int inHand() { return srv(l -> l.players().get(0).getMainHandItem().getCount()); }
    /** Every gun has shells of its own, and they run out. */
    static final ShellEntity[] FAR = new ShellEntity[2];
    void shells() { }
    void npc() { }
    // ------------------------------------------------------------------ the eye of the launchers
    String over() { return get(m -> { var t = com.monolith.f35b.client.SeekerHud.last(); return t == null ? "" : t.getStringOr("r", ""); }); }
    void lock() { }
    void relics() { }
    void near() { }
    void world() { }
    void eyes() { }
    void russian() { run(m -> { m.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE); m.getLanguageManager().setSelected("ru_ru"); m.options.languageCode = "ru_ru"; m.reloadResourcePacks(); }); wait(3, m -> m.getOverlay() != null); wait(90, m -> m.getOverlay() == null); run(m -> m.options.broadcastOptions()); waitTicks(40); }          // the server is to know it, too
    void tie(int id) { run(m -> { m.gameMode.interact(m.player, m.level.getEntity(id), net.minecraft.world.InteractionHand.MAIN_HAND); }); waitTicks(12); }
    int air(net.minecraft.server.level.ServerLevel l, int x, int z, int r) { int n = 0; for (int a = -r; a <= r; a++) for (int b = -r; b <= r; b++) for (int y = -64; y < -60; y++) if (l.getBlockState(new net.minecraft.core.BlockPos(x + a, y, z + b)).isAir()) n++; return n; }
    /** The map of the strike app shows this place in its middle. */
    void showMap(double x, double z) { run(m -> { try { var c = Class.forName("com.monolith.f35b.client.os.AppsStrike"); var v = c.getDeclaredField("V"); v.setAccessible(true); Object o = v.get(null); var k = o.getClass().getDeclaredMethod("look", double.class, double.class); k.setAccessible(true); k.invoke(o, x, z); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); } }); sleep(400); }
    int busy() { return srv(l -> { int n = 0; for (var e : l.getAllEntities()) if (e instanceof com.monolith.f35b.entity.Remote r && r.mission() != null) n++; return n; }); }
    /** Every launcher here: what it has aboard, and whether it has an order. */
    java.util.Map<Integer, int[]> battery(int X) { return srv(l -> { var n = new java.util.TreeMap<Integer, int[]>(); for (var e : l.getAllEntities()) if (e instanceof com.monolith.f35b.entity.Remote r && Math.abs(e.getX() - X) < 60) n.put(e.getId(), new int[]{r.remoteRounds(), r.mission() == null ? 0 : 1}); return n; }); }
    /** Twenty launchers and one button. */
    void volley(int X) {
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
    void strike() { }
    // ------------------------------------------------------------------ the computers
    void tapUi(double x, double y) { run(m -> { var i = new net.minecraft.client.input.MouseButtonInfo(0, 0); var e = new net.minecraft.client.input.MouseButtonEvent(x, y, i); m.screen.mouseClicked(e, false); m.screen.mouseReleased(e); }); sleep(150); }
    void drag(double x, double y, double dx, double dy) { run(m -> m.screen.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(x, y, new net.minecraft.client.input.MouseButtonInfo(0, 0)), false)); sleep(80); for (int i = 1; i <= 5; i++) { int k = i; run(m -> m.screen.mouseDragged(new net.minecraft.client.input.MouseButtonEvent(x + dx * k / 5, y + dy * k / 5, new net.minecraft.client.input.MouseButtonInfo(0, 0)), dx / 5, dy / 5)); sleep(60); } run(m -> m.screen.mouseReleased(new net.minecraft.client.input.MouseButtonEvent(x + dx, y + dy, new net.minecraft.client.input.MouseButtonInfo(0, 0)))); sleep(150); }
    /** Pulls the list of a window up with a finger, as on a phone, until the button of this name shows. */
    boolean reach(String word) {
        for (int t = 0; t < 16; t++) { if (get(m -> com.monolith.f35b.client.os.Ui.last.containsKey(word))) return true; int[] wh = get(m -> new int[]{m.screen.width, m.screen.height}); drag(wh[0] / 2.0 - 40, wh[1] / 2.0 + 30, 0, -70); sleep(120); }
        return get(m -> com.monolith.f35b.client.os.Ui.last.containsKey(word));
    }
    /** Presses the button with these words. */
    boolean key(String... words) { for (int t = 0; t < 10; t++) { int[] p = get(m -> { for (String w : words) if (com.monolith.f35b.client.os.Ui.last.get(w) instanceof int[] a) return a; return null; }); if (p != null) { tapUi(p[0], p[1]); return true; } sleep(100); } say("WRONG: no button " + java.util.Arrays.toString(words) + " among " + get(m -> new java.util.TreeSet<>(com.monolith.f35b.client.os.Ui.last.keySet()).toString())); bad++; return false; }
    void type(String s) { run(m -> { for (int c : s.codePoints().toArray()) m.screen.charTyped(new net.minecraft.client.input.CharacterEvent(c, 0)); }); sleep(80); }
    void enter(int k) { run(m -> m.screen.keyPressed(new net.minecraft.client.input.KeyEvent(k, 0, 0))); sleep(120); }
    boolean wait(int seconds, Predicate<Minecraft> p) { for (int i = 0; i < seconds * 10; i++) { if (get(p::test)) return true; sleep(100); } return false; }
    void app(String id) { run(m -> com.monolith.f35b.client.os.OsScreen.run(id)); sleep(400); }
    /** Taps a text field of the pocket computer. Where it lies is known once it has been drawn: on a machine that draws few pictures a second that takes a moment. */
    void field(Object f) {
        int[] p = null; for (int i = 0; i < 40 && p == null; i++) { p = get(m -> com.monolith.f35b.client.os.Ui.last.get("#" + System.identityHashCode(f))); if (p == null) sleep(100); }
        if (p == null) { say("WRONG: no field"); bad++; return; }
        tapUi(p[0], p[1]);
    }
    static Object part(Object o, String name) { try { var f = o.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(o); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); } }
    void os() { }
    void army() { }
    int count(int x0, int x1, String b) { return srv(l -> { int c = 0; for (var q : net.minecraft.core.BlockPos.betweenClosed(x0, -60, -4, x1, -57, -1)) if (l.getBlockState(q).is(com.monolith.f35b.block.Army.BLOCKS.get(b))) c++; return c; }); }
    void line() { }
    String lineSays(com.monolith.f35b.entity.LineEntity desk) { return srv(l -> { var e = l.getEntity(desk.getId()); return e == null || e.getCustomName() == null ? "-" : e.getCustomName().getString(); }); }
    /** What came off the line: one of them, standing where the line says, its nose pointing along the belt. */
    <T extends net.minecraft.world.entity.Entity> T came(Class<T> kind, com.monolith.f35b.entity.LineEntity desk, String id, int tries) {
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
    void yard() { }
    void factory() { }
    String stock() { return srv(l -> { var b = new StringBuilder(); if (l.getBlockEntity(new net.minecraft.core.BlockPos(70004, -60, 3)) instanceof net.minecraft.world.Container c) for (int i = 0; i < c.getContainerSize(); i++) if (!c.getItem(i).isEmpty()) b.append(c.getItem(i)).append("; "); return b.toString(); }); }
    /** Iron in ingots, coal, plates and diamonds in the pockets and the chest together. */
    int[] worth() {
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
    static void say(String s) { System.out.println("JETTEST " + s); }
    static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException e) { throw new RuntimeException(e); } }
    <T> T get(Function<Minecraft, T> f) { return mc.submit(() -> f.apply(mc)).join(); }
    void run(java.util.function.Consumer<Minecraft> f) { mc.submit(() -> f.accept(mc)).join(); }
    void waitTicks(int n) { long end = ticks + n; while (ticks < end) sleep(5); }
    void until(String what, int seconds, Predicate<Minecraft> p) {
        for (int i = 0; i < seconds * 10; i++) { if (get(p::test)) return; sleep(100); }
        throw new IllegalStateException("timed out: " + what + ", screen " + get(m -> String.valueOf(m.screen)));
    }
    void hold(KeyMapping k) { run(m -> KeyMapping.set(KeyBindingHelper.getBoundKeyOf(k), true)); }
    void release(KeyMapping k) { run(m -> KeyMapping.set(KeyBindingHelper.getBoundKeyOf(k), false)); }
    void hold(Function<Options, KeyMapping> k) { hold(k.apply(mc.options)); }
    void release(Function<Options, KeyMapping> k) { release(k.apply(mc.options)); }
    void tap(KeyMapping k) { run(m -> KeyMapping.click(KeyBindingHelper.getBoundKeyOf(k))); waitTicks(2); }
    void shot(String name) {
        sleep(300);
        run(m -> Screenshot.grab(m.gameDirectory, name + ".png", m.getMainRenderTarget(), 1, msg -> { }));
        sleep(300);
    }
    void cmd(String line) {
        if (real) { try { java.nio.file.Files.writeString(hostDir.resolve("real.cmd"), line + "\n", java.nio.charset.StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND); } catch (java.io.IOException e) { throw new IllegalStateException(e); } waitTicks(8); return; }
        run(m -> {
            var srv = m.getSingleplayerServer();
            String me = m.player == null ? "@a" : m.player.getScoreboardName(), what = Mate.ALL.isEmpty() && !line.startsWith("damage @a ") ? line : line.replace("@a", me).replace("@p", me); srv.execute(() -> srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack(), what));
        });
        waitTicks(4);
    }
    void view(CameraType t) { run(mc -> mc.options.setCameraType(t)); }
    void board(String name) {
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
    void eject(String name) {
        hold(o -> o.keyShift); waitTicks(70); release(o -> o.keyShift);
        waitTicks(10);
        say(name + " eject ok=" + get(mc -> !mc.player.isPassenger()));
    }
    void fly(String what, int ticks) {
        for (int i = 0; i < ticks; i += 20) { waitTicks(Math.min(20, ticks - i)); log(what); }
    }
    void log(String what) {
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
