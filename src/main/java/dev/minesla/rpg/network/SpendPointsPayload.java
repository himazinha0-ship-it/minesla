package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.stats.PlayerStats;
import dev.minesla.rpg.stats.Stat;
import dev.minesla.rpg.stats.StatService;
import io.netty.buffer.ByteBuf;
import java.util.Map;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Pedido do cliente para gastar pontos. O servidor valida tudo em {@link PlayerStats#spend}. */
public record SpendPointsPayload(Map<Stat, Integer> request) implements CustomPacketPayload {
    public static final Type<SpendPointsPayload> TYPE = new Type<>(Minesla.id("spend_points"));
    public static final StreamCodec<ByteBuf, SpendPointsPayload> STREAM_CODEC =
            ByteBufCodecs.fromCodec(PlayerStats.ALLOCATION_CODEC).map(SpendPointsPayload::new, SpendPointsPayload::request);

    @Override
    public Type<SpendPointsPayload> type() {
        return TYPE;
    }

    public void handle(IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            StatService.set(player, StatService.get(player).spend(request));
        }
    }
}
