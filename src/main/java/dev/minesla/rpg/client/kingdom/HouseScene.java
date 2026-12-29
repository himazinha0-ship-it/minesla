package dev.minesla.rpg.client.kingdom;

import dev.minesla.rpg.network.HouseTourPayload;
import dev.minesla.rpg.network.HouseTourPayload.Step;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A câmera que gira por cima da casa à venda. Os botões ficam em {@link HouseScreen}. */
public final class HouseScene implements Cinema.Shot {
    /** Graus por tick: uma volta em 24 segundos. */
    private static final float TURN = 0.75F;
    /** Graus da frente da casa em que a volta começa. */
    private static final float START = 35;
    private static final int LONGEST_WAIT = 80;

    private final HouseTourPayload tour;
    private int age;
    private int shown;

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
            shown++;
        }
    }

    @Override
    public Cinema.View view(float partialTick) {
        HouseTourPayload.View house = tour.offers().get(tour.index()).view();
        Vec3 middle = house.middle().getBottomCenter().add(0, house.height() * 0.4, 0);
        float angle = (house.front().toYRot() + START + (isShown() ? shown + partialTick : 0) * TURN) * Mth.DEG_TO_RAD;
        double away = house.reach() * 1.25 + 9;
        return new Cinema.View(middle.add(-Mth.sin(angle) * away, house.height() * 0.6 + house.reach() * 0.7 + 5, Mth.cos(angle) * away), middle);
    }
}
