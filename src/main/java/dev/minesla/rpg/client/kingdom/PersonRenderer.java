package dev.minesla.rpg.client.kingdom;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.minesla.rpg.Minesla;
import dev.minesla.rpg.client.Ui;
import dev.minesla.rpg.kingdom.people.Person;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

/** Gente, com o corpo dos jogadores. Falas aparecem em um balão sobre a cabeça. */
public final class PersonRenderer extends HumanoidMobRenderer<Person, PersonModel> {
    /** Desenhando o retrato de uma conversa, que não leva nome. */
    static boolean portrait;
    private static final int BUBBLE_WIDTH = 150;
    private static final int SPEECH_TICKS = 90;

    private record Speech(List<FormattedCharSequence> lines, long until) {}

    private static final Map<Integer, Speech> SPEECHES = new HashMap<>();
    private static final Map<String, ResourceLocation> SKINS = new HashMap<>();

    public PersonRenderer(EntityRendererProvider.Context context) {
        super(context, new PersonModel(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
        addLayer(new HumanoidArmorLayer<>(this, new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), context.getModelManager()));
        addLayer(new AttireLayer(this));
    }

    static void say(int entity, Component text) {
        Minecraft minecraft = Minecraft.getInstance();
        SPEECHES.values().removeIf(speech -> speech.until < minecraft.level.getGameTime());
        SPEECHES.put(entity, new Speech(minecraft.font.split(text, BUBBLE_WIDTH), minecraft.level.getGameTime() + SPEECH_TICKS));
    }

    @Override
    public ResourceLocation getTextureLocation(Person person) {
        return SKINS.computeIfAbsent(person.skin(), skin -> Minesla.id("textures/entity/people/" + skin + ".png"));
    }

    @Override
    public void render(Person person, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(person, yaw, partialTick, pose, buffers, light);
        Speech speech = SPEECHES.isEmpty() ? null : SPEECHES.get(person.getId());
        if (speech != null && speech.until >= person.level().getGameTime() && entityRenderDispatcher.distanceToSqr(person) < 24 * 24) {
            bubble(speech, person.getBbHeight() + 0.75F, pose, buffers);
        }
    }

    private void bubble(Speech speech, float height, PoseStack pose, MultiBufferSource buffers) {
        Font font = getFont();
        pose.pushPose();
        pose.translate(0, height + speech.lines.size() * 0.25F, 0);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.scale(0.025F, -0.025F, 0.025F);
        for (int i = 0; i < speech.lines.size(); i++) {
            FormattedCharSequence line = speech.lines.get(i);
            font.drawInBatch(line, -font.width(line) / 2.0F, i * 10, Ui.TEXT, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL,
                    0xC0181424, LightTexture.FULL_BRIGHT);
        }
        // O jogo põe o fundo na frente das letras, então elas são escritas de novo um pouco mais perto da câmera.
        pose.translate(0, 0, 0.6F);
        for (int i = 0; i < speech.lines.size(); i++) {
            FormattedCharSequence line = speech.lines.get(i);
            font.drawInBatch(line, -font.width(line) / 2.0F, i * 10, Ui.TEXT, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL,
                    0, LightTexture.FULL_BRIGHT);
        }
        pose.popPose();
    }

    /** O nome só de perto, para uma praça cheia não virar uma parede de letras. */
    @Override
    protected boolean shouldShowName(Person person) {
        return !portrait && person.hasCustomName() && entityRenderDispatcher.distanceToSqr(person) < 7 * 7 && !Cinema.isActive();
    }
}
