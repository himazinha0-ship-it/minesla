package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.kingdom.world.Site;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Abre a tela dos portais de Cindária.
 *
 * @param capitals os reinos que dá para escolher
 * @param home se o portal por onde o jogador entrou ainda existe
 */
public record GatewayPayload(List<Site> capitals, boolean home) implements CustomPacketPayload {
    public static final Type<GatewayPayload> TYPE = new Type<>(Minesla.id("gateway"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GatewayPayload> STREAM_CODEC = StreamCodec.composite(
            Site.STREAM_CODEC.apply(ByteBufCodecs.list()), GatewayPayload::capitals, ByteBufCodecs.BOOL, GatewayPayload::home, GatewayPayload::new);

    @Override
    public Type<GatewayPayload> type() {
        return TYPE;
    }
}
