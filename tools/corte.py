"""Os reis e as rainhas: falas, a pergunta do dia, a história em cinco missões e o que os ranks A e S abrem em cada país.

``gerar_reinos.py`` lê tudo. Texto é sempre (português, inglês). Nas missões: %1$s é a quantidade e %2$s, a cidade mais perto.
"""

import corte_alem as alem

MOD, MC = "minesla:", "minecraft:"
BANDIT = MOD + "bandit"
WOLF, BEAR, TROLL, UNDEAD, ICE_SPIDER = (MOD + name for name in ("ice_wolf", "cave_bear", "snow_troll", "frozen_zombie", "ice_spider"))


def names():
    import pais_solaria as so
    import pais_trovalia as tr
    import pais_umbralia as um
    return so, tr, um


SO, TR, UM = names()

# Cada foe: (criatura, quantos[, vezes a vida normal[, etapa]]).
STORY = {
    "nevaria": [
        (dict(type="parcel", place="town"), ("A palavra da rainha", "The queen's word"),
         ("Leve a carta lacrada da rainha à guilda de %2$s. O lacre tem de chegar inteiro.", "Take the queen's sealed letter to the guild of %2$s. The seal must arrive whole."),
         ("Confiança se mede em passos, não em promessas. Leve esta carta e não pergunte o que diz.", "Trust is measured in steps, not promises. Carry this letter and do not ask what it says."),
         ("O lacre está inteiro. Poucos resistem à curiosidade. Vou me lembrar disso.", "The seal is whole. Few resist their curiosity. I will remember this.")),
        (dict(type="camp", foes=((WOLF, 5), (BEAR, 1))), ("Inverno de dentes", "A winter of teeth"),
         ("Uma alcateia fechou a estrada perto de %2$s. Vença os %1$s animais.", "A pack closed the road near %2$s. Defeat all %1$s animals."),
         ("Meu povo passa fome porque ninguém atravessa a estrada. Abra o caminho, e as carroças vão atrás de você.", "My people go hungry because no one can cross the road. Open the way and the wagons will follow."),
         ("As carroças chegaram ao amanhecer. Hoje há pão em todas as mesas.", "The wagons arrived at dawn. There is bread on every table today.")),
        (dict(type="treasure"), ("O juramento enterrado", "The buried oath"),
         ("Um X vermelho no chão, perto de %2$s. Cave e traga o juramento do primeiro rei.", "A red X on the ground near %2$s. Dig and bring back the first king's oath."),
         ("O primeiro rei escreveu um juramento e o enterrou para não ter de cumprir. Eu quero lê-lo.", "The first king wrote an oath and buried it so he would not have to keep it. I want to read it."),
         ("\"Ninguém fica do lado de fora no frio.\" Então era isso. Pois agora será cumprido.", "\"No one is left out in the cold.\" So that was it. Then it shall be kept.")),
        (dict(type="camp", foes=((BANDIT, 6), (BANDIT, 1, 3))), ("Traição na guarda", "Treason in the guard"),
         ("Um capitão expulso reuniu um bando perto de %2$s. Vença os %1$s, com ele junto.", "An exiled captain gathered a gang near %2$s. Defeat all %1$s, him included."),
         ("Ele jurou me proteger e vendeu o nome dos meus guardas. Não peço vingança. Peço que acabe.", "He swore to protect me and sold the names of my guards. I do not ask for revenge. I ask for an end."),
         ("Então acabou. Desconfiei de você no primeiro dia. Foi injusto, e digo isso diante de todos.", "Then it is over. I doubted you on the first day. That was unfair, and I say so before everyone.")),
        (dict(type="camp", foes=((TROLL, 1, 2.5), (UNDEAD, 4))), ("O inverno mais antigo", "The oldest winter"),
         ("O Avô do Gelo acordou perto de %2$s. Vença o troll e os mortos que o seguem: %1$s ao todo.", "The Grandfather of Ice woke near %2$s. Defeat the troll and the dead that follow it: %1$s in all."),
         ("Meu avô contava dele para me assustar. Descobri ontem que não era história. Vá, e volte.", "My grandfather told stories of it to frighten me. Yesterday I learned they were not stories. Go, and come back."),
         ("Esta lâmina guarda o juramento. Ela não é um pagamento. É a minha palavra, na sua mão.", "This blade holds the oath. It is not a payment. It is my word, in your hand.")),
    ],
    "trovalia": [
        (dict(type="deliver", target=MC + "copper_block", count=12), ("Mais cobre, sempre", "More copper, always"),
         ("Leve %1$s blocos de cobre ao rei Bastião.", "Bring %1$s blocks of copper to King Bastião."),
         ("VOCÊ! Tem braço? Tem! Preciso de cobre! Muito cobre! O castelo já deu tudo o que tinha, até a minha cama!", "YOU! Got arms? You do! I need copper! Lots of copper! The castle gave all it had, even my bed!"),
         ("HA! Olha esse brilho! Agora a máquina tem corpo. Falta todo o resto!", "HA! Look at that shine! Now the machine has a body. Only everything else is missing!")),
        (dict(type="rescue", foes=((TR.SKELETON, 2), (TR.CREEPER, 1))), ("Aprendiz fujão", "The runaway apprentice"),
         ("O aprendiz do rei foi medir raios perto de %2$s. Ache-o e tire as criaturas de perto.", "The king's apprentice went to measure lightning near %2$s. Find them and clear the creatures around."),
         ("Perdi meu aprendiz! Mandei contar raios e a conta deve ter ficado alta. Traga-o antes da próxima nuvem!", "I lost my apprentice! I sent them to count bolts and the count must have run high. Fetch them before the next cloud!"),
         ("Voltou inteiro! E contou TREZENTOS E DOZE raios! Que dia lindo!", "Back in one piece! And counted THREE HUNDRED AND TWELVE bolts! What a lovely day!")),
        (dict(type="hunt", target=TR.CREEPER, count=3), ("Pavio com pernas", "A fuse with legs"),
         ("Vença %1$s Creepers da Tempestade. O rei quer saber como eles guardam o raio.", "Defeat %1$s Storm Creepers. The king wants to know how they hold the lightning."),
         ("Um creeper guarda um raio INTEIRO na barriga. A minha máquina guarda meio! Isso é um insulto!", "A creeper holds a WHOLE bolt in its belly. My machine holds half! That is an insult!"),
         ("Então é assim! Eles não guardam. Eles CONVIDAM! Genial! Assustador, mas genial!", "So that's how! They don't hold it. They INVITE it! Brilliant! Terrifying, but brilliant!")),
        (dict(type="treasure"), ("O projeto que faltava", "The missing blueprint"),
         ("Um X vermelho no chão, perto de %2$s. Cave e traga o projeto do velho relojoeiro.", "A red X on the ground near %2$s. Dig and bring back the old clockmaker's blueprint."),
         ("O velho relojoeiro desenhou a peça que me falta e ENTERROU o desenho. Quem faz isso? Eu faria isso!", "The old clockmaker drew the part I need and BURIED the drawing. Who does that? I would do that!"),
         ("É aqui! A mola vai AO CONTRÁRIO! Dez anos com a mola do lado errado!", "Here it is! The spring goes BACKWARDS! Ten years with the spring the wrong way round!")),
        (dict(type="camp", foes=((TR.GOLEM, 1, 2.5), (TR.SKELETON, 3))), ("O protótipo", "The prototype"),
         ("A máquina do rei fugiu e está perto de %2$s. Desligue-a, e o que veio atrás dela: %1$s ao todo.", "The king's machine escaped and is near %2$s. Shut it down, and whatever followed it: %1$s in all."),
         ("Funcionou! Funcionou DEMAIS! Saiu pela parede! Alguém precisa desligar, e o botão ficou nas costas!", "It worked! It worked TOO WELL! It left through the wall! Someone must turn it off, and the switch is on its back!"),
         ("Do braço dela eu fiz isto. Bata com força. Se não fizer barulho, bata de novo!", "I made this from its arm. Hit hard. If it makes no noise, hit again!")),
    ],
    "solaria": [
        (dict(type="deliver", target=MC + "gold_ingot", count=12), ("Um presente à altura", "A worthy gift"),
         ("Leve %1$s barras de ouro ao rei Azir.", "Bring %1$s gold ingots to King Azir."),
         ("Eu não preciso de ouro. Preciso saber se você se separa dele. Traga doze barras, e teremos o que conversar.", "I do not need gold. I need to know whether you can part with it. Bring twelve ingots and we shall have something to discuss."),
         ("Entregou sem contar duas vezes. O ouro volta para você em dobro, um dia. Eu sempre pago.", "You handed it over without counting twice. The gold will return to you doubled, one day. I always pay.")),
        (dict(type="parcel", place="town"), ("O contrato", "The contract"),
         ("Leve o contrato assinado à guilda de %2$s.", "Take the signed contract to the guild of %2$s."),
         ("Um bom contrato vale mais que um exército, e come menos. Leve este antes que o outro lado mude de ideia.", "A good contract is worth more than an army, and eats less. Take this one before the other side changes its mind."),
         ("Assinado, selado e entregue. Acabo de comprar três poços sem levantar da almofada.", "Signed, sealed and delivered. I just bought three wells without leaving my cushion.")),
        (dict(type="camp", foes=((BANDIT, 7), (BANDIT, 1, 3))), ("O preço da pimenta", "The price of pepper"),
         ("Um bando roubou a caravana real perto de %2$s. Vença os %1$s, com o chefe.", "A gang robbed the royal caravan near %2$s. Defeat all %1$s, leader included."),
         ("Roubaram a minha pimenta. Perdoo quem rouba pão. Pimenta, não.", "They stole my pepper. I forgive those who steal bread. Not pepper."),
         ("O cheiro já voltou à cozinha. Hoje você janta aqui, e o jantar não está no contrato.", "The scent is back in the kitchen. Tonight you dine here, and dinner is not in the contract.")),
        (dict(type="treasure"), ("A tumba sem nome", "The nameless tomb"),
         ("Um X vermelho no chão, perto de %2$s. Cave e traga o nome que apagaram.", "A red X on the ground near %2$s. Dig and bring back the name they erased."),
         ("Um rei antes de mim apagou o nome do irmão de todas as paredes. Falta uma. Quero saber quem era.", "A king before me erased his brother's name from every wall. One is left. I want to know who he was."),
         ("Farid. Ele se chamava Farid. Amanhã o nome volta às paredes, em ouro.", "Farid. His name was Farid. Tomorrow it returns to the walls, in gold.")),
        (dict(type="camp", foes=((SO.LION, 1, 2.5), (SO.HYENA, 4))), ("O sol que caminha", "The walking sun"),
         ("Um leão tão velho quanto a cidade está perto de %2$s, com a corte dele. Vença os %1$s.", "A lion as old as the city is near %2$s, with its court. Defeat all %1$s."),
         ("Dizem que o sol tem um filho e que ele caça ao meio-dia. Já tentei comprá-lo. Resta você.", "They say the sun has a child and that it hunts at noon. I tried to buy it. That leaves you."),
         ("Prometi pagar em dobro. Este sabre vale dez vezes. Eu fiz um péssimo negócio, e estou feliz.", "I promised to pay you double. This saber is worth ten times that. I made a terrible deal, and I am happy.")),
    ],
    "umbralia": [
        (dict(type="parcel", place="shop"), ("O bilhete em branco", "The blank note"),
         ("Leve um bilhete em branco a um lojista da capital. Ele vai entender.", "Take a blank note to a shopkeeper in the capital. They will understand."),
         ("Leve isto. Não há nada escrito, e quem recebe vai chorar. Os melhores segredos não precisam de tinta.", "Take this. Nothing is written on it, and whoever receives it will weep. The best secrets need no ink."),
         ("Você olhou o verso. Todos olham. Mas você me contou com os olhos, e isso eu respeito.", "You checked the back. Everyone does. But you told me with your eyes, and that I respect.")),
        (dict(type="hunt", target=UM.SPIDER, count=5), ("Fios cortados", "Cut threads"),
         ("Vença %1$s Aranhas das Sombras. Elas ouvem demais.", "Defeat %1$s Shadow Spiders. They hear too much."),
         ("Alguém escuta a minha sala pelos fios das aranhas. Corte cinco fios. Descubro o resto pelo silêncio.", "Someone listens to my hall through the spiders' threads. Cut five. I will learn the rest from the silence."),
         ("Que silêncio bonito. Agora sei quem parou de sorrir.", "What a lovely silence. Now I know who stopped smiling.")),
        (dict(type="rescue", foes=((UM.FUNGAL, 2), (UM.PANTHER, 1))), ("Quem sabia demais", "The one who knew too much"),
         ("Um informante da rainha sumiu perto de %2$s. Ache-o e tire as criaturas de perto.", "One of the queen's informants vanished near %2$s. Find them and clear the creatures around."),
         ("Um dos meus ouvidos se perdeu na névoa. Traga-o vivo. O que ele sabe só cabe na cabeça dele.", "One of my ears is lost in the mist. Bring them back alive. What they know only fits in their own head."),
         ("Voltou com medo e com um nome. O medo passa. O nome eu guardo.", "They came back with fear and with a name. The fear will pass. The name I keep.")),
        (dict(type="camp", foes=((UM.WITCH, 2), (BANDIT, 5), (BANDIT, 1, 3))), ("O nome guardado", "The name I kept"),
         ("O traidor e o bando dele se escondem perto de %2$s. Vença os %1$s.", "The traitor and their gang hide near %2$s. Defeat all %1$s."),
         ("O nome é de alguém que janta comigo. Não vou dizer qual cadeira ficou vazia. Você vai reconhecer.", "The name belongs to someone who dines with me. I will not say which chair is empty. You will recognize them."),
         ("A cadeira continua vazia. Sente-se nela, se quiser. Eu quero.", "The chair is still empty. Sit in it, if you wish. I wish it.")),
        (dict(type="camp", foes=((UM.TREE, 1, 2.5), (UM.PANTHER, 3))), ("A raiz de tudo", "The root of it all"),
         ("A primeira árvore acordou perto de %2$s. Vença-a, e o que dorme nos galhos: %1$s ao todo.", "The first tree woke near %2$s. Defeat it, and what sleeps in its branches: %1$s in all."),
         ("Toda a floresta sussurra o que uma única árvore escuta. Ela sabe o meu último segredo. Faça-a esquecer.", "The whole forest whispers what a single tree hears. It knows my last secret. Make it forget."),
         ("O segredo é este: eu nunca soube o nome de ninguém. Só fazia parecer. Agora ele é seu, com a adaga.", "The secret is this: I never knew anyone's name. I only made it seem so. Now it is yours, with the dagger.")),
    ],
}

ROLE = {"nevaria": ("Rainha de Nevária", "Queen of Nevaria"), "trovalia": ("Rei de Trovália", "King of Trovalia"),
        "solaria": ("Rei de Solária", "King of Solaria"), "umbralia": ("Rainha de Umbrália", "Queen of Umbralia")}

# Saudações por posição: forasteiro, amigo, cavaleiro, lorde. %s é o nome do jogador.
GREET = {
    "nevaria": [("Um rosto novo. Aqui ninguém passa fome nem mente duas vezes. Ajude o meu povo pelas guildas, e conversaremos.", "A new face. Here no one goes hungry, and no one lies twice. Help my people through the guilds, and we shall talk."),
                ("%s. Ouvi o seu nome junto do fogo, e falavam bem. Tenho algo que não peço a qualquer um.", "%s. I heard your name by the fire, and they spoke well of it. I have something I do not ask of just anyone."),
                ("Meu cavaleiro. A porta fica aberta para você, mesmo na nevasca.", "My knight. The door stays open for you, even in a blizzard."),
                ("%s, Guardião do Inverno. Sente-se. Com você eu não preciso medir as palavras.", "%s, Guardian of Winter. Sit. With you I need not measure my words.")],
    "trovalia": [("QUEM É? Ah, visita! Cuidado com o chão, ele dá choque! As guildas precisam de gente corajosa. Ou distraída!", "WHO'S THERE? Oh, a visitor! Mind the floor, it bites! The guilds need brave people. Or distracted ones!"),
                 ("%s! Chegou na hora! Segura aqui. NÃO, aí não! Tenho trabalho para você!", "%s! Right on time! Hold this. NO, not there! I have work for you!"),
                 ("MEU CAVALEIRO! Fiz um sino que toca quando você chega! Explodiu, mas tocou!", "MY KNIGHT! I made a bell that rings when you arrive! It blew up, but it rang!"),
                 ("%s, Senhor dos Raios! Que nome! Fui eu que inventei! O nome, não os raios!", "%s, Lord of Lightning! What a name! I invented it! The name, not the lightning!")],
    "solaria": [("Bem-vindo. Conversar é de graça; o resto se negocia. Faça o seu nome nas guildas e ele valerá mais que ouro aqui.", "Welcome. Talk is free; the rest is negotiable. Make your name in the guilds and it will be worth more than gold here."),
                ("%s, meu hóspede. Tenho uma proposta. Tenho sempre uma proposta.", "%s, my guest. I have a proposal. I always have a proposal."),
                ("Meu cavaleiro! Guardei uma almofada para você. A segunda melhor.", "My knight! I saved you a cushion. The second best."),
                ("Vizir %s. Troco dez conselheiros por uma conversa sua, e ainda peço troco.", "Vizier %s. I would trade ten advisers for one talk with you, and still ask for change.")],
    "umbralia": [("Eu sabia que você viria. Não sei por quê. É assim que os bons segredos começam. As guildas dirão quem você é.", "I knew you would come. I do not know why. That is how good secrets begin. The guilds will tell me who you are."),
                 ("%s. Falo o seu nome baixo, para ele durar. Tenho um segredo do tamanho da sua coragem.", "%s. I speak your name softly, so it lasts. I have a secret the size of your courage."),
                 ("Meu cavaleiro. As sombras já não perguntam quem é quando você passa.", "My knight. The shadows no longer ask who goes there when you pass."),
                 ("Mestre %s. Um de nós dois ainda guarda alguma coisa. Que bom.", "Master %s. One of us is still hiding something. How delightful.")],
}

# Três assuntos: (o que o jogador pergunta, a resposta).
TOPICS = {
    "nevaria": [(("Como é governar no gelo?", "What is it like to rule the ice?"), ("O gelo é honesto: mostra a rachadura antes de quebrar. As pessoas, nem sempre.", "Ice is honest: it shows the crack before it breaks. People, not always.")),
                (("O que Nevária ensina?", "What does Nevaria teach?"), ("A aguentar. Quem leva o nosso nome no título sofre menos com cada golpe.", "To endure. Whoever carries our name in a title suffers less from every blow.")),
                (("Fale dos outros reis.", "Tell me about the other rulers."), ("Bastião é barulho, Azir é preço e Morgana é silêncio. Confio mais no barulho.", "Bastião is noise, Azir is price and Morgana is silence. I trust the noise the most."))],
    "trovalia": [(("O que Vossa Majestade está inventando?", "What is Your Majesty inventing?"), ("Uma torradeira! Funciona com UM raio! Ainda não achei pão que aguente!", "A toaster! It runs on ONE bolt! I haven't found bread that survives it!")),
                 (("O que Trovália ensina?", "What does Trovalia teach?"), ("A ser RÁPIDO! O raio não espera ninguém! O nosso título deixa você mais ligeiro!", "To be FAST! Lightning waits for no one! Our title makes you quicker!")),
                 (("Fale dos outros reis.", "Tell me about the other rulers."), ("Isolda me mandou um casaco! Azir me mandou uma conta! Morgana me mandou NADA, e eu fiquei com medo!", "Isolda sent me a coat! Azir sent me a bill! Morgana sent me NOTHING, and that scared me!"))],
    "solaria": [(("Qual é o segredo da riqueza?", "What is the secret of wealth?"), ("Compre onde sobra e venda onde falta. O resto é sombra e água fresca, que também vendo.", "Buy where there is plenty and sell where there is none. The rest is shade and fresh water, which I also sell.")),
                (("O que Solária ensina?", "What does Solaria teach?"), ("A bater primeiro e bater bem. O nosso título põe mais força no seu braço.", "To strike first and strike well. Our title puts more strength in your arm.")),
                (("Fale dos outros reis.", "Tell me about the other rulers."), ("Isolda paga em dia. Bastião paga em peças. Morgana paga antes de eu cobrar, e isso me tira o sono.", "Isolda pays on time. Bastião pays in parts. Morgana pays before I ask, and it keeps me awake."))],
    "umbralia": [(("Quantos segredos a senhora guarda?", "How many secrets do you keep?"), ("Um a mais do que ontem. Você acaba de me dar outro, ao perguntar.", "One more than yesterday. You just gave me another by asking.")),
                 (("O que Umbrália ensina?", "What does Umbralia teach?"), ("A ouvir o que não se vê. O nosso título aumenta a sua magia.", "To hear what cannot be seen. Our title deepens your magic.")),
                 (("Fale dos outros reis.", "Tell me about the other rulers."), ("Isolda conta os guardas toda noite. Azir conta moedas. Bastião conta os dedos, por precaução.", "Isolda counts her guards every night. Azir counts coins. Bastião counts his fingers, to be safe."))],
}

# A pergunta do dia: (pergunta, (resposta que agrada, reação), (a outra, reação)).
ASK = {
    "nevaria": [(("Um guarda dormiu no posto e ninguém se feriu. O que você faria?", "A guard slept on duty and no one was hurt. What would you do?"),
                 (("Perguntaria por que estava tão cansado.", "Ask why they were so tired."), ("Dois turnos seguidos, por um colega doente. Boa pergunta. Eu a fiz também.", "Two shifts in a row, for a sick friend. A good question. I asked it too.")),
                 (("Expulsaria, para dar o exemplo.", "Dismiss them, to set an example."), ("Exemplo de quê? De que aqui não se pergunta? Não.", "An example of what? That here we don't ask? No."))),
                (("A lenha não chega para todos. Quem recebe primeiro?", "There isn't firewood for everyone. Who gets it first?"),
                 (("As casas com crianças e velhos.", "The homes with children and elders."), ("Sim. O castelo ficou por último, este ano e no passado.", "Yes. The castle came last, this year and the one before.")),
                 (("Quem pagar mais.", "Whoever pays the most."), ("Então Azir é que devia receber você.", "Then it is Azir who should be receiving you."))),
                (("Alguém me contou uma mentira para não me magoar. Devo agradecer?", "Someone lied to spare my feelings. Should I thank them?"),
                 (("Não. Prefira a verdade.", "No. Prefer the truth."), ("Direto como vento norte. É o que eu precisava ouvir.", "Straight as the north wind. It is what I needed to hear.")),
                 (("Sim, a intenção foi boa.", "Yes, they meant well."), ("Boas intenções também congelam. Mas ouvi você.", "Good intentions freeze too. But I heard you.")))],
    "trovalia": [(("A máquina faz TUM em vez de TIM. Aperto ou solto o parafuso?", "The machine goes THUD instead of DING. Tighten or loosen the screw?"),
                  (("Aperta e se afasta!", "Tighten it and step back!"), ("SE AFASTA! É isso que os meus conselheiros nunca dizem!", "STEP BACK! That's what my advisers never say!")),
                  (("Desliga a máquina.", "Turn the machine off."), ("Desligar? DESLIGAR? E como vou saber o que ela ia fazer?", "Turn it off? OFF? Then how will I know what it was going to do?"))),
                 (("Se você tivesse um raio de estimação, que nome daria?", "If you had a pet lightning bolt, what would you name it?"),
                  (("Faísca!", "Sparky!"), ("FAÍSCA! Perfeito! Melhor que \"Raio Número Nove\"!", "SPARKY! Perfect! Better than \"Bolt Number Nine\"!")),
                  (("Raios não são bichos.", "Lightning is not an animal."), ("Diga isso para o Nove. Ele ficou triste.", "Tell that to Nine. He's sad now."))),
                 (("Uma ponte que voa, ou um barco que anda?", "A bridge that flies, or a boat that walks?"),
                  (("Os dois, na mesma máquina.", "Both, in the same machine."), ("OS DOIS! Alguém anota! Cadê a pena? Quem comeu a pena?", "BOTH! Someone write that down! Where's the quill? Who ate the quill?")),
                  (("Uma ponte comum.", "An ordinary bridge."), ("Comum. Comum! Já temos dessas. Elas só ficam lá.", "Ordinary. Ordinary! We have those. They just stand there.")))],
    "solaria": [(("Um mercador pede cem por um tapete que vale trinta. Você faz o quê?", "A merchant asks a hundred for a rug worth thirty. What do you do?"),
                 (("Ofereço vinte e um chá.", "Offer twenty and a cup of tea."), ("O chá! O chá é que fecha o negócio. Você tem futuro.", "The tea! It's the tea that closes the deal. You have a future.")),
                 (("Pago cem e vou embora.", "Pay a hundred and leave."), ("Ofendeu o homem. Ele queria conversar.", "You insulted the man. He wanted to talk."))),
                (("Prefere um poço ou uma mina de ouro?", "Would you rather own a well or a gold mine?"),
                 (("Um poço.", "A well."), ("Todos bebem. Nem todos usam coroa. Muito bem.", "Everyone drinks. Not everyone wears a crown. Very good.")),
                 (("Uma mina de ouro.", "A gold mine."), ("E quando der sede, vai comprar água de quem? De mim.", "And when you get thirsty, who will you buy water from? Me."))),
                (("Meu filho perdeu mil Coroas em uma aposta. O que digo a ele?", "My son lost a thousand Crowns on a bet. What do I tell him?"),
                 (("Pergunte o que ele aprendeu.", "Ask him what he learned."), ("Se aprendeu, saiu barato. Vou cobrar dele a lição.", "If he learned, it was cheap. I shall charge him for the lesson.")),
                 (("Pague a dívida e esqueça.", "Pay the debt and forget it."), ("Dívida esquecida volta com juros. Sempre.", "A forgotten debt returns with interest. Always.")))],
    "umbralia": [(("Alguém deixou uma flor na minha janela. O que ela quer dizer?", "Someone left a flower on my window. What does it mean?"),
                  (("Que alguém sabe onde fica a janela.", "That someone knows where the window is."), ("Exatamente. Já mudei de quarto. A flor era bonita.", "Exactly. I have changed rooms. The flower was pretty.")),
                  (("Que alguém gosta da senhora.", "That someone is fond of you."), ("Que ideia doce. Guarde-a, você vai precisar.", "What a sweet thought. Keep it, you will need it."))),
                 (("Você contaria um segredo meu para salvar um amigo?", "Would you tell one of my secrets to save a friend?"),
                  (("Contaria, e viria avisar.", "I would, and I'd come to tell you."), ("A segunda metade da resposta vale mais que a primeira.", "The second half of that answer is worth more than the first.")),
                  (("Nunca contaria.", "Never."), ("Todos dizem \"nunca\". É a palavra que mais escuto antes de saber de tudo.", "Everyone says \"never\". It's the word I hear most before I learn everything."))),
                 (("De noite ou de dia, quando se mente melhor?", "By night or by day, when does one lie best?"),
                  (("De dia. De noite todos desconfiam.", "By day. At night everyone is wary."), ("Você já fez isso antes. Não me conte quando.", "You have done this before. Don't tell me when.")),
                  (("De noite, no escuro.", "At night, in the dark."), ("É o que todos acham. Por isso eu durmo de noite e escuto de dia.", "That is what everyone thinks. So I sleep at night and listen by day.")))],
}

KNIGHTED = {
    "nevaria": ("Levante-se, Cavaleiro Honorário de Nevária. O inverno sabe o seu nome.", "Rise, Honorary Knight of Nevaria. Winter knows your name."),
    "trovalia": ("LEVANTE-SE, Cavaleiro Honorário! Eu quase não acertei a sua orelha!", "RISE, Honorary Knight! I almost missed your ear!"),
    "solaria": ("Levante-se, Cavaleiro Honorário de Solária. Hoje, por conta da casa.", "Rise, Honorary Knight of Solaria. Today, it is on the house."),
    "umbralia": ("Levante-se, Cavaleiro Honorário de Umbrália. As sombras agora respondem por você.", "Rise, Honorary Knight of Umbralia. The shadows now answer for you."),
}

# Nome de quem é fortalecido, em cada missão que tem alguém assim.
FOES = {
    "story_nevaria_4": ("Capitão Desonrado", "Disgraced Captain"), "story_nevaria_5": ("Avô do Gelo", "Grandfather of Ice"),
    "story_trovalia_5": ("O Protótipo", "The Prototype"), "story_solaria_3": ("Ladrão de Pimenta", "Pepper Thief"),
    "story_solaria_5": ("Filho do Sol", "Child of the Sun"), "story_umbralia_4": ("Convidado Ausente", "Absent Guest"), "story_umbralia_5": ("Primeira Raiz", "First Root"),
}


def advanced(foes, condition, names):
    """Os ranks A e S de um país: um boss com condição, uma expedição, uma caçada em três etapas e os dois testes."""
    (rare, helper, hunter), (rule, minutes) = foes, condition
    boss, abroad, hunt, legend_foe = names
    alone = ("Sozinho, vença os %1$s inimigos no ponto marcado, dentro do tempo.", "Alone, defeat all %1$s enemies at the marked spot before time runs out.")
    return {
        "elite_boss": (dict(rank="A", type="hunt", target="#minesla:strong_bosses", count=2, rule=rule, minutes=minutes, points=160, coins=500), boss[0], boss[1]),
        "expedition": (dict(rank="A", type="camp", place="abroad", points=160, coins=500, foes=((BANDIT, 8), (BANDIT, 2, 2.5))), abroad[0], abroad[1]),
        "legend": (dict(rank="S", type="legend", points=300, coins=1000, foes=((hunter, 5, 1, 1), (hunter, 3, 1, 2), (rare, 1, 1, 2), (rare, 1, 4, 3), (helper, 3, 1, 3))), hunt[0], hunt[1:]),
        "trial_a": (dict(rank="A", type="trial", minutes=9, foes=((rare, 2, 1.3), (hunter, 4), (helper, 2))), ("Teste do rank A", "Rank A trial"), alone),
        "trial_s": (dict(rank="S", type="trial", minutes=10, foes=((rare, 1, 3), (rare, 1), (helper, 4))), ("Teste do rank S", "Rank S trial"), alone),
    }, legend_foe


ABROAD_TEXT = ("Um bando que assalta os dois lados da fronteira se esconde em outro país, perto de %2$s. Vença os %1$s.",
               "A gang that raids both sides of the border hides in another country, near %2$s. Defeat all %1$s.")
ADVANCED = {
    "nevaria": advanced((TROLL, BEAR, WOLF), ("no_food", 0), (
        (("Duas noites sem fogueira", "Two nights without a fire"), ("Vença %1$s bosses sem comer nem beber nada durante cada luta.", "Defeat %1$s bosses without eating or drinking during each fight.")),
        (("Além da neve", "Beyond the snow"), ABROAD_TEXT),
        (("A Geada que Anda", "The Walking Frost"), ("Etapa 1 de 3: a alcateia dela passou perto de %2$s. Vença os lobos e ache o rastro.", "Stage 1 of 3: its pack passed near %2$s. Defeat the wolves and find the trail."),
         ("Etapa 2 de 3: o rastro leva para mais longe. Vença quem ficou para trás.", "Stage 2 of 3: the trail leads farther. Defeat those left behind."),
         ("Etapa 3 de 3: ela está lá. Vença a Geada que Anda e os ursos dela.", "Stage 3 of 3: it is there. Defeat the Walking Frost and its bears.")),
        ("Geada que Anda", "The Walking Frost"))),
    "trovalia": advanced((TR.GOLEM, TR.FALCON, TR.SKELETON), ("fast", 4), (
        (("Dois relâmpagos", "Two bolts"), ("Vença %1$s bosses em menos de 4 minutos cada, contados desde que aparecem.", "Defeat %1$s bosses in under 4 minutes each, counted from when they appear.")),
        (("Além da tempestade", "Beyond the storm"), ABROAD_TEXT),
        (("O Trovão de Bronze", "The Bronze Thunder"), ("Etapa 1 de 3: esqueletos guardam peças dele perto de %2$s. Vença-os e ache o rastro.", "Stage 1 of 3: skeletons guard its parts near %2$s. Defeat them and find the trail."),
         ("Etapa 2 de 3: as peças apontam para mais longe. Vença quem as protege.", "Stage 2 of 3: the parts point farther away. Defeat those who guard them."),
         ("Etapa 3 de 3: ele se montou de novo. Vença o Trovão de Bronze e os falcões.", "Stage 3 of 3: it put itself back together. Defeat the Bronze Thunder and its falcons.")),
        ("Trovão de Bronze", "The Bronze Thunder"))),
    "solaria": advanced((SO.LION, SO.SCORPION, SO.HYENA), ("no_spell", 0), (
        (("Duas coroas, um braço", "Two crowns, one arm"), ("Vença %1$s bosses sem conjurar magias durante cada luta.", "Defeat %1$s bosses without casting spells during each fight.")),
        (("Além das dunas", "Beyond the dunes"), ABROAD_TEXT),
        (("O Rei do Meio-Dia", "The Noon King"), ("Etapa 1 de 3: as hienas dele comem perto de %2$s. Vença-as e ache o rastro.", "Stage 1 of 3: its hyenas feed near %2$s. Defeat them and find the trail."),
         ("Etapa 2 de 3: as pegadas queimadas seguem para mais longe. Vença quem ficou.", "Stage 2 of 3: the burnt tracks lead farther. Defeat those left behind."),
         ("Etapa 3 de 3: ele espera por você. Vença o Rei do Meio-Dia e os escorpiões.", "Stage 3 of 3: it awaits you. Defeat the Noon King and its scorpions.")),
        ("Rei do Meio-Dia", "The Noon King"))),
    "umbralia": advanced((UM.TREE, UM.WITCH, UM.PANTHER), ("no_potion", 0), (
        (("Dois frascos cheios", "Two full flasks"), ("Vença %1$s bosses sem beber poções durante cada luta.", "Defeat %1$s bosses without drinking potions during each fight.")),
        (("Além da névoa", "Beyond the mist"), ABROAD_TEXT),
        (("A Floresta que Lembra", "The Forest That Remembers"), ("Etapa 1 de 3: panteras vigiam perto de %2$s. Vença-as e ache o rastro.", "Stage 1 of 3: panthers keep watch near %2$s. Defeat them and find the trail."),
         ("Etapa 2 de 3: as raízes seguem para mais longe. Vença quem ficou de guarda.", "Stage 2 of 3: the roots lead farther. Defeat those left on guard."),
         ("Etapa 3 de 3: ela acordou. Vença a Floresta que Lembra e as bruxas dela.", "Stage 3 of 3: it is awake. Defeat the Forest That Remembers and its witches.")),
        ("Floresta que Lembra", "The Forest That Remembers"))),
}

for table, extra in ((STORY, alem.STORY), (ROLE, alem.ROLE), (GREET, alem.GREET), (TOPICS, alem.TOPICS), (ASK, alem.ASK), (KNIGHTED, alem.KNIGHTED),
                     (FOES, alem.FOES), (ADVANCED, alem.ADVANCED)):
    table.update(extra)

TEXT = {
    **alem.TEXT,
    "gui.minesla.titles": ("Títulos", "Titles"), "gui.minesla.titles.use": ("Usar", "Use"), "gui.minesla.titles.stop": ("Tirar", "Remove"),
    "gui.minesla.titles.locked": ("%1$s. %2$s", "%1$s. %2$s"), "gui.minesla.titles.hint": ("Você pode usar 2 títulos ao mesmo tempo. Role para ver todos.", "You can use 2 titles at once. Scroll to see them all."),
    "gui.minesla.goodbye": ("Até logo.", "Farewell."), "gui.minesla.knights_only": ("Só Cavaleiro", "Knights only"),
    "standing.minesla.wanted": ("Procurado", "Wanted"), "standing.minesla.stranger": ("Forasteiro", "Stranger"), "standing.minesla.knight": ("Cavaleiro Honorário", "Honorary Knight"),
    "standing.minesla.friend": ("Amigo", "Friend"), "standing.minesla.lord": ("Lorde", "Lord"),
    "title.minesla.effect_every": ("+%s%% em tudo, menos Defesa", "+%s%% to all but Defense"), "title.minesla.effect": ("+%1$s%% de %2$s", "+%1$s%% %2$s"), "title.minesla.effect_all": ("+%1$s%% em cinco status e +%2$s corações", "+%1$s%% to five stats and +%2$s hearts"),
    "title.minesla.how": ("%1$s de reputação em %2$s", "%1$s reputation in %2$s"),
    "title.minesla.nevaria_friend": ("Amigo da Lareira", "Friend of the Hearth"), "title.minesla.nevaria_lord": ("Guardião do Inverno", "Guardian of Winter"),
    "title.minesla.trovalia_friend": ("Aprendiz da Tempestade", "Storm Apprentice"), "title.minesla.trovalia_lord": ("Senhor dos Raios", "Lord of Lightning"),
    "title.minesla.solaria_friend": ("Hóspede do Sol", "Guest of the Sun"), "title.minesla.solaria_lord": ("Vizir Dourado", "Golden Vizier"),
    "title.minesla.umbralia_friend": ("Iniciado das Sombras", "Initiate of Shadows"), "title.minesla.umbralia_lord": ("Mestre dos Segredos", "Master of Secrets"),
    **{f"title.minesla.{country}_knight": (f"Cavaleiro Honorário de {pt}", f"Honorary Knight of {en}") for country, (pt, en) in {
        "nevaria": ("Nevária", "Nevaria"), "trovalia": ("Trovália", "Trovalia"), "solaria": ("Solária", "Solaria"), "umbralia": ("Umbrália", "Umbralia")}.items()},
    "title.minesla.bounty_hunter": ("Caçador de Recompensas", "Bounty Hunter"), "title.minesla.bounty_hunter.how": ("Cumpra 20 contratos", "Fulfil 20 contracts"),
    "title.minesla.public_enemy": ("Inimigo Público", "Public Enemy"), "title.minesla.public_enemy.how": ("Seja procurado em 3 reinos", "Be wanted in 3 kingdoms"),
    "title.minesla.dungeon_lord": ("Senhor das Dungeons", "Dungeon Lord"), "title.minesla.dungeon_lord.how": ("Vença os 6 bosses", "Defeat all 6 bosses"),
    "message.minesla.reputation": ("%1$s de reputação em %2$s (%3$s)", "%1$s reputation in %2$s (%3$s)"),
    "message.minesla.wanted": ("Você é procurado em %s. Os guardas atacam e as lojas fecham. Fale com o emissário, do lado de fora do portão sul.", "You are wanted in %s. Guards attack and shops close. Talk to the emissary, outside the south gate."),
    "message.minesla.pardoned": ("Seu nome está limpo em %s.", "Your name is clear in %s."),
    "message.minesla.title_earned": ("Novo título: %1$s (%2$s). Escolha na tela de status.", "New title: %1$s (%2$s). Pick it on the status screen."),
    "talk.minesla.closed": ("Não atendo procurados. Resolva isso com o emissário, lá fora.", "I don't serve the wanted. Sort it out with the emissary outside."),
    "talk.minesla.guard.halt.0": ("Parado aí! Você é procurado!", "Halt! You are wanted!"), "talk.minesla.guard.halt.1": ("É aquele do cartaz! Peguem!", "It's the one on the poster! Get them!"),
    "talk.minesla.guard.halt.2": ("Largue a arma, em nome do reino!", "Drop your weapon, in the name of the kingdom!"),
    "job.minesla.ruler": ("Governante", "Ruler"), "job.minesla.sentinel": ("Guarda real", "Royal guard"), "job.minesla.emissary": ("Emissário", "Emissary"),
    "job.minesla.emissary.of": ("Emissário de %s", "Emissary of %s"),
    "talk.minesla.emissary.clean": ("Seu nome está limpo em %1$s: %2$s de reputação. Se um dia der problema, eu fico sempre aqui fora.", "Your name is clear in %1$s: %2$s reputation. If trouble ever finds you, I'm always out here."),
    "talk.minesla.emissary.wanted": ("%1$s quer a sua cabeça: %2$s de reputação. Eu quero só resolver. Pague a multa ou traga algo de que o povo precise. O tempo também ajuda, 10 pontos por dia.",
                                     "%1$s wants your head: %2$s reputation. I just want it settled. Pay the fine or bring something the people need. Time helps too, 10 points a day."),
    "talk.minesla.emissary.fine": ("Pagar a multa inteira: %s Coroas", "Pay the whole fine: %s Crowns"), "talk.minesla.emissary.fine_part": ("Pagar %1$s Coroas (+%2$s)", "Pay %1$s Crowns (+%2$s)"),
    "talk.minesla.emissary.pardon": ("Entregar %1$s× %2$s (+%3$s)", "Hand over %1$s× %2$s (+%3$s)"), "talk.minesla.emissary.pardon_done": ("%1$s× %2$s: entregue hoje", "%1$s× %2$s: delivered today"),
    "talk.minesla.emissary.thanks": ("Pronto. Pode entrar pela porta da frente.", "Done. You may use the front door."),
    "court.minesla.deliver": ("Majestade, está feito: %s", "Your Majesty, it is done: %s"), "court.minesla.story": ("Há algo em que eu possa ajudar?", "Is there anything I can help with?"),
    "court.minesla.story_locked": ("Missões do trono: só para Amigos do reino (100)", "Quests of the throne: only for Friends of the kingdom (100)"),
    "court.minesla.knight": ("Vim receber o título de Cavaleiro Honorário.", "I came to be made an Honorary Knight."), "court.minesla.house": ("Sobre a casa na capital...", "About the house in the capital..."),
    "court.minesla.ask": ("Vossa Majestade quer a minha opinião?", "Would Your Majesty like my opinion?"), "court.minesla.accept": ("Pode contar comigo.", "You can count on me."),
    "court.minesla.later": ("Agora não.", "Not now."), "court.minesla.accepted": ("%1$s. %2$s", "%1$s. %2$s"),
    "court.minesla.no_house": ("Todas as casas do bairro nobre já têm dono. Volte outro dia.", "Every house in the nobles' quarter is taken. Come back another day."),
    "court.minesla.house_given": ("A casa é sua, na altura de %1$s, %2$s. O Atlas mostra o caminho. Lá dentro, faça as mudanças que quiser.", "The house is yours, near %1$s, %2$s. The Atlas shows the way. Change whatever you like inside."),
    "entity.minesla.adventurer": ("Aventureiro", "Adventurer"),
}


def texts():
    every = dict(TEXT)
    for country in STORY:
        base = f"court.minesla.{country}."
        every[base + "role"] = ROLE[country]
        every[base + "knighted"] = KNIGHTED[country]
        for standing, line in zip(("stranger", "friend", "knight", "lord"), GREET[country]):
            every[base + "greet." + standing] = line
        for i, (question, answer) in enumerate(TOPICS[country]):
            every[f"{base}topic.{i}"], every[f"{base}topic.{i}.answer"] = question, answer
        for i, (question, *answers) in enumerate(ASK[country]):
            every[f"{base}ask.{i}"] = question
            for j, (label, reply) in enumerate(answers):
                every[f"{base}ask.{i}.{j}"], every[f"{base}ask.{i}.{j}.reply"] = label, reply
        for i, (_, title, description, offer, thanks) in enumerate(STORY[country], 1):
            quest = f"quest.minesla.story_{country}_{i}"
            every[quest], every[quest + ".desc"] = title, description
            every[f"{base}story.{i}.offer"], every[f"{base}story.{i}.thanks"] = offer, thanks
        prefix = "" if country == "nevaria" else country + "_"
        rows, legend = ADVANCED[country]
        for name, (quest, title, description) in rows.items():
            key = f"quest.minesla.{prefix}{name}"
            every[key] = title
            if quest["type"] == "legend":
                every[key + ".desc"] = description[0]
                every.update({f"{key}.desc.{stage}": text for stage, text in enumerate(description, 1)})
            else:
                every[key + ".desc"] = description
        every[f"quest.minesla.{prefix}legend.foe"] = legend
        for name in ("trial_a", "trial_s") if "trial_a" in rows else ():
            every[f"quest.minesla.{prefix}{name}.foe"] = ("Provação", "The Ordeal")
        every[f"quest.minesla.{prefix}expedition.foe"] = ("Chefe da Fronteira", "Border Boss")
    every.update({f"quest.minesla.{name}.foe": text for name, text in FOES.items()})
    return every


def quests():
    """(país, id, definição) de tudo o que está aqui."""
    ranks, coins = ("E", "D", "D", "C", "B"), (150, 200, 250, 350, 700)
    for country, rows in STORY.items():
        for i, (quest, *_) in enumerate(rows, 1):
            yield country, f"story_{country}_{i}", {"rank": ranks[i - 1], "coins": coins[i - 1], **quest, "story": i}
        prefix = "" if country == "nevaria" else country + "_"
        for name, (quest, *_) in ADVANCED[country][0].items():
            yield country, prefix + name, quest
