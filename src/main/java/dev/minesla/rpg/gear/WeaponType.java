package dev.minesla.rpg.gear;

import java.util.Locale;

/**
 * Os oito tipos de arma.
 *
 * <p>Dano com um metal: 1 (mão) + {@code base} + bônus do metal x {@code scaling}. {@code reach} soma ao alcance.
 */
public enum WeaponType {
    SWORD(3.0F, 1.0F, 1.6F, 0.0F, true),
    DAGGER(1.5F, 0.7F, 2.6F, -0.5F, true),
    KATANA(2.5F, 1.0F, 1.9F, 0.25F, true),
    BATTLE_AXE(5.5F, 1.1F, 1.0F, 0.0F, true),
    HAMMER(8.0F, 1.5F, 0.75F, 0.25F, false),
    GREATSWORD(6.5F, 1.4F, 0.95F, 1.0F, false),
    SPEAR(3.0F, 1.0F, 1.4F, 1.75F, false),
    SCYTHE(4.5F, 1.2F, 1.15F, 0.75F, false);

    private final String id = name().toLowerCase(Locale.ROOT);
    private final float base;
    private final float scaling;
    private final float speed;
    private final float reach;
    private final boolean oneHanded;

    WeaponType(float base, float scaling, float speed, float reach, boolean oneHanded) {
        this.base = base;
        this.scaling = scaling;
        this.speed = speed;
        this.reach = reach;
        this.oneHanded = oneHanded;
    }

    public String id() {
        return id;
    }

    public boolean oneHanded() {
        return oneHanded;
    }

    float damageBonus(OreMaterial material) {
        return base + material.tier().getAttackDamageBonus() * scaling;
    }

    float speed() {
        return speed;
    }

    float reach() {
        return reach;
    }

    /** Lâminas largas acertam os inimigos ao lado do alvo no golpe comum. */
    boolean sweeps() {
        return this == SWORD || this == KATANA || this == GREATSWORD || this == SCYTHE;
    }

    boolean breaksShields() {
        return this == BATTLE_AXE || this == HAMMER;
    }
}
