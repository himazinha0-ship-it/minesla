package dev.minesla.rpg.combat.skill;

import dev.minesla.rpg.combat.CombatService;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Lança, Empalar: corre com a ponta à frente, arrasta os inimigos e termina com um empurrão. */
public final class ImpaleCast extends SkillCast {
    private static final int START = 3;
    private static final int END = 11;
    private static final double SPEED = 0.95;
    private static final float PIERCE = 1.1F;
    private static final float FINISH = 1.0F;

    private final Set<LivingEntity> pierced = new HashSet<>();
    private Vec3 direction = Vec3.ZERO;

    @Override
    protected boolean tick(ServerPlayer player, int age) {
        if (age < START) {
            return true;
        }
        if (age == START) {
            direction = Vec3.directionFromRotation(0, player.getYRot());
            CombatService.sound(player, SoundEvents.TRIDENT_THROW.value(), 1.0F, 0.8F);
        }
        if (age < END) {
            launch(player, direction.scale(SPEED).add(0, Math.min(0, player.getDeltaMovement().y), 0));
            Vec3 tip = player.position().add(direction.scale(2)).add(0, 1, 0);
            particles(player, ParticleTypes.CRIT, tip, 8, 0.2, 0.2);
            for (LivingEntity target : targets(player, player.getBoundingBox().inflate(0.9, 0.3, 0.9)
                    .expandTowards(direction.scale(2.4)))) {
                if (pierced.add(target)) {
                    hit(player, target, PIERCE);
                }
                // Presos na ponta: andam junto com o jogador.
                pushAway(player.position().subtract(direction), target, 0.35, 0.03);
            }
            return true;
        }
        launch(player, direction.scale(0.1));
        for (LivingEntity target : pierced) {
            if (target.isAlive() && target.distanceTo(player) < 5 && hit(player, target, FINISH)) {
                pushAway(player.position(), target, 1.4, 0.35);
            }
        }
        if (!pierced.isEmpty()) {
            wearWeapon(player, 2);
            CombatService.sound(player, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.2F, 0.8F);
        }
        ring(player, ParticleTypes.CLOUD, player.position().add(direction.scale(2)).add(0, 1, 0), 0.4, 12);
        return false;
    }
}
