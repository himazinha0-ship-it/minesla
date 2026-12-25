package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.magic.MagicService;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** O jogador escolheu uma magia na roda. */
public record SelectSpellPayload(int index) implements CustomPacketPayload {
    public static final Type<SelectSpellPayload> TYPE = new Type<>(Minesla.id("select_spell"));
    public static final StreamCodec<ByteBuf, SelectSpellPayload> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(SelectSpellPayload::new, SelectSpellPayload::index);

    void handle(IPayloadContext context) {
        MagicService.select((ServerPlayer) context.player(), index);
    }

    @Override
    public Type<SelectSpellPayload> type() {
        return TYPE;
    }
}
