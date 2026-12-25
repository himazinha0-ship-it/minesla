package dev.minesla.rpg.combat.skill;

import dev.minesla.rpg.combat.CombatService;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Katana, Corte Relâmpago: atravessa os inimigos; os cortes aparecem quando a lâmina volta à bainha. */
public final class BladeRushCast extends SkillCast {
    private static final int START = 3;
    private static final int END = 7;
    private static final int CUT = 10;
    private static final double SPEED = 1.9;
    private static final float DAMAGE = 1.7F;

    private final Set<LivingEntity> crossed = new LinkedHashSet<>();
    private Vec3 direction = Vec3.ZERO;

    @Override
    protected boolean tick(ServerPlayer player, int age) {
        if (age == START) {
            direction = Vec3.directionFromRotation(Mth.clamp(player.getXRot(), -15, 10), player.getYRot());
            CombatService.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 1.6F);
            CombatService.sound(player, SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.5F, 1.8F);
        }
        if (age >= START && age < END) {
            launch(player, direction.scale(SPEED));
            crossed.addAll(targets(player, player.getBoundingBox().inflate(1.3, 0.5, 1.3).expandTowards(direction.scale(SPEED))));
            particles(player, ParticleTypes.CLOUD, player.position().add(0, 0.3, 0), 6, 0.2, 0.02);
            TerrainBreaker.cutPlants(player, player.blockPosition(), 1);
        } else if (age == END) {
            launch(player, direction.scale(0.15));
        } else if (age >= CUT) {
            for (LivingEntity target : crossed) {
                if (target.isAlive() && hit(player, target, DAMAGE)) {
                    particles(player, ParticleTypes.SWEEP_ATTACK, target.getBoundingBox().getCenter(), 3, 0.4, 0);
                    particles(player, ParticleTypes.CRIT, target.getBoundingBox().getCenter(), 14, 0.3, 0.4);
                }
            }
            if (!crossed.isEmpty()) {
                wearWeapon(player, 2);
                CombatService.sound(player, SoundEvents.PLAYER_ATTACK_CRIT, 1.0F, 1.5F);
            }
            CombatService.sound(player, SoundEvents.ARMOR_EQUIP_CHAIN.value(), 0.8F, 1.8F);
            return false;
        }
        return true;
    }
}
