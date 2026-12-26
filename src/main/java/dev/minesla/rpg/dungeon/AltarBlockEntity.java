package dev.minesla.rpg.dungeon;

import dev.minesla.rpg.boss.BossEntity;
import dev.minesla.rpg.boss.BossKind;
import dev.minesla.rpg.boss.BossMoves;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.registry.ModBlocks;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/** Conduz a luta: chama o boss, fecha a sala, e reabre quando ele cai ou quando não sobra ninguém. */
public final class AltarBlockEntity extends BlockEntity {
    private enum State { WAITING, WAKING, FIGHTING, DEFEATED }

    /** Tempo para o resto do grupo entrar antes de a sala fechar. */
    private static final int WAKE_TICKS = 60;
    private static final int EMPTY_TICKS = 60;
    /** Quem está a menos disto da parede ainda não entrou de verdade. */
    private static final double ENTRY_MARGIN = 2.5;

    private State state = State.WAITING;
    private BossKind kind = BossKind.TOMB_KING;
    private int radius = 15;
    private int height = 14;
    private int timer;
    private @Nullable UUID boss;

    public AltarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.ALTAR_ENTITY.get(), pos, state);
    }

    /** O espaço livre da sala: {@code radius} blocos para cada lado do altar, a partir do chão. */
    public static AABB arena(BlockPos altar, double radius, double height) {
        // Vale para o raio em blocos (15) e para metade da largura da caixa (15,5).
        double half = Math.floor(radius) + 0.5;
        return new AABB(altar.getX() + 0.5 - half, altar.getY() + 1, altar.getZ() + 0.5 - half,
                altar.getX() + 0.5 + half, altar.getY() + 1 + height, altar.getZ() + 0.5 + half);
    }

    public void configure(BossKind kind, int radius, int height) {
        this.kind = kind;
        this.radius = radius;
        this.height = height;
        setChanged();
    }

    public AABB arena() {
        return arena(worldPosition, radius, height);
    }

    public boolean isFighting() {
        return state == State.FIGHTING;
    }

    public boolean isDefeated() {
        return state == State.DEFEATED;
    }

    static void tick(Level level, BlockPos pos, BlockState blockState, AltarBlockEntity altar) {
        altar.tick((ServerLevel) level);
    }

    private void tick(ServerLevel level) {
        if (state == State.DEFEATED) {
            return;
        }
        Arenas.protect(level, worldPosition, arena().inflate(2));
        AABB inside = state == State.WAITING ? arena().inflate(-ENTRY_MARGIN, 0, -ENTRY_MARGIN) : arena().inflate(0.5);
        List<ServerPlayer> players = level.getPlayers(player -> player.isAlive() && player.canBeSeenAsEnemy()
                && inside.contains(player.position()));
        switch (state) {
            case WAITING -> {
                if (!players.isEmpty()) {
                    enter(State.WAKING);
                    sound(level, SoundEvents.BELL_RESONATE, 0.6F);
                }
            }
            case WAKING -> {
                if (players.isEmpty()) {
                    enter(State.WAITING);
                } else if (++timer >= WAKE_TICKS) {
                    start(level);
                }
            }
            case FIGHTING -> {
                timer = players.isEmpty() || boss == null || level.getEntity(boss) == null ? timer + 1 : 0;
                if (timer >= EMPTY_TICKS) {
                    end(level, State.WAITING);
                }
            }
            case DEFEATED -> { }
        }
    }

    private void enter(State next) {
        state = next;
        timer = 0;
        setChanged();
    }

    private void start(ServerLevel level) {
        BossEntity entity = ModEntities.BOSSES.get(kind).get().create(level);
        if (entity == null) {
            return;
        }
        double up = kind == BossKind.ASTRAL_SERPENT ? 6 : 1;
        entity.moveTo(worldPosition.getX() + 0.5, worldPosition.getY() + up, worldPosition.getZ() + 0.5, 90, 0);
        entity.bindTo(worldPosition, arena());
        entity.finalizeSpawn(level, level.getCurrentDifficultyAt(worldPosition), MobSpawnType.STRUCTURE, null);
        level.addFreshEntity(entity);
        boss = entity.getUUID();
        enter(State.FIGHTING);
        seal(level, true);
        sound(level, SoundEvents.END_PORTAL_SPAWN, 0.8F);
    }

    /** Chamado pelo boss ao morrer. */
    public void bossDefeated() {
        if (level instanceof ServerLevel server && state == State.FIGHTING) {
            end(server, State.DEFEATED);
            Arenas.release(server, worldPosition);
            server.setBlockAndUpdate(worldPosition, getBlockState().setValue(AltarBlock.LIT, false));
            sound(server, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1);
        }
    }

    private void end(ServerLevel level, State next) {
        if (next != State.DEFEATED && boss != null && level.getEntity(boss) instanceof BossEntity entity) {
            entity.discard();
        }
        level.getEntitiesOfClass(Mob.class, arena().inflate(4), BossMoves::isMinion).forEach(Mob::discard);
        boss = null;
        seal(level, false);
        enter(next);
    }

    /** Gasta um Núcleo Arcano para enfrentar o boss de novo. */
    public boolean rekindle() {
        if (state != State.DEFEATED || kind.isQuest() || level == null || level.isClientSide) {
            return false;
        }
        enter(State.WAITING);
        level.setBlockAndUpdate(worldPosition, getBlockState().setValue(AltarBlock.LIT, true));
        return true;
    }

    /** Fecha com barreiras todo vão na casca da sala, seja porta, janela ou céu aberto; ou tira todas. */
    private void seal(ServerLevel level, boolean close) {
        BlockState barrier = ModBlocks.ARENA_BARRIER.get().defaultBlockState();
        BlockPos low = worldPosition.offset(-radius - 1, 0, -radius - 1);
        BlockPos high = worldPosition.offset(radius + 1, height + 1, radius + 1);
        for (BlockPos pos : BlockPos.betweenClosed(low, high)) {
            boolean shell = pos.getX() == low.getX() || pos.getX() == high.getX() || pos.getY() == low.getY()
                    || pos.getY() == high.getY() || pos.getZ() == low.getZ() || pos.getZ() == high.getZ();
            if (!shell) {
                continue;
            }
            BlockState found = level.getBlockState(pos);
            if (close && !found.is(barrier.getBlock()) && found.getCollisionShape(level, pos).isEmpty() && !found.hasBlockEntity()) {
                level.setBlock(pos, barrier, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            } else if (!close && found.is(barrier.getBlock())) {
                level.removeBlock(pos, false);
            }
        }
    }

    private void sound(ServerLevel level, SoundEvent sound, float pitch) {
        level.playSound(null, worldPosition, sound, SoundSource.HOSTILE, 2.0F, pitch);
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
        tag.putString("Boss", kind.name());
        tag.putInt("Radius", radius);
        tag.putInt("Height", height);
        if (boss != null) {
            tag.putUUID("BossId", boss);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains("Boss")) {
            return;
        }
        state = State.valueOf(tag.getString("State"));
        kind = BossKind.valueOf(tag.getString("Boss"));
        radius = Mth.clamp(tag.getInt("Radius"), 4, 24);
        height = Mth.clamp(tag.getInt("Height"), 4, 24);
        boss = tag.hasUUID("BossId") ? tag.getUUID("BossId") : null;
    }
}
