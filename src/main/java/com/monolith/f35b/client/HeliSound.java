package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.HeliEntity;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

import static com.monolith.f35b.entity.HeliEntity.*;

/** Rotor thump or turbine whine; blades grow louder when they are loaded. */
public class HeliSound extends AbstractTickableSoundInstance {
    private final HeliEntity t;
    private final boolean turbine;

    public HeliSound(HeliEntity t, boolean turbine) {
        super(turbine ? MonolithF35B.SND_HELI_TURBINE : MonolithF35B.SND_HELI_ROTOR, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        this.t = t; this.turbine = turbine;
        looping = true; delay = 0; volume = 0.001f;
        attenuation = SoundInstance.Attenuation.LINEAR;
        x = t.getX(); y = t.getY(); z = t.getZ();
    }

    @Override public boolean canStartSilent() { return true; }

    @Override
    public void tick() {
        if (t.isRemoved()) { stop(); return; }
        x = t.getX(); y = t.getY(); z = t.getZ();
        boolean inside = t == HeliClient.heli && t.eye != 1;
        float r = t.vis[ROTOR], e = t.vis[ENGINE], want, tone;
        if (turbine) { want = Math.min(1, e * 1.2f) * (inside ? 0.45f : 0.6f); tone = 0.55f + 0.5f * e; }
        else { want = r * (0.45f + 0.55f * Math.min(1, t.vis[COLL] * 1.3f)) * (inside ? 0.5f : 1f); tone = 0.5f + 0.5f * r; }
        want *= (float) t.spec().loud; if (!turbine) tone *= (float) t.spec().tone;
        volume += (want - volume) * 0.2f;
        pitch += (tone - pitch) * 0.25f;
    }
}
