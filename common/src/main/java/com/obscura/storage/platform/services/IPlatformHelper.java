package com.obscura.storage.platform.services;

import net.minecraft.world.level.block.entity.BlockEntity;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

import com.obscura.storage.platform.Services;

/** Loader specific calls behind {@code platform/Platform}. */
public interface IPlatformHelper {
	IPlatformHelper INSTANCE = Services.load(IPlatformHelper.class);

	boolean isModLoaded(String modId);

	CompoundTag getSyncTag(ItemStack stack);

	boolean hasItemInventory(Level level, BlockPos pos, BlockState state, @Nullable Direction side);

	boolean hasItemInventoryAt(Level level, BlockPos pos, @Nullable Direction side);

	InteractionResult checkUse(Level worldIn, BlockHitResult lookingAt, Player playerIn, InteractionHand handIn);

	/** Whether an accessory mod with slots in the inventory screen is installed: the terminal then shows a button for it. */
	boolean hasAccessoryScreen();

	/** Client: opens the inventory screen of the accessory mod. */
	void openAccessories(Player player);

	<T> T checkExtraSlots(Player player, Predicate<ItemStack> is, T def, Function<ItemStack, T> map);

	CompoundTag readNbtTag(FriendlyByteBuf buf);

	int getRecipeWidth(Recipe<?> recipe);

	Set<Item> getFuelItems();

	ItemStack getCloneItemStack(Level level, HitResult hitResult, BlockPos pos, Player player);

	/** How this loader finds the item inventory of a block, named by the Network Doctor. */
	String inventoryApi();
	/** Forge: what its BlockEntity#onLoad does itself (model data), which an override replaces. */
	void onBlockEntityLoad(BlockEntity be);
}
