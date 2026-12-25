package dev.minesla.rpg.combat.skill;

import dev.minesla.rpg.combat.CombatService;
import dev.minesla.rpg.entity.Hazard;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Coração da Forja: o impacto abre fendas de lava em leque. */
public final class ForgeHeartCast extends SkillCast {
    private static final int IMPACT = 14;
    private static final double RADIUS = 4;

    @Override
    protected boolean tick(ServerPlayer player, int age) {
        if (age < IMPACT) {
            return true;
        }
        Vec3 center = groundAhead(player, 0, 2.5);
        for (LivingEntity target : enemies(player, AABB.ofSize(center, RADIUS * 2, 5, RADIUS * 2))) {
            if (hit(player, target, 1.7F)) {
                pushAway(center, target, 0.6, 0.45);
                target.igniteForSeconds(5);
            }
        }
        for (int line = -1; line <= 1; line++) {
            for (int i = 1; i <= 5; i++) {
                Hazard.spawn(player, Hazard.Kind.FISSURE, groundAhead(player, line * 32, 2.5 + i * 1.7), i * 2, power(player) * 0.25F);
            }
        }
        wearWeapon(player, 2);
        impact(player, center, 1.7F, 6, 0xFF7A18);
        particles(player, ParticleTypes.LAVA, center.add(0, 0.4, 0), 50, 1, 0.4);
        CombatService.sound(player, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.4F, 0.5F);
        CombatService.sound(player, SoundEvents.LAVA_EXTINGUISH, 0.8F, 0.6F);
        BlockPos ground = TerrainBreaker.groundBelow(player.level(), center);
        if (ground != null) {
            TerrainBreaker.crater(player, ground, 2, 5);
        }
        return false;
    }
}
