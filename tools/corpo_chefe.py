"""O corpo comum dos bosses de pé: medidas, ossos e a caveira. Não roda sozinho."""
from conteudo import BONE
from modelagem import Material, Model, ramp

PUPIL = Material("pupil", ramp("#000004", "#04020c", "#0a0618", "#140c28"), "glow", glow=True)
C = 8


class Rig(Model):
    """Corpo de pé. As medidas viram os ossos; ``both`` espelha a peça para o lado esquerdo."""

    def __init__(self, leg, torso, shoulder, arm, hip):
        super().__init__()
        self.leg, self.torso, self.shoulder, self.arm, self.hip = leg, torso, shoulder, arm, hip
        top = leg + torso
        self.top = top
        self.arm_top = top - 2
        self.elbow = self.arm_top - arm * 0.5
        self.hand = self.arm_top - arm
        self.bones = {"root": (None, (0, 0, 0)), "body": ("root", (0, leg, 0)), "head": ("body", (0, top, 0)),
                      "cape": ("body", (0, top - 1, 3))}
        for side, x in (("right", -1), ("left", 1)):
            self.bones[side + "Arm"] = ("body", (x * shoulder, self.arm_top, 0))
            self.bones[side + "Fore"] = (side + "Arm", (x * shoulder, self.elbow, 0))
            self.bones[side + "Hand"] = (side + "Fore", (x * shoulder, self.hand, 0))
            self.bones[side + "Leg"] = ("root", (x * hip, leg, 0))
            self.bones[side + "Shin"] = (side + "Leg", (x * hip, leg * 0.5, 0))

    def both(self, start, end, material, part, rotation=None, origin=None):
        self.mirror_x(start, end, material, rotation, origin, axis=0, bones=("right" + part, "left" + part))
        return self

    def pair(self, start, end, material, bone, rotation=None, origin=None):
        self.mirror_x(start, end, material, rotation, origin, axis=0, bones=(bone, bone))
        return self

    def limb(self, x, low, high, width, material, part, depth=None):
        depth = depth or width
        self.both((-x - width / 2, low, -depth / 2), (-x + width / 2, high, depth / 2), material, part)

    def on(self, bone, x, y, z, w, h, d, material, rotation=None, origin=None):
        return self.center(x, y, z, w, h, d, material, rotation, origin, bone)


def skull(r, y, size, eyes, jaw=True):
    """Caveira de frente para -z, com a base em y."""
    s = size
    r.on("head", 0, y + s * 0.28, 0, s, s * 0.72, s, BONE)
    if jaw:
        r.on("head", 0, y, -s * 0.12, s * 0.72, s * 0.24, s * 0.7, BONE)
        for i in range(-2, 3):
            r.on("head", i * s * 0.13, y + s * 0.2, -s * 0.5, s * 0.08, s * 0.14, s * 0.06, BONE)
    r.pair((-s * 0.36, y + s * 0.44, -s * 0.52), (-s * 0.1, y + s * 0.66, -s * 0.44), PUPIL, "head")
    r.pair((-s * 0.29, y + s * 0.49, -s * 0.55), (-s * 0.17, y + s * 0.61, -s * 0.46), eyes, "head")
    r.on("head", 0, y + s * 0.32, -s * 0.5, s * 0.1, s * 0.12, s * 0.06, PUPIL)
