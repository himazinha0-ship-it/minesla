#!/usr/bin/env python3
"""Blocos decorativos: modelos, estados, receitas, saques, tags, textos e a lista que o jogo lê. Uso: python3 tools/decoracao.py

Rode depois de ``gerar_dados.py`` e ``gerar_reinos.py``, que recriam as tags e os textos. As peças de cada reino estão em
``moveis.py``; as comuns, em ``enfeites.py``; o motor dos modelos, em ``moldes.py``.
"""
import copy
import json
import shutil

from PIL import Image, ImageDraw

import enfeites as e
import festivais
import gerar_dados as dados
import moveis as m
import texturas_decoracao
from modelagem import ASSETS, rgb, save_image, save_json
from moldes import OWN, Design

MOD, DATA = "minesla:", dados.DATA
FACINGS = {"north": 0, "east": 90, "south": 180, "west": 270}
BLOCKS, TEXT, RECIPES, TAGS = [], {}, [], {"axe": [], "pickaxe": [], "hoe": []}
TOOL = {"wood": "axe", "stone": "pickaxe", "metal": "pickaxe", "wool": "hoe"}


# Receitas: letra → ingrediente. As maiúsculas de cada reino mudam com o estilo.

KEYS = {"S": "minecraft:stick", "P": "#minecraft:planks", "L": "#minecraft:logs", "I": "minecraft:iron_ingot", "N": "minecraft:iron_nugget", "G": "minecraft:glass",
        "O": "minecraft:paper", "B": "minecraft:book", "C": "minecraft:candle", "T": "minecraft:torch", "K": "minecraft:lantern", "H": "minecraft:chest",
        "U": "minecraft:gold_ingot", "F": "#minecraft:small_flowers", "Q": "minecraft:quartz", "E": "minecraft:stone_bricks", "W": "#minecraft:wool",
        "V": "minecraft:water_bucket", "X": "minecraft:campfire", "Y": "minecraft:string", "Z": "minecraft:leather"}


def recipe(name, pattern, count=1, **own):
    keys = {letter: own.get(letter) or KEYS[letter] for letter in "".join(pattern) if letter != " "}
    keys = {letter: item if ":" in item else "minecraft:" + item for letter, item in keys.items()}
    special = next((item for item in reversed(keys.values()) if item[0] != "#" and item != "minecraft:stick"), "minecraft:stick")
    RECIPES.append((name, special, {"type": "minecraft:crafting_shaped", "category": "building", "pattern": pattern,
                    "key": {letter: {"tag": item[1:]} if item[0] == "#" else {"item": item} for letter, item in keys.items()},
                    "result": {"id": MOD + name, "count": count}}))


def mix(name, *items, count=1, unlock=None):
    items = [item if ":" in item else "minecraft:" + item for item in items]
    RECIPES.append((name, unlock or items[0], {"type": "minecraft:crafting_shapeless", "category": "misc",
                    "ingredients": [{"tag": item[1:]} if item[0] == "#" else {"item": item} for item in items], "result": {"id": MOD + name, "count": count}}))


# Estados

def facing_variants(model, extra="", turn=0):
    return {f"facing={side}{extra}": {"model": model, **({"y": (y + turn) % 360} if (y + turn) % 360 else {})} for side, y in FACINGS.items()}


def state(name, variants=None, parts=None):
    save_json({"variants": variants} if variants else {"multipart": parts}, f"blockstates/{name}.json")


def when(model, y=0, **conditions):
    return {**({"when": {key: value for key, value in conditions.items()}} if conditions else {}), "apply": {"model": model, **({"y": y} if y else {})}}


def boxes(design):
    return design.shapes()


def add(name, pt, en, kind, shapes, *, size=(1, 1, 1), sound="wood", strength=2.0, tab="decor", light=0, seat=None, flames=(), **extra):
    lights = light if isinstance(light, list) else [light] * len(shapes)
    BLOCKS.append({"id": name, "kind": kind, "size": list(size), "sound": sound, "strength": strength, "tab": tab, "light": lights, "shapes": shapes,
                   **({"seat": seat} if seat else {}), **({"flames": flames} if any(flames) else {}), **extra})
    TEXT[f"block.minesla.{name}"] = (pt, en)
    if sound in TOOL:
        TAGS[TOOL[sound]].append(MOD + name)
    write({"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": MOD + name}],
                                                 "conditions": [{"condition": "minecraft:survives_explosion"}]}]}, f"loot_table/blocks/{name}.json")


def write(data, path):
    dados.write(data, "minesla/" + path)


def flames_of(design):
    """As chamas de cada célula, em pixels dentro dela."""
    cells, output = design.cells(), []
    for cx, cy, cz in cells:
        output.append([[x - cx * 16, y - cy * 16, z - cz * 16] for x, y, z in design.flames
                       if min(design.size[0] - 1, max(0, int(x // 16))) == cx and min(design.size[1] - 1, int(y // 16)) == cy and min(design.size[2] - 1, max(0, int(z // 16))) == cz])
    return output


def piece(name, pt, en, design, kind="plain", hand=0.4, turn=215, **more):
    """Uma peça comum: um modelo por célula, virado para quatro lados."""
    models = design.save(name)
    design.save_item(name, hand, turn)
    if len(models) == 1:
        state(name, facing_variants(models[0]))
    else:
        variants = {}
        for index, model in enumerate(models):
            variants.update(facing_variants(model, f",part={index}"))
        state(name, variants)
    add(name, pt, en, kind, boxes(design), size=design.size, flames=flames_of(design), **more)


def turned(design, times=1):
    """O mesmo desenho girado de 90 em 90 graus, para montar o item das peças que se juntam."""
    for _ in range(times):
        design = copy.deepcopy(design)
        for part in design.parts:
            assert not part.turn, "peça que se junta não pode ter caixa inclinada"
            (x0, y0, z0), (x1, y1, z1) = part.start, part.end
            part.start, part.end = [16 - z1, y0, x0], [16 - z0, y1, x1]
            around = {"north": "east", "east": "south", "south": "west", "west": "north"}
            part.only = tuple(around.get(face, face) for face in part.only) if part.only else None
            part.texture = {around.get(key, key): value for key, value in part.texture.items()}
    return design


def together(name, *designs):
    whole = Design()
    for design in designs:
        whole.parts += design.parts
        whole.render = whole.render or design.render
    save_json(whole._model(*whole.elements((0, 0, 0))), f"models/block/decor/{name}_whole.json")
    whole.save_item(name)
    path = ASSETS / f"models/item/{name}.json"
    path.write_text(path.read_text().replace(f"block/decor/{name}\"", f"block/decor/{name}_whole\""))


def joined(name, pt, en, core, edge, corner=None, **more):
    """Mesa, tapete e tanque: o meio sempre, a beirada onde não há vizinho e o canto onde faltam dois."""
    parts = [when(core.save(name + "_core")[0])]
    rim, tip = edge.save(name + "_edge")[0], corner and corner.save(name + "_corner")[0]
    sides = list(FACINGS)
    for i, side in enumerate(sides):
        parts.append(when(rim, i * 90, **{side: "false"}))
        if tip:
            parts.append(when(tip, i * 90, **{side: "false", sides[(i + 1) % 4]: "false"}))
    state(name, parts=parts)
    together(name, core, *[turned(each, i) for each in (edge, corner) if each for i in range(4)])
    add(name, pt, en, "join", boxes(core), rim=boxes(edge)[0] if edge.solid else [], tip=boxes(corner)[0] if corner else [], **more)


# Peças de reino

def kingdom(s):
    pt, en = lambda text: f"{text} de {s.pt}", lambda text: f"{s.en} {text}"
    own = {"P": s.plank, "L": s.beam, "W": s.cloth, "R": s.rock, "A": s.accent}
    def craft(suffix, pattern, count=1):
        recipe(f"{s.id}_{suffix}", pattern, count, **own)
    def simple(suffix, names, build, **more):
        piece(f"{s.id}_{suffix}", pt(names[0]), en(names[1]), build(s), tab="furniture", style=s.id, **more)

    simple("chair", ("Cadeira", "Chair"), m.chair, seat=9.5)
    craft("chair", ["P  ", "PAP", "S S"], 2)
    simple("stool", ("Banqueta", "Stool"), m.stool, seat=10.5)
    craft("stool", ["PAP", "S S"], 2)
    simple("bench", ("Banco", "Bench"), m.bench, seat=9.5)
    craft("bench", ["PPP", "PAP", "S S"], 2)
    simple("armchair", ("Poltrona", "Armchair"), m.armchair, seat=9)
    craft("armchair", ["PWP", "WAW", "P P"])
    simple("throne", ("Trono", "Throne"), m.throne, seat=10, sound="stone", strength=3.0)
    craft("throne", ["UAU", "PWP", "RRR"])
    joined(f"{s.id}_table", pt("Mesa"), en("Table"), *m.table(s), tab="furniture", style=s.id, joins="table")
    craft("table", ["PPP", "SAS", "S S"], 4)

    straight, outer, inner = m.counter(s)
    name = f"{s.id}_counter"
    models = [each.save(f"{name}_{shape}")[0] for each, shape in ((straight, "straight"), (outer, "outer"), (inner, "inner"))]
    variants = facing_variants(models[0], ",shape=straight")
    for shape, model in (("outer", models[1]), ("inner", models[2])):
        variants.update(facing_variants(model, f",shape={shape}_left"))
        variants.update(facing_variants(model, f",shape={shape}_right", 90))
    state(name, variants)
    together(name, straight)
    add(name, pt("Balcão"), en("Counter"), "counter", boxes(straight), tab="furniture", style=s.id)
    craft("counter", ["LLL", "PAP", "PPP"], 4)
    name = f"{s.id}_counter_gate"
    shut, wide = m.counter_gate(s)
    models = [shut.save(name + "_shut")[0], wide.save(name + "_open")[0]]
    state(name, {**facing_variants(models[0], ",open=false"), **facing_variants(models[1], ",open=true")})
    together(name, shut)
    add(name, pt("Portinhola de Balcão"), en("Counter Gate"), "gate", boxes(shut), open=boxes(wide)[0], tab="furniture", style=s.id)
    craft("counter_gate", ["LLL", "SAS"], 2)

    simple("bookcase", ("Estante", "Bookcase"), m.bookcase, kind="storage", rows=3)
    craft("bookcase", ["PPP", "BAB", "PPP"])
    simple("wardrobe", ("Armário", "Wardrobe"), m.wardrobe, kind="storage", rows=6)
    craft("wardrobe", ["PAP", "PHP", "PHP"])
    simple("dresser", ("Cômoda", "Dresser"), m.dresser, kind="storage", rows=3)
    craft("dresser", ["PPP", "AHA", "PPP"])
    simple("double_bed", ("Cama de Casal", "Double Bed"), m.double_bed, kind="bed", turn=35)
    craft("double_bed", ["LAL", "WWW", "PPP"])

    name = f"{s.id}_curtain"
    shut, wide, rod = m.curtain(s)
    models = [each.save(f"{name}_{part}")[0] for each, part in ((shut, "shut"), (wide, "open"), (rod, "rod"))]
    parts = []
    for side, y in FACINGS.items():
        parts += [when(models[0], y, facing=side, open="false"), when(models[1], y, facing=side, open="true"), when(models[2], y, facing=side, top="true")]
    state(name, parts=parts)
    together(name, wide, rod)
    shut.hold((0, 0, 13, 16, 16, 14.4))
    add(name, pt("Cortina"), en("Curtain"), "curtain", boxes(shut), sound="wool", strength=0.8, tab="furniture", style=s.id)
    craft("curtain", ["SAS", "W W", "W W"], 4)
    core, edge = m.runner(s)
    core.hold((0, 0, 0, 16, 1, 16))
    joined(f"{s.id}_runner", pt("Tapete Longo"), en("Runner"), core, edge, sound="wool", strength=0.4, tab="furniture", style=s.id, joins="runner")
    craft("runner", ["WAW"], 6)
    simple("standard", ("Estandarte", "Standard"), m.standard, sound="wool", strength=0.8)
    craft("standard", ["SSS", "WAW", "WWW"], 2)
    simple("crest_glass", ("Vitral", "Crest Glass"), m.crest_glass, sound="glass", strength=0.4)
    craft("crest_glass", ["GGG", "GAG", "GWG"], 8)

    simple("wall_lantern", ("Lanterna de Parede", "Wall Lantern"), m.wall_lantern, sound="metal", light=14)
    craft("wall_lantern", ["SAS", " T ", " I "], 2)
    simple("chandelier", ("Lustre", "Chandelier"), m.chandelier, sound="metal", light=15)
    craft("chandelier", [" I ", "TAT", "ITI"])
    simple("candelabra", ("Candelabro", "Candelabra"), m.candelabra, sound="metal", light=13, strength=0.6)
    craft("candelabra", ["CCC", "NAN", " N "], 2)
    simple("street_lamp", ("Poste de Luz", "Street Lamp"), m.street_lamp, sound="metal", light=[0, 0, 15], strength=2.5)
    craft("street_lamp", [" K ", "SAS", " R "], 2)
    simple("fireplace", ("Lareira", "Fireplace"), m.fireplace, sound="stone", light=[0, 14, 0, 0, 0, 0], strength=3.0, hearth=True)
    craft("fireplace", ["RAR", "RXR", "RRR"])

    simple("statue", ("Estátua", "Statue"), m.statue, sound="stone", strength=3.0)
    craft("statue", [" A ", "RRR", "RRR"])
    simple("armor_display", ("Armadura de Enfeite", "Decorative Armor"), m.armor_display, sound="metal")
    craft("armor_display", ["IAI", "ISI", "PPP"])
    simple("screen", ("Biombo", "Folding Screen"), m.screen)
    craft("screen", ["SAS", "OOO", "SSS"])
    simple("flower_box", ("Floreira", "Flower Box"), m.flower_box, strength=1.0)
    craft("flower_box", ["AFA", "PPP"], 2)
    simple("vase", ("Vaso", "Vase"), m.vase, sound="stone", strength=0.8)
    craft("vase", ["RFR", " A "], 2)

    name = f"{s.id}_fence"
    post, side = m.fence(s)
    models = [post.save(name + "_post")[0], side.save(name + "_side")[0]]
    state(name, parts=[when(models[0]), *[when(models[1], y, **{at: "true"}) for at, y in FACINGS.items()]])
    together(name, post, side, turned(side, 2))
    add(name, pt("Cerca Trabalhada"), en("Ornate Fence"), "fence", [[]], tab="furniture", style=s.id)
    dados_tag("minecraft/tags/block/fences.json", MOD + name)
    craft("fence", ["LAL", "LSL"], 6)


# Peças comuns

SIGN_NAMES = {"weapons": ("das Armas", "Weapon"), "armor": ("das Armaduras", "Armor"), "tools": ("das Ferramentas", "Tool"), "food": ("da Comida", "Food"), "bakery": ("do Pão", "Bakery"),
              "potions": ("das Poções", "Potion"), "magic": ("da Magia", "Magic"), "building": ("da Construção", "Building"), "farm": ("da Fazenda", "Farm"), "hunter": ("da Caça", "Hunter"),
              "jewels": ("das Joias", "Jewel"), "travel": ("de Viagem", "Travel"), "utility": ("de Utilidades", "Utility"), "guild": ("da Guilda", "Guild"), "tavern": ("da Taverna", "Tavern")}
SIGN_ITEM = {"weapons": "iron_sword", "armor": "iron_chestplate", "tools": "iron_pickaxe", "food": "beef", "bakery": "bread", "potions": "glass_bottle", "magic": "book",
             "building": "brick", "farm": "wheat", "hunter": "bow", "jewels": "emerald", "travel": "compass", "utility": "tripwire_hook", "guild": "paper", "tavern": MOD + "wooden_mug"}
COLORS = {"white": ("Branco", "White"), "orange": ("Laranja", "Orange"), "magenta": ("Magenta", "Magenta"), "light_blue": ("Azul-claro", "Light Blue"), "yellow": ("Amarelo", "Yellow"),
          "lime": ("Verde-limão", "Lime"), "pink": ("Rosa", "Pink"), "gray": ("Cinza", "Gray"), "light_gray": ("Cinza-claro", "Light Gray"), "cyan": ("Ciano", "Cyan"),
          "purple": ("Roxo", "Purple"), "blue": ("Azul", "Blue"), "brown": ("Marrom", "Brown"), "green": ("Verde", "Green"), "red": ("Vermelho", "Red"), "black": ("Preto", "Black")}
DRINK_NAMES = {"beer": ("Caneca de Cerveja", "Mug of Beer"), "mead": ("Caneca de Hidromel", "Mug of Mead"), "cider": ("Caneca de Sidra", "Mug of Cider"),
               "red_wine": ("Taça de Vinho Tinto", "Glass of Red Wine"), "white_wine": ("Taça de Vinho Branco", "Glass of White Wine"),
               "berry_wine": ("Vinho de Amoras", "Berry Wine"), "hot_tea": ("Chá Quente", "Hot Tea")}


def common():
    keg = e.keg()
    barrel = keg.save("keg")[0]
    keg.save_item("keg")
    parts = [when(barrel, y, facing=side) for side, y in FACINGS.items()]
    for drink in e.DRINKS:
        label = e.keg_label(drink).save(f"keg_label_{drink}")[0]
        parts += [when(label, y, facing=side, drink=drink) for side, y in FACINGS.items()]
    state("keg", parts=parts)
    add("keg", "Barril de Bebida", "Drink Keg", "keg", boxes(keg))
    recipe("keg", ["PIP", "PRP", "PIP"], R="barrel")
    piece("wooden_mug", "Caneca", "Mug", e.mug(), "cup", 0.55, strength=0.2)
    recipe("wooden_mug", ["P P", "PNP"], 4)
    piece("crystal_goblet", "Taça", "Goblet", e.goblet(), "cup", 0.55, strength=0.2, sound="glass")
    recipe("crystal_goblet", ["G G", " G ", " G "], 4)
    for drink, (pt, en) in DRINK_NAMES.items():
        glass = drink in e.IN_GLASS
        piece(drink, pt, en, (e.goblet if glass else e.mug)(drink), "drink", 0.55, strength=0.2, sound="glass" if glass else "wood", empty="crystal_goblet" if glass else "wooden_mug")
        TEXT[f"item.minesla.{drink}"] = (pt, en)
    mix("hot_tea", MOD + "wooden_mug", "water_bucket", "sweet_berries", "sweet_berries", unlock="minecraft:sweet_berries")
    mix("berry_wine", MOD + "crystal_goblet", "sweet_berries", "sweet_berries", "sweet_berries", "sugar", unlock="minecraft:sweet_berries")

    piece("bottles", "Garrafas", "Bottles", e.bottles(), strength=0.2, sound="glass")
    recipe("bottles", ["XXX"], X="glass_bottle")
    piece("wine_rack", "Adega de Parede", "Wine Rack", e.wine_rack())
    recipe("wine_rack", ["PXP", "PXP", "PPP"], 2, X="glass_bottle")
    piece("plate", "Prato", "Plate", e.plate(), "display", 0.5, strength=0.2, sound="stone", shows="plate")
    recipe("plate", ["Q Q", " Q "], 4)
    piece("cheese_board", "Tábua de Queijo", "Cheese Board", e.cheese_board(), strength=0.3)
    recipe("cheese_board", [" X ", "PPP"], X=MOD + "silver_cheese")
    piece("bread_basket", "Cesta de Pão", "Bread Basket", e.bread_basket(), strength=0.3)
    recipe("bread_basket", ["XX", "SS"], X="bread")
    piece("fruit_bowl", "Fruteira", "Fruit Bowl", e.fruit_bowl(), strength=0.3)
    recipe("fruit_bowl", ["XX", " O"], X="apple", O="bowl")

    piece("book_pile", "Pilha de Livros", "Book Pile", e.book_pile(), strength=0.3, sound="wool")
    recipe("book_pile", ["B", "B", "B"])
    piece("scrolls", "Pergaminhos", "Scrolls", e.scrolls(), strength=0.3, sound="wool")
    recipe("scrolls", ["OOO", "Y Y"])
    piece("open_map", "Mapa Aberto", "Open Map", e.open_map(), strength=0.3, sound="wool", light=7)
    recipe("open_map", [" X ", "OCO"], X="map")
    piece("quill", "Pena com Tinteiro", "Quill and Ink", e.quill(), strength=0.3, sound="wool")
    recipe("quill", ["X ", "ZO"], X="feather", Z="ink_sac")

    # Feira
    piece("stall_post", "Poste de Barraca", "Stall Post", e.stall_post())
    recipe("stall_post", ["S S", "SLS"], 6)
    for color, (pt, en) in COLORS.items():
        shared = dict(sound="wool", strength=0.8, awning=color)
        piece(f"{color}_awning", f"Toldo {pt}", f"{en} Awning", e.awning(color), **shared)
        piece(f"{color}_awning_edge", f"Ponta de Toldo {pt}", f"{en} Awning Edge", e.awning_edge(color), **shared)
        piece(f"{color}_awning_corner", f"Canto de Toldo {pt}", f"{en} Awning Corner", e.awning_corner(color), **shared)
        recipe(f"{color}_awning", ["XXX", "S S"], 6, X=f"{color}_wool")
        names = [f"{MOD}{color}_awning", f"{MOD}{color}_awning_edge", f"{MOD}{color}_awning_corner"]
        mix(f"{color}_awning_edge", names[0])
        mix(f"{color}_awning_corner", names[1], unlock=names[0])
        RECIPES.append((f"{color}_awning_back", names[0], {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": names[2]}], "result": {"id": names[0], "count": 1}}))
    piece("stall_counter", "Balcão de Feira", "Stall Counter", e.stall_counter())
    recipe("stall_counter", ["PPP", "S S", "PPP"], 3)
    for name, pt, en, item in (("fruit", "Frutas", "Fruit", "apple"), ("vegetables", "Verduras", "Vegetables", "carrot"), ("fish", "Peixes", "Fish", "cod"),
                               ("bread", "Pães", "Bread", "bread"), ("flowers", "Flores", "Flowers", "#minecraft:small_flowers")):
        piece(f"crate_of_{name}", f"Caixa de {pt}", f"Crate of {en}", getattr(e, f"crate_of_{name}")(), strength=1.0)
        recipe(f"crate_of_{name}", ["XX ", "SPS", "PPP"], 2, X=item)
    piece("crate", "Caixote", "Crate", e.crate(), "storage", rows=3)
    recipe("crate", ["SPS", "PHP", "SPS"], 2)
    piece("sacks", "Sacos", "Sacks", e.sacks(), sound="wool", strength=0.8)
    recipe("sacks", ["Y Y", "XZX", "ZZZ"], 2, X="wheat")
    piece("price_sign", "Placa de Preço", "Price Sign", e.price_sign(), strength=0.5)
    recipe("price_sign", ["PXP", " S "], 2, X="gold_nugget")
    piece("hanging_food", "Varal de Carnes", "Hanging Meats", e.hanging_food(), strength=0.5)
    recipe("hanging_food", ["SSS", "Y Y", "X X"], 2, X="cod")
    piece("hanging_herbs", "Varal de Ervas", "Hanging Herbs", e.hanging_herbs(), strength=0.5)
    recipe("hanging_herbs", ["SSS", "Y Y", "X X"], 2, X="#minecraft:small_flowers")
    piece("bunting", "Bandeirinhas", "Bunting", e.bunting(), sound="wool", strength=0.2)
    recipe("bunting", ["YYY", "XZX"], 8, X="red_wool", Z="yellow_wool")

    # Cidade
    joined("fountain_basin", "Tanque de Fonte", "Fountain Basin", *e.basin(), sound="stone", strength=2.5, joins="basin")
    recipe("fountain_basin", ["EVE", "EEE"], 4)
    piece("fountain_spout", "Chafariz", "Fountain Spout", e.spout(), sound="stone", strength=2.5, joins="basin", splash=True)
    recipe("fountain_spout", [" E ", "EVE", " E "])
    piece("well", "Poço", "Well", e.well(), sound="stone", strength=2.5, well=True)
    recipe("well", ["PPP", "S S", "XVX"], X="cobblestone")
    piece("cart", "Carroça", "Cart", e.cart())
    recipe("cart", ["PXP", "PPP", "I I"], X="hay_block")
    for name, (pt, en) in SIGN_NAMES.items():
        piece(f"sign_{name}", f"Placa {pt}", f"{en} Sign", e.icon_sign(e.SIGNS[name]), strength=0.8, turn=250)
        recipe(f"sign_{name}", ["SIS", " X ", "PPP"], X=SIGN_ITEM[name])

    # Riquezas, parede e chão
    piece("coin_pile", "Pilha de Moedas", "Coin Pile", e.coin_pile(False), sound="metal", strength=0.3)
    recipe("coin_pile", ["XX"], X="gold_nugget")
    piece("coin_hoard", "Montanha de Moedas", "Coin Hoard", e.coin_pile(True), sound="metal", strength=0.5)
    recipe("coin_hoard", ["XXX", "XXX"], X=MOD + "coin_pile")
    piece("open_treasure", "Baú de Tesouro Aberto", "Open Treasure Chest", e.open_treasure())
    recipe("open_treasure", ["UUU", "UHU", "PPP"])
    piece("mirror", "Espelho", "Mirror", e.mirror(), sound="glass", strength=0.6)
    recipe("mirror", ["NGN", "NGN", "NGN"])
    piece("wall_clock", "Relógio de Parede", "Wall Clock", e.wall_clock(), "clock")
    recipe("wall_clock", ["PPP", "PXP", "PNP"], X="clock")
    piece("fur_rug", "Tapete de Pele", "Fur Rug", e.fur_rug(), sound="wool", strength=0.4)
    recipe("fur_rug", ["XXX", "ZZZ"], X="rabbit_hide")

    # Guilda e treino
    piece("weapon_rack", "Suporte de Armas", "Weapon Rack", e.weapon_rack(), "display", shows="weapon")
    recipe("weapon_rack", ["PPP", "N N"], 2)
    piece("quest_board", "Quadro de Missões", "Quest Board", e.quest_board(), "board")
    recipe("quest_board", ["LLL", "OOO", "L L"])
    piece("training_target", "Alvo de Treino", "Training Target", e.target_stand(), "target")
    recipe("training_target", ["S S", " X ", "S S"], X="target")
    puppet = e.dummy()
    puppet.save_item("training_dummy")
    save_json(puppet._model(*puppet.elements(None, (0, 0, 0), 0.5)), "models/block/decor/training_dummy.json")
    TEXT["item.minesla.training_dummy"] = ("Boneco de Treino", "Training Dummy")
    TEXT["entity.minesla.training_dummy"] = ("Boneco de Treino", "Training Dummy")
    recipe("training_dummy", [" X ", "SWS", " P "], X="hay_block")


def keepsakes():
    """Os prêmios dos festivais. Não têm receita: só se ganha jogando."""
    for country, (pt, en, design, sound, light) in festivais.PRIZES.items():
        piece(f"{country}_keepsake", pt, en, design(), sound=sound, strength=0.6, light=light, hand=0.5)


def trophies():
    for boss in e.BOSSES:
        name = f"trophy_{boss}"
        model, image = e.trophy(boss)
        save_image(image, f"textures/block/decor/{name}.png")
        save_json(model, f"models/block/decor/{name}.json")
        save_json({"parent": f"{OWN}{name}", "display": from_wall()}, f"models/item/{name}.json")
        state(name, facing_variants(OWN + name))
        pt, en = dados.BOSS_NAMES[boss]
        add(name, f"Troféu: {pt}", f"Trophy: {en}", "plain", [[[1, 0, 4, 15, 16, 16]]])
        path = f"minesla/loot_table/entities/{boss}.json"
        table = json.loads((DATA / path).read_text(encoding="utf-8"))
        table["pools"] = [p for p in table["pools"] if not any(entry.get("name", "").startswith(MOD + "trophy_") for entry in p["entries"])]
        table["pools"].append({"rolls": 1, "entries": [{"type": "minecraft:item", "name": MOD + name}], "conditions": [{"condition": "minecraft:random_chance", "chance": 0.3}]})
        dados.write(table, path)


def from_wall():
    return {"gui": {"rotation": [20, 205, 0], "translation": [0, 0, 0], "scale": [0.72] * 3}, "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [0.8] * 3},
            "ground": {"translation": [0, 3, 0], "scale": [0.4] * 3}, "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.4] * 3},
            "firstperson_righthand": {"rotation": [0, 215, 0], "translation": [0, 1, 0], "scale": [0.4] * 3}}


def signs():
    """Os dois desenhos de placa que não são itens do jogo: a caneca da taverna e o emblema da guilda."""
    wood, foam, ale = rgb("#6a4526"), rgb("#f4ecd6"), rgb("#d89428")
    image = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(image)
    draw.rectangle((3, 4, 10, 13), (*wood, 255))
    draw.rectangle((4, 6, 9, 12), (*ale, 255))
    draw.rectangle((10, 6, 13, 11), outline=(*wood, 255))
    draw.rectangle((3, 2, 10, 4), (*foam, 255))
    draw.rectangle((5, 5, 6, 7), (*foam, 255))
    save_image(image, "textures/block/decor/sign_tavern.png")
    image = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(image)
    draw.polygon([(2, 2), (13, 2), (13, 8), (8, 14), (7, 14), (2, 8)], (*rgb("#8c2024"), 255), (*rgb("#e4b83c"), 255))
    for i in range(7):
        image.putpixel((4 + i, 4 + i), (*rgb("#e8ecf0"), 255))
        image.putpixel((11 - i, 4 + i), (*rgb("#c4ccd4"), 255))
    save_image(image, "textures/block/decor/sign_guild.png")


# Venda nas lojas: (item, quantidade, Coroas, trocas por dia[, país]).

def sells(kind):
    if kind == "building":
        rows = []
        for s in m.STYLES:
            for suffix, count, price in (("chair", 2, 10), ("table", 4, 16), ("counter", 4, 18), ("bookcase", 1, 18), ("double_bed", 1, 45), ("wall_lantern", 2, 14),
                                         ("chandelier", 1, 24), ("street_lamp", 1, 20), ("runner", 6, 12), ("standard", 2, 18), ("crest_glass", 8, 16), ("fireplace", 1, 40),
                                         ("statue", 1, 60), ("throne", 1, 180)):
                rows.append((f"{MOD}{s.id}_{suffix}", count, price, 8, s.id))
        return rows + [(MOD + "crate", 2, 10, 8), (MOD + "stall_post", 6, 6, 8), (MOD + "red_awning", 6, 12, 8), (MOD + "training_dummy", 1, 40, 2)]
    if kind == "food":
        return [(MOD + "beer", 1, 5, 24), (MOD + "mead", 1, 6, 24), (MOD + "cider", 1, 5, 24), (MOD + "red_wine", 1, 8, 16), (MOD + "white_wine", 1, 8, 16),
                (MOD + "wooden_mug", 2, 4, 16), (MOD + "crystal_goblet", 2, 7, 16), (MOD + "keg", 1, 45, 2), (MOD + "plate", 4, 8, 8)]
    return []


OTHER = {
    "itemGroup.minesla.furniture": ("Minesla: móveis dos reinos", "Minesla: Kingdom Furniture"),
    "itemGroup.minesla.decor": ("Minesla: enfeites e bebidas", "Minesla: Decorations and Drinks"),
    "effect.minesla.tipsy": ("Tontura", "Tipsy"),
    "message.minesla.keg.empty": ("O barril está vazio. Encha com trigo (cerveja), mel (hidromel), maçã (sidra), amoras doces (vinho tinto) ou frutas brilhantes (vinho branco)",
                                  "The keg is empty. Fill it with wheat (beer), honey (mead), apples (cider), sweet berries (red wine) or glow berries (white wine)"),
    "message.minesla.keg.level": ("%s: %s de 8 doses", "%s: %s of 8 servings"),
    "message.minesla.keg.cup": ("Esta bebida vai em: %s", "This drink goes in: %s"),
    "message.minesla.keg.other": ("O barril ainda tem outra bebida", "The keg still holds another drink"),
    "message.minesla.keg.full": ("O barril está cheio", "The keg is full"),
    "message.minesla.keg.paid": ("Você pagou %s Coroas", "You paid %s Crowns"),
    "message.minesla.keg.poor": ("Cada dose custa %s Coroas", "Each serving costs %s Crowns"),
    "message.minesla.board.none": ("Não há balcão da guilda por perto. O quadro funciona dentro das guildas", "There is no guild desk nearby. The board works inside guilds"),
    "message.minesla.target.hit": ("%s pontos, a %s blocos", "%s points, from %s blocks"),
    "message.minesla.dummy": ("Último golpe: %s. Por segundo: %s", "Last hit: %s. Per second: %s"),
    "tooltip.minesla.drink.place": ("Shift + clique direito coloca na mesa", "Shift + right click to place"),
    "tooltip.minesla.drink.tipsy": ("Beber demais deixa tonto", "Drinking too much makes you tipsy"),
    "block.minesla.double_bed.wrong_place": ("Não dá para dormir aqui", "You can't sleep here"),
}


def dados_tag(path, *values):
    target = DATA / path
    known = json.loads(target.read_text(encoding="utf-8"))["values"] if target.exists() else []
    dados.write({"values": known + [value for value in values if value not in known]}, path)


def finish():
    for tool, names in TAGS.items():
        dados_tag(f"minecraft/tags/block/mineable/{tool}.json", *names)
    seen = {}
    for name, unlock, data in RECIPES:
        shape = json.dumps([data.get("pattern"), data.get("key"), data.get("ingredients")], sort_keys=True)
        if data.get("pattern"):
            shape = json.dumps([[json.dumps(data["key"][c]) if c != " " else "" for c in row] for row in data["pattern"]])
        assert shape not in seen, f"receitas iguais: {name} e {seen[shape]}"
        seen[shape] = name
        write(data, f"recipe/{name}.json")
        # Uma conquista por ingrediente deste gerador, com nome próprio para não apagar as de gerar_dados.py.
    unlocks = {}
    for name, unlock, _ in RECIPES:
        unlocks.setdefault(unlock, []).append(MOD + name)
    for item, names in unlocks.items():
        write({"parent": "minecraft:recipes/root", "criteria": {"has_item": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": item}]}}},
               "requirements": [["has_item"]], "rewards": {"recipes": names}}, f"advancement/recipes/decor_{item.split(':')[1]}.json")
    for index, language in enumerate(("pt_br", "en_us")):
        path = ASSETS / f"lang/{language}.json"
        values = json.loads(path.read_text(encoding="utf-8"))
        values.update({key: value[index] for key, value in {**TEXT, **OTHER}.items()})
        values.update(sign_texts(values, index))
        path.write_text(json.dumps(values, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    (DATA / "minesla/decor.json").write_text("[\n" + ",\n".join(json.dumps(block, separators=(",", ":")) for block in BLOCKS) + "\n]\n", encoding="utf-8")


# O que as placas das ruas indicam. Cabem uns 14 caracteres por linha.
SIGN_GOALS = {
    "castle": ("Castelo", "Castle"), "guild": ("Guilda", "Guild"), "market": ("Mercado", "Market"), "station": ("Estação", "Station"),
    "mine": ("Mina", "Mine"), "harbor": ("Porto", "Harbor"), "sawmill": ("Serraria", "Sawmill"), "hot_springs": ("Termas", "Hot Springs"),
    "lodge": ("Pouso", "Lodge"), "copper_foundry": ("Fundição", "Foundry"), "storm_tower": ("Torre", "Tower"), "wind_farm": ("Moinhos", "Windmills"),
    "water_mill": ("Roda d'Água", "Water Mill"), "horse_track": ("Hipódromo", "Racetrack"), "caravanserai": ("Caravanas", "Caravans"),
    "pyramid": ("Pirâmide", "Pyramid"), "glassworks": ("Vidraria", "Glassworks"), "pearl_harbor": ("Porto", "Harbor"), "arena": ("Arena", "Arena"),
    "mushroom_farm": ("Cogumelos", "Mushrooms"), "observatory": ("Observatório", "Observatory"), "night_market": ("Feira", "Night Market"),
    "cauldrons": ("Caldeirões", "Cauldrons"), "great_tree": ("Grande Árvore", "Great Tree"),
}


def two_lines(name):
    """Divide um nome em duas linhas de placa, o mais iguais que der, porque a placa corta o que passa da largura."""
    words = name.split()
    if len(name) <= 13 or len(words) == 1:
        return name, ""
    cut = min(range(1, len(words)), key=lambda at: max(len(" ".join(words[:at])), len(" ".join(words[at:]))))
    return " ".join(words[:cut]), " ".join(words[cut:])


def sign_texts(values, index):
    """As placas usam os nomes dos bairros e das cidades que os outros geradores já escreveram."""
    texts = {f"signpost.minesla.to.{key}": name[index] for key, name in SIGN_GOALS.items()}
    for key, name in values.items():
        for kind in ("district.minesla.", "city.minesla."):
            if key.startswith(kind) and not key.endswith(".0"):
                first, second = two_lines(name)
                texts[f"signpost.minesla.{key[len(kind):]}.1"] = first
                texts[f"signpost.minesla.{key[len(kind):]}.2"] = second
    return texts


def check():
    """Toda textura citada precisa existir, nossa ou do jogo."""
    from pathlib import Path
    vanilla = Path("/tmp/mc/assets/minecraft/textures")
    for path in (ASSETS / "models/block/decor").glob("*.json"):
        for name in set(json.loads(path.read_text())["textures"].values()):
            space, texture = name.split(":")
            root = ASSETS / "textures" if space == "minesla" else vanilla
            if root.exists() and not (root / f"{texture}.png").exists():
                print("textura que não existe:", name, "em", path.name)


if __name__ == "__main__":
    shutil.rmtree(ASSETS / "models/block/decor", ignore_errors=True)
    shutil.rmtree(ASSETS / "textures/block/decor", ignore_errors=True)
    texturas_decoracao.paint()
    signs()
    for style in m.STYLES:
        kingdom(style)
    common()
    trophies()
    keepsakes()
    finish()
    check()
    print("Blocos decorativos:", len(BLOCKS))
