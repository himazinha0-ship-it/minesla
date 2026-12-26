package dev.minesla.rpg.client.kingdom;

import dev.minesla.rpg.kingdom.travel.Travel.Step;
import dev.minesla.rpg.mixin.CameraAccess;
import dev.minesla.rpg.network.RidePayload;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** A cena da carruagem: anda com o próprio jogador, filma de fora, escurece a tela e trava os controles até o fim. */
public final class RideScene {
    private static final int SKIP_TICKS = 25;
    private static final int FADE = 8;

    private static RidePayload step;
    private static int age;
    private static int held;
    private static float shade;
    private static float shadeBefore;
    private static CameraType before = CameraType.FIRST_PERSON;

    private RideScene() {}

    public static boolean isActive() {
        return step != null;
    }

    public static void onStep(RidePayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (payload.step() == Step.END) {
            stop();
            return;
        }
        if (step == null) {
            before = minecraft.options.getCameraType();
            minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            minecraft.setScreen(null);
            held = 0;
        }
        step = payload;
        age = 0;
    }

    private static void stop() {
        if (step != null) {
            step = null;
            Minecraft.getInstance().options.setCameraType(before);
        }
    }

    /** Antes do tick do jogador, para o jogo ver o deslocamento e animar as pernas sozinho. */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        shadeBefore = shade;
        if (event.getEntity() instanceof LocalPlayer player) {
            boolean dark = step != null && (step.step() == Step.DARK || step.step() == Step.CLOSE && age > step.step().ticks - FADE);
            shade = Math.clamp(shade + (dark ? 1.0F / FADE : -1.0F / FADE), 0, 1);
            if (step == null) {
                return;
            }
            age++;
            float fraction = Math.min(1, (float) age / Math.max(1, step.step().ticks - 2));
            Vec3 at = step.from().lerp(step.to(), fraction);
            player.setPos(at);
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0;
            Vec3 way = step.to().subtract(step.from());
            float facing = switch (step.step()) {
                case OPEN, ENTER, CLOSE -> step.yaw() - 90;
                case SHUT -> step.yaw() - 90;
                case PAY -> step.yaw() - 30;
                case ARRIVE, LEAVE, DARK -> step.yaw() + 90;
                default -> way.horizontalDistanceSqr() < 0.01 ? player.getYRot() : (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
            };
            player.setYRot(Mth.approachDegrees(player.getYRot(), facing, 25));
            player.setXRot(0);
            player.yBodyRot = player.getYRot();
            player.setInvisible(step.step() == Step.DARK);
            Minecraft minecraft = Minecraft.getInstance();
            held = minecraft.options.keyJump.isDown() ? held + 1 : 0;
            if (held == SKIP_TICKS) {
                KingdomClient.act(0, "skip", "", 1);
            }
        }
    }

    @SubscribeEvent
    public static void onInput(MovementInputUpdateEvent event) {
        if (step != null) {
            var input = event.getInput();
            input.forwardImpulse = input.leftImpulse = 0;
            input.up = input.down = input.left = input.right = input.jumping = input.shiftKeyDown = false;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        if (step != null) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    /** O menu de pausa continua abrindo; inventário e conversas, não. */
    @SubscribeEvent
    public static void onScreen(ScreenEvent.Opening event) {
        if (step != null && event.getNewScreen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        if (step != null) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        if (step == null) {
            return;
        }
        // Do lado da porta, um pouco à frente, aproximando devagar.
        Vec3 side = Vec3.directionFromRotation(0, step.yaw() + 90);
        Vec3 ahead = Vec3.directionFromRotation(0, step.yaw());
        double push = Math.min(1, (age + event.getPartialTick()) / 60.0);
        boolean leaving = step.step().ordinal() < Step.DARK.ordinal();
        Vec3 eye = step.stage().add(side.scale(8.2 - push)).add(ahead.scale(leaving ? 4.6 : -4.2)).add(0, 2.6, 0);
        Vec3 look = step.stage().add(side.scale(1.4)).add(0, 1.4, 0).subtract(eye);
        ((CameraAccess) event.getCamera()).minesla$setPosition(eye);
        event.setYaw((float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90);
        event.setPitch((float) -(Mth.atan2(look.y, look.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    @SubscribeEvent
    public static void onGui(RenderGuiEvent.Pre event) {
        if (step == null && shade <= 0 && shadeBefore <= 0) {
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        float dark = Mth.lerp(event.getPartialTick().getGameTimeDeltaPartialTick(false), shadeBefore, shade);
        if (dark > 0) {
            graphics.fill(0, 0, width, height, (int) (dark * 255) << 24);
        }
        if (step != null) {
            int bar = height / 9;
            graphics.fill(0, 0, width, bar, 0xFF000000);
            graphics.fill(0, height - bar, width, height, 0xFF000000);
            graphics.drawCenteredString(Minecraft.getInstance().font, Component.translatable("gui.minesla.skip_scene",
                    Component.keybind("key.jump")), width / 2, height - bar / 2 - 4, 0xFFB0B0B0);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        stop();
        shade = shadeBefore = 0;
    }
}
