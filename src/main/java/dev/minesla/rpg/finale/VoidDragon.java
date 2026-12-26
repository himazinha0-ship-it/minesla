package dev.minesla.rpg.finale;

import dev.minesla.rpg.kingdom.adventure.Fighter;
import dev.minesla.rpg.boss.BossEntity;
import dev.minesla.rpg.boss.Foes;
import dev.minesla.rpg.combat.skill.SkillCast;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.finale.DragonBody.Bone;
import dev.minesla.rpg.magic.MagicService;
import dev.minesla.rpg.network.ImpactPayload;
import dev.minesla.rpg.registry.ModEffects;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * O Dragão do Vazio. Tem quatro etapas, uma a cada quarto da vida: no chão, no céu, com as fendas e, por fim, tudo ao mesmo tempo.
 * Os golpes ficam em {@link DragonAttacks} e o corpo, em {@link DragonBody}. A caixa principal cobre o tronco e as pernas.
 */
public final class VoidDragon extends Monster implements GeoEntity, Foes.Striker {
    public enum Mode { ASLEEP, GROUND, FLY, DOWN, DEAD }

    public static final float WIDTH = 9;
    public static final float HEIGHT = 12;
    public static final int COLOR = 0xB44CFF;
    private static final double HEALTH = 14_000;
    private static final double DAMAGE = 28;
    /** Altura de cruzeiro acima do chão da arena. */
    static final double CRUISE = 20;
    private static final int DOWN_TICKS = 180;
    /** Quanto a mais ele sofre caído no chão. */
    private static final float DOWN_WEAKNESS = 1.4F;
    private static final float SCORCHED_WEAKNESS = 1.25F;
    private static final double CLOSE = 17;
    public static final int DEATH_TICKS = 160;

    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(VoidDragon.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(VoidDragon.class, EntityDataSerializers.INT);
    /** Muda a cada golpe, para o cliente recomeçar a pose mesmo se o golpe for igual ao anterior. */
    private static final EntityDataAccessor<Integer> TURN = SynchedEntityData.defineId(VoidDragon.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(VoidDragon.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SCORCHED = SynchedEntityData.defineId(VoidDragon.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Vector3f> AIM = SynchedEntityData.defineId(VoidDragon.class, EntityDataSerializers.VECTOR3);

    /** Uma parte do corpo que recebe golpes e, em alguns ataques, também fere. */
    private static final class Limb extends PartEntity<VoidDragon> {
        private final EntityDimensions size;
        private final Bone bone;
        private final Vector3f at;

        /** @param z onde fica o meio da parte, no modelo */
        private Limb(VoidDragon parent, Bone bone, float width, float height, float x, float y, float z) {
            super(parent);
            this.bone = bone;
            this.at = new Vector3f(x, y, z);
            size = EntityDimensions.fixed(width, height);
            refreshDimensions();
        }

        @Override
        protected void defineSynchedData(SynchedEntityData.Builder builder) {}

        @Override
        protected void readAdditionalSaveData(CompoundTag tag) {}

        @Override
        protected void addAdditionalSaveData(CompoundTag tag) {}

        @Override
        public boolean isPickable() {
            return true;
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            return !isInvulnerableTo(source) && getParent().hurt(source, amount);
        }

        @Override
        public boolean is(Entity entity) {
            return this == entity || getParent() == entity;
        }

        @Override
        public EntityDimensions getDimensions(Pose pose) {
            return size;
        }

        @Override
        public boolean shouldBeSaved() {
            return false;
        }
    }

    private final Limb[] limbs;
    private final Limb head;
    private final List<Limb> tail;
    private final DragonBody body = new DragonBody();
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bar;
    private final Map<DragonMove, Integer> readyAt = new EnumMap<>(DragonMove.class);
    private final DragonAttacks attacks = new DragonAttacks(this);

    private @Nullable LastBattle battle;
    private Vec3 center = Vec3.ZERO;
    private double radius = 64;
    private static final float AGAINST_ALLIES = 3.5F;
    /** Depois deste nível (de 0 a 1, como em {@link Foes#levelOf}) ele resiste mais que os outros bosses, senão quem tem tudo no máximo o venceria em menos de um minuto. */
    private static final float LATE_LEVEL = 0.6F;
    private static final float LATE_TOUGHNESS = 4;
    private static final float LATE_DAMAGE = 1.6F;

    private int lastCry;
    private int moveAge;
    private int pause = 30;
    private DragonMove last = DragonMove.NONE;
    /** Ticks no modo atual. */
    private int modeAge;
    private int scorch;
    private float bank;
    /** Nas cenas, ele só voa até este ponto e não sofre nem causa dano. */
    private @Nullable Vec3 staged;
    private double stagedPace;

    public VoidDragon(EntityType<? extends VoidDragon> type, Level level) {
        super(type, level);
        head = new Limb(this, Bone.HEAD, 4.4F, 4, 0, 38, -95);
        Limb[] rest = {
                new Limb(this, Bone.NECK2, 4.2F, 4.2F, 0, 36, -38), new Limb(this, Bone.NECK4, 3.8F, 3.8F, 0, 37, -62),
                new Limb(this, Bone.BODY, 7.5F, 7, 0, 23, -22), new Limb(this, Bone.BODY, 7, 6, 0, 25, 24),
                new Limb(this, Bone.RIGHT_WING, 6, 4, -30, 42, 2), new Limb(this, Bone.LEFT_WING, 6, 4, 30, 42, 2),
                new Limb(this, Bone.RIGHT_TIP, 7, 4, -72, 42, 2), new Limb(this, Bone.LEFT_TIP, 7, 4, 72, 42, 2),
                new Limb(this, Bone.TAIL2, 4, 4, 0, 34, 44), new Limb(this, Bone.TAIL4, 3.4F, 3.4F, 0, 35, 68),
                new Limb(this, Bone.TAIL6, 3, 3, 0, 36, 92), new Limb(this, Bone.TAIL8, 4, 2.6F, 0, 37, 122)};
        limbs = new Limb[rest.length + 1];
        limbs[0] = head;
        System.arraycopy(rest, 0, limbs, 1, rest.length);
        tail = List.of(rest[8], rest[9], rest[10], rest[11]);
        // As partes precisam dos números seguintes ao do corpo para o cliente saber quem é quem.
        setId(ENTITY_COUNTER.getAndAdd(limbs.length + 1) + 1);
        bar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_20);
        bar.setDarkenScreen(true);
        noPhysics = true;
        setNoGravity(true);
        xpReward = 2000;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, HEALTH).add(Attributes.ATTACK_DAMAGE, DAMAGE).add(Attributes.ARMOR, 8)
                .add(Attributes.FOLLOW_RANGE, 128).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    /** Põe o dragão na arena, dormindo no meio dela. */
    static VoidDragon enter(ServerLevel level, @Nullable LastBattle battle, Vec3 center, double radius) {
        VoidDragon dragon = ModEntities.VOID_DRAGON.get().create(level);
        dragon.battle = battle;
        dragon.center = center;
        dragon.radius = radius;
        dragon.setMode(Mode.ASLEEP);
        dragon.moveTo(center.x, center.y, center.z, 0, 0);
        dragon.setAim(center.add(0, 2, 40));
        level.addFreshEntity(dragon);
        return dragon;
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        if (limbs != null) {
            for (int i = 0; i < limbs.length; i++) {
                limbs[i].setId(id + i + 1);
            }
        }
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return limbs;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MODE, Mode.GROUND.ordinal()).define(MOVE, 0).define(TURN, 0).define(STAGE, 1).define(SCORCHED, false).define(AIM, new Vector3f());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (TURN.equals(key)) {
            moveAge = 0;
        }
    }

    // O que os outros perguntam

    public DragonBody body() {
        return body;
    }

    public Mode mode() {
        return Mode.values()[entityData.get(MODE)];
    }

    public DragonMove move() {
        return DragonMove.values()[entityData.get(MOVE)];
    }

    public int moveAge() {
        return moveAge;
    }

    /** De 1 a 4. */
    public int stage() {
        return entityData.get(STAGE);
    }

    /** As escamas estão em brasa e protegem menos. */
    public boolean isScorched() {
        return entityData.get(SCORCHED);
    }

    /** Para onde a cabeça olha e o sopro vai. */
    public Vec3 aim() {
        Vector3f aim = entityData.get(AIM);
        return new Vec3(aim.x, aim.y, aim.z);
    }

    void setAim(Vec3 point) {
        entityData.set(AIM, point.toVector3f());
    }

    boolean isRightClaw() {
        return (entityData.get(TURN) & 1) == 0;
    }

    /** Quanto ele se inclina na curva. */
    float bank() {
        return bank;
    }

    Vec3 center() {
        return center;
    }

    double radius() {
        return radius;
    }

    @Nullable LastBattle battle() {
        return battle;
    }

    public Vec3 mouth(float partialTick) {
        return body.point(this, Bone.HEAD, 0, 40, -108, partialTick);
    }

    AABB headBox() {
        return head.getBoundingBox();
    }

    List<AABB> tailBoxes() {
        return tail.stream().map(Entity::getBoundingBox).toList();
    }

    Vec3 forward() {
        return Vec3.directionFromRotation(0, getYRot());
    }

    int modeAge() {
        return modeAge;
    }

    void setMode(Mode mode) {
        entityData.set(MODE, mode.ordinal());
        modeAge = 0;
    }

    /** Jogadores que estão participando da luta. */
    public List<ServerPlayer> fighters() {
        return ((ServerLevel) level()).getPlayers(player -> player.isAlive() && player.canBeSeenAsEnemy()
                && player.position().subtract(center).horizontalDistance() < radius + 16);
    }

    // Vida de cada tick

    @Override
    public void tick() {
        super.tick();
        float turned = Mth.wrapDegrees(getYRot() - yRotO);
        bank += (Mth.clamp(turned * 7, -32, 32) - bank) * 0.12F;
        body.tick(this);
        for (Limb limb : limbs) {
            limb.xo = limb.getX();
            limb.yo = limb.getY();
            limb.zo = limb.getZ();
            Vec3 at = body.point(this, limb.bone, limb.at.x, limb.at.y, limb.at.z, 1);
            limb.setPos(limb.bone == Bone.BODY || limb == head ? at : at.subtract(0, limb.getBbHeight() * 0.1, 0));
        }
        if (level().isClientSide) {
            if (move() != DragonMove.NONE) {
                moveAge++;
            }
            DragonEffects.tick(this);
        }
    }

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance()) {
            move(MoverType.SELF, getDeltaMovement());
        }
    }

    @Override
    protected void customServerAiStep() {
        if (center == Vec3.ZERO) {
            // Chamado por comando, fora da arena.
            center = position();
            radius = 48;
        }
        bar.setProgress(getHealth() / getMaxHealth());
        bar.setVisible(mode() != Mode.ASLEEP);
        modeAge++;
        if (mode() == Mode.ASLEEP) {
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        if (staged != null) {
            perform();
            return;
        }
        if (scorch > 0 && --scorch == 0) {
            entityData.set(SCORCHED, false);
        }
        LivingEntity target = pickTarget();
        setTarget(target);
        int due = 4 - Mth.clamp((int) Math.ceil(getHealth() / getMaxHealth() * 4) - 1, 0, 3);
        if (due > stage() && mode() != Mode.DOWN) {
            entityData.set(STAGE, due);
            attacks.stop();
            begin(DragonMove.ROAR);
            if (battle != null) {
                battle.stageBegan(due);
            }
        }
        DragonMove current = move();
        if (mode() == Mode.DOWN) {
            settle();
            if (modeAge > DOWN_TICKS) {
                setMode(Mode.GROUND);
                begin(DragonMove.ROAR);
            }
            return;
        }
        if (current != DragonMove.NONE) {
            perform(target, current);
            return;
        }
        if (target == null) {
            // Ninguém ao alcance: volta para o meio da arena, senão um mergulho para fora dela o deixaria parado lá.
            if (mode() == Mode.FLY) {
                fly(center.add(0, CRUISE, 0), 0.75, 0.08, true);
            } else {
                settle();
            }
            return;
        }
        follow(target.getBoundingBox().getCenter(), 0.3F);
        if (mode() == Mode.FLY) {
            circle(target);
            // Sem o raio de Bastião, uma hora ele se cansa e pousa.
            if (modeAge > (stage() == 4 ? 340 : 620) && grounded(center)) {
                land();
                return;
            }
        } else {
            walk(target);
            if (stage() == 2 && modeAge > 260 || stage() == 4 && modeAge > 520) {
                begin(DragonMove.TAKEOFF);
                return;
            }
        }
        if (--pause <= 0) {
            choose(target);
        }
    }

    private @Nullable LivingEntity pickTarget() {
        List<ServerPlayer> fighters = fighters();
        if (getTarget() instanceof ServerPlayer current && fighters.contains(current) && tickCount % 200 != 0) {
            return current;
        }
        return fighters.stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    private void perform(@Nullable LivingEntity target, DragonMove current) {
        if (target == null && current.isAttack()) {
            finish();
            return;
        }
        attacks.tick(target, current, moveAge);
        // O golpe pode ter acertado um parry, que o cancela no meio deste mesmo tick.
        if (move() == current && ++moveAge >= current.length) {
            if (current == DragonMove.TAKEOFF) {
                setMode(Mode.FLY);
            } else if (current == DragonMove.FALL) {
                setMode(Mode.DOWN);
            }
            finish();
        }
    }

    private void finish() {
        attacks.stop();
        entityData.set(MOVE, DragonMove.NONE.ordinal());
        moveAge = 0;
        pause = (stage() == 4 ? 12 : 30 - stage() * 5) + random.nextInt(14);
    }

    private void choose(LivingEntity target) {
        double distance = target.position().subtract(position()).horizontalDistance();
        boolean air = mode() == Mode.FLY;
        List<DragonMove> options = new ArrayList<>();
        for (DragonMove option : DragonMove.values()) {
            if (option.isAttack() && option.stage <= stage() && (air ? option.inAir : option.onGround) && distance >= option.min && distance <= option.max
                    && readyAt.getOrDefault(option, 0) <= tickCount && option != last && attacks.canUse(option, target)) {
                options.add(option);
            }
        }
        if (options.isEmpty()) {
            last = DragonMove.NONE;
            pause = 6;
            return;
        }
        begin(options.contains(DragonMove.COLLAPSE) ? DragonMove.COLLAPSE : options.get(random.nextInt(options.size())));
    }

    /** Começa um golpe. Público para os testes e para as demonstrações. */
    public void begin(DragonMove chosen) {
        attacks.stop();
        last = chosen;
        moveAge = 0;
        readyAt.put(chosen, tickCount + chosen.length + chosen.cooldown);
        entityData.set(MOVE, chosen.ordinal());
        entityData.set(TURN, entityData.get(TURN) + 1);
    }

    // As cenas

    void wake() {
        if (mode() == Mode.ASLEEP) {
            setMode(Mode.GROUND);
            begin(DragonMove.ROAR);
        }
    }

    /** Espera naquele ponto, já de asas abertas, até a cena mandar. */
    void stage(Vec3 at) {
        setMode(Mode.FLY);
        moveTo(at.x, at.y, at.z, 180, 0);
        glide(at, 0);
    }

    void glide(Vec3 to, double pace) {
        staged = to;
        stagedPace = pace;
    }

    boolean isStaged() {
        return staged != null;
    }

    void landNow(Vec3 at) {
        setMode(Mode.GROUND);
        setDeltaMovement(Vec3.ZERO);
        moveTo(at.x, at.y, at.z, 180, 0);
        staged = at;
        stagedPace = 0;
        impact(at, 1.8F, 24);
    }

    void release() {
        staged = null;
        setDeltaMovement(Vec3.ZERO);
        modeAge = 0;
    }

    private void perform() {
        spin(180);
        setAim(center.subtract(0, -3, 40));
        if (mode() == Mode.FLY) {
            fly(staged, stagedPace, 0.07, false);
        } else {
            setDeltaMovement(Vec3.ZERO);
        }
        if (move() != DragonMove.NONE && ++moveAge >= move().length) {
            finish();
        } else if (move() == DragonMove.ROAR && moveAge == 12) {
            sound(SoundEvents.ENDER_DRAGON_GROWL, 10, 0.5F);
            sound(SoundEvents.WARDEN_ROAR, 7, 0.5F);
            impact(position(), 3, 40);
        }
    }

    /** A borda da arena caiu. */
    void shrink(double radius) {
        this.radius = radius;
    }

    // A ajuda dos reis

    /** O raio de Bastião. */
    boolean strikeDown() {
        if (mode() != Mode.FLY || move() == DragonMove.ROAR) {
            return false;
        }
        begin(DragonMove.FALL);
        return true;
    }

    /** O fogo de Azir. */
    void scorch(int ticks) {
        scorch = ticks;
        entityData.set(SCORCHED, true);
    }

    // Movimento

    boolean grounded(Vec3 near) {
        return position().subtract(near).horizontalDistance() < radius - 18;
    }

    private void land() {
        setMode(Mode.GROUND);
        begin(DragonMove.ROAR);
    }

    /** Desce até o chão da arena e fica. */
    void settle() {
        double gap = center.y - getY();
        Vec3 home = center.subtract(position()).multiply(1, 0, 1);
        Vec3 inside = home.horizontalDistance() > radius - 16 ? home.normalize().scale(0.35) : Vec3.ZERO;
        setDeltaMovement(new Vec3(inside.x, Mth.clamp(gap * 0.16, -0.9, 0.6), inside.z));
    }

    private void walk(LivingEntity target) {
        turnTo(target.position(), stage() == 4 ? 4 : 3);
        Vec3 way = target.position().subtract(position()).multiply(1, 0, 1);
        double distance = way.length();
        // Só anda para onde está virado, como um bicho pesado.
        double pace = distance > CLOSE + 4 ? 0.26 + stage() * 0.03 : distance < CLOSE - 8 ? -0.16 : 0;
        settle();
        Vec3 next = position().add(forward().scale(pace * 6));
        if (next.subtract(center).horizontalDistance() < radius - 14) {
            addDeltaMovement(forward().scale(pace));
        }
    }

    private void circle(LivingEntity target) {
        Vec3 out = position().subtract(center).multiply(1, 0, 1);
        out = out.lengthSqr() < 1 ? new Vec3(1, 0, 0) : out.normalize();
        fly(center.add(out.yRot(-0.55F).scale(radius * 0.55)).add(0, CRUISE + Mth.sin(tickCount * 0.04F) * 2, 0), 0.75, 0.08, true);
    }

    /** @param facing se o corpo vira para onde está indo */
    void fly(Vec3 goal, double speed, double agility, boolean facing) {
        Vec3 way = goal.subtract(position());
        Vec3 wanted = way.normalize().scale(Math.min(speed, way.length() * 0.2));
        Vec3 motion = getDeltaMovement().lerp(wanted, agility);
        setDeltaMovement(motion);
        if (facing && motion.horizontalDistanceSqr() > 0.01) {
            turnTo(position().add(motion), 5);
        }
    }

    void turnTo(Vec3 point, float speed) {
        float wanted = (float) (Mth.atan2(point.z - getZ(), point.x - getX()) * Mth.RAD_TO_DEG) - 90;
        spin(Mth.approachDegrees(getYRot(), wanted, speed));
    }

    void spin(float yaw) {
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    /** O olhar persegue o ponto sem chegar nele na hora, e é isso que dá para ultrapassar correndo. */
    void follow(Vec3 point, float speed) {
        setAim(aim().lerp(point, speed));
    }

    // Golpes

    /** De 1, até o nível em que a curva começa, a 1 + extra no nível máximo. */
    private static float late(float level, float extra) {
        return 1 + extra * Mth.square(Mth.clamp((level - LATE_LEVEL) / (1 - LATE_LEVEL), 0, 1));
    }

    float power() {
        return (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    @Override
    public boolean strike(Entity direct, LivingEntity target, float amount) {
        if (battle != null && battle.isSheltered(target, direct != this)) {
            return false;
        }
        // Quem luta ao lado do jogador tem centenas de pontos de vida; sem isso, nenhum soldado cairia.
        float scaled = target instanceof Player player
                ? amount * BossEntity.damageScale(Foes.levelOf(player)) * late(Foes.levelOf(player), LATE_DAMAGE) : target instanceof Fighter ? amount * AGAINST_ALLIES : amount;
        DamageSource source = direct == this ? damageSources().mobAttack(this)
                : new DamageSource(registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(MagicService.SPELL_DAMAGE), direct, this);
        return target.hurt(source, scaled);
    }

    /** Fere quem está na caixa e joga para longe. */
    boolean hit(AABB box, Vec3 from, float strength, double push, double up, java.util.Set<LivingEntity> already) {
        boolean any = false;
        for (LivingEntity target : Foes.in(this, box)) {
            if (already.add(target) && strike(this, target, power() * strength)) {
                SkillCast.pushAway(from, target, push, up);
                any = true;
            }
        }
        return any;
    }

    // Efeitos

    void impact(Vec3 at, float shake, float radius) {
        PacketDistributor.sendToPlayersTrackingEntity(this, new ImpactPayload(at, shake, radius, COLOR));
    }

    void particles(ParticleOptions particle, Vec3 at, int count, double spread, double speed) {
        for (ServerPlayer player : ((ServerLevel) level()).players()) {
            // De longe também, porque a arena é enorme.
            ((ServerLevel) level()).sendParticles(player, particle, true, at.x, at.y, at.z, count, spread, spread, spread, speed);
        }
    }

    void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY() + 6, getZ(), sound, SoundSource.HOSTILE, volume, pitch);
    }

    // Vida

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (staged != null || mode() == Mode.ASLEEP || mode() == Mode.DEAD || move() == DragonMove.ROAR || source.getEntity() == this || source.getEntity() == null
                && !source.is(net.minecraft.world.damagesource.DamageTypes.MAGIC)) {
            return false;
        }
        List<ServerPlayer> fighters = fighters();
        float level = source.getEntity() instanceof Player player ? Foes.levelOf(player)
                : (float) fighters.stream().mapToDouble(Foes::levelOf).max().orElse(0);
        amount /= BossEntity.toughness(level, fighters.size()) * late(level, LATE_TOUGHNESS);
        amount *= (mode() == Mode.DOWN ? DOWN_WEAKNESS : 1) * (isScorched() ? SCORCHED_WEAKNESS : 1);
        if (battle != null && source.getEntity() instanceof Player player) {
            amount *= battle.rally(player);
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean addEffect(MobEffectInstance effect, @Nullable Entity source) {
        if (effect.is(ModEffects.STUNNED) && !level().isClientSide) {
            // Um parry na mordida ou na patada interrompe o golpe, mas nada segura um corpo desses parado.
            if (move() == DragonMove.BITE || move() == DragonMove.CLAW) {
                finish();
                pause = 34;
                sound(SoundEvents.ENDER_DRAGON_HURT, 4, 0.6F);
            }
            return false;
        }
        return super.addEffect(effect, source);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel) {
            attacks.stop();
            entityData.set(MOVE, 0);
            setMode(Mode.DEAD);
            bar.removeAllPlayers();
            sound(SoundEvents.ENDER_DRAGON_DEATH, 8, 0.8F);
            if (battle != null) {
                battle.dragonFell();
            }
        }
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (level().isClientSide) {
            return;
        }
        settle();
        if (deathTime > 40 && deathTime % 3 == 0) {
            for (Limb limb : limbs) {
                particles(ParticleTypes.REVERSE_PORTAL, limb.position().add(0, 1.5, 0), 5, 1.2, 0.08);
                particles(ParticleTypes.END_ROD, limb.position().add(0, 1.5, 0), 1, 1.4, 0.04);
            }
        }
        if (deathTime >= DEATH_TICKS) {
            impact(position(), 2.4F, 34);
            particles(ParticleTypes.EXPLOSION_EMITTER, position().add(0, 6, 0), 6, 4, 0);
            sound(SoundEvents.GENERIC_EXPLODE.value(), 6, 0.5F);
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

    /** A luta não sobrevive ao fim da sessão: quem volta fala com Orin de novo. */
    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean force) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {}

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected float getSoundVolume() {
        return 5;
    }

    /** Reis e soldados batem o tempo todo. Só o golpe de um jogador pisca em vermelho e faz barulho, senão o dragão ficaria vermelho a luta inteira. */
    @Override
    public void handleDamageEvent(DamageSource source) {
        if (source.getEntity() instanceof Player) {
            super.handleDamageEvent(source);
            hurtTime = Math.min(hurtTime, 4);
        }
    }

    @Override
    protected void playHurtSound(DamageSource source) {
        if (source.getEntity() instanceof Player && tickCount - lastCry > 30) {
            lastCry = tickCount;
            super.playHurtSound(source);
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENDER_DRAGON_HURT;
    }

    @Override
    protected @Nullable SoundEvent getDeathSound() {
        return null;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(32);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
