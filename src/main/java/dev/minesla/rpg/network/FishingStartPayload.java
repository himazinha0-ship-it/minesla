package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.fishing.Angling;
import dev.minesla.rpg.fishing.FishingGame;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.ByIdMap;

/** Algo mordeu: começa o minigame da pesca. */
public record FishingStartPayload(int id, long seed, FishingGame.Rules rules, Angling.Look look) implements CustomPacketPayload {
    public static final Type<FishingStartPayload> TYPE = new Type<>(Minesla.id("fishing_start"));
    public static final StreamCodec<ByteBuf, FishingStartPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FishingStartPayload::id, ByteBufCodecs.VAR_LONG, FishingStartPayload::seed,
            FishingGame.Rules.STREAM_CODEC, FishingStartPayload::rules,
            ByteBufCodecs.idMapper(ByIdMap.continuous(Angling.Look::ordinal, Angling.Look.values(), ByIdMap.OutOfBoundsStrategy.ZERO), Angling.Look::ordinal),
            FishingStartPayload::look, FishingStartPayload::new);

    @Override
    public Type<FishingStartPayload> type() {
        return TYPE;
    }
}
