package dev.minesla.rpg.combat.skill;

import dev.minesla.rpg.combat.CombatService;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Espada, Redemoinho: três giros que acertam tudo em volta e cortam plantas, folhas e teias. */
public final class WhirlwindCast extends SkillCast {
    private static final double RADIUS = 3.5;
    private static final int[] SPINS = {3, 7, 11};
    private static final float DAMAGE = 0.7F;

    @Override
    protected boolean tick(ServerPlayer player, int age) {
        for (int spin : SPINS) {
            if (age == spin) {
                spin(player, spin == SPINS[SPINS.length - 1]);
            }
        }
        return age < SPINS[SPINS.length - 1];
    }

    private static void spin(ServerPlayer player, boolean last) {
        Vec3 center = player.position().add(0, 1, 0);
        boolean hitAny = false;
        for (LivingEntity target : targets(player, player.getBoundingBox().inflate(RADIUS, 0.8, RADIUS))) {
            if (target.distanceTo(player) <= RADIUS + target.getBbWidth() / 2 && hit(player, target, DAMAGE)) {
                pushAway(player.position(), target, last ? 0.7 : 0.05, last ? 0.3 : 0.05);
                hitAny = true;
            }
        }
        CombatService.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, last ? 0.8F : 1.1F);
        ring(player, ParticleTypes.CLOUD, center.subtract(0, 0.8, 0), 1.2, 12);
        ring(player, ParticleTypes.CRIT, center, 2.4, 16);
        if (last) {
            TerrainBreaker.cutPlants(player, player.blockPosition(), (int) RADIUS);
            if (hitAny) {
                wearWeapon(player, 2);
            }
        }
    }
}
