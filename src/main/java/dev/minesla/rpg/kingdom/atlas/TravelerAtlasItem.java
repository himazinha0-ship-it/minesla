package dev.minesla.rpg.kingdom.atlas;

import dev.minesla.rpg.client.atlas.AtlasScreen;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;

/** O mapa do mundo. O desenho é gravado pelo cliente mesmo sem o item; ele só abre a tela. */
public final class TravelerAtlasItem extends Item {
    public TravelerAtlasItem(Properties properties) {
        super(properties.stacksTo(1).rarity(Rarity.UNCOMMON));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) {
            // A classe da tela só é carregada aqui, então um servidor dedicado nunca a procura.
            AtlasScreen.open();
            player.playSound(SoundEvents.BOOK_PAGE_TURN, 0.8F, 1);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }
}
