"""As texturas próprias dos blocos decorativos: tecidos, papéis, bebidas, brasões. Chamado por ``decoracao.py``."""
import math

from PIL import Image, ImageDraw

from modelagem import noise, ramp, rgb, save_image, save_json

DYES = {"white": "#e9ecec", "orange": "#f07613", "magenta": "#bd44b3", "light_blue": "#3aafd9", "yellow": "#f8c627", "lime": "#70b919", "pink": "#ed8dac",
        "gray": "#3e4447", "light_gray": "#8e8e86", "cyan": "#158991", "purple": "#792aac", "blue": "#35399d", "brown": "#724728", "green": "#546d1b",
        "red": "#a12722", "black": "#1d1d21"}
CRESTS = {"nevaria": ("#2f5fae", "#1f4486", "#eef6ff"), "trovalia": ("#c8692c", "#96481c", "#ffe08a"), "solaria": ("#b3281e", "#841a14", "#ffd24a"),
          "umbralia": ("#5a2c8c", "#3e1c66", "#e6c8ff"), "cindaria": ("#2a2024", "#181216", "#ff8a2a"), "estelaria": ("#d9d2ee", "#b3a8d4", "#6a3cc0")}


def shade(color, amount):
    return tuple(max(0, min(255, round(c + amount))) for c in color[:3]) + (color[3] if len(color) > 3 else 255,)


def cloth(color, seed, grain=9):
    base = rgb(color)
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            weave = 5 if (x + y) % 2 else -5
            image.putpixel((x, y), shade(base, weave + (noise(seed, x, y) - 0.5) * 2 * grain))
    return image


def grains(colors, seed, stretch=(1, 1), rough=1.6):
    colors = ramp(*colors)
    image = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            value = (noise(seed, x // stretch[0], y // stretch[1]) * rough + noise(seed, "b", x, y)) / (rough + 1)
            image.putpixel((x, y), (*colors[min(len(colors) - 1, int(value * len(colors)))], 255))
    return image


def fur(colors, seed):
    """Tufos que caem, com a ponta clara."""
    colors = ramp(*colors)
    image = Image.new("RGBA", (16, 16))
    for x in range(16):
        start = int(noise(seed, x) * 5)
        for y in range(16):
            step = (y + start + (x % 3)) % 5
            image.putpixel((x, y), (*colors[max(0, min(len(colors) - 1, step - (1 if noise(seed, x, y) > 0.7 else 0)))], 255))
    return image


def paint_crest(draw, kingdom, color, dark):
    """O símbolo de cada reino, em 16 x 16."""
    def ray(angle, start, end):
        a = math.radians(angle)
        for i in range(int(start * 4), int(end * 4) + 1):
            draw.point((round(7.5 + math.cos(a) * i / 4), round(7.5 + math.sin(a) * i / 4)), color)
    if kingdom == "nevaria":
        for angle in range(0, 180, 45):
            ray(angle, -5.5, 5.5)
        for x, y in ((5, 2), (10, 2), (5, 13), (10, 13), (2, 5), (2, 10), (13, 5), (13, 10)):
            draw.point((x, y), color)
    elif kingdom == "trovalia":
        draw.ellipse((3, 3, 12, 12), color)
        for x, y in ((7, 1), (7, 13), (1, 7), (13, 7), (2, 2), (12, 2), (2, 12), (12, 12)):
            draw.rectangle((x, y, x + 1, y + 1), color)
        draw.line(((9, 4), (6, 8), (9, 8), (6, 11)), dark)
    elif kingdom == "solaria":
        draw.ellipse((5, 5, 10, 10), color)
        for angle in range(0, 360, 45):
            ray(angle, 4.4, 6.6)
    elif kingdom == "umbralia":
        draw.ellipse((3, 2, 12, 11), color)
        draw.ellipse((6, 1, 14, 9), (*dark[:3], 255))
        draw.rectangle((10, 5, 13, 6), color)
        draw.rectangle((11, 7, 12, 8), color)
        draw.line(((4, 13), (11, 13)), color)
    elif kingdom == "cindaria":
        draw.polygon(((8, 1), (12, 7), (11, 12), (7, 14), (4, 12), (3, 8), (5, 9), (6, 5)), color)
        draw.polygon(((8, 7), (10, 10), (8, 13), (6, 11)), (255, 224, 120, 255))
    else:
        draw.polygon(((7, 1), (8, 1), (9, 6), (14, 7), (14, 8), (9, 9), (8, 14), (7, 14), (6, 9), (1, 8), (1, 7), (6, 6)), color)
        for x, y in ((3, 3), (12, 12), (12, 3), (3, 12)):
            draw.point((x, y), color)


def crests():
    for kingdom, (base, dark, light) in CRESTS.items():
        banner = cloth(base, kingdom)
        draw = ImageDraw.Draw(banner)
        paint_crest(draw, kingdom, (*rgb(light), 255), rgb(base))
        save_image(banner, f"textures/block/decor/crest_{kingdom}.png")
        glass = Image.new("RGBA", (16, 16))
        for y in range(16):
            for x in range(16):
                far = math.hypot(x - 7.5, y - 7.5)
                tint = rgb(base) if (int(math.degrees(math.atan2(y - 7.5, x - 7.5))) // 45 + (far > 6)) % 2 else rgb(dark)
                glass.putpixel((x, y), (*shade(tint, 26 + noise(kingdom, x, y) * 22)[:3], 165))
        draw = ImageDraw.Draw(glass)
        paint_crest(draw, kingdom, (*rgb(light), 225), (*rgb(dark), 180))
        draw.rectangle((0, 0, 15, 15), outline=(38, 36, 44, 255))
        save_image(glass, f"textures/block/decor/crest_glass_{kingdom}.png")
        # Tapete e cortina: a cor do reino com uma barra bordada.
        for name in ("runner", "curtain"):
            image = cloth(base, kingdom + name)
            draw = ImageDraw.Draw(image)
            if name == "runner":
                for i in range(0, 16, 4):
                    draw.point(((i + 1, 7), (i + 2, 6), (i + 2, 8), (i + 3, 7)), (*rgb(light), 255))
                    draw.point((i + 2, 7), (*rgb(dark), 255))
            else:
                for x in range(16):
                    tone = (14, 4, -10, -18)[x % 4]
                    for y in range(16):
                        image.putpixel((x, y), shade(image.getpixel((x, y)), tone))
            save_image(image, f"textures/block/decor/{name}_{kingdom}.png")
        trim = cloth(light, kingdom + "trim", 14)
        draw = ImageDraw.Draw(trim)
        for i in range(0, 16, 2):
            draw.point(((i, 3), (i, 12), (3, i), (12, i)), (*rgb(dark), 255))
        save_image(trim, f"textures/block/decor/trim_{kingdom}.png")


def papers():
    note = grains(("#c9b483", "#d8c696", "#e4d5a8", "#eee1ba"), "paper", (3, 2))
    save_image(note, "textures/block/decor/paper.png")
    written = note.copy()
    draw = ImageDraw.Draw(written)
    for y in range(3, 14, 2):
        draw.line(((2, y), (2 + 4 + int(noise("w", y) * 8), y)), (88, 66, 44, 255))
    draw.rectangle((11, 11, 13, 13), (168, 36, 32, 255))
    save_image(written, "textures/block/decor/letter.png")
    chart = note.copy()
    draw = ImageDraw.Draw(chart)
    draw.polygon(((2, 4), (6, 2), (8, 5), (7, 9), (3, 9)), (126, 154, 88, 255))
    draw.polygon(((9, 8), (13, 7), (14, 12), (10, 13)), (196, 160, 84, 255))
    draw.line(((1, 12), (4, 11), (7, 12), (8, 14)), (76, 128, 168, 255))
    draw.line(((10, 2), (13, 5)), (176, 32, 28, 255))
    draw.line(((13, 2), (10, 5)), (176, 32, 28, 255))
    save_image(chart, "textures/block/decor/chart.png")
    spines = Image.new("RGBA", (16, 16), (40, 26, 16, 255))
    draw = ImageDraw.Draw(spines)
    colors = ("#8c2f28", "#2f4f86", "#3f6b36", "#86642c", "#5c3476", "#a89468", "#2c6a6c")
    x = 0
    while x < 16:
        wide = 2 if noise("book", x) > 0.45 else 1
        tall = 12 + int(noise("tall", x) * 4)
        color = rgb(colors[int(noise("tone", x) * len(colors))])
        draw.rectangle((x, 16 - tall, x + wide - 1, 15), (*color, 255))
        draw.line(((x, 16 - tall), (x, 15)), shade(color, 26))
        draw.line(((x, 19 - tall), (x + wide - 1, 19 - tall)), (226, 196, 110, 255))
        x += wide + (1 if noise("gap", x) > 0.8 else 0)
    save_image(spines, "textures/block/decor/books.png")


def liquids():
    colors = {"beer": ("#c87812", "#e09a24", "#f0b440"), "mead": ("#d8961c", "#eeb83c", "#fcd870"), "cider": ("#b8541c", "#d4722c", "#e89448"),
              "tea": ("#5c2c10", "#7c401a", "#985626"), "red_wine": ("#4c0818", "#6c1024", "#8c1c34"), "white_wine": ("#d8cc78", "#e8de98", "#f6f0c0"),
              "berry_wine": ("#4c0f42", "#74205e", "#a03c80"), "foam": ("#e4d8b8", "#f4ecd6", "#fffaf0")}
    for name, tones in colors.items():
        save_image(grains(tones, name, (2, 2)), f"textures/block/decor/{name}.png")
    crystal = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            shine = (x + y) % 8 in (0, 1)
            crystal.putpixel((x, y), (236, 246, 252, 150) if shine else (196, 220, 234, 78))
    save_image(crystal, "textures/block/decor/crystal.png")
    # Água da fonte: oito quadros de ondas.
    frames = Image.new("RGBA", (16, 128))
    for frame in range(8):
        for y in range(16):
            for x in range(16):
                t = math.tau * frame / 8
                wave = math.sin(math.tau * x / 16 + t) + math.sin(math.tau * (x + 2 * y) / 16 - t) + math.sin(math.tau * y / 8 + t)
                tone = 1 if wave > 1.6 else 0.5 if wave > 0.4 else 0
                frames.putpixel((x, y + frame * 16), (int(52 + tone * 120), int(112 + tone * 110), int(196 + tone * 50), 205))
    save_image(frames, "textures/block/decor/water.png")
    save_json({"animation": {"frametime": 4, "interpolate": True}}, "textures/block/decor/water.png.mcmeta")


def goods():
    save_image(fur(("#8f97a4", "#b6bec8", "#d6dce2", "#eef2f5"), "snow"), "textures/block/decor/fur.png")
    save_image(fur(("#4a3222", "#6a4a32", "#8a6444", "#a8805a"), "bear"), "textures/block/decor/fur_brown.png")
    save_image(fur(("#8a6a24", "#b08c38", "#d0ac50", "#e8cc78"), "straw"), "textures/block/decor/straw.png")
    sack = cloth("#a88c60", "sack", 14)
    draw = ImageDraw.Draw(sack)
    for i in range(0, 16, 4):
        draw.line(((i, 0), (i, 15)), (142, 116, 76, 255))
    save_image(sack, "textures/block/decor/burlap.png")
    basket = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            over = (x // 4 + y // 2) % 2
            basket.putpixel((x, y), shade(rgb("#a87c44" if over else "#86602f"), 14 if x % 4 == 1 else -12 if x % 4 == 3 else 0))
    save_image(basket, "textures/block/decor/wicker.png")
    mirror = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            mirror.putpixel((x, y), shade(rgb("#a8c4d4"), 44 if (x + y) % 11 in (0, 1, 2) else 30 if (x + y) % 11 == 5 else -y))
    save_image(mirror, "textures/block/decor/mirror.png")
    cheese = grains(("#e0a82c", "#ecbc44", "#f6d068"), "cheese", (3, 3))
    draw = ImageDraw.Draw(cheese)
    for x, y in ((3, 4), (10, 2), (12, 9), (5, 11)):
        draw.rectangle((x, y, x + 1, y + 1), (184, 128, 24, 255))
    save_image(cheese, "textures/block/decor/cheese.png")
    face = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(face)
    draw.ellipse((0, 0, 15, 15), (236, 226, 196, 255), (96, 66, 30, 255))
    for x, y in ((7, 1), (8, 1), (7, 14), (8, 14), (1, 7), (1, 8), (14, 7), (14, 8)):
        draw.point((x, y), (60, 40, 24, 255))
    draw.line(((7, 8), (7, 4)), (40, 28, 20, 255))
    draw.line(((7, 8), (11, 10)), (40, 28, 20, 255))
    draw.point((7, 8), (180, 40, 30, 255))
    save_image(face, "textures/block/decor/clock.png")
    target = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(target)
    for inset, color in ((0, "#ece6d6"), (1, "#b42c28"), (3, "#ece6d6"), (5, "#b42c28"), (7, "#f4c838")):
        draw.ellipse((inset, inset, 15 - inset, 15 - inset), (*rgb(color), 255))
    save_image(target, "textures/block/decor/target.png")
    save_image(grains(("#5a1c08", "#a83408", "#ec6414", "#ffa030", "#30201c", "#241816"), "coal", (2, 2)), "textures/block/decor/embers.png")
    # Três papéis presos no quadro de missões, com selos de cores diferentes.
    board = Image.new("RGBA", (32, 32))
    draw = ImageDraw.Draw(board)
    for x, y, w, h, seal in ((1, 2, 9, 12, "#b0282c"), (12, 1, 8, 10, "#2c62b0"), (22, 3, 9, 13, "#c89a28"), (3, 17, 10, 12, "#3c8c3c"),
                             (15, 14, 8, 14, "#b0282c"), (24, 19, 7, 11, "#7c3cb0")):
        draw.rectangle((x, y, x + w - 1, y + h - 1), (*shade(rgb("#e4d5a8"), (noise(x, y) - 0.5) * 30),))
        draw.line(((x, y + h - 1), (x + w - 1, y + h - 1)), (176, 152, 104, 255))
        for line in range(y + 3, y + h - 3, 2):
            draw.line(((x + 1, line), (x + w - 3 - int(noise(x, line) * 3), line)), (110, 86, 58, 255))
        draw.rectangle((x + w - 3, y + h - 3, x + w - 2, y + h - 2), (*rgb(seal), 255))
        draw.point((x + w // 2, y), (*rgb(seal), 255))
    save_image(board, "textures/block/decor/notices.png")


def awnings():
    for name, color in DYES.items():
        other = "#f2efe6" if name != "white" else "#cfd4d6"
        image = Image.new("RGBA", (16, 16))
        a, b = cloth(color, name), cloth(other, name + "w")
        for y in range(16):
            for x in range(16):
                source = a if x // 4 % 2 == 0 else b
                image.putpixel((x, y), source.getpixel((x, y)))
        save_image(image, f"textures/block/decor/awning_{name}.png")
        # A barra recortada em meias-luas.
        edge = image.copy()
        for x in range(16):
            for y in range(16):
                deep = 6 if x % 4 in (1, 2) else 5
                if y >= deep:
                    edge.putpixel((x, y), (0, 0, 0, 0))
        save_image(edge, f"textures/block/decor/valance_{name}.png")
    flags = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(flags)
    draw.line(((0, 0), (15, 0)), (94, 70, 44, 255))
    for i, name in enumerate(("red", "yellow", "light_blue", "lime")):
        x = i * 4
        color = (*rgb(DYES[name]), 255)
        draw.rectangle((x, 1, x + 2, 3), color)
        draw.line(((x, 4), (x + 1, 4)), color)
        draw.point((x + 1, 5), color)
        draw.line(((x, 1), (x, 3)), shade(rgb(DYES[name]), 30))
    save_image(flags, "textures/block/decor/bunting.png")


def paint():
    crests()
    papers()
    liquids()
    goods()
    awnings()
