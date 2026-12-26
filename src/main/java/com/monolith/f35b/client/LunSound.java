package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.LunEntity;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

import static com.monolith.f35b.entity.LunEntity.*;

/** Eight turbojets, and the water they and the hull tear up. */
public class LunSound extends AbstractTickableSoundInstance {
    private final LunEntity t;
    private final boolean water;

    public LunSound(LunEntity t, boolean water) {
        super(water ? MonolithF35B.SND_LUN_WATER : MonolithF35B.SND_LUN, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        this.t = t; this.water = water;
        looping = true; delay = 0; volume = 0.001f;
        attenuation = SoundInstance.Attenuation.LINEAR;
        x = t.getX(); y = t.getY(); z = t.getZ();
    }

    @Override public boolean canStartSilent() { return true; }

    @Override
    public void tick() {
        if (t.isRemoved()) { stop(); return; }
        x = t.getX(); y = t.getY(); z = t.getZ();
        boolean inside = t == LunClient.ship && t.eye == 0;
        float want, tone;
        if (water) { want = Math.min(1, t.vis[SPRAY]) * (inside ? 0.35f : 0.9f); tone = 0.75f + 0.25f * Math.min(1, Math.abs(t.vis[SPEED]) / 60); }
        else { float n = t.vis[ENGINE] * (0.30f + 0.70f * t.vis[THROTTLE]); want = Math.min(1, n * 1.15f) * (inside ? 0.5f : 1f); tone = 0.55f + 0.5f * n; }
        volume += (want - volume) * 0.15f;
        pitch += (tone - pitch) * 0.12f;
    }
}
