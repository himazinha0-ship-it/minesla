"""As peças que não mudam de um reino para outro: bebidas, feira, comida, livros, placas e troféus. Usado por ``decoracao.py``."""
import chefes_missao
import gerar_chefes
from moldes import CLEAR, CUTOUT, Design

WOOD, BEAM, DARK = "spruce_planks", "stripped_spruce_log", "dark_oak_planks"
IRON = "iron_block"


# Bebidas

DRINKS = ("beer", "mead", "cider", "red_wine", "white_wine", "berry_wine", "hot_tea")
IN_GLASS = ("red_wine", "white_wine", "berry_wine")


def mug(drink=None):
    d = Design()
    d.box(5, 0, 5, 11, 1, 11, BEAM).box(5, 1, 5, 6, 7, 11, WOOD).box(10, 1, 5, 11, 7, 11, WOOD).box(6, 1, 5, 10, 7, 6, WOOD).box(6, 1, 10, 10, 7, 11, WOOD)
    d.box(4.8, 1.6, 4.8, 11.2, 2.4, 11.2, IRON).box(4.8, 5, 4.8, 11.2, 5.8, 11.2, IRON)
    d.box(11, 5, 7.4, 13, 6, 8.6, BEAM).box(12, 2.4, 7.4, 13, 5, 8.6, BEAM).box(11, 1.6, 7.4, 13, 2.6, 8.6, BEAM)
    if drink == "beer":
        d.box(5.4, 6.4, 5.4, 10.6, 8, 10.6, "~foam").mid(9.6, 5.6, 5, 1.4, 2, 0.8, "~foam")
    elif drink:
        d.box(6, 1, 6, 10, 6.2, 10, "~tea" if drink == "hot_tea" else f"~{drink}")
    if drink == "cider":
        d.mid(8, 5.8, 8, 1.4, 1.4, 1.4, "red_concrete").mid(9.4, 6.4, 9, 0.5, 4, 0.5, "stripped_birch_log", ("z", -22.5))
    if drink == "mead":
        d.mid(7, 5, 9, 0.6, 5, 0.6, BEAM, ("z", 22.5)).mid(6.2, 9, 9, 1.8, 1.8, 1.8, "honeycomb_block")
    if drink == "hot_tea":
        d.mid(9, 6, 7, 1.6, 0.5, 1.2, "moss_block")
    return d.hold((5, 0, 5, 11, 7, 11))


def goblet(drink=None):
    d = Design().mid(8, 0, 8, 5, 0.8, 5, "~crystal").mid(8, 0.8, 8, 1, 3.4, 1, "~crystal").mid(8, 4.2, 8, 4, 0.8, 4, "~crystal")
    d.box(5.5, 5, 5.5, 6.1, 10, 10.5, "~crystal").box(9.9, 5, 5.5, 10.5, 10, 10.5, "~crystal").box(6.1, 5, 5.5, 9.9, 10, 6.1, "~crystal").box(6.1, 5, 9.9, 9.9, 10, 10.5, "~crystal")
    if drink:
        d.box(6.1, 5, 6.1, 9.9, 8.2, 9.9, f"~{drink}")
    d.render = CLEAR
    return d.hold((5.5, 0, 5.5, 10.5, 10, 10.5))


def keg():
    """Barril deitado, com a torneira para a frente."""
    d = Design().pair(1.4, 0, 2.4, 4.4, 3, 5, DARK).pair(1.4, 0, 11.6, 4.4, 3, 14.2, DARK).box(1.4, 0, 3, 14.6, 1.4, 4.4, DARK).box(1.4, 0, 12, 14.6, 1.4, 13.4, DARK)
    ends = {"side": "barrel_side", "north": "barrel_bottom", "south": "barrel_bottom"}
    d.box(3, 1.8, 1, 13, 15, 16, ends).box(1.4, 3.4, 1.2, 14.6, 13.4, 15.8, ends)
    for z in (2.6, 12.8):
        d.box(1.1, 3.1, z, 14.9, 13.7, z + 1.4, IRON).box(2.7, 1.5, z, 13.3, 15.3, z + 1.4, IRON)
    d.box(7.2, 4, -1.6, 8.8, 5.4, 1, "gold_block").box(7.5, 2.8, -1.6, 8.5, 4, -0.6, "gold_block").box(6.6, 5.4, -0.8, 9.4, 6.4, 0, BEAM)
    return d.hold((1.2, 0, 1, 14.8, 15.2, 16))


def keg_label(drink):
    return Design().box(5.6, 8, 0.6, 10.4, 12, 1, "~paper").box(6.6, 8.8, 0.3, 9.4, 11.2, 0.6, "~tea" if drink == "hot_tea" else f"~{drink}")


def bottles():
    d = Design()
    for x, z, high, tint in ((4.6, 5, 6, "green"), (10.6, 4.6, 7.4, "brown"), (7.6, 10.4, 6.6, "cyan")):
        glass = tint + "_stained_glass"
        d.mid(x, 0, z, 3.6, high, 3.6, glass).mid(x, high, z, 1.6, 3, 1.6, glass).mid(x, high + 3, z, 1.2, 1, 1.2, BEAM).mid(x, 1.6, z, 3.8, 2.4, 3.8, "~paper")
    d.render = CLEAR
    return d.hold((2, 0, 2, 13, 10, 13))


def wine_rack():
    d = Design().box(0, 0, 4, 1, 16, 16, DARK).box(15, 0, 4, 16, 16, 16, DARK).box(1, 0, 15, 15, 16, 16, WOOD)
    for y in (0, 5, 10, 15):
        d.box(1, y, 4, 15, y + 1, 15, DARK)
    for row in range(3):
        for i, x in enumerate((3.4, 8, 12.6)):
            tint = ("green", "red", "brown", "purple")[(row * 2 + i) % 4]
            d.mid(x, row * 5 + 1.2, 10, 3, 3, 9, tint + "_terracotta").mid(x, row * 5 + 2.2, 4, 1.2, 1.2, 3.4, tint + "_terracotta").mid(x, row * 5 + 2, 2.4, 1.5, 1.5, 0.8, "~paper")
    return d.hold((0, 0, 4, 16, 16, 16))


# Comida e mesa

def plate():
    d = Design().mid(8, 0, 8, 8, 0.6, 8, "quartz_block_bottom").mid(8, 0.4, 8, 10, 0.6, 6, "quartz_block_bottom").mid(8, 0.4, 8, 6, 0.6, 10, "quartz_block_bottom").mid(8, 0.6, 8, 5, 0.5, 5, "light_blue_terracotta")
    d.box(13.6, 0, 4, 14.4, 0.4, 12, IRON).box(1.6, 0, 4, 2.4, 0.4, 12, IRON).box(1.2, 0, 3, 2.8, 0.4, 5, IRON)
    return d.hold((2, 0, 2, 14, 1, 14))


def cheese_board():
    d = Design().box(1, 0, 3, 15, 1, 13, WOOD).box(3, 1, 4, 9, 5, 10, "~cheese").box(9.6, 1, 5, 11.4, 4, 9, "~cheese", ("y", 22.5)).mid(12.6, 1, 10.6, 2, 2, 2, "~cheese")
    d.box(4, 1, 10.8, 10, 1.5, 11.6, IRON).box(10, 1, 10.7, 12.4, 1.9, 11.8, DARK)
    for x, z in ((12, 4.4), (13.2, 5), (12.6, 5.8)):
        d.mid(x, 1, z, 1.3, 1.3, 1.3, "purple_concrete")
    return d.hold((1, 0, 3, 15, 5, 13))


def rim(d, x0, z0, x1, z1, y0, y1, texture, thick=1):
    d.box(x0, y0, z0, x1, y1, z0 + thick, texture).box(x0, y0, z1 - thick, x1, y1, z1, texture)
    d.box(x0, y0, z0 + thick, x0 + thick, y1, z1 - thick, texture).box(x1 - thick, y0, z0 + thick, x1, y1, z1 - thick, texture)


def loaf(d, x, y, z, long=6, turn=None):
    d.mid(x, y, z, long, 2.4, 3, "orange_terracotta", turn).mid(x, y + 2, z, long - 1, 0.7, 2, "yellow_terracotta", turn)


def bread_basket():
    d = Design().box(2.4, 0, 3.4, 13.6, 1, 12.6, "~wicker")
    rim(d, 2, 3, 14, 13, 0, 4.4, "~wicker")
    d.box(3, 1, 4, 13, 3, 12, "white_wool")
    loaf(d, 6.4, 3, 6, 6, ("y", 22.5))
    loaf(d, 9.6, 3, 9.4, 6, ("y", -22.5))
    loaf(d, 8, 4.6, 7.8, 5, ("y", 45))
    return d.hold((2, 0, 3, 14, 6, 13))


FRUITS = ("red_concrete", "lime_concrete", "orange_concrete", "yellow_concrete", "purple_concrete")


def fruit(d, x, y, z, color, size=2.8, turn=None, origin=None):
    d.mid(x, y, z, size, size, size, color, turn, origin).mid(x, y + size, z, 0.5, 0.8, 0.5, BEAM, turn, origin)


def fruit_bowl():
    d = Design().mid(8, 0, 8, 6, 1, 6, "brown_terracotta").box(3, 1, 3, 13, 2, 13, "brown_terracotta")
    rim(d, 2.4, 2.4, 13.6, 13.6, 2, 4, "brown_terracotta")
    for i, (x, y, z) in enumerate(((5, 2, 5.4), (8.6, 2, 5), (11, 2, 8), (5.2, 2, 9.4), (8.4, 2, 10.8), (7.4, 4.4, 7.4), (9.8, 4, 8.8))):
        fruit(d, x, y, z, FRUITS[i % 5], 2.9)
    return d.hold((2.4, 0, 2.4, 13.6, 6, 13.6))


# Leitura

def book_pile():
    d = Design()
    for i, (color, turn) in enumerate((("red", 0), ("blue", 22.5), ("green", -22.5), ("brown", 0))):
        y, w = i * 2.4, 10 - i * 0.6
        turned = ("y", turn) if turn else None
        d.mid(8, y, 8, w, 2.4, 7.4, color + "_terracotta", turned).mid(8.4, y + 0.4, 8, w, 1.6, 6.8, "~paper", turned)
    return d.hold((3, 0, 4, 13, 9.6, 12))


def scrolls():
    d = Design()
    for x, y, z, turn in ((5, 0, 8, None), (8, 0, 8, None), (11, 0, 8, None), (6.5, 2.6, 8, None), (9.5, 2.6, 8, None)):
        d.mid(x, y, z, 2.6, 2.6, 11, "~paper", turn).mid(x, y + 0.8, z, 1, 1, 12, BEAM).mid(x, y - 0.1 if y else 0, z, 2.9, 2.9, 1.2, "red_wool")
    return d.hold((3.6, 0, 2, 12.4, 5.4, 14))


def open_map():
    d = Design().box(1, 0, 3, 15, 0.3, 13, "~chart", fit=True).mid(1.2, 0, 8, 1.4, 1.2, 11, "~paper").mid(14.8, 0, 8, 1.4, 1.2, 11, "~paper")
    d.mid(3.6, 0.3, 4.6, 1.6, 2.6, 1.6, "candle").flame(3.6, 4, 4.6).mid(11, 0.3, 11, 2, 0.8, 2, "gold_block")
    return d.hold((0.5, 0, 2.5, 15.5, 1, 13.5))


def quill():
    d = Design().box(3, 0, 3, 11, 0.3, 13, "~letter", ("y", 22.5), fit=True).mid(12, 0, 5, 3, 2.4, 3, "black_concrete").mid(12, 2.4, 5, 2, 0.6, 2, "gold_block")
    d.box(12, 2.4, 4, 13, 10.4, 6, "white_wool", ("z", -22.5), (12, 2.4, 5)).box(12.3, 2, 4.8, 12.7, 6, 5.2, BEAM, ("z", -22.5), (12, 2.4, 5))
    return d.hold((2, 0, 2, 14, 3, 14))


# Feira

def stall_post():
    d = Design().mid(8, 0, 8, 2.6, 16, 2.6, BEAM)
    return d.hold((6.7, 0, 6.7, 9.3, 16, 9.3))


def awning(color):
    d = Design().box(0, 14, 0, 16, 15, 16, f"~awning_{color}").box(0, 13, 7.2, 16, 14, 8.8, BEAM)
    return d.hold((0, 13, 0, 16, 15, 16))


def valance(d, color, corner=False):
    d.box(0, 2, 0, 16, 8, 0, f"~valance_{color}", fit=False, only=("north", "south"))
    if corner:
        d.box(0, 2, 0, 0, 8, 16, f"~valance_{color}", only=("west", "east"))
    for part in d.parts[-(2 if corner else 1):]:
        # A barra usa só o alto da textura, onde está o recorte.
        part.start[1], part.end[1] = 2, 8
    d.render = CUTOUT


def awning_edge(color):
    d = Design()
    for i in range(4):
        d.box(0, 7 + i * 2, i * 4, 16, 9 + i * 2, i * 4 + 4, f"~awning_{color}")
    valance(d, color)
    d.box(0, 13, 14.6, 16, 14, 16, BEAM)
    return d.hold((0, 7, 0, 16, 9, 4), (0, 9, 4, 16, 11, 8), (0, 11, 8, 16, 13, 12), (0, 13, 12, 16, 15, 16))


def awning_corner(color):
    d = Design()
    for i in range(4):
        d.box(i * 4, 7 + i * 2, i * 4, 16, 9 + i * 2, 16, f"~awning_{color}")
    valance(d, color, True)
    return d.hold((0, 7, 0, 16, 9, 16), (4, 9, 4, 16, 11, 16), (8, 11, 8, 16, 13, 16), (12, 13, 12, 16, 15, 16))


def stall_counter():
    d = Design().box(0, 13, 1, 16, 15, 15, WOOD).box(0, 3, 2, 16, 12, 3, WOOD).box(0, 1, 1.6, 16, 3, 3.4, BEAM).box(0, 11, 1.6, 16, 13, 3.4, BEAM)
    d.legs(0, 1.4, 16, 14.6, 13, 2, BEAM).box(0, 5, 3, 16, 6, 14, WOOD)
    return d.hold((0, 0, 1, 16, 15, 15))


TILT, PIVOT = ("x", -22.5), (8, 6, 8)


def crate_stand():
    d = Design().pair(1, 0, 11.6, 2.6, 8, 13.2, BEAM).pair(1, 0, 2.4, 2.6, 3.4, 4, BEAM)
    d.box(1, 4, 1, 15, 5, 15, WOOD, TILT, PIVOT)
    for box in ((0.6, 4, 0.6, 15.4, 8, 1.6), (0.6, 4, 14.4, 15.4, 8, 15.4), (0.6, 4, 1.6, 1.6, 8, 14.4), (14.4, 4, 1.6, 15.4, 8, 14.4)):
        d.box(*box, BEAM, TILT, PIVOT)
    return d.hold((0.6, 0, 1, 15.4, 9, 15))


def crate_of_fruit():
    d = crate_stand()
    for i in range(16):
        x, z = 3.4 + i % 4 * 3.1, 3.4 + i // 4 * 3.1
        d.mid(x, 5, z, 2.8, 2.8, 2.8, FRUITS[(i // 4) % 4], TILT, PIVOT)
    return d


def crate_of_vegetables():
    d = crate_stand()
    for i in range(5):
        x = 2.8 + i * 1.25
        d.box(x, 5, 3, x + 1.1, 6.4, 9, "orange_concrete", TILT, PIVOT).box(x, 5.2, 1.9, x + 1.1, 6.2, 3, "green_concrete", TILT, PIVOT)
    for i in range(9):
        d.mid(10.4 + i % 3 * 1.7, 5, 3.4 + i // 3 * 2.4, 1.6, 1.5, 2, "brown_terracotta", TILT, PIVOT)
    for i in range(4):
        d.mid(3.6 + i * 3, 5, 12.2, 2.6, 2.6, 2.8, "green_wool" if i % 2 else "purple_wool", TILT, PIVOT)
    return d


def crate_of_fish():
    d = crate_stand().box(1.6, 5, 1.6, 14.4, 6, 14.4, "snow", TILT, PIVOT)
    for i, (x, z, sprite) in enumerate(((1.8, 1.8, "cod"), (8, 1.8, "salmon"), (1.8, 7.8, "salmon"), (8, 7.8, "cod"))):
        d.box(x, 6.1 + i * 0.06, z, x + 6.4, 6.1 + i * 0.06, z + 6.4, f"item/{sprite}", TILT, PIVOT, fit=True, only=("up",))
    d.render = CUTOUT
    return d


def crate_of_bread():
    d = crate_stand()
    for i in range(6):
        d.mid(4.6 + i % 2 * 6.6, 5, 3.6 + i // 2 * 4.2, 5.6, 2.6, 3.2, "orange_terracotta", TILT, PIVOT).mid(4.6 + i % 2 * 6.6, 7.6, 3.6 + i // 2 * 4.2, 4.4, 0.5, 2, "yellow_terracotta", TILT, PIVOT)
    return d


def crate_of_flowers():
    d = crate_stand().box(1.6, 5, 1.6, 14.4, 6.4, 14.4, "moss_block", TILT, PIVOT)
    for i, flower in enumerate(("poppy", "dandelion", "cornflower", "pink_tulip", "allium", "oxeye_daisy")):
        x, z = 4 + i % 3 * 4, 4.6 + i // 3 * 6
        y = 6 + (z - 8) * 0.4
        for turn in (45, -45):
            d.box(x - 3.4, y, z, x + 3.4, y + 7, z, flower, ("y", turn), (x, y, z), fit=True, only=("north", "south"))
    d.render = CUTOUT
    return d


def crate():
    d = Design().box(1.6, 0.6, 1.6, 14.4, 13.4, 14.4, WOOD)
    for x in (1, 13):
        for z in (1, 13):
            d.box(x, 0, z, x + 2, 14, z + 2, BEAM)
    for y in (0, 12):
        d.box(3, y, 1, 13, y + 2, 3, BEAM).box(3, y, 13, 13, y + 2, 15, BEAM).box(1, y, 3, 3, y + 2, 13, BEAM).box(13, y, 3, 15, y + 2, 13, BEAM)
    return d.hold((1, 0, 1, 15, 14, 15))


def sacks():
    d = Design()
    for x, z, high, top in ((5, 10, 9, "~straw"), (11, 9.4, 7, "brown_terracotta"), (6.4, 4, 5.4, "white_concrete_powder")):
        d.mid(x, 0, z, 6.4, high, 6.4, "~burlap").mid(x, high, z, 5.4, 0.8, 5.4, top)
        rim(d, x - 3.4, z - 3.4, x + 3.4, z + 3.4, high - 0.8, high + 1.2, "~burlap", 1.2)
    return d.hold((1.6, 0, 0.8, 14.4, 9, 13.4))


def price_sign():
    d = Design().mid(8, 0, 9, 6, 1, 4, DARK).mid(8, 1, 9, 1.2, 5, 1.2, BEAM).box(3, 5, 8, 13, 12, 9, DARK).box(3.6, 5.6, 7.7, 12.4, 11.4, 8, "black_concrete")
    for x, y, w in ((4.6, 9.6, 4), (4.6, 8, 5.6), (4.6, 6.4, 3)):
        d.box(x, y, 7.5, x + w, y + 0.7, 7.7, "white_concrete")
    d.box(10, 9, 7.4, 11.8, 10.8, 7.7, "gold_block")
    return d.hold((3, 0, 7, 13, 12, 11))


def line(d):
    return d.box(0, 14, 7.6, 16, 14.8, 8.4, BEAM)


def hanging_food():
    d = line(Design())
    for i, (x, sprite) in enumerate(((0.4, "cooked_salmon"), (5.4, "cooked_porkchop"), (10, "cooked_cod"))):
        d.sprite(x, 7 - i % 2, x + 6, 13 - i % 2, 7.9 + i * 0.05, f"item/{sprite}").mid(x + 3, 12.4, 8, 0.4, 2, 0.4, "brown_wool")
    for x in (4.8, 9.8, 15):
        d.mid(x, 8, 8, 1.2, 6, 1.2, "red_terracotta")
    return d.hold((0, 6, 7, 16, 15, 9))


def hanging_herbs():
    d = line(Design())
    for i, (x, plant) in enumerate(((2.6, "fern"), (8, "allium"), (13.4, "dead_bush"))):
        d.box(x - 3, 6, 8, x + 3, 13, 8, {"all": plant}, fit=True, only=("north", "south"), turns=180).box(x, 6, 5, x, 13, 11, {"all": plant}, fit=True, only=("west", "east"), turns=180)
        d.mid(x, 12, 8, 1.2, 2, 1.2, "red_wool")
    d.render = CUTOUT
    return d.hold((0, 6, 7, 16, 15, 9))


def bunting():
    d = Design()
    d.box(0, 0, 8, 16, 16, 8, "~bunting", fit=True, only=("north", "south"))
    d.render = CUTOUT
    return d.hold((0, 10, 7.4, 16, 16, 8.6))


# Cidade

def basin():
    """O tanque da fonte: fundo com água, beirada norte e canto nordeste."""
    core = Design().box(0, 0, 0, 16, 2, 16, "stone_bricks").box(0, 2, 0, 16, 9, 16, "~water", only=("up",))
    core.render = CLEAR
    edge = Design().box(0, 0, 0, 16, 11, 3, "stone_bricks").box(0, 11, -0.6, 16, 13, 3.6, "polished_andesite")
    corner = Design().box(12, 0, -0.6, 16.6, 14, 4, "polished_andesite")
    core.hold((0, 0, 0, 16, 2, 16))
    edge.hold((0, 0, 0, 16, 13, 3))
    corner.hold((12, 0, 0, 16, 14, 4))
    return core, edge, corner


def spout():
    d = Design((1, 2, 1)).box(0, 0, 0, 16, 2, 16, "stone_bricks").mid(8, 2, 8, 8, 4, 8, "polished_andesite").mid(8, 6, 8, 4, 10, 4, "stone_bricks").mid(8, 16, 8, 6, 1.4, 6, "polished_andesite")
    d.mid(8, 17.4, 8, 14, 2, 14, "polished_andesite").mid(8, 19, 8, 12, 0.6, 12, "~water").mid(8, 19.4, 8, 3, 6, 3, "stone_bricks").mid(8, 25.4, 8, 5, 1.4, 5, "polished_andesite")
    d.box(0, 2, 0, 16, 9, 16, "~water", only=("up",))
    for x0, z0, x1, z1 in ((7, 0.6, 9, 1), (7, 15, 9, 15.4), (0.6, 7, 1, 9), (15, 7, 15.4, 9)):
        d.box(x0, 9, z0, x1, 19, z1, "~water")
    d.render = CLEAR
    return d.hold((0, 0, 0, 16, 2, 16), (4, 2, 4, 12, 17, 12), (1, 17, 1, 15, 19.4, 15), (6, 19.4, 6, 10, 27, 10))


def well():
    d = Design((1, 2, 1)).box(2, 5, 2, 14, 8, 14, "~water", only=("up",)).box(2, 0, 2, 14, 1, 14, "cobblestone")
    rim(d, 0, 0, 16, 16, 0, 10, "cobblestone", 2.6)
    rim(d, -0.4, -0.4, 16.4, 16.4, 10, 11.6, "stone_bricks", 3)
    d.pair(1, 11.6, 7, 2.8, 26, 9, BEAM).box(2.8, 21, 7.2, 13.2, 22.6, 8.8, DARK).mid(8, 14, 8, 0.6, 7, 0.6, "brown_wool").mid(8, 11, 8, 4, 3.6, 4, WOOD).mid(8, 12, 8, 4.3, 0.8, 4.3, IRON)
    d.box(14.6, 21.2, 7.4, 17, 22.2, 8.4, IRON)
    for i in range(4):
        d.box(-1, 24.6 + i * 1.7, -1 + i * 2.25, 17, 26.3 + i * 1.7, 17 - i * 2.25, DARK if i % 2 else WOOD)
    d.render = CLEAR
    return d.hold((0, 0, 0, 16, 11.6, 16), (0, 24.6, 0, 16, 31, 16))


def cart():
    """Carroça de carga, com a lança para o oeste."""
    d = Design((3, 1, 2)).box(12, 8, 4, 47, 10, 28, WOOD)
    for z in (4, 26.6):
        d.box(12, 10, z, 47, 16, z + 1.4, BEAM)
    d.box(45.6, 10, 5.4, 47, 16, 26.6, BEAM).box(12, 10, 5.4, 13.4, 14, 26.6, BEAM)
    for z in (9, 21):
        d.box(0, 8.4, z, 12, 10, z + 2, DARK)
    d.box(0, 8.2, 7, 1.6, 10.2, 25, DARK).box(1, 0, 15, 2.4, 8.4, 17, DARK).box(29, 6, 1, 31, 8, 31, DARK)
    for z in (0.6, 29.4):
        for turn in (None, ("z", 45)):
            d.mid(30, 0.4, z + 0.9, 5.6, 13.6, 1.8, DARK, turn, (30, 7.2, z + 0.9)).mid(30, 4.4, z + 0.9, 13.6, 5.6, 1.7, DARK, turn, (30, 7.2, z + 0.9))
        d.mid(30, 5.6, z + 0.9, 3.2, 3.2, 2.6, IRON)
    d.box(15, 10, 7, 26, 19, 17, "hay_block_side").box(17, 10, 18, 25, 16, 26, "~burlap").box(18, 16, 19, 24, 17, 25, "~straw")
    d.box(29, 10, 8, 41, 20, 20, "barrel_side").box(28.8, 12, 7.8, 41.2, 13.4, 20.2, IRON).box(28.8, 17, 7.8, 41.2, 18.4, 20.2, IRON).box(30, 10, 21, 40, 15, 26, "stripped_oak_log")
    return d.hold((12, 0, 1, 47, 16, 31), (0, 7, 7, 12, 11, 25))


def icon_sign(sprite):
    """Placa pendurada em um braço, vista de quem anda pela rua."""
    d = Design().box(6.6, 9, 15, 9.4, 16, 16, IRON).box(7.4, 14, 0, 8.6, 15, 15, IRON).box(7.6, 11, 10.8, 8.4, 11.8, 16.4, IRON, ("x", 45))
    for z in (3, 11):
        d.box(7.7, 12, z, 8.3, 14, z + 0.6, IRON)
    d.box(7.2, 0, 1, 8.8, 12, 13.6, WOOD).box(7, 0, 0.6, 9, 1.2, 14, DARK).box(7, 10.8, 0.6, 9, 12, 14, DARK).box(7, 1.2, 0.6, 9, 10.8, 1.8, DARK).box(7, 1.2, 12.8, 9, 10.8, 14, DARK)
    d.box(7.1, 1.5, 2.8, 8.9, 10.5, 11.8, sprite, fit=True, only=("west", "east"))
    d.render = CUTOUT
    return d.hold((6.6, 0, 0.6, 9.4, 16, 16))


SIGNS = {"weapons": "item/iron_sword", "armor": "item/iron_chestplate", "tools": "item/iron_pickaxe", "food": "item/cooked_beef", "bakery": "item/bread",
         "potions": "item/experience_bottle", "magic": "item/enchanted_book", "building": "item/brick", "farm": "item/wheat", "hunter": "item/bow", "jewels": "item/diamond",
         "travel": "item/compass_16", "guild": "~sign_guild", "tavern": "~sign_tavern"}


# Riquezas, parede e chão

def coin_pile(big):
    d = Design()
    if big:
        for i, (w, y) in enumerate(((14, 0), (11, 2), (7.6, 4), (4, 6))):
            d.mid(8, y, 8, w, 2, w, "gold_block").mid(8, y, 8, w * 0.8, 1.9, w * 0.8, "gold_block", ("y", 45))
        d.mid(5, 6, 5.6, 1.8, 1.8, 1.8, "emerald_block", ("y", 22.5)).mid(11, 4, 11, 1.8, 1.8, 1.8, "redstone_block", ("y", -22.5)).mid(10.6, 6, 5, 3, 1, 3, "raw_gold_block")
    else:
        for x, z, high in ((5, 5, 3), (9, 6, 5), (6.4, 10, 2), (11, 11, 1), (11.6, 4, 1)):
            for i in range(high):
                d.mid(x + (i % 2) * 0.3, i * 0.9, z, 3, 0.8, 3, "gold_block")
    return d.hold((1, 0, 1, 15, 8, 15) if big else (3, 0, 3, 13, 4, 13))


def open_treasure():
    d = Design().box(1, 0, 2, 15, 1, 14, DARK)
    rim(d, 1, 2, 15, 14, 1, 9, WOOD, 1.4)
    for x in (0.7, 13.3):
        d.box(x, 0, 1.7, x + 2, 9.2, 14.3, "gold_block")
    d.box(1, 9, 12.4, 15, 17, 16, WOOD, ("x", 22.5), (8, 9, 14)).box(0.7, 9, 12, 2.7, 17.2, 16.2, "gold_block", ("x", 22.5), (8, 9, 14)).box(13.3, 9, 12, 15.3, 17.2, 16.2, "gold_block", ("x", 22.5), (8, 9, 14))
    d.box(7, 5, 1.2, 9, 8.4, 2, "gold_block").box(2.4, 1, 3.4, 13.6, 8.6, 12.6, "gold_block").mid(6, 8.6, 6, 6, 1.2, 4, "raw_gold_block").mid(10, 8.6, 9.4, 5, 1.8, 4, "gold_block")
    d.mid(5, 9.6, 9, 1.8, 1.8, 1.8, "emerald_block", ("y", 45)).mid(11.4, 9, 5, 1.8, 1.8, 1.8, "redstone_block", ("y", 22.5)).mid(8, 9.6, 7, 1.6, 1.6, 1.6, "diamond_block", ("y", -22.5))
    return d.hold((1, 0, 2, 15, 10, 14))


def mirror():
    d = Design((1, 2, 1)).box(2, 2, 14.6, 14, 30, 16, DARK).box(3.4, 3.4, 14.4, 12.6, 28.6, 14.6, "~mirror")
    d.box(1.6, 1, 14, 14.4, 3.4, 16, "gold_block").box(1.6, 28.6, 14, 14.4, 31, 16, "gold_block").box(1.6, 3.4, 14, 3.4, 28.6, 16, "gold_block").box(12.6, 3.4, 14, 14.4, 28.6, 16, "gold_block")
    d.mid(8, 30, 14.4, 4, 4, 1.4, "gold_block", ("z", 45)).mid(8, 30.8, 13.8, 2, 2, 1, "diamond_block", ("z", 45))
    return d.hold((1.6, 1, 14, 14.4, 32, 16))


def wall_clock():
    d = Design().box(3, 4, 13, 13, 14, 16, DARK).box(3.6, 4.6, 12.8, 12.4, 13.4, 13, "~clock", fit=True).box(4.4, -5, 13.6, 11.6, 4, 16, WOOD).box(5.4, -4, 13.2, 10.6, 3, 13.6, "black_concrete")
    d.box(7.6, -2, 12.8, 8.4, 4, 13.2, "gold_block").mid(8, -3.4, 13, 2.6, 2.6, 0.6, "gold_block").box(2.4, 14, 12.4, 13.6, 15.2, 16, BEAM).mid(8, 15.2, 14.4, 5, 1.6, 2, BEAM)
    d.render = CUTOUT
    return d.hold((3, 0, 13, 13, 16, 16))


def fur_rug():
    d = Design((2, 1, 1)).box(7, 0, 2.4, 27, 0.9, 13.6, "~fur_brown").box(4, 0, 0.6, 9, 0.8, 4, "~fur_brown").box(4, 0, 12, 9, 0.8, 15.4, "~fur_brown")
    d.box(24, 0, 0.6, 29, 0.8, 4, "~fur_brown").box(24, 0, 12, 29, 0.8, 15.4, "~fur_brown").box(2.6, 0, 5, 8, 3.6, 11, "~fur_brown").box(0.6, 0, 6.4, 3, 2.2, 9.6, "brown_terracotta").box(0.3, 1.4, 7.4, 1, 2.3, 8.6, "black_concrete")
    for z in (5, 10):
        d.box(5.6, 3.2, z, 7, 4.8, z + 1, "~fur_brown").box(2.4, 2.2, z + (0.4 if z == 5 else 0), 3, 3, z + (1 if z == 5 else 0.6), "black_concrete")
    d.box(27, 0, 7, 30, 0.8, 9, "~fur_brown")
    return d.hold((1, 0, 1, 30, 1, 15))


def weapon_rack():
    d = Design().box(0.6, 3, 14.6, 15.4, 13, 16, DARK).box(0, 2, 14.2, 16, 3.6, 16, BEAM).box(0, 12.4, 14.2, 16, 14, 16, BEAM)
    for x in (3.6, 11):
        d.box(x, 6.4, 12.4, x + 1.4, 7.6, 14.6, IRON).box(x, 7.6, 12.4, x + 1.4, 8.8, 13.2, IRON)
    return d.hold((0, 2, 12.4, 16, 14, 16))


def quest_board():
    d = Design((2, 2, 1)).pair(0, 0, 11, 2.4, 30, 13.4, "stripped_dark_oak_log").box(2.4, 8, 11.6, 29.6, 27, 12.8, WOOD).box(1, 26.6, 11, 31, 28.6, 13.4, "stripped_dark_oak_log").box(1, 6.6, 11, 31, 8.4, 13.4, "stripped_dark_oak_log")
    d.box(3, 8.8, 11.5, 29, 26.4, 11.5, "~notices", fit=True, only=("north",))
    for i in range(3):
        d.box(-1, 28.6 + i * 1.1, 7 + i * 1.4, 33, 29.7 + i * 1.1, 17 - i * 1.4, "red_wool" if i % 2 == 0 else DARK)
    d.mid(16, 29.4, 6.8, 5, 5, 0.8, "gold_block", ("z", 45)).mid(16, 30.3, 6.4, 3.2, 3.2, 0.8, "red_wool", ("z", 45))
    d.render = CUTOUT
    return d.hold((0, 0, 11, 32, 32, 13.4))


def target_stand():
    d = Design((1, 2, 1)).pair(1.6, 0, 6, 3.2, 26, 7.6, BEAM).box(7.2, 0, 10, 8.8, 26, 11.6, BEAM, ("x", -22.5), (8, 0, 14)).box(1.6, 5, 5.8, 14.4, 6.6, 7.4, BEAM)
    d.box(1, 8, 4, 15, 22, 6, "hay_block_side").box(1, 8, 3.8, 15, 22, 4, "~target", fit=True, only=("north",))
    d.render = CUTOUT
    return d.hold((1, 0, 3.8, 15, 26, 10))


def dummy():
    """O boneco de treino, que no jogo é uma criatura parada. Só o desenho sai daqui."""
    d = Design((1, 2, 1)).box(3, 0, 3, 13, 1.4, 13, DARK).box(1, 0, 7, 15, 1, 9, BEAM).box(7, 0, 1, 9, 1, 15, BEAM).mid(8, 1.4, 8, 2.4, 22, 2.4, BEAM)
    d.box(4, 10, 5, 12, 22, 11, "~burlap").box(3.8, 14, 4.8, 12.2, 15.4, 11.2, "brown_wool").box(-4, 17.4, 7, 20, 19.4, 9, BEAM).pair(-5, 16.4, 6, -1, 20.4, 10, "~straw")
    d.box(4.4, 23, 4.4, 11.6, 30.2, 11.6, "~burlap").box(3.6, 22, 5, 12.4, 23, 11, "~straw").box(4, 9, 5.4, 12, 10, 10.6, "~straw")
    for x in (5.6, 9):
        d.box(x, 26.4, 4.2, x + 1.4, 27.8, 4.4, "black_concrete")
    d.box(6, 24.6, 4.2, 10, 25.2, 4.4, "black_concrete").box(5, 15.8, 4.7, 11, 21.4, 5, "~target", fit=True, only=("north",)).box(3.4, 29.6, 3.4, 12.6, 31, 12.6, IRON).box(5, 31, 5, 11, 32, 11, IRON)
    d.render = CUTOUT
    return d.hold((2, 0, 2, 14, 32, 14))


BOSSES = {**{name: getattr(gerar_chefes, name) for name in ("tomb_king", "corrupted_archmage", "magma_colossus", "ash_priestess", "void_guardian", "astral_serpent")},
          **chefes_missao.BOSSES}


def trophy(boss):
    """A cabeça de verdade do boss, reduzida, em uma placa. Devolve o modelo e a textura dela."""
    rig = BOSSES[boss]()
    rig = rig[0] if isinstance(rig, tuple) else rig
    rig.boxes = [box for box in rig.boxes if box.bone in ("head", "jaw")]
    image, places = rig.atlas()
    low, high = rig.bounds()
    scale = 13.5 / max(high[0] - low[0], high[1] - low[1], (high[2] - low[2]) * 0.8)
    # Encosta a nuca na placa.
    shift = (8 - (low[0] + high[0]) / 2 * scale, 8.6 - (low[1] + high[1]) / 2 * scale, 14.6 - high[2] * scale)
    d = Design().box(1, 1, 14.6, 15, 15, 16, DARK).box(2.4, 0, 14.4, 13.6, 1.4, 16, "gold_block").box(3, 15, 14.8, 13, 16, 16, DARK).box(5.4, 0.2, 14, 10.6, 1.8, 14.4, "gold_block")
    elements, textures = d.elements((0, 0, 0))
    unit = 16 / image.width
    for box in rig.boxes:
        faces = {}
        for side in ("north", "south", "east", "west", "up", "down"):
            u, v = rig.place(places, box, side)
            w, h = box.face_size(side)
            faces[side] = {"uv": [round(n * unit, 4) for n in (u, v, u + w, v + h)], "texture": "#head"}
        move = lambda p: [round(max(-16, min(32, p[i] * scale + shift[i])), 3) for i in range(3)]
        element = {"from": move(box.start), "to": move(box.end), "faces": faces}
        if box.rotation:
            element["rotation"] = {"axis": box.rotation[0], "angle": box.rotation[1], "origin": move(box.origin)}
        if box.material.glow:
            element["shade"] = False
            element["neoforge_data"] = {"block_light": 15, "sky_light": 15, "ambient_occlusion": False}
        elements.append(element)
    textures["head"] = f"minesla:block/decor/trophy_{boss}"
    return {"parent": "minecraft:block/block", "textures": {**textures, "particle": textures["t0"]}, "elements": elements}, image
