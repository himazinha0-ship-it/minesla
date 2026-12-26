"""Os doze bosses das dungeons de missão e a arma de cada um. Não roda sozinho: quem usa é ``gerar_chefes.py``.

Todos têm os mesmos ossos dos bosses de pé, então dividem as animações deles. Medidas em pixels, de frente para -z.
"""
import math

from conteudo import BONE, DARK, GOLD, LEATHER, SILVER
from corpo_chefe import C, PUPIL, Rig, skull
from modelagem import Material, Model, ramp

RUST = Material("rust", ramp("#3a1c10", "#6a3218", "#9a4c22", "#c46c34", "#e09a5c"), "rock")
IRON = Material("old_iron", ramp("#24262c", "#3c4048", "#5a606a", "#848c98", "#b8c0cc"), "metal")
PLANK = Material("mine_wood", ramp("#3a2614", "#563a20", "#765230", "#977044", "#b89060"), "wood")
LAMP = Material("mine_lamp", ramp("#e88a18", "#ffc040", "#ffe896", "#fffbe4"), "glow", glow=True)
GOBLIN = Material("goblin_skin", ramp("#223a14", "#38581e", "#54802c", "#76a63e", "#a2cc60"), "leather")
FUR = Material("den_fur", ramp("#2c1e14", "#46301e", "#64482e", "#86664a", "#a88a6a"), "cloth")
CAP = Material("cap", ramp("#4a1230", "#7a1e48", "#aa3460", "#d25c80", "#f09cb0"), "rock")
GILL = Material("gill", ramp("#5a4a38", "#8a7458", "#b8a07c", "#dcc8a4", "#f6ecd2"), "bone")
MOSS = Material("moss", ramp("#16240e", "#263c16", "#3c5a20", "#5a7e30", "#80a648"), "cloth")
SPORE = Material("spore", ramp("#6aa020", "#a4dc40", "#d6f88c", "#f8ffdc"), "glow", glow=True)
HOOD = Material("execution_cloth", ramp("#0e0c10", "#1c181e", "#2e2830", "#463e48", "#645a66"), "cloth")
FLESH = Material("dead_flesh", ramp("#4a4038", "#6c6054", "#8e8272", "#b0a492", "#cec4b4"), "leather")
GORE = Material("neck_fire", ramp("#0f6a8a", "#30b4dc", "#90e8ff", "#e8fcff"), "glow", glow=True)
FROST = Material("frost_plate", ramp("#1c3450", "#30587c", "#4e84ac", "#80b4d4", "#c0e2f2"), "metal")
ICE = Material("frost_ice", ramp("#3a90c8", "#70c4ec", "#b0e6fc", "#f0fcff"), "crystal")
ICE_GLOW = Material("frost_glow", ramp("#40b0f0", "#88dcff", "#d0f6ff", "#ffffff"), "glow", glow=True)
CHITIN = Material("chitin", ramp("#120a10", "#24121c", "#3c1c2a", "#5c2c3c", "#824658"), "metal")
SILK = Material("silk", ramp("#6e6474", "#9c92a2", "#c8c0cc", "#e8e2ea", "#ffffff"), "cloth")
VENOM = Material("venom", ramp("#c01038", "#f83c5c", "#ff98a4", "#fff0f0"), "glow", glow=True)
STEEL = Material("general_steel", ramp("#20242e", "#363e4c", "#566074", "#808ca2", "#b6c2d4"), "metal")
BANNER = Material("banner", ramp("#3a0c10", "#64141a", "#921f24", "#bc3a36", "#dc6a5a"), "cloth")
VISOR = Material("visor", ramp("#d83a10", "#ff7a30", "#ffc080", "#fff2dc"), "glow", glow=True)
SCALE = Material("abyss_scale", ramp("#08242c", "#0f3e48", "#1c5e68", "#368890", "#68b8b8"), "rock")
CORAL = Material("coral", ramp("#7a2c3c", "#ac4450", "#d86c68", "#f49c8c", "#ffd0bc"), "bone")
TIDE = Material("tide", ramp("#1088b8", "#30c8e8", "#94f0fc", "#f0ffff"), "glow", glow=True)
STORM = Material("storm_plate", ramp("#141a34", "#24305a", "#3c4e86", "#6478b4", "#9cb0e0"), "metal")
FEATHER = Material("feather", ramp("#5a6684", "#8490ae", "#b0bad2", "#d8deec", "#ffffff"), "cloth")
BOLT = Material("bolt", ramp("#e8b010", "#ffe040", "#fff6a0", "#ffffff"), "glow", glow=True)
VELVET = Material("velvet", ramp("#12060a", "#260a12", "#42101e", "#641a2c", "#8c2c40"), "cloth")
PALE = Material("pale_skin", ramp("#7c7284", "#a498a8", "#c8bec8", "#e6dfe4", "#faf6f8"), "bone")
BLOOD = Material("blood", ramp("#a00820", "#e02038", "#ff6c70", "#ffe0dc"), "glow", glow=True)
BRASS = Material("brass", ramp("#4a3010", "#76501c", "#a6782e", "#d2a450", "#f4d68c"), "metal")
PORCELAIN = Material("porcelain", ramp("#8a8478", "#b8b2a4", "#dcd8cc", "#f4f2ea", "#ffffff"), "bone")
TIME = Material("time", ramp("#18a090", "#48e0c4", "#a8fce8", "#f4fffc"), "glow", glow=True)
NIGHT = Material("eclipse_plate", ramp("#08060c", "#141020", "#241c36", "#3c3052", "#5e4e78"), "metal")
CORONA = Material("corona", ramp("#e86010", "#ffa82c", "#ffe08c", "#fffdf0"), "glow", glow=True)
WHITE = Material("seraph_cloth", ramp("#6c6478", "#9c94a8", "#c8c2d0", "#ebe7f0", "#ffffff"), "cloth")


# Armas. Empunhadura perto de y = 2, ponta para cima.

def foremans_pick():
    m = Model()
    m.center(C, -14, C, 2, 34, 2, PLANK)
    for y in (-14.6, -5, 6):
        m.center(C, y, C, 2.8, 1.8, 2.8, IRON)
    m.center(C, 17, C, 5, 5.6, 4.4, IRON).center(C, 18.6, C, 5.6, 2, 5, RUST)
    # As duas pontas curvam para baixo.
    m.mirror_x((C - 8.6, 17.6, C - 1.4), (C - 2, 21.4, C + 1.4), RUST, ("z", 22.5))
    m.mirror_x((C - 13.4, 13.8, C - 1), (C - 7.4, 16.8, C + 1), RUST, ("z", 45))
    m.mirror_x((C - 14.8, 9.8, C - 0.6), (C - 12.2, 12.8, C + 0.6), SILVER, ("z", 45))
    # O lampião que ele nunca apagou.
    m.center(C, 10.4, C - 3.4, 0.8, 3.4, 0.8, IRON).center(C, 7, C - 3.4, 3, 3.6, 3, IRON).center(C, 7.6, C - 3.4, 2.2, 2.4, 3.4, LAMP)
    return m, dict(scale=1.3, first=0.5, grip=-4)


def royal_club():
    m = Model()
    m.center(C, -10, C, 2.2, 18, 2.2, PLANK).center(C, -11, C, 3.4, 2, 3.4, GOLD).center(C, 1, C, 3.2, 3, 3.2, FUR)
    for i, wide in enumerate((4.6, 6.4, 8, 8.8, 7.4)):
        m.center(C + (0.4 if i % 2 else -0.4), 7 + i * 3.6, C, wide, 3.9, wide * 0.92, PLANK)
    m.center(C, 14.6, C, 9.8, 1.8, 9.4, IRON).center(C, 20, C, 9.4, 1.8, 9, IRON)
    # Dentes e a coroa roubada enfiada no topo.
    for x, y in ((-5, 11), (5, 12.4), (-5.4, 17.6), (5.4, 18)):
        m.center(C + x, y, C, 2.8, 1.6, 1.6, BONE, ("z", 22.5 if x > 0 else -22.5))
    for z, y in ((-5, 12), (5, 11.4), (-5.2, 18), (5.2, 17.4)):
        m.center(C, y, C + z, 1.6, 1.6, 2.8, BONE)
    m.center(C, 24, C, 9, 1.8, 9, GOLD)
    for x, z in ((-3.8, -3.8), (3.8, -3.8), (-3.8, 3.8), (3.8, 3.8), (0, -4), (0, 4)):
        m.center(C + x, 25.6, C + z, 1.4, 2.6, 1.4, GOLD)
    return m, dict(scale=1.2, first=0.5, grip=-3)


def spore_sickle():
    m = Model()
    m.center(C, -14, C, 1.8, 34, 1.8, PLANK)
    for y, w in ((-10, 3), (0, 2.8), (9, 3.2)):
        m.center(C + 0.6, y, C, w, 2, w, MOSS)
    m.center(C, 18, C, 4.4, 4.4, 4.4, GILL).center(C, 21, C, 8, 2.6, 8, CAP).center(C, 23.4, C, 5.4, 1.6, 5.4, CAP)
    for x, z in ((-2.6, -4.1), (2.4, -4.1), (-2, 4.1), (2.8, 4.1)):
        m.center(C + x, 21.6, C + z, 1.4, 1.4, 0.5, GILL)
    # A lâmina é uma lamela dura, com esporos no fio.
    for x, y, long, tall, angle in ((-6.6, 17.6, 7, 3.6, 0), (-12, 16, 6, 3.2, 22.5), (-15.8, 12.4, 5, 2.6, 45), (-17.4, 8.4, 4, 1.8, 45)):
        m.center(C + x + 1, y, C, long, tall, 1.1, GILL, ("z", angle) if angle else None)
        m.center(C + x + 1, y - 0.8, C, long, 1.2, 0.6, SPORE, ("z", angle) if angle else None, (C + x + 1, y + tall / 2, C) if angle else None)
    m.center(C + 3.4, 14.4, C, 2.4, 1.4, 2.4, CAP).center(C + 3.4, 12.6, C, 1, 2, 1, GILL)
    return m, dict(scale=1.2, first=0.5, grip=-3)


def last_sentence():
    m = Model()
    m.center(C, -14, C, 2, 40, 2, DARK)
    for y in (-15, -4, 7):
        m.center(C, y, C, 3, 2, 3, IRON)
    m.center(C, 14, C, 4, 12, 3.4, IRON).center(C, 26, C, 1.6, 3.4, 1.6, IRON)
    # Um machado de um lado só, largo como uma porta.
    for i, (x, low, tall) in enumerate(((-4, 14, 11), (-7.6, 12.4, 14), (-11, 10.4, 17.6))):
        m.center(C + x, low, C, 4, tall, 2.2 - i * 0.5, IRON)
    m.center(C - 13.4, 9.6, C, 1.4, 19.4, 0.8, SILVER)
    m.center(C - 7.4, 17, C, 3, 5, 2.8, HOOD).center(C - 7.4, 18.2, C, 1.4, 2.6, 3.2, GORE)
    m.center(C + 3.6, 18, C, 4, 3, 2, IRON).center(C + 6, 18.6, C, 2, 1.6, 1.2, IRON)
    m.center(C, 10.6, C - 1.9, 1, 3, 0.8, GORE)
    return m, dict(scale=1.35, first=0.45, grip=-5)


def everfrost():
    m = Model()
    m.center(C, -11, C, 2, 12, 2, LEATHER).center(C, -13, C, 3.4, 2.6, 3.4, FROST).center(C, -12.4, C, 1.6, 1.6, 3.8, ICE_GLOW, ("z", 45))
    m.center(C, 0.6, C, 13, 2.4, 3.4, FROST)
    m.mirror_x((C - 9.4, 1.4, C - 1.2), (C - 5.6, 4.4, C + 1.2), ICE, ("z", 22.5))
    m.center(C, 0.4, C, 3, 3, 4.2, ICE_GLOW, ("z", 45))
    m.center(C, 3, C, 5.8, 21, 1.8, ICE).center(C, 3, C, 1.4, 22, 2.4, ICE_GLOW)
    for i in range(5):
        side = -1 if i % 2 else 1
        m.center(C + side * 3.2, 5 + i * 3.8, C, 2.4, 3.6, 1.3, ICE, ("z", 22.5 * -side))
    m.center(C, 23.2, C, 4.2, 4.2, 1.6, ICE, ("z", 45)).center(C, 26.4, C, 1.6, 3.4, 1.2, ICE)
    return m, dict(scale=1.4, first=0.5, grip=-5)


def widow_fang():
    m = Model()
    m.center(C, -4, C, 1.7, 7, 1.7, CHITIN).center(C, -5.4, C, 2.6, 2, 2.6, VENOM, ("z", 45))
    for y in (-3, -1, 1):
        m.center(C, y, C, 2.1, 0.8, 2.1, SILK)
    m.center(C, 3, C, 5, 2, 2.6, CHITIN).center(C, 3.2, C, 1.6, 1.6, 3.2, VENOM, ("z", 45))
    # Pernas de aranha no lugar da guarda.
    for y, angle in ((4, 22.5), (2.4, -22.5)):
        m.mirror_x((C - 6, y, C - 0.5), (C - 2, y + 1, C + 0.5), CHITIN, ("z", angle))
    for i in range(6):
        x, wide = 0.09 * i * i, 2.8 - i * 0.4
        m.center(C + x, 5 + i * 2.2, C, wide, 2.6, wide * 0.6, CHITIN, ("z", -22.5) if i > 3 else None)
        m.center(C + x - wide * 0.4, 5.2 + i * 2.2, C, 0.5, 2, wide * 0.7, VENOM)
    return m, dict(scale=0.95, first=0.72, grip=0)


def warbanner():
    m = Model()
    m.center(C, -16, C, 1.7, 42, 1.7, DARK)
    for y in (-16, -6, 4, 14):
        m.center(C, y, C, 2.8, 1.6, 2.8, GOLD)
    # Lâmina de alabarda, e a bandeira rasgada do lado oposto.
    m.center(C - 3.6, 17, C, 5.4, 7, 1.2, STEEL).center(C - 6.6, 15.4, C, 1.8, 10.6, 0.8, SILVER)
    m.center(C, 23, C, 3, 3, 2.4, STEEL).center(C, 25.6, C, 2.2, 5, 1, SILVER).center(C, 30, C, 1.6, 1.6, 0.8, SILVER, ("z", 45))
    m.center(C + 4.8, 21.6, C, 8, 0.9, 0.9, GOLD)
    for i, tall in enumerate((14, 11, 13, 8)):
        m.center(C + 2.2 + i * 1.9, 21.4 - tall, C, 1.9, tall, 0.5, BANNER)
    m.center(C + 4.6, 14.4, C, 3, 3, 0.9, GOLD, ("z", 45))
    return m, dict(scale=1.3, first=0.52, grip=-4)


def tide_trident():
    m = Model()
    m.center(C, -16, C, 1.7, 34, 1.7, SCALE)
    for y in (-16, -7, 2, 11):
        m.center(C, y, C, 2.7, 1.5, 2.7, CORAL)
    m.center(C, 17, C, 12, 2.2, 2, SCALE).center(C, 16.6, C, 3, 3, 3, TIDE, ("z", 45))
    m.center(C, 19, C, 1.6, 9, 1.4, CORAL).center(C, 27.4, C, 1.5, 1.5, 0.9, TIDE, ("z", 45))
    m.mirror_x((C - 6.6, 18.4, C - 0.8), (C - 4.8, 25, C + 0.8), CORAL)
    m.mirror_x((C - 7.8, 21.6, C - 0.5), (C - 6, 24, C + 0.5), CORAL, ("z", 45))
    m.mirror_x((C - 6.4, 24.4, C - 0.4), (C - 5, 25.8, C + 0.4), TIDE, ("z", 45))
    m.center(C + 1.6, 8, C, 2, 2.6, 1.2, CORAL, ("z", 22.5)).center(C - 1.4, -2, C, 1.8, 2.2, 1.2, CORAL, ("z", -22.5))
    return m, dict(scale=1.25, first=0.58, grip=-2)


def skybreaker():
    m = Model()
    m.center(C, -14, C, 2, 28, 2, DARK)
    for y in (-15, -7, 1, 9):
        m.center(C, y, C, 3, 1.6, 3, GOLD)
    m.box((C - 8, 14, C - 4.2), (C + 8, 23, C + 4.2), STORM)
    m.box((C - 10, 13, C - 5), (C - 7.4, 24, C + 5), GOLD).box((C + 7.4, 13, C - 5), (C + 10, 24, C + 5), GOLD)
    for z in (-4.5, 4.5):
        m.center(C - 1.4, 18.4, C + z, 1.8, 5, 0.7, BOLT, ("z", -22.5)).center(C + 1.2, 14.6, C + z, 1.8, 5, 0.7, BOLT, ("z", -22.5))
    m.center(C, 23, C, 4, 3, 4, GOLD).center(C, 25.6, C, 2, 3.4, 2, BOLT, ("z", 45))
    # Asas pequenas de cada lado do cabo.
    for i in range(3):
        m.mirror_x((C - 8 + i * 1.2, 11 - i * 1.8, C - 0.4), (C - 1.4, 12.4 - i * 1.8, C + 0.4), FEATHER, ("z", -22.5))
    return m, dict(scale=1.4, first=0.44, grip=-5)


def crimson_rapier():
    m = Model()
    m.center(C, -5, C, 1.5, 8, 1.5, VELVET).center(C, -6.8, C, 2.6, 2.2, 2.6, GOLD).center(C, -6.4, C, 1.3, 1.3, 3, BLOOD, ("z", 45))
    # Guarda em gaiola, com uma rosa.
    m.center(C, 3, C, 7, 1.2, 5, GOLD).center(C, 3.8, C, 4.4, 1.4, 4.4, GOLD)
    m.box((C + 2.8, -4, C - 0.5), (C + 3.8, 3.4, C + 0.5), GOLD).box((C + 0.6, -5, C - 0.5), (C + 3.4, -4, C + 0.5), GOLD)
    m.center(C - 2.6, 3.6, C - 2.6, 2.2, 2.2, 1.2, BLOOD, ("z", 45)).center(C - 2.6, 3.9, C - 3, 1.2, 1.2, 1, VELVET)
    m.center(C, 5, C, 1.5, 17, 0.9, SILVER).center(C, 5, C, 0.6, 18, 1.2, BLOOD).center(C, 22, C, 0.9, 5, 0.7, SILVER)
    return m, dict(scale=1.15, first=0.66, grip=0)


def minute_hand():
    m = Model()
    m.center(C, -13, C, 1.7, 15, 1.7, BRASS).center(C, -15, C, 4, 2.6, 2, BRASS).center(C, -14.6, C, 1.8, 1.8, 2.6, TIME, ("z", 45))
    # O eixo do relógio é a guarda: engrenagem dentada.
    m.center(C, 2.6, C, 7.6, 7.6, 2, BRASS).center(C, 2.6, C, 7.6, 7.6, 1.9, BRASS, ("z", 45))
    m.center(C, 4.6, C, 3.6, 3.6, 3, TIME, ("z", 45))
    for i in range(8):
        a = i * math.tau / 8 + math.tau / 16
        m.center(C + math.cos(a) * 5.2, 6.4 + math.sin(a) * 5.2 - 0.9, C, 1.8, 1.8, 1.5, BRASS)
    m.center(C, 11, C, 2.6, 11, 1.3, DARK).center(C, 12, C, 0.8, 11, 1.7, TIME)
    m.center(C, 19.6, C, 4.8, 4.8, 1.2, DARK, ("z", 45)).center(C, 20.8, C, 2.2, 2.2, 1.7, TIME, ("z", 45))
    m.center(C, 24.4, C, 1.8, 5.4, 1, DARK).center(C, 29.4, C, 1.2, 1.2, 0.8, DARK, ("z", 45))
    return m, dict(scale=1.35, first=0.56, grip=-4)


def eclipse_blade():
    m = Model()
    m.center(C, -10, C, 1.8, 11, 1.8, WHITE).center(C, -12, C, 3, 2.4, 3, GOLD).center(C, -11.6, C, 1.4, 1.4, 3.4, CORONA, ("z", 45))
    # A guarda é o sol coberto: disco escuro e coroa de fogo.
    m.center(C, 1, C, 6.6, 6.6, 1.6, CORONA, ("z", 45)).center(C, 1, C, 6.6, 6.6, 1.5, CORONA).center(C, 1.8, C, 5, 5, 2.6, PUPIL)
    m.mirror_x((C - 9.6, 3.4, C - 0.8), (C - 3.4, 5.2, C + 0.8), GOLD, ("z", -22.5))
    for i in range(3):
        m.mirror_x((C - 10 + i * 1.6, 5.6 + i * 1.5, C - 0.4), (C - 3.4, 6.8 + i * 1.5, C + 0.4), WHITE, ("z", -22.5))
    m.center(C, 8, C, 4.4, 17, 1.4, NIGHT).center(C, 8, C, 1.2, 18, 1.9, CORONA)
    m.mirror_x((C - 2.9, 9, C - 0.4), (C - 2.1, 24, C + 0.4), CORONA)
    m.center(C, 24, C, 3.2, 3.2, 1.2, NIGHT, ("z", 45)).center(C, 26.6, C, 1.4, 3, 0.9, CORONA)
    return m, dict(scale=1.4, first=0.54, grip=-3)


WEAPONS = {f.__name__: f for f in (foremans_pick, royal_club, spore_sickle, last_sentence, everfrost, widow_fang, warbanner, tide_trident,
                                   skybreaker, crimson_rapier, minute_hand, eclipse_blade)}


# Bosses

def rusted_foreman():
    r = Rig(leg=18, torso=22, shoulder=14, arm=26, hip=6)
    top = r.top
    r.limb(6, 8, 19, 7, LEATHER, "Leg")
    r.limb(6, 0, 9, 7.6, LEATHER, "Shin")
    r.both((-10.6, 0, -7), (-1.6, 4, 4.6), IRON, "Shin")
    r.on("body", 0, 16, 0, 19, 5, 13, LEATHER).on("body", 0, 17, -6.8, 5, 3.6, 1.2, IRON)
    # Barriga de caldeira remendada, com a porta acesa.
    r.on("body", 0, 21, -1, 22, 12, 17, RUST).on("body", 0, 23, -9.8, 9, 8, 1.4, IRON).on("body", 0, 24.4, -10.4, 6, 5, 1, LAMP)
    for x in (-2, 0, 2):
        r.on("body", x, 24, -10.9, 0.8, 6, 0.7, IRON)
    r.on("body", 0, 33, 0, 24, 6, 15, RUST).on("body", 0, 31.6, 0, 23, 1.6, 17.6, IRON)
    for x, z in ((-9, -9.4), (9, -9.4), (-9, 7.2), (9, 7.2)):
        r.on("body", x, 27, z, 2, 2, 1.2, IRON)
    r.on("body", -7, 34, 8, 5, 15, 5, IRON).on("body", -7, 48.6, 8, 6.4, 2, 6.4, RUST)
    r.on("body", 6, 30, 9.4, 9, 10, 5, PLANK).on("body", 6, 39.4, 9.4, 7, 3, 4, IRON)
    r.both((-21, top - 6, -5.6), (-10, top + 1, 5.6), RUST, "Arm")
    r.both((-20, top + 0.6, -4), (-12.6, top + 3, 4), IRON, "Arm")
    r.limb(14.6, r.elbow - 1, r.arm_top, 6, LEATHER, "Arm")
    r.limb(14.6, r.hand + 1, r.elbow + 1, 8.4, RUST, "Fore")
    r.limb(14.6, r.hand + 3, r.hand + 5, 9.6, IRON, "Fore")
    r.limb(14.6, r.hand - 4, r.hand + 2, 7, IRON, "Hand")
    # Capacete com lampião, barba de limalha.
    r.on("head", 0, top, -1, 10, 9, 10, FLESH).on("head", 0, top - 5, -4.6, 9, 9, 4, RUST).on("head", 0, top - 8, -5, 5, 4, 3, RUST)
    r.pair((-3.8, top + 4.6, -6.6), (-1.4, top + 6.6, -5.8), LAMP, "head")
    r.on("head", 0, top + 2, -6.8, 2.6, 3, 2, FLESH)
    r.on("head", 0, top + 7.6, -1, 13.6, 1.6, 14.6, IRON).on("head", 0, top + 9, -0.6, 11, 4.4, 11, IRON).on("head", 0, top + 13, -0.6, 3, 1.6, 9, RUST)
    r.on("head", 0, top + 9.4, -7, 4.6, 4.6, 2.6, IRON).on("head", 0, top + 10.2, -8.4, 3, 3, 1, LAMP)
    return r


def goblin_king():
    r = Rig(leg=11, torso=18, shoulder=13, arm=24, hip=6)
    top = r.top
    r.limb(6, 5, 12, 7, GOBLIN, "Leg")
    r.limb(6, 0, 6, 6.4, GOBLIN, "Shin")
    r.both((-10.4, 0, -8), (-1.8, 3, 3.4), GOBLIN, "Shin")
    # Pança enorme e um manto de peles.
    r.on("body", 0, 9, -1, 22, 9, 18, GOBLIN).on("body", 0, 16, -1.4, 24, 8, 20, GOBLIN).on("body", 0, 13, -11.8, 3, 3, 1, PUPIL)
    r.on("body", 0, 8, 0, 23.4, 3, 19.4, LEATHER).on("body", 0, 7, -10.6, 6, 5, 1.4, GOLD).on("body", 0, 3, -9.4, 9, 6, 1.2, BANNER)
    r.on("body", 0, 23, 0, 22, 6, 15, GOBLIN).on("body", 0, 26, 2, 27, 5, 16, FUR)
    for i, x in enumerate((-8, -4, 0, 4, 8)):
        r.on("body", x, 21.6 - 2 * (2 - abs(i - 2)), -9.6 - (2 - abs(i - 2)) * 0.8, 2.4, 3, 1.4, BONE if i % 2 else GOLD)
    r.both((-21, top - 6, -5), (-9, top + 1.6, 6), FUR, "Arm")
    r.limb(14, r.elbow, r.arm_top, 6, GOBLIN, "Arm")
    r.limb(14, r.hand, r.elbow + 1, 7, GOBLIN, "Fore")
    r.limb(14, r.hand + 3, r.hand + 6, 8.2, GOLD, "Fore")
    r.limb(14, r.hand - 4, r.hand + 1, 6.4, GOBLIN, "Hand")
    # Cabeçorra com orelhas longas e coroa torta.
    r.on("head", 0, top - 2, -3, 16, 12, 13, GOBLIN).on("head", 0, top - 4, -5, 13, 4, 11, GOBLIN)
    r.on("head", 0, top + 2, -11, 4, 5, 6, GOBLIN).on("head", 0, top + 1.4, -13, 5, 3, 3, GOBLIN)
    r.pair((-6.4, top + 4.4, -10), (-2.6, top + 7, -9), LAMP, "head")
    r.pair((-5, top + 4.8, -10.4), (-4, top + 6.6, -9.2), PUPIL, "head")
    r.on("head", 0, top + 7.4, -9.4, 13, 2, 2, GOBLIN)
    r.pair((-5.2, top - 2.4, -11), (-3.6, top + 1.6, -9.6), BONE, "head")
    r.pair((-20, top + 3, -2), (-7.6, top + 8, 0), GOBLIN, "head", ("z", -22.5))
    r.pair((-25, top + 7.4, -1.6), (-18, top + 10, -0.4), GOBLIN, "head", ("z", -22.5))
    r.pair((-19, top + 3.6, -2.6), (-16.6, top + 6.4, 0.6), GOLD, "head")
    r.on("head", 1, top + 9.6, -2.6, 13, 3, 11, GOLD, ("z", -22.5))
    for x, z in ((-5, -7.4), (0, -7.6), (5, -7.4), (-5, 2), (5, 2)):
        r.on("head", x + 1, top + 12 - x * 0.4, z, 2, 4, 1.6, GOLD)
    r.on("head", 1, top + 10.2, -8.5, 2.2, 2.2, 1, VENOM, ("z", 45))
    for x in (-9, -4.4, 0, 4.4, 9):
        r.on("cape", x, 3 + abs(x) * 0.4, 9.4, 4.8, top - 5, 1.6, FUR)
    return r


def fungal_matron():
    r = Rig(leg=22, torso=24, shoulder=10, arm=26, hip=4)
    top = r.top
    # Saia de lamelas, como um cogumelo virado.
    for i, (y, w) in enumerate(((1, 24), (6, 21), (11, 18), (16, 14.6))):
        r.on("body", 0, y, 0, w, 5.4, w * 0.9, MOSS if i % 2 else GILL)
    for i in range(10):
        a = i * math.tau / 10
        r.on("body", math.cos(a) * 12, 0, math.sin(a) * 11, 2, 7, 2, GILL)
    r.limb(4, 0, 22, 4, GILL, "Leg")
    r.on("body", 0, 21, 0, 11, 9, 8, GILL).on("body", 0, 29, 0, 15, 10, 9.6, MOSS).on("body", 0, 30, -5, 7, 7, 1.4, GILL)
    r.on("body", 0, 32, -5.8, 3.6, 3.6, 1, SPORE, ("z", 45))
    r.on("body", 0, 39, 0, 17, 5, 11, GILL)
    for x, y, z, w in ((-7, 36, 6, 8), (6, 31, 6, 7), (-5, 26, 5.6, 6), (8, 40, 4, 7)):
        r.on("body", x, y, z + 1, w * 0.4, 2.4, w * 0.4, GILL).on("body", x, y + 2, z + 1, w, 2, w, CAP).on("body", x, y + 3.6, z + 1, w * 0.6, 1.2, w * 0.6, CAP)
    r.both((-17, top - 4, -5), (-7, top - 1, 5), CAP, "Arm")
    r.both((-15, top - 1.4, -3.4), (-9, top + 1, 3.4), CAP, "Arm")
    r.limb(10, r.elbow, r.arm_top, 4, GILL, "Arm")
    r.limb(10, r.hand, r.elbow + 1, 5, MOSS, "Fore")
    r.both((-13.4, r.hand - 3, 1), (-7, r.elbow - 2, 5), MOSS, "Fore")
    r.limb(10, r.hand - 4, r.hand + 1, 3.8, GILL, "Hand")
    # Rosto pequeno sob o chapéu gigante.
    r.on("head", 0, top, 0, 8, 9, 8, GILL)
    r.pair((-3.2, top + 3.6, -4.6), (-1, top + 5.6, -3.8), SPORE, "head")
    r.on("head", 0, top + 1.4, -4.3, 3, 0.9, 0.6, PUPIL)
    r.on("head", 0, top + 8, 0, 24, 2, 24, GILL).on("head", 0, top + 9.6, 0, 31, 4, 31, CAP).on("head", 0, top + 13.4, 0, 25, 4, 25, CAP)
    r.on("head", 0, top + 17.2, 0, 16, 3.4, 16, CAP).on("head", 0, top + 20.4, 0, 7, 1.6, 7, CAP)
    for i in range(9):
        a, d = i * 2.4, 15.4
        r.on("head", math.cos(a) * d * 0.97, top + 10.6, math.sin(a) * d * 0.97, 3, 2.4, 3, GILL)
    for x, z, w in ((-6, -8, 4), (7, -5, 5), (2, 8, 4), (-8, 5, 3), (0, -2, 3)):
        r.on("head", x, top + 17 + (3 if abs(x) < 3 else 0), z, w, 1.4, w, GILL)
    for i in range(8):
        a = i * math.tau / 8
        r.on("head", math.cos(a) * 11, top + 3 + (i % 3) * 1.4, math.sin(a) * 11, 0.8, 5.4 - (i % 3) * 1.4, 0.8, SPORE)
    for x in (-5, 0, 5):
        r.on("cape", x, 8, 8, 4.4, top - 12, 1, MOSS)
    return r


def headless_executioner():
    r = Rig(leg=24, torso=26, shoulder=16, arm=30, hip=7)
    top = r.top
    r.limb(7, 11, 25, 8.6, HOOD, "Leg")
    r.limb(7, 0, 12, 8, LEATHER, "Shin")
    r.both((-12, 0, -7.4), (-2, 4, 4.4), IRON, "Shin")
    r.on("body", 0, 21, 0, 21, 5, 13, LEATHER).on("body", 0, 20, -7, 6, 6, 1.4, IRON)
    r.on("body", 0, 6, -6.6, 12, 16, 1.2, LEATHER).on("body", 0, 6, 6.2, 14, 16, 1.2, HOOD)
    # Torso nu, costurado, com correias cruzadas.
    r.on("body", 0, 26, 0, 20, 10, 12, FLESH).on("body", 0, 35, 0, 26, 13, 15, FLESH)
    r.on("body", 0, 34, -7.9, 3, 14, 1, LEATHER, ("z", 45)).on("body", 0, 34, -8.1, 3, 14, 1, LEATHER, ("z", -45)).on("body", 0, 39, -8.6, 5, 5, 1.2, IRON, ("z", 45))
    for y in (28, 31, 34):
        r.on("body", 5, y, -7.7, 4, 0.8, 0.6, PUPIL)
    r.both((-25, top - 8, -6), (-11.6, top + 1, 6), HOOD, "Arm")
    r.both((-24, top - 3, -6.8), (-13, top, 6.8), IRON, "Arm")
    for z in (-4, 0, 4):
        r.both((-22, top + 0.6, z - 1), (-20, top + 5, z + 1), IRON, "Arm", ("z", 22.5))
    r.limb(16.6, r.elbow - 1, r.arm_top, 8, FLESH, "Arm")
    r.limb(16.6, r.hand + 1, r.elbow + 1, 8, FLESH, "Fore")
    r.limb(16.6, r.hand + 2, r.elbow - 5, 9.4, LEATHER, "Fore")
    r.limb(16.6, r.hand - 4, r.hand + 2, 7.4, LEATHER, "Hand")
    # Onde devia haver uma cabeça: gola, corte e fogo frio.
    r.on("head", 0, top - 2, 0, 13, 4, 12, HOOD).on("head", 0, top + 1.4, 0, 8, 2, 8, FLESH).on("head", 0, top + 3, 0, 6, 1, 6, GORE)
    for x, z, tall in ((0, 0, 11), (-2.4, 1, 7), (2.2, -1.2, 8), (0.8, 2.4, 5)):
        r.on("head", x, top + 3, z, 2.8, tall, 2.8, GORE)
    r.on("head", 0, top + 12, 0, 2, 4, 2, GORE, ("z", 45))
    # A cabeça vai presa ao cinto, de capuz.
    r.on("body", -12.6, 13, -3, 7, 8, 7, HOOD).on("body", -12.6, 20.6, -3, 4, 3, 4, HOOD).on("body", -12.6, 15, -6.6, 5, 3, 0.8, PUPIL)
    r.on("body", -14, 15.8, -7, 1.2, 1.4, 0.6, GORE).on("body", -11.2, 15.8, -7, 1.2, 1.4, 0.6, GORE)
    for i, x in enumerate((-8, -2.6, 2.6, 8)):
        r.on("cape", x, 6 + (i * 5) % 7, 8.4, 5, top - 10 - (i * 5) % 7, 1.2, HOOD)
    return r


def frost_knight():
    r = Rig(leg=26, torso=24, shoulder=13, arm=28, hip=5.6)
    top = r.top
    r.limb(5.6, 12, 27, 6, DARK, "Leg")
    r.both((-10.4, 14, -5), (-1.6, 25, 4.6), FROST, "Leg")
    r.limb(5.6, 0, 13, 7.6, FROST, "Shin")
    r.both((-9.8, 0, -7.6), (-1.4, 3.6, 4.4), FROST, "Shin")
    r.both((-8, 11, -6.4), (-3.2, 16, -4), ICE, "Shin", ("z", 45))
    r.on("body", 0, 24, 0, 16, 4.6, 10.4, FROST).on("body", 0, 13, -5.4, 9, 12, 1.2, WHITE).on("body", 0, 13, 5.4, 12, 12, 1.2, WHITE)
    r.on("body", 0, 28, 0, 13, 7, 9, DARK).on("body", 0, 34, 0, 21, 13, 12.6, FROST).on("body", 0, 36, -6.6, 3, 9, 1.2, ICE_GLOW)
    r.pair((-9, 37, -7), (-3, 44, -6), FROST, "body", ("z", 22.5))
    r.on("body", 0, 46, 1, 17, 4, 12, WHITE)
    # O gelo cresceu para fora da armadura.
    r.both((-20, top - 6, -6), (-9.4, top + 1, 6), FROST, "Arm")
    for x, y, z, tall in ((-18, top - 1, -3, 9), (-15, top, 2, 12), (-19.6, top - 3, 2.6, 7)):
        r.both((x - 1.6, y, z - 1.6), (x + 1.6, y + tall, z + 1.6), ICE, "Arm", ("z", 22.5))
    r.limb(13, r.elbow, r.arm_top, 5.4, DARK, "Arm")
    r.limb(13, r.hand + 1, r.elbow + 1, 7.6, FROST, "Fore")
    r.both((-19.4, r.hand + 6, -1.6), (-16.4, r.elbow + 4, 1.6), ICE, "Fore", ("z", 22.5))
    r.limb(13, r.hand - 3, r.hand + 2, 5.8, DARK, "Hand")
    # Elmo fechado, coroa de estalagmites.
    r.on("head", 0, top, 0, 10.4, 11, 10.8, FROST).on("head", 0, top + 5, -5.6, 8.4, 1.6, 0.8, ICE_GLOW).on("head", 0, top + 0.6, -5.8, 1.6, 4, 0.8, PUPIL)
    r.on("head", 0, top + 9.6, 0, 11.4, 2, 11.8, FROST)
    for x, z, tall in ((0, -5, 9), (-4.6, -4, 6), (4.6, -4, 6), (-5.2, 1, 8), (5.2, 1, 8), (0, 5, 6)):
        r.on("head", x, top + 11, z, 2.2, tall, 2.2, ICE)
    for i, x in enumerate((-8, -4, 0, 4, 8)):
        low = 5 + (i * 4) % 7
        r.on("cape", x, low, 7.4, 4.2, top - 3 - low, 1.2, WHITE).on("cape", x, low - 3, 7.4, 2, 4, 1, ICE)
    return r


def silk_weaver():
    r = Rig(leg=22, torso=20, shoulder=9, arm=22, hip=4)
    top = r.top
    # Pernas finas e um abdome de aranha atrás.
    r.limb(4, 10, 23, 4, CHITIN, "Leg")
    r.limb(4, 0, 11, 3, CHITIN, "Shin")
    r.on("body", 0, 20, 0, 12, 5, 9, CHITIN)
    r.on("body", 0, 15, 12, 18, 15, 17, CHITIN).on("body", 0, 17, 21, 13, 11, 5, CHITIN).on("body", 0, 29.4, 12, 11, 2, 12, CHITIN)
    r.on("body", 0, 30.8, 10, 4, 1, 4, VENOM, ("y", 45)).on("body", 0, 30.8, 15, 4, 1, 4, VENOM, ("y", 45)).on("body", 0, 20, 23.8, 3, 3, 1.4, SILK)
    r.on("body", 0, 25, 0, 9, 7, 6.6, PALE).on("body", 0, 31, 0, 13, 9, 8, CHITIN).on("body", 0, 33, -4.3, 5, 5, 1, VENOM, ("z", 45))
    r.on("body", 0, 39, 0, 13, 2.4, 8.4, SILK)
    # Quatro pares de pernas saem das costas, dobradas para cima e para fora.
    for i, (y, reach, z) in enumerate(((36, 15, 5), (32, 18, 7), (28, 18, 10), (24, 15, 13))):
        r.pair((-6 - reach, y + 4, z - 1.2), (-5, y + 6.4, z + 1.2), CHITIN, "body", ("z", -22.5))
        r.pair((-8 - reach, y - 14 - i, z - 0.9), (-6 - reach + 0.4, y + 11 - i, z + 0.9), CHITIN, "body", ("z", 22.5 if i < 2 else 0) if i < 2 else None)
        r.pair((-8.4 - reach, y + 9 - i, z - 1.5), (-5 - reach, y + 12 - i, z + 1.5), VENOM, "body")
    r.both((-14, top - 4, -4), (-6, top, 4), CHITIN, "Arm")
    r.limb(9, r.elbow, r.arm_top, 3.8, PALE, "Arm")
    r.limb(9, r.hand, r.elbow + 1, 4.8, CHITIN, "Fore")
    r.both((-11.6, r.hand - 3, 1.4), (-10.4, r.elbow, 6), SILK, "Fore")
    r.limb(9, r.hand - 3, r.hand + 1, 3.6, CHITIN, "Hand")
    # Oito olhos e um véu de seda.
    r.on("head", 0, top, 0, 8.4, 9.4, 8.4, PALE)
    for x, y, s in ((1.4, 4.4, 1.6), (3.2, 5.8, 1.2), (1.2, 7, 1.1), (2.8, 3, 0.9)):
        r.pair((-x - s / 2, top + y, -4.8), (-x + s / 2, top + y + s, -4), VENOM, "head")
    r.pair((-2, top - 1.6, -5), (-1, top + 1.4, -4), CHITIN, "head")
    r.on("head", 0, top + 8.4, 0.6, 10, 2.4, 10, CHITIN).on("head", 0, top - 8, 5, 11, 18, 1.4, SILK)
    r.pair((-6, top - 6, -3), (-4.8, top + 8.6, 5.4), SILK, "head")
    r.pair((-5.4, top + 9.6, -3), (-3.6, top + 17, -1.2), CHITIN, "head", ("z", 22.5))
    r.on("head", 0, top + 9.8, -4.4, 2, 5, 1.4, VENOM)
    return r


def iron_general():
    r = Rig(leg=28, torso=28, shoulder=16, arm=31, hip=7)
    top = r.top
    r.limb(7, 13, 29, 8, DARK, "Leg")
    r.both((-13, 15, -6), (-2, 28, 5.6), STEEL, "Leg")
    r.limb(7, 0, 14, 9, STEEL, "Shin")
    r.both((-12, 0, -9), (-2, 4, 5), STEEL, "Shin")
    r.both((-10.6, 11, -7), (-3.6, 17, -4.4), GOLD, "Shin")
    r.on("body", 0, 26, 0, 21, 5, 13, STEEL).on("body", 0, 26, -7, 6, 5, 1.2, GOLD)
    for x in (-7.4, 0, 7.4):
        r.on("body", x, 15, -6.6, 6.6, 12, 1.4, BANNER if x == 0 else STEEL).on("body", x, 15, 6.6, 6.6, 12, 1.4, STEEL)
    r.on("body", 0, 31, 0, 18, 8, 11, DARK).on("body", 0, 38, 0, 28, 15, 16, STEEL).on("body", 0, 52.6, 0, 20, 4, 13, STEEL)
    r.on("body", 0, 41, -8.6, 7, 7, 1.4, GOLD, ("z", 45)).on("body", 0, 42.6, -9.4, 3.6, 3.6, 1, VISOR, ("z", 45))
    for y in (32, 35):
        r.on("body", 0, y, 0, 19, 1.6, 12, GOLD)
    # Ombreiras em três camadas.
    for i in range(3):
        r.both((-28 + i * 2, top - 9 + i * 4.4, -8 + i), (-11, top - 5 + i * 4.4, 8 - i), STEEL if i != 1 else GOLD, "Arm")
    r.both((-25, top + 3.4, -1.4), (-22, top + 12, 1.4), GOLD, "Arm", ("z", 22.5))
    r.limb(16.4, r.elbow, r.arm_top, 7, DARK, "Arm")
    r.limb(16.4, r.hand + 1, r.elbow + 1, 9.6, STEEL, "Fore")
    r.limb(16.4, r.hand + 3, r.hand + 5, 10.6, GOLD, "Fore")
    r.limb(16.4, r.hand - 4, r.hand + 2, 7, DARK, "Hand")
    # Elmo de general com penacho enorme.
    r.on("head", 0, top, 0, 11.4, 12, 12, STEEL).on("head", 0, top + 5.4, -6.2, 9.4, 2, 0.9, VISOR)
    r.on("head", 0, top - 0.4, -6.4, 4, 5.4, 1, GOLD).pair((-6.6, top - 2, -6), (-4.4, top + 5, 2), GOLD, "head")
    r.on("head", 0, top + 11, 0, 12.4, 2, 13, GOLD).on("head", 0, top + 13, 1, 2.6, 4, 12, GOLD)
    for i in range(6):
        r.on("head", 0, top + 16.4 - i * i * 0.45, -5 + i * 3.4, 3.4, 8 - i * 0.4, 3.8, BANNER)
    for i, x in enumerate((-10, -5, 0, 5, 10)):
        low = 4 + (i * 3) % 6
        r.on("cape", x, low, 9.4, 5.2, top - 2 - low, 1.2, BANNER)
    r.on("cape", 0, top - 5, 9.6, 27, 4, 2.4, GOLD)
    return r


def abyssal_priest():
    r = Rig(leg=22, torso=26, shoulder=11, arm=30, hip=4)
    top = r.top
    # Túnica molhada que termina em tentáculos.
    for i in range(8):
        a = i * math.tau / 8
        side = "rightLeg" if math.cos(a) < 0 else "leftLeg"
        x, z = math.cos(a) * 7.4, math.sin(a) * 6.6
        r.on(side, x, 6, z, 4.4, 14, 4.4, SCALE).on(side, x * 1.3, 0.6, z * 1.3, 3.2, 7, 3.2, SCALE).on(side, x * 1.62, 0, z * 1.62, 2.2, 2.4, 3.6, CORAL)
    r.on("body", 0, 17, 0, 17, 8, 13, SCALE).on("body", 0, 24, 0, 14, 9, 10, SCALE).on("body", 0, 23, 0, 18, 2, 13.6, GOLD)
    r.on("body", 0, 6, -7, 6, 17, 1, WHITE).on("body", 0, 9, -7.6, 2.4, 9, 0.6, TIDE)
    r.on("body", 0, 32, 0, 19, 13, 12, SCALE).on("body", 0, 35, -6.6, 8, 7, 1.6, CORAL).on("body", 0, 36.4, -7.4, 4, 4, 1, TIDE, ("z", 45))
    for x, y in ((-7, 33), (7, 34), (-6, 41), (6.4, 40)):
        r.on("body", x, y, -6.4, 2.6, 2.6, 1.4, CORAL)
    r.both((-21, top - 5, -6), (-8, top, 6), CORAL, "Arm")
    r.both((-23, top - 1, -1), (-15, top + 8, 1), SCALE, "Arm", ("z", 22.5))
    r.both((-22, top, -0.6), (-20, top + 7, 0.6), TIDE, "Arm", ("z", 22.5))
    r.limb(11.6, r.elbow, r.arm_top, 5, SCALE, "Arm")
    r.limb(11.6, r.hand + 1, r.elbow + 1, 7, SCALE, "Fore")
    r.both((-18.4, r.hand + 3, -0.6), (-14.4, r.elbow, 6), TIDE, "Fore")
    r.limb(11.6, r.hand - 4, r.hand + 1, 5, CORAL, "Hand")
    # Cabeça de peixe das profundezas, com mitra e isca luminosa.
    r.on("head", 0, top, -1, 12, 11, 13, SCALE).on("head", 0, top - 2, -5, 12.6, 4, 8, SCALE)
    for x in (-4.6, -2.3, 0, 2.3, 4.6):
        r.on("head", x, top + 1.4, -8.6, 1, 3, 1, BONE).on("head", x + 1.1 if x < 4 else x, top - 0.4 + 2, -8.2, 0.8, 1.6, 0.8, BONE)
    r.pair((-7, top + 5, -6.4), (-3.6, top + 9, -3), TIDE, "head")
    r.pair((-6.4, top + 6.2, -7), (-4.8, top + 7.8, -5), PUPIL, "head")
    r.pair((-13, top, 0), (-6, top + 9, 1.2), CORAL, "head", ("y", 22.5))
    r.on("head", 0, top + 10.6, 0, 13, 3, 13, GOLD).on("head", 0, top + 13, 0, 10, 8, 5, WHITE).on("head", 0, top + 20, 0, 6, 4, 4, WHITE)
    r.on("head", 0, top + 14.4, -2.8, 3, 3, 1, TIDE, ("z", 45))
    r.on("head", 0, top + 11, -9, 1, 1, 7, CORAL).on("head", 0, top + 7.4, -13, 2.8, 2.8, 2.8, TIDE)
    for x in (-6, -2, 2, 6):
        r.on("cape", x, 4 + abs(x) * 0.6, 7.2, 4.2, top - 8, 1.2, SCALE)
    return r


def wings(r, material, glow, rows, root_y, spread, z=7):
    """Penas em leque nas costas. Cada linha é (comprimento, altura)."""
    for i, (long, y) in enumerate(rows):
        angle = -22.5 if i < len(rows) / 2 else 22.5 if i > len(rows) / 2 else 0
        rotation = ("z", angle) if angle else None
        r.pair((-spread - long, root_y + y, z), (-spread + 1, root_y + y + 3.4, z + 1.4), material, "body", rotation, (-spread, root_y + y, z))
        r.pair((-spread - long - 3, root_y + y + 0.8, z + 0.3), (-spread - long + 0.4, root_y + y + 2.6, z + 1.1), glow, "body", rotation, (-spread, root_y + y, z))


def thunder_herald():
    r = Rig(leg=28, torso=25, shoulder=14, arm=29, hip=6)
    top = r.top
    r.limb(6, 13, 29, 6.6, DARK, "Leg")
    r.both((-11, 15, -5.4), (-1.8, 27, 5), STORM, "Leg")
    r.limb(6, 0, 14, 7.4, STORM, "Shin")
    r.both((-10.4, 0, -8), (-1.8, 3.6, 4.4), GOLD, "Shin")
    for i in range(3):
        r.both((-13.6, 6 + i * 3, 1 + i), (-9.4, 7.4 + i * 3, 6 + i), FEATHER, "Shin")
    r.on("body", 0, 26, 0, 17, 4.6, 11, GOLD).on("body", 0, 15, -5.6, 8, 12, 1.2, WHITE).on("body", 0, 15, 5.6, 14, 12, 1.2, STORM)
    r.on("body", 0, 30, 0, 14, 8, 9.4, DARK).on("body", 0, 37, 0, 23, 13, 13, STORM).on("body", 0, 49.4, 0, 16, 3, 11, GOLD)
    r.on("body", -1.4, 43, -6.9, 2.4, 6, 1, BOLT, ("z", -22.5)).on("body", 1.2, 38.4, -6.9, 2.4, 6, 1, BOLT, ("z", -22.5))
    r.both((-22, top - 6, -6.6), (-9.6, top + 1, 6.6), STORM, "Arm")
    r.both((-23, top - 0.4, -5), (-11, top + 2.6, 5), GOLD, "Arm")
    r.both((-18, top + 2, -1.6), (-15, top + 9, 1.6), BOLT, "Arm", ("z", 22.5))
    r.limb(14, r.elbow, r.arm_top, 5.6, DARK, "Arm")
    r.limb(14, r.hand + 1, r.elbow + 1, 8, STORM, "Fore")
    r.limb(14, r.elbow - 5, r.elbow - 3, 9, BOLT, "Fore")
    r.limb(14, r.hand - 3.6, r.hand + 2, 6, DARK, "Hand")
    # Elmo de águia.
    r.on("head", 0, top, 0, 10, 10.6, 10.6, STORM).on("head", 0, top + 3, -7.4, 5, 5, 5, GOLD).on("head", 0, top + 1.4, -9.2, 3, 3.6, 2.6, GOLD)
    r.pair((-5.2, top + 5.4, -5.8), (-1.6, top + 7.4, -5), BOLT, "head", ("z", -22.5))
    for i in range(3):
        r.pair((-8 - i * 1.4, top + 5 + i * 3, -1 + i * 2), (-4.6, top + 8 + i * 3, 0.6 + i * 2), FEATHER, "head", ("z", -22.5))
    r.on("head", 0, top + 10.4, 1, 3, 4, 11, BOLT)
    wings(r, FEATHER, BOLT, ((14, 10), (22, 7), (27, 3), (25, -1), (20, -5), (14, -9)), 41, 5)
    return r


def crimson_count():
    r = Rig(leg=28, torso=23, shoulder=9.6, arm=26, hip=4)
    top = r.top
    r.limb(4, 13, 29, 5.6, VELVET, "Leg")
    r.limb(4, 0, 14, 6, DARK, "Shin")
    r.both((-7.4, 0, -6.4), (-1, 2.6, 3.4), DARK, "Shin")
    r.limb(4, 11.6, 13.4, 6.8, GOLD, "Shin")
    r.on("body", 0, 26, 0, 12, 4, 8, VELVET).on("body", 0, 26.4, 0, 12.8, 1.6, 8.8, GOLD)
    r.on("body", 0, 29, 0, 11, 9, 7.4, BANNER).on("body", 0, 37, 0, 16, 12, 9.4, VELVET).on("body", 0, 33, -4.6, 5, 15, 1, WHITE)
    r.pair((-6.6, 29, -5.2), (-2.6, 48, -4), VELVET, "body")
    r.on("body", 0, 45, -5.6, 4, 4, 1.2, BLOOD, ("z", 45)).on("body", 0, 41, -5.4, 4.4, 5, 1, WHITE)
    # Casaca de duas caudas e gola de morcego.
    r.pair((-8, 8, 2), (-1.6, 28, 4.8), VELVET, "body")
    r.pair((-8.4, 7, 2.4), (-7.4, 27, 5.2), GOLD, "body")
    r.pair((-11, 45, 1), (-3, 60, 3), VELVET, "body", ("z", 22.5))
    r.pair((-9.8, 46, 0.4), (-4, 58, 1.2), BLOOD, "body", ("z", 22.5))
    r.both((-15.4, top - 5, -4.4), (-6.4, top, 4.4), VELVET, "Arm")
    r.both((-16, top - 1, -3), (-9, top + 0.8, 3), GOLD, "Arm")
    r.limb(9.6, r.elbow, r.arm_top, 5, VELVET, "Arm")
    r.limb(9.6, r.hand + 1, r.elbow + 1, 5, VELVET, "Fore")
    r.limb(9.6, r.hand + 1, r.hand + 4, 6.6, WHITE, "Fore")
    r.limb(9.6, r.hand - 3.4, r.hand + 1.4, 3.8, PALE, "Hand")
    # Rosto pálido, cabelo para trás, presas.
    r.on("head", 0, top, 0, 8, 9.6, 8.4, PALE).on("head", 0, top + 7.6, 1, 9, 3, 9, SILK).on("head", 0, top + 1, 4.6, 8.8, 9, 2, SILK).on("head", 0, top - 4, 5, 5, 6, 1.6, SILK)
    r.on("head", 0, top + 8, -4, 2, 2.4, 1.2, SILK, ("z", 45))
    r.pair((-3.2, top + 4.6, -4.8), (-1, top + 6, -4), BLOOD, "head")
    r.on("head", 0, top + 1.8, -4.5, 3.6, 0.8, 0.6, BLOOD).pair((-1.7, top + 0.4, -4.8), (-0.9, top + 2, -4.2), BONE, "head")
    r.pair((-5.4, top + 4, -1), (-3.8, top + 7.4, 1), PALE, "head", ("z", 22.5))
    # Capa que abre como asas.
    for i, x in enumerate((-15, -11, -7, -3, 3, 7, 11, 15)):
        low = 3 + (abs(x) * 7) % 6 + abs(x) * 0.5
        r.on("cape", x, low, 6.6 - abs(x) * 0.1, 4.4, top - 6 - abs(x) * 0.5 - low, 1.2, VELVET).on("cape", x, low + 1, 5.8 - abs(x) * 0.1, 4, top - 9 - abs(x) * 0.5 - low, 0.6, BLOOD if i % 2 else BANNER)
    return r


def gear(r, bone, x, y, z, radius, depth, material, teeth=8, axis="z"):
    side = radius * 1.42
    for angle in (None, ("z", 45)):
        r.on(bone, x, y - side / 2, z, side, side, depth, material, angle)
    for i in range(teeth):
        a = (i + 0.5) * math.tau / teeth
        r.on(bone, x + math.cos(a) * radius * 1.06, y + math.sin(a) * radius * 1.06 - radius * 0.16, z, radius * 0.32, radius * 0.32, depth * 0.8, material)


def eternal_clockmaker():
    r = Rig(leg=30, torso=28, shoulder=14, arm=32, hip=6)
    top = r.top
    # Pernas de pêndulo, finas.
    r.limb(6, 15, 31, 3, BRASS, "Leg")
    r.limb(6, 0, 16, 2.6, DARK, "Shin")
    r.both((-8.6, 13, -2.6), (-3.4, 18.2, 2.6), BRASS, "Shin")
    r.both((-10, 0, -7), (-2, 2.6, 4), BRASS, "Shin")
    r.both((-7.4, 14.2, -3.4), (-4.6, 17, -2.4), TIME, "Shin", ("z", 45))
    r.on("body", 0, 28, 0, 15, 4, 10, BRASS).on("body", 0, 12, 5, 16, 17, 1.2, VELVET).pair((-8.4, 12, -4), (-6.8, 29, 5), VELVET, "body")
    # O peito é a caixa do relógio, com pêndulo dentro.
    r.on("body", 0, 32, 0, 18, 21, 12, DARK).on("body", 0, 33.4, -6.2, 13, 18, 1, PORCELAIN).on("body", 0, 52.4, 0, 21, 3, 14, BRASS)
    for i in range(12):
        a = i * math.tau / 12
        r.on("body", math.sin(a) * 5.2, 44.4 + math.cos(a) * 5.2 - 0.5, -6.9, 1, 1, 0.5, BRASS)
    r.on("body", 0, 44.4, -7.1, 1, 4.6, 0.6, TIME).on("body", 1.4, 43.9, -7.1, 3.4, 1, 0.6, TIME)
    r.on("body", 0, 35, -7, 0.8, 5, 0.6, BRASS).on("body", 0, 33.8, -7.2, 2.8, 2.8, 0.8, TIME, ("z", 45))
    # Engrenagens que giram nas costas.
    gear(r, "body", -11, 52, 9, 10, 2, BRASS, 10)
    gear(r, "body", 9, 44, 9.6, 7, 2, DARK, 8)
    gear(r, "body", -4, 36, 9.6, 5, 2, BRASS, 6)
    r.on("body", -11, 50.4, 10.6, 3.2, 3.2, 1.4, TIME, ("z", 45)).on("body", 9, 42.6, 11, 2.8, 2.8, 1.4, TIME, ("z", 45))
    r.both((-20, top - 6, -5), (-9.6, top + 1, 5), BRASS, "Arm")
    r.both((-18.6, top - 5, -5.8), (-11.4, top + 2.2, -5), PORCELAIN, "Arm").both((-15.6, top - 2, -6.3), (-14.4, top + 1.4, -5.7), TIME, "Arm")
    r.limb(14, r.elbow, r.arm_top, 3, DARK, "Arm")
    r.limb(14, r.elbow - 2, r.elbow + 2, 5.4, BRASS, "Fore")
    r.limb(14, r.hand + 1, r.elbow, 3.4, BRASS, "Fore")
    r.limb(14, r.hand + 1, r.hand + 6, 6.4, VELVET, "Fore")
    r.limb(14, r.hand - 4, r.hand + 1, 4.4, PORCELAIN, "Hand")
    # Máscara de porcelana rachada, cartola e monóculo.
    r.on("head", 0, top + 1, 0, 9, 10, 9, PORCELAIN).on("head", 0, top - 1, 0, 5, 2, 5, DARK)
    r.on("head", -2.2, top + 5, -4.8, 2.4, 1.2, 0.8, PUPIL).on("head", 2.4, top + 4.2, -5, 3.6, 3.6, 0.8, BRASS).on("head", 2.4, top + 5, -5.4, 2, 2, 0.7, TIME)
    r.on("head", 0, top + 2.4, -4.7, 4, 0.7, 0.6, PUPIL).on("head", -3, top + 6.6, -4.7, 0.6, 4, 0.5, PUPIL, ("z", 22.5))
    r.on("head", 0, top + 10.6, 0, 16, 1.4, 16, VELVET).on("head", 0, top + 12, 0, 10.6, 11, 10.6, VELVET).on("head", 0, top + 12, 0, 11.2, 2.6, 11.2, BRASS)
    r.on("head", 3, top + 12.4, -6, 4, 4, 0.9, TIME, ("z", 45)).on("head", 0, top + 22.4, 0, 11.4, 1.2, 11.4, VELVET)
    for x in (-6, 0, 6):
        r.on("cape", x, 6 + abs(x) * 0.5, 7, 5.6, top - 20, 1, VELVET)
    return r


def eclipse_seraph():
    r = Rig(leg=32, torso=26, shoulder=12, arm=30, hip=5)
    top = r.top
    r.limb(5, 15, 33, 6, NIGHT, "Leg")
    r.limb(5, 0, 16, 5.6, NIGHT, "Shin")
    r.both((-8.4, 0, -6.6), (-1.8, 3, 3.6), GOLD, "Shin")
    r.both((-8, 13, -4.6), (-2.4, 19, -2.6), GOLD, "Shin", ("z", 45))
    # Saias longas de tecido claro sobre armadura negra.
    for x, z, w, d in ((-8, 0, 1.6, 10), (8, 0, 1.6, 10), (-5, -5.6, 5, 1.4), (5, -5.6, 5, 1.4), (0, 5.8, 15, 1.4)):
        r.on("body", x, 7, z, w, 25, d, WHITE).on("body", x * 1.08, 6, z * 1.08, w, 1.6, d, CORONA)
    r.on("body", 0, 30, 0, 16, 4, 11, GOLD).on("body", 0, 30, -5.8, 4, 4, 1.4, CORONA, ("z", 45))
    r.on("body", 0, 34, 0, 12, 8, 8, NIGHT).on("body", 0, 41, 0, 20, 13, 11.6, NIGHT).on("body", 0, 53.4, 0, 14, 3, 10, GOLD)
    # O eclipse no peito.
    r.on("body", 0, 43, -6.2, 8, 8, 1, CORONA, ("z", 45)).on("body", 0, 43, -6.2, 8, 8, 0.9, CORONA).on("body", 0, 44, -6.7, 6, 6, 1.2, PUPIL)
    r.both((-19.6, top - 5, -5.4), (-8, top + 1, 5.4), NIGHT, "Arm")
    r.both((-20.6, top - 0.6, -4), (-10, top + 2, 4), GOLD, "Arm")
    r.both((-22, top + 1, -1), (-18, top + 10, 1), CORONA, "Arm", ("z", 22.5))
    r.limb(12, r.elbow, r.arm_top, 4.8, NIGHT, "Arm")
    r.limb(12, r.hand + 1, r.elbow + 1, 6.8, NIGHT, "Fore")
    r.limb(12, r.elbow - 3, r.elbow - 1, 7.8, GOLD, "Fore")
    r.both((-15.6, r.hand - 4, 2), (-14, r.elbow, 8), WHITE, "Fore")
    r.limb(12, r.hand - 3.6, r.hand + 1.6, 4.8, GOLD, "Hand")
    # Rosto liso como uma máscara, com um traço de luz, e o halo do eclipse.
    r.on("head", 0, top, 0, 8.4, 10, 8.6, WHITE).on("head", 0, top + 1, -4.6, 1, 8, 0.7, CORONA).on("head", 0, top + 5.4, -4.7, 6, 1, 0.7, CORONA)
    r.on("head", 0, top + 8.6, 0.4, 9.6, 3, 9.8, NIGHT).on("head", 0, top - 5, 4.8, 9, 15, 1.4, NIGHT).pair((-5.4, top - 3, -3), (-4.2, top + 9, 5), NIGHT, "head")
    for i in range(16):
        a = i * math.tau / 16
        x, y = math.cos(a) * 13, top + 8 + math.sin(a) * 13
        r.on("head", x, y - 1.8, 7, 3.6, 3.6, 1.6, CORONA if i % 2 else GOLD, ("z", 45))
        if i % 2 == 0:
            r.on("head", math.cos(a) * 17.4, top + 8 + math.sin(a) * 17.4 - 1.5, 7, 1.6, 3, 1, CORONA, ("z", 45))
    # Quatro asas, um par claro e um escuro.
    wings(r, WHITE, CORONA, ((16, 13), (25, 10), (30, 6), (27, 2), (20, -2)), 44, 5, 7)
    wings(r, NIGHT, CORONA, ((14, -6), (22, -10), (24, -14), (18, -18)), 44, 4, 9)
    return r


BOSSES = {f.__name__: f for f in (rusted_foreman, goblin_king, fungal_matron, headless_executioner, frost_knight, silk_weaver, iron_general,
                                  abyssal_priest, thunder_herald, crimson_count, eternal_clockmaker, eclipse_seraph)}
