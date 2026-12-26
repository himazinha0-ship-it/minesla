"""Os vinte aventureiros, os doze procurados e os contratos de caça: falas, notícias, missões e o quadro das praças.

``gerar_reinos.py`` lê tudo. Texto é sempre (português, inglês). Quem são, o nível e a arma ficam em ``Hero`` e ``Outlaw``.
"""

MOD, MC = "minesla:", "minecraft:"

# O que cada um conta de si na primeira conversa.
BIOS = {
    "nilo": ("O-oi! Eu sou o Nilo. Entrei na guilda semana passada. Já venci três aranhas! Bom... duas. Uma fugiu.",
             "H-hi! I'm Nilo. I joined the guild last week. I've beaten three spiders already! Well... two. One ran away."),
    "pipa": ("Pipa Trovisco! Se sentir cheiro de queimado, sou eu. Se não sentir, corra: ainda vai acontecer.",
             "Pipa Trovisco! If you smell something burning, that's me. If you don't, run: it hasn't happened yet."),
    "tomas": ("Ah... Tomas. Eu caço com arco. De longe. Bem de longe. É mais... calmo.", "Ah... Tomas. I hunt with a bow. From afar. Very far. It's... calmer."),
    "jade": ("Guarde este nome: Jade Turquesa. Um dia você vai contar que falou comigo antes da fama!",
             "Remember this name: Jade Turquesa. One day you'll tell people you met me before I was famous!"),
    "orlo": ("Sou Orlo. Curo feridas e, quando preciso, também as faço. Prefiro a primeira parte.",
             "I am Orlo. I heal wounds and, when I must, I make them too. I prefer the first part."),
    "bruna": ("Bruna Carvalhal. Meu escudo já segurou um golem inteiro. O golem não gostou.", "Bruna Carvalhal. My shield once held back a whole golem. The golem did not enjoy it."),
    "kasim": ("Kasim Falcão, ladrão aposentado. A bolsa? Que bolsa? Ah, esta. Toma, é sua. Força do hábito.",
              "Kasim Falcão, retired thief. The purse? What purse? Oh, this one. Here, it's yours. Old habits."),
    "helga": ("Helga. O machado também se chama Helga. Não pergunte.", "Helga. The axe is also called Helga. Don't ask."),
    "lena": ("Lena Velafria. Estudo o que existe entre as coisas. Às vezes, o que existe entre elas também me estuda.",
             "Lena Velafria. I study what lies between things. Sometimes what lies between them studies me back."),
    "dario": ("Dario Estrelasul, a lança mais rápida de Solária! Quem disse? Eu. Agora mesmo. Preste atenção.",
              "Dario Estrelasul, the fastest spear in Solaria! Says who? Me. Just now. Pay attention."),
    "yrsa": ("Yrsa. Não gosto de conversa, de multidão nem de flecha torta. Você é só o primeiro, por enquanto.",
             "Yrsa. I dislike talk, crowds and crooked arrows. You are only the first of those, so far."),
    "magnus": ("Magnus Trenobom. Trinta invernos de estrada. O que aprendi cabe em uma frase: leve meias secas.",
               "Magnus Trenobom. Thirty winters on the road. All I learned fits in one line: pack dry socks."),
    "sibila": ("Sibila Vinhanegra. Você só me viu porque eu deixei. Sorria, foi um elogio.", "Sibila Vinhanegra. You only saw me because I let you. Smile, that was a compliment."),
    "rufo": ("Rufo Faísca. Caí de três torres e fui atingido por nove raios. O décimo eu mando de volta.",
             "Rufo Faísca. I fell off three towers and took nine lightning bolts. The tenth goes back where it came from."),
    "safira": ("Safira Duna. O deserto me ensinou a queimar devagar. Meus inimigos preferiam que fosse rápido.",
               "Safira Duna. The desert taught me to burn slowly. My enemies would rather it were quick."),
    "edgar": ("Edgar Corvonegro. Uma lâmina, uma palavra, uma vida. Procuro não gastar nenhuma à toa.",
              "Edgar Corvonegro. One blade, one word, one life. I try not to waste any of them."),
    "freya": ("Sou Freya. Dizem que congelei meu coração para ganhar poder. É mentira. Ele só é paciente.",
              "I am Freya. They say I froze my heart for power. It's a lie. It is merely patient."),
    "otto": ("Otto Punho de Trovão! Venci uma tempestade no soco. Demorou três dias. Nós dois aprendemos muito.",
             "Otto Punho de Trovão! I beat a storm with my fists. It took three days. We both learned a lot."),
    "zaira": ("Zaira. Me chamam de Primeira Luz porque costumo ser a primeira a entrar. E a última a sair.",
              "Zaira. They call me First Light because I am usually the first one in. And the last one out."),
    "vesper": ("Vesper. Perdi minha sombra apostando com o vazio. Ele ainda quer a revanche.", "Vesper. I lost my shadow in a bet with the void. It still wants a rematch."),
}

# O jeito de falar de cada temperamento.
VOICES = {
    "brave": {
        "warn": ("Ei! Foi sem querer, não foi?", "Hey! That was an accident, right?"), "fight": ("Se é briga que você quer, em guarda!", "If it's a fight you want, on guard!"),
        "flee": ("Isto não acabou!", "This isn't over!"), "yield": ("Basta. Você venceu. Decida o meu destino.", "Enough. You won. Decide my fate."),
        "betrayed": ("Eu baixei a arma! Que assim seja: até o fim!", "I lowered my weapon! So be it: to the end!"), "spared": ("Você tem honra. Não vou esquecer.", "You have honour. I won't forget it."),
        "robbed": ("Leve. Mas o reino vai saber.", "Take it. But the kingdom will know."), "angry": ("Você me atacou. Peça desculpas direito ou vá embora.", "You attacked me. Apologise properly or leave."),
        "forgiven": ("Águas passadas. Boa estrada!", "Water under the bridge. Safe roads!"), "truce": ("Vamos parar por aqui.", "Let's stop here."),
        "greet.0": ("Boa estrada! Precisa de uma mão?", "Safe roads! Need a hand?"), "greet.1": ("Bom ver você inteiro. Continue assim!", "Good to see you in one piece. Keep it that way!"),
        "injured": ("Só um arranhão. Três dias e volto para a estrada.", "Just a scratch. Three days and I'm back on the road."),
        "hired": ("Estou com você. Para onde?", "I'm with you. Where to?"), "rival": ("Então é você que quer o mesmo contrato! Que vença o melhor.", "So you're after the same contract! May the best one win."),
        "finds": ("Dê uma olhada. Tudo conquistado com honra.", "Take a look. All of it honestly won."), "sold": ("Bom uso para isso!", "Put it to good use!"),
        "order": ("Entendido!", "Got it!"), "farewell": ("Foi uma honra. Até a próxima!", "It was an honour. Until next time!"),
        "dungeon": ("Vi uma entrada: %1$s, na altura de %2$s, %3$s. Marquei no seu Atlas. Vá com cuidado.", "I saw an entrance: %1$s, near %2$s, %3$s. I marked it on your Atlas. Be careful."),
        "no_dungeon": ("Não sei de nenhuma que você já não conheça.", "None that you don't already know."),
        "favor": ("Você me faria um favor? %1$s: %2$s Qualquer guilda paga.", "Would you do me a favour? %1$s: %2$s Any guild will pay."), "no_favor": ("Hoje não preciso de nada. Obrigado!", "I need nothing today. Thank you!"),
        "refuse_rival": ("Não enquanto caçamos o mesmo alvo. Não seria justo.", "Not while we hunt the same target. It wouldn't be fair."),
        "refuse_wanted": ("Três reinos querem você preso. Acerte isso primeiro.", "Three kingdoms want you jailed. Settle that first."),
        "refuse_busy": ("Você já tem companhia. Uma lâmina de cada vez!", "You already have company. One blade at a time!"), "refuse_poor": ("Eu ajudaria de graça, mas a guilda não deixa.", "I'd help for free, but the guild won't allow it."),
        "join": ("Até amanhã a esta hora, minha arma é sua.", "Until this time tomorrow, my weapon is yours."), "victory": ("Mais um! O caminho está livre!", "One more! The road is clear!"),
        "duel": ("Com respeito. Em guarda!", "With respect. On guard!"), "won": ("Você luta bem. Descanse.", "You fight well. Rest."), "lost": ("Ha! Uma bela luta. Você mereceu!", "Ha! A fine fight. You earned it!")},
    "shy": {
        "warn": ("Ai! P-por que você fez isso?", "Ow! W-why did you do that?"), "fight": ("Eu não queria... mas vou me defender!", "I didn't want to... but I'll defend myself!"),
        "flee": ("Socorro! Não me siga!", "Help! Don't follow me!"), "yield": ("Eu me rendo! Leve o que quiser, só não bata!", "I give up! Take what you want, just don't hit me!"),
        "betrayed": ("Eu me rendi! Isso não é justo!", "I surrendered! That's not fair!"), "spared": ("Sério? Posso ir? Obrigado!", "Really? I can go? Thank you!"),
        "robbed": ("Eu demorei tanto para juntar isso...", "It took me so long to save that up..."), "angry": ("F-fique longe de mim. Você me machucou.", "S-stay away from me. You hurt me."),
        "forgiven": ("Tudo bem... mas não faça de novo, tá?", "It's fine... just don't do it again, okay?"), "truce": ("Acabou? Acabou mesmo?", "Is it over? Really over?"),
        "greet.0": ("Ah! O-oi. Você me assustou.", "Ah! H-hi. You startled me."), "greet.1": ("É... tempo bom, né? Ou ruim. O tempo está... aí.", "Um... nice weather, right? Or bad. The weather is... there."),
        "injured": ("Dói só quando respiro. Ou falo. Desculpa.", "It only hurts when I breathe. Or talk. Sorry."), "hired": ("Estou aqui! Atrás de você. Bem atrás.", "I'm here! Behind you. Well behind."),
        "rival": ("Você também quer esse contrato? Ai... eu já tinha contado para minha mãe.", "You want that contract too? Oh... I already told my mother."),
        "finds": ("Achei umas coisas. Não sei se são boas...", "I found a few things. Not sure they're any good..."), "sold": ("Sério? Você quer mesmo? Obrigado!", "Really? You actually want it? Thank you!"),
        "order": ("C-certo!", "R-right!"), "farewell": ("Obrigado por não rir de mim. Tchau!", "Thanks for not laughing at me. Bye!"),
        "dungeon": ("Achei uma entrada escura: %1$s, perto de %2$s, %3$s. Não entrei. Marquei no Atlas.", "I found a dark entrance: %1$s, near %2$s, %3$s. I didn't go in. I marked it on the Atlas."),
        "no_dungeon": ("Só sei das que você já conhece. Desculpa.", "I only know the ones you already know. Sorry."),
        "favor": ("Será que... você podia...? %1$s: %2$s A guilda paga, eu juro.", "Could you... maybe...? %1$s: %2$s The guild pays, I promise."), "no_favor": ("Não, não, estou bem. Acho.", "No, no, I'm fine. I think."),
        "refuse_rival": ("Mas... nós estamos competindo.", "But... we're competing."), "refuse_wanted": ("T-três reinos? Não, não, não.", "Th-three kingdoms? No, no, no."),
        "refuse_busy": ("Você já tem alguém. E eu travo com muita gente.", "You already have someone. And I freeze up around people."), "refuse_poor": ("Acho que faltam moedas. Desculpa!", "I think you're short on coins. Sorry!"),
        "join": ("Eu? Você quer A MIM? Vou dar o meu melhor!", "Me? You want ME? I'll do my best!"), "victory": ("Eu... eu consegui?", "I... I did it?"),
        "duel": ("P-podemos ir com calma?", "C-can we take it easy?"), "won": ("Desculpa! Machucou? Desculpa!", "Sorry! Are you hurt? Sorry!"), "lost": ("Eu sabia. Mas durei mais que da última vez!", "I knew it. But I lasted longer than last time!")},
    "boastful": {
        "warn": ("Cuidado com a roupa! Esse foi o seu único aviso.", "Mind the outfit! That was your only warning."), "fight": ("Que honra para você, perder para mim!", "What an honour for you, losing to me!"),
        "flee": ("Isto é uma retirada elegante!", "This is an elegant retreat!"), "yield": ("Está bem, está bem! Você ganhou. Não conte a ninguém.", "All right, all right! You won. Tell no one."),
        "betrayed": ("Contra alguém rendido? Agora eu fiquei com raiva!", "Against someone who yielded? Now I'm angry!"), "spared": ("Eu já esperava a sua admiração.", "I expected no less than your admiration."),
        "robbed": ("Isso era edição limitada!", "That was a limited edition!"), "angry": ("Não falo com quem amassa a minha armadura.", "I don't talk to people who dent my armour."),
        "forgiven": ("Desculpas aceitas. Pode me admirar de novo.", "Apology accepted. You may admire me again."), "truce": ("Vou deixar você ir. De nada.", "I'll let you go. You're welcome."),
        "greet.0": ("Pode chegar mais perto. O brilho é natural.", "You may come closer. The shine is natural."), "greet.1": ("Autógrafos só depois do almoço.", "Autographs only after lunch."),
        "injured": ("Você devia ver como ficou o outro. O outro era uma montanha.", "You should see the other one. The other one was a mountain."),
        "hired": ("Relaxe. Você contratou a melhor escolha possível: eu.", "Relax. You hired the best possible choice: me."), "rival": ("Aquele contrato já é meu. Avise a guilda para ir separando as moedas.", "That contract is already mine. Tell the guild to start counting the coins."),
        "finds": ("Peças raras! Eu mesmo toquei em cada uma.", "Rare pieces! I touched every one of them myself."), "sold": ("Conte a todos de quem comprou.", "Tell everyone who you bought it from."),
        "order": ("Assista e aprenda.", "Watch and learn."), "farewell": ("Vai sentir minha falta. Todos sentem.", "You'll miss me. Everyone does."),
        "dungeon": ("Fácil demais para mim: %1$s, em %2$s, %3$s. Marquei no seu Atlas. De nada.", "Too easy for me: %1$s, at %2$s, %3$s. I marked it on your Atlas. You're welcome."),
        "no_dungeon": ("Já esvaziei todas. As que sobraram você conhece.", "I've cleared them all. You know the ones that are left."),
        "favor": ("Isto está abaixo de mim, então é perfeito para você. %1$s: %2$s", "This is beneath me, so it's perfect for you. %1$s: %2$s"), "no_favor": ("Hoje estou resolvendo tudo pessoalmente.", "Today I'm handling everything personally."),
        "refuse_rival": ("E perder a chance de ganhar de você?", "And miss the chance to beat you?"), "refuse_wanted": ("Minha imagem não combina com três cartazes de procurado.", "My image doesn't go with three wanted posters."),
        "refuse_busy": ("Eu não divido o palco.", "I don't share the stage."), "refuse_poor": ("Talento tem preço. O seu bolso não.", "Talent has a price. Your pocket doesn't."),
        "join": ("Decisão brilhante. A segunda melhor do dia, depois de eu acordar.", "Brilliant decision. The second best today, after me waking up."), "victory": ("Alguém viu isso? ALGUÉM VIU ISSO?", "Did anyone see that? DID ANYONE SEE THAT?"),
        "duel": ("Prometo não estragar o seu rosto.", "I promise not to ruin your face."), "won": ("Como previsto. Por mim.", "As predicted. By me."), "lost": ("O sol estava nos meus olhos! Os dois sóis!", "The sun was in my eyes! Both suns!")},
    "grumpy": {
        "warn": ("Faça isso de novo. Vai.", "Do that again. Go on."), "fight": ("Chega.", "That's it."),
        "flee": ("Tenho mais o que fazer.", "I've got better things to do."), "yield": ("Tá. Você ganhou. Ande logo.", "Fine. You won. Get on with it."),
        "betrayed": ("Eu parei. Você não. Agora aguente.", "I stopped. You didn't. Now deal with it."), "spared": ("Hm. Obrigado. Não se acostume.", "Hm. Thanks. Don't get used to it."),
        "robbed": ("Ladrão.", "Thief."), "angry": ("Não.", "No."),
        "forgiven": ("Tá. Esqueci.", "Fine. Forgotten."), "truce": ("Cansei de você.", "I'm tired of you."),
        "greet.0": ("Quê?", "What?"), "greet.1": ("Seja rápido.", "Make it quick."), "injured": ("Não. Não quero sopa. Não quero visita.", "No. I don't want soup. I don't want visitors."),
        "hired": ("Você pagou. Eu vim. Vamos logo.", "You paid. I came. Let's go."), "rival": ("Esse contrato é meu. Saia da frente.", "That contract is mine. Get out of the way."),
        "finds": ("Compre ou não compre. Só não mexa.", "Buy or don't. Just don't touch."), "sold": ("Hm. Vendido.", "Hm. Sold."), "order": ("Tá.", "Fine."), "farewell": ("Até que enfim.", "Finally."),
        "dungeon": ("%1$s. Em %2$s, %3$s. Está no Atlas. Não vou buscar o seu corpo.", "%1$s. At %2$s, %3$s. It's on the Atlas. I'm not fetching your body."), "no_dungeon": ("Nenhuma nova.", "Nothing new."),
        "favor": ("Alguém tem de fazer e não vou ser eu. %1$s: %2$s", "Someone has to do it and it won't be me. %1$s: %2$s"), "no_favor": ("Não preciso de nada. Nem de conversa.", "I need nothing. Not even talk."),
        "refuse_rival": ("Trabalhar com quem quer o meu prêmio? Não.", "Work with someone after my prize? No."), "refuse_wanted": ("Três reinos atrás de você. Não quero ser o quarto problema.", "Three kingdoms after you. I won't be the fourth problem."),
        "refuse_busy": ("Mais gente? Não.", "More people? No."), "refuse_poor": ("Volte com dinheiro.", "Come back with money."), "join": ("Um dia. Nem um minuto a mais.", "One day. Not a minute more."),
        "victory": ("Perda de tempo.", "Waste of time."), "duel": ("Você pediu.", "You asked for it."), "won": ("Eu avisei.", "I warned you."), "lost": ("... Nada mal.", "... Not bad.")},
    "wise": {
        "warn": ("Pense bem no próximo golpe. O primeiro eu perdoo.", "Think hard about the next blow. The first I forgive."), "fight": ("Que pena. Então aprenderemos do jeito difícil.", "A pity. Then we learn the hard way."),
        "flee": ("Saber parar também é vencer.", "Knowing when to stop is also winning."), "yield": ("Reconheço quando perdi. A escolha agora é sua.", "I know when I have lost. The choice is yours now."),
        "betrayed": ("Você escolheu mal. Eu não vou errar por você.", "You chose poorly. I will not make the same mistake."), "spared": ("A piedade pesa menos que o remorso. Obrigado.", "Mercy weighs less than regret. Thank you."),
        "robbed": ("Coisas voltam. O bom nome, nem sempre.", "Things return. A good name, not always."), "angry": ("Ainda sinto o seu golpe. Volte com humildade.", "I still feel your blow. Return with humility."),
        "forgiven": ("Todos tropeçam. Seguimos.", "Everyone stumbles. We go on."), "truce": ("Nenhum de nós precisa cair hoje.", "Neither of us needs to fall today."),
        "greet.0": ("Toda estrada encontra outra. Hoje a sua encontrou a minha.", "Every road meets another. Today yours met mine."), "greet.1": ("Sente-se um pouco. A pressa cansa mais que o caminho.", "Sit a while. Haste tires more than the road."),
        "injured": ("O corpo cobra o que a coragem gasta. Estou pagando.", "The body bills what courage spends. I am paying."), "hired": ("Seus passos, meus olhos. Siga.", "Your steps, my eyes. Go on."),
        "rival": ("Queremos a mesma coisa. Isso não precisa nos fazer inimigos.", "We want the same thing. It need not make us enemies."), "finds": ("Coisas velhas que ainda têm histórias para viver.", "Old things that still have stories left in them."),
        "sold": ("Que sirva a você melhor do que serviu ao antigo dono.", "May it serve you better than its last owner."), "order": ("Assim será.", "So be it."), "farewell": ("Nos vemos na próxima curva.", "We'll meet at the next bend."),
        "dungeon": ("Há um lugar que dorme em %2$s, %3$s: %1$s. Está no seu Atlas. Acorde-o com cuidado.", "A place sleeps at %2$s, %3$s: %1$s. It is on your Atlas. Wake it gently."), "no_dungeon": ("As que conheço, você também já conhece.", "Those I know, you know as well."),
        "favor": ("Um pedido, se tiver tempo. %1$s: %2$s", "A request, if you have the time. %1$s: %2$s"), "no_favor": ("Hoje o mundo cuida de si mesmo.", "Today the world looks after itself."),
        "refuse_rival": ("Dois caçadores, uma caça. Primeiro ela, depois conversamos.", "Two hunters, one quarry. First that, then we talk."), "refuse_wanted": ("Três coroas não erram juntas com frequência. Faça as pazes.", "Three crowns are seldom wrong together. Make peace."),
        "refuse_busy": ("Quem segue dois guias se perde duas vezes.", "Who follows two guides gets lost twice."), "refuse_poor": ("Seu bolso está leve. Volte quando pesar.", "Your purse is light. Return when it isn't."),
        "join": ("Por um dia, os seus problemas são meus.", "For one day, your troubles are mine."), "victory": ("Descanse. Acabou.", "Rest. It is over."), "duel": ("Vejamos o que a sua lâmina sabe dizer.", "Let us see what your blade has to say."),
        "won": ("Perder ensina. Você aprendeu bastante hoje.", "Losing teaches. You learned plenty today."), "lost": ("Ah. Então ainda tenho o que aprender.", "Ah. Then I still have things to learn.")},
    "joker": {
        "warn": ("Ui! Isso foi um oi?", "Ouch! Was that a hello?"), "fight": ("Certo, agora a piada é você!", "Right, now the joke's on you!"),
        "flee": ("Olha ali, um dragão! Tchau!", "Look over there, a dragon! Bye!"), "yield": ("Rendição! Bandeira branca! Está na outra calça, mas imagine.", "I surrender! White flag! It's in my other trousers, but picture it."),
        "betrayed": ("Ei! Eu estava de mãos para cima! Isso é trapaça!", "Hey! My hands were up! That's cheating!"), "spared": ("Você é legal! Um pouco violento, mas legal!", "You're nice! A bit violent, but nice!"),
        "robbed": ("Pode levar. Eu também achei no bolso de alguém.", "Take it. I found it in someone's pocket too."), "angry": ("Hoje não tem piada para você. Doeu!", "No jokes for you today. That hurt!"),
        "forgiven": ("Perdoado! Só não vira hábito, hein?", "Forgiven! Don't make a habit of it, eh?"), "truce": ("Empate? Empate!", "A draw? A draw!"),
        "greet.0": ("Olha só, alguém que não é um zumbi! Você não é, é?", "Look, someone who isn't a zombie! You aren't, are you?"), "greet.1": ("Sabe o que é verde e explode? Eu também só descobri tarde.", "Know what's green and explodes? I found out late too."),
        "injured": ("A escada ganhou. De novo.", "The stairs won. Again."), "hired": ("Aluguel por dia, piadas de graça.", "Rented by the day, jokes for free."), "rival": ("O mesmo alvo? Que coincidência! Vou chegar antes, mas que coincidência!", "Same target? What a coincidence! I'll get there first, but what a coincidence!"),
        "finds": ("Tudo achado. Metade antes de estar perdido.", "All of it found. Half of it before it was lost."), "sold": ("Sem devolução! Nem se morder.", "No refunds! Not even if it bites."), "order": ("Sim, chefe! Chefinho? Chefe.", "Yes, boss! Bossy? Boss."),
        "farewell": ("Foi um prazer. Confira os bolsos.", "It was a pleasure. Check your pockets."), "dungeon": ("Adoraria uma visita: %1$s, %2$s, %3$s. Marquei no Atlas. Leve um presente. Ou uma espada.", "They'd love a visitor: %1$s, %2$s, %3$s. It's on the Atlas. Bring a gift. Or a sword."),
        "no_dungeon": ("Você já conhece todas! Que falta de surpresa.", "You know them all! How unsurprising."), "favor": ("Trabalho fácil! Mentira. %1$s: %2$s", "Easy job! I'm lying. %1$s: %2$s"), "no_favor": ("Hoje eu só preciso de um cochilo.", "Today all I need is a nap."),
        "refuse_rival": ("Contratar o concorrente! Boa tentativa.", "Hiring the competition! Nice try."), "refuse_wanted": ("Três reinos? Quero uma foto, não um emprego.", "Three kingdoms? I want a picture, not a job."),
        "refuse_busy": ("Já tem par para a dança.", "You already have a dance partner."), "refuse_poor": ("Isso são moedas ou botões?", "Are those coins or buttons?"), "join": ("Oba! Você cozinha?", "Yay! Do you cook?"),
        "victory": ("E o público vai à loucura!", "And the crowd goes wild!"), "duel": ("Quem perder paga o jantar!", "Loser buys dinner!"), "won": ("Quero o prato mais caro!", "I'll have the most expensive dish!"), "lost": ("Eu deixei. Não deixei. Mas vou dizer que deixei.", "I let you win. I didn't. But I'll say I did.")},
}

# Título, pedido. O alvo de cada um está em Outlaw.
OUTLAWS = {
    "dedoleve": ("D", "trovalia", ("Beto Dedoleve", "Beto Dedoleve"), ("Roubou o relógio da guilda. Três vezes. Ele foge de cidade em cidade, e o Atlas mostra por onde anda.", "Stole the guild clock. Three times. He runs from town to town, and the Atlas shows where.")),
    "cortavento": ("D", "nevaria", ("Ragna Cortavento", "Ragna Cortavento"), ("Cobra pedágio na neve, e quem não paga congela. Siga a marca no Atlas.", "Charges a toll in the snow, and those who don't pay freeze. Follow the mark on the Atlas.")),
    "escorpiao": ("C", "solaria", ("Nadir Escorpião", "Nadir Escorpião"), ("Ataca caravanas com fogo que sai da areia. Nunca fica parada na mesma duna.", "Raids caravans with fire from under the sand. Never stays on the same dune.")),
    "coveiro": ("C", "umbralia", ("Mordan, o Coveiro", "Mordan the Gravedigger"), ("Abre túmulos e deixa gente viva dentro. Traga-o antes da próxima lua.", "Opens graves and leaves living people inside. Bring him in before the next moon.")),
    "curtocircuito": ("C", "trovalia", ("Greta Curto-Circuito", "Greta Short-Circuit"), ("Apagou uma cidade inteira por causa de uma conta de luz. Cuidado com os raios.", "Blacked out a whole city over a bill. Mind the lightning.")),
    "avalanche": ("B", "nevaria", ("Ulf Avalanche", "Ulf Avalanche"), ("Derrubou a ponte com a guarda em cima. Ele pula. Não fique embaixo.", "Brought down the bridge with the guard still on it. He jumps. Don't stand below.")),
    "miragem": ("B", "solaria", ("Yasmin Miragem", "Yasmin Mirage"), ("Ninguém a viu de frente. As vítimas só se lembram do calor nas costas.", "No one has seen her face. Victims only remember the heat on their backs.")),
    "marionete": ("B", "umbralia", ("Balthus Marionete", "Balthus the Puppeteer"), ("Fala com vozes que não são dele. Abre fendas no chão sob os seus pés.", "Speaks with voices that aren't his. Opens rifts beneath your feet.")),
    "martelo": ("A", "trovalia", ("Kragg Meio-Martelo", "Kragg Half-Hammer"), ("Quebrou o martelo em um rei antigo e gostou do som. O chão racha quando ele bate.", "Broke his hammer on an old king and liked the sound. The ground splits when he strikes.")),
    "incendio": ("A", "solaria", ("Khalil Incêndio", "Khalil Wildfire"), ("Três vilas viraram cinza. Ele diz que foi sem querer. Três vezes.", "Three villages turned to ash. He says it was an accident. Three times.")),
    "viuva": ("S", "nevaria", ("Selene, a Viúva Branca", "Selene, the White Widow"), ("Sete maridos, sete estátuas de gelo. A rainha não quer uma oitava.", "Seven husbands, seven ice statues. The queen does not want an eighth.")),
    "ninguem": ("S", "umbralia", ("Ninguém", "Nobody"), ("Quem fez isto? Ninguém. É esse o nome. Quatro reinos pagam pela cabeça dele.", "Who did this? Nobody. That is the name. Four kingdoms are paying for his head.")),
}

# Uma criatura só, muito mais forte que as outras da espécie.
RARE = {
    "old_frost": ("nevaria", MOD + "snow_troll", 4, ("O Velho da Nevasca", "The Old Man of the Blizzard"), ("Um troll tão velho que virou parte da montanha, perto de %2$s.", "A troll so old it became part of the mountain, near %2$s.")),
    "verdigris": ("trovalia", MOD + "broken_copper_golem", 4, ("Colosso de Azinhavre", "The Verdigris Colossus"), ("O primeiro golem do reino nunca foi desligado. Está perto de %2$s.", "The kingdom's first golem was never switched off. It stands near %2$s.")),
    "sun_eater": ("solaria", MOD + "fire_lion", 4, ("Devorador do Sol", "The Sun Eater"), ("Um leão que não faz sombra ronda %2$s.", "A lion that casts no shadow prowls near %2$s.")),
    "first_root": ("umbralia", MOD + "awakened_tree", 4, ("A Primeira Raiz", "The First Root"), ("A árvore de onde vieram todas as outras acordou perto de %2$s, e não gostou do que viu.", "The tree all others came from woke near %2$s, and disliked what it saw.")),
    "ash_marshal": ("cindaria", MC + "wither_skeleton", 6, ("O Marechal sem Exército", "The Marshal Without an Army"), ("Um esqueleto Wither do tamanho de uma porta subiu ao mundo normal e espera perto de %2$s.", "A wither skeleton as tall as a gate climbed to the Overworld and waits near %2$s.")),
    "lost_eclipse": ("estelaria", MOD + "eclipse_hunter", 5, ("O Eclipse Perdido", "The Lost Eclipse"), ("Um Caçador do Eclipse caiu do End e apaga as fogueiras perto de %2$s.", "An Eclipse Hunter fell from the End and is putting out the campfires near %2$s.")),
}

BOSSES = {
    "tomb_king": (("Coroa sem dono", "A crown without a king"), ("O Rei Sepulcral voltou a dar ordens na Cripta Esquecida. Vença-o.", "The Tomb King is giving orders again in the Forgotten Crypt. Defeat him.")),
    "corrupted_archmage": (("A última aula", "The final lecture"), ("O Arquimago Corrompido abriu matrículas na Torre Arcana. Vença-o.", "The Corrupted Archmage is enrolling students at the Arcane Tower. Defeat him.")),
    "magma_colossus": (("Coração de forja", "Heart of the forge"), ("No Nether, o Colosso de Magma acendeu a Forja Infernal. Apague-a.", "In the Nether, the Magma Colossus relit the Infernal Forge. Put it out.")),
    "ash_priestess": (("O último sermão", "The last sermon"), ("A Sacerdotisa das Cinzas reza na catedral dela, no Nether. Interrompa.", "The Ash Priestess prays in her cathedral in the Nether. Interrupt her.")),
    "void_guardian": (("O que vigia o nada", "What guards nothing"), ("No End, o Guardião do Vazio não deixa ninguém passar. Vença-o.", "In the End, the Void Guardian lets no one through. Defeat it.")),
    "astral_serpent": (("Constelação faminta", "Hungry constellation"), ("A Serpente Astral anda comendo estrelas no End. Faça-a parar.", "The Astral Serpent has been eating stars in the End. Make it stop.")),
}

NEWS = {
    "gear": ("%1$s foi visto com equipamento novo: %2$s.", "%1$s was seen with new gear: %2$s."),
    "fell_road": ("%1$s caiu em uma emboscada na estrada e se recupera em %3$s.", "%1$s fell in an ambush on the road and is recovering in %3$s."),
    "fell_dungeon": ("%1$s saiu carregado de %2$s. Está de cama em %3$s.", "%1$s was carried out of %2$s and is in bed in %3$s."),
    "fell_work": ("%1$s tentou %2$s e se feriu. Descansa em %3$s.", "%1$s was hurt while trying to %2$s and is resting in %3$s."),
    "fell_contract": ("%1$s perdeu a luta por um contrato. Está ferido em %3$s.", "%1$s lost the fight for a contract and lies wounded in %3$s."),
    "dungeon": ("%1$s voltou com vida de %2$s.", "%1$s came back alive from %2$s."), "work": ("%1$s conseguiu %2$s.", "%1$s managed to %2$s."),
    "contract": ("%1$s cumpriu o contrato: %2$s.", "%1$s fulfilled the contract: %2$s."), "duel": ("%1$s venceu %2$s em um duelo limpo.", "%1$s beat %2$s in a fair duel."),
    "robbery.0": ("%1$s roubou uma carroça perto de %2$s.", "%1$s robbed a cart near %2$s."), "robbery.1": ("O cofre de uma loja em %2$s amanheceu vazio. Deixaram um bilhete de %1$s.", "A shop safe in %2$s was found empty at dawn, with a note from %1$s."),
    "robbery.2": ("Viajantes que iam para %2$s viram %1$s e voltaram correndo.", "Travellers bound for %2$s saw %1$s and ran back."), "robbery.3": ("%1$s fugiu da guarda de %2$s pelos telhados.", "%1$s escaped the guards of %2$s over the rooftops."),
    "escaped": ("%1$s escapou da prisão e foi visto em %2$s!", "%1$s broke out of jail and was seen in %2$s!"), "captured": ("%1$s está atrás das grades. Quem conseguiu: %2$s.", "%1$s is behind bars. Captured by %2$s."),
}

# As tarefas da simulação. O nome completa "conseguiu ..." e "Estou indo ...".
WORKS = [("proteger uma caravana", "protect a caravan"), ("espantar lobos de uma fazenda", "drive wolves away from a farm"), ("achar uma criança perdida", "find a lost child"),
         ("limpar um acampamento de bandidos", "clear a bandit camp"), ("recuperar uma carga roubada", "recover a stolen load"), ("escoltar um mercador", "escort a merchant"),
         ("vigiar uma ponte", "guard a bridge"), ("caçar um urso que descia para a vila", "hunt a bear that kept coming to the village")]
WALKS = [("ver o pôr do sol de um morro", "watch the sunset from a hill"), ("procurar cogumelos raros", "look for rare mushrooms"), ("desenhar um mapa que ninguém pediu", "draw a map no one asked for"),
         ("ouvir histórias em uma fogueira", "hear stories by a campfire"), ("pescar sem pressa", "fish without hurry"), ("descobrir o que há atrás daquela montanha", "find out what lies behind that mountain")]

STYLES = {"warrior": ("Guerreiro", "Warrior"), "guardian": ("Guardião", "Guardian"), "berserker": ("Berserker", "Berserker"), "duelist": ("Duelista", "Duelist"),
          "lancer": ("Lanceiro", "Lancer"), "rogue": ("Ladino", "Rogue"), "archer": ("Arqueiro", "Archer"), "fire_mage": ("Mago do Fogo", "Fire Mage"),
          "ice_mage": ("Mago do Gelo", "Ice Mage"), "storm_mage": ("Mago da Tempestade", "Storm Mage"), "void_mage": ("Mago do Vazio", "Void Mage"), "cleric": ("Clérigo", "Cleric")}
TASKS = {
    "heading": (("a caminho", "on the way"), ("Estou indo para um trabalho: %s.", "I'm on my way to a job: %s.")), "obstacle": (("lutando", "fighting"), ("Apareceu um problema no caminho. Já resolvo.", "Trouble on the road. I'll sort it out.")),
    "working": (("em missão", "on a job"), ("Estou no meio de um trabalho: %s.", "I'm in the middle of a job: %s.")), "done": (("missão cumprida", "job done"), ("Acabei de terminar um trabalho. Hora de receber.", "Just finished a job. Time to get paid.")),
    "returning": (("voltando à guilda", "returning to the guild"), ("Voltando para a guilda de %s para receber.", "Heading back to the guild of %s to get paid.")), "resting": (("descansando", "resting"), ("Descansando um pouco. A cama da estrada é dura.", "Resting a little. The road makes a hard bed.")),
    "exploring": (("passeando", "wandering"), ("Hoje não tem trabalho. Vou só %s.", "No work today. I'm just off to %s.")), "hunting": (("caçando um alvo", "hunting a target"), ("Tenho um contrato: %s. E não vou parar para conversar.", "I have a contract: %s. And I won't stop to chat.")),
    "injured": (("ferido", "injured"), ("Me recuperando em %s. Três dias, disse o médico.", "Recovering in %s. Three days, the doctor said.")), "hired": (("contratado", "hired"), ("Trabalhando para alguém hoje.", "Working for someone today.")),
    "hiding": (("escondido", "in hiding"), ("...", "...")), "jailed": (("preso", "jailed"), ("...", "...")),
}

TEXT = {
    "name.minesla.level": ("%1$s, nível %2$s", "%1$s, level %2$s"), "name.minesla.bounty_hunter": ("Caçador de recompensas, nível %s", "Bounty hunter, level %s"),
    "entity.minesla.villain": ("Procurado", "Outlaw"), "hero.minesla.role": ("%1$s, %2$s", "%1$s, %2$s"),
    "hero.minesla.ask.doing": ("O que está fazendo por aqui?", "What are you doing here?"), "hero.minesla.ask.trade": ("Vamos negociar?", "Shall we trade?"),
    "hero.minesla.swap": ("Troco %1$s× %2$s por %3$s× %4$s", "I swap %1$s× %2$s for %3$s× %4$s"),
    "hero.minesla.sorry": ("Desculpe pela briga (%s Coroas)", "Sorry about the fight (%s Crowns)"), "hero.minesla.spare": ("Pode ir. Acabou.", "You may go. It's over."),
    "hero.minesla.rob": ("Entregue: %1$s× %2$s", "Hand over: %1$s× %2$s"), "hero.minesla.rob_coins": ("Entregue as suas %s Coroas", "Hand over your %s Crowns"),
    "gui.minesla.hero_bag": ("Bolsa de %s", "%s's bag"), "gui.minesla.hero_purse": ("Leva %1$s Coroas e %2$s poções de cura", "Carries %1$s Crowns and %2$s healing potions"),
    "message.minesla.yielded": ("%s se rendeu. Converse para decidir o que fazer.", "%s has yielded. Talk to decide what to do."),
    "hero.minesla.ask.dungeon": ("Conhece alguma dungeon?", "Know of any dungeon?"), "hero.minesla.ask.favor": ("Precisa de ajuda com algo?", "Need help with something?"),
    "hero.minesla.ask.duel": ("Aceita um duelo?", "Care for a duel?"), "hero.minesla.ask.hire": ("Venha comigo por um dia (%s Coroas)", "Come with me for a day (%s Crowns)"),
    "hero.minesla.order.follow": ("Venha comigo", "Follow me"), "hero.minesla.order.wait": ("Espere aqui", "Wait here"), "hero.minesla.order.attack": ("Ataque tudo o que ameaçar", "Attack anything hostile"),
    "hero.minesla.dismiss": ("Pode ir, obrigado.", "You may go, thank you."),
    "outlaw.minesla.cornered": ("Me encurralou. Então vai ter de me vencer.", "You cornered me. Then you'll have to beat me."), "outlaw.minesla.flee": ("Hoje não!", "Not today!"),
    "marker.minesla.rival": ("Rival: %1$s, a %2$s blocos do alvo", "Rival: %1$s, %2$s blocks from the target"), "marker.minesla.hero": ("%1$s (%2$s)", "%1$s (%2$s)"), "marker.minesla.house": ("Sua casa", "Your house"),
    "message.minesla.rival": ("%1$s, nível %2$s, também aceitou o contrato: %3$s. O Atlas mostra a distância até o alvo.", "%1$s, level %2$s, took the same contract: %3$s. The Atlas shows the distance to the target."),
    "message.minesla.rival_won": ("%1$s chegou primeiro. Contrato perdido: %2$s", "%1$s got there first. Contract lost: %2$s"), "message.minesla.hire_over": ("O dia de %s com você acabou.", "%s's day with you is over."),
    "message.minesla.hired_fell": ("%1$s caiu e vai se recuperar em uma taverna por %2$s dias.", "%1$s fell and will recover at an inn for %2$s days."),
    "message.minesla.duel_won": ("Você venceu o duelo contra %s!", "You won the duel against %s!"), "message.minesla.duel_lost": ("%s venceu o duelo.", "%s won the duel."),
    "message.minesla.hunters_near": ("Uma trompa ao longe. Alguém está atrás da sua cabeça.", "A horn in the distance. Someone is after your head."),
    "block.minesla.news_board": ("Quadro de Notícias", "News Board"), "gui.minesla.contract": ("CONTRATO", "CONTRACT"),
    "gui.minesla.news": ("Quadro de notícias", "News board"), "gui.minesla.news.title": ("Notícias de %s", "News of %s"), "gui.minesla.news.when": ("%1$s: %2$s", "%1$s: %2$s"),
    "gui.minesla.news.today": ("Hoje", "Today"), "gui.minesla.news.yesterday": ("Ontem", "Yesterday"), "gui.minesla.news.days_ago": ("Há %s dias", "%s days ago"),
    "gui.minesla.news.none": ("Nada de novo por enquanto.", "Nothing new for now."), "gui.minesla.news.wanted_title": ("PROCURADOS", "WANTED"),
    "gui.minesla.news.wanted": ("%1$s (nível %2$s, %3$s): %4$s", "%1$s (level %2$s, %3$s): %4$s"), "gui.minesla.news.jailed": ("na prisão", "in jail"),
    "gui.minesla.news.seen": ("perto de %s", "near %s"), "gui.minesla.news.prices": ("Preços fora do normal", "Unusual prices"),
    "gui.minesla.news.price": ("%1$s: %2$s", "%1$s: %2$s"), "gui.minesla.news.steady": ("Tudo no preço de sempre.", "Everything at the usual price."),
    "gui.minesla.news.weather.nevaria.clouds": ("Tempo: neva. Leve um casaco.", "Weather: snow. Bring a coat."), "gui.minesla.news.weather.nevaria.clear": ("Tempo: céu limpo e frio.", "Weather: clear and cold."),
    "gui.minesla.news.weather.trovalia.storm": ("Tempo: raios! Evite lugares altos.", "Weather: lightning! Avoid high ground."), "gui.minesla.news.weather.trovalia.clouds": ("Tempo: chuva, sem raios.", "Weather: rain, no lightning."),
    "gui.minesla.news.weather.trovalia.clear": ("Tempo: aberto, por enquanto.", "Weather: clear, for now."), "gui.minesla.news.weather.solaria.clear": ("Tempo: sol. Como sempre.", "Weather: sunny. As always."),
    "gui.minesla.news.weather.umbralia.clouds": ("Tempo: névoa fechada.", "Weather: thick fog."),
}

WILD = {"nevaria": ("os ermos de Nevária", "the wilds of Nevaria"), "trovalia": ("os ermos de Trovália", "the wilds of Trovalia"),
        "solaria": ("os ermos de Solária", "the wilds of Solaria"), "umbralia": ("os ermos de Umbrália", "the wilds of Umbralia")}
COINS = {"D": 350, "C": 600, "B": 1000, "A": 1600, "S": 2600}
POINTS = {"D": 60, "C": 100, "B": 160, "A": 240, "S": 360}


def quests():
    """(país ou None, id, definição). Um contrato paga bem mais que uma missão comum do mesmo rank."""
    def pay(rank):
        return {"rank": rank, "coins": COINS[rank], "points": POINTS[rank], "contract": True}
    for name, (rank, country, *_) in OUTLAWS.items():
        yield country, "contract_" + name, {"type": "bounty", "target": name, **pay(rank)}
    for name, (country, entity, boost, *_) in RARE.items():
        yield country, "contract_" + name, {"type": "camp", "foes": ((entity, 1, boost),), **({"place": "abroad"} if country in ("cindaria", "estelaria") else {}), **pay("B")}
    for name in BOSSES:
        yield None, "contract_" + name, {"type": "hunt", "target": MOD + name, "count": 1, **pay("A")}


def texts():
    every = dict(TEXT)
    every.update({f"hero.minesla.bio.{name}": text for name, text in BIOS.items()})
    every.update({f"hero.minesla.{manner}.{line}": text for manner, lines in VOICES.items() for line, text in lines.items()})
    every.update({f"news.minesla.{key}": text for key, text in NEWS.items()})
    every.update({f"style.minesla.{key}": text for key, text in STYLES.items()})
    every.update({f"wild.minesla.{key}": text for key, text in WILD.items()})
    every.update({f"work.minesla.{i}": text for i, text in enumerate(WORKS)} | {f"walk.minesla.{i}": text for i, text in enumerate(WALKS)})
    for task, (name, line) in TASKS.items():
        every[f"task.minesla.{task}"], every[f"doing.minesla.{task}"] = name, line
    for name, (_, _, title, description) in OUTLAWS.items():
        every[f"quest.minesla.contract_{name}"], every[f"quest.minesla.contract_{name}.desc"] = title, description
    for name, (_, _, _, title, description) in RARE.items():
        key = f"quest.minesla.contract_{name}"
        every[key], every[key + ".desc"], every[key + ".foe"] = title, description, title
    for name, (title, description) in BOSSES.items():
        every[f"quest.minesla.contract_{name}"], every[f"quest.minesla.contract_{name}.desc"] = title, description
    return every
