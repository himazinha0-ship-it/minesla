package dev.minesla.rpg.kingdom.wild;

import static dev.minesla.rpg.kingdom.wild.WildAttacks.at;
import static dev.minesla.rpg.kingdom.wild.WildAttacks.strike;

import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Os golpes dos monstros de Solária. Os ticks de impacto acompanham {@code bichos_solaria.py}. O fogo queima quem apanha, nunca o mundo. */
final class SolariaAttacks {
    private static final int PINCH = 9;
    private static final int STING = 13;
    private static final int SNAP = 8;
    private static final int SNAP_AGAIN = 15;
    private static final int LAUGH = 10;
    private static final int MAUL = 9;
    private static final int MAUL_AGAIN = 17;
    private static final int POUNCE = 12;
    private static final int ROAR = 18;
    private static final int CLAW = 10;
    private static final int DRAIN = 12;
    private static final int KICK = 9;
    private static final int EMERGE = 20;

    private static final double ROAR_RADIUS = 6;
    private static final double PACK = 16;

    private SolariaAttacks() {}

    static void fill(Map<WildKind, List<WildAttack>> attacks) {
        attacks.put(WildKind.EMBER_SCORPION, List.of(strike("pinch", 20, PINCH, 14, 1.8, 120, 0.9F, 0.2, SoundEvents.TURTLE_EGG_CRACK),
                strike("sting", 26, STING, 60, 2.6, 60, 1.2F, 0.3, SoundEvents.BEE_STING)));
        attacks.put(WildKind.HYENA, List.of(twice("bite", 24, SNAP, SNAP_AGAIN, 14, 1.5, 0.8F), laugh()));
        attacks.put(WildKind.FIRE_LION, List.of(twice("maul", 28, MAUL, MAUL_AGAIN, 16, 2.3, 0.7F), pounce(), roar()));
        attacks.put(WildKind.MUMMIFIED_ZOMBIE, List.of(strike("claw", 22, CLAW, 16, 1.7, 120, 1, 0.4, SoundEvents.PLAYER_ATTACK_SWEEP),
                strike("drain", 32, DRAIN, 90, 2, 70, 1.1F, 0, SoundEvents.HUSK_CONVERTED_TO_ZOMBIE)));
        attacks.put(WildKind.DUNE_SPIDER, List.of(WildAttacks.bite(1.6, 1), kick(), ambush()));
    }

    /** O que cada golpe deixa em quem foi ferido. */
    static void afflict(WildKind kind, WildAttack attack, LivingEntity target) {
        switch (kind) {
            case EMBER_SCORPION -> {
                if (attack.animation().equals("sting")) {
                    target.igniteForSeconds(4);
                }
            }
            case FIRE_LION -> target.igniteForSeconds(attack.animation().equals("roar") ? 4 : 2);
            case MUMMIFIED_ZOMBIE -> {
                boolean drained = attack.animation().equals("drain");
                target.addEffect(new MobEffectInstance(MobEffects.HUNGER, 100, drained ? 2 : 0));
                if (target instanceof Player player) {
                    // Cada 4 de exaustão tiram um ponto, primeiro da saturação.
                    player.causeFoodExhaustion(drained ? 16 : 6);
                }
            }
            case DUNE_SPIDER -> {
                if (attack.animation().equals("kick")) {
                    target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0, false, false, true));
                }
            }
            default -> { }
        }
    }

    private static WildAttack twice(String animation, int length, int first, int second, int cooldown, double reach, float strength) {
        return new WildAttack(animation, length, second - 3, cooldown, 0, reach, (fight, target, age) -> {
            if (age == first || age == second) {
                fight.sound(SoundEvents.FOX_BITE, 0.9F, animation.equals("maul") ? 0.6F : 1);
                fight.sweep(reach, 120, strength, age == first ? 0.05 : 0.4);
                // Sem isto, a invulnerabilidade do primeiro golpe engoliria o segundo.
                if (age == first && target.invulnerableTime > 0) {
                    target.invulnerableTime = Math.min(target.invulnerableTime, 10 + second - first - 1);
                }
            }
        });
    }

    /** Chama o bando: as hienas em volta correm mais e vão atrás do mesmo alvo. Não fere. */
    private static WildAttack laugh() {
        return new WildAttack("laugh", 28, LAUGH, 300, 4, 18, at(LAUGH, (fight, target) -> {
            Mob mob = fight.body();
            fight.sound(SoundEvents.WITCH_CELEBRATE, 1.4F, 1.5F);
            for (WildMonster other : mob.level().getEntitiesOfClass(WildMonster.class, mob.getBoundingBox().inflate(PACK), WildMonster::isAlive)) {
                if (other.kind() == WildKind.HYENA) {
                    other.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 1));
                    if (other.getTarget() == null) {
                        other.setTarget(target);
                    }
                }
            }
        }));
    }

    private static WildAttack pounce() {
        return new WildAttack("pounce", 32, POUNCE - 2, 90, 3, 9, (fight, target, age) -> {
            if (age == POUNCE) {
                fight.leapAt(target);
            } else if (age > POUNCE && age < POUNCE + 13) {
                fight.particles(ParticleTypes.FLAME, fight.body().position().add(0, 0.8, 0), 6, 0.5);
                fight.ram(1.1F, 0.7);
            }
        });
    }

    /** Inspira e ruge: uma onda de calor em volta dele. */
    private static WildAttack roar() {
        return new WildAttack("roar", 40, ROAR - 6, 200, 0, ROAR_RADIUS - 0.5, (fight, target, age) -> {
            Vec3 middle = fight.body().position().add(0, 0.6, 0);
            if (age == 2) {
                fight.sound(SoundEvents.BLAZE_AMBIENT, 1.2F, 0.6F);
            } else if (age < ROAR) {
                fight.particles(ParticleTypes.SMALL_FLAME, middle.add(0, 1, 0), 4, 0.8);
            } else if (age == ROAR) {
                fight.sound(SoundEvents.RAVAGER_ROAR, 1.6F, 0.9F);
                for (int i = 0; i < 36; i++) {
                    Vec3 way = new Vec3(Math.cos(i * Math.PI / 18), 0, Math.sin(i * Math.PI / 18));
                    fight.particles(ParticleTypes.FLAME, middle.add(way.scale(ROAR_RADIUS * (i % 3 + 1) / 3)), 3, 0.25);
                }
                fight.burst(ROAR_RADIUS, 0.8F, 1.1);
            }
        });
    }

    private static WildAttack kick() {
        return new WildAttack("kick", 22, KICK - 3, 100, 0, 3.2, at(KICK, (fight, target) -> {
            Vec3 way = target.position().subtract(fight.body().position()).multiply(0.5, 0, 0.5);
            fight.sound(SoundEvents.SAND_BREAK, 1.2F, 0.8F);
            sand(fight, fight.body().position().add(way).add(0, 0.9, 0), 50, 0.7);
            fight.sweep(3.2, 70, 0.5F, 0.3);
        }));
    }

    /** Some na areia e salta dela em cima do alvo. */
    private static WildAttack ambush() {
        return new WildAttack("ambush", 38, EMERGE - 1, 120, 2.5, 9, (fight, target, age) -> {
            if (age < EMERGE && age % 4 == 0) {
                fight.sound(SoundEvents.SAND_HIT, 0.8F, 0.7F);
                sand(fight, fight.body().position().add(0, 0.2, 0), 14, 0.6);
            } else if (age == EMERGE) {
                sand(fight, fight.body().position().add(0, 0.4, 0), 70, 0.8);
                fight.leapAt(target);
            } else if (age > EMERGE && age < EMERGE + 13) {
                fight.ram(1.3F, 0.5);
            }
        });
    }

    private static void sand(WildFight fight, Vec3 at, int count, double spread) {
        fight.particles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()), at, count, spread);
    }
}
