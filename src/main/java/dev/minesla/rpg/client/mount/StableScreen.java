package dev.minesla.rpg.client.mount;

import dev.minesla.rpg.client.Ui;
import dev.minesla.rpg.client.UiButton;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.mount.Mount;
import dev.minesla.rpg.mount.MountKind;
import dev.minesla.rpg.mount.Stable;
import dev.minesla.rpg.mount.Stables;
import dev.minesla.rpg.mount.Steed;
import dev.minesla.rpg.network.MountActionPayload;
import dev.minesla.rpg.network.MountActionPayload.Action;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

/** O estábulo: a lista à esquerda e a montaria escolhida girando à direita. */
public final class StableScreen extends Screen {
    private static final int WIDTH = 340;
    private static final int HEIGHT = 234;
    private static final int LIST = 104;
    private static final int ROW = 15;
    private static final int PORTRAIT = 104;

    private final Map<MountKind, Mount> models = new EnumMap<>(MountKind.class);
    private @Nullable UUID shown;
    private @Nullable EditBox name;
    private boolean sure;
    private int left;
    private int top;

    public StableScreen() {
        super(Component.translatable("gui.minesla.stable"));
    }

    private Stable stable() {
        return Stables.get(minecraft.player);
    }

    private @Nullable Steed steed() {
        Steed found = shown == null ? null : stable().find(shown);
        return found != null ? found : stable().active();
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        int x = left + LIST + 14;
        int y = top + HEIGHT - 40;
        addRenderableWidget(new UiButton(x, y, 72, 16, Component.translatable("gui.minesla.stable.choose"),
                () -> send(Action.CHOOSE, ""), () -> steed() != null && steed() != stable().active()));
        addRenderableWidget(new UiButton(x + 76, y, 66, 16, Component.translatable(name == null ? "gui.minesla.stable.rename" : "gui.minesla.stable.save"),
                this::rename, () -> steed() != null));
        addRenderableWidget(new UiButton(x + 146, y, 66, 16, Component.translatable(sure ? "gui.minesla.stable.sure" : "gui.minesla.stable.release"),
                this::release, () -> steed() != null));
        if (name != null) {
            String text = name.getValue();
            name = new EditBox(font, x + 4, top + 12, WIDTH - LIST - 26, 14, Component.translatable("gui.minesla.stable.rename"));
            name.setMaxLength(Steed.MAX_NAME);
            name.setValue(text);
            addRenderableWidget(name);
            setInitialFocus(name);
        }
    }

    private void send(Action action, String text) {
        PacketDistributor.sendToServer(new MountActionPayload(action, steed().id(), text));
    }

    private void rename() {
        if (name == null) {
            name = new EditBox(font, 0, 0, Component.empty());
            name.setMaxLength(Steed.MAX_NAME);
            name.setValue(steed().name());
        } else {
            send(Action.RENAME, name.getValue());
            name = null;
        }
        rebuildWidgets();
    }

    /** O segundo clique é que solta. */
    private void release() {
        if (sure) {
            send(Action.RELEASE, "");
            shown = null;
            name = null;
        }
        sure = !sure;
        rebuildWidgets();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        List<Steed> steeds = stable().steeds();
        int row = Mth.floor((mouseY - top - 26) / ROW);
        if (mouseX >= left + 8 && mouseX < left + LIST && row >= 0 && row < steeds.size()) {
            shown = steeds.get(row).id();
            sure = false;
            name = null;
            rebuildWidgets();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (name != null && name.isFocused()) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                rename();
                return true;
            }
        } else if (ClientMounts.KEY.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        Ui.panel(graphics, left, top, WIDTH, HEIGHT);
        graphics.drawCenteredString(font, title, left + (LIST + 8) / 2, top + 11, Ui.GOLD);
        Steed steed = steed();
        int x = left + LIST + 14;
        if (steed == null) {
            int y = top + 80;
            for (FormattedCharSequence line : font.split(Component.translatable("gui.minesla.stable.empty"), WIDTH - LIST - 30)) {
                graphics.drawString(font, line, x, y, Ui.TEXT_DIM);
                y += 11;
            }
            return;
        }
        renderList(graphics, steed, mouseX, mouseY);
        renderSteed(graphics, steed, x, partialTick);
        graphics.drawCenteredString(font, Component.translatable("gui.minesla.stable.keys", ClientMounts.KEY.getTranslatedKeyMessage(),
                ClientMounts.ATTACK_KEY.getTranslatedKeyMessage()), left + WIDTH / 2, top + HEIGHT - 17, Ui.TEXT_DIM);
    }

    private void renderList(GuiGraphics graphics, Steed current, int mouseX, int mouseY) {
        int y = top + 26;
        Steed active = stable().active();
        for (Steed each : stable().steeds()) {
            boolean hovered = mouseX >= left + 8 && mouseX < left + LIST && mouseY >= y && mouseY < y + ROW;
            graphics.fill(left + 8, y, left + LIST, y + ROW - 1, each == current ? Ui.GOLD_DARK : hovered ? Ui.PANEL_LIGHT : Ui.PANEL_DEEP);
            graphics.fill(left + 8, y, left + 11, y + ROW - 1, 0xFF000000 | each.kind().country.color);
            String level = String.valueOf(each.level());
            graphics.drawString(font, level, left + LIST - 3 - font.width(level), y + 3, Ui.GOLD);
            fit(graphics, each.displayName(), left + 14, y + 3, LIST - 22 - font.width(level), each == active ? Ui.GREEN : Ui.TEXT);
            y += ROW;
        }
    }

    private void renderSteed(GuiGraphics graphics, Steed steed, int x, float partialTick) {
        int right = left + WIDTH - 10;
        MountKind kind = steed.kind();
        if (name == null) {
            graphics.drawString(font, steed.displayName(), x, top + 14, Ui.GOLD);
            boolean active = steed == stable().active();
            if (active) {
                Component used = Component.translatable("gui.minesla.stable.chosen");
                graphics.drawString(font, used, right - font.width(used), top + 14, Ui.GREEN);
            }
        }
        graphics.fill(x, top + 30, x + PORTRAIT, top + 134, Ui.PANEL_DEEP);
        graphics.renderOutline(x, top + 30, PORTRAIT, 104, Ui.GOLD_DARK);
        Mount model = models.computeIfAbsent(kind, key -> ModEntities.MOUNTS.get(key).get().create(minecraft.level));
        model.showAs(steed.level());
        model.tickCount = minecraft.player.tickCount;
        float turn = (minecraft.player.tickCount + partialTick) * 1.6F;
        graphics.enableScissor(x + 1, top + 31, x + PORTRAIT - 1, top + 133);
        InventoryScreen.renderEntityInInventory(graphics, x + PORTRAIT / 2F, top + 118, portraitScale(kind), new Vector3f(),
                new Quaternionf().rotationXYZ(-0.3F, 0, Mth.PI).rotateY(turn * Mth.DEG_TO_RAD), null, model);
        graphics.disableScissor();

        int text = x + PORTRAIT + 8;
        int y = top + 31;
        graphics.drawString(font, Component.translatable("gui.minesla.stable.level", steed.level()), text, y, Ui.TEXT);
        float progress = steed.level() >= Steed.MAX_LEVEL ? 1 : (float) steed.xp() / Steed.xpToNext(steed.level());
        Ui.bar(graphics, text, y + 11, right - text, 6, progress, Ui.XP);
        int next = Steed.nextForm(steed.level());
        Component[] lines = {
                Component.translatable("gui.minesla.stable.form", Steed.form(steed.level())),
                next == 0 ? Component.translatable("gui.minesla.stable.last") : Component.translatable("gui.minesla.stable.next", next),
                Component.translatable("gui.minesla.stable.speed", Mth.floor(kind.speed(steed.level()) + 0.5)),
                Component.translatable("gui.minesla.stable.health", Mth.ceil(kind.maxHealth(steed.level()) * steed.health()) + "/" + Mth.ceil(kind.maxHealth(steed.level()))),
                Component.translatable("gui.minesla.stable.power", Math.round(kind.power(steed.level()) * 100))};
        y += 22;
        for (Component line : lines) {
            fit(graphics, line, text, y, right - text, Ui.TEXT_DIM);
            y += 11;
        }
        int seconds = Mth.ceil((steed.rest() - minecraft.level.getGameTime()) / 20F);
        if (seconds > 0) {
            fit(graphics, Component.translatable("gui.minesla.stable.resting", seconds), text, y, right - text, 0xFFFF9A6A);
        }
        y = top + 138;
        graphics.drawString(font, kind.text("skill"), x, y, Ui.GOLD);
        y = paragraph(graphics, kind.text("skill.desc"), x, y + 10, right - x, Ui.TEXT_DIM);
        y = paragraph(graphics, kind.text("talent"), x, y, right - x, Ui.GREEN);
    }

    /** O tamanho em que cada uma cabe inteira no quadro, também de lado. */
    private static int portraitScale(MountKind kind) {
        return switch (kind) {
            case VOID_RAY, MAGMA_SALAMANDER -> 21;
            case MOON_STAG -> 23;
            default -> 27;
        };
    }

    static void fit(GuiGraphics graphics, Component line, int x, int y, int room, int color) {
        Font font = Minecraft.getInstance().font;
        float scale = Math.min(1, (float) room / Math.max(1, font.width(line)));
        graphics.pose().pushPose();
        graphics.pose().translate(x, y + (1 - scale) * 4, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, line, 0, 0, color);
        graphics.pose().popPose();
    }

    private int paragraph(GuiGraphics graphics, Component text, int x, int y, int room, int color) {
        for (FormattedCharSequence line : font.split(text, room)) {
            graphics.drawString(font, line, x, y, color);
            y += 10;
        }
        return y;
    }
}
