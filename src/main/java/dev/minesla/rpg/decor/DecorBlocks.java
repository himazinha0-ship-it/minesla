package dev.minesla.rpg.decor;

import dev.minesla.rpg.Minesla;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Todos os blocos decorativos, na ordem da lista que {@code tools/decoracao.py} escreve. */
public final class DecorBlocks {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Minesla.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Minesla.MOD_ID);

    public static final Map<DecorSpec, DeferredBlock<Block>> ALL = new LinkedHashMap<>();
    private static final Map<String, DeferredBlock<Block>> BY_ID = new LinkedHashMap<>();

    static {
        for (DecorSpec spec : DecorSpec.read()) {
            DeferredBlock<Block> block = BLOCKS.register(spec.id(), () -> create(spec));
            ALL.put(spec, block);
            BY_ID.put(spec.id(), block);
        }
    }

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StorageBlock.Storage>> STORAGE = ENTITIES.register("decor_storage",
            () -> BlockEntityType.Builder.of(StorageBlock.Storage::new, ofKind("storage")).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DisplayBlock.Shown>> SHOWN = ENTITIES.register("decor_display",
            () -> BlockEntityType.Builder.of(DisplayBlock.Shown::new, ofKind("display")).build(null));

    private DecorBlocks() {}

    private static Block create(DecorSpec spec) {
        return switch (spec.kind()) {
            case "join" -> new JoinBlock(spec);
            case "counter" -> new CounterBlock(spec);
            case "gate" -> new CounterBlock.Gate(spec);
            case "storage" -> new StorageBlock(spec);
            case "bed" -> new DoubleBedBlock(spec);
            case "curtain" -> new CurtainBlock(spec);
            case "fence" -> new FenceBlock(DecorBlock.properties(spec));
            case "keg" -> new KegBlock(spec);
            case "cup", "drink" -> new CupBlock(spec);
            case "display" -> new DisplayBlock(spec);
            case "board" -> new GuildBoardBlock(spec);
            case "clock" -> new TargetBlock.Clock(spec);
            case "target" -> new TargetBlock(spec);
            case "plain" -> new DecorBlock(spec);
            default -> throw new IllegalArgumentException("Tipo de bloco desconhecido: " + spec.kind());
        };
    }

    private static Block[] ofKind(String kind) {
        return ALL.entrySet().stream().filter(entry -> entry.getKey().kind().equals(kind)).map(entry -> entry.getValue().get()).toArray(Block[]::new);
    }

    public static Block get(String id) {
        return BY_ID.get(id).get();
    }

    public static boolean has(String id) {
        return BY_ID.containsKey(id);
    }

    public static List<String> ids() {
        return List.copyOf(BY_ID.keySet());
    }

    static Item item(String id) {
        return BuiltInRegistries.ITEM.get(Minesla.id(id));
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ENTITIES.register(modBus);
    }

    /** O boneco de treino só fala com quem bateu nele. */
    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof TrainingDummy dummy && event.getSource().getEntity() instanceof ServerPlayer player) {
            dummy.report(player, event.getNewDamage());
        }
    }
}
