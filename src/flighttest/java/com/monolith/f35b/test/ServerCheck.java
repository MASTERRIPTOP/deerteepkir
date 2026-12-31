package com.monolith.f35b.test;

import com.monolith.f35b.war.Conf;
import com.monolith.f35b.war.Rig;
import com.monolith.f35b.war.War;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;

import java.nio.file.Files;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/** On a server without a window: does the mod start there at all, and do the books, the hours and the commands work. */
public class ServerCheck implements ModInitializer {
    private int tick, bad;
    @Override
    public void onInitialize() {
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER && ("real".equals(System.getenv("TEST_ONLY")) || "map".equals(System.getenv("TEST_ONLY")) || "newyear".equals(System.getenv("TEST_ONLY")))) { RealHost.init(); return; }
        if (FabricLoader.getInstance().getEnvironmentType() != EnvType.SERVER || !"server".equals(System.getenv("TEST_ONLY"))) return;
        System.out.println("JETTEST the mods are loaded on a dedicated server");
        ServerTickEvents.END_SERVER_TICK.register(s -> { if (++tick == 3) { try { run(s); } catch (Throwable e) { bad++; System.out.println("JETTEST WRONG: " + e); e.printStackTrace(); } System.out.println(bad == 0 ? "JETTEST ALL DONE" : "JETTEST DONE, FAILED " + bad); System.out.flush(); Runtime.getRuntime().halt(0); } });
    }
    private void check(boolean ok, String what) { System.out.println("JETTEST " + (ok ? "ok: " : "WRONG: ") + what); if (!ok) bad++; }
    private static long size(java.nio.file.Path d, String a, String b) throws java.io.IOException { try { return Files.size(d.resolve(a)); } catch (java.nio.file.InvalidPathException e) { return Files.size(d.resolve(b)); } }
    private static void cmd(MinecraftServer s, String c) { s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), c); }
    private static long at(int day, int h, int m) { return ZonedDateTime.of(2026, 12, day, h, m, 0, 0, ZoneId.of("Europe/Moscow")).toInstant().toEpochMilli(); }
    /** Time passes for the arena and its world; the rest of the server stands still, it is being tried out and does not wait. */
    private static void pass(MinecraftServer s, int ticks) {
        var w = s.getLevel(com.monolith.f35b.war.Arena.WORLD);
        for (int i = 0; i < ticks; i++) {
            com.monolith.f35b.war.Arena.testTick(1); if (w == null) continue;
            w.tick(() -> true);
            // What a server does between two ticks. The chunks its players stand in are loaded in the back room and handed over here; with nobody at the door they
            // would never arrive, and whatever is put into them would not be there for anybody.
            long until = System.nanoTime() + 150_000_000L;
            do { while (w.getChunkSource().pollTask()) { } try { Thread.sleep(1); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } }
            while (System.nanoTime() < until && w.players().stream().anyMatch(p -> !w.isPositionEntityTicking(p.blockPosition())));
        }
    }
    /** Two men, a fight and no window anywhere. One of them has his plug pulled in the middle of it. */
    private void arena(MinecraftServer s) {
        var l = s.overworld();
        check(s.getLevel(com.monolith.f35b.war.Arena.WORLD) != null, "the arena is a world of this server"); if (s.getLevel(com.monolith.f35b.war.Arena.WORLD) == null) return;
        l.getChunk(0, 0); double y = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 0, 0);
        var anna = Mate.join(l, "Anna", 0.5, y, 0.5, 0); var boris = Mate.join(l, "Boris", 4.5, y, 0.5, 0);
        var diamond = net.minecraft.world.item.Items.DIAMOND; var emerald = net.minecraft.world.item.Items.EMERALD; var chest = net.minecraft.world.entity.EquipmentSlot.CHEST;
        anna.getInventory().add(new net.minecraft.world.item.ItemStack(diamond, 7)); anna.setItemSlot(chest, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE)); boris.getInventory().add(new net.minecraft.world.item.ItemStack(emerald, 3));
        s.getCommands().performPrefixedCommand(anna.createCommandSourceStack(), "arena"); s.getCommands().performPrefixedCommand(boris.createCommandSourceStack(), "arena");
        check(com.monolith.f35b.war.Arena.waiting(anna) && com.monolith.f35b.war.Arena.waiting(boris), "two men stand in the line");
        pass(s, 15 * 20 + 2);
        check(com.monolith.f35b.war.Arena.fighting() && com.monolith.f35b.war.Arena.here(anna.level()) && com.monolith.f35b.war.Arena.here(boris.level()), "and are taken to the arena");
        pass(s, 40);
        check(anna.getVehicle() instanceof com.monolith.f35b.entity.TankEntity && boris.getVehicle() instanceof com.monolith.f35b.entity.TankEntity, "each in a tank: " + anna.getVehicle() + " / " + boris.getVehicle() + ", she at " + anna.blockPosition() + ", he at " + boris.blockPosition()
                + ", tanks there " + s.getLevel(com.monolith.f35b.war.Arena.WORLD).getEntitiesOfClass(com.monolith.f35b.entity.TankEntity.class, new net.minecraft.world.phys.AABB(-70, -64, -110, 70, -30, 110)).stream().map(t -> t.blockPosition().toShortString()).toList());
        check(com.monolith.f35b.war.Arena.kept(anna) && com.monolith.f35b.war.Arena.kept(boris) && anna.getInventory().countItem(diamond) == 0 && anna.getItemBySlot(chest).isEmpty() && boris.getInventory().countItem(emerald) == 0, "what they carried is put away on disk");
        Mate.leave(boris);                                                                                   // the plug is pulled, nobody is told
        s.getCommands().performPrefixedCommand(anna.createCommandSourceStack(), "arena leave"); pass(s, 5);
        check(!com.monolith.f35b.war.Arena.fighting() && !com.monolith.f35b.war.Arena.here(anna.level()) && anna.getInventory().countItem(diamond) == 7 && anna.getItemBySlot(chest).is(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE) && !com.monolith.f35b.war.Arena.kept(anna) && !anna.isPassenger(),
                "she leaves and is home with all she had: diamonds " + anna.getInventory().countItem(diamond) + " in " + anna.level().dimension().identifier());
        check(com.monolith.f35b.war.Arena.kept(boris), "his things wait for him on disk");
        var again = Mate.join(l, "Boris", 4.5, y, 0.5, 0); pass(s, 45);
        check(again.getInventory().countItem(emerald) == 3 && !com.monolith.f35b.war.Arena.here(again.level()) && !com.monolith.f35b.war.Arena.kept(again) && !again.isPassenger(),
                "he comes in again and has them, at home and on foot: emeralds " + again.getInventory().countItem(emerald) + " in " + again.level().dimension().identifier() + " riding " + again.getVehicle());
        Mate.leave(again); Mate.leave(anna);
    }
    /** Bodies on a server without a window: felled, treated, left to die, kept on disk; and the year. */
    private void life(MinecraftServer s) throws Exception {
        var l = s.overworld(); l.getChunk(0, 0); double y = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 0, 0); var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        var dir = FabricLoader.getInstance().getGameDir().resolve("monolith");
        check(Files.isRegularFile(dir.resolve("life.json")) && Files.readString(dir.resolve("life.json")).contains("season_days"), "the rules of the body and the year are written for the owner: monolith/life.json");
        var anna = Mate.join(l, "Anna", 0.5, y, 0.5, 0); var boris = Mate.join(l, "Boris", 1.8, y, 0.5, 0); anna.setGameMode(net.minecraft.world.level.GameType.SURVIVAL); boris.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        for (int i = 0; i < 65; i++) { anna.doTick(); boris.doTick(); anna.connection.tickClientLoadTimeout(); boris.connection.tickClientLoadTimeout(); }                                         // newcomers cannot be hurt for three seconds
        com.monolith.f35b.life.Life.testTick(25);
        anna.setHealth(4); anna.hurtServer(l, l.damageSources().playerAttack(boris), 7);
        check(com.monolith.f35b.life.Life.down(anna) && anna.isAlive() && com.monolith.f35b.life.Life.lying().contains(anna.getId()), "a blow that would kill fells her: health " + anna.getHealth());
        anna.hurtServer(l, l.damageSources().playerAttack(boris), 2); check(anna.isAlive() && anna.getHealth() == 1f, "the next one, a moment later, does not end her");
        boris.setItemInHand(hand, new net.minecraft.world.item.ItemStack(com.monolith.f35b.life.Med.of("medkit")));
        for (int i = 0; i < 30 && com.monolith.f35b.life.Life.down(anna); i++) { net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.invoker().interact(boris, l, hand, anna, null); com.monolith.f35b.life.Life.testTick(4); }
        check(!com.monolith.f35b.life.Life.down(anna) && anna.getHealth() >= 6 && boris.getMainHandItem().getDamageValue() == 1 && com.monolith.f35b.life.Life.lying().isEmpty(), "a kit in his hands gets her up: health " + anna.getHealth());
        com.monolith.f35b.life.Life.body(boris).xp[0] = 500; com.monolith.f35b.life.Life.body(boris).bleed[com.monolith.f35b.life.Body.LEG_L] = com.monolith.f35b.life.Body.MEDIUM; com.monolith.f35b.life.Life.testKeep();
        check(Files.isRegularFile(s.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("monolith_os").resolve("life.json")) && com.monolith.f35b.life.Life.body(boris).xp[0] == 500 && com.monolith.f35b.life.Life.body(boris).level(0) == 3 && com.monolith.f35b.life.Life.body(boris).bleed[com.monolith.f35b.life.Body.LEG_L] == com.monolith.f35b.life.Body.MEDIUM,
                "bodies are kept in the world and read again: strength " + com.monolith.f35b.life.Life.body(boris).level(0));
        com.monolith.f35b.life.Life.testTick(45); check(boris.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).getModifier(com.monolith.f35b.MonolithF35B.id("life_punch")) != null, "and what he trained is in his blows");
        cmd(s, "life heal Boris"); check(com.monolith.f35b.life.Life.body(boris).whole(), "the owner's command heals");
        com.monolith.f35b.life.Life.fell(anna); com.monolith.f35b.life.Life.body(anna).downLeft = 2; com.monolith.f35b.life.Life.testTick(90);
        check(!anna.isAlive() && com.monolith.f35b.life.Life.lying().isEmpty(), "left alone, her time runs out");
        // the year
        cmd(s, "gamerule advance_time true"); cmd(s, "time set 2000"); cmd(s, "season set summer 1"); com.monolith.f35b.life.Life.testTick(2); long t0 = l.getDayTime(); com.monolith.f35b.life.Life.testTick(200); long day = l.getDayTime() - t0;
        cmd(s, "time set 15000"); com.monolith.f35b.life.Life.testTick(2); t0 = l.getDayTime(); com.monolith.f35b.life.Life.testTick(200); long night = l.getDayTime() - t0;
        check(com.monolith.f35b.life.Year.on && com.monolith.f35b.life.Year.season() == com.monolith.f35b.life.Almanac.SUMMER && day < -35 && day > -55 && night > 70 && night < 100, "summer: the clock is held back by day and pushed on by night: " + day + " and " + night + " ticks in 200");
        cmd(s, "season set winter 3"); com.monolith.f35b.life.Life.testTick(2); var at = new net.minecraft.core.BlockPos(0, (int) y, 0); var biome = l.getBiome(at).value();
        boolean temperate = biome.hasPrecipitation() && biome.getBaseTemperature() >= .15f && biome.getBaseTemperature() < .9f;
        check(com.monolith.f35b.life.Year.frost && (!temperate || biome.getPrecipitationAt(at, l.getSeaLevel()) == net.minecraft.world.level.biome.Biome.Precipitation.SNOW), "winter: frost" + (temperate ? ", and it snows where she stood" : "; the land here has no winter (" + biome.getBaseTemperature() + ")"));
        cmd(s, "season set summer 4"); cmd(s, "time set 3500"); cmd(s, "gamerule advance_time false"); com.monolith.f35b.life.Life.testTick(2);
        Mate.leave(anna); Mate.leave(boris);
    }
    private void run(MinecraftServer s) throws Exception {
        boolean sealed = ServerCheck.class.getResource("/assets/monolith_f35b/guard/sealed") != null;          // a jar locked as it goes out: the server reads its permit and can let players in
        System.out.println("JETTEST the jar is " + (sealed ? "sealed" : "plain") + ", the server " + (com.monolith.f35b.guard.GuardNet.armed() ? "holds the key" : "holds no key"));
        if (sealed) check(com.monolith.f35b.guard.GuardNet.armed(), "a server with a permit holds the key of a sealed jar");
        arena(s); life(s);
        check(s.getCommands().getDispatcher().getRoot().getChild("trailer") == null && s.getCommands().getDispatcher().getRoot().getChild("arena") != null, "a server that players live on has no film command at all, and has the rest");
        check(s.isDedicatedServer() || s.getClass().getSimpleName().length() > 0, "server " + s.getClass().getName() + ", " + s.getAllLevels().iterator().next().dimension().identifier());
        var dir = FabricLoader.getInstance().getGameDir().resolve("monolith"); System.out.println("JETTEST names of files in " + System.getProperty("sun.jnu.encoding")); for (String f : new String[]{"server.json", "market.json", "kits.json", "donate.json"}) check(Files.size(dir.resolve(f)) > 50, "written: " + f); check(size(dir, "НАСТРОЙКА СЕРВЕРА.txt", "SERVER GUIDE.txt") > 3000, "the guide");
        check(!Rig.open(at(25, 18, 59)) && Rig.open(at(25, 19, 0)) && Rig.open(at(25, 22, 59)) && !Rig.open(at(25, 23, 0)), "hours of war from 19 to 23"); Conf.main.war_from = "22:00"; Conf.main.war_to = "02:00"; Conf.main.war_days = new java.util.ArrayList<>(java.util.List.of(5)); check(Rig.open(at(25, 23, 30)) && Rig.open(at(26, 1, 30)) && !Rig.open(at(26, 23, 30)) && !Rig.open(at(25, 1, 30)), "over midnight, on Fridays only"); long t = Rig.turn(); check(t > System.currentTimeMillis() && Rig.open(t) != Rig.open(t - 60_000), "the next turn is found");
        cmd(s, "monolith war on"); check(Rig.window().equals("on") && Rig.open(at(25, 12, 0)), "opened by hand"); cmd(s, "monolith war auto");
        cmd(s, "monolith donate give Vasya_77 veteran 30 order-1"); long a = Rig.until("vasya_77"); check(a > System.currentTimeMillis() + 29 * 86_400_000L, "a supporter who has never been here"); cmd(s, "monolith donate give Vasya_77 veteran 30 order-1"); check(Rig.until("vasya_77") == a, "the same order counts once"); cmd(s, "monolith donate give Vasya_77 veteran 30 order-2"); check(Rig.until("vasya_77") == a + 30 * 86_400_000L, "another one is added"); cmd(s, "monolith donate give Vasya_77 legend 0 order-3"); check(Rig.until("vasya_77") == 0 && Rig.slot("Vasya_77"), "for ever, with a place on a full server"); cmd(s, "monolith donate give Vasya_77 volunteer 5 order-4"); check(Rig.until("vasya_77") == 0, "a lower one does not take the higher away");
        cmd(s, "monolith donate take Vasya_77"); check(!Rig.slot("Vasya_77"), "taken away"); check(Files.readString(dir.resolve("donors.json")).contains("order-3") && Files.readAllLines(dir.resolve("donate-log.txt")).size() >= 4, "written down at once");
        cmd(s, "monolith promo tier NEWYEAR veteran 7 50"); cmd(s, "monolith promo money CASH 500 10"); cmd(s, "monolith goal set 1000 Новый сервер"); cmd(s, "monolith goal add 400"); check(Files.readString(dir.resolve("donors.json")).contains("NEWYEAR") && Files.readString(dir.resolve("donors.json")).contains("Новый сервер"), "codes and the goal");
        var l = s.overworld(); Rig.map(0, 0); String n = Rig.rival(l, War.cell(0, 0), 5, "Северный союз", "СЕВ", 1, "se"); check(Rig.at(n) == 5, "a country with five regions"); Rig.harvest(); Rig.minutes(120); Rig.web(); Thread.sleep(1500); String web = Files.readString(dir.resolve("web/front.json")); check(web.contains("Северный союз") && Files.size(dir.resolve("web/front.html")) > 4000, "the front for the site"); System.out.println("JETTEST FRONT " + web);
        for (boolean ru : new boolean[]{true, false}) { long q0 = System.nanoTime(); byte[] png = com.monolith.f35b.war.Chart.draw(ru).png(); System.out.println("JETTEST the front as a picture: " + png.length + " bytes, " + (System.nanoTime() - q0) / 1_000_000 + " ms"); Files.write(dir.resolve("web/front_" + ru + ".png"), png); } check(Files.size(dir.resolve("bridge.json")) > 100 && size(dir, "DISCORD И TELEGRAM.txt", "DISCORD AND TELEGRAM.txt") > 3000, "the file for the keys of the bots and the guide"); cmd(s, "monolith bridge"); cmd(s, "monolith bridge code"); cmd(s, "save-all"); Rig.again(); check(Rig.at(n) == 5, "saved and read again"); cmd(s, "monolith season end land"); check(Rig.at(n) == 0 && Rig.hall() == 1 && Rig.nations() == 1, "a season ends"); cmd(s, "monolith country delete СЕВ"); check(Rig.nations() == 0, "a country is removed by its tag"); cmd(s, "monolith reload");
        for (String[] q : new String[][]{{"Нам нужна помощь на базе, вражеский танк идёт с севера!", "ru", "tank"}, {"прив, ща буду", "ru", "i"}, {"Cover me, I'm reloading", "en", "рикр"}, {"Selling diesel, 100 credits per canister", "en", "канистр"}, {"145 / -60", "en", ""}}) { long t1 = System.nanoTime(); String r = com.monolith.f35b.os.Probe.lang(q[0]).isEmpty() ? "" : com.monolith.f35b.os.Probe.turn(q[0], q[1]); check(r != null && r.toLowerCase().contains(q[2]), q[0] + " -> " + r + ", " + (System.nanoTime() - t1) / 1_000_000 + " ms"); }
        long t0 = System.nanoTime(); for (int i = 0; i < 20000; i++) War.cell(i * 7 - 9000, i * 3 - 7000); check(System.nanoTime() - t0 < 50_000_000L, "quick to find a region");
    }
}
