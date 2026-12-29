#!/usr/bin/env python3
"""Os textos do grupo de amigos.

Uso: python3 tools/grupo.py. Rode depois de gerar_dados.py e gerar_reinos.py, que recriam os textos.
"""
import json

from modelagem import ASSETS

GUI = {
    "": ("Grupo", "Party"),
    ".count": ("Grupo (%s de %s)", "Party (%s of %s)"),
    ".invite": ("Convites", "Invites"),
    ".alone": ("Você está jogando sozinho. Chame um amigo na lista ao lado.\n\nEm grupo, vocês veem a vida um do outro, dividem o XP, fazem missões juntos e os golpes "
               "não machucam os amigos.",
               "You are playing alone. Invite a friend from the list.\n\nIn a party you see each other's health, share XP, do quests together, and your attacks don't "
               "hurt friends."),
    ".nobody": ("Não há mais ninguém no jogo para chamar.", "There is nobody else online to invite."),
    ".online": ("No jogo", "Online"),
    ".offline": ("Fora do jogo", "Offline"),
    ".down": ("Caído", "Down"),
    ".level": ("Nível %s, rank %s", "Level %s, rank %s"),
    ".invites_you": ("Chama você", "Invites you"),
    ".quest_from": ("De %s", "From %s"),
    ".promote": ("Líder", "Leader"),
    ".kick": ("Tirar", "Kick"),
    ".leave": ("Sair", "Leave"),
    ".fire_on": ("Dano entre nós: sim", "Friendly fire: on"),
    ".fire_off": ("Dano entre nós: não", "Friendly fire: off"),
    ".share": ("Chamar grupo", "Call party"),
    ".together": ("com %s", "with %s"),
}
MESSAGES = {
    "invite": ("%s chamou você para o grupo.", "%s invited you to a party."),
    "button.yes": ("[Aceitar]", "[Accept]"),
    "button.no": ("[Recusar]", "[Decline]"),
    "invited": ("Convite enviado para %s. Vale por 2 minutos.", "Invite sent to %s. It lasts 2 minutes."),
    "already": ("%s já está no seu grupo.", "%s is already in your party."),
    "busy": ("%s já está em outro grupo.", "%s is already in another party."),
    "full": ("O grupo está cheio: cabem %s pessoas.", "The party is full: it holds %s people."),
    "no_invite": ("Esse convite não vale mais.", "That invite is no longer valid."),
    "leave_first": ("Saia do seu grupo antes de entrar em outro.", "Leave your party before joining another."),
    "refused": ("%s recusou o convite.", "%s declined the invite."),
    "joined": ("%s entrou no grupo.", "%s joined the party."),
    "left": ("%s saiu do grupo.", "%s left the party."),
    "you_left": ("Você saiu do grupo.", "You left the party."),
    "kicked": ("%s foi tirado do grupo.", "%s was removed from the party."),
    "over": ("O grupo acabou, porque só sobrou você.", "The party is over, as only you are left."),
    "new_leader": ("%s agora lidera o grupo.", "%s now leads the party."),
    "only_leader": ("Só quem lidera o grupo pode fazer isso.", "Only the party leader can do that."),
    "none": ("Você não está em um grupo. Aperte %s para chamar alguém.", "You are not in a party. Press %s to invite someone."),
    "fire_on": ("Agora os golpes ferem os amigos do grupo.", "Attacks now hurt party members."),
    "fire_off": ("Os golpes não ferem mais os amigos do grupo.", "Attacks no longer hurt party members."),
    "quest_invite": ("%s chama o grupo para a missão %s.", "%s calls the party to the quest %s."),
    "quest_sent": ("Grupo chamado para %s.", "Party called to %s."),
    "quest_nobody": ("Ninguém para chamar: quem está no jogo já tem %s.", "Nobody to call: everyone online already has %s."),
    "quest_started": ("Só dá para chamar o grupo antes de começar a missão.", "You can only call the party before the quest starts."),
    "quest_gone": ("Essa missão não está mais disponível.", "That quest is no longer available."),
    "quest_repeated": ("Você já fez essa missão hoje, ou a caçada lendária desta semana.", "You already did that quest today, or this week's legendary hunt."),
    "quest_no_room": ("Você já tem %s missões abertas.", "You already have %s open quests."),
    "quest_joined": ("Você entrou na missão %s.", "You joined the quest %s."),
    "quest_mate": ("%s entrou na missão %s.", "%s joined the quest %s."),
}
OTHERS = {
    "key.minesla.party": ("Grupo de amigos", "Party"),
    "dimension.minesla.void_arena": ("arena do Vazio", "Void arena"),
    "message.minesla.dungeon.moved": ("A dungeon de %s caiu ou é de outra pessoa. A sua vai surgir em outro lugar: veja no diário (%s).",
                                      "The dungeon of %s collapsed or belongs to someone else. Yours will rise elsewhere: check the quest log (%s)."),
}


def main():
    texts = {f"gui.minesla.party{key}": value for key, value in GUI.items()}
    texts |= {f"message.minesla.party.{key}": value for key, value in MESSAGES.items()} | OTHERS
    for index, language in enumerate(("pt_br", "en_us")):
        path = ASSETS / f"lang/{language}.json"
        values = json.loads(path.read_text(encoding="utf-8"))
        values.update({key: value[index] for key, value in texts.items()})
        path.write_text(json.dumps(values, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
