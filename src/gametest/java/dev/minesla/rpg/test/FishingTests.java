package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.BossTests.later;
import static dev.minesla.rpg.test.BossTests.whenTicking;
import static dev.minesla.rpg.test.StatTests.finish;
import static dev.minesla.rpg.test.StatTests.near;
import static dev.minesla.rpg.test.StatTests.player;

import dev.minesla.rpg.boss.BossEntity;
import dev.minesla.rpg.boss.BossKind;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.fishing.Angling;
import dev.minesla.rpg.fishing.FishKind;
import dev.minesla.rpg.fishing.FishRarity;
import dev.minesla.rpg.fishing.FishingGame;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.network.FishingEndPayload;
import dev.minesla.rpg.network.FishingStartPayload;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class FishingTests {
    private static final String PLATFORM = "platform";
    private static final int GAMES = 2000;

    private FishingTests() {}

    /** Joga como uma pessoa: vê o peixe com atraso e aperta conforme o lado. Devolve os ticks em que mudou o botão. */
    private static List<Integer> play(FishingGame game, int lag) {
        List<Integer> toggles = new ArrayList<>();
        Deque<Float> seen = new ArrayDeque<>();
        boolean held = false;
        while (game.state() == FishingGame.State.PLAYING) {
            seen.addLast(game.fish());
            float fish = seen.size() > lag ? seen.removeFirst() : seen.getFirst();
            boolean want = fish > game.bar() + game.rules().bar() / 2 + game.barSpeed() * 9;
            if (want != held) {
                held = want;
                toggles.add(game.tick());
            }
            game.step(held);
        }
        return toggles;
    }

    /** Quem presta atenção pega o comum quase sempre; o lendário escapa mais; quem não faz nada perde. */
    @GameTest(template = PLATFORM)
    public static void fishingDifficulty(GameTestHelper helper) {
        Map<FishRarity, Double> careful = new EnumMap<>(FishRarity.class);
        for (FishRarity rarity : FishRarity.values()) {
            double[] won = new double[3];
            int[] lags = {4, 8, 12};
            long ticks = 0;
            int perfect = 0;
            for (int seed = 0; seed < GAMES; seed++) {
                for (int i = 0; i < lags.length; i++) {
                    FishingGame game = new FishingGame(seed, rarity.rules());
                    List<Integer> toggles = play(game, lags[i]);
                    FishingGame again = FishingGame.replay(seed, rarity.rules(), toggles);
                    helper.assertTrue(again.state() == game.state() && again.tick() == game.tick(), "o servidor refez outra partida");
                    won[i] += game.state() == FishingGame.State.WON ? 1.0 / GAMES : 0;
                    if (i == 1) {
                        ticks += game.tick();
                        perfect += game.isPerfect() ? 1 : 0;
                    }
                }
            }
            System.out.printf("[pesca] %s: %.0f%%, %.0f%%, %.0f%% com 0,2, 0,4 e 0,6 s de reacao; %.1f s por peixe, %d%% perfeitas%n", rarity,
                    won[0] * 100, won[1] * 100, won[2] * 100, ticks / 20.0 / GAMES, perfect * 100 / GAMES);
            careful.put(rarity, won[1]);
            helper.assertTrue(FishingGame.replay(7, rarity.rules(), List.of()).state() == FishingGame.State.LOST, "ganhou sem apertar nada");
            helper.assertTrue(FishingGame.replay(7, rarity.rules(), List.of(0)).state() == FishingGame.State.LOST, "ganhou so segurando");
        }
        helper.assertTrue(careful.get(FishRarity.COMMON) > 0.95, "peixe comum dificil demais: " + careful);
        helper.assertTrue(careful.get(FishRarity.LEGENDARY) > 0.4 && careful.get(FishRarity.LEGENDARY) < 0.95, "lendario fora do ponto: " + careful);
        helper.assertTrue(careful.get(FishRarity.RARE) > careful.get(FishRarity.LEGENDARY), "o raro deveria ser mais facil: " + careful);
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void everyKingdomHasItsFish(GameTestHelper helper) {
        RandomSource random = RandomSource.create(5);
        for (Country country : Country.values()) {
            near(helper, FishKind.of(country).size(), 4, "peixes de " + country);
            int plain = 0;
            int lucky = 0;
            for (int i = 0; i < 10_000; i++) {
                plain += Angling.choose(country, 0, true, random).rarity == FishRarity.LEGENDARY ? 1 : 0;
                lucky += Angling.choose(country, 3, true, random).rarity == FishRarity.LEGENDARY ? 1 : 0;
                helper.assertTrue(Angling.choose(country, 3, false, random).rarity != FishRarity.LEGENDARY, "lendario em um poco");
            }
            helper.assertTrue(plain > 250 && plain < 560 && lucky > plain, "lendarios em 10 mil: " + plain + " e " + lucky + " com sorte");
        }
        for (FishKind kind : FishKind.values()) {
            ItemStack stack = new ItemStack(kind.item());
            helper.assertTrue(!stack.isEmpty() && stack.is(net.minecraft.tags.ItemTags.FISHES), kind + " sem item ou fora da tag de peixes");
        }
        Level nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        helper.assertTrue(Angling.isFishable(Fluids.LAVA.defaultFluidState(), nether), "nao pesca na lava do Nether");
        helper.assertTrue(!Angling.isFishable(Fluids.LAVA.defaultFluidState(), helper.getLevel()), "pesca na lava do mundo normal");
        helper.succeed();
    }

    private static void pool(GameTestHelper helper, int radius) {
        BossTests.floor(helper, radius + 1);
        BlockPos.betweenClosed(2 - radius, 1, 2 - radius, 2 + radius, 2, 2 + radius).forEach(pos -> helper.setBlock(pos, Blocks.WATER));
    }

    private static FishingHook cast(GameTestHelper helper, ServerPlayer player) {
        FishingHook hook = new FishingHook(player, helper.getLevel(), 0, 0);
        Vec3 at = helper.absoluteVec(new Vec3(2.5, 2.8, 2.5));
        hook.moveTo(at.x, at.y, at.z);
        hook.setDeltaMovement(Vec3.ZERO);
        helper.getLevel().addFreshEntity(hook);
        return hook;
    }

    private static void prepare(GameTestHelper helper, ServerPlayer player) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FISHING_ROD));
        player.moveTo(helper.absoluteVec(new Vec3(2.5, 3, 7.5)));
        player.setNoGravity(true);
    }

    /** A partida inteira no servidor: fisgar, jogar, entregar. E quem manda o resultado antes da hora não leva nada. */
    @GameTest(template = PLATFORM, batch = "pesca1", timeoutTicks = 400)
    public static void winningDeliversTheFish(GameTestHelper helper) {
        pool(helper, 3);
        whenTicking(helper, () -> {
            ServerPlayer player = player(helper);
            prepare(helper, player);
            attempt(helper, player, true, () -> attempt(helper, player, false, () -> {
                Angling.clock = System::currentTimeMillis;
                finish(helper, player);
            }));
        });
    }

    private static void attempt(GameTestHelper helper, ServerPlayer player, boolean honest, Runnable then) {
        long[] now = {1_000_000};
        Angling.clock = () -> now[0];
        FishingHook hook = cast(helper, player);
        later(helper, 15, () -> {
            helper.assertTrue(Angling.force(player, "crystal_pike"), "a boia nao esta na agua: " + hook.position());
            near(helper, hook.retrieve(player.getMainHandItem()), 0, "desgaste ao fisgar");
            helper.assertTrue(Angling.isPlaying(hook) && !hook.isRemoved(), "o minigame nao comecou");
            near(helper, hook.retrieve(player.getMainHandItem()), 0, "puxar no meio da partida");
            FishingStartPayload start = Angling.current(player);
            // Uma semente que se vence: a partida de verdade é sorteada, então joga com reflexo de sobra.
            FishingGame game = new FishingGame(start.seed(), start.rules());
            List<Integer> toggles = play(game, 0);
            now[0] += honest ? game.tick() * 50L : 200;
            boolean won = game.state() == FishingGame.State.WON;
            Angling.onEnd(player, new FishingEndPayload(start.id(), toggles));
            helper.assertTrue(hook.isRemoved() && !Angling.isPlaying(hook), "a linha continuou na agua");
            near(helper, player.getMainHandItem().getDamageValue(), honest ? 1 : 2, "desgaste da vara");
            List<ItemEntity> items = helper.getLevel().getEntitiesOfClass(ItemEntity.class, hook.getBoundingBox().inflate(6),
                    item -> item.getItem().is(FishKind.CRYSTAL_PIKE.item()));
            near(helper, items.size(), honest && won ? 1 : 0, "peixes entregues, honesto: " + honest);
            helper.assertTrue(!won || Reputation.of(player).feat("fish:crystal_pike") >= 60, "recorde nao guardado");
            items.forEach(ItemEntity::discard);
            later(helper, 2, then);
        });
    }

    /** O Almirante sobe no lugar da boia, fica em pé na água e persegue quem o pescou. */
    @GameTest(template = PLATFORM, batch = "pesca2", timeoutTicks = 600)
    public static void bossRisesFromTheWater(GameTestHelper helper) {
        pool(helper, 9);
        whenTicking(helper, () -> {
            ServerPlayer player = player(helper);
            prepare(helper, player);
            player.moveTo(helper.absoluteVec(new Vec3(2.5, 3, 10.5)));
            player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(900);
            player.setHealth(900);
            long[] now = {1_000_000};
            Angling.clock = () -> now[0];
            catchBoss(helper, player, now, 0);
        });
    }

    private static void catchBoss(GameTestHelper helper, ServerPlayer player, long[] now, int tries) {
        FishingHook hook = cast(helper, player);
        later(helper, 15, () -> {
            Angling.force(player, "boss");
            hook.retrieve(player.getMainHandItem());
            FishingStartPayload start = Angling.current(player);
            helper.assertTrue(start.look() == Angling.Look.BOSS, "nao era o boss");
            FishingGame game = new FishingGame(start.seed(), start.rules());
            List<Integer> toggles = play(game, 0);
            now[0] += game.tick() * 50L;
            Angling.onEnd(player, new FishingEndPayload(start.id(), toggles));
            if (game.state() != FishingGame.State.WON && tries < 6) {
                later(helper, 2, () -> catchBoss(helper, player, now, tries + 1));
                return;
            }
            List<BossEntity> bosses = helper.getLevel().getEntitiesOfClass(BossEntity.class, player.getBoundingBox().inflate(24));
            near(helper, bosses.size(), 1, "bosses depois da pesca");
            BossEntity boss = bosses.getFirst();
            helper.assertTrue(boss.kind() == BossKind.DROWNED_ADMIRAL, "boss errado: " + boss.kind());
            double surface = helper.absoluteVec(new Vec3(0, 2.9, 0)).y;
            double[] farthest = {0};
            for (int tick = 10; tick < 260; tick++) {
                later(helper, tick, () -> {
                    farthest[0] = Math.max(farthest[0], surface - boss.getY());
                    player.setHealth(900);
                });
            }
            later(helper, 262, () -> {
                Angling.clock = System::currentTimeMillis;
                helper.assertTrue(boss.isAlive(), "o boss sumiu");
                helper.assertTrue(farthest[0] < 1.2, "o boss afundou " + farthest[0]);
                boss.discard();
                finish(helper, player);
            });
        });
    }

    @GameTest(template = PLATFORM, batch = "pesca3", timeoutTicks = 6000)
    public static void drownedAdmiralMoves(GameTestHelper helper) {
        BossTests.everyMove(helper, BossKind.DROWNED_ADMIRAL);
    }

    @GameTest(template = PLATFORM, batch = "pesca4", timeoutTicks = 6000)
    public static void drownedAdmiralParry(GameTestHelper helper) {
        BossTests.everyParry(helper, BossKind.DROWNED_ADMIRAL);
    }
}
