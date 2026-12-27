"""Cindária: o que as lojas vendem só lá, os preços locais, as missões da guilda e as falas. ``gerar_reinos.py`` lê tudo."""

MOD, MC = "minesla:", "minecraft:"
SELLS = {
    "weapons": [(MOD + "forge_hammer", 1, 560, 1), (MOD + "cinder_blade", 1, 430, 1)],
    "armor": [(MOD + f"cindaria_guard_{piece}", 1, price, 1) for piece, price in (("helmet", 250), ("chestplate", 410), ("leggings", 350), ("boots", 230))],
    "tools": [("lava_bucket", 1, 35, 4), ("netherite_upgrade_smithing_template", 1, 700, 1), ("magma_cream", 2, 14, 12)],
    "food": [(MOD + "ember_steak", 1, 10, 16), (MOD + "stuffed_pepper", 1, 8, 16)],
    "bakery": [(MOD + "charcoal_bread", 1, 7, 16)],
    "magic": [(MOD + "apprentice_fire_staff", 1, 180, 1)],
    "building": [("polished_blackstone_bricks", 32, 10, 32), ("nether_bricks", 32, 12, 32), ("gilded_blackstone", 4, 18, 16), ("shroomlight", 4, 14, 16), ("basalt", 32, 8, 32)],
    "farm": [("nether_wart", 4, 14, 16), ("crimson_fungus", 2, 8, 16), ("warped_fungus", 2, 8, 16), ("soul_sand", 8, 10, 16)],
    "travel": [("respawn_anchor", 1, 220, 1), ("obsidian", 4, 28, 8), ("warped_fungus_on_a_stick", 1, 30, 2)],
}
BUYS = {"building": [("blackstone", 32, 5, 16), ("netherrack", 64, 4, 16)], "tools": [("netherite_scrap", 1, 60, 4)],
        "hunter": [("magma_cream", 2, 5, 24), ("blaze_rod", 1, 7, 16)], "farm": [("crimson_fungus", 4, 4, 16), ("warped_fungus", 4, 4, 16)]}
LOCAL = {"iron_ingot": -20, "coal": -25, "nether_wart": -15, "blaze_powder": -25, "quartz": -20, "glowstone_dust": -20, "wheat": 30, "bread": 30, "carrot": 25, "potato": 25,
         "cooked_salmon": 30, "glass": 15, "leather": 15, "milk_bucket": 25, MOD + "orichalcum_ingot": -15}

QUESTS = {
    "powder": (dict(rank="F", type="deliver", target=MC + "blaze_powder", count=6), "Tempero de forja", "Forge seasoning",
               "Traga %1$s pós de blaze. Sem eles o fogo fica com preguiça.", "Bring %1$s blaze powder. Without it the fire gets lazy."),
    "cubes": (dict(rank="F", type="hunt", target=MC + "magma_cube", count=6), "Visita que pula", "Bouncing guests",
              "Vença %1$s cubos de magma. Eles entram pelos túneis e derretem as botas de todos.", "Defeat %1$s magma cubes. They come through the tunnels and melt everyone's boots."),
    "quartz": (dict(rank="E", type="deliver", target=MC + "quartz", count=32), "Areia que não derrete", "Sand that won't melt",
               "Os ferreiros pedem %1$s quartzos para os moldes.", "The smiths need %1$s quartz for their molds."),
    "parcel_shop": (dict(rank="E", type="parcel", place="shop"), "Entrega ainda quente", "Still hot",
                    "Leve um pacote a um lojista da cidade. Segure pelas pontas. A direção está no diário.", "Take a parcel to a shopkeeper in the city. Hold it by the edges. The quest log shows the way."),
    "steaks": (dict(rank="E", type="deliver", target=MOD + "ember_steak", count=4), "Marmita do turno", "Lunch for the shift",
               "Prepare e entregue %1$s Carnes na Brasa para o turno da noite.", "Make and turn in %1$s Ember Steaks for the night shift."),
    "bats": (dict(rank="D", type="hunt", target=MOD + "ash_bat", count=6), "Cinza nos olhos", "Ash in the eyes",
             "Vença %1$s Morcegos de Cinza antes que apaguem as lanternas dos túneis.", "Defeat %1$s Ash Bats before they put out the tunnel lanterns."),
    "blazes": (dict(rank="D", type="hunt", target=MC + "blaze", count=8), "Fogo sem dono", "Fire without an owner",
               "Vença %1$s blazes. Fogo que não trabalha, aqui, é ladrão de ar.", "Defeat %1$s blazes. Around here, fire that doesn't work is stealing air."),
    "skeletons": (dict(rank="C", type="hunt", target=MC + "wither_skeleton", count=10), "Ossos no carvão", "Bones in the coal",
                  "Vença %1$s esqueletos Wither nas fortalezas do Nether.", "Defeat %1$s wither skeletons in the Nether fortresses."),
    "serpent": (dict(rank="B", type="hunt", target=MOD + "lava_serpent", count=1), "Algo nada na lava", "Something swims in the lava",
                "Vença uma Serpente de Lava. Fique na margem e espere o salto.", "Defeat a Lava Serpent. Stay on the shore and wait for the leap."),
}

TALK = {
    "any": [("Mão na mureta. A lava não devolve ninguém.", "Hand on the railing. The lava doesn't give anyone back."),
            ("Se está quente, está funcionando.", "If it's hot, it's working."),
            ("Aqui ninguém pergunta de onde você veio. Perguntam o que você sabe fazer.", "Nobody here asks where you came from. They ask what you can do."),
            ("A rainha Rubra ainda bate o martelo toda manhã. É o nosso despertador.", "Queen Rubra still swings the hammer every morning. That's our alarm clock."),
            ("O céu? Já ouvi falar. Parece alto demais.", "The sky? I've heard of it. Sounds too tall."),
            ("Os portais da praça levam para casa. Se você tiver uma.", "The gates in the square lead home. If you have one."),
            ("Coma a pimenta primeiro e reclame depois.", "Eat the pepper first, complain later."),
            ("Tatu de basalto não morde. Mas não chute.", "Basalt armadillos don't bite. Don't kick them, though.")],
    "night": [("Noite? Só sei porque trocou o turno.", "Night? I only know because the shift changed."), ("A forja não dorme. Eu, quando dá.", "The forge doesn't sleep. I do, when I can."),
              ("A esta hora a lava canta mais baixo.", "At this hour the lava sings lower."), ("Taverna cheia. Deve ser noite lá em cima.", "Tavern's full. Must be night up there.")],
    "guard": [("Muralha de um lado, lava do outro. Trabalho simples.", "Wall on one side, lava on the other. Simple work."), ("Esta armadura pesa. A lava pesa mais.", "This armor is heavy. Lava is heavier."),
              ("Entrou, trabalhou, comeu. Essa é a lei daqui.", "Come in, work, eat. That's the law here."), ("Já vi serpente pular mais alto que esta mureta.", "I've seen a serpent jump higher than this railing.")],
    "smith": [("Aço se prova batendo. Gente também, mas com cuidado.", "Steel is proven by hitting it. People too, but gently."), ("Está torta? Traga aqui. Está quebrada? Traga também.", "Bent? Bring it here. Broken? Bring it too."),
              ("Três marteladas para a forma. Mil para o fio.", "Three blows for the shape. A thousand for the edge."), ("Não sopre a brasa. Ela sabe o que faz.", "Don't blow on the ember. It knows what it's doing.")],
    "farmer": [("Verruga do Nether não precisa de sol. Nem eu.", "Nether wart needs no sun. Neither do I."), ("Minha horta nunca congelou.", "My garden has never frozen."),
               ("Fungo carmesim cresce ouvindo martelo.", "Crimson fungus grows to the sound of hammers."), ("Água? Compro em garrafa, e bebo escondido.", "Water? I buy it bottled and drink it in secret.")],
    "miner": [("Netherita fica onde ninguém quer cavar. Eu cavo lá.", "Netherite sits where nobody wants to dig. That's where I dig."), ("Se a pedra pingar, corra.", "If the rock drips, run."),
              ("Quartzo de dia, dor nas costas de noite.", "Quartz by day, backache by night."), ("Cavei para cima uma vez. Só uma.", "I dug upward once. Just once.")],
    "mage": [("Fogo obedece a quem não tem pressa.", "Fire obeys the unhurried."), ("Já queimei três barbas. Uma era minha.", "I've burned three beards. One was mine."),
             ("Toda chama lembra da primeira.", "Every flame remembers the first one."), ("O segredo é pedir ao fogo, e não mandar.", "The secret is to ask the fire, not command it.")],
    "hunter": [("A serpente mergulha antes de pular. Conte até três.", "The serpent dives before it leaps. Count to three."), ("Morcego de cinza odeia vento.", "Ash bats hate wind."),
               ("Couro de strider dá uma bota ótima.", "Strider hide makes a great boot."), ("Caço de costas para a parede. A lava eu escuto.", "I hunt with my back to a wall. The lava, I can hear.")],
    "noble": [("Aqui o brasão vem depois do calo.", "Here the crest comes after the callus."), ("Meu avô fez esta ponte. Ainda reclamam do barulho.", "My grandfather built this bridge. They still complain about the noise."),
              ("A rainha devolveu a minha coroa. Disse que a solda era ruim.", "The queen returned my coronet. She said the weld was poor."), ("Seda não dura nada por aqui.", "Silk doesn't last a day down here.")],
}
