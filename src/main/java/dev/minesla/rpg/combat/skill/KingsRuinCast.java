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

/** Ruína do Rei: um golpe que lança os inimigos e ergue uma fileira de lápides. */
public final class KingsRuinCast extends SkillCast {
    private static final int IMPACT = 14;
    private static final double RADIUS = 4;

    @Override
    protected boolean tick(ServerPlayer player, int age) {
        if (age < IMPACT) {
            return true;
        }
        Vec3 center = groundAhead(player, 0, 3);
        for (LivingEntity target : enemies(player, AABB.ofSize(center, RADIUS * 2, 5, RADIUS * 2))) {
            if (hit(player, target, 1.6F)) {
                pushAway(center, target, 0.3, 0.9);
            }
        }
        for (int i = 0; i < 6; i++) {
            Hazard.spawn(player, Hazard.Kind.TOMBSTONE, groundAhead(player, i % 2 == 0 ? 6 : -6, 5 + i * 1.7), 2 + i * 2, power(player) * 0.8F);
        }
        wearWeapon(player, 2);
        impact(player, center, 1.4F, 5, 0x4CF0A0);
        particles(player, ParticleTypes.SOUL, center.add(0, 0.5, 0), 40, 1.4, 0.08);
        CombatService.sound(player, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.4F, 0.5F);
        CombatService.sound(player, SoundEvents.WITHER_BREAK_BLOCK, 0.4F, 0.6F);
        BlockPos ground = TerrainBreaker.groundBelow(player.level(), center);
        if (ground != null) {
            TerrainBreaker.crater(player, ground, 1.6, 4);
        }
        return false;
    }
}
