package dev.minesla.rpg.combat.skill;

import dev.minesla.rpg.combat.CombatService;
import dev.minesla.rpg.entity.Hazard;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Ceifadora de Cinzas: um arco largo que deixa cinzas queimando no chão. */
public final class AshHarvestCast extends SkillCast {
    private static final int IMPACT = 7;
    private static final double RANGE = 5;

    @Override
    protected boolean tick(ServerPlayer player, int age) {
        if (age < IMPACT) {
            return true;
        }
        Vec3 forward = Vec3.directionFromRotation(0, player.getYRot());
        for (LivingEntity target : targets(player, player.getBoundingBox().inflate(RANGE, 1.5, RANGE))) {
            Vec3 way = target.position().subtract(player.position()).multiply(1, 0, 1);
            if (way.length() <= RANGE + target.getBbWidth() / 2 && way.normalize().dot(forward) > -0.3 && hit(player, target, 1.5F)) {
                pushAway(player.position(), target, 0.35, 0.2);
                target.igniteForSeconds(4);
            }
        }
        for (int turn = -90; turn <= 90; turn += 30) {
            Hazard.spawn(player, Hazard.Kind.ASH, groundAhead(player, turn, 3.6), 3 + Math.abs(turn) / 30, power(player) * 0.25F);
        }
        wearWeapon(player, 1);
        particles(player, ParticleTypes.FLAME, player.position().add(forward.scale(2)).add(0, 1, 0), 40, 1.4, 0.05);
        CombatService.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.6F);
        CombatService.sound(player, SoundEvents.FIRECHARGE_USE, 0.9F, 0.7F);
        return false;
    }
}
