package dev.minesla.rpg.combat;

import io.netty.buffer.ByteBuf;
import java.util.function.IntFunction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import org.jetbrains.annotations.Nullable;

/** Ações que os clientes precisam mostrar. */
public enum CombatAction {
    ROLL, PARRY, PARRY_SUCCESS,
    WHIRLWIND(WeaponSkill.WHIRLWIND), GROUND_SLAM(WeaponSkill.GROUND_SLAM), STORM_DASH(WeaponSkill.STORM_DASH),
    BACKSTAB(WeaponSkill.BACKSTAB), BLADE_RUSH(WeaponSkill.BLADE_RUSH), FISSURE(WeaponSkill.FISSURE),
    QUAKE(WeaponSkill.QUAKE), SWORD_WAVE(WeaponSkill.SWORD_WAVE), IMPALE(WeaponSkill.IMPALE), REAP(WeaponSkill.REAP),
    KINGS_RUIN(WeaponSkill.KINGS_RUIN), ARCANE_GAZE(WeaponSkill.ARCANE_GAZE), ARCANE_BLADE(WeaponSkill.ARCANE_BLADE),
    FORGE_HEART(WeaponSkill.FORGE_HEART), ASH_HARVEST(WeaponSkill.ASH_HARVEST), RITUAL(WeaponSkill.RITUAL),
    HORIZON(WeaponSkill.HORIZON), VOID_RIFT(WeaponSkill.VOID_RIFT), ASTRAL_FANGS(WeaponSkill.ASTRAL_FANGS),
    DRAGON_BREATH(WeaponSkill.DRAGON_BREATH), UNDERTOW(WeaponSkill.UNDERTOW),
    GROUND_SLAM_IMPACT, STORM_DASH_IMPACT, FISSURE_IMPACT, QUAKE_IMPACT, SWORD_WAVE_RELEASE, VOID_STEP;

    private static final IntFunction<CombatAction> BY_ID =
            ByIdMap.continuous(CombatAction::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, CombatAction> STREAM_CODEC =
            ByteBufCodecs.idMapper(BY_ID, CombatAction::ordinal);

    private final @Nullable WeaponSkill skill;

    CombatAction() {
        this(null);
    }

    CombatAction(@Nullable WeaponSkill skill) {
        this.skill = skill;
    }

    /** A habilidade que começa com esta ação, se houver. */
    public @Nullable WeaponSkill skill() {
        return skill;
    }

    static CombatAction startOf(WeaponSkill skill) {
        return valueOf(skill.name());
    }
}
