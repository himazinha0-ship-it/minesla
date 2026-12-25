package dev.minesla.rpg.registry;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.combat.CombatState;
import dev.minesla.rpg.combat.CombatStatus;
import dev.minesla.rpg.stats.PlayerStats;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModAttachments {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Minesla.MOD_ID);

    /** Salvo com o jogador, mantido após a morte e enviado apenas ao próprio dono. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<PlayerStats>> STATS =
            ATTACHMENTS.register("stats", () -> AttachmentType.builder(() -> PlayerStats.NEW)
                    .serialize(PlayerStats.CODEC)
                    .copyOnDeath()
                    .sync((holder, viewer) -> holder == viewer, PlayerStats.STREAM_CODEC)
                    .build());

    /** Energia e recargas. Não é salvo: ao entrar ou renascer, a energia volta cheia. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CombatStatus>> COMBAT_STATUS =
            ATTACHMENTS.register("combat_status", () -> AttachmentType.builder(() -> CombatStatus.FULL)
                    .sync((holder, viewer) -> holder == viewer, CombatStatus.STREAM_CODEC)
                    .build());

    /** Uso interno do servidor. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CombatState>> COMBAT_STATE =
            ATTACHMENTS.register("combat_state", () -> AttachmentType.builder(CombatState::new).build());

    private ModAttachments() {}

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }
}
