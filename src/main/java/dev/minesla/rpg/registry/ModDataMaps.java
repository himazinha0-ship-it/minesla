package dev.minesla.rpg.registry;

import com.mojang.serialization.Codec;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.bestiary.Creature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

public final class ModDataMaps {
    /** XP de RPG por bloco minerado: {@code data/minesla/data_maps/block/mining_xp.json}. */
    public static final DataMapType<Block, Integer> MINING_XP =
            DataMapType.builder(Minesla.id("mining_xp"), Registries.BLOCK, Codec.intRange(0, 100_000)).build();

    /** As páginas do Bestiário, uma por criatura: {@code data/minesla/data_maps/entity_type/bestiary.json}. O cliente também recebe. */
    public static final DataMapType<EntityType<?>, Creature> BESTIARY =
            DataMapType.builder(Minesla.id("bestiary"), Registries.ENTITY_TYPE, Creature.CODEC).synced(Creature.CODEC, true).build();

    private ModDataMaps() {}

    public static void register(RegisterDataMapTypesEvent event) {
        event.register(MINING_XP);
        event.register(BESTIARY);
    }
}
