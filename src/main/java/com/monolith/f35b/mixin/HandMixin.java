package com.monolith.f35b.mixin;

import com.monolith.f35b.client.F35BClient;
import com.monolith.f35b.client.HeliClient;
import com.monolith.f35b.client.DroneClient;
import com.monolith.f35b.client.RigClient;
import com.monolith.f35b.client.TankClient;
import com.monolith.f35b.client.TruckClient;
import net.minecraft.client.renderer.ItemInHandRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No floating arm through the instrument panel. */
@Mixin(ItemInHandRenderer.class)
public abstract class HandMixin {
    @Inject(method = "renderHandsWithItems", at = @At("HEAD"), cancellable = true)
    private void monolith$noHands(CallbackInfo ci) {
        if (F35BClient.localJet != null || TankClient.tank != null || HeliClient.heli != null || com.monolith.f35b.client.LunClient.ship != null || com.monolith.f35b.client.ShipClient.ship != null || TruckClient.truck != null || RigClient.rig != null || com.monolith.f35b.client.PickupClient.busy() || DroneClient.drone != null || com.monolith.f35b.client.ArmsClient.scoped) ci.cancel();
    }
}
