package dev.minesla.rpg.client.bestiary;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.minesla.rpg.artifact.ArtifactStat;
import dev.minesla.rpg.bestiary.Bestiary;
import dev.minesla.rpg.bestiary.Chapter;
import dev.minesla.rpg.bestiary.Creature;
import dev.minesla.rpg.bestiary.Creature.Stage;
import dev.minesla.rpg.bestiary.Drop;
import dev.minesla.rpg.bestiary.Hunting;
import dev.minesla.rpg.bestiary.Weakness;
import dev.minesla.rpg.boss.AstralSerpent;
import dev.minesla.rpg.boss.BossEntity;
import dev.minesla.rpg.client.Ui;
import dev.minesla.rpg.entity.ModEntities;
import dev.minesla.rpg.mob.DungeonMob;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** À esquerda, os capítulos e as criaturas; à direita, a página da escolhida, que se escreve conforme o jogador mata. */
public final class BestiaryScreen extends Screen {
    private static final int WIDTH = 350;
    private static final int HEIGHT = 236;
    private static final int TABS_TOP = 24;
    private static final int TAB = 20;
    private static final int LIST_LEFT = 32;
    private static final int LIST_RIGHT = 152;
    private static final int LIST_TOP = 38;
    private static final int ROW = 17;
    private static final int ROWS = 11;
    private static final int PAGE = 160;
    private static final int PICTURE = 72;
    private static final int DROPS_IN_ROW = 9;

    /** Raio da Serpente Astral enrolada na página dela. */
    private static final float COIL = 3.8F;

    /** Criaturas bem maiores que a caixa em que levam golpes. */
    private static final Map<EntityType<?>, Float> SHRUNK = Map.of(EntityType.GHAST, 0.55F, EntityType.ELDER_GUARDIAN, 0.55F, EntityType.RAVAGER, 0.75F,
            EntityType.HOGLIN, 0.75F, ModEntities.VOID_DRAGON.get(), 0.5F);

    /** O livro abre onde foi fechado. */
    private static Chapter chapter = Chapter.OVERWORLD;
    private static final Map<Chapter, EntityType<?>> CHOSEN = new HashMap<>();

    private final Map<EntityType<?>, List<Drop>> drops;
    private final Map<Chapter, List<EntityType<?>>> pages = Bestiary.pages();
    private final Map<EntityType<?>, LivingEntity> models = new HashMap<>();
    private int left;
    private int top;
    private int scroll;
    private boolean dragging;

    private BestiaryScreen(Map<EntityType<?>, List<Drop>> drops) {
        super(Component.translatable("item.minesla.bestiary"));
        this.drops = drops;
    }

    public static void open(Map<EntityType<?>, List<Drop>> drops) {
        Minecraft.getInstance().setScreen(new BestiaryScreen(drops));
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1));
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        reveal();
    }

    /** Vai direto para a página de uma criatura. */
    public void show(EntityType<?> type) {
        Creature creature = Creature.of(type);
        if (creature != null) {
            chapter = creature.chapter();
            CHOSEN.put(chapter, type);
            reveal();
        }
    }

    private Bestiary bestiary() {
        return Bestiary.get(minecraft.player);
    }

    private List<EntityType<?>> list() {
        return pages.get(chapter);
    }

    private @Nullable EntityType<?> chosen() {
        return CHOSEN.getOrDefault(chapter, list().isEmpty() ? null : list().getFirst());
    }

    private int maxScroll() {
        return Math.max(0, list().size() - ROWS);
    }

    /** Rola até a criatura escolhida aparecer. */
    private void reveal() {
        int index = Math.max(0, list().indexOf(chosen()));
        scroll = Math.clamp(scroll, Math.max(0, index - ROWS + 1), Math.min(index, maxScroll()));
    }

    @Override
    public void tick() {
        // Fora do mundo ninguém conta o tempo da criatura, e as animações dependem dele.
        models.values().forEach(model -> model.tickCount++);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        Ui.panel(graphics, left, top, WIDTH, HEIGHT);
        graphics.drawString(font, title, left + 10, top + 9, Ui.GOLD);
        tabs(graphics, mouseX, mouseY);
        list(graphics, mouseX, mouseY);
        EntityType<?> type = chosen();
        if (type != null) {
            page(graphics, type, mouseX, mouseY);
        }
    }

    private void tabs(GuiGraphics graphics, int mouseX, int mouseY) {
        for (Chapter each : Chapter.values()) {
            int x = left + 8;
            int y = top + TABS_TOP + each.ordinal() * TAB;
            boolean hovered = isIn(mouseX, mouseY, x, y, 20, TAB - 1);
            graphics.fill(x, y, x + 20, y + TAB - 1, hovered || each == chapter ? Ui.PANEL_LIGHT : Ui.PANEL_DEEP);
            boolean complete = bestiary().isComplete(pages.get(each));
            if (each == chapter || complete) {
                graphics.renderOutline(x, y, 20, TAB - 1, each == chapter ? Ui.GOLD : Ui.GREEN);
            }
            graphics.renderItem(each.icon(), x + 2, y + 1);
            if (hovered) {
                setTooltipForNextRenderPass(font.split(CommonComponents.joinLines(each.displayName(),
                        Component.translatable(complete ? "gui.minesla.bestiary.chapter_done" : "gui.minesla.bestiary.chapter_bonus", Hunting.CHAPTER_PERCENT)
                                .withColor(complete ? Ui.GREEN : Ui.TEXT_DIM)), 180));
            }
        }
    }

    private void list(GuiGraphics graphics, int mouseX, int mouseY) {
        Bestiary bestiary = bestiary();
        int x = left + LIST_LEFT;
        String count = list().stream().filter(bestiary::isComplete).count() + "/" + list().size();
        int countLeft = left + LIST_RIGHT - font.width(count);
        graphics.drawString(font, count, countLeft, top + 26, bestiary.isComplete(list()) ? Ui.GREEN : Ui.TEXT_DIM);
        fitted(graphics, chapter.displayName(), x, top + 26, countLeft - x - 4, Ui.TEXT);
        boolean bar = maxScroll() > 0;
        int right = left + LIST_RIGHT - (bar ? 6 : 0);
        for (int i = 0; i < ROWS && scroll + i < list().size(); i++) {
            EntityType<?> type = list().get(scroll + i);
            Creature creature = Creature.of(type);
            Stage stage = bestiary.stage(type);
            int y = top + LIST_TOP + i * ROW;
            boolean hovered = isIn(mouseX, mouseY, x, y, right - x, ROW - 1);
            graphics.fill(x, y, right, y + ROW - 1, hovered ? Ui.PANEL_LIGHT : Ui.PANEL_DEEP);
            if (type == chosen()) {
                graphics.renderOutline(x, y, right - x, ROW - 1, Ui.GOLD);
            }
            boolean complete = stage == Stage.COMPLETE;
            fitted(graphics, stage == Stage.UNKNOWN ? Component.literal("???") : type.getDescription(), x + 4, y + 3, right - x - 8,
                    complete ? Ui.GREEN : stage == Stage.UNKNOWN ? Ui.TEXT_DIM : Ui.TEXT);
            int filled = Math.round((right - x - 8) * Math.min(1, bestiary.kills(type) / (float) creature.kills()));
            graphics.fill(x + 4, y + ROW - 4, right - 4, y + ROW - 3, 0xFF3A3450);
            graphics.fill(x + 4, y + ROW - 4, x + 4 + filled, y + ROW - 3, complete ? Ui.GREEN : Ui.GOLD);
        }
        if (bar) {
            int height = ROWS * ROW - 1;
            int thumb = height * ROWS / list().size();
            int y = top + LIST_TOP + (height - thumb) * scroll / maxScroll();
            graphics.fill(left + LIST_RIGHT - 4, top + LIST_TOP, left + LIST_RIGHT, top + LIST_TOP + height, Ui.PANEL_DEEP);
            graphics.fill(left + LIST_RIGHT - 4, y, left + LIST_RIGHT, y + thumb, Ui.GOLD_DARK);
        }
    }

    private void page(GuiGraphics graphics, EntityType<?> type, int mouseX, int mouseY) {
        Creature creature = Creature.of(type);
        int kills = bestiary().kills(type);
        Stage stage = creature.stage(kills);
        boolean known = stage != Stage.UNKNOWN;
        int x = left + PAGE;
        int right = left + WIDTH - 9;
        int y = top + 9;
        // Claro o bastante para as criaturas pretas e as sombras aparecerem.
        graphics.fillGradient(x, y, right, y + PICTURE, 0xFF57507A, 0xFF241E38);
        graphics.renderOutline(x, y, right - x, PICTURE, Ui.GOLD_DARK);
        picture(graphics, type, x + 1, y + 1, right - 1, y + PICTURE - 1, known);
        y += PICTURE + 5;

        String count = kills + "/" + creature.kills();
        graphics.drawString(font, count, right - font.width(count), y, stage == Stage.COMPLETE ? Ui.GREEN : Ui.TEXT_DIM);
        fitted(graphics, known ? type.getDescription() : Component.literal("???"), x, y, right - x - font.width(count) - 6, Ui.GOLD);
        Ui.bar(graphics, x, y + 11, right - x, 6, kills / (float) creature.kills(), stage == Stage.COMPLETE ? Ui.GREEN : Ui.GOLD);
        y += 21;
        if (!known) {
            wrapped(graphics, Component.translatable("gui.minesla.bestiary.unknown"), x, y, right - x, 4, Ui.TEXT_DIM);
            return;
        }
        graphics.drawString(font, vitals(type), x, y, Ui.TEXT);
        String story = type.getDescriptionId() + ".bestiary";
        if (I18n.exists(story)) {
            wrapped(graphics, Component.translatable(story), x, y + 11, right - x, 3, Ui.TEXT_DIM);
        }
        y += 45;

        boolean open = stage.compareTo(Stage.WEAKNESSES) >= 0;
        graphics.drawString(font, Component.translatable("gui.minesla.bestiary.weaknesses"), x, y + 4, Ui.GOLD);
        if (!open) {
            locked(graphics, creature, Stage.WEAKNESSES, kills, x + 58, y + 4, right);
        } else {
            int at = x + 58;
            for (Weakness weakness : creature.weaknesses()) {
                graphics.blit(weakness.icon(), at, y, 0, 0, 16, 16, 16, 16);
                if (isIn(mouseX, mouseY, at, y, 16, 16)) {
                    setTooltipForNextRenderPass(font.split(CommonComponents.joinLines(weakness.displayName(), weakness.description().copy().withColor(Ui.TEXT_DIM),
                            Component.translatable("gui.minesla.bestiary.weakness_bonus", Hunting.percent(Hunting.weakness(type))).withColor(Ui.GREEN)), 180));
                }
                at += 20;
            }
        }
        y += 18;

        open = stage.compareTo(Stage.DROPS) >= 0;
        graphics.drawString(font, Component.translatable("gui.minesla.bestiary.drops"), x, y + 4, Ui.GOLD);
        if (!open) {
            locked(graphics, creature, Stage.DROPS, kills, x + 58, y + 4, right);
        } else {
            drops(graphics, drops.get(type), x, y + 15, right, mouseX, mouseY);
        }
        Component bonus = Component.translatable("gui.minesla.bestiary.bonus", Hunting.percent(Hunting.MASTERY));
        fitted(graphics, bonus, x, top + HEIGHT - 15, right - x, stage == Stage.COMPLETE ? Ui.GREEN : Ui.TEXT_DIM);
    }

    private void locked(GuiGraphics graphics, Creature creature, Stage stage, int kills, int x, int y, int right) {
        fitted(graphics, Component.translatable("gui.minesla.bestiary.locked", creature.needed(stage) - kills), x, y, right - x, Ui.TEXT_DIM);
    }

    private void drops(GuiGraphics graphics, @Nullable List<Drop> found, int x, int y, int right, int mouseX, int mouseY) {
        if (found == null) {
            // A página avançou com o livro aberto.
            fitted(graphics, Component.translatable("gui.minesla.bestiary.reopen"), x + 58, y - 11, right - x - 58, Ui.TEXT_DIM);
            return;
        }
        if (found.isEmpty()) {
            fitted(graphics, Component.translatable("gui.minesla.bestiary.no_drops"), x + 58, y - 11, right - x - 58, Ui.TEXT_DIM);
            return;
        }
        for (int i = 0; i < Math.min(found.size(), DROPS_IN_ROW * 2); i++) {
            Drop drop = found.get(i);
            ItemStack stack = drop.item().getDefaultInstance();
            int at = x + i % DROPS_IN_ROW * 20;
            int row = y + i / DROPS_IN_ROW * 18;
            graphics.fill(at, row, at + 18, row + 17, Ui.PANEL_DEEP);
            graphics.renderItem(stack, at + 1, row);
            if (isIn(mouseX, mouseY, at, row, 18, 17)) {
                Component amount = Component.translatable("gui.minesla.bestiary.drop", drop.min() == drop.max() ? String.valueOf(drop.max()) : drop.min() + "-" + drop.max(),
                        ArtifactStat.number(drop.chance() * 100));
                setTooltipForNextRenderPass(font.split(CommonComponents.joinLines(stack.getHoverName(), amount.copy().withColor(Ui.TEXT_DIM)), 180));
            }
        }
    }

    /** Vida e ataque de base, antes de crescerem com o nível de quem luta. */
    private static Component vitals(EntityType<?> type) {
        @SuppressWarnings("unchecked")
        AttributeSupplier base = DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) type);
        String health = ArtifactStat.number(base.getValue(Attributes.MAX_HEALTH));
        double attack = base.hasAttribute(Attributes.ATTACK_DAMAGE) ? base.getValue(Attributes.ATTACK_DAMAGE) : 0;
        return attack > 0 ? Component.translatable("gui.minesla.bestiary.vitals", health, ArtifactStat.number(attack))
                : Component.translatable("gui.minesla.bestiary.health", health);
    }

    /** A criatura girando devagar; quem ainda não foi vencida é só uma sombra. */
    private void picture(GuiGraphics graphics, EntityType<?> type, int x0, int y0, int x1, int y1, boolean known) {
        LivingEntity model = models.computeIfAbsent(type, this::model);
        if (model == null) {
            return;
        }
        float wide = model instanceof AstralSerpent ? COIL * 2 + 4 : model.getBbWidth() * 1.7F;
        float size = Math.min((y1 - y0 - 20) / model.getBbHeight(), (x1 - x0 - 50) / wide) * SHRUNK.getOrDefault(type, 1F);
        size = Math.min(size, 46);
        float turn = (Util.getMillis() % 12_000) / 12_000F * Mth.TWO_PI;
        Quaternionf pose = new Quaternionf().rotationZ((float) Math.PI).rotateX(-0.15F).rotateY(turn + (float) Math.PI);
        // A serpente é medida a partir da cabeça, que fica na borda do círculo.
        Vector3f middle = pose.transform(model instanceof AstralSerpent ? new Vector3f(0, 1.6F, -COIL) : new Vector3f(0, model.getBbHeight() / 2, 0));
        graphics.enableScissor(x0, y0, x1, y1);
        graphics.flush();
        if (!known) {
            RenderSystem.setShaderColor(0, 0, 0, 1);
        }
        InventoryScreen.renderEntityInInventory(graphics, (x0 + x1) / 2F, (y0 + y1) / 2F, size, middle.negate(), pose, null, model);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        graphics.disableScissor();
    }

    private @Nullable LivingEntity model(EntityType<?> type) {
        Entity entity = type.create(minecraft.level);
        if (entity instanceof DungeonMob || entity instanceof BossEntity) {
            // Sem isto ficariam saindo do chão para sempre, porque só o servidor encerra a chegada deles.
            CompoundTag arrived = new CompoundTag();
            arrived.putInt("Spawning", 0);
            arrived.putInt("Phase", 1);
            arrived.putInt("Intro", 0);
            ((Mob) entity).readAdditionalSaveData(arrived);
        }
        if (entity instanceof AstralSerpent serpent) {
            serpent.coil(COIL);
        }
        return entity instanceof LivingEntity living ? living : null;
    }

    private static boolean isIn(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    private void wrapped(GuiGraphics graphics, Component text, int x, int y, int width, int lines, int color) {
        List<FormattedCharSequence> split = font.split(text, width);
        for (int i = 0; i < Math.min(lines, split.size()); i++) {
            graphics.drawString(font, split.get(i), x, y + i * 10, color);
        }
    }

    /** Um texto comprido encolhe até caber. */
    private void fitted(GuiGraphics graphics, Component text, int x, int y, int width, int color) {
        float scale = Math.min(1, width / (float) Math.max(1, font.width(text)));
        graphics.pose().pushPose();
        graphics.pose().translate(x, y + 4 * (1 - scale), 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, text, 0, 0, color);
        graphics.pose().popPose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (Chapter each : Chapter.values()) {
            if (isIn(mouseX, mouseY, left + 8, top + TABS_TOP + each.ordinal() * TAB, 20, TAB - 1)) {
                chapter = each;
                scroll = 0;
                reveal();
                click();
                return true;
            }
        }
        if (maxScroll() > 0 && isIn(mouseX, mouseY, left + LIST_RIGHT - 5, top + LIST_TOP, 6, ROWS * ROW)) {
            dragging = true;
            return drag(mouseY);
        }
        int row = (int) Math.floor((mouseY - top - LIST_TOP) / ROW);
        if (mouseX >= left + LIST_LEFT && mouseX < left + LIST_RIGHT && row >= 0 && row < ROWS && scroll + row < list().size()) {
            CHOSEN.put(chapter, list().get(scroll + row));
            click();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.2F, 0.5F));
    }

    private boolean drag(double mouseY) {
        scroll = Math.clamp(Math.round((mouseY - top - LIST_TOP) / (ROWS * ROW) * maxScroll()), 0, maxScroll());
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return dragging ? drag(mouseY) : super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll = Math.clamp(scroll - (int) Math.signum(scrollY), 0, maxScroll());
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (minecraft.options.keyInventory.matches(key, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
