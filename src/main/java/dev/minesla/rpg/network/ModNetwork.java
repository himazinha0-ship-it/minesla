package dev.minesla.rpg.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class ModNetwork {
    /** Mude quando o formato de algum pacote mudar, para barrar versões incompatíveis. */
    private static final String VERSION = "1";

    private ModNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION).playToServer(
                SpendPointsPayload.TYPE, SpendPointsPayload.STREAM_CODEC, SpendPointsPayload::handle);
    }
}
