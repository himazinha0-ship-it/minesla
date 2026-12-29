#!/usr/bin/env python3
"""Gera os bosses (modelo, textura e animações) e as armas que eles usam e soltam. Os das missões vêm de ``chefes_missao.py``; o da pesca, de ``almirante.py``.

Uso: python3 tools/gerar_chefes.py. Os bosses de pé têm os mesmos ossos, então dividem as animações de
``animations/boss.animation.json``. A Serpente é uma fileira de segmentos posicionados pelo jogo.
Medidas em pixels (16 = 1 bloco), de frente para -z.
"""
import math

import almirante
import chefes_missao
import dragao_vazio
from conteudo import BONE, BY_ID, DARK, GOLD, LEATHER, SCHOOLS, SILVER
from corpo_chefe import C, PUPIL, Rig, skull
from modelagem import Material, Model, held_display, ramp, save_json

GRAVE = Material("grave", ramp("#1e2226", "#363c40", "#565e60", "#7c8682", "#a8b2a8"), "rock", veins="#4cf0a0")
SOUL = Material("soul", ramp("#0f8a5a", "#38e08c", "#98ffc4", "#effff4"), "glow", glow=True)
SHROUD = Material("shroud", ramp("#0c1414", "#182424", "#263838", "#3a5250", "#5a7670"), "cloth")
ROBE = Material("robe", ramp("#160c30", "#26164e", "#3c2474", "#5a3a9c", "#8260c4"), "cloth")
ROBE_LIGHT = Material("robe_light", ramp("#3a2a5e", "#5c4690", "#846cc0", "#b09ce4", "#dcd0ff"), "cloth")
ARCANE = Material("arcane", ramp("#5a2ce0", "#9a6cff", "#ccb0ff", "#ffffff"), "glow", glow=True)
MAGMA = Material("magma", ramp("#140c0c", "#2a1c1a", "#44302c", "#64483e", "#8a6854"), "lava", veins="#ff7a18")
BASALT = Material("basalt", ramp("#121114", "#232126", "#38353c", "#524e58", "#716c78"), "rock")
LAVA = Material("lava", ramp("#c83806", "#ff7414", "#ffb63a", "#fff4b4"), "glow", glow=True)
ASH = Material("ash", ramp("#2c2a2c", "#4c484a", "#706a6c", "#9a9294", "#c8c0c0"), "cloth")
CRIMSON = Material("crimson", ramp("#22060a", "#430c12", "#6c141c", "#9a242a", "#cc4a44"), "cloth")
SKIN = Material("ash_skin", ramp("#4a4244", "#6c6062", "#948486", "#bcaaaa", "#ddcfcc"), "bone")
VOID = Material("void_plate", ramp("#07040e", "#140c24", "#26183e", "#40295f", "#664490"), "metal")
VOID_GLOW = Material("void_glow", ramp("#7a14c0", "#c04cff", "#e8a4ff", "#ffffff"), "glow", glow=True)
STAR_SKIN = Material("star_skin", ramp("#0a1030", "#141e52", "#24347c", "#3c52a8", "#6880d0"), "rock", veins="#a8d0ff")
STAR = Material("star", ramp("#5a90ff", "#a0ccff", "#e0f4ff", "#ffffff"), "glow", glow=True)
IVORY = Material("ivory", ramp("#5c5878", "#918cb0", "#c4c0dc", "#e8e6f4", "#ffffff"), "bone")
EYE = Material("eye", ramp("#8a7c8c", "#c8bcc8", "#ece4ec", "#ffffff"), "bone")
RED = BY_ID["sangrite"].glow


# Armas. Empunhadura perto de y = 2, ponta para cima.

def kings_ruin():
    m = Model()
    m.center(C, -14, C, 2, 13, 2, LEATHER)
    m.center(C, -16, C, 3.4, 2.6, 3.4, GRAVE).center(C, -15.4, C, 1.6, 1.6, 3.8, SOUL, ("z", 45))
    # Guarda em forma de coroa.
    m.center(C, -2, C, 15, 3, 4, GRAVE).center(C, -1, C, 16, 1, 4.6, GOLD)
    for x in (-7, -3.6, 0, 3.6, 7):
        m.center(C + x, 1, C, 1.4, 2.6 if x else 3.6, 3, GOLD)
    m.center(C, -1.8, C, 2.6, 2.6, 5, SOUL, ("z", 45))
    # Lâmina: lajes de lápide quebradas nas bordas, com runas acesas.
    for i in range(6):
        y, wide = 1.4 + i * 4.6, 10.5 - i * 0.55
        m.center(C + (0.35 if i % 2 else -0.35), y, C, wide, 4.8, 2.2, GRAVE)
        m.center(C, y + 1.2, C, 2, 2, 2.6, SOUL, ("z", 45) if i % 2 else None)
        side = -1 if i % 2 else 1
        m.center(C + side * wide / 2, y + 1, C, 2, 2.4, 1.6, BONE, ("z", 45))
    m.center(C, 28.4, C, 6, 2, 2, GRAVE).center(C, 28.2, C, 4, 3.6, 1.8, GRAVE, ("z", 45))
    return m, dict(scale=1.55, first=0.5, grip=-8)


def archmage_eye():
    m = Model()
    m.center(C, -14, C, 1.7, 30, 1.7, DARK)
    for y in (-14.6, -6, 2, 11):
        m.center(C, y, C, 2.6, 1.4, 2.6, GOLD)
    m.center(C, 15, C, 5, 1.6, 5, GOLD)
    # Garras em volta do olho.
    for x in (-1, 1):
        m.box((C + x * 4, 16, C - 0.8), (C + x * 5.6, 24, C + 0.8), GOLD)
        m.box((C + x * 2.6, 15.4, C - 0.7), (C + x * 5.4, 17, C + 0.7), GOLD, ("z", 22.5 * x))
        m.box((C + x * 3.4, 23.6, C - 0.7), (C + x * 5, 27.6, C + 0.7), GOLD, ("z", 22.5 * x))
        m.box((C - 0.7, 17, C + x * 3.8), (C + 0.7, 24, C + x * 5), GOLD)
    m.center(C, 17, C, 6.4, 6.4, 6.4, EYE).center(C, 17.6, C, 7, 5.2, 5.2, EYE).center(C, 17.6, C, 5.2, 5.2, 7, EYE)
    for z in (-3.5, 3.5):
        m.center(C, 18.4, C + z, 3.4, 3.4, 0.7, ARCANE).center(C, 19, C + z, 1.4, 2.6, 1, PUPIL)
    # Uma gema de cada escola.
    for (x, z), school in zip(((-2.6, 0), (2.6, 0), (0, -2.6), (0, 2.6)), SCHOOLS):
        m.center(C + x, 13, C + z, 1.6, 1.6, 1.6, school.glow)
    m.center(C, 27.4, C, 1.6, 1.6, 1.6, ARCANE, ("z", 45))
    return m, dict(scale=1.15, first=0.55, grip=0)


def arcane_blade():
    m = Model()
    m.center(C, -4, C, 1.5, 8, 1.5, DARK).center(C, -5.4, C, 2.4, 1.6, 2.4, GOLD)
    m.center(C, 4, C, 7, 1.4, 1.8, GOLD)
    m.mirror_x((C - 5.4, 4.4, C - 0.6), (C - 3, 8, C + 0.6), GOLD, ("z", 22.5))
    m.center(C, 3.7, C, 2, 2, 2.4, ARCANE, ("z", 45))
    # Pedaços de energia soltos no ar.
    for i, (wide, y, tall) in enumerate(((3.4, 7, 5), (3, 12.8, 5), (2.6, 18.6, 4.4), (2, 23.8, 3.4))):
        m.center(C + (0.4 if i % 2 else -0.4), y, C, wide, tall, 0.8, ARCANE)
        m.center(C + (0.4 if i % 2 else -0.4), y + 0.6, C, wide * 0.4, tall - 1.2, 1.3, ROBE_LIGHT)
    m.center(C, 27.6, C, 1.6, 1.6, 0.7, ARCANE, ("z", 45))
    m.mirror_x((C - 4.6, 11, C - 0.3), (C - 3.4, 13.4, C + 0.3), ARCANE, ("z", 45))
    m.mirror_x((C - 4.2, 18, C - 0.3), (C - 3.2, 20, C + 0.3), ARCANE, ("z", 45))
    return m, dict(scale=1.05, first=0.6, grip=0)


def forge_heart():
    m = Model()
    m.center(C, -14, C, 2.2, 28, 2.2, BASALT)
    for y in (-15, -8, -2, 4, 10):
        m.center(C, y, C, 3.2, 1.6, 3.2, BY_ID["infernite"].accent)
    m.box((C - 9, 13, C - 5), (C + 9, 25, C + 5), MAGMA)
    m.box((C - 10.4, 14.4, C - 4), (C - 8.8, 23.6, C + 4), BASALT).box((C + 8.8, 14.4, C - 4), (C + 10.4, 23.6, C + 4), BASALT)
    # Coração exposto dos dois lados e fendas acesas.
    for z in (-5.3, 5.3):
        m.center(C, 16, C + z, 5, 5, 0.9, LAVA, ("z", 45))
        m.mirror_x((C - 7.4, 14.4, C + z - 0.4), (C - 5.6, 23.2, C + z + 0.4), LAVA, ("z", 22.5))
    m.box((C - 2, 12.6, C - 5.6), (C + 2, 13.6, C + 5.6), BY_ID["infernite"].accent)
    m.box((C - 2, 24.6, C - 5.4), (C + 2, 26, C + 5.4), BY_ID["infernite"].accent)
    for x, tall in ((-6, 3), (-3.4, 1.8), (3.6, 2.2), (6.4, 3.4)):
        m.center(C + x, 24.6, C + x / 4, 2, tall, 2, BASALT, ("z", 22.5 if x < 0 else -22.5))
    return m, dict(scale=1.45, first=0.42, grip=-6)


def ash_reaper():
    m = Model()
    m.center(C, -15, C, 1.6, 38, 1.6, BASALT)
    for y in (-16, -9, -1, 8):
        m.center(C, y, C, 2.6, 1.8, 2.6, CRIMSON)
    m.center(C, 20, C, 4, 6, 3, BASALT).center(C, 21.4, C, 2.4, 2.4, 3.6, LAVA, ("z", 45))
    m.center(C, 26, C, 1.4, 4, 1.4, BASALT)
    # Lâmina curva de brasa, com fio aceso embaixo.
    pieces = [(-6, 21.6, 7, 4, 0), (-11.4, 20.4, 6, 3.6, 22.5), (-15.4, 16.4, 5.4, 3, 45), (-17, 11.8, 4.6, 2, 45)]
    for x, y, long, tall, angle in pieces:
        m.center(C + x + 0.8, y, C, long, tall, 1.2, BASALT, ("z", angle) if angle else None)
        m.center(C + x + 0.8, y - 0.9, C, long, 1.4, 0.7, LAVA, ("z", angle) if angle else None,
                 (C + x + 0.8, y + tall / 2, C) if angle else None)
    m.center(C + 4, 22, C, 5, 2, 1, BASALT, ("z", 22.5)).center(C + 6.6, 23.4, C, 2, 2, 0.8, LAVA, ("z", 45))
    m.center(C + 1.4, 11, C, 0.4, 8, 2.4, CRIMSON)
    return m, dict(scale=1.2, first=0.5, grip=-3)


def ritual_dagger():
    m = Model()
    m.center(C, -3, C, 1.6, 6, 1.6, CRIMSON).center(C, -4.6, C, 2.6, 2, 2.6, GOLD).center(C, -4.5, C, 1.4, 1.4, 3, RED, ("z", 45))
    m.center(C, 3, C, 7, 1.4, 2, GOLD)
    m.mirror_x((C - 4.6, 1.2, C - 0.7), (C - 3.2, 4, C + 0.7), GOLD, ("z", -22.5))
    m.center(C, 2.7, C, 1.8, 1.8, 2.5, RED, ("z", 45))
    # Serrilha: dentes alternados em uma lâmina que curva para um lado.
    for i in range(6):
        x = 0.05 * i * i
        m.center(C + x, 4.4 + i * 2.1, C, 3 - i * 0.28, 2.3, 0.9, SILVER)
        m.center(C + x + (1.5 - i * 0.14), 4.8 + i * 2.1, C, 1.3, 1.3, 0.6, SILVER, ("z", 45))
        m.center(C + x - 0.3, 4.6 + i * 2.1, C, 0.7, 1.8, 1.2, RED)
    m.center(C + 1.9, 16.8, C, 1.2, 2.6, 0.7, SILVER, ("z", -22.5))
    return m, dict(scale=0.9, first=0.72, grip=0)


def horizon_spear():
    m = Model()
    m.center(C, -16, C, 1.5, 15, 1.5, VOID).center(C, 1.4, C, 1.5, 13, 1.5, VOID)
    m.center(C, -0.6, C, 0.8, 1.8, 0.8, VOID_GLOW)
    for y in (-15, -4, 3, 12):
        m.center(C, y, C, 2.6, 1.4, 2.6, VOID)
    m.center(C, -16, C, 1, 1.4, 1, VOID_GLOW, ("z", 45))
    # O horizonte: um aro partido em volta da lâmina.
    for x in (-1, 1):
        m.box((C + x * 5, 15, C - 0.6), (C + x * 6.4, 22, C + 0.6), VOID)
        m.box((C + x * 3, 12.8, C - 0.6), (C + x * 6, 14.4, C + 0.6), VOID, ("z", 22.5 * x))
        m.box((C + x * 3.4, 22.8, C - 0.6), (C + x * 6, 24.2, C + 0.6), VOID, ("z", -22.5 * x))
        m.box((C + x * 4.6, 16, C - 0.3), (C + x * 5, 21, C + 0.3), VOID_GLOW)
        m.box((C + x * 0.4, 16, C - 0.5), (C + x * 2.4, 25, C + 0.5), VOID)
        m.box((C + x * 0.4, 25.4, C - 0.4), (C + x * 1.8, 29, C + 0.4), VOID)
    m.center(C, 15, C, 0.8, 15, 0.5, VOID_GLOW).center(C, 29.6, C, 1.5, 1.5, 0.6, VOID_GLOW, ("z", 45))
    return m, dict(scale=1.25, first=0.6, grip=-2)


def void_fragment():
    m = Model()
    m.center(C, -5, C, 1.6, 8, 1.6, LEATHER).center(C, -6.6, C, 3, 2, 3, VOID).center(C, -6.4, C, 1.5, 1.5, 3.3, VOID_GLOW, ("z", 45))
    m.center(C, 3, C, 9, 1.8, 2.4, VOID)
    m.mirror_x((C - 6, 2.4, C - 0.9), (C - 4, 6, C + 0.9), VOID, ("z", 22.5))
    m.center(C, 2.9, C, 2, 2, 2.8, VOID_GLOW, ("z", 45))
    m.center(C, 4.8, C, 4.4, 7, 1.2, VOID).center(C, 4.8, C, 1, 7.6, 1.6, VOID_GLOW)
    m.center(C - 1.2, 11.4, C, 1.8, 2.4, 1.1, VOID, ("z", 22.5)).center(C + 1.4, 11.2, C, 1.4, 1.4, 1, VOID, ("z", 45))
    # Cacos soltos e a ponta flutuando acima deles.
    for x, y, size in ((-1.8, 14.6, 1.4), (1.6, 15.6, 1.7), (-0.4, 17.2, 1.1), (2.6, 13, 0.9), (-2.9, 17.6, 0.8)):
        m.center(C + x, y, C + x / 5, size, size, 0.8, VOID_GLOW if size < 1.2 else VOID, ("z", 45))
    m.center(C, 20, C, 4, 6, 1.1, VOID).center(C, 19.6, C, 1, 7, 1.5, VOID_GLOW)
    m.center(C, 25, C, 2.7, 2.7, 1, VOID, ("z", 45))
    return m, dict(scale=1.2, first=0.65, grip=-1)


def astral_fang():
    m = Model()
    m.center(C, -3, C, 1.8, 6, 1.8, STAR_SKIN).center(C, -4.4, C, 2.4, 1.6, 2.4, GOLD).center(C, -4.4, C, 1.2, 1.2, 2.8, STAR, ("z", 45))
    m.center(C, 2.8, C, 4.6, 2, 3, STAR_SKIN)
    m.center(C - 2.8, 3.4, C, 2, 1.2, 1.4, STAR_SKIN, ("z", 22.5)).center(C + 2.8, 3.4, C, 2, 1.2, 1.4, STAR_SKIN, ("z", -22.5))
    for i in range(6):
        x = 0.11 * i * i
        width = 3.4 - i * 0.48
        m.center(C + x, 4.6 + i * 2.4, C, width, 2.7, width * 0.62, IVORY, ("z", -22.5) if i >= 4 else None)
        if i < 5:
            m.center(C + x - width * 0.3, 5 + i * 2.4, C, 0.6, 2, width * 0.72, STAR)
    return m, dict(scale=0.95, first=0.72, grip=0)


WEAPONS = {f.__name__: f for f in (kings_ruin, archmage_eye, arcane_blade, forge_heart, ash_reaper, ritual_dagger,
                                   horizon_spear, void_fragment, astral_fang)}


# Bosses

def tomb_king():
    r = Rig(leg=26, torso=26, shoulder=14, arm=28, hip=6)
    top = r.top
    # Pernas de osso com grevas.
    r.limb(6, 12, 27, 5, BONE, "Leg")
    r.limb(6, 15, 24, 7.4, GRAVE, "Leg", 7)
    r.limb(6, 0, 13, 4.6, BONE, "Shin")
    r.limb(6, 2, 11, 7, GRAVE, "Shin")
    r.both((-10, 0, -7), (-2, 3.4, 4.4), GRAVE, "Shin")
    r.both((-8.6, 10.6, -5), (-3.4, 15, -3), GOLD, "Shin")
    # Quadril, coluna, costelas e couraça partida.
    r.on("body", 0, 25, 0, 16, 4, 9, GRAVE).on("body", 0, 24, -4.6, 5, 5, 1, SOUL, ("z", 45))
    for x in (-6, 0, 6):
        r.on("body", x, 15, -4.8, 5.4, 11, 0.8, SHROUD)
        r.on("body", x, 15, 4.8, 5.4, 11, 0.8, SHROUD)
    r.on("body", 0, 28, 1.5, 4, 10, 4, BONE)
    for y in (31, 34.2, 37.4):
        r.on("body", 0, y, 0, 15, 1.8, 9, BONE)
    r.on("body", 0, 32, 0, 5, 6, 5, SOUL)
    r.on("body", 0, 41, 0, 23, 10, 12, GRAVE).on("body", 0, 43, -6.4, 4.6, 4.6, 1.2, SOUL, ("z", 45))
    r.pair((-10.6, 42, -7), (-3.6, 49, -5.8), GOLD, "body")
    r.on("body", 0, 50, 0, 14, 3, 9, GOLD)
    # Ombreiras como lápides.
    r.both((-21, top - 5, -6), (-9.6, top + 2, 6), GRAVE, "Arm")
    r.both((-19, top + 1, -4), (-12, top + 7, 4), GRAVE, "Arm", ("z", 22.5))
    r.both((-22, top - 6, -6.6), (-10, top - 4, 6.6), GOLD, "Arm")
    r.both((-17.6, top - 2.6, -6.8), (-14, top + 1, -5.6), SOUL, "Arm")
    r.limb(14, r.elbow, r.arm_top, 4.6, BONE, "Arm")
    r.limb(14, r.hand + 1, r.elbow + 1, 4, BONE, "Fore")
    r.limb(14, r.hand + 3, r.elbow - 1, 7.4, GRAVE, "Fore")
    r.limb(14, r.elbow - 2, r.elbow, 8.2, GOLD, "Fore")
    r.limb(14, r.hand - 2.4, r.hand + 3, 5.4, BONE, "Hand")
    # Cabeça e coroa quebrada.
    skull(r, top + 1, 11, SOUL)
    y = top + 11
    r.on("head", 0, y, 0, 12.4, 2.4, 12.4, GOLD)
    for x, z, tall in ((-5.4, -5.4, 5), (0, -5.6, 7), (5.4, -5.4, 3), (-5.4, 5.4, 4), (5.4, 5.4, 6), (0, 5.6, 5), (-5.6, 0, 6), (5.6, 0, 2.4)):
        r.on("head", x, y + 2, z, 2, tall, 2, GOLD)
    r.on("head", 0, y + 0.2, -6.2, 2.2, 2.2, 1, SOUL, ("z", 45))
    # Manto rasgado.
    r.on("cape", 0, top - 4, 7, 24, 4, 3, SHROUD)
    for i, x in enumerate(range(-10, 11, 4)):
        low = 8 + (i * 5) % 9
        r.on("cape", x, low, 7.4 + (i % 2) * 0.6, 4.2, top - 2 - low, 1, SHROUD)
    return r


def corrupted_archmage():
    r = Rig(leg=20, torso=22, shoulder=9, arm=22, hip=3.5)
    top = r.top
    # Flutua: em vez de pernas, um manto que se desfaz.
    for x in (-1, 1):
        side = "rightLeg" if x < 0 else "leftLeg"
        r.on(side, x * 3.5, 6, 0, 8, 15, 11, ROBE)
        for i, z in enumerate((-4.6, 0, 4.6)):
            r.on(side, x * (3 + i % 2 * 2.4), 1.5 - (i * 1.7) % 4, z, 3.6, 8, 3, ROBE)
    r.on("body", 0, 18, 0, 13, 6, 9.6, ROBE).on("body", 0, 24, 0, 11, 9, 7.6, ROBE_LIGHT)
    r.on("body", 0, 22, 0, 14, 2, 10.4, GOLD).on("body", 0, 21.4, -5.2, 3, 3, 1.2, ARCANE, ("z", 45))
    r.on("body", 0, 31, 0, 15, 10, 8.6, ROBE).on("body", 0, 20, -5, 4, 20, 0.8, GOLD).on("body", 0, 20.4, -5.3, 2.6, 19, 0.6, ROBE_LIGHT)
    # A corrupção abriu um buraco no peito.
    r.on("body", 0, 33, -5, 5.4, 5.4, 1.6, PUPIL, ("z", 45)).on("body", 0, 34.2, -5.5, 3, 3, 1.4, ARCANE, ("z", 45))
    for x, y in ((-4.4, 38), (4.8, 37), (-5.2, 32), (4.6, 30.4)):
        r.on("body", x, y, -4.6, 1.6, 3, 1, ARCANE, ("z", 22.5 if x > 0 else -22.5))
    r.on("body", 0, 40.4, 1, 18, 3, 10, GOLD)
    r.pair((-13, 40, -4.6), (-6, 46, 6), ROBE_LIGHT, "body", ("z", 22.5))
    r.on("body", 0, 41, 5, 14, 10, 1.6, ROBE).on("body", 0, 42, 4.2, 11, 8, 0.8, GOLD)
    r.limb(9, r.elbow - 1, r.arm_top + 1, 5, ROBE, "Arm")
    r.limb(9, r.hand + 1, r.elbow + 1, 6.4, ROBE, "Fore", 7)
    r.both((-13, r.hand - 3, -3), (-5, r.hand + 3, 5.6), ROBE, "Fore")
    r.limb(9, r.hand + 2.6, r.hand + 4, 7.4, GOLD, "Fore", 8)
    r.limb(9, r.hand - 2.6, r.hand + 1.4, 3, SKIN, "Hand")
    # Rosto sombrio sob o capuz, com um olho só.
    r.on("head", 0, top, 0, 9, 9, 9, DARK).on("head", 0, top + 3, -4.8, 4.4, 4.4, 0.8, EYE).on("head", 0, top + 3.7, -5.1, 3, 3, 0.8, ARCANE)
    r.on("head", 0, top + 3.8, -5.4, 1, 2.8, 0.8, PUPIL)
    r.pair((-6, top - 1, -5.4), (-4, top + 10, 5.4), ROBE, "head")
    r.on("head", 0, top + 8.6, 0, 12, 3, 11, ROBE).on("head", 0, top - 1, 5, 12, 11, 1.6, ROBE)
    # Chapéu alto e torto.
    r.on("head", 0, top + 11, 0, 20, 1.4, 20, ROBE).on("head", 0, top + 12, 0, 11.6, 2, 11.6, GOLD)
    r.on("head", 0, top + 13, 0.4, 10.4, 5, 10.4, ROBE).on("head", 0.6, top + 17.6, 1.6, 7.6, 5, 7.6, ROBE, ("x", -22.5))
    r.on("head", 1.4, top + 21.4, 4.2, 4.6, 5, 4.6, ROBE, ("x", -22.5)).on("head", 2, top + 25, 7.4, 2.4, 4, 2.4, ARCANE, ("x", -45))
    r.on("head", 0, top + 11.8, -5.9, 3, 3, 1, ARCANE, ("z", 45))
    for x in (-6, -2, 2, 6):
        r.on("cape", x, 6 + abs(x), 5.6, 4.2, top - 8 - abs(x), 1, ROBE)
    r.on("cape", 0, top - 6, 5.8, 17, 5, 1.6, ROBE_LIGHT)
    return r


def magma_colossus():
    r = Rig(leg=26, torso=34, shoulder=23, arm=42, hip=9)
    top = r.top
    r.limb(9, 12, 28, 12, BASALT, "Leg")
    r.limb(9, 14, 24, 14, MAGMA, "Leg", 13)
    r.limb(9, 0, 13, 14, MAGMA, "Shin", 15)
    r.both((-18, 0, -10), (-1, 5, 8), BASALT, "Shin")
    r.both((-13, 6, -8.4), (-6, 10, -7), LAVA, "Shin", ("z", 22.5))
    r.on("body", 0, 24, 0, 28, 10, 18, BASALT).on("body", 0, 33, 0, 32, 8, 21, MAGMA)
    r.on("body", 0, 40, 0, 42, 20, 26, MAGMA).on("body", 0, 57, 2, 34, 6, 22, BASALT)
    # A fornalha no peito.
    r.on("body", 0, 40, -13.6, 18, 14, 2, BASALT).on("body", 0, 42, -14.4, 13, 10, 1.6, LAVA)
    for x in (-4.6, 0, 4.6):
        r.on("body", x, 41, -15.4, 1.6, 12, 1.4, BASALT)
    r.pair((-20, 36, -12), (-11, 46, -10), BASALT, "body", ("z", 22.5))
    r.pair((-17, 34.4, -11), (-15, 41, -9.8), LAVA, "body", ("z", 22.5))
    # Costas com chaminés.
    for x, tall in ((-12, 14), (0, 9), (12, 18)):
        r.on("body", x, 56, 11, 7, tall, 7, BASALT).on("body", x, 56 + tall, 11, 5, 0.8, 5, LAVA)
        r.on("body", x, 56 + tall - 3, 11, 8.4, 2, 8.4, DARK)
    r.both((-36, top - 12, -11), (-18, top + 5, 11), MAGMA, "Arm")
    r.both((-34, top + 3, -8), (-22, top + 9, 6), BASALT, "Arm", ("z", 22.5))
    r.both((-31, top - 6, -12), (-25, top, -10.6), LAVA, "Arm", ("z", 45))
    r.limb(25, r.elbow - 2, r.arm_top, 11, BASALT, "Arm")
    r.limb(25, r.hand + 2, r.elbow + 2, 17, MAGMA, "Fore")
    r.limb(25, r.elbow - 3, r.elbow + 1, 18.4, BASALT, "Fore")
    r.both((-28, r.hand + 6, -9.6), (-22, r.hand + 14, -8), LAVA, "Fore", ("z", 22.5))
    r.limb(25, r.hand - 8, r.hand + 3, 14, BASALT, "Hand")
    for z in (-4.4, 0, 4.4):
        r.both((-19.4, r.hand - 9, z - 1.8), (-15.6, r.hand - 2, z + 1.8), MAGMA, "Hand")
    # Cabeça pequena, afundada nos ombros.
    r.on("head", 0, top - 4, -8, 16, 13, 14, BASALT).on("head", 0, top - 6, -9, 13, 5, 13, MAGMA)
    r.pair((-6, top + 2, -15.6), (-2, top + 4.6, -14.6), LAVA, "head")
    r.on("head", 0, top + 4.4, -14.6, 15, 3, 3, BASALT).on("head", 0, top - 3, -15.4, 8, 2, 1, LAVA)
    r.pair((-11, top + 4, -10), (-7, top + 14, -6), BASALT, "head", ("z", 22.5))
    r.pair((-13.6, top + 11, -9.4), (-11.4, top + 17, -6.8), LAVA, "head", ("z", 22.5))
    return r


def ash_priestess():
    r = Rig(leg=27, torso=20, shoulder=8.4, arm=22, hip=3.6)
    top = r.top
    r.limb(3.6, 12, 28, 5, SKIN, "Leg")
    r.limb(3.6, 0, 13, 4.4, SKIN, "Shin")
    r.limb(3.6, 1, 10, 5.4, GOLD, "Shin")
    r.both((-6.4, 0, -5), (-1, 2.4, 2.6), BASALT, "Shin")
    # Saia aberta na frente, em camadas de cinza e carmim.
    for i, (x, z, w, d) in enumerate(((-7, 0, 1.4, 9), (7, 0, 1.4, 9), (0, 5.4, 14, 1.4), (-4.8, -4.8, 5, 1.4), (4.8, -4.8, 5, 1.4))):
        r.on("body", x, 6, z, w, 21, d, CRIMSON).on("body", x * 1.12, 12, z * 1.12, w, 15, d * 0.8, ASH)
    r.on("body", 0, 25, 0, 14.6, 3, 10.6, GOLD).on("body", 0, 24.4, -5.6, 3, 3, 1.2, LAVA, ("z", 45))
    r.on("body", 0, 27.4, 0, 9, 8, 6, SKIN).on("body", 0, 27, 0, 9.6, 5, 6.6, CRIMSON)
    r.on("body", 0, 35, 0, 13, 10.6, 7.6, CRIMSON).on("body", 0, 36, -4.2, 6, 8, 1, ASH).on("body", 0, 38.6, -4.6, 2.6, 2.6, 1.2, LAVA, ("z", 45))
    r.on("body", 0, 44.6, 0, 14, 2, 8.4, GOLD)
    r.both((-14.6, top - 4, -4.4), (-5.4, top + 1, 4.4), GOLD, "Arm", ("z", 22.5))
    r.both((-17, top - 6, -3.4), (-12, top - 2.6, 3.4), CRIMSON, "Arm", ("z", 22.5))
    r.limb(8.4, r.elbow - 1, r.arm_top, 4, SKIN, "Arm")
    r.limb(8.4, r.hand, r.elbow + 1, 3.6, SKIN, "Fore")
    r.limb(8.4, r.hand + 2, r.elbow - 2, 5, GOLD, "Fore")
    r.both((-9, r.hand - 2, 1), (-7.8, r.elbow, 7), CRIMSON, "Fore")
    r.limb(8.4, r.hand - 2.4, r.hand + 1, 3.6, BASALT, "Hand")
    # Rosto coberto por um véu e auréola de brasas.
    r.on("head", 0, top, 0, 8, 9, 8, SKIN).on("head", 0, top + 3.6, -4.4, 8.4, 5, 0.8, CRIMSON)
    r.on("head", 0, top + 4.2, -4.9, 5, 1, 0.6, LAVA)
    r.on("head", 0, top + 7.6, 0, 9.4, 2.4, 9.4, ASH).on("head", 0, top - 6, 4.6, 9, 15, 1.4, ASH)
    r.pair((-5.2, top - 5, -3.6), (-4, top + 8, 4.6), ASH, "head")
    for i in range(12):
        angle = i * math.tau / 12
        x, y = math.cos(angle) * 11, top + 7 + math.sin(angle) * 11
        r.on("head", x, y - 1.3, 6, 2.6, 2.6, 1.6, GOLD if i % 2 else LAVA, ("z", 45))
        if i % 2 == 0 and y > top + 2:
            r.on("head", x * 1.35, top + 7 + math.sin(angle) * 15 - 1, 6, 1.4, 2.4, 1, LAVA, ("z", 45))
    for x in (-5, 0, 5):
        r.on("cape", x, 5 + abs(x) * 0.6, 6, 5.2, top - 7 - abs(x) * 0.6, 1, ASH)
    return r


def void_guardian():
    r = Rig(leg=30, torso=26, shoulder=14, arm=30, hip=6)
    top = r.top
    r.limb(6, 14, 31, 7, DARK, "Leg")
    r.both((-11.4, 17, -5.6), (-2, 29, 5), VOID, "Leg")
    r.limb(6, 0, 15, 6.4, DARK, "Shin")
    r.both((-10.4, 2, -5.4), (-1.6, 13, 4.6), VOID, "Shin")
    r.both((-10.6, 0, -8.4), (-1.4, 3.6, 4.8), VOID, "Shin")
    r.both((-8.4, 12, -7), (-3.6, 18, -4.6), VOID, "Shin", ("z", 45))
    r.both((-6.6, 4, -5.9), (-5.4, 11, -5), VOID_GLOW, "Shin")
    r.on("body", 0, 28, 0, 18, 5, 11, VOID).on("body", 0, 20, -5.6, 7, 11, 1.4, VOID).on("body", 0, 22, -6, 1.2, 8, 1.2, VOID_GLOW)
    r.on("body", 0, 32.6, 0, 11, 8, 8, DARK)
    # O peito é oco: as placas flutuam em volta de um núcleo.
    r.on("body", 0, 41, 0, 7, 7, 7, VOID_GLOW).on("body", 0, 42.4, 0, 4.4, 4.4, 8.4, PUPIL, ("z", 45))
    r.pair((-13.6, 38, -7), (-5, 52, 7), VOID, "body")
    r.on("body", 0, 50, 0, 25, 5, 13, VOID).on("body", 0, 38, 5.4, 16, 13, 2.4, VOID)
    r.pair((-9, 38.6, -8.2), (-4.2, 50, -6.6), VOID, "body", ("z", 22.5))
    r.pair((-13.9, 44, -7.4), (-12, 45.4, 7.4), VOID_GLOW, "body")
    r.both((-24, top - 6, -7), (-10.6, top + 1, 7), VOID, "Arm")
    r.both((-25, top, -5.6), (-16, top + 4, 5.6), VOID, "Arm", ("z", -22.5))
    r.both((-28, top + 1, -2), (-23, top + 11, 2), VOID, "Arm", ("z", 22.5))
    r.both((-22, top - 3.6, -7.5), (-14, top - 2.2, -6.6), VOID_GLOW, "Arm")
    r.limb(14, r.elbow, r.arm_top, 5.6, DARK, "Arm")
    # O antebraço não toca o braço.
    r.limb(14, r.elbow - 0.6, r.elbow + 0.6, 2.6, VOID_GLOW, "Fore")
    r.limb(14, r.hand + 2, r.elbow - 1.6, 8.4, VOID, "Fore")
    r.both((-20.4, r.hand + 4, -1.4), (-18, r.elbow + 3, 1.4), VOID, "Fore", ("z", 22.5))
    r.limb(14, r.hand - 3, r.hand + 2, 6, DARK, "Hand")
    # Elmo sem rosto, com chifres e uma fenda.
    r.on("head", 0, top + 0.6, 0, 10, 11, 10.6, VOID).on("head", 0, top + 1.4, -5.4, 1.6, 3, 1, VOID_GLOW)
    r.pair((-4.4, top + 6, -5.9), (-1.4, top + 7.4, -5), VOID_GLOW, "head", ("z", -22.5))
    r.on("head", 0, top + 11, 0.6, 3, 3, 11, VOID)
    r.pair((-9, top + 6, -2), (-4.6, top + 9.4, 2), VOID, "head", ("z", -22.5))
    r.pair((-12, top + 8, -1.6), (-8.6, top + 17, 1.6), VOID, "head", ("z", 22.5))
    r.pair((-14.4, top + 16, -1.1), (-12.2, top + 21, 1.1), VOID_GLOW, "head", ("z", 22.5))
    # Capa de cacos.
    for i in range(14):
        x, y = (i * 7) % 24 - 11.5, top - 8 - i * 3
        size = 5.4 - i * 0.2
        r.on("cape", x, y, 8 + (i % 3) * 0.7, size, size, 1, VOID_GLOW if i % 4 == 3 else VOID, ("z", 45))
    return r


SEGMENTS = 16


def astral_serpent():
    """Cada segmento é um osso com pivô na origem; o jogo leva cada um ao lugar em que a cabeça passou."""
    m = Model()
    bones = {"head": (None, (0, 0, 0)), "jaw": ("head", (0, -3, 5))}

    def on(bone, x, y, z, w, h, d, material, rotation=None, origin=None):
        m.center(x, y, z, w, h, d, material, rotation, origin, bone)

    on("head", 0, -4, 0, 20, 13, 24, STAR_SKIN)
    on("head", 0, -3, -16, 15, 9, 12, STAR_SKIN)
    on("head", 0, 5.4, -7, 13, 3, 24, IVORY)
    on("head", 0, 7, -2, 4, 4, 16, STAR, ("x", 22.5))
    on("jaw", 0, -7.4, -9, 13, 3.6, 24, STAR_SKIN)
    for x in (-1, 1):
        on("head", x * 9.4, 2, -5, 2.4, 4.4, 6, STAR)
        on("head", x * 10.2, 2.6, -5.6, 1.4, 3.2, 1.8, PUPIL)
        on("head", x * 5.6, -10, -20, 2.6, 8, 2.6, IVORY)
        on("head", x * 5.4, -13, -19.4, 1.6, 4, 1.6, IVORY, ("x", -22.5))
        on("head", x * 8, 6, 9, 4, 4, 15, IVORY, ("x", 22.5))
        on("head", x * 11, 9, 17, 3, 3, 13, IVORY, ("x", 22.5))
        on("head", x * 13, -3, 9, 1.6, 11, 12, STAR_SKIN, ("y", 22.5 * x))
        on("head", x * 14.4, -2, 12, 0.8, 8, 10, STAR, ("y", 22.5 * x))
        on("head", x * 4, 6.6, -19, 2, 2, 3, STAR)
        for z in (-19, -14, -9):
            on("jaw", x * 5.4, -4.4, z, 1.6, 2.6, 1.6, IVORY)
    for i in range(1, SEGMENTS + 1):
        bone = f"seg{i}"
        bones[bone] = (None, (0, 0, 0))
        size = 17 * (1 - 0.72 * (i / SEGMENTS) ** 1.5) + (2 if 2 <= i <= 6 else 0)
        on(bone, 0, -size / 2, 0, size, size, 15, STAR_SKIN)
        on(bone, 0, -size / 2 - 1, 0, size * 0.7, 2, 14, IVORY)
        on(bone, 0, size / 2 - 1, 1, size * 0.34, 3 + size * 0.22, 8, IVORY if i % 2 else STAR, ("x", 22.5))
        for x in (-1, 1):
            on(bone, x * size * 0.5, -size * 0.14, 0, 1.4, size * 0.3, 6, STAR)
        if i in (3, 4, 10):
            for x in (-1, 1):
                wing = 22 if i < 10 else 10
                m.box((x * size / 2, 1, -3), (x * (size / 2 + wing), 2.4, 4), IVORY, ("z", 22.5 * x), (x * size / 2, 1, 0), bone)
                m.box((x * (size / 2 + 2), 1.4, 3), (x * (size / 2 + wing - 2), 2, 13), STAR, ("z", 22.5 * x), (x * size / 2, 1, 0), bone)
    on(f"seg{SEGMENTS}", 0, -4, 12, 1, 9, 14, STAR)
    on(f"seg{SEGMENTS}", 0, -0.5, 12, 12, 1, 14, STAR)
    m.bones = bones
    return m


BOSSES = {f.__name__: f for f in (tomb_king, corrupted_archmage, magma_colossus, ash_priestess, void_guardian, astral_serpent)}


# Animações: {tick: {osso: graus}}; "osso.pos" move em pixels.

R0 = (0, 0, 0)


def animation(poses, loop=False, hold=False):
    bones = {}
    for tick, pose in sorted(poses.items()):
        for part, value in pose.items():
            bone, _, channel = part.partition(".")
            frames = bones.setdefault(bone, {}).setdefault("position" if channel else "rotation", {})
            frames[f"{tick / 20:.4g}"] = {"vector": list(value), "easing": "easeInOutSine"}
    result = {"animation_length": max(poses) / 20, "bones": bones}
    if loop:
        result["loop"] = True
    elif hold:
        result["loop"] = "hold_on_last_frame"
    return result


REST = {part: R0 for part in ("root", "root.pos", "body", "head", "rightArm", "leftArm", "rightFore", "leftFore", "rightHand", "leftHand",
                              "rightLeg", "leftLeg", "rightShin", "leftShin", "cape")}
IDLE_ARMS = {"rightArm": (-12, 0, 8), "leftArm": (-6, 0, -8), "rightFore": (-22, 0, 0), "leftFore": (-18, 0, 0)}
STANCE = {"rightLeg": (14, 0, 5), "leftLeg": (-18, 0, -5), "rightShin": (8, 0, 0), "leftShin": (16, 0, 0)}
READY = {**REST, **IDLE_ARMS}


def two(yaw, pitch, elbow=-12):
    return {"rightArm": (pitch, yaw - 16, 0), "leftArm": (pitch + 4, yaw + 30, 0), "rightFore": (elbow, 0, 0), "leftFore": (elbow - 14, 0, 0)}


ANIMATIONS = {
    "idle": animation({0: READY, 30: {"body": (3, 0, 0), "head": (-3, 4, 0), "rightArm": (-15, 0, 10), "leftArm": (-9, 0, -10),
                                       "cape": (6, 0, 0), "root.pos": (0, -0.6, 0)}, 60: READY}, loop=True),
    "float": animation({0: READY, 25: {"root.pos": (0, 4, 0), "body": (5, 0, 0), "rightArm": (-22, 0, 14), "leftArm": (-16, 0, -20),
                                        "rightLeg": (10, 0, 0), "leftLeg": (14, 0, 0), "cape": (16, 0, 0)}, 50: READY}, loop=True),
    "walk": animation({0: {**READY, "rightLeg": (30, 0, 0), "leftLeg": (-30, 0, 0), "rightShin": (18, 0, 0), "leftShin": (4, 0, 0),
                           "leftArm": (20, 0, -8), "body": (5, 5, 0), "cape": (12, 0, 0)},
                       7: {"root.pos": (0, 1.6, 0), "rightShin": (34, 0, 0), "leftShin": (2, 0, 0)},
                       14: {"rightLeg": (-30, 0, 0), "leftLeg": (30, 0, 0), "rightShin": (4, 0, 0), "leftShin": (18, 0, 0),
                            "leftArm": (-28, 0, -8), "body": (5, -5, 0), "cape": (18, 0, 0), "root.pos": R0},
                       21: {"root.pos": (0, 1.6, 0), "rightShin": (2, 0, 0), "leftShin": (34, 0, 0)},
                       28: {**READY, "rightLeg": (30, 0, 0), "leftLeg": (-30, 0, 0), "rightShin": (18, 0, 0), "leftShin": (4, 0, 0),
                            "leftArm": (20, 0, -8), "body": (5, 5, 0), "cape": (12, 0, 0)}}, loop=True),
    "spawn": animation({0: {**REST, "root.pos": (0, -24, 0), "body": (50, 0, 0), "head": (30, 0, 0), "rightArm": (-30, 0, 0), "leftArm": (-30, 0, 0)},
                        25: {"root.pos": (0, -4, 0), "body": (40, 0, 0), "head": (20, 0, 0)},
                        40: {"root.pos": R0, "body": (-14, 0, 0), "head": (-24, 0, 0), "rightArm": (-40, 0, 50), "leftArm": (-40, 0, -50)},
                        52: {"body": (-16, 0, 0), "head": (-26, 0, 0), "rightArm": (-44, 0, 56), "leftArm": (-44, 0, -56)}, 60: READY}),
    "roar": animation({0: READY, 8: {"body": (22, 0, 0), "head": (20, 0, 0), "rightArm": (-60, -20, 0), "leftArm": (-60, 20, 0)},
                       14: {"body": (-18, 0, 0), "head": (-28, 0, 0), "rightArm": (-30, 0, 70), "leftArm": (-30, 0, -70), **STANCE, "cape": (30, 0, 0)},
                       32: {"body": (-20, 0, 0), "head": (-30, 6, 0), "rightArm": (-34, 0, 74), "leftArm": (-34, 0, -74), "cape": (34, 0, 0)}, 40: READY}),
    "death": animation({0: READY, 10: {"body": (-20, 10, 0), "head": (-30, 0, 0), "rightArm": (10, 0, 30), "leftArm": (10, 0, -30)},
                        25: {"root.pos": (0, -8, 0), "body": (24, 0, 0), "head": (20, 0, 0), "rightLeg": (-50, 0, 0), "rightShin": (80, 0, 0),
                             "leftLeg": (10, 0, 0), "leftShin": (70, 0, 0)},
                        45: {"root.pos": (0, -12, 0), "body": (56, 0, 0), "head": (40, 0, 0), "rightArm": (-40, 0, 6), "leftArm": (-40, 0, -6)}}, hold=True),
    # Golpes: o impacto é no tick marcado em cada nome do comentário.
    "slash": animation({0: READY, 10: {**two(50, -70), "body": (0, -46, 0), "head": (0, 30, 0), **STANCE},  # 15
                        13: {**two(56, -76), "body": (-2, -52, 0)},
                        17: {**two(-46, -58), "body": (12, 50, 0), "head": (0, -30, 0), "rightHand": (30, 0, 0)},
                        22: {**two(-52, -50), "body": (12, 54, 0)}, 32: READY}),
    "slash_back": animation({0: READY, 8: {**two(-50, -56), "body": (6, 50, 0), "head": (0, -30, 0), **STANCE},  # 13
                             11: {**two(-56, -56), "body": (6, 56, 0)},
                             15: {**two(50, -84), "body": (-4, -44, 0), "head": (0, 26, 0), "rightHand": (30, 0, 0)},
                             20: {**two(54, -88), "body": (-4, -50, 0)}, 30: READY}),
    "overhead": animation({0: READY, 14: {**two(0, -176), "body": (-26, 0, 0), "head": (10, 0, 0), "root.pos": (0, 1, 0)},  # 22
                           19: {**two(0, -184), "body": (-30, 0, 0)},
                           22: {**two(0, -40), "body": (42, 0, 0), "head": (-20, 0, 0), "root.pos": (0, -5, -4), "rightLeg": (24, 0, 4),
                                "leftLeg": (-60, 0, -4), "leftShin": (50, 0, 0), "rightHand": (24, 0, 0)},
                           34: {**two(0, -38), "body": (40, 0, 0), "root.pos": (0, -5, -4)}, 46: READY}),
    "thrust": animation({0: READY, 12: {"rightArm": (36, 14, 10), "rightFore": (-60, 0, 0), "rightHand": (100, 0, 0), "leftArm": (-70, 14, 0),
                                        "body": (6, -40, 0), "head": (0, 34, 0), **STANCE},  # 17
                         17: {"rightArm": (-94, -26, 0), "rightFore": R0, "rightHand": (88, 0, 0), "leftArm": (30, 0, -20), "body": (18, 36, 0),
                              "head": (0, -30, 0), "root.pos": (0, -2, -6)},
                         23: {"rightArm": (-92, -26, 0), "rightFore": R0, "rightHand": (88, 0, 0), "body": (16, 34, 0), "root.pos": (0, -2, -6)}, 34: READY}),
    "spin": animation({0: READY, 10: {"rightArm": (-80, 70, 0), "leftArm": (-20, 0, -60), "rightHand": (70, 0, 0), "body": (8, -40, 0), "root.pos": (0, -3, 0)},
                       34: {"rightArm": (-84, 74, 0), "leftArm": (-20, 0, -64), "rightHand": (70, 0, 0), "body": (8, 1040, 0), "root.pos": (0, -3, 0)},  # 12-34
                       44: {**READY, "body": (0, 1080, 0)}, 44.2: READY}),  # volta a zero, senão a transição desfaria o giro
    "jump": animation({0: READY, 10: {**two(0, -60), "body": (30, 0, 0), "root.pos": (0, -8, 0), "rightLeg": (-50, 0, 0), "leftLeg": (-50, 0, 0),
                                      "rightShin": (80, 0, 0), "leftShin": (80, 0, 0)},
                       16: {**two(0, -180), "body": (-24, 0, 0), "root.pos": R0, "rightLeg": (30, 0, 0), "leftLeg": (10, 0, 0), "rightShin": (40, 0, 0), "leftShin": (40, 0, 0)},
                       28: {**two(0, -190), "body": (-28, 0, 0)},
                       32: {**two(0, -36), "body": (46, 0, 0), "root.pos": (0, -8, 0), "rightLeg": (20, 0, 6), "leftLeg": (-70, 0, -6), "leftShin": (60, 0, 0)},  # 32
                       44: {**two(0, -34), "body": (44, 0, 0), "root.pos": (0, -8, 0)}, 56: READY}),
    "cast": animation({0: READY, 12: {"rightArm": (-168, 0, 8), "leftArm": (-150, 0, -26), "body": (-14, 0, 0), "head": (-18, 0, 0), "cape": (20, 0, 0)},
                       24: {"rightArm": (-174, 0, 8), "leftArm": (-158, 0, -30), "body": (-18, 0, 0), "head": (-22, 0, 0), "cape": (28, 0, 0)},  # 28
                       28: {"rightArm": (-80, -8, 0), "leftArm": (-74, 12, 0), "rightHand": (40, 0, 0), "body": (18, 0, 0), "head": (4, 0, 0)},
                       36: {"rightArm": (-78, -8, 0), "leftArm": (-72, 12, 0), "rightHand": (40, 0, 0), "body": (16, 0, 0)}, 46: READY}),
    "shoot": animation({0: READY, 6: {"rightArm": (-130, 34, 0), "body": (-4, -28, 0), "head": (0, 24, 0), "leftArm": (-50, 10, 0)},  # 10
                        10: {"rightArm": (-88, -16, 0), "rightFore": R0, "rightHand": (50, 0, 0), "body": (10, 24, 0), "head": (0, -20, 0), "leftArm": (30, 0, -20)},
                        16: {"rightArm": (-86, -16, 0), "body": (8, 22, 0)}, 22: READY}),
    "throw": animation({0: READY, 12: {"rightArm": (-170, 26, 0), "rightFore": (-40, 0, 0), "rightHand": (90, 0, 0), "body": (-20, -40, 0), "head": (6, 30, 0),
                                       "leftArm": (-86, 14, 0), **STANCE},  # 16
                        16: {"rightArm": (-64, -20, 0), "rightFore": R0, "rightHand": (60, 0, 0), "body": (30, 34, 0), "head": (-10, -20, 0), "leftArm": (30, 0, -16)},
                        24: {"rightArm": (-60, -20, 0), "body": (28, 32, 0)}, 36: READY}),
    "channel": animation({0: READY, 10: {"rightArm": (-60, 0, 70), "leftArm": (-60, 0, -70), "rightFore": (-10, 0, 0), "body": (-10, 0, 0), "head": (-20, 0, 0),
                                         "root.pos": (0, 6, 0), "cape": (24, 0, 0)},
                          60: {"rightArm": (-70, 0, 80), "leftArm": (-70, 0, -80), "body": (-14, 0, 0), "head": (-24, 0, 0), "root.pos": (0, 8, 0), "cape": (32, 0, 0)},
                          72: READY}),
    # Golpes dos bosses de missão.
    "combo": animation({0: READY, 8: {**two(50, -70), "body": (0, -44, 0), "head": (0, 28, 0), **STANCE},  # 12, 22 e 34
                        12: {**two(-40, -60), "body": (10, 40, 0), "head": (0, -24, 0), "rightHand": (30, 0, 0)},
                        18: {**two(-54, -58), "body": (6, 52, 0), "head": (0, -30, 0), "rightHand": R0},
                        22: {**two(44, -80), "body": (-2, -36, 0), "head": (0, 24, 0), "rightHand": (30, 0, 0)},
                        30: {**two(0, -178), "body": (-26, 0, 0), "head": (8, 0, 0), "rightHand": R0, "root.pos": (0, 1, 0)},
                        34: {**two(0, -40), "body": (40, 0, 0), "head": (-18, 0, 0), "root.pos": (0, -5, -4), "rightHand": (24, 0, 0)},
                        41: {**two(0, -38), "body": (38, 0, 0), "root.pos": (0, -5, -4)}, 52: READY}),
    "stomp": animation({0: READY, 12: {"rightLeg": (-84, 0, 0), "rightShin": (60, 0, 0), "body": (-16, 0, 0), "head": (-8, 0, 0), "rightArm": (-40, 0, 50),
                                       "leftArm": (-40, 0, -50), "root.pos": (0, 2, 0)},  # 18
                        15: {"rightLeg": (-92, 0, 0), "rightShin": (64, 0, 0), "body": (-20, 0, 0)},
                        18: {"rightLeg": (-14, 0, 0), "rightShin": (14, 0, 0), "leftLeg": (20, 0, 0), "body": (30, 0, 0), "head": (-14, 0, 0), "rightArm": (-30, 0, 24),
                             "leftArm": (-30, 0, -24), "root.pos": (0, -4, 0)},
                        26: {"body": (28, 0, 0), "root.pos": (0, -4, 0)}, 38: READY}),
    "dash": animation({0: READY, 11: {"rightArm": (40, 20, 20), "rightFore": (-50, 0, 0), "rightHand": (80, 0, 0), "leftArm": (-60, 20, 0), "body": (34, -20, 0),
                                      "head": (-24, 16, 0), **STANCE, "root.pos": (0, -5, 0)},  # avança de 13 a 27
                       15: {"rightArm": (-70, 50, 0), "rightHand": (70, 0, 0), "leftArm": (50, 0, -20), "body": (44, -10, 0), "head": (-34, 8, 0), "rightLeg": (-50, 0, 0),
                            "leftLeg": (50, 0, 0), "cape": (60, 0, 0), "root.pos": (0, -5, 0)},
                       26: {"rightArm": (-76, -50, 0), "rightHand": (60, 0, 0), "leftArm": (50, 0, -20), "body": (40, 30, 0), "head": (-30, -20, 0), "rightLeg": (46, 0, 0),
                            "leftLeg": (-50, 0, 0), "cape": (60, 0, 0), "root.pos": (0, -5, 0)}, 42: READY}),
    "flurry": animation({0: READY, 7: {"rightArm": (20, 14, 10), "rightFore": (-70, 0, 0), "rightHand": (90, 0, 0), "leftArm": (-94, 20, 0), "body": (6, -30, 0),
                                       "head": (0, 24, 0), **STANCE},  # 10, 16, 22 e 28
                         **{tick: {"rightArm": (-94, -20, 0), "rightFore": R0, "rightHand": (88, 0, 0), "leftArm": (20, 14, -10), "leftFore": (-70, 0, 0), "leftHand": (90, 0, 0),
                                   "body": (14, 28, 0), "head": (0, -22, 0)} for tick in (10, 22)},
                         **{tick: {"rightArm": (20, 14, 10), "rightFore": (-70, 0, 0), "rightHand": (90, 0, 0), "leftArm": (-94, 20, 0), "leftFore": R0, "leftHand": (88, 0, 0),
                                   "body": (14, -28, 0), "head": (0, 22, 0)} for tick in (16, 28)}, 34: {"body": (12, -26, 0)}, 44: READY}),
}

SERPENT = {
    "idle": animation({0: {"jaw": (6, 0, 0)}, 30: {"jaw": (12, 0, 0)}, 60: {"jaw": (6, 0, 0)}}, loop=True),
    "bite": animation({0: {"jaw": (6, 0, 0)}, 10: {"jaw": (46, 0, 0)}, 18: {"jaw": (50, 0, 0)}, 20: {"jaw": (-4, 0, 0)}, 70: {"jaw": (6, 0, 0)}}),
    "breath": animation({0: {"jaw": (6, 0, 0)}, 14: {"jaw": (40, 0, 0)}, 60: {"jaw": (44, 0, 0)}, 70: {"jaw": (6, 0, 0)}}),
    "coil": animation({0: {"jaw": (6, 0, 0)}, 12: {"jaw": (30, 0, 0)}, 108: {"jaw": (34, 0, 0)}, 120: {"jaw": (6, 0, 0)}}),
    "roar": animation({0: {"jaw": (6, 0, 0)}, 10: {"jaw": (52, 0, 0)}, 32: {"jaw": (54, 0, 0)}, 40: {"jaw": (6, 0, 0)}}),
}

if __name__ == "__main__":
    for name, build in {**WEAPONS, **chefes_missao.WEAPONS, **almirante.WEAPONS, "dragons_dusk": dragao_vazio.dragons_dusk}.items():
        model, view = build()
        model.write_item(name, held_display(model, **view))
    for name, build in {**BOSSES, **chefes_missao.BOSSES, **almirante.BOSSES}.items():
        model = build()
        model.write_geo(f"entity/{name}", model.bones)
        save_json({"parent": "minecraft:item/template_spawn_egg"}, f"models/item/{name}_spawn_egg.json")
    dragon = dragao_vazio.void_dragon()
    dragon.write_geo("entity/void_dragon", dragon.bones)
    for suffix in ("", "_off"):
        save_json({"parent": "minecraft:block/cube_column", "textures": {
            "end": f"minesla:block/boss_altar_top{suffix}", "side": f"minesla:block/boss_altar_side{suffix}"}},
            f"models/block/boss_altar{suffix}.json")
    save_json({"variants": {"lit=true": {"model": "minesla:block/boss_altar"}, "lit=false": {"model": "minesla:block/boss_altar_off"}}},
              "blockstates/boss_altar.json")
    save_json({"parent": "minecraft:block/cube_all", "render_type": "minecraft:translucent",
               "textures": {"all": "minesla:block/arena_barrier"}}, "models/block/arena_barrier.json")
    save_json({"variants": {"": {"model": "minesla:block/arena_barrier"}}}, "blockstates/arena_barrier.json")
    # Selo e portão das salas de mobs.
    for suffix in ("", "_off"):
        save_json({"parent": "minecraft:block/cube_all", "textures": {"all": f"minesla:block/dungeon_seal{suffix}"}},
                  f"models/block/dungeon_seal{suffix}.json")
    save_json({"variants": {"lit=true": {"model": "minesla:block/dungeon_seal"}, "lit=false": {"model": "minesla:block/dungeon_seal_off"}}},
              "blockstates/dungeon_seal.json")
    save_json({"parent": "minecraft:block/cube_all", "render_type": "minecraft:translucent",
               "textures": {"all": "minesla:block/dungeon_gate"}}, "models/block/dungeon_gate.json")
    save_json({"variants": {"": {"model": "minesla:block/dungeon_gate"}}}, "blockstates/dungeon_gate.json")
    # Película dos portais de estrelas, fina como a do portal do Nether.
    for axis, start, end, faces in (("x", [0, 0, 6], [16, 16, 10], ("north", "south")), ("z", [6, 0, 0], [10, 16, 16], ("east", "west"))):
        save_json({"render_type": "minecraft:translucent", "textures": {"all": "minesla:block/star_gate", "particle": "minesla:block/star_gate"},
                   "elements": [{"from": start, "to": end, "faces": {face: {"uv": [0, 0, 16, 16], "texture": "#all"} for face in faces}}]},
                  f"models/block/star_gate_{axis}.json")
    save_json({"variants": {f"axis={axis}": {"model": f"minesla:block/star_gate_{axis}"} for axis in "xz"}}, "blockstates/star_gate.json")
    for name, table in (("boss", ANIMATIONS), ("serpent", SERPENT)):
        save_json({"format_version": "1.8.0", "animations": table}, f"animations/{name}.animation.json")
