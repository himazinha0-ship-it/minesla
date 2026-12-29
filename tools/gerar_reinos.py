#!/usr/bin/env python3
"""Gera os biomas, as árvores, as lojas, as missões e as tags dos reinos. Uso: python3 tools/gerar_reinos.py"""
from gerar_dados import ASSETS, DATA, MOD, write
import aventureiros
import corte
import decoracao
import dungeons_missao
import fronteiras
import pais_cindaria
import pais_estelaria
import pais_solaria
import pais_trovalia
import pais_umbralia
from textos_reinos import texts

import importlib
import json
import os

MC = "minecraft:"
ORES_STEP = ["ore_dirt", "ore_gravel", "ore_granite_upper", "ore_granite_lower", "ore_diorite_upper", "ore_diorite_lower", "ore_andesite_upper",
             "ore_andesite_lower", "ore_tuff", "ore_coal_upper", "ore_coal_lower", "ore_iron_upper", "ore_iron_middle", "ore_iron_small",
             "ore_gold", "ore_gold_lower", "ore_redstone", "ore_redstone_lower", "ore_diamond", "ore_diamond_medium", "ore_diamond_large",
             "ore_diamond_buried", "ore_lapis", "ore_lapis_buried", "ore_copper", "underwater_magma"]
DISKS = ["disk_sand", "disk_clay", "disk_gravel"]
COMMON_MONSTERS = [("spider", 70, 2, 4), ("zombie", 60, 2, 4), ("skeleton", 80, 2, 4), ("creeper", 90, 2, 4), ("slime", 100, 4, 4),
                   ("enderman", 10, 1, 3), ("witch", 5, 1, 1)]
# O que nasce do jogo original em cada país: (hostis, animais).
VANILLA = {
    "nevaria": (COMMON_MONSTERS + [("stray", 40, 2, 3)], [("rabbit", 4, 2, 3), ("fox", 3, 2, 3), ("sheep", 4, 2, 4), ("wolf", 2, 2, 4)]),
    "trovalia": (COMMON_MONSTERS, [("cow", 5, 2, 4), ("sheep", 5, 2, 4), ("horse", 3, 2, 4), ("chicken", 4, 2, 4), ("wolf", 1, 2, 3)]),
    "solaria": ([entry for entry in COMMON_MONSTERS if entry[0] != "zombie"] + [("husk", 60, 2, 4)],
                [("rabbit", 4, 2, 3), ("chicken", 4, 2, 4), ("armadillo", 4, 2, 3), ("goat", 2, 1, 3), ("cow", 2, 2, 3)]),
    "umbralia": (COMMON_MONSTERS + [("witch", 12, 1, 1), ("bogged", 25, 1, 3)], [("sheep", 3, 2, 4), ("pig", 4, 2, 4), ("fox", 3, 1, 3), ("frog", 3, 2, 4), ("rabbit", 3, 2, 3)]),
}
# Clima de cada país: (cai chuva ou neve, umidade).
CLIMATE = {"nevaria": (True, 0.6), "trovalia": (True, 0.9), "solaria": (False, 0.0), "umbralia": (False, 0.7)}
# As plantas seguem sempre esta ordem, que é a do jogo. Dois biomas com ordens contrárias impedem o mundo de abrir.
PLANT_ORDER = [MOD + "copper_oaks", MOD + "ruby_trees", MOD + "whispering_pines", "trees_water", "dark_forest_vegetation", "flower_forest_flowers",
               "trees_mangrove", "mushroom_island_vegetation", "patch_large_fern", "patch_tall_grass", "trees_swamp", "trees_windswept_hills",
               "patch_sunflower", "trees_savanna", "flower_swamp", "trees_plains", "trees_birch_and_oak", "flower_warm", "flower_plains",
               "flower_default", "patch_grass_savanna", "patch_grass_plain", "patch_grass_badlands", "patch_grass_forest", "patch_grass_normal",
               "flower_meadow", "patch_dead_bush", "patch_waterlily", "brown_mushroom_swamp", "red_mushroom_swamp", "brown_mushroom_normal",
               "red_mushroom_normal", "patch_sugar_cane", "patch_sugar_cane_desert", "patch_sugar_cane_swamp", "patch_pumpkin",
               "patch_cactus_decorated", "vines", "patch_cactus_desert", "seagrass_swamp", "patch_melon_sparse"]
# nome: (temperatura, céu, grama, folhas, névoa, água, plantas, pedras). Os bichos vêm de nascimentos_<país>.py.
BIOMES = {"nevaria": {
    "boreal_grove": (-0.3, 0x86A8FF, 0x7FB28E, 0x7FB28E, 0xC4DCF0, 0x3D57D6, ["patch_large_fern", "trees_taiga", "flower_default", "patch_grass_taiga_2",
                     "patch_berry_common"], []),
    "crystal_tundra": (-0.6, 0xA8C8FF, 0x9CC8C0, 0x9CC8C0, 0xD4E8FF, 0x5C9CE8, [], []),
    "hot_springs_vale": (-0.1, 0x9CB8E8, 0x88C07C, 0x88C07C, 0xDCE4E8, 0x48C8D0, ["trees_snowy", "flower_default", "patch_grass_badlands"], []),
    "blue_taiga": (-0.4, 0x7C9CF8, 0x6CA8B8, 0x6CA8B8, 0xB4CCF4, 0x3850C8, ["patch_large_fern", MOD + "blue_spruces", "patch_grass_taiga_2",
                   "patch_berry_rare"], []),
    "frozen_peaks": (-0.8, 0xB0C8FF, 0x90B8B0, 0x90B8B0, 0xE0F0FF, 0x5C9CE8, [], []),
    "frost_field": (-0.5, 0x9CC0FF, 0x98C8B8, 0x98C8B8, 0xD8E8FC, 0x4878E0, ["patch_grass_badlands"], []),
    "frozen_marsh": (-0.4, 0x8CA4C8, 0x7C9C84, 0x7C9C84, 0xB8C8D4, 0x587890, ["trees_snowy", "patch_dead_bush", "brown_mushroom_normal",
                     "red_mushroom_normal"], []),
    "ancestral_forest": (-0.2, 0x7C98E0, 0x5C9468, 0x5C9468, 0xACC4D8, 0x3D57D6, ["patch_large_fern", "trees_old_growth_spruce_taiga", "patch_grass_taiga",
                         "brown_mushroom_old_growth", "red_mushroom_old_growth"], ["forest_rock"]),
    "city": (0.0, 0x92B0FF, 0x84BC98, 0x84BC98, 0xCCDFF2, 0x3D57D6, None, []),
}, "trovalia": {
    "thunder_fields": (0.7, 0x6E8CC8, 0x8CB85C, 0x7CA850, 0xAEBCCC, 0x3F66C4, ["patch_tall_grass", "trees_plains", "flower_plains", "patch_grass_plain"], []),
    "silver_plateau": (0.5, 0x86A0CC, 0x9CBCA0, 0x8CB08C, 0xC0CCD8, 0x5080C8, ["trees_windswept_hills", "patch_grass_badlands"], []),
    "wind_hills": (0.6, 0x7CA4E0, 0x86C468, 0x78B45C, 0xBCD0E4, 0x3F76D4, ["patch_tall_grass", "trees_windswept_hills", "flower_meadow", "patch_grass_plain"], []),
    "copper_woods": (0.7, 0x7894C8, 0xB0A850, 0xD07830, 0xC4BCAC, 0x4C74B0, [MOD + "copper_oaks", "flower_default", "patch_grass_forest", "patch_pumpkin"], []),
    "rain_vale": (0.7, 0x6484B4, 0x58B060, 0x4CA058, 0xA4B8C4, 0x3C88B8, ["trees_water", "patch_large_fern", "patch_tall_grass", "flower_default",
                  "patch_grass_forest", "patch_waterlily", "patch_sugar_cane"], []),
    "storm_cliffs": (0.4, 0x5C78A8, 0x7C9C78, 0x7C9C78, 0x98A4B4, 0x3F5CA0, ["patch_grass_badlands"], []),
    "high_prairie": (0.7, 0x7CA0E0, 0xB4C860, 0x98B850, 0xC4CCD4, 0x3F76D4, ["patch_tall_grass", "patch_sunflower", "flower_plains", "patch_grass_plain"], []),
    "lightning_grove": (0.6, 0x586C9C, 0x94A05C, 0x84A050, 0x9CA0B4, 0x4C5CA8, [MOD + "copper_oaks", "patch_grass_badlands", "patch_dead_bush"], []),
    "city": (0.7, 0x7090CC, 0x8CB85C, 0x7CA850, 0xB4C0D0, 0x3F66C4, None, []),
}, "solaria": {
    "ember_savanna": (2.0, 0x7CB0F0, 0xD0A850, 0xB89C40, 0xECD4A8, 0x3F9CC8, ["trees_savanna", "patch_grass_savanna"], []),
    "red_dunes": (2.0, 0x88ACE8, 0xC89850, 0xB88C48, 0xF0C498, 0x3F9CC8, ["patch_cactus_decorated"], []),
    "oasis": (1.6, 0x74C0F8, 0x74C848, 0x60C040, 0xF0E4B8, 0x30C8C8, ["patch_grass_savanna", "patch_sugar_cane_desert", "patch_melon_sparse"], []),
    "golden_canyon": (2.0, 0x90B4E8, 0xC8A050, 0xB09040, 0xF4D8A0, 0x4CA0B8, ["patch_dead_bush"], []),
    "wheat_fields": (1.2, 0x78B8F8, 0xD8C050, 0xB8B048, 0xF0E0B0, 0x3F8CD8, ["trees_savanna", "flower_warm", "patch_grass_plain"], []),
    "ruby_woods": (1.4, 0x84ACE8, 0xC47848, 0xC83028, 0xF0CCB0, 0x4090C0, [MOD + "ruby_trees", "flower_warm", "patch_grass_forest"], []),
    "glass_desert": (2.0, 0x8CC8FF, 0xD0C070, 0xB8B060, 0xFFF0CC, 0x40C0D8, ["patch_cactus_desert"], []),
    "palm_coast": (1.2, 0x70C4FF, 0x90C850, 0x68C040, 0xE8ECD0, 0x28C8D8, ["flower_warm", "patch_grass_savanna", "patch_sugar_cane"], []),
    "city": (1.6, 0x7CBCF8, 0x9CC050, 0x68B840, 0xF4E4C0, 0x30B8C8, None, []),
}, "umbralia": {
    "violet_woods": (0.6, 0x4C4480, 0x7C68A8, 0x8848B8, 0x6C5C8C, 0x5038A0, ["dark_forest_vegetation", "flower_default", "patch_grass_forest",
                     "brown_mushroom_normal", "red_mushroom_normal"], []),
    "mist_swamp": (0.7, 0x545878, 0x5C7060, 0x587058, 0x747C88, 0x40485C, ["trees_swamp", "flower_swamp", "patch_grass_normal", "patch_dead_bush",
                   "patch_waterlily", "brown_mushroom_swamp", "red_mushroom_swamp", "patch_sugar_cane_swamp", "seagrass_swamp"], []),
    "mushroom_grove": (0.7, 0x504C80, 0x6C7088, 0x7C5CA0, 0x78688C, 0x484098, ["mushroom_island_vegetation", "brown_mushroom_normal", "red_mushroom_normal"], []),
    "whispering_forest": (0.5, 0x444C70, 0x4C6460, 0x4C6460, 0x5C6478, 0x3C4878, [MOD + "whispering_pines", "patch_large_fern", "patch_grass_forest",
                          "brown_mushroom_normal"], []),
    "lantern_vale": (0.6, 0x4C4C90, 0x5C8078, 0x6058A8, 0x6C6494, 0x4848B0, ["flower_default", "patch_grass_forest"], []),
    "black_marsh": (0.7, 0x3C4058, 0x48504C, 0x485048, 0x50545C, 0x1C2028, ["trees_mangrove", "patch_grass_normal", "patch_dead_bush", "patch_waterlily",
                    "brown_mushroom_swamp"], []),
    "willow_hills": (0.6, 0x545C94, 0x60809C, 0x5C7CB0, 0x787C98, 0x4454A0, ["flower_meadow", "patch_grass_plain"], []),
    "night_garden": (0.6, 0x483C80, 0x5C60A0, 0x9050B8, 0x6C5890, 0x5840B8, ["patch_tall_grass", "patch_grass_plain"], []),
    "city": (0.6, 0x4C4884, 0x5C6C84, 0x7C50A8, 0x6C6088, 0x483C90, None, []),
}}


def named(name):
    return name if ":" in name else MC + name


def spawner(kind, weight, low, high):
    return {"type": named(kind), "weight": weight, "minCount": low, "maxCount": high}


def wildlife(country):
    """Os bichos de cada bioma do país. Só podem entrar depois de registrados no código."""
    try:
        return {} if os.environ.get("SEM_MOBS") else importlib.import_module("nascimentos_" + country).SPAWNS
    except ModuleNotFoundError:
        return {}


def biomes():
    for country, entries in BIOMES.items():
        born = wildlife(country)
        for name, entry in entries.items():
            biome(country, name, *born.get(name, ([], [])), *entry)


def biome(country, name, animals, hostile, temperature, sky, grass, leaves, fog, water, plants, rocks):
    city = plants is None
    plants = plants or []
    if country != "nevaria":
        plants = sorted(plants, key=PLANT_ORDER.index)
    ores = ORES_STEP + ([] if city else DISKS)
    steps = [[], [] if city else ["lake_lava_underground", "lake_lava_surface"], ["amethyst_geode"] if not city else [],
             [] if city else ["monster_room", "monster_room_deep"], [], [], ores, [], [] if city else ["spring_water", "spring_lava"],
             [] if city else ["glow_lichen", *plants], [] if city else ["freeze_top_layer"]]
    steps[2] += rocks
    spawners = {kind: [] for kind in ("monster", "creature", "ambient", "axolotls", "underground_water_creature", "water_creature",
                                      "water_ambient", "misc")}
    if not city:
        monsters, creatures = VANILLA[country]
        spawners["monster"] = [spawner(*entry) for entry in monsters] + [spawner(MOD + mob, *rest) for mob, *rest in hostile]
        spawners["creature"] = [spawner(MOD + mob, *rest) for mob, *rest in animals] + [spawner(*entry) for entry in creatures]
        spawners["ambient"] = [spawner("bat", 10, 8, 8)]
        spawners["underground_water_creature"] = [spawner("glow_squid", 10, 4, 6)]
    rain, wet = CLIMATE[country]
    write({"has_precipitation": rain, "temperature": temperature, "downfall": wet,
           "effects": {"sky_color": sky, "fog_color": fog, "water_color": water, "water_fog_color": 0x101830, "grass_color": grass,
                       "foliage_color": leaves,
                       "mood_sound": {"sound": MC + "ambient.cave", "tick_delay": 6000, "block_search_extent": 8, "offset": 2.0}},
           "carvers": {} if city else {"air": [MC + "cave", MC + "cave_extra_underground", MC + "canyon"]},
           "features": [[named(feature) for feature in step] for step in steps], "spawners": spawners, "spawn_costs": {},
           "creature_spawn_probability": 0.12},
          f"minesla/worldgen/biome/{country}_{name}.json")


def lone_biomes():
    """As capitais do Nether e do End ficam em um bioma vazio: sem fortalezas, dungeons, criaturas nem os pilares do dragão."""
    looks = {"cindaria": (2.0, {"sky_color": 0x7A2C18, "fog_color": 0x401410, "water_color": 0x905030, "water_fog_color": 0x30100C,
                                "grass_color": 0xB04838, "foliage_color": 0xA84038,
                                "particle": {"options": {"type": MC + "ash"}, "probability": 0.006},
                                "ambient_sound": MC + "ambient.basalt_deltas.loop"}),
             "estelaria": (0.5, {"sky_color": 0x000000, "fog_color": 0xA88CC8, "water_color": 0x7C68D8, "water_fog_color": 0x201840,
                                 "grass_color": 0xA898D0, "foliage_color": 0xB8A0E0,
                                 "particle": {"options": {"type": MC + "end_rod"}, "probability": 0.0004}})}
    for country, (temperature, effects) in looks.items():
        write({"has_precipitation": False, "temperature": temperature, "downfall": 0.0,
               "effects": {**effects, "mood_sound": {"sound": MC + "ambient.cave", "tick_delay": 6000, "block_search_extent": 8, "offset": 2.0}},
               "carvers": {}, "features": [], "spawners": {}, "spawn_costs": {}}, f"minesla/worldgen/biome/{country}_city.json")


def grove(name, tree, count, sapling):
    """Um bosque de uma árvore do jogo, com a quantidade por chunk."""
    write({"feature": tree, "placement": [
        {"type": MC + "count", "count": count}, {"type": MC + "in_square"},
        {"type": MC + "surface_water_depth_filter", "max_water_depth": 0}, {"type": MC + "heightmap", "heightmap": "OCEAN_FLOOR"},
        {"type": MC + "biome"},
        {"type": MC + "block_predicate_filter", "predicate": {"type": MC + "would_survive", "state": {"Name": MC + sapling, "Properties": {
            "stage": "0"}}}}]},
          f"minesla/worldgen/placed_feature/{name}.json")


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
    grove("blue_spruces", MOD + "blue_spruce", 9, "spruce_sapling")
    grove("copper_oaks", MC + "oak", 7, "oak_sapling")
    grove("ruby_trees", MC + "fancy_oak", 6, "oak_sapling")
    grove("whispering_pines", MC + "pine", 11, "spruce_sapling")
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
    def in_tag(name, country, *biomes):
        add_to_tag(f"minecraft/tags/worldgen/biome/{name}.json", *[f"{MOD}{country}_{biome}" for biome in biomes])
    for country, entries in BIOMES.items():
        wild = [f"{MOD}{country}_{name}" for name in entries if name != "city"]
        city = f"{MOD}{country}_city"
        write({"values": wild}, f"minesla/tags/worldgen/biome/{country}.json")
        add_to_tag("minecraft/tags/worldgen/biome/is_overworld.json", *wild, city)
        for name in ("without_patrol_spawns", "without_zombie_sieges", "without_wandering_trader_spawns"):
            add_to_tag(f"minecraft/tags/worldgen/biome/{name}.json", city)
        for structure in ("mineshaft", "ruined_portal_standard", "trial_chambers"):
            in_tag("has_structure/" + structure, country, *[name for name in entries if name != "city"])
    for name in ("spawns_snow_foxes", "spawns_white_rabbits", "spawns_cold_variant_frogs"):
        in_tag(name, "nevaria", *[name for name in BIOMES["nevaria"] if name != "city"])
    in_tag("is_taiga", "nevaria", "boreal_grove", "blue_taiga", "ancestral_forest")
    in_tag("is_mountain", "nevaria", "frozen_peaks")
    in_tag("has_structure/igloo", "nevaria", "frost_field", "crystal_tundra")
    in_tag("is_mountain", "trovalia", "storm_cliffs")
    in_tag("is_forest", "trovalia", "copper_woods", "lightning_grove")
    in_tag("is_savanna", "solaria", "ember_savanna")
    in_tag("is_forest", "solaria", "ruby_woods")
    in_tag("has_structure/desert_pyramid", "solaria", "red_dunes", "glass_desert")
    in_tag("spawns_gold_rabbits", "solaria", *[name for name in BIOMES["solaria"] if name != "city"])
    in_tag("spawns_warm_variant_frogs", "solaria", *[name for name in BIOMES["solaria"] if name != "city"])
    in_tag("is_forest", "umbralia", "violet_woods", "whispering_forest")
    in_tag("has_structure/swamp_hut", "umbralia", "mist_swamp", "black_marsh")
    in_tag("has_structure/woodland_mansion", "umbralia", "violet_woods")
    add_to_tag("minecraft/tags/block/leaves.json", MOD + "blue_spruce_leaves")
    add_to_tag("minecraft/tags/block/mineable/hoe.json", MOD + "blue_spruce_leaves")
    add_to_tag("minecraft/tags/block/mineable/pickaxe.json", MOD + "violet_lantern")
    write({"type": MC + "block", "pools": [{"rolls": 1, "bonus_rolls": 0, "conditions": [{"condition": MC + "survives_explosion"}],
                                             "entries": [{"type": MC + "item", "name": MOD + "violet_lantern"}]}]},
          "minesla/loot_table/blocks/violet_lantern.json")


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
    "magic": ([(MOD + "mana_crystal", 1, 20, 8), (MOD + "arcane_core", 1, 350, 1), (MOD + "apprentice_ice_staff", 1, 180, 1, "nevaria"), ("book", 2, 8, 16), ("lapis_lazuli", 8, 14, 16),
               ("ender_pearl", 1, 20, 8)],
              [(MOD + "mana_crystal", 1, 8, 32), ("amethyst_shard", 4, 6, 24), ("ender_pearl", 1, 8, 16), ("lapis_lazuli", 8, 6, 24)]),
    "building": ([("stone_bricks", 32, 10, 32), ("calcite", 16, 10, 32, "nevaria"), ("polished_diorite", 16, 8, 32, "nevaria"), ("glass", 16, 10, 32), ("dark_prismarine", 16, 24, 16, "nevaria"), ("lantern", 4, 10, 16),
                  ("white_terracotta", 16, 12, 16, "nevaria")],
                 [("spruce_log", 16, 8, 32), ("cobblestone", 64, 5, 16), ("clay_ball", 16, 6, 16), ("sand", 32, 5, 16)]),
    "farm": ([("wheat_seeds", 8, 4, 16), ("sweet_berries", 8, 5, 16), ("bone_meal", 8, 6, 24), ("spruce_sapling", 2, 4, 16, "nevaria"), ("beehive", 1, 30, 2), ("lead", 1, 10, 4), ("hay_block", 4, 14, 8)],
             [("wheat", 8, 5, 32), ("potato", 8, 4, 32), ("beetroot", 8, 4, 32), ("sweet_berries", 16, 5, 24)]),
    "hunter": ([("leather", 4, 12, 16), ("arrow", 16, 14, 16), ("bow", 1, 40, 2), ("spyglass", 1, 35, 2), ("leather_boots", 1, 20, 2), ("campfire", 1, 8, 8)],
               [("leather", 4, 5, 32), ("rabbit_hide", 4, 4, 32), ("bone", 8, 5, 24), ("string", 8, 5, 24), ("rotten_flesh", 16, 4, 24), ("gunpowder", 4, 6, 24)]),
    "jewels": ([("emerald", 1, 14, 16), ("gold_ingot", 1, 12, 16), ("diamond", 1, 90, 3), ("amethyst_block", 2, 16, 8), ("name_tag", 1, 40, 2)],
               [("emerald", 1, 10, 32), ("gold_ingot", 1, 6, 32), ("diamond", 1, 40, 8), ("quartz", 16, 10, 16)]),
    "travel": ([(MOD + "traveler_atlas", 1, 60, 1), (MOD + "leather_backpack", 1, 120, 1), ("compass", 1, 20, 2), ("clock", 1, 25, 2), ("saddle", 1, 60, 1), ("lead", 1, 10, 4),
                ("spruce_boat", 1, 10, 2, "nevaria"), ("white_bed", 1, 18, 2), ("torch", 16, 8, 32)],
               [("paper", 8, 6, 24), ("leather", 4, 5, 32), ("compass", 1, 8, 8)]),
    "utility": ([(MOD + "lockpick", 1, 30, 6), (MOD + "padlock", 1, 25, 4), (MOD + "smoke_bomb", 1, 35, 4), (MOD + "noise_maker", 2, 16, 8), (MOD + "bandage", 2, 24, 8),
                 (MOD + "felt_boots", 1, 140, 1), (MOD + "grappling_hook", 1, 180, 1), (MOD + "return_scroll", 1, 60, 3), (MOD + "repair_kit", 1, 90, 2), (MOD + "arcane_key", 1, 380, 1), (MOD + "personal_key", 1, 40, 6)],
                [("gunpowder", 4, 6, 24), ("string", 8, 5, 24), ("paper", 8, 6, 24), ("tripwire_hook", 4, 4, 16)]),
}
# As cidades construídas antes da loja de utilidades têm os itens dela em outras lojas.
for kind, rows in {"tools": (("lockpick", 1, 30, 4), ("padlock", 1, 25, 4), ("repair_kit", 1, 90, 1), ("personal_key", 1, 40, 6)), "travel": (("return_scroll", 1, 60, 2), ("grappling_hook", 1, 180, 1)),
                   "hunter": (("smoke_bomb", 1, 35, 3), ("noise_maker", 2, 16, 4), ("felt_boots", 1, 140, 1)), "potions": (("bandage", 2, 24, 8),),
                   "magic": (("arcane_key", 1, 380, 1),)}.items():
    SHOPS[kind][0].extend((MOD + item, *rest) for item, *rest in rows)

# Missões de Nevária: rank, tipo e o resto como em QuestDef.
NEVARIA = "nevaria"
UNDEAD, SPIDER, WOLF, BEAR, TROLL, BANDIT = MOD + "frozen_zombie", MOD + "ice_spider", MOD + "ice_wolf", MOD + "cave_bear", MOD + "snow_troll", MOD + "bandit"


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
    "rescue": dict(rank="D", type="rescue", foes=((UNDEAD, 2), (WOLF, 2))),
    "camp": dict(rank="D", type="camp", foes=((BANDIT, 5),)),
    "bears": dict(rank="D", type="hunt", target=BEAR, count=3),
    "mithril": dict(rank="D", type="deliver", target=MOD + "mithril_ingot", count=12),
    "treasure": dict(rank="C", type="treasure"),
    "dungeon": dict(rank="C", type="hunt", target="#minesla:overworld_bosses", count=1, coins=400, points=90),
    "troll": dict(rank="C", type="hunt", target=TROLL, count=1),
    "stronghold": dict(rank="C", type="camp", foes=((BANDIT, 10),)),
    "trolls": dict(rank="B", type="hunt", target=TROLL, count=2),
    "sober_boss": dict(rank="B", type="hunt", target="#minesla:strong_bosses", count=1, rule="no_potion", points=130, coins=550),
    "nest": dict(rank="B", type="camp", foes=((TROLL, 1), (BEAR, 2), (WOLF, 5))),
    "trial_e": dict(rank="E", type="trial", minutes=5, foes=((UNDEAD, 6),)),
    "trial_d": dict(rank="D", type="trial", minutes=5, foes=((BANDIT, 6),)),
    "trial_c": dict(rank="C", type="trial", minutes=6, foes=((TROLL, 1), (WOLF, 3))),
    "trial_b": dict(rank="B", type="trial", minutes=8, foes=((TROLL, 2), (BEAR, 2))),
}


# O que falta (acima de 0) e o que sobra em Nevária, em %. Os outros países trazem a própria tabela.
NEVARIA_PRICES = {"spruce_log": -25, "leather": -15, "salmon": -20, "cooked_salmon": -20, MOD + "mithril_ingot": -15, "wheat": 20, "bread": 15, "sand": 25, "sugar": 25, "carrot": 15,
                  "coal": 15, "torch": 10, "melon_slice": 30, "blaze_powder": 25, "nether_wart": 10, "copper_ingot": 10}
# Câmbio: nunca muda de preço.
STABLE = ("emerald", "gold_ingot", "gold_block", "diamond")
ABROAD = {"trovalia": pais_trovalia, "solaria": pais_solaria, "umbralia": pais_umbralia, "cindaria": pais_cindaria, "estelaria": pais_estelaria}


def shops():
    def lines(kind, rows, side):
        rows = [*rows, *((*row, country) for country, land in ABROAD.items() for row in getattr(land, side).get(kind, ()))]
        return [{"item": named(item), "count": count, "price": price, "limit": limit, **({"country": rest[0]} if rest else {})}
                for item, count, price, limit, *rest in rows]
    for kind, (sells, buys) in SHOPS.items():
        sells = [*sells, *decoracao.sells(kind)]
        write({"sells": lines(kind, sells, "SELLS"), "buys": lines(kind, buys, "BUYS")}, f"minesla/shops/{kind}.json")
    local = {NEVARIA: NEVARIA_PRICES, **{country: land.LOCAL for country, land in ABROAD.items()}}
    write({"stable": [named(item) for item in STABLE], "local": {country: {named(item): percent for item, percent in prices.items()} for country, prices in local.items()}},
          "minesla/market/prices.json")


def foe(entity, count, boost=1, stage=0):
    return {"entity": entity, "count": count, **({"boost": boost} if boost > 1 else {}), **({"stage": stage} if stage else {})}


def quests():
    every = {name: (NEVARIA, quest) for name, quest in QUESTS.items()}
    every.update({f"{country}_{name}": (country, row[0]) for country, land in ABROAD.items() for name, row in land.QUESTS.items()})
    every.update({name: (country, quest) for country, name, quest in (*corte.quests(), *aventureiros.quests(), *fronteiras.quests(), *dungeons_missao.quests())})
    for name, (country, quest) in every.items():
        foes = {"foes": [foe(*row) for row in quest["foes"]]} if "foes" in quest else {}
        write({**({"country": country} if country else {}), **quest, **foes}, f"minesla/guild_quests/{name}.json")
    write({"values": [MC + "spider", MC + "cave_spider", SPIDER, MOD + "dune_spider", MOD + "shadow_spider"]}, "minesla/tags/entity_type/spiders.json")
    write({"values": [MC + "creeper", MOD + "storm_creeper"]}, "minesla/tags/entity_type/creepers.json")
    write({"values": [MOD + "tomb_king", MOD + "corrupted_archmage"]}, "minesla/tags/entity_type/overworld_bosses.json")


def lang():
    for index, language in enumerate(("pt_br", "en_us")):
        path = ASSETS / f"lang/{language}.json"
        values = json.loads(path.read_text(encoding="utf-8"))
        values.update({key: value[index] for key, value in texts().items()})
        path.write_text(json.dumps(values, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    shops()
    quests()
    lang()
    biomes()
    lone_biomes()
    trees()
    tags()
    print("Biomas dos reinos:", sum(len(entries) - 1 for entries in BIOMES.values()))
