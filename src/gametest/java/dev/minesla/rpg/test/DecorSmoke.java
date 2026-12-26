package dev.minesla.rpg.test;

import static dev.minesla.rpg.test.SmokeClient.command;
import static dev.minesla.rpg.test.SmokeClient.shot;
import static dev.minesla.rpg.test.SmokeClient.step;

import dev.minesla.rpg.decor.DecorBlock;
import dev.minesla.rpg.decor.DecorBlocks;
import dev.minesla.rpg.decor.DisplayBlock;
import dev.minesla.rpg.decor.Drink;
import dev.minesla.rpg.decor.KegBlock;
import dev.minesla.rpg.decor.Seat;
import dev.minesla.rpg.decor.TrainingDummy;
import dev.minesla.rpg.dungeon.DungeonChestBlock;
import dev.minesla.rpg.dungeon.DungeonTheme;
import dev.minesla.rpg.entity.ModEntities;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Os blocos decorativos: {@code decoracao} mostra tudo; {@code decoracao:reinos}, {@code :comuns} ou {@code :uso}, uma parte. */
final class DecorSmoke {
    private static final int Y = -60;
    private static final String[] STYLES = {"nevaria", "trovalia", "solaria", "umbralia", "cindaria", "estelaria"};
    private static final Direction N = Direction.NORTH;
    private static final Direction E = Direction.EAST;
    private static final Direction S = Direction.SOUTH;
    private static final Direction W = Direction.WEST;

    private DecorSmoke() {}

    static void script(String name) {
        SmokeClient.prepareStudio();
        command(1, "gamemode creative");
        String part = name.contains(":") ? name.substring(name.indexOf(':') + 1) : "";
        if (part.isEmpty() || part.equals("reinos")) {
            for (int i = 0; i < STYLES.length; i++) {
                room(STYLES[i], i * 40);
            }
        }
        if (part.isEmpty() || part.equals("comuns")) {
            common(300);
        }
        if (part.isEmpty() || part.equals("uso")) {
            use(400);
        }
        if (part.isEmpty() || part.equals("baus")) {
            chests(500);
        }
    }

    private static ServerLevel level() {
        return Minecraft.getInstance().getSingleplayerServer().overworld();
    }

    private static void put(String id, int x, int y, int z, Direction facing) {
        ServerLevel level = level();
        Block block = DecorBlocks.get(id);
        BlockPos pos = new BlockPos(x, Y + y, z);
        if (block instanceof DecorBlock decor) {
            decor.build(pos, decor.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing), (at, state) ->
                    level.setBlock(at, Block.updateFromNeighbourShapes(state, level, at), Block.UPDATE_ALL));
        } else {
            level.setBlock(pos, Block.updateFromNeighbourShapes(block.defaultBlockState(), level, pos), Block.UPDATE_ALL);
        }
    }

    private static void fill(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        BlockPos.betweenClosed(x0, Y + y0, z0, x1, Y + y1, z1).forEach(pos -> level().setBlock(pos, block.defaultBlockState(), Block.UPDATE_ALL));
    }

    private static void server(Runnable action) {
        step(2, () -> Minecraft.getInstance().getSingleplayerServer().execute(action));
    }

    /** Um quarto, um salão e um pedaço de rua com todas as peças de um reino. */
    private static void room(String s, int x) {
        command(1, "tp @s " + (x + 7) + " -56 -6 0 20");
        server(() -> {
            fill(x - 2, -1, -8, x + 34, -1, 9, Blocks.SMOOTH_STONE);
            fill(x - 1, 0, 7, x + 15, 5, 7, Blocks.WHITE_TERRACOTTA);
            put(s + "_fireplace", x, 0, 6, N);
            put(s + "_bookcase", x + 3, 0, 6, N);
            put(s + "_bookcase", x + 3, 1, 6, N);
            put(s + "_wardrobe", x + 4, 0, 6, N);
            put(s + "_dresser", x + 5, 0, 6, N);
            put(s + "_candelabra", x + 5, 1, 6, N);
            put(s + "_throne", x + 7, 0, 6, N);
            put(s + "_armor_display", x + 9, 0, 6, N);
            put(s + "_vase", x + 10, 0, 6, N);
            for (int a = 11; a < 14; a++) {
                fill(x + a, 1, 7, x + a, 2, 7, Blocks.GLASS);
                put(s + "_curtain", x + a, 1, 6, N);
                put(s + "_curtain", x + a, 2, 6, N);
            }
            put(s + "_standard", x + 6, 1, 6, N);
            put(s + "_standard", x + 8, 1, 6, N);
            put(s + "_wall_lantern", x + 10, 2, 6, N);
            for (int a = 0; a < 3; a++) {
                fill(x + 4 + a, 4, 7, x + 4 + a, 4, 7, Blocks.AIR);
                put(s + "_crest_glass", x + 4 + a, 4, 7, N);
            }
            for (int b = 0; b < 6; b++) {
                put(s + "_runner", x + 7, 0, b, N);
            }
            put(s + "_double_bed", x + 12, 0, 4, S);
            for (int a = 1; a <= 3; a++) {
                put(s + "_table", x + a, 0, 2, N);
                put(s + "_table", x + a, 0, 1, N);
                put(s + "_chair", x + a, 0, 3, N);
            }
            put("beer", x + 1, 1, 1, N);
            put("bread_basket", x + 2, 1, 2, N);
            put("red_wine", x + 3, 1, 1, N);
            put(s + "_stool", x + 2, 0, 0, S);
            put(s + "_armchair", x, 0, 4, E);
            put(s + "_bench", x + 10, 0, 1, N);
            fill(x + 2, 4, 2, x + 2, 4, 2, Blocks.SPRUCE_PLANKS);
            put(s + "_chandelier", x + 2, 3, 2, N);
            put(s + "_screen", x + 9, 0, 4, N);
            // Rua e balcão
            fill(x + 18, 0, 7, x + 33, 3, 7, Blocks.STONE_BRICKS);
            put(s + "_street_lamp", x + 18, 0, 3, N);
            put(s + "_statue", x + 20, 0, 4, N);
            put(s + "_flower_box", x + 22, 1, 6, N);
            put(s + "_flower_box", x + 23, 1, 6, N);
            for (int a = 18; a < 24; a++) {
                put(s + "_fence", x + a, 0, 1, N);
            }
            for (int a = 26; a < 30; a++) {
                put(s + "_counter", x + a, 0, 3, N);
            }
            put(s + "_counter", x + 30, 0, 3, N);
            put(s + "_counter", x + 30, 0, 4, E);
            put(s + "_counter", x + 30, 0, 5, E);
            put(s + "_counter_gate", x + 30, 0, 6, E);
            put(s + "_counter", x + 25, 0, 3, N);
            put(s + "_counter", x + 25, 0, 2, W);
            put(s + "_wall_lantern", x + 28, 2, 6, N);
            put("keg", x + 27, 1, 3, N);
        });
        step(1, () -> SmokeClient.view(new Vec3(x + 7, -55.2, -5.5), new BlockPos(x + 7, -59, 5)));
        shot(50, "1-" + s + "-sala");
        step(1, () -> SmokeClient.view(new Vec3(x + 25, -55.5, -4.5), new BlockPos(x + 25, -59, 4)));
        shot(30, "1-" + s + "-rua");
    }

    private static void common(int x) {
        command(1, "tp @s " + (x + 8) + " -56 -6 0 20");
        server(() -> {
            fill(x - 2, -1, -8, x + 70, -1, 9, Blocks.STRIPPED_SPRUCE_WOOD);
            fill(x - 1, 0, 7, x + 16, 5, 7, Blocks.BRICKS);
            for (int a = 0; a < 16; a++) {
                put("nevaria_table", x + a, 0, 2, N);
            }
            String[] table = {"wooden_mug", "beer", "mead", "cider", "hot_tea", "crystal_goblet", "red_wine", "white_wine", "berry_wine", "bottles", "plate", "cheese_board",
                    "bread_basket", "fruit_bowl", "coin_pile", "coin_hoard"};
            for (int a = 0; a < table.length; a++) {
                put(table[a], x + a, 1, 2, N);
            }
            if (level().getBlockEntity(new BlockPos(x + 10, Y + 1, 2)) instanceof DisplayBlock.Shown shown) {
                shown.show(Items.COOKED_BEEF.getDefaultInstance());
            }
            String[] shelf = {"book_pile", "scrolls", "open_map", "quill", "open_treasure", "crate", "sacks", "price_sign"};
            for (int a = 0; a < shelf.length; a++) {
                put(shelf[a], x + a * 2, 0, 0, N);
            }
            put("keg", x, 0, 6, N);
            BlockState keg = DecorBlocks.get("keg").defaultBlockState();
            level().setBlock(new BlockPos(x, Y + 1, 6), ((KegBlock) keg.getBlock()).with(keg, Drink.BEER, 8), Block.UPDATE_ALL);
            put("wine_rack", x + 1, 0, 6, N);
            put("wine_rack", x + 1, 1, 6, N);
            put("mirror", x + 3, 0, 6, N);
            put("wall_clock", x + 4, 2, 6, N);
            put("weapon_rack", x + 5, 1, 6, N);
            put("weapon_rack", x + 6, 1, 6, N);
            Item[] arms = {Items.DIAMOND_SWORD, Items.IRON_AXE};
            for (int a = 0; a < 2; a++) {
                if (level().getBlockEntity(new BlockPos(x + 5 + a, Y + 1, 6)) instanceof DisplayBlock.Shown shown) {
                    shown.show(arms[a].getDefaultInstance());
                }
            }
            put("quest_board", x + 8, 0, 6, N);
            put("training_target", x + 11, 0, 6, N);
            put("fur_rug", x + 12, 0, 5, N);
            TrainingDummy dummy = new TrainingDummy(ModEntities.TRAINING_DUMMY.get(), level());
            dummy.moveTo(x + 14.5, Y, 5.5, 180, 0);
            dummy.setYBodyRot(180);
            level().addFreshEntity(dummy);
        });
        step(1, () -> SmokeClient.view(new Vec3(x + 8, -55.6, -5), new BlockPos(x + 8, -59, 4)));
        shot(50, "2-taverna");
        step(1, () -> SmokeClient.view(new Vec3(x + 4, -57.2, -0.6), new BlockPos(x + 4, -59, 3)));
        shot(20, "2-mesa-a");
        step(1, () -> SmokeClient.view(new Vec3(x + 12, -57.2, -0.6), new BlockPos(x + 12, -59, 3)));
        shot(20, "2-mesa-b");
        command(1, "tp @s " + (x + 28) + " -56 -6 0 20");
        server(() -> {
            // Uma barraca de verdade, montada em peças.
            stall(x + 22, "red", new String[] {"crate_of_fruit", "crate_of_vegetables", "crate_of_bread"});
            stall(x + 29, "blue", new String[] {"crate_of_fish", "crate_of_flowers", "crate_of_fruit"});
            put("cart", x + 36, 0, 3, N);
            put("well", x + 41, 0, 4, N);
            for (int a = 0; a < 5; a++) {
                for (int b = 0; b < 5; b++) {
                    put(a == 2 && b == 2 ? "fountain_spout" : "fountain_basin", x + 44 + a, 0, 2 + b, N);
                }
            }
            for (int a = 0; a < 5; a++) {
                for (int b = 0; b < 5; b++) {
                    BlockPos pos = new BlockPos(x + 44 + a, Y, 2 + b);
                    level().setBlock(pos, Block.updateFromNeighbourShapes(level().getBlockState(pos), level(), pos), Block.UPDATE_ALL);
                }
            }
        });
        step(1, () -> SmokeClient.view(new Vec3(x + 27.5, -56, -4), new BlockPos(x + 27, -59, 3)));
        shot(50, "2-barracas");
        step(1, () -> SmokeClient.view(new Vec3(x + 42, -55.5, -4), new BlockPos(x + 42, -59, 4)));
        shot(30, "2-cidade");
        command(1, "tp @s " + (x + 58) + " -56 -6 0 20");
        server(() -> {
            fill(x + 50, 0, 7, x + 69, 7, 7, Blocks.STONE_BRICKS);
            List<String> trophies = DecorBlocks.ids().stream().filter(id -> id.startsWith("trophy_")).toList();
            for (int i = 0; i < trophies.size(); i++) {
                put(trophies.get(i), x + 51 + i % 9 * 2, 3 + i / 9 * 2, 6, N);
            }
            List<String> signs = DecorBlocks.ids().stream().filter(id -> id.startsWith("sign_")).toList();
            for (int i = 0; i < signs.size(); i++) {
                fill(x + 51 + i, 1, 3, x + 51 + i, 1, 3, Blocks.SPRUCE_PLANKS);
                put(signs.get(i), x + 50 + i, 1, 3, W);
            }
        });
        step(1, () -> SmokeClient.view(new Vec3(x + 59, -56, -3), new BlockPos(x + 59, -57, 6)));
        shot(50, "2-trofeus");
        step(1, () -> SmokeClient.view(new Vec3(x + 46, -57.5, -3.5), new BlockPos(x + 56, -58, 3)));
        shot(20, "2-placas");
    }

    private static void stall(int x, String color, String[] goods) {
        for (int a : new int[] {0, 4}) {
            for (int b : new int[] {2, 4}) {
                put("stall_post", x + a, 0, b, N);
                put("stall_post", x + a, 1, b, N);
            }
        }
        for (int a = 0; a < 5; a++) {
            put(color + "_awning", x + a, 2, 3, N);
            put(color + "_awning_edge", x + a, 2, 2, N);
            put(color + "_awning_edge", x + a, 2, 4, S);
            put("bunting", x + a, 1, 1, N);
        }
        put(color + "_awning_corner", x, 2, 2, N);
        put(color + "_awning_corner", x + 4, 2, 2, E);
        for (int a = 1; a < 4; a++) {
            put("stall_counter", x + a, 0, 2, N);
            put(goods[a - 1], x + a, 1, 2, N);
        }
        put("hanging_food", x + 1, 1, 4, N);
        put("hanging_herbs", x + 3, 1, 4, N);
        put("price_sign", x + 4, 0, 1, N);
    }

    /** Os 18 baús, fechados e abertos, e os do boss atrás. */
    private static void chests(int x) {
        command(1, "tp @s " + (x + 5) + ".5 -60 -14.5 0 10");
        List<DungeonTheme> themes = List.copyOf(DungeonChestBlock.ALL.keySet());
        server(() -> {
            fill(x - 6, -1, -20, x + 40, -1, 9, Blocks.SMOOTH_STONE);
            for (int i = 0; i < themes.size(); i++) {
                BlockState state = DungeonChestBlock.ALL.get(themes.get(i)).get().defaultBlockState();
                BlockPos at = new BlockPos(x + i % 6 * 2, Y + (i < 6 ? 0 : i < 12 ? 2 : 4), i < 6 ? 0 : i < 12 ? 2 : 4);
                for (int down = Y; down < at.getY(); down++) {
                    level().setBlockAndUpdate(at.atY(down), Blocks.POLISHED_ANDESITE.defaultBlockState());
                }
                level().setBlockAndUpdate(at, state);
                if (themes.get(i).isQuest()) {
                    level().setBlockAndUpdate(new BlockPos(x + 16 + (i - 6) % 6 * 3, Y + (i < 12 ? 0 : 3), i < 12 ? 0 : 3), state.setValue(DungeonChestBlock.BOSS, true));
                }
            }
        });
        for (int row = 0; row < 3; row++) {
            Vec3 at = new Vec3(x + 5.5, Y + 3 + row * 2, -4.6 + row * 2);
            BlockPos to = new BlockPos(x + 5, Y + row * 2, row * 2);
            step(1, () -> SmokeClient.view(at, to));
            shot(row == 0 ? 50 : 12, "4-baus-" + row + "-fechados");
        }
        server(() -> BlockPos.betweenClosed(x, Y, 0, x + 34, Y + 5, 5).forEach(pos -> {
            if (level().getBlockState(pos).getBlock() instanceof DungeonChestBlock) {
                level().blockEvent(pos.immutable(), level().getBlockState(pos).getBlock(), 1, 1);
            }
        }));
        for (int row = 2; row >= 0; row--) {
            Vec3 at = new Vec3(x + 5.5, Y + 3 + row * 2, -4.6 + row * 2);
            BlockPos to = new BlockPos(x + 5, Y + row * 2, row * 2);
            step(1, () -> SmokeClient.view(at, to));
            shot(row == 2 ? 40 : 12, "4-baus-" + row + "-abertos");
        }
        step(1, () -> SmokeClient.view(new Vec3(x + 24, Y + 4.5, -6.5), new BlockPos(x + 24, Y + 2, 1)));
        shot(12, "4-baus-boss");
    }

    /** Sentar, deitar, beber demais e bater no boneco. */
    private static void use(int x) {
        command(1, "tp @s " + (x + 2) + ".5 -60 0.5 0 10");
        server(() -> {
            fill(x - 4, -1, -6, x + 12, -1, 9, Blocks.SMOOTH_STONE);
            String[] seats = {"nevaria_chair", "solaria_throne", "umbralia_armchair", "estelaria_stool", "trovalia_bench"};
            for (int i = 0; i < seats.length; i++) {
                put(seats[i], x + i * 2, 0, 4, N);
            }
        });
        step(5, () -> Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        for (int i = 0; i < 5; i++) {
            int seat = i;
            server(() -> {
                var player = level().players().getFirst();
                player.stopRiding();
                player.teleportTo(x + seat * 2 + 0.5, Y, 2.5);
            });
            step(10, () -> Minecraft.getInstance().getSingleplayerServer().execute(() ->
                    Seat.sit(level(), new BlockPos(x + seat * 2, Y, 4), level().players().getFirst())));
            shot(25, "3-sentado-" + i);
        }
        command(5, "ride @s dismount");
        step(1, () -> Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON));
        command(1, "effect give @s minesla:tipsy 60 4");
        shot(30, "3-tonto-a");
        shot(20, "3-tonto-b");
    }
}
