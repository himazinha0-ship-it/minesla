#!/usr/bin/env python3
"""Os chips das mochilas: ícones, receitas e textos.

Uso: python3 tools/mochilas.py. Rode depois de gerar_dados.py e gerar_reinos.py, como o utilidades.py. Os números de cada nível estão em ChipType.java.
"""
import json

from PIL import Image

from modelagem import ASSETS, rgb, save_image

DATA = ASSETS.parents[1] / "data"
MC, MOD = "minecraft:", "minesla:"

# Nome em português e inglês, borda (sombra, cor, luz) e o que melhora o chip do nível anterior, com quantos.
TIERS = {
    "basic": ("Inicial", "Basic", ("#6e4a22", "#b98a4c", "#e6c48a"), None),
    "stone": ("Pedra", "Stone", ("#4c4c50", "#85858a", "#b8b8be"), "#minecraft:stone_tool_materials"),
    "iron": ("Ferro", "Iron", ("#82868c", "#d2d6da", "#ffffff"), MC + "iron_ingot"),
    "gold": ("Ouro", "Gold", ("#a8741a", "#f6c83a", "#fff3a0"), MC + "gold_ingot"),
    "diamond": ("Diamante", "Diamond", ("#168a90", "#4ae8e0", "#c8fffa"), MC + "diamond"),
    "netherite": ("Netherita", "Netherite", ("#1c181c", "#4a4246", "#7c7278"), MC + "netherite_ingot"),
    "mithril": ("Mithril", "Mithril", ("#35697c", "#7fc4d6", "#e4fbff"), MOD + "mithril_ingot"),
    "orichalcum": ("Oricalco", "Orichalcum", ("#8a4218", "#e8883a", "#45c9ac"), MOD + "orichalcum_ingot"),
    "sangrite": ("Sangrita", "Sangrite", ("#6a0c1e", "#d02840", "#ff9a90"), MOD + "sangrite_ingot"),
    "infernite": ("Infernita", "Infernite", ("#3e2024", "#ff6a10", "#ffd060"), MOD + "infernite_ingot"),
    "astralite": ("Astralita", "Astralite", ("#2c3a88", "#6c88f0", "#f3d27a"), MOD + "astralite_ingot"),
    "voidite": ("Vazionita", "Voidite", ("#2a0c4a", "#8a34e0", "#e4a0ff"), MOD + "voidite_ingot"),
}
ALL = list(TIERS)

# Desenho de 8 por 8: "o" é a cor clara, "x" a de destaque e "." nada.
SYMBOLS = {
    "stack": ("#ffe9b0", "#f0b040", ["..oooo..", ".oooooo.", "..xxxx..", ".oooooo.", "..xxxx..", ".oooooo.", ".xxxxxx.", "........"]),
    "slots": ("#e8ecf4", "#8fd06a", ["ooo..x..", "o.o..x..", "ooo.xxx.", ".....x..", "ooo..x..", "o.o.ooo.", "ooo.o.o.", "....ooo."]),
    "furnace": ("#ffcf5a", "#ff6a1c", ["...x....", "..xx.x..", ".xxxxx..", ".xxoxxx.", "xxooxxx.", "xxooooxx", ".xoooox.", "..xxxx.."]),
    "magnet": ("#f0f0f4", "#e04038", [".oo..oo.", ".oo..oo.", ".xx..xx.", ".xx..xx.", ".xx..xx.", ".xxxxxx.", "..xxxx..", "........"]),
    "filter": ("#d8e4ff", "#6a94e8", ["oooooooo", ".oxxxxo.", "..oxxo..", "...oo...", "...oo...", "...ox...", "...o....", "........"]),
    "potion": ("#f2f6ff", "#ff5a7a", ["...oo...", "...oo...", "...oo...", "..o..o..", ".oxxxxo.", ".oxxxxo.", ".oxxxxo.", "..oooo.."]),
    "grab": ("#ffe2c0", "#8fd06a", ["...xx...", "...xx...", ".xxxxxx.", "..xxxx..", "...xx...", "o......o", "o......o", "oooooooo"]),
    "craft": ("#f0cf98", "#c08a4a", ["oooooooo", "o.xo.xoo", "oxxoxxoo", "oooooooo", "o.xo.xoo", "oxxoxxoo", "oooooooo", "x......x"]),
    "eat": ("#ffe0b8", "#d87838", ["....xxx.", "...xxxxx", "...xxxxx", "...xxxx.", "..oxxx..", "oo.o....", "ooo.....", ".oo....."]),
    "sort": ("#e8ecf4", "#6ac0f0", ["x.oooooo", "........", "x.ooooo.", "........", "x.oooo..", "........", "x.oo....", "........"]),
    "refill": ("#d8f4c0", "#66c84a", ["..xxxx..", ".x....x.", "x....xxx", "x.....x.", ".o.....o", "ooo....o", ".o....o.", "..oooo.."]),
    "soul": ("#d8fff4", "#38c8b0", ["..xxxx..", ".xoooox.", ".o.oo.o.", ".o.oo.o.", ".oooooo.", ".xoooox.", ".x.xx.x.", "x..x..x."]),
}

# Nome, texto e o ingrediente do meio da receita inicial.
CHIPS = {
    "stack": ("Chip de Pilha", "Stack Chip", "+%s pilha(s) em cada espaço, também na fornalha, na comida e na cura.", "+%s stack(s) per slot, also for the furnace, food and healing.", ALL, MC + "string"),
    "slots": ("Chip de Espaço", "Slot Chip", "+%s espaços na mochila.", "+%s backpack slots.", ALL, MC + "chest"),
    "furnace": ("Chip de Fornalha", "Furnace Chip", "Fornalha com %s entrada(s) e %s vezes a velocidade normal. Funciona com a mochila fechada.",
                "Furnace with %s input(s) at %s times normal speed. Works while the backpack is closed.", ALL, MC + "furnace"),
    "magnet": ("Chip de Ímã", "Magnet Chip", "Puxa itens do chão a até %s blocos. Agache para desligar.", "Pulls items from up to %s blocks away. Sneak to pause it.", ALL, MC + "iron_ingot"),
    "filter": ("Chip de Filtro", "Filter Chip", "%s itens para escolher: pegar só eles, deixar no chão ou destruir.", "%s items to choose: only pick them up, ignore them or destroy them.", ALL, MC + "paper"),
    "potion": ("Chip de Cura", "Healing Chip", "Usa uma poção de cura ou bandagem com menos de 40%% da vida. Espera de %s segundos.",
               "Uses a healing potion or bandage below 40%% health. %s-second cooldown.", ALL, MC + "glass_bottle"),
    "grab": ("Chip de Coleta", "Pickup Chip", "O que você pega do chão vai direto para esta mochila.", "What you pick up goes straight into this backpack.", ["basic", "diamond"], MC + "fishing_rod"),
    "craft": ("Chip de Bancada", "Crafting Chip", "Bancada que usa o inventário, a mochila e os baús a até 10 blocos.", "Crafting table that uses your inventory, the backpack and chests within 10 blocks.",
              ["diamond"], MC + "crafting_table"),
    "eat": ("Chip de Refeição", "Meal Chip", "Come sozinho o que você deixar nele, assim que a fome baixar.", "Eats what you put in it as soon as your hunger drops.", ["basic"], MC + "bowl"),
    "sort": ("Chip de Organização", "Sorting Chip", "Organiza a mochila por tipo ou por nome, também ao abrir.", "Sorts the backpack by type or by name, also when opened.", ["basic"], MC + "book"),
    "refill": ("Chip de Reposição", "Refill Chip", "Completa a sua mão quando o item acaba, e as flechas do arco.", "Refills your hand when an item runs out, and arrows for your bow.", ["basic"], MC + "arrow"),
    "soul": ("Chip de Alma Presa", "Soulbound Chip", "A mochila continua com você depois da morte.", "The backpack stays with you after death.", ["basic"], MOD + "arcane_core"),
}

TEXTS = {
    "gui.minesla.jei.open_bench": ("Abra a aba da bancada na mochila", "Open the crafting tab of the backpack"),
    "gui.minesla.jei.special": ("Esta receita precisa ser montada à mão", "This recipe has to be laid out by hand"),
    "gui.minesla.jei.missing": ("Faltam itens", "Missing items"),
    "tooltip.minesla.chip": ("Vai nos espaços do lado da mochila. Repetidos somam.", "Goes in the slots beside the backpack. Duplicates add up."),
    "tooltip.minesla.chip.grab.smart": ("O que você pega vai para a mochila que já tem aquele item. Sem nenhuma, vai para uma ao acaso.",
                                        "What you pick up goes to the backpack that already has it. If none does, to a random one."),
    "tooltip.minesla.backpack.chips": ("Cabem %s chips de melhoria", "Holds %s upgrade chips"),
    "gui.minesla.backpack.search": ("Buscar", "Search"),
    "gui.minesla.backpack.sort_type": ("Organizar por tipo", "Sort by type"), "gui.minesla.backpack.sort_name": ("Organizar por nome", "Sort by name"),
    "gui.minesla.backpack.count": ("Quantidade: %s", "Amount: %s"),
    "gui.minesla.backpack.recipe": ("Clique para montar, Shift para o máximo", "Click to fill, Shift for the maximum"),
    "gui.minesla.backpack.filter.0": ("Só estes", "Only"), "gui.minesla.backpack.filter.1": ("Deixar", "Ignore"), "gui.minesla.backpack.filter.2": ("Destruir", "Destroy"),
    "gui.minesla.backpack.filter.0.desc": ("A coleta e o ímã só pegam estes itens.", "Pickup and magnet only take these items."),
    "gui.minesla.backpack.filter.1.desc": ("A coleta e o ímã não mexem nestes itens.", "Pickup and magnet leave these items alone."),
    "gui.minesla.backpack.filter.2.desc": ("Estes itens somem quando você passa por cima. Os encantados ou com nome, não.",
                                           "These items vanish when you walk over them. Enchanted or named ones don't."),
}


def item(chip, tier):
    return f"{chip}_chip" if len(CHIPS[chip][4]) == 1 else f"{tier}_{chip}_chip"


def icon(chip, tier):
    """Uma placa marrom com a borda da cor do minério e o desenho do que ela faz."""
    dark, base, light = (rgb(color) + (255,) for color in TIERS[tier][2])
    board, board_dark, pin = rgb("#5a3a22") + (255,), rgb("#442a18") + (255,), rgb("#d8b050") + (255,)
    image = Image.new("RGBA", (16, 16))
    for y in range(1, 15):
        for x in range(1, 15):
            edge = x in (1, 14) or y in (1, 14)
            inner = x in (2, 13) or y in (2, 13)
            if x in (1, 14) and y in (1, 14):
                continue
            image.putpixel((x, y), dark if edge else (light if x + y < 12 and (x == 2 or y == 2) else base) if inner else board_dark if (x + y) % 5 == 0 else board)
    for i in (4, 7, 8, 11):
        for x, y in ((i, 0), (i, 15), (0, i), (15, i)):
            image.putpixel((x, y), pin)
    main, accent, rows = SYMBOLS[chip]
    for y, row in enumerate(rows):
        for x, cell in enumerate(row):
            if cell != ".":
                image.putpixel((4 + x, 4 + y), rgb(main if cell == "o" else accent) + (255,))
    return image


def write(data, path):
    path = DATA / path
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def ingredient(name):
    return {"tag": name[1:]} if name.startswith("#") else {"item": name}


def recipe(name, pattern, keys, unlock):
    write({"type": MC + "crafting_shaped", "category": "misc", "pattern": pattern, "key": {key: ingredient(value) for key, value in keys.items()},
           "result": {"id": MOD + name, "count": 1}}, f"minesla/recipe/{name}.json")
    write({"parent": MC + "recipes/root", "criteria": {"has": {"trigger": MC + "inventory_changed", "conditions": {"items": [{"items": unlock}]}},
                                                     "known": {"trigger": MC + "recipe_unlocked", "conditions": {"recipe": MOD + name}}},
           "requirements": [["known", "has"]], "rewards": {"recipes": [MOD + name]}}, f"minesla/advancement/recipes/backpack/{name}.json")


if __name__ == "__main__":
    texts = dict(TEXTS)
    for chip, (pt, en, desc_pt, desc_en, tiers, middle) in CHIPS.items():
        texts[f"tooltip.minesla.chip.{chip}"] = (desc_pt, desc_en)
        for index, tier in enumerate(tiers):
            name = item(chip, tier)
            single = len(tiers) == 1
            texts[f"item.minesla.{name}"] = (pt if single else f"{pt} ({TIERS[tier][0]})", en if single else f"{en} ({TIERS[tier][1]})")
            save_image(icon(chip, tier), f"textures/item/{name}.png")
            (ASSETS / f"models/item/{name}.json").write_text(json.dumps({"parent": "minecraft:item/generated", "textures": {"layer0": f"minesla:item/{name}"}}, indent=2) + "\n")
            if chip == "craft":
                recipe(name, ["DLD", "LXL", "DLD"], {"D": MC + "diamond", "L": MC + "leather", "X": middle}, MC + "diamond")
            elif index == 0:
                recipe(name, ["PLP", "LXL", "PLP"], {"P": "#minecraft:planks", "L": MC + "leather", "X": middle}, MOD + "leather_backpack")
            elif tier == "netherite":
                recipe(name, ["N", "X"], {"N": TIERS[tier][3], "X": MOD + item(chip, tiers[index - 1])}, MOD + item(chip, tiers[index - 1]))
            else:
                recipe(name, [" M ", "MXM", " M "], {"M": TIERS[tier][3], "X": MOD + item(chip, tiers[index - 1])}, MOD + item(chip, tiers[index - 1]))
    for index, language in enumerate(("pt_br", "en_us")):
        path = ASSETS / f"lang/{language}.json"
        values = json.loads(path.read_text(encoding="utf-8"))
        values.update({key: value[index] for key, value in texts.items()})
        path.write_text(json.dumps(values, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
