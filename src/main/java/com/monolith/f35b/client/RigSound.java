package com.monolith.f35b.client;

import com.monolith.f35b.client.sound.Hum;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.RigEntity;
import com.monolith.f35b.physics.Rig;

import static com.monolith.f35b.entity.RigEntity.*;

/** Layer 0 the engine, 1 hydraulics and turntable, 2 the tracks. */
public class RigSound extends Hum {
    private final RigEntity t;
    private final int layer;

    public RigSound(RigEntity t, int layer) {
        super(t, layer == 1 ? MonolithF35B.SND_TANK_TURRET : layer == 2 ? MonolithF35B.SND_TANK_TRACKS : !t.spec.tracked && t.spec.kin != Rig.TOPOL ? MonolithF35B.SND_TRUCK : MonolithF35B.SND_TANK_ENGINE);
        this.t = t; this.layer = layer;
        if (layer == 1) { ref = 4; far = 70; } else if (layer == 2) { ref = 6; far = 200; } else { ref = 8; far = 300; }
    }

    @Override
    protected void tick() {
        float want, tone, r = t.vis[RPM];
        boolean topol = t.spec.kin == Rig.TOPOL;
        if (layer == 1) {
            float d = (Math.abs(t.vis(AZ, 1) - t.vis(AZ, 0)) + Math.abs(t.vis[EL] - t.visOld[EL]) * (topol ? 4 : 1) + Math.abs(t.vis[JACK] - t.visOld[JACK])) * 20;
            want = Math.min(1f, d * 2f); tone = (topol ? 0.45f : 0.7f) + Math.min(0.4f, d * 0.35f);
        } else if (layer == 2) { float s = Math.abs(t.vis[SPEED]); want = Math.min(1, s / 6); tone = 0.6f + Math.min(0.7f, s / 20); }
        else { want = Math.min(1, r * 4) * (0.4f + 0.6f * r) * (t == RigClient.rig && t.eye != 1 ? 0.5f : 1f); tone = (topol ? 0.50f : 0.62f) + 0.8f * r; }
        says(want, tone);
    }
    @Override protected boolean inside() { return t == RigClient.rig && t.eye != 1; }
}
