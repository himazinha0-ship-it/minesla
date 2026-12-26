#!/usr/bin/env python3
"""Gera ícones, modelos e textos dos 50 artefatos. Uso: python3 tools/artefatos.py (requer Pillow).

Um artefato é a forma do lugar (broche, anel...) nas cores do conjunto, com o símbolo do conjunto. Os números dos bônus
ficam em ArtifactSet e SetPowers; mudou lá, mude o texto aqui.
"""
import json
import math

from PIL import Image, ImageDraw

from modelagem import ASSETS, save_image, save_json

SIZE = 32
OUTLINE = (20, 14, 28, 255)

# id: (nome com artigo, inglês, metal escuro, metal, metal claro, cor da gema, luz da gema, 2 peças, 4 peças, inglês 2, inglês 4)
SETS = {
    "dusk": ("do Crepúsculo", "Dusk", "#3a2038", "#8a4a62", "#e8a0a0", "#ff7a3c", "#ffe0a0",
             "+15% de dano.", "+10% de chance de crítico e +20% de dano crítico.",
             "+15% damage.", "+10% critical chance and +20% critical damage."),
    "storm": ("da Tempestade", "Storm", "#20304a", "#5a7898", "#c4dcf0", "#f8d038", "#ffffc8",
              "+12% de velocidade de ataque.", "+15% de dano. Um crítico dá +25% de velocidade de ataque por 5 s.",
              "+12% attack speed.", "+15% damage. A critical hit gives +25% attack speed for 5 s."),
    "mountain": ("da Montanha", "Mountain", "#2e2a28", "#76706a", "#c8c0b4", "#58b868", "#c8f8b8",
                 "+20% de vida máxima.", "+20% de vida máxima. Com menos da metade da vida, você causa +35% de dano.",
                 "+20% max health.", "+20% max health. Below half health, you deal +35% damage."),
    "blood_pact": ("do Pacto de Sangue", "Blood Pact", "#240c14", "#5c2030", "#b05864", "#e01838", "#ff98a0",
                   "+18% de dano crítico.", "+15% de dano. Uma vez por segundo, um acerto cura 5% do dano causado, até 2 corações.",
                   "+18% critical damage.", "+15% damage. Once per second, a hit heals 5% of the damage dealt, up to 2 hearts."),
    "hunter": ("do Caçador", "Hunter", "#2c2010", "#7a5a30", "#d0a868", "#38a090", "#b0fff0",
               "+8% de chance de crítico.", "+40% de dano contra quem está com mais de 70% da vida.",
               "+8% critical chance.", "+40% damage against targets above 70% health."),
    "oracle": ("do Oráculo", "Oracle", "#4a3a14", "#c09838", "#fff0a8", "#5890f8", "#d8ecff",
               "+15% de dano mágico.", "+15% de dano mágico. Um crítico com magia devolve 12 de mana, até 2 vezes por segundo.",
               "+15% spell damage.", "+15% spell damage. A critical spell gives back 12 mana, up to twice per second."),
    "tide": ("da Maré", "Tide", "#0e2c3c", "#2c7890", "#a0e8e8", "#2858d8", "#a8d0ff",
             "+25% de mana máxima.", "+1% de dano mágico para cada 20 de mana máxima, até +35%.",
             "+25% max mana.", "+1% spell damage for every 20 max mana, up to +35%."),
    "ember": ("da Brasa", "Ember", "#1c1616", "#4c3c38", "#a08070", "#ff5010", "#ffd860",
              "+18% de dano crítico.", "Um crítico põe fogo no alvo por 4 s, e quem está em chamas leva +30% do seu dano.",
              "+18% critical damage.", "A critical hit burns the target for 4 s, and burning targets take +30% of your damage."),
    "sacred_grove": ("do Bosque Sagrado", "Sacred Grove", "#2a2412", "#6c5c2c", "#c0b068", "#70d048", "#f0ffb0",
                     "+30% de regeneração de mana.", "+15% de vida máxima, e você recupera 2% dela a cada 2 s.",
                     "+30% mana regeneration.", "+15% max health, and you recover 2% of it every 2 s."),
    "void_echo": ("do Eco do Vazio", "Void Echo", "#14081e", "#3c2458", "#8c68b8", "#c040f8", "#f8d0ff",
                  "+25% de energia máxima.", "Usar uma habilidade ou magia dá +25% de dano por 6 s.",
                  "+25% max energy.", "Using a skill or spell gives +25% damage for 6 s."),
}
SLOTS = {"brooch": ("Broche", "Brooch"), "ring": ("Anel", "Ring"), "amulet": ("Amuleto", "Amulet"),
         "bracelet": ("Bracelete", "Bracelet"), "relic": ("Relíquia", "Relic")}
SET_NAMES = {"dusk": "Crepúsculo", "storm": "Tempestade", "mountain": "Montanha", "blood_pact": "Pacto de Sangue", "hunter": "Caçador",
             "oracle": "Oráculo", "tide": "Maré", "ember": "Brasa", "sacred_grove": "Bosque Sagrado", "void_echo": "Eco do Vazio"}
TEXT = {
    "gui.minesla.decimal": (",", "."),
    "gui.minesla.artifacts": ("Artefatos", "Artifacts"),
    "gui.minesla.artifacts.feed": ("Usar artefatos", "Use artifacts"),
    "gui.minesla.artifacts.spend_xp": ("Usar seu XP", "Use your XP"),
    "gui.minesla.artifacts.tray": ("Artefatos para gastar", "Artifacts to use up"),
    "gui.minesla.artifacts.gain": ("%1$s / %2$s XP (+%3$s)", "%1$s / %2$s XP (+%3$s)"),
    "gui.minesla.artifacts.my_xp": ("Você tem %s de XP do jogo", "You have %s vanilla XP"),
    "gui.minesla.artifacts.no_set": ("2 ou 4 do mesmo conjunto dão bônus", "2 or 4 of the same set give bonuses"),
    "gui.minesla.artifacts.empty": ("Coloque um artefato aqui e clique no nome dele para melhorar. Eles vêm dos baús das dungeons de missão da guilda.",
                                    "Place an artifact here and click its name to improve it. They come from the chests of guild mission dungeons."),
    "gui.minesla.artifacts.next_step": ("No nível %s, um substatus cresce", "At level %s, a substat grows"),
    "gui.minesla.artifacts.max": ("Nível máximo", "Maximum level"),
    "gui.minesla.crit_chance": ("Crítico: %s%%", "Critical: %s%%"),
    "gui.minesla.crit_damage": ("Dano crítico: +%s%%", "Critical damage: +%s%%"),
    "gui.minesla.crit.desc": ("Cada acerto de arma, habilidade, magia ou flecha pode ser crítico. Pular não conta. Só artefatos aumentam a chance e o dano.",
                              "Every weapon, skill, spell or arrow hit can be critical. Jumping does not count. Only artifacts raise the chance and damage."),
    "tooltip.minesla.artifact.unrolled": ("Os status são sorteados quando ele entra no inventário.", "Its stats are rolled when it enters the inventory."),
    "tooltip.minesla.artifact.level": ("%1$s, nível %2$s de %3$s", "%1$s, level %2$s of %3$s"),
    "tooltip.minesla.artifact.set": ("Conjunto %1$s (%2$s/4)", "%1$s set (%2$s/4)"),
    "tooltip.minesla.artifact.bonus": ("%1$s peças: %2$s", "%1$s pieces: %2$s"),
    "itemGroup.minesla.artifacts": ("Minesla: artefatos", "Minesla: Artifacts"),
    "attribute.minesla.crit_chance": ("Chance de crítico", "Critical Chance"),
    "attribute.minesla.crit_damage": ("Dano crítico", "Critical Damage"),
    "artifact_quality.minesla.common": ("Comum", "Common"),
    "artifact_quality.minesla.rare": ("Raro", "Rare"),
    "artifact_quality.minesla.epic": ("Épico", "Epic"),
    "artifact_quality.minesla.legendary": ("Lendário", "Legendary"),
    "artifact_stat.minesla.hearts": ("+%s corações", "+%s hearts"),
    "artifact_stat.minesla.damage": ("+%s de dano", "+%s damage"),
    "artifact_stat.minesla.mana": ("+%s de mana", "+%s mana"),
    "artifact_stat.minesla.energy": ("+%s de energia", "+%s energy"),
    "artifact_stat.minesla.health_percent": ("+%s%% de vida", "+%s%% health"),
    "artifact_stat.minesla.damage_percent": ("+%s%% de dano", "+%s%% damage"),
    "artifact_stat.minesla.spell_percent": ("+%s%% de dano mágico", "+%s%% spell damage"),
    "artifact_stat.minesla.mana_percent": ("+%s%% de mana", "+%s%% mana"),
    "artifact_stat.minesla.energy_percent": ("+%s%% de energia", "+%s%% energy"),
    "artifact_stat.minesla.mana_regen": ("+%s%% de regeneração de mana", "+%s%% mana regeneration"),
    "artifact_stat.minesla.attack_speed": ("+%s%% de vel. de ataque", "+%s%% attack speed"),
    "artifact_stat.minesla.crit_chance": ("+%s%% de chance de crítico", "+%s%% critical chance"),
    "artifact_stat.minesla.crit_damage": ("+%s%% de dano crítico", "+%s%% critical damage"),
}


def symbol(draw, name, x, y, r, color):
    """O símbolo do conjunto, com centro em (x, y) e raio r."""
    def p(*points):
        return [(x + a * r, y + b * r) for a, b in points]
    if name == "dusk":  # sol se pondo
        draw.pieslice([x - r, y - r * 0.8, x + r, y + r * 1.2], 180, 360, fill=color)
        draw.line(p((-1, 0.7), (1, 0.7)), fill=color)
    elif name == "storm":
        draw.polygon(p((0.3, -1), (-0.8, 0.2), (-0.1, 0.2), (-0.4, 1), (0.8, -0.3), (0.1, -0.3)), fill=color)
    elif name == "mountain":
        draw.polygon(p((-1, 0.8), (-0.2, -0.9), (0.2, -0.2), (0.5, -0.5), (1, 0.8)), fill=color)
    elif name == "blood_pact":  # gota
        draw.polygon(p((0, -1), (0.65, 0.2), (-0.65, 0.2)), fill=color)
        draw.ellipse([x - r * 0.65, y - r * 0.3, x + r * 0.65, y + r], fill=color)
    elif name == "hunter":  # três garras
        for dx in (-0.65, 0, 0.65):
            draw.line(p((dx + 0.3, -0.9), (dx - 0.3, 0.9)), fill=color)
    elif name == "oracle":  # olho
        draw.polygon(p((-1, 0), (0, -0.75), (1, 0), (0, 0.75)), outline=color)
        draw.rectangle([x - 0.5, y - 0.5, x + 0.5, y + 0.5], fill=color)
    elif name == "tide":  # duas ondas
        for dy in (-0.4, 0.5):
            draw.line(p((-1, dy + 0.3), (-0.5, dy - 0.3), (0, dy + 0.3), (0.5, dy - 0.3), (1, dy + 0.3)), fill=color)
    elif name == "ember":  # chama
        draw.polygon(p((0.1, -1), (0.75, 0.2), (0.5, 0.9), (-0.5, 0.9), (-0.75, 0.1), (-0.3, -0.2)), fill=color)
    elif name == "sacred_grove":  # folha
        draw.polygon(p((0.9, -0.9), (0.7, 0.4), (-0.2, 0.8), (-0.6, 0.2), (-0.2, -0.6)), fill=color)
        draw.line(p((-0.9, 0.95), (0, 0)), fill=color)
    else:  # anéis quebrados do vazio
        draw.arc([x - r, y - r, x + r, y + r], 30, 300, fill=color)
        draw.point((x, y), fill=color)


def gem(draw, x, y, r, colors, sides):
    dark, _, _, color, light = colors
    points = [(x + math.sin(i * math.tau / sides) * r, y - math.cos(i * math.tau / sides) * r) for i in range(sides)]
    draw.polygon(points, fill=color, outline=dark)


def icon(name, slot, colors):
    image = Image.new("RGBA", (SIZE, SIZE))
    draw = ImageDraw.Draw(image)
    dark, metal, bright, color, light = colors
    if slot == "brooch":
        for i in range(8):  # pétalas de metal em volta da gema
            a = i * math.tau / 8
            px, py = 16 + math.cos(a) * 10, 16 + math.sin(a) * 10
            r = 3.6 if i % 2 == 0 else 2.6
            draw.ellipse([px - r, py - r, px + r, py + r], fill=metal if i % 2 else bright)
        draw.ellipse([6, 6, 26, 26], fill=metal, outline=dark)
        draw.arc([7, 7, 25, 25], 180, 290, fill=bright)
        draw.ellipse([9, 9, 23, 23], fill=color, outline=dark)
        symbol(draw, name, 16, 16, 4.6, light)
    elif slot == "ring":
        draw.ellipse([6, 11, 26, 30], fill=metal)
        draw.arc([6, 11, 26, 30], 100, 230, fill=bright, width=2)
        draw.arc([6, 11, 26, 30], 0, 90, fill=dark, width=1)
        draw.ellipse([10, 15, 22, 26], fill=(0, 0, 0, 0))
        draw.polygon([(9, 13), (23, 13), (20, 18), (12, 18)], fill=dark)
        gem(draw, 16, 8.5, 7.5, colors, 6)
        symbol(draw, name, 16, 8.5, 3.6, light)
    elif slot == "amulet":
        draw.line([(4, 1), (7, 8), (16, 13), (25, 8), (28, 1)], fill=metal, width=2)
        for x, y in ((4, 2), (7, 8), (11, 11), (21, 11), (25, 8), (28, 2)):
            draw.point((x, y), fill=bright)
        draw.polygon([(16, 9), (26, 18), (16, 31), (6, 18)], fill=metal, outline=dark)
        draw.line([(16, 10), (7, 18)], fill=bright)
        draw.polygon([(16, 12), (23, 18), (16, 27), (9, 18)], fill=color)
        symbol(draw, name, 16, 18.5, 4, light)
    elif slot == "bracelet":
        draw.ellipse([1, 7, 31, 27], fill=metal)
        draw.arc([1, 7, 31, 27], 170, 300, fill=bright, width=1)
        draw.ellipse([5, 9, 27, 19], fill=(0, 0, 0, 0))
        draw.arc([4, 8, 28, 20], 0, 180, fill=dark)
        for x, y in ((5, 21), (26, 21)):
            draw.rectangle([x, y, x + 1, y + 1], fill=color)
        draw.rectangle([10, 16, 22, 28], fill=dark)
        draw.rectangle([11, 17, 21, 27], fill=color)
        symbol(draw, name, 16, 22, 4, light)
    else:
        # um pequeno relicário: base, colunas e o símbolo aceso dentro
        draw.polygon([(16, 1), (27, 9), (5, 9)], fill=metal, outline=dark)
        draw.line([(16, 2), (7, 8)], fill=bright)
        draw.rectangle([8, 10, 24, 25], fill=dark)
        draw.rectangle([11, 10, 21, 25], fill=color)
        for x in (7, 22):
            draw.rectangle([x, 10, x + 3, 25], fill=metal)
            draw.line([(x, 10), (x, 25)], fill=bright)
        draw.rectangle([4, 26, 28, 30], fill=metal, outline=dark)
        draw.line([(5, 27), (27, 27)], fill=bright)
        symbol(draw, name, 16, 17.5, 4.4, light)
    return outlined(image)


def outlined(image):
    result = image.copy()
    for y in range(SIZE):
        for x in range(SIZE):
            if image.getpixel((x, y))[3] == 0 and any(
                    0 <= x + dx < SIZE and 0 <= y + dy < SIZE and image.getpixel((x + dx, y + dy))[3]
                    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                result.putpixel((x, y), OUTLINE)
    return result


def lang():
    text = dict(TEXT)
    for slot, names in SLOTS.items():
        text[f"artifact_slot.minesla.{slot}"] = names
    for name, (pt, en, *_, two, four, two_en, four_en) in SETS.items():
        text[f"artifact_set.minesla.{name}"] = (SET_NAMES[name], en)
        text[f"artifact_set.minesla.{name}.2"] = (two, two_en)
        text[f"artifact_set.minesla.{name}.4"] = (four, four_en)
        for slot, (slot_pt, slot_en) in SLOTS.items():
            text[f"item.minesla.{name}_{slot}"] = (f"{slot_pt} {pt}", f"{en} {slot_en}")
    for index, language in enumerate(("pt_br", "en_us")):
        path = ASSETS / f"lang/{language}.json"
        values = json.loads(path.read_text(encoding="utf-8"))
        # Texto sem argumentos passa direto pelo tradutor, então "%" sozinho precisa ser dobrado.
        values.update({key: value[index].replace("%", "%%") if key.startswith("artifact_set.") else value[index] for key, value in text.items()})
        path.write_text(json.dumps(values, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    for set_name, row in SETS.items():
        for slot_name in SLOTS:
            path = f"{set_name}_{slot_name}"
            save_image(icon(set_name, slot_name, row[2:7]), f"textures/item/artifact/{path}.png")
            save_json({"parent": "minecraft:item/generated", "textures": {"layer0": f"minesla:item/artifact/{path}"}}, f"models/item/{path}.json")
    lang()
