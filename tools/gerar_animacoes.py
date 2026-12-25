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

if __name__ == "__main__":
    animations = dict(SKILLS)
    for name, anim in ONE_HAND.items():
        animations[f"{name}_right"] = anim
        animations[f"{name}_left"] = mirror(anim)
    OUT.mkdir(parents=True, exist_ok=True)
    document = {"format_version": "1.8.0", "animations": animations}
    (OUT / "combat.json").write_text(json.dumps(document, indent=1, ensure_ascii=False) + "\n", encoding="utf-8")
