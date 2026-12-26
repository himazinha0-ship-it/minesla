#!/usr/bin/env python3
"""Gera os biomas, as árvores e as tags de Nevária. Uso: python3 tools/gerar_reinos.py"""
from gerar_dados import ASSETS, DATA, MOD, write
from textos_reinos import texts

import json
import os

MC = "minecraft:"
ORES_STEP = ["ore_dirt", "ore_gravel", "ore_granite_upper", "ore_granite_lower", "ore_diorite_upper", "ore_diorite_lower", "ore_andesite_upper",
             "ore_andesite_lower", "ore_tuff", "ore_coal_upper", "ore_coal_lower", "ore_iron_upper", "ore_iron_middle", "ore_iron_small",
             "ore_gold", "ore_gold_lower", "ore_redstone", "ore_redstone_lower", "ore_diamond", "ore_diamond_medium", "ore_diamond_large",
             "ore_diamond_buried", "ore_lapis", "ore_lapis_buried", "ore_copper", "underwater_magma"]
DISKS = ["disk_sand", "disk_clay", "disk_gravel"]
VANILLA_MONSTERS = [("spider", 70, 2, 4), ("zombie", 60, 2, 4), ("skeleton", 80, 2, 4), ("creeper", 90, 2, 4), ("slime", 100, 4, 4),
                    ("enderman", 10, 1, 3), ("witch", 5, 1, 1), ("stray", 40, 2, 3)]
# nome: (temperatura, céu, grama, névoa, água, vegetação em ordem vanilla, pedras, bichos, hostis próprios)
BIOMES = {
    "boreal_grove": (-0.3, 0x86A8FF, 0x7FB28E, 0xC4DCF0, 0x3D57D6, ["patch_large_fern", "trees_taiga", "flower_default", "patch_grass_taiga_2",
                     "patch_berry_common"], [], ["moose", "giant_hare"], ["ice_wolf", "cave_bear"]),
    "crystal_tundra": (-0.6, 0xA8C8FF, 0x9CC8C0, 0xD4E8FF, 0x5C9CE8, [], [], ["musk_ox", "penguin"], ["frozen_zombie", "ice_spider"]),
    "hot_springs_vale": (-0.1, 0x9CB8E8, 0x88C07C, 0xDCE4E8, 0x48C8D0, ["trees_snowy", "flower_default", "patch_grass_badlands"], [],
                         ["musk_ox", "giant_hare", "moose"], ["cave_bear"]),
    "blue_taiga": (-0.4, 0x7C9CF8, 0x6CA8B8, 0xB4CCF4, 0x3850C8, ["patch_large_fern", MOD + "blue_spruces", "patch_grass_taiga_2", "patch_berry_rare"], [],
                   ["moose", "giant_hare"], ["ice_wolf", "ice_spider"]),
    "frozen_peaks": (-0.8, 0xB0C8FF, 0x90B8B0, 0xE0F0FF, 0x5C9CE8, [], [], ["musk_ox"], ["snow_troll", "ice_wolf"]),
    "frost_field": (-0.5, 0x9CC0FF, 0x98C8B8, 0xD8E8FC, 0x4878E0, ["patch_grass_badlands"], [], ["musk_ox", "penguin", "giant_hare"],
                    ["frozen_zombie", "ice_wolf"]),
    "frozen_marsh": (-0.4, 0x8CA4C8, 0x7C9C84, 0xB8C8D4, 0x587890, ["trees_snowy", "patch_dead_bush", "brown_mushroom_normal", "red_mushroom_normal"], [],
                     ["penguin", "moose"], ["frozen_zombie", "ice_spider"]),
    "ancestral_forest": (-0.2, 0x7C98E0, 0x5C9468, 0xACC4D8, 0x3D57D6, ["patch_large_fern", "trees_old_growth_spruce_taiga", "patch_grass_taiga",
                         "brown_mushroom_old_growth", "red_mushroom_old_growth"], ["forest_rock"], ["moose", "giant_hare"], ["cave_bear", "snow_troll"]),
    "city": (0.0, 0x92B0FF, 0x84BC98, 0xCCDFF2, 0x3D57D6, None, [], [], None),
}


# Os mobs só podem entrar nos biomas depois de registrados no código.
if os.environ.get("SEM_MOBS"):
    BIOMES = {name: (*entry[:7], [], []) for name, entry in BIOMES.items()}


def named(name):
    return name if ":" in name else MC + name


def spawner(kind, weight, low, high):
    return {"type": named(kind), "weight": weight, "minCount": low, "maxCount": high}


def biomes():
    for name, (temperature, sky, grass, fog, water, plants, rocks, animals, hostile) in BIOMES.items():
        city = plants is None
        ores = ORES_STEP + ([] if city else DISKS)
        steps = [[], [] if city else ["lake_lava_underground", "lake_lava_surface"], ["amethyst_geode"] if not city else [],
                 [] if city else ["monster_room", "monster_room_deep"], [], [], ores, [], [] if city else ["spring_water", "spring_lava"],
                 [] if city else ["glow_lichen", *plants], [] if city else ["freeze_top_layer"]]
        steps[2] += rocks
        spawners = {kind: [] for kind in ("monster", "creature", "ambient", "axolotls", "underground_water_creature", "water_creature",
                                          "water_ambient", "misc")}
        if not city:
            rare = {"snow_troll": (4, 1, 1), "cave_bear": (28, 1, 2), "ice_wolf": (60, 3, 5)}
            spawners["monster"] = [spawner(*entry) for entry in VANILLA_MONSTERS] + [
                spawner(MOD + mob, *rare.get(mob, (90, 2, 3))) for mob in hostile]
            spawners["creature"] = [spawner(MOD + mob, 14, 2, 4) for mob in animals] + [
                spawner("rabbit", 4, 2, 3), spawner("fox", 3, 2, 3), spawner("sheep", 4, 2, 4), spawner("wolf", 2, 2, 4)]
            spawners["ambient"] = [spawner("bat", 10, 8, 8)]
            spawners["underground_water_creature"] = [spawner("glow_squid", 10, 4, 6)]
        write({"has_precipitation": True, "temperature": temperature, "downfall": 0.6,
               "effects": {"sky_color": sky, "fog_color": fog, "water_color": water, "water_fog_color": 0x101830, "grass_color": grass,
                           "foliage_color": grass,
                           "mood_sound": {"sound": MC + "ambient.cave", "tick_delay": 6000, "block_search_extent": 8, "offset": 2.0}},
               "carvers": {} if city else {"air": [MC + "cave", MC + "cave_extra_underground", MC + "canyon"]},
               "features": [[named(feature) for feature in step] for step in steps], "spawners": spawners, "spawn_costs": {},
               "creature_spawn_probability": 0.12},
              f"minesla/worldgen/biome/nevaria_{name}.json")


def trees():
    write({"type": MC + "tree", "config": {
        "decorators": [], "dirt_provider": {"type": MC + "simple_state_provider", "state": {"Name": MC + "dirt"}},
        "foliage_placer": {"type": MC + "spruce_foliage_placer", "offset": {"type": MC + "uniform", "min_inclusive": 0, "max_inclusive": 2},
                           "radius": {"type": MC + "uniform", "min_inclusive": 2, "max_inclusive": 3},
                           "trunk_height": {"type": MC + "uniform", "min_inclusive": 1, "max_inclusive": 2}},
        "foliage_provider": {"type": MC + "simple_state_provider", "state": {"Name": MOD + "blue_spruce_leaves", "Properties": {
            "distance": "7", "persistent": "false", "waterlogged": "false"}}},
        "force_dirt": False, "ignore_vines": True,
        "minimum_size": {"type": MC + "two_layers_feature_size", "limit": 2, "lower_size": 0, "upper_size": 2},
        "trunk_placer": {"type": MC + "straight_trunk_placer", "base_height": 7, "height_rand_a": 3, "height_rand_b": 2},
        "trunk_provider": {"type": MC + "simple_state_provider", "state": {"Name": MC + "spruce_log", "Properties": {"axis": "y"}}}}},
          "minesla/worldgen/configured_feature/blue_spruce.json")
    write({"feature": MOD + "blue_spruce", "placement": [
        {"type": MC + "count", "count": 9}, {"type": MC + "in_square"},
        {"type": MC + "surface_water_depth_filter", "max_water_depth": 0}, {"type": MC + "heightmap", "heightmap": "OCEAN_FLOOR"},
        {"type": MC + "biome"},
        {"type": MC + "block_predicate_filter", "predicate": {"type": MC + "would_survive", "state": {"Name": MC + "spruce_sapling", "Properties": {
            "stage": "0"}}}}]},
          "minesla/worldgen/placed_feature/blue_spruces.json")
    write({"type": MC + "block", "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [
        {"type": MC + "alternatives", "children": [
            {"type": MC + "item", "name": MOD + "blue_spruce_leaves", "conditions": [{"condition": MC + "match_tool", "predicate": {
                "items": MC + "shears"}}]},
            {"type": MC + "item", "name": MC + "spruce_sapling", "conditions": [{"condition": MC + "random_chance", "chance": 0.05}]}]}]}]},
          "minesla/loot_table/blocks/blue_spruce_leaves.json")


def add_to_tag(path, *values):
    """Acrescenta sem apagar o que outros geradores já puseram."""
    target = DATA / path
    known = json.loads(target.read_text(encoding="utf-8"))["values"] if target.exists() else []
    write({"values": known + [value for value in values if value not in known]}, path)


def tags():
    wild = [f"{MOD}nevaria_{name}" for name in BIOMES if name != "city"]
    everything = wild + [MOD + "nevaria_city"]
    write({"values": wild}, "minesla/tags/worldgen/biome/nevaria.json")
    for name in ("is_overworld", "spawns_snow_foxes", "spawns_white_rabbits", "spawns_cold_variant_frogs"):
        add_to_tag(f"minecraft/tags/worldgen/biome/{name}.json", *(wild if name != "is_overworld" else everything))
    add_to_tag("minecraft/tags/worldgen/biome/is_taiga.json", *[MOD + "nevaria_" + name for name in ("boreal_grove", "blue_taiga", "ancestral_forest")])
    add_to_tag("minecraft/tags/worldgen/biome/is_mountain.json", MOD + "nevaria_frozen_peaks")
    add_to_tag("minecraft/tags/worldgen/biome/without_patrol_spawns.json", MOD + "nevaria_city")
    add_to_tag("minecraft/tags/worldgen/biome/without_zombie_sieges.json", MOD + "nevaria_city")
    add_to_tag("minecraft/tags/worldgen/biome/without_wandering_trader_spawns.json", MOD + "nevaria_city")
    for structure in ("mineshaft", "ruined_portal_standard", "trial_chambers"):
        add_to_tag(f"minecraft/tags/worldgen/biome/has_structure/{structure}.json", *wild)
    add_to_tag("minecraft/tags/worldgen/biome/has_structure/igloo.json", MOD + "nevaria_frost_field", MOD + "nevaria_crystal_tundra")
    add_to_tag("minecraft/tags/block/leaves.json", MOD + "blue_spruce_leaves")
    add_to_tag("minecraft/tags/block/mineable/hoe.json", MOD + "blue_spruce_leaves")


# Uma loja: o que vende e o que compra, em (item, quantidade, Coroas, trocas por dia[, país]).
SHOPS = {
    "weapons": ([(MOD + "frostfang", 1, 400, 1, "nevaria"), (MOD + "glacier_halberd", 1, 520, 1, "nevaria"), ("iron_sword", 1, 45, 3), ("bow", 1, 40, 2),
                 ("crossbow", 1, 60, 2), ("arrow", 16, 14, 16), ("shield", 1, 35, 2), (MOD + "mithril_sword", 1, 220, 1), (MOD + "mithril_battle_axe", 1, 240, 1)],
                [(MOD + "mithril_ingot", 1, 12, 32), (MOD + "orichalcum_ingot", 1, 30, 16), ("iron_ingot", 4, 6, 24)]),
    "armor": ([(MOD + f"nevaria_guard_{piece}", 1, price, 1, "nevaria") for piece, price in (("helmet", 240), ("chestplate", 400), ("leggings", 340), ("boots", 220))]
              + [("iron_helmet", 1, 50, 2), ("iron_chestplate", 1, 80, 2), ("iron_leggings", 1, 70, 2), ("iron_boots", 1, 45, 2)],
              [("iron_ingot", 4, 6, 24), ("leather", 4, 5, 32), (MOD + "mithril_ingot", 1, 12, 32)]),
    "tools": ([("iron_pickaxe", 1, 40, 2), ("iron_axe", 1, 40, 2), ("iron_shovel", 1, 25, 2), ("shears", 1, 18, 2), ("bucket", 1, 25, 4), ("torch", 16, 8, 32),
               ("ladder", 8, 6, 16), ("flint_and_steel", 1, 12, 2), (MOD + "mithril_pickaxe", 1, 200, 1)],
              [("coal", 8, 6, 24), ("redstone", 8, 8, 24), ("copper_ingot", 8, 7, 24)]),
    "food": ([(MOD + "northern_stew", 1, 8, 16, "nevaria"), (MOD + "hot_tea", 1, 6, 16, "nevaria"), ("cooked_beef", 2, 8, 24), ("cooked_salmon", 2, 6, 24), ("baked_potato", 4, 6, 24),
              ("golden_carrot", 2, 16, 12)],
             [("beef", 4, 5, 24), ("salmon", 4, 4, 24), ("potato", 8, 4, 32), ("carrot", 8, 4, 32)]),
    "bakery": ([(MOD + "honey_bread", 1, 7, 16, "nevaria"), ("bread", 2, 5, 32), ("cookie", 8, 6, 16), ("cake", 1, 25, 2), ("pumpkin_pie", 2, 9, 16)],
               [("wheat", 8, 5, 32), ("egg", 8, 4, 16), ("sugar", 8, 4, 16), ("honey_bottle", 1, 4, 16)]),
    "potions": ([("glass_bottle", 4, 5, 16), ("experience_bottle", 1, 15, 16), ("golden_apple", 1, 90, 3), ("milk_bucket", 1, 20, 4), ("fermented_spider_eye", 1, 10, 8)],
                [("nether_wart", 8, 10, 16), ("blaze_powder", 2, 8, 16), ("glowstone_dust", 8, 8, 16), ("ghast_tear", 1, 25, 8), ("spider_eye", 4, 4, 24)]),
    "magic": ([(MOD + "mana_crystal", 1, 20, 8), (MOD + "arcane_core", 1, 350, 1), (MOD + "apprentice_ice_staff", 1, 180, 1), ("book", 2, 8, 16), ("lapis_lazuli", 8, 14, 16),
               ("ender_pearl", 1, 20, 8)],
              [(MOD + "mana_crystal", 1, 8, 32), ("amethyst_shard", 4, 6, 24), ("ender_pearl", 1, 8, 16), ("lapis_lazuli", 8, 6, 24)]),
    "building": ([("stone_bricks", 32, 10, 32), ("calcite", 16, 10, 32), ("polished_diorite", 16, 8, 32), ("glass", 16, 10, 32), ("dark_prismarine", 16, 24, 16), ("lantern", 4, 10, 16),
                  ("white_terracotta", 16, 12, 16)],
                 [("spruce_log", 16, 8, 32), ("cobblestone", 64, 5, 16), ("clay_ball", 16, 6, 16), ("sand", 32, 5, 16)]),
    "farm": ([("wheat_seeds", 8, 4, 16), ("sweet_berries", 8, 5, 16), ("bone_meal", 8, 6, 24), ("spruce_sapling", 2, 4, 16), ("beehive", 1, 30, 2), ("lead", 1, 10, 4), ("hay_block", 4, 14, 8)],
             [("wheat", 8, 5, 32), ("potato", 8, 4, 32), ("beetroot", 8, 4, 32), ("wool", 4, 4, 0), ("sweet_berries", 16, 5, 24)]),
    "hunter": ([("leather", 4, 12, 16), ("arrow", 16, 14, 16), ("bow", 1, 40, 2), ("spyglass", 1, 35, 2), ("leather_boots", 1, 20, 2), ("campfire", 1, 8, 8)],
               [("leather", 4, 5, 32), ("rabbit_hide", 4, 4, 32), ("bone", 8, 5, 24), ("string", 8, 5, 24), ("rotten_flesh", 16, 4, 24), ("gunpowder", 4, 6, 24)]),
    "jewels": ([("emerald", 1, 14, 16), ("gold_ingot", 1, 12, 16), ("diamond", 1, 90, 3), ("amethyst_block", 2, 16, 8), ("name_tag", 1, 40, 2)],
               [("emerald", 1, 10, 32), ("gold_ingot", 1, 6, 32), ("diamond", 1, 40, 8), ("quartz", 16, 10, 16)]),
    "travel": ([(MOD + "traveler_atlas", 1, 60, 1), (MOD + "leather_backpack", 1, 120, 1), ("compass", 1, 20, 2), ("clock", 1, 25, 2), ("saddle", 1, 60, 1), ("lead", 1, 10, 4),
                ("spruce_boat", 1, 10, 2), ("white_bed", 1, 18, 2), ("torch", 16, 8, 32)],
               [("paper", 8, 6, 24), ("leather", 4, 5, 32), ("compass", 1, 8, 8)]),
}

# Missões de Nevária: rank, tipo e o resto como em QuestDef.
NEVARIA = "nevaria"
UNDEAD, SPIDER, WOLF, BEAR, TROLL, BANDIT = MOD + "frozen_zombie", MOD + "ice_spider", MOD + "ice_wolf", MOD + "cave_bear", MOD + "snow_troll", MOD + "bandit"


def foes(*pairs):
    return [{"entity": entity, "count": count} for entity, count in pairs]


QUESTS = {
    "furs": dict(rank="F", type="deliver", target=MC + "leather", count=8),
    "firewood": dict(rank="F", type="deliver", target=MC + "spruce_log", count=24),
    "berries": dict(rank="F", type="deliver", target=MC + "sweet_berries", count=16),
    "undead": dict(rank="F", type="hunt", target="#minecraft:undead", count=8),
    "spiders": dict(rank="F", type="hunt", target="#minesla:spiders", count=5),
    "parcel_shop": dict(rank="E", type="parcel", place="shop"),
    "letter_town": dict(rank="E", type="parcel", place="town", coins=160),
    "cook_stew": dict(rank="E", type="deliver", target=MOD + "northern_stew", count=3),
    "cook_bread": dict(rank="E", type="deliver", target=MOD + "honey_bread", count=6),
    "wolves": dict(rank="E", type="hunt", target=WOLF, count=6),
    "rescue": dict(rank="D", type="rescue", foes=foes((UNDEAD, 2), (WOLF, 2))),
    "camp": dict(rank="D", type="camp", foes=foes((BANDIT, 5))),
    "bears": dict(rank="D", type="hunt", target=BEAR, count=3),
    "mithril": dict(rank="D", type="deliver", target=MOD + "mithril_ingot", count=12),
    "treasure": dict(rank="C", type="treasure"),
    "dungeon": dict(rank="C", type="hunt", target="#minesla:overworld_bosses", count=1, coins=400, points=90),
    "troll": dict(rank="C", type="hunt", target=TROLL, count=1),
    "stronghold": dict(rank="C", type="camp", foes=foes((BANDIT, 10))),
    "trial_e": dict(rank="E", type="trial", minutes=5, foes=foes((UNDEAD, 6))),
    "trial_d": dict(rank="D", type="trial", minutes=5, foes=foes((BANDIT, 6))),
    "trial_c": dict(rank="C", type="trial", minutes=6, foes=foes((TROLL, 1), (WOLF, 3))),
}


def shops_and_quests():
    def lines(rows):
        return [{"item": named(item), "count": count, "price": price, "limit": limit, **({"country": rest[0]} if rest else {})}
                for item, count, price, limit, *rest in rows if limit]
    for kind, (sells, buys) in SHOPS.items():
        write({"sells": lines(sells), "buys": lines(buys)}, f"minesla/shops/{kind}.json")
    for name, quest in QUESTS.items():
        write({"country": NEVARIA, **quest}, f"minesla/guild_quests/{name}.json")
    write({"values": [MC + "spider", MC + "cave_spider", {"id": SPIDER, "required": False}]}, "minesla/tags/entity_type/spiders.json")
    write({"values": [MOD + "tomb_king", MOD + "corrupted_archmage"]}, "minesla/tags/entity_type/overworld_bosses.json")


def lang():
    for index, language in enumerate(("pt_br", "en_us")):
        path = ASSETS / f"lang/{language}.json"
        values = json.loads(path.read_text(encoding="utf-8"))
        values.update({key: value[index] for key, value in texts().items()})
        path.write_text(json.dumps(values, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    shops_and_quests()
    lang()
    biomes()
    trees()
    tags()
    print("Biomas de Nevária:", len(BIOMES) - 1)
