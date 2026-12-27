"""A batalha final: a história de unir os seis reis, as falas das cenas e da luta e o nome da arma. Usado pelos outros geradores."""

SKILL = ("dragons_dusk", "dragon_breath")
WEAPON_TEXT = ("Crepúsculo do Dragão", "Seis pedras, seis reinos e o último sopro dele.", "Dragon's Dusk", "Six stones, six kingdoms and its last breath.")
SKILL_TEXT = ("Sopro do Vazio", "Um sopro que segue a mira e atravessa todos no caminho.", "Void Breath", "A breath that follows your aim and pierces everything in its path.")

# reino: o pedido do jogador, respondido; a resposta depois do sim
PLEA = {
    "estelaria": (("Você também sente? Quando vencemos o dragão do Fim, algo maior abriu os olhos atrás dele. Eu o chamo de Dragão do Vazio, e nenhum reino o vence sozinho. Eu iria até os outros reis, mas não me ouvem há cem anos. A você, talvez ouçam.",
                   "You feel it too? When we beat the dragon of the End, something larger opened its eyes behind it. I call it the Void Dragon, and no kingdom can beat it alone. I would go to the other rulers, but they have not listened to me in a hundred years. They may listen to you."),
                  ("Comece por Rubra, em Cindária. Ela viu o que eu vi. Depois, os quatro da superfície, na ordem que quiser. Quando os seis estiverem juntos, volte aqui.",
                   "Start with Rubra, in Cindária. She saw what I saw. Then the four on the surface, in any order. When all six stand together, come back here.")),
    "cindaria": (("Orin mandou você? Então ele também viu. Faz um mês que as forjas do fundo se apagam sozinhas, e ferro frio não mente. Meu povo sabe bater. Só faltava alguém dizer onde.",
                  "Orin sent you? Then he saw it too. For a month the deepest forges have been going out on their own, and cold iron does not lie. My people know how to strike. We only needed someone to say where."),
                 ("Dez dos meus melhores vão comigo. Agora convença os quatro lá de cima. Se reclamarem do calor, diga que o vazio é mais frio.",
                  "Ten of my best go with me. Now convince the four up there. If they complain about the heat, tell them the void is colder.")),
    "nevaria": (("Um dragão que apaga o céu. No Norte ninguém fica do lado de fora no frio, e o mundo inteiro está prestes a ficar. Você me garante que os outros vão?",
                 "A dragon that puts out the sky. In the North no one is left out in the cold, and the whole world is about to be. Do you promise the others will go?"),
                ("Então Nevária vai. O meu gelo segura o que as espadas não seguram. Procure o meu escudo quando ele respirar fundo.",
                 "Then Nevária goes. My ice stops what swords cannot. Look for my shield when it draws a deep breath.")),
    "trovalia": (("Uma coisa que voa e que eu ainda não derrubei? Isso me ofende. As tempestades de Trovália têm endereço, jovem, basta apontar.",
                  "Something that flies and that I have not brought down yet? I take offence. The storms of Trovália have an address, young one, just point."),
                 ("Combinado! Quando ele passar tempo demais lá em cima, eu trago o céu para baixo com ele junto.",
                  "Done! When it spends too long up there, I will bring the sky down with it inside.")),
    "solaria": (("Um inimigo que vive no escuro, e você vem buscar o Sol. Faz sentido. Mas eu não mando a minha gente aonde não vou.",
                 "An enemy that lives in the dark, and you come to fetch the Sun. It makes sense. But I do not send my people where I would not go."),
                ("Eu mesmo vou. As escamas dele nunca viram o meio-dia. Vou apresentar os dois.",
                 "I will go myself. Its scales have never seen noon. I will introduce them.")),
    "umbralia": (("Os cogumelos andam sussurrando um nome que ninguém ensinou a eles. Eu esperava que alguém viesse perguntar. Você sabe que nem todos voltam disso?",
                  "The mushrooms have been whispering a name no one taught them. I was hoping someone would come and ask. You know that not everyone comes back from this?"),
                 ("Então eu preciso ir, para que mais gente volte. Fique perto do meu círculo quando doer.",
                  "Then I must go, so that more of them do. Stay near my circle when it hurts.")),
}

# reino: chegada, ajoelhar, levantar, ajuda 1, ajuda 2
LINES = {
    "nevaria": (("O Norte está aqui, Orin.", "The North is here, Orin."), ("O gelo... segura...", "The ice... holds..."), ("Ainda não acabou o inverno.", "Winter is not over yet."),
                ("Atrás do gelo!", "Behind the ice!"), ("Para o escudo!", "To the shield!")),
    "trovalia": (("Espero que tenha comida nessa reunião!", "I hope there is food at this meeting!"), ("Só um minuto... estou contando os raios.", "One minute... I am counting the lightning."), ("De pé! Cadê o lagarto?", "On my feet! Where is that lizard?"),
                 ("Desce daí!", "Get down from there!"), ("Um raio para você!", "Have some lightning!")),
    "solaria": (("O Sol não se atrasa.", "The Sun is never late."), ("Um eclipse. Passa.", "An eclipse. It passes."), ("Já é dia de novo.", "It is day again."),
                ("Queime!", "Burn!"), ("As escamas dele estão em brasa. Agora!", "Its scales are glowing. Now!")),
    "umbralia": (("Senti cheiro de coragem. E de medo.", "I smelled courage. And fear."), ("Deixem-me ouvir o chão um pouco.", "Let me listen to the ground a while."), ("A terra disse que ainda não é hora.", "The earth says it is not time yet."),
                 ("Venham para o círculo!", "Come to the circle!"), ("Respire. Eu cuido disso.", "Breathe. I will see to it.")),
    "cindaria": (("Onde está o bicho? Trouxe o martelo.", "Where is the beast? I brought the hammer."), ("Ferro dobra... não quebra.", "Iron bends... it does not break."), ("Pronto. Mais uma rodada.", "There. Another round."),
                 ("Com raiva! Batam com raiva!", "With rage! Strike with rage!"), ("Ninguém para até ele parar!", "No one stops until it stops!")),
    "estelaria": (("", ""), ("As estrelas... piscaram.", "The stars... flickered."), ("Eu não vim até aqui para ver isso do chão.", "I did not come this far to watch from the floor."),
                  ("O portal leva até as costas dele!", "The gate leads behind it!"), ("Por aqui, rápido!", "This way, quickly!")),
}

TEXT = {
    "finale.minesla.ask_dark": ("Vossa Majestade parece preocupado.", "Your Majesty looks worried."), "finale.minesla.ask": ("Orin pede a união dos seis reinos.", "Orin asks for the six kingdoms to unite."),
    "finale.minesla.ask_gather": ("Sobre o Dragão do Vazio...", "About the Void Dragon..."), "finale.minesla.promise": ("Vou até o fim.", "I will see it through."),
    "finale.minesla.stranger": ("É um pedido enorme, e eu mal conheço você. Faltam %1$s de reputação para eu confiar o meu exército (você tem %2$s). Ajude o meu povo primeiro.", "That is an enormous request, and I barely know you. You need %1$s more reputation before I trust you with my army (you have %2$s). Help my people first."),
    "finale.minesla.at_war": ("Lutar ao lado de %1$s? Enquanto esta guerra durar, nem pensar. Espere ela acabar ou leve uma carta de paz.", "Fight beside %1$s? Not while this war lasts. Wait for it to end or carry a letter of peace."),
    "finale.minesla.ask_peace": ("Falar da guerra e da paz.", "Talk about the war and peace."), "finale.minesla.ask_favor": ("Em que posso ajudar o seu povo?", "How can I help your people?"),
    "finale.minesla.favor": ("Leve isto: %1$s. %2$s Entregue em qualquer guilda daqui.", "Take this: %1$s. %2$s Hand it in at any guild here."),
    "finale.minesla.favor_full": ("Você já carrega missões demais. Termine uma e volte.", "You already carry too many quests. Finish one and come back."),
    "finale.minesla.favor_none": ("Hoje não há nada à sua altura. Tente a guilda.", "There is nothing worthy of you today. Try the guild."),
    "finale.minesla.joined": ("%1$s vai lutar ao seu lado. Reinos unidos: %2$s de 6.", "%1$s will fight at your side. United kingdoms: %2$s of 6."),
    "finale.minesla.united": ("Os seis reinos estão unidos! Nenhuma guerra começa até a batalha. Volte ao rei Orin, em Estelária.", "The six kingdoms are united! No war will start until the battle. Return to King Orin, in Estelária."),
    "finale.minesla.go": ("Estou pronto. Chame os reis.", "I am ready. Call the rulers."), "finale.minesla.prepare": ("Preciso me preparar.", "I need to prepare."),
    "finale.minesla.estelaria.gather": ("Os seis aceitaram. Não sei se você entende o tamanho disso. Quando eu chamar, eles vêm, e eu abro o portal. Quem estiver nesta sala vai junto: agora, %1$s. Se todos caírem, tentamos de novo no dia seguinte. Está pronto?", "All six said yes. I am not sure you see how large that is. When I call, they will come, and I will open the portal. Whoever is in this room goes too: right now, %1$s. If everyone falls, we try again the next day. Are you ready?"),
    "finale.minesla.estelaria.again": ("O vazio nunca fica vazio por muito tempo. Outro abriu os olhos. Quem estiver nesta sala vai junto: agora, %1$s. Vamos?", "The void never stays empty for long. Another has opened its eyes. Whoever is in this room goes too: right now, %1$s. Shall we?"),
    "finale.minesla.estelaria.tomorrow": ("Os soldados ainda estão se recuperando. Descanse você também, e tentamos amanhã.", "The soldiers are still recovering. Rest as well, and we will try tomorrow."),
    "finale.minesla.estelaria.war": ("%1$s e %2$s estão em guerra. Não posso pôr os dois na mesma sala. Leve uma carta de paz a um deles e volte.", "%1$s and %2$s are at war. I cannot put them in the same room. Carry a letter of peace to one of them and come back."),
    "finale.minesla.estelaria.busy": ("Os reis já estão na arena. Espere eles voltarem.", "The rulers are already in the arena. Wait for them to return."),
    "finale.minesla.estelaria.council": ("Seis tronos vazios hoje. Que valha a pena.", "Six empty thrones today. Let it be worth it."), "finale.minesla.estelaria.open": ("Fiquem juntos. Do outro lado não há chão, só o que eu fiz.", "Stay together. There is no ground on the other side, only what I made."),
    "finale.minesla.estelaria.dark": ("Silêncio. Ele está ouvindo.", "Quiet. It is listening."), "finale.minesla.nevaria.stand": ("Pelos seis reinos!", "For the six kingdoms!"),
    "finale.minesla.nevaria.domes": ("Ele vai explodir! Para dentro do gelo, agora!", "It is going to burst! Into the ice, now!"), "finale.minesla.trovalia.stage.2": ("Agora ele voa! Aguentem até o meu raio!", "Now it flies! Hold on until my lightning!"),
    "finale.minesla.umbralia.stage.3": ("O chão está morrendo. Venham para o meio!", "The ground is dying. Come to the middle!"), "finale.minesla.cindaria.stage.4": ("Ele está com medo! Acabem com isso!", "It is afraid! Finish it!"),
    "finale.minesla.solaria.won": ("Amanheceu.", "Dawn has come."), "finale.minesla.estelaria.won": ("O nome de vocês vai ficar no céu.", "Your names will stay in the sky."),
    "finale.minesla.begin": ("O Dragão do Vazio despertou. Os reis ajudam, mas quem decide a luta é você.", "The Void Dragon is awake. The rulers help, but the fight is yours to decide."),
    "finale.minesla.stage.2": ("O dragão alça voo. Estrelas mortas começam a cair.", "The dragon takes to the air. Dead stars begin to fall."), "finale.minesla.stage.3": ("A borda da arena está caindo! Fendas do vazio se abrem.", "The edge of the arena is falling! Void rifts are opening."),
    "finale.minesla.stage.4": ("O dragão junta tudo o que lhe resta. Cuidado com a explosão!", "The dragon gathers all it has left. Beware of the blast!"),
    "finale.minesla.domes": ("Entre em um escudo de gelo!", "Get inside an ice shield!"), "finale.minesla.army": ("Exército dos seis reinos: %1$s de %2$s", "Army of the six kingdoms: %1$s of %2$s"),
    "finale.minesla.caught": ("O portal de Orin segurou você.", "Orin's portal caught you."), "finale.minesla.fallen": ("Você caiu e acordou em Estelária, com tudo o que tinha. O grupo ainda luta.", "You fell and woke up in Estelária with everything you had. The group still fights."),
    "finale.minesla.lost": ("Você caiu e acordou em Estelária, com tudo o que tinha. Os soldados se recuperam, e dá para tentar de novo no próximo dia do jogo.", "You fell and woke up in Estelária with everything you had. The soldiers will recover, and you can try again on the next game day."),
    "finale.minesla.prize": ("Os seis reinos agradecem: +%1$s Coroas.", "The six kingdoms thank you: +%1$s Crowns."), "marker.minesla.unite": ("Convencer: %1$s", "Convince: %1$s"), "marker.minesla.gather": ("Orin espera: %1$s", "Orin awaits: %1$s"),
    "title.minesla.hero_of_six": ("Herói dos Seis Reinos", "Hero of the Six Kingdoms"), "title.minesla.hero_of_six.how": ("Vença o Dragão do Vazio", "Defeat the Void Dragon"),
    "news.minesla.dragon": ("O Dragão do Vazio caiu! %1$s e os seis reis voltaram para casa.", "The Void Dragon has fallen! %1$s and the six rulers came home."),
    "border.minesla.duty.ally": ("Soldado de %s", "Soldier of %s"), "entity.minesla.void_dragon": ("Dragão do Vazio", "Void Dragon"), "entity.minesla.monarch": ("Rei", "Ruler"), "entity.minesla.boon": ("Ajuda dos reis", "Rulers' aid"),
}


def texts():
    every = dict(TEXT)
    for country, (plea, accepted) in PLEA.items():
        every[f"finale.minesla.{country}.plea"], every[f"finale.minesla.{country}.accepted"] = plea, accepted
    for country, lines in LINES.items():
        for key, line in zip(("arrive", "kneel", "rise", "help.0", "help.1"), lines):
            if line[0]:
                every[f"finale.minesla.{country}.{key}"] = line
    return every
