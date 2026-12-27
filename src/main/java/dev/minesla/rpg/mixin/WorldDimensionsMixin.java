package dev.minesla.rpg.mixin;

import com.mojang.serialization.Lifecycle;
import dev.minesla.rpg.finale.Arena;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldDimensions;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Qualquer dimensão a mais faz o jogo avisar que o mundo é experimental e sugerir uma cópia, a cada mundo criado ou aberto. A arena da batalha
 * final não muda nada nas outras três, então ela sozinha não conta. Com a dimensão de outro mod, o aviso continua.
 */
@Mixin(WorldDimensions.Complete.class)
public abstract class WorldDimensionsMixin {
    @Shadow
    @Final
    private Registry<LevelStem> dimensions;

    @Inject(method = "lifecycle", at = @At("HEAD"), cancellable = true)
    private void minesla$arenaIsStable(CallbackInfoReturnable<Lifecycle> info) {
        ResourceKey<LevelStem> arena = Registries.levelToLevelStem(Arena.DIMENSION);
        Set<ResourceKey<LevelStem>> others = dimensions.registryKeySet().stream().filter(key -> key != arena).collect(Collectors.toSet());
        if (others.size() < dimensions.size() && others.equals(Set.of(LevelStem.OVERWORLD, LevelStem.NETHER, LevelStem.END))
                && others.stream().allMatch(key -> dimensions.registrationInfo(key).map(entry -> entry.lifecycle() == Lifecycle.stable()).orElse(false))) {
            info.setReturnValue(Lifecycle.stable());
        }
    }
}
