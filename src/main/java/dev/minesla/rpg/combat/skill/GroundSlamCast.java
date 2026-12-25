package dev.minesla.rpg.combat.skill;

import dev.minesla.rpg.combat.CombatAction;
import dev.minesla.rpg.combat.CombatService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Machado, Quebra-Terra: salta e racha o chão à frente, jogando inimigos e blocos para cima. */
public final class GroundSlamCast extends SkillCast {
    private static final int JUMP = 2;
    private static final int IMPACT = 12;
    /** Em uma descida, espera o jogador tocar o chão, mas não para sempre. */
    private static final int LATEST_IMPACT = 20;
    private static final double REACH = 2.2;
    private static final double RADIUS = 4.0;
    private static final float CENTER_DAMAGE = 1.8F;
    private static final float EDGE_DAMAGE = 0.9F;

    @Override
    protected boolean tick(ServerPlayer player, int age) {
        if (age == JUMP) {
            Vec3 forward = Vec3.directionFromRotation(0, player.getYRot());
            launch(player, new Vec3(forward.x * 0.35, 0.38, forward.z * 0.35));
        }
        if (age < IMPACT || !player.onGround() && age < LATEST_IMPACT) {
            return true;
        }
        impact(player);
        return false;
    }

    private static void impact(ServerPlayer player) {
        player.fallDistance = 0;
        Vec3 center = player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(REACH));
        boolean hitAny = false;
        for (LivingEntity target : targets(player, AABB.ofSize(center, RADIUS * 2, 5, RADIUS * 2))) {
            double distance = target.position().subtract(center).horizontalDistance();
            if (distance > RADIUS) {
                continue;
            }
            float falloff = (float) (distance / RADIUS);
            if (hit(player, target, CENTER_DAMAGE + (EDGE_DAMAGE - CENTER_DAMAGE) * falloff)) {
                pushAway(center, target, 0.35, 0.65 - 0.3 * falloff);
                hitAny = true;
            }
        }
        if (hitAny) {
            wearWeapon(player, 2);
        }
        BlockPos ground = TerrainBreaker.groundBelow(player.level(), center);
        CombatService.broadcast(player, CombatAction.GROUND_SLAM_IMPACT, player.getYRot());
        CombatService.sound(player, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.2F, 0.8F);
        CombatService.sound(player, SoundEvents.GENERIC_EXPLODE.value(), 0.5F, 0.7F);
        if (ground == null) {
            return;
        }
        BlockState state = player.level().getBlockState(ground);
        Vec3 surface = Vec3.atBottomCenterOf(ground.above());
        particles(player, new BlockParticleOption(ParticleTypes.BLOCK, state), surface.add(0, 0.2, 0), 90, 1.3, 0.3);
        ring(player, ParticleTypes.CAMPFIRE_COSY_SMOKE, surface.add(0, 0.1, 0), 1.6, 14);
        ring(player, ParticleTypes.POOF, surface.add(0, 0.1, 0), 2.6, 26);
        TerrainBreaker.crater(player, ground, 2.3, 4.2);
    }
}
