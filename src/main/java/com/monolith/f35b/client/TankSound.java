package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.TankEntity;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

import static com.monolith.f35b.entity.TankEntity.*;

public class TankSound extends AbstractTickableSoundInstance {
    public enum Layer { ENGINE, TRACKS, TURRET }

    private final TankEntity t;
    private final Layer layer;

    public TankSound(TankEntity t, Layer layer) {
        super(layer == Layer.ENGINE ? MonolithF35B.SND_TANK_ENGINE : layer == Layer.TRACKS ? MonolithF35B.SND_TANK_TRACKS : MonolithF35B.SND_TANK_TURRET,
                SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        this.t = t; this.layer = layer;
        looping = true; delay = 0; volume = 0.001f;
        attenuation = SoundInstance.Attenuation.LINEAR;
        x = t.getX(); y = t.getY(); z = t.getZ();
    }

    @Override public boolean canStartSilent() { return true; }

    @Override
    public void tick() {
        if (t.isRemoved()) { stop(); return; }
        x = t.getX(); y = t.getY(); z = t.getZ();
        boolean inside = t == TankClient.tank && !t.outsideView;
        float[] v = t.vis;
        float want, tone;
        switch (layer) {
            case ENGINE -> { want = Math.min(1, v[RPM] * 4) * (0.45f + 0.55f * v[RPM]) * (inside ? 0.45f : 1f); tone = (t instanceof com.monolith.f35b.entity.FleetTank k ? (float) k.kind().tone : t instanceof com.monolith.f35b.entity.IfvEntity k ? (float) k.kind().tone() : t instanceof com.monolith.f35b.entity.BradleyEntity ? 0.80f : t instanceof com.monolith.f35b.entity.CenturionEntity ? 0.44f : t instanceof com.monolith.f35b.entity.RaskolEntity ? 0.50f : t instanceof com.monolith.f35b.entity.DestroyerEntity d ? (d.jagd() ? 0.46f : d.fv() ? 0.56f : 0.78f) : 0.62f) + 0.95f * v[RPM]; }
            case TRACKS -> { if (t.spec().wheeled || t instanceof com.monolith.f35b.entity.FleetTank k && k.kind().legs) { volume = 0; return; }
                float s = Math.max(Math.abs(v[SPEED_L]), Math.abs(v[SPEED_R]));
                want = Math.min(1, s / 9f) * (inside ? 0.5f : 0.9f); tone = 0.55f + Math.min(1.2f, s / 13f);
            }
            default -> {
                float d = Math.abs(t.vis(TURRET, 1) - t.vis(TURRET, 0)) * 20f;       // rad/s
                want = Math.min(1, d * 3f) * (inside ? 0.6f : 0.25f); tone = 0.75f + Math.min(0.6f, d * 0.8f);
            }
        }
        if (t instanceof com.monolith.f35b.entity.PrigovorEntity z) want *= 1 - 0.85f * (float) z.cloak;
        volume += (want - volume) * 0.25f;
        pitch += (Math.max(0.5f, Math.min(2f, tone)) - pitch) * 0.3f;
    }
}
