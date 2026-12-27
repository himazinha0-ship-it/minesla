"""Tabelas de Cindária para ``gerar_dados.py``: bichos, saques, receitas, tags, textos e onde os bichos nascem."""
from nascimentos_cindaria import SPAWNS

MOD = "minesla:"

# Mesmo formato de ``WILD``.
WILD = {
    "basalt_armadillo": ("Tatu de Basalto", "Basalt Armadillo", True, ["crimson_fungus", "warped_fungus", "nether_wart"], [("porkchop", 1, 2), ("basalt", 1, 3)], []),
    "ash_bat": ("Morcego de Cinza", "Ash Bat", False, [], [("charcoal", 0, 1)], [("blaze_powder", 1, 1, 0.15), ("leather", 1, 1, 0.2)]),
    "lava_serpent": ("Serpente de Lava", "Lava Serpent", False, [], [("magma_cream", 2, 4), ("bone", 2, 4)],
                     [("emerald", 3, 6, 1), ("minesla:sangrite_ingot", 1, 3, 1), ("minesla:ember_crystal", 1, 2, 0.6), ("minesla:infernite_ingot", 1, 1, 0.3)]),
}
MONSTERS = [name for name, row in WILD.items() if not row[2]]
SPAWN_GROUND = ["#minecraft:base_stone_nether", "minecraft:smooth_basalt", "minecraft:magma_block", "minecraft:gravel", "#minecraft:nylium", "minecraft:soul_sand",
                "minecraft:soul_soil"]

GUARD = "cindaria_guard"
SKILLS = {"forge_hammer": "quake", "cinder_blade": "whirlwind"}
ONE_HANDED = ["cinder_blade"]
EMBER_MEAT = [f"minecraft:{meat}" for meat in ("beef", "porkchop", "mutton")]

WEAPON_TEXT = {
    "forge_hammer": ("Malho da Forja", "Já foi bigorna. Cansou de apanhar.", "Forge Hammer", "It used to be an anvil. It got tired of being hit."),
    "cinder_blade": ("Lâmina de Cinza", "Quebrou há muito tempo, e a brasa não deixou cair.", "Cinder Blade", "It broke long ago, and the embers never let it fall."),
}
TEXT = {
    "item.minesla.ember_steak": ("Carne na Brasa", "Ember Steak"),
    "item.minesla.stuffed_pepper": ("Pimenta Recheada", "Stuffed Pepper"),
    "item.minesla.charcoal_bread": ("Pão de Carvão", "Charcoal Bread"),
    "effect.minesla.ashen_skin": ("Pele de Cinza", "Ashen Skin"),
}


def guard_text(piece, pt, en):
    return {f"item.minesla.{GUARD}_{piece}": (f"{pt} da Guarda de Cindária", f"Cindaria Guard {en}")}


def recipes(shaped, shapeless):
    shapeless("ember_steak", [{"tag": MOD + "ember_meat"}, {"item": "minecraft:blaze_powder"}], "minecraft:blaze_powder")
    # O fungo carmesim faz as vezes da pimenta.
    shapeless("stuffed_pepper", [{"item": "minecraft:crimson_fungus"}, {"item": "minecraft:baked_potato"}, {"item": "minecraft:brown_mushroom"}], "minecraft:crimson_fungus")
    shaped("charcoal_bread", ["WCW"], {"W": "minecraft:wheat", "C": "minecraft:charcoal"}, "minecraft:charcoal", "misc", 2)


def tags(tag):
    tag("entity_type/cindaria_monsters", *[MOD + name for name in MONSTERS], namespace="minesla")
    tag("block/cindaria_spawn_on", *SPAWN_GROUND, namespace="minesla")
    tag("item/ember_meat", *EMBER_MEAT, namespace="minesla")


def spawns(write):
    """Acrescenta os bichos aos biomas do jogo, sem substituir os que já nascem lá."""
    for biome, (animals, monsters) in SPAWNS.items():
        write({"type": "neoforge:add_spawns", "biomes": biome,
               "spawners": [{"type": MOD + mob, "weight": weight, "minCount": low, "maxCount": high} for mob, weight, low, high in animals + monsters]},
              f"minesla/neoforge/biome_modifier/cindaria_{biome.partition(':')[2]}.json")
