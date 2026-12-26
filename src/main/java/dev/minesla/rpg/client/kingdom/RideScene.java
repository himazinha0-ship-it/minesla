package dev.minesla.rpg.client.kingdom;

import dev.minesla.rpg.kingdom.travel.Travel.Step;
import dev.minesla.rpg.network.RidePayload;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Um passo da viagem de carruagem: anda com o próprio jogador e filma do lado da porta. */
public final class RideScene implements Cinema.Shot {
    private final RidePayload ride;
    private int age;

    private RideScene(RidePayload ride) {
        this.ride = ride;
    }

    public static void onStep(RidePayload payload) {
        if (payload.step() == Step.END) {
            Cinema.stop();
        } else {
            Cinema.play(new RideScene(payload));
        }
    }

    @Override
    public boolean isDark() {
        return ride.step() == Step.DARK || ride.step() == Step.CLOSE && age > ride.step().ticks - Cinema.FADE;
    }

    @Override
    public void tick(LocalPlayer player) {
        age++;
        float fraction = Math.min(1, (float) age / Math.max(1, ride.step().ticks - 2));
        Vec3 way = ride.to().subtract(ride.from());
        float facing = switch (ride.step()) {
            case OPEN, ENTER, CLOSE, SHUT -> ride.yaw() - 90;
            case PAY -> ride.yaw() - 30;
            case ARRIVE, LEAVE, DARK -> ride.yaw() + 90;
            default -> way.horizontalDistanceSqr() < 0.01 ? player.getYRot() : (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
        };
        Cinema.hold(player, ride.from().lerp(ride.to(), fraction), facing);
        player.setInvisible(ride.step() == Step.DARK);
    }

    /** Do lado da porta, um pouco à frente, aproximando devagar. */
    @Override
    public Cinema.View view(float partialTick) {
        Vec3 side = Vec3.directionFromRotation(0, ride.yaw() + 90);
        Vec3 ahead = Vec3.directionFromRotation(0, ride.yaw());
        double push = Math.min(1, (age + partialTick) / 60.0);
        boolean leaving = ride.step().ordinal() < Step.DARK.ordinal();
        return new Cinema.View(ride.stage().add(side.scale(8.2 - push)).add(ahead.scale(leaving ? 4.6 : -4.2)).add(0, 2.6, 0),
                ride.stage().add(side.scale(1.4)).add(0, 1.4, 0));
    }
}
