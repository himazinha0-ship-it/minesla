#!/usr/bin/env python3
"""Gera receitas, saques, tags, minérios no mundo, XP e textos dos itens. Uso: python3 tools/gerar_dados.py

Os textos são acrescentados aos arquivos de idioma: chaves que não vêm daqui ficam como estão.
"""
import json
import shutil
from pathlib import Path

import itens_realeza as realeza
import dados_solaria as solaria
import dados_estelaria as estelaria
import dados_cindaria as cindaria
import batalha_final
import dungeons_missao as missao
from conteudo import BY_ID, CRYSTALS, METALS, ORES, PIECES, SCHOOLS, STAFF_TIERS, TOOLS, WEAPONS
from modelagem import ASSETS

DATA = ASSETS.parent.parent / "data"
MOD = "minesla:"
OVERWORLD = [ore for ore in ORES if ore.dimension == "overworld"]
UNLOCKS = {}


def write(data, path):
    target = DATA / path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def tag(path, *values, namespace="minecraft"):
    write({"values": list(values)}, f"{namespace}/tags/{path}.json")


def blocks_of(ore):
    return [f"{ore.id}_ore"] + ([f"deepslate_{ore.id}_ore"] if ore in OVERWORLD else [])


# Receitas

def recipe(name, data, unlock):
    write(data, f"minesla/recipe/{name}.json")
    UNLOCKS.setdefault(unlock, []).append(MOD + name)


def shaped(name, pattern, keys, unlock, category="equipment", count=1):
    recipe(name, {"type": "minecraft:crafting_shaped", "category": category, "pattern": pattern,
                  "key": {key: {"tag": item[1:]} if item[0] == "#" else {"item": item} for key, item in keys.items()},
                  "result": {"id": MOD + name, "count": count}}, unlock)


WEAPON_SHAPES = {
    "sword": ["M", "M", "S"], "dagger": ["M", "S"], "katana": ["  M", " M ", "S  "],
    "battle_axe": ["MMM", "MSM", " S "], "hammer": ["MMM", "MMM", " S "], "greatsword": [" MM", " MM", "S  "],
    "spear": ["  M", " S ", "S  "], "scythe": ["MMM", "  S", " S "],
}
TOOL_SHAPES = {"pickaxe": ["MMM", " S ", " S "], "axe": ["MM", "MS", " S"], "shovel": ["M", "S", "S"]}
# As formas vanilla, com o núcleo em um espaço que ficaria vazio.
ARMOR_SHAPES = {"helmet": ["MMM", "MCM"], "chestplate": ["MCM", "MMM", "MMM"], "leggings": ["MMM", "MCM", "M M"],
                "boots": ["MCM", "M M"]}
CORES = {"war": MOD + "war_core", "arcane": MOD + "arcane_core"}
SCHOOL_ITEMS = {"fire": ("coal_block", "blaze_rod"), "ice": ("snow_block", "blue_ice"),
                "lightning": ("copper_block", "lightning_rod"), "void": ("ender_pearl", "ender_eye")}
STAFF_CRYSTALS = {"adept": "mana_crystal", "master": "ember_crystal", "archmage": "star_crystal"}


def recipes():
    shaped("war_core", [" I ", "IRI", " I "], {"I": "minecraft:iron_ingot", "R": "minecraft:redstone_block"},
           "minecraft:iron_ingot", "misc")
    shaped("arcane_core", [" A ", "ALA", " A "], {"A": "minecraft:amethyst_shard", "L": "minecraft:lapis_block"},
           "minecraft:amethyst_shard", "misc")
    for ore in ORES:
        item, drop = MOD + ore.item, MOD + ore.drop
        inputs = [{"item": MOD + block} for block in blocks_of(ore)] + ([{"item": drop}] if ore.metal else [])
        for kind, time in (("smelting", 200), ("blasting", 100)):
            recipe(f"{ore.item}_from_{kind}", {"type": f"minecraft:{kind}", "category": "misc", "ingredient": inputs,
                   "result": {"id": item}, "experience": 1.2, "cookingtime": time}, drop)
        for piece, pattern in ARMOR_SHAPES.items():
            for focus, core in CORES.items():
                name = f"{ore.id}_{focus}_{piece}"
                shaped(name, pattern, {"M": item, "C": core}, item)
                other = "arcane" if focus == "war" else "war"
                # Molde vazio: a troca de foco só precisa da peça e do outro núcleo.
                recipe(f"{name}_swap", {"type": "minecraft:smithing_transform", "template": [],
                       "base": {"item": f"{MOD}{ore.id}_{other}_{piece}"}, "addition": {"item": core},
                       "result": {"id": MOD + name, "count": 1}}, f"{MOD}{ore.id}_{other}_{piece}")
    for ore in METALS:
        for shapes in (WEAPON_SHAPES, TOOL_SHAPES):
            for kind, pattern in shapes.items():
                shaped(f"{ore.id}_{kind}", pattern, {"M": MOD + ore.item, "S": "minecraft:stick"}, MOD + ore.item)
    shaped("leather_backpack", ["SLS", "LCL", "LLL"], {"S": "minecraft:string", "L": "minecraft:leather", "C": "minecraft:chest"}, "minecraft:leather")
    recipe("traveler_atlas", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [
        {"item": "minecraft:map"}, {"item": "minecraft:compass"}, {"item": MOD + "mana_crystal"}],
        "result": {"id": MOD + "traveler_atlas", "count": 1}}, MOD + "mana_crystal")
    # Na bancada de ferraria a mochila melhorada mantém o que tinha dentro.
    for name, base, crystal, ingot in (("mithril_backpack", "leather_backpack", "mana_crystal", "mithril_ingot"),
                                       ("voidite_backpack", "mithril_backpack", "star_crystal", "voidite_ingot")):
        recipe(name, {"type": "minecraft:smithing_transform", "template": {"item": MOD + crystal}, "base": {"item": MOD + base},
               "addition": {"item": MOD + ingot}, "result": {"id": MOD + name, "count": 1}}, MOD + base)
    recipe("northern_stew", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [
        {"tag": "minesla:northern_meat"}, {"item": "minecraft:carrot"}, {"item": "minecraft:sweet_berries"}, {"item": "minecraft:bowl"}],
        "result": {"id": MOD + "northern_stew", "count": 1}}, "minecraft:sweet_berries")
    shaped("honey_bread", [" H ", "WWW"], {"H": "minecraft:honey_bottle", "W": "minecraft:wheat"}, "minecraft:honey_bottle", "misc", 2)
    # Trovália
    recipe("meat_pie", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [
        {"tag": "minesla:pie_meat"}, {"item": "minecraft:egg"}, {"item": "minecraft:wheat"}, {"item": "minecraft:wheat"}],
        "result": {"id": MOD + "meat_pie", "count": 1}}, "minecraft:egg")
    recipe("silver_cheese", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [
        {"item": "minecraft:milk_bucket"}, {"item": "minecraft:honeycomb"}],
        "result": {"id": MOD + "silver_cheese", "count": 3}}, "minecraft:milk_bucket")
    recipe("fruit_juice", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [
        {"item": "minecraft:apple"}, {"item": "minecraft:melon_slice"}, {"item": "minecraft:sweet_berries"}, {"item": "minecraft:glass_bottle"}],
        "result": {"id": MOD + "fruit_juice", "count": 1}}, "minecraft:melon_slice")
    solaria.recipes(shaped, lambda name, parts, unlock: recipe(name, {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": parts,
                                                                      "result": {"id": MOD + name, "count": 1}}, unlock))
    cindaria.recipes(shaped, lambda name, parts, unlock: recipe(name, {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": parts,
                                                                       "result": {"id": MOD + name, "count": 1}}, unlock))
    # Umbrália. A batata separa a sopa do ensopado de cogumelos do jogo.
    for name, unlock, count, items in (("mushroom_soup", "red_mushroom", 1, ["red_mushroom", "brown_mushroom", "potato", "bowl"]),
                                       ("purple_jelly", "slime_ball", 2, ["slime_ball", "sweet_berries", "sugar"])):
        recipe(name, {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "minecraft:" + item} for item in items],
                      "result": {"id": MOD + name, "count": count}}, "minecraft:" + unlock)
    recipe("violet_lantern", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "minecraft:lantern"}, {"item": "minecraft:amethyst_shard"}],
                              "result": {"id": MOD + "violet_lantern", "count": 1}}, "minecraft:amethyst_shard")
    # Estelária
    estelaria.recipes(shaped, lambda name, parts, unlock: recipe(name, {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": parts,
                                                                        "result": {"id": MOD + name, "count": 1}}, unlock))
    for school in SCHOOLS:
        basic, strong = SCHOOL_ITEMS[school.id]
        shaped(f"apprentice_{school.id}_staff", [" XA", " SX", "S  "],
               {"X": "minecraft:" + basic, "A": "minecraft:amethyst_shard", "S": "minecraft:stick"}, "minecraft:amethyst_shard")
        previous = "apprentice"
        for tier, crystal in STAFF_CRYSTALS.items():
            shaped(f"{tier}_{school.id}_staff", [" XC", " TX", "C  "],
                   {"X": "minecraft:" + strong, "C": MOD + crystal, "T": f"{MOD}{previous}_{school.id}_staff"}, MOD + crystal)
            previous = tier
    # Mostra no livro de receitas o que dá para fazer com cada material recém-encontrado.
    for item, unlocked in UNLOCKS.items():
        write({"parent": "minecraft:recipes/root",
               "criteria": {"has_item": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": item}]}}},
               "requirements": [["has_item"]], "rewards": {"recipes": unlocked}},
              f"minesla/advancement/recipes/{item.split(':')[1]}.json")


# Blocos

def loot():
    silk = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [
        {"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
    for ore in ORES:
        functions = [{"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"},
                     {"function": "minecraft:explosion_decay"}]
        if not ore.metal:
            functions.insert(0, {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": 3}})
        for block in blocks_of(ore):
            write({"type": "minecraft:block", "random_sequence": f"minesla:blocks/{block}", "pools": [{"rolls": 1, "entries": [
                {"type": "minecraft:alternatives", "children": [
                    {"type": "minecraft:item", "name": MOD + block, "conditions": [silk]},
                    {"type": "minecraft:item", "name": MOD + ore.drop, "functions": functions}]}]}]},
                  f"minesla/loot_table/blocks/{block}.json")


# Bosses, dungeons e ruínas

# boss: armas que ele solta. Com duas, sai uma delas, e às vezes as duas.
BOSS_DROPS = {
    "tomb_king": (["kings_ruin"], "overworld"), "corrupted_archmage": (["archmage_eye", "arcane_blade"], "overworld"),
    "magma_colossus": (["forge_heart"], "nether"), "ash_priestess": (["ash_reaper", "ritual_dagger"], "nether"),
    "void_guardian": (["horizon_spear", "void_fragment"], "end"), "astral_serpent": (["astral_fang"], "end"),
    "drowned_admiral": (["wreck_anchor"], "overworld"),  # Sai da pesca.
}
BOSS_WEAPONS = [weapon for weapons, _ in (*BOSS_DROPS.values(), *missao.BOSS_DROPS.values()) for weapon in weapons]
BOSS_WEAPONS.append(batalha_final.SKILL[0])
BOTH_WEIGHT, ONE_WEIGHT = 35, 33

# mob: (português, inglês, dimensão)
MOB_NAMES = {
    "grave_soldier": ("Soldado Sepulcral", "Grave Soldier", "overworld"), "gravedigger": ("Coveiro", "Gravedigger", "overworld"),
    "wailing_soul": ("Alma Penada", "Wailing Soul", "overworld"), "bone_crawler": ("Rastejante de Ossos", "Bone Crawler", "overworld"),
    "corrupted_apprentice": ("Aprendiz Corrompido", "Corrupted Apprentice", "overworld"),
    "enchanted_armor": ("Armadura Encantada", "Enchanted Armor", "overworld"), "living_grimoire": ("Grimório Vivo", "Living Grimoire", "overworld"),
    "homunculus": ("Homúnculo", "Homunculus", "overworld"),
    "infernal_smith": ("Ferreiro Infernal", "Infernal Smith", "nether"), "ember_hound": ("Cão de Brasa", "Ember Hound", "nether"),
    "slag_golem": ("Golem de Escória", "Slag Golem", "nether"), "living_spark": ("Fagulha Viva", "Living Spark", "nether"),
    "ash_acolyte": ("Acólito das Cinzas", "Ash Acolyte", "nether"), "flagellant": ("Flagelante", "Flagellant", "nether"),
    "charred_gargoyle": ("Gárgula Carbonizada", "Charred Gargoyle", "nether"), "walking_censer": ("Incensário Andante", "Walking Censer", "nether"),
    "void_sentinel": ("Sentinela do Vazio", "Void Sentinel", "end"), "wandering_eye": ("Olho Errante", "Wandering Eye", "end"),
    "devourer": ("Devorador", "Devourer", "end"), "rift_weaver": ("Tecelão de Fendas", "Rift Weaver", "end"),
    "lost_astronomer": ("Astrônomo Perdido", "Lost Astronomer", "end"), "celestial_automaton": ("Autômato Celeste", "Celestial Automaton", "end"),
    "serpent_hatchling": ("Filhote de Serpente", "Serpent Hatchling", "end"), "crystal_crab": ("Caranguejo de Cristal", "Crystal Crab", "end"),
}
# O que cai com mais frequência de cada um, além dos materiais da dimensão.
MOB_DROPS = {
    "grave_soldier": "bone", "gravedigger": "rotten_flesh", "wailing_soul": "soul_sand", "bone_crawler": "bone", "corrupted_apprentice": "lapis_lazuli",
    "enchanted_armor": "iron_ingot", "living_grimoire": "paper", "homunculus": "amethyst_shard", "infernal_smith": "gold_nugget",
    "ember_hound": "leather", "slag_golem": "iron_nugget", "living_spark": "blaze_powder", "ash_acolyte": "candle", "flagellant": "chain",
    "charred_gargoyle": "charcoal", "walking_censer": "gold_nugget", "void_sentinel": "obsidian", "wandering_eye": "ender_pearl",
    "devourer": "chorus_fruit", "rift_weaver": "ender_pearl", "lost_astronomer": "glowstone_dust", "celestial_automaton": "gold_ingot",
    "serpent_hatchling": "phantom_membrane", "crystal_crab": "amethyst_shard",
}

# estrutura: (dimensão, altura de geração, espaçamento, separação, sal, biomas)
# Bichos dos reinos: (português, inglês, animal, comida que atrai, saque de sempre, saque de quem foi morto por um jogador).
# Um saque é (item, mínimo, máximo[, chance]). Bicho em chamas solta as carnes de ``COOKED`` já assadas.
WILD = {
    "moose": ("Alce", "Moose", True, ["wheat", "apple", "sweet_berries"], [("beef", 2, 4), ("leather", 1, 2)], []),
    "penguin": ("Pinguim", "Penguin", True, ["cod", "salmon"], [("feather", 1, 2), ("cod", 1, 1, 0.5)], []),
    "giant_hare": ("Lebre Gigante", "Giant Hare", True, ["carrot", "golden_carrot", "dandelion"], [("rabbit", 1, 2), ("rabbit_hide", 1, 2)],
                   [("rabbit_foot", 1, 1, 0.1)]),
    "musk_ox": ("Boi-almiscarado", "Musk Ox", True, ["wheat"], [("beef", 1, 3), ("brown_wool", 1, 3), ("leather", 0, 1)], []),
    "ice_wolf": ("Lobo de Gelo", "Ice Wolf", False, [], [("bone", 0, 2)], [("leather", 1, 1, 0.4), ("ice", 1, 1, 0.2)]),
    "cave_bear": ("Urso das Cavernas", "Cave Bear", False, [], [("leather", 1, 3), ("bone", 1, 2)], [("minesla:raw_mithril", 1, 1, 0.15)]),
    "snow_troll": ("Troll da Neve", "Snow Troll", False, [], [("leather", 2, 4), ("bone", 2, 4)],
                   [("emerald", 2, 5, 1), ("minesla:mithril_ingot", 1, 3, 1), ("minesla:mana_crystal", 1, 2, 0.5), ("minesla:sangrite_ingot", 1, 1, 0.3)]),
    "frozen_zombie": ("Zumbi Congelado", "Frozen Zombie", False, [], [("rotten_flesh", 0, 2), ("snowball", 0, 3)], [("iron_nugget", 1, 3, 0.2)]),
    "ice_spider": ("Aranha de Gelo", "Ice Spider", False, [], [("string", 0, 2)], [("spider_eye", 1, 1, 0.33), ("packed_ice", 1, 1, 0.2)]),
}
NEVARIA_MONSTERS = [name for name, row in WILD.items() if not row[2]]
NEVARIA_WILD = list(WILD)
COOKED = ("beef", "rabbit", "cod", "mutton", "porkchop", "chicken")
# Trovália
TROVALIA_WILD = {
    "shock_ram": ("Carneiro Elétrico", "Shock Ram", True, ["wheat", "short_grass", "dandelion"], [("mutton", 1, 3), ("white_wool", 1, 2)], [("copper_ingot", 1, 1, 0.25)]),
    "silver_heron": ("Garça Prateada", "Silver Heron", True, ["cod", "salmon", "tropical_fish"], [("feather", 1, 3)], [("iron_nugget", 1, 3, 0.3)]),
    "wind_horse": ("Cavalo dos Ventos", "Wind Horse", True, ["golden_carrot", "golden_apple", "enchanted_golden_apple", "wheat", "sugar", "apple", "hay_block"], [("leather", 0, 2)], [("feather", 1, 2, 0.3)]),
    "copper_lizard": ("Lagarto de Cobre", "Copper Lizard", True, ["spider_eye", "sweet_berries", "glow_berries"], [("raw_copper", 1, 3)], []),
    "storm_falcon": ("Falcão da Tempestade", "Storm Falcon", False, [], [("feather", 1, 3)], [("phantom_membrane", 1, 1, 0.25)]),
    "electric_boar": ("Javali Elétrico", "Electric Boar", False, [], [("porkchop", 1, 3), ("leather", 0, 1)], [("copper_ingot", 1, 2, 0.3)]),
    "broken_copper_golem": ("Golem de Cobre Partido", "Broken Copper Golem", False, [], [("copper_ingot", 4, 9), ("lightning_rod", 0, 1)],
                            [("emerald", 2, 5, 1), ("minesla:mithril_ingot", 1, 3, 1), ("minesla:orichalcum_ingot", 1, 2, 0.5), ("minesla:sangrite_ingot", 1, 1, 0.3)]),
    "lightning_skeleton": ("Esqueleto Relampejante", "Lightning Skeleton", False, [], [("bone", 0, 2), ("arrow", 0, 2)], [("copper_ingot", 1, 1, 0.2)]),
    "storm_creeper": ("Creeper da Tempestade", "Storm Creeper", False, [], [("gunpowder", 0, 2)], [("glowstone_dust", 1, 2, 0.25)]),
}
WILD |= TROVALIA_WILD
TROVALIA_MONSTERS = [name for name, row in TROVALIA_WILD.items() if not row[2]]
WILD |= solaria.WILD
# Umbrália
UMBRALIA_WILD = {
    "violet_deer": ("Cervo Violeta", "Violet Deer", True, ["sweet_berries", "glow_berries", "apple"], [("mutton", 1, 3), ("leather", 1, 2)], [("amethyst_shard", 1, 2, 0.3)]),
    "owl": ("Coruja", "Owl", True, ["rabbit", "chicken"], [("feather", 1, 2), ("chicken", 1, 1, 0.5)], []),
    "glow_toad": ("Sapo Luminoso", "Glow Toad", True, ["spider_eye", "slime_ball"], [("slime_ball", 1, 2), ("glow_berries", 1, 2, 0.6)], [("glow_ink_sac", 1, 1, 0.3)]),
    "giant_snail": ("Caracol Gigante", "Giant Snail", True, ["brown_mushroom", "red_mushroom"], [("slime_ball", 1, 3), ("brown_mushroom", 1, 2), ("red_mushroom", 0, 1)],
                    [("nautilus_shell", 1, 1, 0.1)]),
    "shadow_spider": ("Aranha das Sombras", "Shadow Spider", False, [], [("string", 0, 2)], [("spider_eye", 1, 1, 0.33), ("ender_pearl", 1, 1, 0.1)]),
    "night_panther": ("Pantera Noturna", "Night Panther", False, [], [("leather", 1, 2)], [("bone", 1, 2, 0.4), ("phantom_membrane", 1, 1, 0.15)]),
    "awakened_tree": ("Árvore Desperta", "Awakened Tree", False, [], [("dark_oak_log", 4, 8), ("apple", 1, 3)],
                      [("emerald", 2, 5, 1), ("minesla:mana_crystal", 2, 4, 1), ("minesla:mithril_ingot", 1, 2, 0.6), ("minesla:sangrite_ingot", 1, 1, 0.3)]),
    "fungal_zombie": ("Zumbi Fúngico", "Fungal Zombie", False, [], [("rotten_flesh", 0, 2), ("red_mushroom", 0, 1), ("brown_mushroom", 0, 1)], [("iron_nugget", 1, 3, 0.2)]),
    "marsh_witch": ("Bruxa do Charco", "Marsh Witch", False, [], [("glass_bottle", 0, 2), ("stick", 0, 1)],
                    [("glowstone_dust", 1, 2, 0.4), ("redstone", 1, 2, 0.4), ("minesla:mana_crystal", 1, 1, 0.15)]),
}
WILD |= UMBRALIA_WILD
# Estelária
WILD |= estelaria.WILD
WILD |= cindaria.WILD

# As do Nether e o santuário são construídos por último: colunas de basalto, deltas e coro nasceriam dentro das salas.
STRUCTURES = {
    "forgotten_crypt": ("overworld", "underground_structures", 32, 12, 720113, ["#minecraft:is_forest", "#minecraft:is_taiga", "#minecraft:is_savanna",
                        "#minecraft:is_badlands", "minecraft:plains", "minecraft:sunflower_plains", "minecraft:snowy_plains", "minecraft:desert",
                        "minecraft:meadow", "minecraft:swamp", "#minesla:nevaria", "#minesla:trovalia", "#minesla:solaria", "#minesla:umbralia"]),
    "arcane_tower": ("overworld", "surface_structures", 26, 9, 720229, ["#minecraft:is_mountain", "#minecraft:is_hill", "minecraft:windswept_savanna"]),
    "infernal_forge": ("nether", "top_layer_modification", 22, 8, 720331, ["minecraft:nether_wastes", "minecraft:crimson_forest", "minecraft:basalt_deltas"]),
    "cathedral_of_ashes": ("nether", "top_layer_modification", 24, 9, 720431, ["minecraft:soul_sand_valley", "minecraft:warped_forest"]),
    "void_sanctuary": ("end", "top_layer_modification", 24, 9, 720541, ["minecraft:end_highlands", "minecraft:end_midlands"]),
    "broken_observatory": ("end", "surface_structures", 28, 10, 720647, ["minecraft:end_highlands", "minecraft:end_midlands"]),
    "ruined_shrine": ("overworld", "surface_structures", 22, 8, 720743, ["#minecraft:is_forest", "#minecraft:is_taiga", "#minecraft:is_jungle", "minecraft:plains",
                      "minecraft:meadow", "minecraft:swamp", "#minesla:nevaria", "#minesla:trovalia", "#minesla:solaria", "#minesla:umbralia"]),
    "lost_camp": ("overworld", "surface_structures", 24, 9, 720847, ["#minecraft:is_savanna", "#minecraft:is_forest", "minecraft:plains", "minecraft:desert",
                  "minecraft:snowy_plains", "#minecraft:is_badlands", "#minesla:nevaria", "#minesla:trovalia", "#minesla:solaria", "#minesla:umbralia"]),
    "cracked_obelisk": ("nether", "surface_structures", 14, 5, 720953, ["#minecraft:is_nether"]),
    "ash_outpost": ("nether", "surface_structures", 16, 6, 721051, ["#minecraft:is_nether"]),
    "broken_gate": ("end", "surface_structures", 16, 6, 721157, ["minecraft:end_highlands", "minecraft:end_midlands", "minecraft:end_barrens"]),
    "crystal_garden": ("end", "surface_structures", 18, 7, 721267, ["minecraft:end_highlands", "minecraft:end_midlands", "minecraft:end_barrens"]),
}
DUNGEONS = list(STRUCTURES)[:6]
COMMON_LOOT = {
    "overworld": [("minecraft:iron_ingot", 12, 2, 6), ("minecraft:gold_ingot", 8, 2, 5), ("minecraft:bread", 10, 2, 5), ("minecraft:lapis_lazuli", 6, 3, 9),
                  ("minecraft:emerald", 5, 1, 4), ("minecraft:diamond", 3, 1, 2)],
    "nether": [("minecraft:gold_ingot", 12, 3, 8), ("minecraft:blaze_rod", 7, 1, 3), ("minecraft:quartz", 10, 4, 12), ("minecraft:golden_carrot", 8, 2, 6),
               ("minecraft:magma_cream", 6, 1, 4), ("minecraft:diamond", 5, 1, 3)],
    "end": [("minecraft:ender_pearl", 9, 1, 4), ("minecraft:diamond", 9, 2, 5), ("minecraft:chorus_fruit", 10, 3, 9), ("minecraft:golden_carrot", 9, 3, 8),
            ("minecraft:experience_bottle", 7, 2, 6), ("minecraft:shulker_shell", 2, 1, 1)],
}
STAFF_LOOT = {"overworld": "apprentice", "nether": "adept", "end": "master"}


def entry(item, weight=1, low=1, high=1, *functions):
    result = {"type": "minecraft:item", "name": item, "weight": weight}
    count = [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": low, "max": high}}] if high > 1 else []
    if count or functions:
        result["functions"] = count + list(functions)
    return result


def pool(entries, low=1, high=None, chance=None):
    result = {"rolls": low if high is None else {"type": "minecraft:uniform", "min": low, "max": high}, "entries": entries}
    if chance:
        result["conditions"] = [{"condition": "minecraft:random_chance", "chance": chance}]
    return result


ENCHANT = {"function": "minecraft:enchant_with_levels", "levels": {"type": "minecraft:uniform", "min": 15, "max": 30}, "options": "#minecraft:on_random_loot"}


def dungeon_loot():
    for name, (dimension, *_) in STRUCTURES.items():
        ores = [ore for ore in ORES if ore.dimension == dimension]
        metals = [ore for ore in ores if ore.metal]
        materials = [entry(MOD + ore.item, 5, 1, 4) for ore in ores]
        gear = [entry(f"{MOD}{ore.id}_{kind}", 1, 1, 1, ENCHANT) for ore in metals for kind in WEAPONS]
        gear += [entry(f"{MOD}{ore.id}_{focus}_{piece}", 1, 1, 1, ENCHANT) for ore in ores for focus in CORES for piece in PIECES]
        staves = [entry(f"{MOD}{STAFF_LOOT[dimension]}_{school.id}_staff") for school in SCHOOLS]
        common = [entry(*row) for row in COMMON_LOOT[dimension]]
        cores = [entry(core, 1, 1, 2) for core in CORES.values()]
        write({"type": "minecraft:chest", "pools": [pool(common, 3, 5), pool(materials, 1, 2), pool(cores, chance=0.3), pool(gear, chance=0.2)]},
              f"minesla/loot_table/chests/{name}.json")
        if name in DUNGEONS:
            write({"type": "minecraft:chest", "pools": [pool(common, 3, 5), pool(materials, 3, 4), pool(cores), pool(gear, chance=0.8),
                   pool(staves, chance=0.5), pool([entry(MOD + "oblivion_orb")], chance=0.2)]}, f"minesla/loot_table/chests/{name}_treasure.json")
    for boss, (weapons, dimension) in BOSS_DROPS.items():
        if len(weapons) == 2:
            both = f"minesla/loot_table/entities/{boss}_both.json"
            write({"type": "minecraft:entity", "pools": [pool([entry(MOD + weapon)]) for weapon in weapons]}, both)
            unique = pool([entry(MOD + weapon, ONE_WEIGHT) for weapon in weapons]
                          + [{"type": "minecraft:loot_table", "value": f"{MOD}entities/{boss}_both", "weight": BOTH_WEIGHT}])
        elif weapons[0] == "astral_fang":
            # As presas são um par: uma para cada mão.
            unique = pool([entry(MOD + "astral_fang")], 2)
        else:
            unique = pool([entry(MOD + weapons[0])])
        materials = [entry(MOD + ore.item, 1, 4, 9) for ore in ORES if ore.dimension == dimension]
        write({"type": "minecraft:entity", "pools": [unique, pool(materials, 3), pool([entry(MOD + "arcane_core", 1, 1, 2)]),
               pool([entry("minecraft:golden_apple", 1, 1, 3)]), pool([entry(MOD + "oblivion_orb")], chance=0.5)]},
              f"minesla/loot_table/entities/{boss}.json")


def quest_dungeon_loot():
    """Os doze bosses das missões e o baú da sala deles. As outras salas têm baús comuns do mesmo rank."""
    for name, row in missao.DUNGEONS.items():
        rank, boss, weapon = row[0], row[2], row[4]
        ores, (low, high), extras = missao.LOOT[rank]
        step = missao.RANKS.index(rank)
        materials = [entry(MOD + BY_ID[ore].item, 1, low, high) for ore in ores]
        metals = [ore for ore in ores if BY_ID[ore].metal]
        gear = [entry(f"{MOD}{ore}_{kind}", 1, 1, 1, ENCHANT) for ore in metals for kind in WEAPONS]
        gear += [entry(f"{MOD}{ore}_{focus}_{piece}", 1, 1, 1, ENCHANT) for ore in metals for focus in CORES for piece in PIECES]
        cores = [entry(core, 1, 1, 2) for core in CORES.values()]
        extra = [entry(item, 1, least, most) for item, least, most in extras]
        write({"type": "minecraft:entity", "pools": [pool([entry(MOD + weapon)], 2 if weapon in missao.PAIRS else 1), pool(materials, 2),
               pool([entry(MOD + "arcane_core", 1, 1, 1 + step // 2)]), pool(extra, 1)]}, f"minesla/loot_table/entities/{boss}.json")
        write({"type": "minecraft:chest", "pools": [pool(extra, 2, 3), pool(materials, 2, 3), pool(cores, 1, 1 + step // 2), pool(gear, 1, 1 + step // 3),
               pool([entry(MOD + "oblivion_orb")], chance=0.15 + step * 0.05)]}, f"minesla/loot_table/chests/{name}_treasure.json")
        common = [entry(*each) for each in COMMON_LOOT["overworld" if step < 3 else "nether" if step < 5 else "end"]]
        few = [entry(MOD + BY_ID[ore].item, 1, 1, 3) for ore in ores]
        write({"type": "minecraft:chest", "pools": [pool(common, 3, 5), pool(few, 1, 2), pool(gear, chance=0.12)]}, f"minesla/loot_table/chests/{name}.json")


def mob_loot():
    for mob, (_, _, dimension) in MOB_NAMES.items():
        materials = pool([entry(MOD + ore.item, 1, 1, 2) for ore in ORES if ore.dimension == dimension], chance=0.15)
        cores = pool([entry(core) for core in CORES.values()], chance=0.03)
        for part in (materials, cores):
            part["conditions"].append({"condition": "minecraft:killed_by_player"})
        write({"type": "minecraft:entity", "pools": [pool([entry("minecraft:" + MOB_DROPS[mob], 1, 1, 2)], chance=0.6), materials, cores]},
              f"minesla/loot_table/entities/{mob}.json")


def wild_loot():
    burning = {"condition": "minecraft:entity_properties", "entity": "this", "predicate": {"flags": {"is_on_fire": True}}}
    looting = {"function": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}}

    def drop(item, low, high, chance=None, by_player=False):
        functions = [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": low, "max": high}}, looting]
        if item in COOKED:
            functions.append({"function": "minecraft:furnace_smelt", "conditions": [burning]})
        result = pool([{"type": "minecraft:item", "name": item if ":" in item else "minecraft:" + item, "functions": functions}],
                      chance=chance if chance != 1 else None)
        if by_player:
            result.setdefault("conditions", []).append({"condition": "minecraft:killed_by_player"})
        return result

    for name, (_, _, _, _, always, by_player) in WILD.items():
        pools = [drop(*row) for row in always] + [drop(*row, by_player=True) for row in by_player]
        write({"type": "minecraft:entity", "pools": pools}, f"minesla/loot_table/entities/{name}.json")


def wild_tags():
    for name, (_, _, animal, foods, _, _) in WILD.items():
        if animal:
            tag(f"item/animal_food/{name}", *["minecraft:" + food for food in foods], namespace="minesla")
    everyone = [MOD + name for name in NEVARIA_WILD]
    tag("entity_type/nevaria_monsters", *[MOD + name for name in NEVARIA_MONSTERS], namespace="minesla")
    tag("entity_type/solaria_monsters", *[MOD + name for name in solaria.MONSTERS], namespace="minesla")
    tag("entity_type/freeze_immune_entity_types", *everyone)
    tag("entity_type/powder_snow_walkable_mobs", *everyone)
    tag("entity_type/zombies", MOD + "frozen_zombie", *[MOD + name for name in solaria.ZOMBIES], MOD + "fungal_zombie")
    tag("entity_type/arthropod", MOD + "ice_spider", *[MOD + name for name in solaria.ARTHROPODS], MOD + "shadow_spider")
    # Trovália
    tag("entity_type/trovalia_monsters", *[MOD + name for name in TROVALIA_MONSTERS], namespace="minesla")
    tag("entity_type/skeletons", MOD + "lightning_skeleton")
    tag("entity_type/fall_damage_immune", MOD + "silver_heron", MOD + "storm_falcon", MOD + "broken_copper_golem",
        *[MOD + name for name in estelaria.FLYERS])
    tag("entity_type/umbralia_monsters", *[MOD + name for name, row in UMBRALIA_WILD.items() if not row[2]], namespace="minesla")
    # Estelária
    tag("entity_type/estelaria_monsters", *[MOD + name for name in estelaria.MONSTERS], namespace="minesla")
    tag("block/animals_spawn_on", "#minecraft:animals_spawnable_on", "#minecraft:dirt", "#minecraft:snow", "#minecraft:ice", "minecraft:stone",
        "minecraft:gravel", *solaria.SPAWN_GROUND, namespace="minesla")


def structures():
    for name, (_, step, spacing, separation, salt, biomes) in STRUCTURES.items():
        tag(f"worldgen/biome/has_structure/{name}", *biomes, namespace="minesla")
        write({"type": MOD + "dungeon", "theme": name, "biomes": f"#minesla:has_structure/{name}", "spawn_overrides": {}, "step": step,
               "terrain_adaptation": "none"}, f"minesla/worldgen/structure/{name}.json")
        write({"structures": [{"structure": MOD + name, "weight": 1}],
               "placement": {"type": "minecraft:random_spread", "spacing": spacing, "separation": separation, "salt": salt}},
              f"minesla/worldgen/structure_set/{name}.json")
    tag("entity_type/bosses", *[MOD + boss for boss in (*BOSS_DROPS, *missao.BOSS_DROPS)], MOD + "void_dragon", namespace="c")
    # As missões de "vença um boss" não valem para os bosses de rank baixo.
    tag("entity_type/strong_bosses", *[MOD + boss for boss in (*BOSS_DROPS, *missao.STRONG)], MOD + "void_dragon", "minecraft:wither", "minecraft:ender_dragon", namespace="minesla")


# id: (tamanho do veio, veios por chunk, altura mínima, altura máxima, distribuição, XP de RPG)
VEINS = {
    "mithril": (6, 6, -60, 24, "trapezoid", 25), "orichalcum": (5, 5, -64, 0, "trapezoid", 30),
    "mana_crystal": (6, 5, -48, 48, "trapezoid", 15),
    "sangrite": (6, 7, 10, 117, "uniform", 30), "infernite": (4, 5, 8, 40, "uniform", 40),
    "ember_crystal": (5, 7, 10, 117, "uniform", 22),
    "astralite": (6, 8, 0, 80, "uniform", 45), "voidite": (4, 6, 0, 60, "uniform", 60), "star_crystal": (5, 6, 0, 80, "uniform", 35),
}


def worldgen():
    for ore in ORES:
        size, count, low, high, shape, _ = VEINS[ore.id]
        if ore.dimension == "overworld":
            targets = [("stone_ore_replaceables", f"{ore.id}_ore"), ("deepslate_ore_replaceables", f"deepslate_{ore.id}_ore")]
            targets = [({"predicate_type": "minecraft:tag_match", "tag": "minecraft:" + replace}, block) for replace, block in targets]
        elif ore.dimension == "nether":
            targets = [({"predicate_type": "minecraft:tag_match", "tag": "minecraft:base_stone_nether"}, f"{ore.id}_ore")]
        else:
            targets = [({"predicate_type": "minecraft:block_match", "block": "minecraft:end_stone"}, f"{ore.id}_ore")]
        write({"type": "minecraft:ore", "config": {"size": size, "discard_chance_on_air_exposure": 0.0,
               "targets": [{"target": rule, "state": {"Name": MOD + block}} for rule, block in targets]}},
              f"minesla/worldgen/configured_feature/{ore.id}_ore.json")
        write({"feature": f"{MOD}{ore.id}_ore", "placement": [
            {"type": "minecraft:count", "count": count}, {"type": "minecraft:in_square"},
            {"type": "minecraft:height_range", "height": {"type": "minecraft:" + shape, "min_inclusive": {"absolute": low},
                                                           "max_inclusive": {"absolute": high}}},
            {"type": "minecraft:biome"}]}, f"minesla/worldgen/placed_feature/{ore.id}_ore.json")
    for dimension in ("overworld", "nether", "end"):
        write({"type": "neoforge:add_features", "biomes": f"#minecraft:is_{dimension}",
               "features": [f"{MOD}{ore.id}_ore" for ore in ORES if ore.dimension == dimension],
               "step": "underground_ores"}, f"minesla/neoforge/biome_modifier/{dimension}_ores.json")
    path = DATA / "minesla/data_maps/block/mining_xp.json"
    values = json.loads(path.read_text(encoding="utf-8"))["values"]
    values.update({f"#c:ores/{ore.id}": VEINS[ore.id][5] for ore in ORES})
    write({"values": values}, "minesla/data_maps/block/mining_xp.json")


# Tags

SKILL_OF = {"sword": "whirlwind", "dagger": "backstab", "katana": "blade_rush", "battle_axe": "fissure",
            "hammer": "quake", "greatsword": "sword_wave", "spear": "impale", "scythe": "reap"}
BOSS_SKILLS = {"kings_ruin": "kings_ruin", "archmage_eye": "arcane_gaze", "arcane_blade": "arcane_blade", "forge_heart": "forge_heart",
               "ash_reaper": "ash_harvest", "ritual_dagger": "ritual", "horizon_spear": "horizon", "void_fragment": "void_rift",
               "astral_fang": "astral_fangs", "wreck_anchor": "undertow"}
BOSS_SKILLS |= dict([batalha_final.SKILL])
# Armas dos reinos usam a habilidade da arma comum mais parecida.
KINGDOM_SKILLS = {"frostfang": "whirlwind", "glacier_halberd": "fissure"}
KINGDOM_SKILLS |= {"stormneedle": "blade_rush", "lightning_spear": "impale"}  # Trovália
KINGDOM_SKILLS |= solaria.SKILLS
KINGDOM_SKILLS |= realeza.SKILLS
KINGDOM_SKILLS |= {"umbral_scythe": "reap", "nightfang": "backstab"}
KINGDOM_SKILLS |= estelaria.SKILLS
KINGDOM_SKILLS |= cindaria.SKILLS
VANILLA_SKILLS = {"whirlwind": ["#minecraft:swords"], "ground_slam": ["#minecraft:axes"], "storm_dash": ["minecraft:trident"]}
ONE_HANDED = ("sword", "dagger", "katana", "battle_axe")
SLOTS = {"helmet": "head_armor", "chestplate": "chest_armor", "leggings": "leg_armor", "boots": "foot_armor"}


def tags():
    blocks = {ore: [MOD + block for block in blocks_of(ore)] for ore in ORES}
    tag("block/mineable/pickaxe", *[block for ore in ORES for block in blocks[ore]])
    easy = [BY_ID["mithril"], BY_ID["mana_crystal"]]
    tag("block/needs_iron_tool", *[block for ore in easy for block in blocks[ore]])
    tag("block/needs_diamond_tool", *[block for ore in ORES if ore not in easy for block in blocks[ore]])
    for registry in ("block", "item"):
        tag(f"{registry}/ores", *[f"#c:ores/{ore.id}" for ore in ORES], namespace="c")
        for ore in ORES:
            tag(f"{registry}/ores/{ore.id}", *blocks[ore], namespace="c")
    for ore in ORES:
        kind = "ingots" if ore.metal else "gems"
        tag(f"item/{kind}/{ore.id}", MOD + ore.item, namespace="c")
        if ore.metal:
            tag(f"item/raw_materials/{ore.id}", MOD + ore.drop, namespace="c")
    tag("item/ingots", *[f"#c:ingots/{ore.id}" for ore in METALS], namespace="c")
    tag("item/raw_materials", *[f"#c:raw_materials/{ore.id}" for ore in METALS], namespace="c")
    tag("item/gems", *[f"#c:gems/{ore.id}" for ore in CRYSTALS], namespace="c")

    for kind in TOOLS:
        tag(f"item/{kind}s", *[f"{MOD}{ore.id}_{kind}" for ore in METALS])
    for piece, slot in SLOTS.items():
        tag(f"item/{slot}", *[f"{MOD}{ore.id}_{focus}_{piece}" for ore in ORES for focus in CORES], f"{MOD}nevaria_guard_{piece}",
            f"{MOD}trovalia_guard_{piece}", f"{MOD}{solaria.GUARD}_{piece}", f"{MOD}umbralia_guard_{piece}",
            f"{MOD}{estelaria.GUARD}_{piece}", f"{MOD}{cindaria.GUARD}_{piece}")
    for kind in WEAPONS:
        tag(f"item/weapon/{kind}", *[f"{MOD}{ore.id}_{kind}" for ore in METALS], namespace="minesla")
    tag("item/weapons", *[f"#{MOD}weapon/{kind}" for kind in WEAPONS], f"#{MOD}weapon/boss", f"#{MOD}weapon/kingdom", namespace="minesla")
    tag("item/weapon/kingdom", *[MOD + weapon for weapon in KINGDOM_SKILLS], namespace="minesla")
    tag("item/freeze_immune_wearables", *[f"{MOD}nevaria_guard_{piece}" for piece in SLOTS])
    meats = ("beef", "mutton", "rabbit")
    tag("item/northern_meat", *["minecraft:" + cooked + meat for meat in meats for cooked in ("", "cooked_")], namespace="minesla")
    pies = ("beef", "porkchop", "mutton", "chicken", "rabbit")
    tag("item/pie_meat", *["minecraft:" + cooked + meat for meat in pies for cooked in ("", "cooked_")], namespace="minesla")
    tag("item/skewer_meat", *solaria.SKEWER_MEAT, namespace="minesla")
    tag("item/weapon/boss", *[MOD + weapon for weapon in BOSS_WEAPONS], namespace="minesla")
    skills = {name: list(items) for name, items in VANILLA_SKILLS.items()}
    for kind, skill in SKILL_OF.items():
        skills.setdefault(skill, []).append(f"#{MOD}weapon/{kind}")
    for weapon, skill in BOSS_SKILLS.items():
        skills[skill] = [MOD + weapon]
    for weapon, skill in missao.SKILLS.items():
        skills.setdefault(skill, []).append(MOD + weapon)
    for weapon, skill in KINGDOM_SKILLS.items():
        skills[skill].append(MOD + weapon)
    for skill, items in skills.items():
        tag(f"item/skill/{skill}", *items, namespace="minesla")
    tag("item/one_handed", "#minecraft:swords", "#minecraft:axes", *[f"#{MOD}weapon/{kind}" for kind in ONE_HANDED],
        *[MOD + weapon for weapon in estelaria.ONE_HANDED],
        *[MOD + weapon for weapon in ("arcane_blade", "ritual_dagger", "void_fragment", "astral_fang", "frostfang", "stormneedle", "nightfang", *solaria.ONE_HANDED, *realeza.ONE_HANDED, *missao.ONE_HANDED, *cindaria.ONE_HANDED)],
        namespace="minesla")
    # "sword" traz Repulsão, Pilhagem e Alcance; "sharp_weapon", Afiação e semelhantes.
    for enchantable in ("sword", "sharp_weapon", "weapon", "fire_aspect", "durability", "vanishing"):
        tag(f"item/enchantable/{enchantable}", f"#{MOD}weapons")
    tag("damage_type/no_knockback", MOD + "spell", MOD + "enchantment")
    write({"message_id": "minesla.spell", "scaling": "never", "exhaustion": 0.1}, "minesla/damage_type/spell.json")


# Textos

ARCANE_PT = {"helmet": "Arcano", "chestplate": "Arcano", "leggings": "Arcanas", "boots": "Arcanas"}
SPELLS = {
    "fireball": ("Bola de Fogo", "Explode, queima e abre um buraco.", "Fireball", "Explodes, burns and blows a hole."),
    "flame_step": ("Passo Flamejante", "Avança deixando um rastro de fogo.", "Flame Step", "Dash forward, leaving a trail of fire."),
    "flame_wall": ("Muralha de Chamas", "Uma parede de fogo por 8 s.", "Flame Wall", "A wall of fire for 8 s."),
    "igneous_lance": ("Lança Ígnea", "Atravessa os inimigos e explode na parede.", "Igneous Lance", "Pierces enemies and explodes on walls."),
    "eruption": ("Erupção", "O chão explode três vezes sob o alvo.", "Eruption", "The ground bursts three times under the target."),
    "meteor": ("Meteoro", "Uma rocha em chamas cai do céu.", "Meteor", "A burning rock falls from the sky."),
    "ice_shards": ("Estilhaço", "Três lascas que deixam o alvo lento.", "Ice Shards", "Three shards that slow the target."),
    "frozen_ground": ("Chão Congelado", "Congela a água e prende quem pisar.", "Frozen Ground", "Freezes water and slows whoever steps in."),
    "glacial_shield": ("Escudo Glacial", "Absorve dano e congela quem bater em você.", "Glacial Shield", "Absorbs damage and freezes attackers."),
    "ice_prison": ("Prisão de Gelo", "Prende o alvo por 3 s e estilhaça.", "Ice Prison", "Traps the target for 3 s, then shatters."),
    "blizzard": ("Nevasca", "Tempestade de neve que fere e congela.", "Blizzard", "A snowstorm that hurts and freezes."),
    "avalanche": ("Avalanche", "Neve e gelo atropelam tudo à frente.", "Avalanche", "Snow and ice run over everything ahead."),
    "spark": ("Faísca", "Raio rápido e barato.", "Spark", "A quick, cheap bolt."),
    "thunder_dash": ("Investida Trovejante", "Avança ferindo quem estiver no caminho.", "Thunder Dash", "Dash, hurting everyone in the way."),
    "chain_lightning": ("Corrente de Raios", "Salta entre até 6 inimigos.", "Chain Lightning", "Jumps between up to 6 enemies."),
    "static_field": ("Campo Estático", "Dá choques em quem entrar na área.", "Static Field", "Shocks whoever enters the area."),
    "storm": ("Tempestade", "Raios caem na área por 8 s.", "Storm", "Lightning strikes the area for 8 s."),
    "judgment": ("Julgamento", "Um raio gigante depois de uma breve carga.", "Judgment", "A giant bolt after a short charge."),
    "void_orb": ("Esfera do Vazio", "Lenta, mas arranca blocos e puxa inimigos.", "Void Orb", "Slow, but rips out blocks and pulls enemies."),
    "teleport": ("Teleporte", "Leva você até 16 blocos à frente.", "Teleport", "Takes you up to 16 blocks ahead."),
    "pull": ("Atração", "Puxa os inimigos à frente até você.", "Pull", "Drags enemies ahead to you."),
    "life_drain": ("Drenar Vida", "Feixe que fere e cura você.", "Life Drain", "A beam that hurts and heals you."),
    "rift": ("Fenda", "Rasgo no chão que puxa e fere.", "Rift", "A tear that pulls and hurts."),
    "black_hole": ("Buraco Negro", "Suga inimigos e blocos e depois explode.", "Black Hole", "Swallows enemies and blocks, then explodes."),
}
SKILLS = {
    "backstab": ("Golpe das Sombras", "Aparece nas costas do alvo e acerta um crítico.", "Shadow Strike", "Appears behind the target for a critical hit."),
    "blade_rush": ("Corte Relâmpago", "Atravessa os inimigos cortando todos.", "Blade Rush", "Dashes through enemies, cutting them all."),
    "fissure": ("Racha-Chão", "Racha o chão em linha reta.", "Fissure", "Splits the ground in a straight line."),
    "quake": ("Terremoto", "Impacto enorme que quebra blocos e atordoa.", "Quake", "A huge impact that breaks blocks and stuns."),
    "sword_wave": ("Onda Cortante", "Golpe carregado que lança uma onda de energia.", "Sword Wave", "A charged blow that launches an energy wave."),
    "impale": ("Empalar", "Corre com a lança, arrasta e arremessa.", "Impale", "Charges with the spear, dragging and throwing."),
    "reap": ("Colheita", "Puxa os inimigos, corta e recupera vida.", "Reap", "Pulls enemies in, cuts and restores health."),
}
SKILLS |= {
    "kings_ruin": ("Ruína", "Lança os inimigos e ergue uma fileira de lápides.", "Ruin", "Launches enemies and raises a row of tombstones."),
    "arcane_gaze": ("Olhar Arcano", "Orbes das quatro escolas perseguem o alvo.", "Arcane Gaze", "Orbs of all four schools chase the target."),
    "arcane_blade": ("Lâmina Voadora", "A lâmina voa até o alvo e volta para a mão.", "Flying Blade", "The blade flies to the target and returns."),
    "forge_heart": ("Coração Partido", "O impacto abre três fendas de lava.", "Broken Heart", "The impact opens three lava fissures."),
    "ash_harvest": ("Ceifa Ardente", "Um arco largo que deixa cinzas queimando.", "Burning Harvest", "A wide arc that leaves burning ash."),
    "ritual": ("Pacto de Sangue", "Gasta 15% da vida: +40% de dano por 12 s.", "Blood Pact", "Spends 15% health: +40% damage for 12 s."),
    "horizon": ("Além do Horizonte", "Arremessa a lança e leva você até onde ela cair.", "Beyond the Horizon", "Throws the spear and takes you where it lands."),
    "void_rift": ("Rasgo no Ar", "Abre uma fenda que suga os inimigos.", "Torn Air", "Opens a rift that sucks enemies in."),
    batalha_final.SKILL[1]: batalha_final.SKILL_TEXT,
    "astral_fangs": ("Bote Estelar", "Seis golpes rápidos que envenenam com luz.", "Star Strike", "Six quick strikes that poison with light."),
    "undertow": ("Ressaca", "Fisga quem está à frente, puxa para perto e solta a âncora em cima, erguendo gêiseres.",
                 "Undertow", "Hooks everyone ahead, drags them in and drops the anchor on them, raising geysers."),
}
# arma: nome e frase em português, nome e frase em inglês
BOSS_TEXT = {
    "kings_ruin": ("Ruína do Rei", "Forjada com as lápides do próprio reino.", "King's Ruin", "Forged from the tombstones of his own kingdom."),
    "archmage_eye": ("Olho do Arquimago", "Ele ainda olha em volta.", "Archmage's Eye", "It still looks around."),
    "arcane_blade": ("Lâmina Arcana", "Nunca toca a mão que a segura.", "Arcane Blade", "It never touches the hand that holds it."),
    "forge_heart": ("Coração da Forja", "Bate uma vez por minuto.", "Forge Heart", "It beats once a minute."),
    "ash_reaper": ("Ceifadora de Cinzas", "O fio nunca esfriou.", "Ash Reaper", "The edge never went cold."),
    "ritual_dagger": ("Adaga do Ritual", "Cobra antes de dar.", "Ritual Dagger", "It charges before it gives."),
    "horizon_spear": ("Lança do Horizonte", "Está sempre um pouco mais adiante.", "Horizon Spear", "Always a little further ahead."),
    "void_fragment": ("Fragmento do Vazio", "A ponta quebrou, mas não caiu.", "Void Fragment", "The tip broke, but it never fell."),
    batalha_final.SKILL[0]: batalha_final.WEAPON_TEXT,
    "astral_fang": ("Presa Astral", "Uma de um par. Use as duas.", "Astral Fang", "One of a pair. Use both."),
    "wreck_anchor": ("Âncora do Naufrágio", "O navio afundou. Ela já estava lá embaixo.", "Wreck Anchor", "The ship sank. It was already down there."),
}
KINGDOM_TEXT = {
    "frostfang": ("Presa de Gelo", "Quem ela morde demora a fugir.", "Frostfang", "Whoever it bites is slow to flee."),
    "glacier_halberd": ("Alabarda da Geleira", "Cortada do gelo que nunca derreteu.", "Glacier Halberd", "Cut from ice that never melted."),
}
KINGDOM_TEXT |= {
    "stormneedle": ("Agulha da Tempestade", "Costura o céu ao chão.", "Stormneedle", "It stitches the sky to the ground."),
    "lightning_spear": ("Lança do Raio", "O trovão chega depois dela.", "Lightning Spear", "Thunder arrives after it."),
    "umbral_scythe": ("Foice Umbral", "O que ela corta vem mais perto.", "Umbral Scythe", "Whatever it cuts comes closer."),
    "nightfang": ("Presa da Noite", "Fere mais quem não a vê chegar.", "Nightfang", "It bites deeper when unseen."),
}
KINGDOM_TEXT |= solaria.WEAPON_TEXT
KINGDOM_TEXT |= realeza.TEXTS
KINGDOM_TEXT |= estelaria.WEAPON_TEXT
KINGDOM_TEXT |= cindaria.WEAPON_TEXT
BOSS_TEXT |= missao.WEAPON_TEXT
BOSS_NAMES = {
    "tomb_king": ("Rei Sepulcral", "Tomb King"), "corrupted_archmage": ("Arquimago Corrompido", "Corrupted Archmage"),
    "magma_colossus": ("Colosso de Magma", "Magma Colossus"), "ash_priestess": ("Sacerdotisa das Cinzas", "Priestess of Ashes"),
    "void_guardian": ("Guardião do Vazio", "Void Guardian"), "astral_serpent": ("Serpente Astral", "Astral Serpent"),
    "drowned_admiral": ("Almirante Afogado", "Drowned Admiral"),
    **missao.BOSS_NAMES,
}
OTHER = {
    "item.minesla.northern_stew": ("Ensopado do Norte", "Northern Stew"),
    "item.minesla.honey_bread": ("Pão de Mel", "Honey Bread"),
    "effect.minesla.warmth": ("Aconchego", "Warmth"),
    "item.minesla.meat_pie": ("Torta de Carne", "Meat Pie"),
    "item.minesla.silver_cheese": ("Queijo Prateado", "Silver Cheese"),
    "item.minesla.fruit_juice": ("Suco de Frutas", "Fruit Juice"),
    "effect.minesla.second_wind": ("Fôlego", "Second Wind"),
    "block.minesla.boss_altar": ("Altar do Boss", "Boss Altar"),
    "block.minesla.arena_barrier": ("Barreira da Arena", "Arena Barrier"),
    "block.minesla.dungeon_seal": ("Selo da Sala", "Room Seal"),
    "block.minesla.dungeon_gate": ("Portão da Sala", "Room Gate"),
    "item.minesla.leather_backpack": ("Mochila de Couro", "Leather Backpack"),
    "item.minesla.mithril_backpack": ("Mochila de Mithril", "Mithril Backpack"),
    "item.minesla.voidite_backpack": ("Mochila do Vazio", "Void Backpack"),
    "tooltip.minesla.backpack.space": ("%s de %s espaços ocupados", "%s of %s slots used"),
    "stat.minesla.dexterity.effect": ("+%s%% atq., +%s%% andar", "+%s%% atk., +%s%% speed"),
    "stat.minesla.dexterity.desc": ("Os ataques recarregam mais rápido, e você anda e corre mais rápido, até 4x.",
                                    "Attacks recharge faster, and you walk and run faster, up to 4x."),
    "hud.minesla.damage_total": ("dano", "damage"),
    "key.minesla.speed": ("Velocidade (toque ou segure e gire a roda)", "Speed (tap, or hold and scroll)"),
    "message.minesla.speed.on": ("Velocidade extra ligada, até %sx", "Extra speed on, up to %sx"),
    "message.minesla.speed.off": ("Velocidade extra desligada", "Extra speed off"),
    "message.minesla.speed.none": ("Gaste pontos em Destreza para andar mais rápido", "Spend points on Dexterity to move faster"),
    "key.minesla.backpack": ("Abrir mochila", "Open backpack"),
    "message.minesla.backpack.none": ("Você não tem uma mochila", "You have no backpack"),
    "message.minesla.room.fight": ("Sala trancada. Onda %s de %s, inimigos vivos: %s", "Room locked. Wave %s of %s, enemies left: %s"),
    "message.minesla.room.clear": ("Sala vencida. As saídas abriram", "Room cleared. The exits are open"),
    "itemGroup.minesla.main": ("Minesla: materiais", "Minesla: Materials"),
    "itemGroup.minesla.weapons": ("Minesla: armas", "Minesla: Weapons"),
    "itemGroup.minesla.armor": ("Minesla: armaduras", "Minesla: Armor"),
    "itemGroup.minesla.magic": ("Minesla: cajados", "Minesla: Staves"),
    "itemGroup.minesla.utility": ("Minesla: ferramentas e mochilas", "Minesla: Tools and Backpacks"),
    "itemGroup.minesla.creatures": ("Minesla: criaturas", "Minesla: Creatures"),
    "effect.minesla.blood_pact": ("Pacto de Sangue", "Blood Pact"),
    "effect.minesla.starlight": ("Luz Estelar", "Starlight"),
    "entity.minesla.hazard": ("Perigo", "Hazard"),
    "entity.minesla.boss_shot": ("Disparo", "Shot"),
    "item.minesla.war_core": ("Núcleo de Guerra", "War Core"),
    "item.minesla.arcane_core": ("Núcleo Arcano", "Arcane Core"),
    "key.minesla.spell_wheel": ("Roda de magias (segurar)", "Spell wheel (hold)"),
    "gui.minesla.spell.info": ("%s de mana, recarga de %s s", "%s mana, %s s cooldown"),
    "minesla.set_power.endurance": ("Roll, parry e habilidades gastam %s%% menos energia", "Rolls, parries and skills cost %s%% less energy"),
    "minesla.set_power.thrift": ("Magias gastam %s%% menos mana", "Spells cost %s%% less mana"),
    "minesla.set_power.haste": ("Magias recarregam %s%% mais rápido", "Spells cool down %s%% faster"),
    "minesla.set_power.skill": ("Habilidades de arma causam +%s%% de dano", "Weapon skills deal +%s%% damage"),
    "minesla.set_power.execute": ("+%s%% de dano em quem tem menos da metade da vida", "+%s%% damage to targets below half health"),
    "minesla.set_power.combo": ("Todo 3º golpe é um crítico garantido", "Every 3rd hit is a guaranteed critical"),
    "minesla.set_power.spell_combo": ("Toda 3ª magia sai com +%s%% de poder", "Every 3rd spell has +%s%% power"),
    "attribute.minesla.damage_cut": ("Corte de dano (depois da Defesa)", "Damage Cut (after Defense)"),
    "minesla.set_power.burn": ("Incendeia, e causa +%s%% de dano em quem está em chamas", "Sets targets ablaze, with +%s%% damage to burning ones"),
    "minesla.set_power.leech": ("Cura %s%% do dano que você causa", "Heals %s%% of the damage you deal"),
    "minesla.set_power.thorns": ("Devolve %s%% do golpe a quem bater de perto", "Returns %s%% of melee hits to the attacker"),
    "minesla.set_power.last_stand": ("Com menos de 40%% da vida, recebe %s%% menos dano", "Below 40%% health, take %s%% less damage"),
    "minesla.set_power.mana_shield": ("%s%% do dano recebido sai da mana", "%s%% of damage taken is paid with mana"),
    "minesla.set_power.parry_heal": ("Um parry perfeito cura %s%% da vida", "A perfect parry heals %s%% of your health"),
    "tooltip.minesla.set": ("Conjunto (%s de 4 vestidas)", "Set (%s of 4 worn)"),
    "tooltip.minesla.set.pair": ("Com 2 peças:", "With 2 pieces:"),
    "tooltip.minesla.set.full": ("Com 4 peças, também:", "With 4 pieces, also:"),
    "tooltip.minesla.staff.power": ("Poder das magias: %s%%", "Spell power: %s%%"),
    "tooltip.minesla.spell.cost": (" (%s de mana)", " (%s mana)"),
    "attribute.minesla.mana_regen": ("Regeneração de mana", "Mana Regeneration"),
    "effect.minesla.glacial_shield": ("Escudo Glacial", "Glacial Shield"),
    "stat.minesla.magic.desc": ("Aumenta a mana e o poder das magias dos cajados.", "Increases mana and the power of staff spells."),
    "gamerule.mineslaSkillsBreakBlocks": ("Habilidades e magias quebram blocos", "Skills and spells break blocks"),
    "death.attack.minesla.spell": ("%1$s foi morto por magia", "%1$s was killed by magic"),
    "death.attack.minesla.spell.player": ("%1$s foi morto pela magia de %2$s", "%1$s was killed by %2$s's magic"),
    "death.attack.minesla.spell.item": ("%1$s foi morto pela magia de %2$s com %3$s", "%1$s was killed by %2$s's magic using %3$s"),
}

OTHER |= {
    "item.minesla.mushroom_soup": ("Sopa de Cogumelos", "Mushroom Soup"),
    "item.minesla.purple_jelly": ("Geleia Roxa", "Purple Jelly"),
    "effect.minesla.lucidity": ("Lucidez", "Lucidity"),
    "entity.minesla.witch_flask": ("Frasco da Bruxa", "Witch's Flask"),
}

# Estelária
OTHER |= estelaria.TEXT


ATLAS = {
    "item.minesla.traveler_atlas": ("Atlas do Viajante", "Traveler's Atlas"),
    "gui.minesla.atlas.me": ("Eu", "Me"),
    "gui.minesla.atlas.overworld": ("Mundo", "World"),
    "gui.minesla.atlas.the_nether": ("Nether", "Nether"),
    "gui.minesla.atlas.the_end": ("End", "End"),
    "gui.minesla.atlas.capital": ("Capital", "Capital"),
    "gui.minesla.atlas.city": ("Cidade", "City"),
    "gui.minesla.atlas.quarter": ("Bairro", "District"),
    "gui.minesla.atlas.dungeon": ("Dungeon", "Dungeon"),
    "gui.minesla.atlas.guild": ("Guilda", "Guild"),
    "gui.minesla.atlas.castle": ("Castelo", "Castle"),
    "gui.minesla.atlas.neutral": ("Terra de ninguém", "No man's land"),
    "gui.minesla.atlas.position": ("X %s, Z %s", "X %s, Z %s"),
    "message.minesla.atlas.discovered": ("Marcada no Atlas", "Marked on the Atlas"),
}
DUNGEON_NAMES = {
    "forgotten_crypt": ("Cripta Esquecida", "Forgotten Crypt"), "arcane_tower": ("Torre Arcana", "Arcane Tower"),
    "infernal_forge": ("Forja Infernal", "Infernal Forge"), "cathedral_of_ashes": ("Catedral das Cinzas", "Cathedral of Ashes"),
    "void_sanctuary": ("Santuário do Vazio", "Void Sanctuary"), "broken_observatory": ("Observatório Partido", "Broken Observatory"),
    **missao.NAMES,
}


def lang():
    text = {**OTHER, **ATLAS, **solaria.TEXT, **cindaria.TEXT}
    text.update({f"dungeon.minesla.{name}": value for name, value in DUNGEON_NAMES.items()})
    for ore in ORES:
        text[f"block.minesla.{ore.id}_ore"] = (f"Minério de {ore.pt}", f"{ore.en} Ore")
        if ore in OVERWORLD:
            text[f"block.minesla.deepslate_{ore.id}_ore"] = (f"Minério de {ore.pt} em ardósia-abissal", f"Deepslate {ore.en} Ore")
        if ore.metal:
            text[f"item.minesla.{ore.item}"] = (f"Barra de {ore.pt}", f"{ore.en} Ingot")
            text[f"item.minesla.{ore.drop}"] = (f"{ore.pt} em estado bruto", f"Raw {ore.en}")
            for kind, (pt, en) in {**WEAPONS, **TOOLS}.items():
                text[f"item.minesla.{ore.id}_{kind}"] = (f"{pt} de {ore.pt}", f"{ore.en} {en}")
        else:
            text[f"item.minesla.{ore.item}"] = (ore.pt, ore.en)
        for piece, (pt, en) in PIECES.items():
            text[f"item.minesla.{ore.id}_war_{piece}"] = (f"{pt} de Guerra de {ore.pt}", f"{ore.en} War {en}")
            text[f"item.minesla.{ore.id}_arcane_{piece}"] = (f"{pt} {ARCANE_PT[piece]} de {ore.pt}", f"{ore.en} Arcane {en}")
    for school in SCHOOLS:
        text[f"school.minesla.{school.id}"] = (school.pt, school.en)
        for tier, pt, en in STAFF_TIERS:
            text[f"item.minesla.{tier}_{school.id}_staff"] = (f"Cajado de {school.pt} do {pt}", f"{en}'s {school.en} Staff")
    for name, (pt, pt_lore, en, en_lore) in {**BOSS_TEXT, **KINGDOM_TEXT}.items():
        text[f"item.minesla.{name}"] = (pt, en)
        text[f"item.minesla.{name}.lore"] = (pt_lore, en_lore)
    for name, (pt, en) in BOSS_NAMES.items():
        text[f"entity.minesla.{name}"] = (pt, en)
        text[f"item.minesla.{name}_spawn_egg"] = (f"Ovo de {pt}", f"{en} Spawn Egg")
    for piece, (pt, en) in PIECES.items():
        text[f"item.minesla.nevaria_guard_{piece}"] = (f"{pt} da Guarda de Nevária", f"Nevaria Guard {en}")
        text[f"item.minesla.trovalia_guard_{piece}"] = (f"{pt} da Guarda de Trovália", f"Trovalia Guard {en}")
        text.update(solaria.guard_text(piece, pt, en))
        text.update(cindaria.guard_text(piece, pt, en))
        text[f"item.minesla.umbralia_guard_{piece}"] = (f"{'Capuz' if piece == 'helmet' else pt} da Guarda de Umbrália", f"Umbralia Guard {'Hood' if piece == 'helmet' else en}")
        text.update(estelaria.guard_text(piece, pt, en))
    for name, (pt, en, *_) in {**MOB_NAMES, **WILD}.items():
        text[f"entity.minesla.{name}"] = (pt, en)
        text[f"item.minesla.{name}_spawn_egg"] = (f"Ovo de {pt}", f"{en} Spawn Egg")
    for prefix, table in (("spell", SPELLS), ("skill", SKILLS)):
        for name, (pt, pt_desc, en, en_desc) in table.items():
            text[f"{prefix}.minesla.{name}"] = (pt, en)
            text[f"{prefix}.minesla.{name}.desc"] = (pt_desc, en_desc)
    for index, language in enumerate(("pt_br", "en_us")):
        path = ASSETS / f"lang/{language}.json"
        values = json.loads(path.read_text(encoding="utf-8"))
        # Era o nome da aba única, antes de ela ser separada.
        values.pop("itemGroup.minesla", None)
        values.update({key: value[index] for key, value in text.items()})
        path.write_text(json.dumps(values, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    shutil.rmtree(DATA / "minesla/advancement/recipes", ignore_errors=True)
    recipes()
    loot()
    dungeon_loot()
    quest_dungeon_loot()
    mob_loot()
    wild_loot()
    wild_tags()
    cindaria.tags(tag)
    cindaria.spawns(write)
    structures()
    worldgen()
    tags()
    lang()
    # Estelária
    estelaria.spawns(write)
