package dev.minesla.rpg.mob;

import dev.minesla.rpg.entity.BossShot;
import dev.minesla.rpg.entity.Hazard;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Os golpes de cada mob. Os ticks de impacto acompanham as animações de {@code gerar_mobs.py}. */
public final class MobAttacks {
    // Ticks de impacto das animações.
    private static final int SLASH = 10;
    private static final int THRUST = 11;
    private static final int OVERHEAD = 15;
    private static final int CAST = 16;
    private static final int BITE = 8;
    private static final int LEAP = 10;
    private static final int BURST = 12;
    private static final int SHOOT = 12;
    private static final int DIVE = 12;

    private static final Map<MobKind, List<MobAttack>> ATTACKS = new EnumMap<>(MobKind.class);

    static {
        put(MobKind.GRAVE_SOLDIER, slash(2.2, 1));
        put(MobKind.GRAVEDIGGER, slash(2.4, 0.8F), overhead(90, 2, 7, (mob, target) -> line(mob, Hazard.Kind.TOMBSTONE, 4, 0.9F)));
        put(MobKind.WAILING_SOUL, shoot(BossShot.Kind.SOUL, 0.55, 1, 45, true));
        put(MobKind.BONE_CRAWLER, bite(1.4, 1), leap(1.2F));

        put(MobKind.CORRUPTED_APPRENTICE, cast(50, (mob, target) -> mob.shoot(BossShot.Kind.VOID, target, 0, 0.9, 1)),
                cast(110, (mob, target) -> mob.hazard(Hazard.Kind.ARCANE_RUNE, target.position(), 22, 1.2F)));
        put(MobKind.ENCHANTED_ARMOR, slash(2.4, 1), overhead(80, 0, 3, (mob, target) -> mob.slam(2.2, 2.2, 1.5F)));
        put(MobKind.LIVING_GRIMOIRE, shoot(BossShot.Kind.FIRE, 0.7, 1, 50, false), shoot(BossShot.Kind.ICE, 0.7, 0.8F, 50, false));
        put(MobKind.HOMUNCULUS, slash(1.6, 1));

        put(MobKind.INFERNAL_SMITH, slash(2.5, 0.9F), overhead(100, 1, 7, (mob, target) -> {
            mob.slam(2.2, 2, 1.2F);
            line(mob, Hazard.Kind.FISSURE, 4, 0.35F);
        }));
        put(MobKind.EMBER_HOUND, bite(1.6, 1), leap(1.2F));
        put(MobKind.SLAG_GOLEM, overhead(50, 0, 3.4, (mob, target) -> mob.slam(1.8, 3, 1.3F)),
                cast(90, (mob, target) -> mob.shoot(BossShot.Kind.ROCK, target, 0, 1, 1).lob(target.position(), 22)));
        put(MobKind.LIVING_SPARK, shoot(BossShot.Kind.FIRE, 0.8, 0.8F, 45, false), dive(1, 80));

        put(MobKind.ASH_ACOLYTE, cast(60, (mob, target) -> mob.hazard(Hazard.Kind.FIRE_PILLAR, target.position(), 20, 1)),
                cast(80, (mob, target) -> mob.shoot(BossShot.Kind.FIRE, target, 0, 0.8, 0.9F)));
        put(MobKind.FLAGELLANT, slash(2, 0.9F), flurry(2.2, 0.55F));
        put(MobKind.CHARRED_GARGOYLE, dive(1.2F, 40), shoot(BossShot.Kind.FIRE, 0.7, 0.7F, 100, false));
        put(MobKind.WALKING_CENSER, bite(1.8, 0.9F), burst(110, 6, (mob, target) -> {
            mob.hazard(Hazard.Kind.ASH, mob.position(), 8, 0.4F);
            mob.hazard(Hazard.Kind.ASH, target.position(), 24, 0.4F);
        }));

        put(MobKind.VOID_SENTINEL, thrust(4, 1.1F), slash(2.6, 0.9F));
        put(MobKind.WANDERING_EYE, shoot(BossShot.Kind.VOID, 0.65, 1, 40, true), shoot(3, BossShot.Kind.VOID, 0.8, 0.7F, 110));
        put(MobKind.DEVOURER, bite(1.8, 1), leap(1.2F));
        put(MobKind.RIFT_WEAVER, cast(170, (mob, target) -> mob.hazard(Hazard.Kind.VOID_RIFT, target.position(), 24, 0.6F)),
                cast(55, (mob, target) -> mob.shoot(BossShot.Kind.VOID, target, 0, 0.9, 1).follow(target)),
                new MobAttack("cast", 28, CAST, 90, 0, 3.5, at(CAST, (mob, target) -> mob.blinkAway(target))));

        put(MobKind.LOST_ASTRONOMER, cast(90, (mob, target) -> {
            for (int i = 0; i < 3; i++) {
                double angle = mob.getRandom().nextDouble() * Mth.TWO_PI;
                double away = i == 0 ? 0 : 2.4;
                mob.hazard(Hazard.Kind.STAR, target.position().add(Math.cos(angle) * away, 0, Math.sin(angle) * away), 20 + i * 6, 1);
            }
        }), cast(55, (mob, target) -> mob.shoot(BossShot.Kind.STAR, target, 0, 0.9, 0.9F)));
        put(MobKind.CELESTIAL_AUTOMATON, slash(2.6, 0.9F), overhead(80, 0, 4, (mob, target) -> {
            mob.slam(2, 2.6, 1.3F);
            mob.hazard(Hazard.Kind.STAR, target.position(), 18, 0.8F);
        }));
        put(MobKind.SERPENT_HATCHLING, dive(1.1F, 45), shoot(BossShot.Kind.STAR, 0.8, 0.8F, 70, false));
        put(MobKind.CRYSTAL_CRAB, bite(2, 1), burst(100, 7, (mob, target) -> {
            for (int i = 0; i < 5; i++) {
                double angle = i * Mth.TWO_PI / 5;
                mob.hazard(Hazard.Kind.STAR, mob.position().add(Math.cos(angle) * 3, 0, Math.sin(angle) * 3), 18, 0.8F);
            }
            mob.hazard(Hazard.Kind.STAR, target.position(), 24, 0.8F);
        }));
    }

    private MobAttacks() {}

    private static void put(MobKind kind, MobAttack... attacks) {
        ATTACKS.put(kind, List.of(attacks));
    }

    public static List<MobAttack> of(MobKind kind) {
        return ATTACKS.get(kind);
    }

    private static MobAttack.Action at(int tick, BiConsumer<DungeonMob, LivingEntity> action) {
        return (mob, target, age) -> {
            if (age == tick) {
                action.accept(mob, target);
            }
        };
    }

    // Corpo a corpo

    private static MobAttack slash(double reach, float strength) {
        return new MobAttack("slash", 20, SLASH - 3, 14, 0, reach, at(SLASH, (mob, target) -> {
            mob.trail(20, 70, -140, (float) reach);
            mob.sweep(reach, 130, strength, 0.35);
        }));
    }

    private static MobAttack thrust(double reach, float strength) {
        return new MobAttack("thrust", 22, THRUST - 3, 40, 1.5, reach, at(THRUST, (mob, target) -> {
            mob.sound(SoundEvents.TRIDENT_THROW.value(), 0.8F, 0.8F);
            mob.sweep(reach, 40, strength, 0.7);
        }));
    }

    /** Dois golpes seguidos. */
    private static MobAttack flurry(double reach, float strength) {
        return new MobAttack("flurry", 26, SLASH - 3, 60, 0, reach, (mob, target, age) -> {
            if (age == SLASH || age == SLASH + 6) {
                mob.trail(age == SLASH ? 20 : -20, age == SLASH ? 70 : -70, age == SLASH ? -140 : 140, (float) reach);
                // O segundo golpe vem antes de a invulnerabilidade do primeiro acabar.
                target.invulnerableTime = 0;
                mob.sweep(reach, 120, strength, 0.2);
            }
        });
    }

    private static MobAttack overhead(int cooldown, double min, double max, BiConsumer<DungeonMob, LivingEntity> action) {
        return new MobAttack("overhead", 28, OVERHEAD - 4, cooldown, min, max, at(OVERHEAD, (mob, target) -> {
            mob.thump();
            action.accept(mob, target);
        }));
    }

    private static MobAttack bite(double reach, float strength) {
        return new MobAttack("bite", 16, BITE - 2, 14, 0, reach, at(BITE, (mob, target) -> {
            mob.sound(SoundEvents.EVOKER_FANGS_ATTACK, 0.6F, 1.3F);
            mob.sweep(reach, 110, strength, 0.3);
        }));
    }

    /** Agacha e salta; fere quem estiver no caminho. */
    private static MobAttack leap(float strength) {
        return new MobAttack("leap", 28, LEAP - 2, 70, 2.5, 8, (mob, target, age) -> {
            if (age == LEAP) {
                mob.leapAt(target);
            } else if (age > LEAP && age < LEAP + 12) {
                mob.ram(strength);
            }
        });
    }

    /** Mergulho dos voadores. */
    private static MobAttack dive(float strength, int cooldown) {
        return new MobAttack("dive", 28, DIVE - 2, cooldown, 1.5, 9, (mob, target, age) -> {
            if (age == DIVE) {
                Vec3 way = target.getBoundingBox().getCenter().subtract(mob.getBoundingBox().getCenter());
                mob.setDeltaMovement(way.normalize().scale(0.95));
                mob.sound(SoundEvents.PHANTOM_SWOOP, 1, 1);
            } else if (age > DIVE && age < DIVE + 11) {
                mob.ram(strength);
            }
        });
    }

    // À distância

    private static MobAttack cast(int cooldown, BiConsumer<DungeonMob, LivingEntity> action) {
        return new MobAttack("cast", 28, CAST, cooldown, 0, 14, at(CAST, (mob, target) -> {
            mob.sound(SoundEvents.EVOKER_CAST_SPELL, 0.7F, 1.2F);
            action.accept(mob, target);
        }));
    }

    private static MobAttack shoot(BossShot.Kind shot, double speed, float strength, int cooldown, boolean follows) {
        return new MobAttack("shoot", 22, SHOOT, cooldown, 0, 14, at(SHOOT, (mob, target) -> {
            BossShot fired = mob.shoot(shot, target, 0, speed, strength);
            if (follows) {
                fired.follow(target);
            }
        }));
    }

    /** Leque de disparos. */
    private static MobAttack shoot(int count, BossShot.Kind shot, double speed, float strength, int cooldown) {
        return new MobAttack("shoot", 22, SHOOT, cooldown, 0, 14, at(SHOOT, (mob, target) -> {
            for (int i = 0; i < count; i++) {
                mob.shoot(shot, target, (i - (count - 1) / 2F) * 18, speed, strength);
            }
        }));
    }

    private static MobAttack burst(int cooldown, double max, BiConsumer<DungeonMob, LivingEntity> action) {
        return new MobAttack("burst", 26, BURST - 3, cooldown, 0, max, at(BURST, (mob, target) -> {
            mob.thump();
            action.accept(mob, target);
        }));
    }

    /** Uma fileira de perigos à frente, um depois do outro. */
    private static void line(DungeonMob mob, Hazard.Kind kind, int count, float strength) {
        for (int i = 0; i < count; i++) {
            mob.hazard(kind, mob.position().add(mob.forward().scale(1.8 + i * 1.6)), 8 + i * 4, strength);
        }
    }

    /** O que um golpe deixa no alvo além do dano. */
    static void afflict(DungeonMob mob, LivingEntity target) {
        switch (mob.kind()) {
            case EMBER_HOUND, LIVING_SPARK, CHARRED_GARGOYLE -> target.igniteForSeconds(3);
            case DEVOURER -> mob.heal(mob.getMaxHealth() * 0.1F);
            case BONE_CRAWLER -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0, false, false, true));
            case SERPENT_HATCHLING -> mob.particles(ParticleTypes.END_ROD, target.getEyePosition(), 8, 0.3, 0.05);
            default -> { }
        }
    }
}
