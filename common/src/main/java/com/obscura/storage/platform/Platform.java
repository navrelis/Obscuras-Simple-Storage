package com.obscura.storage.platform;

import java.util.function.Function;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import com.obscura.storage.platform.GameObject.GameRegistry;
import com.obscura.storage.platform.GameObject.GameRegistryBE;
import com.obscura.storage.platform.services.IPlatformHelper;
import com.obscura.storage.platform.services.IRegistryHelper;

import io.netty.buffer.ByteBuf;

public class Platform {
	public static final GameRegistry<Item> ITEMS = new GameRegistry<>(Registries.ITEM);
	public static final GameRegistry<Block> BLOCKS = new GameRegistry<>(Registries.BLOCK);
	public static final GameRegistryBE BLOCK_ENTITY = new GameRegistryBE();
	public static final GameRegistry<MenuType<?>> MENU_TYPE = new GameRegistry<>(Registries.MENU);

	public static <I extends Item> I addItemToTab(I item) {
		return IRegistryHelper.INSTANCE.addItemToTab(item);
	}

	public static boolean vivecraft = IPlatformHelper.INSTANCE.isModLoaded("vivecraft");
	public static boolean craftingtweaks = IPlatformHelper.INSTANCE.isModLoaded("craftingtweaks");
	/** How this loader finds the item inventory of a block, named by the Network Doctor. */
	public static final String INVENTORY_API = IPlatformHelper.INSTANCE.inventoryApi();

	public static InteractionResult checkUse(Level worldIn, BlockHitResult lookingAt, Player playerIn, InteractionHand handIn) {
		return IPlatformHelper.INSTANCE.checkUse(worldIn, lookingAt, playerIn, handIn);
	}

	public static boolean hasAccessoryScreen() {
		return IPlatformHelper.INSTANCE.hasAccessoryScreen();
	}

	public static void openAccessories(Player player) {
		IPlatformHelper.INSTANCE.openAccessories(player);
	}

	public static <T> T checkExtraSlots(Player player, Predicate<ItemStack> is, T def, Function<ItemStack, T> map) {
		return IPlatformHelper.INSTANCE.checkExtraSlots(player, is, def, map);
	}

	public static boolean notifyBlocks(Level level, BlockPos worldPosition, Direction direction) {
		return IPlatformHelper.INSTANCE.notifyBlocks(level, worldPosition, direction);
	}

	public static RegistryFriendlyByteBuf makeRegByteBuf(ByteBuf buffer, RegistryAccess reg) {
		return IPlatformHelper.INSTANCE.makeRegByteBuf(buffer, reg);
	}

	public static ItemStack getCloneItemStack(Level level, HitResult hitResult, BlockPos pos, Player player) {
		return IPlatformHelper.INSTANCE.getCloneItemStack(level, hitResult, pos, player);
	}

	/** Whether a furnace burns this stack as fuel. */
	public static boolean isFuel(ItemStack stack) {
		return IPlatformHelper.INSTANCE.isFuel(stack);
	}

	/**
	 * Object that is replaced whenever the fuel definitions are reloaded, so a cache derived from
	 * {@link #isFuel} knows when to rebuild. Compared by identity.
	 */
	public static Object fuelSource() {
		return IPlatformHelper.INSTANCE.fuelSource();
	}

	public static boolean canScrapeWithItem(ItemStack item, Player player, InteractionHand hand) {
		return IPlatformHelper.INSTANCE.canScrapeWithItem(item, player, hand);
	}

	/**
	 * Loader specific data of a shared block entity that does not extend PlatformBlockEntity (the
	 * Filing Cabinet), called at the end of its loadAdditional.
	 */
	public static void readCrossLoaderData(BlockEntity be, CompoundTag tag, HolderLookup.Provider provider) {
		IPlatformHelper.INSTANCE.readCrossLoaderData(be, tag, provider);
	}

	/** Counterpart of {@link #readCrossLoaderData}, called at the end of saveAdditional. */
	public static void writeCrossLoaderData(BlockEntity be, CompoundTag tag, HolderLookup.Provider provider) {
		IPlatformHelper.INSTANCE.writeCrossLoaderData(be, tag, provider);
	}
	/** Makes neighbours ask for the block entity's inventory or tank again. */
	public static void invalidateCapabilities(BlockEntity be) {
		IPlatformHelper.INSTANCE.invalidateCapabilities(be);
	}

	/** The loader's own part of PlatformBlockEntity#onLoad. */
	public static void onBlockEntityLoad(BlockEntity be) {
		IPlatformHelper.INSTANCE.onBlockEntityLoad(be);
	}
}
