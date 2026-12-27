package dev.minesla.rpg.kingdom.people;

import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Um compromisso do dia: a partir daquela hora, estar naquele lugar fazendo aquilo.
 *
 * @param from hora do dia da pessoa, em ticks
 * @param at onde fica; em casa, a porta
 * @param facing para onde olha quando chega
 */
public record Errand(Doing doing, int from, BlockPos at, Direction facing) {
    public enum Doing {
        WORK, BREAD, SHOP, SQUARE, PRAYER, PARK, VISIT, TAVERN, GUILD, PATROL, HOME;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** Onde as pessoas param para conversar. */
        boolean isSocial() {
            return this == SQUARE || this == TAVERN || this == VISIT || this == PARK;
        }
    }
}
