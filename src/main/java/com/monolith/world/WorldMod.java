package com.monolith.world;

import com.monolith.world.core.Planet;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;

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
        Thread t = new Thread(Planet::get, "monolith-world-layout"); t.setDaemon(true); t.start();          // the plan of the world is drawn while the game starts
        ServerLifecycleEvents.SERVER_STARTED.register(s -> { if (on(s.overworld())) System.out.println("[monolith_world] the looped world is up"); });
    }
}
