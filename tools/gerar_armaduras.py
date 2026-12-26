#!/usr/bin/env python3
"""Gera os 18 conjuntos dos minérios e os dos reinos: geometria do GeckoLib, textura e ícone 3D de cada peça.

Uso: python3 tools/gerar_armaduras.py. Medidas em pixels, com o jogador de frente para -z: cabeça de y 24 a 32,
tronco de 12 a 24 e pernas de 0 a 12. Os conjuntos de guerra são placas; os arcanos, tecido com metal e cristal.
"""
from itens_trovalia import trovalia_guard
from modelagem import Model, object_display
from conteudo import FUR, LEATHER, NEVARIA, ORES

BONES = {
    "armorHead": (None, (0, 24, 0)), "armorBody": (None, (0, 24, 0)),
    "armorRightArm": (None, (-4, 22, 0)), "armorLeftArm": (None, (4, 22, 0)),
    "armorRightLeg": (None, (-2, 12, 0)), "armorLeftLeg": (None, (2, 12, 0)),
    "armorRightBoot": (None, (-2, 12, 0)), "armorLeftBoot": (None, (2, 12, 0)),
}
PIECES = {"helmet": ("armorHead",), "chestplate": ("armorBody", "armorRightArm", "armorLeftArm"),
          "leggings": ("armorRightLeg", "armorLeftLeg"), "boots": ("armorRightBoot", "armorLeftBoot")}
HEAD, BODY = "armorHead", "armorBody"
ARMS, LEGS, BOOTS = (("armorRight" + part, "armorLeft" + part) for part in ("Arm", "Leg", "Boot"))


def both(m, start, end, material, bones, rotation=None, origin=None):
    m.mirror_x(start, end, material, rotation, origin, axis=0, bones=bones)


def pair(m, start, end, material, rotation=None, origin=None, bone=HEAD):
    both(m, start, end, material, (bone, bone), rotation, origin)


def war(ore):
    m = Model()
    main, accent, glow, cloth = ore.main, ore.accent, ore.glow, ore.cloth
    # Elmo: placas em volta de uma abertura para os olhos.
    m.box((-4.7, 29.4, -4.8), (4.7, 32.8, 4.8), main, bone=HEAD)
    m.box((-4.7, 24, 3.4), (4.7, 29.4, 4.8), main, bone=HEAD)
    pair(m, (-4.8, 23.8, -3), (-4, 29.4, 3.6), main)
    pair(m, (-4.9, 23.2, -5), (-2.6, 27.6, -3), main)
    m.box((-5, 29, -5.2), (5, 30.3, -4.4), accent, bone=HEAD)
    m.box((-0.7, 26.2, -5.3), (0.7, 30, -4.5), accent, bone=HEAD)
    # Peito: couraça, abdome em faixas e cinto.
    m.box((-4.7, 17.4, -3), (4.7, 24.3, 3), main, bone=BODY)
    pair(m, (-4.2, 18.6, -3.7), (-0.3, 23.4, -2.8), main, bone=BODY)
    m.box((-4.4, 13.4, -2.7), (4.4, 17.4, 2.7), cloth, bone=BODY)
    for y in (14.2, 16):
        m.box((-4.55, y, -2.9), (4.55, y + 1, 2.9), accent, bone=BODY)
    m.box((-1.2, 19.8, -4.2), (1.2, 22.2, -3.4), glow, ("z", 45), bone=BODY)
    # Ombros em três camadas e manoplas.
    both(m, (-9.4, 21.4, -3.2), (-3.6, 25.4, 3.2), main, ARMS)
    both(m, (-9.9, 20, -2.9), (-5.4, 21.8, 2.9), accent, ARMS)
    both(m, (-8.5, 17.6, -2.5), (-3.6, 21, 2.5), cloth, ARMS)
    both(m, (-8.8, 11.8, -2.8), (-3.5, 16.6, 2.8), main, ARMS)
    both(m, (-9.2, 15.2, -2.2), (-8.5, 17.8, 2.2), accent, ARMS)
    # Pernas com saiote de placas.
    m.box((-4.5, 10.8, -2.75), (0.05, 13, 2.75), accent, bone=LEGS[0])
    m.box((-0.05, 10.8, -2.75), (4.5, 13, 2.75), accent, bone=LEGS[1])
    both(m, (-4.35, 5.6, -2.5), (0.1, 11, 2.5), cloth, LEGS)
    both(m, (-4.9, 6.6, -3), (-2.6, 12, 3), main, LEGS)
    both(m, (-3.9, 6.4, -3.2), (-0.4, 10.6, -2.4), main, LEGS)
    both(m, (-3.3, 5, -3.4), (-0.9, 7, -2.4), accent, LEGS)
    # Botas.
    both(m, (-4.5, -0.2, -2.7), (0.15, 5.6, 2.7), main, BOOTS)
    both(m, (-4.3, -0.2, -4), (-0.05, 2, -2.6), main, BOOTS)
    both(m, (-4.7, 4.6, -2.9), (0.2, 6, 2.9), accent, BOOTS)
    WAR_DETAILS[ore.id](m, ore)
    return m


def mithril_war(m, ore):
    pair(m, (-6, 28.6, -1.2), (-4.8, 33.4, 1.4), ore.accent, ("x", -22.5))
    pair(m, (-6.4, 30, 0.6), (-5.2, 36, 2.8), ore.main, ("x", -22.5))
    m.box((-0.5, 32.4, -4.6), (0.5, 34.4, 4.4), ore.glow, bone=HEAD)
    both(m, (-10.2, 23.6, -2.4), (-8.8, 26.8, 2.4), ore.accent, ARMS, ("z", 22.5))


def orichalcum_war(m, ore):
    m.box((-0.8, 32.4, -5), (0.8, 36.4, 5), ore.accent, bone=HEAD)
    m.box((-0.5, 36, -3.4), (0.5, 37.6, 5.6), ore.glow, bone=HEAD)
    m.box((-2.2, 19, -4), (2.2, 23.4, -3.4), ore.accent, bone=BODY)
    m.box((-2.2, 19, -4), (2.2, 23.4, -3.4), ore.accent, ("z", 45), bone=BODY)
    both(m, (-8.6, 25.2, -2.2), (-5, 26.6, 2.2), ore.accent, ARMS)


def sangrite_war(m, ore):
    for x, y, z, h in ((-3.4, 32, -3.4, 2.6), (-3.8, 32, 0, 3.4), (-3.4, 32, 3, 2.6)):
        pair(m, (x - 0.6, y, z - 0.6), (x + 0.6, y + h, z + 0.6), ore.accent, ("z", 22.5))
    m.box((-0.8, 32.4, -4.8), (0.8, 36, -3.2), ore.accent, ("x", 22.5), bone=HEAD)
    for x, h in ((-9, 3.4), (-7.2, 4.6), (-5.4, 3.6)):
        both(m, (x - 0.7, 25, -0.7), (x + 0.7, 25 + h, 0.7), ore.accent, ARMS, ("z", 22.5))
    both(m, (-10.4, 13, -0.6), (-8.6, 14.2, 0.6), ore.accent, ARMS, ("z", -22.5))
    both(m, (-2.8, 6.2, -4.8), (-1.4, 7.4, -3.2), ore.accent, LEGS)


def infernite_war(m, ore):
    pair(m, (-7.4, 29.4, -1.4), (-4.4, 32, 1.4), ore.accent)
    pair(m, (-8.4, 31, -1.1), (-6.2, 35.6, 1.1), ore.accent, ("z", 22.5))
    pair(m, (-8, 34.8, -0.8), (-6.5, 38.4, 0.8), ore.glow, ("z", -22.5))
    pair(m, (-3.4, 27.6, -4.9), (-1, 28.4, -4.3), ore.glow, ("z", -22.5))
    both(m, (-10.6, 24.4, -1.2), (-8.6, 28.6, 1.2), ore.accent, ARMS, ("z", 22.5))
    both(m, (-9.55, 22.4, -2.2), (-8.9, 23.4, 2.2), ore.glow, ARMS)
    m.box((-3, 15.3, -3.1), (3, 15.9, -2.7), ore.glow, bone=BODY)


def halo(m, y, z, radius, material, glow):
    """Aro de pé atrás da cabeça."""
    side = radius * 0.8284
    for dx, dy, turn in ((0, 1, 0), (0, -1, 0), (1, 0, 90), (-1, 0, 90)):
        w, h = (side, 0.8) if turn == 0 else (0.8, side)
        m.box((dx * radius - w / 2, y + dy * radius - h / 2, z - 0.4), (dx * radius + w / 2, y + dy * radius + h / 2, z + 0.4),
              material, bone=HEAD)
    for dx, dy in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
        at = radius * 0.7071
        m.box((dx * at - side / 2, y + dy * at - 0.4, z - 0.4), (dx * at + side / 2, y + dy * at + 0.4, z + 0.4),
              material, ("z", -45 * dx * dy), bone=HEAD)
        m.box((dx * at * 1.25 - 0.6, y + dy * at * 1.25 - 0.6, z - 0.5), (dx * at * 1.25 + 0.6, y + dy * at * 1.25 + 0.6, z + 0.5),
              glow, ("z", 45), bone=HEAD)
    m.box((-0.6, y + radius, z - 0.4), (0.6, y + radius + 2.6, z + 0.4), glow, bone=HEAD)


def astralite_war(m, ore):
    halo(m, 30, 6, 6.2, ore.accent, ore.glow)
    m.box((-0.8, 31, -5.6), (0.8, 35, -4.6), ore.accent, bone=HEAD)
    m.box((-0.9, 31, -5.9), (0.9, 32.8, -5), ore.glow, ("z", 45), bone=HEAD)
    both(m, (-10, 25, -2.6), (-5, 26.2, 2.6), ore.accent, ARMS, ("z", 22.5))
    pair(m, (-3.8, 12.6, 2.9), (-0.1, 24, 3.5), ore.cloth, bone=BODY)


def voidite_war(m, ore):
    pair(m, (-3.6, 27.2, -5), (-0.9, 28.2, -4.3), ore.glow)
    m.box((-3.6, 23.4, -5.2), (3.6, 26.4, -4.4), ore.main, bone=HEAD)
    for x, y, z in ((-7, 32.6, -1), (-6.4, 35, 2.4), (-2.6, 36.4, 0)):
        pair(m, (x - 0.8, y, z - 0.8), (x + 0.8, y + 2.4, z + 0.8), ore.main if x < -6.5 else ore.glow, ("z", 22.5))
    for x, y, z in ((-11.4, 26, 0), (-9, 27.6, -2), (-7, 27, 2)):
        both(m, (x - 0.9, y, z - 0.9), (x + 0.9, y + 2, z + 0.9), ore.glow if z else ore.main, ARMS, ("y", 45))


def crystal_war(m, ore):
    tall = 1.3 if ore.id == "star_crystal" else 1.0
    pair(m, (-3.4, 32, -4), (-1.8, 32 + 4 * tall, -2.4), ore.main, ("z", 22.5))
    pair(m, (-5.4, 31, -2), (-3.8, 31 + 5 * tall, -0.4), ore.main, ("z", 22.5))
    m.box((-0.9, 32, -4.6), (0.9, 32 + 5.4 * tall, -2.8), ore.glow, bone=HEAD)
    for x, z, h in ((-9, -1.6, 4), (-7, 1.2, 5.6), (-5.4, -1, 3.2)):
        both(m, (x - 0.9, 24.6, z - 0.9), (x + 0.9, 24.6 + h * tall, z + 0.9), ore.main if h != 5.6 else ore.glow, ARMS, ("z", 22.5))
    both(m, (-9.9, 12.4, -0.9), (-8.4, 17, 0.9), ore.main, ARMS, ("z", 22.5))
    if ore.id == "ember_crystal":
        m.box((-0.6, 32.6, -2.6), (0.6, 35.6, 4.6), ore.glow, ("x", 22.5), bone=HEAD)
    if ore.id == "star_crystal":
        halo(m, 30, 6, 5.6, ore.accent, ore.glow)


WAR_DETAILS = {"mithril": mithril_war, "orichalcum": orichalcum_war, "sangrite": sangrite_war,
               "infernite": infernite_war, "astralite": astralite_war, "voidite": voidite_war,
               "mana_crystal": crystal_war, "ember_crystal": crystal_war, "star_crystal": crystal_war}


def arcane(ore):
    m = Model()
    main, accent, glow, cloth = ore.main, ore.accent, ore.glow, ore.cloth
    # Capuz aberto, com aro na testa.
    m.box((-4.8, 30.6, -4.6), (4.8, 33, 4.8), cloth, bone=HEAD)
    m.box((-4.8, 24, 3.6), (4.8, 30.6, 5), cloth, bone=HEAD)
    pair(m, (-5, 24, -4), (-4.1, 30.6, 4), cloth)
    m.box((-3, 32, 2.4), (3, 34, 6), cloth, ("x", 22.5), bone=HEAD)
    m.box((-5.1, 29.6, -5), (5.1, 30.9, -4.2), accent, bone=HEAD)
    m.box((-0.9, 29.4, -5.5), (0.9, 31.2, -4.6), glow, ("z", 45), bone=HEAD)
    # Túnica com gola, estola e cinto.
    m.box((-4.5, 12, -2.6), (4.5, 24.2, 2.6), cloth, bone=BODY)
    m.box((-5.2, 22.6, -3.4), (5.2, 25, 3.4), accent, bone=BODY)
    pair(m, (-3.4, 12.2, -3), (-1.6, 23, -2.5), main, bone=BODY)
    m.box((-4.7, 13.4, -2.9), (4.7, 15, 2.9), LEATHER, bone=BODY)
    m.box((-1.1, 13.1, -3.4), (1.1, 15.3, -2.8), glow, bone=BODY)
    m.box((-1, 19.6, -3.3), (1, 21.6, -2.5), glow, ("z", 45), bone=BODY)
    # Mangas largas.
    both(m, (-8.6, 18, -2.6), (-3.6, 24.6, 2.6), cloth, ARMS)
    both(m, (-9.4, 11.6, -3.3), (-3.2, 16, 3.3), cloth, ARMS)
    both(m, (-8.9, 15.8, -2.8), (-3.5, 18.2, 2.8), cloth, ARMS)
    both(m, (-9.6, 11.2, -3.5), (-3.1, 12.4, 3.5), accent, ARMS)
    both(m, (-9, 23.2, -2.9), (-4.4, 25.2, 2.9), main, ARMS)
    # Saia em painéis: cada metade segue uma perna.
    both(m, (-4.6, 3.4, -2.7), (0.1, 12.4, 2.7), cloth, LEGS)
    both(m, (-5, 2.6, -3.1), (0.12, 4.4, 3.1), accent, LEGS)
    both(m, (-3, 3, -3.4), (-0.6, 11.6, -2.6), main, LEGS)
    both(m, (-5.3, 4.4, -1.4), (-4.4, 11.4, 1.4), main, LEGS)
    # Botas leves.
    both(m, (-4.35, -0.2, -2.5), (0.1, 4.8, 2.5), LEATHER, BOOTS)
    both(m, (-4.1, -0.2, -3.8), (-0.1, 1.4, -2.4), LEATHER, BOOTS)
    both(m, (-4.5, 3.6, -2.7), (0.12, 4.8, 2.7), accent, BOOTS)
    both(m, (-2.7, 2.4, -3), (-1.4, 3.7, -2.4), glow, BOOTS)
    ARCANE_DETAILS[ore.id](m, ore)
    return m


def hat(m, ore):
    """Chapéu de mago com a ponta dobrada."""
    m.box((-7.4, 32.4, -7.4), (7.4, 33.4, 7.4), ore.cloth, bone=HEAD)
    m.box((-4.2, 33.4, -4.2), (4.2, 36.6, 4.2), ore.cloth, bone=HEAD)
    m.box((-4.5, 33.2, -4.5), (4.5, 34.6, 4.5), ore.accent, bone=HEAD)
    m.box((-2.8, 36.2, -2.4), (2.8, 39.4, 3.2), ore.cloth, ("x", 22.5), bone=HEAD)
    m.box((-1.5, 38.8, 0.6), (1.5, 42, 3.6), ore.cloth, ("x", 45), bone=HEAD)
    m.box((-1, 33, -5.2), (1, 35, -4.2), ore.glow, ("z", 45), bone=HEAD)


def crown(m, ore, height, material=None, lean=0):
    for x, z, h in ((-4, -4, 1), (0, -4.6, 1.6), (4, -4, 1), (-4.8, 0, 1.2), (4.8, 0, 1.2), (-4, 4, 1), (4, 4, 1)):
        turn = ("z", lean * (1 if x < 0 else -1)) if lean and x else None
        m.box((x - 0.6, 31, z - 0.6), (x + 0.6, 31 + height * h, z + 0.6), material or ore.accent, turn, bone=HEAD)
    m.box((-5.1, 30.6, -5.1), (5.1, 31.8, 5.1), ore.accent, bone=HEAD)


def orbs(m, ore, y=27.5, reach=8.2, size=1.6):
    """Cristais que flutuam sobre os ombros."""
    both(m, (-reach - size / 2, y, -size / 2), (-reach + size / 2, y + size * 1.7, size / 2), ore.glow, ARMS, ("y", 45))


def mithril_arcane(m, ore):
    crown(m, ore, 2.4)
    pair(m, (-6, 29, -1), (-5, 34.6, 1.6), ore.main, ("x", -22.5))


def orichalcum_arcane(m, ore):
    crown(m, ore, 3, ore.main)
    halo(m, 30.6, 5.6, 5.4, ore.main, ore.glow)


def sangrite_arcane(m, ore):
    crown(m, ore, 3.6, ore.accent, 22.5)
    orbs(m, ore, 26.6)
    pair(m, (-4.4, 10, 2.7), (-0.2, 23, 3.3), ore.main, bone=BODY)


def infernite_arcane(m, ore):
    pair(m, (-6.6, 31, -1), (-4.6, 36, 1), ore.accent, ("z", 22.5))
    pair(m, (-6.4, 35, -0.7), (-5, 38.6, 0.7), ore.glow, ("z", -22.5))
    orbs(m, ore)


def astralite_arcane(m, ore):
    hat(m, ore)
    orbs(m, ore, 26.6)


def voidite_arcane(m, ore):
    m.box((-4.2, 24.4, -4.9), (4.2, 29.6, -4.3), ore.main, bone=HEAD)
    pair(m, (-3, 27, -5.2), (-1, 28.2, -4.8), ore.glow)
    for x, y, z in ((-7, 31, 1), (-6, 34.4, 2), (-2.2, 35.6, 4)):
        pair(m, (x - 0.8, y, z - 0.8), (x + 0.8, y + 2.2, z + 0.8), ore.glow if y != 34.4 else ore.main, ("y", 45))
    orbs(m, ore, 27.6, 9.4)


def mana_arcane(m, ore):
    hat(m, ore)
    orbs(m, ore)


def ember_arcane(m, ore):
    crown(m, ore, 4, ore.main, 22.5)
    m.box((-1, 33, -1), (1, 38, 1), ore.glow, ("y", 45), bone=HEAD)
    orbs(m, ore)


def star_arcane(m, ore):
    crown(m, ore, 3.4, ore.main)
    halo(m, 31, 6, 7, ore.accent, ore.glow)
    orbs(m, ore, 27.6, 9)


ARCANE_DETAILS = {"mithril": mithril_arcane, "orichalcum": orichalcum_arcane, "sangrite": sangrite_arcane,
                  "infernite": infernite_arcane, "astralite": astralite_arcane, "voidite": voidite_arcane,
                  "mana_crystal": mana_arcane, "ember_crystal": ember_arcane, "star_crystal": star_arcane}


def nevaria_guard():
    """A guarda de Nevária: aço claro, gola e punhos de pele, tabardo azul."""
    m = Model()
    steel, blue, glow, cloth = NEVARIA.main, NEVARIA.accent, NEVARIA.glow, NEVARIA.cloth
    # Elmo cônico com nasal, aba de pele e penacho azul.
    m.box((-4.7, 28.6, -4.8), (4.7, 32.6, 4.8), steel, bone=HEAD).box((-3.6, 32.4, -3.6), (3.6, 34.4, 3.6), steel, bone=HEAD).box((-2, 34.2, -2), (2, 35.8, 2), steel, bone=HEAD)
    m.box((-4.7, 24, 3.4), (4.7, 28.8, 4.8), steel, bone=HEAD)
    pair(m, (-4.9, 23.6, -3.2), (-4, 28.8, 3.6), steel)
    m.box((-5.4, 27.8, -5.5), (5.4, 29.8, 5.5), FUR, bone=HEAD).box((-0.7, 25, -5.5), (0.7, 30, -4.6), steel, bone=HEAD)
    m.box((-0.9, 30.2, -5.3), (0.9, 32, -4.5), glow, ("z", 45), bone=HEAD).box((-0.7, 35, -1.4), (0.7, 38.6, 4.4), blue, ("x", -22.5), bone=HEAD).box((-0.6, 33.4, 3.4), (0.6, 37, 7), blue, ("x", -45), bone=HEAD)
    # Couraça com tabardo e um floco de neve no peito.
    m.box((-4.8, 13, -3), (4.8, 24.3, 3), steel, bone=BODY).box((-3.2, 12, -3.5), (3.2, 23, -2.9), cloth, bone=BODY).box((-3.2, 12, 2.9), (3.2, 23, 3.5), cloth, bone=BODY)
    m.box((-0.5, 17.4, -3.9), (0.5, 22.2, -3.3), FUR, bone=BODY)
    for turn in (45, -45):
        m.box((-0.45, 17.6, -3.9), (0.45, 22, -3.3), FUR, ("z", turn), bone=BODY)
    m.box((-0.8, 19, -4.1), (0.8, 20.6, -3.4), glow, ("z", 45), bone=BODY)
    m.box((-5, 13.4, -3.8), (5, 15.2, 3.8), LEATHER, bone=BODY).box((-1.2, 13.2, -4.2), (1.2, 15.4, -3.6), steel, bone=BODY)
    m.box((-6, 22.8, -4), (6, 25.6, 4), FUR, bone=BODY).box((-5, 21.6, 1.6), (5, 24.6, 5), FUR, bone=BODY)
    # Ombreiras redondas sobre pele, cota azul e manoplas.
    both(m, (-9.2, 22.4, -3.4), (-3.7, 25.8, 3.4), steel, ARMS)
    both(m, (-9.7, 20.8, -3.7), (-3.6, 22.8, 3.7), FUR, ARMS)
    both(m, (-8.5, 17, -2.5), (-3.6, 21, 2.5), cloth, ARMS)
    both(m, (-8.8, 11.8, -2.8), (-3.5, 16.4, 2.8), steel, ARMS)
    both(m, (-9, 15.8, -3.1), (-3.4, 17.6, 3.1), FUR, ARMS)
    # Pernas com saia do tabardo e grevas; botas de pele.
    both(m, (-4.4, 6.2, -2.6), (0.1, 12.6, 2.6), cloth, LEGS)
    both(m, (-5, 7.6, -3.1), (-2.6, 12.8, 3.1), steel, LEGS)
    both(m, (-3.1, 5.4, -3.5), (0.05, 12.6, -2.7), blue, LEGS)
    both(m, (-3.8, 5, -3.1), (-0.6, 7, -2.4), steel, LEGS)
    both(m, (-4.5, -0.2, -2.7), (0.15, 5, 2.7), steel, BOOTS)
    both(m, (-4.3, -0.2, -4.1), (-0.05, 2, -2.6), LEATHER, BOOTS)
    both(m, (-4.9, 4, -3.1), (0.3, 6.2, 3.1), FUR, BOOTS)
    return m


KINGDOM_SETS = (nevaria_guard, trovalia_guard)


def icon(model, bones):
    """As mesmas caixas da peça vestida, centralizadas para o inventário."""
    part = Model()
    part.boxes = [box for box in model.boxes if box.bone in bones]
    low, high = part.bounds()
    shift = [8 - (a + b) / 2 for a, b in zip(low, high)]
    moved = Model()
    for box in part.boxes:
        move = lambda point: [a + b for a, b in zip(point, shift)]
        moved.box(move(box.start), move(box.end), box.material, box.rotation, move(box.origin))
    return moved


def write_set(model, name):
    model.write_geo(f"armor/{name}", BONES)
    for piece, bones in PIECES.items():
        shape = icon(model, bones)
        shape.write_item(f"{name}_{piece}", object_display(shape, 14.5))


if __name__ == "__main__":
    for ore in ORES:
        write_set(war(ore), f"{ore.id}_war")
        write_set(arcane(ore), f"{ore.id}_arcane")
    from armadura_umbralia import umbralia_guard
    from itens_solaria import solaria_guard
    from itens_cindaria import cindaria_guard
    for build in (*KINGDOM_SETS, solaria_guard, umbralia_guard, cindaria_guard):
        write_set(build(), build.__name__)
    # Estelária
    from itens_estelaria import estelaria_guard
    write_set(estelaria_guard(), "estelaria_guard")
