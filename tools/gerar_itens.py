#!/usr/bin/env python3
"""Gera os modelos 3D e texturas de armas, ferramentas, cajados, materiais e minérios.

Uso: python3 tools/gerar_itens.py. As armas ficam em pé no eixo y: x é a largura da lâmina, z a espessura.
O jogo só aceita giros de 22,5 ou 45 graus em um eixo por caixa.
"""
from modelagem import Material, Model, held_display, noise, object_display, paint, save_image, save_json, transform
import itens_trovalia as trovalia
import itens_realeza
import itens_solaria
import itens_cindaria
from conteudo import (BONE, BY_ID, DARK, FUR, GOLD, ICE, LEATHER, METALS, NEVARIA, ORES, SCHOOLS, SILVER, STAFF_TIERS, WOOD, ramp)

C = 8  # centro


def grip(m, ore, low, high, wide=1.4, wrap=LEATHER):
    m.center(C, low, C, wide, high - low, wide, wrap)
    m.center(C, low - 1.2, C, wide + 1, 1.4, wide + 1, ore.accent)
    m.center(C, low - 0.9, C, wide + 1.2, 0.6, wide + 1.2, ore.glow)


def blade(m, ore, low, high, width, tip=True, thick=1.0, lean=0.0):
    """Lâmina reta com miolo grosso e fio fino. Na Vazionita, ela é partida em pedaços que flutuam."""
    parts = [(low, high)]
    if ore.id == "voidite" and high - low > 9:
        span = high - low
        parts = [(low, low + span * 0.38), (low + span * 0.44, low + span * 0.72), (low + span * 0.78, high)]
        m.center(C, low + 1, C, 0.5, span - 1, 0.4, ore.glow)
    for index, (a, b) in enumerate(parts):
        shift = lean * index + (0.25 if index % 2 and ore.id == "voidite" else 0)
        at = a
        while at < b - 0.01:
            top = min(b, at + 10)
            m.center(C + shift, at, C, width * 0.5, top - at, thick, ore.main)
            m.center(C + shift, at, C, width, top - at, thick * 0.45, ore.main)
            at = top
    if tip:
        side = width * 0.7071
        m.center(C + lean * (len(parts) - 1), high - side / 2, C, side, side, thick * 0.44, ore.main, ("z", 45))
        inner = side * 0.5
        m.center(C + lean * (len(parts) - 1), high - inner / 2, C, inner, inner, thick * 0.96, ore.main, ("z", 45))


def blade_details(m, ore, low, high, width, sides=(-1, 1)):
    """O que torna cada metal reconhecível de longe."""
    span = high - low
    if ore.id == "mithril":
        m.center(C, low + 1, C, 0.7, span * 0.62, 1.15, ore.glow)
    elif ore.id == "orichalcum":
        m.center(C, low + 0.5, C, width * 0.62, 1.2, 1.3, ore.accent)
        m.center(C, low + 2.4, C, 1.3, 1.3, 1.4, ore.glow, ("z", 45))
        m.center(C, low + 5, C, 0.6, span * 0.4, 1.15, ore.accent)
    elif ore.id == "sangrite":
        at = low + 2
        while at < high - 2:
            for side in sides:
                m.center(C + side * width * 0.5, at, C, 1.25, 1.25, 0.44, ore.main, ("z", 45))
            at += 3.0
        m.center(C, low + 0.5, C, 0.6, span * 0.8, 1.1, ore.glow)
    elif ore.id == "infernite":
        at, side = low + 1, 1
        while at < high - 2:
            m.center(C + side * 0.35, at, C, 0.7, 2.3, 1.12, ore.glow, ("z", 22.5 * side))
            at, side = at + 2.0, -side
        for side in sides:
            m.center(C + side * width * 0.52, low + 1.2, C, 1.6, 1.6, 0.6, ore.accent, ("z", 45))
    elif ore.id == "astralite":
        r = width * 0.5 + 1.5
        y = low + min(4, span * 0.3)
        for z in (C - r, C + r):
            m.center(C, y, z, r * 2, 0.7, 0.7, ore.accent)
        for x in (C - r, C + r):
            m.center(x, y, C, 0.7, 0.7, r * 2, ore.accent)
        for at in (0.35, 0.55, 0.72):
            m.center(C, low + span * at, C, 0.9, 0.9, 1.2, ore.glow, ("z", 45))
    elif ore.id == "voidite":
        for index, (dx, at) in enumerate(((1, 0.25), (-1, 0.5), (1, 0.68), (-1, 0.86))):
            if (dx in sides) or len(sides) == 2:
                m.center(C + dx * (width * 0.5 + 1.1), low + span * at, C, 0.9, 1.5, 0.6,
                         ore.glow if index % 2 else ore.main, ("z", 22.5 * dx))


def guard(m, ore, y, reach):
    """Guarda-mão em cruz, com pontas próprias de cada metal."""
    m.center(C, y, C, reach * 2, 1.3, 1.8, ore.accent)
    m.center(C, y - 0.3, C, 2.6, 2, 2.4, ore.main)
    m.center(C, y + 0.05, C, 1.2, 1.2, 2.7, ore.glow, ("z", 45))
    edge, k = C - reach, reach / 3.4 if reach < 3.4 else 1
    if ore.id in ("mithril", "astralite"):
        m.mirror_x((edge - 1.2 * k, y + 0.4, C - 0.6), (edge + 2.2 * k, y + 0.4 + 1.2 * k, C + 0.6), ore.main, ("z", -22.5))
    elif ore.id == "orichalcum":
        m.mirror_x((edge - 0.9 * k, y - 0.5 * k, C - 1.1 * k), (edge + 1.1 * k, y + 1.7 * k, C + 1.1 * k), ore.main)
    elif ore.id in ("sangrite", "infernite"):
        m.mirror_x((edge - 0.5 * k, y + 0.4, C - 0.6 * k), (edge + 0.9 * k, y + 0.4 + 3.2 * k * k, C + 0.6 * k), ore.main, ("z", 22.5))
    else:
        m.mirror_x((edge - 1.9, y + 0.5, C - 0.5), (edge - 0.6, y + 2.3, C + 0.5), ore.glow, ("z", 22.5))


def sword(ore):
    m = Model()
    grip(m, ore, 0, 4.2)
    guard(m, ore, 4.2, 3.4)
    blade(m, ore, 5.6, 20.5, 2.8)
    blade_details(m, ore, 5.6, 20.5, 2.8)
    return m, 0.85


def dagger(ore):
    m = Model()
    grip(m, ore, 0.6, 3.8, 1.2)
    guard(m, ore, 3.8, 2.1)
    blade(m, ore, 5, 11.5, 2.2, thick=0.9)
    blade_details(m, ore, 5, 11.5, 2.2)
    return m, 0.85


def katana(ore):
    """Lâmina estreita que se curva para trás em degraus, com tsuba quadrada."""
    m = Model()
    m.center(C, -1.5, C, 1.2, 6.2, 1.3, Material("tsuka", ramp("#101018", "#1c1c28", "#3a3a4c", "#c8c4b8", "#f0ece0"),
                                                 "leather"))
    m.center(C, -2.3, C, 1.6, 1, 1.7, ore.accent)
    m.center(C, 4.7, C, 3.6, 0.7, 3.2, ore.accent)
    m.center(C, 5.4, C, 1.9, 0.9, 1.1, GOLD if ore.accent is not GOLD else SILVER)
    y, x = 6.3, 0.0
    segments = 6
    for index in range(segments):
        height = 3.2
        m.box((C + x - 0.95, y, C - 0.35), (C + x + 0.5, y + height, C + 0.35), ore.main)
        m.box((C + x - 1.35, y, C - 0.16), (C + x - 0.95, y + height, C + 0.16), ore.glow
              if ore.id in ("infernite", "voidite", "sangrite") else SILVER)
        y, x = y + height, x + 0.13 * (index + 1)
    m.box((C + x - 1.1, y - 0.6, C - 0.3), (C + x + 0.4, y + 1.6, C + 0.3), ore.main, ("z", -22.5))
    if ore.id in ("mithril", "astralite", "orichalcum"):
        for index in range(4):
            m.center(C - 0.1 + 0.13 * index, 8 + index * 3.4, C, 0.5, 1.4, 0.85, ore.glow)
    if ore.id == "astralite":
        m.center(C, 4.5, C, 4.6, 0.5, 1, ore.main).center(C, 4.5, C, 1, 0.5, 4.4, ore.main)
    if ore.id == "sangrite":
        m.box((C + 0.6, 7, C - 0.2), (C + 1.6, 8.4, C + 0.2), ore.main, ("z", 45))
        m.box((C + 0.9, 10, C - 0.2), (C + 1.9, 11.4, C + 0.2), ore.main, ("z", 45))
    if ore.id == "voidite":
        m.center(C + 2.8, 14, C, 0.8, 1.6, 0.5, ore.glow, ("z", 22.5)).center(C + 3, 19, C, 0.7, 1.2, 0.5, ore.main, ("z", -22.5))
    return m, 0.85


def shaft(m, ore, low, high, wood=WOOD, wide=1.5):
    m.center(C, low, C, wide, high - low, wide, wood)
    m.center(C, low - 0.6, C, wide + 0.6, 1.6, wide + 0.6, ore.accent)
    m.center(C, low + 4, C, wide + 0.4, 4.5, wide + 0.4, LEATHER)
    m.center(C, high - 5, C, wide + 0.5, 0.8, wide + 0.5, ore.accent)


def battle_axe(ore):
    m = Model()
    shaft(m, ore, -4, 19, DARK if ore.dimension != "overworld" else WOOD)
    m.center(C, 12.6, C, 3, 5, 2.4, ore.accent)
    m.center(C, 14.2, C, 1.6, 1.8, 2.7, ore.glow)
    # Lâmina principal em leque, e uma ponta atrás.
    m.box((C - 5, 12.4, C - 0.6), (C - 1.4, 17.8, C + 0.6), ore.main)
    m.box((C - 7.2, 11, C - 0.35), (C - 4.6, 19.2, C + 0.35), ore.main)
    m.box((C - 8.2, 12, C - 0.15), (C - 7.2, 18.2, C + 0.15), SILVER if ore.id != "infernite" else ore.glow)
    m.box((C - 7, 18.4, C - 0.3), (C - 5, 20.4, C + 0.3), ore.main, ("z", 45))
    m.box((C - 7, 9.8, C - 0.3), (C - 5, 11.8, C + 0.3), ore.main, ("z", 45))
    m.box((C + 1.4, 14, C - 0.6), (C + 4.6, 16, C + 0.6), ore.main)
    m.box((C + 4, 14.2, C - 0.4), (C + 5.6, 15.8, C + 0.4), ore.main, ("z", 45))
    m.center(C, 19, C, 1, 2.6, 1, ore.main)
    head_details(m, ore, 14.8, -6)
    return m, 0.9


def head_details(m, ore, y, x):
    if ore.id == "sangrite":
        for dy in (-3, 0, 3):
            m.center(C + x - 2.1, y + dy, C, 1.4, 1.4, 0.5, ore.main, ("z", 45))
    elif ore.id == "voidite":
        for index, dy in enumerate((-4.5, 5)):
            m.center(C + x * 0.8, y + dy, C, 1.6, 1.6, 0.8, ore.glow, ("z", 45))
    elif ore.id == "astralite":
        m.center(C, y + 5, C, 5.4, 0.6, 0.6, ore.accent).center(C, y + 5, C, 0.6, 0.6, 5.4, ore.accent)
        m.center(C + x * 0.6, y - 0.4, C, 1.4, 1.4, 1.5, ore.glow, ("z", 45))
    elif ore.id == "infernite":
        for dy in (-1.8, 0.8):
            m.center(C + x * 0.75, y + dy, C, 3, 0.6, 1.3, ore.glow, ("z", 22.5))
    elif ore.id == "orichalcum":
        m.center(C + x * 0.62, y - 0.8, C, 2, 2, 1.5, ore.accent, ("z", 45))
        m.center(C + x * 0.62, y - 0.3, C, 1, 1, 1.7, ore.glow, ("z", 45))
    else:
        m.center(C + x * 0.62, y - 1.4, C, 0.8, 3.4, 1.4, ore.glow, ("z", 22.5))


def hammer(ore):
    m = Model()
    shaft(m, ore, -7, 20, DARK if ore.dimension != "overworld" else WOOD, 1.5)
    m.box((C - 6, 15, C - 3), (C + 6, 21, C + 3), ore.main)
    for side in (-1, 1):
        x = C + side * 6
        m.box((x - side * 0.5, 14.4, C - 3.6), (x + side * 1.8, 21.6, C + 3.6), ore.accent)
        m.box((x + side * 1.8, 15.2, C - 2.8), (x + side * 2.4, 20.8, C + 2.8), ore.main)
    m.box((C - 1.6, 14.5, C - 3.4), (C + 1.6, 21.5, C + 3.4), ore.accent)
    for z in (C - 3.5, C + 3.5):
        m.center(C, 16.9, z, 2, 2, 0.8, ore.glow, ("z", 45))
        for x in (C - 3.9, C + 3.9):
            m.center(x, 17.6, z + (0.3 if z < C else -0.3), 2.6, 0.7, 0.5, ore.glow)
    m.center(C, 21.5, C, 1.6, 1.6, 1.6, ore.main)
    if ore.id in ("sangrite", "infernite"):
        for x in (C - 4, C, C + 4):
            m.center(x, 20.4, C, 1.6, 1.6, 1.6, ore.main, ("z", 45))
    if ore.id == "voidite":
        for x, y, z in ((-9.4, 22.6, 2), (9.6, 23.2, -2), (0, 24.6, 0)):
            m.center(C + x, y, C + z, 1.5, 1.5, 1.5, ore.glow, ("y", 45))
    if ore.id == "astralite":
        for z in (C - 5, C + 5):
            m.center(C, 22.6, z, 10, 0.7, 0.7, ore.accent)
        for x in (C - 5, C + 5):
            m.center(x, 22.6, C, 0.7, 0.7, 10, ore.accent)
    return m, 0.95


def greatsword(ore):
    m = Model()
    grip(m, ore, -6.5, 1.6, 1.6)
    guard(m, ore, 1.6, 5.4)
    m.center(C, 3, C, 3, 2.6, 1.7, ore.accent)
    blade(m, ore, 4.4, 28, 5.2, thick=1.4)
    before = len(m.boxes)
    blade_details(m, ore, 5.4, 28, 5.2)
    for box in m.boxes[before:]:
        # A lâmina é mais grossa que a da espada, então os enfeites precisam sair mais.
        if 1.05 < box.end[2] - box.start[2] < 1.6:
            box.start[2], box.end[2] = box.start[2] - 0.25, box.end[2] + 0.25
    m.mirror_x((C - 3.6, 5, C - 0.3), (C - 2, 7.6, C + 0.3), ore.main, ("z", 45))
    return m, 1.05


def spear(ore):
    m = Model()
    shaft(m, ore, -14, 19, DARK if ore.dimension != "overworld" else WOOD, 1.4)
    m.center(C, 18, C, 2, 2.4, 2, ore.accent)
    blade(m, ore, 19.6, 28.8, 3.6)
    blade_details(m, ore, 19.6, 28.8, 3.6)
    m.mirror_x((C - 3.6, 18.6, C - 0.4), (C - 1, 20, C + 0.4), ore.main, ("z", -45))
    m.box((C - 0.5, 13.4, C - 1.6), (C + 0.5, 18, C - 0.7), ore.cloth, ("x", 22.5))
    return m, 1.0


def scythe(ore):
    """O cabo é reto; a lâmina sai do topo e desce em arco."""
    m = Model()
    shaft(m, ore, -13, 22, DARK if ore.dimension != "overworld" else WOOD, 1.5)
    m.center(C, 20, C, 2.6, 3.6, 2.2, ore.accent)
    m.center(C, 21, C, 1.3, 1.3, 2.6, ore.glow, ("z", 45))
    m.center(C, 23.6, C, 1, 2.4, 1, ore.main)
    points = [(-1, 20.2, 5.4, 4.4, 0), (-5.4, 19.4, 5.4, 4.2, 22.5), (-9.6, 16.8, 5.4, 3.6, 45), (-12.6, 13.2, 5, 2.4, 45)]
    for x, y, length, height, angle in points:
        origin = (C + x, y + height / 2, C)
        m.box((C + x - length, y, C - 0.45), (C + x + 0.6, y + height, C + 0.45), ore.main, ("z", angle), origin)
        m.box((C + x - length, y - 0.55, C - 0.16), (C + x + 0.6, y, C + 0.16),
              ore.glow if ore.id in ("infernite", "voidite", "sangrite", "astralite") else SILVER, ("z", angle), origin)
    m.box((C + 1.2, 21.6, C - 0.5), (C + 4, 23, C + 0.5), ore.main, ("z", 22.5))
    if ore.id == "voidite":
        m.center(C - 13.5, 9.6, C, 1, 1.6, 0.6, ore.glow, ("z", 22.5)).center(C - 6, 25, C, 1.2, 1.2, 0.8, ore.glow, ("z", 45))
    if ore.id == "sangrite":
        for x, y in ((-2.6, 24), (-5.8, 23.2), (-9, 20.8)):
            m.center(C + x, y, C, 1.4, 1.4, 0.5, ore.main, ("z", 45))
    if ore.id == "astralite":
        m.center(C, 25.4, C, 4.4, 0.6, 0.6, ore.accent).center(C, 25.4, C, 0.6, 0.6, 4.4, ore.accent)
    return m, 1.05


def pickaxe(ore):
    m = Model()
    shaft(m, ore, -3, 15, WOOD)
    m.center(C, 12.4, C, 2.8, 3, 2.4, ore.accent)
    m.box((C - 4, 13, C - 0.8), (C + 4, 15.2, C + 0.8), ore.main)
    m.mirror_x((C - 7.6, 12.3, C - 0.6), (C - 3.4, 14, C + 0.6), ore.main, ("z", 22.5))
    m.mirror_x((C - 9.2, 10.2, C - 0.4), (C - 6.6, 11.4, C + 0.4), ore.main, ("z", 45))
    m.center(C, 13.2, C, 1.2, 1.2, 2.7, ore.glow, ("z", 45))
    return m, 0.85


def axe(ore):
    m = Model()
    shaft(m, ore, -3, 15, WOOD)
    m.center(C, 10.6, C, 2.6, 4, 2.2, ore.accent)
    m.box((C - 4.2, 10.4, C - 0.6), (C - 1.2, 14.6, C + 0.6), ore.main)
    m.box((C - 5.8, 9.4, C - 0.3), (C - 4, 15.4, C + 0.3), ore.main)
    m.box((C + 1.2, 11.4, C - 0.8), (C + 2.8, 13.6, C + 0.8), ore.main)
    m.center(C, 12, C, 1.2, 1.2, 2.5, ore.glow, ("z", 45))
    return m, 0.85


def shovel(ore):
    m = Model()
    shaft(m, ore, -3, 13, WOOD)
    m.center(C, 11.6, C, 2, 2, 2, ore.accent)
    m.center(C, 13, C, 5, 5, 0.8, ore.main)
    m.center(C, 18, C, 3.6, 1.6, 0.7, ore.main).center(C, 19.6, C, 1.8, 1, 0.6, ore.main)
    m.center(C, 13.4, C, 0.8, 4, 1.3, ore.glow)
    return m, 0.85


def staff(school, tier):
    """O cajado cresce com o nível: ganha metal, cristal maior e peças flutuando."""
    m = Model()
    wood = WOOD if tier < 2 else DARK
    metal = (WOOD, SILVER, GOLD, GOLD)[tier]
    low, high = -12 - tier, 14 + tier
    m.center(C, low, C, 1.3, high - low, 1.3, wood)
    m.center(C, low - 0.8, C, 2, 1.8, 2, metal)
    m.center(C, 0, C, 1.8, 4.6, 1.8, LEATHER)
    for y in (6.5, 12.5)[:tier]:
        m.center(C, y, C, 2, 0.9, 2, metal)
    top = high
    if tier >= 1:
        m.center(C, top - 0.8, C, 2.6, 1.6, 2.6, metal)
    size = 2.6 + tier * 0.7
    if school.id == "fire":
        for x, h, turn in ((-1.7, 4, 22.5), (1.7, 4, -22.5)):
            m.center(C + x, top, C, 0.9, h + tier, 0.9, metal, ("z", turn))
        m.center(C, top + 1.4, C, size, size, size, school.main, ("y", 45))
        m.center(C, top + 1.4 + size, C, size * 0.62, size * 0.8, size * 0.62, school.glow, ("y", 22.5))
        m.center(C, top + 1.4 + size * 1.7, C, size * 0.3, size * 0.7, size * 0.3, school.glow)
    elif school.id == "ice":
        m.center(C, top + 0.6, C, size * 0.7, size * 2.1, size * 0.7, school.main, ("y", 45))
        for dx, dz, axis, turn in ((-1, 0, "z", 22.5), (1, 0, "z", -22.5), (0, -1, "x", -22.5), (0, 1, "x", 22.5)):
            m.center(C + dx * size * 0.5, top, C + dz * size * 0.5, size * 0.42, size * 1.3, size * 0.42, school.main, (axis, turn))
        m.center(C, top + 1.6, C, size * 0.36, size * 1.9, size * 0.36, school.glow)
    elif school.id == "lightning":
        for side in (-1, 1):
            m.center(C + side * (size * 0.75), top + 0.4, C, 0.9, size * 1.1, 0.9, metal, ("z", -22.5 * side))
            m.center(C + side * (size * 0.72), top + size * 1.2, C, 0.8, size, 0.8, metal, ("z", 22.5 * side))
        for index in range(3):
            m.center(C + (0.5 if index % 2 else -0.5), top + 0.8 + index * size * 0.55, C, 0.9, size * 0.75, 0.9,
                     school.glow, ("z", -22.5 if index % 2 else 22.5))
        m.center(C, top + size * 1.5, C, size * 0.5, size * 0.5, size * 0.5, school.main, ("z", 45))
    else:
        r = size * 0.95
        y = top + r + 0.4
        for dy in (-r, r):
            m.center(C, y + dy - 0.45, C, r * 1.3, 0.9, 1, metal)
        for dx in (-r, r):
            m.center(C + dx, y - r * 0.65, C, 0.9, r * 1.3, 1, metal)
        for dx, dy in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
            m.center(C + dx * r * 0.82, y + dy * r * 0.82 - r * 0.25, C, 0.85, r * 0.5, 0.9, metal, ("z", 45 * dx * dy))
        m.center(C, y - size * 0.3, C, size * 0.6, size * 0.6, size * 0.6, school.glow, ("z", 45))
        m.center(C, y - size * 0.2, C, size * 0.4, size * 0.4, size * 0.9, school.main)
    if tier >= 2:
        for index, (dx, dz) in enumerate(((-1, -1), (1, 1), (1, -1), (-1, 1))[:2 + (tier == 3) * 2]):
            m.center(C + dx * 3.4, top + 1 + index * 1.3, C + dz * 2.6, 0.9, 1.6, 0.9, school.glow, ("y", 45))
    if tier == 3:
        for z in (C - 3.4, C + 3.4):
            m.center(C, top - 1.6, z, 7.4, 0.6, 0.6, metal)
        for x in (C - 3.4, C + 3.4):
            m.center(x, top - 1.6, C, 0.6, 0.6, 7.4, metal)
    return m, 0.95


def ingot(ore):
    m = Model()
    m.box((2, 5, 5), (14, 8, 11), ore.main).box((3, 8, 5.8), (13, 9.6, 10.2), ore.main)
    m.box((5.5, 9.4, 7), (10.5, 9.9, 9), ore.glow)
    return m


def raw(ore):
    m = Model()
    rock = Material("raw_" + ore.id, ore.main.colors, "rock", veins=None)
    m.box((4, 4, 4), (11, 10, 11), rock).box((8, 5, 6), (13, 9, 12), rock, ("y", 22.5))
    m.box((5, 8, 5), (10, 12, 9), rock, ("z", 22.5)).box((3, 4, 8), (7, 8, 12), rock, ("y", 45))
    m.box((9, 8.6, 7.4), (11.4, 11, 9.8), ore.glow, ("z", 45)).box((4.4, 6.5, 3.6), (6.6, 8.7, 5.8), ore.glow, ("y", 45))
    return m


def crystal(ore):
    m = Model()
    m.center(8, 1, 8, 4, 13, 4, ore.main, ("y", 45)).center(8, 14, 8, 2.2, 1.8, 2.2, ore.main, ("y", 45))
    m.center(4.8, 1, 8.6, 2.6, 7.5, 2.6, ore.main, ("z", 22.5)).center(11.4, 1, 7.4, 2.8, 8.5, 2.8, ore.main, ("z", -22.5))
    m.center(8, 1, 4.8, 2, 6, 2, ore.main, ("x", -22.5))
    m.center(8, 3, 8, 1.4, 11.5, 4.2, ore.glow)
    return m


def core(war):
    m = Model()
    if war:
        red = BY_ID["sangrite"]
        m.box((4, 4, 4), (12, 12, 12), DARK)
        for axis in range(3):
            low, high = [5.5] * 3, [10.5] * 3
            low[axis], high[axis] = 3.2, 12.8
            m.box(low, high, red.glow if axis == 2 else GOLD)
        m.mirror_x((1.6, 6.8, 6.8), (4, 9.2, 9.2), GOLD, ("z", 45))
        m.center(8, 12, 8, 2.4, 2.4, 2.4, GOLD, ("y", 45)).center(8, 1.6, 8, 2.4, 2.4, 2.4, GOLD, ("y", 45))
    else:
        blue = BY_ID["mana_crystal"]
        m.center(8, 4.5, 8, 5, 7, 5, blue.main, ("y", 45)).center(8, 11.5, 8, 3, 2.4, 3, blue.main, ("y", 45))
        m.center(8, 2.1, 8, 3, 2.4, 3, blue.main, ("y", 45)).center(8, 5.5, 8, 5.4, 5, 2, blue.glow)
        for z in (2.4, 13.6):
            m.box((2.4, 7.4, z - 0.5), (13.6, 8.6, z + 0.5), GOLD)
        for x in (2.4, 13.6):
            m.box((x - 0.5, 7.4, 2.4), (x + 0.5, 8.6, 13.6), GOLD)
    return m


BASES = {"overworld": [("", "minecraft:block/stone"), ("deepslate_", "minecraft:block/deepslate")],
         "nether": [("", "minecraft:block/netherrack")], "end": [("", "minecraft:block/end_stone")]}


def ore_block(ore):
    """Pedra da dimensão com veios pintados e pedaços do minério saindo das faces."""
    m = Model()
    lumps = []
    for face in range(6):
        for index in range(4):
            a, b = 2.5 + noise(ore.id, face, index, "a") * 11, 2.5 + noise(ore.id, face, index, "b") * 11
            size = 1.6 + noise(ore.id, face, index, "s") * 2.2
            lumps.append((face, a, b, size, 0.5 + noise(ore.id, face, index, "h") * (1.0 if ore.metal else 2.2)))
    for face, a, b, size, height in lumps:
        axis, positive = face // 2, face % 2
        low, high = [0, 0, 0], [0, 0, 0]
        others = [i for i in range(3) if i != axis]
        for value, i in zip((a, b), others):
            low[i], high[i] = max(0.2, value - size / 2), min(15.8, value + size / 2)
        low[axis], high[axis] = (15.5, 16 + height) if positive else (-height, 0.5)
        m.box(low, high, ore.glow if size < 2.1 else ore.main)
    image, places = m.atlas()
    scale = 16 / image.width
    save_image(image, f"textures/block/{ore.id}_ore.png")
    overlay = vein_overlay(ore)
    save_image(overlay, f"textures/block/{ore.id}_veins.png")
    for prefix, base in BASES[ore.dimension]:
        top = "minecraft:block/deepslate_top" if prefix else base
        full = {side: {"uv": [0, 0, 16, 16], "texture": "#top" if side in ("up", "down") else "#base", "cullface": side}
                for side in ("north", "south", "east", "west", "up", "down")}
        veins = {side: {"uv": [0, 0, 16, 16], "texture": "#veins", "cullface": side} for side in full}
        elements = [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": full},
                    {"from": [0, 0, 0], "to": [16, 16, 16], "faces": veins}]
        for box in m.boxes:
            faces = {}
            for side in full:
                u, v = m.place(places, box, side)
                w, h = box.face_size(side)
                faces[side] = {"uv": [round(n * scale, 4) for n in (u, v, u + w, v + h)], "texture": "#ore"}
            element = {"from": [round(n, 3) for n in box.start], "to": [round(n, 3) for n in box.end], "faces": faces}
            if box.material.glow:
                element["neoforge_data"] = {"block_light": 12}
            elements.append(element)
        name = f"{prefix}{ore.id}_ore"
        save_json({"parent": "minecraft:block/block", "render_type": "minecraft:cutout",
                   "textures": {"base": base, "top": top, "veins": f"minesla:block/{ore.id}_veins",
                                "ore": f"minesla:block/{ore.id}_ore", "particle": base}, "elements": elements},
                  f"models/block/{name}.json")
        save_json({"parent": f"minesla:block/{name}"}, f"models/item/{name}.json")
        save_json({"variants": {"": {"model": f"minesla:block/{name}"}}}, f"blockstates/{name}.json")


def vein_overlay(ore):
    from PIL import Image
    image = Image.new("RGBA", (16, 16))
    source = paint(ore.main, 16, 16, "north")
    for index in range(5):
        cx, cy = 2 + noise(ore.id, index, "x") * 12, 2 + noise(ore.id, index, "y") * 12
        radius = 1.5 + noise(ore.id, index, "r") * 1.6
        for y in range(16):
            for x in range(16):
                away = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5 + noise(ore.id, x, y) * 1.1
                if away < radius:
                    image.putpixel((x, y), source.getpixel((x, y)))
                elif away < radius + 0.7:
                    image.putpixel((x, y), (*ore.main.colors[0], 255))
    return image


def backpack(level):
    """level 0: couro; 1: mithril; 2: Vazio, com um portal na tampa."""
    m = Model()
    trim = (GOLD, BY_ID["mithril"].main, BY_ID["voidite"].main)[level]
    glow = (None, BY_ID["mithril"].glow, BY_ID["voidite"].glow)[level]
    cloth = (LEATHER, BY_ID["mithril"].cloth, BY_ID["voidite"].cloth)[level]
    m.box((3, 1, 5), (13, 11, 11), cloth).box((2.6, 9.4, 4.4), (13.4, 13, 11.4), LEATHER if level else WOOD)
    m.box((3.4, 0.6, 5.4), (12.6, 1.4, 10.6), LEATHER)
    # Bolso da frente, bolsos laterais e fivelas.
    m.box((4.4, 1.8, 3), (11.6, 7, 5), cloth).box((4, 6, 2.6), (12, 7.8, 5), LEATHER)
    m.mirror_x((1, 1.6, 6), (3, 6.4, 10), cloth).mirror_x((0.8, 5.6, 5.8), (3, 6.8, 10.2), LEATHER)
    m.mirror_x((4.6, 7.4, 4), (5.8, 12, 4.6), trim).center(8, 5.4, 2.4, 1.8, 2, 0.8, trim)
    m.mirror_x((4, 1.6, 11), (5.6, 11, 12), LEATHER).center(8, 13, 8, 3.4, 1, 1.4, LEATHER)
    # Saco de dormir enrolado em cima.
    m.box((2, 13, 6), (14, 16, 9.6), (BY_ID["sangrite"].cloth, BY_ID["mithril"].cloth, BY_ID["voidite"].cloth)[level])
    m.mirror_x((4, 12.8, 5.8), (5, 16.2, 9.8), trim)
    if glow:
        m.center(8, 8.6, 4.2, 2.4, 2.4, 0.8, glow, ("z", 45)).mirror_x((2.4, 1.4, 4.8), (3.4, 9.4, 5.4), trim)
    if level == 2:
        m.mirror_x((13, 3, 6.4), (13.8, 9, 7.2), glow).center(8, 2.6, 2.6, 5, 0.8, 0.6, glow)
    return m


# Nevária

def frostfang():
    """Uma presa de gelo que se curva, presa em aço claro e enrolada em pele."""
    m = Model()
    m.center(C, 0, C, 1.4, 4.4, 1.4, NEVARIA.cloth).center(C, -1.4, C, 2.4, 1.6, 2.4, NEVARIA.main).center(C, -1.2, C, 1.2, 1.2, 2.8, NEVARIA.glow, ("z", 45))
    m.center(C, 4.2, C, 6.4, 1.4, 2, NEVARIA.main).center(C, 3.6, C, 3.4, 2.4, 2.6, FUR).center(C, 4.2, C, 1.3, 1.3, 3, NEVARIA.glow, ("z", 45))
    m.mirror_x((C - 4.4, 4.6, C - 0.6), (C - 2.8, 7.4, C + 0.6), NEVARIA.main, ("z", 22.5))
    x = 0.0
    for i, (wide, tall) in enumerate(((3.4, 3.4), (3.2, 3.4), (2.8, 3.4), (2.3, 3.2), (1.6, 2.8))):
        y = 5.6 + i * 3
        m.center(C + x, y, C, wide, tall, 0.9, ICE).center(C + x - 0.3, y, C, wide * 0.36, tall, 1.3, NEVARIA.glow if i % 2 == 0 else ICE)
        # Farpas no lado de fora da curva.
        m.center(C + x - wide / 2, y + 1, C, 1.3, 1.3, 0.6, ICE, ("z", 45))
        x += 0.22 * (i + 1) * 0.8
    m.center(C + x - 0.1, 20.2, C, 1.1, 2.4, 0.6, ICE, ("z", -22.5))
    return m, 0.9


def glacier_halberd():
    """Haste comprida com um machado de gelo de um lado, um gancho do outro e uma ponta de lança."""
    m = Model()
    m.center(C, -14, C, 1.4, 34, 1.4, WOOD).center(C, -14.8, C, 2.2, 1.8, 2.2, NEVARIA.main)
    m.center(C, -2, C, 1.8, 6, 1.8, NEVARIA.cloth).center(C, 9, C, 2, 1, 2, NEVARIA.main).center(C, 10, C, 3, 2.4, 3, FUR)
    m.center(C, 14, C, 2.6, 6, 2.4, NEVARIA.main).center(C, 16, C, 1.7, 1.7, 2.9, NEVARIA.glow, ("z", 45))
    m.box((C - 4.6, 14.2, C - 0.7), (C - 1.2, 19.4, C + 0.7), NEVARIA.main)
    m.box((C - 7.4, 12.6, C - 0.5), (C - 4.2, 21, C + 0.5), ICE).box((C - 8.6, 14, C - 0.25), (C - 7.2, 19.6, C + 0.25), NEVARIA.glow)
    m.box((C - 7.6, 19.8, C - 0.4), (C - 5.2, 22.2, C + 0.4), ICE, ("z", 45)).box((C - 7.6, 11.4, C - 0.4), (C - 5.2, 13.8, C + 0.4), ICE, ("z", 45))
    m.box((C + 1.2, 15.8, C - 0.6), (C + 4.8, 17.8, C + 0.6), NEVARIA.main).box((C + 4, 13.8, C - 0.4), (C + 6, 17.4, C + 0.4), ICE, ("z", 22.5))
    m.center(C, 20, C, 2.4, 6, 1, ICE).center(C, 20.4, C, 0.9, 5.4, 1.4, NEVARIA.glow).center(C, 25, C, 1.7, 1.7, 0.9, ICE, ("z", 45))
    return m, 1.05


BROTH = Material("broth", ramp("#4a240c", "#6e3814", "#94521e", "#b8702e", "#d89448"), "bone")
CARROT = Material("carrot", ramp("#a04808", "#d06810", "#f08c28", "#ffb060"), "bone")
MEAT = Material("meat", ramp("#3c1c10", "#5c2e1c", "#80442a", "#a4603e", "#c48058"), "bone")
CRUST = Material("crust", ramp("#6a3a10", "#94581c", "#c07e30", "#dca04c", "#f4c878"), "bone")
HONEY = Material("honey", ramp("#b86404", "#e88c0c", "#ffb42c", "#ffd870", "#fff2b8"), "crystal")
CLAY = Material("clay", ramp("#1c3458", "#2c4c7c", "#4068a0", "#5c88c0", "#8cb0dc"), "bone")
TEA = Material("tea", ramp("#6a1c14", "#94301c", "#c04c28", "#e07040", "#f49c68"), "bone")
STEAM = Material("steam", ramp("#c8d4dc", "#dce6ec", "#eef4f8", "#ffffff"), "cloth")


def bowl(m, side, y, tall, half):
    """Quatro paredes e um fundo. ``half`` é metade da largura."""
    for z in (C - half, C + half - 1):
        m.box((C - half, y, z), (C + half, y + tall, z + 1), side)
    m.box((C - half, y, C - half + 1), (C - half + 1, y + tall, C + half - 1), side).box((C + half - 1, y, C - half + 1), (C + half, y + tall, C + half - 1), side)
    return m


def northern_stew():
    m = Model()
    m.center(C, 2, C, 7, 1.6, 7, WOOD).center(C, 3.4, C, 10, 2, 10, WOOD)
    bowl(m, WOOD, 5, 3.4, 6).center(C, 5, C, 10, 2.2, 10, BROTH)
    m.center(6, 6.6, 6.4, 3, 1.8, 2.6, MEAT, ("y", 22.5)).center(10.2, 6.6, 9.6, 2.8, 2, 2.8, MEAT, ("y", 45))
    m.center(9.8, 6.8, 5.6, 1.8, 1.2, 1.8, CARROT).center(5.6, 6.8, 10, 1.8, 1.2, 1.8, CARROT, ("y", 22.5)).center(7.8, 6.8, 8.2, 1.2, 1.2, 1.2, BY_ID["sangrite"].main)
    m.box((11, 6, 7), (12.2, 13, 8.2), WOOD, ("z", -22.5))
    return m


def honey_bread():
    m = Model()
    m.box((2, 3, 5), (14, 7, 11), CRUST).box((3, 6.6, 5.6), (13, 8.4, 10.4), CRUST)
    m.box((3.6, 8, 5.4), (12.4, 9, 10.6), HONEY)
    for x, z, low in ((4.6, 4.7, 4.4), (8.2, 4.7, 5.4), (11, 4.7, 3.8), (6.4, 10.6, 5), (10, 10.6, 4.2)):
        m.box((x - 0.8, low, z), (x + 0.8, 8.4, z + 0.7), HONEY)
    for x in (5, 8, 11):
        m.center(x, 8.7, 8, 0.9, 0.8, 5, CRUST, ("y", 22.5))
    return m


def hot_tea():
    m = Model()
    m.center(C, 2, C, 6.4, 1.2, 6.4, NEVARIA.main).center(C, 3, C, 6.8, 1, 6.8, CLAY)
    bowl(m, CLAY, 3.6, 6.4, 4).center(C, 4, C, 6.4, 5, 6.4, TEA)
    m.center(C, 6, C, 8.3, 1, 8.3, NEVARIA.main).center(7, 8.7, 7.4, 1.4, 0.8, 1.4, BY_ID["sangrite"].main).center(9.2, 8.7, 9, 1.2, 0.7, 1.2, BY_ID["sangrite"].main)
    m.box((11.6, 8, 7.4), (14, 9.2, 8.6), CLAY).box((13, 5, 7.4), (14.2, 9.2, 8.6), CLAY).box((11.6, 4.6, 7.4), (14, 5.8, 8.6), CLAY)
    m.box((6.4, 10.6, 7.4), (7.4, 13.4, 8.4), STEAM, ("z", 22.5)).box((8.8, 11, 7.6), (9.8, 14.6, 8.6), STEAM, ("z", -22.5))
    return m


def atlas():
    """Livro de capa de couro com cantos de ouro e uma bússola de cristal na frente."""
    mana = BY_ID["mana_crystal"]
    m = Model()
    m.box((3, 1, 6.4), (13, 15, 7.4), LEATHER).box((3, 1, 9.6), (13, 15, 10.6), LEATHER).box((2.4, 1, 6.6), (3.4, 15, 10.4), LEATHER)
    m.box((3.4, 1.6, 7.4), (12.4, 14.4, 9.6), BONE)
    for y in (1, 12.6):
        m.box((10.8, y - 0.2, 6), (13.2, y + 2.6, 7), GOLD).box((10.8, y - 0.2, 10), (13.2, y + 2.6, 11), GOLD)
    for y in (3.4, 11.4):
        m.box((2, y, 6.2), (3.6, y + 1.2, 10.8), GOLD)
    # Bússola: aro, fundo escuro e a agulha.
    m.center(8, 8, 6.2, 5.6, 5.6, 0.8, GOLD, ("z", 45)).center(8, 8, 6, 5.6, 5.6, 0.8, GOLD).center(8, 8, 5.7, 4.2, 4.2, 0.6, DARK)
    m.center(8, 8, 5.4, 1, 5, 0.6, mana.glow, ("z", 45)).center(8, 8, 5.3, 1.4, 1.4, 0.6, GOLD)
    # Fita que marca a página.
    m.box((6, -0.6, 8.2), (7.2, 2, 8.8), BY_ID["sangrite"].cloth)
    return m


def crown():
    """Moeda grossa com uma coroa de três pontas dos dois lados."""
    m = Model()
    m.center(8, 8, 8, 11, 7, 2, GOLD).center(8, 8, 8, 7, 11, 2, GOLD).center(8, 8, 8, 9.4, 9.4, 1.8, GOLD)
    for z in (6.7, 9.3):
        m.center(8, 6, z, 6, 1.4, 0.5, LEATHER)
        for x in (5.6, 8, 10.4):
            m.center(x, 8, z, 1.2, 3.4, 0.5, LEATHER)
    return m


def crown_bag():
    """Saco de pano amarrado, com moedas aparecendo na boca."""
    m = Model()
    m.box((3.4, 0, 3.4), (12.6, 7, 12.6), LEATHER).box((2.6, 1, 4.4), (13.4, 6, 11.6), LEATHER).box((4.4, 1, 2.6), (11.6, 6, 13.4), LEATHER)
    m.box((5, 7, 5), (11, 9.4, 11), LEATHER).box((4.6, 8.4, 4.6), (11.4, 9.6, 11.4), GOLD).box((4, 9.6, 4), (12, 11.4, 12), LEATHER)
    m.center(6.6, 11.8, 7, 3.4, 1, 3.4, GOLD).center(9.6, 12, 8.8, 3.4, 1, 3.4, GOLD, ("z", 22.5)).center(7.4, 12.6, 9.6, 3, 1, 3, GOLD)
    m.center(8, 4, 2.4, 3, 3, 0.6, GOLD)
    return m


def seal_breaker():
    """Cadeado partido: a argola saltou de um lado e a rachadura brilha."""
    glow = BY_ID["mana_crystal"].glow
    m = Model()
    m.box((3, 1, 5.6), (13, 9, 10.4), DARK).box((2.6, 1.6, 6.2), (13.4, 2.8, 9.8), GOLD).box((2.6, 7.2, 6.2), (13.4, 8.4, 9.8), GOLD)
    for z in (5.4, 10.6):
        m.center(8, 5.4, z, 2.2, 2.2, 0.5, GOLD).center(8, 3.8, z, 1, 2, 0.5, GOLD)
        for x, y, turn in ((5.2, 6.4, 22.5), (6.2, 4.4, -22.5), (10.8, 5.8, -22.5), (10, 3.4, 22.5)):
            m.center(x, y, z, 0.7, 2.6, 0.4, glow, ("z", turn))
    # A argola gira para fora, presa só no lado esquerdo.
    m.box((3.8, 9, 7), (5.8, 14, 9), GOLD).box((3.8, 13, 7), (11.6, 15, 9), GOLD).box((9.8, 11, 7), (11.6, 14, 9), GOLD)
    m.center(10.8, 9.8, 8, 1, 1, 1, glow, ("y", 45))
    return m


BUILDERS = {"sword": sword, "dagger": dagger, "katana": katana, "battle_axe": battle_axe, "hammer": hammer,
            "greatsword": greatsword, "spear": spear, "scythe": scythe, "pickaxe": pickaxe, "axe": axe, "shovel": shovel}
GRIPS = {"greatsword": -2.0, "hammer": 0, "spear": 0, "scythe": 0, "battle_axe": 0, "katana": 1.5}

if __name__ == "__main__":
    for metal in METALS:
        for kind, build in BUILDERS.items():
            model, size = build(metal)
            model.write_item(f"{metal.id}_{kind}", held_display(model, size, size * 0.8, GRIPS.get(kind, 2)))
        for name, shape in ((metal.item, ingot(metal)), (metal.drop, raw(metal))):
            shape.write_item(name, object_display(shape))
    for ore in ORES:
        if not ore.metal:
            shape = crystal(ore)
            shape.write_item(ore.id, object_display(shape, 15))
        ore_block(ore)
    for school in SCHOOLS:
        for level, (tier_id, *_) in enumerate(STAFF_TIERS):
            model, size = staff(school, level)
            model.write_item(f"{tier_id}_{school.id}_staff", held_display(model, size, size * 0.8, 2))
    for level, name in enumerate(("leather", "mithril", "voidite")):
        shape = backpack(level)
        shape.write_item(f"{name}_backpack", object_display(shape, 14, 0.6))
    for build in (frostfang, glacier_halberd):
        model, size = build()
        model.write_item(build.__name__, held_display(model, size, size * 0.8, 2 if build is frostfang else 0))
    for build in (northern_stew, honey_bread, hot_tea):
        shape = build()
        shape.write_item(build.__name__, object_display(shape, 14, 0.34))
    # Trovália
    for build, hold in ((trovalia.stormneedle, 2), (trovalia.lightning_spear, 0)):
        model, size = build()
        model.write_item(build.__name__, held_display(model, size, size * 0.8, hold))
    for build in (trovalia.meat_pie, trovalia.silver_cheese, trovalia.fruit_juice):
        shape = build()
        shape.write_item(build.__name__, object_display(shape, 14, 0.34))
    # Cada país depois de Nevária fica em um arquivo próprio.
    for country in (itens_solaria, itens_realeza, itens_cindaria):
        for name, (build, hand) in country.WEAPONS.items():
            model, size = build()
            model.write_item(name, held_display(model, size, size * 0.8, hand))
        for build in getattr(country, "FOODS", ()):
            shape = build()
            shape.write_item(build.__name__, object_display(shape, 14, 0.34))
    import itens_umbralia as umbralia
    for build, grip_at in umbralia.WEAPONS.items():
        model, size = build()
        model.write_item(build.__name__, held_display(model, size, size * 0.8, grip_at))
    for build in umbralia.FOODS:
        shape = build()
        shape.write_item(build.__name__, object_display(shape, 14, 0.34))
    # Estelária
    import itens_estelaria as estelaria
    for name, (build, hand) in estelaria.WEAPONS.items():
        model, size = build()
        model.write_item(name, held_display(model, size, size * 0.8, hand))
    for build in estelaria.FOODS:
        shape = build()
        shape.write_item(build.__name__, object_display(shape, 14, 0.34))
    shape = atlas()
    shape.write_item("traveler_atlas", object_display(shape, 14, 0.42))
    for build in (crown, crown_bag, seal_breaker):
        shape = build()
        shape.write_item(build.__name__, object_display(shape, 13, 0.3))
    for name, war in (("war_core", True), ("arcane_core", False)):
        shape = core(war)
        shape.write_item(name, object_display(shape))
