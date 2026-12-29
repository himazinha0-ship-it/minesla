package dev.minesla.rpg.bestiary;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.minesla.rpg.registry.ModDataMaps;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

/**
 * Uma página do Bestiário. Vem de {@code data/minesla/data_maps/entity_type/bestiary.json}: uma criatura nova só precisa de uma linha lá,
 * escrita por {@code tools/bestiario.py}.
 *
 * @param kills quantos abates completam a página
 * @param extra o que ela sempre solta fora da tabela de saque
 */
public record Creature(Chapter chapter, int kills, List<Weakness> weaknesses, List<Item> extra) {
    public static final Codec<Creature> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Chapter.CODEC.fieldOf("chapter").forGetter(Creature::chapter),
            Codec.intRange(1, 10_000).fieldOf("kills").forGetter(Creature::kills),
            Weakness.CODEC.listOf().optionalFieldOf("weaknesses", List.of()).forGetter(Creature::weaknesses),
            BuiltInRegistries.ITEM.byNameCodec().listOf().optionalFieldOf("extra", List.of()).forGetter(Creature::extra)).apply(instance, Creature::new));

    /** O quanto da página já está escrito. */
    public enum Stage { UNKNOWN, MET, WEAKNESSES, DROPS, COMPLETE }

    public static @Nullable Creature of(EntityType<?> type) {
        return type.builtInRegistryHolder().getData(ModDataMaps.BESTIARY);
    }

    /** Um quarto dos abates revela as fraquezas; metade, os drops. */
    public int needed(Stage stage) {
        return switch (stage) {
            case UNKNOWN -> 0;
            case MET -> 1;
            case WEAKNESSES -> (kills + 3) / 4;
            case DROPS -> (kills + 1) / 2;
            case COMPLETE -> kills;
        };
    }

    public Stage stage(int killed) {
        Stage reached = Stage.UNKNOWN;
        for (Stage stage : Stage.values()) {
            if (killed >= needed(stage)) {
                reached = stage;
            }
        }
        return reached;
    }
}
