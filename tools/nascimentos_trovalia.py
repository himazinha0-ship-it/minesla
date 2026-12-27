"""Onde nascem os bichos de Trovália. ``gerar_reinos.py`` lê esta tabela ao montar os biomas do país.

Cada bioma tem uma lista de animais e uma de hostis, em (bicho, peso, mínimo e máximo por grupo).
"""
RAM, HERON, HORSE, LIZARD = "shock_ram", "silver_heron", "wind_horse", "copper_lizard"
FALCON, BOAR, SKELETON, CREEPER = "storm_falcon", "electric_boar", "lightning_skeleton", "storm_creeper"
# O raro nasce em poucos biomas, sempre sozinho e com o mesmo peso do Troll da Neve.
GOLEM = ("broken_copper_golem", 4, 1, 1)

SPAWNS = {
    "thunder_fields": ([(RAM, 16, 2, 4), (HORSE, 6, 2, 4)], [(BOAR, 60, 1, 2), (SKELETON, 80, 1, 3), (CREEPER, 60, 1, 1), GOLEM]),
    "silver_plateau": ([(HERON, 14, 2, 3), (HORSE, 10, 2, 5)], [(FALCON, 50, 1, 2), (SKELETON, 80, 1, 3)]),
    "wind_hills": ([(HORSE, 16, 3, 5), (RAM, 10, 2, 3)], [(FALCON, 60, 1, 2), (BOAR, 40, 1, 2), (SKELETON, 60, 1, 2)]),
    "copper_woods": ([(LIZARD, 18, 2, 4), (RAM, 6, 2, 3)], [(BOAR, 70, 2, 3), (CREEPER, 80, 1, 2), GOLEM]),
    "rain_vale": ([(HERON, 18, 2, 4), (LIZARD, 8, 1, 3)], [(CREEPER, 80, 1, 2), (SKELETON, 80, 1, 3), (BOAR, 40, 1, 2)]),
    "storm_cliffs": ([(RAM, 16, 2, 4), (LIZARD, 6, 1, 2)], [(FALCON, 80, 1, 3), (SKELETON, 80, 1, 3), GOLEM]),
    "high_prairie": ([(HORSE, 16, 3, 6), (RAM, 8, 2, 4), (HERON, 4, 1, 2)], [(BOAR, 70, 2, 3), (FALCON, 40, 1, 2), (CREEPER, 50, 1, 1)]),
    "lightning_grove": ([(LIZARD, 14, 2, 3), (HERON, 6, 1, 2)], [(CREEPER, 90, 1, 2), (SKELETON, 90, 1, 3), (BOAR, 40, 1, 2), GOLEM]),
}
