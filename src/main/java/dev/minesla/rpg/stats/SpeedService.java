package dev.minesla.rpg.stats;

import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.registry.ModAttachments;
import java.util.Locale;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Limita a velocidade de andar que a Destreza dá. A Destreza soma o bônus como qualquer atributo; aqui um modificador
 * negativo segura o total no menor destes limites: o geral, o escolhido na tecla, o de luta com boss e o do terreno.
 */
public final class SpeedService {
    /** Máximo de tudo somado, em vezes a velocidade normal: Destreza, armadura, poções e o que mais vier. */
    public static final float MAX = 4;
    private static final double BOSS_MAX = 2;
    private static final double BOSS_RANGE = 48;
    private static final int BOSS_CHECK_TICKS = 10;

    /** Com menos terreno pronto do que isto à frente, a velocidade cai até a normal. */
    private static final double NEAR = 16;
    /** Com isto, a velocidade é a inteira: uns 2 segundos de corrida em 4x. */
    private static final double FAR = 48;
    private static final double SLOW_PER_TICK = 0.25;
    private static final double RECOVER_PER_TICK = 0.05;

    /** A partir desta velocidade, um degrau de 1 bloco não para mais a corrida. */
    private static final double STEP_FROM = 1.5;
    private static final double STEP_BONUS = 0.5;

    /** Um valor de {@code MOVEMENT_SPEED} em blocos por segundo, correndo. */
    private static final double RUNNING = 43.2 * 1.3;

    private static final ResourceLocation LIMIT_ID = Minesla.id("speed_limit");
    private static final ResourceLocation STEP_ID = Minesla.id("speed_step");
    private static final ResourceLocation SPRINT_ID = ResourceLocation.withDefaultNamespace("sprinting");

    private SpeedService() {}

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.isAlive()) {
            update(player);
        }
    }

    private static void update(ServerPlayer player) {
        SpeedState state = player.getData(ModAttachments.SPEED_STATE);
        if (player.tickCount % BOSS_CHECK_TICKS == 0) {
            state.nearBoss = !player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(BOSS_RANGE),
                    entity -> entity.isAlive() && entity.getType().is(Tags.EntityTypes.BOSSES)).isEmpty();
        }
        double ready = terrainLimit(readyBlocks(player, heading(player, state)), lookAhead(player));
        state.terrainLimit = Mth.clamp(ready, state.terrainLimit - SLOW_PER_TICK, state.terrainLimit + RECOVER_PER_TICK);
        limit(player, state);
    }

    private static void limit(ServerPlayer player, SpeedState state) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null || speed.getBaseValue() <= 0) {
            return;
        }
        double current = amount(speed, LIMIT_ID);
        // Correr continua valendo por cima: o limite compara andando com andando.
        double total = speed.getValue() / (1 + current) / (1 + amount(speed, SPRINT_ID)) / speed.getBaseValue();
        double others = total / (1 + dexterity(speed));
        SpeedSetting setting = player.getData(ModAttachments.SPEED_SETTING);
        // A tecla e o terreno só seguram a Destreza; poção e armadura continuam funcionando.
        double allowed = Math.max(others, setting.on() ? Math.min(setting.limit(), state.terrainLimit) : 0);
        allowed = Math.min(allowed, MAX);
        if (state.nearBoss) {
            allowed = Math.min(allowed, BOSS_MAX);
        }
        double wanted = total > allowed ? allowed / total - 1 : 0;
        // Uma folga evita mandar um pacote por tick só por arredondamento.
        if (wanted == 0 && current != 0) {
            speed.removeModifier(LIMIT_ID);
        } else if (Math.abs(wanted - current) > 1.0E-4) {
            speed.addOrUpdateTransientModifier(new AttributeModifier(LIMIT_ID, wanted, Operation.ADD_MULTIPLIED_TOTAL));
        }
        AttributeInstance step = player.getAttribute(Attributes.STEP_HEIGHT);
        boolean climbs = Math.min(total, allowed) >= STEP_FROM && dexterity(speed) > 0 && setting.on();
        if (step != null && climbs != step.hasModifier(STEP_ID)) {
            if (climbs) {
                step.addTransientModifier(new AttributeModifier(STEP_ID, STEP_BONUS, Operation.ADD_VALUE));
            } else {
                step.removeModifier(STEP_ID);
            }
        }
    }

    /** O que a Destreza, o rank e o título somam juntos. */
    private static double dexterity(AttributeInstance speed) {
        return (1 + amount(speed, Stat.DEXTERITY.modifierId())) * (1 + amount(speed, Stat.DEXTERITY.honorId())) - 1;
    }

    private static double amount(AttributeInstance speed, ResourceLocation id) {
        AttributeModifier modifier = speed.getModifier(id);
        return modifier == null ? 0 : modifier.amount();
    }

    /** Quantas vezes a Destreza, já limitada, multiplica a velocidade agora. O cliente usa para não esticar a visão. */
    public static double extra(Player player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        return speed == null ? 1 : (1 + dexterity(speed)) * (1 + amount(speed, LIMIT_ID));
    }

    /** Blocos por segundo que o jogador faz correndo a pé, com todos os limites daqui. */
    public static double running(ServerPlayer player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        return speed.getValue() / (1 + amount(speed, SPRINT_ID)) * RUNNING;
    }

    public static boolean isNearBoss(ServerPlayer player) {
        return player.getData(ModAttachments.SPEED_STATE).nearBoss;
    }

    /** De 0, na borda do mundo pronto, a 1. As montarias também esperam o terreno. */
    public static double landReady(ServerPlayer player) {
        return (player.getData(ModAttachments.SPEED_STATE).terrainLimit - 1) / (MAX - 1);
    }

    // Terreno

    /** Para onde o jogador vai ou, se estiver parado, para onde ele olha. */
    private static Vec3 heading(ServerPlayer player, SpeedState state) {
        Vec3 now = player.position();
        Vec3 moved = state.lastPosition == null ? Vec3.ZERO : now.subtract(state.lastPosition).multiply(1, 0, 1);
        state.lastPosition = now;
        return moved.lengthSqr() > 1.0E-4 ? moved.normalize() : Vec3.directionFromRotation(0, player.getYRot());
    }

    /** Com pouca distância de visão, o jogo nunca prepara 48 blocos, então o alvo encolhe junto. */
    private static double lookAhead(ServerPlayer player) {
        int view = Math.min(player.requestedViewDistance(), player.server.getPlayerList().getViewDistance());
        return Mth.clamp((view - 1) * 16.0, NEAR + 1, FAR);
    }

    /** Blocos à frente cujo terreno já existe e já foi enviado ao jogador. */
    private static double readyBlocks(ServerPlayer player, Vec3 heading) {
        ServerLevel level = player.serverLevel();
        for (int distance = 0; distance <= FAR; distance += 8) {
            int x = SectionPos.blockToSectionCoord(player.getX() + heading.x * distance);
            int z = SectionPos.blockToSectionCoord(player.getZ() + heading.z * distance);
            if (level.getChunkSource().getChunkNow(x, z) == null || player.connection.chunkSender.isPending(ChunkPos.asLong(x, z))) {
                return distance - 8;
            }
        }
        return FAR;
    }

    /** @return de 1 (borda do mundo pronto) a {@link #MAX} */
    public static double terrainLimit(double readyBlocks, double lookAhead) {
        return 1 + (MAX - 1) * Mth.clamp((readyBlocks - NEAR) / (lookAhead - NEAR), 0, 1);
    }

    // Tecla

    /** @param steps 0 liga ou desliga; outro valor muda o limite */
    public static void change(ServerPlayer player, int steps) {
        SpeedSetting before = player.getData(ModAttachments.SPEED_SETTING);
        SpeedSetting after = steps == 0 ? before.toggled() : before.adjusted(steps);
        player.setData(ModAttachments.SPEED_SETTING, after);
        limit(player, player.getData(ModAttachments.SPEED_STATE));
        String limit = String.format(Locale.ROOT, "%.2f", after.limit()).replaceAll("\\.?0+$", "");
        player.displayClientMessage(dexterity(player.getAttribute(Attributes.MOVEMENT_SPEED)) == 0
                ? Component.translatable("message.minesla.speed.none") : after.on()
                ? Component.translatable("message.minesla.speed.on", limit) : Component.translatable("message.minesla.speed.off"), true);
    }
}
