package dev.minesla.rpg.combat;

import dev.minesla.rpg.combat.skill.SkillCast;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/** O que o jogador está fazendo agora em combate. Só existe no servidor e não é salvo. */
public final class CombatState {
    static final int NEVER = -1000;

    int rollStart = NEVER;
    int parryStart = NEVER;
    /** Verdadeiro depois do primeiro golpe defendido pelo parry atual. */
    boolean parryRewarded;
    int busyUntil = NEVER;
    int offhandAttackAt = NEVER;
    /** Verdadeiro enquanto o golpe da mão secundária está sendo aplicado. */
    boolean offhandAttacking;
    /** O próximo acerto será crítico. */
    boolean forcedCritical;
    /** Se o último acerto foi crítico. */
    boolean critical;
    @Nullable SkillCast cast;
    /** A repetição de uma magia, do encantamento Eco. */
    @Nullable SkillCast echo;
    int echoAt;

    private int hits;
    private int spells;

    /** @return se este é o terceiro golpe seguido */
    public boolean countHit() {
        return ++hits % 3 == 0;
    }

    /** @return se esta é a terceira magia seguida */
    public boolean countSpell() {
        return ++spells % 3 == 0;
    }

    boolean busy(Player player) {
        return player.tickCount < busyUntil;
    }

    boolean rolling(Player player) {
        return player.tickCount - rollStart < CombatService.ROLL_TICKS;
    }
}
