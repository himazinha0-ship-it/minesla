"""Textos dos reinos: (português, inglês). Falas curtas, uma lista por país e profissão."""

import aventureiros
import dungeons_missao
import corte
import batalha_final
import festivais
import fronteiras
import pais_cindaria
import pais_estelaria
import pais_solaria
import pais_trovalia
import pais_umbralia

ABROAD = {"trovalia": pais_trovalia, "solaria": pais_solaria, "umbralia": pais_umbralia, "cindaria": pais_cindaria, "estelaria": pais_estelaria}

TEXT = {
    "country.minesla.nevaria": ("Nevária", "Nevaria"), "country.minesla.trovalia": ("Trovália", "Trovalia"),
    "country.minesla.solaria": ("Solária", "Solaria"), "country.minesla.umbralia": ("Umbrália", "Umbralia"),
    "country.minesla.cindaria": ("Cindária", "Cindaria"), "country.minesla.estelaria": ("Estelária", "Estelaria"),
    "city.minesla.cindaria.0": ("Bigorna Rubra", "Redanvil"), "city.minesla.estelaria.0": ("Pouso das Estrelas", "Starfall"),
    "biome.minesla.cindaria_city": ("Caverna de Cindária", "Cavern of Cindaria"), "biome.minesla.estelaria_city": ("Ilha de Estelária", "Isle of Estelaria"),
    "district.minesla.portals": ("Praça dos Portais", "Square of the Gates"),
    "city.minesla.nevaria.0": ("Coroa de Gelo", "Frostcrown"), "city.minesla.nevaria.1": ("Minafria", "Coldmine"),
    "city.minesla.nevaria.2": ("Porto Branco", "Whiteharbor"), "city.minesla.nevaria.3": ("Serra dos Pinhos", "Pinesaw"),
    "city.minesla.nevaria.4": ("Termas de Bruma", "Mistsprings"), "city.minesla.nevaria.5": ("Pouso do Caçador", "Hunter's Rest"),
    "biome.minesla.nevaria_boreal_grove": ("Bosque Boreal", "Boreal Grove"), "biome.minesla.nevaria_crystal_tundra": ("Tundra de Cristal", "Crystal Tundra"),
    "biome.minesla.nevaria_hot_springs_vale": ("Vale das Termas", "Hot Springs Vale"), "biome.minesla.nevaria_blue_taiga": ("Taiga Azul", "Blue Taiga"),
    "biome.minesla.nevaria_frozen_peaks": ("Picos Congelados", "Frozen Peaks"), "biome.minesla.nevaria_frost_field": ("Campo de Geada", "Frost Field"),
    "biome.minesla.nevaria_frozen_marsh": ("Charco Gelado", "Frozen Marsh"), "biome.minesla.nevaria_ancestral_forest": ("Floresta Ancestral", "Ancestral Forest"),
    "biome.minesla.nevaria_city": ("Terras da Cidade", "City Lands"),
    **{f"city.minesla.{country}.{index}": name for country, names in {
        "trovalia": [("Alto Trovão", "Highthunder"), ("Cobrália", "Copperton"), ("Torre dos Raios", "Boltspire"), ("Ventomoinho", "Windmere"),
                     ("Roda d'Água", "Waterwheel"), ("Campo dos Cascos", "Hooffield")],
        "solaria": [("Sol Dourado", "Goldensun"), ("Pouso das Caravanas", "Caravan's Rest"), ("Pirâmide do Rei", "King's Pyramid"),
                    ("Vidraria", "Glasshaven"), ("Porto das Pérolas", "Pearlport"), ("Areia Alta", "Highsand")],
        "umbralia": [("Véu da Noite", "Nightveil"), ("Chapéu Rubro", "Redcap"), ("Olho da Lua", "Mooneye"), ("Feira das Lanternas", "Lanternfair"),
                     ("Três Caldeirões", "Three Cauldrons"), ("Raiz Antiga", "Oldroot")],
    }.items() for index, name in enumerate(names)},
    **{f"biome.minesla.{country}_{biome}": name for country, biomes in {
        "trovalia": {"thunder_fields": ("Campos do Trovão", "Thunder Fields"), "silver_plateau": ("Planalto Prateado", "Silver Plateau"),
                     "wind_hills": ("Colinas do Vento", "Wind Hills"), "copper_woods": ("Mata de Cobre", "Copper Woods"),
                     "rain_vale": ("Vale das Chuvas", "Rain Vale"), "storm_cliffs": ("Penhascos da Tempestade", "Storm Cliffs"),
                     "high_prairie": ("Pradaria Alta", "High Prairie"), "lightning_grove": ("Bosque dos Raios", "Lightning Grove")},
        "solaria": {"ember_savanna": ("Savana de Brasa", "Ember Savanna"), "red_dunes": ("Dunas Vermelhas", "Red Dunes"), "oasis": ("Oásis", "Oasis"),
                    "golden_canyon": ("Cânion Dourado", "Golden Canyon"), "wheat_fields": ("Campos de Trigo", "Wheat Fields"),
                    "ruby_woods": ("Mata Rubra", "Ruby Woods"), "glass_desert": ("Deserto de Vidro", "Glass Desert"),
                    "palm_coast": ("Costa das Palmeiras", "Palm Coast")},
        "umbralia": {"violet_woods": ("Mata Violeta", "Violet Woods"), "mist_swamp": ("Pântano da Névoa", "Mist Swamp"),
                     "mushroom_grove": ("Bosque de Cogumelos", "Mushroom Grove"), "whispering_forest": ("Floresta Sussurrante", "Whispering Forest"),
                     "lantern_vale": ("Vale das Lanternas", "Lantern Vale"), "black_marsh": ("Charco Negro", "Black Marsh"),
                     "willow_hills": ("Colinas dos Salgueiros", "Willow Hills"), "night_garden": ("Jardim Noturno", "Night Garden")},
    }.items() for biome, name in [*biomes.items(), ("city", ("Terras da Cidade", "City Lands"))]},
    "block.minesla.violet_lantern": ("Lanterna Violeta", "Violet Lantern"),
    "block.minesla.blue_spruce_leaves": ("Folhas de Pinheiro Azul", "Blue Spruce Leaves"),
    "entity.minesla.citizen": ("Morador", "Citizen"), "entity.minesla.lost": ("Pessoa Perdida", "Lost Person"),
    "entity.minesla.bandit": ("Bandido", "Bandit"), "entity.minesla.carriage": ("Carruagem", "Carriage"),
    "key.categories.minesla": ("Minesla: Swords, Legends & Arcana", "Minesla: Swords, Legends & Arcana"),
    "key.minesla.quests": ("Diário de missões", "Quest log"),
    # Bairros
    "district.minesla.mages": ("Bairro dos Magos", "Mages' Quarter"), "district.minesla.temple": ("Bairro do Templo", "Temple Quarter"),
    "district.minesla.castle": ("Castelo", "Castle"), "district.minesla.nobles": ("Bairro Nobre", "Nobles' Quarter"),
    "district.minesla.university": ("Universidade", "University"), "district.minesla.gardens": ("Jardins Reais", "Royal Gardens"),
    "district.minesla.theater": ("Bairro do Teatro", "Theater Quarter"), "district.minesla.barracks": ("Quartel", "Barracks"),
    "district.minesla.crafts": ("Bairro dos Ofícios", "Crafts Quarter"), "district.minesla.market": ("Mercado", "Market"),
    "district.minesla.taverns": ("Bairro das Tavernas", "Tavern Quarter"), "district.minesla.forges": ("Bairro das Forjas", "Forge Quarter"),
    "district.minesla.farms": ("Bairro das Hortas", "Farm Quarter"), "district.minesla.common": ("Bairro Comum", "Common Quarter"),
    "district.minesla.station": ("Estação das Carruagens", "Carriage Station"), "district.minesla.poor": ("Bairro Pobre", "Poor Quarter"),
    "district.minesla.town": ("Centro", "Town"),
    # Lojas e profissões
    "shop.minesla.weapons": ("Armas", "Weapons"), "shop.minesla.armor": ("Armaduras", "Armor"), "shop.minesla.tools": ("Ferramentas", "Tools"),
    "shop.minesla.food": ("Comida", "Food"), "shop.minesla.bakery": ("Padaria", "Bakery"), "shop.minesla.potions": ("Poções", "Potions"),
    "shop.minesla.magic": ("Magia", "Magic"), "shop.minesla.building": ("Construção", "Building"), "shop.minesla.farm": ("Fazenda", "Farm"),
    "shop.minesla.hunter": ("Caça e peles", "Hunting and furs"), "shop.minesla.jewels": ("Joias e câmbio", "Jewels and exchange"),
    "shop.minesla.travel": ("Artigos de viagem", "Travel goods"),
    "shop.minesla.utility": ("Utilidades", "Useful things"),
    # Rotina
    "talk.minesla.doing.work.0": ("Agora não posso parar, estou trabalhando.", "I can't stop now, I'm working."),
    "talk.minesla.doing.work.1": ("Este serviço não vai se fazer sozinho.", "This job won't do itself."),
    "talk.minesla.doing.bread.0": ("Vim buscar pão. O cheiro já me acordou.", "I came for bread. The smell woke me up."),
    "talk.minesla.doing.bread.1": ("Se eu demorar, acaba o pão quente.", "If I take long, the warm bread runs out."),
    "talk.minesla.doing.shop.0": ("Estou fazendo compras. Tudo subiu de preço!", "I'm shopping. Everything got pricier!"),
    "talk.minesla.doing.shop.1": ("Falta só mais uma coisa da lista.", "Just one more thing on my list."),
    "talk.minesla.doing.square.0": ("Gosto de ver o movimento da praça a esta hora.", "I like watching the square at this hour."),
    "talk.minesla.doing.square.1": ("Combinei de encontrar um amigo aqui.", "I agreed to meet a friend here."),
    "talk.minesla.doing.prayer.0": ("Vim agradecer. Fale baixo, por favor.", "I came to give thanks. Speak softly, please."),
    "talk.minesla.doing.prayer.1": ("Venho ao templo sempre que posso.", "I come to the temple whenever I can."),
    "talk.minesla.doing.park.0": ("Um pouco de verde faz bem para a cabeça.", "A bit of green is good for the mind."),
    "talk.minesla.doing.park.1": ("Hoje resolvi andar sem pressa.", "Today I decided to take it slow."),
    "talk.minesla.doing.visit.0": ("Vim visitar quem mora aqui.", "I came to visit whoever lives here."),
    "talk.minesla.doing.visit.1": ("Bati na porta, mas acho que ninguém ouviu.", "I knocked, but I think nobody heard."),
    "talk.minesla.doing.tavern.0": ("Depois do trabalho, uma caneca. É a regra.", "After work, a mug. That's the rule."),
    "talk.minesla.doing.tavern.1": ("Entre! A noite aqui é boa.", "Come in! Evenings are good here."),
    "talk.minesla.doing.guild.0": ("Vim deixar um pedido no quadro da guilda.", "I came to leave a request on the guild board."),
    "talk.minesla.doing.guild.1": ("Aqui a gente sabe das notícias primeiro.", "This is where news arrives first."),
    "talk.minesla.doing.patrol.0": ("Em ronda. Nada fora do lugar até agora.", "On patrol. Nothing out of place so far."),
    "talk.minesla.doing.patrol.1": ("Conheço cada esquina desta volta.", "I know every corner of this round."),
    "talk.minesla.chat.0": ("Você soube da última?", "Have you heard the latest?"),
    "talk.minesla.chat.1": ("Não acredito!", "I don't believe it!"),
    "talk.minesla.chat.2": ("E como vai a família?", "And how is the family?"),
    "talk.minesla.chat.3": ("Amanhã eu passo lá.", "I'll stop by tomorrow."),
    "talk.minesla.chat.4": ("Quem te contou isso?", "Who told you that?"),
    "talk.minesla.chat.5": ("Foi o que eu disse!", "That's what I said!"),
    "talk.minesla.chat.6": ("Que tempo é este, hein?", "What weather, huh?"),
    "talk.minesla.chat.7": ("Já provou o pão novo da padaria?", "Tried the bakery's new bread?"),
    "talk.minesla.chat.8": ("Trancou a porta de casa, né?", "You locked your door, right?"),
    "talk.minesla.chat.9": ("Andam sumindo coisas por aqui...", "Things have been going missing around here..."),
    "talk.minesla.chat.10": ("Vamos beber alguma coisa mais tarde?", "Drinks later?"),
    "talk.minesla.chat.11": ("Até que enfim te encontrei.", "Found you at last."),
    "job.minesla.shopkeeper": ("Lojista", "Shopkeeper"), "job.minesla.clerk": ("Mestre da guilda", "Guild master"),
    "job.minesla.coachman": ("Cocheiro", "Coachman"), "job.minesla.banker": ("Banqueiro", "Banker"), "job.minesla.guard": ("Guarda", "Guard"), "job.minesla.smith": ("Ferreiro", "Smith"),
    "job.minesla.farmer": ("Fazendeiro", "Farmer"), "job.minesla.miner": ("Mineiro", "Miner"), "job.minesla.mage": ("Mago", "Mage"),
    "job.minesla.hunter": ("Caçador", "Hunter"), "job.minesla.noble": ("Nobre", "Noble"), "job.minesla.patron": ("Freguês", "Patron"),
    "talk.minesla.patron.0": ("Puxe uma cadeira. A que está livre, de preferência.", "Pull up a chair. A free one, preferably."),
    "talk.minesla.patron.1": ("Uma dose aquece. Cinco fazem a sala girar.", "One drink warms you. Five make the room spin."),
    "talk.minesla.patron.2": ("Já viu o quadro de missões? Eu só leio. Aceitar é outra história.", "Seen the quest board? I only read it. Accepting is another matter."),
    "talk.minesla.patron.3": ("Aquele troféu ali me encara desde ontem.", "That trophy has been staring at me since yesterday."),
    "talk.minesla.patron.4": ("A caneca é de quem encher primeiro.", "The mug belongs to whoever fills it first."),
    "talk.minesla.patron.5": ("Vim por cinco minutos. Isso foi depois do almoço.", "I came for five minutes. That was after lunch."),
    "talk.minesla.patron.6": ("Dizem que o baú da Cripta é um caixão. Eu não abriria.", "They say the Crypt's chest is a coffin. I wouldn't open it."),
    "talk.minesla.patron.7": ("O barril da casa é bom. O do vizinho eu não conto.", "The house keg is good. The neighbor's, I won't say."),
    # Paradas da carruagem: 0 é a estação; 1 a 4 seguem as direções do jogo (sul, oeste, norte, leste); 5 é a praça.
    "stop.minesla.0": ("estação", "station"), "stop.minesla.1": ("portão sul", "south gate"), "stop.minesla.2": ("portão oeste", "west gate"),
    "stop.minesla.3": ("portão norte", "north gate"), "stop.minesla.4": ("portão leste", "east gate"), "stop.minesla.5": ("praça central", "central square"),
    # Telas
    "gui.minesla.served_by": ("Quem atende: %s", "Served by %s"), "gui.minesla.buy": ("Comprar", "Buy"), "gui.minesla.sell": ("Vender", "Sell"),
    "gui.minesla.left_today": ("Restam hoje: %s", "Left today: %s"), "gui.minesla.nothing": ("Nada por aqui hoje.", "Nothing here today."),
    "gui.minesla.shop_hint": ("Clique para trocar um. Com Shift, tudo o que der.", "Click to trade one. Hold Shift for as many as possible."),
    "gui.minesla.bank": ("Banco dos Reinos", "Bank of the Kingdoms"), "gui.minesla.bank.wallet": ("Na carteira", "In your purse"),
    "gui.minesla.bank.account": ("Na conta", "In your account"), "gui.minesla.bank.interest": ("Juros do próximo dia", "Interest for the next day"),
    "gui.minesla.bank.amount": ("Quanto?", "How much?"), "gui.minesla.bank.all": ("Tudo", "All"), "gui.minesla.bank.deposit": ("Guardar", "Deposit"),
    "gui.minesla.bank.withdraw": ("Retirar", "Withdraw"), "gui.minesla.bank.coins": ("Moedas", "Coins"),
    "gui.minesla.bank.rule": ("Rende 1%% por dia, até %s Coroas.", "Earns 1%% a day, up to %s Crowns."),
    "gui.minesla.bank.hint": ("Moedas servem para dar ou guardar em baús.", "Coins can be given away or kept in chests."),
    "message.minesla.bank.deposit": ("Você guardou %s Coroas.", "You deposited %s Crowns."), "message.minesla.bank.withdraw": ("Você retirou %s Coroas.", "You withdrew %s Crowns."),
    "message.minesla.bank.coins": ("Você recebeu %s Coroas em moedas.", "You received %s Crowns in coins."),
    "item.minesla.crown": ("Coroa", "Crown"), "item.minesla.crown_bag": ("Saco de Coroas", "Bag of Crowns"),
    "item.minesla.crown.desc": ("Vale %s Coroas. Use para pôr na carteira.", "Worth %s Crowns. Use to put them in your purse."),
    "message.minesla.challenge_failed": ("%s: a condição não foi cumprida. Tente com outro boss.", "%s: the condition wasn't met. Try another boss."),
    "gui.minesla.carriage": ("Viagem de carruagem", "Carriage ride"), "gui.minesla.driver": ("Cocheiro: %s", "Coachman: %s"),
    "gui.minesla.stop": ("%s, %s", "%s, %s"), "gui.minesla.skip_scene": ("Segure %s para pular", "Hold %s to skip"),
    "gui.minesla.guild.store": ("Loja", "Store"), "gui.minesla.quest_xp": ("+%s XP", "+%s XP"),
    "gui.minesla.store.note": ("Quebra-selos: use dentro de uma dungeon da guilda e nenhuma sala tranca mais, até o boss. O do seu rank serve nos ranks abaixo.",
                               "Seal breaker: use it inside a guild dungeon and no room locks anymore, up to the boss. One of your rank works on lower ranks."),
    "item.minesla.seal_breaker": ("Quebra-selos", "Seal Breaker"), "item.minesla.seal_breaker.ranked": ("Quebra-selos %s", "Seal Breaker %s"),
    "item.minesla.seal_breaker.desc": ("Abre todas as salas de uma dungeon da guilda, até o rank %s.", "Opens every room of a guild dungeon, up to rank %s."),
    "item.minesla.seal_breaker.cost": ("Vale até a dungeon acabar. Os baús de tesouro ficam trancados.", "Lasts until the dungeon ends. Treasure chests stay locked."),
    "message.minesla.seal_breaker.used": ("%s usou um quebra-selos: o caminho até o boss está aberto.", "%s used a seal breaker: the way to the boss is open."),
    "message.minesla.seal_breaker.outside": ("Use dentro de uma dungeon da guilda.", "Use it inside a guild dungeon."),
    "message.minesla.seal_breaker.again": ("As salas desta dungeon já estão abertas.", "The rooms of this dungeon are already open."),
    "message.minesla.seal_breaker.weak": ("Este quebra-selos é fraco demais para esta dungeon.", "This seal breaker is too weak for this dungeon."),
    "message.minesla.quest_xp": ("+%s de XP", "+%s XP"),
    "gui.minesla.guild": ("Guilda dos Aventureiros", "Adventurers' Guild"), "gui.minesla.guild.offers": ("Missões", "Quests"),
    "gui.minesla.guild.mine": ("Aceitas", "Accepted"), "gui.minesla.guild.rank": ("Rank", "Rank"),
    "gui.minesla.accept": ("Aceitar", "Accept"), "gui.minesla.claim": ("Entregar", "Turn in"), "gui.minesla.abandon": ("Desistir", "Give up"),
    "gui.minesla.take_trial": ("Fazer o teste de rank", "Take the rank trial"), "gui.minesla.your_rank": ("Você é %s", "You are %s"),
    "gui.minesla.no_offers": ("Sem novas missões aqui hoje. Volte amanhã ou tente outra guilda.", "No new quests here today. Come back tomorrow or try another guild."),
    "gui.minesla.no_quests": ("Você não tem missões abertas.", "You have no open quests."),
    "gui.minesla.guild_limits": ("Prêmios que restam hoje: %s. Missões abertas: %s de %s.", "Rewards left today: %s. Open quests: %s of %s."),
    "gui.minesla.rank_points": ("%s pontos", "%s points"), "gui.minesla.rank_none": ("Sem bônus", "No bonus"),
    "gui.minesla.rank_bonus": ("Todos os status +%s%%  Coroas +%s%%", "All stats +%s%%  Crowns +%s%%"),
    "gui.minesla.rank_progress": ("%s de %s pontos para o %s", "%s of %s points to %s"), "gui.minesla.rank_top": ("Você chegou ao topo!", "You reached the top!"),
    "gui.minesla.rank_note": ("O teste é solo. O rank vale em todos os reinos.", "The trial is solo. Rank counts in every kingdom."),
    "gui.minesla.ready": ("Pronta! Entregue em qualquer guilda do reino.", "Done! Turn it in at any guild of the kingdom."),
    "gui.minesla.ongoing": ("Em andamento", "In progress"), "gui.minesla.state_where": ("%s, a %s", "%s, %s"),
    "gui.minesla.quest_points": ("+%s pontos", "+%s points"), "gui.minesla.quest_log": ("Diário de missões", "Quest log"),
    "gui.minesla.quest_log_hint": ("Os alvos também aparecem no Atlas do Viajante.", "Targets also show up in the Traveler's Atlas."),
    "gui.minesla.direction": ("%s blocos, %s", "%s blocks, %s"),
    "gui.minesla.side.0": ("norte", "north"), "gui.minesla.side.1": ("nordeste", "northeast"), "gui.minesla.side.2": ("leste", "east"),
    "gui.minesla.side.3": ("sudeste", "southeast"), "gui.minesla.side.4": ("sul", "south"), "gui.minesla.side.5": ("sudoeste", "southwest"),
    "gui.minesla.side.6": ("oeste", "west"), "gui.minesla.side.7": ("noroeste", "northwest"),
    "command.minesla.journey": ("%s: %s Coroas, %s, %s pontos de guilda", "%s: %s Crowns, %s, %s guild points"),
    # Avisos
    "message.minesla.too_many_quests": ("Você já tem %s missões abertas.", "You already have %s open quests."),
    "message.minesla.no_more_rewards": ("Este reino já pagou seus %s prêmios de hoje. Volte amanhã.", "This kingdom already paid your %s rewards for today. Come back tomorrow."),
    "message.minesla.peaceful_quest": ("No modo Pacífico ninguém aparece aqui. Mude a dificuldade.", "In Peaceful mode nobody shows up here. Change the difficulty."),
    "message.minesla.missing_items": ("Ainda faltam itens.", "You are still missing items."),
    "message.minesla.quest_paid": ("%s: você recebeu %s Coroas e %s pontos de guilda.", "%s: you got %s Crowns and %s guild points."),
    "message.minesla.quest_done": ("Missão pronta: %s. Entregue em uma guilda do reino.", "Quest done: %s. Turn it in at a guild of the kingdom."),
    "message.minesla.quest_progress": ("%s: %s de %s", "%s: %s of %s"),
    "message.minesla.trial_ready": ("Você já pode fazer o teste para o %s em qualquer guilda.", "You can now take the trial for %s at any guild."),
    "message.minesla.trial_accepted": ("%s aceito. O tempo de %s minutos só começa quando você chegar lá.", "%s accepted. The %s-minute timer only starts when you arrive."),
    "message.minesla.trial_start": ("O teste começou! Você tem %s minutos.", "The trial has begun! You have %s minutes."),
    "message.minesla.trial_time": ("%s: o tempo acabou. Tente de novo na guilda.", "%s: time is up. Try again at the guild."),
    "message.minesla.trial_death": ("%s: você caiu. Tente de novo na guilda.", "%s: you fell. Try again at the guild."),
    "message.minesla.rank_up": ("Você chegou ao %s!", "You reached %s!"),
    "message.minesla.rank_up.bonus": ("+%s%% em todos os status e +%s%% de Coroas", "+%s%% to all stats and +%s%% Crowns"),
    "message.minesla.ride_paid": ("Você pagou %s Coroas ao cocheiro.", "You paid the coachman %s Crowns."),
    # Falas de serviço
    "talk.minesla.parcel": ("Era isso que eu esperava! Muito obrigado.", "Just what I was waiting for! Thank you."),
    "talk.minesla.lost.waiting": ("Alguém disse que viria me buscar...", "Someone said they would come for me..."),
    "talk.minesla.lost.danger": ("Cuidado! Ainda tem criaturas por perto!", "Careful! There are still creatures around!"),
    "talk.minesla.lost.saved": ("Você me salvou! Agora eu sei o caminho de casa.", "You saved me! I know the way home now."),
    "talk.minesla.driver.combat": ("Com alguém atrás de você? Nem pensar. Espere a poeira baixar.", "With someone after you? No way. Wait until it settles."),
    "talk.minesla.driver.nowhere": ("Você ainda não conhece outra cidade. Vá até lá uma vez e depois eu levo.", "You don't know another town yet. Get there once and I'll take you after that."),
    "talk.minesla.driver.poor": ("Faltam Coroas para essa viagem.", "You don't have enough Crowns for that trip."),
}
for letter in "FEDCBAS":
    TEXT[f"guild_rank.minesla.{letter.lower()}"] = (f"rank {letter}", f"rank {letter}")

QUEST_TEXT = {
    "furs": ("Couro para o inverno", "Leather for winter", "Leve %1$s peças de couro ao balcão. As capas da guarda não se fazem sozinhas.", "Bring %1$s leather to the desk. The guards' cloaks won't sew themselves."),
    "firewood": ("Lenha para as lareiras", "Firewood", "Traga %1$s toras de pinheiro. A noite promete.", "Bring %1$s spruce logs. It will be a cold night."),
    "berries": ("Bagas da neve", "Snow berries", "Colha %1$s bagas doces para o ensopado da taverna.", "Pick %1$s sweet berries for the tavern stew."),
    "undead": ("Ruídos à noite", "Noises at night", "Vença %1$s mortos-vivos em qualquer lugar.", "Defeat %1$s undead anywhere."),
    "spiders": ("Teias no celeiro", "Webs in the barn", "Vença %1$s aranhas de qualquer tipo.", "Defeat %1$s spiders of any kind."),
    "parcel_shop": ("Encomenda da feira", "Market parcel", "Leve um pacote a um lojista desta cidade. A direção está no diário.", "Take a parcel to a shopkeeper in this city. The quest log shows the way."),
    "letter_town": ("Carta de longe", "A letter from afar", "Leve uma carta à guilda de %2$s.", "Take a letter to the guild of %2$s."),
    "cook_stew": ("Jantar da guarda", "Dinner for the guards", "Cozinhe e entregue %1$s Ensopados do Norte.", "Cook and turn in %1$s Northern Stews."),
    "cook_bread": ("Pão para o mercado", "Bread for the market", "Asse e entregue %1$s Pães de Mel.", "Bake and turn in %1$s Honey Breads."),
    "wolves": ("Uivos na estrada", "Howls on the road", "Vença %1$s Lobos de Gelo.", "Defeat %1$s Ice Wolves."),
    "rescue": ("Perdido na nevasca", "Lost in the blizzard", "Alguém não voltou para casa perto de %2$s. Ache a pessoa e tire as criaturas de perto.", "Someone near %2$s didn't come home. Find them and clear the creatures around."),
    "camp": ("Acampamento de bandidos", "Bandit camp", "Bandidos se instalaram perto de %2$s. Vença os %1$s.", "Bandits settled near %2$s. Defeat all %1$s."),
    "bears": ("Donos da caverna", "Owners of the cave", "Vença %1$s Ursos das Cavernas.", "Defeat %1$s Cave Bears."),
    "mithril": ("Mithril para a forja", "Mithril for the forge", "Entregue %1$s barras de Mithril.", "Turn in %1$s Mithril Ingots."),
    "treasure": ("Mapa do tesouro", "Treasure map", "Um X vermelho no chão, perto de %2$s. Cave e abra o que estiver embaixo.", "A red X on the ground near %2$s. Dig and open what lies below."),
    "dungeon": ("O mal lá embaixo", "The evil below", "Vença o boss de uma dungeon do mundo normal: a Cripta Esquecida ou a Torre Arcana.", "Defeat the boss of an Overworld dungeon: the Forgotten Crypt or the Arcane Tower."),
    "troll": ("Passos de gigante", "Giant footsteps", "Vença %1$s Trolls da Neve. Eles são raros e vivem nos Picos Congelados.", "Defeat %1$s Snow Trolls. They are rare and live in the Frozen Peaks."),
    "stronghold": ("Covil dos ladrões", "Thieves' den", "O maior bando do norte está perto de %2$s. São %1$s.", "The biggest gang of the north is near %2$s. There are %1$s."),
    "trolls": ("Vales que tremem", "Shaking valleys", "Vença %1$s Trolls da Neve.", "Defeat %1$s Snow Trolls."),
    "sober_boss": ("Sem muleta", "No crutches", "Vença qualquer boss sem beber nenhuma poção durante a luta.", "Defeat any boss without drinking a single potion during the fight."),
    "nest": ("O inverno tem dentes", "Winter has teeth", "Um troll, ursos e lobos dividem uma toca perto de %2$s. Vença os %1$s.", "A troll, bears and wolves share a den near %2$s. Defeat all %1$s."),
    "trial_b": ("Teste do rank B", "Rank B trial", "Sozinho, vença dois Trolls da Neve e dois Ursos das Cavernas dentro do tempo.", "Alone, defeat two Snow Trolls and two Cave Bears before time runs out."),
    "trial_e": ("Teste do rank E", "Rank E trial", "Sozinho, vença %1$s mortos-vivos no ponto marcado, dentro do tempo.", "Alone, defeat %1$s undead at the marked spot before time runs out."),
    "trial_d": ("Teste do rank D", "Rank D trial", "Sozinho, limpe um bando de %1$s bandidos dentro do tempo.", "Alone, clear a gang of %1$s bandits before time runs out."),
    "trial_c": ("Teste do rank C", "Rank C trial", "Sozinho, vença um Troll da Neve e a matilha dele dentro do tempo.", "Alone, defeat a Snow Troll and its pack before time runs out."),
}

# (português, inglês) por país. "any" tem 8 falas, "night" e as profissões têm 4.
TALK = {"nevaria": {
    "any": [("Feche a porta ao entrar, por favor. O frio não paga aluguel.", "Close the door behind you, please. The cold pays no rent."),
            ("Dizem que o castelo tem um sino que só toca quando a neve para. Nunca ouvi.", "They say the castle has a bell that only rings when the snow stops. I never heard it."),
            ("Se for viajar, procure o cocheiro. A pé, o pé congela.", "If you're traveling, find the coachman. On foot, your feet freeze."),
            ("Já passou na guilda da praça? Sempre tem trabalho.", "Been to the guild on the square? There's always work."),
            ("Bom dia! Ou boa tarde. Com essa neve, quem sabe?", "Good morning! Or afternoon. With this snow, who knows?"),
            ("Minha avó atravessou a tundra só com um pão e uma faca.", "My grandmother crossed the tundra with just a loaf and a knife."),
            ("O vale das termas é o melhor lugar do mundo. Água quente, de graça!", "The hot springs vale is the best place in the world. Hot water, for free!"),
            ("Cuidado com os picos. Os trolls ouvem melhor do que parecem.", "Mind the peaks. Trolls hear better than they look.")],
    "night": [("Tarde, não? As lojas só abrem ao amanhecer.", "Late, isn't it? Shops only open at dawn."), ("A guarda da noite cuida de tudo. Quase tudo.", "The night watch handles everything. Almost."),
              ("Vou para casa antes que a lareira apague.", "I'm heading home before the fire goes out."), ("Olhe para cima. Às vezes a aurora aparece.", "Look up. Sometimes the aurora shows.")],
    "guard": [("Ande com calma e com as mãos à vista.", "Walk calmly, hands where I can see them."), ("Nenhum monstro passa desta muralha.", "No monster gets past this wall."),
              ("Se alguém for ferido aqui dentro, eu vou atrás.", "If anyone gets hurt in here, I'm coming."), ("Sonho com um turno perto do forno da padaria.", "I dream of a shift by the bakery oven.")],
    "smith": [("Gelo do fundo não derrete. É com ele que fazemos a Presa de Gelo.", "Deep ice doesn't melt. That's what we make Frostfang from."), ("Barra de Mithril? A loja de armas paga bem.", "Mithril ingots? The weapon shop pays well."),
              ("Malhar ferro com luva é uma arte.", "Hammering iron in mittens is an art."), ("O calor da forja é meu único luxo.", "The forge's heat is my only luxury.")],
    "farmer": [("Colher debaixo de neve ensina paciência.", "Harvesting under snow teaches patience."), ("As abelhas daqui dormem mais do que eu.", "The bees here sleep more than I do."),
               ("Bagas doces, espinhos nem tanto.", "Sweet berries, not so sweet thorns."), ("O moinho range quando vai nevar forte.", "The mill creaks when heavy snow is coming.")],
    "miner": [("Minafria fica fundo, mas o Mithril compensa.", "Coldmine runs deep, but the Mithril is worth it."), ("Ouvi batidas do outro lado da pedra. Ninguém trabalhava lá.", "I heard knocking on the other side of the rock. Nobody was working there."),
              ("Capacete na cabeça e canário na gaiola.", "Helmet on, canary in the cage."), ("Cristal de Mana zumbe quando está perto.", "Mana Crystal hums when it's near.")],
    "mage": [("A escola do Gelo nasceu aqui, na nossa torre.", "The Ice school was born here, in our tower."), ("Silêncio. Estou contando flocos.", "Quiet. I'm counting snowflakes."),
             ("Magia é só paciência com luz.", "Magic is just patience with light."), ("Núcleo Arcano? Eu trocaria meu cajado por um.", "Arcane Core? I'd trade my staff for one.")],
    "hunter": [("Pegada funda, animal grande. Pegada funda e redonda, corra.", "Deep track, big animal. Deep and round, run."), ("Os alces não atacam. A não ser que você comece.", "Moose don't attack. Unless you start it."),
               ("Lobo de Gelo nunca anda sozinho.", "An Ice Wolf never walks alone."), ("Uma boa pele vale mais que uma boa história.", "A good pelt is worth more than a good story.")],
    "noble": [("A rainha anda preocupada. Não me pergunte com o quê.", "The queen has been worried. Don't ask me why."), ("O teatro? Só se a estufa estiver acesa.", "The theater? Only if the stove is lit."),
              ("Trovália faz bom aço, mas péssimos sapatos.", "Trovalia makes fine steel and dreadful shoes."), ("Um aventureiro de rank alto senta à mesa de qualquer um.", "A high-ranked adventurer sits at anyone's table.")],
}}


def texts():
    text = dict(TEXT)
    quests = {**QUEST_TEXT, **{f"{country}_{name}": row[1:] for country, land in ABROAD.items() for name, row in land.QUESTS.items()}}
    for quest, (pt, en, pt_desc, en_desc) in quests.items():
        text[f"quest.minesla.{quest}"] = (pt, en)
        text[f"quest.minesla.{quest}.desc"] = (pt_desc, en_desc)
    for country, groups in {**TALK, **{country: land.TALK for country, land in ABROAD.items()}}.items():
        for group, lines in groups.items():
            for index, line in enumerate(lines):
                text[f"talk.minesla.{country}.{group}.{index}"] = line
    text.update(corte.texts())
    text.update(aventureiros.texts())
    text.update(fronteiras.texts())
    text.update(festivais.texts())
    text.update(batalha_final.texts())
    text.update(dungeons_missao.texts())
    return text
