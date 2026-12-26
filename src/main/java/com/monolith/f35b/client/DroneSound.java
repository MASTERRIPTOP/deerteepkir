package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.DroneEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

/** One engine note, higher when it comes and lower when it goes. */
public class DroneSound extends AbstractTickableSoundInstance {
    private final DroneEntity t;
    private double last = -1;

    public DroneSound(DroneEntity t) {
        super(t.spec.jet() ? MonolithF35B.SND_SU57_ENGINE : t.spec.electric() || t.spec.copter() ? MonolithF35B.SND_DRONE_ELECTRIC : MonolithF35B.SND_DRONE_PISTON, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        this.t = t;
        looping = true; delay = 0; volume = 0.001f;
        attenuation = SoundInstance.Attenuation.LINEAR;
        x = t.getX(); y = t.getY(); z = t.getZ();
    }

    @Override public boolean canStartSilent() { return true; }

    @Override
    public void tick() {
        var p = Minecraft.getInstance().player;
        if (t.isRemoved() || p == null) { stop(); return; }
        x = t.getX(); y = t.getY(); z = t.getZ();
        double d = p.distanceTo(t), closing = last < 0 || t == DroneClient.drone ? 0 : Math.max(-130, Math.min(130, (last - d) * 20));
        last = d;
        float prop = t.vis[DroneEntity.PROP], tone = (float) ((0.55 + 0.45 * prop + 0.004 * (t.vis[DroneEntity.SPEED] - 40)) * 340 / (340 - closing));
        if (t.spec.copter()) tone *= t.spec.farm() ? 0.72f : 1.12f;
        else if (!t.spec.jet() && !t.spec.electric() && t.spec.half() < 2) tone *= 1.18f;                        // the small engine revs higher
        if (t.spec.plane()) tone *= 0.8f;
        volume += (prop * (t.spec.copter() && !t.spec.farm() ? 0.45f : 1f) * (t == DroneClient.drone ? 0.4f : 1f) - volume) * 0.2f;
        pitch += (Math.max(0.5f, Math.min(1.9f, tone)) - pitch) * 0.3f;
    }
}
