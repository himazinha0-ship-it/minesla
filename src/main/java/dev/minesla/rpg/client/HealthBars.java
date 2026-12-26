package dev.minesla.rpg.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.minesla.rpg.client.kingdom.Cinema;
import dev.minesla.rpg.kingdom.people.Person;
import dev.minesla.rpg.kingdom.wild.Wild;
import dev.minesla.rpg.kingdom.wild.WildKind;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.entity.PartEntity;
import org.joml.Matrix4f;

/** A vida em números: uma barra sobre os mobs feridos ou na mira, e o total em cima das barras de boss. */
final class HealthBars {
    private static final int REACH = 24;
    private static final int MIN_WIDTH = 44;
    private static final int HEIGHT = 11;
    private static final int FOE = 0xFFC8313C;
    private static final int FRIEND = 0xFF3E9A4E;

    private record BossBar(int x, int y, BossEvent event) {}

    private static final List<BossBar> BOSS_BARS = new ArrayList<>();
    private static Entity aimed;

    private HealthBars() {}

    /** Quem está na mira, bem além do alcance do braço. */
    static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        aimed = null;
        if (player == null || !ClientConfig.HEALTH_NUMBERS.get()) {
            return;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1);
        HitResult wall = player.pick(REACH, 1, false);
        double reach = wall.getLocation().distanceTo(eye);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, eye.add(look.scale(reach)),
                player.getBoundingBox().expandTowards(look.scale(reach)).inflate(1), entity -> !entity.isSpectator() && entity.isPickable(), reach * reach);
        if (hit != null) {
            aimed = hit.getEntity() instanceof PartEntity<?> part ? part.getParent() : hit.getEntity();
        }
    }

    static void draw(RenderNameTagEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !isShown(mob)) {
            return;
        }
        Vec3 at = mob.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, mob.getViewYRot(event.getPartialTick()));
        if (at == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Font font = minecraft.font;
        String text = numbers(mob);
        float width = Math.max(MIN_WIDTH, font.width(text) + 6);
        float left = -width / 2;
        float fill = (width - 2) * Mth.clamp(mob.getHealth() / mob.getMaxHealth(), 0, 1);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        // No lugar do nome ou logo acima dele: mais baixo, chapéus e cabeças cobririam os números.
        pose.translate(at.x, at.y + (mob.hasCustomName() ? 0.81 : 0.52), at.z);
        pose.mulPose(minecraft.getEntityRenderDispatcher().cameraOrientation());
        pose.scale(0.025F, -0.025F, 0.025F);
        Matrix4f matrix = pose.last().pose();
        VertexConsumer buffer = event.getMultiBufferSource().getBuffer(RenderType.textBackground());
        quad(buffer, matrix, left, 0, width, HEIGHT, 0, 0xFF000000);
        quad(buffer, matrix, left + 1, 1, width - 2, HEIGHT - 2, 0.4F, Ui.PANEL_LIGHT);
        quad(buffer, matrix, left + 1, 1, fill, HEIGHT - 2, 0.8F, mob instanceof Enemy ? FOE : FRIEND);
        pose.translate(0, 0, 1.2F);
        font.drawInBatch8xOutline(Component.literal(text).getVisualOrderText(), -font.width(text) / 2F + 0.5F, 2, 0xFFFFFFFF, 0xFF000000,
                pose.last().pose(), event.getMultiBufferSource(), LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    private static boolean isShown(Mob mob) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!ClientConfig.HEALTH_NUMBERS.get() || minecraft.options.hideGui || Cinema.isActive() || minecraft.player == null || !mob.isAlive()
                || mob.isInvisibleTo(minecraft.player) || isInHiding(mob) || mob.getRootVehicle() == minecraft.player.getRootVehicle()
                || minecraft.getEntityRenderDispatcher().distanceToSqr(mob) > REACH * REACH) {
            return false;
        }
        // Quem tem barra de boss já mostra os números no alto da tela.
        // Mirar em um morador para conversar não mostra nada.
        boolean inSight = mob == aimed && (!(mob instanceof Person) || mob instanceof Enemy);
        return (inSight || mob.getHealth() < mob.getMaxHealth()) && !hasBossBar(mob);
    }

    /** A barra não pode entregar quem está de tocaia. */
    private static boolean isInHiding(Mob mob) {
        return mob instanceof Wild wild
                && (wild.isHidden() || wild.kind().body() == WildKind.Body.DUNE_SPIDER && !mob.isAggressive() && mob.getHealth() >= mob.getMaxHealth());
    }

    private static boolean hasBossBar(Mob mob) {
        for (BossBar bar : BOSS_BARS) {
            if (isAbout(bar.event, mob)) {
                return true;
            }
        }
        return false;
    }

    /** Guarda onde cada barra de boss vai ficar; os números vêm depois, por cima dela. */
    static void onBossBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        BOSS_BARS.add(new BossBar(event.getX(), event.getY(), event.getBossEvent()));
    }

    static void beginBossBars(GuiGraphics graphics, DeltaTracker delta) {
        BOSS_BARS.clear();
    }

    static void drawBossNumbers(GuiGraphics graphics, DeltaTracker delta) {
        if (!ClientConfig.HEALTH_NUMBERS.get()) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        for (BossBar bar : BOSS_BARS) {
            LivingEntity boss = owner(bar.event);
            if (boss != null) {
                String text = numbers(boss);
                int x = bar.x + 91 - font.width(text) / 2;
                int y = bar.y;
                for (int side = -1; side <= 1; side += 2) {
                    graphics.drawString(font, text, x + side, y, 0xFF000000, false);
                    graphics.drawString(font, text, x, y + side, 0xFF000000, false);
                }
                graphics.drawString(font, text, x, y, 0xFFFFFFFF, false);
            }
        }
    }

    /** A barra só traz o nome e a fração, então o dono é quem tem esse nome e a vida mais parecida com ela. */
    private static LivingEntity owner(BossEvent event) {
        LivingEntity best = null;
        float closest = Float.MAX_VALUE;
        for (Entity entity : Minecraft.getInstance().level.entitiesForRendering()) {
            if (entity instanceof Mob mob && isAbout(event, mob)) {
                float apart = Math.abs(mob.getHealth() / mob.getMaxHealth() - event.getProgress());
                if (apart < closest) {
                    closest = apart;
                    best = mob;
                }
            }
        }
        return best;
    }

    private static boolean isAbout(BossEvent event, Mob mob) {
        return event.getName().getString().equals(mob.getDisplayName().getString());
    }

    /** Arredonda para cima, como os corações: quem está vivo nunca mostra 0. */
    private static String numbers(LivingEntity entity) {
        return Mth.ceil(entity.getHealth()) + "/" + Mth.ceil(entity.getMaxHealth());
    }

    private static void quad(VertexConsumer buffer, Matrix4f matrix, float x, float y, float width, float height, float z, int color) {
        buffer.addVertex(matrix, x, y, z).setColor(color).setLight(LightTexture.FULL_BRIGHT);
        buffer.addVertex(matrix, x, y + height, z).setColor(color).setLight(LightTexture.FULL_BRIGHT);
        buffer.addVertex(matrix, x + width, y + height, z).setColor(color).setLight(LightTexture.FULL_BRIGHT);
        buffer.addVertex(matrix, x + width, y, z).setColor(color).setLight(LightTexture.FULL_BRIGHT);
    }
}
