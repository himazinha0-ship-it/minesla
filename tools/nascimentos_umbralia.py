"""Onde nascem os bichos de Umbrália. ``gerar_reinos.py`` lê ``SPAWNS``.

bioma: ([(animal, peso, mínimo, máximo)], [(hostil, peso, mínimo, máximo)]). A Árvore Desperta é rara, por isso pesa pouco.
"""

SPAWNS = {
    "violet_woods": ([("violet_deer", 12, 2, 4), ("owl", 8, 1, 2)], [("night_panther", 40, 1, 1), ("shadow_spider", 50, 1, 2), ("awakened_tree", 6, 1, 1)]),
    "mist_swamp": ([("glow_toad", 14, 2, 4), ("giant_snail", 6, 1, 2)], [("marsh_witch", 40, 1, 1), ("fungal_zombie", 60, 1, 3)]),
    "mushroom_grove": ([("giant_snail", 12, 1, 3), ("glow_toad", 6, 1, 3)], [("fungal_zombie", 80, 2, 4), ("shadow_spider", 30, 1, 2)]),
    "whispering_forest": ([("owl", 12, 1, 3), ("violet_deer", 8, 2, 3)], [("shadow_spider", 60, 1, 3), ("night_panther", 40, 1, 1), ("awakened_tree", 10, 1, 1)]),
    "lantern_vale": ([("violet_deer", 10, 2, 4), ("glow_toad", 10, 2, 3), ("owl", 5, 1, 2)], [("shadow_spider", 30, 1, 1), ("fungal_zombie", 30, 1, 2)]),
    "black_marsh": ([("glow_toad", 10, 2, 4), ("giant_snail", 8, 1, 2)], [("marsh_witch", 60, 1, 2), ("fungal_zombie", 50, 1, 3), ("shadow_spider", 20, 1, 1)]),
    "willow_hills": ([("violet_deer", 14, 3, 5), ("owl", 6, 1, 2)], [("night_panther", 60, 1, 2), ("awakened_tree", 6, 1, 1)]),
    "night_garden": ([("violet_deer", 8, 2, 3), ("owl", 8, 1, 2), ("giant_snail", 8, 1, 2), ("glow_toad", 6, 1, 3)], [("night_panther", 30, 1, 1), ("shadow_spider", 30, 1, 2), ("marsh_witch", 15, 1, 1)]),
}
