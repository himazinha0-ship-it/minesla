"""Tabelas de conteúdo usadas por todos os geradores. A ordem dos metais é a ordem de força."""
from modelagem import Material, ramp

DARK = Material("dark", ramp("#15131b", "#25222e", "#3a3644", "#565064", "#7c7590"))
LEATHER = Material("leather", ramp("#24140c", "#3f2415", "#5c3720", "#7d4f30", "#a06d45"), "leather")
WOOD = Material("wood", ramp("#24170e", "#3d2817", "#5b3d23", "#7d5733", "#a37a4c"), "wood")
GOLD = Material("gold", ramp("#6b4312", "#a06a1c", "#d49a35", "#f3c962", "#fff0b0"))
SILVER = Material("silver", ramp("#4a5262", "#76808f", "#a8b2be", "#d3dbe2", "#ffffff"))
BONE = Material("bone", ramp("#5a4a38", "#8a7658", "#b9a480", "#dccba6", "#f5ebcf"), "bone")

FUR = Material("white_fur", ramp("#8e9098", "#b4b6bc", "#d4d4d6", "#ecebea", "#ffffff"), "cloth")
ICE = Material("ice", ramp("#2c6e9e", "#4f9fd0", "#86cdf0", "#c0ecff", "#ffffff"), "crystal")


class Ore:
    def __init__(self, ident, pt, en, dimension, metal, colors, accent, glow, cloth, pattern="metal", veins=None):
        self.id, self.pt, self.en, self.dimension, self.metal = ident, pt, en, dimension, metal
        self.main = Material(ident, ramp(*colors), pattern, veins=veins)
        self.accent = accent
        self.glow = Material(ident + "_glow", ramp(*glow), "glow", glow=True)
        self.cloth = Material(ident + "_cloth", ramp(*cloth), "cloth")
        self.item = f"{ident}_ingot" if metal else ident
        self.drop = f"raw_{ident}" if metal else ident


ORES = [
    Ore("mithril", "Mithril", "Mithril", "overworld", True,
        ("#2b4a5a", "#4f7f8f", "#8fc3cf", "#c9ecef", "#f6ffff"), SILVER,
        ("#2f9fb0", "#62d8e2", "#a8f4f4", "#ecffff"), ("#16323f", "#235062", "#357284", "#5196a4", "#7fbcc6")),
    Ore("orichalcum", "Oricalco", "Orichalcum", "overworld", True,
        ("#5a2a12", "#9a4a1c", "#d67a2e", "#f2ac54", "#ffe2a4"),
        Material("patina", ramp("#12443e", "#1f6a5e", "#359685", "#66c4b0", "#a8ecdc")),
        ("#1f8f7a", "#45c9ac", "#94f0d6", "#e8fff6"), ("#133a36", "#1d5850", "#2b7a6e", "#4b9e90", "#7cc4b6")),
    Ore("sangrite", "Sangrita", "Sangrite", "nether", True,
        ("#2a0610", "#5e0d1c", "#a0182c", "#d8404a", "#ff9a90"), BONE,
        ("#a00c28", "#f0304a", "#ff7a80", "#ffe0dc"), ("#1c060c", "#370c17", "#571425", "#7c2136", "#a83c52")),
    Ore("infernite", "Infernita", "Infernite", "nether", True,
        ("#120c10", "#261a20", "#3e2c32", "#5c444a", "#8a6e74"),
        Material("blackgold", ramp("#3c1c0a", "#6c3410", "#a65a1c", "#dc8c34", "#ffc870")),
        ("#c03406", "#ff6a10", "#ffb030", "#fff2b0"), ("#140a0a", "#2a1210", "#461c16", "#662c1e", "#8c442a"),
        "lava", "#ff7a18"),
    Ore("astralite", "Astralita", "Astralite", "end", True,
        ("#141a3e", "#2c3a78", "#5468b8", "#96a8e8", "#e6ecff"), GOLD,
        ("#5a78f0", "#94b4ff", "#ccdcff", "#ffffff"), ("#0c1030", "#182050", "#283476", "#42529c", "#6c7cc4")),
    Ore("voidite", "Vazionita", "Voidite", "end", True,
        ("#0c0616", "#1e1034", "#3a1e60", "#603494", "#a070dc"), DARK,
        ("#8a18c8", "#d048ff", "#f09cff", "#ffeaff"), ("#08040e", "#150b24", "#26143e", "#3b225c", "#583884"),
        "rock", "#c83cf4"),
    Ore("mana_crystal", "Cristal de Mana", "Mana Crystal", "overworld", False,
        ("#10205a", "#2046b0", "#3f86f0", "#86c8ff", "#e4f6ff"), SILVER,
        ("#2060e0", "#4aa0ff", "#9cd6ff", "#f0fbff"), ("#0e1a48", "#182c70", "#26449a", "#3e64c0", "#6c92e4"),
        "crystal"),
    Ore("ember_crystal", "Cristal de Brasa", "Ember Crystal", "nether", False,
        ("#5a1404", "#b03a08", "#f0781a", "#ffb84a", "#fff2b8"), DARK,
        ("#e04c08", "#ff8c1c", "#ffc858", "#fff8d0"), ("#360c06", "#5c180a", "#882a10", "#b4441a", "#dc6c30"),
        "crystal"),
    Ore("star_crystal", "Cristal Estelar", "Star Crystal", "end", False,
        ("#6a5a9a", "#a898e0", "#dccbff", "#fff4dc", "#ffffff"), GOLD,
        ("#d8b0ff", "#ffe08c", "#fff6cc", "#ffffff"), ("#3c3466", "#5c5090", "#8072b8", "#a89cd8", "#d2caf0"),
        "crystal"),
]
# Paleta da guarda e das armas de Nevária. Usa a forma de um minério, mas não é um: não entra em ORES.
NEVARIA = Ore("nevaria", "Nevária", "Nevaria", "overworld", True,
              ("#4a5668", "#7a889c", "#aab8c8", "#d6e0ea", "#ffffff"), Material("nevaria_blue", ramp("#10244e", "#1c3c7c", "#2c5cac", "#4c84d4", "#8cb8f4")),
              ("#3a9ae0", "#7cccff", "#c4f0ff", "#ffffff"), ("#0e1e44", "#182f64", "#264688", "#3c64ac", "#648cd0"))
# Paleta da guarda e das armas de Trovália, no mesmo molde.
TROVALIA = Ore("trovalia", "Trovália", "Trovalia", "overworld", True,
               ("#5a2616", "#8e4228", "#c86e44", "#ee9c6a", "#ffd2a8"), Material("trovalia_bronze", ramp("#3c2a14", "#664a22", "#947038", "#c09c58", "#ecd090")),
               ("#e8b010", "#ffdc3c", "#fff490", "#ffffff"), ("#0a2a30", "#134048", "#1f5e66", "#348088", "#5cacb0"))
# O mesmo para Solária: arenito dourado, pano vermelho e pano creme.
SOLARIA = Ore("solaria", "Solária", "Solaria", "overworld", True,
              ("#7a4a1a", "#aa7228", "#d8a244", "#f4cc74", "#fff0c0"), Material("solaria_red", ramp("#4c0c10", "#7a161a", "#ac2822", "#d04a34", "#ec7c5c"), "cloth"),
              ("#d8500c", "#ff8c1c", "#ffc850", "#fff6cc"), ("#a08c68", "#c4b08a", "#e0d0ac", "#f4eacc", "#fffcf0"))
# Umbrália: couro escuro, metal roxo e brilho do Vazio.
UMBRALIA = Ore("umbralia", "Umbrália", "Umbralia", "overworld", True,
               ("#241038", "#42206a", "#6a3aa0", "#9a68d0", "#d8b4f8"), Material("umbralia_dark", ramp("#0c0812", "#181020", "#281c34", "#3e2e4e", "#5a466c")),
               ("#7a1cd0", "#ac50f8", "#dca0ff", "#fcf0ff"), ("#140c1c", "#22162e", "#342344", "#4a345e", "#66507c"))
# Estelária: marfim, azul-noite e cristal lilás.
ESTELARIA = Ore("estelaria", "Estelária", "Estelaria", "end", True,
                ("#6e6478", "#a89eb0", "#d8d0d8", "#f2ecea", "#ffffff"), Material("estelaria_night", ramp("#0a0e2c", "#141c4c", "#222e74", "#3a4a9c", "#6474c4")),
                ("#9a50e8", "#c08cff", "#e0c4ff", "#ffffff"), ("#0c1034", "#161e50", "#242e70", "#364292", "#5664b4"))
# Cindária: pedra negra, ouro, brasa e pano vermelho-escuro.
CINDARIA = Ore("cindaria", "Cindária", "Cindaria", "nether", True,
               ("#0e0b10", "#1f1a21", "#352d36", "#50464f", "#73666e"), Material("cindaria_gold", ramp("#4e2c0c", "#7e4c16", "#b47a28", "#dca848", "#f8dc90")),
               ("#d04408", "#ff7c18", "#ffb844", "#fff2c0"), ("#24080a", "#3e0f10", "#5e1a18", "#822a22", "#ac4636"), "rock")
METALS = [ore for ore in ORES if ore.metal]
CRYSTALS = [ore for ore in ORES if not ore.metal]
BY_ID = {ore.id: ore for ore in ORES}

# id: (português, inglês, gênero)
WEAPONS = {
    "sword": ("Espada", "Sword"), "dagger": ("Adaga", "Dagger"), "katana": ("Katana", "Katana"),
    "battle_axe": ("Machado de Guerra", "Battle Axe"), "hammer": ("Martelo", "Hammer"),
    "greatsword": ("Espada Gigante", "Greatsword"), "spear": ("Lança", "Spear"), "scythe": ("Foice", "Scythe"),
}
TOOLS = {"pickaxe": ("Picareta", "Pickaxe"), "axe": ("Machado", "Axe"), "shovel": ("Pá", "Shovel")}
PIECES = {"helmet": ("Elmo", "Helmet"), "chestplate": ("Peitoral", "Chestplate"),
          "leggings": ("Calças", "Leggings"), "boots": ("Botas", "Boots")}
FOCUS = {"war": ("de Guerra", "War"), "arcane": ("Arcano", "Arcane")}


class School:
    def __init__(self, ident, pt, en, colors, glow):
        self.id, self.pt, self.en = ident, pt, en
        self.main = Material(ident + "_school", ramp(*colors), "crystal")
        self.glow = Material(ident + "_school_glow", ramp(*glow), "glow", glow=True)


SCHOOLS = [
    School("fire", "Fogo", "Fire", ("#4a1006", "#9a2c0a", "#e8641a", "#ffac40", "#fff0b0"),
           ("#e0480a", "#ff8a20", "#ffc860", "#fff6d0")),
    School("ice", "Gelo", "Ice", ("#1c4a72", "#3a86b8", "#74c4e8", "#b8ecff", "#ffffff"),
           ("#4ab4f0", "#8adcff", "#c8f4ff", "#ffffff")),
    School("lightning", "Raio", "Lightning", ("#4a3a08", "#927a14", "#e0c42c", "#fff07a", "#ffffe4"),
           ("#e8c820", "#fff060", "#ffffb0", "#ffffff")),
    School("void", "Vazio", "Void", ("#160826", "#34145a", "#6a2ca0", "#a85ae8", "#ecc0ff"),
           ("#7a1cc0", "#b850f8", "#e09cff", "#fdf0ff")),
]
STAFF_TIERS = [("apprentice", "Aprendiz", "Apprentice"), ("adept", "Adepto", "Adept"),
               ("master", "Mestre", "Master"), ("archmage", "Arquimago", "Archmage")]
