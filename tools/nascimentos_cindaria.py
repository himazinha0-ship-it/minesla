"""Onde nascem os bichos de Cindária, que vivem nos biomas do próprio Nether. Lido por ``dados_cindaria.py``.

SPAWNS = {bioma: ([(animal, peso, mínimo, máximo)], [(hostil, peso, mínimo, máximo)])}, com os biomas do jogo e os bichos sem ``minesla:``.
Os pesos disputam com os do jogo: nos animais, o Lavagante vale 60; nos monstros, a soma vai de 6 na Floresta Carmesim a 168 nos Ermos do Nether.
A Serpente de Lava é rara, e ``WildSpawns`` ainda recusa a maioria das tentativas.
"""
SPAWNS = {
    "minecraft:nether_wastes": ([("basalt_armadillo", 25, 1, 2)], [("ash_bat", 25, 3, 5), ("lava_serpent", 4, 1, 1)]),
    "minecraft:basalt_deltas": ([("basalt_armadillo", 60, 1, 3)], [("ash_bat", 50, 3, 5), ("lava_serpent", 5, 1, 1)]),
    "minecraft:soul_sand_valley": ([], [("ash_bat", 10, 3, 4), ("lava_serpent", 2, 1, 1)]),
    "minecraft:crimson_forest": ([("basalt_armadillo", 15, 1, 2)], []),
}
