package com.obscura.storage.fabric.service;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import java.util.function.Function;
import java.util.function.Predicate;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import eu.pb4.trinkets.api.TrinketsApi;
import io.netty.buffer.ByteBuf;

import com.obscura.storage.client.AccessoryScreens;
import com.obscura.storage.platform.services.IPlatformHelper;

public class FabricPlatformHelper implements IPlatformHelper {
	private static boolean trinkets = FabricLoader.getInstance().isModLoaded("trinkets_updated");
	private static boolean accessories = FabricLoader.getInstance().isModLoaded("accessories");

	@Override
	public boolean hasAccessoryScreen() {
		return accessories || trinkets;
	}

	@Override
	public void openAccessories(Player player) {
		if (accessories)AccessoryScreens.openAccessories();
		else AccessoryScreens.openInventory(player);
	}

	@Override
	public boolean isModLoaded(String modId) {
		return FabricLoader.getInstance().isModLoaded(modId);
	}

	@Override
	public InteractionResult checkUse(Level worldIn, BlockHitResult lookingAt, Player playerIn, InteractionHand handIn) {
		InteractionResult r = UseBlockCallback.EVENT.invoker().interact(playerIn, worldIn, handIn, lookingAt);
		if(r == InteractionResult.PASS)return null;
		return r;
	}

	@Override
	public <T> T checkExtraSlots(Player player, Predicate<ItemStack> is, T def, Function<ItemStack, T> map) {
		if(trinkets) {
			var s = TrinketsApi.getAttachment(player).equipped(is, false);
			if(!s.isEmpty())return map.apply(s.get(0).get());
		}
		return def;
	}

	@Override
	public boolean notifyBlocks(Level level, BlockPos worldPosition, Direction direction) {
		return true;
	}

	@Override
	public RegistryFriendlyByteBuf makeRegByteBuf(ByteBuf buffer, RegistryAccess reg) {
		return new RegistryFriendlyByteBuf(buffer, reg);
	}

	@Override
	public ItemStack getCloneItemStack(Level level, HitResult hitResult, BlockPos pos, Player player) {
		var st = level.getBlockState(pos);
		return st.getCloneItemStack(level, pos, false);
	}

	@Override
	public boolean isFuel(ItemStack stack, Level level) {
		return stack.has(DataComponents.COOKING_FUEL);
	}

	@Override
	public Object fuelSource(Level level) {
		// The recipe manager is replaced on every reload, as the item components are bound again
		return level.recipeAccess();
	}

	@Override
	public boolean canScrapeWithItem(ItemStack item, Player player, InteractionHand hand) {
		return item.is(ItemTags.AXES);
	}

	@Override
	public String inventoryApi() {
		return "Fabric Transfer API (ItemStorage.SIDED)";
	}

	/** Nothing to do: Cardinal Components reads the block filter itself. */
	@Override
	public void readCrossLoaderData(BlockEntity be, ValueInput input) {
	}

	@Override
	public void writeCrossLoaderData(BlockEntity be, ValueOutput output) {
	}
	@Override
	public void invalidateCapabilities(BlockEntity be) {
	}

	@Override
	public void onBlockEntityLoad(BlockEntity be) {
	}
}
