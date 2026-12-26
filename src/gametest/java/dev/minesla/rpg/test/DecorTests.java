package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.StatTests.finish;
import static dev.minesla.rpg.test.StatTests.near;
import static dev.minesla.rpg.test.StatTests.player;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.decor.CounterBlock;
import dev.minesla.rpg.decor.CurtainBlock;
import dev.minesla.rpg.decor.DecorBlock;
import dev.minesla.rpg.decor.DecorBlocks;
import dev.minesla.rpg.decor.DisplayBlock;
import dev.minesla.rpg.decor.KegBlock;
import dev.minesla.rpg.decor.Seat;
import dev.minesla.rpg.decor.StorageBlock;
import dev.minesla.rpg.decor.TrainingDummy;
import dev.minesla.rpg.dungeon.DungeonChestBlock;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.people.Job;
import dev.minesla.rpg.kingdom.people.Resident;
import dev.minesla.rpg.kingdom.people.Residents;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.registry.ModEffects;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Blocos decorativos, bebidas e baús das dungeons. */
@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class DecorTests {
    private static final String PLATFORM = "platform";
    /** O ar logo acima do piso. */
    private static final BlockPos MIDDLE = new BlockPos(2, 2, 2);

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getOptional(Minesla.id(id)).orElseThrow(() -> new IllegalStateException(id));
    }

    private static void floor(GameTestHelper helper) {
        BossTests.floor(helper, 3);
        BlockPos.betweenClosed(-1, 1, -1, 5, 1, 5).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
    }

    private static BlockHitResult hit(GameTestHelper helper, BlockPos pos, Direction face) {
        return new BlockHitResult(helper.absolutePos(pos).getCenter(), face, helper.absolutePos(pos), false);
    }

    /** Usa o item da mão no piso embaixo de {@code pos}. */
    private static void place(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos pos) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit(helper, pos.below(), Direction.UP)));
    }

    /** Um clique direito, com o que estiver na mão. */
    private static void click(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit(helper, pos, Direction.UP));
    }

    private static BlockState state(String id, Direction facing) {
        return DecorBlocks.get(id).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing);
    }

    private static int count(GameTestHelper helper, Block block) {
        return (int) BlockPos.betweenClosedStream(new BlockPos(-3, 1, -3), new BlockPos(7, 6, 7)).filter(pos -> helper.getBlockState(pos).is(block)).count();
    }

    private static int dropped(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(MIDDLE)).inflate(8), drop -> drop.getItem().is(item))
                .stream().mapToInt(drop -> drop.getItem().getCount()).sum();
    }

    /** Toda peça tem nome, item, saque e estado; as grandes entram inteiras, para os quatro lados, e saem inteiras soltando um item só. */
    @GameTest(template = PLATFORM)
    public static void everyPieceBuildsAndBreaksWhole(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<String> bad = DecorBlocks.ids().stream().filter(id -> !BuiltInRegistries.ITEM.containsKey(Minesla.id(id))
                || DecorBlocks.get(id).getLootTable().equals(BuiltInLootTables.EMPTY)
                || level.getServer().reloadableRegistries().getLootTable(DecorBlocks.get(id).getLootTable()) == net.minecraft.world.level.storage.loot.LootTable.EMPTY).toList();
        helper.assertTrue(bad.isEmpty(), "sem item ou saque: " + bad);
        floor(helper);
        for (var entry : DecorBlocks.ALL.entrySet()) {
            if (entry.getKey().cells() == 1 || !(entry.getValue().get() instanceof DecorBlock block)) {
                continue;
            }
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                String name = entry.getKey().id() + " para " + facing;
                block.build(helper.absolutePos(MIDDLE), block.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing), level::setBlockAndUpdate);
                near(helper, count(helper, block), entry.getKey().cells(), "partes de " + name);
                int last = entry.getKey().cells() - 1;
                BlockPos any = helper.absolutePos(MIDDLE).offset(entry.getKey().offset(facing == Direction.EAST ? 0 : last, facing));
                level.destroyBlock(any, facing == Direction.NORTH);
                near(helper, count(helper, block), 0, "sobras de " + name);
            }
            near(helper, dropped(helper, block.asItem()), 1, "itens soltos por " + entry.getKey().id());
        }
        helper.killAllEntities();
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void bigPieceNeedsRoom(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        floor(helper);
        ItemStack throne = new ItemStack(item("nevaria_throne"), 2);
        helper.setBlock(MIDDLE.above(), Blocks.STONE);
        place(helper, player, throne, MIDDLE);
        helper.assertTrue(helper.getBlockState(MIDDLE).isAir() && throne.getCount() == 2, "trono coube sem espaco");
        helper.setBlock(MIDDLE.above(), Blocks.AIR);
        player.moveTo(helper.absoluteVec(new Vec3(0.5, 2, 0.5)));
        place(helper, player, throne, MIDDLE);
        near(helper, count(helper, DecorBlocks.get("nevaria_throne")), 2, "partes do trono");
        near(helper, throne.getCount(), 1, "tronos na mao");
        finish(helper, player);
    }

    /** Um por cadeira, virado para a frente dela, e o lugar some quando a pessoa levanta. */
    @GameTest(template = PLATFORM)
    public static void chairsAreForOne(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ServerPlayer other = player(helper);
        floor(helper);
        helper.setBlock(MIDDLE, state("solaria_chair", Direction.EAST));
        BlockPos chair = helper.absolutePos(MIDDLE);
        click(helper, player, MIDDLE);
        helper.assertTrue(player.getVehicle() instanceof Seat, "nao sentou");
        near(helper, player.getYRot(), Direction.EAST.toYRot(), "para onde olha");
        helper.assertFalse(Seat.isFree(helper.getLevel(), chair), "a cadeira parece livre");
        click(helper, other, MIDDLE);
        helper.assertFalse(other.isPassenger(), "dois na mesma cadeira");
        player.stopRiding();
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(Seat.isFree(helper.getLevel(), chair), "a cadeira ficou ocupada");
            helper.assertFalse(Seat.sit(helper.getLevel(), chair.below(), player), "sentou no chao");
            other.discard();
            helper.getLevel().getServer().getPlayerList().remove(other);
            finish(helper, player);
        });
    }

    /** Barril: enche, serve no copo certo, e a bebida vai para a mesa com Shift e para a boca sem ele. */
    @GameTest(template = PLATFORM)
    public static void kegCupAndTable(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        floor(helper);
        KegBlock keg = (KegBlock) DecorBlocks.get("keg");
        helper.setBlock(MIDDLE, keg.defaultBlockState());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT, 10));
        click(helper, player, MIDDLE);
        near(helper, helper.getBlockState(MIDDLE).getValue(KegBlock.LEVEL), 8, "doses");
        near(helper, player.getMainHandItem().getCount(), 2, "trigo que sobrou");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("crystal_goblet")));
        click(helper, player, MIDDLE);
        helper.assertTrue(player.getMainHandItem().is(item("crystal_goblet")), "cerveja em taca");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("wooden_mug")));
        click(helper, player, MIDDLE);
        helper.assertTrue(player.getMainHandItem().is(item("beer")), "a caneca nao encheu");
        near(helper, helper.getBlockState(MIDDLE).getValue(KegBlock.LEVEL), 7, "doses depois de servir");

        ItemStack beer = player.getMainHandItem();
        BlockPos table = new BlockPos(0, 2, 0);
        place(helper, player, beer, table);
        helper.assertTrue(helper.getBlockState(table).isAir(), "sem Shift a caneca foi para a mesa");
        player.setShiftKeyDown(true);
        place(helper, player, beer, table);
        player.setShiftKeyDown(false);
        helper.assertBlockPresent(DecorBlocks.get("beer"), table);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "a caneca continuou na mao");
        for (int dose = 0; dose < 3; dose++) {
            helper.setBlock(table, DecorBlocks.get("beer"));
            click(helper, player, table);
            helper.assertBlockPresent(DecorBlocks.get("wooden_mug"), table);
        }
        helper.assertTrue(player.hasEffect(ModEffects.ZEST), "sem o efeito da cerveja");
        near(helper, player.getEffect(ModEffects.TIPSY).getAmplifier(), 2, "tontura depois de tres doses");
        click(helper, player, table);
        helper.assertTrue(player.getMainHandItem().is(item("wooden_mug")) && helper.getBlockState(table).isAir(), "a caneca vazia nao voltou para a mao");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void furnitureKeepsAndShowsItems(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        floor(helper);
        DecorBlock wardrobe = (DecorBlock) DecorBlocks.get("umbralia_wardrobe");
        wardrobe.build(helper.absolutePos(MIDDLE), wardrobe.defaultBlockState(), helper.getLevel()::setBlockAndUpdate);
        StorageBlock.Storage storage = helper.getBlockEntity(MIDDLE);
        storage.setItem(20, new ItemStack(Items.DIAMOND, 7));
        BlockPos table = new BlockPos(0, 2, 0);
        helper.setBlock(table, DecorBlocks.get("plate"));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE));
        click(helper, player, table);
        DisplayBlock.Shown plate = helper.getBlockEntity(table);
        helper.assertTrue(plate.item().isEmpty(), "pedra no prato");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD, 3));
        click(helper, player, table);
        helper.assertTrue(plate.item().is(Items.BREAD) && player.getMainHandItem().getCount() == 2, "o pao nao foi para o prato");
        helper.getLevel().destroyBlock(helper.absolutePos(table), true);
        helper.getLevel().destroyBlock(helper.absolutePos(MIDDLE.above()), true);
        near(helper, dropped(helper, Items.BREAD), 1, "pao solto");
        near(helper, dropped(helper, Items.DIAMOND), 7, "diamantes soltos pelo armario");
        near(helper, dropped(helper, item("umbralia_wardrobe")), 1, "armarios soltos");
        helper.killAllEntities();
        finish(helper, player);
    }

    /** Cortinas abrem juntas e o balcão faz a curva. */
    @GameTest(template = PLATFORM)
    public static void neighborsWorkTogether(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        floor(helper);
        for (int a = 0; a < 3; a++) {
            helper.setBlock(new BlockPos(a, 3, 4), state("nevaria_curtain", Direction.NORTH));
            helper.setBlock(new BlockPos(a, 2, 4), state("nevaria_curtain", Direction.NORTH));
        }
        click(helper, player, new BlockPos(0, 2, 4));
        helper.assertTrue(helper.getBlockState(new BlockPos(2, 3, 4)).getValue(CurtainBlock.OPEN), "a ultima cortina ficou fechada");
        player.moveTo(helper.absoluteVec(new Vec3(4.5, 2, 4.5)), 0, 0);
        helper.setBlock(new BlockPos(1, 2, 1), state("nevaria_counter", Direction.NORTH));
        helper.setBlock(new BlockPos(0, 2, 1), state("nevaria_counter", Direction.NORTH));
        helper.setBlock(new BlockPos(1, 2, 2), state("nevaria_counter", Direction.EAST));
        helper.setBlock(new BlockPos(1, 2, 1), Blocks.AIR);
        place(helper, player, new ItemStack(item("nevaria_counter")), new BlockPos(1, 2, 1));
        helper.assertTrue(helper.getBlockState(new BlockPos(1, 2, 1)).getBlock() instanceof CounterBlock, "o balcao nao foi colocado");
        helper.assertTrue(helper.getBlockState(new BlockPos(1, 2, 1)).getValue(CounterBlock.SHAPE) != StairsShape.STRAIGHT, "o balcao nao fez a curva");
        finish(helper, player);
    }

    @GameTest(template = PLATFORM)
    public static void dummyNeverFalls(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        floor(helper);
        ItemStack kit = new ItemStack(item("training_dummy"));
        player.moveTo(helper.absoluteVec(new Vec3(0.5, 2, 0.5)));
        place(helper, player, kit, MIDDLE);
        TrainingDummy dummy = helper.getEntities(ModEntities.TRAINING_DUMMY.get()).getFirst();
        dummy.hurt(helper.getLevel().damageSources().playerAttack(player), 50);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(dummy.isAlive() && dummy.getHealth() == dummy.getMaxHealth(), "o boneco se feriu");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.setShiftKeyDown(true);
            dummy.interact(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(dummy.isRemoved() && player.getInventory().countItem(item("training_dummy")) == 1, "o boneco nao foi guardado");
            finish(helper, player);
        });
    }

    /** Os 18 baús guardam 27 pilhas, lembram do saque sorteado e soltam tudo. */
    @GameTest(template = PLATFORM)
    public static void dungeonChestsHoldLoot(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        floor(helper);
        near(helper, DungeonChestBlock.ALL.size(), 18, "baus");
        DungeonChestBlock.ALL.forEach((theme, block) -> {
            helper.setBlock(MIDDLE, block.get());
            DungeonChestBlock.Box box = helper.getBlockEntity(MIDDLE);
            box.setLootTable(theme.loot(false), 5);
            box.loadWithComponents(box.saveWithoutMetadata(helper.getLevel().registryAccess()), helper.getLevel().registryAccess());
            box.unpackLootTable(player);
            helper.assertTrue(box.getContainerSize() == 27 && !box.isEmpty(), theme + " veio vazio");
            box.clearContent();
            box.setItem(26, new ItemStack(Items.EMERALD, 2));
            helper.getLevel().destroyBlock(helper.absolutePos(MIDDLE), true);
            near(helper, dropped(helper, block.get().asItem()), 1, theme + ": baus soltos");
        });
        near(helper, dropped(helper, Items.EMERALD), 36, "esmeraldas soltas");
        helper.killAllEntities();
        finish(helper, player);
    }

    /** Os fregueses têm cada um a sua cadeira e passam só parte do dia nela. */
    @GameTest(template = PLATFORM)
    public static void patronsHaveTheirOwnChairs(GameTestHelper helper) {
        Site capital = new Site(Country.NEVARIA, 0, 0, 70, -5000, 60);
        List<Resident> patrons = Residents.of(capital).stream().filter(person -> person.job() == Job.PATRON).toList();
        helper.assertTrue(patrons.size() >= 10, "so " + patrons.size() + " fregueses");
        near(helper, patrons.stream().map(Resident::work).collect(Collectors.toSet()).size(), patrons.size(), "cadeiras diferentes");
        for (Resident patron : patrons) {
            long seated = java.util.stream.LongStream.range(0, 240).filter(step -> patron.where(24000 + step * 100) != null).count();
            near(helper, seated, 80, "horas sentado");
        }
        helper.assertTrue(CityPlan.of(capital).lots().size() > 0, "cidade vazia");
        helper.succeed();
    }
}
