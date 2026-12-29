package dev.minesla.rpg.registry;

import com.mojang.serialization.Codec;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.artifact.Artifact;
import dev.minesla.rpg.backpack.BackpackSummary;
import dev.minesla.rpg.kingdom.crime.HouseKey;
import dev.minesla.rpg.kingdom.crime.OwnerKey;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModComponents {
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(
            Registries.DATA_COMPONENT_TYPE, Minesla.MOD_ID);

    /** Posição, na roda do cajado, da magia escolhida. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SELECTED_SPELL =
            COMPONENTS.registerComponentType("selected_spell", builder -> builder
                    .persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** O sorteio e o nível de um artefato. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Artifact>> ARTIFACT =
            COMPONENTS.registerComponentType("artifact", builder -> builder
                    .persistent(Artifact.CODEC).networkSynchronized(Artifact.STREAM_CODEC));

    /** A peça já passou pela forja de Cindária, que só reforça uma vez. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> TEMPERED =
            COMPONENTS.registerComponentType("tempered", builder -> builder.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));

    /** Rank mais alto de dungeon em que um quebra-selos funciona. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> GUILD_RANK =
            COMPONENTS.registerComponentType("guild_rank", builder -> builder.persistent(Codec.intRange(0, 6)).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** A casa que uma chave abre. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<HouseKey>> HOUSE_KEY =
            COMPONENTS.registerComponentType("house_key", builder -> builder.persistent(HouseKey.CODEC).networkSynchronized(HouseKey.STREAM_CODEC));

    /** De quem é uma chave pessoal. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<OwnerKey>> OWNER_KEY =
            COMPONENTS.registerComponentType("owner_key", builder -> builder.persistent(OwnerKey.CODEC).networkSynchronized(OwnerKey.STREAM_CODEC));

    /** Qual das mochilas do mundo é esta. O que há dentro fica em {@code Backpacks}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<UUID>> BACKPACK =
            COMPONENTS.registerComponentType("backpack", builder -> builder.persistent(UUIDUtil.CODEC).networkSynchronized(UUIDUtil.STREAM_CODEC));

    /** O resumo de uma mochila, para o texto do item. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BackpackSummary>> BACKPACK_SUMMARY =
            COMPONENTS.registerComponentType("backpack_summary", builder -> builder
                    .persistent(BackpackSummary.CODEC).networkSynchronized(BackpackSummary.STREAM_CODEC));

    private ModComponents() {}

    public static void register(IEventBus modBus) {
        COMPONENTS.register(modBus);
    }
}
