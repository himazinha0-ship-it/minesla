package dev.minesla.rpg.network;

import dev.minesla.rpg.client.backpack.BackpackScreen;
import dev.minesla.rpg.client.DamageNumbers;
import dev.minesla.rpg.client.atlas.AtlasRecorder;
import dev.minesla.rpg.client.bestiary.BestiaryScreen;
import dev.minesla.rpg.client.combat.ClientCombat;
import dev.minesla.rpg.client.fishing.FishingHud;
import dev.minesla.rpg.client.kingdom.EscapeScene;
import dev.minesla.rpg.client.kingdom.FinaleScene;
import dev.minesla.rpg.client.kingdom.GateScene;
import dev.minesla.rpg.client.kingdom.HouseScene;
import dev.minesla.rpg.client.kingdom.KingdomClient;
import dev.minesla.rpg.client.kingdom.RideScene;
import dev.minesla.rpg.client.kingdom.RoyalScene;
import dev.minesla.rpg.client.magic.ClientMagic;
import dev.minesla.rpg.client.party.PartyClient;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class ModNetwork {
    /** Mude quando o formato de algum pacote mudar, para barrar versões incompatíveis. */
    private static final String VERSION = "14";

    private ModNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(VERSION)
                .playToServer(SpendPointsPayload.TYPE, SpendPointsPayload.STREAM_CODEC, SpendPointsPayload::handle)
                .playToServer(CombatInputPayload.TYPE, CombatInputPayload.STREAM_CODEC, CombatInputPayload::handle)
                .playToServer(OffhandAttackPayload.TYPE, OffhandAttackPayload.STREAM_CODEC, OffhandAttackPayload::handle)
                .playToServer(SelectSpellPayload.TYPE, SelectSpellPayload.STREAM_CODEC, SelectSpellPayload::handle)
                .playToServer(OpenArtifactsPayload.TYPE, OpenArtifactsPayload.STREAM_CODEC, OpenArtifactsPayload::handle)
                .playToServer(OpenBackpackPayload.TYPE, OpenBackpackPayload.STREAM_CODEC, OpenBackpackPayload::handle)
                .playToClient(OpenBestiaryPayload.TYPE, OpenBestiaryPayload.STREAM_CODEC, (payload, context) -> BestiaryScreen.open(payload.drops()))
                .playToServer(BackpackCraftPayload.TYPE, BackpackCraftPayload.STREAM_CODEC, BackpackCraftPayload::handle)
                .playToServer(BackpackSortPayload.TYPE, BackpackSortPayload.STREAM_CODEC, BackpackSortPayload::handle)
                .playToClient(BackpackRecipesPayload.TYPE, BackpackRecipesPayload.STREAM_CODEC, (payload, context) -> BackpackScreen.onRecipes(payload))
                .playToServer(FishingEndPayload.TYPE, FishingEndPayload.STREAM_CODEC, FishingEndPayload::handle)
                .playToClient(FishingStartPayload.TYPE, FishingStartPayload.STREAM_CODEC, (payload, context) -> FishingHud.onStart(payload))
                .playToServer(SpeedInputPayload.TYPE, SpeedInputPayload.STREAM_CODEC, SpeedInputPayload::handle)
                .playToServer(MountActionPayload.TYPE, MountActionPayload.STREAM_CODEC, MountActionPayload::handle)
                .playToServer(KingdomActionPayload.TYPE, KingdomActionPayload.STREAM_CODEC, KingdomActionPayload::handle)
                .playToServer(PartyActionPayload.TYPE, PartyActionPayload.STREAM_CODEC, PartyActionPayload::handle)
                // Dentro de um lambda, a classe do cliente nunca é carregada em um servidor dedicado.
                .playToClient(PartyPayload.TYPE, PartyPayload.STREAM_CODEC, (payload, context) -> PartyClient.onParty(payload))
                .playToClient(SpeechPayload.TYPE, SpeechPayload.STREAM_CODEC, (payload, context) -> KingdomClient.onSpeech(payload))
                .playToClient(GuildPayload.TYPE, GuildPayload.STREAM_CODEC, (payload, context) -> KingdomClient.onGuild(payload))
                .playToClient(ShopPayload.TYPE, ShopPayload.STREAM_CODEC, (payload, context) -> KingdomClient.onShop(payload))
                .playToClient(BankPayload.TYPE, BankPayload.STREAM_CODEC, (payload, context) -> KingdomClient.onBank(payload))
                .playToClient(HouseTourPayload.TYPE, HouseTourPayload.STREAM_CODEC, (payload, context) -> HouseScene.onStep(payload))
                .playToClient(DestinationsPayload.TYPE, DestinationsPayload.STREAM_CODEC, (payload, context) -> KingdomClient.onDestinations(payload))
                .playToClient(GatewayPayload.TYPE, GatewayPayload.STREAM_CODEC, (payload, context) -> KingdomClient.onGateway(payload))
                .playToClient(DialoguePayload.TYPE, DialoguePayload.STREAM_CODEC, (payload, context) -> KingdomClient.onDialogue(payload))
                .playToClient(NewsPayload.TYPE, NewsPayload.STREAM_CODEC, (payload, context) -> KingdomClient.onNews(payload))
                .playToClient(MarkersPayload.TYPE, MarkersPayload.STREAM_CODEC, (payload, context) -> KingdomClient.onMarkers(payload))
                .playToClient(GatePayload.TYPE, GatePayload.STREAM_CODEC, (payload, context) -> GateScene.onGate(payload, (LocalPlayer) context.player()))
                .playToClient(ScenePayload.TYPE, ScenePayload.STREAM_CODEC, (payload, context) -> RoyalScene.onScene(payload))
                .playToClient(FinalePayload.TYPE, FinalePayload.STREAM_CODEC, (payload, context) -> FinaleScene.onScene(payload))
                .playToClient(EscapePayload.TYPE, EscapePayload.STREAM_CODEC, (payload, context) -> EscapeScene.onStep(payload))
                .playToClient(RidePayload.TYPE, RidePayload.STREAM_CODEC, (payload, context) -> RideScene.onStep(payload))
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
                .playToClient(DamageDealtPayload.TYPE, DamageDealtPayload.STREAM_CODEC,
                        (payload, context) -> DamageNumbers.onDamage(payload))
                .playToClient(AtlasWorldPayload.TYPE, AtlasWorldPayload.STREAM_CODEC,
                        (payload, context) -> AtlasRecorder.onWorld(payload));
    }
}
