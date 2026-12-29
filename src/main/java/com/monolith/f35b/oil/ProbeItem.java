package com.monolith.f35b.oil;

import com.monolith.f35b.MonolithF35B;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** The geologist's box: listens to the ground and tells where the oil is and which ores are near. */
public class ProbeItem extends Item {
    public ProbeItem(Properties p) { super(p); }

    @Override
    public InteractionResult use(Level level, Player p, InteractionHand hand) {
        if (!(level instanceof ServerLevel l)) return InteractionResult.SUCCESS;
        p.getCooldowns().addCooldown(p.getItemInHand(hand), 40);
        l.playSound(null, p.blockPosition(), MonolithF35B.SND_SERVO, SoundSource.PLAYERS, 0.6f, 1.8f);
        BlockPos at = p.blockPosition();
        Oil.Find f = Oil.seek(l, at, Oil.ROCK, 6, PlantEntity.REACH);
        MutableComponent m;
        if (f.below() > 0) m = Component.translatable("hud.monolith_f35b.probe_here", f.below());
        else if (f.near() != null) {
            int dx = f.near().getX() - at.getX(), dz = f.near().getZ() - at.getZ(), d = (int) Math.round(Math.hypot(dx, dz)), a = Math.floorMod((int) Math.round(Math.atan2(dx, -dz) / (Math.PI / 4)), 8);
            m = Component.translatable("hud.monolith_f35b.probe_far", d, Component.translatable("hud.monolith_f35b.side" + a), f.near().getX(), f.near().getZ());
        } else m = Component.translatable("hud.monolith_f35b.probe_none");
        p.displayClientMessage(m, true);
        p.displayClientMessage(m, false);
        int[] n = new int[3];
        String[] k = {"bauxite", "titanium", "tungsten"};
        for (int i = 0; i < 3; i++) n[i] = Oil.seek(l, at, Oil.BLOCKS.get(k[i] + "_ore"), 1, 16).all() + Oil.seek(l, at, Oil.BLOCKS.get("deepslate_" + k[i] + "_ore"), 1, 16).all();
        p.displayClientMessage(Component.translatable("hud.monolith_f35b.probe_ores", n[0], n[1], n[2]), false);
        Object[] more = new Object[Oil.MORE.length];
        for (int i = 0; i < more.length; i++) more[i] = Oil.seek(l, at, Oil.BLOCKS.get(Oil.MORE[i] + "_ore"), 1, 16).all() + Oil.seek(l, at, Oil.BLOCKS.get("deepslate_" + Oil.MORE[i] + "_ore"), 1, 16).all();
        p.displayClientMessage(Component.translatable("hud.monolith_f35b.probe_ores2", more), false);
        return InteractionResult.SUCCESS;
    }
}
