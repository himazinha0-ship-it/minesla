package dev.minesla.rpg.gear;

import dev.minesla.rpg.combat.skill.SkillCast;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.phys.Vec3;

/** As armas do Vazio de Umbrália. Em vez de um efeito, cada uma tem um jeito próprio de acertar. */
public final class UmbraliaWeaponItem extends KingdomWeaponItem {
    public enum Edge {
        /** Traz o alvo para perto. */
        PULL,
        /** Fere mais pelas costas. */
        BACKSTAB
    }

    public static final float BACKSTAB_BONUS = 0.5F;
    /** Mais perto que isto, o alvo não é puxado, para não atravessar quem bate. */
    private static final double PULL_FROM = 1.6;

    private final Edge edge;

    public UmbraliaWeaponItem(Edge edge, ItemLike repair, float damage, float speed, float reach, boolean sweeps, Properties properties) {
        super(repair, damage, speed, reach, sweeps, () -> null, properties);
        this.edge = edge;
    }

    @Override
    public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
        return edge == Edge.BACKSTAB && source.getEntity() != null && isBehind(source.getEntity(), target) ? damage * BACKSTAB_BONUS : 0;
    }

    /** Se quem bate está no terço do círculo que fica às costas do alvo. */
    private static boolean isBehind(Entity attacker, Entity target) {
        Vec3 way = attacker.position().subtract(target.position()).multiply(1, 0, 1).normalize();
        float yaw = target instanceof LivingEntity living ? living.yBodyRot : target.getYRot();
        return way.dot(Vec3.directionFromRotation(0, yaw)) < -0.5;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker.level() instanceof ServerLevel level) {
            Vec3 center = target.getBoundingBox().getCenter();
            if (edge == Edge.PULL) {
                pull(target, attacker);
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, center.x, center.y, center.z, 12, 0.3, 0.4, 0.3, 0.05);
            } else if (isBehind(attacker, target)) {
                level.sendParticles(ParticleTypes.ENCHANTED_HIT, center.x, center.y, center.z, 14, 0.3, 0.4, 0.3, 0.3);
            }
        }
        return true;
    }

    private static void pull(LivingEntity target, LivingEntity attacker) {
        Vec3 away = target.position().subtract(attacker.position());
        if (away.horizontalDistance() - target.getBbWidth() / 2 > PULL_FROM) {
            // Primeiro desfaz o empurrão do próprio golpe.
            target.setDeltaMovement(target.getDeltaMovement().multiply(0, 0.5, 0));
            SkillCast.pushAway(target.position().add(away), target, 0.45, 0.05);
        }
    }
}
