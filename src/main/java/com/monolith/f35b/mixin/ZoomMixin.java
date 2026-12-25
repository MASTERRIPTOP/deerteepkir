package com.monolith.f35b.mixin;

import com.monolith.f35b.client.HeliClient;
import com.monolith.f35b.client.DroneClient;
import com.monolith.f35b.client.RigClient;
import com.monolith.f35b.client.TankClient;
import com.monolith.f35b.client.TruckClient;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Speed and potions do not stretch the view from a machine; the magnification of the sight is in {@link SightPictureMixin}. */
@Mixin(AbstractClientPlayer.class)
public abstract class ZoomMixin {
    @Inject(method = "getFieldOfViewModifier", at = @At("HEAD"), cancellable = true)
    private void monolith$sight(CallbackInfoReturnable<Float> cir) {
        if (com.monolith.f35b.client.os.CamScreen.now != null) { cir.setReturnValue(1 / com.monolith.f35b.client.os.CamScreen.zoom()); return; }
        if (com.monolith.f35b.client.os.AppsMedia.Finder.open) { cir.setReturnValue(1 / com.monolith.f35b.client.os.AppsMedia.Finder.zoom()); return; }
        if (com.monolith.f35b.client.F35BClient.localJet != null || TankClient.tank != null || HeliClient.heli != null || com.monolith.f35b.client.LunClient.ship != null || com.monolith.f35b.client.ShipClient.ship != null || TruckClient.truck != null || RigClient.rig != null || com.monolith.f35b.client.PickupClient.busy() || DroneClient.drone != null || com.monolith.f35b.client.ArmsClient.scoped) cir.setReturnValue(1f);
    }
}
