package dev.minesla.rpg.kingdom.adventure;

import dev.minesla.rpg.boss.BossEntity;
import dev.minesla.rpg.dungeon.Arenas;
import dev.minesla.rpg.dungeon.DungeonStructure;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.kingdom.Journey;
import dev.minesla.rpg.kingdom.fame.Fame;
import dev.minesla.rpg.kingdom.fame.Reputation;
import dev.minesla.rpg.kingdom.world.KingdomMap;
import dev.minesla.rpg.stats.StatService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.ChunkPos;

/** Quem é muito procurado vira alvo. No máximo um grupo por dia, com aviso, e nunca dentro de uma dungeon ou no meio de um boss. */
final class BountyHunters {
    static final int WANTED = -100;
    private static final int WARNING_TICKS = 260;
    private static final int GIVE_UP = 100;
    private static final String COUNT = "hunters";

    private static final class Party {
        private final int warned;
        private final List<Villain> hunters = new ArrayList<>();

        private Party(int warned) {
            this.warned = warned;
        }
    }

    private static final Map<UUID, Party> PARTIES = new HashMap<>();

    private BountyHunters() {}

    static void clear() {
        PARTIES.clear();
    }

    static void tick(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            Party party = PARTIES.get(player.getUUID());
            if (party == null) {
                if (level.getGameTime() % 600 < 20 && player.getRandom().nextInt(4) == 0 && isTarget(player)) {
                    warn(player);
                }
            } else if (party.hunters.isEmpty()) {
                if (player.tickCount - party.warned > WARNING_TICKS) {
                    if (isSafe(player)) {
                        PARTIES.remove(player.getUUID());
                    } else {
                        arrive(player, party);
                    }
                }
            } else {
                party.hunters.removeIf(hunter -> {
                    if (!player.isAlive() || hunter.distanceTo(player) > GIVE_UP) {
                        hunter.discard();
                    }
                    return hunter.isRemoved();
                });
                if (party.hunters.isEmpty()) {
                    PARTIES.remove(player.getUUID());
                }
            }
        }
        PARTIES.entrySet().removeIf(entry -> {
            boolean gone = level.getPlayerByUUID(entry.getKey()) == null;
            if (gone) {
                entry.getValue().hunters.forEach(Villain::discard);
            }
            return gone;
        });
    }

    /** A pior reputação do jogador, em qualquer reino. */
    static int worst(ServerPlayer player) {
        Fame fame = Reputation.of(player);
        return fame.reputation().values().stream().mapToInt(Integer::intValue).min().orElse(0);
    }

    private static boolean isTarget(ServerPlayer player) {
        return worst(player) <= WANTED && !player.isCreative() && !player.isSpectator() && player.isAlive() && !isSafe(player)
                && player.serverLevel().getDifficulty() != Difficulty.PEACEFUL
                && Journey.get(player).count(COUNT, Journey.today(player)) == 0;
    }

    private static boolean isSafe(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos at = player.blockPosition();
        return Arenas.isProtected(level, at) || !level.canSeeSky(at.above())
                || KingdomMap.sites(level).stream().anyMatch(site -> site.distance(at.getX(), at.getZ()) < 40)
                || !level.structureManager().startsForStructure(new ChunkPos(at), structure -> structure instanceof DungeonStructure).isEmpty()
                || !level.getEntitiesOfClass(BossEntity.class, player.getBoundingBox().inflate(64)).isEmpty();
    }

    static void warn(ServerPlayer player) {
        PARTIES.put(player.getUUID(), new Party(player.tickCount));
        Journey.change(player, before -> before.counted(COUNT, 1, Journey.today(player)));
        player.sendSystemMessage(Component.translatable("message.minesla.hunters_near").withStyle(ChatFormatting.RED));
        player.playNotifySound(SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 40, 0.8F);
    }

    private static void arrive(ServerPlayer player, Party party) {
        ServerLevel level = player.serverLevel();
        int count = Math.clamp(-worst(player) / 100, 1, 3);
        int strength = Math.max(10, StatService.get(player).level());
        double from = player.getRandom().nextDouble() * Mth.TWO_PI;
        // Procura em volta até achar chão firme para todos.
        for (int step = 0; step < 30 && party.hunters.size() < count; step++) {
            BlockPos at = Adventures.ground(level, player.getX() + Math.cos(from + step * 0.2) * 26, player.getZ() + Math.sin(from + step * 0.2) * 26);
            if (Math.abs(at.getY() - player.getY()) > 16 || !level.isPositionEntityTicking(at) || !level.getFluidState(at.below()).isEmpty()) {
                continue;
            }
            Villain hunter = ModEntities.VILLAIN.get().create(level);
            hunter.moveTo(at.getBottomCenter());
            hunter.hunt(player, strength, party.hunters.size());
            level.addFreshEntity(hunter);
            party.hunters.add(hunter);
        }
        if (party.hunters.isEmpty()) {
            PARTIES.remove(player.getUUID());
        }
    }

    static List<Villain> after(ServerPlayer player) {
        Party party = PARTIES.get(player.getUUID());
        return party == null ? List.of() : List.copyOf(party.hunters);
    }
}
