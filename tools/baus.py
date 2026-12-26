#!/usr/bin/env python3
"""Baús das dungeons: um modelo e uma animação de abrir para cada uma. Uso: python3 tools/baus.py (requer Pillow).

Rode depois de decoracao.py. As medidas são em pixels a partir do centro do bloco, com a frente para o norte (z negativo).
Os baús de boss das dungeons de missão são o mesmo modelo com filetes que brilham na cor do rank; o tamanho maior é do desenhista do jogo.
"""
import json

from conteudo import BONE, DARK, GOLD, ICE, LEATHER, SILVER, WOOD
from decoracao import dados_tag, write
from dungeons_missao import DUNGEONS
from gerar_chefes import animation
from modelagem import ASSETS, Material, Model, object_display, ramp, save_json

O = (0, 0, 0)


def glow(name, *colors):
    return Material(f"bau_{name}", ramp(*colors), "glow", glow=True)


def mat(name, pattern, *colors, veins=None):
    return Material(f"bau_{name}", ramp(*colors), pattern, veins=veins)


SOUL = glow("alma", "#0c5a50", "#1f9a80", "#54e0b8", "#c8fff0")
ARCANE = glow("arcano", "#4a1c98", "#7c3ce0", "#b888ff", "#f0e0ff")
FIRE = glow("fogo", "#a82408", "#f06414", "#ffb03c", "#fff0a8")
VOID = glow("vazio", "#3c0c70", "#8420d0", "#cc6cff", "#ffe4ff")
STAR = glow("estrela", "#2858b8", "#5c9cf0", "#acdcff", "#ffffff")
SPORE = glow("esporo", "#4c7c14", "#8cc428", "#c8f060", "#f8ffc8")
FROST = glow("gelo", "#2c84c0", "#64c4f0", "#b0f0ff", "#ffffff")
BLOOD = glow("sangue", "#780818", "#c41428", "#ff4850", "#ffc0b8")
VENOM = glow("veneno", "#2c6c20", "#58b038", "#a0ec64", "#ecffc0")
SEA = glow("mar", "#0c6470", "#1ca8a8", "#6cf0dc", "#e8fffa")
SPARK = glow("raio", "#a87808", "#f8cc20", "#fff07a", "#ffffff")
SUN = glow("sol", "#c85c0c", "#f8a020", "#ffdc60", "#fffce0")
COAL = glow("lanterna", "#b05c10", "#f0a030", "#ffd870", "#fff8d0")

STONE = mat("pedra", "rock", "#34363a", "#50545a", "#70757c", "#92989e", "#b4bac0")
MOSSY = mat("musgo", "rock", "#26381c", "#3a5428", "#547438", "#74944c", "#98b468")
PURPLE = mat("roxo", "crystal", "#241048", "#3e2078", "#6038a8", "#8c60d4", "#c0a0f4")
BASALT = mat("basalto", "lava", "#141014", "#241c20", "#383034", "#504648", "#6c6060", veins="#f06414")
ASH = mat("cinza", "rock", "#2c2628", "#443c3e", "#605658", "#807476", "#a49896")
OBSIDIAN = mat("obsidiana", "crystal", "#08040e", "#140c22", "#22163a", "#382858", "#584480")
NIGHT = mat("noite", "metal", "#0a1230", "#142050", "#223478", "#3850a4", "#6480d0")
COPPER = mat("cobre", "metal", "#4c2010", "#7c381c", "#b0583c", "#d88058", "#f4b48c")
PATINA = mat("azinhavre", "metal", "#143c38", "#20605a", "#38887c", "#64b4a0", "#a4dccc")
MUD = mat("barro", "leather", "#33261a", "#4c3a28", "#6a5238", "#88704e", "#a89068")
STEM = mat("talo", "cloth", "#8c7c60", "#b0a084", "#d0c4a8", "#e8dfc8", "#faf5e6")
CAP = mat("chapeu", "cloth", "#560e14", "#841a1e", "#b42c2a", "#d84c40", "#f0806c")
IRON = mat("ferro", "metal", "#1e2026", "#343840", "#525862", "#767e8a", "#a4acb8")
SILK = mat("seda", "cloth", "#8c8898", "#b0acbc", "#d0ccda", "#e8e6ee", "#ffffff")
CHITIN = mat("quitina", "leather", "#120c18", "#20162a", "#342440", "#503a5c", "#74587e")
SHELL = mat("concha", "bone", "#7c5470", "#a87c94", "#d0a8b4", "#ecd0d0", "#fff0ec")
PRISM = mat("prismarinho", "rock", "#1c443e", "#2c6458", "#488878", "#70b09c", "#a4d8c4")
STORM = mat("tempestade", "metal", "#141c30", "#24304c", "#3a4a70", "#586c98", "#88a0c8")
VELVET = mat("veludo", "cloth", "#34040c", "#580a16", "#841222", "#ac2032", "#d44450")
EBONY = mat("ebano", "wood", "#100a0c", "#1e1416", "#302022", "#483234", "#64484a")
QUARTZ = mat("quartzo", "bone", "#8c8480", "#b4aca6", "#d6d0ca", "#eeeae4", "#ffffff")

RANKS = {"E": ("#1c6c30", "#3cb050", "#7fd08a", "#e0ffe4"), "D": ("#1c50a0", "#3c88e0", "#6fb4ff", "#e4f4ff"), "C": ("#5c24a0", "#9450e0", "#c08cff", "#f4e8ff"),
         "B": ("#a85408", "#e88018", "#ffb050", "#fff0d8"), "A": ("#980c0c", "#d82c24", "#ff6a5a", "#ffe0dc"), "S": ("#b08008", "#f0c020", "#ffe070", "#fffce8")}


class Chest(Model):
    def __init__(self):
        super().__init__()
        self.bones = {"root": (None, O), "base": ("root", O), "lid": ("root", (0, 9, 7))}
        self.open = {}
        self.idle = {}
        self.sounds = "stone"

    def bone(self, name, pivot, parent="root"):
        self.bones[name] = (parent, pivot)

    def put(self, bone, x, y, z, w, h, d, material, turn=None, origin=None):
        """Caixa pelo centro em x e z e pela base em y."""
        return self.center(x, y, z, w, h, d, material, turn, origin, bone)

    def both(self, bone, x, y, z, w, h, d, material, turn=None):
        self.put(bone, x, y, z, w, h, d, material, turn)
        return self.put(bone, -x, y, z, w, h, d, material, (turn[0], -turn[1]) if turn and turn[0] in "yz" else turn)

    def corners(self, bone, x, y, z, w, h, d, material):
        for side in (-1, 1):
            self.both(bone, x, y, z * side, w, h, d, material)
        return self

    def tub(self, wall, inside, w=14, h=9, d=14, y=0, thick=1.5):
        """Caixa aberta em cima, com o fundo aceso para aparecer quando a tampa sai."""
        self.put("base", 0, y, 0, w, 2, d, wall)
        self.both("base", w / 2 - thick / 2, y + 2, 0, thick, h - 2, d, wall)
        for side in (-1, 1):
            self.put("base", 0, y + 2, side * (d / 2 - thick / 2), w - thick * 2, h - 2, thick, wall)
        self.put("base", 0, y + 2, 0, w - thick * 2, 1.5, d - thick * 2, inside)
        return self


def hinge(angle=-105, ticks=12, bounce=8):
    return {0: {"lid": O}, 3: {"lid": (4, 0, 0)}, ticks: {"lid": (angle - bounce, 0, 0)}, ticks + 4: {"lid": (angle, 0, 0)}}


def forgotten_crypt():
    """Sarcófago: a laje escorrega para o lado e deixa a luz da alma sair."""
    c = Chest().tub(STONE, SOUL, 13, 9, 15)
    c.corners("base", 6.2, 0, 7, 2, 10, 2, STONE).put("base", 0, 3, -7.6, 5, 4, 0.6, BONE).both("base", 1.1, 4.6, -8, 1, 1.2, 0.4, SOUL)
    c.put("lid", 0, 9, 0, 14, 2, 16, STONE).put("lid", 0, 11, 0, 10, 1.2, 12, STONE)
    c.put("lid", 0, 12.2, 0.5, 1.6, 0.8, 9, GOLD).put("lid", 0, 12.2, -1.6, 6, 0.8, 1.6, GOLD).put("lid", 0, 12.3, -1.6, 1.4, 1, 1.4, SOUL)
    c.open = {0: {"lid": O, "lid.pos": O}, 4: {"lid.pos": (0, 0.8, 0), "lid": O}, 14: {"lid.pos": (7, 0.6, 0), "lid": (0, 8, 0)}, 20: {"lid.pos": (9, -1.4, 0), "lid": (0, 12, -24)}}
    return c


def arcane_tower():
    """Baú de runas: nada encosta em nada, e as runas giram em volta."""
    c = Chest().tub(PURPLE, ARCANE, 11, 7, 11, 2)
    c.corners("base", 5.2, 1, 5.2, 2, 8.4, 2, GOLD).put("base", 0, 0, 0, 8, 1, 8, ARCANE)
    c.bones["lid"] = ("root", (0, 11, 0))
    c.put("lid", 0, 10.4, 0, 12, 2, 12, PURPLE).put("lid", 0, 12.4, 0, 8, 1.4, 8, GOLD).put("lid", 0, 13.8, 0, 3, 3, 3, ARCANE, ("y", 45))
    c.bone("runes", (0, 7, 0))
    for x, z, w, d in ((0, -8, 3, 0.8), (0, 8, 3, 0.8), (-8, 0, 0.8, 3), (8, 0, 0.8, 3)):
        c.put("runes", x, 5, z, w, 4, d, ARCANE)
    c.idle = {0: {"runes": O, "lid.pos": O}, 40: {"runes": (0, 180, 0), "lid.pos": (0, 0.8, 0)}, 80: {"runes": (0, 360, 0), "lid.pos": O}}
    c.open = {0: {"lid": O, "lid.pos": O, "runes": O, "runes.pos": O}, 8: {"lid.pos": (0, 3, 0), "lid": (0, 90, 0), "runes": (0, 200, 0)},
              20: {"lid.pos": (0, 7, 0), "lid": (0, 225, 0), "runes": (0, 540, 0), "runes.pos": (0, 5, 0)}}
    return c


def infernal_forge():
    """Cadinho: duas folhas de ferro se abrem sobre a lava."""
    c = Chest().tub(BASALT, FIRE, 14, 10, 14)
    c.corners("base", 6.4, 0, 6.4, 3, 11, 3, IRON).put("base", 0, 4, -7.2, 6, 3, 0.8, FIRE)
    for x in (-2, 0, 2):
        c.put("base", x, 3.6, -7.7, 0.6, 3.8, 0.6, IRON)
    del c.bones["lid"]
    for name, side in (("left", -1), ("right", 1)):
        c.bone(name, (side * 7, 10, 0))
        c.put(name, side * 3.5, 10, 0, 7, 2, 12, IRON).put(name, side * 3.2, 12, 0, 3, 1, 8, BASALT).put(name, side * 0.9, 12, 0, 1, 1.4, 3, GOLD)
    c.open = {0: {"left": O, "right": O}, 4: {"left": (0, 0, 3), "right": (0, 0, -3)}, 13: {"left": (0, 0, -124), "right": (0, 0, 124)}, 17: {"left": (0, 0, -115), "right": (0, 0, 115)}}
    return c


def cathedral_of_ashes():
    """Relicário em forma de capela: duas portas se abrem na frente."""
    c = Chest()
    c.put("base", 0, 0, 0, 15, 2, 13, ASH).put("base", 0, 2, 5, 12, 9, 1.5, ASH).both("base", 5.4, 2, 0, 1.4, 9, 10, ASH).put("base", 0, 2, 2, 9, 7, 4, FIRE)
    c.corners("base", 6, 2, 5, 1.6, 10, 1.6, GOLD)
    c.put("lid", 0, 11, 0, 14, 1.4, 13, GOLD).put("lid", 0, 12.4, 0, 10, 1.6, 11, ASH).put("lid", 0, 14, 0, 5, 1.4, 11, ASH).put("lid", 0, 15.4, 0, 1.2, 4, 1.2, GOLD).put("lid", 0, 17, 0, 3.6, 1.1, 1.1, GOLD)
    for name, side in (("left", -1), ("right", 1)):
        c.bone(name, (side * 5, 2, -4.6))
        c.put(name, side * 2.5, 2, -4.6, 5, 9, 1, ASH).put(name, side * 2.5, 4, -5.2, 2, 5, 0.5, FIRE).put(name, side * 0.6, 5.4, -5.3, 0.7, 1.6, 0.7, GOLD)
    c.open = {0: {"left": O, "right": O, "lid.pos": O}, 5: {"left": (0, 10, 0), "right": (0, -10, 0)}, 16: {"left": (0, 122, 0), "right": (0, -122, 0), "lid.pos": (0, 1.4, 0)},
              20: {"left": (0, 112, 0), "right": (0, -112, 0), "lid.pos": (0, 1, 0)}}
    return c


def void_sanctuary():
    """Cubo de obsidiana que se parte em oito e fica suspenso em volta do vazio."""
    c = Chest()
    del c.bones["lid"]
    c.put("base", 0, 4, 0, 7, 7, 7, VOID)
    c.idle, c.open = {0: {}, 40: {}, 80: {}}, {0: {}, 5: {}, 18: {}}
    for i in range(8):
        x, y, z = (1 if i & 1 else -1), (1 if i & 2 else -1), (1 if i & 4 else -1)
        name = f"piece{i}"
        c.bone(name, (x * 3.6, 7.5 + y * 3.6, z * 3.6))
        c.put(name, x * 3.7, 0.6 if y < 0 else 8, z * 3.7, 6.6, 6.6, 6.6, OBSIDIAN).put(name, x * 6.2, 0.2 if y < 0 else 12.6, z * 6.2, 2.2, 2.4, 2.2, GOLD)
        drift = (-x * 0.5, y * 0.5, z * 0.5)
        for tick, place in ((0, O), (40, drift if y > 0 else O), (80, O)):
            c.idle[tick][name + ".pos"] = place
        far = (-x * (5 if y > 0 else 2), 6 if y > 0 else 0, z * (5 if y > 0 else 2))
        for tick, place in ((0, O), (5, (x * 0.4, -y * 0.3, -z * 0.4)), (18, far)):
            c.open[tick][name + ".pos"] = place
        c.open[0][name], c.open[18][name] = O, ((z * 30, 45 * x, x * 25) if y > 0 else O)
    return c


def broken_observatory():
    """Cúpula: gira e se abre em duas metades, com anéis em volta do céu guardado dentro."""
    c = Chest().tub(NIGHT, STAR, 13, 7, 13)
    c.corners("base", 6, 0, 6, 2, 8, 2, SILVER).put("base", 0, 3, -6.8, 3, 3, 0.8, STAR, ("z", 45))
    del c.bones["lid"]
    c.bone("dome", (0, 7, 0))
    for name, side in (("left", -1), ("right", 1)):
        c.bone(name, (side * 6.5, 7, 0), "dome")
        c.put(name, side * 3.2, 7, 0, 6.4, 3, 12.8, NIGHT).put(name, side * 2.6, 10, 0, 5.2, 2, 10, NIGHT).put(name, side * 1.6, 12, 0, 3.2, 1.2, 6, SILVER)
        c.put(name, side * 5.6, 10, -2, 1, 1, 1, STAR).put(name, side * 3.4, 12, 3, 1, 0.8, 1, STAR)
    c.bone("ring", (0, 9, 0))
    for x, z, w, d in ((0, -8.2, 17, 0.7), (0, 8.2, 17, 0.7), (-8.2, 0, 0.7, 16), (8.2, 0, 0.7, 16)):
        c.put("ring", x, 8.6, z, w, 0.8, d, GOLD)
    c.idle = {0: {"ring": (0, 0, 9)}, 40: {"ring": (0, 180, 9)}, 80: {"ring": (0, 360, 9)}}
    c.open = {0: {"dome": O, "left": O, "right": O, "ring": (0, 0, 9)}, 8: {"dome": (0, 90, 0), "left": O, "right": O, "ring": (0, 90, 30)},
              20: {"dome": (0, 90, 0), "left": (0, 0, -100), "right": (0, 0, 100), "ring": (0, 270, 0)}}
    return c


def rusted_mine():
    """Caixote de mineiro com uma lanterna na tampa."""
    c = Chest().tub(WOOD, COAL, 14, 9, 12)
    c.corners("base", 6, 0, 5.2, 2.6, 9.4, 2.2, COPPER).put("base", 0, 2, -6.2, 11, 1.4, 0.6, COPPER)
    c.bones["lid"] = ("root", (0, 9, 6))
    c.put("lid", 0, 9, 0, 14.6, 2.6, 12.6, WOOD).both("lid", 4.6, 8.8, 0, 1.8, 3.2, 13.2, COPPER).put("lid", 0, 7.6, -6.5, 3, 3, 1, COPPER)
    c.put("lid", 0, 11.6, 1, 4, 0.8, 4, COPPER).put("lid", 0, 12.4, 1, 3, 3, 3, COAL).put("lid", 0, 15.4, 1, 4, 0.8, 4, COPPER)
    c.open = hinge()
    return c


def goblin_den():
    """Uma bocarra de couro remendado: a tampa abre aos trancos, como quem morde."""
    c = Chest().tub(MUD, VENOM, 15, 8, 13)
    for x in (-6, -3, 0, 3, 6):
        c.put("base", x, 7, -6.6, 1.2, 2.6, 1.2, BONE).put("lid", x + 1.4 if x < 6 else -7, 7, -7, 1, 2.4, 1, BONE)
    c.both("base", 7.6, 2, 0, 1, 3, 4, LEATHER)
    c.bones["lid"] = ("root", (0, 8.6, 6.5))
    c.put("lid", 0, 9, 0, 15.4, 3, 13.6, MUD).put("lid", 0, 12, 0.6, 11, 2, 10, LEATHER).both("lid", 3.6, 11.4, -6.4, 2.6, 2.2, 1, VENOM)
    c.both("lid", 7.4, 11, 0, 2, 6, 2, BONE, ("z", -22.5)).put("lid", 2, 13.4, 2, 4, 1, 4, WOOD, ("y", 22.5))
    c.open = {0: {"lid": O}, 3: {"lid": (-30, 0, 4)}, 6: {"lid": (-6, 0, -3)}, 9: {"lid": (-60, 0, 5)}, 11: {"lid": (-38, 0, -4)}, 16: {"lid": (-98, 0, 0)}, 19: {"lid": (-90, 0, 0)}}
    return c


def rotten_garden():
    """Toco com um cogumelo por tampa."""
    c = Chest().tub(STEM, SPORE, 11, 8, 11)
    c.corners("base", 5.4, 0, 5.4, 3, 3, 3, MOSSY).put("base", 0, 0, -6.4, 5, 1.6, 3, MOSSY).put("base", 4.6, 3, -6, 2, 3, 2, STEM).put("base", 4.6, 6, -6, 4, 1.6, 4, CAP)
    c.bones["lid"] = ("root", (0, 8, 6))
    c.put("lid", 0, 8, 0, 16, 3.4, 16, CAP).put("lid", 0, 11.4, 0, 12, 2.4, 12, CAP).put("lid", 0, 13.8, 0, 6, 1.2, 6, CAP)
    for x, y, z, s in ((-4, 13.4, -3, 3), (4, 13.4, 2, 2.4), (0, 14.6, 0, 2.2)):
        c.put("lid", x, y, z, s, 0.9, s, SPORE)
    c.both("lid", 7.8, 9, -3, 0.8, 1.6, 2.4, SPORE).put("lid", 2, 9, -7.9, 2.6, 1.6, 0.8, SPORE)
    c.idle = {0: {"lid.pos": O}, 30: {"lid.pos": (0, 0.6, 0)}, 60: {"lid.pos": O}}
    c.open = {0: {"lid": O, "lid.pos": O}, 5: {"lid.pos": (0, -1, 0), "lid": O}, 12: {"lid.pos": (0, 3, 0), "lid": (-70, 0, 0)}, 18: {"lid.pos": (0, 0, 1), "lid": (-84, 0, 0)}}
    return c


def condemned_prison():
    """Uma cela pequena: o cadeado cai e a grade sobe."""
    c = Chest()
    c.put("base", 0, 0, 0, 15, 2.4, 14, IRON).put("base", 0, 2.4, 1, 10, 6, 8, SOUL).put("base", 0, 2.4, 6, 14, 10, 1.4, STONE).put("base", 0, 12.4, 0, 15, 2, 14, IRON)
    c.corners("base", 6.6, 2.4, 6, 1.6, 10, 1.6, IRON)
    for z in (-3, 0, 3):
        c.both("base", 6.6, 2.4, z, 0.9, 10, 0.9, IRON)
    c.both("base", 4.4, 14.4, 0, 1.4, 1, 1.4, IRON).put("base", 0, 15.2, 0, 10.2, 1.2, 1.4, IRON)
    c.bones["lid"] = ("root", (0, 12, -6))
    for x in (-4.5, -2.2, 2.2, 4.5):
        c.put("lid", x, 2.4, -6, 0.9, 10, 0.9, IRON)
    c.put("lid", 0, 4.4, -6, 11.6, 0.9, 1.1, IRON).put("lid", 0, 10, -6, 11.6, 0.9, 1.1, IRON)
    c.bone("lock", (0, 8.6, -7))
    c.put("lock", 0, 5.6, -7.2, 3.2, 3, 1.4, GOLD).both("lock", 1, 8.6, -7.2, 0.7, 1.6, 0.7, SILVER).put("lock", 0, 6.4, -8, 0.8, 1.4, 0.4, SOUL)
    c.open = {0: {"lock": O, "lock.pos": O, "lid.pos": O}, 4: {"lock": (0, 0, 20), "lock.pos": (0, 0.6, 0), "lid.pos": O}, 9: {"lock": (0, 0, 80), "lock.pos": (3, -5, -1), "lid.pos": O},
              20: {"lock": (0, 0, 90), "lock.pos": (3, -6, -1.4), "lid.pos": (0, 8.6, 0)}}
    return c


def frozen_vault():
    """Bloco de gelo que racha ao meio."""
    c = Chest().tub(ICE, FROST, 14, 6, 13)
    c.corners("base", 6.4, 0, 6, 3, 4, 3, SILVER)
    del c.bones["lid"]
    for name, side in (("left", -1), ("right", 1)):
        c.bone(name, (side * 7, 6, 0))
        c.put(name, side * 3.5, 6, 0, 7, 5, 12, ICE).put(name, side * 4, 11, 1, 5, 2, 8, ICE)
        c.put(name, side * 4.4, 11, -2.6, 2.4, 6, 2.4, FROST, ("z", -22.5 * side)).put(name, side * 5, 12, 2.6, 2, 4, 2, ICE, ("z", -22.5 * side)).put(name, side * 1.4, 8, -6.4, 2.2, 2.4, 0.9, SILVER)
    c.open = {0: {"left": O, "right": O, "left.pos": O, "right.pos": O}, 3: {"left": (0, 4, 0), "right": (0, -4, 0)}, 5: {"left": (0, -3, 0), "right": (0, 3, 0), "left.pos": O, "right.pos": O},
              15: {"left": (0, 0, -78), "right": (0, 0, 78), "left.pos": (2, 0, 0), "right.pos": (-2, 0, 0)}}
    return c


def silk_nest():
    """Casulo preso por quatro patas, que se abrem como pétalas."""
    c = Chest()
    del c.bones["lid"]
    c.put("base", 0, 0, 0, 13, 1.4, 13, SILK).put("base", 0, 1.4, 0, 10, 4, 10, SILK).put("base", 0, 5.4, 0, 8, 1.6, 8, VENOM)
    c.idle = {0: {}, 30: {}, 60: {}}
    c.open = {0: {}, 4: {}, 16: {}}
    for name, x, z in (("north", 0, -1), ("south", 0, 1), ("west", -1, 0), ("east", 1, 0)):
        c.bone(name, (x * 5.4, 5, z * 5.4))
        w, d = (9, 2.4) if z else (2.4, 9)
        c.put(name, x * 5, 5, z * 5, w, 5, d, SILK).put(name, x * 3, 10, z * 3, w * 0.66 if z else 4, 2.6, d * 0.66 if x else 4, SILK)
        c.put(name, x * 6.6, 3, z * 6.6, 1.6, 8, 1.6, CHITIN).put(name, x * 5, 11, z * 5, 1.6 if z else 5, 1.6, 1.6 if x else 5, CHITIN).put(name, x * 2.4, 12.4, z * 2.4, 1.4, 1.2, 1.4, VENOM)
        for tick, angle in ((0, 0), (30, 2.5), (60, 0)):
            c.idle[tick][name] = (angle * z, 0, angle * x)
        for tick, angle in ((0, 0), (4, -5), (16, 84)):
            c.open[tick][name] = (angle * z, 0, angle * x)
    return c


def iron_arsenal():
    """Cofre do exército: as espadas cruzadas saem e a tampa pesada sobe."""
    c = Chest().tub(IRON, COAL, 15, 9, 13)
    c.corners("base", 6.8, 0, 5.8, 2.2, 9.6, 2.2, SILVER)
    c.bones["lid"] = ("root", (0, 9, 6.5))
    c.put("lid", 0, 9, 0, 15.4, 2.6, 13.4, IRON).put("lid", 0, 11.6, 0, 12, 1.4, 10, IRON).both("lid", 5, 9, 0, 1.6, 4.4, 13.8, SILVER)
    c.bone("swords", (0, 6, -7))
    c.put("swords", 0, 0.4, -7.6, 1.6, 13, 0.7, SILVER, ("z", 45), (0, 6, -7.6)).put("swords", 0, 0.4, -8.2, 1.6, 13, 0.7, SILVER, ("z", -45), (0, 6, -8.2))
    c.put("swords", 0, 9.6, -7.6, 4.4, 1.2, 1.1, GOLD, ("z", 45), (0, 6, -7.6)).put("swords", 0, 9.6, -8.2, 4.4, 1.2, 1.1, GOLD, ("z", -45), (0, 6, -8.2))
    c.put("swords", 0, 3.6, -8.8, 4.6, 4.8, 0.8, VELVET).put("swords", 0, 5, -9.2, 2, 2, 0.6, COAL)
    c.open = {0: {"swords.pos": O, "swords": O, "lid": O}, 7: {"swords.pos": (0, 0, -1.6), "swords": (0, 0, 90), "lid": O}, 11: {"swords.pos": (0, -3.4, -1.6), "swords": (0, 0, 90), "lid": (3, 0, 0)},
              20: {"lid": (-102, 0, 0)}, 23: {"swords": (0, 0, 90), "swords.pos": (0, -3.4, -1.6), "lid": (-94, 0, 0)}}
    return c


def sunken_temple():
    """Ostra gigante com uma pérola."""
    c = Chest()
    c.put("base", 0, 0, 0, 10, 2, 10, PRISM).put("base", 0, 2, 0, 15, 3, 13, SHELL).put("base", 0, 5, 0.6, 11, 0.8, 9, SEA)
    c.bone("pearl", (0, 5.6, -1))
    c.put("pearl", 0, 5.6, -1, 3.6, 3.6, 3.6, SILK).put("pearl", 0, 6.2, -2.9, 1.6, 1.6, 0.4, SEA)
    c.bones["lid"] = ("root", (0, 6.4, 6))
    for x, tall in ((-6, 0), (-3, 1), (0, 1.6), (3, 1), (6, 0)):
        c.put("base", x, 3.6, -6.4 - tall * 0.4, 2.6, 2.6, 1.6, SHELL)
        c.put("lid", x, 6.4, -0.2 - tall * 0.3, 2.8, 4 + tall * 1.6, 13 + tall * 0.6, SHELL)
    c.put("lid", 0, 5.8, 0, 13, 1, 11, SEA).put("lid", 0, 12, 4, 4, 2, 4, PRISM)
    c.both("base", 7.4, 0, 4, 1.6, 7, 1.6, CAP).both("base", 6.4, 0, 6.8, 1.6, 4, 1.6, CAP)
    c.idle = {0: {"lid": O}, 40: {"lid": (-5, 0, 0)}, 80: {"lid": O}}
    c.open = {0: {"lid": O, "pearl.pos": O, "pearl": O}, 4: {"lid": (2, 0, 0)}, 16: {"lid": (-80, 0, 0), "pearl.pos": (0, 3, 0), "pearl": (0, 180, 0)}, 20: {"lid": (-74, 0, 0), "pearl.pos": (0, 2, 0), "pearl": (0, 225, 0)}}
    return c


def storm_citadel():
    """Para-raios nos cantos: a tampa sobe por eles, solta no ar."""
    c = Chest().tub(STORM, SPARK, 12, 9, 12)
    c.corners("base", 6.6, 0, 6.6, 1.6, 16, 1.6, COPPER).corners("base", 6.6, 16, 6.6, 2.4, 1.4, 2.4, SPARK).put("base", 0, 0, 0, 14.6, 1.6, 14.6, COPPER)
    c.put("base", 0.8, 5, -6.3, 1.6, 3, 0.7, SPARK, ("z", 22.5)).put("base", -0.6, 2.4, -6.3, 1.6, 3, 0.7, SPARK, ("z", 22.5))
    c.put("lid", 0, 9, 0, 12.4, 2.4, 12.4, STORM).put("lid", 0, 11.4, 0, 9, 1.4, 9, COPPER).put("lid", 0, 12.8, 0, 5, 1.4, 5, STORM).put("lid", 0, 14.2, 0, 2.6, 2.6, 2.6, SPARK, ("y", 45))
    c.bones["lid"] = ("root", (0, 10, 0))
    c.open = {0: {"lid.pos": O, "lid": O}, 2: {"lid.pos": (0.4, 0.3, 0), "lid": (0, 0, 2)}, 4: {"lid.pos": (-0.4, 0.3, 0), "lid": (0, 0, -2)}, 6: {"lid.pos": (0.4, 0.4, 0), "lid": (0, 0, 2)},
              12: {"lid.pos": (0, 8.6, 0), "lid": O}, 16: {"lid.pos": (0, 7, 0), "lid": O}}
    return c


def crimson_manor():
    """Caixão de ébano forrado de veludo: a tampa abre de lado."""
    c = Chest().tub(EBONY, VELVET, 10, 7, 16)
    c.both("base", 5.6, 0, -2.6, 1.6, 7, 7, EBONY).put("base", 0, 3.4, 1, 7, 0.9, 11, BLOOD).corners("base", 4.6, 0, 7.4, 1.6, 1, 1.6, GOLD)
    c.bones["lid"] = ("root", (5.4, 7, 0))
    c.put("lid", 0, 7, 0, 10.8, 2, 16.6, EBONY).both("lid", 5.8, 7, -2.6, 1.6, 2, 7.6, EBONY).put("lid", 0, 9, 0, 7.6, 1.4, 13, EBONY)
    c.put("lid", 0, 10.4, 0, 1.2, 0.7, 9, GOLD).put("lid", 0, 10.4, -2, 5, 0.7, 1.2, GOLD).put("lid", 0, 10.7, -2, 1.6, 0.8, 1.6, BLOOD, ("y", 45))
    c.both("lid", 2.6, 8, -8.6, 4, 1, 0.5, GOLD, ("z", 22.5)).put("lid", 0, 7.4, -8.7, 1.4, 1.8, 0.6, BLOOD)
    c.open = {0: {"lid": O}, 6: {"lid": (0, 0, 12)}, 9: {"lid": (0, 0, 9)}, 22: {"lid": (0, 0, 118)}, 26: {"lid": (0, 0, 110)}}
    return c


def clockwork_reliquary():
    """Relógio: os ponteiros correm, as engrenagens giram e a tampa abre."""
    c = Chest().tub(COPPER, SUN, 14, 9, 12)
    c.corners("base", 6.4, 0, 5.4, 2.2, 9.6, 2.2, GOLD)
    for name, side in (("gearLeft", -1), ("gearRight", 1)):
        c.bone(name, (side * 7.6, 5, 0))
        for angle in (0, 45):
            c.put(name, side * 7.7, 1.4, 0, 1, 7.2, 2, GOLD, ("x", angle) if angle else None).put(name, side * 7.7, 4, 0, 1, 2, 7.2, GOLD, ("x", angle) if angle else None)
        c.put(name, side * 8.1, 4, 0, 1, 2, 2, PATINA)
    c.bones["lid"] = ("root", (0, 9, 6))
    c.put("lid", 0, 9, 0, 14.6, 2.4, 12.6, COPPER).put("lid", 0, 11.4, 0, 11, 2, 10, PATINA)
    c.put("base", 0, 2, -6.4, 7, 7, 1, QUARTZ).put("base", 0, 1.4, -6.2, 8.2, 8.2, 0.8, GOLD)
    c.bone("hand", (0, 5.5, -7))
    c.bone("hour", (0, 5.5, -7))
    c.put("hand", 0, 5.2, -7.1, 0.7, 3.2, 0.5, DARK).put("hour", 1, 5.1, -7.2, 2.6, 0.8, 0.5, DARK).put("base", 0, 5, -7.3, 1, 1, 0.6, SUN)
    spin = lambda angle: {"gearLeft": (angle, 0, 0), "gearRight": (-angle, 0, 0), "hand": (0, 0, angle * 2), "hour": (0, 0, angle / 3)}
    c.idle = {0: spin(0), 80: spin(180)}
    c.open = {0: {**spin(0), "lid": O}, 10: {**spin(360), "lid": O}, 12: {"lid": (3, 0, 0)}, 22: {**spin(720), "lid": (-108, 0, 0)}, 25: {**spin(720), "lid": (-100, 0, 0)}}
    return c


def eclipse_sanctum():
    """Um sol coberto por um disco negro, entre asas de quartzo."""
    c = Chest().tub(QUARTZ, SUN, 13, 8, 12)
    c.corners("base", 6, 0, 5.4, 2.4, 9, 2.4, GOLD).put("base", 0, 2.4, -6.3, 4, 4, 0.8, OBSIDIAN, ("z", 45)).put("base", 0, 3.4, -6.7, 2, 2, 0.7, SUN, ("z", 45))
    del c.bones["lid"]
    for name, side in (("left", -1), ("right", 1)):
        c.bone(name, (side * 6.5, 8, 0))
        c.put(name, side * 3.3, 8, 0, 6.6, 2, 12.6, QUARTZ).put(name, side * 3.6, 10, 0, 4, 1, 9, GOLD)
        c.bone("wing" + name, (side * 6.6, 7, 4))
        for i in range(3):
            c.put("wing" + name, side * (7.4 + i * 1.3), 5 + i * 2.4, 4.6, 1.2, 8 - i, 3 - i * 0.6, QUARTZ if i < 2 else GOLD)
    c.bone("sun", (0, 14, 0))
    c.put("sun", 0, 12, 0, 4, 4, 4, SUN).put("sun", 0, 11, -2.6, 6, 6, 0.8, OBSIDIAN)
    for x, y, w, h in ((0, 17.6, 9, 0.9), (0, 9.6, 9, 0.9), (4.4, 10, 0.9, 8), (-4.4, 10, 0.9, 8)):
        c.put("sun", x, y, 0, w, h, 0.9, GOLD)
    c.idle = {0: {"sun": O, "sun.pos": O}, 40: {"sun": (0, 0, 180), "sun.pos": (0, 0.8, 0)}, 80: {"sun": (0, 0, 360), "sun.pos": O}}
    still = {"left": O, "right": O, "wingleft": O, "wingright": O}
    c.open = {0: {**still, "sun": O, "sun.pos": O}, 8: {**still, "sun": (0, 180, 0), "sun.pos": (0, 5, 0)},
              20: {"left": (0, 0, -112), "right": (0, 0, 112), "wingleft": (0, 26, 30), "wingright": (0, -26, -30), "sun": (0, 540, 0), "sun.pos": (0, 7, 0)}}
    return c


CHESTS = {build.__name__: (build, name, english) for build, name, english in (
    (forgotten_crypt, "Sarcófago da Cripta", "Crypt Sarcophagus"), (arcane_tower, "Baú de Runas", "Rune Chest"), (infernal_forge, "Cadinho da Forja", "Forge Crucible Chest"),
    (cathedral_of_ashes, "Relicário das Cinzas", "Ashen Reliquary"), (void_sanctuary, "Cubo do Vazio", "Void Cube"), (broken_observatory, "Baú das Estrelas", "Star Chest"),
    (rusted_mine, "Caixote do Mineiro", "Miner's Crate"), (goblin_den, "Bocarra Goblin", "Goblin Maw Chest"), (rotten_garden, "Baú de Cogumelo", "Mushroom Chest"),
    (condemned_prison, "Baú Gradeado", "Barred Chest"), (frozen_vault, "Baú Congelado", "Frozen Chest"), (silk_nest, "Casulo de Seda", "Silk Cocoon"),
    (iron_arsenal, "Cofre do Arsenal", "Arsenal Strongbox"), (sunken_temple, "Ostra do Templo", "Temple Clam"), (storm_citadel, "Baú da Tempestade", "Storm Chest"),
    (crimson_manor, "Caixão Carmesim", "Crimson Coffin"), (clockwork_reliquary, "Baú de Engrenagens", "Clockwork Chest"), (eclipse_sanctum, "Baú do Eclipse", "Eclipse Chest"))}


def crown(chest, rank):
    """O que só o baú do boss tem: um estrado e quatro pontas acesos na cor do rank."""
    light = glow("rank_" + rank, *RANKS[rank])
    chest.put("base", 0, -0.2, 0, 17.6, 1, 17.6, light)
    chest.corners("base", 8.3, 0.8, 8.3, 1.4, 3, 1.4, GOLD).corners("base", 8.3, 3.8, 8.3, 1, 1.6, 1, light)
    return chest


def save(name, chest):
    chest.write_geo(f"block/{name}", chest.bones)
    # Um baú que não faz nada parado ainda precisa da animação, para voltar à pose fechada.
    rest = {part: O for part in chest.open[0]}
    idle = {tick: {**rest, **pose} for tick, pose in (chest.idle or {0: {}, 20: {}}).items()}
    closing = {max(chest.open) - tick: pose for tick, pose in chest.open.items()}
    save_json({"format_version": "1.8.0", "animations": {"idle": animation(idle, loop=True), "open": animation(chest.open, hold=True),
                                                         "close": animation(closing)}}, f"animations/{name}.animation.json")


def item(name, chest):
    """O item é o mesmo desenho, parado, em um modelo comum do jogo."""
    for box in chest.boxes:
        for part in (box.start, box.end, box.origin):
            part[0] += 8
            part[2] += 8
    chest.write_item(name, object_display(chest))


if __name__ == "__main__":
    ranks = {ident: dungeon[0] for ident, dungeon in DUNGEONS.items()}
    texts = ({}, {})
    for ident, (build, *names) in CHESTS.items():
        block = f"{ident}_chest"
        save(block, build())
        if ident in ranks:
            save(f"{ident}_boss_chest", crown(build(), ranks[ident]))
        item(block, build())
        save_json({"textures": {"particle": f"minesla:item/{block}"}}, f"models/block/{block}.json")
        save_json({"variants": {"": {"model": f"minesla:block/{block}"}}}, f"blockstates/{block}.json")
        write({"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"minesla:{block}"}],
                                                     "conditions": [{"condition": "minecraft:survives_explosion"}]}]}, f"loot_table/blocks/{block}.json")
        for text, name in zip(texts, names):
            text[f"block.minesla.{block}"] = name
    dados_tag("minecraft/tags/block/mineable/pickaxe.json", *(f"minesla:{ident}_chest" for ident in CHESTS))
    for language, text in zip(("pt_br", "en_us"), texts):
        path = ASSETS / f"lang/{language}.json"
        path.write_text(json.dumps({**json.loads(path.read_text(encoding="utf-8")), **text}, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print("Baús:", len(CHESTS))
