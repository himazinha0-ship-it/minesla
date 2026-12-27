package dev.minesla.rpg.kingdom.people;

import dev.minesla.rpg.boss.Foes;
import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.crime.Theft;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.gateway.Watch;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.magic.School;
import dev.minesla.rpg.network.BeamPayload;
import dev.minesla.rpg.network.SpeechPayload;
import dev.minesla.rpg.registry.ModEffects;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Um {@link Resident} perto de um jogador. Nunca é salvo: longe daqui, volta a ser só uma conta. */
public final class Citizen extends Person {
    private static final float DAMAGE_AT_MAX_LEVEL = 3;
    private static final float TOUGHNESS_AT_MAX_LEVEL = 5;
    /** Quanto tempo a guarda persegue quem feriu alguém. */
    private static final int GRUDGE_TICKS = 600;

    private static final int CRIME_TICKS = 40;
    /** Até onde a guarda reconhece um procurado. */
    private static final int WATCH = 18;

    private static final Job[] CROWD = {Job.SMITH, Job.FARMER, Job.MINER, Job.HUNTER, Job.MAGE, Job.NOBLE};

    private Resident resident;
    private Vec3 post = Vec3.ZERO;
    /** Quando o último golpe em alguém daqui custou reputação. */
    private long crime = -CRIME_TICKS;
    private int grudge;
    private int stuck;
    /** O lugar do compromisso em que ele já chegou. */
    private BlockPos reached;
    /** Até quando fica parado, distraído com alguma coisa. */
    private int pausedUntil;
    /** Até quando olha para outro lado e não percebe nada. */
    private int distractedUntil;
    private Player robber;
    private int scaredUntil;

    /** O quanto do que está à frente alguém enxerga: cerca de 75 graus para cada lado. */
    private static final double VIEW = 0.25;
    private static final int SCARED_TICKS = 300;

    public Citizen(EntityType<? extends Citizen> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.ATTACK_DAMAGE, 7)
                .add(Attributes.FOLLOW_RANGE, 40).add(Attributes.STEP_HEIGHT, 1).add(Attributes.KNOCKBACK_RESISTANCE, 0.3);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.25, true) {
            @Override
            public boolean canUse() {
                return isGuard() && super.canUse();
            }
        });
        goalSelector.addGoal(1, new PanicGoal(this, 1.5) {
            @Override
            public boolean canUse() {
                return !isGuard() && super.canUse();
            }
        });
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Player.class, 24, 1.3, 1.5) {
            @Override
            public boolean canUse() {
                return tickCount < scaredUntil && super.canUse() && toAvoid == robber;
            }
        });
        goalSelector.addGoal(2, new OpenDoorGoal(this, true));
        goalSelector.addGoal(3, new GoAboutGoal());
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 7, 0.6F) {
            /** Quem chega agachado não chama a atenção. */
            @Override
            public boolean canUse() {
                return tickCount >= distractedUntil && super.canUse() && !lookAt.isCrouching();
            }

            @Override
            public boolean canContinueToUse() {
                return tickCount >= distractedUntil && super.canContinueToUse() && !lookAt.isCrouching();
            }
        });
    }

    public void become(Resident resident) {
        this.resident = resident;
        post = resident.work().getBottomCenter();
        String job = switch (resident.job()) {
            case SENTINEL -> Job.GUARD.id();
            // Os fregueses são gente de todo ofício.
            case PATRON -> CROWD[resident.id() % CROWD.length].id();
            default -> resident.job().id();
        };
        setSkin(resident.site().country().id() + "_" + job + "_" + resident.look());
        setCustomName(Component.literal(resident.name()));
        setPersistenceRequired();
        if (isGuard()) {
            setItemSlot(EquipmentSlot.MAINHAND, Arms.weapon(resident).getDefaultInstance());
        }
    }

    /** Quem fica fora da cidade fica na altura do chão que houver lá. */
    void standAt(Vec3 spot) {
        post = spot;
    }

    public Resident resident() {
        return resident;
    }

    private boolean isGuard() {
        return resident != null && resident.job().isArmed();
    }

    private long clock() {
        return level().getDayTime();
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (resident == null) {
            discard();
            return;
        }
        if (tickCount % 20 != 0) {
            return;
        }
        if (resident.job() == Job.PATRON) {
            if (!isPassenger() || resident.goal(clock()) == null) {
                discard();
            }
            return;
        }
        if (resident.job().isFixed()) {
            if (position().distanceToSqr(post) > 0.5) {
                moveTo(post.x, post.y, post.z, resident.facing().toYRot(), 0);
            }
            if (resident.goal(clock()) == null) {
                discard();
            }
            return;
        }
        if (isGuard()) {
            watch();
        }
        Errand errand = resident.errand(clock());
        if (tickCount < pausedUntil) {
            return;
        }
        if (errand != null && errand.at().equals(reached) && getTarget() == null && getNavigation().isDone()) {
            carryOn(errand);
        } else if (gesture() != Gesture.NONE && getTarget() == null) {
            setGesture(Gesture.NONE);
        }
    }

    /** O que se faz parado no lugar: olhar a vitrine, rezar, trabalhar ou conversar com quem está ao lado. */
    private void carryOn(Errand errand) {
        Citizen friend = !errand.doing().isSocial() ? null : level().getEntitiesOfClass(Citizen.class, getBoundingBox().inflate(4.5, 2, 4.5),
                other -> other != this && other.reached != null && other.getNavigation().isDone()).stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if (friend != null) {
            face((float) Math.toDegrees(Math.atan2(friend.getZ() - getZ(), friend.getX() - getX())) - 90);
        } else if (tickCount % 100 == 0) {
            face(errand.facing().toYRot());
        }
        if (gesture() != Gesture.NONE) {
            setGesture(Gesture.NONE);
            return;
        }
        if (random.nextInt(5) > 0) {
            return;
        }
        if (friend != null) {
            setGesture(Gesture.REACH);
            if (random.nextInt(5) == 0) {
                SpeechPayload.say(this, Component.translatable("talk.minesla.chat." + random.nextInt(12)));
            }
            return;
        }
        switch (errand.doing()) {
            case WORK -> swing(InteractionHand.MAIN_HAND);
            case SHOP, BREAD, GUILD -> setGesture(random.nextBoolean() ? Gesture.ADMIRE : Gesture.REACH);
            case PRAYER -> setGesture(Gesture.BOW);
            case TAVERN -> setGesture(Gesture.DRINK);
            default -> { }
        }
    }

    private void face(float yaw) {
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    private void watch() {
        LivingEntity target = getTarget();
        if (grudge > 0) {
            grudge -= 20;
        }
        if (target != null) {
            boolean over = target instanceof Player player && (grudge <= 0 || player.isCreative() || player.isSpectator());
            if (over || !target.isAlive() || distanceToSqr(target) > 48 * 48) {
                setTarget(null);
            } else if (target instanceof ServerPlayer player && tickCount % 60 < 20) {
                starfire(player);
            }
        } else if (tickCount % 40 == 0 && !arrest()) {
            List<Mob> foes = level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(14, 6, 14), mob -> mob instanceof Enemy && mob.isAlive()
                    && hasLineOfSight(mob));
            if (!foes.isEmpty()) {
                setTarget(foes.getFirst());
            }
        }
    }

    /** Um procurado à vista, dentro da cidade. */
    private boolean arrest() {
        Country country = resident.site().country();
        Player wanted = level().getNearestPlayer(getX(), getY(), getZ(), WATCH * 2, entity -> entity instanceof Player player && !player.isCreative()
                && !player.isSpectator() && (Watch.isHunted(player) || Reputation.isWanted(player, country) && distanceToSqr(player) < WATCH * WATCH
                && resident.site().distance(player.getBlockX(), player.getBlockZ()) == 0) && hasLineOfSight(player));
        if (wanted == null) {
            return false;
        }
        SpeechPayload.say(this, Component.translatable("talk.minesla.guard.halt." + random.nextInt(3)));
        resent(wanted);
        return true;
    }

    /** Em Estelária, voar por cima da muralha não adianta: de longe, a guarda responde com um raio de estrela. */
    private void starfire(ServerPlayer player) {
        if (!Watch.isHunted(player) || distanceToSqr(player) < 5 * 5 || !hasLineOfSight(player)) {
            return;
        }
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(this, new BeamPayload(getEyePosition(), player.getBoundingBox().getCenter(), School.VOID,
                BeamPayload.RAY));
        playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 1.5F, 1.6F);
        doHurtTarget(player);
    }

    /** Se esta pessoa está olhando para o jogador agora. */
    public boolean sees(Player player) {
        if (tickCount < distractedUntil || player.isCreative() || player.isSpectator()) {
            return false;
        }
        Vec3 way = player.getEyePosition().subtract(getEyePosition()).normalize();
        return Vec3.directionFromRotation(0, getYHeadRot()).dot(way) > VIEW && hasLineOfSight(player);
    }

    /** Fica parado por algum tempo; com 0, volta ao que fazia. */
    public void pauseFor(int ticks) {
        pausedUntil = tickCount + ticks;
        getNavigation().stop();
    }

    /** Um barulho: vira-se para ele e, por alguns segundos, não percebe mais nada. */
    public void distract(Vec3 noise, int ticks) {
        if (getTarget() == null && resident != null && !resident.job().staysPut()) {
            pauseFor(ticks);
        }
        distractedUntil = tickCount + ticks;
        face((float) Math.toDegrees(Math.atan2(noise.z - getZ(), noise.x - getX())) - 90);
        getLookControl().setLookAt(noise);
    }

    /** Perde de vista quem perseguia. */
    public void loseTrack() {
        grudge = 0;
        setTarget(null);
    }

    public void fleeFrom(Player player) {
        robber = player;
        scaredUntil = tickCount + SCARED_TICKS;
        pausedUntil = 0;
        reached = null;
    }

    /** Conta o crime ao reino, e quem é da guarda e viu vai atrás. */
    public void report(ServerPlayer player, int reputation) {
        accuse(player, reputation);
        level().getEntitiesOfClass(Citizen.class, getBoundingBox().inflate(28), guard -> guard.isGuard() && guard.hasLineOfSight(player))
                .forEach(guard -> guard.resent(player));
    }

    /** Grita: a guarda de perto vem mesmo sem ter visto. */
    public void denounce(ServerPlayer player, int reputation) {
        accuse(player, reputation);
        callGuards(player);
    }

    public void defend(LivingEntity attacker) {
        if (isGuard() && getTarget() == null) {
            resent(attacker);
        }
    }

    private void accuse(ServerPlayer player, int reputation) {
        if (!player.isCreative() && level().getGameTime() - crime >= CRIME_TICKS) {
            crime = level().getGameTime();
            Reputation.add(player, resident.site().country(), reputation);
        }
    }

    private void callGuards(Player offender) {
        level().getEntitiesOfClass(Citizen.class, getBoundingBox().inflate(28), Citizen::isGuard).forEach(guard -> guard.resent(offender));
    }

    void resent(LivingEntity offender) {
        grudge = GRUDGE_TICKS;
        setTarget(offender);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        boolean absolute = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        return super.isInvulnerableTo(source) || !absolute && (resident == null || resident.job().staysPut() || source.is(DamageTypeTags.IS_FALL)
                || source.is(DamageTypeTags.IS_FIRE));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (resident != null && resident.job() == Job.RULER && source.getEntity() instanceof ServerPlayer player && !player.isCreative()) {
            // Ninguém fere um rei, mas tentar custa caro.
            accuse(player, Reputation.HIT_A_RULER);
            callGuards(player);
            return false;
        }
        if (source.getEntity() instanceof Player player && isGuard()) {
            amount /= 1 + TOUGHNESS_AT_MAX_LEVEL * Foes.levelOf(player);
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && source.getEntity() instanceof ServerPlayer player && !player.isCreative()) {
            callGuards(player);
            accuse(player, Reputation.HURT_SOMEONE);
        }
        return hurt;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
        if (target instanceof Player player) {
            damage *= 1 + DAMAGE_AT_MAX_LEVEL * Foes.levelOf(player);
        }
        swing(InteractionHand.MAIN_HAND);
        return target.hurt(damageSources().mobAttack(this), damage);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (resident != null && level() instanceof ServerLevel level) {
            CityLife.fallen(level, resident);
            if (source.getEntity() instanceof ServerPlayer player && !player.isCreative()) {
                Reputation.add(player, resident.site().country(), Reputation.KILLED_SOMEONE);
            }
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || resident == null && !level().isClientSide || !isAlive() || hasEffect(ModEffects.STUNNED)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer server && getTarget() != player) {
            if (!Theft.start(server, this)) {
                getNavigation().stop();
                getLookControl().setLookAt(player);
                Talk.start(server, this);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }

    /** Segue a rotina: caminha de esquina em esquina até onde a conta diz que deveria estar. */
    private final class GoAboutGoal extends Goal {
        private int pause;
        private BlockPos tried;

        private GoAboutGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return resident != null && !resident.job().staysPut() && getTarget() == null && tickCount >= pausedUntil && --pause <= 0;
        }

        @Override
        public boolean canContinueToUse() {
            return !getNavigation().isDone() && getTarget() == null && tickCount >= pausedUntil;
        }

        @Override
        public void start() {
            BlockPos goal = resident.goal(clock());
            BlockPos aim = goal == null ? resident.home() : goal;
            double left = Math.sqrt(aim.distToCenterSqr(position()));
            // Se o lugar exato estiver ocupado, ali do lado serve, e ele não fica tentando.
            if (left < 1.2 || left < 4 && aim.equals(tried)) {
                if (goal == null) {
                    // Chegou em casa: entra e some até amanhã.
                    discard();
                } else if (!aim.equals(reached)) {
                    reached = aim;
                    Errand errand = resident.errand(clock());
                    if (errand != null) {
                        face(errand.facing().toYRot());
                    }
                }
                pause = 20;
                return;
            }
            reached = null;
            tried = left < 4 ? aim : null;
            BlockPos next = aim;
            if (left > 18) {
                next = CityPlan.of(resident.site()).cornerToward(position(), aim, stuck > 0 ? 24 : 5, random);
            }
            boolean found = getNavigation().moveTo(next.getX() + 0.5, next.getY(), next.getZ() + 0.5, goal == null ? 0.75 : 0.6);
            stuck = found ? 0 : stuck + 1;
            pause = found ? 5 : 30;
            if (stuck > 6) {
                // Preso em algum canto: volta a ser conta e reaparece no lugar certo.
                discard();
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }
}
