package dev.minesla.rpg.kingdom.city;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Lojas: vitrine, toldo, placa e um balcão com o vendedor atrás. */
final class Shops {
    /** Onde o vendedor fica, a partir da frente do terreno. */
    static final int KEEPER_B = 6;

    private Shops() {}

    static void build(Canvas c, Lot lot, Look look, RandomSource random) {
        int side = c.w > 14 ? 1 : 0;
        int a0 = side;
        int a1 = c.w - 1 - side;
        int b0 = 1;
        int b1 = Math.min(c.d - 1, 12);
        int middle = (a0 + a1) / 2;
        Houses.shell(c, random, look, a0, b0, a1, b1, 2, false);
        int top = c.gable(a0, b0, a1, b1, 8, false, a1 - a0 <= 9, look.stairs(), look.roof(), look.upper(), 0);
        c.box(a1 - 1, 1, b1 - 1, a1 - 1, top + 2, b1 - 1, Blocks.BRICKS);
        // Vitrine larga e toldo listrado na cor da loja.
        for (int a = a0 + 1; a < a1; a++) {
            if (Math.abs(a - middle) > 1) {
                c.box(a, 1, b0, a, 1, b0, look.plank());
                c.box(a, 2, b0, a, 3, b0, look.glass());
            }
        }
        String awning = awning(lot.shop()) + "_awning_edge";
        for (int a = a0; a <= a1; a++) {
            c.decor(awning, a, 4, 0, Direction.NORTH);
        }
        c.decor("wall_lantern", a0, 2, 0, Direction.NORTH);
        c.decor("wall_lantern", a1, 2, 0, Direction.NORTH);
        c.decor("sign_" + lot.shop().id(), a1 - 1, 5, 0, Direction.NORTH);
        String[] outside = outside(lot.shop());
        if (outside.length > 0) {
            c.decor(outside[0], a0 + 1, 1, 0, Direction.NORTH);
            c.decor(outside[1], a1 - 1, 1, 0, Direction.NORTH);
        }
        c.path(middle);
        // Balcão e atendente.
        for (int a = a0 + 2; a <= a1 - 2; a++) {
            c.decor("counter", a, 1, KEEPER_B - 1, Direction.NORTH);
        }
        c.decor(display(lot.shop()), a1 - 2, 2, KEEPER_B - 1, Direction.NORTH);
        c.lantern(a0 + 2, 2, KEEPER_B - 1, false);
        for (int floor = 0; floor < 2; floor++) {
            c.lantern(middle, floor * 4 + 3, 4, true);
        }
        Block[] goods = goods(lot.shop());
        for (int a = a0 + 1; a < a1 - 1; a++) {
            c.set(a, 1, b1 - 1, goods[a % goods.length]);
            c.slab(a, 2, b1 - 1, Blocks.SPRUCE_SLAB, false);
        }
        c.set(a0 + 1, 1, 3, goods[0]);
        c.set(a1 - 1, 1, 3, goods[1 % goods.length]);
        if (lot.shop() == ShopKind.ARMOR || lot.shop() == ShopKind.WEAPONS) {
            c.decor("armor_display", a1 - 1, 1, 3, Direction.WEST);
        }
        c.bed(a0 + 2, 5, b1 - 2, look.bed(), Direction.SOUTH);
        c.set(a0 + 1, 5, b1 - 1, Blocks.BARREL);
    }

    private static String awning(ShopKind kind) {
        return switch (kind) {
            case WEAPONS -> "red";
            case ARMOR -> "gray";
            case TOOLS -> "orange";
            case FOOD -> "green";
            case BAKERY -> "yellow";
            case POTIONS -> "magenta";
            case MAGIC -> "purple";
            case BUILDING -> "brown";
            case FARM -> "lime";
            case HUNTER -> "black";
            case JEWELS -> "cyan";
            case TRAVEL -> "blue";
            case UTILITY -> "light_gray";
        };
    }

    /** O que fica na calçada, dos dois lados da porta. */
    private static String[] outside(ShopKind kind) {
        return switch (kind) {
            case FOOD -> new String[] {"crate_of_fruit", "crate_of_vegetables"};
            case BAKERY -> new String[] {"crate_of_bread", "sacks"};
            case FARM -> new String[] {"crate_of_flowers", "sacks"};
            case HUNTER -> new String[] {"crate_of_fish", "crate"};
            case TOOLS, BUILDING, TRAVEL, UTILITY -> new String[] {"crate", "crate"};
            default -> new String[0];
        };
    }

    /** O que fica em cima do balcão. */
    private static String display(ShopKind kind) {
        return switch (kind) {
            case FOOD -> "cheese_board";
            case BAKERY -> "bread_basket";
            case POTIONS -> "bottles";
            case MAGIC -> "book_pile";
            case JEWELS -> "coin_pile";
            case FARM -> "fruit_bowl";
            case TRAVEL -> "open_map";
            case UTILITY -> "bottles";
            default -> "quill";
        };
    }

    private static Block[] goods(ShopKind kind) {
        return switch (kind) {
            case WEAPONS -> new Block[] {Blocks.GRINDSTONE, Blocks.BARREL, Blocks.TARGET};
            case ARMOR -> new Block[] {Blocks.SMITHING_TABLE, Blocks.IRON_BLOCK, Blocks.BARREL};
            case TOOLS -> new Block[] {Blocks.CRAFTING_TABLE, Blocks.STONECUTTER, Blocks.BARREL};
            case FOOD -> new Block[] {Blocks.BARREL, Blocks.MELON, Blocks.PUMPKIN};
            case BAKERY -> new Block[] {Blocks.FURNACE, Blocks.HAY_BLOCK, Blocks.SMOKER};
            case POTIONS -> new Block[] {Blocks.CAULDRON, Blocks.BOOKSHELF, Blocks.BREWING_STAND};
            case MAGIC -> new Block[] {Blocks.BOOKSHELF, Blocks.AMETHYST_BLOCK, Blocks.LAPIS_BLOCK};
            case BUILDING -> new Block[] {Blocks.STONE_BRICKS, Blocks.SPRUCE_LOG, Blocks.CALCITE};
            case FARM -> new Block[] {Blocks.HAY_BLOCK, Blocks.COMPOSTER, Blocks.BARREL};
            case HUNTER -> new Block[] {Blocks.WHITE_WOOL, Blocks.FLETCHING_TABLE, Blocks.BARREL};
            case JEWELS -> new Block[] {Blocks.AMETHYST_BLOCK, Blocks.GOLD_BLOCK, Blocks.BARREL};
            case TRAVEL -> new Block[] {Blocks.CARTOGRAPHY_TABLE, Blocks.BARREL, Blocks.LODESTONE};
            case UTILITY -> new Block[] {Blocks.BARREL, Blocks.CRAFTING_TABLE, Blocks.LOOM};
        };
    }
}
