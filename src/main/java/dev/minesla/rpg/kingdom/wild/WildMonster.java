package dev.minesla.rpg.kingdom.wild;

import dev.minesla.rpg.boss.Foes;
import dev.minesla.rpg.registry.ModEffects;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Hostil dos reinos. O dano e a resistência acompanham o nível do jogador, como nos mobs das dungeons. */
public final class WildMonster extends Monster implements Wild, Foes.Striker {
    private static final EntityDataAccessor<Boolean> CLIMBING =
            SynchedEntityData.defineId(WildMonster.class, EntityDataSerializers.BOOLEAN);
    private static final double SIGHT = 24;
    /** O urso ataca quem entra neste raio e desiste depois do segundo, contados do lugar dele. */
    private static final double TERRITORY = 9;
    private static final int CHASE = 26;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final WildKind kind;
    private final WildFight fight;

    public WildMonster(EntityType<? extends WildMonster> type, Level level, WildKind kind) {
        super(type, level);
        this.kind = kind;
        this.fight = new WildFight(this, kind);
        xpReward = switch (kind) {
            case SNOW_TROLL, BROKEN_COPPER_GOLEM -> 30;
            case CAVE_BEAR -> 10;
            default -> 6;
        };
        if (kind.climbs()) {
            navigation = new WallClimberNavigation(this, level);
        } else if (kind.flies()) {
            navigation = new FlyingPathNavigation(this, level);
            moveControl = new FlyingMoveControl(this, 20, true);
            setNoGravity(true);
        }
        if (!level.isClientSide) {
            addGoals();
        }
    }

    private void addGoals() {
        boolean territorial = kind.temper() == WildKind.Temper.TERRITORIAL;
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new WildFightGoal(this, fight, 1));
        if (territorial) {
            goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 0.8));
        }
        goalSelector.addGoal(3, kind.flies() ? new WaterAvoidingRandomFlyingGoal(this, 1) : new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        HurtByTargetGoal revenge = new HurtByTargetGoal(this);
        // A matilha inteira responde por um.
        targetSelector.addGoal(1, kind == WildKind.ICE_WOLF ? revenge.setAlertOthers() : revenge);
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                target -> !territorial || distanceTo(target) < TERRITORY));
    }

    public static AttributeSupplier.Builder attributes(WildKind kind) {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, kind.health).add(Attributes.ATTACK_DAMAGE, kind.damage)
                .add(Attributes.MOVEMENT_SPEED, kind.speed).add(Attributes.FOLLOW_RANGE, SIGHT).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.FLYING_SPEED, 0.8)
                .add(Attributes.KNOCKBACK_RESISTANCE, kind.health >= 100 ? 0.9 : kind.health >= 40 ? 0.6 : 0.1);
    }

    @Override
    public WildKind kind() {
        return kind;
    }

    @Override
    public WildFight fight() {
        return fight;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CLIMBING, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && kind.climbs()) {
            entityData.set(CLIMBING, horizontalCollision);
        }
        if (!level().isClientSide && kind.flies()) {
            // Atordoado ou morto, despenca.
            setNoGravity(isAlive() && !hasEffect(ModEffects.STUNNED));
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (kind.temper() == WildKind.Temper.TERRITORIAL) {
            if (!hasRestriction()) {
                restrictTo(blockPosition(), (int) TERRITORY);
            }
            LivingEntity target = getTarget();
            if (target != null && getRestrictCenter().distSqr(blockPosition()) > CHASE * CHASE) {
                setTarget(null);
                setLastHurtByMob(null);
            }
        }
    }

    @Override
    public boolean onClimbable() {
        return kind.climbs() ? entityData.get(CLIMBING) : super.onClimbable();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return !kind.flies() && super.causeFallDamage(distance, multiplier, source);
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return kind == WildKind.ICE_WOLF ? 5 : super.getMaxSpawnClusterSize();
    }

    @Override
    public boolean strike(Entity direct, LivingEntity target, float amount) {
        return fight.strike(direct, target, amount);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (kind.isCharged() && source.is(DamageTypeTags.IS_LIGHTNING)) {
            return false;
        }
        boolean absolute = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        return super.hurt(source, absolute ? amount : WildFight.soften(source, amount));
    }

    @Override
    public boolean addEffect(MobEffectInstance effect, @Nullable Entity source) {
        boolean added = super.addEffect(effect, source);
        if (added && effect.is(ModEffects.STUNNED) && !level().isClientSide) {
            fight.cancel();
        }
        return added;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide) {
            fight.cancel();
        }
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return kind.voice.ambient;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return kind.voice.hurt;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return kind.voice.death;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * kind.pitch;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        Wild.addController(this, controllers);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
