"""Armas, comidas e armadura da guarda de Solária, usadas por ``gerar_itens.py`` e ``gerar_armaduras.py``."""
from conteudo import BY_ID, DARK, GOLD, LEATHER, SOLARIA, WOOD
from modelagem import Material, Model, ramp

C = 8
EDGE = Material("ember_edge", ramp("#ff8c18", "#ffb83c", "#ffe07c", "#fffbe0"), "glow", glow=True)
BLADE = Material("solar_blade", ramp("#8c2406", "#c4400a", "#ee6614", "#ff8e30", "#ffc46c"))
GRILLED = Material("grilled", ramp("#3a1408", "#5e2610", "#8a401c", "#b4602c", "#d88a4c"), "bone")
PEPPER = Material("pepper", ramp("#7c0c0c", "#b01814", "#dc3420", "#f86c44"), "bone")
HERB = Material("herb", ramp("#1c4a18", "#2e6c24", "#489038", "#74b858"), "bone")
RICE = Material("rice", ramp("#c48a14", "#e4ac24", "#f8cc48", "#ffe484", "#fff6c8"), "bone")
DATE = Material("date", ramp("#2c100a", "#4a1e10", "#6c301a", "#8e4828", "#b46c40"), "crystal")
PLATE = Material("plate", ramp("#8a4c24", "#b06a34", "#d08c4c", "#e8b074", "#fcd8a4"), "bone")
SUGAR = Material("sugar", ramp("#d0c8bc", "#e8e2d8", "#f8f4ee", "#ffffff"), "bone")


# Armas

def solar_scimitar():
    """Lâmina larga que se curva para trás, com um sol na guarda."""
    m = Model()
    m.center(C, -0.4, C, 1.4, 4.8, 1.4, SOLARIA.cloth).center(C, -2, C, 2.2, 1.8, 2.2, GOLD).center(C + 0.7, -2.6, C, 1.6, 1.4, 1.6, GOLD, ("z", 22.5))
    m.center(C, 4.2, C, 6.4, 1.2, 1.8, GOLD).mirror_x((C - 4.2, 4, C - 0.6), (C - 2.8, 6, C + 0.6), GOLD, ("z", 22.5))
    m.center(C, 3.4, C, 2.6, 2.6, 2.4, GOLD).center(C, 3.4, C, 2.6, 2.6, 2.3, GOLD, ("z", 45)).center(C, 4, C, 1.4, 1.4, 2.8, SOLARIA.glow, ("z", 45))
    x = 0.0
    for i, (wide, tall) in enumerate(((2.4, 3.4), (2.8, 3.4), (3.4, 3.4), (3.8, 3.2), (3, 2.8))):
        y = 5.4 + i * 3
        m.center(C + x, y, C, wide, tall, 0.8, BLADE).center(C + x - wide / 2, y, C, 1.3, tall, 0.5, EDGE).center(C + x + wide * 0.2, y + 0.4, C, 0.6, tall - 0.8, 1.1, SOLARIA.main)
        x += (0.1, 0.35, 0.8, 1.4, 0)[i]
    m.center(C + x + 0.9, 19.4, C, 2.2, 2.8, 0.7, BLADE, ("z", -45)).center(C + x + 0.1, 19.8, C, 1.2, 3, 0.45, EDGE, ("z", -45))
    return m, 0.92


def ember_glaive():
    """Haste comprida com uma lâmina larga de brasa e borlas vermelhas."""
    m = Model()
    m.center(C, -15, C, 1.3, 30, 1.3, WOOD).center(C, -16, C, 2, 2, 2, GOLD).center(C, -3, C, 1.7, 7, 1.7, SOLARIA.cloth)
    for y in (-7, 5.4, 11):
        m.center(C, y, C, 1.9, 0.9, 1.9, GOLD)
    m.center(C, 13.4, C, 3, 2.4, 2.6, GOLD).center(C, 13.8, C, 1.6, 1.6, 3, SOLARIA.glow, ("z", 45))
    m.mirror_x((C - 2.6, 8.6, C - 0.5), (C - 1.4, 13.6, C + 0.5), SOLARIA.accent, ("z", -22.5))
    x = 0.0
    for i, (wide, tall) in enumerate(((3, 3.4), (4.2, 3.4), (4.4, 3.4), (3.4, 3))):
        y = 15.4 + i * 3
        m.center(C + x, y, C, wide, tall, 0.9, BLADE).center(C + x - wide / 2, y, C, 1.5, tall, 0.55, EDGE).center(C + x + wide * 0.14, y + 0.4, C, 0.8, tall - 0.8, 1.2, SOLARIA.main)
        x += (0, 0.3, 0.8, 0)[i]
    # Gancho nas costas da lâmina e a ponta.
    m.center(C + 2.6, 18.6, C, 2.6, 1.4, 0.7, BLADE, ("z", 45)).center(C + x + 0.5, 26.4, C, 2.3, 2.9, 0.7, BLADE, ("z", -22.5)).center(C + x - 0.4, 26.6, C, 1.3, 3, 0.45, EDGE, ("z", -22.5))
    return m, 1.05


# Comidas

def spiced_skewer():
    m = Model()
    m.center(C, -4, C, 0.9, 25, 0.9, WOOD)
    for y, wide, tall, material, turn in ((2.2, 4.4, 3.2, GRILLED, 22.5), (5.6, 4, 1.6, PEPPER, 0), (7.4, 4.8, 3.4, GRILLED, -22.5), (11, 4.2, 1.5, HERB, 0), (12.7, 4.4, 3.2, GRILLED, 45), (16.1, 3.2, 1.6, PEPPER, 0)):
        m.center(C, y, C, wide, tall, wide, material, ("y", turn) if turn else None)
    for y in (3.4, 8.8, 14):
        m.center(C, y, C, 5, 0.6, 1.2, DARK, ("y", 45))
    return m


def golden_rice():
    m = Model()
    m.center(C, 2, C, 6, 1.4, 6, PLATE).center(C, 3.2, C, 9, 1.6, 9, PLATE).center(C, 4.6, C, 12, 2.4, 12, PLATE).center(C, 5.4, C, 12.4, 0.9, 12.4, SOLARIA.accent)
    m.center(C, 6.8, C, 10.4, 1.4, 10.4, RICE).center(C, 8, C, 8, 1.6, 8, RICE, ("y", 22.5)).center(C, 9.4, C, 5, 1.4, 5, RICE)
    for x, z, material in ((5, 6, PEPPER), (10.6, 9.6, PEPPER), (9.8, 5, HERB), (5.4, 10.4, HERB), (8, 8.6, BY_ID["orichalcum"].main)):
        m.center(x, 8.6 if material is not BY_ID["orichalcum"].main else 10.4, z, 1.5, 1, 1.5, material, ("y", 45))
    m.box((11.4, 7, 7.4), (12.4, 14, 8.4), GOLD, ("z", -22.5))
    return m


def date_sweet():
    m = Model()
    m.center(C, 2, C, 12, 1, 9, PLATE).center(C, 2.8, C, 12.6, 0.8, 9.6, GOLD)
    for x, y, z, turn in ((5, 3.4, 6.4, 22.5), (10.8, 3.4, 6.2, -22.5), (5.4, 3.4, 10, -22.5), (10.6, 3.4, 10, 22.5), (8, 6, 8, 0)):
        m.center(x, y, z, 4.6, 2.8, 3, DATE, ("y", turn) if turn else None).center(x, y + 2.6, z, 3, 0.6, 1.4, SUGAR, ("y", turn) if turn else None)
    m.center(8, 9, 8, 1.4, 1.2, 1.4, HERB, ("y", 45))
    return m


# Armadura

def solaria_guard():
    """A guarda de Solária: turbante creme com um sol, placas de arenito dourado e panos vermelhos."""
    from gerar_armaduras import ARMS, BODY, BOOTS, HEAD, LEGS, both, pair
    m = Model()
    gold, red, glow, cream = SOLARIA.main, SOLARIA.accent, SOLARIA.glow, SOLARIA.cloth
    # Turbante enrolado sobre um elmo pontudo, com véu na nuca.
    m.box((-4.7, 28.4, -4.8), (4.7, 31, 4.8), gold, bone=HEAD)
    m.box((-5.6, 29, -5.6), (5.6, 31.4, 5.6), cream, bone=HEAD).box((-5.2, 31, -5.2), (5.2, 32.8, 5.2), cream, ("y", 22.5), bone=HEAD).box((-3.8, 32.6, -3.8), (3.8, 34.2, 3.8), cream, bone=HEAD)
    m.box((-5.8, 30, -5.8), (5.8, 30.9, 5.8), red, bone=HEAD).box((-1.6, 34, -1.6), (1.6, 35.6, 1.6), gold, bone=HEAD).box((-0.7, 35.4, -0.7), (0.7, 38.4, 0.7), gold, bone=HEAD)
    m.box((-1.7, 29.4, -6.4), (1.7, 32.8, -5.6), gold, bone=HEAD).box((-1.7, 29.4, -6.3), (1.7, 32.8, -5.5), gold, ("z", 45), bone=HEAD).box((-0.9, 30.2, -6.8), (0.9, 32, -6), glow, ("z", 45), bone=HEAD)
    m.box((-0.8, 32.4, -5.8), (0.8, 37, -5.1), red, ("x", -22.5), bone=HEAD)
    m.box((-5, 22.6, 4.2), (5, 30, 5.2), cream, bone=HEAD)
    pair(m, (-5.4, 23.6, -1.4), (-4.5, 29.4, 5), cream)
    pair(m, (-4.9, 24.4, -4.6), (-4.1, 28.6, -1.2), gold)
    # Peitoral de escamas douradas com um sol, faixa vermelha e saia de pano.
    m.box((-4.7, 16.6, -2.9), (4.7, 24.3, 2.9), gold, bone=BODY).box((-4.5, 12.4, -2.7), (4.5, 17, 2.7), cream, bone=BODY)
    for y, wide in ((17, 3), (18.7, 3.8), (20.4, 4.4), (22.1, 4.4)):
        m.box((-wide, y, -3.4), (wide, y + 1.3, -2.8), gold, bone=BODY)
    m.box((-1.5, 19.2, -4.1), (1.5, 22.2, -3.3), gold, bone=BODY).box((-1.5, 19.2, -4), (1.5, 22.2, -3.2), gold, ("z", 45), bone=BODY).box((-0.9, 19.8, -4.5), (0.9, 21.6, -3.6), glow, ("z", 45), bone=BODY)
    m.box((-5, 13, -3.4), (5, 15.4, 3.4), red, bone=BODY).box((-5.1, 13.8, -3.5), (5.1, 14.5, 3.5), gold, bone=BODY).box((2.2, 8, -3.7), (4, 14, -3.1), red, bone=BODY)
    m.box((-5.4, 23.4, -3.8), (5.4, 25.2, 3.8), cream, bone=BODY).box((-4, 11, 3), (4, 23.6, 3.8), red, bone=BODY).box((-4.1, 11, 3.1), (4.1, 12, 3.9), gold, bone=BODY)
    # Ombreiras em leque, mangas largas e braçadeiras.
    both(m, (-9.2, 23.4, -3.3), (-3.7, 25.8, 3.3), gold, ARMS)
    both(m, (-10, 21.8, -3), (-5.6, 23.8, 3), gold, ARMS, ("z", 22.5))
    both(m, (-10.2, 20.2, -2.7), (-7.4, 22, 2.7), red, ARMS, ("z", 22.5))
    both(m, (-8.8, 16.4, -2.8), (-3.5, 22, 2.8), cream, ARMS)
    both(m, (-8.6, 11.8, -2.6), (-3.6, 16.6, 2.6), gold, ARMS)
    both(m, (-8.9, 13.4, -2.9), (-3.4, 14.4, 2.9), red, ARMS)
    # Calças bufantes presas por joelheiras e botas de bico virado.
    both(m, (-5, 6.4, -3), (0.1, 12.4, 3), cream, LEGS)
    both(m, (-5.2, 10.8, -3.2), (0.15, 12.8, 3.2), red, LEGS)
    both(m, (-3.4, 4.8, -3.5), (-0.6, 7.6, -2.7), gold, LEGS)
    both(m, (-5.4, 7.6, -1.6), (-4.6, 12, 1.6), gold, LEGS)
    both(m, (-4.4, -0.2, -2.6), (0.12, 5, 2.6), LEATHER, BOOTS)
    both(m, (-3.7, 1.4, -3.1), (-0.5, 5.4, -2.4), gold, BOOTS)
    both(m, (-4.2, -0.2, -4.6), (0, 1.8, -2.4), red, BOOTS)
    both(m, (-3, 1.2, -5.6), (-1.2, 3, -4.2), red, BOOTS, ("x", 22.5))
    both(m, (-4.7, 4.2, -2.9), (0.2, 5.6, 2.9), red, BOOTS)
    return m


# Nome: (como fazer, altura da mão na haste).
WEAPONS = {"solar_scimitar": (solar_scimitar, 2), "ember_glaive": (ember_glaive, 0)}
FOODS = (spiced_skewer, golden_rice, date_sweet)
