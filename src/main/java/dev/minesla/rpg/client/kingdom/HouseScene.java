package dev.minesla.rpg.client.kingdom;

import dev.minesla.rpg.network.HouseTourPayload;
import dev.minesla.rpg.network.HouseTourPayload.Step;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A câmera que gira por cima da casa à venda. Os botões ficam em {@link HouseScreen}. */
public final class HouseScene implements Cinema.Shot {
    /** Graus por tick: uma volta em 24 segundos. */
    private static final float TURN = 0.75F;
    /** Graus da frente da casa em que a volta começa. */
    private static final float START = 35;
    private static final int LONGEST_WAIT = 80;
    private static final double BELOW = 0.24;
    /** Graus acima do chão que a câmera tenta, e de quantos lados ela confere. */
    private static final float[] SLOPES = {38, 46, 54, 62, 70};
    private static final int LOOKS = 24;

    private final HouseTourPayload tour;
    private int age;
    private int shown;
    private float slope = SLOPES[0];

    private HouseScene(HouseTourPayload tour) {
        this.tour = tour;
    }

    public static void onStep(HouseTourPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (payload.step() == Step.END) {
            Cinema.stop();
            if (minecraft.screen instanceof HouseScreen) {
                minecraft.setScreen(null);
            }
            return;
        }
        HouseScene scene = new HouseScene(payload);
        Cinema.play(scene);
        if (minecraft.screen instanceof HouseScreen open) {
            open.update(payload, scene);
        } else {
            minecraft.setScreen(new HouseScreen(payload, scene));
        }
    }

    /** Se a casa já está na tela. */
    boolean isShown() {
        return shown > 0;
    }

    @Override
    public boolean isBare() {
        return true;
    }

    @Override
    public boolean isDark() {
        return !isShown();
    }

    @Override
    public void tick(LocalPlayer player) {
        age++;
        player.setDeltaMovement(Vec3.ZERO);
        // Só clareia depois que o jogo desenhou os blocos em volta.
        if (tour.step() == Step.SHOW && (isShown() || age > 8 && Minecraft.getInstance().levelRenderer.hasRenderedAllSections() || age > LONGEST_WAIT)) {
            if (shown++ == 0) {
                slope = clearSlope(player);
            }
        }
    }

    @Override
    public Cinema.View view(float partialTick) {
        float angle = (tour.offers().get(tour.index()).view().front().toYRot() + START + (isShown() ? shown + partialTick : 0) * TURN) * Mth.DEG_TO_RAD;
        Vec3 from = camera(angle, slope);
        // Mira um pouco abaixo da casa, para ela ficar acima do painel.
        return new Cinema.View(from, middle().subtract(0, from.distanceTo(middle()) * BELOW, 0));
    }

    private Vec3 middle() {
        HouseTourPayload.View house = tour.offers().get(tour.index()).view();
        return house.middle().getBottomCenter().add(0, house.height() * 0.4, 0);
    }

    private Vec3 camera(float angle, float slope) {
        HouseTourPayload.View house = tour.offers().get(tour.index()).view();
        double far = house.reach() * 1.9 + house.height() * 0.7 + 8;
        double away = far * Mth.cos(slope * Mth.DEG_TO_RAD);
        return middle().add(-Mth.sin(angle) * away, far * Mth.sin(slope * Mth.DEG_TO_RAD), Mth.cos(angle) * away);
    }

    /** A menor inclinação em que os vizinhos quase não tapam a casa durante a volta. */
    private float clearSlope(LocalPlayer player) {
        HouseTourPayload.View house = tour.offers().get(tour.index()).view();
        for (float each : SLOPES) {
            int hidden = 0;
            for (int i = 0; i < LOOKS; i++) {
                float angle = i * Mth.TWO_PI / LOOKS;
                Vec3 from = camera(angle, each);
                // Até a beira da casa, do lado da câmera: o próprio telhado não conta.
                Vec3 edge = middle().add(-Mth.sin(angle) * (house.reach() + 1.5), 0, Mth.cos(angle) * (house.reach() + 1.5));
                hidden += player.level().clip(new ClipContext(from, edge, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS ? 0 : 1;
            }
            if (hidden <= LOOKS / 8) {
                return each;
            }
        }
        return SLOPES[SLOPES.length - 1];
    }
}
