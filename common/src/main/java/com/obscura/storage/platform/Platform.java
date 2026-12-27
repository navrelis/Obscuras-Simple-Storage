package com.obscura.storage.platform;

import net.minecraft.world.level.block.entity.BlockEntity;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import com.obscura.storage.platform.GameObject.GameRegistry;
import com.obscura.storage.platform.GameObject.GameRegistryBE;
import com.obscura.storage.platform.services.IPlatformHelper;
import com.obscura.storage.platform.services.IRegistryHelper;

public class Platform {

	public static final GameRegistry<Item> ITEMS = new GameRegistry<>(Registry.ITEM_REGISTRY);
	public static final GameRegistry<Block> BLOCKS = new GameRegistry<>(Registry.BLOCK_REGISTRY);
	public static final GameRegistryBE BLOCK_ENTITY = new GameRegistryBE();
	public static final GameRegistry<MenuType<?>> MENU_TYPE = new GameRegistry<>(Registry.MENU_REGISTRY);

	/** Properties of an item of the creative tab: 1.19.2 takes the search tab's entries from them. */
	public static Item.Properties itemProperties() {
		return new Item.Properties().tab(IRegistryHelper.INSTANCE.tab());
	}

	public static <I extends Item> I addItemToTab(I item) {
		return IRegistryHelper.INSTANCE.addItemToTab(item);
	}

	public static CompoundTag getSyncTag(ItemStack stack) {
		return IPlatformHelper.INSTANCE.getSyncTag(stack);
	}

	public static boolean vivecraft = IPlatformHelper.INSTANCE.isModLoaded("vivecraft");
	public static boolean craftingtweaks = IPlatformHelper.INSTANCE.isModLoaded("craftingtweaks");

	/** How this loader finds the item inventory of a block, named by the Network Doctor. */
	public static final String INVENTORY_API = IPlatformHelper.INSTANCE.inventoryApi();

	/** Whether the block entity at {@code pos} exposes an item inventory on {@code side}: the lookup of the Inventory Connector's scan. */
	public static boolean hasItemInventory(Level level, BlockPos pos, BlockState state, @Nullable Direction side) {
		return IPlatformHelper.INSTANCE.hasItemInventory(level, pos, state, side);
	}

	/** Whether there is an item inventory at {@code pos} for a cable connector, hopper or terminal: the Transfer API, or a vanilla container. */
	public static boolean hasItemInventoryAt(Level level, BlockPos pos, @Nullable Direction side) {
		return IPlatformHelper.INSTANCE.hasItemInventoryAt(level, pos, side);
	}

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

	public static CompoundTag readNbtTag(FriendlyByteBuf buf) {
		return IPlatformHelper.INSTANCE.readNbtTag(buf);
	}

	public static int getRecipeWidth(Recipe<?> recipe) {
		return IPlatformHelper.INSTANCE.getRecipeWidth(recipe);
	}

	/** Items that burn in a furnace (Condition Filter Fuel): the furnace fuel map, which holds vanilla, tag and FuelRegistry entries. */
	public static Set<Item> getFuelItems() {
		return IPlatformHelper.INSTANCE.getFuelItems();
	}

	public static ItemStack getCloneItemStack(Level level, HitResult hitResult, BlockPos pos, Player player) {
		return IPlatformHelper.INSTANCE.getCloneItemStack(level, hitResult, pos, player);
	}

	/** The loader's own part of PlatformBlockEntity#onLoad. */
	public static void onBlockEntityLoad(BlockEntity be) {
		IPlatformHelper.INSTANCE.onBlockEntityLoad(be);
	}
}
