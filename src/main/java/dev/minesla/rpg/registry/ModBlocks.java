package dev.minesla.rpg.registry;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.gear.OreMaterial;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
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
    }
}
