package dev.minesla.rpg.boss;

import dev.minesla.rpg.combat.skill.SkillCast;
import dev.minesla.rpg.combat.skill.TerrainBreaker;
import dev.minesla.rpg.dungeon.AltarBlockEntity;
import dev.minesla.rpg.dungeon.quest.QuestDungeons;
import dev.minesla.rpg.entity.BossShot;
import dev.minesla.rpg.entity.Hazard;
import dev.minesla.rpg.magic.MagicService;
import dev.minesla.rpg.network.ArcPayload;
import dev.minesla.rpg.network.ImpactPayload;
import dev.minesla.rpg.registry.ModEffects;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Base dos bosses: barra de vida, dois estágios, escolha de golpes e ajuste à força dos jogadores. */
public class BossEntity extends Monster implements GeoEntity, Foes.Striker {
    private static final EntityDataAccessor<Integer> PHASE =
            SynchedEntityData.defineId(BossEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> INTRO =
            SynchedEntityData.defineId(BossEntity.class, EntityDataSerializers.BOOLEAN);

    public static final int INTRO_TICKS = 60;
    private static final int ROAR_TICKS = 40;
    private static final int DEATH_TICKS = 50;
    private static final double SIGHT = 48;
    private static final int ADRIFT_TICKS = 2 * 60 * 20;
    /** Quanto do dano o Arquimago segura. Os outros recebem tudo, em qualquer nível do jogador. */
    private static final float ARCHMAGE_CUT = 0.2F;
    /** O dano cresce mais depressa que o nível, porque a Defesa, a armadura e a vida do jogador se multiplicam entre si. */
    private static final float DAMAGE_AT_MAX_LEVEL = 25;
    private static final double DAMAGE_CURVE = 1.5;
    private static final float TOUGHNESS_PER_EXTRA_PLAYER = 0.5F;

    private final BossKind kind;
    private final ServerBossEvent bar;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Map<Move, Integer> readyAt = new HashMap<>();

    private @Nullable BlockPos altar;
    private @Nullable AABB arena;
    private @Nullable Vec3 home;
    private @Nullable Move move;
    private @Nullable Move lastMove;
    private int moveAge;
    private int pause = 20;
    private int intro = INTRO_TICKS;
    private int roar;
    private int stuck;
    private int rage;
    /** Há quantos ticks o boss da pesca está sem ninguém para lutar. */
    private int adrift;

    public BossEntity(EntityType<? extends BossEntity> type, Level level, BossKind kind) {
        super(type, level);
        this.kind = kind;
        this.bar = new ServerBossEvent(getDisplayName(), kind.bar, BossEvent.BossBarOverlay.NOTCHED_10);
        bar.setDarkenScreen(true);
        xpReward = 250;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes(BossKind kind) {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, kind.health).add(Attributes.ATTACK_DAMAGE, kind.damage)
                .add(Attributes.MOVEMENT_SPEED, kind.speed).add(Attributes.ARMOR, 6).add(Attributes.FOLLOW_RANGE, SIGHT)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.STEP_HEIGHT, 1.6);
    }

    public BossKind kind() {
        return kind;
    }

    /** 1 ou 2. */
    public int phase() {
        return entityData.get(PHASE);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PHASE, 1);
        builder.define(INTRO, true);
    }

    /** Prende a luta à sala do altar. */
    public void bindTo(BlockPos altar, AABB arena) {
        this.altar = altar;
        this.arena = arena;
    }

    public boolean inArena(Vec3 point) {
        return arena == null || arena.inflate(0.5).contains(point);
    }

    /** Traz o ponto para dentro da sala, com uma folga da parede. */
    Vec3 clamp(Vec3 point, double margin) {
        return arena == null ? point : new Vec3(Mth.clamp(point.x, arena.minX + margin, arena.maxX - margin),
                Mth.clamp(point.y, arena.minY, arena.maxY - 1), Mth.clamp(point.z, arena.minZ + margin, arena.maxZ - margin));
    }

    /** Centro da luta, no nível do chão. Fora de uma sala, é o alvo ou o lugar em que o boss apareceu. */
    Vec3 center() {
        if (arena == null) {
            if (home == null) {
                home = ground(position());
            }
            return getTarget() == null ? home : ground(getTarget().position());
        }
        return new Vec3(arena.getCenter().x, arena.minY, arena.getCenter().z);
    }

    /** Jogadores que estão participando da luta. */
    public List<ServerPlayer> fighters() {
        return ((ServerLevel) level()).getPlayers(player -> player.isAlive() && player.canBeSeenAsEnemy()
                && (arena == null ? player.distanceTo(this) < SIGHT : inArena(player.position())));
    }

    // Luta

    @Override
    protected void customServerAiStep() {
        bar.setProgress(getHealth() / getMaxHealth());
        if (intro > 0) {
            if (--intro == 0) {
                entityData.set(INTRO, false);
            }
            idle(null);
            return;
        }
        LivingEntity target = pickTarget();
        setTarget(target);
        adrift = target == null ? adrift + 1 : 0;
        if (kind.isMarine() && adrift > ADRIFT_TICKS) {
            sink();
            return;
        }
        if (rage > 0) {
            rage--;
            particles(ParticleTypes.FLAME, position().add(0, getBbHeight() * 0.6, 0), 2, 0.6, 0.02);
        }
        if (roar > 0) {
            if (--roar == ROAR_TICKS - 14) {
                impact(position(), 1.4F, 9);
                sound(SoundEvents.ENDER_DRAGON_GROWL, 2.0F, 0.7F);
                for (LivingEntity near : Foes.in(this, getBoundingBox().inflate(7))) {
                    SkillCast.pushAway(position(), near, 1.2, 0.4);
                }
            }
            idle(target);
            return;
        }
        if (phase() == 1 && getHealth() <= getMaxHealth() / 2) {
            entityData.set(PHASE, 2);
            cancelMove();
            roar = ROAR_TICKS;
            play("roar");
            return;
        }
        if (target == null) {
            cancelMove();
            if (altar == null && tickCount % 20 == 0) {
                heal(getMaxHealth() * 0.02F);
            }
            idle(null);
            return;
        }
        Move current = move;
        if (current != null) {
            if (moveAge < current.lock()) {
                turnTo(target.position(), 14);
            }
            during(target, current, moveAge);
            // O golpe pode ter acertado um parry, que o cancela no meio deste mesmo tick.
            if (move == current) {
                current.action().tick(this, target, moveAge);
            }
            if (move == current && ++moveAge >= current.length()) {
                move = null;
                pause = (phase() == 2 ? 10 : 20) + random.nextInt(10) - (rage > 0 ? 6 : 0);
            }
            return;
        }
        approach(target);
        if (--pause <= 0) {
            choose(target);
        }
    }

    private @Nullable LivingEntity pickTarget() {
        if (getTarget() instanceof ServerPlayer current && current.isAlive() && fighters().contains(current) && tickCount % 160 != 0) {
            return current;
        }
        return fighters().stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    private void choose(LivingEntity target) {
        double distance = distanceTo(target) - getBbWidth() / 2;
        List<Move> options = new ArrayList<>();
        for (Move option : moves()) {
            if (phase() >= option.phase() && distance >= option.min() && distance <= option.max()
                    && readyAt.getOrDefault(option, 0) <= tickCount && option != lastMove) {
                options.add(option);
            }
        }
        if (options.isEmpty()) {
            // Só resta repetir ou esperar o alvo chegar mais perto.
            lastMove = null;
            pause = 5;
            return;
        }
        begin(options.get(random.nextInt(options.size())));
    }

    protected List<Move> moves() {
        return BossMoves.of(kind);
    }

    /** Começa um golpe. Público para os testes e para as cenas de demonstração. */
    public void begin(Move chosen) {
        move = chosen;
        lastMove = chosen;
        moveAge = 0;
        readyAt.put(chosen, tickCount + chosen.length() + chosen.cooldown());
        play(chosen.animation());
    }

    private void cancelMove() {
        move = null;
        noPhysics = isFlying();
    }

    void enrage(int ticks) {
        rage = ticks;
    }

    // Movimento

    protected boolean isFlying() {
        return false;
    }

    /** Parado, olhando para o alvo se houver um. */
    protected void idle(@Nullable LivingEntity target) {
        if (target != null) {
            turnTo(target.position(), 10);
        }
    }

    /** Vai até o alvo entre um golpe e outro. */
    protected void approach(LivingEntity target) {
        turnTo(target.position(), 12);
        double distance = distanceTo(target) - getBbWidth() / 2;
        double wanted = switch (kind) {
            case CORRUPTED_ARCHMAGE -> 9;
            case ABYSSAL_PRIEST -> 6;
            default -> 2.6;
        };
        if (distance > wanted) {
            Vec3 before = new Vec3(xo, yo, zo);
            getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), phase() == 2 || rage > 0 ? 1.25 : 1);
            stuck = position().distanceToSqr(before) < 0.0025 ? stuck + 1 : Math.max(0, stuck - 2);
            // Preso em um pilar ou com o alvo fora de alcance: aparece ao lado dele.
            if (stuck > 40) {
                stuck = 0;
                Vec3 away = position().subtract(target.position()).multiply(1, 0, 1).normalize().scale(3 + getBbWidth() / 2);
                blink(target.position().add(away));
            }
        }
    }

    /** Chamado a cada tick de um golpe, antes da ação dele. */
    protected void during(LivingEntity target, Move move, int age) {}

    public void turnTo(Vec3 point, float speed) {
        float wanted = (float) Math.toDegrees(Mth.atan2(point.z - getZ(), point.x - getX())) - 90;
        float yaw = Mth.approachDegrees(getYRot(), wanted, speed);
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    /** Some e reaparece no ponto, se couber lá. */
    boolean blink(Vec3 point) {
        Vec3 to = clamp(point, 1 + getBbWidth() / 2);
        for (int up = 0; up <= 3; up++) {
            AABB body = getBoundingBox().move(to.add(0, up, 0).subtract(position()));
            if (level().noCollision(this, body)) {
                particles(ParticleTypes.REVERSE_PORTAL, position().add(0, getBbHeight() / 2, 0), 60, 0.8, 0.1);
                teleportTo(to.x, to.y + up, to.z);
                particles(ParticleTypes.REVERSE_PORTAL, position().add(0, getBbHeight() / 2, 0), 60, 0.8, 0.1);
                sound(SoundEvents.ENDERMAN_TELEPORT, 1.2F, 0.6F);
                return true;
            }
        }
        return false;
    }

    /** Salto em arco que chega ao ponto em {@code ticks}. */
    void leap(Vec3 point, int ticks) {
        Vec3 way = clamp(point, 1 + getBbWidth() / 2).subtract(position());
        setDeltaMovement(way.x / ticks * 1.15, getGravity() * ticks / 2 + way.y / ticks, way.z / ticks * 1.15);
        hasImpulse = true;
    }

    Vec3 forward() {
        return Vec3.directionFromRotation(0, getYRot());
    }

    /** Ponto no chão em frente ao boss. */
    Vec3 ahead(double distance) {
        return ground(position().add(forward().scale(distance)));
    }

    public Vec3 ground(Vec3 point) {
        if (kind.isMarine()) {
            Vec3 surface = surface(point);
            if (surface != null) {
                return surface;
            }
        }
        BlockPos below = TerrainBreaker.groundBelow(level(), point);
        return below == null ? point : new Vec3(point.x, below.getY() + 1, point.z);
    }

    // Na água

    /** O alto da água ou da lava perto daquele ponto, ou {@code null} se o chão vem antes. */
    private @Nullable Vec3 surface(Vec3 point) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(point.x, point.y + 3, point.z).mutable();
        for (int i = 0; i < 10; i++, pos.move(0, -1, 0)) {
            if (!level().getFluidState(pos).isEmpty()) {
                return level().getFluidState(pos.above()).isEmpty() ? new Vec3(point.x, pos.getY() + 0.5, point.z) : null;
            }
            if (!level().getBlockState(pos).getCollisionShape(level(), pos).isEmpty()) {
                return null;
            }
        }
        return null;
    }

    @Override
    public boolean canStandOnFluid(FluidState fluid) {
        return kind.isMarine() || super.canStandOnFluid(fluid);
    }

    @Override
    public void tick() {
        super.tick();
        // Como o lavagante do jogo: quem afunda sobe até ficar em pé na superfície.
        if (kind.isMarine() && (isInWater() || isInLava()) && !isDeadOrDying()) {
            boolean onTop = CollisionContext.of(this).isAbove(LiquidBlock.STABLE_SHAPE, blockPosition(), true)
                    && level().getFluidState(blockPosition().above()).isEmpty();
            if (onTop) {
                setOnGround(true);
            } else {
                setDeltaMovement(getDeltaMovement().multiply(0.8, 0.5, 0.8).add(0, 0.08, 0));
            }
        }
    }

    /** Ninguém ficou para lutar: ele volta para o fundo. */
    private void sink() {
        particles(ParticleTypes.SPLASH, position().add(0, 1, 0), 200, 1.4, 0.3);
        sound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2, 0.5F);
        for (ServerPlayer player : ((ServerLevel) level()).getPlayers(player -> player.distanceTo(this) < 128)) {
            player.displayClientMessage(Component.translatable("message.minesla.admiral.gone", getDisplayName()), true);
        }
        discard();
    }

    // Golpes

    public float power() {
        return (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * (rage > 0 ? 1.3F : 1);
    }

    /** Fere quem está no arco à frente e desenha o rastro da arma. */
    boolean sweep(double range, double degrees, float strength, double push) {
        boolean any = false;
        double limit = Math.cos(Math.toRadians(degrees / 2));
        double reach = range + getBbWidth() / 2;
        for (LivingEntity target : Foes.in(this, getBoundingBox().inflate(reach, 2, reach))) {
            Vec3 way = target.position().subtract(position()).multiply(1, 0, 1);
            if (way.length() - target.getBbWidth() / 2 <= reach && (way.length() < 1 || way.normalize().dot(forward()) >= limit)
                    && strike(this, target, power() * strength)) {
                SkillCast.pushAway(position(), target, push, 0.25);
                any = true;
            }
        }
        return any;
    }

    /** Fere em volta de um ponto do chão. */
    void slam(Vec3 at, double radius, float strength, double up) {
        for (LivingEntity target : Foes.in(this, AABB.ofSize(at, radius * 2, 5, radius * 2))) {
            if (target.position().subtract(at).horizontalDistance() <= radius + target.getBbWidth() / 2
                    && strike(this, target, power() * strength)) {
                SkillCast.pushAway(at, target, 0.6, up);
            }
        }
    }

    /** @param level de 0 a 1, como em {@link Foes#levelOf} */
    public static float damageScale(float level) {
        return 1 + DAMAGE_AT_MAX_LEVEL * (float) Math.pow(level, DAMAGE_CURVE);
    }

    /** Aplica o dano ajustado ao nível do alvo. */
    @Override
    public boolean strike(Entity direct, LivingEntity target, float amount) {
        if (!inArena(target.position())) {
            return false;
        }
        float scaled = target instanceof Player player ? amount * damageScale(Foes.levelOf(player)) : amount;
        DamageSource source = direct == this ? damageSources().mobAttack(this)
                : new DamageSource(registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                        .getHolderOrThrow(MagicService.SPELL_DAMAGE), direct, this);
        return target.hurt(source, scaled);
    }

    void hazard(Hazard.Kind kind, Vec3 at, int delay, float strength) {
        if (inArena(at)) {
            Hazard.spawn(this, kind, ground(at), delay, power() * strength);
        }
    }

    BossShot shoot(BossShot.Kind kind, Vec3 from, Vec3 to, double speed, float strength) {
        return BossShot.shoot(this, kind, from, to.subtract(from), speed, power() * strength);
    }

    /** Perto da mão, à frente do peito. */
    Vec3 hand(double side) {
        return position().add(0, getBbHeight() * 0.7, 0).add(forward().scale(getBbWidth() / 2 + 0.6))
                .add(forward().yRot((float) Math.PI / 2).scale(-side));
    }

    // Efeitos

    public void play(String animation) {
        triggerAnim("main", animation);
    }

    void trail(float tilt, float from, float sweep, float inner, float outer) {
        PacketDistributor.sendToPlayersTrackingEntity(this, new ArcPayload(getId(), tilt, from, sweep, inner, outer, kind.color));
        sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.6F, 0.55F);
    }

    void impact(Vec3 at, float shake, float radius) {
        PacketDistributor.sendToPlayersTrackingEntity(this, new ImpactPayload(at, shake, radius, kind.color));
    }

    /** Pancada no chão: tremor, poeira e som. */
    void thump(Vec3 at, float shake, float radius) {
        impact(at, shake, radius);
        particles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.add(0, 0.2, 0), 20, radius * 0.3, 0.05);
        level().playSound(null, at.x, at.y, at.z, SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.HOSTILE, 2.0F, 0.6F);
    }

    void particles(ParticleOptions particle, Vec3 at, int count, double spread, double speed) {
        ((ServerLevel) level()).sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.HOSTILE, volume, pitch);
    }

    // Vida

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (intro > 0 || roar > 0 || source.getEntity() == this || source.is(DamageTypeTags.IS_FALL)
                || source.is(DamageTypeTags.IS_DROWNING) || source.getEntity() == null && altar != null && !source.is(DamageTypes.MAGIC)
                || source.getEntity() != null && !inArena(source.getEntity().position())) {
            return false;
        }
        float cut = kind == BossKind.CORRUPTED_ARCHMAGE ? ARCHMAGE_CUT : 0;
        return super.hurt(source, amount * (1 - cut) / toughness(fighters().size()));
    }

    /** Por quanto o dano recebido é dividido quando há mais de um jogador na luta. O nível deles não conta. */
    public static float toughness(int fighters) {
        return 1 + TOUGHNESS_PER_EXTRA_PLAYER * Math.max(0, fighters - 1);
    }

    @Override
    public boolean addEffect(MobEffectInstance effect, @Nullable Entity source) {
        boolean added = super.addEffect(effect, source);
        if (added && effect.is(ModEffects.STUNNED) && !level().isClientSide) {
            // Um parry interrompe o golpe.
            cancelMove();
            pause = 15;
            stopTriggeredAnim("main", null);
        }
        return added;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            stopTriggeredAnim("main", null);
            sound(SoundEvents.WITHER_DEATH, 1.2F, 0.8F);
            if (altar != null && level.getBlockEntity(altar) instanceof AltarBlockEntity block) {
                block.bossDefeated();
            }
        }
    }

    /** Nas dungeons de missão nada cai no chão: o saque aparece na tela depois da fuga. */
    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
        if (altar == null || !kind.isQuest() || !QuestDungeons.victory(level, this, altar, source)) {
            super.dropAllDeathLoot(level, source);
        }
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (level().isClientSide) {
            return;
        }
        particles(ParticleTypes.SOUL_FIRE_FLAME, position().add(0, getBbHeight() / 2, 0), 6, 0.8, 0.05);
        if (deathTime >= DEATH_TICKS) {
            impact(position(), 1.2F, 8);
            particles(ParticleTypes.EXPLOSION_EMITTER, position().add(0, 1.5, 0), 1, 0, 0);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        bar.setName(getDisplayName());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Phase", phase());
        tag.putInt("Intro", intro);
        if (altar != null && arena != null) {
            tag.put("Altar", NbtUtils.writeBlockPos(altar));
            tag.putDouble("ArenaRadius", arena.getXsize() / 2);
            tag.putDouble("ArenaHeight", arena.getYsize());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Phase")) {
            entityData.set(PHASE, tag.getInt("Phase"));
            intro = tag.getInt("Intro");
            entityData.set(INTRO, intro > 0);
        }
        NbtUtils.readBlockPos(tag, "Altar").ifPresent(pos -> bindTo(pos,
                AltarBlockEntity.arena(pos, tag.getDouble("ArenaRadius"), tag.getDouble("ArenaHeight"))));
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    /** No Pacífico o boss continua lá: quem decide quando ele some é o altar. */
    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean force) {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return switch (kind) {
            case TOMB_KING -> SoundEvents.WITHER_SKELETON_HURT;
            case CORRUPTED_ARCHMAGE -> SoundEvents.ILLUSIONER_HURT;
            case MAGMA_COLOSSUS -> SoundEvents.IRON_GOLEM_HURT;
            case ASH_PRIESTESS -> SoundEvents.BLAZE_HURT;
            case VOID_GUARDIAN -> SoundEvents.WARDEN_HURT;
            case ASTRAL_SERPENT -> SoundEvents.ENDER_DRAGON_HURT;
            case RUSTED_FOREMAN, IRON_GENERAL, ETERNAL_CLOCKMAKER -> SoundEvents.IRON_GOLEM_HURT;
            case GOBLIN_KING -> SoundEvents.PIGLIN_BRUTE_HURT;
            case FUNGAL_MATRON -> SoundEvents.WITCH_HURT;
            case HEADLESS_EXECUTIONER -> SoundEvents.ZOMBIE_VILLAGER_HURT;
            case FROST_KNIGHT -> SoundEvents.STRAY_HURT;
            case SILK_WEAVER -> SoundEvents.SPIDER_HURT;
            case ABYSSAL_PRIEST -> SoundEvents.ELDER_GUARDIAN_HURT_LAND;
            case THUNDER_HERALD -> SoundEvents.BREEZE_HURT;
            case CRIMSON_COUNT -> SoundEvents.EVOKER_HURT;
            case ECLIPSE_SERAPH -> SoundEvents.WARDEN_HURT;
            case DROWNED_ADMIRAL -> SoundEvents.DROWNED_HURT;
        };
    }

    // Animação

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<BossEntity> controller = new AnimationController<>(this, "main", 4, state -> {
            BossEntity boss = state.getAnimatable();
            if (boss.isDeadOrDying()) {
                return state.setAndContinue(boss.isFlying() ? RawAnimation.begin().thenLoop("idle")
                        : RawAnimation.begin().thenPlayAndHold("death"));
            }
            if (boss.isFlying()) {
                return state.setAndContinue(RawAnimation.begin().thenLoop("idle"));
            }
            if (boss.entityData.get(INTRO)) {
                return state.setAndContinue(RawAnimation.begin().thenPlay("spawn"));
            }
            String loop = boss.kind.floats() ? "float"
                    : boss.walkAnimation.speed() > 0.08F ? "walk" : "idle";
            return state.setAndContinue(RawAnimation.begin().thenLoop(loop));
        });
        for (Move option : moves()) {
            controller.triggerableAnim(option.animation(), RawAnimation.begin().thenPlay(option.animation()));
        }
        controller.triggerableAnim("roar", RawAnimation.begin().thenPlay("roar"));
        controllers.add(controller);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
