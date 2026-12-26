package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.kingdom.guild.Quest;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Abre ou atualiza o balcão da guilda. {@code trial} é o teste disponível, ou vazio. */
public record GuildPayload(int clerk, String country, List<Quest> offers, List<String> ready, String trial, int rewardsLeft) implements CustomPacketPayload {
    public static final Type<GuildPayload> TYPE = new Type<>(Minesla.id("guild"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GuildPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, GuildPayload::clerk, ByteBufCodecs.STRING_UTF8, GuildPayload::country,
            Quest.STREAM_CODEC.apply(ByteBufCodecs.list()), GuildPayload::offers, ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), GuildPayload::ready,
            ByteBufCodecs.STRING_UTF8, GuildPayload::trial, ByteBufCodecs.VAR_INT, GuildPayload::rewardsLeft, GuildPayload::new);

    @Override
    public Type<GuildPayload> type() {
        return TYPE;
    }
}
