"""Comidas, armas e armadura de Trovália, usadas por ``gerar_itens.py`` e ``gerar_armaduras.py``."""
from conteudo import BONE, LEATHER, SILVER, TROVALIA, WOOD
from modelagem import Material, Model, ramp

C = 8
COPPER, BRONZE, SPARK, TEAL = TROVALIA.main, TROVALIA.accent, TROVALIA.glow, TROVALIA.cloth
HEAD, BODY = "armorHead", "armorBody"
ARMS, LEGS, BOOTS = (("armorRight" + part, "armorLeft" + part) for part in ("Arm", "Leg", "Boot"))

CRUST = Material("pie_crust", ramp("#6e3e12", "#9c6222", "#c88a3c", "#e4b468", "#f8d89c"), "bone")
FILLING = Material("pie_filling", ramp("#3a1810", "#5a281a", "#7e3e26", "#a05a38", "#c07c54"), "rock")
CHEESE = Material("silver_cheese", ramp("#8c8c80", "#b8b8a8", "#dadace", "#f0f0e6", "#ffffff"), "bone")
RIND = Material("cheese_rind", ramp("#3c4a5e", "#58687e", "#7c8ca2", "#a4b2c4", "#d0dae6"))
GLASS = Material("juice_glass", ramp("#5c8c94", "#84b0b6", "#b0d2d6", "#d8eef0", "#ffffff"), "crystal")
JUICE = Material("fruit_juice", ramp("#a82a24", "#d8482c", "#f47038", "#ff9c54", "#ffcc8c"), "bone")
LEAF = Material("fruit_leaf", ramp("#1e4a1c", "#2e6a28", "#48903a", "#74b858", "#a8dc88"), "leather")


# Armas. Empunhadura perto de y = 2, ponta para cima.

def stormneedle():
    """Espada fina como uma agulha, com um raio enrolado na lâmina."""
    m = Model()
    m.center(C, 0, C, 1.3, 4.6, 1.3, TEAL).center(C, -1.4, C, 2.2, 1.6, 2.2, COPPER).center(C, -2.4, C, 1.1, 1.2, 1.1, SPARK)
    # Guarda aberta: um arco de cobre que protege a mão.
    m.center(C, 4.4, C, 5.4, 1, 2, COPPER).center(C, 5.2, C, 2.4, 1.4, 1.8, BRONZE).center(C, 4.3, C, 1.2, 1.2, 2.6, SPARK, ("z", 45))
    m.box((C - 3.6, 0.6, C - 0.4), (C - 2.8, 5, C + 0.4), COPPER).box((C - 3.4, -0.8, C - 0.4), (C - 0.8, 0, C + 0.4), COPPER).box((C - 3.5, -0.6, C - 0.38), (C - 2.6, 1, C + 0.38), COPPER, ("z", 22.5))
    m.box((C + 2.4, 5, C - 0.4), (C + 3.2, 7, C + 0.4), COPPER, ("z", -22.5))
    m.center(C, 6.4, C, 1.5, 9, 0.9, SILVER).center(C, 15, C, 1.1, 7, 0.7, SILVER).center(C, 21.6, C, 0.6, 4.4, 0.5, SPARK)
    for i, y in enumerate((8, 11, 14, 17)):
        m.center(C, y, C, 2.3 - i * 0.25, 0.5, 1.5 - i * 0.15, SPARK, ("z", 22.5 if i % 2 else -22.5))
    return m, 0.95


def lightning_spear():
    """Haste comprida com uma ponta em zigue-zague, como um raio congelado no ar."""
    m = Model()
    m.center(C, -14, C, 1.3, 32, 1.3, WOOD).center(C, -15.4, C, 0.9, 2, 0.9, COPPER)
    for y in (-13, -5, 11):
        m.center(C, y, C, 2, 1.4, 2, COPPER)
    m.center(C, -3.4, C, 1.7, 7, 1.7, TEAL)
    # Isoladores de cobre e a faixa que voa atrás da ponta.
    m.center(C, 14.6, C, 3, 1, 3, BRONZE).center(C, 16.4, C, 2.4, 1, 2.4, COPPER).center(C, 17.8, C, 3, 1, 3, BRONZE)
    m.box((C + 0.4, 9, C + 0.5), (C + 1.8, 14.6, C + 0.9), TEAL, ("z", 22.5))
    m.mirror_x((C - 4.2, 17.4, C - 0.4), (C - 3.2, 22.4, C + 0.4), COPPER).mirror_x((C - 4, 17.2, C - 0.4), (C - 1, 18.2, C + 0.4), COPPER)
    m.mirror_x((C - 4, 22.2, C - 0.3), (C - 3.4, 23.8, C + 0.3), SPARK)
    m.center(C - 0.5, 18.4, C, 2.4, 5, 0.9, SPARK, ("z", 22.5)).center(C + 0.5, 21.6, C, 3, 1.5, 0.9, SPARK).center(C + 0.4, 22.2, C, 1.9, 5, 0.8, SPARK, ("z", 22.5)).center(C - 0.6, 26.4, C, 1, 3.6, 0.6, SPARK, ("z", 22.5))
    return m, 1.05


# Comidas

def meat_pie():
    m = Model()
    m.center(C, 3, C, 10, 1, 10, CRUST).center(C, 3.8, C, 11, 2.6, 11, CRUST).center(C, 5.8, C, 12, 1.4, 12, CRUST).center(C, 6.4, C, 9.6, 1.4, 9.6, FILLING)
    # Tampa trançada.
    for at in (-3.4, 0, 3.4):
        m.box((C - 5, 7.4, C + at - 0.8), (C + 5, 8.3, C + at + 0.8), CRUST).box((C + at - 0.8, 7.6, C - 5), (C + at + 0.8, 8.6, C + 5), CRUST)
    for x in (-5.4, -1.8, 1.8, 5.4):
        for z in (-5.6, 5.6):
            m.center(C + x, 6.4, C + z, 1.6, 1.6, 1.4, CRUST).center(C + z, 6.4, C + x, 1.4, 1.6, 1.6, CRUST)
    return m


def silver_cheese():
    m = Model()
    # Roda de queijo sem uma fatia; a fatia está ao lado.
    m.box((2, 3, 3), (13, 8, 8.4), CHEESE).box((2, 3, 8.4), (7.4, 8, 13), CHEESE)
    m.box((1.4, 2.8, 4), (2.2, 8.2, 12), RIND).box((3, 2.8, 2.4), (12, 8.2, 3.2), RIND).box((12.8, 2.8, 3.6), (13.6, 8.2, 8.4), RIND).box((3, 2.8, 12.8), (7.4, 8.2, 13.6), RIND)
    m.box((2, 7.8, 3), (13, 8.5, 8.4), RIND).box((2, 7.8, 8.4), (7.4, 8.5, 13), RIND)
    for x, y, z in ((9, 4, 8.2), (11, 6, 8.2), (8.4, 6.4, 8.2)):
        m.box((x - 0.6, y - 0.6, z), (x + 0.6, y + 0.6, z + 0.4), RIND)
    m.box((9.6, 2.6, 10.6), (14, 5.4, 13.6), CHEESE, ("y", 22.5)).box((9.6, 5.2, 10.6), (14, 5.8, 13.6), RIND, ("y", 22.5))
    return m


def fruit_juice():
    m = Model()
    m.center(C, 1.4, C, 6.4, 1.2, 6.4, GLASS)
    for z in (4.4, 10.6):
        m.box((4.4, 2.4, z), (11.6, 11, z + 1), GLASS)
    for x in (4.4, 10.6):
        m.box((x, 2.4, 5.4), (x + 1, 11, 10.6), GLASS)
    # O suco passa um pouco da borda, para aparecer de cima e pelos lados.
    m.center(C, 2.6, C, 7.5, 6.6, 5.4, JUICE).center(C, 2.6, C, 5.4, 6.6, 7.5, JUICE).center(C, 9, C, 5.2, 1.2, 5.2, JUICE)
    m.box((10.8, 9.6, 7), (12.4, 13.4, 11), JUICE, ("z", 22.5)).box((11.2, 10, 6.8), (13.4, 13.8, 7.4), LEAF, ("z", 22.5))
    m.box((6.2, 8, 7), (7.2, 15.6, 8), COPPER, ("z", 22.5)).center(9, 10, 6.4, 2, 1.6, 2, JUICE).center(9, 11.4, 6.4, 0.5, 1.4, 0.5, LEAF)
    return m


# Armadura

def both(m, start, end, material, bones, rotation=None):
    m.mirror_x(start, end, material, rotation, None, axis=0, bones=bones)


def pair(m, start, end, material, rotation=None, bone=HEAD):
    both(m, start, end, material, (bone, bone), rotation)


def trovalia_guard():
    """A guarda de Trovália: leve, de couro e tecido, com placas de cobre só onde importa e uma asa em cada lado do elmo."""
    m = Model()
    # Elmo aberto, com crista de para-raios e asas para trás.
    m.box((-4.6, 28.8, -4.7), (4.6, 32.7, 4.7), COPPER, bone=HEAD).box((-4.6, 24.6, 3.2), (4.6, 28.8, 4.7), COPPER, bone=HEAD).box((-4.9, 28.4, -5.1), (4.9, 29.7, 4.9), BRONZE, bone=HEAD)
    pair(m, (-4.9, 24.6, -1.8), (-4.1, 28.6, 3.4), LEATHER)
    m.box((-0.8, 32.5, -4), (0.8, 34, 4), BRONZE, bone=HEAD).box((-0.5, 33.6, -1.4), (0.5, 38.4, -0.4), COPPER, bone=HEAD).box((-1, 38, -1.9), (1, 40, 0.1), SPARK, ("y", 45), bone=HEAD)
    m.box((-1, 29.6, -5.5), (1, 31.6, -4.6), SPARK, ("z", 45), bone=HEAD)
    for i, (y, long) in enumerate(((29.6, 7), (31.2, 6), (32.8, 4.4))):
        pair(m, (-5.7 - i * 0.2, y, -1), (-4.8 - i * 0.2, y + 1.3, -1 + long), COPPER if i % 2 == 0 else BRONZE, ("x", 22.5))
    # Couro justo, placa só no peito e um lenço azul que cai nas costas.
    m.box((-4.5, 12.6, -2.7), (4.5, 24.2, 2.7), LEATHER, bone=BODY).box((-3.8, 17.8, -3.4), (3.8, 23.4, -2.6), COPPER, bone=BODY).box((-2.4, 16.4, -3.3), (2.4, 18, -2.6), COPPER, bone=BODY)
    m.box((-0.6, 19.8, -3.9), (0.6, 22.6, -3.2), SPARK, ("z", 22.5), bone=BODY).box((-0.6, 17.8, -3.9), (0.6, 20.4, -3.2), SPARK, ("z", 22.5), bone=BODY)
    m.box((-4.7, 12.8, -3), (4.7, 14.6, 3), TEAL, bone=BODY).box((-4.6, 10.4, -3.3), (-2.2, 14, -2.7), TEAL, ("z", -22.5), bone=BODY).box((-1.1, 12.8, -3.4), (1.1, 14.8, -2.9), BRONZE, bone=BODY)
    m.box((-5, 22.8, -3.5), (5, 25, 3.5), TEAL, bone=BODY).box((-3, 22, -3.9), (3, 23.6, -3), TEAL, bone=BODY).box((-3.8, 12.4, 2.9), (0.4, 23.4, 3.5), TEAL, bone=BODY).box((0.2, 15.4, 2.9), (3.6, 23.4, 3.4), TEAL, bone=BODY)
    # Uma ombreira em cada lado, pequena, e braçadeiras.
    both(m, (-8.9, 22.2, -2.9), (-3.8, 24.9, 2.9), COPPER, ARMS)
    both(m, (-9.3, 21, -2.6), (-6, 22.6, 2.6), BRONZE, ARMS, ("z", 22.5))
    both(m, (-8.4, 16.4, -2.4), (-3.7, 22, 2.4), TEAL, ARMS)
    both(m, (-8.6, 12, -2.6), (-3.6, 16.8, 2.6), LEATHER, ARMS)
    both(m, (-9, 12.6, -2), (-8.3, 16.8, 2), COPPER, ARMS)
    both(m, (-9.2, 14.2, -0.6), (-8.7, 15.4, 0.6), SPARK, ARMS)
    # Calça de tecido com joelheiras; botas de cano dobrado.
    both(m, (-4.35, 5.4, -2.5), (0.1, 12.4, 2.5), TEAL, LEGS)
    both(m, (-4.8, 8, -2.8), (-3.4, 12.6, 2.8), LEATHER, LEGS)
    both(m, (-3.8, 5.8, -3.1), (-0.5, 8.4, -2.3), COPPER, LEGS)
    both(m, (-4.4, 9.6, -2.7), (0.12, 10.6, 2.7), LEATHER, LEGS)
    both(m, (-4.4, -0.2, -2.6), (0.12, 4.6, 2.6), LEATHER, BOOTS)
    both(m, (-4.2, -0.2, -3.9), (-0.1, 1.7, -2.4), COPPER, BOOTS)
    both(m, (-4.7, 3.8, -2.9), (0.2, 5.4, 2.9), TEAL, BOOTS)
    # Pequenas asas no calcanhar.
    both(m, (-5.2, 1.6, 0.6), (-4.4, 2.8, 4.6), BRONZE, BOOTS, ("x", 22.5))
    both(m, (-5.2, 3, 0.8), (-4.5, 4, 3.8), COPPER, BOOTS, ("x", 22.5))
    return m
