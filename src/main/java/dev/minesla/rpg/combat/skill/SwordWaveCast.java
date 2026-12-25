package dev.minesla.rpg.combat.skill;

import dev.minesla.rpg.combat.CombatAction;
import dev.minesla.rpg.combat.CombatService;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Espada gigante, Onda Cortante: carrega o golpe e lança uma lâmina de energia que atravessa inimigos. */
public final class SwordWaveCast extends SkillCast {
    /** O cliente desenha a onda com a mesma velocidade. */
    public static final double SPEED = 1.5;
    public static final int FLIGHT = 12;
    private static final int RELEASE = 11;
    private static final float BLADE_DAMAGE = 1.5F;
    private static final float WAVE_DAMAGE = 1.6F;

    private final Set<LivingEntity> hit = new HashSet<>();
    private Vec3 at = Vec3.ZERO;
    private Vec3 direction = Vec3.ZERO;

    @Override
    protected boolean tick(ServerPlayer player, int age) {
        if (age < RELEASE) {
            if (age > 2) {
                particles(player, ParticleTypes.ENCHANTED_HIT, player.getEyePosition().add(0, 0.8, 0), 4, 0.4, 0.05);
            }
            return true;
        }
        if (age == RELEASE) {
            direction = aim(player);
            at = player.position().add(0, 1, 0);
            CombatService.broadcast(player, CombatAction.SWORD_WAVE_RELEASE, player.getYRot());
            CombatService.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.5F);
            CombatService.sound(player, SoundEvents.TRIDENT_RIPTIDE_3.value(), 0.6F, 1.3F);
            strike(player, AABB.ofSize(at.add(direction.scale(2)), 4, 3, 4), BLADE_DAMAGE);
        }
        Vec3 next = at.add(direction.scale(SPEED));
        strike(player, new AABB(at, next).inflate(1.6, 1, 1.6), WAVE_DAMAGE);
        at = next;
        particles(player, ParticleTypes.SWEEP_ATTACK, at, 1, 0.8, 0);
        TerrainBreaker.cutPlants(player, BlockPos.containing(at), 2);
        if (!player.level().noCollision(AABB.ofSize(at, 0.4, 0.4, 0.4))) {
            TerrainBreaker.burst(player, at, 1.3);
            return finish(player);
        }
        return age - RELEASE < FLIGHT || finish(player);
    }

    public static Vec3 aim(Player player) {
        return Vec3.directionFromRotation(Mth.clamp(player.getXRot(), -40, 20), player.getYRot());
    }

    private void strike(ServerPlayer player, AABB area, float damage) {
        for (LivingEntity target : targets(player, area)) {
            if (hit.add(target) && hit(player, target, damage)) {
                pushAway(player.position(), target, 0.5, 0.2);
            }
        }
    }

    private boolean finish(ServerPlayer player) {
        if (!hit.isEmpty()) {
            wearWeapon(player, 2);
        }
        return false;
    }
}
