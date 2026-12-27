package dev.minesla.rpg.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.TheEndBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** O jogo sorteia os biomas sem direção certa. Dentro dos países e em volta das capitais do Nether e do End, quem decide é o {@link KingdomMap}. */
@Mixin({MultiNoiseBiomeSource.class, TheEndBiomeSource.class})
abstract class BiomeSourceMixin implements KingdomMap.Holds {
    @Unique
    private volatile KingdomMap minesla$map;

    @Override
    public KingdomMap minesla$map() {
        return minesla$map;
    }

    @Override
    public void minesla$setMap(KingdomMap map) {
        minesla$map = map;
    }

    @ModifyReturnValue(method = "collectPossibleBiomes", at = @At("RETURN"))
    private Stream<Holder<Biome>> minesla$addBiomes(Stream<Holder<Biome>> original) {
        KingdomMap map = minesla$map;
        return map == null ? original : Stream.concat(original, map.added().stream());
    }

    @ModifyReturnValue(method = "getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;",
            at = @At("RETURN"))
    private Holder<Biome> minesla$chooseBiome(Holder<Biome> original, int x, int y, int z, Climate.Sampler sampler) {
        KingdomMap map = minesla$map;
        return map == null ? original : map.biome(x, z, original);
    }
}
