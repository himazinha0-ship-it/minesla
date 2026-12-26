package dev.minesla.rpg.artifact;

import dev.minesla.rpg.registry.ModComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Uma peça de um conjunto. O sorteio fica no componente {@link Artifact}. */
public final class ArtifactItem extends Item {
    private final ArtifactSet set;
    private final ArtifactSlot slot;

    public ArtifactItem(ArtifactSet set, ArtifactSlot slot, Properties properties) {
        super(properties.stacksTo(1).fireResistant());
        this.set = set;
        this.slot = slot;
    }

    public ArtifactSet set() {
        return set;
    }

    public ArtifactSlot slot() {
        return slot;
    }

    public static @Nullable Artifact data(ItemStack stack) {
        return stack.get(ModComponents.ARTIFACT);
    }

    /** Só o criativo e o {@code /give} criam um artefato sem sorteio; ele é feito aqui, como lendário. */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int index, boolean selected) {
        if (!level.isClientSide && data(stack) == null) {
            stack.set(ModComponents.ARTIFACT, Artifact.roll(set, slot, ArtifactQuality.LEGENDARY, level.random));
        }
    }

    @Override
    public Component getName(ItemStack stack) {
        Artifact artifact = data(stack);
        return artifact == null ? super.getName(stack) : super.getName(stack).copy().withColor(artifact.quality().color);
    }
}
