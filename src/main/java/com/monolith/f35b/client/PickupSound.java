package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.PickupEntity;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

import static com.monolith.f35b.entity.PickupEntity.*;

public class PickupSound extends AbstractTickableSoundInstance {
    private final PickupEntity t;
    private final boolean skid;

    public PickupSound(PickupEntity t, boolean skid) {
        super(skid ? t.spec.tracked ? MonolithF35B.SND_TANK_TRACKS : MonolithF35B.SND_SKID : t.spec.bike && t.spec.mass < 200 ? electric(t) ? MonolithF35B.SND_BIKE_ELECTRIC : two(t) ? MonolithF35B.SND_BIKE_TWO : MonolithF35B.SND_BIKE : t.spec.mass > 4500 ? MonolithF35B.SND_TRUCK : MonolithF35B.SND_PICKUP, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        this.t = t; this.skid = skid;
        looping = true; delay = 0; volume = 0.001f;
        attenuation = SoundInstance.Attenuation.LINEAR;
        x = t.getX(); y = t.getY(); z = t.getZ();
    }

    private static boolean electric(PickupEntity t) { return t.spec.id.equals("motylek"); }
    private static boolean two(PickupEntity t) { return t.spec.id.equals("bloha"); }
    private boolean heavy() { return t.spec.mass > 4500; }
    @Override public boolean canStartSilent() { return true; }

    @Override
    public void tick() {
        if (t.isRemoved()) { stop(); return; }
        x = t.getX(); y = t.getY(); z = t.getZ();
        float want, tone, r = t.vis[RPM];
        if (skid && t.spec.tracked) { float s = Math.abs(t.vis[SPEED]); want = Math.min(0.8f, s * 0.16f); tone = 0.6f + Math.min(0.7f, s * 0.07f); }
        else if (skid) { want = Math.max(0, t.vis[SKID] - 0.25f) * 1.1f; tone = 0.85f + 0.2f * t.vis[SKID]; }
        else { want = Math.min(1, r * 5) * (0.35f + 0.6f * r) * (t == PickupClient.ride ? 0.55f : 1f); tone = 0.5f + 1.35f * r; if (heavy()) { tone = 0.62f + 0.75f * r; want *= 1.25f; } if (t.spec.id.equals("sverchok")) want *= 0.35f; else if (electric(t)) { want = Math.min(0.5f, Math.abs(t.vis[SPEED]) * 0.06f) * (0.5f + 0.5f * r); tone = 0.45f + 1.5f * r; } }
        volume += (want - volume) * 0.3f;
        pitch += (tone - pitch) * 0.35f;
    }
}
