package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.kingdom.home.HomeKind;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

/** Um passo da visita às casas à venda. */
public record HouseTourPayload(Step step, int index, Component city, List<Offer> offers) implements CustomPacketPayload {
    /** {@code WAIT} e {@code RETURN} deixam a tela escura; {@code END} devolve o controle ao jogador. */
    public enum Step { WAIT, SHOW, RETURN, END }

    public static final Type<HouseTourPayload> TYPE = new Type<>(Minesla.id("house_tour"));
    public static final StreamCodec<RegistryFriendlyByteBuf, HouseTourPayload> STREAM_CODEC = StreamCodec.composite(
            NeoForgeStreamCodecs.enumCodec(Step.class), HouseTourPayload::step, ByteBufCodecs.VAR_INT, HouseTourPayload::index,
            ComponentSerialization.STREAM_CODEC, HouseTourPayload::city, Offer.STREAM_CODEC.apply(ByteBufCodecs.list()), HouseTourPayload::offers,
            HouseTourPayload::new);

    /** Uma casa à venda. */
    public record Offer(HomeKind kind, int lot, Component district, int floors, int area, View view) {
        static final StreamCodec<RegistryFriendlyByteBuf, Offer> STREAM_CODEC = StreamCodec.composite(
                NeoForgeStreamCodecs.enumCodec(HomeKind.class), Offer::kind, ByteBufCodecs.VAR_INT, Offer::lot, ComponentSerialization.STREAM_CODEC, Offer::district,
                ByteBufCodecs.VAR_INT, Offer::floors, ByteBufCodecs.VAR_INT, Offer::area, View.STREAM_CODEC, Offer::view, Offer::new);
    }

    /** O que a câmera precisa saber: o meio do terreno na altura do piso, metade do lado maior, a altura do prédio e a frente. */
    public record View(BlockPos middle, int reach, int height, Direction front) {
        static final StreamCodec<RegistryFriendlyByteBuf, View> STREAM_CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, View::middle,
                ByteBufCodecs.VAR_INT, View::reach, ByteBufCodecs.VAR_INT, View::height, Direction.STREAM_CODEC, View::front, View::new);
    }

    @Override
    public Type<HouseTourPayload> type() {
        return TYPE;
    }
}
