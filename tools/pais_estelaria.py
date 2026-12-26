"""Estelária: o que as lojas vendem só lá, os preços locais, as missões da guilda e as falas. ``gerar_reinos.py`` lê tudo."""

MOD, MC = "minesla:", "minecraft:"
SELLS = {
    "weapons": [(MOD + "eclipse_scythe", 1, 580, 1), (MOD + "astral_rapier", 1, 450, 1)],
    "armor": [(MOD + f"estelaria_guard_{piece}", 1, price, 1) for piece, price in (("helmet", 260), ("chestplate", 420), ("leggings", 360), ("boots", 240))],
    "food": [(MOD + "star_fruit", 1, 9, 16), (MOD + "nectar", 1, 8, 16)],
    "bakery": [(MOD + "moon_cake", 1, 9, 16)],
    # O bafo vem dos ossos do dragão da praça: pouco por dia, para todos.
    "potions": [("dragon_breath", 1, 120, 3)],
    "magic": [(MOD + "apprentice_void_staff", 1, 180, 1), ("ender_eye", 1, 40, 4), ("shulker_shell", 1, 160, 2)],
    "building": [("end_stone_bricks", 32, 10, 32), ("purpur_block", 32, 12, 32), ("quartz_bricks", 16, 14, 32), ("end_rod", 4, 12, 16), ("pearlescent_froglight", 4, 20, 8)],
    "farm": [("chorus_flower", 1, 10, 8), ("chorus_fruit", 8, 10, 16)],
    "travel": [("elytra", 1, 3200, 1), ("firework_rocket", 8, 24, 8), ("wind_charge", 8, 26, 8), ("ender_chest", 1, 160, 1)],
}
BUYS = {"building": [("end_stone", 64, 6, 16), ("obsidian", 4, 8, 16)], "farm": [("chorus_fruit", 16, 5, 24), ("popped_chorus_fruit", 8, 4, 24)],
        "hunter": [("phantom_membrane", 2, 8, 16)], "magic": [("shulker_shell", 1, 45, 8)]}
LOCAL = {"ender_pearl": -20, MOD + "mana_crystal": -20, "amethyst_shard": -15, "experience_bottle": -20, "lapis_lazuli": -15, "book": -10, "wheat": 30, "bread": 30, "cooked_beef": 25,
         "coal": 25, "iron_ingot": 25, "leather": 20, "torch": 15, "quartz": 15, "sand": 20}

HUNTER, WHALE = MOD + "eclipse_hunter", MOD + "star_whale"
QUESTS = {
    "chorus": (dict(rank="F", type="deliver", target=MC + "chorus_fruit", count=16), "Fruta que foge", "The fruit that flees",
               "Colha %1$s frutas do coro nas ilhas de fora. Não prove antes de contar.", "Pick %1$s chorus fruit on the outer islands. Don't taste them before counting."),
    "endermen": (dict(rank="F", type="hunt", target=MC + "enderman", count=5), "Não olhe de volta", "Don't look back",
                 "Vença %1$s endermen. Eles levam pedaços da ponte para passear.", "Defeat %1$s endermen. They take pieces of the bridge for walks."),
    "parcel_shop": (dict(rank="E", type="parcel", place="shop"), "Pacote sem peso", "The weightless parcel",
                    "Leve um pacote a um lojista da cidade. Se ele flutuar, puxe. A direção está no diário.", "Take a parcel to a shopkeeper in the city. If it floats, pull. The quest log shows the way."),
    "cakes": (dict(rank="E", type="deliver", target=MOD + "moon_cake", count=3), "Festa da lua que falta", "Feast of the missing moon",
              "Prepare e entregue %1$s Bolos Lunares. Daqui não se vê a lua, então ela vem à mesa.", "Make and turn in %1$s Moon Cakes. The moon can't be seen from here, so it comes to the table."),
    "nectar": (dict(rank="E", type="deliver", target=MOD + "nectar", count=4), "Um gole de silêncio", "A sip of silence",
               "Os astrônomos pedem %1$s Néctares para a noite inteira.", "The astronomers ask for %1$s Nectars to last the whole night."),
    "shulkers": (dict(rank="D", type="hunt", target=MC + "shulker", count=6), "Caixas que mordem", "Boxes that bite",
                 "Vença %1$s shulkers nas cidades abandonadas das ilhas de fora.", "Defeat %1$s shulkers in the abandoned cities of the outer islands."),
    "hunters": (dict(rank="D", type="hunt", target=HUNTER, count=4), "Sombra sem corpo", "A shadow with no body",
                "Vença %1$s Caçadores do Eclipse.", "Defeat %1$s Eclipse Hunters."),
    "letter": (dict(rank="C", type="parcel", place="abroad"), "Carta que caiu do céu", "A letter fallen from the sky",
               "Leve uma carta à guilda de %2$s, no mundo de baixo.", "Take a letter to the guild of %2$s, in the world below."),
    "whale": (dict(rank="B", type="hunt", target=WHALE, count=1), "O canto que não para", "The song that won't stop",
              "Uma Baleia Estelar perdeu o caminho e derruba ilhas. Vença-a com respeito.", "A Star Whale lost its way and is breaking islands. Defeat it with respect."),
}

TALK = {
    "any": [("Aqui em cima não há em cima.", "Up here, there is no up."), ("O dragão? É aquele na praça. Costumava falar mais.", "The dragon? It's the one in the square. It used to say more."),
            ("Não conte as estrelas. Elas contam de volta.", "Don't count the stars. They count back."),
            ("O rei Orin respondeu à minha pergunta. Agora tenho três.", "King Orin answered my question. Now I have three."),
            ("Caiu alguma coisa sua da ponte? Então agora é de ninguém.", "Dropped something off the bridge? Then it's nobody's now."),
            ("Dois reinos falaram bem de você. É raro que dois reinos concordem.", "Two kingdoms spoke well of you. Two kingdoms rarely agree."),
            ("O silêncio daqui tem eco. Escute.", "The silence here has an echo. Listen."), ("As medusas são mansas. Só não pergunte a elas o caminho.", "The jellyfish are gentle. Just don't ask them for directions.")],
    "night": [("É sempre noite. Nós é que mudamos de ideia.", "It is always night. We just change our minds."), ("O relógio diz que é tarde. O céu não opina.", "The clock says it's late. The sky has no opinion."),
              ("Durma pouco. Os sonhos daqui são longos.", "Sleep little. Dreams run long here."), ("Hora boa para ouvir as baleias.", "A good hour to hear the whales.")],
    "guard": [("Você passou pelo portão. O portão se lembra.", "You passed the gate. The gate remembers."), ("Quem pula o muro cai para sempre. Ou até nós chegarmos.", "Whoever jumps the wall falls forever. Or until we arrive."),
              ("Meu avô estava aqui quando o dragão caiu. Ele fechou os olhos.", "My grandfather was here when the dragon fell. He closed his eyes."), ("Vigio o nada. Nunca vigiei tanto.", "I watch over nothing. I've never watched so much.")],
    "smith": [("Metal de estrela esfria antes de esquentar.", "Star metal cools before it heats."), ("O florete já estava dentro da barra. Eu só abri.", "The rapier was already inside the ingot. I just opened it."),
              ("Bato o martelo e escuto o som amanhã.", "I swing the hammer and hear it tomorrow."), ("Cindária faz forte. Nós fazemos leve.", "Cindaria makes it strong. We make it light.")],
    "farmer": [("O coro cresce para onde ninguém olha.", "Chorus grows where no one is looking."), ("Plantei uma fruta. Ela se mudou.", "I planted a fruit. It moved away."),
               ("Sem chuva, sem praga, sem sol. Reclamo de quê?", "No rain, no pests, no sun. What would I complain about?"), ("Regue com néctar. Um gole para ela, um para mim.", "Water it with nectar. One sip for it, one for me.")],
    "miner": [("Cavei demais e achei o céu do outro lado.", "I dug too far and found sky on the other side."), ("Não deixe a picareta cair. É longa a espera.", "Don't drop your pickaxe. It's a long wait."),
              ("Astralita brilha quando você desiste dela.", "Astralite shines when you give up on it."), ("Pedra do End não tem idade. Perguntei.", "End stone has no age. I asked.")],
    "mage": [("Encantar é convencer a espada de que ela já era assim.", "Enchanting is convincing the sword it was always like that."), ("Toda resposta é uma pergunta cansada.", "Every answer is a tired question."),
             ("Vi o seu amanhã. Leve um casaco.", "I saw your tomorrow. Bring a coat."), ("Estrelas são letras. Falta o ponto final.", "Stars are letters. The full stop is missing.")],
    "hunter": [("O Caçador do Eclipse some antes de atacar. Olhe onde ele não está.", "The Eclipse Hunter vanishes before it strikes. Look where it isn't."), ("Se a baleia canta, não atire. Ela só está de passagem.", "If the whale sings, don't shoot. It's only passing by."),
               ("Planar é cair com educação.", "Gliding is falling politely."), ("Sigo rastros no vazio. Ninguém os apaga.", "I follow tracks in the void. No one erases them.")],
    "noble": [("Minha família veio com a primeira estrela. A segunda chegou atrasada.", "My family came with the first star. The second was late."), ("O jantar é à meia-noite. Ou seja, já.", "Dinner is at midnight. That is, now."),
              ("Nunca vi o chão do mundo de baixo. Dizem que é sujo.", "I've never seen the ground of the world below. They say it's dirty."), ("O rei me elogiou. Levarei anos para entender.", "The king complimented me. It will take me years to understand.")],
}
