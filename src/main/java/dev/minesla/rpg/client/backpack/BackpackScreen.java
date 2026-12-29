package dev.minesla.rpg.client.backpack;

import dev.minesla.rpg.backpack.BackpackItem;
import dev.minesla.rpg.backpack.BackpackMenu;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.lwjgl.glfw.GLFW;

/** Usa o desenho dos baús do jogo, que packs de textura já sabem trocar. */
public final class BackpackScreen extends AbstractContainerScreen<BackpackMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final int ARROW = 20;

    private final Inventory inventory;
    private Button previous;
    private Button next;
    private List<Integer> slots = List.of();

    public BackpackScreen(BackpackMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.inventory = inventory;
        imageHeight = 114 + menu.rows() * 18;
        inventoryLabelY = imageHeight - 94;
    }

    /** As setas ficam no meio da altura, que é o mesmo lugar para mochilas de qualquer tamanho. */
    @Override
    protected void init() {
        super.init();
        previous = arrow("<", BackpackMenu.PREVIOUS, leftPos - ARROW - 4);
        next = arrow(">", BackpackMenu.NEXT, leftPos + imageWidth + 4);
        slots = List.of();
        updateArrows();
    }

    private Button arrow(String text, int button, int x) {
        return addRenderableWidget(Button.builder(Component.literal(text), pressed -> turn(button))
                .bounds(x, (height - ARROW) / 2, ARROW, ARROW).build());
    }

    private void turn(int button) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateArrows();
    }

    private void updateArrows() {
        List<Integer> now = BackpackItem.slots(inventory);
        if (now.equals(slots)) {
            return;
        }
        slots = now;
        previous.visible = next.visible = slots.size() > 1;
        previous.setTooltip(Tooltip.create(inventory.getItem(menu.neighbor(BackpackMenu.PREVIOUS)).getHoverName()));
        next.setTooltip(Tooltip.create(inventory.getItem(menu.neighbor(BackpackMenu.NEXT)).getHoverName()));
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (slots.size() > 1 && (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT)) {
            turn(key == GLFW.GLFW_KEY_LEFT ? BackpackMenu.PREVIOUS : BackpackMenu.NEXT);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    /** As setas ficam fora da janela, e clicar nelas com um item no cursor não pode jogá-lo no chão. */
    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
        return !previous.isMouseOver(mouseX, mouseY) && !next.isMouseOver(mouseX, mouseY) && super.hasClickedOutside(mouseX, mouseY, left, top, button);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        if (slots.size() > 1) {
            String page = slots.indexOf(menu.backpackSlot()) + 1 + "/" + slots.size();
            graphics.drawString(font, page, imageWidth - 8 - font.width(page), titleLabelY, 0x404040, false);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int slots = menu.rows() * 18 + 17;
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, slots);
        graphics.blit(TEXTURE, leftPos, topPos + slots, 0, 126, imageWidth, 96);
    }
}
