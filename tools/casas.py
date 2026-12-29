"""Textos da compra de casas. Rode depois de mochilas.py: python3 tools/casas.py"""
import json

from gerar_dados import ASSETS

TEXTS = {
    "job.minesla.realtor": ("Corretor de imóveis", "Realtor"),
    "home.minesla.shack": ("Casebre", "Shack"), "home.minesla.cottage": ("Casa pequena", "Cottage"),
    "home.minesla.porch": ("Casa com varanda", "House with a Porch"), "home.minesla.longhouse": ("Casa comprida", "Longhouse"),
    "home.minesla.townhouse": ("Sobrado", "Townhouse"), "home.minesla.tall": ("Casa de três andares", "Three-Story House"),
    "home.minesla.tower": ("Casa com torre", "Tower House"), "home.minesla.noble": ("Casa nobre", "Noble House"),
    "home.minesla.mansion": ("Mansão", "Mansion"),
    "gui.minesla.homes": ("Casas à venda", "Homes for sale"), "gui.minesla.homes.where": ("%s, %s", "%s, %s"),
    "gui.minesla.homes.size": ("%s andares, %s m² mobiliados", "%s floors, %s m² furnished"),
    "gui.minesla.homes.size.one": ("%s andar, %s m² mobiliados", "%s floor, %s m² furnished"),
    "gui.minesla.homes.purse": ("Você tem %s", "You have %s"), "gui.minesla.homes.poor": ("Faltam Coroas", "Not enough Crowns"),
    "gui.minesla.homes.buy": ("Comprar por %s Coroas", "Buy for %s Crowns"), "gui.minesla.homes.sure": ("Confirmar: %s Coroas", "Confirm: %s Crowns"),
    "gui.minesla.homes.leave": ("Sair", "Leave"), "gui.minesla.homes.loading": ("Indo até a casa...", "Heading to the house..."),
    "talk.minesla.realtor.busy": ("Resolva essa confusão primeiro. As casas não vão fugir.", "Sort out that trouble first. The houses won't run away."),
    "talk.minesla.realtor.none": ("Vendi tudo! Tente em outra cidade.", "All sold! Try another city."),
    "title.minesla.home": ("Lar, doce lar", "Home Sweet Home"), "title.minesla.home.where": ("%s em %s", "%s in %s"),
    "message.minesla.home.bought": ("A casa é sua, com tudo o que há dentro. Você recebeu duas chaves: uma é para emprestar. A porta fica em X %s, Z %s e aparece no Atlas.",
                                    "The house is yours, with everything inside. You got two keys, one to lend. The door is at X %s, Z %s and shows on the Atlas."),
    "sign.minesla.homes.0": ("Casas", "Homes"), "sign.minesla.homes.1": ("à venda", "for sale"),
}

if __name__ == "__main__":
    for index, language in enumerate(("pt_br", "en_us")):
        path = ASSETS / f"lang/{language}.json"
        values = json.loads(path.read_text(encoding="utf-8"))
        values.update({key: value[index] for key, value in TEXTS.items()})
        path.write_text(json.dumps(values, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
