package dev.minesla.rpg.boss;

import static dev.minesla.rpg.boss.BossMoves.around;
import static dev.minesla.rpg.boss.BossMoves.chest;
import static dev.minesla.rpg.boss.BossMoves.cut;
import static dev.minesla.rpg.boss.BossMoves.jump;
import static dev.minesla.rpg.boss.BossMoves.randomSpot;
import static dev.minesla.rpg.boss.BossMoves.summon;
import static dev.minesla.rpg.boss.BossMoves.whirl;

import dev.minesla.rpg.combat.skill.SkillCast;
import dev.minesla.rpg.entity.BossShot;
import dev.minesla.rpg.entity.Hazard;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.mob.MobKind;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** Os golpes dos doze bosses que só existem nas dungeons das missões da guilda, do rank E ao S. */
final class QuestBossMoves {
    private QuestBossMoves() {}

    static void fill(Map<BossKind, List<Move>> moves) {
        moves.put(BossKind.RUSTED_FOREMAN, List.of(
                slash(5), slashBack(5),
                new Move("overhead", 46, 18, 60, 0, 10, 1, QuestBossMoves::splitRock),
                new Move("throw", 36, 14, 90, 6, 40, 1, (boss, target, age) -> lobs(boss, target, age, BossShot.Kind.BOULDER, 2, 1.1F)),
                new Move("stomp", 38, 18, 120, 0, 9, 1, (boss, target, age) -> stomp(boss, age, Hazard.Kind.DEBRIS, 1)),
                new Move("cast", 46, 46, 220, 0, 40, 2, (boss, target, age) -> rain(boss, target, age, Hazard.Kind.DEBRIS, 4, 1.0F))));
        moves.put(BossKind.GOBLIN_KING, List.of(
                new Move("combo", 52, 8, 30, 0, 5, 1, (boss, target, age) -> combo(boss, age, 0.8F)),
                new Move("jump", 56, 16, 120, 4, 26, 1, (boss, target, age) -> jump(boss, target, age, Hazard.Kind.DEBRIS)),
                new Move("throw", 36, 14, 90, 5, 40, 1, (boss, target, age) -> lobs(boss, target, age, BossShot.Kind.BOMB, 3, 1.0F)),
                slash(5),
                new Move("roar", 40, 40, 400, 0, 40, 1,
                        (boss, target, age) -> call(boss, target, age, ModEntities.MOBS.get(MobKind.HOMUNCULUS).get(), 3)),
                new Move("spin", 44, 44, 160, 0, 12, 2, BossMoves::whirl)));
        moves.put(BossKind.FUNGAL_MATRON, List.of(
                new Move("slash", 32, 12, 0, 0, 5, 1, (boss, target, age) -> sporeCut(boss, age, 15, false)),
                new Move("slash_back", 30, 10, 0, 0, 5, 1, (boss, target, age) -> sporeCut(boss, age, 13, true)),
                new Move("throw", 36, 14, 80, 5, 40, 1, (boss, target, age) -> lobs(boss, target, age, BossShot.Kind.SPORE, 3, 0.9F)),
                new Move("cast", 46, 28, 140, 0, 40, 1, QuestBossMoves::garden),
                new Move("shoot", 22, 10, 30, 5, 40, 1, (boss, target, age) -> fan(boss, target, age, BossShot.Kind.SPORE_DART, 3, 0.2F, 1.0, 0.7F)),
                new Move("spin", 44, 44, 160, 0, 12, 2, (boss, target, age) -> whirlOver(boss, target, age, Hazard.Kind.SPORES))));
        moves.put(BossKind.HEADLESS_EXECUTIONER, List.of(
                slash(5),
                new Move("overhead", 46, 18, 50, 0, 7, 1, QuestBossMoves::sentence),
                new Move("dash", 42, 13, 100, 5, 22, 1, (boss, target, age) -> dash(boss, age, 0.85, 1.2F, null)),
                new Move("throw", 36, 15, 90, 5, 30, 1, QuestBossMoves::throwHead),
                new Move("shoot", 22, 10, 120, 6, 24, 1, QuestBossMoves::hook),
                new Move("spin", 44, 44, 140, 0, 12, 2, BossMoves::whirl)));
        moves.put(BossKind.FROST_KNIGHT, List.of(
                slash(5), slashBack(5),
                new Move("overhead", 46, 18, 60, 0, 14, 1, QuestBossMoves::spikeLines),
                new Move("shoot", 22, 10, 40, 4, 40, 1, (boss, target, age) -> waves(boss, target, age, BossShot.Kind.FROST_WAVE, 3, 0.3F)),
                new Move("dash", 42, 13, 110, 5, 22, 1, (boss, target, age) -> dash(boss, age, 0.9, 1.1F, Hazard.Kind.ICE_SPIKE)),
                new Move("cast", 46, 46, 200, 0, 40, 2, (boss, target, age) -> ringsIn(boss, age, Hazard.Kind.ICE_SPIKE))));
        moves.put(BossKind.SILK_WEAVER, List.of(
                new Move("flurry", 44, 8, 10, 0, 5, 1, (boss, target, age) -> flurry(boss, age, 0.6F, 0)),
                new Move("dash", 42, 13, 80, 5, 24, 1, (boss, target, age) -> dash(boss, age, 1.05, 1.0F, null)),
                new Move("shoot", 22, 10, 40, 4, 40, 1, (boss, target, age) -> fan(boss, target, age, BossShot.Kind.WEB, 3, 0.18F, 1.2, 0.7F)),
                new Move("cast", 46, 28, 140, 0, 40, 1, QuestBossMoves::trap),
                new Move("jump", 56, 16, 160, 5, 26, 1, (boss, target, age) -> jump(boss, target, age, Hazard.Kind.WEB)),
                new Move("roar", 40, 40, 400, 0, 40, 2, (boss, target, age) -> call(boss, target, age, EntityType.CAVE_SPIDER, 3))));
        moves.put(BossKind.IRON_GENERAL, List.of(
                new Move("combo", 52, 8, 20, 0, 6, 1, (boss, target, age) -> combo(boss, age, 0.9F)),
                new Move("thrust", 34, 13, 30, 0, 8, 1, BossMoves::thrust),
                new Move("dash", 42, 13, 100, 6, 24, 1, (boss, target, age) -> dash(boss, age, 0.95, 1.2F, null)),
                new Move("spin", 44, 44, 120, 0, 12, 1, BossMoves::whirl),
                new Move("overhead", 46, 18, 100, 0, 14, 1, QuestBossMoves::barrage),
                new Move("roar", 40, 40, 460, 0, 40, 2, QuestBossMoves::rally)));
        moves.put(BossKind.ABYSSAL_PRIEST, List.of(
                new Move("thrust", 34, 13, 20, 0, 8, 1, BossMoves::thrust),
                new Move("shoot", 22, 10, 20, 4, 40, 1, (boss, target, age) -> fan(boss, target, age, BossShot.Kind.WATER, 5, 0.2F, 0.95, 0.8F)),
                new Move("cast", 46, 28, 100, 0, 40, 1, QuestBossMoves::geysers),
                new Move("stomp", 38, 18, 120, 0, 10, 1, (boss, target, age) -> stomp(boss, age, Hazard.Kind.GEYSER, 2)),
                new Move("channel", 72, 72, 240, 0, 40, 1, QuestBossMoves::whirlpool),
                new Move("spin", 44, 44, 200, 0, 40, 2, (boss, target, age) -> spiral(boss, age, Hazard.Kind.GEYSER))));
        moves.put(BossKind.THUNDER_HERALD, List.of(
                new Move("combo", 52, 8, 20, 0, 6, 1, (boss, target, age) -> combo(boss, age, 0.9F)),
                new Move("dash", 42, 13, 60, 5, 28, 1, (boss, target, age) -> dash(boss, age, 1.2, 1.1F, Hazard.Kind.LIGHTNING)),
                new Move("overhead", 46, 18, 80, 0, 18, 1, QuestBossMoves::boltLines),
                new Move("jump", 56, 16, 120, 5, 28, 1, (boss, target, age) -> jump(boss, target, age, Hazard.Kind.LIGHTNING)),
                new Move("shoot", 22, 10, 40, 5, 40, 1, (boss, target, age) -> fan(boss, target, age, BossShot.Kind.LIGHTNING, 5, 0.16F, 1.35, 0.7F)),
                new Move("channel", 72, 72, 240, 0, 40, 2, QuestBossMoves::storm)));
        moves.put(BossKind.CRIMSON_COUNT, List.of(
                new Move("flurry", 44, 8, 10, 0, 6, 1, (boss, target, age) -> flurry(boss, age, 0.65F, 0.012F)),
                new Move("thrust", 34, 13, 20, 0, 8, 1, BossMoves::thrust),
                new Move("dash", 42, 13, 60, 5, 26, 1, (boss, target, age) -> dash(boss, age, 1.15, 1.1F, Hazard.Kind.BLOOD)),
                new Move("shoot", 22, 10, 40, 4, 40, 1, (boss, target, age) -> waves(boss, target, age, BossShot.Kind.BLOOD_WAVE, 3, 0.28F)),
                new Move("cast", 46, 28, 140, 0, 40, 1, QuestBossMoves::pools),
                new Move("channel", 72, 72, 300, 0, 40, 2, QuestBossMoves::feast)));
        moves.put(BossKind.ETERNAL_CLOCKMAKER, List.of(
                new Move("combo", 52, 8, 20, 0, 6, 1, (boss, target, age) -> combo(boss, age, 0.9F)),
                new Move("shoot", 22, 10, 20, 4, 40, 1, (boss, target, age) -> fan(boss, target, age, BossShot.Kind.GEAR, 5, 0.2F, 1.1, 0.8F)),
                new Move("overhead", 46, 18, 60, 0, 14, 1, QuestBossMoves::clockHand),
                new Move("cast", 46, 46, 140, 0, 40, 1, QuestBossMoves::twelveHours),
                new Move("jump", 56, 16, 140, 5, 28, 1, (boss, target, age) -> jump(boss, target, age, Hazard.Kind.CLOCK)),
                new Move("channel", 72, 72, 300, 0, 40, 2, QuestBossMoves::timeStop)));
        moves.put(BossKind.ECLIPSE_SERAPH, List.of(
                new Move("combo", 52, 8, 20, 0, 6, 1, (boss, target, age) -> combo(boss, age, 0.95F)),
                new Move("dash", 42, 13, 50, 5, 28, 1, (boss, target, age) -> dash(boss, age, 1.2, 1.1F, Hazard.Kind.ECLIPSE)),
                new Move("shoot", 22, 10, 30, 4, 40, 1, (boss, target, age) -> waves(boss, target, age, BossShot.Kind.ECLIPSE_WAVE, 5, 0.3F)),
                new Move("channel", 72, 72, 160, 3, 40, 1, QuestBossMoves::orbs),
                new Move("jump", 56, 16, 140, 5, 28, 1, (boss, target, age) -> jump(boss, target, age, Hazard.Kind.ECLIPSE)),
                new Move("cast", 46, 46, 180, 0, 40, 2, QuestBossMoves::eclipse)));
        // O boss da pesca: a mesma linha, só que ao contrário.
        moves.put(BossKind.DROWNED_ADMIRAL, List.of(
                new Move("combo", 52, 8, 20, 0, 6, 1, (boss, target, age) -> combo(boss, age, 0.9F)),
                new Move("shoot", 22, 10, 90, 5, 24, 1, QuestBossMoves::hook),
                new Move("overhead", 46, 18, 60, 0, 14, 1, QuestBossMoves::dropAnchor),
                new Move("throw", 36, 14, 80, 6, 40, 1, (boss, target, age) -> lobs(boss, target, age, BossShot.Kind.BOMB, 3, 1.0F)),
                new Move("stomp", 38, 18, 120, 0, 10, 1, (boss, target, age) -> stomp(boss, age, Hazard.Kind.GEYSER, 1)),
                new Move("roar", 40, 40, 460, 0, 40, 1, (boss, target, age) -> call(boss, target, age, EntityType.DROWNED, 3)),
                new Move("channel", 72, 72, 260, 0, 40, 2, QuestBossMoves::whirlpool),
                new Move("cast", 46, 46, 200, 0, 40, 2, QuestBossMoves::broadside)));
    }

    // Peças que vários bosses dividem

    private static Move slash(double max) {
        return new Move("slash", 32, 12, 0, 0, max, 1, (boss, target, age) -> cut(boss, age, 15, false, 1.0F));
    }

    private static Move slashBack(double max) {
        return new Move("slash_back", 30, 10, 0, 0, max, 1, (boss, target, age) -> cut(boss, age, 13, true, 1.0F));
    }

    /** Três cortes. Entre um e outro o boss ainda acompanha o alvo de leve. */
    private static void combo(BossEntity boss, int age, float strength) {
        if (age > 13 && age < 31 && boss.getTarget() != null) {
            boss.turnTo(boss.getTarget().position(), 5);
        }
        cut(boss, age, 12, false, strength);
        cut(boss, age, 22, true, strength);
        cut(boss, age, 34, false, strength * 1.4F);
    }

    /** Quatro estocadas rápidas. {@code drain} é a parte da vida que cada acerto devolve ao boss. */
    private static void flurry(BossEntity boss, int age, float strength, float drain) {
        if (age == 10 || age == 16 || age == 22 || age == 28) {
            boss.setDeltaMovement(boss.forward().scale(0.35).add(0, boss.getDeltaMovement().y, 0));
            boss.trail(age % 4 == 2 ? 20 : -20, 40, -80, 2, 6);
            if (boss.sweep(4.8, 80, strength, 0.15) && drain > 0) {
                boss.heal(boss.getMaxHealth() * drain);
                boss.particles(ParticleTypes.DAMAGE_INDICATOR, boss.position().add(0, 2, 0), 8, 0.5, 0.1);
            }
        }
    }

    /** Investida em linha reta. Fere quem estiver no caminho e pode deixar perigos para trás. */
    private static void dash(BossEntity boss, int age, double speed, float strength, Hazard.Kind trail) {
        if (age == 13) {
            boss.sound(SoundEvents.RAVAGER_STEP, 1.8F, 0.6F);
            boss.sound(SoundEvents.TRIDENT_RIPTIDE_2.value(), 1.0F, 0.8F);
        }
        if (age < 13 || age > 27) {
            return;
        }
        boss.setDeltaMovement(boss.forward().scale(age > 24 ? speed * 0.3 : speed).add(0, boss.getDeltaMovement().y, 0));
        if (age % 4 == 1) {
            boss.trail(0, 60, -120, 1.5F, 4.5F);
            boss.sweep(2.6, 200, strength, 0.9);
        }
        if (trail != null && age % 3 == 0) {
            boss.hazard(trail, boss.position(), 14, trail == Hazard.Kind.BLOOD ? 0.35F : 0.9F);
        }
    }

    /** O golpe de cima para baixo. Devolve verdadeiro no tick do impacto. */
    private static boolean heavy(BossEntity boss, int age, double reach, double radius, float strength) {
        if (age == 19) {
            boss.trail(88, 120, -190, 2.8F, 6.5F);
        }
        if (age != 22) {
            return false;
        }
        Vec3 at = boss.ahead(reach);
        boss.thump(at, 1.4F, 4);
        boss.slam(at, radius, strength, 0.6);
        return true;
    }

    /** Pisão com anéis de perigo que se abrem. */
    private static void stomp(BossEntity boss, int age, Hazard.Kind ring, int rings) {
        if (age == 18) {
            Vec3 at = boss.position();
            boss.thump(at, 1.5F, 6);
            boss.slam(at, 5, 1.1F, 0.5);
            for (int step = 0; step < rings + 1; step++) {
                double radius = 4 + step * 3.2;
                int count = (int) (radius * 1.6);
                for (int i = 0; i < count; i++) {
                    boss.hazard(ring, around(at, radius, (i + step * 0.5) / count), 14 + step * 8, 0.9F);
                }
            }
        }
    }

    private static void lobs(BossEntity boss, LivingEntity target, int age, BossShot.Kind kind, int count, float strength) {
        if (age == 16) {
            Vec3 from = boss.position().add(0, boss.getBbHeight(), 0);
            for (int i = 0; i < count + boss.phase() - 1; i++) {
                Vec3 to = i == 0 ? target.position() : boss.clamp(around(target.position(), 3.5, boss.getRandom().nextDouble()), 1);
                boss.shoot(kind, from, to, 1, strength).lob(to, 24 + i * 4);
            }
            boss.sound(SoundEvents.SNOWBALL_THROW, 1.6F, 0.4F);
        }
    }

    private static void fan(BossEntity boss, LivingEntity target, int age, BossShot.Kind kind, int count, float gap, double speed, float strength) {
        if (age == 10) {
            Vec3 from = boss.hand(0.6);
            for (int i = 0; i < count; i++) {
                Vec3 way = chest(target).subtract(from).yRot((i - (count - 1) / 2F) * gap);
                boss.shoot(kind, from, from.add(way), speed, strength);
            }
            boss.sound(SoundEvents.BLAZE_SHOOT, 1.0F, 1.2F);
        }
    }

    private static void waves(BossEntity boss, LivingEntity target, int age, BossShot.Kind kind, int count, float gap) {
        if (age == 10) {
            Vec3 from = boss.position().add(0, 1.2, 0).add(boss.forward());
            for (int i = 0; i < count; i++) {
                Vec3 way = target.position().add(0, 0.8, 0).subtract(from).yRot((i - (count - 1) / 2F) * gap);
                boss.shoot(kind, from, from.add(way), 0.95, 1.0F);
            }
            boss.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.8F, 0.5F);
        }
    }

    /** Perigos sorteados pela sala, com um de cada quatro sobre o alvo. */
    private static void rain(BossEntity boss, LivingEntity target, int age, Hazard.Kind kind, int every, float strength) {
        if (age == 12) {
            boss.sound(SoundEvents.DEEPSLATE_BREAK, 2.0F, 0.4F);
            boss.impact(boss.position(), 1.0F, 6);
        }
        if (age >= 14 && age <= 60 && age % every == 0) {
            boss.hazard(kind, age / every % 4 == 0 ? target.position() : randomSpot(boss, 13), 24, strength);
            boss.hazard(kind, randomSpot(boss, 13), 28, strength);
        }
    }

    private static void ringsIn(BossEntity boss, int age, Hazard.Kind kind) {
        if (age >= 14 && age <= 38 && age % 6 == 2) {
            double radius = 14 - (age - 14) / 6 * 2.8;
            int count = (int) (radius * 1.8);
            for (int i = 0; i < count; i++) {
                boss.hazard(kind, around(boss.center(), radius, (double) i / count), 24, 1.0F);
            }
        }
    }

    private static void spiral(BossEntity boss, int age, Hazard.Kind kind) {
        if (age >= 8 && age < 40 && age % 2 == 0) {
            int i = (age - 8) / 2;
            for (int arm = 0; arm < 3; arm++) {
                boss.hazard(kind, around(boss.position(), 2.5 + i * 0.7, i * 0.07 + arm / 3.0), 22, 1.0F);
            }
        }
    }

    private static void whirlOver(BossEntity boss, LivingEntity target, int age, Hazard.Kind kind) {
        whirl(boss, target, age);
        if (age >= 14 && age <= 34 && age % 7 == 0) {
            boss.hazard(kind, boss.position(), 10, 0.3F);
        }
    }

    private static void call(BossEntity boss, LivingEntity target, int age, EntityType<? extends Mob> type, int count) {
        if (age == 14) {
            boss.sound(SoundEvents.RAID_HORN.value(), 2.0F, 1.0F);
            summon(boss, target, type, count, minion -> { });
        }
    }

    // Rank E

    private static void splitRock(BossEntity boss, LivingEntity target, int age) {
        if (heavy(boss, age, 3.6, 2.8, 1.4F)) {
            for (int i = 0; i < 4; i++) {
                boss.hazard(Hazard.Kind.DEBRIS, boss.ahead(5.5 + i * 2), 10 + i * 4, 0.9F);
            }
        }
    }

    // Rank D

    private static void sporeCut(BossEntity boss, int age, int impact, boolean back) {
        cut(boss, age, impact, back, 1.0F);
        if (age == impact && boss.phase() == 2) {
            boss.hazard(Hazard.Kind.SPORES, boss.ahead(4.5), 14, 0.3F);
        }
    }

    private static void garden(BossEntity boss, LivingEntity target, int age) {
        if (age == 28) {
            boss.sound(SoundEvents.FUNGUS_BREAK, 2.0F, 0.5F);
            boss.fighters().forEach(player -> boss.hazard(Hazard.Kind.SPORES, player.position(), 24, 0.35F));
            for (int i = 0; i < 6; i++) {
                boss.hazard(Hazard.Kind.SPORES, randomSpot(boss, 12), 24 + i * 2, 0.35F);
            }
        }
    }

    private static void sentence(BossEntity boss, LivingEntity target, int age) {
        if (heavy(boss, age, 3.8, 3.2, 1.8F) && boss.phase() == 2) {
            for (int side = -1; side <= 1; side += 2) {
                for (int i = 1; i <= 4; i++) {
                    boss.hazard(Hazard.Kind.TOMBSTONE, boss.ahead(3.8).add(boss.forward().yRot(side * 0.7F).scale(i * 2)), 8 + i * 3, 0.9F);
                }
            }
        }
    }

    private static void throwHead(BossEntity boss, LivingEntity target, int age) {
        if (age == 16) {
            boss.shoot(BossShot.Kind.SOUL, boss.hand(-0.6), chest(target), 0.8, 1.2F).follow(target);
            boss.sound(SoundEvents.VEX_CHARGE, 1.8F, 0.5F);
        }
    }

    /** Corrente que puxa o alvo para perto do machado. */
    private static void hook(BossEntity boss, LivingEntity target, int age) {
        if (age == 10) {
            boss.sound(SoundEvents.CHAIN_PLACE, 2.0F, 0.6F);
            Vec3 way = target.position().subtract(boss.position());
            Vec3 aim = way.multiply(1, 0, 1).normalize();
            if (aim.dot(boss.forward()) > 0.9 && boss.hasLineOfSight(target) && boss.strike(boss, target, boss.power() * 0.4F)) {
                SkillCast.pushAway(target.position().add(aim), target, Math.min(2.4, way.length() * 0.16), 0.35);
            }
            for (int i = 1; i < 12; i++) {
                boss.particles(ParticleTypes.CRIT, boss.hand(0).add(aim.scale(i * 1.2)), 2, 0.05, 0);
            }
        }
    }

    // Rank C

    private static void spikeLines(BossEntity boss, LivingEntity target, int age) {
        if (heavy(boss, age, 3.8, 2.8, 1.4F)) {
            lines(boss, Hazard.Kind.ICE_SPIKE, 1, 6, 1.8, 1.0F);
        }
    }

    /** Fileiras de perigos que avançam a partir do golpe. */
    private static void lines(BossEntity boss, Hazard.Kind kind, int sides, int count, double gap, float strength) {
        for (int line = -sides; line <= sides; line++) {
            for (int i = 1; i <= count; i++) {
                boss.hazard(kind, boss.ahead(3.8).add(boss.forward().yRot(line * 0.5F).scale(i * gap)), 8 + i * 3, strength);
            }
        }
    }

    private static void trap(BossEntity boss, LivingEntity target, int age) {
        if (age == 28) {
            boss.sound(SoundEvents.SPIDER_AMBIENT, 2.0F, 0.5F);
            boss.fighters().forEach(player -> boss.hazard(Hazard.Kind.WEB, player.position(), 18, 0.35F));
            for (int i = 0; i < 8; i++) {
                boss.hazard(Hazard.Kind.WEB, around(target.position(), 4.5, i / 8.0), 24, 0.35F);
            }
        }
    }

    // Rank B

    private static void barrage(BossEntity boss, LivingEntity target, int age) {
        if (heavy(boss, age, 4.2, 3.2, 1.5F)) {
            lines(boss, Hazard.Kind.FIRE_PILLAR, boss.phase(), 5, 2.4, 0.9F);
        }
    }

    private static void rally(BossEntity boss, LivingEntity target, int age) {
        call(boss, target, age, ModEntities.MOBS.get(MobKind.ENCHANTED_ARMOR).get(), 2);
        if (age == 20) {
            boss.enrage(240);
        }
    }

    private static void geysers(BossEntity boss, LivingEntity target, int age) {
        if (age == 28) {
            boss.fighters().forEach(player -> boss.hazard(Hazard.Kind.GEYSER, player.position(), 22, 1.1F));
            for (int i = 0; i < 12; i++) {
                boss.hazard(Hazard.Kind.GEYSER, randomSpot(boss, 13), 22 + i * 2, 1.1F);
            }
        }
    }

    /** Puxa todos para perto e termina com uma pancada de água. */
    private static void whirlpool(BossEntity boss, LivingEntity target, int age) {
        if (age == 10) {
            boss.sound(SoundEvents.ELDER_GUARDIAN_CURSE, 1.0F, 0.8F);
        }
        if (age >= 12 && age < 58) {
            Vec3 at = boss.position();
            for (LivingEntity near : boss.fighters()) {
                Vec3 way = at.subtract(near.position()).multiply(1, 0, 1);
                if (way.length() > 2) {
                    SkillCast.pushAway(near.position().subtract(way), near, 0.07, 0);
                }
            }
            for (int i = 0; i < 3; i++) {
                boss.particles(ParticleTypes.SPLASH, around(at, 9 - (age % 12) * 0.6, age / 30.0 + i / 3.0).add(0, 0.3, 0), 6, 0.3, 0.1);
            }
        }
        if (age == 40) {
            boss.hazard(Hazard.Kind.GEYSER, boss.position(), 20, 0.4F);
        }
        if (age == 60) {
            boss.thump(boss.position(), 1.8F, 7);
            boss.slam(boss.position(), 6, 1.6F, 0.8);
        }
    }

    // Pesca

    private static void dropAnchor(BossEntity boss, LivingEntity target, int age) {
        if (heavy(boss, age, 4.2, 3.2, 1.5F)) {
            lines(boss, Hazard.Kind.GEYSER, 1, 5, 2.4, 0.9F);
        }
    }

    /** O navio dele ainda atira: uma salva de canhão cai do céu, metade em cima de quem luta. */
    private static void broadside(BossEntity boss, LivingEntity target, int age) {
        if (age == 10) {
            boss.sound(SoundEvents.BELL_BLOCK, 3.0F, 0.5F);
        }
        if (age >= 14 && age <= 42 && age % 4 == 2) {
            Vec3 from = boss.position().add(boss.forward().yRot((float) Math.PI + (boss.getRandom().nextFloat() - 0.5F)).scale(7)).add(0, 7, 0);
            Vec3 to = age % 8 == 2 ? target.position() : boss.clamp(around(target.position(), 4.5, boss.getRandom().nextDouble()), 1);
            boss.shoot(BossShot.Kind.BOMB, from, to, 1, 1.0F).lob(to, 26);
            boss.particles(ParticleTypes.CAMPFIRE_COSY_SMOKE, from, 6, 0.3, 0.02);
            boss.sound(SoundEvents.GENERIC_EXPLODE.value(), 1.0F, 1.5F);
        }
    }

    // Rank A

    private static void boltLines(BossEntity boss, LivingEntity target, int age) {
        if (heavy(boss, age, 4, 3, 1.4F)) {
            lines(boss, Hazard.Kind.LIGHTNING, 2, 6, 2.4, 1.0F);
        }
    }

    private static void storm(BossEntity boss, LivingEntity target, int age) {
        if (age == 10) {
            boss.sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 1.4F, 0.8F);
        }
        rain(boss, target, age, Hazard.Kind.LIGHTNING, 2, 1.0F);
        if (age >= 16 && age <= 60 && age % 11 == 5) {
            boss.fighters().forEach(player -> boss.hazard(Hazard.Kind.LIGHTNING, player.position(), 16, 1.0F));
        }
    }

    private static void pools(BossEntity boss, LivingEntity target, int age) {
        if (age == 28) {
            boss.fighters().forEach(player -> boss.hazard(Hazard.Kind.BLOOD, player.position(), 20, 0.4F));
            for (int i = 0; i < 9; i++) {
                boss.hazard(Hazard.Kind.BLOOD, randomSpot(boss, 13), 20 + i, 0.4F);
            }
        }
    }

    /** O conde bebe a vida de quem ficar no círculo. */
    private static void feast(BossEntity boss, LivingEntity target, int age) {
        Vec3 at = boss.position();
        if (age == 8) {
            boss.sound(SoundEvents.EVOKER_PREPARE_ATTACK, 1.8F, 0.6F);
        }
        if (age >= 8 && age <= 62) {
            for (int i = 0; i < 4; i++) {
                boss.particles(ParticleTypes.CRIMSON_SPORE, around(at, 8, age / 40.0 + i / 4.0).add(0, 0.4, 0), 5, 0.2, 0.05);
            }
        }
        if (age >= 22 && age <= 62 && age % 8 == 6) {
            for (LivingEntity near : boss.fighters()) {
                if (near.position().subtract(at).horizontalDistance() <= 8 && boss.strike(boss, near, boss.power() * 0.45F)) {
                    boss.heal(boss.getMaxHealth() * 0.012F);
                    boss.particles(ParticleTypes.DAMAGE_INDICATOR, chest(near), 10, 0.3, 0.2);
                }
            }
        }
    }

    // Rank S

    private static void clockHand(BossEntity boss, LivingEntity target, int age) {
        if (heavy(boss, age, 4.2, 3.2, 1.5F)) {
            // Um ponteiro inteiro, para a frente e para trás.
            for (int i = 1; i <= 7; i++) {
                boss.hazard(Hazard.Kind.CLOCK, boss.position().add(boss.forward().scale(4 + i * 2.6)), 6 + i * 3, 1.0F);
                boss.hazard(Hazard.Kind.CLOCK, boss.position().add(boss.forward().scale(-1 - i * 2.6)), 6 + i * 3, 1.0F);
            }
        }
    }

    /** As doze horas estouram uma depois da outra, e o centro por último. */
    private static void twelveHours(BossEntity boss, LivingEntity target, int age) {
        if (age == 14) {
            boss.sound(SoundEvents.BELL_BLOCK, 3.0F, 0.5F);
            double radius = boss.phase() == 2 ? 5 : 6.5;
            for (int hour = 0; hour < 12; hour++) {
                for (int step = 0; step < 2; step++) {
                    boss.hazard(Hazard.Kind.CLOCK, around(boss.center(), radius + step * 5, hour / 12.0), 16 + hour * 3, 1.1F);
                }
            }
            boss.hazard(Hazard.Kind.CLOCK, target.position(), 24, 1.1F);
        }
    }

    /** Prende os pés de todos por um instante, com as marcas já no chão: a saída é o roll. */
    private static void timeStop(BossEntity boss, LivingEntity target, int age) {
        if (age == 10) {
            boss.sound(SoundEvents.BELL_RESONATE, 3.0F, 0.6F);
        }
        if (age == 24 || age == 48) {
            boss.sound(SoundEvents.BELL_BLOCK, 3.0F, 1.6F);
            for (LivingEntity near : boss.fighters()) {
                near.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 24, 3, false, false, true));
                boss.hazard(Hazard.Kind.CLOCK, near.position(), 28, 1.3F);
                IntStream.range(0, 6).forEach(i -> boss.hazard(Hazard.Kind.CLOCK, around(near.position(), 6, i / 6.0), 36, 1.1F));
            }
        }
    }

    private static void orbs(BossEntity boss, LivingEntity target, int age) {
        int step = boss.phase() == 2 ? 5 : 7;
        if (age >= 12 && age <= 60 && age % step == 0) {
            Vec3 from = boss.position().add(0, boss.getBbHeight() + 0.6, 0).add(around(Vec3.ZERO, 1.8, age / 24.0));
            boss.shoot(BossShot.Kind.ECLIPSE, from, chest(target), 0.8, 0.8F).follow(target);
            boss.sound(SoundEvents.BEACON_POWER_SELECT, 0.9F, 1.6F);
        }
    }

    /** A sombra cobre a sala, menos um pedaço que gira. */
    private static void eclipse(BossEntity boss, LivingEntity target, int age) {
        if (age != 14 && age != 38) {
            return;
        }
        boss.sound(SoundEvents.WARDEN_SONIC_CHARGE, 2.0F, 0.6F);
        double safe = boss.getRandom().nextDouble();
        for (int ring = 0; ring < 4; ring++) {
            double radius = 2.8 + ring * 3.4;
            int count = (int) (radius * 1.9);
            for (int i = 0; i < count; i++) {
                double turn = (double) i / count;
                if (Math.abs(Mth.positiveModulo(turn - safe + 0.5, 1) - 0.5) > 0.1) {
                    boss.hazard(Hazard.Kind.ECLIPSE, around(boss.center(), radius, turn), 34, 1.2F);
                }
            }
        }
        boss.hazard(Hazard.Kind.ECLIPSE, target.position().add(boss.forward().scale(0.5)), 34, 1.0F);
    }
}
