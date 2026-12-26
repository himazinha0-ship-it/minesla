package dev.minesla.rpg.artifact;

import static dev.minesla.rpg.artifact.ArtifactStat.*;

import java.util.Locale;
import java.util.Map;
import net.minecraft.network.chat.Component;

/**
 * Os dez conjuntos. Aqui ficam os bônus que são só números; os que dependem da luta estão em {@link SetPowers}. O texto de
 * cada bônus fica em {@code tools/artefatos.py}.
 */
public enum ArtifactSet {
    DUSK(false, Map.of(DAMAGE_PERCENT, 0.18), Map.of(CRIT_CHANCE, 0.12, CRIT_DAMAGE, 0.3)),
    STORM(false, Map.of(ATTACK_SPEED, 0.12), Map.of(DAMAGE_PERCENT, 0.15)),
    MOUNTAIN(false, Map.of(HEALTH_PERCENT, 0.2), Map.of(HEALTH_PERCENT, 0.2)),
    BLOOD_PACT(false, Map.of(CRIT_DAMAGE, 0.18), Map.of(DAMAGE_PERCENT, 0.15)),
    HUNTER(false, Map.of(CRIT_CHANCE, 0.08), Map.of()),
    ORACLE(true, Map.of(SPELL_PERCENT, 0.18), Map.of(SPELL_PERCENT, 0.15)),
    TIDE(true, Map.of(MANA_PERCENT, 0.25), Map.of()),
    EMBER(true, Map.of(CRIT_DAMAGE, 0.18), Map.of()),
    SACRED_GROVE(true, Map.of(MANA_REGEN, 0.3), Map.of(HEALTH_PERCENT, 0.15)),
    VOID_ECHO(true, Map.of(ENERGY_PERCENT, 0.25), Map.of());

    private final String id = name().toLowerCase(Locale.ROOT);
    /** Conjunto de magia: o anel dele dá mana em vez de dano. */
    final boolean magic;
    final Map<ArtifactStat, Double> two;
    final Map<ArtifactStat, Double> four;

    ArtifactSet(boolean magic, Map<ArtifactStat, Double> two, Map<ArtifactStat, Double> four) {
        this.magic = magic;
        this.two = two;
        this.four = four;
    }

    public String id() {
        return id;
    }

    public Component displayName() {
        return Component.translatable("artifact_set.minesla." + id);
    }

    /** @param pieces 2 ou 4 */
    public Component bonusText(int pieces) {
        return Component.translatable("artifact_set.minesla." + id + "." + pieces);
    }
}
