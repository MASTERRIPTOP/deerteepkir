package com.monolith.f35b.client;

import com.monolith.f35b.client.sound.Hum;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.LunEntity;

import static com.monolith.f35b.entity.LunEntity.*;

/** Eight turbojets, and the water they and the hull tear up. */
public class LunSound extends Hum {
    private final LunEntity t;
    private final boolean water;

    public LunSound(LunEntity t, boolean water) {
        super(t, water ? MonolithF35B.SND_LUN_WATER : MonolithF35B.SND_LUN);
        this.t = t; this.water = water;
        quick = 0.15f; bend = 0.12f; if (water) { ref = 22; far = 340; } else { ref = 44; far = 1700; }
    }

    @Override
    protected void tick() {
        boolean inside = t == LunClient.ship && t.eye == 0;
        float want, tone;
        if (water) { want = Math.min(1, t.vis[SPRAY]) * (inside ? 0.35f : 0.9f); tone = 0.75f + 0.25f * Math.min(1, Math.abs(t.vis[SPEED]) / 60); }
        else { float n = t.vis[ENGINE] * (0.30f + 0.70f * t.vis[THROTTLE]); want = Math.min(1, n * 1.15f) * (inside ? 0.5f : 1f); tone = 0.55f + 0.5f * n; }
        says(want, tone);
    }
    @Override protected boolean inside() { return t == LunClient.ship && t.eye == 0; }
}
