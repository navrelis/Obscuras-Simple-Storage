package com.obscura.storage.platform.services;

import java.util.function.Function;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import com.obscura.storage.platform.Services;

import io.netty.buffer.ByteBuf;

/** Loader specific calls behind {@code platform/Platform}. */
public interface IPlatformHelper {
	IPlatformHelper INSTANCE = Services.load(IPlatformHelper.class);

	boolean isModLoaded(String modId);

	/** Whether an accessory mod with a screen is installed: the terminal then shows a button for it. */
	boolean hasAccessoryScreen();

	/** Client: opens the screen of the accessory mod. */
	void openAccessories(Player player);

	/** The first matching stack in the accessory slots (Trinkets / Curios), else {@code def}. */
	<T> T checkExtraSlots(Player player, Predicate<ItemStack> is, T def, Function<ItemStack, T> map);

	/** Runs the loader's right click event; null when nothing handled it. */
	InteractionResult checkUse(Level level, BlockHitResult hit, Player player, InteractionHand hand);

	boolean notifyBlocks(Level level, BlockPos pos, Direction direction);

	ItemStack getCloneItemStack(Level level, HitResult hit, BlockPos pos, Player player);

	/** Whether a furnace burns this stack as fuel. */
	boolean isFuel(ItemStack stack);

	/** Object that is replaced whenever the fuel definitions are reloaded. Compared by identity. */
	Object fuelSource();

	boolean canScrapeWithItem(ItemStack stack, Player player, InteractionHand hand);

	RegistryFriendlyByteBuf makeRegByteBuf(ByteBuf buffer, RegistryAccess registries);
	/** How this loader finds the item inventory of a block, named by the Network Doctor. */
	String inventoryApi();

	/** Block filter data the other loader saved on a shared block entity. */
	void readCrossLoaderData(BlockEntity be, CompoundTag tag, HolderLookup.Provider provider);

	void writeCrossLoaderData(BlockEntity be, CompoundTag tag, HolderLookup.Provider provider);
	/** Nothing to do on Fabric, which looks storages up on every access. */
	void invalidateCapabilities(BlockEntity be);

	/** NeoForge: what its BlockEntity#onLoad does itself (model data), which an override replaces. */
	void onBlockEntityLoad(BlockEntity be);
}
