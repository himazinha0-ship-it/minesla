"""Peças comuns dos geradores de modelos: caixas, pintura pixel art, atlas e exportação.

Um modelo é uma lista de caixas em pixels. Cada face recebe a sua própria pintura, com luz de cima, bordas
marcadas e o padrão do material, e vai para um atlas. O mesmo modelo pode virar item (JSON do jogo) ou
geometria do GeckoLib (armaduras e bosses).
"""
import json
import math
import zlib
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/minesla"


def rgb(value):
    return tuple(int(value[i:i + 2], 16) for i in (1, 3, 5))


def ramp(*colors):
    return [rgb(color) for color in colors]


class Material:
    """@param pattern metal, leather, crystal, cloth, bone, rock, lava, wood ou glow"""

    def __init__(self, name, colors, pattern="metal", glow=False, veins=None):
        self.name, self.colors, self.pattern, self.glow = name, colors, pattern, glow
        self.veins = rgb(veins) if veins else None


def noise(*key):
    return zlib.crc32(repr(key).encode()) / 0xFFFFFFFF


def paint(material, width, height, side):
    """Uma face. side: up, down, north, south, east, west."""
    image = Image.new("RGBA", (width, height))
    colors = material.colors
    last = len(colors) - 1
    seed = (material.name, width, height, side)
    for y in range(height):
        for x in range(width):
            tone = last * 0.52 + (0.45 if side == "up" else -0.45 if side == "down" else 0)
            tone += 0.55 * (0.5 - (y + 0.5) / height)
            grain = noise(seed, x, y)
            pattern = material.pattern
            if pattern == "metal":
                tone += 0.35 * math.sin((x + y * 0.6) * 1.1) + (grain - 0.5) * 0.35
            elif pattern == "crystal":
                tone += 0.9 * (((x * 2 + y) // 3) % 3 - 1) + (grain - 0.5) * 0.3
            elif pattern == "leather":
                tone += 0.9 if (y + x // 2) % 3 == 0 else -0.35
            elif pattern == "cloth":
                tone += 0.35 * math.sin(x * 1.7) + (grain - 0.5) * 0.5
            elif pattern == "bone":
                tone += (grain - 0.5) * 0.6 + (-0.9 if noise(seed, x // 2, y // 3) > 0.86 else 0)
            elif pattern in ("rock", "lava"):
                tone += (noise(seed, x // 2, y // 2) - 0.5) * 1.5 + (grain - 0.5) * 0.6
            elif pattern == "wood":
                tone += 0.6 * math.sin(x * 2.1 + math.sin(y * 0.7)) + (grain - 0.5) * 0.3
            elif pattern == "glow":
                center = max(abs((x + 0.5) / width - 0.5), abs((y + 0.5) / height - 0.5))
                tone = last - center * 2.6 + (grain - 0.5) * 0.5
            if pattern not in ("glow", "leather") and min(width, height) > 2:
                if y == 0 or x == 0:
                    tone += 0.75
                if y == height - 1 or x == width - 1:
                    tone -= 0.8
            color = colors[max(0, min(last, round(tone)))]
            if material.veins and width > 1 and height > 2:
                crack = abs(math.sin(x * 0.9 + noise(seed, "v") * 6 + math.sin(y * 0.8) * 1.6))
                if crack < 0.16 + (0.1 if pattern == "lava" else 0):
                    color = material.veins
            image.putpixel((x, y), (*color, 255))
    return image


FACES = ("north", "south", "east", "west", "up", "down")


class Box:
    def __init__(self, start, end, material, rotation=None, origin=None, bone=None):
        self.start = [min(a, b) for a, b in zip(start, end)]
        self.end = [max(a, b) for a, b in zip(start, end)]
        self.material, self.bone = material, bone
        self.rotation = rotation  # (eixo, graus)
        self.origin = list(origin) if origin else [(a + b) / 2 for a, b in zip(self.start, self.end)]

    def face_size(self, side):
        w, h, d = (b - a for a, b in zip(self.start, self.end))
        size = {"up": (w, d), "down": (w, d), "north": (w, h), "south": (w, h)}.get(side, (d, h))
        return tuple(max(1, min(48, round(v))) for v in size)


class Model:
    def __init__(self):
        self.boxes = []

    def box(self, start, end, material, rotation=None, origin=None, bone=None):
        self.boxes.append(Box(start, end, material, rotation, origin, bone))
        return self

    def center(self, x, y, z, w, h, d, material, rotation=None, origin=None, bone=None):
        """Caixa pelo centro em x e z, e pela base em y."""
        return self.box((x - w / 2, y, z - d / 2), (x + w / 2, y + h, z + d / 2), material, rotation, origin, bone)

    def mirror_x(self, start, end, material, rotation=None, origin=None, axis=8.0, bones=(None, None)):
        """A caixa e o seu reflexo no plano x = axis."""
        self.box(start, end, material, rotation, origin, bones[0])
        flip = lambda p: (2 * axis - p[0], p[1], p[2])
        turned = rotation
        if rotation and rotation[0] in "yz":
            turned = (rotation[0], -rotation[1])
        return self.box(flip(start), flip(end), material, turned, flip(origin) if origin else None, bones[1])

    def atlas(self):
        """Empacota as faces em prateleiras. Devolve a imagem e a posição de cada (material, tamanho, lado)."""
        needed = {}
        for box in self.boxes:
            for side in FACES:
                shade = side if side in ("up", "down") else "side"
                needed[(box.material.name, *box.face_size(side), shade)] = box.material
        order = sorted(needed, key=lambda key: (-key[2], -key[1], key))
        size = 16
        while True:
            places, x, y, shelf = {}, 0, 0, 0
            for key in order:
                if x + key[1] > size:
                    x, y, shelf = 0, y + shelf, 0
                if y + key[2] > size or key[1] > size:
                    break
                places[key] = (x, y)
                x, shelf = x + key[1], max(shelf, key[2])
            if len(places) == len(order):
                break
            size *= 2
        image = Image.new("RGBA", (size, size))
        for key, place in places.items():
            image.paste(paint(needed[key], key[1], key[2], key[3]), place)
        return image, places

    @staticmethod
    def place(places, box, side):
        shade = side if side in ("up", "down") else "side"
        return places[(box.material.name, *box.face_size(side), shade)]

    def bounds(self):
        return ([min(b.start[i] for b in self.boxes) for i in range(3)],
                [max(b.end[i] for b in self.boxes) for i in range(3)])

    def write_item(self, name, display):
        image, places = self.atlas()
        scale = 16 / image.width
        elements = []
        for box in self.boxes:
            faces = {}
            for side in FACES:
                u, v = self.place(places, box, side)
                w, h = box.face_size(side)
                faces[side] = {"uv": [round(n * scale, 4) for n in (u, v, u + w, v + h)], "texture": "#0"}
            element = {"from": [round(n, 3) for n in box.start], "to": [round(n, 3) for n in box.end], "faces": faces}
            if any(n < -16 or n > 32 for n in box.start + box.end):
                raise ValueError(f"{name}: caixa fora do limite do jogo: {box.start} {box.end}")
            if box.rotation:
                element["rotation"] = {"axis": box.rotation[0], "angle": box.rotation[1],
                                       "origin": [round(n, 3) for n in box.origin]}
            if box.material.glow:
                element["neoforge_data"] = {"block_light": 15, "sky_light": 15}
            elements.append(element)
        texture = f"minesla:item/{name}"
        save_image(image, f"textures/item/{name}.png")
        save_json({"gui_light": "side", "textures": {"0": texture, "particle": texture}, "elements": elements,
                   "display": display}, f"models/item/{name}.json")

    def write_geo(self, name, bones):
        """bones: {nome: (pai ou None, pivô)}. As caixas dizem a que osso pertencem."""
        image, places = self.atlas()
        output = []
        for bone, (parent, pivot) in bones.items():
            cubes = []
            for box in self.boxes:
                if box.bone != bone:
                    continue
                uv = {}
                for side in FACES:
                    u, v = self.place(places, box, side)
                    w, h = box.face_size(side)
                    uv[side] = {"uv": [u, v], "uv_size": [w, h]}
                cube = {"origin": [round(n, 3) for n in box.start],
                        "size": [round(b - a, 3) for a, b in zip(box.start, box.end)], "uv": uv}
                if box.rotation:
                    axis, angle = box.rotation
                    # O Bedrock gira x e y no sentido contrário ao dos modelos de item.
                    turn = {"x": [-angle, 0, 0], "y": [0, -angle, 0], "z": [0, 0, angle]}[axis]
                    cube.update(pivot=[round(n, 3) for n in box.origin], rotation=turn)
                cubes.append(cube)
            entry = {"name": bone, "pivot": list(pivot), "cubes": cubes}
            if parent:
                entry["parent"] = parent
            output.append(entry)
        save_image(image, f"textures/{name}.png")
        if any(box.material.glow for box in self.boxes):
            glow = Image.new("RGBA", image.size)
            for box in self.boxes:
                if box.material.glow:
                    for side in FACES:
                        u, v = self.place(places, box, side)
                        w, h = box.face_size(side)
                        glow.paste(image.crop((u, v, u + w, v + h)), (u, v))
            save_image(glow, f"textures/{name}_glowmask.png")
        save_json({"format_version": "1.12.0", "minecraft:geometry": [{
            "description": {"identifier": f"geometry.{name.replace('/', '.')}", "texture_width": image.width,
                            "texture_height": image.height, "visible_bounds_width": 6, "visible_bounds_height": 6,
                            "visible_bounds_offset": [0, 2, 0]},
            "bones": output}]}, f"geo/{name}.geo.json")


def save_image(image, path):
    target = ASSETS / path
    target.parent.mkdir(parents=True, exist_ok=True)
    image.save(target)


def save_json(data, path, root=ASSETS):
    target = root / path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(data, ensure_ascii=False, separators=(",", ":")) + "\n", encoding="utf-8")


def transform(rotation=(0, 0, 0), translation=(0, 0, 0), scale=1.0):
    return {"rotation": list(rotation), "translation": [round(max(-80, min(80, n)), 3) for n in translation],
            "scale": [round(scale, 3)] * 3}


def held_display(model, scale=0.85, first=0.68, grip=2.0, gui_tilt=-45):
    """Arma em pé no eixo y, segurada na altura ``grip``. Calcula o enquadramento do inventário sozinho."""
    low, high = model.bounds()
    middle = [(a + b) / 2 - 8 for a, b in zip(low, high)]
    length = high[1] - low[1]
    width = high[0] - low[0]
    angle = math.radians(gui_tilt)
    size = min(1.15, 21.5 / (length + width * 0.55))
    offset = (-(middle[0] * math.cos(angle) - middle[1] * math.sin(angle)) * size,
              -(middle[0] * math.sin(angle) + middle[1] * math.cos(angle)) * size, 0)
    # O punho dos itens vanilla fica 6 pixels abaixo do centro; a diferença é compensada aqui.
    lift = 8 - 6 - grip
    third = transform((0, -90, 10), (0, 4 + lift * scale, 0.5), scale)
    left = transform((0, 90, -10), (0, 4 + lift * scale, 0.5), scale)
    near = transform((0, -90, -20), (1.13, 3.2 + lift * first, 1.13), first)
    near_left = transform((0, 90, 20), (1.13, 3.2 + lift * first, 1.13), first)
    return {"thirdperson_righthand": third, "thirdperson_lefthand": left, "firstperson_righthand": near,
            "firstperson_lefthand": near_left, "gui": transform((0, 0, gui_tilt), offset, size),
            "ground": transform((0, 0, -45), (0, 2, 0), 0.45),
            "fixed": transform((0, 180, -gui_tilt), (-offset[0], offset[1], 0), size)}


def object_display(model, size=13.0, hand=0.4):
    """Objeto compacto, visto de cima e de lado no inventário."""
    low, high = model.bounds()
    middle = [(a + b) / 2 - 8 for a, b in zip(low, high)]
    span = max(b - a for a, b in zip(low, high))
    scale = size / span

    def centered(rx, ry, factor):
        # Posição do centro depois de girar em y e depois em x.
        x, y, z = middle
        cy, sy, cx, sx = (f(math.radians(a)) for a, f in ((ry, math.cos), (ry, math.sin), (rx, math.cos), (rx, math.sin)))
        x, z = x * cy + z * sy, -x * sy + z * cy
        y, z = y * cx - z * sx, y * sx + z * cx
        return transform((rx, ry, 0), (-x * factor, -y * factor, -z * factor), factor)

    def raised(entry, dx, dy, dz):
        entry["translation"] = [round(a + b, 3) for a, b in zip(entry["translation"], (dx, dy, dz))]
        return entry

    unit = 16 / span * hand
    return {"gui": centered(25, 215, scale), "fixed": centered(0, 0, scale * 0.9),
            "ground": raised(centered(0, 0, unit), 0, 3, 0),
            "thirdperson_righthand": raised(centered(0, 0, unit), 0, 2.5, 1),
            "firstperson_righthand": raised(centered(0, 45, unit), 0, 4, -1)}
