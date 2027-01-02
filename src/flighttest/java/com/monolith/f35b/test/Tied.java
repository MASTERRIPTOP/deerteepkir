package com.monolith.f35b.test;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.act.Captive;
import com.monolith.f35b.client.HullClient;
import com.monolith.f35b.client.os.OsScreen;
import com.monolith.f35b.entity.Doors;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.PickupEntity;
import com.monolith.f35b.entity.Seats;
import com.monolith.f35b.entity.Timber;
import com.monolith.f35b.life.DragEntity;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.client.CameraType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/** A tied man does nothing of his own will: others put him in and take him out, and no key, word or journey helps him. And the kit, the blade and the trees that came with it. */
final class Tied {
    private static int seat(Autopilot a, int e, ServerPlayer p) { return a.srv(l -> l.getEntity(e) instanceof PickupEntity t && p.getVehicle() == t ? t.seatOf(p) : -9); }
    /** Where one stands at the door of a place, and the head of whoever sits there. */
    private static V3[] door(Autopilot a, int e, int i, double out) { return a.srv(l -> { Heavy h = (Heavy) l.getEntity(e); V3 s = Doors.place(h, i), c = new V3(h.self().getX(), h.self().getY(), h.self().getZ()), q = h.rigid().q.inv(s.sub(c)); double side = q.x < 0 ? -1 : 1; V3 w = c.add(h.rigid().q.rot(new V3(side * out, q.y, q.z))); return new V3[]{w, s}; }); }
    /** Somebody else uses the machine from where he stands. */
    private static void uses(Autopilot a, ServerPlayer p, int e, V3 from, V3 to) {
        a.srv(l -> { Mate.move(p, from.x, -60, from.z, 0); return 0; }); a.waitTicks(4);
        a.srv(l -> { Heavy h = (Heavy) l.getEntity(e); Vec3 eye = p.getEyePosition(); V3 look = new V3(to.x - eye.x, to.y - eye.y, to.z - eye.z).norm(); Vec3 at = h.self().position(); V3 in = h.rigid().q.inv(new V3(eye.x - at.x, eye.y - at.y, eye.z - at.z)); Doors.use(p, e, h.rigid().q.inv(look), in); return 0; }); a.waitTicks(10);
    }
    private static boolean led(Autopilot a, ServerPlayer by, ServerPlayer o) { return a.srv(l -> o.getVehicle() instanceof DragEntity d && d.puller() == by); }

    static void live(Trials a) {
        final int X = 238000; a.say("=== a tied man ==="); a.russian(); a.calm(); String me = a.get(m -> m.player.getGameProfile().name());
        a.each("another is tied: into the cabin, no way out of his own, pulled out at his door", () -> {
            double ox = X + .5, oz = .5; a.cmd("gamemode survival @a"); a.cmd("clear @a"); a.cmd("tp @a " + (X + 6) + " -60 8 135 10"); a.waitTicks(50); int e = Lids.car(a, "vega", ox, oz); a.waitTicks(20);
            ServerPlayer john = a.srv(l -> { ServerPlayer q = Mate.join(l, "John", ox + 4, -60, oz + 3, 0); q.setGameMode(GameType.SURVIVAL); return q; }); a.waitTicks(10);
            int free = Every.ask(a, "commands", "John").size(); a.srv(l -> { Captive.testBind(john, a.first(l), 1); return 0; }); a.waitTicks(4);
            // words
            List<String> none = Every.ask(a, "commands", "John"); a.check(free > 5 && none.isEmpty(), "a free man is answered (" + free + " lines), a tied one is not: " + none);
            a.check(a.srv(l -> Captive.refuses(john.createCommandSourceStack(), "/home") && Captive.refuses(john.createCommandSourceStack(), "tpa " + me) && Captive.refuses(john.createCommandSourceStack(), "minecraft:me hi") && !Captive.refuses(john.createCommandSourceStack(), "ransom") && !Captive.refuses(john.createCommandSourceStack(), "login secret")), "neither home nor to a friend; the ransom and the door of the server are left to him");
            a.check(a.srv(l -> !Captive.refuses(l.getServer().createCommandSourceStack(), "say hi") && !Captive.refuses(a.first(l).createCommandSourceStack(), "home")), "the server and the free are asked nothing"); a.waitTicks(5);
            // a journey asked for before
            double x0 = a.srv(l -> john.getX()); a.srv(l -> john.teleportTo(l, X + 900.5, -60, 40.5, Set.of(), 0, 0, false)); a.waitTicks(4); a.check(Math.abs(a.srv(l -> john.getX()) - x0) < 1, "a journey does not take him away"); a.waitTicks(5);
            a.cmd("tp John " + (X + 300) + " -60 40"); a.waitTicks(4); a.check(a.srv(l -> john.getX()) > X + 290, "the staff moves him"); a.srv(l -> { Mate.move(john, ox + 4, -60, oz + 3, 0); return 0; }); a.waitTicks(6);
            // on his feet he stays where he is
            a.check(a.srv(l -> john.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)) < 1e-6, "he does not walk away");
            // into the car
            a.at(ox + 4, -60, oz + 5, ox + 4, -58.6, oz + 3); a.run(m -> m.player.getAbilities().flying = false); a.waitTicks(4);
            for (int i = 0; i < 3 && !led(a, a.srv(a::first), john); i++) { a.srv(l -> UseEntityCallback.EVENT.invoker().interact(a.first(l), l, InteractionHand.MAIN_HAND, john, null)); a.waitTicks(16); }
            a.srv(l -> UseEntityCallback.EVENT.invoker().interact(a.first(l), l, InteractionHand.MAIN_HAND, l.getEntity(e), null)); a.waitTicks(10); int s = seat(a, e, john); a.check(s >= 1, "led to the car he is put inside: seat " + s);
            a.srv(l -> { john.setShiftKeyDown(true); return 0; }); a.waitTicks(40); a.check(seat(a, e, john) == s, "he crouches for two seconds and sits there still"); a.srv(l -> { john.setShiftKeyDown(false); return 0; });
            // at his door
            V3[] d = door(a, e, s, 2.1); a.at(d[0].x, -60, d[0].z, d[1].x, d[1].y, d[1].z); a.run(m -> m.player.getAbilities().flying = false); a.waitTicks(8);
            a.say("at his door: " + a.get(m -> String.valueOf(HullClient.act)) + " " + a.text(e)); a.check(a.get(m -> HullClient.act != null && HullClient.act.what() == Doors.PULL && HullClient.act.seat() == s), "a hand on his door means him"); a.shot("tied_1_door");
            a.press(o -> o.keyUse); a.waitTicks(14); a.check(led(a, a.srv(a::first), john) && a.srv(l -> a.first(l).getVehicle() == null), "one press: he is out, and I hold him by the arm"); a.view(CameraType.THIRD_PERSON_BACK); a.waitTicks(4); a.shot("tied_2_out"); a.view(CameraType.FIRST_PERSON);
            // back in; at the wheel's door one still gets in oneself
            a.srv(l -> UseEntityCallback.EVENT.invoker().interact(a.first(l), l, InteractionHand.MAIN_HAND, l.getEntity(e), null)); a.waitTicks(10); int s2 = seat(a, e, john); a.check(s2 >= 1, "in again: seat " + s2);
            V3[] w = door(a, e, 0, 2.1); a.at(w[0].x, -60, w[0].z, w[1].x, w[1].y, w[1].z); a.run(m -> m.player.getAbilities().flying = false); a.waitTicks(8); a.check(a.get(m -> HullClient.act != null && HullClient.act.what() == Doors.SEAT), "the driver's door is the driver's: " + a.get(m -> String.valueOf(HullClient.act)));
            // he leaves the game and comes back
            a.srv(l -> { Mate.leave(john); return 0; }); a.waitTicks(20); ServerPlayer again = a.srv(l -> { ServerPlayer q = Mate.join(l, "John", ox + 9, -60, oz + 9, 0); q.setGameMode(GameType.SURVIVAL); return q; }); a.waitTicks(40); int s3 = seat(a, e, again);
            a.check(a.srv(l -> Captive.kind(again)) == 1 && s3 >= 1, "he comes back and sits there again, tied: seat " + s3);
            // and free
            a.srv(l -> { Captive.testFree(again); return 0; }); a.waitTicks(6); a.srv(l -> { again.setShiftKeyDown(true); return 0; }); a.waitTicks(12); a.check(a.srv(l -> again.getVehicle() == null), "free, he gets out as everybody does"); a.srv(l -> { Mate.leave(again); return 0; });
        });
        a.each("myself: no key of mine helps", () -> {
            double ox = X + 60.5, oz = .5; a.cmd("gamemode survival @a"); a.cmd("clear @a"); a.cmd("tp @a " + (X + 66) + " -60 8 135 10"); a.waitTicks(50); int e = Lids.car(a, "vega", ox, oz); a.waitTicks(20);
            ServerPlayer john = a.srv(l -> { ServerPlayer q = Mate.join(l, "John", ox + 4, -60, oz + 3, 0); q.setGameMode(GameType.SURVIVAL); return q; }); a.waitTicks(10); a.cmd("item replace entity " + me + " hotbar.0 with minecraft:bread 5"); a.run(m -> m.player.getInventory().setSelectedSlot(0));
            a.srv(l -> { Captive.testBind(a.first(l), john, 2); return 0; }); a.waitTicks(10);
            Vec3 p0 = a.get(m -> m.player.position()); a.hold(o -> o.keyUp); a.hold(o -> o.keyJump); a.waitTicks(40); a.release(o -> o.keyUp); a.release(o -> o.keyJump); double went = a.get(m -> m.player.position().distanceTo(p0)); a.check(went < .2, "I stay where I stand: " + String.format(Locale.ROOT, "%.2f", went));
            a.press(o -> o.keyDrop); a.waitTicks(8); a.check(a.srv(l -> a.first(l).getInventory().countItem(Items.BREAD)) == 5 && a.get(m -> m.player.getInventory().countItem(Items.BREAD)) == 5, "nothing is thrown away, on either side");
            a.press(o -> o.keySwapOffhand); a.waitTicks(8); a.check(a.srv(l -> a.first(l).getOffhandItem().isEmpty()), "nothing goes into the other hand");
            a.press(o -> o.keyInventory); a.waitTicks(8); a.check(a.get(m -> m.screen == null), "no pockets: " + a.get(m -> String.valueOf(m.screen))); a.run(m -> OsScreen.open(true)); a.waitTicks(6); a.check(a.get(m -> m.screen == null), "no pocket computer"); a.shot("tied_3_hands");
            a.srv(l -> { ServerPlayer q = a.first(l); Seats.wish(q, l.getEntity(e), 1); return q.startRiding(l.getEntity(e), true, false); }); a.waitTicks(12); a.check(seat(a, e, a.srv(a::first)) == 1, "I am put beside the driver");
            a.hold(o -> o.keyShift); a.waitTicks(50); a.shot("tied_4_in"); a.release(o -> o.keyShift); a.waitTicks(4); a.check(seat(a, e, a.srv(a::first)) == 1 && a.get(m -> m.player.isPassenger()), "I crouch and stay in");
            a.run(m -> { ClientPlayNetworking.send(new ModNetwork.CrewSeat(e, 0)); ClientPlayNetworking.send(new ModNetwork.CrewSeat(e, -1)); ClientPlayNetworking.send(new ModNetwork.CrewSeat(e, 2)); }); a.waitTicks(10); a.check(seat(a, e, a.srv(a::first)) == 1, "no other seat, and not the wheel");
            V3[] d = door(a, e, 1, 2.1); uses(a, john, e, d[0], d[1]); a.check(led(a, john, a.srv(a::first)), "somebody at my door takes me out: " + a.srv(l -> String.valueOf(a.first(l).getVehicle())));
            a.srv(l -> { DragEntity.free(a.first(l)); return ((PickupEntity) l.getEntity(e)).stow(a.first(l)); }); a.waitTicks(12); a.check(a.srv(l -> ((PickupEntity) l.getEntity(e)).stowed() == a.first(l)), "I lie in the boot"); a.hold(o -> o.keyShift); a.waitTicks(50); a.release(o -> o.keyShift); a.waitTicks(4); a.check(a.srv(l -> ((PickupEntity) l.getEntity(e)).stowed() == a.first(l)), "and do not get out of it");
            a.srv(l -> { Mate.move(john, ox, -60, oz + 4.5, 180); return 0; }); a.waitTicks(4); a.srv(l -> { Captive.pull(john, a.first(l)); return 0; }); a.waitTicks(10); a.check(led(a, john, a.srv(a::first)), "pulled out of the boot, held by the arm");
            a.srv(l -> { Captive.letGo(a.first(l)); return 0; }); a.waitTicks(10); Vec3 p1 = a.get(m -> m.player.position()); a.look(ox + 20, -59, oz + 30); a.hold(o -> o.keyUp); a.waitTicks(30); a.release(o -> o.keyUp); a.check(a.get(m -> m.player.position().distanceTo(p1)) > 2 && a.srv(l -> Captive.kind(a.first(l))) == 0, "let go, I walk"); a.srv(l -> { Mate.leave(john); return 0; }); a.cmd("clear @a");
        });
        a.each("the kit mends all that is worn", () -> {
            a.cmd("gamemode survival @a"); a.cmd("clear @a"); a.cmd("tp @a " + (X + 120) + " -60 8 180 0"); a.waitTicks(30); EquipmentSlot[] at = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (String[] set : new String[][]{{"monolith_f35b:suit_h_ru", "monolith_f35b:suit_ru", "monolith_f35b:suit_l_ru", "monolith_f35b:suit_b_ru"}, {"minecraft:diamond_helmet", "minecraft:iron_chestplate", "minecraft:netherite_leggings", "minecraft:leather_boots"}}) {
                String have = a.srv(l -> { ServerPlayer p = a.first(l); StringBuilder b = new StringBuilder(); for (int i = 0; i < 4; i++) { ItemStack s = new ItemStack(BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(set[i]))); if (s.isDamageableItem()) s.setDamageValue(s.getMaxDamage() - 2); p.setItemSlot(at[i], s); b.append(s.getDamageValue()).append('/').append(s.getMaxDamage()).append(' '); } p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.getValue(MonolithF35B.id("plate_kit")), 3)); p.getInventory().setSelectedSlot(0); return b.toString(); });
                a.run(m -> m.player.getInventory().setSelectedSlot(0)); a.waitTicks(8); a.hold(o -> o.keyUse); a.waitTicks(56); a.release(o -> o.keyUse); a.waitTicks(6); a.shot("kit_" + set[1].replaceAll(".*:", ""));
                String now = a.srv(l -> { ServerPlayer p = a.first(l); StringBuilder b = new StringBuilder(); for (EquipmentSlot s : at) b.append(p.getItemBySlot(s).getDamageValue()).append('/').append(p.getItemBySlot(s).getMaxDamage()).append(' '); return b.toString(); });
                boolean all = a.srv(l -> { for (EquipmentSlot s : at) { ItemStack i = a.first(l).getItemBySlot(s); if (i.isDamageableItem() && i.getDamageValue() > i.getMaxDamage() / 2) return false; } return true; }); a.say("worn " + have + "-> " + now); a.check(all, "every piece is better by half: " + have + "-> " + now);
            }
            int left = a.srv(l -> a.first(l).getMainHandItem().getCount()); a.check(left == 2 || left == 1, "a kit for each time: " + left + " left");
        });
        a.each("the blade is four high, and a tree goes over as a whole", () -> {
            int x = X + 200; a.cmd("gamemode survival @a"); a.cmd("tp @a " + (x + 9) + " -58 6 130 12"); a.waitTicks(80); a.cmd("fill " + (x - 2) + " -60 -14 " + (x + 2) + " -57 -10 dirt"); a.cmd("fill " + (x - 3) + " -61 -40 " + (x + 3) + " -61 -16 grass_block"); a.cmd("place feature minecraft:oak " + x + " -60 -20"); a.cmd("place feature minecraft:spruce " + x + " -60 -30"); a.waitTicks(10);
            java.util.function.Supplier<Long> wood = () -> a.srv(l -> { long n = 0; for (var p : net.minecraft.core.BlockPos.betweenClosed(x - 8, -60, -42, x + 8, -40, -12)) { var s = l.getBlockState(p); if (s.is(net.minecraft.tags.BlockTags.LOGS) || s.is(net.minecraft.tags.BlockTags.LEAVES)) n++; } return n; }); long was = wood.get();
            int e = a.put("taran", x + .5, -60 + 1.25, .5, Autopilot.NORTH, V3.ZERO); a.waitTicks(20); a.sitIn(e); a.tap(com.monolith.f35b.client.KeyBinds.AFTERBURNER); a.waitTicks(30); int f0 = Timber.felled; a.view(CameraType.THIRD_PERSON_BACK); a.hold(o -> o.keyUp);
            int seen = 0; for (int i = 0; i < 260 && Timber.felled < f0 + 2; i++) { a.waitTicks(4); if (Timber.felled > f0 && seen < 4) { seen++; a.shot("tree_" + seen); } } a.waitTicks(40); a.release(o -> o.keyUp); a.waitTicks(20); a.shot("tree_after");
            long hump = a.srv(l -> { long n = 0; for (var p : net.minecraft.core.BlockPos.betweenClosed(x - 1, -60, -14, x + 1, -57, -10)) if (!l.getBlockState(p).isAir()) n++; return n; }); a.check(hump == 0, "a hump of four is gone to its top: " + hump);
            a.check(Timber.felled >= f0 + 2, "two trees went over: " + (Timber.felled - f0)); long now = wood.get(); a.check(was > 60 && now < 6, "nothing of them hangs in the air: " + was + " -> " + now);
            int logs = a.srv(l -> { var t = (PickupEntity) l.getEntity(e); int n = 0; for (int i = 0; i < t.body().getContainerSize(); i++) if (t.body().getItem(i).is(net.minecraft.tags.ItemTags.LOGS)) n += t.body().getItem(i).getCount(); return n; }); a.check(logs >= 8, "the wood is in the body: " + logs);
            a.check(a.srv(l -> { int n = 0; for (var q : l.getAllEntities()) if (q instanceof net.minecraft.world.entity.Display.BlockDisplay) n++; return n; }) == 0, "and no picture of them is left"); a.cmd("ride " + me + " dismount"); a.waitTicks(6);
            // a tank in a wood
            a.cmd("place feature minecraft:oak " + (x + 40) + " -60 -14"); a.cmd("place feature minecraft:birch " + (x + 41) + " -60 -24"); a.cmd("tp @a " + (x + 49) + " -58 6 130 12"); a.waitTicks(20); int t = a.put("t90m", x + 40.5, -58.8, .5, Autopilot.NORTH, V3.ZERO); a.waitTicks(20); a.srv(l -> a.first(l).startRiding(l.getEntity(t))); a.waitTicks(30); int f1 = Timber.felled; a.hold(o -> o.keyUp); for (int i = 0; i < 100 && Timber.felled < f1 + 1; i++) a.waitTicks(4); a.waitTicks(6); a.shot("tree_tank"); a.waitTicks(40); a.release(o -> o.keyUp); a.check(Timber.felled > f1, "a tank fells one too: " + (Timber.felled - f1)); a.cmd("ride " + me + " dismount");
            // how it goes over, seen from the side
            a.waitTicks(10); a.cmd("kill @e[type=!player]"); int X2 = x + 90; a.cmd("gamemode creative @a"); a.cmd("place feature minecraft:spruce " + X2 + " -60 -14"); a.cmd("place feature minecraft:oak " + (X2 + 9) + " -60 -14"); a.at(X2 + 4, -58, 3, X2 + 4, -56, -14); a.waitTicks(20); a.shot("fall_0");
            a.srv(l -> { Timber.fell(l, new net.minecraft.core.BlockPos(X2, -60, -14), new V3(1, 0, 0), 3, null, null); Timber.fell(l, new net.minecraft.core.BlockPos(X2 + 9, -60, -14), new V3(-.3, 0, 1).norm(), 3, null, null); return 0; }); for (int i = 1; i <= 6; i++) { a.waitTicks(5); a.shot("fall_" + i); } a.waitTicks(30); a.shot("fall_7");
        });
    }
}
