package dev.minesla.rpg.combat.skill;

import dev.minesla.rpg.combat.CombatService;
import dev.minesla.rpg.entity.BossShot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;

/** Lança do Horizonte: arremessa a lança e aparece onde ela cair. */
public final class HorizonCast extends SkillCast {
    @Override
    protected boolean tick(ServerPlayer player, int age) {
        if (age < 6) {
            return true;
        }
        BossShot.shoot(player, BossShot.Kind.HORIZON_SPEAR, player.getEyePosition().subtract(0, 0.2, 0).add(player.getLookAngle()),
                player.getLookAngle(), 2.0, power(player) * 1.7F);
        wearWeapon(player, 1);
        CombatService.sound(player, SoundEvents.TRIDENT_THROW.value(), 1.1F, 0.6F);
        return false;
    }
}
