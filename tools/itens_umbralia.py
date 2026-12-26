"""As armas e as comidas de Umbrália. Quem grava os arquivos é ``gerar_itens.py``."""
from conteudo import BY_ID, LEATHER, SILVER, UMBRALIA, WOOD
from gerar_itens import C, bowl
from modelagem import Material, Model, ramp

SOUP = Material("mushroom_soup", ramp("#6a4a5c", "#8c6878", "#b08c98", "#d0b0b6", "#ecd6d6"), "bone")
CAP = Material("soup_cap", ramp("#5a1430", "#841e44", "#b0305a", "#d85478", "#f490a4"), "bone")
CAP_VIOLET = Material("soup_cap_violet", ramp("#321450", "#4e2478", "#7038a2", "#9658c8", "#c08ae6"), "bone")
STALK = Material("soup_stalk", ramp("#9a8c84", "#bcaea2", "#d8ccbe", "#ece4d8", "#fffaf2"), "bone")
JELLY = Material("jelly", ramp("#4a1470", "#7426a8", "#a044d8", "#c878f4", "#f0c0ff"), "crystal")
PLATE = Material("plate", ramp("#6c6078", "#8e8298", "#b2a8ba", "#d6ceda", "#f6f0f8"), "bone")
WINE = Material("wine", ramp("#2c0828", "#4c0f42", "#74205e", "#a03c80", "#d070a8"), "crystal")
GLASS = Material("wine_glass", ramp("#241c3a", "#382c56", "#524478", "#74669c", "#a89cc8"), "crystal")
LEAF = Material("berry_leaf", ramp("#20300f", "#304818", "#446424", "#5e8434", "#80a84c"), "cloth")


def umbral_scythe():
    """Cabo torto de madeira escura e uma lua minguante no lugar da lâmina, partida por um fio do Vazio."""
    m = Model()
    main, dark, glow, cloth = UMBRALIA.main, UMBRALIA.accent, UMBRALIA.glow, UMBRALIA.cloth
    m.center(C, -13, C, 1.5, 20, 1.5, dark).center(C + 0.5, 6.6, C, 1.5, 9, 1.5, dark).center(C, 15, C, 1.5, 7, 1.5, dark)
    m.center(C, -14.4, C, 2.4, 2, 2.4, main).center(C, -15.6, C, 1.4, 1.4, 1.4, glow, ("z", 45))
    m.center(C, -4, C, 2, 5, 2, cloth).center(C, 4, C, 2, 3, 2, cloth).center(C + 0.2, 6.6, C, 2.4, 1, 2.4, main).center(C + 0.2, 15, C, 2.4, 1, 2.4, main)
    m.center(C, 19, C, 3, 4, 2.4, main).center(C, 20, C, 1.9, 1.9, 3, glow, ("z", 45))
    # A lâmina sai do topo, sobe um pouco e cai em arco até quase voltar ao cabo.
    for x, y, long, tall, turn in ((-1, 20.4, 5, 5, -22.5), (-5, 20.6, 5.4, 4.8, 0), (-9.4, 18.6, 5.4, 4.2, 22.5), (-12.6, 14.8, 5.4, 3.2, 45)):
        origin = (C + x, y + tall / 2, C)
        turned = ("z", turn) if turn else None
        m.box((C + x - long, y, C - 0.45), (C + x + 0.8, y + tall, C + 0.45), main, turned, origin)
        m.box((C + x - long, y - 0.6, C - 0.16), (C + x + 0.8, y, C + 0.16), SILVER, turned, origin)
        m.box((C + x - long + 0.4, y + tall * 0.55, C - 0.7), (C + x + 0.4, y + tall * 0.55 + 0.7, C + 0.7), glow, turned, origin)
    m.center(C - 15.4, 8.6, C, 1.3, 4, 0.6, main, ("z", -22.5))
    # Esporões do outro lado e lascas soltas.
    m.box((C + 1.2, 20.4, C - 0.5), (C + 5, 22, C + 0.5), main, ("z", 22.5)).box((C + 1.2, 18.2, C - 0.4), (C + 3.6, 19.4, C + 0.4), main, ("z", -22.5))
    m.center(C - 4, 26.6, C, 1.3, 1.3, 0.7, glow, ("z", 45)).center(C - 8.6, 25.4, C, 1, 1, 0.6, main, ("z", 45))
    # Tira de pano presa ao topo.
    m.box((C + 0.8, 11, C - 0.2), (C + 2.2, 18.6, C + 0.2), cloth, ("z", 22.5))
    return m, 1.0


def nightfang():
    """Um dente comprido e curvo, preto na raiz e aceso na ponta, com um anel no pomo."""
    m = Model()
    main, dark, glow, cloth = UMBRALIA.main, UMBRALIA.accent, UMBRALIA.glow, UMBRALIA.cloth
    m.center(C, 0.6, C, 1.2, 3.6, 1.3, LEATHER)
    for y in (1.2, 2.6):
        m.center(C, y, C, 1.4, 0.5, 1.5, main)
    # Anel.
    m.center(C, -3, C, 3, 0.8, 0.9, main).center(C, -0.4, C, 3, 0.8, 0.9, main).mirror_x((C - 1.7, -2.6, C - 0.45), (C - 0.9, 0, C + 0.45), main)
    # Guarda em asas de morcego.
    m.center(C, 4, C, 2.6, 1.5, 1.9, main).center(C, 4.2, C, 1.2, 1.2, 2.4, glow, ("z", 45))
    m.mirror_x((C - 4, 4.2, C - 0.5), (C - 1, 5.4, C + 0.5), main, ("z", -22.5)).mirror_x((C - 4.4, 5, C - 0.35), (C - 3.4, 7.4, C + 0.35), dark)
    shift = 0.0
    for i, (wide, tall) in enumerate(((2.6, 3), (2.4, 2.8), (2, 2.6), (1.4, 2.4))):
        y = 5.4 + i * 2.4
        m.center(C + shift, y, C, wide, tall, 0.8, dark if i < 2 else main).center(C + shift - wide * 0.4, y, C, wide * 0.3, tall, 0.4, SILVER)
        m.center(C + shift + 0.2, y, C, wide * 0.26, tall, 1.1, glow)
        shift += 0.35 * (i + 1) * 0.6
    m.center(C + shift, 14.6, C, 0.9, 2.2, 0.5, glow, ("z", -22.5))
    return m, 0.85


def mushroom(m, x, y, z, size, cap):
    m.center(x, y, z, size * 0.4, 1.6, size * 0.4, STALK).center(x, y + 1.3, z, size, size * 0.4, size, cap)
    return m.center(x, y + 1.3 + size * 0.36, z, size * 0.6, size * 0.2, size * 0.6, cap)


def mushroom_soup():
    m = Model()
    m.center(C, 2, C, 7, 1.6, 7, WOOD).center(C, 3.4, C, 10, 2, 10, WOOD)
    bowl(m, WOOD, 5, 3.4, 6).center(C, 5, C, 10, 2.2, 10, SOUP)
    mushroom(m, 6, 6.6, 6.6, 4, CAP_VIOLET)
    mushroom(m, 10.4, 6.4, 9.8, 3.2, CAP)
    mushroom(m, 10.2, 6.2, 5.6, 2, CAP_VIOLET)
    m.center(5.8, 6.9, 10.4, 2.2, 0.8, 1, STALK, ("y", 22.5)).center(8, 7, 8.6, 0.8, 0.6, 0.8, LEAF)
    return m


def purple_jelly():
    """Pudim que treme em um pratinho, com frutas no topo."""
    m = Model()
    m.center(C, 2, C, 12, 1, 12, PLATE).center(C, 1.4, C, 7, 0.8, 7, PLATE).center(C, 2.8, C, 13, 0.7, 9, PLATE).center(C, 2.8, C, 9, 0.7, 13, PLATE)
    m.center(C, 3.4, C, 9, 3, 9, JELLY).center(C, 6.2, C, 7.6, 2.4, 7.6, JELLY).center(C, 8.4, C, 6, 1.6, 6, JELLY)
    for x, z in ((3.8, 5.8), (3.8, 10.2), (12.2, 5.8), (12.2, 10.2)):
        m.center(x, 3.4, z, 1, 3.6, 2, JELLY)
    red = BY_ID["sangrite"].main
    m.center(7.2, 9.8, 7.6, 1.8, 1.6, 1.8, red).center(9, 9.8, 8.8, 1.6, 1.4, 1.6, red, ("y", 45)).center(8.4, 10, 6.6, 2, 0.5, 1.2, LEAF, ("y", 22.5))
    return m


def berry_wine():
    """Garrafa bojuda de vidro escuro, com rolha, rótulo e um raminho de amoras."""
    m = Model()
    m.center(C, 1, C, 6.4, 1, 6.4, GLASS).center(C, 1.8, C, 7.4, 6, 7.4, GLASS).center(C, 7.6, C, 5.6, 1.6, 5.6, GLASS).center(C, 9, C, 3, 4, 3, GLASS)
    m.center(C, 2.6, C, 7.7, 3.6, 5, WINE).center(C, 2.6, C, 5, 3.6, 7.7, WINE).center(C, 12.6, C, 3.6, 0.9, 3.6, UMBRALIA.main).center(C, 13.2, C, 2.2, 1.8, 2.2, WOOD)
    m.box((5.6, 3, 4), (10.4, 6, 4.4), STALK).center(C, 3.8, 3.9, 1.5, 1.5, 0.4, UMBRALIA.main, ("z", 45))
    m.center(10.2, 9.4, 5.8, 1.4, 1.4, 1.4, WINE).center(9, 8.8, 5, 1.3, 1.3, 1.3, WINE).center(10.6, 8, 5.4, 1.2, 1.2, 1.2, WINE).center(9.4, 10.6, 5.8, 2.6, 0.5, 1.4, LEAF, ("z", 22.5))
    return m


# arma: altura em que ela é segurada
WEAPONS = {umbral_scythe: 0, nightfang: 2}
FOODS = (mushroom_soup, purple_jelly, berry_wine)
