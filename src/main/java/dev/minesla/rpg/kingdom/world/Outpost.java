package dev.minesla.rpg.kingdom.world;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Rotation;

/**
 * Um posto de fronteira: um forte na faixa neutra entre dois países vizinhos, por onde passam as caravanas e onde as guerras são
 * decididas. Como as cidades, sai só da semente. A planta é desenhada com o primeiro país ao norte e o segundo a leste, e gira para o
 * lado certo de cada fronteira.
 *
 * @param index de 0 a 3, no sentido do relógio a partir da fronteira entre Nevária e Trovália
 */
public record Outpost(int index, int x, int y, int z) {
    /** Do centro até a muralha. */
    public static final int HALF = 28;
    /** Faixa em volta da muralha em que o terreno desce ou sobe até o nível do forte. */
    public static final int MARGIN = 24;
    /** Do centro até onde cada estrada chega, fora do portão. */
    public static final int DOORSTEP = HALF + 6;

    public Country first() {
        return Country.LANDS.get(index);
    }

    public Country second() {
        return Country.LANDS.get((index + 1) % Country.LANDS.size());
    }

    public List<Country> countries() {
        return List.of(first(), second());
    }

    public boolean isOf(Country country) {
        return first() == country || second() == country;
    }

    public Country other(Country country) {
        return first() == country ? second() : first();
    }

    public Component displayName() {
        return Component.translatable("outpost.minesla." + index);
    }

    public Rotation turn() {
        return Rotation.values()[index];
    }

    /** Distância até o quadrado do forte; 0 dentro dele. */
    public int distance(int blockX, int blockZ) {
        return Math.max(0, Math.max(Math.abs(blockX - x), Math.abs(blockZ - z)) - HALF);
    }

    /** De quem é aquela metade: a divisa corta o forte na diagonal. */
    public Country sideOf(int blockX, int blockZ) {
        BlockPos drawn = new BlockPos(blockX - x, 0, blockZ - z).rotate(Rotation.values()[(4 - index) % 4]);
        return -drawn.getZ() >= drawn.getX() ? first() : second();
    }

    /** Do desenho para o mundo. A altura 0 é a do piso. */
    public BlockPos at(int a, int up, int b) {
        BlockPos turned = new BlockPos(a, up, b).rotate(turn());
        return turned.offset(x, y, z);
    }

    /** O chão em frente ao portão daquele país, do lado de fora. */
    public BlockPos doorstep(Country country) {
        return country == first() ? at(0, 1, -DOORSTEP) : at(DOORSTEP, 1, 0);
    }
}
