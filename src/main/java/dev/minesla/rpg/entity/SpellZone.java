package dev.minesla.rpg.entity;

import dev.minesla.rpg.combat.skill.SkillCast;
import dev.minesla.rpg.combat.skill.TerrainBreaker;
import dev.minesla.rpg.magic.MagicService;
import dev.minesla.rpg.magic.Spell;
import dev.minesla.rpg.network.BeamPayload;
import dev.minesla.rpg.registry.ModEffects;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.network.PacketDistributor;

/** Magia que fica um tempo no mundo: muralhas, tempestades, meteoros, buracos negros. */
public final class SpellZone extends Entity {
    /** Ticks até o meteoro tocar o chão. */
    public static final int METEOR_FALL = 28;
    /** Ticks até o raio do Julgamento cair. */
    public static final int JUDGMENT_CHARGE = 28;
    public static final double AVALANCHE_SPEED = 0.6;
    public static final double BLACK_HOLE_HEIGHT = 3.0;
    /** Metade da largura da Muralha de Chamas. */
    public static final double WALL_HALF = 5;
    public static final double RIFT_LENGTH = 12;

    private static final EntityDataAccessor<Integer> SPELL =
            SynchedEntityData.defineId(SpellZone.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> AREA =
            SynchedEntityData.defineId(SpellZone.class, EntityDataSerializers.FLOAT);

    private final Set<LivingEntity> hit = new HashSet<>();
    private ServerPlayer owner;
    private float power = 1;
    /** Quebra e queima o terreno. */
    private boolean breaks = true;

    public SpellZone(EntityType<? extends SpellZone> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static void spawn(ServerPlayer owner, Spell spell, Vec3 at, float yaw, float power, float area) {
        create(owner, spell, at, yaw, power, area, true);
    }

    /** Um meteoro que fere, mas não estraga o terreno. */
    public static void harmlessMeteor(ServerPlayer owner, Vec3 at, float power, float area) {
        create(owner, Spell.METEOR, at, 0, power, area, false);
    }

    private static void create(ServerPlayer owner, Spell spell, Vec3 at, float yaw, float power, float area, boolean breaks) {
        SpellZone zone = new SpellZone(ModEntities.SPELL_ZONE.get(), owner.level());
        zone.owner = owner;
        zone.power = power;
        zone.breaks = breaks;
        zone.entityData.set(AREA, area);
        zone.entityData.set(SPELL, spell.ordinal());
        zone.moveTo(at.x, at.y, at.z, yaw, 0);
        owner.level().addFreshEntity(zone);
    }

    public Spell spell() {
        return Spell.byId(entityData.get(SPELL));
    }

    public int life() {
        return switch (spell()) {
            case FLAME_WALL, FROZEN_GROUND, BLIZZARD, STATIC_FIELD, STORM -> 160;
            case ERUPTION -> 36;
            case METEOR -> METEOR_FALL + 14;
            case ICE_PRISON -> 60;
            case AVALANCHE -> 34;
            case JUDGMENT -> JUDGMENT_CHARGE + 14;
            case RIFT -> 70;
            case BLACK_HOLE -> 120;
            default -> 1;
        };
    }

    /** Raio da área no chão, para o efeito e para o desenho. */
    public double radius() {
        return baseRadius() * area();
    }

    /** Quanto a área foi aumentada; 1 é o normal. */
    public float area() {
        return entityData.get(AREA);
    }

    public double wallHalf() {
        return WALL_HALF * area();
    }

    public double riftLength() {
        return RIFT_LENGTH * area();
    }

    private double baseRadius() {
        return switch (spell()) {
            case ERUPTION -> 4;
            case METEOR -> 6;
            case FROZEN_GROUND, BLIZZARD -> 6.5;
            case ICE_PRISON -> 1.4;
            case STATIC_FIELD -> 5.5;
            case STORM -> 8;
            case JUDGMENT -> 5;
            case BLACK_HOLE -> 11;
            default -> 3;
        };
    }

    public Vec3 facing() {
        return Vec3.directionFromRotation(0, getYRot());
    }

    @Override
    public void tick() {
        super.tick();
        if (spell() == Spell.AVALANCHE) {
            advance();
        }
        if (level().isClientSide) {
            return;
        }
        if (tickCount > life() || owner == null || owner.isRemoved() || owner.level() != level()) {
            discard();
            return;
        }
        switch (spell()) {
            case FLAME_WALL -> flameWall();
            case ERUPTION -> eruption();
            case METEOR -> meteor();
            case FROZEN_GROUND -> frozenGround();
            case ICE_PRISON -> icePrison();
            case BLIZZARD -> blizzard();
            case AVALANCHE -> avalanche();
            case STATIC_FIELD -> staticField();
            case STORM -> storm();
            case JUDGMENT -> judgment();
            case RIFT -> rift();
            case BLACK_HOLE -> blackHole();
            default -> discard();
        }
    }

    // Fogo

    private void flameWall() {
        Vec3 side = facing().yRot((float) Math.PI / 2);
        if (tickCount == 1) {
            sound(SoundEvents.FIRECHARGE_USE, 1.2F, 0.7F);
            for (double along = -wallHalf(); along <= wallHalf(); along++) {
                TerrainBreaker.ignite(owner, BlockPos.containing(position().add(side.scale(along))), 0.5, 1);
            }
        }
        if (tickCount % 20 == 5) {
            sound(SoundEvents.FIRE_AMBIENT, 1.2F, 0.8F);
        }
        for (int i = 0; i < 6; i++) {
            Vec3 at = position().add(side.scale((random.nextDouble() * 2 - 1) * wallHalf()));
            particles(ParticleTypes.FLAME, at.add(0, random.nextDouble() * 2.5, 0), 1, 0.1, 0.03);
        }
        if (tickCount % 8 == 0) {
            for (LivingEntity target : around(wallHalf() + 1, 3.5)) {
                Vec3 offset = target.position().subtract(position());
                if (Math.abs(offset.dot(facing())) < 0.9 + target.getBbWidth() / 2 && Math.abs(offset.dot(side)) < wallHalf() + 0.5) {
                    MagicService.hurt(spell().school(), owner, this, target, 4 * power);
                    target.igniteForSeconds(4);
                }
            }
        }
    }

    private void eruption() {
        if (tickCount % 11 != 8) {
            particles(ParticleTypes.LAVA, position(), 2, 1.2, 0);
            return;
        }
        double radius = (2 + tickCount / 11.0 * 0.8) * area();
        for (LivingEntity target : around(radius, 5)) {
            if (MagicService.hurt(spell().school(), owner, this, target, 12 * power)) {
                SkillCast.pushAway(position(), target, 0.15, 0.75);
                target.igniteForSeconds(5);
            }
        }
        particles(ParticleTypes.FLAME, position().add(0, 1, 0), 60, 0.6, 0.25);
        particles(ParticleTypes.LAVA, position().add(0, 0.5, 0), 40, 0.8, 0.5);
        particles(ParticleTypes.CAMPFIRE_COSY_SMOKE, position(), 10, 0.8, 0.06);
        ground(1.2 + tickCount * 0.03, radius);
        TerrainBreaker.ignite(owner, blockPosition(), radius, 0.2);
        sound(SoundEvents.GENERIC_EXPLODE.value(), 1.0F, 0.6F);
        sound(SoundEvents.LAVA_EXTINGUISH, 0.6F, 0.6F);
    }

    private void meteor() {
        if (tickCount == 1) {
            sound(SoundEvents.ENDER_DRAGON_FLAP, 2.0F, 0.5F);
        }
        if (tickCount != METEOR_FALL) {
            return;
        }
        blast(45, 0.9, 0.7, target -> target.igniteForSeconds(8));
        if (breaks) {
            TerrainBreaker.burst(owner, position(), 3.6);
            ground(3, 6.5);
            TerrainBreaker.ignite(owner, blockPosition(), 6, 0.35);
        }
        particles(ParticleTypes.EXPLOSION_EMITTER, position().add(0, 1, 0), 1, 0, 0);
        particles(ParticleTypes.LAVA, position().add(0, 1, 0), 80, 1.5, 0.5);
        particles(ParticleTypes.CAMPFIRE_COSY_SMOKE, position(), 40, 2.5, 0.08);
        sound(SoundEvents.GENERIC_EXPLODE.value(), 2.5F, 0.5F);
        sound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 2.0F, 0.5F);
    }

    // Gelo

    private void frozenGround() {
        if (tickCount <= 8) {
            TerrainBreaker.freeze(owner, blockPosition(), radius() * tickCount / 8, 0.5);
        }
        if (tickCount == 1) {
            sound(SoundEvents.PLAYER_HURT_FREEZE, 1.2F, 0.7F);
        }
        if (tickCount % 15 == 0) {
            for (LivingEntity target : around(radius(), 2)) {
                MagicService.hurt(spell().school(), owner, this, target, 3 * power);
                SpellProjectile.chill(target);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 4, false, false, true));
            }
        }
        scatter(ParticleTypes.SNOWFLAKE, 2, 0.4);
    }

    private void icePrison() {
        if (tickCount == 1) {
            for (LivingEntity target : around(radius(), 3)) {
                stun(target, life(), 20);
                SpellProjectile.chill(target);
                target.setDeltaMovement(0, target.getDeltaMovement().y, 0);
            }
        }
        if (tickCount == life()) {
            for (LivingEntity target : around(radius() + 1, 3)) {
                MagicService.hurt(spell().school(), owner, this, target, 12 * power);
            }
            particles(ParticleTypes.SNOWFLAKE, position().add(0, 1, 0), 60, 0.5, 0.2);
            sound(SoundEvents.GLASS_BREAK, 1.4F, 0.6F);
        }
    }

    private void blizzard() {
        if (tickCount % 30 == 1) {
            sound(SoundEvents.ELYTRA_FLYING, 0.35F, 1.4F);
        }
        scatter(ParticleTypes.SNOWFLAKE, 14, 4);
        scatter(ParticleTypes.CLOUD, 1, 4.5);
        if (tickCount % 10 == 0) {
            TerrainBreaker.freeze(owner, blockPosition(), radius(), 0.12);
            for (LivingEntity target : around(radius(), 6)) {
                MagicService.hurt(spell().school(), owner, this, target, 5 * power);
                SpellProjectile.chill(target);
            }
        }
    }

    /** Os dois lados calculam o mesmo caminho, para o movimento ficar liso. */
    private void advance() {
        Vec3 next = position().add(facing().scale(AVALANCHE_SPEED));
        BlockPos ground = TerrainBreaker.groundBelow(level(), next);
        setPos(next.x, ground == null ? next.y - 0.5 : ground.getY() + 1, next.z);
    }

    private void avalanche() {
        Vec3 side = facing().yRot((float) Math.PI / 2);
        for (LivingEntity target : around(5 * area(), 4)) {
            Vec3 offset = target.position().subtract(position());
            if (Math.abs(offset.dot(facing())) < 1.8 && Math.abs(offset.dot(side)) < 4 * area()) {
                if (hit.add(target)) {
                    MagicService.hurt(spell().school(), owner, this, target, 30 * power);
                    SpellProjectile.chill(target);
                }
                SkillCast.pushAway(target.position().subtract(facing()), target, 0.5, 0.1);
            }
        }
        for (int i = 0; i < 5; i++) {
            Vec3 at = position().add(side.scale((random.nextDouble() * 8 - 4) * area())).add(0, random.nextDouble() * 2, 0);
            particles(ParticleTypes.CLOUD, at, 1, 0.3, 0.05);
            particles(ParticleTypes.SNOWFLAKE, at, 2, 0.4, 0.1);
        }
        if (tickCount % 3 == 0) {
            TerrainBreaker.freeze(owner, blockPosition(), 3.5, 0.5);
            sound(SoundEvents.SNOW_BREAK, 1.8F, 0.5F);
        }
        if (tickCount % 6 == 0) {
            sound(SoundEvents.GENERIC_EXPLODE.value(), 0.4F, 0.5F);
        }
    }

    // Raio

    private void staticField() {
        if (tickCount % 12 != 0) {
            scatter(ParticleTypes.ELECTRIC_SPARK, 3, 1.5);
            return;
        }
        List<LivingEntity> targets = around(radius(), 3);
        targets.stream().limit(5).forEach(target -> {
            Vec3 at = target.getBoundingBox().getCenter();
            beam(position().add(0, 0.6, 0), at, BeamPayload.BOLT);
            MagicService.hurt(spell().school(), owner, this, target, 6 * power);
            stun(target, 6, 0);
            particles(ParticleTypes.ELECTRIC_SPARK, at, 10, 0.2, 0.2);
        });
        if (!targets.isEmpty()) {
            sound(SoundEvents.LIGHTNING_BOLT_IMPACT, 0.4F, 1.8F);
        }
    }

    private void storm() {
        if (tickCount % 8 != 0) {
            return;
        }
        List<LivingEntity> targets = around(radius(), 6);
        Vec3 at;
        if (!targets.isEmpty() && random.nextInt(4) != 0) {
            at = targets.get(random.nextInt(targets.size())).position();
        } else {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = Math.sqrt(random.nextDouble()) * radius();
            at = position().add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
        }
        BlockPos ground = TerrainBreaker.groundBelow(level(), at);
        beam(at.add(0, 14, 0), at, BeamPayload.STRIKE);
        for (LivingEntity target : targets) {
            if (target.position().distanceTo(at) < 2.5 * area()) {
                MagicService.hurt(spell().school(), owner, this, target, 16 * power);
            }
        }
        if (ground != null) {
            TerrainBreaker.crater(owner, ground, 0.7, 2.2);
        }
        particles(ParticleTypes.ELECTRIC_SPARK, at.add(0, 0.3, 0), 24, 0.4, 0.5);
        level().playSound(null, at.x, at.y, at.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 1.2F, 1.1F);
    }

    private void judgment() {
        if (tickCount < JUDGMENT_CHARGE) {
            scatter(ParticleTypes.ELECTRIC_SPARK, 4, 0.5);
            if (tickCount % 7 == 1) {
                sound(SoundEvents.TRIDENT_RETURN, 1.0F, 0.6F + tickCount * 0.04F);
            }
            return;
        }
        if (tickCount > JUDGMENT_CHARGE) {
            return;
        }
        for (int i = 0; i < 5; i++) {
            beam(position().add(random.nextGaussian() * 2, 30, random.nextGaussian() * 2), position(), BeamPayload.STRIKE);
        }
        blast(65, 0.6, 0.6, target -> stun(target, 30, 8));
        ground(2.6, 7);
        particles(ParticleTypes.FLASH, position().add(0, 1, 0), 3, 0.2, 0);
        particles(ParticleTypes.ELECTRIC_SPARK, position().add(0, 1, 0), 160, 1.2, 1);
        sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 3.0F, 0.9F);
        sound(SoundEvents.LIGHTNING_BOLT_IMPACT, 2.0F, 0.6F);
    }

    // Vazio

    private void rift() {
        if (tickCount == 1) {
            sound(SoundEvents.WARDEN_SONIC_BOOM, 0.7F, 0.6F);
        }
        if (tickCount <= riftLength()) {
            Vec3 at = position().add(facing().scale(tickCount));
            BlockPos ground = TerrainBreaker.groundBelow(level(), at);
            if (ground != null) {
                TerrainBreaker.crater(owner, ground, 0.9, 2);
            }
        }
        double open = Math.min(riftLength(), tickCount);
        for (LivingEntity target : around(riftLength() + 4, 5)) {
            double along = target.position().subtract(position()).dot(facing());
            Vec3 closest = position().add(facing().scale(Math.clamp(along, 0, open)));
            Vec3 toRift = closest.subtract(target.position());
            double distance = toRift.horizontalDistance();
            if (distance > 4.5 * area()) {
                continue;
            }
            pull(target, toRift, 0.09);
            if (tickCount % 8 == 0 && distance < 1.6 * area() + target.getBbWidth() / 2) {
                MagicService.hurt(spell().school(), owner, this, target, 9 * power);
            }
        }
        Vec3 at = position().add(facing().scale(random.nextDouble() * open)).add(0, 1.2, 0);
        particles(ParticleTypes.REVERSE_PORTAL, at, 6, 0.3, 0.05);
    }

    private void blackHole() {
        Vec3 center = position().add(0, BLACK_HOLE_HEIGHT, 0);
        if (tickCount % 20 == 1) {
            sound(SoundEvents.WARDEN_HEARTBEAT, 2.5F, 0.5F);
            sound(SoundEvents.PORTAL_AMBIENT, 1.0F, 0.5F);
        }
        for (LivingEntity target : around(radius(), 8)) {
            Vec3 toCenter = center.subtract(target.getBoundingBox().getCenter());
            pull(target, toCenter, 0.16);
            if (tickCount % 8 == 0 && toCenter.length() < 4 * area()) {
                MagicService.hurt(spell().school(), owner, this, target, 9 * power);
            }
        }
        if (tickCount % 4 == 0 && tickCount < life() - 20) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = 1 + random.nextDouble() * 5;
            BlockPos ground = TerrainBreaker.groundBelow(level(),
                    position().add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance));
            if (ground != null) {
                TerrainBreaker.tearOut(owner, ground, center);
            }
        }
        if (tickCount == life()) {
            for (LivingEntity target : around(7 * area(), 8)) {
                if (MagicService.hurt(spell().school(), owner, this, target, 40 * power)) {
                    SkillCast.pushAway(center, target, 1.4, 0.6);
                }
            }
            particles(ParticleTypes.EXPLOSION_EMITTER, center, 1, 0, 0);
            particles(ParticleTypes.REVERSE_PORTAL, center, 200, 1, 0.8);
            sound(SoundEvents.GENERIC_EXPLODE.value(), 2.0F, 0.5F);
            sound(SoundEvents.WARDEN_SONIC_BOOM, 1.2F, 0.7F);
        }
    }

    // Partes comuns

    private List<LivingEntity> around(double radius, double height) {
        AABB area = new AABB(position(), position()).inflate(radius, 0, radius).expandTowards(0, height, 0).move(0, -1, 0);
        List<LivingEntity> targets = SkillCast.enemies(owner, area);
        targets.removeIf(target -> target.position().subtract(position()).horizontalDistance() > radius + target.getBbWidth() / 2);
        return targets;
    }

    private void blast(float damage, double push, double up, Consumer<LivingEntity> effect) {
        for (LivingEntity target : around(radius(), 6)) {
            double distance = target.position().subtract(position()).horizontalDistance();
            if (MagicService.hurt(spell().school(), owner, this, target, damage * power * (float) (1 - 0.5 * distance / (radius() + 1)))) {
                SkillCast.pushAway(position(), target, push, up);
                effect.accept(target);
            }
        }
    }

    private void stun(LivingEntity target, int ticks, int bossTicks) {
        int duration = target.getType().is(Tags.EntityTypes.BOSSES) ? bossTicks : ticks;
        if (duration > 0) {
            target.addEffect(new MobEffectInstance(ModEffects.STUNNED, duration, 0, false, false, true), owner);
        }
    }

    private static void pull(LivingEntity target, Vec3 toward, double strength) {
        if (target.getType().is(Tags.EntityTypes.BOSSES)) {
            return;
        }
        Vec3 motion = toward.normalize().scale(strength);
        target.setDeltaMovement(target.getDeltaMovement().scale(0.92).add(motion));
        target.fallDistance = 0;
        target.hurtMarked = true;
    }

    private void ground(double breakRadius, double crackRadius) {
        BlockPos ground = TerrainBreaker.groundBelow(level(), position());
        if (ground != null) {
            TerrainBreaker.crater(owner, ground, breakRadius, crackRadius);
        }
    }

    private void scatter(ParticleOptions particle, int count, double height) {
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = Math.sqrt(random.nextDouble()) * radius();
            particles(particle, position().add(Math.cos(angle) * distance, random.nextDouble() * height,
                    Math.sin(angle) * distance), 1, 0.05, 0.02);
        }
    }

    private void particles(ParticleOptions particle, Vec3 at, int count, double spread, double speed) {
        ((ServerLevel) level()).sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    private void beam(Vec3 from, Vec3 to, int style) {
        PacketDistributor.sendToPlayersTrackingEntity(this, new BeamPayload(from, to, spell().school(), style));
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SPELL, 0);
        builder.define(AREA, 1F);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128 * 128;
    }
}
