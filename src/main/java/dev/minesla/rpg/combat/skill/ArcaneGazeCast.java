package dev.minesla.rpg.combat.skill;

import dev.minesla.rpg.combat.CombatService;
import dev.minesla.rpg.entity.BossShot;
import dev.minesla.rpg.registry.ModAttributes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Olho do Arquimago: orbes das quatro escolas, uma atrás da outra. */
public final class ArcaneGazeCast extends SkillCast {
    private static final BossShot.Kind[] ORBS =
            {BossShot.Kind.FIRE, BossShot.Kind.ICE, BossShot.Kind.LIGHTNING, BossShot.Kind.VOID};
    private static final float DAMAGE = 11;

    @Override
    protected boolean tick(ServerPlayer player, int age) {
        if (age >= 4 && age % 3 == 1) {
            LivingEntity target = inSight(player, 24);
            Vec3 side = Vec3.directionFromRotation(0, player.getYRot() + 90).scale(age % 2 == 0 ? 0.9 : -0.9);
            Vec3 from = player.getEyePosition().add(side).add(0, 0.5, 0);
            Vec3 way = target == null ? player.getLookAngle() : target.getBoundingBox().getCenter().subtract(from);
            // É um cajado: a força vem da Magia, não da Força.
            float power = DAMAGE * (float) player.getAttributeValue(ModAttributes.SPELL_POWER);
            BossShot.shoot(player, ORBS[age / 3 % ORBS.length], from, way, 1.1, power).follow(target);
            CombatService.sound(player, SoundEvents.ILLUSIONER_CAST_SPELL, 0.5F, 1.6F);
        }
        return age < 26;
    }
}
