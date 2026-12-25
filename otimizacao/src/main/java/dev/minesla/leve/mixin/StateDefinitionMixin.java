package dev.minesla.leve.mixin;

import com.google.common.collect.ImmutableSortedMap;
import dev.minesla.leve.VizinhosCompactos;
import java.util.Map;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.StateHolder;
import net.minecraft.world.level.block.state.properties.Property;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(StateDefinition.class)
public abstract class StateDefinitionMixin {
    @Shadow
    @Final
    private ImmutableSortedMap<String, Property<?>> propertiesByName;

    @Unique
    private VizinhosCompactos.Bloco leve$bloco;

    @Unique
    private int leve$proximo;

    /** O mapa guarda os estados na ordem em que foram criados, a mesma em que este método é chamado. */
    @Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/StateHolder;populateNeighbours(Ljava/util/Map;)V"))
    private void leve$vizinhosPorConta(StateHolder<?, ?> estado, Map<Map<Property<?>, Comparable<?>>, ?> estados) {
        if (leve$bloco == null) {
            leve$bloco = new VizinhosCompactos.Bloco(propertiesByName.values(), estados.values());
        }
        ((StateHolderMixin) estado).leve$setVizinhos(new VizinhosCompactos<>(leve$bloco, leve$proximo++));
        if (leve$proximo == estados.size()) {
            leve$bloco = null;
        }
    }
}
