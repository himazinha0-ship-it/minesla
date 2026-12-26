package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.kingdom.court.RoyalScenes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/**
 * Começa ou termina uma cena no castelo.
 *
 * @param spot onde o jogador fica
 * @param host onde o rei ou a rainha está
 */
public record ScenePayload(RoyalScenes.Kind kind, Vec3 spot, Vec3 host) implements CustomPacketPayload {
    public static final Type<ScenePayload> TYPE = new Type<>(Minesla.id("scene"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ScenePayload> STREAM_CODEC = StreamCodec.of((buffer, scene) -> {
        buffer.writeEnum(scene.kind);
        buffer.writeVec3(scene.spot);
        buffer.writeVec3(scene.host);
    }, buffer -> new ScenePayload(buffer.readEnum(RoyalScenes.Kind.class), buffer.readVec3(), buffer.readVec3()));

    @Override
    public Type<ScenePayload> type() {
        return TYPE;
    }
}
