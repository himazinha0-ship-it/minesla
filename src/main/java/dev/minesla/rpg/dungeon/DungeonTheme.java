package dev.minesla.rpg.dungeon;

import com.mojang.serialization.Codec;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.boss.BossKind;
import dev.minesla.rpg.kingdom.guild.GuildRank;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jetbrains.annotations.Nullable;

/** Aparência e conteúdo de cada estrutura. As seis primeiras são dungeons; as outras, ruínas pequenas. */
public enum DungeonTheme implements StringRepresentable {
    FORGOTTEN_CRYPT(Layout.BURIED, BossKind.TOMB_KING,
            new Palette(Blocks.STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.POLISHED_ANDESITE,
                    Blocks.GRAVEL, Blocks.CHISELED_STONE_BRICKS, Blocks.STONE_BRICK_SLAB, Blocks.SOUL_LANTERN, Blocks.WATER, Blocks.COBWEB), List.of()),
    ARCANE_TOWER(Layout.TOWER, BossKind.CORRUPTED_ARCHMAGE,
            new Palette(Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS, Blocks.POLISHED_DEEPSLATE, Blocks.DARK_OAK_PLANKS,
                    Blocks.PURPLE_WOOL, Blocks.AMETHYST_BLOCK, Blocks.DEEPSLATE_BRICK_SLAB, Blocks.LANTERN, Blocks.WATER, Blocks.BOOKSHELF), List.of()),
    INFERNAL_FORGE(Layout.HALLS, BossKind.MAGMA_COLOSSUS,
            new Palette(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS, Blocks.BLACKSTONE,
                    Blocks.POLISHED_BASALT, Blocks.MAGMA_BLOCK, Blocks.GILDED_BLACKSTONE, Blocks.POLISHED_BLACKSTONE_BRICK_SLAB,
                    Blocks.SHROOMLIGHT, Blocks.LAVA, Blocks.ANCIENT_DEBRIS), List.of()),
    CATHEDRAL_OF_ASHES(Layout.HALLS, BossKind.ASH_PRIESTESS,
            new Palette(Blocks.RED_NETHER_BRICKS, Blocks.NETHER_BRICKS, Blocks.CRACKED_NETHER_BRICKS, Blocks.SMOOTH_BASALT,
                    Blocks.CRIMSON_NYLIUM, Blocks.CHISELED_NETHER_BRICKS, Blocks.RED_NETHER_BRICK_SLAB, Blocks.OCHRE_FROGLIGHT,
                    Blocks.LAVA, Blocks.BONE_BLOCK), List.of()),
    VOID_SANCTUARY(Layout.SANCTUM, BossKind.VOID_GUARDIAN,
            new Palette(Blocks.OBSIDIAN, Blocks.CRYING_OBSIDIAN, Blocks.PURPUR_BLOCK, Blocks.END_STONE_BRICKS, Blocks.PURPUR_BLOCK,
                    Blocks.PURPUR_PILLAR, Blocks.PURPUR_SLAB, Blocks.PEARLESCENT_FROGLIGHT, null, Blocks.AMETHYST_BLOCK), List.of()),
    BROKEN_OBSERVATORY(Layout.TOWER, BossKind.ASTRAL_SERPENT,
            new Palette(Blocks.END_STONE_BRICKS, Blocks.END_STONE, Blocks.PURPUR_BLOCK, Blocks.PURPUR_BLOCK, Blocks.BLUE_CONCRETE,
                    Blocks.GILDED_BLACKSTONE, Blocks.END_STONE_BRICK_SLAB, Blocks.VERDANT_FROGLIGHT, null, Blocks.BOOKSHELF), List.of()),

    RUINED_SHRINE(Layout.RUIN, null, FORGOTTEN_CRYPT.palette, List.of(EntityType.ZOMBIE, EntityType.SKELETON)),
    LOST_CAMP(Layout.RUIN, null, FORGOTTEN_CRYPT.palette, List.of(EntityType.HUSK, EntityType.STRAY)),
    CRACKED_OBELISK(Layout.RUIN, null, INFERNAL_FORGE.palette, List.of(EntityType.MAGMA_CUBE, EntityType.BLAZE)),
    ASH_OUTPOST(Layout.RUIN, null, CATHEDRAL_OF_ASHES.palette, List.of(EntityType.WITHER_SKELETON, EntityType.SKELETON)),
    BROKEN_GATE(Layout.RUIN, null, VOID_SANCTUARY.palette, List.of(EntityType.ENDERMITE)),
    CRYSTAL_GARDEN(Layout.RUIN, null, BROKEN_OBSERVATORY.palette, List.of(EntityType.ENDERMITE, EntityType.ENDERMAN)),

    // Só aparecem quando alguém pega a missão delas na guilda. Ficam sob a terra do mundo normal.
    RUSTED_MINE(BossKind.RUSTED_FOREMAN, GuildRank.E,
            new Palette(Blocks.COBBLESTONE, Blocks.STONE, Blocks.ANDESITE, Blocks.SPRUCE_PLANKS,
                    Blocks.COARSE_DIRT, Blocks.WAXED_EXPOSED_CUT_COPPER, Blocks.SPRUCE_SLAB,
                    Blocks.LANTERN, Blocks.WATER, Blocks.COAL_ORE)),
    GOBLIN_DEN(BossKind.GOBLIN_KING, GuildRank.E,
            new Palette(Blocks.PACKED_MUD, Blocks.MUD_BRICKS, Blocks.ROOTED_DIRT, Blocks.COARSE_DIRT,
                    Blocks.MOSS_BLOCK, Blocks.STRIPPED_DARK_OAK_LOG, Blocks.MUD_BRICK_SLAB,
                    Blocks.LANTERN, Blocks.WATER, Blocks.HAY_BLOCK)),
    ROTTEN_GARDEN(BossKind.FUNGAL_MATRON, GuildRank.D,
            new Palette(Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_STONE_BRICKS, Blocks.MOSS_BLOCK, Blocks.PODZOL,
                    Blocks.MOSS_BLOCK, Blocks.MUSHROOM_STEM, Blocks.MOSSY_STONE_BRICK_SLAB,
                    Blocks.VERDANT_FROGLIGHT, Blocks.WATER, Blocks.RED_MUSHROOM_BLOCK)),
    CONDEMNED_PRISON(BossKind.HEADLESS_EXECUTIONER, GuildRank.D,
            new Palette(Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_TILES, Blocks.COBBLED_DEEPSLATE, Blocks.POLISHED_DEEPSLATE,
                    Blocks.DEEPSLATE_BRICKS, Blocks.CHISELED_DEEPSLATE, Blocks.DEEPSLATE_TILE_SLAB,
                    Blocks.SOUL_LANTERN, null, Blocks.BONE_BLOCK)),
    FROZEN_VAULT(BossKind.FROST_KNIGHT, GuildRank.C,
            new Palette(Blocks.PACKED_ICE, Blocks.SNOW_BLOCK, Blocks.CALCITE, Blocks.POLISHED_DIORITE,
                    Blocks.SNOW_BLOCK, Blocks.BLUE_ICE, Blocks.POLISHED_DIORITE_SLAB,
                    Blocks.SEA_LANTERN, Blocks.POWDER_SNOW, Blocks.CALCITE)),
    SILK_NEST(BossKind.SILK_WEAVER, GuildRank.C,
            new Palette(Blocks.DEEPSLATE, Blocks.TUFF, Blocks.COBBLED_DEEPSLATE, Blocks.POLISHED_TUFF,
                    Blocks.WHITE_WOOL, Blocks.WHITE_WOOL, Blocks.TUFF_SLAB,
                    Blocks.PEARLESCENT_FROGLIGHT, null, Blocks.COBWEB)),
    IRON_ARSENAL(BossKind.IRON_GENERAL, GuildRank.B,
            new Palette(Blocks.TUFF_BRICKS, Blocks.POLISHED_TUFF, Blocks.TUFF, Blocks.SMOOTH_STONE,
                    Blocks.POLISHED_ANDESITE, Blocks.CHISELED_TUFF_BRICKS, Blocks.TUFF_BRICK_SLAB,
                    Blocks.LANTERN, Blocks.LAVA, Blocks.SMITHING_TABLE)),
    SUNKEN_TEMPLE(BossKind.ABYSSAL_PRIEST, GuildRank.B,
            new Palette(Blocks.PRISMARINE_BRICKS, Blocks.PRISMARINE, Blocks.DARK_PRISMARINE, Blocks.DARK_PRISMARINE,
                    Blocks.PRISMARINE, Blocks.CUT_SANDSTONE, Blocks.PRISMARINE_BRICK_SLAB,
                    Blocks.SEA_LANTERN, Blocks.WATER, Blocks.DEAD_TUBE_CORAL_BLOCK)),
    STORM_CITADEL(BossKind.THUNDER_HERALD, GuildRank.A,
            new Palette(Blocks.BLUE_TERRACOTTA, Blocks.CYAN_TERRACOTTA, Blocks.POLISHED_BASALT, Blocks.SMOOTH_STONE,
                    Blocks.BLUE_CONCRETE, Blocks.WAXED_CUT_COPPER, Blocks.WAXED_CUT_COPPER_SLAB,
                    Blocks.OCHRE_FROGLIGHT, null, Blocks.WAXED_CHISELED_COPPER)),
    CRIMSON_MANOR(BossKind.CRIMSON_COUNT, GuildRank.A,
            new Palette(Blocks.DARK_OAK_PLANKS, Blocks.STRIPPED_DARK_OAK_LOG, Blocks.RED_NETHER_BRICKS, Blocks.POLISHED_BLACKSTONE,
                    Blocks.RED_WOOL, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.DARK_OAK_SLAB,
                    Blocks.LANTERN, null, Blocks.BOOKSHELF)),
    CLOCKWORK_RELIQUARY(BossKind.ETERNAL_CLOCKMAKER, GuildRank.S,
            new Palette(Blocks.WAXED_CUT_COPPER, Blocks.SMOOTH_SANDSTONE, Blocks.WAXED_COPPER_BLOCK, Blocks.POLISHED_BLACKSTONE_BRICKS,
                    Blocks.WAXED_EXPOSED_CUT_COPPER, Blocks.WAXED_CHISELED_COPPER, Blocks.WAXED_CUT_COPPER_SLAB,
                    Blocks.OCHRE_FROGLIGHT, null, Blocks.WAXED_COPPER_GRATE)),
    ECLIPSE_SANCTUM(BossKind.ECLIPSE_SERAPH, GuildRank.S,
            new Palette(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.OBSIDIAN, Blocks.BLACKSTONE, Blocks.QUARTZ_BRICKS,
                    Blocks.CRYING_OBSIDIAN, Blocks.GILDED_BLACKSTONE, Blocks.QUARTZ_SLAB,
                    Blocks.PEARLESCENT_FROGLIGHT, null, Blocks.AMETHYST_BLOCK));

    public static final Codec<DungeonTheme> CODEC = StringRepresentable.fromEnum(DungeonTheme::values);

    enum Layout {
        /** Salas debaixo da terra, com uma escada até a superfície. */
        BURIED,
        /** Salas fechadas apoiadas no chão do Nether. */
        HALLS,
        /** Salas fechadas sobre uma rocha que flutua no End. */
        SANCTUM,
        /** Andares redondos com o boss no topo. */
        TOWER,
        RUIN
    }

    /** @param fluid o que enche os fossos, ou {@code null} para um buraco vazio */
    record Palette(Block wall, Block wallAlt, Block wallBroken, Block floor, Block floorAlt, Block accent, Block slab,
            Block light, @Nullable Block fluid, Block prop) {}

    /**
     * Quantos andares e quantas salas em cada um, sem contar a escada para o de baixo.
     *
     * @param sealed fração das salas comuns que trancam; as outras são de passagem. As de tesouro sempre trancam.
     */
    record Size(int minFloors, int maxFloors, int minRooms, int maxRooms, double sealed) {}

    /** As que nascem com o mundo: cada andar tem 2,5 vezes as salas da dungeon inteira até a 0.10. */
    private static final Size BASE = new Size(2, 3, 24, 28, 0.4);

    private final String id = name().toLowerCase(Locale.ROOT);
    final Layout layout;
    final @Nullable BossKind boss;
    final Palette palette;
    /** Só das ruínas; os mobs das dungeons estão em {@code MobKind}. */
    final List<EntityType<?>> mobs;
    /** Rank da missão que faz a dungeon aparecer, ou {@code null} nas que nascem com o mundo. */
    private final @Nullable GuildRank rank;

    DungeonTheme(Layout layout, @Nullable BossKind boss, Palette palette, List<EntityType<?>> mobs) {
        this(layout, boss, palette, mobs, null);
    }

    DungeonTheme(BossKind boss, GuildRank rank, Palette palette) {
        this(Layout.BURIED, boss, palette, List.of(), rank);
    }

    DungeonTheme(Layout layout, @Nullable BossKind boss, Palette palette, List<EntityType<?>> mobs, @Nullable GuildRank rank) {
        this.layout = layout;
        this.boss = boss;
        this.palette = palette;
        this.mobs = mobs;
        this.rank = rank;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    /** O boss que mora nela, ou {@code null} nas ruínas. */
    public @Nullable BossKind boss() {
        return boss;
    }

    /** O rank da missão, ou {@code null} nas estruturas que nascem com o mundo. */
    public @Nullable GuildRank rank() {
        return rank;
    }

    /** Um andar comum tem 11 salas. As de missão vão de menores que ele, no rank E, a 3 ou 4 vezes maiores, no S. */
    Size size() {
        return rank == null ? BASE : switch (rank) {
            case F, E -> new Size(2, 2, 4, 4, 1);
            case D -> new Size(3, 3, 8, 10, 0.8);
            case C -> new Size(3, 4, 14, 18, 0.65);
            case B -> new Size(4, 5, 21, 25, 0.55);
            case A -> new Size(5, 6, 28, 32, 0.45);
            case S -> new Size(5, 8, 33, 44, 0.4);
        };
    }

    /** Quanto o andar mais fundo pode ficar abaixo do primeiro. */
    public int deepest() {
        return (size().maxFloors - 1) * DungeonPiece.STOREY;
    }

    public boolean isQuest() {
        return rank != null;
    }

    /** O que cai do teto quando ela desmorona, com o bloco mais comum primeiro. */
    public List<Block> debris() {
        return List.of(palette.wall, palette.wallBroken, palette.accent);
    }

    /** Falso para as ruínas. */
    public boolean isDungeon() {
        return layout != Layout.RUIN;
    }

    public Component displayName() {
        return Component.translatable("dungeon.minesla." + id);
    }

    /** De qual dungeon é o baú usado aqui: as ruínas pegam o da dungeon que tem os mesmos blocos. */
    DungeonTheme chestTheme() {
        return isDungeon() ? this : Arrays.stream(values()).filter(theme -> theme.palette == palette).findFirst().orElseThrow();
    }

    SoundType chestSound() {
        return switch (this) {
            case RUSTED_MINE, CRIMSON_MANOR -> SoundType.WOOD;
            case GOBLIN_DEN, SILK_NEST -> SoundType.WOOL;
            case ROTTEN_GARDEN -> SoundType.FUNGUS;
            case FROZEN_VAULT -> SoundType.GLASS;
            case INFERNAL_FORGE, CONDEMNED_PRISON, IRON_ARSENAL, STORM_CITADEL, CLOCKWORK_RELIQUARY -> SoundType.COPPER;
            case ARCANE_TOWER, BROKEN_OBSERVATORY -> SoundType.AMETHYST;
            default -> SoundType.DEEPSLATE;
        };
    }

    /** O som de quando o baú abre. */
    SoundEvent chestOpens() {
        return switch (this) {
            case FORGOTTEN_CRYPT -> SoundEvents.GRINDSTONE_USE;
            case ARCANE_TOWER, VOID_SANCTUARY, BROKEN_OBSERVATORY, ECLIPSE_SANCTUM -> SoundEvents.ENDER_CHEST_OPEN;
            case INFERNAL_FORGE, CONDEMNED_PRISON, IRON_ARSENAL -> SoundEvents.IRON_TRAPDOOR_OPEN;
            case GOBLIN_DEN -> SoundEvents.EVOKER_FANGS_ATTACK;
            case ROTTEN_GARDEN, SILK_NEST -> SoundEvents.SHULKER_BOX_OPEN;
            case FROZEN_VAULT -> SoundEvents.AMETHYST_BLOCK_BREAK;
            case SUNKEN_TEMPLE -> SoundEvents.CONDUIT_ACTIVATE;
            case STORM_CITADEL -> SoundEvents.TRIDENT_RETURN;
            case CLOCKWORK_RELIQUARY -> SoundEvents.PISTON_EXTEND;
            default -> SoundEvents.CHEST_OPEN;
        };
    }

    /** Baús comuns; os do tesouro ficam no fim dos corredores e valem mais. */
    public ResourceKey<LootTable> loot(boolean treasure) {
        return ResourceKey.create(Registries.LOOT_TABLE, Minesla.id("chests/" + id + (treasure ? "_treasure" : "")));
    }
}
