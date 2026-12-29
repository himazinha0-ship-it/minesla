#!/usr/bin/env python3
"""A pesca: ícones dos peixes, dos pratos, da isca e da barra, receitas, tags, preços e textos.

Uso: python3 tools/pesca.py. Rode depois de gerar_dados.py, gerar_reinos.py e mochilas.py. A lista e as raridades estão em FishKind.java.
"""
import json

from gerar_icones import arc, disc, flame, line, poly, render
from modelagem import ASSETS, save_image

DATA = ASSETS.parents[1] / "data"
MC, MOD = "minecraft:", "minesla:"
COUNTRIES = {
    "nevaria": ("Peixe Grelhado de Nevária", "Grilled Nevarian Fish"), "trovalia": ("Peixe Grelhado de Trovália", "Grilled Trovalian Fish"),
    "solaria": ("Peixe Grelhado de Solária", "Grilled Solarian Fish"), "umbralia": ("Peixe Grelhado de Umbrália", "Grilled Umbralian Fish"),
    "cindaria": ("Peixe Grelhado de Cindária", "Grilled Cindarian Fish"), "estelaria": ("Peixe Grelhado de Estelária", "Grilled Estelarian Fish"),
}
# Quanto a loja de comida do próprio reino paga e quantos aceita por dia, do comum ao lendário.
PRICES = ((4, 32), (10, 16), (40, 6), (180, 2))

# reino: do comum ao lendário. Forma, cores (sombra, corpo, luz, barriga, nadadeira) e nomes.
FISH = {
    "nevaria": (
        ("frost_smelt", "slim", ("#3c6a8c", "#7cb4d0", "#c4ecfc", "#f0fcff", "#5c94b4"), "Eperlano de Gelo", "Frost Smelt"),
        ("aurora_trout", "fish", ("#1c5c60", "#34a08c", "#80f0b8", "#d8c8fc", "#a46cdc"), "Truta Aurora", "Aurora Trout"),
        ("crystal_pike", "pike", ("#2c74ac", "#64bcec", "#c0f0ff", "#ffffff", "#8cdcfc"), "Lúcio de Cristal", "Crystal Pike"),
        ("winter_sturgeon", "sturgeon", ("#243454", "#46648c", "#8cb4d8", "#e8f4fc", "#d4b45c"), "Esturjão do Inverno", "Winter Sturgeon")),
    "trovalia": (
        ("copper_carp", "round", ("#7c3c1c", "#bc6834", "#e89c60", "#fcd8a8", "#4c9c84"), "Carpa de Cobre", "Copper Carp"),
        ("gale_perch", "fish", ("#4c6470", "#84a4ac", "#c4dce0", "#f4fcfc", "#e0bc54"), "Perca do Vendaval", "Gale Perch"),
        ("thunder_eel", "eel", ("#2c2c5c", "#4c509c", "#fce04c", "#fff8b0", "#fce04c"), "Enguia do Trovão", "Thunder Eel"),
        ("storm_marlin", "marlin", ("#1c2454", "#34489c", "#7c9cec", "#e4ecfc", "#fcd434"), "Marlim da Tempestade", "Storm Marlin")),
    "solaria": (
        ("dune_tilapia", "round", ("#8c6c3c", "#c8a464", "#ecd498", "#fcf4d8", "#a8703c"), "Tilápia das Dunas", "Dune Tilapia"),
        ("golden_dorado", "fish", ("#a86c10", "#eca824", "#fcdc64", "#fffcc8", "#dc6c1c"), "Dourado do Oásis", "Oasis Dorado"),
        ("mirage_ray", "ray", ("#a0643c", "#dc9c6c", "#fcccA0", "#fff0dc", "#64ccc8"), "Arraia-Miragem", "Mirage Ray"),
        ("sun_arowana", "pike", ("#b43c10", "#f07c1c", "#fcc83c", "#fffcc0", "#fc541c"), "Aruanã do Sol", "Sun Arowana")),
    "umbralia": (
        ("murk_catfish", "catfish", ("#24281c", "#444c34", "#6c7850", "#a8b080", "#343c28"), "Bagre do Lodo", "Murk Catfish"),
        ("ghost_koi", "round", ("#7c8ca8", "#c0cce0", "#f0f4fc", "#ffffff", "#8c5cc4"), "Carpa Fantasma", "Ghost Koi"),
        ("dream_angler", "angler", ("#2c1448", "#50287c", "#7c48b4", "#a87cdc", "#7cfce0"), "Peixe-Lanterna dos Sonhos", "Dream Angler"),
        ("midnight_oarfish", "eel", ("#101430", "#2c3468", "#a0acdc", "#ecf0fc", "#dc3c64"), "Regaleco da Meia-Noite", "Midnight Oarfish")),
    "cindaria": (
        ("ember_sardine", "slim", ("#4c2018", "#943820", "#f07828", "#fcc860", "#6c2818"), "Sardinha em Brasa", "Ember Sardine"),
        ("magma_puffer", "puffer", ("#2c1814", "#54302c", "#fc7c1c", "#fcd05c", "#fc5410"), "Baiacu de Magma", "Magma Puffer"),
        ("obsidian_grouper", "round", ("#100c1c", "#281f40", "#54447c", "#9474cc", "#e8541c"), "Garoupa de Obsidiana", "Obsidian Grouper"),
        ("phoenix_salmon", "phoenix", ("#a81c10", "#ec4c18", "#fcac30", "#fff4a0", "#fcd43c"), "Salmão Fênix", "Phoenix Salmon")),
    "estelaria": (
        ("star_minnow", "slim", ("#3c4488", "#7080d0", "#bcc8fc", "#ffffff", "#f4dc80"), "Lambari-Estrela", "Star Minnow"),
        ("comet_tetra", "comet", ("#203878", "#3c70cc", "#84ccfc", "#f0fcff", "#fcb454"), "Tetra-Cometa", "Comet Tetra"),
        ("nebula_moonfish", "moon", ("#4c1c74", "#9438b8", "#ec7cd8", "#fcd4f4", "#64a8fc"), "Peixe-Lua da Nebulosa", "Nebula Moonfish"),
        ("constellation_koi", "koi", ("#0c1040", "#202c7c", "#4458c0", "#fcf0b0", "#fce488"), "Carpa Constelação", "Constellation Koi")),
}

TEXTS = {
    "item.minesla.abyssal_bait": ("Isca Abissal", "Abyssal Bait"),
    "item.minesla.abyssal_bait.desc": ("Segure com a vara na outra mão, longe das cidades. O que morder não vai ser um peixe.",
                                       "Hold it with the rod in your other hand, away from cities. What bites won't be a fish."),
    "message.minesla.fishing.escaped": ("Escapou!", "It got away!"),
    "message.minesla.fishing.no_boss_here": ("A Isca Abissal só funciona longe das cidades, fora do Pacífico e sem outro boss por perto.",
                                             "Abyssal Bait only works away from cities, outside Peaceful, with no other boss nearby."),
    "message.minesla.fishing.size": ("%s, %s cm", "%s, %s cm"),
    "message.minesla.fishing.record": ("Seu recorde!", "Your record!"),
    "message.minesla.fishing.perfect": ("Pesca perfeita!", "Perfect catch!"),
    "message.minesla.admiral.gone": ("%s volta para o fundo.", "%s sinks back into the deep."),
    "gui.minesla.fishing.help": ("Segure [%s] para ir à direita, solte para voltar", "Hold [%s] to go right, release to go back"),
    "gui.minesla.fishing.won": ("Fisgou!", "Got it!"), "gui.minesla.fishing.lost": ("Escapou!", "It got away!"),
    "gui.minesla.fishing.look.common": ("Mantenha a barra no peixe", "Keep the bar on the fish"),
    "gui.minesla.fishing.look.uncommon": ("Um peixe incomum", "An uncommon fish"), "gui.minesla.fishing.look.rare": ("Um peixe raro!", "A rare fish!"),
    "gui.minesla.fishing.look.legendary": ("Um peixe LENDÁRIO!", "A LEGENDARY fish!"), "gui.minesla.fishing.look.treasure": ("Um tesouro!", "A treasure!"),
    "gui.minesla.fishing.look.boss": ("Algo ENORME puxou a linha...", "Something HUGE is on the line..."),
}


def eye(x, y, color="#0c0a14"):
    return [disc("#ffffff", x, y, 1.0), disc(color, x - 0.1, y, 0.62)]


def draw(form, d, c, l, b, f):
    """Todos nadam para a esquerda, um pouco inclinados quando são compridos."""
    tail = lambda x, y, s=1.0: poly(f, (x, y), (x + 3.6 * s, y - 3.4 * s), (x + 2.6 * s, y), (x + 3.6 * s, y + 3.4 * s))
    if form == "slim":
        return [tail(11, 8, 0.9), poly(f, (6.4, 6), (9, 3.6), (9.6, 6.4)), disc(d, 7, 8.2, 5.8, 2.7), disc(c, 6.8, 7.7, 5.5, 2.1), disc(b, 6.4, 9.2, 4, 1.1),
                line(l, 0.9, (4.6, 7), (11, 7.4)), *eye(3.6, 7.5)]
    if form == "fish":
        return [tail(11, 8), poly(f, (4.6, 5.4), (7.4, 1.8), (10.6, 5.6)), poly(f, (6.4, 11), (8.6, 13.8), (9.6, 10.6)), disc(d, 7, 8.2, 5.8, 3.8), disc(c, 6.8, 7.7, 5.5, 3.2),
                disc(b, 6.2, 10, 4, 1.5), line(l, 1.1, (4.6, 6.4), (8, 6), (11.4, 7.4)), disc(l, 8, 8.4, 0.7), disc(l, 10, 8.8, 0.6), *eye(3.7, 7.4)]
    if form == "round":
        return [tail(11, 8.2), poly(f, (4, 4.4), (6.6, 1.4), (11, 5)), poly(f, (6, 12), (8, 14.8), (9.8, 11.4)), disc(d, 7, 8.4, 5.6, 4.8), disc(c, 6.8, 7.8, 5.3, 4.2),
                disc(b, 6, 11, 3.8, 1.5), *[arc(l, 0.8, x, 8, 1.7, 290, 70) for x in (5.4, 7.6, 9.4)], *eye(3.6, 7)]
    if form == "pike":
        return [tail(11.4, 6.4, 0.95), poly(f, (8.4, 5.6), (10.4, 2.4), (12, 5.6)), poly(f, (8, 10), (10, 12.6), (11, 9)), poly(d, (0.6, 10.4), (5, 6.6), (12.4, 5), (12.4, 8.6), (5.6, 11.8), (1.4, 11.6)),
                poly(c, (1, 10.2), (5.2, 6.8), (12.2, 5.4), (12, 7.8), (5.4, 10.6)), poly(b, (1.6, 11), (6, 10), (11.6, 8.2), (6, 11.4)), line(l, 1, (5.4, 7.8), (11.6, 6.2)), disc(l, 7.4, 9.2, 0.6), disc(l, 9.6, 8.5, 0.6),
                *eye(4.6, 8.8)]
    if form == "sturgeon":
        return [poly(f, (11.6, 5.6), (15.6, 0.8), (14, 5.8), (15, 9)), poly(d, (0.4, 11), (4.6, 7.4), (12.6, 4.8), (12.4, 8), (5.6, 12.4)), poly(c, (0.8, 10.8), (4.8, 7.8), (12.4, 5.4), (12, 7.4), (5.4, 11.4)),
                poly(b, (1.4, 11.2), (6, 10.6), (11.8, 7.8), (6, 12.2)), *[poly(f, (x, y), (x + 1.1, y - 2.4), (x + 2, y - 0.6)) for x, y in ((4.6, 7.8), (6.8, 7), (9, 6.2), (11, 5.6))],
                poly(f, (6, 11.6), (8.6, 14.2), (8.8, 10.6)), line(l, 0.8, (5.6, 9), (11.6, 7)), line(d, 0.6, (2.6, 11.4), (2.4, 13.4)), *eye(4.2, 9.2)]
    if form == "eel":
        body = ((2.6, 5), (6, 3.4), (8.6, 6), (7.4, 9), (9, 12), (12, 11.6), (14.4, 8.8))
        return [line(f, 1.4, *[(x + 0.3, y - 1.7) for x, y in body]), line(d, 3.2, *body), line(c, 2.2, *body), line(l, 0.7, *[(x, y + 0.5) for x, y in body[1:]]), disc(d, 2.8, 5.2, 2.1, 1.8), disc(c, 2.8, 5, 1.8, 1.4),
                poly(f, (14, 9.6), (15.8, 6.4), (15.4, 9.6)), *eye(2.6, 4.9)]
    if form == "marlin":
        return [line(b, 0.9, (0.2, 13), (5, 9.4)), poly(f, (4.6, 7.4), (6, 1), (11.6, 5)), poly(f, (11.8, 5), (13.8, 0.8), (13, 4.8), (15.8, 7.6)), poly(d, (3.4, 11), (5, 7.6), (9, 5.2), (12.8, 4.2), (11.6, 8), (7.4, 11)),
                poly(c, (3.6, 10.4), (5.2, 7.8), (9, 5.6), (12.4, 4.7), (11, 7.4), (7, 10)), poly(b, (4, 10.8), (7.6, 9.6), (11.2, 7.6), (7.4, 10.9)), line(l, 0.9, (6.4, 8.2), (11.4, 5.8)), poly(f, (6.4, 10.4), (8, 13.4), (8.8, 9.8)), *eye(5.4, 8.8)]
    if form == "ray":
        return [line(d, 1, (11, 10), (14.8, 13.4)), poly(d, (1.6, 6), (8, 1), (14.4, 6.6), (11, 11), (4.6, 11.6)), poly(c, (2.6, 6), (8, 1.8), (13.4, 6.4), (10.6, 10), (5, 10.8)), poly(l, (5, 6), (8, 3.4), (10.8, 6), (8, 9)),
                disc(f, 8, 6, 1.3), disc(f, 4.6, 7.4, 0.7), disc(f, 11.4, 7, 0.7), disc("#0c0a14", 5.8, 9.4, 0.7), disc("#0c0a14", 8.2, 9.6, 0.7)]
    if form == "catfish":
        return [tail(11.4, 8, 0.8), poly(f, (6, 5.6), (8, 2.8), (9.4, 5.8)), disc(d, 6.8, 8.4, 5.8, 3.6), disc(c, 6.6, 8, 5.4, 3), disc(b, 5.6, 10.2, 3.8, 1.3), line(l, 0.8, (5.6, 6.4), (10.6, 7.2)),
                line(b, 0.7, (1.8, 9.6), (0.8, 12.6)), line(b, 0.7, (3, 10.4), (3.2, 13.8)), line(b, 0.7, (2, 7.6), (0.4, 5)), *eye(3.8, 7.2)]
    if form == "angler":
        return [line(d, 0.9, (6, 4), (4, 1.6), (1.6, 3)), disc(f, 1.8, 3.6, 1.5), disc("#ffffff", 1.6, 3.3, 0.7), tail(11.4, 9, 0.8), poly(d, (7, 4.6), (9.6, 2), (11, 6)), disc(d, 7.4, 9, 5.4, 4.8), disc(c, 7.4, 8.5, 5, 4.2),
                poly("#120820", (2, 9), (7, 10.6), (3.4, 13.2)), *[poly("#ffffff", (x, y), (x + 1, y + 0.2), (x + 0.4, y + 1.6)) for x, y in ((2.6, 9.2), (4.2, 9.7), (5.6, 10.2))], line(l, 0.9, (7, 5.8), (11, 7.4)), *eye(5.2, 7, f)]
    if form == "puffer":
        spikes = [poly(f, (x, y), (x2, y2), (x3, y3)) for x, y, x2, y2, x3, y3 in ((6, 3.8, 7.4, 0.8, 8.8, 3.8), (2.8, 5.6, 2, 2.4, 5.2, 4), (10.6, 4.2, 13, 2, 12.4, 5.8), (6, 13, 7.4, 15.6, 8.8, 13), (2.8, 11, 2, 14.2, 5.2, 12.6), (10.4, 12.4, 12.8, 14.6, 12.4, 10.8))]
        return [*spikes, tail(12, 8.4, 0.7), disc(d, 7.4, 8.4, 5.4), disc(c, 7.2, 8.1, 4.9), line(l, 1, (5, 5.4), (7, 8), (6, 11)), line(l, 1, (8.6, 4.4), (9.8, 8), (8.8, 12)), disc(b, 7.2, 8, 0.8), disc(b, 9.8, 8, 0.7), *eye(4, 7.4)]
    if form == "phoenix":
        return [poly(f, (10.4, 8), (15.8, 1.6), (13.8, 6), (15.8, 7.6), (13.6, 8.8), (15.4, 13.6)), poly(l, (4.6, 5.4), (5.6, 1), (7.6, 3.6), (9.6, 0.6), (11, 5.8)), poly(f, (6, 11), (7.6, 15), (9.8, 10.6)), disc(d, 7, 8.2, 5.8, 3.6), disc(c, 6.8, 7.7, 5.5, 3),
                disc(b, 6.2, 9.8, 4, 1.3), line(l, 1.1, (4.8, 6.6), (8, 6.2), (11.6, 7.6)), disc(f, 8, 8.4, 0.8), disc(f, 10, 8.6, 0.7), *eye(3.7, 7.4)]
    if form == "comet":
        return [poly(f, (7, 5), (15.6, 1.6), (11, 6.2), (15.8, 7.4), (11, 8.6), (13.6, 13), (6.4, 11)), poly("#fff0b0", (8, 6.4), (13.4, 4.6), (10, 8.4)), disc(d, 5.6, 8.2, 4.4, 3.4), disc(c, 5.4, 7.8, 4.1, 2.9), disc(b, 5, 9.8, 2.8, 1.1), line(l, 1, (4.4, 6.4), (8.4, 6.8)), *eye(3.2, 7.6)]
    if form == "moon":
        return [poly(f, (8, 4), (12.4, 0.4), (12, 5.6)), poly(f, (8, 13), (12.4, 15.8), (12, 11)), disc(d, 7.2, 8.4, 5.6), disc(c, 7, 8.1, 5.2), poly(f, (11.6, 5), (14.4, 8.4), (11.6, 11.8)), disc(l, 8, 6, 2.2, 1.4), disc(l, 6.6, 11, 1.8, 1),
                disc(b, 9.6, 9, 0.8), disc(b, 5.8, 5.2, 0.6), disc("#ffffff", 8.6, 11.6, 0.5), *eye(3.8, 7.8)]
    return [poly(f, (11, 8), (15.8, 3), (14, 8), (15.8, 13.4)), poly(c, (4.4, 4.6), (7.4, 1), (11, 5.2)), poly(c, (6, 11.8), (8.4, 15), (9.8, 11)), disc(d, 7, 8.2, 5.8, 4.4), disc(c, 6.8, 7.8, 5.5, 3.8),
            line(l, 0.5, (5.4, 9.8), (7, 6.2), (9.4, 8), (11, 6.4)), *[disc(b, x, y, 0.8) for x, y in ((5.4, 9.9), (7, 6), (9.4, 8.2), (11, 6.3))], *eye(3.5, 7.4)]


def shapes(*parts):
    return render("ice", lambda *_: list(parts), background=False)


def grilled(colors):
    """Um peixe dourado na brasa, no espeto, com um toque da cor do reino."""
    return shapes(line("#8c5c30", 1.1, (0.6, 14.6), (15.4, 3)), *draw("fish", "#5c3018", "#a8622c", "#dc9c50", "#f0c880", colors[1])[:-2],
                  *[line("#4c2412", 0.9, (x, 5.6), (x + 1, 10.6)) for x in (5.6, 7.8, 10)], disc("#2c1408", 3.7, 7.4, 0.8))


HUD = {
    "common": ("fish", ("#24486c", "#5c94c4", "#b0dcf4", "#f0fcff", "#3c74a4")), "uncommon": ("fish", ("#8c6410", "#e0b030", "#fcec80", "#fffce0", "#c07c18")),
    "rare": ("fish", ("#0c6470", "#24c0cc", "#90fcf8", "#f0ffff", "#1490b0")), "legendary": ("koi", ("#5c1480", "#b43ce0", "#f09cfc", "#fff0ff", "#fcd454")),
}


def write(data, path):
    path = DATA / path
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def add_to_tag(path, values):
    file = DATA / path
    old = json.loads(file.read_text(encoding="utf-8"))["values"] if file.exists() else []
    write({"values": old + [value for value in values if value not in old]}, path)


def model(name):
    path = ASSETS / f"models/item/{name}.json"
    path.write_text(json.dumps({"parent": "minecraft:item/generated", "textures": {"layer0": f"minesla:item/{name}"}}, indent=2) + "\n")


def unlock(name, item):
    write({"parent": MC + "recipes/root", "criteria": {"has": {"trigger": MC + "inventory_changed", "conditions": {"items": [{"items": item}]}},
                                                     "known": {"trigger": MC + "recipe_unlocked", "conditions": {"recipe": MOD + name}}},
           "requirements": [["known", "has"]], "rewards": {"recipes": [MOD + name]}}, f"minesla/advancement/recipes/food/{name}.json")


if __name__ == "__main__":
    texts, buys = dict(TEXTS), []
    for country, row in FISH.items():
        dish = f"grilled_{country}_fish"
        texts[f"item.minesla.{dish}"] = COUNTRIES[country]
        save_image(grilled(row[1][2]), f"textures/item/{dish}.png")
        model(dish)
        for rank, (name, form, colors, pt, en) in enumerate(row):
            texts[f"item.minesla.{name}"] = (pt, en)
            save_image(shapes(*draw(form, *colors)), f"textures/item/{name}.png")
            model(name)
            price, limit = PRICES[rank]
            buys.append({"item": MOD + name, "count": 1, "price": price, "limit": limit, "country": country})
        # O comum e o incomum viram o prato; os outros valem mais crus.
        source = {"tag": f"{MOD}fish/{country}"}
        add_to_tag(f"minesla/tags/item/fish/{country}.json", [MOD + row[0][0], MOD + row[1][0]])
        for kind, suffix, time in (("smelting", "", 200), ("smoking", "_from_smoking", 100), ("campfire_cooking", "_from_campfire", 600)):
            write({"type": MC + kind, "category": "food", "ingredient": source, "result": {"id": MOD + dish}, "experience": 0.35, "cookingtime": time},
                  f"minesla/recipe/{dish}{suffix}.json")
            unlock(dish + suffix, f"#{MOD}fish/{country}")
    every = [MOD + fish[0] for row in FISH.values() for fish in row]
    rare = [MOD + fish[0] for row in FISH.values() for fish in row[2:]]
    add_to_tag("minecraft/tags/item/fishes.json", every)
    add_to_tag("c/tags/item/foods/raw_fish.json", every)
    add_to_tag("c/tags/item/foods/cooked_fish.json", [f"{MOD}grilled_{country}_fish" for country in FISH])
    add_to_tag("minesla/tags/item/fish/rare.json", rare)

    save_image(shapes(line("#c0c8d4", 1.1, (8, 0.8), (8, 5)), arc("#c0c8d4", 1.2, 6.4, 11, 4.2, 0, 180), line("#c0c8d4", 1.2, (10.6, 11), (10.6, 5), (8, 4)), poly("#c0c8d4", (1.4, 11.6), (2.6, 8.4), (4.4, 11.4)),
                      disc("#14342c", 9.8, 8, 3.8, 3.2), disc("#24806c", 9.6, 7.7, 3.3, 2.7), disc("#a0fcec", 9, 7.2, 1.5), disc("#ffffff", 8.7, 6.8, 0.6), line("#24806c", 1.1, (12, 10), (13.6, 13), (12.6, 15)), line("#24806c", 1.1, (9.6, 10.6), (9, 14.6))),
               "textures/item/abyssal_bait.png")
    model("abyssal_bait")
    write({"type": MC + "crafting_shapeless", "category": "misc", "ingredients": [{"tag": MOD + "fish/rare"}, {"item": MC + "nautilus_shell"}, {"item": MC + "ink_sac"}],
           "result": {"id": MOD + "abyssal_bait", "count": 1}}, "minesla/recipe/abyssal_bait.json")
    unlock("abyssal_bait", f"#{MOD}fish/rare")

    for name, (form, colors) in HUD.items():
        save_image(shapes(*draw(form, *colors)), f"textures/gui/fishing/{name}.png")
    save_image(shapes(poly("#6c4420", (1.6, 6), (14.4, 6), (14.4, 14.4), (1.6, 14.4)), poly("#a86c34", (2.4, 2.4), (13.6, 2.4), (14.4, 7), (1.6, 7)), line("#fcd454", 1.2, (1.6, 7.4), (14.4, 7.4)), line("#fcd454", 1.2, (4, 2.4), (4, 14.4)),
                      line("#fcd454", 1.2, (12, 2.4), (12, 14.4)), poly("#fff4b0", (6.6, 6), (9.4, 6), (9.4, 10), (6.6, 10)), disc("#4c2c10", 8, 8, 0.7)), "textures/gui/fishing/treasure.png")
    save_image(shapes(disc("#c8d4c4", 8, 7, 5.8, 5.4), poly("#c8d4c4", (4.6, 10), (11.4, 10), (11, 14.6), (5, 14.6)), disc("#0c1418", 5.6, 7.4, 1.8), disc("#0c1418", 10.4, 7.4, 1.8), disc("#3cd8c0", 5.6, 7.6, 0.9), disc("#3cd8c0", 10.4, 7.6, 0.9),
                      poly("#0c1418", (8, 9), (7, 11), (9, 11)), *[line("#0c1418", 0.6, (x, 12.4), (x, 14.8)) for x in (6.4, 8, 9.6)], poly("#1a3a54", (0.6, 4.6), (4, 0.8), (12, 0.8), (15.4, 4.6)), line("#d8bc58", 0.9, (0.8, 4.6), (15.2, 4.6))),
               "textures/gui/fishing/boss.png")

    path = DATA / "minesla/shops/food.json"
    shop = json.loads(path.read_text(encoding="utf-8"))
    names = {line["item"] for line in buys}
    shop["buys"] = [line for line in shop["buys"] if line["item"] not in names] + buys
    write(shop, "minesla/shops/food.json")
    for index, language in enumerate(("pt_br", "en_us")):
        path = ASSETS / f"lang/{language}.json"
        values = json.loads(path.read_text(encoding="utf-8"))
        values.update({key: value[index] for key, value in texts.items()})
        path.write_text(json.dumps(values, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
