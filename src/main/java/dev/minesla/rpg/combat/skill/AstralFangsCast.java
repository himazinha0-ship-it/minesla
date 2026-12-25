package dev.minesla.rpg.combat.skill;

import dev.minesla.rpg.combat.CombatService;
import dev.minesla.rpg.registry.ModEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Presas Astrais: seis golpes rápidos que envenenam com luz de estrelas. */
public final class AstralFangsCast extends SkillCast {
    private static final double RANGE = 3.4;

    @Override
    protected boolean tick(ServerPlayer player, int age) {
        if (age < 2 || age % 2 == 1) {
            return true;
        }
        for (LivingEntity target : targets(player, player.getBoundingBox().inflate(RANGE, 1, RANGE))) {
            Vec3 way = target.position().subtract(player.position()).multiply(1, 0, 1);
            if (way.length() <= RANGE + target.getBbWidth() / 2 && way.normalize().dot(Vec3.directionFromRotation(0, player.getYRot())) > 0.3
                    && hit(player, target, 0.45F)) {
                // A força do veneno acompanha o dano da arma.
                int level = Math.clamp(Math.round(power(player) * 0.08F), 0, 20);
                target.addEffect(new MobEffectInstance(ModEffects.STARLIGHT, 100, level, false, false, true), player);
                particles(player, ParticleTypes.END_ROD, target.getBoundingBox().getCenter(), 5, 0.3, 0.05);
            }
        }
        CombatService.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F, 1.5F + age * 0.04F);
        if (age < 12) {
            return true;
        }
        wearWeapon(player, 2);
        return false;
    }
}
