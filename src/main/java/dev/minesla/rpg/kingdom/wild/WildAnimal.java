package dev.minesla.rpg.kingdom.wild;

import dev.minesla.rpg.registry.ModEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Animal dos reinos: pasta, se reproduz e foge ou revida, conforme o {@link WildKind}. */
public final class WildAnimal extends Animal implements Wild {
    /** A lã do carneiro leva este tempo para se carregar de novo. */
    private static final int SHOCK_COOLDOWN = 60;
    private static final float SHOCK_STRENGTH = 0.5F;
    private static final EntityDataAccessor<Boolean> HIDDEN = SynchedEntityData.defineId(WildAnimal.class, EntityDataSerializers.BOOLEAN);
    /** O caracol fica na casca por este tempo, que recomeça a cada golpe, e lá só um quinto do dano passa. */
    private static final int SHELL_TICKS = 100;
    private static final float SHELL_DAMAGE = 0.2F;
    /** Enrolado, o tatu quase não se fere. Ele também se enrola, por menos tempo, quando alguém corre a esta distância. */
    private static final float ROLLED_DAMAGE = 0.1F;
    private static final double STARTLED = 4.5;
    private static final int STARTLED_TICKS = 50;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final WildKind kind;
    private final WildFight fight;
    private int nextShock;
    private int shell;

    public WildAnimal(EntityType<? extends WildAnimal> type, Level level, WildKind kind) {
        super(type, level);
        this.kind = kind;
        this.fight = new WildFight(this, kind);
        if (swims()) {
            setPathfindingMalus(PathType.WATER, 0);
        }
        if (kind.flies()) {
            moveControl = new FlyingMoveControl(this, 12, kind.drifts());
            setNoGravity(kind.drifts());
            FlyingPathNavigation wings = new FlyingPathNavigation(this, level);
            wings.setCanFloat(true);
            navigation = wings;
        }
        if (!level.isClientSide) {
            addGoals();
        }
    }

    /** Fora de {@code registerGoals}, que o jogo chama antes de {@code kind} existir. */
    private void addGoals() {
        boolean fightsBack = kind.temper() == WildKind.Temper.DEFENSIVE;
        goalSelector.addGoal(0, new FloatGoal(this));
        if (fightsBack) {
            goalSelector.addGoal(1, new WildFightGoal(this, fight, 1.6));
            targetSelector.addGoal(1, new HurtByTargetGoal(this) {
                @Override
                public boolean canUse() {
                    return !isBaby() && super.canUse();
                }
            });
        }
        goalSelector.addGoal(1, new PanicGoal(this, 1.7) {
            @Override
            public boolean canUse() {
                return (!fightsBack || isBaby()) && !kind.hasShell() && super.canUse();
            }
        });
        goalSelector.addGoal(2, new BreedGoal(this, 1));
        goalSelector.addGoal(3, new TemptGoal(this, 1.2, this::isFood, false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.2));
        if (kind == WildKind.ANTELOPE) {
            // Arisco: só deixa chegar perto quem se agacha ou traz comida.
            goalSelector.addGoal(4, new AvoidEntityGoal<>(this, Player.class, 9, 1, 1.5, player -> !player.isDiscrete()));
        }
        goalSelector.addGoal(5, kind.drifts() ? new DriftGoal(this, 1.5, 5, 12, 0.07) : kind.flies() ? new WaterAvoidingRandomFlyingGoal(this, 1) 
                : swims() ? new RandomStrollGoal(this, 1, 80)
                : new WaterAvoidingRandomStrollGoal(this, kind == WildKind.ANTELOPE ? 0.65 : 1));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    public static AttributeSupplier.Builder attributes(WildKind kind) {
        AttributeSupplier.Builder builder = Mob.createMobAttributes().add(Attributes.MAX_HEALTH, kind.health).add(Attributes.ATTACK_DAMAGE, kind.damage)
                .add(Attributes.MOVEMENT_SPEED, kind.speed).add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, kind == WildKind.PENGUIN ? 1 : 0)
                .add(Attributes.KNOCKBACK_RESISTANCE, kind.health >= 30 ? 0.5 : 0);
        return kind.flies() ? builder.add(Attributes.FLYING_SPEED, 0.5) : builder;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(HIDDEN, false);
    }

    @Override
    public boolean isHidden() {
        return entityData.get(HIDDEN);
    }

    @Override
    protected boolean isImmobile() {
        return isHidden() || super.isImmobile();
    }

    private void closeShell(int ticks) {
        shell = Math.max(shell, ticks);
        entityData.set(HIDDEN, true);
        getNavigation().stop();
    }

    /** Os animais do jogo procuram grama e luz, que no Nether não existem. */
    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return kind.livesInTheNether() ? 0 : super.getWalkTargetValue(pos, level);
    }

    private boolean swims() {
        return kind == WildKind.PENGUIN;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (shell > 0 && --shell == 0) {
            entityData.set(HIDDEN, false);
        }
        if (kind.drifts() && !level().isClientSide) {
            Sky.keepAloft(this);
        }
        if (!level().isClientSide && kind == WildKind.BASALT_ARMADILLO && isAlive() && tickCount % 5 == 0
                && level().getNearestPlayer(getX(), getY(), getZ(), STARTLED, each -> each.isSprinting() && !each.isSpectator()) != null) {
            closeShell(STARTLED_TICKS);
        }
        Vec3 motion = getDeltaMovement();
        if (glides() && !kind.drifts() && !onGround() && motion.y < 0) {
            setDeltaMovement(motion.multiply(1, 0.6, 1));
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return !glides() && super.causeFallDamage(distance, multiplier, source);
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return kind == WildKind.MEERKAT ? 7 : super.getMaxSpawnClusterSize();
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
    public boolean isFood(ItemStack stack) {
        return stack.is(kind.food);
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return (AgeableMob) getType().create(level);
    }

    /** Quem voa e a garça, que só abre as asas para descer. */
    private boolean glides() {
        return kind.flies() || kind == WildKind.SILVER_HERON;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (kind.isCharged() && source.is(DamageTypeTags.IS_LIGHTNING)) {
            return false;
        }
        boolean shielded = isHidden() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        boolean hurt = super.hurt(source, shielded ? amount * (kind == WildKind.BASALT_ARMADILLO ? ROLLED_DAMAGE : SHELL_DAMAGE) : amount);
        if (hurt && !level().isClientSide) {
            if (kind.hasShell() && isAlive()) {
                closeShell(SHELL_TICKS);
            }
            if (kind == WildKind.SILVER_HERON && onGround()) {
                setDeltaMovement(getDeltaMovement().add(0, 0.75, 0));
            }
            if (kind == WildKind.SHOCK_RAM && !isBaby() && tickCount >= nextShock && source.getDirectEntity() instanceof LivingEntity attacker) {
                nextShock = tickCount + SHOCK_COOLDOWN;
                fight.shock(attacker, SHOCK_STRENGTH);
            }
        }
        return hurt;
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
