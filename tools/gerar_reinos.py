#!/usr/bin/env python3
"""Gera os biomas, as árvores e as tags de Nevária. Uso: python3 tools/gerar_reinos.py"""
from gerar_dados import DATA, MOD, write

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


if __name__ == "__main__":
    biomes()
    trees()
    tags()
    print("Biomas de Nevária:", len(BIOMES) - 1)
