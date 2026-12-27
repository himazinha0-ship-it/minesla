"""Modelos e animações dos bichos de Estelária, usados por ``gerar_bichos.py``.

Medidas em pixels (16 = 1 bloco), de frente para -z. Os ticks de impacto acompanham ``EstelariaAttacks``.
"""
import math

from conteudo import ESTELARIA
from gerar_chefes import animation
from modelagem import Material, Model, ramp

O = (0, 0, 0)
GLOW = ESTELARIA.glow
CRYSTAL = Material("lilac_crystal", ramp("#4a3288", "#7450bc", "#a47ce4", "#d0b0ff", "#f6e8ff"), "crystal")
BELL = Material("jelly_bell", ramp("#2a2266", "#463c98", "#6a60c8", "#968eea", "#ccc8ff"), "crystal")
FRILL = Material("jelly_frill", ramp("#8a7ab8", "#b4a4da", "#d8ccf2", "#f0e8ff", "#ffffff"), "cloth")
STARLIGHT = Material("star_dot", ramp("#a8c4ff", "#d4e4ff", "#f4f8ff", "#ffffff"), "glow", glow=True)
CORONA = Material("corona", ramp("#e08a30", "#ffbc58", "#ffe49c", "#fffbe8"), "glow", glow=True)
DISC = Material("eclipse_disc", ramp("#020206", "#05050c", "#0a0a16", "#121224"), "bone")
SHROUD = Material("dusk_shroud", ramp("#080a1e", "#101434", "#1c2250", "#2c3672", "#46529a"), "cloth")
BONE = Material("moon_bone", ramp("#7c7488", "#a69eb0", "#ccc4d2", "#e8e2ea", "#ffffff"), "bone")
HIDE = Material("whale_hide", ramp("#0c1034", "#161c50", "#242c70", "#364292", "#5464b8"), "cloth")
HIDE_DARK = Material("whale_dark", ramp("#060822", "#0c1036", "#161a4c", "#222a66", "#343f86"), "cloth")
PLEATS = Material("whale_belly", ramp("#8c84a0", "#b2aac2", "#d4cede", "#eeeaf2", "#ffffff"), "leather")


class Shape(Model):
    """Modelo com os ossos dados na criação."""

    def __init__(self, bones):
        super().__init__()
        self.bones = bones

    def on(self, bone, x, y, z, w, h, d, material, rotation=None):
        return self.center(x, y, z, w, h, d, material, rotation, None, bone)

    def pair(self, bones, x, y, z, w, h, d, material, rotation=None):
        """Peça e reflexo. ``bones`` é um osso do meio ou o par (direito, esquerdo)."""
        if isinstance(bones, str):
            bones = (bones, bones)
        for side, bone in zip((-1, 1), bones):
            turned = rotation if rotation is None or side < 0 or rotation[0] == "x" else (rotation[0], -rotation[1])
            self.on(bone, side * x, y, z, w, h, d, material, turned)
        return self


# Medusa Flutuante

TENTACLES = 8


def around(index):
    angle = math.radians(22.5 + index * 360 / TENTACLES)
    return math.sin(angle), math.cos(angle)


def drifting_jellyfish():
    bones = {"root": (None, O), "bell": ("root", (0, 14, 0)), "rim": ("bell", (0, 13, 0)), "arms": ("root", (0, 13, 0))}
    for i in range(TENTACLES):
        x, z = around(i)
        bones[f"upper{i}"] = ("root", (x * 5.4, 13, z * 5.4))
        bones[f"lower{i}"] = (f"upper{i}", (x * 5.4, 7, z * 5.4))
    m = Shape(bones)
    # Sino em camadas, com cantos arredondados por caixas giradas, e uma constelação por cima.
    m.on("bell", 0, 13.4, 0, 13, 4, 13, BELL).on("bell", 0, 13.6, 0, 12.6, 3.6, 12.6, BELL, ("y", 45)).on("bell", 0, 17, 0, 11, 2.6, 11, BELL).on("bell", 0, 17, 0, 10.4, 2.4, 10.4, BELL, ("y", 45))
    m.on("bell", 0, 19.4, 0, 7.4, 1.6, 7.4, BELL).on("bell", 0, 20.8, 0, 3.6, 0.9, 3.6, CRYSTAL).on("bell", 0, 21.2, 0, 1.8, 1.1, 1.8, STARLIGHT, ("y", 45))
    for x, y, z in ((3.4, 18.9, 1.6), (-2.8, 18.9, -3.2), (4.4, 18.9, -3), (-4, 18.9, 3)):
        m.on("bell", x, y, z, 1.1, 1, 1.1, STARLIGHT)
    for side in range(4):
        angle = math.radians(side * 90)
        for along, y in ((-3.6, 15.4), (0.6, 14.4), (3.8, 16)):
            x, z = 6.5 * math.sin(angle) + along * math.cos(angle), 6.5 * math.cos(angle) - along * math.sin(angle)
            m.on("bell", x, y, z, 1, 1, 1, STARLIGHT)
    # Babado claro na borda e o miolo aceso por baixo.
    for i in range(TENTACLES):
        x, z = around(i)
        m.on("rim", x * 6.2, 11.8, z * 6.2, 4.6, 2.2, 1.2, FRILL, ("y", 22.5 + i * 45))
    m.on("rim", 0, 12.6, 0, 8, 1.2, 8, GLOW)
    for x, z, tall in ((-1.6, -1.6, 9), (1.6, 1.4, 10.4), (-1.4, 1.8, 8), (1.8, -1.6, 7.4)):
        m.on("arms", x, 13 - tall, z, 2, tall, 2, FRILL).on("arms", x * 1.2, 13 - tall * 0.8, z * 1.2, 1.2, tall * 0.6, 1.2, GLOW)
    for i in range(TENTACLES):
        x, z = around(i)
        x, z = x * 5.4, z * 5.4
        m.on(f"upper{i}", x, 7, z, 1.1, 6, 1.1, CRYSTAL).on(f"lower{i}", x, 1.6 if i % 2 else 0, z, 0.8, 5.6 if i % 2 else 7.2, 0.8, CRYSTAL)
        m.on(f"lower{i}", x, 0.8 if i % 2 else -0.8, z, 1.3, 1.3, 1.3, STARLIGHT)
    return m


# Caçador do Eclipse

def eclipse_hunter():
    m = Shape({"root": (None, O), "robe": ("root", (0, 20, 0)), "body": ("root", (0, 20, 0)), "head": ("body", (0, 33, 0)), "halo": ("head", (0, 38, 1.6)),
               "rightArm": ("body", (-5.6, 31, 0)), "rightFore": ("rightArm", (-7, 22.6, 0)), "leftArm": ("body", (5.6, 31, 0)), "leftFore": ("leftArm", (7, 22.6, 0))})
    # Sem pernas: um manto em tiras que não encosta no chão.
    m.on("robe", 0, 13, 0, 7.4, 8, 5, SHROUD)
    for x, z, low, wide, turn in ((-3, -2.2, 5, 2.6, 6), (0, -2.6, 2.4, 2.8, 0), (3, -2.2, 6.4, 2.6, -6), (-3.2, 2.2, 3, 2.8, 8), (0.2, 2.8, 1.4, 3, 0), (3.2, 2.2, 4.2, 2.6, -8)):
        m.on("robe", x, low, z, wide, 15 - low, 0.9, SHROUD, ("z", turn) if turn else None)
    m.pair("robe", 3.9, 4.6, 0, 0.9, 10, 3.4, SHROUD, ("z", 8))
    # Tronco fino, costelas de osso e um cristal no lugar do coração.
    m.on("body", 0, 19.4, 0, 5.4, 12.6, 3.6, SHROUD).on("body", 0, 20.4, 0, 6.4, 1.6, 4.6, BONE).on("body", 0, 26.6, -2, 1.9, 2.8, 1.2, GLOW, ("z", 45))
    for y, wide in ((23, 5), (25.2, 6.2), (27.4, 7), (29.6, 7.4)):
        m.pair("body", wide / 4 + 0.7, y, -1.9, wide / 2 - 1, 0.9, 0.9, BONE, ("z", 12)).pair("body", wide / 2, y, 0, 0.8, 0.9, 3.6, BONE)
    m.on("body", 0, 30.8, 0, 12, 2.2, 5, SHROUD).on("body", 0, 15, 2.8, 8, 17, 0.8, SHROUD, ("x", 5))
    # Ombreiras em meia-lua, abertas para cima.
    m.pair("body", 7, 31.6, 0, 4.4, 1.8, 4.6, BONE, ("z", 16)).pair("body", 9.6, 32.8, 0, 1.6, 4.6, 3, BONE, ("z", 14)).pair("body", 9.7, 36.8, 0, 1, 2.6, 1.6, BONE, ("z", -12))
    # A cabeça é um disco preto na frente de uma coroa de luz.
    m.on("head", 0, 32, 0.4, 2.2, 3, 2.2, SHROUD).on("head", 0, 34.6, 0, 7, 6.8, 2.4, DISC).on("head", 0, 34.6, 0, 6.8, 6.8, 2.3, DISC, ("z", 45))
    m.on("head", 0, 34.2, 1.4, 8, 7.6, 0.7, CORONA).on("head", 0, 34.2, 1.4, 7.7, 7.6, 0.6, CORONA, ("z", 45))
    for i in range(12):
        angle = math.radians(i * 30)
        tall = 4.4 if i % 3 == 0 else 2.6
        reach = 4.3 + tall / 2
        m.on("halo", reach * math.sin(angle), 38 + reach * math.cos(angle) - tall / 2, 1.8, 0.9 if i % 3 else 1.3, tall, 0.6, CORONA, ("z", -i * 30))
    # Braços compridos que terminam em foices de osso.
    arms, fores = ("rightArm", "leftArm"), ("rightFore", "leftFore")
    m.pair(arms, 6.4, 22.6, 0, 2, 9.4, 2.2, SHROUD).pair(arms, 6.8, 21.8, 0, 2.6, 2.4, 2.8, BONE)
    m.pair(fores, 7, 14, 0, 1.7, 8.6, 1.8, SHROUD).pair(fores, 7, 16.6, -0.2, 2.4, 3.4, 2.6, BONE).pair(fores, 7, 12.8, -0.4, 2, 2, 2.6, BONE)
    for y, z, tall, deep, turn in ((9.4, -2.4, 5, 2.8, 34), (6.6, -6, 5, 2.5, 62), (6.6, -10.4, 4.6, 1.9, 92), (8.4, -14, 4, 1.2, 116)):
        m.pair(fores, 7, y, z, 0.9, tall, deep, BONE, ("x", -turn)).pair(fores, 7, y - 1.1, z - 0.3, 0.5, tall, 1, CORONA, ("x", -turn))
    return m


# Baleia Estelar

def star_whale():
    m = Shape({"root": (None, O), "body": ("root", (0, 26, 0)), "jaw": ("body", (0, 17, -18)), "rightFin": ("body", (-19, 16, -12)), "leftFin": ("body", (19, 16, -12)),
               "tail": ("body", (0, 28, 30)), "tail2": ("tail", (0, 29, 52)), "fluke": ("tail2", (0, 30, 72))})
    # Corpo em anéis que afinam para trás.
    m.on("body", 0, 9, -8, 38, 33, 34, HIDE).on("body", 0, 12, 18, 33, 28, 22, HIDE).on("body", 0, 38, -4, 28, 6, 40, HIDE_DARK).on("body", 0, 14, -8, 41, 20, 26, HIDE)
    m.on("body", 0, 11, -34, 34, 28, 22, HIDE).on("body", 0, 15, -48, 28, 21, 12, HIDE).on("body", 0, 19, -56, 20, 14, 8, HIDE_DARK).on("body", 0, 35, -34, 24, 6, 26, HIDE_DARK)
    # Barriga pregueada e o queixo largo, que abre.
    m.on("body", 0, 6, -4, 30, 5, 36, PLEATS).on("body", 0, 9.6, 20, 24, 4, 20, PLEATS)
    m.on("jaw", 0, 7, -34, 31, 8, 30, PLEATS).on("jaw", 0, 9, -52, 24, 7, 12, PLEATS).on("jaw", 0, 14, -44, 27, 1.6, 28, HIDE_DARK)
    m.pair("body", 13.6, 11.6, -43, 1.2, 6, 24, BONE).on("body", 0, 13, -57.4, 17, 5, 1.2, BONE)
    # Olhos pequenos e acesos, com uma pálpebra pesada.
    m.pair("body", 17.2, 19.4, -36, 1, 3, 3.4, STARLIGHT).pair("body", 17.6, 22, -36, 1.6, 1.6, 5.6, HIDE_DARK)
    # Constelação nos lados e nas costas.
    for x, y, z, size in ((20.7, 30, -18, 2), (20.7, 25, -10, 1.4), (20.7, 31, -2, 1.4), (20.7, 22, 3, 2), (19.2, 35, -12, 1.2), (16.7, 30, 14, 2), (16.7, 24, 22, 1.4), (16.7, 34, 25, 1.2), (17.2, 31, -30, 1.4), (17.2, 28, -42, 1.2)):
        m.pair("body", x, y, z, 0.6, size, size, STARLIGHT)
    for x, z, size in ((6, -20, 2), (-8, -8, 1.6), (9, 4, 1.4), (-4, 12, 2), (3, -34, 1.4), (-7, -40, 1.6)):
        m.on("body", x, 43.7 if z > -22 else 40.7, z, size, 0.7, size, STARLIGHT)
    # Cristais que cresceram pelas costas, no lugar da nadadeira.
    for x, z, wide, tall, turn in ((0, 4, 6, 15, ("x", -18)), (-5, -3, 4.4, 10, ("z", 22)), (5, -1, 4.4, 11, ("z", -22)), (1, 13, 4.6, 10, ("x", -32)), (-3, -13, 3.4, 7, ("z", 12)), (4, -12, 3, 6, ("z", -16))):
        m.on("body", x, 42, z, wide, tall, wide, CRYSTAL, turn)
    m.on("body", 0, 54, 1.4, 2.6, 5, 2.6, GLOW, ("x", -18))
    m.pair("body", 14, 37, -26, 3, 6, 3, CRYSTAL, ("z", 34)).pair("body", 13, 36, 20, 3, 6, 3, CRYSTAL, ("z", 34))
    # Nadadeiras compridas como asas.
    fins = ("rightFin", "leftFin")
    m.pair(fins, 26, 13, -10, 18, 4.4, 15, HIDE, ("z", 10)).pair(fins, 40, 10.6, -6, 16, 3.4, 12, HIDE, ("z", 12)).pair(fins, 52, 8.2, -1, 12, 2.4, 8, HIDE_DARK, ("z", 12))
    m.pair(fins, 27, 12.4, -10, 16, 1, 12, PLEATS, ("z", 10)).pair(fins, 34, 15.4, -14.4, 26, 1.4, 1.4, GLOW, ("z", 11))
    for name, y, z, w, h, d in (("tail", 15, 38, 25, 22, 20), ("tail", 18, 50, 19, 17, 10), ("tail2", 21, 60, 14, 13, 16), ("tail2", 24, 70, 9, 9, 8)):
        m.on(name, 0, y, z, w, h, d, HIDE).on(name, 0, y + h - 1, z, w * 0.7, 2.4, d, HIDE_DARK)
    m.pair("tail", 12.8, 27, 36, 0.6, 1.6, 1.6, STARLIGHT).pair("tail", 9.8, 30, 48, 0.6, 1.4, 1.4, STARLIGHT).pair("tail2", 7.2, 29, 60, 0.6, 1.4, 1.4, STARLIGHT)
    m.on("tail", 0, 36, 42, 3, 7, 3, CRYSTAL, ("x", -30)).on("tail2", 0, 33, 58, 2.4, 5, 2.4, CRYSTAL, ("x", -34))
    # Cauda aberta em meia-lua.
    m.on("fluke", 0, 26.4, 76, 10, 5, 9, HIDE).pair("fluke", 11, 27, 80, 18, 3.4, 11, HIDE, ("y", -24)).pair("fluke", 23, 27.4, 87, 14, 2.6, 7, HIDE_DARK, ("y", -36)).pair("fluke", 13, 28.8, 75.6, 20, 1.2, 1.2, GLOW, ("y", -24))
    return m


CREATURES = {f.__name__: f for f in (drifting_jellyfish, eclipse_hunter, star_whale)}


# Animações

def swell(table, frames):
    """Acrescenta a abertura e o fechamento do sino, que é mudança de tamanho."""
    table["bones"]["bell"]["scale"] = {f"{tick / 20:.4g}": {"vector": [wide, tall, wide], "easing": "easeInOutSine"} for tick, (wide, tall) in frames.items()}
    return table


def tentacles(spread, wave, lag=0.0):
    """Todos abertos ``spread`` graus para fora; ``wave`` corre em volta deles."""
    pose = {}
    for i in range(TENTACLES):
        x, z = around(i)
        for bone, part, late in ((f"upper{i}", 1, 0), (f"lower{i}", -0.7, 1.2)):
            angle = spread * part + wave * math.sin(lag + i * 1.6 - late)
            pose[bone] = (round(-z * angle, 2), 0, round(-x * angle, 2))
    return pose


def pulse(length, spread, wave):
    """Uma batida do sino: fecha depressa, subindo, e abre devagar."""
    quarter = length // 4
    table = animation({0: {"root": O, "root.pos": O, "bell": O, "rim": O, "arms": O, **tentacles(spread, wave)},
                       quarter: {"root.pos": (0, 1.6, 0), "arms": (5, 0, 3), **tentacles(spread * 0.2, wave, 1.6)},
                       quarter * 2: {"root.pos": (0, 2.4, 0), "root": (2, 0, 2), **tentacles(spread * 0.6, wave, 3.1)},
                       quarter * 3: {"root.pos": (0, 1, 0), "arms": (-5, 0, -3), **tentacles(spread, wave, 4.7)},
                       length: {"root": O, "root.pos": O, "bell": O, "rim": O, "arms": O, **tentacles(spread, wave)}}, loop=True)
    return swell(table, {0: (1.06, 0.94), quarter: (0.84, 1.14), quarter * 2: (0.96, 1.02), length: (1.06, 0.94)})


JELLYFISH_MOVES = {
    "idle": pulse(56, 12, 9),
    "walk": pulse(36, 22, 12),
    "death": swell(animation({0: {"root": O, "root.pos": O, "bell": O, "arms": O, **tentacles(12, 6)}, 16: {"root": (0, 0, 24), "root.pos": (0, -5, 0), "arms": (30, 0, 0), **tentacles(64, 10)}}, hold=True),
                   {0: (1, 1), 16: (1.3, 0.35)}),
}

FLOAT = {"root": O, "root.pos": O, "robe": O, "body": (4, 0, 0), "head": (-4, 0, 0), "halo": O, "rightArm": (-14, 0, 12), "leftArm": (-14, 0, -12), "rightFore": (-34, 0, 0), "leftFore": (-34, 0, 0)}
# Os dois braços abertos para trás, prontos para fechar em tesoura.
OPEN = {"rightArm": (-70, 62, 0), "leftArm": (-70, -62, 0), "rightFore": (-20, 0, 0), "leftFore": (-20, 0, 0), "body": (-12, 0, 0), "head": (8, 0, 0)}
SHUT = {"rightArm": (-84, -44, 0), "leftArm": (-84, 44, 0), "rightFore": (-8, 0, 0), "leftFore": (-8, 0, 0), "body": (22, 0, 0), "head": (-16, 0, 0)}
HIDDEN = {"root.pos": (0, -4, 0), "rightArm": (-20, 0, -26), "leftArm": (-20, 0, 26), "rightFore": (-100, 0, 0), "leftFore": (-100, 0, 0), "body": (26, 0, 0), "head": (20, 0, 0)}

HUNTER_MOVES = {
    "idle": animation({0: FLOAT, 20: {"root.pos": (0, 1.6, 0), "robe": (4, 0, 2), "halo": (0, 0, 30), "rightArm": (-18, 0, 15), "leftArm": (-10, 0, -15)},
                       40: {"root.pos": (0, 0.4, 0), "robe": (-3, 0, -2), "halo": (0, 0, 60), "head": (-4, 0, 9)}, 60: {**FLOAT, "halo": (0, 0, 90)}}, loop=True),
    # Desliza inclinado, com o manto para trás.
    "walk": animation({0: {**FLOAT, "root": (12, 0, 0), "robe": (24, 0, 0), "head": (-16, 0, 0), "rightArm": (26, 0, 14), "leftArm": (26, 0, -14)}, 6: {"root.pos": (0, 1.2, 0), "robe": (32, 0, 4)}, 12: {"robe": (24, 0, 0)},
                       18: {"root.pos": (0, 1.2, 0), "robe": (32, 0, -4)}, 24: {**FLOAT, "root": (12, 0, 0), "robe": (24, 0, 0), "head": (-16, 0, 0), "rightArm": (26, 0, 14), "leftArm": (26, 0, -14), "halo": (0, 0, 90)}}, loop=True),
    "slash": animation({0: FLOAT, 7: {**OPEN, "root.pos": (0, 1, 3)}, 11: {**SHUT, "root.pos": (0, 0, -6), "robe": (18, 0, 0)}, 15: {**SHUT, "root.pos": (0, 0, -5)}, 24: FLOAT}),  # 11
    # Some, reaparece de lado, some de novo e volta golpeando pelas costas.
    "eclipse": animation({0: FLOAT, 6: {**HIDDEN, "halo": (0, 0, 180)}, 15: HIDDEN, 18: {**FLOAT, "root.pos": (0, 3, 0), "rightArm": (-40, 0, 60), "leftArm": (-40, 0, -60), "halo": (0, 0, 270)}, 21: HIDDEN,
                          29: {**HIDDEN, "halo": (0, 0, 360)}, 33: {**OPEN, "root.pos": (0, 4, 3)}, 36: {**SHUT, "root.pos": (0, 0, -7)}, 40: {**SHUT, "root.pos": (0, 0, -6)}, 48: {**FLOAT, "halo": (0, 0, 360)}}),  # 36
    # Junta as foices na frente do disco e lança uma lasca de eclipse.
    "throw": animation({0: FLOAT, 9: {"rightArm": (-124, -28, 0), "leftArm": (-124, 28, 0), "rightFore": (-30, 0, 0), "leftFore": (-30, 0, 0), "body": (-14, 0, 0), "halo": (0, 0, 120), "root.pos": (0, 2, 2)},
                        13: {"rightArm": (-62, 24, 0), "leftArm": (-62, -24, 0), "body": (16, 0, 0), "head": (-14, 0, 0), "halo": (0, 0, 180), "root.pos": (0, 0, -3)}, 26: {**FLOAT, "halo": (0, 0, 180)}}),  # 13
    "death": animation({0: FLOAT, 16: {"root.pos": (0, -14, 0), "body": (60, 0, 0), "head": (40, 0, 0), "robe": (-20, 0, 0), "rightArm": (30, 0, 40), "leftArm": (30, 0, -40), "halo": (0, 0, -180)}}, hold=True),
}

DRIFT = {"root": O, "root.pos": O, "body": O, "jaw": O, "rightFin": O, "leftFin": O, "tail": O, "tail2": O, "fluke": O}


def fins(angle, sweep=0):
    return {"rightFin": (0, sweep, angle), "leftFin": (0, -sweep, -angle)}


def tail(first, second, third, side=0):
    return {"tail": (first, side, 0), "tail2": (second, side * 1.2, 0), "fluke": (third, side * 0.6, 0)}


def swim(length, flap, bend):
    """A cauda desce enquanto as nadadeiras sobem, com a ponta atrasada."""
    quarter = length // 4
    return animation({0: {**DRIFT, **fins(flap), **tail(bend, bend * 0.4, -bend)}, quarter: {"root.pos": (0, 2, 0), "body": (-bend * 0.3, 0, 0), **fins(0), **tail(0, bend, bend * 0.8)},
                      quarter * 2: {**fins(-flap), **tail(-bend, -bend * 0.4, bend)}, quarter * 3: {"root.pos": (0, -2, 0), "body": (bend * 0.3, 0, 0), **fins(0), **tail(0, -bend, -bend * 0.8)},
                      length: {**DRIFT, **fins(flap), **tail(bend, bend * 0.4, -bend)}}, loop=True)


BEACHED = {**DRIFT, "body": (3, 0, 4), "jaw": (6, 0, 0), **fins(-16, 14), **tail(-8, -8, -6)}
WHALE_MOVES = {
    "idle": swim(96, 10, 7),
    "walk": swim(64, 18, 12),
    # Empina, mergulha e fica encalhada, ofegante, até o tick 84.
    "dive": animation({0: DRIFT, 12: {"body": (-24, 0, 0), **fins(30), **tail(-12, -12, -16)}, 18: {"body": (34, 0, 0), "jaw": (0, 0, 0), **fins(-26, 40), **tail(10, 12, 16)}, 27: {"body": (30, 0, 0), "jaw": (22, 0, 0)},
                       34: BEACHED, 44: {"jaw": (12, 0, 0), "body": (2, 0, 5), **fins(-10, 14)}, 54: BEACHED, 64: {"jaw": (12, 0, 0), "body": (2, 0, 5), **fins(-10, 14)}, 76: BEACHED,
                       84: {"body": (-10, 0, 0), "jaw": O, **fins(-34), **tail(12, 12, 14)}, 92: {**fins(26), **tail(-10, -10, -12)}, 100: DRIFT}),  # 18 a 34
    # Desce de lado e gira o corpo inteiro, com a cauda por último.
    "swipe": animation({0: DRIFT, 12: {"body": (0, -34, -8), **tail(0, 0, 0, -22), **fins(14)}, 18: {"body": (0, 96, 10), **tail(-4, -4, 0, 30), **fins(-8)}, 22: {"body": (0, 180, 6), **tail(0, 0, 0, 34)},
                        28: {"body": (0, 300, 2), **tail(0, 0, 0, 12), **fins(6)}, 36: {"body": (0, 360, 0), **tail(0, 0, 0), **fins(0)}, 44: {**DRIFT, "body": (0, 360, 0)}}),  # 20
    # Canta de cabeça erguida; cada nota é uma estrela que cai.
    "song": animation({0: DRIFT, 16: {"body": (-20, 0, 0), "jaw": (18, 0, 0), **fins(24), **tail(10, 8, 6)}, 26: {"jaw": (6, 0, 0), **fins(10)}, 32: {"jaw": (24, 0, 0), **fins(26), "body": (-22, 0, 3)}, 42: {"jaw": (6, 0, 0), **fins(10)},
                       48: {"jaw": (24, 0, 0), **fins(26), "body": (-22, 0, -3)}, 60: {"jaw": (8, 0, 0), **fins(10), "body": (-14, 0, 0)}, 76: DRIFT}),
    "death": animation({0: DRIFT, 18: {"body": (8, 0, 66), "jaw": (20, 0, 0), "root.pos": (0, -4, 0), **fins(-30), **tail(-16, -14, -10)}}, hold=True),
}

ANIMATIONS = {"jellyfish": JELLYFISH_MOVES, "hunter": HUNTER_MOVES, "whale": WHALE_MOVES}
