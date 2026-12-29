package dev.minesla.rpg.bestiary;

import dev.minesla.rpg.boss.BossEntity;
import dev.minesla.rpg.finale.VoidDragon;
import dev.minesla.rpg.registry.ModAttachments;
import dev.minesla.rpg.stats.StatService;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Escreve o Bestiário conforme o jogador mata e aplica o que ele ensina. Só roda no servidor. */
public final class Hunting {
    /** Dano a mais no ponto fraco. Nos bosses é a metade. */
    public static final float WEAKNESS = 0.2F;
    public static final float BOSS_WEAKNESS = 0.1F;
    /** Dano e XP a mais contra uma criatura de página completa. */
    public static final float MASTERY = 0.1F;
    /** Quanto cada capítulo completo soma a todos os status, menos a Defesa. */
    public static final int CHAPTER_PERCENT = 1;
    private static final double BOSS_REACH = 48;

    private Hunting() {}

    /** Quem já jogava antes do Bestiário, ou antes de uma criatura entrar nele, recebe o que as estatísticas do jogo contaram. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Bestiary before = Bestiary.get(player);
            Bestiary bestiary = before;
            for (List<EntityType<?>> chapter : Bestiary.pages().values()) {
                for (EntityType<?> type : chapter) {
                    int counted = player.getStats().getValue(Stats.ENTITY_KILLED.get(type));
                    if (counted > bestiary.kills(type)) {
                        bestiary = bestiary.with(type, counted);
                    }
                }
            }
            if (bestiary != before) {
                player.setData(ModAttachments.BESTIARY, bestiary);
                StatService.applyModifiers(player);
            }
        }
    }

    /** Por último, porque outros podem cancelar a morte. Um boss conta para todos os que estão na luta, seja quem for que deu o último golpe. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) {
            return;
        }
        if (victim instanceof BossEntity || victim instanceof VoidDragon) {
            if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                return;
            }
            double reach = BOSS_REACH + victim.getBbWidth();
            for (Player each : List.copyOf(victim.level().players())) {
                if (each instanceof ServerPlayer player && player.isAlive() && !player.isSpectator() && player.distanceToSqr(victim) < reach * reach) {
                    record(player, victim.getType());
                }
            }
        } else if (event.getSource().getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer)) {
            record(player, victim.getType());
        }
    }

    /** Conta um abate. Não faz nada com criaturas que não estão no livro. */
    public static void record(ServerPlayer player, EntityType<?> type) {
        set(player, type, Bestiary.get(player).kills(type) + 1);
    }

    /** Escreve a página até o fim, sem matar ninguém. */
    public static void complete(ServerPlayer player) {
        Bestiary bestiary = Bestiary.get(player);
        for (List<EntityType<?>> chapter : Bestiary.pages().values()) {
            for (EntityType<?> type : chapter) {
                bestiary = bestiary.with(type, Math.max(bestiary.kills(type), Creature.of(type).kills()));
            }
        }
        player.setData(ModAttachments.BESTIARY, bestiary);
        StatService.applyModifiers(player);
    }

    private static void set(ServerPlayer player, EntityType<?> type, int kills) {
        Creature creature = Creature.of(type);
        if (creature == null) {
            return;
        }
        Bestiary before = Bestiary.get(player);
        Bestiary after = before.with(type, kills);
        player.setData(ModAttachments.BESTIARY, after);
        Creature.Stage stage = after.stage(type);
        if (stage == before.stage(type)) {
            return;
        }
        if (stage != Creature.Stage.COMPLETE) {
            player.displayClientMessage(Component.translatable("message.minesla.bestiary." + stage.name().toLowerCase(Locale.ROOT),
                    type.getDescription()).withStyle(ChatFormatting.GOLD), true);
            player.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8F, 1);
            return;
        }
        MutableComponent done = Component.translatable("message.minesla.bestiary.complete", type.getDescription(), percent(MASTERY));
        player.sendSystemMessage(done.withStyle(ChatFormatting.GOLD));
        if (after.chapters() > before.chapters()) {
            StatService.applyModifiers(player);
            player.sendSystemMessage(Component.translatable("message.minesla.bestiary.chapter", creature.chapter().displayName(), CHAPTER_PERCENT)
                    .withStyle(ChatFormatting.GREEN));
            player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7F, 1);
        } else {
            player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.4F);
        }
    }

    public static int percent(float share) {
        return Math.round(share * 100);
    }

    public static float weakness(EntityType<?> type) {
        return type.is(Tags.EntityTypes.BOSSES) ? BOSS_WEAKNESS : WEAKNESS;
    }

    /** Quanto o ponto fraco e a página completa multiplicam um acerto. A fraqueza vale mesmo antes de ser descoberta. */
    public static float damage(ServerPlayer player, LivingEntity target, DamageSource source) {
        Creature creature = Creature.of(target.getType());
        if (creature == null) {
            return 1;
        }
        float extra = Bestiary.get(player).isComplete(target.getType()) ? MASTERY : 0;
        if (creature.weaknesses().stream().anyMatch(weakness -> weakness.matches(source))) {
            extra += weakness(target.getType());
            player.serverLevel().sendParticles(ParticleTypes.ENCHANTED_HIT, target.getX(), target.getY(0.6), target.getZ(),
                    8, target.getBbWidth() * 0.3, target.getBbHeight() * 0.2, target.getBbWidth() * 0.3, 0.3);
        }
        return 1 + extra;
    }

    public static float xp(ServerPlayer player, LivingEntity victim) {
        return Bestiary.get(player).isComplete(victim.getType()) ? 1 + MASTERY : 1;
    }
}
