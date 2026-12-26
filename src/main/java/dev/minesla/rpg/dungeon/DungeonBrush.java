package dev.minesla.rpg.dungeon;

import dev.minesla.rpg.boss.BossKind;
import dev.minesla.rpg.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Coloca blocos em volta de um centro, sempre dentro do chunk que está sendo gerado. */
final class DungeonBrush {
    final DungeonTheme.Palette palette;
    private final WorldGenLevel level;
    private final BoundingBox box;
    private final BlockPos center;
    private final DungeonTheme theme;
    private final long seed;
    /** Falso nas salas sem luta, que têm os mesmos móveis das outras, mas quase nunca um baú. */
    boolean hasChests = true;

    DungeonBrush(WorldGenLevel level, BoundingBox box, BlockPos center, DungeonTheme theme, long seed) {
        this.level = level;
        this.box = box;
        this.center = center;
        this.theme = theme;
        this.palette = theme.palette;
        this.seed = seed;
    }

    /** De 0 a 1, sempre o mesmo para a mesma posição da mesma peça. */
    double noise(int x, int y, int z) {
        long hash = seed ^ x * 0x9E3779B97F4A7C15L ^ y * 0xC2B2AE3D27D4EB4FL ^ z * 0x165667B19E3779F9L;
        hash = (hash ^ hash >>> 31) * 0xBF58476D1CE4E5B9L;
        hash = (hash ^ hash >>> 27) * 0x94D049BB133111EBL;
        return ((hash ^ hash >>> 31) >>> 11) * 0x1.0p-53;
    }

    void set(int x, int y, int z, BlockState state) {
        BlockPos pos = center.offset(x, y, z);
        if (box.isInside(pos)) {
            level.setBlock(pos, state, Block.UPDATE_CLIENTS);
            if (!state.getFluidState().isEmpty()) {
                level.scheduleTick(pos, state.getFluidState().getType(), 0);
            }
        }
    }

    /** Só para a peça que sabe que está em um mundo já pronto: o bloco que existe ali agora. */
    BlockState at(int x, int y, int z) {
        BlockPos pos = center.offset(x, y, z);
        return box.isInside(pos) ? level.getBlockState(pos) : Blocks.AIR.defaultBlockState();
    }

    void set(int x, int y, int z, Block block) {
        set(x, y, z, block.defaultBlockState());
    }

    void air(int x, int y, int z) {
        set(x, y, z, Blocks.AIR);
    }

    void wall(int x, int y, int z) {
        double noise = noise(x, y, z);
        set(x, y, z, noise < 0.7 ? palette.wall() : noise < 0.88 ? palette.wallAlt() : palette.wallBroken());
    }

    void floor(int x, int y, int z) {
        set(x, y, z, noise(x, y, z) < 0.88 ? palette.floor() : palette.floorAlt());
    }

    void door(int x, int y, int z, boolean frame) {
        set(x, y, z, frame ? palette.accent() : Blocks.AIR);
    }

    /** Desce até encontrar terreno firme. */
    void foundation(int x, int y, int z, int depth) {
        for (int i = 0; i < depth; i++) {
            BlockPos pos = center.offset(x, y - i, z);
            if (!box.isInside(pos) || level.getBlockState(pos).blocksMotion()) {
                return;
            }
            wall(x, y - i, z);
        }
    }

    /** Degrau de meio bloco. {@code step} 1 fica a meio bloco do chão, 2 a um bloco. */
    void halfStep(int x, int z, int step) {
        int y = Math.floorDiv(step - 1, 2);
        set(x, y, z, palette.slab().defaultBlockState().setValue(SlabBlock.TYPE, Math.floorMod(step, 2) == 1 ? SlabType.BOTTOM : SlabType.DOUBLE));
    }

    boolean hangs(Block light) {
        return light instanceof LanternBlock;
    }

    void lantern(int x, int y, int z) {
        set(x, y, z, palette.light().defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /** Luz apoiada em cima de um bloco. */
    void lamp(int x, int y, int z) {
        set(x, y, z, palette.light());
    }

    /** Luz em bloco inteiro, para embutir em colunas. */
    Block solidLight() {
        return hangs(palette.light()) ? Blocks.SEA_LANTERN : palette.light();
    }

    void prop(int x, int y, int z, RandomSource random) {
        // Detritos ancestrais e afins são raros: o resto da pilha é parede comum.
        boolean valuable = palette.prop() == Blocks.ANCIENT_DEBRIS;
        set(x, y, z, valuable && random.nextInt(24) != 0 ? Blocks.CHISELED_POLISHED_BLACKSTONE : palette.prop());
    }

    void rubble(RandomSource random, int count) {
        for (int i = 0; i < count; i++) {
            int x = random.nextInt(11) - 5;
            int z = random.nextInt(11) - 5;
            if (Math.abs(x) > 1 && Math.abs(z) > 1) {
                set(x, 0, z, random.nextBoolean() ? palette.slab() : palette.wallBroken());
            }
        }
    }

    void chest(int x, int y, int z, RandomSource random, boolean treasure) {
        // O sorteio roda sempre, para os outros chunks da mesma peça ficarem iguais.
        Direction facing = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        long lootSeed = random.nextLong();
        BlockPos pos = center.offset(x, y, z);
        if (hasChests && box.isInside(pos)) {
            set(x, y, z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing));
            RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(lootSeed), pos, theme.loot(treasure));
        }
    }

    /** O baú da sala do boss: fica trancado, porque o que há nele aparece na tela depois da fuga. */
    void lockedChest(int x, int y, int z) {
        BlockPos pos = center.offset(x, y, z);
        if (box.isInside(pos)) {
            set(x, y, z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST));
            if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
                CompoundTag tag = new CompoundTag();
                tag.putString("Lock", "minesla:" + seed);
                tag.putString("CustomName", "{\"translate\":\"container.minesla.boss_chest\"}");
                chest.loadWithComponents(tag, level.registryAccess());
            }
        }
    }

    /** Gerador de mobs, só nas ruínas. Nas dungeons, quem chama os mobs é o selo de cada sala. */
    void spawner(int x, int y, int z, RandomSource random) {
        if (theme.boss != null) {
            return;
        }
        int mob = random.nextInt(theme.mobs.size());
        BlockPos pos = center.offset(x, y, z);
        if (box.isInside(pos)) {
            set(x, y, z, Blocks.SPAWNER);
            if (level.getBlockEntity(pos) instanceof SpawnerBlockEntity spawner) {
                spawner.setEntityId(theme.mobs.get(mob), RandomSource.create(seed));
            }
        }
    }

    void seal(RoomShape shape, boolean treasure) {
        BlockPos pos = center.below();
        if (box.isInside(pos)) {
            set(0, -1, 0, ModBlocks.SEAL.get());
            if (level.getBlockEntity(pos) instanceof SealBlockEntity seal) {
                seal.configure(shape, theme, treasure);
            }
        }
    }

    void altar(BossKind boss, int radius, int height) {
        BlockPos pos = center.below();
        if (box.isInside(pos)) {
            set(0, -1, 0, ModBlocks.ALTAR.get());
            if (level.getBlockEntity(pos) instanceof AltarBlockEntity altar) {
                altar.configure(boss, radius, height);
            }
        }
    }
}
