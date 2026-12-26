"""Armas, comidas e armadura da guarda de Estelária, usadas por ``gerar_itens.py`` e ``gerar_armaduras.py``."""
from conteudo import DARK, ESTELARIA, GOLD
from modelagem import Material, Model, ramp

C = 8
IVORY, NIGHT, GLOW, CLOTH = ESTELARIA.main, ESTELARIA.accent, ESTELARIA.glow, ESTELARIA.cloth
CRYSTAL = Material("estelaria_crystal", ramp("#4a3288", "#7450bc", "#a47ce4", "#d0b0ff", "#f6e8ff"), "crystal")
SUN = Material("eclipse_sun", ramp("#e08a30", "#ffbc58", "#ffe49c", "#fffbe8"), "glow", glow=True)
RIND = Material("star_rind", ramp("#5a3a9a", "#8258c8", "#ac84ec", "#d4b4ff", "#f4e6ff"), "bone")
CRUST = Material("moon_crust", ramp("#8a6a58", "#b4927a", "#d8bca0", "#f0dcc4", "#fff6e8"), "bone")
CREAM = Material("moon_cream", ramp("#b4acc4", "#d4cedf", "#eeeaf4", "#ffffff"), "bone")
FILLING = Material("moon_filling", ramp("#241c5c", "#382c84", "#5244ae", "#7668d2"), "crystal")
GLASS = Material("nectar_glass", ramp("#7c88b4", "#a4b0d6", "#ccd6f0", "#f0f6ff"), "crystal")
HONEY = Material("nectar_honey", ramp("#c04ca0", "#e478bc", "#ffa8d4", "#ffdcee"), "glow", glow=True)


# Armas

def astral_rapier():
    """Lâmina muito fina de cristal, com um cesto de marfim em volta da mão e uma estrela na guarda."""
    m = Model()
    m.center(C, -1.4, C, 1.2, 5.2, 1.2, CLOTH).center(C, -2.8, C, 2, 1.6, 2, IVORY).center(C, -4, C, 1.2, 1.4, 1.2, GLOW, ("y", 45))
    m.center(C, 3.6, C, 7.4, 0.9, 1.2, IVORY).center(C, 3.6, C, 1.2, 0.9, 5, IVORY).center(C, 4.2, C, 3.2, 0.8, 3.2, IVORY, ("y", 45))
    m.mirror_x((C - 4.4, 3.3, C - 0.6), (C - 3.4, 5, C + 0.6), GLOW)
    # O arco do cesto desce de um lado só, até o pomo.
    m.box((C + 2.8, 0.4, C - 0.5), (C + 3.6, 3.8, C + 0.5), IVORY).box((C + 1.4, -1.6, C - 0.5), (C + 3.4, -0.8, C + 0.5), IVORY, ("z", 45)).box((C + 0.4, -2.4, C - 0.5), (C + 2.2, -1.6, C + 0.5), IVORY)
    m.center(C, 4.6, C, 2.2, 2.2, 1.1, GOLD, ("z", 45)).center(C, 5, C, 1.4, 1.4, 1.5, GLOW, ("z", 45))
    for y, wide, tall in ((6, 2.4, 8), (14, 1.9, 8), (22, 1.4, 6)):
        m.center(C, y, C, wide, tall, 0.8, CRYSTAL).center(C, y, C, 0.7, tall, 1.1, GLOW)
    m.center(C, 27.6, C, 0.8, 2.2, 0.6, GLOW)
    # Quatro lascas que orbitam a base da lâmina.
    for x, y, z, size in ((-2.2, 8.6, 0.6, 0.9), (2.3, 11, -0.6, 0.8), (-2, 14.4, -0.5, 0.7), (1.9, 17.4, 0.5, 0.6)):
        m.center(C + x, y, C + z, size, size * 1.8, size, CRYSTAL, ("z", 22.5 if x < 0 else -22.5))
    return m, 0.95


def eclipse_scythe():
    """O topo do cabo é um sol encoberto; a lâmina de marfim sai de trás dele."""
    m = Model()
    m.center(C, -14, C, 1.4, 34, 1.4, NIGHT).center(C, -15.4, C, 2.2, 2, 2.2, IVORY).center(C, -4, C, 1.9, 6, 1.9, CLOTH)
    for y in (-8, 3, 11):
        m.center(C, y, C, 2.1, 1, 2.1, IVORY)
    # Disco preto sobre a coroa acesa.
    m.center(C, 17, C, 6.6, 6.6, 1.2, SUN).center(C, 17, C, 6.6, 6.6, 1.1, SUN, ("z", 45)).center(C, 17.7, C, 5.2, 5.2, 2, DARK).center(C, 17.7, C, 5.2, 5.2, 1.9, DARK, ("z", 45))
    m.center(C, 24, C, 1, 3.4, 0.7, SUN).center(C + 5, 18.4, C, 3.4, 1, 0.7, SUN).center(C + 3.6, 22.4, C, 1, 3, 0.6, SUN, ("z", -45)).center(C + 3.6, 14.6, C, 1, 3, 0.6, SUN, ("z", 45))
    # Lâmina longa em quatro pedaços, que cai em arco.
    for x, y, long, tall, turn in ((-3, 19.6, 5, 4.6, -22.5), (-7.4, 20.2, 5.4, 4.2, 0), (-11.6, 18.2, 5.4, 3.6, 22.5), (-14.8, 14.4, 5, 2.8, 45)):
        origin = (C + x, y + tall / 2, C)
        turned = ("z", turn) if turn else None
        m.box((C + x - long / 2 - 0.6, y, C - 0.5), (C + x + long / 2 + 0.6, y + tall, C + 0.5), IVORY, turned, origin)
        m.box((C + x - long / 2 - 0.6, y - 0.8, C - 0.2), (C + x + long / 2 + 0.6, y, C + 0.2), CRYSTAL, turned, origin)
        m.box((C + x - long / 2, y + tall * 0.6, C - 0.8), (C + x + long / 2, y + tall * 0.6 + 0.6, C + 0.8), GLOW, turned, origin)
    m.center(C - 16.4, 9.8, C, 1.2, 3.8, 0.6, IVORY, ("z", -22.5))
    m.box((C + 0.6, 8.6, C - 0.2), (C + 1.8, 15.6, C + 0.2), CLOTH, ("z", 22.5))
    return m, 1.05


# Comidas

def star_fruit():
    """Uma fruta de cinco pontas, com o miolo aceso."""
    m = Model()
    m.center(C, 5, C, 5, 5, 3.6, RIND).center(C, 5.4, C, 4, 4, 4.4, GLOW)
    # Pontas nos ângulos que o jogo aceita: uma para cima, duas para os lados e duas para baixo.
    m.center(C, 9.4, C, 3.4, 3, 3, RIND).center(C, 12, C, 1.8, 2.4, 2, RIND)
    for side in (-1, 1):
        m.center(C + side * 3.8, 6.6, C, 4, 3, 3, RIND, ("z", side * 22.5)).center(C + side * 6.4, 7.8, C, 2.6, 1.7, 2, RIND, ("z", side * 22.5))
        m.center(C + side * 2.4, 2.6, C, 3, 4, 3, RIND, ("z", side * 22.5)).center(C + side * 3.6, 0.6, C, 1.7, 2.6, 2, RIND, ("z", side * 22.5))
    m.center(C, 14, C, 0.8, 1.6, 0.8, DARK).center(C + 1.4, 14.4, C, 2.6, 0.5, 1.6, CLOTH, ("z", 22.5))
    return m


def moon_cake():
    """Bolo redondo com uma lua minguante de creme; falta uma fatia, que mostra o recheio."""
    m = Model()
    m.center(C, 1, C, 14, 0.8, 14, IVORY).center(C, 1, C, 14, 0.8, 14, IVORY, ("y", 45))
    for start, end in (((2.4, 1.8, 2.4), (13.6, 7, 8.4)), ((2.4, 1.8, 8.4), (8.4, 7, 13.6))):
        m.box(start, end, CRUST).box((start[0] + 0.3, 4, start[2] + 0.3), (end[0] + 0.1, 5, end[2] + 0.1), FILLING)
        m.box((start[0] - 0.2, 7, start[2] - 0.2), (end[0], 8, end[2]), CREAM)
    m.box((4, 8, 4), (6, 8.8, 9.6), NIGHT).box((5, 8, 3.2), (9.6, 8.8, 5), NIGHT).box((5, 8, 9), (7.6, 8.8, 10.8), NIGHT)
    for x, z in ((11, 4.2), (11.6, 6.8), (3.8, 12)):
        m.center(x, 8, z, 1.2, 1, 1.2, GLOW, ("y", 45))
    for x, z in ((3, 3), (13, 3), (3, 13)):
        m.center(x, 7.8, z, 1.8, 1.6, 1.8, CREAM)
    return m


def nectar():
    """Frasco redondo com um líquido que brilha, tampa de marfim e um canudo de coral."""
    m = Model()
    m.center(C, 1, C, 6, 1, 6, IVORY).center(C, 2, C, 8, 6.4, 8, GLASS).center(C, 3, C, 8.4, 4, 5.4, HONEY).center(C, 3, C, 5.4, 4, 8.4, HONEY)
    m.center(C, 8.4, C, 5.4, 1.4, 5.4, GLASS).center(C, 9.6, C, 3, 2.8, 3, GLASS).center(C, 12, C, 4, 1.2, 4, IVORY).center(C, 13, C, 1.8, 1, 1.8, GLOW, ("y", 45))
    m.mirror_x((3, 6, 7.4), (3.8, 10.6, 8.6), IVORY).center(C, 9.8, C, 3.6, 0.8, 3.6, GOLD)
    m.center(C, 4, 3.6, 1.8, 1.8, 0.6, GOLD, ("z", 45))
    return m


# Armadura

def estelaria_guard():
    """A guarda de Estelária: marfim liso com cristais lilases, elmo com uma meia-lua aberta e asas curtas nos ombros e nos tornozelos."""
    from gerar_armaduras import ARMS, BODY, BOOTS, HEAD, LEGS, both, pair
    m = Model()
    # Elmo fechado dos lados, com fenda em T e uma meia-lua que sobe da testa.
    m.box((-4.7, 29.6, -4.8), (4.7, 33, 4.8), IVORY, bone=HEAD).box((-3.6, 32.8, -3.8), (3.6, 34, 3.8), IVORY, bone=HEAD).box((-4.7, 24, 3.4), (4.7, 29.8, 4.9), IVORY, bone=HEAD)
    pair(m, (-5, 23.8, -4.6), (-4.1, 29.8, 3.6), IVORY)
    pair(m, (-4.6, 23.4, -5.1), (-1.6, 27, -4.3), IVORY)
    m.box((-5, 29.2, -5.3), (5, 30.4, -4.4), NIGHT, bone=HEAD).box((-0.7, 28, -5.7), (0.7, 32, -4.9), GLOW, ("z", 45), bone=HEAD)
    pair(m, (-3.6, 32, -5.4), (-1.2, 33.6, -4.6), CRYSTAL, ("z", -45))
    pair(m, (-5, 33.4, -5.4), (-3.7, 37.4, -4.6), CRYSTAL)
    pair(m, (-4.6, 37, -5.3), (-3.6, 39.4, -4.7), CRYSTAL, ("z", -22.5))
    m.box((-3.4, 21.6, 4.2), (3.4, 29, 5), CLOTH, bone=HEAD)
    # Peitoral liso, com um losango de cristal, gola e uma capa curta azul-noite.
    m.box((-4.7, 17.4, -2.9), (4.7, 24.3, 2.9), IVORY, bone=BODY).box((-4.5, 12.2, -2.7), (4.5, 17.8, 2.7), CLOTH, bone=BODY)
    pair(m, (-4.6, 19, -3.7), (-0.4, 23.4, -2.8), IVORY, bone=BODY)
    m.box((-1.3, 19.2, -4.3), (1.3, 21.8, -3.2), CRYSTAL, ("z", 45), bone=BODY).box((-0.7, 19.8, -4.7), (0.7, 21.2, -4), GLOW, ("z", 45), bone=BODY)
    for y, wide in ((16.2, 3.6), (14.6, 3)):
        m.box((-wide, y, -3.3), (wide, y + 1.2, -2.6), IVORY, bone=BODY)
    m.box((-4.9, 12, -3.1), (4.9, 13.6, 3.1), NIGHT, bone=BODY).box((-1, 11.8, -3.6), (1, 13.8, -3), GLOW, bone=BODY)
    m.box((-5.2, 23.4, -3.5), (5.2, 25, 3.6), IVORY, bone=BODY).box((-4.4, 9, 3), (4.4, 24, 3.7), CLOTH, bone=BODY).box((-4.5, 8.4, 2.9), (4.5, 9.4, 3.8), IVORY, bone=BODY)
    for x, y in ((-2.4, 20), (1.6, 17.6), (-0.8, 14), (2.8, 12)):
        m.box((x - 0.4, y, 3.5), (x + 0.4, y + 0.8, 3.95), GLOW, bone=BODY)
    # Ombreiras com três penas de cristal para trás.
    both(m, (-9.2, 22.6, -3.2), (-3.7, 25.6, 3.2), IVORY, ARMS)
    both(m, (-9.6, 21.6, -2.6), (-6.4, 23, 2.6), NIGHT, ARMS)
    for y, z, tall in ((24.6, 1.6, 5), (23.8, 2.8, 4), (23, 3.6, 3)):
        both(m, (-9.6, y, z), (-8.4, y + tall, z + 1.2), CRYSTAL, ARMS, ("x", 45))
    both(m, (-8.6, 16.6, -2.6), (-3.6, 22.8, 2.6), CLOTH, ARMS)
    both(m, (-8.9, 11.8, -2.9), (-3.4, 16.8, 2.9), IVORY, ARMS)
    both(m, (-9.4, 13, -0.8), (-8.7, 15.8, 0.8), GLOW, ARMS)
    # Calças de pano, coxote e joelheira.
    both(m, (-4.5, 5.4, -2.5), (0.1, 12.6, 2.5), CLOTH, LEGS)
    both(m, (-4.9, 7.6, -2.9), (-1.4, 12.4, 2.9), IVORY, LEGS)
    both(m, (-3.4, 5, -3.4), (-0.8, 7.6, -2.4), IVORY, LEGS)
    both(m, (-2.7, 5.8, -3.8), (-1.5, 7, -3.2), CRYSTAL, LEGS, ("z", 45))
    # Botas com asas nos calcanhares.
    both(m, (-4.6, -0.2, -2.7), (0.15, 6, 2.7), IVORY, BOOTS)
    both(m, (-4.2, -0.2, -4.4), (-0.05, 1.8, -2.6), IVORY, BOOTS)
    both(m, (-4.8, 4.6, -2.9), (0.2, 5.8, 2.9), NIGHT, BOOTS)
    for y, z, tall in ((2, 1.8, 4.4), (1.6, 2.8, 3.4)):
        both(m, (-5.2, y, z), (-4.4, y + tall, z + 1.1), CRYSTAL, BOOTS, ("x", 45))
    return m


# Nome: (como fazer, altura da mão na haste).
WEAPONS = {"astral_rapier": (astral_rapier, 1), "eclipse_scythe": (eclipse_scythe, 0)}
FOODS = (star_fruit, moon_cake, nectar)
