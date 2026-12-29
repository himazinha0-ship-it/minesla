package dev.minesla.rpg.kingdom.guild;

import com.mojang.serialization.Codec;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

/** Condição a cumprir durante a luta contra um boss. A luta começa quando ele aparece. */
public enum Challenge implements StringRepresentable {
    NO_POTION, NO_SPELL, NO_FOOD, FAST;

    static final Codec<Challenge> CODEC = StringRepresentable.fromEnum(Challenge::values);
    /** Quando cada jogador fez cada uma dessas coisas pela última vez. */
    private static final Map<ServerPlayer, long[]> LAST = new WeakHashMap<>();

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public boolean isMet(ServerPlayer player, LivingEntity victim, int minutes) {
        if (this == FAST) {
            return victim.tickCount < minutes * 1200;
        }
        long[] last = LAST.get(player);
        return last == null || last[ordinal()] < player.level().getGameTime() - victim.tickCount;
    }

    private void broken(ServerPlayer player) {
        LAST.computeIfAbsent(player, key -> new long[] {-1, -1, -1, -1})[ordinal()] = player.level().getGameTime();
    }

    public static void onSpell(ServerPlayer player) {
        NO_SPELL.broken(player);
    }

    @SubscribeEvent
    public static void onUse(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ItemStack stack = event.getItem();
            if (stack.getItem() instanceof PotionItem) {
                NO_POTION.broken(player);
                NO_FOOD.broken(player);
            } else if (stack.has(DataComponents.FOOD)) {
                NO_FOOD.broken(player);
            }
        }
    }
}
