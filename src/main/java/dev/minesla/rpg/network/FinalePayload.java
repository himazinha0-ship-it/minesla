package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.finale.GroupScene;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/**
 * Começa ou termina uma cena da batalha final.
 *
 * @param origin o ponto de onde a cena é medida: o trono ou o meio da arena
 * @param yaw    para onde se olha a partir dele
 * @param place  a posição do jogador no grupo, para ninguém ficar dentro de ninguém
 * @param actors as criaturas da cena: os reis na ordem dos reinos e, na arena, o dragão por último
 */
public record FinalePayload(GroupScene.Kind kind, Vec3 origin, float yaw, int place, List<Integer> actors) implements CustomPacketPayload {
    public static final Type<FinalePayload> TYPE = new Type<>(Minesla.id("finale"));
    private static final StreamCodec<ByteBuf, List<Integer>> ACTORS = ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list());
    public static final StreamCodec<RegistryFriendlyByteBuf, FinalePayload> STREAM_CODEC = StreamCodec.of((buffer, scene) -> {
        buffer.writeEnum(scene.kind);
        buffer.writeVec3(scene.origin);
        buffer.writeFloat(scene.yaw);
        buffer.writeByte(scene.place);
        ACTORS.encode(buffer, scene.actors);
    }, buffer -> new FinalePayload(buffer.readEnum(GroupScene.Kind.class), buffer.readVec3(), buffer.readFloat(), buffer.readByte(),
            ACTORS.decode(buffer)));

    @Override
    public Type<FinalePayload> type() {
        return TYPE;
    }
}
