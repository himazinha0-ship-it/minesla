package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** O dano que o jogador causou neste tick, somado por alvo. */
public record DamageDealtPayload(List<Hit> hits) implements CustomPacketPayload {
    public static final int NORMAL = 0;
    public static final int CRITICAL = 1;
    public static final int MAGIC = 2;

    public record Hit(int target, float amount, int style) {
        static final StreamCodec<ByteBuf, Hit> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Hit::target,
                ByteBufCodecs.FLOAT, Hit::amount, ByteBufCodecs.VAR_INT, Hit::style, Hit::new);
    }

    public static final Type<DamageDealtPayload> TYPE = new Type<>(Minesla.id("damage_dealt"));
    public static final StreamCodec<ByteBuf, DamageDealtPayload> STREAM_CODEC =
            Hit.STREAM_CODEC.apply(ByteBufCodecs.list()).map(DamageDealtPayload::new, DamageDealtPayload::hits);

    @Override
    public Type<DamageDealtPayload> type() {
        return TYPE;
    }
}
