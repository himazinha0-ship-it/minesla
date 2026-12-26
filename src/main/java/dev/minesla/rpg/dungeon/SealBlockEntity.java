package dev.minesla.rpg.dungeon;

import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.mob.DungeonMob;
import dev.minesla.rpg.dungeon.quest.QuestCrew;
import dev.minesla.rpg.dungeon.quest.QuestDungeons;
import dev.minesla.rpg.mob.MobKind;
import dev.minesla.rpg.registry.ModBlocks;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Tranca uma sala ou andar quando alguém entra, chama os mobs em ondas e só abre quando todos caem.
 *
 * <p>Ninguém pode ficar preso: a sala reabre se ficar vazia, um mob que sumiu conta como vencido, e um que saiu do lugar
 * ou parou de ser alcançado volta para dentro.
 */
public final class SealBlockEntity extends BlockEntity {
    private enum State { WAITING, FIGHTING, CLEARED }

    private static final int WAVES = 2;
    private static final int MOBS_PER_WAVE = 3;
    private static final int MAX_EXTRA_MOBS = 4;
    private static final int EMPTY_TICKS = 60;
    private static final int WAVE_PAUSE = 20;
    /** Quanto esperar por um mob que o jogo não encontra, para dar tempo de o mundo carregar. */
    static final int LOST_TICKS = 80;
    /** Sem nenhum mob ferido por este tempo, os que restam voltam para o meio da sala. */
    private static final int STALLED_TICKS = 600;

    private State state = State.WAITING;
    private RoomShape shape = RoomShape.ROOM;
    private DungeonTheme theme = DungeonTheme.FORGOTTEN_CRYPT;
    private boolean treasure;
    private int wave;
    /** Mobs vivos desta onda e há quantos ticks cada um não é encontrado. */
    private final Map<UUID, Integer> mobs = new HashMap<>();
    private int empty;
    private int pause;
    private int stalled;
    private float lastHealth;
    private int shown = -1;

    public SealBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.SEAL_ENTITY.get(), pos, state);
    }

    public void configure(RoomShape shape, DungeonTheme theme, boolean treasure) {
        this.shape = shape;
        this.theme = theme;
        this.treasure = treasure;
        setChanged();
    }

    public boolean isFighting() {
        return state == State.FIGHTING;
    }

    public boolean isCleared() {
        return state == State.CLEARED;
    }

    public boolean contains(Vec3 point) {
        return shape.contains(worldPosition, point, -0.6);
    }

    static void tick(Level level, BlockPos pos, BlockState blockState, SealBlockEntity seal) {
        seal.tick((ServerLevel) level);
    }

    private void tick(ServerLevel level) {
        if (state == State.CLEARED) {
            return;
        }
        Arenas.protect(level, worldPosition, shape.shell(worldPosition));
        if (theme.isQuest() && (level.getGameTime() + worldPosition.asLong()) % 10 == 0 && QuestDungeons.isUnsealed(level, worldPosition)) {
            unseal(level);
            return;
        }
        if (state == State.WAITING) {
            // No Pacífico não há com quem lutar, então a sala fica aberta.
            if (level.getDifficulty() != Difficulty.PEACEFUL && !players(level, 0.4).isEmpty()) {
                tryStart(level);
            }
            return;
        }
        Arenas.lock(level, worldPosition, this);
        List<ServerPlayer> players = players(level, -0.6);
        empty = players.isEmpty() ? empty + 1 : 0;
        if (empty >= EMPTY_TICKS || level.getDifficulty() == Difficulty.PEACEFUL) {
            reset(level);
            return;
        }
        if (players.isEmpty()) {
            return;
        }
        countMobs(level, players);
        if (level.getGameTime() % 20 == 0) {
            // Dois andares dividem o mesmo piso: se o outro abriu, este fecha de novo.
            close(level);
        }
        if (mobs.isEmpty()) {
            if (wave >= WAVES) {
                clear(level, players);
            } else if (++pause >= WAVE_PAUSE) {
                nextWave(level, players);
            }
        }
        announce(players);
    }

    private List<ServerPlayer> players(ServerLevel level, double margin) {
        return level.getPlayers(player -> player.isAlive() && player.canBeSeenAsEnemy()
                && shape.contains(worldPosition, player.position(), margin));
    }

    private void tryStart(ServerLevel level) {
        if (theme.isQuest() && QuestDungeons.isUnsealed(level, worldPosition)) {
            unseal(level);
            return;
        }
        List<BlockPos> gaps = shape.gaps(level, worldPosition);
        AABB shell = shape.shell(worldPosition).inflate(1);
        for (ServerPlayer player : level.getPlayers(player -> player.isAlive() && !player.isSpectator()
                && shell.intersects(player.getBoundingBox()))) {
            // Ninguém pode ficar dentro de um portão: a sala espera todos saírem dos vãos.
            if (gaps.stream().anyMatch(gap -> new AABB(gap).intersects(player.getBoundingBox()))) {
                return;
            }
        }
        state = State.FIGHTING;
        wave = 0;
        pause = 0;
        empty = 0;
        stalled = 0;
        shown = -1;
        setChanged();
        close(level);
        Arenas.lock(level, worldPosition, this);
        sound(level, SoundEvents.IRON_DOOR_CLOSE, 0.5F);
        sound(level, SoundEvents.BELL_RESONATE, 1.2F);
    }

    // Mobs

    private void nextWave(ServerLevel level, List<ServerPlayer> players) {
        wave++;
        pause = 0;
        stalled = 0;
        RandomSource random = level.getRandom();
        List<MobKind> kinds = new ArrayList<>(QuestCrew.of(theme));
        Collections.shuffle(kinds, new Random(random.nextLong()));
        int count = MOBS_PER_WAVE + (shape == RoomShape.TOWER && wave == WAVES ? 1 : 0) + Math.min(MAX_EXTRA_MOBS, players.size() - 1);
        for (int i = 0; i < count; i++) {
            DungeonMob mob = ModEntities.MOBS.get(kinds.get(i % kinds.size())).get().create(level);
            Vec3 spot = mob == null ? null : findSpot(level, mob, players);
            if (spot == null) {
                continue;
            }
            mob.moveTo(spot.x, spot.y, spot.z, random.nextFloat() * 360, 0);
            mob.setPersistenceRequired();
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(worldPosition), MobSpawnType.STRUCTURE, null);
            QuestCrew.fit(mob, theme);
            if (treasure && wave == WAVES && i == 0) {
                mob.makeChampion();
            }
            if (level.addFreshEntity(mob)) {
                mobs.put(mob.getUUID(), 0);
            }
        }
        setChanged();
        sound(level, SoundEvents.EVOKER_PREPARE_SUMMON, 0.8F);
    }

    /** Um lugar livre com chão, de preferência longe dos jogadores. */
    private @Nullable Vec3 findSpot(ServerLevel level, DungeonMob mob, List<ServerPlayer> players) {
        int reach = shape.reach();
        Vec3 best = null;
        double farthest = -1;
        for (int i = 0; i < 60; i++) {
            Vec3 spot = Vec3.atBottomCenterOf(worldPosition.offset(level.random.nextInt(reach * 2 + 1) - reach, 1,
                    level.random.nextInt(reach * 2 + 1) - reach));
            if (!standable(level, spot, mob.getDimensions(mob.getPose()).makeBoundingBox(spot))) {
                continue;
            }
            double nearest = players.stream().mapToDouble(player -> player.position().distanceTo(spot)).min().orElse(9);
            double value = Math.min(nearest, 5) + level.random.nextDouble();
            if (value > farthest) {
                farthest = value;
                best = spot;
            }
        }
        return best;
    }

    private boolean standable(ServerLevel level, Vec3 spot, AABB body) {
        BlockPos below = BlockPos.containing(spot).below();
        return shape.contains(worldPosition, spot, 1) && level.noCollision(body)
                && !level.getBlockState(below).getCollisionShape(level, below).isEmpty();
    }

    private void countMobs(ServerLevel level, List<ServerPlayer> players) {
        float health = 0;
        List<DungeonMob> alive = new ArrayList<>();
        for (UUID id : List.copyOf(mobs.keySet())) {
            if (level.getEntity(id) instanceof DungeonMob mob) {
                if (mob.isDeadOrDying()) {
                    mobs.remove(id);
                    setChanged();
                    continue;
                }
                mobs.put(id, 0);
                health += mob.getHealth();
                alive.add(mob);
            } else if (mobs.merge(id, 1, Integer::sum) > LOST_TICKS) {
                // Removido por um comando ou por outro mod: não pode segurar a porta.
                mobs.remove(id);
                setChanged();
            }
        }
        stalled = health < lastHealth || alive.isEmpty() ? 0 : stalled + 1;
        lastHealth = health;
        boolean recall = stalled >= STALLED_TICKS;
        if (recall) {
            stalled = 0;
        }
        for (DungeonMob mob : alive) {
            boolean fell = mob.getY() < worldPosition.getY() + 0.4 && !mob.onGround();
            if (recall || level.getGameTime() % 20 == 0 && (fell || !contains(mob.position()))) {
                Vec3 spot = findSpot(level, mob, players);
                if (spot != null) {
                    mob.teleportTo(spot.x, spot.y, spot.z);
                    mob.setDeltaMovement(Vec3.ZERO);
                }
            }
            if (stalled == STALLED_TICKS / 2) {
                // Demorou: mostra onde estão os que faltam.
                mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, STALLED_TICKS, 0, false, false));
            }
        }
    }

    private void announce(List<ServerPlayer> players) {
        if (state != State.FIGHTING || wave == 0) {
            return;
        }
        int left = mobs.size();
        if (left != shown || level.getGameTime() % 40 == 0) {
            shown = left;
            players.forEach(player -> player.displayClientMessage(
                    Component.translatable("message.minesla.room.fight", wave, WAVES, left), true));
        }
    }

    // Fim da luta

    private void clear(ServerLevel level, List<ServerPlayer> players) {
        state = State.CLEARED;
        open(level);
        Arenas.release(level, worldPosition);
        level.setBlockAndUpdate(worldPosition, getBlockState().setValue(SealBlock.LIT, false));
        setChanged();
        sound(level, SoundEvents.IRON_DOOR_OPEN, 0.6F);
        sound(level, SoundEvents.PLAYER_LEVELUP, 1.2F);
        players.forEach(player -> player.displayClientMessage(Component.translatable("message.minesla.room.clear"), true));
    }

    /** Um quebra-selos foi usado na dungeon: a sala abre sem luta, e o baú do tesouro, que era o prêmio dela, não abre mais. */
    private void unseal(ServerLevel level) {
        if (state == State.FIGHTING) {
            reset(level);
        }
        state = State.CLEARED;
        Arenas.release(level, worldPosition);
        level.setBlockAndUpdate(worldPosition, getBlockState().setValue(SealBlock.LIT, false));
        if (treasure && level.getBlockEntity(worldPosition.above(2)) instanceof ChestBlockEntity chest) {
            CompoundTag tag = chest.saveWithoutMetadata(level.registryAccess());
            tag.putString("Lock", "minesla:" + worldPosition.asLong());
            chest.loadWithComponents(tag, level.registryAccess());
            chest.setChanged();
        }
        setChanged();
    }

    /** Ninguém sobrou: a sala volta a esperar, com a luta do começo. */
    private void reset(ServerLevel level) {
        mobs.keySet().forEach(id -> {
            if (level.getEntity(id) instanceof DungeonMob mob) {
                mob.discard();
            }
        });
        mobs.clear();
        state = State.WAITING;
        open(level);
        Arenas.unlock(level, worldPosition);
        setChanged();
    }

    private void close(ServerLevel level) {
        BlockState gate = ModBlocks.DUNGEON_GATE.get().defaultBlockState();
        for (BlockPos pos : shape.gaps(level, worldPosition)) {
            level.setBlock(pos, gate, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private void open(ServerLevel level) {
        for (BlockPos pos : shape.around(worldPosition)) {
            if (level.getBlockState(pos).is(ModBlocks.DUNGEON_GATE)) {
                level.removeBlock(pos, false);
            }
        }
    }

    /** O selo foi tirado do mundo, o que só o criativo e os comandos fazem. */
    void broken() {
        if (level instanceof ServerLevel server && state == State.FIGHTING) {
            reset(server);
        }
    }

    /** Quem ficou de fora, ou morreu e voltou, entra na luta usando o portão. */
    boolean letIn(ServerPlayer player) {
        if (state != State.FIGHTING || contains(player.position()) || !player.isAlive()) {
            return false;
        }
        int reach = shape.reach();
        Vec3 best = null;
        for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-reach, 1, -reach), worldPosition.offset(reach, 1, reach))) {
            Vec3 spot = Vec3.atBottomCenterOf(pos);
            if ((best == null || spot.distanceToSqr(player.position()) < best.distanceToSqr(player.position()))
                    && standable((ServerLevel) level, spot, player.getDimensions(player.getPose()).makeBoundingBox(spot))) {
                best = spot;
            }
        }
        if (best == null) {
            return false;
        }
        player.teleportTo(best.x, best.y, best.z);
        return true;
    }

    private void sound(ServerLevel level, SoundEvent sound, float pitch) {
        level.playSound(null, worldPosition.above(2), sound, SoundSource.HOSTILE, 1.2F, pitch);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide) {
            Arenas.release(level, worldPosition);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("State", state.name());
        tag.putString("Shape", shape.name());
        tag.putString("Theme", theme.name());
        tag.putBoolean("Treasure", treasure);
        tag.putInt("Wave", wave);
        ListTag ids = new ListTag();
        mobs.keySet().forEach(id -> ids.add(NbtUtils.createUUID(id)));
        tag.put("Mobs", ids);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains("Shape")) {
            return;
        }
        state = State.valueOf(tag.getString("State"));
        shape = RoomShape.valueOf(tag.getString("Shape"));
        theme = DungeonTheme.valueOf(tag.getString("Theme"));
        treasure = tag.getBoolean("Treasure");
        wave = tag.getInt("Wave");
        mobs.clear();
        tag.getList("Mobs", Tag.TAG_INT_ARRAY).forEach(id -> mobs.put(NbtUtils.loadUUID(id), 0));
    }
}
