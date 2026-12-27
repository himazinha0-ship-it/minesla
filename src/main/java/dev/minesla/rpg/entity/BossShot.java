package dev.minesla.rpg.entity;

import dev.minesla.rpg.boss.BossEntity;
import dev.minesla.rpg.boss.Foes;
import dev.minesla.rpg.combat.skill.SkillCast;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Disparo dos bosses, das armas que eles soltam e dos mobs de dungeon. Não quebra blocos. */
public final class BossShot extends Projectile {
    public enum Kind {
        FIRE(0xFF7A1E, 0xFFD27A, 1.4, false),
        ICE(0x6FD0FF, 0xE6FAFF, 1.4, false),
        LIGHTNING(0xFFE23C, 0xFFFFD0, 1.4, false),
        VOID(0xA340F0, 0xF0B8FF, 1.4, false),
        ROCK(0xFF6A10, 0xFFD27A, 2.8, false),
        STAR(0x7FB4FF, 0xFFFFFF, 1.6, false),
        SOUL(0x4CF0A0, 0xE0FFEE, 1.2, false),
        ASH_WAVE(0xFF7A3C, 0xFFE0B0, 0, true),
        /** Vai e volta para a mão. */
        ARCANE_BLADE(0x9A6CFF, 0xF0E4FF, 0, true),
        /** Leva o dono até onde cair. */
        HORIZON_SPEAR(0xC04CFF, 0xF4D8FF, 3.5, false),
        /** Flecha do Esqueleto Relampejante: ao cair, a faísca pega quem estiver perto. */
        SPARK_ARROW(0xFFE23C, 0xFFFFD0, 2, false),
        BOULDER(0xB08A60, 0xFFE8C8, 2.4, false),
        BOMB(0xFF7A1E, 0xFFE09A, 3.0, false),
        /** Cai e deixa uma nuvem de esporos. */
        SPORE(0x9AC83C, 0xE8FF9A, 2.0, false),
        SPORE_DART(0x9AC83C, 0xE8FF9A, 1.2, false),
        WEB(0xE8DCE4, 0xFFFFFF, 1.4, false),
        WATER(0x2FA8E0, 0xD0F8FF, 1.6, false),
        GEAR(0xE8A83C, 0xFFF0C0, 1.4, false),
        ECLIPSE(0x7A3CD0, 0xFFE0A0, 1.8, false),
        FROST_WAVE(0x5FC8FF, 0xE6FAFF, 0, true),
        BLOOD_WAVE(0xC01028, 0xFF8090, 0, true),
        ECLIPSE_WAVE(0x7A3CD0, 0xFFE0A0, 0, true);

        private final int color;
        private final int light;
        private final double blast;
        private final boolean piercing;

        Kind(int color, int light, double blast, boolean piercing) {
            this.color = color;
            this.light = light;
            this.blast = blast;
            this.piercing = piercing;
        }

        /** Voa em arco e cai. */
        boolean falls() {
            return this == ROCK || this == BOULDER || this == BOMB || this == SPORE;
        }

        public int color() {
            return color;
        }

        public int light() {
            return light;
        }
    }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(BossShot.class, EntityDataSerializers.INT);
    private static final int LIFE = 80;
    private static final int BLADE_TURN = 14;
    private static final double LOB_GRAVITY = 0.06;

    private final Set<Entity> pierced = new HashSet<>();
    private @Nullable LivingEntity prey;
    private float damage;
    private boolean returning;

    public BossShot(EntityType<? extends BossShot> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public static BossShot shoot(LivingEntity owner, Kind kind, Vec3 from, Vec3 direction, double speed, float damage) {
        BossShot shot = new BossShot(ModEntities.BOSS_SHOT.get(), owner.level());
        shot.setOwner(owner);
        shot.damage = damage;
        shot.entityData.set(KIND, kind.ordinal());
        shot.setPos(from);
        shot.aim(direction.normalize().scale(speed));
        shot.yRotO = shot.getYRot();
        shot.xRotO = shot.getXRot();
        owner.level().addFreshEntity(shot);
        return shot;
    }

    private void aim(Vec3 motion) {
        setDeltaMovement(motion);
        hasImpulse = true;
        ProjectileUtil.rotateTowardsMovement(this, 1);
    }

    /** Curva de leve na direção do alvo. */
    public BossShot follow(@Nullable LivingEntity target) {
        prey = target;
        return this;
    }

    /** Arremesso em arco que cai no ponto depois de {@code ticks}. */
    public void lob(Vec3 to, int ticks) {
        Vec3 way = to.subtract(position());
        aim(new Vec3(way.x / ticks, way.y / ticks + LOB_GRAVITY * ticks / 2, way.z / ticks));
    }

    public Kind kind() {
        return Kind.values()[Mth.clamp(entityData.get(KIND), 0, Kind.values().length - 1)];
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && getOwner() instanceof LivingEntity owner
                && SkillCast.body(target) instanceof LivingEntity body && !pierced.contains(body) && Foes.isFoe(owner, body);
    }

    @Override
    public void tick() {
        super.tick();
        if (kind().falls()) {
            setDeltaMovement(getDeltaMovement().subtract(0, LOB_GRAVITY, 0));
        }
        if (level().isClientSide) {
            level().addParticle(switch (kind()) {
                case ROCK -> ParticleTypes.FLAME;
                case BOULDER, WEB, GEAR -> ParticleTypes.WHITE_ASH;
                case BOMB -> ParticleTypes.SMOKE;
                case SPORE, SPORE_DART -> ParticleTypes.SPORE_BLOSSOM_AIR;
                case WATER -> ParticleTypes.SPLASH;
                case FROST_WAVE -> ParticleTypes.SNOWFLAKE;
                case BLOOD_WAVE -> ParticleTypes.CRIMSON_SPORE;
                case SPARK_ARROW -> ParticleTypes.ELECTRIC_SPARK;
                default -> ParticleTypes.END_ROD;
            }, getX(), getY(0.5), getZ(), 0, 0, 0);
        } else {
            if (tickCount > LIFE || !(getOwner() instanceof LivingEntity owner) || !owner.isAlive()) {
                discard();
                return;
            }
            steer(owner);
            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hit.getType() != HitResult.Type.MISS) {
                strike(owner, hit);
            }
        }
        setPos(position().add(getDeltaMovement()));
        ProjectileUtil.rotateTowardsMovement(this, 1);
    }

    private void steer(LivingEntity owner) {
        double speed = getDeltaMovement().length();
        if (prey != null && prey.isAlive() && tickCount > 4 && tickCount < 50) {
            Vec3 way = prey.getBoundingBox().getCenter().subtract(position()).normalize();
            aim(getDeltaMovement().normalize().lerp(way, 0.1).normalize().scale(speed));
        }
        if (kind() == Kind.ARCANE_BLADE && (returning || tickCount >= BLADE_TURN)) {
            if (!returning) {
                turnBack();
            }
            Vec3 way = owner.getBoundingBox().getCenter().subtract(position());
            if (way.length() < 1.6) {
                discard();
            } else {
                aim(way.normalize().scale(1.4));
            }
        }
    }

    private void turnBack() {
        returning = true;
        noPhysics = true;
        // Na volta pode ferir outra vez quem já foi ferido na ida.
        pierced.clear();
    }

    private void strike(LivingEntity owner, HitResult hit) {
        if (hit instanceof EntityHitResult entityHit && SkillCast.body(entityHit.getEntity()) instanceof LivingEntity target) {
            pierced.add(target);
            Foes.hurt(owner, this, target, damage);
            afflict(target);
        } else if (kind() == Kind.ARCANE_BLADE) {
            if (!returning) {
                turnBack();
            }
            return;
        }
        if (kind().piercing && hit instanceof EntityHitResult) {
            return;
        }
        burst(owner, hit.getLocation());
        discard();
    }

    private void afflict(LivingEntity target) {
        switch (kind()) {
            case FIRE, ASH_WAVE, ROCK -> target.igniteForSeconds(3);
            case SPORE, SPORE_DART -> target.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0, false, true, true));
            case WEB -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2, false, false, true));
            case ICE, FROST_WAVE -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1, false, false, true));
            default -> { }
        }
    }

    private void burst(LivingEntity owner, Vec3 at) {
        double radius = kind().blast;
        for (LivingEntity target : Foes.in(owner, AABB.ofSize(at, radius * 2, radius * 2, radius * 2))) {
            if (pierced.add(target) && Foes.hurt(owner, this, target, damage * 0.7F)) {
                afflict(target);
                SkillCast.pushAway(at, target, 0.4, 0.3);
            }
        }
        ServerLevel level = (ServerLevel) level();
        switch (kind()) {
            case BOULDER, BOMB -> {
                level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 2, 0.4, 0.2, 0.4, 0);
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y + 0.3, at.z, 10, 0.6, 0.2, 0.6, 0.02);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.0F, 1.0F);
            }
            case SPORE -> {
                Hazard.spawn(owner, Hazard.Kind.SPORES, at, 6, damage * 0.35F);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.FUNGUS_BREAK, SoundSource.HOSTILE, 1.4F, 0.6F);
            }
            case WATER -> {
                level.sendParticles(ParticleTypes.SPLASH, at.x, at.y, at.z, 40, 0.5, 0.3, 0.5, 0.2);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_SPLASH, SoundSource.HOSTILE, 1.0F, 1.2F);
            }
            case ROCK -> {
                level.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 30, 0.6, 0.3, 0.6, 0);
                level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 2, 0.4, 0.2, 0.4, 0);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.2F, 0.7F);
            }
            case HORIZON_SPEAR -> {
                arrive(owner, at);
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y + 0.5, at.z, 80, 0.8, 0.5, 0.8, 0.2);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_TELEPORT, SoundSource.HOSTILE, 1.4F, 0.7F);
            }
            case SPARK_ARROW -> {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 30, 0.5, 0.4, 0.5, 0.1);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.HOSTILE, 0.3F, 1.8F);
            }
            default -> {
                level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 10, 0.2, 0.2, 0.2, 0.08);
                level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.HOSTILE, 0.8F, 1.3F);
            }
        }
    }

    /** Põe o dono onde a lança caiu, recuando pelo caminho dela até ele caber. */
    private void arrive(LivingEntity owner, Vec3 at) {
        Vec3 back = getDeltaMovement().normalize().scale(-0.5);
        for (int i = 0; i < 8; i++) {
            for (int up = 0; up <= 1; up++) {
                Vec3 to = at.add(back.scale(i)).add(0, up, 0);
                boolean allowed = !(owner instanceof BossEntity boss) || boss.inArena(to);
                if (allowed && level().noCollision(owner, owner.getBoundingBox().move(to.subtract(owner.position())))) {
                    owner.teleportTo(to.x, to.y, to.z);
                    owner.fallDistance = 0;
                    return;
                }
            }
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0);
    }
}
