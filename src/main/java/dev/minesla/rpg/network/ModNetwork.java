package dev.minesla.rpg.network;

import dev.minesla.rpg.client.combat.ClientCombat;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class ModNetwork {
    /** Mude quando o formato de algum pacote mudar, para barrar versões incompatíveis. */
    private static final String VERSION = "2";

    private ModNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION)
                .playToServer(SpendPointsPayload.TYPE, SpendPointsPayload.STREAM_CODEC, SpendPointsPayload::handle)
                .playToServer(CombatInputPayload.TYPE, CombatInputPayload.STREAM_CODEC, CombatInputPayload::handle)
                .playToServer(OffhandAttackPayload.TYPE, OffhandAttackPayload.STREAM_CODEC, OffhandAttackPayload::handle)
                // Dentro de um lambda, a classe do cliente nunca é carregada em um servidor dedicado.
                .playToClient(CombatActionPayload.TYPE, CombatActionPayload.STREAM_CODEC,
                        (payload, context) -> ClientCombat.onAction(payload));
    }
}
