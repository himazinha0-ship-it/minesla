#!/usr/bin/env python3
"""Os itens utilitários, a chave de casa, as trancas, os roubos e a venda nas guildas: ícones, receitas e textos.

Uso: python3 tools/utilidades.py. Rode depois de gerar_dados.py e gerar_reinos.py, como o decoracao.py.
"""
import json

from gerar_icones import arc, disc, line, poly, render
from modelagem import ASSETS, save_image

DATA = ASSETS.parents[1] / "data"
MC, MOD = "minecraft:", "minesla:"
WOOD, DARK_WOOD, CLOTH, CLOTH_DARK, LEATHER, LEATHER_DARK = "#b98a52", "#7a5230", "#d8d0c0", "#a89c88", "#a0643a", "#6a3e22"
GOLD, GOLD_LIGHT, GOLD_DARK, RED = "#e8b838", "#fff0a0", "#96661a", "#c83a32"

# Quem desenha recebe sombra, cor, luz e brilho da paleta.
ICONS = {
    "lockpick": ("steel", lambda d, c, l, w: [line(d, 1.6, (3, 13.4), (11.6, 4.8)), line(l, 0.9, (3, 13), (11.4, 4.6)), line(c, 1.4, (11, 5), (13.4, 3), (14.4, 4.6)),
                                              poly(LEATHER, (1, 13), (3, 11), (5.4, 13.4), (3.2, 15.6)), line(l, 1.0, (8, 14), (13.6, 9), (13.8, 11.4))]),
    "arcane_key": ("void", lambda d, c, l, w: [arc(c, 2, 5, 5, 4, 0, 360), disc(w, 5, 5, 1.2), line(c, 2, (7.4, 7.4), (14, 14)), line(l, 0.9, (7.4, 7), (13.6, 13.2)),
                                               line(c, 1.6, (11, 11.4), (9, 13.4)), line(c, 1.6, (13.4, 13.6), (11.4, 15.4)), disc(w, 12.6, 3, 0.8), disc(l, 14.4, 6, 0.6)]),
    "padlock": ("steel", lambda d, c, l, w: [arc(c, 1.8, 8, 6.6, 4.2, 180, 360), line(c, 1.8, (4.7, 6), (4.7, 9)), line(c, 1.8, (11.3, 6), (11.3, 9)), poly(GOLD, (2.6, 7.6), (13.4, 7.6), (13.4, 15), (2.6, 15)),
                                             poly(GOLD_LIGHT, (2.6, 7.6), (13.4, 7.6), (13.4, 8.8), (2.6, 8.8)), poly(GOLD_DARK, (2.6, 13.8), (13.4, 13.8), (13.4, 15), (2.6, 15)), disc("#3a2a14", 8, 10.8, 1.2),
                                             line("#3a2a14", 1.2, (8, 11), (8, 13.4))]),
    "smoke_bomb": ("steel", lambda d, c, l, w: [disc("#3c3a48", 7, 10, 5.2), disc("#585668", 6, 8.6, 3), disc("#8c8aa0", 5, 7.6, 1.1), poly("#6a6880", (8.6, 3.6), (11.6, 5), (10.6, 7), (7.8, 5.6)),
                                                line(CLOTH, 0.9, (10.4, 4.4), (12.4, 2.2), (14, 2.8)), disc("#ffb93c", 14, 2.6, 1.1), disc(l, 13, 12.6, 1.6), disc(c, 14.2, 10.4, 1.1)]),
    "noise_maker": ("fire", lambda d, c, l, w: [poly(RED, (3, 6), (7, 3), (13, 11), (9, 14)), poly("#f06a5a", (3, 6), (4.6, 4.8), (10.6, 12.8), (9, 14)), poly(GOLD, (5.4, 9.2), (9.4, 6.2), (10.6, 7.8), (6.6, 10.8)),
                                                line(CLOTH, 0.9, (5, 4.4), (3.6, 2)), disc(l, 3, 1.8, 1), line(l, 0.9, (13.4, 6), (15.4, 5)), line(l, 0.9, (12, 3.8), (13, 2))]),
    "felt_boots": ("steel", lambda d, c, l, w: [poly("#5a5670", (2, 2), (7, 2), (7, 10), (8.4, 14.6), (1.6, 14.6)), poly("#7a7696", (3, 3), (5, 3), (5, 11), (3, 13)), poly("#5a5670", (8.4, 1.4), (13, 1.4), (13, 9), (15.4, 12), (15.4, 14.6), (8.8, 14.6)),
                                                poly("#7a7696", (9.4, 2.4), (11.2, 2.4), (11.2, 10), (9.8, 12)), line(CLOTH, 1.4, (8.4, 2), (13, 2)), line(CLOTH, 1.4, (2, 2.6), (7, 2.6)),
                                                line("#3c384c", 1.1, (8.8, 14.4), (15.4, 14.4)), line("#3c384c", 1.1, (1.6, 14.4), (8, 14.4))]),
    "grappling_hook": ("steel", lambda d, c, l, w: [line(WOOD, 1.3, (1.4, 14.6), (4, 11), (3, 8.6), (6.6, 9)), line(DARK_WOOD, 0.6, (1.4, 15), (4.4, 11.4)), line(c, 2, (6, 9.6), (11, 4.6)), line(l, 0.9, (6, 9), (10.6, 4.4)),
                                                    line(c, 1.7, (10.6, 5), (14.4, 5.4), (14.4, 9)), line(c, 1.7, (10.6, 5), (10.2, 1.4), (6.6, 1.4)), line(c, 1.7, (10.6, 5), (14, 1.8)), line(w, 0.7, (14.4, 7), (14.4, 9.2)), line(w, 0.7, (8.4, 1.3), (6.4, 1.3))]),
    "bandage": ("steel", lambda d, c, l, w: [disc(CLOTH, 7, 8, 5.6), disc(CLOTH_DARK, 7, 8, 3.4), disc(CLOTH, 7, 8, 2.5), disc(CLOTH_DARK, 7, 8, 1), poly(CLOTH, (7, 11.4), (15, 11.4), (15, 14.4), (7, 13.6)),
                                             poly(CLOTH_DARK, (7, 13), (15, 13.6), (15, 14.4), (7, 13.8)), line(RED, 1.4, (11.4, 11.4), (11.4, 14.2)), line(RED, 1.3, (10, 12.8), (12.8, 12.8))]),
    "return_scroll": ("soul", lambda d, c, l, w: [poly("#e8d8a8", (3, 2.6), (13, 2.6), (13, 13.4), (3, 13.4)), poly("#c8b07c", (2, 1.4), (14, 1.4), (14, 3.8), (2, 3.8)), poly("#c8b07c", (2, 12.2), (14, 12.2), (14, 14.6), (2, 14.6)),
                                                  poly(d, (8, 4.6), (12, 8), (4, 8)), poly(c, (5.4, 8), (10.6, 8), (10.6, 11.4), (5.4, 11.4)), poly(w, (7.2, 9), (8.8, 9), (8.8, 11.4), (7.2, 11.4))]),
    "repair_kit": ("steel", lambda d, c, l, w: [poly(LEATHER, (1.4, 6.6), (14.6, 6.6), (14.6, 14.6), (1.4, 14.6)), poly(LEATHER_DARK, (1.4, 9.6), (14.6, 9.6), (14.6, 10.8), (1.4, 10.8)), poly(GOLD, (6.8, 9), (9.2, 9), (9.2, 12), (6.8, 12)),
                                                line(WOOD, 1.5, (4, 6.6), (4, 2.6)), poly(c, (1.8, 1), (6.4, 1), (6.4, 3.4), (1.8, 3.4)), line(l, 0.8, (2, 1.4), (6, 1.4)), line(c, 1.6, (11, 6.6), (11, 3)), arc(l, 1.4, 11, 2.6, 1.8, 120, 60)]),
    "personal_key": ("ice", lambda d, c, l, w: [poly(c, (5, 0.8), (9.2, 5), (5, 9.2), (0.8, 5)), poly(d, (5, 3), (7, 5), (5, 7), (3, 5)), line(c, 2.2, (7.2, 7.2), (14, 14)), line(l, 0.9, (7.4, 6.8), (13.6, 13)),
                                                line(c, 1.7, (10, 10.4), (8, 12.4)), line(c, 1.7, (13, 13.4), (11, 15.4)), line(w, 0.8, (2.4, 4.6), (5, 2)), disc(w, 5, 5, 0.7)]),
    "house_key": ("steel", lambda d, c, l, w: [arc(GOLD, 2, 5, 5, 3.8, 0, 360), line(GOLD, 2, (7.2, 7.2), (14, 14)), line(GOLD_LIGHT, 0.8, (7.4, 6.9), (13.4, 12.9)), line(GOLD, 1.6, (10.4, 10.8), (8.6, 12.6)),
                                               line(GOLD, 1.6, (13, 13.4), (11, 15.4)), line(GOLD_DARK, 0.7, (2.4, 7.6), (5, 8.8)), line(RED, 1.1, (2.4, 4), (1, 9), (2.6, 11))]),
}

# Nome, descrição e receita: desenho na bancada, com quantos saem.
ITEMS = {
    "lockpick": ("Gazua", "Lockpick", "Com ela na mão, clique em uma porta ou baú trancado. A Destreza ajuda. Se errar, quebra. Não abre trancas mágicas.",
                 "Hold it and click a locked door or chest. Dexterity helps. It breaks on a mistake. Useless on magic locks.",
                 [" N", "I "], {"N": MC + "iron_nugget", "I": MC + "iron_ingot"}, 3),
    "arcane_key": ("Chave Arcana", "Arcane Key", "Abre qualquer tranca, até as mágicas, uma vez.", "Opens any lock once, even magic ones.",
                   [" C", "G "], {"C": MOD + "arcane_core", "G": MC + "gold_ingot"}, 2),
    "padlock": ("Cadeado", "Padlock", "Clique em uma porta ou baú seu para trancar. Só você abre. Agache e clique de mãos vazias para tirar.",
                "Click your own door or chest to lock it. Only you can open it. Sneak-click with an empty hand to remove it.",
                [" I ", "IRI", "III"], {"I": MC + "iron_nugget", "R": MC + "iron_ingot"}, 1),
    "personal_key": ("Chave Pessoal", "Personal Key", None, None, ["NI", "N "], {"N": MC + "iron_nugget", "I": MC + "iron_ingot"}, 2),
    "smoke_bomb": ("Bomba de Fumaça", "Smoke Bomb", "Você some por 6 segundos e quem o perseguia desiste. Não engana bosses.",
                   "You vanish for 6 seconds and pursuers give up. Bosses aren't fooled.", ["PGP"], {"P": MC + "paper", "G": MC + "gunpowder"}, 2),
    "noise_maker": ("Estalinho", "Noisemaker", "Estala onde você mira. Todos por perto olham para lá por 7 segundos.", "Pops where you aim. Everyone nearby looks that way for 7 seconds.",
                    ["GS"], {"G": MC + "gunpowder", "S": MC + "string"}, 4),
    "felt_boots": ("Botas de Feltro", "Felt Boots", "Agachado, você anda mais rápido e é mais difícil perceberem um roubo.", "Sneaking is faster and theft is harder to notice.",
                   ["W W", "L L"], {"W": MC + "gray_wool", "L": MC + "leather"}, 1),
    "grappling_hook": ("Gancho de Escalada", "Grappling Hook", "Puxa você até o bloco na mira, a até 28 blocos.", "Pulls you toward the block you aim at, up to 28 blocks away.",
                       ["II ", "IS ", "  S"], {"I": MC + "iron_ingot", "S": MC + "lead"}, 1),
    "bandage": ("Bandagem", "Bandage", "Segure para usar. Cura 20% da sua vida. Espera de 10 segundos.", "Hold to use. Heals 20% of your health. 10-second cooldown.",
                ["PSP"], {"P": MC + "paper", "S": MC + "string"}, 2),
    "return_scroll": ("Pergaminho de Retorno", "Scroll of Return", "Segure por 3 segundos para voltar à sua cama. Não funciona perto de bosses nem nas dungeons da guilda.",
                      "Hold for 3 seconds to return to your bed. Fails near bosses and in guild dungeons.", ["PEP"], {"P": MC + "paper", "E": MC + "ender_pearl"}, 2),
    "repair_kit": ("Kit de Reparo", "Repair Kit", "Conserta 30% do item que está na outra mão.", "Repairs 30% of the item in your other hand.",
                   ["LIL", "LML"], {"L": MC + "leather", "I": MC + "iron_ingot", "M": MOD + "mithril_ingot"}, 1),
}

TEXTS = {
    "item.minesla.house_key": ("Chave de Casa", "House Key"), "item.minesla.house_key.of": ("Chave de %s", "%s's Key"),
    "item.minesla.house_key.where": ("Porta em %s, X %s, Z %s", "Door in %s, X %s, Z %s"),
    "item.minesla.personal_key.of": ("Chave de %s", "%s's Key"),
    "item.minesla.personal_key.blank": ("Em branco. Clique em uma porta, baú ou outra coisa sua para trancar: a chave ganha o seu id.",
                                        "Blank. Click a door, chest or other thing of yours to lock it: the key takes your id."),
    "item.minesla.personal_key.id": ("ID: %s", "ID: %s"),
    "item.minesla.personal_key.desc": ("Quem a carrega abre tudo o que %s trancou. Clique para trancar; o dono agacha e clica para destrancar.",
                                       "Whoever carries it opens everything %s locked. Click to lock; the owner sneak-clicks to unlock."),
    "message.minesla.key.placed": ("Trancado com a chave de %s.", "Locked with %s's key."),
    "message.minesla.key.copied": ("A chave ganhou o seu id.", "The key now carries your id."),
    "message.minesla.key.unlocked": ("Destrancado.", "Unlocked."),
    "message.minesla.key.locked": ("Trancado por %s. Só abre com uma chave dessa pessoa.", "Locked by %s. Only their key opens it."),
    "message.minesla.city.break": ("Isto é da cidade. Só dá para quebrar o que um jogador colocou.", "This belongs to the city. You can only break what a player placed."),
    "message.minesla.city.place": ("Isto não pode ser colocado aqui, na cidade.", "You can't place this here, in the city."),
    "gui.minesla.pocket": ("Bolso de %s", "%s's pocket"),
    "message.minesla.theft.watching": ("Esta pessoa está olhando para você. Chegue pelas costas.", "This person is looking at you. Come from behind."),
    "message.minesla.theft.empty": ("Não há nada neste bolso. Tente de novo em alguns dias.", "Nothing in this pocket. Try again in a few days."),
    "message.minesla.lock.plain": ("Trancada. Abre com a chave, uma gazua ou %s de Força (agache de mãos vazias).", "Locked. Needs the key, a lockpick or %s Strength (sneak, empty hand)."),
    "message.minesla.lock.weak": ("Sua Força é %s. Para arrombar isto, precisa de %s.", "Your Strength is %s. You need %s to break this open."),
    "message.minesla.lock.magic": ("Selada com magia. Abre com a chave, uma chave arcana ou um cajado e %s de Magia.", "Sealed by magic. Needs the key, an arcane key, or a staff and %s Magic."),
    "message.minesla.lock.pick_broke": ("A gazua quebrou.", "The lockpick broke."),
    "message.minesla.padlock.placed": ("Trancado. Só você abre.", "Locked. Only you can open it."),
    "message.minesla.padlock.not_yours": ("Isto não é seu.", "This isn't yours."),
    "message.minesla.repair_kit.nothing": ("Segure na outra mão algo que precise de conserto.", "Hold something damaged in your other hand."),
    "message.minesla.return_scroll.trapped": ("O pergaminho não funciona aqui.", "The scroll doesn't work here."),
    "talk.minesla.nothing_left": ("Já levaram tudo o que eu tinha!", "They already took everything I had!"),
    "gui.minesla.guild.sell": ("Vender", "Sell"),
    "gui.minesla.sell.packs": ("%s packs: %s", "%s stacks: %s"), "gui.minesla.sell.units": ("%s por %s", "%s for %s"),
    "gui.minesla.sell.weapons": ("Lote de armas", "Lot of weapons"),
    "gui.minesla.sell.left": ("tem %s, até %s", "have %s, up to %s"), "gui.minesla.sell.left_lots": ("tem %s, lotes: %s", "have %s, lots: %s"),
    "gui.minesla.sell.capital": ("Só em lotes. Armas da barra de atalhos não entram.", "Lots only. Hotbar weapons are not included."),
    "gui.minesla.sell.town": ("Minérios e armas, até o limite da semana.", "Ores and weapons, up to the weekly limit."),
    "gui.minesla.sell.note": ("Os limites voltam em %s dias. Preços em Coroas.", "Limits reset in %s days. Prices in Crowns."),
}
SPEECH = {
    "thief": [("Ladrão! Guardas!", "Thief! Guards!"), ("Tire a mão daí!", "Hands off!"), ("Eu vi isso! Guardas!", "I saw that! Guards!"), ("Peguem! Está roubando!", "Get them! They're stealing!")],
    "surrender": [("Leve tudo, só não me machuque!", "Take everything, just don't hurt me!"), ("Está bem, está bem! Aqui!", "All right, all right! Here!"),
                  ("É só o que eu tenho!", "It's all I have!"), ("Calma! Pode ficar com isso!", "Easy! You can have it!")],
    "defy": [("Você escolheu a pessoa errada. Guardas!", "You picked the wrong person. Guards!"), ("Aqui, não. Guardas!", "Not here. Guards!"), ("Abaixe isso agora!", "Put that down now!")],
}


def texts():
    text = dict(TEXTS)
    for name, (pt, en, desc_pt, desc_en, *_) in ITEMS.items():
        text[f"item.minesla.{name}"] = (pt, en)
        if desc_pt:
            text[f"item.minesla.{name}.desc"] = (desc_pt, desc_en)
    for kind, lines in SPEECH.items():
        text.update({f"talk.minesla.{kind}.{i}": row for i, row in enumerate(lines)})
    return text


def write(data, path):
    path = DATA / path
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    for name, (palette, recipe) in ICONS.items():
        save_image(render(palette, recipe, background=False), f"textures/item/{name}.png")
        parent = "handheld" if name in ("lockpick", "arcane_key", "grappling_hook", "house_key", "personal_key") else "generated"
        (ASSETS / f"models/item/{name}.json").write_text(json.dumps({"parent": f"minecraft:item/{parent}", "textures": {"layer0": f"minesla:item/{name}"}}, indent=2) + "\n")
    for name, (*_, pattern, keys, count) in ITEMS.items():
        write({"type": MC + "crafting_shaped", "category": "misc", "pattern": pattern, "key": {key: {"item": item} for key, item in keys.items()},
               "result": {"id": MOD + name, "count": count}}, f"minesla/recipe/{name}.json")
        write({"parent": MC + "recipes/root", "criteria": {"has": {"trigger": MC + "inventory_changed", "conditions": {"items": [{"items": next(iter(keys.values()))}]}},
                                                         "known": {"trigger": MC + "recipe_unlocked", "conditions": {"recipe": MOD + name}}},
               "requirements": [["known", "has"]], "rewards": {"recipes": [MOD + name]}}, f"minesla/advancement/recipes/utility/{name}.json")
    boots = DATA / "minecraft/tags/item/foot_armor.json"
    values = json.loads(boots.read_text(encoding="utf-8")) if boots.exists() else {"values": []}
    if MOD + "felt_boots" not in values["values"]:
        values["values"].append(MOD + "felt_boots")
        write(values, "minecraft/tags/item/foot_armor.json")
    for index, language in enumerate(("pt_br", "en_us")):
        path = ASSETS / f"lang/{language}.json"
        values = json.loads(path.read_text(encoding="utf-8"))
        values.update({key: value[index] for key, value in texts().items()})
        path.write_text(json.dumps(values, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
