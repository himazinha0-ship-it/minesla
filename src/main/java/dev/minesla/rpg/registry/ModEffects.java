package dev.minesla.rpg.registry;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.combat.StunnedEffect;
import dev.minesla.rpg.magic.GlacialShieldEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEffects {
    private static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, Minesla.MOD_ID);

    public static final DeferredHolder<MobEffect, StunnedEffect> STUNNED =
            EFFECTS.register("stunned", StunnedEffect::new);

    public static final DeferredHolder<MobEffect, GlacialShieldEffect> GLACIAL_SHIELD =
            EFFECTS.register("glacial_shield", GlacialShieldEffect::new);

    private ModEffects() {}

    public static void register(IEventBus modBus) {
        EFFECTS.register(modBus);
    }
}
