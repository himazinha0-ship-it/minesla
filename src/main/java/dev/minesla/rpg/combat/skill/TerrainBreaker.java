package dev.minesla.rpg.combat.skill;

import dev.minesla.rpg.dungeon.Arenas;
import dev.minesla.rpg.registry.ModGameRules;
import dev.minesla.rpg.registry.ModTags;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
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
    public static @Nullable BlockPos groundBelow(Level level, Vec3 point) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(point.x, point.y + 1, point.z).mutable();
        for (int i = 0; i <= GROUND_SEARCH; i++, pos.move(0, -1, 0)) {
            if (level.getBlockState(pos).blocksMotion()) {
                return pos.immutable();
            }
        }
        return null;
    }

    /** Arranca os blocos da superfície até {@code breakRadius} e deixa rachados os que ficam até {@code crackRadius}. */
    public static void crater(ServerPlayer player, BlockPos center, double breakRadius, double crackRadius) {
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
    public static void cutPlants(ServerPlayer player, BlockPos center, int radius) {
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

    /** Abre um buraco redondo em qualquer direção, com alguns blocos voando. */
    public static void burst(ServerPlayer player, Vec3 at, double radius) {
        ServerLevel level = player.serverLevel();
        BlockPos center = BlockPos.containing(at);
        int reach = (int) Math.ceil(radius);
        int debris = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-reach, -reach, -reach), center.offset(reach, reach, reach))) {
            if (Vec3.atCenterOf(pos).distanceTo(at) > radius + level.random.nextDouble() * 0.5 || !canBreak(player, pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            drop(player, pos, state);
            if (debris < MAX_DEBRIS && state.blocksMotion() && level.random.nextInt(3) == 0) {
                debris++;
                throwUp(level, pos.immutable(), state, center);
            } else {
                level.destroyBlock(pos, false, player);
            }
        }
    }

    /** Arranca um bloco e o joga na direção de {@code toward}. */
    public static void tearOut(ServerPlayer player, BlockPos pos, Vec3 toward) {
        if (canBreak(player, pos)) {
            BlockState state = player.level().getBlockState(pos);
            drop(player, pos, state);
            FallingBlockEntity block = FallingBlockEntity.fall(player.level(), pos, state);
            block.disableDrop();
            block.setDeltaMovement(toward.subtract(Vec3.atCenterOf(pos)).scale(0.14).add(0, 0.3, 0));
        }
    }

    /** Põe fogo em parte do chão. {@code chance} vai de 0 a 1. */
    public static void ignite(ServerPlayer player, BlockPos center, double radius, double chance) {
        overSurface(player, center, radius, chance, (level, pos) -> {
            BlockPos above = pos.above();
            BlockState fire = BaseFireBlock.getState(level, above);
            if (level.isEmptyBlock(above) && fire.canSurvive(level, above)) {
                level.setBlockAndUpdate(above, fire);
            }
        });
    }

    /** Congela a água e cobre o chão de neve. A água volta quando o gelo derrete. */
    public static void freeze(ServerPlayer player, BlockPos center, double radius, double chance) {
        overSurface(player, center, radius, chance, (level, pos) -> {
            BlockPos above = pos.above();
            BlockState snow = Blocks.SNOW.defaultBlockState();
            if (level.isEmptyBlock(above) && snow.canSurvive(level, above)) {
                level.setBlockAndUpdate(above, snow);
            }
        });
        if (!allowed(player)) {
            return;
        }
        int reach = (int) Math.ceil(radius);
        Level level = player.level();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-reach, -2, -reach), center.offset(reach, 1, reach))) {
            if (level.getBlockState(pos).is(Blocks.WATER) && level.getFluidState(pos).isSource() && level.isEmptyBlock(pos.above())
                    && pos.distToCenterSqr(center.getX() + 0.5, pos.getY() + 0.5, center.getZ() + 0.5) <= radius * radius
                    && level.mayInteract(player, pos) && !Arenas.isProtected(level, pos)) {
                level.setBlockAndUpdate(pos, Blocks.FROSTED_ICE.defaultBlockState());
                level.scheduleTick(pos.immutable(), Blocks.FROSTED_ICE, 200 + level.random.nextInt(100));
            }
        }
    }

    private static void overSurface(ServerPlayer player, BlockPos center, double radius, double chance,
            BiConsumer<ServerLevel, BlockPos> change) {
        if (!allowed(player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        int reach = (int) Math.ceil(radius);
        for (BlockPos column : BlockPos.betweenClosed(center.offset(-reach, 0, -reach), center.offset(reach, 0, reach))) {
            if (column.distSqr(center) <= radius * radius && level.random.nextDouble() < chance) {
                BlockPos pos = surface(level, column);
                if (pos != null && level.mayInteract(player, pos) && !Arenas.isProtected(level, pos)) {
                    change.accept(level, pos);
                }
            }
        }
    }

    private static boolean allowed(ServerPlayer player) {
        return player.mayBuild() && player.serverLevel().getGameRules().getBoolean(ModGameRules.SKILLS_BREAK_BLOCKS);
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
        return allowed(player)
                && !state.isAir() && hardness >= 0 && hardness <= MAX_HARDNESS
                && !Arenas.isProtected(level, pos) && !state.hasBlockEntity() && !state.is(ModTags.SKILL_IMMUNE)
                && level.mayInteract(player, pos)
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
