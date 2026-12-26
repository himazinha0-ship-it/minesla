package dev.minesla.rpg.dungeon.quest;

import dev.minesla.rpg.network.EscapePayload;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * A fuga: o jogador corre da sala do boss, depois pelo primeiro andar, e salta para fora enquanto a entrada cai. O servidor marca o tempo e troca o
 * jogador de lugar; o cliente corre, filma e derruba as pedras. Pular, sair do jogo ou morrer no meio também deixa o jogador salvo do lado de fora.
 */
public final class Escape {
    public enum Step {
        /** Ainda no controle do jogador: a sala treme e cai poeira. */
        SHAKE(QuestDungeons.SHAKE_TICKS),
        DARK(10), RUN(84),
        /** No escuro, do último andar ao primeiro. */
        TURN(14), CLIMB(48),
        /** No escuro, da escada à porta. */
        NIGHT(18), OUT(104), END(0);

        public final int ticks;

        Step(int ticks) {
            this.ticks = ticks;
        }
    }

    /** Tick da saída em que a entrada cai: logo depois de o jogador passar pela porta. */
    static final int FALL = 34;
    private static final int LONGEST_NIGHT = 200;

    private static final class Running {
        private final ServerPlayer player;
        private final QuestDungeon dungeon;
        private Step step = Step.DARK;
        private int age;

        private Running(ServerPlayer player, QuestDungeon dungeon) {
            this.player = player;
            this.dungeon = dungeon;
        }
    }

    private static final Map<UUID, Running> RUNNING = new HashMap<>();

    private Escape() {}

    public static void clear() {
        RUNNING.clear();
    }

    public static boolean isRunning(ServerPlayer player) {
        return RUNNING.containsKey(player.getUUID());
    }

    static boolean isRunning(QuestDungeon dungeon) {
        return RUNNING.values().stream().anyMatch(each -> each.dungeon == dungeon);
    }

    static void start(ServerPlayer player, QuestDungeon dungeon) {
        if (!isRunning(player)) {
            player.closeContainer();
            player.stopRiding();
            RUNNING.put(player.getUUID(), new Running(player, dungeon));
            send(player, Step.DARK, dungeon, player.position(), player.position());
        }
    }

    static void send(ServerPlayer player, Step step, QuestDungeon dungeon, Vec3 from, Vec3 to) {
        PacketDistributor.sendToPlayer(player, new EscapePayload(step, dungeon.theme(), from, to));
    }

    static void tick(ServerLevel level) {
        for (Iterator<Running> each = RUNNING.values().iterator(); each.hasNext(); ) {
            Running scene = each.next();
            if (scene.player.isRemoved() || !scene.player.isAlive()) {
                each.remove();
                continue;
            }
            scene.age++;
            step(level, scene);
            boolean waiting = (scene.step == Step.TURN || scene.step == Step.NIGHT) && scene.age < LONGEST_NIGHT && !ready(level, scene);
            if (scene.age < scene.step.ticks || waiting) {
                continue;
            }
            scene.step = Step.values()[scene.step.ordinal() + 1];
            scene.age = 0;
            switch (scene.step) {
                case RUN -> move(scene, scene.dungeon.arena().add(8, 0, 0), scene.dungeon.arena().add(-15.4, 0, 0));
                case TURN -> {
                    scene.dungeon.clearWay(level);
                    move(scene, scene.dungeon.corridor(), scene.dungeon.corridor());
                }
                case CLIMB -> move(scene, scene.dungeon.corridor(), scene.dungeon.corridor().add(-13, 0, 0));
                case NIGHT -> move(scene, scene.dungeon.door(), scene.dungeon.door());
                case OUT -> send(scene.player, Step.OUT, scene.dungeon, scene.dungeon.door(), scene.dungeon.exit());
                default -> {
                    each.remove();
                    finish(scene);
                }
            }
        }
    }

    private static void move(Running scene, Vec3 from, Vec3 to) {
        scene.player.teleportTo(scene.player.serverLevel(), from.x, from.y, from.z, 90, 0);
        send(scene.player, scene.step, scene.dungeon, from, to);
    }

    private static boolean ready(ServerLevel level, Running scene) {
        ChunkPos center = new ChunkPos(scene.dungeon.start());
        return ChunkPos.rangeClosed(center, 2).allMatch(at -> level.getChunkSource().getChunkNow(at.x, at.z) != null);
    }

    private static void step(ServerLevel level, Running scene) {
        ServerPlayer player = scene.player;
        if ((scene.step == Step.RUN || scene.step == Step.CLIMB) && scene.age % 9 == 1) {
            player.playNotifySound(SoundEvents.DEEPSLATE_BREAK, SoundSource.AMBIENT, 1.6F, 0.4F + level.random.nextFloat() * 0.3F);
            player.playNotifySound(SoundEvents.GENERIC_EXPLODE.value(), SoundSource.AMBIENT, 0.5F, 0.5F);
        }
        if (scene.step == Step.OUT && scene.age == FALL) {
            scene.dungeon.breakEntrance(level);
            Vec3 door = scene.dungeon.door();
            level.playSound(null, door.x, door.y, door.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.AMBIENT, 2.0F, 0.5F);
            level.playSound(null, door.x, door.y, door.z, SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.AMBIENT, 2.0F, 0.5F);
        }
    }

    private static void finish(Running scene) {
        ServerPlayer player = scene.player;
        Vec3 exit = scene.dungeon.exit();
        player.teleportTo(player.serverLevel(), exit.x, exit.y, exit.z, -90, 0);
        player.fallDistance = 0;
        send(player, Step.END, scene.dungeon, exit, exit);
        Spoils.open(player, Component.translatable("container.minesla.spoils", scene.dungeon.theme().displayName()));
    }

    public static void skip(ServerPlayer player) {
        Running scene = RUNNING.remove(player.getUUID());
        if (scene != null) {
            finish(scene);
        }
    }

    /** Isto roda antes de o jogador ser salvo: ele volta do lado de fora, e o saque já está guardado. */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Running scene = RUNNING.remove(event.getEntity().getUUID());
        if (scene != null) {
            event.getEntity().moveTo(scene.dungeon.exit().x, scene.dungeon.exit().y, scene.dungeon.exit().z, -90, 0);
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isRunning(player)) {
            event.setCanceled(true);
        }
    }
}
