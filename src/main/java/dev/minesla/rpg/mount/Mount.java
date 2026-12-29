package dev.minesla.rpg.mount;

import dev.minesla.rpg.stats.SpeedService;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Uma montaria. Selvagem, é um bicho que se conquista com comida. Domada, é só a aparência de um {@link Steed}: nunca é salva no mundo e some
 * quando o dono se afasta. Quem monta conduz no próprio cliente, como nos cavalos do jogo.
 */
public final class Mount extends PathfinderMob implements GeoEntity, OwnableEntity {
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(Mount.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> LEVEL = SynchedEntityData.defineId(Mount.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> BREATH = SynchedEntityData.defineId(Mount.class, EntityDataSerializers.FLOAT);
    /** Instante do mundo em que o golpe volta. */
    private static final EntityDataAccessor<Long> READY_AT = SynchedEntityData.defineId(Mount.class, EntityDataSerializers.LONG);

    /** Um valor de {@code MOVEMENT_SPEED} vira 43,2 vezes ele em blocos por segundo, no chão comum. */
    private static final double BLOCKS_PER_SECOND = 43.2;
    /** Nada passa disto, nem com a Destreza no máximo. */
    public static final double TOP_SPEED = 30;
    /** A montaria é sempre pelo menos um quarto mais rápida que o dono correndo a pé. */
    private static final double FASTER_THAN_FEET = 1.25;
    /** Sem apertar correr. */
    private static final float TROT = 0.6F;
    private static final double NEAR_BOSS = 13;
    /** Com pouco terreno pronto à frente, a velocidade cai até esta parte. */
    private static final double WAITING_FOR_LAND = 0.4;

    private static final int FULL_TRUST = 100;
    private static final int FEED_TICKS = 12;
    /** A distância em que uma montaria solta volta ao estábulo. */
    private static final double LEASH = 32;
    private static final double BLOCKS_PER_XP = 10;
    private static final int SAVE_TICKS = 100;
    private static final int CALM_TICKS = 160;

    /** Ar para uns 20 segundos de voo no nível 1 e o dobro no último. */
    private static final float FLIGHT_TICKS = 400;
    private static final float FLAP_COST = 2;
    private static final float BREATH_BACK = 1.6F;
    public static final float FULL_BREATH = 100;

    private final MountKind kind;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    /** Só existe no servidor e em quem já foi domado. */
    private @Nullable Steed steed;
    private int trust;
    private int nextFeed;
    private double walked;
    private int lastHurt = -CALM_TICKS;
    private @Nullable MountAttacks attack;
    private final Map<Integer, Integer> trampled = new HashMap<>();
    private @Nullable Vec3 before;
    private float pace;
    private double climb;
    private int airTicks;
    /** O pulo de quem monta, preenchido só no cliente dele. */
    public boolean jumpHeld;

    public Mount(EntityType<? extends Mount> type, Level level, MountKind kind) {
        super(type, level);
        this.kind = kind;
        if (!level.isClientSide) {
            addGoals();
        }
        if (kind == MountKind.MAGMA_SALAMANDER) {
            setPathfindingMalus(PathType.LAVA, 0);
            setPathfindingMalus(PathType.DANGER_FIRE, 0);
            setPathfindingMalus(PathType.DAMAGE_FIRE, 0);
        }
    }

    public static AttributeSupplier.Builder attributes(MountKind kind) {
        return createMobAttributes().add(Attributes.MAX_HEALTH, kind.maxHealth(1)).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.JUMP_STRENGTH, kind.jump).add(Attributes.SAFE_FALL_DISTANCE, 12).add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.STEP_HEIGHT, kind == MountKind.MOON_STAG ? 2.1 : 1.1).add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    /** Criados no construtor, porque {@code registerGoals} roda antes de {@code kind} existir. */
    private void addGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.5));
        goalSelector.addGoal(2, new FollowOwner());
        goalSelector.addGoal(3, new TemptGoal(this, 1, stack -> !isOwned() && stack.is(kind.food), false));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 0.7) {
            @Override
            public boolean canUse() {
                return !isOwned() && super.canUse();
            }
        });
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    /** Solta, a montaria anda atrás do dono. */
    private final class FollowOwner extends net.minecraft.world.entity.ai.goal.Goal {
        private FollowOwner() {
            setFlags(java.util.EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getOwner() != null && distanceTo(getOwner()) > 7;
        }

        @Override
        public boolean canContinueToUse() {
            return getOwner() != null && distanceTo(getOwner()) > 3.5;
        }

        @Override
        public void tick() {
            if (tickCount % 10 == 0) {
                getNavigation().moveTo(getOwner(), 1.2);
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER, Optional.empty());
        builder.define(LEVEL, 1);
        builder.define(BREATH, FULL_BREATH);
        builder.define(READY_AT, 0L);
    }

    public MountKind kind() {
        return kind;
    }

    @Nullable Steed steed() {
        return steed;
    }

    public int steedLevel() {
        return entityData.get(LEVEL);
    }

    public int form() {
        return Steed.form(steedLevel());
    }

    /** De 0 a 1. */
    public float breath() {
        return entityData.get(BREATH) / FULL_BREATH;
    }

    /** Ticks até o golpe voltar. */
    public int cooldown() {
        return (int) Math.max(0, entityData.get(READY_AT) - level().getGameTime());
    }

    /** O jogador do cliente e a tela do estábulo mostram uma montaria que não está no mundo. */
    public void showAs(int level) {
        entityData.set(LEVEL, level);
        entityData.set(OWNER, Optional.of(getUUID()));
    }

    // Dono

    @Override
    public @Nullable UUID getOwnerUUID() {
        return entityData.get(OWNER).orElse(null);
    }

    public boolean isOwned() {
        return entityData.get(OWNER).isPresent();
    }

    public boolean isOwner(Player player) {
        return player.getUUID().equals(getOwnerUUID());
    }

    /** Passa a ser a aparência de {@code steed}. */
    void become(ServerPlayer owner, Steed newSteed) {
        steed = newSteed;
        entityData.set(OWNER, Optional.of(owner.getUUID()));
        entityData.set(BREATH, FULL_BREATH);
        showName(newSteed);
        grow();
        setHealth(Math.max(1, getMaxHealth() * newSteed.health()));
    }

    private void grow() {
        entityData.set(LEVEL, steed.level());
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(kind.maxHealth(steed.level()));
    }

    void showName(Steed named) {
        setCustomName(named.name().isEmpty() ? null : Component.literal(named.name()));
    }

    /** Sai do mundo sem morrer. */
    void leave() {
        ejectPassengers();
        discard();
    }

    void gainXp(ServerPlayer owner, int amount) {
        if (steed == null || steed.level() >= Steed.MAX_LEVEL) {
            return;
        }
        Steed old = steed;
        steed = steed.withXp(amount);
        if (steed.level() > old.level()) {
            float share = getHealth() / getMaxHealth();
            grow();
            setHealth(getMaxHealth() * Math.max(share, 0.5F));
            Stables.save(owner, this);
            Stables.celebrate(owner, this, old, steed);
        }
    }

    /** A domada é salva só no estábulo; a que o jogo grava junto com o cavaleiro é conferida em {@link Stables#adopt}. */
    @Override
    public boolean shouldBeSaved() {
        return !isOwned() && super.shouldBeSaved();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Trust", trust);
        if (steed != null && isOwned()) {
            tag.putUUID("Owner", getOwnerUUID());
            Steed.CODEC.encodeStart(NbtOps.INSTANCE, steed).ifSuccess(value -> tag.put("Steed", value));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        trust = tag.getInt("Trust");
        if (tag.hasUUID("Owner")) {
            entityData.set(OWNER, Optional.of(tag.getUUID("Owner")));
            Steed.CODEC.parse(NbtOps.INSTANCE, tag.get("Steed")).ifSuccess(value -> {
                steed = value;
                grow();
                setHealth(Math.min(getMaxHealth(), tag.getFloat("Health")));
            });
        }
    }

    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return !isOwned() && trust == 0 && distanceSquared > 110 * 110;
    }

    // Domar e montar

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean food = stack.is(kind.food);
        if (hand == InteractionHand.OFF_HAND && !food || isOwned() && !isOwner(player)) {
            return InteractionResult.PASS;
        }
        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        ServerPlayer server = (ServerPlayer) player;
        if (food && (!isOwned() || getHealth() < getMaxHealth())) {
            if (tickCount >= nextFeed) {
                feed(server, stack);
            }
        } else if (!isOwned()) {
            player.displayClientMessage(Component.translatable("message.minesla.mount.wary", kind.text("food")), true);
        } else if (!isVehicle() && !player.isSecondaryUseActive()) {
            player.startRiding(this);
        }
        return InteractionResult.CONSUME;
    }

    private void feed(ServerPlayer player, ItemStack stack) {
        nextFeed = tickCount + FEED_TICKS;
        stack.consume(1, player);
        playSound(SoundEvents.HORSE_EAT, 0.8F, kind.pitch);
        ServerLevel level = player.serverLevel();
        if (isOwned()) {
            heal(getMaxHealth() * 0.2F);
            level.sendParticles(ParticleTypes.HEART, getX(), getY(1), getZ(), 3, 0.4, 0.2, 0.4, 0);
            return;
        }
        trust = Math.min(FULL_TRUST, trust + 18 + random.nextInt(10));
        setPersistenceRequired();
        getNavigation().stop();
        if (trust >= FULL_TRUST && Stables.tame(player, this)) {
            level.sendParticles(ParticleTypes.HEART, getX(), getY(1), getZ(), 14, 0.7, 0.4, 0.7, 0);
            level.playSound(null, blockPosition(), SoundEvents.PLAYER_LEVELUP, getSoundSource(), 0.7F, 1.4F);
        } else if (trust < FULL_TRUST) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY(1), getZ(), 6, 0.5, 0.3, 0.5, 0);
            player.displayClientMessage(Component.translatable("message.minesla.mount.trust", trust), true);
        }
    }

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        return isOwned() && getFirstPassenger() instanceof Player player && isOwner(player) ? player : null;
    }

    private @Nullable Player rider() {
        return getControllingPassenger() instanceof Player player ? player : null;
    }

    /** O espaço de quem está montado. */
    AABB riderBox() {
        return AABB.ofSize(position().add(0, kind.seat + 0.35, 0), 0.6, 1.7, 0.6);
    }

    /** A vida dela aparece no painel do mod, e a fome do jogador continua à vista. */
    @Override
    public boolean showVehicleHealth() {
        return false;
    }

    @Override
    public boolean canSprint() {
        return true;
    }

    @Override
    public boolean canBeRiddenUnderFluidType(net.neoforged.neoforge.fluids.FluidType type, Entity rider) {
        return true;
    }

    /** Um portal leva só o jogador: a montaria volta ao estábulo e pode ser chamada do outro lado. */
    @Override
    public void setAsInsidePortal(Portal portal, BlockPos pos) {
        if (!isOwned()) {
            super.setAsInsidePortal(portal, pos);
        } else if (!level().isClientSide && getOwner() instanceof ServerPlayer owner && Stables.out(owner.getUUID()) == this) {
            Vec3 at = position();
            Stables.store(owner);
            owner.teleportTo(at.x, at.y, at.z);
        }
    }

    // Andar

    @Override
    protected void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        setRot(rider.getYRot(), rider.getXRot() * 0.4F);
        yRotO = yBodyRot = yHeadRot = getYRot();
        if (!isControlledByLocalInstance() || kind.flies()) {
            return;
        }
        Vec3 motion = getDeltaMovement();
        if (isInWater() && getFluidHeight(FluidTags.WATER) > 0.5) {
            // Boia sozinha, para atravessar rios e mares sem descer.
            setDeltaMovement(motion.x, Math.max(motion.y, Math.min(0.16, motion.y + 0.09)), motion.z);
        } else if (kind == MountKind.MAGMA_SALAMANDER && getFluidHeight(FluidTags.LAVA) > 0) {
            setDeltaMovement(motion.x, 0.2, motion.z);
        } else if (onGround() && (jumpHeld || canHop(rider))) {
            jumpFromGround();
        } else if (kind.glides() && !onGround()) {
            if (jumpHeld && airTicks >= 10 && airTicks % 10 == 0 && breath() > 0.05F) {
                setDeltaMovement(motion.x, 0.62, motion.z);
                playSound(SoundEvents.ENDER_DRAGON_FLAP, 0.35F, 1.5F);
            } else if (motion.y < -0.14 && rider.getXRot() < 40) {
                setDeltaMovement(motion.x, -0.14, motion.z);
            }
        }
    }

    /** Um muro de 2 blocos no caminho: ela salta sozinha, para a viagem não parar a cada barranco. */
    private boolean canHop(Player rider) {
        if (!horizontalCollision || rider.zza <= 0) {
            return false;
        }
        Vec3 ahead = Vec3.directionFromRotation(0, getYRot()).scale(0.6);
        return level().noCollision(this, getBoundingBox().move(0, 2.02, 0)) && level().noCollision(this, getBoundingBox().move(ahead.x, 2.02, ahead.z));
    }

    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 input) {
        float forward = rider.zza;
        return new Vec3(rider.xxa * 0.5F, 0, forward < 0 ? forward * 0.4F : forward);
    }

    @Override
    protected float getRiddenSpeed(Player rider) {
        return (float) getAttributeValue(Attributes.MOVEMENT_SPEED) * (rider.isSprinting() ? 1 : TROT);
    }

    /** No ar o jogo cortaria a velocidade pela metade, e cada morro seria uma freada. */
    @Override
    protected float getFlyingSpeed() {
        return isVehicle() ? getSpeed() * 0.19F : super.getFlyingSpeed();
    }

    @Override
    public void travel(Vec3 input) {
        Player rider = rider();
        if (!kind.flies() || rider == null || !isControlledByLocalInstance()) {
            super.travel(input);
            return;
        }
        // Mirando perto do horizonte, a altura não muda.
        float pitch = rider.getXRot();
        float steer = Math.abs(pitch) < 15 ? 0 : (pitch - Math.signum(pitch) * 15) * 1.2F;
        Vec3 push = Vec3.directionFromRotation(steer, getYRot()).scale(input.z).add(Vec3.directionFromRotation(0, getYRot() - 90).scale(input.x));
        double acceleration = getSpeed() * BLOCKS_PER_SECOND / 20 * 0.09 / 0.91;
        Vec3 motion = getDeltaMovement().add(push.scale(acceleration));
        boolean tired = breath() <= 0;
        if (tired) {
            motion = new Vec3(motion.x, Math.min(motion.y, 0) - 0.03, motion.z);
        } else if (jumpHeld) {
            motion = motion.add(0, 0.05, 0);
        }
        setDeltaMovement(motion);
        move(MoverType.SELF, motion);
        setDeltaMovement(getDeltaMovement().scale(0.91));
        calculateEntityAnimation(true);
    }

    @Override
    public boolean isNoGravity() {
        return kind != null && kind.flies() && isVehicle() || super.isNoGravity();
    }

    @Override
    public boolean canStandOnFluid(FluidState fluid) {
        return switch (kind) {
            case SNOW_WOLF, VOID_RAY -> fluid.is(FluidTags.WATER);
            case MAGMA_SALAMANDER -> fluid.is(FluidTags.LAVA);
            default -> false;
        };
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return !kind.hasBreath() && super.causeFallDamage(distance, multiplier * 0.5F, source);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (!kind.flies()) {
            super.playStepSound(pos, state);
        }
    }

    /** O jogo toca um passo a cada bloco; a 20 blocos por segundo isso viraria um chiado. */
    @Override
    protected float nextStep() {
        return moveDist + 1.6F;
    }

    // Cada tick

    @Override
    public void tick() {
        super.tick();
        Vec3 now = position();
        Vec3 moved = before == null ? Vec3.ZERO : now.subtract(before);
        before = now;
        pace += ((float) moved.horizontalDistance() - pace) * 0.4F;
        climb = moved.y;
        airTicks = onGround() || isInWater() ? 0 : airTicks + 1;
        if (level() instanceof ServerLevel server && isOwned() && isAlive()) {
            tickOwned(server, moved);
        }
    }

    private void tickOwned(ServerLevel server, Vec3 moved) {
        ServerPlayer owner = server.getServer().getPlayerList().getPlayer(getOwnerUUID());
        if (owner == null || !Stables.adopt(owner, this)) {
            leave();
            return;
        }
        boolean ridden = owner.getVehicle() == this;
        if (!ridden && (owner.level() != server || distanceTo(owner) > LEASH)) {
            Stables.store(owner);
            return;
        }
        if (attack != null && !(ridden && attack.tick(owner, this))) {
            attack = null;
        }
        breathe(server);
        if (tickCount - lastHurt > CALM_TICKS && tickCount % 20 == 0) {
            heal(getMaxHealth() * 0.02F);
        }
        if (tickCount % SAVE_TICKS == 0) {
            Stables.save(owner, this);
        }
        setSpeedBase(ridden ? speedFor(owner) / BLOCKS_PER_SECOND : 0.25);
        if (ridden) {
            // Teleportes não contam como estrada.
            double distance = moved.horizontalDistance();
            walked += distance < 4 ? distance : 0;
            if (walked >= BLOCKS_PER_XP) {
                gainXp(owner, (int) (walked / BLOCKS_PER_XP));
                walked %= BLOCKS_PER_XP;
            }
            help(owner);
            if (distance > 0.35) {
                trample(owner, moved);
            }
        }
    }

    /** Blocos por segundo que a montaria faz agora com este cavaleiro. */
    double speedFor(ServerPlayer owner) {
        double onFoot = SpeedService.running(owner);
        double speed = Math.min(TOP_SPEED, Math.max(kind.speed(steedLevel()), onFoot * FASTER_THAN_FEET));
        if (SpeedService.isNearBoss(owner)) {
            speed = Math.min(speed, NEAR_BOSS);
        }
        return speed * Mth.lerp(SpeedService.landReady(owner), WAITING_FOR_LAND, 1);
    }

    private void setSpeedBase(double value) {
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (Math.abs(speed.getBaseValue() - value) > 0.002) {
            speed.setBaseValue(value);
        }
    }

    private void breathe(ServerLevel server) {
        if (!kind.hasBreath()) {
            return;
        }
        float breath = entityData.get(BREATH);
        if (onGround() || isInWater()) {
            breath += BREATH_BACK;
        } else if (kind.flies()) {
            // O End é a casa dela.
            breath += server.dimension() == Level.END ? BREATH_BACK : -FULL_BREATH / (FLIGHT_TICKS * (1 + (steedLevel() - 1F) / (Steed.MAX_LEVEL - 1)));
        } else if (climb > 0.05) {
            breath -= FLAP_COST / (1 + (steedLevel() - 1F) / (Steed.MAX_LEVEL - 1));
        }
        entityData.set(BREATH, Mth.clamp(breath, 0, FULL_BREATH));
    }

    /** O talento que ajuda quem monta. */
    private void help(ServerPlayer owner) {
        if (tickCount % 40 == 0) {
            if (kind == MountKind.MOON_STAG) {
                owner.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 280, 0, true, false, true));
            } else if (kind == MountKind.MAGMA_SALAMANDER) {
                owner.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 80, 0, true, false, true));
                owner.clearFire();
            }
        }
    }

    // Lutar

    /** Correndo, ela passa por cima de quem está atacando o dono. Moradores e bichos mansos ficam de fora. */
    private void trample(ServerPlayer owner, Vec3 moved) {
        AABB ahead = getBoundingBox().inflate(0.4, 0, 0.4).expandTowards(moved.multiply(1, 0, 1));
        for (LivingEntity target : MountAttacks.hostile(owner, ahead)) {
            if (trampled.getOrDefault(target.getId(), -100) < tickCount - 20) {
                trampled.put(target.getId(), tickCount);
                MountAttacks.strike(owner, this, target, 0.4F, 0.8, 0.3);
            }
        }
        if (tickCount % 200 == 0) {
            trampled.values().removeIf(at -> at < tickCount - 20);
        }
    }

    /** A tecla de golpe. */
    public void attack(ServerPlayer owner) {
        if (attack == null && cooldown() == 0 && owner.getVehicle() == this && isOwner(owner)) {
            attack = new MountAttacks();
            entityData.set(READY_AT, level().getGameTime() + cooldownTicks());
            triggerAnim("main", "attack");
            playSound(kind.voice, 1, kind.pitch * 0.9F);
        }
    }

    public int cooldownTicks() {
        return Mth.ceil(Mth.lerp((steedLevel() - 1F) / (Steed.MAX_LEVEL - 1), 130, 80));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isOwned() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            Entity attacker = source.getEntity();
            boolean friendly = attacker instanceof Player player && (isOwner(player) || getOwner() instanceof Player owner && !player.canHarmPlayer(owner));
            if (friendly || source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.CRAMMING)) {
                return false;
            }
        }
        if (kind == MountKind.STORM_GRIFFIN && source.is(DamageTypeTags.IS_LIGHTNING)) {
            return false;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt) {
            lastHurt = tickCount;
        }
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        if (isOwned() && level() instanceof ServerLevel server && server.getServer().getPlayerList().getPlayer(getOwnerUUID()) instanceof ServerPlayer owner
                && steed != null) {
            Stables.faint(owner, this);
            return;
        }
        super.die(source);
    }

    @Override
    public boolean canFreeze() {
        return kind != MountKind.SNOW_WOLF && super.canFreeze();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isVehicle() ? null : kind.voice;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return kind.pain;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return kind.pain;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * kind.pitch;
    }

    // Animação

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 4, state -> {
            String name = movement();
            state.setControllerSpeed(switch (name) {
                case "walk" -> Mth.clamp(pace / 0.16F, 0.6F, 1.7F);
                case "run" -> Mth.clamp(pace / 0.75F, 0.75F, 1.5F);
                default -> 1;
            });
            RawAnimation animation = RawAnimation.begin();
            return state.setAndContinue(name.equals("death") ? animation.thenPlayAndHold(name) : animation.thenLoop(name));
        }).triggerableAnim("attack", RawAnimation.begin().thenPlay("attack")));
    }

    private String movement() {
        if (isDeadOrDying()) {
            return "death";
        }
        if (kind.flies()) {
            return climb > 0.12 ? "jump" : climb < -0.12 ? "glide" : pace > 0.28F ? "run" : pace > 0.03F ? "walk" : "idle";
        }
        if (airTicks > 3) {
            return kind.glides() && climb <= 0.05 ? "glide" : "jump";
        }
        return pace > 0.28F ? "run" : pace > 0.03F ? "walk" : "idle";
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
