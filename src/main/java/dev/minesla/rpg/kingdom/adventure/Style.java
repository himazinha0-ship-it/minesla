package dev.minesla.rpg.kingdom.adventure;

import dev.minesla.rpg.entity.BossShot;
import dev.minesla.rpg.entity.Hazard;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Como uma pessoa luta. */
public enum Style {
    WARRIOR(2.4, 0xE8EEF4, Moves.slash(2.6, 1), Moves.lunge(8, 1.2F), Moves.slam(1.4F)),
    GUARDIAN(2.4, 0xB8D0F0, Moves.slash(2.5, 0.95F), Moves.guard(), Moves.slam(1.2F)),
    BERSERKER(2.6, 0xFF7A5A, Moves.slash(2.8, 1.1F), Moves.spin(3, 0.7F), Moves.leapSlam(1.6F)),
    DUELIST(2.2, 0xF4E8B0, Moves.flurry(3, 0.5F), Moves.lunge(9, 1.1F), Moves.retreat()),
    LANCER(3.4, 0xFFE07A, Moves.slash(3.5, 0.95F), Moves.lunge(10, 1.4F), Moves.spin(2, 0.7F)),
    ROGUE(2, 0xB48CFF, Moves.flurry(3, 0.45F), Moves.ambush(1.5F), Moves.smoke()),
    ARCHER(12, 0xC8E8A0, Moves.arrow(1), Moves.volley(3, 0.7F), Moves.retreat()),
    FIRE_MAGE(10, 0xFF7A1E, Moves.bolt(BossShot.Kind.FIRE, 1), Moves.mark(Hazard.Kind.FIRE_PILLAR, 2, 1.1F), Moves.retreat()),
    ICE_MAGE(10, 0x6FD0FF, Moves.bolt(BossShot.Kind.ICE, 1), Moves.fan(BossShot.Kind.ICE, 3, 12, 0.7F), Moves.retreat()),
    STORM_MAGE(10, 0xFFE23C, Moves.bolt(BossShot.Kind.LIGHTNING, 1), Moves.fan(BossShot.Kind.LIGHTNING, 3, 14, 0.7F), Moves.retreat()),
    VOID_MAGE(9, 0xA340F0, Moves.bolt(BossShot.Kind.VOID, 1), Moves.mark(Hazard.Kind.ARCANE_RUNE, 3, 0.9F), Moves.retreat()),
    CLERIC(8, 0x9FE8C0, Moves.bolt(BossShot.Kind.STAR, 0.85F), Moves.heal(0.2F), Moves.mark(Hazard.Kind.STAR, 1, 1.1F));

    /** Distância a que gosta de ficar do alvo. */
    final double range;
    /** Cor do rastro da arma. */
    final int color;
    private final List<FightMove> moves;

    Style(double range, int color, FightMove... moves) {
        this.range = range;
        this.color = color;
        this.moves = List.of(moves);
    }

    /** Se veste as armaduras de quem conjura. */
    boolean isMagic() {
        return this == FIRE_MAGE || this == ICE_MAGE || this == STORM_MAGE || this == VOID_MAGE || this == CLERIC;
    }

    List<FightMove> moves() {
        return moves;
    }

    public Component displayName() {
        return Component.translatable("style.minesla." + name().toLowerCase(Locale.ROOT));
    }
}
