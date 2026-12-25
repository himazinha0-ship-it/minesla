#!/usr/bin/env python3
"""Gera os 24 mobs das dungeons (modelo, textura e ovo) e as animações dos três esqueletos deles.

Uso: python3 tools/gerar_mobs.py. Medidas em pixels (16 = 1 bloco), de frente para -z. Os ticks de impacto das
animações acompanham ``MobAttacks``.
"""
import math

from conteudo import BONE, BY_ID, DARK, GOLD, LEATHER, WOOD
from gerar_chefes import (ARCANE, ASH, BASALT, CRIMSON, EYE, GRAVE, IVORY, LAVA, MAGMA, PUPIL, ROBE, ROBE_LIGHT, SHROUD, SKIN, SOUL, STAR,
                          STAR_SKIN, VOID, VOID_GLOW, Rig, animation, skull)
from modelagem import Material, Model, ramp, save_json

PAPER = Material("paper", ramp("#8a744c", "#b89c6c", "#dcc698", "#f2e4c0", "#fffaea"), "bone")
FLESH = Material("flesh", ramp("#3c2030", "#5e3648", "#885468", "#b07c8a", "#d8aab0"), "bone")
RUST = Material("rust", ramp("#2a1c18", "#4a3028", "#6c4a3a", "#8c6850", "#b08e70"))
IRON = Material("iron", ramp("#22242a", "#3c4048", "#5c626c", "#868e98", "#b8c0c8"))
FUR = Material("fur", ramp("#0e0a0a", "#1e1614", "#332420", "#4c352c", "#6c4c3c"), "cloth")
NIGHT = Material("night", ramp("#0a0e28", "#141a44", "#222c68", "#384690", "#5a6cb8"), "cloth")
MAW = Material("maw", ramp("#0a0410", "#1a0a28", "#2e1444", "#482466", "#6a3c90"), "bone")
CRYSTAL = BY_ID["star_crystal"].main
CRYSTAL_GLOW = BY_ID["star_crystal"].glow


# Humanoides

def held(r, *parts):
    """Peças presas à mão direita. x e y contam a partir da mão; z negativo aponta para a frente."""
    for x, y, z, w, h, d, material, *turn in parts:
        r.on("rightHand", -r.shoulder + x, r.hand + y, z, w, h, d, material, *turn)


def grave_soldier():
    r = Rig(leg=12, torso=11, shoulder=5.5, arm=12, hip=2.4)
    t = r.top
    r.limb(2.4, 5, 12, 2.4, BONE, "Leg")
    r.limb(2.4, 0, 6, 2.2, BONE, "Shin")
    r.limb(2.4, 0, 4, 3.6, RUST, "Shin", 4)
    r.on("body", 0, 11, 0, 7, 2.4, 4, RUST).on("body", 0, 6, -2, 4, 5.4, 0.6, SHROUD).on("body", 0, 6, 2, 5, 5.4, 0.6, SHROUD)
    r.on("body", 0, 12, 0, 1.8, 5, 1.8, BONE)
    for y in (14, 15.6):
        r.on("body", 0, y, 0, 7, 0.9, 4, BONE)
    r.on("body", 0, 17.4, 0, 9, 5.4, 5, RUST).on("body", 0, 18.6, -2.8, 2, 2, 0.6, SOUL, ("z", 45))
    r.both((-8, t - 3.4, -2.6), (-4, t + 0.6, 2.6), RUST, "Arm", ("z", 22.5))
    r.limb(5.5, r.elbow, r.arm_top, 2, BONE, "Arm")
    r.limb(5.5, r.hand, r.elbow + 0.6, 1.8, BONE, "Fore")
    r.limb(5.5, r.hand - 1, r.hand + 1, 2.4, BONE, "Hand")
    skull(r, t, 7.4, SOUL)
    r.on("head", 0.4, t + 5.4, 0.2, 8.2, 3.2, 8.2, RUST).on("head", 0, t + 3, -4, 1, 3, 0.6, RUST)
    held(r, (0, -0.6, 0, 1.2, 1.2, 5, LEATHER), (0, -0.7, -2.8, 4.6, 1.4, 1, RUST), (0, -0.6, -10, 0.8, 2.4, 13.4, IRON),
         (0, 1.6, -13, 0.7, 1, 1.6, RUST), (0, -0.2, -17.4, 0.7, 1.4, 1.8, IRON))
    # Escudo lascado no outro braço.
    r.on("leftFore", 7.6, r.hand - 1, 0, 0.9, 8, 6.6, WOOD).on("leftFore", 8.2, r.hand + 1.8, 0, 0.8, 2.4, 2.4, RUST)
    r.on("leftFore", 7.7, r.hand - 1.4, 0, 1.2, 1, 7, RUST)
    return r


def gravedigger():
    r = Rig(leg=12, torso=13, shoulder=7, arm=15, hip=3)
    t = r.top
    r.limb(3, 5, 13, 4, SHROUD, "Leg")
    r.limb(3, 0, 6, 3.6, SHROUD, "Shin")
    r.both((-5.4, 0, -3.4), (-0.8, 2.4, 2.4), LEATHER, "Shin")
    r.on("body", 0, 11.6, 0, 10, 9, 6.4, SHROUD).on("body", 0, 6, -3.2, 8, 12, 0.7, LEATHER)
    r.on("body", 0, 12, 0, 10.6, 1.4, 7, LEATHER).on("body", 2.6, 9.6, -3.8, 2, 3, 1, SOUL)
    r.on("body", 0, 19, 0.6, 13, 6, 8, SHROUD).on("body", 0, 22, 3.6, 10, 4.4, 4.6, SHROUD, ("x", 22.5))
    r.limb(7, r.elbow - 0.6, r.arm_top + 1, 4, SHROUD, "Arm")
    r.limb(7, r.hand + 1, r.elbow + 0.6, 3, SKIN, "Fore")
    r.limb(7, r.hand + 2, r.hand + 4, 3.6, LEATHER, "Fore")
    r.limb(7, r.hand - 1.6, r.hand + 1, 3.4, SKIN, "Hand")
    skull(r, t - 2, 7, SOUL)
    # Chapéu de aba larga, caído de um lado.
    r.on("head", 0, t + 4, 0, 13, 1, 13, LEATHER).on("head", 0, t + 4.6, 0, 8, 3.6, 8, LEATHER)
    r.on("head", 0, t + 4.8, 0, 8.4, 1, 8.4, SHROUD)
    held(r, (0, -0.8, -4, 1.4, 1.4, 26, WOOD), (0, -0.9, 8.6, 4, 1.6, 1.4, WOOD), (0, -1, -18, 6, 1.2, 6.6, IRON), (0, -1, -22, 4, 1, 2.4, IRON),
         (0, -0.4, -17, 1.2, 1.4, 6, RUST))
    return r


def corrupted_apprentice():
    r = Rig(leg=11, torso=12, shoulder=5.4, arm=12, hip=2.2)
    t = r.top
    r.limb(2.2, 0, 11, 3, DARK, "Leg")
    r.on("body", 0, 3, 0, 9, 9, 7.4, ROBE).on("body", 0, 1.6, 0, 10, 2, 8.2, ROBE_LIGHT)
    r.on("body", 0, 11, 0, 8, 2, 6.4, GOLD).on("body", 0, 12.6, 0, 8.4, 10, 5.4, ROBE)
    r.on("body", 0, 13, -3, 2, 9, 0.6, ROBE_LIGHT).on("body", 0, 17.6, -3.2, 2.6, 2.6, 0.8, ARCANE, ("z", 45))
    r.limb(5.4, r.elbow, r.arm_top + 0.8, 3.4, ROBE, "Arm")
    r.limb(5.4, r.hand + 0.6, r.elbow + 0.6, 4.2, ROBE, "Fore")
    r.limb(5.4, r.hand, r.hand + 1.4, 4.8, GOLD, "Fore")
    r.limb(5.4, r.hand - 1.6, r.hand + 0.6, 2, SKIN, "Hand")
    r.on("head", 0, t, 0, 6.4, 7, 6.4, SKIN).on("head", 1.6, t + 3, -3.4, 1.6, 1.4, 0.6, ARCANE).on("head", -1.6, t + 3, -3.4, 1.4, 1, 0.6, PUPIL)
    # Cristais de corrupção brotam de um lado do rosto.
    r.on("head", 3.4, t + 4, -1, 1.6, 4, 1.6, ARCANE, ("z", -22.5)).on("head", 3, t + 1, -2, 1.4, 2.4, 1.4, ARCANE, ("z", -45))
    r.on("head", 0, t + 5.6, 0.6, 8, 3, 7.6, ROBE).on("head", 0, t - 0.6, 3, 8, 7, 1.6, ROBE).on("head", 0, t + 8, 2, 4.6, 2.6, 4.6, ROBE, ("x", -22.5))
    r.on("head", 0, t + 9.6, 4.6, 2.4, 2.4, 3, ROBE, ("x", -22.5))
    held(r, (0, -0.6, -2, 1.2, 1.2, 18, DARK), (0, -1.4, -11.6, 3, 3, 1.4, GOLD), (0, -1.2, -14, 2.6, 2.6, 2.6, ARCANE, ("z", 45)))
    r.on("cape", 0, 6, 3.4, 7.4, t - 7, 0.8, ROBE)
    return r


def enchanted_armor():
    r = Rig(leg=13, torso=13, shoulder=7.6, arm=14, hip=3.2)
    t = r.top
    r.limb(3.2, 6, 13, 4.6, IRON, "Leg")
    r.limb(3.2, 0, 6, 4.8, IRON, "Shin")
    r.both((-5.8, 0, -4), (-0.8, 2, 2.6), IRON, "Shin")
    r.both((-4.8, 5, -3.2), (-1.6, 8, -1.8), GOLD, "Shin")
    r.on("body", 0, 11.6, 0, 11, 3, 7, IRON).on("body", 0, 8, -3.4, 5, 5, 0.8, ROBE)
    # Não há ninguém dentro: a luz vaza pelas juntas.
    r.on("body", 0, 14, 0, 7, 3, 5, ARCANE).on("body", 0, 16.4, 0, 12.6, 9.4, 7.6, IRON).on("body", 0, 17, -4, 1.4, 8, 0.8, GOLD)
    r.on("body", 0, 20, -4.2, 3.4, 3.4, 0.8, ARCANE, ("z", 45)).on("body", 0, 25.4, 0, 6, 1.4, 5, ARCANE)
    r.both((-12, t - 4, -3.8), (-5.6, t + 1, 3.8), IRON, "Arm", ("z", 22.5))
    r.both((-12.4, t - 4.6, -4.1), (-6, t - 3.6, 4.1), GOLD, "Arm", ("z", 22.5))
    r.limb(7.6, r.elbow - 0.4, r.arm_top, 3, ARCANE, "Arm")
    r.limb(7.6, r.hand + 1, r.elbow - 0.6, 4.8, IRON, "Fore")
    r.limb(7.6, r.hand - 1.4, r.hand + 1.4, 4, IRON, "Hand")
    r.on("head", 0, t + 1.4, 0, 8, 8.6, 8.4, IRON).on("head", 0, t + 5, -4.4, 6.4, 1.2, 0.8, ARCANE).on("head", 0, t + 1.6, -4.4, 0.8, 3.2, 0.7, ARCANE)
    r.on("head", 0, t + 9.6, 0.8, 1.4, 2, 9, GOLD).on("head", 0, t + 11, 2, 1.6, 4, 9, ROBE)
    held(r, (0, -0.8, 1, 1.5, 1.5, 7, LEATHER), (0, -1, -3, 8, 1.8, 1.6, GOLD), (0, -0.8, -14, 1.1, 3.4, 20, IRON), (0, 0.4, -13, 1.4, 1, 17, ARCANE),
         (0, 0, -25, 1, 1.8, 2.4, IRON))
    return r


def homunculus():
    r = Rig(leg=5, torso=7, shoulder=4.4, arm=9, hip=1.8)
    t = r.top
    r.limb(1.8, 0, 5.4, 2.2, FLESH, "Leg")
    r.on("body", 0, 4.6, 0, 6.4, 4, 5, FLESH).on("body", 0, 8, 0.4, 7, 4, 5, FLESH).on("body", 0, 5.6, -2.6, 3.4, 3.4, 0.7, ARCANE)
    for y in (6, 9.4):
        r.on("body", 0, y, 0, 7.2, 0.6, 5.4, DARK)
    r.limb(4.4, r.elbow, r.arm_top + 0.6, 2, FLESH, "Arm")
    r.limb(4.4, r.hand + 0.4, r.elbow + 0.4, 2.6, FLESH, "Fore")
    r.limb(4.4, r.hand - 1, r.hand + 0.6, 3, FLESH, "Hand")
    for x in (-1, 0, 1):
        r.both((-4.8 + x, r.hand - 0.6, -3.6), (-4 + x, r.hand + 0.2, -1.2), IVORY, "Hand")
    # Cabeça grande demais para o corpo, com um olho maior que o outro.
    r.on("head", 0, t - 0.6, -0.6, 9, 8, 8, FLESH).on("head", -2, t + 2.6, -4.8, 3.4, 3.4, 0.8, EYE).on("head", -2, t + 3.4, -5.1, 1.6, 1.8, 0.7, ARCANE)
    r.on("head", 2.4, t + 3.4, -4.8, 1.8, 1.8, 0.7, ARCANE).on("head", 0.4, t + 0.4, -4.8, 5, 1, 0.6, PUPIL)
    for x in (-1.2, 0.4, 2):
        r.on("head", x, t + 0.8, -5, 0.7, 0.9, 0.5, IVORY)
    r.pair((-7.4, t + 2, -1), (-4, t + 5.4, 0.4), FLESH, "head", ("z", -22.5))
    r.on("head", 1.6, t + 7, 0.6, 2.4, 2.4, 2.4, ARCANE, ("z", 22.5)).on("head", -1.4, t + 7.2, 0, 5, 0.6, 1, DARK)
    return r


def infernal_smith():
    r = Rig(leg=13, torso=15, shoulder=8.4, arm=16, hip=3.4)
    t = r.top
    r.limb(3.4, 6, 14, 5, FUR, "Leg")
    r.limb(3.4, 0, 7, 4.4, BASALT, "Shin")
    r.both((-6, 0, -4), (-0.8, 2.6, 2.6), BASALT, "Shin")
    r.on("body", 0, 12, 0, 12, 4, 8, FUR).on("body", 0, 5, -4, 10, 14, 0.9, LEATHER).on("body", 0, 15, 0, 12, 5, 8, SKIN)
    r.on("body", 0, 19, 0, 15.6, 9, 9.6, SKIN).on("body", 0, 17, -5, 9, 10, 0.8, LEATHER)
    r.pair((-5.6, 26, -5.2), (-4, 29, 5), LEATHER, "body")
    r.on("body", 0, 12.4, -4.8, 3, 2.4, 0.8, GOLD)
    for x, y in ((-5.8, 21), (6, 23), (6.2, 19.4)):
        r.on("body", x, y, -4.9, 1.6, 3, 0.7, LAVA, ("z", 22.5))
    r.limb(8.4, r.elbow - 0.6, r.arm_top + 1.6, 5.4, SKIN, "Arm")
    r.limb(8.4, r.hand + 1, r.elbow + 0.6, 5, SKIN, "Fore")
    r.limb(8.4, r.hand + 1.4, r.hand + 6, 6, BASALT, "Fore")
    r.limb(8.4, r.hand - 2, r.hand + 1.4, 4.8, BASALT, "Hand")
    r.on("head", 0, t - 1, -1, 8, 8, 8, SKIN).on("head", 0, t - 3, -4.4, 7, 6, 2, FUR).on("head", 0, t - 5, -4.8, 4, 3, 1.6, FUR)
    # Máscara de soldador com a fenda acesa.
    r.on("head", 0, t + 2, -5.2, 9, 5.4, 1, IRON).on("head", 0, t + 4, -5.6, 6.4, 1.4, 0.6, LAVA).on("head", 0, t + 6.4, -1, 8.8, 1.6, 8.8, IRON)
    r.pair((-7.4, t + 5, -2), (-4, t + 7.6, 0.6), BONE, "head", ("z", -22.5))
    r.pair((-8.6, t + 6.6, -1.8), (-6.8, t + 10.6, 0.2), BONE, "head", ("z", 22.5))
    held(r, (0, -0.8, -5, 1.7, 1.7, 22, WOOD), (0, -4.4, -17, 6, 9, 6, IRON), (0, -5.2, -17, 6.4, 1.4, 6.4, LAVA), (0, 4.2, -17, 6.4, 1.4, 6.4, LAVA))
    return r


def slag_golem():
    r = Rig(leg=11, torso=16, shoulder=11, arm=20, hip=4.4)
    t = r.top
    r.limb(4.4, 5, 12, 6, BASALT, "Leg")
    r.limb(4.4, 0, 6, 7.4, MAGMA, "Shin", 8)
    r.on("body", 0, 10, 0, 14, 6, 9, BASALT).on("body", 0, 15, 0, 20, 12, 13, MAGMA).on("body", 1, 26, 1, 15, 3.4, 10, BASALT)
    r.on("body", -3, 18, -6.8, 6, 6, 1, LAVA, ("z", 22.5)).on("body", 5, 16.6, -6.7, 3, 4, 0.8, LAVA, ("z", 45))
    # Restos de metal que não derreteram.
    r.on("body", 6, 24, 5, 3, 8, 3, IRON, ("z", -22.5)).on("body", -5, 25, 4, 2.4, 6, 2.4, RUST, ("z", 22.5)).on("body", 0, 21, 6.6, 8, 5, 1.4, LAVA)
    r.both((-16.6, t - 6, -5), (-8, t + 2, 5), MAGMA, "Arm")
    r.limb(11, r.elbow - 0.6, r.arm_top - 2, 5, BASALT, "Arm")
    r.limb(11, r.hand + 1, r.elbow + 1, 8, MAGMA, "Fore")
    r.both((-13, r.hand + 3, -4.6), (-9.4, r.hand + 7, -3.8), LAVA, "Fore", ("z", 22.5))
    r.limb(11, r.hand - 4, r.hand + 2, 9, BASALT, "Hand")
    r.on("head", 0, t - 2, -5, 8, 6.6, 7, BASALT).on("head", 0, t - 2.6, -6.4, 7, 2, 6, MAGMA)
    r.pair((-3.2, t + 1.2, -8.9), (-1, t + 2.8, -8.3), LAVA, "head")
    r.on("head", 0, t - 0.6, -8.8, 4.4, 0.9, 0.6, LAVA)
    return r


def ash_acolyte():
    r = Rig(leg=12, torso=11, shoulder=5.2, arm=12, hip=2.2)
    t = r.top
    r.limb(2.2, 0, 12, 2.8, BASALT, "Leg")
    r.on("body", 0, 1, 0, 9, 11, 7, ASH).on("body", 0, 1, -3.7, 3.4, 20, 0.6, CRIMSON).on("body", 0, 11.6, 0, 8.4, 11, 5.6, ASH)
    r.on("body", 0, 11, 0, 9, 1.4, 6.8, GOLD).on("body", 0, 16.4, -3.4, 2.4, 2.4, 0.9, LAVA, ("z", 45)).on("body", 0, 21, 0, 10.4, 2, 7, CRIMSON)
    r.limb(5.2, r.elbow, r.arm_top + 0.8, 3.4, ASH, "Arm")
    r.limb(5.2, r.hand + 0.6, r.elbow + 0.6, 4.4, ASH, "Fore")
    r.limb(5.2, r.hand - 0.4, r.hand + 1, 5, CRIMSON, "Fore")
    r.limb(5.2, r.hand - 1.8, r.hand + 0.6, 2, SKIN, "Hand")
    # Capuz pontudo com só dois olhos em brasa.
    r.on("head", 0, t - 0.4, 0, 7, 7.4, 7, DARK).on("head", 0, t - 1, 0.6, 8.2, 8, 7.4, ASH).on("head", 0, t + 6, 0.8, 6.4, 3.4, 6, ASH)
    r.on("head", 0, t + 9, 1.4, 4, 3.4, 4, ASH).on("head", 0, t + 12, 2, 2, 3, 2, ASH).on("head", 0, t - 0.2, -3.4, 5.4, 6, 0.8, DARK)
    r.pair((-2.3, t + 2.8, -4.1), (-0.9, t + 3.8, -3.5), LAVA, "head")
    # Vela em uma mão, livro de orações na outra.
    held(r, (0, 0, -2.4, 3.4, 0.8, 3.4, GOLD), (0, 0.8, -2.4, 1.8, 3.4, 1.8, PAPER), (0, 4.2, -2.4, 1, 1.8, 1, LAVA, ("z", 45)))
    r.on("leftHand", 5.2, r.hand - 0.8, -2.8, 5, 1, 4, CRIMSON).on("leftHand", 5.2, r.hand + 0.1, -2.8, 4.4, 0.6, 3.6, PAPER)
    return r


def flagellant():
    r = Rig(leg=12, torso=11, shoulder=5.6, arm=12, hip=2.4)
    t = r.top
    r.limb(2.4, 5, 12, 3.2, SKIN, "Leg")
    r.limb(2.4, 0, 6, 2.8, SKIN, "Shin")
    r.limb(2.4, 1, 4, 3.4, LEATHER, "Shin")
    r.on("body", 0, 10, 0, 8.4, 3, 5.4, CRIMSON).on("body", 0, 3, -2.8, 5, 7.4, 0.7, CRIMSON).on("body", 0, 4, 2.8, 6, 6.4, 0.7, CRIMSON)
    r.on("body", 0, 12.6, 0, 7, 4, 4.4, SKIN).on("body", 0, 16, 0, 9, 7, 5.4, SKIN)
    # Marcas em brasa e correntes cruzadas.
    for x, y, a in ((-2, 17, 22.5), (2, 14, -22.5), (0.6, 19.4, 45)):
        r.on("body", x, y, 2.7, 0.9, 3.4, 0.5, LAVA, ("z", a)).on("body", x, y, -2.7, 0.7, 2.4, 0.5, LAVA, ("z", -a))
    r.on("body", 0, 17.6, 0, 1.4, 1.4, 6.4, IRON).on("body", 0, 15.4, 0, 9.4, 1, 5.8, IRON, ("z", 22.5))
    r.limb(5.6, r.elbow, r.arm_top + 0.6, 2.6, SKIN, "Arm")
    r.limb(5.6, r.hand + 0.4, r.elbow + 0.4, 2.4, SKIN, "Fore")
    r.limb(5.6, r.hand + 1, r.elbow - 1, 3, IRON, "Fore")
    r.limb(5.6, r.hand - 1.2, r.hand + 0.6, 2.6, SKIN, "Hand")
    r.on("head", 0, t, 0, 6.6, 7.4, 6.6, SKIN).on("head", 0, t + 3, -0.2, 7.2, 2.2, 7.2, IRON).on("head", 0, t + 3.6, -3.9, 5, 0.9, 0.5, LAVA)
    for i in range(8):
        a = i * math.tau / 8
        r.on("head", math.cos(a) * 3.6, t + 7, math.sin(a) * 3.6, 0.8, 2 + i % 2, 0.8, IRON)
    # Um mangual em cada mão.
    for side in (-1, 1):
        hand = "rightHand" if side < 0 else "leftHand"
        x, y = side * 5.6, r.hand
        r.on(hand, x, y - 0.6, -1.6, 1.2, 1.2, 7, WOOD)
        for i in range(3):
            r.on(hand, x, y - 0.4 - i * 0.7, -6 - i * 1.5, 0.8, 0.8, 1.4, IRON)
        r.on(hand, x, y - 3.8, -11, 3, 3, 3, IRON).on(hand, x, y - 3.8, -11, 3, 3, 3.8, LAVA, ("z", 45))
    return r


def void_sentinel():
    r = Rig(leg=15, torso=13, shoulder=7, arm=15, hip=3)
    t = r.top
    r.limb(3, 7, 15, 3, DARK, "Leg")
    r.both((-5.2, 8, -2.8), (-1, 14, 2.6), VOID, "Leg")
    r.limb(3, 0, 8, 2.8, DARK, "Shin")
    r.both((-5, 0, -3.6), (-1, 6.4, 2.2), VOID, "Shin")
    r.on("body", 0, 14, 0, 9, 3, 6, VOID).on("body", 0, 17, 0, 6, 4, 4, DARK).on("body", 0, 20, 0, 12, 8, 7, VOID)
    r.on("body", 0, 21.6, -3.8, 1.2, 6, 0.8, VOID_GLOW).on("body", 0, 23.4, -3.8, 5, 1.2, 0.8, VOID_GLOW).on("body", 0, 10, -3, 3.4, 5, 0.7, VOID)
    r.both((-12.6, t - 4, -3.6), (-5, t - 0.4, 3.6), VOID, "Arm", ("z", 22.5))
    r.both((-13.4, t - 1.4, -1), (-9, t + 4.6, 1), VOID, "Arm", ("z", 22.5))
    r.limb(7, r.elbow, r.arm_top, 2.6, DARK, "Arm")
    r.limb(7, r.elbow - 0.5, r.elbow + 0.5, 1.6, VOID_GLOW, "Fore")
    r.limb(7, r.hand + 1, r.elbow - 0.6, 4, VOID, "Fore")
    r.limb(7, r.hand - 1.4, r.hand + 1, 3, DARK, "Hand")
    # Elmo estreito que flutua sobre os ombros.
    r.on("head", 0, t + 1.6, 0, 6, 8.4, 6.6, VOID).on("head", 0, t + 2.6, -3.5, 1, 6, 0.7, VOID_GLOW).on("head", 0, t + 9.6, 0.4, 2, 4.6, 5, VOID)
    r.pair((-5, t + 6, -1.4), (-2.8, t + 12, 1.4), VOID, "head", ("z", 22.5))
    held(r, (0, -0.6, -4, 1.2, 1.2, 34, VOID), (0, -1, -21, 3.4, 2, 1.6, VOID), (0, -0.7, -25, 1, 1.6, 7, VOID_GLOW), (0, -1.4, -24, 0.8, 3, 4, VOID),
         (0, -0.6, 13, 1.6, 1.6, 1.6, VOID_GLOW, ("z", 45)))
    r.on("cape", 0, 8, 4, 9, t - 10, 0.8, VOID)
    return r


def rift_weaver():
    r = Rig(leg=13, torso=13, shoulder=5.4, arm=16, hip=2)
    t = r.top
    # Corpo fino que termina em fiapos, com braços compridos.
    for x in (-1, 1):
        side = "rightLeg" if x < 0 else "leftLeg"
        r.on(side, x * 2, 4, 0, 3.4, 9, 4.6, MAW).on(side, x * 2.6, 0, 1, 1.6, 5, 1.6, MAW).on(side, x * 1.2, 1.4, -1, 1.4, 4, 1.4, VOID_GLOW)
    r.on("body", 0, 12, 0, 6.4, 6, 4.4, MAW).on("body", 0, 17, 0, 8, 8.4, 5, MAW).on("body", 0, 14, -2.6, 1, 9.6, 0.7, VOID_GLOW)
    for x in (-2.4, 2.4):
        r.on("body", x, 18, -2.7, 0.8, 5, 0.6, VOID_GLOW, ("z", 22.5 if x > 0 else -22.5))
    r.on("body", 0, 24, 0.6, 10, 2, 6.4, VOID)
    r.limb(5.4, r.elbow - 0.4, r.arm_top + 0.6, 2.2, MAW, "Arm")
    r.limb(5.4, r.hand + 0.4, r.elbow + 0.4, 2, MAW, "Fore")
    r.both((-8.6, r.elbow - 1, 0.4), (-6, r.elbow + 2.4, 1.6), VOID_GLOW, "Fore", ("z", 45))
    r.limb(5.4, r.hand - 1, r.hand + 0.6, 2.4, MAW, "Hand")
    for x in (-0.9, 0, 0.9):
        r.both((-5.8 + x, r.hand - 4.6, -0.6), (-5.2 + x, r.hand - 0.8, 0), IVORY, "Hand")
    r.on("head", 0, t + 0.6, 0, 6, 8.6, 6, VOID).on("head", 0, t + 1, -3.2, 4.4, 7, 0.7, IVORY)
    r.pair((-1.9, t + 4.4, -3.9), (-0.6, t + 6.6, -3.3), VOID_GLOW, "head")
    r.on("head", 0, t + 1.6, -3.7, 0.7, 2.4, 0.5, PUPIL)
    # Um aro partido em volta da cabeça.
    for i in range(9):
        a = i * math.tau / 11 + 0.5
        r.on("head", math.cos(a) * 7.4, t + 4 + math.sin(a) * 7.4, 3.4, 1.8, 1.8, 1, VOID_GLOW if i % 3 == 0 else VOID, ("z", 45))
    return r


def lost_astronomer():
    r = Rig(leg=12, torso=12, shoulder=5.4, arm=13, hip=2.2)
    t = r.top
    r.limb(2.2, 0, 12, 3, DARK, "Leg")
    r.on("body", 0, 2, 0, 9.4, 10, 7.4, NIGHT).on("body", 0, 1, 0, 10, 1.4, 8, GOLD).on("body", 0, 12, 0, 8.4, 11.4, 5.8, NIGHT)
    for x, y in ((-3, 5), (2.4, 8), (-2, 14), (3, 17), (3.4, 4), (-3.2, 18.6)):
        r.on("body", x, y, -3.6 if y < 11 else -2.9, 0.9, 0.9, 0.6, STAR, ("z", 45))
    r.on("body", 0, 11.4, 0, 9, 1.4, 6.6, GOLD).on("body", 0, 22, 0, 11, 2, 7, GOLD)
    r.limb(5.4, r.elbow, r.arm_top + 0.8, 3.6, NIGHT, "Arm")
    r.limb(5.4, r.hand + 0.6, r.elbow + 0.6, 4.4, NIGHT, "Fore")
    r.limb(5.4, r.hand - 0.4, r.hand + 1, 5, GOLD, "Fore")
    r.limb(5.4, r.hand - 1.8, r.hand + 0.6, 2, SKIN, "Hand")
    r.on("head", 0, t, 0, 6.6, 7.4, 6.6, SKIN).on("head", 0, t - 4, -3, 5, 6, 1.6, IVORY).on("head", 0, t - 7, -3, 3, 3.4, 1.2, IVORY)
    # Uma luneta no lugar de um olho.
    r.on("head", -1.7, t + 3, -4.8, 2.6, 2.6, 3.6, GOLD).on("head", -1.7, t + 3.5, -6.8, 1.6, 1.6, 0.6, STAR).on("head", 1.7, t + 3.8, -3.5, 1.4, 1, 0.5, STAR)
    r.on("head", 0, t + 7, 0, 11, 1, 11, NIGHT).on("head", 0, t + 8, 0, 7, 3.4, 7, NIGHT).on("head", 0, t + 11, 1, 4.6, 3, 4.6, NIGHT).on("head", 0, t + 13.6, 2, 2, 2, 2, STAR, ("z", 45))
    # Astrolábio.
    held(r, (0, -0.4, -1.6, 1, 1, 5, WOOD))
    for i in range(10):
        a = i * math.tau / 10
        r.on("rightHand", -5.4 + math.cos(a) * 4, r.hand + math.sin(a) * 4 - 0.6, -5, 1.6, 1.4, 1, GOLD)
    r.on("rightHand", -5.4, r.hand - 1.2, -5, 2.2, 2.2, 2.2, STAR, ("z", 45)).on("rightHand", -5.4, r.hand - 0.4, -5, 7, 0.6, 0.6, GOLD, ("z", 45))
    return r


def celestial_automaton():
    r = Rig(leg=13, torso=15, shoulder=10, arm=17, hip=4)
    t = r.top
    r.limb(4, 6, 13, 3.6, GOLD, "Leg")
    r.limb(4, 0, 7, 6, IVORY, "Shin")
    r.both((-7.4, 0, -5), (-0.8, 2, 3.4), GOLD, "Shin")
    r.on("body", 0, 11.6, 0, 11, 3.6, 7, GOLD).on("body", 0, 15, 0, 7, 3, 5, DARK).on("body", 0, 17.4, 0, 17, 10.6, 10, IVORY)
    # Mostrador no peito: um céu em miniatura.
    r.on("body", 0, 18.6, -5.2, 9, 8, 0.9, GOLD).on("body", 0, 19.4, -5.7, 7, 6.4, 0.7, STAR_SKIN).on("body", 0, 21.4, -6.1, 2, 2, 0.7, CRYSTAL_GLOW, ("z", 45))
    for x, y in ((-2.4, 20), (2.2, 24), (2.6, 20.4)):
        r.on("body", x, y, -6.1, 0.8, 0.8, 0.5, STAR)
    r.on("body", 0, 20, 5.4, 6, 6, 1.4, GOLD).on("body", 0, 21.6, 7.4, 1.4, 1.4, 4, GOLD).on("body", 0, 20.6, 9.2, 5.4, 3.4, 1, GOLD)
    r.both((-15.6, t - 5, -4.6), (-8, t + 1.4, 4.6), IVORY, "Arm")
    r.both((-16, t - 2.4, -5), (-7.8, t - 1, 5), GOLD, "Arm")
    r.limb(10, r.elbow - 0.4, r.arm_top - 2, 3, GOLD, "Arm")
    r.limb(10, r.hand + 1, r.elbow + 0.6, 6.4, IVORY, "Fore")
    r.limb(10, r.hand + 2, r.hand + 3.4, 7, GOLD, "Fore")
    r.limb(10, r.hand - 2.4, r.hand + 1.2, 5.6, GOLD, "Hand")
    r.on("head", 0, t + 0.6, 0, 8, 7.6, 8, IVORY).on("head", 0, t + 3.4, -4.2, 6.4, 2, 0.7, STAR_SKIN).on("head", 0, t + 3.9, -4.5, 1.8, 1.2, 0.6, STAR)
    for i in range(12):
        a = i * math.tau / 12
        r.on("head", math.cos(a) * 7.4, t + 4 + math.sin(a) * 7.4, 0, 2.2, 1.6, 1.4, GOLD if i % 3 else STAR, ("z", 45))
    held(r, (0, -1, -5, 1.7, 1.7, 20, GOLD), (0, -4, -15.6, 5, 8, 5, IVORY), (0, -3, -15.6, 5.6, 1.4, 5.6, GOLD), (0, 1.6, -15.6, 5.6, 1.4, 5.6, GOLD),
         (0, -1.6, -18.4, 2.4, 2.4, 0.9, STAR, ("z", 45)))
    return r


# Bichos

class Beast(Model):
    """Corpo na horizontal, de quatro ou seis patas. ``legs`` são as posições em z; ``spread`` afasta as patas do centro."""

    def __init__(self, height, length, spread, legs):
        super().__init__()
        self.height, self.length, self.spread = height, length, spread
        self.bones = {"root": (None, (0, 0, 0)), "body": ("root", (0, height, 0)), "head": ("body", (0, height, -length / 2)),
                      "jaw": ("head", (0, height - 1, -length / 2)), "tail": ("body", (0, height, length / 2))}
        self.legs = dict(zip(("Front", "Back", "Mid"), legs))
        for name, z in self.legs.items():
            for side, x in (("right", -1), ("left", 1)):
                self.bones[side + name] = ("root", (x * spread, height, z))

    def on(self, bone, x, y, z, w, h, d, material, rotation=None, origin=None):
        return self.center(x, y, z, w, h, d, material, rotation, origin, bone)

    def pair(self, bone, x, y, z, w, h, d, material, rotation=None):
        """Peça e reflexo no mesmo osso, com x para a direita do mob."""
        for side in (-1, 1):
            turned = rotation if rotation is None or side < 0 or rotation[0] == "x" else (rotation[0], -rotation[1])
            self.on(bone, side * x, y, z, w, h, d, material, turned)
        return self

    def leg(self, name, x, y, z, w, h, d, material, rotation=None):
        """Peça nas duas patas ``name``; x e z contam a partir da junta."""
        for side, word in ((-1, "right"), (1, "left")):
            turned = rotation if rotation is None or side < 0 or rotation[0] == "x" else (rotation[0], -rotation[1])
            self.on(word + name, side * (self.spread + x), y, self.legs[name] + z, w, h, d, material, turned)
        return self


def bone_crawler():
    m = Beast(height=6, length=11, spread=3.4, legs=(-4, 4.4, 0.2))
    for i, z in enumerate((-4.6, -2.4, -0.2, 2, 4.2)):
        m.on("body", 0, 6.6, z, 1.8, 1.8, 1.8, BONE).on("body", 0, 8.2, z, 0.9, 1.6, 1, BONE)
        wide = 7.6 - abs(i - 1.4) * 0.9
        m.on("body", 0, 5.8, z, wide, 0.8, 0.9, BONE)
        m.pair("body", wide / 2, 3.4, z, 0.8, 3, 0.9, BONE, ("z", 22.5))
    m.on("body", 0, 4, -0.6, 2.6, 2.4, 4, SOUL)
    m.on("head", 0, 4.6, -9, 6.4, 5, 6.6, BONE).pair("head", 1.7, 6.4, -12.4, 1.8, 1.6, 0.6, PUPIL).pair("head", 1.7, 6.8, -12.7, 0.9, 0.9, 0.5, SOUL)
    m.on("jaw", 0, 3.2, -9.4, 5, 1.4, 6, BONE)
    for x in (-1.8, -0.6, 0.6, 1.8):
        m.on("jaw", x, 4.2, -12, 0.7, 1.2, 0.6, IVORY)
    for name in m.legs:
        m.leg(name, 2.4, 6.4, 0, 5.4, 1.4, 1.4, BONE, ("z", -22.5)).leg(name, 5.2, 0, 0, 1.2, 7.4, 1.2, BONE, ("z", -22.5))
        m.leg(name, 5.2, 6.4, 0, 1.9, 1.9, 1.9, BONE)
    m.on("tail", 0, 6.4, 7, 1.4, 1.4, 4, BONE).on("tail", 0, 6.8, 10, 1, 1, 3, BONE, ("x", 22.5))
    return m


def ember_hound():
    m = Beast(height=10, length=15, spread=2.8, legs=(-5, 5.6))
    m.on("body", 0, 8, -3, 8, 8, 8, FUR).on("body", 0, 8.6, 4, 6.4, 6, 7, FUR).on("body", 0, 9.6, 0.4, 7, 5.6, 4, FUR)
    for z, tall in ((-6, 3.4), (-3.4, 4.4), (-0.6, 3.4), (2.2, 2.8), (5, 2)):
        m.on("body", 0, 15 - max(0, z) * 0.3, z, 1.2, tall, 2, LAVA, ("x", 22.5))
    m.pair("body", 4, 9.6, -3, 0.6, 1.4, 5, LAVA).pair("body", 3.4, 10, 3.6, 0.5, 1.2, 3.4, LAVA)
    m.on("head", 0, 10, -10, 6, 5.6, 6, FUR).on("head", 0, 10.6, -14.6, 3.6, 2.8, 5, FUR).on("head", 0, 12.2, -17, 1.6, 1.2, 0.7, DARK)
    m.pair("head", 1.8, 13.2, -13.1, 1.2, 1, 0.5, LAVA).pair("head", 2.2, 15, -8.6, 1.6, 3.4, 1.2, FUR, ("z", 22.5))
    m.on("jaw", 0, 9, -13.6, 3.2, 1.4, 6, FUR).on("jaw", 0, 10.1, -13.4, 2.2, 0.5, 4.6, LAVA)
    m.pair("head", 1.3, 9.6, -16.6, 0.6, 1.4, 0.6, IVORY)
    for name in m.legs:
        m.leg(name, 0.2, 4.4, 0, 2.8, 6.4, 3.4, FUR).leg(name, 0.2, 0, 0.6 if name == "Back" else 0, 2, 5, 2, FUR).leg(name, 0.2, 0, -0.8, 2.6, 1.3, 3.4, BASALT)
        m.leg(name, 0.2, 2.6, 0, 2.3, 0.8, 2.3, LAVA)
    m.on("tail", 0, 11.6, 9.4, 1.8, 1.8, 5, FUR, ("x", 22.5)).on("tail", 0, 13, 13, 2.2, 2.2, 4, LAVA, ("x", 22.5))
    return m


def walking_censer():
    m = Beast(height=11, length=6, spread=4.4, legs=(-3.4, 3.4))
    # Turíbulo de ouro sobre pernas de ferro, com brasas dentro.
    m.on("body", 0, 9, 0, 11, 2, 11, GOLD).on("body", 0, 11, 0, 13, 6, 13, GOLD).on("body", 0, 16.8, 0, 14, 1.4, 14, BASALT)
    m.on("body", 0, 18, 0, 9.6, 2.4, 9.6, LAVA)
    for x in (-1, 1):
        for z in (-1, 1):
            m.on("body", x * 5, 18, z * 5, 1.6, 5, 1.6, GOLD)
    m.on("body", 0, 22.6, 0, 12.4, 1.4, 12.4, GOLD).on("body", 0, 24, 0, 8, 2, 8, GOLD).on("body", 0, 26, 0, 4, 2, 4, GOLD).on("body", 0, 27.6, 0, 1.6, 2.4, 1.6, LAVA, ("z", 45))
    # A grade da frente é o rosto; as frestas são os olhos e a boca.
    m.pair("body", 2.8, 13.4, -6.7, 2.4, 1.8, 0.6, LAVA, ("z", 22.5))
    for x in (-3, -1, 1, 3):
        m.on("body", x, 11.4, -6.7, 1.2, 1.2, 0.6, LAVA)
    m.pair("body", 6.7, 12.4, 0, 0.6, 3, 7, LAVA)
    for name in m.legs:
        back = 1 if name == "Back" else -1
        m.leg(name, 1.4, 6, back * 1.4, 2.4, 5, 2.4, IRON, ("z", 22.5)).leg(name, 2.6, 0, back * 2.2, 1.8, 7, 1.8, IRON).leg(name, 2.6, 0, back * 2.2 - 0.6, 3, 1.2, 4, GOLD)
    for y in range(4):
        m.on("tail", 0, 12 - y * 1.8, 8 + y * 0.4, 1.2, 1.4, 0.8 if y % 2 else 1.6, IRON)
    m.on("tail", 0, 3.4, 9.6, 2.6, 2.4, 2.6, CRIMSON)
    return m


def devourer():
    m = Beast(height=11, length=15, spread=4, legs=(-5, 6))
    m.on("body", 0, 7, -2.4, 12, 11, 10, MAW).on("body", 0, 8, 5, 9, 8, 7, MAW)
    for z, tall in ((-6, 5), (-2.4, 6.4), (1.4, 5), (5, 3.4)):
        m.on("body", 0, 17 - max(0, z) * 0.4, z, 1.6, tall, 2.4, VOID_GLOW if z in (-2.4, 5) else VOID, ("x", 22.5))
    m.pair("body", 6, 11, -2, 0.7, 1.4, 6, VOID_GLOW, ("x", 22.5))
    # Quase só boca: o focinho abre em duas metades cheias de dentes.
    m.on("head", 0, 11, -13.4, 12, 6.4, 12, MAW).on("head", 0, 10.6, -13, 9.6, 0.8, 10, VOID_GLOW)
    m.on("jaw", 0, 5.4, -13, 11, 3.6, 12, MAW)
    for i, x in enumerate((-4.6, -2.8, -1, 1, 2.8, 4.6)):
        m.on("head", x, 8.8, -18.9, 1, 2.4, 1, IVORY).on("jaw", x * 0.92, 8.6, -18.4, 1, 1.8 + i % 2, 1, IVORY)
    for z in (-16, -13, -10):
        m.pair("head", 5.3, 9, z, 1, 2.2, 1, IVORY).pair("jaw", 4.9, 8.6, z + 1.2, 1, 2, 1, IVORY)
    m.pair("head", 4, 16.8, -15, 1.8, 1.4, 1.8, VOID_GLOW).pair("head", 2, 17, -11.6, 1.2, 1, 1.2, VOID_GLOW)
    m.pair("head", 5.6, 16, -8.6, 1.6, 6, 1.6, VOID, ("z", 22.5))
    for name in m.legs:
        m.leg(name, 1, 4.6, 0, 4.4, 7, 5, MAW).leg(name, 1, 0, 0.4, 3, 5.6, 3, MAW)
        for x in (-1.2, 0, 1.2):
            m.leg(name, 1 + x, 0, -2, 0.8, 1.2, 2.4, IVORY)
    m.on("tail", 0, 10, 10.6, 4, 4, 6, MAW).on("tail", 0, 10.6, 15.4, 2.4, 2.4, 6, MAW).on("tail", 0, 10.4, 19, 3, 3, 3, VOID_GLOW, ("z", 45))
    return m


def crystal_crab():
    m = Beast(height=7, length=10, spread=6, legs=(-4, 4.6, 0.4))
    m.on("body", 0, 4.4, 0, 14, 5, 11, STAR_SKIN).on("body", 0, 9, 0.4, 11.4, 2.4, 9, STAR_SKIN).on("body", 0, 4, 0, 12, 1, 9.4, IVORY)
    # Um jardim de cristais no casco.
    for x, z, w, tall, angle in ((0, 0.6, 3, 10, 0), (-3.4, -0.6, 2.4, 7, 22.5), (3.4, 1.4, 2.4, 7.4, -22.5), (-2, 3.4, 2, 6, 22.5), (2.4, -2.4, 1.8, 5, -22.5),
                                 (5, -0.6, 1.6, 4, -45), (-5.2, 2, 1.6, 4, 45)):
        m.on("body", x, 10, z, w, tall, w, CRYSTAL_GLOW if w in (3, 1.8) else CRYSTAL, ("z", angle) if angle else None)
    m.pair("head", 2, 9, -6, 0.8, 3.4, 0.8, STAR_SKIN).pair("head", 2, 12, -6, 1.7, 1.7, 1.7, STAR)
    m.on("jaw", 0, 5, -6, 4, 1.6, 1.4, IVORY).pair("jaw", 1.4, 4, -6.4, 0.8, 1.8, 0.8, IVORY)
    for name in ("Back", "Mid"):
        m.leg(name, 3.4, 6, 0, 6, 1.8, 1.8, STAR_SKIN, ("z", -22.5)).leg(name, 6.4, 0, 0, 1.4, 7, 1.4, IVORY, ("z", -22.5))
    # As patas da frente são garras.
    m.leg("Front", 2.4, 5.4, -1.6, 5, 2.4, 2.4, STAR_SKIN, ("y", 22.5)).leg("Front", 4, 4.4, -6.4, 5, 5, 6, STAR_SKIN).leg("Front", 2.8, 5, -11.4, 1.8, 3.6, 5, CRYSTAL)
    m.leg("Front", 5.6, 5, -11.4, 1.8, 3.6, 5, CRYSTAL).leg("Front", 4, 9, -6.4, 3, 1.2, 4, CRYSTAL_GLOW)
    m.on("tail", 0, 5, 6, 5, 2, 1.6, STAR_SKIN)
    return m


# Voadores

class Floater(Model):
    """Corpo solto no ar. O pivô do corpo é o centro, então ele gira em volta de si."""

    def __init__(self, middle, wing=3, back=4):
        super().__init__()
        self.middle = middle
        self.bones = {"root": (None, (0, 0, 0)), "body": ("root", (0, middle, 0)), "head": ("body", (0, middle, 0)),
                      "jaw": ("head", (0, middle, 0)), "rightWing": ("body", (-wing, middle, 0)), "leftWing": ("body", (wing, middle, 0)),
                      "tail": ("body", (0, middle, back)), "tail2": ("tail", (0, middle, back + 6))}

    def on(self, bone, x, y, z, w, h, d, material, rotation=None, origin=None):
        """y conta a partir do meio do corpo."""
        return self.center(x, self.middle + y, z, w, h, d, material, rotation, origin, bone)

    def pair(self, bone, x, y, z, w, h, d, material, rotation=None):
        for side in (-1, 1):
            turned = rotation if rotation is None or side < 0 or rotation[0] == "x" else (rotation[0], -rotation[1])
            self.on(bone, side * x, y, z, w, h, d, material, turned)
        return self

    def wings(self, x, y, z, w, h, d, material, rotation=None):
        for side, bone in ((-1, "rightWing"), (1, "leftWing")):
            turned = rotation if rotation is None or side < 0 or rotation[0] == "x" else (rotation[0], -rotation[1])
            self.on(bone, side * x, y, z, w, h, d, material, turned)
        return self


def wailing_soul():
    m = Floater(middle=14, wing=4.4, back=1)
    m.on("body", 0, -4, 0, 8, 8, 5.4, SHROUD).on("body", 0, -1.6, -2.9, 3, 3, 0.7, SOUL, ("z", 45)).on("body", 0, 2.6, 0, 10, 2.4, 6.4, SHROUD)
    for i, x in enumerate((-3, -1, 1, 3)):
        m.on("body", x, -9 - i % 2 * 2.4, 0.4, 2, 6 + i % 2 * 2.4, 3.4, SHROUD).on("body", x, -11.4 - i % 2 * 2, 0.6, 1.1, 3, 1.4, SOUL)
    m.on("head", 0, 4.6, 0, 6.8, 7, 6.6, BONE).on("head", 0, 5, 0.8, 8, 7.8, 7, SHROUD).on("head", 0, 11.6, 1.6, 5, 2.4, 5, SHROUD)
    m.pair("head", 1.6, 7.6, -3.5, 1.8, 2.4, 0.6, PUPIL).pair("head", 1.6, 8, -3.8, 0.9, 1, 0.5, SOUL)
    m.on("jaw", 0, 3.4, -2.6, 3.4, 2.4, 1.8, PUPIL).on("jaw", 0, 2.6, -2.6, 4.4, 1.2, 2.4, BONE)
    m.wings(5.6, -3, -1.6, 2.6, 6, 3, SHROUD, ("z", 22.5)).wings(6.6, -4.4, -4.6, 1.8, 1.8, 6, BONE)
    for x in (-0.7, 0.1, 0.9):
        m.wings(6.5 + x, -4.8, -8.4, 0.5, 0.6, 2.6, BONE)
    m.on("tail", 0, -14, 1.4, 1.6, 4, 1.6, SOUL)
    return m


def living_grimoire():
    m = Floater(middle=8, wing=0.8, back=2)
    # A lombada é o corpo; as capas são as asas.
    m.on("body", 0, -6, 1.6, 2.4, 12, 1.8, LEATHER).on("body", 0, -5, 2.4, 2.8, 1, 0.8, GOLD).on("body", 0, 4, 2.4, 2.8, 1, 0.8, GOLD)
    m.wings(5, -6, 0.8, 9, 12, 1.2, ROBE, ("y", 22.5)).wings(4.6, -5.2, -0.4, 8, 10.4, 1.4, PAPER, ("y", 22.5))
    m.wings(8.6, 4, 0.2, 2.6, 2.6, 1.8, GOLD, ("y", 22.5)).wings(8.6, -6.4, 0.2, 2.6, 2.6, 1.8, GOLD, ("y", 22.5))
    # Olhos e dentes no meio das páginas.
    m.wings(4.4, 0.6, -1.4, 3, 3, 0.7, PUPIL, ("y", 22.5)).wings(4.4, 1.2, -1.7, 1.6, 1.8, 0.6, ARCANE, ("y", 22.5))
    for i in range(4):
        m.wings(1.4 + i * 1.8, -2.8, -1.4, 1, 1.8 - i * 0.2, 0.8, IVORY, ("y", 22.5))
    m.on("tail", 0, -10, 1.4, 1.4, 5, 0.5, CRIMSON).on("tail", 0, -10.8, 1.4, 1.6, 1.2, 0.8, ARCANE, ("z", 45))
    for x, y in ((-4, 8), (3.4, 9.4), (0, 7.4)):
        m.on("body", x, y, 0, 1.3, 1.3, 0.6, ARCANE, ("z", 45))
    return m


def living_spark():
    m = Floater(middle=8, wing=3, back=2)
    m.on("body", 0, -3, 0, 6, 6, 6, LAVA).on("body", 0, -3.6, 0, 5, 7.2, 5, MAGMA, ("z", 45)).pair("body", 1.7, 0, -3.8, 1.7, 1.6, 0.7, PUPIL).on("body", 0, -2, -3.7, 3, 0.9, 0.6, PUPIL)
    for x, z, tall, a in ((0, 0, 6, 0), (-2, 1, 4.4, 22.5), (2, 1, 4.4, -22.5), (0, 2.4, 3.4, 0)):
        m.on("body", x, 2.6, z, 1.8, tall, 1.8, LAVA, ("z", a) if a else None)
    # Lascas de basalto em órbita.
    m.wings(5.4, -1.4, 0, 2, 3, 2, BASALT, ("z", 22.5)).wings(6.6, 1.4, -2, 1.4, 1.8, 1.4, BASALT, ("z", 45)).wings(5.8, -3.6, 2, 1.4, 1.8, 1.4, LAVA, ("z", 45))
    m.on("tail", 0, -5.6, 1.4, 2.4, 3, 2.4, LAVA, ("z", 45)).on("tail2", 0, -8, 1.8, 1.4, 2.6, 1.4, LAVA, ("z", 45))
    return m


def charred_gargoyle():
    m = Floater(middle=13, wing=4, back=4)
    m.on("body", 0, -5, 0, 7, 5, 6, BASALT).on("body", 0, -0.6, -0.4, 9.6, 6.4, 7, BASALT).on("body", 0, 0.6, -4.1, 3, 3, 0.7, LAVA, ("z", 45))
    m.pair("body", 3, -1, -4, 0.8, 4, 0.6, LAVA, ("z", 22.5))
    m.on("head", 0, 5, -3, 6, 5.4, 6, BASALT).on("head", 0, 5.4, -7, 4, 2.6, 3, BASALT).pair("head", 1.7, 7.6, -6.1, 1.3, 1, 0.6, LAVA)
    m.pair("head", 2.6, 9.6, -1.6, 1.5, 5, 1.5, BONE, ("z", 22.5)).on("jaw", 0, 4, -6.4, 3.4, 1.2, 4, BASALT).pair("jaw", 1.2, 5, -8, 0.6, 1.3, 0.6, IVORY)
    # Asas furadas pelo fogo.
    m.wings(9, 3.4, 2, 11, 1.6, 1.6, BASALT, ("z", -22.5)).wings(7, -2, 2.4, 3.4, 7, 0.7, FUR).wings(10.8, -0.6, 2.4, 3.4, 7.4, 0.7, FUR).wings(14.4, 1.6, 2.4, 3, 6.6, 0.7, FUR)
    m.wings(8.9, -1.4, 2.4, 0.7, 6, 0.9, LAVA).wings(12.7, 0.4, 2.4, 0.7, 6, 0.9, LAVA).wings(15, 7, 2, 1.2, 2.6, 1.2, IVORY)
    m.pair("body", 2.4, -9, -1, 2.4, 5, 2.4, BASALT, ("x", 22.5)).pair("body", 2.4, -10.4, -2.6, 2.8, 1.6, 3.6, BASALT)
    m.on("tail", 0, -4, 6, 2, 2, 5, BASALT).on("tail2", 0, -4, 11, 1.4, 1.4, 5, BASALT).on("tail2", 0, -4.6, 14, 2.6, 2.6, 2, LAVA, ("z", 45))
    return m


def wandering_eye():
    m = Floater(middle=9, wing=5, back=3)
    m.on("head", 0, -5, 0, 10, 10, 10, EYE).on("head", 0, -4, 0, 11.4, 8, 8, EYE).on("head", 0, -4, 0, 8, 8, 11.4, EYE)
    m.on("head", 0, -3, -5.6, 6, 6, 0.9, VOID_GLOW).on("head", 0, -2.4, -6, 2, 4.8, 0.7, PUPIL)
    # Pálpebras de placa e veias atrás.
    m.on("head", 0, 3.6, -0.4, 11.4, 3, 11, VOID, ("x", 22.5)).on("head", 0, -6.4, 0, 10.6, 2.6, 10.4, VOID)
    for x in (-3, 0, 3):
        m.on("head", x, 5.6, -1, 1.2, 3.4 + (x == 0) * 1.6, 1.4, VOID)
    m.wings(7, -1, 1, 3, 2, 2, VOID).wings(9, -0.4, 0.4, 1.6, 6, 1.6, VOID, ("z", 22.5)).wings(9.6, -5.4, 0.4, 1.4, 5, 1.4, VOID, ("z", -22.5))
    for i, x in enumerate((-2.6, 0, 2.6)):
        m.on("tail", x, -2 - i % 2 * 2, 7, 1.3, 1.3, 6, MAW).on("tail2", x, -2 - i % 2 * 2, 12, 0.9, 0.9, 5, VOID_GLOW)
    return m


def serpent_hatchling():
    m = Floater(middle=7, wing=2.4, back=3)
    m.on("body", 0, -2.4, 0, 5, 5, 8, STAR_SKIN).on("body", 0, -3, 0, 3.6, 1, 7.4, IVORY).pair("body", 2.5, -0.8, 0, 0.6, 1.4, 4, STAR)
    m.on("head", 0, -2.6, -7.4, 6.6, 5, 7, STAR_SKIN).on("head", 0, -2, -12, 4.6, 3, 3.4, STAR_SKIN).on("head", 0, 2, -8, 3.6, 1, 7, IVORY)
    m.pair("head", 3.1, 0, -9, 0.8, 1.8, 2.2, STAR).pair("head", 2.8, 1.8, -4.4, 1.2, 1.2, 5, IVORY, ("x", 22.5)).pair("head", 1.6, -3.6, -12.8, 0.8, 2, 0.8, IVORY)
    m.on("jaw", 0, -4, -9.4, 4.4, 1.4, 7, STAR_SKIN)
    m.wings(7, 1, 0, 9, 0.9, 1.6, IVORY, ("z", -22.5)).wings(7, 1, 3.4, 8, 0.6, 5.6, STAR, ("z", -22.5))
    m.on("tail", 0, -2, 6, 4, 4, 6, STAR_SKIN).on("tail", 0, 1.4, 6, 1, 1.6, 4, STAR, ("x", 22.5)).on("tail2", 0, -1.4, 12, 2.8, 2.8, 6.4, STAR_SKIN)
    m.on("tail2", 0, -0.4, 17, 0.8, 0.8, 5, STAR).on("tail2", 0, -2.4, 17, 0.6, 5, 4, STAR)
    return m


MOBS = {f.__name__: f for f in (
    grave_soldier, gravedigger, wailing_soul, bone_crawler, corrupted_apprentice, enchanted_armor, living_grimoire, homunculus,
    infernal_smith, ember_hound, slag_golem, living_spark, ash_acolyte, flagellant, charred_gargoyle, walking_censer,
    void_sentinel, wandering_eye, devourer, rift_weaver, lost_astronomer, celestial_automaton, serpent_hatchling, crystal_crab)}


# Animações

O = (0, 0, 0)
STAND = {**{part: O for part in ("root", "root.pos", "body", "head", "rightHand", "rightLeg", "leftLeg", "rightShin", "leftShin", "cape")},
         "rightArm": (-14, 0, 5), "leftArm": (-6, 0, -5), "rightFore": (-20, 0, 0), "leftFore": (-16, 0, 0)}


def step(side):
    """Um dos dois extremos do passo."""
    return {**STAND, "rightLeg": (side * 34, 0, 0), "leftLeg": (side * -34, 0, 0), "rightShin": (12 + side * 8, 0, 0), "leftShin": (12 - side * 8, 0, 0),
            "leftArm": (-6 + side * 30, 0, -5), "rightArm": (-20 - side * 14, 0, 5), "body": (6, side * 5, 0), "cape": (14, 0, 0)}


HUMANOID = {
    "idle": animation({0: STAND, 25: {"body": (3, 0, 0), "head": (-3, 5, 0), "rightArm": (-18, 0, 7), "leftArm": (-10, 0, -7), "cape": (5, 0, 0)}, 50: STAND}, loop=True),
    "walk": animation({0: step(1), 5: {"root.pos": (0, 0.8, 0)}, 10: {**step(-1)}, 15: {"root.pos": (0, 0.8, 0)}, 20: step(1)}, loop=True),
    "spawn": animation({0: {**STAND, "root.pos": (0, -26, 0), "body": (40, 0, 0), "head": (30, 0, 0)}, 12: {"root.pos": (0, -4, 0), "body": (34, 0, 0)},
                        16: {"root.pos": O, "body": (-10, 0, 0), "head": (-14, 0, 0)}, 20: STAND}),
    "slash": animation({0: STAND, 6: {"rightArm": (-120, 40, 0), "rightFore": (-20, 0, 0), "body": (-4, -34, 0), "head": (0, 26, 0), "rightLeg": (14, 0, 0), "leftLeg": (-18, 0, 0)},
                        8: {"rightArm": (-126, 46, 0), "body": (-5, -38, 0)},
                        11: {"rightArm": (-50, -46, 0), "rightFore": (-6, 0, 0), "rightHand": (24, 0, 0), "body": (12, 36, 0), "head": (0, -24, 0)},
                        14: {"rightArm": (-44, -52, 0), "body": (12, 38, 0)}, 20: STAND}),  # 10
    "flurry": animation({0: STAND, 7: {"rightArm": (-120, 40, 0), "leftArm": (-40, 0, -40), "body": (-4, -34, 0), "head": (0, 26, 0)},
                         11: {"rightArm": (-50, -46, 0), "leftArm": (-120, -40, 0), "body": (10, 30, 0), "head": (0, -20, 0)},
                         17: {"rightArm": (-10, 0, 30), "leftArm": (-50, 46, 0), "body": (12, -34, 0), "head": (0, 24, 0)},
                         20: {"leftArm": (-44, 50, 0), "body": (12, -36, 0)}, 26: STAND}),  # 10 e 16
    "overhead": animation({0: STAND, 9: {"rightArm": (-168, -10, 0), "leftArm": (-160, 24, 0), "rightFore": (-16, 0, 0), "leftFore": (-20, 0, 0), "body": (-20, 0, 0), "head": (8, 0, 0)},
                           13: {"rightArm": (-176, -10, 0), "leftArm": (-168, 24, 0), "body": (-24, 0, 0)},
                           15: {"rightArm": (-46, -14, 0), "leftArm": (-42, 28, 0), "rightHand": (20, 0, 0), "body": (36, 0, 0), "head": (-18, 0, 0), "root.pos": (0, -2, -2),
                                "rightLeg": (20, 0, 0), "leftLeg": (-40, 0, 0), "leftShin": (34, 0, 0)},
                           21: {"rightArm": (-44, -14, 0), "leftArm": (-40, 28, 0), "body": (34, 0, 0), "root.pos": (0, -2, -2)}, 28: STAND}),  # 15
    "thrust": animation({0: STAND, 8: {"rightArm": (30, 14, 8), "rightFore": (-64, 0, 0), "rightHand": (34, 0, 0), "leftArm": (-60, 10, 0), "body": (4, -36, 0), "head": (0, 30, 0)},
                         11: {"rightArm": (-88, -20, 0), "rightFore": O, "rightHand": (86, 0, 0), "leftArm": (30, 0, -16), "body": (14, 32, 0), "head": (0, -26, 0),
                              "root.pos": (0, -1, -4), "rightLeg": (24, 0, 0), "leftLeg": (-34, 0, 0)},
                         15: {"rightArm": (-86, -20, 0), "rightHand": (84, 0, 0), "body": (12, 30, 0), "root.pos": (0, -1, -4)}, 22: STAND}),  # 11
    "cast": animation({0: STAND, 8: {"rightArm": (-150, 0, 10), "leftArm": (-140, 0, -14), "body": (-10, 0, 0), "head": (-14, 0, 0)},
                       14: {"rightArm": (-160, 0, 12), "leftArm": (-150, 0, -18), "body": (-13, 0, 0), "head": (-18, 0, 0), "cape": (18, 0, 0)},
                       16: {"rightArm": (-84, -8, 0), "leftArm": (-78, 10, 0), "body": (14, 0, 0), "head": (0, 0, 0)},
                       20: {"rightArm": (-82, -8, 0), "leftArm": (-76, 10, 0), "body": (12, 0, 0)}, 28: STAND}),  # 16
    "death": animation({0: STAND, 6: {"body": (-18, 12, 0), "head": (-24, 0, 0), "rightArm": (10, 0, 30), "leftArm": (10, 0, -30)},
                        18: {"root": (-84, 0, 0), "root.pos": (0, 2, 0), "body": O, "rightArm": (-10, 0, 40), "leftArm": (-10, 0, -40)}}, hold=True),
}

LEGS = ("rightFront", "leftFront", "rightBack", "leftBack", "rightMid", "leftMid")
CROUCH = {**{part: O for part in ("root", "root.pos", "body", "head", "jaw", "tail", *LEGS)}}


def trot(side):
    swing = {leg: (side * (30 if i % 2 == (1 < i < 4) else -30), 0, 0) for i, leg in enumerate(LEGS)}
    return {**CROUCH, **swing, "body": (0, 0, side * 3), "tail": (0, side * 16, 0)}


BEAST = {
    "idle": animation({0: CROUCH, 25: {"body": (1, 0, 0), "head": (4, 6, 0), "jaw": (8, 0, 0), "tail": (0, 12, 0)}, 50: CROUCH}, loop=True),
    "walk": animation({0: trot(1), 4: {"root.pos": (0, 0.8, 0)}, 8: {**trot(-1)}, 12: {"root.pos": (0, 0.8, 0)}, 16: trot(1)}, loop=True),
    "spawn": animation({0: {**CROUCH, "root.pos": (0, -18, 0), "head": (30, 0, 0)}, 12: {"root.pos": (0, -3, 0)}, 16: {"root.pos": O, "body": (-10, 0, 0), "head": (-20, 0, 0), "jaw": (36, 0, 0)}, 20: CROUCH}),
    "bite": animation({0: CROUCH, 5: {"root.pos": (0, -1, 3), "head": (-18, 0, 0), "jaw": (44, 0, 0), "rightFront": (24, 0, 0), "leftFront": (24, 0, 0)},
                       8: {"root.pos": (0, 0, -5), "head": (12, 0, 0), "jaw": (-4, 0, 0), "rightFront": (-44, -12, 0), "leftFront": (-44, 12, 0)},
                       11: {"root.pos": (0, 0, -4), "head": (10, 0, 0), "jaw": O}, 16: CROUCH}),  # 8
    "leap": animation({0: CROUCH, 8: {"root.pos": (0, -3, 3), "body": (10, 0, 0), "head": (-20, 0, 0), "rightBack": (-30, 0, 0), "leftBack": (-30, 0, 0), "rightFront": (20, 0, 0), "leftFront": (20, 0, 0)},
                       12: {"root.pos": O, "body": (-18, 0, 0), "head": (-6, 0, 0), "jaw": (46, 0, 0), "rightFront": (-70, 0, 0), "leftFront": (-70, 0, 0), "rightBack": (50, 0, 0), "leftBack": (50, 0, 0)},
                       19: {"body": (14, 0, 0), "jaw": (30, 0, 0), "rightFront": (-30, 0, 0), "leftFront": (-30, 0, 0)}, 28: CROUCH}),  # 10
    "burst": animation({0: CROUCH, 9: {"root.pos": (0, -3, 0), "body": (-8, 0, 0)}, 12: {"root.pos": (0, 3, 0), "body": (6, 0, 0), "jaw": (40, 0, 0), "rightFront": (-40, 0, 0), "leftFront": (-40, 0, 0)},
                        16: {"root.pos": O}, 26: CROUCH}),  # 12
    "death": animation({0: CROUCH, 6: {"body": (-10, 0, 8), "jaw": (40, 0, 0)}, 18: {"root": (0, 0, 88), "root.pos": (0, 3, 0), "rightFront": (30, 0, 0), "leftFront": (-20, 0, 0),
                                                                                "rightBack": (-20, 0, 0), "leftBack": (30, 0, 0)}}, hold=True),
}

DRIFT = {part: O for part in ("root", "root.pos", "body", "head", "jaw", "rightWing", "leftWing", "tail", "tail2")}


def flap(angle):
    return {"rightWing": (0, 0, -angle), "leftWing": (0, 0, angle)}


FLOATER = {
    "idle": animation({0: {**DRIFT, **flap(16)}, 6: flap(-22), 12: {**flap(16), "root.pos": (0, 1.6, 0), "tail": (14, 8, 0), "tail2": (12, 8, 0)}, 18: flap(-22),
                       24: {**DRIFT, **flap(16)}}, loop=True),
    "spawn": animation({0: {**DRIFT, "root.pos": (0, -18, 0), "body": (0, 360, 0), **flap(60)}, 16: {"root.pos": (0, 2, 0), "body": O, **flap(-30)}, 20: DRIFT}),
    "shoot": animation({0: DRIFT, 9: {"root.pos": (0, 1, 3), "body": (-18, 0, 0), "jaw": (30, 0, 0), "rightWing": (0, 30, -40), "leftWing": (0, -30, 40)},
                        12: {"root.pos": (0, 0, -3), "body": (16, 0, 0), "jaw": (44, 0, 0), "rightWing": (0, -30, 20), "leftWing": (0, 30, -20)}, 22: DRIFT}),  # 12
    "dive": animation({0: DRIFT, 10: {"root.pos": (0, 3, 3), "body": (-34, 0, 0), **flap(60)}, 13: {"root.pos": O, "body": (34, 0, 0), "jaw": (46, 0, 0), "rightWing": (0, 50, -10), "leftWing": (0, -50, 10)},
                       22: {"body": (26, 0, 0), "jaw": (30, 0, 0)}, 28: DRIFT}),  # 12
    "death": animation({0: DRIFT, 8: {"body": (-30, 60, 20), **flap(50)}, 18: {"root.pos": (0, -8, 0), "body": (70, 160, 40), **flap(-60)}}, hold=True),
}

if __name__ == "__main__":
    for name, build in MOBS.items():
        model = build()
        model.write_geo(f"entity/{name}", model.bones)
        save_json({"parent": "minecraft:item/template_spawn_egg"}, f"models/item/{name}_spawn_egg.json")
    for name, table in (("humanoid", HUMANOID), ("beast", BEAST), ("floater", FLOATER)):
        save_json({"format_version": "1.8.0", "animations": table}, f"animations/mob_{name}.animation.json")
