package com.monolith.world.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.monolith.world.Ward;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** What the staff do with their own hands is done, in a warded place too. */
@Mixin(ServerPlayerGameMode.class)
public abstract class WardHandMixin {
    @Shadow @Final protected ServerPlayer player;
    @WrapMethod(method = "destroyBlock") private boolean monolith_world$dig(BlockPos p, Operation<Boolean> o) { return Ward.trusted(player) ? Ward.work(() -> o.call(p)) : o.call(p); }
    @WrapMethod(method = "useItemOn") private InteractionResult monolith_world$build(ServerPlayer who, Level l, ItemStack i, InteractionHand h, BlockHitResult at, Operation<InteractionResult> o) { if (Ward.trusted(who)) return Ward.work(() -> o.call(who, l, i, h, at)); InteractionResult r = o.call(who, l, i, h, at); if (!r.consumesAction()) Ward.keeps(who, l, at.getBlockPos()); return r; }
    @WrapMethod(method = "useItem") private InteractionResult monolith_world$use(ServerPlayer who, Level l, ItemStack i, InteractionHand h, Operation<InteractionResult> o) { return Ward.trusted(who) ? Ward.work(() -> o.call(who, l, i, h)) : o.call(who, l, i, h); }
}
