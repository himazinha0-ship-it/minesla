package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/** Começa ou termina a cena do portão de Estelária: por onde o jogador anda enquanto a grade sobe. */
public record GatePayload(boolean playing, Vec3 from, Vec3 to) implements CustomPacketPayload {
    public static final Type<GatePayload> TYPE = new Type<>(Minesla.id("gate"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GatePayload> STREAM_CODEC = StreamCodec.of((buffer, gate) -> {
        buffer.writeBoolean(gate.playing);
        buffer.writeVec3(gate.from);
        buffer.writeVec3(gate.to);
    }, buffer -> new GatePayload(buffer.readBoolean(), buffer.readVec3(), buffer.readVec3()));

    @Override
    public Type<GatePayload> type() {
        return TYPE;
    }
}
