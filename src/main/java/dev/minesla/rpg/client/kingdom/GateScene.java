package dev.minesla.rpg.client.kingdom;

import dev.minesla.rpg.kingdom.gateway.GateScenes;
import dev.minesla.rpg.network.GatePayload;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** O portão de Estelária se abre. A grade existe só na tela de quem vê a cena, então ninguém mais fica preso atrás dela. */
public final class GateScene implements Cinema.Shot {
    /** Quando a grade começa a subir, e quantos ticks leva cada fileira. */
    private static final int LIFT = 50;
    private static final int ROW = 7;
    private static final int HALF = 7;
    private static final int HIGH = 8;
    /** Quando o jogador começa a andar. */
    private static final int WALK = 100;

    private static GateScene playing;

    private final GatePayload gate;
    private final ClientLevel level;
    private final Map<BlockPos, BlockState> grid = new HashMap<>();
    private int age;

    private GateScene(GatePayload gate, ClientLevel level) {
        this.gate = gate;
        this.level = level;
    }

    public static void onGate(GatePayload payload, LocalPlayer player) {
        if (playing != null) {
            playing.raise(HIGH);
        }
        playing = payload.playing() ? new GateScene(payload, player.clientLevel) : null;
        if (playing == null) {
            Cinema.stop();
        } else {
            Cinema.play(playing);
            playing.lower();
        }
    }

    /** Quatro blocos para dentro da face de fora da muralha. */
    private int gridZ() {
        return Mth.floor(gate.from().z) - 34;
    }

    private void lower() {
        BlockState bars = Blocks.IRON_BARS.defaultBlockState().setValue(CrossCollisionBlock.EAST, true).setValue(CrossCollisionBlock.WEST, true);
        for (int x = -HALF; x < HALF; x++) {
            for (int y = 0; y < HIGH; y++) {
                BlockPos pos = BlockPos.containing(gate.from()).offset(x, y, 0).atY(Mth.floor(gate.from().y) + y);
                pos = new BlockPos(pos.getX(), pos.getY(), gridZ());
                BlockState there = level.getBlockState(pos);
                if (there.isAir()) {
                    grid.put(pos, there);
                    level.setBlock(pos, bars, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
    }

    /** Some com as fileiras de baixo. */
    private void raise(int rows) {
        int floor = Mth.floor(gate.from().y);
        grid.entrySet().removeIf(each -> {
            if (each.getKey().getY() >= floor + rows) {
                return false;
            }
            level.setBlock(each.getKey(), each.getValue(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            return true;
        });
    }

    @Override
    public void tick(LocalPlayer player) {
        age++;
        if (age >= LIFT && (age - LIFT) % ROW == 0 && !grid.isEmpty()) {
            raise((age - LIFT) / ROW + 1);
            level.playLocalSound(gate.from().x, gate.from().y + 4, gridZ(), SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 3, 0.6F, false);
        }
        if (age == LIFT) {
            level.playLocalSound(gate.from().x, gate.from().y, gridZ(), SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 3, 0.8F, false);
        }
        float walked = Mth.clamp((age - WALK) / (float) (GateScenes.TICKS - WALK - 2), 0, 1);
        Cinema.hold(player, gate.from().lerp(gate.to(), walked), 180);
    }

    @Override
    public Cinema.View view(float partialTick) {
        float time = age + partialTick;
        Vec3 door = new Vec3(gate.from().x, gate.from().y + 5, gridZ());
        if (time < WALK) {
            // Do alto da ponte, desce até a altura dos ombros.
            float down = Mth.clamp(time / WALK, 0, 1);
            down = down * down * (3 - 2 * down);
            Vec3 eye = gate.from().add(Mth.lerp(down, 16, 2.4), Mth.lerp(down, 15, 2.6), Mth.lerp(down, 22, 6));
            return new Cinema.View(eye, door.add(0, Mth.lerp(down, 6, 0), 0));
        }
        float walked = Mth.clamp((time - WALK) / (GateScenes.TICKS - WALK - 2), 0, 1);
        Vec3 hero = gate.from().lerp(gate.to(), walked);
        return new Cinema.View(hero.add(2.4 - walked * 2.4, 2.6 + walked * 2.4, 6 + walked * 2), hero.add(0, 2 + walked * 2, -12));
    }
}
