"""Os móveis e enfeites que existem em cada um dos seis estilos. Cada função desenha uma peça; ``decoracao.py`` grava tudo."""
from dataclasses import dataclass

from moldes import CLEAR, CUTOUT, Design


@dataclass(frozen=True)
class Style:
    id: str
    pt: str
    en: str
    plank: str
    beam: str
    dark: str
    stone: str
    metal: str
    cloth: str
    light: str
    flowers: tuple
    accent: str  # ingrediente que só este reino usa
    rock: str  # bloco de pedra das receitas


STYLES = [
    Style("nevaria", "Nevária", "Nevaria", "spruce_planks", "stripped_spruce_log", "spruce_log", "polished_diorite", "iron_block", "blue_wool", "glowstone",
          ("blue_orchid", "cornflower", "white_tulip"), "minecraft:snow_block", "minecraft:polished_diorite"),
    Style("trovalia", "Trovália", "Trovalia", "oak_planks", "stripped_oak_log", "stripped_spruce_log", "tuff_bricks", "copper_block", "orange_wool", "ochre_froglight_side",
          ("orange_tulip", "dandelion", "oxeye_daisy"), "minecraft:copper_ingot", "minecraft:tuff_bricks"),
    Style("solaria", "Solária", "Solaria", "acacia_planks", "stripped_acacia_log", "stripped_jungle_log", "cut_sandstone", "gold_block", "red_wool", "shroomlight",
          ("poppy", "red_tulip", "dandelion"), "minecraft:gold_nugget", "minecraft:cut_sandstone"),
    Style("umbralia", "Umbrália", "Umbralia", "dark_oak_planks", "stripped_dark_oak_log", "stripped_crimson_stem", "polished_deepslate", "netherite_block", "purple_wool",
          "pearlescent_froglight_side", ("allium", "brown_mushroom", "red_mushroom"), "minecraft:amethyst_shard", "minecraft:polished_deepslate"),
    Style("cindaria", "Cindária", "Cindaria", "crimson_planks", "stripped_crimson_stem", "polished_basalt_side", "polished_blackstone_bricks", "gold_block", "black_wool", "magma",
          ("crimson_roots", "crimson_fungus", "warped_fungus"), "minecraft:blackstone", "minecraft:polished_blackstone_bricks"),
    Style("estelaria", "Estelária", "Estelaria", "birch_planks", "quartz_pillar", "stripped_cherry_log", "quartz_bricks", "gold_block", "white_wool", "sea_lantern",
          ("allium", "azure_bluet", "lily_of_the_valley"), "minecraft:quartz", "minecraft:quartz_bricks"),
]


# Detalhes que dão a cara de cada reino

def finial(d, s, x, y, z):
    """A ponta de postes, encostos e cabeceiras."""
    if s.id == "nevaria":
        d.mid(x, y, z, 2.4, 1.6, 2.4, "packed_ice", ("y", 45)).mid(x, y + 1.6, z, 1.2, 1.8, 1.2, "packed_ice")
    elif s.id == "trovalia":
        d.mid(x, y, z, 3, 1.8, 3, "copper_block").mid(x, y + 1.8, z, 1, 2.2, 1, "gold_block")
    elif s.id == "solaria":
        d.mid(x, y, z, 1.4, 0.8, 1.4, "gold_block").mid(x, y + 0.8, z, 2.8, 2, 2.8, "gold_block").mid(x, y + 2.8, z, 1, 1, 1, "gold_block")
    elif s.id == "umbralia":
        d.mid(x, y, z, 1.2, 1.8, 1.2, "mushroom_stem").mid(x, y + 1.6, z, 3.6, 1.4, 3.6, "purple_terracotta").mid(x, y + 3, z, 2, 0.7, 2, "purple_terracotta")
    elif s.id == "cindaria":
        d.mid(x, y, z, 3, 1, 3, "polished_blackstone").mid(x, y + 1, z, 1.8, 2.2, 1.8, "magma", glow=True)
    else:
        d.mid(x, y, z, 1.6, 3.4, 1.6, "amethyst_block", ("y", 45), glow=True).mid(x, y, z, 2.4, 0.8, 2.4, "gold_block")


def emblem(d, s, x, y, z, size=1.0):
    """O símbolo do reino em relevo, em uma face virada para o norte. ``y`` é o meio."""
    u = size
    if s.id == "nevaria":
        for turn in (None, ("z", 45)):
            d.mid(x, y - 2.6 * u, z, 0.9 * u, 5.2 * u, 0.7, "snow", turn).mid(x, y - 0.45 * u, z, 5.2 * u, 0.9 * u, 0.7, "snow", turn)
    elif s.id == "trovalia":
        d.mid(x, y - 2 * u, z, 4 * u, 4 * u, 0.8, "copper_block").mid(x, y - 2 * u, z, 4 * u, 4 * u, 0.7, "copper_block", ("z", 45))
        d.mid(x, y - 0.8 * u, z, 1.6 * u, 1.6 * u, 1.2, "polished_basalt_top")
    elif s.id == "solaria":
        d.mid(x, y - 1.8 * u, z, 3.6 * u, 3.6 * u, 0.8, "gold_block").mid(x, y - 1.8 * u, z, 3.6 * u, 3.6 * u, 0.7, "gold_block", ("z", 45))
        d.mid(x, y - 0.35 * u, z, 6.4 * u, 0.7 * u, 0.5, "gold_block").mid(x, y - 3.2 * u, z, 0.7 * u, 6.4 * u, 0.5, "gold_block")
    elif s.id == "umbralia":
        d.mid(x, y - 2.6 * u, z, 1.6 * u, 3 * u, 0.8, "mushroom_stem").mid(x, y, z, 5 * u, 1.6 * u, 1, "amethyst_block").mid(x, y + 1.5 * u, z, 3 * u, 1.1 * u, 0.9, "amethyst_block")
    elif s.id == "cindaria":
        d.mid(x, y - 2 * u, z, 4 * u, 4 * u, 0.6, "polished_blackstone", ("z", 45)).mid(x, y - 1.3 * u, z, 2.6 * u, 2.6 * u, 1, "magma", ("z", 45), glow=True)
    else:
        d.mid(x, y - 3 * u, z, 1.1 * u, 6 * u, 0.7, "gold_block").mid(x, y - 0.55 * u, z, 6 * u, 1.1 * u, 0.7, "gold_block")
        d.mid(x, y - 1.3 * u, z, 2.6 * u, 2.6 * u, 1, "amethyst_block", ("z", 45), glow=True)


def crown(d, s, x0, x1, y, z0, z1):
    """O remate de encostos, cabeceiras e armários: a silhueta é diferente em cada reino."""
    w, m, z = x1 - x0, (x0 + x1) / 2, (z0 + z1) / 2
    if s.id == "nevaria":
        d.box(x0 - 1, y, z0 - 0.4, x1 + 1, y + 2, z1 + 0.4, s.beam)
        d.box(x0 + w * 0.15, y - 2.6, z0 - 0.7, x1 - w * 0.15, y + 2.5, z1 + 0.7, "~fur")
    elif s.id == "trovalia":
        d.box(x0, y, z0, x1, y + 2, z1, s.dark).box(m - w * 0.28, y + 2, z0, m + w * 0.28, y + 3.4, z1, s.metal)
        for x in (x0 + 1, x1 - 1):
            d.mid(x, y - 1, z, 1.6, 5, 1.6, s.metal)
    elif s.id == "solaria":
        for i, part in enumerate((0.5, 0.38, 0.22)):
            d.box(m - w * part, y + i * 1.5, z0, m + w * part, y + i * 1.5 + 1.5, z1, s.metal if i == 2 else s.beam)
    elif s.id == "umbralia":
        for i, part in enumerate((0.5, 0.36, 0.22, 0.09)):
            d.box(m - w * part, y + i * 2, z0, m + w * part, y + i * 2 + 2, z1, s.dark if i % 2 else s.beam)
    elif s.id == "cindaria":
        d.box(x0 - 0.6, y, z0 - 0.3, x1 + 0.6, y + 2, z1 + 0.3, "polished_blackstone")
        d.box(x0 - 0.6, y + 2, z0, x0 + 1.6, y + 5, z1, "polished_blackstone").box(x1 - 1.6, y + 2, z0, x1 + 0.6, y + 5, z1, "polished_blackstone")
        d.box(m - 1.6, y + 2, z0, m + 1.6, y + 3, z1, s.metal)
    else:
        d.box(x0, y, z0, x1, y + 1.4, z1, s.metal)
        for x in (x0 + 0.8, x1 - 0.8):
            d.mid(x, y + 1.4, z, 1.6, 2.4, z1 - z0, s.beam)
        d.mid(m, y + 1, z, 2.4, 4.4, 1.8, "amethyst_block", ("z", 45), glow=True)


def cushion(d, s, x0, z0, x1, z1, y, high=1.6):
    if s.id == "nevaria":
        d.box(x0 - 0.4, y, z0 - 0.4, x1 + 0.4, y + high * 0.8, z1, "~fur").box(x0 + 1, y - 2, z0 - 0.6, x1 - 1, y, z0 - 0.2, "~fur")
    elif s.id == "solaria":
        d.box(x0, y, z0, x1, y + high, z1, s.cloth)
        for x in (x0, x1):
            d.mid(x, y + 0.3, z0, 1.1, 1.1, 1.1, "gold_block")
    else:
        d.box(x0, y, z0, x1, y + high, z1, s.cloth)


# Assentos

def chair(s):
    d = Design().legs(3, 3, 13, 13, 7, 2, s.beam).box(2.5, 7, 2.5, 13.5, 9, 13.5, s.plank)
    cushion(d, s, 3.5, 3, 12.5, 11.4, 9, 1.2)
    for x in (3, 11):
        d.box(x, 9, 11.4, x + 2, 19, 13.4, s.beam)
    if s.id in ("umbralia", "estelaria"):
        for x in (6, 9):
            d.box(x, 9, 12, x + 1, 19, 13, s.dark)
    else:
        d.box(5, 11, 12, 11, 17, 13, s.plank)
    crown(d, s, 3, 13, 19, 11.4, 13.4)
    return d.hold((2.5, 0, 2.5, 13.5, 9.5, 13.5), (3, 9, 11.4, 13, 21, 13.4))


def stool(s):
    d = Design().legs(4, 4, 12, 12, 8, 1.8, s.beam).box(3, 8, 3, 13, 10, 13, s.plank).box(5, 3, 7.4, 11, 4.2, 8.6, s.dark).box(7.4, 3, 5, 8.6, 4.2, 11, s.dark)
    cushion(d, s, 4, 4, 12, 12, 10, 1)
    return d.hold((3, 0, 3, 13, 10.5, 13))


def bench(s):
    d = Design((2, 1, 1))
    for x in (2, 27.5):
        d.box(x, 0, 3, x + 2.5, 7, 5, s.beam).box(x, 0, 11, x + 2.5, 7, 13.4, s.beam).box(x + 0.4, 9, 11.4, x + 2.1, 18, 13.4, s.beam)
        d.box(x, 9, 3, x + 2.5, 12, 4.4, s.dark).box(x, 12, 2.6, x + 2.5, 13.2, 13, s.dark)
    d.box(1, 7, 2.5, 31, 9, 13.5, s.plank)
    cushion(d, s, 5, 3, 27, 11, 9, 1)
    d.box(4, 12, 12, 28, 17, 13, s.plank)
    emblem(d, s, 16, 14.5, 11.7, 0.8)
    crown(d, s, 2, 30, 18, 11.6, 13.4)
    return d.hold((1, 0, 2.5, 31, 9.5, 13.5), (2, 9, 11.4, 30, 20, 13.4))


def armchair(s):
    d = Design().legs(1.4, 2, 14.6, 15, 2, 2, s.beam)
    d.box(1, 2, 2, 15, 7, 15, s.cloth).box(3.6, 7, 1.6, 12.4, 9.4, 12, "~fur" if s.id == "nevaria" else s.cloth)
    d.pair(0.4, 2, 1.6, 3.6, 12, 14, s.cloth).pair(0.2, 12, 1.2, 3.8, 13, 14, s.beam)
    d.box(2.4, 7, 11.4, 13.6, 20, 15, s.cloth)
    for x in (5.4, 8, 10.6):
        for y in (12, 15.6):
            d.mid(x, y, 11.4, 0.8, 0.8, 0.6, s.metal)
    crown(d, s, 2.4, 13.6, 20, 11.8, 14.8)
    return d.hold((0.4, 0, 1.6, 15.6, 9.4, 15), (0.4, 9.4, 1.6, 3.6, 13, 14), (12.4, 9.4, 1.6, 15.6, 13, 14), (2.4, 9.4, 11.4, 13.6, 22, 15))


def throne(s):
    d = Design((1, 2, 1)).box(0, 0, 0, 16, 2, 16, s.stone).box(1, 2, 2.4, 15, 8, 16, s.stone).box(0.6, 7.6, 2, 15.4, 9, 16, s.metal)
    cushion(d, s, 3, 3, 13, 12, 9, 1.4)
    d.pair(0.4, 9, 2.4, 3, 14, 14, s.beam).pair(0, 14, 2, 3.4, 15.4, 14, s.metal)
    for x in (1.7, 14.3):
        finial(d, s, x, 15.4, 3.6)
    d.box(1.4, 9, 12.6, 14.6, 28, 16, s.beam).box(3, 10.5, 12.2, 13, 27, 12.6, {"north": f"~curtain_{s.id}", "all": s.cloth})
    d.box(4, 15, 12, 12, 23, 12.2, {"north": f"~crest_{s.id}", "all": s.cloth}, fit=True, only=("north",))
    for x in (1.6, 14.4):
        d.mid(x, 9, 13.4, 2.4, 20, 2.4, s.metal if s.id != "nevaria" else "packed_ice")
        finial(d, s, x, 29, 13.4)
    crown(d, s, 2.4, 13.6, 28, 12.8, 15.4)
    emblem(d, s, 8, 5, 2.2, 0.8)
    return d.hold((0, 0, 0, 16, 9.5, 16), (0.4, 9.5, 2.4, 3, 15, 16), (13, 9.5, 2.4, 15.6, 15, 16), (1.4, 9.5, 12.6, 14.6, 31, 16))


# Mesas e balcões. As que se juntam vêm em três pedaços: o meio, a beirada norte e o canto nordeste.

def table(s):
    core = Design().box(0, 14, 0, 16, 16, 16, s.plank)
    edge = Design().box(0, 12, 1.4, 16, 14, 2.6, s.dark).box(0, 14.4, -0.3, 16, 15.6, 0, s.metal if s.id != "nevaria" else s.beam)
    corner = Design().box(12.4, 0, 1, 15, 14, 3.6, s.beam).box(11.9, 0, 0.5, 15.5, 2, 4.1, s.dark).box(11.9, 10.4, 0.5, 15.5, 12, 4.1, s.metal)
    if s.id == "nevaria":
        corner.box(12, 13, -0.5, 16.4, 16.2, 4, "~fur")
    core.hold((0, 13, 0, 16, 16, 16))
    corner.hold((12.4, 0, 1, 15, 13, 3.6))
    return core, edge, corner


def counter(s):
    def front(d, x0, x1):
        d.box(x0, 0, 1.6, x1, 1.6, 2, s.dark).box(x0, 12.4, 1.6, x1, 14, 2, s.dark)
    straight = Design().box(0, 0, 2, 16, 14, 16, s.plank).box(0, 14, 0, 16, 16, 16, s.beam if s.id != "estelaria" else "quartz_block_side")
    front(straight, 0, 16)
    for x in (0, 14):
        straight.box(x, 1.6, 1.6, x + 2, 12.4, 2, s.dark)
    emblem(straight, s, 8, 7, 1.8, 0.9)
    outer = Design().box(2, 0, 2, 16, 14, 16, s.plank).box(0, 14, 0, 16, 16, 16, s.beam if s.id != "estelaria" else "quartz_block_side")
    outer.box(1.4, 0, 1.4, 4, 14, 4, s.dark).box(4, 0, 1.6, 16, 1.6, 2, s.dark).box(4, 12.4, 1.6, 16, 14, 2, s.dark)
    outer.box(1.6, 0, 4, 2, 1.6, 16, s.dark).box(1.6, 12.4, 4, 2, 14, 16, s.dark)
    inner = Design().box(0, 0, 2, 16, 14, 16, s.plank).box(2, 0, 0, 16, 14, 2, s.plank).box(0, 14, 0, 16, 16, 16, s.beam if s.id != "estelaria" else "quartz_block_side")
    inner.box(0, 0, 1.6, 2, 1.6, 2, s.dark).box(1.6, 0, 0, 2, 1.6, 2, s.dark)
    for each in (straight, outer, inner):
        each.hold((0, 0, 2, 16, 16, 16) if each is not outer else (2, 0, 2, 16, 16, 16))
    return straight, outer, inner


def counter_gate(s):
    top = s.beam if s.id != "estelaria" else "quartz_block_side"
    shut = Design().box(0, 2, 3, 16, 12, 4.4, s.plank).box(0, 14, 0, 16, 16, 16, top).box(0, 2, 2.6, 16, 3.4, 3, s.dark).box(0, 10.6, 2.6, 16, 12, 3, s.dark)
    shut.mid(13.6, 7, 2.6, 1.4, 1.4, 1, s.metal)
    wide = Design().box(0.6, 2, 3, 2, 12, 16, s.plank).box(0, 16, 0, 1.6, 31, 16, top).mid(0.4, 7, 14, 1, 1.4, 1.4, s.metal)
    shut.hold((0, 2, 0, 16, 16, 16))
    wide.hold((0, 2, 0, 2, 31, 16))
    return shut, wide


# Guardar coisas

def bookcase(s):
    d = Design().box(0, 0, 14.6, 16, 16, 16, s.plank).box(0, 0, 5, 1.6, 16, 14.6, s.beam).box(14.4, 0, 5, 16, 16, 14.6, s.beam)
    d.box(1.6, 0, 5, 14.4, 1.4, 14.6, s.plank).box(1.6, 7.4, 5, 14.4, 8.6, 14.6, s.plank).box(1.6, 15, 5, 14.4, 16, 14.6, s.plank)
    d.box(1.6, 1.4, 7, 9.4, 6.6, 13, {"all": "~books"}).box(6.4, 8.6, 7, 14.4, 14, 13, {"all": "~books"})
    d.mid(12, 1.4, 9.6, 3, 2.6, 3, s.metal)
    finial(d, s, 12, 4, 9.6)
    d.mid(3.8, 8.6, 9.6, 2.8, 3.4, 2.8, s.stone)
    finial(d, s, 3.8, 12, 9.6) if s.id != "umbralia" else d.mid(3.8, 12, 9.6, 1.4, 2, 1.4, "candle")
    return d.hold((0, 0, 5, 16, 16, 16))


def wardrobe(s):
    d = Design((1, 2, 1)).box(0.6, 2, 3, 15.4, 28, 16, s.plank).box(0, 0, 2.4, 16, 2, 16, s.dark).box(0, 28, 2.4, 16, 29.6, 16, s.beam)
    for x in (1.4, 8.3):
        d.box(x, 3, 2.5, x + 6.3, 27, 3, s.beam).box(x + 1.2, 4.4, 2.2, x + 5.1, 14, 2.5, s.dark).box(x + 1.2, 16, 2.2, x + 5.1, 25.6, 2.5, s.dark)
    for x in (6.6, 8.6):
        d.box(x, 13.4, 1.6, x + 0.8, 17, 2.4, s.metal)
    crown(d, s, 1.4, 14.6, 29.6, 3, 5.4)
    return d.hold((0, 0, 2.4, 16, 30, 16))


def dresser(s):
    d = Design().legs(1, 3, 15, 15.6, 2.4, 2, s.dark).box(0.8, 2.4, 3, 15.2, 14, 16, s.plank).box(0, 14, 2, 16, 15.6, 16, s.beam)
    for i, y in enumerate((3.2, 6.8, 10.4)):
        d.box(1.8, y, 2.5, 14.2, y + 3, 3, s.beam)
        for x in (5, 11):
            d.mid(x, y + 1, 2.2, 1.2, 1, 0.8, s.metal)
    return d.hold((0, 0, 2, 16, 15.6, 16))


def double_bed(s):
    """A cabeceira fica no norte e os pés no sul."""
    d = Design((2, 1, 2)).legs(0.6, 0.4, 31.4, 31.6, 4, 2.4, s.beam).box(0.6, 3, 1, 31.4, 6, 31, s.plank).box(1.6, 6, 2, 30.4, 9, 30.4, "white_wool")
    for x in (3, 17.6):
        d.box(x, 9, 2.6, x + 11.4, 11, 8.6, "white_wool")
    blanket = "~fur" if s.id == "nevaria" else s.cloth
    d.box(1.2, 4.6, 11, 30.8, 9.8, 30.8, blanket).box(1.1, 4.4, 10, 30.9, 10, 12.4, "white_wool" if s.id not in ("nevaria", "estelaria") else s.cloth if s.id == "nevaria" else "purple_wool")
    d.box(1.2, 4.5, 24, 30.8, 10, 27, f"~trim_{s.id}")
    d.box(1, 6, 0, 31, 17, 1.8, s.plank)
    for x in (1.2, 30.8):
        d.mid(x, 4, 1, 2.4, 16, 2.4, s.beam).mid(x, 4, 31, 2.4, 8, 2.4, s.beam)
        finial(d, s, x, 20, 1)
        finial(d, s, x, 12, 31)
    d.box(2, 6, 30.6, 30, 10, 31.6, s.plank)
    crown(d, s, 4, 28, 17, 0.2, 1.6)
    d.box(12, 9.6, 1.8, 20, 17.6, 2, {"all": f"~crest_{s.id}"}, fit=True, only=("south",))
    return d.hold((0.6, 0, 0, 31.4, 9.5, 31.6), (1, 9.5, 0, 31, 18, 2))


# Tecidos

def curtain(s):
    cloth = f"~curtain_{s.id}"
    shut = Design().box(0, 0, 13, 16, 16, 14.4, cloth)
    wide = Design().box(0, 0, 12.6, 3.4, 16, 14.8, cloth).box(12.6, 0, 12.6, 16, 16, 14.8, cloth)
    rod = Design().box(-1, 15, 13, 17, 16.4, 14.4, s.metal).box(0, 12.4, 12.4, 16, 15, 15, f"~trim_{s.id}")
    for x in (-1.4, 17.4):
        rod.mid(x, 14.6, 13.7, 1.4, 2.2, 2.2, s.metal)
    return shut, wide, rod


def runner(s):
    core = Design().box(0, 0, 0, 16, 1, 16, f"~runner_{s.id}")
    edge = Design().box(0, 0, -0.02, 16, 1.08, 2, f"~trim_{s.id}")
    return core, edge


def standard(s):
    d = Design((1, 2, 1)).box(0.6, 29.4, 13.6, 15.4, 30.8, 15, s.beam)
    for x in (0.6, 15.4):
        d.mid(x, 29, 14.3, 1.6, 2.2, 2, s.metal)
    d.box(2, 6, 14.2, 14, 29.4, 14.8, f"~curtain_{s.id}").box(2, 6, 14.1, 14, 8, 14.9, f"~trim_{s.id}").box(2, 27, 14.1, 14, 29, 14.9, f"~trim_{s.id}")
    d.box(3, 13, 14.05, 13, 23, 14.05, f"~crest_{s.id}", fit=True, only=("north",))
    for x, y in ((2, 3.6), (8, 1.6), (11, 3.6)) if s.id in ("umbralia", "cindaria") else ((2, 3.6), (6.5, 3.6), (11, 3.6)):
        d.box(x, y, 14.2, x + 3, 6, 14.8, s.cloth)
    return d.hold((1, 2, 13.6, 15, 31, 15))


def crest_glass(s):
    d = Design().box(0, 0, 7.4, 16, 16, 8.6, f"~crest_glass_{s.id}")
    d.render = CLEAR
    return d


# Luz

def lamp_head(d, s, x, y, z, wide=5, high=6):
    """Uma lanterna no estilo do reino: base, luz, quatro cantos e telhadinho."""
    h = wide / 2
    d.mid(x, y, z, wide + 1, 1, wide + 1, s.metal).mid(x, y + 1, z, wide - 1.4, high - 1, wide - 1.4, s.light, glow=True)
    for a in (-1, 1):
        for b in (-1, 1):
            d.mid(x + a * (h - 0.3), y + 1, z + b * (h - 0.3), 0.9, high - 1, 0.9, s.dark)
    roof = {"nevaria": "packed_ice", "trovalia": "copper_block", "solaria": "gold_block", "umbralia": "purple_terracotta", "cindaria": "polished_blackstone",
            "estelaria": "purpur_block"}[s.id]
    d.mid(x, y + high, z, wide + 1.6, 1.2, wide + 1.6, roof).mid(x, y + high + 1.2, z, wide - 1.6, 1.2, wide - 1.6, roof)


def wall_lantern(s):
    d = Design().box(6, 6, 14.6, 10, 14, 16, s.beam).box(7.2, 12, 5, 8.8, 13.4, 14.6, s.metal).box(7.4, 8.4, 11.4, 8.6, 9.6, 14.6, s.metal, ("x", 45))
    lamp_head(d, s, 8, 2.4, 7, 4.6, 6)
    d.mid(8, 10.6, 7, 0.8, 1.6, 0.8, s.metal)
    return d.hold((5, 2, 4, 11, 14, 16))


def chandelier(s):
    d = Design().mid(8, 8, 8, 1, 8, 1, s.metal).mid(8, 15, 8, 4, 1, 4, s.metal).mid(8, 4, 8, 3, 4, 3, s.beam)
    d.box(-1, 5, 7.2, 17, 6.4, 8.8, s.beam).box(7.2, 5, -1, 8.8, 6.4, 17, s.beam)
    for x, z in ((-0.5, 8), (16.5, 8), (8, -0.5), (8, 16.5)):
        d.mid(x, 6.4, z, 3, 0.8, 3, s.metal)
        if s.id in ("nevaria", "umbralia", "solaria"):
            d.mid(x, 7.2, z, 1.6, 3.4, 1.6, "candle").flame(x, 11.6, z)
        else:
            d.mid(x, 7.2, z, 2.2, 2.6, 2.2, s.light, glow=True)
    finial(d, s, 8, 1.6, 8)
    return d.hold((0, 3, 0, 16, 11, 16))


def candelabra(s):
    d = Design().mid(8, 0, 8, 7, 1.2, 7, s.stone).mid(8, 1.2, 8, 4, 1, 4, s.metal).mid(8, 2.2, 8, 1.4, 8, 1.4, s.metal).box(2.4, 8, 7.4, 13.6, 9.2, 8.6, s.metal)
    for x, y in ((3, 9.2), (8, 10.2), (13, 9.2)):
        d.mid(x, y, 8, 2.6, 0.7, 2.6, s.metal).mid(x, y + 0.7, 8, 1.4, 3, 1.4, "candle").flame(x, y + 4.8, 8)
    emblem(d, s, 8, 5.6, 7, 0.5)
    return d.hold((2, 0, 4.5, 14, 14, 11.5))


def street_lamp(s):
    d = Design((1, 3, 1)).mid(8, 0, 8, 9, 2, 9, s.stone).mid(8, 2, 8, 6.4, 4, 6.4, s.stone).mid(8, 6, 8, 3, 25, 3, s.beam).mid(8, 6, 8, 4.4, 1.4, 4.4, s.metal)
    if s.id in ("trovalia", "umbralia"):
        # Braços com a luz pendurada.
        d.mid(8, 31, 8, 3, 11, 3, s.beam)
        finial(d, s, 8, 42, 8)
        for x in ((1.6, 14.4) if s.id == "trovalia" else (14.4,)):
            low, high = min(x, 8), max(x, 8)
            d.box(low, 39, 7.2, high, 40.6, 8.8, s.metal).mid(x, 37.4, 8, 0.8, 2, 0.8, s.metal)
            lamp_head(d, s, x, 28.8, 8, 4.8, 6.4)
    else:
        lamp_head(d, s, 8, 31, 8, 7, 8)
        finial(d, s, 8, 41.4, 8)
    return d.hold((5, 0, 5, 11, 43, 11), (3.5, 0, 3.5, 12.5, 2, 12.5))


def fireplace(s):
    d = Design((3, 2, 1)).box(0, 0, 3, 11, 20, 16, s.stone).box(37, 0, 3, 48, 20, 16, s.stone).box(11, 14, 3, 37, 20, 16, s.stone).box(11, 0, 14, 37, 14, 16, "polished_blackstone_bricks")
    d.box(11, 0, 0, 37, 1, 14, "polished_blackstone").box(0, 0, 1.4, 4, 18, 3, s.beam).box(44, 0, 1.4, 48, 18, 3, s.beam)
    d.box(-1, 20, 0.4, 49, 22.4, 16, s.beam).box(5, 22.4, 6, 43, 32, 16, s.stone)
    for x in (15, 20, 25):
        d.box(x, 1, 5, x + 3, 4, 13, "campfire_log_lit")
    d.box(14, 1, 8, 34, 2, 13, "~embers", glow=True).box(13, 4, 7.6, 33, 6.6, 10.4, "campfire_log_lit")
    d.box(16, 2, 9, 32, 14, 9, "campfire_fire", fit=True, only=("north", "south"), glow=True).box(24, 2, 5, 24, 14, 13, "campfire_fire", fit=True, only=("west", "east"), glow=True)
    d.render = CUTOUT
    emblem(d, s, 24, 27, 5.6, 1.3)
    for x in (4, 44):
        d.mid(x, 22.4, 4, 1.6, 4, 1.6, "candle").flame(x, 27.4, 4)
    d.mid(12, 22.4, 4, 3, 2, 3, s.metal)
    finial(d, s, 12, 24.4, 4)
    d.flame(24, 10, 8)
    return d.hold((0, 0, 3, 11, 22, 16), (37, 0, 3, 48, 22, 16), (11, 14, 3, 37, 22, 16), (11, 0, 13, 37, 14, 16), (11, 0, 3, 37, 2, 13), (5, 22, 6, 43, 32, 16))


# Enfeites

def statue(s):
    t = s.stone
    d = Design((1, 2, 1)).box(0, 0, 0, 16, 3, 16, t).box(1.4, 3, 1.4, 14.6, 7, 14.6, t).box(1, 7, 1, 15, 8, 15, s.metal)
    emblem(d, s, 8, 5, 1.2, 0.6)
    d.pair(4.6, 8, 6.4, 7.6, 16, 9.8, t).box(4.4, 16, 6, 11.6, 24, 10, t).box(4, 15, 5.6, 12, 16.4, 10.4, s.metal)
    d.box(5.6, 24.4, 5.6, 10.4, 29.6, 10.4, t).box(3.6, 9, 10, 12.4, 24, 11, t)
    d.pair(1.8, 17, 6.2, 4.4, 24, 9.4, t).pair(1.4, 22, 5.6, 5, 25, 10.4, t)
    weapon = {"nevaria": "packed_ice", "trovalia": "copper_block", "solaria": "gold_block", "umbralia": "amethyst_block", "cindaria": "magma", "estelaria": "amethyst_block"}[s.id]
    d.box(6.6, 17, 3.4, 9.4, 18.6, 6.4, t)
    if s.id == "trovalia":
        d.mid(8, 8, 3.6, 1.2, 14, 1.2, s.beam).mid(8, 8, 3.6, 5, 4, 3.6, weapon)
    elif s.id == "umbralia":
        d.mid(2.8, 9, 4, 1, 20, 1, s.beam).box(-1.6, 27.4, 3.5, 5.4, 28.8, 4.5, weapon)
    elif s.id == "estelaria":
        d.mid(8, 8, 3.6, 0.8, 13, 0.8, weapon).mid(8, 20, 3.6, 3, 1, 1.4, s.metal)
        d.pair(-2, 15, 11, 3.6, 27, 12, t, ("z", 22.5))
    else:
        d.mid(8, 8, 3.6, 2, 11, 0.8, weapon, glow=s.id == "cindaria").mid(8, 19, 3.6, 5, 1, 1.4, s.metal).mid(8, 20, 3.6, 1, 2.4, 1, s.beam)
    # O que cada um tem na cabeça.
    if s.id in ("cindaria", "nevaria"):
        d.pair(3.4, 28, 7.4, 5.4, 32, 8.8, "bone_block_side", ("z", 22.5))
    elif s.id == "umbralia":
        d.box(5, 24, 5, 11, 30.4, 11, t).mid(8, 30.4, 8.6, 3, 1.6, 3, t)
    else:
        for x in (6, 8, 10):
            d.mid(x, 29.6, 5.8, 1, 1.8, 1, s.metal)
        d.box(5.2, 28.8, 5.2, 10.8, 29.8, 10.8, s.metal)
    return d.hold((0, 0, 0, 16, 8, 16), (3, 8, 4, 13, 30, 11))


def armor_display(s):
    plate = {"nevaria": "iron_block", "trovalia": "copper_block", "solaria": "gold_block", "umbralia": "netherite_block", "cindaria": "chiseled_polished_blackstone", "estelaria": "quartz_block_side"}[s.id]
    d = Design((1, 2, 1)).box(2, 0, 2, 14, 2, 14, s.plank).box(1.4, 0, 1.4, 14.6, 1, 14.6, s.dark).mid(8, 2, 8, 2, 24, 2, s.beam)
    d.pair(4.2, 2, 5.4, 7.6, 7, 11, plate).pair(4.6, 7, 6, 7.4, 13, 10, plate)
    d.box(4, 13, 5.4, 12, 23, 10.6, plate).box(5, 11.6, 5, 11, 14, 11, s.cloth).box(3.8, 14, 5.2, 12.2, 15.4, 10.8, s.beam)
    d.pair(1, 19, 5, 4.4, 24, 11, plate).pair(1.6, 14, 6, 4, 19, 10, s.cloth).box(5.4, 24, 5.2, 10.6, 30, 10.4, plate).box(6, 26.4, 5, 10, 27.4, 5.2, "black_concrete").box(7.6, 24.6, 4.9, 8.4, 27, 5.2, "black_concrete")
    d.box(4.6, 6, 10.6, 11.4, 23, 11.4, s.cloth)
    emblem(d, s, 8, 19, 5.1, 0.7)
    finial(d, s, 8, 30, 8)
    return d.hold((1.4, 0, 1.4, 14.6, 2, 14.6), (3, 2, 5, 13, 31, 11.4))


def screen(s):
    d = Design((2, 2, 1))
    for x, turn in ((0.6, 22.5), (8.4, -22.5), (16.2, 22.5), (24, -22.5)):
        pivot = (x + 3.7, 0, 8)
        for y in (0, 16):
            d.box(x, y + (1 if y == 0 else 0), 7.6, x + 7.4, y + 16 - (0 if y == 0 else 2), 8.4, "~paper" if s.id not in ("cindaria", "solaria") else f"~curtain_{s.id}", ("y", turn), pivot)
            for side in (x, x + 6.6):
                d.box(side, y, 7, side + 0.8, y + 16 - (0 if y == 0 else 1), 9, s.beam, ("y", turn), pivot)
        d.box(x, 1, 7.1, x + 7.4, 2.4, 8.9, s.dark, ("y", turn), pivot).box(x, 15.2, 7.1, x + 7.4, 16, 8.9, s.dark, ("y", turn), pivot)
        d.box(x, 29.4, 7.1, x + 7.4, 31, 8.9, s.dark, ("y", turn), pivot)
        d.box(x + 1.7, 20, 7.5, x + 5.7, 24, 7.5, f"~crest_{s.id}", ("y", turn), pivot, fit=True, only=("north",))
    return d.hold((0, 0, 6, 32, 31, 10))


def plants(d, s, spots, y, high=8):
    for i, (x, z) in enumerate(spots):
        flower = s.flowers[i % len(s.flowers)]
        for turn in (45, -45):
            d.box(x - 4, y, z, x + 4, y + high, z, flower, ("y", turn), (x, y, z), fit=True, only=("north", "south"))
    d.render = CUTOUT


def flower_box(s):
    d = Design().box(0, 3, 8, 16, 9, 16, s.plank).box(-0.2, 8, 7.6, 16.2, 9.6, 8.6, s.beam).box(-0.2, 3, 7.6, 16.2, 4.2, 8.6, s.beam).box(1, 9, 8.6, 15, 9.2, 16, "coarse_dirt")
    for x in (2, 12.6):
        d.box(x, 0.6, 9, x + 1.4, 3, 16, s.metal)
    plants(d, s, ((3.2, 12), (8, 12.4), (12.8, 12)), 9.2)
    return d.hold((0, 3, 8, 16, 10, 16))


def vase(s):
    d = Design().mid(8, 0, 8, 5, 1, 5, s.metal).mid(8, 1, 8, 7, 2, 7, s.stone).mid(8, 3, 8, 8.4, 4, 8.4, s.stone).mid(8, 7, 8, 6.4, 1.6, 6.4, s.stone).mid(8, 8.6, 8, 4.4, 1.6, 4.4, s.stone)
    d.mid(8, 10.2, 8, 6, 1, 6, s.metal)
    emblem(d, s, 8, 5, 3.6, 0.6)
    plants(d, s, ((8, 8), (6.8, 9), (9.2, 7)), 10.4, 9)
    return d.hold((3.8, 0, 3.8, 12.2, 11, 12.2))


def fence(s):
    """Poste e braço norte, nas medidas das cercas do jogo."""
    post = Design().mid(8, 0, 8, 4, 15, 4, s.beam).mid(8, 0, 8, 5, 2, 5, s.stone).mid(8, 13.4, 8, 5, 1.2, 5, s.metal)
    finial(post, s, 8, 15, 8)
    side = Design().box(7.2, 11, 0, 8.8, 13, 6, s.dark).box(7.2, 3, 0, 8.8, 4.6, 6, s.dark).box(7.5, 4.6, 1, 8.5, 11, 2.4, s.beam).box(7.5, 4.6, 3.8, 8.5, 11, 5.2, s.beam)
    side.mid(8, 13, 3, 1, 1.4, 1.4, s.metal)
    return post, side
