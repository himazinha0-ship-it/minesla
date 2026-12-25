#!/usr/bin/env python3
"""Gera as texturas em pixel art do mod. Uso: python3 tools/gerar_texturas.py (requer Pillow)."""
import math
from pathlib import Path

from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/minesla/textures"

COLORS = {
    ".": (0, 0, 0, 0), "k": (24, 18, 32, 255), "w": (246, 244, 250, 255), "s": (184, 192, 212, 255),
    "d": (112, 120, 146, 255), "g": (238, 196, 92, 255), "o": (166, 112, 40, 255), "b": (110, 70, 40, 255),
    "r": (226, 62, 74, 255), "m": (146, 28, 52, 255), "p": (255, 156, 160, 255), "c": (108, 208, 255, 255),
    "n": (42, 104, 206, 255), "v": (176, 104, 246, 255), "u": (92, 44, 168, 255), "l": (232, 196, 255, 255),
    "e": (126, 232, 120, 255), "f": (44, 142, 78, 255), "y": (255, 240, 140, 255),
}

ICONS = {
    # espada
    "strength": """
.............kkk
............kwsk
...........kwsdk
..........kwsdk.
.........kwsdk..
........kwsdk...
.......kwsdk....
..kk..kwsdk.....
..kgkkwsdk......
...kgksdk.......
...kogkk........
..kbkogk........
.kbbkkogk.......
kgbk..kkk.......
kogk............
.kk.............""",
    # escudo
    "defense": """
................
.kkkkkkkkkkkkkk.
.kggggggggggggk.
.kgcccccnnnnngk.
.kgcccccnnnnngk.
.kgccccwwnnnngk.
.kgcccwwwwnnngk.
.kgcccwwwwnnngk.
.kgccccwwnnnngk.
.kogcccccnnngok.
..kogccccnngok..
...kogcccngok...
....kogccgok....
.....koggok.....
......kook......
.......kk.......""",
    # bota com asa
    "dexterity": """
................
.kk..kkkkkkk....
kwwkkgggggggk...
kswwkebeeeefk...
.kswwkeeeeefk...
..kswkeeeeefk...
.kwwwkeeeeefk...
..kswkeeeeefk...
...kkeeeeeefk...
...keeeeeeefkk..
...keeeeeeeefek.
...keeeeeeeeeefk
...kffffffffffffk
...kooooooooooook
...kkkkkkkkkkkkk
................""",
    # coracao
    "vitality": """
................
..kkkk....kkkk..
.krrrrk..krrrrk.
krpprrrkkrrrrrmk
krpwprrrrrrrrrmk
krpprrrrrrrrrrmk
krrrrrrrrrrrrrmk
krrrrrrrrrrrrmmk
.krrrrrrrrrrrmk.
..krrrrrrrrrmk..
...krrrrrrrmk...
....krrrrrmk....
.....krrrmk.....
......krmk......
.......kk.......
................""",
    # estrela arcana
    "magic": """
.......kk.......
......klvk......
......klvk..kkk.
.....klvvuk.kyk.
.....klvvuk.kkk.
..kkkkvvvukkkk..
kklllvvwwvvvuukk
kvvvvvwwwwvvvvuk
kuuvvvwwwwvvuuuk
kkkuuvvwwvvuukkk
..kkkkvvvukkkk..
.....kvvvuk.....
.kkk.kvvuuk.....
.kyk..kvuk......
.kkk..kuuk......
.......kk.......""",
    # raio
    "vigor": """
................
.......kkkkkkk..
......kyyyyggk..
......kyyyggk...
.....kyyyggk....
.....kyyggkk....
....kyyygggggk..
....kyyyyyggk...
....kkkkyygk....
......kyygk.....
.....kyygk......
.....kygk.......
....kygk........
....kgk.........
....kk..........
................""",
}


def icon(name, art):
    rows = art.strip("\n").split("\n")
    image = Image.new("RGBA", (16, 16))
    for y, row in enumerate(rows[:16]):
        for x, key in enumerate(row[:16]):
            image.putpixel((x, y), COLORS[key])
    save(image, f"gui/stat/{name}.png")


def oblivion_orb():
    """Metade esquerda: esfera roxa que clareia no centro. Metade direita: ouro escovado do aro."""
    image = Image.new("RGBA", (32, 32))
    shades = [(52, 22, 104), (78, 36, 148), (108, 54, 192), (146, 86, 232), (198, 150, 255), (240, 224, 255)]
    gold = [(150, 104, 36), (190, 138, 52), (226, 178, 78), (250, 214, 122)]
    for y in range(32):
        for x in range(16):
            dx, dy = x - 6.5, (y % 16) - 6.0
            glow = 5.2 - math.hypot(dx, dy) * 0.62 + 0.55 * math.sin(math.atan2(dy, dx) * 3 + math.hypot(dx, dy))
            image.putpixel((x, y), (*shades[max(0, min(5, int(glow)))], 255))
        for x in range(16, 32):
            image.putpixel((x, y), (*gold[max(0, 3 - y % 4)], 255))
    save(image, "item/oblivion_orb.png")


def save(image, path):
    target = OUT / path
    target.parent.mkdir(parents=True, exist_ok=True)
    image.save(target)


if __name__ == "__main__":
    for icon_name, icon_art in ICONS.items():
        icon(icon_name, icon_art)
    oblivion_orb()
