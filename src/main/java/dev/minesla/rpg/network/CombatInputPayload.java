package dev.minesla.rpg.network;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.combat.CombatService;
import io.netty.buffer.ByteBuf;
import java.util.function.IntFunction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ByIdMap;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Tecla de combate apertada pelo jogador. O servidor decide se a ação acontece.
 *
 * @param yaw direção do roll; ignorada nas outras ações
 */
public record CombatInputPayload(Key key, float yaw) implements CustomPacketPayload {
    public enum Key {
        ROLL, PARRY, SKILL;

        private static final IntFunction<Key> BY_ID =
                ByIdMap.continuous(Key::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    }

    public static final Type<CombatInputPayload> TYPE = new Type<>(Minesla.id("combat_input"));
    public static final StreamCodec<ByteBuf, CombatInputPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.idMapper(Key.BY_ID, Key::ordinal), CombatInputPayload::key,
            ByteBufCodecs.FLOAT, CombatInputPayload::yaw,
            CombatInputPayload::new);

    @Override
    public Type<CombatInputPayload> type() {
        return TYPE;
    }

    public void handle(IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            switch (key) {
                case ROLL -> CombatService.roll(player, yaw);
                case PARRY -> CombatService.parry(player);
                case SKILL -> CombatService.useSkill(player);
            }
        }
    }
}
