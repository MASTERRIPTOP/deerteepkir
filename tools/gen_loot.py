#!/usr/bin/env python3
"""Writes the loot tables of the chests of the world: data/monolith_world/loot_table/chests/*.json.
Every table comes twice: with the things of the MONOLITH mod, and name_plain with the game's own only, for a server without the mod."""
import json, os
M = "monolith_f35b:"
T = {
 "vault": (9, 12, [("gold_ingot", 9, 12, 32), ("gold_block", 6, 2, 6), ("diamond", 8, 4, 12), ("emerald", 5, 4, 14), ("netherite_ingot", 4, 1, 3), ("diamond_block", 3, 1, 2), ("netherite_block", 1, 1, 1), ("enchanted_golden_apple", 3, 1, 2), ("totem_of_undying", 2, 1, 1),
    (M+"titanium_ingot", 9, 10, 30), (M+"tungsten_ingot", 9, 10, 30), (M+"aluminium_ingot", 7, 12, 32), (M+"part_engine", 7, 2, 5), (M+"part_gun", 7, 2, 5), (M+"part_rocket", 7, 3, 8), (M+"part_alloy", 8, 4, 10), (M+"part_board", 8, 4, 10),
    (M+"exo_cell", 5, 2, 5), (M+"plate_br5", 3, 1, 2), (M+"plate_br6", 4, 1, 2), (M+"plate_special", 2, 1, 1), (M+"inj_guard", 4, 2, 4), (M+"chip_3", 5, 2, 4), (M+"exo_heavy", 2, 1, 1), (M+"exo_assault", 2, 1, 1),
    (M+"suit_monolith", 2, 1, 1), (M+"suit_h_monolith", 2, 1, 1), (M+"suit_obelisk", 1, 1, 1), (M+"suit_h_obelisk", 1, 1, 1), (M+"mod_shield", 2, 1, 1), (M+"mod_jump", 2, 1, 1), (M+"mod_auto", 2, 1, 1), (M+"mod_thermal", 2, 1, 1)]),
 # under the old churches and the first maze of the Citadel: what the dead had on them and what was hidden there since
 "crypt": (5, 8, [("bone", 9, 2, 8), ("coal", 6, 4, 12), ("torch", 6, 6, 14), ("bread", 5, 2, 5), ("iron_ingot", 8, 4, 12), ("gold_ingot", 5, 2, 8), ("lapis_lazuli", 4, 4, 10), ("redstone", 4, 4, 12), ("experience_bottle", 5, 2, 6), ("golden_apple", 3, 1, 1), ("ender_pearl", 3, 1, 3), ("diamond", 2, 1, 2),
    (M+"bandage", 7, 2, 6), (M+"medkit", 4, 1, 2), (M+"inj_heal", 3, 1, 2), (M+"part_steel", 6, 2, 6), (M+"part_alloy", 4, 1, 4), (M+"part_board", 5, 1, 4), (M+"chip_1", 5, 1, 3), (M+"plate_br3", 3, 1, 1), (M+"grenade_frag", 4, 1, 3), (M+"grenade_flash", 3, 1, 2), (M+"inj_night", 3, 1, 2)]),
 # the third level and the second maze: few get here
 "crypt_deep": (7, 11, [("gold_ingot", 8, 6, 16), ("gold_block", 2, 1, 2), ("diamond", 7, 2, 6), ("emerald", 5, 2, 8), ("netherite_scrap", 3, 1, 2), ("experience_bottle", 5, 4, 12), ("golden_apple", 5, 1, 2), ("enchanted_golden_apple", 1, 1, 1), ("ender_pearl", 3, 2, 5),
    (M+"titanium_ingot", 7, 4, 12), (M+"tungsten_ingot", 7, 4, 12), (M+"part_engine", 5, 1, 2), (M+"part_gun", 5, 1, 2), (M+"part_rocket", 5, 1, 4), (M+"part_alloy", 6, 2, 6), (M+"part_board", 6, 2, 6), (M+"chip_2", 5, 1, 3), (M+"chip_3", 3, 1, 2),
    (M+"exo_cell", 4, 1, 2), (M+"exo_scout", 1, 1, 1), (M+"plate_br5", 3, 1, 1), (M+"plate_br6", 1, 1, 1), (M+"inj_guard", 4, 1, 2), (M+"inj_adren", 4, 1, 2), (M+"c4", 4, 1, 3), (M+"grenade_frag", 4, 2, 5), (M+"javelin_missile", 3, 1, 2), (M+"mod_battery", 1, 1, 1), (M+"mod_filter", 1, 1, 1)]),
 "command": (6, 9, [("diamond", 6, 1, 4), ("compass", 3, 1, 1), ("spyglass", 3, 1, 1), ("map", 3, 1, 2), ("golden_apple", 3, 1, 2), (M+"pda", 6, 1, 1), (M+"chip_2", 6, 1, 3), (M+"chip_3", 4, 1, 2), (M+"plate_br6", 3, 1, 1), (M+"exo_assault", 1, 1, 1), (M+"javelin", 2, 1, 1), (M+"inj_adren", 5, 1, 3), (M+"part_board", 6, 2, 6)]),
 "weapons": (4, 7, [("iron_ingot", 5, 4, 12), ("crossbow", 2, 1, 1), ("shield", 2, 1, 1), (M+"javelin", 3, 1, 1), (M+"javelin_missile", 6, 1, 3), (M+"igla", 3, 1, 1), (M+"igla_missile", 6, 1, 3), (M+"bulldog", 2, 1, 1), (M+"mortar82", 2, 1, 1), (M+"c4", 5, 1, 3), (M+"detonator", 3, 1, 1), (M+"ewgun", 2, 1, 1), (M+"plate_br3", 5, 1, 2), (M+"plate_br4", 3, 1, 2), (M+"part_gun", 4, 1, 2)]),
 "ammo": (4, 7, [("gunpowder", 10, 6, 20), ("arrow", 3, 8, 24), ("tnt", 2, 1, 3), ("iron_nugget", 5, 8, 30), (M+"javelin_missile", 5, 1, 2), (M+"igla_missile", 5, 1, 2), (M+"c4", 5, 1, 2), (M+"part_rocket", 5, 1, 3), (M+"part_steel", 6, 2, 6)]),
 "parts": (5, 8, [("iron_ingot", 8, 6, 18), ("copper_ingot", 6, 6, 18), ("redstone", 5, 6, 18), ("coal", 5, 6, 18), (M+"part_steel", 10, 3, 10), (M+"part_alloy", 7, 2, 6), (M+"part_board", 7, 2, 6), (M+"part_engine", 4, 1, 2), (M+"rubber", 7, 4, 12), (M+"tyre_road", 4, 1, 4), (M+"tyre_army", 3, 1, 4), (M+"repair_kit", 5, 1, 2), (M+"aluminium_ingot", 6, 4, 12), (M+"chip_1", 5, 1, 4)]),
 "fuel": (3, 6, [("coal", 6, 6, 18), ("bucket", 3, 1, 1), ("lava_bucket", 1, 1, 1), (M+"can_diesel", 10, 1, 3), (M+"can_gasoline", 10, 1, 3), (M+"can_kerosene", 6, 1, 3), (M+"can_empty", 8, 2, 6), (M+"can_oil", 5, 1, 4)]),
 "med": (4, 7, [("golden_apple", 2, 1, 1), ("apple", 6, 2, 6), ("glass_bottle", 4, 1, 4), ("honey_bottle", 3, 1, 2), (M+"bandage", 10, 2, 8), (M+"splint", 6, 1, 3), (M+"medkit", 5, 1, 2), (M+"saline", 5, 1, 2), (M+"tourniquet", 6, 1, 2), (M+"syringe_pain", 5, 1, 3), (M+"syringe_clot", 4, 1, 2), (M+"inj_heal", 4, 1, 2)]),
 "common": (3, 6, [("bread", 10, 2, 6), ("apple", 6, 1, 4), ("cooked_beef", 5, 1, 3), ("torch", 8, 4, 12), ("iron_ingot", 5, 1, 4), ("coal", 6, 2, 8), ("stick", 4, 2, 8), ("oak_planks", 5, 4, 12), ("string", 3, 1, 4), ("leather", 3, 1, 3), ("book", 2, 1, 2), ("water_bucket", 1, 1, 1), (M+"bandage", 6, 1, 3), (M+"can_empty", 3, 1, 2), (M+"rubber", 3, 1, 4), (M+"part_steel", 3, 1, 2)]),
 "bunker": (8, 11, [("gold_ingot", 8, 6, 16), ("diamond", 7, 2, 6), ("emerald", 5, 2, 8), ("netherite_scrap", 2, 1, 2), ("golden_apple", 4, 1, 3), (M+"titanium_ingot", 8, 6, 16), (M+"tungsten_ingot", 8, 6, 16), (M+"aluminium_ingot", 7, 8, 20),
    (M+"part_engine", 6, 1, 3), (M+"part_gun", 6, 1, 3), (M+"part_rocket", 6, 2, 5), (M+"part_alloy", 7, 2, 6), (M+"part_board", 7, 2, 6), (M+"part_steel", 8, 4, 12), (M+"exo_cell", 4, 1, 3), (M+"plate_br5", 3, 1, 2), (M+"plate_br6", 2, 1, 1),
    (M+"chip_2", 5, 1, 3), (M+"chip_3", 3, 1, 2), (M+"javelin", 2, 1, 1), (M+"javelin_missile", 4, 1, 3), (M+"igla", 2, 1, 1), (M+"c4", 4, 1, 3), (M+"inj_guard", 3, 1, 2), (M+"can_kerosene", 4, 1, 3), (M+"can_diesel", 5, 1, 3)]),
 "drop": (6, 9, [("bread", 6, 4, 10), ("cooked_beef", 6, 3, 8), ("golden_apple", 2, 1, 1), ("torch", 4, 8, 16), ("iron_ingot", 7, 6, 16), ("copper_ingot", 5, 6, 14), ("coal", 6, 8, 20), ("redstone", 4, 6, 14), ("gunpowder", 5, 6, 16), ("diamond", 2, 1, 2),
    (M+"bandage", 8, 3, 8), (M+"medkit", 5, 1, 2), (M+"tourniquet", 4, 1, 2), (M+"can_diesel", 8, 1, 3), (M+"can_gasoline", 7, 1, 3), (M+"can_empty", 4, 2, 4), (M+"part_steel", 8, 3, 8), (M+"part_board", 5, 1, 4), (M+"part_alloy", 4, 1, 3),
    (M+"repair_kit", 5, 1, 2), (M+"tyre_army", 3, 1, 2), (M+"javelin_missile", 2, 1, 1), (M+"c4", 3, 1, 2)]),
 # what an aircraft lets down on parachutes at the turn of the year
 "newyear": (6, 9, [("firework_rocket", 9, 6, 20), ("cake", 4, 1, 1), ("cookie", 5, 6, 16), ("golden_apple", 5, 1, 3), ("gold_ingot", 7, 4, 12), ("diamond", 5, 1, 4), ("emerald", 5, 2, 8), ("experience_bottle", 4, 4, 12), ("enchanted_golden_apple", 1, 1, 1), ("name_tag", 2, 1, 1), ("goat_horn", 1, 1, 1),
    (M+"hot_tea", 6, 1, 3), (M+"ration", 6, 2, 5), (M+"medkit", 5, 1, 2), (M+"repair_kit", 5, 1, 2), (M+"can_kerosene", 5, 1, 3), (M+"part_engine", 3, 1, 2), (M+"part_board", 5, 2, 5), (M+"chip_2", 4, 1, 2), (M+"chip_3", 2, 1, 1), (M+"plate_br5", 2, 1, 1),
    (M+"parachute", 3, 1, 1), (M+"headlamp", 3, 1, 1), (M+"grenade_smoke", 5, 2, 6), (M+"grenade_flash", 4, 1, 4), (M+"exo_scout", 1, 1, 1), (M+"suit_monolith", 1, 1, 1)]),
 # stores of shells: what the guns of an army fire (the tables of the MONOLITH mod since its 9.14, see ROUNDS below), and small rounds beside them
 "rounds": (1, 2, [("gunpowder", 8, 4, 14), ("iron_nugget", 4, 6, 20), ("copper_ingot", 5, 3, 9), (M+"part_steel", 5, 1, 4), (M+"part_rocket", 4, 1, 3)]),
 "food": (4, 7, [("bread", 10, 3, 8), ("baked_potato", 7, 3, 8), ("cooked_beef", 6, 2, 6), ("cooked_chicken", 6, 2, 6), ("carrot", 6, 3, 8), ("apple", 6, 2, 6), ("pumpkin_pie", 3, 1, 3), ("cookie", 4, 2, 8), ("honey_bottle", 2, 1, 2), ("wheat_seeds", 4, 2, 8)]),
}
# ---------------------------------------------------------------- the guns
# key: (rounds in the magazine, its ammunition, spare rounds from, to, what may be screwed on: the mod's own rules of what fits where)
GUN = {
 "pm": (12, "ammo_9x18", 12, 36, ["suppressor", "laser"]), "grach": (18, "ammo_9x19", 18, 45, ["suppressor", "reddot", "laser"]),
 "shotgun": (6, "ammo_12", 8, 20, ["reddot"]), "mp5": (30, "ammo_9x19", 30, 64, ["suppressor", "reddot", "foregrip", "fastmag"]), "vityaz": (30, "ammo_9x19", 30, 64, ["compensator", "reddot", "foregrip"]),
 "aks": (30, "ammo_545", 30, 64, ["compensator", "reddot", "foregrip"]),
 "ak12": (30, "ammo_545", 40, 64, ["compensator", "reddot", "foregrip", "extmag"]), "hk416": (30, "ammo_556", 40, 64, ["suppressor", "scope4", "foregrip", "fastmag"]),
 "val": (20, "ammo_9x39", 30, 60, ["reddot", "foregrip"]), "vss": (20, "ammo_9x39", 30, 60, ["foregrip", "extmag"]), "svd": (10, "ammo_762", 20, 40, ["suppressor", "foregrip"]),
 "pecheneg": (100, "ammo_762", 48, 64, ["compensator", "reddot", "foregrip"]), "barrett": (10, "ammo_127", 8, 16, ["foregrip"]), "gauss": (8, "gauss_battery", 6, 14, ["laser"]),
}
def stack(n, a=1, b=1, w=1, comp=None):
    f = [] if a == b == 1 else [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": a, "max": b}}]
    if comp: f.append({"function": "minecraft:set_components", "components": {M + k: v for k, v in comp.items()}})
    return {"type": "minecraft:item", "name": M + n, "weight": w, **({"functions": f} if f else {})}
def ref(n, w=1): return {"type": "minecraft:loot_table", "value": "monolith_world:" + n, "weight": w}
def nothing(w): return {"type": "minecraft:empty", "weight": w}
def pool(lo, hi, *entries): return {"rolls": lo if lo == hi else {"type": "minecraft:uniform", "min": lo, "max": hi}, "entries": list(entries)}
G = {}
for k, (mag, ammo, lo, hi, mods) in GUN.items():
    # with its rounds in it and a handful beside it: what is found fires at once. As it left the works; with one thing on it; with all of them
    G["guns/" + k] = [pool(1, 1, stack(k, w=6, comp={"gun_ammo": mag}), *[stack(k, w=1, comp={"gun_ammo": mag, "gun_mods": [m]}) for m in mods], stack(k, w=1, comp={"gun_ammo": mag, "gun_mods": mods})), pool(1, 1, stack(ammo, lo, hi))]
    # the ones of the vault: everything on them, in a paint one can brag about
    G["guns/fine_" + k] = [pool(1, 1, *[stack(k, w=w, comp={"gun_ammo": mag, "gun_mods": mods, "gun_skin": c}) for c, w in (("monolith", 4), ("gold", 3), ("damascus", 3), ("magma", 2), ("neon", 2), ("acid", 2), ("khokhloma", 1))]), pool(2, 2, stack(ammo, lo, hi))]
G["guns/low"] = [pool(1, 1, ref("guns/pm", 6), ref("guns/grach", 7), ref("guns/shotgun", 7), ref("guns/mp5", 7), ref("guns/vityaz", 7), ref("guns/aks", 9))]
G["guns/mid"] = [pool(1, 1, ref("guns/ak12", 9), ref("guns/hk416", 7), ref("guns/val", 5), ref("guns/vss", 4), ref("guns/svd", 5), ref("guns/pecheneg", 3))]
G["guns/top"] = [pool(1, 1, ref("guns/svd", 5), ref("guns/pecheneg", 6), ref("guns/barrett", 5), ref("guns/gauss", 2), ref("guns/fine_ak12", 3), ref("guns/fine_hk416", 3), ref("guns/fine_val", 2))]
G["guns/fine"] = [pool(1, 1, *[ref("guns/fine_" + k, w) for k, w in (("ak12", 6), ("hk416", 6), ("svd", 5), ("pecheneg", 5), ("barrett", 5), ("gauss", 3), ("val", 4))])]
G["ammo"] = [pool(1, 1, stack("ammo_545", 24, 60, 10), stack("ammo_556", 24, 60, 8), stack("ammo_9x19", 24, 60, 8), stack("ammo_9x18", 16, 40, 4), stack("ammo_12", 8, 24, 7), stack("ammo_762", 20, 50, 7), stack("ammo_9x39", 20, 40, 5), stack("ammo_127", 4, 10, 2), stack("gauss_battery", 2, 6, 1))]
G["mods"] = [pool(1, 1, *[stack("att_" + k, w=w) for k, w in (("reddot", 8), ("foregrip", 8), ("compensator", 7), ("suppressor", 6), ("laser", 6), ("fastmag", 5), ("extmag", 4), ("scope4", 4), ("thermal", 1))])]
G["paints"] = [pool(1, 1, *[stack("paint_" + k, w=w) for k, w in (("rust", 5), ("digital", 5), ("tiger", 5), ("frost", 5), ("khokhloma", 4), ("carbon", 4), ("damascus", 2), ("acid", 2), ("magma", 2), ("neon", 2), ("gold", 2), ("monolith", 1))])]
G["bombs"] = [pool(1, 1, stack("grenade_frag", 2, 4, 9), stack("grenade_smoke", 1, 3, 5), stack("grenade_flash", 1, 3, 6), stack("c4", 1, 2, 4), stack("vog25", 3, 8, 5), stack("vog25p", 2, 6, 3), stack("vg40tb", 1, 3, 2), stack("detonator", 1, 1, 2))]
# the heavy ones always with something to fire
G["heavy/javelin"] = [pool(1, 1, stack("javelin")), pool(1, 1, stack("javelin_missile", 1, 3))]
G["heavy/igla"] = [pool(1, 1, stack("igla")), pool(1, 1, stack("igla_missile", 1, 3))]
G["heavy/bulldog"] = [pool(1, 1, stack("bulldog")), pool(1, 1, stack("vog25", 6, 12)), pool(1, 1, stack("vog25p", 2, 6), stack("vg40tb", 1, 3), nothing(1))]
G["heavy"] = [pool(1, 1, ref("heavy/javelin", 5), ref("heavy/igla", 5), ref("heavy/bulldog", 5), stack("ewgun", w=2), stack("mortar82", w=2))]
# what each chest of the world gets besides its list above
MORE = {
 "weapons": [pool(1, 2, ref("guns/low", 9), ref("guns/mid", 8), ref("guns/top", 1)), pool(3, 4, ref("ammo")), pool(0, 2, ref("mods")), pool(1, 2, ref("bombs")), pool(1, 1, ref("heavy", 7), ref("paints", 4), nothing(9))],
 "ammo": [pool(4, 6, ref("ammo")), pool(2, 3, ref("bombs")), pool(1, 1, stack("javelin_missile", 1, 2, 4), stack("igla_missile", 1, 2, 4), nothing(5))],
 "command": [pool(1, 1, ref("guns/grach", 5), ref("guns/hk416", 3), ref("guns/val", 2), nothing(5)), pool(1, 2, ref("ammo")), pool(1, 1, ref("mods", 5), ref("paints", 4), nothing(3))],
 "bunker": [pool(1, 1, ref("guns/top")), pool(2, 3, ref("ammo")), pool(1, 2, ref("mods")), pool(1, 1, ref("paints")), pool(1, 2, ref("bombs")), pool(1, 1, ref("heavy", 3), nothing(2))],
 "vault": [pool(2, 2, ref("guns/fine")), pool(2, 2, ref("ammo")), pool(1, 2, ref("mods")), pool(1, 1, ref("paints")), pool(1, 1, ref("heavy"))],
 "drop": [pool(1, 1, ref("guns/low", 5), ref("guns/mid", 5), ref("guns/top", 1)), pool(2, 3, ref("ammo")), pool(1, 2, ref("bombs")), pool(1, 1, ref("mods", 3), nothing(2))],
 "crypt": [pool(1, 1, ref("guns/low", 2), nothing(8)), pool(1, 1, ref("ammo", 2), nothing(3)), pool(1, 1, ref("mods", 1), ref("bombs", 2), nothing(9))],
 "crypt_deep": [pool(1, 1, ref("guns/mid", 5), ref("guns/top", 2), nothing(8)), pool(1, 2, ref("ammo")), pool(1, 1, ref("mods", 3), ref("paints", 2), ref("bombs", 3), nothing(4))],
 "common": [pool(1, 1, stack("ammo_9x18", 6, 16, 2), stack("ammo_12", 4, 10, 2), nothing(18))],
}
# a store of shells for every army: its own table of the big mod, twice; a mod that has none yet gives nothing for it, and the chest still has its cartridges and bombs
ARMIES = ("ru", "us", "ua", "de", "gb", "fr", "cn", "il", "mono")
def shells(n): return {"type": "minecraft:loot_table", "value": M + "chests/" + n}
for a in ("",) + tuple("_" + x for x in ARMIES):
    if a: T["rounds" + a] = T["rounds"]
    MORE["rounds" + a] = [pool(1, 1, shells("rounds" + a)), pool(1, 1, shells("rounds" + a), nothing(1)), pool(1, 2, ref("ammo")), pool(0, 1, ref("bombs"))]
out = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "data", "monolith_world", "loot_table", "chests"); os.makedirs(out, exist_ok=True)
def table(lo, hi, items):
    return {"type": "minecraft:chest", "pools": [{"rolls": {"type": "minecraft:uniform", "min": lo, "max": hi}, "entries": [
        {"type": "minecraft:item", "name": n if ":" in n else "minecraft:" + n, "weight": w, "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": a, "max": b}}]} for n, w, a, b in items]}]}
COND = [{"condition": "fabric:registry_contains", "registry": "minecraft:item", "values": [M + "ak12"]}]
import shutil
for d in ("guns", "heavy"): os.makedirs(os.path.join(out, "..", d), exist_ok=True)
for name, pools in G.items(): json.dump({"type": "minecraft:chest", "pools": pools, "fabric:load_conditions": COND}, open(os.path.join(out, "..", name + ".json"), "w"), indent=1)
for name, (lo, hi, items) in T.items():
    t = table(lo, hi, items); t["pools"] += MORE.get(name, []); t["fabric:load_conditions"] = [{"condition": "fabric:all_mods_loaded", "values": ["monolith_f35b"]}]
    json.dump(t, open(os.path.join(out, name + ".json"), "w"), indent=1)
    json.dump(table(max(2, lo - 2), max(3, hi - 3), [i for i in items if not i[0].startswith(M)]), open(os.path.join(out, name + "_plain.json"), "w"), indent=1)
print(len(T) * 2, "tables of chests,", len(G), "of guns and what goes with them")
