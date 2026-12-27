"""Onde nascem os bichos de Solária. Lido por ``gerar_reinos.py``.

SPAWNS = {bioma: ([(animal, peso, mínimo, máximo)], [(hostil, peso, mínimo, máximo)])}, com os ids sem ``minesla:``.
Como em Nevária, o peso de um hostil comum é 90 e o do bando, 60; o Leão de Fogo é raro.
"""
CAMEL, ANTELOPE, MEERKAT, TOUCAN = ("pack_camel", 10, 1, 3), ("antelope", 14, 3, 6), ("meerkat", 12, 4, 7), ("toucan", 14, 2, 4)
SCORPION, HYENA, LION = ("ember_scorpion", 90, 1, 2), ("hyena", 60, 3, 5), ("fire_lion", 4, 1, 1)
MUMMY, SPIDER = ("mummified_zombie", 90, 2, 3), ("dune_spider", 90, 1, 3)

SPAWNS = {
    "ember_savanna": ([ANTELOPE, MEERKAT], [HYENA, LION]),
    "red_dunes": ([CAMEL, MEERKAT], [SPIDER, SCORPION, MUMMY]),
    "oasis": ([CAMEL, TOUCAN], [HYENA]),
    "golden_canyon": ([MEERKAT, CAMEL], [MUMMY, LION]),
    "wheat_fields": ([ANTELOPE, CAMEL], [HYENA]),
    "ruby_woods": ([TOUCAN, ANTELOPE], [HYENA, SPIDER]),
    "glass_desert": ([CAMEL], [SCORPION, MUMMY, LION]),
    "palm_coast": ([TOUCAN, MEERKAT], [SPIDER]),
}
