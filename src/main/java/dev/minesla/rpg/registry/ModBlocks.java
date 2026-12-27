package dev.minesla.rpg.registry;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.dungeon.AltarBlock;
import dev.minesla.rpg.dungeon.AltarBlockEntity;
import dev.minesla.rpg.dungeon.GateBlock;
import dev.minesla.rpg.dungeon.SealBlock;
import dev.minesla.rpg.dungeon.SealBlockEntity;
import dev.minesla.rpg.gear.OreMaterial;
import dev.minesla.rpg.kingdom.city.NewsBoardBlock;
import dev.minesla.rpg.kingdom.gateway.StarGateBlock;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Minesla.MOD_ID);
    /** Todos os blocos com item, pelo nome, na ordem da aba criativa. */
    static final Map<String, DeferredBlock<? extends Block>> WITH_ITEM = new LinkedHashMap<>();

    static {
        for (OreMaterial ore : OreMaterial.values()) {
            switch (ore) {
                case MITHRIL, ORICHALCUM, MANA_CRYSTAL -> {
                    ore(ore, "", MapColor.STONE, SoundType.STONE, 3.0F);
                    ore(ore, "deepslate_", MapColor.DEEPSLATE, SoundType.DEEPSLATE, 4.5F);
                }
                case SANGRITE, INFERNITE, EMBER_CRYSTAL -> ore(ore, "", MapColor.NETHER, SoundType.NETHER_ORE, 4.0F);
                case ASTRALITE, VOIDITE, STAR_CRYSTAL -> ore(ore, "", MapColor.SAND, SoundType.STONE, 5.0F);
            }
        }
    }

    static {
        WITH_ITEM.put("blue_spruce_leaves", BLOCKS.register("blue_spruce_leaves",
                () -> new LeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_LEAVES).mapColor(MapColor.COLOR_LIGHT_BLUE))));
    }

    /** A lanterna das ruas de Umbrália. */
    public static final DeferredBlock<LanternBlock> VIOLET_LANTERN = BLOCKS.register("violet_lantern",
            () -> new LanternBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.LANTERN).mapColor(MapColor.COLOR_PURPLE).lightLevel(state -> 13)));

    static {
        WITH_ITEM.put("violet_lantern", VIOLET_LANTERN);
    }

    /** Só existe nas praças das cidades. */
    public static final DeferredBlock<NewsBoardBlock> NEWS_BOARD = BLOCKS.registerBlock("news_board", NewsBoardBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(-1, 3600000).noLootTable()
                    .noOcclusion().pushReaction(PushReaction.BLOCK));

    /** A película dos portais de Estelária para as ilhas de fora. Só existe nos lugares que o mundo constrói. */
    public static final DeferredBlock<StarGateBlock> STAR_GATE = BLOCKS.registerBlock("star_gate", StarGateBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).sound(SoundType.GLASS).strength(-1, 3600000).noLootTable()
                    .noCollission().noOcclusion().pushReaction(PushReaction.BLOCK).lightLevel(state -> 12));

    /** Altar e barreira só existem dentro das dungeons, então não têm item. */
    public static final DeferredBlock<AltarBlock> ALTAR = BLOCKS.registerBlock("boss_altar", AltarBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).sound(SoundType.LODESTONE).strength(-1, 3600000)
                    .noLootTable().pushReaction(PushReaction.BLOCK).lightLevel(state -> state.getValue(AltarBlock.LIT) ? 12 : 3));
    public static final DeferredBlock<TransparentBlock> ARENA_BARRIER = BLOCKS.registerBlock("arena_barrier", TransparentBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.NONE).sound(SoundType.GLASS).strength(-1, 3600000).noLootTable()
                    .noOcclusion().isViewBlocking((state, level, pos) -> false).isSuffocating((state, level, pos) -> false)
                    .pushReaction(PushReaction.BLOCK).lightLevel(state -> 5));

    public static final DeferredBlock<SealBlock> SEAL = BLOCKS.registerBlock("dungeon_seal", SealBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).sound(SoundType.LODESTONE).strength(-1, 3600000)
                    .noLootTable().pushReaction(PushReaction.BLOCK).lightLevel(state -> state.getValue(SealBlock.LIT) ? 9 : 2));
    /** Sem luz própria: uma sala aberta usa centenas deles, e recalcular a luz de todos travaria o jogo. */
    public static final DeferredBlock<GateBlock> DUNGEON_GATE = BLOCKS.registerBlock("dungeon_gate", GateBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.NONE).sound(SoundType.GLASS).strength(-1, 3600000).noLootTable()
                    .noOcclusion().isViewBlocking((state, level, pos) -> false).isSuffocating((state, level, pos) -> false)
                    .pushReaction(PushReaction.BLOCK));

    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Minesla.MOD_ID);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AltarBlockEntity>> ALTAR_ENTITY =
            ENTITIES.register("boss_altar", () -> BlockEntityType.Builder.of(AltarBlockEntity::new, ALTAR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SealBlockEntity>> SEAL_ENTITY =
            ENTITIES.register("dungeon_seal", () -> BlockEntityType.Builder.of(SealBlockEntity::new, SEAL.get()).build(null));

    private ModBlocks() {}

    private static void ore(OreMaterial ore, String prefix, MapColor color, SoundType sound, float hardness) {
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of().mapColor(color).sound(sound)
                .strength(hardness, 6.0F).requiresCorrectToolForDrops().lightLevel(state -> ore.isMetal() ? 2 : 6);
        String name = prefix + ore.id() + "_ore";
        // Metais dão XP na fornalha, como no jogo; cristais, ao minerar.
        UniformInt experience = ore.isMetal() ? UniformInt.of(0, 0) : UniformInt.of(3, 7);
        WITH_ITEM.put(name, BLOCKS.register(name, () -> new DropExperienceBlock(experience, properties)));
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ENTITIES.register(modBus);
    }
}
