package dev.minesla.rpg.combat.skill;

import dev.minesla.rpg.combat.CombatService;
import dev.minesla.rpg.entity.Hazard;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Ressaca: a âncora fisga quem está à frente, puxa para perto e cai em cima, erguendo gêiseres. */
public final class UndertowCast extends SkillCast {
    private static final int HOOK = 5;
    private static final int IMPACT = 14;
    private static final double REACH = 14;
    private static final double RADIUS = 4.5;

    @Override
    protected boolean tick(ServerPlayer player, int age) {
        if (age == HOOK) {
            Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
            for (LivingEntity target : targets(player, player.getBoundingBox().inflate(REACH, 3, REACH))) {
                Vec3 way = target.position().subtract(player.position());
                double away = way.horizontalDistance();
                if (away > 3 && away <= REACH && way.multiply(1, 0, 1).normalize().dot(look) > 0.75) {
                    pushAway(target.position().add(way), target, Math.min(2.4, away * 0.19), 0.3);
                    particles(player, ParticleTypes.CRIT, target.getBoundingBox().getCenter(), 10, 0.3, 0.1);
                }
            }
            for (int i = 1; i <= REACH; i++) {
                particles(player, ParticleTypes.SPLASH, player.position().add(0, 1, 0).add(look.scale(i)), 6, 0.2, 0.05);
            }
            CombatService.sound(player, SoundEvents.CHAIN_PLACE, 1.6F, 0.6F);
            CombatService.sound(player, SoundEvents.TRIDENT_THROW.value(), 1.2F, 0.7F);
        }
        if (age < IMPACT) {
            return true;
        }
        Vec3 center = groundAhead(player, 0, 2.5);
        for (LivingEntity target : enemies(player, AABB.ofSize(center, RADIUS * 2, 5, RADIUS * 2))) {
            if (target.position().subtract(center).horizontalDistance() <= RADIUS && hit(player, target, 1.7F)) {
                pushAway(center, target, 0.2, 0.7);
            }
        }
        for (int i = -1; i <= 1; i++) {
            Hazard.spawn(player, Hazard.Kind.GEYSER, groundAhead(player, i * 28, 5.5), 4 + Math.abs(i) * 3, power(player) * 0.7F);
        }
        wearWeapon(player, 2);
        impact(player, center, 1.3F, 5, 0x3CD8C0);
        particles(player, ParticleTypes.SPLASH, center.add(0, 0.5, 0), 80, 1.6, 0.2);
        CombatService.sound(player, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.4F, 0.6F);
        CombatService.sound(player, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.2F, 0.7F);
        return false;
    }
}
