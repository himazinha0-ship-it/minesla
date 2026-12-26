#!/usr/bin/env python3
"""Gera os bichos e monstros dos reinos (modelo, textura e ovo) e as animações dos esqueletos deles.

Uso: python3 tools/gerar_bichos.py. Medidas em pixels (16 = 1 bloco), de frente para -z. Os humanoides usam as
animações das dungeons. Os ticks de impacto acompanham ``WildAttacks``. Os de Trovália estão em ``bichos_trovalia.py``.
"""
import math

import bichos_trovalia
import bichos_solaria
import bichos_umbralia
import bichos_estelaria
import bichos_cindaria
from conteudo import BONE, DARK, ICE, LEATHER
from gerar_chefes import IVORY, Rig, animation
from gerar_mobs import BEAST, CROUCH, O, Beast
from modelagem import Material, Model, ramp, save_json

PUPIL = Material("dark_eye", ramp("#020206", "#06060e", "#0c0c18", "#16162a", "#2c2c48"), "bone")
ICE_GLOW = Material("ice_glow", ramp("#3a9ae0", "#7cccff", "#c4f0ff", "#ffffff"), "glow", glow=True)
MOOSE = Material("moose", ramp("#24170f", "#3a261a", "#543828", "#6e4c38", "#8c6850"), "cloth")
MOOSE_LIGHT = Material("moose_light", ramp("#5a4636", "#7a6250", "#9a826c", "#b8a28c", "#d4c4b0"), "cloth")
ANTLER = Material("antler", ramp("#6a5236", "#94784f", "#bc9c6c", "#dcc394", "#f4e4c0"), "bone")
OX = Material("ox", ramp("#160e0a", "#261810", "#3a261a", "#523828", "#6c4e3a"), "cloth")
OX_LIGHT = Material("ox_light", ramp("#5c4632", "#7c624a", "#9c8264", "#bca484", "#dcc8a8"), "cloth")
HARE = Material("hare", ramp("#8a94a4", "#b0bac8", "#d2dae4", "#ecf0f6", "#ffffff"), "cloth")
HARE_PINK = Material("hare_pink", ramp("#9a6a6c", "#c08a8a", "#dcaaa8", "#f0c8c4", "#ffe4e0"), "bone")
WOLF = Material("wolf", ramp("#3c566e", "#5c7c98", "#86a6c0", "#b4d0e2", "#e4f4fc"), "cloth")
WOLF_DARK = Material("wolf_dark", ramp("#182838", "#263e54", "#385874", "#507694", "#7296b2"), "cloth")
BEAR = Material("bear", ramp("#1a1413", "#2c2220", "#42332f", "#5a4842", "#786459"), "cloth")
BEAR_LIGHT = Material("bear_light", ramp("#4c3c32", "#6a5648", "#8a7462", "#a8927e", "#c8b49e"), "cloth")
TROLL = Material("troll", ramp("#4e6078", "#6e86a0", "#98b0c6", "#c4d6e4", "#f2f8fc"), "cloth")
TROLL_SKIN = Material("troll_skin", ramp("#24344a", "#364e6a", "#4c6a8a", "#6888a8", "#8caac4"), "rock")
FROST_SKIN = Material("frost_skin", ramp("#28485a", "#3e6a7c", "#5a8e9e", "#7eb0bc", "#aad2da"), "bone")
RAGS = Material("rags", ramp("#1c2836", "#2a3c50", "#3c546c", "#52708c", "#7090aa"), "cloth")
FEATHER = Material("feather", ramp("#0c1018", "#181e2a", "#262e3e", "#3a4458", "#566278"), "cloth")
BELLY = Material("belly", ramp("#a8b0ba", "#c8d0d8", "#e2e8ee", "#f4f8fa", "#ffffff"), "cloth")
BEAK = Material("beak", ramp("#8a3c08", "#c05c10", "#ec8420", "#ffac48", "#ffd48c"), "bone")
SPIDER = Material("spider", ramp("#12283c", "#1e4058", "#2e5c78", "#44809c", "#70aac2"), "rock")


# Animais

def moose():
    m = Beast(height=22, length=18, spread=3.4, legs=(-7, 8))
    m.bones["jaw"] = ("head", (0, 28, -17))
    m.on("body", 0, 17, -5, 11, 13, 12, MOOSE).on("body", 0, 28.6, -5, 7, 3.4, 9, MOOSE).on("body", 0, 17.6, 5.6, 9.4, 11, 11, MOOSE)
    m.on("body", 0, 16, -4, 8, 1.6, 9, MOOSE_LIGHT)
    # Pescoço, cabeça comprida e a barbela.
    m.on("head", 0, 22, -12, 6.4, 9, 8, MOOSE, ("x", 25)).on("head", 0, 27, -17, 6, 7, 7.4, MOOSE)
    m.on("head", 0, 26.6, -23, 5, 5.6, 6.6, MOOSE).on("head", 0, 27.4, -26, 5.6, 4.4, 2.6, MOOSE_LIGHT)
    m.pair("head", 1.6, 29.4, -27.4, 1, 1, 0.5, PUPIL).pair("head", 3.1, 31, -18.6, 0.6, 1.5, 1.5, PUPIL)
    m.on("head", 0, 18, -17, 1.6, 7, 3, MOOSE).on("jaw", 0, 25, -21.4, 4.2, 1.8, 8, MOOSE_LIGHT)
    m.pair("head", 4.8, 31.4, -14.4, 4.4, 2, 1.6, MOOSE, ("z", 20))
    # Galhada em forma de pá, com pontas.
    m.pair("head", 5.4, 33.4, -16, 7, 1.8, 1.8, ANTLER, ("z", -20)).pair("head", 11.4, 35, -15.4, 8, 1.6, 9, ANTLER, ("z", -38))
    for x, z, tall in ((9, -20.4, 5), (12.6, -20.8, 6), (15.4, -17.4, 7), (16, -13.4, 7), (14, -10.4, 5)):
        m.pair("head", x, 36 + (x - 9) * 0.55, z, 1.5, tall, 1.5, ANTLER, ("z", -14))
    for name in m.legs:
        back = name == "Back"
        m.leg(name, 0.2, 10, 0, 4.4 if back else 4, 10, 5.4 if back else 4.6, MOOSE).leg(name, 0.2, 1.6, 0.4 if back else 0, 2.6, 9.4, 2.8, MOOSE_LIGHT)
        m.leg(name, 0.2, 0, 0, 3.2, 2, 3.8, DARK)
    m.on("tail", 0, 23, 11.6, 2.4, 4, 1.6, MOOSE_LIGHT)
    return m


def musk_ox():
    m = Beast(height=16, length=18, spread=4.4, legs=(-6, 7))
    m.bones["jaw"] = ("head", (0, 11, -13))
    m.on("body", 0, 13, 0, 14, 10, 20, OX).on("body", 0, 21, -4.6, 11, 5, 10, OX).on("body", 0, 21.6, 4, 9.6, 2.4, 8, OX_LIGHT)
    # Saia de pelo comprido, que esconde as pernas.
    for i, z in enumerate((-8.4, -4.2, 0, 4.2, 8.4)):
        m.pair("body", 7, 4.6 + i % 2 * 1.4, z, 2, 11, 4.4, OX)
    m.on("body", 0, 5.4, -9.8, 12, 10, 2, OX).on("body", 0, 6.4, 9.9, 12, 9, 2, OX)
    m.on("head", 0, 12, -13.6, 8, 8.4, 7, OX).on("head", 0, 11, -18, 6, 6.4, 4, OX).on("head", 0, 11.4, -20, 5, 3.6, 1, OX_LIGHT)
    m.pair("head", 1.5, 13, -20.7, 0.9, 0.9, 0.5, PUPIL).pair("head", 3.4, 15.6, -17.2, 1, 1.5, 0.8, PUPIL)
    m.on("jaw", 0, 9.4, -17, 4.6, 2, 5, OX).on("jaw", 0, 6, -15.6, 4, 4, 2, OX)
    # Chifres que descem colados ao rosto e viram para cima na ponta.
    m.on("head", 0, 19.6, -15, 8.6, 2.6, 5, ANTLER).pair("head", 5.4, 16, -15, 2.6, 5.6, 3.4, ANTLER, ("z", -14))
    m.pair("head", 7.2, 12.6, -15.6, 2.2, 5, 2.4, ANTLER, ("z", -26)).pair("head", 9.4, 12.6, -16.4, 3.4, 1.8, 1.8, ANTLER, ("z", 24)).pair("head", 11, 13.6, -16.8, 1.3, 3.4, 1.3, DARK)
    m.pair("head", 5, 17.4, -11, 3, 1.6, 1.6, OX_LIGHT)
    for name in m.legs:
        m.leg(name, 0, 1.6, 0, 4, 11, 4.4, OX_LIGHT).leg(name, 0, 0, -0.3, 4.4, 2, 5, DARK)
    m.on("tail", 0, 13, 10.8, 2, 5, 1, OX)
    return m


def giant_hare():
    m = Beast(height=9, length=11, spread=3.4, legs=(-4, 5))
    m.bones["jaw"] = ("head", (0, 13, -9))
    m.on("body", 0, 6, -2.4, 7.4, 8, 8, HARE).on("body", 0, 5, 4.4, 9.6, 10.4, 9, HARE).on("body", 0, 5.4, -5.8, 5.6, 6, 1.6, BELLY)
    m.on("head", 0, 11.4, -8.4, 6.6, 6.6, 7, HARE).on("head", 0, 11.6, -12.2, 4.4, 3.8, 2, BELLY).on("head", 0, 14, -13.4, 1.4, 1, 0.6, HARE_PINK)
    m.pair("head", 3.3, 14.2, -9.8, 0.6, 1.8, 1.8, PUPIL).on("jaw", 0, 10.6, -11.4, 3, 1.2, 2.6, BELLY).on("jaw", 0, 11, -13, 1.4, 1.2, 0.4, IVORY)
    # Orelhas enormes, com a ponta escura.
    m.pair("head", 2.4, 17.4, -6.4, 2.8, 12, 1.2, HARE, ("z", 9)).pair("head", 2.4, 18.4, -7.05, 1.5, 9, 0.4, HARE_PINK, ("z", 9)).pair("head", 3.5, 28.6, -6.4, 2.2, 2.6, 1.3, DARK, ("z", 9))
    m.leg("Front", -0.8, 0, -0.6, 2.4, 8, 2.8, HARE).leg("Front", -0.8, 0, -1.8, 2.6, 1.6, 4, BELLY)
    m.leg("Back", 1.2, 2.6, 0, 3.8, 7.4, 7, HARE, ("x", -12)).leg("Back", 1.2, 0, -2.4, 3.2, 2, 10, BELLY)
    m.on("tail", 0, 10, 9.8, 4.4, 4.4, 3.4, BELLY)
    return m


class Penguin(Model):
    """Corpo em pé com nadadeiras. ``y`` do pivô das pernas fica no quadril."""

    bones = {"root": (None, (0, 0, 0)), "body": ("root", (0, 3, 0)), "head": ("body", (0, 12, 0)), "jaw": ("head", (0, 14, -2.4)), "tail": ("body", (0, 3, 2.6)),
             "rightWing": ("body", (-3.8, 11, 0)), "leftWing": ("body", (3.8, 11, 0)), "rightLeg": ("root", (-1.9, 3, 0)), "leftLeg": ("root", (1.9, 3, 0))}

    def on(self, bone, x, y, z, w, h, d, material, rotation=None):
        return self.center(x, y, z, w, h, d, material, rotation, None, bone)

    def both(self, part, x, y, z, w, h, d, material, rotation=None):
        """Uma peça de cada lado: ``part`` é ``Wing``, ``Leg`` ou o nome de um osso do meio."""
        bones = ("right" + part, "left" + part) if part in ("Wing", "Leg") else (part, part)
        for side, bone in zip((-1, 1), bones):
            turned = rotation if rotation is None or side < 0 or rotation[0] == "x" else (rotation[0], -rotation[1])
            self.on(bone, side * x, y, z, w, h, d, material, turned)
        return self


def penguin():
    m = Penguin()
    m.on("body", 0, 1.4, 0, 7.4, 9, 6.4, FEATHER).on("body", 0, 9.6, 0, 6.2, 3, 5.4, FEATHER).on("body", 0, 1.8, -3.1, 5.6, 9.4, 0.8, BELLY)
    m.on("head", 0, 12, 0, 5.6, 5.4, 5.4, FEATHER).both("head", 1.5, 12.8, -2.7, 1.8, 2.8, 0.6, BELLY).both("head", 1.5, 14, -3, 0.9, 1.1, 0.4, PUPIL)
    # Mancha dourada no pescoço e sobrancelhas compridas.
    m.both("head", 2.75, 12.2, -0.6, 0.5, 2.4, 2, BEAK).both("head", 2.6, 16.6, -1, 1, 0.9, 5, BEAK, ("y", 22)).both("head", 3.4, 17, 2, 0.8, 0.7, 3, BEAK, ("x", 20))
    m.on("head", 0, 13.6, -4, 1.8, 1.2, 3, BEAK).on("jaw", 0, 13, -3.6, 1.5, 0.7, 2.2, BEAK)
    m.both("Wing", 4.3, 3.6, 0, 1.1, 8, 3.6, FEATHER, ("z", -8)).both("Leg", 1.9, 0, -1.2, 2.8, 1.2, 4.4, BEAK).both("Leg", 1.9, 0.8, 0, 1.6, 2.4, 1.6, BEAK)
    m.on("tail", 0, 1, 3.6, 3, 1.6, 2.4, FEATHER, ("x", 20))
    return m


# Hostis

def ice_wolf():
    m = Beast(height=11, length=14, spread=2.8, legs=(-5, 5.6))
    m.bones["jaw"] = ("head", (0, 12, -11))
    m.on("body", 0, 8.6, -3.4, 8.4, 8.6, 8, WOLF).on("body", 0, 9.4, 4, 6.4, 6.4, 8, WOLF).on("body", 0, 8, -3.4, 6.4, 1, 7, HARE)
    # Juba cheia e uma crista de gelo nas costas.
    m.on("body", 0, 8, -7, 10, 10.4, 3.4, WOLF_DARK).pair("body", 4.6, 9, -4.6, 2, 7, 4, WOLF_DARK, ("y", 20))
    for z, tall in ((-5.6, 5), (-2.8, 4.4), (0, 3.6), (2.6, 3), (5, 2.4)):
        m.on("body", 0, 16 - max(0, z) * 0.16, z, 1.6, tall, 1.6, ICE_GLOW if z == -2.8 else ICE, ("x", 28))
    m.on("head", 0, 11, -10.4, 6.8, 6.2, 5.6, WOLF).on("head", 0, 11.4, -15, 3.6, 3, 5, HARE).on("head", 0, 13.4, -17.4, 1.8, 1.4, 0.8, DARK)
    m.on("head", 0, 16.2, -10.6, 5, 1.4, 4.6, WOLF_DARK).pair("head", 1.9, 14, -13.3, 1.5, 0.9, 0.5, ICE_GLOW, ("z", -14))
    m.pair("head", 2.4, 16.6, -9.2, 2.2, 3.8, 1.3, WOLF_DARK, ("z", 8)).pair("head", 3.8, 10.4, -9.6, 1.6, 4.4, 3.4, WOLF_DARK, ("y", 20))
    m.on("jaw", 0, 10.2, -14.4, 3, 1.3, 5, WOLF).pair("head", 1.2, 10.4, -16.9, 0.7, 1.6, 0.7, IVORY)
    m.leg("Back", 0.2, 4.6, 0, 3, 6.6, 4, WOLF)
    m.leg("Front", 0.2, 4.6, 0, 2.8, 6.4, 3, WOLF)
    for name in m.legs:
        m.leg(name, 0.2, 0, 0.4 if name == "Back" else 0, 2.1, 5.4, 2.2, HARE).leg(name, 0.2, 0, -0.7, 2.7, 1.4, 3.6, WOLF_DARK)
    m.on("tail", 0, 10.6, 9.6, 2.8, 2.8, 5, WOLF, ("x", -18)).on("tail", 0, 8.8, 13.6, 3.4, 3.4, 5, WOLF_DARK, ("x", -18)).on("tail", 0, 8, 16.6, 2, 2, 2.6, ICE, ("x", -18))
    return m


def cave_bear():
    m = Beast(height=17, length=20, spread=5.4, legs=(-7, 8.4))
    m.bones["jaw"] = ("head", (0, 16, -14))
    m.on("body", 0, 11, -5, 15, 14, 12, BEAR).on("body", 0, 10.6, 5.6, 13.6, 12.6, 11, BEAR).on("body", 0, 23.6, -5.6, 11, 4, 9, BEAR).on("body", 0, 10, 0, 11, 1.4, 18, BEAR_LIGHT)
    m.on("head", 0, 14, -14.4, 10.4, 9.6, 8, BEAR).on("head", 0, 14.2, -20, 5.4, 4.8, 5, BEAR_LIGHT).on("head", 0, 17.4, -22.4, 2.6, 1.8, 0.8, DARK)
    m.pair("head", 2.7, 19, -18.7, 1.2, 1.2, 0.5, PUPIL).pair("head", 4.2, 22.4, -13, 3, 3, 1.6, BEAR, ("z", 14)).pair("head", 4.2, 22.8, -13.9, 1.6, 1.6, 0.5, BEAR_LIGHT, ("z", 14))
    m.on("jaw", 0, 12.4, -18.8, 4.8, 1.8, 6, BEAR_LIGHT).pair("head", 1.9, 12.6, -21.8, 1, 2.2, 1, IVORY).pair("jaw", 1.4, 14, -21.2, 0.8, 1.4, 0.8, IVORY)
    # Cicatrizes no rosto e no ombro.
    m.on("head", -3, 18, -18.7, 0.7, 5, 0.5, BEAR_LIGHT, ("z", 20)).on("head", -1.6, 18.4, -18.7, 0.7, 4.4, 0.5, BEAR_LIGHT, ("z", 20))
    for z in (-7.4, -5, -2.6):
        m.on("body", 7.6, 14, z, 0.5, 7, 0.8, BEAR_LIGHT, ("x", 20))
    for name in m.legs:
        m.leg(name, 0.2, 5, 0, 6.2, 9.6, 6.8, BEAR).leg(name, 0.2, 0, -0.4, 5.6, 5.6, 6, BEAR).leg(name, 0.2, 0, -2, 6, 2.6, 6, BEAR)
        for x in (-1.9, 0, 1.9):
            m.leg(name, 0.2 + x, 0, -5.6, 0.9, 1.1, 2, IVORY)
    m.on("tail", 0, 18, 11.8, 3.6, 3.4, 2.4, BEAR)
    return m


def snow_troll():
    r = Rig(leg=17, torso=27, shoulder=14.5, arm=34, hip=6)
    t = r.top
    r.limb(6, 8, 18, 9, TROLL, "Leg")
    r.limb(6, 0, 9, 8, TROLL_SKIN, "Shin")
    r.limb(6, 4, 9.6, 9.6, TROLL, "Shin")
    r.both((-10.6, 0, -8), (-1.8, 3, 4.4), TROLL_SKIN, "Shin")
    for x in (-9, -6.2, -3.4):
        r.both((x - 0.9, 0, -9.6), (x + 0.9, 1.6, -7.8), IVORY, "Shin")
    r.on("body", 0, 15, 0, 18, 7, 12, TROLL).on("body", 0, 21, -1, 21, 10, 15, TROLL).on("body", 0, 22, -8.7, 13, 9, 1.2, TROLL_SKIN)
    r.on("body", 0, 30, 0, 27, 12, 16, TROLL).on("body", 0, 31, -8.4, 17, 8, 1.4, TROLL_SKIN).on("body", 0, 38, 4, 21, 8, 12, TROLL, ("x", -12))
    # Tanga de couro, colar de ossos e gelo crescendo nas costas.
    r.on("body", 0, 14, 0, 18.8, 2.4, 12.8, LEATHER).on("body", 0, 6, -6.6, 9, 9, 1, LEATHER).on("body", 0, 7, 6.6, 11, 8, 1, LEATHER)
    for x, y in ((-7.4, 37), (-3.8, 34.6), (0, 33.6), (3.8, 34.6), (7.4, 37)):
        r.on("body", x, y, -9.4, 1.8, 3.6 if x else 5, 1.6, BONE)
    for x, y, z, w, tall, a in ((0, 42, 8, 5, 13, 0), (-6.4, 41, 7.4, 4, 10, 18), (6.4, 41, 7.4, 4, 10, -18), (-3, 32, 10, 3.4, 9, 12), (4, 31, 10, 3, 8, -14), (-11, 41, 3, 3.4, 8, 28), (11, 41, 3, 3.4, 8, -28)):
        r.on("body", x, y, z, w, tall, w, ICE_GLOW if w in (4, 3) else ICE, ("z", a) if a else None)
    r.both((-21, t - 8, -6.6), (-10, t + 1.6, 6.6), TROLL, "Arm")
    r.limb(14.5, r.elbow - 1, r.arm_top - 4, 8.4, TROLL, "Arm")
    r.limb(14.5, r.hand + 2, r.elbow + 1, 10, TROLL, "Fore")
    r.limb(14.5, r.hand + 1, r.hand + 5, 11, TROLL_SKIN, "Fore")
    r.limb(14.5, r.hand - 6, r.hand + 2.4, 9.4, TROLL_SKIN, "Hand")
    for x in (-3, 0, 3):
        r.both((-15.6 + x, r.hand - 9, -4.8), (-13.4 + x, r.hand - 5, -2.6), IVORY, "Hand")
    # Cabeça baixa, à frente dos ombros: testa pesada, nariz largo e presas para cima.
    r.on("head", 0, t - 7, -10, 13, 12, 11, TROLL_SKIN).on("head", 0, t + 1.6, -10.6, 14.4, 5, 11.6, TROLL).on("head", 0, t + 1, -16, 12, 2.6, 2, TROLL)
    r.pair((-5, t - 1.4, -16.2), (-2, t + 0.8, -15.2), ICE_GLOW, "head")
    r.on("head", 0, t - 3.4, -16.4, 4.6, 4, 2.6, TROLL_SKIN)
    r.on("head", 0, t - 9.6, -11.6, 14, 5, 10.4, TROLL).on("head", 0, t - 6.4, -16.8, 9, 1.4, 1, DARK).pair((-6, t - 6.6, -18), (-3.8, t - 0.6, -16), IVORY, "head", ("z", 8))
    r.pair((-12, t - 2, -10), (-6, t + 2, -8), TROLL_SKIN, "head", ("z", -16))
    r.on("head", 0, t - 14, -12.6, 8, 5.4, 6, TROLL)
    return r


def frozen_zombie():
    r = Rig(leg=12, torso=12, shoulder=5.8, arm=12, hip=2.2)
    t = r.top
    r.limb(2.2, 5, 12, 3.8, RAGS, "Leg")
    r.limb(2.2, 0, 6, 3.6, FROST_SKIN, "Shin")
    r.limb(2.2, 3, 6, 4.1, RAGS, "Shin")
    r.on("body", 0, 11.6, 0, 7.8, 12.4, 4.2, RAGS).on("body", 1.4, 14, -2.2, 3.6, 5, 0.6, FROST_SKIN).on("body", 0, 11.4, 0, 8.2, 1.6, 4.6, LEATHER)
    # Gelo que cresceu por um ombro, pelas costas e pelo braço esquerdo.
    for x, y, z, w, tall, a in ((-4.6, 21, 0, 2.8, 6, 24), (-6.4, 20.6, 1, 2, 4.4, 42), (-2.4, 22, 1.8, 2, 5.6, 10), (1.6, 17, 2.8, 2.6, 6, -18), (-1.4, 13, 2.6, 2, 5, 20)):
        r.on("body", x, y, z, w, tall, w, ICE_GLOW if w == 2.8 else ICE, ("z", a))
    r.limb(5.8, r.elbow, r.arm_top + 1.6, 3.6, RAGS, "Arm")
    r.limb(5.8, r.hand, r.elbow + 0.4, 3.2, FROST_SKIN, "Fore")
    r.limb(5.8, r.hand - 1.4, r.hand + 0.4, 3.5, FROST_SKIN, "Hand")
    r.on("leftFore", 5.8, r.hand - 0.6, 0, 4.8, 6, 4.8, ICE).on("leftHand", 5.8, r.hand - 5, -0.4, 2.2, 4, 2.2, ICE).on("leftHand", 7.2, r.hand - 3.6, 0.8, 1.6, 3, 1.6, ICE_GLOW)
    r.pair((-3, t + 3.4, -4.4), (-1, t + 4.8, -3.8), ICE_GLOW, "head")
    r.on("head", 0, t, 0, 8, 8, 8, FROST_SKIN).on("head", 0, t + 1.2, -4.1, 3.6, 1.2, 0.5, DARK)
    # Neve acumulada na cabeça e pingentes no queixo.
    r.on("head", 0.4, t + 7.2, 0.4, 8.6, 1.8, 8.4, BELLY).on("head", -1.6, t + 8.6, 1, 4.4, 1.2, 4.4, BELLY)
    for x, tall in ((-2.6, 2.6), (-0.8, 3.6), (1, 2.4), (2.6, 3)):
        r.on("head", x, t - tall + 0.4, -3.6, 1, tall, 1, ICE)
    return r


class Spider(Beast):
    """Aracnídeo: quatro pares de patas, que abrem para os lados."""

    PAIRS = ("Front", "Mid", "Rear", "Back")

    def __init__(self, height, length, spread, legs):
        super().__init__(height, length, spread, ())
        self.legs = dict(zip(self.PAIRS, legs))
        for name, z in self.legs.items():
            for side, x in (("right", -1), ("left", 1)):
                self.bones[side + name] = ("root", (x * spread, height, z))


def ice_spider():
    m = Spider(height=7, length=8, spread=3, legs=(-3.4, -1.2, 1.2, 3.4))
    m.on("body", 0, 4.6, 0, 7, 5, 9, SPIDER).on("body", 0, 9.2, 0, 4.4, 1.2, 6, ICE)
    m.on("head", 0, 4.4, -7, 7.4, 5.8, 6, SPIDER).pair("head", 2.2, 7.4, -10.2, 1.7, 1.5, 0.5, ICE_GLOW).pair("head", 0.8, 8.6, -10.1, 1, 1, 0.5, ICE_GLOW).pair("head", 3, 9.2, -9.7, 0.8, 0.8, 0.5, ICE_GLOW)
    m.pair("jaw", 1.5, 2, -10, 1.4, 3.6, 1.6, ICE, ("x", 14))
    # Abdome cristalizado.
    m.on("tail", 0, 5, 9, 11, 8, 10, SPIDER).on("tail", 0, 4.4, 9, 8, 9.4, 8, SPIDER)
    for x, y, z, w, tall, turn in ((0, 12, 8, 3.4, 8, ("x", 20)), (-3, 11.6, 10, 2.6, 6, ("z", 24)), (3, 11.6, 10, 2.6, 6, ("z", -24)), (0, 11, 13, 2.6, 5.4, ("x", 40)),
                                   (-4.6, 9.4, 7, 2, 4.6, ("z", 50)), (4.6, 9.4, 7, 2, 4.6, ("z", -50))):
        m.on("tail", x, y, z, w, tall, w, ICE_GLOW if w == 3.4 else ICE, turn)
    for name, angle in zip(m.legs, (28, 9, -9, -28)):
        # Cada pata sobe até o joelho e desce em uma lâmina de gelo.
        fan = math.tan(math.radians(angle))
        m.leg(name, 2.6, 7.4, -fan * 2.6, 6.4, 1.7, 1.7, SPIDER, ("z", -32)).leg(name, 5.6, 9, -fan * 5.6, 2.2, 2.2, 2.2, ICE)
        m.leg(name, 7, 4.4, -fan * 7, 1.6, 6.6, 1.6, SPIDER, ("z", -24)).leg(name, 8.8, 0, -fan * 8.8, 1.1, 5.6, 1.1, ICE, ("z", -12))
    return m


CREATURES = {f.__name__: f for f in (moose, penguin, giant_hare, musk_ox, ice_wolf, cave_bear, snow_troll, frozen_zombie, ice_spider)}


# Animações

def amble(side):
    """Passo de bicho pesado: pares na diagonal, com a cabeça balançando pouco."""
    turn = side * 22
    return {**CROUCH, "rightFront": (turn, 0, 0), "leftFront": (-turn, 0, 0), "rightBack": (-turn, 0, 0), "leftBack": (turn, 0, 0),
            "body": (0, 0, side * 1.5), "head": (0, 0, side * -1.5), "tail": (0, side * 10, 0)}


# Os golpes de mordida, bote e morte são os mesmos dos bichos das dungeons.
WILD_BEAST = {**{name: BEAST[name] for name in ("bite", "leap", "death")},
    "idle": animation({0: CROUCH, 30: {"body": (0.6, 0, 0), "head": (3, 5, 0), "tail": (0, 14, 0)}, 45: {"head": (3, -6, 0), "jaw": (10, 0, 0)}, 70: CROUCH}, loop=True),
    "walk": animation({0: amble(1), 6: {"root.pos": (0, 0.5, 0), "head": (3, 0, 0)}, 12: amble(-1), 18: {"root.pos": (0, 0.5, 0), "head": (3, 0, 0)}, 24: amble(1)}, loop=True),
    "run": animation({0: {**CROUCH, "rightFront": (48, 0, 0), "leftFront": (40, 0, 0), "rightBack": (-44, 0, 0), "leftBack": (-36, 0, 0), "body": (5, 0, 0)},
                      4: {"root.pos": (0, 2, 0)}, 7: {"rightFront": (-46, 0, 0), "leftFront": (-54, 0, 0), "rightBack": (40, 0, 0), "leftBack": (48, 0, 0), "body": (-5, 0, 0), "head": (6, 0, 0), "root.pos": O},
                      14: {**CROUCH, "rightFront": (48, 0, 0), "leftFront": (40, 0, 0), "rightBack": (-44, 0, 0), "leftBack": (-36, 0, 0), "body": (5, 0, 0)}}, loop=True),
    "charge": animation({0: CROUCH, 5: {"head": (34, 0, 0), "root.pos": (0, -1, 3), "rightFront": (-30, 0, 0), "body": (3, 0, 0)}, 8: {"rightFront": (22, 0, 0)},
                         12: {"head": (42, 0, 0), "root.pos": O, "rightFront": (46, 0, 0), "leftFront": (38, 0, 0), "rightBack": (-42, 0, 0), "leftBack": (-34, 0, 0)},
                         17: {"rightFront": (-44, 0, 0), "leftFront": (-50, 0, 0), "rightBack": (40, 0, 0), "leftBack": (46, 0, 0), "head": (40, 0, 0)},
                         22: {"rightFront": (30, 0, 0), "leftFront": (24, 0, 0), "rightBack": (-24, 0, 0), "leftBack": (-18, 0, 0), "head": (-14, 0, 0), "body": (-4, 0, 0)}, 30: CROUCH}),  # 10 a 22
    "swipe": animation({0: CROUCH, 7: {"body": (-16, 14, 0), "head": (6, -10, 0), "jaw": (30, 0, 0), "rightFront": (-100, 0, 26), "leftFront": (10, 0, 0), "root.pos": (0, 1, 2)},
                        10: {"body": (6, -14, 0), "head": (0, 12, 0), "rightFront": (-40, 0, -30), "root.pos": (0, 0, -3)}, 13: {"body": (6, -16, 0), "rightFront": (-30, 0, -34)}, 20: CROUCH}),  # 10
}

HOP = {
    "idle": animation({0: CROUCH, 20: {"head": (4, 8, 0), "body": (1, 0, 0)}, 34: {"head": (-8, -10, 0), "tail": (0, 14, 0)}, 50: CROUCH}, loop=True),
    "walk": animation({0: CROUCH, 3: {"body": (6, 0, 0), "root.pos": (0, -1, 0), "rightBack": (-14, 0, 0), "leftBack": (-14, 0, 0)},
                       7: {"root.pos": (0, 5, 0), "body": (-14, 0, 0), "head": (10, 0, 0), "rightBack": (62, 0, 0), "leftBack": (62, 0, 0), "rightFront": (-50, 0, 0), "leftFront": (-50, 0, 0)},
                       11: {"root.pos": (0, 2, 0), "body": (10, 0, 0), "head": (-8, 0, 0), "rightFront": (-20, 0, 0), "leftFront": (-20, 0, 0), "rightBack": (-30, 0, 0), "leftBack": (-30, 0, 0)}, 14: CROUCH}, loop=True),
    "death": BEAST["death"],
}

STILL = {part: O for part in ("root", "root.pos", "body", "head", "jaw", "tail", "rightWing", "leftWing", "rightLeg", "leftLeg")}


def waddle(side):
    return {**STILL, "root": (0, 0, side * 9), "head": (0, 0, side * -7), "rightLeg": (side * 26, 0, 0), "leftLeg": (side * -26, 0, 0), "rightWing": (0, 0, 24), "leftWing": (0, 0, -24)}


def paddle(angle):
    # De barriga para baixo: o corpo inteiro deita e as nadadeiras remam.
    return {**STILL, "root": (84, 0, 0), "root.pos": (0, 4, 5), "head": (-66, 0, 0), "rightWing": (0, 0, angle), "leftWing": (0, 0, -angle), "rightLeg": (60, 0, 0), "leftLeg": (60, 0, 0)}


WADDLE = {
    "idle": animation({0: STILL, 18: {"head": (6, 14, 0), "rightWing": (0, 0, 8), "leftWing": (0, 0, -8)}, 30: {"head": (-18, -8, 0), "jaw": (22, 0, 0), "rightWing": (0, 0, 46), "leftWing": (0, 0, -46)},
                       36: {"rightWing": (0, 0, 14), "leftWing": (0, 0, -14)}, 42: {"rightWing": (0, 0, 46), "leftWing": (0, 0, -46), "jaw": O}, 60: STILL}, loop=True),
    "walk": animation({0: waddle(1), 7: waddle(-1), 14: waddle(1)}, loop=True),
    "swim": animation({0: paddle(20), 6: paddle(74), 14: paddle(20)}, loop=True),
    "death": animation({0: STILL, 14: {"root": (-86, 0, 0), "root.pos": (0, 3, 0), "rightWing": (0, 0, 70), "leftWing": (0, 0, -70)}}, hold=True),
}

SPIDER_LEGS = [side + name for name in Spider.PAIRS for side in ("right", "left")]
PERCH = {part: O for part in ("root", "root.pos", "body", "head", "jaw", "tail", *SPIDER_LEGS)}


def scuttle(side):
    pose = dict(PERCH)
    for i, name in enumerate(Spider.PAIRS):
        for x, word in ((-1, "right"), (1, "left")):
            forward = side * x * (1 if i % 2 else -1)
            # A pata que vai para a frente sai do chão.
            pose[word + name] = (0, forward * 20, x * (10 if forward > 0 else 0))
    return pose


def raised(angle):
    return {"rightFront": (0, 0, -angle), "leftFront": (0, 0, angle)}


SCUTTLE = {
    "idle": animation({0: PERCH, 24: {"root.pos": (0, -0.7, 0), "tail": (5, 0, 0), "jaw": (12, 0, 0)}, 48: PERCH}, loop=True),
    "walk": animation({0: scuttle(1), 5: scuttle(-1), 10: scuttle(1)}, loop=True),
    "bite": animation({0: PERCH, 5: {"root.pos": (0, 1, 3), "body": (-16, 0, 0), "jaw": (-34, 0, 0), **raised(46)}, 8: {"root.pos": (0, 0, -5), "body": (10, 0, 0), "jaw": (20, 0, 0), **raised(-8)},
                       11: {"root.pos": (0, 0, -4)}, 16: PERCH}),  # 8
    "leap": animation({0: PERCH, 8: {"root.pos": (0, -2.4, 2), "body": (-8, 0, 0)}, 12: {"root.pos": O, "body": (-18, 0, 0), "jaw": (-34, 0, 0), **raised(50)}, 19: {"body": (12, 0, 0)}, 28: PERCH}),  # 10
    "spit": animation({0: PERCH, 9: {"root.pos": (0, 2, 2), "body": (-20, 0, 0), "tail": (46, 0, 0), **raised(40)}, 12: {"root.pos": (0, 0, -2), "body": (8, 0, 0), "tail": (64, 0, 0)}, 22: PERCH}),  # 12
    "death": animation({0: PERCH, 14: {"root": (0, 0, 180), "root.pos": (0, 9, 0), **{leg: (0, 0, 40 if leg.startswith("left") else -40) for leg in SPIDER_LEGS}}}, hold=True),
}

if __name__ == "__main__":
    # Cada país depois de Nevária fica em um arquivo próprio.
    countries = (bichos_trovalia, bichos_solaria, bichos_umbralia)
    # Estelária
    countries += (bichos_estelaria, bichos_cindaria)
    creatures = {**CREATURES, **{name: build for country in countries for name, build in country.CREATURES.items()}}
    moves = {"beast": WILD_BEAST, "hare": HOP, "penguin": WADDLE, "spider": SCUTTLE, **{name: table for country in countries for name, table in country.ANIMATIONS.items()}}
    for name, build in creatures.items():
        model = build()
        # O GeckoLib espelha o x do arquivo; sem isto, os giros em y e z sairiam ao contrário do que está desenhado aqui.
        for box in model.boxes:
            if box.rotation and box.rotation[0] != "x":
                box.rotation = (box.rotation[0], -box.rotation[1])
        model.write_geo(f"entity/{name}", model.bones)
        save_json({"parent": "minecraft:item/template_spawn_egg"}, f"models/item/{name}_spawn_egg.json")
    for name, table in moves.items():
        save_json({"format_version": "1.8.0", "animations": table}, f"animations/wild_{name}.animation.json")
