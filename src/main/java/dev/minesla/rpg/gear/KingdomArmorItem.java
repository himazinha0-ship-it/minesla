package dev.minesla.rpg.gear;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ArmorMaterial;

/** Uma peça da armadura de um reino. */
public final class KingdomArmorItem extends SetArmorItem {
    private final KingdomSet set;

    public KingdomArmorItem(KingdomSet set, Holder<ArmorMaterial> armor, Type type, Properties properties) {
        super(armor, type, set.durability(), properties);
        this.set = set;
    }

    @Override
    public String model() {
        return set.id();
    }

    @Override
    public List<ArmorSet.Bonus> setBonus() {
        return set.bonus();
    }

    @Override
    void pieceBonus(String slot, Consumer<ArmorSet.Bonus> output) {
        set.pieceBonus(slot, output);
    }
}
