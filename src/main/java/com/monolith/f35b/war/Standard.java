package com.monolith.f35b.war;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.block.Army;
import com.monolith.f35b.os.OsServer;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.Consumer;

/** The foot of the pole on which the flag of a region flies. Only the hours of war bring another flag up on it. */
public final class Standard extends Army.Turned implements EntityBlock {
    public static BlockEntityType<Mast> MAST;
    public static Consumer<Mast> clientTick = m -> { }, open = m -> { };
    public Standard(Properties p, VoxelShape[] s) { super(p, s); }
    public static void init() { MAST = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, MonolithF35B.id("mast"), FabricBlockEntityTypeBuilder.create(Mast::new, Army.BLOCKS.get("standard")).build()); }

    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new Mast(p, s); }
    @Override public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity who, ItemStack i) {
        if (!(l instanceof ServerLevel sl) || !(who instanceof ServerPlayer q)) return; String[] no = War.raise(q, sl, p); if (no == null) return;
        OsServer.note(q, no[0], no[1]); l.removeBlock(p, false); if (!q.hasInfiniteMaterials()) { ItemStack back = new ItemStack(this); if (!q.getInventory().add(back)) q.drop(back, false); }
    }
    @Override protected void affectNeighborsAfterRemoval(BlockState s, ServerLevel l, BlockPos p, boolean moved) { super.affectNeighborsAfterRemoval(s, l, p, moved); War.lowered(l, p); }
    @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult h) { if (l.isClientSide() && l.getBlockEntity(p) instanceof Mast m) open.accept(m); return InteractionResult.SUCCESS; }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) { return l.isClientSide() && t == MAST ? (w, p, st, e) -> clientTick.accept((Mast) e) : null; }

    public static final class Mast extends BlockEntity {
        /** Whose it is, who is taking it and how far he has come. */
        public String own = "", by = ""; public float prog;
        /** On the client: how high the flag is and how high it was, and whose. */
        public float lift = -1, liftOld = -1; public String shown = "";
        public Mast(BlockPos p, BlockState s) { super(MAST, p, s); }
        void fly(String o, String b, float p) { if (o.equals(own) && b.equals(by) && Math.abs(p - prog) < 0.004f && (p > 0) == (prog > 0)) return; own = o; by = b; prog = p; setChanged(); if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2); }
        @Override protected void loadAdditional(ValueInput n) { super.loadAdditional(n); own = n.getStringOr("own", ""); by = n.getStringOr("by", ""); prog = n.getFloatOr("prog", 0); }
        @Override protected void saveAdditional(ValueOutput o) { super.saveAdditional(o); o.putString("own", own); o.putString("by", by); o.putFloat("prog", prog); }
        @Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
        @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { return saveWithoutMetadata(r); }
    }
}
