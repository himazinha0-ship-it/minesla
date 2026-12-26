package dev.minesla.rpg.gear;

import com.google.common.base.Suppliers;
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
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Uma peça de armadura com modelo 3D próprio e bônus de conjunto. */
public abstract class SetArmorItem extends ArmorItem implements GeoItem {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Supplier<ItemAttributeModifiers> modifiers;

    SetArmorItem(Holder<ArmorMaterial> armor, Type type, int durability, Properties properties) {
        super(armor, type, properties.durability(type.getDurability(durability)));
        this.modifiers = Suppliers.memoize(() -> {
            ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
            super.getDefaultAttributeModifiers().modifiers()
                    .forEach(entry -> builder.add(entry.attribute(), entry.modifier(), entry.slot()));
            pieceBonus(type.getSlot().getName(), bonus ->
                    builder.add(bonus.attribute(), bonus.modifier(), EquipmentSlotGroup.bySlot(type.getSlot())));
            return builder.build();
        });
    }

    /** Nome do conjunto nos arquivos {@code geo/armor} e {@code textures/armor}. Peças com o mesmo nome formam um conjunto. */
    public abstract String model();

    public abstract List<ArmorSet.Bonus> setBonus();

    /** O que a peça dá sozinha, além da proteção. */
    abstract void pieceBonus(String slot, Consumer<ArmorSet.Bonus> output);

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers() {
        return modifiers.get();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.minesla.set").withStyle(ChatFormatting.GOLD));
        for (ArmorSet.Bonus bonus : setBonus()) {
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
