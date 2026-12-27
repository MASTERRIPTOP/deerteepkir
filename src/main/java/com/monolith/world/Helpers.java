package com.monolith.world;

import com.monolith.world.core.Mark;
import com.monolith.world.core.Site;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import java.util.Locale;

/** The people of the peaceful towns: they stand at their posts and answer when spoken to. */
public final class Helpers {
    private Helpers() { }
    static void make(MinecraftServer s, ServerLevel l, Site site, Mark m) {
        String role = m.get("role", "guide"), name = m.get("name", "Дежурный"), skin = m.get("skin", "steve");
        String at = String.format(Locale.ROOT, "%.1f %d %.1f", m.x + 0.5, m.y, m.z + 0.5);
        Brain.run(s, l, "summon minecraft:mannequin " + at + " {Rotation:[" + m.get("yaw", "0") + "f,0f],Invulnerable:1b,immovable:1b,PersistenceRequired:1b,CustomName:\"" + name + "\",CustomNameVisible:1b,Tags:[\"mw\",\"mw_npc\",\"mw_" + role + "\"],profile:{texture:\"minecraft:entity/player/wide/" + skin + "\"}}");
    }
}
