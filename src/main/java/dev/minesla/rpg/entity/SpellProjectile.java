package dev.minesla.rpg.entity;

import dev.minesla.rpg.combat.skill.SkillCast;
import dev.minesla.rpg.combat.skill.TerrainBreaker;
import dev.minesla.rpg.magic.MagicService;
import dev.minesla.rpg.magic.Spell;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Magia que voa em linha reta: bola de fogo, lança, estilhaço e esfera do vazio. */
public final class SpellProjectile extends Projectile {
    private static final EntityDataAccessor<Integer> SPELL =
            SynchedEntityData.defineId(SpellProjectile.class, EntityDataSerializers.INT);
    private static final int LIFE = 60;

    private final Set<Entity> pierced = new HashSet<>();
    private float power = 1;
    private float area = 1;

    public SpellProjectile(EntityType<? extends SpellProjectile> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public SpellProjectile(ServerPlayer owner, Spell spell, float power, float area) {
        this(ModEntities.SPELL_PROJECTILE.get(), owner.level());
        setOwner(owner);
        entityData.set(SPELL, spell.ordinal());
        this.power = power;
        this.area = area;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SPELL, 0);
    }

    public Spell spell() {
        return Spell.byId(entityData.get(SPELL));
    }

    public void shoot(Vec3 direction, double speed) {
        setDeltaMovement(direction.normalize().scale(speed));
        ProjectileUtil.rotateTowardsMovement(this, 1);
        yRotO = getYRot();
        xRotO = getXRot();
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && !pierced.contains(SkillCast.body(target))
                && (!(getOwner() instanceof ServerPlayer owner)
                        || SkillCast.body(target) instanceof LivingEntity living && SkillCast.isEnemy(owner, living));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            if (tickCount > LIFE || !(getOwner() instanceof ServerPlayer)) {
                discard();
                return;
            }
            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hit.getType() != HitResult.Type.MISS) {
                onHit(hit);
            }
        } else {
            trail();
        }
        Vec3 motion = getDeltaMovement();
        setPos(position().add(motion));
        ProjectileUtil.rotateTowardsMovement(this, 1);
    }

    private void trail() {
        Vec3 at = getBoundingBox().getCenter();
        Vec3 motion = getDeltaMovement();
        for (int i = 0; i < 3; i++) {
            Vec3 point = at.add(motion.scale(i / 3.0));
            level().addParticle(spell().school().particle(), point.x + random.nextGaussian() * 0.08,
                    point.y + random.nextGaussian() * 0.08, point.z + random.nextGaussian() * 0.08, 0, 0.01, 0);
        }
        if (spell() == Spell.FIREBALL) {
            level().addParticle(ParticleTypes.SMOKE, at.x, at.y, at.z, 0, 0.02, 0);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        if (!(getOwner() instanceof ServerPlayer owner)) {
            return;
        }
        Vec3 at = result.getLocation();
        if (result instanceof EntityHitResult hit && SkillCast.body(hit.getEntity()) instanceof LivingEntity target) {
            if (spell() == Spell.IGNEOUS_LANCE) {
                pierced.add(target);
                MagicService.hurt(spell().school(), owner, this, target, 24 * power);
                target.igniteForSeconds(5);
                sparks(at, 20);
                return;
            }
            if (spell() == Spell.ICE_SHARDS) {
                MagicService.hurt(spell().school(), owner, this, target, 5 * power);
                chill(target);
            }
        }
        switch (spell()) {
            case FIREBALL -> {
                explode(owner, at, 2.6, 11, target -> target.igniteForSeconds(4));
                TerrainBreaker.burst(owner, at, 1.5);
                TerrainBreaker.ignite(owner, blockPosition(), 2, 0.25);
                boom(at, SoundEvents.GENERIC_EXPLODE.value(), 0.7F, 1.4F);
                send(ParticleTypes.LAVA, at, 10, 0.3, 0);
                send(ParticleTypes.EXPLOSION, at, 1, 0, 0);
            }
            case IGNEOUS_LANCE -> {
                explode(owner, at, 2.5, 12, target -> target.igniteForSeconds(4));
                TerrainBreaker.burst(owner, at, 1.8);
                boom(at, SoundEvents.GENERIC_EXPLODE.value(), 0.8F, 1.1F);
                send(ParticleTypes.EXPLOSION, at, 2, 0.4, 0);
            }
            case VOID_ORB -> {
                explode(owner, at, 3.2, 14, target ->
                        SkillCast.pushAway(target.position().add(target.position().subtract(at)), target, 0.6, 0.25));
                TerrainBreaker.burst(owner, at, 1.9);
                boom(at, SoundEvents.ENDERMAN_TELEPORT, 0.9F, 0.5F);
                send(ParticleTypes.REVERSE_PORTAL, at, 60, 0.3, 0.3);
            }
            default -> boom(at, SoundEvents.GLASS_BREAK, 0.5F, 1.8F);
        }
        sparks(at, 24);
        discard();
    }

    private void explode(ServerPlayer owner, Vec3 at, double size, float damage, Consumer<LivingEntity> effect) {
        double radius = size * area;
        for (LivingEntity target : SkillCast.enemies(owner, AABB.ofSize(at, radius * 2, radius * 2, radius * 2))) {
            double distance = target.getBoundingBox().getCenter().distanceTo(at) - target.getBbWidth() / 2;
            if (distance <= radius && MagicService.hurt(spell().school(), owner, this, target,
                    damage * power * (float) (1 - 0.4 * Math.max(0, distance) / radius))) {
                effect.accept(target);
            }
        }
    }

    static void chill(LivingEntity target) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1, false, false, true));
        target.setTicksFrozen(Math.max(target.getTicksFrozen(), target.getTicksRequiredToFreeze() + 60));
    }

    private void sparks(Vec3 at, int count) {
        send(spell().school().particle(), at, count, 0.2, 0.15);
    }

    private void send(ParticleOptions particle, Vec3 at, int count, double spread, double speed) {
        ((ServerLevel) level()).sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    private void boom(Vec3 at, SoundEvent sound, float volume, float pitch) {
        level().playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }
}
