package dev.minesla.rpg.magic;

import dev.minesla.rpg.combat.CombatService;
import dev.minesla.rpg.combat.skill.SkillCast;
import dev.minesla.rpg.combat.skill.TerrainBreaker;
import dev.minesla.rpg.entity.SpellProjectile;
import dev.minesla.rpg.entity.SpellZone;
import dev.minesla.rpg.network.BeamPayload;
import dev.minesla.rpg.registry.ModEffects;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** O que cada magia faz no momento da conjuração. O que dura no mundo fica em {@link SpellZone}. */
final class SpellEffects {
    /** Tick em que as magias rápidas saem do cajado, no ápice da animação. */
    private static final int RELEASE = 3;
    private static final double TARGET_RANGE = 32;

    @FunctionalInterface
    interface Effect {
        /** @return {@code false} quando a conjuração terminou */
        boolean tick(ServerPlayer player, SpellCast cast, int age);
    }

    private SpellEffects() {}

    // Fogo

    static boolean fireball(ServerPlayer player, SpellCast cast, int age) {
        if (age == RELEASE) {
            shoot(player, cast, 1.3, 0);
            CombatService.sound(player, SoundEvents.FIRECHARGE_USE, 0.9F, 0.9F);
        }
        return age < RELEASE;
    }

    static boolean igneousLance(ServerPlayer player, SpellCast cast, int age) {
        if (age == 6) {
            shoot(player, cast, 2.8, 0);
            CombatService.sound(player, SoundEvents.TRIDENT_THROW.value(), 1.0F, 0.7F);
            CombatService.sound(player, SoundEvents.FIRECHARGE_USE, 0.8F, 1.4F);
        }
        return age < 6;
    }

    static boolean flameStep(ServerPlayer player, SpellCast cast, int age) {
        if (age == 1) {
            // O rastro não queima quem o deixou.
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 80, 0, false, false, false));
            CombatService.sound(player, SoundEvents.FIRECHARGE_USE, 1.0F, 1.2F);
        }
        dash(player, cast, age, 1.0, 6);
        SkillCast.particles(player, ParticleTypes.FLAME, player.position().add(0, 0.6, 0), 16, 0.3, 0.03);
        SkillCast.particles(player, ParticleTypes.LAVA, player.position(), 2, 0.2, 0);
        cast.hit.forEach(target -> target.igniteForSeconds(4));
        TerrainBreaker.ignite(player, player.blockPosition(), 0.5, 1);
        return age < 7;
    }

    // Gelo

    static boolean iceShards(ServerPlayer player, SpellCast cast, int age) {
        if (age == RELEASE) {
            for (float spread : new float[] {-7, 0, 7}) {
                shoot(player, cast, 1.9, spread);
            }
            CombatService.sound(player, SoundEvents.GLASS_BREAK, 0.6F, 1.6F);
        }
        return age < RELEASE;
    }

    static boolean glacialShield(ServerPlayer player, SpellCast cast, int age) {
        if (age == 5) {
            int level = Math.min(9, Mth.floor(cast.power * 1.5F));
            player.addEffect(new MobEffectInstance(ModEffects.GLACIAL_SHIELD, 240, 0, false, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 240, level, false, false, true));
            CombatService.sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F, 0.7F);
            CombatService.sound(player, SoundEvents.GLASS_PLACE, 1.0F, 0.6F);
            SkillCast.ring(player, ParticleTypes.SNOWFLAKE, player.position().add(0, 1, 0), 1.2, 40);
        }
        return age < 5;
    }

    static boolean icePrison(ServerPlayer player, SpellCast cast, int age) {
        if (age == 4) {
            LivingEntity target = lookedAt(player, 24);
            Vec3 end = target == null ? aimedPoint(player, 24) : target.getBoundingBox().getCenter();
            beam(player, staffTip(player), end, cast.spell, BeamPayload.RAY);
            if (target != null && MagicService.hurt(player, player, target, 10 * cast.power)) {
                SpellZone.spawn(player, cast.spell, target.position(), player.getYRot(), cast.power);
            }
            CombatService.sound(player, SoundEvents.GLASS_BREAK, 1.0F, 0.6F);
        }
        return age < 4;
    }

    // Raio

    static boolean spark(ServerPlayer player, SpellCast cast, int age) {
        if (age == RELEASE) {
            LivingEntity target = lookedAt(player, 22);
            Vec3 end = target == null ? aimedPoint(player, 22) : target.getBoundingBox().getCenter();
            beam(player, staffTip(player), end, cast.spell, BeamPayload.BOLT);
            SkillCast.particles(player, ParticleTypes.ELECTRIC_SPARK, end, 14, 0.2, 0.3);
            if (target != null) {
                MagicService.hurt(player, player, target, 8 * cast.power);
            } else {
                TerrainBreaker.burst(player, end.add(player.getLookAngle().scale(0.3)), 0.6);
            }
            CombatService.sound(player, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.35F, 1.9F);
        }
        return age < RELEASE;
    }

    static boolean thunderDash(ServerPlayer player, SpellCast cast, int age) {
        if (age == 1) {
            CombatService.sound(player, SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.8F, 1.6F);
        }
        Vec3 before = player.position().add(0, 1, 0);
        dash(player, cast, age, 1.7, 12);
        if (age > 1) {
            beam(player, before, before.subtract(cast.direction.scale(1.7)), cast.spell, BeamPayload.BOLT);
        }
        SkillCast.particles(player, ParticleTypes.ELECTRIC_SPARK, before, 12, 0.3, 0.2);
        return age < 6;
    }

    static boolean chainLightning(ServerPlayer player, SpellCast cast, int age) {
        if (age < 4) {
            return true;
        }
        LivingEntity target = lookedAt(player, 22);
        Vec3 from = staffTip(player);
        if (target == null) {
            beam(player, from, aimedPoint(player, 22), cast.spell, BeamPayload.BOLT);
        }
        float damage = 14 * cast.power;
        while (target != null && cast.hit.size() < 6) {
            Vec3 at = target.getBoundingBox().getCenter();
            beam(player, from, at, cast.spell, BeamPayload.BOLT);
            SkillCast.particles(player, ParticleTypes.ELECTRIC_SPARK, at, 16, 0.3, 0.3);
            cast.hit.add(target);
            MagicService.hurt(player, player, target, damage);
            damage *= 0.85F;
            from = at;
            target = null;
            double nearest = 7 * 7;
            for (LivingEntity next : SkillCast.enemies(player, AABB.ofSize(at, 14, 10, 14))) {
                double distance = next.distanceToSqr(at);
                if (!cast.hit.contains(next) && distance < nearest) {
                    nearest = distance;
                    target = next;
                }
            }
        }
        CombatService.sound(player, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.25F, 1.8F);
        return false;
    }

    // Vazio

    static boolean voidOrb(ServerPlayer player, SpellCast cast, int age) {
        if (age == RELEASE) {
            shoot(player, cast, 0.75, 0);
            CombatService.sound(player, SoundEvents.SHULKER_SHOOT, 0.8F, 0.6F);
        }
        return age < RELEASE;
    }

    static boolean teleport(ServerPlayer player, SpellCast cast, int age) {
        if (age < 2) {
            return true;
        }
        Vec3 from = player.position();
        Vec3 look = player.getLookAngle();
        // Volta pelo caminho até achar onde o corpo inteiro cabe.
        for (double distance = 16; distance >= 1; distance -= 0.5) {
            Vec3 to = standingRoom(player, from.add(look.scale(distance)));
            if (to != null) {
                SkillCast.particles(player, ParticleTypes.REVERSE_PORTAL, from.add(0, 1, 0), 50, 0.4, 0.1);
                player.teleportTo(to.x, to.y, to.z);
                player.fallDistance = 0;
                SkillCast.particles(player, ParticleTypes.REVERSE_PORTAL, to.add(0, 1, 0), 50, 0.4, 0.1);
                beam(player, from.add(0, 1, 0), to.add(0, 1, 0), cast.spell, BeamPayload.RAY);
                break;
            }
        }
        CombatService.sound(player, SoundEvents.PLAYER_TELEPORT, 0.8F, 1.1F);
        return false;
    }

    /** Onde o jogador cabe perto do ponto, subindo um pouco se ele estiver dentro do chão. */
    private static @Nullable Vec3 standingRoom(ServerPlayer player, Vec3 point) {
        for (double up = 0; up <= 2; up += 0.5) {
            Vec3 to = point.add(0, up, 0);
            AABB body = player.getBoundingBox().move(to.subtract(player.position()));
            if (player.level().noCollision(player, body) && clear(player, player.getEyePosition(), body.getCenter())) {
                return to;
            }
        }
        return null;
    }

    static boolean pull(ServerPlayer player, SpellCast cast, int age) {
        if (age < 5) {
            return true;
        }
        Vec3 look = player.getLookAngle();
        for (LivingEntity target : SkillCast.targets(player, player.getBoundingBox().inflate(14))) {
            Vec3 away = target.position().subtract(player.position());
            if (away.length() < 14 && away.normalize().dot(look) > 0.55 && MagicService.hurt(player, player, target, 8 * cast.power)) {
                beam(player, target.getBoundingBox().getCenter(), staffTip(player), cast.spell, BeamPayload.RAY);
                SkillCast.pushAway(target.position().add(away), target, Math.min(2.2, away.horizontalDistance() * 0.22), 0.35);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2, false, false, true));
            }
        }
        CombatService.sound(player, SoundEvents.ENDERMAN_TELEPORT, 0.8F, 0.5F);
        return false;
    }

    static boolean lifeDrain(ServerPlayer player, SpellCast cast, int age) {
        if (age % 4 == 0) {
            LivingEntity target = lookedAt(player, 14);
            Vec3 end = target == null ? aimedPoint(player, 14) : target.getBoundingBox().getCenter();
            beam(player, end, staffTip(player), cast.spell, BeamPayload.RAY);
            float damage = 3 * cast.power;
            if (target != null && MagicService.hurt(player, player, target, damage)) {
                player.heal(Math.min(damage * 0.35F, player.getMaxHealth() * 0.04F));
                SkillCast.particles(player, ParticleTypes.DAMAGE_INDICATOR, end, 3, 0.2, 0.1);
            }
            CombatService.sound(player, SoundEvents.SOUL_ESCAPE.value(), 0.8F, 0.8F);
        }
        return age < cast.spell.duration() - 4;
    }

    // Áreas

    static boolean zoneAtTarget(ServerPlayer player, SpellCast cast, int age) {
        return zone(player, cast, age, () -> {
            LivingEntity target = lookedAt(player, TARGET_RANGE);
            return target == null ? groundUnder(player, aimedPoint(player, TARGET_RANGE)) : groundUnder(player, target.position());
        });
    }

    static boolean zoneAtSelf(ServerPlayer player, SpellCast cast, int age) {
        return zone(player, cast, age, player::position);
    }

    static boolean zoneAhead(ServerPlayer player, SpellCast cast, int age) {
        return zone(player, cast, age, () -> player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(2)));
    }

    private static boolean zone(ServerPlayer player, SpellCast cast, int age, Supplier<Vec3> at) {
        int release = cast.spell.duration() / 2;
        if (age == release) {
            SpellZone.spawn(player, cast.spell, at.get(), player.getYRot(), cast.power);
        }
        return age < release;
    }

    // Mira e movimento

    private static void shoot(ServerPlayer player, SpellCast cast, double speed, float spread) {
        SpellProjectile projectile = new SpellProjectile(player, cast.spell, cast.power);
        Vec3 aim = aimedPoint(player, TARGET_RANGE).subtract(staffTip(player));
        // Mirando colado em uma parede, a ponta do cajado pode passar do ponto mirado.
        Vec3 direction = aim.dot(player.getLookAngle()) > 1.5 ? aim.normalize() : player.getLookAngle();
        projectile.setPos(clear(player, player.getEyePosition(), staffTip(player)) ? staffTip(player) : player.getEyePosition());
        projectile.shoot(direction.yRot(spread * Mth.DEG_TO_RAD), speed);
        player.level().addFreshEntity(projectile);
    }

    private static void dash(ServerPlayer player, SpellCast cast, int age, double speed, float damage) {
        if (age == 0) {
            cast.direction = Vec3.directionFromRotation(Mth.clamp(player.getXRot(), -30, 10), player.getYRot());
        }
        SkillCast.launch(player, cast.direction.scale(age >= 6 ? 0.2 : speed));
        for (LivingEntity target : SkillCast.targets(player, player.getBoundingBox().inflate(1.2, 0.4, 1.2)
                .expandTowards(cast.direction.scale(speed)))) {
            if (cast.hit.add(target)) {
                MagicService.hurt(player, player, target, damage * cast.power);
            }
        }
    }

    private static Vec3 staffTip(ServerPlayer player) {
        Vec3 side = Vec3.directionFromRotation(0, player.getYRot() + 90).scale(0.35);
        return player.getEyePosition().add(player.getLookAngle().scale(0.9)).add(side).subtract(0, 0.2, 0);
    }

    private static boolean clear(ServerPlayer player, Vec3 from, Vec3 to) {
        return player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                .getType() == HitResult.Type.MISS;
    }

    private static Vec3 aimedPoint(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        return player.level().clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(range)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
    }

    /** Inimigo mais próximo da mira, com uma folga para alvos pequenos e distantes. */
    private static @Nullable LivingEntity lookedAt(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = aimedPoint(player, range);
        LivingEntity best = null;
        double nearest = Double.MAX_VALUE;
        for (LivingEntity target : SkillCast.targets(player, new AABB(eye, end).inflate(1.5))) {
            Optional<Vec3> hit = target.getBoundingBox().inflate(0.45).clip(eye, end);
            double distance = eye.distanceToSqr(target.position());
            if ((hit.isPresent() || target.getBoundingBox().inflate(0.45).contains(eye)) && distance < nearest) {
                nearest = distance;
                best = target;
            }
        }
        return best;
    }

    /** Leva um ponto no ar até o chão, se houver chão logo abaixo. */
    private static Vec3 groundUnder(ServerPlayer player, Vec3 point) {
        BlockHitResult ground = player.level().clip(new ClipContext(point.add(0, 0.5, 0), point.subtract(0, 24, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return ground.getType() == HitResult.Type.MISS ? point : ground.getLocation();
    }

    private static void beam(ServerPlayer player, Vec3 from, Vec3 to, Spell spell, int style) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new BeamPayload(from, to, spell.school(), style));
    }
}
