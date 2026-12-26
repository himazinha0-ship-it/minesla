package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Gente que o jogador pode acompanhar no Atlas: procurados dos contratos, rivais, aventureiros conhecidos e a casa dele. */
public record MarkersPayload(List<Mark> marks) implements CustomPacketPayload {
    public enum Icon { TARGET, ADVENTURER, HOME, CARAVAN, POST, WAR, FESTIVAL }

    /** @param color em RGB */
    public record Mark(Icon icon, Component name, int x, int z, int color, ResourceKey<Level> dimension) {
        private static final StreamCodec<RegistryFriendlyByteBuf, Mark> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.idMapper(id -> Icon.values()[id], Icon::ordinal), Mark::icon, ComponentSerialization.STREAM_CODEC, Mark::name,
                ByteBufCodecs.INT, Mark::x, ByteBufCodecs.INT, Mark::z, ByteBufCodecs.INT, Mark::color,
                ResourceKey.streamCodec(Registries.DIMENSION), Mark::dimension, Mark::new);
    }

    public static final Type<MarkersPayload> TYPE = new Type<>(Minesla.id("markers"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MarkersPayload> STREAM_CODEC =
            Mark.STREAM_CODEC.apply(ByteBufCodecs.list()).map(MarkersPayload::new, MarkersPayload::marks);

    @Override
    public Type<MarkersPayload> type() {
        return TYPE;
    }
}
