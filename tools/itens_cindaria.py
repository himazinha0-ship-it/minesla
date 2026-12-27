"""Armas, comidas e armadura da guarda de Cindária, usadas por ``gerar_itens.py`` e ``gerar_armaduras.py``."""
from conteudo import CINDARIA, DARK, LEATHER
from modelagem import Material, Model, ramp

C = 8
HOT = Material("hot_face", ramp("#ff7a14", "#ffa830", "#ffd878", "#fffbe4"), "glow", glow=True)
CINDER = Material("cinder_edge", ramp("#4c484c", "#706a6e", "#989094", "#beb6b8", "#e4dcdc"))
ROAST = Material("ember_roast", ramp("#2a0e08", "#4c1c0e", "#743018", "#9c4a28", "#c47044"), "bone")
FAT = Material("ember_fat", ramp("#b08058", "#d0a47c", "#ecc8a4", "#fce8d0"), "bone")
PEPPER = Material("cindaria_pepper", ramp("#700808", "#a41010", "#d42818", "#f45030", "#ff9468"), "crystal")
STEM = Material("pepper_stem", ramp("#1c3a12", "#30581e", "#4a7c30", "#70a44c"), "bone")
FILLING = Material("pepper_filling", ramp("#a8701c", "#cc9430", "#ecbc54", "#fce090"), "bone")
CRUST = Material("charcoal_crust", ramp("#0e0c0e", "#1c191b", "#2e2a2c", "#464042", "#645c5e"), "bone")


def forge_hammer():
    """Uma bigorna em um cabo: a face de bater está em brasa e o chifre sai do outro lado."""
    m = Model()
    stone, gold, glow, cloth = CINDARIA.main, CINDARIA.accent, CINDARIA.glow, CINDARIA.cloth
    m.center(C, -9, C, 1.7, 24, 1.7, DARK).center(C, -10.6, C, 2.8, 2.4, 2.8, gold).center(C, -11.6, C, 1.5, 1.5, 1.5, glow, ("z", 45))
    m.center(C, -6, C, 2.2, 8, 2.2, cloth)
    for y in (-7, 2, 9.6):
        m.center(C, y, C, 2.6, 1, 2.6, gold)
    # Pescoço da bigorna e o bloco, com uma cinta de ouro no meio.
    m.center(C, 11, C, 5, 2.6, 5, stone).center(C, 12.6, C, 3.4, 1.4, 6.6, glow)
    m.box((C - 6, 13.6, C - 3.6), (C + 5.4, 21.4, C + 3.6), stone).box((C - 1.5, 13.2, C - 4), (C + 1.5, 21.8, C + 4), gold)
    m.box((C - 8, 12.8, C - 4.2), (C - 5.6, 22.2, C + 4.2), stone).box((C - 8.8, 13.6, C - 3.4), (C - 7.8, 21.4, C + 3.4), HOT)
    m.box((C + 5.2, 15, C - 2.8), (C + 8, 21, C + 2.8), stone).box((C + 7.6, 16.6, C - 2), (C + 10.4, 20.6, C + 2), stone).box((C + 10, 18, C - 1.1), (C + 12.6, 20.2, C + 1.1), gold)
    for z in (C - 3.7, C + 3.7):
        m.center(C - 3.8, 15, z, 0.8, 5, 0.4, glow, ("z", 22.5)).center(C + 3.4, 15.4, z, 0.8, 4, 0.4, glow, ("z", -22.5)).center(C, 16.4, z + (-0.4 if z < C else 0.4), 1.9, 1.9, 0.5, glow, ("z", 45))
    for x in (-4.4, 3.4):
        m.center(C + x, 21, C, 1.8, 1.6, 5, gold)
    return m, 0.85


def cinder_blade():
    """Lascas de pedra negra que não chegam a se tocar: o que as segura é a brasa entre elas."""
    m = Model()
    stone, gold, glow, cloth = CINDARIA.main, CINDARIA.accent, CINDARIA.glow, CINDARIA.cloth
    m.center(C, -0.6, C, 1.5, 5, 1.5, cloth).center(C, -2.4, C, 2.4, 2, 2.4, gold).center(C, -3.2, C, 1.2, 1.2, 1.2, glow, ("z", 45))
    m.center(C, 4, C, 7, 1.5, 2.2, gold).mirror_x((C - 4.6, 4.2, C - 0.8), (C - 2.9, 7.2, C + 0.8), stone, ("z", 22.5)).center(C, 4, C, 1.8, 1.8, 3, glow, ("z", 45))
    m.center(C, 5.4, C, 1.5, 15.6, 0.5, HOT)
    for y, x, wide, tall, turn in ((5.6, 0, 3.8, 3.4, 0), (9.2, 0.35, 3.6, 3.2, 0), (12.6, -0.3, 3.4, 3.2, 0), (16, 0.25, 3, 3, 0)):
        m.center(C + x, y, C, wide, tall, 1, stone).center(C + x - wide / 2, y + 0.2, C, 0.8, tall - 0.4, 0.5, CINDER).center(C + x + wide / 2, y + 0.2, C, 0.8, tall - 0.4, 0.5, CINDER)
    m.center(C, 19, C, 2.3, 2.3, 0.9, stone, ("z", 45)).center(C, 20.6, C, 1.3, 1.3, 0.55, CINDER, ("z", 45))
    # Cinza que se solta do fio.
    m.center(C + 3.2, 14.8, C, 0.8, 0.8, 0.5, CINDER, ("z", 45)).center(C - 3.2, 18.2, C, 0.9, 0.9, 0.5, CINDER, ("z", 45)).center(C + 2.6, 20.6, C, 0.6, 0.6, 0.4, HOT, ("z", 45))
    return m, 0.92


# Comidas

def ember_steak():
    m = Model()
    m.center(C, 1, C, 14, 2, 11, CINDARIA.main).center(C, 2.8, C, 11, 0.6, 8.4, HOT)
    m.center(C - 0.6, 3.4, C, 9.4, 2.6, 6.4, ROAST).center(C + 1.4, 3.4, C + 0.4, 7.6, 2.4, 7.6, ROAST).center(C - 5.2, 3.5, C, 1, 2, 5, FAT)
    m.center(C - 0.4, 4.2, C + 3.6, 7, 1.4, 1, FAT).center(C + 2.6, 5.9, C, 2, 0.5, 2, FAT)
    for x in (-3, -0.4, 2.2):
        m.center(C + x, 5.8, C, 0.8, 0.5, 6, DARK, ("y", 22.5))
    return m


def stuffed_pepper():
    m = Model()
    m.center(C, 1, C, 13, 1, 13, CINDARIA.main).center(C, 1.5, C, 13.6, 0.6, 13.6, CINDARIA.accent)
    m.center(C, 2.2, C, 8, 7.6, 8, PEPPER).center(C, 3, C, 9.6, 5.6, 6, PEPPER).center(C, 3, C, 6, 5.6, 9.6, PEPPER)
    m.center(C, 9.4, C, 6.6, 1.6, 6.6, FILLING).center(C - 0.8, 10.6, C + 0.6, 4, 1.2, 4, FILLING)
    for x, z in ((-1.8, -1.6), (1.8, 0.4), (-0.6, 2)):
        m.center(C + x, 11, C + z, 1.2, 1, 1.2, ROAST, ("y", 45))
    # A tampa, encostada de lado.
    m.center(C + 4.6, 9, C - 2.4, 5.6, 1.6, 5.6, PEPPER, ("z", -45)).center(C + 6, 10.4, C - 2.4, 1.3, 3, 1.3, STEM, ("z", -45))
    return m


def charcoal_bread():
    m = Model()
    m.box((1.4, 2, 4.6), (14.6, 6.6, 11.4), CRUST).box((2.6, 6, 5.4), (13.4, 8.2, 10.6), CRUST).box((0.4, 2.8, 5.6), (15.6, 5.6, 10.4), CRUST)
    # Cortes por onde ainda se vê a brasa.
    for x in (4.4, 8, 11.6):
        m.center(x, 7.8, C, 1, 0.8, 5.6, HOT, ("y", 22.5)).center(x + 1.2, 7.7, C, 0.9, 1, 5.2, CINDER, ("y", 22.5))
    return m


# Armadura

def cindaria_guard():
    """A guarda de Cindária: placas grossas de pedra negra, com a fornalha acesa por trás."""
    from gerar_armaduras import ARMS, BODY, BOOTS, HEAD, LEGS, both, pair
    m = Model()
    stone, gold, glow, cloth = CINDARIA.main, CINDARIA.accent, CINDARIA.glow, CINDARIA.cloth
    # Elmo quadrado com viseira em fenda e uma coroa baixa de ameias.
    m.box((-4.7, 28, -4.7), (4.7, 32.8, 4.7), glow, bone=HEAD).box((-5.2, 29.4, -5.3), (5.2, 32.4, 5.3), stone, bone=HEAD).box((-5.2, 23.6, 3.2), (5.2, 29, 5.3), stone, bone=HEAD)
    pair(m, (-5.4, 23.4, -5.2), (-4.4, 29.4, 3.4), stone)
    pair(m, (-5.2, 23.2, -5.6), (-1.1, 27, -4.6), stone)
    m.box((-5.5, 32, -5.6), (5.5, 33.2, 5.6), gold, bone=HEAD).box((-0.9, 26, -6), (0.9, 33.6, -5), gold, bone=HEAD)
    for x in (-4.4, 0, 4.4):
        m.box((x - 1.1, 33, -5.4), (x + 1.1, 36.4 if x == 0 else 35.2, -3.8), stone, bone=HEAD).box((x - 1.1, 33, 3.8), (x + 1.1, 35, 5.4), stone, bone=HEAD)
    pair(m, (-5.4, 33, -1.2), (-3.8, 35, 1.2), stone)
    # Peitoral: grade de fornalha no meio, placas em volta.
    m.box((-4.7, 12.6, -2.9), (4.7, 24.4, 2.9), glow, bone=BODY).box((-5, 21.4, -3.7), (5, 24.8, 3.6), stone, bone=BODY)
    for side in (-1, 1):
        m.box((side * 5.1, 12.4, -3.6), (side * 2.6, 22, 3.5), stone, bone=BODY)
    m.box((-2.7, 14.6, 2.8), (2.7, 22, 3.7), stone, bone=BODY).box((-2.7, 12.4, -3.5), (2.7, 15.4, 3.5), stone, bone=BODY)
    for x in (-1.6, 0, 1.6):
        m.box((x - 0.35, 15.2, -3.7), (x + 0.35, 21.6, -3), gold, bone=BODY)
    m.box((-3, 21, -4), (3, 22, -3.4), gold, bone=BODY).box((-5.3, 12.8, -3.9), (5.3, 14.2, 3.9), LEATHER, bone=BODY).box((-1.4, 12.4, -4.3), (1.4, 14.6, -3.7), gold, bone=BODY)
    m.box((-2.4, 6.4, -3.6), (2.4, 12.8, -3.1), cloth, bone=BODY).box((-3.6, 6.4, 3.1), (3.6, 12.8, 3.6), cloth, bone=BODY)
    # Ombreiras de colunas de basalto, uma mais alta que a outra.
    both(m, (-9.4, 21.4, -3.6), (-3.8, 24.8, 3.6), stone, ARMS)
    for x, z, top in ((-8.6, -1.8, 28.4), (-6.4, -1.4, 26.8), (-8.4, 1.4, 27.2), (-6.2, 1.8, 26)):
        both(m, (x - 1.1, 24, z - 1.3), (x + 1.1, top, z + 1.3), stone, ARMS)
        both(m, (x - 0.7, top, z - 0.8), (x + 0.7, top + 0.4, z + 0.8), glow, ARMS)
    both(m, (-9.6, 21, -3.8), (-3.7, 22, 3.8), gold, ARMS)
    both(m, (-8.5, 16.6, -2.5), (-3.6, 21.4, 2.5), cloth, ARMS)
    both(m, (-8.7, 12.6, -2.7), (-3.5, 16.4, 2.7), glow, ARMS)
    both(m, (-9.2, 14.8, -3.2), (-3.3, 17, 3.2), stone, ARMS)
    both(m, (-9.2, 11.6, -3.2), (-3.3, 14, 3.2), stone, ARMS)
    # Coxotes, joelheiras e botas de sola larga.
    both(m, (-4.5, 6.2, -2.7), (0.1, 12.6, 2.7), cloth, LEGS)
    both(m, (-5.2, 8.6, -3.3), (-1, 12.8, 3.3), stone, LEGS)
    both(m, (-5.3, 8, -3.4), (-0.9, 8.8, 3.4), glow, LEGS)
    both(m, (-3.9, 4.8, -3.7), (-0.4, 8, -2.6), stone, LEGS)
    both(m, (-2.7, 5.6, -4), (-1.6, 7.2, -3.6), gold, LEGS)
    both(m, (-4.5, -0.1, -2.7), (0.12, 5.4, 2.7), glow, BOOTS)
    both(m, (-4.9, 3.2, -3.1), (0.18, 6, 3.1), stone, BOOTS)
    both(m, (-4.9, -0.2, -4.4), (0.15, 2.4, 3.1), stone, BOOTS)
    both(m, (-4.2, 0.2, -4.9), (-0.5, 1.6, -4.2), gold, BOOTS)
    return m


# Nome: (como fazer, altura da mão na haste).
WEAPONS = {"forge_hammer": (forge_hammer, 0), "cinder_blade": (cinder_blade, 2)}
FOODS = (ember_steak, stuffed_pepper, charcoal_bread)
