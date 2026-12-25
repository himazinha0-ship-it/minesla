package dev.minesla.leve.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.minesla.leve.Ajustes;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Nos gráficos rápidos as folhas são opacas, então a face entre duas folhas nunca aparece, mas o jogo a desenha mesmo assim.
 * Nos gráficos bonitos dá para ver através delas, e nada muda.
 *
 * <p>Fica aqui, e não em {@link LeavesBlock}, porque o Sodium já acrescenta um {@code skipRendering} àquela classe.
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateBaseMixin {
    @Shadow
    public abstract Block getBlock();

    @ModifyReturnValue(method = "skipRendering", at = @At("RETURN"))
    private boolean leve$entreFolhas(boolean pular, @Local(argsOnly = true) BlockState vizinho) {
        return pular || Ajustes.folhasEconomicas && getBlock() instanceof LeavesBlock && vizinho.getBlock() instanceof LeavesBlock
                && !Minecraft.useFancyGraphics();
    }
}
