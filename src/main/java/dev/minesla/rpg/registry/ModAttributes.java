package dev.minesla.rpg.registry;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.entity.ModEntities;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.PercentageAttribute;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModAttributes {
    private static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(Registries.ATTRIBUTE, Minesla.MOD_ID);

    private static final double HEALTH_LIMIT = 100_000;

    /** Divide o dano recebido por 1 + resistência: com 5 (+500%), chega um sexto do dano. */
    public static final DeferredHolder<Attribute, Attribute> RESISTANCE = ATTRIBUTES.register("resistance",
            () -> new PercentageAttribute("attribute.minesla.resistance", 0.0, 0.0, 100.0).setSyncable(true));
    public static final DeferredHolder<Attribute, Attribute> MAX_MANA = ATTRIBUTES.register("max_mana",
            () -> new RangedAttribute("attribute.minesla.max_mana", 100.0, 0.0, 10000.0).setSyncable(true));
    /** Multiplicador do poder das magias; 1 é o valor normal. */
    public static final DeferredHolder<Attribute, Attribute> SPELL_POWER = ATTRIBUTES.register("spell_power",
            () -> new PercentageAttribute("attribute.minesla.spell_power", 1.0, 0.0, 100.0).setSyncable(true));
    /** Velocidade de regeneração da mana; 1 é o valor normal. */
    public static final DeferredHolder<Attribute, Attribute> MANA_REGEN = ATTRIBUTES.register("mana_regen",
            () -> new PercentageAttribute("attribute.minesla.mana_regen", 1.0, 0.0, 100.0).setSyncable(true));
    public static final DeferredHolder<Attribute, Attribute> MAX_ENERGY = ATTRIBUTES.register("max_energy",
            () -> new RangedAttribute("attribute.minesla.max_energy", 100.0, 0.0, 10000.0).setSyncable(true));

    /** Chance de cada acerto ser crítico, de 0 a 1. Só artefatos mudam. */
    public static final DeferredHolder<Attribute, Attribute> CRIT_CHANCE = ATTRIBUTES.register("crit_chance",
            () -> new PercentageAttribute("attribute.minesla.crit_chance", 0.05, 0.0, 1.0).setSyncable(true));
    /** Quanto um crítico causa a mais: 0,5 é +50%. Só artefatos mudam. */
    public static final DeferredHolder<Attribute, Attribute> CRIT_DAMAGE = ATTRIBUTES.register("crit_damage",
            () -> new PercentageAttribute("attribute.minesla.crit_damage", 0.5, 0.0, 100.0).setSyncable(true));

    /** Parte do dano que a armadura tira depois da Defesa e da proteção: com 0,3, um golpe de 10 vira 7. Nunca passa da metade. */
    public static final DeferredHolder<Attribute, Attribute> DAMAGE_CUT = ATTRIBUTES.register("damage_cut",
            () -> new PercentageAttribute("attribute.minesla.damage_cut", 0.0, 0.0, 0.5).setSyncable(true));

    private ModAttributes() {}

    /** O jogo corta a vida máxima em 1.024. Outro mod pode já ter subido mais. */
    public static void liftHealthLimit() {
        RangedAttribute health = (RangedAttribute) Attributes.MAX_HEALTH.value();
        health.maxValue = Math.max(health.maxValue, HEALTH_LIMIT);
    }

    public static void register(IEventBus modBus) {
        ATTRIBUTES.register(modBus);
        modBus.addListener(ModAttributes::addToPlayer);
    }

    private static void addToPlayer(EntityAttributeModificationEvent event) {
        ATTRIBUTES.getEntries().forEach(attribute -> event.add(EntityType.PLAYER, attribute));
        event.add(ModEntities.ADVENTURER.get(), DAMAGE_CUT);
    }
}
