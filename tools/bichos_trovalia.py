"""Os animais e monstros de Trovália, usados por ``gerar_bichos.py``. Os ticks de impacto acompanham ``WildAttacks``."""
from conteudo import BONE, DARK, LEATHER, WOOD
from gerar_chefes import IVORY, Rig, animation, skull
from gerar_mobs import BEAST, CROUCH, O, STAND, Beast, step
from modelagem import Material, Model, ramp

SPARK = Material("storm_spark", ramp("#e8b010", "#ffdc3c", "#fff490", "#ffffff"), "glow", glow=True)
EYE = Material("storm_eye", ramp("#04060c", "#0a0e18", "#141a28", "#222c40", "#46587a"), "bone")
COPPER = Material("polished_copper", ramp("#5a2616", "#8e4228", "#c86e44", "#ee9c6a", "#ffd2a8"))
PATINA = Material("patina_skin", ramp("#1a4a42", "#2a6c5e", "#3e9a82", "#62c0a4", "#a4e8d0"), "rock")
WOOL = Material("static_wool", ramp("#8c8674", "#b4ae9a", "#d8d2c0", "#f0ecde", "#ffffff"), "cloth")
RAM_FACE = Material("ram_face", ramp("#1c1a20", "#2c2830", "#403a42", "#5a525a", "#7c727a"), "cloth")
SILVER = Material("silver_feather", ramp("#5c687c", "#8894a8", "#b4bece", "#d8e0ea", "#ffffff"), "cloth")
SLATE = Material("slate_feather", ramp("#161e2e", "#243048", "#364664", "#506284", "#7488a8"), "cloth")
BEAK = Material("heron_beak", ramp("#7a5a10", "#a88020", "#d8b040", "#f0d47c", "#fff4c4"), "bone")
WIND = Material("wind_coat", ramp("#5a7c86", "#7ea2aa", "#a4c6cc", "#cce4e6", "#f4fdfc"), "cloth")
WIND_DARK = Material("wind_dark", ramp("#2c4854", "#40626e", "#5a808a", "#7ca2aa", "#a8cace"), "cloth")
GUST = Material("gust", ramp("#8ce4e0", "#b8f6f0", "#e0fffb", "#ffffff"), "glow", glow=True)
TEAL = Material("teal_cloth", ramp("#0a2a30", "#134048", "#1f5e66", "#348088", "#5cacb0"), "cloth")
STORM = Material("storm_feather", ramp("#0e1422", "#1a2234", "#2a3650", "#3e4e70", "#5c7098"), "cloth")
STORM_LIGHT = Material("storm_light", ramp("#5a6680", "#7e8aa4", "#a6b0c6", "#ccd4e4", "#f2f6ff"), "cloth")
BOAR = Material("boar_hide", ramp("#14101a", "#241e2c", "#3a3240", "#544a58", "#766a78"), "cloth")
SNOUT = Material("boar_snout", ramp("#4a2c34", "#6a424a", "#8e5e64", "#b08084", "#d0a8a8"), "bone")
CREEPER = Material("storm_creeper", ramp("#1c2634", "#303e50", "#465670", "#627490", "#8a9cb8"), "rock")
CLOUD = Material("storm_cloud", ramp("#4c5668", "#6e788c", "#949eb2", "#bcc4d4", "#e6ebf4"), "cloth")


# Animais

def shock_ram():
    m = Beast(height=11, length=15, spread=3.2, legs=(-5, 5))
    m.bones["jaw"] = ("head", (0, 12, -11))
    m.on("body", 0, 8, 0, 10.6, 11, 16, WOOL).on("body", 0, 9.4, 0, 12.6, 8, 13, WOOL).on("body", 0, 18, 0, 8, 2.4, 13, WOOL)
    # Lã em pé, cheia de estática: tufos para todos os lados, com faíscas entre eles.
    for i, (x, z) in enumerate(((2.6, -5.4), (3.4, -1.8), (2.6, 1.8), (3.4, 5.4))):
        m.pair("body", x, 19, z, 2, 4.4 - i % 2, 2, WOOL, ("z", 22)).pair("body", x + 3.2, 14.6, z, 4, 1.8, 1.8, WOOL, ("z", -24))
    for x, y, z, a in ((0, 20, -3.4, 0), (-1.8, 20, 3.4, 14), (1.6, 19.6, 6.6, -14)):
        m.on("body", x, y, z, 1.1, 4.4, 1.1, SPARK, ("z", a) if a else None)
    m.pair("body", 6.6, 12, -3.4, 0.7, 1.4, 3, SPARK, ("x", 20)).pair("body", 6.6, 14, 3.6, 0.7, 1.4, 3, SPARK, ("x", -20))
    m.on("head", 0, 12, -10.6, 6, 7.4, 6, RAM_FACE).on("head", 0, 11.6, -14.6, 4.4, 4.6, 3.4, RAM_FACE).on("head", 0, 14.6, -16.4, 2.4, 1.2, 0.5, DARK)
    m.on("head", 0, 18.6, -10, 6.4, 3, 5.6, WOOL).pair("head", 2.95, 16, -12, 0.6, 1.4, 1.4, SPARK).on("jaw", 0, 10.6, -13.8, 3.6, 1.4, 4, RAM_FACE)
    # Chifres de cobre enrolados, com a ponta acesa.
    m.pair("head", 3.9, 17.4, -9.6, 3, 3.4, 3.6, COPPER).pair("head", 5.7, 15.6, -7.6, 2.8, 4, 4.4, COPPER, ("x", -20)).pair("head", 6.4, 11.4, -6.6, 2.6, 5, 3, COPPER)
    m.pair("head", 6.6, 9.8, -9.2, 2.3, 2.6, 5, COPPER, ("x", 14)).pair("head", 6.7, 10.4, -12, 1.9, 3.4, 2, COPPER).pair("head", 6.7, 13.4, -12.4, 1.2, 2.2, 1.2, SPARK)
    for name in m.legs:
        m.leg(name, 0, 5, 0, 3.6, 5.6, 4, WOOL).leg(name, 0, 1.4, 0, 2.2, 5, 2.4, RAM_FACE).leg(name, 0, 0, -0.2, 2.7, 1.8, 3, COPPER)
    m.on("tail", 0, 13, 8.8, 3, 4, 2.4, WOOL)
    return m


class Bird(Model):
    """Ave de pé ou voando. ``hip`` é a altura das pernas; as asas têm duas partes."""

    def __init__(self, hip, neck, wing, tip, legs=1.6):
        super().__init__()
        self.wing, self.tip, self.legs = wing, tip, legs
        self.bones = {"root": (None, (0, 0, 0)), "body": ("root", (0, hip, 0)), "head": ("body", neck), "jaw": ("head", (0, neck[1], neck[2])),
                      "tail": ("body", (0, hip + 1, 4))}
        for side, x in (("right", -1), ("left", 1)):
            self.bones[side + "Wing"] = ("body", (x * wing[0], wing[1], wing[2]))
            self.bones[side + "Tip"] = (side + "Wing", (x * tip, wing[1], wing[2]))
            self.bones[side + "Leg"] = ("root", (x * legs, hip, 0))

    def on(self, bone, x, y, z, w, h, d, material, rotation=None):
        return self.center(x, y, z, w, h, d, material, rotation, None, bone)

    def both(self, part, x, y, z, w, h, d, material, rotation=None):
        """Uma peça de cada lado: ``part`` é ``Wing``, ``Tip``, ``Leg`` ou o nome de um osso do meio."""
        bones = ("right" + part, "left" + part) if part in ("Wing", "Tip", "Leg") else (part, part)
        for side, bone in zip((-1, 1), bones):
            turned = rotation if rotation is None or side < 0 or rotation[0] == "x" else (rotation[0], -rotation[1])
            self.on(bone, side * x, y, z, w, h, d, material, turned)
        return self


def silver_heron():
    m = Bird(hip=12, neck=(0, 17, -5), wing=(2.6, 17, -2), tip=9)
    m.on("body", 0, 12, 0, 5, 5.4, 10, SILVER, ("x", 12)).on("body", 0, 12.8, -4, 4, 4.6, 4, SILVER).on("body", 0, 11.6, 1, 3.6, 1.2, 6, SLATE)
    # Penas compridas no peito.
    m.both("body", 1, 9.6, -5.4, 1, 5, 0.8, SILVER, ("x", -10)).on("body", 0, 8.8, -5.8, 0.9, 5, 0.8, SLATE)
    # Pescoço em S.
    m.on("head", 0, 16, -6, 2.4, 4.6, 2.6, SILVER, ("x", 28)).on("head", 0, 19, -6.4, 2, 4.6, 2.2, SILVER, ("x", -22)).on("head", 0, 22.4, -6, 2, 3, 2.2, SILVER, ("x", 14))
    m.on("head", 0, 24.4, -7, 3, 3, 4, SILVER).on("head", 0, 26.6, -6.2, 2, 1.2, 4.6, SLATE).both("head", 1.55, 25.6, -7.6, 0.4, 0.9, 0.9, EYE)
    m.on("head", 0, 25.2, -12, 1.2, 1, 6.6, BEAK).on("jaw", 0, 24.6, -11.6, 1, 0.7, 5.6, BEAK)
    # Crista fina que passa da nuca.
    m.both("head", 0.6, 26.8, -2, 0.5, 0.5, 6, SLATE, ("x", 16)).both("head", 0.7, 24, -9.2, 0.4, 0.7, 2, SLATE)
    # Asas dobradas ao lado do corpo: abertas só no voo.
    m.both("Wing", 5.8, 16.6, 0, 6.4, 1, 7, SILVER).both("Wing", 5.8, 16.4, 4.6, 6.4, 0.7, 4, SLATE).both("Tip", 13, 16.7, 0.4, 8, 0.8, 6, SILVER).both("Tip", 14, 16.5, 4.4, 9, 0.6, 3.6, SLATE)
    m.both("Leg", 1.6, 6, 0, 1, 6.6, 1, BEAK).both("Leg", 1.6, 5.4, 0, 1.4, 1.4, 1.4, BEAK).both("Leg", 1.6, 0.4, 0, 0.8, 5.4, 0.8, BEAK)
    m.both("Leg", 1.6, 0, -1.4, 0.7, 0.6, 3.6, BEAK).both("Leg", 1.6, 0, -0.6, 2.6, 0.5, 0.8, BEAK, ("y", 24)).both("Leg", 1.6, 0, 1.2, 0.6, 0.5, 1.8, BEAK)
    m.on("tail", 0, 12, 6, 3.4, 1, 5, SLATE, ("x", 14))
    return m


def wind_horse():
    m = Beast(height=14, length=20, spread=3.2, legs=(-8, 8))
    m.bones["head"] = ("body", (0, 20, -9))
    m.bones["jaw"] = ("head", (0, 27, -15))
    m.bones["tail"] = ("body", (0, 21, 10))
    m.bones["saddle"] = ("body", (0, 22, 0))
    m.on("body", 0, 13, -6, 9.4, 9.6, 9, WIND).on("body", 0, 13.8, 1, 8.2, 8.4, 8, WIND).on("body", 0, 13.2, 7, 9, 9.2, 7, WIND).on("body", 0, 12.6, -5, 7, 1, 8, WIND_DARK)
    # Riscos de vento nos lados.
    m.pair("body", 4.75, 18, -6, 0.4, 0.9, 7, GUST, ("x", -14)).pair("body", 4.6, 16.4, 6.6, 0.4, 0.9, 6, GUST, ("x", -14)).pair("body", 4.15, 19.4, 1, 0.4, 0.7, 5, GUST, ("x", -14))
    m.on("head", 0, 18, -11, 5, 10, 6.6, WIND, ("x", 26)).on("head", 0, 24, -14, 4.6, 6, 5.4, WIND, ("x", 12))
    m.on("head", 0, 26.4, -17, 4.8, 5.4, 6.4, WIND).on("head", 0, 25.8, -21.6, 3.8, 4.2, 4, WIND).on("head", 0, 25.6, -23.8, 4, 3.8, 1.2, WIND_DARK)
    m.on("jaw", 0, 24.6, -20.4, 3.4, 1.4, 5.6, WIND_DARK).pair("head", 2.45, 29.4, -17.6, 0.4, 1.4, 1.5, EYE).pair("head", 1.6, 31.4, -15, 1.4, 3.4, 1, WIND, ("z", 8))
    m.on("head", 0, 29.6, -20.6, 1.4, 1.6, 4, GUST, ("x", 10))
    # Crina que parece vento: tiras soltas, cada vez mais finas.
    for y, z, long, a in ((30.6, -12.6, 6, 20), (28, -10.4, 7.4, 14), (25, -8.6, 8, 8), (22, -6.8, 7, 2)):
        m.on("head", 0, y, z, 1.6, 2.6, long, WIND_DARK, ("x", a)).on("head", 0, y + 0.8, z + long / 2 + 1.4, 1, 1.2, 4, GUST, ("x", a + 6))
    for name in m.legs:
        back = name == "Back"
        m.leg(name, 0, 8, 0, 3.8, 7, 5 if back else 4.2, WIND).leg(name, 0, 1.6, 0.4 if back else 0, 2.4, 7, 2.6, WIND).leg(name, 0, 0, 0, 3, 2, 3.4, DARK)
        # Redemoinho em cada casco.
        m.leg(name, 0, 2.4, 2, 3.2, 1, 2, GUST, ("x", -16)).leg(name, 0, 4, 2.4, 1.4, 0.8, 2.6, GUST, ("x", -24))
    m.on("tail", 0, 18, 12, 2.6, 3.4, 5, WIND_DARK, ("x", 34)).on("tail", 0, 13, 15, 2.2, 6.4, 3, WIND_DARK, ("x", 20)).on("tail", 0.6, 9, 17, 1.2, 6, 1.6, GUST, ("x", 24)).on("tail", -0.7, 7.6, 15.6, 1, 6, 1.4, GUST, ("x", 14))
    # A sela só aparece quando ele está selado.
    m.on("saddle", 0, 22, 1, 9, 1, 9, TEAL).on("saddle", 0, 22.8, 0.6, 7, 1.2, 7, LEATHER).on("saddle", 0, 23.6, -2.8, 4, 2, 1.4, LEATHER).on("saddle", 0, 23.6, 4.2, 6, 1.6, 1.4, LEATHER)
    m.pair("saddle", 4.65, 15, 0.6, 0.7, 8, 6, TEAL).pair("saddle", 5.1, 13, 0.6, 0.6, 8, 1, LEATHER).pair("saddle", 5.4, 11.4, 0.6, 1, 2, 2.4, COPPER)
    return m


def copper_lizard():
    m = Beast(height=3.6, length=12, spread=2.8, legs=(-3.8, 3.8))
    m.bones["head"] = ("body", (0, 3.6, -6))
    m.bones["tail2"] = ("tail", (0, 3.4, 13))
    m.on("body", 0, 1.6, 0, 6, 3.6, 12, COPPER).on("body", 0, 1.2, 0, 4.6, 1, 11, BONE).on("body", 0, 4.6, 0, 4, 1, 11, PATINA)
    # Placas no dorso, das mais novas às mais oxidadas.
    for i, z in enumerate((-4.6, -2.2, 0.2, 2.6, 5)):
        m.on("body", 0, 5, z, 1.2, 2.6 - abs(i - 1) * 0.3, 1.8, PATINA if i % 2 else COPPER, ("x", 20)).pair("body", 2.4, 4.4, z, 1.4, 1.2, 1.6, COPPER if i % 2 else PATINA, ("z", -20))
    m.on("head", 0, 2, -8, 5.4, 3.4, 4.6, COPPER).on("head", 0, 2.2, -11.2, 3.8, 2.4, 3, COPPER).pair("head", 2.5, 4.4, -8.6, 1.4, 1.6, 1.8, PATINA).pair("head", 3.1, 4.8, -8.8, 0.5, 0.9, 1, EYE)
    # Leque atrás da cabeça.
    m.pair("head", 3.4, 3, -5.8, 4, 4, 0.7, PATINA, ("y", 24)).pair("head", 3, 6, -5.6, 1, 2.4, 0.8, COPPER, ("z", 30)).on("jaw", 0, 1.4, -9.8, 3.4, 0.9, 5, BONE)
    for name in m.legs:
        front = name == "Front"
        m.leg(name, 1.8, 2.4, 0, 4, 1.6, 2, COPPER, ("z", 16)).leg(name, 3.4, 0.6, -0.4, 1.6, 2.6, 1.6, PATINA if front else COPPER).leg(name, 3.8, 0, -1.2, 2.6, 0.8, 3, PATINA)
    m.on("tail", 0, 1.8, 9.4, 4.2, 3, 7.4, COPPER).on("tail", 0, 4.4, 9, 1.2, 1.6, 5, PATINA).on("tail2", 0, 2, 16, 2.8, 2, 6.6, COPPER).on("tail2", 0, 2.4, 21, 1.4, 1.3, 5, PATINA)
    return m


# Hostis

def storm_falcon():
    m = Bird(hip=6, neck=(0, 8, -5), wing=(2.8, 9, -1), tip=12, legs=1.7)
    m.on("body", 0, 5, 0, 6.4, 6, 11, STORM).on("body", 0, 4.6, -2.4, 5.2, 4.4, 7, STORM_LIGHT).on("body", 0, 10.4, -1, 4, 1.4, 8, STORM)
    m.on("head", 0, 6.6, -7, 5, 5.2, 5, STORM).on("head", 0, 6.4, -8.4, 4, 3, 3, STORM_LIGHT).on("head", 0, 8.4, -10.4, 2, 2, 2.6, SPARK).on("head", 0, 6.8, -11.6, 1.6, 2.4, 1.2, BEAK).on("jaw", 0, 7, -10, 1.6, 0.9, 2.2, BEAK)
    m.both("head", 2.3, 9, -8.6, 0.7, 1.1, 1.5, SPARK).both("head", 2.2, 10.2, -8.6, 1.4, 0.8, 3, STORM, ("x", 14))
    # Crista de raio.
    m.on("head", 0, 11, -5.4, 1.1, 4.4, 1.4, STORM, ("x", 38)).both("head", 1.4, 10.8, -4.6, 0.9, 3.6, 1.2, SPARK, ("x", 50))
    # Asas em foice: braço grosso e penas separadas na ponta.
    m.both("Wing", 7.4, 8.4, -2.4, 9.6, 1.6, 3.4, STORM).both("Wing", 7.2, 8.6, 2.4, 9.4, 0.8, 7, STORM_LIGHT).both("Wing", 7.2, 8.3, 5.6, 9, 0.6, 3.4, STORM)
    m.both("Tip", 16.6, 8.5, -2.4, 9.4, 1.3, 3, STORM, ("y", 10))
    for i, (x, long) in enumerate(((13.4, 9), (15.8, 9), (18.2, 8), (20.6, 7), (22.6, 5.4))):
        m.both("Tip", x, 8.5, 1.6 + i * 0.5, 2, 0.6, long, STORM_LIGHT if i % 2 else STORM, ("y", 10 + i * 3)).both("Tip", x + 0.6, 8.4, 2 + long / 2 + i * 0.5, 1.2, 0.8, 1.8, SPARK, ("y", 10 + i * 3))
    m.both("Leg", 1.7, 3, 0.6, 2, 3.6, 2.4, STORM_LIGHT).both("Leg", 1.7, 1, 0.2, 1, 2.4, 1, BEAK)
    for x, z in ((0.9, -1.8), (1.7, -2.2), (2.5, -1.8), (1.7, 1.4)):
        m.both("Leg", x, 0.2, z, 0.7, 1.2, 2.2, DARK)
    # Cauda em leque.
    for x, a in ((0, 0), (1.6, 9), (3.2, 18)):
        m.both("tail", x, 6.8, 8.6 - x * 0.2, 2, 0.7, 8, STORM if a != 9 else STORM_LIGHT, ("y", a) if a else None)
    m.on("tail", 0, 6.6, 12.4, 1.4, 0.9, 2, SPARK)
    return m


def electric_boar():
    m = Beast(height=13, length=17, spread=3.7, legs=(-5.6, 6))
    m.bones["head"] = ("body", (0, 12, -9))
    m.bones["jaw"] = ("head", (0, 8.6, -12))
    m.on("body", 0, 6.6, -4.4, 11.4, 12, 10, BOAR).on("body", 0, 7.4, 4.6, 9.4, 9.6, 9, BOAR).on("body", 0, 18, -5, 7.4, 2.6, 8, BOAR)
    # Cerdas que viram para-raios ao longo da espinha.
    for i, (z, tall) in enumerate(((-9, 4), (-6.6, 6), (-4, 6.8), (-1.4, 5.6), (1.2, 4.6), (3.8, 3.6), (6.4, 2.6))):
        y = 19.4 if z < 0 else 16.2
        m.on("body", 0, y, z, 1.4, tall, 1.6, SPARK if i % 2 else DARK, ("x", 30)).pair("body", 2, y - 0.6, z + 0.6, 1.1, tall * 0.7, 1.2, DARK, ("z", 24))
    # Raios que correm pelos flancos.
    m.pair("body", 5.85, 13, -6, 0.5, 1, 5, SPARK, ("x", 30)).pair("body", 5.85, 11, -2.6, 0.5, 1, 4.4, SPARK, ("x", -34)).pair("body", 4.85, 13, 4, 0.5, 0.9, 5, SPARK, ("x", 26))
    m.on("head", 0, 7.6, -12, 8.4, 9, 7, BOAR).on("head", 0, 8, -17.4, 5.6, 5.4, 5.4, BOAR).on("head", 0, 7.8, -20.4, 5, 4.6, 1.4, SNOUT).pair("head", 1.2, 9.4, -21.2, 1, 1.4, 0.4, EYE)
    m.pair("head", 3.4, 13, -15.7, 1.4, 1.2, 0.6, SPARK, ("z", 16)).pair("head", 4.2, 15.6, -10.6, 3, 4.4, 1.4, BOAR, ("z", 32)).pair("head", 4.3, 16, -11.4, 1.6, 3, 0.4, SNOUT, ("z", 32))
    m.on("jaw", 0, 6.2, -16.6, 5, 2, 7, BOAR)
    # Presas: a de baixo, grande e eletrificada.
    m.pair("jaw", 3.4, 6.8, -18.8, 1.8, 3.4, 1.8, IVORY, ("z", -24)).pair("jaw", 4.6, 9.4, -19.6, 1.5, 4, 1.5, IVORY, ("x", 14)).pair("jaw", 4.7, 13, -20.2, 1, 2.2, 1, SPARK, ("x", 14)).pair("head", 2.9, 7, -19, 1, 2, 1, IVORY)
    for name in m.legs:
        m.leg(name, 0, 5, 0, 4.2, 6.4, 5, BOAR).leg(name, 0, 1, 0, 2.8, 5, 3, BOAR).leg(name, 0, 0, -0.4, 3.2, 1.8, 3.6, DARK)
    m.on("tail", 0, 13, 9.8, 1.2, 1.2, 3, BOAR, ("x", 30)).on("tail", 0, 10.6, 11.6, 1.8, 2.6, 1.8, SPARK)
    return m


def broken_copper_golem():
    r = Rig(leg=14, torso=21, shoulder=12.6, arm=27, hip=5.4)
    t = r.top
    r.limb(5.4, 7, 14, 6, COPPER, "Leg")
    r.limb(5.4, 0, 8, 7.4, PATINA, "Shin")
    r.both((-9.6, 0, -6.4), (-1.2, 3, 4.4), COPPER, "Shin")
    # Uma joelheira a menos: ele manca dessa perna.
    r.on("rightShin", -5.4, 6, -3.8, 5, 4, 1.4, COPPER)
    r.on("body", 0, 13, 0, 12, 4, 8, DARK).on("body", 0, 16, 0, 9, 5, 6.4, PATINA).on("body", 0, 20.6, 0, 20, 12, 12, COPPER).on("body", 0, 32, 0.4, 17, 3.4, 10, COPPER)
    # Peito rasgado: placas tortas em volta do núcleo aceso.
    r.on("body", 1.6, 22, -6.2, 9.4, 8.4, 1, DARK).on("body", 1.6, 23.4, -6.7, 5.4, 5.4, 1, SPARK, ("z", 45)).on("body", -5.6, 21, -6.5, 5, 11, 1.4, COPPER, ("y", 14))
    r.on("body", 8.4, 22.6, -7, 3.6, 7.4, 1.2, PATINA, ("y", -34)).on("body", 3, 31, -7, 9, 2.4, 1.6, PATINA, ("z", 12))
    for x, y, a in ((-3, 19.4, 24), (6, 19, -30), (9.6, 29, 40)):
        r.on("body", x, y, -6.4, 1, 3.6, 1, SPARK, ("z", a))
    # Costas: caldeira oxidada e para-raios quebrado.
    r.on("body", 0, 21, 7.4, 11, 11, 4, PATINA).on("body", -4, 31, 7.6, 2, 9, 2, COPPER, ("x", 10)).on("body", -4, 39, 8.8, 3, 2.6, 3, COPPER).on("body", 4.4, 31, 7.6, 2, 4.4, 2, COPPER, ("z", -20)).on("body", 5.2, 34.6, 7.6, 1, 2, 1, SPARK)
    # Braço direito inteiro, com um gancho; do esquerdo só sobrou o ombro e os cabos.
    r.on("rightArm", -13, t - 8, 0, 9, 9, 10, COPPER).on("rightArm", -12.6, r.elbow, 0, 5, r.arm_top - r.elbow - 4, 5.6, PATINA)
    r.on("rightFore", -12.6, r.hand + 1, 0, 8.4, r.elbow - r.hand, 8.8, COPPER).on("rightFore", -12.6, r.hand + 9, 0, 9.4, 2, 9.8, PATINA).on("rightHand", -12.6, r.hand - 2, 0, 6, 3.4, 6, DARK)
    r.on("rightHand", -12.6, r.hand - 5, -3.4, 3, 4, 3, COPPER).on("rightHand", -12.6, r.hand - 7.6, -1.6, 3, 3, 5, COPPER).on("rightHand", -12.6, r.hand - 6.6, 2.4, 3, 5, 3, COPPER, ("x", -16)).on("rightHand", -12.6, r.hand - 3, 3.4, 2, 3, 2, IVORY)
    r.on("leftArm", 12.6, t - 7, 0, 7.4, 7, 8.4, PATINA, ("z", 12)).on("leftArm", 13, t - 10, 0, 4.4, 4, 5, DARK)
    for x, z, tall in ((11.6, -1.4, 6), (13.4, 1.4, 8), (14.6, -1, 5)):
        r.on("leftArm", x, t - 9 - tall, z, 1, tall, 1, LEATHER).on("leftArm", x, t - 10.6 - tall, z, 1.5, 1.8, 1.5, SPARK)
    # Cabeça de lado, com um olho apagado e a haste torta.
    r.on("head", 0.6, t - 0.6, -1, 11, 8.6, 9.6, COPPER, ("z", 7)).on("head", 0.4, t + 5, -5.8, 11.6, 2, 1.4, PATINA, ("z", 7))
    r.on("head", -2, t + 2.4, -6.2, 2.6, 2.6, 0.8, SPARK).on("head", 3.4, t + 2.8, -6.1, 2.6, 2.6, 0.8, DARK).on("head", 0.8, t, -6.6, 2.4, 3.2, 2, PATINA)
    r.on("head", 0, t + 8, -0.6, 2, 5, 2, COPPER, ("z", -14)).on("head", 0.8, t + 12, -0.6, 3.4, 3.4, 3.4, PATINA, ("z", -14))
    return r


def lightning_skeleton():
    r = Rig(leg=12, torso=12, shoulder=5.2, arm=12, hip=2.2)
    t = r.top
    r.limb(2.2, 5, 12, 2, BONE, "Leg")
    r.limb(2.2, 0, 6, 1.8, BONE, "Shin")
    r.limb(2.2, 0, 4.4, 3, LEATHER, "Shin", 3.8)
    r.on("body", 0, 11, 0, 7, 2, 3.8, LEATHER).on("body", 0, 5.4, -1.9, 4.4, 6, 0.6, TEAL).on("body", 0, 6.4, 1.9, 5.4, 5, 0.6, TEAL).on("body", 0, 12, 0, 1.6, 6, 1.6, BONE)
    for y in (14, 16, 18):
        r.on("body", 0, y, 0, 7.4, 0.9, 4, BONE)
    # Coração de faísca entre as costelas.
    r.on("body", 0, 15.6, 0, 2.4, 2.4, 2.4, SPARK, ("z", 45)).on("body", 0, 20, 0, 9, 3.4, 4.6, TEAL).on("body", 0, 21.6, 0, 6, 1.6, 5.4, COPPER)
    r.on("body", -2.4, 12, 3.2, 3, 11, 2.6, LEATHER, ("z", 16))
    for x in (-5.4, -4.2, -3.2):
        r.on("body", x, 22, 3.2, 0.7, 5, 0.7, WOOD, ("z", 16)).on("body", x - 0.9, 26, 3.2, 1.2, 1.6, 1.2, SPARK, ("z", 16))
    r.both((-7.2, t - 3.4, -2.3), (-3.6, t - 0.4, 2.3), COPPER, "Arm", ("z", 14))
    r.limb(5.2, r.elbow, r.arm_top, 1.8, BONE, "Arm")
    r.limb(5.2, r.hand, r.elbow + 0.6, 1.7, BONE, "Fore")
    r.limb(5.2, r.hand + 1, r.hand + 4, 2.6, COPPER, "Fore")
    r.limb(5.2, r.hand - 1, r.hand + 1, 2.2, BONE, "Hand")
    skull(r, t, 7, SPARK)
    # Capuz aberto e um para-raios preso no crânio.
    r.on("head", 0, t + 6.2, 0.6, 8.4, 2, 8, TEAL).on("head", 0, t - 0.6, 3.8, 8.4, 7.4, 1.4, TEAL)
    r.pair((-4.4, t - 0.4, -1.8), (-3.6, t + 6.6, 4), TEAL, "head")
    r.on("head", 1.6, t + 8, 0.6, 0.9, 5, 0.9, COPPER, ("z", -10)).on("head", 2.2, t + 12.4, 0.6, 1.8, 1.8, 1.8, SPARK, ("z", 35))
    r.on("cape", 0, 8, 3, 6.6, t - 9, 0.7, TEAL).on("cape", -2, 5.6, 3, 2, 3, 0.7, TEAL).on("cape", 1.8, 4.6, 3, 1.8, 4, 0.7, TEAL)
    # Arco na mão esquerda. Com o braço erguido, z vira a altura dele.
    x, y = 5.2, r.hand - 0.6
    r.on("leftHand", x, y - 0.9, 0, 1.4, 1.4, 4, LEATHER)
    for side in (-1, 1):
        r.on("leftHand", x, y - 0.4, side * 4.4, 1.1, 1.2, 5.4, COPPER, ("x", side * 14)).on("leftHand", x, y + 1.8, side * 8.6, 0.9, 1, 4.6, COPPER, ("x", side * 36)).on("leftHand", x, y + 3, side * 10.4, 1.3, 1.3, 1.3, SPARK, ("x", 45))
    r.on("leftHand", x, y + 3.4, 0, 0.35, 0.35, 20.4, SPARK)
    return r


def storm_creeper():
    m = Beast(height=6, length=8, spread=2.3, legs=(-4, 4))
    m.bones["head"] = ("body", (0, 19, 0))
    m.on("body", 0, 5, 0, 7.4, 14, 4.6, CREEPER).on("body", 0, 5, 0, 8.2, 3, 5.4, CREEPER)
    # Rachaduras acesas no corpo.
    for x, y, a in ((-1.4, 7, 24), (0.4, 9.8, -30), (-0.6, 12.6, 26), (1, 15.4, -24)):
        m.on("body", x, y, -2.4, 0.9, 3.6, 0.5, SPARK, ("z", a)).on("body", -x, y, 2.4, 0.9, 3.6, 0.5, SPARK, ("z", a))
    # Gola de nuvem.
    for x, y, z, w in ((-4.4, 16.4, -1.6, 4.6), (4.4, 16, -1, 5), (0, 16.4, -3.4, 5), (-2.6, 16.2, 3.4, 5), (3, 16.8, 3.2, 4.4), (-5.4, 17.4, 1.8, 3.4), (5.6, 17.6, 2, 3)):
        m.on("body", x, y, z, w, w * 0.8, w, CLOUD)
    m.on("head", 0, 19, 0, 8, 8, 8, CREEPER).pair("head", 2, 23, -4.1, 2, 2, 0.5, SPARK).on("head", 0, 20.8, -4.1, 2, 2.6, 0.5, EYE).pair("head", 1.5, 19.8, -4.1, 1, 2.4, 0.5, EYE)
    # Nuvem carregada no lugar do cabelo, com um raio saindo.
    for x, y, z, w in ((0, 26, 0.4, 6.4), (-3, 26, -1.6, 4.4), (3.2, 25.8, 1.6, 4.6), (-2.6, 25.8, 2.8, 4)):
        m.on("head", x, y, z, w, w * 0.6, w, CLOUD)
    m.on("head", 0.8, 29, 0, 1.3, 3.6, 1.3, SPARK, ("z", 26)).on("head", 0.2, 31.8, 0, 1.2, 3, 1.2, SPARK, ("z", -30))
    for name in m.legs:
        m.leg(name, 0, 0, 0, 4, 6, 4, CREEPER).leg(name, 0, 0, -1.9, 3.6, 1.4, 0.8, DARK)
    return m


CREATURES = {f.__name__: f for f in (shock_ram, silver_heron, wind_horse, copper_lizard, storm_falcon, electric_boar, broken_copper_golem,
                                    lightning_skeleton, storm_creeper)}


# Animações

def pace(side, swing, sway=1.5):
    """Extremo de um passo na diagonal."""
    turn = side * swing
    return {**CROUCH, "rightFront": (turn, 0, 0), "leftFront": (-turn, 0, 0), "rightBack": (-turn, 0, 0), "leftBack": (turn, 0, 0),
            "body": (0, 0, side * sway), "tail": (0, side * 12, 0)}


def legs(front, back):
    return {"rightFront": (front, 0, 0), "leftFront": (front, 0, 0), "rightBack": (back, 0, 0), "leftBack": (back, 0, 0)}


RAM = {
    "idle": animation({0: CROUCH, 14: {"head": (26, 0, 0), "jaw": (10, 0, 0)}, 20: {"jaw": O}, 26: {"head": (24, 6, 0), "jaw": (12, 0, 0)}, 40: {"head": O, "jaw": O},
                       # Um arrepio de estática.
                       52: {"body": O}, 54: {"body": (0, 0, 3)}, 56: {"body": (0, 0, -3)}, 58: {"body": (0, 0, 2)}, 60: {"body": O}, 70: CROUCH}, loop=True),
    "walk": animation({0: pace(1, 28), 5: {"root.pos": (0, 0.6, 0), "head": (5, 0, 0)}, 10: pace(-1, 28), 15: {"root.pos": (0, 0.6, 0), "head": (5, 0, 0)}, 20: pace(1, 28)}, loop=True),
    "butt": animation({0: CROUCH, 6: {"root.pos": (0, 2, 4), "body": (-28, 0, 0), "head": (24, 0, 0), "rightFront": (-50, 0, 0), "leftFront": (-38, 0, 0)},
                       9: {"root.pos": (0, 0, -7), "body": (12, 0, 0), "head": (34, 0, 0), **legs(24, 24)}, 12: {"root.pos": (0, 0, -6), "head": (30, 0, 0)}, 20: CROUCH}),  # 9
    "death": BEAST["death"],
}

FOLDED = {"rightWing": (0, 78, 82), "leftWing": (0, -78, -82), "rightTip": (0, 12, 0), "leftTip": (0, -12, 0)}
BIRD = {part: O for part in ("root", "root.pos", "body", "head", "jaw", "tail", "rightWing", "leftWing", "rightTip", "leftTip", "rightLeg", "leftLeg")}
PERCHED = {**BIRD, **FOLDED}


def stride(side):
    return {**PERCHED, "rightLeg": (side * 34, 0, 0), "leftLeg": (side * -34, 0, 0), "head": (side * 5, 0, 0)}


def spread_wings(up, tips):
    return {"rightWing": (0, 0, -up), "leftWing": (0, 0, up), "rightTip": (0, 0, -tips), "leftTip": (0, 0, tips)}


WADER = {
    # Fica imóvel, espia e dá uma bicada na água.
    "idle": animation({0: PERCHED, 20: {"head": (0, 22, 0)}, 40: {"head": (0, -18, 0), "leftLeg": O}, 56: {"head": (16, 0, 0), "body": (10, 0, 0)}, 60: {"head": (86, 0, 0), "body": (28, 0, 0), "jaw": (16, 0, 0)},
                       63: {"head": (80, 0, 0), "body": (26, 0, 0), "jaw": O}, 72: {"head": (-16, 0, 0), "body": O}, 90: PERCHED}, loop=True),
    "walk": animation({0: stride(1), 6: {"head": (-8, 0, 0)}, 12: stride(-1), 18: {"head": (-8, 0, 0)}, 24: stride(1)}, loop=True),
    "glide": animation({0: {**BIRD, **spread_wings(18, 8), "body": (14, 0, 0), "head": (-24, 0, 0), "rightLeg": (66, 0, 0), "leftLeg": (60, 0, 0)}, 7: spread_wings(-26, -14), 14: spread_wings(18, 8)}, loop=True),
    "death": animation({0: PERCHED, 6: {**spread_wings(40, 20), "head": (-30, 0, 0)}, 18: {"root": (0, 0, 86), "root.pos": (0, 2, 0), "head": (30, 0, 0), **spread_wings(-10, -10), "rightLeg": (30, 0, 0)}}, hold=True),
}

STANDING = {**CROUCH, "saddle": O}


def gallop(front, back, body, high):
    """Os dois lados quase juntos, um pouco defasados."""
    return {"rightFront": (front, 0, 0), "leftFront": (front - 12, 0, 0), "rightBack": (back, 0, 0), "leftBack": (back + 12, 0, 0),
            "body": (body, 0, 0), "head": (-body * 1.5, 0, 0), "root.pos": (0, high, 0)}


HORSE = {
    "idle": animation({0: STANDING, 20: {"head": (4, 8, 0), "tail": (0, 0, 16)}, 34: {"tail": (0, 0, -16), "head": (30, 0, 0)}, 52: {"head": (36, 0, 0), "jaw": (12, 0, 0), "rightFront": (-22, 0, 0)},
                       58: {"rightFront": (12, 0, 0)}, 64: {"rightFront": O}, 80: STANDING}, loop=True),
    "walk": animation({0: pace(1, 26), 6: {"root.pos": (0, 0.7, 0), "head": (6, 0, 0)}, 12: pace(-1, 26), 18: {"root.pos": (0, 0.7, 0), "head": (6, 0, 0)}, 24: pace(1, 26)}, loop=True),
    # A cauda fica reta para trás, levada pelo vento.
    "run": animation({0: {**STANDING, **gallop(50, -46, 6, 0), "tail": (52, 0, 0)}, 3: {"root.pos": (0, 3, 0)}, 6: {**gallop(-60, 50, -6, 1), "tail": (64, 6, 0)}, 9: {"root.pos": (0, 0.5, 0)},
                      12: {**gallop(50, -46, 6, 0), "tail": (52, 0, 0)}}, loop=True),
    "jump": animation({0: {**STANDING, **legs(-64, 44), "body": (-10, 0, 0), "head": (-8, 0, 0), "tail": (60, 0, 0)}, 10: {**legs(-56, 52), "tail": (70, 0, 0)}, 20: {**legs(-64, 44), "tail": (60, 0, 0)}}, loop=True),
    "rear": animation({0: {**STANDING, "root": (-38, 0, 0), "root.pos": (0, 3, 5), "head": (26, 0, 0), "jaw": (18, 0, 0), "rightFront": (-60, 0, 0), "leftFront": (-30, 0, 0), "rightBack": (38, 0, 0), "leftBack": (38, 0, 0)},
                       5: {"rightFront": (-26, 0, 0), "leftFront": (-66, 0, 0)}, 10: {"rightFront": (-60, 0, 0), "leftFront": (-30, 0, 0)}}, loop=True),
    "death": BEAST["death"],
}

LOW = {**CROUCH, "tail2": O}


def slither(side):
    """O corpo ondula para um lado, a cauda para o outro."""
    return {**LOW, "body": (0, side * 11, 0), "head": (0, side * -16, 0), "tail": (0, side * -24, 0), "tail2": (0, side * 34, 0),
            "rightFront": (0, side * 34, 0), "leftFront": (0, side * 34, 0), "rightBack": (0, side * -34, 0), "leftBack": (0, side * -34, 0)}


LIZARD = {
    "idle": animation({0: LOW, 16: {"root.pos": (0, 0.5, 0), "head": (-14, 0, 0)}, 22: {"root.pos": O}, 28: {"root.pos": (0, 0.5, 0)}, 34: {"root.pos": O, "head": (-14, 24, 0), "tail2": (0, 24, 0)},
                       48: {"head": (0, -20, 0), "tail2": (0, -24, 0), "jaw": (20, 0, 0)}, 60: LOW}, loop=True),
    "walk": animation({0: slither(1), 4: slither(-1), 8: slither(1)}, loop=True),
    "death": animation({0: LOW, 6: {"root.pos": (0, 3, 0), "tail": (30, 0, 0)}, 14: {"root": (0, 0, 180), "root.pos": (0, 6, 0), "tail": O, "tail2": (0, 30, 0), "rightFront": (0, 0, -30), "leftFront": (0, 0, 30)}}, hold=True),
}

ALOFT = {**BIRD, "rightLeg": (56, 0, 0), "leftLeg": (56, 0, 0)}
TUCKED = {"rightWing": (0, 62, -10), "leftWing": (0, -62, 10), "rightTip": (0, 24, 0), "leftTip": (0, -24, 0)}

RAPTOR = {
    "idle": animation({0: {**ALOFT, **spread_wings(34, 14), "body": (-12, 0, 0), "head": (12, 0, 0)}, 4: {**spread_wings(-30, -20), "root.pos": (0, 1.6, 0)}, 9: {**spread_wings(34, 14), "root.pos": O}}, loop=True),
    # Três batidas e um planeio inclinado.
    "walk": animation({0: {**ALOFT, **spread_wings(30, 16)}, 4: {**spread_wings(-26, -18), "root.pos": (0, 1, 0)}, 8: {**spread_wings(30, 16), "root.pos": O}, 12: {**spread_wings(-26, -18), "root.pos": (0, 1, 0)},
                       17: {**spread_wings(8, 6), "root": O, "root.pos": O, "tail": O}, 26: {**spread_wings(10, 8), "root": (0, 0, 16), "tail": (0, 0, -12)}, 36: {**ALOFT, **spread_wings(30, 16)}}, loop=True),
    "talons": animation({0: {**ALOFT, **spread_wings(20, 8)}, 7: {"body": (-52, 0, 0), "head": (44, 0, 0), "root.pos": (0, 3, 2), **spread_wings(56, 24), "rightLeg": (-30, 0, 0), "leftLeg": (-30, 0, 0)},
                         10: {"body": (-40, 0, 0), "root.pos": (0, 0, -4), **spread_wings(-14, -10), "rightLeg": (-84, 0, 0), "leftLeg": (-84, 0, 0), "jaw": (30, 0, 0)}, 13: {"root.pos": (0, 0, -3)}, 22: {**ALOFT, **spread_wings(20, 8)}}),  # 10
    "dive": animation({0: {**ALOFT, **spread_wings(40, 16)}, 4: spread_wings(-34, -20), 8: {**spread_wings(44, 18), "body": (-26, 0, 0)}, 12: {"body": (-34, 0, 0), "head": (30, 0, 0), **spread_wings(60, 20), "jaw": (34, 0, 0)},
                       15: {"body": (38, 0, 0), "head": (-22, 0, 0), "jaw": O, "tail": (-14, 0, 0), **TUCKED}, 28: {"body": (34, 0, 0), **TUCKED}, 32: {"body": (-30, 0, 0), "head": (20, 0, 0), "tail": O, **spread_wings(48, 20)}, 40: {**ALOFT, **spread_wings(34, 14)}}),  # 14 a 28
    "death": animation({0: {**ALOFT, **spread_wings(30, 10)}, 8: {"root": (40, 60, 60), **spread_wings(70, 30)}, 18: {"root": (0, 100, 170), "root.pos": (0, 8, 0), **spread_wings(-8, 20), "head": (30, 20, 0)}}, hold=True),
}

SWINE = {
    "idle": animation({0: CROUCH, 12: {"head": (22, 8, 0)}, 18: {"head": (26, -6, 0), "jaw": (10, 0, 0)}, 24: {"head": (22, 8, 0), "jaw": O}, 40: {"head": (-8, 0, 0), "tail": (0, 20, 0)}, 46: {"tail": (0, -20, 0)}, 60: CROUCH}, loop=True),
    "walk": animation({0: pace(1, 30, 3), 4: {"root.pos": (0, 0.6, 0), "head": (8, 0, 0)}, 9: pace(-1, 30, 3), 13: {"root.pos": (0, 0.6, 0), "head": (8, 0, 0)}, 18: pace(1, 30, 3)}, loop=True),
    "run": animation({0: {**CROUCH, **gallop(44, -40, 5, 0)}, 4: {**gallop(-46, 42, -5, 1.6)}, 8: {**CROUCH, **gallop(44, -40, 5, 0)}}, loop=True),
    "gore": animation({0: CROUCH, 5: {"head": (38, 26, 0), "body": (6, 8, 0), "root.pos": (0, -1, 2), "rightFront": (18, 0, 0), "leftFront": (18, 0, 0)},
                       8: {"head": (-34, -22, 14), "body": (-10, -10, 0), "root.pos": (0, 1, -5), "jaw": (12, 0, 0), "rightFront": (-20, 0, 0), "leftFront": (-20, 0, 0)}, 11: {"head": (-30, -24, 14), "root.pos": (0, 0, -4)}, 18: CROUCH}),  # 8
    # Raspa o chão duas vezes e corre de cabeça baixa.
    "stampede": animation({0: CROUCH, 3: {"head": (26, 0, 0), "rightFront": (-34, 0, 0), "body": (4, 0, 0)}, 6: {"rightFront": (30, 0, 0)}, 8: {"rightFront": (-34, 0, 0)}, 11: {"rightFront": (30, 0, 0), "root.pos": (0, -1, 3)},
                           14: {"head": (32, 0, 0), "root.pos": O, **legs(44, -40)}, 17: legs(-46, 42), 20: legs(44, -40), 23: legs(-46, 42), 26: legs(44, -40), 29: legs(-46, 42), 32: {"head": (-16, 0, 0), **legs(22, -20)}, 40: CROUCH}),  # 14 a 32
    "death": BEAST["death"],
}

SLUMPED = {**STAND, "rightArm": (-8, 0, 6), "leftArm": (4, 0, -10), "rightFore": (-14, 0, 0), "leftFore": O, "leftHand": O, "head": (6, 0, -6), "body": (6, 0, 3)}


def limp(drag):
    """Um passo firme e outro arrastado, com o corpo caindo para o lado."""
    return {**SLUMPED, "rightLeg": (-30 if drag else 26, 0, 0), "leftLeg": (22 if drag else -14, 0, 0), "leftShin": (18 if drag else 0, 0, 0), "body": (8, 6 if drag else -6, 11 if drag else -2),
            "rightArm": (18 if drag else -26, 0, 8), "root.pos": (0, -1.4 if drag else 0, 0)}


BROKEN = {
    # Tranca, treme e volta.
    "idle": animation({0: SLUMPED, 30: {"body": (9, 0, 4), "head": (10, 10, -6)}, 46: {"head": (10, 10, -6)}, 47: {"head": (4, -14, 8), "leftArm": (-20, 0, -26)}, 49: {"head": (8, 4, -10), "leftArm": (6, 0, -8)}, 51: {"head": (4, -10, 6), "leftArm": (-14, 0, -20)}, 54: {"head": (6, 0, -6), "leftArm": (4, 0, -10)}, 70: SLUMPED}, loop=True),
    "walk": animation({0: limp(False), 11: {"root.pos": (0, 1, 0)}, 16: limp(True), 24: {"root.pos": (0, -0.6, 0)}, 32: limp(False)}, loop=True),
    "hook": animation({0: SLUMPED, 8: {"rightArm": (-60, 74, 30), "rightFore": (-30, 0, 0), "body": (-4, -46, 0), "head": (0, 36, 0), "rightLeg": (16, 0, 0)},
                       12: {"rightArm": (-76, -50, 0), "rightFore": (-8, 0, 0), "body": (14, 44, 0), "head": (0, -30, 0), "root.pos": (0, -1, -3), "leftLeg": (-26, 0, 0)}, 16: {"rightArm": (-70, -60, 0), "body": (12, 48, 0)}, 24: SLUMPED}),  # 12
    "pound": animation({0: SLUMPED, 10: {"rightArm": (-176, 0, 10), "rightFore": (-20, 0, 0), "body": (-22, -14, 0), "head": (14, 0, 0), "leftArm": (-40, 0, -40), "root.pos": (0, 1, 2)}, 13: {"body": (-26, -14, 0)},
                        16: {"rightArm": (-52, -10, 0), "rightFore": O, "body": (46, 8, 0), "head": (-30, 0, 0), "leftArm": (30, 0, -30), "root.pos": (0, -4, -3), "rightLeg": (-46, 0, 0), "rightShin": (50, 0, 0), "leftLeg": (22, 0, 0)},
                        23: {"rightArm": (-50, -10, 0), "body": (44, 8, 0), "root.pos": (0, -4, -3)}, 32: SLUMPED}),  # 16
    # Abre o peito, treme enquanto carrega e solta.
    "arc": animation({0: SLUMPED, 8: {"body": (-16, 0, 0), "rightArm": (20, 0, 60), "leftArm": (20, 0, -60), "head": (-12, 0, 0)}, 11: {"body": (-18, 3, 0)}, 13: {"body": (-18, -3, 0)}, 15: {"body": (-20, 3, 0)}, 17: {"body": (-22, -3, 0)},
                      20: {"body": (16, 0, 0), "rightArm": (40, 0, 50), "leftArm": (40, 0, -50), "head": (-8, 0, 0), "root.pos": (0, -1, 2)}, 25: {"body": (14, 0, 0)}, 34: SLUMPED}),  # 20
    # Desmonta para a frente, em duas etapas.
    "death": animation({0: SLUMPED, 6: {"body": (20, 0, 14), "rightLeg": (-40, 0, 0), "rightShin": (80, 0, 0), "leftLeg": (-40, 0, 0), "leftShin": (80, 0, 0), "root.pos": (0, -5, 0)}, 11: {"body": (20, 0, 14)},
                        18: {"root": (78, 0, 0), "root.pos": (0, 3, 4), "body": O, "head": (-30, 20, 0), "rightArm": (-150, 0, 20), "rightLeg": O, "leftLeg": O, "rightShin": O, "leftShin": O}}, hold=True),
}

READY = {**STAND, "leftHand": O, "leftArm": (-34, 0, -8), "leftFore": (-24, 0, 0), "body": (4, 14, 0), "head": (0, -14, 0)}


def sneak(side):
    return {**step(side), "leftHand": O, "leftArm": (-40 + side * 8, 0, -8), "leftFore": (-30, 0, 0), "body": (12, side * 5, 0), "head": (-10, 0, 0)}


ARCHER = {
    "idle": animation({0: READY, 24: {"body": (6, 18, 0), "head": (-4, -8, 0), "leftArm": (-30, 0, -8)}, 44: {"head": (0, -36, 0)}, 60: READY}, loop=True),
    "walk": animation({0: sneak(1), 4: {"root.pos": (0, 0.8, 0)}, 8: sneak(-1), 12: {"root.pos": (0, 0.8, 0)}, 16: sneak(1)}, loop=True),
    "bash": animation({0: READY, 5: {"leftArm": (-70, 60, 0), "leftFore": (-60, 0, 0), "body": (-4, 46, 0), "head": (0, -40, 0)}, 8: {"leftArm": (-84, -44, 0), "leftFore": (-6, 0, 0), "body": (12, -40, 0), "head": (0, 34, 0), "root.pos": (0, 0, -3)},
                       11: {"leftArm": (-80, -48, 0), "body": (10, -42, 0)}, 18: READY}),  # 8
    # Tira a flecha, puxa até o queixo e solta. O corpo fica de lado e o arco, em pé.
    "shoot": animation({0: READY, 5: {"rightArm": (-190, 0, -20), "rightFore": (-50, 0, 0), "body": (0, 20, 0), "head": (0, -20, 0)}, 10: {"leftArm": (-90, -40, 0), "leftFore": O, "rightArm": (-88, -30, 0), "rightFore": (-20, 0, 0), "body": (0, 40, 0), "head": (0, -40, 0)},
                        16: {"leftArm": (-90, -40, 0), "rightArm": (-84, 30, 0), "rightFore": (-90, 0, 0), "body": (-4, 46, 0), "head": (0, -46, 0), "rightLeg": (12, 0, 0), "leftLeg": (-14, 0, 0)}, 19: {"rightArm": (-84, 32, 0), "body": (-4, 46, 0)},
                        20: {"rightArm": (-70, 70, 0), "rightFore": (-40, 0, 0), "leftArm": (-94, -40, 0)}, 24: {"rightArm": (-66, 70, 0), "leftArm": (-88, -40, 0)}, 30: READY}),  # 20
    "death": animation({0: READY, 4: {"body": (-30, 0, 0), "head": (-40, 0, 0), "leftArm": (-20, 0, -60), "rightArm": (-20, 0, 60)}, 9: {"body": (20, 20, 0), "head": (30, 0, 0)},
                        18: {"root": (80, 20, 0), "root.pos": (0, 2, 0), "body": O, "head": (0, 60, 0), "leftArm": (-150, 0, -30), "rightArm": (-120, 0, 40)}}, hold=True),
}


def shuffle(side):
    return {**CROUCH, "rightFront": (side * 36, 0, 0), "leftFront": (side * -36, 0, 0), "rightBack": (side * -36, 0, 0), "leftBack": (side * 36, 0, 0), "body": (3, 0, side * 5), "head": (0, 0, side * -5)}


def swelling(frames, scales):
    """Junta a uma animação o tamanho do corpo em cada tick."""
    for bone, sizes in scales.items():
        frames["bones"].setdefault(bone, {})["scale"] = {f"{tick / 20:.4g}": {"vector": [size] * 3, "easing": "easeInSine"} for tick, size in sizes.items()}
    return frames


FUSE = {
    "idle": animation({0: CROUCH, 24: {"head": (0, 20, 0)}, 40: {"head": (-6, -16, 0), "body": (1, 0, 0)}, 60: CROUCH}, loop=True),
    "walk": animation({0: shuffle(1), 5: {"root.pos": (0, 0.6, 0)}, 10: shuffle(-1), 15: {"root.pos": (0, 0.6, 0)}, 20: shuffle(1)}, loop=True),
    # Incha em dois arrancos, tremendo cada vez mais.
    "burst": swelling(animation({0: CROUCH, 8: {"body": (6, 0, 0), "head": (18, 0, 0), **legs(-14, 14)}, 14: {"body": (4, 0, 3)}, 17: {"body": (4, 0, -3)}, 20: {"body": (0, 0, 4), "head": (0, 0, 0)}, 22: {"body": (0, 0, -5)}, 24: {"body": (-4, 0, 5)},
                                 26: {"body": (-6, 0, -6)}, 28: {"body": (-10, 0, 6), "head": (-30, 0, 0)}, 30: {"body": (-12, 0, 0), "head": (-40, 0, 0)}, 34: CROUCH}),
                      {"body": {0: 1, 8: 0.94, 14: 1.14, 18: 1.08, 30: 1.42, 34: 1}}),  # 30
    "death": BEAST["death"],
}

ANIMATIONS = {"ram": RAM, "heron": WADER, "horse": HORSE, "lizard": LIZARD, "falcon": RAPTOR, "boar": SWINE, "golem": BROKEN, "archer": ARCHER, "creeper": FUSE}
