package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Abre o quadro de notícias. */
public record NewsPayload(Component city, List<Component> events, List<Component> wanted, Component weather, List<Component> prices)
        implements CustomPacketPayload {
    private static final StreamCodec<RegistryFriendlyByteBuf, List<Component>> LINES = ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list());
    public static final Type<NewsPayload> TYPE = new Type<>(Minesla.id("news"));
    public static final StreamCodec<RegistryFriendlyByteBuf, NewsPayload> STREAM_CODEC = StreamCodec.composite(
            ComponentSerialization.STREAM_CODEC, NewsPayload::city, LINES, NewsPayload::events, LINES, NewsPayload::wanted,
            ComponentSerialization.STREAM_CODEC, NewsPayload::weather, LINES, NewsPayload::prices, NewsPayload::new);

    @Override
    public Type<NewsPayload> type() {
        return TYPE;
    }
}
