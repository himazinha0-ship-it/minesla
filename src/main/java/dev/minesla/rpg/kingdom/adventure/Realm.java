package dev.minesla.rpg.kingdom.adventure;

import dev.minesla.rpg.kingdom.world.Country;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

/**
 * O que a simulação precisa saber do mundo. Nada aqui carrega nem gera terreno: as respostas saem da semente. Os testes usam um
 * mundo de mentira.
 */
public interface Realm {
    /** @param name chave de tradução do lugar, para as notícias e conversas */
    record Place(int x, int z, String name) {
        static Place of(BlockPos pos, String name) {
            return new Place(pos.getX(), pos.getZ(), name);
        }
    }

    /** Mar: ninguém atravessa a pé. */
    boolean isSea(double x, double z);

    /** A guilda mais próxima. */
    Place guild(double x, double z);

    /** A taverna mais próxima, para onde vai quem se feriu. */
    Place inn(double x, double z);

    /** A entrada de uma dungeon por perto, ou {@code null}. */
    @Nullable Place dungeon(double x, double z, RandomSource random);

    /** Um lugar seco e fora das cidades, em algum canto daquele país. */
    Place wild(Country country, RandomSource random);
}
