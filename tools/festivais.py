"""Festivais: as seis comidas da festa, os seis enfeites que se ganham nos jogos e todos os textos. Usado pelos outros geradores."""
from modelagem import Material, Model, ramp
from moldes import CLEAR, CUTOUT, Design

C = 8
PLATE = Material("feast_plate", ramp("#8E8A84", "#B4B0A8", "#D6D2CA", "#EEEBE4", "#FFFFFF"), "bone")
POT = Material("feast_pot", ramp("#2A2C32", "#3C4048", "#565C66", "#747C88", "#98A2AE"))
CHEESE = Material("feast_cheese", ramp("#C88A20", "#E4AC3C", "#F6CC60", "#FFE48C", "#FFF4BC"), "cloth")
TOAST = Material("feast_toast", ramp("#6A3E1C", "#8E5A2C", "#B47A40", "#D29C5C", "#E8BE84"), "bone")
STICK = Material("feast_stick", ramp("#4A3018", "#6A4826", "#8C6436", "#AC844E"), "wood")
SNOW = Material("feast_snow", ramp("#B8CCE0", "#D2E2F0", "#E8F2FA", "#FFFFFF"), "bone")
ICING = Material("feast_icing", ramp("#D89C10", "#F4C020", "#FFDC50", "#FFF09C"), "crystal")
DOUGH = Material("feast_dough", ramp("#7A4418", "#A05E24", "#C47E38", "#E0A054", "#F2C480"), "bone")
SUN = Material("feast_sun", ramp("#C8641A", "#EC8C28", "#FFB440", "#FFD878", "#FFF0B8"), "cloth")
RED = Material("feast_red", ramp("#6A1018", "#941C22", "#BC2C2E", "#DC4A44", "#F27E70"), "bone")
CARAMEL = Material("feast_caramel", ramp("#2E1450", "#4A2478", "#6C3AA6", "#9460D2", "#C49AF4"), "crystal")
POISON = Material("feast_poison", ramp("#3C8A1C", "#5CB82C", "#8AE04C", "#C4FF8C"), "glow", glow=True)
CHOCOLATE = Material("feast_chocolate", ramp("#1E1010", "#321C18", "#4A2C24", "#644034", "#84594A"), "rock")
LAVA = Material("feast_lava", ramp("#D8440C", "#F87C1C", "#FFB83C", "#FFE88C"), "glow", glow=True)
GALAXY = Material("feast_galaxy", ramp("#241A5E", "#3C2E8E", "#5E4ABC", "#8E74E0", "#C4B0FF"), "crystal")
PINK = Material("feast_pink", ramp("#A83C8C", "#D05EB0", "#F08CD0", "#FFC0E8"), "cloth")
CUP = Material("feast_cup", ramp("#A8A0B8", "#C8C2D4", "#E4E0EC", "#FFFFFF"), "crystal")
STAR = Material("feast_star", ramp("#F0C040", "#FFE070", "#FFF4B0", "#FFFFE8"), "glow", glow=True)


# Comidas

def nevaria_feast():
    """Panela de queijo derretido, com pão espetado e queijo escorrendo."""
    m = Model()
    for x, z in ((4.4, 4.4), (11.6, 4.4), (4.4, 11.6), (11.6, 11.6)):
        m.center(x, 0, z, 1.4, 2.4, 1.4, POT)
    m.center(C, 2, C, 9, 1.4, 9, POT).center(C, 3, C, 11, 4.4, 11, POT).center(C, 7, C, 11.8, 1, 11.8, POT).center(C, 7.4, C, 9.8, 1, 9.8, CHEESE)
    m.box((3, 5, 2), (5.4, 8.2, 3), CHEESE).box((8.6, 3.6, 2), (10.4, 8.2, 3), CHEESE).box((13, 5.4, 7), (14, 8.2, 9.2), CHEESE)
    m.box((0.6, 5, 7.2), (2.6, 6.4, 8.8), POT).box((13.4, 4.2, 10), (15.4, 5.6, 11.6), POT)
    m.box((9.8, 7.6, 7.6), (10.5, 15.4, 8.3), STICK, ("z", -22.5)).center(8.2, 8, 7.9, 3, 2.6, 3, TOAST, ("y", 22.5))
    m.center(5.6, 8, 10, 2.4, 1.8, 2.4, TOAST, ("y", 45)).center(6, 8.2, 5.4, 1.6, 1, 1.6, SNOW)
    return m


def trovalia_feast():
    """Rosca com um raio de glacê por cima."""
    m = Model()
    m.center(C, 0, C, 15, 1, 15, PLATE)
    for x, z, w, d in ((C, 3, 9, 4), (C, 13, 9, 4), (3, C, 4, 9), (13, C, 4, 9)):
        m.center(x, 1, z, w, 4.4, d, DOUGH)
    for x, z in ((4.2, 4.2), (11.8, 4.2), (4.2, 11.8), (11.8, 11.8)):
        m.center(x, 1, z, 4, 4.2, 4, DOUGH, ("y", 45))
    for x, z, turn in ((3.4, 5.6, 22.5), (4.8, 3.2, 45), (8, 2.8, 0), (11.4, 3.6, -45), (13, 7, 0), (12, 11.8, 45), (8.6, 13, 0), (5, 12.2, -45), (3, 9.4, 0)):
        m.center(x, 5.2, z, 3.4, 0.9, 1.6, ICING, ("y", turn) if turn else None)
    for x, z in ((6, 3.8), (12.6, 9.4), (4, 11), (10.6, 12.2)):
        m.center(x, 5.4, z, 1, 1, 1, RED, ("y", 45))
    return m


def solaria_feast():
    """Bolo redondo com raios de massa folhada, como o sol nascendo."""
    m = Model()
    m.center(C, 0, C, 13, 1, 13, PLATE).center(C, 1, C, 9.6, 3, 9.6, SUN).center(C, 1, C, 9.6, 3, 9.6, SUN, ("y", 45)).center(C, 4, C, 7.6, 2.4, 7.6, SUN)
    m.center(C, 4, C, 7.6, 2.4, 7.6, SUN, ("y", 45)).center(C, 6.4, C, 5, 1.4, 5, CHEESE)
    for x, z, w, d in ((C, 1.4, 1.8, 3.4), (C, 14.6, 1.8, 3.4), (1.4, C, 3.4, 1.8), (14.6, C, 3.4, 1.8)):
        m.center(x, 1.2, z, w, 1.6, d, TOAST)
    for x, z, turn in ((3, 3, 45), (13, 3, -45), (3, 13, -45), (13, 13, 45)):
        m.center(x, 1.2, z, 1.8, 1.6, 3.4, TOAST, ("y", turn))
    for x, z in ((8, 5), (11, 8), (8, 11), (5, 8)):
        m.center(x, 6.2, z, 1.2, 1.2, 1.2, RED, ("y", 45))
    m.center(C, 7.6, C, 2, 1, 2, STAR, ("y", 45))
    return m


def umbralia_feast():
    """Maçã com calda roxa escorrendo e um brilho verde por baixo."""
    m = Model()
    m.center(C, 0, C, 9, 0.8, 9, PLATE).center(C, 1, C, 7, 7, 7, RED).center(C, 2, C, 8.6, 5, 8.6, RED)
    m.center(C, 5.4, C, 9.2, 2.6, 9.2, CARAMEL).center(C, 7.6, C, 7.4, 1.4, 7.4, CARAMEL)
    for x, z, low in ((4.4, 3.5, 2.6), (8, 3.5, 3.8), (11, 3.5, 1.8), (12.5, 6, 3), (12.5, 10, 2), (3.5, 9, 2.4), (6, 12.5, 3)):
        m.box((x - 0.9, low, z - 0.4), (x + 0.9, 6, z + 0.4), CARAMEL)
    for x, y, z in ((4.6, 8.6, 6), (10.6, 8.8, 9.6), (9.8, 8.8, 5.2)):
        m.center(x, y, z, 1.2, 0.9, 1.2, POISON, ("y", 45))
    m.center(C, 8.8, C, 1.1, 6.4, 1.1, STICK, ("z", 22.5)).center(10, 1.6, 3.4, 1.4, 1.4, 0.6, POISON)
    return m


def cindaria_feast():
    """Bolo de chocolate em forma de vulcão, com recheio de pimenta aceso."""
    m = Model()
    m.center(C, 0, C, 15, 1, 15, PLATE)
    for low, wide in ((1, 12.4), (3.4, 9.8), (5.8, 7.4), (8.2, 5.4)):
        m.center(C, low, C, wide, 2.6, wide, CHOCOLATE)
    m.center(C, 9.4, C, 3.6, 1.8, 3.6, LAVA)
    m.box((7, 6, 3.6), (9, 10.8, 5.6), LAVA).box((6.6, 3.6, 2.6), (8.4, 6.6, 3.4), LAVA).box((11.4, 5.6, 7.4), (12, 10.8, 9), LAVA).box((3.4, 1.2, 9), (4, 8, 10.4), LAVA)
    for x, y, z in ((6.4, 12, 7), (9.6, 13.2, 8.6), (7.8, 14.4, 9.8)):
        m.center(x, y, z, 1.2, 1.2, 1.2, LAVA, ("y", 45))
    return m


def estelaria_feast():
    """Taça de sorvete roxo e rosa em espiral, com uma estrela no topo."""
    m = Model()
    m.center(C, 0, C, 7, 1, 7, CUP).center(C, 1, C, 1.6, 2.4, 1.6, CUP).center(C, 3.2, C, 7, 1.4, 7, CUP).center(C, 4.4, C, 9.4, 3, 9.4, CUP)
    m.center(C, 7, C, 8.6, 2, 8.6, GALAXY, ("y", 22.5)).center(8.3, 9, 8.2, 6.6, 1.8, 6.6, PINK, ("y", 45)).center(7.8, 10.8, 7.9, 4.8, 1.6, 4.8, GALAXY, ("y", 22.5)).center(8.2, 12.4, 8.1, 2.8, 1.4, 2.8, PINK, ("y", 45))
    m.center(C, 13.6, C, 1, 2.8, 1, STAR).center(C, 14.5, C, 2.8, 1, 1, STAR)
    for x, y, z in ((4.8, 8.6, 5), (11.2, 8.4, 10), (10, 10.6, 5.6), (6, 10.4, 10.6)):
        m.center(x, y, z, 0.9, 0.9, 0.9, STAR, ("y", 45))
    m.box((11, 7, 9), (11.8, 15, 9.8), TOAST, ("z", -22.5))
    return m


FOODS = (nevaria_feast, trovalia_feast, solaria_feast, umbralia_feast, cindaria_feast, estelaria_feast)


# Enfeites: (nome, nome em inglês, desenho, som, luz)

def snow_globe():
    d = Design().mid(8, 0, 8, 9, 1.6, 9, "dark_oak_planks").mid(8, 1.6, 8, 7.6, 1.4, 7.6, "gold_block").mid(8, 3, 8, 7, 0.8, 7, "snow")
    d.mid(8, 3.6, 8, 0.8, 1.4, 0.8, "spruce_log").mid(8, 4.8, 8, 3.4, 1.4, 3.4, "spruce_leaves").mid(8, 6.2, 8, 2.4, 1.2, 2.4, "spruce_leaves").mid(8, 7.4, 8, 1.2, 1.2, 1.2, "snow")
    for x, y, z in ((5.6, 6, 6), (10.2, 8, 9), (6.4, 9, 10), (9.6, 5.4, 5.6), (10.6, 6.4, 7)):
        d.mid(x, y, z, 0.5, 0.5, 0.5, "snow")
    d.mid(8, 3, 8, 8.4, 6.6, 8.4, "light_blue_stained_glass").mid(8, 9.6, 8, 6.4, 1.2, 6.4, "light_blue_stained_glass")
    d.render = CLEAR
    return d.hold((3.5, 0, 3.5, 12.5, 11, 12.5))


def thunder_vane():
    d = Design().mid(8, 0, 8, 7, 1.4, 7, "cut_copper").mid(8, 1.4, 8, 4, 1.2, 4, "copper_block").mid(8, 2.6, 8, 1, 10, 1, "oxidized_copper")
    d.mid(8, 5.4, 8, 10, 0.8, 0.8, "copper_block").mid(8, 5.4, 8, 0.8, 0.8, 10, "copper_block").mid(8, 8, 8, 1.8, 1.2, 1.8, "gold_block")
    # Flecha e raio.
    d.mid(8, 10, 8, 13, 0.8, 0.8, "gold_block").box(1, 9, 7.6, 2.4, 11.8, 8.4, "gold_block").box(13.6, 9.2, 7.5, 15.2, 11.6, 8.5, "copper_block")
    d.box(7.4, 13.4, 7.7, 10, 15.6, 8.3, "yellow_concrete").box(6.2, 11.8, 7.7, 9, 13.6, 8.3, "yellow_concrete").box(6.6, 10.6, 7.7, 8, 12, 8.3, "yellow_concrete")
    return d.hold((3, 0, 3, 13, 15.6, 13))


def sundial():
    d = Design().mid(8, 0, 8, 8, 1.6, 8, "cut_sandstone").mid(8, 1.6, 8, 4.4, 5.4, 4.4, "chiseled_sandstone").mid(8, 7, 8, 11, 1.4, 11, "cut_sandstone").mid(8, 7, 8, 11, 1.3, 11, "cut_sandstone", ("y", 45))
    d.mid(8, 8.4, 8, 9, 0.5, 9, "gold_block")
    for x, z in ((8, 4), (12, 8), (4, 8), (8, 12)):
        d.mid(x, 8.9, z, 0.9, 0.3, 0.9, "red_terracotta")
    d.box(7.6, 8.8, 5, 8.4, 10.6, 11, "gold_block").box(7.6, 10.6, 7, 8.4, 12.2, 11, "gold_block").box(7.6, 12.2, 9, 8.4, 13.8, 11, "gold_block")
    return d.hold((2.5, 0, 2.5, 13.5, 9, 13.5))


def firefly_jar():
    d = Design().mid(8, 0, 8, 8, 1, 8, "moss_block").mid(8, 9.4, 8, 6.4, 1.4, 6.4, "spruce_planks").mid(8, 10.8, 8, 5, 0.8, 5, "purple_wool")
    d.box(6, 1, 8, 10, 6, 8, {"all": "fern"}, fit=True, only=("north", "south")).box(8, 1, 6, 8, 6, 10, {"all": "fern"}, fit=True, only=("west", "east"))
    for x, y, z, texture in ((5.6, 6.4, 6.2, "verdant_froglight_side"), (10, 4, 9.6, "verdant_froglight_side"), (9.4, 7.8, 6, "pearlescent_froglight_side"), (6.2, 3.2, 10, "pearlescent_froglight_side"),
                             (7.6, 8, 9.8, "verdant_froglight_side")):
        d.mid(x, y, z, 0.8, 0.8, 0.8, texture, glow=True)
    d.mid(8, 0.4, 8, 8.8, 9, 8.8, "glass")
    d.render = CLEAR
    return d.hold((3.5, 0, 3.5, 12.5, 11.6, 12.5))


def little_volcano():
    d = Design().mid(8, 0, 8, 14, 1.2, 14, "polished_blackstone")
    for low, wide in ((1.2, 11.6), (3.4, 9), (5.6, 6.8), (7.8, 5)):
        d.mid(8, low, 8, wide, 2.2, wide, "blackstone")
    d.mid(8, 9.2, 8, 3.4, 1.2, 3.4, "magma", glow=True)
    d.box(7.2, 5.6, 4.2, 8.8, 10.2, 5.6, "magma", glow=True).box(6.4, 3.4, 3.2, 8, 5.8, 4.4, "magma", glow=True).box(5.8, 1.2, 1.9, 7.2, 3.6, 3, "magma", glow=True)
    d.box(10.6, 3.4, 7.4, 12.8, 7.8, 8.6, "magma", glow=True).box(3.4, 1.2, 9, 5, 5.6, 10.4, "magma", glow=True)
    d.flame(8, 11, 8)
    return d.hold((2.2, 0, 2.2, 13.8, 3.4, 13.8), (4.6, 3.4, 4.6, 11.4, 10, 11.4))


def armillary():
    d = Design().mid(8, 0, 8, 7, 1.2, 7, "quartz_block_side").mid(8, 1.2, 8, 2.4, 2.4, 2.4, "quartz_block_side").mid(8, 3.4, 8, 3.8, 0.8, 3.8, "gold_block")
    d.mid(8, 7.6, 8, 2.8, 2.8, 2.8, "amethyst_block", ("y", 45), glow=True)
    # Três anéis de ouro que se cruzam em volta da estrela.
    for turn in (None, ("y", 45)):
        origin = (8, 9, 8)
        d.box(3, 3.8, 7.6, 13, 4.6, 8.4, "gold_block", turn, origin).box(3, 13.4, 7.6, 13, 14.2, 8.4, "gold_block", turn, origin)
        d.box(2.8, 4, 7.6, 3.6, 14, 8.4, "gold_block", turn, origin).box(12.4, 4, 7.6, 13.2, 14, 8.4, "gold_block", turn, origin)
    d.box(2, 8.6, 2, 14, 9.4, 2.8, "gold_block").box(2, 8.6, 13.2, 14, 9.4, 14, "gold_block").box(2, 8.6, 2.8, 2.8, 9.4, 13.2, "gold_block").box(13.2, 8.6, 2.8, 14, 9.4, 13.2, "gold_block")
    for x, y, z in ((2.4, 9, 6), (13.6, 9, 11), (10, 13.8, 8), (5, 4.2, 8)):
        d.mid(x, y - 0.7, z, 1.4, 1.4, 1.4, "sea_lantern", glow=True)
    return d.hold((2, 0, 2, 14, 14.2, 14))


PRIZES = {
    "nevaria": ("Globo de Neve", "Snow Globe", snow_globe, "glass", 0), "trovalia": ("Catavento do Trovão", "Thunder Vane", thunder_vane, "metal", 0),
    "solaria": ("Relógio de Sol", "Sundial", sundial, "stone", 0), "umbralia": ("Pote de Vaga-lumes", "Firefly Jar", firefly_jar, "glass", 8),
    "cindaria": ("Vulcão em Miniatura", "Little Volcano", little_volcano, "stone", 10), "estelaria": ("Esfera das Estrelas", "Star Sphere", armillary, "metal", 7),
}


# Textos: reino → (comida, apresentação, regras, sobre a festa)

FEASTS = {
    "nevaria": (("Fondue do Inverno", "Winter Fondue"),
                ("Bem-vindo ao Festival da Neve! Hoje a rainha fecha os olhos, e quem ficar parado leva bola de neve.", "Welcome to the Snow Festival! Today the queen looks away, and whoever stands still gets a snowball."),
                ("Bonecos vão aparecer e sumir em volta de você. Acerte 8 com bolas de neve em 45 segundos. Eu dou as bolas.", "Snowmen will pop up and vanish around you. Hit 8 with snowballs in 45 seconds. I supply the snowballs."),
                ("Dançamos em volta do mastro para lembrar o inverno em que o sol demorou e ninguém ficou sozinho.", "We dance around the pole to remember the winter when the sun came late and nobody was left alone.")),
    "trovalia": (("Rosca Relâmpago", "Lightning Ring"),
                 ("Chegou ao Festival do Trovão! Aqui a gente mede força e, mais ainda, pontaria no tempo.", "You made it to the Thunder Festival! Here we measure strength and, even more, timing."),
                 ("A faísca sobe e desce pelo mastro. Bata no gongo quando ela passar da faixa dourada. São 5 acertos em 40 segundos, e ela fica mais rápida.", "The spark runs up and down the mast. Hit the gong when it is above the golden band. Land 5 in 40 seconds, and it speeds up."),
                 ("No primeiro festival, um raio caiu no mastro e assou todas as roscas de uma vez. Nunca mais fizemos de outro jeito.", "At the first festival, lightning struck the mast and baked every ring at once. We never did it any other way.")),
    "solaria": (("Bolo do Sol", "Sun Cake"),
                ("Viva o Festival do Sol! Areia no sapato, suco na mão e pernas prontas, porque hoje tem corrida.", "Long live the Sun Festival! Sand in your shoes, juice in hand and legs ready, because today we race."),
                ("Atravesse 14 argolas em volta da praça, na ordem, em 45 segundos. A próxima é sempre a mais acesa.", "Run through 14 rings around the square, in order, in 45 seconds. The next one is always the brightest."),
                ("É o dia em que o deserto descansa. O sol trabalha o ano inteiro, então hoje ele é o convidado.", "It is the day the desert rests. The sun works all year, so today it is the guest.")),
    "umbralia": (("Maçã Enfeitiçada", "Bewitched Apple"),
                 ("Ssh! O Festival das Luzes começa quando a gente fala baixo. Elas são tímidas.", "Shh! The Festival of Lights starts when we speak softly. They are shy."),
                 ("Apanhe 12 vaga-lumes em 45 segundos. Chegue perto ou toque neles. Eles fogem de quem corre em linha reta.", "Catch 12 fireflies in 45 seconds. Get close or touch them. They flee from whoever runs straight at them."),
                 ("Cada vaga-lume leva um recado para quem já se foi. Depois a gente solta todos, claro.", "Each firefly carries a message to someone who is gone. We set them all free afterwards, of course.")),
    "cindaria": (("Bolo Vulcão", "Volcano Cake"),
                 ("Festival da Brasa! Quem nasceu aqui dança no meio do fogo. Quem é de fora, tenta.", "The Ember Festival! Those born here dance amid the fire. Outsiders may try."),
                 ("Fique no círculo por 30 segundos enquanto as brasas caem. Elas avisam no chão. Se 3 tocarem em você, ou se você sair, acabou.", "Stay in the circle for 30 seconds while embers fall. The ground warns you. If 3 touch you, or you step out, it is over."),
                 ("A rainha acende a primeira fogueira, e cada família leva uma brasa para casa.", "The queen lights the first fire, and every family takes an ember home.")),
    "estelaria": (("Taça da Galáxia", "Galaxy Sundae"),
                  ("Bem-vindo à Noite das Estrelas. Aqui ela dura o dia todo.", "Welcome to the Night of Stars. Here it lasts all day."),
                  ("As cinco estrelas acendem em uma ordem. Toque nelas na mesma ordem. São 4 rodadas, cada uma com uma estrela a mais, e um erro termina o jogo.", "The five stars light up in an order. Touch them in the same order. There are 4 rounds, each one star longer, and one mistake ends the game."),
                  ("Lembramos de cor as constelações que o dragão apagou. Enquanto alguém lembrar, elas ainda estão lá.", "We know by heart the constellations the dragon put out. As long as someone remembers, they are still there.")),
}

TEXT = {
    "news.minesla.festival": ("Hoje é dia de festa em %1$s! Comidas, música, jogos e preços menores na capital.", "Today is a feast day in %1$s! Food, music, games and lower prices in the capital."),
    "message.minesla.arrival": ("Abrindo caminho até lá…", "Clearing the way there…"),
    "message.minesla.festival": ("Hoje é dia de festival em %s! A praça central da capital está em festa.", "Today is festival day in %s! The capital's central square is celebrating."),
    "marker.minesla.festival": ("Próximo festival: %1$s, em %2$s dias", "Next festival: %1$s, in %2$s days"), "marker.minesla.festival.today": ("Festival de hoje: %1$s", "Today's festival: %1$s"),
    "entity.minesla.token": ("Peça do festival", "Festival piece"),
    "border.minesla.duty.host": ("Mestre da festa de %s", "Master of the feast of %s"), "border.minesla.duty.chef": ("Barraca de %s", "Stall of %s"),
    "border.minesla.duty.musician": ("Músico de %s", "Musician of %s"), "border.minesla.duty.reveler": ("Morador de %s em festa", "Reveler of %s"),
    "border.minesla.role.host": ("Festival de %s", "Festival of %s"), "border.minesla.role.chef": ("Barraca do festival", "Festival stall"),
    "festival.minesla.ask.play": ("Quero jogar!", "I want to play!"), "festival.minesla.ask.again": ("Jogar de novo, por diversão", "Play again, for fun"),
    "festival.minesla.ask.rules": ("Como é o jogo?", "How does the game work?"), "festival.minesla.ask.feast": ("O que vocês comemoram?", "What are you celebrating?"),
    "festival.minesla.busy": ("Já tem gente jogando. Espere só um pouco.", "Someone is already playing. Just wait a little."),
    "festival.minesla.score": ("%1$s de %2$s | %3$s s", "%1$s of %2$s | %3$s s"),
    "festival.minesla.outside": ("Volte para o círculo!", "Get back in the circle!"), "festival.minesla.burned": ("Uma brasa tocou em você: %1$s de %2$s", "An ember touched you: %1$s of %2$s"),
    "festival.minesla.stars.turn": ("Sua vez: repita as %s estrelas", "Your turn: repeat the %s stars"),
    "festival.minesla.lost": ("Não foi desta vez. Fale com o mestre da festa e tente de novo.", "Not this time. Talk to the master of the feast and try again."),
    "festival.minesla.left": ("Você saiu do jogo.", "You left the game."), "festival.minesla.again": ("Ganhou outra vez! O prêmio é um por festival.", "You won again! There is one prize per festival."),
    "festival.minesla.won": ("Você ganhou! Prêmio: %1$s e %2$s Coroas", "You won! Prize: %1$s and %2$s Crowns"),
    "festival.minesla.stall.0": ("Só fazemos este prato hoje. Amanhã, nem implorando.", "We only make this dish today. Tomorrow, not even if you beg."),
    "festival.minesla.stall.1": ("Alguma coisa para molhar a garganta antes de dançar?", "Something to wet your throat before dancing?"),
    "festival.minesla.stall.2": ("Fogos, bandeirinhas e bolo. O que mais falta em uma festa?", "Fireworks, bunting and cake. What else does a party need?"),
    "festival.minesla.stall.3": ("O de sempre, só que com música. Fica até mais gostoso.", "The usual, only with music. It even tastes better."),
    "festival.minesla.cheer.0": ("Entra na roda!", "Join the circle!"), "festival.minesla.cheer.1": ("Hoje ninguém fala de trabalho!", "Nobody talks about work today!"),
    "festival.minesla.cheer.2": ("Já provou o prato da festa?", "Have you tried the feast dish?"), "festival.minesla.cheer.3": ("Meu pé está doendo, e eu não vou parar!", "My feet hurt, and I am not stopping!"),
    "festival.minesla.cheer.4": ("O mestre da festa está chamando gente para o jogo!", "The master of the feast is calling people to the game!"),
    "festival.minesla.cheer.5": ("Só daqui a muitos dias tem outra aqui!", "It will be many days before there is another one here!"),
}


def texts():
    every = dict(TEXT)
    for country, (food, hello, rules, story) in FEASTS.items():
        every |= {f"item.minesla.{country}_feast": food, f"festival.minesla.host.{country}": hello, f"festival.minesla.rules.{country}": rules, f"festival.minesla.feast.{country}": story}
    return every
