package com.monolith.f35b.test;

import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.ProtocolInfo;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

import java.util.ArrayList;
import java.util.List;

/** Somebody else on the server: a real player of the game whose wire leads nowhere. */
public final class Mate {
    static final List<ServerPlayer> ALL = new ArrayList<>(); private static boolean ticking;
    private static final class Wire extends Connection {
        Wire() { super(PacketFlow.SERVERBOUND); }
        @Override public <T extends PacketListener> void setupInboundProtocol(ProtocolInfo<T> i, T l) { }
        @Override public void setupOutboundProtocol(ProtocolInfo<?> i) { }
        @Override public void send(net.minecraft.network.protocol.Packet<?> p) { }
        @Override public void send(net.minecraft.network.protocol.Packet<?> p, io.netty.channel.ChannelFutureListener l) { }
        @Override public void send(net.minecraft.network.protocol.Packet<?> p, io.netty.channel.ChannelFutureListener l, boolean f) { }
        @Override public void setReadOnly() { } @Override public void handleDisconnection() { } @Override public void flushChannel() { }
    }
    static ServerPlayer join(ServerLevel l, String name, double x, double y, double z, float yaw) {
        if (!ticking) { ticking = true; ServerTickEvents.END_SERVER_TICK.register(s -> { for (ServerPlayer p : List.copyOf(ALL)) if (!p.isRemoved()) p.doTick(); }); }
        GameProfile g = new GameProfile(UUIDUtil.createOfflinePlayerUUID(name), name); ServerPlayer p = new ServerPlayer(l.getServer(), l, g, ClientInformation.createDefault()); l.getServer().getPlayerList().placeNewPlayer(new Wire(), p, CommonListenerCookie.createInitial(g, false)); p.setGameMode(GameType.SURVIVAL); move(p, x, y, z, yaw); ALL.add(p); return p;
    }
    static void move(ServerPlayer p, double x, double y, double z, float yaw) { p.snapTo(x, y, z, yaw, 0); p.setYHeadRot(yaw); p.setYBodyRot(yaw); }
    static void wear(ServerPlayer p, EquipmentSlot s, ItemStack i) { p.setItemSlot(s, i); }
    static void leave(ServerPlayer p) { ALL.remove(p); p.level().getServer().getPlayerList().remove(p); }
    /** As if his line had been cut. Fabric hears of it from the channel under the line, and his has none, so it is told here, as there, from another thread. */
    static void hangUp(ServerPlayer p) { var s = p.level().getServer(); Thread t = new Thread(() -> net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.invoker().onPlayDisconnect(p.connection, s)); t.start(); try { t.join(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } leave(p); }
    private Mate() { }
}
