#!/usr/bin/env python3
"""Gera os ícones das habilidades novas e das 24 magias. Uso: python3 tools/gerar_icones.py (requer Pillow).

Cada ícone é uma lista de formas em uma grade de 16x16. O contorno escuro é automático.
"""
import math

from PIL import Image, ImageDraw

from modelagem import rgb, save_image

ZOOM = 16
OUTLINE = (20, 14, 28, 255)
PALETTES = {
    # fundo escuro, fundo claro, sombra, cor, luz, brilho
    "fire": ("#2a0c08", "#5a1c0c", "#b02c08", "#f8701a", "#ffb93c", "#fff4b8"),
    "ice": ("#0a1c34", "#16405e", "#2a74b0", "#5cbcf4", "#a8e6ff", "#ffffff"),
    "lightning": ("#211a40", "#3e3470", "#a87808", "#f8cc20", "#fff07a", "#ffffff"),
    "void": ("#0c0418", "#2a1048", "#5a1c98", "#a040f0", "#dc94ff", "#ffeaff"),
    "steel": ("#1c1a26", "#3a3648", "#626a84", "#a8b2cc", "#e2e8f6", "#ffffff"),
    "earth": ("#201610", "#443022", "#6e4a2c", "#b07a44", "#e8b870", "#fff0c8"),
    "soul": ("#081c1a", "#123c36", "#1f7a62", "#48d0a0", "#a4f8d0", "#f0fff8"),
}


def poly(color, *points):
    return lambda draw: draw.polygon([(x * ZOOM, y * ZOOM) for x, y in points], fill=color)


def disc(color, x, y, r, r2=None):
    r2 = r2 or r
    return lambda draw: draw.ellipse([(x - r) * ZOOM, (y - r2) * ZOOM, (x + r) * ZOOM, (y + r2) * ZOOM], fill=color)


def line(color, width, *points):
    return lambda draw: draw.line([(x * ZOOM, y * ZOOM) for x, y in points], fill=color, width=int(width * ZOOM), joint="curve")


def arc(color, width, x, y, r, start, end):
    return lambda draw: draw.arc([(x - r) * ZOOM, (y - r) * ZOOM, (x + r) * ZOOM, (y + r) * ZOOM], start, end,
                                 fill=color, width=int(width * ZOOM))


def group(*shapes):
    def draw_all(draw):
        for shape in shapes:
            shape(draw)
    return draw_all


# d: sombra, c: cor, l: luz, w: brilho
def flame(d, c, l, w, x=8, y=14, s=1.0):
    def p(*points):
        return [(x + a * s, y - b * s) for a, b in points]
    return group(poly(d, *p((-4.5, 0), (-5, 4), (-2.5, 7), (-2, 11.5), (1.5, 8.5), (3, 9.5), (5, 4), (4.5, 0))),
                 poly(c, *p((-3.4, 0), (-3.6, 3.5), (-1.4, 6), (-1, 9), (2, 6), (3.6, 3), (3.2, 0))),
                 poly(l, *p((-2, 0), (-1.8, 2.6), (0, 5.4), (2, 2.4), (1.8, 0))),
                 poly(w, *p((-1, 0), (0, 2.6), (1, 0))))


def crystal(c, l, x, top, bottom, width):
    waist = top + (bottom - top) * 0.35
    return group(poly(c, (x, top), (x + width, waist), (x, bottom), (x - width, waist)),
                 poly(l, (x, top), (x, bottom), (x - width, waist)))


def bolt(c, l, x=8, y=1, s=1.0):
    points = [(2, 0), (-3, 7.5), (0, 7.5), (-2, 14), (4, 5.5), (1, 5.5), (4, 0)]
    return group(poly(c, *[(x + a * s, y + b * s) for a, b in points]),
                 line(l, 0.9 * s, (x + 2.6 * s, y + 0.6 * s), (x - 1.4 * s, y + 6.6 * s)))


def blade(c, l, x1, y1, x2, y2, width):
    angle = math.atan2(y2 - y1, x2 - x1)
    px, py = -math.sin(angle) * width, math.cos(angle) * width
    return group(poly(c, (x1 + px, y1 + py), (x2, y2), (x1 - px, y1 - py)), poly(l, (x1 + px, y1 + py), (x2, y2), (x1, y1)))


def spiral(color, width, turns, start=0.0, reach=6.2):
    points = []
    for i in range(60):
        t = i / 59
        angle = start + t * turns * math.tau
        points.append((8 + math.cos(angle) * t * reach, 8 + math.sin(angle) * t * reach))
    return line(color, width, *points)


SPELLS = {
    "fire": {
        "fireball": lambda d, c, l, w: [poly(d, (1, 1), (8, 4), (4, 8)), poly(c, (3, 3), (9, 5), (5, 9)),
                                        disc(d, 9.6, 9.6, 4.9), disc(c, 9.8, 9.8, 4), disc(l, 10, 10, 2.8), disc(w, 10.2, 10.2, 1.4)],
        "flame_step": lambda d, c, l, w: [poly(c, (6, 2), (10, 2), (10, 8), (14, 10), (14, 12), (5, 12)),
                                          poly(l, (7, 3), (8.4, 3), (8.4, 9), (7, 10)), flame(d, c, l, w, 3.5, 15, 0.6),
                                          line(l, 1, (1, 5), (4.5, 5)), line(l, 1, (0.5, 8), (4, 8))],
        "flame_wall": lambda d, c, l, w: [flame(d, c, l, w, 3.8, 14.5, 0.72), flame(d, c, l, w, 12.2, 14.5, 0.72),
                                          flame(d, c, l, w, 8, 14.5, 1.0)],
        "igneous_lance": lambda d, c, l, w: [line(d, 3, (1.5, 14.5), (9, 7)), line(l, 1.2, (1.5, 14.5), (9, 7)),
                                             poly(c, (14.6, 1.4), (12.6, 8), (8, 8), (8, 3.4)), poly(w, (14.6, 1.4), (10.4, 7.2), (8.8, 5.6))],
        "eruption": lambda d, c, l, w: [poly("#4a2a22", (1, 15), (6, 8), (10, 8), (15, 15)), poly(c, (6, 8), (10, 8), (9, 12), (7, 14)),
                                        poly(l, (7, 8), (6, 1.5), (8, 4), (10, 1), (9, 8)), disc(c, 3.2, 5, 1.2), disc(c, 12.8, 4.6, 1.2)],
        "meteor": lambda d, c, l, w: [poly(d, (15, 0.5), (9.4, 13), (3, 6.6)), poly(c, (14, 1.6), (8.6, 11), (5, 7)),
                                      disc("#4a2a22", 6, 10, 4.4), disc("#74443a", 5.4, 9.4, 2.8), disc(l, 4.8, 10.8, 1), disc(l, 7.6, 8.8, 0.9)],
    },
    "ice": {
        "ice_shards": lambda d, c, l, w: [blade(c, l, 2, 9, 13.5, 1.5, 1.5), blade(c, w, 2, 13, 14.5, 7.5, 1.6), blade(c, l, 5, 15, 14, 13, 1.2)],
        "frozen_ground": lambda d, c, l, w: [poly(d, (1, 12), (8, 9), (15, 12), (8, 15.5)), poly(c, (3, 12), (8, 10), (13, 12), (8, 14.4)),
                                             crystal(c, w, 8, 1.5, 11.5, 1.8), crystal(c, l, 4, 5, 12, 1.3), crystal(c, l, 12, 5, 12, 1.3)],
        "glacial_shield": lambda d, c, l, w: [poly(d, (2, 2), (8, 1), (14, 2), (13.4, 9.5), (8, 15), (2.6, 9.5)),
                                              poly(c, (3.4, 3.2), (8, 2.4), (8, 13), (4, 8.8)), poly(l, (8, 2.4), (12.6, 3.2), (12, 8.8), (8, 13)),
                                              line(w, 1, (8, 4), (8, 11)), line(w, 1, (5, 6), (11, 9)), line(w, 1, (11, 6), (5, 9))],
        "ice_prison": lambda d, c, l, w: [poly(d, (3, 14.5), (2.4, 6), (8, 1), (13.6, 6), (13, 14.5)), poly(c, (4.4, 13.5), (4, 6.6), (8, 3), (12, 6.6), (11.6, 13.5)),
                                          disc("#1c3a5a", 8, 7.4, 1.6), poly("#1c3a5a", (6, 13), (6.4, 9.4), (9.6, 9.4), (10, 13)), line(w, 0.9, (5.2, 12), (5, 7.2), (7.4, 4.8))],
        "blizzard": lambda d, c, l, w: [arc(c, 1.4, 8, 8, 7, 20, 150), arc(c, 1.4, 8, 8, 7, 200, 330), arc(l, 1.2, 8, 8, 4.8, 110, 240), arc(l, 1.2, 8, 8, 4.8, 290, 60),
                                        *[line(w, 0.9, (8 - math.cos(a) * 3, 8 - math.sin(a) * 3), (8 + math.cos(a) * 3, 8 + math.sin(a) * 3)) for a in (0, math.pi / 3, 2 * math.pi / 3)]],
        "avalanche": lambda d, c, l, w: [poly(d, (0.6, 15), (0.6, 3), (15.4, 15)), poly(c, (0.6, 6), (0.6, 3), (15.4, 15), (11, 15)),
                                         disc(l, 5, 6, 2.6), disc(w, 9.4, 8.6, 3), disc(l, 13, 12.4, 2), disc(w, 4.4, 5.4, 1.2)],
    },
    "lightning": {
        "spark": lambda d, c, l, w: [poly(c, (8, 0.8), (9.6, 6.4), (15.2, 8), (9.6, 9.6), (8, 15.2), (6.4, 9.6), (0.8, 8), (6.4, 6.4)),
                                     poly(w, (8, 4), (9, 7), (12, 8), (9, 9), (8, 12), (7, 9), (4, 8), (7, 7))],
        "thunder_dash": lambda d, c, l, w: [line(c, 1.4, (0.8, 4), (6, 4)), line(l, 1.4, (0.8, 8), (5, 8)), line(c, 1.4, (0.8, 12), (6, 12)),
                                            poly(c, (7, 1.6), (15.2, 8), (7, 14.4), (9.4, 8)), poly(w, (9, 4.6), (13.4, 8), (10.4, 8))],
        "chain_lightning": lambda d, c, l, w: [line(c, 1.8, (2.4, 13), (6, 8.6), (6.4, 11), (13.4, 2.6)), line(w, 0.7, (2.4, 13), (6, 8.6), (6.4, 11), (13.4, 2.6)),
                                               line(c, 1.4, (6.4, 11), (13.4, 12.8)), disc(l, 2.6, 13, 1.7), disc(l, 13.2, 2.8, 1.7), disc(l, 13.2, 12.8, 1.7)],
        "static_field": lambda d, c, l, w: [arc(c, 1.5, 8, 8, 7, 0, 360), bolt(l, w, 7.6, 3.4, 0.65), *[disc(w, 8 + math.cos(a) * 6.4, 8 + math.sin(a) * 6.4, 1) for a in (0.6, 2.2, 3.8, 5.4)]],
        "storm": lambda d, c, l, w: [disc("#7a7aa8", 5, 5, 3.4), disc("#7a7aa8", 11, 5, 3.4), disc("#a4a4cc", 8, 3.8, 3.2), poly("#7a7aa8", (3, 5), (13, 5), (13, 8), (3, 8)),
                                     bolt(c, w, 4.4, 8, 0.52), bolt(c, w, 10.6, 8, 0.52)],
        "judgment": lambda d, c, l, w: [disc(d, 8, 13, 7, 2.2), disc(c, 8, 13, 5, 1.4), poly(l, (5.4, 0.5), (10.6, 0.5), (9.2, 13.4), (6.8, 13.4)), poly(w, (7, 0.5), (9, 0.5), (8.4, 13.4), (7.6, 13.4))],
    },
    "void": {
        "void_orb": lambda d, c, l, w: [disc(d, 8, 8, 6.8), disc(c, 8, 8, 5.6), disc("#12041e", 8.4, 8.4, 4.2), arc(w, 1.1, 8, 8, 5.4, 190, 280)],
        "teleport": lambda d, c, l, w: [disc(d, 4.4, 10, 3.6, 5), disc("#12041e", 4.4, 10, 2.2, 3.6), disc(c, 11.8, 6, 3.4, 5), disc(w, 11.8, 6, 1.9, 3.4), line(l, 1.1, (5, 9.6), (11, 6.6))],
        "pull": lambda d, c, l, w: [disc("#12041e", 8, 8, 2.6), arc(l, 1, 8, 8, 2.8, 0, 360),
                                    *[poly(c, (8 + math.cos(a) * 3.6, 8 + math.sin(a) * 3.6), (8 + math.cos(a + 0.4) * 7.4, 8 + math.sin(a + 0.4) * 7.4),
                                           (8 + math.cos(a - 0.4) * 7.4, 8 + math.sin(a - 0.4) * 7.4)) for a in (0.785, 2.356, 3.927, 5.498)]],
        "life_drain": lambda d, c, l, w: [disc("#d8304a", 5, 5.4, 3), disc("#d8304a", 10, 5.4, 3), poly("#d8304a", (2.3, 6.6), (12.7, 6.6), (7.5, 13)), disc("#ff8c9c", 4.6, 4.8, 1.1),
                                          line(c, 1.6, (7.5, 9), (11, 11), (10, 13.4), (15, 14.6)), line(l, 0.7, (7.5, 9), (11, 11), (10, 13.4), (15, 14.6))],
        "rift": lambda d, c, l, w: [poly(c, (10, 0.5), (12, 6), (11, 9), (6, 15.5), (3.6, 10), (5, 6.4)), poly("#0a0012", (9.4, 3), (10, 6.6), (9, 9), (6.6, 12.6), (5.4, 9.8), (6.8, 6.8)),
                                    line(w, 0.7, (9.7, 1.8), (6.2, 6.6), (4.8, 10))],
        "black_hole": lambda d, c, l, w: [disc(d, 8, 8, 7.4, 3), disc(c, 8, 8, 6.2, 2.2), disc("#000000", 8, 8, 3.7), arc(w, 1, 8, 8, 4, 0, 360), line(l, 1.4, (2.4, 9.2), (8, 10), (13.6, 9.2))],
    },
}

SKILLS = {
    "backstab": ("void", lambda d, c, l, w: [blade("#a8b2cc", "#ffffff", 5.5, 10.5, 14.6, 1.4, 1.9), line("#e8c46a", 1.8, (3.2, 8.4), (7.6, 12.8)),
                                             line("#6b4312", 1.8, (5.2, 10.8), (1.8, 14.2)), arc(c, 1.3, 6, 6, 5, 170, 280)]),
    "blade_rush": ("steel", lambda d, c, l, w: [line("#ff9ab4", 1.2, (1, 13.4), (15, 6)), line("#ff9ab4", 1.2, (1, 8), (15, 13)),
                                                line(c, 1.8, (3, 13.6), (9, 9), (14.4, 1.6)), line(w, 0.8, (3.4, 12.8), (8.6, 8.6), (13.8, 1.8)), line("#e8c46a", 2, (3, 11), (6, 14))]),
    "fissure": ("earth", lambda d, c, l, w: [poly(c, (0.8, 6), (15.2, 6), (15.2, 15), (0.8, 15)), poly(l, (0.8, 6), (15.2, 6), (15.2, 7.4), (0.8, 7.4)),
                                             poly("#ffb03c", (6.4, 5.6), (10, 5.6), (8.4, 9), (10, 11), (7, 15), (7.4, 11.4), (5.6, 9)), poly(l, (3, 4.6), (4.6, 1.6), (6, 4.4)), poly(l, (10.4, 4), (12, 0.8), (13.4, 4.2))]),
    "quake": ("earth", lambda d, c, l, w: [arc(l, 1.3, 8, 14.6, 7, 185, 355), arc(c, 1.3, 8, 14.6, 4.6, 185, 355), line("#7d5733", 1.6, (8, 9), (8, 0.8)),
                                           poly("#8a92ac", (3, 7), (13, 7), (13, 12), (3, 12)), poly("#dfe5f4", (3, 7), (13, 7), (13, 8.6), (3, 8.6)), poly(d, (1, 13.4), (15, 13.4), (15, 15.2), (1, 15.2))]),
    "sword_wave": ("ice", lambda d, c, l, w: [arc(c, 3, 3, 13, 11.6, 275, 355), arc(w, 1.2, 3, 13, 11.8, 280, 350), arc(l, 1.6, 2, 14, 7.6, 280, 350),
                                              blade("#a8b2cc", "#ffffff", 2.4, 13.6, 7.4, 8.6, 1.4)]),
    "impale": ("steel", lambda d, c, l, w: [line("#7d5733", 1.5, (1, 15), (10, 6)), poly(c, (15, 1), (13, 6.6), (9.4, 6.6), (9.4, 3)), poly(w, (15, 1), (10.4, 5.6), (9.4, 3)),
                                            line(l, 1, (2, 9), (6, 5)), line(l, 1, (7, 14), (11, 10))]),
    "reap": ("soul", lambda d, c, l, w: [line("#7d5733", 1.5, (3, 15), (11, 2)), arc("#a8b2cc", 2.4, 8.4, 9, 7.6, 195, 312), arc("#ffffff", 0.9, 8.4, 9, 7.8, 200, 308),
                                         disc(c, 11.6, 11.6, 2.4), poly(c, (9.4, 11.6), (13.8, 11.6), (11.4, 15.2)), disc(w, 11, 11.4, 0.7), disc(w, 12.6, 11.4, 0.7)]),
}


STEEL, STEEL_LIGHT, GRIP, GOLD = "#8a92ac", "#e8eefa", "#7d5733", "#e8c46a"
# Habilidades das armas dos bosses.
SKILLS |= {
    "undertow": ("ice", lambda d, c, l, w: [arc("#c8d4dc", 2, 8, 7.4, 5.6, 15, 165), line("#c8d4dc", 1.8, (8, 3), (8, 13)), line(GOLD, 1.6, (4.6, 5), (11.4, 5)), arc("#c8d4dc", 1.1, 8, 2.4, 1.6, 0, 360),
                                            poly("#c8d4dc", (0.8, 10.4), (2.4, 6.6), (4.6, 10)), poly("#c8d4dc", (15.2, 10.4), (13.6, 6.6), (11.4, 10)), arc(c, 1.3, 4, 15.6, 2.6, 180, 360), arc(l, 1.3, 9, 15.6, 2.6, 180, 360), arc(c, 1.3, 14, 15.6, 2.6, 180, 360)]),
    "kings_ruin": ("soul", lambda d, c, l, w: [poly("#6c7674", (1, 15), (1, 9), (3, 7), (5, 9), (5, 15)), poly("#9aa6a0", (11, 15), (11, 8), (13, 6), (15, 8), (15, 15)),
                                               blade("#566060", c, 8, 1, 8, 13.6, 2.4), line(GOLD, 1.6, (4.6, 3), (11.4, 3)), line(w, 0.8, (8, 4), (8, 11))]),
    "arcane_gaze": ("void", lambda d, c, l, w: [disc("#f0e8f4", 8, 8, 6.4, 4), disc(c, 8, 8, 3), disc("#0c0418", 8, 8, 1, 2.6),
                                                disc("#f8701a", 2.4, 2.4, 1.3), disc("#5cbcf4", 13.6, 2.4, 1.3), disc("#f8cc20", 2.4, 13.6, 1.3), disc(l, 13.6, 13.6, 1.3)]),
    "arcane_blade": ("void", lambda d, c, l, w: [blade(c, w, 4.6, 11.4, 14.4, 1.6, 1.7), line(GOLD, 1.5, (2.4, 9.4), (6.6, 13.6)), arc(l, 1.2, 8, 8, 6.6, 20, 130),
                                                 poly(l, (14.8, 12.2), (13.4, 7.6), (11, 11))]),
    "forge_heart": ("fire", lambda d, c, l, w: [poly("#3a3238", (2, 1.4), (14, 1.4), (14, 8), (2, 8)), poly(l, (8, 2), (10.6, 4.7), (8, 7.4), (5.4, 4.7)), line(GRIP, 1.6, (8, 8), (8, 11)),
                                                line(l, 1.4, (8, 11), (3, 13), (1, 15)), line(l, 1.4, (8, 11), (13, 13), (15, 15)), line(w, 1.2, (8, 11), (7.4, 13), (8.4, 15.4))]),
    "ash_harvest": ("fire", lambda d, c, l, w: [line(GRIP, 1.5, (3, 15), (11, 2.6)), arc("#4a4448", 2.6, 8.4, 9, 7.6, 195, 312), arc(l, 1.1, 8.4, 9, 6.4, 198, 310),
                                                disc(c, 10, 13.6, 1.2), disc(l, 13, 11.6, 1), disc(c, 13.8, 14.4, 0.9)]),
    "ritual": ("fire", lambda d, c, l, w: [poly("#c8283c", (8, 15), (2, 8.6), (2, 5.6), (5, 3.8), (8, 6.4), (11, 3.8), (14, 5.6), (14, 8.6)), blade(STEEL, STEEL_LIGHT, 12.6, 2, 5, 12, 1.3),
                                           line(GOLD, 1.4, (10.6, 1.2), (14.4, 4.2)), disc("#ff8a96", 4.4, 6.6, 0.9)]),
    "horizon": ("void", lambda d, c, l, w: [arc(c, 1.5, 11, 5, 3.8, 0, 360), line("#3a2458", 1.6, (1, 15), (9, 7)), poly(l, (15.4, 0.6), (12.4, 6), (10, 3.6)), line(w, 0.8, (2, 10), (6, 6)), line(w, 0.8, (6, 14), (10, 10))]),
    "void_rift": ("void", lambda d, c, l, w: [spiral(c, 1.3, 2, 0.4, 7), poly(l, (8, 0.6), (11, 8), (8, 15.4), (5, 8)), poly("#05000a", (8, 2.6), (9.8, 8), (8, 13.4), (6.2, 8))]),
    "dragon_breath": ("void", lambda d, c, l, w: [poly("#2a1040", (15.4, 2), (9, 1), (4.6, 4), (1, 9), (4, 10.4), (6, 9), (8, 11.6), (11, 9.4), (15.4, 9)), poly("#4a2478", (14, 3), (9, 2.4), (6, 4.8), (11, 6)), disc(l, 7.6, 5, 1),
                                                 poly(c, (4.6, 10), (0.6, 15.6), (8, 15.6), (7.2, 11)), poly(w, (5.4, 11.4), (3, 15.4), (6, 15.4))]),
    "astral_fangs": ("ice", lambda d, c, l, w: [poly("#d8d4ec", (1.6, 1.6), (6, 1.6), (7.4, 13.6), (3.4, 8)), poly("#d8d4ec", (14.4, 1.6), (10, 1.6), (8.6, 13.6), (12.6, 8)),
                                                line(w, 0.9, (3, 3), (6.4, 11)), line(w, 0.9, (13, 3), (9.6, 11)), disc("#f0f8ff", 3, 13, 1), disc("#f0f8ff", 13.4, 12.6, 0.8), disc(c, 8, 4, 1)]),
}
EFFECTS = {"glacial_shield": ("ice", SPELLS["ice"]["glacial_shield"]), "blood_pact": SKILLS["ritual"], "starlight": SKILLS["astral_fangs"],
           "warmth": ("fire", lambda d, c, l, w: [flame(d, c, l, w, 8, 14, 1.05)]),
           # Solária: uma pimenta em brasa.
           "zest": ("fire", lambda d, c, l, w: [poly("#dc3420", (3, 4), (8, 3), (12, 7), (14, 14.6), (9, 12), (5, 9)), line("#f86c44", 1.2, (5, 5), (9, 7.4), (11.6, 11)), line("#489038", 1.8, (5, 3.6), (3.4, 1)),
                                                disc(w, 6.4, 5.4, 0.8)])}
# Trovália: uma rajada de vento com um raio no meio.
EFFECTS["second_wind"] = ("soul", lambda d, c, l, w: [arc(c, 1.6, 9.6, 4.6, 3, 180, 90), line(c, 1.6, (1, 7), (9.6, 7)), line(l, 1.4, (2.4, 10), (13, 10)), arc(l, 1.4, 11.6, 12.2, 2.4, 270, 120),
                                                      bolt("#f8cc20", "#fff8c0", 4.4, 5.4, 0.62)])
# Umbrália: um olho aberto sobre uma gota de mana.
EFFECTS["lucidity"] = ("void", lambda d, c, l, w: [disc(c, 8, 9.6, 5.4), poly(c, (8, 0.6), (12.4, 7.4), (3.6, 7.4)), disc(w, 8, 9.4, 4.2, 2.4), disc(d, 8, 9.4, 1.7), disc(w, 8.6, 8.8, 0.6)])

# Cindária: uma chama atrás de uma mão de cinza fechada em escudo.
EFFECTS["ashen_skin"] = ("fire", lambda d, c, l, w: [flame(d, c, l, w, 8, 12, 0.9), poly("#4c484c", (2, 7), (8, 9), (14, 7), (13, 12.4), (8, 15.4), (3, 12.4)),
                                                     poly("#989094", (3.4, 8.6), (8, 10.4), (8, 14), (4.2, 11.8)), line(l, 0.9, (9.6, 11), (11, 12), (12.4, 9.4))])

# Tontura: uma caneca de cerveja com espuma e bolhas.
EFFECTS["tipsy"] = ("fire", lambda d, c, l, w: [poly("#8a5a2c", (2, 6), (10, 6), (10, 15), (2, 15)), poly("#f0b030", (3.4, 8), (8.6, 8), (8.6, 13.6), (3.4, 13.6)),
                                                arc("#8a5a2c", 1.4, 10.4, 10.4, 2.6, 270, 90), poly(w, (1.4, 4.6), (10.6, 4.6), (10.6, 7.4), (1.4, 7.4)),
                                                disc(l, 12.6, 3, 2.2, 1), disc(w, 7, 2.2, 0.9)])


def render(palette, recipe, size=16, background=True):
    dark, soft, *tones = PALETTES[palette]
    big = Image.new("RGBA", (16 * ZOOM, 16 * ZOOM))
    draw = ImageDraw.Draw(big)
    for shape in recipe(*tones):
        shape(draw)
    shape = big.resize((16, 16), Image.NEAREST)
    icon = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            pixel = shape.getpixel((x, y))
            if pixel[3]:
                icon.putpixel((x, y), pixel)
                continue
            near = any(0 <= x + dx < 16 and 0 <= y + dy < 16 and shape.getpixel((x + dx, y + dy))[3]
                       for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            if near:
                icon.putpixel((x, y), OUTLINE)
            elif background:
                blend = max(0.0, 1 - math.hypot(x - 7.5, y - 7.5) / 11)
                a, b = rgb(dark), rgb(soft)
                icon.putpixel((x, y), tuple(round(a[i] + (b[i] - a[i]) * blend) for i in range(3)) + (255,))
    if size == 16:
        return icon
    framed = Image.new("RGBA", (size, size))
    framed.paste(icon, ((size - 16) // 2,) * 2)
    return framed


if __name__ == "__main__":
    for school, spells in SPELLS.items():
        for name, recipe in spells.items():
            save_image(render(school, recipe), f"textures/gui/spell/{name}.png")
    for name, (palette, recipe) in SKILLS.items():
        save_image(render(palette, recipe), f"textures/gui/skill/{name}.png")
    for name, (palette, recipe) in EFFECTS.items():
        save_image(render(palette, recipe, 18, background=False), f"textures/mob_effect/{name}.png")
