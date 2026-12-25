package dev.minesla.rpg.combat.skill;

import dev.minesla.rpg.combat.CombatService;
import dev.minesla.rpg.entity.BossShot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;

/** Lâmina Arcana: voa até o alvo, atravessa os inimigos e volta para a mão. */
public final class ArcaneBladeCast extends SkillCast {
    @Override
    protected boolean tick(ServerPlayer player, int age) {
        if (age < 5) {
            return true;
        }
        LivingEntity target = inSight(player, 22);
        BossShot.shoot(player, BossShot.Kind.ARCANE_BLADE, player.getEyePosition().subtract(0, 0.3, 0).add(player.getLookAngle()),
                target == null ? player.getLookAngle() : target.getBoundingBox().getCenter().subtract(player.getEyePosition()),
                1.3, power(player) * 1.5F);
        wearWeapon(player, 1);
        CombatService.sound(player, SoundEvents.TRIDENT_THROW.value(), 0.9F, 1.3F);
        return false;
    }
}
