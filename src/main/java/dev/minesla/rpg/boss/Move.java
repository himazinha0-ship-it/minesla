package dev.minesla.rpg.boss;

import net.minecraft.world.entity.LivingEntity;

/**
 * Um golpe de boss.
 *
 * @param animation nome da animação, que dura {@code length} ticks
 * @param lock      tick em que o boss para de seguir o alvo com o corpo, o que dá tempo de desviar
 * @param cooldown  ticks até poder repetir
 * @param min       distância mínima do alvo
 * @param max       distância máxima do alvo
 * @param phase     estágio em que o golpe aparece
 */
public record Move(String animation, int length, int lock, int cooldown, double min, double max, int phase, Action action) {
    @FunctionalInterface
    public interface Action {
        void tick(BossEntity boss, LivingEntity target, int age);
    }
}
