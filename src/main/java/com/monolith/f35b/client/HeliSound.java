package com.monolith.f35b.client;

import com.monolith.f35b.client.sound.Hum;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.HeliEntity;

import static com.monolith.f35b.entity.HeliEntity.*;

/** Rotor thump, turbine whine, and the beat that is left of it from afar; blades grow louder when they are loaded. */
public class HeliSound extends Hum {
    private final HeliEntity t;
    private final boolean turbine, distant;

    public HeliSound(HeliEntity t, int voice) {
        super(t, voice == 1 ? MonolithF35B.SND_HELI_TURBINE : voice == 2 ? own("heli_far") : MonolithF35B.SND_HELI_ROTOR);
        this.t = t; turbine = voice == 1; distant = voice == 2;
        quick = 0.2f; bend = 0.25f; if (turbine) { ref = 8; far = 210; } else if (distant) { ref = 46; far = 950; afar(150, 440); } else { ref = 18; far = 640; near(170, 460); }
    }

    @Override
    protected void tick() {
        boolean inside = t == HeliClient.heli && t.eye != 1;
        float r = t.vis[ROTOR], e = t.vis[ENGINE], want, tone;
        if (turbine) { want = Math.min(1, e * 1.2f) * (inside ? 0.45f : 0.6f); tone = 0.55f + 0.5f * e; }
        else { want = r * (0.45f + 0.55f * Math.min(1, t.vis[COLL] * 1.3f)) * (inside ? 0.5f : 1f); tone = 0.5f + 0.5f * r; }
        want *= distant && inside ? 0 : (float) t.spec().loud; if (!turbine) tone *= (float) t.spec().tone;
        says(want, tone);
    }
    @Override protected boolean inside() { return t == HeliClient.heli && t.eye != 1; }
}
