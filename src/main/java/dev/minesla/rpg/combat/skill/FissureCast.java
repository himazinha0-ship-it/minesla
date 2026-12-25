package dev.minesla.rpg.combat.skill;

import dev.minesla.rpg.combat.CombatAction;
import dev.minesla.rpg.combat.CombatService;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Machado de guerra, Fenda: racha o chão em uma linha que corre para a frente. */
public final class FissureCast extends SkillCast {
    private static final int IMPACT = 8;
    private static final int STEPS = 10;
    private static final float DAMAGE = 1.7F;

    private final Set<LivingEntity> hit = new HashSet<>();
    private Vec3 at = Vec3.ZERO;
    private Vec3 direction = Vec3.ZERO;

    @Override
    protected boolean tick(ServerPlayer player, int age) {
        if (age < IMPACT) {
            return true;
        }
        if (age == IMPACT) {
            direction = Vec3.directionFromRotation(0, player.getYRot());
            at = player.position().add(direction);
            CombatService.broadcast(player, CombatAction.FISSURE_IMPACT, player.getYRot());
            CombatService.sound(player, SoundEvents.MACE_SMASH_GROUND, 1.2F, 0.7F);
        }
        at = at.add(direction.scale(1.2));
        BlockPos ground = TerrainBreaker.groundBelow(player.level(), at);
        if (ground == null) {
            return finish(player);
        }
        at = new Vec3(at.x, ground.getY() + 1, at.z);
        particles(player, new BlockParticleOption(ParticleTypes.BLOCK, player.level().getBlockState(ground)),
                at.add(0, 0.3, 0), 30, 0.4, 0.3);
        particles(player, ParticleTypes.CAMPFIRE_COSY_SMOKE, at, 2, 0.3, 0.02);
        for (LivingEntity target : enemies(player, AABB.ofSize(at.add(0, 1, 0), 2.8, 3, 2.8))) {
            if (hit.add(target) && hit(player, target, DAMAGE)) {
                pushAway(player.position(), target, 0.25, 0.7);
            }
        }
        TerrainBreaker.crater(player, ground, 0.8, 2.0);
        CombatService.sound(player, SoundEvents.STONE_BREAK, 1.2F, 0.6F);
        return age - IMPACT < STEPS || finish(player);
    }

    private boolean finish(ServerPlayer player) {
        if (!hit.isEmpty()) {
            wearWeapon(player, 2);
        }
        return false;
    }
}
