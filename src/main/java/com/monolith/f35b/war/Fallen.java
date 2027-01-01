package com.monolith.f35b.war;

import com.monolith.f35b.os.OsBlocks;
import com.monolith.f35b.os.OsServer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** What a man has again after he has died: his pocket computer, and the place where he fell, on its map and in so many words. */
final class Fallen {
    private record Fell(BlockPos at, String world, long when, ItemStack pda) { }
    private static final Map<UUID, Fell> LAST = new HashMap<>();
    static final String SIGN = "☠ ";

    static void init() {
        ServerLivingEntityEvents.AFTER_DEATH.register((e, src) -> { if (e instanceof ServerPlayer p) died(p); });
        ServerPlayerEvents.AFTER_RESPAWN.register((old, now, alive) -> { if (!alive) back(now); });
    }
    private static void died(ServerPlayer p) {
        if (War.server == null || Arena.here(p.level())) return; ItemStack pda = ItemStack.EMPTY;
        // what he carried lies around him this very moment: the computer goes back into his pocket and not into a stranger's
        if (Conf.main.keep_pda) for (ItemEntity i : p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(6), i -> i.tickCount <= 1 && i.getItem().is(OsBlocks.PDA))) { pda = i.getItem().copyWithCount(1); i.discard(); break; }
        LAST.put(p.getUUID(), new Fell(p.blockPosition(), p.level().dimension().identifier().toString(), System.currentTimeMillis(), pda));
    }
    private static boolean has(ServerPlayer p) { for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(OsBlocks.PDA)) return true; return false; }
    private static void back(ServerPlayer p) {
        if (War.server == null || Arena.here(p.level())) return; Fell f = LAST.remove(p.getUUID());
        if (Conf.main.keep_pda && !has(p)) { ItemStack s = f != null && !f.pda.isEmpty() ? f.pda : new ItemStack(OsBlocks.PDA); if (!p.getInventory().add(s)) p.drop(s, false); }
        if (f == null || !Conf.main.death_mark) return; BlockPos at = f.at; boolean here = f.world.equals(p.level().dimension().identifier().toString());
        OsServer.grave(p, at.getX(), at.getY(), at.getZ(), f.world, SIGN + "Ты погиб " + DateTimeFormatter.ofPattern("HH:mm").format(Instant.ofEpochMilli(f.when).atZone(War.zone())));
        int far = here ? (int) Math.hypot(at.getX() - p.getX(), at.getZ() - p.getZ()) : -1; String xyz = at.getX() + " " + at.getY() + " " + at.getZ();
        p.sendSystemMessage(Component.literal(SIGN + "Ты погиб: " + xyz + (far >= 0 ? ", " + far + " м отсюда" : " (" + f.world.replace("minecraft:", "") + ")") + ". Метка стоит на карте КПК. / You died at " + xyz + ", it is marked on the map of the PDA.").withColor(0xE8A05A));
        if (here) { CompoundTag t = new CompoundTag(); t.putInt("x", at.getX()); t.putInt("y", at.getY()); t.putInt("z", at.getZ()); t.putString("n", "Место гибели"); OsServer.tell(p, "grave", t); }
    }
    private Fallen() { }
}
