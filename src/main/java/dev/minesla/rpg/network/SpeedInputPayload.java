package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.stats.SpeedService;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** @param steps 0 liga ou desliga a velocidade extra; outro valor muda o limite dela */
public record SpeedInputPayload(int steps) implements CustomPacketPayload {
    public static final Type<SpeedInputPayload> TYPE = new Type<>(Minesla.id("speed_input"));
    public static final StreamCodec<ByteBuf, SpeedInputPayload> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(SpeedInputPayload::new, SpeedInputPayload::steps);

    void handle(IPayloadContext context) {
        SpeedService.change((ServerPlayer) context.player(), steps);
    }

    @Override
    public Type<SpeedInputPayload> type() {
        return TYPE;
    }
}
