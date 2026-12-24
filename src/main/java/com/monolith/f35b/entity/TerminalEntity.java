package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** The terminal unfolded on its stand, with the mast: reaches further than the one in the hand, and everybody can use it for his own drones. */
public class TerminalEntity extends Entity {
    public static Runnable clientOpen;

    public TerminalEntity(EntityType<? extends TerminalEntity> type, Level level) { super(type, level); blocksBuilding = true; }

    @Override
    public InteractionResult interact(Player p, InteractionHand hand) {
        if (p.isSecondaryUseActive()) { if (level() instanceof ServerLevel sl) pack(sl, p); return InteractionResult.SUCCESS; }
        if (level().isClientSide() && clientOpen != null) clientOpen.run();
        return InteractionResult.SUCCESS;
    }

    private void pack(ServerLevel sl, Player p) {
        discard();
        ItemStack s = new ItemStack(MonolithF35B.TERMINAL_ITEM);
        if (p == null || !p.getInventory().add(s)) spawnAtLocation(sl, s);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel sl && tickCount % 20 == 0 && level().getBlockState(blockPosition().below()).getCollisionShape(level(), blockPosition().below()).isEmpty()) pack(sl, null);
    }

    @Override
    public boolean hurtServer(ServerLevel sl, DamageSource source, float amount) {
        if (isRemoved()) return false;
        if (source.getDirectEntity() instanceof Player p) { if (p.hasInfiniteMaterials()) discard(); else pack(sl, p); return true; }
        if (amount < 8) return false;
        discard();
        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1, getZ(), 30, 0.3, 0.3, 0.3, 0.3);
        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 20, 0.3, 0.3, 0.3, 0.03);
        return true;
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { }
    @Override protected void readAdditionalSaveData(ValueInput n) { }
    @Override protected void addAdditionalSaveData(ValueOutput o) { }
    @Override public boolean isPickable() { return !isRemoved(); }
}
