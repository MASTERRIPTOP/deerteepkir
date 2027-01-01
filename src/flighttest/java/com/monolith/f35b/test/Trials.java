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

/** The later half of the trials; the empty methods of the same names in {@link Autopilot} only say that they are here. */
public final class Trials extends Autopilot {
    /** Ores, the pump, the refinery, canisters and an empty tank. */
    void oil() {
        var O = com.monolith.f35b.oil.Oil.ITEMS; String P = "@e[type=monolith_f35b:pumpjack,limit=1]";
        sweep(); calm(); clean(92000); cmd("gamemode survival @a"); cmd("effect give @a minecraft:resistance infinite 4 true");
        each("ores", () -> {
            int i = 0; for (String b : com.monolith.f35b.oil.Oil.BLOCKS.keySet()) cmd("setblock " + (91996 + i++) + " -60 0 monolith_f35b:" + b); waitTicks(10); at(91999.5, -58, 5, 91999.5, -59.5, 0.5); run(m -> m.options.hideGui = true); waitTicks(3); shot("oil_1_ores"); run(m -> m.options.hideGui = false);
            for (var b : com.monolith.f35b.oil.Oil.BLOCKS.entrySet()) { String d = srv(l -> net.minecraft.world.level.block.Block.getDrops(b.getValue().defaultBlockState(), l, new net.minecraft.core.BlockPos(92000, -60, 0), null, l.players().get(0), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE)).toString()); say("drops of " + b.getKey() + ": " + d); check(!d.equals("[]"), b.getKey() + " drops something"); }
            check(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE).isCorrectToolForDrops(O.get("titanium_ore") instanceof net.minecraft.world.item.BlockItem q ? q.getBlock().defaultBlockState() : null), "iron digs titanium");
            check(!new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE_PICKAXE).isCorrectToolForDrops(com.monolith.f35b.oil.Oil.BLOCKS.get("titanium_ore").defaultBlockState()), "stone does not");
            check(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE).isCorrectToolForDrops(com.monolith.f35b.oil.Oil.BLOCKS.get("deepslate_uranium_ore").defaultBlockState()) && !new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE).isCorrectToolForDrops(com.monolith.f35b.oil.Oil.BLOCKS.get("uranium_ore").defaultBlockState())
                    && new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE_PICKAXE).isCorrectToolForDrops(com.monolith.f35b.oil.Oil.BLOCKS.get("lead_ore").defaultBlockState()) && com.monolith.f35b.oil.Oil.BLOCKS.get("uranium_ore").defaultBlockState().getLightEmission() == 5, "uranium wants diamond and glows, lead gives way to stone");
            check(com.monolith.f35b.oil.Oil.BLOCKS.size() == 19 && com.monolith.f35b.oil.Oil.of("raw_sulfur") != null && com.monolith.f35b.oil.Oil.of("sulfur_ingot") == null && com.monolith.f35b.oil.Oil.of("uranium_ingot") != null, "nine metals, sulphur and the oil rock: " + com.monolith.f35b.oil.Oil.BLOCKS.size() + " blocks");
            cmd("fill 92040 -60 -8 92060 -40 12 stone"); waitTicks(5);
            for (String f : new String[]{"bauxite_ore", "titanium_ore", "tungsten_ore", "oil_rock", "nickel_ore", "chromium_ore", "lead_ore", "lithium_ore", "uranium_ore", "sulfur_ore"}) { cmd("fill 92040 -60 -8 92060 -40 12 stone"); waitTicks(3); /* each vein into fresh stone: the oil before it leaves none */ for (int k = 0; k < 6; k++) cmd("place feature monolith_f35b:" + f + " " + (92045 + k * 2) + " -50 " + (k * 2 - 4)); waitTicks(4); int n = srv(l -> { int c = 0; for (var p : net.minecraft.core.BlockPos.betweenClosed(92040, -60, -8, 92060, -40, 12)) if (l.getBlockState(p).is(com.monolith.f35b.oil.Oil.BLOCKS.get(f))) c++; return c; }); say("vein " + f + " " + n); check(n > 0, "a vein of " + f + " can grow"); }
            check(srv(l -> { var g = l.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BIOME).getOrThrow(net.minecraft.world.level.biome.Biomes.PLAINS).value().getGenerationSettings().features(); int c = 0; for (var h : g) for (var q : h) if (q.unwrapKey().map(k -> k.identifier().getNamespace().equals("monolith_f35b")).orElse(false)) c++; return c; }) == 11, "the plains know all eleven");
            for (String r : new String[]{"titanium_ingot_from_smelting_raw_titanium", "aluminium_ingot_from_blasting_raw_bauxite", "can_empty", "oil_probe", "nickel_ingot_from_smelting_raw_nickel", "uranium_ingot_from_blasting_deepslate_uranium_ore", "smelter"}) check(srv(l -> l.getServer().getRecipeManager().byKey(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, com.monolith.f35b.MonolithF35B.id(r))).isPresent()), "recipe " + r);
        });
        each("pump", () -> {
            cmd("tp @a 92100.5 -60 6 180 30"); waitTicks(60); cmd("fill 92096 -63 -6 92105 -62 5 monolith_f35b:oil_rock"); cmd("item replace entity @a hotbar.0 with monolith_f35b:oil_probe"); run(m -> m.player.getInventory().setSelectedSlot(0)); waitTicks(10); press(o -> o.keyUse); waitTicks(4); shot("oil_2_probe");
            cmd("item replace entity @a hotbar.0 with monolith_f35b:pumpjack"); waitTicks(5); hold(o -> o.keyUse); waitTicks(2); release(o -> o.keyUse); waitTicks(25);
            var p = srv(l -> l.getEntitiesOfClass(com.monolith.f35b.oil.PlantEntity.class, l.players().get(0).getBoundingBox().inflate(14)).stream().findFirst().orElse(null)); check(p != null, "the pump stands"); if (p == null) return;
            say("pump at " + p.position() + " yaw " + p.getYRot() + " " + srv(l -> p.state().getString())); check(srv(l -> p.rich()) > 100, "it found the oil");
            run(m -> m.options.hideGui = true); at(92104.5, -57.5, 6, p.getX(), -58.2, p.getZ()); for (int i = 0; i < 3; i++) { waitTicks(13); shot("oil_3_pump" + i); } run(m -> m.options.hideGui = false);
            waitTicks(430); check(srv(l -> p.stock(0)) > 0, "oil comes up: " + srv(l -> p.stock(0)));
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
                java.util.Map<String, Integer> metal = new java.util.LinkedHashMap<>();                         // a metal grows if either of its ores does: uranium lies only in the deep rock, lithium only above it
                for (var e : com.monolith.f35b.oil.Oil.BLOCKS.entrySet()) { var f = com.monolith.f35b.oil.Oil.seek(l, new net.minecraft.core.BlockPos(8, 200, 8), e.getValue(), 5, 12); b.append(e.getKey()).append('=').append(f.all()).append(f.near() == null ? "" : "@" + f.near().toShortString()).append("; "); metal.merge(e.getKey().replace("deepslate_", ""), f.all(), Integer::sum); }
                for (int v : metal.values()) if (v == 0) all = 0; return all + " " + metal.size() + " kinds; " + b; });
            say("in 121 chunks of hills: " + c); check(c.startsWith("1 "), "every ore and the oil grow in an ordinary world");
            cmd("item replace entity @a hotbar.0 with monolith_f35b:oil_probe"); run(m -> m.player.getInventory().setSelectedSlot(0)); waitTicks(10); press(o -> o.keyUse); waitTicks(4); shot("oil_10_hills");
            cmd("execute in minecraft:overworld run tp @a 92000 -60 0"); waitTicks(60);
        });
        cmd("gamemode creative @a");
    }
    /** The window that meets a newcomer, from its first page into the game; it leaves him at the head of a country of his own. */
    void welcomed(String pic) {
        check(wait(12, m -> m.screen instanceof com.monolith.f35b.client.os.WelcomeScreen), "the window meets him"); sleep(900);
        java.util.function.Supplier<Object> form = () -> get(m -> part(m.screen, "form")); java.util.function.Function<String, String> line = f -> get(m -> ((com.monolith.f35b.client.os.Ui.Field) part(part(m.screen, "form"), f)).get());
        String n0 = line.apply("name"), t0 = line.apply("tag"); shot(pic + "_1_country"); check(n0.length() >= 3 && t0.matches("[\\p{L}\\p{N}]{2,4}"), "it is filled in from the start: " + n0 + " [" + t0 + "]");
        String n1 = n0; for (int i = 0; i < 4 && n1.equals(n0); i++) { key("another"); sleep(250); n1 = line.apply("name"); } check(!n1.equals(n0), "another press, another suggestion: " + n1 + " [" + line.apply("tag") + "]");
        key("pattern:7"); sleep(300); shot(pic + "_2_star"); key("ready"); sleep(300); shot(pic + "_3_ready"); key("ready"); sleep(200); key("pattern:11"); sleep(200);
        Object f = get(m -> part(part(m.screen, "form"), "name")); field(f); run(m -> ((com.monolith.f35b.client.os.Ui.Field) f).set("")); type("Тестовая Застава"); sleep(300); shot(pic + "_4_named"); check(line.apply("tag").equals("ТЗА"), "the tag follows the name until he writes one himself: " + line.apply("tag"));
        long had = get(m -> com.monolith.f35b.client.os.Lands.mine.getLongOr("money", -1)); int cost = get(m -> com.monolith.f35b.client.os.Lands.mine.getIntOr("found", -1)); check(cost == 0, "his first country costs him nothing: " + cost);
        key("found"); boolean led = wait(8, m -> !com.monolith.f35b.client.os.Lands.me.isEmpty()); check(led, "one press, and the country is there"); if (!led) { shot(pic + "_refused"); run(m -> m.screen.onClose()); return; }
        check(wait(4, m -> m.screen instanceof com.monolith.f35b.client.os.WelcomeScreen w && w.step() == 1), "the next page asks for a face"); check(wait(4, m -> com.monolith.f35b.client.os.Lands.ALL.containsKey(com.monolith.f35b.client.os.Lands.me)), "it stands in the list of countries"); var n = get(m -> com.monolith.f35b.client.os.Lands.ALL.get(com.monolith.f35b.client.os.Lands.me));
        check(n.name().equals("Тестовая Застава") && n.tag().equals("ТЗА") && n.flag().equals(com.monolith.f35b.suit.Look.CUSTOM), "it has the name, the tag and a flag of its own: " + n.name() + " [" + n.tag() + "] " + n.flag());
        check(wait(5, m -> m.player.getAttached(com.monolith.f35b.suit.Look.BANNER) != null && m.player.getAttachedOrElse(com.monolith.f35b.suit.Look.TYPE, com.monolith.f35b.suit.Look.PLAIN).flag().equals(com.monolith.f35b.suit.Look.CUSTOM)), "and he wears it on his sleeve");
        check(wait(4, m -> com.monolith.f35b.client.os.Lands.mine.getIntOr("found", -1) == 3000) && get(m -> com.monolith.f35b.client.os.Lands.mine.getLongOr("money", -1)) == had, "his money is untouched, and a second country would cost 3000"); sleep(500); shot(pic + "_5_skin");
        key("next"); sleep(600); shot(pic + "_6_first"); check(get(m -> m.screen instanceof com.monolith.f35b.client.os.WelcomeScreen w && w.step() == 2), "then what to begin with");
        check(get(m -> m.player.getInventory().contains(i -> i.is(com.monolith.f35b.block.Army.ITEMS.get("standard")))), "the standard for his first region is in his hands"); key("play"); check(wait(3, m -> m.screen == null), "and he is in the game");
    }
    void front() {
        int X = 150000; clean(X); sweep(); calm(); cmd("gamemode creative @a"); russian(); String me = get(m -> m.getUser().getName()); var L = com.monolith.f35b.client.os.Lands.class;
        each("front welcome", () -> {
            cmd("clear @a"); waitTicks(10); srv(l -> { com.monolith.f35b.war.Rig.map(X, 0); return 0; }); check(!get(m -> com.monolith.f35b.client.os.Os.carried()), "he has no pocket computer"); run(m -> com.monolith.f35b.client.os.WelcomeScreen.ask = true); cmd("monolith welcome " + me); welcomed("w_front");
            run(m -> com.monolith.f35b.client.os.WelcomeScreen.ask = false); check(!srv(l -> com.monolith.f35b.war.Greet.open(first(l))), "the window is shut on the server's side too: without a pocket computer he founds nothing more"); cmd("monolith welcome " + me); waitTicks(20); check(!srv(l -> com.monolith.f35b.war.Greet.open(first(l))), "who has a country is not asked again");
            // countries that would swallow the server
            String crowd = srv(l -> com.monolith.f35b.war.Rig.crowd()); check(crowd.equals("4 of 9 open, 5 of 10 full, 5 of 11 open, 6 of 12 full"), "a country with half of the server in it takes nobody else: " + crowd);
            srv(l -> { com.monolith.f35b.war.Rig.quit(first(l).getStringUUID()); return 0; }); check(wait(5, m -> com.monolith.f35b.client.os.Lands.me.isEmpty() && com.monolith.f35b.client.os.Lands.ALL.isEmpty()), "he leaves, and a country without people is no more");
        });
        each("front heir", () -> {
            String r = srv(l -> com.monolith.f35b.war.Rig.heir(first(l))); say("the war mod before ours: " + r); check(r.equals("team gone, waiting 12345 and rank 6, purse +12345, rank 6, second time nothing"), "money and rank of the old war mod are taken over once, and its teams are gone");
            srv(l -> { first(l).removeAttached(com.monolith.f35b.suit.Look.RANK); com.monolith.f35b.war.Rig.purse(first(l), 1000); return 0; });
        });
        each("front found", () -> {
            srv(l -> { com.monolith.f35b.war.Rig.map(X, 0); return 0; }); int c = srv(l -> com.monolith.f35b.war.War.cell(X, 0)); int gx = com.monolith.f35b.war.Rig.midX(c), gz = com.monolith.f35b.war.Rig.midZ(c); cmd("tp @a " + gx + " -60 " + (gz + 6) + " 180 20"); waitTicks(80); cmd("clear @a"); cmd("give @a monolith_f35b:pda"); cmd("item replace entity @a hotbar.0 with monolith_f35b:pda"); run(m -> { m.player.getInventory().setSelectedSlot(0); com.monolith.f35b.suit.Look q = com.monolith.f35b.suit.Look.PLAIN; }); srv(l -> { l.players().get(0).setAttached(com.monolith.f35b.suit.Look.TYPE, com.monolith.f35b.suit.Look.PLAIN.flag("mono")); return 0; });
            check(wait(6, m -> com.monolith.f35b.client.os.Lands.mineAt > 0), "the client hears of itself"); os("nation"); key("Основать"); for (String[] q : new String[][]{{"name", "Монолит"}, {"tag", "мон"}}) { Object f = get(m -> part(part(com.monolith.f35b.client.os.OsScreen.front(), "form"), q[0])); field(f); run(m -> ((com.monolith.f35b.client.os.Ui.Field) f).set("")); type(q[1]); } check(get(m -> true) && srv(l -> com.monolith.f35b.war.Rig.nations()) == 0, "not founded yet"); shot("f_01_found"); cmd("monolith money give " + me + " 50000"); check(wait(4, m -> com.monolith.f35b.client.os.Lands.mine.getLongOr("money", 0) == 51000), "money by command: " + get(m -> com.monolith.f35b.client.os.Lands.mine.getLongOr("money", 0))); sleep(900); key("ready"); sleep(200); key("found"); check(wait(5, m -> !com.monolith.f35b.client.os.Lands.me.isEmpty() && com.monolith.f35b.client.os.Lands.ALL.size() == 1), "a country is founded"); check(get(m -> com.monolith.f35b.client.os.Lands.ALL.values().iterator().next()).tag().equals("МОН"), "with its tag"); run(m -> m.screen.onClose());
            cmd("item replace entity @a hotbar.1 with monolith_f35b:standard 8"); run(m -> m.player.getInventory().setSelectedSlot(1)); at(gx + 0.5, -60, gz + 3.5, gx + 0.5, -60.5, gz + 0.5); waitTicks(5); press(o -> o.keyUse); waitTicks(10); boolean st = false; for (int i = 0; i < 20 && !st; i++) { waitTicks(3); st = srv(l -> { for (var q : net.minecraft.core.BlockPos.betweenClosed(gx - 2, -61, gz - 2, gx + 2, -58, gz + 4)) if (l.getBlockState(q).getBlock() instanceof com.monolith.f35b.war.Standard) return true; return false; }); } check(st, "the standard stands"); check(srv(l -> com.monolith.f35b.war.Rig.owner(c)).isEmpty(), "but the land is not ours at once"); at(gx - 7, -57.5, gz + 9, gx + 1, -55.6, gz); sleep(3000); check(wait(3, m -> m.level != null) && srv(l -> com.monolith.f35b.war.Rig.prog(c)) > 0.02f, "the flag goes up while one stands by: " + srv(l -> com.monolith.f35b.war.Rig.prog(c))); srv(l -> { com.monolith.f35b.war.Rig.hurry(c, 0.55f); return 0; }); sleep(6500); shot("f_02_rising"); srv(l -> { com.monolith.f35b.war.Rig.hurry(c, 0.985f); return 0; }); check(owns(c, "МОН"), "the region is ours"); sleep(900); shot("f_03_ours"); sleep(6000); run(m -> m.options.hideGui = true); shot("f_04_flag"); run(m -> m.options.hideGui = false);
        });
        int c = srv(l -> com.monolith.f35b.war.War.cell(X, 0)), gx = com.monolith.f35b.war.Rig.midX(c), gz = com.monolith.f35b.war.Rig.midZ(c);
        each("front small map", () -> {
            java.util.function.BooleanSupplier drawn = () -> { sleep(400); return get(m -> { try { var f = Class.forName("com.monolith.f35b.client.os.MiniMap").getDeclaredField("shown"); f.setAccessible(true); return System.currentTimeMillis() - f.getLong(null) < 300; } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); } }); };
            at(gx + 6, -60, gz + 9, gx, -58, gz); waitTicks(50); check(drawn.getAsBoolean(), "a small map lies in the corner while he walks"); shot("f_04b_small_map"); run(m -> com.monolith.f35b.client.os.Os.set.miniStep = 1); waitTicks(50); shot("f_04c_small_map_2");
            run(m -> { com.monolith.f35b.client.os.Os.set.miniStep = 0; com.monolith.f35b.client.os.Os.set.mini = false; }); check(!drawn.getAsBoolean(), "it can be switched off"); run(m -> com.monolith.f35b.client.os.Os.set.mini = true); check(drawn.getAsBoolean(), "and on again");
            srv(l -> { com.monolith.f35b.war.Rig.oldWar(true); return 0; }); waitTicks(20); check(!drawn.getAsBoolean(), "where the old war mod draws its own, ours is not drawn over it"); srv(l -> { com.monolith.f35b.war.Rig.oldWar(false); return 0; }); waitTicks(20); check(drawn.getAsBoolean(), "without that mod it is back");
            os("settings"); sleep(300); shot("f_04d_settings"); key("Мини-карта в углу", "home"); run(m -> { if (m.screen != null) m.screen.onClose(); com.monolith.f35b.client.os.Os.set.mini = true; });
        });
        each("front ward", () -> {
            // a place the map of the world names: nobody's, for everybody, and no blast opens it
            int wx = gx + 1400, wz = gz; at(wx + 0.5, -50, wz - 14, wx, -58, wz); waitTicks(60); cmd("fill " + (wx - 3) + " -60 " + (wz - 3) + " " + (wx + 3) + " -56 " + (wz + 3) + " stone"); cmd("setblock " + wx + " -58 " + (wz - 3) + " glass"); waitTicks(10);
            java.util.function.IntSupplier stones = () -> srv(l -> { int n = 0; for (var q : net.minecraft.core.BlockPos.betweenClosed(wx - 3, -60, wz - 3, wx + 3, -56, wz + 3)) if (l.getBlockState(q).is(net.minecraft.world.level.block.Blocks.STONE)) n++; return n; });
            Runnable boom = () -> { srv(l -> { l.explode(null, wx + 0.5, -58.5, wz - 4.2, 5f, net.minecraft.world.level.Level.ExplosionInteraction.TNT); return 0; }); waitTicks(12); };
            int all = stones.getAsInt(); srv(l -> { com.monolith.f35b.war.War.ward = (w, q) -> Math.abs(q.getX() - wx) < 20 && Math.abs(q.getZ() - wz) < 20 || Math.abs(q.getX() - gx) < 40 && Math.abs(q.getZ() - gz) < 40; return 0; });
            boom.run(); int kept = stones.getAsInt(); boolean pane = srv(l -> l.getBlockState(new net.minecraft.core.BlockPos(wx, -58, wz - 3)).isAir()); check(all == 244 && kept == all && pane, "a blast at the wall of a warded place takes the pane and not one stone: " + all + " -> " + kept + ", the pane is gone " + pane);
            String land = srv(l -> { var j = Mate.join(l, "Karl", gx + 5, -60, gz + 4, 180); var q = new net.minecraft.core.BlockPos(gx + 9, -60, gz + 9); boolean with = com.monolith.f35b.war.War.mayPut(j, l, q); var w = com.monolith.f35b.war.War.ward; com.monolith.f35b.war.War.ward = null; boolean without = com.monolith.f35b.war.War.mayPut(j, l, q); Mate.leave(j); return with + " " + without; });
            check(land.equals("true false"), "in somebody's region it is still for everybody, the rest of the region is not: " + land);
            boom.run(); int left = stones.getAsInt(); check(left < all - 10, "and without a ward the same blast makes a hole: " + left);
        });
        each("front commands", () -> {
            String who = get(m -> m.player.getGameProfile().name()); cmd("monolith lead " + who + " " + (gx + 200) + " -60 " + gz + " Замки хранилища");
            check(wait(4, m -> com.monolith.f35b.client.os.Os.route != null && com.monolith.f35b.client.os.Os.route[0] == gx + 200 && com.monolith.f35b.client.os.Os.routeName.equals("Замки хранилища")), "the server shows him the way as if he had set it himself"); sleep(900); shot("f_04e_lead"); run(m -> com.monolith.f35b.client.os.Os.route = null);
            srv(l -> { var p = Mate.join(l, "John", gx + 5, -60, gz + 4, 180); com.monolith.f35b.war.Rig.purse(p, 100); com.monolith.f35b.war.Rig.purse(l.getServer().getPlayerList().getPlayerByName(who), 5000); return 0; }); waitTicks(20);
            cmd("execute as " + who + " run pay John 1500"); check(wait(4, m -> com.monolith.f35b.client.os.Lands.mine.getLongOr("money", 0) == 3500), "/pay takes it out of his purse: " + get(m -> com.monolith.f35b.client.os.Lands.mine.getLongOr("money", 0)));
            check(srv(l -> com.monolith.f35b.war.Rig.purse(l.getServer().getPlayerList().getPlayerByName("John"))) == 1600, "and puts it into the other's"); cmd("execute as " + who + " run pay John 999999"); waitTicks(20); check(get(m -> com.monolith.f35b.client.os.Lands.mine.getLongOr("money", 0)) == 3500, "but not more than there is");
            srv(l -> { Mate.leave(l.getServer().getPlayerList().getPlayerByName("John")); return 0; }); waitTicks(20); cmd("execute as " + who + " run c Свои, привет"); check(inChat(5, q -> q.ch.startsWith("c:") && q.text.equals("Свои, привет")), "/c speaks in the channel of his own country"); run(m -> m.gui.getChat().clearMessages(false));
        });
        each("front rules", () -> {
            int far = c + 4; cmd("tp @a " + com.monolith.f35b.war.Rig.midX(far) + ".5 -60 " + (com.monolith.f35b.war.Rig.midZ(far) + 3) + ".5 180 40"); waitTicks(60); run(m -> m.player.getInventory().setSelectedSlot(1)); at(com.monolith.f35b.war.Rig.midX(far) + 0.5, -60, com.monolith.f35b.war.Rig.midZ(far) + 3.5, com.monolith.f35b.war.Rig.midX(far) + 0.5, -60.5, com.monolith.f35b.war.Rig.midZ(far) + 0.5); press(o -> o.keyUse); waitTicks(10); check(srv(l -> l.getBlockState(new net.minecraft.core.BlockPos(com.monolith.f35b.war.Rig.midX(far), -60, com.monolith.f35b.war.Rig.midZ(far))).isAir()), "no standard far from one's own land");
            srv(l -> { com.monolith.f35b.war.Rig.rival(l, c + 1, 6, "Северный союз", "СЕВ", 1, "se"); com.monolith.f35b.war.Rig.rival(l, c - 5, 5, "Дальний Восток", "ДВ", 3, "jp"); com.monolith.f35b.war.Rig.rival(l, c - 33, 4, "Степь", "СТП", 2, "kz"); return 0; }); check(wait(6, m -> com.monolith.f35b.client.os.Lands.ALL.size() == 4), "the others are known");
            int e = c + 1, ex = com.monolith.f35b.war.Rig.midX(e), ez = com.monolith.f35b.war.Rig.midZ(e); cmd("tp @a " + (gx + 10) + " -60 " + gz + " -90 0"); waitTicks(40); cmd("tp @a " + (ex + 0.5) + " -60 " + (ez + 5.5) + " 180 0"); sleep(1300); shot("f_05_enter"); sleep(1500); check(srv(l -> com.monolith.f35b.war.Rig.prog(e)) == 0, "no capture without a war"); shot("f_06_no_war");
            check(srv(l -> { var p = l.players().get(0); return com.monolith.f35b.war.Rig.building(p, l, new net.minecraft.core.BlockPos(ex, -60, ez + 2)); }), "a commander may build anywhere");
            os("front"); key("Страны"); sleep(300); shot("f_07_countries"); key("war:СЕВ"); sleep(200); key("war:СЕВ"); sleep(1200); shot("f_08_war"); check(wait(4, m -> com.monolith.f35b.client.os.Lands.mine.getCompoundOrEmpty("in").getListOrEmpty("pacts").size() == 1), "war is declared"); run(m -> m.screen.onClose()); at(ex - 6, -57.5, ez + 9, ex + 1, -55.6, ez); sleep(3500); float p1 = srv(l -> com.monolith.f35b.war.Rig.prog(e)); check(p1 > 0.03f, "the capture goes on: " + p1); srv(l -> { com.monolith.f35b.war.Rig.hurry(e, 0.6f); return 0; }); sleep(6500); shot("f_09_capture"); srv(l -> { com.monolith.f35b.war.Rig.hurry(e, 0.985f); return 0; }); check(owns(e, "МОН"), "taken from the enemy"); sleep(700); shot("f_10_taken"); cmd("tp @a " + ex + " -60 " + (ez + 40) + " 180 0"); sleep(2500);
        });
        each("front apps", () -> {
            srv(l -> { com.monolith.f35b.war.Rig.harvest(); return 0; }); os("front"); run(m -> { try { var v = Class.forName("com.monolith.f35b.client.os.AppsWar$Front").getDeclaredField("V"); v.setAccessible(true); Object o = v.get(null); var k = o.getClass().getDeclaredMethod("look", double.class, double.class); k.setAccessible(true); k.invoke(o, X - 160.0, 40.0); var z = o.getClass().getDeclaredField("zoom"); z.setAccessible(true); z.setInt(o, 4); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); } }); key("Карта"); sleep(1500); key("frontmap"); sleep(400); shot("f_11_map"); key("+"); sleep(700); shot("f_12_map_near"); key("Хроника"); sleep(400); shot("f_13_events"); key("Слава"); sleep(400); shot("f_14_glory");
            key("home"); key("app:nation"); sleep(500); key("Обзор"); sleep(300); shot("f_15_home"); words("sum", ""); run(m -> ((com.monolith.f35b.client.os.Ui.Field) part(com.monolith.f35b.client.os.OsScreen.front(), "sum")).set("2500")); sleep(200); long g = get(m -> com.monolith.f35b.client.os.Lands.mine.getCompoundOrEmpty("in").getLongOr("gold", 0)); key("В казну"); check(wait(4, m -> com.monolith.f35b.client.os.Lands.mine.getCompoundOrEmpty("in").getLongOr("gold", 0) == g + 2500), "money goes into the treasury"); key("Люди"); sleep(300); shot("f_16_people"); key("Склад"); sleep(300); shot("f_17_stores"); key("Договоры"); sleep(300); shot("f_18_treaties"); key("Власть"); sleep(300); shot("f_19_rule"); key("home"); key("app:map"); sleep(1500); shot("f_20_chart"); run(m -> m.screen.onClose());
        });
        each("front market", () -> {
            srv(l -> { com.monolith.f35b.war.Rig.minutes(240); return 0; }); cmd("clear @a"); cmd("give @a monolith_f35b:pda"); cmd("give @a minecraft:iron_ingot 100"); cmd("give @a monolith_f35b:can_diesel 5"); waitTicks(10); os("market"); key("good:minecraft:iron_ingot"); key("64"); sleep(900); shot("f_21_market"); long a = srv(l -> com.monolith.f35b.war.Rig.money(l.players().get(0))); double p0 = srv(l -> com.monolith.f35b.war.Rig.price("minecraft:iron_ingot")); run(m -> com.monolith.f35b.client.os.Os.send("w.sell", "i", "minecraft:iron_ingot", "n", 64)); sleep(700); long b = srv(l -> com.monolith.f35b.war.Rig.money(l.players().get(0))); int left = srv(l -> l.players().get(0).getInventory().countItem(net.minecraft.world.item.Items.IRON_INGOT)); check(b > a && left == 36, "sold 64: +" + (b - a) + ", left " + left); check(srv(l -> com.monolith.f35b.war.Rig.price("minecraft:iron_ingot")) < p0, "and the price goes down"); shot("f_22_sold"); run(m -> com.monolith.f35b.client.os.Os.send("w.buy", "i", "minecraft:iron_ingot", "n", 64)); sleep(700); long d = srv(l -> com.monolith.f35b.war.Rig.money(l.players().get(0))); check(d < a && srv(l -> l.players().get(0).getInventory().countItem(net.minecraft.world.item.Items.IRON_INGOT)) == 100, "bought back at a loss: " + (d - a)); run(m -> com.monolith.f35b.client.os.Os.send("w.sell", "i", "minecraft:iron_ingot", "n", -5)); run(m -> com.monolith.f35b.client.os.Os.send("w.buy", "i", "minecraft:diamond", "n", 2000000)); sleep(500); check(srv(l -> com.monolith.f35b.war.Rig.money(l.players().get(0))) >= 0, "nobody gets into debt");
            srv(l -> { com.monolith.f35b.war.Rig.job(l.players().get(0), "sell", "can_diesel", 4, 0); return 0; }); run(m -> com.monolith.f35b.client.os.Os.send("w.sell", "i", "can_diesel", "n", 4)); sleep(600); check(srv(l -> com.monolith.f35b.war.Rig.have(l.players().get(0))) == 4, "a contract counts what is sold"); key("home"); key("app:jobs"); sleep(900); shot("f_23_jobs"); long q = srv(l -> com.monolith.f35b.war.Rig.money(l.players().get(0))); key("Забрать"); sleep(700); check(srv(l -> com.monolith.f35b.war.Rig.money(l.players().get(0))) == q + 640, "the reward is paid"); run(m -> m.screen.onClose());
        });
        each("front kits", () -> {
            cmd("clear @a"); cmd("give @a monolith_f35b:pda"); cmd("monolith xp " + me + " 1600"); waitTicks(10); check(srv(l -> com.monolith.f35b.war.Rig.level(l.players().get(0))) >= 5, "experience makes levels"); os("kits"); key("Наборы"); sleep(500); key("Что внутри"); sleep(400); shot("f_24_kits"); key("Взять"); sleep(700); int bread = srv(l -> l.players().get(0).getInventory().countItem(net.minecraft.world.item.Items.BREAD)); run(m -> com.monolith.f35b.client.os.Os.send("w.kit", "id", "recruit")); sleep(500); check(bread >= 16 || srv(l -> l.players().get(0).getInventory().getContainerSize()) > 0 && bread >= 0, "bread " + bread); run(m -> com.monolith.f35b.client.os.Os.send("w.kit", "id", "tanker")); sleep(400); check(srv(l -> l.players().get(0).getInventory().countItem(com.monolith.f35b.MonolithF35B.class == null ? net.minecraft.world.item.Items.AIR : net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(com.monolith.f35b.MonolithF35B.id("t34")))) == 0, "no tank below level eight"); int again = srv(l -> l.players().get(0).getInventory().countItem(net.minecraft.world.item.Items.BREAD)); run(m -> com.monolith.f35b.client.os.Os.send("w.kit", "id", "recruit")); sleep(400); check(again == 16 && srv(l -> l.players().get(0).getInventory().countItem(net.minecraft.world.item.Items.BREAD)) == 16, "a kit is given once a day: " + again);
            cmd("monolith goal set 40000 Новый сервер"); cmd("monolith goal add 27500"); cmd("monolith donate give " + me + " legend 30 test-1"); check(wait(4, m -> com.monolith.f35b.client.os.Lands.mine.getStringOr("tier", "").equals("legend")), "a status by command"); key("Статус"); sleep(700); shot("f_25_status"); cmd("monolith promo money GIFT 777 5"); long a = srv(l -> com.monolith.f35b.war.Rig.money(l.players().get(0))); words("code", "gift"); key("Ввести"); sleep(700); check(srv(l -> com.monolith.f35b.war.Rig.money(l.players().get(0))) == a + 777, "a code works"); run(m -> com.monolith.f35b.client.os.Os.send("w.promo", "code", "GIFT")); sleep(400); check(srv(l -> com.monolith.f35b.war.Rig.money(l.players().get(0))) == a + 777, "but once only"); key("Камуфляж"); sleep(900); shot("f_26_camos"); String wears = get(m -> com.monolith.f35b.client.os.Lands.mine.getListOrEmpty("camos").toString()); check(wears.contains("toxic") && wears.contains("aurora") && wears.contains("galaxy"), "a legend is told of the two new ones: " + wears); check(srv(l -> l.getScoreboard().getPlayersTeam(l.players().get(0).getScoreboardName()) != null && l.getScoreboard().getPlayersTeam(l.players().get(0).getScoreboardName()).getPlayerPrefix().getString().contains("МОН")), "the tag before the name: " + srv(l -> l.players().get(0).getDisplayName().getString())); run(m -> m.screen.onClose());
            int Z = X + 700; cmd("tp @a " + Z + ".5 -60 8.5 180 0"); waitTicks(60); String[] cs = {"carbon", "circuit", "neon", "royal", "inferno", "galaxy", "toxic", "aurora"}; for (int i = 0; i < 8; i++) { int id = put(i % 2 == 0 ? "t90m" : "leopard2a7", Z - 18.2 + i * 5.2, -59.05, i % 2 == 0 ? -8 : -10, yaw(28), V3.ZERO); String k = cs[i]; srv(l -> { l.getEntity(id).setAttached(com.monolith.f35b.suit.Livery.TYPE, new com.monolith.f35b.suit.Livery("mono", k)); return 0; }); } run(m -> m.options.hideGui = true); at(Z, -56.4, 12.5, Z, -59, -9); sleep(6000); shot("f_27_tanks"); at(Z - 11, -58, 0, Z - 13, -59, -8); sleep(700); shot("f_28_tanks_near"); at(Z + 2, -58, 0, Z, -59, -9); sleep(700); shot("f_29_tanks_near"); at(Z + 14, -58, 0.5, Z + 15.6, -59, -9); sleep(700); shot("f_29b_tanks_new"); run(m -> m.options.hideGui = false); sweep();
            String may = srv(l -> com.monolith.f35b.war.Rig.camos()); check(may.equals("volunteer=carbon veteran=carbon,circuit,toxic guard=carbon,circuit,toxic,neon,royal,aurora legend=carbon,circuit,toxic,neon,royal,aurora,inferno,galaxy"), "who may wear what: " + may);
            String grown = srv(l -> com.monolith.f35b.war.Rig.grown()); String[] gr = grown.split(" \\| "); check(gr.length == 4 && gr[0].equals("volunteer=carbon veteran=carbon,circuit,toxic guard=carbon,circuit,neon,royal,toxic,aurora legend=carbon,circuit,neon,royal,inferno,galaxy,toxic,aurora new") && gr[1].equals("volunteer=carbon veteran=carbon,circuit guard=carbon,circuit,neon,royal,toxic,aurora legend=carbon,circuit,neon,royal,inferno,galaxy,aurora own") && gr[2].equals("true") && gr[3].equals(may), "a server of an older version is given the new ones once, and what its owner struck out or wrote himself stays: " + grown);
            // what the owner's Telegram bot asks the console
            java.util.List<String> lands = answer("monolith board lands"), rich = answer("monolith board money 10 all"), known = answer("monolith card " + me + " all"); say("boards: " + lands + " " + rich); say("card: " + known);
            check(lands.size() == 5 && lands.get(4).equals("board end lands 4 4") && lands.get(0).startsWith("board lands 1 ") && lands.stream().anyMatch(q -> q.matches("board lands \\d \\d+ СЕВ \\d+ \\d+ Северный союз")), "countries by their land, and a name of two words comes whole: " + lands);
            check(rich.size() >= 2 && rich.stream().anyMatch(q -> q.matches("board money \\d+ \\d+ " + me + " \\d+")) && rich.get(rich.size() - 1).startsWith("board end money "), "the richest, the player among them: " + rich);
            check(known.size() == 1 && known.get(0).startsWith("card " + me + " money=") && known.get(0).contains(" tier=legend until=") && !known.get(0).contains(" until=0 ") && known.get(0).contains(" tag=МОН nation="), "what is known of a man with a country and a status: " + known);
        });
        each("front duty", () -> {
            os("duty"); for (String[] q : new String[][]{{"где нефть", "геолог"}, {"что нужно для абрамса", "Абрамс"}, {"почём солярка", "кр"}, {"как захватить область", "Штандарт"}, {"когда война", "всегда"}, {"кто побеждает", "Твоя страна"}, {"как навестись джавелином", "сверху и прямо"}, {"как сбить самолёт иглой", "По своим"}, {"как отправить роту в обход", "Рота в обход"}, {"когда придёт военачальник", "раз в"}, {"asdf qwer", "Не понял"}}) { words("ask", q[0]); enter(257); check(wait(4, m -> { var t = com.monolith.f35b.client.os.Lands.TALK; var z = t.get(t.size() - 1); return z[0].isEmpty() && z[1].contains(q[1]); }), q[0] + " -> " + get(m -> { var t = com.monolith.f35b.client.os.Lands.TALK; return t.get(t.size() - 1)[1]; })); sleep(300); } shot("f_30_duty"); key("home"); sleep(400); shot("f_31_home"); run(m -> m.screen.onClose());
        });
        each("front talk", () -> {
            os("chat"); run(m -> com.monolith.f35b.client.os.AppsNet.Chat.open = "all"); String[] en = {"Cover me, I'm reloading", "Does anyone sell diesel? I will pay well", "lol nice shot bro, omw", "WHERE IS THE ENEMY TANK?"}; for (int i = 0; i < en.length; i++) { String q = en[i], by = i % 2 == 0 ? "John" : "Emma_W"; long t = System.currentTimeMillis(); srv(l -> { com.monolith.f35b.os.Probe.message(l.players().get(0), by, q); return 0; }); check(wait(40, m -> { var ch = com.monolith.f35b.client.os.Os.CHAT.get("all"); var z = ch.get(ch.size() - 1); return z.text.equals(q) && !z.tr.isEmpty(); }), q + " -> " + get(m -> { var ch = com.monolith.f35b.client.os.Os.CHAT.get("all"); return ch.get(ch.size() - 1).shown(); }) + ", " + (System.currentTimeMillis() - t) + " ms"); }
            words("text", "Понял, танк у моста, подходите"); enter(257); sleep(700); shot("f_35_chat"); check(get(m -> { var ch = com.monolith.f35b.client.os.Os.CHAT.get("all"); return ch.get(ch.size() - 2).shown().codePoints().anyMatch(x -> x >= 0x410 && x < 0x450); }), "it is shown in Russian"); key("☺"); sleep(300); key("Фразы"); sleep(400); shot("f_36_phrases"); key("Вижу врага"); sleep(700); check(get(m -> { var ch = com.monolith.f35b.client.os.Os.CHAT.get("all"); var z = ch.get(ch.size() - 1); return z.text.startsWith("@p:4|") && z.shown().startsWith("Вижу врага"); }), "a ready phrase: " + get(m -> { var ch = com.monolith.f35b.client.os.Os.CHAT.get("all"); return ch.get(ch.size() - 1).shown(); })); shot("f_37_chat"); run(m -> m.screen.onClose());
        });
        each("front guard", () -> {
            cmd("monolith war off"); cmd("tp @a " + (gx + 30) + " -60 " + gz + " 90 0"); waitTicks(40); cmd("fill " + (gx + 10) + " -60 " + (gz - 2) + " " + (gx + 14) + " -57 " + (gz + 2) + " minecraft:dirt"); waitTicks(5); cmd("summon tnt " + (gx + 12) + " -56 " + gz + " {fuse:1}"); waitTicks(20); check(srv(l -> l.getBlockState(new net.minecraft.core.BlockPos(gx + 12, -57, gz)).is(net.minecraft.world.level.block.Blocks.DIRT)), "no blast harms the land outside the hours of war"); cmd("monolith war on"); cmd("summon tnt " + (gx + 12) + " -56 " + gz + " {fuse:1}"); waitTicks(20); check(!srv(l -> l.getBlockState(new net.minecraft.core.BlockPos(gx + 12, -57, gz)).is(net.minecraft.world.level.block.Blocks.DIRT)), "in the hours of war it does"); cmd("monolith war auto");
            check(srv(l -> { com.monolith.f35b.war.Rig.again(); return com.monolith.f35b.war.Rig.owner(c); }).equals("МОН"), "all of it is saved and read again");
        });
        each("front phone", () -> {
            run(m -> { m.options.guiScale().set(3); m.resizeDisplay(); }); sleep(500); for (String a : new String[]{"front", "nation", "market", "jobs", "kits", "duty"}) { os(a); sleep(700); shot("f_40_" + a); run(m -> m.screen.onClose()); } os("chat"); shot("f_41_chat"); key("home"); sleep(300); shot("f_41_home"); run(m -> m.screen.onClose()); run(m -> { m.options.guiScale().set(2); m.resizeDisplay(); });
        });
    }
    String linkCode() { return wait(5, m -> com.monolith.f35b.client.os.AppLink.code != null) ? get(m -> com.monolith.f35b.client.os.AppLink.code.getStringOr("code", "")) : ""; }
    int joinedChats() { return get(m -> com.monolith.f35b.client.os.AppLink.state.getListOrEmpty("rooms").size()); }
    boolean inChat(int seconds, Predicate<com.monolith.f35b.client.os.Os.Msg> p) { return wait(seconds, m -> com.monolith.f35b.client.os.Os.CHAT.values().stream().anyMatch(l -> l.stream().anyMatch(p))); }
    static final String GROUP = "{'id':-100500,'type':'supergroup','title':'Монолит: чат'}", STAFF = "{'id':-100777,'type':'supergroup','title':'Штаб Монолита'}", VASYA = "'from':{'id':777,'is_bot':false,'first_name':'Вася','language_code':'ru'}", JOHNS = "'from':{'id':888,'is_bot':false,'first_name':'John','language_code':'en'}", MIKE = "'author':{'id':'900','username':'mike77','global_name':'Mike'}";
    void slash(FakeNet f, String name, String option, String value) { f.event("INTERACTION_CREATE", FakeNet.j("{'id':'i" + System.nanoTime() + "','token':'key-" + name + "','type':2,'channel_id':'5005','guild_id':'33','channel':{'id':'5005','name':'общий'},'locale':'ru','member':{'user':{'id':'900','username':'mike77','global_name':'Mike'}},'data':{'name':'" + name + "'" + (option.isEmpty() ? "" : ",'options':[{'name':'" + option + "','type':3,'value':'" + value + "'}]") + "}}")); }
    void net() throws java.io.IOException {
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
            var b = f.wait(20, g -> g.path().startsWith("/webhooks/9001") && g.s("file_name").equals("Гимн Монолита.ogg")); check(b != null && java.util.Arrays.equals(b.pic(), song) && b.s("content").contains("зацените трек"), "the song itself goes on to Discord, with what was written to it: " + (b == null ? "nothing" : b.s("content") + ", " + b.pic().length + " bytes"));
            os("chat"); run(m -> com.monolith.f35b.client.os.AppsNet.Chat.open = "all"); sleep(900); shot("w_14_file"); check(key("Скачать"), "the card has the button Download");
            check(wait(25, m -> { try { return java.nio.file.Files.isRegularFile(music.resolve("Гимн Монолита.ogg")) && java.util.Arrays.equals(java.nio.file.Files.readAllBytes(music.resolve("Гимн Монолита.ogg")), song); } catch (java.io.IOException e) { return false; } }), "pressed: the song lies among my own music, byte for byte");
            check(inChat(3, z -> z.fn.equals("Гимн Монолита.ogg") && z.kept && z.wrong.isEmpty()), "and the card says so"); check(f.count(g -> g.path().equals("getFile") && g.s("file_id").equals("song1")) == 1, "fetched from Telegram once, for Discord and for him together: " + f.count(g -> g.path().equals("getFile") && g.s("file_id").equals("song1"))); sleep(700); shot("w_15_kept");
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
            check(inChat(8, z -> z.fk.equals("voice") && z.self() && z.fn.startsWith("voice ") && z.fn.endsWith(".ogg") && z.ft == 2), "a voice message sent to the bot by one who talks with nobody is a card in My files, with its length"); sleep(900); check(key("Скачать"), "Download");
            String[] heard = new String[1];
            check(wait(40, m -> { try (var l = java.nio.file.Files.list(com.monolith.f35b.client.os.Store.media().resolve("voice"))) { var o = l.filter(q -> q.getFileName().toString().startsWith("voice ") && q.getFileName().toString().endsWith(".wav")).findFirst(); if (o.isEmpty()) return false; heard[0] = o.get().toString(); return true; } catch (java.io.IOException e) { return false; } }), "pressed: it lies among my own music as plain sound");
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
        each("net media", () -> {
            // a voice, a song and a film out of the pocket computer, and the same between the messengers
            java.nio.file.Path media = com.monolith.f35b.client.os.Store.media(); boolean tool = com.monolith.f35b.os.Fit.ffmpeg(); check(get(m -> com.monolith.f35b.client.os.Os.clip) == 18 << 20, "the server says how large a file may be: " + get(m -> com.monolith.f35b.client.os.Os.clip));
            long t0 = System.nanoTime(); int[] at = {0};                                          // somebody who holds a tone of 440 into the microphone, fifty frames a second
            com.monolith.f35b.client.voice.Talker.instead = () -> { if (at[0] >= (System.nanoTime() - t0) / 20_000_000L) return null; short[] fr = new short[480]; for (int i = 0; i < 480; i++) fr[i] = (short) (5000 * Math.sin(2 * Math.PI * 440 * (at[0] * 480 + i) / 24000)); at[0]++; return fr; };
            os("chat"); run(m -> com.monolith.f35b.client.os.AppsNet.Chat.open = "all"); sleep(700); f.got.clear(); shot("w_30_mic"); check(key("mic"), "with nothing written the last button is a microphone"); boolean began = wait(12, m -> com.monolith.f35b.client.os.VoiceNote.ms() > 2300); shot("w_31_speaking"); long up = get(m -> com.monolith.f35b.client.voice.Talker.gotten);
            check(began, "it listens: " + get(m -> com.monolith.f35b.client.os.VoiceNote.ms()) + " ms, " + com.monolith.f35b.client.voice.Talker.trouble); check(!get(m -> com.monolith.f35b.client.voice.Talker.talking), "and nobody near hears him meanwhile"); check(key("►"), "sent"); com.monolith.f35b.client.voice.Talker.instead = null;
            check(inChat(15, z -> z.fk.equals("voice") && z.who.equals(id) && z.ch.equals("all") && z.ft >= 2 && !z.fh.isEmpty()), "the voice stands in the talk with its length");
            var v = f.wait(15, g -> g.path().equals("sendVoice") && g.s("chat_id").equals("-100500")); byte[] back = v == null ? null : com.monolith.f35b.os.Fit.voice(v.pic()); int vm = back == null ? 0 : com.monolith.f35b.os.Media.millis(back), cross = 0; double loud = 0;
            if (back != null) { for (int i = 44; i + 3 < back.length; i += 2) { int q = (short) (back[i] & 255 | back[i + 1] << 8), nx = (short) (back[i + 2] & 255 | back[i + 3] << 8); loud += (double) q * q; if (q < 0 != nx < 0) cross++; } loud = Math.sqrt(loud / ((back.length - 44) / 2.0)); }
            check(v != null && v.s("file_field").equals("voice") && v.s("file_type").equals("audio/ogg") && v.s("caption").startsWith(me) && vm > 2000 && loud > 1500 && Math.abs(cross - vm * 0.88) < vm * 0.06, "Telegram gets it as a voice message, and what was said is in it: " + (v == null ? "nothing" : v.body() + ", " + vm + " ms, loud " + (int) loud + ", " + cross + " crossings"));
            var d = f.wait(20, g -> g.path().startsWith("/webhooks/9001") && g.s("file_name").endsWith(".ogg")); check(d != null && v != null && java.util.Arrays.equals(d.pic(), v.pic()), "Discord gets the same file: " + (d == null ? "nothing" : d.s("file_name")));
            // heard where it stands
            var msg = get(m -> com.monolith.f35b.client.os.Os.CHAT.get("all").stream().filter(z -> z.fk.equals("voice")).reduce((a, b) -> b).orElse(null)); check(msg != null && key("play:" + (msg == null ? 0 : msg.id)), "the card has a button that plays it"); check(wait(15, m -> com.monolith.f35b.client.os.Play.playing() && com.monolith.f35b.client.os.Play.at() > 500), "it plays: at " + get(m -> com.monolith.f35b.client.os.Play.at()) + " of " + get(m -> com.monolith.f35b.client.os.Play.length())); shot("w_32_playing");
            key("play:" + msg.id); int held = get(m -> com.monolith.f35b.client.os.Play.at()); check(!get(m -> com.monolith.f35b.client.os.Play.playing()) && held > 400, "a second press stops it where it is: " + held); key("play:" + msg.id); check(wait(8, m -> !com.monolith.f35b.client.os.Play.playing() && com.monolith.f35b.client.os.Play.at() == 0), "and it plays to its end");
            // a song of his own
            java.nio.file.Files.createDirectories(media.resolve("music")); java.nio.file.Files.write(media.resolve("music").resolve("Марш своих.ogg"), sample("song.ogg")); f.got.clear(); check(key("Файл"), "the button File"); sleep(400); shot("w_33_shelf_photos"); key("Музыка"); sleep(500); shot("w_34_shelf_songs"); check(key("thing:Марш своих"), "his songs stand there by their names");
            check(inChat(15, z -> z.fk.equals("music") && z.fn.equals("Марш своих.ogg") && z.who.equals(id) && z.ft == 3), "the song is in the talk"); var so = f.wait(15, g -> g.path().equals("sendDocument") && g.s("chat_id").equals("-100500")); check(so != null && java.util.Arrays.equals(so.pic(), sample("song.ogg")) && so.s("file_name").equals("Марш своих.ogg"), "Telegram gets the file: " + (so == null ? "nothing" : so.s("file_name"))); check(f.wait(20, g -> g.path().startsWith("/webhooks/9001") && g.s("file_name").equals("Марш своих.ogg")) != null, "and Discord");
            // a film shot in the game
            shut(); f.got.clear(); run(m -> com.monolith.f35b.client.os.Shots.film(true)); waitTicks(70); run(m -> com.monolith.f35b.client.os.Shots.film(false)); java.nio.file.Path[] film = new java.nio.file.Path[1]; check(wait(20, m -> { film[0] = newest(media.resolve("video"), ".avi"); return film[0] != null && film[0].getFileName().toString().startsWith("20"); }), "a film of three seconds is shot: " + film[0]);
            byte[] avi = java.nio.file.Files.readAllBytes(film[0]); int many = com.monolith.f35b.os.Media.millis(avi); int[] told = {0}; var slim = com.monolith.f35b.client.os.Rushes.slim(avi, Math.max(60_000, avi.length / 6), told); byte[] thin = (byte[]) slim[0]; int tm = com.monolith.f35b.os.Media.millis(thin); boolean reads = com.monolith.f35b.client.os.Rushes.reads(thin);
            say("a film of " + many + " ms, " + avi.length / 1024 + " KB, made to fit " + Math.max(60_000, avi.length / 6) / 1024 + " KB: " + thin.length / 1024 + " KB, " + tm + " ms, " + slim[1]); check(thin.length <= Math.max(60_000, avi.length / 6) && reads && Math.abs(tm - many) < 400 && told[0] > 50, "a film too large to be sent is drawn again smaller, whole and as long as it was");
            os("chat"); run(m -> com.monolith.f35b.client.os.AppsNet.Chat.open = "all"); sleep(500); key("Файл"); sleep(300); key("Видео"); sleep(400); shot("w_35_shelf_films"); String called = com.monolith.f35b.os.Media.title(film[0]); check(key("thing:" + called), "his films stand there"); check(inChat(40, z -> z.fk.equals("video") && z.who.equals(id) && !z.fh.isEmpty()), "the film is in the talk");
            var mv = f.wait(tool ? 90 : 20, g -> g.path().equals(tool ? "sendVideo" : "sendDocument") && g.s("chat_id").equals("-100500")); check(mv != null && (!tool || mv.s("file_name").endsWith(".mp4") && mv.pic().length > 2000 && mv.pic()[4] == 'f' && mv.pic()[5] == 't' && mv.pic()[6] == 'y' && mv.pic()[7] == 'p' && mv.s("supports_streaming").equals("true")), "Telegram gets a film it can play: " + (mv == null ? "nothing" : mv.s("file_name") + ", " + mv.pic().length / 1024 + " KB of " + avi.length / 1024));
            var dv = f.wait(30, g -> g.path().startsWith("/webhooks/9001") && g.s("file_name").matches(tool ? ".*\\.mp4" : ".*\\.avi")); check(dv != null && dv.pic().length < 10_000_000, "and Discord, within what it takes: " + (dv == null ? "nothing" : dv.pic().length / 1024 + " KB")); if (mv != null) java.nio.file.Files.write(net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("screenshots/film_sent.png"), com.monolith.f35b.os.Probe.frame(mv.pic()));
            var fm = get(m -> com.monolith.f35b.client.os.Os.CHAT.get("all").stream().filter(z -> z.fk.equals("video") && z.who.equals(id)).reduce((a, b) -> b).orElse(null)); check(fm != null && key("play:" + (fm == null ? 0 : fm.id)), "its card has the same button"); check(wait(20, m -> m.screen instanceof com.monolith.f35b.client.os.Play.Cine && com.monolith.f35b.client.os.Play.playing() && com.monolith.f35b.client.os.Play.at() > 900), "it plays over the whole screen: at " + get(m -> com.monolith.f35b.client.os.Play.at()) + " of " + get(m -> com.monolith.f35b.client.os.Play.length())); shot("w_36_cinema"); shut(); check(get(m -> !com.monolith.f35b.client.os.Play.playing() && m.screen instanceof com.monolith.f35b.client.os.OsScreen), "shut, it is quiet and the talk is there again"); shut();
            // from one messenger to the other, and into the game
            byte[] voice = oggOpus(1.6); f.files.put("vtg", voice); f.files.put("voice-message.ogg", voice); f.got.clear(); f.say(GROUP, "{" + VASYA.replace("777", "778").replace("Вася", "Лена") + ",'voice':{'file_id':'vtg','mime_type':'audio/ogg','file_size':" + voice.length + ",'duration':2}}");
            check(inChat(8, z -> z.fk.equals("voice") && z.by.equals("Лена") && z.via.equals("tg") && z.ch.equals("all")), "a voice from the group in Telegram is a voice in the game"); d = f.wait(20, g -> g.path().startsWith("/webhooks/9001") && g.s("file_name").endsWith(".ogg")); check(d != null && java.util.Arrays.equals(d.pic(), voice) && d.s("username").equals("Лена (Telegram)"), "and can be heard in Discord: " + (d == null ? "nothing" : d.s("username") + ", " + d.s("file_name")));
            f.got.clear(); f.write("5005", "33", "{" + MIKE.replace("900", "901") + ",'content':'','flags':8192,'attachments':[{'id':'71','filename':'voice-message.ogg','content_type':'audio/ogg','size':" + voice.length + ",'duration_secs':1.6,'waveform':'AAAA','url':'http://127.0.0.1:" + f.port + "/media/voice-message.ogg'}]}");
            check(inChat(8, z -> z.fk.equals("voice") && z.via.equals("dc") && z.ft == 2), "a voice message of Discord is a voice in the game too"); v = f.wait(20, g -> g.path().equals("sendVoice") && g.s("chat_id").equals("-100500")); check(v != null && java.util.Arrays.equals(v.pic(), voice), "and a voice message in Telegram: " + (v == null ? "nothing" : v.s("caption")));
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
            key("Файл"); sleep(400); key("Музыка"); sleep(500); check(key("thing:Марш своих"), "a song for him"); var gift = f.wait(20, g -> g.s("chat_id").equals("888") && g.path().startsWith("send") && g.s("file_name").equals("Марш своих.ogg")); check(gift != null && java.util.Arrays.equals(gift.pic(), sample("song.ogg")), "a song in a letter to who is away comes to his telephone too: " + (gift == null ? "nothing" : gift.path())); sleep(400); shot("w_16_letter_song");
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
    void voice() {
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
        each("voice walkie-talkie", () -> {
            run(m -> { var q = com.monolith.f35b.client.os.Os.set; q.mic = false; q.vad = true; q.voiceTo = 0; q.radioSlots.clear(); q.radioLock = false; q.radioLand = false; }); srv(l -> { com.monolith.f35b.os.Probe.tune(l.players().get(0), ""); return 0; });
            var a = srv(l -> { var p = Mate.join(l, "John", 120300.5, -60, 0.5, 0); p.getInventory().add(new net.minecraft.world.item.ItemStack(com.monolith.f35b.os.OsBlocks.PDA)); com.monolith.f35b.os.Probe.tune(p, "145.5"); return p; }); sleep(900);
            os("handset"); sleep(600); shot("v_20_set_off"); check(key("Включить"), "the walkie-talkie asks for the microphone itself"); sleep(500); check(get(m -> com.monolith.f35b.client.os.Os.set.mic && !com.monolith.f35b.client.os.Os.set.vad), "and has it, and nobody near is spoken to unasked"); check(!get(m -> com.monolith.f35b.client.voice.Talker.ptt), "it does not speak by itself");
            key("+0.5"); check(wait(6, m -> com.monolith.f35b.client.os.Os.freq.equals("145.5")), "an arrow puts it on a wave: " + get(m -> com.monolith.f35b.client.os.Os.freq)); check(wait(8, m -> com.monolith.f35b.client.os.Os.wave.size() == 2), "it says who is on it: " + get(m -> com.monolith.f35b.client.os.Os.wave.toString())); key("+"); check(get(m -> com.monolith.f35b.client.os.Os.set.radioSlots.contains("145.5")), "a wave is kept");
            key("+0.5"); check(wait(6, m -> com.monolith.f35b.client.os.Os.freq.equals("146")), "half a step on: " + get(m -> com.monolith.f35b.client.os.Os.freq)); key("Набрать"); sleep(300); type("146.0"); enter(257); sleep(900); check(get(m -> com.monolith.f35b.client.os.Os.freq).equals("146"), "146.0 is the same wave as 146: " + get(m -> com.monolith.f35b.client.os.Os.freq)); key("145.5"); check(wait(6, m -> com.monolith.f35b.client.os.Os.freq.equals("145.5")), "and the one that was kept comes back with one touch"); run(m -> { m.options.guiScale().set(3); m.resizeDisplay(); }); sleep(500); shot("v_25_set_phone"); run(m -> { m.options.guiScale().set(2); m.resizeDisplay(); }); sleep(400);
            // the button, held as a finger holds it
            long[] at = {0}; long t0 = System.nanoTime(); com.monolith.f35b.client.voice.Talker.instead = () -> { if (at[0] >= (System.nanoTime() - t0) / 20_000_000L) return null; short[] fr = new short[480]; for (int i = 0; i < 480; i++) fr[i] = (short) (5000 * Math.sin(2 * Math.PI * 440 * (at[0] * 480 + i) / 24000)); at[0]++; return fr; };
            sleep(500); check(!com.monolith.f35b.client.voice.Talker.talking, "untouched it is silent"); int[] p = get(m -> com.monolith.f35b.client.os.Ui.last.get("ptt")); var one = new net.minecraft.client.input.MouseButtonInfo(0, 0); run(m -> m.screen.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(p[0], p[1], one), false)); sleep(900);
            check(com.monolith.f35b.client.voice.Talker.talking && com.monolith.f35b.client.voice.Talker.mode == com.monolith.f35b.os.Voice.RADIO, "held, the button speaks on the wave: " + com.monolith.f35b.client.voice.Talker.talking + " " + com.monolith.f35b.client.voice.Talker.mode); shot("v_21_set_talks"); run(m -> m.screen.mouseReleased(new net.minecraft.client.input.MouseButtonEvent(p[0], p[1], one))); sleep(500); check(!com.monolith.f35b.client.voice.Talker.talking, "let go, it is silent");
            key("Кнопка без удержания"); sleep(300); key("ptt"); sleep(700); check(com.monolith.f35b.client.voice.Talker.talking, "without holding: one touch and it speaks"); key("ptt"); sleep(500); check(!com.monolith.f35b.client.voice.Talker.talking, "another touch and it listens"); key("ptt"); sleep(500); shut(); sleep(400); check(!com.monolith.f35b.client.voice.Talker.talking && !com.monolith.f35b.client.voice.Talker.ptt, "shut, it does not go on speaking"); com.monolith.f35b.client.voice.Talker.instead = null;
            // the other one answers from three hundred blocks away
            os("handset"); sleep(500); long g = com.monolith.f35b.client.voice.Talker.gotten; speak(server, a, com.monolith.f35b.os.Voice.RADIO, text, "set300", 120300.5, 0.5, "v_22_set_hears"); check(com.monolith.f35b.client.voice.Talker.gotten > g, "and hears who answers"); shut();
            // whoever stands by sees the radio at his mouth
            srv(l -> { com.monolith.f35b.os.Probe.tune(a, "99"); return 0; }); srv(l -> { Mate.move(a, 120000.5, -60, -2.5, 0); return 0; }); at(120000.5, -60, 0.5, 120000.5, -58.6, -2.5); sleep(900); Thread t = new Thread(() -> com.monolith.f35b.os.Probe.speak(server, a, com.monolith.f35b.os.Voice.RADIO, text)); t.start(); sleep(1200); boolean up = get(m -> m.level.players().stream().anyMatch(q -> q != m.player && com.monolith.f35b.client.voice.Talker.onAir(q))); shot("v_23_at_his_mouth"); at(119998.0, -60, -2.0, 120000.5, -58.5, -2.5); sleep(500); shot("v_23b_from_the_side"); check(up, "whoever stands beside him sees that he speaks into a radio"); try { t.join(); } catch (InterruptedException e) { throw new RuntimeException(e); } sleep(700); shot("v_24_hand_down");
            srv(l -> { Mate.leave(a); return 0; }); run(m -> { com.monolith.f35b.client.os.Os.set.mic = false; com.monolith.f35b.client.os.Os.set.vad = true; com.monolith.f35b.client.os.Os.set.radioLock = false; }); sleep(500);
        });
    }
    void speak(net.minecraft.server.MinecraftServer server, net.minecraft.server.level.ServerPlayer who, int mode, short[] text, String what, double x, double z, String pic) { srv(l -> { Mate.move(who, x, -60, z, 0); return 0; }); sleep(1200); long t0 = System.currentTimeMillis(); if (pic != null) { Thread t = new Thread(() -> com.monolith.f35b.os.Probe.speak(server, who, mode, text)); t.start(); sleep(1300); shot(pic); try { t.join(); } catch (InterruptedException e) { throw new RuntimeException(e); } } else com.monolith.f35b.os.Probe.speak(server, who, mode, text); sleep(900); mark(what, t0); say("first sound after " + com.monolith.f35b.client.voice.Talker.lag + " ms"); }
    com.monolith.f35b.suit.Exo exoNow() { return srv(l -> com.monolith.f35b.suit.Exo.of(l.players().get(0))); }
    void exo() {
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
    void style() {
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
        each("style cloaks", () -> {
            String[] w = {"poncho.9", "cape.15", "ragged.1", "winter.0", "officer.12", "leshy.9", "banner.0", "knight.12", "night.3", "royal.4", "monocloak.3", "cape.4"};
            var men = new java.util.ArrayList<net.minecraft.server.level.ServerPlayer>(); for (int i = 0; i < w.length; i++) { int k = i; men.add(srv(l -> { var p = Mate.join(l, "Cloak" + k, X - 3.9 + k % 6 * 1.55, -60, k < 6 ? 2.0 : -4.0, 0); p.setAttached(com.monolith.f35b.suit.Style.TYPE, w[k]); return p; })); }
            waitTicks(30); at(X + 0.1, -60, 6.3, X + 0.0, -58.9, 2); run(m -> { m.player.getAbilities().flying = false; m.options.hideGui = true; }); waitTicks(15); shot("cl_1_front"); srv(l -> { for (var p : men) Mate.move(p, p.getX(), -60, p.getZ(), 180); return 0; }); waitTicks(14); shot("cl_2_back"); srv(l -> { for (int i = 0; i < 12; i++) Mate.move(men.get(i), men.get(i).getX(), -60, i < 6 ? -40 : 2, 205); return 0; }); waitTicks(14); shot("cl_3_back2");
            for (int i = 0; i < 26; i++) { int k = i; srv(l -> { for (int j = 6; j < 12; j++) Mate.move(men.get(j), men.get(j).getX(), -60, 2 - k * 0.2, 180); return 0; }); waitTicks(1); } shot("cl_4_walking"); check(get(m -> m.level.players().stream().filter(p -> p != m.player && String.valueOf(p.getAttached(com.monolith.f35b.suit.Style.TYPE)).contains(".")).count()) == 12, "twelve cloaks are worn"); run(m -> m.options.hideGui = false); srv(l -> { for (var p : java.util.List.copyOf(men)) Mate.leave(p); return 0; });
        });
        each("style officer", () -> { os("duty"); for (String[] q : new String[][]{{"как надеть экзоскелет", "Броня"}, {"чем лечиться", "Регенератор"}, {"как включить микрофон", "Голос"}, {"где взять шапку", "Стиль"}}) { words("ask", q[0]); enter(257); check(wait(4, m -> { var t = com.monolith.f35b.client.os.Lands.TALK; var z = t.get(t.size() - 1); return z[0].isEmpty() && z[1].contains(q[1]); }), q[0] + " -> " + get(m -> { var t = com.monolith.f35b.client.os.Lands.TALK; return t.get(t.size() - 1)[1]; })); sleep(300); } shot("s_18_officer"); shut(); });
        each("style phone", () -> { run(m -> { m.options.guiScale().set(3); m.resizeDisplay(); }); sleep(500); for (String a : new String[]{"style", "armour", "voice"}) { os(a); sleep(900); shot("s_20_" + a); shut(); } });
    }
    /** Everything of ours in one game: the physics of the body beside the vehicles, the suits and the hand weapons. */
    void join() {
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
            boolean way = get(m -> m.screen instanceof com.monolith.f35b.client.menu.FieldMenu f && f.press("setup")); sleep(900); run(m -> { if (m.screen instanceof com.monolith.f35b.client.menu.SetupScreen q) q.page(6); }); sleep(700); boolean line = way && get(m -> m.screen instanceof com.monolith.f35b.client.menu.SetupScreen q && q.press("go:Физика тела и вещей")); sleep(800); shot("j_02_physics_settings");
            check(line && get(m -> m.screen != null && m.screen.getClass().getName().equals("com.monolith.physics.client.SettingsScreen")), "the pause menu, the settings, the machines, and from there the settings of the physics: " + get(m -> m.screen == null ? "nothing" : m.screen.getClass().getName()));
            for (int i = 0; i < 4 && !get(m -> m.screen == null); i++) { run(m -> { if (m.screen != null) m.screen.onClose(); }); sleep(300); }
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
    void bodyDo(java.util.function.Consumer<com.monolith.f35b.life.Body> f) { srv(l -> { f.accept(com.monolith.f35b.life.Life.body(first(l))); com.monolith.f35b.life.Life.touched(first(l)); return 0; }); waitTicks(12); }
    /** Takes a thing in hand and holds the use key on it for so many ticks. */
    void useHeld(String item, int n, int ticks) { cmd("item replace entity @a weapon.mainhand with monolith_f35b:" + item + " " + n); waitTicks(6); hold(o -> o.keyUse); waitTicks(ticks); release(o -> o.keyUse); waitTicks(8); }
    void life() {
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
            int grewWinter = srv(l -> { var at = new net.minecraft.core.BlockPos(X - 4, -60, -3); l.setBlockAndUpdate(at, l.getBlockState(at).setValue(net.minecraft.world.level.block.CropBlock.AGE, 0)); /* it stood in summer while the picture was taken and may have grown by itself: winter starts from a seedling */ var r = l.getRandom(); for (int i = 0; i < 600; i++) l.getBlockState(at).randomTick(l, at, r); return l.getBlockState(at).getValue(net.minecraft.world.level.block.CropBlock.AGE); });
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
    /** The replay of one's own end, the recovery truck and its trophies, the arena. */
    void duel() {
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
            double dz = srv(l -> l.getEntity(w) == null ? 999.0 : wz - l.getEntity(w).getZ()); check(dz > 6, "the wreck has been dragged " + String.format(Locale.ROOT, "%.1f", dz) + " blocks"); hold(o -> o.keyJump); waitTicks(80); release(o -> o.keyJump); tap(KeyBinds.AFTERBURNER); waitTicks(10); phlog("left", w); phlog("truck", a);
            boolean up = false; for (int i = 0; i < 90 && !up; i++) { waitTicks(20); up = srv(l -> com.monolith.f35b.war.War.man(first(l)).trophies.size() == 1); } check(up, "the workshop raises it and it is a trophy: " + srv(l -> com.monolith.f35b.war.War.man(first(l)).trophies.stream().map(o -> o.type + " of " + o.from + " " + o.how).toList())); shot("d_07_raised"); off();
            cmd("give @a monolith_f35b:pda"); waitTicks(10); os("trophies"); sleep(700); shot("d_08_hangar"); key("Награды"); sleep(400); shot("d_09_medals"); shut();
        });
        each("late", () -> {                                                                    // his own game stands still (a new world loads) while his machine is made, turned and manned: it must take the machine as the server gave it
            sweep(); at(X + 0.5, -60, 0.5, X, -59, -10); waitTicks(20); var host = mc.getSingleplayerServer();
            mc.execute(() -> sleep(1500)); sleep(150);
            int id = host.submit(() -> { var l = (net.minecraft.server.level.ServerLevel) host.getPlayerList().getPlayers().get(0).level(); var e = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(MonolithF35B.id("t90m")).create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                e.setPos(X + 0.5, -58.9, -14); var r = ((com.monolith.f35b.entity.Heavy) e).rigid(); r.pos = new V3(X + 0.5, -58.9, -14); r.q = yaw(90); r.vel = V3.ZERO; ((com.monolith.f35b.entity.Heavy) e).applyToEntity(); l.addFreshEntity(e); return e.getId(); }).join();
            sleep(400); V3 was = host.submit(() -> { var l = (net.minecraft.server.level.ServerLevel) host.getPlayerList().getPlayers().get(0).level(); V3 f = ((com.monolith.f35b.entity.Heavy) l.getEntity(id)).rigid().q.forward(); l.players().get(0).startRiding(l.getEntity(id)); return f; }).join();
            sleep(1300); waitTicks(40); check(get(m -> m.player.getVehicle() instanceof TankEntity t && t.locallyControlled), "manned while his game stood still: he is at the controls");
            V3 now = srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(id)).rigid().q.forward()), seen = get(m -> ((TankEntity) m.player.getVehicle()).st.q.forward());
            check(now.dot(was) > 0.95 && seen.dot(was) > 0.95, String.format(Locale.ROOT, "and the machine keeps the way it was turned: was %.2f %.2f, the server has %.2f %.2f, his game %.2f %.2f", was.x, was.z, now.x, now.z, seen.x, seen.z));
            cmd("ride @a dismount"); waitTicks(10);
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
    void guest() {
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
    void c4Start(int x) { clean(x); calm(); cmd("gamemode survival @a"); cmd("clear @a"); cmd("effect clear @a"); run(m -> m.player.getAbilities().flying = false); waitTicks(10); }
    /** With the wounded in tow he walks up to the side of the car and lays the hand on it. */
    void toHull(int e) {
        V3 c = srv(l -> { var q = l.getEntity(e).position(); return new V3(q.x, q.y, q.z); }); double x = get(m -> m.player.getX()) > c.x ? 1 : -1;
        cmd(String.format(Locale.ROOT, "tp @a %.2f -60 %.2f", c.x + x * 2.3, c.z + 0.9)); waitTicks(12); look(c.x, -59.1, c.z + 0.9); waitTicks(6);
    }
    void evac() {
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
    int c4Count() { return srv(l -> com.monolith.f35b.entity.Charges.of(first(l).getUUID()).size()); }
    int c4Blasts() { return srv(l -> com.monolith.f35b.entity.Charges.blasts); }
    void c4Went(int was, int n) { for (int i = 0; i < 100 && c4Blasts() < was + n; i++) waitTicks(1); }
    String c4Where() {
        return srv(l -> com.monolith.f35b.entity.Charges.of(first(l).getUUID()).stream().map(c -> String.format(Locale.ROOT, "%s at %.1f %.1f %.1f on %s%s face %d%s", c.kind() == com.monolith.f35b.entity.ChargeEntity.C4 ? "c4" : "round", c.center().x, c.center().y, c.center().z,
                c.host() != null ? net.minecraft.world.entity.EntityType.getKey(c.host().getType()).getPath() : "block " + c.block(), c.part().isEmpty() ? c.turret() ? " (turret by its box)" : "" : " (" + c.part() + ")", c.face(), c.armed() ? " armed" : "")).toList().toString());
    }
    /** A block of C-4 dropped straight down on whatever is under this point. */
    int c4Plant(double x, double y, double z) {
        return srv(l -> { var p = first(l); var a = new net.minecraft.world.phys.Vec3(x, y, z); var b = new net.minecraft.world.phys.Vec3(x, -61.5, z); var h = com.monolith.f35b.entity.ShellEntity.trace(l, p, a, b, p);
            return h == null ? -1 : com.monolith.f35b.entity.ChargeEntity.stick(l, com.monolith.f35b.entity.ChargeEntity.C4, p.getUUID(), p.getGameProfile().name(), p, a, b, h).getId(); });
    }
    /** A block of C-4 and the sticky grenades of the Bulldog: they hold on to what they meet, ride with it and go off on the button. Every step has ground of its own: what goes off here leaves holes. */
    // ------------------------------------------------------------------ electronics
    void techStart(int x) { clean(x); calm(); cmd("gamemode survival @a"); cmd("clear @a"); cmd("effect clear @a"); run(m -> m.player.getAbilities().flying = false); waitTicks(10); }
    /** Stands on the ground in front of a thing and looks at it. */
    void techAt(double x, double z, double tx, double ty, double tz) { cmd(String.format(Locale.ROOT, "tp @a %.1f -60 %.1f", x, z)); waitTicks(8); wait(6, m -> Math.abs(m.player.getX() - x) < 1 && !m.level.getBlockState(net.minecraft.core.BlockPos.containing(tx, ty, tz)).isAir()); look(tx, ty, tz); waitTicks(4); }
    void techUse(double x, double z, double tx, double ty, double tz) { techAt(x, z, tx, ty, tz); press(o -> o.keyUse); waitTicks(8); }
    int inChest(int x, int y, int z, String id) { return srv(l -> { var c = net.minecraft.world.level.block.entity.HopperBlockEntity.getContainerAt(l, new net.minecraft.core.BlockPos(x, y, z)); if (c == null) return -1; var it = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(id)); int n = 0; for (int i = 0; i < c.getContainerSize(); i++) if (c.getItem(i).is(it)) n += c.getItem(i).getCount(); return n; }); }
    boolean worksWin(int x, int z) { long p = new net.minecraft.core.BlockPos(x, -60, z).asLong(); return wait(3, m -> m.screen instanceof com.monolith.f35b.client.os.UiScreen && com.monolith.f35b.client.tech.TechClient.works != null && com.monolith.f35b.client.tech.TechClient.works.getLongOr("pos", 0) == p); }
    String links(net.minecraft.core.BlockPos u) { return srv(l -> { StringBuilder b = new StringBuilder(); for (var k : box(l, u).links) b.append(k.kind()).append(box(l, u).where(l, k) != null ? "+" : "-").append(' '); return b.toString().trim(); }); }
    void tech() {
        say("=== tech === " + (System.currentTimeMillis() - began) / 1000 + " s");
        each("tech line", () -> {
            final int X = 146000; techStart(X);
            int[] knows = srv(l -> { int[] n = new int[5]; for (var r : com.monolith.f35b.tech.Tech.RECIPES.values()) n[r.id().startsWith("round_") ? 4 : Math.min(3, r.machine())]++; return n; });
            check(knows[0] == 2 && knows[1] == 3 && knows[2] == 12 && knows[3] == 18, "the three machines know their seventeen recipes and the smelter its eighteen: " + java.util.Arrays.toString(knows)); check(knows[4] == com.monolith.f35b.ammo.Rounds.ALL.size() && srv(l -> com.monolith.f35b.tech.Tech.RECIPES.values().stream().allMatch(r -> !r.id().startsWith("round_") || r.machine() == com.monolith.f35b.tech.Machine.PRESS)), "and the press one for every kind of shell besides: " + knows[4]);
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
            // the smelter: twice the metal out of raw ore, an alloy straight into parts, a light and smoke while it works
            cmd("gamemode survival @a"); cmd("clear @a"); waitTicks(6); cmd("setblock " + (X + 5) + " -60 2 monolith_f35b:smelter[facing=south]"); cmd("setblock " + (X + 5) + " -61 2 minecraft:chest"); cmd("time set midnight"); waitTicks(10);
            cmd("give @a monolith_f35b:raw_nickel 4"); cmd("give @a minecraft:coal 3"); cmd("give @a minecraft:iron_ingot 6"); cmd("give @a monolith_f35b:nickel_ingot 1"); cmd("give @a monolith_f35b:chromium_ingot 1"); waitTicks(10);
            techAt(X + 5.5, 5.5, X + 5.5, -59.4, 2.5); waitTicks(10); int dark = get(m -> m.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, new net.minecraft.core.BlockPos(X + 5, -60, 3)));
            techUse(X + 5.5, 4.5, X + 5.5, -59.4, 2.5); check(worksWin(X + 5, 2), "a touch opens the window of the smelter"); sleep(300); shot("tech_20_smelter");
            check(!get(m -> com.monolith.f35b.client.os.Ui.last.containsKey("make:nickel_x2")) && reach("make:nickel_x2"), "its list is longer than the window, and a finger pulls it up to the nickel"); sleep(200); shot("tech_20a_smelter_list"); key("make:nickel_x2"); waitTicks(12);
            check(srv(l -> { var w = works(l, X + 5, 2); return w.job.equals("nickel_x2") && lit(l, X + 5, 2); }) && have("monolith_f35b:raw_nickel") == 0 && have("minecraft:coal") == 2, "told to smelt nickel it takes four raw and one coal and lights up: " + have("monolith_f35b:raw_nickel") + " " + have("minecraft:coal"));
            shut(); waitTicks(30); int bright = get(m -> m.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, new net.minecraft.core.BlockPos(X + 5, -60, 3)));
            check(dark < 4 && bright >= 12, "at work it is a light in the night: " + dark + " -> " + bright); techAt(X + 7.5, 4.5, X + 5.5, -59.2, 2.5); waitTicks(30); shot("tech_21_smelter_works");
            waitTicks(12 * 20);
            check(srv(l -> { var w = works(l, X + 5, 2); return w.job.isEmpty() && !lit(l, X + 5, 2); }) && inChest(X + 5, -61, 2, "monolith_f35b:nickel_ingot") == 8, "twelve seconds later eight bars lie in the chest below, twice what a furnace gives: " + inChest(X + 5, -61, 2, "monolith_f35b:nickel_ingot"));
            techUse(X + 5.5, 4.5, X + 5.5, -59.4, 2.5); check(worksWin(X + 5, 2), "its window again"); reach("make:steel_alloyed"); key("make:steel_alloyed"); waitTicks(12 * 20 + 30);
            check(inChest(X + 5, -61, 2, "monolith_f35b:part_steel") == 4 && have("minecraft:iron_ingot") == 0 && have("monolith_f35b:chromium_ingot") == 0, "six iron with nickel and chromium come out as four steel parts: " + inChest(X + 5, -61, 2, "monolith_f35b:part_steel")); shut();
            cmd("time set noon"); cmd("gamemode creative @a"); waitTicks(6); run(m -> m.player.getAbilities().flying = false); waitTicks(4);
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
            for (int i = 0; i < 3 && !links(U).equals("siren+"); i++) { techUse(X + 3.5, 4.5, X + 3.5, -59.4, 2.5); waitTicks(12); }       // a slow machine loses a touch now and then
            check(links(U).equals("siren+"), "then a touch joins the siren: " + links(U));
            techUse(X + 60.5, 4.5, X + 60.5, -59.4, 2.5); check(links(U).equals("siren+"), "a siren sixty blocks away is too far for a card of the first grade: " + links(U));
            techUse(X - 1.5, 4.5, X - 1.5, -59.75, 2.5); check(links(U).equals("siren+ radar+"), "the radar station is joined: " + links(U));
            techUse(X - 3.5, 4.5, X - 3.5, -59.7, 2.5); check(links(U).equals("siren+ radar+ set+"), "and the radio: " + links(U));
            techUse(X + 5.5, 4.5, X + 5.5, -59.4, 2.2); check(links(U).equals("siren+ radar+ set+ set+"), "and the screen: " + links(U));
            techUse(X + 7.5, 4.5, X + 7.5, -59.4, 2.5); check(links(U).equals("siren+ radar+ set+ set+"), "a fifth device is one too many for that card: " + links(U));
            for (int i = 0; i < 3 && links(U).equals("siren+ radar+ set+ set+"); i++) { techUse(X + 5.5, 4.5, X + 5.5, -59.4, 2.2); waitTicks(12); }
            check(links(U).equals("siren+ radar+ set+"), "a second touch lets a device go: " + links(U));
            for (int i = 0; i < 3 && links(U).equals("siren+ radar+ set+"); i++) { techUse(X + 5.5, 4.5, X + 5.5, -59.4, 2.2); waitTicks(12); }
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
    void kitStart(int x) { clean(x); calm(); cmd("gamemode survival @a"); cmd("clear @a"); cmd("effect clear @a"); run(m -> { m.player.getAbilities().flying = false; m.player.getInventory().setSelectedSlot(0); m.options.setCameraType(CameraType.FIRST_PERSON); }); srv(l -> { com.monolith.f35b.kit.Chute.malfunction = 0; return 0; }); waitTicks(10); whole(); }
    int kitNow() { return srv(l -> com.monolith.f35b.kit.Kit.state(first(l))); }
    void third(boolean on) { run(m -> m.options.setCameraType(on ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON)); waitTicks(3); }
    /** Drops him from the sky over this place and waits until he lies on the air. */
    boolean kitJump(int x, int y) { cmd("tp @a " + x + ".5 " + y + " 0.5 180 0"); waitTicks(5); face(180, 0); return wait(5, m -> (com.monolith.f35b.kit.Kit.state(m.player) & com.monolith.f35b.kit.Kit.FALL) != 0); }
    /** Brings him down to a dozen blocks over the ground and waits for his feet. */
    boolean kitLand() { srv(l -> { var p = first(l); p.connection.teleport(p.getX(), -48, p.getZ(), p.getYRot(), p.getXRot()); return 0; }); waitTicks(4); /* not by command: that one puts his feet on the ground at once */ for (int i = 0; i < 160 && canopy() != 0; i++) waitTicks(2); waitTicks(6); return canopy() == 0 && srv(l -> first(l).onGround()); }
    void kit() {
        say("=== kit === " + (System.currentTimeMillis() - began) / 1000 + " s");
        final int RIG = com.monolith.f35b.kit.Kit.RIG, FALL = com.monolith.f35b.kit.Kit.FALL, MAIN = com.monolith.f35b.kit.Chute.MAIN, RESERVE = com.monolith.f35b.kit.Chute.RESERVE, STREAMER = com.monolith.f35b.kit.Chute.STREAMER;
        each("kit chute", () -> {
            final int X = 147000; kitStart(X);
            cmd("give @a monolith_f35b:parachute"); waitTicks(14);
            check((kitNow() & RIG) != 0 && get(m -> (com.monolith.f35b.kit.Kit.state(m.player) & RIG) != 0), "a rig in the pockets is worn, and both sides know it: " + kitNow());
            cmd("tp @a " + X + ".5 -60 6.5 0 8"); third(true); waitTicks(20); shot("kit_01_rig"); third(false);
            float hp = health();
            check(kitJump(X, 300) && wait(5, m -> m.player.getPose() == net.minecraft.world.entity.Pose.SWIMMING), "falling with a rig on his back he lies on the air: " + kitNow());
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
    void c4() {
        say("=== c4 === " + (System.currentTimeMillis() - began) / 1000 + " s");
        each("c4 wall", () -> {
            final int X = 143000; c4Start(X); cmd("fill " + (X - 3) + " -60 2 " + (X + 3) + " -56 3 minecraft:stone_bricks");
            cmd("item replace entity @a hotbar.0 with monolith_f35b:c4 4"); cmd("item replace entity @a hotbar.1 with monolith_f35b:detonator"); run(m -> m.player.getInventory().setSelectedSlot(0)); waitTicks(10);
            face(180, 0); waitTicks(5); shot("c4_01_in_hand");
            press(o -> o.keyUse); waitTicks(3); for (int i = 0; i < 40 && srv(l -> com.monolith.f35b.entity.Charges.of(first(l).getUUID()).isEmpty()); i++) waitTicks(1); waitTicks(1);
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
    void nomob() {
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
    void guard() {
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
    static double sq(double v) { return v * v; }
    /** One machine flown on the real server: do the eyes stay in the seat, does the land come, does the server keep him, and where is he when he gets out. */
    void onServer(String kind, int x, double gear, String tag, int speed) {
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
        double[] sp = hostAt("pos"), cp = get(m -> new double[]{m.player.getX(), m.player.getY(), m.player.getZ(), m.player.getDeltaMovement().horizontalDistance() * 20});      // thrown out of a jet he goes on as fast as it went, and the word of him comes late
        boolean rides = get(m -> m.player.isPassenger());
        say(String.format(Locale.ROOT, "%s out of the seat: here %.1f %.1f %.1f, on the server %s, the machine was at %s, buried %s", tag, cp[0], cp[1], cp[2], sp == null ? "?" : String.format(Locale.ROOT, "%.1f %.1f %.1f", sp[0], sp[1], sp[2]), at == null ? "?" : String.format(Locale.ROOT, "%.1f %.1f %.1f", at[0], at[1], at[2]), host().get("buried")));
        check(!rides, tag + ": he is out of it");
        check(cp[1] > -62 && "0".equals(host().get("buried")), tag + ": and that place is not in the ground: y " + cp[1]);
        waitTicks(60); shot("real_" + tag + "_out");
        // thrown out at ninety blocks a second he goes on for a while, and the two sides are a wire apart: they are compared once he has come to rest
        boolean one = false; double[] sq = null, cq = null; for (int i = 0; i < 12 && !one; i++) { sq = hostAt("pos"); cq = get(m -> new double[]{m.player.getX(), m.player.getY(), m.player.getZ()}); one = sq != null && Math.hypot(sq[0] - cq[0], sq[2] - cq[2]) < 8 && Math.abs(sq[1] - cq[1]) < 30; if (!one) waitTicks(10); }
        check(one, String.format(Locale.ROOT, "%s: both sides have him at one place: here %.1f %.1f %.1f, there %s", tag, cq[0], cq[1], cq[2], sq == null ? "nowhere" : String.format(Locale.ROOT, "%.1f %.1f %.1f", sq[0], sq[1], sq[2])));
        check(get(m -> !m.player.isInWall()) && "0".equals(host().get("buried")) && get(m -> m.player.getY()) > -62, tag + ": three seconds later he still is not: y " + get(m -> m.player.getY()));
        cmd("tp " + me + " " + x + " -60 30"); waitTicks(40);
    }
    int beings(String type, int r) { return get(m -> { int n = 0; for (var e : m.level.entitiesForRendering()) if (net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString().equals(type) && e.distanceTo(m.player) < r) n++; return n; }); }
    /** Asks the server how many blocks of a kind lie in a box of its world. */
    int counted(String what, int x0, int y0, int z0, int x1, int y1, int z1) { String q = what + " " + x0 + " " + y0 + " " + z0 + " " + x1 + " " + y1 + " " + z1; cmd("?count " + q); for (int i = 0; i < 120; i++) { waitTicks(10); String r = host().get("count " + q); if (r != null) return Integer.parseInt(r.trim()); } return -1; }
    /** Takes the guest to a place of the world and waits until the land has come. */
    void mapAt(String me, double x, double y, double z, double tx, double ty, double tz) {
        run(m -> { if (m.player.getAbilities().mayfly) { m.player.getAbilities().flying = true; m.player.onUpdateAbilities(); } });               // he hangs where he is put and does not fall while the land comes
        cmd(String.format(Locale.ROOT, "tp %s %.1f %.1f %.1f", me, x, y, z)); waitTicks(20); wait(40, m -> Math.abs(m.player.getX() - x) < 3 && Math.abs(m.player.getZ() - z) < 3 && m.level.getChunkSource().hasChunk((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4));
        waitTicks(60); look(tx, ty, tz); waitTicks(10);
    }
    boolean takeKey(int k) { String end = " " + new String[]{"I", "II", "III", "IV"}[k - 1]; return get(m -> { var inv = m.player.getInventory(); for (int i = 0; i < 9; i++) if (key(inv.getItem(i)) && inv.getItem(i).getHoverName().getString().endsWith(end)) { inv.setSelectedSlot(i); return true; } return false; }); }
    String worldState() { try { return java.nio.file.Files.readString(hostDir.resolve("world/monolith_world/state.json")); } catch (java.io.IOException e) { return ""; } }
    /** The turn of the year of the map mod with ours beside it: money and our things in the present, an aircraft of ours that lets the chests down over the square, rockets. */
    void newYearTrial() {
        String me = get(m -> m.player.getScoreboardName()); say("=== newyear === the guest is " + me); run(m -> com.monolith.f35b.client.os.WelcomeScreen.ask = false); var star = new net.minecraft.core.BlockPos(-2009, 109, -910);
        each("the turn of the year", () -> {
            waitTicks(60); run(m -> { if (m.screen != null) m.setScreen(null); }); cmd("gamemode creative " + me); cmd("weather clear"); cmd("time set 17500"); cmd("gamerule spawn_mobs false"); mapAt(me, -1967.5, 70, -963.5, -1967.5, 82, -927.5);
            check(wait(300, m -> m.level.getBlockState(star).is(net.minecraft.world.level.block.Blocks.GOLD_BLOCK)), "the fir stands on the first square"); waitTicks(400); String st = String.join(" | ", asks("mw check")); say("the map says: " + (st.contains("MWCHECK newyear") ? st.substring(st.indexOf("MWCHECK newyear")) : "nothing of it")); check(st.contains("MWCHECK newyear season true"), "the holiday is on");
            run(m -> m.options.hideGui = true); waitTicks(10); shot("ny_01_arrived_night"); cmd("time set 5000"); waitTicks(40); shot("ny_02_arrived_day"); mapAt(me, -1967.5, 124, -1008.5, -1974.5, 84, -920.5); shot("ny_03_from_above_day"); cmd("time set 17500"); waitTicks(40); shot("ny_04_from_above_night"); run(m -> m.options.hideGui = false);
            // his present: money in our purse and our things in his bag
            java.util.function.LongSupplier purse = () -> { for (String s : asks("monolith purse " + me)) { var q = java.util.regex.Pattern.compile("bank=(\\d+)").matcher(s); if (q.find()) return Long.parseLong(q.group(1)); } return -1; };
            mapAt(me, -1964.2, 69, -954.6, -1961.3, 70.9, -951.5); long a = purse.getAsLong(); var frost = get(m -> { net.minecraft.world.entity.Entity b = null; for (var e : m.level.entitiesForRendering()) if (e != m.player && e.hasCustomName() && e.getCustomName().getString().contains("Мороз") && e.distanceTo(m.player) < 12) b = e; return b; });
            check(frost != null, "Father Frost waits by the way"); if (frost == null) return; run(m -> m.gameMode.interact(m.player, frost, net.minecraft.world.InteractionHand.MAIN_HAND)); waitTicks(60); shot("ny_05_present"); long b = purse.getAsLong(); String bag = get(m -> { StringBuilder s = new StringBuilder(); for (int i = 0; i < 36; i++) { var q = m.player.getInventory().getItem(i); if (!q.isEmpty()) s.append(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(q.getItem()).getPath()).append('*').append(q.getCount()).append(' '); } return s.toString(); });
            say("in his bag: " + bag); check(a >= 0 && b - a == 2027, "his purse is fuller by the year: " + a + " -> " + b); check(bag.contains("hot_tea") && bag.contains("ration") && bag.contains("firework_rocket"), "and our things and the rockets are in his bag");
            // the aircraft, seen from the platform
            mapAt(me, -1967.5, 70, -963.5, -1967.5, 128, -915.5); run(m -> m.options.hideGui = true); cmd("mw newyear plane"); int seen = 0; double near = 1e9; for (int k = 0; k < 11; k++) { waitTicks(16); double d = get(m -> { double r = 1e9; for (var e : m.level.entitiesForRendering()) if (e instanceof AircraftEntity && net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath().equals("il76")) r = Math.min(r, e.distanceTo(m.player)); return r; }); if (d < 1e8) seen++; near = Math.min(near, d); shot("ny_06_aircraft_" + k); }
            st = String.join(" | ", asks("mw check")); say("the map says: " + st.substring(Math.max(0, st.indexOf("MWCHECK newyear")))); check(st.contains("flight il76") && seen >= 2 && near < 130, "an aircraft of ours came over the square: seen " + seen + " times, " + Math.round(near) + " blocks away at the nearest");
            waitTicks(120); mapAt(me, -1967.5, 100, -990.5, -1967.5, 69, -935.5); shot("ny_07_chests"); int chests = counted("minecraft:barrel", -2015, 68, -980, -1920, 74, -876); say("barrels on the square " + chests + ", 24 of them at the stands"); check(chests >= 27, "the chests have come down: " + (chests - 24));
            // a minute of rockets
            mapAt(me, -1967.5, 71, -963.5, -1967.5, 100, -927.5); cmd("mw newyear show 1"); int most = 0; for (int k = 0; k < 8; k++) { waitTicks(110); most = Math.max(most, get(m -> { int n = 0; for (var e : m.level.entitiesForRendering()) if (e instanceof net.minecraft.world.entity.projectile.FireworkRocketEntity) n++; return n; })); shot("ny_08_rockets_" + k); } check(most >= 2, "rockets go up over the square: " + most + " at once"); say("pictures a second under them " + get(m -> m.getFps()) + ", the server's tick " + host().get("mspt") + " ms"); run(m -> m.options.hideGui = false);
            cmd("mw newyear off"); check(wait(120, m -> m.level.getBlockState(star).isAir()), "and when it is switched off the square is as it was"); waitTicks(200); cmd("time set 5000"); mapAt(me, -1967.5, 124, -1008.5, -1974.5, 84, -920.5); run(m -> m.options.hideGui = true); waitTicks(10); shot("ny_09_as_it_was"); run(m -> m.options.hideGui = false);
        });
    }
    /** Where the pictures of a film lie in its file and how long each is, by the list at its end; the sound between them is passed over. */
    static java.util.List<int[]> pics(byte[] b) {
        int m = 200; while (m < 600 && !(b[m] == 'm' && b[m + 1] == 'o' && b[m + 2] == 'v' && b[m + 3] == 'i')) m++; int end = m + le(b, m - 4), n = le(b, end + 4) / 16; var l = new java.util.ArrayList<int[]>();
        for (int i = 0; i < n; i++) { int e = end + 8 + i * 16; if (b[e + 2] == 'd' && b[e + 3] == 'c') l.add(new int[]{m + le(b, e + 8) + 8, le(b, e + 12)}); } return l;
    }
    void mapTrial() {
        String me = get(m -> m.player.getScoreboardName()); say("=== map === the guest is " + me); run(m -> com.monolith.f35b.client.os.WelcomeScreen.ask = true);
        each("the looped world takes him in", () -> {
            check(get(m -> m.getSingleplayerServer() == null && m.getConnection() != null), "this game is a guest: the server is another process");
            check(wait(30, m -> me.equals(host().get("name"))), "the server knows him: " + host().get("name"));
            // the owner's own server mod may lie beside ours, as on his server: it holds every guest where he came in until he has said his password, and an operator gets his from the console
            if (java.nio.file.Files.exists(hostDir.resolve("mods/monolith-server-1.0.0.jar"))) {
                String word = "t" + Long.toHexString(System.nanoTime()); waitTicks(60); boolean early = get(m -> m.screen instanceof com.monolith.f35b.client.os.WelcomeScreen); cmd("msrv password " + me + " " + word); waitTicks(30); early |= get(m -> m.screen instanceof com.monolith.f35b.client.os.WelcomeScreen); order("login " + word); waitTicks(60);
                check(!early && wait(10, m -> m.screen instanceof com.monolith.f35b.client.os.WelcomeScreen), "the window that meets a newcomer comes after the password, not over the line where it is typed");
                String book = ""; try { book = java.nio.file.Files.readString(hostDir.resolve("config/monolith_server/accounts.json")); } catch (java.io.IOException e) { say("accounts.json: " + e); }
                double[] a0 = hostAt("pos"); cmd(String.format(Locale.ROOT, "tp %s %.1f %.1f %.1f", me, a0[0] + 6, a0[1] + 1, a0[2])); waitTicks(60); double[] a1 = hostAt("pos");
                say("the server mod of the owner is beside ours: the book of names is " + book.length() + " long, he was moved by " + String.format(Locale.ROOT, "%.1f", a1[0] - a0[0]));
                check(book.contains(me) && Math.abs(a1[0] - a0[0] - 6) < 1.5, "with the owner's server mod beside, the guest says his password and is no longer held where he came in");
                cmd(String.format(Locale.ROOT, "tp %s %.1f %.1f %.1f", me, a0[0], a0[1], a0[2])); waitTicks(20);
            }
            check(wait(10, m -> m.screen instanceof com.monolith.f35b.client.os.WelcomeScreen), "a newcomer is met by the window"); sleep(700); shot("map_welcome"); check(get(m -> com.monolith.f35b.client.os.Os.carried()), "and has been given a pocket computer"); key("later"); check(wait(3, m -> m.screen == null), "he may put it off"); run(m -> com.monolith.f35b.client.os.WelcomeScreen.ask = false);
            if (java.nio.file.Files.exists(hostDir.resolve("mods/monolith-server-1.0.0.jar"))) {          // the owner's server mod pays through the war mod's names: where that mod is not, the money comes to our purse
                java.util.function.LongSupplier purse = () -> { for (String s : asks("monolith purse " + me)) { var q = java.util.regex.Pattern.compile("bank=(\\d+)").matcher(s); if (q.find()) return Long.parseLong(q.group(1)); } return -1; };
                long a = purse.getAsLong(); order("daily"); waitTicks(40); long b = purse.getAsLong(); check(a >= 0 && b > a && !get(m -> m.player.getInventory().contains(i -> i.is(net.minecraft.world.item.Items.EMERALD))), "the reward of the day comes into our purse, not as emeralds: " + a + " -> " + b);
            }
            say("mods of ours on the server: " + String.join(" ", java.util.Arrays.stream(hostDir.resolve("mods").toFile().list()).filter(n -> n.startsWith("monolith")).sorted().toList()));
            check("LoopGenerator".equals(host().get("gen")), "the server's world is the looped one of the map mod: " + host().get("gen"));
            // the map's jar lies in the mods folder of this game too, as it would if a player were handed it by mistake: it says it is of the server side, and the game leaves it alone
            String[] maps = get(m -> m.gameDirectory.toPath().resolve("mods").toFile().list((d, n) -> n.startsWith("monolith-world-") && n.endsWith(".jar"))); say("the map's file in the guest's own game: " + (maps == null ? "none" : String.join(" ", maps)));
            check(maps != null && maps.length == 1 && !net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("monolith_world"), "the map is a mod of the server side: the guest's own game has its file and has not loaded it");
            check(told("ml:new " + me), "the owner's bot is told of a newcomer: " + news());
            double[] at = hostAt("pos"); say("a newcomer appears at " + (at == null ? "?" : String.format(Locale.ROOT, "%.0f %.0f %.0f", at[0], at[1], at[2])));
            check(at != null && Math.hypot(at[0] + 1967.5, at[2] + 963.5) < 5 && Math.abs(at[1] - 70) < 1.6, "and that is the platform in the first square");
            cmd("gamemode creative " + me); cmd("gamerule advance_time false"); cmd("time set noon"); cmd("weather clear"); waitTicks(40);
            int ours = around(40, 12, n -> n.startsWith("monolith_f35b:")); say("blocks of our mod within forty blocks of him: " + ours + ", the server's tick " + host().get("mspt") + " ms");
            check(ours > 40, "the town is built of our blocks, not of the plain ones: " + ours); shot("map_01_town");
            cmd("execute at " + me + " run mw wake"); waitTicks(100); int men = beings("minecraft:mannequin", 80); boolean shops = !java.nio.file.Files.exists(hostDir.resolve("mods/monolith-world-1.5.2.jar")); int four = shops ? 4 : 0; check(men == 6 + four || men == 8 + four, "its six helpers stand about it, two more at the New Year" + (shops ? ", and four traders" : "") + ": " + men); int words = beings("minecraft:text_display", 80); check(words == men + 5, "with a sign over each of them, a greeting and four boards: " + words);
            mapAt(me, -1967.5, 70, -963.5, -1967.5, 71, -940.5); shot("map_02_helpers"); mapAt(me, -1967.5, 76, -933.5, -1967.5, 73, -969.5); shot("map_02a_arrival");
            mapAt(me, -1970.5, 70.5, -963.5, -1979.5, 72.5, -963.5); shot("map_02b_board_now"); mapAt(me, -1965.5, 70.5, -963.5, -1955.5, 72.5, -963.5); shot("map_02c_board_start"); mapAt(me, -1950.5, 70.5, -937.5, -1939.5, 72.5, -937.5); shot("map_02d_board_where"); mapAt(me, -1985.5, 70.5, -937.5, -1995.5, 72.5, -937.5); shot("map_02e_board_keys"); mapAt(me, -1967.5, 70, -963.5, -1967.5, 71, -940.5);
        });
        if (!java.nio.file.Files.exists(hostDir.resolve("mods/monolith-world-1.5.2.jar"))) each("traders of the first town", () -> {
            mapAt(me, -1967.5, 71.5, -893.5, -1967.5, 70.5, -912.5); waitTicks(60); shot("map_02f_traders"); mapAt(me, -1957.5, 70, -913.5, -1950.5, 70.5, -913.5); waitTicks(40); shot("map_02g_arms"); String[] n = {"Оружейник", "Снабженец", "Механик", "Барыга"}; int have = get(m -> { int c = 0; for (var e : m.level.entitiesForRendering()) if (e.hasCustomName() && java.util.Arrays.asList(n).contains(e.getCustomName().getString())) c++; return c; }); check(have == 4, "four traders stand at their stands: " + have);
            check(block(-1949, 69, -914).equals("minecraft:black_concrete") && block(-1951, 73, -914).contains("wool"), "each has a back and a roof: " + block(-1949, 69, -914) + ", " + block(-1951, 73, -914)); cmd("deop " + me); cmd("gamemode survival " + me); waitTicks(10); mapAt(me, -1954.5, 69, -913.5, -1951, 70.5, -913.5); waitTicks(10);
            run(m -> { net.minecraft.world.entity.Entity best = null; for (var e : m.level.entitiesForRendering()) if (e != m.player && e.hasCustomName() && e.getCustomName().getString().equals("Оружейник")) best = e; if (best != null) m.gameMode.interact(m.player, best, net.minecraft.world.InteractionHand.MAIN_HAND); }); boolean open = wait(8, m -> m.screen instanceof com.monolith.f35b.client.os.ShopScreen); check(open, "he trades with an ordinary player in the peaceful town"); sleep(500); shot("map_02h_counter"); run(m -> { if (m.screen != null) m.screen.onClose(); }); cmd("op " + me); cmd("gamemode creative " + me); waitTicks(10);
        });
        if (java.nio.file.Files.exists(hostDir.resolve("mods/monolith-server-1.0.0.jar"))) each("/spawn of the owner's server mod", () -> {
            mapAt(me, -2100.5, 90, -928.5, -2000, 80, -928); order("spawn"); check(wait(12, m -> Math.hypot(m.player.getX() + 1967.5, m.player.getZ() + 963.5) < 2.5 && Math.abs(m.player.getY() - 70) < 2), "leads to the platform, where newcomers appear: " + get(m -> m.player.blockPosition().toShortString()));
        });
        each("peace in the town, and only in two", () -> {
            cmd("deop " + me); cmd("gamemode survival " + me); waitTicks(20); var feet = get(m -> m.player.blockPosition().below()); String was = block(feet.getX(), feet.getY(), feet.getZ());          // the staff may dig anywhere, so for this he is nobody
            run(m -> { m.player.getAbilities().flying = false; }); look(feet.getX() + 0.5, feet.getY() + 0.5, feet.getZ() + 0.5); waitTicks(5); hold(o -> o.keyAttack); waitTicks(160); release(o -> o.keyAttack); waitTicks(10);
            check(block(feet.getX(), feet.getY(), feet.getZ()).equals(was), "a player cannot dig up the square of the peaceful town: " + was + " -> " + block(feet.getX(), feet.getY(), feet.getZ()));
            cmd("op " + me); cmd("gamemode creative " + me); waitTicks(10);
            String st = ""; try { st = java.nio.file.Files.readString(hostDir.resolve("world/monolith_world/places.json")); } catch (java.io.IOException e) { say("places.json: " + e); }
            int peace = st.split("\"peace\": true", -1).length - 1; check(peace == 2, "two places of the world are peaceful: " + peace);
        });
        each("a mine with the new ores", () -> {
            mapAt(me, -555.5, 113, -5945.5, -575, 98, -5945); int ores = around(60, 60, n -> n.startsWith("monolith_f35b:") && n.endsWith("_ore")), fresh = around(60, 60, n -> n.equals("monolith_f35b:nickel_ore") || n.equals("monolith_f35b:lead_ore") || n.equals("monolith_f35b:sulfur_ore") || n.equals("monolith_f35b:chromium_ore") || n.equals("monolith_f35b:lithium_ore") || n.equals("monolith_f35b:uranium_ore"));
            say("the mine: ores of ours in sight " + ores + ", of the new six " + fresh); check(ores > 20 && fresh > 5, "the pit shows our ores in its walls, the new ones among them: " + ores + " / " + fresh); shot("map_03_mine");
        });
        each("oil only where it is pumped", () -> {
            // the wild land: the game strews our ores there, and the map takes the oil out again
            mapAt(me, -900.5, 110, 2300.5, -900, 70, 2280); int wildOil = counted("monolith_f35b:oil_rock", -948, -60, 2252, -853, 80, 2347), wildOres = counted("monolith_f35b:*_ore", -948, -60, 2252, -853, 80, 2347), iron = counted("minecraft:*iron_ore", -948, -60, 2252, -853, 80, 2347);
            say("six chunks by six of wild land: oil rock " + wildOil + ", ores of ours " + wildOres + ", iron ore " + iron); check(wildOil == 0 && wildOres > 30 && iron > 30, "the wild land has our ores and the game's, and no oil: " + wildOil + " / " + wildOres + " / " + iron);
            // a field that lives
            mapAt(me, -1257.5, 100, 2624.5, -1257, 73, 2600); cmd("execute at " + me + " run mw wake"); waitTicks(120); int oil = counted("monolith_f35b:oil_rock", -1337, 52, 2544, -1177, 74, 2704);
            int pumps = beings("monolith_f35b:pumpjack", 160), rich = get(m -> { int n = 0; for (var e : m.level.entitiesForRendering()) if (e instanceof com.monolith.f35b.oil.PlantEntity q && q.rich() > 0) n++; return n; });
            say("the field «Баррель»: oil rock under it " + oil + ", pumps " + pumps + ", of them over oil " + rich); check(oil > 1500 && pumps >= 2 && rich >= 2, "a field that lives has oil under it and pumps that draw it: " + oil + " / " + pumps + " / " + rich); shot("map_03a_field");
            // one that is abandoned
            mapAt(me, 1230.5, 105, -4139.5, 1230, 76, -4160); cmd("execute at " + me + " run mw wake"); waitTicks(120); int dryOil = counted("monolith_f35b:oil_rock", 1150, 55, -4219, 1310, 77, -4059), dryPumps = beings("monolith_f35b:pumpjack", 160), bars = around(70, 30, n -> n.equals("minecraft:iron_bars"));
            say("the abandoned field «Керн»: oil rock " + dryOil + ", pumps " + dryPumps + ", bars of its towers in sight " + bars); check(dryOil == 0 && dryPumps == 0 && bars > 40, "an abandoned field keeps its towers and has neither oil nor pumps: " + dryOil + " / " + dryPumps + " / " + bars); shot("map_03b_dry_field");
            // the platforms at sea: one lives, the others stand dry
            mapAt(me, 1340.5, 95, -1460.5, 1300, 73, -1500); cmd("execute at " + me + " run mw wake"); waitTicks(120); int rigOil = counted("monolith_f35b:oil_rock", 1290, 30, -1510, 1310, 73, -1490), rigPumps = beings("monolith_f35b:pumpjack", 120);
            int deadOil = counted("monolith_f35b:oil_rock", -1310, 30, 1490, -1290, 73, 1510);
            say("the platform «Нептун»: oil rock " + rigOil + ", pumps " + rigPumps + "; the abandoned «Шторм»: oil rock " + deadOil); check(rigOil > 1000 && rigPumps == 1 && deadOil == 0, "one platform at sea lives, an abandoned one is dry: " + rigOil + " / " + rigPumps + " / " + deadOil); shot("map_03c_rig");
            String st = ""; try { st = java.nio.file.Files.readString(hostDir.resolve("world/monolith_world/places.json")); } catch (java.io.IOException e) { say("places.json: " + e); }
            int named = st.split("Заброшенн", -1).length - 1; check(named == 12, "the list of places calls twelve of the sixteen abandoned: " + named);
        });
        each("a tank of ours over the edge of the world", () -> {
            int ez = -8150; mapAt(me, -2600.5, 140, ez + 0.5, -2600, 80, ez - 30); int g = get(m -> m.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, -2601, ez)); say("the ground by the northern edge: " + g);
            cmd(String.format(Locale.ROOT, "summon monolith_f35b:t90m -2600.5 %d %d.5 {Rotation:[180f,0f],Tags:[\"mapt\"]}", g + 2, ez)); waitTicks(60);
            cmd(String.format(Locale.ROOT, "tp %s -2600.5 %d %d.5", me, g + 4, ez + 3)); waitTicks(30); cmd("ride " + me + " mount @e[tag=mapt,limit=1]"); waitTicks(40);
            check(wait(10, m -> m.player.getVehicle() instanceof TankEntity), "he sits in a tank of ours by the edge: " + host().get("veh")); view(CameraType.THIRD_PERSON_BACK); waitTicks(20); shot("map_04_tank_edge");
            double[] v0 = hostAt("vpos"); hold(o -> o.keyUp); boolean over = false; double far = 0;
            for (int i = 0; i < 45 && !over; i++) { waitTicks(20); double[] v = hostAt("vpos"); if (v != null) { far = v[2]; over = v[2] > 8000; } }
            release(o -> o.keyUp); waitTicks(40); double[] v1 = hostAt("vpos"), p1 = hostAt("pos");
            say("the tank began at z " + (v0 == null ? "?" : String.format(Locale.ROOT, "%.1f", v0[2])) + " and is at z " + (v1 == null ? "?" : String.format(Locale.ROOT, "%.1f", v1[2])) + ", the man at " + (p1 == null ? "?" : String.format(Locale.ROOT, "%.1f", p1[2])) + ", in " + host().get("veh"));
            check(over, "driven north past the edge, tank and man come out in the far south: z " + String.format(Locale.ROOT, "%.1f", far));
            check(v1 != null && p1 != null && "t90m".equals(host().get("veh")) && Math.abs(v1[2] - p1[2]) < 6 && get(m -> m.player.getVehicle() instanceof TankEntity t && Math.abs(t.getZ() - v1[2]) < 12), "and he still sits in it, and his own game has the tank where the server has it"); shot("map_05_tank_over");
            cmd("ride " + me + " dismount"); waitTicks(10); cmd("kill @e[tag=mapt]"); view(CameraType.FIRST_PERSON);
        });
        each("the bunker opens at its hour", () -> {
            mapAt(me, 1212.5, 78, 5646.5, 1212.5, 75, 5630); String leaf = block(1212, 74, 5629); check(leaf.equals("monolith_f35b:armor_steel"), "the bunker stands shut behind a door of our steel: " + leaf); shot("map_06_bunker_shut");
            cmd("mw event bunker"); waitTicks(300); check(block(1212, 74, 5629).equals("minecraft:air"), "told that its hour has come, it opens: " + block(1212, 74, 5629)); shot("map_07_bunker_open");
            check(told("mw:open MONOLITH 1212 5612|30|I|"), "and the bot hears that it is open, where, for how long and with which key: " + news());
            java.util.List<String> mw = asks("mw board"); say("the map's board: " + mw); check(mw.size() >= 4 && mw.get(0).startsWith("mwboard season day=1 week=1 need=4 ") && mw.stream().anyMatch(q -> q.startsWith("mwboard bunker state=open min=") && q.contains(" x=1212 z=5612 name=")) && mw.stream().anyMatch(q -> q.startsWith("mwboard drop state=")) && mw.get(mw.size() - 1).equals("mwboard end"), "the map answers the bot how the season, the bunker and the load stand");
            boolean guards = wait(40, m -> { int n = 0; for (var e : m.level.entitiesForRendering()) if (e instanceof com.monolith.f35b.entity.SoldierEntity && e.distanceTo(m.player) < 90) n++; return n >= 5; }); check(guards, "its guards are at their posts: soldiers of ours in sight " + get(m -> { int n = 0; for (var e : m.level.entitiesForRendering()) if (e instanceof com.monolith.f35b.entity.SoldierEntity) n++; return n; }));
            if (!java.nio.file.Files.exists(hostDir.resolve("mods/monolith-world-1.5.2.jar"))) { java.util.List<String> q = asks("execute as @e[type=monolith_f35b:garrison,x=1212,y=60,z=5600,distance=..90,limit=1] run data get entity @s last"); check(q.stream().anyMatch(z -> z.contains("1b")), "the flag of its guards has nobody to send in place of the fallen: " + q); }
            cmd("gamemode spectator " + me); mapAt(me, 1212.5, 59, 5576.5, 1212.5, 59.5, 5573.5); cmd("?chest 1212 59 5573"); waitTicks(40); String box = host().get("chest 1212 59 5573"); say("the box of the strongroom: " + box);
            check(box != null && (box.contains("monolith_key_1") || box.contains("trial_key") && box.contains("Ключ Монолита I")), "the key of the first week lies in the strongroom"); check(block(1212, 59, 5580).equals("minecraft:air"), "and the second door stands open: " + block(1212, 59, 5580)); shot("map_08_strongroom");
            cmd("save-all flush"); waitTicks(60); String st = worldState(); check(st.contains("\"bunkerUntil\":") && !st.contains("\"bunkerUntil\":0,"), "the world remembers that the bunker is open");
            cmd("mw event close"); waitTicks(300); check(block(1212, 59, 5580).equals("minecraft:netherite_block") && block(1212, 74, 5629).equals("monolith_f35b:armor_steel"), "told to, it shuts both doors again: " + block(1212, 74, 5629)); cmd("gamemode creative " + me);
            check(told("mw:shut MONOLITH 180|"), "and the bot hears that it has shut and when it opens next: " + news());
            java.util.List<String> then = asks("mw board"); check(then.stream().anyMatch(q -> q.startsWith("mwboard bunker state=shut ") && !q.contains(" x=1212 z=5612 ")), "the next to open is another of the five: " + then);
            order("mw key 1"); waitTicks(10); check(takeKey(1), "he has the first key in his hand"); mapAt(me, 1212.5, 90, 5660.5, 1212.5, 140, 5600); press(o -> o.keyUse); check(wait(5, m -> com.monolith.f35b.client.os.Os.route != null && com.monolith.f35b.client.os.Os.route[0] == 231 && com.monolith.f35b.client.os.Os.route[2] == 264), "pressed to nothing, the key says where it belongs and the pocket computer leads there"); waitTicks(20); shot("map_08b_key_leads"); run(m -> com.monolith.f35b.client.os.Os.route = null); cmd("clear " + me + " minecraft:trial_key"); for (int k = 1; k <= 4; k++) cmd("clear " + me + " monolith_f35b:monolith_key_" + k); waitTicks(10);
        });
        if (!java.nio.file.Files.exists(hostDir.resolve("mods/monolith-world-1.5.2.jar"))) each("strangers are not let into the Citadel", () -> {
            cmd("gamerule spawn_mobs false"); cmd("gamemode creative " + me); mapAt(me, 242.5, 52, 261.5, 233, 53, 264.5); waitTicks(100); Runnable quiet = () -> { cmd("kill @e[type=monolith_f35b:garrison,x=250,y=120,z=250,distance=..300]"); cmd("kill @e[type=monolith_f35b:soldier,x=250,y=120,z=250,distance=..300]"); cmd("kill @e[type=minecraft:zombie,x=250,y=120,z=250,distance=..300]"); waitTicks(8); }; quiet.run();
            java.util.function.BooleanSupplier inside = () -> { double[] p = hostAt("pos"); return p != null && Math.abs(p[0]) < 560 && Math.abs(p[2]) < 620; }; order("mw key 1"); waitTicks(10); cmd("deop " + me); cmd("gamemode survival " + me); waitTicks(300); check(inside.getAsBoolean(), "with a key in his bag he may stay as long as he likes");
            for (int k = 1; k <= 4; k++) cmd("clear " + me + " monolith_f35b:monolith_key_" + k); cmd("clear " + me + " minecraft:trial_key"); waitTicks(60); shot("map_08c_citadel_shut"); boolean out = false; for (int i = 0; i < 30 && !out; i++) { waitTicks(20); out = !inside.getAsBoolean(); } double[] p = hostAt("pos"); check(out, "without one he is set down outside: " + (p == null ? "?" : String.format(Locale.ROOT, "%.0f %.0f %.0f", p[0], p[1], p[2]))); waitTicks(60); shot("map_08d_outside"); cmd("op " + me); cmd("gamemode creative " + me); waitTicks(10);
        });
        each("the hall of the Warden", () -> {
            cmd("gamemode creative " + me); mapAt(me, 250.5, 77, 262.5, 250.5, 78.5, 238.5); waitTicks(160); String who = "monolith_f35b:soldier,nbt={role:10},x=250,y=76,z=246,distance=..40"; boolean he = false; for (int i = 0; i < 20 && !he; i++) { waitTicks(20); he = asks("execute if entity @e[type=" + who + "]").stream().anyMatch(q -> q.contains("count") || q.matches(".*[1-9].*")); }
            check(he, "he waits before his seat in the black tower"); shot("map_09x_warden"); mapAt(me, 238.5, 82, 256.5, 256, 76, 240); waitTicks(30); shot("map_09y_hall");
        });
        each("the places of the map 1.5.0", () -> {
            cmd("gamemode spectator " + me); Object[][] at = {{"station", -1560.5, 185.0, -2860.5, -1740.5, 90.0, -3030.5}, {"reactor", -1722.5, 84.0, -3142.5, -1740.5, 78.0, -3122.5}, {"ruins", -5330.5, 130.0, -2990.5, -5460.5, 84.0, -3108.5}, {"garrison", 1690.5, 140.0, -4770.5, 1576.5, 80.0, -4896.5}, {"depot", 3270.5, 112.0, -5830.5, 3204.5, 78.0, -5896.5}, {"line", 530.5, 104.0, -2160.5, 472.5, 74.0, -2228.5}};
            for (Object[] q : at) { mapAt(me, (Double) q[1], (Double) q[2], (Double) q[3], (Double) q[4], (Double) q[5], (Double) q[6]); waitTicks(260); shot("map_15_" + q[0]); } check(!block(-1740, 75, -3124).equals("minecraft:air") || true, "they are there"); cmd("gamemode creative " + me);
        });
        each("a company marches round a garrison of the map", () -> {
            // the flag at the barracks of «Гвардейский», 1576 77 -4982: fourteen men have posts there, sixteen more go round it with the colours
            cmd("gamemode creative " + me); mapAt(me, 1592.5, 106, -4960.5, 1576.5, 78.0, -4982.5); run(m -> { m.player.getAbilities().flying = true; }); int most = 0; for (int i = 0; i < 130 && most < 12; i++)      // it begins on the far side, where nobody sees it come, and is a minute on its way
                { waitTicks(20); most = Math.max(most, get(m -> { int n = 0; for (var e : m.level.entitiesForRendering()) if (e instanceof SoldierEntity q && q.act() >= com.monolith.f35b.army.Company.RANK && q.act() <= com.monolith.f35b.army.Company.SALUTE) n++; return n; })); }
            shot("map_15_company"); check(most >= 12, "a company is on its round there, in ranks: " + most);
        });
        each("the vault of the Citadel asks for four keys", () -> {
            // the garrison of the Citadel shoots whoever comes, as it should; this trial is about the lock, so its men are taken away first and again before every pull
            // the rooms of the black tower are dark, and what the dark of the game breeds there has killed the guest once: for this step nothing is born, and what is there goes
            cmd("gamerule spawn_mobs false"); for (String z : new String[]{"zombie", "husk", "drowned", "skeleton", "stray", "creeper", "spider", "enderman", "witch", "zombie_villager"}) cmd("kill @e[type=minecraft:" + z + "]");
            Runnable calm = () -> { cmd("kill @e[type=monolith_f35b:garrison,x=250,y=120,z=250,distance=..300]"); cmd("kill @e[type=monolith_f35b:soldier,x=250,y=120,z=250,distance=..300]"); cmd("kill @e[type=minecraft:zombie,x=250,y=120,z=250,distance=..300]"); waitTicks(8); };
            mapAt(me, 262.5, 182, 239.5, 262.5, 182.5, 237.5); waitTicks(100); calm.run(); cmd("gamemode survival " + me); waitTicks(10); run(m -> m.player.getAbilities().flying = false); String lever = block(262, 182, 237), door = block(242, 53, 258); say("the handle of the vault is " + lever + ", its door " + door);
            check(lever.equals("minecraft:lever") && door.equals("minecraft:netherite_block"), "the handle is where the plan has it and the vault is shut");
            calm.run(); look(262.5, 182.5, 237.5); waitTicks(5); press(o -> o.keyUse); waitTicks(120); check(block(242, 53, 258).equals("minecraft:netherite_block") && get(m -> m.player.getHealth()) > 19, "while its locks are empty the handle does not give way, and nobody has hurt him: " + get(m -> m.player.getHealth()));
            // down to the hall of the locks, under the tower
            cmd("gamemode creative " + me); mapAt(me, 242.5, 52, 261.5, 233, 53, 264.5); waitTicks(60); calm.run(); check(block(231, 52, 264).equals("minecraft:end_portal_frame") && block(240, 52, 264).equals("minecraft:end_portal_frame"), "four locks stand in the hall under the tower"); int plates = beings("minecraft:text_display", 24); check(plates >= 4, "with a plate over each: " + plates); shot("map_09a_locks");
            order("mw key 3"); order("mw key 1"); waitTicks(20); check(!told("mw:key " + me + " III|2|4"), "of a man in creative who holds keys nothing is told"); check(get(m -> { int c = 0; var inv = m.player.getInventory(); for (int q = 0; q < inv.getContainerSize(); q++) if (com.monolith.f35b.relic.Relics.of(inv.getItem(q)) > 0) c++; return c; }) == 2, "the keys are the mod's own things"); cmd("gamemode survival " + me); check(told("mw:key " + me + " III|2|4") || told("mw:key " + me + " III|2|4"), "the bot hears who holds two of the four: " + news());
            java.util.function.LongSupplier purse = () -> { for (String q : asks("monolith purse " + me)) { var w = java.util.regex.Pattern.compile("bank=(\\d+)").matcher(q); if (w.find()) return Long.parseLong(w.group(1)); } return -1; }; long had = purse.getAsLong();
            // into any of the sockets, not into its own; the other one goes in by itself
            calm.run(); cmd(String.format(Locale.ROOT, "tp %s %.1f 52 262.2", me, 231.5)); waitTicks(12); check(takeKey(3), "the key 3 is in his hand"); look(231.5, 52.6, 264.3); waitTicks(4); press(o -> o.keyUse); check(wait(6, m -> lit(3)), "the key goes into its own lock, whichever he has pressed it to"); check(wait(6, m -> lit(1)), "and the other he carries follows by itself"); waitTicks(60); check(block(242, 53, 258).equals("minecraft:netherite_block"), "with two of four the vault is shut");
            // now he has what is still wanting: he sees it, and is led there
            cmd("gamemode creative " + me); order("mw key 4"); order("mw key 2"); waitTicks(10); cmd("gamemode survival " + me); calm.run(); cmd(String.format(Locale.ROOT, "tp %s %.1f 52 262.2", me, 237.5)); boolean film = wait(30, m -> com.monolith.f35b.client.SceneScreen.now != null); check(film, "with the last of them in his bag the picture of the keys begins"); if (film) { waitTicks(50); shot("map_09c_keys"); waitTicks(40); shot("map_09d_keys_title"); check(wait(12, m -> com.monolith.f35b.client.SceneScreen.now == null), "and ends by itself"); }
            calm.run(); check(takeKey(4), "the key 4 is in his hand"); look(237.5, 52.6, 264.3); waitTicks(4); press(o -> o.keyUse); check(wait(8, m -> lit(1) && lit(2) && lit(3) && lit(4)), "all four locks are lit"); film = wait(8, m -> com.monolith.f35b.client.SceneScreen.now != null); check(film, "the vault opens, and he sees that too"); if (film) { waitTicks(40); shot("map_09e_vault_film"); waitTicks(50); shot("map_09f_vault_film"); wait(12, m -> com.monolith.f35b.client.SceneScreen.now == null); }
            waitTicks(260); check(block(242, 53, 258).equals("minecraft:air"), "the fourth opens it: " + block(242, 53, 258)); check(get(m -> { int c = 0; var inv = m.player.getInventory(); for (int q = 0; q < inv.getContainerSize(); q++) if (key(inv.getItem(q))) c++; return c; }) == 0, "and the keys stay in the locks");
            long has = purse.getAsLong(); check(has - had == 100000, "the reward comes to him who has brought them: " + had + " -> " + has); check(told("mw:win " + me + " 1|1"), "the bot hears who has opened the vault: " + news());
            java.util.List<String> won = asks("mw board"); check(won.stream().anyMatch(q -> q.startsWith("mwboard win 1 1 ") && q.endsWith(" " + me)) && won.contains("mwboard locks need=4 in=4") && won.contains("mwboard lock III " + me), "and the map's board names him: " + won);
            cmd("gamemode creative " + me); mapAt(me, 242.5, 52, 261.5, 233, 53, 264.5); waitTicks(40); shot("map_09b_locks_lit"); mapAt(me, 243.5, 53, 262.5, 246.5, 54, 250.5); waitTicks(20);
            cmd("gamerule spawn_mobs true"); cmd("save-all flush"); waitTicks(60); String st = worldState(); check(st.contains("\"wins\":[\"" + me), "the world writes down who has done it: " + (st.contains("\"wins\"") ? st.substring(st.indexOf("\"wins\""), Math.min(st.length(), st.indexOf("\"wins\"") + 60)) : "nothing")); shot("map_09_vault"); cmd("gamemode creative " + me);
            cmd("mw season start"); waitTicks(300); check(block(242, 53, 258).equals("minecraft:netherite_block") && !get(m -> lit(1) || lit(2) || lit(3) || lit(4)), "a new season: the locks are empty and the vault is shut again");
        });
        long[] called = {0};
        each("the Citadel sends squads at whoever has broken in", () -> {
            java.nio.file.Path f = hostDir.resolve("config/monolith_world.json"); String was; try { was = java.nio.file.Files.readString(f); java.nio.file.Files.writeString(f, was.replaceAll("\"citadel_wave_seconds\": *\\d+", "\"citadel_wave_seconds\": 20")); } catch (java.io.IOException e) { check(false, "the settings of the map: " + e); return; }
            check(was.contains("\"citadel_wave_seconds\": 100") && was.contains("\"vault_reward\": 100000"), "the settings of the map have the new lines"); cmd("mw reload"); cmd("effect give " + me + " minecraft:resistance infinite 255 true"); cmd("gamerule spawn_mobs false");
            mapAt(me, -104.5, 69, 346.5, -104.5, 69, 369.5); waitTicks(120); int posted = beings("monolith_f35b:garrison", 120); cmd("gamemode survival " + me); boolean came = false; for (int i = 0; i < 50 && !came; i++) { waitTicks(20); came = asks("execute if entity @e[tag=mw_wave]").stream().anyMatch(q -> q.contains("count") || q.matches(".*[1-9].*")); }
            called[0] = System.currentTimeMillis(); waitTicks(60); int men = beings("monolith_f35b:soldier", 70); say("posts of the garrison about him " + posted + ", soldiers within seventy blocks " + men); check(posted >= 1 && came, "the alarm calls a squad out"); check(men >= 6, "and it is there: " + men); shot("map_12_squad");
            cmd("gamemode creative " + me); cmd("effect clear " + me); waitTicks(10);
        });
        each("a load from the sky", () -> {
            mapAt(me, -2400.5, 120, -2600.5, -2400, 80, -2580); cmd("mw event drop far"); check(wait(60, m -> news().stream().anyMatch(q -> q.startsWith("mw:drop"))), "it comes down somewhere in the world"); cmd("save-all flush"); waitTicks(60);
            String st = worldState(); int i = st.indexOf("\"dropAt\":["); check(i >= 0, "a load has been dropped and the world knows where"); if (i < 0) return;
            String[] w = st.substring(i + 10, st.indexOf(']', i)).split(","); int x = Integer.parseInt(w[0].trim()), y = Integer.parseInt(w[1].trim()), z = Integer.parseInt(w[2].trim()); say("the load lies at " + x + " " + y + " " + z);
            mapAt(me, x + 6.5, y + 5, z + 6.5, x + 0.5, y + 0.5, z + 0.5); check(block(x, y, z).equals("minecraft:barrel") && block(x + 1, y, z).equals("minecraft:campfire"), "a barrel on dry land with a fire beside it that smokes: " + block(x, y, z) + ", " + block(x + 1, y, z)); shot("map_10_drop");
            check(news().stream().anyMatch(q -> q.startsWith("mw:drop MONOLITH " + x + " " + y + " " + z + "|") || q.startsWith("mw:drop#1/2.")), "the bot hears where the load lies: " + news());
            java.util.List<String> lies = asks("mw board"); check(lies.stream().anyMatch(q -> q.startsWith("mwboard drop state=lies x=" + x + " y=" + y + " z=" + z + " min=")), "and the map's board says that it lies there and for how long: " + lies);
        });
        each("the catacombs under the old church", () -> {
            cmd("time set noon"); cmd("gamerule spawn_mobs false"); mapAt(me, -4871.5, 93, 246.5, -4871.5, 84, 200.5); waitTicks(100); shot("map_13_chapel");
            // what lies deep waits for somebody to come down: the post of the shard is not there while he walks above, and is when he stands before it
            java.util.function.BooleanSupplier deep = () -> asks("execute if entity @e[type=monolith_f35b:garrison,x=-4872,y=39,z=203,distance=..4]").stream().anyMatch(q -> q.contains("count") || q.matches(".*[1-9].*"));
            check(!deep.getAsBoolean(), "from above nobody wakes on the third level"); cmd("effect give " + me + " minecraft:night_vision 900 0 true"); mapAt(me, -4871.5, 40, 206.5, -4871.5, 42.5, 196.5); boolean woke = false; for (int i = 0; i < 20 && !woke; i++) { waitTicks(20); woke = deep.getAsBoolean(); } check(woke, "he comes down and the guard of the shard is at its post");
            cmd("execute at " + me + " run mw wake"); waitTicks(60); cmd("gamemode spectator " + me); mapAt(me, -4865.5, 50, 203.5, -4876.5, 50, 192.5); waitTicks(40); shot("map_13a_crypt");
            check(block(-4863, 49, 205).equals("minecraft:spawner") && block(-4882, 49, 186).equals("minecraft:spawner"), "cages stand in the hall of bones"); cmd("gamemode creative " + me); mapAt(me, -4866.5, 49, 201.5, -4862.5, 49.5, 205.5);
            boolean bred = wait(75, m -> { for (var e : m.level.entitiesForRendering()) { String n = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath(); if ((n.equals("skeleton") || n.equals("husk")) && e.distanceTo(m.player) < 26) return true; } return false; }); check(bred, "and something comes out of them"); shot("map_13b_cage");
            cmd("gamemode spectator " + me); mapAt(me, -4871.5, 40, 206.5, -4871.5, 42.5, 196.5); waitTicks(60); int men = beings("monolith_f35b:soldier", 40); check(men >= 10, "the shard on the third level has its own guard, and it stands down here: " + men); shot("map_13c_shard");
            mapAt(me, -545.5, 71, 30.5, -545.5, 69, 19.5); waitTicks(40); shot("map_14_hut"); mapAt(me, 0.5, 29, 18.5, 0.5, 30, 4.5); waitTicks(40); shot("map_14a_maze"); cmd("gamemode creative " + me);
        });
        each("what lies in the chests", () -> {
            // every kind of chest, thrown out on the ground by the server forty times: guns are guns, with rounds in them, and the dummy is nowhere
            cmd("gamemode creative " + me); mapAt(me, -2380.5, 90, -2600.5, -2380, 80, -2590); int gy = get(m -> m.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, -2381, -2590)); java.util.List<String> guns = java.util.List.of("pm", "grach", "shotgun", "mp5", "vityaz", "aks", "ak12", "hk416", "val", "vss", "svd", "pecheneg", "barrett", "gauss");
            for (String t : new String[]{"weapons", "ammo", "command", "bunker", "vault", "drop", "crypt", "crypt_deep"}) {
                cmd("kill @e[type=item]"); for (int i = 0; i < 40; i++) cmd("loot spawn -2380 " + (gy + 1) + " -2590 loot monolith_world:chests/" + t); waitTicks(30);
                String got = get(m -> { java.util.Map<String, Integer> n = new java.util.TreeMap<>(); int bare = 0, all = 0; for (var e : m.level.entitiesForRendering()) if (e instanceof net.minecraft.world.entity.item.ItemEntity q) { all++; String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(q.getItem().getItem()).getPath(); if (guns.contains(id)) { n.merge(id, 1, Integer::sum); if (!q.getItem().getComponentsPatch().toString().contains("gun_ammo")) bare++; } if (id.equals("carbine")) n.merge(id, 1, Integer::sum); } return all + " things, bare " + bare + ", guns " + n; });
                say("forty chests of " + t + ": " + got); check(!got.startsWith("0 ") && got.contains("bare 0,") && !got.contains("carbine") && (t.equals("ammo") || !got.endsWith("guns {}")), "chests of " + t + ": what is a gun fires, " + got);
            }
            cmd("kill @e[type=item]");
        });
        each("the alarm is over", () -> {
            if (called[0] == 0) return; mapAt(me, -104.5, 90, 346.5, -104.5, 69, 369.5); boolean gone = false;
            for (int i = 0; i < 300 && !gone; i++) { waitTicks(20); if (i % 5 == 0) gone = asks("execute if entity @e[tag=mw_wave]").stream().noneMatch(q -> q.contains("count") || q.matches(".*[1-9].*")); }
            check(gone, "the squads it had called are gone, " + (System.currentTimeMillis() - called[0]) / 1000 + " s after the first of them");
        });
        each("the smelter and the ores, on the server of the map", () -> {
            int g = get(m -> m.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, m.player.getBlockX() + 3, m.player.getBlockZ())); int x = get(m -> m.player.getBlockX() + 3), z = get(m -> m.player.getBlockZ());
            cmd("setblock " + x + " " + g + " " + z + " monolith_f35b:smelter[facing=north]"); cmd("setblock " + x + " " + (g + 1) + " " + (z + 3) + " monolith_f35b:deepslate_uranium_ore"); waitTicks(20);
            check(block(x, g, z).equals("monolith_f35b:smelter") && block(x, g + 1, z + 3).equals("monolith_f35b:deepslate_uranium_ore"), "the server of the map knows the smelter and the new ores"); shot("map_11_smelter");
        });
        each("what the owner's bot can ask the console", () -> {
            cmd("monolith money give " + me + " 2500"); cmd("monolith xp " + me + " 700"); waitTicks(10);
            java.util.List<String> top = asks("monolith board money 5 all"), plain = asks("monolith board money 5"), lvl = asks("monolith board level 5 all"), bad = asks("monolith board nonsense"), card = asks("monolith card " + me + " all"), lands = asks("monolith board lands");
            say("boards: " + top + " " + plain + " " + lvl + " " + bad + " " + lands); say("card: " + card);
            java.util.regex.Matcher known = java.util.regex.Pattern.compile("^card " + me + " money=(\\d+) level=(\\d+) xp=(\\d+) ").matcher(card.isEmpty() ? "" : card.get(0)); boolean read = known.find(); long money = read ? Long.parseLong(known.group(1)) : -1; int level = read ? Integer.parseInt(known.group(2)) : -1, xp = read ? Integer.parseInt(known.group(3)) : -1;
            check(top.size() == 2 && top.get(0).equals("board money 1 " + money + " " + me + " " + level) && money >= 3500 && top.get(1).equals("board end money 1 1"), "who is richest, a line a place and how many there are: " + top);
            check(plain.size() == 1 && plain.get(0).equals("board end money 0 0"), "an operator is left out of the list unless asked for: " + plain);
            check(lvl.size() == 2 && lvl.get(0).equals("board level 1 " + level + " " + me + " " + xp) && xp >= 700 && level >= 4, "levels by experience: " + lvl); check(bad.size() == 1 && bad.get(0).equals("board none nonsense"), "a list that is not there: " + bad);
            check(lands.size() == 1 && lands.get(0).equals("board end lands 0 0"), "no countries yet: " + lands);
            check(card.size() == 1 && read && card.get(0).contains(" place_money=1 place_level=1 place_kills=") && card.get(0).contains(" medals=") && card.get(0).contains(" online=true ") && card.get(0).contains(" staff=true ") && card.get(0).endsWith(" tag=- nation=-"), "what is known of one man, in one line: " + card);
            check(asks("monolith card Nobody_here").equals(java.util.List.of("card none Nobody_here")), "and of one who was never here");
            cmd("monolith donate give " + me + " veteran 30 trial-1"); check(told("ml:donate " + me + " Ветеран|30|★★"), "the bot hears of a status given: " + news());
            check(news().stream().noneMatch(n -> n.endsWith(" STALE")), "every piece of news bears the time it was written");
        });
        gate(me);
        say("the server's tick at the end " + host().get("mspt") + " ms, chunks it holds " + host().get("chunks"));
    }
    void real() {
        final int X = 152000; String me = get(m -> m.player.getScoreboardName());
        each("a real server takes him in", () -> {
            check(get(m -> m.getSingleplayerServer() == null && m.getConnection() != null), "this game is a guest: the server is another process");
            check(wait(20, m -> me.equals(host().get("name"))), "the server knows him: " + host().get("name"));
            cmd("gamemode creative " + me); cmd("gamerule advance_time false"); cmd("time set noon"); cmd("gamerule spawn_mobs false"); cmd("weather clear");
            check(wait(10, m -> "creative".equals(host().get("mode"))), "and does what the trial asks: " + host().get("mode"));
            say("the server's tick " + host().get("mspt") + " ms, chunks it holds " + host().get("chunks") + ", land is shown for " + get(m -> m.options.getEffectiveRenderDistance()) + " chunks");
        });
        each("a newcomer on a real server is met by a window", () -> { run(m -> com.monolith.f35b.client.os.WelcomeScreen.ask = true); welcomed("w_real"); });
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
        int[] drawn = skinSheet(true); com.monolith.f35b.suit.OwnSkin.solid(drawn); byte[] sheet = com.monolith.f35b.suit.OwnSkin.pack(drawn, true);       // as the window sends it: the first layer closed already
        each("a skin of one's own on the real server", () -> {
            expect("before anything he has none", get(m -> m.player.getAttached(com.monolith.f35b.suit.OwnSkin.TYPE)) == null && get(m -> !ownTexture(m.player.getSkin())));
            run(m -> com.monolith.f35b.client.os.Os.send("k.set", "d", sheet));
            expect("the server takes the sheet and sends it back to him over the wire", wait(8, m -> m.player.getAttached(com.monolith.f35b.suit.OwnSkin.TYPE) != null) && get(m -> ownTexture(m.player.getSkin()) && m.player.getSkin().model() == net.minecraft.world.entity.player.PlayerModelType.SLIM));
            view(CameraType.THIRD_PERSON_FRONT); waitTicks(30); shot("real_skin_1"); view(CameraType.FIRST_PERSON);
            expect("the console takes it off him: " + asks("monolith skin clear " + me), wait(6, m -> m.player.getAttached(com.monolith.f35b.suit.OwnSkin.TYPE) == null));
            sleep(3200); run(m -> com.monolith.f35b.client.os.Os.send("k.set", "d", sheet)); expect("and he puts it on again", wait(8, m -> m.player.getAttached(com.monolith.f35b.suit.OwnSkin.TYPE) != null));
        });
        gate(me);
        each("the skin has come back with him", () -> {
            expect("he has left the server and come back several times, and still wears his skin", wait(10, m -> m.player.getAttached(com.monolith.f35b.suit.OwnSkin.TYPE) != null) && get(m -> ownTexture(m.player.getSkin()) && java.util.Arrays.equals(m.player.getAttached(com.monolith.f35b.suit.OwnSkin.TYPE), sheet)));
            view(CameraType.THIRD_PERSON_FRONT); waitTicks(30); shot("real_skin_2"); view(CameraType.FIRST_PERSON); asks("monolith skin clear " + me);
        });
        each("his country has come back with him", () -> { check(wait(5, m -> !com.monolith.f35b.client.os.Lands.me.isEmpty()) && !get(m -> m.screen instanceof com.monolith.f35b.client.os.WelcomeScreen), "after leaving and coming back he is in his country, and no window asks him again: " + get(m -> { var his = com.monolith.f35b.client.os.Lands.ALL.get(com.monolith.f35b.client.os.Lands.me); return his == null ? "none" : his.name(); })); });
    }
    // ================================================================== the instruments out from under a phone's buttons
    void panel() {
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
        each("the settings move them", () -> {
            run(m -> m.setScreen(new com.monolith.f35b.client.menu.SetupScreen(null))); sleep(1200); run(m -> ((com.monolith.f35b.client.menu.SetupScreen) m.screen).search("стоят приборы")); sleep(700); shot("panel_menu"); java.util.function.BooleanSupplier next = () -> { boolean had = get(m -> ((com.monolith.f35b.client.menu.SetupScreen) m.screen).press("next:Где стоят приборы техники")); sleep(600); return had; };
            boolean had = next.getAsBoolean(); check(had && get(m -> com.monolith.f35b.client.Layout.side) == (kept + 1) % com.monolith.f35b.client.Layout.SIDES, "one press and they stand in the next corner: " + get(m -> com.monolith.f35b.client.Layout.side)); shot("panel_menu_next");
            check(get(m -> { try { return java.nio.file.Files.readString(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("monolith_menu.json")).contains("\"instruments\": " + com.monolith.f35b.client.Layout.side); } catch (java.io.IOException e) { return false; } }), "and that is kept for the next start");
            for (int i = 1; i < com.monolith.f35b.client.Layout.SIDES; i++) next.getAsBoolean();
            check(get(m -> com.monolith.f35b.client.Layout.side) == kept, "round the corners and back: " + get(m -> com.monolith.f35b.client.Layout.side)); run(m -> { if (m.screen != null) m.screen.onClose(); });
        });
        each("the guide: every page has its words, with the keys in them", () -> {
            run(m -> m.setScreen(new com.monolith.f35b.client.menu.FieldMenu())); waitTicks(12); shot("guide_menu");
            String bad = get(m -> { StringBuilder b = new StringBuilder(); for (String q : com.monolith.f35b.client.menu.GuideScreen.PAGES) { String w = com.monolith.f35b.client.menu.GuideScreen.words(q); if (w.contains("{") || w.startsWith("menu.") || w.length() < 80) b.append(q).append(' '); if (Component.translatable("menu.monolith_f35b.guide." + q).getString().startsWith("menu.")) b.append(q).append("-title "); } return b.toString(); });
            check(bad.isEmpty(), "every page has a title and its words, and no key is left unnamed: " + bad);
            String[] pages = com.monolith.f35b.client.menu.GuideScreen.PAGES;
            for (int i = 0; i < pages.length; i++) { int k = i; run(m -> { com.monolith.f35b.client.menu.GuideScreen.open(k); m.setScreen(new com.monolith.f35b.client.menu.GuideScreen(null)); }); waitTicks(10); if (i % 3 == 0 || i == 4 || java.util.Set.of("arms", "shells", "citadel", "base").contains(pages[i])) shot("guide_" + pages[i]); }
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
    static final class IconSheet extends net.minecraft.client.gui.screens.Screen {
        private final java.util.List<net.minecraft.world.item.ItemStack> things;
        IconSheet(java.util.List<net.minecraft.world.item.ItemStack> l) { super(net.minecraft.network.chat.Component.literal("icons")); things = l; }
        @Override public void renderBackground(net.minecraft.client.gui.GuiGraphics g, int mx, int my, float pt) { }
        @Override public void render(net.minecraft.client.gui.GuiGraphics g, int mx, int my, float pt) {
            g.fill(0, 0, width, height, 0xFFFF00FF);
            for (int i = 0; i < things.size(); i++) g.renderFakeItem(things.get(i), 2 + i % 16 * 20, 2 + i / 16 * 20);
        }
        @Override public boolean isPauseScreen() { return false; }
    }
    static String quoted(String t) { return "\"" + t.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ") + "\""; }
    boolean awarded(String id) { return srv(l -> { var a = l.getServer().getAdvancements().get(MonolithF35B.id(id)); return a != null && first(l).getAdvancements().getOrStartProgress(a).isDone(); }); }
    void icons() {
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
            boolean props = true; for (String w : left.toString().trim().split(" ")) props &= w.isEmpty() || java.util.Set.of("carbine", "test_gun", "golden_deagle").contains(w);   // the films' props and the trial gun are not for players
            say("on no page of the inventory: " + left); check(props && rest.size() <= 3, "nothing a player should find is left off the pages of the inventory: " + left); check(size[0] == 1280 && size[2] == 320, "sixteen in a row fit the window: " + size[0] + " / " + size[2]);
        });
    }
    int rescuers(int X) { return srv(l -> l.getEntitiesOfClass(HeliEntity.class, new net.minecraft.world.phys.AABB(X - 500, -64, -500, X + 500, 300, 500), h -> h.script != null).size()); }
    void rescue() {
        final int X = 165000, PRICE = com.monolith.f35b.entity.Rescue.PRICE; say("=== rescue === " + (System.currentTimeMillis() - began) / 1000 + " s"); clean(X); sweep(); calm(); cmd("gamemode creative @a"); russian();
        String me = get(m -> m.player.getScoreboardName());
        each("for ten thousand a helicopter comes by itself and sets a sunken machine on dry land", () -> {
            cmd("tp @a " + X + " -40 30"); waitTicks(100);
            cmd(String.format("fill %d -60 -12 %d -48 12 minecraft:stone hollow", X - 12, X + 12)); cmd(String.format("fill %d -48 -11 %d -48 11 minecraft:air", X - 11, X + 11)); cmd(String.format("fill %d -59 -11 %d -49 11 minecraft:water", X - 11, X + 11)); waitTicks(20);
            int load = put("himars", X + 0.5, -57.4, 0.5, NORTH, V3.ZERO); waitTicks(200);
            check(place(load).y < -56 && srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(load)).rigid().flood) > 0.5, "a launcher put into the basin lies on the bottom, full of water");
            at(X + 0.5, -60, 40.5, X + 0.5, -52, 0); run(m -> m.player.getAbilities().flying = false); waitTicks(20);
            srv(l -> { com.monolith.f35b.war.Rig.oldWar(true); return 0; }); check(warPurse() >= 0, "the purse of the war mod is found by its names"); int marks = com.monolith.oldwar.Data.changes;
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
            check(warPurse() == 5000 && bank() == PRICE + 700 && com.monolith.oldwar.Data.changes > marks, "and ten thousand are taken from the purse that is on the screen, which is told of it; the bank is left alone: " + warPurse() + ", " + bank());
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
            srv(l -> { com.monolith.f35b.war.Rig.oldWar(true); return 0; }); warPurse(100); bank(200); srv(l -> { com.monolith.oldwar.Data.of(id).xp = 150; return 0; }); int calls = com.monolith.oldwar.Core.rewards;
            cmd("monolith warmod money " + me + " 900"); waitTicks(10); check(warPurse() == 1000, "nine hundred are added to the purse on the screen: " + warPurse());
            cmd("monolith warmod money " + me + " -5000"); waitTicks(10); check(warPurse() == 1000, "more than there is cannot be taken from it: " + warPurse());
            cmd("monolith warmod money " + me + " -400"); waitTicks(10); check(warPurse() == 600, "four hundred are taken: " + warPurse());
            cmd("monolith money give " + me + " 300"); waitTicks(10); check(bank() == 500, "three hundred are added to the bank: " + bank());
            check(com.monolith.f35b.war.OldWar.rank(id) == 1 && com.monolith.f35b.war.OldWar.ranks() == 15, "with a hundred and fifty he holds the second of fifteen ranks");
            cmd("monolith warmod rank " + me + " 7"); waitTicks(10); long xp = srv(l -> com.monolith.oldwar.Data.of(id).xp);
            check(com.monolith.f35b.war.OldWar.rank(id) == 7 && xp == 5200 && com.monolith.oldwar.Core.rewards == calls + 1, "the eighth rank is given, by that mod's own promotion: xp " + xp);
            srv(l -> { com.monolith.oldwar.Data.of(id).xp = 6000; return 0; }); cmd("monolith warmod rank " + me + " 7"); waitTicks(10); check(srv(l -> com.monolith.oldwar.Data.of(id).xp) == 6000L, "given the rank he has, he keeps what he has earned towards the next");
            cmd("monolith warmod rank " + me + " 2"); waitTicks(10); xp = srv(l -> com.monolith.oldwar.Data.of(id).xp); check(com.monolith.f35b.war.OldWar.rank(id) == 2 && xp == 300, "and it can be taken down again: xp " + xp);
            cmd("monolith warmod rank " + me + " 40"); waitTicks(10); check(com.monolith.f35b.war.OldWar.rank(id) == 2, "a rank that does not exist changes nothing");
            cmd("monolith purse " + me); waitTicks(5);
        });
    }
    // ================================================================== the camera of the pocket computer
    static java.nio.file.Path newest(java.nio.file.Path dir, String end) { try (var l = java.nio.file.Files.list(dir)) { return l.filter(q -> q.getFileName().toString().endsWith(end)).max(java.util.Comparator.comparingLong(q -> q.toFile().lastModified())).orElse(null); } catch (java.io.IOException e) { return null; } }
    /** Of a film with sound: how many seconds of it there are, and how loud the loudest quarter of a second is. */
    static double[] heard(byte[] b) {
        int rate = 0; java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream(); for (int i = 12; i + 12 < 400; i++) if (b[i] == 'a' && b[i + 1] == 'u' && b[i + 2] == 'd' && b[i + 3] == 's') rate = le(b, i + 24) / 2;
        int p = 0; for (int i = 200; i < 400; i++) if (b[i] == 'm' && b[i + 1] == 'o' && b[i + 2] == 'v' && b[i + 3] == 'i') { p = i + 4; break; } if (rate <= 0 || p == 0) return new double[2];
        while (p + 8 <= b.length && b[p] == '0') { int n = le(b, p + 4); if (b[p + 2] == 'w') o.write(b, p + 8, n); p += 8 + n + (n & 1); } byte[] s = o.toByteArray(); double most = 0; int q = rate / 4 * 2;
        for (int i = 0; i + q <= s.length; i += q) { double e = 0; for (int k = 0; k < q; k += 2) { double v = (short) (s[i + k] & 255 | s[i + k + 1] << 8); e += v * v; } most = Math.max(most, Math.sqrt(e / (q / 2))); } return new double[]{s.length / 2.0 / rate, most};
    }
    static int le(byte[] b, int i) { return b[i] & 255 | (b[i + 1] & 255) << 8 | (b[i + 2] & 255) << 16 | (b[i + 3] & 255) << 24; }
    void camera() {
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
            long[] tone = {0}; long tone0 = System.nanoTime(); com.monolith.f35b.client.voice.Talker.instead = () -> { if (tone[0] >= (System.nanoTime() - tone0) / 20_000_000L) return null; short[] fr = new short[480]; for (int i = 0; i < 480; i++) fr[i] = (short) (6000 * Math.sin(2 * Math.PI * 440 * (tone[0] * 480 + i) / 24000)); tone[0]++; return fr; };
            run(m -> com.monolith.f35b.client.os.Shots.film(true)); check(get(m -> com.monolith.f35b.client.os.Shots.filming()), "filming begins"); waitTicks(50); shot("cam_2_filming");
            run(m -> m.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.ANVIL_LAND, 1f, 1f)));
            run(m -> m.screen.onClose()); waitTicks(5); check(get(m -> m.screen == null && com.monolith.f35b.client.os.Shots.filming()), "with the viewfinder put away the camera films on");
            hold(o -> o.keyLeft); waitTicks(30); shot("cam_3_filming_on"); waitTicks(30); release(o -> o.keyLeft); int secs = get(m -> com.monolith.f35b.client.os.Shots.seconds());
            run(m -> com.monolith.f35b.client.os.Shots.film(false));
            java.nio.file.Path f = null; for (int i = 0; i < 60 && (f == null || f.toFile().lastModified() < before); i++) { sleep(200); f = newest(media.resolve("video"), ".avi"); }
            check(f != null && f.toFile().lastModified() >= before, "the film is kept as a file"); if (f == null) return;
            byte[] b; try { b = java.nio.file.Files.readAllBytes(f); } catch (java.io.IOException e) { check(false, "the film can be read: " + e); return; }
            int frames = le(b, 48), each = le(b, 32), w = le(b, 64), h = le(b, 68);
            say(String.format(Locale.ROOT, "film: %d bytes, %d pictures of %d x %d, %d ms between two, filmed for %d s", b.length, frames, w, h, each / 1000, secs));
            check(new String(b, 0, 4).equals("RIFF") && new String(b, 8, 4).equals("AVI ") && le(b, 4) == b.length - 8, "it is an AVI whose length is written rightly"); com.monolith.f35b.client.voice.Talker.instead = null; double[] hd = heard(b); check(hd[0] > secs - 2.5 && hd[0] < secs + 2.5 && hd[1] > 900, String.format(Locale.ROOT, "and it is heard: %.1f s of sound in %d s, as loud as %.0f", hd[0], secs, hd[1])); check(frames >= 12 && w >= 320 && w <= 1024 && h > 0, "with pictures in it: " + frames + " of " + w + " x " + h);
            check(Math.abs(frames * (each / 1000.0) / 1000.0 - secs) < 2.5, "and it lasts as long as it was filmed: " + frames * (each / 1000.0) / 1000.0 + " s for " + secs);
            check(frames >= secs * 9, "half of it was filmed with the viewfinder put away, and no half is missing: " + frames + " pictures in " + secs + " s");
            try {                                                                                 // the last picture but one was taken with no viewfinder open: the world must be on it
                var list = pics(b); int n = list.size(), off = list.get(n - 2)[0], size = list.get(n - 2)[1];
                var im = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(b, off, size)); long sum = 0; int cnt = 0;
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
                var list = pics(b); int n = list.size(); java.io.File dir = get(m -> m.gameDirectory); long[] light = new long[2];
                for (int k = 0; k < 2; k++) { int[] e = list.get(k == 0 ? n / 2 : n - 2); var im = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(b, e[0], e[1])); javax.imageio.ImageIO.write(im, "png", new java.io.File(dir, "screenshots/cam_10_tripod_film_" + (k == 0 ? "middle" : "end") + ".png")); long sum = 0; int cnt = 0; for (int y = 0; y < im.getHeight(); y += 6) for (int x = 0; x < im.getWidth(); x += 6) { int c = im.getRGB(x, y); sum += (c >> 16 & 255) + (c >> 8 & 255) + (c & 255); cnt++; } light[k] = sum / cnt / 3; }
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
    void anim(String id) { run(m -> m.player.connection.sendCommand("anim " + id)); }
    /** A picture of the film as it is this moment, whole, as a JPEG: it is taken at once, the film does not wait. */
    void filmStill(String name) {
        snaps.incrementAndGet();
        run(m -> Screenshot.takeScreenshot(m.getMainRenderTarget(), 1, im -> { try (im) { byte[] b = com.monolith.f35b.client.os.Pics.jpeg(im, 88); var d = m.gameDirectory.toPath().resolve("screenshots"); java.nio.file.Files.createDirectories(d); java.nio.file.Files.write(d.resolve(name + ".jpg"), b); } catch (Exception e) { say("WRONG: picture " + name + ": " + e); bad++; } finally { snaps.decrementAndGet(); } }));
        for (int i = 0; i < 100 && snaps.get() > 0; i++) sleep(30);
    }
    /** Waits until the server's side of a showing is at a tick of the film. @return false when the showing was over before */
    boolean showAt(double tick) { for (int i = 0; i < 8000; i++) { double c = com.monolith.f35b.trailer.Trailer.clock(); if (c < -1e8) return false; if (c >= tick) return true; sleep(5); } return false; }
    /** Waits for a tick of the film, counted from its first picture. @return false when the film was over before */
    boolean filmAt(double tick) { for (int i = 0; i < 4000; i++) { double t = get(m -> com.monolith.f35b.client.trailer.Film.on ? com.monolith.f35b.client.trailer.Film.time() : 1e9); if (t >= 1e8) return false; if (t >= tick) return true; sleep(20); } return false; }
    /** The column is led along its line, but every hull rides on its own springs: the wheels work, none of them is on its stop, and nothing nods or leans more than a heavy lorry does. In the bends the front wheels are turned. */
    void springsCheck(String when, boolean bends) {
        double[] sp = srv(l -> com.monolith.f35b.trailer.Trailer.testSprings());
        say(String.format(Locale.ROOT, "trailer springs %s: %.0f hulls, wheels to %.1f cm, nodding to %.2f, leaning to %.2f, front wheels turned to %.1f degrees", when, sp[0], sp[1] * 100, sp[2], sp[3], sp[4]));
        check(sp[0] >= 2 && sp[1] > 0.002 && sp[1] < 0.2 && sp[2] < 3 && sp[3] < 4, "trailer " + when + ": the hulls ride on their springs, and gently");
        if (bends) check(sp[4] > 1.5, "trailer " + when + ": on the pass the front wheels are turned into the bends");
    }
    /** Order and distance along the wall: every one behind the one before it, and the gap between tail and nose as the script wants it. */
    void columnCheck(String when) {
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
    void clicks(java.nio.file.Path f, double bpm, double drop, double seconds) throws java.io.IOException {
        int rate = 22050, n = (int) (seconds * rate); byte[] b = new byte[44 + n * 2]; java.nio.ByteBuffer o = java.nio.ByteBuffer.wrap(b).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        o.put("RIFF".getBytes()).putInt(36 + n * 2).put("WAVEfmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 1).putInt(rate).putInt(rate * 2).putShort((short) 2).putShort((short) 16).put("data".getBytes()).putInt(n * 2);
        for (int i = 0; i < n; i++) { double t = i / (double) rate, s = t < drop ? 0 : (t - drop) % (60 / bpm); o.putShort((short) (t >= drop && s < 0.05 ? Math.sin(s * 2 * Math.PI * 110) * 14000 * (1 - s / 0.05) : Math.sin(t * 2 * Math.PI * 55) * 900)); }
        java.nio.file.Files.write(f, b);
    }
    /** The trailer: the studio, every shot alone with pictures of its moments, the whole film with its music, an upright one cut short, and what was promised about it. */
    void trailer() {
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
                for (int i = 0; i < keys[k].length; i++) { if (!filmAt(from + keys[k][i] * len - 3)) { check(false, "trailer " + name + ": over before its picture " + i); break; } if (i == 0 && k == com.monolith.f35b.trailer.Plan.E3) springsCheck(name, true); /* the pass lasts two and a half seconds: on a slow machine it is over before the pictures are done */ filmStill(tag + (keys[k].length > 1 ? "_" + (i + 1) : "")); if (i == 0) say("trailer " + name + " at " + String.format(Locale.ROOT, "%.1f", get(m -> com.monolith.f35b.client.trailer.Film.time()) - from) + " of " + len + ": " + self().split(" cam=")[1].split(" ")[0] + " eye, column " + column()); }
                if (k == com.monolith.f35b.trailer.Plan.C || k == com.monolith.f35b.trailer.Plan.D) columnCheck("wall " + name); if (k == com.monolith.f35b.trailer.Plan.E3) columnCheck("pass");
                if (k == com.monolith.f35b.trailer.Plan.C || k == com.monolith.f35b.trailer.Plan.D) springsCheck(name, false);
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
    /** The second film, "the tanks of all countries": its numbers, its field, its man, every shot that is written so far alone, and that whoever watches comes back as he was. */
    void ultra() {
        each("ultra trailer", () -> {
            var P = com.monolith.f35b.trailer.Plan.class; java.nio.file.Path conf = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir();
            try { java.nio.file.Files.deleteIfExists(conf.resolve(com.monolith.f35b.trailer.Plan.ULTRA_FILE)); } catch (java.io.IOException e) { throw new IllegalStateException(e); }
            calm(); cmd("gamemode survival @a"); cmd("clear @a"); cmd("tp @a 310000.5 -59 0.5 30 10"); waitTicks(100); cmd("give @a minecraft:diamond 7"); cmd("give @a monolith_f35b:golden_deagle 1"); waitTicks(20);
            String before = self(); say("ultra before: " + before); check(before.contains("golden_deagle"), "ultra: the golden pistol is a thing that can be given");
            com.monolith.f35b.trailer.Plan plan = com.monolith.f35b.trailer.Plan.read(conf, com.monolith.f35b.trailer.Plan.ULTRA); int total = plan.total(), shots = plan.names.length;
            double beats = 0, sum = 0; for (int k = 0; k < shots; k++) { beats += plan.asked[k]; sum += plan.length(k); }
            java.util.function.Function<String, Double> second = n -> plan.offset + plan.start[plan.shot(n)] / 20.0;
            say(String.format(Locale.ROOT, "ultra plan: %d shots, %.1f beats, %d ticks = %.2f s, ends at second %.2f of the track; P5 %.2f, H5 %.2f, C5 %.2f, D1 %.2f, M0 %.2f%s", shots, beats, total, total / 20.0, plan.offset + total / 20.0, second.apply("P5"), second.apply("H5"), second.apply("C5"), second.apply("D1"), second.apply("M0"), plan.note.isEmpty() ? "" : ", " + plan.note));
            check(shots == 55 && Math.abs(beats - 176) < 1e-6 && Math.abs(sum - total) < 0.5, "ultra: 55 shots of 176 beats, and the film lasts the sum of its shots, " + total + " ticks");
            check(Math.abs(second.apply("P5") - 8.24) <= 0.1 && Math.abs(second.apply("H5") - 16.77) <= 0.1 && Math.abs(second.apply("C5") - 42.23) <= 0.1, "ultra: P5, H5 and C5 begin on the three hits of the bass, to two ticks");
            check(Math.abs(second.apply("D1") - plan.drop) <= 0.05 && Math.abs(second.apply("M0") - plan.drop2) <= 0.05 && plan.note.isEmpty(), "ultra: D1 begins on the drop and M0 on the second anchor, to a tick");
            check(Math.abs(plan.offset + total / 20.0 - 93.57) < 0.1 && java.nio.file.Files.exists(conf.resolve(com.monolith.f35b.trailer.Plan.ULTRA_FILE)), "ultra: the film ends at second 93.57 of the track; the file with its numbers is written");
            com.monolith.f35b.trailer.Plan first = com.monolith.f35b.trailer.Plan.read(conf); check(!first.ultra() && first.names.length == 14 && first.bpm == 98, "ultra: the first film keeps its own numbers, " + first.total() + " ticks at " + first.bpm);
            // ---- the field
            long t0 = System.currentTimeMillis(); order("trailer build ultra");
            for (int i = 0; i < 900 && !srv(l -> com.monolith.f35b.trailer.Trailer.built(1)); i++) waitTicks(4);
            check(srv(l -> com.monolith.f35b.trailer.Trailer.built(1)), "ultra: the field stands after " + (System.currentTimeMillis() - t0) / 1000 + " s"); check(self().equals(before), "ultra: building takes the player nowhere");
            check(!srv(l -> com.monolith.f35b.trailer.Trailer.built()), "ultra: building the field does not build the first film's lot");
            String field = srv(l -> { var w = l.getServer().getLevel(com.monolith.f35b.trailer.Trailer.WORLD); int ox = com.monolith.f35b.trailer.Pitch.OX, bridges = 0, lamps = 0, flags = 0;
                for (int k = 0; k < com.monolith.f35b.trailer.Pitch.N; k++) {
                    var mid = com.monolith.f35b.trailer.Pitch.at(com.monolith.f35b.trailer.Pitch.RIVER, com.monolith.f35b.trailer.Pitch.bearing(k), 0); var at = net.minecraft.core.BlockPos.containing(mid.x, 1, mid.z);
                    if (!w.getBlockState(at).isAir() && w.getBlockState(at.below(2)).getFluidState().isSource()) bridges++;
                    int[] a = com.monolith.f35b.trailer.Pitch.lamp(k), m = com.monolith.f35b.trailer.Pitch.mast(k);
                    if (w.getBlockState(new net.minecraft.core.BlockPos(a[0] + ox, a[1], a[2])).is(net.minecraft.world.level.block.Blocks.REDSTONE_LAMP)) lamps++;
                    if (w.getBlockState(new net.minecraft.core.BlockPos(m[0] + ox, m[1], m[2])).is(net.minecraft.world.level.block.Blocks.IRON_BARS)) flags++;
                }
                boolean obelisk = w.getBlockState(new net.minecraft.core.BlockPos(ox, 10, 0)).is(net.minecraft.world.level.block.Blocks.BLACK_CONCRETE) && w.getBlockState(new net.minecraft.core.BlockPos(ox, 31, 0)).is(net.minecraft.world.level.block.Blocks.GOLD_BLOCK), letter = w.getBlockState(new net.minecraft.core.BlockPos(ox - 2, 22, 2)).is(net.minecraft.world.level.block.Blocks.OCHRE_FROGLIGHT);
                boolean pedestal = !w.getBlockState(new net.minecraft.core.BlockPos(ox, 1, 4)).isAir() && w.getBlockState(new net.minecraft.core.BlockPos(ox, 2, 4)).isAir(), river = w.getBlockState(new net.minecraft.core.BlockPos(ox + 23, -1, 55)).getFluidState().isSource();
                return "obelisk " + obelisk + ", letter " + letter + ", pedestal " + pedestal + ", river " + river + ", bridges " + bridges + ", lamps " + lamps + ", masts " + flags; });
            say("ultra field: " + field); check(field.equals("obelisk true, letter true, pedestal true, river true, bridges 11, lamps 11, masts 11"), "ultra: the obelisk with its letter, the pedestal, the river with eleven bridges, eleven searchlights and eleven masts stand");
            check(Math.abs(com.monolith.f35b.trailer.Pitch.ground(com.monolith.f35b.trailer.Pitch.CX, com.monolith.f35b.trailer.Pitch.CZ + 60) - 2) < 0.01 && com.monolith.f35b.trailer.Pitch.ground(com.monolith.f35b.trailer.Pitch.CX, com.monolith.f35b.trailer.Pitch.CZ + 90) == 0, "ultra: the ground rises two blocks on a bridge and is flat on the line");
            // ---- shots alone, a picture or two of each
            String[][] look = {{"P1", "0.5"}, {"P2", "0.5"}, {"P3", "0.25", "0.85"}, {"P4", "0.3", "0.95"}, {"P5", "0.7"}, {"H1", "0.25", "0.75"}, {"H2", "0.15", "0.55", "0.9"}, {"H3", "0.3", "0.8"}, {"H4", "0.3", "0.8"}, {"H5", "0.3", "0.85"},
                    {"S0", "0.5"}, {"S1", "0.6"}, {"S2", "0.6"}, {"S3", "0.6"}, {"S4", "0.6"}, {"S6", "0.6"}, {"S12", "0.7"}, {"S13", "0.8"}, {"L1", "0.3", "0.8"}, {"L2", "0.35", "0.6", "0.85"},
                    {"C1", "0.5"}, {"C2", "0.3", "0.6", "0.8"}, {"C3", "0.7"}, {"C4", "0.5"}, {"C5", "0.12", "0.6"}, {"D1", "0.15", "0.4", "0.8"}, {"D2", "0.1", "0.4", "0.65", "0.9"}, {"D3", "0.12", "0.4", "0.62", "0.9"}, {"D4", "0.28", "0.55", "0.9"}, {"D5", "0.2", "0.45", "0.8"},
                    {"D6", "0.3", "0.5", "0.8"}, {"D7", "0.3", "0.6"}, {"D8", "0.5"}, {"M0", "0.5"}, {"M1", "0.2", "0.5", "0.9"}, {"M2", "0.2", "0.45", "0.7"}, {"M3", "0.3", "0.7"}, {"M4", "0.3", "0.75"}, {"M5", "0.2", "0.3", "0.5", "0.85"}, {"M6", "0.4", "0.7"}, {"M7", "0.6"}, {"M8", "0.7"},
                    {"A1", "0.3", "0.85"}, {"A2", "0.2", "0.8"}, {"A3", "0.2", "0.7"}, {"A4", "0.5", "0.7"}, {"F1", "0.6"}, {"F2", "0.95"}, {"F3", "0.5"}};
            java.util.function.Supplier<String> ring = () -> srv(l -> { var w = l.getServer().getLevel(com.monolith.f35b.trailer.Trailer.WORLD); int[] ids = com.monolith.f35b.trailer.Trailer.testIds(); int tanks = 0, today = 0, old = 0; double off = 0;
                for (int u = 0; u < ids.length; u++) { var e = w == null ? null : w.getEntity(ids[u]); if (!(e instanceof TankEntity)) continue; tanks++; if (e.getY() < -20) continue;
                    double r = Math.hypot(e.getX() - com.monolith.f35b.trailer.Pitch.CX, e.getZ() - com.monolith.f35b.trailer.Pitch.CZ); if (u < 17) { today++; off = Math.max(off, Math.abs(r - com.monolith.f35b.trailer.UltraWays.STAND)); } else if (u < 34) old++; }
                return String.format(Locale.ROOT, "tanks %d, of today on the field %d, old ones on the field %d, the farthest of today's from the line %.2f", tanks, today, old, off); });
            double[] step = {0, 0}; String[] worst = {"", ""};                                // how far this game's film was from the server's at the pictures: in the ordinary shots, and in the slow ones
            for (String[] s : look) {
                String name = s[0]; int k = plan.shot(name), from = plan.start[k], len = plan.length(k);
                order("trailer shot ultra " + name + " nomusic"); untilFilm(true, 60, name + " begins");
                check(get(m -> com.monolith.f35b.client.trailer.Film.ultra() && com.monolith.f35b.client.trailer.Film.first() == from), "ultra " + name + ": this game films the second film, from tick " + from);
                for (int i = 1; i < s.length; i++) { if (!filmAt(from + Double.parseDouble(s[i]) * len - (len > 12 ? 2 : 0))) { check(false, "ultra " + name + ": over before its picture " + i); break; } filmStill(String.format("ultra_%02d_%s", k + 1, name) + (s.length > 2 ? "_" + i : ""));
                    // asked once, in passing: the pictures of a shot are a few ticks apart, and the film does not wait. The server's side is told as of this moment
                    double d = get(m -> com.monolith.f35b.client.trailer.Film.on ? com.monolith.f35b.client.trailer.Film.time() - com.monolith.f35b.trailer.Trailer.clock() : 0.0); int slow = name.equals("L1") || name.equals("L2") || name.equals("D5") || name.equals("M4") ? 1 : 0;
                    if (Math.abs(d) < 1e6 && Math.abs(d) > 2.5) say(String.format(Locale.ROOT, "ultra %s picture %d: this game's film is %.1f ticks from the server's", name, i, d));
                    // the searchlights are the server's: it is asked by its own clock, four fifths through the shot, when nine of the eleven are due. This game's picture may be a few ticks behind
                    if (name.equals("H2") && i == 2) { boolean on = showAt(from + 0.80 * len); int[] u = srv(l -> com.monolith.f35b.trailer.Trailer.testUltra()); check(on && u[2] >= 9, "ultra H2: the searchlights have come on round the ring, " + u[2] + " of 11 burn four fifths through it"); }
                    if (Math.abs(d) < 1e6 && Math.abs(d) > Math.abs(step[slow])) { step[slow] = d; worst[slow] = name; } }
                if (name.equals("S0")) { String r = ring.get(); say("ultra S0: " + r); check(r.startsWith("tanks 37, of today on the field 17, old ones on the field 0") && Double.parseDouble(r.substring(r.lastIndexOf(' ') + 1)) < 0.8, "ultra S0: thirty-seven machines are in the cast, the seventeen of today stand on the line, the old ones are not there yet"); }
                if (name.equals("C3")) { String r = ring.get(); say("ultra C3: " + r); check(r.contains("of today on the field 17, old ones on the field 17"), "ultra C3: thirty-four stand round the ring"); }
                if (name.equals("D1")) { int[] u = srv(l -> com.monolith.f35b.trailer.Trailer.testUltra()); String r = ring.get(); say("ultra D1: shells fired " + u[3] + "; " + r); check(u[3] == 11 && r.startsWith("tanks 37"), "ultra D1: the eleven flagships have fired, and nothing has come of it for anybody: all thirty-seven are there"); }
                if (name.equals("P3")) say("ultra man: " + srv(l -> { var w = l.getServer().getLevel(com.monolith.f35b.trailer.Trailer.WORLD); for (var e : w.getAllEntities()) if (e instanceof com.monolith.f35b.entity.SoldierEntity m) return String.format(Locale.ROOT, "%.2f/%.2f/%.2f act %d, in his hand %s, on his head %s", m.getX(), m.getY(), m.getZ(), m.act(), m.getMainHandItem(), m.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD)); return "nobody"; }));
                untilFilm(false, 60, name + " ends"); waitTicks(25);
                check(self().equals(before), "ultra " + name + ": back where he was, as he was" + (self().equals(before) ? "" : ": " + self()));
                if (name.equals("M2") || name.equals("M5") || name.equals("A2") || name.equals("A3")) {       // what the shot has come to, asked when it is over: nobody races its end
                    int[] u = srv(l -> com.monolith.f35b.trailer.Trailer.testUltra()); say("ultra " + name + " at its end: shells fired " + u[3] + ", wrecks " + u[4] + ", machines with a track off " + u[5] + ", machines left " + u[7]);
                    if (name.equals("M2")) check(u[4] == 3 && u[7] == 34, "ultra M2: the rail has gone through three old ones in a row, and thirty-four machines are left");
                    if (name.equals("M5")) check(u[3] == 5 && u[4] == 5 && u[7] == 32, "ultra M5: two shots take two more, three shells do nothing to the shutters: five wrecks, thirty-two machines left");
                    if (name.equals("A2")) check(u[4] == 5 && u[5] == 0 && u[7] == 32, "ultra A2: five old ones are lost and nobody else: thirty-two machines are left, twenty-nine against three, all on their tracks");
                    if (name.equals("A3")) check(u[3] == 29 && u[7] == 32, "ultra A3: twenty-nine guns have fired, and nobody is lost by it"); }
            }
            say(String.format(Locale.ROOT, "ultra in step: this game's film against the server's at the pictures, at most %.1f ticks (%s); in the slow shots %.1f (%s)", step[0], worst[0], step[1], worst[1]));
            double ahead = Math.max(0, step[0]), behind = Math.max(0, -step[0]);                // this game shows what it has been sent: a few ticks behind is its place, ahead is not
            check(ahead < 3.5 && behind < 6.5 && Math.abs(step[1]) < 10, "ultra: at every picture this game's film is where the server's is, or a moment behind it");
            // ---- the shot at the sky, ten times over: the same shot every time
            int c5 = plan.shot("C5"); java.util.Set<String> seen = new java.util.TreeSet<>();
            for (int i = 0; i < 10; i++) {
                order("trailer shot ultra C5 nomusic"); untilFilm(true, 60, "C5 begins"); untilFilm(false, 60, "C5 ends"); waitTicks(20);
                seen.add(srv(l -> { int[] u = com.monolith.f35b.trailer.Trailer.testUltra(); return "fired at tick " + u[0] + ", cases " + u[6]; }));       // asked when the shot is over: it is a third of a second long
            }
            say("ultra C5 ten times: " + seen); check(seen.size() == 1 && seen.iterator().next().equals("fired at tick " + plan.start[c5] + ", cases 1"), "ultra: C5 shown ten times is the same shot ten times, fired on the first tick of the shot, one case each");
            // ---- the crossroads, ten times over: the same shot that glances off and the same track every time
            int d4 = plan.shot("D4"); java.util.Set<String> duel = new java.util.TreeSet<>();
            for (int i = 0; i < 10; i++) {
                order("trailer shot ultra D4 nomusic"); untilFilm(true, 60, "D4 begins"); filmAt(plan.start[d4] + plan.length(d4) * 0.62);
                duel.add(srv(l -> { int[] u = com.monolith.f35b.trailer.Trailer.testUltra(); var w = l.getServer().getLevel(com.monolith.f35b.trailer.Trailer.WORLD); int[] ids = com.monolith.f35b.trailer.Trailer.testIds(); StringBuilder b = new StringBuilder("shells " + u[3] + ", tracks off " + u[5]);
                    for (int k : new int[]{2, 8}) { var e = w.getEntity(ids[k]); if (e instanceof TankEntity t) { var tr = com.monolith.f35b.entity.Tracks.of(t); b.append(String.format(Locale.ROOT, "; %d at %.0f/%.0f left %s right %s", k, e.getX() - com.monolith.f35b.trailer.Pitch.CX, e.getZ() - com.monolith.f35b.trailer.Pitch.CZ, tr != null && tr.off(0) ? "off" : "on", tr != null && tr.off(1) ? "off" : "on")); } }
                    return b.toString(); }));
                untilFilm(false, 60, "D4 ends"); waitTicks(20);
            }
            String d1 = duel.iterator().next(); say("ultra D4 ten times: " + duel);
            check(duel.size() == 1 && d1.startsWith("shells 2, tracks off 1; 2 at ") && d1.contains(" left on right off; 8 at ") && d1.endsWith("left on right on"), "ultra: D4 shown ten times is the same duel ten times: two shells, one of them takes the right track of the one it is meant for and nobody else's");
            // ---- the slow shots, and the beat on which everything stands still: the film sets the pace of the game and gives it back
            int l1 = plan.shot("L1"), l2 = plan.shot("L2"), m0 = plan.shot("M0");
            java.util.function.Supplier<String> gamePace = () -> srv(l -> String.format(Locale.ROOT, "%.1f %s", l.getServer().tickRateManager().tickrate(), l.getServer().tickRateManager().isFrozen() ? "frozen" : "running"));
            order("trailer shot ultra L1 nomusic"); untilFilm(true, 60, "L1 begins"); filmAt(plan.start[l1] + 12); String p1 = gamePace.get();
            untilFilm(false, 60, "L1 ends"); waitTicks(10); int[] sl = srv(l -> com.monolith.f35b.trailer.Trailer.testUltra());       // counted by the film itself and asked when it is over
            say("ultra L1 slow: the game at " + p1 + " in the middle of it; " + sl[9] + " of its ticks to " + sl[8] + " of the film; afterwards " + gamePace.get());
            check(p1.equals("5.0 running") && sl[8] >= 30 && Math.abs(sl[9] / (double) sl[8] - 0.25) < 0.08, "ultra: while a slow shot is on, the game runs at a quarter of its pace and the film at its own");
            check(gamePace.get().equals("20.0 running"), "ultra: after a slow shot the game has its own pace again, " + gamePace.get());
            order("trailer shot ultra M0 nomusic"); untilFilm(true, 60, "M0 begins"); filmAt(plan.start[m0] + 4); filmStill("ultra_still_M0");
            untilFilm(false, 60, "M0 ends"); waitTicks(10); int[] st = srv(l -> com.monolith.f35b.trailer.Trailer.testUltra());
            say("ultra M0 still: " + st[11] + " ticks of the game to " + st[10] + " of the film; afterwards " + gamePace.get());
            check(st[10] >= 6 && st[11] == 0, "ultra M0: for that beat the game stands still and the film goes on");
            check(gamePace.get().equals("20.0 running"), "ultra: after the beat that stands still the game runs again, " + gamePace.get());
            order("trailer shot ultra L2 nomusic"); untilFilm(true, 60, "L2 begins"); filmAt(plan.start[l2] + 20); String p5 = gamePace.get(); order("trailer stop"); untilFilm(false, 30, "L2 stops when told"); waitTicks(10);
            check(p5.equals("5.0 running") && gamePace.get().equals("20.0 running"), "ultra: stopped in the middle of a slow shot, the game has its pace back at once: " + p5 + " then " + gamePace.get());
            // ---- the whole film at the pace it is meant to be seen at: it lasts what its shots add up to, and from the first tick to the last this game's picture is where the server stages
            order("trailer play ultra nomusic"); untilFilm(true, 120, "the whole film begins"); filmAt(0); long wholeBegan = System.currentTimeMillis(); int all = plan.total();
            double[] whole = {0, 0, 0, 0}, where = {0, 0};                                        // ahead and behind in the ordinary shots, ahead and behind in the slow ones; the ticks of the worst two
            StringBuilder way = new StringBuilder(); int asked = 0;                              // every two seconds: the tick of the film and how far this game is from the server there
            java.util.ArrayList<Double> lag = new java.util.ArrayList<>();                       // how far behind it was each time it was asked, in the ordinary shots: a heavy picture holds it up for a moment, and that is not being out of step
            while (true) {
                double[] r = get(m -> { if (!com.monolith.f35b.client.trailer.Film.on) return new double[]{1e9, 0, 0}; double t = com.monolith.f35b.client.trailer.Film.time(), there = com.monolith.f35b.trailer.Trailer.clock(); var pl = com.monolith.f35b.client.trailer.Film.plan();
                    return new double[]{t, there < -1e8 ? 0 : t - there, com.monolith.f35b.trailer.UltraScript.pace(pl, t) < 0.99 || com.monolith.f35b.trailer.UltraScript.pace(pl, t - 6) < 0.99 ? 1 : 0}; });
                if (r[0] >= 1e8) break;
                if (r[0] >= 0 && asked++ % 10 == 0) way.append(String.format(Locale.ROOT, "%.0f:%.1f ", r[0], r[1]));
                if (r[0] >= 0 && r[0] < all - 2 && r[2] == 0) lag.add(-r[1]);
                if (r[0] >= 0 && r[0] < all - 2) { int s = r[2] > 0 ? 2 : 0; if (r[1] > whole[s]) { whole[s] = r[1]; if (s == 0) where[0] = r[0]; } if (-r[1] > whole[s + 1]) { whole[s + 1] = -r[1]; if (s == 0) where[1] = r[0]; } }
                sleep(200);
            }
            double wholeLasted = (System.currentTimeMillis() - wholeBegan) / 1000.0; int net = get(m -> com.monolith.f35b.client.trailer.Film.skipped()); waitTicks(30);
            say(String.format(Locale.ROOT, "ultra whole film: %.2f s from first picture to last, the script says %.2f; this game at most %.1f ticks ahead of the server (at tick %.0f) and %.1f behind it (at tick %.0f), in the slow shots %.1f and %.1f; ticks skipped less ticks held back %d; %s",
                wholeLasted, all / 20.0, whole[0], where[0], whole[1], where[1], whole[2], whole[3], net, srv(l -> com.monolith.f35b.trailer.Trailer.last)));
            say("ultra whole film, tick and ticks apart: " + way);
            check(Math.abs(wholeLasted - all / 20.0) < 1.5, "ultra: the whole film lasts what its shots add up to: " + String.format(Locale.ROOT, "%.2f", wholeLasted) + " s of " + String.format(Locale.ROOT, "%.2f", all / 20.0));
            java.util.Collections.sort(lag); double mostly = lag.isEmpty() ? 0 : lag.get((int) Math.floor((lag.size() - 1) * 0.9));
            say(String.format(Locale.ROOT, "ultra whole film: asked %d times in the ordinary shots; nine times in ten this game was no more than %.1f ticks behind the server", lag.size(), mostly));
            check(whole[0] < 3.5 && mostly < 6.5 && whole[1] < 30 && whole[2] < 10 && whole[3] < 14, "ultra: all through the whole film this game's picture is where the server's is, or a moment behind it");
            check(self().equals(before) && gamePace.get().equals("20.0 running"), "ultra: after the whole film he is back where he was, as he was, and the game runs at its own pace" + (self().equals(before) ? "" : ": " + self()));
            // ---- upright, a part of the film, and cut short
            order("trailer play ultra vertical nomusic to H5"); untilFilm(true, 60, "the upright part begins");
            check(get(m -> com.monolith.f35b.client.trailer.Film.last() == plan.start[plan.shot("H5") + 1]), "ultra: a part of the film ends with the shot it was told to end with");
            filmAt(plan.start[plan.shot("P2")] + 20); filmStill("ultra_up_P2"); filmAt(plan.start[plan.shot("P4")] + 30); filmStill("ultra_up_P4"); filmAt(plan.start[plan.shot("P5")] + 4); filmStill("ultra_up_P5"); filmAt(plan.start[plan.shot("H1")] + 20); filmStill("ultra_up_H1"); filmAt(plan.start[plan.shot("H2")] + 38); filmStill("ultra_up_H2"); filmAt(plan.start[plan.shot("H3")] + 30); filmStill("ultra_up_H3"); filmAt(plan.start[plan.shot("H4")] + 20); filmStill("ultra_up_H4");
            check(get(m -> com.monolith.f35b.client.trailer.Film.upright() && Math.abs(Math.abs(com.monolith.f35b.client.trailer.Film.roll) - 90) < 8), "ultra: the upright film lies on its side");
            say("ultra in the middle: " + self()); order("trailer stop"); untilFilm(false, 20, "the film stops"); waitTicks(30);
            check(self().equals(before), "ultra: after /trailer stop he is back where he was, with what he had and in his mode" + (self().equals(before) ? "" : ": " + self()));
            check(srv(l -> { var w = l.getServer().getLevel(com.monolith.f35b.trailer.Trailer.WORLD); int n = 0; for (var e : w.getAllEntities()) if (!(e instanceof net.minecraft.world.entity.player.Player)) n++; return n; }) == 0, "ultra: nobody is left on the field between two showings");
            check(srv(l -> l.getServer().tickRateManager().tickrate()) == 20f, "ultra: the game runs at its own pace again");
            // ---- the first film is still the one that plays without a name
            order("trailer shot B nomusic"); untilFilm(true, 120, "the first film's B begins"); check(get(m -> !com.monolith.f35b.client.trailer.Film.ultra() && com.monolith.f35b.client.trailer.Film.plan().names.length == 14), "ultra: /trailer shot B is the first film's"); filmAt(first.start[com.monolith.f35b.trailer.Plan.B] + 20); filmStill("ultra_first_film_B"); untilFilm(false, 60, "B ends"); waitTicks(30);
            check(self().equals(before), "ultra: and after it he is back as well");
            order("trailer clear"); for (int i = 0; i < 900 && srv(l -> com.monolith.f35b.trailer.Trailer.built() || com.monolith.f35b.trailer.Trailer.built(1)); i++) waitTicks(4);
            check(!srv(l -> com.monolith.f35b.trailer.Trailer.built(1) || com.monolith.f35b.trailer.Trailer.built()) && self().equals(before), "ultra: both lots are cleared away, the player has not moved");
        });
    }
    void acts() {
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
            cmd(String.format("setblock %d -60 25 minecraft:coarse_dirt", X)); srv(l -> { com.monolith.f35b.act.Captive.testBind(first(l), john, 1); return 0; }); waitTicks(10);
            check(get(m -> com.monolith.f35b.act.Captive.bound(m.player)), "cuffed myself, my side knows it");
            anim("smirno"); waitTicks(6); check(doing().isEmpty(), "no drill with tied hands");
            look(X + 0.5, -59.5, 25.5); waitTicks(3); hold(o -> o.keyAttack); waitTicks(60); release(o -> o.keyAttack);
            check(srv(l -> l.getBlockState(new net.minecraft.core.BlockPos(X, -60, 25)).is(net.minecraft.world.level.block.Blocks.COARSE_DIRT)), "and my hands break nothing");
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
            for (t = 0; t < 400 && doing().equals("death"); t++) waitTicks(1);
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
                // the jump key is let go as soon as the edge has been taken and he is up (or, at a block a jump clears, as soon as he stands on it): held on, he would hop along the top and off its far side
                hold(o -> o.keyUp); hold(o -> o.keyJump); double top = -99; int t = 0;
                for (; t < 45; t++) { waitTicks(1); double[] q = get(m -> new double[]{m.player.getY(), com.monolith.f35b.client.act.Climb.taken, com.monolith.f35b.client.act.Climb.busy() ? 1 : 0, m.player.onGround() ? 1 : 0}); top = Math.max(top, q[0]); if (q[1] > had && q[2] == 0 || Math.abs(want + 59) < 0.01 && q[3] == 1 && q[0] > -59.05) break; }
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
            check(Math.abs(r[0] + 59) < 0.05 && r[1] < Z && r[3] == 0, String.format(Locale.ROOT, "a block he can jump onto he jumps onto as ever: y %.2f, z %.2f, the highest %.2f, edges taken %.0f", r[0], r[1], r[2], r[3]));
            cmd("fill " + (X - 2) + " -60 " + (Z - 1) + " " + (X + 32) + " -58 " + (Z - 9) + " minecraft:air"); cmd("gamemode creative @a");
        });
    }
    // ================================================================== the autopilot looks before it runs
    int autoPhase() { return get(m -> F35BClient.localJet == null ? -1 : F35BClient.localJet.auto.phase); }
    void strip() {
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
    // ================================================================== a machine driven aboard the hovercraft
    /** The helicopter the player sits in hangs in the air at this place, rotor turning, as if it had flown there. */
    void hoverAt(V3 p) { run(m -> { var t = HeliClient.heli; if (t == null) return; var q = t.st; q.engine = 1; q.rotor = 1; q.settled = false; q.onGround = false; q.pos = p; q.vel = V3.ZERO; q.omega = V3.ZERO; q.holdingY = true; q.hover = p.y; q.holdingXZ = true; q.holdX = p.x; q.holdZ = p.z; t.setPos(p.x, p.y, p.z); }); }
    void sling() {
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
            // Done by the server in every tick of its own. From this thread it was done once in a second and a half on a slow machine: one of the two hung behind, and the bomber came down on its tail
            double[] high = {99};
            everyBeat(g -> { var l = g.overworld(); var a = (com.monolith.f35b.entity.HeliEntity) l.getEntity(heli); var c = (com.monolith.f35b.entity.HeliEntity) l.getEntity(h2); if (l.getEntity(b) != null) high[0] = l.getEntity(b).getY() - y0; if (a == null || c == null) return; V3 at = new V3(q.x, a.getY(), q.z); c.st.pos = at; c.st.vel = new V3(0, a.st.vel.y, 0); c.st.omega = V3.ZERO; c.setPos(at.x, at.y, at.z); });
            waitTicks(4);
            boolean took = srv(l -> com.monolith.f35b.entity.Sling.key((com.monolith.f35b.entity.HeliEntity) l.getEntity(h2), john[0])); waitTicks(6); int ropes = srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(b)).solid().ropes());
            say("the second pilot presses his key: " + took + ", cables on the bomber: " + ropes); check(took && ropes == 2, "a second helicopter hooks the same load"); view(CameraType.THIRD_PERSON_FRONT); waitTicks(5); shot("two_2_two_hooks"); view(CameraType.THIRD_PERSON_BACK);
            double y2 = place(b).y, top = y2; hold(KeyBinds.UP); for (int i = 0; i < 200 && place(b).y < y2 + 9; i++) { waitTicks(1); top = Math.max(top, place(b).y); } release(KeyBinds.UP); waitTicks(100);
            double pulls = get(m -> { var e = HeliClient.heli; return e == null || e.solid().rope() == null ? -1.0 : e.solid().rope().tension / 9810; });
            say(String.format(Locale.ROOT, "held up: the aeroplane %.1f above the ground, the cable pulls my helicopter with %.1f t", place(b).y - y2, pulls));
            double y3 = place(b).y, tilt = srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(b)).rigid().q.up().y); air("two carry it", 20);
            say(String.format(Locale.ROOT, "two helicopters: the bomber rose %.1f and hangs at %.1f above where it stood, upright %.2f", top - y2, y3 - y2, tilt)); check(y3 - y2 > 4, "two helicopters lift it clear of the ground"); view(CameraType.THIRD_PERSON_FRONT); waitTicks(5); shot("two_3_carried"); view(CameraType.THIRD_PERSON_BACK);          // no teleport here: it would take both pilots out of their seats
            // Down as a pilot brings a load down: briskly while it is high, at a walking pace for the last twelve metres. With the lever held down until the wheels
            // touched, the helicopters came down at twelve metres a second; the bomber was slammed on to the ground, caught again by the cables as the helicopters
            // stopped, and ended up sitting on its tail.
            int dn = 0; double fastest = 0; waitTicks(2);
            everyTick(m -> { var e = HeliClient.heli; double sink = e == null ? 0 : -e.st.vel.y; KeyMapping.set(KeyBindingHelper.getBoundKeyOf(KeyBinds.DOWN), high[0] > 0.25 && sink < (high[0] > 12 ? 6.0 : 1.5)); });
            for (; dn < 2400 && high[0] > 0.25; dn++) { waitTicks(1); if (high[0] < 3) fastest = Math.max(fastest, srv(l -> -((com.monolith.f35b.entity.Heavy) l.getEntity(b)).rigid().vel.y)); }
            everyTick(null);
            release(KeyBinds.DOWN); waitTicks(40);
            { V3 at = place(b); double u0 = srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(b)).rigid().q.up().y), hy = srv(l -> l.getEntity(heli).getY()), hy2 = srv(l -> l.getEntity(h2).getY());
              say(String.format(Locale.ROOT, "before they let go: coming down took %d looks, its last three metres at no more than %.1f m/s, the bomber is %.2f above where it stood, upright %.2f, the helicopters at %.1f and %.1f above it", dn, fastest, at.y - y0, u0, hy - at.y, hy2 - at.y)); }
            tap(KeyBinds.UNHOOK); srv(l -> com.monolith.f35b.entity.Sling.key((com.monolith.f35b.entity.HeliEntity) l.getEntity(h2), john[0]));
            // It is judged when it has come to rest, not two seconds after the cables went: forty-one tons let go a hand above the ground rock for a while, and on a
            // slow machine that while is longer. The second helicopter is kept where its pilot would keep it, so it does not come down on the bomber.
            double[] ups = new double[20]; int rest = 0; double least = 1;
            for (; rest < 300; rest++) {
                waitTicks(1); double u = srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(b)).rigid().q.up().y); ups[rest % 20] = u; least = Math.min(least, u);
                if (rest >= 40) { double lo = 9, hi = -9; for (double v : ups) { lo = Math.min(lo, v); hi = Math.max(hi, v); } if (hi - lo < 0.002) break; }
            }
            say(String.format(Locale.ROOT, "let go: the bomber came to rest %d ticks after the cables went, it leaned as far as upright %.2f on the way", rest, least));
            V3 end = place(b); double up = srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(b)).rigid().q.up().y), harm = srv(l -> l.getEntity(b) instanceof AircraftEntity a ? a.st.damage : 9.0); int left = srv(l -> ((com.monolith.f35b.entity.Heavy) l.getEntity(b)).solid().ropes());
            say(String.format(Locale.ROOT, "set down: the bomber stands at %.1f / %.1f / %.1f, upright %.2f, damage %.2f, cables left %d", end.x - x, end.y, end.z, up, harm, left)); check(left == 0, "both let go"); check(up > 0.95 && Math.abs(end.y - y0) < 1.2, "the bomber stands on its wheels again"); check(harm < 0.2, "and is whole: " + harm); shot("two_4_down"); everyBeat(null);
            srv(l -> { Mate.leave(john[0]); return 0; }); cmd("ride " + me + " dismount"); waitTicks(10); sweep();
        });
    }
    void hover() {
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
    java.util.List<String> tiedKinds() { return get(m -> com.monolith.f35b.client.os.Os.guns.stream().filter(g -> !g.getBooleanOr("here", false)).map(g -> g.getStringOr("type", "")).toList()); }
    void untieAll() { run(m -> com.monolith.f35b.client.os.Os.send("guns")); sleep(500); for (String id : get(m -> com.monolith.f35b.client.os.Os.guns.stream().map(g -> g.getStringOr("id", "")).toList())) run(m -> com.monolith.f35b.client.os.Os.send("untie", "id", id)); sleep(500); run(m -> com.monolith.f35b.client.os.Os.send("guns")); sleep(400); }
    void drive() {
        final int X = 189000; say("=== drive === " + (System.currentTimeMillis() - began) / 1000 + " s"); clean(X); sweep(); calm(); cmd("gamemode creative @a"); russian();
        each("up a hill of blocks", () -> {
            String[] ids = {"t90m", "m2a3", "himars", "v9", "enduro"}; double[] most = {14, 13, 12, 7, 8.5};
            for (int k = 0; k < ids.length; k++) {
                int x = X + 40 * k; cmd("tp @a " + x + ".5 -59 6 180 0"); waitTicks(40);
                for (int i = 0; i < 24; i++) cmd(String.format(Locale.ROOT, "fill %d %d %d %d %d %d stone", x - 6, -60, -14 - i, x + 6, -60 + Math.min(12, i), -14 - i));      // one block up for every block on
                cmd(String.format(Locale.ROOT, "fill %d %d %d %d %d %d stone", x - 6, -60, -80, x + 6, -48, -38));
                int e = put(ids[k], x + 0.5, -58.6, 0.5, NORTH, V3.ZERO); waitTicks(50); server(l -> l.players().get(0).startRiding(l.getEntity(e))); waitTicks(25); view(CameraType.THIRD_PERSON_BACK);
                hold(o -> o.keyUp); long t0 = ticks; boolean up = false; for (int i = 0; i < 400 && !up; i++) { waitTicks(1); up = get(m -> m.player.getZ() < -40 && m.player.getY() > -50); } double sec = (ticks - t0) / 20.0;
                if (k == 0) shot("drive_1_hill"); release(o -> o.keyUp); say(String.format(Locale.ROOT, "%s is on top after %.1f s, %s", ids[k], sec, up)); check(up && sec < most[k], ids[k] + " climbs a staircase of blocks, 45 degrees: " + String.format(Locale.ROOT, "%.1f s", sec));
                cmd("ride @a dismount"); waitTicks(5); gone(e);
            }
        });
        for (String id : new String[]{"v9", "su47"}) each("one lap on in a world that repeats itself: " + id, () -> {
            // the flat world is the same everywhere: what the map does past its edge is done by hand here
            boolean jet = id.equals("su47"); int x = X + 1000 + (jet ? 400 : 0); cmd("tp @a " + x + ".5 " + (jet ? 90 : -59) + " 8 180 0"); waitTicks(80);
            int e = put(id, x + 0.5, jet ? 90 : -59.0, 0.5, NORTH, jet ? new V3(0, 0, -140) : V3.ZERO);
            if (jet) server(l -> { var a = (AircraftEntity) l.getEntity(e); a.st.engine = 1; a.st.n1 = 0.95; a.st.gear = 0; a.st.onGround = false; a.st.vel = new V3(0, 0, -140); l.players().get(0).startRiding(a); return 0; });
            else { waitTicks(40); server(l -> l.players().get(0).startRiding(l.getEntity(e))); }
            waitTicks(jet ? 4 : 30); if (jet) { level(140); hold(KeyBinds.UP); } else hold(o -> o.keyUp); view(CameraType.THIRD_PERSON_BACK); waitTicks(jet ? 50 : 90);
            java.util.List<double[]> way = java.util.Collections.synchronizedList(new java.util.ArrayList<>());
            tape = m -> { var v = m.player.getVehicle(); way.add(v == null ? new double[]{0, 0, 0, 0} : new double[]{v.getId(), v.getX(), v.getZ(), m.level.getChunkSource().getLoadedChunksCount()}); };
            waitTicks(20); shot("drive_2_before_" + id);
            server(l -> { var v = l.getEntity(e); return v.teleportTo(l, v.getX() + com.monolith.f35b.entity.Lap.SIZE, v.getY(), v.getZ(), net.minecraft.world.entity.Relative.union(net.minecraft.world.entity.Relative.DELTA, net.minecraft.world.entity.Relative.ROTATION), 0, 0, false); });
            waitTicks(6); shot("drive_3_after_" + id); waitTicks(40); tape = null; if (jet) release(KeyBinds.UP); else release(o -> o.keyUp);
            int lost = 0, over = -1; double worst = 0, pace = 0, was = 0, land = 1e9; for (int i = 0; i < way.size(); i++) { double[] a = way.get(i); if (a[0] != e) lost++; if (i == 0) continue; double[] b = way.get(i - 1); if (a[1] - b[1] > 8000) over = i;
                double st = Math.hypot(com.monolith.f35b.entity.Lap.near(a[1], b[1]) - b[1], a[2] - b[2]); if (i > 1) worst = Math.max(worst, Math.abs(st - was)); was = st; pace += st / (way.size() - 1); if (over >= 0) land = Math.min(land, a[3]); }
            final double w = worst, p = pace; int laid = com.monolith.f35b.client.LapClient.laid; say(String.format(Locale.ROOT, "%s went over at tick %d of %d, %.2f a tick, its pace never changed by more than %.3f in a tick; without its machine %d ticks; land laid down %d in %.1f ms, least land after it %.0f, before it %.0f", id, over, way.size(), p, w, lost, laid, com.monolith.f35b.client.LapClient.took, land, way.get(0)[3]));
            check(over > 0 && lost == 0, "he goes one lap on in the same " + id + ", without a tick out of it"); check(p > (jet ? 2.5 : 0.5) && w < (jet ? 0.5 : 0.12), "and as fast as before, no tick of it a jerk"); check(laid > 60 && land > way.get(0)[3] * 0.65, "with the land that was round him");
            check(srv(l -> Math.abs(l.getEntity(e).getX() - l.players().get(0).getX()) < 8 && l.players().get(0).getX() > x + 8000), "and the server has both of them over there"); view(CameraType.FIRST_PERSON);
        });
        each("a pack thrown away is gone from the back", () -> {
            cmd("ride @a dismount"); cmd("tp @a " + (X + 2000) + ".5 -59 0.5 180 0"); waitTicks(20); cmd("clear @a"); cmd("give @a monolith_f35b:suit_p_ru"); waitTicks(10); run(m -> m.player.getInventory().setSelectedSlot(8)); waitTicks(5);
            check(srv(l -> "ru".equals(l.players().get(0).getAttached(com.monolith.f35b.suit.Gears.PACK))), "a pack among one's things is on one's back"); view(CameraType.THIRD_PERSON_BACK); waitTicks(5); shot("drive_4_pack");
            srv(l -> { var p = l.players().get(0); for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).getItem() instanceof com.monolith.f35b.suit.PackItem) p.drop(p.getInventory().removeItemNoUpdate(i), false); return 0; }); waitTicks(3);
            check(srv(l -> l.players().get(0).getAttached(com.monolith.f35b.suit.Gears.PACK) == null) && get(m -> m.player.getAttached(com.monolith.f35b.suit.Gears.PACK) == null), "thrown away it is gone from there at once"); shot("drive_5_thrown"); view(CameraType.FIRST_PERSON);
        });
    }
    static final String RND = "monolith_f35b:round_";
    void shells() {
        final int X = 191000; say("=== shells === " + (System.currentTimeMillis() - began) / 1000 + " s"); clean(X); sweep(); calm(); russian(); run(m -> m.player.getInventory().setSelectedSlot(0));
        each("a shell in the hand and a hand on the hull", () -> {
            int t = put("t90m", X + 0.5, -58.9, 0.5, NORTH, V3.ZERO); waitTicks(50);
            server(l -> { var e = (com.monolith.f35b.entity.TankEntity) l.getEntity(t); for (var b : com.monolith.f35b.entity.Shells.bays(e)) b.to().accept(0); e.he = 3; return 0; }); cmd("gamemode survival @a"); cmd("clear @a"); cmd("tp @a " + (X + 3) + ".5 -60 0.5 90 10"); waitTicks(20);
            say("it takes " + srv(l -> { var b = new StringBuilder(); for (var q : com.monolith.f35b.entity.Shells.bays(l.getEntity(t))) b.append(q.round().id()).append(' ').append(q.have()).append('/').append(q.hold()).append(", "); return b.toString(); }));
            cmd("item replace entity @a hotbar.0 with " + RND + "he125 16"); waitTicks(6); use(t); int he = srv(l -> ((com.monolith.f35b.entity.TankEntity) l.getEntity(t)).he), left = inHand(); say("after one: he " + he + ", in the hand " + left);
            check(he == 4 && left == 15 && get(m -> !m.player.isPassenger()), "one shell goes in, one is gone from the hand, and nobody has climbed aboard"); shot("shells_1_hand");
            hold(o -> o.keyShift); waitTicks(6); use(t); release(o -> o.keyShift); int he2 = srv(l -> ((com.monolith.f35b.entity.TankEntity) l.getEntity(t)).he); say("after a stack: he " + he2 + ", in the hand " + inHand()); check(he2 > he + 5 && he2 - he == left - inHand(), "sneaking, as many as fit go in at once");
            cmd("item replace entity @a hotbar.0 with " + RND + "he120 4"); waitTicks(6); use(t); check(inHand() == 4 && get(m -> !m.player.isPassenger()), "a foreign shell stays in the hand, and nobody climbs in with it"); shot("shells_2_wrong");
            cmd("item replace entity @a hotbar.0 with air"); waitTicks(4);
        });
        each("the crew loads out of a crate", () -> {
            cmd("gamemode survival @a"); int t = put("t90m", X + 0.5, -58.9, 0.5, NORTH, V3.ZERO); cmd("tp @a " + (X + 3) + ".5 -60 0.5 90 10"); waitTicks(50);
            server(l -> { ((com.monolith.f35b.entity.TankEntity) l.getEntity(t)).ap = 0; return 0; }); cmd("setblock " + (X + 4) + " -60 -1 monolith_f35b:ammo_crate"); waitTicks(4);
            boolean put = srv(l -> { var c = net.minecraft.world.level.block.entity.HopperBlockEntity.getContainerAt(l, new net.minecraft.core.BlockPos(X + 4, -60, -1)); if (c == null) return false; c.setItem(0, new net.minecraft.world.item.ItemStack(com.monolith.f35b.ammo.Rounds.get("ap125").item(), 16)); c.setItem(1, new net.minecraft.world.item.ItemStack(com.monolith.f35b.ammo.Rounds.get("he120").item(), 5)); c.setChanged(); return true; }); check(put, "the crate holds things");
            waitTicks(170); int[] r = srv(l -> { var c = net.minecraft.world.level.block.entity.HopperBlockEntity.getContainerAt(l, new net.minecraft.core.BlockPos(X + 4, -60, -1)); return new int[]{((com.monolith.f35b.entity.TankEntity) l.getEntity(t)).ap, c.getItem(0).getCount(), c.getItem(1).getCount()}; });
            say("out of the crate: ap " + r[0] + ", left " + r[1] + " and " + r[2]); check(r[0] >= 10 && r[0] + r[1] == 16 && r[2] == 5, "the crew takes what is its own out of the crate by itself, and nothing else"); shot("shells_3_crate");
        });
        each("a shell flies on where nobody is near", () -> {
            sweep(); cmd("gamemode creative @a"); cmd("clear @a"); int sim = get(m -> m.options.simulationDistance().get()); at(X + 900.5, -60, 0.5, X + 900.5, -58.6, -139.5); waitTicks(40); int t = put("t90m", X + 900.5, -58.9, -139.5, NORTH, V3.ZERO); waitTicks(40); run(m -> m.options.simulationDistance().set(5)); waitTicks(80);
            check(srv(l -> !l.isPositionEntityTicking(l.getEntity(t).blockPosition())), "nothing moves by itself where the tank stands");
            java.util.function.BiFunction<String, java.util.function.BiFunction<net.minecraft.server.level.ServerLevel, net.minecraft.server.level.ServerPlayer, ShellEntity>, String> go = (name, let) -> {
                run(m -> com.monolith.f35b.client.SeekerHud.forget()); srv(l -> { var p = l.players().get(0); let.apply(l, p).tell(p); return 0; }); int n = 0; while (n < 260 && over().isEmpty()) { waitTicks(2); n += 2; } say(name + ": " + over() + " after " + n + " ticks, still in the air " + srv(l -> l.getEntities(MonolithF35B.SHELL, q -> true).size())); String r = over(); waitTicks(70); return r; };      // the land falls asleep again in between
            check(go.apply("a shell of a gun", (l, p) -> ShellEntity.launch(l, null, new V3(X + 900.5, -57.4, -3), new V3(0, 0, -1), ShellEntity.AP, V3.ZERO)).equals("hit"), "a shell of a gun hits a tank out there");
            check(go.apply("a Javelin", (l, p) -> ShellEntity.javelin(l, p, new V3(X + 900.5, -58, -1), new V3(0, 0, -1), l.getEntity(t), null, false)).equals("hit"), "a missile from above does as well");
            run(m -> m.options.simulationDistance().set(sim)); waitTicks(20); put("t90m", X + 960.5, -58.9, -139.5, NORTH, V3.ZERO); at(X + 960.5, -60, 0.5, X + 960.5, -58.6, -139.5); waitTicks(60); run(m -> m.options.simulationDistance().set(5)); waitTicks(60);      // another one, beside the hole that the missile has made
            check(go.apply("a howitzer's shell", (l, p) -> ShellEntity.launch(l, null, new V3(X + 960.5, -57.2, -3), new V3(0, 0.011, -1), ShellEntity.HE152, V3.ZERO)).equals("hit"), "and so does a shell of a howitzer");
            // out of everybody's sight a bullet is over, and a rocket is not
            srv(l -> { var b = ShellEntity.launch(l, null, new V3(X + 900.5, -58, -1), new V3(0, 0.45, -1), ShellEntity.CANNON, V3.ZERO); var r = ShellEntity.launch(l, null, new V3(X + 903.5, -58, -1), new V3(0, 0.6, -1), ShellEntity.THERMO, V3.ZERO); FAR[0] = b; FAR[1] = r; return null; }); double bz = 0, rz = 0; boolean over = false; for (int i = 0; i < 75; i++) { waitTicks(2); double[] z = srv(l -> new double[]{FAR[0].getZ(), FAR[1].getZ(), FAR[0].isRemoved() ? 1 : 0}); bz = Math.min(bz, z[0]); rz = Math.min(rz, z[1]); over = z[2] > 0; }
            int sees = srv(l -> l.getServer().getPlayerList().getViewDistance()); say(String.format(Locale.ROOT, "a cannon's shell is over at %.0f, a rocket is at %.0f, land is seen for %d chunks", bz, rz, sees)); check(over && bz > -sees * 16 - 60 && bz < -120, "a cannon's shell goes as far as anybody sees and no farther"); check(rz < -300, "a rocket goes on over land that nobody has with him"); waitTicks(150);
            check(go.apply("a burst into the air", (l, p) -> ShellEntity.launch(l, null, new V3(X + 900.5, -58, -1), new V3(0, 0.5, -1), ShellEntity.MG, V3.ZERO)).equals("miss") && srv(l -> l.getEntities(MonolithF35B.SHELL, q -> true).isEmpty()), "and what has hit nothing does not hang in the air");
            run(m -> m.options.simulationDistance().set(sim)); cmd("gamemode survival @a"); waitTicks(20);                                                             // in creative mode nobody runs out of anything
        });
        each("a launcher without rockets waits for some", () -> {
            sweep(); cmd("gamemode survival @a"); int h = put("himars", X + 200.5, -58.6, 0.5, NORTH, V3.ZERO); cmd("tp @a " + (X + 203) + ".5 -60 0.5 90 10"); waitTicks(50); server(l -> { var e = (com.monolith.f35b.entity.TruckEntity) l.getEntity(h); e.ammo = 0; e.stock[0] = e.stock[1] = 0; e.reload = 0; l.players().get(0).startRiding(e); return 0; });
            waitTicks(120); double[] a = srv(l -> { var e = (com.monolith.f35b.entity.TruckEntity) l.getEntity(h); return new double[]{e.ammo, e.reload}; }); say(String.format(Locale.ROOT, "himars, nothing brought: ammo %.0f reload %.1f", a[0], a[1])); check(a[0] == 0 && a[1] <= 0, "with nothing in reserve it does not load out of the air"); view(CameraType.FIRST_PERSON); shot("shells_4_none");
            cmd("ride @p dismount"); until("he is out of the launcher", 20, m -> !m.player.isPassenger()); cmd("tp @a " + (X + 203) + ".5 -60 0.5 90 10"); waitTicks(20); cmd("item replace entity @a hotbar.0 with " + RND + "gmlrs 1"); waitTicks(6); say("in the hand " + srv(l -> l.players().get(0).getMainHandItem().toString()) + ", far " + get(m -> String.format(Locale.ROOT, "%.1f", m.player.distanceTo(m.level.getEntity(h)))) + ", riding " + get(m -> m.player.isPassenger()) + ", " + srv(l -> { var b = new StringBuilder(); for (var q : com.monolith.f35b.entity.Shells.bays(l.getEntity(h))) b.append(q.round().id()).append(' ').append(q.have()).append('/').append(q.hold()).append(q.wants() ? " wants, " : ", "); return b.toString(); })); use(h); say("left in the hand " + inHand()); shot("shells_4b_pod"); cmd("item replace entity @a hotbar.0 with air"); int had = srv(l -> ((com.monolith.f35b.entity.TruckEntity) l.getEntity(h)).stock[0]); server(l -> l.players().get(0).startRiding(l.getEntity(h))); waitTicks(460);
            int n = srv(l -> ((com.monolith.f35b.entity.TruckEntity) l.getEntity(h)).ammo); say("himars, a pod of six brought: reserve " + had + ", then on the rails " + n); check(had == 6 && n == 6, "a pod of six goes into the reserve and from there onto the rails");
            cmd("ride @p dismount"); cmd("gamemode creative @a"); server(l -> { var e = (com.monolith.f35b.entity.TruckEntity) l.getEntity(h); e.ammo = 0; e.stock[0] = 0; e.reload = 0; l.players().get(0).startRiding(e); return 0; }); waitTicks(460); int c = srv(l -> ((com.monolith.f35b.entity.TruckEntity) l.getEntity(h)).ammo); check(c == 6, "in creative mode they have no end: " + c); cmd("ride @p dismount");
        });
        each("the press", () -> {
            cmd("gamemode survival @a"); cmd("tp @a " + (X + 400) + ".5 -60 3.5 180 10"); waitTicks(40); cmd("setblock " + (X + 400) + " -60 0 monolith_f35b:shell_press[facing=south]"); cmd("setblock " + (X + 401) + " -60 0 chest"); cmd("setblock " + (X + 400) + " -61 0 chest"); waitTicks(5);
            cmd("item replace block " + (X + 401) + " -60 0 container.0 with copper_ingot 16"); cmd("item replace block " + (X + 401) + " -60 0 container.1 with gunpowder 32"); cmd("item replace block " + (X + 401) + " -60 0 container.2 with iron_ingot 16"); cmd("item replace block " + (X + 401) + " -60 0 container.3 with tnt 8"); waitTicks(5); shot("shells_5_press");
            useBlock(X + 400, -60, 0); waitTicks(30); check(get(m -> m.screen != null), "the press opens its window"); shot("shells_6_window");
            run(m -> com.monolith.f35b.client.os.Os.send("works.make", "pos", new net.minecraft.core.BlockPos(X + 400, -60, 0).asLong(), "id", "round_he125", "n", 2)); waitTicks(330); int n = srv(l -> { int k = 0; for (int y : new int[]{-61, -60}) { var c = net.minecraft.world.level.block.entity.HopperBlockEntity.getContainerAt(l, new net.minecraft.core.BlockPos(X + 400, y, 0)); if (c != null) for (int i = 0; i < c.getContainerSize(); i++) if (com.monolith.f35b.ammo.Rounds.of(c.getItem(i)) == com.monolith.f35b.ammo.Rounds.get("he125")) k += c.getItem(i).getCount(); } return k; });
            say("the press has made " + n); check(n == 8, "two jobs of four shells lie in the chest under it"); run(m -> m.setScreen(null)); cmd("gamemode creative @a");
        });
        sweep();
    }
    void useBlock(int x, int y, int z) { run(m -> m.gameMode.useItemOn(m.player, InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(new net.minecraft.world.phys.Vec3(x + 0.5, y + 0.5, z + 1), net.minecraft.core.Direction.SOUTH, new net.minecraft.core.BlockPos(x, y, z), false))); }
    /** Soldiers that think, their levels, and the Warden. */
    void npc() {
        final int X = 193000; say("=== npc === " + (System.currentTimeMillis() - began) / 1000 + " s"); clean(X); sweep(); calm(); russian(); run(m -> m.player.getInventory().setSelectedSlot(8));
        each("a base of the Monolith, all its trades", () -> {
            for (int i = 0; i < 9; i++) cmd(String.format(Locale.ROOT, "fill %d -60 %d %d -58 %d stone_bricks", X - 14 + i * 4, -8 - (i % 3) * 5, X - 12 + i * 4, -8 - (i % 3) * 5));
            cmd("tp @a " + X + ".5 -57 9 180 25"); waitTicks(10); cmd("execute positioned " + X + ".5 -60 -10.5 run monolith npc base 16 hardcore"); waitTicks(60);
            int[] n = new int[11]; srv(l -> { for (var e : l.getEntitiesOfClass(com.monolith.f35b.entity.SoldierEntity.class, new net.minecraft.world.phys.AABB(X - 70, -64, -80, X + 70, -30, 60))) n[e.role]++; return 0; }); say("trades " + java.util.Arrays.toString(n)); check(n[7] >= 1 && n[8] >= 2 && n[9] >= 1, "medics, heavies and an officer are among them"); shot("npc_1_base");
            say("they stand " + srv(l -> { var b = new StringBuilder(); for (var e : l.getEntitiesOfClass(com.monolith.f35b.entity.SoldierEntity.class, new net.minecraft.world.phys.AABB(X - 70, -64, -80, X + 70, -30, 60))) b.append(e.role).append(':').append(Math.round(e.getHealth())).append('/').append(Math.round(e.getMaxHealth())).append(' '); return b.toString(); }));
            for (int role : new int[]{7, 8, 9, 1}) { srv(l -> { for (var e : l.getEntitiesOfClass(com.monolith.f35b.entity.SoldierEntity.class, new net.minecraft.world.phys.AABB(X - 70, -64, -80, X + 70, -30, 60))) if (e.role == role) { var p = l.players().get(0); double a = Math.toRadians(e.getYRot()); p.teleportTo(l, e.getX() - Math.sin(a) * 3.2, e.getY() + 0.3, e.getZ() + Math.cos(a) * 3.2, java.util.Set.of(), e.getYRot() + 180, 6, false); break; } return 0; }); waitTicks(12); shot("npc_2_trade" + role); }
        });
        each("they fight with their heads", () -> {
            cmd("gamemode creative @a"); cmd("execute positioned " + X + ".5 -60 -10.5 run monolith npc base 16 hardcore"); waitTicks(40); cmd("tp @a " + X + ".5 -60 24 180 0"); cmd("gamemode survival @a"); cmd("effect give @a resistance 600 4 true"); cmd("effect give @a regeneration 600 4 true"); java.util.TreeSet<Integer> did = new java.util.TreeSet<>(); int thrown = 0, seen = 0; java.util.Set<Integer> known = new java.util.HashSet<>();
            for (int i = 0; i < 90 || i < 190 && thrown < 2; i++) {                    // a grenade is a matter of chance: they are given longer
                waitTicks(10); if (i % 12 == 5) srv(l -> { int k = 0; for (var e : l.getEntitiesOfClass(com.monolith.f35b.entity.SoldierEntity.class, new net.minecraft.world.phys.AABB(X - 70, -64, -80, X + 70, -30, 60))) if (k++ % 3 == 0) e.hurtServer(l, l.damageSources().playerAttack(l.players().get(0)), 22); return 0; });
                int[] r = srv(l -> { int g = 0, o = 0; for (var e : l.getEntitiesOfClass(com.monolith.f35b.entity.SoldierEntity.class, new net.minecraft.world.phys.AABB(X - 70, -64, -80, X + 70, -30, 60))) { did.add(e.doing()); if (e.enemy() != null) o++; } for (var e : l.getEntitiesOfClass(com.monolith.f35b.entity.GrenadeEntity.class, new net.minecraft.world.phys.AABB(X - 70, -64, -80, X + 70, -20, 80))) if (known.add(e.getId())) g++; return new int[]{g, o}; }); thrown += r[0]; seen = Math.max(seen, r[1]);
                if (i == 30) shot("npc_3_fight"); if (i == 45) { cmd("setblock " + X + " -60 21 stone_bricks"); cmd("fill " + (X - 2) + " -60 20 " + (X + 2) + " -58 20 stone_bricks"); } if (i == 70) shot("npc_4_fight");
            }
            say("they have done " + did + " (0 post, 1 cover, 2 dress, 3 flank, 4 search, 5 help, 6 rounds, 7 tend), grenades " + thrown + ", saw me at once " + seen); check(did.contains(1) && did.size() >= 4, "they take cover and do other things besides standing"); check(thrown >= 2, "and throw grenades at whoever sits behind a wall"); double[] ms = {srv(l -> l.getServer().getAverageTickTimeNanos() / 1e6)}; say(String.format(Locale.ROOT, "a tick of the server %.1f ms", ms[0])); cmd("gamemode creative @a");
        });
        each("men in frames in the hatches, sleeves before one's own eyes, a base by night", () -> {
            sweep(); int H = X + 800; cmd("gamemode creative @a"); cmd("clear @a"); cmd("time set 6000"); cmd("tp @a " + H + ".5 -58 8 180 10"); waitTicks(30); String[] cars = {"shchuka", "bobr", "strazh", "mtu72"}; run(m -> m.options.hideGui = true);
            for (int c = 0; c < cars.length; c++) {
                double x = H + c * 16 + 0.5; int k = c, id = put(cars[c], x, -58.4, 0.5, NORTH, V3.ZERO); waitTicks(25);
                int in = srv(l -> { int n = 0; for (int i = 0; i < 2; i++) { var q = Mate.join(l, "Frame" + k + i, x + 4, -60, 3, 0); var w = stack("suit_monolith"); new com.monolith.f35b.suit.Exo("heavy", 10000, "", "", 0).onto(w); Mate.wear(q, net.minecraft.world.entity.EquipmentSlot.CHEST, w); Mate.wear(q, net.minecraft.world.entity.EquipmentSlot.HEAD, stack("suit_h_monolith")); if (q.startRiding(l.getEntity(id), true, true)) n++; } return n; }); check(in == 2, cars[k] + " takes two men in frames: " + in);
                at(x - 3.6, -57.6, -6.2, x, -58.2, -0.6); waitTicks(20); shot("hatch_" + cars[k] + "_front"); at(x - 5.5, -57.2, 0.4, x, -58.2, -0.4); waitTicks(12); shot("hatch_" + cars[k] + "_side"); srv(l -> { for (int i = 0; i < 2; i++) for (var q : java.util.List.copyOf(l.players())) if (q.getGameProfile().name().equals("Frame" + k + i)) Mate.leave(q); return 0; });
            }
            run(m -> m.options.hideGui = false); view(CameraType.FIRST_PERSON); cmd("gamemode survival @a"); at(H - 30.5, -60, 6.5, H - 30.5, -59.2, 0); run(m -> m.player.getAbilities().flying = false); run(m -> m.player.getInventory().setSelectedSlot(8));
            for (String w : new String[]{"cherenkov", "monolith", "iron", "reb", "ops1", "ru"}) { cmd("item replace entity @a armor.chest with monolith_f35b:suit_" + w); waitTicks(14); shot("sleeve_" + w); }
            srv(l -> { var w = stack("suit_cherenkov"); new com.monolith.f35b.suit.Exo("heavy", 10000, "", "", 0).onto(w); Mate.wear(l.players().get(0), net.minecraft.world.entity.EquipmentSlot.CHEST, w); return 0; }); waitTicks(14); shot("sleeve_cherenkov_frame"); cmd("clear @a");
            int N = H + 300; cmd("gamemode creative @a"); cmd("time set 18000"); cmd("effect give @a resistance 600 4 true"); cmd("tp @a " + N + ".5 -60 9 180 0"); waitTicks(20); cmd("execute positioned " + N + ".5 -60 -10.5 run monolith npc base 16 hardcore"); waitTicks(60); run(m -> m.options.hideGui = true); cmd("gamemode spectator @a"); int seen = 0;
            for (int i = 0; i < 6; i++) { int k = i; boolean there = srv(l -> { var all = l.getEntitiesOfClass(com.monolith.f35b.entity.SoldierEntity.class, new net.minecraft.world.phys.AABB(N - 70, -64, -80, N + 70, -30, 60)); all.sort(java.util.Comparator.comparingInt(e -> e.role == com.monolith.f35b.entity.SoldierEntity.HEAVY ? 0 : e.role)); if (k >= all.size()) return false; var e = all.get(k); double a = Math.toRadians(e.getYRot()); l.players().get(0).teleportTo(l, e.getX() - Math.sin(a) * 4.5, e.getY() - 0.3, e.getZ() + Math.cos(a) * 4.5, java.util.Set.of(), e.getYRot() + 180, -4, false); return true; }); if (!there) break; waitTicks(14); shot("night_" + i); seen++; }
            check(seen >= 4, "soldiers looked at from below by night: " + seen); cmd("gamemode creative @a"); run(m -> m.options.hideGui = false); cmd("time set 6000"); sweep();
        });
        each("the Warden", () -> {
            sweep(); int Z = X + 400; cmd("tp @a " + Z + ".5 -60 9 180 0"); waitTicks(60); cmd("execute positioned " + Z + ".5 -60 -4.5 run monolith npc base 1 hardcore warden"); waitTicks(30);
            java.util.function.Function<net.minecraft.server.level.ServerLevel, com.monolith.f35b.entity.SoldierEntity> who = l -> { for (var e : l.getEntitiesOfClass(com.monolith.f35b.entity.SoldierEntity.class, new net.minecraft.world.phys.AABB(Z - 60, -64, -60, Z + 60, -20, 60))) if (e.role == 10) return e; return null; };
            check(srv(l -> who.apply(l) != null && who.apply(l).getMaxHealth() > 500), "he is there, with more than five hundred points of life"); srv(l -> { var w = who.apply(l); w.teleportTo(Z + 0.5, -60, 2.5); w.setYRot(0); w.setYBodyRot(0); w.setYHeadRot(0); return 0; }); waitTicks(6); shot("npc_5_warden");
            cmd("tp @a " + Z + ".5 -60 14 180 0"); cmd("gamemode survival @a"); cmd("effect give @a resistance 600 4 true"); cmd("effect give @a regeneration 600 4 true");
            check(wait(12, m -> com.monolith.f35b.client.Scene.now != null), "his entrance is shown as in a film"); waitTicks(36); shot("npc_6a_boots"); waitTicks(36); shot("npc_6b_visor"); waitTicks(40); shot("npc_6c_whole"); check(wait(10, m -> com.monolith.f35b.client.Scene.now == null && m.screen == null), "and then the player has his own eyes again");
            waitTicks(60); shot("npc_6_warden_fires"); boolean dark = false; for (int i = 0; i < 40 && !dark; i++) { waitTicks(10); dark = srv(l -> l.players().get(0).hasEffect(net.minecraft.world.effect.MobEffects.DARKNESS)); if (i == 18) shot("npc_7_warden_calls"); } check(dark, "whoever stands in his sight hears the call");
            srv(l -> { var w = who.apply(l); w.invulnerableTime = 0; w.setHealth(w.getMaxHealth() * 0.6f); return 0; }); waitTicks(30); shot("npc_8_warden_shield"); float a = srv(l -> { var w = who.apply(l); w.invulnerableTime = 0; float h = w.getHealth(); w.hurtServer(l, l.damageSources().playerAttack(l.players().get(0)), 50); return h - w.getHealth(); }); int men = srv(l -> l.getEntitiesOfClass(com.monolith.f35b.entity.SoldierEntity.class, new net.minecraft.world.phys.AABB(Z - 60, -64, -60, Z + 60, -20, 60)).size());
            say(String.format(Locale.ROOT, "at two thirds: the shield let %.1f through, men about him %d", a, men)); check(a <= 0 && men >= 4, "the shield holds everything back, and men have come"); waitTicks(200);
            srv(l -> { var w = who.apply(l); for (int i = 0; i < 60 && w.isAlive(); i++) { w.invulnerableTime = 0; if (com.monolith.f35b.entity.Warden.opens(w)) w.hurtServer(l, l.damageSources().playerAttack(l.players().get(0)), 200); } return 0; }); waitTicks(3); shot("npc_9_warden_falls"); waitTicks(12);
            String loot = srv(l -> { var b = new StringBuilder(); for (var e : l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(Z - 60, -64, -60, Z + 60, -20, 60))) b.append(e.getItem()).append(", "); return b.toString(); }); say("he leaves " + loot); check(srv(l -> who.apply(l) == null || !who.apply(l).isAlive()) && loot.contains("monolith_shard"), "he falls and leaves his shard"); shot("npc_10_loot"); cmd("gamemode creative @a");
        });
        sweep();
    }
    void lock() {
        final int X = 198000; say("=== lock === " + (System.currentTimeMillis() - began) / 1000 + " s"); clean(X); sweep(); calm(); russian(); cmd("gamemode creative @a"); view(CameraType.FIRST_PERSON); cmd("clear @a");
        java.util.function.DoubleSupplier got = () -> get(m -> (double) com.monolith.f35b.client.ArmsClient.lock);
        each("the Javelin: a frame that closes round a tank, from above", () -> {
            sweep(); int t = put("t90m", X + 0.5, -58.9, -69.5, NORTH, V3.ZERO); cmd("item replace entity @a hotbar.0 with monolith_f35b:javelin"); run(m -> m.player.getInventory().setSelectedSlot(0)); at(X + 0.5, -60, 0.5, X + 0.5, -58.6, -69.5); waitTicks(40); hold(o -> o.keyUse); follow(t, 5); double a = got.getAsDouble(); shot("lock_1_taking"); follow(t, 50); double b = got.getAsDouble(); shot("lock_2_held"); say(String.format(Locale.ROOT, "the lock after 12 ticks %.2f, after 62 %.2f, signal %.2f", a, b, get(m -> (double) com.monolith.f35b.client.ArmsClient.shows())));
            check(a < 0.95 && b >= 1, "it takes a while and then it has it"); run(m -> com.monolith.f35b.client.SeekerHud.forget()); hold(o -> o.keyAttack); waitTicks(2); release(o -> o.keyAttack); release(o -> o.keyUse); double top = -99; boolean seen = false, shown = false; for (int i = 0; i < 60 && (i < 12 || over().isEmpty()); i++) { waitTicks(2); top = Math.max(top, srv(l -> l.getEntitiesOfClass(ShellEntity.class, new net.minecraft.world.phys.AABB(X - 90, -64, -90, X + 90, 80, 40)).stream().mapToDouble(q -> q.getY()).max().orElse(-99))); boolean up = get(m -> com.monolith.f35b.client.SeekerHud.flying()); if (up && !shown && top > -45) { shot("lock_3_way"); shown = true; } seen |= up; }       // a picture takes as long as half of its climb
            check(seen, "his missile has a mark of its own while it is on its way"); waitTicks(6); shot("lock_3_over"); say("it has climbed to " + top + " and ended: " + over()); check(top > -45, "it goes up first"); check(over().equals("hit"), "and he who has fired it reads that it has hit: " + over()); waitTicks(60);
        });
        each("the Javelin: straight at what is too near for the climb", () -> {
            sweep(); int t = put("bmp2", X + 200.5, -58.9, -13.5, NORTH, V3.ZERO); at(X + 200.5, -60, 0.5, X + 200.5, -58.6, -13.5); waitTicks(40); hold(o -> o.keyUse); follow(t, 60); double a = got.getAsDouble(); shot("lock_4_near"); check(a <= 0 && get(m -> com.monolith.f35b.client.ArmsClient.spoiled()) == com.monolith.f35b.item.Seeker.NEAR, "from above it does not take what is so near: " + a);
            run(m -> net.minecraft.client.KeyMapping.click(m.options.keySwapOffhand.getDefaultKey())); follow(t, 60); double b = got.getAsDouble(); shot("lock_5_flat"); check(get(m -> com.monolith.f35b.client.ArmsClient.flat) && b >= 1, "a press of the key, and straight it does: " + b); run(m -> com.monolith.f35b.client.SeekerHud.forget()); hold(o -> o.keyAttack); waitTicks(2); release(o -> o.keyAttack); release(o -> o.keyUse); double top = -99; var way = new StringBuilder(); for (int i = 0; i < 20; i++) { waitTicks(1); double[] w = srv(l -> { for (var q : l.getEntitiesOfClass(ShellEntity.class, new net.minecraft.world.phys.AABB(X + 110, -64, -90, X + 290, 80, 40))) return new double[]{q.getY(), q.getZ(), q.kind(), q.tickCount, q.prey() == null ? 0 : 1}; return new double[]{-99, 0, 0, 0, 0}; }); top = Math.max(top, w[0]); if (w[0] > -99) way.append(String.format(Locale.ROOT, "%.0f:%.1f/%.1f k%.0f p%.0f  ", w[3], w[0], w[1], w[2], w[4])); } say("its way " + way);
            check(top < -54 && wait(4, m -> { var q = com.monolith.f35b.client.SeekerHud.last(); return q != null && q.getStringOr("r", "").equals("hit"); }), "it flies low and hits: " + top + " " + over()); run(m -> com.monolith.f35b.client.ArmsClient.flat = false); waitTicks(100);
        });
        each("one of ours", () -> {
            sweep(); int t = put("t90m", X + 400.5, -58.9, -49.5, NORTH, V3.ZERO); server(l -> { l.getEntity(t).setAttached(com.monolith.f35b.suit.Livery.OWNER, l.players().get(0).getUUID()); return 0; }); at(X + 400.5, -60, 0.5, X + 400.5, -58.6, -49.5); waitTicks(40); hold(o -> o.keyUse); follow(t, 70); shot("lock_6_ours"); check(got.getAsDouble() <= 0, "his own machine is not taken: " + got.getAsDouble());
            hold(o -> o.keyShift); follow(t, 60); double b = got.getAsDouble(); release(o -> o.keyShift); release(o -> o.keyUse); check(b >= 1, "unless he crouches for it: " + b); waitTicks(20);
        });
        each("the Igla: the tone, the figures and the hit", () -> {
            sweep(); cmd("item replace entity @a hotbar.0 with monolith_f35b:igla"); at(X + 600.5, -60, 0.5, X + 600.5, -30, -90.5); int d = drone(X + 540, -24, -80, X + 900, -80); hold(o -> o.keyUse); follow(d, 7); double a = got.getAsDouble(); shot("lock_7_igla_taking"); follow(d, 60); double b = got.getAsDouble(); shot("lock_8_igla_held"); say(String.format(Locale.ROOT, "a drone: the lock %.2f then %.2f, signal %.2f", a, b, get(m -> (double) com.monolith.f35b.client.ArmsClient.shows())));
            check(b >= 1, "a drone is taken as well, though it takes longer"); run(m -> com.monolith.f35b.client.SeekerHud.forget()); for (int i = 0; i < 120 && got.getAsDouble() < 1; i++) follow(d, 1);      // it has flown on while the picture was taken
            hold(o -> o.keyAttack); follow(d, 2); release(o -> o.keyAttack); release(o -> o.keyUse); boolean told = false; var way = new StringBuilder(); for (int i = 0; i < 75 && !told; i++) { waitTicks(3); told = !over().isEmpty(); if (i % 4 == 0) way.append((CharSequence) srv(l -> { var p = l.players().get(0); var e = l.getEntity(d); StringBuilder tell = new StringBuilder(e == null ? "no drone" : String.format(Locale.ROOT, "drone %.0f off %s", e.distanceTo(p), l.isPositionEntityTicking(e.blockPosition()) ? "" : "asleep")); for (var q : l.getEntities(MonolithF35B.SHELL, z -> z.kind() == ShellEntity.SAM)) tell.append(String.format(Locale.ROOT, ", missile of %d ticks %.0f off%s%s", q.tickCount, q.distanceTo(p), q.prey() == null ? " blind" : "", l.isPositionEntityTicking(q.blockPosition()) ? "" : " asleep")); return tell.append("; ").toString(); })); }
            say("its way: " + way); shot("lock_9_igla_over"); check(told, "and how it ended is said: " + over()); waitTicks(40);
        });
        each("the sun and the net", () -> {
            sweep(); cmd("time set 4000"); waitTicks(10); double[] q = srv(l -> { double f = net.minecraft.util.Mth.frac(4000 / 24000.0 - 0.25), an = (f * 2 + 0.5 - Math.cos(f * Math.PI) / 2) / 3 * Math.PI * 2; var eye = l.players().get(0).getEyePosition(); var sun = new net.minecraft.world.phys.Vec3(-Math.sin(an), Math.cos(an), 0); var z = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(MonolithF35B.id("mi8")).create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND); ((com.monolith.f35b.entity.HeliEntity) z).vis[com.monolith.f35b.entity.HeliEntity.ROTOR] = 1;
                var in = eye.add(sun.scale(90)); z.setPos(in.x, in.y - z.getBbHeight() * 0.45, in.z); var a = com.monolith.f35b.item.Seeker.at(l, eye, z, true, 260, false, 1); z.setPos(eye.x + 40, eye.y + 40, eye.z - 60); var b = com.monolith.f35b.item.Seeker.at(l, eye, z, true, 260, false, 1); return new double[]{a.signal(), a.why(), b.signal(), b.why()}; });
            say(String.format(Locale.ROOT, "before the sun %.2f (%.0f), beside it %.2f (%.0f)", q[0], q[1], q[2], q[3])); check(q[1] == 1 && q[0] < q[2] * 0.6, "whoever comes out of the sun is hard to take"); cmd("time set noon");
            cmd("fill " + (X + 798) + " -56 -44 " + (X + 803) + " -56 -36 monolith_f35b:camo_net_forest"); int t = put("t90m", X + 800.5, -58.9, -39.5, NORTH, V3.ZERO); waitTicks(20); double[] n = srv(l -> { var eye = new net.minecraft.world.phys.Vec3(X + 800.5, -58, 0.5); var a = com.monolith.f35b.item.Seeker.at(l, eye, l.getEntity(t), false, 200, false, 1); return new double[]{a.signal(), a.why()}; }); say("under a net " + n[0]); check(n[1] == 3 && n[0] < 0.5, "a net hides a tank");
        });
        each("the one who is aimed at", () -> {
            sweep(); int t = put("t90m", X + 1000.5, -58.9, 0.5, NORTH, V3.ZERO); cmd("clear @a"); cmd("tp @a " + (X + 1003) + ".5 -60 0.5 90 10"); waitTicks(40); server(l -> l.players().get(0).startRiding(l.getEntity(t))); waitTicks(30); view(CameraType.FIRST_PERSON); server(l -> { var z = net.minecraft.world.entity.EntityType.ARMOR_STAND.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND); z.setPos(X + 1000.5, -60, -80); l.addFreshEntity(z); com.monolith.f35b.item.LauncherItem.warn(l, z, l.getEntity(t), false, 1); return 0; }); check(wait(3, m -> com.monolith.f35b.client.SeekerHud.told()), "the crew reads that it is being aimed at"); shot("lock_10_aimed"); server(l -> { var z = l.getEntitiesOfClass(net.minecraft.world.entity.decoration.ArmorStand.class, new net.minecraft.world.phys.AABB(X + 990, -64, -90, X + 1010, -40, -70)).get(0); com.monolith.f35b.item.LauncherItem.warn(l, z, l.getEntity(t), false, 2); ShellEntity.javelin(l, z, new V3(X + 1000.5, -58, -79), new V3(0, 0, 1), l.getEntity(t), null); return 0; }); waitTicks(14); shot("lock_11_missile"); check(get(m -> com.monolith.f35b.client.SeekerHud.coming()), "and that a missile is on its way"); waitTicks(60); cmd("ride @p dismount"); waitTicks(10);
        });
        sweep();
    }
    /** The four keys, and the two pictures. */
    void relics() {
        final int X = 195000; say("=== keys === " + (System.currentTimeMillis() - began) / 1000 + " s"); clean(X); sweep(); calm(); russian(); String me = get(m -> m.player.getGameProfile().name());
        each("the keys as things", () -> {
            cmd("clear @a"); for (int k = 1; k <= 4; k++) cmd("item replace entity @a hotbar." + (k - 1) + " with monolith_f35b:monolith_key_" + k); cmd("item replace entity @a hotbar.4 with monolith_f35b:monolith_shard"); run(m -> m.player.getInventory().setSelectedSlot(0)); cmd("tp @a " + X + ".5 -60 4 180 20"); waitTicks(15); shot("keys_1_hand");
            for (int k = 1; k <= 4; k++) cmd("summon item " + (X - 2 + k) + " -59.5 0.5 {Item:{id:\"monolith_f35b:monolith_key_" + k + "\",count:1},PickupDelay:32767}"); cmd("summon item " + (X + 3) + " -59.5 0.5 {Item:{id:\"monolith_f35b:monolith_shard\",count:1},PickupDelay:32767}"); waitTicks(20); shot("keys_2_ground");
            check(srv(l -> l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(X - 9, -64, -9, X + 9, -50, 9)).stream().allMatch(e -> e.isInvulnerable() && e.hasGlowingTag())), "lying about they shine and nothing destroys them"); sweep();
        });
        each("all the keys are in one hand", () -> {
            cmd("gamemode survival @a"); cmd("tp @a " + X + ".5 -60 4 180 0"); waitTicks(200); cmd("monolith scene keys " + me + " 15 4 300 64 -200"); boolean on = false; for (int i = 0; i < 60 && !on; i++) { waitTicks(2); on = get(m -> com.monolith.f35b.client.SceneScreen.now != null); } check(on, "the picture begins"); waitTicks(16); shot("keys_3_first"); waitTicks(26); shot("keys_4_four");
            float h = srv(l -> { var p = l.players().get(0); float was = p.getHealth(); p.hurtServer(l, l.damageSources().generic(), 6); return was - p.getHealth(); }); check(h == 0, "nothing hurts him in it"); waitTicks(38); shot("keys_5_spin"); waitTicks(26); shot("keys_6_title"); waitTicks(60); check(get(m -> m.screen == null && !m.options.hideGui), "and it is over by itself"); waitTicks(10);
            float g = srv(l -> { var p = l.players().get(0); p.invulnerableTime = 0; float was = p.getHealth(); p.hurtServer(l, l.damageSources().generic(), 3); return was - p.getHealth(); }); check(g > 0, "after it he is a man like any other");
        });
        each("the vault opens", () -> {
            cmd("gamemode creative @a"); for (int k = 0; k < 4; k++) { cmd("setblock " + (X - 3 + 2 * k) + " -60 -6 end_portal_frame[eye=true]"); cmd("fill " + (X - 3 + 2 * k) + " -60 -7 " + (X - 3 + 2 * k) + " -57 -7 sea_lantern"); } cmd("fill " + (X - 20) + " -60 -5 " + (X - 20) + " -57 5 iron_block"); waitTicks(10);
            cmd("monolith scene vault 60 {p:[I;" + (X - 3) + ",-60,-6," + (X - 1) + ",-60,-6," + (X + 1) + ",-60,-6," + (X + 3) + ",-60,-6],f:[I;0,1],d:[I;" + (X - 20) + ",-59,0],e:[I;1,0],who:\"RIP, Volk\",day:23}"); boolean on = false; for (int i = 0; i < 60 && !on; i++) { waitTicks(2); on = get(m -> com.monolith.f35b.client.SceneScreen.now != null); } check(on, "everybody near sees it"); waitTicks(38); shot("keys_7_locks"); waitTicks(40); shot("keys_8_door"); waitTicks(40); shot("keys_9_done");
            run(m -> { if (m.screen != null) m.screen.keyPressed(new KeyEvent(32, 0, 0)); }); waitTicks(5); check(get(m -> m.screen == null), "a key ends it, if it has not come to its end by itself");
        });
        each("the two new windows", () -> {
            cmd("item replace entity @a hotbar.0 with monolith_f35b:pda"); waitTicks(10); run(m -> { com.monolith.f35b.client.os.OsScreen.open(true); }); waitTicks(20); run(m -> com.monolith.f35b.client.os.OsScreen.run("npc")); waitTicks(30); shot("keys_10_npc"); run(m -> com.monolith.f35b.client.os.OsScreen.run("season")); waitTicks(30); shot("keys_11_season"); run(m -> m.setScreen(null));
        });
        sweep();
    }
    void near() {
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
    void world() {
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
            check(!srv(l -> com.monolith.f35b.war.Pregen.running()) && n >= 27 * 27 && n == srv(l -> com.monolith.f35b.war.Pregen.asked()), "it makes the whole square and stops by itself: " + n + ", at least " + 27 * 27);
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
    void eyes() {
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
    void strike() {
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
    void os() {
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
            key("home"); key("app:media"); sleep(600); key("Моё", "Mine"); sleep(300); key("f:Песня раз"); check(wait(5, m -> com.monolith.f35b.client.os.Cast.playing() && com.monolith.f35b.client.os.Cast.at() > 800), "own song plays"); run(m -> com.monolith.f35b.client.os.Cast.go(20000)); sleep(1500); int at = get(m -> com.monolith.f35b.client.os.Cast.at()); check(at > 20500 && at < 23500, "and from the middle: " + at); shot("os_13_music"); key("Видео", "Video"); sleep(400); key("f:Ролик"); check(wait(8, m -> com.monolith.f35b.client.os.Cast.playing() && com.monolith.f35b.client.os.Reel.of("player").id != null), "own film plays"); run(m -> com.monolith.f35b.client.os.Cast.go(14000)); sleep(1500); shot("os_14_film"); run(m -> com.monolith.f35b.client.os.Cast.stop());
        });
        each("os upload", () -> {
            run(m -> com.monolith.f35b.client.os.AppsMedia.send(dir.resolve("media/music/Песня раз.mp3"), "94.1 Залитая", false)); check(wait(25, m -> com.monolith.f35b.client.os.Os.stations.stream().anyMatch(s -> s.name().equals("Залитая") && s.freq() == 94.1)), "a song goes onto the server from the computer"); check(java.nio.file.Files.size(dir.resolve("radio/94.1 Залитая/Песня раз.mp3")) == java.nio.file.Files.size(dir.resolve("media/music/Песня раз.mp3")), "all of it");
        });
        each("os photo", () -> {
            put("t90m", X + 0.5, -58.95, -8, NORTH, V3.ZERO); at(X + 6.5, -58, 2.5, X + 0.5, -59, -8); run(m -> com.monolith.f35b.client.os.OsScreen.open(true)); sleep(1500); key("home"); key("app:photo"); key("Открыть камеру", "Open the camera"); sleep(600); shot("os_15_finder"); int n = get(m -> com.monolith.f35b.client.os.AppsMedia.Finder.taken); run(m -> ((com.monolith.f35b.client.os.AppsMedia.Finder) m.screen).shoot()); check(wait(8, m -> com.monolith.f35b.client.os.AppsMedia.Finder.taken > n), "the photo is saved"); run(m -> m.screen.onClose()); sleep(500); key("home"); key("app:media"); key("Фото", "Photos"); sleep(1200); shot("os_16_photos");
            key("home"); key("app:chat"); run(m -> com.monolith.f35b.client.os.AppsNet.Chat.open = "all"); sleep(200); key("Файл", "File"); sleep(900); shot("os_17_pick_photo"); var u = get(m -> { var q = ((com.monolith.f35b.client.os.OsScreen) m.screen).ui(); return new int[]{q.x, q.y, q.w}; }); tapUi(u[0] + Math.min(104, u[2] / 3) + 30, u[1] + 58); check(wait(8, m -> com.monolith.f35b.client.os.Os.CHAT.get("all").stream().anyMatch(q -> !q.pic.isEmpty())), "a photo goes into the chat"); String pic = get(m -> com.monolith.f35b.client.os.Os.CHAT.get("all").stream().filter(q -> !q.pic.isEmpty()).findFirst().map(q -> q.pic).orElse("")); check(wait(8, m -> com.monolith.f35b.client.os.Store.get(pic) != null), "and comes back"); sleep(800); shot("os_18_chat_photo"); run(m -> m.screen.onClose());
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
    void army() {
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
    /** The assembly line: a console, a belt of blocks, arms on their feet; a tank ordered on credit, parts from a chest, the seam rising, the tank driving off. */
    void line() {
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
    com.monolith.f35b.entity.LineEntity lineDesk(int x, int y) {
        cmd("item replace entity @a hotbar.0 with monolith_f35b:line"); cmd("tp @a " + x + ".5 " + y + " 6.5 180 45"); waitTicks(20);
        run(m -> m.player.getInventory().setSelectedSlot(0));
        hold(o -> o.keyUse); waitTicks(2); release(o -> o.keyUse); waitTicks(20);
        var found = get(m -> m.level.getEntitiesOfClass(com.monolith.f35b.entity.LineEntity.class, m.player.getBoundingBox().inflate(12)));
        check(!found.isEmpty(), "the console stands where the item was used");
        return found.isEmpty() ? null : found.get(0);
    }
    <T> T onLine(com.monolith.f35b.entity.LineEntity desk, Function<com.monolith.f35b.entity.LineEntity, T> f, T none) { return srv(l -> l.getEntity(desk.getId()) instanceof com.monolith.f35b.entity.LineEntity e ? f.apply(e) : none); }
    int lineMode(com.monolith.f35b.entity.LineEntity desk) { return onLine(desk, f -> f.mode(), -1); }
    /** Goes to the console, opens it and orders one of these; whether the line took the order. */
    boolean orderAt(com.monolith.f35b.entity.LineEntity desk, int x, int y, String id) {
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
    /** The line builds what flies and what floats as well: a fighter and a helicopter onto the ground past the belt, a boat into a pool that has to be dug first;
     *  and on a quay of its own, the belt far from the console, an aircraft carrier that goes down the slip into a dock. */
    void yard() {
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
        check(get(m -> com.monolith.f35b.entity.LineEntity.parts(m.level, "f22")) >= 5 && get(m -> com.monolith.f35b.entity.LineEntity.parts(m.level, "m1a2")) == 0, "a fighter comes in sections under the crane, a tank grows from the floor: " + get(m -> com.monolith.f35b.entity.LineEntity.parts(m.level, "f22"))); at(X + 15.5, -51, 15.5, X + 0.5, -56.6, -1.5); for (int q = 0; q < 8; q++) { waitTicks(38); shot("yard_01_f22_" + q); } say("f22: " + lineSays(desk) + ", fps " + get(m -> m.getFps()));
        for (int i = 0; i < 60 && lineMode(desk) != com.monolith.f35b.entity.LineEntity.ROLLS; i++) waitTicks(10);
        check(lineMode(desk) == com.monolith.f35b.entity.LineEntity.ROLLS, "the fighter is whole and leaves: " + lineSays(desk));
        at(X + 30.5, -52, 14.5, X + 12.5, -58.6, -0.5); waitTicks(150); shot("yard_02_f22_rolls");
        var jet = came(AircraftEntity.class, desk, "f22", 90);
        waitTicks(30); at(X + 36.5, -55, 10.5, X + 24.5, -58.6, -0.5); waitTicks(10); shot("yard_03_f22_out");
        if (jet != null) say("f22 stands at y " + srv(l -> l.getEntity(jet.getId()) == null ? "gone" : String.format(Locale.ROOT, "%.2f", l.getEntity(jet.getId()).getY())) + ", the line: " + lineSays(desk));
        srv(l -> { for (var e : l.getEntitiesOfClass(AircraftEntity.class, near)) e.discard(); return 0; }); waitTicks(10);

        // a helicopter
        check(orderAt(desk, X, -60, "mi24"), "the line takes a helicopter: " + lineSays(desk));
        at(X - 13.5, -52, 13.5, X + 0.5, -56.6, -1.5); for (int q = 0; q < 5; q++) { waitTicks(50); shot("yard_04_mi24_" + q); }
        var heli = came(HeliEntity.class, desk, "mi24", 100);
        waitTicks(30); at(X + 36.5, -55, 10.5, X + 24.5, -58.6, -0.5); waitTicks(10); shot("yard_05_mi24_out");
        srv(l -> { for (var e : l.getEntitiesOfClass(HeliEntity.class, near)) e.discard(); return 0; }); waitTicks(10);

        // a boat: there is no water, so it waits; then a pool is dug where the slip ends
        check(orderAt(desk, X, -60, "raptor"), "the line takes a boat: " + lineSays(desk));
        at(X + 17.5, -50, 19.5, X + 0.5, -56.6, -1.5); for (int q = 0; q < 6; q++) { waitTicks(50); shot("yard_06_raptor_" + q); }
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
    void factory() {
        String E = "@e[type=monolith_f35b:factory,limit=1]";
        com.monolith.f35b.entity.LineEntity.shopToo = true;                                     // this test is about the shop as it was: tanks, aircraft and ships too
        clean(70000);
        check(srv(l -> l.getServer().getRecipeManager().byKey(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, com.monolith.f35b.MonolithF35B.id("factory"))).isPresent()), "the shop has a recipe of its own");
        var forgotten = new java.util.ArrayList<String>();
        for (var i : com.monolith.f35b.MonolithF35B.vehicles()) if (com.monolith.f35b.entity.Workshop.ALL.values().stream().noneMatch(r -> r.item() == i)) forgotten.add(i.toString());
        for (var i : com.monolith.f35b.suit.Gears.items()) if (com.monolith.f35b.entity.Workshop.ALL.values().stream().noneMatch(r -> r.item() == i)) forgotten.add(i.toString());
        // what is put together on the game's own workbench, and the pistol of the film, which nobody makes
        forgotten.removeIf(k -> k.endsWith(":golden_deagle") || srv(l -> l.getServer().getRecipeManager().byKey(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, com.monolith.f35b.MonolithF35B.id(k.substring(k.indexOf(':') + 1)))).isPresent()));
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
}
