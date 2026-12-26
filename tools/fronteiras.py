"""Fronteiras: textos dos postos, das caravanas e das guerras, as missões de guerra e o modelo da carroça."""
from modelagem import ASSETS, Material, Model, ramp, save_json

COUNTRIES = ("nevaria", "trovalia", "solaria", "umbralia")
MC = "minecraft:"
BANDIT = "minesla:bandit"

# id: (definição, título, título em inglês, descrição, descrição em inglês)
QUESTS = {
    "war_supplies": (dict(rank="F", type="deliver", target=MC + "bread", count=24, coins=140, war="front"),
                     "Pão para a tropa", "Bread for the troops", "Leve %1$s pães ao balcão. Soldado com fome não segura portão.", "Bring %1$s loaves to the counter. Hungry soldiers hold no gate."),
    "war_arrows": (dict(rank="E", type="deliver", target=MC + "arrow", count=48, coins=190, war="front"),
                   "Aljavas vazias", "Empty quivers", "Os arqueiros do posto pedem %1$s flechas antes da próxima batalha.", "The archers at the outpost need %1$s arrows before the next battle."),
    "war_message": (dict(rank="E", type="parcel", place="town", coins=220, war="front"),
                    "Ordens lacradas", "Sealed orders", "Leve ordens lacradas ao atendente da guilda de %2$s. Não leia.", "Carry sealed orders to the guild clerk in %2$s. Do not read them."),
    "war_medicine": (dict(rank="D", type="deliver", target=MC + "golden_carrot", count=8, coins=320, war="front"),
                     "Tenda dos feridos", "The healers' tent", "Os curandeiros usam %1$s cenouras douradas para pôr gente de pé.", "The healers use %1$s golden carrots to get people back on their feet."),
    "war_raiders": (dict(rank="D", type="camp", foes=((BANDIT, 7),), coins=380, war="front"),
                    "Saqueadores na retaguarda", "Raiders behind the lines", "Com a guarda na fronteira, bandidos acamparam perto de %2$s. Acabe com eles.", "With the guard at the border, bandits have camped near %2$s. Finish them."),
    "rebuild_stone": (dict(rank="F", type="deliver", target=MC + "stone_bricks", count=48, coins=200, war="rebuild"),
                      "Muros de pé", "Raise the walls", "Traga %1$s tijolos de pedra para consertar o que a guerra derrubou.", "Bring %1$s stone bricks to mend what the war knocked down."),
    "rebuild_wood": (dict(rank="F", type="deliver", target="#" + MC + "logs", count=32, coins=180, war="rebuild"),
                     "Madeira para recomeçar", "Timber to start over", "Traga %1$s toras de qualquer árvore. Há carroças e telhados para refazer.", "Bring %1$s logs from any tree. There are carts and roofs to rebuild."),
    "war_truce": (dict(rank="C", type="parcel", place="ruler", coins=0, points=0, war="truce"),
                  "Carta de paz", "Letter of peace", "Entregue a carta ao governante, na sala do trono, antes que a guerra termine sozinha.", "Hand the letter to the ruler in the throne room before the war ends by itself."),
}

TEXT = {
    "outpost.minesla.0": ("Posto da Neve e do Trovão", "Outpost of Snow and Thunder"), "outpost.minesla.1": ("Posto do Trovão e do Sol", "Outpost of Thunder and Sun"),
    "outpost.minesla.2": ("Posto do Sol e da Sombra", "Outpost of Sun and Shadow"), "outpost.minesla.3": ("Posto da Sombra e da Neve", "Outpost of Shadow and Snow"),
    "marker.minesla.post": ("%1$s (de %2$s)", "%1$s (held by %2$s)"), "marker.minesla.war": ("%1$s: guerra, batalha %2$s", "%1$s: war, battle %2$s"),
    "marker.minesla.caravan": ("Caravana de %1$s, a caminho de %2$s", "Caravan of %1$s, bound for %2$s"),
    "marker.minesla.caravan.mine": ("Você escolta: caravana de %1$s, a caminho de %2$s", "You are escorting: caravan of %1$s, bound for %2$s"),
    "entity.minesla.soldier": ("Soldado", "Soldier"), "entity.minesla.wagon": ("Carroça de caravana", "Caravan wagon"),
    "title.minesla.caravan_guardian": ("Protetor das Caravanas", "Guardian of Caravans"), "title.minesla.caravan_guardian.how": ("Salve 10 caravanas", "Save 10 caravans"),
    # Mural
    "news.minesla.caravan_robbed": ("A caravana de %1$s foi assaltada perto do %2$s. Os preços subiram.", "The caravan of %1$s was robbed near the %2$s. Prices went up."),
    "news.minesla.caravan_held": ("Os guardas da caravana de %1$s venceram uma emboscada perto do %2$s.", "The guards of the caravan of %1$s beat an ambush near the %2$s."),
    "news.minesla.caravan_player": ("A caravana de %1$s foi roubada, e há testemunhas: foi %2$s.", "The caravan of %1$s was robbed, and there are witnesses: it was %2$s."),
    "news.minesla.war_declared": ("Guerra! %1$s e %2$s vão disputar o %3$s. A primeira batalha é em um dia.", "War! %1$s and %2$s will fight over the %3$s. The first battle is in one day."),
    "news.minesla.battle_won": ("%1$s venceu uma batalha no %2$s. Placar: %3$s a %4$s.", "%1$s won a battle at the %2$s. Score: %3$s to %4$s."),
    "news.minesla.war_won": ("A guerra acabou: %1$s venceu %2$s e ficou com o %3$s.", "The war is over: %1$s beat %2$s and now holds the %3$s."),
    "news.minesla.war_truce": ("%1$s levou a carta que faltava: %2$s e %3$s fizeram as pazes.", "%1$s carried the missing letter: %2$s and %3$s have made peace."),
    # Avisos
    "message.minesla.caravan_saved": ("Caravana salva! +%1$s Coroas (%2$s de %3$s para o título)", "Caravan saved! +%1$s Crowns (%2$s of %3$s for the title)"),
    "message.minesla.caravan_saved.unpaid": ("Caravana salva! (%1$s de %2$s para o título) Os mercadores só pagam 4 por dia.", "Caravan saved! (%1$s of %2$s for the title) Merchants only pay for 4 a day."),
    "message.minesla.caravan_robbed": ("Você levou a carga e %s Coroas. A notícia vai correr.", "You took the cargo and %s Crowns. Word will spread."),
    "message.minesla.battle_soon": ("A batalha no %1$s vai começar em %2$s minutos. Sem você, eles lutam sozinhos.", "The battle at the %1$s starts in %2$s minutes. Without you, they fight alone."),
    "message.minesla.war_side": ("Você luta por %1$s. Vá ao %2$s (X %3$s, Z %4$s) até a hora da batalha.", "You fight for %1$s. Go to the %2$s (X %3$s, Z %4$s) before the battle."),
    "message.minesla.war_neutral": ("Você ficou fora desta guerra.", "You stayed out of this war."),
    "message.minesla.war_won": ("%1$s venceu a guerra! +%2$s Coroas. Você derrubou %3$s soldados.", "%1$s won the war! +%2$s Crowns. You took down %3$s soldiers."),
    "message.minesla.war_lost": ("%1$s perdeu, mas não esquece quem ajudou. +%2$s Coroas. Você derrubou %3$s soldados.", "%1$s lost, but remembers who helped. +%2$s Crowns. You took down %3$s soldiers."),
    "message.minesla.war_helped": ("Sua ajuda põe mais um soldado de %s em cada batalha.", "Your help adds one more soldier of %s to every battle."),
    "message.minesla.truce_letter": ("Você recebeu a Carta de paz. Entregue a quem governa %s.", "You received the Letter of peace. Hand it to the ruler of %s."),
    "message.minesla.peace": ("Os dois lados agradecem. +%s Coroas", "Both sides thank you. +%s Crowns"),
    # Gente
    "border.minesla.duty.escort": ("Guarda de caravana de %s", "Caravan guard of %s"), "border.minesla.duty.garrison": ("Guarda do posto de %s", "Outpost guard of %s"),
    "border.minesla.duty.commander": ("Comandante de %s", "Commander of %s"), "border.minesla.duty.merchant": ("Mercador de %s", "Merchant of %s"),
    "border.minesla.duty.vendor": ("Feirante de %s", "Stallholder of %s"), "border.minesla.duty.messenger": ("Mensageiro de %s", "Messenger of %s"),
    "border.minesla.duty.warrior": ("Soldado de %s", "Soldier of %s"),
    "border.minesla.role.merchant": ("Caravana de %s", "Caravan of %s"), "border.minesla.role.vendor": ("Feira do posto", "Outpost market"),
    "border.minesla.role.messenger": ("Mensagem urgente", "Urgent message"), "border.minesla.role.commander": ("Comando de %s", "Command of %s"),
    "border.minesla.battle": ("%1$s  %2$s  ×  %3$s  %4$s", "%1$s  %2$s  ×  %3$s  %4$s"),
    "border.minesla.guard.0": ("Estrada tranquila hoje. Não gosto disso.", "Quiet road today. I don't like it."), "border.minesla.guard.1": ("Circulando, viajante.", "Move along, traveller."),
    "border.minesla.guard.2": ("Se ouvir a corneta, corra para cá.", "If you hear the horn, run over here."),
    "border.minesla.warrior.0": ("Agora não!", "Not now!"), "border.minesla.warrior.1": ("Segure a linha!", "Hold the line!"), "border.minesla.warrior.2": ("Por casa!", "For home!"),
    # Caravana
    "border.minesla.merchant.0": ("Pode subir na conversa, mas não na carroça. O eixo já está reclamando.", "You may join the conversation, not the wagon. The axle is complaining already."),
    "border.minesla.merchant.1": ("Três dias de estrada e o bicho ainda me olha torto. Em que posso ajudar?", "Three days on the road and the beast still glares at me. What can I do for you?"),
    "border.minesla.merchant.2": ("Você tem cara de quem compra, ou de quem protege. Os dois me servem.", "You look like a buyer, or a protector. Either will do."),
    "border.minesla.robbed.0": ("Leve o que quiser, só não machuque o bicho.", "Take what you want, just don't hurt the beast."), "border.minesla.robbed.1": ("Vou lembrar do seu rosto. Todos nós vamos.", "I will remember your face. We all will."),
    "border.minesla.robbed.2": ("Trinta anos de estrada para acabar assim.", "Thirty years on the road, to end like this."),
    "border.minesla.vendor.0": ("Chegou hoje na caravana. Amanhã já é outra coisa.", "It came in with today's caravan. Tomorrow it will be something else."), "border.minesla.vendor.1": ("Aqui se vende aos dois lados. O dinheiro não tem bandeira.", "We sell to both sides here. Money flies no flag."),
    "border.minesla.vendor.2": ("Preço de cidade, sem precisar entrar na cidade.", "City prices, without the city."),
    "border.minesla.ask.escort": ("Escoltar a caravana (%s Coroas)", "Escort the caravan (%s Crowns)"), "border.minesla.ask.escorting": ("Você já está escoltando", "You are already escorting"),
    "border.minesla.ask.trade": ("O que você está levando?", "What are you carrying?"), "border.minesla.ask.where": ("Para onde vocês vão?", "Where are you headed?"),
    "border.minesla.ask.rob": ("Passe a carga para cá.", "Hand over the cargo."), "border.minesla.ask.loot": ("Pegar a carga", "Take the cargo"),
    "border.minesla.escort.thanks": ("Fechado! Fique por perto da carroça. Os guardas disseram que alguém anda nos seguindo.", "Deal! Stay close to the wagon. The guards say someone has been following us."),
    "border.minesla.trade": ("Quatro coisas boas e nenhuma mentira. Olhe à vontade.", "Four good things and no lies. Have a look."), "border.minesla.sold": ("Negócio feito. Mais alguma coisa?", "Done. Anything else?"),
    "border.minesla.goods": ("%1$s× %2$s: %3$s Coroas", "%1$s× %2$s: %3$s Crowns"), "border.minesla.back": ("Voltar", "Back"),
    "border.minesla.where": ("Para %1$s, passando pelo %2$s. Se chegarmos inteiros, os preços caem por lá.", "To %1$s, by way of the %2$s. If we make it in one piece, prices drop over there."),
    "border.minesla.rob.sure": ("Isso é uma piada, não é? Os guardas estão armados, e o país inteiro vai saber.", "That's a joke, isn't it? The guards are armed, and the whole country will hear of it."),
    "border.minesla.rob.yes": ("Não é piada.", "It's no joke."), "border.minesla.rob.no": ("Era piada.", "It was a joke."), "border.minesla.rob.shout": ("Ladrão! Guardas!", "Thief! Guards!"),
    "border.minesla.ambush.0": ("Emboscada! Protejam a carroça!", "Ambush! Protect the wagon!"), "border.minesla.ambush.1": ("Eu sabia! Bandidos!", "I knew it! Bandits!"), "border.minesla.ambush.2": ("Às armas! Eles querem a carga!", "To arms! They want the cargo!"),
    "border.minesla.thanks.0": ("Acabou? Acabou! Obrigado!", "Is it over? It's over! Thank you!"), "border.minesla.thanks.1": ("Todos inteiros. Seguimos viagem!", "Everyone in one piece. Onwards!"), "border.minesla.thanks.2": ("Vou contar isso em todas as tavernas.", "I'll tell this story in every tavern."),
    # Guerra
    "border.minesla.commander.shared": ("Os dois países dividem este posto. Enquanto a bandeira tiver duas cores, dormimos bem.", "Both countries share this outpost. While the flag has two colours, we sleep well."),
    "border.minesla.commander.held": ("Este posto é nosso, conquistado em batalha.", "This outpost is ours, won in battle."), "border.minesla.commander.lost": ("A bandeira de %s está lá em cima. Por enquanto.", "The flag of %s flies up there. For now."),
    "border.minesla.messenger.call": ("Ei! Tenho uma mensagem de guerra para você!", "Hey! I have a war message for you!"),
    "border.minesla.war.ask": ("Quero falar da guerra.", "I want to talk about the war."),
    "border.minesla.war.news": ("%1$s e %2$s estão em guerra pelo %3$s. Quem vencer 2 batalhas fica com ele. A primeira é daqui a %7$s horas do jogo. De que lado você fica?", "%1$s and %2$s are at war over the %3$s. Whoever wins 2 battles keeps it. The first is in %7$s game hours. Which side are you on?"),
    "border.minesla.war.chosen": ("Você luta por %8$s. Batalha %4$s no %3$s, daqui a %7$s horas do jogo. Placar: %1$s %5$s, %2$s %6$s.", "You fight for %8$s. Battle %4$s at the %3$s, in %7$s game hours. Score: %1$s %5$s, %2$s %6$s."),
    "border.minesla.war.late": ("A guerra pelo %3$s já começou, e os lados estão formados. Placar: %1$s %5$s, %2$s %6$s. Só uma carta de paz muda isso.", "The war over the %3$s has begun and sides are set. Score: %1$s %5$s, %2$s %6$s. Only a letter of peace can change that."),
    "border.minesla.war.side": ("Lutar por %1$s (-15 de reputação em %2$s)", "Fight for %1$s (-15 reputation in %2$s)"), "border.minesla.war.neutral": ("Ficar fora disso", "Stay out of it"),
    "border.minesla.war.truce": ("Negociar a paz", "Negotiate peace"), "border.minesla.war.truce_locked": ("Negociar a paz (só um Lorde de um dos dois)", "Negotiate peace (only a Lord of either one)"),
}


def quests():
    for name, (quest, *_) in QUESTS.items():
        yield None, name, quest


def texts():
    every = dict(TEXT)
    for name, (_, pt, en, pt_desc, en_desc) in QUESTS.items():
        every[f"quest.minesla.{name}"], every[f"quest.minesla.{name}.desc"] = (pt, en), (pt_desc, en_desc)
    return every


CLOTH = {"nevaria": ("#5E8FB4", "#7FAED0", "#A6CCE4", "#CBE4F2", "#EEF8FE"), "trovalia": ("#9A4E1C", "#BE6A28", "#DC8A3C", "#F0AC5C", "#FFD494"),
         "solaria": ("#B07C1C", "#D09C2C", "#EABC48", "#F8D874", "#FFF2B4"), "umbralia": ("#3E2458", "#553478", "#704A98", "#9068B8", "#B892D8")}


def wagon():
    """Carroça coberta. A frente olha para -z, como a carruagem."""
    wood = Material("wagon_wood", ramp("#3E2A18", "#553A22", "#70502F", "#8C683E", "#A88254"), "wood")
    dark = Material("wagon_dark", ramp("#24180F", "#332317", "#463222", "#5A4230", "#6E5440"), "wood")
    iron = Material("wagon_iron", ramp("#2A2C32", "#3C4048", "#565C66", "#747C88", "#98A2AE"))
    sack = Material("wagon_sack", ramp("#7A6440", "#927A50", "#AC9264", "#C4AC7C", "#DCC89C"), "cloth")
    canvas = Material("wagon_canvas", ramp("#A89C84", "#BEB298", "#D4C8AE", "#E6DCC4", "#F6EEDC"), "cloth")
    lamp = Material("wagon_lamp", ramp("#C07820", "#E8A838", "#FFD060", "#FFE890", "#FFFFD8"), "glow", glow=True)
    for country in COUNTRIES:
        # O mesmo nome em todos deixa o desenho igual nas quatro texturas.
        trim = Material("wagon_trim", ramp(*CLOTH[country]), "cloth")
        model = Model()
        body = "body"
        model.box((-13, 11, -20), (13, 13, 22), dark, bone=body)
        for x in (-14, 12):
            model.box((x, 12, -18), (x + 2, 21, 22), wood, bone=body)
            for z in (-17, -5, 7, 19):
                model.box((x - 0.4, 11, z), (x + 2.4, 22, z + 2), dark, bone=body)
        model.box((-12, 13, 20), (12, 21, 22), wood, bone=body)
        model.box((-12, 13, -10), (12, 19, -8), wood, bone=body)
        # Boleia.
        model.box((-10, 13, -18), (10, 17, -11), wood, bone=body)
        model.box((-10.5, 17, -18), (10.5, 18, -11), sack, bone=body)
        model.box((-12, 12, -26), (12, 14, -20), wood, rotation=("x", -22.5), origin=(0, 13, -20), bone=body)
        for x in (-7, 5):
            model.box((x, 8, -52), (x + 2, 10, -20), dark, bone=body)
        model.box((-9, 8, -53), (9, 10, -51), dark, bone=body)
        # Lona: oito gomos em arco, com faixas da cor do país nas duas pontas e no meio.
        for z0, z1, cloth, grow in ((-9, 23, canvas, 0), (-10, -7, trim, 0.5), (6, 9, trim, 0.5), (21, 24, trim, 0.5)):
            model.box((-14 - grow, 21, z0), (-12, 33 + grow, z1), cloth, bone=body)
            model.box((12, 21, z0), (14 + grow, 33 + grow, z1), cloth, bone=body)
            for side in (-1, 1):
                low, high = sorted((side * 14, side * 4))
                model.box((low, 38.4, z0), (high, 40.4 + grow, z1), cloth, rotation=("z", side * 22.5), origin=(side * 4, 40, 0), bone=body)
                low, high = sorted((side * 12.2, side * (14 + grow)))
                model.box((low, 32, z0), (high, 37.5, z1), cloth, rotation=("z", -side * 22.5), origin=(side * 13, 33, 0), bone=body)
            model.box((-5, 39, z0), (5, 41 + grow, z1), cloth, bone=body)
        # Carga à vista atrás.
        model.box((-10, 13, 10), (-1, 21, 19), wood, bone=body)
        model.box((1, 13, 11), (10, 20, 19), sack, bone=body)
        model.box((-9, 21, 11), (0, 27, 18), sack, bone=body)
        for x in (-16.5, 14.5):
            model.box((x, 22, -14), (x + 2, 27, -12), lamp, bone=body)
            model.box((x - 0.4, 27, -14.4), (x + 2.4, 28, -11.6), iron, bone=body)
            model.box((x - 0.4, 21, -14.4), (x + 2.4, 22, -11.6), iron, bone=body)
        bones = {"root": (None, (0, 0, 0)), "body": ("root", (0, 11, 0))}
        for name, z, radius in (("frontWheel", -13, 9), ("backWheel", 14, 11)):
            bones[name] = ("root", (0, radius, z))
            for side in (-1, 1):
                x = side * 17
                size = radius * 0.4142
                for turn in (0, 22.5, 45, -22.5):
                    for low, high in ((radius - 2, radius), (-radius, -radius + 2)):
                        model.box((x - 1.2, radius + low, z - size), (x + 1.2, radius + high, z + size), dark, rotation=("x", turn), origin=(x, radius, z), bone=name)
                        model.box((x - 1.2, radius - size, z + low), (x + 1.2, radius + size, z + high), dark, rotation=("x", turn), origin=(x, radius, z), bone=name)
                    model.box((x - 0.6, radius - 0.7, z - radius + 1), (x + 0.6, radius + 0.7, z + radius - 1), wood, rotation=("x", turn), origin=(x, radius, z), bone=name)
                model.box((x - 2, radius - 2, z - 2), (x + 2, radius + 2, z + 2), iron, bone=name)
            model.box((-16, radius - 1, z - 1), (16, radius + 1, z + 1), iron, bone=name)
        model.write_geo("entity/wagon", bones)
        for end in ("", "_glowmask"):
            (ASSETS / f"textures/entity/wagon{end}.png").replace(ASSETS / f"textures/entity/wagon_{country}{end}.png")
    turn = {name: {"rotation": {"0.0": [0, 0, 0], "1.35": [360, 0, 0]}} for name in ("frontWheel", "backWheel")}
    sway = {"rotation": {"0.0": [0, 0, 0.6], "0.675": [0, 0, -0.6], "1.35": [0, 0, 0.6]}}
    save_json({"format_version": "1.8.0", "animations": {"animation.wagon.roll": {"loop": True, "animation_length": 1.35, "bones": {**turn, "body": sway}}}},
              "animations/wagon.animation.json")


if __name__ == "__main__":
    wagon()
    print("Carroças:", len(COUNTRIES))
