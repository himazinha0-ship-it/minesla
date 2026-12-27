package dev.minesla.rpg.kingdom.border;

import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.kingdom.border.Soldier.Duty;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Outpost;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import org.jetbrains.annotations.Nullable;

/** Uma batalha no pátio de um posto, com até oito soldados de cada lado; os outros entram pelos portões conforme os da frente caem. */
public final class Battle {
    static final int ACTIVE = 8;
    private static final int RESERVES = 16;
    private static final int WATCH = 96;
    /** Depois disso, vence quem tiver mais gente de pé. */
    private static final int LONGEST = 20 * 60 * 7;
    private static final int ABANDONED = 200;

    private static final class Army {
        private final Country country;
        private final boolean north;
        private final List<Soldier> active = new ArrayList<>();
        private int reserves;
        private int sent;

        private Army(Country country, boolean north, int reserves) {
            this.country = country;
            this.north = north;
            this.reserves = reserves;
        }

        private int left() {
            return active.size() + reserves;
        }
    }

    private final ServerLevel level;
    private final Outpost post;
    private final int strength;
    private final Army first;
    private final Army second;
    private final ServerBossEvent bar;
    private int age;
    private int alone;

    Battle(ServerLevel level, War war, Outpost post, int strength) {
        this.level = level;
        this.post = post;
        this.strength = strength;
        // Cada missão de guerra cumprida vale mais um soldado.
        first = new Army(war.first(), true, ACTIVE + RESERVES + Math.min(8, war.support.getOrDefault(war.first(), 0)));
        second = new Army(war.second(), false, ACTIVE + RESERVES + Math.min(8, war.support.getOrDefault(war.second(), 0)));
        bar = new ServerBossEvent(title(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
        level.playSound(null, post.at(0, 2, 0), SoundEvents.RAID_HORN.value(), SoundSource.NEUTRAL, 64, 0.9F);
        for (int i = 0; i < ACTIVE; i++) {
            send(first);
            send(second);
        }
    }

    Outpost post() {
        return post;
    }

    public int left(Country country) {
        return (country == first.country ? first : second).left();
    }

    public int active() {
        return first.active.size() + second.active.size();
    }

    private Component title() {
        return Component.translatable("border.minesla.battle", first.country.displayName(), first.left(), second.left(), second.country.displayName());
    }

    /** O próximo soldado entra pelo portão do seu país. O último de cada lado é o comandante. */
    private void send(Army army) {
        int row = army.sent % 4;
        int line = army.active.size() / 4;
        boolean start = age == 0;
        int across = row * 2 - 3;
        int deep = start ? 17 + line * 3 : 25;
        across = start ? across : Math.clamp(across, -2, 2);
        BlockPos at = army.north ? post.at(across, 1, -deep) : post.at(deep, 1, across);
        Soldier soldier = ModEntities.SOLDIER.get().create(level);
        soldier.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, post.turn().rotate(army.north ? net.minecraft.core.Direction.SOUTH : net.minecraft.core.Direction.WEST).toYRot(), 0);
        boolean leader = army.reserves == 1;
        soldier.become(army.country, Duty.WARRIOR, post.index(), leader ? strength * 3 / 2 : strength, army.sent);
        if (leader) {
            soldier.setSkin(army.country.id() + "_noble_0");
            soldier.setCustomName(Component.translatable("border.minesla.duty.commander", army.country.displayName()));
            soldier.setCustomNameVisible(true);
        }
        BlockPos center = army.north ? post.at(across, 1, -5) : post.at(5, 1, across);
        soldier.stationAt(center.getBottomCenter());
        level.addFreshEntity(soldier);
        army.active.add(soldier);
        army.reserves--;
        army.sent++;
    }

    /** @return o vencedor, ou {@code null} enquanto a batalha continua */
    @Nullable Country tick() {
        age++;
        if (age % 10 != 0) {
            return null;
        }
        for (Army army : new Army[] {first, second}) {
            army.active.removeIf(soldier -> !soldier.isAlive() || soldier.isRemoved());
            if (army.active.size() < ACTIVE && army.reserves > 0) {
                send(army);
            }
        }
        Set<ServerPlayer> watching = level.players().stream().filter(player -> Convoys.flat(player, post.x(), post.z()) < WATCH).collect(Collectors.toSet());
        for (ServerPlayer player : List.copyOf(bar.getPlayers())) {
            if (!watching.contains(player)) {
                bar.removePlayer(player);
            }
        }
        watching.forEach(bar::addPlayer);
        bar.setName(title());
        bar.setProgress(first.left() + second.left() == 0 ? 0.5F : (float) first.left() / (first.left() + second.left()));
        alone = watching.isEmpty() ? alone + 10 : 0;
        if (second.left() == 0) {
            return first.country;
        }
        if (first.left() == 0) {
            return second.country;
        }
        if (age > LONGEST) {
            return first.left() >= second.left() ? first.country : second.country;
        }
        if (alone > ABANDONED) {
            // Ninguém mais está vendo: quem tem mais gente provavelmente vence.
            return level.random.nextInt(first.left() + second.left()) < first.left() ? first.country : second.country;
        }
        return null;
    }

    void close() {
        bar.removeAllPlayers();
        first.active.forEach(Soldier::discard);
        second.active.forEach(Soldier::discard);
    }
}
