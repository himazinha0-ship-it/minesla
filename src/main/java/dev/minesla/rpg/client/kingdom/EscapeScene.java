package dev.minesla.rpg.client.kingdom;

import dev.minesla.rpg.client.combat.CombatAnimations;
import dev.minesla.rpg.dungeon.quest.Escape.Step;
import dev.minesla.rpg.network.EscapePayload;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** A fuga vista pelo jogador: a corrida, o salto e as pedras, que só existem neste cliente. */
public final class EscapeScene implements Cinema.Shot {
    private static final int MAX_ROCKS = 110;
    /** Ticks da saída: a corrida começa, o salto e a parada. */
    private static final int START = 6;
    private static final int LEAP = 34;
    private static final int LAND = 52;

    private static final List<Entity> ROCKS = new ArrayList<>();
    /** O tremor de antes da cena, com o jogador ainda no controle. */
    private static EscapePayload shaking;
    private static int shakeAge;
    /** Ids negativos, que o servidor nunca usa. */
    private static int nextId = -7_000_000;

    private final EscapePayload escape;
    private int age;

    private EscapeScene(EscapePayload escape) {
        this.escape = escape;
    }

    public static void onStep(EscapePayload payload) {
        shaking = null;
        switch (payload.step()) {
            case SHAKE -> {
                shaking = payload;
                shakeAge = 0;
            }
            case END -> {
                Cinema.stop();
                clear();
            }
            default -> Cinema.play(new EscapeScene(payload));
        }
    }

    private static void clear() {
        ROCKS.forEach(rock -> {
            if (rock.level() instanceof ClientLevel level) {
                level.removeEntity(rock.getId(), Entity.RemovalReason.DISCARDED);
            }
        });
        ROCKS.clear();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        shaking = null;
        ROCKS.clear();
    }

    /** Poeira e pedrinhas em volta do jogador, cada vez mais. */
    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (shaking == null || minecraft.player == null || minecraft.isPaused()) {
            return;
        }
        if (++shakeAge > Step.SHAKE.ticks) {
            shaking = null;
            return;
        }
        LocalPlayer player = minecraft.player;
        RandomSource random = player.getRandom();
        for (int i = 0; i < 2 + shakeAge / 8; i++) {
            Vec3 at = player.position().add(random.nextGaussian() * 6, 4 + random.nextDouble() * 5, random.nextGaussian() * 6);
            dust(player, at, 1);
        }
        if (shakeAge > 14 && shakeAge % 4 == 0) {
            double angle = random.nextDouble() * Math.PI * 2;
            rock(player, player.position().add(Math.cos(angle) * (3.5 + random.nextInt(6)), 10, Math.sin(angle) * (3.5 + random.nextInt(6))));
        }
    }

    private static BlockState debris(EscapePayload escape, RandomSource random) {
        List<Block> blocks = escape.theme().debris();
        return blocks.get(Math.min(blocks.size() - 1, (int) (random.nextDouble() * random.nextDouble() * 4))).defaultBlockState();
    }

    private static EscapePayload last;

    private static void dust(LocalPlayer player, Vec3 at, int count) {
        BlockState state = last == null && shaking == null ? null : debris(shaking == null ? last : shaking, player.getRandom());
        for (int i = 0; state != null && i < count; i++) {
            player.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, at.y, at.z, 0, -0.2, 0);
            if (player.getRandom().nextInt(6) == 0) {
                player.level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y - 2, at.z, 0, -0.03, 0);
            }
        }
    }

    /** Um bloco que cai e fica onde parar, até o fim da cena. */
    private static void rock(LocalPlayer player, Vec3 at) {
        EscapePayload source = shaking == null ? last : shaking;
        if (source == null || !(player.level() instanceof ClientLevel level) || !level.getBlockState(BlockPos.containing(at)).isAir()) {
            return;
        }
        if (ROCKS.size() >= MAX_ROCKS) {
            level.removeEntity(ROCKS.removeFirst().getId(), Entity.RemovalReason.DISCARDED);
        }
        FallingBlockEntity rock = new FallingBlockEntity(EntityType.FALLING_BLOCK, level);
        rock.recreateFromPacket(new ClientboundAddEntityPacket(nextId--, UUID.randomUUID(), at.x, at.y, at.z, 0, 0, EntityType.FALLING_BLOCK,
                Block.getId(debris(source, player.getRandom())), new Vec3(0, -0.35, 0), 0));
        level.addEntity(rock);
        ROCKS.add(rock);
    }

    /** Correndo dentro da dungeon. */
    private boolean isRunning() {
        return escape.step() == Step.RUN || escape.step() == Step.CLIMB;
    }

    @Override
    public boolean isDark() {
        return escape.step() == Step.DARK || escape.step() == Step.TURN || escape.step() == Step.NIGHT
                || isRunning() && age > escape.step().ticks - Cinema.FADE;
    }

    @Override
    public void tick(LocalPlayer player) {
        last = escape;
        age++;
        Vec3 at = place(age);
        boolean watching = escape.step() == Step.OUT && age > LAND + 6;
        // Corre para o oeste; do lado de fora, no fim, vira para ver a entrada cair.
        Cinema.hold(player, at, watching ? -90 : 90);
        player.setSprinting(isRunning() || escape.step() == Step.OUT && age < LEAP);
        RandomSource random = player.getRandom();
        if (isRunning()) {
            // No primeiro andar o teto é baixo.
            double roof = escape.step() == Step.RUN ? 11 : 6.5;
            // As pedras vêm logo atrás e cada vez mais perto.
            double gap = Mth.lerp((double) age / escape.step().ticks, 2.5, -1.5);
            for (int i = 0; i < 3; i++) {
                rock(player, at.add(gap + random.nextDouble() * 7, roof - random.nextDouble() * 5, random.nextGaussian() * 4));
            }
            if (age % 5 == 0) {
                rock(player, at.add(-random.nextDouble() * 5, roof, (random.nextBoolean() ? 1 : -1) * (2.4 + random.nextDouble() * 4)));
            }
            for (int i = 0; i < 8; i++) {
                dust(player, at.add(random.nextDouble() * 9 - 2, 1 + random.nextDouble() * (roof - 3), random.nextGaussian() * 4), 1);
            }
        } else if (escape.step() == Step.OUT) {
            if (age == LEAP) {
                CombatAnimations.trigger(player, "dive", false);
            }
            Vec3 door = escape.from().add(-2.5, 0, 0);
            if (age > LEAP - 14 && age < LEAP + 26) {
                rock(player, escape.from().add(random.nextDouble() * 9 - 5, 9, random.nextDouble() * 11 - 5.5));
                rock(player, door.add(random.nextDouble() * 2 - 1, 7, random.nextDouble() * 4 - 2));
            }
            if (age > LEAP - 4 && age < LEAP + 50) {
                int puffs = age < LEAP + 14 ? 14 : 3;
                for (int i = 0; i < puffs; i++) {
                    double push = age < LEAP + 14 ? 0.16 : 0.03;
                    player.level().addParticle(i % 2 == 0 ? ParticleTypes.CAMPFIRE_COSY_SMOKE : ParticleTypes.POOF, door.x + random.nextGaussian(),
                            door.y + random.nextDouble() * 3, door.z + random.nextGaussian() * 2.5, -push * random.nextDouble() * 1.6, 0.02,
                            random.nextGaussian() * push * 0.6);
                }
            }
        }
    }

    /** Onde o jogador está neste tick. */
    private Vec3 place(float time) {
        return switch (escape.step()) {
            case RUN, CLIMB -> escape.from().lerp(escape.to(), Math.min(1, time / escape.step().ticks));
            case OUT -> {
                Vec3 way = escape.to().subtract(escape.from());
                if (time < START) {
                    yield escape.from();
                }
                if (time < LEAP) {
                    yield escape.from().add(way.scale(0.62 * (time - START) / (LEAP - START)));
                }
                float leap = Math.min(1, (time - LEAP) / (LAND - LEAP));
                // O mergulho sobe um pouco e freia no chão.
                yield escape.from().add(way.scale(0.62 + 0.38 * (1 - (1 - leap) * (1 - leap)))).add(0, Mth.sin(leap * Mth.PI) * 0.55, 0);
            }
            default -> escape.to();
        };
    }

    @Override
    public Cinema.View view(float partialTick) {
        float time = age + partialTick;
        Vec3 at = place(time);
        float tremble = isRunning() ? 0.05F + 0.07F * time / escape.step().ticks
                : escape.step() == Step.OUT ? 0.16F * (float) Math.exp(-Math.pow((time - LEAP - 4) / 14, 2)) : 0;
        Vec3 jolt = new Vec3(Mth.sin(time * 2.7F), Mth.sin(time * 3.9F + 1), Mth.sin(time * 3.1F + 2)).scale(tremble);
        if (escape.step() == Step.OUT) {
            // Parada na clareira, de frente para a porta; recua quando a entrada cai.
            float back = Mth.clamp((time - LEAP) / 40, 0, 1);
            Vec3 eye = escape.to().add(-3.2 - back * 2.2, 1.5 + back * 1.1, 3.4 + back * 0.8);
            Vec3 look = at.lerp(escape.from(), 0.25 + 0.35 * back).add(0, 1.3 + back * 0.6, 0);
            return new Cinema.View(eye.add(jolt), look.add(jolt.scale(0.5)));
        }
        if (escape.step() == Step.CLIMB) {
            // De frente e de perto, porque ele passa por uma porta estreita.
            return new Cinema.View(at.add(-4.2, 1.7, 0.7 - time / 60).add(jolt), at.add(1.2, 1.2, 0).add(jolt.scale(0.5)));
        }
        float progress = time / Step.RUN.ticks;
        Vec3 look = at.add(1.2, 1.3, 0);
        Vec3 eye;
        if (progress < 0.42F) {
            // De frente, com a sala caindo atrás dele.
            eye = at.add(-4.4, 1.5, 1.5 - progress * 2);
        } else if (progress < 0.74F) {
            // De lado, na altura do peito.
            eye = at.add(-0.6 - progress, 1.2, 3.9);
            look = at.add(0.4, 1.2, 0);
        } else {
            // Do lado da porta, vendo ele chegar.
            eye = escape.to().add(0.8, 2.6, 2.3);
        }
        return new Cinema.View(eye.add(jolt), look.add(jolt.scale(0.5)));
    }
}
