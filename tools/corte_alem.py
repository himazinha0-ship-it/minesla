"""A Rainha Rubra, de Cindária, e o Rei Orin, de Estelária: o mesmo formato de ``corte.py``, que lê isto."""

MOD, MC = "minesla:", "minecraft:"
BANDIT = MOD + "bandit"

STORY = {
    "cindaria": [
        (dict(type="deliver", target=MC + "iron_block", count=6), ("Ferro de verdade", "Honest iron"),
         ("Leve %1$s blocos de ferro à Rainha Rubra.", "Bring %1$s blocks of iron to Queen Rubra."),
         ("Aqui não se fala com a boca cheia de elogio. Fala-se com ferro. Seis blocos, e eu vejo quem você é pelo peso.", "Here we don't talk with a mouthful of praise. We talk with iron. Six blocks, and I'll know who you are by the weight."),
         ("Ferro bom. Sem bolha, sem mentira. Fica perto da forja, você ainda está frio.", "Good iron. No bubbles, no lies. Stay near the forge, you're still cold.")),
        (dict(type="hunt", target=MC + "wither_skeleton", count=8), ("Cinza que anda", "Walking ash"),
         ("Vença %1$s esqueletos Wither.", "Defeat %1$s wither skeletons."),
         ("Eram soldados de um rei que queimou tudo o que tinha. Ainda marcham. Deixe esses homens descansarem.", "They were soldiers of a king who burned everything he had. They still march. Let those men rest."),
         ("Acabou a marcha. Mandei gravar os nomes que ainda dava para ler.", "The march is over. I had the names carved, the ones we could still read.")),
        (dict(type="parcel", place="abroad"), ("Uma lâmina sem fio", "A blade with no edge"),
         ("Leve a espada cega da rainha à guilda de %2$s, no mundo normal.", "Take the queen's blunt sword to the guild of %2$s, in the Overworld."),
         ("Forjei uma espada sem fio. É o jeito daqui de pedir paz. Leve lá para cima. Se rirem, volte. Se entenderem, também.", "I forged a sword with no edge. It's how we ask for peace. Take it up there. If they laugh, come back. If they understand, come back too."),
         ("Penduraram na parede da guilda? Então entenderam. Há anos espero por essa parede.", "They hung it on the guild wall? Then they understood. I've waited years for that wall.")),
        (dict(type="camp", place="abroad", foes=((BANDIT, 7), (BANDIT, 1, 3))), ("O primeiro martelo", "The first hammer"),
         ("Um bando do mundo normal roubou o primeiro martelo de Cindária e se esconde perto de %2$s. Vença os %1$s.", "An Overworld gang stole Cindaria's first hammer and hides near %2$s. Defeat all %1$s."),
         ("Levaram o martelo da minha avó. É feio, é torto e fez esta cidade. Traga de volta. O bando pode ficar por lá, deitado.", "They took my grandmother's hammer. It's ugly, it's crooked and it built this city. Bring it back. The gang can stay there, lying down."),
         ("Continua torto. Que bom. Se tivessem consertado, aí sim eu ia até lá.", "Still crooked. Good. If they had fixed it, I would have gone up there myself.")),
        (dict(type="hunt", target=MOD + "magma_colossus", count=1), ("O fogo sem mestre", "The masterless fire"),
         ("Vença o Colosso de Magma na Forja Infernal, no Nether.", "Defeat the Magma Colossus in the Infernal Forge, in the Nether."),
         ("Existe uma forja mais velha que a minha, e ela trabalha sozinha. Fogo sem mestre só sabe crescer. Vá apagar. Eu fico na porta, com a água.", "There is a forge older than mine, and it works alone. Masterless fire only knows how to grow. Go put it out. I'll be at the door, with the water."),
         ("Fiz esta com a brasa que você trouxe na roupa. É a melhor coisa que já bati. Não agradeça. Use.", "I made this from the ember you carried back on your clothes. It's the best thing I ever hammered. Don't thank me. Use it.")),
    ],
    "estelaria": [
        (dict(type="deliver", target=MC + "glowstone", count=16), ("O que brilha de cabeça para baixo", "What shines upside down"),
         ("Leve %1$s pedras luminosas ao Rei Orin. É a resposta da charada.", "Bring %1$s glowstone to King Orin. It is the answer to the riddle."),
         ("Nasce no teto do fogo e tem saudade do céu. Traga-me dezesseis dela, e lhe devolvo uma noite.", "It is born on the ceiling of fire and longs for the sky. Bring me sixteen, and I shall return you one night."),
         ("Sim. A pedra que se lembra de ter sido estrela. Você também se lembra. Só não sabe de quê.", "Yes. The stone that remembers being a star. You remember too. You just don't know what.")),
        (dict(type="hunt", target=MOD + "eclipse_hunter", count=5), ("Cinco sombras a menos", "Five shadows fewer"),
         ("Vença %1$s Caçadores do Eclipse.", "Defeat %1$s Eclipse Hunters."),
         ("Quando eu ando, seis sombras me seguem. Só uma é minha. O que fazemos com a conta?", "When I walk, six shadows follow me. Only one is mine. What shall we do about the sum?"),
         ("Uma. Ela andava tímida com tanta companhia. Obrigado em nome dela.", "One. It had grown shy with so much company. Thank you, on its behalf.")),
        (dict(type="treasure", place="abroad"), ("A estrela enterrada", "The buried star"),
         ("Um X vermelho no chão, perto de %2$s, no mundo normal. Cave e traga a estrela que caiu.", "A red X on the ground near %2$s, in the Overworld. Dig and bring back the star that fell."),
         ("Uma estrela caiu antes de haver chão. Depois fizeram o chão em cima dela. Onde ela dorme, o mundo marca um erro em vermelho.", "A star fell before there was ground. Then they made the ground on top of it. Where it sleeps, the world marks a mistake in red."),
         ("Está fria. Não, está dormindo. Falemos baixo. Ela tem muito céu para recuperar.", "It is cold. No, it is sleeping. Let us speak softly. It has a lot of sky to catch up on.")),
        (dict(type="parcel", place="abroad"), ("A pergunta que viaja", "The question that travels"),
         ("Leve a pergunta do rei à guilda de %2$s, no mundo normal.", "Take the king's question to the guild of %2$s, in the Overworld."),
         ("Escrevi uma pergunta e não sei a quem pertence. Leve-a para baixo. Quem chorar, ou rir, é o dono.", "I wrote a question and do not know whom it belongs to. Take it below. Whoever weeps, or laughs, is its owner."),
         ("Ele riu? E depois chorou? Então eram duas perguntas. Que descuido o meu.", "They laughed? And then wept? Then it was two questions. How careless of me.")),
        (dict(type="hunt", target=MOD + "astral_serpent", count=1), ("A linha sem fim", "The line without end"),
         ("Vença a Serpente Astral, no End.", "Defeat the Astral Serpent, in the End."),
         ("Que linha come os pontos que a desenham? Ela já engoliu a minha constelação de menino. Corte a linha, antes que alguém a leia até o fim.", "What line eats the dots that draw it? It has already swallowed the constellation of my childhood. Cut the line, before someone reads it to the end."),
         ("Esta é a resposta. Nunca soube para qual pergunta. Leve-a: ela combina com quem não pergunta.", "This is the answer. I never learned to which question. Take it: it suits those who do not ask.")),
    ],
}

ROLE = {"cindaria": ("Rainha de Cindária", "Queen of Cindaria"), "estelaria": ("Rei de Estelária", "King of Estelaria")}

GREET = {
    "cindaria": [("Gente nova. Tem mãos? Então serve. Trabalhe pelas guildas, e a gente conversa. Cuidado com a mureta.", "New face. Got hands? Then you'll do. Work through the guilds, and we'll talk. Mind the railing."),
                 ("%s! Senta. Não aí, aí queima. Tenho serviço para quem não reclama do calor.", "%s! Sit. Not there, that one burns. I have work for someone who doesn't complain about the heat."),
                 ("Meu cavaleiro. O fogo já conhece o seu passo. Eu também.", "My knight. The fire knows your step by now. So do I."),
                 ("%s, Mestre da Forja. Pega um martelo. Rei e rainha, aqui, são só quem chega mais cedo.", "%s, Master of the Forge. Grab a hammer. King and queen, down here, just means whoever shows up first.")],
    "estelaria": [("Você chegou antes de si mesmo. Acontece. Ande pelas guildas até se alcançar.", "You arrived before yourself. It happens. Walk among the guilds until you catch up."),
                  ("%s. O seu nome tinha uma estrela sobrando. Coloquei-a no lugar.", "%s. Your name had one star too many. I put it back in its place."),
                  ("Meu cavaleiro. Quando você atravessa a ponte, ela fica mais curta. Ela gosta de você.", "My knight. When you cross the bridge, it grows shorter. It is fond of you."),
                  ("%s, Voz das Estrelas. Fale, e eu fingirei que não sabia.", "%s, Voice of the Stars. Speak, and I shall pretend I did not know.")],
}

TOPICS = {
    "cindaria": [(("Por que construir uma cidade em cima da lava?", "Why build a city over lava?"), ("Porque ninguém mais queria. E porque a conta de carvão sai barata.", "Because nobody else wanted to. And because it's cheap on coal.")),
                 (("O que Cindária ensina?", "What does Cindaria teach?"), ("A consertar. Quebrou, bate de novo. Vale para espada, para ponte e para gente.", "To mend. If it breaks, hammer it again. Goes for swords, bridges and people.")),
                 (("Fale dos outros reis.", "Tell me about the other rulers."), ("Isolda é aço bom. Bastião é solda feia que não solta nunca. Azir me deve doze lâminas. Orin me mandou um bilhete, e eu não entendi nem a assinatura.", "Isolda is good steel. Bastião is an ugly weld that never comes loose. Azir owes me twelve blades. Orin sent me a note, and I couldn't even make out the signature."))],
    "estelaria": [(("O que aconteceu com o dragão?", "What happened to the dragon?"), ("Ele perguntou quem éramos. Respondemos. Não gostou da resposta, e nós não gostamos do fogo. Os ossos ficaram, para a pergunta não se perder.", "It asked who we were. We answered. It disliked the answer, and we disliked the fire. The bones stayed, so the question would not be lost.")),
                  (("O que Estelária ensina?", "What does Estelaria teach?"), ("A cair devagar. Quem cai devagar o bastante chama isso de voar.", "To fall slowly. Whoever falls slowly enough calls it flying.")),
                  (("Fale dos outros reis.", "Tell me about the other rulers."), ("Cinco velas na mesma sala. Cada uma reclama da sombra que as outras fazem. Um dia, a sala ficará escura, e elas se verão.", "Five candles in one room. Each complains of the shadow the others cast. One day the room will go dark, and they will see each other."))],
}

ASK = {
    "cindaria": [(("O aprendiz quebrou a peça do turno inteiro. E agora?", "The apprentice broke the whole shift's piece. Now what?"),
                  (("Faz de novo, comigo do lado.", "They do it again, with me beside them."), ("Isso. Na segunda vez sai melhor que a minha. Dá até raiva.", "That's it. The second one comes out better than mine. Makes me angry.")),
                  (("Desconta do salário.", "Take it out of their pay."), ("Aí ele aprende a esconder a peça quebrada. Não quero esse aprendiz.", "Then they learn to hide the broken piece. I don't want that apprentice."))),
                 (("Espada bonita ou espada feia que corta?", "A pretty sword, or an ugly one that cuts?"),
                  (("A feia que corta.", "The ugly one that cuts."), ("Bonita ela fica depois, com uso. Toma, segura este carvão.", "It gets pretty later, with use. Here, hold this coal.")),
                  (("A bonita.", "The pretty one."), ("Vou mandar pendurar você na sala, junto com ela.", "I'll have you hung in the hall, next to it."))),
                 (("O túnel do leste vai ceder. Fecho ou escoro?", "The east tunnel is giving way. Close it or prop it up?"),
                  (("Escora, e tira todo mundo antes.", "Prop it up, but get everyone out first."), ("Primeiro a gente, depois a pedra. Você já trabalhou em mina.", "People first, then the rock. You've worked in a mine.")),
                  (("Fecha. Há outros três.", "Close it. There are three others."), ("E quem mora no fim dele? Pensa mais um pouco.", "And who lives at the end of it? Think a little longer.")))],
    "estelaria": [(("O que fica maior quando se tira?", "What grows larger the more you take away?"),
                   (("Um buraco.", "A hole."), ("E o silêncio, e a saudade. Mas você respondeu o que pisa. É um bom começo.", "And silence, and longing. But you answered with what you step on. It is a good beginning.")),
                   (("Uma dívida.", "A debt."), ("Isso é Azir falando pela sua boca. Mande lembranças.", "That is Azir speaking through your mouth. Send him my regards."))),
                  (("Uma porta sem parede. Você bate ou dá a volta?", "A door without a wall. Do you knock or walk around?"),
                   (("Bato.", "I knock."), ("E alguém abriu. Fui eu, do outro lado, com chá.", "And someone opened. It was I, on the other side, with tea.")),
                   (("Dou a volta.", "I walk around."), ("Todos dão. A porta se sente muito só.", "Everyone does. The door feels very lonely."))),
                  (("Se a estrela já morreu, quem está brilhando?", "If the star is already dead, who is shining?"),
                   (("O que ela foi.", "What it was."), ("Então cuide bem do que você é hoje. Alguém ainda vai enxergar.", "Then take good care of what you are today. Someone will yet see it.")),
                   (("Ninguém. É só luz atrasada.", "No one. It's just late light."), ("Atrasada, sim. Como toda resposta.", "Late, yes. Like every answer.")))],
}

KNIGHTED = {
    "cindaria": ("Levanta, Cavaleiro Honorário de Cindária. O ombro vai arder um pouco. É de propósito.", "Up you get, Honorary Knight of Cindaria. The shoulder will sting a bit. That's on purpose."),
    "estelaria": ("Levante-se, Cavaleiro Honorário de Estelária. Ou é o chão que desce. Dá no mesmo.", "Rise, Honorary Knight of Estelaria. Or perhaps the ground is sinking. It is the same thing."),
}
FOES = {"story_cindaria_4": ("Ladrão do Martelo", "Hammer Thief")}

ABROAD_TEXT = {
    "cindaria": ("Um bando vende armas roubadas de Cindária no mundo normal, perto de %2$s. Vença os %1$s.", "A gang sells weapons stolen from Cindaria in the Overworld, near %2$s. Defeat all %1$s."),
    "estelaria": ("Ladrões de tumbas acharam pó de estrela no mundo normal, perto de %2$s. Vença os %1$s antes que o usem.", "Grave robbers found star dust in the Overworld, near %2$s. Defeat all %1$s before they use it."),
}


def advanced(country, foes, rule, names):
    """Os ranks A e S. As caçadas e expedições destes reinos acontecem no mundo normal, onde há chão para todos."""
    (rare, helper, hunter), (condition, minutes) = foes, rule
    boss, abroad, hunt, legend_foe = names
    return {
        "elite_boss": (dict(rank="A", type="hunt", target="#minesla:strong_bosses", count=2, rule=condition, minutes=minutes, points=160, coins=500), boss[0], boss[1]),
        "expedition": (dict(rank="A", type="camp", place="abroad", points=160, coins=500, foes=((BANDIT, 8), (BANDIT, 2, 2.5))), abroad, ABROAD_TEXT[country]),
        "legend": (dict(rank="S", type="legend", place="abroad", points=300, coins=1000, foes=((hunter, 5, 1, 1), (hunter, 3, 1, 2), (rare, 1, 1, 2), (rare, 1, 4, 3), (helper, 3, 1, 3))),
                   hunt[0], hunt[1:]),
    }, legend_foe


ADVANCED = {
    "cindaria": advanced("cindaria", (MC + "wither_skeleton", MC + "blaze", MC + "wither_skeleton"), ("no_potion", 0), (
        (("Prova de fogo", "Trial by fire"), ("Vença %1$s bosses sem beber poções durante cada luta.", "Defeat %1$s bosses without drinking potions during each fight.")),
        ("Aço roubado", "Stolen steel"),
        (("O General de Cinzas", "The Ashen General"), ("Etapa 1 de 3: a tropa dele subiu ao mundo normal, perto de %2$s. Vença os soldados e ache o rastro.", "Stage 1 of 3: his troop climbed to the Overworld, near %2$s. Defeat the soldiers and find the trail."),
         ("Etapa 2 de 3: a marcha segue para mais longe. Vença a retaguarda.", "Stage 2 of 3: the march goes farther. Defeat the rearguard."),
         ("Etapa 3 de 3: ele parou de marchar. Vença o General de Cinzas e os blazes dele.", "Stage 3 of 3: he has stopped marching. Defeat the Ashen General and his blazes.")),
        ("General de Cinzas", "The Ashen General"))),
    "estelaria": advanced("estelaria", (MOD + "eclipse_hunter", MC + "endermite", MOD + "eclipse_hunter"), ("no_spell", 0), (
        (("Duas noites sem palavras", "Two nights without words"), ("Vença %1$s bosses sem conjurar magias durante cada luta.", "Defeat %1$s bosses without casting spells during each fight.")),
        ("Pó de estrela", "Star dust"),
        (("A Noite que Caça", "The Night That Hunts"), ("Etapa 1 de 3: os filhotes dela desceram ao mundo normal, perto de %2$s. Vença-os e ache o rastro.", "Stage 1 of 3: its young went down to the Overworld, near %2$s. Defeat them and find the trail."),
         ("Etapa 2 de 3: o escuro segue para mais longe. Vença quem ficou de guarda.", "Stage 2 of 3: the darkness moves farther. Defeat those left on guard."),
         ("Etapa 3 de 3: ela está lá, de olhos abertos. Vença a Noite que Caça.", "Stage 3 of 3: it is there, eyes open. Defeat the Night That Hunts.")),
        ("Noite que Caça", "The Night That Hunts"))),
}

TEXT = {
    "title.minesla.cindaria_friend": ("Aço Provado", "Proven Steel"), "title.minesla.cindaria_lord": ("Mestre da Forja", "Master of the Forge"),
    "title.minesla.cindaria_knight": ("Cavaleiro Honorário de Cindária", "Honorary Knight of Cindaria"),
    "title.minesla.estelaria_friend": ("Viajante Estelar", "Star Traveler"), "title.minesla.estelaria_lord": ("Voz das Estrelas", "Voice of the Stars"),
    "title.minesla.estelaria_knight": ("Cavaleiro Honorário de Estelária", "Honorary Knight of Estelaria"),
    "court.minesla.egg": ("O que há embaixo do seu trono?", "What lies beneath your throne?"),
    "court.minesla.egg.words": ("O último sonho do dragão. Ele escolheu dormir com você. Não o acorde com respostas.", "The dragon's last dream. It chose to sleep beside you. Do not wake it with answers."),
    "message.minesla.dragon_egg": ("Você recebeu o Ovo do Dragão e %s de XP.", "You received the Dragon Egg and %s XP."),
    # A entrada de Estelária
    "message.minesla.star_watch.halt": ("Alto! Só entra quem é Cavaleiro Honorário de %2$s outros reinos. Você é de %1$s.", "Halt! Only Honorary Knights of %2$s other kingdoms may enter. You are one in %1$s."),
    "message.minesla.star_watch.hunted": ("A guarda de Estelária está atrás de você. Ela só para quando você sair do End ou cair.", "The Estelaria guard is after you. They only stop when you leave the End or fall."),
    "message.minesla.star_watch.lost": ("Você perdeu o direito de ficar em Estelária. Saia da cidade em 2 minutos, pela ponte.", "You lost the right to stay in Estelaria. Leave the city within 2 minutes, by the bridge."),
    "message.minesla.star_watch.leave": ("Saia de Estelária: %1$s:%2$s", "Leave Estelaria: %1$s:%2$s"),
    "message.minesla.star_gate_closed": ("Os portais só levam Viajantes Estelares: 100 de reputação em Estelária.", "The gates only carry Star Travelers: 100 reputation in Estelaria."),
    "block.minesla.star_gate": ("Portal de Estrelas", "Star Gate"),
    # Os portais do Nether da praça de Cindária
    "gui.minesla.gateway": ("Para onde o portal leva?", "Where does the portal lead?"),
    "gui.minesla.gateway.hint": ("Você sai no centro da capital escolhida.", "You arrive at the center of the chosen capital."),
    "gui.minesla.gateway.home": ("Voltar ao portal por onde entrei", "Back to the portal I came through"),
    # Serviços dos balcões
    "talk.minesla.service.cindaria": ("Trouxe serviço ou veio comprar? Eu mexo no que estiver na sua mão.", "Brought work, or here to buy? I'll work on whatever is in your hand."),
    "talk.minesla.service.estelaria": ("As estrelas estão calmas hoje. Mostre o que tem na mão, ou olhe a loja.", "The stars are calm today. Show me what is in your hand, or browse the shop."),
    "service.minesla.shop": ("Quero ver a loja.", "Let me see the shop."),
    "service.minesla.repair": ("Conserte: %1$s (%2$s Coroas)", "Repair: %1$s (%2$s Crowns)"), "service.minesla.repair.none": ("Consertar: nada gasto na mão", "Repair: nothing worn in hand"),
    "service.minesla.improve": ("Reforce %1$s: %2$s (%3$s Coroas)", "Temper %1$s: %2$s (%3$s Crowns)"),
    "service.minesla.improve.none": ("Reforçar: só uma vez por peça, e ela precisa de um encantamento", "Temper: once per item, and it needs an enchantment"),
    "service.minesla.enchant": ("Encante com as estrelas: %1$s (%2$s Coroas)", "Enchant with the stars: %1$s (%2$s Crowns)"),
    "service.minesla.enchant.none": ("Encantar: segure uma peça sem encantamentos", "Enchant: hold an item without enchantments"),
    "service.minesla.done": ("Pronto. Ficou melhor do que veio.", "Done. Better than it came."), "service.minesla.poor": ("Faltam Coroas para esse serviço.", "You don't have enough Crowns for that."),
    "item.minesla.tempered": ("Reforçado em Cindária", "Tempered in Cindaria"),
    # Outros mundos
    "gui.minesla.elsewhere": ("%1$s, em outro mundo: %2$s", "%1$s, in another world: %2$s"),
    "dimension.minesla.overworld": ("mundo normal", "Overworld"), "dimension.minesla.the_nether": ("Nether", "Nether"), "dimension.minesla.the_end": ("End", "End"),
    "command.minesla.recreate.warning": ("Isto cria o mundo de %1$s de novo, já com o reino. Tudo o que foi construído lá sai do jogo, mas fica guardado em uma cópia na pasta do mundo. Para confirmar: /minesla recriar %2$s confirmar",
                                         "This recreates the world of %1$s, with the kingdom in it. Everything built there leaves the game, but a copy is kept in the world folder. To confirm: /minesla recriar %2$s confirmar"),
    "command.minesla.recreate.asked": ("Certo. Feche o mundo e abra de novo: %s estará lá.", "All right. Close the world and open it again: %s will be there."),
}
