package dev.minesla.rpg.kingdom.wild;

import dev.minesla.rpg.entity.BossShot;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;

/** Os golpes de cada bicho. Os ticks de impacto acompanham {@code gerar_bichos.py} e, nos humanoides, {@code gerar_mobs.py}. */
public final class WildAttacks {
    private static final int BITE = 8;
    private static final int SWIPE = 10;
    private static final int SLASH = 10;
    private static final int LEAP = 10;
    private static final int CHARGE = 10;
    private static final int SPIT = 12;
    private static final int OVERHEAD = 15;
    private static final int CAST = 16;
    // Trovália
    private static final int BUTT = 9;
    private static final int TALONS = 10;
    private static final int DIVE = 14;
    private static final int GORE = 8;
    private static final int STAMPEDE = 14;
    private static final int HOOK = 12;
    private static final int POUND = 16;
    private static final int ARC = 20;
    private static final int BASH = 8;
    private static final int SHOOT = 20;
    private static final int FUSE = 30;
    /** O creeper desiste se o alvo se afastar mais que isto. */
    private static final double FUSE_RANGE = 6;

    private static final Map<WildKind, List<WildAttack>> ATTACKS = new EnumMap<>(WildKind.class);

    static {
        put(WildKind.MOOSE, bite(2, 0.7F), charge(1.2F));

        put(WildKind.ICE_WOLF, bite(1.5, 1), leap(1.1F));
        put(WildKind.CAVE_BEAR, swipe(2.3, 1), bite(1.8, 0.9F), charge(1.2F));
        put(WildKind.SNOW_TROLL, slash(3, 1, 40), overhead(4.5, 3, 1.4F), throwIce(1));
        put(WildKind.FROZEN_ZOMBIE, slash(1.8, 1, 20));
        put(WildKind.ICE_SPIDER, bite(1.6, 1), leap(1), spit(0.8F));

        // Trovália
        put(WildKind.SHOCK_RAM, strike("butt", 20, BUTT, 24, 1.6, 100, 1, 1, SoundEvents.GOAT_RAM_IMPACT));
        put(WildKind.STORM_FALCON, talons(1.8, 0.8F), dive(1.2F));
        put(WildKind.ELECTRIC_BOAR, strike("gore", 18, GORE, 14, 1.7, 110, 1, 0.6, SoundEvents.HOGLIN_ATTACK), stampede(1.3F));
        put(WildKind.BROKEN_COPPER_GOLEM, strike("hook", 24, HOOK, 26, 3.2, 150, 1, 0.9, SoundEvents.IRON_GOLEM_ATTACK), pound(), arc(0.9F));
        put(WildKind.LIGHTNING_SKELETON, strike("bash", 18, BASH, 30, 1.7, 110, 0.7F, 0.8, SoundEvents.PLAYER_ATTACK_KNOCKBACK), shootArrow(1));
        put(WildKind.STORM_CREEPER, burst());
        SolariaAttacks.fill(ATTACKS);
        ATTACKS.putAll(UmbraliaAttacks.table());
        EstelariaAttacks.fill(ATTACKS);
        ATTACKS.putAll(CindariaAttacks.table());
    }

    private WildAttacks() {}

    private static void put(WildKind kind, WildAttack... attacks) {
        ATTACKS.put(kind, List.of(attacks));
    }

    /** Vazio para quem só foge. */
    public static List<WildAttack> of(WildKind kind) {
        return ATTACKS.getOrDefault(kind, List.of());
    }

    static WildAttack.Action at(int tick, BiConsumer<WildFight, LivingEntity> action) {
        return (fight, target, age) -> {
            if (age == tick) {
                action.accept(fight, target);
            }
        };
    }

    static WildAttack strike(String animation, int length, int impact, int cooldown, double reach, double degrees, float strength,
            double push, SoundEvent sound) {
        return new WildAttack(animation, length, impact - 3, cooldown, 0, reach, at(impact, (fight, target) -> {
            fight.sound(sound, 0.8F, 0.9F);
            fight.sweep(reach, degrees, strength, push);
        }));
    }

    static WildAttack bite(double reach, float strength) {
        return strike("bite", 16, BITE, 14, reach, 110, strength, 0.3, SoundEvents.FOX_BITE);
    }

    private static WildAttack swipe(double reach, float strength) {
        return strike("swipe", 20, SWIPE, 16, reach, 140, strength, 0.7, SoundEvents.PLAYER_ATTACK_SWEEP);
    }

    private static WildAttack slash(double reach, float strength, int cooldown) {
        return strike("slash", 20, SLASH, cooldown, reach, 130, strength, 0.4, SoundEvents.PLAYER_ATTACK_SWEEP);
    }

    /** Agacha e salta; fere quem estiver no caminho. */
    private static WildAttack leap(float strength) {
        return new WildAttack("leap", 28, LEAP - 2, 80, 2.5, 7, (fight, target, age) -> {
            if (age == LEAP) {
                fight.leapAt(target);
            } else if (age > LEAP && age < LEAP + 12) {
                fight.ram(strength, 0.4);
            }
        });
    }

    /** Baixa a cabeça e corre em linha reta. */
    private static WildAttack charge(float strength) {
        return new WildAttack("charge", 30, CHARGE - 1, 110, 3, 9, (fight, target, age) -> {
            if (age == CHARGE) {
                fight.sound(SoundEvents.GOAT_PREPARE_RAM, 1, 0.7F);
            }
            if (age >= CHARGE && age < CHARGE + 12) {
                fight.rush(0.62);
                fight.ram(strength, 1);
            }
        });
    }

    private static WildAttack overhead(double max, double radius, float strength) {
        return new WildAttack("overhead", 28, OVERHEAD - 4, 90, 0, max, at(OVERHEAD, (fight, target) -> {
            fight.sound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 1, 0.7F);
            fight.slam(2.4, radius, strength);
        }));
    }

    private static WildAttack throwIce(float strength) {
        return new WildAttack("cast", 28, CAST, 90, 5, 16, at(CAST, (fight, target) -> fight.shoot(BossShot.Kind.ICE, target, 0.95, strength)));
    }

    // Trovália

    /** Avança com as garras. */
    private static WildAttack talons(double reach, float strength) {
        return new WildAttack("talons", 22, TALONS - 2, 20, 0, reach + 0.7, (fight, target, age) -> {
            if (age < TALONS) {
                fight.fly(target.position().add(0, 0.6, 0));
            } else if (age == TALONS) {
                fight.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, 1.3F);
                fight.sweep(reach, 150, strength, 0.4);
            }
        });
    }

    /** Sobe e mergulha em linha reta, com as asas fechadas. */
    private static WildAttack dive(float strength) {
        return new WildAttack("dive", 40, DIVE, 60, 1.8, 16, (fight, target, age) -> {
            if (age < DIVE) {
                fight.fly(fight.body().position().add(0, 3, 0));
            } else if (age == DIVE) {
                fight.sound(SoundEvents.PHANTOM_SWOOP, 1, 1.4F);
                fight.diveAt(target);
            } else if (age < DIVE + 14) {
                fight.particles(ParticleTypes.ELECTRIC_SPARK, fight.body().getBoundingBox().getCenter(), 3, 0.2);
                fight.ram(strength, 0.7);
            } else {
                fight.fly(fight.body().position().add(0, 3, 0));
            }
        });
    }

    /** Raspa o chão e dispara soltando faíscas, por mais tempo que a investida comum. Contra uma parede, fica tonto. */
    private static WildAttack stampede(float strength) {
        return new WildAttack("stampede", 40, STAMPEDE - 1, 100, 3, 12, (fight, target, age) -> {
            if (age == 2) {
                fight.sound(SoundEvents.HOGLIN_ANGRY, 1, 0.8F);
            }
            if (age < STAMPEDE || age >= STAMPEDE + 18) {
                return;
            }
            fight.rush(0.7);
            fight.particles(ParticleTypes.ELECTRIC_SPARK, fight.body().position().add(0, 0.4, 0), 5, 0.4);
            fight.ram(strength, 1.2);
            if (age > STAMPEDE + 2) {
                fight.crashIntoWalls();
            }
        });
    }

    private static WildAttack pound() {
        return new WildAttack("pound", 32, POUND - 4, 90, 0, 4.5, at(POUND, (fight, target) -> {
            fight.sound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 1, 0.6F);
            fight.sound(SoundEvents.LIGHTNING_BOLT_IMPACT, 0.5F, 1.2F);
            fight.slam(1.6, 3.6, 1.3F);
        }));
    }

    /** O núcleo exposto carrega à vista de todos e solta um raio reto. */
    private static WildAttack arc(float strength) {
        return new WildAttack("arc", 34, ARC - 5, 100, 4, 14, (fight, target, age) -> {
            if (age < ARC) {
                fight.particles(ParticleTypes.ELECTRIC_SPARK, fight.body().getBoundingBox().getCenter(), 4, 0.5);
            } else if (age == ARC) {
                fight.bolt(target, 15, strength);
            }
        });
    }

    private static WildAttack shootArrow(float strength) {
        return new WildAttack("shoot", 30, SHOOT, 24, 2.5, 18, at(SHOOT, (fight, target) ->
                fight.shoot(BossShot.Kind.SPARK_ARROW, target, 1.3, strength)));
    }

    private static WildAttack burst() {
        return new WildAttack("burst", FUSE + 4, FUSE, 40, 0, 2.2, (fight, target, age) -> {
            if (age == 0) {
                fight.sound(SoundEvents.CREEPER_PRIMED, 1, 0.7F);
            }
            fight.particles(ParticleTypes.ELECTRIC_SPARK, fight.body().getBoundingBox().getCenter(), 1 + age / 5, 0.4);
            if (age < FUSE && fight.distanceTo(target) > FUSE_RANGE) {
                fight.cancel();
            } else if (age == FUSE) {
                fight.burst(4);
            }
        });
    }

    private static WildAttack spit(float strength) {
        return new WildAttack("spit", 22, SPIT, 110, 3, 12, at(SPIT, (fight, target) -> {
            fight.particles(ParticleTypes.SNOWFLAKE, fight.body().getEyePosition(), 12, 0.3);
            fight.shoot(BossShot.Kind.ICE, target, 0.75, strength);
        }));
    }
}
