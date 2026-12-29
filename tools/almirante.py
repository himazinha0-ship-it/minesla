"""O Almirante Afogado, boss que sai da pesca, e a âncora dele. Não roda sozinho: quem usa é ``gerar_chefes.py``.

Tem os mesmos ossos dos bosses de pé, então divide as animações deles. Medidas em pixels, de frente para -z.
"""
from conteudo import BONE, DARK, GOLD, LEATHER
from corpo_chefe import C, Rig, skull
from modelagem import Material, Model, ramp

COAT = Material("admiral_coat", ramp("#07121e", "#0f2438", "#1a3a54", "#2a5672", "#457a92"), "cloth")
TRIM = Material("drowned_gold", ramp("#4a3a12", "#7c6420", "#b09234", "#d8bc58", "#f4e298"), "metal")
CORRODED = Material("corroded_iron", ramp("#1c2a2c", "#33474a", "#4e6a6a", "#6f908a", "#9cbcae"), "metal")
BARNACLE = Material("barnacle", ramp("#6a6450", "#948c72", "#beb698", "#e0dabe", "#faf6e2"), "bone")
WEED = Material("seaweed", ramp("#0c2416", "#174026", "#266038", "#3e864c", "#64ac66"), "cloth")
TENTACLE = Material("tentacle", ramp("#143c3e", "#1f5c5a", "#2f807a", "#4ca89c", "#7cd0be"), "leather")
GHOST = Material("ghost_light", ramp("#14a890", "#3cd8c0", "#a0fcec", "#f0fffc"), "glow", glow=True)
ROPE = Material("wet_rope", ramp("#3c2e1c", "#5c482c", "#7e6640", "#a08658", "#c2a878"), "cloth")


def wreck_anchor():
    m = Model()
    # Cabo com corda, e a argola com o elo da corrente que arrebentou.
    m.center(C, -9, C, 2.2, 28, 2.2, CORRODED)
    for y in (-6.4, -3.6, -0.8):
        m.center(C, y, C, 3, 1.8, 3, ROPE)
    m.center(C, -10.4, C, 5, 1.4, 1.6, CORRODED).center(C, -13.6, C, 5, 1.4, 1.6, CORRODED)
    m.mirror_x((C - 2.8, -13, C - 0.8), (C - 1.4, -9.6, C + 0.8), CORRODED)
    m.center(C, -15.8, C, 1.2, 3.4, 2.8, CORRODED)
    # Cepo de madeira do navio.
    m.center(C, 2.4, C, 15, 2.4, 2.6, LEATHER).mirror_x((C - 8.4, 2, C - 1.7), (C - 6, 5.2, C + 1.7), TRIM)
    # Os braços da âncora fazem a lâmina.
    m.center(C, 17, C, 5.4, 6, 4, CORRODED).center(C, 18.2, C, 2.6, 2.6, 4.8, GHOST, ("z", 45))
    m.mirror_x((C - 8.6, 16.4, C - 1.6), (C - 1.6, 20.2, C + 1.6), CORRODED, ("z", 22.5))
    m.mirror_x((C - 13.2, 11.8, C - 1.4), (C - 7, 15.2, C + 1.4), CORRODED, ("z", 45))
    m.mirror_x((C - 14.6, 6.4, C - 1), (C - 11.8, 12.4, C + 1), CORRODED)
    m.mirror_x((C - 15.6, 9.6, C - 2.4), (C - 10.2, 11.4, C + 2.4), TRIM, ("z", 45))
    m.center(C, 22.6, C, 3, 3, 2.2, CORRODED, ("z", 45))
    # O que o fundo do mar deixou.
    for x, y, z in ((-4.4, 18.6, -1.8), (5.8, 17, 1.6), (1.4, 9, -1.2), (-1.2, 13, 1.2), (-11.6, 13, -1.4)):
        m.center(C + x, y, C + z, 2, 1.8, 1.6, BARNACLE)
    for x, low, tall in ((-6, 10.4, 6), (3.4, 11, 6), (8.4, 8, 6)):
        m.center(C + x, low, C + 0.6, 1.2, tall, 0.5, WEED)
    return m, dict(scale=1.05, first=0.42, grip=-4)


def drowned_admiral():
    r = Rig(leg=26, torso=25, shoulder=13, arm=29, hip=5.4)
    top = r.top
    # Uma bota de cano alto e uma perna de pau.
    r.limb(5.4, 13, 27, 6.4, COAT, "Leg")
    r.on("rightShin", -5.4, 0, 0, 7.2, 13, 7.2, LEATHER).on("rightShin", -5.4, 11, 0, 8.6, 3, 8.6, DARK).on("rightShin", -5.4, 0, -2.4, 8, 3, 9, DARK)
    r.on("leftShin", 5.4, 10, 0, 6.4, 4, 6.4, TRIM).on("leftShin", 5.4, 0, 0, 3.4, 11, 3.4, LEATHER).on("leftShin", 5.4, 3, 0, 4.4, 1.6, 4.4, CORRODED)
    # Costelas à mostra sob a casaca, com a luz do afogado dentro.
    r.on("body", 0, 24, 0, 14, 5, 9, COAT).on("body", 0, 28, 0, 15, 2.6, 10, LEATHER).on("body", 0, 27.4, -5.2, 5, 4, 1.4, TRIM)
    r.on("body", 0, 30, 0.6, 11, 17, 7, DARK).on("body", 0, 33, -2.4, 6, 11, 2.4, GHOST)
    for i in range(4):
        r.pair((-6, 32 + i * 3.4, -4.6), (-0.8, 33.6 + i * 3.4, -3), BONE, "body")
    r.on("body", 0, 31, -4, 1.6, 15, 1.2, BONE)
    r.pair((-9.6, 29, -5), (-5, 49, 6), COAT, "body").on("body", 0, 30, 4.8, 18, 19, 2.6, COAT)
    r.pair((-5.6, 30, -5.6), (-4.4, 48, -4.6), TRIM, "body")
    for y in (33, 38, 43):
        r.pair((-8.4, y, -5.8), (-6.8, y + 1.6, -4.8), TRIM, "body")
    # Abas da casaca, rasgadas.
    for x, low in ((-8, 8), (-4.4, 4), (0, 9), (4.4, 6), (8, 3)):
        r.on("body", x, low, 5, 4.2, 26 - low, 1.6, COAT).on("body", x, low, 5.3, 4.3, 1.2, 1.7, TRIM)
    r.pair((-9.8, 9, -3), (-8.4, 28, 5), COAT, "body")
    # Gola alta.
    r.on("body", 0, 48, 1.6, 17, 7, 8.6, COAT).pair((-9, 48, -3), (-5, 56, 0), COAT, "body", ("z", 22.5))
    # Dragonas com franjas de alga e cracas.
    r.both((-20, top - 5, -5.6), (-8, top + 0.6, 5.6), COAT, "Arm").both((-21, top - 0.4, -6), (-10, top + 2, 6), TRIM, "Arm")
    for z in (-4, -1, 2, 5):
        r.both((-21.4, top - 5 - abs(z), z - 1), (-20.2, top, z + 0.6), WEED, "Arm")
    r.on("rightArm", -16, top + 1.6, 2, 3.4, 2.6, 3.4, BARNACLE).on("rightArm", -13, top + 1.6, -2, 2.4, 2, 2.4, BARNACLE).on("leftArm", 17, top + 1.6, -1, 3, 2.2, 3, BARNACLE)
    r.limb(13, r.elbow, r.arm_top, 6.4, COAT, "Arm")
    r.limb(13, r.hand + 2, r.elbow + 1, 6.2, COAT, "Fore")
    r.limb(13, r.hand + 2, r.hand + 6.4, 8, TRIM, "Fore")
    r.on("rightHand", -13, r.hand - 3.4, 0, 5, 5.4, 5, BONE)
    # Gancho no lugar da outra mão.
    r.on("leftHand", 13, r.hand - 1, 0, 4.6, 3.4, 4.6, CORRODED).on("leftHand", 13, r.hand - 6, 0, 1.6, 6, 1.6, CORRODED)
    r.on("leftHand", 13, r.hand - 7.4, -2, 1.6, 1.8, 5.4, CORRODED).on("leftHand", 13, r.hand - 6.4, -4.4, 1.6, 4.4, 1.6, CORRODED)
    # Caveira com barba de tentáculos.
    skull(r, top, 10.5, GHOST, jaw=False)
    r.on("head", 0, top + 0.6, -1, 8, 3, 8, TENTACLE)
    for x, low, z in ((-4, 9, -4.6), (-2, 13, -5.4), (0, 15, -5.8), (2, 12, -5.4), (4, 10, -4.6)):
        r.on("head", x, top - low + 6, z, 1.9, low - 4, 1.9, TENTACLE).on("head", x * 1.25, top - low + 4, z - 0.8, 1.4, 3, 1.4, TENTACLE)
    # Chapéu de três pontas.
    y = top + 9.6
    r.on("head", 0, y, 0, 18, 1.8, 15, COAT).on("head", 0, y + 1, 0, 11, 6, 11, COAT).on("head", 0, y + 1, 0, 11.6, 1.8, 11.6, TRIM)
    r.on("head", 0, y + 1.4, -7.4, 14, 5, 1.6, COAT, ("x", -22.5)).on("head", 0, y + 5.6, -8.8, 14, 1, 1.8, TRIM, ("x", -22.5))
    r.pair((-9.8, y + 1.2, -6.6), (-8, y + 6.4, 7.4), COAT, "head", ("z", 22.5)).pair((-10, y + 6, -6.8), (-7.8, y + 7, 7.6), TRIM, "head", ("z", 22.5))
    r.on("head", 0, y + 2, -8.6, 3, 3, 1, BONE).pair((-1.1, y + 3.2, -9.3), (-0.3, y + 4.2, -8.8), GHOST, "head")
    r.on("head", 6.4, y + 4.4, 3, 2.4, 2, 2.4, BARNACLE).on("head", -5, y + 6.4, 1, 2.6, 1.8, 2.6, BARNACLE)
    r.pair((-6.4, top - 6, 3), (-4.6, top + 9, 4.6), WEED, "head")
    # Restos da rede que o pescou, nas costas.
    for x in (-7, -3.5, 0, 3.5, 7):
        r.on("cape", x, 14 + abs(x), 7.4, 0.7, 34 - abs(x), 0.7, ROPE)
    for i in range(5):
        r.on("cape", 0, 20 + i * 6, 7.4, 16, 0.7, 0.8, ROPE)
    return r


WEAPONS = {"wreck_anchor": wreck_anchor}
BOSSES = {"drowned_admiral": drowned_admiral}
