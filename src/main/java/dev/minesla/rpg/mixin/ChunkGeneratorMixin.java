package dev.minesla.rpg.mixin;

import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.kingdom.world.KingdomTerrain;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * As cidades entram por aqui, e não como estruturas do jogo: uma estrutura só alcança 8 chunks em volta do começo, e a capital tem 63.
 */
@Mixin(ChunkGenerator.class)
abstract class ChunkGeneratorMixin {
    @Shadow
    @Final
    protected BiomeSource biomeSource;

    @Inject(method = "applyBiomeDecoration", at = @At("TAIL"))
    private void minesla$buildKingdoms(WorldGenLevel level, ChunkAccess chunk, StructureManager structures, CallbackInfo info) {
        if (biomeSource instanceof KingdomMap.Holds holder && holder.minesla$map() != null) {
            KingdomTerrain.decorate(level, chunk, holder.minesla$map());
        }
    }
}
