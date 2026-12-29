package dev.minesla.rpg.mount;

import dev.minesla.rpg.bestiary.Hunting;
import dev.minesla.rpg.dungeon.Arenas;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.kingdom.KingdomEvents;
import dev.minesla.rpg.registry.ModAttachments;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.jetbrains.annotations.Nullable;

/** O único lugar que muda o estábulo de um jogador e que chama ou guarda a criatura dele. Só no servidor. */
public final class Stables {
    private static final int REST_TICKS = 20 * 120;
    /** Entre um chamado e outro, para a tecla não piscar a montaria. */
    private static final int CALL_TICKS = 10;
    private static final double NEAR = 6;

    /** A criatura de cada jogador que está no mundo agora. */
    private static final Map<UUID, Mount> OUT = new HashMap<>();
    private static final Map<UUID, Long> LAST_CALL = new HashMap<>();

    private Stables() {}

    public static Stable get(Player player) {
        return player.getData(ModAttachments.STABLE);
    }

    private static void set(ServerPlayer player, Stable stable) {
        player.setData(ModAttachments.STABLE, stable);
    }

    static @Nullable Mount out(UUID owner) {
        Mount mount = OUT.get(owner);
        return mount == null || mount.isRemoved() ? null : mount;
    }

    /**
     * Uma criatura com dono que apareceu sem ser chamada: a que o jogo salvou junto com o cavaleiro.
     *
     * @return se ela é a única do dono e continua no estábulo dele
     */
    static boolean adopt(ServerPlayer owner, Mount mount) {
        Steed steed = mount.steed();
        Mount other = out(owner.getUUID());
        if (other == mount) {
            return true;
        }
        if (other != null || steed == null || get(owner).find(steed.id()) == null) {
            return false;
        }
        OUT.put(owner.getUUID(), mount);
        return true;
    }

    // Domar

    /** @return se coube no estábulo */
    static boolean tame(ServerPlayer player, Mount mount) {
        Stable stable = get(player);
        if (stable.isFull()) {
            player.displayClientMessage(Component.translatable("message.minesla.mount.full"), true);
            return false;
        }
        store(player);
        Steed steed = Steed.fresh(mount.kind());
        set(player, stable.with(steed).choosing(steed.id()));
        mount.become(player, steed);
        OUT.put(player.getUUID(), mount);
        // No Bestiário, domar vale o mesmo que vencer.
        Hunting.record(player, mount.getType());
        player.sendSystemMessage(Component.translatable("message.minesla.mount.tamed", steed.displayName(),
                Component.keybind("key.minesla.mount")));
        return true;
    }

    /** Uma já domada, para comandos e testes. */
    public static @Nullable Steed grant(ServerPlayer player, MountKind kind, int level) {
        Stable stable = get(player);
        if (stable.isFull()) {
            return null;
        }
        Steed steed = Steed.fresh(kind).withLevel(level);
        set(player, stable.with(steed).choosing(steed.id()));
        return steed;
    }

    // Chamar e guardar

    /** A tecla: guarda a montaria em que se está ou chama a escolhida, já montado. */
    public static void toggle(ServerPlayer player) {
        long now = player.level().getGameTime();
        if (now - LAST_CALL.getOrDefault(player.getUUID(), -1000L) < CALL_TICKS || !player.isAlive() || player.isSpectator() || player.isSleeping()) {
            return;
        }
        LAST_CALL.put(player.getUUID(), now);
        if (player.getVehicle() instanceof Mount mount && mount.isOwner(player)) {
            player.stopRiding();
            store(player);
        } else if (!player.isPassenger()) {
            call(player);
        }
    }

    /** @return se o jogador montou */
    public static boolean call(ServerPlayer player) {
        Steed steed = get(player).active();
        String refusal = steed == null ? "none" : isForbidden(player) ? "not_here" : null;
        if (refusal != null) {
            player.displayClientMessage(Component.translatable("message.minesla.mount." + refusal), true);
            return false;
        }
        long rest = steed.rest() - player.level().getGameTime();
        // Um relógio que voltou atrás, por exemplo por um comando, não prende a montaria.
        if (rest > 0 && rest <= REST_TICKS) {
            player.displayClientMessage(Component.translatable("message.minesla.mount.resting", steed.displayName(), Mth.positiveCeilDiv((int) rest, 20)), true);
            return false;
        }
        Mount mount = out(player.getUUID());
        if (mount == null || mount.level() != player.level() || mount.distanceTo(player) > NEAR || !steed.id().equals(mount.steed().id())) {
            store(player);
            mount = place(player, get(player).find(steed.id()));
            if (mount == null) {
                player.displayClientMessage(Component.translatable("message.minesla.mount.no_room"), true);
                return false;
            }
        }
        return player.startRiding(mount, true);
    }

    /** Dungeons, salas de boss e a arena final são feitas para quem está a pé. */
    private static boolean isForbidden(ServerPlayer player) {
        return Arenas.isProtected(player.level(), player.blockPosition()) && !KingdomEvents.isCity(player.level(), player.blockPosition());
    }

    private static @Nullable Mount place(ServerPlayer player, Steed steed) {
        ServerLevel level = player.serverLevel();
        Mount mount = ModEntities.MOUNTS.get(steed.kind()).get().create(level);
        for (double up = 0; up <= 1; up += 0.5) {
            for (int i = 0; i <= 8; i++) {
                double angle = i * Mth.HALF_PI / 2;
                Vec3 at = player.position().add(i == 0 ? 0 : Math.cos(angle), up + 0.01, i == 0 ? 0 : Math.sin(angle));
                mount.moveTo(at.x, at.y, at.z, player.getYRot(), 0);
                if (level.noCollision(mount) && level.noCollision(mount, mount.riderBox())) {
                    mount.become(player, steed);
                    OUT.put(player.getUUID(), mount);
                    level.addFreshEntity(mount);
                    puff(mount);
                    level.playSound(null, player.blockPosition(), steed.kind().voice, SoundSource.PLAYERS, 0.8F, steed.kind().pitch);
                    return mount;
                }
            }
        }
        return null;
    }

    /** Guarda o que a criatura ganhou, sem tirá-la do mundo. */
    static void save(ServerPlayer player, Mount mount) {
        Stable stable = get(player);
        Steed steed = mount.steed();
        Steed before = steed == null ? null : stable.find(steed.id());
        if (before != null) {
            // O nome só muda pela tela, que escreve direto no estábulo.
            Steed after = steed.withName(before.name()).withHealth(mount.getHealth() / mount.getMaxHealth());
            if (!after.equals(before)) {
                set(player, stable.with(after));
            }
        }
    }

    public static void store(ServerPlayer player) {
        Mount mount = out(player.getUUID());
        if (mount != null) {
            save(player, mount);
            puff(mount);
            mount.leave();
        }
        OUT.remove(player.getUUID());
    }

    /** A montaria nunca morre de vez: cai, some e volta depois de descansar. */
    static void faint(ServerPlayer player, Mount mount) {
        Steed steed = mount.steed();
        save(player, mount);
        Steed saved = get(player).find(steed.id());
        if (saved != null) {
            set(player, get(player).with(saved.resting(player.level().getGameTime() + REST_TICKS)));
            player.displayClientMessage(Component.translatable("message.minesla.mount.fainted", saved.displayName(), REST_TICKS / 20), true);
        }
        puff(mount);
        mount.level().playSound(null, mount.blockPosition(), mount.kind().pain, SoundSource.PLAYERS, 1, mount.kind().pitch * 0.7F);
        mount.leave();
        OUT.remove(player.getUUID());
    }

    private static void puff(Mount mount) {
        if (mount.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.POOF, mount.getX(), mount.getY(0.5), mount.getZ(), 24, mount.getBbWidth() * 0.4, 0.5, mount.getBbWidth() * 0.4, 0.03);
        }
    }

    // Tela do estábulo

    public static void choose(ServerPlayer player, UUID id) {
        if (get(player).find(id) == null) {
            return;
        }
        Mount mount = out(player.getUUID());
        if (mount != null && !mount.steed().id().equals(id)) {
            store(player);
        }
        set(player, get(player).choosing(id));
    }

    public static void rename(ServerPlayer player, UUID id, String name) {
        Steed steed = get(player).find(id);
        if (steed == null) {
            return;
        }
        String clean = StringUtil.filterText(name).strip();
        Steed renamed = steed.withName(clean.substring(0, Math.min(Steed.MAX_NAME, clean.length())));
        set(player, get(player).with(renamed));
        Mount mount = out(player.getUUID());
        if (mount != null && mount.steed().id().equals(id)) {
            mount.showName(renamed);
        }
    }

    public static void release(ServerPlayer player, UUID id) {
        Mount mount = out(player.getUUID());
        if (mount != null && mount.steed().id().equals(id)) {
            store(player);
        }
        set(player, get(player).without(id));
    }

    // Eventos

    /** Quem sai do jogo leva a montaria no estábulo, antes de o jogo salvar o jogador montado nela. */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (player.getVehicle() instanceof Mount) {
                player.stopRiding();
            }
            store(player);
            LAST_CALL.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (event.getSource().getEntity() instanceof ServerPlayer player && !(victim instanceof Player) && player.getVehicle() instanceof Mount mount
                && mount.isOwner(player)) {
            mount.gainXp(player, Mth.clamp((int) victim.getMaxHealth() / 3, 2, 250));
        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        OUT.clear();
        LAST_CALL.clear();
    }

    static void celebrate(ServerPlayer player, Mount mount, Steed before, Steed after) {
        int form = Steed.form(after.level());
        boolean evolved = form > Steed.form(before.level());
        Component name = get(player).find(after.id()) instanceof Steed saved ? saved.displayName() : after.displayName();
        player.displayClientMessage(evolved ? Component.translatable("message.minesla.mount.evolved", name, form)
                : Component.translatable("message.minesla.mount.level", name, after.level()), !evolved);
        ServerLevel level = player.serverLevel();
        level.sendParticles(evolved ? ParticleTypes.TOTEM_OF_UNDYING : ParticleTypes.HAPPY_VILLAGER, mount.getX(), mount.getY(0.6), mount.getZ(),
                evolved ? 80 : 14, 0.8, 0.7, 0.8, evolved ? 0.4 : 0.1);
        level.playSound(null, mount.blockPosition(), evolved ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.2F);
    }
}
