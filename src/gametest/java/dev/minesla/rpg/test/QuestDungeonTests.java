package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.BossTests.later;
import static dev.minesla.rpg.test.StatTests.finish;
import static dev.minesla.rpg.test.CombatTests.withFighter;

import dev.minesla.rpg.artifact.ArtifactItem;
import dev.minesla.rpg.boss.BossEntity;
import dev.minesla.rpg.boss.BossKind;
import dev.minesla.rpg.dungeon.AltarBlockEntity;
import dev.minesla.rpg.dungeon.DungeonChestBlock;
import dev.minesla.rpg.dungeon.DungeonPiece;
import dev.minesla.rpg.dungeon.DungeonStructure;
import dev.minesla.rpg.dungeon.DungeonTheme;
import dev.minesla.rpg.dungeon.SealBlockEntity;
import dev.minesla.rpg.dungeon.quest.Escape;
import dev.minesla.rpg.dungeon.quest.QuestCrew;
import dev.minesla.rpg.dungeon.quest.QuestDungeon.State;
import dev.minesla.rpg.dungeon.quest.QuestDungeon;
import dev.minesla.rpg.dungeon.quest.QuestDungeons;
import dev.minesla.rpg.dungeon.quest.SealBreakerItem;
import dev.minesla.rpg.dungeon.quest.Spoils;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.guild.Guild;
import dev.minesla.rpg.kingdom.guild.GuildRank;
import dev.minesla.rpg.kingdom.guild.Quest;
import dev.minesla.rpg.kingdom.guild.QuestDef;
import dev.minesla.rpg.kingdom.guild.QuestType;
import dev.minesla.rpg.mob.DungeonMob;
import dev.minesla.rpg.registry.ModAttachments;
import dev.minesla.rpg.registry.ModBlocks;
import dev.minesla.rpg.registry.ModItems;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class QuestDungeonTests {
    private static final String PLATFORM = "platform";
    private static final int FLOOR_Y = 60;
    private static final int GROUND_Y = 82;

    /** O mundo dos testes continua de uma execução para a outra: cada uma usa um lugar novo, longe das ruínas da anterior. */
    private static final int FRESH = 4000 + (int) (System.currentTimeMillis() / 1000 % 60_000) * 400;

    private QuestDungeonTests() {}

    @GameTest(template = PLATFORM, batch = "missao_everymove0", timeoutTicks = 6000)
    public static void rustedForemanMoves(GameTestHelper helper) {
        BossTests.everyMove(helper, BossKind.RUSTED_FOREMAN);
    }

    @GameTest(template = PLATFORM, batch = "missao_everyparry0", timeoutTicks = 6000)
    public static void rustedForemanCanBeParried(GameTestHelper helper) {
        BossTests.everyParry(helper, BossKind.RUSTED_FOREMAN);
    }

    @GameTest(template = PLATFORM, batch = "missao_everymove1", timeoutTicks = 6000)
    public static void goblinKingMoves(GameTestHelper helper) {
        BossTests.everyMove(helper, BossKind.GOBLIN_KING);
    }

    @GameTest(template = PLATFORM, batch = "missao_everyparry1", timeoutTicks = 6000)
    public static void goblinKingCanBeParried(GameTestHelper helper) {
        BossTests.everyParry(helper, BossKind.GOBLIN_KING);
    }

    @GameTest(template = PLATFORM, batch = "missao_everymove2", timeoutTicks = 6000)
    public static void fungalMatronMoves(GameTestHelper helper) {
        BossTests.everyMove(helper, BossKind.FUNGAL_MATRON);
    }

    @GameTest(template = PLATFORM, batch = "missao_everyparry2", timeoutTicks = 6000)
    public static void fungalMatronCanBeParried(GameTestHelper helper) {
        BossTests.everyParry(helper, BossKind.FUNGAL_MATRON);
    }

    @GameTest(template = PLATFORM, batch = "missao_everymove3", timeoutTicks = 6000)
    public static void headlessExecutionerMoves(GameTestHelper helper) {
        BossTests.everyMove(helper, BossKind.HEADLESS_EXECUTIONER);
    }

    @GameTest(template = PLATFORM, batch = "missao_everyparry3", timeoutTicks = 6000)
    public static void headlessExecutionerCanBeParried(GameTestHelper helper) {
        BossTests.everyParry(helper, BossKind.HEADLESS_EXECUTIONER);
    }

    @GameTest(template = PLATFORM, batch = "missao_everymove4", timeoutTicks = 6000)
    public static void frostKnightMoves(GameTestHelper helper) {
        BossTests.everyMove(helper, BossKind.FROST_KNIGHT);
    }

    @GameTest(template = PLATFORM, batch = "missao_everyparry4", timeoutTicks = 6000)
    public static void frostKnightCanBeParried(GameTestHelper helper) {
        BossTests.everyParry(helper, BossKind.FROST_KNIGHT);
    }

    @GameTest(template = PLATFORM, batch = "missao_everymove5", timeoutTicks = 6000)
    public static void silkWeaverMoves(GameTestHelper helper) {
        BossTests.everyMove(helper, BossKind.SILK_WEAVER);
    }

    @GameTest(template = PLATFORM, batch = "missao_everyparry5", timeoutTicks = 6000)
    public static void silkWeaverCanBeParried(GameTestHelper helper) {
        BossTests.everyParry(helper, BossKind.SILK_WEAVER);
    }

    @GameTest(template = PLATFORM, batch = "missao_everymove6", timeoutTicks = 6000)
    public static void ironGeneralMoves(GameTestHelper helper) {
        BossTests.everyMove(helper, BossKind.IRON_GENERAL);
    }

    @GameTest(template = PLATFORM, batch = "missao_everyparry6", timeoutTicks = 6000)
    public static void ironGeneralCanBeParried(GameTestHelper helper) {
        BossTests.everyParry(helper, BossKind.IRON_GENERAL);
    }

    @GameTest(template = PLATFORM, batch = "missao_everymove7", timeoutTicks = 6000)
    public static void abyssalPriestMoves(GameTestHelper helper) {
        BossTests.everyMove(helper, BossKind.ABYSSAL_PRIEST);
    }

    @GameTest(template = PLATFORM, batch = "missao_everyparry7", timeoutTicks = 6000)
    public static void abyssalPriestCanBeParried(GameTestHelper helper) {
        BossTests.everyParry(helper, BossKind.ABYSSAL_PRIEST);
    }

    @GameTest(template = PLATFORM, batch = "missao_everymove8", timeoutTicks = 6000)
    public static void thunderHeraldMoves(GameTestHelper helper) {
        BossTests.everyMove(helper, BossKind.THUNDER_HERALD);
    }

    @GameTest(template = PLATFORM, batch = "missao_everyparry8", timeoutTicks = 6000)
    public static void thunderHeraldCanBeParried(GameTestHelper helper) {
        BossTests.everyParry(helper, BossKind.THUNDER_HERALD);
    }

    @GameTest(template = PLATFORM, batch = "missao_everymove9", timeoutTicks = 6000)
    public static void crimsonCountMoves(GameTestHelper helper) {
        BossTests.everyMove(helper, BossKind.CRIMSON_COUNT);
    }

    @GameTest(template = PLATFORM, batch = "missao_everyparry9", timeoutTicks = 6000)
    public static void crimsonCountCanBeParried(GameTestHelper helper) {
        BossTests.everyParry(helper, BossKind.CRIMSON_COUNT);
    }

    @GameTest(template = PLATFORM, batch = "missao_everymove10", timeoutTicks = 6000)
    public static void eternalClockmakerMoves(GameTestHelper helper) {
        BossTests.everyMove(helper, BossKind.ETERNAL_CLOCKMAKER);
    }

    @GameTest(template = PLATFORM, batch = "missao_everyparry10", timeoutTicks = 6000)
    public static void eternalClockmakerCanBeParried(GameTestHelper helper) {
        BossTests.everyParry(helper, BossKind.ETERNAL_CLOCKMAKER);
    }

    @GameTest(template = PLATFORM, batch = "missao_everymove11", timeoutTicks = 6000)
    public static void eclipseSeraphMoves(GameTestHelper helper) {
        BossTests.everyMove(helper, BossKind.ECLIPSE_SERAPH);
    }

    @GameTest(template = PLATFORM, batch = "missao_everyparry11", timeoutTicks = 6000)
    public static void eclipseSeraphCanBeParried(GameTestHelper helper) {
        BossTests.everyParry(helper, BossKind.ECLIPSE_SERAPH);
    }

    private static List<DungeonTheme> themes() {
        return Arrays.stream(DungeonTheme.values()).filter(DungeonTheme::isQuest).toList();
    }

    /** Duas por rank, menos no F, e cada uma mais forte que as do rank anterior. */
    @GameTest(template = PLATFORM)
    public static void everyRankHasItsDungeons(GameTestHelper helper) {
        for (GuildRank rank : GuildRank.values()) {
            List<DungeonTheme> found = themes().stream().filter(theme -> theme.rank() == rank).toList();
            helper.assertTrue(found.size() == (rank == GuildRank.F ? 0 : 2), rank + " tem " + found);
            for (DungeonTheme theme : found) {
                QuestDef def = QuestDef.get("dungeon_" + theme.getSerializedName());
                helper.assertTrue(def != null && def.type() == QuestType.DUNGEON && def.rank() == rank
                        && def.target().equals(theme.getSerializedName()), "missao errada para " + theme);
                helper.assertTrue(theme.boss().isQuest() && !QuestCrew.of(theme).isEmpty(), "sem boss ou mobs: " + theme);
            }
        }
        for (DungeonTheme low : themes()) {
            for (DungeonTheme high : themes()) {
                helper.assertTrue(low.rank().ordinal() >= high.rank().ordinal() || low.boss().endurance() < high.boss().endurance(),
                        low.boss() + " aguenta tanto quanto " + high.boss());
            }
        }
        double base = Arrays.stream(BossKind.values()).filter(kind -> !kind.isQuest()).mapToDouble(BossKind::endurance).max().orElseThrow();
        helper.assertTrue(themes().stream().filter(theme -> theme.rank().ordinal() >= GuildRank.B.ordinal())
                .allMatch(theme -> theme.boss().endurance() > base), "do rank B em diante, mais fortes que os bosses do mundo");
        helper.succeed();
    }

    /** Andares e salas por andar de cada rank, com folga para a escada e o corredor até o boss. Nenhuma peça entra em outra. */
    @GameTest(template = PLATFORM)
    public static void dungeonsGrowWithTheRank(GameTestHelper helper) {
        int[][] expected = {{2, 2, 4, 5}, {3, 3, 8, 11}, {3, 4, 14, 19}, {4, 5, 21, 26}, {5, 6, 28, 33}, {5, 8, 33, 45}};
        for (DungeonTheme theme : themes()) {
            int[] range = expected[theme.rank().ordinal() - 1];
            for (int seed = 0; seed < 60; seed++) {
                List<DungeonPiece> pieces = DungeonStructure.planAt(theme, new WorldgenRandom(new LegacyRandomSource(seed)), new BlockPos(0, 40, 0), 62)
                        .pieces().stream().map(DungeonPiece.class::cast).toList();
                int floors = pieces.stream().mapToInt(DungeonPiece::floor).max().orElseThrow() + 1;
                helper.assertTrue(floors >= range[0] && floors <= range[1], theme + " com " + floors + " andares");
                List<DungeonPiece> rooms = pieces.stream().filter(piece -> !piece.isArena() && !piece.isEntrance()).toList();
                for (int i = 0; i < floors; i++) {
                    int floor = i;
                    // A chegada de cada andar de baixo é a escada do andar de cima.
                    long count = rooms.stream().filter(piece -> piece.floor() == floor).count() + (floor > 0 ? 1 : 0);
                    helper.assertTrue(count >= range[2] && (floor == floors - 1 || count <= range[3]), theme + ": " + count + " salas no andar " + floor);
                }
                DungeonPiece arena = pieces.stream().filter(DungeonPiece::isArena).findFirst().orElseThrow();
                // A caixa da sala do boss tem um bloco de folga de cada lado.
                BoundingBox walls = arena.getBoundingBox().inflatedBy(-1);
                helper.assertTrue(arena.floor() == floors - 1 && arena.getBoundingBox().minY() > -60, theme + ": boss fora do ultimo andar");
                for (int i = 0; i < rooms.size(); i++) {
                    helper.assertTrue(!rooms.get(i).getBoundingBox().intersects(walls), theme + ": uma sala entra na do boss");
                    for (int j = 0; j < i; j++) {
                        helper.assertTrue(!rooms.get(i).getBoundingBox().intersects(rooms.get(j).getBoundingBox()), theme + ": duas salas no mesmo lugar");
                    }
                }
            }
        }
        helper.succeed();
    }

    private static QuestDungeon place(ServerLevel level, ServerPlayer owner, DungeonTheme theme, int x, int z, long seed) {
        QuestDungeon dungeon = new QuestDungeon(owner.getUUID(), "dungeon_" + theme.getSerializedName(), theme, new BlockPos(x, FLOOR_Y, z), GROUND_Y, seed);
        QuestDungeons.of(level).place(dungeon);
        Journey.change(owner, before -> before.with(new Quest(dungeon.quest(), QuestType.DUNGEON, theme.rank().ordinal(), "nevaria:0:1", true, x, z,
                "nevaria:0", 0, 1, 40, 220, 0)));
        return dungeon;
    }

    private static void waitFor(GameTestHelper helper, QuestDungeon dungeon, State state, Runnable then) {
        waitFor(helper, () -> dungeon.state() == state, dungeon.theme() + " nao chegou a " + state, System.currentTimeMillis() + 60_000, then);
    }

    /** Conta em segundos: o servidor de testes roda os ticks sem pausa, e o terreno demora o mesmo tempo para carregar. */
    private static void waitFor(GameTestHelper helper, BooleanSupplier ready, String what, long limit, Runnable then) {
        if (ready.getAsBoolean()) {
            then.run();
            return;
        }
        helper.assertTrue(System.currentTimeMillis() < limit, what);
        later(helper, 1, () -> waitFor(helper, ready, what, limit, then));
    }

    /** Todas ficam prontas, dá para andar da clareira até o altar e todas as salas, e depois tudo vira entulho. */
    @GameTest(template = PLATFORM, batch = "missao_planta", timeoutTicks = 1000000)
    public static void everyDungeonCanBeWalkedAndCollapses(GameTestHelper helper) {
        withFighter(helper, Items.AIR, Items.AIR, player -> nextDungeon(helper, player, 0));
    }

    private static void nextDungeon(GameTestHelper helper, ServerPlayer player, int index) {
        if (index == themes().size() * 2) {
            finish(helper, player);
            return;
        }
        ServerLevel level = helper.getLevel();
        DungeonTheme theme = themes().get(index / 2);
        QuestDungeon dungeon = place(level, player, theme, FRESH + index * 400, 4000, index * 77L + 5);
        long began = System.currentTimeMillis();
        long tick = helper.getTick();
        waitFor(helper, dungeon, State.OPEN, () -> {
            helper.assertTrue(level.getBlockEntity(dungeon.altar()) instanceof AltarBlockEntity, theme + " sem altar");
            boolean chest = BlockPos.betweenClosedStream(dungeon.altar().offset(-14, 1, -14), dungeon.altar().offset(14, 1, 14))
                    .anyMatch(pos -> level.getBlockEntity(pos) instanceof DungeonChestBlock.Box box && !box.canOpen(player)
                            && box.getBlockState().getValue(DungeonChestBlock.BOSS) && box.theme() == theme);
            helper.assertTrue(chest, theme + " sem o bau trancado");
            List<BlockPos> goals = new ArrayList<>(List.of(dungeon.altar().above()));
            seals(level, dungeon).forEach(seal -> goals.add(seal.above()));
            System.out.printf("[peso] %s: %d salas com luta, pronta em %d ms e %d ticks%n", theme, goals.size() - 1,
                    System.currentTimeMillis() - began, helper.getTick() - tick);
            Set<BlockPos> reached = walk(level, BlockPos.containing(dungeon.exit()));
            for (BlockPos goal : goals) {
                helper.assertTrue(BlockPos.betweenClosedStream(goal.offset(-3, 0, -3), goal.offset(3, 3, 3)).anyMatch(reached::contains),
                        theme + ": nao da para chegar a " + goal.subtract(dungeon.start()));
            }
            Vec3 path = dungeon.arena();
            for (int x = -15; x <= 8; x++) {
                BlockPos at = BlockPos.containing(path.x + x, path.y, path.z);
                helper.assertTrue(free(level, at) && free(level, at.above()), theme + ": o caminho da fuga esta fechado em " + x);
            }
            Guild.abandon(player, dungeon.quest());
            waitFor(helper, dungeon, State.RUINS, () -> {
                helper.assertTrue(level.getBlockEntity(dungeon.altar()) == null, theme + ": o altar ficou");
                helper.assertTrue(walk(level, BlockPos.containing(dungeon.exit())).stream().noneMatch(pos -> pos.getY() < GROUND_Y - 4 && dungeon.contains(pos)),
                        theme + ": ainda da para entrar");
                nextDungeon(helper, player, index + 1);
            });
        });
    }

    private static boolean free(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getCollisionShape(level, pos).isEmpty();
    }

    /** Todo lugar a que alguém chega andando e pulando um bloco. */
    private static Set<BlockPos> walk(ServerLevel level, BlockPos from) {
        Set<BlockPos> seen = new HashSet<>(Set.of(from));
        ArrayDeque<BlockPos> next = new ArrayDeque<>(seen);
        while (!next.isEmpty()) {
            BlockPos at = next.poll();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                for (int up = 1; up >= -3; up--) {
                    BlockPos to = at.relative(side).above(up);
                    if (to.distManhattan(from) < 700 && free(level, to) && free(level, to.above()) && !free(level, to.below()) && seen.add(to)) {
                        next.add(to);
                    }
                }
            }
        }
        return seen;
    }

    /** Do boss caído ao saque na tela: nada cai no chão, a missão fica pronta e o jogador sai. */
    @GameTest(template = PLATFORM, batch = "missao_vitoria", timeoutTicks = 1000000)
    public static void victoryEndsInTheLootScreen(GameTestHelper helper) {
        win(helper, 12_000, (player, dungeon) -> waitFor(helper, dungeon, State.COLLAPSING, () -> {
            helper.assertTrue(player.position().distanceTo(dungeon.exit()) < 2, "nao saiu: " + player.position());
            helper.assertTrue(player.containerMenu instanceof ChestMenu, "a tela do saque nao abriu");
            List<ItemStack> before = Spoils.of(player);
            helper.assertTrue(before.stream().anyMatch(stack -> stack.is(Items.DIAMOND) && stack.getCount() >= 7), "o que estava no chao se perdeu");
            player.containerMenu.quickMoveStack(player, 0);
            helper.assertTrue(Spoils.of(player).size() == before.size() - 1, "pegar um item nao foi gravado");
            player.closeContainer();
            helper.assertTrue(Spoils.of(player).size() == before.size() - 1, "fechar a tela perdeu o resto");
            Spoils.open(player, Component.literal("saque"));
            for (int i = 0; i < 54; i++) {
                player.containerMenu.quickMoveStack(player, i);
            }
            player.closeContainer();
            helper.assertTrue(Spoils.of(player).isEmpty(), "sobrou " + Spoils.of(player));
            waitFor(helper, dungeon, State.RUINS, () -> finish(helper, player));
        }));
    }

    /** Pular a cena, ou sair do jogo no meio dela, também deixa o jogador salvo e com o saque. */
    @GameTest(template = PLATFORM, batch = "missao_pular", timeoutTicks = 1000000)
    public static void skippingIsSafe(GameTestHelper helper) {
        win(helper, 12_600, (player, dungeon) -> later(helper, 90, () -> {
            helper.assertTrue(Escape.isRunning(player), "a fuga nao comecou");
            player.hurt(player.damageSources().lava(), 5);
            helper.assertTrue(player.getHealth() == player.getMaxHealth(), "se feriu na cena");
            Escape.onLogout(new PlayerEvent.PlayerLoggedOutEvent(player));
            helper.assertTrue(!Escape.isRunning(player) && player.position().distanceTo(dungeon.exit()) < 2, "saiu do jogo dentro da dungeon");
            helper.assertTrue(!Spoils.of(player).isEmpty(), "o saque nao estava guardado");
            waitFor(helper, dungeon, State.RUINS, () -> finish(helper, player));
        }));
    }

    /** O quebra-selos só funciona dentro, no rank certo e uma vez; solta quem está lutando e não dá o tesouro de graça. */
    @GameTest(template = PLATFORM, batch = "missao_quebra_selos", timeoutTicks = 1000000)
    public static void sealBreakerOpensTheWay(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        withFighter(helper, Items.AIR, Items.AIR, player -> {
            QuestDungeon dungeon = place(level, player, DungeonTheme.ROTTEN_GARDEN, FRESH + 13_200, 4000, 21);
            waitFor(helper, dungeon, State.OPEN, () -> {
                List<BlockPos> seals = seals(level, dungeon);
                seals.forEach(seal -> level.setChunkForced(seal.getX() >> 4, seal.getZ() >> 4, true));
                BlockPos treasure = seals.stream().filter(seal -> level.getBlockEntity(seal.above(2)) instanceof DungeonChestBlock.Box
                        && level.getBlockState(seal.offset(2, 1, 2)).getBlock() instanceof SlabBlock).findFirst().orElseThrow();
                ItemStack weak = SealBreakerItem.of(GuildRank.E);
                use(player, weak);
                helper.assertTrue(weak.getCount() == 1, "gastou do lado de fora");
                player.moveTo(Vec3.atBottomCenterOf(treasure.offset(3, 1, 3)));
                use(player, weak);
                helper.assertTrue(weak.getCount() == 1, "um do rank E nao abre uma dungeon D");
                SealBlockEntity seal = (SealBlockEntity) level.getBlockEntity(treasure);
                waitFor(helper, seal::isFighting, "a sala nao trancou", System.currentTimeMillis() + 60_000, () -> later(helper, 40, () -> {
                    ItemStack two = SealBreakerItem.of(GuildRank.D);
                    two.setCount(2);
                    use(player, two);
                    use(player, two);
                    helper.assertTrue(two.getCount() == 1, "gasta um so, uma vez por dungeon");
                    waitFor(helper, seal::isCleared, "a sala nao abriu", System.currentTimeMillis() + 60_000, () -> {
                        AABB room = new AABB(treasure).inflate(9);
                        helper.assertTrue(level.getEntitiesOfClass(DungeonMob.class, room).stream().noneMatch(DungeonMob::isAlive), "sobraram mobs");
                        helper.assertTrue(BlockPos.betweenClosedStream(treasure.offset(-8, 0, -8), treasure.offset(8, 9, 8))
                                .noneMatch(pos -> level.getBlockState(pos).is(ModBlocks.DUNGEON_GATE)), "sobrou um portao");
                        helper.assertTrue(!((DungeonChestBlock.Box) level.getBlockEntity(treasure.above(2))).canOpen(player), "o tesouro abriu sem luta");
                        waitFor(helper, () -> seals.stream().allMatch(each -> ((SealBlockEntity) level.getBlockEntity(each)).isCleared()),
                                "alguma sala ainda tranca", System.currentTimeMillis() + 60_000, () -> {
                                    seals.forEach(each -> level.setChunkForced(each.getX() >> 4, each.getZ() >> 4, false));
                                    player.moveTo(dungeon.exit());
                                    Guild.abandon(player, dungeon.quest());
                                    waitFor(helper, dungeon, State.RUINS, () -> finish(helper, player));
                                });
                    });
                }));
            });
        });
    }

    /** O balcão só vende o que o rank e a carteira permitem. */
    @GameTest(template = PLATFORM)
    public static void sealBreakerIsSoldByRank(GameTestHelper helper) {
        withFighter(helper, Items.AIR, Items.AIR, player -> {
            Journey.change(player, before -> before.withRank(GuildRank.D).withCoins(300));
            for (String bad : List.of("F", "C", "S", "x", "")) {
                Guild.buyBreaker(player, bad);
            }
            helper.assertTrue(Journey.get(player).coins() == 300 && !player.getInventory().contains(ModItems.SEAL_BREAKER.toStack()), "vendeu o que nao podia");
            Guild.buyBreaker(player, "D");
            Guild.buyBreaker(player, "D");
            helper.assertTrue(Journey.get(player).coins() == 300 - SealBreakerItem.price(GuildRank.D)
                    && player.getInventory().countItem(ModItems.SEAL_BREAKER.get()) == 1, "uma compra so: " + Journey.get(player).coins());
            finish(helper, player);
        });
    }

    private static void use(ServerPlayer player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.use(player.level(), player, InteractionHand.MAIN_HAND);
    }

    /** Todos os selos da dungeon, em qualquer andar. */
    static List<BlockPos> seals(ServerLevel level, QuestDungeon dungeon) {
        BoundingBox box = dungeon.bounds();
        return ChunkPos.rangeClosed(new ChunkPos(box.minX() >> 4, box.minZ() >> 4), new ChunkPos(box.maxX() >> 4, box.maxZ() >> 4))
                .flatMap(at -> level.getChunk(at.x, at.z).getBlockEntities().values().stream())
                .filter(entity -> entity instanceof SealBlockEntity && dungeon.contains(entity.getBlockPos())).map(BlockEntity::getBlockPos).toList();
    }

    private interface Won {
        void accept(ServerPlayer player, QuestDungeon dungeon);
    }

    private static void win(GameTestHelper helper, int x, Won then) {
        ServerLevel level = helper.getLevel();
        withFighter(helper, Items.AIR, Items.AIR, player -> {
            QuestDungeon dungeon = place(level, player, DungeonTheme.RUSTED_MINE, FRESH + x, 4000, 11);
            waitFor(helper, dungeon, State.OPEN, () -> {
                Vec3 arena = dungeon.arena();
                player.moveTo(arena.add(-6, 0, 0));
                AltarBlockEntity altar = (AltarBlockEntity) level.getBlockEntity(dungeon.altar());
                // O jogador de teste não carrega o terreno: quem segura a sala é o próprio teste.
                level.setChunkForced(altar.getBlockPos().getX() >> 4, altar.getBlockPos().getZ() >> 4, true);
                waitFor(helper, altar::isFighting, "a luta nao comecou", System.currentTimeMillis() + 60_000, () -> {
                    BossEntity boss = level.getEntitiesOfClass(BossEntity.class, altar.arena()).getFirst();
                    level.addFreshEntity(new ItemEntity(level, arena.x + 3, arena.y, arena.z + 3, new ItemStack(Items.DIAMOND, 7)));
                    int before = level.getEntitiesOfClass(ItemEntity.class, altar.arena()).size();
                    boss.kill();
                    helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, altar.arena()).size() == before, "algo caiu no chao");
                    helper.assertTrue(Guild.find(player, dungeon.quest()).orElseThrow().isDone(), "a missao nao ficou pronta");
                    helper.assertTrue(dungeon.state() == State.FALLING, "nao comecou a cair");
                    helper.assertTrue(Spoils.of(player).size() >= 5, "saque pequeno: " + Spoils.of(player));
                    helper.assertTrue(Spoils.of(player).stream().anyMatch(stack -> stack.getItem() instanceof ArtifactItem), "saque sem artefato: " + Spoils.of(player));
                    helper.assertTrue(!altar.rekindle(), "o altar de missao nao reacende");
                    then.accept(player, dungeon);
                });
            });
        });
    }

    /** O saque sobrevive a salvar, carregar e morrer, e o que passa de um baú cheio aparece depois. */
    @GameTest(template = PLATFORM)
    public static void spoilsAreNeverLost(GameTestHelper helper) {
        withFighter(helper, Items.AIR, Items.AIR, player -> {
            List<ItemStack> many = new ArrayList<>();
            for (int i = 0; i < 60; i++) {
                many.add(new ItemStack(Items.IRON_SWORD));
            }
            many.add(new ItemStack(Items.EMERALD, 40));
            many.add(new ItemStack(Items.EMERALD, 40));
            Spoils.add(player, many);
            helper.assertTrue(Spoils.of(player).size() == 62 && Spoils.of(player).getLast().getCount() == 16, "nao juntou as pilhas");
            CompoundTag saved = new CompoundTag();
            player.saveWithoutId(saved);
            player.setData(ModAttachments.SPOILS, List.of());
            player.load(saved);
            helper.assertTrue(Spoils.of(player).size() == 62, "salvar e carregar perdeu itens");
            Spoils.open(player, Component.literal("saque"));
            for (int i = 0; i < 10; i++) {
                player.containerMenu.quickMoveStack(player, i);
            }
            player.closeContainer();
            helper.assertTrue(Spoils.of(player).size() == 52, "o que passou de um bau sumiu: " + Spoils.of(player).size());
            finish(helper, player);
        });
    }
}
