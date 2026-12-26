package dev.minesla.rpg.kingdom.people;

import dev.minesla.rpg.kingdom.guild.QuestScenes;
import dev.minesla.rpg.network.SpeechPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Alguém perdido no mato, à espera de ajuda. */
public final class Lost extends Person {
    private int leaving = -1;

    public Lost(EntityType<? extends Lost> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.32);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 12, 1));
    }

    public void goHome() {
        leaving = 200;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (leaving > 0 && --leaving % 40 == 0) {
            Player player = level().getNearestPlayer(this, 40);
            if (player != null) {
                getNavigation().moveTo(getX() * 2 - player.getX(), getY(), getZ() * 2 - player.getZ(), 1.2);
            }
        }
        if (leaving == 0) {
            discard();
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer server) {
            SpeechPayload.say(this, QuestScenes.askLost(server, this));
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
}
