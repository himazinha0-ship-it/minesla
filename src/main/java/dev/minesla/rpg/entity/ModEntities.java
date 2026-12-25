package dev.minesla.rpg.entity;

import dev.minesla.rpg.Minesla;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, Minesla.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<SpellProjectile>> SPELL_PROJECTILE =
            TYPES.register("spell_projectile", () -> EntityType.Builder.<SpellProjectile>of(SpellProjectile::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F).noSave().noSummon().fireImmune().clientTrackingRange(6).updateInterval(2)
                    .build("spell_projectile"));

    public static final DeferredHolder<EntityType<?>, EntityType<SpellZone>> SPELL_ZONE =
            TYPES.register("spell_zone", () -> EntityType.Builder.<SpellZone>of(SpellZone::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(2)
                    .build("spell_zone"));

    private ModEntities() {}

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
    }
}
