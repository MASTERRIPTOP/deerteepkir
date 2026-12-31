package com.monolith.f35b.block;

import com.google.gson.Gson;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.os.OsServer;
import com.monolith.f35b.war.War;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Mines are dug in. A mine that lies on the ground is seen by everybody; with a shovel held on it for a few seconds it goes under, and what is left is a patch of turned soil the
 * colour of the ground. Whoever has put it there, his mates and his country see a small mark over it. The others need the detector: it sounds the quicker the nearer the mine is,
 * shows it from two steps, and in a crouching man's hands takes it out of the ground again.
 */
public final class Mines {
    private Mines() { }
    public static final Item DETECTOR = Registry.register(BuiltInRegistries.ITEM, MonolithF35B.id("mine_detector"), new Item(new Item.Properties().stacksTo(1).setId(ResourceKey.create(Registries.ITEM, MonolithF35B.id("mine_detector")))));
    /** What the ground is, for the patch over a mine: 0 it lies in the open. */
    public static final int OPEN = 0, GRASS = 1, DIRT = 2, SAND = 3, RED = 4, GRAVEL = 5, SNOW = 6, MUD = 7;
    /** What a soldier sees of it from so near. */
    public static final double SEEN = 2.4, HEARS = 8;
    private static final int DIG = 12, LIFT = 9, TAKE = 16;

    /** What it would be dug into here, OPEN where no shovel goes in. */
    public static int soil(BlockState s) {
        if (s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.MOSS_BLOCK)) return GRASS; if (s.is(Blocks.MUD) || s.is(Blocks.CLAY) || s.is(Blocks.SOUL_SAND) || s.is(Blocks.SOUL_SOIL) || s.is(Blocks.PACKED_MUD)) return MUD; if (s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.POWDER_SNOW)) return SNOW;
        if (s.is(Blocks.RED_SAND)) return RED; if (s.is(BlockTags.SAND)) return SAND; if (s.is(Blocks.GRAVEL)) return GRAVEL; if (s.is(BlockTags.DIRT) || s.is(Blocks.FARMLAND) || s.is(Blocks.DIRT_PATH)) return DIRT; return OPEN;
    }
    /** Whether this man's hands can reach a mine under the ground at all: who has nothing to find or dig it with does not even feel it. */
    public static boolean feels(Player p) { ItemStack a = p.getMainHandItem(); return a.is(DETECTOR) || a.is(ItemTags.SHOVELS) || p.getOffhandItem().is(DETECTOR); }

    // ------------------------------------------------------------------ whose they are
    private static final class Mark { String who = "", land = ""; long at; Set<String> found = new HashSet<>(); }
    private static final class Book { int form = 1; Map<Long, Mark> all = new HashMap<>(); }
    private static Book book = new Book(); private static boolean dirty; private static MinecraftServer server; private static final Gson GSON = new Gson(); private static final Map<UUID, Integer> TOLD = new HashMap<>();
    private static final class Work { BlockPos at; int kind, n; long last; } private static final Map<UUID, Work> WORK = new HashMap<>();
    private static Path file() { return server.getWorldPath(LevelResource.ROOT).resolve("monolith_mines.json"); }
    private static void save() { if (!dirty || server == null) return; try { Files.writeString(file(), GSON.toJson(book), StandardCharsets.UTF_8); dirty = false; } catch (Exception e) { System.err.println("[monolith_f35b] monolith_mines.json: " + e); } }

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(s -> { server = s; book = new Book(); dirty = false; TOLD.clear(); WORK.clear(); try { if (Files.isRegularFile(file())) { Book b = GSON.fromJson(Files.readString(file(), StandardCharsets.UTF_8), Book.class); if (b != null && b.all != null) book = b; } } catch (Exception e) { System.err.println("[monolith_f35b] monolith_mines.json: " + e); } });
        ServerLifecycleEvents.BEFORE_SAVE.register((s, f, g) -> save()); ServerLifecycleEvents.SERVER_STOPPED.register(s -> { save(); server = null; }); ServerTickEvents.END_SERVER_TICK.register(s -> { if (server != null && s.getTickCount() % 30 == 3) for (ServerPlayer p : s.getPlayerList().getPlayers()) tell(p); });
        ItemGroupEvents.modifyEntriesEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB, MonolithF35B.id("arsenal_life"))).register(e -> e.accept(DETECTOR)); UseBlockCallback.EVENT.register((p, l, hand, hit) -> use(p, l, hand, hit.getBlockPos(), hit.getDirection()));
    }
    static void laid(ServerLevel l, BlockPos p, LivingEntity by) { if (server == null || l != server.overworld() || !(by instanceof ServerPlayer q)) return; Mark m = new Mark(); m.who = q.getStringUUID(); m.land = War.landOf(m.who); m.at = System.currentTimeMillis(); book.all.put(p.asLong(), m); dirty = true; tell(q); }
    static void gone(ServerLevel l, BlockPos p) { if (server != null && l == server.overworld() && book.all.remove(p.asLong()) != null) dirty = true; }
    private static boolean ours(ServerPlayer p, Mark m) { String me = p.getStringUUID(); return m.who.equals(me) || m.found.contains(me) || !m.land.isEmpty() && m.land.equals(War.landOf(me)) || OsServer.mates(p, m.who); }
    /** The mines within sight of him that he may know of: x, y, z, 1 if somebody else laid it and he only found it. */
    private static void tell(ServerPlayer p) {
        List<Integer> l = new ArrayList<>(); if (server != null && p.level() == server.overworld() && !book.all.isEmpty()) for (var e : book.all.entrySet()) { BlockPos b = BlockPos.of(e.getKey()); if (Math.abs(b.getX() - p.getX()) > 72 || Math.abs(b.getZ() - p.getZ()) > 72 || Math.abs(b.getY() - p.getY()) > 40 || !ours(p, e.getValue())) continue; l.add(b.getX()); l.add(b.getY()); l.add(b.getZ()); l.add(e.getValue().who.equals(p.getStringUUID()) || !e.getValue().found.contains(p.getStringUUID()) ? 0 : 1); if (l.size() > 1600) break; }
        int h = l.hashCode(); if (TOLD.getOrDefault(p.getUUID(), 1) == h) return; TOLD.put(p.getUUID(), h); CompoundTag t = new CompoundTag(); t.putIntArray("a", l.stream().mapToInt(i -> i).toArray()); OsServer.tell(p, "mines", t);
    }
    /** Somebody has stood over it with the detector: he and his mates know it now. */
    public static void found(ServerPlayer p, BlockPos b) { if (server == null || p.level() != server.overworld() || p.distanceToSqr(b.getX() + 0.5, b.getY(), b.getZ() + 0.5) > 5 * 5 || !(p.level().getBlockState(b).getBlock() instanceof Army.Mine)) return; Mark m = book.all.computeIfAbsent(b.asLong(), k -> new Mark()); boolean one = m.found.add(p.getStringUUID()); for (ServerPlayer q : server.getPlayerList().getPlayers()) if (q != p && OsServer.mates(q, p.getStringUUID())) one |= m.found.add(q.getStringUUID()); if (one) { dirty = true; tell(p); } }

    // ------------------------------------------------------------------ hands
    private static InteractionResult use(Player p, Level l, InteractionHand hand, BlockPos at, Direction side) {
        BlockState s = l.getBlockState(at); if (!(s.getBlock() instanceof Army.Mine)) return build(p, l, hand, at.relative(side)); if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS; ItemStack in = p.getMainHandItem(); boolean shovel = in.is(ItemTags.SHOVELS), finder = in.is(DETECTOR); int lies = s.getValue(Army.Mine.SOIL), kind = shovel ? lies == OPEN ? 1 : 2 : finder ? 3 : 0; if (kind == 0) return InteractionResult.PASS;
        if (l.isClientSide()) return InteractionResult.SUCCESS; if (!(p instanceof ServerPlayer q) || !(l instanceof ServerLevel w)) return InteractionResult.SUCCESS; BlockState under = l.getBlockState(at.below()); int soil = soil(under); if (kind == 1 && soil == OPEN) { say(q, "В такой грунт не закопать: нужна земля, песок, гравий или снег", "It can not be dug in here: earth, sand, gravel or snow it has to be"); return InteractionResult.SUCCESS; }
        Work k = WORK.computeIfAbsent(p.getUUID(), u -> new Work()); long now = l.getGameTime(); if (!at.equals(k.at) || k.kind != kind || now - k.last > 14) { k.at = at.immutable(); k.kind = kind; k.n = 0; } if (now == k.last) return InteractionResult.SUCCESS; k.last = now; k.n++; int all = kind == 1 ? DIG : kind == 2 ? LIFT : TAKE; double x = at.getX() + 0.5, y = at.getY() + 0.1, z = at.getZ() + 0.5;
        if (kind < 3) { w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under), x, y, z, 7, 0.22, 0.05, 0.22, 0.06); l.playSound(null, at, k.n % 2 == 0 ? SoundEvents.SHOVEL_FLATTEN : under.getSoundType().getHitSound(), SoundSource.BLOCKS, 0.7f, 0.7f + 0.15f * l.random.nextFloat()); } else if (k.n % 3 == 1) l.playSound(null, at, SoundEvents.TRIPWIRE_CLICK_OFF, SoundSource.BLOCKS, 0.5f, 1.5f);
        int f = k.n * 10 / all; p.displayClientMessage(Component.literal((kind == 1 ? Mines.ru(q) ? "Закапываю мину  " : "Digging it in  " : kind == 2 ? Mines.ru(q) ? "Откапываю мину  " : "Digging it up  " : Mines.ru(q) ? "Снимаю мину  " : "Taking it out  ") + "■".repeat(Math.min(10, f)) + "□".repeat(Math.max(0, 10 - f))).withColor(kind == 3 && !p.isShiftKeyDown() ? 0xE8605A : 0xF0B04A), true); if (k.n < all) return InteractionResult.SUCCESS; WORK.remove(p.getUUID());
        switch (kind) {
            case 1 -> { l.setBlock(at, s.setValue(Army.Mine.SOIL, soil), 3); l.playSound(null, at, SoundEvents.SHOVEL_FLATTEN, SoundSource.BLOCKS, 1f, 0.6f); if (!p.hasInfiniteMaterials()) in.hurtAndBreak(1, p, hand); say(q, "Закопана. Видишь её ты и свои", "It is under. You and yours see it"); }
            case 2 -> { l.setBlock(at, s.setValue(Army.Mine.SOIL, OPEN), 3); say(q, "Мина снова на виду", "The mine lies in the open again"); }
            default -> { if (!p.isShiftKeyDown() && l.random.nextInt(100) < 40) { ((Army.Mine) s.getBlock()).bang(w, at); return InteractionResult.SUCCESS; } Item it = s.getBlock().asItem(); l.removeBlock(at, false); gone(w, at); ItemStack one = new ItemStack(it); if (!p.getInventory().add(one)) p.drop(one, false); l.playSound(null, at, SoundEvents.TRIPWIRE_DETACH, SoundSource.BLOCKS, 1f, 1.2f); say(q, p.isShiftKeyDown() ? "Мина снята" : "Повезло. Снимай мины присев: стоя рвётся почти каждая вторая", p.isShiftKeyDown() ? "The mine is out" : "Lucky. Crouch next time: standing, two in five go off"); }
        }
        return InteractionResult.SUCCESS;
    }
    /** A block set down on one that he does not know of: it goes off under it. */
    private static InteractionResult build(Player p, Level l, InteractionHand hand, BlockPos at) { if (server != null && l instanceof ServerLevel w && p instanceof ServerPlayer q && p.getItemInHand(hand).getItem() instanceof BlockItem && w.getBlockState(at).getBlock() instanceof Army.Mine m && w.getBlockState(at).getValue(Army.Mine.SOIL) != OPEN && !p.hasInfiniteMaterials()) { Mark k = l == server.overworld() ? book.all.get(at.asLong()) : null; if (k == null || !ours(q, k)) { m.bang(w, at); return InteractionResult.SUCCESS; } } return InteractionResult.PASS; }
    private static boolean ru(ServerPlayer p) { return com.monolith.f35b.os.Talk.tongue(p).equals("ru"); }
    private static void say(ServerPlayer p, String ru, String en) { p.displayClientMessage(Component.literal(Mines.ru(p) ? ru : en).withColor(0xF0B04A), true); }
    /** For the trials. */
    public static int known() { return book.all.size(); }
}
