#!/usr/bin/env python3
"""Gera receitas, saques, tags, minérios no mundo, XP e textos dos itens. Uso: python3 tools/gerar_dados.py

Os textos são acrescentados aos arquivos de idioma: chaves que não vêm daqui ficam como estão.
"""
import json
import shutil
from pathlib import Path

from conteudo import BY_ID, CRYSTALS, METALS, ORES, PIECES, SCHOOLS, STAFF_TIERS, TOOLS, WEAPONS
from modelagem import ASSETS

DATA = ASSETS.parent.parent / "data"
MOD = "minesla:"
OVERWORLD = [ore for ore in ORES if ore.dimension == "overworld"]
UNLOCKS = {}


def write(data, path):
    target = DATA / path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def tag(path, *values, namespace="minecraft"):
    write({"values": list(values)}, f"{namespace}/tags/{path}.json")


def blocks_of(ore):
    return [f"{ore.id}_ore"] + ([f"deepslate_{ore.id}_ore"] if ore in OVERWORLD else [])


# Receitas

def recipe(name, data, unlock):
    write(data, f"minesla/recipe/{name}.json")
    UNLOCKS.setdefault(unlock, []).append(MOD + name)


def shaped(name, pattern, keys, unlock, category="equipment", count=1):
    recipe(name, {"type": "minecraft:crafting_shaped", "category": category, "pattern": pattern,
                  "key": {key: {"tag": item[1:]} if item[0] == "#" else {"item": item} for key, item in keys.items()},
                  "result": {"id": MOD + name, "count": count}}, unlock)


WEAPON_SHAPES = {
    "sword": ["M", "M", "S"], "dagger": ["M", "S"], "katana": ["  M", " M ", "S  "],
    "battle_axe": ["MMM", "MSM", " S "], "hammer": ["MMM", "MMM", " S "], "greatsword": [" MM", " MM", "S  "],
    "spear": ["  M", " S ", "S  "], "scythe": ["MMM", "  S", " S "],
}
TOOL_SHAPES = {"pickaxe": ["MMM", " S ", " S "], "axe": ["MM", "MS", " S"], "shovel": ["M", "S", "S"]}
# As formas vanilla, com o núcleo em um espaço que ficaria vazio.
ARMOR_SHAPES = {"helmet": ["MMM", "MCM"], "chestplate": ["MCM", "MMM", "MMM"], "leggings": ["MMM", "MCM", "M M"],
                "boots": ["MCM", "M M"]}
CORES = {"war": MOD + "war_core", "arcane": MOD + "arcane_core"}
SCHOOL_ITEMS = {"fire": ("coal_block", "blaze_rod"), "ice": ("snow_block", "blue_ice"),
                "lightning": ("copper_block", "lightning_rod"), "void": ("ender_pearl", "ender_eye")}
STAFF_CRYSTALS = {"adept": "mana_crystal", "master": "ember_crystal", "archmage": "star_crystal"}


def recipes():
    shaped("war_core", [" I ", "IRI", " I "], {"I": "minecraft:iron_ingot", "R": "minecraft:redstone_block"},
           "minecraft:iron_ingot", "misc")
    shaped("arcane_core", [" A ", "ALA", " A "], {"A": "minecraft:amethyst_shard", "L": "minecraft:lapis_block"},
           "minecraft:amethyst_shard", "misc")
    for ore in ORES:
        item, drop = MOD + ore.item, MOD + ore.drop
        inputs = [{"item": MOD + block} for block in blocks_of(ore)] + ([{"item": drop}] if ore.metal else [])
        for kind, time in (("smelting", 200), ("blasting", 100)):
            recipe(f"{ore.item}_from_{kind}", {"type": f"minecraft:{kind}", "category": "misc", "ingredient": inputs,
                   "result": {"id": item}, "experience": 1.2, "cookingtime": time}, drop)
        for piece, pattern in ARMOR_SHAPES.items():
            for focus, core in CORES.items():
                name = f"{ore.id}_{focus}_{piece}"
                shaped(name, pattern, {"M": item, "C": core}, item)
                other = "arcane" if focus == "war" else "war"
                # Molde vazio: a troca de foco só precisa da peça e do outro núcleo.
                recipe(f"{name}_swap", {"type": "minecraft:smithing_transform", "template": [],
                       "base": {"item": f"{MOD}{ore.id}_{other}_{piece}"}, "addition": {"item": core},
                       "result": {"id": MOD + name, "count": 1}}, f"{MOD}{ore.id}_{other}_{piece}")
    for ore in METALS:
        for shapes in (WEAPON_SHAPES, TOOL_SHAPES):
            for kind, pattern in shapes.items():
                shaped(f"{ore.id}_{kind}", pattern, {"M": MOD + ore.item, "S": "minecraft:stick"}, MOD + ore.item)
    for school in SCHOOLS:
        basic, strong = SCHOOL_ITEMS[school.id]
        shaped(f"apprentice_{school.id}_staff", [" XA", " SX", "S  "],
               {"X": "minecraft:" + basic, "A": "minecraft:amethyst_shard", "S": "minecraft:stick"}, "minecraft:amethyst_shard")
        previous = "apprentice"
        for tier, crystal in STAFF_CRYSTALS.items():
            shaped(f"{tier}_{school.id}_staff", [" XC", " TX", "C  "],
                   {"X": "minecraft:" + strong, "C": MOD + crystal, "T": f"{MOD}{previous}_{school.id}_staff"}, MOD + crystal)
            previous = tier
    # Mostra no livro de receitas o que dá para fazer com cada material recém-encontrado.
    for item, unlocked in UNLOCKS.items():
        write({"parent": "minecraft:recipes/root",
               "criteria": {"has_item": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": item}]}}},
               "requirements": [["has_item"]], "rewards": {"recipes": unlocked}},
              f"minesla/advancement/recipes/{item.split(':')[1]}.json")


# Blocos

def loot():
    silk = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [
        {"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
    for ore in ORES:
        functions = [{"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"},
                     {"function": "minecraft:explosion_decay"}]
        if not ore.metal:
            functions.insert(0, {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": 3}})
        for block in blocks_of(ore):
            write({"type": "minecraft:block", "random_sequence": f"minesla:blocks/{block}", "pools": [{"rolls": 1, "entries": [
                {"type": "minecraft:alternatives", "children": [
                    {"type": "minecraft:item", "name": MOD + block, "conditions": [silk]},
                    {"type": "minecraft:item", "name": MOD + ore.drop, "functions": functions}]}]}]},
                  f"minesla/loot_table/blocks/{block}.json")


# id: (tamanho do veio, veios por chunk, altura mínima, altura máxima, distribuição, XP de RPG)
VEINS = {
    "mithril": (6, 6, -60, 24, "trapezoid", 25), "orichalcum": (5, 5, -64, 0, "trapezoid", 30),
    "mana_crystal": (6, 5, -48, 48, "trapezoid", 15),
    "sangrite": (6, 7, 10, 117, "uniform", 30), "infernite": (4, 5, 8, 40, "uniform", 40),
    "ember_crystal": (5, 7, 10, 117, "uniform", 22),
    "astralite": (6, 8, 0, 80, "uniform", 45), "voidite": (4, 6, 0, 60, "uniform", 60), "star_crystal": (5, 6, 0, 80, "uniform", 35),
}


def worldgen():
    for ore in ORES:
        size, count, low, high, shape, _ = VEINS[ore.id]
        if ore.dimension == "overworld":
            targets = [("stone_ore_replaceables", f"{ore.id}_ore"), ("deepslate_ore_replaceables", f"deepslate_{ore.id}_ore")]
            targets = [({"predicate_type": "minecraft:tag_match", "tag": "minecraft:" + replace}, block) for replace, block in targets]
        elif ore.dimension == "nether":
            targets = [({"predicate_type": "minecraft:tag_match", "tag": "minecraft:base_stone_nether"}, f"{ore.id}_ore")]
        else:
            targets = [({"predicate_type": "minecraft:block_match", "block": "minecraft:end_stone"}, f"{ore.id}_ore")]
        write({"type": "minecraft:ore", "config": {"size": size, "discard_chance_on_air_exposure": 0.0,
               "targets": [{"target": rule, "state": {"Name": MOD + block}} for rule, block in targets]}},
              f"minesla/worldgen/configured_feature/{ore.id}_ore.json")
        write({"feature": f"{MOD}{ore.id}_ore", "placement": [
            {"type": "minecraft:count", "count": count}, {"type": "minecraft:in_square"},
            {"type": "minecraft:height_range", "height": {"type": "minecraft:" + shape, "min_inclusive": {"absolute": low},
                                                           "max_inclusive": {"absolute": high}}},
            {"type": "minecraft:biome"}]}, f"minesla/worldgen/placed_feature/{ore.id}_ore.json")
    for dimension in ("overworld", "nether", "end"):
        write({"type": "neoforge:add_features", "biomes": f"#minecraft:is_{dimension}",
               "features": [f"{MOD}{ore.id}_ore" for ore in ORES if ore.dimension == dimension],
               "step": "underground_ores"}, f"minesla/neoforge/biome_modifier/{dimension}_ores.json")
    path = DATA / "minesla/data_maps/block/mining_xp.json"
    values = json.loads(path.read_text(encoding="utf-8"))["values"]
    values.update({f"#c:ores/{ore.id}": VEINS[ore.id][5] for ore in ORES})
    write({"values": values}, "minesla/data_maps/block/mining_xp.json")


# Tags

SKILL_OF = {"sword": "whirlwind", "dagger": "backstab", "katana": "blade_rush", "battle_axe": "fissure",
            "hammer": "quake", "greatsword": "sword_wave", "spear": "impale", "scythe": "reap"}
VANILLA_SKILLS = {"whirlwind": ["#minecraft:swords"], "ground_slam": ["#minecraft:axes"], "storm_dash": ["minecraft:trident"]}
ONE_HANDED = ("sword", "dagger", "katana", "battle_axe")
SLOTS = {"helmet": "head_armor", "chestplate": "chest_armor", "leggings": "leg_armor", "boots": "foot_armor"}


def tags():
    blocks = {ore: [MOD + block for block in blocks_of(ore)] for ore in ORES}
    tag("block/mineable/pickaxe", *[block for ore in ORES for block in blocks[ore]])
    easy = [BY_ID["mithril"], BY_ID["mana_crystal"]]
    tag("block/needs_iron_tool", *[block for ore in easy for block in blocks[ore]])
    tag("block/needs_diamond_tool", *[block for ore in ORES if ore not in easy for block in blocks[ore]])
    for registry in ("block", "item"):
        tag(f"{registry}/ores", *[f"#c:ores/{ore.id}" for ore in ORES], namespace="c")
        for ore in ORES:
            tag(f"{registry}/ores/{ore.id}", *blocks[ore], namespace="c")
    for ore in ORES:
        kind = "ingots" if ore.metal else "gems"
        tag(f"item/{kind}/{ore.id}", MOD + ore.item, namespace="c")
        if ore.metal:
            tag(f"item/raw_materials/{ore.id}", MOD + ore.drop, namespace="c")
    tag("item/ingots", *[f"#c:ingots/{ore.id}" for ore in METALS], namespace="c")
    tag("item/raw_materials", *[f"#c:raw_materials/{ore.id}" for ore in METALS], namespace="c")
    tag("item/gems", *[f"#c:gems/{ore.id}" for ore in CRYSTALS], namespace="c")

    for kind in TOOLS:
        tag(f"item/{kind}s", *[f"{MOD}{ore.id}_{kind}" for ore in METALS])
    for piece, slot in SLOTS.items():
        tag(f"item/{slot}", *[f"{MOD}{ore.id}_{focus}_{piece}" for ore in ORES for focus in CORES])
    for kind in WEAPONS:
        tag(f"item/weapon/{kind}", *[f"{MOD}{ore.id}_{kind}" for ore in METALS], namespace="minesla")
    tag("item/weapons", *[f"#{MOD}weapon/{kind}" for kind in WEAPONS], namespace="minesla")
    skills = {name: list(items) for name, items in VANILLA_SKILLS.items()}
    for kind, skill in SKILL_OF.items():
        skills.setdefault(skill, []).append(f"#{MOD}weapon/{kind}")
    for skill, items in skills.items():
        tag(f"item/skill/{skill}", *items, namespace="minesla")
    tag("item/one_handed", "#minecraft:swords", "#minecraft:axes", *[f"#{MOD}weapon/{kind}" for kind in ONE_HANDED],
        namespace="minesla")
    # "sword" traz Repulsão, Pilhagem e Alcance; "sharp_weapon", Afiação e semelhantes.
    for enchantable in ("sword", "sharp_weapon", "weapon", "fire_aspect", "durability", "vanishing"):
        tag(f"item/enchantable/{enchantable}", f"#{MOD}weapons")
    tag("damage_type/no_knockback", MOD + "spell")
    write({"message_id": "minesla.spell", "scaling": "never", "exhaustion": 0.1}, "minesla/damage_type/spell.json")


# Textos

ARCANE_PT = {"helmet": "Arcano", "chestplate": "Arcano", "leggings": "Arcanas", "boots": "Arcanas"}
SPELLS = {
    "fireball": ("Bola de Fogo", "Explode, queima e abre um buraco.", "Fireball", "Explodes, burns and blows a hole."),
    "flame_step": ("Passo Flamejante", "Avança deixando um rastro de fogo.", "Flame Step", "Dash forward, leaving a trail of fire."),
    "flame_wall": ("Muralha de Chamas", "Uma parede de fogo por 8 s.", "Flame Wall", "A wall of fire for 8 s."),
    "igneous_lance": ("Lança Ígnea", "Atravessa os inimigos e explode na parede.", "Igneous Lance", "Pierces enemies and explodes on walls."),
    "eruption": ("Erupção", "O chão explode três vezes sob o alvo.", "Eruption", "The ground bursts three times under the target."),
    "meteor": ("Meteoro", "Uma rocha em chamas cai do céu.", "Meteor", "A burning rock falls from the sky."),
    "ice_shards": ("Estilhaço", "Três lascas que deixam o alvo lento.", "Ice Shards", "Three shards that slow the target."),
    "frozen_ground": ("Chão Congelado", "Congela a água e prende quem pisar.", "Frozen Ground", "Freezes water and slows whoever steps in."),
    "glacial_shield": ("Escudo Glacial", "Absorve dano e congela quem bater em você.", "Glacial Shield", "Absorbs damage and freezes attackers."),
    "ice_prison": ("Prisão de Gelo", "Prende o alvo por 3 s e estilhaça.", "Ice Prison", "Traps the target for 3 s, then shatters."),
    "blizzard": ("Nevasca", "Tempestade de neve que fere e congela.", "Blizzard", "A snowstorm that hurts and freezes."),
    "avalanche": ("Avalanche", "Neve e gelo atropelam tudo à frente.", "Avalanche", "Snow and ice run over everything ahead."),
    "spark": ("Faísca", "Raio rápido e barato.", "Spark", "A quick, cheap bolt."),
    "thunder_dash": ("Investida Trovejante", "Avança ferindo quem estiver no caminho.", "Thunder Dash", "Dash, hurting everyone in the way."),
    "chain_lightning": ("Corrente de Raios", "Salta entre até 6 inimigos.", "Chain Lightning", "Jumps between up to 6 enemies."),
    "static_field": ("Campo Estático", "Dá choques em quem entrar na área.", "Static Field", "Shocks whoever enters the area."),
    "storm": ("Tempestade", "Raios caem na área por 8 s.", "Storm", "Lightning strikes the area for 8 s."),
    "judgment": ("Julgamento", "Um raio gigante depois de uma breve carga.", "Judgment", "A giant bolt after a short charge."),
    "void_orb": ("Esfera do Vazio", "Lenta, mas arranca blocos e puxa inimigos.", "Void Orb", "Slow, but rips out blocks and pulls enemies."),
    "teleport": ("Teleporte", "Leva você até 16 blocos à frente.", "Teleport", "Takes you up to 16 blocks ahead."),
    "pull": ("Atração", "Puxa os inimigos à frente até você.", "Pull", "Drags enemies ahead to you."),
    "life_drain": ("Drenar Vida", "Feixe que fere e cura você.", "Life Drain", "A beam that hurts and heals you."),
    "rift": ("Fenda", "Rasgo no chão que puxa e fere.", "Rift", "A tear that pulls and hurts."),
    "black_hole": ("Buraco Negro", "Suga inimigos e blocos e depois explode.", "Black Hole", "Swallows enemies and blocks, then explodes."),
}
SKILLS = {
    "backstab": ("Golpe das Sombras", "Aparece nas costas do alvo e acerta um crítico.", "Shadow Strike", "Appears behind the target for a critical hit."),
    "blade_rush": ("Corte Relâmpago", "Atravessa os inimigos cortando todos.", "Blade Rush", "Dashes through enemies, cutting them all."),
    "fissure": ("Racha-Chão", "Racha o chão em linha reta.", "Fissure", "Splits the ground in a straight line."),
    "quake": ("Terremoto", "Impacto enorme que quebra blocos e atordoa.", "Quake", "A huge impact that breaks blocks and stuns."),
    "sword_wave": ("Onda Cortante", "Golpe carregado que lança uma onda de energia.", "Sword Wave", "A charged blow that launches an energy wave."),
    "impale": ("Empalar", "Corre com a lança, arrasta e arremessa.", "Impale", "Charges with the spear, dragging and throwing."),
    "reap": ("Colheita", "Puxa os inimigos, corta e recupera vida.", "Reap", "Pulls enemies in, cuts and restores health."),
}
OTHER = {
    "item.minesla.war_core": ("Núcleo de Guerra", "War Core"),
    "item.minesla.arcane_core": ("Núcleo Arcano", "Arcane Core"),
    "key.minesla.spell_wheel": ("Roda de magias (segurar)", "Spell wheel (hold)"),
    "gui.minesla.spell.info": ("%s de mana, recarga de %s s", "%s mana, %s s cooldown"),
    "tooltip.minesla.set": ("Conjunto completo:", "Full set:"),
    "tooltip.minesla.staff.power": ("Poder das magias: %s%%", "Spell power: %s%%"),
    "tooltip.minesla.spell.cost": (" (%s de mana)", " (%s mana)"),
    "attribute.minesla.mana_regen": ("Regeneração de mana", "Mana Regeneration"),
    "effect.minesla.glacial_shield": ("Escudo Glacial", "Glacial Shield"),
    "stat.minesla.magic.desc": ("Aumenta a mana e o poder das magias dos cajados.", "Increases mana and the power of staff spells."),
    "gamerule.mineslaSkillsBreakBlocks": ("Habilidades e magias quebram blocos", "Skills and spells break blocks"),
    "death.attack.minesla.spell": ("%1$s foi morto por magia", "%1$s was killed by magic"),
    "death.attack.minesla.spell.player": ("%1$s foi morto pela magia de %2$s", "%1$s was killed by %2$s's magic"),
    "death.attack.minesla.spell.item": ("%1$s foi morto pela magia de %2$s com %3$s", "%1$s was killed by %2$s's magic using %3$s"),
}


def lang():
    text = dict(OTHER)
    for ore in ORES:
        text[f"block.minesla.{ore.id}_ore"] = (f"Minério de {ore.pt}", f"{ore.en} Ore")
        if ore in OVERWORLD:
            text[f"block.minesla.deepslate_{ore.id}_ore"] = (f"Minério de {ore.pt} em ardósia-abissal", f"Deepslate {ore.en} Ore")
        if ore.metal:
            text[f"item.minesla.{ore.item}"] = (f"Barra de {ore.pt}", f"{ore.en} Ingot")
            text[f"item.minesla.{ore.drop}"] = (f"{ore.pt} em estado bruto", f"Raw {ore.en}")
            for kind, (pt, en) in {**WEAPONS, **TOOLS}.items():
                text[f"item.minesla.{ore.id}_{kind}"] = (f"{pt} de {ore.pt}", f"{ore.en} {en}")
        else:
            text[f"item.minesla.{ore.item}"] = (ore.pt, ore.en)
        for piece, (pt, en) in PIECES.items():
            text[f"item.minesla.{ore.id}_war_{piece}"] = (f"{pt} de Guerra de {ore.pt}", f"{ore.en} War {en}")
            text[f"item.minesla.{ore.id}_arcane_{piece}"] = (f"{pt} {ARCANE_PT[piece]} de {ore.pt}", f"{ore.en} Arcane {en}")
    for school in SCHOOLS:
        text[f"school.minesla.{school.id}"] = (school.pt, school.en)
        for tier, pt, en in STAFF_TIERS:
            text[f"item.minesla.{tier}_{school.id}_staff"] = (f"Cajado de {school.pt} do {pt}", f"{en}'s {school.en} Staff")
    for prefix, table in (("spell", SPELLS), ("skill", SKILLS)):
        for name, (pt, pt_desc, en, en_desc) in table.items():
            text[f"{prefix}.minesla.{name}"] = (pt, en)
            text[f"{prefix}.minesla.{name}.desc"] = (pt_desc, en_desc)
    for index, language in enumerate(("pt_br", "en_us")):
        path = ASSETS / f"lang/{language}.json"
        values = json.loads(path.read_text(encoding="utf-8"))
        values.update({key: value[index] for key, value in text.items()})
        path.write_text(json.dumps(values, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    shutil.rmtree(DATA / "minesla/advancement/recipes", ignore_errors=True)
    recipes()
    loot()
    worldgen()
    tags()
    lang()
