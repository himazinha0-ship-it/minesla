package dev.minesla.rpg.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;

/** O que é só das dungeons de missão: o enfeite de cada tema, a sala do boss vestida e o terreno diante da entrada. */
final class QuestDecor {
    private static final int CEILING = 7;
    private static final int ARENA_CEILING = 14;
    private static final int ARENA_WALL = 15;

    private QuestDecor() {}

    /** Miudezas no chão, junto das paredes, e pendendo do teto. */
    static void trim(DungeonBrush brush, DungeonTheme theme) {
        Block floor = switch (theme) {
            case RUSTED_MINE -> Blocks.COBBLESTONE_SLAB;
            case GOBLIN_DEN, CONDEMNED_PRISON -> Blocks.BONE_BLOCK;
            case ROTTEN_GARDEN -> Blocks.RED_MUSHROOM;
            case FROZEN_VAULT -> Blocks.SNOW;
            case SILK_NEST -> Blocks.COBWEB;
            case IRON_ARSENAL -> Blocks.IRON_BARS;
            case SUNKEN_TEMPLE -> Blocks.SEA_PICKLE;
            case STORM_CITADEL -> Blocks.LIGHTNING_ROD;
            case CRIMSON_MANOR -> Blocks.RED_CANDLE;
            case CLOCKWORK_RELIQUARY -> Blocks.WAXED_COPPER_GRATE;
            default -> Blocks.AMETHYST_CLUSTER;
        };
        Block hanging = switch (theme) {
            case GOBLIN_DEN, SILK_NEST -> Blocks.COBWEB;
            case ROTTEN_GARDEN -> Blocks.HANGING_ROOTS;
            case FROZEN_VAULT -> Blocks.BLUE_ICE;
            case SUNKEN_TEMPLE -> Blocks.PRISMARINE_WALL;
            case ECLIPSE_SANCTUM -> Blocks.END_ROD;
            default -> Blocks.CHAIN;
        };
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                int ring = Math.max(Math.abs(x), Math.abs(z));
                boolean way = Math.abs(x) <= 2 || Math.abs(z) <= 2;
                if (ring >= 5 && !way && Math.min(Math.abs(x), Math.abs(z)) < 5 && brush.noise(x, 40, z) < 0.3) {
                    brush.set(x, 0, z, lit(floor));
                }
                if (ring < 6 && brush.noise(x, 41, z) < 0.07) {
                    int length = 1 + (int) (brush.noise(x, 42, z) * 2);
                    for (int i = 1; i <= (hanging == Blocks.CHAIN ? length : 1); i++) {
                        brush.set(x, CEILING - i, z, hanging);
                    }
                }
            }
        }
        if (theme == DungeonTheme.RUSTED_MINE) {
            for (int x = -6; x <= 6; x++) {
                if (x != 0) {
                    brush.set(x, 0, 0, Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE,
                            RailShape.EAST_WEST));
                }
            }
        }
    }

    private static BlockState lit(Block block) {
        BlockState state = block.defaultBlockState();
        return state.hasProperty(CandleBlock.LIT) && state.hasProperty(CandleBlock.CANDLES)
                ? state.setValue(CandleBlock.LIT, true).setValue(CandleBlock.CANDLES, 3) : state;
    }

    /** Quatro peças do tema nos cantos e um baú. */
    static void room(DungeonBrush brush, DungeonTheme theme, RandomSource random) {
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                piece(brush, theme, sx * 4, sz * 4, false);
            }
        }
        brush.chest(-2, 0, 5, random, false);
    }

    /** Peças grandes nos quatro cantos, o emblema sobre o trono e o baú trancado ao lado dele. */
    static void arena(DungeonBrush brush, DungeonTheme theme) {
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                piece(brush, theme, sx * 13, sz * 13, true);
            }
        }
        for (int z = -4; z <= 4; z++) {
            for (int y = -4; y <= 4; y++) {
                double distance = Math.sqrt(z * z + y * y);
                if (distance < 4.4) {
                    boolean mark = theme == DungeonTheme.CLOCKWORK_RELIQUARY && (z == 0 && y >= 0 || y == 0 && z >= 0 && z <= 2);
                    brush.set(ARENA_WALL, 9 + y, z, distance > 3.4 ? brush.palette.accent() : mark ? Blocks.BLACK_CONCRETE : heart(theme, distance));
                }
            }
        }
        // Um tapete da porta ao altar mostra o caminho, na ida e na fuga.
        for (int x = -ARENA_WALL; x <= -5; x++) {
            for (int z = -1; z <= 1; z++) {
                brush.set(x, -1, z, z == 0 ? brush.palette.floorAlt() : brush.palette.accent());
            }
        }
        brush.lockedChest(13, 0, -4);
    }

    private static Block heart(DungeonTheme theme, double distance) {
        return switch (theme) {
            case ECLIPSE_SANCTUM -> distance < 2.5 ? Blocks.BLACK_CONCRETE : Blocks.OCHRE_FROGLIGHT;
            case CLOCKWORK_RELIQUARY -> Blocks.SMOOTH_QUARTZ;
            case CRIMSON_MANOR, IRON_ARSENAL -> distance < 1.5 ? Blocks.GILDED_BLACKSTONE : Blocks.RED_CONCRETE;
            case STORM_CITADEL -> distance < 1.5 ? Blocks.OCHRE_FROGLIGHT : Blocks.BLUE_CONCRETE;
            case SUNKEN_TEMPLE -> distance < 1.5 ? Blocks.SEA_LANTERN : Blocks.WARPED_PLANKS;
            case SILK_NEST -> distance < 1.5 ? Blocks.RED_CONCRETE : Blocks.BLACK_CONCRETE;
            case FROZEN_VAULT -> distance < 1.5 ? Blocks.SEA_LANTERN : Blocks.LIGHT_BLUE_CONCRETE;
            case CONDEMNED_PRISON -> distance < 1.5 ? Blocks.CHISELED_DEEPSLATE : Blocks.BONE_BLOCK;
            case ROTTEN_GARDEN -> distance < 1.5 ? Blocks.SHROOMLIGHT : Blocks.BROWN_MUSHROOM_BLOCK;
            case GOBLIN_DEN -> distance < 1.5 ? Blocks.BONE_BLOCK : Blocks.GREEN_TERRACOTTA;
            default -> distance < 1.5 ? Blocks.SHROOMLIGHT : Blocks.CUT_COPPER;
        };
    }

    /** O objeto que marca cada dungeon: monte de minério, cogumelo gigante, jaula, engrenagem. {@code big} na sala do boss. */
    private static void piece(DungeonBrush brush, DungeonTheme theme, int cx, int cz, boolean big) {
        int r = big ? 2 : 1;
        int roof = big ? ARENA_CEILING : CEILING;
        int tall = big ? 9 : 4;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int x = cx + dx;
                int z = cz + dz;
                int ring = Math.max(Math.abs(dx), Math.abs(dz));
                boolean corner = Math.abs(dx) == r && Math.abs(dz) == r;
                double noise = brush.noise(x, 50, z);
                switch (theme) {
                    case RUSTED_MINE, GOBLIN_DEN -> {
                        // Um monte: minério na mina, comida e ossos no covil.
                        boolean mine = theme == DungeonTheme.RUSTED_MINE;
                        int high = (int) ((r + 1 - ring) * 1.2 + noise * 1.6);
                        for (int y = 0; y < high; y++) {
                            double pick = brush.noise(x, y + 60, z);
                            brush.set(x, y, z, mine ? pick < 0.45 ? Blocks.COBBLESTONE : pick < 0.8 ? Blocks.COAL_ORE : Blocks.COPPER_ORE
                                    : pick < 0.45 ? Blocks.HAY_BLOCK : pick < 0.7 ? Blocks.BONE_BLOCK : Blocks.PUMPKIN);
                        }
                        if (ring == 0) {
                            brush.set(x, high, z, mine ? Blocks.LANTERN : Blocks.SKELETON_SKULL);
                        }
                    }
                    case ROTTEN_GARDEN -> {
                        if (ring == 0) {
                            for (int y = 0; y < tall; y++) {
                                brush.set(x, y, z, Blocks.MUSHROOM_STEM);
                            }
                        }
                        if (!corner || !big) {
                            brush.set(x, tall, z, Blocks.RED_MUSHROOM_BLOCK);
                            if (ring == r && big) {
                                brush.set(x, tall - 1, z, noise < 0.25 ? Blocks.SHROOMLIGHT : Blocks.RED_MUSHROOM_BLOCK);
                            }
                        }
                    }
                    case CONDEMNED_PRISON -> {
                        int high = big ? 5 : 3;
                        for (int y = 0; y < high; y++) {
                            if (corner) {
                                brush.set(x, y, z, Blocks.CHISELED_DEEPSLATE);
                            } else if (ring == r) {
                                brush.set(x, y, z, Blocks.IRON_BARS);
                            }
                        }
                        brush.set(x, high, z, Blocks.DEEPSLATE_TILE_SLAB);
                        if (ring == 0) {
                            brush.set(x, 0, z, Blocks.BONE_BLOCK);
                            brush.set(x, 1, z, Blocks.SKELETON_SKULL);
                            for (int y = high + 1; y < roof; y++) {
                                brush.set(x, y, z, Blocks.CHAIN);
                            }
                        }
                    }
                    case FROZEN_VAULT -> {
                        int high = (int) (tall * (1 - ring / (r + 0.6)) + noise * 2);
                        for (int y = 0; y < high; y++) {
                            brush.set(x, y, z, y > high - 3 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE);
                        }
                    }
                    case SILK_NEST -> {
                        // Casulo pendurado no teto por um fio.
                        int low = big ? 4 : 2;
                        int length = big ? 5 : 3;
                        for (int y = low; y < low + length; y++) {
                            boolean end = y == low || y == low + length - 1;
                            if (ring == 0 || ring == 1 && !end && !(Math.abs(dx) == 1 && Math.abs(dz) == 1 && !big)) {
                                brush.set(x, y, z, brush.noise(x, y, z) < 0.15 ? Blocks.BONE_BLOCK : Blocks.WHITE_WOOL);
                            } else if (brush.noise(x, y + 9, z) < 0.3) {
                                brush.set(x, y, z, Blocks.COBWEB);
                            }
                        }
                        if (ring == 0) {
                            for (int y = low + length; y < roof; y++) {
                                brush.set(x, y, z, Blocks.COBWEB);
                            }
                        }
                    }
                    case IRON_ARSENAL -> {
                        int high = corner ? 1 : noise < 0.3 ? 0 : ring == 0 ? 2 : 1;
                        Block[] rack = {Blocks.SMITHING_TABLE, Blocks.TARGET, Blocks.STONECUTTER, Blocks.GRINDSTONE, Blocks.CHISELED_TUFF_BRICKS};
                        for (int y = 0; y < high; y++) {
                            brush.set(x, y, z, ring == 0 ? Blocks.CHISELED_TUFF_BRICKS : rack[(int) (brush.noise(x, y + 70, z) * rack.length)]);
                        }
                        if (ring == 0) {
                            for (int y = 2; y < (big ? 7 : 4); y++) {
                                brush.set(x, y, z, Blocks.IRON_BARS);
                            }
                            brush.set(x, big ? 7 : 4, z, Blocks.RED_WOOL);
                        } else if (big && dx == 0 && Math.abs(dz) == 1) {
                            for (int y = 4; y < 7; y++) {
                                brush.set(x, y, z, y == 5 ? Blocks.BLACK_WOOL : Blocks.RED_WOOL);
                            }
                        }
                    }
                    case SUNKEN_TEMPLE -> {
                        if (ring == r) {
                            brush.set(x, 0, z, Blocks.CUT_SANDSTONE);
                            if (corner) {
                                for (int y = 1; y < (big ? 5 : 3); y++) {
                                    brush.set(x, y, z, Blocks.PRISMARINE_WALL);
                                }
                                brush.set(x, big ? 5 : 3, z, Blocks.SEA_LANTERN);
                            }
                        } else {
                            brush.set(x, 0, z, Blocks.WATER);
                        }
                    }
                    case STORM_CITADEL -> {
                        int high = corner ? 1 : ring == 0 ? tall : tall - 2 - ring * 2;
                        for (int y = 0; y < high; y++) {
                            brush.set(x, y, z, ring == 0 && y % 3 == 2 ? Blocks.OCHRE_FROGLIGHT : y % 3 == 0 ? Blocks.WAXED_CHISELED_COPPER : Blocks.WAXED_CUT_COPPER);
                        }
                        if (ring == 0) {
                            brush.set(x, high, z, Blocks.LIGHTNING_ROD);
                        }
                    }
                    case CRIMSON_MANOR -> {
                        // Caixão de pé entre velas.
                        if (Math.abs(dz) <= 1 && dx == 0) {
                            int high = big ? 5 : 3;
                            for (int y = 0; y < high; y++) {
                                brush.set(x, y, z, dz == 0 ? y == high - 2 ? Blocks.GILDED_BLACKSTONE : Blocks.RED_WOOL : Blocks.DARK_OAK_LOG);
                            }
                            brush.set(x, high, z, Blocks.DARK_OAK_SLAB);
                        } else if (corner) {
                            brush.set(x, 0, z, Blocks.POLISHED_BLACKSTONE_WALL);
                            brush.set(x, 1, z, lit(Blocks.RED_CANDLE));
                        }
                    }
                    case CLOCKWORK_RELIQUARY -> { }
                    default -> {
                        int high = ring == 0 ? tall : corner ? 1 : 2;
                        for (int y = 0; y < high; y++) {
                            brush.set(x, y, z, ring > 0 ? Blocks.OBSIDIAN : y % 4 == 3 ? Blocks.CRYING_OBSIDIAN : Blocks.POLISHED_BLACKSTONE_BRICKS);
                        }
                        if (ring == 0) {
                            brush.set(x, high, z, Blocks.GILDED_BLACKSTONE);
                            brush.set(x, high + 1, z, Blocks.END_ROD);
                        }
                    }
                }
            }
        }
        if (theme == DungeonTheme.CLOCKWORK_RELIQUARY) {
            gear(brush, cx, big ? 5 : 2, cz, big ? 2.6 : 1.6);
        }
    }

    /** Engrenagem de pé, com dentes. */
    private static void gear(DungeonBrush brush, int cx, int cy, int cz, double radius) {
        int reach = Mth.ceil(radius) + 1;
        for (int dy = -reach; dy <= reach; dy++) {
            for (int dz = -reach; dz <= reach; dz++) {
                double distance = Math.sqrt(dy * dy + dz * dz);
                boolean tooth = distance <= radius + 1 && (dy == 0 || dz == 0 || Math.abs(dy) == Math.abs(dz));
                if ((distance <= radius || tooth) && distance > 0.9 && cy + dy >= 0 && Math.abs(cz + dz) <= ARENA_WALL) {
                    brush.set(cx, cy + dy, cz + dz, tooth ? Blocks.WAXED_EXPOSED_CUT_COPPER : Blocks.WAXED_CUT_COPPER);
                }
            }
        }
        for (int y = 0; y <= cy; y++) {
            brush.set(cx, y, cz, y == cy ? Blocks.OCHRE_FROGLIGHT : Blocks.POLISHED_BLACKSTONE_BRICKS);
        }
    }

    /** Clareira plana a oeste da entrada, com um caminho e duas lanternas. É por ali que o jogador escapa. */
    static void porch(DungeonBrush brush) {
        for (int x = -7; x <= 7; x++) {
            for (int z = -7; z <= 7; z++) {
                double away = Math.max(Math.abs(x + 1.0), Math.abs(z)) + brush.noise(x, 0, z) * 1.4;
                boolean path = Math.abs(z) + brush.noise(x, 2, z) < 2.4;
                if (away > 7.4 && !path) {
                    continue;
                }
                // O chão da própria região, para a clareira não destoar do bioma.
                BlockState top = Blocks.GRASS_BLOCK.defaultBlockState();
                for (int y = 9; y >= -9; y--) {
                    BlockState found = brush.at(x, y, z);
                    if (found.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)
                            && !found.is(BlockTags.LOGS)) {
                        top = found;
                        break;
                    }
                }
                double noise = brush.noise(x, 1, z);
                brush.set(x, -1, z, path ? noise < 0.5 ? Blocks.COARSE_DIRT.defaultBlockState() : brush.palette.wallBroken().defaultBlockState() : top);
                for (int y = 0; y <= 9; y++) {
                    brush.air(x, y, z);
                }
                brush.foundation(x, -2, z, 8);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            brush.set(0, 0, side * 4, brush.palette.wall());
            brush.set(0, 1, side * 4, brush.palette.accent());
            brush.set(0, 2, side * 4, brush.palette.light() instanceof LanternBlock ? brush.palette.light() : brush.solidLight());
        }
    }
}
