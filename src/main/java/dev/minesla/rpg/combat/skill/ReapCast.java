package dev.minesla.rpg.combat.skill;

import dev.minesla.rpg.combat.CombatService;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Foice, Colheita: puxa os inimigos em volta, corta todos e recupera vida por alvo atingido. */
public final class ReapCast extends SkillCast {
    private static final double RADIUS = 6.5;
    private static final int PULL = 3;
    private static final int CUT = 9;
    private static final float DAMAGE = 1.6F;
    /** Fração da vida máxima recuperada por alvo. O limite evita ficar imortal no meio de um bando. */
    private static final float HEAL = 0.05F;
    private static final int MAX_HEALS = 5;

    @Override
    protected boolean tick(ServerPlayer player, int age) {
        if (age == PULL) {
            for (LivingEntity target : targets(player, player.getBoundingBox().inflate(RADIUS, 1, RADIUS))) {
                Vec3 away = target.position().subtract(player.position());
                if (away.horizontalDistance() > 2.5 && away.horizontalDistance() <= RADIUS) {
                    pushAway(target.position().add(away), target, Math.min(1.1, away.horizontalDistance() * 0.2), 0.15);
                    particles(player, ParticleTypes.SOUL, target.getBoundingBox().getCenter(), 6, 0.2, 0.02);
                }
            }
            CombatService.sound(player, SoundEvents.SOUL_ESCAPE.value(), 1.5F, 0.6F);
        }
        if (age < CUT) {
            return true;
        }
        int hits = 0;
        for (LivingEntity target : targets(player, player.getBoundingBox().inflate(4, 1, 4))) {
            if (target.distanceTo(player) <= 4 + target.getBbWidth() / 2 && hit(player, target, DAMAGE)) {
                hits++;
                particles(player, ParticleTypes.SCULK_SOUL, target.getBoundingBox().getCenter(), 8, 0.2, 0.05);
            }
        }
        CombatService.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.6F);
        TerrainBreaker.cutPlants(player, player.blockPosition(), 4);
        if (hits > 0) {
            player.heal(player.getMaxHealth() * HEAL * Math.min(hits, MAX_HEALS));
            particles(player, ParticleTypes.HEART, player.position().add(0, 1.6, 0), Math.min(hits, MAX_HEALS), 0.4, 0);
            wearWeapon(player, 2);
        }
        return false;
    }
}
