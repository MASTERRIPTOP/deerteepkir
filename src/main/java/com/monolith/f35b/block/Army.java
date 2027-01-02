package com.monolith.f35b.block;

import com.monolith.f35b.Fx;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.HeliEntity;
import com.monolith.f35b.entity.ShipEntity;
import com.monolith.f35b.entity.LunEntity;
import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;

/** Everything a base is built of. The list with its numbers and shapes comes from {@code army_blocks.txt}, which tools/gen_army_blocks.py writes together with the models. */
public final class Army {
    public static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    public static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    /** Blocks with see-through pictures: true when they are tinted glass, false when they only have holes. */
    public static final Map<Block, Boolean> CLEAR = new LinkedHashMap<>();
    /** Gives way to tracks and heavy wheels. */
    public static final TagKey<Block> CRUSH = TagKey.create(Registries.BLOCK, MonolithF35B.id("crushable"));
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT, POWERED = BlockStateProperties.POWERED;
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 24);
    private static final BlockSetType STEEL = new BlockSetType("monolith_bunker", true, false, false, BlockSetType.PressurePlateSensitivity.MOBS, SoundType.METAL,
            SoundEvents.IRON_DOOR_CLOSE, SoundEvents.IRON_DOOR_OPEN, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundEvents.IRON_TRAPDOOR_OPEN, SoundEvents.METAL_PRESSURE_PLATE_CLICK_OFF, SoundEvents.METAL_PRESSURE_PLATE_CLICK_ON, SoundEvents.STONE_BUTTON_CLICK_OFF, SoundEvents.STONE_BUTTON_CLICK_ON);
    public static BlockEntityType<Crate> CRATE;

    public static List<Item> all() { return new ArrayList<>(ITEMS.values()); }

    public static void init() {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(Army.class.getResourceAsStream("/data/monolith_f35b/army_blocks.txt"), StandardCharsets.UTF_8))) {
            for (String l; (l = r.readLine()) != null; ) if (!l.isBlank() && l.charAt(0) != '#') make(l.trim().split(" "));
        } catch (java.io.IOException e) { throw new IllegalStateException("the list of army blocks is not in the jar", e); }
        Searchlight.init();
        CRATE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, MonolithF35B.id("crate"), FabricBlockEntityTypeBuilder.create(Crate::new, BLOCKS.values().stream().filter(b -> b instanceof CrateBlock).toArray(Block[]::new)).build());
    }

    private static void make(String[] w) {
        String id = w[0], kind = w[1];
        int light = Integer.parseInt(w[5]);
        String clear = w[6], shape = w[7];
        SoundType sound = switch (w[4]) { case "metal" -> SoundType.METAL; case "sand" -> SoundType.SAND; case "gravel" -> SoundType.GRAVEL; case "wood" -> SoundType.WOOD; case "wool" -> SoundType.WOOL; case "glass" -> SoundType.GLASS; default -> SoundType.STONE; };
        BlockBehaviour.Properties p = BlockBehaviour.Properties.of().strength(Float.parseFloat(w[2]), Float.parseFloat(w[3])).sound(sound).setId(ResourceKey.create(Registries.BLOCK, MonolithF35B.id(id)));
        if (sound == SoundType.STONE || sound == SoundType.METAL) p.requiresCorrectToolForDrops();
        boolean lamp = kind.equals("lamp") || kind.startsWith("searchlight");
        if (light > 0) p.lightLevel(s -> lamp && !s.getValue(LIT) ? 0 : light);
        if (!shape.equals("-") || !clear.equals("-")) p.noOcclusion();
        VoxelShape s = shape.equals("-") ? Shapes.block() : shape(shape, 0);
        VoxelShape[] four = shape.equals("-") ? null : new VoxelShape[]{s, shape(shape, 1), shape(shape, 2), shape(shape, 3)};
        Function<BlockBehaviour.Properties, Block> f = switch (kind.split(":")[0]) {
            case "stairs" -> q -> new StairBlock(BLOCKS.get(kind.substring(7)).defaultBlockState(), q);
            case "slab" -> SlabBlock::new;
            case "wall" -> WallBlock::new;
            case "pane" -> IronBarsBlock::new;
            case "glass" -> TransparentBlock::new;
            case "door" -> q -> new DoorBlock(STEEL, q);
            case "hatch" -> q -> new TrapDoorBlock(STEEL, q);
            case "facing" -> q -> new Turned(q, four);
            case "facingwire" -> q -> new Wire(q, four);
            case "facingspikes" -> q -> new Spikes(q, four);
            case "lamp" -> q -> new Lamp(q, four);
            case "searchlight" -> q -> new Searchlight(q, four, kind.endsWith("big"));
            case "crate" -> q -> new CrateBlock(q, four);
            case "desk" -> q -> new com.monolith.f35b.os.OsBlocks.Desk(q, four);
            case "radioset" -> q -> new com.monolith.f35b.os.OsBlocks.SetBlock(q, four, false);
            case "tvset" -> q -> new com.monolith.f35b.os.OsBlocks.SetBlock(q, four, true);
            case "camera" -> q -> new com.monolith.f35b.os.OsBlocks.CamBlock(q, four);
            case "cameratripod" -> q -> new com.monolith.f35b.os.OsBlocks.Tripod(q, four);
            case "poster" -> q -> new com.monolith.f35b.os.Walls.Poster(q, four);
            case "gate" -> q -> new com.monolith.f35b.os.Walls.Gate(q, four);
            case "siren" -> q -> new Siren(q, four);
            case "standard" -> q -> new com.monolith.f35b.war.Standard(q, four);
            case "block" -> q -> new Shaped(q, s);
            case "net" -> q -> new Net(q, s);
            case "drum" -> q -> new Drum(q, s);
            case "mine" -> q -> new Mine(q, s, id.startsWith("at"));
            case "helipad" -> q -> new Helipad(q, s);
            default -> Block::new;
        };
        if (kind.equals("door") || kind.equals("hatch")) p.noOcclusion();
        if (kind.equals("mine") || kind.equals("facingspikes")) p.noCollision();
        Block b = Registry.register(BuiltInRegistries.BLOCK, MonolithF35B.id(id), f.apply(p));
        BLOCKS.put(id, b);
        if (!clear.equals("-")) CLEAR.put(b, clear.equals("translucent"));
        Item.Properties i = new Item.Properties().setId(ResourceKey.create(Registries.ITEM, MonolithF35B.id(id))).useBlockDescriptionPrefix();
        ITEMS.put(id, Registry.register(BuiltInRegistries.ITEM, MonolithF35B.id(id), kind.equals("door") ? new DoubleHighBlockItem(b, i) : new BlockItem(b, i)));
    }

    /** Boxes in sixteenths, drawn for a block that looks north, turned by so many quarters. */
    private static VoxelShape shape(String t, int quarters) {
        VoxelShape o = Shapes.empty();
        for (String part : t.split(";")) {
            String[] w = part.split(",");
            double[] v = new double[6];
            for (int i = 0; i < 6; i++) v[i] = Double.parseDouble(w[i]);
            for (int k = 0; k < quarters; k++) v = new double[]{16 - v[5], v[1], v[0], 16 - v[2], v[4], v[3]};
            o = Shapes.or(o, Block.box(v[0], v[1], v[2], v[3], v[4], v[5]));
        }
        return o.optimize();
    }
    private static int quarter(Direction d) { return switch (d) { case EAST -> 1; case SOUTH -> 2; case WEST -> 3; default -> 0; }; }

    // ------------------------------------------------------------------ plain shapes
    public static class Shaped extends Block {
        private final VoxelShape shape;
        public Shaped(Properties p, VoxelShape s) { super(p); shape = s; }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return shape; }
    }
    /** Looks at whoever put it down. */
    public static class Turned extends Block {
        private final VoxelShape[] shape;
        public Turned(Properties p, VoxelShape[] s) { super(p); shape = s; registerDefaultState(first(stateDefinition.any().setValue(FACING, Direction.NORTH))); }
        protected BlockState first(BlockState s) { return s; }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }
        @Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
        @Override protected BlockState mirror(BlockState s, Mirror m) { return s.rotate(m.getRotation(s.getValue(FACING))); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return shape == null ? Shapes.block() : shape[quarter(s.getValue(FACING))]; }
    }
    /** A coil of wire: slow and painful, nobody stands on it. */
    public static class Wire extends Turned {
        public Wire(Properties p, VoxelShape[] s) { super(p, s); }
        @Override protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.empty(); }
        @Override
        protected void entityInside(BlockState s, Level l, BlockPos p, Entity e, InsideBlockEffectApplier a, boolean b) {
            if (!(e instanceof LivingEntity v) || e.isPassenger()) return;
            Vec3 was = e.isClientAuthoritative() ? e.getKnownMovement() : e.oldPosition().subtract(e.position());
            e.makeStuckInBlock(s, new Vec3(0.22, 0.2, 0.22));
            if (l instanceof ServerLevel sl && was.horizontalDistanceSqr() > 1e-5) v.hurtServer(sl, sl.damageSources().cactus(), 1.5f);
        }
    }
    /** A strip of spikes on the road: tyres that roll over it are done, see entity/Wheels; whoever steps on it notices. */
    public static class Spikes extends Turned {
        public Spikes(Properties p, VoxelShape[] s) { super(p, s); }
        @Override protected boolean canSurvive(BlockState s, net.minecraft.world.level.LevelReader l, BlockPos p) { return l.getBlockState(p.below()).isFaceSturdy(l, p.below(), Direction.UP); }
        @Override
        protected BlockState updateShape(BlockState s, net.minecraft.world.level.LevelReader l, net.minecraft.world.level.ScheduledTickAccess t, BlockPos p, Direction d, BlockPos q, BlockState n, RandomSource r) {
            return d == Direction.DOWN && !canSurvive(s, l, p) ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState() : super.updateShape(s, l, t, p, d, q, n, r);
        }
        @Override
        protected void entityInside(BlockState s, Level l, BlockPos p, Entity e, InsideBlockEffectApplier a, boolean b) {
            if (!(e instanceof LivingEntity v) || e.isPassenger() || e.isShiftKeyDown() || e.getY() > p.getY() + 0.2) return;
            e.makeStuckInBlock(s, new Vec3(0.45, 1, 0.45));
            if (l instanceof ServerLevel sl) v.hurtServer(sl, sl.damageSources().cactus(), 2f);
        }
    }
    /** A net overhead: arrows and people go through, the sun does not see much. */
    public static class Net extends Shaped {
        public Net(Properties p, VoxelShape s) { super(p, s); }
        @Override protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.empty(); }
    }

    // ------------------------------------------------------------------ lamps and the siren
    public static class Lamp extends Turned {
        public Lamp(Properties p, VoxelShape[] s) { super(p, s); }
        @Override protected BlockState first(BlockState s) { return s.setValue(LIT, true); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, LIT); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { Direction d = c.getClickedFace(); return d.getAxis().isHorizontal() ? defaultBlockState().setValue(FACING, d) : super.getStateForPlacement(c); }
        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult h) {
            if (!l.isClientSide() && !Touch.held(who)) { l.setBlock(p, s.cycle(LIT), 3); l.playSound(null, p, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.4f, s.getValue(LIT) ? 0.8f : 1.1f); }
            return InteractionResult.SUCCESS;
        }
    }
    /** Wails for as long as it is switched on, by hand or by redstone. */
    public static class Siren extends Turned {
        public static final int LOOP = 160;
        public Siren(Properties p, VoxelShape[] s) { super(p, s); }
        @Override protected BlockState first(BlockState s) { return s.setValue(POWERED, false).setValue(LIT, false); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, POWERED, LIT); }
        /** LIT: it is wailing. POWERED: what the wire said last. */
        private void turn(Level l, BlockPos p, BlockState s, boolean on) {
            l.setBlock(p, s.setValue(LIT, on), 3);
            if (on && l instanceof ServerLevel sl) wail(sl, p);
        }
        /** Somebody else's switch: a command post that has it on its wire. */
        public static void set(ServerLevel l, BlockPos p, boolean on) { BlockState s = l.getBlockState(p); if (s.getBlock() instanceof Siren b && s.getValue(LIT) != on) b.turn(l, p, s, on); }
        private void wail(ServerLevel l, BlockPos p) { l.playSound(null, p.getX() + 0.5, p.getY() + 0.7, p.getZ() + 0.5, MonolithF35B.SND_AIRRAID, SoundSource.BLOCKS, 1f, 1f); l.scheduleTick(p, this, LOOP); }
        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult h) {
            if (!l.isClientSide() && !Touch.held(who)) { boolean on = !s.getValue(LIT); turn(l, p, s, on); l.playSound(null, p, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.5f, 0.9f); who.displayClientMessage(Component.translatable("hud.monolith_f35b.siren_" + (on ? "on" : "off")), true); }
            return InteractionResult.SUCCESS;
        }
        @Override
        protected void neighborChanged(BlockState s, Level l, BlockPos p, Block from, Orientation o, boolean moved) {
            boolean now = l.hasNeighborSignal(p);
            if (l.isClientSide() || now == s.getValue(POWERED)) return;
            s = s.setValue(POWERED, now);
            if (s.getValue(LIT) != now) turn(l, p, s, now); else l.setBlock(p, s, 2);
        }
        @Override protected void tick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) { if (s.getValue(LIT)) wail(l, p); }
    }

    // ------------------------------------------------------------------ crates
    public static class CrateBlock extends Turned implements EntityBlock {
        public CrateBlock(Properties p, VoxelShape[] s) { super(p, s); }
        @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new Crate(p, s); }
        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult h) {
            if (!l.isClientSide() && l.getBlockEntity(p) instanceof Crate c) who.openMenu(c);
            return InteractionResult.SUCCESS;
        }
        @Override protected boolean hasAnalogOutputSignal(BlockState s) { return true; }
        @Override protected int getAnalogOutputSignal(BlockState s, Level l, BlockPos p, Direction d) { return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(l.getBlockEntity(p)); }
        @Override protected void affectNeighborsAfterRemoval(BlockState s, ServerLevel l, BlockPos p, boolean moved) { Containers.updateNeighboursAfterDestroy(s, l, p); }
    }
    /** Twenty-seven places; the assembly shop finds them too. */
    public static class Crate extends RandomizableContainerBlockEntity {
        private NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
        public Crate(BlockPos p, BlockState s) { super(CRATE, p, s); }
        @Override public int getContainerSize() { return 27; }
        @Override protected NonNullList<ItemStack> getItems() { return items; }
        @Override protected void setItems(NonNullList<ItemStack> l) { items = l; }
        @Override protected Component getDefaultName() { return getBlockState().getBlock().getName(); }
        @Override protected AbstractContainerMenu createMenu(int id, Inventory inv) { return ChestMenu.threeRows(id, inv, this); }
        @Override public void startOpen(net.minecraft.world.entity.ContainerUser u) { noise(SoundEvents.BARREL_OPEN); }
        @Override public void stopOpen(net.minecraft.world.entity.ContainerUser u) { noise(SoundEvents.BARREL_CLOSE); }
        private void noise(net.minecraft.sounds.SoundEvent e) { if (level != null && !isRemoved()) level.playSound(null, worldPosition, e, SoundSource.BLOCKS, 0.5f, 0.85f + level.random.nextFloat() * 0.1f); }
        @Override protected void loadAdditional(ValueInput n) { super.loadAdditional(n); items = NonNullList.withSize(27, ItemStack.EMPTY); if (!tryLoadLootTable(n)) ContainerHelper.loadAllItems(n, items); }
        @Override protected void saveAdditional(ValueOutput o) { super.saveAdditional(o); if (!trySaveLootTable(o)) ContainerHelper.saveAllItems(o, items); }
    }

    // ------------------------------------------------------------------ things that go off
    /** A drum of fuel: a shot or a blast sets it off, and the next one after it. */
    public static class Drum extends Shaped {
        public Drum(Properties p, VoxelShape s) { super(p, s); }
        @Override protected void onExplosionHit(BlockState s, ServerLevel l, BlockPos p, Explosion x, BiConsumer<ItemStack, BlockPos> drop) { l.scheduleTick(p, this, 2 + l.random.nextInt(5)); }
        @Override protected void onProjectileHit(Level l, BlockState s, BlockHitResult h, Projectile e) { if (l instanceof ServerLevel sl) sl.scheduleTick(h.getBlockPos(), this, 1); }
        @Override
        protected void tick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) {
            l.removeBlock(p, false);
            l.explode(null, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 3.4f, true, Level.ExplosionInteraction.TNT);
            l.sendParticles(Fx.FLAME, p.getX() + 0.5, p.getY() + 0.8, p.getZ() + 0.5, 60, 0.7, 0.8, 0.7, 0.10);
            l.sendParticles(Fx.LARGE_SMOKE, p.getX() + 0.5, p.getY() + 1.2, p.getZ() + 0.5, 40, 0.8, 1.0, 0.8, 0.04);
        }
    }
    public static class Mine extends Shaped {
        /** Waits for something heavy; the small one is for boots. */
        public final boolean heavy;
        /** What it is dug into, see {@link Mines}: 0 it lies in the open. */
        public static final IntegerProperty SOIL = IntegerProperty.create("soil", 0, 7); private static final VoxelShape PATCH = Block.box(2, 0, 2, 14, 1, 14);
        public Mine(Properties p, VoxelShape s, boolean heavy) { super(p, s); this.heavy = heavy; registerDefaultState(stateDefinition.any().setValue(SOIL, 0)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(SOIL); }
        /** Under the ground it is felt by nobody but who holds a detector or a shovel. */
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(SOIL) == 0 ? super.getShape(s, l, p, c) : c instanceof net.minecraft.world.phys.shapes.EntityCollisionContext e && e.getEntity() instanceof Player q && Mines.feels(q) ? PATCH : Shapes.empty(); }
        @Override public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity by, ItemStack i) { super.setPlacedBy(l, p, s, by, i); if (l instanceof ServerLevel sl) Mines.laid(sl, p, by); }
        /** Whoever hacks at one that is dug in has it go off in his hands. */
        @Override public BlockState playerWillDestroy(Level l, BlockPos p, BlockState s, Player by) { if (l instanceof ServerLevel sl && s.getValue(SOIL) != 0 && !by.hasInfiniteMaterials()) bang(sl, p); return super.playerWillDestroy(l, p, s, by); }
        @Override protected void affectNeighborsAfterRemoval(BlockState s, ServerLevel l, BlockPos p, boolean moved) { if (!(l.getBlockState(p).getBlock() instanceof Mine)) Mines.gone(l, p); super.affectNeighborsAfterRemoval(s, l, p, moved); }
        @Override protected boolean canSurvive(BlockState s, net.minecraft.world.level.LevelReader l, BlockPos p) { return l.getBlockState(p.below()).isFaceSturdy(l, p.below(), Direction.UP); }
        @Override
        protected BlockState updateShape(BlockState s, net.minecraft.world.level.LevelReader l, net.minecraft.world.level.ScheduledTickAccess t, BlockPos p, Direction d, BlockPos q, BlockState n, RandomSource r) {
            return d == Direction.DOWN && !canSurvive(s, l, p) ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState() : super.updateShape(s, l, t, p, d, q, n, r);
        }
        @Override
        protected void entityInside(BlockState s, Level l, BlockPos p, Entity e, InsideBlockEffectApplier a, boolean b) {
            if (heavy || !(l instanceof ServerLevel sl) || !(e instanceof LivingEntity) || e.isSpectator() || e.isPassenger() || e instanceof Player q && q.getAbilities().invulnerable) return;
            if (e.getY() < p.getY() + 0.3 && Math.abs(e.getX() - p.getX() - 0.5) < 0.55 && Math.abs(e.getZ() - p.getZ() - 0.5) < 0.55) bang(sl, p);
        }
        @Override protected void onExplosionHit(BlockState s, ServerLevel l, BlockPos p, Explosion x, BiConsumer<ItemStack, BlockPos> drop) { l.scheduleTick(p, this, 1 + l.random.nextInt(3)); }
        @Override protected void tick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) { bang(l, p); }
        void bang(ServerLevel l, BlockPos p) {
            if (!l.getBlockState(p).is(this)) return;
            l.removeBlock(p, false);
            l.explode(null, p.getX() + 0.5, p.getY() + 0.2, p.getZ() + 0.5, heavy ? 3.6f : 1.3f, false, Level.ExplosionInteraction.NONE);
            l.sendParticles(Fx.LARGE_SMOKE, p.getX() + 0.5, p.getY() + 0.6, p.getZ() + 0.5, heavy ? 50 : 20, 0.5, 0.8, 0.5, 0.05);
        }
    }

    /** Server: does anything heavy that moves press on a mine? */
    public static void press(ServerLevel l, Heavy h) {
        Entity e = h.self();
        if (e instanceof ShipEntity || e instanceof LunEntity || e instanceof AircraftEntity a && !a.st.onGround || e instanceof HeliEntity c && !c.st.onGround) return;
        double yaw = Math.toRadians(e.getYRot()), fx = -Math.sin(yaw), fz = Math.cos(yaw);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int d = -3; d <= 3; d++) for (int s = -1; s <= 1; s++) {
            double x = e.getX() + fx * d - fz * s * 1.3, z = e.getZ() + fz * d + fx * s * 1.3;
            for (int y = 1; y >= -4; y--) {
                p.set((int) Math.floor(x), (int) Math.floor(e.getY()) + y, (int) Math.floor(z));
                if (!(l.getBlockState(p).getBlock() instanceof Mine m)) continue;
                m.bang(l, p.immutable());
                if (m.heavy) { h.harm(0.35); com.monolith.f35b.entity.Tracks.mine(l, e, new net.minecraft.world.phys.Vec3(x, e.getY(), z)); }
                return;
            }
        }
    }

    // ------------------------------------------------------------------ the helipad
    /** Five by five at one stroke; goes away in one piece too. */
    public static class Helipad extends Shaped {
        public Helipad(Properties p, VoxelShape s) { super(p.noLootTable(), s); registerDefaultState(stateDefinition.any().setValue(PART, 12)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(PART); }
        private static BlockPos at(BlockPos middle, int part) { return middle.offset(part % 5 - 2, 0, part / 5 - 2); }
        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            Level l = c.getLevel();
            for (int i = 0; i < 25; i++) if (!l.getBlockState(at(c.getClickedPos(), i)).canBeReplaced()) { if (c.getPlayer() != null && !l.isClientSide()) c.getPlayer().displayClientMessage(Component.translatable("hud.monolith_f35b.helipad_room"), true); return null; }
            return defaultBlockState();
        }
        @Override public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity who, ItemStack i) { if (!l.isClientSide()) for (int k = 0; k < 25; k++) if (k != 12) l.setBlock(at(p, k), s.setValue(PART, k), 2); }
        @Override public BlockState playerWillDestroy(Level l, BlockPos p, BlockState s, Player who) { if (l instanceof ServerLevel && !who.hasInfiniteMaterials()) popResource(l, p, new ItemStack(this)); return super.playerWillDestroy(l, p, s, who); }
        @Override
        protected void affectNeighborsAfterRemoval(BlockState s, ServerLevel l, BlockPos p, boolean moved) {
            int me = s.getValue(PART);
            BlockPos middle = p.offset(2 - me % 5, 0, 2 - me / 5);
            for (int k = 0; k < 25; k++) { BlockPos q = at(middle, k); BlockState o = l.getBlockState(q); if (k != me && o.is(this) && o.getValue(PART) == k) l.setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3); }
        }
    }
    private Army() { }
}
