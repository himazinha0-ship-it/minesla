package dev.minesla.rpg.kingdom.border;

import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.kingdom.adventure.Adventures;
import dev.minesla.rpg.kingdom.border.Soldier.Duty;
import dev.minesla.rpg.kingdom.guild.QuestScenes;
import dev.minesla.rpg.kingdom.people.Bandit;
import dev.minesla.rpg.kingdom.wild.WildKind;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Route;
import dev.minesla.rpg.network.SpeechPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Uma caravana perto de alguém: a carroça, o bicho que a puxa, o mercador, os guardas e, às vezes, quem quer roubá-la. */
final class Convoy {
    private static final int BANDITS = 5;
    /** Tempo que os bandidos levam para esvaziar uma carroça sem defesa. */
    private static final int LOOTING_TICKS = 500;
    private static final int LISTENING_TICKS = 160;

    final Caravan caravan;
    private final ServerLevel level;
    private final Route route;
    private final Wagon wagon;
    private final Mob beast;
    private final Soldier merchant;
    private final List<Soldier> guards = new ArrayList<>();
    private final List<Mob> bandits = new ArrayList<>();
    private double height;
    private int undefended;
    private int listening;
    private int age;
    /** Em que ponto da estrada os bandidos esperam quem prometeu escolta, ou -1. */
    private double trap = -1;
    /** O jogador que atacou a caravana, ou {@code null}. */
    private @Nullable UUID robber;

    Convoy(ServerLevel level, Caravan caravan, Route route, int strength) {
        this.level = level;
        this.caravan = caravan;
        this.route = route;
        Vec3 at = point(0);
        height = at.y;
        wagon = ModEntities.WAGON.get().create(level);
        wagon.setCountry(caravan.home());
        wagon.moveTo(at.x, at.y, at.z, yaw(), 0);
        level.addFreshEntity(wagon);
        beast = ModEntities.wild(beast(caravan.home())).create(level);
        beast.setNoAi(true);
        beast.setInvulnerable(true);
        beast.setPersistenceRequired();
        QuestScenes.passing(beast);
        level.addFreshEntity(beast);
        merchant = soldier(Duty.MERCHANT, at, strength, caravan.index());
        merchant.startRiding(wagon, true);
        for (int i = 0; i < caravan.guards; i++) {
            guards.add(soldier(Duty.ESCORT, place(i), strength, i));
        }
        drive();
    }

    static WildKind beast(Country country) {
        return switch (country) {
            case NEVARIA -> WildKind.MUSK_OX;
            case TROVALIA -> WildKind.SHOCK_RAM;
            case SOLARIA -> WildKind.PACK_CAMEL;
            default -> WildKind.GIANT_SNAIL;
        };
    }

    private Soldier soldier(Duty duty, Vec3 at, int strength, int number) {
        Soldier soldier = ModEntities.SOLDIER.get().create(level);
        soldier.moveTo(at.x, at.y, at.z, yaw(), 0);
        soldier.become(caravan.home(), duty, caravan.index(), strength, number);
        level.addFreshEntity(soldier);
        return soldier;
    }

    Vec3 position() {
        return wagon.position();
    }

    Soldier merchant() {
        return merchant;
    }

    boolean isFighting() {
        return !bandits.isEmpty();
    }

    boolean isRobbedBy(ServerPlayer player) {
        return player.getUUID().equals(robber);
    }

    boolean isDefended() {
        return !guards.isEmpty();
    }

    /** Para um pouco enquanto conversa. */
    void listen() {
        listening = LISTENING_TICKS;
    }

    void rob(ServerPlayer player) {
        robber = player.getUUID();
        guards.forEach(guard -> guard.resent(player));
    }

    /** Arma a emboscada para quem prometeu escolta, um pouco adiante e fora do forte. */
    void expectTrouble() {
        if (trap < 0) {
            double way = caravan.outward ? 1 : -1;
            trap = caravan.along + way * (90 + level.random.nextInt(140));
            for (int i = 0; i < 20 && route.isInside(trap); i++) {
                trap += way * 8;
            }
            trap = Math.clamp(trap, 30, route.length() - 30);
        }
    }

    private double way() {
        return caravan.outward ? 1 : -1;
    }

    /** Um ponto do caminho a tantos blocos à frente da carroça, no chão. */
    private Vec3 point(double ahead) {
        double along = caravan.along + way() * ahead;
        Vec2 at = route.at(along);
        double y = route.isInside(along) ? route.post().y() + 1 : Adventures.ground(level, at.x, at.y).getY();
        return new Vec3(at.x, y, at.y);
    }

    private float yaw() {
        Vec3 way = point(4).subtract(point(-2));
        return (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
    }

    private Vec3 place(int guard) {
        Vec3 ahead = Vec3.directionFromRotation(0, yaw());
        Vec3 side = ahead.yRot(Mth.HALF_PI);
        Vec3 base = point(guard == 2 ? -5 : 1.5);
        return guard == 2 ? base : base.add(side.scale(guard == 0 ? 2.7 : -2.7));
    }

    /** @return {@code false} quando ela deve voltar a ser só uma conta */
    boolean tick(CaravanLife life) {
        age++;
        if (wagon.isRemoved() || merchant.isRemoved() || !level.isPositionEntityTicking(wagon.blockPosition())) {
            return false;
        }
        guards.removeIf(guard -> !guard.isAlive() || guard.isRemoved());
        caravan.guards = guards.size();
        if (robber != null) {
            if (age % 40 == 0 && !(level.getPlayerByUUID(robber) instanceof ServerPlayer player && player.isAlive()
                    && player.distanceToSqr(wagon) < 40 * 40)) {
                robber = null;
            }
            return true;
        }
        if (isFighting()) {
            fight(life);
            return caravan.state == Caravan.State.TRAVELING;
        }
        if (listening > 0) {
            listening--;
            return true;
        }
        if (life.move(caravan, 1)) {
            return false;
        }
        boolean safe = route.isInside(caravan.along) || caravan.along < 30 || caravan.along > route.length() - 30;
        if (trap >= 0 && (caravan.along - trap) * way() >= 0 || !safe && age % 100 == 0 && level.random.nextDouble() < life.danger(caravan)) {
            ambush();
        }
        drive();
        return true;
    }

    private void drive() {
        Vec3 at = point(0);
        // Nada de degraus: a carroça sobe e desce aos poucos.
        height += Mth.clamp(at.y - height, -0.2, 0.2);
        wagon.moveTo(at.x, height, at.z, yaw(), 0);
        Vec3 front = point(3.6 + beast.getBbWidth() / 2);
        double beastY = beast.tickCount == 0 ? front.y : beast.getY() + Mth.clamp(front.y - beast.getY(), -0.25, 0.25);
        beast.moveTo(front.x, beastY, front.z, yaw(), 0);
        beast.setYBodyRot(beast.getYRot());
        beast.setYHeadRot(beast.getYRot());
        if (age % 5 == 0) {
            for (int i = 0; i < guards.size(); i++) {
                Vec3 place = place(i);
                Soldier guard = guards.get(i);
                if (guard.position().distanceToSqr(place) > 20 * 20) {
                    guard.teleportTo(place.x, place.y, place.z);
                }
                guard.stationAt(place);
            }
        }
    }

    void ambush() {
        trap = -1;
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            Convoys.saved(level, this);
            return;
        }
        SpeechPayload.say(merchant, Component.translatable("border.minesla.ambush." + level.random.nextInt(3)));
        level.playSound(null, wagon.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.NEUTRAL, 24, 1.2F);
        for (int i = 0; i < BANDITS; i++) {
            double angle = i * Mth.TWO_PI / BANDITS + level.random.nextDouble();
            BlockPos at = Adventures.ground(level, wagon.getX() + Math.cos(angle) * 14, wagon.getZ() + Math.sin(angle) * 14);
            Bandit bandit = ModEntities.BANDIT.get().create(level);
            bandit.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
            bandit.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
            bandit.getAttribute(Attributes.MAX_HEALTH).setBaseValue(i == 0 ? 110 : 60);
            bandit.setHealth(bandit.getMaxHealth());
            QuestScenes.passing(bandit);
            if (!guards.isEmpty()) {
                bandit.setTarget(guards.get(i % guards.size()));
            }
            bandits.add(bandit);
            level.addFreshEntity(bandit);
        }
    }

    private void fight(CaravanLife life) {
        bandits.removeIf(bandit -> !bandit.isAlive() || bandit.isRemoved());
        if (bandits.isEmpty()) {
            undefended = 0;
            SpeechPayload.say(merchant, Component.translatable("border.minesla.thanks." + level.random.nextInt(3)));
            Convoys.saved(level, this);
            return;
        }
        boolean defended = !guards.isEmpty() || level.players().stream().anyMatch(player -> player.isAlive() && !player.isSpectator()
                && player.distanceToSqr(wagon) < 24 * 24);
        undefended = defended ? 0 : undefended + 1;
        if (undefended > LOOTING_TICKS) {
            life.lose(caravan);
        }
    }

    /** Todos vão embora. O que estava em jogo se resolve sem ninguém ver. */
    void dismiss(CaravanLife life) {
        if (isFighting() && caravan.state == Caravan.State.TRAVELING) {
            life.settleAmbush(caravan);
        }
        merchant.discard();
        wagon.discard();
        beast.discard();
        guards.forEach(Soldier::discard);
        bandits.forEach(Mob::discard);
    }
}
