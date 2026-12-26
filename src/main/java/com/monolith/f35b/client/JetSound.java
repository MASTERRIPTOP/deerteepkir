package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.AircraftEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** One looping layer. Outside and cockpit are different recordings, not one sound turned down. */
public class JetSound extends AbstractTickableSoundInstance {
    public enum Layer { IDLE, POWER, BURNER, FAN, COCKPIT, GATLING }

    private final AircraftEntity jet;
    private final Layer layer;

    public JetSound(AircraftEntity jet, Layer layer) {
        super(pick(jet, layer), SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        this.jet = jet; this.layer = layer;
        looping = true; delay = 0; volume = 0.001f;
        attenuation = SoundInstance.Attenuation.LINEAR;
        x = jet.getX(); y = jet.getY(); z = jet.getZ();
    }

    private static SoundEvent pick(AircraftEntity jet, Layer l) {
        return switch (l) {
            case IDLE -> MonolithF35B.SND_IDLE;
            case GATLING -> MonolithF35B.SND_GAU8;
            case POWER -> jet instanceof com.monolith.f35b.entity.JetEntity j ? new SoundEvent[]{MonolithF35B.SND_SU57_ENGINE, MonolithF35B.SND_A10_ENGINE, MonolithF35B.SND_B2_ENGINE, MonolithF35B.SND_ENGINE, MonolithF35B.SND_PISTON}[j.kind().sound] : jet.assetKey().equals("a10") ? MonolithF35B.SND_A10_ENGINE : jet.assetKey().equals("b2") ? MonolithF35B.SND_B2_ENGINE : jet.airframe().hasLiftSystem() ? MonolithF35B.SND_ENGINE : MonolithF35B.SND_SU57_ENGINE;
            case BURNER -> MonolithF35B.SND_AB;
            case FAN -> MonolithF35B.SND_FAN;
            case COCKPIT -> MonolithF35B.SND_COCKPIT;
        };
    }

    private static boolean piston(AircraftEntity j) { return j instanceof com.monolith.f35b.entity.JetEntity t && t.kind().sound == com.monolith.f35b.entity.JetKind.PISTON; }

    /** Without this the engine drops any loop that begins silent, and it never comes back. */
    @Override public boolean canStartSilent() { return true; }

    @Override
    public void tick() {
        if (jet.isRemoved()) { stop(); return; }
        x = jet.getX(); y = jet.getY(); z = jet.getZ();
        var mc = Minecraft.getInstance();
        boolean inside = jet == F35BClient.localJet && mc.options.getCameraType().isFirstPerson();
        float n = jet.vis[AircraftEntity.N1], fan = jet.vis[AircraftEntity.FAN];
        float hull = inside ? 0.22f + 0.6f * jet.vis[AircraftEntity.CANOPY] : 1f;     // open canopy lets it in
        float power = Math.max(0, Math.min(1, (n - 0.16f) / 0.6f));
        float want, tone;
        switch (layer) {
            case IDLE -> { want = Math.min(1, n / 0.12f) * (1 - 0.7f * power) * (piston(jet) ? 0f : 0.8f) * hull; tone = 0.6f + Math.min(1, n / 0.14f) * 0.4f + power * 0.5f; }
            case POWER -> { if (piston(jet)) { want = Math.min(1, n / 0.10f) * (0.45f + 0.55f * power) * hull; tone = 0.52f + 0.62f * n; } else { want = power * hull; tone = 0.72f + 0.45f * n; } }
            case BURNER -> { want = jet.vis[AircraftEntity.AB] * hull; tone = 1f; }
            case FAN -> { want = fan * (inside ? 0.5f : 1f); tone = 0.55f + 0.5f * fan + 0.12f * n; }
            case GATLING -> { volume = jet.vis[AircraftEntity.GUNFIRE] > 0.5f ? (inside ? 0.8f : 1f) : Math.max(0, volume - 0.5f); pitch = 1f; return; }
            default -> { want = inside ? (0.25f + 0.5f * n) * Math.min(1, n * 8) : 0; tone = 0.8f + 0.35f * n; }
        }
        volume += (want - volume) * 0.18f;                      // no clicks when the view changes
        pitch += (tone - pitch) * 0.25f;
    }
}
