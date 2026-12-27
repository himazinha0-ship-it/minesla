package dev.minesla.rpg.kingdom.city;

import dev.minesla.rpg.kingdom.world.Country;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Os materiais de uma casa. Nevária usa pedra clara, madeira de pinheiro e telhados escuros ou azulados. */
record Look(Block base, Block wall, Block upper, Block post, Block stairs, Block roof, Block slab, Block plank, Block trapdoor, Block door,
        Block fence, Block glass, Block carpet, Block bed) {
    private static final Block[][] ROOFS = {
            {Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILE_SLAB},
            {Blocks.DARK_PRISMARINE_STAIRS, Blocks.DARK_PRISMARINE, Blocks.DARK_PRISMARINE_SLAB},
            {Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_SLAB},
            {Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_SLAB},
            {Blocks.WARPED_STAIRS, Blocks.WARPED_PLANKS, Blocks.WARPED_SLAB},
            {Blocks.COBBLED_DEEPSLATE_STAIRS, Blocks.COBBLED_DEEPSLATE, Blocks.COBBLED_DEEPSLATE_SLAB},
            {Blocks.PRISMARINE_BRICK_STAIRS, Blocks.PRISMARINE_BRICKS, Blocks.PRISMARINE_BRICK_SLAB}};
    private static final Block[] CARPETS = {Blocks.BLUE_CARPET, Blocks.LIGHT_BLUE_CARPET, Blocks.CYAN_CARPET, Blocks.WHITE_CARPET,
            Blocks.GRAY_CARPET, Blocks.RED_CARPET};
    private static final Block[] BEDS = {Blocks.BLUE_BED, Blocks.LIGHT_BLUE_BED, Blocks.CYAN_BED, Blocks.WHITE_BED, Blocks.GRAY_BED, Blocks.RED_BED};

    static final Look ROYAL = new Look(Blocks.STONE_BRICKS, Blocks.POLISHED_DIORITE, Blocks.CALCITE, Blocks.POLISHED_ANDESITE,
            Blocks.DARK_PRISMARINE_STAIRS, Blocks.DARK_PRISMARINE, Blocks.DARK_PRISMARINE_SLAB, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_TRAPDOOR,
            Blocks.DARK_OAK_DOOR, Blocks.DARK_OAK_FENCE, Blocks.LIGHT_BLUE_STAINED_GLASS_PANE, Blocks.BLUE_CARPET, Blocks.BLUE_BED);

    static Look pick(District.Style style, RandomSource random, Country country) {
        int color = random.nextInt(CARPETS.length);
        int kind = switch (style) {
            case PALE -> random.nextInt(2);
            case NOBLE -> random.nextBoolean() ? 1 : 6;
            case ARCANE -> random.nextBoolean() ? 4 : 1;
            case STONE -> random.nextBoolean() ? 0 : 5;
            case TIMBER -> random.nextInt(4);
            case WOOD -> 2 + random.nextInt(2);
            case POOR -> random.nextBoolean() ? 2 : 5;
        };
        // Em Trovália nem a casa mais simples tem telhado de madeira: o cobre dela só está mais velho.
        Block[] roof = ROOFS[country == Country.TROVALIA && kind == 2 ? 4 : country == Country.TROVALIA && kind == 3 ? 0 : kind];
        Block wall = pick(random, switch (style) {
            case PALE -> new Block[] {Blocks.POLISHED_DIORITE, Blocks.CALCITE, Blocks.STONE_BRICKS};
            case NOBLE -> new Block[] {Blocks.CALCITE, Blocks.POLISHED_DIORITE, Blocks.SMOOTH_QUARTZ};
            case ARCANE -> new Block[] {Blocks.CALCITE, Blocks.WHITE_TERRACOTTA, Blocks.STONE_BRICKS};
            case STONE -> new Block[] {Blocks.STONE_BRICKS, Blocks.POLISHED_ANDESITE, Blocks.COBBLESTONE};
            case TIMBER -> new Block[] {Blocks.WHITE_TERRACOTTA, Blocks.STONE_BRICKS, Blocks.CALCITE};
            case WOOD -> new Block[] {Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_SPRUCE_WOOD, Blocks.COBBLESTONE};
            case POOR -> new Block[] {Blocks.SPRUCE_PLANKS, Blocks.COBBLESTONE, Blocks.STRIPPED_SPRUCE_WOOD, Blocks.OAK_PLANKS};
        });
        Block upper = style == District.Style.TIMBER || random.nextInt(3) == 0
                ? pick(random, Blocks.WHITE_TERRACOTTA, Blocks.CALCITE, Blocks.BIRCH_PLANKS, Blocks.SPRUCE_PLANKS) : wall;
        Block post = switch (style) {
            case PALE, NOBLE -> random.nextBoolean() ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.POLISHED_ANDESITE;
            case ARCANE -> Blocks.WARPED_STEM;
            case STONE -> Blocks.DARK_OAK_LOG;
            default -> random.nextBoolean() ? Blocks.SPRUCE_LOG : Blocks.STRIPPED_SPRUCE_LOG;
        };
        boolean dark = random.nextBoolean();
        return new Look(style == District.Style.NOBLE ? Blocks.POLISHED_ANDESITE : random.nextBoolean() ? Blocks.COBBLESTONE : Blocks.STONE_BRICKS,
                wall, upper, post, roof[0], roof[1], roof[2], dark ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS,
                dark ? Blocks.DARK_OAK_TRAPDOOR : Blocks.SPRUCE_TRAPDOOR, dark ? Blocks.DARK_OAK_DOOR : Blocks.SPRUCE_DOOR,
                dark ? Blocks.DARK_OAK_FENCE : Blocks.SPRUCE_FENCE, style == District.Style.ARCANE ? Blocks.CYAN_STAINED_GLASS_PANE : Blocks.GLASS_PANE,
                CARPETS[color], BEDS[color]);
    }

    private static Block pick(RandomSource random, Block... options) {
        return options[random.nextInt(options.length)];
    }
}
