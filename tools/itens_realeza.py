"""Os presentes dos reis: uma arma única no fim da história de cada país. Usado por ``gerar_itens.py`` e ``gerar_dados.py``."""
from conteudo import BY_ID, DARK, ESTELARIA, GOLD, LEATHER, NEVARIA, SILVER, SOLARIA, TROVALIA, UMBRALIA, WOOD
from modelagem import Model

C = 8


def winter_oath():
    """Espadão de Nevária: lâmina larga de prata com um veio de gelo aceso e a guarda em forma de coroa."""
    m = Model()
    m.center(C, -4, C, 1.5, 9, 1.5, NEVARIA.cloth).center(C, -5.8, C, 2.6, 2, 2.6, GOLD).center(C, -6.8, C, 1.3, 1.3, 1.3, NEVARIA.glow, ("y", 45))
    m.center(C, 4.6, C, 9, 1.4, 2.6, GOLD).center(C, 4.4, C, 3.4, 2.4, 3, NEVARIA.accent)
    for x in (-4.2, -2.1, 2.1, 4.2):
        m.center(C + x, 5.8, C, 0.9, 1.6 + abs(x) * 0.3, 1.4, GOLD)
    m.center(C, 6, C, 4.4, 15, 1, SILVER).center(C, 6, C, 3.2, 15.2, 1.4, NEVARIA.main).center(C, 7, C, 1, 14, 1.7, NEVARIA.glow)
    m.center(C, 21, C, 3.4, 3, 1, SILVER).center(C, 21, C, 1.6, 4.6, 1.2, NEVARIA.main).center(C, 24, C, 1.4, 2.4, 0.9, SILVER)
    for side in (-1, 1):
        m.box((C + side * 2.2 - 0.6, 9, C - 0.4), (C + side * 2.2 + 0.6, 12, C + 0.4), NEVARIA.glow, ("z", 22.5 * side))
        m.box((C + side * 2.1 - 0.5, 15, C - 0.4), (C + side * 2.1 + 0.5, 17.4, C + 0.4), NEVARIA.glow, ("z", 22.5 * side))
    return m, 1.1


def bastion_hammer():
    """Martelo feito do braço do Protótipo: bloco de cobre com bobinas, engrenagem e uma válvula que solta faíscas."""
    m = Model()
    m.center(C, -12, C, 1.5, 28, 1.5, WOOD).center(C, -13.4, C, 2.4, 2, 2.4, TROVALIA.accent).center(C, -5, C, 2, 6, 2, TROVALIA.cloth)
    m.center(C, 10, C, 3, 2, 3, TROVALIA.accent).center(C, 14, C, 5.6, 7.4, 6, TROVALIA.main).box((C - 8, 13, C - 3.6), (C - 3, 22.4, C + 3.6), TROVALIA.main)
    m.box((C + 3, 13, C - 3.6), (C + 8, 22.4, C + 3.6), TROVALIA.main).box((C - 9, 12.4, C - 4.2), (C - 7.4, 23, C + 4.2), TROVALIA.accent).box((C + 7.4, 12.4, C - 4.2), (C + 9, 23, C + 4.2), TROVALIA.accent)
    for x in (-5.6, 4.4):
        m.box((C + x, 12.6, C - 4), (C + x + 1.2, 22.8, C + 4), TROVALIA.glow)
    m.center(C, 16, C, 2.6, 3.4, 7, TROVALIA.glow).center(C, 21.4, C, 2.2, 2.4, 2.2, TROVALIA.accent).center(C, 23.6, C, 1, 2.6, 1, TROVALIA.glow)
    for turn in (0, 45):
        m.center(C, 15, C - 3.4, 4.6, 4.6, 0.8, SILVER, ("z", turn))
    return m, 1.15


def noon_saber():
    """Sabre de Solária: lâmina curva de ouro com o fio em brasa e um sol na guarda."""
    m = Model()
    m.center(C, 0, C, 1.4, 5, 1.4, SOLARIA.accent).center(C, -1.6, C, 2.2, 1.8, 2.2, GOLD).box((C + 0.4, -2.6, C - 0.3), (C + 1, -1, C + 0.3), SOLARIA.accent, ("z", 22.5))
    m.center(C, 4.6, C, 7, 1.2, 2.2, GOLD)
    for turn in (0, 45, 22.5, -22.5):
        m.center(C, 3.6, C, 3.2, 3.2, 1.8, SOLARIA.glow if turn == 0 else GOLD, ("z", turn))
    # A curva: pedaços cada vez mais para o lado.
    for i in range(7):
        x, y = C + i * i * 0.11, 5.6 + i * 2.5
        width = 2.7 - i * 0.18
        m.center(x, y, C, width, 3, 0.9, SOLARIA.main, ("z", -22.5 if i > 4 else 0)).center(x - width / 2 + 0.1, y, C, 0.7, 3, 0.6, SOLARIA.glow, ("z", -22.5 if i > 4 else 0))
    m.center(C + 5, 22.6, C, 1, 2.6, 0.6, SOLARIA.glow, ("z", -22.5))
    return m, 1.0


def last_secret():
    """Adaga de Umbrália: um olho fechado na guarda e a lâmina negra com runas roxas."""
    m = Model()
    m.center(C, 0.6, C, 1.3, 4.6, 1.3, LEATHER).center(C, -0.8, C, 2, 1.6, 2, UMBRALIA.main).center(C, -1.8, C, 1, 1.2, 1, UMBRALIA.glow, ("y", 45))
    m.center(C, 5, C, 5.6, 1.3, 1.8, UMBRALIA.main).center(C, 4.6, C, 2.4, 2.2, 2.3, UMBRALIA.accent).center(C, 5.2, C, 1.7, 0.6, 2.6, UMBRALIA.glow)
    for side in (-1, 1):
        m.box((C + side * 3 - 0.5, 5, C - 0.5), (C + side * 3 + 0.5, 8, C + 0.5), UMBRALIA.main, ("z", -22.5 * side))
    m.center(C, 6.2, C, 2, 6.4, 0.8, UMBRALIA.accent).center(C, 12.4, C, 1.5, 3, 0.7, UMBRALIA.accent).center(C, 15.2, C, 0.8, 2, 0.5, UMBRALIA.main)
    for i, y in enumerate((7, 9.2, 11.4)):
        m.center(C, y, C, 0.9 - i * 0.12, 1.2, 1.1, UMBRALIA.glow, ("z", 45 if i % 2 else 0))
    return m, 0.9


def masterpiece():
    """A obra-prima da Rainha Rubra: montante de pedra negra rachada, com a brasa aparecendo pelo meio da lâmina e a bigorna na guarda."""
    fire = BY_ID["infernite"]
    m = Model()
    m.center(C, -5, C, 1.6, 10, 1.6, LEATHER).center(C, -7, C, 2.8, 2.2, 2.8, GOLD).center(C, -5.6, C, 2, 0.8, 2, fire.glow)
    # A guarda é uma bigorna deitada, com o bico para um lado.
    m.center(C, 4.4, C, 8, 2, 3.4, DARK).box((C - 7.4, 5, C - 1), (C - 4, 6.2, C + 1), DARK).center(C, 6.2, C, 10, 1, 3.8, GOLD)
    for i, (x, width) in enumerate(((-0.3, 5), (0.3, 5.2), (-0.2, 4.9), (0.2, 4.6), (0, 4.1))):
        y = 7 + i * 3.4
        m.center(C + x, y, C, width, 3.1, 1.3, DARK).center(C + x, y + 2.9, C, width - 1, 0.8, 1, fire.glow)
        m.center(C + x, y + 0.4, C, 1.1, 2.4, 1.7, fire.glow, ("z", 22.5 if i % 2 else -22.5))
    m.center(C, 24, C, 2.8, 2.4, 1.1, DARK).center(C, 26.2, C, 1.4, 1.8, 0.9, fire.glow)
    return m, 1.1


def unasked():
    """A resposta do Rei Orin: lâmina partida em cacos de cristal que não se tocam, ligados só por luz."""
    m = Model()
    m.center(C, -3.6, C, 1.3, 8, 1.3, ESTELARIA.accent).center(C, -5.4, C, 2, 2, 2, ESTELARIA.main).center(C, -6.4, C, 1.2, 1.2, 1.2, ESTELARIA.glow, ("y", 45))
    for turn in (0, 45):
        m.center(C, 3.4, C, 4.4, 4.4, 1.2, ESTELARIA.main if turn else ESTELARIA.accent, ("z", turn))
    m.center(C, 4.6, C, 1.8, 1.8, 2, ESTELARIA.glow, ("z", 45))
    for side in (-1, 1):
        m.box((C + side * 3.6 - 0.5, 4, C - 0.5), (C + side * 3.6 + 0.5, 8.4, C + 0.5), ESTELARIA.main, ("z", -22.5 * side))
    m.center(C, 7, C, 0.6, 17, 0.6, ESTELARIA.glow)
    for i, (x, turn) in enumerate(((0.4, 0), (-0.5, 22.5), (0.5, -22.5), (-0.3, 0), (0.2, 22.5))):
        m.center(C + x, 8 + i * 3.5, C, 2.6 - i * 0.25, 2.5, 1, ESTELARIA.main if i % 2 else ESTELARIA.accent, ("z", turn))
    m.center(C, 25.4, C, 1.2, 2.2, 0.8, ESTELARIA.main, ("z", 45))
    return m, 1.0


WEAPONS = {"masterpiece": (masterpiece, 0), "unasked": (unasked, 1), "winter_oath": (winter_oath, 0), "bastion_hammer": (bastion_hammer, 0), "noon_saber": (noon_saber, 2), "last_secret": (last_secret, 2)}
SKILLS = {"masterpiece": "sword_wave", "unasked": "blade_rush", "winter_oath": "sword_wave", "bastion_hammer": "quake", "noon_saber": "blade_rush", "last_secret": "backstab"}
ONE_HANDED = ("unasked", "noon_saber", "last_secret")
TEXTS = {
    "masterpiece": ("Obra-Prima da Rainha", "\"Não agradeça. Use.\"", "The Queen's Masterpiece", "\"Don't thank me. Use it.\""),
    "unasked": ("Resposta sem Pergunta", "Combina com quem não pergunta.", "The Unasked Answer", "It suits those who do not ask."),
    "winter_oath": ("Juramento do Inverno", "\"Ninguém fica do lado de fora no frio.\"", "Winter Oath", "\"No one is left out in the cold.\""),
    "bastion_hammer": ("Martelo do Bastião", "Se não fizer barulho, bata de novo.", "Bastião's Hammer", "If it makes no noise, hit again."),
    "noon_saber": ("Sabre do Meio-Dia", "O pior negócio que um rei já fez.", "Noon Saber", "The worst deal a king ever made."),
    "last_secret": ("Último Segredo", "Ela nunca soube o nome de ninguém.", "Last Secret", "She never knew anyone's name."),
}
