package dev.minesla.rpg.combat;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/** Impede de agir (ver {@code LivingEntityMixin}) e de causar dano corpo a corpo (ver {@link CombatEvents}). */
public final class StunnedEffect extends MobEffect {
    public StunnedEffect() {
        super(MobEffectCategory.HARMFUL, 0xFFE27A);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    /** Estrelas girando em volta da cabeça. */
    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level() instanceof ServerLevel level) {
            double angle = entity.tickCount * 0.6;
            double radius = entity.getBbWidth() * 0.6;
            double y = entity.getY() + entity.getBbHeight() + 0.15;
            for (int side = -1; side <= 1; side += 2) {
                level.sendParticles(ParticleTypes.CRIT, entity.getX() + Math.cos(angle) * radius * side, y,
                        entity.getZ() + Math.sin(angle) * radius * side, 1, 0, 0, 0, 0);
            }
        }
        return true;
    }
}
