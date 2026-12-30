package com.monolith.f35b.mixin;

import com.monolith.f35b.entity.Lap;
import com.monolith.f35b.entity.MonolithVehicle;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Jets report their position through {@link com.monolith.f35b.net.ModNetwork}, which does its own checks.
 * The vanilla packet is meant for boats: it calls a fast jet "moved wrongly" and drags it back.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class VehicleMoveMixin {
    @Shadow public ServerPlayer player;

    @Inject(method = "handleMoveVehicle", at = @At("HEAD"), cancellable = true)
    private void monolith$jetsMoveThemselves(ServerboundMoveVehiclePacket packet, CallbackInfo ci) {
        if (player.getVehicle() instanceof MonolithVehicle) ci.cancel();
    }

    @Shadow public abstract void resetPosition();
    /** He walks about in a fast machine, or has just gone past the edge of the world: his own game has him where he is, however far that is in one step, and that is right. */
    @Inject(method = "handleMovePlayer", at = @At("HEAD"))
    private void monolith$goesAlong(ServerboundMovePlayerPacket m, CallbackInfo ci) {
        if (!player.level().getServer().isSameThread() || !m.hasPosition() || player.isPassenger() || awaitingPositionFromClient != null) return;
        double x = Lap.near(m.getX(0), player.getX()), z = Lap.near(m.getZ(0), player.getZ());
        if (Lap.late(player, Math.sqrt(player.distanceToSqr(x, m.getY(0), z))) || com.monolith.f35b.entity.Matter.carried(player, x, m.getY(0), z)) { if (player.distanceToSqr(x, m.getY(0), z) > 25) player.absSnapTo(x, m.getY(0), z); resetPosition(); }
    }
    @Shadow private Vec3 awaitingPositionFromClient;
}
