package dev.minesla.rpg.kingdom.adventure;

import dev.minesla.rpg.kingdom.people.Gesture;
import net.minecraft.world.entity.LivingEntity;

/**
 * Um golpe de {@link Fighter}.
 *
 * @param pose     o aviso, que o jogador vê antes do golpe
 * @param length   ticks do começo ao fim
 * @param hit      tick do impacto; até ele, quem ataca acompanha o alvo com o corpo
 * @param cooldown ticks até poder repetir, depois do fim
 * @param min      distância mínima do alvo para começar
 */
public record FightMove(Gesture pose, int length, int hit, int cooldown, double min, double max, Action action) {
    @FunctionalInterface
    public interface Action {
        void tick(Fighter fighter, LivingEntity target, int age);
    }
}
