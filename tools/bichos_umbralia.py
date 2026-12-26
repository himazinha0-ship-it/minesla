"""Os animais e monstros de Umbrália: modelos e animações. Quem grava os arquivos é ``gerar_bichos.py``.

Medidas em pixels (16 = 1 bloco), de frente para -z. Nos giros, x positivo leva o topo para trás; z positivo abre para fora
uma peça em pé. Os ticks de impacto acompanham ``UmbraliaAttacks``.
"""
import math

from conteudo import BONE, DARK, GOLD, LEATHER, WOOD
from gerar_chefes import IVORY, PUPIL, Rig, animation
from gerar_mobs import BEAST, CROUCH, HUMANOID, O, STAND, Beast
from modelagem import Material, Model, ramp

VIOLET_GLOW = Material("violet_glow", ramp("#8a2cd8", "#b866ff", "#dcaaff", "#fbf0ff"), "glow", glow=True)
TEAL_GLOW = Material("teal_glow", ramp("#0c9a8a", "#2cd8b8", "#8cf8dc", "#eafff8"), "glow", glow=True)
AMBER_GLOW = Material("amber_glow", ramp("#d87808", "#ffae28", "#ffdc7c", "#fff8dc"), "glow", glow=True)
GREEN_GLOW = Material("green_glow", ramp("#4c9a10", "#86d828", "#c4f870", "#f6ffd8"), "glow", glow=True)
DEER = Material("deer", ramp("#3a2450", "#543872", "#745094", "#946eb4", "#b894d2"), "cloth")
DEER_LIGHT = Material("deer_light", ramp("#9a88ac", "#b8a6c8", "#d4c6e0", "#eae0f2", "#ffffff"), "cloth")
ANTLER = Material("violet_antler", ramp("#4c3c4a", "#6e5a6a", "#94808e", "#bcaab4", "#e4d8dc"), "bone")
OWL = Material("owl", ramp("#2a1e2e", "#443248", "#604a64", "#806884", "#a48ca8"), "cloth")
OWL_LIGHT = Material("owl_light", ramp("#8c7c84", "#b0a0a4", "#d0c2c2", "#e8dedb", "#fffaf4"), "cloth")
TOAD = Material("toad", ramp("#12302c", "#1c4a42", "#2a685a", "#408a74", "#64ae94"), "rock")
TOAD_BELLY = Material("toad_belly", ramp("#5c7a5c", "#7e9c74", "#a2bc90", "#c6d8b0", "#e8f2d4"), "bone")
SNAIL = Material("snail", ramp("#4c3c50", "#6a566c", "#8c768a", "#ae98a8", "#d2c0ca"), "bone")
SHELL = Material("shell", ramp("#341a3e", "#50295c", "#703e7c", "#94589c", "#bc82be"), "rock")
SHELL_LIGHT = Material("shell_light", ramp("#8a6a58", "#ac8c72", "#ccb092", "#e4ceb0", "#f8ead2"), "bone")
MOSS = Material("moss", ramp("#20300f", "#304818", "#446424", "#5e8434", "#80a84c"), "cloth")
CAP = Material("cap", ramp("#5a1430", "#841e44", "#b0305a", "#d85478", "#f490a4"), "bone")
CAP_VIOLET = Material("cap_violet", ramp("#321450", "#4e2478", "#7038a2", "#9658c8", "#c08ae6"), "bone")
STALK = Material("stalk", ramp("#9a8c84", "#bcaea2", "#d8ccbe", "#ece4d8", "#fffaf2"), "bone")
SHADE = Material("shade", ramp("#08060f", "#110d1e", "#1d1630", "#2c2246", "#443664"), "rock")
SHADE_LIGHT = Material("shade_light", ramp("#241a3c", "#382a58", "#523e78", "#70589a", "#947cbe"), "rock")
PANTHER = Material("panther", ramp("#0a0814", "#141022", "#201a34", "#30284a", "#463c66"), "cloth")
PANTHER_LIGHT = Material("panther_light", ramp("#241c38", "#34294e", "#483a68", "#605084", "#7e6ea2"), "cloth")
BARK = Material("bark", ramp("#17101a", "#261b2a", "#392a3c", "#503d52", "#6c566c"), "wood")
BARK_LIGHT = Material("bark_light", ramp("#3a2c3c", "#524054", "#6e5a70", "#8c788c", "#ac9aaa"), "wood")
LEAVES = Material("violet_leaves", ramp("#2c1450", "#46247a", "#6538a2", "#8a58c6", "#b488e4"), "rock")
LEAVES_DARK = Material("violet_leaves_dark", ramp("#1c0c36", "#301856", "#482878", "#643e98", "#8660b8"), "rock")
FUNGAL_SKIN = Material("fungal_skin", ramp("#2c3428", "#424e3a", "#5e6c50", "#7e8c6a", "#a4b08c"), "bone")
FUNGAL_RAGS = Material("fungal_rags", ramp("#1e1620", "#302432", "#463648", "#604c62", "#7e6880"), "cloth")
WITCH_SKIN = Material("witch_skin", ramp("#38482c", "#526640", "#708858", "#92a874", "#b8ca98"), "bone")
ROBE = Material("marsh_robe", ramp("#101a1a", "#1a2a28", "#283e3a", "#3a564e", "#527468"), "cloth")
ROBE_TRIM = Material("marsh_trim", ramp("#2c1838", "#442654", "#603a74", "#805496", "#a47aba"), "cloth")
HAIR = Material("marsh_hair", ramp("#3a4438", "#586454", "#7a8874", "#9eaa96", "#c4cebc"), "cloth")
GLASS = Material("flask_glass", ramp("#5c7c80", "#86a8aa", "#b0ced0", "#d8ecec", "#ffffff"), "crystal")


def mushroom(m, bone, x, y, z, size, cap, stalk=2.0):
    """Cogumelo com o pé em y. ``size`` é a largura do chapéu."""
    m.on(bone, x, y, z, size * 0.36, stalk + 0.6, size * 0.36, STALK).on(bone, x, y + stalk, z, size, size * 0.34, size, cap)
    return m.on(bone, x, y + stalk + size * 0.3, z, size * 0.62, size * 0.22, size * 0.62, cap)


# Animais

def violet_deer():
    m = Beast(height=17, length=15, spread=2.5, legs=(-5.6, 6.2))
    m.on("body", 0, 13.4, -3.8, 7, 8.4, 8, DEER).on("body", 0, 14, 3.8, 6.6, 7.6, 8.6, DEER).on("body", 0, 13, -0.4, 5, 1.2, 13, DEER_LIGHT)
    # Pintas claras no lombo e o peito felpudo.
    for x, y, z in ((3.45, 18.4, -4.6), (3.45, 16.2, -2), (3.25, 18.8, 1.6), (3.25, 16.6, 4), (3.25, 19, 6)):
        m.pair("body", x, y, z, 0.5, 1.3, 1.3, DEER_LIGHT)
    m.on("body", 0, 15, -8.2, 4.6, 6.6, 2, DEER_LIGHT, ("x", -14))
    m.bones["head"] = ("body", (0, 19, -7))
    m.bones["jaw"] = ("head", (0, 29, -13))
    m.on("head", 0, 18, -9, 4, 12.6, 4.6, DEER, ("x", -20)).on("head", 0, 28, -13.4, 4.6, 5, 6, DEER).on("head", 0, 28.4, -17.8, 3, 3.2, 3.6, DEER_LIGHT)
    m.on("head", 0, 30.4, -19.8, 1.8, 1.3, 0.6, DARK).pair("head", 2.35, 30.2, -14.6, 0.5, 1.6, 1.7, PUPIL).on("jaw", 0, 27.4, -16.6, 2.6, 1.2, 4.6, DEER_LIGHT)
    m.pair("head", 4, 31.6, -11.6, 4.6, 2.2, 1.1, DEER, ("z", -18)).pair("head", 4.1, 31.9, -12.2, 3.2, 1.2, 0.4, DEER_LIGHT, ("z", -18))
    # Galhada fina como galhos, com flores acesas nas pontas.
    m.pair("head", 2.5, 32, -11.6, 1.2, 6.4, 1.2, ANTLER, ("z", 24)).pair("head", 5.2, 37, -11, 1.1, 7.6, 1.1, ANTLER, ("z", 14)).pair("head", 5.4, 43.4, -11, 1, 5, 1, ANTLER, ("z", -20))
    m.pair("head", 3.4, 35.4, -14, 0.9, 5, 0.9, ANTLER, ("x", -40)).pair("head", 7.6, 39.6, -10.8, 0.9, 5.4, 0.9, ANTLER, ("z", 44)).pair("head", 5.4, 39.6, -8.6, 0.9, 5, 0.9, ANTLER, ("x", 44))
    for x, y, z in ((3.4, 39.2, -15.8), (9.6, 43, -10.8), (4.6, 47.8, -11), (5.4, 42.8, -6.6)):
        m.pair("head", x, y, z, 1.8, 1.8, 1.8, VIOLET_GLOW, ("z", 45))
    for name in m.legs:
        back = name == "Back"
        m.leg(name, 0.1, 8, 0, 2.9 if back else 2.6, 9, 4.4 if back else 3.2, DEER).leg(name, 0.1, 1.4, 0.5 if back else 0, 1.7, 7.4, 1.9, DEER_LIGHT)
        m.leg(name, 0.1, 0, 0.2 if back else -0.2, 2.1, 1.7, 2.5, DARK)
    m.on("tail", 0, 17, 8.6, 2.6, 4.4, 1.6, DEER, ("x", -16)).on("tail", 0, 16.6, 9.2, 2, 3.8, 1, DEER_LIGHT, ("x", -16))
    return m


class Bird(Model):
    bones = {"root": (None, (0, 0, 0)), "body": ("root", (0, 3.4, 0)), "head": ("body", (0, 11, 0)), "tail": ("body", (0, 4.4, 3)),
             "rightWing": ("body", (-3.8, 10.4, 0)), "leftWing": ("body", (3.8, 10.4, 0)), "rightTip": ("rightWing", (-4.4, 5, 0)), "leftTip": ("leftWing", (4.4, 5, 0)),
             "rightLeg": ("root", (-1.8, 3.4, 0)), "leftLeg": ("root", (1.8, 3.4, 0))}

    def on(self, bone, x, y, z, w, h, d, material, rotation=None):
        return self.center(x, y, z, w, h, d, material, rotation, None, bone)

    def both(self, part, x, y, z, w, h, d, material, rotation=None):
        """Uma peça de cada lado: ``part`` é ``Wing``, ``Tip``, ``Leg`` ou o nome de um osso do meio."""
        bones = ("right" + part, "left" + part) if "right" + part in self.bones else (part, part)
        for side, bone in zip((-1, 1), bones):
            turned = rotation if rotation is None or side < 0 or rotation[0] == "x" else (rotation[0], -rotation[1])
            self.on(bone, side * x, y, z, w, h, d, material, turned)
        return self


def owl():
    m = Bird()
    m.on("body", 0, 2.4, 0, 7.4, 8.8, 6.4, OWL).on("body", 0, 3, -3.1, 5.8, 7.6, 0.9, OWL_LIGHT)
    # Peito rajado.
    for x, y in ((-1.8, 4.2), (0, 3.6), (1.8, 4.2), (-1, 6), (1, 6), (-2, 7.8), (0, 7.8), (2, 7.8)):
        m.on("body", x, y, -3.6, 0.8, 1.2, 0.4, OWL)
    # Cabeça enorme, com os dois discos claros em volta dos olhos e as "orelhas" de penas.
    m.on("head", 0, 10.6, -0.4, 8.8, 7.2, 7.2, OWL).both("head", 2, 11.4, -4, 3.7, 4.6, 0.8, OWL_LIGHT).both("head", 2, 12.4, -4.4, 2.3, 2.3, 0.6, AMBER_GLOW).both("head", 2, 12.9, -4.8, 1.1, 1.3, 0.5, PUPIL)
    m.on("head", 0, 11.2, -4.9, 1.1, 2.2, 1.4, GOLD).both("head", 2, 16, -4.1, 4, 1, 1.2, OWL, ("z", -20)).both("head", 3.6, 16.6, -2, 1.9, 3.8, 1.4, OWL, ("z", 22)).both("head", 3.7, 17, -2.6, 1, 2.6, 0.4, OWL_LIGHT, ("z", 22))
    m.both("Wing", 4.3, 4.6, 0.2, 1.3, 6.4, 6, OWL).both("Wing", 4.9, 5.2, 0.2, 0.4, 1, 5, OWL_LIGHT).both("Tip", 4.3, -1.6, 0.8, 1.1, 7, 4.8, OWL).both("Tip", 4.8, 1.4, 0.8, 0.4, 1, 4, OWL_LIGHT)
    m.both("Leg", 1.8, 0.8, 0, 1.9, 3, 1.9, OWL_LIGHT).both("Leg", 1.8, 0, -0.8, 2.6, 0.9, 3, GOLD)
    m.on("tail", 0, 1.4, 4, 4.6, 5.4, 1.2, OWL, ("x", 24)).on("tail", 0, 1.6, 4.8, 3.6, 1, 0.4, OWL_LIGHT, ("x", 24))
    return m


def glow_toad():
    m = Beast(height=4.6, length=8, spread=4.6, legs=(-3.4, 3.4))
    m.bones["throat"] = ("head", (0, 3, -6))
    m.on("body", 0, 2, 0.8, 10.4, 6, 9.6, TOAD, ("x", 12)).on("body", 0, 1.4, 0, 8.4, 1.8, 9, TOAD_BELLY).on("body", 0, 7, 1.6, 7.4, 2, 6.4, TOAD, ("x", 12))
    # Cabeça larga, boca de orelha a orelha e olhos saltados.
    m.on("head", 0, 4.4, -5.8, 10, 4, 6, TOAD).on("jaw", 0, 2.6, -5.8, 9.6, 1.9, 5.8, TOAD_BELLY).on("throat", 0, 1.6, -6, 6, 2.6, 4, TOAD_BELLY)
    m.pair("head", 3.4, 7.6, -5.4, 3, 3, 3, TOAD).pair("head", 4, 8.2, -6.2, 2.2, 1.9, 2, AMBER_GLOW).pair("head", 4.4, 8.8, -7, 1.5, 0.7, 0.7, PUPIL)
    # Verrugas acesas em duas fileiras.
    for x, y, z, w in ((2.4, 9, -0.6, 1.9), (4, 7.8, 1.6, 1.5), (2, 8.6, 3, 2.2), (4.4, 6.4, 4, 1.4), (0.9, 7.8, 5.2, 1.2), (4.9, 5, -1.6, 1.3)):
        m.pair("body", x, y, z, w, w * 0.8, w, TEAL_GLOW)
    m.leg("Front", 0.6, 1, 0, 2.4, 4.4, 2.6, TOAD, ("z", 14)).leg("Front", 1.2, 0, -1, 3.6, 1, 3.4, TOAD_BELLY)
    m.leg("Back", 1, 1.4, -0.4, 3.6, 4.6, 7, TOAD, ("x", 14)).leg("Back", 1.8, 0, -2, 3.8, 1.1, 6.4, TOAD)
    for x in (-1.2, 0, 1.2):
        m.leg("Back", 1.8 + x, 0, -5.8, 0.8, 0.8, 1.8, TOAD_BELLY)
    return m


class Snail(Bird):
    bones = {"root": (None, (0, 0, 0)), "body": ("root", (0, 3, 0)), "head": ("body", (0, 3, -6)), "tail": ("body", (0, 1, 6)), "shell": ("body", (0, 4, 1)),
             "rightStalk": ("head", (-1.5, 9.6, -11)), "leftStalk": ("head", (1.5, 9.6, -11))}


def giant_snail():
    m = Snail()
    m.on("body", 0, 0, 0.6, 8, 4, 13, SNAIL)
    m.on("head", 0, 0, -8, 7.4, 3.4, 6, SNAIL).on("head", 0, 2, -9.4, 6, 8, 5, SNAIL, ("x", -16)).on("head", 0, 6.4, -11.6, 5.4, 4.4, 4.4, SNAIL)
    m.both("head", 1.4, 5.2, -13.4, 0.9, 2.6, 0.9, SNAIL, ("x", -20))
    m.both("Stalk", 1.6, 10, -11.6, 1.1, 7, 1.1, SNAIL, ("z", 12)).both("Stalk", 2.4, 16.4, -11.6, 2.4, 2.4, 2.4, TEAL_GLOW).both("Stalk", 2.4, 17, -12.9, 1, 1.2, 0.4, PUPIL)
    m.on("tail", 0, 0, 9, 6.6, 3, 6, SNAIL).on("tail", 0, 0, 13, 4, 2, 4, SNAIL)
    # Casca: discos cada vez menores e mais largos, de pé, girados para parecerem redondos.
    for wide, size, material in ((8, 16, SHELL), (10, 12, SHELL_LIGHT), (11.6, 8.6, SHELL), (13, 4.6, SHELL_LIGHT)):
        for turn in (None, ("x", 45)):
            m.on("shell", 0, 11.6 - size / 2, 2 + (16 - size) * 0.08, wide, size, size, material, turn)
    m.on("shell", 0, 19.6, 2.6, 7, 1.6, 7, MOSS).on("shell", 1, 18.6, 7.4, 5, 1.6, 4, MOSS, ("x", 45)).both("shell", 2.6, 18.4, 0, 1.4, 3, 1.4, MOSS)
    mushroom(m, "shell", -1.6, 20.6, 2.4, 5, CAP_VIOLET, 3)
    mushroom(m, "shell", 2, 20.6, 4.4, 3.4, CAP, 1.8)
    mushroom(m, "shell", 1.6, 20.4, 0, 2.4, TEAL_GLOW, 1.4)
    return m


# Hostis

class Spider(Beast):
    """Pernas finas e altas, muito mais compridas que o corpo."""

    PAIRS = ("Front", "Mid", "Rear", "Back")

    def __init__(self, height, length, spread, legs):
        super().__init__(height, length, spread, ())
        self.legs = dict(zip(self.PAIRS, legs))
        for name, z in self.legs.items():
            for side, x in (("right", -1), ("left", 1)):
                self.bones[side + name] = ("root", (x * spread, height, z))


def shadow_spider():
    m = Spider(height=11, length=7, spread=2.2, legs=(-2.4, -0.8, 0.8, 2.4))
    m.on("body", 0, 8.8, 0, 5, 4.4, 7, SHADE).on("body", 0, 12.8, 0, 2.6, 1.4, 5, SHADE_LIGHT)
    m.on("head", 0, 8.4, -5.4, 5.6, 5, 4.6, SHADE).pair("head", 1.5, 10.6, -7.9, 1.6, 1.8, 0.5, VIOLET_GLOW, ("z", -20))
    for x, y in ((0.7, 12.4), (2.4, 12.4), (2.5, 9.2)):
        m.pair("head", x, y, -7.8, 0.8, 0.8, 0.5, VIOLET_GLOW)
    m.pair("jaw", 1.3, 5.6, -7.4, 1.1, 3.8, 1.2, SHADE_LIGHT, ("x", 16))
    # Abdome erguido em gota, com uma caveira acesa nas costas e farrapos de sombra.
    m.on("tail", 0, 9.6, 6.4, 7, 7, 6, SHADE, ("x", -26)).on("tail", 0, 11.6, 10.4, 8.6, 8.4, 6.6, SHADE, ("x", -26)).on("tail", 0, 15.4, 14.2, 5, 5, 4.4, SHADE, ("x", -26))
    m.pair("tail", 1.7, 19.4, 8.4, 1.9, 0.6, 2.2, VIOLET_GLOW, ("x", -26)).on("tail", 0, 20.6, 11, 1.2, 0.6, 2.4, VIOLET_GLOW, ("x", -26))
    for x, y, z, tall in ((-4, 6, 9, 7), (4, 6, 9, 7), (-2, 5.6, 12.6, 8), (2, 5.6, 12.6, 8), (0, 9, 16, 7)):
        m.on("tail", x, y, z, 1.6, tall, 0.5, SHADE_LIGHT, ("x", 14))
    for name, angle in zip(m.legs, (34, 11, -11, -34)):
        fan = math.tan(math.radians(angle))
        m.leg(name, 4.3, 13.5, -fan * 4.3, 10.8, 1.5, 1.5, SHADE, ("z", -37)).leg(name, 8.6, 16.4, -fan * 8.6, 2, 2.2, 2, SHADE_LIGHT)
        m.leg(name, 10.7, 0, -fan * 10.7, 1.2, 17.6, 1.2, SHADE, ("z", -13.5)).leg(name, 12.4, 0, -fan * 12.4, 0.8, 4, 0.8, VIOLET_GLOW, ("z", -13.5))
    return m


def night_panther():
    m = Beast(height=12, length=18, spread=2.7, legs=(-6.4, 7))
    m.bones["jaw"] = ("head", (0, 12, -13))
    m.bones["tailEnd"] = ("tail", (0, 10, 18))
    m.on("body", 0, 8.6, -4.6, 7.6, 7.6, 8.4, PANTHER).on("body", 0, 9.4, 2.4, 6, 6, 7, PANTHER).on("body", 0, 8.8, 7, 7, 7.4, 6, PANTHER)
    m.on("body", 0, 14.8, -5.4, 5, 2.4, 5.4, PANTHER).on("body", 0, 8.2, -1, 4.4, 1, 14, PANTHER_LIGHT)
    # Rosetas quase apagadas nos flancos.
    for x, y, z in ((3.7, 13, -6), (3.7, 10.6, -3.4), (2.9, 13, 1), (2.9, 11, 3.6), (3.4, 13.6, 6.4), (3.4, 11, 8.4)):
        m.pair("body", x, y, z, 0.5, 1.6, 1.8, PANTHER_LIGHT, ("x", 45))
    m.on("head", 0, 11, -8.8, 5.4, 6, 4, PANTHER).on("head", 0, 11.4, -12.4, 6.6, 5.8, 5.6, PANTHER).on("head", 0, 11.8, -16, 4.2, 3, 2.8, PANTHER_LIGHT).on("head", 0, 14, -17.5, 1.7, 1, 0.5, DARK)
    m.pair("head", 1.9, 14.4, -15.3, 1.7, 1.1, 0.5, VIOLET_GLOW, ("z", -18)).pair("head", 2.5, 16.6, -11.4, 2.2, 2.4, 1.3, PANTHER, ("z", 12)).pair("head", 2.5, 16.8, -12.1, 1.2, 1.5, 0.4, PANTHER_LIGHT, ("z", 12))
    m.on("jaw", 0, 10.6, -14.8, 3.6, 1.4, 4.4, PANTHER_LIGHT).pair("head", 1.4, 10.2, -17, 0.8, 2.2, 0.8, IVORY).pair("jaw", 1.1, 11.8, -16.7, 0.6, 1, 0.6, IVORY)
    for name in m.legs:
        back = name == "Back"
        m.leg(name, 0.2, 5, 0, 3, 7, 4.8 if back else 3.6, PANTHER).leg(name, 0.2, 0.6, 0.8 if back else 0, 2.3, 5.4, 2.4, PANTHER).leg(name, 0.2, 0, -0.8 if back else -1, 3.2, 1.8, 4.2, PANTHER)
        for x in (-1, 0, 1):
            m.leg(name, 0.2 + x, 0, -3.4, 0.5, 0.7, 1, IVORY)
    m.on("tail", 0, 11, 13.6, 1.8, 1.8, 9, PANTHER, ("x", 16)).on("tailEnd", 0, 9.4, 21.4, 1.7, 1.7, 8, PANTHER, ("x", -14)).on("tailEnd", 0, 10.6, 25.8, 2.3, 2.3, 3, PANTHER_LIGHT, ("x", -34))
    return m


class Trunk(Rig):
    """A árvore: tronco no lugar do corpo, galhos no lugar dos braços e um rosto que se esconde na casca."""

    def __init__(self):
        super().__init__(leg=10, torso=40, shoulder=8, arm=32, hip=5)
        self.bones["face"] = ("body", (0, 36, -7))


def awakened_tree():
    r = Trunk()
    # Raízes que viram pés.
    r.limb(4.4, 3, 12, 7, BARK, "Leg")
    r.limb(5, 0, 6, 7.4, BARK, "Shin")
    r.both((-13, 0, -2), (-6, 3, 1.6), BARK, "Shin", ("z", 14))
    r.both((-8, 0, -11), (-4.4, 3, -2), BARK, "Shin", ("x", 12))
    r.both((-7.4, 0, 2), (-3.6, 3, 10), BARK, "Shin", ("x", -12))
    # Tronco torto, com casca solta, musgo e cogumelos.
    r.on("body", 0, 8, 0, 15, 12, 14, BARK).on("body", 0.6, 19, 0.4, 13, 14, 12.6, BARK).on("body", -0.4, 32, 0, 14.4, 16, 13.4, BARK).on("body", 0, 46, 0, 11, 8, 11, BARK)
    for x, y, z, w, tall, d in ((-7.6, 12, 1, 1.6, 20, 5), (7.2, 22, -2, 1.6, 22, 4), (-3, 10, -7.2, 4, 17, 1.6), (4.6, 9, -7, 3, 12, 1.6), (2, 14, 7, 5, 26, 1.6), (-4.6, 30, 6.8, 3, 14, 1.6)):
        r.on("body", x, y, z, w, tall, d, BARK_LIGHT)
    r.on("body", -5.6, 33, 4, 6, 1.6, 7, MOSS).on("body", 5.6, 18.6, 3, 5, 1.4, 7, MOSS)
    for x, y, z, w in ((8.2, 16, 1, 5), (8, 20, 3.6, 3.6), (-8.2, 24, -1, 4.4)):
        r.on("body", x, y, z, w, 1.3, w, CAP_VIOLET).on("body", x, y - 0.6, z, w * 0.7, 0.7, w * 0.7, TEAL_GLOW)
    # Rosto: no sono ele recua para dentro do tronco.
    r.pair((-5.6, 38, -7.9), (-1.6, 41, -6.8), VIOLET_GLOW, "face", ("z", 20))
    r.pair((-6.4, 41, -8.3), (-1, 42.6, -6.8), BARK_LIGHT, "face", ("z", 20))
    r.on("face", 0, 34, -7.4, 1.8, 5, 1.6, BARK_LIGHT)
    r.on("face", 0, 28.4, -7.1, 9, 4.4, 0.8, DARK)
    for i, x in enumerate((-3.6, -1.8, 0, 1.8, 3.6)):
        r.on("face", x, 28.4 if i % 2 else 30.8, -7.5, 1.1, 2, 0.8, VIOLET_GLOW)
    # Galhos: braço, antebraço e dedos finos.
    r.limb(8.6, r.elbow - 1, r.arm_top + 1, 5.4, BARK, "Arm")
    r.both((-12.6, 40, -1.6), (-9.6, 42.4, 1.4), BARK_LIGHT, "Arm", ("z", 30))
    r.limb(8.6, r.hand + 1, r.elbow + 1, 4.4, BARK, "Fore")
    r.both((-12.8, r.elbow - 9, -0.7), (-11.4, r.elbow - 2, 0.7), BARK, "Fore", ("z", 30))
    r.both((-14.6, r.elbow - 11, -2), (-10.8, r.elbow - 7.6, 2), LEAVES, "Fore")
    r.limb(8.6, r.hand - 1, r.hand + 2, 5, BARK, "Hand")
    for x, z, a in ((-10.6, -1.8, 10), (-8, -2.2, 0), (-5.8, -1.6, -12), (-8, 2, 0)):
        r.both((x - 0.7, r.hand - 8, z - 0.7), (x + 0.7, r.hand, z + 0.7), BARK_LIGHT, "Hand", ("z", a) if a else None)
    # Copa larga em três camadas.
    r.on("head", 0, 50, 0, 6, 6, 6, BARK)
    for x, y, z, w, tall, d, material in ((0, 50, 0, 38, 9, 38, LEAVES_DARK), (0, 58, 0, 32, 8, 32, LEAVES), (1, 65, -1, 22, 7, 22, LEAVES_DARK), (0, 71, 0, 13, 5, 13, LEAVES),
                                          (-15, 47, -9, 10, 8, 11, LEAVES), (14, 48, 9, 12, 8, 11, LEAVES), (13, 53, -13, 12, 9, 10, LEAVES), (-13, 54, 13, 12, 9, 11, LEAVES_DARK)):
        r.on("head", x, y, z, w, tall, d, material)
    for x, z, tall in ((-16, -15, 9), (10, -18, 7), (18, 2, 8), (-18, 7, 7), (4, 18, 9)):
        r.on("head", x, 50 - tall, z, 2, tall, 2, LEAVES)
    return r


def fungal_zombie():
    r = Rig(leg=12, torso=12, shoulder=5.8, arm=13, hip=2.2)
    t = r.top
    r.limb(2.2, 5, 12, 3.8, FUNGAL_RAGS, "Leg")
    r.limb(2.2, 0, 6, 3.5, FUNGAL_SKIN, "Shin")
    r.on("body", 0, 11.6, 0, 7.8, 12.4, 4.4, FUNGAL_RAGS).on("body", -1.6, 13, -2.3, 3.8, 6, 0.6, FUNGAL_SKIN)
    for y in (14, 15.8, 17.6):
        r.on("body", -1.6, y, -2.6, 3.4, 0.7, 0.4, BONE)
    # Corcunda de micélio, com cogumelos saindo dela.
    r.on("body", 1, 18, 3.2, 8, 7, 4.4, STALK, ("x", 14))
    mushroom(r, "body", 3.4, 23.4, 4, 6, CAP_VIOLET, 3)
    mushroom(r, "body", -2.6, 22.6, 4.4, 4, CAP, 2)
    mushroom(r, "body", -4.6, 18, 3.4, 3, TEAL_GLOW, 1)
    r.limb(5.8, r.elbow, r.arm_top + 1.6, 3.6, FUNGAL_RAGS, "Arm")
    r.limb(5.8, r.hand, r.elbow + 0.4, 3.2, FUNGAL_SKIN, "Fore")
    r.limb(5.8, r.hand - 1.4, r.hand + 0.4, 3.5, FUNGAL_SKIN, "Hand")
    # O braço esquerdo inchou e virou prateleira de fungos.
    r.on("leftFore", 6.2, r.hand - 1, 0, 5.2, 7, 5.2, STALK).on("leftHand", 6.2, r.hand - 4, -0.4, 4.4, 3.6, 4.4, FUNGAL_SKIN)
    for y, w in ((r.hand + 1, 4.6), (r.hand + 3.6, 3.6)):
        r.on("leftFore", 8.8, y, 0, w, 1, w, CAP)
    # Meio rosto; o resto da cabeça é um chapéu enorme, torto, de pintas acesas.
    r.on("head", 0, t, 0, 7.6, 5.6, 7.6, FUNGAL_SKIN).on("head", 0, t + 0.8, -3.9, 4, 1.4, 0.5, DARK).on("head", -1.8, t + 3, -4, 1.9, 1.5, 0.5, GREEN_GLOW).on("head", 2, t + 3.2, -4, 1, 1, 0.5, GREEN_GLOW)
    r.on("head", 0.4, t + 4.8, 0.2, 6, 2, 6, STALK).on("head", 0.4, t + 6.4, 0.2, 15, 3, 15, CAP_VIOLET, ("z", 6)).on("head", 0.6, t + 9.2, 0.2, 11, 2.6, 11, CAP_VIOLET, ("z", 6)).on("head", 0.9, t + 11.6, 0.2, 6, 1.6, 6, CAP_VIOLET, ("z", 6))
    for x, y, z in ((-4.6, 9.2, -5), (5.4, 8.6, -4.6), (0.6, 11.2, -3.6), (-3.6, 11.4, 2.6), (4.6, 11, 3), (-5.6, 9, 4.6)):
        r.on("head", x, t + y, z, 2.2, 0.9, 2.2, TEAL_GLOW, ("z", 6))
    for x, z in ((-5.4, -5), (5.6, -4), (4.6, 5.4)):
        r.on("head", x, t + 2.8, z, 0.7, 4, 0.7, STALK)
    return r


def flask(r, bone, x, y, z, size, liquid):
    r.on(bone, x, y, z, size, size, size, liquid).on(bone, x, y + size, z, size * 0.45, size * 0.5, size * 0.45, GLASS).on(bone, x, y + size * 1.45, z, size * 0.6, size * 0.3, size * 0.6, WOOD)


def marsh_witch():
    r = Rig(leg=12, torso=12, shoulder=5.4, arm=13, hip=2)
    t = r.top
    # Vestido em camadas até o chão, com a barra enlameada.
    r.limb(2, 0, 12, 3, WITCH_SKIN, "Leg")
    for y, w in ((8, 9), (4.4, 10.6), (1, 12)):
        r.on("body", 0, y, 0, w, 4.4, w - 1.6, ROBE).on("body", 0, y, 0, w + 0.5, 0.9, w - 1.1, ROBE_TRIM)
    r.on("body", 0, 12, 0, 7.6, 11.6, 5, ROBE).on("body", 0, 11.8, 0, 8.2, 1.6, 5.6, LEATHER).on("body", 0, 21, 0, 10.4, 3.4, 7, ROBE_TRIM)
    # Caixote de frascos nas costas.
    r.on("cape", 0, 12, 5.4, 9.4, 1.2, 5.4, WOOD).on("cape", 0, 16.4, 8, 9.4, 1, 0.8, WOOD)
    r.pair((-4.8, 12, 2.8), (-3.8, 19, 8.2), WOOD, "cape")
    for x, z, liquid in ((-2.2, 4.4, GREEN_GLOW), (2, 4.4, VIOLET_GLOW), (-1.6, 6.8, AMBER_GLOW), (2.2, 6.9, TEAL_GLOW)):
        flask(r, "cape", x, 13.2, z, 2.8, liquid)
    # Frascos pequenos no cinto.
    for x, liquid in ((-3, VIOLET_GLOW), (3, GREEN_GLOW)):
        flask(r, "body", x, 8.6, -3.6, 1.8, liquid)
    r.limb(5.4, r.elbow, r.arm_top + 1.4, 3.6, ROBE, "Arm")
    r.limb(5.4, r.hand + 1.4, r.elbow + 0.6, 4.6, ROBE, "Fore")
    r.limb(5.4, r.hand + 1.2, r.hand + 2.4, 5, ROBE_TRIM, "Fore")
    r.limb(5.4, r.hand - 1.6, r.hand + 1.6, 2.4, WITCH_SKIN, "Hand")
    flask(r, "rightHand", -5.4, r.hand - 3.6, -2.4, 3.2, GREEN_GLOW)
    # Rosto comprido, queixo fino, nariz torto e cabelo escorrido.
    r.on("head", 0, t, 0, 7, 8, 7, WITCH_SKIN).on("head", 0, t - 1.6, -2.4, 3, 2.4, 2.4, WITCH_SKIN).on("head", 0, t + 2.4, -4.8, 1.7, 3.4, 3, WITCH_SKIN, ("x", 20)).on("head", 0.6, t + 2.4, -6.2, 0.9, 0.9, 0.7, CAP)
    r.pair((-2.8, t + 4.6, -3.9), (-1.2, t + 5.8, -3.3), AMBER_GLOW, "head")
    r.on("head", 0, t + 1, -3.6, 3.4, 0.7, 0.4, DARK)
    r.pair((-4.4, t - 4, -2.6), (-3.2, t + 7, 3.4), HAIR, "head")
    r.on("head", 0, t - 5, 3.7, 7.6, 12, 1.2, HAIR)
    # Chapéu: um cogumelo do pântano, de aba caída e ponta dobrada.
    r.on("head", 0, t + 6.8, 0, 17, 1.4, 17, ROBE)
    r.pair((-9.6, t + 5.4, -7), (-7.6, t + 7.6, 7), ROBE, "head", ("z", 20))
    r.on("head", 0, t + 8, 0, 9, 3.6, 9, ROBE).on("head", 0, t + 8, 0, 9.5, 1.3, 9.5, ROBE_TRIM)
    r.on("head", 0.6, t + 11.2, 0.6, 6, 4, 6, ROBE, ("z", -12)).on("head", 2.4, t + 14.6, 1.6, 3.6, 4, 3.6, ROBE, ("z", -36)).on("head", 5, t + 16, 2, 2, 3.4, 2, ROBE, ("z", -70))
    mushroom(r, "head", -4.6, t + 8, -4.6, 3.2, TEAL_GLOW, 1)
    mushroom(r, "head", -6.2, t + 8, -1.6, 2.4, CAP, 0.8)
    return r


CREATURES = {f.__name__: f for f in (violet_deer, owl, glow_toad, giant_snail, shadow_spider, night_panther, awakened_tree, fungal_zombie, marsh_witch)}


# Animações

def stride(side, reach):
    """Passo leve: pares na diagonal."""
    a = side * reach
    return {**CROUCH, "rightFront": (a, 0, 0), "leftFront": (-a, 0, 0), "rightBack": (-a, 0, 0), "leftBack": (a, 0, 0)}


GATHERED = {**CROUCH, "rightFront": (52, 0, 0), "leftFront": (44, 0, 0), "rightBack": (-50, 0, 0), "leftBack": (-42, 0, 0)}
STRETCHED = {"rightFront": (-58, 0, 0), "leftFront": (-66, 0, 0), "rightBack": (54, 0, 0), "leftBack": (62, 0, 0)}

DEER_MOVES = {
    # Pasta, levanta a cabeça de repente e escuta.
    "idle": animation({0: CROUCH, 14: {"head": (78, 0, 0)}, 22: {"head": (80, 5, 0), "jaw": (12, 0, 0)}, 28: {"jaw": O}, 34: {"head": (78, -5, 0), "jaw": (12, 0, 0)}, 44: {"head": (76, 0, 0), "jaw": O},
                       52: {"head": (-6, 0, 0), "tail": (30, 0, 0)}, 60: {"head": (-4, 26, 0)}, 72: {"head": (-4, 24, 0), "tail": O}, 80: {"head": (-4, -22, 0)}, 92: {"head": (-2, -20, 0)}, 104: CROUCH}, loop=True),
    "walk": animation({0: stride(1, 24), 5: {"root.pos": (0, 0.6, 0), "head": (5, 0, 0)}, 10: stride(-1, 24), 15: {"root.pos": (0, 0.6, 0), "head": (5, 0, 0)}, 20: stride(1, 24)}, loop=True),
    # Saltos longos, com as quatro patas fora do chão.
    "run": animation({0: {**GATHERED, "body": (8, 0, 0)}, 4: {**STRETCHED, "root.pos": (0, 7, 0), "body": (-12, 0, 0), "head": (8, 0, 0), "tail": (60, 0, 0)}, 8: {"root.pos": (0, 6, 0), "body": (4, 0, 0)},
                      13: {**GATHERED, "body": (8, 0, 0)}}, loop=True),
    "death": BEAST["death"],
}

PERCHED = {part: O for part in ("root", "root.pos", "body", "head", "tail", "rightWing", "leftWing", "rightTip", "leftTip", "rightLeg", "leftLeg")}


def flap(wing, tip, lift):
    return {**PERCHED, "root": (58, 0, 0), "root.pos": (0, 5 + lift, 4), "head": (-54, 0, 0), "tail": (-30, 0, 0), "rightWing": (0, 0, wing), "leftWing": (0, 0, -wing), "rightTip": (0, 0, tip), "leftTip": (0, 0, -tip),
            "rightLeg": (70, 0, 0), "leftLeg": (70, 0, 0)}


OWL_MOVES = {
    # A cabeça gira quase até as costas; o corpo não se mexe.
    "idle": animation({0: PERCHED, 16: {"head": (0, 0, 0)}, 22: {"head": (0, 85, 0)}, 44: {"head": (0, 85, 18)}, 50: {"head": O}, 66: {"head": O}, 72: {"head": (0, -110, 0)}, 92: {"head": (0, -110, -18)}, 98: {"head": O},
                       106: {"body": (0, 0, 0), "rightWing": (0, 0, 20), "leftWing": (0, 0, -20), "head": (10, 0, 0)}, 114: PERCHED}, loop=True),
    "walk": animation({0: {**PERCHED, "root": (0, 0, 8), "rightLeg": (-24, 0, 0), "leftLeg": (24, 0, 0)}, 6: {**PERCHED, "root": (0, 0, -8), "rightLeg": (24, 0, 0), "leftLeg": (-24, 0, 0)},
                       12: {**PERCHED, "root": (0, 0, 8), "rightLeg": (-24, 0, 0), "leftLeg": (24, 0, 0)}}, loop=True),
    "fly": animation({0: flap(128, -14, 0), 5: flap(58, 24, 1.6), 9: flap(74, 34, 1), 14: flap(128, -14, 0)}, loop=True),
    "death": animation({0: PERCHED, 14: {"root": (-88, 0, 0), "root.pos": (0, 3, 0), "rightWing": (0, 0, 84), "leftWing": (0, 0, -84), "head": (0, 30, 0)}}, hold=True),
}

SQUAT = {**CROUCH, "throat.pos": O}
TOAD_MOVES = {
    # O papo enche e esvazia.
    "idle": animation({0: SQUAT, 8: {"throat.pos": (0, -0.9, -1.2)}, 16: {"throat.pos": O}, 24: {"throat.pos": (0, -0.9, -1.2)}, 32: SQUAT, 50: {"head": (-6, 0, 0)}, 60: SQUAT}, loop=True),
    "walk": animation({0: SQUAT, 4: {"root.pos": (0, -0.8, 0), "body": (-8, 0, 0), "rightBack": (-10, 0, 0), "leftBack": (-10, 0, 0)},
                       8: {"root.pos": (0, 6, 0), "body": (-18, 0, 0), "rightBack": (76, 0, 0), "leftBack": (76, 0, 0), "rightFront": (-50, 0, 0), "leftFront": (-50, 0, 0)},
                       13: {"root.pos": (0, 2.6, 0), "body": (12, 0, 0), "rightBack": (10, 0, 0), "leftBack": (10, 0, 0), "rightFront": (-34, 0, 0), "leftFront": (-34, 0, 0)}, 16: SQUAT, 20: SQUAT}, loop=True),
    "death": BEAST["death"],
}

OUT = {part: O for part in ("root", "root.pos", "body", "head", "head.pos", "tail", "tail.pos", "shell", "shell.pos", "rightStalk", "leftStalk", "rightStalk.pos", "leftStalk.pos")}
TUCKED = {"head.pos": (0, 1.4, 11), "tail.pos": (0, 0.6, -9), "shell.pos": (0, -2.6, 0), "rightStalk.pos": (0, -8, 2), "leftStalk.pos": (0, -8, 2)}
SNAIL_MOVES = {
    "idle": animation({0: OUT, 20: {"head": (0, 10, 0), "rightStalk": (-14, 0, 10), "leftStalk": (10, 0, 0)}, 40: {"head": (4, -8, 0), "rightStalk": (8, 0, 0), "leftStalk": (-16, 0, -12)}, 60: OUT}, loop=True),
    "walk": animation({0: OUT, 14: {"head.pos": (0, 0, -1.6), "tail.pos": (0, 0, -1.4), "shell": (4, 0, 0), "head": (6, 0, 0)}, 28: {"head.pos": O, "tail.pos": (0, 0, 0.8), "shell": (-3, 0, 0)}, 40: OUT}, loop=True),
    "hide": animation({0: {**OUT, **TUCKED}, 20: {"shell": (0, 0, 2)}, 40: {**OUT, **TUCKED}}, loop=True),
    "death": animation({0: OUT, 12: {**TUCKED, "root": (0, 0, 40)}, 20: {"root": (0, 0, 88), "root.pos": (0, 4, 0)}}, hold=True),
}

SPIDER_LEGS = [side + name for name in Spider.PAIRS for side in ("right", "left")]
PERCH = {part: O for part in ("root", "root.pos", "body", "head", "jaw", "tail", *SPIDER_LEGS)}


def tiptoe(side):
    pose = dict(PERCH)
    for i, name in enumerate(Spider.PAIRS):
        for x, word in ((-1, "right"), (1, "left")):
            forward = side * x * (1 if i % 2 else -1)
            pose[word + name] = (0, forward * 16, x * (16 if forward > 0 else 0))
    return pose


def forelegs(angle, swing=0):
    return {"rightFront": (0, -swing, -angle), "leftFront": (0, swing, angle), "rightMid": (0, 0, -angle * 0.5), "leftMid": (0, 0, angle * 0.5)}


# As pernas se fecham em volta do corpo.
FOLDED = {**{leg: (0, 0, -34 if leg.startswith("left") else 34) for leg in SPIDER_LEGS}, "root.pos": (0, -6, 0)}
SHADOW_MOVES = {
    "idle": animation({0: PERCH, 22: {"root.pos": (0, 1.4, 0), "tail": (-8, 0, 0), "jaw": (10, 0, 0), "head": (0, 0, 14)}, 44: {"root.pos": O, "head": (0, 0, -14)}, 60: PERCH}, loop=True),
    "walk": animation({0: tiptoe(1), 7: tiptoe(-1), 14: tiptoe(1)}, loop=True),
    "bite": animation({0: PERCH, 5: {"root.pos": (0, 3, 3), "body": (-18, 0, 0), "jaw": (-34, 0, 0), **forelegs(40)}, 8: {"root.pos": (0, -3, -7), "body": (22, 0, 0), "head": (10, 0, 0), "jaw": (20, 0, 0), **forelegs(-14, 26)},
                       11: {"root.pos": (0, -2, -6)}, 16: PERCH}),  # 8
    # Fecha-se e some no 8; volta no 20, já de pernas erguidas, e crava no 28.
    "vanish": animation({0: PERCH, 6: {**FOLDED, "head": (20, 0, 0)}, 18: {**FOLDED}, 23: {**PERCH, "root.pos": (0, 4, 2), "body": (-26, 0, 0), "jaw": (-34, 0, 0), **forelegs(52)}, 26: {"root.pos": (0, 5, 3)},
                         28: {"root.pos": (0, -4, -6), "body": (24, 0, 0), "jaw": (20, 0, 0), **forelegs(-14, 26)}, 32: {"root.pos": (0, -3, -5)}, 40: PERCH}),
    "death": animation({0: PERCH, 14: {**{leg: (0, 0, -58 if leg.startswith("left") else 58) for leg in SPIDER_LEGS}, "root": (0, 0, 176), "root.pos": (0, 13, 0)}}, hold=True),
}

LOW = {**CROUCH, "tailEnd": O}
STALK_POSE = {"root.pos": (0, -2, 0), "head": (6, 0, 0)}


def prowl(side):
    return {**LOW, **stride(side, 26), **STALK_POSE, "body": (3, side * 4, 0), "tail": (0, side * 12, 0), "tailEnd": (0, side * 22, 0)}


PANTHER_MOVES = {
    "idle": animation({0: LOW, 24: {"head": (3, 10, 0), "tail": (0, 16, 0), "tailEnd": (0, 34, 0)}, 48: {"head": (3, -10, 0), "tail": (0, -16, 0), "tailEnd": (0, -34, 0)}, 70: LOW}, loop=True),
    "walk": animation({0: prowl(1), 9: prowl(-1), 18: prowl(1)}, loop=True),
    "run": animation({0: {**LOW, **GATHERED, "body": (8, 0, 0), "tail": (-20, 0, 0)}, 4: {"root.pos": (0, 2, 0)}, 7: {**STRETCHED, "body": (-6, 0, 0), "head": (6, 0, 0), "root.pos": O, "tail": (10, 0, 0)},
                      14: {**LOW, **GATHERED, "body": (8, 0, 0), "tail": (-20, 0, 0)}}, loop=True),
    "swipe": animation({0: LOW, 5: {"body": (-14, 12, 0), "jaw": (24, 0, 0), "rightFront": (-96, 0, 30), "root.pos": (0, 0, 2)}, 8: {"body": (4, -14, 0), "head": (0, 12, 0), "rightFront": (-40, 0, -30), "root.pos": (0, -1, -3)},
                        12: {"body": (-12, -12, 0), "rightFront": O, "leftFront": (-96, 0, -30)}, 15: {"body": (4, 14, 0), "head": (0, -12, 0), "leftFront": (-40, 0, 30), "root.pos": (0, -1, -5)}, 22: LOW}),  # 8 e 15
    # Cola no chão, balança o quadril e voa com as patas abertas.
    "pounce": animation({0: LOW, 5: {"root.pos": (0, -5, 4), "body": (8, 0, 0), "head": (-10, 0, 0), "rightFront": (-60, 0, 0), "leftFront": (-60, 0, 0), "rightBack": (-56, 0, 0), "leftBack": (-56, 0, 0), "tail": (-30, 0, 0)},
                         8: {"body": (8, 0, 6)}, 11: {"body": (8, 0, -6)},
                         15: {"root.pos": O, "body": (-24, 0, 0), "head": (6, 0, 0), "jaw": (46, 0, 0), "rightFront": (-86, 0, 26), "leftFront": (-86, 0, -26), "rightBack": (64, 0, 0), "leftBack": (64, 0, 0)},
                         22: {"body": (18, 0, 0), "jaw": (10, 0, 0), "rightFront": (-30, 0, 0), "leftFront": (-30, 0, 0), "rightBack": (10, 0, 0), "leftBack": (10, 0, 0)}, 32: LOW}),  # 13
    "death": BEAST["death"],
}

GROWN = {**STAND, "face.pos": O, "rightArm": (-6, 0, 22), "leftArm": (-6, 0, -22), "rightFore": (-14, 0, -8), "leftFore": (-14, 0, 8), "rightHand": O, "leftHand": O,
         **{part: O for part in ("rightLeg", "leftLeg", "rightShin", "leftShin", "root", "root.pos", "body", "head")}}
# Galhos erguidos dentro da copa e rosto recolhido: uma árvore qualquer.
ASLEEP = {**GROWN, "face.pos": (0, 0, 3.4), "rightArm": (0, 0, 164), "leftArm": (0, 0, -164), "rightFore": (0, 0, -150), "leftFore": (0, 0, 150)}


def stomp(side):
    return {**GROWN, "root": (0, 0, side * 5), "head": (0, 0, side * -3), "rightLeg": (side * 24, 0, 0), "leftLeg": (side * -24, 0, 0), "rightArm": (side * -18 - 6, 0, 24), "leftArm": (side * 18 - 6, 0, -24)}


TREE_MOVES = {
    "idle": animation({0: GROWN, 30: {"body": (2, 0, 2), "head": (0, 0, -3), "rightArm": (-10, 0, 27), "leftArm": (-10, 0, -27)}, 60: GROWN}, loop=True),
    "hide": animation({0: ASLEEP, 40: ASLEEP}, loop=True),
    "wake": animation({0: ASLEEP, 5: {"body": (0, 0, 3)}, 8: {"body": (0, 0, -3)}, 11: {"body": (0, 0, 3), "face.pos": O}, 18: {"body": (-12, 0, 0), "rightArm": (-20, 0, 100), "leftArm": (-20, 0, -100)}, 26: GROWN}),
    "walk": animation({0: stomp(1), 9: {"root.pos": (0, 1.6, 0)}, 18: stomp(-1), 27: {"root.pos": (0, 1.6, 0)}, 36: stomp(1)}, loop=True),
    "slash": animation({0: GROWN, 9: {"rightArm": (-70, 40, 60), "rightFore": (-10, 0, 0), "body": (-4, -36, 0), "head": (0, 10, 0)}, 12: {"rightArm": (-84, -40, 0), "rightFore": O, "body": (12, 34, 0)},
                        16: {"rightArm": (-80, -48, 0), "body": (12, 38, 0)}, 26: GROWN}),  # 12
    "overhead": animation({0: GROWN, 10: {"rightArm": (-172, 0, 14), "leftArm": (-172, 0, -14), "body": (-18, 0, 0)}, 14: {"rightArm": (-178, 0, 14), "leftArm": (-178, 0, -14), "body": (-22, 0, 0)},
                           17: {"rightArm": (-62, 0, 0), "leftArm": (-62, 0, 0), "rightFore": (-6, 0, 0), "leftFore": (-6, 0, 0), "body": (42, 0, 0), "head": (-10, 0, 0)}, 24: {"body": (40, 0, 0)}, 34: GROWN}),  # 17
    # Enfia o braço no chão no 14; as raízes saem embaixo do alvo no 26.
    "roots": animation({0: GROWN, 9: {"leftArm": (-150, 0, -20), "body": (-10, 14, 0)}, 14: {"leftArm": (-46, 10, 0), "leftFore": (-4, 0, 0), "body": (44, -8, 0), "head": (-14, 0, 0), "root.pos": (0, -2, 0)},
                        20: {"body": (46, -8, 2)}, 23: {"body": (46, -8, -2)}, 27: {"body": (38, -8, 0)}, 40: GROWN}),
    "death": animation({0: GROWN, 10: {"body": (-10, 0, 6), "rightArm": (-30, 0, 70), "leftArm": (-30, 0, -70)}, 20: {"root": (-86, 0, 0), "root.pos": (0, 6, 0), "face.pos": (0, 0, 3.4)}}, hold=True),
}


def shamble(side):
    return {**STAND, "body": (16, side * 6, side * 7), "head": (-8, 0, side * -14), "rightArm": (-70 + side * 8, 0, 6), "leftArm": (-18 - side * 10, 0, -4), "rightLeg": (side * 26, 0, 0), "leftLeg": (side * -14, 0, 0)}


FUNGAL_MOVES = {
    "idle": animation({0: {**STAND, "body": (14, 0, 4), "head": (-8, 0, -12), "leftArm": (-14, 0, -4)}, 22: {"body": (18, 0, 6), "head": (-4, 0, -18)}, 44: {**STAND, "body": (14, 0, 4), "head": (-8, 0, -12), "leftArm": (-14, 0, -4)}}, loop=True),
    "walk": animation({0: shamble(1), 12: shamble(-1), 24: shamble(1)}, loop=True),
    "slash": HUMANOID["slash"],
    # Encolhe, sacode o chapéu e solta a nuvem do 14 em diante.
    "spores": animation({0: STAND, 9: {"body": (46, 0, 0), "head": (24, 0, 0), "rightArm": (-20, 0, 30), "leftArm": (-20, 0, -30), "root.pos": (0, -2, 0), "rightLeg": (-16, 0, 0), "leftLeg": (16, 0, 0)}, 12: {"head": (30, 0, 14)},
                         14: {"body": (-16, 0, 0), "head": (-20, 0, 0), "rightArm": (-30, 0, 100), "leftArm": (-30, 0, -100), "root.pos": O}, 18: {"head": (-16, 0, 12)}, 22: {"head": (-16, 0, -12)}, 26: {"head": (-16, 0, 12)},
                         30: {"body": (-12, 0, 0), "head": (-16, 0, -12)}, 40: STAND}),
    "death": HUMANOID["death"],
}
WITCH_MOVES = {
    "idle": animation({0: {**STAND, "body": (10, 0, 0), "rightArm": (-60, -10, 0)}, 26: {"body": (13, 0, 0), "head": (-6, 8, 0), "rightArm": (-66, -10, 0), "rightHand": (0, 30, 0)}, 52: {**STAND, "body": (10, 0, 0), "rightArm": (-60, -10, 0)}}, loop=True),
    "walk": HUMANOID["walk"],
    "slash": HUMANOID["slash"],
    # Pega o frasco às costas e arremessa por cima da cabeça.
    "throw": animation({0: STAND, 7: {"rightArm": (-190, 0, 24), "rightFore": (-60, 0, 0), "body": (-14, -24, 0), "head": (0, 18, 0), "leftArm": (-70, 0, -10), "cape": (8, 0, 0)}, 11: {"rightArm": (-196, 0, 20), "body": (-18, -26, 0)},
                        13: {"rightArm": (-70, -14, 0), "rightFore": (-4, 0, 0), "body": (20, 22, 0), "head": (-6, -16, 0), "leftArm": (20, 0, -20)}, 17: {"rightArm": (-50, -20, 0)}, 26: STAND}),  # 13
    "death": HUMANOID["death"],
}
ANIMATIONS = {"deer": DEER_MOVES, "owl": OWL_MOVES, "toad": TOAD_MOVES, "snail": SNAIL_MOVES, "shadow": SHADOW_MOVES, "panther": PANTHER_MOVES, "tree": TREE_MOVES, "fungal": FUNGAL_MOVES, "witch": WITCH_MOVES}
