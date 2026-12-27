package dev.minesla.rpg.kingdom.crime;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * A casa que uma chave abre.
 *
 * @param site a chave da cidade, como em {@link dev.minesla.rpg.kingdom.world.Site#key}
 * @param owner de quem era
 * @param x onde fica a porta
 */
public record HouseKey(String site, int lot, String owner, int x, int z) {
    public static final Codec<HouseKey> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("site").forGetter(HouseKey::site), Codec.INT.fieldOf("lot").forGetter(HouseKey::lot),
            Codec.STRING.fieldOf("owner").forGetter(HouseKey::owner), Codec.INT.fieldOf("x").forGetter(HouseKey::x),
            Codec.INT.fieldOf("z").forGetter(HouseKey::z)).apply(instance, HouseKey::new));
    public static final StreamCodec<ByteBuf, HouseKey> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, HouseKey::site, ByteBufCodecs.VAR_INT, HouseKey::lot, ByteBufCodecs.STRING_UTF8, HouseKey::owner,
            ByteBufCodecs.INT, HouseKey::x, ByteBufCodecs.INT, HouseKey::z, HouseKey::new);

    boolean opens(String place) {
        return place.equals(Locks.place(site, lot));
    }
}
