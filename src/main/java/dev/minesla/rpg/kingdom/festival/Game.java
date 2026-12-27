package dev.minesla.rpg.kingdom.festival;

import dev.minesla.rpg.kingdom.festival.Token.Kind;
import dev.minesla.rpg.kingdom.world.Country;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Uma partida do jogo da festa. Um jogador por vez, com contagem regressiva, tempo e placar acima da barra de itens. */
public abstract class Game {
    /** Raio do espaço do jogo. */
    static final double RADIUS = 9;
    private static final int COUNTDOWN = 60;
    /** Quem se afasta mais do que isto desistiu. */
    private static final double GONE = 64;

    public enum End { PLAYING, WON, LOST, LEFT }

    protected final Fair fair;
    protected final ServerPlayer player;
    /** O meio do espaço do jogo, no chão. */
    protected final Vec3 middle;
    protected final RandomSource random;
    private final List<Token> tokens = new ArrayList<>();
    private final int goal;
    private final int limit;
    private int score;
    /** Ticks desde o fim da contagem; negativo durante ela. */
    protected int time = -COUNTDOWN;
    private End end = End.PLAYING;

    /**
     * @param goal  pontos para ganhar
     * @param limit ticks para chegar lá
     */
    protected Game(Fair fair, ServerPlayer player, int goal, int limit) {
        this.fair = fair;
        this.player = player;
        this.middle = fair.arena();
        this.random = player.getRandom();
        this.goal = goal;
        this.limit = limit;
    }

    static Game of(Country country, Fair fair, ServerPlayer player) {
        return switch (country) {
            case NEVARIA -> new Games.Snowballs(fair, player);
            case TROVALIA -> new Games.Thunder(fair, player);
            case SOLARIA -> new Games.Race(fair, player);
            case UMBRALIA -> new Games.Fireflies(fair, player);
            case CINDARIA -> new Games.Embers(fair, player);
            case ESTELARIA -> new Games.Stars(fair, player);
        };
    }

    ServerLevel level() {
        return player.serverLevel();
    }

    public ServerPlayer player() {
        return player;
    }

    public End end() {
        return end;
    }

    public boolean isOver() {
        return end != End.PLAYING;
    }

    public int score() {
        return score;
    }

    /** As peças ainda em jogo. */
    public List<Token> tokens() {
        tokens.removeIf(Entity::isRemoved);
        return List.copyOf(tokens);
    }

    protected Token add(Kind kind, Vec3 at, int color, int index) {
        Token token = new Token(this, kind, at, color, index);
        level().addFreshEntity(token);
        tokens.add(token);
        return token;
    }

    protected void point() {
        if (++score >= goal) {
            finish(End.WON);
        }
    }

    protected void finish(End how) {
        if (end == End.PLAYING) {
            end = how;
            tokens.forEach(Entity::discard);
        }
    }

    protected void sound(SoundEvent sound, Vec3 at, float volume, float pitch) {
        level().playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    protected void burst(ParticleOptions particle, Vec3 at, int count, double spread) {
        level().sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, 0.05);
    }

    final void tick() {
        // O último ponto pode vir de um golpe, fora deste relógio.
        if (isOver()) {
            return;
        }
        if (player.hasDisconnected() || !player.isAlive() || player.level() != fair.level() || player.position().distanceTo(middle) > GONE) {
            finish(End.LEFT);
            return;
        }
        if (time < 0) {
            if (time % 20 == 0) {
                player.connection.send(new ClientboundSetTitlesAnimationPacket(0, 18, 4));
                player.connection.send(new ClientboundSetTitleTextPacket(Component.literal(String.valueOf(-time / 20))));
                player.playNotifySound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 0.7F, 1);
            }
        } else {
            if (time == 0) {
                player.playNotifySound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 0.9F, 2);
                begin();
            }
            play();
            if (time >= limit) {
                finish(outOfTime());
            }
            if (time % 5 == 0 && !isOver()) {
                player.displayClientMessage(Component.translatable("festival.minesla.score", score, goal, (limit - time + 19) / 20), true);
            }
        }
        time++;
    }

    protected End outOfTime() {
        return End.LOST;
    }

    protected abstract void begin();

    protected abstract void play();

    /** Alguém bateu ou clicou em uma peça. */
    final void touched(ServerPlayer who, Token token, Entity with) {
        if (who == player && !isOver() && time > 0 && !token.isRemoved()) {
            hit(token, with);
        }
    }

    /** @param with o próprio jogador ou o que ele atirou */
    protected void hit(Token token, Entity with) {}
}
