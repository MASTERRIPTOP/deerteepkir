#!/usr/bin/env python3
"""Writes the loot tables of the chests of the world: data/monolith_world/loot_table/chests/*.json.
Every table comes twice: with the things of the MONOLITH mod, and name_plain with the game's own only, for a server without the mod."""
import json, os
M = "monolith_f35b:"
T = {
 "vault": (14, 20, [("gold_ingot", 9, 12, 32), ("gold_block", 6, 2, 6), ("diamond", 8, 4, 12), ("emerald", 5, 4, 14), ("netherite_ingot", 4, 1, 3), ("diamond_block", 3, 1, 2), ("netherite_block", 1, 1, 1), ("enchanted_golden_apple", 3, 1, 2), ("totem_of_undying", 2, 1, 1),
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
 "weapons": (4, 7, [("iron_ingot", 5, 4, 12), ("crossbow", 2, 1, 1), ("shield", 2, 1, 1), (M+"carbine", 7, 1, 1), (M+"javelin", 3, 1, 1), (M+"javelin_missile", 6, 1, 3), (M+"igla", 3, 1, 1), (M+"igla_missile", 6, 1, 3), (M+"bulldog", 2, 1, 1), (M+"mortar82", 2, 1, 1), (M+"c4", 5, 1, 3), (M+"detonator", 3, 1, 1), (M+"ewgun", 2, 1, 1), (M+"plate_br3", 5, 1, 2), (M+"plate_br4", 3, 1, 2), (M+"part_gun", 4, 1, 2)]),
 "ammo": (4, 7, [("gunpowder", 10, 6, 20), ("arrow", 3, 8, 24), ("tnt", 2, 1, 3), ("iron_nugget", 5, 8, 30), (M+"javelin_missile", 5, 1, 2), (M+"igla_missile", 5, 1, 2), (M+"c4", 5, 1, 2), (M+"part_rocket", 5, 1, 3), (M+"part_steel", 6, 2, 6)]),
 "parts": (5, 8, [("iron_ingot", 8, 6, 18), ("copper_ingot", 6, 6, 18), ("redstone", 5, 6, 18), ("coal", 5, 6, 18), (M+"part_steel", 10, 3, 10), (M+"part_alloy", 7, 2, 6), (M+"part_board", 7, 2, 6), (M+"part_engine", 4, 1, 2), (M+"rubber", 7, 4, 12), (M+"tyre_road", 4, 1, 4), (M+"tyre_army", 3, 1, 4), (M+"repair_kit", 5, 1, 2), (M+"aluminium_ingot", 6, 4, 12), (M+"chip_1", 5, 1, 4)]),
 "fuel": (3, 6, [("coal", 6, 6, 18), ("bucket", 3, 1, 1), ("lava_bucket", 1, 1, 1), (M+"can_diesel", 10, 1, 3), (M+"can_gasoline", 10, 1, 3), (M+"can_kerosene", 6, 1, 3), (M+"can_empty", 8, 2, 6), (M+"can_oil", 5, 1, 4)]),
 "med": (4, 7, [("golden_apple", 2, 1, 1), ("apple", 6, 2, 6), ("glass_bottle", 4, 1, 4), ("honey_bottle", 3, 1, 2), (M+"bandage", 10, 2, 8), (M+"splint", 6, 1, 3), (M+"medkit", 5, 1, 2), (M+"saline", 5, 1, 2), (M+"tourniquet", 6, 1, 2), (M+"syringe_pain", 5, 1, 3), (M+"syringe_clot", 4, 1, 2), (M+"inj_heal", 4, 1, 2)]),
 "common": (3, 6, [("bread", 10, 2, 6), ("apple", 6, 1, 4), ("cooked_beef", 5, 1, 3), ("torch", 8, 4, 12), ("iron_ingot", 5, 1, 4), ("coal", 6, 2, 8), ("stick", 4, 2, 8), ("oak_planks", 5, 4, 12), ("string", 3, 1, 4), ("leather", 3, 1, 3), ("book", 2, 1, 2), ("water_bucket", 1, 1, 1), (M+"bandage", 6, 1, 3), (M+"can_empty", 3, 1, 2), (M+"rubber", 3, 1, 4), (M+"part_steel", 3, 1, 2)]),
 "bunker": (8, 12, [("gold_ingot", 8, 6, 16), ("diamond", 7, 2, 6), ("emerald", 5, 2, 8), ("netherite_scrap", 2, 1, 2), ("golden_apple", 4, 1, 3), (M+"titanium_ingot", 8, 6, 16), (M+"tungsten_ingot", 8, 6, 16), (M+"aluminium_ingot", 7, 8, 20),
    (M+"part_engine", 6, 1, 3), (M+"part_gun", 6, 1, 3), (M+"part_rocket", 6, 2, 5), (M+"part_alloy", 7, 2, 6), (M+"part_board", 7, 2, 6), (M+"part_steel", 8, 4, 12), (M+"exo_cell", 4, 1, 3), (M+"plate_br5", 3, 1, 2), (M+"plate_br6", 2, 1, 1),
    (M+"chip_2", 5, 1, 3), (M+"chip_3", 3, 1, 2), (M+"javelin", 2, 1, 1), (M+"javelin_missile", 4, 1, 3), (M+"igla", 2, 1, 1), (M+"c4", 4, 1, 3), (M+"inj_guard", 3, 1, 2), (M+"can_kerosene", 4, 1, 3), (M+"can_diesel", 5, 1, 3)]),
 "drop": (6, 9, [("bread", 6, 4, 10), ("cooked_beef", 6, 3, 8), ("golden_apple", 2, 1, 1), ("torch", 4, 8, 16), ("iron_ingot", 7, 6, 16), ("copper_ingot", 5, 6, 14), ("coal", 6, 8, 20), ("redstone", 4, 6, 14), ("gunpowder", 5, 6, 16), ("diamond", 2, 1, 2),
    (M+"bandage", 8, 3, 8), (M+"medkit", 5, 1, 2), (M+"tourniquet", 4, 1, 2), (M+"can_diesel", 8, 1, 3), (M+"can_gasoline", 7, 1, 3), (M+"can_empty", 4, 2, 4), (M+"part_steel", 8, 3, 8), (M+"part_board", 5, 1, 4), (M+"part_alloy", 4, 1, 3),
    (M+"repair_kit", 5, 1, 2), (M+"tyre_army", 3, 1, 2), (M+"javelin_missile", 2, 1, 1), (M+"c4", 3, 1, 2)]),
 "food": (4, 7, [("bread", 10, 3, 8), ("baked_potato", 7, 3, 8), ("cooked_beef", 6, 2, 6), ("cooked_chicken", 6, 2, 6), ("carrot", 6, 3, 8), ("apple", 6, 2, 6), ("pumpkin_pie", 3, 1, 3), ("cookie", 4, 2, 8), ("honey_bottle", 2, 1, 2), ("wheat_seeds", 4, 2, 8)]),
}
out = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "data", "monolith_world", "loot_table", "chests"); os.makedirs(out, exist_ok=True)
def table(lo, hi, items):
    return {"type": "minecraft:chest", "pools": [{"rolls": {"type": "minecraft:uniform", "min": lo, "max": hi}, "entries": [
        {"type": "minecraft:item", "name": n if ":" in n else "minecraft:" + n, "weight": w, "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": a, "max": b}}]} for n, w, a, b in items]}]}
for name, (lo, hi, items) in T.items():
    t = table(lo, hi, items); t["fabric:load_conditions"] = [{"condition": "fabric:all_mods_loaded", "values": ["monolith_f35b"]}]
    json.dump(t, open(os.path.join(out, name + ".json"), "w"), indent=1)
    json.dump(table(max(2, lo - 2), max(3, hi - 3), [i for i in items if not i[0].startswith(M)]), open(os.path.join(out, name + "_plain.json"), "w"), indent=1)
print(len(T) * 2, "tables")
