package dev.minesla.rpg.kingdom.wild;

import net.minecraft.world.entity.LivingEntity;

/**
 * Um golpe de bicho ou monstro dos reinos. Os campos são os mesmos de {@link dev.minesla.rpg.mob.MobAttack}.
 *
 * @param lock tick em que ele para de girar para o alvo, um pouco antes do impacto
 */
public record WildAttack(String animation, int length, int lock, int cooldown, double min, double max, Action action) {
    @FunctionalInterface
    public interface Action {
        void tick(WildFight fight, LivingEntity target, int age);
    }
}
