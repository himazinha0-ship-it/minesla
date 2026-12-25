package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.backpack.BackpackItem;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** O jogador apertou a tecla da mochila. O servidor escolhe qual abrir. */
public record OpenBackpackPayload() implements CustomPacketPayload {
    public static final Type<OpenBackpackPayload> TYPE = new Type<>(Minesla.id("open_backpack"));
    public static final StreamCodec<ByteBuf, OpenBackpackPayload> STREAM_CODEC = StreamCodec.unit(new OpenBackpackPayload());

    void handle(IPayloadContext context) {
        BackpackItem.openAny((ServerPlayer) context.player());
    }

    @Override
    public Type<OpenBackpackPayload> type() {
        return TYPE;
    }
}
