package dev.minesla.rpg.combat.skill;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Uma habilidade em andamento. Roda só no servidor, um passo por tick. */
public abstract class SkillCast {
    private int age;

    /** @return {@code false} quando a habilidade terminou */
    public final boolean tick(ServerPlayer player) {
        return tick(player, age++);
    }

    protected abstract boolean tick(ServerPlayer player, int age);

    /** Inimigos à vista dentro da caixa. Aliados, o dono e os animais domesticados dele ficam de fora. */
    protected static Iterable<LivingEntity> targets(ServerPlayer player, AABB area) {
        return player.level().getEntitiesOfClass(LivingEntity.class, area, entity -> entity != player
                && entity.isAlive() && entity.isAttackable() && !entity.isSpectator()
                && !(entity instanceof ArmorStand)
                && !player.isAlliedTo(entity) && !player.isPassengerOfSameVehicle(entity)
                && !(entity instanceof OwnableEntity pet && player.getUUID().equals(pet.getOwnerUUID()))
                && !(entity instanceof Player other && !player.canHarmPlayer(other))
                && player.hasLineOfSight(entity));
    }

    /** Dano da arma, com Força e encantamentos, vezes {@code multiplier}. */
    protected static boolean hit(ServerPlayer player, LivingEntity target, float multiplier) {
        ItemStack weapon = player.getMainHandItem();
        DamageSource source = player.damageSources().playerAttack(player);
        float damage = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        damage = EnchantmentHelper.modifyDamage(player.serverLevel(), weapon, target, source, damage) * multiplier;
        target.invulnerableTime = 0;
        if (!target.hurt(source, damage)) {
            return false;
        }
        EnchantmentHelper.doPostAttackEffects(player.serverLevel(), target, source);
        player.setLastHurtMob(target);
        return true;
    }

    protected static void wearWeapon(ServerPlayer player, int amount) {
        player.getMainHandItem().hurtAndBreak(amount, player, EquipmentSlot.MAINHAND);
    }

    protected static void pushAway(Vec3 from, Entity target, double strength, double up) {
        double resistance = target instanceof LivingEntity living
                ? living.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) : 0;
        Vec3 away = target.position().subtract(from).multiply(1, 0, 1).normalize();
        double scale = 1 - Mth.clamp(resistance, 0, 1);
        target.push(away.x * strength * scale, up * scale, away.z * strength * scale);
        target.hurtMarked = true;
    }

    /** Impulso no próprio jogador; o cliente dele recebe o novo movimento. */
    protected static void launch(ServerPlayer player, Vec3 motion) {
        player.setDeltaMovement(motion);
        player.hurtMarked = true;
        player.fallDistance = 0;
    }

    protected static void particles(ServerPlayer player, ParticleOptions particle, Vec3 at, int count,
            double spread, double speed) {
        player.serverLevel().sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    protected static void ring(ServerPlayer player, ParticleOptions particle, Vec3 center, double radius, int count) {
        for (int i = 0; i < count; i++) {
            double angle = Mth.TWO_PI * i / count;
            // Com contagem 0, os três valores seguintes são a direção em que a partícula sai.
            player.serverLevel().sendParticles(particle, center.x + Math.cos(angle) * radius, center.y,
                    center.z + Math.sin(angle) * radius, 0, Math.cos(angle), 0.1, Math.sin(angle), 0.25);
        }
    }

}
