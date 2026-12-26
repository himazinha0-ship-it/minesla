package dev.minesla.rpg.decor;

import dev.minesla.rpg.kingdom.KingdomEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/** Prato e suporte de armas: mostram um item. O prato só aceita comida. */
public final class DisplayBlock extends DecorBlock implements EntityBlock {
    public DisplayBlock(DecorSpec spec) {
        super(spec);
    }

    public boolean isPlate() {
        return spec.text("shows").equals("plate");
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Shown(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (KingdomEvents.isCity(level, pos) || stack.isEmpty() || isPlate() && !stack.has(DataComponents.FOOD) || !(level.getBlockEntity(pos) instanceof Shown shown) || !shown.item().isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            shown.show(stack.copyWithCount(1));
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8F, 1);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof Shown shown) || shown.item().isEmpty()) {
            return isPlate() ? pickUp(level, pos, state, player) : InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            player.getInventory().placeItemBackInInventory(shown.item());
            shown.show(ItemStack.EMPTY);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.8F, 1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!next.is(this) && level.getBlockEntity(pos) instanceof Shown shown) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), shown.item());
        }
        super.onRemove(state, level, pos, next, moved);
    }

    public static final class Shown extends BlockEntity {
        private ItemStack item = ItemStack.EMPTY;

        public Shown(BlockPos pos, BlockState state) {
            super(DecorBlocks.SHOWN.get(), pos, state);
        }

        public ItemStack item() {
            return item;
        }

        public void show(ItemStack item) {
            this.item = item;
            setChanged();
            if (level != null) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), UPDATE_CLIENTS);
            }
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            item = ItemStack.parseOptional(registries, tag.getCompound("item"));
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.put("item", item.saveOptional(registries));
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
            return saveCustomOnly(registries);
        }

        @Override
        public ClientboundBlockEntityDataPacket getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }
    }
}
