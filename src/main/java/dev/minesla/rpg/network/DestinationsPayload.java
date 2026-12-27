package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.kingdom.world.Site;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Para onde a carruagem pode levar, com o preço. */
public record DestinationsPayload(int driver, String name, List<Destination> places) implements CustomPacketPayload {
    public static final Type<DestinationsPayload> TYPE = new Type<>(Minesla.id("destinations"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DestinationsPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DestinationsPayload::driver, ByteBufCodecs.STRING_UTF8, DestinationsPayload::name,
            Destination.STREAM_CODEC.apply(ByteBufCodecs.list()), DestinationsPayload::places, DestinationsPayload::new);

    public record Destination(String place, Site site, int stop, int price) {
        static final StreamCodec<RegistryFriendlyByteBuf, Destination> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Destination::place, Site.STREAM_CODEC, Destination::site, ByteBufCodecs.VAR_INT, Destination::stop,
                ByteBufCodecs.VAR_INT, Destination::price, Destination::new);
    }

    @Override
    public Type<DestinationsPayload> type() {
        return TYPE;
    }
}
