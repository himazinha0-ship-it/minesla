package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.combat.CombatAction;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Avisa quem está por perto, e o próprio jogador, que uma ação de combate aconteceu. */
public record CombatActionPayload(int player, CombatAction action, float yaw) implements CustomPacketPayload {
    public static final Type<CombatActionPayload> TYPE = new Type<>(Minesla.id("combat_action"));
    public static final StreamCodec<ByteBuf, CombatActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CombatActionPayload::player,
            CombatAction.STREAM_CODEC, CombatActionPayload::action,
            ByteBufCodecs.FLOAT, CombatActionPayload::yaw,
            CombatActionPayload::new);

    @Override
    public Type<CombatActionPayload> type() {
        return TYPE;
    }
}
