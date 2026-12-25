package dev.minesla.rpg.gear;

import dev.minesla.rpg.client.gear.ArmorSetRenderer;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import com.google.common.base.Suppliers;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Uma peça de armadura com modelo 3D próprio. */
public final class ArmorPieceItem extends ArmorItem implements GeoItem {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final OreMaterial ore;
    private final GearFocus focus;
    private final Supplier<ItemAttributeModifiers> modifiers;

    public ArmorPieceItem(OreMaterial ore, GearFocus focus, Holder<ArmorMaterial> armor, Type type, Properties properties) {
        super(armor, type, properties.durability(type.getDurability(ore.armorDurability())));
        this.ore = ore;
        this.focus = focus;
        this.modifiers = Suppliers.memoize(() -> {
            ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
            super.getDefaultAttributeModifiers().modifiers()
                    .forEach(entry -> builder.add(entry.attribute(), entry.modifier(), entry.slot()));
            ArmorSet.pieceBonus(ore, focus, type.getSlot().getName(), bonus ->
                    builder.add(bonus.attribute(), bonus.modifier(), EquipmentSlotGroup.bySlot(type.getSlot())));
            return builder.build();
        });
    }

    public OreMaterial ore() {
        return ore;
    }

    public GearFocus focus() {
        return focus;
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers() {
        return modifiers.get();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.minesla.set").withStyle(ChatFormatting.GOLD));
        for (ArmorSet.Bonus bonus : ArmorSet.bonus(ore, focus)) {
            tooltip.add(Component.literal(" ").append(bonus.attribute().value().toComponent(bonus.modifier(), flag)));
        }
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            private ArmorSetRenderer renderer;

            @Override
            public <T extends LivingEntity> HumanoidModel<?> getGeoArmorRenderer(@Nullable T entity, ItemStack stack,
                    @Nullable EquipmentSlot slot, @Nullable HumanoidModel<T> original) {
                if (renderer == null) {
                    renderer = new ArmorSetRenderer();
                }
                return renderer;
            }
        });
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
