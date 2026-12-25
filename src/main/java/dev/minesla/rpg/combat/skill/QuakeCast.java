package dev.minesla.rpg.combat.skill;

import dev.minesla.rpg.combat.CombatAction;
import dev.minesla.rpg.combat.CombatService;
import dev.minesla.rpg.registry.ModEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/** Martelo, Terremoto: um impacto enorme em volta que quebra blocos e atordoa. */
public final class QuakeCast extends SkillCast {
    private static final int IMPACT = 13;
    private static final double RADIUS = 6;
    private static final float DAMAGE = 1.9F;
    private static final int STUN = 40;
    private static final int BOSS_STUN = 10;

    @Override
    protected boolean tick(ServerPlayer player, int age) {
        if (age < IMPACT) {
            return true;
        }
        Vec3 center = player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(2));
        boolean hitAny = false;
        for (LivingEntity target : enemies(player, AABB.ofSize(center, RADIUS * 2, 5, RADIUS * 2))) {
            double distance = target.position().subtract(center).horizontalDistance();
            if (distance <= RADIUS && hit(player, target, DAMAGE * (float) (1 - 0.5 * distance / RADIUS))) {
                pushAway(center, target, 0.5, 0.55);
                target.addEffect(new MobEffectInstance(ModEffects.STUNNED,
                        target.getType().is(Tags.EntityTypes.BOSSES) ? BOSS_STUN : STUN, 0, false, false, true), player);
                hitAny = true;
            }
        }
        if (hitAny) {
            wearWeapon(player, 3);
        }
        CombatService.broadcast(player, CombatAction.QUAKE_IMPACT, player.getYRot());
        CombatService.sound(player, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.4F, 0.6F);
        CombatService.sound(player, SoundEvents.GENERIC_EXPLODE.value(), 0.8F, 0.6F);
        BlockPos ground = TerrainBreaker.groundBelow(player.level(), center);
        if (ground != null) {
            Vec3 surface = Vec3.atBottomCenterOf(ground.above());
            particles(player, new BlockParticleOption(ParticleTypes.BLOCK, player.level().getBlockState(ground)),
                    surface.add(0, 0.3, 0), 150, 2.2, 0.4);
            ring(player, ParticleTypes.CAMPFIRE_COSY_SMOKE, surface.add(0, 0.1, 0), 2.5, 24);
            ring(player, ParticleTypes.POOF, surface.add(0, 0.1, 0), 4, 40);
            TerrainBreaker.crater(player, ground, 3.2, 6);
        }
        return false;
    }
}
