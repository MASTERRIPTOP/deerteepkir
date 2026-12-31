package com.monolith.f35b.client;

import com.monolith.f35b.client.sound.Hum;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.TruckEntity;

import static com.monolith.f35b.entity.TruckEntity.*;

public class TruckSound extends Hum {
    private final TruckEntity t;
    private final boolean servo;

    public TruckSound(TruckEntity t, boolean servo) {
        super(t, servo ? MonolithF35B.SND_TANK_TURRET : MonolithF35B.SND_TRUCK);
        this.t = t; this.servo = servo;
        if (servo) { ref = 3; far = 60; } else { ref = 7; far = 260; }
    }

    @Override
    protected void tick() {
        float want, tone;
        if (servo) { float d = (Math.abs(t.vis(AZ, 1) - t.vis(AZ, 0)) + Math.abs(t.vis[EL] - t.visOld[EL])) * 20; want = Math.min(0.9f, d * 2.2f); tone = 0.7f + Math.min(0.4f, d * 0.4f); }
        else { float r = t.vis[RPM]; want = Math.min(1, r * 4) * (0.4f + 0.6f * r) * (t == TruckClient.truck && t.eye != 1 ? 0.5f : 1f); tone = 0.65f + 0.95f * r; }
        says(want, tone);
    }
    @Override protected boolean inside() { return t == TruckClient.truck && t.eye != 1; }
}
