package com.monolith.f35b.client;

import com.monolith.f35b.client.sound.Hum;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.DroneEntity;
import net.minecraft.client.Minecraft;

/** One engine note. */
public class DroneSound extends Hum {
    private final DroneEntity t;

    public DroneSound(DroneEntity t) {
        super(t, t.spec.jet() ? MonolithF35B.SND_SU57_ENGINE : t.spec.electric() || t.spec.copter() ? MonolithF35B.SND_DRONE_ELECTRIC : MonolithF35B.SND_DRONE_PISTON);
        this.t = t;
        quick = 0.2f; if (t.spec.jet()) { ref = 14; far = 760; } else if (t.spec.electric() || t.spec.copter()) { ref = t.spec.farm() ? 5 : 3; far = t.spec.farm() ? 190 : 130; } else { ref = 10; far = 820; }
    }

    @Override
    protected void tick() {
        var p = Minecraft.getInstance().player;
        if (p == null) return;
        float prop = t.vis[DroneEntity.PROP], tone = (float) (0.55 + 0.45 * prop + 0.004 * (t.vis[DroneEntity.SPEED] - 40));
        if (t.spec.copter()) tone *= t.spec.farm() ? 0.72f : 1.12f;
        else if (!t.spec.jet() && !t.spec.electric() && t.spec.half() < 2) tone *= 1.18f;                        // the small engine revs higher
        if (t.spec.plane()) tone *= 0.8f;
        says(prop * (t.spec.copter() && !t.spec.farm() ? 0.45f : 1f) * (t == DroneClient.drone ? 0.4f : 1f), Math.max(0.5f, Math.min(1.9f, tone)));
    }
    @Override protected boolean inside() { return t == DroneClient.drone; }
}
