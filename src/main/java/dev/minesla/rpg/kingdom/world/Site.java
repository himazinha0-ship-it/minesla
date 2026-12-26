package dev.minesla.rpg.kingdom.world;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.Level;

/**
 * Onde fica uma cidade: o centro, a altura das ruas e a semente da planta. Com isso, servidor e cliente chegam à mesma cidade.
 *
 * @param index 0 é a capital; de 1 a 5, as outras cidades
 * @param layout a versão da planta. Muda o que muda uma cidade já construída, então cada uma fica com a versão em que nasceu
 */
public record Site(Country country, int index, int x, int y, int z, long seed, int layout) {
    /** As cidades de antes da versão 0.16. */
    public static final int FIRST_LAYOUT = 1;
    /** Portas na altura da rua, mais lojas e um cofre nas casas. */
    public static final int LAYOUT = 2;
    public static final int CAPITAL_SIZE = 1000;
    public static final int TOWN_SIZE = 250;
    /** Faixa em volta da muralha em que o terreno desce ou sobe até o nível da cidade. */
    public static final int MARGIN = 56;

    /** O cliente não monta plantas, então a versão não vai. */
    public static final StreamCodec<ByteBuf, Site> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.idMapper(id -> Country.values()[id], Country::ordinal), Site::country, ByteBufCodecs.VAR_INT, Site::index,
            ByteBufCodecs.INT, Site::x, ByteBufCodecs.INT, Site::y, ByteBufCodecs.INT, Site::z, ByteBufCodecs.VAR_LONG, Site::seed, Site::new);

    public Site(Country country, int index, int x, int y, int z, long seed) {
        this(country, index, x, y, z, seed, LAYOUT);
    }

    Site with(int version) {
        return version == layout ? this : new Site(country, index, x, y, z, seed, version);
    }

    /** Nome curto e estável, para guardar com o jogador. */
    public String key() {
        return country.id() + ":" + index;
    }

    public Component displayName() {
        return Component.translatable("city.minesla." + country.id() + "." + index);
    }

    public boolean isCapital() {
        return index == 0;
    }

    public int size() {
        return isCapital() ? CAPITAL_SIZE : TOWN_SIZE;
    }

    public int minX() {
        return x - size() / 2;
    }

    public int minZ() {
        return z - size() / 2;
    }

    /** Se a cidade fica naquela dimensão. */
    public boolean isIn(Level level) {
        return level.dimension() == country.dimension;
    }

    /** Distância até o quadrado da cidade; 0 dentro dela. */
    public int distance(int blockX, int blockZ) {
        int half = size() / 2;
        return Math.max(0, Math.max(Math.abs(blockX - x), Math.abs(blockZ - z)) - half);
    }

    public BlockPos center() {
        return new BlockPos(x, y, z);
    }
}
