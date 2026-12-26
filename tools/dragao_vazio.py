"""O Dragão do Vazio: modelo e a arma que ele deixa. Chamado por gerar_chefes.py.

As poses não são animações gravadas: DragonBody (Java) dobra os ossos no servidor e no cliente com a mesma conta, para os golpes
acertarem onde o corpo aparece. Os pivôs daqui e os de lá precisam ser iguais.
"""

import math

from modelagem import Material, Model, ramp

HIDE = Material("void_hide", ramp("#07050f", "#120d20", "#1f1735", "#30244f", "#483870"), "rock", veins="#7a2cc8")
SCALE = Material("void_scale", ramp("#0b0916", "#1a1430", "#2c224c", "#43356c", "#665494"), "metal")
BELLY = Material("void_belly", ramp("#1c1030", "#331c50", "#502c74", "#74449c", "#a06cc8"), "leather")
SKIN = Material("void_membrane", ramp("#140822", "#260f3c", "#3c1a5a", "#57287c", "#7a3ca6"), "leather")
HORN = Material("void_horn", ramp("#3a3448", "#6a627c", "#9e96b0", "#cdc6da", "#f4f0ff"), "bone")
CORE = Material("void_core", ramp("#8a1cd8", "#d25cff", "#f2b4ff", "#ffffff"), "glow", glow=True)
RIFT = Material("void_rift", ramp("#2c50e0", "#5ca0ff", "#a8dcff", "#ffffff"), "glow", glow=True)
STEEL = Material("dusk_steel", ramp("#12101c", "#2a2440", "#4a4068", "#786c9c", "#b4a8d8"), "metal")
GOLD = Material("dusk_gold", ramp("#5a3c10", "#946820", "#cc9c38", "#f0cc68", "#fff2b8"), "metal")

NECK = 5
NECK_STEP = 11
TAIL = 8
TAIL_STEP = 12

BONES = {
    "body": (None, (0, 36, 0)),
    **{f"neck{i}": ("body" if i == 1 else f"neck{i - 1}", (0, 44, -24 - (i - 1) * NECK_STEP)) for i in range(1, NECK + 1)},
    "head": (f"neck{NECK}", (0, 44, -24 - NECK * NECK_STEP)),
    "jaw": ("head", (0, 40, -83)),
    **{f"tail{i}": ("body" if i == 1 else f"tail{i - 1}", (0, 42, 26 + (i - 1) * TAIL_STEP)) for i in range(1, TAIL + 1)},
    **{f"{side}Wing": ("body", (x * 10, 50, -12)) for side, x in (("right", -1), ("left", 1))},
    **{f"{side}Tip": (f"{side}Wing", (x * 50, 50, -12)) for side, x in (("right", -1), ("left", 1))},
    **{f"{side}Arm": ("body", (x * 13, 36, -17)) for side, x in (("right", -1), ("left", 1))},
    **{f"{side}Fore": (f"{side}Arm", (x * 16, 19, -13)) for side, x in (("right", -1), ("left", 1))},
    **{f"{side}Leg": ("body", (x * 12, 36, 18)) for side, x in (("right", -1), ("left", 1))},
    **{f"{side}Shin": (f"{side}Leg", (x * 15, 18, 13)) for side, x in (("right", -1), ("left", 1))},
}


def void_dragon():
    m = Model()

    def on(bone, x, y, z, w, h, d, material, rotation=None, origin=None):
        m.center(x, y, z, w, h, d, material, rotation, origin, bone)

    # Tronco: peito largo, cintura fina, ventre em placas e o coração à mostra.
    on("body", 0, 24, -13, 28, 26, 26, HIDE)
    on("body", 0, 27, 6, 23, 22, 18, HIDE)
    on("body", 0, 26, 19, 26, 21, 16, HIDE)
    for i in range(6):
        on("body", 0, 22.6 + (2.6 if i in (2, 3) else 0), -22 + i * 8, 18 - abs(i - 1) * 1.4, 4, 7, BELLY)
    on("body", 0, 27, -26.6, 13, 15, 3, CORE)
    for x in (-1, 1):
        on("body", x * 6.4, 26, -27.4, 3, 19, 3.4, SCALE, ("z", 14 * x))
        on("body", x * 4, 29, -28.2, 8, 2, 2, HORN, ("z", 30 * x))
        on("body", x * 4, 35, -28.2, 8, 2, 2, HORN, ("z", 30 * x))
        # Fendas de luz nos flancos e placas nos ombros e nas ancas.
        for z, tall in ((-15, 12), (-8, 9), (4, 8), (12, 6)):
            on("body", x * (14 if z < 0 else 11.6), 32, z, 1.2, tall, 2, CORE, ("x", 20))
        on("body", x * 13, 42, -14, 7, 9, 20, SCALE, ("z", 24 * x))
        on("body", x * 12, 38, 19, 6, 10, 15, SCALE, ("z", 18 * x))
    for i in range(8):
        tall = 9 - abs(i - 2) * 0.9
        on("body", 0, 48, -21 + i * 6.6, 3.4, tall, 5, HORN if i % 2 else SCALE, ("x", -28))

    # Pescoço e cauda afinam, com espinhos e luz entre as placas.
    for i in range(1, NECK + 1):
        z = -24 - (i - 1) * NECK_STEP - NECK_STEP / 2
        size = 17 - i * 1.1
        on(f"neck{i}", 0, 44 - size / 2, z, size, size, NECK_STEP + 3, HIDE)
        on(f"neck{i}", 0, 43 - size / 2, z, size * 0.66, 3, NECK_STEP + 1, BELLY)
        on(f"neck{i}", 0, 43 + size / 2, z + 1, size * 0.72, 3, NECK_STEP - 2, SCALE)
        on(f"neck{i}", 0, 44 + size / 2, z + 2, 2.6, 6.6, 4.4, HORN, ("x", -30))
        for x in (-1, 1):
            on(f"neck{i}", x * size / 2, 42, z, 1, 3.4, 6, CORE)
    for i in range(1, TAIL + 1):
        z = 26 + (i - 1) * TAIL_STEP + TAIL_STEP / 2
        size = 17 - i * 1.6
        on(f"tail{i}", 0, 42 - size / 2, z, size, size, TAIL_STEP + 3, HIDE)
        on(f"tail{i}", 0, 41 + size / 2, z, size * 0.7, 2.6, TAIL_STEP - 2, SCALE)
        on(f"tail{i}", 0, 42 + size / 2, z, 2.4, 6.4 - i * 0.4, 4.4, HORN, ("x", -30))
        if i % 2:
            for x in (-1, 1):
                on(f"tail{i}", x * size / 2, 40.6, z, 1, 2.8, 6, CORE)
    # Ponta em lâmina.
    end = 26 + TAIL * TAIL_STEP
    on(f"tail{TAIL}", 0, 40.6, end + 6, 22, 2, 10, HORN, ("y", 0))
    on(f"tail{TAIL}", 0, 40.6, end + 14, 13, 2, 9, HORN)
    on(f"tail{TAIL}", 0, 40.6, end + 21, 5, 2, 8, HORN)
    on(f"tail{TAIL}", 0, 41.2, end + 9, 3, 2.2, 22, CORE)

    # Cabeça comprida, com seis chifres em coroa, um para cada reino que ela quer apagar.
    z = -24 - NECK * NECK_STEP
    on("head", 0, 38, z - 7, 16, 13, 16, HIDE)
    on("head", 0, 41, z - 22, 12, 7.6, 17, HIDE)
    on("head", 0, 47.6, z - 21, 8, 2.4, 17, SCALE)
    on("head", 0, 42.4, z - 31, 9, 4.6, 3, SCALE)
    on("head", 0, 50.6, z - 6, 10, 2.6, 13, SCALE)
    on("jaw", 0, 36.4, z - 19, 11, 3.8, 21, HIDE)
    on("jaw", 0, 35.4, z - 17, 7, 1.8, 15, BELLY)
    on("jaw", 0, 40, z - 16, 6.4, 0.8, 16, CORE)
    for x in (-1, 1):
        on("head", x * 7.4, 45.4, z - 12.6, 2, 3, 5.4, RIFT, ("y", 14 * x))
        on("head", x * 7.2, 48.2, z - 12.6, 3.6, 1.8, 8, HORN, ("z", -20 * x))
        on("head", x * 3, 45, z - 32.4, 1.6, 1.4, 1, CORE)
        for i in range(5):
            on("head", x * 5.4, 38.2, z - 29 + i * 3.4, 1.4, 3.6 if i else 5, 1.4, HORN)
            on("jaw", x * 4.8, 39.8, z - 27.4 + i * 3.4, 1.3, 2.8 if i else 4.4, 1.3, HORN)
        # Três chifres de cada lado: o de cima é o maior.
        for spread, up, length, low in ((4, 30, 20, 50), (7, 8, 16, 46), (7.6, -16, 11, 41)):
            on("head", x * spread, low, z + length / 2 - 1, 3.6, 3.6, length, HORN, ("x", -up), (x * spread, low + 1.8, z - 1))
            # A ponta nasce onde a base acaba, um pouco para dentro dela, e curva para trás.
            angle = math.radians(up)
            high, back = low + 1.8 + (length - 1.5) * math.sin(angle), z - 1 + (length - 1.5) * math.cos(angle)
            on("head", x * spread, high - 1.1, back + length * 0.35, 2.2, 2.2, length * 0.7, HORN, ("x", -up * 0.45), (x * spread, high, back))
        on("head", x * 8.6, 40, z + 3, 1, 10, 9, SKIN, ("y", 34 * x))

    # Asas: braço, três dedos e a pele entre eles, com veios de luz.
    for side, x in (("right", -1), ("left", 1)):
        wing, tip = f"{side}Wing", f"{side}Tip"
        m.box((x * 9, 47, -15), (x * 50, 53, -9), HIDE, bone=wing)
        m.box((x * 12, 51.4, -16), (x * 46, 54, -8), SCALE, bone=wing)
        m.box((x * 47, 46, -17), (x * 53, 54, -7), SCALE, bone=wing)
        m.box((x * 49, 49, -27), (x * 52, 52, -16), HORN, ("x", 20), (x * 50, 50, -16), wing)
        for i, deep in enumerate((30, 34, 38, 43)):
            m.box((x * (10 + i * 10), 49.4, -10), (x * (20 + i * 10), 50.4, -10 + deep), SKIN, bone=wing)
        for start in (22, 38):
            m.box((x * start, 49, -10), (x * (start + 1.6), 50.8, 22), HORN, bone=wing)
        m.box((x * 30, 49.2, -8), (x * 31, 50.7, 20), CORE, bone=wing)
        m.box((x * 50, 47.6, -14.6), (x * 96, 52, -10), HIDE, bone=tip)
        m.box((x * 95, 48.4, -14), (x * 106, 51, -10.6), HORN, bone=tip)
        for i, deep in enumerate((42, 38, 32, 24, 14)):
            m.box((x * (50 + i * 10), 49.4, -11), (x * (60 + i * 10), 50.4, -11 + deep), SKIN, bone=tip)
        for angle, length in ((8, 48), (38, 48), (64, 46)):
            m.box((x * 50, 48.8, -12.6), (x * (50 + length), 51, -10), HORN, ("y", -x * angle), (x * 50, 50, -12), tip)
        for angle, length in ((22, 40), (50, 40)):
            m.box((x * 53, 49.1, -11.6), (x * (50 + length), 50.8, -10.8), CORE, ("y", -x * angle), (x * 50, 50, -12), tip)

        # Pernas da frente e de trás.
        arm, fore, leg, shin = f"{side}Arm", f"{side}Fore", f"{side}Leg", f"{side}Shin"
        on(arm, x * 15, 17, -15, 10, 22, 12, HIDE)
        on(arm, x * 17.6, 25, -15, 6, 13, 13, SCALE)
        on(fore, x * 16, 3, -15, 8, 18, 9, HIDE)
        on(fore, x * 16.4, 8, -19.4, 6, 10, 2, SCALE)
        on(fore, x * 16, 0, -18, 11, 4.4, 13, SCALE)
        on(fore, x * 16, 16, -8.6, 3, 4, 6, HORN, ("x", 20))
        on(leg, x * 14, 16, 16, 12, 24, 17, HIDE)
        on(leg, x * 18.4, 22, 17, 4, 15, 14, SCALE)
        on(shin, x * 15, 3, 18, 8, 17, 9, HIDE)
        on(shin, x * 15, 0, 14, 12, 4.4, 16, SCALE)
        for toe in (-4, 0, 4):
            on(fore, x * 16 + toe, 0, -26.4, 2.6, 3, 7, HORN)
            on(shin, x * 15 + toe, 0, 4, 2.8, 3, 7, HORN)
    m.bones = BONES
    return m


def dragons_dusk():
    """Montante feito do chifre do dragão, com uma asa na guarda e uma pedra na cor de cada reino."""
    m = Model()
    c = 8
    m.center(c, -7, c, 1.8, 10, 1.8, HIDE).center(c, -9, c, 2.8, 2.4, 2.8, GOLD).center(c, -9.4, c, 1.6, 1.6, 3.2, CORE, ("z", 45))
    for y in (-5.4, -2.6, 0.2):
        m.center(c, y, c, 2.2, 0.7, 2.2, GOLD)
    m.center(c, 3, c, 7, 2.6, 3, STEEL).center(c, 3.4, c, 3, 3, 3.6, CORE, ("z", 45))
    for x in (-1, 1):
        m.center(c + x * 5, 3.6, c, 5, 1.8, 2.2, HORN, ("z", 22.5 * x))
        m.center(c + x * 8, 5.6, c, 4.4, 1.3, 1.6, HORN, ("z", 45 * x))
        for i, (reach, low) in enumerate(((6.6, 4.4), (5.2, 6.2), (3.8, 8))):
            m.center(c + x * (reach / 2 + 1.2), low, c, reach, 2, 0.7, SKIN, ("z", 22.5 * x))
    # Lâmina larga: miolo de luz, dois gumes de aço e espinhos nas costas.
    for i in range(7):
        y = 5.6 + i * 3.5
        width = 5.8 - i * 0.42
        m.center(c, y, c, width, 3.6, 1.5, STEEL).center(c, y, c, width + 1.2, 3.2, 0.6, HORN)
        m.center(c, y + 0.2, c, 1.1, 3, 1.9, CORE)
    m.center(c, 29.4, c, 2.9, 2, 1.2, STEEL).center(c, 30, c, 1.6, 1.9, 0.8, HORN)
    for i, color in enumerate(("#8fd8ff", "#ff9c3c", "#ffd84a", "#7ce05c", "#ff4a3a", "#f0a8ff")):
        gem = Material(f"dusk_gem_{i}", ramp(color, color, "#ffffff"), "glow", glow=True)
        m.center(c + (-1.7 if i % 2 else 1.7), 7.6 + (i // 2) * 5.4, c, 1.1, 1.1, 2.1, gem, ("z", 45))
    return m, dict(scale=1.05, first=0.75, grip=-1)
