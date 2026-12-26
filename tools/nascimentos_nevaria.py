"""Onde nascem os bichos de Nevária: bioma: (animais, hostis), cada um como (nome, peso, mínimo, máximo)."""


def animals(*names):
    return [(name, 14, 2, 4) for name in names]


ZOMBIE, SPIDER = ("frozen_zombie", 90, 2, 3), ("ice_spider", 90, 2, 3)
WOLF, BEAR, TROLL = ("ice_wolf", 60, 3, 5), ("cave_bear", 28, 1, 2), ("snow_troll", 4, 1, 1)

SPAWNS = {
    "boreal_grove": (animals("moose", "giant_hare"), [WOLF, BEAR]),
    "crystal_tundra": (animals("musk_ox", "penguin"), [ZOMBIE, SPIDER]),
    "hot_springs_vale": (animals("musk_ox", "giant_hare", "moose"), [BEAR]),
    "blue_taiga": (animals("moose", "giant_hare"), [WOLF, SPIDER]),
    "frozen_peaks": (animals("musk_ox"), [TROLL, WOLF]),
    "frost_field": (animals("musk_ox", "penguin", "giant_hare"), [ZOMBIE, WOLF]),
    "frozen_marsh": (animals("penguin", "moose"), [ZOMBIE, SPIDER]),
    "ancestral_forest": (animals("moose", "giant_hare"), [BEAR, TROLL]),
}
