package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.StatTests.finish;
import static dev.minesla.rpg.test.StatTests.near;
import static dev.minesla.rpg.test.StatTests.player;

import dev.minesla.rpg.kingdom.PlayerBlocks;
import dev.minesla.rpg.kingdom.crime.CrimeData;
import dev.minesla.rpg.kingdom.crime.Locks;
import dev.minesla.rpg.registry.ModComponents;
import dev.minesla.rpg.registry.ModItems;
import dev.minesla.rpg.stats.PlayerStats;
import dev.minesla.rpg.stats.Stat;
import dev.minesla.rpg.stats.StatService;
import dev.minesla.rpg.utility.Gadget;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A chave pessoal. As regras de construir nas cidades são conferidas em uma cidade de verdade, com {@code -Proteiro=reino:construir}. */
@GameTestHolder("minesla_tests")
@PrefixGameTestTemplate(false)
public final class KeyTests {
    private static final String PLATFORM = "platform";

    private static BlockPos put(GameTestHelper helper, BlockPos at, BlockState state) {
        helper.getLevel().setBlock(helper.absolutePos(at), state, Block.UPDATE_ALL);
        return helper.absolutePos(at);
    }

    private static boolean use(ServerPlayer player, BlockPos at) {
        return Locks.handle(player, at, player.level().getBlockState(at));
    }

    static void place(ServerPlayer player, ItemStack stack, BlockPos on, Direction face) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItemOn(player, player.level(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(on.getCenter().relative(face, 0.5), face, on, false));
    }

    private static BlockPos door(GameTestHelper helper, BlockPos at, Block door) {
        put(helper, at.above(), door.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        return put(helper, at, door.defaultBlockState());
    }

    @GameTest(template = PLATFORM)
    public static void keysTakeTheirOwnersId(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        ServerPlayer friend = player(helper);
        ServerPlayer thief = player(helper);
        ServerLevel level = helper.getLevel();
        StatService.set(thief, new PlayerStats(300, 0, 0, Map.of(Stat.STRENGTH, 150)));
        ItemStack blank = ModItems.PERSONAL_KEY.toStack(3);
        owner.setItemInHand(InteractionHand.MAIN_HAND, blank);
        BlockPos chest = put(helper, new BlockPos(1, 2, 1), Blocks.CHEST.defaultBlockState());
        helper.assertTrue(use(owner, chest) && Locks.isLocked(level, chest), "nao trancou");
        near(helper, blank.getCount(), 2, "chaves em branco que sobraram");
        ItemStack key = owner.getInventory().items.stream().filter(stack -> stack.has(ModComponents.OWNER_KEY)).findFirst().orElseThrow();
        helper.assertTrue(key.getCount() == 1 && key.get(ModComponents.OWNER_KEY).owner().equals(owner.getUUID()), "a chave nao ganhou o id");
        helper.assertTrue(!use(friend, chest) == false, "abriu sem chave");
        // Nem gazua, nem chave arcana, nem força.
        thief.setItemInHand(InteractionHand.MAIN_HAND, Gadget.ARCANE_KEY.stack());
        helper.assertTrue(use(thief, chest) && !thief.getMainHandItem().isEmpty(), "a chave arcana foi gasta");
        thief.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        thief.setShiftKeyDown(true);
        helper.assertTrue(use(thief, chest) && Locks.isLocked(level, chest), "a forca arrombou");
        thief.setShiftKeyDown(false);
        thief.gameMode.destroyBlock(chest);
        helper.assertTrue(level.getBlockState(chest).is(Blocks.CHEST), "quebraram o bau trancado");
        // Uma chave de outra pessoa não serve; uma cópia da do dono, em qualquer lugar do inventário, sim.
        ItemStack copy = key.copy();
        friend.getInventory().setItem(20, copy);
        helper.assertTrue(!use(friend, chest) && Locks.isFree(friend, chest) && !Locks.isFree(thief, chest), "a chave do dono nao abriu");
        friend.setShiftKeyDown(true);
        use(friend, chest);
        helper.assertTrue(Locks.isLocked(level, chest), "quem so tem a chave destrancou de vez");
        friend.setShiftKeyDown(false);
        // A mesma chave vale para tudo: portas de madeira e de ferro, alçapões, porteiras e barris.
        owner.setItemInHand(InteractionHand.MAIN_HAND, key);
        BlockPos wood = door(helper, new BlockPos(3, 2, 1), Blocks.OAK_DOOR);
        BlockPos iron = door(helper, new BlockPos(5, 2, 1), Blocks.IRON_DOOR);
        BlockPos hatch = put(helper, new BlockPos(1, 2, 4), Blocks.OAK_TRAPDOOR.defaultBlockState());
        BlockPos gate = put(helper, new BlockPos(3, 2, 4), Blocks.OAK_FENCE_GATE.defaultBlockState());
        BlockPos barrel = put(helper, new BlockPos(5, 2, 4), Blocks.BARREL.defaultBlockState());
        for (BlockPos at : new BlockPos[] {wood, iron, hatch, gate, barrel}) {
            helper.assertTrue(use(owner, at) && Locks.isLocked(level, at), "nao trancou " + level.getBlockState(at));
            helper.assertTrue(use(thief, at), "abriu sem chave " + level.getBlockState(at));
        }
        helper.assertTrue(Locks.isLocked(level, wood.above()), "a parte de cima da porta ficou aberta");
        helper.assertTrue(!use(friend, wood) && use(friend, iron) && level.getBlockState(iron).getValue(DoorBlock.OPEN), "a porta de ferro nao abriu com a chave");
        put(helper, new BlockPos(3, 2, 2), Blocks.REDSTONE_BLOCK.defaultBlockState());
        helper.assertTrue(!level.getBlockState(wood).getValue(DoorBlock.OPEN), "redstone abriu a porta trancada");
        thief.gameMode.destroyBlock(wood.below());
        helper.assertTrue(level.getBlockState(wood).is(Blocks.OAK_DOOR), "tiraram o chao da porta");
        level.explode(null, wood.getX() + 0.5, wood.getY() + 0.5, wood.getZ() + 2, 4, Level.ExplosionInteraction.TNT);
        helper.assertTrue(level.getBlockState(wood).is(Blocks.OAK_DOOR) && level.getBlockState(barrel).is(Blocks.BARREL), "a explosao abriu o que estava trancado");
        CrimeData saved = CrimeData.load(CrimeData.of(level).save(new CompoundTag(), level.registryAccess()), level.registryAccess());
        helper.assertTrue(owner.getUUID().equals(saved.padlock(level.dimension().location() + "@" + barrel.toShortString())), "a tranca nao foi salva");
        helper.assertTrue(saved.save(new CompoundTag(), level.registryAccess()).getCompound("keyed").contains(level.dimension().location() + "@" + barrel.toShortString()), "virou cadeado");
        owner.setShiftKeyDown(true);
        for (BlockPos at : new BlockPos[] {chest, wood, iron, hatch, gate, barrel}) {
            helper.assertTrue(use(owner, at) && !Locks.isLocked(level, at), "o dono nao destrancou " + level.getBlockState(at));
        }
        helper.assertTrue(!owner.getInventory().contains(Gadget.PADLOCK.stack()), "ganhou um cadeado de graca");
        finish(helper, owner);
        finish(helper, friend);
        finish(helper, thief);
    }

    /** Baús duplos, funis e cadeados com a chave. */
    @GameTest(template = PLATFORM)
    public static void lockedChestsStayClosed(GameTestHelper helper) {
        ServerPlayer owner = player(helper);
        ServerPlayer thief = player(helper);
        ServerLevel level = helper.getLevel();
        thief.moveTo(helper.absolutePos(new BlockPos(3, 2, 6)).getBottomCenter());
        BlockPos chest = put(helper, new BlockPos(3, 2, 3), Blocks.CHEST.defaultBlockState());
        owner.setItemInHand(InteractionHand.MAIN_HAND, ModItems.PERSONAL_KEY.toStack());
        use(owner, chest);
        helper.assertTrue(owner.getMainHandItem().has(ModComponents.OWNER_KEY), "a chave da mao nao ganhou o id");
        for (Direction side : new Direction[] {Direction.EAST, Direction.WEST}) {
            // Agachar e clicar no lado do baú junta os dois.
            thief.setShiftKeyDown(true);
            place(thief, new ItemStack(Items.CHEST), chest, side);
            helper.assertTrue(level.getBlockState(chest).getValue(ChestBlock.TYPE) == ChestType.SINGLE && level.getBlockState(chest.relative(side)).isAir(), "juntou um bau ao trancado, " + side);
            helper.assertTrue(thief.getMainHandItem().is(Items.CHEST), "perdeu o bau recusado");
        }
        for (ChestType type : new ChestType[] {ChestType.LEFT, ChestType.RIGHT}) {
            BlockState half = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.TYPE, type);
            BlockPos other = chest.relative(ChestBlock.getConnectedDirection(half));
            level.setBlock(chest, half, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            level.setBlock(other, half.setValue(ChestBlock.TYPE, type.getOpposite()), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            helper.assertTrue(Locks.isLocked(level, chest) && Locks.isLocked(level, other), "uma metade do bau duplo ficou aberta, " + type);
            level.setBlock(other, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        level.setBlock(chest, Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        BlockPos under = put(helper, new BlockPos(3, 1, 3), Blocks.HOPPER.defaultBlockState());
        ((ChestBlockEntity) level.getBlockEntity(chest)).setItem(0, new ItemStack(Items.DIAMOND, 4));
        HopperBlockEntity hopper = (HopperBlockEntity) level.getBlockEntity(under);
        helper.assertTrue(!HopperBlockEntity.suckInItems(level, hopper), "o funil esvaziou o bau trancado");
        owner.setShiftKeyDown(true);
        use(owner, chest);
        helper.assertTrue(HopperBlockEntity.suckInItems(level, hopper), "o funil nao funciona em um bau comum");
        // Uma tranca que ficou para trás não vale para o que for posto ali depois.
        use(owner, chest);
        owner.setShiftKeyDown(false);
        use(owner, chest);
        helper.assertTrue(Locks.isLocked(level, chest), "nao trancou de novo");
        level.setBlock(chest, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        thief.setShiftKeyDown(false);
        place(thief, new ItemStack(Items.CHEST), under, Direction.UP);
        thief.setShiftKeyDown(true);
        place(thief, new ItemStack(Items.CHEST), under, Direction.UP);
        helper.assertTrue(level.getBlockState(chest).is(Blocks.CHEST) && !Locks.isLocked(level, chest), "o bau novo nasceu trancado");
        finish(helper, owner);
        finish(helper, thief);
    }

    @GameTest(template = PLATFORM)
    public static void placedBlocksAreSaved(GameTestHelper helper) {
        LongOpenHashSet marks = new LongOpenHashSet(new long[] {new BlockPos(-5000, 70, 12).asLong(), new BlockPos(3, -60, -9).asLong()});
        var saved = PlayerBlocks.CODEC.encodeStart(NbtOps.INSTANCE, marks).getOrThrow();
        helper.assertTrue(PlayerBlocks.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().equals(marks), "as anotacoes mudaram ao salvar");
        helper.succeed();
    }
}
