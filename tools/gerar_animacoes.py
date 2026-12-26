#!/usr/bin/env python3
"""Gera as animações de combate do jogador. Uso: python3 tools/gerar_animacoes.py

Cada pose é {parte: (x, y, z)} em graus; "parte.pos" move em pixels. O tempo é em ticks (20 por segundo).
Braço em x = -90 aponta para a frente; em x = -180, para cima. Item em x = 90 segue a linha do braço.
"""
import json
from pathlib import Path

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/minesla/player_animations"


def animation(poses, ease="easeInOutSine", length=None):
    """poses: {tick: pose}. Partes ausentes em uma pose são interpoladas entre as vizinhas."""
    bones = {}
    for tick, pose in sorted(poses.items()):
        for part, value in pose.items():
            bone, _, channel = part.partition(".")
            frames = bones.setdefault(bone, {}).setdefault("position" if channel else "rotation", {})
            frames[f"{tick / 20:.4g}"] = {"vector": list(value), "easing": ease}
    return {"animation_length": (length or max(poses)) / 20, "bones": bones}


SWAP = {"right_arm": "left_arm", "left_arm": "right_arm", "right_leg": "left_leg", "left_leg": "right_leg",
        "rightItem": "leftItem", "leftItem": "rightItem"}


def mirror(anim):
    bones = {}
    for bone, channels in anim["bones"].items():
        flipped = {}
        for channel, frames in channels.items():
            flip = (-1, 1, 1) if channel == "position" else (1, -1, -1)
            flipped[channel] = {time: {**frame, "vector": [v * f + 0 for v, f in zip(frame["vector"], flip)]}
                                for time, frame in frames.items()}
        bones[SWAP.get(bone, bone)] = flipped
    return {**anim, "bones": bones}


REST = (0, 0, 0)

ONE_HAND = {
    # Corte da direita para a esquerda, com o corpo girando junto.
    "slash": animation({
        0: {"right_arm": (-70, 55, 40), "body": (0, -14, 0), "left_arm": (10, 0, -8), "rightItem": REST},
        1: {"right_arm": (-95, 70, 50), "body": (0, -24, 0), "right_leg": (12, 0, 4), "left_leg": (-14, 0, -4)},
        4: {"right_arm": (-75, -55, -10), "body": (4, 26, 0), "left_arm": (32, 0, -22), "rightItem": (35, 0, 0),
            "right_leg": (20, 0, 4), "left_leg": (-24, 0, -4)},
        6: {"right_arm": (-55, -62, -10), "body": (4, 22, 0)},
        9: {"right_arm": REST, "left_arm": REST, "body": REST, "rightItem": REST, "right_leg": REST, "left_leg": REST},
    }),
    # A volta: sobe cruzando o peito.
    "backhand": animation({
        0: {"right_arm": (-60, -55, -10), "body": (0, 16, 0), "left_arm": (10, 0, -8), "rightItem": REST},
        1: {"right_arm": (-55, -68, -15), "body": (2, 24, 0), "right_leg": (-14, 0, 4), "left_leg": (12, 0, -4)},
        4: {"right_arm": (-105, 60, 35), "body": (0, -26, 0), "left_arm": (28, 0, -26), "rightItem": (35, 0, 0),
            "right_leg": (-22, 0, 4), "left_leg": (20, 0, -4)},
        6: {"right_arm": (-95, 68, 35), "body": (0, -22, 0)},
        9: {"right_arm": REST, "left_arm": REST, "body": REST, "rightItem": REST, "right_leg": REST, "left_leg": REST},
    }),
    # Machadada de cima para baixo.
    "chop": animation({
        0: {"right_arm": (-150, 10, 8), "body": (-6, -8, 0), "left_arm": (-30, 0, -10)},
        2: {"right_arm": (-195, 12, 10), "body": (-10, -12, 0), "left_arm": (-60, 0, -14)},
        5: {"right_arm": (-35, -18, 0), "body": (16, 12, 0), "left_arm": (35, 0, -18),
            "right_leg": (22, 0, 3), "left_leg": (-26, 0, -3)},
        7: {"right_arm": (-28, -18, 0), "body": (14, 10, 0)},
        10: {"right_arm": REST, "left_arm": REST, "body": REST, "right_leg": REST, "left_leg": REST},
    }),
    # Estocada reta.
    "thrust": animation({
        0: {"right_arm": (-40, 25, 0), "body": (0, -20, 0), "left_arm": (-30, 0, 0), "rightItem": REST},
        1: {"right_arm": (15, 25, 10), "body": (0, -32, 0), "left_arm": (-55, 10, 0), "rightItem": (60, 0, 0)},
        4: {"right_arm": (-98, -18, 0), "body": (8, 24, 0), "body.pos": (0, -1, -3), "left_arm": (40, 0, -20),
            "rightItem": (85, 0, 0), "right_leg": (28, 0, 0), "left_leg": (-30, 0, 0)},
        6: {"right_arm": (-96, -18, 0), "body": (8, 20, 0), "body.pos": (0, -1, -3), "rightItem": (85, 0, 0)},
        9: {"right_arm": REST, "left_arm": REST, "body": REST, "body.pos": REST, "rightItem": REST,
            "right_leg": REST, "left_leg": REST},
    }),
}

REST_ALL = {part: REST for part in ("right_arm", "left_arm", "body", "body.pos", "rightItem", "right_leg", "left_leg")}
STANCE = {"right_leg": (18, 0, 5), "left_leg": (-20, 0, -5)}


def two_handed(yaw, pitch, twist=0):
    """Os dois braços no mesmo cabo, apontando para (yaw, pitch); a mão esquerda cruza o corpo."""
    return {"right_arm": (pitch, yaw - 14, twist), "left_arm": (pitch + 6, yaw + 26, twist)}


HEAVY = {
    # Punhalada curta e rápida.
    "stab": animation({
        0: {"right_arm": (-50, 20, 0), "body": (0, -12, 0), "rightItem": REST, "left_arm": (-20, 0, -6)},
        1: {"right_arm": (-20, 35, 10), "body": (0, -22, 0), "rightItem": (50, 0, 0)},
        3: {"right_arm": (-95, -22, 0), "body": (6, 22, 0), "rightItem": (80, 0, 0), "left_arm": (25, 0, -16), **STANCE},
        4: {"right_arm": (-93, -22, 0), "body": (6, 20, 0), "rightItem": (80, 0, 0)},
        7: REST_ALL,
    }),
    # Martelo: sobe por cima da cabeça e desaba.
    "smash": animation({
        0: {**two_handed(0, -60), "body": REST, "body.pos": REST},
        3: {**two_handed(4, -188), "body": (-18, -8, 0), "right_leg": (-14, 0, 3), "left_leg": (12, 0, -3)},
        7: {**two_handed(-4, -34), "body": (28, 6, 0), "body.pos": (0, -2, 0), "rightItem": (20, 0, 0),
            "right_leg": (14, 0, 5), "left_leg": (-46, 0, -5)},
        10: {**two_handed(-4, -32), "body": (26, 5, 0), "body.pos": (0, -2, 0)},
        14: REST_ALL,
    }),
    # Espada gigante: varre de lado a lado, com o corpo todo.
    "cleave": animation({
        0: {**two_handed(30, -70, 10), "body": (0, -18, 0), "rightItem": REST},
        2: {**two_handed(58, -110, 20), "body": (-4, -42, 0), "right_leg": (-16, 0, 6), "left_leg": (16, 0, -6)},
        6: {**two_handed(-40, -62, -6), "body": (10, 40, 0), "rightItem": (40, 0, 0), **STANCE},
        8: {**two_handed(-46, -50, -6), "body": (10, 44, 0), "rightItem": (40, 0, 0)},
        13: REST_ALL,
    }),
    "cleave_back": animation({
        0: {**two_handed(-34, -60, -6), "body": (4, 30, 0), "rightItem": REST},
        2: {**two_handed(-52, -55, -8), "body": (6, 46, 0), "right_leg": (16, 0, 6), "left_leg": (-16, 0, -6)},
        6: {**two_handed(44, -112, 14), "body": (-2, -38, 0), "rightItem": (40, 0, 0),
            "right_leg": (-22, 0, 6), "left_leg": (20, 0, -6)},
        8: {**two_handed(50, -118, 14), "body": (-4, -42, 0), "rightItem": (40, 0, 0)},
        13: REST_ALL,
    }),
    # Lança: estocada longa com as duas mãos.
    "lunge": animation({
        0: {"right_arm": (-30, 20, 0), "left_arm": (-60, 20, 0), "body": (0, -20, 0), "rightItem": (60, 0, 0)},
        2: {"right_arm": (28, 20, 8), "left_arm": (-62, 34, 0), "body": (4, -42, 0), "rightItem": (88, 0, 0),
            "body.pos": (0, -1, 2)},
        5: {"right_arm": (-92, -30, 0), "left_arm": (-84, 6, 0), "body": (12, 34, 0), "rightItem": (88, 0, 0),
            "body.pos": (0, -2, -5), "right_leg": (36, 0, 3), "left_leg": (-42, 0, -3)},
        7: {"right_arm": (-90, -30, 0), "left_arm": (-82, 6, 0), "body": (12, 30, 0), "rightItem": (88, 0, 0),
            "body.pos": (0, -2, -5)},
        11: REST_ALL,
    }),
    # Foice: ceifada baixa e ampla.
    "scythe": animation({
        0: {**two_handed(30, -50, 6), "body": (6, -20, 0), "rightItem": REST},
        2: {**two_handed(62, -58, 16), "body": (10, -52, 0), "body.pos": (0, -2, 0), "right_leg": (-20, 0, 10),
            "left_leg": (18, 0, -10)},
        6: {**two_handed(-44, -48, -6), "body": (16, 52, 0), "body.pos": (0, -2, 0), "rightItem": (50, 0, 0),
            "right_leg": (22, 0, 10), "left_leg": (-22, 0, -10)},
        8: {**two_handed(-50, -44, -6), "body": (14, 56, 0), "body.pos": (0, -2, 0), "rightItem": (50, 0, 0)},
        13: REST_ALL,
    }),
    "scythe_back": animation({
        0: {**two_handed(-36, -50, -6), "body": (8, 34, 0), "rightItem": REST},
        2: {**two_handed(-54, -52, -8), "body": (12, 56, 0), "body.pos": (0, -2, 0), "right_leg": (20, 0, 10),
            "left_leg": (-18, 0, -10)},
        6: {**two_handed(48, -60, 10), "body": (12, -48, 0), "body.pos": (0, -2, 0), "rightItem": (50, 0, 0),
            "right_leg": (-22, 0, 10), "left_leg": (22, 0, -10)},
        8: {**two_handed(54, -62, 10), "body": (10, -52, 0), "body.pos": (0, -2, 0), "rightItem": (50, 0, 0)},
        13: REST_ALL,
    }),
}

TUCK = {"head": (45, 0, 0), "right_arm": (-75, 20, 0), "left_arm": (-75, -20, 0),
        "right_leg": (-105, 0, 0), "left_leg": (-105, 0, 0)}
OPEN = {part: REST for part in TUCK}


def roll(axis, turn):
    """Cambalhota: encolhe, gira uma volta inteira e levanta.

    No meio o corpo sobe um pouco, senão a cabeça atravessa o chão."""
    spin = [tuple(turn * step if i == axis else 0 for i in range(3)) for step in (0, 0.12, 0.5, 0.88, 1)]
    return animation({
        0: {"body": spin[0], "body.pos": REST, **OPEN},
        2: {"body": spin[1], "body.pos": (0, -5, 0), **TUCK},
        5: {"body": spin[2], "body.pos": (0, 4, 0), **TUCK},
        8: {"body": spin[3], "body.pos": (0, -5, 0), **TUCK},
        11: {"body": spin[4], "body.pos": REST, **OPEN},
    }, ease="linear")


SKILLS = {
    "roll_forward": roll(0, 360),
    "roll_back": roll(0, -360),
    "roll_right": roll(2, 360),
    "roll_left": roll(2, -360),
    # Lâmina atravessada na frente do corpo.
    "parry": animation({
        0: {"right_arm": (-40, 0, 0), "left_arm": (-30, 0, 0), "rightItem": REST, "body": REST},
        2: {"right_arm": (-88, -38, 0), "left_arm": (-70, 34, 0), "rightItem": (0, 0, 62), "body": (0, 14, 0),
            "right_leg": (16, 0, 4), "left_leg": (-16, 0, -4)},
        10: {"right_arm": (-86, -36, 0), "left_arm": (-68, 32, 0), "rightItem": (0, 0, 60), "body": (0, 12, 0),
             "right_leg": (16, 0, 4), "left_leg": (-16, 0, -4)},
        14: {"right_arm": REST, "left_arm": REST, "rightItem": REST, "body": REST, "right_leg": REST, "left_leg": REST},
    }),
    # O golpe é desviado para o lado.
    "parry_success": animation({
        0: {"right_arm": (-88, -38, 0), "left_arm": (-70, 34, 0), "rightItem": (0, 0, 62), "body": (0, 14, 0)},
        3: {"right_arm": (-115, 55, 20), "left_arm": (20, 0, -30), "rightItem": (0, 0, 20), "body": (-6, -26, 0),
            "right_leg": (22, 0, 5), "left_leg": (-20, 0, -5)},
        6: {"right_arm": (-108, 60, 20), "left_arm": (18, 0, -28), "rightItem": (0, 0, 20), "body": (-4, -22, 0)},
        10: {"right_arm": REST, "left_arm": REST, "rightItem": REST, "body": REST, "right_leg": REST, "left_leg": REST},
    }),
    # Três voltas com o braço esticado para o lado.
    "whirlwind": animation({
        0: {"body": REST, "body.pos": REST, "right_arm": (-30, 40, 30), "left_arm": REST, "rightItem": REST},
        2: {"body": (6, -40, 0), "body.pos": (0, -1.5, 0), "right_arm": (-80, 75, 0), "left_arm": (10, 0, -60),
            "rightItem": (60, 0, 0), "right_leg": (14, 0, 12), "left_leg": (-10, 0, -12)},
        14: {"body": (6, 1080, 0), "body.pos": (0, -1.5, 0), "right_arm": (-85, 75, 0), "left_arm": (10, 0, -65),
             "rightItem": (60, 0, 0), "right_leg": (14, 0, 12), "left_leg": (-10, 0, -12)},
        18: {"body": (0, 1080, 0), "body.pos": REST, "right_arm": REST, "left_arm": REST, "rightItem": REST,
             "right_leg": REST, "left_leg": REST},
    }, ease="linear"),
    # Salta com as duas mãos no cabo e desce tudo de uma vez.
    "ground_slam": animation({
        0: {"right_arm": (-20, 0, 0), "left_arm": (-20, 0, 0), "body": REST, "body.pos": REST},
        2: {"right_arm": (-60, -20, 0), "left_arm": (-60, 20, 0), "body": (14, 0, 0), "body.pos": (0, -2, 0),
            "right_leg": (-20, 0, 0), "left_leg": (16, 0, 0)},
        6: {"right_arm": (-190, -16, 0), "left_arm": (-190, 16, 0), "body": (-20, 0, 0), "body.pos": REST,
            "right_leg": (40, 0, 0), "left_leg": (25, 0, 0)},
        9: {"right_arm": (-200, -16, 0), "left_arm": (-200, 16, 0), "body": (-24, 0, 0),
            "right_leg": (50, 0, 0), "left_leg": (30, 0, 0)},
        12: {"right_arm": (-42, -20, 0), "left_arm": (-42, 20, 0), "body": (34, 0, 0), "body.pos": (0, -3, 0),
             "right_leg": (10, 0, 4), "left_leg": (-62, 0, -4)},
        17: {"right_arm": (-40, -20, 0), "left_arm": (-40, 20, 0), "body": (32, 0, 0), "body.pos": (0, -3, 0),
             "right_leg": (10, 0, 4), "left_leg": (-60, 0, -4)},
        22: {"right_arm": REST, "left_arm": REST, "body": REST, "body.pos": REST, "right_leg": REST, "left_leg": REST},
    }),
    # Some agachado, reaparece com as lâminas no alto e crava.
    "backstab": animation({
        0: {"right_arm": REST, "left_arm": REST, "body": REST, "body.pos": REST, "rightItem": REST},
        2: {"right_arm": (-40, -40, 0), "left_arm": (-40, 40, 0), "body": (34, 0, 0), "body.pos": (0, -4, 0),
            "right_leg": (-30, 0, 4), "left_leg": (24, 0, -4)},
        4: {"right_arm": (-190, 20, 0), "left_arm": (-150, -20, 0), "body": (-14, -20, 0), "body.pos": (0, 1, 0),
            "rightItem": (60, 0, 0)},
        6: {"right_arm": (-58, -24, 0), "left_arm": (-30, 0, -24), "body": (24, 24, 0), "body.pos": (0, -2, 0),
            "rightItem": (70, 0, 0), "right_leg": (30, 0, 3), "left_leg": (-34, 0, -3)},
        8: {"right_arm": (-56, -24, 0), "body": (22, 22, 0), "body.pos": (0, -2, 0), "rightItem": (70, 0, 0)},
        12: REST_ALL,
    }),
    # Saque: agacha, passa cortando e termina parado, com a lâmina baixa.
    "blade_rush": animation({
        0: {"right_arm": REST, "left_arm": REST, "body": REST, "body.pos": REST, "rightItem": REST},
        3: {"right_arm": (-35, -70, 0), "left_arm": (-18, 30, 0), "body": (26, 40, 0), "body.pos": (0, -4, 0),
            "rightItem": (110, 0, 0), "right_leg": (-46, 0, 3), "left_leg": (32, 0, -3)},
        5: {"right_arm": (-96, 72, 0), "left_arm": (44, 0, -30), "body": (30, -34, 0), "body.pos": (0, -4, 0),
            "rightItem": (60, 0, 0), "right_leg": (42, 0, 3), "left_leg": (-50, 0, -3)},
        8: {"right_arm": (-90, 80, 0), "left_arm": (40, 0, -30), "body": (26, -36, 0), "body.pos": (0, -4, 0),
            "rightItem": (60, 0, 0), "right_leg": (38, 0, 3), "left_leg": (-48, 0, -3)},
        11: {"right_arm": (-28, 50, 10), "left_arm": (-12, 14, 0), "body": (8, -10, 0), "body.pos": (0, -1, 0),
             "rightItem": (30, 0, 0), "right_leg": (14, 0, 3), "left_leg": (-16, 0, -3)},
        16: REST_ALL,
    }),
    # Crava o machado no chão com um passo à frente.
    "fissure": animation({
        0: {**two_handed(0, -40), "body": REST, "body.pos": REST, "rightItem": REST},
        5: {**two_handed(10, -196), "body": (-24, -14, 0), "body.pos": (0, 1, 0), "right_leg": (26, 0, 4),
            "left_leg": (-16, 0, -4)},
        8: {**two_handed(-6, -28), "body": (38, 8, 0), "body.pos": (0, -4, -2), "rightItem": (15, 0, 0),
            "right_leg": (26, 0, 4), "left_leg": (-66, 0, -4)},
        15: {**two_handed(-6, -26), "body": (36, 8, 0), "body.pos": (0, -4, -2), "rightItem": (15, 0, 0),
             "right_leg": (26, 0, 4), "left_leg": (-64, 0, -4)},
        20: REST_ALL,
    }),
    # Gira o martelo uma vez para pegar impulso e desce com tudo.
    "quake": animation({
        0: {**two_handed(30, -40), "body": REST, "body.pos": REST, "rightItem": REST},
        3: {**two_handed(50, -70), "body": (0, -50, 0), "body.pos": (0, -2, 0), "right_leg": (12, 0, 10),
            "left_leg": (-12, 0, -10)},
        8: {**two_handed(10, -150), "body": (-6, 360, 0), "body.pos": (0, 2, 0)},
        11: {**two_handed(0, -204), "body": (-28, 360, 0), "body.pos": (0, 3, 0), "right_leg": (40, 0, 4),
             "left_leg": (22, 0, -4)},
        13: {**two_handed(-4, -26), "body": (40, 360, 0), "body.pos": (0, -5, 0), "rightItem": (15, 0, 0),
             "right_leg": (16, 0, 6), "left_leg": (-74, 0, -6)},
        19: {**two_handed(-4, -24), "body": (38, 360, 0), "body.pos": (0, -5, 0), "rightItem": (15, 0, 0),
             "right_leg": (16, 0, 6), "left_leg": (-72, 0, -6)},
        25: {**REST_ALL, "body": (0, 360, 0)},
    }),
    # Ergue a espada, segura enquanto carrega e solta na diagonal.
    "sword_wave": animation({
        0: {**two_handed(10, -50), "body": REST, "body.pos": REST, "rightItem": REST},
        4: {**two_handed(36, -168, 8), "body": (-14, -34, 0), "body.pos": (0, -1, 0), "right_leg": (-20, 0, 7),
            "left_leg": (22, 0, -7)},
        9: {**two_handed(42, -176, 8), "body": (-18, -42, 0), "body.pos": (0, -2, 0), "right_leg": (-24, 0, 7),
            "left_leg": (26, 0, -7)},
        12: {**two_handed(-40, -46, -6), "body": (24, 46, 0), "body.pos": (0, -3, -3), "rightItem": (45, 0, 0),
             "right_leg": (34, 0, 7), "left_leg": (-44, 0, -7)},
        18: {**two_handed(-44, -42, -6), "body": (22, 44, 0), "body.pos": (0, -3, -3), "rightItem": (45, 0, 0),
             "right_leg": (32, 0, 7), "left_leg": (-42, 0, -7)},
        24: REST_ALL,
    }),
    # Corre com a lança presa sob o braço.
    "impale": animation({
        0: {"right_arm": REST, "left_arm": REST, "body": REST, "body.pos": REST, "rightItem": REST},
        3: {"right_arm": (14, 16, 6), "left_arm": (-58, 34, 0), "body": (16, -30, 0), "body.pos": (0, -3, 0),
            "rightItem": (88, 0, 0), "right_leg": (36, 0, 3), "left_leg": (-40, 0, -3)},
        6: {"right_arm": (-62, -12, 0), "left_arm": (-74, 22, 0), "body": (28, 10, 0), "body.pos": (0, -3, 0),
            "rightItem": (66, 0, 0), "right_leg": (-46, 0, 3), "left_leg": (44, 0, -3)},
        9: {"right_arm": (-62, -12, 0), "left_arm": (-74, 22, 0), "body": (28, 10, 0), "body.pos": (0, -3, 0),
            "rightItem": (66, 0, 0), "right_leg": (46, 0, 3), "left_leg": (-44, 0, -3)},
        11: {"right_arm": (-100, -20, 0), "left_arm": (-94, 14, 0), "body": (16, 26, 0), "body.pos": (0, -3, -5),
             "rightItem": (84, 0, 0), "right_leg": (40, 0, 3), "left_leg": (-48, 0, -3)},
        18: REST_ALL,
    }),
    # Estica a foice para puxar e gira ceifando.
    "reap": animation({
        0: {**two_handed(20, -50), "body": REST, "body.pos": REST, "rightItem": REST},
        3: {**two_handed(0, -100), "body": (18, 0, 0), "body.pos": (0, -1, -3), "rightItem": (60, 0, 0), **STANCE},
        7: {**two_handed(62, -66, 14), "body": (4, -70, 0), "body.pos": (0, -2, 0), "right_leg": (-18, 0, 10),
            "left_leg": (18, 0, -10)},
        12: {**two_handed(-20, -70, 0), "body": (10, 290, 0), "body.pos": (0, -2, 0), "rightItem": (50, 0, 0),
             "right_leg": (16, 0, 12), "left_leg": (-16, 0, -12)},
        14: {**two_handed(-40, -56, 0), "body": (10, 340, 0), "body.pos": (0, -2, 0), "rightItem": (50, 0, 0)},
        19: {**REST_ALL, "body": (0, 360, 0)},
    }),
    # Cajado: estica o braço e dispara.
    "cast_bolt": animation({
        0: {"right_arm": (-40, 0, 0), "left_arm": REST, "body": REST, "rightItem": REST},
        2: {"right_arm": (-130, 30, 10), "left_arm": (-40, 20, 0), "body": (-6, -24, 0), "right_leg": (-10, 0, 4),
            "left_leg": (10, 0, -4)},
        4: {"right_arm": (-88, -16, 0), "left_arm": (34, 0, -22), "body": (10, 22, 0), "rightItem": (40, 0, 0), **STANCE},
        7: {"right_arm": (-86, -16, 0), "left_arm": (32, 0, -22), "body": (8, 20, 0), "rightItem": (40, 0, 0)},
        12: REST_ALL,
    }),
    # Corpo inclinado, cajado para trás.
    "cast_dash": animation({
        0: {"right_arm": REST, "left_arm": REST, "body": REST, "rightItem": REST},
        2: {"right_arm": (50, 10, 10), "left_arm": (-100, 10, 0), "body": (36, 0, 0), "right_leg": (40, 0, 3),
            "left_leg": (10, 0, -3)},
        7: {"right_arm": (56, 10, 10), "left_arm": (-104, 10, 0), "body": (38, 0, 0), "right_leg": (48, 0, 3),
            "left_leg": (18, 0, -3)},
        11: REST_ALL,
    }),
    # Levanta e bate a base do cajado no chão.
    "cast_ground": animation({
        0: {"right_arm": (-30, 0, 0), "left_arm": REST, "body": REST, "body.pos": REST, "rightItem": REST},
        4: {"right_arm": (-150, 6, 8), "left_arm": (-70, 10, -20), "body": (-10, -8, 0), "rightItem": (50, 0, 0)},
        6: {"right_arm": (-62, -6, 0), "left_arm": (20, 0, -50), "body": (14, 4, 0), "body.pos": (0, -2, 0),
            "rightItem": (-28, 0, 0), "right_leg": (14, 0, 6), "left_leg": (-30, 0, -6)},
        11: {"right_arm": (-60, -6, 0), "left_arm": (18, 0, -50), "body": (12, 4, 0), "body.pos": (0, -2, 0),
             "rightItem": (-28, 0, 0), "right_leg": (14, 0, 6), "left_leg": (-28, 0, -6)},
        16: REST_ALL,
    }),
    # Aponta o cajado para o céu e baixa o braço, chamando a magia.
    "cast_sky": animation({
        0: {"right_arm": (-40, 0, 0), "left_arm": REST, "body": REST, "body.pos": REST, "rightItem": REST},
        5: {"right_arm": (-178, 0, 6), "left_arm": (-150, 0, -24), "body": (-14, 0, 0), "body.pos": (0, 0.5, 0),
            "rightItem": (60, 0, 0)},
        10: {"right_arm": (-184, 0, 6), "left_arm": (-160, 0, -28), "body": (-18, 0, 0), "body.pos": (0, 1, 0),
             "rightItem": (60, 0, 0)},
        14: {"right_arm": (-72, -8, 0), "left_arm": (-60, 10, 0), "body": (18, 0, 0), "body.pos": (0, -2, 0),
             "rightItem": (40, 0, 0), **STANCE},
        18: {"right_arm": (-70, -8, 0), "left_arm": (-58, 10, 0), "body": (16, 0, 0), "body.pos": (0, -2, 0)},
        23: REST_ALL,
    }),
    # Junta as mãos no peito e abre os braços.
    "cast_self": animation({
        0: {"right_arm": REST, "left_arm": REST, "body": REST, "rightItem": REST},
        3: {"right_arm": (-70, -50, 0), "left_arm": (-70, 50, 0), "body": (12, 0, 0), "rightItem": (-40, 0, 0)},
        6: {"right_arm": (-60, 60, 30), "left_arm": (-60, -60, -30), "body": (-12, 0, 0), "rightItem": (10, 0, 0),
            "right_leg": (0, 0, 8), "left_leg": (0, 0, -8)},
        10: {"right_arm": (-54, 60, 30), "left_arm": (-54, -60, -30), "body": (-10, 0, 0)},
        14: REST_ALL,
    }),
    # Segura o cajado à frente enquanto o feixe está ligado.
    "cast_channel": animation({
        0: {"right_arm": (-40, 0, 0), "left_arm": REST, "body": REST, "rightItem": REST},
        4: {"right_arm": (-90, -12, 0), "left_arm": (-84, 24, 0), "body": (8, 10, 0), "rightItem": (40, 0, 0), **STANCE},
        12: {"right_arm": (-94, -9, 0), "left_arm": (-88, 21, 0), "body": (5, 8, 0), "rightItem": (42, 0, 0)},
        20: {"right_arm": (-89, -13, 0), "left_arm": (-83, 25, 0), "body": (9, 11, 0), "rightItem": (40, 0, 0)},
        28: {"right_arm": (-94, -9, 0), "left_arm": (-88, 21, 0), "body": (5, 8, 0), "rightItem": (42, 0, 0)},
        38: {"right_arm": (-90, -12, 0), "left_arm": (-84, 24, 0), "body": (8, 10, 0), "rightItem": (40, 0, 0), **STANCE},
        44: REST_ALL,
    }),
    # Recolhe o tridente e avança com ele à frente.
    "storm_dash": animation({
        0: {"right_arm": REST, "left_arm": REST, "rightItem": REST, "body": REST, "body.pos": REST},
        3: {"right_arm": (30, 25, 10), "left_arm": (-70, 10, 0), "rightItem": (85, 0, 0), "body": (10, -36, 0),
            "body.pos": (0, -2, 0), "right_leg": (30, 0, 4), "left_leg": (-34, 0, -4)},
        5: {"right_arm": (-132, -14, 0), "left_arm": (55, 0, -20), "rightItem": (85, 0, 0), "body": (38, 16, 0),
            "body.pos": (0, -1, 0), "right_leg": (45, 0, 4), "left_leg": (15, 0, -4)},
        11: {"right_arm": (-132, -14, 0), "left_arm": (60, 0, -22), "rightItem": (85, 0, 0), "body": (40, 16, 0),
             "body.pos": (0, -1, 0), "right_leg": (50, 0, 4), "left_leg": (20, 0, -4)},
        14: {"right_arm": (-80, -10, 0), "left_arm": (30, 0, -14), "rightItem": (85, 0, 0), "body": (12, 10, 0),
             "body.pos": (0, -3, 0), "right_leg": (36, 0, 4), "left_leg": (-40, 0, -4)},
        18: {"right_arm": REST, "left_arm": REST, "rightItem": REST, "body": REST, "body.pos": REST,
             "right_leg": REST, "left_leg": REST},
    }),
}



def stretch(source, factor, **changes):
    """Cópia de uma animação em outro ritmo, com alguns ossos trocados."""
    result = json.loads(json.dumps(source))
    result["animation_length"] = round(result["animation_length"] * factor, 4)
    for channels in result["bones"].values():
        for channel, frames in channels.items():
            channels[channel] = {f"{float(tick) * factor:.4g}": frame for tick, frame in frames.items()}
    for bone, channels in changes.items():
        result["bones"][bone] = channels
    return result


# Armas dos bosses. Os golpes de impacto usam as animações das armas pesadas no ritmo de cada habilidade.
SKILLS |= {
    "kings_ruin": stretch(SKILLS["ground_slam"], 14 / 12),
    "forge_heart": stretch(SKILLS["quake"], 14 / 13),
    "ash_harvest": animation({
        0: {**two_handed(20, -50), "body": REST, "body.pos": REST, "rightItem": REST},
        4: {**two_handed(66, -78, 14), "body": (2, -78, 0), "body.pos": (0, -2, 0), "right_leg": (-18, 0, 10), "left_leg": (18, 0, -10)},
        8: {**two_handed(-44, -60, 0), "body": (14, 66, 0), "body.pos": (0, -3, -2), "rightItem": (50, 0, 0), **STANCE},
        13: {**two_handed(-48, -56, 0), "body": (12, 70, 0), "body.pos": (0, -3, -2), "rightItem": (50, 0, 0)},
        18: REST_ALL,
    }),
    # Ergue o cajado e deixa o olho disparar.
    "arcane_gaze": animation({
        0: {"right_arm": (-40, 0, 0), "left_arm": REST, "body": REST, "body.pos": REST, "rightItem": REST},
        4: {"right_arm": (-150, -6, 0), "left_arm": (-30, 0, -50), "body": (-8, 6, 0), "body.pos": (0, 1, 0), "rightItem": (30, 0, 0)},
        16: {"right_arm": (-156, -2, 0), "left_arm": (-34, 0, -56), "body": (-10, 10, 0), "body.pos": (0, 1.6, 0), "rightItem": (34, 0, 0)},
        26: {"right_arm": (-150, -6, 0), "left_arm": (-30, 0, -50), "body": (-8, 6, 0), "body.pos": (0, 1, 0), "rightItem": (30, 0, 0)},
        32: REST_ALL,
    }),
    "arcane_blade": animation({
        0: {"right_arm": REST, "left_arm": REST, "body": REST, "rightItem": REST},
        3: {"right_arm": (-150, 60, 0), "left_arm": (-70, 20, 0), "body": (-8, -44, 0), **STANCE},
        5: {"right_arm": (-86, -30, 0), "left_arm": (30, 0, -30), "body": (16, 36, 0), "rightItem": (50, 0, 0), **STANCE},
        8: {"right_arm": (-82, -32, 0), "left_arm": (28, 0, -30), "body": (14, 34, 0)},
        13: REST_ALL,
    }),
    # Passa a lâmina na própria palma e abre os braços.
    "ritual": animation({
        0: {"right_arm": REST, "left_arm": REST, "body": REST, "rightItem": REST},
        3: {"right_arm": (-76, -46, 0), "left_arm": (-76, 40, 0), "body": (16, 0, 0), "rightItem": (60, 0, 0)},
        6: {"right_arm": (-70, 10, 0), "left_arm": (-74, 20, 0), "body": (10, 14, 0), "rightItem": (60, 0, 0)},
        9: {"right_arm": (-40, 30, 60), "left_arm": (-40, -30, -60), "body": (-16, 0, 0), "head": (-14, 0, 0)},
        12: {"right_arm": (-38, 30, 62), "left_arm": (-38, -30, -62), "body": (-16, 0, 0), "head": (-14, 0, 0)},
        17: {**REST_ALL, "head": REST},
    }),
    "horizon": animation({
        0: {"right_arm": REST, "left_arm": REST, "body": REST, "rightItem": REST},
        4: {"right_arm": (-176, 24, 0), "left_arm": (-88, 10, 0), "body": (-18, -34, 0), "rightItem": (90, 0, 0), **STANCE},
        6: {"right_arm": (-70, -20, 0), "left_arm": (34, 0, -20), "body": (28, 30, 0), "rightItem": (70, 0, 0), **STANCE},
        10: {"right_arm": (-66, -20, 0), "left_arm": (32, 0, -20), "body": (26, 28, 0), "rightItem": (70, 0, 0)},
        15: REST_ALL,
    }),
    "void_rift": animation({
        0: {"right_arm": REST, "left_arm": REST, "body": REST, "rightItem": REST},
        4: {"right_arm": (-190, 30, 20), "left_arm": (-40, 20, 0), "body": (-14, -34, 0), **STANCE},
        7: {"right_arm": (-34, -40, 0), "left_arm": (30, 0, -40), "body": (26, 40, 0), "rightItem": (50, 0, 0), **STANCE},
        12: {"right_arm": (-32, -42, 0), "left_arm": (28, 0, -40), "body": (24, 38, 0), "rightItem": (50, 0, 0)},
        17: REST_ALL,
    }),
    # Alterna as mãos, um golpe a cada dois ticks.
    "astral_fangs": animation({
        0: {"right_arm": REST, "left_arm": REST, "body": REST, "body.pos": REST, "rightItem": REST},
        **{tick: {"right_arm": (-96, -34 if tick % 4 == 2 else 50, 0), "left_arm": (-96, -50 if tick % 4 == 2 else 34, 0),
                  "body": (14, 24 if tick % 4 == 2 else -24, 0), "body.pos": (0, -2, -1), "rightItem": (56, 0, 0)}
           for tick in range(2, 13, 2)},
        17: REST_ALL,
    }),
}

# Diante do trono, a 20 ticks por segundo como as outras.
DOWN = {"body": (6, 0, 0), "body.pos": (0, -6.5, 0), "right_leg": (62, 0, 4), "left_leg": (-66, 0, -4), "head": (26, 0, 0)}
SCENES = {
    # Estende o que tem na mão e recolhe.
    "give": animation({
        0: {"right_arm": REST, "body": REST, "head": REST, "rightItem": REST},
        6: {"right_arm": (-74, -10, 0), "body": (7, 0, 0), "head": (6, 0, 0)},
        18: {"right_arm": (-78, -10, 0), "body": (9, 0, 0), "head": (6, 0, 0)},
        28: {"right_arm": REST, "body": REST, "head": REST},
    }),
    # Um joelho no chão, cabeça baixa, mão no peito; levanta no fim.
    "kneel": animation({
        0: {"right_arm": REST, "left_arm": REST, "body": REST, "body.pos": REST, "right_leg": REST, "left_leg": REST, "head": REST},
        16: {"right_arm": (-46, -44, 0), "left_arm": (-18, 0, -10), **DOWN},
        124: {"right_arm": (-46, -44, 0), "left_arm": (-18, 0, -10), **DOWN},
        142: {"right_arm": REST, "left_arm": REST, "body": REST, "body.pos": REST, "right_leg": REST, "left_leg": REST, "head": REST},
    }),
}

if __name__ == "__main__":
    animations = {**SKILLS, **SCENES}
    for name, anim in {**ONE_HAND, **HEAVY}.items():
        animations[f"{name}_right"] = anim
        animations[f"{name}_left"] = mirror(anim)
    OUT.mkdir(parents=True, exist_ok=True)
    document = {"format_version": "1.8.0", "animations": animations}
    (OUT / "combat.json").write_text(json.dumps(document, indent=1, ensure_ascii=False) + "\n", encoding="utf-8")
