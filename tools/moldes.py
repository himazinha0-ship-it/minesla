"""Motor dos blocos decorativos: caixas com texturas de 16 x 16, cortadas em blocos vizinhos quando o móvel ocupa mais de um.

As medidas são em pixels (16 = 1 bloco). A frente do móvel olha para o norte, que é z = 0. Quase todas as texturas são as do próprio
jogo, para os móveis combinarem com os prédios e com qualquer pacote de texturas. Não roda sozinho.
"""
import math

from modelagem import save_json, transform

MC, OWN = "minecraft:block/", "minesla:block/decor/"
FACES = ("down", "up", "north", "south", "west", "east")
CUTOUT = "minecraft:cutout"
CLEAR = "minecraft:translucent"


def path(texture):
    """``nome`` é uma textura de bloco do jogo; ``~nome``, uma nossa; ``item/nome``, um item do jogo."""
    if texture.startswith("~"):
        return OWN + texture[1:]
    if texture.startswith(("minesla:", "minecraft:")):
        return texture
    return "minecraft:" + texture if texture.startswith("item/") else MC + texture


class Part:
    def __init__(self, start, end, texture, turn, origin, fit, glow, only, turns):
        self.start = [min(a, b) for a, b in zip(start, end)]
        self.end = [max(a, b) for a, b in zip(start, end)]
        self.texture = texture if isinstance(texture, dict) else {"all": texture}
        self.turn = turn
        self.origin = origin or [(a + b) / 2 for a, b in zip(self.start, self.end)]
        self.fit, self.glow, self.only, self.turns = fit, glow, only, turns

    def side(self, face):
        t = self.texture
        return t.get(face) or (t.get("side") if face not in ("up", "down") else t.get("end")) or t.get("all") or t.get("side") or t.get("end")


def spread(low, high):
    """Onde uma faixa começa e termina na textura. Quem passa da borda do bloco recomeça do outro lado."""
    size = high - low
    if size >= 16:
        return 0, 16
    start = low % 16
    if start + size > 16:
        start = 16 - size
    return start, start + size


class Design:
    """Um móvel de ``size`` blocos (largura, altura, fundo)."""

    def __init__(self, size=(1, 1, 1)):
        self.size = size
        self.parts = []
        self.flames = []
        self.solid = []
        self.render = None

    def box(self, x0, y0, z0, x1, y1, z1, texture, turn=None, origin=None, fit=False, glow=False, only=None, turns=0):
        self.parts.append(Part((x0, y0, z0), (x1, y1, z1), texture, turn, origin, fit, glow, only, turns))
        return self

    def mid(self, x, y, z, w, h, d, texture, turn=None, origin=None, **more):
        """Pelo centro em x e z e pela base em y."""
        return self.box(x - w / 2, y, z - d / 2, x + w / 2, y + h, z + d / 2, texture, turn, origin, **more)

    def pair(self, x0, y0, z0, x1, y1, z1, texture, turn=None, origin=None, **more):
        """A caixa e o reflexo dela no meio da largura."""
        w = self.size[0] * 16
        self.box(x0, y0, z0, x1, y1, z1, texture, turn, origin, **more)
        mirrored = (turn[0], -turn[1]) if turn and turn[0] in "yz" else turn
        return self.box(w - x1, y0, z0, w - x0, y1, z1, texture, mirrored, (w - origin[0], *origin[1:]) if origin else None, **more)

    def legs(self, x0, z0, x1, z1, height, thick, texture, base=0):
        for x in (x0, x1 - thick):
            for z in (z0, z1 - thick):
                self.box(x, base, z, x + thick, base + height, z + thick, texture)
        return self

    def sprite(self, x0, y0, x1, y1, z, texture, both=True):
        """Um desenho em pé, sem espessura, de frente para o norte."""
        self.render = self.render or CUTOUT
        return self.box(x0, y0, z, x1, y1, z, texture, fit=True, only=("north", "south") if both else ("north",))

    def flat(self, x0, z0, x1, z1, y, texture, turn=None, **more):
        self.render = self.render or CUTOUT
        return self.box(x0, y, z0, x1, y, z1, texture, turn, fit=True, only=("up", "down"), **more)

    def flame(self, x, y, z):
        """Onde sai a chama de uma vela ou lanterna."""
        self.flames.append((x, y, z))
        return self

    def hold(self, *boxes):
        """O corpo sólido, quando a caixa em volta de tudo não serve."""
        self.solid.extend(boxes)
        return self

    # Corte

    def cells(self):
        w, h, d = self.size
        return [(x, y, z) for y in range(h) for z in range(d) for x in range(w)]

    def _slices(self, part):
        """Os pedaços de uma caixa: (célula, começo, fim, faces de corte que não aparecem)."""
        def home(value, axis):
            return min(self.size[axis] - 1, max(0, math.floor(value / 16)))
        if part.turn:
            middle = [(a + b) / 2 for a, b in zip(part.start, part.end)]
            yield tuple(home(middle[i], i) for i in range(3)), part.start, part.end, set()
            return
        ranges = []
        for axis in range(3):
            low, high = part.start[axis], part.end[axis]
            first, last = home(low, axis), home(high - 1e-6 if high > low else high, axis)
            ranges.append([(cell, low if cell == first else cell * 16, high if cell == last else cell * 16 + 16, cell == first, cell == last)
                           for cell in range(first, last + 1)])
        names = (("west", "east"), ("down", "up"), ("north", "south"))
        for x in ranges[0]:
            for y in ranges[1]:
                for z in ranges[2]:
                    hidden = set()
                    for axis, piece in enumerate((x, y, z)):
                        if not piece[3]:
                            hidden.add(names[axis][0])
                        if not piece[4]:
                            hidden.add(names[axis][1])
                    yield (x[0], y[0], z[0]), [x[1], y[1], z[1]], [x[2], y[2], z[2]], hidden

    def elements(self, cell=None, offset=(0, 0, 0), scale=1.0):
        """As caixas de um bloco do móvel, ou de todos juntos. Devolve (elementos, texturas)."""
        textures, elements, solid = {}, [], []
        for part in self.parts:
            pieces = self._slices(part) if cell is not None else [(None, part.start, part.end, set())]
            for at, low, high, hidden in pieces:
                if at != cell:
                    continue
                shift = [c * 16 for c in cell] if cell else [0, 0, 0]
                a = [low[i] - shift[i] for i in range(3)]
                b = [high[i] - shift[i] for i in range(3)]
                faces = {}
                for face in FACES:
                    if face in hidden or part.only and face not in part.only:
                        continue
                    flat = [b[i] - a[i] < 1e-6 for i in range(3)]
                    if not part.only and (flat[0] and face not in ("west", "east") or flat[1] and face not in ("up", "down")
                                          or flat[2] and face not in ("north", "south")):
                        continue
                    texture = part.side(face)
                    key = textures.setdefault(path(texture), f"t{len(textures)}")
                    entry = {"uv": self._uv(part, face, a, b, low, high), "texture": "#" + key}
                    if part.turns:
                        entry["rotation"] = part.turns
                    if cell is not None and not part.turn and self._touches(face, a, b):
                        entry["cullface"] = face
                    faces[face] = entry
                if not faces:
                    continue
                move = lambda p: [round(min(32, max(-16, p[i] * scale + offset[i])), 3) for i in range(3)]
                element = {"from": move(a), "to": move(b), "faces": faces}
                if part.turn:
                    element["rotation"] = {"axis": part.turn[0], "angle": part.turn[1],
                                           "origin": [round((part.origin[i] - shift[i]) * scale + offset[i], 3) for i in range(3)]}
                if part.glow:
                    element["shade"] = False
                    element["neoforge_data"] = {"block_light": 15, "sky_light": 15, "ambient_occlusion": False}
                elements.append(element)
                if not part.turn and not part.only and not any(flat):
                    solid.append(element)
        if not self.render:
            self._drop_covered(elements, solid)
        used = {face["texture"][1:] for element in elements for face in element["faces"].values()}
        return elements, {key: value for value, key in textures.items() if key in used}

    @staticmethod
    def _drop_covered(elements, solid):
        """Tira as faces que outra caixa do mesmo bloco tapa por inteiro: ninguém as vê, e em uma cidade são centenas de milhares."""
        for element in elements:
            if "rotation" in element:
                continue
            for face in list(element["faces"]):
                axis = 1 if face in ("up", "down") else 2 if face in ("north", "south") else 0
                positive = face in ("up", "south", "east")
                plane = element["to" if positive else "from"][axis]
                others = [i for i in range(3) if i != axis]
                for cover in solid:
                    if cover is element or not all(cover["from"][i] <= element["from"][i] and cover["to"][i] >= element["to"][i] for i in others):
                        continue
                    if cover["from"][axis] <= plane < cover["to"][axis] if positive else cover["from"][axis] < plane <= cover["to"][axis]:
                        del element["faces"][face]
                        break
        elements[:] = [each for each in elements if each["faces"]]

    @staticmethod
    def _touches(face, a, b):
        axis, value, edge = {"down": (1, a, 0), "up": (1, b, 16), "north": (2, a, 0), "south": (2, b, 16), "west": (0, a, 0), "east": (0, b, 16)}[face]
        # Só quem está inteiro dentro do bloco some atrás do vizinho.
        return abs(value[axis] - edge) < 1e-6 and all(-1e-6 <= a[i] and b[i] <= 16 + 1e-6 for i in range(3))

    @staticmethod
    def _uv(part, face, a, b, low, high):
        across = 0 if face in ("up", "down", "north", "south") else 2
        down = 2 if face in ("up", "down") else 1
        # Norte e leste são vistos ao contrário, e a altura cresce para cima.
        flip_u, flip_v = face in ("north", "east"), face != "up"
        if part.fit:
            def fraction(axis, value):
                size = part.end[axis] - part.start[axis]
                return 16 * (value - part.start[axis]) / size if size else 0
            u = (fraction(across, low[across]), fraction(across, high[across]))
            v = (fraction(down, low[down]), fraction(down, high[down]))
        else:
            u, v = spread(a[across], b[across]), spread(a[down], b[down])
        if flip_u:
            u = (16 - u[1], 16 - u[0])
        if flip_v:
            v = (16 - v[1], 16 - v[0])
        return [round(n, 3) for n in (u[0], v[0], u[1], v[1])]

    # Arquivos

    def _model(self, elements, textures):
        particle = path(self.parts[0].side("up"))
        model = {"parent": "minecraft:block/block", "textures": {**textures, "particle": particle}, "elements": elements}
        if self.render:
            model["render_type"] = self.render
        return model

    def save(self, name):
        """Um modelo por bloco. Devolve os nomes, na ordem das células."""
        names = []
        for index, cell in enumerate(self.cells()):
            each = name if len(self.cells()) == 1 else f"{name}_{index}"
            save_json(self._model(*self.elements(cell)), f"models/block/decor/{each}.json")
            names.append(f"minesla:block/decor/{each}")
        return names

    def bounds(self):
        return [min(p.start[i] for p in self.parts) for i in range(3)], [max(p.end[i] for p in self.parts) for i in range(3)]

    def save_item(self, name, hand=0.4, turn=215):
        """O item mostra o móvel inteiro, reduzido para caber."""
        low, high = self.bounds()
        span = max(b - a for a, b in zip(low, high))
        scale = min(1.0, 30 / span)
        offset = [8 - (low[i] + high[i]) / 2 * scale for i in range(3)]
        single = len(self.cells()) == 1
        if single:
            model = {"parent": f"minesla:block/decor/{name}"}
            middle = [(a + b) / 2 - 8 for a, b in zip(low, high)]
            shown = span
        else:
            model = self._model(*self.elements(None, offset, scale))
            middle, shown = [0, 0, 0], span * scale
        model["display"] = display(middle, [b - a for a, b in zip(low, high)], shown, hand, turn)
        save_json(model, f"models/item/{name}.json")

    def shapes(self):
        """As caixas de colisão de cada célula."""
        if not self.solid:
            low, high = self.bounds()
            self.solid.append((*low, *high))
        output = []
        for cx, cy, cz in self.cells():
            boxes = []
            for box in self.solid:
                a = [max(0, box[i] - c * 16) for i, c in enumerate((cx, cy, cz))]
                b = [min(16, box[i + 3] - c * 16) for i, c in enumerate((cx, cy, cz))]
                if all(b[i] - a[i] > 0.01 for i in range(3)):
                    boxes.append([round(n, 2) for n in (*a, *b)])
            output.append(boxes)
        return output


def display(middle, size, span, hand=0.4, turn=215):
    """Enquadra o modelo no inventário, na mão e no chão."""
    def centered(rx, ry, factor, lift=(0, 0, 0)):
        x, y, z = middle
        cy, sy, cx, sx = (f(math.radians(a)) for a, f in ((ry, math.cos), (ry, math.sin), (rx, math.cos), (rx, math.sin)))
        x, z = x * cy + z * sy, -x * sy + z * cy
        y, z = y * cx - z * sx, y * sx + z * cx
        return transform((rx, ry, 0), [-n * factor + up for n, up in zip((x, y, z), lift)], factor)
    # Largura e altura na tela, com o modelo visto de quina.
    wide = (size[0] + size[2]) * 0.71
    tall = size[1] * 0.87 + (size[0] + size[2]) * 0.35
    fill = 15 / max(wide, tall) * (max(size) / span)
    unit = 16 / span * hand
    return {"gui": centered(30, turn, min(fill, 1.6)), "fixed": centered(0, 0, 14 / span), "ground": centered(0, 0, unit, (0, 3, 0)),
            "thirdperson_righthand": centered(75, 45, unit, (0, 2.5, 0)), "firstperson_righthand": centered(0, turn, unit, (0, 1, 0)),
            "head": centered(0, 0, 14 / span, (0, 10, 0))}
