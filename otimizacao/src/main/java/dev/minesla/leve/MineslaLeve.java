package dev.minesla.leve;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;

@Mod(MineslaLeve.ID)
public final class MineslaLeve {
    public static final String ID = "minesla_leve";

    public MineslaLeve(IEventBus bus, ModContainer mod) {
        mod.registerConfig(ModConfig.Type.COMMON, Ajustes.SPEC);
        bus.addListener((ModConfigEvent.Loading event) -> Ajustes.ler());
        bus.addListener((ModConfigEvent.Reloading event) -> Ajustes.ler());
    }
}
