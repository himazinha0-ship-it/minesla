package dev.minesla.rpg.mixin;

import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Deixa a tela da mochila mover os espaços, para rolar e buscar. */
@Mixin(Slot.class)
public interface SlotAccess {
    @Mutable
    @Accessor("x")
    void minesla$setX(int x);

    @Mutable
    @Accessor("y")
    void minesla$setY(int y);
}
