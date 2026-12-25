package dev.minesla.rpg.mob;

import net.minecraft.world.entity.LivingEntity;

/**
 * Um golpe de mob de dungeon.
 *
 * @param animation nome da animação, que dura {@code length} ticks
 * @param lock      tick em que o mob para de girar para o alvo; o golpe acerta logo depois, o que dá tempo de desviar
 * @param cooldown  ticks até poder repetir
 * @param min       distância mínima do alvo
 * @param max       distância máxima do alvo
 */
public record MobAttack(String animation, int length, int lock, int cooldown, double min, double max, Action action) {
    @FunctionalInterface
    public interface Action {
        void tick(DungeonMob mob, LivingEntity target, int age);
    }
}
