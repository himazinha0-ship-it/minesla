package dev.minesla.rpg.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.minesla.rpg.client.kingdom.Cinema;
import dev.minesla.rpg.network.DamageDealtPayload;
import dev.minesla.rpg.network.DamageDealtPayload.Hit;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.entity.PartEntity;

/** O dano de cada golpe saindo do alvo, e a soma da sequência no canto direito de cima. Só mostra; não muda nada na luta. */
public final class DamageNumbers {
    private static final int LIFE = 24;
    private static final int FADE = 8;
    /** Acertar uma multidão não pode encher a tela nem pesar: os mais antigos dão lugar aos novos. */
    private static final int MOST = 40;
    /** Quanto tempo sem acertar ninguém encerra a soma. */
    private static final int PAUSE = 60;
    private static final int[] COLORS = {0xFFFFFF, 0xFFC02E, 0xC79BFF};
    private static final RandomSource RANDOM = RandomSource.create();

    private record Popup(Vec3 at, String text, int style, float drift, int start) {}

    private static final Deque<Popup> POPUPS = new ArrayDeque<>();
    private static int ticks;
    private static double total;
    private static int lastHit = -PAUSE;

    private DamageNumbers() {}

    static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            POPUPS.clear();
            lastHit = ticks - PAUSE;
        } else if (!minecraft.isPaused()) {
            ticks++;
            POPUPS.removeIf(popup -> ticks - popup.start >= LIFE);
        }
    }

    public static void onDamage(DamageDealtPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!ClientConfig.DAMAGE_NUMBERS.get() || minecraft.level == null || minecraft.player == null) {
            return;
        }
        if (ticks - lastHit >= PAUSE) {
            total = 0;
        }
        lastHit = ticks;
        for (Hit hit : payload.hits()) {
            total += hit.amount();
            Entity target = minecraft.level.getEntity(hit.target());
            if (target != null) {
                if (POPUPS.size() >= MOST) {
                    POPUPS.removeFirst();
                }
                POPUPS.addLast(new Popup(spot(target, minecraft.player.getEyePosition()), text(hit.amount()), hit.style(), RANDOM.nextFloat() * 2 - 1, ticks));
            }
        }
    }

    /** O lado do corpo virado para o jogador, para um alvo grande não esconder o número. */
    private static Vec3 spot(Entity target, Vec3 eye) {
        AABB box = target.getBoundingBox();
        PartEntity<?>[] parts = target.isMultipartEntity() ? target.getParts() : null;
        if (parts != null) {
            for (PartEntity<?> part : parts) {
                if (part.distanceToSqr(eye) < box.getCenter().distanceToSqr(eye)) {
                    box = part.getBoundingBox();
                }
            }
        }
        // Abaixo da cabeça, para não cobrir a barra de vida.
        double height = Mth.clamp(eye.y - 0.4, box.minY + box.getYsize() * 0.4, box.minY + box.getYsize() * 0.7);
        Vec3 center = new Vec3(box.getCenter().x, height, box.getCenter().z);
        Vec3 way = eye.subtract(center);
        double reach = Math.min(box.getXsize() / 2 + 0.3, Math.max(0, way.length() - 1.5));
        return center.add(way.normalize().scale(reach)).add(RANDOM.nextGaussian() * 0.15, 0, RANDOM.nextGaussian() * 0.15);
    }

    /** Golpes pequenos ganham uma casa decimal, para nunca aparecer um 0. */
    static String text(double amount) {
        return amount < 10 && Math.round(amount * 10) % 10 != 0 ? String.format("%.1f", Math.max(0.1, amount)) : String.format("%,d", Math.round(amount));
    }

    static void render(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || POPUPS.isEmpty() || !isShown(minecraft)) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        PoseStack pose = event.getPoseStack();
        for (Popup popup : POPUPS) {
            float age = ticks - popup.start + partial;
            float rise = 1 - (float) Math.pow(1 - Mth.clamp(age / LIFE, 0, 1), 3);
            // Some encolhendo: o contorno do jogo não sabe ficar transparente.
            float left = Mth.clamp((LIFE - age) / FADE, 0, 1);
            if (left < 0.05F) {
                continue;
            }
            Vec3 at = popup.at.subtract(camera);
            // Nasce maior e assenta; de longe, encolhe menos do que a distância pediria.
            float size = 0.03F * (popup.style == DamageDealtPayload.CRITICAL ? 1.4F : 1) * (1 + 0.6F * Math.max(0, 1 - age / 4))
                    * left * Mth.clamp((float) at.length() / 6, 1, 4);
            pose.pushPose();
            pose.translate(at.x, at.y + rise * 0.5, at.z);
            pose.mulPose(event.getCamera().rotation());
            pose.translate(Math.copySign(0.35F, popup.drift) + popup.drift * rise * 0.5F, 0, 0);
            pose.scale(size, -size, size);
            FormattedCharSequence text = Component.literal(popup.text).getVisualOrderText();
            minecraft.font.drawInBatch8xOutline(text, -minecraft.font.width(text) / 2F, -4, 0xFF000000 | COLORS[popup.style], 0xFF000000,
                    pose.last().pose(), buffers, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
        buffers.endBatch();
    }

    static void drawTotal(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        float idle = ticks - lastHit + delta.getGameTimeDeltaPartialTick(false);
        int alpha = (int) (255 * Mth.clamp((PAUSE - idle) / FADE, 0, 1));
        if (alpha < 8 || !isShown(minecraft)) {
            return;
        }
        Font font = minecraft.font;
        String text = text(total);
        float scale = 2 + 0.4F * Math.max(0, 1 - idle / 4);
        int top = belowEffects(minecraft);
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(graphics.guiWidth() - 6, top + 8, 0);
        pose.scale(scale, scale, 1);
        graphics.drawString(font, text, -font.width(text), -4, alpha << 24 | 0xFFD75E);
        pose.popPose();
        Component label = Component.translatable("hud.minesla.damage_total");
        graphics.drawString(font, label, graphics.guiWidth() - 6 - font.width(label), top + 19, alpha << 24 | 0xE0E0E0);
    }

    /** Os efeitos de poção ficam neste mesmo canto: os bons na primeira linha e os ruins na segunda. */
    private static int belowEffects(Minecraft minecraft) {
        int top = 6;
        for (MobEffectInstance effect : minecraft.player.getActiveEffects()) {
            if (effect.showIcon()) {
                top = Math.max(top, effect.getEffect().value().isBeneficial() ? 30 : 56);
            }
        }
        return top;
    }

    private static boolean isShown(Minecraft minecraft) {
        return ClientConfig.DAMAGE_NUMBERS.get() && !minecraft.options.hideGui && !Cinema.isActive() && minecraft.player != null;
    }
}
