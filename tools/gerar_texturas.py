#!/usr/bin/env python3
"""Gera as texturas em pixel art do mod. Uso: python3 tools/gerar_texturas.py (requer Pillow)."""
import math
import random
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


SKILL_ICONS = {
    # laminas em espiral
    "whirlwind": """
................
.....kkkkkk.....
...kkwwwwsskk...
..kwwsskkkkssk..
.kwskk....kksk..
.kwk...kkk..ksk.
kwsk.kkwwskk.kk.
kwk.kwwskkwsk...
ksk.kwskgkkwsk..
kdk.kskggk.kwk..
.kdk.kkkk..kwk..
.kddk....kkwsk..
..kdddkkkwwsk...
...kkddssssk....
.....kkkkkk.....
................""",
    # machado rachando o chao
    "ground_slam": """
...kkkk.........
..kwsssk.kk.....
.kwsssddkbk.....
.kssddkbbk......
.ksddkbbk.......
.kddkbbkk.......
..kkbbkddk......
..kbbk.kkk......
.kbbk...........
.kkkkkk.kkkkkkk.
kffeeek.keeefffk
kbboookykooobbbk
kbbookyyykoobbbk
.kbbokygykobbbk.
..kkkkygykkkkk..
.....kkkk.......""",
    # tridente com raios
    "storm_dash": """
.........kk.kkk.
...kk...kck.kcck
..kywk..kcnkccnk
..kyk....kcccnk.
.kyyyk.kkkcnnk..
..kyk.kccccnkkk.
..kk...kkkncccck
........kcnkkkk.
.......kcnk.kk..
......kcnk.kywk.
.....kcnk..kyk..
....kcnk..kyyyk.
...kcnk....kyk..
..kcnk......k...
.kcnk...........
..kk............""",
}

STUNNED = """
..................
........kk........
.......kyyk.......
.......kyyk.......
...kkkkyyyykkkk...
...kyyyywwyyyyk...
....kyyywwyyyk....
.....kyyyyyyk.....
.....kyyggyyk.....
....kyyykkyyyk....
....kyyk..kyyk....
....kkk....kkk....
.kk............kk.
kyyk..kkkkkk..kyyk
kygk.kooooook.kygk
.kk..kkkkkkkk..kk.
..................
.................."""


# Na ordem de AtlasIcon: jogador, capital, cidade, bairro, dungeon, missão, alvo, aventureiro, caravana, posto, guerra, festival, guilda e castelo.
ATLAS_ICONS = [
    "....k....|...kwk...|...kwk...|..kwwwk..|..kwwwk..|.kwwwwwk.|.kwwswwk.|kwwkkkwwk|kkk...kkk",
    "k..kkk..k|kkkkwkkkk|kwkwwwkwk|kwwwwwwwk|kwwswswwk|kwwwwwwwk|ksswwwssk|kkkkkkkkk|.........",
    "....k....|...kwk...|..kwwwk..|.kwwwwwk.|kkkwwwkkk|..kwswk..|..kwswk..|..kkkkk..|.........",
    ".........|...kkk...|..kwwwk..|.kwwwwwk.|.kwwswwk.|.kwwwwwk.|..kwwwk..|...kkk...|.........",
    "..kkkkk..|.kwwwwwk.|kwwwwwwwk|kwkkwkkwk|kwkkwkkwk|kwwwkwwwk|.kwwwwwk.|.kwkwkwk.|..kkkkk..",
    "...kkk...|...kwk...|...kwk...|...kwk...|...kwk...|...kkk...|...kwk...|...kwk...|...kkk...",
    "...kkk...|.kkwwwkk.|.kwkkkwk.|kwkkwkkwk|kwkwwwkwk|kwkkwkkwk|.kwkkkwk.|.kkwwwkk.|...kkk...",
    "......kkk|.....kwwk|....kwwk.|.kkkwwk..|.kwwwk...|..kwwk...|.kwkwwk..|kwk.kkk..|kk.......",
    ".........|.kkkkk...|kwwwwwk..|kwswswkk.|kwswswkwk|kkkkkkkkk|kwkkkkwk.|.kwk.kwk.|..k...k..",
    "..kkkkk..|..kwwwwk.|..kwwwwwk|..kwwwwk.|..kkkkk..|..kwk....|..kwk....|.kkwkk...|.kkkkk...",
    "kk.....kk|kwk...kwk|.kwk.kwk.|..kwkwk..|...kwk...|..kwkwk..|kkwk.kwkk|.kwk.kwk.|kk.....kk",
    "....k....|...kwk...|..kwwwk..|.kwkwkwk.|kwwkwkwwk|kkkkkkkkk|.kwwkwwk.|.kwwkwwk.|.kkkkkkk.",
    "kkkkkkkkk|kwwwkwwwk|kwwwkwwwk|kwkkkkkwk|kwwwkwwwk|kwwwkwwwk|.kwwkwwk.|..kwkwk..|...kkk...",
    "k.k.k.k.k|kkkkkkkkk|kwwwwwwwk|.kwwwwwk.|.kwkwkwk.|.kwwwwwk.|.kwkkkwk.|kwwkkkwwk|kkkkkkkkk",
]


def atlas_icons():
    image = Image.new("RGBA", (9 * len(ATLAS_ICONS), 9))
    for index, art in enumerate(ATLAS_ICONS):
        for y, row in enumerate(art.split("|")):
            for x, key in enumerate(row):
                image.putpixel((index * 9 + x, y), COLORS[key])
    save(image, "gui/atlas_icons.png")


def pixels(art, size, path):
    image = Image.new("RGBA", (size, size))
    for y, row in enumerate(art.strip("\n").split("\n")[:size]):
        for x, key in enumerate(row[:size]):
            image.putpixel((x, y), COLORS[key])
    save(image, path)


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


# k contorno, h brilho, c cor, s sombra, e olhos do modo extremo
HEART = """
.........
..cc.cc..
.chccccc.
.cceceec.
.ccccccc.
..ccccc..
...ccs...
....s....
........."""

# As camadas de vida acima dos 10 primeiros corações, na ordem de HeartRow.
HEART_COLORS = {
    "orange": (255, 126, 24), "green": (62, 208, 74), "blue": (58, 116, 255), "purple": (164, 72, 246),
    "pink": (255, 104, 196), "teal": (28, 206, 196), "white": (232, 236, 246),
}


def hearts():
    rows = HEART.strip("\n").split("\n")
    for name, color in HEART_COLORS.items():
        for hardcore in (False, True):
            for half in (False, True):
                image = Image.new("RGBA", (9, 9))
                for y, row in enumerate(rows):
                    for x, key in enumerate(row):
                        if key == "." or half and x > 4:
                            continue
                        tone = {"h": 1.0, "s": 0.62, "e": 0.28 if hardcore else 1.0}.get(key, 1.0)
                        shade = tuple(round(part * tone) for part in color)
                        image.putpixel((x, y), (255, 255, 255, 255) if key == "h" else (*shade, 255))
                kind = ("_hardcore" if hardcore else "") + ("_half" if half else "_full")
                save(image, f"gui/sprites/hud/heart/{name}{kind}.png")


def save(image, path):
    target = OUT / path
    target.parent.mkdir(parents=True, exist_ok=True)
    image.save(target)


def save(image, name):
    (OUT / name).parent.mkdir(parents=True, exist_ok=True)
    image.save(OUT / name)


def boss_altar():
    """Tampa com um selo de seis pontas e laterais com runas; apagado, o selo fica cinza."""
    for lit in (True, False):
        glow, soft = ((150, 255, 214), (40, 150, 116)) if lit else ((96, 92, 108), (62, 58, 74))
        top, side = Image.new("RGBA", (16, 16)), Image.new("RGBA", (16, 16))
        for y in range(16):
            for x in range(16):
                edge = x in (0, 15) or y in (0, 15)
                shade = 26 + (x * 7 + y * 13) % 5 * 3 + (22 if edge else 0)
                stone = (shade, shade - 4, shade + 12, 255)
                dx, dy = x - 7.5, y - 7.5
                distance, angle = math.hypot(dx, dy), math.atan2(dy, dx)
                star = abs(distance - 3.6 - 1.6 * math.cos(angle * 6)) < 0.6
                top.putpixel((x, y), (*glow, 255) if star or distance < 1.2 else (*soft, 255) if abs(distance - 6.3) < 0.55 else stone)
                rune = 4 <= y <= 11 and (x in (4, 11) or (x + y) % 7 == 0 and 5 < x < 10)
                side.putpixel((x, y), (*(glow if y % 3 else soft), 255) if rune else stone)
        suffix = "" if lit else "_off"
        save(top, f"block/boss_altar_top{suffix}.png")
        save(side, f"block/boss_altar_side{suffix}.png")


def dungeon_seal():
    """Piso com um cadeado rúnico: aceso enquanto a sala não foi vencida, apagado depois."""
    for lit in (True, False):
        glow, soft = ((255, 196, 110), (170, 84, 40)) if lit else ((92, 90, 100), (60, 58, 68))
        image = Image.new("RGBA", (16, 16))
        for y in range(16):
            for x in range(16):
                edge = x in (0, 15) or y in (0, 15)
                shade = 34 + (x * 5 + y * 11) % 7 * 3 + (18 if edge else 0)
                distance = math.hypot(x - 7.5, y - 7.5)
                square = max(abs(x - 7.5), abs(y - 7.5))
                diamond = abs(x - 7.5) + abs(y - 7.5)
                bright = abs(diamond - 4) < 0.6 or distance < 1.2
                dim = abs(square - 5.5) < 0.6 or square > 5 and (x in (7, 8) or y in (7, 8)) and not edge
                image.putpixel((x, y), (*(glow if bright else soft), 255) if bright or dim else (shade, shade - 3, shade + 8, 255))
        save(image, f"block/dungeon_seal{'' if lit else '_off'}.png")


def dungeon_gate():
    """Grade de luz: barras verticais com um brilho entre elas."""
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            bar, rail = x % 8 in (3, 4), y % 8 == 0
            image.putpixel((x, y), (255, 200, 120, 190) if bar else (230, 130, 60, 150) if rail else (190, 80, 40, 52))
    save(image, "block/dungeon_gate.png")


def star_gate():
    """Céu estrelado que gira devagar: 24 quadros."""
    frames = 24
    image = Image.new("RGBA", (16, 16 * frames))
    rng = random.Random("star_gate")
    stars = [(rng.random() * 16, rng.random() * 16, rng.random(), rng.choice([(255, 255, 255), (255, 210, 250), (190, 220, 255)])) for _ in range(9)]
    for frame in range(frames):
        turn = frame / frames * math.tau
        for y in range(16):
            for x in range(16):
                wave = (math.sin(math.tau * (x + y) / 16 + turn) + math.sin(math.tau * (x - 2 * y) / 16 - turn)) / 2
                level = 0.5 + 0.5 * wave
                image.putpixel((x, y + 16 * frame), (int(60 + 100 * level), int(24 + 50 * level), int(120 + 100 * level), int(150 + 50 * level)))
        for x, y, phase, color in stars:
            glow = 0.5 + 0.5 * math.sin(turn + phase * math.tau)
            image.putpixel((int(x), int(y) + 16 * frame), (*color, int(130 + 125 * glow)))
    save(image, "block/star_gate.png")
    (OUT / "block/star_gate.png.mcmeta").write_text('{"animation":{"frametime":3,"interpolate":true}}\n', encoding="utf-8")


def arena_barrier():
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            weave = (x + y) % 8 == 0 or (x - y) % 8 == 0
            image.putpixel((x, y), (190, 150, 255, 150) if weave else (110, 60, 200, 46))
    save(image, "block/arena_barrier.png")


def blue_spruce_leaves():
    """Agulhas azuladas em tufos, com furos por onde se vê o céu."""
    random = __import__("random").Random(7)
    image = Image.new("RGBA", (16, 16))
    tones = [(30, 66, 88), (40, 86, 112), (54, 108, 136), (78, 138, 164), (120, 176, 196)]
    for _ in range(62):
        x, y, tone = random.randrange(16), random.randrange(16), random.randrange(5)
        for step in range(4):
            image.putpixel(((x + step) % 16, (y + step // 2) % 16), (*tones[max(0, min(4, tone - step // 2))], 255))
            image.putpixel(((x - step) % 16, (y + step // 2) % 16), (*tones[max(0, min(4, tone - 1))], 255))
    save(image, "block/blue_spruce_leaves.png")


def violet_lantern():
    """No desenho que o modelo de lanterna do jogo espera: corpo, tampa e corrente no mesmo quadro."""
    metal, dark, light = (58, 50, 74, 255), (38, 32, 52, 255), (86, 76, 108, 255)
    glow = [(120, 60, 190, 255), (160, 90, 232, 255), (204, 146, 255, 255), (238, 212, 255, 255)]
    image = Image.new("RGBA", (16, 16))
    for x in range(6):
        for y in range(2, 9):
            edge = x in (0, 5) or y in (2, 8)
            heart = 3 - max(abs(x - 2.5) - 0.5, abs(y - 5) * 0.8)
            image.putpixel((x, y), (light if y == 2 else dark if y == 8 else metal) if edge else glow[max(0, min(3, int(heart)))])
        for y in range(9, 15):
            image.putpixel((x, y), dark if x in (0, 5) or y in (9, 14) else metal)
    for x in range(1, 5):
        for y in range(2):
            image.putpixel((x, y), light if y == 0 else metal)
    for x in range(11, 14):
        for y in range(16):
            if (x + y) % 2 == 0 or y % 5 == 0:
                image.putpixel((x, y), light if x == 12 else metal)
    save(image, "block/violet_lantern.png")
    icon = Image.new("RGBA", (16, 16))
    for x in range(6):
        for y in range(2, 9):
            for dy in (0, 1):
                icon.putpixel((5 + x, min(14, 5 + (y - 2) + (dy if y == 8 else 0))), image.getpixel((x, y)))
    for x in range(6, 10):
        icon.putpixel((x, 4), light)
        icon.putpixel((x, 3), metal)
    for x, y in ((7, 1), (8, 1), (6, 2), (9, 2)):
        icon.putpixel((x, y), light)
    save(icon, "item/violet_lantern.png")


def news_board():
    """Madeira com papéis pregados, em três versões que ficam lado a lado sem repetir."""
    wood = [(116, 78, 44, 255), (104, 69, 38, 255), (92, 60, 32, 255), (74, 47, 25, 255)]
    papers = [(238, 226, 194, 255), (226, 208, 168, 255), (244, 238, 220, 255), (214, 190, 150, 255)]
    pins = [(196, 52, 42, 255), (66, 104, 176, 255), (208, 160, 52, 255)]
    layouts = [[(1, 1, 6, 7), (9, 2, 5, 5), (3, 10, 5, 5), (10, 9, 5, 6)], [(1, 3, 5, 6), (8, 1, 7, 8), (2, 11, 6, 4), (10, 11, 4, 4)],
               [(2, 1, 5, 5), (9, 1, 6, 6), (1, 8, 7, 7), (10, 9, 4, 5)]]
    for index, layout in enumerate(layouts):
        rng = random.Random(f"news_board/{index}")
        image = Image.new("RGBA", (16, 16))
        for y in range(16):
            for x in range(16):
                image.putpixel((x, y), wood[3] if y % 5 == 4 else wood[rng.choice((0, 1, 1, 2))])
        for number, (left, top, width, height) in enumerate(layout):
            paper = papers[(number + index) % 4]
            for y in range(top, top + height):
                for x in range(left, left + width):
                    image.putpixel((x, y), paper)
            for x in range(left, left + width):
                if top + height < 16:
                    image.putpixel((x, top + height), wood[3])
            for y in range(top + 2, top + height - 1, 2):
                for x in range(left + 1, left + rng.randint(max(2, width - 2), width - 1)):
                    image.putpixel((x, y), (112, 92, 70, 255))
            image.putpixel((left + width // 2, top), pins[(number + index) % 3])
        save(image, f"block/news_board_{index}.png")


if __name__ == "__main__":
    for icon_name, icon_art in ICONS.items():
        pixels(icon_art, 16, f"gui/stat/{icon_name}.png")
    for icon_name, icon_art in SKILL_ICONS.items():
        pixels(icon_art, 16, f"gui/skill/{icon_name}.png")
    pixels(STUNNED, 18, "mob_effect/stunned.png")
    atlas_icons()
    hearts()
    oblivion_orb()
    boss_altar()
    dungeon_seal()
    dungeon_gate()
    arena_barrier()
    star_gate()
    blue_spruce_leaves()
    violet_lantern()
    news_board()
