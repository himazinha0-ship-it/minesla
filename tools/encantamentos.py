#!/usr/bin/env python3
"""Gera os 30 encantamentos do mod: dados, tags, textos e a regra de saque dos livros. Uso: python3 tools/encantamentos.py

Quanto cada nível vale fica em Enchant.java e entra no texto pelo %s. As outras medidas (tempo, limites) estão em EnchantCombat e
EnchantSurvival; mudou lá, mude o texto aqui.
"""
import json
from pathlib import Path

RESOURCES = Path(__file__).resolve().parent.parent / "src/main/resources"
MOD = "minesla:"
SKILLS = sorted(path.stem for path in (RESOURCES / "data/minesla/tags/item/skill").glob("*.json"))
SCHOOLS = ("fire", "ice", "lightning", "void")
STAFFS = [f"{MOD}{tier}_{school}_staff" for school in SCHOOLS for tier in ("apprentice", "adept", "master", "archmage")] + [MOD + "archmage_eye"]

# nome do grupo: (itens, lugares em que vale, português, inglês)
PLACES = {
    "weapon": (["#minesla:weapons", "#minecraft:swords", "#minecraft:axes", *[f"#minecraft:enchantable/{kind}" for kind in ("bow", "crossbow", "trident", "mace")]],
               ["mainhand"], "armas", "weapons"),
    "skilled": ([f"#{MOD}skill/{skill}" for skill in SKILLS], ["mainhand"], "armas com habilidade", "weapons with a skill"),
    "staff": (STAFFS, ["hand"], "cajados", "staffs"),
    "armor": (["#minecraft:enchantable/armor"], ["armor"], "qualquer peça de armadura", "any armor piece"),
    "chest": (["#minecraft:enchantable/chest_armor"], ["chest"], "peitorais", "chestplates"),
    "feet": (["#minecraft:enchantable/foot_armor"], ["feet"], "botas", "boots"),
    "pickaxe": (["#minecraft:pickaxes"], ["mainhand"], "picaretas", "pickaxes"),
    "fighter": ([f"#{MOD}enchantable/weapon", f"#{MOD}enchantable/staff"], ["hand"], "armas e cajados", "weapons and staffs"),
    "held": ([f"#{MOD}enchantable/fighter", "#minecraft:enchantable/mining"], ["hand"], "armas, cajados e ferramentas", "weapons, staffs and tools"),
    "gear": ([f"#{MOD}enchantable/held", "#minecraft:enchantable/armor"], ["any"], "armas, cajados, ferramentas e armaduras", "weapons, staffs, tools and armor"),
}

# id: (grupo, nível máximo, nome, efeito, nome em inglês, efeito em inglês)
ENCHANTS = {
    "bleeding": ("weapon", 5, "Sangria", "O golpe deixa o alvo sangrando por 4 s: %s%% do dano da arma por segundo.",
                 "Bleeding", "Hits make the target bleed for 4 s: %s%% of weapon damage per second."),
    "executioner": ("weapon", 5, "Executor", "+%s%% de dano em quem está com menos de 35%% da vida.",
                    "Executioner", "+%s%% damage to targets below 35%% health."),
    "first_strike": ("weapon", 3, "Primeiro Golpe", "+%s%% de dano em quem está com a vida cheia.",
                     "First Strike", "+%s%% damage to targets at full health."),
    "boss_hunter": ("weapon", 5, "Caçador de Bosses", "+%s%% de dano em bosses.", "Boss Hunter", "+%s%% damage to bosses."),
    "life_steal": ("weapon", 3, "Roubo de Vida", "Cura %s%% do dano causado, até 1,5%% da sua vida por vez, 2 vezes por segundo.",
                   "Life Steal", "Heals %s%% of the damage dealt, up to 1.5%% of your health at a time, twice per second."),
    "fury": ("weapon", 5, "Fúria", "Cada golpe seguido aumenta o dano, até +%s%% no décimo. Acaba depois de 3 s sem acertar.",
             "Fury", "Each hit in a row raises damage, up to +%s%% on the tenth. Ends after 3 s without a hit."),
    "armor_breaker": ("weapon", 3, "Quebra-Armadura", "Ignora %s%% da proteção da armadura do alvo.",
                      "Armor Breaker", "Ignores %s%% of the target's armor protection."),
    "breath": ("weapon", 3, "Fôlego", "Acertar devolve %s%% da energia máxima, até 4 vezes por segundo.",
               "Breath", "Hits give back %s%% of max energy, up to 4 times per second."),
    "mastery": ("skilled", 3, "Maestria", "A habilidade da arma recarrega %s%% mais rápido.", "Mastery", "The weapon skill recharges %s%% faster."),
    "arcane_power": ("staff", 5, "Poder Arcano", "+%s%% de dano mágico.", "Arcane Power", "+%s%% spell damage."),
    "thrift": ("staff", 5, "Economia", "Magias gastam %s%% menos mana.", "Thrift", "Spells cost %s%% less mana."),
    "quick_cast": ("staff", 3, "Conjuração Rápida", "Magias recarregam %s%% mais rápido.", "Quick Cast", "Spells recharge %s%% faster."),
    "echo": ("staff", 3, "Eco", "%s%% de chance de a magia sair de novo, com metade da força. Não vale para magias de movimento, escudo e feixe contínuo.",
             "Echo", "%s%% chance for the spell to fire again at half strength. Movement, shield and channeled spells don't echo."),
    "siphon": ("staff", 3, "Sifão", "Vencer um inimigo com magia devolve %s%% da mana máxima.", "Siphon", "Defeating an enemy with a spell gives back %s%% of max mana."),
    "amplitude": ("staff", 3, "Amplitude", "Magias pegam uma área %s%% maior.", "Amplitude", "Spells cover a %s%% larger area."),
    "vitality": ("armor", 5, "Vitalidade", "Mais vida máxima, em corações: +%s. Soma entre as peças.", "Vitality", "+%s max hearts. Adds up between pieces."),
    "reservoir": ("armor", 5, "Reservatório", "+%s de mana máxima. Soma entre as peças.", "Reservoir", "+%s max mana. Adds up between pieces."),
    "arcane_resistance": ("armor", 5, "Resistência Arcana", "-%s%% de dano de magia. Soma entre as peças, mas a armadura toda nunca corta mais de 50%%.",
                          "Arcane Resistance", "-%s%% spell damage taken. Adds up between pieces, but armor never cuts more than 50%% in total."),
    "counter": ("armor", 3, "Contra-Ataque", "+%s%% de dano por 3 s depois de um parry perfeito.", "Counter", "+%s%% damage for 3 s after a perfect parry."),
    "light_step": ("armor", 3, "Passo Leve", "Rolar gasta %s%% menos energia.", "Light Step", "Rolling costs %s%% less energy."),
    "regeneration": ("armor", 3, "Regeneração", "Depois de 8 s sem lutar, recupera %s%% da vida a cada 2 s.",
                     "Regeneration", "After 8 s without fighting, recovers %s%% health every 2 s."),
    "last_breath": ("armor", 3, "Último Suspiro", "Com menos de 30%% da vida, ganha um escudo de %s%% da vida máxima por 8 s. Uma vez por minuto.",
                    "Last Breath", "Below 30%% health, gain a shield worth %s%% of max health for 8 s. Once per minute."),
    "prospector": ("pickaxe", 3, "Garimpeiro", "%s%% de chance de os minérios do mod soltarem o dobro.", "Prospector", "%s%% chance for the mod's ores to drop double."),
    "apprentice": ("held", 5, "Aprendiz", "+%s%% de XP do mod com o item na mão.", "Apprentice", "+%s%% mod XP while held."),
    "mercenary": ("fighter", 3, "Mercenário", "+%s%% de Coroas de quem as deixa cair.", "Mercenary", "+%s%% Crowns from enemies that drop them."),
    "phoenix": ("chest", 1, "Fênix", "Salva você da morte com %s%% da vida, uma vez por dia do jogo.", "Phoenix", "Saves you from death with %s%% health, once per game day."),
    "reaper": ("weapon", 1, "Ceifador", "Vencer um inimigo solta uma onda com %s%% do dano da arma em volta dele.",
               "Reaper", "Defeating an enemy releases a wave with %s%% of weapon damage around it."),
    "meteor": ("weapon", 1, "Meteoro", "A cada 10 golpes, cai um meteoro com %s%% do dano da arma, no máximo um a cada 3 s. Não quebra blocos.",
               "Meteor", "Every 10 hits, a meteor falls with %s%% of weapon damage, at most one every 3 s. It doesn't break blocks."),
    "void_step": ("feet", 1, "Passo do Vazio", "Rolar vira um teleporte de até %s blocos. Não atravessa paredes.",
                  "Void Step", "Rolling becomes a teleport of up to %s blocks. It doesn't go through walls."),
    "soulmate": ("gear", 1, "Alma Gêmea", "O item continua com você quando morre.", "Soulmate", "The item stays with you when you die."),
}
TEXT = {
    "tooltip.minesla.enchantment.place": ("Vai em: %s", "Goes on: %s"),
    "tooltip.minesla.enchantment.more": ("Shift: o que os encantamentos fazem", "Shift: what the enchantments do"),
    "message.minesla.phoenix": ("A Fênix salvou você. Ela volta amanhã.", "The Phoenix saved you. It returns tomorrow."),
    "message.minesla.quest_book": ("Prêmio extra da missão: %s", "Extra quest reward: %s"),
    "death.attack.minesla.enchantment": ("%1$s não resistiu aos ferimentos", "%1$s succumbed to their wounds"),
    "death.attack.minesla.enchantment.player": ("%1$s não resistiu aos ferimentos causados por %2$s", "%1$s succumbed to wounds caused by %2$s"),
}


def write(data, path):
    path = RESOURCES / "data" / path
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def enchantment(name, place, top):
    unique = top == 1
    data = {
        "description": {"translate": f"enchantment.minesla.{name}", **({"color": "gold"} if unique else {})},
        "supported_items": f"#{MOD}enchantable/{place}",
        "weight": 1 if unique else 2,
        "max_level": top,
        "min_cost": {"base": 15, "per_level_above_first": 8},
        "max_cost": {"base": 50, "per_level_above_first": 8},
        "anvil_cost": 4 if unique else 2,
        "slots": PLACES[place][1],
    }
    if unique:
        data["exclusive_set"] = f"#{MOD}exclusive_set/unique"
    if name == "armor_breaker":
        data["effects"] = {"minecraft:armor_effectiveness": [
            {"effect": {"type": "minecraft:add", "value": {"type": "minecraft:linear", "base": -0.1, "per_level_above_first": -0.1}}}]}
    return data


def lang():
    text = dict(TEXT)
    for name, (place, _, pt, effect, en, effect_en) in ENCHANTS.items():
        text[f"enchantment.minesla.{name}"] = (pt, en)
        text[f"enchantment.minesla.{name}.desc"] = (effect, effect_en)
        text[f"enchantment.minesla.{name}.place"] = PLACES[place][2:]
    for index, language in enumerate(("pt_br", "en_us")):
        path = RESOURCES / f"assets/minesla/lang/{language}.json"
        values = json.loads(path.read_text(encoding="utf-8"))
        values.update({key: value[index] for key, value in text.items()})
        path.write_text(json.dumps(values, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    for enchant, (where, highest, *_) in ENCHANTS.items():
        write(enchantment(enchant, where, highest), f"minesla/enchantment/{enchant}.json")
    for group, (items, *_) in PLACES.items():
        write({"values": items}, f"minesla/tags/item/enchantable/{group}.json")
    write({"values": [MOD + name for name, row in ENCHANTS.items() if row[1] == 1]}, "minesla/tags/enchantment/exclusive_set/unique.json")
    write({"message_id": "minesla.enchantment", "scaling": "never", "exhaustion": 0}, "minesla/damage_type/enchantment.json")
    write({"type": MOD + "enchanted_books", "conditions": []}, "minesla/loot_modifiers/enchanted_books.json")
    write({"replace": False, "entries": [MOD + "enchanted_books"]}, "neoforge/loot_modifiers/global_loot_modifiers.json")
    lang()
