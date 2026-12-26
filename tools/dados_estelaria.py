"""Tabelas de Estelária para ``gerar_dados.py``: bichos, saques, receitas, tags, nascimentos e textos dos itens."""
from nascimentos_estelaria import SPAWNS

MOD = "minesla:"

# Mesmo formato de ``WILD``.
WILD = {
    "drifting_jellyfish": ("Medusa Flutuante", "Drifting Jellyfish", True, ["chorus_fruit", "glow_berries"], [("minesla:nectar", 1, 2)], [("glow_ink_sac", 1, 1, 0.3)]),
    "eclipse_hunter": ("Caçador do Eclipse", "Eclipse Hunter", False, [], [("ender_pearl", 0, 1)], [("minesla:raw_astralite", 1, 1, 0.15), ("phantom_membrane", 1, 1, 0.2)]),
    "star_whale": ("Baleia Estelar", "Star Whale", False, [], [("amethyst_shard", 4, 9), ("bone", 3, 6)],
                   [("emerald", 3, 7, 1), ("minesla:astralite_ingot", 1, 3, 1), ("minesla:star_crystal", 1, 3, 1), ("minesla:voidite_ingot", 1, 1, 0.3)]),
}
MONSTERS = [name for name, row in WILD.items() if not row[2]]
FLYERS = ["drifting_jellyfish", "star_whale"]

GUARD = "estelaria_guard"
SKILLS = {"astral_rapier": "impale", "eclipse_scythe": "reap"}
ONE_HANDED = ["astral_rapier"]

WEAPON_TEXT = {
    "astral_rapier": ("Florete Astral", "Fino como a luz de uma estrela distante.", "Astral Rapier", "As thin as the light of a distant star."),
    "eclipse_scythe": ("Foice do Eclipse", "Por onde ela passa, falta um pedaço do dia.", "Eclipse Scythe", "Where it passes, a piece of the day is missing."),
}
TEXT = {
    "item.minesla.star_fruit": ("Fruta Estelar", "Star Fruit"),
    "item.minesla.moon_cake": ("Bolo Lunar", "Moon Cake"),
    "item.minesla.nectar": ("Néctar", "Nectar"),
}


def guard_text(piece, pt, en):
    return {f"item.minesla.{GUARD}_{piece}": (f"{pt} da Guarda de Estelária", f"Estelaria Guard {en}")}


def recipes(shaped, shapeless):
    shapeless("star_fruit", [{"item": "minecraft:chorus_fruit"}, {"item": "minecraft:glowstone_dust"}, {"item": "minecraft:sugar"}], "minecraft:chorus_fruit")
    shapeless("nectar", [{"item": "minecraft:glass_bottle"}, {"item": "minecraft:chorus_fruit"}, {"item": "minecraft:glow_berries"}, {"item": "minecraft:sugar"}], "minecraft:chorus_fruit")
    shaped("moon_cake", [" F ", "WEW"], {"F": MOD + "star_fruit", "W": "minecraft:wheat", "E": "minecraft:egg"}, MOD + "star_fruit", "misc", 2)


def spawns(write):
    for biome, (animals, hostile) in SPAWNS.items():
        write({"type": "neoforge:add_spawns", "biomes": biome,
               "spawners": [{"type": MOD + kind, "weight": weight, "minCount": low, "maxCount": high} for kind, weight, low, high in animals + hostile]},
              f"minesla/neoforge/biome_modifier/estelaria_{biome.split(':')[1]}.json")
