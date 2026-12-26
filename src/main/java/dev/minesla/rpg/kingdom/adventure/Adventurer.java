package dev.minesla.rpg.kingdom.adventure;

import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.kingdom.adventure.Journeyer.Task;
import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.city.Landmark;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.guild.QuestScenes;
import dev.minesla.rpg.kingdom.people.Gesture;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.network.SpeechPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Um {@link Hero} perto de algum jogador. Continua exatamente o que a conta dizia que ele estava fazendo. */
public final class Adventurer extends Fighter {
    public enum Order {
        /** Anda junto e defende. */
        FOLLOW,
        /** Fica onde está. */
        WAIT,
        /** Anda junto e ataca qualquer inimigo que vir. */
        ATTACK;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private static final int GRUDGE_TICKS = 500;
    private static final int CRIME_TICKS = 40;
    /** Parte da vida em que um duelo acaba. */
    private static final float DUEL_END = 0.2F;

    private Hero hero;
    private Journeyer state;
    private Order order = Order.FOLLOW;
    private final List<Mob> foes = new ArrayList<>();
    private @Nullable ServerPlayer rival;
    private @Nullable LivingEntity offender;
    private int grudge;
    private long crime = -CRIME_TICKS;
    private boolean ambushed;
    private Vec3 lastSpot = Vec3.ZERO;
    private int stuck;

    public Adventurer(EntityType<? extends Adventurer> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
    }

    public void become(Hero hero, Journeyer state) {
        this.hero = hero;
        this.state = state;
        train(hero.level, hero.style, hero.weapon(), null);
        setSkin("hero_" + hero.id());
        setCustomName(Component.translatable("name.minesla.level", hero.fullName, hero.level));
        if (state.task == Task.INJURED) {
            setHealth(getMaxHealth() * 0.3F);
        }
    }

    public Hero hero() {
        return hero;
    }

    public Order order() {
        return order;
    }

    void command(Order next) {
        order = next;
        getNavigation().stop();
    }

    private @Nullable ServerPlayer patron() {
        return level() instanceof ServerLevel level && state.task == Task.HIRED && AdventureData.of(level).patrons.get(hero) instanceof java.util.UUID id
                && level.getPlayerByUUID(id) instanceof ServerPlayer player ? player : null;
    }

    boolean isDueling() {
        return rival != null;
    }

    // Quem ele enfrenta

    @Override
    public boolean isFoe(LivingEntity target) {
        if (target == this || !target.isAlive()) {
            return false;
        }
        if (target == rival || target == offender && grudge > 0) {
            return true;
        }
        return state != null && state.task != Task.INJURED && target instanceof Enemy && target.canBeSeenAsEnemy();
    }

    @Override
    boolean isFriend(LivingEntity other) {
        return other == this || state.task == Task.HIRED && other == patron();
    }

    @Override
    protected @Nullable LivingEntity seek() {
        if (state == null || state.task == Task.INJURED && rival == null) {
            return null;
        }
        if (rival != null) {
            return rival;
        }
        if (offender != null && grudge > 0 && isFoe(offender)) {
            return offender;
        }
        ServerPlayer patron = patron();
        if (patron != null && order != Order.WAIT) {
            LivingEntity struck = patron.getLastHurtMob();
            if (struck != null && patron.tickCount - patron.getLastHurtMobTimestamp() < 120 && isFoe(struck) && distanceToSqr(struck) < 24 * 24) {
                return struck;
            }
        }
        double reach = patron == null || order == Order.ATTACK ? 16 : 14;
        LivingEntity best = null;
        double nearest = Double.MAX_VALUE;
        for (Mob mob : level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(reach, 7, reach), this::isFoe)) {
            boolean threat = mob.getTarget() == this || patron != null && mob.getTarget() == patron || foes.contains(mob);
            boolean quarry = mob instanceof Villain;
            if ((threat || quarry || patron == null || order == Order.ATTACK) && distanceToSqr(mob) < nearest && hasLineOfSight(mob)) {
                nearest = distanceToSqr(mob);
                best = mob;
            }
        }
        return best;
    }

    // O dia

    @Override
    protected void customServerAiStep() {
        if (hero == null) {
            discard();
            return;
        }
        super.customServerAiStep();
        if (grudge > 0) {
            grudge--;
        }
        if (rival != null && (rival.isRemoved() || rival.level() != level() || distanceToSqr(rival) > 40 * 40)) {
            endDuel(false);
        }
        if (tickCount % 20 == 0) {
            state.x = getX();
            state.z = getZ();
            if (getTarget() == null && getHealth() < getMaxHealth() && state.task != Task.INJURED) {
                heal(getMaxHealth() * 0.02F);
            }
        }
        if (getTarget() == null && tickCount % 10 == 0) {
            live();
        }
    }

    private void live() {
        ServerLevel level = (ServerLevel) level();
        Life life = Adventures.life(level);
        if (state.task == Task.HIRED) {
            accompany();
        } else if (state.task.isMoving()) {
            if (state.task == Task.HUNTING && !life.track(hero)) {
                return;
            }
            travel(level, life);
        } else if (state.task == Task.OBSTACLE || state.task == Task.WORKING && state.goal.startsWith("work")) {
            struggle(level, life);
        } else if (tickCount % 60 == 0 && state.task != Task.INJURED && random.nextInt(3) == 0) {
            BlockPos near = blockPosition().offset(random.nextInt(9) - 4, 0, random.nextInt(9) - 4);
            getNavigation().moveTo(near.getX() + 0.5, near.getY(), near.getZ() + 0.5, 0.6);
        }
        if (state.task == Task.DONE && gesture() == Gesture.NONE && tickCount % 100 < 10) {
            setGesture(Gesture.CHEER);
        } else if (gesture() == Gesture.CHEER && move() == null && tickCount % 100 >= 40) {
            setGesture(Gesture.NONE);
        }
    }

    private void accompany() {
        ServerPlayer patron = patron();
        if (patron == null || order == Order.WAIT) {
            return;
        }
        double away = distanceTo(patron);
        if (away > 26 || away > 14 && getNavigation().isDone()) {
            Vec3 spot = Adventures.besides(patron);
            if (spot != null) {
                teleportTo(spot.x, spot.y, spot.z);
                getNavigation().stop();
            }
        } else if (away > 4.5) {
            getNavigation().moveTo(patron, away > 9 ? 1.6 : 1.15);
        } else {
            getNavigation().stop();
        }
    }

    /** Um trecho de cada vez, com o caminho achado pelo próprio jogo. */
    private void travel(ServerLevel level, Life life) {
        if (state.distance() < 5) {
            getNavigation().stop();
            life.arrive(hero);
            return;
        }
        if (tickCount % 200 < 10 && life.meetsTrouble(state)) {
            life.trouble(state);
            return;
        }
        if (tickCount % 100 < 10) {
            stuck = position().distanceTo(lastSpot) < 3 ? stuck + 1 : 0;
            lastSpot = position();
            if (stuck >= 2) {
                hop(level);
                return;
            }
        }
        if (!getNavigation().isDone()) {
            return;
        }
        Site site = KingdomMap.sites(level).stream().filter(each -> each.distance(getBlockX(), getBlockZ()) == 0).findFirst().orElse(null);
        BlockPos next;
        if (site != null) {
            CityPlan plan = CityPlan.of(site);
            boolean here = site.distance(state.goalX, state.goalZ) == 0;
            BlockPos aim = new BlockPos(state.goalX, getBlockY(), state.goalZ);
            next = here && blockPosition().closerThan(aim, 18) ? plan.streetAt(aim.getX(), aim.getZ()) : plan.cornerToward(position(), aim, stuck > 0 ? 24 : 5, random);
        } else {
            double[] step = state.heading(life.realm(), Math.min(14, state.distance()));
            next = Adventures.ground(level, getX() + step[0], getZ() + step[1]);
        }
        if (!getNavigation().moveTo(next.getX() + 0.5, next.getY(), next.getZ() + 0.5, 0.95)) {
            stuck++;
        }
    }

    /** Preso em um buraco ou barranco: pula para a frente, de preferência sem ninguém ver. */
    private void hop(ServerLevel level) {
        boolean seen = level.players().stream().anyMatch(player -> player.distanceTo(this) < 24 && player.hasLineOfSight(this));
        if (seen && stuck < 5) {
            getJumpControl().jump();
            return;
        }
        double angle = Math.atan2(state.goalZ - getZ(), state.goalX - getX()) + (random.nextDouble() - 0.5) * 1.6;
        BlockPos to = Adventures.ground(level, getX() + Math.cos(angle) * 9, getZ() + Math.sin(angle) * 9);
        if (level.isPositionEntityTicking(to) && level.getFluidState(to.below()).isEmpty()) {
            teleportTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
            stuck = 0;
        }
    }

    /** O que a conta chama de obstáculo vira uma luta. Termina quando ele vence. */
    private void struggle(ServerLevel level, Life life) {
        foes.removeIf(foe -> !foe.isAlive() || foe.isRemoved());
        if (!ambushed) {
            ambushed = true;
            if (level.getDifficulty() == Difficulty.PEACEFUL) {
                state.left = Math.min(state.left, 100);
                return;
            }
            int count = 2 + hero.level / 90;
            for (int i = 0; i < count; i++) {
                double angle = random.nextDouble() * Mth.TWO_PI;
                BlockPos at = Adventures.ground(level, getX() + Math.cos(angle) * 9, getZ() + Math.sin(angle) * 9);
                Mob foe = (level.isNight() ? EntityType.ZOMBIE : ModEntities.BANDIT.get()).create(level);
                foe.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360, 0);
                foe.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
                QuestScenes.passing(foe);
                foe.setTarget(this);
                foes.add(foe);
                level.addFreshEntity(foe);
            }
        } else if (foes.isEmpty() && level.getDifficulty() != Difficulty.PEACEFUL) {
            ambushed = false;
            life.finish(hero);
            SpeechPayload.say(this, Component.translatable("hero.minesla." + hero.manner.id() + ".victory"));
        }
    }

    /** O tempo da simulação passou enquanto ele era criatura. */
    void passed(Life life, int ticks) {
        if (state.task == Task.HIRED) {
            state.left -= ticks;
        } else if (!state.task.isMoving() && foes.isEmpty()) {
            state.left -= ticks;
            if (state.left <= 0 && !(ambushed && state.task != Task.WORKING)) {
                ambushed = false;
                life.finish(hero);
            }
        }
    }

    // Duelo, quedas e ofensas

    void duel(ServerPlayer player) {
        rival = player;
        setHealth(getMaxHealth());
        setTarget(player);
        SpeechPayload.say(this, Component.translatable("hero.minesla." + hero.manner.id() + ".duel"));
        sound(SoundEvents.RAID_HORN.value(), 0.6F, 1.4F);
    }

    /** Ninguém morre em um duelo. */
    void endDuel(boolean playerWon) {
        ServerPlayer player = rival;
        rival = null;
        grudge = 0;
        setTarget(null);
        clearFire();
        if (player == null || player.isRemoved()) {
            return;
        }
        if (playerWon) {
            particles(ParticleTypes.HAPPY_VILLAGER, position().add(0, 1, 0), 14, 0.5, 0.05);
        }
        HeroTalk.duelEnded(player, this, playerWon);
        SpeechPayload.say(this, Component.translatable("hero.minesla." + hero.manner.id() + (playerWon ? ".lost" : ".won")));
    }

    /** Chamado quando alguém ia morrer: devolve {@code true} se a morte não acontece. */
    boolean spares(LivingEntity fallen, DamageSource source) {
        if (rival == null || fallen != this && fallen != rival) {
            return false;
        }
        boolean playerWon = fallen == this;
        fallen.setHealth(Math.max(1, fallen.getMaxHealth() * DUEL_END));
        endDuel(playerWon);
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof ServerPlayer player && player != rival) {
            if (player == patron()) {
                return false;
            }
            boolean hurt = super.hurt(source, amount);
            if (hurt && !player.isCreative()) {
                offender = player;
                grudge = GRUDGE_TICKS;
                if (level().getGameTime() - crime >= CRIME_TICKS) {
                    crime = level().getGameTime();
                    Reputation.add(player, hero.home, Reputation.HURT_SOMEONE);
                }
            }
            return hurt;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && rival != null && source.getEntity() == rival && getHealth() <= getMaxHealth() * DUEL_END) {
            endDuel(true);
        } else if (hurt && source.getEntity() instanceof LivingEntity attacker && attacker instanceof Enemy) {
            offender = attacker;
            grudge = GRUDGE_TICKS;
        }
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!dead) {
            // O duelo acabou antes do golpe final.
            return;
        }
        if (level() instanceof ServerLevel level && hero != null) {
            state.x = getX();
            state.z = getZ();
            ServerPlayer patron = patron();
            Adventures.life(level).fall(hero, state.task == Task.OBSTACLE || state.task == Task.WORKING ? "fell_road" : "");
            if (patron != null) {
                patron.sendSystemMessage(Component.translatable("message.minesla.hired_fell", hero.fullName, Life.INJURED_DAYS));
            }
            if (source.getEntity() instanceof ServerPlayer player && !player.isCreative()) {
                Reputation.add(player, hero.home, Reputation.KILLED_SOMEONE);
            }
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !isAlive()) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer server && getTarget() == null) {
            getNavigation().stop();
            getLookControl().setLookAt(player);
            HeroTalk.open(server, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    Journeyer state() {
        return state;
    }

    /** Os inimigos da cena somem junto com ele. */
    void leave() {
        foes.forEach(Mob::discard);
        discard();
    }

    /** Onde ele fica quando está em uma cidade: em frente à guilda, ou à taverna se estiver ferido. */
    static BlockPos resting(Site site, Journeyer state) {
        CityPlan plan = CityPlan.of(site);
        return state.task == Task.INJURED ? plan.frontOf(state.x, state.z, Landmark.INN)
                : plan.frontOf(state.x, state.z, Landmark.GUILD, Landmark.GUILD_HQ);
    }
}
