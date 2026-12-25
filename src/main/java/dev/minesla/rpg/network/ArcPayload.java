package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Rastro da arma de um boss. Os ângulos são os de {@code SlashEffects}. */
public record ArcPayload(int entity, float tilt, float from, float sweep, float inner, float outer, int color)
        implements CustomPacketPayload {
    public static final Type<ArcPayload> TYPE = new Type<>(Minesla.id("arc"));
    public static final StreamCodec<FriendlyByteBuf, ArcPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, arc) -> {
                buffer.writeVarInt(arc.entity);
                buffer.writeFloat(arc.tilt);
                buffer.writeFloat(arc.from);
                buffer.writeFloat(arc.sweep);
                buffer.writeFloat(arc.inner);
                buffer.writeFloat(arc.outer);
                buffer.writeInt(arc.color);
            },
            buffer -> new ArcPayload(buffer.readVarInt(), buffer.readFloat(), buffer.readFloat(), buffer.readFloat(),
                    buffer.readFloat(), buffer.readFloat(), buffer.readInt()));

    @Override
    public Type<ArcPayload> type() {
        return TYPE;
    }
}
