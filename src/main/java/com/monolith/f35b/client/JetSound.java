package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.sound.Hum;
import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.entity.JetEntity;
import com.monolith.f35b.entity.JetKind;
import com.monolith.f35b.physics.V3;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;

/** One voice of an aircraft. Outside, cockpit and far away are different recordings, not one sound turned down; the whine goes forward, the roar goes back. */
public class JetSound extends Hum {
    public enum Layer { IDLE, POWER, BURNER, FAN, COCKPIT, GATLING, FAR, GATLING_FAR }

    private final AircraftEntity jet;
    private final Layer layer;
    private final boolean props;

    public JetSound(AircraftEntity jet, Layer layer) {
        super(jet, pick(jet, layer)); this.jet = jet; this.layer = layer; props = piston(jet); quick = 0.18f; bend = 0.25f;
        switch (layer) {
            case IDLE -> { ref = 11; far = 280; } case POWER -> { ref = jet instanceof JetEntity j && j.kind().sound == JetKind.TURBOPROP ? 30 : props ? 22 : 32; far = props && ref == 30 ? 1200 : 950; if (!props) near(170, 520); } case BURNER -> { ref = 44; far = 1200; near(260, 780); } case FAN -> { ref = 22; far = 640; }
            case COCKPIT -> { ref = 2; far = 4; } case GATLING -> { ref = 24; far = 640; near(120, 380); } case FAR -> { ref = 90; far = 1700; afar(150, 520); } case GATLING_FAR -> { ref = 60; far = 1100; afar(120, 380); }
        }
    }
    /** Which of them this aircraft has. */
    public static boolean has(AircraftEntity jet, Layer l) {
        return switch (l) { case FAN -> jet.airframe().hasLiftSystem() && !jet.airframe().tilt; case GATLING, GATLING_FAR -> jet.arms()[0].type() == com.monolith.f35b.entity.JetArms.GATLING; case FAR -> !piston(jet); case BURNER -> jet.airframe().hasBurner(); default -> true; };
    }

    private static SoundEvent pick(AircraftEntity jet, Layer l) {
        return switch (l) {
            case IDLE -> MonolithF35B.SND_IDLE;
            case GATLING -> MonolithF35B.SND_GAU8;
            case POWER -> jet instanceof JetEntity j ? new SoundEvent[]{MonolithF35B.SND_SU57_ENGINE, MonolithF35B.SND_A10_ENGINE, MonolithF35B.SND_B2_ENGINE, MonolithF35B.SND_ENGINE, MonolithF35B.SND_PISTON, MonolithF35B.SND_TURBOPROP}[j.kind().sound] : jet.assetKey().equals("a10") ? MonolithF35B.SND_A10_ENGINE : jet.assetKey().equals("b2") ? MonolithF35B.SND_B2_ENGINE : jet.airframe().hasLiftSystem() ? MonolithF35B.SND_ENGINE : MonolithF35B.SND_SU57_ENGINE;
            case BURNER -> MonolithF35B.SND_AB;
            case FAN -> MonolithF35B.SND_FAN;
            case COCKPIT -> MonolithF35B.SND_COCKPIT;
            case FAR -> own("jet_far");
            case GATLING_FAR -> own("gau8_far");
        };
    }

    private static boolean piston(AircraftEntity j) { return j instanceof JetEntity t && t.kind().sound >= JetKind.PISTON; }

    @Override protected boolean inside() { return jet == F35BClient.localJet && Minecraft.getInstance().options.getCameraType().isFirstPerson(); }
    @Override protected double way(double dx, double dy, double dz) {
        if (props) return 1; V3 f = jet.st.q.forward(); double c = f.x * dx + f.y * dy + f.z * dz;                 // 1: before its nose, -1: behind it
        return switch (layer) { case POWER -> 0.55 + 0.45 * Math.max(0, Math.min(1, 0.5 - c)); case BURNER, FAR -> 0.45 + 0.55 * Math.max(0, Math.min(1, 0.5 - c)); case IDLE -> 0.5 + 0.5 * Math.max(0, Math.min(1, 0.5 + c)); default -> 1; };
    }

    @Override
    protected void tick() {
        boolean inside = inside(); float n = jet.vis[AircraftEntity.N1], fan = jet.vis[AircraftEntity.FAN];
        float hull = inside ? 0.22f + 0.6f * jet.vis[AircraftEntity.CANOPY] : 1f;     // open canopy lets it in
        float power = Math.max(0, Math.min(1, (n - 0.16f) / 0.6f)), want, tone;
        switch (layer) {
            case IDLE -> { want = Math.min(1, n / 0.12f) * (1 - 0.7f * power) * (props ? 0f : 0.8f) * hull; tone = 0.6f + Math.min(1, n / 0.14f) * 0.4f + power * 0.5f; }
            case POWER -> { if (props) { want = Math.min(1, n / 0.10f) * (0.45f + 0.55f * power) * hull; tone = 0.52f + 0.62f * n; } else { want = power * hull; tone = 0.72f + 0.45f * n; } }
            case BURNER -> { want = jet.vis[AircraftEntity.AB] * hull; tone = 1f; }
            case FAN -> { want = fan * (inside ? 0.5f : 1f); tone = 0.55f + 0.5f * fan + 0.12f * n; }
            case GATLING, GATLING_FAR -> { want = jet.vis[AircraftEntity.GUNFIRE] > 0.5f ? (inside ? 0.8f : 1f) : 0; if (inside && layer == Layer.GATLING_FAR) want = 0; quick = want > 0 ? 1 : 0.6f; tone = 1f; }
            case FAR -> { want = inside ? 0 : 0.9f * power + 0.35f * jet.vis[AircraftEntity.AB]; tone = 0.82f + 0.25f * n; }
            default -> { want = inside ? (0.25f + 0.5f * n) * Math.min(1, n * 8) : 0; tone = 0.8f + 0.35f * n; }
        }
        says(want, tone);
    }
}
