package com.monolith.f35b.mixin;

import com.monolith.f35b.client.LapClient;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

/** One lap on in a world that repeats itself is not somewhere else: whoever is put there keeps his speed, the way he looks and the place he has got to by now. */
@Mixin(ClientPacketListener.class)
public abstract class LapPacketMixin {
    @Shadow private ClientLevel level;
    @Unique private static Vec3 monolith$old;

    @Inject(method = "setValuesFromPositionPacket", at = @At("HEAD"), cancellable = true)
    private static void monolith$lap(PositionMoveRotation to, Set<Relative> rel, Entity e, boolean glide, CallbackInfoReturnable<Boolean> cir) {
        if (!LapClient.jump(e, PositionMoveRotation.calculateAbsolute(PositionMoveRotation.of(e), to, rel).position())) return;
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null && e != p) monolith$old = p.oldPosition();
        if (e == p || e.isLocalInstanceAuthoritative()) cir.setReturnValue(false);                       // moved from here: the server's place for it is a moment old
    }
    @Inject(method = "handleLevelChunkWithLight", at = @At("TAIL"))
    private void monolith$came(ClientboundLevelChunkWithLightPacket k, CallbackInfo ci) { LapClient.came(k.getX(), k.getZ()); }
    @Inject(method = "handleForgetLevelChunk", at = @At("TAIL"))
    private void monolith$gone(ClientboundForgetLevelChunkPacket k, CallbackInfo ci) { LapClient.came(k.pos().x, k.pos().z); }
    /** The game sets whoever rides to where he is and forgets where he was: the eye would jerk within the tick. */
    @Inject(method = "handleTeleportEntity", at = @At("TAIL"))
    private void monolith$old(ClientboundTeleportEntityPacket k, CallbackInfo ci) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (monolith$old != null && p != null) p.setOldPosAndRot(monolith$old, p.yRotO, p.xRotO);
        monolith$old = null;
    }
    @Inject(method = "handleEntityPositionSync", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getPositionCodec()Lnet/minecraft/network/protocol/game/VecDeltaCodec;"))
    private void monolith$seen(ClientboundEntityPositionSyncPacket k, CallbackInfo ci) {
        Entity e = level.getEntity(k.id());
        if (e != null) LapClient.jump(e, k.values().position());
    }
}
