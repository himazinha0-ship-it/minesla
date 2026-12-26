"""A guarda de Umbrália: couro escuro, placas de metal roxo e capuz. Quem grava os arquivos é ``gerar_armaduras.py``."""
from conteudo import UMBRALIA
from gerar_armaduras import ARMS, BODY, BOOTS, HEAD, LEGS, both, pair
from modelagem import Material, Model, ramp

HIDE = Material("umbralia_hide", ramp("#120c14", "#201622", "#322434", "#48364a", "#645068"), "leather")


def umbralia_guard():
    m = Model()
    metal, dark, glow, cloth = UMBRALIA.main, UMBRALIA.accent, UMBRALIA.glow, UMBRALIA.cloth
    # Capuz fundo, com a ponta caída para trás, e meia máscara de metal.
    m.box((-4.8, 31, -5.2), (4.8, 33.2, 4.8), cloth, bone=HEAD).box((-4.8, 24, 3.6), (4.8, 31, 5), cloth, bone=HEAD)
    pair(m, (-5.1, 23.8, -4.8), (-4.1, 31.4, 4), cloth)
    m.box((-5.2, 30.4, -6), (5.2, 32.4, -4.8), cloth, bone=HEAD).box((-1, 32.4, -6.2), (1, 33.8, 3), cloth, bone=HEAD)
    m.box((-3.2, 30.4, 3.4), (3.2, 34, 7), cloth, ("x", 22.5), bone=HEAD).box((-1.8, 28.4, 6), (1.8, 32, 8.6), cloth, ("x", 45), bone=HEAD)
    m.box((-4.3, 24, -4.9), (4.3, 27, -4.2), metal, bone=HEAD).box((-0.8, 24.4, -5.5), (0.8, 27.8, -4.7), metal, bone=HEAD)
    pair(m, (-5.4, 28.6, -5.4), (-4.2, 30.8, -3.2), metal)
    m.box((-0.8, 30.7, -6.5), (0.8, 32.3, -5.8), glow, ("z", 45), bone=HEAD)
    # Casaco de couro cruzado por correias, gola alta e uma meia-lua no peito.
    m.box((-4.7, 12, -2.8), (4.7, 24.2, 2.8), HIDE, bone=BODY).box((-5, 18.4, -3.4), (5, 23.6, 3.2), metal, bone=BODY)
    m.box((-3.4, 12.6, -3.2), (3.4, 18.6, -2.6), dark, bone=BODY)
    for y in (13.6, 15.6, 17.4):
        m.box((-3.8, y, -3.5), (3.8, y + 0.7, -3), HIDE, bone=BODY)
    m.box((-0.9, 21.6, -4), (1.8, 22.4, -3.2), glow, ("z", 22.5), bone=BODY).box((-1.8, 19.6, -4), (-1, 22, -3.2), glow, bone=BODY).box((-0.9, 19, -4), (1.8, 19.8, -3.2), glow, ("z", -22.5), bone=BODY)
    m.box((-5.4, 22.6, -3.8), (5.4, 25.4, 4), cloth, bone=BODY).box((-4.9, 12.4, -3.4), (4.9, 14, 3.4), HIDE, bone=BODY).box((-1, 12.2, -3.9), (1, 14.2, -3.2), metal, bone=BODY)
    # Capa curta, aberta no meio.
    pair(m, (-5, 6, 3), (-0.3, 24, 3.7), cloth, bone=BODY)
    pair(m, (-5.1, 5.4, 2.9), (-0.2, 6.6, 3.9), metal, bone=BODY)
    # Ombreiras em lâminas, manga de couro e braçadeiras.
    both(m, (-9.6, 23.4, -3), (-3.8, 25.4, 3), metal, ARMS)
    both(m, (-10.2, 21.6, -2.6), (-6, 23.6, 2.6), metal, ARMS, ("z", 22.5))
    both(m, (-10.8, 24.4, -0.8), (-8.8, 27.4, 0.8), metal, ARMS, ("z", 22.5))
    both(m, (-8.5, 16.6, -2.5), (-3.6, 23.4, 2.5), HIDE, ARMS)
    both(m, (-8.8, 11.8, -2.8), (-3.5, 16.8, 2.8), dark, ARMS)
    both(m, (-9.2, 12.6, -1.8), (-8.4, 16.4, 1.8), metal, ARMS)
    both(m, (-9.4, 14, -0.6), (-9, 15.2, 0.6), glow, ARMS)
    # Saia do casaco, calças e uma placa na coxa.
    both(m, (-4.4, 5.6, -2.5), (0.1, 12.6, 2.5), HIDE, LEGS)
    both(m, (-4.9, 6.8, -2.9), (-2.2, 12.6, 2.9), cloth, LEGS)
    both(m, (-5.2, 8.2, -1.7), (-4.5, 11.8, 1.7), metal, LEGS)
    both(m, (-3.4, 5.2, -3.1), (-0.8, 7.4, -2.3), metal, LEGS)
    # Botas altas de couro, com bico e tornozeleira de metal.
    both(m, (-4.5, -0.2, -2.6), (0.15, 6, 2.6), HIDE, BOOTS)
    both(m, (-4.2, -0.2, -4), (-0.05, 1.8, -2.5), metal, BOOTS)
    both(m, (-4.7, 2.6, -2.8), (0.2, 3.6, 2.8), metal, BOOTS)
    both(m, (-4.8, 5, -2.9), (0.25, 6.4, 2.9), dark, BOOTS)
    return m
