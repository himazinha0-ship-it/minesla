package dev.minesla.rpg.kingdom.adventure;

import dev.minesla.rpg.entity.BossShot;
import dev.minesla.rpg.entity.Hazard;
import dev.minesla.rpg.kingdom.people.Gesture;
import java.util.function.BiConsumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** As peças de que são feitos os estilos de luta e os golpes próprios dos procurados. */
final class Moves {
    /** Beber uma poção de cura. Só começa quando a cabeça de quem luta manda. */
    static final FightMove DRINK = new FightMove(Gesture.DRINK, 36, 99, 0, 0, 99, (fighter, target, age) -> {
        if (age % 5 == 3 && age < 32) {
            fighter.sound(SoundEvents.GENERIC_DRINK, 0.7F, 1);
        } else if (age == 32) {
            fighter.drunk();
        }
    });

    private Moves() {}

    private static FightMove.Action at(int tick, BiConsumer<Fighter, LivingEntity> action) {
        return (fighter, target, age) -> {
            if (age == tick) {
                action.accept(fighter, target);
            }
        };
    }

    static FightMove slash(double reach, float strength) {
        return new FightMove(Gesture.RAISE, 18, 9, 6, 0, reach + 0.4, at(9, (fighter, target) -> fighter.sweep(reach, 120, strength, 0.35)));
    }

    /** Avança com a arma na frente. */
    static FightMove lunge(double from, float strength) {
        return new FightMove(Gesture.REACH, 22, 10, 70, 3, from, (fighter, target, age) -> {
            if (age == 8) {
                fighter.dash(target, 1.15, 0.12);
            } else if (age >= 10 && age <= 15 && fighter.distanceTo(target) < 2.6) {
                fighter.sweep(2.8, 70, strength, 0.6);
                fighter.stopAt(16);
            }
        });
    }

    static FightMove slam(float strength) {
        return new FightMove(Gesture.RAISE, 30, 15, 90, 0, 3.6, at(15, (fighter, target) -> fighter.slam(2, 2.8, strength)));
    }

    /** Salta e cai batendo no chão. */
    static FightMove leapSlam(float strength) {
        return new FightMove(Gesture.CHEER, 34, 20, 120, 3.5, 11, (fighter, target, age) -> {
            if (age == 9) {
                fighter.dash(target, Math.min(1.1, fighter.distanceTo(target) * 0.13), 0.55);
            } else if (age == 20) {
                fighter.slam(0.6, 3.1, strength);
            }
        });
    }

    static FightMove spin(int turns, float strength) {
        return new FightMove(Gesture.CHEER, 14 + turns * 6, 12, 100, 0, 3.2, (fighter, target, age) -> {
            if (age >= 12 && (age - 12) % 6 == 0) {
                fighter.sweep(3, 360, strength, 0.3);
            }
        });
    }

    /** Golpes curtos em sequência. */
    static FightMove flurry(int hits, float strength) {
        return new FightMove(Gesture.REACH, 10 + hits * 5, 8, 80, 0, 2.6, (fighter, target, age) -> {
            if (age >= 8 && (age - 8) % 5 == 0) {
                fighter.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
                fighter.sweep(2.4, 80, strength, 0.12);
            }
        });
    }

    static FightMove guard() {
        return new FightMove(Gesture.GUARD, 12, 2, 150, 0, 7, at(2, (fighter, target) -> fighter.raiseGuard(45)));
    }

    /** Some e golpeia pelas costas. */
    static FightMove ambush(float strength) {
        return new FightMove(Gesture.BOW, 30, 21, 110, 2.5, 14, (fighter, target, age) -> {
            if (age == 8) {
                fighter.blinkBehind(target, 1.9);
            } else if (age == 12) {
                fighter.setGesture(Gesture.RAISE);
            } else if (age == 21) {
                fighter.sweep(2.4, 100, strength, 0.4);
            }
        });
    }

    static FightMove arrow(float strength) {
        return new FightMove(Gesture.AIM, 26, 18, 14, 3, 22, at(18, (fighter, target) -> fighter.arrow(target, 0, strength)));
    }

    static FightMove volley(int arrows, float strength) {
        return new FightMove(Gesture.AIM, 32, 24, 110, 4, 18, at(24, (fighter, target) -> {
            for (int i = 0; i < arrows; i++) {
                fighter.arrow(target, (i - (arrows - 1) / 2F) * 8, strength);
            }
        }));
    }

    static FightMove retreat() {
        return new FightMove(Gesture.NONE, 12, 1, 70, 0, 4, at(1, Fighter::backStep));
    }

    static FightMove bolt(BossShot.Kind kind, float strength) {
        return new FightMove(Gesture.REACH, 24, 14, 24, 0, 20, at(14, (fighter, target) -> fighter.shoot(kind, target, 0, 0.95, strength)));
    }

    static FightMove fan(BossShot.Kind kind, int shots, float spread, float strength) {
        return new FightMove(Gesture.CHEER, 34, 20, 120, 2, 16, at(20, (fighter, target) -> {
            for (int i = 0; i < shots; i++) {
                fighter.shoot(kind, target, (i - (shots - 1) / 2F) * spread, 0.8, strength);
            }
        }));
    }

    /** Marca o chão embaixo do alvo, {@code times} vezes seguidas. */
    static FightMove mark(Hazard.Kind kind, int times, float strength) {
        return new FightMove(Gesture.CHEER, 24 + times * 8, 14, 110, 0, 18, (fighter, target, age) -> {
            if (age >= 14 && (age - 14) % 8 == 0 && (age - 14) / 8 < times) {
                fighter.hazard(kind, target.position(), 20, strength);
            }
        });
    }

    /** Um anel de perigos em volta de quem ataca. */
    static FightMove ring(Hazard.Kind kind, int count, double radius, float strength) {
        return new FightMove(Gesture.CHEER, 34, 18, 150, 0, 7, at(18, (fighter, target) -> {
            for (int i = 0; i < count; i++) {
                double angle = i * Mth.TWO_PI / count;
                fighter.hazard(kind, fighter.position().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius), 14, strength);
            }
        }));
    }

    /** Uma fileira de perigos na direção do alvo. */
    static FightMove line(Hazard.Kind kind, int count, float strength) {
        return new FightMove(Gesture.RAISE, 34, 16, 120, 0, 13, at(16, (fighter, target) -> {
            Vec3 way = target.position().subtract(fighter.position()).multiply(1, 0, 1).normalize();
            fighter.sound(SoundEvents.MACE_SMASH_GROUND, 0.9F, 0.8F);
            for (int i = 0; i < count; i++) {
                fighter.hazard(kind, fighter.position().add(way.scale(2 + i * 1.7)), 8 + i * 3, strength);
            }
        }));
    }

    /** Cura a si mesmo e quem luta do seu lado. */
    static FightMove heal(float share) {
        return new FightMove(Gesture.CHEER, 36, 24, 260, 0, 24, at(24, (fighter, target) -> {
            for (LivingEntity each : fighter.level().getEntitiesOfClass(LivingEntity.class, fighter.getBoundingBox().inflate(9), fighter::isFriend)) {
                each.heal(each.getMaxHealth() * share);
                fighter.particles(ParticleTypes.HEART, each.position().add(0, each.getBbHeight() + 0.2, 0), 5, 0.4, 0.02);
            }
            fighter.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.2F);
        }));
    }

    /** Uma nuvem de fumaça que deixa lento e cego por pouco tempo. */
    static FightMove smoke() {
        return new FightMove(Gesture.BOW, 20, 8, 200, 0, 6, at(8, (fighter, target) -> {
            fighter.particles(ParticleTypes.CAMPFIRE_COSY_SMOKE, fighter.position().add(0, 0.6, 0), 40, 1.6, 0.02);
            fighter.sound(SoundEvents.FIRE_EXTINGUISH, 0.8F, 0.8F);
            for (LivingEntity each : dev.minesla.rpg.boss.Foes.in(fighter, fighter.getBoundingBox().inflate(4))) {
                each.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40), fighter);
                each.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), fighter);
            }
            fighter.backStep(target);
        }));
    }

    /** Junta duas partes: a pose e os tempos são os da primeira. */
    static FightMove both(FightMove first, FightMove second) {
        return new FightMove(first.pose(), Math.max(first.length(), second.length()), first.hit(), Math.max(first.cooldown(), second.cooldown()),
                first.min(), first.max(), (fighter, target, age) -> {
                    FightMove now = fighter.move();
                    first.action().tick(fighter, target, age);
                    if (fighter.move() == now) {
                        second.action().tick(fighter, target, age);
                    }
                });
    }
}
