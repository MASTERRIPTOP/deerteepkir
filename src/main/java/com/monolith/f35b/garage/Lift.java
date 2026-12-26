package com.monolith.f35b.garage;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.LiftEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The two posts of a car lift, three blocks each, and the kit that puts them up. What moves between them is a {@link LiftEntity}. */
public final class Lift {
    /** Towards the car. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static Block POST;
    public static Item KIT;
    /** From the middle to a post, in blocks. */
    public static final int SIDE = 2, HIGH = 3;

    private Lift() { }
    public static void init() {
        POST = Registry.register(BuiltInRegistries.BLOCK, MonolithF35B.id("lift_post"), new Post(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3, 8).sound(SoundType.METAL).noOcclusion().noLootTable()
                .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK).setId(ResourceKey.create(Registries.BLOCK, MonolithF35B.id("lift_post")))));
        ResourceKey<Item> k = ResourceKey.create(Registries.ITEM, MonolithF35B.id("car_lift"));
        KIT = Registry.register(BuiltInRegistries.ITEM, k, new Kit(new Item.Properties().setId(k).stacksTo(1)));
    }

    /** Where the posts of a lift stand: left and right of somebody who looks along the car. */
    public static BlockPos[] posts(BlockPos middle, Direction along) {
        BlockPos[] p = new BlockPos[2 * HIGH];
        for (int i = 0; i < p.length; i++) p[i] = middle.relative(along.getClockWise(), i < HIGH ? -SIDE : SIDE).above(i % HIGH);
        return p;
    }

    public static final class Post extends Block {
        private static final VoxelShape[] SHAPE = new VoxelShape[4];
        static { double[] v = {5.5, 0, 2.5, 10.5, 16, 8}; for (int i = 0; i < 4; i++) { SHAPE[i] = Block.box(v[0], v[1], v[2], v[3], v[4], v[5]); v = new double[]{16 - v[5], v[1], v[0], 16 - v[2], v[4], v[3]}; } }
        Post(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
        @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE[switch (s.getValue(FACING)) { case EAST -> 1; case SOUTH -> 2; case WEST -> 3; default -> 0; }]; }
        @Override protected boolean propagatesSkylightDown(BlockState s) { return true; }
        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult h) {
            if (who instanceof ServerPlayer q && l instanceof ServerLevel sl) { LiftEntity e = LiftEntity.at(sl, p); if (e != null) e.press(q); }
            return InteractionResult.SUCCESS;
        }
        @Override public BlockState playerWillDestroy(Level l, BlockPos p, BlockState s, Player who) { if (l instanceof ServerLevel sl && who.hasInfiniteMaterials()) { LiftEntity e = LiftEntity.at(sl, p); if (e != null) e.free = true; } return super.playerWillDestroy(l, p, s, who); }
        @Override protected void affectNeighborsAfterRemoval(BlockState s, ServerLevel l, BlockPos p, boolean moved) { LiftEntity e = LiftEntity.at(l, p); if (e != null) e.fold(l); super.affectNeighborsAfterRemoval(s, l, p, moved); }
    }

    public static final class Kit extends Item {
        Kit(Properties p) { super(p); }
        @Override
        public InteractionResult useOn(UseOnContext c) {
            Player p = c.getPlayer();
            if (p == null) return InteractionResult.PASS;
            if (!(c.getLevel() instanceof ServerLevel l)) return InteractionResult.SUCCESS;
            BlockPos at = c.getClickedPos().relative(c.getClickedFace()); Direction d = p.getDirection();
            boolean room = l.getBlockState(at.below()).isFaceSturdy(l, at.below(), Direction.UP);
            for (BlockPos q : posts(at, d)) room &= l.getBlockState(q).canBeReplaced() && l.isUnobstructed(POST.defaultBlockState(), q, CollisionContext.empty()) && l.mayInteract(p, q);
            for (int x = -1; x <= 1; x++) for (int y = 0; y < HIGH; y++) room &= l.getBlockState(at.relative(d.getClockWise(), x).above(y)).getCollisionShape(l, at).isEmpty();
            for (int i = -SIDE; i <= SIDE; i += 2 * SIDE) { BlockPos q = at.relative(d.getClockWise(), i).below(); room &= l.getBlockState(q).isFaceSturdy(l, q, Direction.UP); }
            if (!room) { p.displayClientMessage(Component.translatable("hud.monolith_f35b.carlift_room"), true); return InteractionResult.FAIL; }
            int i = 0;
            for (BlockPos q : posts(at, d)) l.setBlock(q, POST.defaultBlockState().setValue(FACING, i++ < HIGH ? d.getClockWise() : d.getCounterClockWise()), 3);
            LiftEntity e = new LiftEntity(MonolithF35B.CAR_LIFT, l); e.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5); e.setYRot(d.toYRot());
            l.addFreshEntity(e);
            l.playSound(null, at, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.7f, 0.8f);
            p.displayClientMessage(Component.translatable("hud.monolith_f35b.carlift_placed"), false);
            if (!p.hasInfiniteMaterials()) c.getItemInHand().shrink(1);
            return InteractionResult.SUCCESS;
        }
    }
}
