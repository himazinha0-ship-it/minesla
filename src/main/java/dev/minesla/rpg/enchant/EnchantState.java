package dev.minesla.rpg.enchant;

/** Contagens dos encantamentos na luta atual. Só existe no servidor e não é salvo. */
public final class EnchantState {
    static final int NEVER = -100_000;

    int fury;
    int lastHit = NEVER;
    int lastFight = NEVER;
    int nextHeal;
    int nextBreath;
    int nextShield;
    int counterUntil;
    int meteorHits;
    int nextMeteor;
}
