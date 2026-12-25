package dev.minesla.rpg.combat;

import io.netty.buffer.ByteBuf;
import java.util.function.IntFunction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;

/** Ações que os clientes precisam mostrar. */
public enum CombatAction {
    ROLL, PARRY, PARRY_SUCCESS, WHIRLWIND, GROUND_SLAM, GROUND_SLAM_IMPACT, STORM_DASH, STORM_DASH_IMPACT;

    private static final IntFunction<CombatAction> BY_ID =
            ByIdMap.continuous(CombatAction::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, CombatAction> STREAM_CODEC =
            ByteBufCodecs.idMapper(BY_ID, CombatAction::ordinal);

    static CombatAction startOf(WeaponSkill skill) {
        return switch (skill) {
            case WHIRLWIND -> WHIRLWIND;
            case GROUND_SLAM -> GROUND_SLAM;
            case STORM_DASH -> STORM_DASH;
        };
    }
}
