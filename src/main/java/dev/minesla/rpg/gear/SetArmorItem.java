package dev.minesla.rpg.gear;

import com.google.common.base.Suppliers;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.client.gear.ArmorSetRenderer;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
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
            EquipmentSlot slot = type.getSlot();
            piece(slot).forEach(bonus -> builder.add(bonus.attribute(), bonus.modifier(Minesla.id("armor/" + slot.getName())), EquipmentSlotGroup.bySlot(slot)));
            return builder.build();
        });
    }

    /** Nome do conjunto nos arquivos {@code geo/armor} e {@code textures/armor}. Peças com o mesmo nome formam um conjunto. */
    public abstract String model();

    /** Os bônus de duas e de quatro peças. */
    public abstract ArmorSet.Tiers tiers();

    /** O que a peça dá sozinha, além da proteção. */
    abstract List<ArmorSet.Bonus> piece(EquipmentSlot slot);

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers() {
        return modifiers.get();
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
