package dev.minesla.rpg.kingdom.city;

import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.registry.ModBlocks;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * O estilo de construção de cada país. Os prédios são desenhados uma vez só, com os materiais de Nevária, e a paleta troca cada bloco pelo
 * equivalente do país. A forma dos telhados e as árvores também mudam.
 */
public final class Palette {
    /** Telhado de duas águas, com para-raios, em terraço com cúpulas ou alto e pontudo. */
    enum Roof { GABLE, RODS, FLAT, TALL }

    enum Tree { PINE, POPLAR, PALM, WILLOW, EMBER, CRYSTAL }

    private static final Map<Country, Palette> ALL = new ConcurrentHashMap<>();
    private static final String[] COLORED = {"wool", "carpet", "bed", "stained_glass", "stained_glass_pane"};

    private final Map<Block, Block> blocks = new IdentityHashMap<>();
    private final Map<BlockState, BlockState> states = new ConcurrentHashMap<>();
    final Country country;
    final Roof roof;
    final Tree tree;
    /** O chão entre as casas e em volta da muralha. */
    final Block soil;
    final Block under;

    private Palette(Country country, Roof roof, Tree tree, Block soil, Block under) {
        this.country = country;
        this.roof = roof;
        this.tree = tree;
        this.soil = soil;
        this.under = under;
    }

    public Country country() {
        return country;
    }

    public static Palette of(Country country) {
        return ALL.computeIfAbsent(country, Palette::create);
    }

    private static Palette create(Country country) {
        return switch (country) {
            case NEVARIA -> new Palette(country, Roof.GABLE, Tree.PINE, Blocks.GRASS_BLOCK, Blocks.DIRT);
            case TROVALIA -> trovalia();
            case SOLARIA -> solaria();
            case UMBRALIA -> umbralia();
            case CINDARIA -> cindaria();
            case ESTELARIA -> estelaria();
        };
    }

    /** Tufo, tijolo e reboco claro embaixo de telhados de cobre, do novo ao esverdeado. */
    private static Palette trovalia() {
        Palette palette = new Palette(Country.TROVALIA, Roof.RODS, Tree.POPLAR, Blocks.GRASS_BLOCK, Blocks.DIRT);
        palette.wood("spruce", "oak").wood("dark_oak", "spruce").wood("warped", "oak");
        palette.stone("stone_brick", "tuff_brick").put(Blocks.STONE_BRICKS, Blocks.TUFF_BRICKS);
        palette.put(Blocks.POLISHED_DIORITE, Blocks.POLISHED_TUFF).put(Blocks.POLISHED_ANDESITE, Blocks.SMOOTH_STONE)
                .put(Blocks.WHITE_TERRACOTTA, Blocks.BRICKS).put(Blocks.SMOOTH_QUARTZ, Blocks.SMOOTH_STONE);
        palette.roof("dark_prismarine", Blocks.DARK_PRISMARINE, "waxed_cut_copper", Blocks.WAXED_CUT_COPPER);
        palette.roof("deepslate_tile", Blocks.DEEPSLATE_TILES, "waxed_weathered_cut_copper", Blocks.WAXED_WEATHERED_CUT_COPPER);
        palette.roof("cobbled_deepslate", Blocks.COBBLED_DEEPSLATE, "waxed_exposed_cut_copper", Blocks.WAXED_EXPOSED_CUT_COPPER);
        palette.roof("prismarine_brick", Blocks.PRISMARINE_BRICKS, "waxed_exposed_cut_copper", Blocks.WAXED_EXPOSED_CUT_COPPER);
        palette.roof("warped", Blocks.WARPED_PLANKS, "waxed_oxidized_cut_copper", Blocks.WAXED_OXIDIZED_CUT_COPPER);
        palette.put(Blocks.WARPED_STEM, Blocks.WAXED_CHISELED_COPPER);
        palette.dye("blue", "orange").dye("light_blue", "yellow").dye("purple", "light_blue");
        return palette.put(Blocks.BLUE_ICE, Blocks.WAXED_COPPER_BLOCK).put(Blocks.PACKED_ICE, Blocks.WAXED_OXIDIZED_COPPER)
                .put(Blocks.ICE, Blocks.WATER).put(Blocks.SNOW_BLOCK, Blocks.GRASS_BLOCK).put(Blocks.AMETHYST_BLOCK, Blocks.WAXED_COPPER_GRATE);
    }

    /** Arenito claro e vermelho, acácia, tecidos coloridos e cúpulas azul-esverdeadas. */
    private static Palette solaria() {
        Palette palette = new Palette(Country.SOLARIA, Roof.FLAT, Tree.PALM, Blocks.SAND, Blocks.SANDSTONE);
        palette.wood("spruce", "acacia").wood("dark_oak", "jungle").wood("warped", "acacia");
        palette.stone("stone_brick", "sandstone").put(Blocks.STONE_BRICKS, Blocks.CUT_SANDSTONE).put(Blocks.STONE_BRICK_SLAB, Blocks.CUT_SANDSTONE_SLAB);
        palette.stone("cobblestone", "sandstone").put(Blocks.COBBLESTONE, Blocks.SANDSTONE);
        palette.put(Blocks.POLISHED_DIORITE, Blocks.SMOOTH_SANDSTONE).put(Blocks.CALCITE, Blocks.WHITE_TERRACOTTA)
                .put(Blocks.POLISHED_ANDESITE, Blocks.CUT_RED_SANDSTONE).put(Blocks.WHITE_TERRACOTTA, Blocks.SMOOTH_SANDSTONE);
        palette.roof("deepslate_tile", Blocks.DEEPSLATE_TILES, "smooth_red_sandstone", Blocks.SMOOTH_RED_SANDSTONE);
        palette.roof("cobbled_deepslate", Blocks.COBBLED_DEEPSLATE, "smooth_sandstone", Blocks.SMOOTH_SANDSTONE);
        palette.put(Blocks.BRICKS, Blocks.SMOOTH_SANDSTONE).put(Blocks.BRICK_WALL, Blocks.SANDSTONE_WALL).put(Blocks.GRAVEL, Blocks.PACKED_MUD)
                .put(Blocks.COARSE_DIRT, Blocks.SAND).put(Blocks.PODZOL, Blocks.SAND);
        palette.dye("blue", "red").dye("light_blue", "orange").dye("cyan", "yellow").dye("gray", "lime").dye("purple", "yellow");
        return palette.put(Blocks.BLUE_ICE, Blocks.GOLD_BLOCK).put(Blocks.PACKED_ICE, Blocks.OCHRE_FROGLIGHT).put(Blocks.ICE, Blocks.WATER)
                .put(Blocks.SNOW_BLOCK, Blocks.SAND).put(Blocks.SEA_LANTERN, Blocks.OCHRE_FROGLIGHT).put(Blocks.AMETHYST_BLOCK, Blocks.GOLD_BLOCK)
                .put(Blocks.SWEET_BERRY_BUSH, Blocks.POPPY).put(Blocks.FERN, Blocks.DANDELION);
    }

    /** Ardósia, madeira escura e telhados arroxeados, com lanternas violetas. */
    private static Palette umbralia() {
        Palette palette = new Palette(Country.UMBRALIA, Roof.TALL, Tree.WILLOW, Blocks.GRASS_BLOCK, Blocks.DIRT);
        palette.wood("spruce", "dark_oak").wood("dark_oak", "crimson").wood("warped", "crimson");
        palette.stone("stone_brick", "deepslate_brick").put(Blocks.STONE_BRICKS, Blocks.DEEPSLATE_BRICKS);
        palette.stone("cobblestone", "cobbled_deepslate").put(Blocks.COBBLESTONE, Blocks.COBBLED_DEEPSLATE);
        palette.put(Blocks.POLISHED_DIORITE, Blocks.POLISHED_BLACKSTONE_BRICKS).put(Blocks.CALCITE, Blocks.POLISHED_DEEPSLATE)
                .put(Blocks.POLISHED_ANDESITE, Blocks.DEEPSLATE_TILES).put(Blocks.WHITE_TERRACOTTA, Blocks.MUD_BRICKS)
                .put(Blocks.SMOOTH_QUARTZ, Blocks.POLISHED_BLACKSTONE).put(Blocks.QUARTZ_PILLAR, Blocks.PURPUR_PILLAR)
                .put(Blocks.QUARTZ_STAIRS, Blocks.POLISHED_BLACKSTONE_STAIRS).put(Blocks.BIRCH_PLANKS, Blocks.MANGROVE_PLANKS);
        palette.roof("dark_prismarine", Blocks.DARK_PRISMARINE, "crimson", Blocks.CRIMSON_PLANKS);
        palette.roof("prismarine_brick", Blocks.PRISMARINE_BRICKS, "purpur", Blocks.PURPUR_BLOCK);
        palette.roof("warped", Blocks.WARPED_PLANKS, "purpur", Blocks.PURPUR_BLOCK);
        palette.dye("blue", "purple").dye("light_blue", "magenta").dye("cyan", "black").dye("white", "light_gray").dye("yellow", "magenta");
        return palette.put(Blocks.LANTERN, ModBlocks.VIOLET_LANTERN.get()).put(Blocks.BLUE_ICE, Blocks.CRYING_OBSIDIAN)
                .put(Blocks.PACKED_ICE, Blocks.AMETHYST_BLOCK).put(Blocks.ICE, Blocks.WATER).put(Blocks.SNOW_BLOCK, Blocks.MOSS_BLOCK)
                .put(Blocks.SEA_LANTERN, Blocks.PEARLESCENT_FROGLIGHT).put(Blocks.SWEET_BERRY_BUSH, Blocks.ALLIUM)
                .put(Blocks.HAY_BLOCK, Blocks.DRIED_KELP_BLOCK).put(Blocks.GLASS_PANE, Blocks.PURPLE_STAINED_GLASS_PANE)
                .put(Blocks.GLASS, Blocks.PURPLE_STAINED_GLASS);
    }

    /** Pedra negra e tijolo do Nether, ouro nos detalhes e magma no lugar da água, que aqui não existe. */
    private static Palette cindaria() {
        Palette palette = new Palette(Country.CINDARIA, Roof.GABLE, Tree.EMBER, Blocks.SOUL_SOIL, Blocks.BLACKSTONE);
        palette.wood("spruce", "crimson").wood("dark_oak", "mangrove").wood("warped", "mangrove").wood("birch", "crimson").wood("oak", "mangrove");
        palette.stone("stone_brick", "polished_blackstone_brick").put(Blocks.STONE_BRICKS, Blocks.POLISHED_BLACKSTONE_BRICKS);
        palette.stone("cobblestone", "blackstone").put(Blocks.COBBLESTONE, Blocks.BLACKSTONE).put(Blocks.STONE, Blocks.BLACKSTONE);
        palette.put(Blocks.POLISHED_DIORITE, Blocks.NETHER_BRICKS).put(Blocks.CALCITE, Blocks.SMOOTH_BASALT)
                .put(Blocks.POLISHED_ANDESITE, Blocks.POLISHED_BLACKSTONE).put(Blocks.WHITE_TERRACOTTA, Blocks.RED_NETHER_BRICKS)
                .put(Blocks.SMOOTH_QUARTZ, Blocks.POLISHED_BLACKSTONE).put(Blocks.QUARTZ_PILLAR, Blocks.POLISHED_BASALT)
                .put(Blocks.QUARTZ_STAIRS, Blocks.POLISHED_BLACKSTONE_STAIRS).put(Blocks.QUARTZ_SLAB, Blocks.POLISHED_BLACKSTONE_SLAB);
        palette.roof("dark_prismarine", Blocks.DARK_PRISMARINE, "red_nether_brick", Blocks.RED_NETHER_BRICKS);
        palette.roof("deepslate_tile", Blocks.DEEPSLATE_TILES, "nether_brick", Blocks.NETHER_BRICKS);
        palette.roof("cobbled_deepslate", Blocks.COBBLED_DEEPSLATE, "polished_blackstone", Blocks.POLISHED_BLACKSTONE);
        palette.roof("prismarine_brick", Blocks.PRISMARINE_BRICKS, "red_nether_brick", Blocks.RED_NETHER_BRICKS);
        palette.dye("blue", "red").dye("light_blue", "orange").dye("cyan", "yellow").dye("purple", "red").dye("green", "orange");
        palette.put(Blocks.GLASS_PANE, Blocks.ORANGE_STAINED_GLASS_PANE).put(Blocks.GLASS, Blocks.ORANGE_STAINED_GLASS);
        for (Block flower : new Block[] {Blocks.BLUE_ORCHID, Blocks.CORNFLOWER, Blocks.ALLIUM, Blocks.WHITE_TULIP, Blocks.FERN, Blocks.POPPY, Blocks.DANDELION}) {
            palette.put(flower, Blocks.CRIMSON_ROOTS);
        }
        for (Block flower : new Block[] {Blocks.OXEYE_DAISY, Blocks.LILY_OF_THE_VALLEY, Blocks.SWEET_BERRY_BUSH}) {
            palette.put(flower, Blocks.CRIMSON_FUNGUS);
        }
        return palette.put(Blocks.WATER, Blocks.MAGMA_BLOCK).put(Blocks.ICE, Blocks.ORANGE_STAINED_GLASS).put(Blocks.WATER_CAULDRON, Blocks.LAVA_CAULDRON)
                .put(Blocks.BLUE_ICE, Blocks.GOLD_BLOCK).put(Blocks.PACKED_ICE, Blocks.GILDED_BLACKSTONE).put(Blocks.SNOW_BLOCK, Blocks.NETHERRACK)
                .put(Blocks.GRASS_BLOCK, Blocks.CRIMSON_NYLIUM).put(Blocks.COARSE_DIRT, Blocks.SOUL_SOIL).put(Blocks.DIRT_PATH, Blocks.NETHER_BRICKS)
                .put(Blocks.GRAVEL, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS).put(Blocks.HAY_BLOCK, Blocks.NETHER_WART_BLOCK)
                .put(Blocks.SEA_LANTERN, Blocks.SHROOMLIGHT).put(Blocks.AMETHYST_BLOCK, Blocks.CRYING_OBSIDIAN);
    }

    /** Pedra do End, quartzo e púrpura, com cristais e luz fria. */
    private static Palette estelaria() {
        Palette palette = new Palette(Country.ESTELARIA, Roof.TALL, Tree.CRYSTAL, Blocks.END_STONE, Blocks.END_STONE);
        palette.wood("spruce", "birch").wood("dark_oak", "cherry").wood("warped", "cherry");
        palette.stone("stone_brick", "end_stone_brick").put(Blocks.STONE_BRICKS, Blocks.END_STONE_BRICKS);
        palette.stone("cobblestone", "end_stone_brick").put(Blocks.COBBLESTONE, Blocks.END_STONE).put(Blocks.STONE, Blocks.END_STONE);
        palette.put(Blocks.POLISHED_DIORITE, Blocks.SMOOTH_QUARTZ).put(Blocks.POLISHED_ANDESITE, Blocks.QUARTZ_BRICKS)
                .put(Blocks.WHITE_TERRACOTTA, Blocks.QUARTZ_BRICKS);
        palette.roof("dark_prismarine", Blocks.DARK_PRISMARINE, "purpur", Blocks.PURPUR_BLOCK);
        palette.roof("deepslate_tile", Blocks.DEEPSLATE_TILES, "dark_prismarine", Blocks.DARK_PRISMARINE);
        palette.roof("cobbled_deepslate", Blocks.COBBLED_DEEPSLATE, "prismarine_brick", Blocks.PRISMARINE_BRICKS);
        palette.dye("blue", "purple").dye("light_blue", "magenta").dye("cyan", "light_blue").dye("red", "pink").dye("gray", "blue");
        return palette.put(Blocks.LANTERN, Blocks.SOUL_LANTERN).put(Blocks.CAMPFIRE, Blocks.SOUL_CAMPFIRE).put(Blocks.BLUE_ICE, Blocks.AMETHYST_BLOCK)
                .put(Blocks.PACKED_ICE, Blocks.PEARLESCENT_FROGLIGHT).put(Blocks.ICE, Blocks.WATER).put(Blocks.SNOW_BLOCK, Blocks.END_STONE)
                .put(Blocks.GRASS_BLOCK, Blocks.MYCELIUM).put(Blocks.COARSE_DIRT, Blocks.END_STONE).put(Blocks.DIRT_PATH, Blocks.END_STONE_BRICKS)
                .put(Blocks.GRAVEL, Blocks.END_STONE).put(Blocks.HAY_BLOCK, Blocks.PURPUR_PILLAR).put(Blocks.SEA_LANTERN, Blocks.PEARLESCENT_FROGLIGHT)
                .put(Blocks.GLASS_PANE, Blocks.LIGHT_BLUE_STAINED_GLASS_PANE).put(Blocks.SWEET_BERRY_BUSH, Blocks.ALLIUM).put(Blocks.FERN, Blocks.CORNFLOWER);
    }

    private Palette put(Block from, Block to) {
        blocks.put(from, to);
        return this;
    }

    private void put(String from, String to) {
        Block source = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.withDefaultNamespace(from)).orElse(null);
        Block target = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.withDefaultNamespace(to)).orElse(null);
        if (source != null && target != null) {
            blocks.put(source, target);
        }
    }

    /** Todas as peças de uma madeira, das toras à placa de pressão. */
    private Palette wood(String from, String to) {
        for (String part : new String[] {"planks", "stairs", "slab", "fence", "fence_gate", "door", "trapdoor", "pressure_plate", "button"}) {
            put(from + "_" + part, to + "_" + part);
        }
        for (String prefix : new String[] {"", "stripped_"}) {
            for (String part : new String[] {"log", "stem"}) {
                put(prefix + from + "_" + part, prefix + to + "_log");
                put(prefix + from + "_" + part, prefix + to + "_stem");
            }
            for (String part : new String[] {"wood", "hyphae"}) {
                put(prefix + from + "_" + part, prefix + to + "_wood");
                put(prefix + from + "_" + part, prefix + to + "_hyphae");
            }
        }
        return this;
    }

    /** Escada, laje e muro de uma pedra; o bloco inteiro costuma ter outro nome e entra à parte. */
    private Palette stone(String from, String to) {
        for (String part : new String[] {"stairs", "slab", "wall"}) {
            put(from + "_" + part, to + "_" + part);
        }
        return this;
    }

    private void roof(String from, Block fromFull, String to, Block toFull) {
        put(fromFull, toFull);
        for (String part : new String[] {"stairs", "slab"}) {
            put(from + "_" + part, to + "_" + part);
        }
    }

    private Palette dye(String from, String to) {
        for (String part : COLORED) {
            put(from + "_" + part, to + "_" + part);
        }
        return this;
    }

    public Block apply(Block block) {
        return blocks.getOrDefault(block, block);
    }

    public BlockState apply(BlockState state) {
        if (blocks.isEmpty()) {
            return state;
        }
        return states.computeIfAbsent(state, key -> {
            Block block = blocks.get(key.getBlock());
            return block == null ? key : block.withPropertiesOf(key);
        });
    }
}
