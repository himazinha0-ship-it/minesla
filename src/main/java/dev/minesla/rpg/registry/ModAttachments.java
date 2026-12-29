package dev.minesla.rpg.registry;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.artifact.ArtifactState;
import dev.minesla.rpg.artifact.Artifacts;
import dev.minesla.rpg.bestiary.Bestiary;
import dev.minesla.rpg.combat.CombatState;
import dev.minesla.rpg.combat.CombatStatus;
import dev.minesla.rpg.enchant.EnchantState;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.PlayerBlocks;
import dev.minesla.rpg.kingdom.atlas.Discoveries;
import dev.minesla.rpg.magic.ManaStatus;
import dev.minesla.rpg.mount.Stable;
import dev.minesla.rpg.stats.PlayerStats;
import dev.minesla.rpg.stats.SpeedSetting;
import dev.minesla.rpg.stats.SpeedState;
import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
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

    /** Coroas, guilda, missões e cidades visitadas. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Journey>> JOURNEY =
            ATTACHMENTS.register("journey", () -> AttachmentType.builder(() -> Journey.NEW)
                    .serialize(Journey.CODEC)
                    .copyOnDeath()
                    .sync((holder, viewer) -> holder == viewer, Journey.STREAM_CODEC)
                    .build());

    /** O título em uso, que todos veem acima do nome. Refeito a cada entrada a partir da jornada. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<String>> SHOWN_TITLE =
            ATTACHMENTS.register("shown_title", () -> AttachmentType.builder(() -> "").serialize(Codec.STRING)
                    .sync(ByteBufCodecs.STRING_UTF8).build());

    /** Energia e recargas. Não é salvo: ao entrar ou renascer, a energia volta cheia. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CombatStatus>> COMBAT_STATUS =
            ATTACHMENTS.register("combat_status", () -> AttachmentType.builder(() -> CombatStatus.FULL)
                    .sync((holder, viewer) -> holder == viewer, CombatStatus.STREAM_CODEC)
                    .build());

    /** Mana e recarga das magias. Não é salvo, como a energia. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ManaStatus>> MANA =
            ATTACHMENTS.register("mana", () -> AttachmentType.builder(() -> ManaStatus.FULL)
                    .sync((holder, viewer) -> holder == viewer, ManaStatus.STREAM_CODEC)
                    .build());

    /** Lugares visitados, para o Atlas. Salvo, mantido após a morte e enviado apenas ao próprio dono. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Discoveries>> DISCOVERIES =
            ATTACHMENTS.register("discoveries", () -> AttachmentType.builder(() -> Discoveries.NONE)
                    .serialize(Discoveries.CODEC)
                    .copyOnDeath()
                    .sync((holder, viewer) -> holder == viewer, Discoveries.STREAM_CODEC)
                    .build());

    /** Saque das dungeons de missão que o jogador ainda não pegou. Salvo e mantido após a morte; só o servidor usa. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<List<ItemStack>>> SPOILS =
            ATTACHMENTS.register("spoils", () -> AttachmentType.<List<ItemStack>>builder(() -> List.of())
                    .serialize(ItemStack.CODEC.listOf())
                    .copyOnDeath()
                    .build());

    /** O portal por onde o jogador entrou em Cindária, para a praça de lá devolvê-lo ao mesmo lugar. Só o servidor usa. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<GlobalPos>> NETHER_DOOR =
            ATTACHMENTS.register("nether_door", () -> AttachmentType.builder(() -> GlobalPos.of(Level.OVERWORLD, BlockPos.ZERO))
                    .serialize(GlobalPos.CODEC)
                    .copyOnDeath()
                    .build());

    /** Como a guarda de Estelária vê o jogador; os valores estão em {@code Watch}. Salvo, mas esquecido na morte. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> STAR_WATCH =
            ATTACHMENTS.register("star_watch", () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).build());

    /** Escolha da tecla de velocidade, salva com o jogador. Só o servidor usa. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SpeedSetting>> SPEED_SETTING =
            ATTACHMENTS.register("speed_setting", () -> AttachmentType.builder(() -> SpeedSetting.DEFAULT)
                    .serialize(SpeedSetting.CODEC)
                    .copyOnDeath()
                    .build());

    /** Uso interno do servidor. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SpeedState>> SPEED_STATE =
            ATTACHMENTS.register("speed_state", () -> AttachmentType.builder(SpeedState::new).build());

    /** Uso interno do servidor. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CombatState>> COMBAT_STATE =
            ATTACHMENTS.register("combat_state", () -> AttachmentType.builder(CombatState::new).build());

    /** Os cinco artefatos equipados. Salvos com o jogador, mantidos após a morte e enviados apenas ao próprio dono. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<List<ItemStack>>> ARTIFACTS =
            ATTACHMENTS.register("artifacts", () -> AttachmentType.builder(() -> Artifacts.NONE)
                    .serialize(Artifacts.CODEC)
                    .copyOnDeath()
                    .sync((holder, viewer) -> holder == viewer, Artifacts.STREAM_CODEC)
                    .build());

    /** Uso interno do servidor. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ArtifactState>> ARTIFACT_STATE =
            ATTACHMENTS.register("artifact_state", () -> AttachmentType.builder(ArtifactState::new).build());

    /** Uso interno do servidor. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<EnchantState>> ENCHANT_STATE =
            ATTACHMENTS.register("enchant_state", () -> AttachmentType.builder(EnchantState::new).build());

    /** O dia do jogo em que a Fênix salvou o jogador pela última vez. Só o servidor usa. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> PHOENIX_DAY =
            ATTACHMENTS.register("phoenix_day", () -> AttachmentType.builder(() -> -1L).serialize(Codec.LONG).copyOnDeath().build());

    /** Itens com Alma Gêmea, entre a morte e o renascimento. Salvo, porque dá para sair do jogo na tela de morte. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<List<ItemStack>>> SOULBOUND =
            ATTACHMENTS.register("soulbound", () -> AttachmentType.<List<ItemStack>>builder(() -> List.of())
                    .serialize(ItemStack.CODEC.listOf())
                    .copyOnDeath()
                    .build());

    /** Fica nos chunks das cidades: onde há blocos colocados por jogadores. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<LongOpenHashSet>> PLAYER_BLOCKS =
            ATTACHMENTS.register("player_blocks", () -> AttachmentType.builder(() -> new LongOpenHashSet()).serialize(PlayerBlocks.CODEC).build());

    /** Quantas criaturas de cada tipo o jogador venceu. Salvo, mantido após a morte e enviado apenas ao próprio dono. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Bestiary>> BESTIARY =
            ATTACHMENTS.register("bestiary", () -> AttachmentType.builder(() -> Bestiary.NEW)
                    .serialize(Bestiary.CODEC)
                    .copyOnDeath()
                    .sync((holder, viewer) -> holder == viewer, Bestiary.STREAM_CODEC)
                    .build());

    /** As montarias domadas. Salvas com o jogador, mantidas após a morte e enviadas apenas ao próprio dono. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Stable>> STABLE =
            ATTACHMENTS.register("stable", () -> AttachmentType.builder(() -> Stable.EMPTY)
                    .serialize(Stable.CODEC)
                    .copyOnDeath()
                    .sync((holder, viewer) -> holder == viewer, Stable.STREAM_CODEC)
                    .build());

    private ModAttachments() {}

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }
}
