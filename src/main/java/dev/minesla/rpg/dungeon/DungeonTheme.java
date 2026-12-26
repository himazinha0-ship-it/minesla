package dev.minesla.rpg.dungeon;

import com.mojang.serialization.Codec;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.boss.BossKind;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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
    VOID_SANCTUARY(Layout.ISLANDS, BossKind.VOID_GUARDIAN,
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
    CRYSTAL_GARDEN(Layout.RUIN, null, BROKEN_OBSERVATORY.palette, List.of(EntityType.ENDERMITE, EntityType.ENDERMAN));

    public static final Codec<DungeonTheme> CODEC = StringRepresentable.fromEnum(DungeonTheme::values);

    enum Layout {
        /** Salas debaixo da terra, com uma escada até a superfície. */
        BURIED,
        /** Salas fechadas apoiadas no chão do Nether. */
        HALLS,
        /** Plataformas abertas ligadas por pontes. */
        ISLANDS,
        /** Andares redondos com o boss no topo. */
        TOWER,
        RUIN
    }

    /** @param fluid o que enche os fossos, ou {@code null} para um buraco vazio */
    record Palette(Block wall, Block wallAlt, Block wallBroken, Block floor, Block floorAlt, Block accent, Block slab,
            Block light, @Nullable Block fluid, Block prop) {}

    private final String id = name().toLowerCase(Locale.ROOT);
    final Layout layout;
    final @Nullable BossKind boss;
    final Palette palette;
    /** Só das ruínas; os mobs das dungeons estão em {@code MobKind}. */
    final List<EntityType<?>> mobs;

    DungeonTheme(Layout layout, @Nullable BossKind boss, Palette palette, List<EntityType<?>> mobs) {
        this.layout = layout;
        this.boss = boss;
        this.palette = palette;
        this.mobs = mobs;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    /** Falso para as ruínas. */
    /** O boss que mora nela, ou {@code null} nas ruínas. */
    public @Nullable BossKind boss() {
        return boss;
    }

    public boolean isDungeon() {
        return layout != Layout.RUIN;
    }

    public Component displayName() {
        return Component.translatable("dungeon.minesla." + id);
    }

    /** Baús comuns; os do tesouro ficam no fim dos corredores e valem mais. */
    ResourceKey<LootTable> loot(boolean treasure) {
        return ResourceKey.create(Registries.LOOT_TABLE, Minesla.id("chests/" + id + (treasure ? "_treasure" : "")));
    }
}
