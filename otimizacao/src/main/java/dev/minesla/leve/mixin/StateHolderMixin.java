package dev.minesla.leve.mixin;

import com.google.common.collect.Table;
import net.minecraft.world.level.block.state.StateHolder;
import net.minecraft.world.level.block.state.properties.Property;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(StateHolder.class)
public interface StateHolderMixin {
    @Accessor("neighbours")
    void leve$setVizinhos(Table<Property<?>, Comparable<?>, ?> vizinhos);
}
