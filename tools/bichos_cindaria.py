"""Modelos e animações dos bichos de Cindária, usados por ``gerar_bichos.py``.

Medidas em pixels (16 = 1 bloco), de frente para -z. Os ticks de impacto acompanham ``CindariaAttacks``.
"""
import math

from bichos_trovalia import Bird, spread_wings
from gerar_chefes import ASH, BASALT, LAVA, MAGMA, animation
from gerar_mobs import BEAST, O, Beast
from modelagem import Material, ramp

PUPIL = Material("cindaria_pupil", ramp("#040202", "#0c0806", "#1a120c", "#30241a"), "bone")
EMBER = Material("cindaria_ember", ramp("#e8640c", "#ffa42c", "#ffd468", "#fff8d0"), "glow", glow=True)
COLUMN = Material("basalt_column", ramp("#1c1a20", "#343139", "#504c56", "#6e6974", "#928c98"), "rock")
COLUMN_TOP = Material("basalt_top", ramp("#48444e", "#625d69", "#7e7885", "#9c96a4", "#bcb6c4"), "rock")
HIDE = Material("armadillo_hide", ramp("#4c2c22", "#6c4232", "#8e5c46", "#ae7c62", "#cea088"), "leather")
CLAW = Material("cindaria_claw", ramp("#120e10", "#262024", "#40383e", "#60565c", "#867a80"), "bone")
SOOT = Material("soot", ramp("#141214", "#242124", "#383438", "#504a50", "#6e666c"), "cloth")
MEMBRANE = Material("ash_membrane", ramp("#4a4448", "#686064", "#888084", "#a8a0a2", "#cac2c2"), "leather")
SCALE = Material("serpent_scale", ramp("#0e0a0e", "#1e161c", "#34282e", "#4e3e44", "#705c62"), "rock")
CREST = Material("serpent_crest", ramp("#3c0a08", "#64140c", "#942412", "#c43e1c", "#ec6c38"), "leather")
FANG = Material("serpent_fang", ramp("#a88a5c", "#cdb080", "#e8d2a4", "#f8eccc"), "bone")


def basalt_armadillo():
    m = Beast(height=7, length=13, spread=3.6, legs=(-4, 4.4))
    m.bones["head"] = ("body", (0, 7, -6))
    m.bones["jaw"] = ("head", (0, 5.4, -10))
    m.bones["tail"] = ("body", (0, 6.4, 7))
    m.bones["ball"] = ("root", (0, 8, 0))
    m.on("body", 0, 4, 0, 9, 5, 14, HIDE).on("body", 0, 8, 0, 9.6, 1.2, 13, LAVA)
    # A couraça é um pedaço de penhasco: colunas de basalto inclinadas, mais altas no meio, com brasa entre elas.
    for i, z in enumerate((-5.4, -1.8, 1.8, 5.4)):
        rise = (0.4, 2, 1.8, 0)[i]
        m.on("body", 0, 6.6, z, 3.6, 5 + rise, 3.3, COLUMN, ("x", 10)).on("body", 0, 11.4 + rise, z + 0.4, 3, 0.8, 2.7, COLUMN_TOP, ("x", 10))
        m.pair("body", 3.7, 5.4, z + 0.3, 3.3, 4.8 + rise * 0.7, 3.2, COLUMN, ("x", 10)).pair("body", 3.7, 10 + rise * 0.7, z + 0.7, 2.7, 0.8, 2.6, COLUMN_TOP, ("x", 10))
        m.pair("body", 6, 3.4, z, 1.8, 5.2, 3.2, COLUMN, ("z", 8))
    m.on("head", 0, 4.6, -8, 5, 4.8, 4.6, HIDE).on("head", 0, 4.4, -11.4, 3.2, 3, 3.6, HIDE).on("head", 0, 5.4, -13.4, 1.8, 1.4, 0.8, PUPIL)
    m.on("head", 0, 9, -8, 4.4, 1.4, 4.4, COLUMN).on("head", 0, 7.8, -10.6, 2.6, 1, 2.4, COLUMN_TOP)
    m.pair("head", 2.5, 7, -9, 0.5, 1.2, 1.2, EMBER).pair("head", 2.4, 8.6, -6.8, 1.6, 3.4, 1.4, HIDE, ("z", 18)).on("jaw", 0, 3.6, -10.6, 2.4, 0.9, 3.6, HIDE)
    for name in m.legs:
        m.leg(name, 0, 1, 0, 2.6, 5, 2.8, HIDE).leg(name, 0, 0, -0.4, 3, 1.4, 3.6, HIDE)
        for x in (-0.9, 0, 0.9):
            m.leg(name, x, 0, -2.6, 0.6, 0.9, 1.6, CLAW)
    m.on("tail", 0, 5, 8.6, 3, 2.6, 4, COLUMN, ("x", -14)).on("tail", 0, 4, 11.6, 2, 1.8, 3.4, COLUMN_TOP, ("x", -20))
    # Enrolado: só esta bola aparece, no lugar do corpo.
    m.on("ball", 0, 1, 0, 11, 14, 11, COLUMN).on("ball", 0, 3, 0, 14.4, 10, 11, COLUMN).on("ball", 0, 3, 0, 11, 10, 14.4, COLUMN).on("ball", 0, 0.3, 0, 7, 15.4, 7, COLUMN_TOP)
    m.on("ball", 0, 4.6, 0, 15.8, 6.8, 6.8, COLUMN_TOP).on("ball", 0, 4.6, 0, 6.8, 6.8, 15.8, COLUMN_TOP)
    m.pair("ball", 3.9, 2.6, 0, 0.9, 10.8, 13.4, LAVA).on("ball", 0, 7.6, 0, 13.6, 0.9, 13.6, LAVA)
    return m


def ash_bat():
    m = Bird(hip=6, neck=(0, 9.6, -2), wing=(2.4, 10, 0), tip=10.4, legs=1.2)
    m.on("body", 0, 5.4, 0, 5, 6, 4.8, SOOT).on("body", 0, 9.4, -0.4, 6, 2.6, 5.4, ASH).on("body", 0, 6.4, -2.5, 1, 3.4, 0.5, LAVA, ("z", 20)).on("body", 0.8, 8, -2.6, 0.8, 2.4, 0.5, LAVA, ("z", -30))
    m.on("head", 0, 9.4, -3.6, 5, 4.6, 4.4, SOOT).on("head", 0, 9.8, -6.2, 2.4, 2, 1.4, ASH).both("head", 1.3, 11.6, -5.9, 1.2, 0.9, 0.5, EMBER, ("z", 14))
    # Orelhas enormes, acesas por dentro.
    m.both("head", 2.3, 13, -3, 2.6, 6, 1, SOOT, ("z", 16)).both("head", 2.3, 13.4, -3.5, 1.3, 4.2, 0.4, LAVA, ("z", 16))
    m.on("jaw", 0, 8.8, -5.2, 2.6, 1, 2.4, SOOT).both("head", 0.8, 8.8, -6.6, 0.5, 1.3, 0.5, FANG)
    # Asas rasgadas: dedos escuros, membrana de cinza e brasa comendo a borda.
    m.both("Wing", 6.4, 9.8, -1.6, 8.6, 1.2, 1.3, SOOT).both("Tip", 14.6, 9.8, -1.6, 8.8, 1, 1.1, SOOT, ("y", 8)).both("Wing", 10.4, 9.7, -2.8, 0.9, 1, 2.4, CLAW)
    for part, x, long in (("Wing", 3.6, 7), ("Wing", 6, 8.6), ("Wing", 8.6, 7.4), ("Tip", 11.4, 9), ("Tip", 13.8, 7.6), ("Tip", 16.2, 6), ("Tip", 18.2, 3.6)):
        m.both(part, x, 10.1, long / 2 - 1.2, 2.5, 0.4, long, MEMBRANE).both(part, x + 0.3, 10, long - 1.3, 1.5, 0.5, 1.2, LAVA)
    for part, x, long in (("Wing", 7.4, 9.4), ("Tip", 12.6, 9.4), ("Tip", 15.4, 7.4)):
        m.both(part, x, 9.9, long / 2 - 1.2, 0.6, 0.8, long, SOOT)
    m.both("Leg", 1.2, 3.4, 0.4, 1, 3, 1, SOOT).both("Leg", 1.2, 2.6, 0, 1.5, 1, 1.9, CLAW)
    m.on("tail", 0, 5.6, 4.2, 3.6, 0.5, 4, MEMBRANE, ("x", 24)).on("tail", 0, 4.4, 6.4, 1.8, 0.6, 1.4, LAVA, ("x", 24))
    return m


# Início e fim de cada gomo da serpente em z, largura e altura. Cada um pende do anterior.
COILS = (("body", -6, 8, 13, 11), ("coil1", 8, 21, 13.4, 11.4), ("coil2", 21, 34, 12, 10.4), ("coil3", 34, 46, 10, 8.8), ("coil4", 46, 57, 7.6, 7), ("tail", 57, 68, 5, 5))


def lava_serpent():
    m = Beast(height=6, length=12, spread=0, legs=())
    before = "root"
    for name, start, end, wide, tall in COILS:
        m.bones[name] = (before, (0, 6, start if name != "body" else 0))
        before = name
        middle, long = (start + end) / 2, end - start
        # Miolo de lava que aparece nas juntas, placas escuras por fora e barriga rachada.
        m.on(name, 0, 1.2, middle, wide - 2, tall - 2, long + 0.6, LAVA).on(name, 0, 0.6, middle, wide, tall - 1.2, long - 2, SCALE).on(name, 0, 0, middle, wide - 3, 1.6, long - 1.4, MAGMA)
        m.on(name, 0, tall - 1.6, middle, wide - 4, 2, long - 2.6, BASALT)
        m.pair(name, wide / 2, tall * 0.45, middle, 0.6, 1.1, long - 5, LAVA)
        # Crista em barbatana, que é o que se vê quando ela nada.
        high = tall * 0.62
        m.on(name, 0, tall - 0.4, middle - long * 0.2, 1.2, high + 1, long * 0.42, CREST, ("x", -24)).on(name, 0, tall - 0.4, middle + long * 0.24, 1.2, high * 0.8, long * 0.38, CREST, ("x", -24))
        m.on(name, 0, tall + high * 0.72, middle - long * 0.08, 0.8, 1.4, long * 0.36, LAVA, ("x", -24))
    m.bones["neck"] = ("body", (0, 6, -5))
    m.bones["head"] = ("neck", (0, 7, -18))
    m.bones["jaw"] = ("head", (0, 4.6, -20))
    m.on("neck", 0, 1.6, -12, 9, 8, 14.6, LAVA).on("neck", 0, 1, -9.4, 11.4, 9.6, 5.4, SCALE).on("neck", 0, 1.2, -15.2, 10.4, 9, 5, SCALE).on("neck", 0, 0.4, -12, 7.6, 1.4, 12, MAGMA)
    m.on("neck", 0, 10, -10, 1.2, 6.4, 6, CREST, ("x", -24)).on("neck", 0, 9.6, -15.4, 1.2, 5, 4, CREST, ("x", -24))
    # Cabeça em cunha, com chifres para trás e um leque aceso de cada lado.
    m.on("head", 0, 4, -21.4, 12, 7.4, 8, SCALE).on("head", 0, 4.4, -28, 8.6, 5, 7.4, SCALE).on("head", 0, 4.6, -32.6, 6, 3.6, 3, BASALT).on("head", 0, 9.2, -26, 5, 2, 9, BASALT, ("x", 12))
    m.pair("head", 1.6, 7.4, -33.6, 0.9, 0.8, 0.8, EMBER).pair("head", 4.8, 8.2, -25.2, 1.4, 1.7, 2.8, EMBER, ("y", 14)).pair("head", 4.9, 9.9, -25, 2, 1.2, 4.6, BASALT, ("y", 14))
    m.pair("head", 3.8, 10, -16.4, 2, 2.2, 8, FANG, ("x", -26)).pair("head", 4.4, 13, -10, 1.4, 1.5, 6, FANG, ("x", -40))
    for y, turn, long in ((8, -34, 9), (4.6, -8, 10), (1.2, 20, 8)):
        m.pair("head", 5.6 + long / 2, y, -18.6, long, 2.6, 0.8, CREST, ("z", turn)).pair("head", 6.4 + long, y + (long * 0.42 if turn < -20 else 0.8 if turn < 0 else -2.4), -18.6, 1.6, 2.4, 1.1, LAVA, ("z", turn))
    m.on("jaw", 0, 1.8, -26, 9, 2.6, 12, SCALE).on("jaw", 0, 4, -26, 6.6, 0.8, 10, LAVA).on("jaw", 0, 1, -24, 6, 1.2, 8, MAGMA)
    for z in (-32.4, -29.6, -27):
        m.pair("head", 3.4 if z > -31 else 2.4, 2.4, z, 1, 2.6, 1, FANG).pair("jaw", 3.6, 4, z + 1.4, 0.9, 1.8, 0.9, FANG)
    # Lâmina na ponta da cauda.
    m.on("tail", 0, 0.4, 70, 1.4, 9, 5, CREST, ("x", 20)).on("tail", 0, 2, 73.4, 1, 6, 2.4, LAVA, ("x", 20))
    return m


CREATURES = {f.__name__: f for f in (basalt_armadillo, ash_bat, lava_serpent)}


# Animações

LEGS = ("rightFront", "leftFront", "rightBack", "leftBack")
FOUR = {part: O for part in ("root", "root.pos", "body", "head", "jaw", "tail", *LEGS)}


def shuffle(side):
    """Passos curtos, com a couraça balançando em cima."""
    return {**FOUR, "rightFront": (side * 30, 0, 0), "leftFront": (side * -30, 0, 0), "rightBack": (side * -30, 0, 0), "leftBack": (side * 30, 0, 0), "body": (0, side * 2, side * 6),
            "head": (10, side * -6, side * -4), "tail": (0, side * 16, 0)}


# As patas sobem para dentro da bola.
TUCKED = {**{part: O for part in LEGS}, **{leg + ".pos": (0, 6, 0) for leg in LEGS}, "ball": O, "root.pos": O}
ARMADILLO_MOVES = {
    "idle": animation({0: FOUR, 14: {"head": (26, 10, 0)}, 20: {"head": (30, -8, 0), "jaw": (12, 0, 0), "rightFront": (-20, 0, 0)}, 26: {"head": (24, 8, 0), "jaw": O, "rightFront": (14, 0, 0)},
                       32: {"rightFront": O, "head": (28, 0, 0)}, 46: {"head": (-12, 0, 0), "tail": (0, 12, 0)}, 60: FOUR}, loop=True),
    "walk": animation({0: shuffle(1), 5: {"root.pos": (0, 0.5, 0)}, 10: shuffle(-1), 15: {"root.pos": (0, 0.5, 0)}, 20: shuffle(1)}, loop=True),
    "hide": animation({0: TUCKED, 8: {"ball": (9, 0, 5)}, 16: {"ball": (-7, 0, -5)}, 24: {"ball": (4, 0, 2)}, 32: {"ball": (-2, 0, 0)}, 60: TUCKED}, loop=True),
    "death": BEAST["death"],
}

HOVER = {part: O for part in ("root", "root.pos", "body", "head", "jaw", "tail", "rightWing", "leftWing", "rightTip", "leftTip", "rightLeg", "leftLeg")}
HOVER |= {"body": (24, 0, 0), "head": (-22, 0, 0), "rightLeg": (30, 0, 0), "leftLeg": (30, 0, 0)}


def flutter(up, tips, high):
    return {**spread_wings(up, tips), "root.pos": (0, high, 0)}


FLY = animation({0: {**HOVER, **flutter(44, 20, 0)}, 2: flutter(4, 34, 1), 4: flutter(-40, -8, 2.2), 6: flutter(-6, -34, 1), 8: {**HOVER, **flutter(44, 20, 0)}}, loop=True)
BAT_MOVES = {
    "idle": FLY, "walk": FLY, "fly": FLY,
    # Recua com as asas altas e avança de boca aberta.
    "bite": animation({0: {**HOVER, **flutter(20, 10, 0)}, 5: {**flutter(62, 28, 2), "body": (-24, 0, 0), "head": (6, 0, 0), "jaw": (46, 0, 0)}, 8: {**flutter(-36, -20, 0), "body": (44, 0, 0), "head": (-30, 0, 0), "jaw": (-4, 0, 0)},
                       12: {**flutter(30, 20, 1), "body": (30, 0, 0)}, 16: {**HOVER, **flutter(20, 10, 0)}}),  # 8
    # Encolhe-se nas asas e as abre de uma vez, sacudindo a cinza.
    "ash": animation({0: {**HOVER, **flutter(30, 14, 0)}, 4: flutter(-30, -14, 1), 8: flutter(40, 20, 1), 13: {**flutter(-64, -60, 3), "body": (4, 0, 0), "head": (20, 0, 0)},
                      16: {**flutter(30, 10, 0), "body": (-10, 0, 0), "head": (24, 0, 0), "jaw": (50, 0, 0)}, 18: flutter(6, -10, 1), 20: flutter(34, 14, 0), 22: {**flutter(4, -12, 1), "jaw": O}, 28: {**HOVER, **flutter(30, 14, 0)}}),  # 16
    "death": animation({0: {**HOVER, **flutter(40, 10, 0)}, 6: {"root": (60, 50, 40), **spread_wings(60, 40)}, 16: {"root": (170, 90, 0), "root.pos": (0, 9, 0), **spread_wings(-14, 24)}}, hold=True),
}

SPINE = [name for name, *_ in COILS[1:]]
LONG = {part: O for part in ("root", "root.pos", "body", "neck", "head", "jaw", *SPINE)}


def ripple(phase, swing, base=LONG):
    """Uma onda que corre da cabeça à cauda."""
    pose = dict(base)
    for i, name in enumerate(SPINE):
        pose[name] = (0, swing * (0.7 + i * 0.12) * math.sin(phase - i * 1.05), 0)
    turn = swing * 0.5 * math.sin(phase + 0.9)
    pose["body"] = (0, turn, 0)
    pose["neck"] = (base["neck"][0], -turn * 0.8, 0)
    return pose


def waves(length, swing, base):
    return animation({round(length * i / 8): ripple(-2 * math.pi * i / 8, swing, base) for i in range(9)}, loop=True)


REARED = {**LONG, "neck": (-46, 0, 0), "head": (42, 0, 0)}
# Em terra, a cauda fica enrolada de um lado, para caber na margem.
RESTING = {**REARED, "coil1": (0, 26, 0), "coil2": (0, 44, 0), "coil3": (0, 40, 0), "coil4": (0, 34, 0), "tail": (0, 24, 0)}


def curl(turn):
    return {name: (0, turn, 0) for name in SPINE}


SERPENT_MOVES = {
    "idle": animation({0: RESTING, 20: {"neck": (-42, 6, 0), "head": (38, 4, 0), "jaw": (8, 0, 0)}, 30: {"jaw": (3, 0, 0), "tail": (0, 36, 0)}, 44: {"neck": (-50, -6, 0), "head": (46, -4, 0), "tail": (0, 14, 0)}, 60: RESTING}, loop=True),
    "walk": waves(24, 34, {**LONG, "neck": (-30, 0, 0), "head": (28, 0, 0)}),
    "swim": waves(32, 22, {**LONG, "neck": (-24, 0, 0), "head": (20, 0, 0)}),
    "bite": animation({0: REARED, 5: {"neck": (-70, 0, 0), "head": (48, 0, 0), "jaw": (48, 0, 0), "root.pos": (0, 0, 4)}, 8: {"neck": (6, 0, 0), "head": (4, 0, 0), "jaw": (-2, 0, 0), "root.pos": (0, 0, -6)},
                       11: {"neck": (2, 0, 0), "head": (8, 0, 10), "root.pos": (0, 0, -5)}, 16: REARED}),  # 8
    # Mergulha a cabeça e salta esticada, com a cauda atrás.
    "leap": animation({0: LONG, 8: {"root": (16, 0, 0), "root.pos": (0, -5, 5), "neck": (10, 0, 0), "head": (14, 0, 0), "coil1": (-14, 0, 0), "coil2": (-10, 0, 0)},
                       13: {"root": (-34, 0, 0), "root.pos": (0, 2, 0), "neck": (-10, 0, 0), "head": (14, 0, 0), "jaw": (52, 0, 0), "coil1": (12, 0, 0), "coil2": (14, 0, 0), "coil3": (12, 0, 0), "coil4": (10, 0, 0)},
                       20: {"root": (4, 0, 0), "coil1": (6, 12, 0), "coil2": (4, -14, 0)}, 26: {"root": (22, 0, 0), "root.pos": O, "neck": (-26, 0, 0), "head": (6, 0, 0), "jaw": (10, 0, 0), "coil1": (-12, 20, 0), "coil2": (-8, 20, 0), "coil3": O, "coil4": O}, 36: REARED}),  # 12
    # A cauda dá a volta inteira pela frente.
    "swipe": animation({0: REARED, 8: {**curl(-34), "body": (0, 30, 0), "neck": (-54, -20, 0)}, 12: {**curl(8), "body": (0, -16, 0)}, 16: {**curl(46), "body": (0, -40, 0), "neck": (-40, 30, 0), "head": (36, 0, 0)}, 20: curl(38), 28: REARED}),  # 13
    "glob": animation({0: REARED, 9: {"neck": (-74, 0, 0), "head": (40, 0, 0), "jaw": (6, 0, 0), "root.pos": (0, 0, 3)}, 13: {"neck": (-20, 0, 0), "head": (10, 0, 0), "jaw": (56, 0, 0), "root.pos": (0, 0, -3)}, 18: {"jaw": (40, 0, 0)}, 26: REARED}),  # 13
    "death": animation({0: REARED, 8: {"neck": (-80, 20, 0), "head": (-20, 0, 0), "jaw": (54, 0, 0)}, 20: {"root": (0, 0, 150), "root.pos": (0, 9, 0), "neck": (6, 24, 0), "head": (0, 20, 0), "jaw": (30, 0, 0), **curl(22)}}, hold=True),
}

ANIMATIONS = {"armadillo": ARMADILLO_MOVES, "bat": BAT_MOVES, "lava_serpent": SERPENT_MOVES}
