package dev.minesla.rpg.gear;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorMaterial;

/** Uma peça feita de um dos nove minérios, de guerra ou arcana. */
public final class ArmorPieceItem extends SetArmorItem {
    private final OreMaterial ore;
    private final GearFocus focus;

    public ArmorPieceItem(OreMaterial ore, GearFocus focus, Holder<ArmorMaterial> armor, Type type, Properties properties) {
        super(armor, type, ore.armorDurability(), properties);
        this.ore = ore;
        this.focus = focus;
    }

    public OreMaterial ore() {
        return ore;
    }

    public GearFocus focus() {
        return focus;
    }

    @Override
    public String model() {
        return ore.id() + "_" + focus.id();
    }

    @Override
    public ArmorSet.Tiers tiers() {
        return ArmorSet.tiers(ore, focus);
    }

    @Override
    List<ArmorSet.Bonus> piece(EquipmentSlot slot) {
        return ArmorSet.piece(focus, ore.rank(), slot);
    }
}
