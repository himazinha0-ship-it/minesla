package dev.minesla.rpg.kingdom.city;

import dev.minesla.rpg.kingdom.world.Country;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Os móveis e enfeites de uma casa. Cada família tem um ofício ou gosto, que junto com o bairro e o país decide o que há nos cômodos.
 * Tudo sai de um sorteio à parte ({@link Canvas#taste}), então mudar aqui não muda a forma das casas.
 */
final class Homes {
    /** O que a família faz: algumas peças de encostar e algumas de pendurar. */
    private enum Family {
        COOK(List.of("sacks", "crate_of_bread", "wine_rack", "crate_of_vegetables"), List.of("wall_clock")),
        SCHOLAR(List.of("minecraft:lectern", "book_pile", "minecraft:cartography_table", "scrolls"), List.of("wall_clock", "mirror")),
        HUNTER(List.of("crate", "minecraft:fletching_table", "armor_display", "sacks"), List.of("weapon_rack")),
        GARDENER(List.of("vase", "crate_of_flowers", "minecraft:composter", "vase"), List.of("mirror")),
        BREWER(List.of("wine_rack", "minecraft:barrel", "keg", "bottles"), List.of("wall_clock")),
        CRAFTER(List.of("minecraft:loom", "minecraft:crafting_table", "minecraft:smithing_table", "crate"), List.of("weapon_rack", "wall_clock")),
        HEALER(List.of("minecraft:cauldron", "bottles", "vase", "sacks"), List.of("mirror"));

        private final List<String> things;
        private final List<String> hung;

        Family(List<String> things, List<String> hung) {
            this.things = things;
            this.hung = hung;
        }
    }

    private static final String[] RICH_MEALS = {"candelabra", "fruit_bowl", "red_wine", "white_wine", "vase", "cheese_board"};
    private static final String[] MEALS = {"bread_basket", "fruit_bowl", "cheese_board", "vase", "wooden_mug", "beer", "book_pile", "hot_tea"};
    private static final String[] POOR_MEALS = {"wooden_mug", "bread_basket", "wooden_mug"};
    private static final String[] PAPERS = {"quill", "open_map", "scrolls", "book_pile"};
    private static final String[] TOPS = {"vase", "candelabra", "book_pile", "fruit_bowl", "bottles"};

    private final Canvas c;
    private final Look look;
    private final RandomSource taste;
    private final Family family;
    private final boolean rich;
    private final boolean poor;

    Homes(Canvas c, District.Style style, Look look) {
        this.c = c;
        this.look = look;
        taste = c.taste();
        rich = style == District.Style.NOBLE || style == District.Style.PALE;
        poor = style == District.Style.POOR;
        family = switch (style) {
            case ARCANE -> pick(Family.SCHOLAR, Family.HEALER, Family.SCHOLAR);
            case STONE -> pick(Family.CRAFTER, Family.HUNTER, Family.BREWER);
            case WOOD, POOR -> pick(Family.GARDENER, Family.COOK, Family.HUNTER, Family.CRAFTER);
            default -> Family.values()[taste.nextInt(Family.values().length)];
        };
    }

    @SafeVarargs
    private <T> T pick(T... options) {
        return options[taste.nextInt(options.length)];
    }

    /** A peça que só as casas daquele país costumam ter. */
    private String custom() {
        return switch (c.palette.country) {
            case NEVARIA -> "minecraft:bookshelf";
            case TROVALIA -> "crate";
            case SOLARIA, ESTELARIA -> "screen";
            case UMBRALIA -> "bottles";
            case CINDARIA -> "armor_display";
        };
    }

    /** Escada de mão entre os andares, luz em todos e os cômodos: sala e cozinha embaixo, escritório no meio e quarto no alto. */
    void inside(int a0, int b0, int a1, int b1, int floors, int spacing, int hearth, int over) {
        int door = (a0 + a1) / 2;
        int ladder = a0 + 1;
        boolean curtains = rich || !poor && taste.nextInt(3) > 0;
        BlockState rungs = Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
        for (int floor = 0; floor < floors; floor++) {
            int y = floor * Houses.FLOOR + 1;
            Room room = new Room(c, taste, a0 + 1, floor > 0 ? b0 + 1 - over : b0 + 1, a1 - 1, b1 - 1, y);
            room.block(hearth, b1 - 2);
            if (floor == 0) {
                room.keep(hearth == a0 + 1 ? hearth + 1 : hearth - 1, b1 - 2);
                for (int b = b0 + 1; b <= b0 + 2; b++) {
                    room.keep(door, b);
                }
            }
            if (floors > 1) {
                room.keep(ladder, b0 + 1);
                room.keep(ladder + 1, b0 + 1);
                room.keep(ladder, b0 + 2);
                for (int i = 0; i < Houses.FLOOR && floor < floors - 1; i++) {
                    c.set(ladder, y + i, b0 + 1, rungs);
                }
            }
            for (int a = a0 + 2; a <= a1 - 2; a += spacing) {
                if (floor > 0 || Math.abs(a - door) > 1) {
                    room.window(a, room.b0, Direction.NORTH);
                    if (curtains) {
                        room.curtain(a, room.b0, Direction.NORTH);
                    }
                }
                room.window(a, room.b1, Direction.SOUTH);
            }
            for (int b = b0 + 2; b <= b1 - 2; b += spacing + 1) {
                room.window(room.a0, b, Direction.WEST);
                room.window(room.a1, b, Direction.EAST);
            }
            if (rich && floor == 0) {
                c.decor("chandelier", (a0 + a1) / 2, y + 2, (b0 + b1) / 2, Direction.NORTH);
            } else {
                c.lantern((a0 + a1) / 2, y + 2, (b0 + b1) / 2, true);
            }
            // Em casa de um andar só, a cama vem antes, porque é o que mais precisa de lugar.
            if (floor == floors - 1) {
                bedroom(room, floors == 1);
            }
            if (floor == 0) {
                living(room, hearth);
            } else if (floor < floors - 1) {
                study(room);
            }
        }
    }

    private void living(Room room, int hearth) {
        // A cozinha começa no canto do fundo, do lado contrário ao da chaminé.
        String[] kitchen = poor ? new String[] {"minecraft:furnace", "minecraft:barrel"} : rich
                ? new String[] {"counter", "minecraft:smoker", "counter", "minecraft:water_cauldron", "counter"}
                : new String[] {"minecraft:smoker", "counter", "minecraft:water_cauldron"};
        boolean left = hearth != room.a0;
        for (int i = 0; i < kitchen.length && i < room.width() - 3; i++) {
            int a = left ? room.a0 + i : room.a1 - i;
            if (room.standBack(kitchen[i], kitchen[i].equals("counter") ? pick("bread_basket", "bottles", "cheese_board", "fruit_bowl") : null, a) && i == 1) {
                c.decor(taste.nextBoolean() ? "hanging_herbs" : "hanging_food", a, room.y + 2, room.b1, Direction.NORTH);
            }
        }
        String[] meals = poor ? POOR_MEALS : rich ? RICH_MEALS : MEALS;
        String seat = poor || taste.nextInt(3) == 0 ? "stool" : "chair";
        if (!(room.width() > 7 && room.depth() > 6 && !poor && room.dine(2, seat, meals)) && !room.dine(1, seat, meals)) {
            room.desk(meals[taste.nextInt(meals.length)]);
        }
        if (poor) {
            room.stand(pick("sacks", "crate"));
        } else {
            if (rich) {
                room.stand("armchair");
                room.stand("statue");
            } else {
                room.stand(taste.nextBoolean() ? "bench" : "armchair");
            }
            room.stand(custom());
        }
        hobby(room, poor ? 1 : 2);
        fill(room, poor ? new String[] {"minecraft:barrel", "stool", "sacks"}
                : new String[] {"vase", "bench", "minecraft:barrel", "bookcase", "dresser", "stool", "crate", "wine_rack"});
        if (rich || taste.nextInt(3) == 0) {
            room.hang(rich ? "standard" : "wall_lantern");
        }
        if (c.palette.country == Country.NEVARIA && taste.nextBoolean()) {
            room.fur();
        } else if (!poor) {
            room.rug(look.carpet(), 2, 1);
        }
    }

    private void study(Room room) {
        room.stack("bookcase");
        room.stack("bookcase");
        room.desk(PAPERS[taste.nextInt(PAPERS.length)]);
        room.stand("armchair");
        room.stand("vase");
        hobby(room, 2);
        fill(room, "bookcase", "minecraft:bookshelf", "bench", "scrolls", "dresser", "vase");
        room.rug(look.carpet(), 2, 1);
    }

    private void bedroom(Room room, boolean only) {
        boolean couple = !poor && room.width() > 5 && room.depth() > 4 && taste.nextInt(4) > 0;
        if (!couple || !room.bed(null)) {
            room.bed(look.bed());
        }
        if (poor) {
            return;
        }
        room.stand("dresser", TOPS[taste.nextInt(TOPS.length)]);
        room.stand("wardrobe");
        if (c.isCurrent()) {
            // O baú da família, com a mesma tranca da porta.
            room.stand("minecraft:chest");
        }
        if (only) {
            return;
        }
        if (room.width() > 7) {
            // O quarto das crianças é o mesmo.
            room.bed(look.bed());
        }
        room.hang("mirror");
        room.stand(pick("vase", "bookcase", "armchair", "stool"));
        if (rich) {
            room.stand("screen");
        }
        hobby(room, 1);
        fill(room, "vase", "bookcase", "stool", "dresser", "bench", "book_pile");
        room.rug(look.carpet(), 2, 1);
    }

    /** Cômodos grandes ganham mais coisas, para não ficarem vazios. */
    private void fill(Room room, String... more) {
        int start = taste.nextInt(more.length);
        int count = (room.width() * room.depth() - 30) / (poor ? 24 : 12);
        for (int i = 0; i < Math.min(count, more.length); i++) {
            room.stand(more[(start + i) % more.length]);
        }
        if (!poor && count > 1) {
            room.hang(pick("wall_lantern", "wall_lantern", rich ? "standard" : "mirror"));
        }
    }

    private void hobby(Room room, int count) {
        int start = taste.nextInt(family.things.size());
        for (int i = 0; i < count; i++) {
            room.stand(family.things.get((start + i) % family.things.size()));
        }
        if (taste.nextInt(4) == 0) {
            room.hang(family.hung.get(taste.nextInt(family.hung.size())));
        }
    }

    /** Fachada e fundos: o que cabe entre a parede e a rua, e o canto livre do quintal. */
    void outside(int a0, int b0, int a1, int b1, int floors, int spacing, int over) {
        int door = (a0 + a1) / 2;
        facade(a0, b0, a1, door, floors, spacing, over);
        int space = c.d - 2 - b1;
        if (space < 2) {
            return;
        }
        // Junto à parede dos fundos. A fileira seguinte já tem lenha, horta ou árvore.
        String[] behind = poor ? new String[] {"sacks", "minecraft:barrel", "crate"}
                : new String[] {"bench", "vase", "minecraft:barrel", "crate_of_vegetables", "crate_of_flowers", "sacks"};
        for (int a = a0 + 2 + taste.nextInt(2); a <= a1 - 2; a += 4 + taste.nextInt(2)) {
            c.decor(behind[taste.nextInt(behind.length)], a, 1, b1 + 1, Direction.SOUTH);
        }
        if (space >= 5) {
            int b = c.d - 3;
            int a = a0 + 2;
            switch (taste.nextInt(rich ? 2 : 4)) {
                case 0 -> {
                    c.decor("table", a + 1, 1, b, Direction.NORTH);
                    c.decor(MEALS[taste.nextInt(MEALS.length)], a + 1, 2, b, Direction.NORTH);
                    c.decor("stool", a, 1, b, Direction.EAST);
                    c.decor("stool", a + 2, 1, b, Direction.WEST);
                }
                case 1 -> {
                    c.decor("bench", a, 1, b, Direction.NORTH);
                    c.decor("vase", a + 2, 1, b, Direction.NORTH);
                }
                case 2 -> c.decor("well", a, 1, b, Direction.NORTH);
                default -> {
                    // Varal: duas estacas e as roupas da casa entre elas.
                    c.set(a, 1, b, look.fence());
                    c.set(a, 2, b, look.fence());
                    c.set(a + 4, 1, b, look.fence());
                    c.set(a + 4, 2, b, look.fence());
                    for (int i = 1; i < 4; i++) {
                        c.decor(i == 2 ? "hanging_herbs" : "bunting", a + i, 2, b, Direction.NORTH);
                    }
                }
            }
        }
    }

    /** Quando a casa começa na beira do terreno, só vai o que se prende na parede: ali fora o chão pode ter outra altura. */
    private void facade(int a0, int b0, int a1, int door, int floors, int spacing, int over) {
        int b = b0 - 1;
        boolean boxes = !poor && taste.nextInt(3) > 0;
        for (int a = a0 + 2; a <= a1 - 2; a += spacing) {
            if (Math.abs(a - door) > 1 && boxes) {
                c.decor("flower_box", a, 1, b, Direction.NORTH);
            }
            for (int floor = 1; floor < floors && b0 == 0 && boxes; floor++) {
                c.decor("flower_box", a, floor * Houses.FLOOR + 1, b - over, Direction.NORTH);
            }
        }
        // Um de cada lado, longe da janela e do degrau.
        String[] beside = poor ? new String[] {"sacks", "crate", "minecraft:barrel"} : switch (c.palette.country) {
            case NEVARIA -> new String[] {"minecraft:barrel", "minecraft:spruce_log", "vase", "sacks"};
            case SOLARIA -> new String[] {"vase", "crate_of_fruit", "vase", "minecraft:potted_cactus"};
            case UMBRALIA -> new String[] {"vase", "minecraft:potted_brown_mushroom", "crate", "minecraft:potted_fern"};
            case CINDARIA -> new String[] {"vase", "minecraft:potted_crimson_fungus", "minecraft:potted_warped_fungus", "crate"};
            default -> new String[] {"vase", "crate_of_flowers", "crate", "vase"};
        };
        for (int a : new int[] {a0, a1}) {
            if (b0 > 0 && taste.nextInt(4) > 0 && Math.abs(a - door) > 1 && !hasChain()) {
                c.decor(beside[taste.nextInt(beside.length)], a, 1, b, Direction.NORTH);
            }
        }
        // Uma lanterna ao lado da porta. Umbrália já tem as dela nas quinas.
        if (c.palette.country != Country.UMBRALIA && !poor && taste.nextInt(3) > 0) {
            c.decor("wall_lantern", door - 1, 2, b, Direction.NORTH);
        }
        if (floors > 1 && (rich || taste.nextInt(4) == 0) && !isWindow(a0, a1, door, spacing)) {
            c.decor("standard", door, Houses.FLOOR + 1, b - over, Direction.NORTH);
        }
    }

    /** Em Trovália as quinas da frente têm correntes até o chão. */
    private boolean hasChain() {
        return c.palette.country == Country.TROVALIA;
    }

    private static boolean isWindow(int a0, int a1, int a, int spacing) {
        return a >= a0 + 2 && a <= a1 - 2 && (a - a0 - 2) % spacing == 0;
    }
}
