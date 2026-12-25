package dev.minesla.rpg.combat.skill;

import dev.minesla.rpg.registry.ModGameRules;
import dev.minesla.rpg.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import org.jetbrains.annotations.Nullable;

/** Destruição de blocos pelas habilidades, com todas as proteções em um só lugar. */
public final class TerrainBreaker {
    /** Pedra-profunda tem dureza 3; obsidiana, 50. */
    private static final float MAX_HARDNESS = 3.0F;
    private static final int MAX_DEBRIS = 14;
    private static final int GROUND_SEARCH = 4;

    private TerrainBreaker() {}

    /** O bloco sólido mais próximo abaixo do ponto, ou {@code null} se ele estiver no ar. */
    static @Nullable BlockPos groundBelow(Level level, Vec3 point) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(point.x, point.y + 1, point.z).mutable();
        for (int i = 0; i <= GROUND_SEARCH; i++, pos.move(0, -1, 0)) {
            if (level.getBlockState(pos).blocksMotion()) {
                return pos.immutable();
            }
        }
        return null;
    }

    /** Arranca os blocos da superfície até {@code breakRadius} e deixa rachados os que ficam até {@code crackRadius}. */
    static void crater(ServerPlayer player, BlockPos center, double breakRadius, double crackRadius) {
        ServerLevel level = player.serverLevel();
        RandomSource random = level.random;
        int reach = (int) Math.ceil(crackRadius);
        int debris = 0;
        for (BlockPos column : BlockPos.betweenClosed(center.offset(-reach, 0, -reach), center.offset(reach, 0, reach))) {
            // Borda irregular, para a cratera não parecer um círculo perfeito.
            double distance = Math.sqrt(column.distSqr(center)) + random.nextDouble() * 0.8 - 0.4;
            BlockPos pos = distance > crackRadius ? null : surface(level, column);
            if (pos == null) {
                continue;
            }
            if (distance > breakRadius) {
                crack(level, pos, distance, breakRadius, crackRadius);
            } else if (canBreak(player, pos)) {
                BlockState state = level.getBlockState(pos);
                drop(player, pos, state);
                if (debris < MAX_DEBRIS && level.getBlockState(pos.above()).isAir()) {
                    debris++;
                    throwUp(level, pos, state, center);
                } else {
                    level.destroyBlock(pos, false, player);
                }
            }
        }
    }

    /** Corta o que não oferece resistência: grama, flores, folhas e teias. */
    static void cutPlants(ServerPlayer player, BlockPos center, int radius) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, 0, -radius), center.offset(radius, 2, radius))) {
            BlockState state = player.level().getBlockState(pos);
            boolean soft = state.is(BlockTags.LEAVES) || state.is(BlockTags.SWORD_EFFICIENT)
                    || state.is(BlockTags.REPLACEABLE_BY_TREES) || state.is(Blocks.COBWEB);
            if (soft && state.getFluidState().isEmpty() && pos.distSqr(center) <= radius * radius + 1
                    && canBreak(player, pos)) {
                drop(player, pos, state);
                player.serverLevel().destroyBlock(pos, false, player);
            }
        }
    }

    private static @Nullable BlockPos surface(Level level, BlockPos column) {
        for (int dy = 1; dy >= -1; dy--) {
            BlockPos pos = column.above(dy);
            if (level.getBlockState(pos).blocksMotion() && !level.getBlockState(pos.above()).blocksMotion()) {
                return pos;
            }
        }
        return null;
    }

    private static boolean canBreak(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        BlockState state = level.getBlockState(pos);
        float hardness = state.getDestroySpeed(level, pos);
        return level.getGameRules().getBoolean(ModGameRules.SKILLS_BREAK_BLOCKS)
                && !state.isAir() && hardness >= 0 && hardness <= MAX_HARDNESS
                && !state.hasBlockEntity() && !state.is(ModTags.SKILL_IMMUNE)
                && player.mayBuild() && level.mayInteract(player, pos)
                // Evento padrão de quebra: é por ele que mods de proteção de terreno dizem não.
                && !CommonHooks.fireBlockBreak(level, player.gameMode.getGameModeForPlayer(), player, pos, state)
                        .isCanceled();
    }

    /** Pedra cai como pedregulho mesmo sem picareta: destruir o chão não pode sumir com os blocos. */
    private static void drop(ServerPlayer player, BlockPos pos, BlockState state) {
        if (!player.getAbilities().instabuild) {
            Block.dropResources(state, player.serverLevel(), pos, null, player, ItemStack.EMPTY);
        }
    }

    private static void crack(ServerLevel level, BlockPos pos, double distance, double from, double to) {
        int stage = (int) Math.clamp(8 * (1 - (distance - from) / (to - from)), 1, 8);
        // O número identifica a rachadura. Negativo, para nunca coincidir com o de um jogador minerando.
        level.destroyBlockProgress(-1 - (pos.hashCode() & 0x7FFFFFF), pos, stage);
    }

    private static void throwUp(ServerLevel level, BlockPos pos, BlockState state, BlockPos center) {
        FallingBlockEntity block = FallingBlockEntity.fall(level, pos, state);
        block.disableDrop();
        Vec3 away = Vec3.atLowerCornerOf(pos.subtract(center)).normalize();
        RandomSource random = level.random;
        block.setDeltaMovement(away.x * 0.16 + random.nextGaussian() * 0.04, 0.35 + random.nextDouble() * 0.25,
                away.z * 0.16 + random.nextGaussian() * 0.04);
    }
}
