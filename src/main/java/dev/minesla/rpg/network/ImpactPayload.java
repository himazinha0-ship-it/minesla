package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/** Pancada no chão: onda de choque e tremor da câmera. */
public record ImpactPayload(Vec3 at, float shake, float radius, int color) implements CustomPacketPayload {
    public static final Type<ImpactPayload> TYPE = new Type<>(Minesla.id("impact"));
    public static final StreamCodec<FriendlyByteBuf, ImpactPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, impact) -> {
                buffer.writeVec3(impact.at);
                buffer.writeFloat(impact.shake);
                buffer.writeFloat(impact.radius);
                buffer.writeInt(impact.color);
            },
            buffer -> new ImpactPayload(buffer.readVec3(), buffer.readFloat(), buffer.readFloat(), buffer.readInt()));

    @Override
    public Type<ImpactPayload> type() {
        return TYPE;
    }
}
