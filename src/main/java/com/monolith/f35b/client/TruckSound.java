package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.TruckEntity;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

import static com.monolith.f35b.entity.TruckEntity.*;

public class TruckSound extends AbstractTickableSoundInstance {
    private final TruckEntity t;
    private final boolean servo;

    public TruckSound(TruckEntity t, boolean servo) {
        super(servo ? MonolithF35B.SND_TANK_TURRET : MonolithF35B.SND_TRUCK, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        this.t = t; this.servo = servo;
        looping = true; delay = 0; volume = 0.001f;
        attenuation = SoundInstance.Attenuation.LINEAR;
        x = t.getX(); y = t.getY(); z = t.getZ();
    }

    @Override public boolean canStartSilent() { return true; }

    @Override
    public void tick() {
        if (t.isRemoved()) { stop(); return; }
        x = t.getX(); y = t.getY(); z = t.getZ();
        float want, tone;
        if (servo) { float d = (Math.abs(t.vis(AZ, 1) - t.vis(AZ, 0)) + Math.abs(t.vis[EL] - t.visOld[EL])) * 20; want = Math.min(0.9f, d * 2.2f); tone = 0.7f + Math.min(0.4f, d * 0.4f); }
        else { float r = t.vis[RPM]; want = Math.min(1, r * 4) * (0.4f + 0.6f * r) * (t == TruckClient.truck && t.eye != 1 ? 0.5f : 1f); tone = 0.65f + 0.95f * r; }
        volume += (want - volume) * 0.25f;
        pitch += (tone - pitch) * 0.3f;
    }
}
