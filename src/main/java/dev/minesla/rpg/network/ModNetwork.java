package dev.minesla.rpg.network;

import dev.minesla.rpg.client.atlas.AtlasRecorder;
import dev.minesla.rpg.client.combat.ClientCombat;
import dev.minesla.rpg.client.magic.ClientMagic;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class ModNetwork {
    /** Mude quando o formato de algum pacote mudar, para barrar versões incompatíveis. */
    private static final String VERSION = "7";

    private ModNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION)
                .playToServer(SpendPointsPayload.TYPE, SpendPointsPayload.STREAM_CODEC, SpendPointsPayload::handle)
                .playToServer(CombatInputPayload.TYPE, CombatInputPayload.STREAM_CODEC, CombatInputPayload::handle)
                .playToServer(OffhandAttackPayload.TYPE, OffhandAttackPayload.STREAM_CODEC, OffhandAttackPayload::handle)
                .playToServer(SelectSpellPayload.TYPE, SelectSpellPayload.STREAM_CODEC, SelectSpellPayload::handle)
                .playToServer(OpenBackpackPayload.TYPE, OpenBackpackPayload.STREAM_CODEC, OpenBackpackPayload::handle)
                .playToServer(SpeedInputPayload.TYPE, SpeedInputPayload.STREAM_CODEC, SpeedInputPayload::handle)
                // Dentro de um lambda, a classe do cliente nunca é carregada em um servidor dedicado.
                .playToClient(CombatActionPayload.TYPE, CombatActionPayload.STREAM_CODEC,
                        (payload, context) -> ClientCombat.onAction(payload))
                .playToClient(SpellCastPayload.TYPE, SpellCastPayload.STREAM_CODEC,
                        (payload, context) -> ClientMagic.onCast(payload))
                .playToClient(BeamPayload.TYPE, BeamPayload.STREAM_CODEC,
                        (payload, context) -> ClientMagic.onBeam(payload))
                .playToClient(ImpactPayload.TYPE, ImpactPayload.STREAM_CODEC,
                        (payload, context) -> ClientCombat.onImpact(payload))
                .playToClient(ArcPayload.TYPE, ArcPayload.STREAM_CODEC,
                        (payload, context) -> ClientCombat.onArc(payload))
                .playToClient(AtlasWorldPayload.TYPE, AtlasWorldPayload.STREAM_CODEC,
                        (payload, context) -> AtlasRecorder.onWorld(payload));
    }
}
