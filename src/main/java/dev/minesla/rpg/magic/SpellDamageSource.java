package dev.minesla.rpg.magic;

import net.minecraft.core.Holder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/** O dano de uma magia de jogador, que lembra a escola para as fraquezas das criaturas. */
public final class SpellDamageSource extends DamageSource {
    private final @Nullable School school;

    SpellDamageSource(Holder<DamageType> type, Entity direct, Entity caster, @Nullable School school) {
        super(type, direct, caster);
        this.school = school;
    }

    public @Nullable School school() {
        return school;
    }
}
