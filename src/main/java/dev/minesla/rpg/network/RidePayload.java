package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.kingdom.travel.Travel;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/** Um passo da cena da carruagem: por onde o jogador anda e onde ela está. */
public record RidePayload(Travel.Step step, Vec3 from, Vec3 to, Vec3 stage, float yaw) implements CustomPacketPayload {
    public static final Type<RidePayload> TYPE = new Type<>(Minesla.id("ride"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RidePayload> STREAM_CODEC = StreamCodec.of(
            (buffer, ride) -> {
                buffer.writeEnum(ride.step);
                buffer.writeVec3(ride.from);
                buffer.writeVec3(ride.to);
                buffer.writeVec3(ride.stage);
                buffer.writeFloat(ride.yaw);
            },
            buffer -> new RidePayload(buffer.readEnum(Travel.Step.class), buffer.readVec3(), buffer.readVec3(), buffer.readVec3(), buffer.readFloat()));

    @Override
    public Type<RidePayload> type() {
        return TYPE;
    }
}
