package dev.minesla.rpg.mount;

import dev.minesla.rpg.combat.skill.SkillCast;
import dev.minesla.rpg.registry.ModAttributes;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Um golpe de montaria em andamento, um passo por tick no servidor. O impacto acompanha o quadro 10 de {@code montarias.py}. */
final class MountAttacks {
    private static final int IMPACT = 10;
    /** O dano de magia de quem luta com cajado vale como o de uma arma. */
    private static final float SPELL_AS_WEAPON = 7;

    private final Set<LivingEntity> struck = new HashSet<>();
    private int age;

    /** @return {@code false} quando acabou */
    boolean tick(ServerPlayer owner, Mount mount) {
        age++;
        Vec3 ahead = Vec3.directionFromRotation(0, owner.getYRot());
        Vec3 middle = mount.position().add(0, mount.getBbHeight() * 0.5, 0);
        return switch (mount.kind()) {
            case SNOW_WOLF -> pounce(owner, mount, ahead, middle);
            case STORM_GRIFFIN -> gale(owner, mount, ahead, middle);
            case DUNE_RAPTOR -> charge(owner, mount, ahead, middle);
            case MOON_STAG -> gore(owner, mount, ahead, middle);
            case MAGMA_SALAMANDER -> breath(owner, mount, ahead, middle);
            case VOID_RAY -> pulse(owner, mount, middle);
        };
    }

    private boolean pounce(ServerPlayer owner, Mount mount, Vec3 ahead, Vec3 middle) {
        if (age == 6) {
            launch(owner, mount, ahead.scale(1.1).add(0, 0.38, 0));
        }
        if (age < IMPACT + 2) {
            return true;
        }
        Vec3 center = middle.add(ahead.scale(1.5));
        around(owner, center, 4).forEach(target -> {
            if (strike(owner, mount, target, 1, 0.5, 0.25)) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
                target.setTicksFrozen(Math.max(target.getTicksFrozen(), target.getTicksRequiredToFreeze() + 60));
            }
        });
        particles(owner, ParticleTypes.SNOWFLAKE, center, 70, 1.6, 0.12);
        SkillCast.ring(owner, ParticleTypes.CLOUD, mount.position().add(0, 0.2, 0), 1.6, 28);
        sound(mount, SoundEvents.PLAYER_HURT_FREEZE, 1, 0.7F);
        return false;
    }

    private boolean gale(ServerPlayer owner, Mount mount, Vec3 ahead, Vec3 middle) {
        if (age < IMPACT) {
            return true;
        }
        cone(owner, middle, ahead, 8.5, 0.55).forEach(target -> strike(owner, mount, target, 1, 1.8, 0.55));
        for (int i = 1; i <= 4; i++) {
            Vec3 at = middle.add(ahead.scale(i * 2));
            particles(owner, ParticleTypes.CLOUD, at, 10 + i * 3, 0.35 * i, 0.1);
            particles(owner, ParticleTypes.ELECTRIC_SPARK, at, 8 + i * 4, 0.4 * i, 0.3);
        }
        sound(mount, SoundEvents.ENDER_DRAGON_FLAP, 1, 0.8F);
        sound(mount, SoundEvents.TRIDENT_THUNDER.value(), 0.4F, 1.7F);
        return false;
    }

    private boolean charge(ServerPlayer owner, Mount mount, Vec3 ahead, Vec3 middle) {
        if (age == 6) {
            launch(owner, mount, ahead.scale(1.7).add(0, 0.2, 0));
            sound(mount, SoundEvents.BLAZE_SHOOT, 0.8F, 1.1F);
        }
        if (age < 6) {
            return true;
        }
        for (LivingEntity target : SkillCast.targets(owner, mount.getBoundingBox().inflate(1.2, 0.5, 1.2).expandTowards(ahead.scale(1.8)))) {
            if (struck.add(target) && strike(owner, mount, target, 1.2F, 0.9, 0.35)) {
                target.igniteForSeconds(4);
            }
        }
        particles(owner, ParticleTypes.FLAME, middle, 14, 0.5, 0.05);
        particles(owner, ParticleTypes.LAVA, middle, 2, 0.4, 0);
        return age < 18;
    }

    private boolean gore(ServerPlayer owner, Mount mount, Vec3 ahead, Vec3 middle) {
        if (age < IMPACT) {
            return true;
        }
        List<LivingEntity> targets = cone(owner, middle, ahead, 5, 0.35);
        targets.forEach(target -> strike(owner, mount, target, 1.2F, 0.6, 0.85));
        // Cura menos sem acertar ninguém, para não virar uma poção de graça.
        owner.heal(owner.getMaxHealth() * (targets.isEmpty() ? 0.02F : 0.08F));
        Vec3 center = middle.add(ahead.scale(2.2));
        particles(owner, ParticleTypes.END_ROD, center, 30, 0.9, 0.12);
        particles(owner, ParticleTypes.WITCH, center, 24, 0.9, 0.1);
        particles(owner, ParticleTypes.HEART, owner.position().add(0, 1.8, 0), 3, 0.4, 0);
        sound(mount, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F, 0.7F);
        sound(mount, SoundEvents.GOAT_RAM_IMPACT, 1, 0.9F);
        return false;
    }

    private boolean breath(ServerPlayer owner, Mount mount, Vec3 ahead, Vec3 middle) {
        if (age < IMPACT) {
            return true;
        }
        Vec3 aim = Vec3.directionFromRotation(Math.clamp(owner.getXRot(), -30, 30), owner.getYRot());
        Vec3 mouth = middle.add(ahead.scale(1.8));
        for (int i = 0; i < 14; i++) {
            Vec3 way = aim.add(owner.getRandom().nextGaussian() * 0.16, owner.getRandom().nextGaussian() * 0.09, owner.getRandom().nextGaussian() * 0.16).scale(0.55);
            ParticleOptions flame = i % 5 == 0 ? ParticleTypes.SMALL_FLAME : ParticleTypes.FLAME;
            owner.serverLevel().sendParticles(flame, mouth.x, mouth.y, mouth.z, 0, way.x, way.y, way.z, 1);
        }
        if (age % 3 == 1) {
            for (LivingEntity target : cone(owner, middle, aim, 8, 0.6)) {
                if (strike(owner, mount, target, 1, 0.12, 0)) {
                    target.igniteForSeconds(5);
                }
            }
            sound(mount, SoundEvents.FIRECHARGE_USE, 0.5F, 0.8F);
        }
        return age < 28;
    }

    private boolean pulse(ServerPlayer owner, Mount mount, Vec3 middle) {
        List<LivingEntity> targets = around(owner, middle, 7);
        if (age < IMPACT) {
            for (LivingEntity target : targets) {
                Vec3 pull = middle.subtract(target.position()).normalize().scale(0.22 * (1 - Math.clamp(target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0, 1)));
                target.push(pull.x, pull.y * 0.4, pull.z);
                target.hurtMarked = true;
            }
            particles(owner, ParticleTypes.REVERSE_PORTAL, middle, 24, 2, 0.05);
            return true;
        }
        targets.forEach(target -> strike(owner, mount, target, 1, 0.9, 0.4));
        particles(owner, ParticleTypes.REVERSE_PORTAL, middle, 120, 0.6, 0.6);
        particles(owner, ParticleTypes.END_ROD, middle, 30, 0.5, 0.25);
        SkillCast.ring(owner, ParticleTypes.DRAGON_BREATH, middle, 2, 40);
        sound(mount, SoundEvents.WARDEN_SONIC_BOOM, 0.5F, 1.6F);
        return false;
    }

    // Peças comuns

    /** O movimento de quem está montado é do cliente do dono, então só ele recebe o impulso. */
    private static void launch(ServerPlayer owner, Mount mount, Vec3 motion) {
        owner.connection.send(new ClientboundSetEntityMotionPacket(mount.getId(), motion));
    }

    private static List<LivingEntity> around(ServerPlayer owner, Vec3 center, double radius) {
        return SkillCast.targets(owner, AABB.ofSize(center, radius * 2, radius * 1.6, radius * 2)).stream()
                .filter(target -> target.getBoundingBox().getCenter().distanceTo(center) <= radius + target.getBbWidth() / 2).toList();
    }

    /** @param wide cosseno do ângulo aceito */
    private static List<LivingEntity> cone(ServerPlayer owner, Vec3 from, Vec3 way, double range, double wide) {
        return around(owner, from, range).stream().filter(target -> {
            Vec3 to = target.getBoundingBox().getCenter().subtract(from);
            return to.length() < 2 || to.normalize().dot(way) > wide;
        }).toList();
    }

    /** Monstros e quem já está atacando o dono. */
    static List<LivingEntity> hostile(ServerPlayer owner, AABB area) {
        return SkillCast.targets(owner, area).stream().filter(target -> target instanceof Enemy || target instanceof Mob mob && mob.getTarget() == owner).toList();
    }

    /** Dano em nome do dono, para o XP, o saque e os números de dano contarem para ele. */
    static boolean strike(ServerPlayer owner, Mount mount, LivingEntity target, float share, double away, double up) {
        float weapon = Math.max((float) owner.getAttributeValue(Attributes.ATTACK_DAMAGE), (float) owner.getAttributeValue(ModAttributes.SPELL_POWER) * SPELL_AS_WEAPON);
        target.invulnerableTime = 0;
        if (!target.hurt(owner.damageSources().playerAttack(owner), weapon * mount.kind().power(mount.steedLevel()) * share)) {
            return false;
        }
        owner.setLastHurtMob(target);
        SkillCast.pushAway(mount.position(), target, away, up);
        return true;
    }

    private static void particles(ServerPlayer owner, ParticleOptions particle, Vec3 at, int count, double spread, double speed) {
        SkillCast.particles(owner, particle, at, count, spread, speed);
    }

    private static void sound(Mount mount, SoundEvent sound, float volume, float pitch) {
        mount.level().playSound(null, mount.getX(), mount.getY(), mount.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }
}
