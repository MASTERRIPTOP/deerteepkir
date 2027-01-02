package com.monolith.world;

import com.google.gson.GsonBuilder;
import com.monolith.world.core.Geo;
import com.monolith.world.core.Planet;
import com.monolith.world.core.Site;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelData;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** MONOLITH: the world. A looped map of 16384 x 16384 blocks with the lands of eight armies, peaceful capitals, oil, bases and the Citadel in the middle. */
public class WorldMod implements ModInitializer {
    public static final String ID = "monolith_world";
    public static Identifier id(String s) { return Identifier.fromNamespaceAndPath(ID, s); }
    /** Is this level the looped world? */
    public static boolean on(ServerLevel l) { return l != null && l.getChunkSource().getGenerator() instanceof LoopGenerator; }

    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.BIOME_SOURCE, id("loop"), LoopBiomes.CODEC);
        Registry.register(BuiltInRegistries.CHUNK_GENERATOR, id("loop"), LoopGenerator.CODEC);
        Conf.load(); Planet.peaceful = Conf.now.peace_towns.isEmpty() ? null : new java.util.HashSet<>(Conf.now.peace_towns); com.monolith.world.core.sites.OilField.live = Conf.now.oil_fields.isEmpty() ? null : new java.util.HashSet<>(Conf.now.oil_fields);                  // which capitals are peaceful is the owner's word, and the plan is drawn with it
        Thread t = new Thread(Planet::get, "monolith-world-layout"); t.setDaemon(true); t.start();          // the plan of the world is drawn while the game starts
        NewYear.init(); Peace.init(); Ward.init(); Cmd.init(); Helpers.init(); Mend.init(); Fresh.init();
        ServerLifecycleEvents.SERVER_STARTED.register(WorldMod::started);
        ServerLifecycleEvents.BEFORE_SAVE.register((s, flush, force) -> { State.save(s); NewYear.save(s); });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> { State.save(s); NewYear.save(s); });
        ServerTickEvents.END_SERVER_TICK.register(s -> { if (!up) return; Ward.work(() -> { if (fresh) { fresh = false; Site hub = Planet.get().layout.byId("hub"); if (hub != null && Conf.now.set_spawn) Beside.spawn(s.overworld(), hub, Cmd.arrive(hub), before); } Wrap.tick(s); Pass.tick(s, s.overworld()); Ward.tick(s); Gates.tick(s); Brain.tick(s); Events.tick(s); Locks.tick(s); Mend.tick(s); Land.tick(s); Fresh.tick(s); NewYear.tick(s); if (s.getTickCount() % 600 == 40) Hook.tick(); }); });
        // the handles of the gates
        UseBlockCallback.EVENT.register((p, l, hand, hit) -> Ward.work(() -> {
            if (!up || hand != InteractionHand.MAIN_HAND || !(p instanceof ServerPlayer sp) || !(l instanceof ServerLevel sl) || !on(sl) || p.isSpectator()) return InteractionResult.PASS;
            InteractionResult lock = Locks.use(sl, sp, hit.getBlockPos(), p.getItemInHand(hand)); if (lock != InteractionResult.PASS) return lock;
            Gates.Gate g = Gates.at(hit.getBlockPos()); if (g == null) return InteractionResult.PASS;
            if (hit.getBlockPos().equals(g.vault) && !g.open() && !Locks.handle(sl, sp)) return InteractionResult.FAIL;       // the vault asks for the keys of the season
            Gates.set(g, -1); boolean open = g.open();
            sp.displayClientMessage(Component.literal("«" + g.name + "»: " + (open ? "открываются" : "закрываются")).withColor(open ? 0x4CD08C : 0xE8605A), true);
            sl.playSound(null, hit.getBlockPos(), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 4f, 0.6f);
            if (open && hit.getBlockPos().equals(g.vault) && Locks.need() == 0) vault(sl, sp);                                 // with locks the reward is paid when the last of them opens
            return InteractionResult.PASS;
        }));
        // a key of the Monolith in the hand and nothing before it: it says where it belongs
        net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.register((p, l, hand) -> up && p instanceof ServerPlayer sp && l instanceof ServerLevel && !p.isSpectator() && Locks.ask(sp, p.getItemInHand(hand)) ? InteractionResult.SUCCESS : InteractionResult.PASS);
    }
    private static volatile boolean up;
    /** Where people of an older map appeared; and the first tick, when every mod beside this one has started too. */
    /** Where the maps before this one let newcomers appear, the oldest first. */
    private static java.util.List<int[]> before = java.util.List.of(); private static boolean fresh;

    private static void started(MinecraftServer s) {
        ServerLevel l = s.overworld(); up = on(l); if (!up) return;
        System.out.println("[monolith_world] " + Conf.load()); State.load(s);
        Planet w = Planet.get(); Site first = w.layout.byId("hub"); boolean older = first != null && State.now.edition < Planet.NOW && State.now.spawn;
        before = first == null ? java.util.List.of() : Cmd.arrivals(first); fresh = true;
        if (State.renew()) System.out.println("[monolith_world] this world was begun under an older map: its book is brought up to this one, " + State.now.gone.size() + " posts are given up");
        Gates.load(); Locks.load(); Ward.forget(); Pass.forget(); Fresh.forget(); NewYear.load(s); Hook.tick();
        // newcomers of a world begun under an older map appeared on the old square: they appear on the new platform now, unless the owner has set the spawn elsewhere
        if (older && Conf.now.set_spawn) { BlockPos at = l.getRespawnData().pos(); for (int[] was : before) if (Math.abs(at.getX() - was[0]) <= 3 && Math.abs(at.getZ() - was[2]) <= 3) State.now.spawn = false; }
        if (Conf.now.set_spawn && !State.now.spawn) {
            Site hub = w.layout.byId("hub");
            if (hub != null) { int[] q = Cmd.arrive(hub); l.setRespawnData(LevelData.RespawnData.of(Level.OVERWORLD, new BlockPos(q[0], q[1], q[2]), q.length > 3 ? q[3] : 0, 0)); State.now.spawn = true; State.dirty = true; System.out.println("[monolith_world] spawn: " + hub.name + " " + q[0] + " " + q[1] + " " + q[2]);
                // newcomers appear on the square itself, not on a roof ten blocks away; the rule has had two names
                for (String rule : new String[]{"respawn_radius", "spawnRadius"}) try { Brain.run(s, l, "gamerule " + rule + " 3"); } catch (Throwable e) { /* the other name is the right one */ } }
        }
        // for the site and the bots: what is where
        try {
            List<Map<String, Object>> out = new ArrayList<>();
            for (Site x : w.layout.sites) { if (x.rank < 1) continue; Map<String, Object> m = new LinkedHashMap<>(); m.put("id", x.id); m.put("name", x.name); m.put("type", x.type); m.put("x", x.x); m.put("z", x.z); m.put("peace", x.peace); m.put("hostile", x.hostile); m.put("land", x.land < 0 ? "" : Geo.LAND[x.land]); m.put("region", Cmd.code(x.x, x.z)); out.add(m); }
            Files.createDirectories(State.dir(s)); Files.writeString(State.dir(s).resolve("places.json"), new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(out), StandardCharsets.UTF_8);
        } catch (Exception e) { System.err.println("[monolith_world] places.json: " + e); }
        System.out.println("[monolith_world] blocks: " + LoopGenerator.check());
        System.out.println("[monolith_world] the looped world is up: " + w.layout.sites.size() + " places, " + Gates.ALL.size() + " gates");
    }

    /** Whoever opens the vault of the Citadel is paid, once in so many hours. */
    private static void vault(ServerLevel l, ServerPlayer p) {
        long now = System.currentTimeMillis(); if (Conf.now.vault_reward <= 0 || now - State.now.vault < Conf.now.vault_hours * 3_600_000L) return;
        State.now.vault = now; State.dirty = true;
        if (Brain.ARSENAL) Brain.run(l.getServer(), l, "monolith money give " + p.getGameProfile().name() + " " + Conf.now.vault_reward);
        for (ServerPlayer o : l.getServer().getPlayerList().getPlayers()) o.sendSystemMessage(Component.literal("Хранилище Цитадели вскрыто! " + p.getGameProfile().name() + " забирает " + Conf.now.vault_reward + " кр").withColor(0xF0B04A));
        l.playSound(null, p.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.MASTER, 60f, 1.2f);
    }
}
