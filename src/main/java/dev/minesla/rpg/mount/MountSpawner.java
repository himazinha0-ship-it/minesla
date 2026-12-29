package dev.minesla.rpg.mount;

import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.kingdom.KingdomEvents;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.KingdomBiome;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Faz as montarias selvagens aparecerem perto de quem anda pelo reino delas. Fica fora dos biomas de propósito: animais só nascem de verdade em
 * chunks novos, e os mundos que já existem ficariam sem nenhuma.
 */
public final class MountSpawner {
    private static final int EVERY_TICKS = 20 * 60;
    private static final float CHANCE = 0.4F;
    /** Quem já tem uma daquela espécie encontra bem menos. */
    private static final float CHANCE_OWNED = 0.08F;
    private static final double ALONE = 128;
    private static final int TRIES = 12;
    /** A parte do End que é do reino. */
    private static final double KINGDOM = 1000;

    private MountSpawner() {}

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % EVERY_TICKS == EVERY_TICKS - 1 && !player.isSpectator()
                && player.level().getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) {
            MountKind kind = kindAt(player.serverLevel(), player.blockPosition());
            boolean owned = kind != null && Stables.get(player).steeds().stream().anyMatch(each -> each.kind() == kind);
            if (kind != null && player.getRandom().nextFloat() < (owned ? CHANCE_OWNED : CHANCE)) {
                spawnNear(player, kind);
            }
        }
    }

    /** A montaria que vive ali, ou {@code null} em cidades e fora dos reinos. */
    public static @Nullable MountKind kindAt(ServerLevel level, BlockPos pos) {
        if (KingdomEvents.isCity(level, pos)) {
            return null;
        }
        if (level.dimension() == Level.NETHER) {
            return MountKind.MAGMA_SALAMANDER;
        }
        if (level.dimension() == Level.END) {
            return Mth.lengthSquared(pos.getX(), pos.getZ()) > KINGDOM * KINGDOM ? MountKind.VOID_RAY : null;
        }
        KingdomBiome biome = level.dimension() == Level.OVERWORLD ? KingdomBiome.of(level.getBiome(pos)) : null;
        if (biome == null || biome.isCity()) {
            return null;
        }
        Country country = biome.country();
        for (MountKind kind : MountKind.values()) {
            if (kind.country == country) {
                return kind;
            }
        }
        return null;
    }

    /** @return a montaria, ou {@code null} se já há uma por perto ou se faltou lugar */
    public static @Nullable Mount spawnNear(ServerPlayer player, MountKind kind) {
        ServerLevel level = player.serverLevel();
        if (!level.getEntitiesOfClass(Mount.class, AABB.ofSize(player.position(), ALONE * 2, 256, ALONE * 2), each -> !each.isOwned()).isEmpty()) {
            return null;
        }
        for (int i = 0; i < TRIES; i++) {
            double angle = player.getRandom().nextDouble() * Mth.TWO_PI;
            double distance = 28 + player.getRandom().nextDouble() * 28;
            BlockPos ground = ground(level, player, Mth.floor(player.getX() + Math.cos(angle) * distance), Mth.floor(player.getZ() + Math.sin(angle) * distance));
            if (ground == null || kindAt(level, ground) != kind) {
                continue;
            }
            Mount mount = ModEntities.MOUNTS.get(kind).get().create(level);
            mount.moveTo(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, player.getRandom().nextFloat() * 360, 0);
            if (!level.noCollision(mount)) {
                continue;
            }
            mount.finalizeSpawn(level, level.getCurrentDifficultyAt(ground), MobSpawnType.EVENT, null);
            level.addFreshEntity(mount);
            level.playSound(null, mount.blockPosition(), kind.voice, SoundSource.NEUTRAL, 4, kind.pitch);
            player.displayClientMessage(kind.text("near"), true);
            return mount;
        }
        return null;
    }

    private static @Nullable BlockPos ground(ServerLevel level, ServerPlayer player, int x, int z) {
        if (!level.isLoaded(new BlockPos(x, player.getBlockY(), z))) {
            return null;
        }
        if (level.dimension() != Level.NETHER) {
            BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            return top.getY() > level.getMinBuildHeight() && level.getFluidState(top.below()).isEmpty() ? top : null;
        }
        // No Nether o topo é o teto: procura o chão mais perto da altura do jogador.
        for (int step = 0; step < 48; step++) {
            BlockPos pos = new BlockPos(x, player.getBlockY() + (step % 2 == 0 ? step / 2 : -step / 2 - 1), z);
            BlockState below = level.getBlockState(pos.below());
            if (below.isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP) && level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above())) {
                return pos;
            }
        }
        return null;
    }
}
