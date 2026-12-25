package dev.minesla.rpg.combat.skill;

import dev.minesla.rpg.combat.CombatAction;
import dev.minesla.rpg.combat.CombatService;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Tridente, Investida da Tempestade: avança perfurando os inimigos e termina em uma descarga elétrica. */
public final class StormDashCast extends SkillCast {
    private static final int START = 4;
    private static final int END = 11;
    private static final double SPEED = 1.1;
    private static final float PIERCE_DAMAGE = 1.2F;
    private static final float BURST_DAMAGE = 0.8F;
    private static final double BURST_RADIUS = 3.0;

    private final Set<LivingEntity> pierced = new HashSet<>();
    private Vec3 direction = Vec3.ZERO;

    @Override
    protected boolean tick(ServerPlayer player, int age) {
        if (age < START) {
            particles(player, ParticleTypes.ELECTRIC_SPARK, player.getEyePosition(), 4, 0.4, 0.1);
            return true;
        }
        if (age == START) {
            // Limita a subida e a descida para não virar um modo de voar nem enterrar o jogador.
            direction = Vec3.directionFromRotation(Mth.clamp(player.getXRot(), -25, 15), player.getYRot());
            CombatService.sound(player, SoundEvents.TRIDENT_RIPTIDE_2.value(), 0.9F, 1.2F);
        }
        if (age < END) {
            launch(player, direction.scale(SPEED));
            pierce(player);
            return true;
        }
        burst(player);
        return false;
    }

    private void pierce(ServerPlayer player) {
        particles(player, ParticleTypes.ELECTRIC_SPARK, player.position().add(0, 1, 0), 14, 0.35, 0.3);
        for (LivingEntity target : targets(player, player.getBoundingBox().inflate(1.1, 0.4, 1.1)
                .expandTowards(direction.scale(1.5)))) {
            if (pierced.add(target) && hit(player, target, PIERCE_DAMAGE)) {
                pushAway(player.position().subtract(direction), target, 0.5, 0.25);
            }
        }
    }

    private void burst(ServerPlayer player) {
        launch(player, direction.multiply(0.25, 0, 0.25));
        Vec3 center = player.position().add(direction.multiply(1.2, 0, 1.2));
        for (LivingEntity target : targets(player, player.getBoundingBox().inflate(BURST_RADIUS + 1, 1, BURST_RADIUS + 1))) {
            if (target.position().distanceTo(center) <= BURST_RADIUS && hit(player, target, BURST_DAMAGE)) {
                pushAway(center, target, 0.4, 0.35);
                pierced.add(target);
            }
        }
        if (!pierced.isEmpty()) {
            wearWeapon(player, 2);
        }
        CombatService.broadcast(player, CombatAction.STORM_DASH_IMPACT, player.getYRot());
        CombatService.sound(player, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.7F, 1.3F);
        CombatService.sound(player, SoundEvents.TRIDENT_THUNDER.value(), 0.5F, 1.5F);
        particles(player, ParticleTypes.ELECTRIC_SPARK, center.add(0, 0.8, 0), 60, 0.9, 0.6);
        ring(player, ParticleTypes.ELECTRIC_SPARK, center.add(0, 0.2, 0), 1.5, 32);
        // Um pouco à frente, para o jogador não cair no buraco que acabou de abrir.
        BlockPos ground = TerrainBreaker.groundBelow(player.level(),
                player.position().add(direction.multiply(2.6, 0, 2.6)));
        if (ground != null) {
            TerrainBreaker.crater(player, ground, 1.2, 2.6);
        }
    }
}
