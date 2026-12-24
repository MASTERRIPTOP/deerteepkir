package com.monolith.f35b.item;

import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.function.Supplier;

/** Place an aircraft on the ground, pointing the way the player is facing. */
public class AircraftItem extends Item {
    private final Supplier<EntityType<? extends AircraftEntity>> type;

    public AircraftItem(Properties props, Supplier<EntityType<? extends AircraftEntity>> type) {
        super(props);
        this.type = type;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        if (level.isClientSide()) return InteractionResult.SUCCESS;

        BlockPos pos = ctx.getClickedPos().above();
        AircraftEntity jet = type.get().create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (jet == null) return InteractionResult.FAIL;

        float yaw = ctx.getPlayer() == null ? 0 : ctx.getPlayer().getYRot();
        jet.setPos(pos.getX() + 0.5, pos.getY() + jet.airframe().gearLeft.z + jet.airframe().wheelR, pos.getZ() + 0.5);
        jet.st.pos = new V3(jet.getX(), jet.getY(), jet.getZ());
        jet.st.q = Quat.fromYawPitchRoll(yaw, 0, 0);
        jet.st.gear = 1.0;
        jet.st.fuel = jet.airframe().fuelMax;
        jet.writeSynced();
        level.addFreshEntity(jet); com.monolith.f35b.suit.Livery.place(jet, ctx.getPlayer());

        if (ctx.getPlayer() == null || !ctx.getPlayer().hasInfiniteMaterials()) {
            ctx.getItemInHand().shrink(1);
        }
        return InteractionResult.SUCCESS;
    }
}
