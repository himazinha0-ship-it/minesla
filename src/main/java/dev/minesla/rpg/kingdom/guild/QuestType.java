package dev.minesla.rpg.kingdom.guild;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** O que uma missão pede. */
public enum QuestType implements StringRepresentable {
    /** Levar itens ao balcão de qualquer guilda. */
    DELIVER,
    /** Vencer criaturas em qualquer lugar. */
    HUNT,
    /** Entregar algo a um morador. */
    PARCEL,
    /** Achar alguém perdido e tirar as criaturas de perto. */
    RESCUE,
    /** Limpar um acampamento de bandidos. */
    CAMP,
    /** Ir ao ponto do mapa e desenterrar. */
    TREASURE,
    /** Teste de rank: sozinho e com tempo. */
    TRIAL,
    /** Caçada lendária: três etapas, cada uma em um lugar, com um inimigo fortalecido no fim. */
    LEGEND,
    /** Vencer um procurado com nome, que foge de um lugar para outro. */
    BOUNTY,
    /** Vencer o boss de uma dungeon que só aparece por causa da missão. */
    DUNGEON;

    public static final Codec<QuestType> CODEC = StringRepresentable.fromEnum(QuestType::values);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Se acontece em um ponto do mapa que o servidor prepara quando o jogador chega. */
    boolean isStaged() {
        return this == RESCUE || this == CAMP || this == TREASURE || this == TRIAL || this == LEGEND || this == DUNGEON;
    }
}
