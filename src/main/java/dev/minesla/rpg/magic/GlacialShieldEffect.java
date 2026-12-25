package dev.minesla.rpg.magic;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/** Lascas de gelo girando em volta de quem está protegido. A proteção em si fica em {@code GearEvents}. */
public final class GlacialShieldEffect extends MobEffect {
    public GlacialShieldEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x6FD0FF);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level() instanceof ServerLevel level) {
            for (int i = 0; i < 3; i++) {
                double angle = entity.tickCount * 0.35 + i * Math.PI * 2 / 3;
                level.sendParticles(ParticleTypes.SNOWFLAKE, entity.getX() + Math.cos(angle) * 0.95,
                        entity.getY() + 0.9 + Math.sin(entity.tickCount * 0.12 + i) * 0.5,
                        entity.getZ() + Math.sin(angle) * 0.95, 1, 0, 0, 0, 0);
            }
        }
        return true;
    }
}
