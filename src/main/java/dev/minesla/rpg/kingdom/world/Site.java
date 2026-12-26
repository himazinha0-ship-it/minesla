package dev.minesla.rpg.kingdom.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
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
 */
public record Site(Country country, int index, int x, int y, int z, long seed) {
    public static final int CAPITAL_SIZE = 1000;
    public static final int TOWN_SIZE = 250;
    /** Faixa em volta da muralha em que o terreno desce ou sobe até o nível da cidade. */
    public static final int MARGIN = 56;

    public static final Codec<Site> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Country.CODEC.fieldOf("country").forGetter(Site::country), Codec.INT.fieldOf("index").forGetter(Site::index), Codec.INT.fieldOf("x").forGetter(Site::x),
            Codec.INT.fieldOf("y").forGetter(Site::y), Codec.INT.fieldOf("z").forGetter(Site::z),
            Codec.LONG.fieldOf("seed").forGetter(Site::seed)).apply(instance, Site::new));
    public static final StreamCodec<ByteBuf, Site> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.idMapper(id -> Country.values()[id], Country::ordinal), Site::country, ByteBufCodecs.VAR_INT, Site::index,
            ByteBufCodecs.INT, Site::x, ByteBufCodecs.INT, Site::y, ByteBufCodecs.INT, Site::z, ByteBufCodecs.VAR_LONG, Site::seed, Site::new);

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
