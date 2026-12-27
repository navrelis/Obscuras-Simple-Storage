package com.obscura.storage.neoforge.service;

import java.util.EnumSet;
import java.util.function.Function;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.obscura.storage.client.AccessoryScreens;
import com.obscura.storage.neoforge.FabricDataCompat;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.connection.ConnectionType;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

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
		return level.getBlockState(pos).getCloneItemStack(hitResult, level, pos, player);
	}

	@Override
	public boolean isFuel(ItemStack stack) {
		return stack.getBurnTime(RecipeType.SMELTING) > 0;
	}

	@Override
	public Object fuelSource() {
		return BuiltInRegistries.ITEM.getDataMap(NeoForgeDataMaps.FURNACE_FUELS);
	}

	@Override
	public boolean canScrapeWithItem(ItemStack item, Player player, InteractionHand hand) {
		return item.canPerformAction(ItemAbilities.AXE_SCRAPE);
	}

	@Override
	public String inventoryApi() {
		return "NeoForge item handler capability (Capabilities.ItemHandler.BLOCK)";
	}

	/** Reads a block filter saved by the Fabric build, see {@code FabricDataCompat}. */
	@Override
	public void readCrossLoaderData(BlockEntity be, CompoundTag tag, HolderLookup.Provider provider) {
		FabricDataCompat.readFabricBlockFilter(be, tag, provider);
	}

	@Override
	public void writeCrossLoaderData(BlockEntity be, CompoundTag tag, HolderLookup.Provider provider) {
		FabricDataCompat.writeFabricBlockFilter(be, tag, provider);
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
