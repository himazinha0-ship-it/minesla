"""As doze dungeons que só existem em missões da guilda: nomes, armas, saques, missões e avisos.

``gerar_dados.py`` lê os nomes e os saques; ``gerar_reinos.py``, as missões e os avisos. Texto é sempre (português, inglês).
Os modelos dos bosses e das armas ficam em ``chefes_missao.py``.
"""

MOD = "minesla:"
RANKS = "EDCBAS"

# dungeon: (rank, nome, boss, nome do boss, arma, habilidade da arma, nome da arma, frase da arma)
DUNGEONS = {
    "rusted_mine": ("E", ("Mina Enferrujada", "Rusted Mine"), "rusted_foreman", ("Capataz Enferrujado", "Rusted Foreman"), "foremans_pick", "fissure",
                    ("Picareta do Capataz", "Foreman's Pick"), ("Ele nunca bateu o ponto da saída.", "He never clocked out.")),
    "goblin_den": ("E", ("Covil dos Goblins", "Goblin Den"), "goblin_king", ("Rei Goblin", "Goblin King"), "royal_club", "quake",
                   ("Porrete Real", "Royal Club"), ("O cetro quebrou. O porrete, não.", "The sceptre broke. The club did not.")),
    "rotten_garden": ("D", ("Jardim Apodrecido", "Rotten Garden"), "fungal_matron", ("Matrona dos Fungos", "Fungal Matron"), "spore_sickle", "reap",
                      ("Foice de Esporos", "Spore Sickle"), ("O que ela colhe volta a brotar.", "What it reaps sprouts again.")),
    "condemned_prison": ("D", ("Prisão dos Condenados", "Prison of the Condemned"), "headless_executioner", ("Carrasco Sem Cabeça", "Headless Executioner"),
                         "last_sentence", "fissure", ("Última Sentença", "Last Sentence"), ("Não cabe recurso.", "No appeals.")),
    "frozen_vault": ("C", ("Salão Congelado", "Frozen Vault"), "frost_knight", ("Cavaleiro da Geada", "Frost Knight"), "everfrost", "sword_wave",
                     ("Gelo Eterno", "Everfrost"), ("O verão passou por ela e desistiu.", "Summer walked past it and gave up.")),
    "silk_nest": ("C", ("Ninho de Seda", "Silk Nest"), "silk_weaver", ("Tecelã Rubra", "Crimson Weaver"), "widow_fang", "backstab",
                  ("Ferrão da Viúva", "Widow's Fang"), ("Sempre aos pares, como as pernas dela.", "Always in pairs, like her legs.")),
    "iron_arsenal": ("B", ("Arsenal Abandonado", "Abandoned Arsenal"), "iron_general", ("General de Ferro", "Iron General"), "warbanner", "whirlwind",
                     ("Estandarte de Guerra", "Warbanner"), ("Enquanto estiver de pé, a guerra não acabou.", "While it stands, the war is not over.")),
    "sunken_temple": ("B", ("Templo Afundado", "Sunken Temple"), "abyssal_priest", ("Sumo Sacerdote Abissal", "Abyssal High Priest"), "tide_trident", "impale",
                      ("Tridente das Marés", "Trident of Tides"), ("A maré sobe quando ele manda.", "The tide rises when it says so.")),
    "storm_citadel": ("A", ("Cidadela da Tempestade", "Storm Citadel"), "thunder_herald", ("Arauto do Trovão", "Thunder Herald"), "skybreaker", "storm_dash",
                      ("Quebra-Céu", "Skybreaker"), ("O trovão é só o eco.", "Thunder is only the echo.")),
    "crimson_manor": ("A", ("Mansão Carmesim", "Crimson Manor"), "crimson_count", ("Conde Carmesim", "Crimson Count"), "crimson_rapier", "blade_rush",
                      ("Florete Carmesim", "Crimson Rapier"), ("Um cavalheiro sempre avisa. Depois.", "A gentleman always gives warning. Afterwards.")),
    "clockwork_reliquary": ("S", ("Relicário do Tempo", "Clockwork Reliquary"), "eternal_clockmaker", ("Relojoeiro Eterno", "Eternal Clockmaker"),
                            "minute_hand", "horizon", ("Ponteiro dos Minutos", "Minute Hand"), ("Já passou da hora.", "It is past time.")),
    "eclipse_sanctum": ("S", ("Santuário do Eclipse", "Eclipse Sanctum"), "eclipse_seraph", ("Serafim do Eclipse", "Eclipse Seraph"), "eclipse_blade", "void_rift",
                        ("Lâmina do Eclipse", "Eclipse Blade"), ("Metade luz. A outra metade está com fome.", "Half light. The other half is hungry.")),
}

NAMES = {name: row[1] for name, row in DUNGEONS.items()}
BOSS_NAMES = {row[2]: row[3] for row in DUNGEONS.values()}
# O Ferrão da Viúva é um par: saem dois.
BOSS_DROPS = {row[2]: ([row[4]], row[0]) for row in DUNGEONS.values()}
PAIRS = {"widow_fang"}
SKILLS = {row[4]: row[5] for row in DUNGEONS.values()}
ONE_HANDED = ("widow_fang", "crimson_rapier")
WEAPON_TEXT = {row[4]: (row[6][0], row[7][0], row[6][1], row[7][1]) for row in DUNGEONS.values()}
# Para as missões de "vença um boss" do rank B em diante: os seis do mundo e os que são tão fortes quanto eles.
STRONG = [row[2] for row in DUNGEONS.values() if row[0] in "BAS"]

# rank: minérios que caem, quantos, e o que mais pode vir no baú do boss: (item, mínimo, máximo)
LOOT = {
    "E": (["mithril", "mana_crystal"], (3, 7), [("minecraft:iron_ingot", 6, 14), ("minecraft:gold_ingot", 4, 9), ("minecraft:diamond", 1, 3), ("minecraft:golden_apple", 1, 2)]),
    "D": (["mithril", "orichalcum", "mana_crystal"], (4, 9), [("minecraft:gold_ingot", 6, 14), ("minecraft:diamond", 2, 4), ("minecraft:emerald", 4, 10), ("minecraft:golden_apple", 1, 3)]),
    "C": (["orichalcum", "sangrite", "ember_crystal"], (4, 9), [("minecraft:diamond", 3, 6), ("minecraft:emerald", 6, 14), ("minecraft:ender_pearl", 3, 8), ("minecraft:golden_apple", 2, 3)]),
    "B": (["sangrite", "infernite", "ember_crystal"], (5, 10), [("minecraft:diamond", 4, 9), ("minecraft:blaze_rod", 4, 9), ("minecraft:golden_apple", 2, 4), ("minecraft:netherite_scrap", 1, 2)]),
    "A": (["infernite", "astralite", "star_crystal"], (6, 12), [("minecraft:diamond", 7, 14), ("minecraft:netherite_scrap", 2, 4), ("minecraft:enchanted_golden_apple", 1, 1), ("minecraft:shulker_shell", 1, 3)]),
    "S": (["astralite", "voidite", "star_crystal"], (8, 16), [("minecraft:diamond", 12, 22), ("minecraft:netherite_ingot", 1, 3), ("minecraft:enchanted_golden_apple", 1, 2), ("minecraft:totem_of_undying", 1, 1)]),
}
# Pontos de guilda e Coroas: perto do dobro de uma missão comum do mesmo rank.
PAY = {"E": (40, 220), "D": (70, 320), "C": (120, 520), "B": (200, 850), "A": (320, 1350), "S": (500, 2100)}

STORIES = {
    "rusted_mine": ("A mina fechou há quarenta anos, mas ontem o sino do turno tocou. Vá até %2$s e desligue o Capataz.",
                    "The mine closed forty years ago, but yesterday the shift bell rang. Go to %2$s and shut the Foreman down."),
    "goblin_den": ("Sumiram galinhas, panelas e um sino de igreja. O covil abriu perto de %2$s, e o Rei Goblin já está usando o sino como chapéu.",
                   "Chickens, pans and a church bell went missing. The den opened near %2$s, and the Goblin King already wears the bell as a hat."),
    "rotten_garden": ("Um jardim cresce para baixo, perto de %2$s. Quem vai podar não volta. Arranque a Matrona pela raiz.",
                      "A garden is growing downwards, near %2$s. Those sent to prune it do not return. Pull the Matron out by the root."),
    "condemned_prison": ("As celas estão cheias de novo, e ninguém prendeu ninguém. Perto de %2$s, o Carrasco procura a cabeça que perdeu.",
                         "The cells are full again, and nobody arrested anybody. Near %2$s, the Executioner is looking for the head he lost."),
    "frozen_vault": ("Um salão de gelo apareceu perto de %2$s no meio de uma noite quente. O cavaleiro lá dentro ainda guarda um rei que já derreteu.",
                     "A hall of ice appeared near %2$s in the middle of a warm night. The knight inside still guards a king who has long since melted."),
    "silk_nest": ("Encontraram a caravana perto de %2$s: inteira, embrulhada e pendurada. A Tecelã está esperando a próxima.",
                  "They found the caravan near %2$s: whole, wrapped and hanging. The Weaver is waiting for the next one."),
    "iron_arsenal": ("O arsenal de uma guerra esquecida abriu os portões perto de %2$s. O General está convocando. Recuse por nós.",
                     "The arsenal of a forgotten war opened its gates near %2$s. The General is calling to arms. Decline on our behalf."),
    "sunken_temple": ("O templo afundou há mil anos. Agora está subindo, perto de %2$s, e traz o mar junto. Cale o Sumo Sacerdote.",
                      "The temple sank a thousand years ago. Now it is rising, near %2$s, and bringing the sea along. Silence the High Priest."),
    "storm_citadel": ("Chove só em cima de um ponto, perto de %2$s, e chove para cima. O Arauto anuncia uma tempestade que não pode chegar.",
                      "It rains over a single spot, near %2$s, and it rains upwards. The Herald announces a storm that must not arrive."),
    "crimson_manor": ("O Conde convida a cidade inteira para jantar perto de %2$s. O convite não diz quem é o jantar.",
                      "The Count invites the whole city to dinner near %2$s. The invitation does not say who the dinner is."),
    "clockwork_reliquary": ("Todos os relógios de %2$s pararam no mesmo minuto. O Relojoeiro está dando corda em alguma coisa muito maior.",
                            "Every clock in %2$s stopped at the same minute. The Clockmaker is winding something far larger."),
    "eclipse_sanctum": ("Ao meio-dia, perto de %2$s, o sol piscou. O Serafim quer que da próxima vez ele não abra mais.",
                        "At noon, near %2$s, the sun blinked. The Seraph wants it never to open again."),
}

MESSAGES = {
    "message.minesla.dungeon.rises": ("O chão treme. Uma dungeon está surgindo: %s", "The ground shakes. A dungeon is rising: %s"),
    "message.minesla.dungeon.peaceful": ("No Pacífico, a dungeon da missão não aparece.", "In Peaceful, the quest dungeon does not appear."),
    "message.minesla.dungeon.collapse": ("A dungeon está desmoronando!", "The dungeon is collapsing!"),
    "message.minesla.dungeon.vanished": ("A dungeon da missão afundou de volta na terra.", "The quest dungeon sank back into the earth."),
    "message.minesla.dungeon.no_rekindle": ("Este altar se apagou para sempre.", "This altar has gone out forever."),
    "message.minesla.spoils.left": ("Ainda há saque guardado para você.", "There is still loot kept for you."),
    "message.minesla.spoils.open": ("[Abrir o saque]", "[Open the loot]"),
    "message.minesla.spoils.none": ("Não há saque guardado.", "There is no loot kept."),
    "container.minesla.spoils": ("Saque: %s", "Loot: %s"),
    "container.minesla.spoils.any": ("Saque guardado", "Kept loot"),
    "container.minesla.boss_chest": ("Baú do boss", "Boss chest"),
}


def quests():
    """(país, id, missão): valem em qualquer país."""
    for name, row in DUNGEONS.items():
        points, coins = PAY[row[0]]
        yield None, f"dungeon_{name}", dict(rank=row[0], type="dungeon", target=name, points=points, coins=coins)


def texts():
    text = dict(MESSAGES)
    for name, story in STORIES.items():
        text[f"quest.minesla.dungeon_{name}"] = NAMES[name]
        text[f"quest.minesla.dungeon_{name}.desc"] = story
    return text
