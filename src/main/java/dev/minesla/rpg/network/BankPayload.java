package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Abre o balcão do banco. Os valores já estão na jornada do jogador. */
public record BankPayload(int banker, String name) implements CustomPacketPayload {
    public static final Type<BankPayload> TYPE = new Type<>(Minesla.id("bank"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BankPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BankPayload::banker, ByteBufCodecs.STRING_UTF8, BankPayload::name, BankPayload::new);

    @Override
    public Type<BankPayload> type() {
        return TYPE;
    }
}
