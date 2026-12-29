package dev.minesla.rpg.kingdom.people;

import dev.minesla.rpg.kingdom.city.Landmark;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/** As profissões. Os do balcão e do castelo têm lugar fixo; os outros passam o dia entre o trabalho, a praça e a casa. */
public enum Job {
    SHOPKEEPER(0), CLERK(0), COACHMAN(0), BANKER(0), GUARD(0),
    SMITH(14, Landmark.FORGE, Landmark.WORKSHOP), FARMER(20, Landmark.WINDMILL, Landmark.GARDEN),
    MINER(16, Landmark.MINE, Landmark.WORKSHOP, Landmark.FORGE), MAGE(10, Landmark.MAGE_TOWER, Landmark.UNIVERSITY),
    HUNTER(14, Landmark.LODGE, Landmark.SAWMILL, Landmark.INN), NOBLE(12, Landmark.CASTLE, Landmark.THEATER, Landmark.CATHEDRAL),
    /** Rei ou rainha, só na capital. */
    RULER(0),
    /** Guarda da sala do trono: fica no posto, mas luta. */
    SENTINEL(0),
    /** Do lado de fora da muralha, para atender quem não pode entrar. */
    EMISSARY(0),
    /** Freguês: passa parte do dia sentado em uma cadeira da taverna ou da guilda. */
    PATRON(0),
    /** Corretor: na praça central, vende as casas vazias. */
    REALTOR(0);

    /** Peso no sorteio da profissão de quem não tem lugar fixo. */
    final int weight;
    /** Onde trabalha, do preferido para o que houver na cidade. */
    final List<Landmark> places;

    Job(int weight, Landmark... places) {
        this.weight = weight;
        this.places = List.of(places);
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Fica sempre no mesmo lugar e não pode ser ferido, para ninguém travar uma loja ou uma missão. */
    public boolean isFixed() {
        return this == SHOPKEEPER || this == CLERK || this == COACHMAN || this == BANKER || this == RULER || this == EMISSARY || this == REALTOR;
    }

    /** Não anda pela cidade: aparece no lugar dele e some quando vai embora. */
    public boolean staysPut() {
        return isFixed() || this == PATRON;
    }

    public boolean isArmed() {
        return this == GUARD || this == SENTINEL;
    }

    public Component displayName() {
        return Component.translatable("job.minesla." + id());
    }
}
