"""Onde nascem os bichos de Estelária. ``dados_estelaria.py`` lê ``SPAWNS`` e grava um ``neoforge:add_spawns`` por bioma.

bioma do jogo: ([(animal, peso, mínimo, máximo)], [(hostil, peso, mínimo, máximo)]). Só as ilhas de fora: ``minecraft:the_end``, a ilha
central, é do reino. Lá o enderman do jogo pesa 10. A Baleia Estelar é rara; ``EstelariaSpawns`` ainda recusa a maior parte.
"""
JELLYFISH, HUNTER, WHALE = ("drifting_jellyfish", 10, 2, 4), ("eclipse_hunter", 4, 1, 2), ("star_whale", 1, 1, 1)

SPAWNS = {
    "minecraft:end_highlands": ([JELLYFISH], [HUNTER, WHALE]),
    "minecraft:end_midlands": ([JELLYFISH], [HUNTER, WHALE]),
    "minecraft:end_barrens": ([JELLYFISH], [HUNTER]),
    "minecraft:small_end_islands": ([JELLYFISH], []),
}
