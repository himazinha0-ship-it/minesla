package dev.minesla.rpg.boss;

import dev.minesla.rpg.entity.BossShot;
import dev.minesla.rpg.entity.Hazard;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Os golpes de cada boss. Os números de tick acompanham o impacto nas animações de {@code tools/gerar_chefes.py}. */
public final class BossMoves {
    private static final String MINION = "minesla_minion";
    private static final int MAX_MINIONS = 4;
    private static final Map<BossKind, List<Move>> MOVES = new EnumMap<>(BossKind.class);

    static {
        MOVES.put(BossKind.TOMB_KING, List.of(
                new Move("slash", 32, 12, 0, 0, 4.5, 1, (boss, target, age) -> cut(boss, age, 15, false, 1.0F)),
                new Move("slash_back", 30, 10, 0, 0, 4.5, 1, (boss, target, age) -> cut(boss, age, 13, true, 1.0F)),
                new Move("overhead", 46, 18, 60, 0, 11, 1, BossMoves::kingsRuin),
                new Move("cast", 46, 28, 140, 4, 40, 1, BossMoves::graves),
                new Move("jump", 56, 16, 160, 5, 26, 2, (boss, target, age) -> jump(boss, target, age, Hazard.Kind.TOMBSTONE)),
                new Move("roar", 40, 40, 500, 0, 40, 2, BossMoves::raiseDead)));
        MOVES.put(BossKind.CORRUPTED_ARCHMAGE, List.of(
                new Move("channel", 72, 72, 120, 3, 40, 1, BossMoves::fourSchools),
                new Move("cast", 46, 28, 100, 0, 40, 1, BossMoves::runes),
                new Move("throw", 36, 15, 80, 3, 24, 1, BossMoves::throwBlade),
                new Move("shoot", 22, 10, 0, 4, 40, 1, BossMoves::volley),
                new Move("roar", 40, 40, 100, 0, 4, 1, BossMoves::escape),
                new Move("spin", 44, 44, 200, 0, 40, 2, BossMoves::runeSpiral)));
        MOVES.put(BossKind.MAGMA_COLOSSUS, List.of(
                new Move("slash", 32, 12, 0, 0, 5, 1, (boss, target, age) -> cut(boss, age, 15, false, 1.0F)),
                new Move("overhead", 46, 18, 50, 0, 12, 1, BossMoves::forgeHeart),
                new Move("throw", 36, 14, 100, 7, 40, 1, BossMoves::rocks),
                new Move("jump", 56, 16, 160, 6, 28, 1, (boss, target, age) -> jump(boss, target, age, Hazard.Kind.FIRE_PILLAR)),
                new Move("cast", 46, 46, 200, 0, 40, 2, BossMoves::eruption)));
        MOVES.put(BossKind.ASH_PRIESTESS, List.of(
                new Move("slash", 32, 12, 0, 0, 5, 1, (boss, target, age) -> ashCut(boss, age, 15, false)),
                new Move("slash_back", 30, 10, 0, 0, 5, 1, (boss, target, age) -> ashCut(boss, age, 13, true)),
                new Move("spin", 44, 44, 120, 0, 12, 1, BossMoves::whirl),
                new Move("shoot", 22, 10, 40, 5, 40, 1, BossMoves::ashWaves),
                new Move("cast", 46, 28, 120, 4, 40, 1, BossMoves::firePillars),
                new Move("channel", 72, 72, 500, 0, 40, 2, BossMoves::ritual)));
        MOVES.put(BossKind.VOID_GUARDIAN, List.of(
                new Move("thrust", 34, 13, 0, 0, 8, 1, BossMoves::thrust),
                new Move("slash_back", 30, 10, 80, 0, 10, 1, BossMoves::openRift),
                new Move("throw", 36, 15, 100, 7, 40, 1, BossMoves::horizon),
                new Move("spin", 44, 44, 140, 0, 6, 1, BossMoves::whirl),
                new Move("cast", 46, 46, 200, 0, 40, 2, BossMoves::closingRing),
                new Move("jump", 56, 16, 160, 6, 28, 2, (boss, target, age) -> jump(boss, target, age, Hazard.Kind.ARCANE_RUNE))));
        MOVES.put(BossKind.ASTRAL_SERPENT, List.of(
                new Move("bite", 70, 0, 40, 0, 60, 1, (boss, target, age) -> { }),
                new Move("breath", 70, 70, 140, 0, 60, 1, BossMoves::starBreath),
                new Move("roar", 40, 40, 160, 0, 60, 1, BossMoves::starfall),
                new Move("coil", 120, 0, 260, 0, 60, 2, BossMoves::coil)));
        QuestBossMoves.fill(MOVES);
    }

    private BossMoves() {}

    public static List<Move> of(BossKind kind) {
        return MOVES.get(kind);
    }

    // Comuns

    static void cut(BossEntity boss, int age, int impact, boolean back, float strength) {
        if (age == impact - 2) {
            float side = back ? -1 : 1;
            boss.trail(12 * side, 100 * side, -200 * side, 2.6F, 5.2F + boss.getBbWidth() / 2);
        }
        if (age == impact) {
            boss.sweep(4.8, 170, strength, 0.7);
        }
    }

    static void jump(BossEntity boss, LivingEntity target, int age, Hazard.Kind ring) {
        if (age == 16) {
            boss.leap(target.position(), 16);
            boss.sound(SoundEvents.ENDER_DRAGON_FLAP, 1.6F, 0.6F);
        }
        if (age == 32) {
            Vec3 at = boss.ground(boss.position());
            boss.setDeltaMovement(0, boss.getDeltaMovement().y, 0);
            boss.thump(at, 1.6F, 6);
            boss.slam(at, 5, 1.4F, 0.6);
            for (int i = 0; i < 10; i++) {
                boss.hazard(ring, around(at, 7.5, i / 10.0), 14, 0.9F);
            }
        }
    }

    /** Gira avançando sobre o alvo. */
    static void whirl(BossEntity boss, LivingEntity target, int age) {
        if (age < 12 || age > 34) {
            return;
        }
        Vec3 way = target.position().subtract(boss.position()).multiply(1, 0, 1);
        boss.setDeltaMovement(way.normalize().scale(way.length() > 1.5 ? 0.34 : 0).add(0, boss.getDeltaMovement().y, 0));
        if (age % 7 == 5) {
            boss.trail(4, 180, 360, 2.4F, 5.4F);
        }
        if (age % 7 == 0) {
            boss.sweep(4.2, 360, 0.8F, 0.5);
            if (boss.kind() == BossKind.ASH_PRIESTESS) {
                boss.hazard(Hazard.Kind.ASH, boss.position(), 10, 0.3F);
            }
        }
    }

    static Vec3 around(Vec3 center, double radius, double turn) {
        return center.add(Math.cos(turn * Mth.TWO_PI) * radius, 0, Math.sin(turn * Mth.TWO_PI) * radius);
    }

    static Vec3 randomSpot(BossEntity boss, double radius) {
        return around(boss.center(), Math.sqrt(boss.getRandom().nextDouble()) * radius, boss.getRandom().nextDouble());
    }

    static Vec3 chest(LivingEntity target) {
        return target.position().add(0, target.getBbHeight() * 0.6, 0);
    }

    // Rei Sepulcral

    private static void kingsRuin(BossEntity boss, LivingEntity target, int age) {
        if (age == 19) {
            boss.trail(88, 120, -190, 2.8F, 6.5F);
        }
        if (age == 22) {
            Vec3 at = boss.ahead(4);
            boss.thump(at, 1.3F, 4);
            boss.slam(at, 3, 1.5F, 0.8);
            for (int i = 0; i < 6; i++) {
                boss.hazard(Hazard.Kind.TOMBSTONE, boss.ahead(6 + i * 2), 6 + i * 3, 1.1F);
            }
        }
    }

    private static void graves(BossEntity boss, LivingEntity target, int age) {
        if (age == 28) {
            boss.sound(SoundEvents.WITHER_SPAWN, 0.5F, 1.6F);
            boss.fighters().forEach(player -> boss.hazard(Hazard.Kind.TOMBSTONE, player.position(), 22, 1.1F));
            for (int i = 0; i < 9; i++) {
                boss.hazard(Hazard.Kind.TOMBSTONE, randomSpot(boss, 13), 22 + i, 1.1F);
            }
        }
    }

    private static void raiseDead(BossEntity boss, LivingEntity target, int age) {
        if (age == 14) {
            boss.sound(SoundEvents.WITHER_SPAWN, 0.8F, 0.8F);
            summon(boss, target, EntityType.SKELETON, 3, minion -> {
                minion.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
                minion.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
                minion.setDropChance(EquipmentSlot.HEAD, 0);
                minion.setDropChance(EquipmentSlot.MAINHAND, 0);
            });
        }
    }

    /** Chama criaturas em volta do boss, se ainda houver poucas. */
    static void summon(BossEntity boss, LivingEntity target, EntityType<? extends Mob> type, int count, Consumer<Mob> dress) {
        ServerLevel level = (ServerLevel) boss.level();
        if (level.getEntitiesOfClass(Mob.class, boss.getBoundingBox().inflate(30), BossMoves::isMinion).size() >= MAX_MINIONS) {
            return;
        }
        for (int i = 0; i < count; i++) {
            Mob minion = type.create(level);
            if (minion == null) {
                return;
            }
            Vec3 at = boss.ground(boss.clamp(around(boss.position(), 4, (double) i / count), 1));
            minion.moveTo(at.x, at.y, at.z, boss.getYRot(), 0);
            minion.finalizeSpawn(level, level.getCurrentDifficultyAt(minion.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
            dress.accept(minion);
            minion.addTag(MINION);
            minion.setTarget(target);
            level.addFreshEntity(minion);
            boss.particles(ParticleTypes.SOUL, at.add(0, 1, 0), 20, 0.4, 0.05);
        }
    }

    /** Invocados somem com o fim da luta. */
    public static boolean isMinion(Entity entity) {
        return entity.getTags().contains(MINION);
    }

    // Arquimago Corrompido

    private static final BossShot.Kind[] SCHOOLS =
            {BossShot.Kind.FIRE, BossShot.Kind.ICE, BossShot.Kind.LIGHTNING, BossShot.Kind.VOID};

    private static void fourSchools(BossEntity boss, LivingEntity target, int age) {
        int step = boss.phase() == 2 ? 5 : 7;
        if (age >= 12 && age <= 60 && age % step == 0) {
            Vec3 from = boss.position().add(0, boss.getBbHeight() + 0.6, 0).add(around(Vec3.ZERO, 1.4, age / 24.0));
            boss.shoot(SCHOOLS[age / step % 4], from, chest(target), 0.65, 0.8F).follow(target);
            boss.sound(SoundEvents.ILLUSIONER_CAST_SPELL, 0.8F, 1.4F);
        }
    }

    private static void volley(BossEntity boss, LivingEntity target, int age) {
        if (age == 10) {
            Vec3 from = boss.hand(0.6);
            for (int i = -1; i <= 1; i++) {
                Vec3 way = chest(target).subtract(from).yRot(i * 0.22F);
                boss.shoot(SCHOOLS[boss.getRandom().nextInt(4)], from, from.add(way), 1.0, 0.8F);
            }
            boss.sound(SoundEvents.BLAZE_SHOOT, 1.0F, 1.3F);
        }
    }

    private static void runes(BossEntity boss, LivingEntity target, int age) {
        if (age == 28) {
            boss.fighters().forEach(player -> boss.hazard(Hazard.Kind.ARCANE_RUNE, player.position(), 24, 1.2F));
            for (int i = 0; i < 6; i++) {
                boss.hazard(Hazard.Kind.ARCANE_RUNE, around(target.position(), 5.5, i / 6.0), 32, 1.2F);
            }
        }
    }

    private static void runeSpiral(BossEntity boss, LivingEntity target, int age) {
        if (age >= 8 && age < 38 && age % 2 == 0) {
            int i = (age - 8) / 2;
            boss.hazard(Hazard.Kind.ARCANE_RUNE, around(boss.position(), 3 + i * 0.75, i * 0.13), 24, 1.1F);
            boss.hazard(Hazard.Kind.ARCANE_RUNE, around(boss.position(), 3 + i * 0.75, i * 0.13 + 0.5), 24, 1.1F);
        }
    }

    private static void throwBlade(BossEntity boss, LivingEntity target, int age) {
        if (age == 16) {
            Vec3 from = boss.hand(-0.6);
            boss.shoot(BossShot.Kind.ARCANE_BLADE, from, chest(target), 1.1, 1.1F);
            boss.sound(SoundEvents.TRIDENT_THROW.value(), 1.4F, 0.8F);
        }
    }

    private static void escape(BossEntity boss, LivingEntity target, int age) {
        if (age == 10) {
            boss.hazard(Hazard.Kind.ARCANE_RUNE, boss.position(), 16, 1.2F);
            boss.blink(around(boss.center(), 10, boss.getRandom().nextDouble()));
        }
    }

    // Colosso de Magma

    private static void forgeHeart(BossEntity boss, LivingEntity target, int age) {
        if (age == 19) {
            boss.trail(88, 120, -190, 3.2F, 7);
        }
        if (age == 22) {
            Vec3 at = boss.ahead(4.5);
            boss.thump(at, 1.8F, 5);
            boss.slam(at, 3.6, 1.5F, 0.6);
            boss.particles(ParticleTypes.LAVA, at.add(0, 0.4, 0), 50, 1.2, 0.4);
            Vec3 way = boss.forward();
            for (int line = -1; line <= 1; line++) {
                for (int i = 1; i <= 5; i++) {
                    boss.hazard(Hazard.Kind.FISSURE, at.add(way.yRot(line * 0.55F).scale(i * 2)), 4 + i * 3, 0.4F);
                }
            }
        }
    }

    private static void rocks(BossEntity boss, LivingEntity target, int age) {
        if (age == 16) {
            Vec3 from = boss.position().add(0, boss.getBbHeight(), 0);
            for (int i = 0; i < (boss.phase() == 2 ? 5 : 3); i++) {
                Vec3 to = i == 0 ? target.position() : around(target.position(), 4, boss.getRandom().nextDouble());
                boss.shoot(BossShot.Kind.ROCK, from, to, 1, 1.2F).lob(to, 26 + i * 3);
            }
            boss.sound(SoundEvents.IRON_GOLEM_ATTACK, 1.6F, 0.5F);
        }
    }

    private static void eruption(BossEntity boss, LivingEntity target, int age) {
        if (age == 12) {
            boss.sound(SoundEvents.LAVA_EXTINGUISH, 1.6F, 0.5F);
        }
        if (age >= 14 && age <= 40 && age % 2 == 0) {
            boss.hazard(Hazard.Kind.FIRE_PILLAR, age % 8 == 0 ? target.position() : randomSpot(boss, 14), 24, 1.1F);
        }
    }

    // Sacerdotisa das Cinzas

    private static void ashCut(BossEntity boss, int age, int impact, boolean back) {
        cut(boss, age, impact, back, 1.0F);
        if (age == impact) {
            for (int i = -2; i <= 2; i++) {
                boss.hazard(Hazard.Kind.ASH, boss.position().add(boss.forward().yRot(i * 0.5F).scale(4.5)), 8 + Math.abs(i) * 2, 0.3F);
            }
        }
    }

    private static void ashWaves(BossEntity boss, LivingEntity target, int age) {
        if (age == 10) {
            Vec3 from = boss.position().add(0, 1.2, 0).add(boss.forward());
            for (int i = -1; i <= 1; i++) {
                Vec3 way = target.position().add(0, 0.8, 0).subtract(from).yRot(i * 0.35F);
                boss.shoot(BossShot.Kind.ASH_WAVE, from, from.add(way), 0.9, 1.0F);
            }
            boss.sound(SoundEvents.FIRECHARGE_USE, 1.4F, 0.7F);
        }
    }

    private static void firePillars(BossEntity boss, LivingEntity target, int age) {
        if (age == 28) {
            Vec3 way = target.position().subtract(boss.position()).multiply(1, 0, 1).normalize();
            for (int line = -1; line <= 1; line++) {
                for (int i = 1; i <= 8; i++) {
                    boss.hazard(Hazard.Kind.FIRE_PILLAR, boss.position().add(way.yRot(line * 0.6F).scale(i * 2.4)), 12 + i * 3, 1.1F);
                }
            }
        }
    }

    /** Gasta a própria vida para bater mais forte, como a adaga dela. */
    private static void ritual(BossEntity boss, LivingEntity target, int age) {
        if (age >= 10 && age <= 60) {
            boss.particles(ParticleTypes.CRIMSON_SPORE, boss.position().add(0, 2, 0), 8, 1.5, 0.1);
        }
        if (age == 60) {
            boss.setHealth(Math.max(1, boss.getHealth() - boss.getMaxHealth() * 0.05F));
            boss.enrage(260);
            boss.thump(boss.position(), 1.2F, 6);
            boss.slam(boss.position(), 6, 1.0F, 0.5);
        }
    }

    // Guardião do Vazio

    static void thrust(BossEntity boss, LivingEntity target, int age) {
        if (age == 14) {
            Vec3 way = boss.forward();
            boss.setDeltaMovement(way.scale(0.9).add(0, boss.getDeltaMovement().y, 0));
        }
        if (age == 15) {
            boss.trail(0, -5, 10, 1.5F, 9);
            boss.trail(90, -5, 10, 1.5F, 9);
        }
        if (age == 17) {
            boss.sweep(8, 34, 1.3F, 1.1);
        }
    }

    private static void openRift(BossEntity boss, LivingEntity target, int age) {
        cut(boss, age, 13, true, 0.9F);
        if (age == 13) {
            boss.hazard(Hazard.Kind.VOID_RIFT, target.position(), 16, 0.4F);
            boss.sound(SoundEvents.WARDEN_SONIC_CHARGE, 1.2F, 1.4F);
        }
    }

    private static void horizon(BossEntity boss, LivingEntity target, int age) {
        if (age == 16) {
            boss.shoot(BossShot.Kind.HORIZON_SPEAR, boss.hand(0.8), target.position().add(0, 0.6, 0), 1.7, 1.4F);
            boss.sound(SoundEvents.TRIDENT_THROW.value(), 1.6F, 0.5F);
        }
    }

    /** Anéis de runas que se fecham sobre o centro. */
    private static void closingRing(BossEntity boss, LivingEntity target, int age) {
        if (age >= 14 && age <= 38 && age % 6 == 2) {
            int ring = (age - 14) / 6;
            double radius = 14 - ring * 3;
            int count = (int) (radius * 1.3);
            for (int i = 0; i < count; i++) {
                boss.hazard(Hazard.Kind.ARCANE_RUNE, around(boss.center(), radius, (double) i / count), 26, 1.0F);
            }
        }
    }

    // Serpente Astral

    private static void starBreath(BossEntity boss, LivingEntity target, int age) {
        if (age >= 14 && age <= 60 && age % 4 == 0) {
            Vec3 from = boss.position().add(0, 0.8, 0).add(boss.forward().scale(2.4));
            Vec3 way = chest(target).subtract(from).yRot((boss.getRandom().nextFloat() - 0.5F) * 0.3F);
            boss.shoot(BossShot.Kind.STAR, from, from.add(way), 1.0, 0.7F);
            boss.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.4F, 0.6F + age * 0.01F);
        }
    }

    private static void starfall(BossEntity boss, LivingEntity target, int age) {
        if (age == 10) {
            boss.sound(SoundEvents.ENDER_DRAGON_GROWL, 1.6F, 1.3F);
        }
        if (age >= 12 && age <= 36 && age % 2 == 0) {
            boss.hazard(Hazard.Kind.STAR, age % 6 == 0 ? target.position() : randomSpot(boss, 13), 28, 1.1F);
        }
    }

    private static void coil(BossEntity boss, LivingEntity target, int age) {
        if (age > 10 && age % 12 == 0) {
            boss.hazard(Hazard.Kind.STAR, target.position(), 26, 1.0F);
        }
    }
}
