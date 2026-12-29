package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.fishing.Angling;
import dev.minesla.rpg.fishing.FishingGame;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** @param toggles os ticks em que o botão foi apertado ou solto; o servidor refaz a partida com eles */
public record FishingEndPayload(int id, List<Integer> toggles) implements CustomPacketPayload {
    public static final Type<FishingEndPayload> TYPE = new Type<>(Minesla.id("fishing_end"));
    public static final StreamCodec<ByteBuf, FishingEndPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FishingEndPayload::id,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(FishingGame.MAX_TICKS)), FishingEndPayload::toggles, FishingEndPayload::new);

    void handle(IPayloadContext context) {
        Angling.onEnd((ServerPlayer) context.player(), this);
    }

    @Override
    public Type<FishingEndPayload> type() {
        return TYPE;
    }
}
