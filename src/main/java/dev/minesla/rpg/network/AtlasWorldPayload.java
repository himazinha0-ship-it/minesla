package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.kingdom.world.Site;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Enviado ao entrar no mundo.
 *
 * @param world nome aleatório e estável do mundo, sem relação com a semente
 * @param sites as cidades, sem as sementes; vazio em mundos sem reinos
 */
public record AtlasWorldPayload(UUID world, List<Site> sites) implements CustomPacketPayload {
    public static final Type<AtlasWorldPayload> TYPE = new Type<>(Minesla.id("atlas_world"));
    public static final StreamCodec<ByteBuf, AtlasWorldPayload> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, AtlasWorldPayload::world, Site.STREAM_CODEC.apply(ByteBufCodecs.list()), AtlasWorldPayload::sites,
            AtlasWorldPayload::new);

    @Override
    public Type<AtlasWorldPayload> type() {
        return TYPE;
    }
}
