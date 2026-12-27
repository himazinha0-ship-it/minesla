package dev.minesla.rpg.client.decor;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.decor.DecorBlocks;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

/**
 * Deixa de desenhar os móveis de dentro das casas distantes. Uma capital tem milhares, ninguém os vê de longe, e o jogo os desenharia
 * todos. Quando a câmera muda de seção, só as seções que entraram ou saíram do alcance são refeitas.
 */
final class FarRooms {
    /** Até quantas seções de 16 blocos, para cada lado, tudo é desenhado. */
    private static final int REACH = 4;
    /** Com mais luz do céu do que isto, o bloco está do lado de fora, embaixo de um beiral ou junto de uma janela. */
    private static final int INDOORS = 12;
    private static final ModelProperty<Boolean> HIDDEN = new ModelProperty<>();
    private static final long NOWHERE = Long.MIN_VALUE;

    /** A coluna de seções da câmera. As threads que montam o terreno só leem. */
    private static volatile long center = NOWHERE;
    private static ClientLevel lastLevel;
    private static Set<Block> decor = Set.of();

    private FarRooms() {}

    static void register(IEventBus modBus) {
        modBus.addListener((ModelEvent.ModifyBakingResult event) -> {
            Set<ResourceLocation> ids = DecorBlocks.ids().stream().map(Minesla::id).collect(Collectors.toSet());
            event.getModels().replaceAll((where, model) -> ids.contains(where.id()) && !where.variant().equals("inventory") && !where.variant().equals("standalone")
                    ? new Furniture(model) : model);
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> follow(Minecraft.getInstance()));
    }

    private static void follow(Minecraft minecraft) {
        ClientLevel level = minecraft.level;
        if (level == null) {
            center = NOWHERE;
            lastLevel = null;
            return;
        }
        BlockPos camera = minecraft.gameRenderer.getMainCamera().getBlockPosition();
        int x = SectionPos.blockToSectionCoord(camera.getX());
        int z = SectionPos.blockToSectionCoord(camera.getZ());
        long now = SectionPos.asLong(x, 0, z);
        long before = center;
        if (now == before && level == lastLevel) {
            return;
        }
        center = now;
        if (level != lastLevel) {
            // Um mundo recém-aberto ainda não tem nada montado, mas o que já tiver sido montado sem centro mostra tudo.
            before = NOWHERE;
            lastLevel = level;
            decor = DecorBlocks.ids().stream().map(DecorBlocks::get).collect(Collectors.toSet());
        }
        if (before == NOWHERE) {
            return;
        }
        int oldX = SectionPos.x(before);
        int oldZ = SectionPos.z(before);
        refresh(minecraft, level, oldX, oldZ, x, z);
        refresh(minecraft, level, x, z, oldX, oldZ);
    }

    /** Refaz as seções que estavam ao alcance do primeiro ponto e não estão ao do segundo. */
    private static void refresh(Minecraft minecraft, ClientLevel level, int x, int z, int otherX, int otherZ) {
        for (int cx = x - REACH; cx <= x + REACH; cx++) {
            for (int cz = z - REACH; cz <= z + REACH; cz++) {
                if (isNear(cx, cz, otherX, otherZ) || !(level.getChunk(cx, cz, ChunkStatus.FULL, false) instanceof LevelChunk chunk)) {
                    continue;
                }
                LevelChunkSection[] sections = chunk.getSections();
                for (int i = 0; i < sections.length; i++) {
                    if (!sections[i].hasOnlyAir() && sections[i].maybeHas(state -> decor.contains(state.getBlock()))) {
                        minecraft.levelRenderer.setSectionDirty(cx, chunk.getSectionYFromSectionIndex(i), cz);
                    }
                }
            }
        }
    }

    private static boolean isNear(int x, int z, int otherX, int otherZ) {
        return Math.abs(x - otherX) <= REACH && Math.abs(z - otherZ) <= REACH;
    }

    private static boolean isHidden(BlockAndTintGetter level, BlockPos pos) {
        long middle = center;
        // No Nether e no End não há luz do céu para dizer o que está coberto.
        if (middle == NOWHERE || lastLevel == null || !lastLevel.dimensionType().hasSkyLight()
                || isNear(pos.getX() >> 4, pos.getZ() >> 4, SectionPos.x(middle), SectionPos.z(middle))) {
            return false;
        }
        int light = level.getBrightness(LightLayer.SKY, pos);
        if (light > 0) {
            return light <= INDOORS;
        }
        // Dentro de um bloco cheio não há luz, então valem também os vizinhos.
        for (Direction side : Direction.values()) {
            if (level.getBrightness(LightLayer.SKY, pos.relative(side)) > INDOORS) {
                return false;
            }
        }
        return true;
    }

    private static final class Furniture extends BakedModelWrapper<BakedModel> {
        private Furniture(BakedModel model) {
            super(model);
        }

        @Override
        public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
            return isHidden(level, pos) ? ModelData.builder().with(HIDDEN, true).build() : super.getModelData(level, pos, state, data);
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random, ModelData data, @Nullable RenderType type) {
            return data.has(HIDDEN) ? List.of() : super.getQuads(state, side, random, data, type);
        }
    }
}
