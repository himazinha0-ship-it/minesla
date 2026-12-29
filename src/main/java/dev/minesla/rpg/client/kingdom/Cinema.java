package dev.minesla.rpg.client.kingdom;

import it.unimi.dsi.fastutil.floats.Float2ObjectFunction;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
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
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

/** O que toda cena tem em comum: câmera de fora, faixas pretas, controles travados e pular segurando uma tecla. */
public final class Cinema {
    /** Uma cena. Conduz o próprio jogador e diz de onde a câmera olha. */
    interface Shot {
        void tick(LocalPlayer player);

        View view(float partialTick);

        /** Se a tela deve estar escura agora. */
        default boolean isDark() {
            return false;
        }

        /** Se a cena tem uma tela própria por cima: sem faixas, sem dica de pular e sem o jogador na imagem. */
        default boolean isBare() {
            return false;
        }
    }

    public record View(Vec3 eye, Vec3 target) {
        public float yaw() {
            Vec3 look = target.subtract(eye);
            return (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90;
        }

        public float pitch() {
            Vec3 look = target.subtract(eye);
            return (float) -(Mth.atan2(look.y, look.horizontalDistance()) * Mth.RAD_TO_DEG);
        }
    }

    private static final int SKIP_TICKS = 25;
    /** Ticks para a tela escurecer ou clarear. */
    static final int FADE = 8;

    private static @Nullable Shot shot;
    private static @Nullable Float2ObjectFunction<View> studio;
    /** A fala da cena, embaixo da imagem. */
    private static Component caption;
    private static int held;
    private static float shade;
    private static float shadeBefore;
    private static CameraType before = CameraType.FIRST_PERSON;

    private Cinema() {}

    public static boolean isActive() {
        return shot != null;
    }

    static void play(Shot next) {
        Minecraft minecraft = Minecraft.getInstance();
        if (shot == null) {
            before = minecraft.options.getCameraType();
            minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            minecraft.setScreen(null);
            held = 0;
        }
        caption = null;
        shot = next;
    }

    static void caption(Component text) {
        caption = text;
    }

    static void stop() {
        if (shot != null) {
            shot = null;
            Minecraft.getInstance().options.setCameraType(before);
        }
    }

    /** Segura o jogador em um ponto da cena. */
    static void hold(LocalPlayer player, Vec3 at, float yaw) {
        player.setPos(at);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        player.setYRot(Mth.approachDegrees(player.getYRot(), yaw, 25));
        player.setXRot(0);
        player.yBodyRot = player.getYRot();
    }

    /** Antes do tick do jogador, para o jogo ver o deslocamento e animar as pernas sozinho. */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        if (event.getEntity() instanceof LocalPlayer player) {
            shadeBefore = shade;
            shade = Math.clamp(shade + (shot != null && shot.isDark() ? 1F / FADE : -1F / FADE), 0, 1);
            if (shot != null) {
                shot.tick(player);
                held = Minecraft.getInstance().options.keyJump.isDown() ? held + 1 : 0;
                if (held == SKIP_TICKS) {
                    KingdomClient.act(0, "skip", "", 1);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onInput(MovementInputUpdateEvent event) {
        if (shot != null) {
            var input = event.getInput();
            input.forwardImpulse = input.leftImpulse = 0;
            input.up = input.down = input.left = input.right = input.jumping = input.shiftKeyDown = false;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        if (shot != null) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    /** O menu de pausa continua abrindo; inventário e conversas, não. */
    @SubscribeEvent
    public static void onScreen(ScreenEvent.Opening event) {
        if (shot != null && event.getNewScreen() instanceof AbstractContainerScreen<?>) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerModel(RenderPlayerEvent.Pre event) {
        if (shot != null && shot.isBare() && event.getEntity() instanceof LocalPlayer) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        if (shot != null) {
            event.setCanceled(true);
        }
    }

    /** De onde se vê agora, ou {@code null} para a câmera normal. */
    public static @Nullable View view(float partialTick) {
        return shot != null ? shot.view(partialTick) : studio != null ? studio.get(partialTick) : null;
    }

    /** Uma câmera solta, para as demonstrações. */
    public static void film(@Nullable Float2ObjectFunction<View> camera) {
        studio = camera;
    }

    @SubscribeEvent
    public static void onGui(RenderGuiEvent.Pre event) {
        if (shot == null && shade <= 0 && shadeBefore <= 0) {
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        float dark = Mth.lerp(event.getPartialTick().getGameTimeDeltaPartialTick(false), shadeBefore, shade);
        if (dark > 0) {
            graphics.fill(0, 0, width, height, (int) (dark * 255) << 24);
        }
        if (shot != null && shot.isBare()) {
            event.setCanceled(true);
        } else if (shot != null) {
            int bar = height / 9;
            graphics.fill(0, 0, width, bar, 0xFF000000);
            graphics.fill(0, height - bar, width, height, 0xFF000000);
            graphics.drawCenteredString(Minecraft.getInstance().font, Component.translatable("gui.minesla.skip_scene",
                    Component.keybind("key.jump")), width / 2, height - bar / 2 - 4, 0xFFB0B0B0);
            if (caption != null) {
                var font = Minecraft.getInstance().font;
                var lines = font.split(caption, Math.min(360, width - 40));
                for (int i = 0; i < lines.size(); i++) {
                    int y = height - bar - 8 - (lines.size() - i) * 11;
                    int half = font.width(lines.get(i)) / 2;
                    graphics.fill(width / 2 - half - 4, y - 2, width / 2 + half + 4, y + 9, 0x90000000);
                    graphics.drawCenteredString(font, lines.get(i), width / 2, y, 0xFFFFFFFF);
                }
            }
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        stop();
        shade = shadeBefore = 0;
    }
}
