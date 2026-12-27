package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.kingdom.guild.Quest;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/** Abre ou atualiza o balcão da guilda. {@code trial} é o teste disponível, ou vazio. */
public record GuildPayload(int clerk, String country, List<Quest> offers, List<String> ready, String trial, Desk desk) implements CustomPacketPayload {
    public static final Type<GuildPayload> TYPE = new Type<>(Minesla.id("guild"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GuildPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, GuildPayload::clerk, ByteBufCodecs.STRING_UTF8, GuildPayload::country,
            Quest.STREAM_CODEC.apply(ByteBufCodecs.list()), GuildPayload::offers, ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), GuildPayload::ready,
            ByteBufCodecs.STRING_UTF8, GuildPayload::trial, Desk.STREAM_CODEC, GuildPayload::desk, GuildPayload::new);

    /**
     * @param rewardsLeft prêmios que ainda dá para receber hoje
     * @param daysLeft dias até a guilda zerar o que já comprou
     * @param lots se só compra em lotes, como na capital
     */
    public record Desk(int rewardsLeft, int daysLeft, boolean lots, List<Sale> sales) {
        static final StreamCodec<RegistryFriendlyByteBuf, Desk> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Desk::rewardsLeft,
                ByteBufCodecs.VAR_INT, Desk::daysLeft, ByteBufCodecs.BOOL, Desk::lots, Sale.STREAM_CODEC.apply(ByteBufCodecs.list()), Desk::sales, Desk::new);
    }

    /**
     * Algo que a guilda compra.
     *
     * @param held quantos o jogador tem
     * @param left quantos ela ainda compra esta semana: lotes na capital, unidades nas outras
     * @param amounts as quantidades oferecidas, com o preço de cada uma em {@code prices}
     */
    public record Sale(String id, ItemStack icon, int held, int left, List<Integer> amounts, List<Integer> prices) {
        static final StreamCodec<RegistryFriendlyByteBuf, Sale> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Sale::id,
                ItemStack.STREAM_CODEC, Sale::icon, ByteBufCodecs.VAR_INT, Sale::held, ByteBufCodecs.VAR_INT, Sale::left,
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Sale::amounts, ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Sale::prices, Sale::new);

        public boolean ready(int offer, boolean lots) {
            return held >= amounts.get(offer) && left >= (lots ? 1 : amounts.get(offer));
        }
    }

    @Override
    public Type<GuildPayload> type() {
        return TYPE;
    }
}
