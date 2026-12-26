package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.BossTests.later;
import static dev.minesla.rpg.test.BossTests.whenTicking;
import static dev.minesla.rpg.test.CombatTests.withFighter;
import static dev.minesla.rpg.test.StatTests.finish;

import dev.minesla.rpg.dungeon.AltarBlockEntity;
import dev.minesla.rpg.dungeon.Arenas;
import dev.minesla.rpg.dungeon.DungeonStructure;
import dev.minesla.rpg.dungeon.DungeonTheme;
import dev.minesla.rpg.dungeon.SealBlockEntity;
import dev.minesla.rpg.mob.DungeonMob;
import dev.minesla.rpg.registry.ModBlocks;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class RoomTests {
    private static final String PLATFORM = "platform";

    @GameTest(template = PLATFORM, batch = "salas1", timeoutTicks = 9000)
    public static void cryptRoomsLock(GameTestHelper helper) {
        everyRoom(helper, DungeonTheme.FORGOTTEN_CRYPT);
    }

    @GameTest(template = PLATFORM, batch = "salas2", timeoutTicks = 9000)
    public static void towerFloorsLock(GameTestHelper helper) {
        everyRoom(helper, DungeonTheme.ARCANE_TOWER);
    }

    @GameTest(template = PLATFORM, batch = "salas3", timeoutTicks = 9000)
    public static void forgeRoomsLock(GameTestHelper helper) {
        everyRoom(helper, DungeonTheme.INFERNAL_FORGE);
    }

    @GameTest(template = PLATFORM, batch = "salas4", timeoutTicks = 9000)
    public static void cathedralRoomsLock(GameTestHelper helper) {
        everyRoom(helper, DungeonTheme.CATHEDRAL_OF_ASHES);
    }

    @GameTest(template = PLATFORM, batch = "salas5", timeoutTicks = 9000)
    public static void sanctuaryRoomsLock(GameTestHelper helper) {
        everyRoom(helper, DungeonTheme.VOID_SANCTUARY);
    }

    @GameTest(template = PLATFORM, batch = "salas6", timeoutTicks = 9000)
    public static void observatoryFloorsLock(GameTestHelper helper) {
        everyRoom(helper, DungeonTheme.BROKEN_OBSERVATORY);
    }

    // Constrói uma dungeon de verdade

    private static void build(GameTestHelper helper, DungeonTheme theme, int away, Consumer<List<SealBlockEntity>> then) {
        ServerLevel level = helper.getLevel();
        BlockPos start = helper.absolutePos(BlockPos.ZERO).offset(1000 + theme.ordinal() * 400, 90, away);
        PiecesContainer plan = DungeonStructure.planAt(theme, new WorldgenRandom(new LegacyRandomSource(theme.ordinal() + 7)), start,
                start.getY() + 30);
        BoundingBox box = plan.calculateBoundingBox();
        List<ChunkPos> chunks = ChunkPos.rangeClosed(new ChunkPos(new BlockPos(box.minX(), 0, box.minZ())),
                new ChunkPos(new BlockPos(box.maxX(), 0, box.maxZ()))).toList();
        chunks.forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, true));
        waitFor(helper, () -> chunks.stream().allMatch(chunk -> level.isPositionEntityTicking(chunk.getMiddleBlockPosition(0))), () -> {
            List<SealBlockEntity> seals = new ArrayList<>();
            long before = System.nanoTime();
            for (ChunkPos chunk : chunks) {
                BoundingBox part = new BoundingBox(chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ(),
                        chunk.getMaxBlockX(), level.getMaxBuildHeight(), chunk.getMaxBlockZ());
                plan.pieces().stream().filter(piece -> piece.getBoundingBox().intersects(part)).forEach(piece ->
                        piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), RandomSource.create(0),
                                part, chunk, start));
            }
            double millis = (System.nanoTime() - before) / 1e6;
            int chests = 0;
            for (ChunkPos chunk : chunks) {
                for (BlockEntity entity : level.getChunk(chunk.x, chunk.z).getBlockEntities().values()) {
                    if (entity instanceof SealBlockEntity seal) {
                        seals.add(seal);
                    }
                    chests += entity instanceof RandomizableContainerBlockEntity ? 1 : 0;
                    helper.assertTrue(entity.getBlockState().getBlock() != Blocks.SPAWNER, theme + " ainda tem gerador de mobs");
                }
            }
            seals.sort(Comparator.<SealBlockEntity>comparingInt(seal -> seal.getBlockPos().getY()).thenComparingInt(seal -> seal.getBlockPos().getX()));
            System.out.printf(Locale.ROOT, "[peso] %s: %d pecas, %d lutas, %d baus, %d chunks, %.0f ms (%.1f por chunk)%n", theme, plan.pieces().size(),
                    seals.size(), chests, chunks.size(), millis, millis / chunks.size());
            helper.assertTrue(seals.size() >= 4, theme + " so tem " + seals.size() + " salas com selo");
            then.accept(seals);
        });
    }

    private static void waitFor(GameTestHelper helper, BooleanSupplier ready, Runnable then) {
        waitFor(helper, ready, then, 0);
    }

    private static void waitFor(GameTestHelper helper, BooleanSupplier ready, Runnable then, int waited) {
        if (ready.getAsBoolean()) {
            then.run();
        } else {
            helper.assertTrue(waited < 1200, "a espera nao acabou");
            later(helper, 1, () -> waitFor(helper, ready, then, waited + 1));
        }
    }

    private static void everyRoom(GameTestHelper helper, DungeonTheme theme) {
        whenTicking(helper, () -> withFighter(helper, Items.IRON_SWORD, Items.AIR, player ->
                build(helper, theme, 1000, seals -> nextRoom(helper, player, seals, 0))));
    }

    /** Um lugar livre perto do centro, longe dos vãos. */
    private static Vec3 inside(GameTestHelper helper, ServerPlayer player, SealBlockEntity seal) {
        ServerLevel level = helper.getLevel();
        for (int reach = 2; reach <= 5; reach++) {
            for (BlockPos pos : BlockPos.betweenClosed(seal.getBlockPos().offset(-reach, 1, -reach), seal.getBlockPos().offset(reach, 1, reach))) {
                Vec3 spot = Vec3.atBottomCenterOf(pos);
                if (level.noCollision(player.getDimensions(player.getPose()).makeBoundingBox(spot))
                        && level.getBlockState(pos.below()).isCollisionShapeFullBlock(level, pos.below())) {
                    return spot;
                }
            }
        }
        throw new IllegalStateException("sala cheia em " + seal.getBlockPos());
    }

    private static void put(ServerPlayer player, Vec3 spot) {
        player.moveTo(spot);
        player.setDeltaMovement(Vec3.ZERO);
        player.setHealth(player.getMaxHealth());
        player.clearFire();
    }

    private static List<DungeonMob> mobs(ServerLevel level, SealBlockEntity seal) {
        return level.getEntitiesOfClass(DungeonMob.class, new AABB(seal.getBlockPos()).inflate(19), mob -> mob.isAlive() && seal.contains(mob.position()));
    }

    private static void nextRoom(GameTestHelper helper, ServerPlayer player, List<SealBlockEntity> seals, int index) {
        if (index == seals.size()) {
            finish(helper, player);
            return;
        }
        SealBlockEntity seal = seals.get(index);
        Vec3 spot = inside(helper, player, seal);
        String name = "sala " + index + " em " + seal.getBlockPos().toShortString();
        put(player, spot);
        later(helper, 40, () -> {
            helper.assertTrue(seal.isFighting(), name + " nao trancou; jogador em " + player.position() + ", dentro: " + seal.contains(player.position())
                    + ", lugar " + spot + ", aberta " + seal.isCleared());
            assertClosed(helper, seal, spot, name);
            fight(helper, player, seal, spot, name, 0, 0, () -> {
                helper.assertTrue(gates(helper.getLevel(), seal) == 0, name + ": sobrou portao");
                helper.assertTrue(!Arenas.isProtected(helper.getLevel(), seal.getBlockPos().above(3)), name + ": continua protegida");
                nextRoom(helper, player, seals, index + 1);
            });
        });
    }

    /** Vence as ondas uma por uma e chama {@code won} quando a sala abre. */
    private static void fight(GameTestHelper helper, ServerPlayer player, SealBlockEntity seal, Vec3 spot, String name, int killed, int waited, Runnable won) {
        if (seal.isCleared()) {
            helper.assertTrue(killed >= 6, name + " abriu depois de so " + killed + " mobs");
            won.run();
            return;
        }
        helper.assertTrue(waited < 300, name + " nao abriu");
        put(player, spot);
        List<DungeonMob> alive = mobs(helper.getLevel(), seal);
        if (!alive.isEmpty()) {
            helper.assertTrue(gates(helper.getLevel(), seal) > 0, name + ": abriu com mobs vivos");
        }
        alive.forEach(DungeonMob::kill);
        later(helper, 2, () -> fight(helper, player, seal, spot, name, killed + alive.size(), waited + 1, won));
    }

    private static int gates(ServerLevel level, SealBlockEntity seal) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(seal.getBlockPos().offset(-17, 0, -17), seal.getBlockPos().offset(17, 10, 17))) {
            if (level.getBlockState(pos).is(ModBlocks.DUNGEON_GATE)) {
                count++;
            }
        }
        return count;
    }

    /** Espalha a partir do jogador por todo espaço livre: com a sala trancada, não pode chegar ao lado de fora. */
    private static void assertClosed(GameTestHelper helper, SealBlockEntity seal, Vec3 from, String name) {
        ServerLevel level = helper.getLevel();
        Set<BlockPos> seen = new HashSet<>();
        Deque<BlockPos> next = new ArrayDeque<>();
        next.add(BlockPos.containing(from));
        while (!next.isEmpty()) {
            BlockPos pos = next.poll();
            if (!seen.add(pos)) {
                continue;
            }
            BlockPos way = pos.subtract(seal.getBlockPos());
            helper.assertTrue(Math.max(Math.abs(way.getX()), Math.abs(way.getZ())) <= 17 && way.getY() >= -4 && way.getY() <= 10,
                    name + " tem uma saida em " + way.toShortString());
            for (Direction side : Direction.values()) {
                BlockPos to = pos.relative(side);
                double top = level.getBlockState(to).getCollisionShape(level, to).max(Direction.Axis.Y);
                boolean onSlab = level.getBlockState(pos).getCollisionShape(level, pos).max(Direction.Axis.Y) > 0;
                // Uma laje deixa passar por cima dela, mas não de um lado para o outro na vertical.
                if (top < 1 && (side != Direction.UP || !(top > 0)) && !(side == Direction.DOWN && onSlab)) {
                    next.add(to);
                }
            }
        }
        helper.assertTrue(seen.size() > 60, name + ": espaco livre pequeno demais, " + seen.size());
    }

    // Dá para chegar ao boss a pé

    @GameTest(template = PLATFORM, batch = "salas8", timeoutTicks = 3000)
    public static void everyBossCanBeReached(GameTestHelper helper) {
        whenTicking(helper, () -> walk(helper, DungeonTheme.values(), 0));
    }

    private static void walk(GameTestHelper helper, DungeonTheme[] themes, int index) {
        if (index == themes.length) {
            helper.succeed();
            return;
        }
        DungeonTheme theme = themes[index];
        if (theme.boss() == null || theme.isQuest()) {
            walk(helper, themes, index + 1);
            return;
        }
        build(helper, theme, 3000, seals -> {
            ServerLevel level = helper.getLevel();
            BlockPos start = helper.absolutePos(BlockPos.ZERO).offset(1000 + theme.ordinal() * 400, 90, 3000);
            Set<BlockPos> seen = reachable(level, start.offset(2, 0, 1));
            for (SealBlockEntity seal : seals) {
                helper.assertTrue(near(seen, seal.getBlockPos()), theme + ": nao da para chegar a sala em " + seal.getBlockPos().subtract(start));
            }
            helper.assertTrue(seen.stream().anyMatch(pos -> level.getBlockEntity(pos.below()) instanceof AltarBlockEntity),
                    theme + ": nao da para chegar ao boss a pe, " + seen.size() + " lugares");
            walk(helper, themes, index + 1);
        });
    }

    private static boolean near(Set<BlockPos> seen, BlockPos seal) {
        return BlockPos.betweenClosedStream(seal.offset(-4, 1, -4), seal.offset(4, 2, 4)).anyMatch(seen::contains);
    }

    /** O jogo ignora as peças longe demais do chunk sorteado: a dungeon sairia cortada, com portas para o nada. */
    @GameTest(template = PLATFORM, batch = "salas8")
    public static void everyPlanFitsTheWorld(GameTestHelper helper) {
        ChunkPos origin = new ChunkPos(40, 40);
        for (DungeonTheme theme : DungeonTheme.values()) {
            if (theme.boss() == null || theme.isQuest()) {
                continue;
            }
            boolean tower = theme == DungeonTheme.ARCANE_TOWER || theme == DungeonTheme.BROKEN_OBSERVATORY;
            BlockPos start = new BlockPos(origin.getMiddleBlockX() - (tower ? 0 : DungeonStructure.WEST_SHIFT), 60, origin.getMiddleBlockZ());
            for (int seed = 0; seed < 300; seed++) {
                BoundingBox box = DungeonStructure.planAt(theme, new WorldgenRandom(new LegacyRandomSource(seed)), start, 90).calculateBoundingBox();
                helper.assertTrue(box.minX() >> 4 >= origin.x - 8 && box.maxX() >> 4 <= origin.x + 8 && box.minZ() >> 4 >= origin.z - 8
                        && box.maxZ() >> 4 <= origin.z + 8, theme + " passa do limite com a semente " + seed + ": " + box);
            }
        }
        helper.succeed();
    }

    /** Tudo o que se alcança andando, com pulos de um bloco e quedas de até três. */
    private static Set<BlockPos> reachable(ServerLevel level, BlockPos from) {
        Set<BlockPos> seen = new HashSet<>();
        Deque<BlockPos> next = new ArrayDeque<>();
        next.add(from);
        while (!next.isEmpty() && seen.size() < 200_000) {
            BlockPos pos = next.poll();
            if (!seen.add(pos)) {
                continue;
            }
            double here = footing(level, pos);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                for (int up = 1; up >= -3; up--) {
                    BlockPos to = pos.relative(side).above(up);
                    double there = footing(level, to);
                    if (!Double.isNaN(there)) {
                        if (there - here <= 1.01) {
                            next.add(to);
                        }
                        break;
                    }
                }
            }
        }
        return seen;
    }

    /** A altura dos pés de quem está em pé neste bloco, ou NaN se não cabe ou não há chão. */
    private static double footing(ServerLevel level, BlockPos pos) {
        double inside = top(level, pos);
        double head = top(level, pos.above());
        if (inside > 0.5 || head > 0 || inside > 0 && top(level, pos.above(2)) > 0) {
            return Double.NaN;
        }
        if (inside > 0) {
            return pos.getY() + inside;
        }
        double floor = top(level, pos.below());
        return floor > 0 ? pos.getY() - 1 + floor : Double.NaN;
    }

    private static double top(ServerLevel level, BlockPos pos) {
        return Math.max(0, level.getBlockState(pos).getCollisionShape(level, pos).max(Direction.Axis.Y));
    }

    // Ninguém fica preso

    /** Um depois do outro, na mesma sala: abandono, volta pelo portão, mob que some, mob que sai e modo Pacífico. */
    @GameTest(template = PLATFORM, batch = "salas7", timeoutTicks = 3000)
    public static void nobodyGetsStuck(GameTestHelper helper) {
        whenTicking(helper, () -> withFighter(helper, Items.IRON_PICKAXE, Items.AIR, player ->
                build(helper, DungeonTheme.INFERNAL_FORGE, 2000, seals -> {
                    ServerLevel level = helper.getLevel();
                    SealBlockEntity seal = seals.getFirst();
                    Vec3 spot = inside(helper, player, seal);
                    Vec3 outside = helper.absoluteVec(new Vec3(2.5, 1, 2.5));
                    level.getServer().setDifficulty(Difficulty.PEACEFUL, true);
                    put(player, spot);
                    later(helper, 10, () -> {
                        helper.assertTrue(!seal.isFighting(), "trancou no Pacifico");
                        level.getServer().setDifficulty(Difficulty.NORMAL, true);
                        waitFor(helper, () -> stay(player, spot) && mobs(level, seal).size() == 3, () -> {
                            BlockPos wall = seal.getBlockPos().offset(7, 4, 5);
                            player.gameMode.destroyBlock(wall);
                            helper.assertTrue(!level.getBlockState(wall).isAir(), "deu para quebrar a parede");
                            // Sai (como quem morreu): a sala reabre e os mobs somem.
                            put(player, outside);
                            later(helper, 70, () -> abandoned(helper, player, seal, spot));
                        });
                    });
                })));
    }

    private static boolean stay(ServerPlayer player, Vec3 spot) {
        put(player, spot);
        return true;
    }

    private static void abandoned(GameTestHelper helper, ServerPlayer player, SealBlockEntity seal, Vec3 spot) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(!seal.isFighting() && !seal.isCleared(), "a sala vazia nao recomecou");
        helper.assertTrue(gates(level, seal) == 0 && mobs(level, seal).isEmpty(), "sobrou algo da luta abandonada");
        waitFor(helper, () -> stay(player, spot) && mobs(level, seal).size() == 3, () -> {
            // De fora, usar o portão leva para dentro.
            BlockPos gate = BlockPos.betweenClosedStream(new AABB(seal.getBlockPos()).inflate(8)).filter(pos -> level.getBlockState(pos)
                    .is(ModBlocks.DUNGEON_GATE)).map(BlockPos::immutable).findFirst().orElseThrow();
            Vec3 way = Vec3.atCenterOf(gate).subtract(Vec3.atCenterOf(seal.getBlockPos())).multiply(1, 0, 1).normalize();
            put(player, Vec3.atBottomCenterOf(gate).add(way.scale(2)));
            helper.assertTrue(!seal.contains(player.position()), "o jogador nao saiu");
            level.getBlockState(gate).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(gate), Direction.UP, gate, false));
            helper.assertTrue(seal.contains(player.position()), "o portao nao deixou entrar");
            // Um mob fora da sala volta; os outros somem de vez e não podem segurar a porta.
            List<DungeonMob> wave = mobs(level, seal);
            wave.get(0).teleportTo(spot.x, spot.y + 14, spot.z);
            wave.get(1).discard();
            wave.get(2).discard();
            keep(helper, player, spot, 30, () -> {
                helper.assertTrue(seal.contains(wave.getFirst().position()), "o mob nao voltou para a sala");
                // Salvar e carregar no meio da luta não muda nada.
                var saved = seal.saveWithFullMetadata(level.registryAccess());
                var loaded = (SealBlockEntity) BlockEntity.loadStatic(seal.getBlockPos(), seal.getBlockState(), saved, level.registryAccess());
                helper.assertTrue(loaded.isFighting() && loaded.saveWithFullMetadata(level.registryAccess()).equals(saved), "a luta salva mudou");
                wave.getFirst().kill();
                keep(helper, player, spot, 120, () -> {
                    helper.assertTrue(mobs(level, seal).size() >= 3, "mobs perdidos travaram a sala");
                    mobs(level, seal).forEach(DungeonMob::discard);
                    keep(helper, player, spot, 100, () -> {
                        helper.assertTrue(seal.isCleared() && gates(level, seal) == 0, "a sala nao abriu sem os mobs");
                        finish(helper, player);
                    });
                });
            });
        });
    }

    private static void keep(GameTestHelper helper, ServerPlayer player, Vec3 spot, int ticks, Runnable then) {
        put(player, spot);
        later(helper, 1, ticks == 0 ? then : () -> keep(helper, player, spot, ticks - 1, then));
    }
}
