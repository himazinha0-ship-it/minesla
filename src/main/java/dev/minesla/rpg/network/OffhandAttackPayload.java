package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.combat.OffhandCombat;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Golpe da mão secundária. {@code target} é o id da entidade na mira, ou {@link #MISS}. */
public record OffhandAttackPayload(int target) implements CustomPacketPayload {
    public static final int MISS = -1;
    public static final Type<OffhandAttackPayload> TYPE = new Type<>(Minesla.id("offhand_attack"));
    public static final StreamCodec<ByteBuf, OffhandAttackPayload> STREAM_CODEC =
            ByteBufCodecs.INT.map(OffhandAttackPayload::new, OffhandAttackPayload::target);

    @Override
    public Type<OffhandAttackPayload> type() {
        return TYPE;
    }

    public void handle(IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            OffhandCombat.attack(player, target == MISS ? null : player.level().getEntity(target));
        }
    }
}
