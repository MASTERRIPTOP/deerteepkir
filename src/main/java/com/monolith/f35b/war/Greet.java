package com.monolith.f35b.war;

import com.monolith.f35b.os.OsBlocks;
import com.monolith.f35b.os.OsServer;
import com.monolith.f35b.suit.Look;
import com.monolith.f35b.suit.Staff;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Whoever comes to a server and fights for nobody yet is met by a window: found a country of one's own or join one that is there, then a face, then what to
 * begin with. His game asks for the window itself, once it is in the world: a mod that guards the door with a password holds back whatever a game sends
 * until the password is right, and so the window never lies over the line where it is typed.
 */
public final class Greet {
    private static final Set<UUID> OPEN = new HashSet<>();

    static void forget() { OPEN.clear(); }
    static void left(ServerPlayer p) { OPEN.remove(p.getUUID()); }
    /** The window is before him: until it is shut he may found and join without a pocket computer. */
    public static boolean open(ServerPlayer p) { return OPEN.contains(p.getUUID()); }

    public static void hear(ServerPlayer p, String op) {
        if (War.server == null) return;
        switch (op) {
            case "here" -> { if (!War.server.isDedicatedServer()) return; pocket(p); if (Conf.main.enabled && Conf.main.welcome) meet(p, false); }
            case "done" -> { if (OPEN.remove(p.getUUID()) && !p.hasAttached(Look.TYPE)) p.setAttached(Look.TYPE, Look.PLAIN); }                                    // he has been asked: "my soldier" does not come up as well
            default -> { }
        }
    }
    /** The window, for one who has no country; not more than a few times to one who keeps putting it off, unless somebody shows it to him on purpose. */
    static boolean meet(ServerPlayer p, boolean anyway) {
        War.Man m = War.man(p); if (!m.nation.isEmpty() || !anyway && m.greeted >= Conf.main.welcome_times) return false;
        m.greeted++; War.dirty = true; OPEN.add(p.getUUID()); War.watch(p);
        CompoundTag t = new CompoundTag(); t.putInt("price", War.price(m)); t.putBoolean("may", Conf.main.players_may_found || Staff.commander(p)); t.putBoolean("skins", Conf.main.skins); OsServer.tell(p, "welcome", t); return true;
    }
    /** A pocket computer for whoever has never been given one: without it there is no country, no work and no map. It goes into the bag and not into his hand: with it in his hand he asks a machine about itself instead of getting in. */
    private static void pocket(ServerPlayer p) {
        War.Man m = War.man(p); if (m.pocket || !Conf.main.pda_to_newcomers) return; m.pocket = true; War.dirty = true;
        var bag = p.getInventory(); if (bag.contains(i -> i.is(OsBlocks.PDA))) return;
        for (int i = 9; i < 36; i++) if (bag.getItem(i).isEmpty()) { bag.setItem(i, new ItemStack(OsBlocks.PDA)); return; }
        bag.placeItemBackInInventory(new ItemStack(OsBlocks.PDA));
    }
    private Greet() { }
}
