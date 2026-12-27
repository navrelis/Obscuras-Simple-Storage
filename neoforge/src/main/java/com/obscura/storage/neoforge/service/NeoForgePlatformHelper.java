package com.obscura.storage.neoforge.service;

import java.util.EnumSet;
import java.util.function.Function;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.obscura.storage.client.AccessoryScreens;
import com.obscura.storage.neoforge.FabricDataCompat;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.connection.ConnectionType;

import io.netty.buffer.ByteBuf;
import top.theillusivec4.curios.api.CuriosCapability;

import com.obscura.storage.platform.services.IPlatformHelper;

public class NeoForgePlatformHelper implements IPlatformHelper {
	private static boolean curios = ModList.get().isLoaded("curios");
	private static boolean accessories = ModList.get().isLoaded("accessories");

	@Override
	public boolean hasAccessoryScreen() {
		return accessories;
	}

	@Override
	public void openAccessories(Player player) {
		AccessoryScreens.openAccessories();
	}

	@Override
	public boolean isModLoaded(String modId) {
		return ModList.get().isLoaded(modId);
	}

	@Override
	public InteractionResult checkUse(Level worldIn, BlockHitResult lookingAt, Player playerIn, InteractionHand handIn) {
		PlayerInteractEvent.RightClickBlock event = new PlayerInteractEvent.RightClickBlock(playerIn, handIn, lookingAt.getBlockPos(), lookingAt);
		NeoForge.EVENT_BUS.post(event);
		if (event.isCanceled()) {
			return event.getCancellationResult();
		}
		return null;
	}

	@Override
	public <T> T checkExtraSlots(Player player, Predicate<ItemStack> is, T def, Function<ItemStack, T> map) {
		if(curios) {
			var handler = player.getCapability(CuriosCapability.INVENTORY);
			if (handler == null)return def;
			var s = handler.findCurios(is);
			if(!s.isEmpty())return map.apply(s.get(0).stack());
		}
		return def;
	}

	@Override
	public boolean notifyBlocks(Level level, BlockPos worldPosition, Direction direction) {
		return !EventHooks.onNeighborNotify(level, worldPosition, level.getBlockState(worldPosition), EnumSet.of(direction), false).isCanceled();
	}

	@Override
	public RegistryFriendlyByteBuf makeRegByteBuf(ByteBuf buffer, RegistryAccess reg) {
		return new RegistryFriendlyByteBuf(buffer, reg, ConnectionType.NEOFORGE);
	}

	@Override
	public ItemStack getCloneItemStack(Level level, HitResult hitResult, BlockPos pos, Player player) {
		return level.getBlockState(pos).getCloneItemStack(pos, level, false, player);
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
		return "NeoForge item handler capability (Capabilities.Item.BLOCK)";
	}

	/** Reads a block filter saved by the Fabric build, see {@code FabricDataCompat}. */
	@Override
	public void readCrossLoaderData(BlockEntity be, ValueInput input) {
		FabricDataCompat.readFabricBlockFilter(be, input);
	}

	@Override
	public void writeCrossLoaderData(BlockEntity be, ValueOutput output) {
		FabricDataCompat.writeFabricBlockFilter(be, output);
	}
	@Override
	public void invalidateCapabilities(BlockEntity be) {
		be.getLevel().invalidateCapabilities(be.getBlockPos());
	}

	@Override
	public void onBlockEntityLoad(BlockEntity be) {
		be.requestModelDataUpdate();
	}
}
