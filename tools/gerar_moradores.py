#!/usr/bin/env python3
"""Gera as aparências dos moradores, guardas e bandidos, e a carruagem. Uso: python3 tools/gerar_moradores.py"""
import random

from PIL import Image

from modelagem import Material, Model, ramp, rgb, save_image, save_json

SKIN_TONES = ["#F2CDB0", "#E3B391", "#C98F68", "#9C6846", "#6E4630", "#F6DCC6"]
HAIR = {"nevaria": ["#E8D49A", "#B5793C", "#6B4426", "#D9D9DE", "#A8472A"], "trovalia": ["#7A3E1E", "#3A2A20", "#A8472A", "#8C8C90"],
        "solaria": ["#1E1612", "#2E2018", "#4A3020", "#120E0C"], "umbralia": ["#17141C", "#C9C4D6", "#3C2A4A", "#5A1E2A"],
        "cindaria": ["#1C1412", "#8A2A18", "#D8602A", "#5A5250"], "estelaria": ["#F0ECF8", "#B8A8E0", "#5A6AB0", "#2A2440"]}
# Cores de cada país: roupa principal (quatro variações), detalhe, couro e pele de bicho.
CLOTHES = {
    "nevaria": (["#3E6A9A", "#56708A", "#7A4A42", "#4E6E5E"], "#D8E4EE", "#5A3E2A", "#E8E4DA"),
    "trovalia": (["#8A4A2A", "#6A5A3A", "#4E5A62", "#7A3228"], "#D8A040", "#4A2E1C", "#8A6A48"),
    "solaria": (["#E8DCC0", "#D8A048", "#3E8A8A", "#B8543A"], "#F0C850", "#7A5230", "#F4ECD8"),
    "umbralia": (["#4A3466", "#2E2A3E", "#5E2438", "#3A4A4E"], "#A884D8", "#241C2A", "#6A6078"),
    "cindaria": (["#5A2A22", "#3E3836", "#7A3A1E", "#4E3040"], "#E8A03C", "#241A16", "#6A4A3A"),
    "estelaria": (["#E8E0D0", "#7A6AB0", "#3A3E78", "#A890C8"], "#C8A8F0", "#4A4468", "#F4F0FF"),
}


def tint(color, amount):
    return tuple(max(0, min(255, round(channel + amount))) for channel in color)


def shade(color, amount):
    """Como tint, mas de #RRGGBB para #RRGGBB."""
    return "#%02X%02X%02X" % tint(rgb(color), amount)


class Skin:
    """Uma textura 64x64 no formato dos jogadores."""
    PARTS = {"head": (0, 0, 8, 8, 8), "body": (16, 16, 8, 12, 4), "right_arm": (40, 16, 4, 12, 4), "left_arm": (32, 48, 4, 12, 4),
             "right_leg": (0, 16, 4, 12, 4), "left_leg": (16, 48, 4, 12, 4)}
    OVER = {"head": (32, 0), "body": (16, 32), "right_arm": (40, 32), "left_arm": (48, 48), "right_leg": (0, 32), "left_leg": (0, 48)}

    def __init__(self, seed):
        self.image = Image.new("RGBA", (64, 64))
        self.random = random.Random(seed)

    def faces(self, part, over):
        u, v, w, h, d = self.PARTS[part]
        if over:
            u, v = self.OVER[part]
        return {"up": (u + d, v, w, d), "down": (u + d + w, v, w, d), "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
                "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}

    def fill(self, part, color, rows=(0, 99), over=False, sides=None, rough=7, shade=True):
        """Pinta as linhas ``rows`` das laterais; o topo entra se a linha 0 entrar e a base se a última entrar."""
        color = rgb(color) if isinstance(color, str) else color
        height = self.PARTS[part][3]
        for side, (u, v, w, h) in self.faces(part, over).items():
            if sides and side not in sides or side == "up" and rows[0] > 0 or side == "down" and rows[1] < height:
                continue
            for y in range(h):
                if side not in ("up", "down") and not rows[0] <= y < rows[1]:
                    continue
                for x in range(w):
                    light = 8 if side == "up" else -16 if side == "down" else (4 - y * 1.3 if shade else 0)
                    if w > 2 and x in (0, w - 1) and side not in ("up", "down"):
                        light -= 9
                    self.image.putpixel((u + x, v + y), (*tint(color, light + self.random.randint(-rough, rough)), 255))

    def dot(self, part, side, x, y, color, over=False, w=1, h=1):
        u, v, _, _ = self.faces(part, over)[side]
        color = rgb(color) if isinstance(color, str) else color
        for i in range(w):
            for j in range(h):
                self.image.putpixel((u + x + i, v + y + j), (*color, 255))

    def both(self, limb, *args, **kwargs):
        self.fill("right_" + limb, *args, **kwargs)
        self.fill("left_" + limb, *args, **kwargs)

    def save(self, name):
        save_image(self.image, f"textures/entity/people/{name}.png")


def face(skin, tone, hair, style, eyes, beard):
    skin.fill("head", tone, rough=4)
    # Cabelo: cobre o topo, as costas e desce pelos lados conforme o corte.
    skin.fill("head", hair, (0, 2), sides=("up", "front", "right", "left", "back"))
    length = (3, 5, 8, 8)[style]
    skin.fill("head", hair, (0, length), sides=("right", "left"))
    skin.fill("head", hair, (0, 8 if style else 6), sides=("back",))
    for x in range(8):
        if skin.random.random() < 0.45:
            skin.dot("head", "front", x, 2, tint(rgb(hair), skin.random.randint(-8, 8)))
    if style >= 2:
        # Cabelo comprido também na camada de fora, caindo sobre o rosto.
        skin.fill("head", hair, (0, 8), over=True, sides=("back", "right", "left"))
        skin.fill("head", hair, (0, 1), over=True, sides=("up", "front"))
        skin.dot("head", "front", 0, 1, tint(rgb(hair), -6), True, 1, 5)
        skin.dot("head", "front", 7, 1, tint(rgb(hair), -6), True, 1, 5)
    for x in (1, 5):
        skin.dot("head", "front", x, 3, tint(rgb(hair), -14), w=2)
        skin.dot("head", "front", x, 4, "#F4F4F4", w=2)
        skin.dot("head", "front", x + (1 if x == 1 else 0), 4, eyes)
    skin.dot("head", "front", 3, 5, tint(rgb(tone), -18), w=2)
    skin.dot("head", "front", 3, 6, tint(rgb(tone), -46), w=2)
    if beard:
        skin.dot("head", "front", 1, 6, hair, w=2)
        skin.dot("head", "front", 5, 6, hair, w=2)
        skin.fill("head", hair, (7, 8), sides=("front", "right", "left", "down"))
        skin.fill("head", hair, (5, 8), sides=("right", "left"))
        if beard > 1:
            skin.dot("body", "front", 2, 0, hair, True, 4, 2)
            skin.dot("body", "front", 3, 2, hair, True, 2, 1)


def outfit(skin, main, accent, leather, fur, robe=False, apron=None, sleeves=None, belt=True, collar=False, trousers=None, gloves=False, boots=None):
    skin.fill("body", main)
    skin.both("arm", sleeves or main, (0, 9))
    skin.both("arm", tint(rgb(sleeves or main), -26), (8, 9))
    legs = main if robe else trousers or tint(rgb(leather), 18)
    skin.both("leg", legs)
    skin.both("leg", boots or leather, (8 if not robe else 10, 12))
    skin.dot("body", "front", 3, 0, tint(rgb(main), 26), w=2, h=5)
    if belt:
        skin.fill("body", leather, (8, 10), sides=("front", "back", "left", "right"))
        skin.dot("body", "front", 3, 8, accent, w=2, h=2)
    if robe:
        skin.fill("body", main, (10, 12), over=True, sides=("front", "back", "left", "right"))
        skin.both("leg", main, (0, 11), over=True, sides=("front", "back", "left", "right"))
        skin.both("leg", accent, (10, 11), over=True, sides=("front", "back", "left", "right"))
        skin.dot("body", "front", 3, 0, accent, w=2, h=8)
    if apron:
        skin.dot("body", "front", 1, 2, apron, True, 6, 10)
        skin.dot("right_leg", "front", 0, 0, apron, True, 4, 5)
        skin.dot("left_leg", "front", 0, 0, apron, True, 4, 5)
    if collar:
        skin.fill("body", fur, (0, 2), over=True, rough=14)
        skin.both("arm", fur, (0, 2), over=True, rough=14)
        skin.both("arm", fur, (8, 9), over=True, rough=14, sides=("front", "back", "left", "right"))
    if gloves:
        skin.both("arm", leather, (8, 12))


def hood(skin, color, down=8):
    skin.fill("head", color, (0, down), over=True, sides=("up", "back", "right", "left"))
    skin.fill("head", color, (0, 2), over=True, sides=("front",))
    skin.dot("head", "front", 0, 2, tint(rgb(color), -12), True, 1, 6)
    skin.dot("head", "front", 7, 2, tint(rgb(color), -12), True, 1, 6)


def cap(skin, color, band, rows=3):
    skin.fill("head", color, (0, rows), over=True, sides=("up", "front", "back", "right", "left"), rough=10)
    skin.fill("head", band, (rows - 1, rows), over=True, sides=("front", "back", "right", "left"), rough=8)


def armor(skin, metal, trim, cloth):
    """Couraça, ombreiras, manoplas e botas de metal, com o tabardo do reino no peito."""
    skin.fill("body", metal, rough=5)
    skin.both("arm", cloth, (0, 12))
    skin.both("leg", tint(rgb(metal), -34))
    skin.fill("body", metal, (0, 9), over=True, rough=5)
    skin.both("arm", metal, (0, 4), over=True, rough=5)
    skin.both("arm", metal, (7, 12), over=True, rough=5)
    skin.both("leg", metal, (6, 12), over=True, rough=5)
    skin.both("arm", trim, (3, 4), over=True, sides=("front", "back", "left", "right"))
    skin.dot("body", "front", 2, 1, cloth, True, 4, 8)
    skin.dot("body", "back", 1, 1, cloth, True, 6, 11)
    skin.dot("body", "front", 3, 3, trim, True, 2, 3)
    skin.fill("body", trim, (9, 10), sides=("front", "back", "left", "right"))


def helmet(skin, metal, trim):
    skin.fill("head", metal, (0, 4), over=True, sides=("up", "front", "back", "right", "left"), rough=5)
    skin.fill("head", metal, (0, 8), over=True, sides=("back",), rough=5)
    skin.fill("head", metal, (0, 7), over=True, sides=("right", "left"), rough=5)
    skin.dot("head", "front", 3, 3, metal, True, 2, 3)
    skin.fill("head", trim, (3, 4), over=True, sides=("back", "right", "left"))
    skin.dot("head", "front", 0, 3, trim, True, 3, 1)
    skin.dot("head", "front", 5, 3, trim, True, 3, 1)


STEEL = {"nevaria": ("#C8D4DE", "#3E6AB0", "#2E5596"), "trovalia": ("#8C8A88", "#C07838", "#6E2E22"),
         "solaria": ("#E0C070", "#3E8A8A", "#F0E8D4"), "umbralia": ("#4A4656", "#A070D8", "#2E1E46"),
         "cindaria": ("#3A3434", "#F08030", "#7A1E16"), "estelaria": ("#F0E8D8", "#B890F0", "#2E3270")}
# Peles próprias de cada povo; quem não está aqui usa todas.
TONES = {"solaria": SKIN_TONES[2:5], "umbralia": ["#E8DCDC", "#D8C8CC", "#C0AEB8", "#F0E4E4"],
         "cindaria": ["#B8785A", "#8A5442", "#6A4038", "#C88A6A"], "estelaria": ["#DCD4EC", "#C4BCE0", "#E8E0F0", "#A8A0C8"]}
EYES = {"umbralia": ["#B83A4A", "#A070D8", "#5AB0A8"], "cindaria": ["#F0A030", "#D85020", "#6A4A2A"], "estelaria": ["#8A6AF0", "#5AB8E8", "#E0B0F8"]}


def person(country, job, look):
    skin = Skin(f"{country}/{job}/{look}")
    pick = skin.random
    mains, accent, leather, fur = CLOTHES[country]
    main = mains[look % 4]
    tones = TONES.get(country, SKIN_TONES)
    cold = country == "nevaria"
    beard = 0 if look % 2 else pick.choice((0, 1, 2) if job != "noble" else (0, 1))
    hair = pick.choice(HAIR[country])
    eyes = pick.choice(EYES.get(country, ["#3A6EA8", "#4A7A3E", "#6A4A2A", "#2A2A32"]))
    style = (1, 3, 0, 2)[look % 4]
    if job == "guard":
        metal, trim, cloth = STEEL[country]
        armor(skin, metal, trim, cloth)
        face(skin, pick.choice(tones), hair, style % 2, eyes, beard)
        helmet(skin, metal, trim)
        if cold:
            skin.both("arm", fur, (0, 1), over=True, rough=12)
            skin.fill("body", fur, (0, 1), over=True, rough=12)
        return skin
    options = {
        "shopkeeper": dict(apron="#E8E0CC", collar=False), "clerk": dict(collar=False, sleeves="#E8E4DA", trousers="#3A3440"),
        "coachman": dict(collar=cold, gloves=True, boots="#2A2018"), "smith": dict(apron="#4A3426", gloves=True, sleeves="#8A7A68", trousers="#3A342E"),
        "farmer": dict(sleeves="#D8CCB0", trousers="#6A5638"), "miner": dict(trousers="#46423E", gloves=True),
        "mage": dict(robe=True, belt=True), "hunter": dict(collar=True, gloves=True, trousers="#4A3E2E"), "noble": dict(collar=True, robe=look % 2 == 1),
        "banker": dict(collar=False, sleeves="#F0E8D8", trousers="#26242E", belt=True),
        "realtor": dict(collar=True, gloves=True, trousers="#2E2A34", belt=True)}
    main = {"realtor": ("#1E5A5E", "#5E3A66", "#2E4A7A", "#7A4A26")[look % 4], "clerk": "#8A2E30", "banker": ("#26422E", "#2A2A3A")[look % 2], "coachman": "#2E3A52" if cold else main, "smith": "#6A6058", "miner": "#7A6A4A" if look % 2 else "#5A6068",
            "mage": ["#4A3E8A", "#2E5A8A", "#6A3A7A", "#2E6A6A"][look % 4], "noble": ["#7A2440", "#2E3E7A", "#4A2E6A", "#1E5A4A"][look % 4],
            "hunter": ["#5A5A3A", "#6A4E32", "#46563E", "#5E5244"][look % 4]}.get(job, main)
    accent = "#E8C46A" if job in ("noble", "clerk", "mage", "banker", "realtor") else accent
    outfit(skin, main, accent, leather, fur, **options[job])
    face(skin, pick.choice(tones), hair, style, eyes, beard)
    if job == "mage" or country in ("umbralia", "estelaria") and job == "noble":
        hood(skin, main)
    elif job == "hunter" or job == "farmer" and cold and look % 2 == 0:
        cap(skin, "#7A6248", fur)
    elif job == "coachman":
        cap(skin, "#1E1A20", "#8A2E30")
    elif job == "realtor" and look % 2 == 0:
        cap(skin, main, accent, 3)
    elif job == "miner":
        cap(skin, "#C8A040", "#F4E8A0", 3)
    elif job == "noble" and look % 2 == 0:
        cap(skin, "#E8C46A", "#B83A4A", 2)
    elif job == "farmer" and not cold:
        cap(skin, "#D8B868", "#8A5A2E", 3)
    elif job == "shopkeeper" and look % 2 == 0:
        cap(skin, main, accent, 2)
    return skin


def crown(skin, metal, gem, tall=False):
    """Uma coroa em volta da cabeça, com pontas e uma joia na frente."""
    for side in ("front", "back", "right", "left"):
        skin.fill("head", metal, (1, 2), over=True, sides=(side,), rough=4)
        for x in range(0, 8, 2):
            skin.dot("head", side, x, 0, tint(rgb(metal), 14), True)
        if tall:
            skin.dot("head", side, 3, 0, tint(rgb(metal), 22), True, 2, 1)
    skin.dot("head", "front", 3, 1, gem, True, 2, 1)


def cape(skin, main, trim):
    """Manto nas costas e nos ombros, com barra."""
    skin.fill("body", main, (0, 12), over=True, sides=("back",))
    skin.dot("body", "back", 0, 11, trim, True, 8, 1)
    skin.both("arm", main, (0, 3), over=True)
    skin.both("arm", trim, (3, 4), over=True, sides=("front", "back", "left", "right"))
    skin.both("leg", main, (0, 10), over=True, sides=("back",))
    skin.dot("right_leg", "back", 0, 9, trim, True, 4, 1)
    skin.dot("left_leg", "back", 0, 9, trim, True, 4, 1)


def ruler(country):
    """Isolda, Bastião, Azir, Morgana, Rubra e Orin: um rosto só para cada um."""
    skin = Skin(f"{country}/ruler")
    if country == "nevaria":
        outfit(skin, "#E4ECF4", "#4C84D4", "#3C5C8C", "#FFFFFF", robe=True, collar=True, sleeves="#C4D4E8")
        face(skin, "#F6DCC6", "#EDE3C4", 3, "#3A6EA8", 0)
        cape(skin, "#2C5CAC", "#F3F6FA")
        skin.fill("body", "#F4F6F8", (0, 2), over=True, rough=12)
        crown(skin, "#D8E6F2", "#58B8F0", True)
    elif country == "trovalia":
        outfit(skin, "#1F5E66", "#FFDC3C", "#5A2616", "#8A6A48", apron="#7A4226", gloves=True, sleeves="#C09C58", trousers="#4A3A30")
        face(skin, "#D9A47C", "#C8662C", 0, "#4A7A3E", 2)
        cape(skin, "#134048", "#C86E44")
        crown(skin, "#C86E44", "#FFDC3C")
        # Óculos de trabalho empurrados para a testa.
        skin.dot("head", "front", 1, 2, "#3C2A14", True, 6, 1)
        skin.dot("head", "front", 1, 2, "#8CE0E8", True, 2, 1)
        skin.dot("head", "front", 5, 2, "#8CE0E8", True, 2, 1)
    elif country == "solaria":
        outfit(skin, "#F4EACC", "#FFC850", "#AC2822", "#FFFCF0", robe=True, sleeves="#F4EACC")
        face(skin, "#9C6846", "#1E1612", 0, "#6A4A2A", 1)
        cape(skin, "#AC2822", "#F4CC74")
        # Turbante com a coroa por cima.
        skin.fill("head", "#FFFCF0", (0, 3), over=True, sides=("up", "front", "back", "right", "left"), rough=9)
        crown(skin, "#F4CC74", "#D04A34")
        skin.dot("body", "front", 2, 1, "#F4CC74", True, 4, 1)
        skin.dot("body", "front", 3, 2, "#D04A34", True, 2, 1)
    elif country == "cindaria":
        # Avental de ferreira por cima da roupa de rainha, luvas de forja e um risco de fuligem.
        outfit(skin, "#7A1A16", "#F0A83C", "#241A16", "#6A4A3A", apron="#2E2624", gloves=True, sleeves="#4A1412", trousers="#1E1816")
        face(skin, "#8A5442", "#C83A18", 3, "#F0A030", 0)
        cape(skin, "#3A1010", "#F0A83C")
        crown(skin, "#E8B048", "#F04020", True)
        skin.dot("head", "front", 5, 5, "#3A2A28", w=2)
        skin.dot("body", "front", 3, 5, "#F06A20", True, 2, 2)
    elif country == "estelaria":
        # Manto de noite com estrelas e olhos claros demais.
        outfit(skin, "#242858", "#C8A8F0", "#4A4468", "#F4F0FF", robe=True, sleeves="#E8E0F0")
        face(skin, "#C4BCE0", "#F0ECF8", 0, "#D8F0FF", 2)
        cape(skin, "#14173A", "#C8A8F0")
        for x, y in ((1, 2), (5, 1), (3, 4), (6, 6), (0, 7), (4, 9), (2, 10)):
            skin.dot("body", "back", x, y, "#FFF4C8", True, 1, 1)
        skin.dot("body", "front", 3, 3, "#FFF4C8", True, 2, 2)
        crown(skin, "#E8E0F8", "#8AE0FF", True)
    else:
        outfit(skin, "#281C34", "#AC50F8", "#140C1C", "#3E2E4E", robe=True, sleeves="#342344")
        face(skin, "#E8DCDC", "#17141C", 3, "#A070D8", 0)
        cape(skin, "#42206A", "#9A68D0")
        crown(skin, "#6A3AA0", "#DCA0FF", True)
        skin.dot("head", "front", 3, 6, "#7A2440", w=2)
    return skin


def emissary(country, look):
    """Roupa de viagem com as cores do país e uma faixa branca, de quem vem em paz."""
    skin = Skin(f"{country}/emissary/{look}")
    mains, accent, leather, fur = CLOTHES[country]
    outfit(skin, mains[look % 4], accent, leather, fur, collar=country == "nevaria", trousers="#3A342E", gloves=True)
    face(skin, skin.random.choice(TONES[country] if country in ("cindaria", "estelaria") else SKIN_TONES), skin.random.choice(HAIR[country]), (1, 3, 0, 2)[look], "#4A7A3E", 0 if look % 2 else 1)
    for y in range(10):
        skin.dot("body", "front", min(6, 7 - y * 7 // 9), y, "#F4F2EA", True, 2, 1)
        skin.dot("body", "back", min(6, y * 7 // 9), y, "#F4F2EA", True, 2, 1)
    cap(skin, leather, "#F4F2EA", 3)
    return skin


def bandit(look):
    skin = Skin(f"bandit/{look}")
    main = ["#4A3A30", "#3A3E3A", "#5A3230", "#3E3646"][look]
    outfit(skin, main, "#8A8A8A", "#2A1E16", "#6A5A48", gloves=True, collar=look % 2 == 0, trousers="#2E2A28")
    face(skin, skin.random.choice(SKIN_TONES), skin.random.choice(["#2A1E16", "#4A3020", "#6A6A6A"]), look % 2, "#2A2A2A", 0)
    # Lenço no rosto e capuz.
    skin.fill("head", ["#8A2A2A", "#2E2E36", "#6A5A2E", "#2A4A3A"][look], (5, 8), over=True, sides=("front", "right", "left", "back"))
    skin.fill("head", main, (0, 5), over=True, sides=("up", "back", "right", "left"))
    skin.fill("head", main, (0, 2), over=True, sides=("front",))
    skin.dot("head", "right", 3, 3, "#1A1210", True, 2, 1)
    return skin


# Aventureiros: (roupa, detalhe, couro, tom da pele, cabelo, corte, olhos, barba, o que veste por cima[, cor]).
HEROES = {
    "nilo": ("#6A8A5A", "#C8B878", "#5A4028", 1, "#8A5A30", 0, "#4A7A3E", 0, ""), "pipa": ("#C8A030", "#4A6AA0", "#4A3A5A", 2, "#D85A30", 3, "#3A8A9A", 0, "robe"),
    "tomas": ("#5A7A94", "#DCE4EA", "#4A3626", 0, "#D8C48A", 1, "#5A8AC0", 0, "hood"), "jade": ("#2AA08A", "#F0D060", "#7A4A2A", 4, "#1E1814", 3, "#2AC0A0", 0, "cape"),
    "orlo": ("#5A4A80", "#E0D8F0", "#3A2E4A", 1, "#5A4A40", 2, "#8A6AC0", 1, "robe"), "bruna": ("#8A5A34", "#C87A4A", "#4A3020", 3, "#6A3A20", 3, "#6A4A2A", 0, "armor"),
    "kasim": ("#A0502A", "#F0C050", "#5A3018", 5, "#14100E", 1, "#3A2A1A", 2, "hood"), "helga": ("#3E5A7A", "#C0D0DC", "#5A3E28", 0, "#E0A840", 3, "#4A8AC0", 0, "armor"),
    "lena": ("#3A2E5A", "#B48CFF", "#2A2238", 1, "#C8C0D8", 3, "#A06AE0", 0, "robe"), "dario": ("#D8D0B8", "#E0A030", "#7A4A24", 4, "#3A2416", 2, "#4A3A20", 1, "cape"),
    "yrsa": ("#5A5E60", "#A8B0B4", "#3A2E24", 0, "#9A9EA4", 3, "#7A9AB0", 0, "hood"), "magnus": ("#4A5A6A", "#D8B050", "#3E2E20", 1, "#C8C8C8", 0, "#5A7A9A", 3, "armor"),
    "sibila": ("#3E1E3A", "#C04A8A", "#241624", 2, "#1A1018", 3, "#C04A8A", 0, "cape"), "rufo": ("#3A5A60", "#F0D040", "#5A3A20", 1, "#C04A20", 1, "#E0B030", 3, "robe"),
    "safira": ("#B83A20", "#FFC050", "#5A2A18", 5, "#2A1410", 3, "#FF9A30", 0, "robe"), "edgar": ("#22222C", "#8A8AA0", "#18161C", 0, "#1A1A22", 2, "#6A6A80", 1, "cape"),
    "freya": ("#C8E4F4", "#4A90C8", "#5A7A9A", 0, "#F0F4F8", 3, "#4AB0F0", 0, "robe"), "otto": ("#B06A3A", "#FFE060", "#4A2E1A", 2, "#7A3A1A", 0, "#F0C030", 3, "armor"),
    "zaira": ("#F0E8D0", "#F0B030", "#A06A2A", 5, "#241610", 3, "#F0C040", 0, "crown"), "vesper": ("#141220", "#A340F0", "#0E0C16", 0, "#E8E4F0", 2, "#C080FF", 0, "hood"),
}
OUTLAWS = {
    "dedoleve": ("#6A6A3A", "#C8A050", "#3A2A1A", 1, "#7A4A20", 1, "#3A3A2A", 1, "scarf"), "cortavento": ("#A8C4D4", "#3A6A8A", "#2E3E4A", 0, "#D0DCE4", 3, "#5AC0F0", 0, "cape"),
    "escorpiao": ("#7A2A1A", "#F08030", "#2E1410", 4, "#1A100C", 3, "#F08030", 0, "scarf"), "coveiro": ("#3A3A34", "#7A8A6A", "#24221E", 0, "#5A5A54", 0, "#A0D080", 2, "hood"),
    "curtocircuito": ("#3A3A5A", "#FFE23C", "#5A3A1E", 2, "#E0E060", 3, "#FFE23C", 0, "robe"), "avalanche": ("#7A8A94", "#E8F0F4", "#4A3A2E", 0, "#B8B0A0", 0, "#6AB0E0", 3, "armor"),
    "miragem": ("#D8B878", "#B83A20", "#6A4020", 4, "#1A0E0A", 3, "#F0A030", 0, "veil"), "marionete": ("#4A1E4A", "#E8E0F0", "#1E121E", 0, "#0E0C10", 2, "#E040C0", 1, "robe"),
    "martelo": ("#5A4438", "#C87048", "#2E2018", 3, "#3A2A20", 0, "#D07030", 3, "armor"), "incendio": ("#2A1410", "#FF7A1E", "#1A0C08", 5, "#FF9A30", 2, "#FFC040", 2, "robe"),
    "viuva": ("#F0F4F8", "#8AB0C8", "#C8D4DC", 0, "#FFFFFF", 3, "#90E0FF", 0, "veil"), "ninguem": ("#0C0C10", "#4A4A54", "#08080A", 0, "#0C0C10", 2, "#F0F0F0", 0, "blank"),
}


def named(name, row):
    """Um aventureiro ou procurado: a roupa e o rosto são só dele."""
    main, accent, leather, tone, hair, style, eyes, beard, over = row
    skin = Skin("named/" + name)
    outfit(skin, main, accent, leather, shade(leather, 26), robe=over in ("robe", "veil"), collar=over == "cape", gloves=over not in ("robe", "veil"))
    face(skin, SKIN_TONES[min(tone, len(SKIN_TONES) - 1)], hair, style, eyes, beard)
    if over == "armor":
        armor(skin, shade(accent, -30), accent, main)
    elif over == "hood":
        hood(skin, shade(main, -22))
    elif over in ("cape", "crown"):
        cape(skin, main if over == "cape" else accent, accent)
        if over == "crown":
            crown(skin, "#F0C850", accent)
    elif over in ("scarf", "veil"):
        skin.fill("head", accent if over == "scarf" else main, (5, 8), over=True, sides=("front", "right", "left", "back"))
        if over == "veil":
            skin.fill("head", main, (0, 8), over=True, sides=("up", "back", "right", "left"))
            skin.fill("head", accent, (0, 1), over=True, sides=("front",))
    elif over == "blank":
        # Um rosto que não está lá: só o vazio do capuz e dois pontos de luz.
        hood(skin, main)
        skin.fill("head", "#050507", (0, 8), sides=("front",), rough=0)
        skin.dot("head", "front", 2, 4, eyes)
        skin.dot("head", "front", 5, 4, eyes)
    return skin


def hunter(number):
    row = (("#4A2A22", "#8A8A8A", "#241612", 1, "#3A2A1E", 1, "#3A3A3A", 2, "scarf"), ("#2E3A2E", "#A08A50", "#2A2018", 3, "#1E1612", 0, "#4A4A2A", 0, "hood"),
           ("#3A3444", "#B0482A", "#1E1A22", 0, "#8A4A2A", 3, "#5A5A6A", 0, "armor"))[number]
    return named(f"hunter_{number}", row)


def accessories():
    """Tecido, metal, couro e pelo em tons claros de cinza. O jogo pinta cada acessório com a cor de quem o usa."""
    image = Image.new("RGBA", (128, 128))
    noise = random.Random("accessories")
    for x in range(64):
        fold = noise.randint(-7, 7)
        for y in range(64):
            for (u, v), light in (((0, 0), 226 + fold + (5 if (x + y) % 2 else -5) + noise.randint(-5, 5)),
                                  ((64, 0), 232 + (18 if (x + y) % 11 == 0 else 0) - (14 if y % 8 == 7 else 0) + noise.randint(-5, 5)),
                                  ((0, 64), 218 + noise.randint(-18, 12)),
                                  ((64, 64), 214 + (26 if (x + y // 3) % 3 == 0 else -14) + noise.randint(-14, 14))):
                light = max(0, min(255, light))
                image.putpixel((u + x, v + y), (light, light, light, 255))
    save_image(image, "textures/entity/people/accessories.png")


def carriage():
    wood = Material("carriage_wood", ramp("#3A1E16", "#4E281C", "#6A3624", "#82462E", "#9A5838"), "wood")
    dark = Material("carriage_dark", ramp("#1E1612", "#2A1E18", "#382A20", "#483628", "#5A4634"), "wood")
    gold = Material("carriage_gold", ramp("#7A5418", "#A87820", "#D0A038", "#ECC860", "#FFF0A8"))
    iron = Material("carriage_iron", ramp("#2A2C32", "#3C4048", "#565C66", "#747C88", "#98A2AE"))
    cloth = Material("carriage_cloth", ramp("#1E3460", "#28447C", "#345698", "#4A70B4", "#6A90CC"), "cloth")
    glass = Material("carriage_glass", ramp("#4A6A84", "#6A90AC", "#90B8D0", "#B4D8E8", "#E0F4FC"), "crystal")
    lamp = Material("carriage_lamp", ramp("#C07820", "#E8A838", "#FFD060", "#FFE890", "#FFFFD8"), "glow", glow=True)
    model = Model()
    # A frente olha para -z e a porta fica do lado direito de quem dirige.
    body = "body"
    model.box((-13, 12, -14), (13, 14, 16), dark, bone=body)
    model.box((-13, 14, -14), (-11, 40, 16), wood, bone=body)
    for z0, z1 in ((-14, -6), (8, 16)):
        model.box((11, 14, z0), (13, 40, z1), wood, bone=body)
    model.box((11, 36, -6), (13, 40, 8), wood, bone=body)
    model.box((-11, 14, -14), (11, 40, -12), wood, bone=body)
    model.box((-11, 14, 14), (11, 40, 16), wood, bone=body)
    model.box((-13.5, 26, -11), (-13, 35, -1), glass, bone=body)
    model.box((-13.5, 26, 3), (-13, 35, 13), glass, bone=body)
    model.box((-7, 27, 15.9), (7, 36, 16.4), glass, bone=body)
    model.box((-7, 27, -14.4), (7, 36, -13.9), glass, bone=body)
    model.box((-14.5, 40, -16), (14.5, 42, 18), dark, bone=body)
    model.box((-12, 42, -13), (12, 44, 15), cloth, bone=body)
    model.box((-8, 44, -9), (8, 45, 11), cloth, bone=body)
    for x in (-14.4, 13.4):
        model.box((x, 14, -14.4), (x + 1, 40, -13.4), gold, bone=body)
        model.box((x, 14, 15.4), (x + 1, 40, 16.4), gold, bone=body)
        model.box((x, 39.4, -14), (x + 1, 40.4, 16), gold, bone=body)
        model.box((x, 21.5, 8 if x > 0 else -14), (x + 1, 22.5, 16), gold, bone=body)
    # Bancos por dentro e a boleia do cocheiro.
    model.box((-10, 14, 8), (10, 21, 14), cloth, bone=body)
    model.box((-10, 14, -12), (10, 21, -7), cloth, bone=body)
    model.box((-11, 14, -28), (11, 16, -14), dark, bone=body)
    model.box((-10, 16, -20), (10, 23, -14), cloth, bone=body)
    model.box((-11, 16, -29), (11, 25, -27), wood, rotation=("x", -22.5), origin=(0, 16, -28), bone=body)
    model.box((-3, 9, -40), (-1, 11, -26), dark, bone=body)
    model.box((1, 9, -40), (3, 11, -26), dark, bone=body)
    for x in (-15.5, 13.5):
        model.box((x, 27, -17), (x + 2, 32, -15), lamp, bone=body)
        model.box((x - 0.4, 32, -17.4), (x + 2.4, 33, -14.6), gold, bone=body)
        model.box((x - 0.4, 26, -17.4), (x + 2.4, 27, -14.6), gold, bone=body)
    # Porta: gira na dobradiça de trás.
    model.box((11.4, 14, -6), (13.2, 36, 8), wood, bone="door")
    model.box((13.1, 25, -4), (13.6, 34, 6), glass, bone="door")
    model.box((13, 14, -6), (13.7, 15, 8), gold, bone="door")
    model.box((13.2, 20, -5), (14.6, 21.4, -3), gold, bone="door")
    model.box((12.5, 6, -4), (17, 7, 6), iron, bone=body)
    bones = {"root": (None, (0, 0, 0)), "body": ("root", (0, 12, 0)), "door": ("body", (12.4, 14, 8))}
    for name, z, radius in (("frontWheel", -17, 8), ("backWheel", 11, 10)):
        bones[name] = ("root", (0, radius, z))
        for side in (-1, 1):
            x = side * 15.5
            for turn in (0, 22.5, 45, -22.5):
                size = radius * 0.4142
                for low, high in ((radius - 1.6, radius), (-radius, -radius + 1.6)):
                    model.box((x - 1, radius + low, z - size), (x + 1, radius + high, z + size), dark, rotation=("x", turn), origin=(x, radius, z), bone=name)
                if turn in (0, 45, 22.5, -22.5):
                    model.box((x - 0.6, radius - 0.6, z - radius + 1), (x + 0.6, radius + 0.6, z + radius - 1), wood, rotation=("x", turn), origin=(x, radius, z), bone=name)
            for low, high in ((radius - 1.6, radius), (-radius, -radius + 1.6)):
                size = radius * 0.4142
                for turn in (0, 22.5, 45, -22.5):
                    model.box((x - 1, radius - size, z + low), (x + 1, radius + size, z + high), dark, rotation=("x", turn), origin=(x, radius, z), bone=name)
            model.box((x - 1.6, radius - 1.6, z - 1.6), (x + 1.6, radius + 1.6, z + 1.6), gold, bone=name)
        model.box((-15, radius - 1, z - 1), (15, radius + 1, z + 1), iron, bone=name)
    model.write_geo("entity/carriage", bones)

    def door(length, start, end):
        return {"animation_length": length, "loop": "hold_on_last_frame", "bones": {"door": {"rotation": {"0.0": [0, start, 0], str(length): [0, end, 0]}}}}
    save_json({"format_version": "1.8.0", "animations": {"animation.carriage.open": door(0.5, 0, 95), "animation.carriage.close": door(0.5, 95, 0),
                                                         "animation.carriage.idle": door(0.05, 0, 0)}}, "animations/carriage.animation.json")


COUNTRIES = ("nevaria", "trovalia", "solaria", "umbralia", "cindaria", "estelaria")
JOBS = ("shopkeeper", "clerk", "coachman", "guard", "smith", "farmer", "miner", "mage", "hunter", "noble", "banker", "realtor")

if __name__ == "__main__":
    for country in COUNTRIES:
        for job in JOBS:
            for look in range(4):
                person(country, job, look).save(f"{country}_{job}_{look}")
        ruler(country).save(f"{country}_ruler_0")
        for look in range(4):
            emissary(country, look).save(f"{country}_emissary_{look}")
    for look in range(4):
        bandit(look).save(f"bandit_{look}")
    for name, row in HEROES.items():
        named(name, row).save("hero_" + name)
    for name, row in OUTLAWS.items():
        named(name, row).save("outlaw_" + name)
    for number in range(3):
        hunter(number).save(f"hunter_{number}")
    accessories()
    carriage()
    print("Aparências:", len(COUNTRIES) * len(JOBS) * 4 + len(COUNTRIES) + len(HEROES) + len(OUTLAWS) + 3)
