package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/** Abre ou atualiza uma loja, ou a bolsa de um aventureiro. {@code sells} é o que ela vende e {@code buys} o que ela compra. */
public record ShopPayload(int keeper, Component title, Component note, List<Row> sells, List<Row> buys) implements CustomPacketPayload {
    /** No lugar de quantas trocas restam: só um Cavaleiro Honorário pode comprar. */
    public static final int RESERVED = -1;

    public static final Type<ShopPayload> TYPE = new Type<>(Minesla.id("shop"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ShopPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ShopPayload::keeper, ComponentSerialization.STREAM_CODEC, ShopPayload::title,
            ComponentSerialization.STREAM_CODEC, ShopPayload::note, Row.STREAM_CODEC.apply(ByteBufCodecs.list()), ShopPayload::sells, Row.STREAM_CODEC.apply(ByteBufCodecs.list()),
            ShopPayload::buys, ShopPayload::new);

    /**
     * @param trend quanto o preço está acima ou abaixo do normal, em %
     * @param left  quantas trocas ainda cabem hoje
     */
    public record Row(int index, ItemStack stack, int price, int trend, int left) {
        static final StreamCodec<RegistryFriendlyByteBuf, Row> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Row::index, ItemStack.STREAM_CODEC, Row::stack, ByteBufCodecs.VAR_INT, Row::price,
                ByteBufCodecs.VAR_INT, Row::trend, ByteBufCodecs.VAR_INT, Row::left, Row::new);
    }

    @Override
    public Type<ShopPayload> type() {
        return TYPE;
    }
}
