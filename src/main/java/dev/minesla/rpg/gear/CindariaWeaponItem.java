package dev.minesla.rpg.gear;

import dev.minesla.rpg.boss.Foes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** As armas de Cindária. As duas incendeiam, e cada uma aproveita de um jeito o alvo que já está em chamas. */
public final class CindariaWeaponItem extends KingdomWeaponItem {
    public enum Edge {
        /** Espalha brasas de quem já queimava para os inimigos em volta. */
        EMBERS,
        /** Fere mais quem está em chamas. */
        SEAR
    }

    public static final float SEAR_BONUS = 0.2F;
    private static final double SPREAD = 2.5;
    private static final int BURN_SECONDS = 3;

    private final Edge edge;

    public CindariaWeaponItem(Edge edge, float damage, float speed, float reach, boolean sweeps, Properties properties) {
        super(Items.MAGMA_CREAM, damage, speed, reach, sweeps, () -> null, properties);
        this.edge = edge;
    }

    @Override
    public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
        return edge == Edge.SEAR && target.isOnFire() ? damage * SEAR_BONUS : 0;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (edge == Edge.EMBERS && target.isOnFire() && attacker.level() instanceof ServerLevel level) {
            Vec3 center = target.getBoundingBox().getCenter();
            for (LivingEntity near : Foes.in(attacker, target.getBoundingBox().inflate(SPREAD, 1, SPREAD))) {
                // Fagulhas soltas não devem acertar quem não está na briga: moradores, animais, outros jogadores.
                if (near instanceof Enemy) {
                    near.igniteForSeconds(BURN_SECONDS);
                }
            }
            level.sendParticles(ParticleTypes.LAVA, center.x, center.y, center.z, 14, 0.4, 0.3, 0.4, 0);
            level.playSound(null, center.x, center.y, center.z, SoundEvents.ANVIL_LAND, attacker.getSoundSource(), 0.4F, 0.7F);
        }
        target.igniteForSeconds(BURN_SECONDS);
        return true;
    }
}
