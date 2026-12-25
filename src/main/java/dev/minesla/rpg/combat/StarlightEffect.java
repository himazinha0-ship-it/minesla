package dev.minesla.rpg.combat;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/** Veneno de luz: fere a cada meio segundo e, ao contrário do veneno comum, pode matar. */
public final class StarlightEffect extends MobEffect {
    private static final int INTERVAL = 10;

    public StarlightEffect() {
        super(MobEffectCategory.HARMFUL, 0x9CC8FF);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % INTERVAL == 0;
    }

    @Override
    public boolean applyEffectTick(LivingEntity target, int amplifier) {
        int blocked = target.invulnerableTime;
        target.invulnerableTime = 0;
        target.hurt(target.damageSources().magic(), 1 + amplifier);
        // O veneno não atrapalha nem ajuda os golpes seguintes.
        target.invulnerableTime = blocked;
        return true;
    }
}
