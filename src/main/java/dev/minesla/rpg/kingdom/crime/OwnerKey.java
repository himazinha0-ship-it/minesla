package dev.minesla.rpg.kingdom.crime;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** O jogador de quem é uma chave pessoal. O nome é só para mostrar: quem vale é o id. */
public record OwnerKey(UUID owner, String name) {
    public static final Codec<OwnerKey> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("owner").forGetter(OwnerKey::owner), Codec.STRING.fieldOf("name").forGetter(OwnerKey::name)).apply(instance, OwnerKey::new));
    public static final StreamCodec<ByteBuf, OwnerKey> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, OwnerKey::owner, ByteBufCodecs.STRING_UTF8, OwnerKey::name, OwnerKey::new);

    /** O id curto que aparece no item. */
    public String shortId() {
        return owner.toString().substring(0, 8).toUpperCase(java.util.Locale.ROOT);
    }
}
