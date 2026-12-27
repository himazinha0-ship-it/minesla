"""Tabelas de Solária para ``gerar_dados.py``: bichos, saques, receitas, tags e textos dos itens."""
MOD = "minesla:"

# Mesmo formato de ``WILD``.
WILD = {
    "pack_camel": ("Camelo de Carga", "Pack Camel", True, ["cactus", "wheat"], [("beef", 1, 3), ("leather", 1, 2)], []),
    "antelope": ("Antílope", "Antelope", True, ["wheat", "apple", "carrot"], [("mutton", 1, 3), ("leather", 0, 1)], []),
    "meerkat": ("Suricato", "Meerkat", True, ["spider_eye", "egg"], [("rabbit", 1, 1), ("rabbit_hide", 0, 1)], []),
    "toucan": ("Tucano", "Toucan", True, ["melon_slice", "apple", "sweet_berries"], [("feather", 1, 2), ("chicken", 1, 1)], []),
    "ember_scorpion": ("Escorpião de Brasa", "Ember Scorpion", False, [], [("spider_eye", 0, 1)], [("blaze_powder", 1, 1, 0.3), ("magma_cream", 1, 1, 0.2)]),
    "hyena": ("Hiena", "Hyena", False, [], [("bone", 0, 2)], [("leather", 1, 1, 0.4)]),
    "fire_lion": ("Leão de Fogo", "Fire Lion", False, [], [("leather", 2, 4), ("bone", 2, 4)],
                  [("emerald", 2, 5, 1), ("minesla:orichalcum_ingot", 1, 3, 1), ("blaze_rod", 1, 2, 1), ("minesla:mana_crystal", 1, 2, 0.5),
                   ("minesla:sangrite_ingot", 1, 1, 0.3)]),
    "mummified_zombie": ("Zumbi Mumificado", "Mummified Zombie", False, [], [("rotten_flesh", 0, 2), ("paper", 0, 2)], [("gold_nugget", 1, 4, 0.3)]),
    "dune_spider": ("Aranha das Dunas", "Dune Spider", False, [], [("string", 0, 2)], [("spider_eye", 1, 1, 0.33)]),
}
MONSTERS = [name for name, row in WILD.items() if not row[2]]
ZOMBIES = ["mummified_zombie"]
ARTHROPODS = ["ember_scorpion", "dune_spider"]
SPAWN_GROUND = ["#minecraft:sand", "#minecraft:terracotta", "minecraft:sandstone", "minecraft:red_sandstone", "minecraft:smooth_sandstone",
                "minecraft:smooth_red_sandstone"]

GUARD = "solaria_guard"
SKILLS = {"solar_scimitar": "blade_rush", "ember_glaive": "reap"}
ONE_HANDED = ["solar_scimitar"]
SKEWER_MEAT = [f"minecraft:cooked_{meat}" for meat in ("beef", "mutton", "chicken", "rabbit", "porkchop")]

WEAPON_TEXT = {
    "solar_scimitar": ("Cimitarra Solar", "Guarda um pouco do meio-dia no fio.", "Solar Scimitar", "It keeps a little of noon along its edge."),
    "ember_glaive": ("Glaive de Brasa", "Chega antes de quem a segura.", "Ember Glaive", "It arrives before the one who holds it."),
}
TEXT = {
    "item.minesla.spiced_skewer": ("Espetinho", "Spiced Skewer"),
    "item.minesla.golden_rice": ("Arroz Temperado", "Golden Rice"),
    "item.minesla.date_sweet": ("Doce de Tâmara", "Date Sweet"),
    "effect.minesla.zest": ("Tempero", "Zest"),
    "tooltip.minesla.fire_ward": ("-%s%% de dano de fogo", "-%s%% fire damage"),
}


def guard_text(piece, pt, en):
    return {f"item.minesla.{GUARD}_{piece}": (f"{pt} da Guarda de Solária", f"Solaria Guard {en}")}


def recipes(shaped, shapeless):
    shapeless("spiced_skewer", [{"item": "minecraft:stick"}, {"tag": MOD + "skewer_meat"}, {"item": "minecraft:beetroot"}], "minecraft:beetroot")
    # As sementes fazem as vezes do arroz, e o dente-de-leão, do açafrão.
    shapeless("golden_rice", [{"item": "minecraft:bowl"}, {"item": "minecraft:wheat_seeds"}, {"item": "minecraft:wheat_seeds"}, {"item": "minecraft:carrot"},
                              {"item": "minecraft:dandelion"}], "minecraft:wheat_seeds")
    shaped("date_sweet", ["SAS"], {"S": "minecraft:sugar", "A": "minecraft:apple"}, "minecraft:sugar", "misc", 2)
