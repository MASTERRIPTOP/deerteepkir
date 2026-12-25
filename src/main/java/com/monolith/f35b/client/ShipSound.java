package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.ShipEntity;
import com.monolith.f35b.physics.Ship;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

import static com.monolith.f35b.entity.ShipEntity.*;

/** Diesels, turbines or a two-stroke, and the water along the hull. */
public class ShipSound extends AbstractTickableSoundInstance {
    private final ShipEntity t;
    private final boolean water;

    public ShipSound(ShipEntity t, boolean water) {
        super(pick(t, water), SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        this.t = t; this.water = water;
        looping = true; delay = 0; volume = 0.001f;
        attenuation = SoundInstance.Attenuation.LINEAR;
        x = t.getX(); y = t.getY(); z = t.getZ();
    }
    private static SoundEvent pick(ShipEntity t, boolean water) {
        Ship.Spec k = t.spec();
        return water ? MonolithF35B.SND_LUN_WATER : k.type == Ship.CUSHION ? MonolithF35B.SND_B2_ENGINE : k == Ship.JETSKI || !k.lever && k != Ship.RAPTOR ? MonolithF35B.SND_PICKUP : k == Ship.RAPTOR ? MonolithF35B.SND_TRUCK : MonolithF35B.SND_TANK_ENGINE;
    }

    @Override public boolean canStartSilent() { return true; }

    @Override
    public void tick() {
        if (t.isRemoved()) { stop(); return; }
        x = t.getX(); y = t.getY(); z = t.getZ();
        Ship.Spec k = t.spec();
        float want, tone, q = Math.min(1, Math.abs(t.vis[SPEED]) / (float) k.vMax), deep = Math.max(0, 1 - t.vis[DEPTH] / 6);
        if (water) { want = (k.type == Ship.CUSHION ? 0.7f * t.vis[AIR] + 0.3f * q : q) * (k.lever ? 0.9f : 0.5f) * deep; tone = (k.lever ? 0.65f : 1.1f) + 0.3f * q; }
        else {
            float n = t.vis[ENGINE] * (0.30f + 0.70f * Math.abs(t.vis[THROTTLE]));
            want = Math.min(1, n * 1.2f) * (k.quiet ? 0.18f * (0.3f + 0.7f * deep) : 1f);
            tone = (float) k.tone * ((k.lever ? 0.55f : 0.7f) + 0.5f * n);
        }
        volume += (want - volume) * 0.15f;
        pitch += (tone - pitch) * 0.12f;
    }
}
