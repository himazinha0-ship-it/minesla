package dev.minesla.rpg.artifact;

import static dev.minesla.rpg.artifact.ArtifactStat.*;

import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Os cinco lugares. Os dois primeiros têm sempre um valor fixo como status principal; os outros três sorteiam. */
public enum ArtifactSlot {
    BROOCH(List.of(HEARTS)),
    /** Dano nos conjuntos de guerra e mana nos de magia. */
    RING(List.of(DAMAGE, MANA)),
    AMULET(List.of(DAMAGE_PERCENT, SPELL_PERCENT, HEALTH_PERCENT, MANA_PERCENT, ENERGY_PERCENT, MANA)),
    BRACELET(List.of(DAMAGE_PERCENT, SPELL_PERCENT, HEALTH_PERCENT, ATTACK_SPEED, MANA_REGEN, ENERGY)),
    RELIC(List.of(CRIT_CHANCE, CRIT_DAMAGE, DAMAGE_PERCENT, SPELL_PERCENT, HEALTH_PERCENT, HEARTS));

    private final String id = name().toLowerCase(Locale.ROOT);
    private final List<ArtifactStat> mains;

    ArtifactSlot(List<ArtifactStat> mains) {
        this.mains = mains;
    }

    public String id() {
        return id;
    }

    public List<ArtifactStat> mains(ArtifactSet set) {
        return this == RING ? List.of(set.magic ? MANA : DAMAGE) : mains;
    }

    public Component displayName() {
        return Component.translatable("artifact_slot.minesla." + id);
    }
}
