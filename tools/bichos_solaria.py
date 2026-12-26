"""Modelos e animações dos animais e monstros de Solária, usados por ``gerar_bichos.py``.

Medidas em pixels (16 = 1 bloco), de frente para -z. Os ticks de impacto acompanham ``SolariaAttacks``.
"""
import math

from conteudo import BONE, BY_ID, DARK, GOLD, LEATHER
from gerar_chefes import IVORY, LAVA, Rig, animation
from gerar_mobs import BEAST, CROUCH, HUMANOID, O, STAND, Beast
from modelagem import Material, Model, ramp

EYE = Material("solaria_eye", ramp("#040202", "#0c0806", "#1a120c", "#30241a"), "bone")
AMBER = Material("amber_glow", ramp("#d86a10", "#ffa42c", "#ffd468", "#fff8d0"), "glow", glow=True)
FLAME = Material("mane_flame", ramp("#c42c04", "#f05a0c", "#ff8c1c", "#ffb63c"), "glow", glow=True)
FLAME_TIP = Material("mane_tip", ramp("#f8901c", "#ffbc3c", "#ffe27c", "#fffbe0"), "glow", glow=True)
CAMEL = Material("camel", ramp("#6e4a28", "#93683c", "#b98c56", "#d3ab76", "#ebd0a0"), "cloth")
CAMEL_DARK = Material("camel_dark", ramp("#3e2614", "#583a20", "#785232", "#966c46", "#b48a60"), "cloth")
WICKER = Material("wicker", ramp("#5a3a18", "#80562a", "#a87a40", "#cc9e5c", "#ecc88c"), "leather")
RUG = Material("rug", ramp("#4c0c10", "#741418", "#a02424", "#c43e34", "#e06a54"), "cloth")
CREAM = Material("cream", ramp("#9a8660", "#bea982", "#dccaa4", "#f0e4c6", "#fffaea"), "cloth")
TAN = Material("antelope", ramp("#6e3a16", "#945222", "#bc7034", "#d8924e", "#f0b878"), "cloth")
TAN_DARK = Material("antelope_dark", ramp("#1e100a", "#321c10", "#4a2a1a", "#643c26", "#825438"), "cloth")
HORN = Material("horn", ramp("#120e0c", "#241c18", "#3a302a", "#54483e", "#746656"), "leather")
MEERKAT = Material("meerkat", ramp("#6a543a", "#8c7250", "#b0946c", "#ccb28a", "#e6d2b0"), "cloth")
MEERKAT_DARK = Material("meerkat_dark", ramp("#2a1e16", "#423024", "#5c4634", "#7a6048", "#987c60"), "cloth")
PLUME = Material("plume", ramp("#06060a", "#101018", "#1c1c28", "#2c2c3c", "#444458"), "cloth")
BIB = Material("bib", ramp("#b8860c", "#dcac20", "#f8d040", "#ffe87c", "#fff8c4"), "cloth")
BILL = Material("bill", ramp("#a83404", "#d8580c", "#fa8420", "#ffb040", "#ffd880"), "bone")
SKY = Material("toucan_blue", ramp("#0c4a78", "#1470a8", "#2c9cd4", "#64c4ec", "#b0e8fc"), "bone")
SHELL = Material("scorpion", ramp("#160a0a", "#2a1210", "#441c16", "#64291c", "#8c4028"), "rock")
HYENA = Material("hyena", ramp("#5a4630", "#7c6444", "#a0855c", "#bfa478", "#dcc69c"), "cloth")
HYENA_DARK = Material("hyena_dark", ramp("#16100e", "#281e1a", "#3c2e28", "#54423a", "#705a4e"), "cloth")
LION = Material("fire_lion", ramp("#5c1e0a", "#883210", "#b84e1a", "#dc7630", "#f8a858"), "cloth")
LION_DARK = Material("fire_lion_dark", ramp("#200a08", "#3a140e", "#5a2014", "#7e301c", "#a4482c"), "cloth")
WRAP = Material("wrap", ramp("#6a5a40", "#8e7c5a", "#b4a27a", "#d2c29a", "#eee2c0"), "leather")
WRAP_OLD = Material("wrap_old", ramp("#46382a", "#64523c", "#847052", "#a48e6c", "#c4b08c"), "leather")
WITHERED = Material("withered", ramp("#1e1610", "#32261c", "#483828", "#604c38", "#7c664c"), "bone")
NEMES = Material("nemes", ramp("#0c2a5c", "#14408a", "#2060b8", "#4488dc", "#8cbcf4"), "cloth")
SAND = Material("dune_sand", ramp("#8a6232", "#ae8248", "#cea264", "#e4c084", "#f8e0ac"), "cloth")
SAND_DARK = Material("dune_dark", ramp("#3e200e", "#5c3318", "#804a24", "#a26434", "#c4844c"), "cloth")


# Animais

def pack_camel():
    m = Beast(height=22, length=22, spread=3.6, legs=(-8, 8.4))
    m.bones["head"] = ("body", (0, 27, -11))
    m.bones["jaw"] = ("head", (0, 41, -21))
    m.bones["pack"] = ("body", (0, 32, 1))
    m.on("body", 0, 19, 0, 11, 12, 22, CAMEL).on("body", 0, 18.2, -1, 8, 1.4, 17, CAMEL_DARK).on("body", 0, 20.4, -10.4, 9, 9, 4, CAMEL)
    m.on("body", 0, 30.4, 1, 8, 5, 11, CAMEL).on("body", 0, 34.6, 1, 5.4, 4, 7, CAMEL_DARK).on("body", 0, 38, 1, 3, 1.6, 4, CAMEL_DARK)
    # Pescoço em curva, que desce do peito e sobe até a cabeça.
    m.on("head", 0, 22, -14, 5.6, 7, 7, CAMEL, ("x", 22)).on("head", 0, 25, -17.6, 4.8, 16, 5, CAMEL).on("head", 0, 22.4, -19.6, 3.4, 13, 1.6, CAMEL_DARK)
    m.on("head", 0, 39, -20, 5.6, 5.6, 8, CAMEL).on("head", 0, 39.6, -26, 4.6, 4, 5.4, CAMEL).on("head", 0, 39.8, -28.8, 5, 3, 1, CAMEL_DARK)
    m.on("head", 0, 44, -18.6, 4.6, 1.8, 5.6, CAMEL_DARK).pair("head", 2.8, 42, -21.6, 0.6, 1.5, 1.7, EYE).pair("head", 2.9, 43.4, -21.6, 0.9, 0.6, 2.3, CAMEL_DARK)
    m.pair("head", 1.3, 41.4, -29.2, 0.9, 0.6, 0.5, EYE).pair("head", 3.4, 43.6, -16.8, 1.8, 2.6, 1.2, CAMEL, ("z", 26)).on("jaw", 0, 38, -25, 4, 1.6, 6.6, CAMEL_DARK)
    # Cabresto vermelho com guizos.
    m.on("head", 0, 39.2, -24.4, 5.2, 5, 0.9, RUG).on("head", 0, 38.8, -17, 6, 1, 1, RUG).on("head", 0, 30, -17.6, 5.4, 1.2, 5.6, RUG)
    m.on("head", 0, 28.4, -20.8, 1.6, 1.8, 1, GOLD)
    # Manta com franja, dois cestos cheios e um tapete enrolado atrás da corcova.
    m.on("pack", 0, 21, 1, 11.8, 10.6, 12, RUG).on("pack", 0, 20.2, 1, 12.2, 1.4, 12.4, GOLD).on("pack", 0, 25, 1, 12, 1.4, 12.2, CREAM)
    m.pair("pack", 9.4, 17.4, 1, 6, 10, 10, WICKER).pair("pack", 9.4, 26.8, 1, 6.8, 1.5, 10.8, LEATHER).pair("pack", 9.4, 20.8, 1, 6.5, 1, 10.5, LEATHER)
    m.pair("pack", 6.6, 28.6, -2, 5, 1, 1, LEATHER, ("z", 24)).pair("pack", 6.6, 28.6, 4, 5, 1, 1, LEATHER, ("z", 24))
    m.on("pack", -9.4, 27.8, -1.6, 4, 3, 4, BIB).on("pack", -9, 27.8, 3.2, 4, 2.4, 3.6, RUG).on("pack", 9.6, 27.8, -1.4, 4.4, 2.2, 4.4, CREAM).on("pack", 9, 27.8, 3.2, 3.4, 4, 3.2, NEMES)
    m.on("pack", 0, 31.4, 8.4, 14, 3.6, 3.6, NEMES).pair("pack", 5, 31.2, 8.4, 1, 4, 4, GOLD)
    for name in m.legs:
        back = name == "Back"
        m.leg(name, 0, 11, 0.4 if back else 0, 4.6 if back else 4.2, 11, 6 if back else 5, CAMEL).leg(name, 0, 10, -0.3, 3.6, 2.6, 4, CAMEL_DARK)
        m.leg(name, 0, 1.6, 0, 2.8, 9.4, 3, CAMEL).leg(name, 0, 0, -0.6, 4.2, 2, 5.4, CAMEL_DARK)
    m.on("tail", 0, 18, 11.4, 1.4, 9, 1.4, CAMEL).on("tail", 0, 15.6, 11.4, 2.2, 3.4, 2.2, CAMEL_DARK)
    return m


def antelope():
    m = Beast(height=16, length=15, spread=2.3, legs=(-5.6, 6))
    m.bones["head"] = ("body", (0, 20, -7))
    m.bones["jaw"] = ("head", (0, 27.6, -11))
    m.on("body", 0, 13.6, -4, 6.4, 7.6, 7.4, TAN).on("body", 0, 14.8, 1.4, 5.4, 6, 6, TAN).on("body", 0, 14, 6, 6.2, 7.2, 5.6, TAN)
    m.on("body", 0, 13, -1, 5, 1.6, 14, CREAM).pair("body", 3, 14.8, -0.4, 0.8, 1.8, 13, TAN_DARK).on("body", 0, 14.6, 8.7, 4.4, 5.6, 0.6, CREAM)
    m.on("head", 0, 18, -8.6, 3.6, 10, 4.2, TAN, ("x", 18)).on("head", 0, 18.4, -10.4, 2.4, 7, 0.9, CREAM, ("x", 18))
    m.on("head", 0, 26.6, -11.6, 4, 4.4, 5, TAN).on("head", 0, 26.8, -15.4, 2.8, 2.8, 4, TAN).on("head", 0, 28.2, -17.2, 1.8, 1.4, 0.8, EYE).on("head", 0, 29.4, -15.2, 1.4, 0.7, 3.4, TAN_DARK)
    m.pair("head", 1.55, 27.6, -14.4, 0.6, 1.5, 3.6, CREAM).pair("head", 2, 28.8, -12.8, 0.5, 1.5, 1.6, EYE).on("jaw", 0, 26, -14.6, 2.2, 1, 4.4, CREAM)
    m.pair("head", 3.8, 29.6, -9.8, 4.4, 1.8, 1, TAN, ("z", -26)).pair("head", 3.7, 29.8, -10.4, 3, 1, 0.3, CREAM, ("z", -26))
    # Chifres longos em forma de lira, com anéis.
    m.pair("head", 1.3, 30.4, -10.8, 1.4, 5, 1.5, HORN, ("x", -14)).pair("head", 1.9, 34.8, -9.4, 1.25, 5.4, 1.3, HORN, ("z", 14))
    m.pair("head", 2.7, 39.6, -8.8, 1.1, 5, 1.1, HORN, ("z", 6)).pair("head", 2.6, 44.2, -8.8, 0.8, 4, 0.8, HORN, ("z", -14))
    for name in m.legs:
        back = name == "Back"
        m.leg(name, 0, 8.4, 0.2, 2.6 if back else 2.2, 8.4, 4 if back else 3, TAN).leg(name, 0, 1, 0.3, 1.5, 8, 1.6, TAN).leg(name, 0, 5, 0.1, 1.8, 1.6, 2, TAN_DARK).leg(name, 0, 0, 0, 1.8, 1.4, 2.4, EYE)
    m.on("tail", 0, 17, 9.2, 1.6, 3.4, 1, TAN, ("x", 20)).on("tail", 0, 14, 9.8, 1.8, 3.4, 1, TAN_DARK, ("x", 12))
    return m


def meerkat():
    m = Beast(height=4, length=8, spread=1.4, legs=(-3, 3.4))
    # As patas da frente ficam presas ao corpo, que se ergue inteiro sobre as de trás.
    m.bones.update(body=("root", (0, 4, 3.6)), head=("body", (0, 5.6, -4)), jaw=("head", (0, 5.4, -6)), tail=("body", (0, 4.4, 4)),
                   rightFront=("body", (-1.4, 4, -3)), leftFront=("body", (1.4, 4, -3)))
    m.on("body", 0, 2.6, -0.4, 3.8, 3.8, 9.4, MEERKAT).on("body", 0, 2.3, 2.4, 4.4, 4.2, 4, MEERKAT).on("body", 0, 2.1, -1.4, 2.8, 0.7, 6.6, CREAM)
    for z in (-1.6, 0.4, 2.4, 4):
        m.on("body", 0, 5.9, z, 3.4, 0.8, 0.8, MEERKAT_DARK)
    m.on("head", 0, 4.4, -5.8, 3.8, 3.6, 3.8, MEERKAT).on("head", 0, 4.6, -8.4, 2, 1.8, 2.2, CREAM).on("head", 0, 5.7, -9.4, 1, 0.9, 0.7, EYE)
    m.pair("head", 1.2, 5.5, -7.6, 1.5, 1.5, 0.5, MEERKAT_DARK).pair("head", 1.2, 5.9, -7.8, 0.7, 0.8, 0.4, EYE).pair("head", 1.9, 6, -4.8, 0.9, 1.4, 1.2, MEERKAT_DARK)
    m.on("jaw", 0, 4.1, -7.8, 1.5, 0.6, 2.2, CREAM)
    m.leg("Front", 0.2, 0.4, 0, 1.1, 3.8, 1.2, MEERKAT).leg("Front", 0.2, 0, -0.4, 1.3, 0.8, 1.8, MEERKAT_DARK)
    m.leg("Back", 0.4, 0.4, 0, 1.6, 3.8, 2.4, MEERKAT).leg("Back", 0.4, 0, -1, 1.5, 0.8, 3.4, MEERKAT_DARK)
    m.on("tail", 0, 3.8, 7, 1.2, 1.2, 6.4, MEERKAT).on("tail", 0, 3.9, 11, 1, 1, 2.4, MEERKAT_DARK)
    return m


class Bird(Model):
    """Corpo em pé, com asas que caem ao lado do corpo."""

    bones = {"root": (None, (0, 0, 0)), "body": ("root", (0, 3.4, 0)), "head": ("body", (0, 9, -0.6)), "jaw": ("head", (0, 10, -3)), "tail": ("body", (0, 4, 2)),
             "rightWing": ("body", (-2.6, 9, 0.4)), "leftWing": ("body", (2.6, 9, 0.4)), "rightLeg": ("root", (-1.2, 3.4, 0.4)), "leftLeg": ("root", (1.2, 3.4, 0.4))}

    def on(self, bone, x, y, z, w, h, d, material, rotation=None):
        return self.center(x, y, z, w, h, d, material, rotation, None, bone)

    def sides(self, bones, x, y, z, w, h, d, material, rotation=None):
        for side, bone in zip((-1, 1), bones):
            turned = rotation if rotation is None or side < 0 or rotation[0] == "x" else (rotation[0], -rotation[1])
            self.on(bone, side * x, y, z, w, h, d, material, turned)
        return self


def toucan():
    m = Bird()
    head, wings, legs = ("head", "head"), ("rightWing", "leftWing"), ("rightLeg", "leftLeg")
    m.on("body", 0, 3, 0.4, 4.6, 6.8, 4.8, PLUME).on("body", 0, 2.6, 1.4, 3.6, 2, 3.4, RUG).on("body", 0, 6, -2.1, 3.8, 3.8, 0.8, BIB)
    m.on("head", 0, 9, -0.8, 4.2, 4.2, 4.4, PLUME).on("head", 0, 8.8, -2.9, 3.6, 2.8, 0.6, BIB)
    m.sides(head, 2.05, 10.6, -1.8, 0.5, 1.9, 1.9, SKY).sides(head, 2.25, 11, -1.9, 0.4, 1, 1, EYE)
    # Bico enorme, que desce na ponta.
    m.on("head", 0, 10, -5, 2.2, 2.8, 4.4, BILL).on("head", 0, 10.2, -8, 1.9, 2.4, 2.6, BILL).on("head", 0, 9.3, -9.7, 1.6, 2.8, 1.4, PLUME, ("x", 16)).on("head", 0, 12.4, -5.6, 1, 0.6, 5, BIB)
    m.on("jaw", 0, 9.1, -5.8, 1.6, 1, 6, BILL)
    m.sides(wings, 2.9, 3.6, 0.8, 0.9, 5.8, 5, PLUME).sides(wings, 2.95, 0.6, 1.8, 0.7, 3.6, 3.8, PLUME)
    m.sides(legs, 1.2, 0.4, 0.4, 0.8, 3.2, 0.8, SKY).sides(legs, 1.2, 0, -0.3, 1.6, 0.6, 2.6, SKY)
    m.on("tail", 0, 2, 4.6, 2.8, 0.9, 6, PLUME, ("x", 30)).on("tail", 0, 0.6, 7.6, 2.2, 0.7, 2.4, RUG, ("x", 30))
    return m


# Hostis

class EightLegs(Beast):
    """Aracnídeo de quatro pares de patas, que abrem para os lados."""

    PAIRS = ("Front", "Mid", "Rear", "Back")

    def __init__(self, height, length, spread, legs):
        super().__init__(height, length, spread, ())
        self.legs = dict(zip(self.PAIRS, legs))
        for name, z in self.legs.items():
            for side, x in (("right", -1), ("left", 1)):
                self.bones[side + name] = ("root", (x * spread, height, z))


def ember_scorpion():
    m = EightLegs(height=6, length=14, spread=4, legs=(-5, -2, 1, 4))
    m.bones["head"] = ("body", (0, 6, -7))
    m.bones.update(tail=("body", (0, 6.6, 9)), tail2=("tail", (0, 8, 14)), tail3=("tail2", (0, 16, 16)), sting=("tail3", (0, 21.4, 9.6)))
    for side, x in (("right", -1), ("left", 1)):
        m.bones[side + "Claw"] = ("body", (x * 4, 6, -7))
        m.bones[side + "Pinch"] = (side + "Claw", (x * 7.2, 5.4, -16))
    # Placas largas, com brasa nas juntas.
    m.on("body", 0, 3.6, -3.6, 10, 5, 8, SHELL).on("body", 0, 4.2, 0.8, 8.6, 3.8, 1.6, LAVA).on("body", 0, 3.8, 3, 9, 4.8, 3.6, SHELL)
    m.on("body", 0, 4.4, 5.2, 7, 3.4, 1.4, LAVA).on("body", 0, 4, 7.4, 7.4, 4.2, 3.8, SHELL)
    m.on("body", 0, 8.4, -3.6, 6.4, 0.9, 6, SHELL).pair("body", 1.7, 8.6, -6.2, 1, 1.2, 1, AMBER)
    m.on("head", 0, 4.2, -8.2, 6, 3.4, 2.6, SHELL).pair("head", 2.2, 6.6, -9.5, 1, 1, 0.5, AMBER).pair("head", 0.9, 6.9, -9.6, 0.8, 0.8, 0.5, AMBER)
    m.pair("jaw", 1.2, 3.4, -10.4, 1.4, 1.8, 2.6, DARK)
    # Cauda em arco sobre o corpo, até o ferrão em brasa.
    m.on("tail", 0, 5, 11.6, 5.4, 4, 5, SHELL).on("tail", 0, 5.4, 14.2, 3.6, 3, 1.6, LAVA)
    m.on("tail2", 0, 7, 15.6, 4.6, 5, 4.4, SHELL, ("x", -12)).on("tail2", 0, 11.6, 16.6, 3, 1.4, 3, LAVA).on("tail2", 0, 12.6, 16.4, 4.2, 4.6, 4, SHELL)
    m.on("tail3", 0, 16.6, 15.6, 3, 2, 3, LAVA).on("tail3", 0, 18, 14, 4, 4, 4.6, SHELL, ("x", 24)).on("tail3", 0, 19.8, 10.4, 3.6, 3.6, 4.6, SHELL)
    m.on("sting", 0, 18.8, 6.6, 4.4, 4.4, 4.4, LAVA).on("sting", 0, 18.4, 6.6, 1.4, 5.2, 5, SHELL).on("sting", 0, 15.4, 4.8, 1.5, 4.4, 1.5, DARK, ("x", 24))
    for side, x in (("right", -1), ("left", 1)):
        claw, pinch = side + "Claw", side + "Pinch"
        m.on(claw, x * 5.6, 4.4, -8.6, 3, 2.8, 5.4, SHELL, ("y", x * -26)).on(claw, x * 7.2, 4.6, -11, 2.2, 2.2, 1.6, LAVA)
        m.on(claw, x * 8, 3.4, -14.2, 5.6, 4.6, 5.8, SHELL).on(claw, x * 9.8, 3.8, -18.8, 1.9, 3, 5, DARK, ("y", x * 12)).on(claw, x * 8, 7.6, -14.2, 1.4, 0.9, 4, LAVA)
        m.on(pinch, x * 6.4, 4, -18.6, 1.7, 2.4, 4.8, DARK, ("y", x * -10))
    for name, angle in zip(m.legs, (26, 8, -10, -30)):
        fan = math.tan(math.radians(angle))
        m.leg(name, 2.6, 6.4, -fan * 2.6, 5.4, 1.8, 1.8, SHELL, ("z", -26)).leg(name, 5.2, 7.2, -fan * 5.2, 1.6, 1.6, 1.6, LAVA)
        m.leg(name, 6.6, 3, -fan * 6.6, 1.5, 5.6, 1.5, SHELL, ("z", -26)).leg(name, 8.2, 0, -fan * 8.2, 1, 4, 1, DARK, ("z", -10))
    return m


def hyena():
    m = Beast(height=12, length=14, spread=2.8, legs=(-5, 5.4))
    m.bones["head"] = ("body", (0, 15.4, -7))
    m.bones["jaw"] = ("head", (0, 14.4, -14))
    # Ombros altos e garupa baixa.
    m.on("body", 0, 9, -4.4, 7.6, 9, 7, HYENA).on("body", 0, 8.8, 1, 6.6, 7.4, 6, HYENA, ("x", -8)).on("body", 0, 7.6, 5.6, 6.6, 6.8, 5.4, HYENA, ("x", -10))
    m.on("body", 0, 8.2, -2, 5, 1, 10, CREAM)
    for x, y, z, w in ((3.7, 14, -4, 1.8), (3.75, 11, -5.6, 1.5), (3.75, 11.6, -2.4, 1.3), (3.25, 13, 0.4, 1.6), (3.3, 10, 1.4, 1.4), (3.3, 12, 4.4, 1.7), (3.3, 9.2, 5.8, 1.4)):
        m.pair("body", x, y, z, 0.4, w, w, HYENA_DARK)
    for z, y, tall, bone in ((-10.6, 19.4, 3.4, "head"), (-8.2, 18.4, 3.8, "head"), (-5.8, 17.6, 3.6, "body"), (-3.2, 17.4, 3, "body"), (-0.6, 15.8, 2.6, "body"), (2, 15, 2, "body")):
        m.on(bone, 0, y, z, 1.4, tall, 2.4, HYENA_DARK, ("x", 24))
    m.on("head", 0, 12, -9.4, 5.2, 7.6, 5.6, HYENA, ("x", 16)).on("head", 0, 14.4, -13, 6.6, 5.6, 5, HYENA).on("head", 0, 14.4, -17.4, 4, 3.4, 5, HYENA_DARK).on("head", 0, 17, -19.9, 2, 1.3, 0.6, EYE)
    m.pair("head", 2, 17.4, -15.6, 1.5, 1.2, 0.5, AMBER, ("z", 10)).pair("head", 3, 19.4, -11.8, 3.4, 3.8, 1.1, HYENA_DARK, ("z", 16)).pair("head", 3, 19.8, -12.4, 2, 2.4, 0.3, CREAM, ("z", 16))
    m.on("jaw", 0, 12.8, -16.8, 3.6, 1.7, 5.6, HYENA_DARK)
    for z in (-19.2, -17.8, -16.4):
        m.pair("head", 1.5, 13.7, z, 0.6, 1.1, 0.7, IVORY).pair("jaw", 1.2, 14.2, z + 0.5, 0.6, 1, 0.6, IVORY)
    m.leg("Front", 0.2, 5, 0, 2.8, 8, 3.4, HYENA).leg("Back", 0.2, 5, 0, 2.8, 6, 4, HYENA)
    for name in m.legs:
        m.leg(name, 0.2, 0.6, 0.3, 2, 5, 2.2, HYENA_DARK).leg(name, 0.2, 0, -0.7, 2.7, 1.4, 3.6, HYENA_DARK)
    m.on("tail", 0, 8.4, 8.8, 1.6, 4.4, 1.6, HYENA, ("x", -16)).on("tail", 0, 4.8, 9.6, 2.4, 4.4, 2.4, HYENA_DARK, ("x", -10))
    return m


def fire_lion():
    m = Beast(height=17, length=24, spread=4.4, legs=(-8.4, 9))
    m.bones["head"] = ("body", (0, 23, -12))
    m.bones["jaw"] = ("head", (0, 21, -20))
    m.bones["mane"] = ("head", (0, 24, -13))
    m.bones["tail"] = ("body", (0, 22, 13))
    m.bones["tail2"] = ("tail", (0, 17, 20))
    m.on("body", 0, 13, -7, 12.6, 12.6, 11, LION).on("body", 0, 14.4, 2, 10, 10, 9, LION).on("body", 0, 13.4, 9.4, 11.4, 11.4, 8, LION).on("body", 0, 12.6, 1, 8, 1.6, 20, CREAM)
    # Rachaduras de brasa nos flancos e chamas pela espinha.
    for x, y, z, tall, turn in ((6.4, 16, -9, 6, 24), (6.4, 15.4, -5, 7, -20), (5.1, 17, 1.4, 5, 24), (5.8, 16, 8, 6, -22), (5.8, 17, 11, 5, 20)):
        m.pair("body", x, y, z, 0.4, tall, 1, FLAME, ("x", turn))
    for z, y, tall in ((-3, 25, 5), (0.4, 24, 4.4), (3.6, 24, 4), (6.8, 24.4, 3.6), (10, 24.4, 3)):
        m.on("body", 0, y - 0.6, z, 1.8, tall, 2.6, FLAME, ("x", -26)).on("body", 0, y + tall * 0.6, z + 1.2, 1, tall * 0.6, 1.4, FLAME_TIP, ("x", -26))
    # Cabeça larga.
    m.on("head", 0, 19, -17, 9, 8.6, 7.4, LION).on("head", 0, 19.4, -22.4, 5.6, 4.6, 5, LION).on("head", 0, 19.2, -23.4, 6, 2.4, 3.6, CREAM).on("head", 0, 23, -24.9, 3, 1.6, 0.8, EYE)
    m.on("head", 0, 26.6, -19.4, 7, 1.6, 3, LION_DARK).pair("head", 2.6, 24.4, -20.8, 1.9, 1.3, 0.6, AMBER, ("z", -14)).pair("head", 4.2, 26.8, -17, 2.8, 3, 1.4, LION_DARK, ("z", 14))
    m.on("jaw", 0, 17, -21.6, 5, 2.2, 6, LION_DARK).on("jaw", 0, 14.6, -22.6, 3, 2.8, 2.4, FLAME)
    m.pair("head", 2.2, 17.2, -24, 1.1, 2.6, 1.1, IVORY).pair("jaw", 1.6, 19, -23.8, 0.9, 1.6, 0.9, IVORY)
    # A juba: três coroas de labaredas, da mais escura, atrás, à mais clara, na frente.
    for count, radius, z, wide, tall, material, first in ((12, 8, -11.6, 5, 9.6, LION_DARK, 0), (12, 7.4, -13.6, 4.4, 8.4, FLAME, 15), (10, 6.4, -15.4, 3.2, 5.6, FLAME_TIP, 0)):
        for i in range(count):
            angle = math.radians(first + i * 360 / count)
            long = tall * (1.16 if i % 2 else 0.9)
            reach = radius + long / 2 - 3
            m.on("mane", reach * math.sin(angle), 23 + reach * math.cos(angle) - long / 2, z + (i % 2) * 0.7, wide, long, 2.2, material, ("z", -math.degrees(angle)))
    for name in m.legs:
        back = name == "Back"
        m.leg(name, 0.2, 7, 0, 5 if back else 4.8, 10, 6.6 if back else 5.6, LION).leg(name, 0.2, 1.6, 0.6 if back else 0, 3.8, 6.4, 4, LION).leg(name, 0.2, 0, -1.2, 5, 2.6, 6.4, LION_DARK)
        for x in (-1.6, 0, 1.6):
            m.leg(name, 0.2 + x, 0, -4.7, 0.8, 1, 1.2, AMBER)
    m.on("tail", 0, 16.6, 16.8, 1.7, 1.7, 9.6, LION, ("x", 40)).on("tail2", 0, 14, 22.6, 1.6, 1.6, 6.4, LION, ("x", -10))
    m.on("tail2", 0, 13.4, 26.6, 4, 4, 4.4, FLAME, ("x", 45)).on("tail2", 0, 14.6, 29.4, 2.2, 2.2, 4.4, FLAME_TIP, ("x", 20))
    return m


def mummified_zombie():
    r = Rig(leg=12, torso=12, shoulder=5.8, arm=12, hip=2.2)
    t = r.top
    r.limb(2.2, 5.6, 12, 3.7, WRAP, "Leg")
    r.limb(2.2, 0, 6, 3.4, WRAP_OLD, "Shin")
    r.limb(2.2, 1.8, 3, 3.9, WRAP, "Shin")
    r.on("body", 0, 11.6, 0, 7.6, 12.4, 4.2, WRAP).on("body", 1.6, 13, -2.2, 3, 3.4, 0.5, WITHERED).on("body", 0, 13.4, 0, 8.1, 1.3, 4.7, WRAP_OLD, ("z", 12)).on("body", 0, 16.4, 0, 8.1, 1.3, 4.7, WRAP_OLD, ("z", -14))
    # Colar de ouro em camadas, cinto e faixas soltas.
    r.on("body", 0, 19.4, 0, 10, 3.4, 6, GOLD).on("body", 0, 18, -2.6, 7, 2, 1, NEMES).on("body", 0, 17, -2.8, 4, 1.4, 0.9, GOLD).on("body", 0, 19.6, -3.3, 2, 2, 0.7, AMBER, ("z", 45))
    r.on("body", 0, 11.2, 0, 8.4, 1.6, 4.9, GOLD).on("body", 0, 5.4, -2.6, 2.6, 6.4, 0.5, NEMES).on("body", -2.8, 4, 2.4, 1.7, 8, 0.4, WRAP_OLD, ("z", 8))
    r.on("cape", 1.8, 9, 2.8, 1.8, 13, 0.4, WRAP).on("cape", -1.4, 13, 3, 1.6, 9, 0.4, WRAP_OLD, ("z", -8))
    r.limb(5.8, r.elbow, r.arm_top + 1.6, 3.6, WRAP, "Arm")
    r.limb(5.8, r.hand, r.elbow + 0.4, 3.1, WRAP_OLD, "Fore")
    r.limb(5.8, r.hand + 2.4, r.hand + 3.8, 3.7, WRAP, "Fore")
    r.limb(5.8, r.hand - 1.6, r.hand + 0.4, 3.2, WITHERED, "Hand")
    r.both((-6.6, r.hand - 6.4, -0.3), (-5.2, r.hand + 2, 0.2), WRAP, "Fore", ("z", 6))
    for x in (-6.8, -5.8, -4.8):
        r.both((x - 0.35, r.hand - 2.8, -1.7), (x + 0.35, r.hand - 1.2, -0.9), BONE, "Hand")
    # Cabeça enfaixada, com um olho só aceso, e o pano real listrado.
    r.on("head", 0, t, 0, 7.6, 7.8, 7.6, WRAP).on("head", 0, t + 3, -3.9, 6.4, 1.9, 0.5, WITHERED).on("head", -1.6, t + 3.4, -4.2, 1.6, 1.2, 0.5, AMBER).on("head", 1.6, t + 2.4, -4.1, 3.4, 1.5, 0.6, WRAP_OLD, ("z", 30))
    r.on("head", 0, t + 0.9, -4, 3.6, 0.9, 0.5, WITHERED).on("head", 0, t + 6.4, 0.2, 9.4, 2.6, 8.8, NEMES).on("head", 0, t + 5.6, -0.1, 9.8, 1.2, 9, GOLD).on("head", 0, t + 8.8, 0.6, 6.4, 1.2, 6, NEMES)
    for x, wide, material in ((4.6, 1.6, NEMES), (5.7, 1.2, GOLD), (6.6, 1.2, NEMES)):
        r.pair((-x - wide / 2, t - 3.6 + x * 0.3, -2), (-x + wide / 2, t + 7.4 - (x - 4.6) * 1.4, 2.6), material, "head")
    r.on("head", 0, t - 2, 4.4, 7.4, 8.6, 1.2, NEMES).on("head", 0, t + 6, -5, 1.4, 3.4, 1.2, GOLD).on("head", 0, t + 8.6, -5.4, 1.8, 1.6, 1.4, AMBER)
    return r


def dune_spider():
    m = EightLegs(height=5.4, length=8, spread=3.4, legs=(-4, -1.6, 1, 3.4))
    m.bones["head"] = ("body", (0, 5.6, -4))
    # Tarântula baixa e peluda, da cor da areia.
    m.on("body", 0, 3.4, -0.4, 8.6, 5, 9, SAND).on("body", 0, 8, -0.4, 5.6, 1, 6, SAND_DARK)
    m.on("head", 0, 3.4, -6.4, 7, 5, 4.4, SAND_DARK).pair("head", 1, 6.4, -8.7, 1.3, 1.3, 0.5, AMBER).pair("head", 2.5, 6.8, -8.5, 0.8, 0.8, 0.5, AMBER).pair("head", 0.8, 8, -8, 0.7, 0.7, 0.7, AMBER)
    m.pair("jaw", 1.7, 1.2, -9.2, 2.2, 4, 2.4, SAND_DARK).pair("jaw", 1.7, -0.6, -10, 0.9, 2.4, 0.9, EYE, ("x", -16))
    m.pair("head", 3.6, 2.4, -9.6, 1.4, 1.6, 5, SAND, ("y", -14))
    m.on("tail", 0, 3.4, 9.4, 11.4, 8.4, 10.6, SAND).on("tail", 0, 4.4, 9.4, 12.4, 6, 8, SAND).on("tail", 0, 4.6, 14.8, 7.4, 5.6, 1.4, SAND_DARK)
    for z, wide in ((5.8, 5.4), (8.2, 8), (10.6, 6.4), (13, 3.6)):
        m.on("tail", 0, 11.4, z, wide, 0.9, 1.1, SAND_DARK)
    for i, (x, y, z) in enumerate(((3.6, 11.4, 6.6), (1.6, 11.6, 9.2), (4.4, 11, 11.6), (5.9, 8.6, 9), (2, 11.4, 12.6), (5.8, 8, 12.6))):
        m.pair("tail", x, y, z, 0.6, 2.4, 0.6, CREAM if i % 2 else SAND_DARK, ("x", -30))
    for name, angle in zip(m.legs, (38, 12, -12, -36)):
        # Patas grossas, dobradas acima do corpo, com pontas escuras.
        fan = math.tan(math.radians(angle))
        m.leg(name, 2.4, 6.4, -fan * 2.4, 5.8, 2.8, 2.8, SAND, ("z", -34)).leg(name, 5, 8, -fan * 5, 3, 2.6, 3, SAND_DARK)
        m.leg(name, 6.8, 3.6, -fan * 6.8, 2.5, 6.4, 2.5, SAND, ("z", -26)).leg(name, 8.6, 0, -fan * 8.6, 1.9, 4.4, 1.9, SAND_DARK, ("z", -10))
    return m


CREATURES = {f.__name__: f for f in (pack_camel, antelope, meerkat, toucan, ember_scorpion, hyena, fire_lion, mummified_zombie, dune_spider)}


# Animações

def still(*parts):
    return {part: O for part in ("root", "root.pos", "body", "head", "jaw", "tail", *parts)}


LEGS = ("rightFront", "leftFront", "rightBack", "leftBack")
FOUR = still(*LEGS)


def pace(side):
    """O camelo move as duas patas do mesmo lado juntas, e o corpo todo balança."""
    turn = side * 24
    return {**FOUR, "rightFront": (turn, 0, 0), "rightBack": (turn, 0, 0), "leftFront": (-turn, 0, 0), "leftBack": (-turn, 0, 0), "body": (0, 0, side * 3),
            "head": (side * 4, 0, side * -3), "tail": (0, side * 10, side * 8)}


def gallop(front, back, tilt, up):
    return {"rightFront": (front, 0, 0), "leftFront": (front - 8, 0, 0), "rightBack": (back, 0, 0), "leftBack": (back + 8, 0, 0), "body": (tilt, 0, 0), "root.pos": (0, up, 0)}


CAMEL_MOVES = {
    "idle": animation({0: FOUR, 20: {"jaw": (8, 7, 0), "head": (2, 0, 0)}, 28: {"jaw": (2, -7, 0)}, 36: {"jaw": (8, 7, 0), "tail": (0, 0, 16)}, 44: {"jaw": (2, -7, 0), "head": (-4, 10, 0)},
                       60: {"jaw": O, "tail": (0, 0, -14)}, 80: FOUR}, loop=True),
    "walk": animation({0: pace(1), 7: {"root.pos": (0, 0.7, 0)}, 14: pace(-1), 21: {"root.pos": (0, 0.7, 0)}, 28: pace(1)}, loop=True),
    "run": animation({0: {**FOUR, **gallop(40, -36, 5, 0)}, 4: {"root.pos": (0, 2, 0), "head": (10, 0, 0)}, 8: {**gallop(-40, 34, -5, 0), "head": (-4, 0, 0)}, 16: {**FOUR, **gallop(40, -36, 5, 0)}}, loop=True),
    "death": BEAST["death"],
}

# O antílope corre aos saltos: patas juntas embaixo do corpo e depois todas esticadas no ar.
ANTELOPE_MOVES = {
    "idle": animation({0: FOUR, 16: {"head": (4, 14, 0), "tail": (0, 0, 22)}, 20: {"tail": (0, 0, -22)}, 24: {"tail": O}, 40: {"head": (62, 0, 0), "jaw": O, "body": (4, 0, 0)}, 46: {"head": (58, 6, 0), "jaw": (12, 0, 0)},
                       52: {"head": (62, -4, 0), "jaw": O}, 60: {"head": (56, 0, 0), "body": (4, 0, 0)}, 68: FOUR, 80: FOUR}, loop=True),
    "walk": BEAST["walk"],
    "run": animation({0: {**FOUR, **gallop(34, -34, 10, 0), "head": (-10, 0, 0)}, 3: {"root.pos": (0, 3, 0)}, 6: {**gallop(-74, 70, -10, 7), "head": (12, 0, 0), "tail": (-50, 0, 0)}, 9: {"root.pos": (0, 5, 0)},
                      12: {**FOUR, **gallop(34, -34, 10, 0), "head": (-10, 0, 0)}}, loop=True),
    "death": BEAST["death"],
}

UPRIGHT = {**FOUR, "body": (-78, 0, 0), "head": (72, 0, 0), "tail": (72, 0, 0), "rightFront": (56, 0, 8), "leftFront": (56, 0, -8)}


def scamper(side):
    return {**FOUR, "rightFront": (side * 42, 0, 0), "leftFront": (side * -42, 0, 0), "rightBack": (side * -42, 0, 0), "leftBack": (side * 42, 0, 0), "body": (0, side * 6, 0), "tail": (-24, side * -12, 0)}


MEERKAT_MOVES = {
    # De pé, vigiando para um lado e para o outro.
    "idle": animation({0: UPRIGHT, 14: {"head": (72, 0, 48)}, 30: {"head": (68, 0, 48)}, 36: {"head": (76, 0, -46), "body": (-80, 0, 0)}, 56: {"head": (70, 0, -46)}, 62: UPRIGHT, 80: UPRIGHT}, loop=True),
    "walk": animation({0: scamper(1), 3: {"root.pos": (0, 0.6, 0)}, 6: scamper(-1), 9: {"root.pos": (0, 0.6, 0)}, 12: scamper(1)}, loop=True),
    "death": BEAST["death"],
}

PERCHED = still("rightWing", "leftWing", "rightLeg", "leftLeg")


def wings(angle, forward=0):
    return {"rightWing": (0, forward, angle), "leftWing": (0, -forward, -angle)}


AIRBORNE = {**PERCHED, "root": (52, 0, 0), "root.pos": (0, 2, 0), "head": (-46, 0, 0), "tail": (30, 0, 0), "rightLeg": (40, 0, 0), "leftLeg": (40, 0, 0)}
TOUCAN_MOVES = {
    "idle": animation({0: PERCHED, 12: {"head": (0, 34, 10)}, 24: {"head": (0, 34, 10)}, 28: {"head": (-24, 0, 0), "jaw": (26, 0, 0), "tail": (-14, 0, 0)}, 32: {"jaw": O}, 36: {"jaw": (26, 0, 0)},
                       40: {"jaw": O, "head": O, **wings(0)}, 46: {**wings(22), "tail": O}, 50: wings(0), 70: PERCHED}, loop=True),
    "walk": animation({0: PERCHED, 4: {"root.pos": (0, 2, 0), "root": (10, 0, 0), "rightLeg": (-24, 0, 0), "leftLeg": (-24, 0, 0), **wings(16)}, 8: PERCHED}, loop=True),
    "fly": animation({0: {**AIRBORNE, **wings(118)}, 3: {"root.pos": (0, 2.8, 0), **wings(60)}, 5: wings(34), 7: {"root.pos": (0, 1.6, 0), **wings(70)}, 10: {**AIRBORNE, **wings(118)}}, loop=True),
    "death": animation({0: PERCHED, 12: {"root": (-88, 0, 0), "root.pos": (0, 2.4, 0), **wings(80)}}, hold=True),
}

EIGHT = [side + name for name in EightLegs.PAIRS for side in ("right", "left")]


def scuttle(rest, side, swing):
    pose = dict(rest)
    for i, name in enumerate(EightLegs.PAIRS):
        for x, word in ((-1, "right"), (1, "left")):
            forward = side * x * (1 if i % 2 else -1)
            # A pata que vai para a frente sai do chão.
            pose[word + name] = (0, forward * swing, x * (12 if forward > 0 else 0))
    return pose


def curled(height):
    return {"root": (0, 0, 180), "root.pos": (0, height, 0), **{leg: (0, 0, 46 if leg.startswith("left") else -46) for leg in EIGHT}}


ARMED = still(*EIGHT, "tail2", "tail3", "sting", "rightClaw", "leftClaw", "rightPinch", "leftPinch")


def claws(open_wide, pitch=0, pinch=0):
    return {"rightClaw": (pitch, open_wide, 0), "leftClaw": (pitch, -open_wide, 0), "rightPinch": (0, -pinch, 0), "leftPinch": (0, pinch, 0)}


def tail(first, second, third, sting):
    return {"tail": (first, 0, 0), "tail2": (second, 0, 0), "tail3": (third, 0, 0), "sting": (sting, 0, 0)}


SCORPION_MOVES = {
    "idle": animation({0: ARMED, 14: {**tail(3, 4, 4, 8), "leftPinch": (0, 16, 0)}, 20: {"leftPinch": O}, 30: {**tail(-2, -3, -3, -6), "rightPinch": (0, -16, 0)}, 36: {"rightPinch": O}, 48: ARMED}, loop=True),
    "walk": animation({0: scuttle(ARMED, 1, 18), 5: scuttle({**ARMED, "tail": (0, 6, 0)}, -1, 18), 10: scuttle(ARMED, 1, 18)}, loop=True),
    "pinch": animation({0: ARMED, 6: {**claws(34, -10, 30), "root.pos": (0, 0, 3), **tail(-6, -6, -4, 0)}, 9: {**claws(-22, 0, 30), "root.pos": (0, 0, -5)}, 10: claws(-24, 0, -6), 14: {**claws(-20, 0, -6), "root.pos": (0, 0, -4)},
                        20: ARMED}),  # 9
    "sting": animation({0: ARMED, 8: {**tail(-20, -18, -16, -20), **claws(26, -14, 24), "body": (-6, 0, 0), "root.pos": (0, 0, 3)}, 11: tail(-24, -22, -18, -26),
                        13: {**tail(30, 34, 30, 10), "body": (8, 0, 0), "root.pos": (0, 0, -6)}, 17: {**tail(28, 32, 30, 14), "root.pos": (0, 0, -5)}, 26: ARMED}),  # 13
    "death": animation({0: ARMED, 14: {**curled(10), **tail(20, 40, 40, 20)}}, hold=True),
}


def skulk(side):
    """Passo da hiena: cabeça baixa e garupa que rebola."""
    turn = side * 30
    return {**FOUR, "rightFront": (turn, 0, 0), "leftFront": (-turn, 0, 0), "rightBack": (-turn, 0, 0), "leftBack": (turn, 0, 0), "body": (0, side * -4, side * 3), "head": (22, side * 6, 0), "tail": (0, side * 18, 0)}


HYENA_MOVES = {
    "idle": animation({0: {**FOUR, "head": (14, 0, 0)}, 20: {"head": (18, 14, 0), "jaw": (12, 0, 0), "tail": (0, 14, 0)}, 26: {"jaw": (4, 0, 0)}, 32: {"jaw": (12, 0, 0)}, 44: {"head": (10, -12, 0), "jaw": O, "tail": (0, -14, 0)},
                       60: {**FOUR, "head": (14, 0, 0)}}, loop=True),
    "walk": animation({0: skulk(1), 9: skulk(-1), 18: skulk(1)}, loop=True),
    "run": animation({0: {**FOUR, **gallop(46, -40, 7, 0)}, 4: {"root.pos": (0, 2, 0)}, 7: {**gallop(-50, 44, -7, 0), "head": (10, 0, 0), "jaw": (16, 0, 0)}, 14: {**FOUR, **gallop(46, -40, 7, 0)}}, loop=True),
    # Duas mordidas seguidas, sacudindo a cabeça entre elas.
    "bite": animation({0: FOUR, 5: {"root.pos": (0, -1, 3), "head": (-20, 0, 0), "jaw": (46, 0, 0)}, 8: {"root.pos": (0, 0, -5), "head": (14, 0, 0), "jaw": (-2, 0, 0), "rightFront": (-34, 0, 0), "leftFront": (-34, 0, 0)},
                       10: {"head": (12, 26, 14)}, 12: {"head": (-10, -24, -14), "jaw": (46, 0, 0), "root.pos": (0, 0, -3)}, 15: {"head": (16, 0, 0), "jaw": (-2, 0, 0), "root.pos": (0, 0, -7)}, 18: {"root.pos": (0, 0, -5)}, 24: FOUR}),  # 8 e 15
    "laugh": animation({0: FOUR, 6: {"head": (-46, 0, 0), "jaw": (30, 0, 0), "body": (-6, 0, 0)}, 9: {"head": (-38, 8, 0), "jaw": (8, 0, 0)}, 12: {"head": (-48, -6, 0), "jaw": (36, 0, 0)}, 15: {"head": (-38, 6, 0), "jaw": (8, 0, 0)},
                        18: {"head": (-50, -6, 0), "jaw": (36, 0, 0)}, 21: {"head": (-40, 0, 0), "jaw": (8, 0, 0)}, 28: FOUR}),  # 10
    "death": BEAST["death"],
}

REGAL = {**FOUR, "tail2": O, "mane": O}


def prowl(side):
    turn = side * 26
    return {**REGAL, "rightFront": (turn, 0, 0), "leftFront": (-turn, 0, 0), "rightBack": (-turn, 0, 0), "leftBack": (turn, 0, 0), "body": (0, side * 3, side * 2), "head": (8, side * -4, side * -2),
            "tail": (0, side * 14, 0), "tail2": (0, side * 20, 0), "mane": (0, 0, side * 5)}


LION_MOVES = {
    "idle": animation({0: REGAL, 10: {"mane": (0, 0, 5)}, 20: {"mane": (0, 0, -4), "body": (1, 0, 0), "tail": (0, 18, 0), "tail2": (0, 26, 0)}, 30: {"mane": (0, 0, 5), "head": (4, 8, 0)},
                       40: {"mane": (0, 0, -4), "tail": (0, -18, 0), "tail2": (0, -26, 0)}, 50: {"mane": (0, 0, 4), "head": (2, -6, 0)}, 60: REGAL}, loop=True),
    "walk": animation({0: prowl(1), 7: {"root.pos": (0, 0.6, 0)}, 14: prowl(-1), 21: {"root.pos": (0, 0.6, 0)}, 28: prowl(1)}, loop=True),
    "run": animation({0: {**REGAL, **gallop(48, -44, 7, 0)}, 5: {"root.pos": (0, 3, 0), "mane": (-8, 0, 0)}, 8: {**gallop(-54, 48, -7, 0), "head": (8, 0, 0), "mane": (6, 0, 0)}, 16: {**REGAL, **gallop(48, -44, 7, 0)}}, loop=True),
    "maul": animation({0: REGAL, 6: {"body": (-18, 16, 0), "head": (8, -12, 0), "jaw": (28, 0, 0), "rightFront": (-104, 0, 28), "root.pos": (0, 1, 2)}, 9: {"body": (6, -14, 0), "head": (0, 10, 0), "rightFront": (-40, 0, -30), "root.pos": (0, 0, -4)},
                       13: {"body": (-18, -16, 0), "head": (8, 12, 0), "leftFront": (-104, 0, -28), "rightFront": O, "root.pos": (0, 1, -3)}, 17: {"body": (6, 14, 0), "head": (0, -10, 0), "leftFront": (-40, 0, 30), "root.pos": (0, 0, -8)},
                       20: {"leftFront": (-34, 0, 32)}, 28: REGAL}),  # 9 e 17
    "pounce": animation({0: REGAL, 9: {"root.pos": (0, -4, 4), "body": (12, 0, 0), "head": (-22, 0, 0), "rightBack": (-34, 0, 0), "leftBack": (-34, 0, 0), "rightFront": (24, 0, 0), "leftFront": (24, 0, 0), "mane": (-10, 0, 0)},
                         14: {"root.pos": O, "body": (-20, 0, 0), "head": (0, 0, 0), "jaw": (44, 0, 0), "rightFront": (-76, 0, 12), "leftFront": (-76, 0, -12), "rightBack": (54, 0, 0), "leftBack": (54, 0, 0)},
                         22: {"body": (14, 0, 0), "rightFront": (-26, 0, 0), "leftFront": (-26, 0, 0), "rightBack": O, "leftBack": O}, 32: REGAL}),  # 12
    "roar": animation({0: REGAL, 10: {"head": (26, 0, 0), "body": (6, 0, 0), "root.pos": (0, -2, 3), "mane": (14, 0, 0)}, 15: {"head": (18, 0, 0)}, 18: {"head": (-34, 0, 0), "jaw": (50, 0, 0), "body": (-8, 0, 0), "root.pos": (0, 0, -3), "mane": (-16, 0, 0)},
                       21: {"head": (-30, 6, 0), "mane": (-10, 0, 8)}, 24: {"head": (-34, -6, 0), "mane": (-16, 0, -8)}, 27: {"head": (-30, 6, 0), "mane": (-10, 0, 8)}, 30: {"head": (-28, 0, 0), "jaw": (44, 0, 0)}, 40: REGAL}),  # 18
    "death": BEAST["death"],
}

# Braços estendidos e uma perna que arrasta.
REACHING = {**STAND, "rightArm": (-78, -6, 0), "leftArm": (-66, 8, 0), "rightFore": (-10, 0, 0), "leftFore": (-14, 0, 0), "head": (4, 0, 8)}


def drag(side):
    return {**REACHING, "rightLeg": (side * 28, 0, 0), "leftLeg": (side * -12, 0, -6), "rightShin": (14, 0, 0), "leftShin": (4, 0, 0), "body": (8, side * 5, side * 5), "head": (0, 0, side * -9 + 6),
            "rightArm": (-78 + side * 6, -6, 0), "leftArm": (-66 - side * 6, 8, 0), "cape": (10 + side * 6, 0, 0)}


MUMMY_MOVES = {
    "idle": animation({0: REACHING, 24: {"body": (4, 0, 3), "head": (10, 8, -6), "rightArm": (-70, -6, 0), "leftArm": (-58, 8, 0), "cape": (6, 0, 0)}, 50: REACHING}, loop=True),
    "walk": animation({0: drag(1), 8: {"root.pos": (0, 0.8, 0)}, 14: drag(-1), 28: drag(1)}, loop=True),
    "claw": animation({0: REACHING, 7: {"rightArm": (-150, 10, 0), "leftArm": (-146, -10, 0), "body": (-14, 0, 0), "head": (-10, 0, 0)}, 10: {"rightArm": (-44, -16, 0), "leftArm": (-40, 16, 0), "body": (22, 0, 0), "head": (-8, 0, 0)},
                       14: {"rightArm": (-38, -18, 0), "leftArm": (-34, 18, 0), "body": (22, 0, 0)}, 22: REACHING}),  # 10
    # Avança e agarra com os dois braços, sugando.
    "drain": animation({0: REACHING, 9: {"rightArm": (-84, 44, 0), "leftArm": (-80, -44, 0), "body": (-8, 0, 0), "root.pos": (0, 0, 2)}, 12: {"rightArm": (-88, -30, 0), "leftArm": (-84, 30, 0), "body": (16, 0, 0), "head": (-16, 0, 0), "root.pos": (0, -1, -6)},
                        17: {"head": (6, 0, 14)}, 22: {"head": (-14, 0, -8), "rightArm": (-86, -32, 0), "leftArm": (-82, 32, 0), "body": (14, 0, 0), "root.pos": (0, -1, -5)}, 32: REACHING}),  # 12
    "death": HUMANOID["death"],
}

LOW = still(*EIGHT)


def raised(angle):
    return {"rightFront": (0, 0, -angle), "leftFront": (0, 0, angle)}


BURIED = {**LOW, "root.pos": (0, -8.6, 0), "tail": (6, 0, 0), **{leg: (0, 0, 24 if leg.startswith("left") else -24) for leg in EIGHT}}
DUNE_MOVES = {
    "idle": animation({0: LOW, 20: {"root.pos": (0, -0.8, 0), "tail": (6, 0, 0), "jaw": (14, 0, 0)}, 30: {"rightFront": (0, 10, -16)}, 36: {"rightFront": O}, 50: LOW}, loop=True),
    "buried": animation({0: BURIED, 30: {"root.pos": (0, -8, 0), "tail": (3, 0, 0)}, 60: BURIED}, loop=True),
    "walk": animation({0: scuttle(LOW, 1, 22), 4: scuttle(LOW, -1, 22), 8: scuttle(LOW, 1, 22)}, loop=True),
    "bite": animation({0: LOW, 5: {"root.pos": (0, 1, 3), "body": (-22, 0, 0), "jaw": (-36, 0, 0), **raised(60)}, 8: {"root.pos": (0, 0, -5), "body": (12, 0, 0), "jaw": (22, 0, 0), **raised(-6)}, 11: {"root.pos": (0, 0, -4)}, 16: LOW}),  # 8
    # Vira de lado o abdome e chuta areia com as patas de trás.
    "kick": animation({0: LOW, 6: {"body": (14, 0, 0), "tail": (-20, 0, 0), "rightFront": (0, 34, 0), "leftFront": (0, -34, 0), "root.pos": (0, 0, 3)}, 9: {"rightFront": (0, -34, -22), "leftFront": (0, 34, 22), "body": (-10, 0, 0), "root.pos": (0, 0, -2)},
                       12: {"rightFront": (0, 34, 0), "leftFront": (0, -34, 0)}, 14: {"rightFront": (0, -30, -20), "leftFront": (0, 30, 20)}, 22: LOW}),  # 9
    "ambush": animation({0: LOW, 4: {"root.pos": (0, 1, 0), **raised(20)}, 12: BURIED, 18: {**BURIED, "root.pos": (0, -9.4, 0)}, 22: {**LOW, "root.pos": (0, 1, 0), "body": (-22, 0, 0), "jaw": (-36, 0, 0), **raised(56)},
                         30: {"body": (12, 0, 0), **raised(10)}, 38: LOW}),  # 20
    "death": animation({0: LOW, 14: curled(9)}, hold=True),
}

ANIMATIONS = {"camel": CAMEL_MOVES, "antelope": ANTELOPE_MOVES, "meerkat": MEERKAT_MOVES, "toucan": TOUCAN_MOVES, "scorpion": SCORPION_MOVES, "hyena": HYENA_MOVES,
              "lion": LION_MOVES, "mummy": MUMMY_MOVES, "dune_spider": DUNE_MOVES}
