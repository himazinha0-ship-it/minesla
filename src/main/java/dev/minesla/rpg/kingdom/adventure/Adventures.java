package dev.minesla.rpg.kingdom.adventure;

import dev.minesla.rpg.kingdom.adventure.Journeyer.Task;
import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.entity.ModEntities;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Aventureiros e procurados. Longe dos jogadores só existe {@link Life}, uma conta feita a cada {@link #STEP} ticks sem carregar nada
 * do mundo. Quando alguém chega perto, a conta vira criatura no mesmo lugar e na mesma tarefa, e volta a ser conta quando ele se afasta.
 */
public final class Adventures {
    private static final int STEP = 200;
    /** Um salto maior que isto no relógio é uma noite dormida. */
    private static final int SLEPT = 2000;
    private static final int NEAR = 60;
    private static final int FAR = 96;

    private static final Map<Hero, Adventurer> HEROES = new EnumMap<>(Hero.class);
    private static final Map<Outlaw, Villain> OUTLAWS = new EnumMap<>(Outlaw.class);
    private static @Nullable Life life;

    private Adventures() {}

    public static void clear() {
        HEROES.clear();
        OUTLAWS.clear();
        life = null;
        BountyHunters.clear();
        Markers.clear();
    }

    static Life life(ServerLevel level) {
        if (life == null) {
            ServerLevel overworld = level.getServer().overworld();
            life = new Life(new KingdomRealm(overworld), overworld.getRandom(), AdventureData.of(overworld), new Contracts(overworld),
                    () -> overworld.getDayTime() / Life.DAY);
        }
        return life;
    }

    /** Para os testes, que não têm um mundo com reinos. */
    public static void use(@Nullable Life replacement) {
        life = replacement;
    }

    public static @Nullable Adventurer active(Hero hero) {
        return HEROES.get(hero);
    }

    public static @Nullable Villain active(Outlaw outlaw) {
        return OUTLAWS.get(outlaw);
    }

    public static void tick(ServerLevel level) {
        if (level.getGameTime() % 20 != 5 || KingdomMap.sites(level).isEmpty()) {
            return;
        }
        AdventureData data = AdventureData.of(level);
        Life life = life(level);
        if (data.clock < 0) {
            life.settle();
            // O mundo já estava vivo antes de o jogador chegar.
            for (int day = 0; day < 2; day++) {
                Arrays.stream(Hero.values()).forEach(hero -> life.pass(hero, Life.DAY));
                Arrays.stream(Outlaw.values()).forEach(outlaw -> life.pass(outlaw, Life.DAY));
            }
            data.clock = level.getDayTime();
        }
        if (level.getGameTime() % STEP < 20) {
            pass(level, data, life);
        }
        Collection<ServerPlayer> players = level.players().stream().filter(player -> player.isAlive() && !player.isSpectator()).toList();
        retire(players);
        appear(level, data, players);
        if (level.getGameTime() % 40 < 20) {
            Markers.send(level, data);
        }
        BountyHunters.tick(level);
    }

    private static void pass(ServerLevel level, AdventureData data, Life life) {
        // Uma noite dormida também conta. Se o relógio do mundo estiver parado ou voltar, o tempo passa do mesmo jeito.
        int ticks = (int) Math.clamp(level.getDayTime() - data.clock, STEP, Life.DAY);
        data.clock = level.getDayTime();
        for (Hero hero : Hero.values()) {
            Adventurer active = HEROES.get(hero);
            if (active != null && ticks > SLEPT && active.state().task != Task.HIRED) {
                active.leave();
                HEROES.remove(hero);
                active = null;
            }
            if (active != null) {
                active.passed(life, ticks);
            } else {
                life.pass(hero, ticks);
            }
            Journeyer state = data.heroes.get(hero);
            if (state.task == Task.HIRED && state.left <= 0) {
                release(level, hero, true);
            }
        }
        for (Outlaw outlaw : Outlaw.values()) {
            if (!OUTLAWS.containsKey(outlaw)) {
                life.pass(outlaw, ticks);
            }
        }
        data.setDirty();
    }

    /** Fim do contrato: ele volta à própria vida. */
    static void release(ServerLevel level, Hero hero, boolean over) {
        AdventureData data = AdventureData.of(level);
        UUID patron = data.patrons.remove(hero);
        Journeyer state = data.heroes.get(hero);
        state.stay(Task.DONE, 100);
        data.setDirty();
        if (over && patron != null && level.getServer().getPlayerList().getPlayer(patron) instanceof ServerPlayer player) {
            player.sendSystemMessage(Component.translatable("message.minesla.hire_over", hero.fullName));
        }
    }

    // De conta a criatura e de volta

    private static double nearest(Collection<ServerPlayer> players, double x, double z) {
        return players.stream().mapToDouble(player -> Math.hypot(player.getX() - x, player.getZ() - z)).min().orElse(Double.MAX_VALUE);
    }

    private static void retire(Collection<ServerPlayer> players) {
        HEROES.values().removeIf(hero -> {
            if (!hero.isRemoved() && (nearest(players, hero.getX(), hero.getZ()) > FAR || !hero.state().task.isOutside())) {
                hero.leave();
            }
            return hero.isRemoved();
        });
        OUTLAWS.values().removeIf(outlaw -> {
            if (!outlaw.isRemoved() && (nearest(players, outlaw.getX(), outlaw.getZ()) > FAR || !outlaw.state().task.isOutside())) {
                outlaw.discard();
            }
            return outlaw.isRemoved();
        });
    }

    private static void appear(ServerLevel level, AdventureData data, Collection<ServerPlayer> players) {
        for (Hero hero : Hero.values()) {
            Journeyer state = data.heroes.get(hero);
            if (HEROES.containsKey(hero)) {
                continue;
            }
            if (state.task == Task.HIRED) {
                ServerPlayer patron = players.stream().filter(player -> player.getUUID().equals(data.patrons.get(hero))).findFirst().orElse(null);
                Vec3 spot = patron == null ? null : besides(patron);
                if (spot != null) {
                    bring(level, hero, state, spot);
                }
            } else if (nearest(players, state.x, state.z) < NEAR) {
                BlockPos at = footing(level, state);
                if (at != null && !inPlainSight(players, at)) {
                    bring(level, hero, state, at.getBottomCenter());
                }
            }
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        for (Outlaw outlaw : Outlaw.values()) {
            Journeyer state = data.outlaws.get(outlaw);
            if (!OUTLAWS.containsKey(outlaw) && state.task.isOutside() && nearest(players, state.x, state.z) < NEAR) {
                BlockPos at = footing(level, state);
                if (at != null && !inPlainSight(players, at)) {
                    bring(level, outlaw, state, at.getBottomCenter());
                }
            }
        }
    }

    static Adventurer bring(ServerLevel level, Hero hero, Journeyer state, Vec3 at) {
        Adventurer adventurer = ModEntities.ADVENTURER.get().create(level);
        adventurer.moveTo(at);
        adventurer.become(hero, state);
        level.addFreshEntity(adventurer);
        HEROES.put(hero, adventurer);
        return adventurer;
    }

    static Villain bring(ServerLevel level, Outlaw outlaw, Journeyer state, Vec3 at) {
        Villain villain = ModEntities.VILLAIN.get().create(level);
        villain.moveTo(at);
        villain.become(outlaw, state);
        level.addFreshEntity(villain);
        OUTLAWS.put(outlaw, villain);
        return villain;
    }

    /** Traz um aventureiro para perto do jogador, livre para conversar. Para administradores e testes. */
    public static Adventurer call(ServerPlayer player, Hero hero) {
        ServerLevel level = player.serverLevel();
        Adventurer active = HEROES.remove(hero);
        if (active != null) {
            active.discard();
        }
        AdventureData data = AdventureData.of(level);
        data.patrons.remove(hero);
        Journeyer state = data.heroes.computeIfAbsent(hero, any -> new Journeyer());
        state.quarry = "";
        state.stay(Task.DONE, 6000);
        Vec3 spot = besides(player);
        return bring(level, hero, state, spot == null ? player.position() : spot);
    }

    /** Traz um procurado para perto do jogador, solto. Para administradores e testes. */
    public static Villain call(ServerPlayer player, Outlaw outlaw) {
        ServerLevel level = player.serverLevel();
        Villain active = OUTLAWS.remove(outlaw);
        if (active != null) {
            active.discard();
        }
        Journeyer state = AdventureData.of(level).outlaws.computeIfAbsent(outlaw, any -> new Journeyer());
        state.health = 1;
        state.stay(Task.HIDING, 6000);
        Vec3 spot = besides(player);
        return bring(level, outlaw, state, spot == null ? player.position() : spot);
    }

    /** Manda caçadores de recompensa atrás do jogador, sem esperar a reputação cair. Para administradores e testes. */
    public static void sendHunters(ServerPlayer player) {
        BountyHunters.warn(player);
    }

    /** Chão firme no lugar da conta, ou {@code null} se o pedaço não estiver pronto ou for água. Dentro das cidades, sempre na rua. */
    private static @Nullable BlockPos footing(ServerLevel level, Journeyer state) {
        BlockPos at = BlockPos.containing(state.x, 0, state.z);
        for (Site site : KingdomMap.sites(level)) {
            if (site.distance(at.getX(), at.getZ()) == 0) {
                at = state.task.isMoving() ? CityPlan.of(site).streetAt(state.x, state.z) : Adventurer.resting(site, state);
                return level.isPositionEntityTicking(at) ? at : null;
            }
        }
        if (!level.isPositionEntityTicking(at)) {
            return null;
        }
        BlockPos top = ground(level, state.x, state.z);
        return level.getFluidState(top.below()).isEmpty() && level.getFluidState(top).isEmpty() ? top : null;
    }

    public static BlockPos ground(ServerLevel level, double x, double z) {
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(x, 0, z));
    }

    /** Ninguém brota do nada bem na frente do jogador. */
    public static boolean inPlainSight(Collection<ServerPlayer> players, BlockPos at) {
        return players.stream().anyMatch(player -> {
            Vec3 way = at.getCenter().subtract(player.getEyePosition());
            return way.length() < 40 && way.normalize().dot(player.getLookAngle()) > 0.5;
        });
    }

    /** Um lugar livre ao lado do jogador, de preferência atrás dele. */
    public static @Nullable Vec3 besides(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        for (int i = 0; i < 16; i++) {
            Vec3 way = Vec3.directionFromRotation(0, player.getYRot() + 180 + (i % 2 == 0 ? 1 : -1) * i * 11F).scale(2.2 + i % 3);
            for (int up = 1; up >= -2; up--) {
                BlockPos at = BlockPos.containing(player.position().add(way)).offset(0, up, 0);
                if (level.getBlockState(at.below()).blocksMotion() && level.noCollision(ModEntities.ADVENTURER.get().getSpawnAABB(
                        at.getX() + 0.5, at.getY(), at.getZ() + 0.5)) && level.getFluidState(at).isEmpty()) {
                    return at.getBottomCenter();
                }
            }
        }
        return null;
    }

    // Quem cai

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity fallen = event.getEntity();
        if (fallen.level().isClientSide || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        for (Adventurer hero : new ArrayList<>(HEROES.values())) {
            if (hero.isDueling() && hero.spares(fallen, event.getSource())) {
                event.setCanceled(true);
                return;
            }
        }
        if (fallen instanceof Villain villain && villain.outlaw() != null) {
            Contracts.captured((ServerLevel) villain.level(), villain, event.getSource().getEntity());
        }
    }
}
