package dev.minesla.rpg.finale;

import dev.minesla.rpg.boss.Foes;
import dev.minesla.rpg.combat.skill.SkillCast;
import dev.minesla.rpg.dungeon.DungeonTheme;
import dev.minesla.rpg.entity.BossShot;
import dev.minesla.rpg.entity.Hazard;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.finale.DragonBody.Bone;
import dev.minesla.rpg.mob.DungeonMob;
import dev.minesla.rpg.mob.MobKind;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Os dez golpes do Dragão do Vazio. Os ticks de impacto acompanham as poses de {@link DragonBody}. */
final class DragonAttacks {
    private static final int MOST_SHADOWS = 8;
    /** Sem ninguém para erguer o escudo de gelo, só a distância salva do colapso. */
    private static final double COLLAPSE_REACH_ALONE = 36;
    static final int COLLAPSE_AT = 112;

    private final VoidDragon dragon;
    private final Set<LivingEntity> hurt = new HashSet<>();
    private final List<DungeonMob> shadows = new ArrayList<>();
    private Vec3 from = Vec3.ZERO;
    private Vec3 way = Vec3.ZERO;

    DragonAttacks(VoidDragon dragon) {
        this.dragon = dragon;
    }

    boolean canUse(DragonMove move, LivingEntity target) {
        return switch (move) {
            case SHADOWS -> alive() < MOST_SHADOWS / 2;
            case COLLAPSE -> dragon.battle() == null || dragon.battle().canShelter();
            // A mordida só alcança o que está à frente.
            case BITE, CLAW -> Math.abs(Mth.wrapDegrees(yawTo(target.position()) - dragon.getYRot())) < 70;
            default -> true;
        };
    }

    private int alive() {
        shadows.removeIf(mob -> !mob.isAlive() || mob.isRemoved());
        return shadows.size();
    }

    void stop() {
        hurt.clear();
    }

    /** As crias somem com quem as chamou. */
    void banish() {
        shadows.forEach(Entity::discard);
        shadows.clear();
    }

    private float yawTo(Vec3 point) {
        return (float) (Mth.atan2(point.z - dragon.getZ(), point.x - dragon.getX()) * Mth.RAD_TO_DEG) - 90;
    }

    private Vec3 floor(Vec3 point) {
        return new Vec3(point.x, dragon.center().y, point.z);
    }

    private boolean onFloor(Vec3 point) {
        return point.subtract(dragon.center()).horizontalDistance() < dragon.radius() - 1;
    }

    private void hazard(Hazard.Kind kind, Vec3 at, int delay, float strength) {
        if (onFloor(at)) {
            Hazard.spawn(dragon, kind, floor(at), delay, dragon.power() * strength);
        }
    }

    /** Dano de longe: o escudo de gelo protege. */
    private void blast(LivingEntity target, float strength, double push, double up) {
        if (dragon.strike(dragon.getParts()[0], target, dragon.power() * strength)) {
            SkillCast.pushAway(dragon.position(), target, push, up);
        }
    }

    void tick(@Nullable LivingEntity target, DragonMove move, int age) {
        if (dragon.mode() != VoidDragon.Mode.FLY && move != DragonMove.TAKEOFF && move != DragonMove.COLLAPSE) {
            dragon.settle();
        }
        switch (move) {
            case BITE -> bite(target, age);
            case CLAW -> claw(target, age);
            case TAIL -> tail(age);
            case BREATH -> breath(target, age);
            case GUST -> gust(target, age);
            case DIVE -> dive(target, age);
            case METEORS -> meteors(target, age);
            case RIFTS -> rifts(target, age);
            case SHADOWS -> shadows(age);
            case COLLAPSE -> collapse(age);
            case ROAR -> roar(age);
            case TAKEOFF -> takeoff(age);
            case FALL -> fall(age);
            case NONE -> { }
        }
    }

    private void bite(LivingEntity target, int age) {
        if (age < 17) {
            dragon.turnTo(target.position(), 5);
            dragon.follow(target.getBoundingBox().getCenter(), 0.5F);
        }
        if (age == 2) {
            dragon.sound(SoundEvents.ENDER_DRAGON_AMBIENT, 5, 0.8F);
        }
        if (age >= 18 && age <= 25) {
            dragon.hit(dragon.headBox().inflate(1.1), dragon.position(), 1.5F, 1.1, 0.4, hurt);
        }
        if (age == 21) {
            dragon.sound(SoundEvents.EVOKER_FANGS_ATTACK, 5, 0.5F);
            Vec3 mouth = dragon.mouth(1);
            if (mouth.y < dragon.center().y + 4) {
                dragon.impact(floor(mouth), 0.7F, 5);
            }
        }
    }

    private void claw(LivingEntity target, int age) {
        if (age < 16) {
            dragon.turnTo(target.position(), 5);
        }
        if (age == 20) {
            boolean right = dragon.isRightClaw();
            Vec3 paw = floor(dragon.body().point(dragon, right ? Bone.RIGHT_FORE : Bone.LEFT_FORE, right ? -16 : 16, 0, -24, 1));
            dragon.hit(AABB.ofSize(paw.add(0, 1.5, 0), 11, 5, 11), dragon.position(), 1.3F, 0.9, 0.55, hurt);
            dragon.impact(paw, 1.4F, 9);
            dragon.sound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 5, 0.5F);
            // Três rachaduras, a do meio na direção do alvo.
            Vec3 line = target.position().subtract(paw).multiply(1, 0, 1).normalize();
            for (int side = -1; side <= 1; side++) {
                Vec3 each = line.yRot(side * 0.42F);
                for (int i = 1; i <= 7; i++) {
                    hazard(Hazard.Kind.ECLIPSE, paw.add(each.scale(3 + i * 3.4)), 6 + i * 3, 0.8F);
                }
            }
        }
    }

    private void tail(int age) {
        if (age == 4) {
            dragon.sound(SoundEvents.ENDER_DRAGON_AMBIENT, 5, 0.6F);
        }
        if (age >= 16 && age < 36) {
            dragon.spin(dragon.getYRot() + 18);
            if (age % 6 == 0) {
                dragon.sound(SoundEvents.ENDER_DRAGON_FLAP, 5, 0.6F);
            }
            for (AABB box : dragon.tailBoxes()) {
                dragon.hit(box.inflate(1.2, 1.6, 1.2), dragon.position(), 1.2F, 1.5, 0.5, hurt);
            }
        }
    }

    private void breath(LivingEntity target, int age) {
        boolean air = dragon.mode() == VoidDragon.Mode.FLY;
        if (air) {
            Vec3 out = dragon.position().subtract(dragon.center()).multiply(1, 0, 1);
            dragon.fly(dragon.center().add(out.normalize().scale(dragon.radius() * 0.4)).add(0, 15, 0), 0.5, 0.1, false);
        }
        dragon.turnTo(target.position(), 2.4F);
        if (age < 22) {
            dragon.follow(floor(target.position()), 0.3F);
            if (age == 2) {
                dragon.sound(SoundEvents.WARDEN_SONIC_CHARGE, 6, 0.6F);
            }
            return;
        }
        if (age >= 92) {
            return;
        }
        // O feixe anda mais devagar que quem corre em volta.
        Vec3 gap = floor(target.position()).subtract(dragon.aim());
        dragon.setAim(floor(dragon.aim().add(gap.normalize().scale(Math.min(gap.length(), 0.3 + dragon.stage() * 0.04)))));
        Vec3 mouth = dragon.mouth(1);
        Vec3 end = dragon.aim();
        if (age % 4 == 2) {
            for (LivingEntity each : Foes.in(dragon, new AABB(mouth, end).inflate(3))) {
                if (distance(mouth, end, each.getBoundingBox().getCenter()) < 2.4 + each.getBbWidth() / 2) {
                    blast(each, 0.55F, 0.35, 0.1);
                }
            }
        }
        if (age % 9 == 0) {
            hazard(Hazard.Kind.VOID_POOL, end, 6, 0.3F);
        }
        if (age % 8 == 0) {
            dragon.sound(SoundEvents.ENDER_DRAGON_SHOOT, 4, 0.5F);
        }
    }

    /** Distância de um ponto a um segmento. */
    private static double distance(Vec3 a, Vec3 b, Vec3 point) {
        Vec3 line = b.subtract(a);
        double part = Mth.clamp(point.subtract(a).dot(line) / Math.max(0.01, line.lengthSqr()), 0, 1);
        return point.distanceTo(a.add(line.scale(part)));
    }

    private void gust(LivingEntity target, int age) {
        dragon.turnTo(target.position(), 3);
        if (dragon.mode() == VoidDragon.Mode.FLY) {
            dragon.fly(dragon.position().multiply(1, 0, 1).add(0, dragon.center().y + 9, 0), 0.6, 0.12, false);
        }
        if (age != 17 && age != 31 && age != 45) {
            return;
        }
        dragon.sound(SoundEvents.ENDER_DRAGON_FLAP, 7, 0.5F);
        dragon.sound(SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 4, 0.5F);
        Vec3 front = floor(dragon.position()).add(dragon.forward().scale(9));
        dragon.impact(front, 0.8F, 16);
        for (LivingEntity each : Foes.in(dragon, dragon.getBoundingBox().inflate(34, 10, 34))) {
            Vec3 to = each.position().subtract(dragon.position()).multiply(1, 0, 1);
            if (to.length() < 40 && (to.length() < 7 || to.normalize().dot(dragon.forward()) > 0.35)) {
                blast(each, 0.3F, 1.7 - to.length() * 0.025, 0.4);
            }
        }
        Vec3 chest = front.add(0, 1.4, 0);
        Vec3 line = target.position().subtract(chest).multiply(1, 0, 1);
        int half = age == 31 ? 3 : 2;
        for (int i = -half; i <= half; i++) {
            BossShot.shoot(dragon, BossShot.Kind.ECLIPSE_WAVE, chest, line.yRot(i * 0.24F + (age == 45 ? 0.12F : 0)), 1.15, dragon.power() * 0.6F);
        }
    }

    private void dive(LivingEntity target, int age) {
        Vec3 center = dragon.center();
        if (age < 40) {
            // Toma distância, do lado em que já está.
            Vec3 out = dragon.position().subtract(center).multiply(1, 0, 1);
            out = out.lengthSqr() < 1 ? new Vec3(1, 0, 0) : out.normalize();
            dragon.fly(center.add(out.scale(dragon.radius() + 14)).add(0, 14, 0), 1.7, 0.12, age < 22);
            if (age >= 22) {
                dragon.turnTo(target.position(), 12);
            }
            dragon.follow(target.position(), 0.4F);
            if (age == 30) {
                dragon.sound(SoundEvents.ENDER_DRAGON_GROWL, 8, 1.1F);
            }
            return;
        }
        if (age == 40) {
            from = dragon.position();
            Vec3 goal = floor(target.position().add(target.getDeltaMovement().multiply(8, 0, 8)));
            way = goal.subtract(from).multiply(1, 0, 1).normalize();
            double length = 2 * dragon.radius() + 28;
            // O rastro fica marcado antes de ele passar.
            for (double at = 8; at < length; at += 4.5) {
                hazard(Hazard.Kind.VOID_POOL, from.add(way.scale(at)), 10 + (int) (at / 3.1), 0.4F);
            }
        }
        if (age < 90) {
            double height = center.y + (age < 48 ? (48 - age) * 1.7 : 0.4);
            dragon.setDeltaMovement(way.x * 3.1 * Math.min(1, (age - 39) / 8.0), (height - dragon.getY()) * 0.35, way.z * 3.1 * Math.min(1, (age - 39) / 8.0));
            dragon.turnTo(dragon.position().add(way), 20);
            dragon.setAim(dragon.position().add(way.scale(40)).add(0, 4, 0));
            if (age > 46) {
                dragon.hit(dragon.getBoundingBox().inflate(2.5, 0, 2.5), dragon.position().subtract(way.scale(6)), 1.6F, 1.6, 0.7, hurt);
                dragon.hit(dragon.headBox().inflate(1), dragon.position(), 1.6F, 1.6, 0.7, hurt);
            }
            if (age % 6 == 0) {
                dragon.sound(SoundEvents.ENDER_DRAGON_FLAP, 7, 1.2F);
            }
            // Passou da borda: já pode subir.
            if (dragon.position().subtract(from).horizontalDistance() < 2 * dragon.radius() + 26) {
                return;
            }
        }
        dragon.fly(center.add(dragon.position().subtract(center).multiply(1, 0, 1).normalize().scale(dragon.radius() * 0.6)).add(0, VoidDragon.CRUISE, 0), 1.3, 0.1, true);
    }

    private void meteors(LivingEntity target, int age) {
        dragon.turnTo(target.position(), 4);
        dragon.fly(dragon.position().multiply(0.98, 0, 0.98).add(dragon.center().multiply(0.02, 0, 0.02)).add(0, dragon.center().y + VoidDragon.CRUISE + 4, 0), 0.5, 0.1, false);
        dragon.follow(target.position().add(0, 30, 0), 0.2F);
        if (age == 6) {
            dragon.sound(SoundEvents.ENDER_DRAGON_GROWL, 8, 0.6F);
        }
        if (age > 16 && age < 84 && age % 4 == 0) {
            RandomSource random = dragon.getRandom();
            for (ServerPlayer player : dragon.fighters()) {
                // Uma para onde ele vai, outra em volta.
                Vec3 ahead = player.position().add(player.getKnownMovement().multiply(10, 0, 10));
                hazard(Hazard.Kind.STAR, ahead, 26, 0.9F);
                hazard(Hazard.Kind.STAR, player.position().add(random.nextGaussian() * 9, 0, random.nextGaussian() * 9), 26, 0.9F);
            }
            for (int i = 0; i < 2 + dragon.stage(); i++) {
                Vec3 any = new Vec3(random.nextDouble() * dragon.radius(), 0, 0).yRot(random.nextFloat() * Mth.TWO_PI);
                hazard(Hazard.Kind.STAR, dragon.center().add(any), 26, 0.9F);
            }
        }
    }

    private void rifts(LivingEntity target, int age) {
        dragon.turnTo(target.position(), 3);
        if (age == 4) {
            dragon.sound(SoundEvents.PORTAL_TRIGGER, 5, 0.5F);
        }
        if (age != 18) {
            return;
        }
        RandomSource random = dragon.getRandom();
        for (ServerPlayer player : dragon.fighters()) {
            hazard(Hazard.Kind.VOID_RIFT, player.position(), 24, 0.7F);
        }
        for (int i = 0; i < 4; i++) {
            Vec3 at = target.position().add(new Vec3(8 + random.nextInt(8), 0, 0).yRot(i * Mth.HALF_PI + random.nextFloat()));
            hazard(Hazard.Kind.VOID_RIFT, at, 24 + i * 4, 0.7F);
        }
    }

    private void shadows(int age) {
        if (age == 4) {
            dragon.sound(SoundEvents.WARDEN_ROAR, 5, 0.6F);
        }
        if (age != 26) {
            return;
        }
        RandomSource random = dragon.getRandom();
        List<MobKind> kinds = java.util.Arrays.stream(MobKind.values()).filter(kind -> kind.home() == DungeonTheme.VOID_SANCTUARY).toList();
        int count = Math.min(3 + dragon.stage() / 2 + dragon.fighters().size(), MOST_SHADOWS - alive());
        for (int i = 0; i < count; i++) {
            Vec3 at = floor(dragon.position()).add(new Vec3(14 + random.nextInt(6), 0, 0).yRot(Mth.TWO_PI * i / count + random.nextFloat() * 0.4F));
            if (!onFloor(at)) {
                continue;
            }
            DungeonMob mob = ModEntities.MOBS.get(kinds.get(random.nextInt(kinds.size()))).get().create(dragon.level());
            mob.moveTo(at.x, at.y + 0.1, at.z, random.nextFloat() * 360, 0);
            dragon.level().addFreshEntity(mob);
            shadows.add(mob);
            dragon.particles(ParticleTypes.REVERSE_PORTAL, at.add(0, 1, 0), 40, 0.5, 0.1);
        }
    }

    private void collapse(int age) {
        Vec3 center = dragon.center();
        dragon.fly(center, 0.6, 0.12, false);
        if (age == 2) {
            dragon.sound(SoundEvents.WARDEN_SONIC_CHARGE, 9, 0.4F);
        }
        if (age == 18 && dragon.battle() != null) {
            dragon.battle().raiseDomes();
        }
        if (age < COLLAPSE_AT) {
            if (age > 20 && age % 2 == 0) {
                for (LivingEntity each : Foes.in(dragon, new AABB(center, center).inflate(dragon.radius() + 10, 12, dragon.radius() + 10))) {
                    double away = each.position().subtract(center).horizontalDistance();
                    if (each instanceof ServerPlayer && away > 12 && (dragon.battle() == null || !dragon.battle().isSheltered(each, true))) {
                        SkillCast.pushAway(each.position().add(each.position().subtract(center)), each, 0.05, 0);
                    }
                }
            }
            if (age % 20 == 0) {
                dragon.sound(SoundEvents.RESPAWN_ANCHOR_CHARGE, 7, 0.5F + age * 0.01F);
            }
            return;
        }
        if (age == COLLAPSE_AT) {
            dragon.impact(center, 3, (float) dragon.radius());
            dragon.impact(center, 1, (float) dragon.radius() * 0.5F);
            dragon.sound(SoundEvents.GENERIC_EXPLODE.value(), 9, 0.4F);
            dragon.sound(SoundEvents.WARDEN_SONIC_BOOM, 9, 0.5F);
            dragon.particles(ParticleTypes.EXPLOSION_EMITTER, center.add(0, 4, 0), 14, 14, 0);
            double reach = dragon.battle() == null ? COLLAPSE_REACH_ALONE : dragon.radius() + 14;
            for (LivingEntity each : Foes.in(dragon, new AABB(center, center).inflate(reach, 30, reach))) {
                blast(each, 2.6F, 1.8, 0.8);
            }
        }
    }

    private void roar(int age) {
        if (dragon.mode() == VoidDragon.Mode.FLY) {
            dragon.fly(dragon.position(), 0.1, 0.1, false);
        }
        if (dragon.getTarget() != null) {
            dragon.turnTo(dragon.getTarget().position(), 3);
        }
        if (age == 12) {
            dragon.sound(SoundEvents.ENDER_DRAGON_GROWL, 10, 0.55F);
            dragon.sound(SoundEvents.WARDEN_ROAR, 6, 0.5F);
            dragon.impact(floor(dragon.position()), 2.2F, 26);
            for (LivingEntity near : Foes.in(dragon, dragon.getBoundingBox().inflate(16))) {
                SkillCast.pushAway(dragon.position(), near, 1.3, 0.4);
            }
        }
    }

    private void takeoff(int age) {
        if (age < 15) {
            dragon.settle();
            return;
        }
        if (age == 15) {
            dragon.impact(floor(dragon.position()), 1.6F, 20);
            for (LivingEntity near : Foes.in(dragon, dragon.getBoundingBox().inflate(9))) {
                SkillCast.pushAway(dragon.position(), near, 1.2, 0.5);
            }
        }
        if ((age - 15) % 10 == 0) {
            dragon.sound(SoundEvents.ENDER_DRAGON_FLAP, 8, 0.6F);
        }
        dragon.fly(dragon.position().multiply(1, 0, 1).add(0, dragon.center().y + VoidDragon.CRUISE, 0), 1, 0.12, false);
    }

    /** Despenca para dentro da arena e bate no chão. */
    private void fall(int age) {
        Vec3 center = dragon.center();
        Vec3 out = dragon.position().subtract(center).multiply(1, 0, 1);
        Vec3 inside = out.length() > dragon.radius() - 26 ? out.normalize().scale(dragon.radius() - 26) : out;
        Vec3 way = center.add(inside).subtract(dragon.position());
        int left = Math.max(1, 22 - age);
        dragon.setDeltaMovement(way.x / left * 0.9, Math.max(way.y, way.y / left * (0.4 + age * 0.06)), way.z / left * 0.9);
        if (age == 2) {
            dragon.sound(SoundEvents.ENDER_DRAGON_HURT, 9, 0.5F);
        }
        if (age == 22) {
            Vec3 at = floor(dragon.position());
            dragon.impact(at, 2.6F, 26);
            dragon.sound(SoundEvents.GENERIC_EXPLODE.value(), 6, 0.5F);
            dragon.particles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.add(0, 0.5, 0), 80, 8, 0.06);
            for (LivingEntity near : Foes.in(dragon, dragon.getBoundingBox().inflate(4))) {
                SkillCast.pushAway(dragon.position(), near, 1.4, 0.5);
            }
        }
    }
}
