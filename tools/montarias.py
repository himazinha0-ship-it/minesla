#!/usr/bin/env python3
"""Gera as montarias dos reinos: modelos, animações, ovos, comidas e textos.

Uso: python3 tools/montarias.py. Rode depois de ``utilidades.py`` e ``mochilas.py``, porque ``gerar_dados.py`` recria os textos. Medidas em pixels (16 = 1 bloco),
de frente para -z. O topo das costas precisa bater com ``MountKind.seat``. Os ossos ``form2`` e ``form3`` (e os da cabeça) só aparecem nas formas
2 e 3; ``saddle``, só em quem já foi domado. O tick de impacto do golpe (``attack``) é ``MountKind.impact``.
"""
import json
from pathlib import Path

from conteudo import BONE, DARK, LEATHER
from gerar_bichos import ANTLER, HARE, ICE_GLOW, PUPIL, WILD_BEAST, WOLF, WOLF_DARK
from gerar_chefes import IVORY, animation
from gerar_mobs import CROUCH, O, Beast
from modelagem import ASSETS, Material, Model, ramp, save_json

DATA = ASSETS.parent.parent / "data/minesla"

ICE_PLATE = Material("mount_ice", ramp("#2a6ea8", "#4c9cd4", "#86cdf2", "#c0ecff", "#ffffff"), "crystal")
SNOW = Material("snow_fur", ramp("#8ea6bc", "#b2c8da", "#d4e4f0", "#ecf6fc", "#ffffff"), "cloth")
SILVER = Material("mount_silver", ramp("#3a4250", "#66707e", "#98a2b0", "#ccd4de", "#ffffff"))
GOLD = Material("mount_gold", ramp("#6a420c", "#a4701a", "#dca638", "#f8d674", "#fff6c8"))
BLUE = Material("mount_blue", ramp("#0e2448", "#1a3a6c", "#285494", "#4478bc", "#74a4dc"), "cloth")
TEAL = Material("mount_teal", ramp("#0a2a30", "#134048", "#1f5e66", "#348088", "#5cacb0"), "cloth")
RED = Material("mount_red", ramp("#3c0c10", "#641418", "#902024", "#b83c38", "#dc6c5c"), "cloth")
PURPLE = Material("mount_purple", ramp("#1e0e34", "#341a56", "#4e2a7c", "#7046a4", "#9a72cc"), "cloth")
BLACK = Material("mount_black", ramp("#0e0c10", "#1c181e", "#2c262e", "#423a42", "#5e545c"), "cloth")
FEATHER = Material("griffin_feather", ramp("#3a3e54", "#5c6482", "#8892b0", "#bcc6dc", "#f2f6ff"), "cloth")
FEATHER_DARK = Material("griffin_dark", ramp("#121828", "#1e2840", "#2e3c5c", "#44587e", "#6480a8"), "cloth")
FUR = Material("griffin_fur", ramp("#4a3620", "#6e5232", "#987448", "#be9a66", "#e0c290"), "cloth")
BEAK = Material("griffin_beak", ramp("#8a5a10", "#b88420", "#e4b440", "#fad87c", "#fff4c4"), "bone")
SPARK = Material("griffin_spark", ramp("#e8b010", "#ffdc3c", "#fff490", "#ffffff"), "glow", glow=True)
SCALE = Material("raptor_scale", ramp("#6a3e18", "#94602a", "#c08a44", "#dcb06a", "#f6d89c"), "rock")
SCALE_DARK = Material("raptor_dark", ramp("#34160e", "#54281a", "#7a3e26", "#9e5a38", "#c08058"), "rock")
PLUME = Material("raptor_plume", ramp("#5a1010", "#8c1c14", "#c83c1c", "#f0702c", "#ffb05c"), "cloth")
SUN = Material("sun_glow", ramp("#e87010", "#ffa62c", "#ffdc74", "#fffbe0"), "glow", glow=True)
STAG = Material("stag_coat", ramp("#2c2044", "#423260", "#5e4a82", "#8068a6", "#aa92cc"), "cloth")
STAG_LIGHT = Material("stag_light", ramp("#8a7aa8", "#aa9cc4", "#ccc0e0", "#e6def4", "#ffffff"), "cloth")
MOON = Material("moon_glow", ramp("#8a5cf0", "#b890ff", "#dcc8ff", "#ffffff"), "glow", glow=True)
MAGMA = Material("magma_hide", ramp("#120c0e", "#221618", "#342224", "#4c3232", "#6a4844"), "rock", veins="#ff7a1c")
MAGMA_BELLY = Material("magma_belly", ramp("#7a2408", "#b43e0c", "#ec6a18", "#ffa03c", "#ffd078"), "rock")
EMBER = Material("ember_glow", ramp("#e8420c", "#ff7c1c", "#ffc04c", "#fff2b0"), "glow", glow=True)
RAY = Material("ray_skin", ramp("#0c0e2a", "#161a44", "#242c68", "#38448e", "#5868b8"), "cloth")
RAY_BELLY = Material("ray_belly", ramp("#6c5c98", "#9082bc", "#b6a8dc", "#d8cef2", "#f6f0ff"), "cloth")
STAR = Material("star_glow", ramp("#c078f0", "#e0b0ff", "#fbe6ff", "#ffffff"), "glow", glow=True)


def extras(m, back, neck):
    """Os ossos que aparecem conforme a forma e o dono."""
    for name in ("saddle", "form2", "form3"):
        m.bones[name] = ("body", back)
    for name in ("form2Head", "form3Head"):
        m.bones[name] = ("head", neck)


def saddle(m, y, z, wide, cloth, metal, drop=7):
    """Sela com manta, assento, cilha e estribos. ``y`` é o topo das costas."""
    m.on("saddle", 0, y - 0.4, z, wide + 0.8, 0.9, 11, cloth).pair("saddle", wide / 2 + 0.3, y - drop, z, 0.7, drop + 0.4, 10, cloth)
    m.pair("saddle", wide / 2 + 0.5, y - drop - 0.2, z, 0.6, 0.9, 10.4, metal)
    m.on("saddle", 0, y + 0.3, z, wide - 2, 1.2, 8, LEATHER).on("saddle", 0, y + 1, z - 3.8, 4, 2, 1.4, LEATHER).on("saddle", 0, y + 1, z + 3.8, wide - 3, 1.8, 1.4, LEATHER)
    m.pair("saddle", wide / 2 + 0.9, y - drop - 2, z, 0.6, drop + 1, 1, LEATHER).pair("saddle", wide / 2 + 1.1, y - drop - 3, z, 1, 1.4, 2.6, metal)


def snow_wolf():
    m = Beast(height=14, length=20, spread=3.6, legs=(-7, 8))
    m.bones["head"] = ("body", (0, 18, -11))
    m.bones["jaw"] = ("head", (0, 17.6, -16))
    m.bones["tail"] = ("body", (0, 20, 12))
    extras(m, (0, 18, 0), (0, 20, -14))
    m.on("body", 0, 12, -5.4, 10.6, 11, 11, SNOW).on("body", 0, 13, 3, 8.6, 9.4, 9, SNOW).on("body", 0, 12.4, 9, 9.4, 10, 7, SNOW)
    m.on("body", 0, 11, -5.4, 8, 1.4, 9, HARE).on("body", 0, 21.6, 3, 6, 1.2, 17, WOLF)
    # Juba em camadas, mais escura perto da cabeça.
    m.on("body", 0, 11, -10.6, 12, 13, 3.4, WOLF).on("body", 0, 9.6, -12.4, 7, 9, 2, SNOW).pair("body", 5.4, 12.6, -8, 2.4, 9, 6, WOLF, ("y", 16)).on("body", 0, 22.4, -9.4, 8, 2.6, 5, WOLF_DARK, ("x", -12))
    m.on("head", 0, 16.4, -15.4, 9, 8.4, 7.6, SNOW).on("head", 0, 17, -21, 5, 4.4, 6, SNOW).on("head", 0, 21, -20.4, 3, 1, 6, WOLF).on("head", 0, 20, -24.2, 2.4, 1.8, 0.9, DARK)
    m.pair("head", 5, 15.6, -13.6, 2, 7, 4.4, WOLF, ("y", 18)).pair("head", 2.6, 21.2, -19.3, 1.9, 1.2, 0.5, ICE_GLOW).pair("head", 2.8, 22.4, -19.2, 2.6, 0.8, 0.6, WOLF_DARK, ("z", 12))
    m.pair("head", 3.2, 24.2, -13.4, 3, 5, 1.8, WOLF, ("z", 10)).pair("head", 3.2, 24.6, -14.2, 1.6, 3.4, 0.5, WOLF_DARK, ("z", 10))
    m.on("jaw", 0, 15.8, -20.4, 4.2, 1.6, 6, SNOW).pair("head", 1.9, 15.9, -23.4, 0.7, 1.7, 0.7, IVORY).pair("jaw", 1.4, 17.2, -22.8, 0.6, 1.2, 0.6, IVORY)
    for name in m.legs:
        back = name == "Back"
        m.leg(name, 0, 7, 0.6 if back else 0, 4.6, 9, 6.4 if back else 5, SNOW).leg(name, 0, 1.4, 1 if back else 0, 3, 7, 3.4, WOLF).leg(name, 0, 0, -0.5, 4, 2, 5.4, SNOW)
        for x in (-1.2, 0, 1.2):
            m.leg(name, x, 0, -3.5, 0.7, 0.9, 1, DARK)
    m.on("tail", 0, 15.6, 15, 4, 4.6, 7, SNOW, ("x", 24)).on("tail", 0, 13, 20, 5, 5, 7, WOLF, ("x", 14)).on("tail", 0, 12.8, 24.4, 3.4, 3.6, 4, SNOW, ("x", 6))
    saddle(m, 22.6, 2.6, 9.4, BLUE, SILVER)
    # Forma 2: placas de gelo nos ombros e na testa. Forma 3: crista e coroa de cristal aceso.
    m.pair("form2", 6.4, 17, -6.6, 1.4, 6, 7, ICE_PLATE, ("z", 12)).pair("form2", 7.2, 20.6, -6.6, 1.2, 4.4, 4, ICE_PLATE, ("z", 26)).pair("form2", 5.2, 16, 9, 1.2, 5, 6, ICE_PLATE, ("z", 10))
    m.on("form2Head", 0, 24, -18, 4.4, 1.6, 4, ICE_PLATE, ("x", 14)).on("form2Head", 0, 24.6, -16, 1.6, 4, 1.6, ICE_PLATE, ("x", -20))
    for z, tall in ((-9.4, 8), (-6.4, 7), (-3.6, 5)):
        m.on("form3", 0, 24, z, 1.6, tall, 2, ICE_GLOW, ("x", -24)).pair("form3", 2.4, 23, z, 1.4, tall - 2, 1.6, ICE_PLATE, ("z", 20))
    m.pair("form3", 7.6, 20, -5, 1.4, 8, 1.6, ICE_GLOW, ("z", 40)).pair("form3", 4.6, 21, 10, 1.2, 5, 1.4, ICE_GLOW, ("z", 30))
    m.pair("form3Head", 1.8, 25, -17, 1.1, 5.4, 1.1, ICE_GLOW, ("z", 14)).pair("form3Head", 3.8, 24.6, -16, 1, 4, 1, ICE_GLOW, ("z", 34))
    return m


def storm_griffin():
    m = Beast(height=15, length=20, spread=3.6, legs=(-7, 8))
    m.bones["head"] = ("body", (0, 21, -9))
    m.bones["jaw"] = ("head", (0, 26.6, -16))
    m.bones["tail"] = ("body", (0, 21, 12))
    extras(m, (0, 20, 0), (0, 27, -13))
    for side, x in (("right", -1), ("left", 1)):
        m.bones[side + "Wing"] = ("body", (x * 5, 22, -5))
        m.bones[side + "Tip"] = (side + "Wing", (x * 18, 22, -5))
    m.on("body", 0, 13, -5, 10.4, 11, 10, FEATHER).on("body", 0, 14, 3, 8.6, 9, 8, FUR).on("body", 0, 13.4, 9, 9.6, 9.6, 7, FUR).on("body", 0, 11.4, -8, 7.4, 8, 5, FEATHER, ("x", 16))
    m.on("head", 0, 19, -11, 7, 8, 6.4, FEATHER, ("x", 20)).on("head", 0, 17.4, -13.4, 5, 6, 3, FEATHER, ("x", 14)).on("head", 0, 25, -14, 7, 6.6, 7.4, FEATHER).on("head", 0, 31, -13, 5, 1.4, 6, FEATHER_DARK)
    m.on("head", 0, 26.8, -19, 3.4, 3.4, 4, BEAK).on("head", 0, 25.2, -21.4, 2.2, 4, 1.8, BEAK, ("x", 14)).on("jaw", 0, 25.4, -18.6, 2.8, 1.2, 3.6, BEAK)
    m.pair("head", 3.55, 28.2, -15.6, 0.5, 1.7, 1.7, SPARK).pair("head", 3.7, 29.8, -15.4, 0.7, 0.9, 4, FEATHER_DARK, ("x", 14)).pair("head", 2.6, 31, -10.4, 1.6, 5.4, 2.6, FEATHER_DARK, ("x", -34))
    # Asas dobráveis: braço com três fileiras de penas, cada vez mais escuras.
    for side, x in (("right", -1), ("left", 1)):
        w, t = side + "Wing", side + "Tip"
        m.on(w, x * 11.4, 21.4, -6.6, 13.6, 2.4, 3, FEATHER).on(w, x * 11.4, 21.6, -2, 13, 1.2, 7, FEATHER).on(w, x * 11.4, 21.4, 4, 12.6, 0.8, 7, FEATHER_DARK)
        m.on(t, x * 24, 21.6, -6.4, 12.6, 1.8, 2.6, FEATHER).on(t, x * 24.6, 21.7, -2.4, 13, 0.9, 6.4, FEATHER)
        for i in range(4):
            m.on(t, x * (20.4 + i * 3.5), 21.5, 3.4 - i * 0.9, 3, 0.7, 8 - i * 0.8, FEATHER_DARK, ("y", x * i * -5))
        m.on("form2", x * 6.2, 15.4, -5.6, 1.2, 6.4, 6, SILVER, ("z", x * -10)).on("form2", x * 7, 20, -5.6, 1, 2, 6.4, GOLD, ("z", x * -24))
    for name in ("Front",):
        m.leg(name, 0, 8, 0, 4.4, 8.4, 5, FEATHER).leg(name, 0, 2, 0, 2, 6.6, 2, BEAK).leg(name, 0, 0, -1.4, 3.8, 1.8, 4, BEAK).leg(name, -1.4, 0, -4, 0.9, 1, 1.6, DARK).leg(name, 0, 0, -4.2, 0.9, 1, 1.8, DARK).leg(name, 1.4, 0, -4, 0.9, 1, 1.6, DARK)
    m.leg("Back", 0, 8, 0.6, 4.8, 8.4, 6.6, FUR).leg("Back", 0, 1.6, 1.2, 3, 7.4, 3.4, FUR).leg("Back", 0, 0, 0, 4, 2, 5.4, FUR)
    m.on("tail", 0, 17.6, 15.4, 1.8, 2, 8, FUR, ("x", 24)).on("tail", 0, 14.6, 21.6, 1.6, 1.8, 6, FUR, ("x", 8)).on("tail", 0, 13.4, 25.6, 5, 3.4, 5, FEATHER_DARK)
    saddle(m, 23.2, 3.4, 9, TEAL, GOLD)
    m.on("form2Head", 0, 30, -17, 5, 2, 3, SILVER, ("x", 12)).pair("form2Head", 3.9, 26, -13, 0.8, 4.6, 5, SILVER)
    m.pair("form3", 6.6, 17, -3, 0.7, 1.2, 9, SPARK, ("x", -18)).pair("form3", 5.2, 18.6, 9, 0.7, 1.2, 7, SPARK, ("x", 18)).pair("form3", 6.2, 21, -9, 1.2, 6, 1.4, SPARK, ("z", 40))
    m.on("form3Head", 0, 32, -14, 1.4, 6, 2, SPARK, ("x", -26)).pair("form3Head", 1.9, 31.6, -13, 1.2, 5, 1.8, SPARK, ("x", -36)).pair("form3Head", 3.4, 31, -11.6, 1, 4, 1.4, SPARK, ("x", -46))
    return m


class Biped(Model):
    """Corpo na horizontal sobre duas pernas, com o rabo de contrapeso."""

    bones = None

    def __init__(self):
        super().__init__()
        self.bones = {"root": (None, (0, 0, 0)), "body": ("root", (0, 18, 2)), "head": ("body", (0, 24, -8)), "jaw": ("head", (0, 30.4, -14)), "tail": ("body", (0, 21, 9)),
                      "tail2": ("tail", (0, 21, 21))}
        for side, x in (("right", -1), ("left", 1)):
            self.bones[side + "Leg"] = ("root", (x * 4.6, 18, 3))
            self.bones[side + "Shin"] = (side + "Leg", (x * 5, 10, 0.4))
            self.bones[side + "Arm"] = ("body", (x * 4.6, 18, -7))

    on = Beast.on
    pair = Beast.pair

    def both(self, part, x, y, z, w, h, d, material, rotation=None):
        for side, word in ((-1, "right"), (1, "left")):
            turned = rotation if rotation is None or side < 0 or rotation[0] == "x" else (rotation[0], -rotation[1])
            self.on(word + part, side * x, y, z, w, h, d, material, turned)
        return self


def dune_raptor():
    m = Biped()
    extras(m, (0, 22, 0), (0, 32, -12))
    m.on("body", 0, 15.6, -3.6, 9.4, 9.8, 10, SCALE).on("body", 0, 16, 5, 9, 9, 9, SCALE).on("body", 0, 14.8, -1, 7, 1.4, 14, BONE).on("body", 0, 24.6, 1, 4, 1.2, 15, SCALE_DARK)
    m.on("head", 0, 20, -9, 6, 8, 6, SCALE, ("x", 26)).on("head", 0, 26, -11, 5, 6, 5.4, SCALE, ("x", 14)).on("head", 0, 30, -13.4, 6, 5.4, 7, SCALE).on("head", 0, 30.4, -19.6, 4.6, 3.8, 6.4, SCALE).on("head", 0, 33.8, -18, 3, 1, 8, SCALE_DARK)
    m.pair("head", 3.05, 32.6, -14.4, 0.5, 1.6, 1.7, SUN).pair("head", 3, 34.4, -14.4, 1, 1, 3.6, SCALE_DARK).pair("head", 1.6, 33.2, -22.7, 0.7, 0.6, 0.4, DARK)
    m.on("jaw", 0, 28.8, -18.4, 4, 1.6, 8.6, SCALE_DARK)
    for z in (-21.8, -20, -18.2):
        m.pair("head", 1.9, 29.6, z, 0.6, 1.1, 0.7, IVORY).pair("jaw", 1.6, 30.2, z + 0.8, 0.6, 1, 0.7, IVORY)
    # Penacho e penas dos braços.
    for y, z, long, a in ((34.8, -10.6, 7, 34), (32.4, -8.4, 7, 24), (29, -7, 6, 16)):
        m.on("head", 0, y, z, 1.8, 1.4, long, PLUME, ("x", a)).pair("head", 1.2, y - 0.8, z + 0.6, 0.9, 1, long - 1.4, PLUME, ("x", a - 8))
    m.both("Arm", 5.4, 14, -7.6, 2, 5.4, 2.4, SCALE).both("Arm", 5.6, 12.8, -10, 1.7, 1.8, 5, SCALE).both("Arm", 6.6, 13, -7, 0.7, 4, 6, PLUME, ("x", -24))
    m.both("Arm", 5, 11.8, -12.8, 0.7, 1.8, 0.8, DARK).both("Arm", 6.2, 11.8, -12.8, 0.7, 1.8, 0.8, DARK)
    m.both("Leg", 5, 9.4, 2.4, 5, 10.6, 7.4, SCALE, ("x", 10)).both("Shin", 5, 3, 3, 3, 8.4, 3.4, SCALE, ("x", -16)).both("Shin", 5, 1, 1.6, 2.4, 4, 2.6, SCALE_DARK, ("x", 10))
    m.both("Shin", 5, 0, -0.6, 4.4, 1.8, 5.4, SCALE_DARK).both("Shin", 3.7, 0, -4, 1.1, 1.1, 2, DARK).both("Shin", 6.2, 0, -4, 1.1, 1.1, 2, DARK).both("Shin", 3.4, 1.2, -2.4, 0.9, 3, 1.2, IVORY, ("x", 26))
    m.on("tail", 0, 17.6, 13, 6, 6, 9, SCALE).on("tail", 0, 18.6, 19, 4.4, 4.4, 6, SCALE).on("tail", 0, 23.2, 14, 2, 1, 12, SCALE_DARK)
    m.on("tail2", 0, 19.4, 25, 3, 3, 9, SCALE).on("tail2", 0, 20, 31, 1.8, 1.8, 7, SCALE_DARK).pair("tail2", 1.8, 20.4, 32, 3, 0.7, 7, PLUME, ("y", 22)).on("tail2", 0, 20.6, 35, 1.6, 0.8, 7, PLUME)
    saddle(m, 25, 2, 9.2, RED, GOLD, 6)
    m.pair("form2", 5.2, 18, -5.6, 1.2, 6, 5, GOLD, ("z", 8)).pair("form2", 5, 18, 7.6, 1, 5, 5, GOLD).on("form2", 0, 14.4, -7.8, 6, 6, 1.6, GOLD, ("x", 20))
    m.on("form2Head", 0, 34.4, -16.6, 4, 1.4, 5, GOLD).pair("form2Head", 3.4, 30.4, -11.4, 0.9, 4, 4, GOLD)
    m.on("form3Head", 0, 34, -10.4, 5, 5, 0.8, SUN).pair("form3Head", 3.6, 33.6, -10.4, 1.2, 5, 0.8, SUN, ("z", 40)).on("form3Head", 0, 38.4, -10.4, 1.4, 4, 0.8, SUN).pair("form3Head", 2, 38, -10.4, 1, 3.4, 0.8, SUN, ("z", 18))
    for z in (-7.6, 10, 12.6):
        m.on("form3", 0, 25.4, z, 1.4, 4 if z < 0 else 3, 1.8, SUN, ("x", -26))
    m.pair("form3", 4.9, 20, 11, 0.5, 1.4, 6, SUN).pair("form3", 5.95, 20.4, -5.6, 0.5, 2, 2, SUN)
    return m


def moon_stag():
    m = Beast(height=19, length=20, spread=3.2, legs=(-7, 8))
    m.bones["head"] = ("body", (0, 25, -9))
    m.bones["jaw"] = ("head", (0, 34, -16))
    m.bones["tail"] = ("body", (0, 26, 11))
    extras(m, (0, 24, 0), (0, 38, -14))
    m.on("body", 0, 17, -5.4, 9.6, 10.4, 10, STAG).on("body", 0, 18, 3, 8.4, 9, 8, STAG).on("body", 0, 17.4, 8.6, 9, 9.8, 7, STAG).on("body", 0, 16.4, 0, 6.6, 1.4, 16, STAG_LIGHT)
    for x, y, z in ((4.4, 24, -2), (4.4, 22, 2), (4.65, 24.4, 8), (4.65, 21.4, 10), (4.95, 25, -7)):
        m.pair("body", x, y, z, 0.4, 1.2, 1.2, MOON)
    m.on("head", 0, 22, -10.6, 5.6, 9, 6, STAG, ("x", 28)).on("head", 0, 28, -13, 4.6, 7, 5, STAG, ("x", 14)).on("head", 0, 21, -12.4, 5, 7, 3, STAG_LIGHT, ("x", 20))
    m.on("head", 0, 33.4, -15.6, 5.4, 5.4, 6.4, STAG).on("head", 0, 33.4, -20.6, 3.6, 3.8, 5, STAG).on("head", 0, 35.4, -23, 2.2, 1.4, 0.7, DARK).on("jaw", 0, 32.6, -20, 3, 1.2, 5, STAG_LIGHT)
    m.pair("head", 2.75, 35.8, -17, 0.5, 1.6, 1.6, MOON).pair("head", 4.4, 36.6, -13.6, 4, 2, 1.2, STAG, ("z", 22)).on("head", 0, 37.4, -18, 1.4, 0.7, 1.4, MOON)
    # Galhada alta e aberta.
    m.pair("head", 2.4, 38.4, -14, 1.5, 6, 1.5, ANTLER, ("z", 22)).pair("head", 5.6, 42.6, -13, 1.4, 8, 1.4, ANTLER, ("z", 34)).pair("head", 8.8, 48, -12, 1.2, 7, 1.2, ANTLER, ("z", 8))
    m.pair("head", 3.6, 42, -16, 1.1, 1.2, 5, ANTLER, ("x", 24)).pair("head", 7.2, 46, -15, 1, 5, 1, ANTLER, ("x", 26)).pair("head", 10.6, 47.6, -11.4, 1, 5, 1, ANTLER, ("z", 48))
    for name in m.legs:
        back = name == "Back"
        m.leg(name, 0, 11, 0.4 if back else 0, 4, 9.4, 5.6 if back else 4.4, STAG).leg(name, 0, 1.8, 0.8 if back else 0, 2.2, 10, 2.4, STAG).leg(name, 0, 1.8, 0.8 if back else 0, 2.5, 3.4, 2.7, STAG_LIGHT).leg(name, 0, 0, 0.4 if back else -0.2, 2.8, 2, 3.4, DARK)
    m.on("tail", 0, 22.6, 12.6, 3, 4.6, 2, STAG_LIGHT, ("x", 20))
    saddle(m, 27.2, 2.4, 9, PURPLE, SILVER)
    m.on("form2", 0, 17.6, -10.8, 7, 8, 1.2, SILVER, ("x", 12)).pair("form2", 5.2, 20, -6, 0.9, 6, 7, SILVER).pair("form2", 4.9, 20, 9, 0.9, 5, 5, SILVER)
    m.on("form2Head", 0, 38.4, -16.6, 3, 1, 6, SILVER, ("x", 6)).pair("form2Head", 4, 44, -13.6, 2.2, 1, 2.2, SILVER, ("z", 34))
    m.pair("form3Head", 8.8, 54.6, -12, 1.8, 2.6, 1.8, MOON).pair("form3Head", 13, 50.4, -11.4, 1.6, 2, 1.6, MOON).pair("form3Head", 7.2, 50, -17.4, 1.5, 2, 1.5, MOON).pair("form3Head", 3.6, 44.4, -18.6, 1.4, 1.4, 1.6, MOON)
    # Uma lua crescente entre os galhos.
    m.on("form3Head", 0, 44, -13, 6, 1.6, 1, MOON).pair("form3Head", 3.4, 45, -13, 1.6, 4, 1, MOON, ("z", 14)).pair("form3Head", 3.6, 48.6, -13, 1, 2.4, 0.9, MOON, ("z", -14))
    m.pair("form3", 5.75, 21.6, -6, 0.4, 2.6, 2.6, MOON).on("form3", 0, 21, -11.7, 2.6, 2.6, 0.6, MOON)
    for name in m.legs:
        m.bones["form3" + name] = ("form3", (0, 0, 0))
    return m


def magma_salamander():
    m = Beast(height=9, length=24, spread=5.6, legs=(-8, 9))
    m.bones["head"] = ("body", (0, 11, -12))
    m.bones["jaw"] = ("head", (0, 9.4, -14))
    m.bones["tail"] = ("body", (0, 11, 13))
    m.bones["tail2"] = ("tail", (0, 9, 25))
    extras(m, (0, 12, 0), (0, 14, -16))
    m.on("body", 0, 5.4, -6, 13, 9.6, 12, MAGMA).on("body", 0, 5.4, 6, 12, 9.4, 13, MAGMA).on("body", 0, 4.4, 0, 9, 1.4, 22, MAGMA_BELLY).on("body", 0, 14, 0, 7, 1.4, 22, MAGMA)
    m.pair("body", 6.6, 8, -5, 0.5, 2.2, 6, EMBER, ("x", 16)).pair("body", 6.1, 8, 6, 0.5, 2.2, 6, EMBER, ("x", -16))
    m.on("head", 0, 7, -15.6, 12, 7.6, 8, MAGMA).on("head", 0, 7.6, -22, 9.4, 5.4, 6, MAGMA).on("head", 0, 12.4, -20, 5, 1.2, 8, MAGMA).pair("head", 4.6, 13.4, -17.6, 3, 2.6, 3.4, MAGMA).pair("head", 6, 14, -18, 0.6, 1.5, 1.9, EMBER)
    m.pair("head", 2, 12.4, -24.7, 0.9, 0.8, 0.6, EMBER).on("jaw", 0, 5.4, -19.4, 9.6, 2, 11, MAGMA_BELLY)
    # Brânquias de fogo, como as de um axolote.
    for y, a in ((15, 44), (12, 18), (9, -8)):
        m.pair("head", 8, y, -13.4, 5.6, 1.5, 1.2, MAGMA_BELLY, ("z", a)).pair("head", 11.2, y + a * 0.05, -13, 2.4, 2, 1.6, EMBER, ("z", a))
    for name in m.legs:
        m.leg(name, 2.6, 5.6, 0, 7, 4.4, 5, MAGMA, ("z", 16)).leg(name, 5, 0.8, 0, 3.6, 6, 4, MAGMA).leg(name, 5.4, 0, -1.2, 5, 1.4, 6, MAGMA_BELLY)
        for x in (3.6, 5.4, 7.2):
            m.leg(name, x, 0, -4.8, 0.9, 1, 1.6, DARK)
    m.on("tail", 0, 5.6, 17, 9, 8, 9, MAGMA).on("tail", 0, 5.8, 23, 6.6, 6.6, 6, MAGMA).on("tail", 0, 12.4, 19, 1.4, 3.4, 12, EMBER, ("x", -10))
    m.on("tail2", 0, 6, 29, 4.6, 5, 9, MAGMA).on("tail2", 0, 6.4, 36, 2.6, 4, 7, MAGMA).on("tail2", 0, 9.8, 31, 1.2, 3, 12, EMBER)
    saddle(m, 15.4, 0.6, 12, BLACK, GOLD, 6)
    m.pair("form2", 7, 10, -7.4, 1.6, 5, 8, MAGMA_BELLY, ("z", 16)).pair("form2", 6.6, 10, 9, 1.4, 4.6, 6, MAGMA_BELLY, ("z", 16))
    m.pair("form2Head", 3.6, 14, -14, 2.2, 5, 2.4, IVORY, ("x", -30)).on("form2Head", 0, 13, -24, 2, 3, 2, IVORY, ("x", 12))
    for z, tall in ((-9, 7), (8, 6), (11, 5)):
        m.on("form3", 0, 14.8, z, 1.8, tall, 2.6, EMBER, ("x", -26)).pair("form3", 3.2, 14, z, 1.4, tall - 2, 2, EMBER, ("z", 20))
    m.pair("form3Head", 3.7, 18.4, -11.4, 1.5, 4.4, 1.6, EMBER, ("x", -50)).on("form3Head", 0, 13.4, -15, 1.6, 4.6, 2.4, EMBER, ("x", -24))
    return m


def void_ray():
    m = Model()
    m.on, m.pair = Beast.on.__get__(m), Beast.pair.__get__(m)
    m.bones = {"root": (None, (0, 0, 0)), "body": ("root", (0, 12, 0)), "head": ("body", (0, 12, -10)), "jaw": ("head", (0, 10, -11)), "tail": ("body", (0, 12, 13)),
               "tail2": ("tail", (0, 12, 26))}
    for side, x in (("right", -1), ("left", 1)):
        m.bones[side + "Wing"] = ("body", (x * 7, 12, 0))
        m.bones[side + "Tip"] = (side + "Wing", (x * 20, 12, 1))
        m.bones[side + "Fin"] = ("head", (x * 5, 11.4, -14))
    extras(m, (0, 14, 0), (0, 14, -12))
    m.on("body", 0, 9, 0, 14, 6, 24, RAY).on("body", 0, 14.4, 0, 10, 1.6, 20, RAY).on("body", 0, 8, 0, 11, 1.4, 20, RAY_BELLY).pair("body", 3, 7.6, -3, 0.8, 0.7, 6, RAY)
    for x, z in ((4.6, -7.6), (3, -9), (4.8, 7), (2.4, 9.4), (4, 11)):
        m.pair("body", x, 15.8, z, 1, 0.4, 1, STAR)
    m.on("head", 0, 9.4, -13, 12, 5, 6, RAY).on("head", 0, 9.8, -16.6, 9, 3.6, 2.4, RAY).pair("head", 6.1, 11.6, -13.6, 0.6, 1.8, 2, STAR).on("jaw", 0, 8.6, -13.4, 8.6, 1.2, 6, RAY_BELLY)
    for side, x in (("right", -1), ("left", 1)):
        w, t, f = side + "Wing", side + "Tip", side + "Fin"
        # Asas largas na raiz e finas na ponta, com a borda acesa.
        for i, (cx, wide, z, deep, tall) in enumerate(((9.4, 5.2, 0, 22, 4), (14, 5, 0.6, 19, 3), (18, 4, 1.2, 16.4, 2.4))):
            m.on(w, x * cx, 12 - tall / 2, z, wide, tall, deep, RAY).on(w, x * cx, 11.4 - tall / 2, z, wide, 0.7, deep - 2, RAY_BELLY).on(w, x * cx, 11.8, z + deep / 2, wide, 0.7, 0.9, STAR)
        for cx, wide, z, deep, tall in ((22, 4.4, 2, 13.4, 1.8), (26, 4, 3.4, 10, 1.4), (29.4, 3.2, 5, 7, 1), (32, 2.6, 6.8, 4.4, 0.8)):
            m.on(t, x * cx, 12 - tall / 2, z, wide, tall, deep, RAY).on(t, x * cx, 11.8, z + deep / 2, wide, 0.6, 0.8, STAR)
        for cx, z in ((11, -4), (15, 3), (18, -2)):
            m.on(w, x * cx, 12.6 + (18 - cx) * 0.12, z, 1.1, 1, 1.1, STAR)
        m.on(f, x * 5.2, 10, -18, 2, 2.6, 6, RAY).on(f, x * 4.8, 10.4, -21.6, 1.6, 1.8, 3, RAY_BELLY)
        m.on("form2", x * 6.4, 13.4, -5, 2.4, 2.6, 9, SILVER, ("z", x * -20)).on("form2", x * 6, 13.4, 7, 2, 2.2, 7, SILVER, ("z", x * -20))
        m.on("form3", x * 8.4, 15, -6, 1.2, 7, 2, STAR, ("z", x * -42)).on("form3", x * 7.6, 15, 6, 1, 5, 1.6, STAR, ("z", x * -42))
    m.on("tail", 0, 10.4, 16, 5, 3.4, 9, RAY).on("tail", 0, 11, 22.6, 3, 2.4, 7, RAY).on("tail2", 0, 11.2, 30, 2, 1.8, 10, RAY).on("tail2", 0, 11.4, 38, 1.4, 1.2, 8, RAY).on("tail2", 0, 10.6, 42.6, 2.6, 2.6, 3, STAR, ("z", 45))
    saddle(m, 15.8, 1.6, 11, PURPLE, GOLD, 4)
    m.on("form2Head", 0, 14, -14.4, 6, 1.4, 5, SILVER).on("form2Head", 0, 15, -15, 2, 1.4, 2, GOLD)
    m.on("form3Head", 0, 14.6, -12.4, 1.6, 6, 1.4, STAR, ("x", -22)).pair("form3Head", 2.8, 14.4, -12.4, 1.2, 4.4, 1.2, STAR, ("z", 24))
    return m


MOUNTS = (snow_wolf, storm_griffin, dune_raptor, moon_stag, magma_salamander, void_ray)

# Animações. Os quatro primeiros quadros-chave de "attack" levam ao impacto, no tick de MountKind.impact (10 em todas).

LEGS4 = ("rightFront", "leftFront", "rightBack", "leftBack")


def gallop(reach, lift=2, lean=5):
    """Galope: as patas da frente e as de trás se abrem e se fecham."""
    out = {**CROUCH, "rightFront": (reach, 0, 0), "leftFront": (reach - 10, 0, 0), "rightBack": (-reach, 0, 0), "leftBack": (10 - reach, 0, 0), "body": (lean, 0, 0), "head": (-lean, 0, 0)}
    back = {"rightFront": (-reach, 0, 0), "leftFront": (-reach - 8, 0, 0), "rightBack": (reach - 6, 0, 0), "leftBack": (reach, 0, 0), "body": (-lean, 0, 0), "head": (lean, 0, 0), "root.pos": O}
    return animation({0: out, 4: {"root.pos": (0, lift, 0)}, 7: back, 14: out}, loop=True)


QUADRUPED = {**{name: WILD_BEAST[name] for name in ("idle", "walk", "death")}, "run": gallop(46),
             "jump": animation({0: {**CROUCH, "rightFront": (-50, 0, 0), "leftFront": (-40, 0, 0), "rightBack": (46, 0, 0), "leftBack": (38, 0, 0), "body": (-8, 0, 0), "head": (6, 0, 0), "tail": (20, 0, 0)}}, hold=True)}

WOLF_MOVES = {**QUADRUPED,
    "attack": animation({0: CROUCH, 6: {"body": (10, 0, 0), "root.pos": (0, -3, 3), "head": (-24, 0, 0), "jaw": (20, 0, 0)}, 9: {"body": (-14, 0, 0), "root.pos": (0, 2, -4), "jaw": (50, 0, 0), "rightFront": (-70, 0, 0), "leftFront": (-70, 0, 0)},
                         12: {"body": (12, 0, 0), "head": (14, 0, 0), "jaw": O, "root.pos": (0, 0, -5), "rightFront": (-20, 0, 0), "leftFront": (-20, 0, 0)}, 20: CROUCH})}

FOLDED = {"rightWing": (0, 62, 64), "leftWing": (0, -62, -64), "rightTip": (0, 30, 8), "leftTip": (0, -30, -8)}


def flap(angle, tip):
    return {"rightWing": (0, 0, angle), "leftWing": (0, 0, -angle), "rightTip": (0, 0, tip), "leftTip": (0, 0, -tip)}


def with_wings(table, wings=FOLDED):
    """As mesmas animações com as asas dobradas."""
    result = json.loads(json.dumps(table))
    for bone, value in wings.items():
        result["bones"][bone] = {"rotation": {"0": {"vector": list(value), "easing": "easeInOutSine"}}}
    return result


TUCKED = {**CROUCH, "rightFront": (46, 0, 0), "leftFront": (46, 0, 0), "rightBack": (52, 0, 0), "leftBack": (52, 0, 0), "body": (4, 0, 0)}
GRIFFIN = {**{name: with_wings(QUADRUPED[name]) for name in ("idle", "walk", "run", "death")},
    "jump": animation({0: {**TUCKED, **flap(44, 20)}, 5: {"root.pos": (0, 2, 0), **flap(-36, -26)}, 11: {**TUCKED, **flap(44, 20)}}, loop=True),
    "glide": animation({0: {**TUCKED, **flap(8, 6)}, 20: {**flap(14, 2), "body": (6, 0, 1.5), "tail": (-8, 6, 0)}, 40: {**TUCKED, **flap(8, 6)}}, loop=True),
    "attack": animation({0: {**CROUCH, **FOLDED}, 6: {"body": (-24, 0, 0), "head": (12, 0, 0), "rightFront": (-50, 0, 0), "leftFront": (-50, 0, 0), **flap(66, 24)}, 10: {"body": (8, 0, 0), "head": (-10, 0, 0), "jaw": (40, 0, 0), "rightFront": (10, 0, 0), "leftFront": (10, 0, 0), **flap(-34, -30)},
                         15: {**flap(-20, -10), "jaw": O}, 24: {**CROUCH, **FOLDED}})}

STAND = {part: O for part in ("root", "root.pos", "body", "head", "jaw", "tail", "tail2", "rightLeg", "leftLeg", "rightShin", "leftShin", "rightArm", "leftArm")}


def stride(side, reach, fold):
    front, back = ("right", "left") if side > 0 else ("left", "right")
    return {**STAND, front + "Leg": (-reach, 0, 0), front + "Shin": (fold * 0.4, 0, 0), back + "Leg": (reach, 0, 0), back + "Shin": (fold * 0.3, 0, 0), "body": (3, 0, side * 2), "head": (-3, 0, side * -2),
            "tail": (0, side * 9, 0), "tail2": (0, side * 9, 0), "rightArm": (12, 0, 0), "leftArm": (12, 0, 0)}


def passing(side, fold):
    """O meio do passo: a perna de trás passa dobrada."""
    swing = "left" if side > 0 else "right"
    return {swing + "Shin": (fold, 0, 0), "root.pos": (0, 1.6, 0)}


RAPTOR = {
    "idle": animation({0: STAND, 24: {"root.pos": (0, -0.6, 0), "head": (6, 10, 0), "tail": (0, 8, 0), "tail2": (0, 10, 0)}, 36: {"head": (-6, -14, 8), "jaw": (12, 0, 0)}, 44: {"jaw": O}, 64: STAND}, loop=True),
    "walk": animation({0: stride(1, 26, 24), 6: passing(1, 46), 12: stride(-1, 26, 24), 18: passing(-1, 46), 24: stride(1, 26, 24)}, loop=True),
    "run": animation({0: stride(1, 50, 40), 3: passing(1, 82), 6: stride(-1, 50, 40), 9: passing(-1, 82), 12: stride(1, 50, 40)}, loop=True),
    "jump": animation({0: {**STAND, "rightLeg": (-34, 0, 0), "leftLeg": (-24, 0, 0), "rightShin": (56, 0, 0), "leftShin": (48, 0, 0), "body": (-10, 0, 0), "tail": (14, 0, 0), "rightArm": (-40, 0, 20), "leftArm": (-40, 0, -20)}}, hold=True),
    "attack": animation({0: STAND, 6: {"root.pos": (0, -3, 3), "body": (10, 0, 0), "head": (-24, 0, 0), "rightLeg": (-20, 0, 0), "rightShin": (40, 0, 0)}, 10: {"root.pos": (0, 3, -5), "body": (-18, 0, 0), "head": (18, 0, 0), "jaw": (44, 0, 0), "rightLeg": (-84, 0, 0), "leftLeg": (-70, 0, 0),
                         "rightShin": (20, 0, 0), "leftShin": (26, 0, 0), "rightArm": (-70, 0, 20), "leftArm": (-70, 0, -20)}, 14: {"root.pos": O, "body": (10, 0, 0), "jaw": O, "rightLeg": (-20, 0, 0), "leftLeg": (-10, 0, 0)}, 22: STAND}),
    "death": animation({0: STAND, 16: {"root": (0, 0, 86), "root.pos": (0, 4, 0), "head": (20, 0, 0), "rightLeg": (24, 0, 0), "leftLeg": (-20, 0, 0)}}, hold=True),
}

STAG_MOVES = {**QUADRUPED, "run": gallop(50, 3, 6),
    "attack": animation({0: CROUCH, 6: {"body": (-6, 0, 0), "head": (-14, 0, 0), "root.pos": (0, 0, 3), "rightFront": (-34, 0, 0)}, 10: {"body": (6, 0, 0), "head": (58, 0, 0), "root.pos": (0, -2, -5), "rightFront": (20, 0, 0), "leftFront": (20, 0, 0)},
                         14: {"head": (16, 0, 0), "body": (-8, 0, 0), "root.pos": O}, 22: CROUCH})}


def crawl(side, reach):
    turn = side * reach
    return {**CROUCH, "tail2": (0, side * -16, 0), "rightFront": (0, -turn, 0), "leftFront": (0, -turn, 0), "rightBack": (0, turn, 0), "leftBack": (0, turn, 0), "body": (0, side * 6, 0), "head": (0, side * -9, 0), "tail": (0, side * -18, 0)}


SALAMANDER = {
    "idle": animation({0: {**CROUCH, "tail2": O}, 30: {"root.pos": (0, -0.6, 0), "head": (0, 9, 0), "tail": (0, 10, 0), "tail2": (0, 14, 0), "jaw": (8, 0, 0)}, 60: {**CROUCH, "tail2": O}}, loop=True),
    "walk": animation({0: crawl(1, 22), 8: crawl(-1, 22), 16: crawl(1, 22)}, loop=True),
    "run": animation({0: crawl(1, 38), 4: {"root.pos": (0, 1, 0)}, 7: crawl(-1, 38), 11: {"root.pos": (0, 1, 0)}, 14: crawl(1, 38)}, loop=True),
    "jump": animation({0: {**CROUCH, "tail2": O, "body": (-10, 0, 0), "rightFront": (0, 0, 24), "leftFront": (0, 0, -24), "rightBack": (0, 0, 24), "leftBack": (0, 0, -24), "tail": (16, 0, 0)}}, hold=True),
    "attack": animation({0: {**CROUCH, "tail2": O}, 7: {"body": (-10, 0, 0), "head": (-26, 0, 0), "root.pos": (0, 0, 2), "jaw": (6, 0, 0)}, 10: {"body": (4, 0, 0), "head": (4, 0, 0), "jaw": (42, 0, 0), "root.pos": (0, 0, -2)}, 24: {"head": (0, 0, 0), "jaw": (40, 0, 0)}, 32: {**CROUCH, "tail2": O}}),
    "death": animation({0: {**CROUCH, "tail2": O}, 16: {"root": (0, 0, 170), "root.pos": (0, 14, 0), "jaw": (30, 0, 0)}}, hold=True),
}

DRIFT = {part: O for part in ("root", "root.pos", "body", "head", "jaw", "tail", "tail2", "rightWing", "leftWing", "rightTip", "leftTip", "rightFin", "leftFin")}


def wave(angle, tip, high, lean=0):
    return {**DRIFT, **flap(angle, tip), "root.pos": (0, high, 0), "body": (lean, 0, 0), "tail": (angle * 0.4, 0, 0), "tail2": (angle * 0.6, 0, 0)}


RAY_MOVES = {
    "idle": animation({0: wave(10, 8, 0), 24: wave(-8, -14, 2), 48: wave(10, 8, 0)}, loop=True),
    "walk": animation({0: wave(18, 14, 0), 14: wave(-14, -22, 2), 28: wave(18, 14, 0)}, loop=True),
    "run": animation({0: wave(26, 20, 0, 3), 9: wave(-20, -30, 2.4, -2), 18: wave(26, 20, 0, 3)}, loop=True),
    "jump": animation({0: wave(26, 20, 0, -6), 7: wave(-26, -34, 2, -6), 14: wave(26, 20, 0, -6)}, loop=True),
    "glide": animation({0: wave(8, 6, 0), 26: wave(-4, -8, 1), 52: wave(8, 6, 0)}, loop=True),
    "attack": animation({0: DRIFT, 6: {**flap(50, 40), "body": (-14, 0, 0), "root.pos": (0, 4, 0)}, 10: {**flap(-40, -44), "body": (6, 0, 0), "root.pos": (0, -2, 0), "jaw": (30, 0, 0), "tail": (-30, 0, 0)}, 24: DRIFT}),
    "death": animation({0: DRIFT, 16: {**flap(-50, -30), "root": (0, 0, 30), "root.pos": (0, -8, 0)}}, hold=True),
}

ANIMATIONS = {"snow_wolf": WOLF_MOVES, "storm_griffin": GRIFFIN, "dune_raptor": RAPTOR, "moon_stag": STAG_MOVES, "magma_salamander": SALAMANDER, "void_ray": RAY_MOVES}

FOODS = {
    "snow_wolf": ["beef", "mutton", "porkchop", "rabbit", "cooked_beef", "cooked_mutton", "cooked_porkchop", "cooked_rabbit"],
    "storm_griffin": ["cod", "salmon", "tropical_fish", "cooked_cod", "cooked_salmon"],
    "dune_raptor": ["chicken", "rabbit", "cooked_chicken", "cooked_rabbit", "egg"],
    "moon_stag": ["apple", "sweet_berries", "glow_berries", "golden_apple", "carrot"],
    "magma_salamander": ["magma_cream", "blaze_powder", "crimson_fungus"],
    "void_ray": ["chorus_fruit", "popped_chorus_fruit"],
}

# id: nome, golpe, o que o golpe faz, talento, comida, aviso de que há uma por perto; em português e em inglês.
TEXTS = {
    "snow_wolf": (("Lobo da Neve", "Bote Gelado", "Salta sobre o alvo e congela quem estiver em volta.", "Corre por cima da água.", "carne crua ou assada de boi, porco, carneiro ou coelho", "Um uivo ecoa pela neve. Há um Lobo da Neve por perto."),
                  ("Snow Wolf", "Frozen Pounce", "Leaps at the target and freezes everyone around it.", "Runs on top of water.", "beef, pork, mutton or rabbit, raw or cooked", "A howl echoes over the snow. A Snow Wolf is near.")),
    "storm_griffin": (("Grifo da Tempestade", "Rajada de Asas", "Um vendaval com raios que empurra quem estiver à frente.", "Pula bem alto e plana. Segure o pulo para bater as asas.", "peixe", "Asas enormes cortam o vento. Há um Grifo da Tempestade por perto."),
                      ("Storm Griffin", "Wing Gale", "A lightning-charged gale that shoves everyone ahead.", "Jumps very high and glides. Hold jump to flap.", "fish", "Huge wings cut the wind. A Storm Griffin is near.")),
    "dune_raptor": (("Raptor das Dunas", "Investida do Sol", "Dispara para a frente e queima todos no caminho.", "A montaria mais rápida em terra.", "frango, coelho ou ovo", "Garras riscam a areia. Há um Raptor das Dunas por perto."),
                    ("Dune Raptor", "Sun Charge", "Dashes forward and burns everyone in the way.", "The fastest mount on land.", "chicken, rabbit or egg", "Claws scrape the sand. A Dune Raptor is near.")),
    "moon_stag": (("Cervo Lunar", "Chifrada Lunar", "Ergue os inimigos à frente com a galhada e cura você.", "Sobe degraus de 2 blocos e deixa você enxergar no escuro.", "maçã, frutas silvestres ou cenoura", "Uma luz de lua passa entre as árvores. Há um Cervo Lunar por perto."),
                  ("Moon Stag", "Moon Gore", "Tosses enemies ahead with its antlers and heals you.", "Climbs 2-block steps and lets you see in the dark.", "apple, berries or carrot", "Moonlight slips between the trees. A Moon Stag is near.")),
    "magma_salamander": (("Salamandra de Magma", "Sopro de Brasas", "Cospe fogo em leque por um segundo.", "Anda sobre a lava e protege você do fogo.", "creme de magma, pó de blaze ou fungo carmesim", "O chão estala de calor. Há uma Salamandra de Magma por perto."),
                         ("Magma Salamander", "Ember Breath", "Breathes a cone of fire for a second.", "Walks on lava and shields you from fire.", "magma cream, blaze powder or crimson fungus", "The ground crackles with heat. A Magma Salamander is near.")),
    "void_ray": (("Arraia do Vazio", "Pulso do Vazio", "Puxa os inimigos em volta e explode.", "Voa. Fora do End, o fôlego acaba e ela precisa pousar.", "fruta do coro", "Uma sombra desliza entre as ilhas. Há uma Arraia do Vazio por perto."),
                 ("Void Ray", "Void Pulse", "Pulls in the enemies around it and bursts.", "It flies. Outside the End its breath runs out and it must land.", "chorus fruit", "A shadow glides between the islands. A Void Ray is near.")),
}

COMMON = {
    "key.minesla.mount": ("Montaria: tocar monta ou guarda, segurar abre o estábulo", "Mount: tap to ride or dismiss, hold for the stable"),
    "key.minesla.mount_skill": ("Golpe da montaria", "Mount attack"),
    "gui.minesla.stable": ("Estábulo", "Stable"),
    "gui.minesla.stable.empty": ("Você ainda não tem montarias. Ache uma no reino dela e dê a comida favorita até ela confiar em você.", "You have no mounts yet. Find one in its kingdom and feed it its favorite food until it trusts you."),
    "gui.minesla.stable.choose": ("Usar esta", "Use this one"), "gui.minesla.stable.chosen": ("Em uso", "In use"),
    "gui.minesla.stable.rename": ("Dar nome", "Rename"), "gui.minesla.stable.save": ("Salvar nome", "Save name"),
    "gui.minesla.stable.release": ("Soltar", "Release"), "gui.minesla.stable.sure": ("Soltar mesmo?", "Really release?"),
    "gui.minesla.stable.level": ("Nível %s", "Level %s"), "gui.minesla.stable.form": ("Forma %s de 3", "Form %s of 3"),
    "gui.minesla.stable.next": ("Evolui no nível %s", "Evolves at level %s"), "gui.minesla.stable.last": ("Forma final", "Final form"),
    "gui.minesla.stable.speed": ("Velocidade: %s blocos/s", "Speed: %s blocks/s"), "gui.minesla.stable.health": ("Vida: %s", "Health: %s"),
    "gui.minesla.stable.power": ("Golpe: %s%% do seu dano", "Attack: %s%% of your damage"), "gui.minesla.stable.food": ("Come: %s", "Eats: %s"),
    "gui.minesla.stable.resting": ("Descansando: %s s", "Resting: %s s"), "gui.minesla.stable.keys": ("%s monta ou guarda. %s, montado, usa o golpe.", "%s rides or dismisses. %s, while riding, attacks."),
    "message.minesla.mount.none": ("Você ainda não tem uma montaria", "You don't have a mount yet"),
    "message.minesla.mount.resting": ("%s ainda descansa por %s segundos", "%s needs %s more seconds of rest"),
    "message.minesla.mount.no_room": ("Não há espaço para a montaria aqui", "There is no room for your mount here"),
    "message.minesla.mount.not_here": ("A montaria não entra neste lugar", "Your mount won't come in here"),
    "message.minesla.mount.trust": ("Confiança: %s%%", "Trust: %s%%"),
    "message.minesla.mount.wary": ("Ela ainda não confia em você. Come: %s", "It doesn't trust you yet. It eats: %s"),
    "message.minesla.mount.tamed": ("%s agora é sua montaria! Aperte %s para montar em qualquer lugar e segure para abrir o estábulo.", "%s is now your mount! Press %s to ride it anywhere and hold it to open the stable."),
    "message.minesla.mount.full": ("O estábulo está cheio", "Your stable is full"),
    "message.minesla.mount.fainted": ("%s caiu e vai descansar por %s segundos", "%s went down and will rest for %s seconds"),
    "message.minesla.mount.level": ("%s chegou ao nível %s", "%s reached level %s"),
    "message.minesla.mount.evolved": ("%s evoluiu para a forma %s!", "%s evolved to form %s!"),
}

if __name__ == "__main__":
    texts = dict(COMMON)
    for build in MOUNTS:
        name, model = build.__name__, build()
        for box in model.boxes:
            # O GeckoLib espelha o x do arquivo, como em gerar_bichos.py.
            if box.rotation and box.rotation[0] != "x":
                box.rotation = (box.rotation[0], -box.rotation[1])
        model.write_geo(f"entity/{name}", model.bones)
        save_json({"format_version": "1.8.0", "animations": ANIMATIONS[name]}, f"animations/mount_{name}.animation.json")
        save_json({"parent": "minecraft:item/template_spawn_egg"}, f"models/item/{name}_spawn_egg.json")
        path = DATA / f"tags/item/mount_food/{name}.json"
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(json.dumps({"values": ["minecraft:" + food for food in FOODS[name]]}, indent=2) + "\n")
        pt, en = TEXTS[name]
        texts[f"entity.minesla.{name}"] = (pt[0], en[0])
        texts[f"item.minesla.{name}_spawn_egg"] = ("Ovo de " + pt[0], en[0] + " Spawn Egg")
        for i, key in enumerate(("skill", "skill.desc", "talent", "food", "near"), 1):
            texts[f"mount.minesla.{name}.{key}"] = (pt[i], en[i])
    for index, language in enumerate(("pt_br", "en_us")):
        path = ASSETS / f"lang/{language}.json"
        values = json.loads(path.read_text(encoding="utf-8"))
        values.update({key: value[index] for key, value in texts.items()})
        path.write_text(json.dumps(values, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
