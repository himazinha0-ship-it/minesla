package dev.minesla.rpg.client.atlas;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.client.Ui;
import dev.minesla.rpg.client.UiButton;
import dev.minesla.rpg.kingdom.KingdomEvents;
import dev.minesla.rpg.kingdom.atlas.Discoveries;
import dev.minesla.rpg.kingdom.city.CityPlan;
import dev.minesla.rpg.kingdom.world.Country;
import dev.minesla.rpg.kingdom.world.Site;
import dev.minesla.rpg.registry.ModAttachments;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec2;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

/** O Atlas do Viajante: o mundo inteiro em uma tela, com zoom. Cinza é onde o jogador nunca foi. */
public final class AtlasScreen extends Screen {
    private static final ResourceLocation ICONS = Minesla.id("textures/gui/atlas_icons.png");
    private static final int UNKNOWN = 0xFF55555E;
    private static final int OUTSIDE = 0xFF100D19;
    private static final int LABEL = 0xA8100D19;
    private static final int QUARTER_COLOR = 0xD8B8FF;
    private static final int DUNGEON_COLOR = 0xFF7A6A;
    private static final int CITY_COLOR = 0xF1ECE0;
    private static final int CAPITAL_COLOR = 0xFFD257;
    private static final int GUILD_COLOR = 0x8FE388;
    private static final int CASTLE_COLOR = 0xFFB057;
    private static final int PLAYER_COLOR = 0x7FF0FF;
    private static final double FIRST_SCALE = 4;
    private static final double ZOOM_STEP = 1.25;
    private static final int MARGIN = 6;
    private static final int HEADER = 20;
    private static final int ROW = 12;
    /** A partir de quantas unidades de tela por bairro os nomes deles aparecem. */
    private static final double QUARTER_LABELS = 60;
    /** A partir de quantas unidades de tela por cidade aparecem os lugares de dentro dela. */
    private static final int INSIDE_MARKS = 70;
    private static final List<ResourceKey<Level>> DIMENSIONS = List.of(Level.OVERWORLD, Level.NETHER, Level.END);

    /** @param rank quem tem o menor fica com o lugar quando dois não cabem */
    private record Mark(Component name, double x, double z, int color, AtlasIcon icon, int rank, boolean labeled) {}

    private final AtlasTextures textures = new AtlasTextures();
    private ResourceKey<Level> dimension;
    private MapView view;
    private boolean dragging;
    private List<Component> legend = List.of();
    private int legendWidth;
    private boolean twoRows;

    public AtlasScreen() {
        super(Component.translatable("item.minesla.traveler_atlas"));
        dimension = Minecraft.getInstance().level.dimension();
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new AtlasScreen());
    }

    /** Leva o mapa até um ponto. {@code scale} é quantos blocos cabem em cada unidade da tela. */
    public void show(ResourceKey<Level> where, double x, double z, double scale) {
        if (where != dimension) {
            dimension = where;
            view = null;
            rebuildWidgets();
        }
        view.show(x, z, scale);
    }

    @Override
    protected void init() {
        legend = List.of(Component.translatable("gui.minesla.atlas.capital"), Component.translatable("gui.minesla.atlas.city"),
                Component.translatable("gui.minesla.atlas.quarter"), Component.translatable("gui.minesla.atlas.guild"),
                Component.translatable("gui.minesla.atlas.castle"), Component.translatable("gui.minesla.atlas.dungeon"));
        legendWidth = legend.stream().mapToInt(text -> font.width(text) + AtlasIcon.SIZE + 10).sum() - 7;
        twoRows = legendWidth + 210 > width - 2 * MARGIN;
        int footer = (twoRows ? 2 : 1) * ROW + 5;
        double x = view != null ? view.centerX() : here() ? minecraft.player.getX() : 0;
        double z = view != null ? view.centerZ() : here() ? minecraft.player.getZ() : 0;
        view = new MapView(MARGIN + 4, MARGIN + HEADER, width - 2 * MARGIN - 8, height - 2 * MARGIN - HEADER - footer,
                Math.min(minecraft.level.getWorldBorder().getSize(), KingdomEvents.WORLD_SIZE), x, z, view != null ? view.scale() : FIRST_SCALE);
        int right = width - MARGIN - 4;
        right = button(right, Component.translatable("gui.minesla.atlas.me"), this::centerOnPlayer, true);
        for (ResourceKey<Level> each : DIMENSIONS.reversed()) {
            right = button(right, Component.translatable("gui.minesla.atlas." + each.location().getPath()),
                    () -> show(each, each == playerDimension() ? minecraft.player.getX() : 0, each == playerDimension() ? minecraft.player.getZ() : 0,
                            view.scale()), each != dimension);
        }
    }

    private int button(int right, Component label, Runnable action, boolean enabled) {
        int wide = font.width(label) + 10;
        addRenderableWidget(new UiButton(right - wide, MARGIN + 3, wide, 14, label, action, () -> enabled));
        return right - wide - 3;
    }

    private ResourceKey<Level> playerDimension() {
        return minecraft.level.dimension();
    }

    private boolean here() {
        return dimension == playerDimension();
    }

    private void centerOnPlayer() {
        show(playerDimension(), minecraft.player.getX(), minecraft.player.getZ(), Math.min(view.scale(), FIRST_SCALE * 4));
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Sem o desfoque do jogo atrás: ele pesa, e o mapa cobre quase tudo.
        textures.update();
        graphics.fill(0, 0, width, height, 0xA0000000);
        Ui.panel(graphics, MARGIN, MARGIN, width - 2 * MARGIN, height - 2 * MARGIN);
        graphics.drawString(font, title, MARGIN + 8, MARGIN + 6, Ui.GOLD);
        graphics.enableScissor(view.left, view.top, view.left + view.width, view.top + view.height);
        boolean countries = dimension == Level.OVERWORLD && !sites().isEmpty();
        renderLand(graphics, countries);
        List<Mark> marks = marks();
        Mark hovered = renderMarks(graphics, marks, mouseX, mouseY, countries, partialTick);
        graphics.disableScissor();
        graphics.renderOutline(view.left - 1, view.top - 1, view.width + 2, view.height + 2, Ui.GOLD_DARK);
        renderFooter(graphics, mouseX, mouseY, countries);
        if (hovered != null) {
            setTooltipForNextRenderPass(List.of(hovered.name.getVisualOrderText(),
                    Component.translatable("gui.minesla.atlas.position", Mth.floor(hovered.x), Mth.floor(hovered.z))
                            .withColor(Ui.TEXT_DIM & 0xFFFFFF).getVisualOrderText()));
        }
    }

    private void renderLand(GuiGraphics graphics, boolean countries) {
        double half = Math.min(minecraft.level.getWorldBorder().getSize(), KingdomEvents.WORLD_SIZE) / 2;
        graphics.fill(view.left, view.top, view.left + view.width, view.top + view.height, OUTSIDE);
        graphics.flush();
        Matrix4f pose = graphics.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder quads = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float left = (float) view.screenX(-half);
        float right = (float) view.screenX(half);
        float top = (float) view.screenY(-half);
        float bottom = (float) view.screenY(half);
        quads.addVertex(pose, left, top, 0).setColor(UNKNOWN);
        quads.addVertex(pose, left, bottom, 0).setColor(UNKNOWN);
        quads.addVertex(pose, right, bottom, 0).setColor(UNKNOWN);
        quads.addVertex(pose, right, top, 0).setColor(UNKNOWN);
        BufferUploader.drawWithShader(quads.buildOrThrow());
        if (countries) {
            for (Country country : Country.LANDS) {
                fillCountry(pose, country, half);
            }
        }
        renderTiles(pose);
        if (countries) {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            for (Country country : Country.LANDS) {
                outlineCountry(pose, country, half);
            }
        }
        RenderSystem.enableCull();
    }

    private void renderTiles(Matrix4f pose) {
        int level = view.level(minecraft.getWindow().getGuiScale());
        int span = AtlasTiles.span(level);
        String name = dimension.location().toString();
        int firstX = Mth.floor(view.worldX(view.left) / span);
        int lastX = Mth.floor(view.worldX(view.left + view.width) / span);
        int firstZ = Mth.floor(view.worldZ(view.top) / span);
        int lastZ = Mth.floor(view.worldZ(view.top + view.height) / span);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        for (int z = firstZ; z <= lastZ; z++) {
            for (int x = firstX; x <= lastX; x++) {
                int texture = textures.get(new AtlasTiles.Key(name, level, x, z));
                if (texture == 0) {
                    continue;
                }
                float x0 = (float) view.screenX((double) x * span);
                float x1 = (float) view.screenX((x + 1.0) * span);
                float y0 = (float) view.screenY((double) z * span);
                float y1 = (float) view.screenY((z + 1.0) * span);
                RenderSystem.setShaderTexture(0, texture);
                BufferBuilder quad = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
                quad.addVertex(pose, x0, y0, 0).setUv(0, 0);
                quad.addVertex(pose, x0, y1, 0).setUv(0, 1);
                quad.addVertex(pose, x1, y1, 0).setUv(1, 1);
                quad.addVertex(pose, x1, y0, 0).setUv(1, 0);
                BufferUploader.drawWithShader(quad.buildOrThrow());
            }
        }
    }

    private static final int ARC = 24;
    /** Quanto um país se abre para cada lado no ponto em que encontra a região central. */
    private static final double ARC_SIDE = (Math.sqrt(2.0 * Country.NEUTRAL_RADIUS * Country.NEUTRAL_RADIUS
            - Country.HALF_STRIP * Country.HALF_STRIP) - Country.HALF_STRIP) / 2;

    /** Um ponto do arco que separa o país da região central, já na tela; {@code index} vai de 0 a {@link #ARC}. */
    private Vec2 arc(Country country, int index) {
        double side = Math.asin(ARC_SIDE / Country.NEUTRAL_RADIUS) * (2.0 * index / ARC - 1);
        return at(country, Math.sin(side) * Country.NEUTRAL_RADIUS, Math.cos(side) * Country.NEUTRAL_RADIUS);
    }

    private Vec2 at(Country country, double side, double forward) {
        return new Vec2((float) view.screenX(forward * country.dirX + side * country.dirZ),
                (float) view.screenY(forward * country.dirZ + side * country.dirX));
    }

    private void fillCountry(Matrix4f pose, Country country, double half) {
        int color = 0x50000000 | country.color;
        BufferBuilder strip = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i <= ARC; i++) {
            Vec2 inner = arc(country, i);
            Vec2 outer = at(country, (half - Country.HALF_STRIP) * (2.0 * i / ARC - 1), half);
            strip.addVertex(pose, inner.x, inner.y, 0).setColor(color);
            strip.addVertex(pose, outer.x, outer.y, 0).setColor(color);
        }
        BufferUploader.drawWithShader(strip.buildOrThrow());
    }

    private void outlineCountry(Matrix4f pose, Country country, double half) {
        int color = 0xFF000000 | country.color;
        BufferBuilder quads = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < ARC; i++) {
            line(quads, pose, arc(country, i), arc(country, i + 1), color);
        }
        line(quads, pose, arc(country, 0), at(country, Country.HALF_STRIP - half, half), color);
        line(quads, pose, arc(country, ARC), at(country, half - Country.HALF_STRIP, half), color);
        BufferUploader.drawWithShader(quads.buildOrThrow());
    }

    private static void line(BufferBuilder quads, Matrix4f pose, Vec2 from, Vec2 to, int color) {
        float dx = to.x - from.x;
        float dy = to.y - from.y;
        float length = Math.max(0.001F, Mth.sqrt(dx * dx + dy * dy));
        float sideX = -dy / length * 0.6F;
        float sideY = dx / length * 0.6F;
        quads.addVertex(pose, from.x + sideX, from.y + sideY, 0).setColor(color);
        quads.addVertex(pose, from.x - sideX, from.y - sideY, 0).setColor(color);
        quads.addVertex(pose, to.x - sideX, to.y - sideY, 0).setColor(color);
        quads.addVertex(pose, to.x + sideX, to.y + sideY, 0).setColor(color);
    }

    /** As cidades da dimensão aberta. */
    private List<Site> sites() {
        return AtlasRecorder.sites().stream().filter(site -> site.country().dimension == dimension).toList();
    }

    /** Tudo o que tem marca nesta dimensão, do mais importante para o menos. */
    private List<Mark> marks() {
        List<Mark> marks = new ArrayList<>();
        for (AtlasMarkers.Marker marker : AtlasMarkers.in(dimension)) {
            marks.add(new Mark(marker.name(), marker.x(), marker.z(), marker.color(), marker.icon(), 1, true));
        }
        Discoveries known = minecraft.player.getData(ModAttachments.DISCOVERIES);
        for (Site site : sites()) {
            Discoveries.City city = Discoveries.City.of(site);
            boolean inside = site.size() / view.scale() >= INSIDE_MARKS;
            if (inside && (site.isCapital() || known.cities().contains(city))) {
                Vec2 guild = CityPlan.guildDoor(site);
                marks.add(new Mark(Component.translatable("gui.minesla.atlas.guild"), guild.x, guild.y, GUILD_COLOR, AtlasIcon.GUILD, 1, true));
            }
            // A guilda fica no meio da cidade: quando ela aparece, a marca da cidade sobe para o portão do norte.
            double z = inside ? site.minZ() : site.z();
            if (site.isCapital()) {
                marks.add(new Mark(site.displayName(), site.x(), z, CAPITAL_COLOR, AtlasIcon.CAPITAL, 0, true));
                if (inside) {
                    Vec2 castle = CityPlan.castleGate(site);
                    marks.add(new Mark(Component.translatable("gui.minesla.atlas.castle"), castle.x, castle.y, CASTLE_COLOR, AtlasIcon.CASTLE, 1, true));
                }
                boolean close = site.size() / 4.0 / view.scale() >= QUARTER_LABELS;
                if (inside) {
                    for (Discoveries.Quarter quarter : known.quarters()) {
                        Vec2 center = quarter.country() == city.country() ? quarter.district().center(site) : null;
                        if (center != null) {
                            marks.add(new Mark(quarter.district().displayName(site.country()), center.x, center.y, QUARTER_COLOR, AtlasIcon.QUARTER, 4, close));
                        }
                    }
                }
            } else if (known.cities().contains(city)) {
                marks.add(new Mark(site.displayName(), site.x(), z, CITY_COLOR, AtlasIcon.CITY, 2, true));
            }
        }
        for (Discoveries.Dungeon dungeon : known.dungeons()) {
            if (dungeon.dimension() == dimension) {
                marks.add(new Mark(dungeon.theme().displayName(), dungeon.x(), dungeon.z(), DUNGEON_COLOR, AtlasIcon.DUNGEON, 3, true));
            }
        }
        marks.sort(Comparator.comparingInt(Mark::rank));
        return marks;
    }

    /** Desenha marcas e nomes sem amontoar: o que não couber fica de fora até aproximar. Devolve a marca embaixo do mouse. */
    private Mark renderMarks(GuiGraphics graphics, List<Mark> marks, int mouseX, int mouseY, boolean countries, float partialTick) {
        renderCityWalls(graphics);
        List<Mark> shown = new ArrayList<>();
        List<int[]> taken = new ArrayList<>();
        for (Mark mark : marks) {
            int x = (int) Math.round(view.screenX(mark.x));
            int y = (int) Math.round(view.screenY(mark.z));
            if (view.contains(x, y) && claim(taken, x - 3, y - 3, 7, 7)) {
                shown.add(mark);
            }
        }
        Mark hovered = null;
        for (Mark mark : shown) {
            int x = (int) Math.round(view.screenX(mark.x));
            int y = (int) Math.round(view.screenY(mark.z));
            icon(graphics, mark.icon, x, y, mark.color);
            if (Math.abs(mouseX - x) <= 5 && Math.abs(mouseY - y) <= 5 && view.contains(mouseX, mouseY)) {
                hovered = mark;
            }
            int wide = font.width(mark.name);
            if (mark.labeled && claim(taken, x - wide / 2 - 2, y + 6, wide + 4, 11)) {
                graphics.fill(x - wide / 2 - 2, y + 6, x - wide / 2 + wide + 2, y + 17, LABEL);
                graphics.drawString(font, mark.name, x - wide / 2, y + 8, 0xFF000000 | mark.color, false);
            }
        }
        if (countries) {
            for (Country country : Country.LANDS) {
                countryName(graphics, country, taken);
            }
        }
        if (here()) {
            graphics.pose().pushPose();
            graphics.pose().translate(view.screenX(Mth.lerp(partialTick, minecraft.player.xo, minecraft.player.getX())),
                    view.screenY(Mth.lerp(partialTick, minecraft.player.zo, minecraft.player.getZ())), 0);
            // O desenho aponta para o norte, que no jogo é o giro de 180 graus.
            graphics.pose().mulPose(Axis.ZP.rotationDegrees(minecraft.player.getViewYRot(partialTick) + 180));
            graphics.pose().translate(-0.5F, -0.5F, 0);
            icon(graphics, AtlasIcon.PLAYER, 0, 0, PLAYER_COLOR);
            graphics.pose().popPose();
        }
        return hovered;
    }

    /** O contorno da muralha, quando a cidade fica maior do que a marca dela. */
    private void renderCityWalls(GuiGraphics graphics) {
        Discoveries known = minecraft.player.getData(ModAttachments.DISCOVERIES);
        for (Site site : sites()) {
            int size = (int) (site.size() / view.scale());
            if (size >= 16 && (site.isCapital() || known.cities().contains(Discoveries.City.of(site)))) {
                graphics.renderOutline((int) Math.round(view.screenX(site.minX())), (int) Math.round(view.screenY(site.minZ())), size, size,
                        0xC0000000 | (site.isCapital() ? CAPITAL_COLOR : CITY_COLOR));
            }
        }
    }

    /** O nome fica no meio da parte do país que aparece na janela. Com um país só na tela, vai para o alto dela. */
    private void countryName(GuiGraphics graphics, Country country, List<int[]> taken) {
        int columns = 24;
        int rows = 16;
        int count = 0;
        double sumX = 0;
        double sumY = 0;
        double half = KingdomEvents.WORLD_SIZE / 2.0;
        for (int i = 0; i < columns; i++) {
            for (int j = 0; j < rows; j++) {
                double x = view.left + (i + 0.5) * view.width / columns;
                double y = view.top + (j + 0.5) * view.height / rows;
                double worldX = view.worldX(x);
                double worldZ = view.worldZ(y);
                if (Math.abs(worldX) < half && Math.abs(worldZ) < half && country.contains(worldX, worldZ)) {
                    count++;
                    sumX += x;
                    sumY += y;
                }
            }
        }
        if (count < columns * rows / 25) {
            return;
        }
        Component name = country.displayName();
        int wide = font.width(name);
        int x = Math.clamp((int) (sumX / count), view.left + wide / 2 + 4, Math.max(view.left + wide / 2 + 4, view.left + view.width - wide / 2 - 4));
        int y = count > columns * rows * 0.8 ? view.top + 4 : (int) (sumY / count) - 5;
        // Se uma marca já ocupa o lugar, tenta logo acima e logo abaixo.
        for (int shift : new int[] {0, -16, 16, -32, 32}) {
            if (y + shift >= view.top && claim(taken, x - wide / 2 - 4, y + shift, wide + 8, 13)) {
                graphics.fill(x - wide / 2 - 4, y + shift, x - wide / 2 + wide + 4, y + shift + 13, LABEL);
                graphics.drawString(font, name, x - wide / 2, y + shift + 3, 0xFF000000 | country.color, false);
                return;
            }
        }
    }

    /** Reserva um retângulo da tela, se ninguém estiver nele. */
    private static boolean claim(List<int[]> taken, int x, int y, int width, int height) {
        for (int[] other : taken) {
            if (x < other[0] + other[2] && other[0] < x + width && y < other[1] + other[3] && other[1] < y + height) {
                return false;
            }
        }
        taken.add(new int[] {x, y, width, height});
        return true;
    }

    private static void icon(GuiGraphics graphics, AtlasIcon icon, int x, int y, int color) {
        graphics.setColor((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, 1);
        graphics.blit(ICONS, x - AtlasIcon.SIZE / 2, y - AtlasIcon.SIZE / 2, icon.ordinal() * AtlasIcon.SIZE, 0, AtlasIcon.SIZE, AtlasIcon.SIZE,
                AtlasIcon.values().length * AtlasIcon.SIZE, AtlasIcon.SIZE);
        graphics.setColor(1, 1, 1, 1);
    }

    private void renderFooter(GuiGraphics graphics, int mouseX, int mouseY, boolean countries) {
        int y = view.top + view.height + 4;
        boolean over = view.contains(mouseX, mouseY);
        double x = over ? view.worldX(mouseX) : view.centerX();
        double z = over ? view.worldZ(mouseY) : view.centerZ();
        Component where = Component.translatable("gui.minesla.atlas.position", Mth.floor(x), Mth.floor(z));
        graphics.drawString(font, where, view.left + 2, y, Ui.TEXT);
        if (countries) {
            Country country = Country.at(x, z);
            graphics.drawString(font, country == null ? Component.translatable("gui.minesla.atlas.neutral") : country.displayName(),
                    view.left + 10 + font.width(where), y, country == null ? Ui.TEXT_DIM : 0xFF000000 | country.color);
        }
        int at = twoRows ? view.left + 2 : view.left + view.width - legendWidth;
        AtlasIcon[] icons = {AtlasIcon.CAPITAL, AtlasIcon.CITY, AtlasIcon.QUARTER, AtlasIcon.GUILD, AtlasIcon.CASTLE, AtlasIcon.DUNGEON};
        int[] colors = {CAPITAL_COLOR, CITY_COLOR, QUARTER_COLOR, GUILD_COLOR, CASTLE_COLOR, DUNGEON_COLOR};
        for (int i = 0; i < icons.length; i++) {
            int row = y + (twoRows ? ROW : 0);
            icon(graphics, icons[i], at + AtlasIcon.SIZE / 2, row + 4, colors[i]);
            graphics.drawString(font, legend.get(i), at + AtlasIcon.SIZE + 3, row, Ui.TEXT_DIM);
            at += font.width(legend.get(i)) + AtlasIcon.SIZE + 10;
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0 && view.contains(mouseX, mouseY)) {
            view.zoom(mouseX, mouseY, Math.pow(ZOOM_STEP, -scrollY));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        dragging = button == GLFW.GLFW_MOUSE_BUTTON_LEFT && view.contains(mouseX, mouseY);
        return dragging || super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragging) {
            view.drag(dragX, dragY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (minecraft.options.keyInventory.matches(key, scanCode)) {
            onClose();
            return true;
        }
        if (key == GLFW.GLFW_KEY_EQUAL || key == GLFW.GLFW_KEY_KP_ADD || key == GLFW.GLFW_KEY_MINUS || key == GLFW.GLFW_KEY_KP_SUBTRACT) {
            boolean closer = key == GLFW.GLFW_KEY_EQUAL || key == GLFW.GLFW_KEY_KP_ADD;
            view.zoom(view.left + view.width / 2.0, view.top + view.height / 2.0, closer ? 1 / ZOOM_STEP : ZOOM_STEP);
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public void removed() {
        textures.close();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
