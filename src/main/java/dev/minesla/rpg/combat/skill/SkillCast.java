package dev.minesla.rpg.combat.skill;

import dev.minesla.rpg.gear.SetPower;
import dev.minesla.rpg.network.ImpactPayload;
import dev.minesla.rpg.party.Parties;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Uma habilidade em andamento. Roda só no servidor, um passo por tick. */
public abstract class SkillCast {
    private int age;

    /** @return {@code false} quando a habilidade terminou */
    public final boolean tick(ServerPlayer player) {
        return tick(player, age++);
    }

    protected abstract boolean tick(ServerPlayer player, int age);

    /** Inimigos à vista dentro da caixa. */
    public static List<LivingEntity> targets(ServerPlayer player, AABB area) {
        return player.level().getEntitiesOfClass(LivingEntity.class, area,
                entity -> isEnemy(player, entity) && player.hasLineOfSight(entity));
    }

    /** Inimigos dentro da caixa, mesmo atrás de paredes. */
    public static List<LivingEntity> enemies(ServerPlayer player, AABB area) {
        List<LivingEntity> found = new ArrayList<>(
                player.level().getEntitiesOfClass(LivingEntity.class, area, entity -> isEnemy(player, entity)));
        // Corpos feitos de várias partes contam mesmo se a cabeça estiver longe.
        for (PartEntity<?> part : player.serverLevel().getPartEntities()) {
            if (part.getBoundingBox().intersects(area) && body(part) instanceof LivingEntity body && !found.contains(body)
                    && isEnemy(player, body)) {
                found.add(body);
            }
        }
        return found;
    }

    /** A criatura dona de uma parte do corpo, ou a própria entidade. */
    public static Entity body(Entity entity) {
        return entity instanceof PartEntity<?> part ? part.getParent() : entity;
    }

    /** Dano da arma na mão, já com a Força. */
    public static float power(ServerPlayer player) {
        return (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    /** Inimigo mais perto da linha da mira, para disparos que perseguem. */
    static @Nullable LivingEntity inSight(ServerPlayer player, double range) {
        LivingEntity best = null;
        double closest = 0.85;
        for (LivingEntity target : targets(player, player.getBoundingBox().inflate(range))) {
            double match = target.getBoundingBox().getCenter().subtract(player.getEyePosition()).normalize().dot(player.getLookAngle());
            if (match > closest) {
                closest = match;
                best = target;
            }
        }
        return best;
    }

    static void impact(ServerPlayer player, Vec3 at, float shake, float radius, int color) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new ImpactPayload(at, shake, radius, color));
    }

    /** Onde o jogador cabe perto do ponto, sem atravessar paredes e subindo um pouco se ele estiver dentro do chão. */
    public static @Nullable Vec3 standingRoom(ServerPlayer player, Vec3 point) {
        for (double up = 0; up <= 2; up += 0.5) {
            Vec3 to = point.add(0, up, 0);
            AABB body = player.getBoundingBox().move(to.subtract(player.position()));
            if (player.level().noCollision(player, body) && isClear(player, player.getEyePosition(), body.getCenter())) {
                return to;
            }
        }
        return null;
    }

    public static boolean isClear(ServerPlayer player, Vec3 from, Vec3 to) {
        return player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                .getType() == HitResult.Type.MISS;
    }

    /** O ponto no chão a certa distância à frente do jogador. */
    static Vec3 groundAhead(ServerPlayer player, float turn, double distance) {
        Vec3 point = player.position().add(Vec3.directionFromRotation(0, player.getYRot() + turn).scale(distance));
        BlockPos ground = TerrainBreaker.groundBelow(player.level(), point);
        return ground == null ? point : new Vec3(point.x, ground.getY() + 1, point.z);
    }

    /** Aliados, amigos do grupo, o próprio jogador e os animais domesticados dele ficam de fora. */
    public static boolean isEnemy(ServerPlayer player, LivingEntity entity) {
        return entity != player && entity.isAlive() && entity.isAttackable() && !entity.isSpectator()
                && !(entity instanceof ArmorStand)
                && !player.isAlliedTo(entity) && !Parties.spares(player, entity) && !player.isPassengerOfSameVehicle(entity)
                && !(entity instanceof OwnableEntity pet && player.getUUID().equals(pet.getOwnerUUID()))
                && !(entity instanceof Player other && !player.canHarmPlayer(other));
    }

    /** Dano da arma, com Força e encantamentos, vezes {@code multiplier}. */
    public static boolean hit(ServerPlayer player, LivingEntity target, float multiplier) {
        ItemStack weapon = player.getMainHandItem();
        DamageSource source = player.damageSources().playerAttack(player);
        float damage = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        damage = EnchantmentHelper.modifyDamage(player.serverLevel(), weapon, target, source, damage) * multiplier
                * (1 + SetPower.strength(player, SetPower.Kind.SKILL));
        target.invulnerableTime = 0;
        if (!target.hurt(source, damage)) {
            return false;
        }
        EnchantmentHelper.doPostAttackEffects(player.serverLevel(), target, source);
        player.setLastHurtMob(target);
        return true;
    }

    public static void wearWeapon(ServerPlayer player, int amount) {
        player.getMainHandItem().hurtAndBreak(amount, player, EquipmentSlot.MAINHAND);
    }

    public static void pushAway(Vec3 from, Entity target, double strength, double up) {
        double resistance = target instanceof LivingEntity living
                ? living.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) : 0;
        Vec3 away = target.position().subtract(from).multiply(1, 0, 1).normalize();
        double scale = 1 - Mth.clamp(resistance, 0, 1);
        target.push(away.x * strength * scale, up * scale, away.z * strength * scale);
        target.hurtMarked = true;
    }

    /** Impulso no próprio jogador; o cliente dele recebe o novo movimento. */
    public static void launch(ServerPlayer player, Vec3 motion) {
        player.setDeltaMovement(motion);
        player.hurtMarked = true;
        player.fallDistance = 0;
    }

    public static void particles(ServerPlayer player, ParticleOptions particle, Vec3 at, int count,
            double spread, double speed) {
        player.serverLevel().sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    public static void ring(ServerPlayer player, ParticleOptions particle, Vec3 center, double radius, int count) {
        for (int i = 0; i < count; i++) {
            double angle = Mth.TWO_PI * i / count;
            // Com contagem 0, os três valores seguintes são a direção em que a partícula sai.
            player.serverLevel().sendParticles(particle, center.x + Math.cos(angle) * radius, center.y,
                    center.z + Math.sin(angle) * radius, 0, Math.cos(angle), 0.1, Math.sin(angle), 0.25);
        }
    }

}
