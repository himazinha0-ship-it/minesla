package dev.minesla.rpg.combat.skill;

import dev.minesla.rpg.combat.CombatService;
import dev.minesla.rpg.entity.Hazard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;

/** Fragmento do Vazio: rasga o ar e abre uma fenda que suga os inimigos. */
public final class VoidRiftCast extends SkillCast {
    @Override
    protected boolean tick(ServerPlayer player, int age) {
        if (age < 6) {
            return true;
        }
        for (LivingEntity target : targets(player, player.getBoundingBox().inflate(3, 1, 3))) {
            if (target.position().subtract(player.position()).normalize().dot(player.getLookAngle()) > 0.2) {
                hit(player, target, 1.2F);
            }
        }
        Hazard.spawn(player, Hazard.Kind.VOID_RIFT, groundAhead(player, 0, 5), 4, power(player) * 0.4F);
        wearWeapon(player, 1);
        CombatService.sound(player, SoundEvents.WARDEN_SONIC_CHARGE, 0.8F, 1.6F);
        return false;
    }
}
