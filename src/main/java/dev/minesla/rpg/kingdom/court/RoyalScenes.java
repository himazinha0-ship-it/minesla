package dev.minesla.rpg.kingdom.court;

import dev.minesla.rpg.kingdom.trade.Bank;
import dev.minesla.rpg.kingdom.people.Citizen;
import dev.minesla.rpg.kingdom.people.Gesture;
import dev.minesla.rpg.network.ScenePayload;
import dev.minesla.rpg.network.SpeechPayload;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * As cenas diante do trono. O servidor move o rei ou a rainha e guarda o tempo; o cliente filma e anima o próprio jogador. O
 * presente do fim é entregue quando a cena termina, de qualquer jeito: até pulando ou saindo do jogo no meio.
 */
public final class RoyalScenes {
    public enum Kind {
        /** O jogador entrega algo, e o rei pega, olha e reage. */
        GIFT(84),
        /** A mesma entrega, e no fim o rei dá o presente do reino. */
        REWARD(130),
        /** O jogador se ajoelha, e a espada toca os dois ombros. */
        KNIGHT(176),
        END(0);

        public final int ticks;

        Kind(int ticks) {
            this.ticks = ticks;
        }
    }

    private static final class Running {
        private final ServerPlayer player;
        private final Citizen ruler;
        private final Kind kind;
        private final ItemStack given;
        private final ItemStack prize;
        private final Component words;
        private int age;

        private Running(ServerPlayer player, Citizen ruler, Kind kind, ItemStack given, ItemStack prize, Component words) {
            this.player = player;
            this.ruler = ruler;
            this.kind = kind;
            this.given = given;
            this.prize = prize;
            this.words = words;
        }
    }

    private static final Map<UUID, Running> RUNNING = new HashMap<>();

    private RoyalScenes() {}

    public static void clear() {
        RUNNING.clear();
    }

    public static boolean isWatching(ServerPlayer player) {
        return RUNNING.containsKey(player.getUUID());
    }

    /**
     * @param given o que o jogador entrega; a espada, na cerimônia
     * @param prize o que o rei dá no fim, ou vazio
     * @param words o que ele diz no meio da cena
     */
    static void start(ServerPlayer player, Citizen ruler, Kind kind, ItemStack given, ItemStack prize, Component words) {
        if (isWatching(player)) {
            return;
        }
        Vec3 host = ruler.position();
        Vec3 way = Vec3.directionFromRotation(0, ruler.getYRot());
        Vec3 spot = host.add(way.scale(2.3));
        // Ajoelhado ou não, o jogador fica no chão da sala, um degrau abaixo do rei.
        spot = new Vec3(spot.x, floor(player.serverLevel(), spot), spot.z);
        player.stopRiding();
        player.teleportTo(player.serverLevel(), spot.x, spot.y, spot.z, Mth.wrapDegrees(ruler.getYRot() + 180), 0);
        RUNNING.put(player.getUUID(), new Running(player, ruler, kind, given.copyWithCount(1), prize.copy(), words));
        PacketDistributor.sendToPlayer(player, new ScenePayload(kind, spot, host));
    }

    private static double floor(ServerLevel level, Vec3 spot) {
        var pos = net.minecraft.core.BlockPos.containing(spot.x, spot.y + 0.5, spot.z);
        for (int i = 0; i < 4; i++, pos = pos.below()) {
            double top = level.getBlockState(pos).getCollisionShape(level, pos).max(net.minecraft.core.Direction.Axis.Y);
            if (top > 0) {
                return pos.getY() + top;
            }
        }
        return spot.y;
    }

    public static void tick() {
        for (Iterator<Running> each = RUNNING.values().iterator(); each.hasNext(); ) {
            Running scene = each.next();
            if (scene.player.isRemoved() || !scene.player.isAlive() || scene.ruler.isRemoved() || scene.age >= scene.kind.ticks) {
                each.remove();
                finish(scene);
                continue;
            }
            step(scene.player.serverLevel(), scene, scene.age++);
        }
    }

    private static void step(ServerLevel level, Running scene, int age) {
        Citizen ruler = scene.ruler;
        ruler.getLookControl().setLookAt(scene.player);
        if (scene.kind == Kind.KNIGHT) {
            switch (age) {
                case 24 -> {
                    ruler.setItemInHand(InteractionHand.MAIN_HAND, scene.given);
                    sound(level, ruler, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 1);
                }
                case 34 -> ruler.setGesture(Gesture.RAISE);
                case 62 -> ruler.setGesture(Gesture.SHOULDER_RIGHT);
                case 70, 104 -> {
                    sound(level, ruler, SoundEvents.TRIDENT_HIT, 1.3F);
                    level.sendParticles(ParticleTypes.END_ROD, scene.player.getX(), scene.player.getY() + 1.2, scene.player.getZ(), 10, 0.3, 0.2, 0.3, 0.04);
                }
                case 84 -> ruler.setGesture(Gesture.RAISE);
                case 96 -> ruler.setGesture(Gesture.SHOULDER_LEFT);
                case 118 -> {
                    ruler.setGesture(Gesture.CHEER);
                    SpeechPayload.say(ruler, scene.words);
                }
                case 136 -> {
                    sound(level, ruler, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1);
                    level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, scene.player.getX(), scene.player.getY() + 1, scene.player.getZ(), 70, 0.5, 0.9, 0.5, 0.3);
                }
                default -> { }
            }
            return;
        }
        switch (age) {
            case 6 -> ruler.setGesture(Gesture.REACH);
            case 18 -> {
                ruler.setItemInHand(InteractionHand.MAIN_HAND, scene.given);
                sound(level, ruler, SoundEvents.ITEM_PICKUP, 0.8F);
            }
            case 26 -> ruler.setGesture(Gesture.ADMIRE);
            case 38 -> SpeechPayload.say(ruler, scene.words);
            case 66 -> ruler.setGesture(scene.kind == Kind.REWARD ? Gesture.RAISE : Gesture.BOW);
            case 74 -> {
                if (scene.kind == Kind.REWARD) {
                    ruler.setItemInHand(InteractionHand.MAIN_HAND, scene.prize);
                    sound(level, ruler, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 1);
                    level.sendParticles(ParticleTypes.END_ROD, ruler.getX(), ruler.getY() + 2.4, ruler.getZ(), 30, 0.3, 0.4, 0.3, 0.06);
                }
            }
            case 96 -> ruler.setGesture(Gesture.REACH);
            case 110 -> {
                ruler.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                sound(level, ruler, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1);
            }
            default -> { }
        }
    }

    private static void sound(ServerLevel level, Citizen ruler, SoundEvent sound, float pitch) {
        level.playSound(null, ruler.blockPosition(), sound, SoundSource.NEUTRAL, 0.8F, pitch);
    }

    private static void finish(Running scene) {
        if (!scene.prize.isEmpty()) {
            Bank.give(scene.player, scene.prize.getItem(), 1);
        }
        scene.ruler.setGesture(Gesture.NONE);
        scene.ruler.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        if (!scene.player.isRemoved()) {
            PacketDistributor.sendToPlayer(scene.player, new ScenePayload(Kind.END, Vec3.ZERO, Vec3.ZERO));
        }
    }

    public static void skip(ServerPlayer player) {
        Running scene = RUNNING.remove(player.getUUID());
        if (scene != null) {
            finish(scene);
        }
    }

    /** Quem sai no meio da cena leva o presente: isto roda antes de o jogador ser salvo. */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            skip(player);
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isWatching(player)) {
            event.setCanceled(true);
        }
    }
}
