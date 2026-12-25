package dev.minesla.leve.mixin.client;

import dev.minesla.leve.client.Ocultavel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(BlockEntity.class)
public abstract class BlockEntityMixin implements Ocultavel {
    @Unique
    private int leve$proxima;

    @Unique
    private boolean leve$estaOculto;

    @Unique
    private int leve$ponto;

    @Override
    public int leve$proximaChecagem() {
        return leve$proxima;
    }

    @Override
    public boolean leve$oculto() {
        return leve$estaOculto;
    }

    @Override
    public int leve$pontoVisivel() {
        return leve$ponto;
    }

    @Override
    public void leve$guardar(int proximaChecagem, boolean oculto, int pontoVisivel) {
        leve$proxima = proximaChecagem;
        leve$estaOculto = oculto;
        leve$ponto = pontoVisivel;
    }
}
