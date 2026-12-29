#!/usr/bin/env python3
"""O Bestiário: páginas, fraquezas, armas de cada jeito de bater, ícones, receita e textos.

Uso: python3 tools/bestiario.py. Rode depois de gerar_dados.py, gerar_reinos.py e mochilas.py, que recriam textos.
Uma criatura nova é uma linha em PAGES: "id": (abates, fraquezas, texto em português, texto em inglês).
"""
import json

from gerar_icones import arc, disc, flame, line, poly, render
from modelagem import ASSETS, save_image

DATA = ASSETS.parents[1] / "data"
MC, MOD = "minecraft:", "minesla:"

NAMES = json.loads((ASSETS / "lang/pt_br.json").read_text(encoding="utf-8"))

# Abates para completar a página.
CALM, COMMON, ROOM, STRONG, RARE = 8, 20, 15, 6, 5
WORLD_BOSS, QUEST_BOSS = 3, 2
# Montarias: domar uma também conta como um abate, então ninguém precisa matá-las.
TAMED = 1

PAGES = {
    "overworld": {
        MC + "bogged": (COMMON, "fire crush", "Um esqueleto que passou tempo demais no pântano. Os cogumelos vieram de graça.", "A skeleton that spent too long in the swamp. The mushrooms came free."),
        MC + "breeze": (5, "ice crush", "Vive nas câmaras de provação e devolve as suas flechas com um sopro.", "Lives in trial chambers and blows your arrows right back."),
        MC + "cave_spider": (COMMON, "fire slash", "Pequena, venenosa e cabe em qualquer buraco. Inclusive no seu.", "Small, venomous and fits any gap. Even yours."),
        MC + "creeper": (COMMON, "ice pierce", "Só quer um abraço. Um abraço bem demorado.", "It just wants a hug. A very final hug."),
        MC + "drowned": (COMMON, "lightning slash", "Não sabia nadar. Agora não faz outra coisa.", "Couldn't swim. Now it does nothing else."),
        MC + "elder_guardian": (3, "lightning crush", "O dono dos monumentos do oceano. Cansa os braços de quem tenta minerar.", "Rules the ocean monuments. Tires the arms of anyone who tries to mine."),
        MC + "evoker": (5, "slash void", "Chama presas do chão e ajudantes com asas. O totem dele salva vidas, menos a dele.", "Calls fangs from the floor and winged helpers. His totem saves lives, just not his."),
        MC + "guardian": (COMMON, "lightning crush", "Um peixe com espinhos e um raio no olho. Nem pense em pescar.", "A spiky fish with a laser eye. Do not try fishing for it."),
        MC + "husk": (COMMON, "ice slash", "O sol do deserto secou tudo, menos a fome.", "The desert sun dried everything except its hunger."),
        MC + "phantom": (10, "fire pierce", "Aparece para quem não dorme. É a natureza mandando você para a cama.", "Shows up for the sleepless. Nature's way of sending you to bed."),
        MC + "pillager": (COMMON, "slash lightning", "Vem de besta e com amigos. Raramente é visita.", "Comes with a crossbow and friends. Rarely a social visit."),
        MC + "ravager": (STRONG, "pierce ice", "Um touro de guerra que derruba plantações e vizinhos.", "A war bull that flattens crops and neighbors."),
        MC + "silverfish": (COMMON, "fire crush", "Mora dentro da pedra. Bata em um e a família toda sai.", "Lives inside stone. Hit one and the whole family comes out."),
        MC + "skeleton": (COMMON, "crush fire", "Atira bem demais para quem não tem olhos.", "Shoots far too well for someone without eyes."),
        MC + "slime": (COMMON, "slash fire", "Corte um e ganhe vários. Péssimo para limpar, ótimo para pistões.", "Cut one, get many. Awful to clean, great for pistons."),
        MC + "spider": (COMMON, "fire slash", "De dia é calma. À noite lembra que tem oito patas e nenhum juízo.", "Calm by day. At night it recalls it has eight legs and no sense."),
        MC + "stray": (COMMON, "fire crush", "As flechas dele deixam você lento, que é como ele gosta.", "Its arrows slow you down, just how it likes you."),
        MC + "vex": (10, "slash lightning", "Atravessa paredes e boas maneiras.", "Flies through walls and good manners."),
        MC + "vindicator": (10, "pierce fire", "Cuida da mansão com um machado e nenhuma conversa.", "Guards the mansion with an axe and no small talk."),
        MC + "warden": (2, "lightning pierce", "Cego, enorme e com ótimos ouvidos. O livro recomenda não ter vindo.", "Blind, huge and an excellent listener. This book advises not having come."),
        MC + "witch": (10, "slash ice", "Tem uma poção para tudo, menos para a solidão.", "Has a potion for everything but loneliness."),
        MC + "zombie": (COMMON, "fire slash", "O primeiro susto de todo aventureiro. Bate à porta e não aceita não.", "Every adventurer's first scare. Knocks and won't take no."),
        MC + "zombie_villager": (10, "fire slash", "Já vendeu pão. Ainda dá para salvar, com uma maçã e paciência.", "Used to sell bread. Can still be saved with an apple and patience."),
        MOD + "bandit": (COMMON, "slash lightning", "Cobra pedágio nas estradas. Não dá recibo.", "Charges a toll on the roads. No receipts."),
    },
    "beyond": {
        MC + "blaze": (COMMON, "ice crush", "Fogo que aprendeu a voar e a mirar.", "Fire that learned to fly and aim."),
        MC + "enderman": (COMMON, "slash lightning", "Tímido. Odeia ser encarado e adora mudar blocos de lugar.", "Shy. Hates staring and loves moving blocks around."),
        MC + "endermite": (3, "fire crush", "Às vezes sai de uma pérola do Fim. O enderman detesta.", "Sometimes pops out of an ender pearl. Endermen can't stand it."),
        MC + "ghast": (10, "pierce ice", "Chora de longe e cospe fogo de mais longe ainda.", "Cries from afar and spits fire from even farther."),
        MC + "hoglin": (COMMON, "pierce ice", "Costeleta com presas. Ela também acha você apetitoso.", "Pork chops with tusks. It finds you tasty too."),
        MC + "magma_cube": (COMMON, "ice slash", "Um slime que passou do ponto.", "An overcooked slime."),
        MC + "piglin": (COMMON, "slash ice", "Troca qualquer coisa por ouro. Sem ouro na roupa, troca socos.", "Trades anything for gold. Without gold on you, it trades punches."),
        MC + "piglin_brute": (5, "pierce ice", "Guarda o bastião e não se impressiona com ouro nenhum.", "Guards the bastion and no gold impresses it."),
        MC + "shulker": (10, "crush lightning", "Uma caixa que atira. Feche a tampa antes que ela abra.", "A box that shoots. Close the lid before it opens."),
        MC + "wither": (2, "slash lightning", "Três cabeças e nenhuma ideia boa. Deixa uma estrela do Nether.", "Three heads and not one good idea. Leaves a nether star."),
        MC + "wither_skeleton": (COMMON, "crush ice", "Alto, queimado e com uma espada que apodrece a vida.", "Tall, burnt and with a blade that rots life away."),
        MC + "zombified_piglin": (COMMON, "slash ice", "Mexeu com um, mexeu com todos os outros. É literal.", "Mess with one, mess with them all. Literally."),
    },
    "nevaria": {
        "moose": (CALM, "pierce fire", "Dono da floresta de neve. Pacífico até alguém ter uma ideia ruim.", "Owner of the snowy woods. Peaceful until someone has a bad idea."),
        "penguin": (CALM, "slash lightning", "Só estava passando. O livro não julga, mas anota.", "It was just passing by. This book doesn't judge, but it takes notes."),
        "giant_hare": (CALM, "pierce fire", "Pula mais longe do que você corre.", "Leaps farther than you can run."),
        "musk_ox": (CALM, "fire pierce", "Um cobertor com chifres. Foge quando apanha.", "A blanket with horns. Runs when hurt."),
        "ice_wolf": (COMMON, "fire slash", "Caça em bando: se viu um, os outros já viram você.", "Hunts in packs: if you saw one, the rest saw you."),
        "cave_bear": (10, "fire pierce", "Não gosta de visitas. Afaste-se e ele desiste.", "Dislikes visitors. Back away and it gives up."),
        "snow_troll": (RARE, "fire slash", "Raro, enorme e mal-humorado desde a última era do gelo.", "Rare, huge and grumpy since the last ice age."),
        "frozen_zombie": (COMMON, "fire crush", "Conservado no gelo. Continua com fome.", "Kept on ice. Still hungry."),
        "ice_spider": (COMMON, "fire crush", "A teia dela congela. A mordida também.", "Its web freezes. So does its bite."),
        "snow_wolf": (TAMED, "fire crush", "Corre por cima da água e dorme em cima do dono. Dê carne, não espada.", "Runs on water and sleeps on its owner. Offer meat, not a sword."),
    },
    "trovalia": {
        "shock_ram": (CALM, "ice slash", "Dá choque em quem encosta. A lã é ótima, a tosa é um risco.", "Shocks whoever touches it. Great wool, risky shearing."),
        "silver_heron": (CALM, "pierce fire", "Fica em uma perna só, esperando o peixe e a tempestade.", "Stands on one leg, waiting for the fish and the storm."),
        "wind_horse": (CALM, "pierce ice", "Dá para domar. Matar também dá, mas aí você volta a pé.", "You can tame it. You can also kill it, but then you walk home."),
        "copper_lizard": (CALM, "crush ice", "Esverdeia com a idade, como qualquer telhado.", "Turns green with age, like any roof."),
        "storm_falcon": (COMMON, "pierce ice", "Mergulha das nuvens com um raio nas garras.", "Dives from the clouds with lightning in its claws."),
        "electric_boar": (COMMON, "ice pierce", "Investe em linha reta. Saia da frente e deixe a parede cuidar dele.", "Charges in a straight line. Step aside and let the wall handle it."),
        "broken_copper_golem": (RARE, "crush ice", "Ninguém lembra quem o quebrou. Ele lembra.", "Nobody recalls who broke it. It does."),
        "lightning_skeleton": (COMMON, "crush fire", "Um raio caiu nele e ele gostou.", "Lightning struck it, and it liked that."),
        "storm_creeper": (COMMON, "ice pierce", "Um abraço de alta tensão. Um parry cancela a explosão.", "A high-voltage hug. A parry cancels the blast."),
        "storm_griffin": (TAMED, "pierce ice", "Metade águia, metade leão, inteiramente vaidoso. Aceita peixe.", "Half eagle, half lion, entirely vain. Takes fish."),
    },
    "solaria": {
        "pack_camel": (CALM, "pierce ice", "Carrega a casa inteira nas costas e reclama com razão.", "Carries a whole house on its back and rightly complains."),
        "antelope": (CALM, "pierce lightning", "Foge ao menor passo. Chegue agachado.", "Bolts at the slightest step. Sneak up on it."),
        "meerkat": (CALM, "slash ice", "Sempre tem um de vigia. Ele já avisou os outros.", "One is always on watch. It has already told the others."),
        "toucan": (CALM, "pierce ice", "O bico é maior que a coragem.", "Its beak is bigger than its courage."),
        "ember_scorpion": (COMMON, "ice crush", "O ferrão queima antes de doer.", "The sting burns before it hurts."),
        "hyena": (COMMON, "pierce ice", "Ri de você, e a risada acelera o bando.", "Laughs at you, and the laugh speeds up the pack."),
        "fire_lion": (RARE, "ice pierce", "O rei do deserto. A juba está mesmo em chamas.", "King of the desert. Yes, the mane is really on fire."),
        "mummified_zombie": (COMMON, "fire slash", "Embrulhado para presente há três mil anos.", "Gift-wrapped three thousand years ago."),
        "dune_spider": (COMMON, "ice crush", "Espera enterrada na areia. Olhe onde pisa.", "Waits buried in the sand. Mind your step."),
        "dune_raptor": (TAMED, "ice pierce", "O mais veloz do deserto. Só para se houver frango.", "The fastest thing in the desert. Only stops for chicken."),
    },
    "umbralia": {
        "violet_deer": (CALM, "pierce fire", "Os chifres brilham no escuro, o que não ajuda a se esconder.", "Its antlers glow in the dark, which doesn't help it hide."),
        "owl": (CALM, "pierce lightning", "Vê tudo e não conta nada.", "Sees everything and tells nothing."),
        "glow_toad": (CALM, "slash ice", "Uma lanterna que coaxa.", "A lantern that croaks."),
        "giant_snail": (CALM, "crush fire", "Fecha a casa quando apanha. Inveja de muita gente.", "Shuts its house when hit. Many envy that."),
        "shadow_spider": (COMMON, "fire lightning", "Some de verdade. Se não a vê, ela está atrás.", "Truly vanishes. If you can't see it, it's behind you."),
        "night_panther": (COMMON, "fire pierce", "Você ouve o salto só quando ele acaba.", "You only hear the leap once it's over."),
        "awakened_tree": (RARE, "fire slash", "Dormia muito bem até alguém chegar com um machado.", "Was sleeping soundly until someone came with an axe."),
        "fungal_zombie": (COMMON, "fire slash", "Metade zumbi, metade jantar duvidoso.", "Half zombie, half questionable dinner."),
        "marsh_witch": (COMMON, "slash lightning", "Atira frascos com pontaria de quem treinou em sapos.", "Throws flasks with an aim practiced on toads."),
        "moon_stag": (TAMED, "fire void", "Anda onde a lua alcança e adora maçã. Seja gentil.", "Walks wherever the moon reaches and loves apples. Be kind."),
    },
    "cindaria": {
        "basalt_armadillo": (CALM, "crush ice", "Enrola-se e espera você ir embora. É um bom plano.", "Curls up and waits for you to leave. It's a good plan."),
        "ash_bat": (COMMON, "ice pierce", "Vem em nuvem. A nuvem morde.", "Comes as a cloud. The cloud bites."),
        "lava_serpent": (RARE, "ice pierce", "Nada na lava e salta para a margem. É aí que ela fica ao alcance.", "Swims in lava and leaps ashore. That's when you can reach it."),
        "magma_salamander": (TAMED, "ice slash", "Passeia na lava como quem vai à praia.", "Strolls on lava like a day at the beach."),
    },
    "estelaria": {
        "drifting_jellyfish": (CALM, "lightning slash", "Boia sobre o vazio sem nenhuma preocupação.", "Floats over the void without a care."),
        "eclipse_hunter": (COMMON, "fire slash", "Some na sombra e volta com a foice.", "Fades into shadow and returns with the scythe."),
        "star_whale": (3, "lightning pierce", "Canta entre as ilhas e só luta com quem a fere. Pense bem.", "Sings between the islands and only fights those who hurt it. Think twice."),
        "void_ray": (TAMED, "lightning pierce", "Nada no céu entre as ilhas. Uma fruta do coro e ela leva você junto.", "Swims the sky between islands. One chorus fruit and it takes you along."),
    },
    "dungeons": {
        "grave_soldier": (ROOM, "crush fire", "Morreu em serviço e não foi dispensado.", "Died on duty and was never dismissed."),
        "gravedigger": (ROOM, "fire slash", "Já abriu a sua cova. Só falta medir.", "Has already dug your grave. Just needs your size."),
        "wailing_soul": (ROOM, "lightning void", "Chora por alguém. Pode ser por você.", "Weeps for someone. Might be you."),
        "bone_crawler": (ROOM, "crush fire", "Sobrou osso de todo mundo, então juntaram.", "There were spare bones, so they were put together."),
        "corrupted_apprentice": (ROOM, "slash ice", "Pulou a aula de segurança.", "Skipped the safety class."),
        "enchanted_armor": (ROOM, "crush lightning", "Não tem ninguém dentro. Eu olhei.", "There's nobody inside. I checked."),
        "living_grimoire": (ROOM, "fire slash", "Um livro que morde. Este aqui, por enquanto, não.", "A book that bites. This one doesn't, for now."),
        "homunculus": (ROOM, "crush fire", "Feito em um frasco e bravo com isso.", "Made in a flask and angry about it."),
        "infernal_smith": (ROOM, "ice pierce", "Trabalha em cima do prazo e de quem entra.", "Hammers deadlines and trespassers alike."),
        "ember_hound": (ROOM, "ice pierce", "Bom garoto. Não faça carinho.", "Good boy. Do not pet."),
        "slag_golem": (ROOM, "crush ice", "O que sobra da forja também quer trabalhar.", "The forge's leftovers want a job too."),
        "living_spark": (ROOM, "ice slash", "Pequena, veloz e péssima perto de pólvora.", "Small, fast and terrible around gunpowder."),
        "ash_acolyte": (ROOM, "slash ice", "Reza alto para não ouvir a própria dúvida.", "Prays loudly to drown out the doubt."),
        "flagellant": (ROOM, "pierce ice", "Dói mais nele do que em você. Mentira.", "Hurts him more than you. That's a lie."),
        "charred_gargoyle": (ROOM, "crush ice", "Fingiu ser enfeite por séculos.", "Pretended to be decor for centuries."),
        "walking_censer": (ROOM, "crush lightning", "Cheira bem. É a única coisa boa nele.", "Smells nice. That's the only nice thing about it."),
        "void_sentinel": (ROOM, "crush lightning", "Guarda o nada com muita dedicação.", "Guards nothingness with great dedication."),
        "wandering_eye": (ROOM, "pierce fire", "Pisca nunca. Perde um concurso de encarar com uma flecha.", "Never blinks. Loses staring contests to arrows."),
        "devourer": (ROOM, "fire slash", "Comeu o resto da ficha.", "Ate the rest of this entry."),
        "rift_weaver": (ROOM, "slash lightning", "Costura fendas no ar. Não aceita encomendas.", "Sews rifts in the air. Takes no orders."),
        "lost_astronomer": (ROOM, "slash fire", "Olhou tanto para o céu que esqueceu o caminho de volta.", "Stared at the sky so long he forgot the way home."),
        "celestial_automaton": (ROOM, "crush lightning", "Dá corda em si mesmo e em quem atrapalha.", "Winds itself up, and anyone in its way."),
        "serpent_hatchling": (ROOM, "ice pierce", "A mãe é maior. Bem maior.", "The mother is bigger. Much bigger."),
        "crystal_crab": (ROOM, "crush void", "Bonito na estante, terrível no tornozelo.", "Lovely on a shelf, terrible on an ankle."),
    },
    "bosses": {
        "tomb_king": (WORLD_BOSS, "crush fire", "Reina na Cripta Esquecida sobre súditos que não reclamam mais.", "Rules the Forgotten Crypt over subjects who no longer complain."),
        "corrupted_archmage": (WORLD_BOSS, "slash void", "Leu o livro proibido até o fim. No alto da Torre Arcana.", "Read the forbidden book to the end. Atop the Arcane Tower."),
        "magma_colossus": (WORLD_BOSS, "ice crush", "O coração da Forja Infernal ainda bate, e bate forte.", "The heart of the Infernal Forge still beats, and beats hard."),
        "ash_priestess": (WORLD_BOSS, "ice pierce", "Queimou a Catedral para que ninguém saísse da missa.", "Burned the Cathedral so nobody would leave the service."),
        "void_guardian": (WORLD_BOSS, "lightning crush", "Protege o Santuário do Vazio de tudo, até da luz.", "Protects the Void Sanctuary from everything, even light."),
        "astral_serpent": (WORLD_BOSS, "ice pierce", "Dá voltas no Observatório Partido desde que as estrelas eram novas.", "Has circled the Broken Observatory since the stars were young."),
        "rusted_foreman": (QUEST_BOSS, "crush lightning", "O turno na Mina Enferrujada não acabou. Nunca acaba.", "The shift at the Rusted Mine isn't over. It never is."),
        "goblin_king": (QUEST_BOSS, "slash fire", "Coroa roubada, trono roubado, Covil dos Goblins alugado.", "Stolen crown, stolen throne, rented Goblin Den."),
        "fungal_matron": (QUEST_BOSS, "fire slash", "Cuida do Jardim Apodrecido. Você seria um ótimo adubo.", "Tends the Rotten Garden. You'd make great compost."),
        "headless_executioner": (QUEST_BOSS, "crush lightning", "Perdeu a cabeça no trabalho. Na Prisão dos Condenados.", "Lost his head on the job. At the Condemned Prison."),
        "frost_knight": (QUEST_BOSS, "fire crush", "Jurou guardar o Salão Congelado até o degelo.", "Swore to guard the Frozen Vault until the thaw."),
        "silk_weaver": (QUEST_BOSS, "fire crush", "Tece no Ninho de Seda. O vestido é lindo, o convite é armadilha.", "Weaves in the Silk Nest. Lovely dress, terrible invitation."),
        "iron_general": (QUEST_BOSS, "lightning crush", "A guerra acabou. Ninguém no Arsenal Abandonado teve coragem de contar.", "The war is over. Nobody at the Abandoned Arsenal dared tell him."),
        "abyssal_priest": (QUEST_BOSS, "lightning pierce", "Prega para as profundezas no Templo Afundado. Elas respondem.", "Preaches to the deep in the Sunken Temple. It answers."),
        "thunder_herald": (QUEST_BOSS, "ice crush", "Anuncia a tempestade na Cidadela. Ele é a tempestade.", "Announces the storm at the Citadel. He is the storm."),
        "crimson_count": (QUEST_BOSS, "fire pierce", "Recebe muito bem na Mansão Carmesim. O jantar é você.", "A gracious host at the Crimson Manor. You are dinner."),
        "eternal_clockmaker": (QUEST_BOSS, "lightning crush", "Tem todo o tempo do mundo no Relicário. Você, não.", "Has all the time in the world at the Reliquary. You don't."),
        "eclipse_seraph": (QUEST_BOSS, "void pierce", "Apagou o sol do Santuário para ninguém ver as asas caírem.", "Put out the Sanctum's sun so none would see the wings fall."),
        "drowned_admiral": (WORLD_BOSS, "lightning slash", "Afundou com o navio e subiu com a sua linha. Quer o barco de volta.", "Went down with the ship and came up on your line. Wants the boat back."),
        "void_dragon": (1, "lightning pierce", "Foi preciso juntar seis reis para esta página. Guarde bem o livro.", "It took six rulers to write this page. Keep this book safe."),
    },
}

# O que o jogo solta por código, fora da tabela de saque.
EXTRA = {MC + "wither": [MC + "nether_star"]}

# As armas do mod e as do jogo, pelo jeito de ferir.
STRIKES = {
    "slash": ["#minecraft:swords", "#minecraft:axes", *(f"#minesla:weapon/{kind}" for kind in ("sword", "katana", "greatsword", "battle_axe", "scythe")), *(MOD + name for name in (
        "kings_ruin", "arcane_blade", "ash_reaper", "spore_sickle", "last_sentence", "everfrost", "eclipse_blade", "dragons_dusk", "glacier_halberd", "solar_scimitar",
        "ember_glaive", "masterpiece", "winter_oath", "noon_saber", "umbral_scythe", "eclipse_scythe", "cinder_blade"))],
    "pierce": ["minecraft:trident", "#minesla:weapon/dagger", "#minesla:weapon/spear", *(MOD + name for name in (
        "ritual_dagger", "horizon_spear", "astral_fang", "foremans_pick", "widow_fang", "tide_trident", "crimson_rapier", "minute_hand", "frostfang", "stormneedle",
        "lightning_spear", "last_secret", "nightfang", "astral_rapier"))],
    "crush": ["minecraft:mace", "#minesla:weapon/hammer", *(MOD + name for name in ("forge_heart", "royal_club", "warbanner", "skybreaker", "bastion_hammer", "forge_hammer", "wreck_anchor"))],
}

BOLT = lambda c, l: [poly(c, (9.6, 1), (3.6, 9), (7.4, 9), (5.6, 15), (12.4, 6.6), (8.6, 6.6)), line(l, 0.9, (8.6, 3.4), (5.6, 8))]
WEAKNESSES = {
    "fire": ("Fogo", "Fire", "Magias de Fogo.", "Fire spells.", "fire", lambda d, c, l, w: [flame(d, c, l, w)]),
    "ice": ("Gelo", "Ice", "Magias de Gelo.", "Ice spells.", "ice", lambda d, c, l, w: [
        line(c, 1.5, (8, 1.4), (8, 14.6)), line(c, 1.5, (2.3, 4.7), (13.7, 11.3)), line(c, 1.5, (13.7, 4.7), (2.3, 11.3)), disc(w, 8, 8, 1.5),
        *(line(l, 1, *points) for points in (((6, 2.6), (8, 4.4), (10, 2.6)), ((6, 13.4), (8, 11.6), (10, 13.4))))]),
    "lightning": ("Raio", "Lightning", "Magias de Raio.", "Lightning spells.", "lightning", lambda d, c, l, w: BOLT(c, w)),
    "void": ("Vazio", "Void", "Magias de Vazio.", "Void spells.", "void", lambda d, c, l, w: [
        disc(c, 8, 8, 6), disc(d, 8, 8, 4.4), disc("#0c0418", 8, 8, 3), arc(l, 1.2, 8, 8, 5.6, 200, 320), disc(w, 12.6, 4, 0.8)]),
    "slash": ("Corte", "Slashing", "Espadas, katanas, machados e foices.", "Swords, katanas, axes and scythes.", "steel", lambda d, c, l, w: [
        poly(c, (13.6, 1.6), (14.4, 2.4), (6.4, 11), (5, 9.6)), line(w, 0.7, (13.4, 2.2), (5.8, 9.8)), line("#96661a", 1.4, (3.2, 8.4), (7.4, 12.6)), line("#7a5230", 1.6, (4.6, 11.4), (2, 14))]),
    "pierce": ("Perfuração", "Piercing", "Lanças, adagas, floretes, tridentes e flechas.", "Spears, daggers, rapiers, tridents and arrows.", "steel", lambda d, c, l, w: [
        line("#7a5230", 1.3, (2, 14), (10, 6)), poly(c, (14.6, 1.4), (12.6, 7.4), (8.6, 3.4)), line(w, 0.7, (13.8, 2.2), (10.4, 5.6)), line("#c83a32", 1.2, (3, 11), (2, 14), (5, 13))]),
    "crush": ("Impacto", "Crushing", "Martelos, maças e porretes.", "Hammers, maces and clubs.", "steel", lambda d, c, l, w: [
        line("#7a5230", 1.7, (3, 14), (9, 7)), poly(c, (5.6, 4.4), (9.2, 1), (14.8, 6.8), (11.2, 10.4)), poly(d, (7, 5.8), (5.6, 4.4), (4.8, 5.4), (10.4, 11.2), (11.2, 10.4)), line(w, 0.8, (9.2, 2), (13.6, 6.6))]),
}

TEXTS = {
    "item.minesla.bestiary": ("Bestiário", "Bestiary"),
    "item.minesla.bestiary.desc": ("Escreve-se sozinho conforme você vence criaturas.", "Writes itself as you defeat creatures."),
    "bestiary.minesla.chapter.overworld": ("Mundo comum", "Overworld"),
    "bestiary.minesla.chapter.beyond": ("Nether e End", "Nether and End"),
    "bestiary.minesla.chapter.nevaria": ("Nevária", "Nevária"), "bestiary.minesla.chapter.trovalia": ("Trovália", "Trovália"),
    "bestiary.minesla.chapter.solaria": ("Solária", "Solária"), "bestiary.minesla.chapter.umbralia": ("Umbrália", "Umbrália"),
    "bestiary.minesla.chapter.cindaria": ("Cindária", "Cindária"), "bestiary.minesla.chapter.estelaria": ("Estelária", "Estelária"),
    "bestiary.minesla.chapter.dungeons": ("Dungeons", "Dungeons"), "bestiary.minesla.chapter.bosses": ("Bosses", "Bosses"),
    "gui.minesla.bestiary.chapter_bonus": ("Complete todas as páginas: +%s%% em todos os status, menos Defesa.", "Complete every page: +%s%% to all stats except Defense."),
    "gui.minesla.bestiary.chapter_done": ("Completo: +%s%% em todos os status, menos Defesa.", "Complete: +%s%% to all stats except Defense."),
    "gui.minesla.bestiary.unknown": ("Página em branco. Vença esta criatura uma vez para começar a escrever.", "A blank page. Defeat this creature once to start writing."),
    "gui.minesla.bestiary.vitals": ("Vida %s, ataque %s", "Health %s, attack %s"), "gui.minesla.bestiary.health": ("Vida %s", "Health %s"),
    "gui.minesla.bestiary.weaknesses": ("Fraquezas", "Weaknesses"), "gui.minesla.bestiary.drops": ("Drops", "Drops"),
    "gui.minesla.bestiary.weakness_bonus": ("+%s%% de dano nesta criatura", "+%s%% damage to this creature"),
    "gui.minesla.bestiary.locked": ("faltam %s abates", "%s more kills"),
    "gui.minesla.bestiary.reopen": ("Abra o livro de novo para ver.", "Reopen the book to see."),
    "gui.minesla.bestiary.no_drops": ("Nada além do que carrega.", "Nothing beyond what it carries."),
    "gui.minesla.bestiary.drop": ("Quantidade: %s. Chance: %s%%", "Amount: %s. Chance: %s%%"),
    "gui.minesla.bestiary.bonus": ("Página completa: +%1$s%% de dano e de XP nela", "Page complete: +%1$s%% damage and XP on it"),
    "message.minesla.bestiary.met": ("Bestiário: %s registrado", "Bestiary: %s recorded"),
    "message.minesla.bestiary.weaknesses": ("Bestiário: fraquezas de %s descobertas", "Bestiary: %s weaknesses discovered"),
    "message.minesla.bestiary.drops": ("Bestiário: drops de %s descobertos", "Bestiary: %s drops discovered"),
    "message.minesla.bestiary.complete": ("Bestiário: página de %s completa! +%s%% de dano e de XP contra essa criatura.", "Bestiary: %s page complete! +%s%% damage and XP against it."),
    "message.minesla.bestiary.chapter": ("Capítulo %s completo! +%s%% em todos os status, menos Defesa.", "%s chapter complete! +%s%% to all stats except Defense."),
}


def full(name):
    return name if ":" in name else MOD + name


def exists(kind, name):
    """Conteúdo de um branch que ainda não foi juntado fica de fora: uma tag com um item que não existe para de funcionar inteira."""
    return not name.startswith(MOD) or f"{kind}.{name.replace(':', '.')}" in NAMES


def texts():
    text = dict(TEXTS)
    for name, (pt, en, desc_pt, desc_en, *_) in WEAKNESSES.items():
        text[f"bestiary.minesla.weakness.{name}"] = (pt, en)
        text[f"bestiary.minesla.weakness.{name}.desc"] = (desc_pt, desc_en)
    for pages in PAGES.values():
        for name, (_, _, pt, en) in pages.items():
            if not exists("entity", full(name)):
                continue
            text[f"entity.{full(name).replace(':', '.')}.bestiary"] = (pt, en)
    return text


def write(data, path):
    path = DATA / path
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def book(d, c, l, w):
    return [poly("#3a1c2c", (2, 2.4), (12.4, 1), (14, 2), (14, 13), (12.6, 15), (3.6, 15), (2, 13.6)), poly("#6a2c3c", (3.2, 2.6), (12, 1.6), (12, 12.4), (3.2, 13)),
            poly("#e8d8a8", (3.4, 13), (13.2, 12.4), (13.2, 14), (3.8, 14.2)), line("#4a1c2a", 1.2, (3.4, 2.8), (3.4, 13)),
            # Um olho com pupila de fera na capa.
            disc("#e8b838", 8, 7, 3.4, 2.4), disc("#fff0a0", 8, 7, 2.2, 1.5), poly("#1c0c14", (8, 4.6), (8.8, 7), (8, 9.4), (7.2, 7)),
            line("#e8b838", 0.8, (5, 3.4), (5.8, 4.4)), line("#e8b838", 0.8, (11, 3), (10.2, 4)), line("#e8b838", 0.8, (5.4, 11), (6, 10)), line("#e8b838", 0.8, (10.8, 10.8), (10, 9.8))]


if __name__ == "__main__":
    write({"values": {full(name): {"chapter": chapter, "kills": kills, "weaknesses": weak.split(), **({"extra": EXTRA[name]} if name in EXTRA else {})}
                      for chapter, pages in PAGES.items() for name, (kills, weak, *_) in pages.items() if exists("entity", full(name))}}, "minesla/data_maps/entity_type/bestiary.json")
    for strike, items in STRIKES.items():
        write({"values": [item for item in items if exists("item", item)]}, f"minesla/tags/item/strike/{strike}.json")
    for name, (*_, palette, recipe) in WEAKNESSES.items():
        save_image(render(palette, recipe, background=False), f"textures/gui/bestiary/{name}.png")
    save_image(render("steel", book, background=False), "textures/item/bestiary.png")
    (ASSETS / "models/item/bestiary.json").write_text(json.dumps({"parent": "minecraft:item/generated", "textures": {"layer0": "minesla:item/bestiary"}}, indent=2) + "\n")
    write({"type": MC + "crafting_shapeless", "category": "misc", "ingredients": [{"item": MC + "book"}, {"item": MC + "bone"}, {"item": MC + "rotten_flesh"}],
           "result": {"id": MOD + "bestiary", "count": 1}}, "minesla/recipe/bestiary.json")
    write({"parent": MC + "recipes/root", "criteria": {"has": {"trigger": MC + "inventory_changed", "conditions": {"items": [{"items": MC + "book"}]}},
                                                     "known": {"trigger": MC + "recipe_unlocked", "conditions": {"recipe": MOD + "bestiary"}}},
           "requirements": [["known", "has"]], "rewards": {"recipes": [MOD + "bestiary"]}}, "minesla/advancement/recipes/utility/bestiary.json")
    for index, language in enumerate(("pt_br", "en_us")):
        path = ASSETS / f"lang/{language}.json"
        values = json.loads(path.read_text(encoding="utf-8"))
        values.update({key: value[index] for key, value in texts().items()})
        path.write_text(json.dumps(values, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
