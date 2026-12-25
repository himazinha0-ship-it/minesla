package dev.minesla.rpg.combat.skill;

import dev.minesla.rpg.combat.CombatService;
import java.util.Comparator;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Adaga, Golpe das Sombras: aparece nas costas do inimigo mirado e acerta um golpe crítico. */
public final class BackstabCast extends SkillCast {
    private static final double RANGE = 10;
    private static final float DAMAGE = 2.6F;
    private static final int VANISH = 2;
    private static final int STRIKE = 4;

    private LivingEntity target;

    @Override
    protected boolean tick(ServerPlayer player, int age) {
        if (age == VANISH) {
            particles(player, ParticleTypes.SMOKE, player.position().add(0, 1, 0), 30, 0.3, 0.05);
            CombatService.sound(player, SoundEvents.PLAYER_TELEPORT, 0.5F, 1.7F);
            target = find(player);
            if (target == null) {
                // Sem alvo, vira um passo rápido para a frente.
                launch(player, Vec3.directionFromRotation(0, player.getYRot()).scale(1.1));
                return false;
            }
            appearBehind(player);
        }
        if (age < STRIKE) {
            return true;
        }
        if (target.isAlive() && target.distanceTo(player) < 4 && hit(player, target, DAMAGE)) {
            Vec3 center = target.getBoundingBox().getCenter();
            particles(player, ParticleTypes.ENCHANTED_HIT, center, 24, 0.3, 0.5);
            particles(player, ParticleTypes.CRIT, center, 24, 0.3, 0.5);
            CombatService.sound(player, SoundEvents.PLAYER_ATTACK_CRIT, 1.2F, 0.8F);
            wearWeapon(player, 1);
        }
        return false;
    }

    private static LivingEntity find(ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        return targets(player, new AABB(eye, eye.add(look.scale(RANGE))).inflate(2)).stream()
                .filter(entity -> entity.getBoundingBox().getCenter().subtract(eye).normalize().dot(look) > 0.85)
                .min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
    }

    private void appearBehind(ServerPlayer player) {
        Vec3 facing = Vec3.directionFromRotation(0, target.getYRot());
        double distance = target.getBbWidth() / 2 + 0.9;
        // As costas podem estar contra uma parede: tenta cada vez mais para os lados.
        for (int turn : new int[] {0, 45, -45, 90, -90, 135, -135}) {
            Vec3 spot = target.position().subtract(facing.yRot(turn * Mth.DEG_TO_RAD).scale(distance)).add(0, 0.1, 0);
            if (player.level().noCollision(player, player.getBoundingBox().move(spot.subtract(player.position())))) {
                Vec3 toTarget = target.getEyePosition().subtract(spot.add(0, player.getEyeHeight(), 0));
                float yaw = (float) Math.toDegrees(Mth.atan2(-toTarget.x, toTarget.z));
                float pitch = (float) -Math.toDegrees(Mth.atan2(toTarget.y, toTarget.horizontalDistance()));
                player.teleportTo(player.serverLevel(), spot.x, spot.y, spot.z, yaw, pitch);
                particles(player, ParticleTypes.SMOKE, spot.add(0, 1, 0), 20, 0.3, 0.05);
                return;
            }
        }
    }
}
